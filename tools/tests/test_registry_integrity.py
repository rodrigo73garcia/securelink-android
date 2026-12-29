import hashlib, json, re, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
class ReferenceTests(unittest.TestCase):
    def test_reference_consistency(self):
        src = (ROOT / 'android/app/src/main/assets/brands/br.json').read_bytes()
        catalog = json.loads((ROOT / 'trust-registry/registry.br.json').read_text())
        self.assertEqual(hashlib.sha256(src).hexdigest(), catalog['source_sha256'])
        entities = catalog['entities']
        self.assertEqual(len(entities), catalog['entity_count'])
        self.assertEqual(len(entities), len({e['entity_id'] for e in entities}))
        for row, entity in zip(json.loads(src), entities, strict=True):
            names = [row['official_domain'], *row.get('alt_domains', [])]
            self.assertEqual(len(names),len(set(names)),row['name'])
            self.assertEqual(names,[d['domain'] for d in entity['domains']])
            self.assertEqual(entity['legal_name'],row['name'])
            for d in entity['domains']:
                self.assertEqual(d['status'],'provisional')
                self.assertEqual(d['scope'],'exact')
                self.assertLessEqual(len(d['domain']),253)
                self.assertRegex(d['domain'],r'^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$')
