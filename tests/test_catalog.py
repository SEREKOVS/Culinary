import json, tempfile, unittest, sqlite3, sys
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'tools'))
from build_db import build
class CatalogTest(unittest.TestCase):
    def setUp(self):
        self.data=json.loads((ROOT/'app/src/main/assets/catalog.json').read_text(encoding='utf-8'))
    def test_counts(self):
        self.assertEqual(len(self.data['recipes']),267)
        self.assertEqual(len(self.data['ingredients']),384)
        self.assertEqual(len(self.data['cuisines']),29)
        self.assertEqual(sum(len(r['ingredients']) for r in self.data['recipes']),2118)
    def test_references(self):
        ids={x['id'] for x in self.data['ingredients']}
        cuisines={x['id'] for x in self.data['cuisines']}
        for r in self.data['recipes']:
            self.assertIn(r['cuisine'],cuisines)
            self.assertGreater(r['minutes'],0)
            self.assertTrue(r['steps'])
            self.assertGreater(r['servings'],0)
            for x in r['ingredients']:
                self.assertIn(x['id'],ids)
                self.assertGreater(x['quantity'],0)
    def test_sqlite(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'test.sqlite3'
            counts=build(p)
            self.assertEqual(counts['recipes'],267)
            self.assertEqual(counts['products'],0)
            self.assertEqual(counts['price_observations'],0)
            with self.assertRaises(FileExistsError): build(p)
            with sqlite3.connect(p) as c:
                self.assertEqual(c.execute("SELECT COUNT(*) FROM recipes WHERE cuisine='mx'").fetchone()[0],10)
if __name__=='__main__': unittest.main()
