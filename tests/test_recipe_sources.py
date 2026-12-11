import json,re,unittest
from pathlib import Path
ASSETS=Path(__file__).resolve().parents[1]/'app/src/main/assets'
def load(name):
    return json.loads((ASSETS/name).read_text(encoding='utf-8'))
class RecipeSourcesTest(unittest.TestCase):
    def test_source_links_and_reference_nutrition(self):
        recipes={r['id']:r for r in load('catalog.json')['recipes']}
        sources=load('recipe_sources.json')['recipes']
        self.assertEqual(len(sources),141)
        for rid,s in sources.items():
            self.assertIn(rid,recipes)
            self.assertTrue(s['url'].startswith('https://'))
            self.assertTrue(s['publisher'])
            self.assertTrue(s['note'])
            self.assertEqual(recipes[rid]['review'],'draft')
            for k,v in (s.get('reference_nutrition') or {}).items():
                self.assertIsInstance(v,(int,float))
                self.assertGreaterEqual(v,0)
    def test_side_dishes_are_separate(self):
        recipes=load('catalog.json')['recipes']
        sides=[r for r in recipes if r['meal']=='garnitura']
        self.assertEqual(len(sides),30)
        self.assertEqual({r['id'] for r in sides},{'r136','r137','r138','r141','r144','r153','r158','r160','r162','r163','r165','r169','r174','r191','r193','r196','r197','r227','r228','r237','r238','r240','r248','r249','r251','r253','r254','r265','r266','r267'})
    def test_sauces_separate(self):
        recipes=load('catalog.json')['recipes']
        self.assertEqual({r['id'] for r in recipes if r['meal']=='sos'},{'r221','r232','r233'})
if __name__=='__main__':unittest.main()
