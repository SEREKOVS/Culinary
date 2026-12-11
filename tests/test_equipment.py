import json,unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'app/src/main/assets'
class EquipmentTest(unittest.TestCase):
    def setUp(self):
        self.catalog=json.loads((ASSETS/'catalog.json').read_text(encoding='utf-8'))
        self.equipment=json.loads((ASSETS/'equipment.json').read_text(encoding='utf-8'))
    def test_complete_metadata(self):
        self.assertEqual(set(self.equipment),{r['id'] for r in self.catalog['recipes']})
        for rid,required in self.equipment.items():
            self.assertIsInstance(required,list,rid)
            self.assertEqual(len(required),len(set(required)),rid)
            self.assertLessEqual(set(required),{'stove','oven','blender','stove_or_grill','microwave','airfryer','grill'},rid)
    def test_known_recipes(self):
        self.assertEqual(self.equipment['r002'],['oven'])
        self.assertEqual(self.equipment['r005'],['stove'])
        self.assertEqual(self.equipment['r006'],[])
        self.assertEqual(self.equipment['r033'],['blender'])
        self.assertEqual(set(self.equipment['r018']),{'stove','oven'})
        self.assertEqual(self.equipment['r066'],['stove_or_grill'])
    def test_air_fryer_and_grill(self):
        self.assertEqual(self.equipment['r195'],['airfryer'])
        self.assertEqual(self.equipment['r199'],['airfryer'])
        self.assertEqual(self.equipment['r200'],['grill'])
if __name__=='__main__':unittest.main()
