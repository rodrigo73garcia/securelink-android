#!/usr/bin/env python3
"""Offline preflight for GTR review. Never grants trust or writes an artifact."""

import argparse
from collections import Counter
from datetime import date, datetime, timezone
from hashlib import sha256
import json
import ipaddress
from pathlib import Path
import re
import sys
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = ROOT / "trust-registry"
LEGACY = ROOT / "android/app/src/main/assets/brands/br.json"
MAX_INPUT = 1_048_576
MAX_SUBMISSIONS = 10_000
CATEGORIES = {"banking", "securities_exchange", "lottery", "betting", "crypto_exchange"}
LABEL = re.compile(r"[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\Z", re.ASCII)
TOKEN = re.compile(r"[a-z0-9]+(?:-[a-z0-9]+)*\Z", re.ASCII)
SPECIAL_TLDS = {"arpa", "alt", "example", "invalid", "internal", "lan", "local", "localhost", "onion", "test"}
SPECIAL_DOMAINS = {"example.com", "example.net", "example.org", "home.arpa"}
EVIDENCE_MAX_AGE = {"betting": 90, "crypto_exchange": 90}
SOURCE_ROLES = {"domain_binding", "historical_domain_binding", "self_claim", "discovery"}


class ValidationError(ValueError):
    pass


def require(condition, reason):
    if not condition:
        raise ValidationError(reason)


def canonical_host(value):
    """Restricted DNS host syntax, not a PSL, DNS or ownership check."""
    if not isinstance(value, str) or not value.isascii() or not 1 <= len(value) <= 253:
        raise ValidationError("invalid_host")
    host = value.lower()
    labels = host.split(".")
    if (len(labels) < 2 or not all(LABEL.fullmatch(x) for x in labels)
            or not re.fullmatch(r"[a-z]{2,63}", labels[-1])
            or any(x.startswith("xn--") for x in labels)
            or labels[-1] in SPECIAL_TLDS
            or any(host == domain or host.endswith("." + domain) for domain in SPECIAL_DOMAINS)):
        raise ValidationError("invalid_host")
    return host


def exact_fields(value, fields):
    require(isinstance(value, dict) and value.keys() == set(fields.split()), "invalid_fields")


def unique_pairs(pairs):
    result = {}
    for key, value in pairs:
        require(key not in result, "duplicate_json_key")
        result[key] = value
    return result


def bounded_bytes(path):
    require(path.is_file(), "input_not_a_regular_file")
    with path.open("rb") as file:
        data = file.read(MAX_INPUT + 1)
    require(len(data) <= MAX_INPUT, "input_too_large")
    return data


def load_object(path, collection):
    raw = bounded_bytes(path)
    data = json.loads(raw.decode("utf-8"), object_pairs_hook=unique_pairs)
    exact_fields(data, "schema_version " + collection)
    require(type(data["schema_version"]) is int and data["schema_version"] == 1, "invalid_version")
    return data[collection], sha256(raw).hexdigest()


def public_reference(value):
    require(isinstance(value, str) and value.isascii() and len(value) <= 1024
            and not any(ord(c) < 33 or ord(c) == 127 or c in r"\?#%" for c in value), "invalid_reference")
    url = urlsplit(value)
    require(url.scheme == "https" and url.netloc == canonical_host(url.netloc), "invalid_reference")
    return url.netloc


