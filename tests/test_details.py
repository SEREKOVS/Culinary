import json,re,unittest,sys,csv,tempfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'tools'))
from import_prices import load,FIELDS
class DetailTest(unittest.TestCase):
    def setUp(self):
        self.catalog=json.loads((ROOT/'app/src/main/assets/catalog.json').read_text(encoding='utf-8'))
        self.recipes={r['id']:r for r in self.catalog['recipes']}
        self.details=json.loads((ROOT/'app/src/main/assets/detailed_recipes.json').read_text(encoding='utf-8'))['recipes']
    def test_details_reference_exact_ingredients(self):
        self.assertEqual(set(self.details),set(self.recipes))
        for rid,detail in self.details.items():
            r=self.recipes[rid]
            self.assertGreaterEqual(len(detail['steps']),3)
            self.assertEqual(set(re.findall(r'\{(i\d+)\}',' '.join(detail['steps']))),{i['id'] for i in r['ingredients']},rid)
    def test_price_input_rejects_wrong_unit(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'bad.csv'
            with p.open('w',newline='',encoding='utf-8') as f:
                w=csv.DictWriter(f,fieldnames=sorted(FIELDS));w.writeheader()
                w.writerow({'ingredient_id':'i001','chain':'Lidl','store_id':'test','product_id':'test','product_name':'test','pack_quantity':'1','unit':'ml','price_lei':'1.00','observed_at':'2020-01-01','source_url':'https://example.com'})
            with self.assertRaises(ValueError):load(p,self.catalog)
if __name__=='__main__':unittest.main()
