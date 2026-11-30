import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest

ROOT = Path(__file__).resolve().parents[2]
SOURCE_PATH = "trust-registry/candidate-sources.json"
SEED_PATH = "trust-registry/candidates.json"
LEGACY_PATH = "android/app/src/main/assets/brands/br.json"
LEGACY_REGISTRY_PATH = "trust-registry/registry.br.json"
CLI_PATH = "tools/validate_candidates.py"
AS_OF = "2026-11-30"


class CandidatePipelineTest(unittest.TestCase):
    def setUp(self):
        work = TemporaryDirectory()
        self.addCleanup(work.cleanup)
        self.root = Path(work.name)
        for relpath in (SOURCE_PATH, SEED_PATH, LEGACY_PATH, LEGACY_REGISTRY_PATH, CLI_PATH):
            path = self.root / relpath
            path.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / relpath, path)

    def run_cli(self, *args, as_of=AS_OF):
        return subprocess.run(
            [sys.executable, str(self.root / CLI_PATH), "--as-of", as_of, *map(str, args)],
            cwd=self.root, capture_output=True, check=False,
        )

    def read_json(self, relpath):
        return json.loads((self.root / relpath).read_bytes())

    def write_json(self, relpath, data):
        (self.root / relpath).write_text(json.dumps(data), encoding="utf-8")

    def submit(self, raw):
        path = self.root / "submissions.txt"
        path.write_bytes(raw)
        return self.run_cli("--submissions", path)

    def assert_fatal(self, result, reason):
        self.assertEqual(result.returncode, 2, result.stderr)
        self.assertEqual(result.stderr, f"Candidate review failed: {reason}\n".encode())
        self.assertEqual(result.stdout, b"")

    def test_seed_is_deterministic_review_only_and_does_not_touch_runtime(self):
        original = {p: (self.root / p).read_bytes() for p in (LEGACY_PATH, LEGACY_REGISTRY_PATH)}
        original_files = {p for p in self.root.rglob("*") if p.is_file()}
        result = self.run_cli()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout, self.run_cli().stdout)
        data = json.loads(result.stdout)
        self.assertEqual(data["artifact_type"], "candidate_review_only")
        self.assertEqual(set(data["summary"]["seed_by_category"]),
                         {"banking", "securities_exchange", "lottery", "betting", "crypto_exchange"})
        self.assertEqual(data["summary"]["promoted"], 0)
        self.assertTrue(all(row["scope"] == "exact" and row["state"] == "candidate"
                            and "manual_review_required" in row["flags"] for row in data["seed_candidates"]))
        self.assertNotIn("entities", data)
        for key, path in (("legacy_source_sha256", LEGACY_PATH), ("seed_source_sha256", SEED_PATH),
                          ("candidate_sources_sha256", SOURCE_PATH)):
            self.assertEqual(data[key], hashlib.sha256((self.root / path).read_bytes()).hexdigest())
        self.assertEqual(data["legacy_comparison_notes"], {"ip_not_a_candidate_host": 1, "path_stripped_for_comparison": 1})
        self.assertEqual(set(p for p in self.root.rglob("*") if p.is_file()), original_files)
        for path, raw in original.items():
            self.assertEqual((self.root / path).read_bytes(), raw)

    def test_rejects_ambiguous_and_sensitive_inputs_without_echo(self):
        bad = [b"https://www.ally.com/reset?token=not-for-the-report", b"*.ally.com", b"www.ally.com.",
               b"www.ally.com:443", b"www.ally.com@attacker.com", b"www.ally.com\\evil.com",
               b"shop.ally.com/", b"151.101.1.69", b"127.1", b"0x7f000001", b"[::1]", b"www.ally.com\x00",
               b"ally.localhost", b"example.org", b"\xff.ally.com", b"xn--ally-9za.com", "állу.com".encode(),
               b" www.ally.com", b"www.ally.com\t", b"", b"x" * 64 + b".com", b"www.ally.com\r"]
        result = self.submit(b"WWW.Ally.COM\r\n" + b"\n".join(bad))
        self.assertEqual(result.returncode, 1, result.stderr)
        self.assertEqual(result.stderr, b"")
        data = json.loads(result.stdout)
        self.assertEqual(data["summary"]["rejected_lines"], len(bad))
        self.assertEqual(data["rejected_submissions"],
                         [{"line": n, "reason": "invalid_host"} for n in range(2, len(bad) + 2)])
        self.assertEqual(data["submission_candidates"][0]["host"], "www.ally.com")
        self.assertNotIn(b"not-for-the-report", result.stdout)
        self.assertNotIn(b"attacker.com", result.stdout)

    def test_frequency_and_parent_child_overlap_never_promote(self):
        result = self.submit(b"WWW.ALLY.COM\n" * 100 + b"www.ally.com\nally.com\nnubank.com.br\n"
                             b"shop.nubank.com.br\nnotnubank.com.br\nnubank.com.br.unrelated.net\n")
        self.assertEqual(result.returncode, 0, result.stderr)
        data = json.loads(result.stdout)
        self.assertEqual(data["summary"]["promoted"], 0)
        entries = {row["host"]: row for row in data["submission_candidates"]}
        self.assertEqual(entries["www.ally.com"]["submissions"], 101)
        self.assertIn("seed_exact_overlap", entries["www.ally.com"]["flags"])
        self.assertNotIn("seed_exact_overlap", entries["ally.com"]["flags"])
        self.assertIn("legacy_exact_overlap", entries["nubank.com.br"]["flags"])
        self.assertIn("legacy_parent_or_child", entries["shop.nubank.com.br"]["flags"])
        for host in ("notnubank.com.br", "nubank.com.br.unrelated.net"):
            self.assertEqual(entries[host]["flags"], ["untrusted_submission", "manual_review_required"])
        self.assertTrue(all(row["state"] == "unverified_submission" for row in entries.values()))

    def test_evidence_quality_and_freshness_only_change_review_flags(self):
        report = json.loads(self.run_cli().stdout)
        entries = {r["host"]: r for r in report["seed_candidates"]}
        self.assertEqual(entries["www.ally.com"]["fresh_domain_publishers"], 1)
        self.assertIn("fewer_than_two_fresh_domain_publishers", entries["www.ally.com"]["flags"])
        self.assertEqual(entries["www.nyse.com"]["fresh_domain_publishers"], 0)
        self.assertEqual(entries["betcaixa.bet.br"]["fresh_domain_publishers"], 0)
        self.assertIn("stale_evidence", entries["betcaixa.bet.br"]["flags"])
        self.assertIn("legacy_parent_or_child", entries["loterias.caixa.gov.br"]["flags"])
        later = self.run_cli(as_of="2027-03-01")
        self.assertEqual(later.returncode, 0, later.stderr)
        entries = {r["host"]: r for r in json.loads(later.stdout)["seed_candidates"]}
        self.assertEqual(entries["bitflyer.com"]["fresh_domain_publishers"], 0)
        self.assertEqual(entries["www.ally.com"]["fresh_domain_publishers"], 1)

    def test_same_publisher_does_not_count_twice(self):
        catalog = self.read_json(SOURCE_PATH)
        fdic = catalog["sources"]["ally-fdic"]
        catalog["sources"]["duplicate-reference"] = {**fdic, "url": fdic["url"] + "/fixture"}
        catalog["sources"]["independent-reference"] = {
            **fdic, "url": fdic["url"] + "/independent-fixture", "publisher": "fixture-regulator"
        }
        self.write_json(SOURCE_PATH, catalog)
        seeds = self.read_json(SEED_PATH)
        row = next(r for r in seeds["candidates"] if r["host"] == "www.ally.com")
        row["observations"].append({"source_id": "duplicate-reference", "observed_at": AS_OF})
        self.write_json(SEED_PATH, seeds)
        result = self.run_cli()
        self.assertEqual(result.returncode, 0, result.stderr)
        ally = next(r for r in json.loads(result.stdout)["seed_candidates"] if r["host"] == "www.ally.com")
        self.assertEqual(ally["fresh_domain_publishers"], 1)
        self.assertIn("fewer_than_two_fresh_domain_publishers", ally["flags"])
        row["observations"].append({"source_id": "independent-reference", "observed_at": AS_OF})
        self.write_json(SEED_PATH, seeds)
        result = self.run_cli()
        self.assertEqual(result.returncode, 0, result.stderr)
        ally = next(r for r in json.loads(result.stdout)["seed_candidates"] if r["host"] == "www.ally.com")
        self.assertEqual(ally["fresh_domain_publishers"], 2)
        self.assertNotIn("fewer_than_two_fresh_domain_publishers", ally["flags"])
        self.assertEqual(ally["state"], "candidate")

    def test_mismatched_primary_and_self_claim_references_fail_closed(self):
        seed = self.read_json(SEED_PATH)
        ally = next(r for r in seed["candidates"] if r["host"] == "www.ally.com")
        ally["observations"][0]["source_id"] = "capital-one-fdic"
        self.write_json(SEED_PATH, seed)
        self.assert_fatal(self.run_cli(), "domain_binding_host_mismatch")
        ally["observations"][0]["source_id"] = "capital-one-site"
        self.write_json(SEED_PATH, seed)
        self.assert_fatal(self.run_cli(), "self_claim_host_mismatch")
        ally["observations"][0]["source_id"] = "missing-source"
        self.write_json(SEED_PATH, seed)
        self.assert_fatal(self.run_cli(), "unknown_or_duplicate_source")

    def test_curated_input_cannot_smuggle_other_fields_or_duplicate_hosts(self):
        seed = self.read_json(SEED_PATH)
        seed["candidates"][0]["verification_status"] = "verified"
        self.write_json(SEED_PATH, seed)
        self.assert_fatal(self.run_cli(), "invalid_fields")
        del seed["candidates"][0]["verification_status"]
        seed["candidates"].append(seed["candidates"][0])
        self.write_json(SEED_PATH, seed)
        self.assert_fatal(self.run_cli(), "duplicate_or_noncanonical_seed")
        (self.root / SEED_PATH).write_text('{"schema_version":1,"schema_version":1,"candidates":[]}', encoding="utf-8")
        self.assert_fatal(self.run_cli(), "duplicate_json_key")

    def test_invalid_or_out_of_scope_catalog_is_fatal(self):
        catalog = self.read_json(SOURCE_PATH)
        catalog["sources"]["ally-fdic"]["redistribution"] = "allow-feed-mirroring"
        self.write_json(SOURCE_PATH, catalog)
        self.assert_fatal(self.run_cli(), "invalid_redistribution_policy")
        catalog["sources"]["ally-fdic"]["redistribution"] = "reference_only"
        catalog["sources"]["ally-fdic"]["url"] += "?token=not-for-the-report"
        self.write_json(SOURCE_PATH, catalog)
        self.assert_fatal(self.run_cli(), "invalid_reference")

    def test_future_evidence_and_input_size_limits_fail_closed(self):
        self.assert_fatal(self.run_cli(as_of="2026-11-29"), "future_or_inconsistent_observation")
        self.assert_fatal(self.submit(b"x" * 1_048_577), "input_too_large")
        self.assert_fatal(self.submit(b"www.ally.com\n" * 10_001), "too_many_submissions")
        self.assert_fatal(self.run_cli("--submissions", self.root), "input_not_a_regular_file")