def parse_date(value):
    require(isinstance(value, str) and re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", value), "invalid_date")
    return date.fromisoformat(value)


def load_sources():
    catalog, digest = load_object(REGISTRY / "candidate-sources.json", "sources")
    require(isinstance(catalog, dict) and catalog, "missing_sources")
    urls = set()
    for key, record in catalog.items():
        exact_fields(record, "url publisher role redistribution snapshot_date bound_hosts")
        require(TOKEN.fullmatch(key) is not None and isinstance(record["publisher"], str)
                and TOKEN.fullmatch(record["publisher"]) is not None, "invalid_source_id")
        public_reference(record["url"])
        require(record["url"] not in urls, "duplicate_source_url")
        urls.add(record["url"])
        role, bound_hosts = record["role"], record["bound_hosts"]
        require(isinstance(role, str) and role in SOURCE_ROLES, "invalid_source_role")
        require(isinstance(bound_hosts, list), "invalid_bound_hosts")
        require(bool(bound_hosts) == (role in ("domain_binding", "historical_domain_binding")), "invalid_bound_hosts")
        require(all(canonical_host(h) == h for h in bound_hosts)
                and len(set(bound_hosts)) == len(bound_hosts), "invalid_bound_hosts")
        require(record["redistribution"] == "reference_only", "invalid_redistribution_policy")
        require(role != "historical_domain_binding" or record["snapshot_date"] is not None, "historical_source_without_date")
        if record["snapshot_date"] is not None:
            parse_date(record["snapshot_date"])
    return catalog, digest


def load_legacy():
    raw = bounded_bytes(LEGACY)
    brands = json.loads(raw.decode("utf-8"), object_pairs_hook=unique_pairs)
    hosts, anomalies = set(), Counter()
    for brand in brands:
        aliases = brand.get("alt_domains", [])
        require(isinstance(aliases, list), "invalid_legacy_aliases")
        for value in [brand["official_domain"], *aliases]:
            require(isinstance(value, str), "invalid_legacy_host")
            host, slash, _ = value.partition("/")
            try:
                ipaddress.ip_address(host)
            except ValueError:
                hosts.add(canonical_host(host))
                if slash:
                    anomalies["path_stripped_for_comparison"] += 1
            else:
                anomalies["ip_not_a_candidate_host"] += 1
    return hosts, sha256(raw).hexdigest(), dict(anomalies)


def exact_relationship(host, legacy, parents):
    if host in legacy:
        return "legacy_exact_overlap"
    if host in parents or any(parent in legacy for parent in ancestors(host)):
        return "legacy_parent_or_child"
    return None


def ancestors(host):
    _, dot, parent = host.partition(".")
    while dot and "." in parent:
        yield parent
        _, dot, parent = parent.partition(".")


def seed_review(catalog, as_of, legacy, parents):
    rows, digest = load_object(REGISTRY / "candidates.json", "candidates")
    require(isinstance(rows, list) and rows, "missing_candidates")
    require(len(rows) <= MAX_SUBMISSIONS, "too_many_candidates")
    result = []
    seen = set()
    for row in rows:
        exact_fields(row, "host entity country category observations")
        host = canonical_host(row["host"])
        require(host == row["host"] and host not in seen, "duplicate_or_noncanonical_seed")
        seen.add(host)
        category = row["category"]
        country = row["country"]
        entity = row["entity"]
        require(isinstance(category, str) and category in CATEGORIES, "invalid_category")
        require(country is None or (isinstance(country, str) and re.fullmatch(r"[A-Z]{2}", country)), "invalid_country")
        require(isinstance(entity, str) and 1 <= len(entity) <= 120 and entity.isprintable()
                and entity == entity.strip(), "invalid_entity")
        observations = row["observations"]
        require(isinstance(observations, list) and 1 <= len(observations) <= 12, "invalid_observations")
        evidence, publishers, source_ids = [], set(), set()
        for observation in observations:
            exact_fields(observation, "source_id observed_at")
            key = observation["source_id"]
            require(isinstance(key, str) and key in catalog and key not in source_ids, "unknown_or_duplicate_source")
            source_ids.add(key)
            source = catalog[key]
            role = source["role"]
            observed_at = parse_date(observation["observed_at"])
            snapshot_at = parse_date(source["snapshot_date"]) if source["snapshot_date"] else observed_at
            require(snapshot_at <= observed_at <= as_of, "future_or_inconsistent_observation")
            require(role != "self_claim" or urlsplit(source["url"]).netloc == host, "self_claim_host_mismatch")
            require(not source["bound_hosts"] or host in source["bound_hosts"], "domain_binding_host_mismatch")
            fresh = role != "historical_domain_binding" and (as_of - snapshot_at).days <= EVIDENCE_MAX_AGE.get(category, 365)
            if fresh and role == "domain_binding":
                publishers.add(source["publisher"])
            evidence.append({**observation, "role": role, "fresh": fresh})
        flags = ["manual_review_required"]
        relationship = exact_relationship(host, legacy, parents)
        if relationship:
            flags.append(relationship)
        if len(publishers) < 2:
            flags.append("fewer_than_two_fresh_domain_publishers")
        if not any(e["role"] == "domain_binding" and e["fresh"] for e in evidence):
            flags.append("no_fresh_independent_domain_reference")
        if not all(e["fresh"] for e in evidence):
            flags.append("stale_evidence")
        result.append({"host": host, "entity": entity, "country": country, "category": category,
                       "scope": "exact", "state": "candidate", "flags": flags,
                       "fresh_domain_publishers": len(publishers),
                       "observations": sorted(evidence, key=lambda e: e["source_id"])})
    return sorted(result, key=lambda row: row["host"]), digest


def review_submissions(path, seed_hosts, legacy, parents):
    if path is None:
        return [], []
    # Deliberately do not strip whitespace, decode URLs, or echo rejected values.
    data = bounded_bytes(path).replace(b"\r\n", b"\n")
    lines = data.split(b"\n")
    if lines[-1] == b"":
        lines.pop()
    require(len(lines) <= MAX_SUBMISSIONS, "too_many_submissions")
    hosts, rejected = Counter(), []
    for line_number, raw in enumerate(lines, 1):
        try:
            hosts[canonical_host(raw.decode("ascii"))] += 1
        except (UnicodeError, ValidationError):
            rejected.append({"line": line_number, "reason": "invalid_host"})
    result = []
    for host, count in sorted(hosts.items()):
        flags = ["untrusted_submission", "manual_review_required"]
        relationship = exact_relationship(host, legacy, parents)
        if relationship:
            flags.append(relationship)
        if host in seed_hosts:
            flags.append("seed_exact_overlap")
        result.append({"host": host, "scope": "exact", "state": "unverified_submission",
                       "submissions": count, "flags": flags})
    return result, rejected


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--as-of", default=datetime.now(timezone.utc).date().isoformat(), help="YYYY-MM-DD (default: UTC today)")
    parser.add_argument("--submissions", type=Path, help="Local file, one bare host per line; keep the report private")
    args = parser.parse_args(argv)
    try:
        as_of = parse_date(args.as_of)
        legacy, legacy_hash, legacy_anomalies = load_legacy()
        parents = {parent for host in legacy for parent in ancestors(host)}
        catalog, catalog_hash = load_sources()
        seeds, seed_hash = seed_review(catalog, as_of, legacy, parents)
        submissions, rejected = review_submissions(args.submissions, {r["host"] for r in seeds}, legacy, parents)
    except (ValueError, OSError, RecursionError, KeyError, TypeError) as exc:
        # Do not expose local paths, malformed input values or JSON snippets.
        reason = str(exc) if isinstance(exc, ValidationError) else "unreadable_or_invalid_input"
        print(f"Candidate review failed: {reason}", file=sys.stderr)
        return 2
    report = {
        "schema_version": 1,
        "artifact_type": "candidate_review_only",
        "as_of": as_of.isoformat(),
        "legacy_source_sha256": legacy_hash,
        "legacy_comparison_notes": legacy_anomalies,
        "candidate_sources_sha256": catalog_hash,
        "seed_source_sha256": seed_hash,
        "summary": {"seed_hosts": len(seeds), "submission_hosts": len(submissions),
                    "rejected_lines": len(rejected), "promoted": 0,
                    "seed_by_category": dict(Counter(row["category"] for row in seeds))},
        "seed_candidates": seeds,
        "submission_candidates": submissions,
        "rejected_submissions": rejected,
    }
    print(json.dumps(report, ensure_ascii=False, indent=2, sort_keys=True))
    return 1 if rejected else 0


if __name__ == "__main__":
    sys.exit(main())
