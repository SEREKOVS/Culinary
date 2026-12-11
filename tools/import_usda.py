#!/usr/bin/env python3
"""Import USDA SR Legacy for explicitly mapped generic ingredients. Missing records stay missing."""
import csv, io, json, zipfile, urllib.request, argparse
from pathlib import Path
from collections import defaultdict
ROOT=Path(__file__).resolve().parents[1]
URL='https://fdc.nal.usda.gov/fdc-datasets/FoodData_Central_sr_legacy_food_csv_2018-04.zip'
# Exact description candidates, no fuzzy matching. Recipe quantity must be edible raw/drained weight.
# ML and pieces need an explicit approximate density / edible weight.
MAP={
'i366':(['Turnips, raw'],1),
'i370':(['Egg, yolk, raw, fresh'],1),
'i371':(['Oil, canola'],0.92),
'i374':(['Beets, cooked, boiled, drained, without salt'],1),
'i375':(['Mushrooms, brown, italian, or crimini, raw'],1),

'i353':(['Bread, french or vienna (includes sourdough)'],1),
'i354':(['Cheese, gruyere'],1),
'i355':(['Vinegar, red wine'],1.01),
'i356':(['Apples, raw, without skin'],1),
'i357':(['Sugars, brown'],1),
'i359':(['Jams and preserves'],1),
'i362':(['Spices, marjoram, dried'],1),

'i342':(['Bulgur, dry'],1),
'i346':(['Spices, allspice, ground'],1),
'i347':(['Squash, winter, butternut, raw'],1),

'i333':(['Raisins, seedless'],1),
'i334':(['Blackberries, raw'],1),
'i335':(['Tofu, soft, prepared with calcium sulfate and magnesium chloride (nigari)'],1),
'i337':(['Orange juice, raw'],1.04),
'i338':(['Applesauce, canned, unsweetened, without added ascorbic acid'],1),
'i339':(['Blackberries, frozen, unsweetened'],1),

'i323':(['Pasta, dry, enriched'],1),
'i324':(['Pasta, whole-wheat, dry'],1),
'i326':(['Peanut butter, smooth style, without salt'],1),
'i329':(['Spices, ginger, ground'],1),
'i331':(['Cabbage, chinese (pak-choi), raw'],1),
'i332':(['Butter, without salt'],1),

'i311':(['Spices, pepper, red or cayenne'],1),
'i312':(['Brussels sprouts, raw'],1),
'i314':(['Sugars, brown'],1),
'i315':(['Spices, mustard seed, ground'],1),
'i318':(['Pasta, cooked, enriched, without added salt'],1),

'i301':(['Soy protein, textured, dry'],1),
'i305':(['Plums, dried (prunes), uncooked'],1),
'i309':(['Cornstarch'],1),

'i288':(['Egg, yolk, raw, fresh'],17),
'i292':(['Chicken, ground, raw'],1),
'i296':(['Spices, pepper, black'],1),
'i297':(['Peppers, sweet, yellow, raw'],1),

'i271':(['Chives, raw'],1),
'i272':(['Spearmint, fresh'],1),
'i274':(['English muffins, plain, unenriched, without calcium propionate (includes sourdough)'],1),
'i275':(['English muffins, whole-wheat'],1),
'i276':(['Fish, tuna, light, canned in water, drained solids'],1),
'i277':(['Fish, salmon, pink, canned, drained solids'],1),
'i278':(['Wild rice, cooked'],1),
'i279':(['Mung beans, mature seeds, cooked, boiled, without salt'],1),
'i280':(['Oil, corn, industrial and retail, all purpose salad or cooking'],0.92),
'i281':(['Pasta, whole-wheat, dry'],1),
'i282':(['Cheese, mozzarella, part skim milk'],1),
'i284':(['Corn, sweet, yellow, frozen, kernels cut off cob, unprepared'],1),

'i256':(['Squash, summer, yellow, raw'],1),
'i257':(['Olives, pickled, canned or bottled, green'],1),
'i259':(['Cheese, cheddar, reduced fat'],1),
'i260':(['Pasta, whole-wheat, dry'],1),
'i261':(['Pasta, whole-wheat, dry'],1),
'i263':(['Squash, winter, butternut, frozen, unprepared'],1),
'i264':(['Milk, canned, evaporated, nonfat'],1.07),
'i266':(['Peppers, sweet, green, raw'],1),

'i235':(['Rice, brown, long-grain, instant, dry'],1),
'i238':(['Vinegar, balsamic'],1.06),
'i239':(['Lettuce, cos or romaine, raw'],1),
'i240':(['Milk, lowfat, fluid, 1% milkfat, with added vitamin A and vitamin D'],1.03),
'i241':(['Pineapple, canned, juice pack, drained solids'],1),
'i242':(['Vanilla extract'],0.95),
'i243':(['Waterchestnuts, chinese, canned, solids and liquids'],1),
'i244':(['Rice, brown, long-grain, cooked'],1),
'i246':(['Bread, pita, whole-wheat'],1),
'i247':(['Broccoli, cooked, boiled, drained, without salt'],1),
'i249':(['Wheat flour, whole-grain'],1),
'i250':(['Leavening agents, baking soda'],1),
'i251':(['Wheat flour, white, bread, enriched'],1),
'i252':(['Blueberries, frozen, unsweetened'],1),
'i253':(['Water, tap, drinking'],1),

'i210':(['Beans, pink, mature seeds, raw'],1),
'i211':(['Plantains, raw'],1),
'i212':(['Raisins, golden, seedless'],1),
'i213':(['Cranberries, dried, sweetened'],1),
'i216':(['Milk, buttermilk, fluid, cultured, lowfat'],1.03),
'i218':(['Spices, pepper, white'],1),
'i219':(['Spices, onion powder'],1),
'i221':(['Spices, parsley, dried'],1),
'i222':(['Chicken, broilers or fryers, breast, meat only, cooked, roasted'],1),
'i225':(['Nuts, pine nuts, dried'],1),
'i226':(['Spices, nutmeg, ground'],1),
'i227':(['Tomato products, canned, sauce, no salt added'],1),
'i228':(['Capers, canned'],1),
'i232':(['Spices, basil, dried'],1),
'i233':(['Seeds, sunflower seed kernels, dried'],1),

'i185':(['Fish, tilapia, raw'],1),'i186':(['Onions, red, raw'],1),
'i188':(['Lemon juice, raw'],1.03),'i189':(['Lime juice, raw'],1.03),
'i192':(['Mushrooms, shiitake, raw'],1),'i195':(['Spices, dill weed, dried'],1),
'i197':(['Spices, garlic powder'],1),'i198':(['Celery, raw'],1),
'i199':(['Yogurt, plain, skim milk'],1),
'i200':(['Fish, tuna, fresh, yellowfin, raw'],1),
'i202':(['Olives, ripe, canned (small-extra large)'],1),
'i208':(['Spinach, frozen, chopped or leaf, unprepared'],1),

'i001':(['Potatoes, flesh and skin, raw'],1),
'i002':(['Onions, raw'],1),'i003':(['Carrots, raw'],1),'i004':(['Celeriac, raw'],1),
'i005':(['Parsnips, raw'],1),'i006':(['Peppers, sweet, red, raw'],1),
'i007':(['Tomatoes, red, ripe, raw, year round average'],1),'i008':(['Cucumber, with peel, raw'],1),
'i009':(['Cabbage, raw'],1),'i010':(['Cabbage, red, raw'],1),'i011':(['Squash, summer, zucchini, includes skin, raw'],1),
'i012':(['Eggplant, raw'],1),'i013':(['Garlic, raw'],1),'i014':(['Leeks, (bulb and lower leaf-portion), raw'],1),
'i015':(['Broccoli, raw'],1),'i016':(['Cauliflower, raw'],1),'i017':(['Spinach, raw'],1),
'i019':(['Mushrooms, white, raw'],1),'i020':(['Peas, green, raw'],1),'i021':(['Beans, snap, green, raw'],1),
'i022':(['Beets, raw'],1),'i023':(['Radishes, raw'],1),'i025':(['Sweet potato, raw, unprepared'],1),
'i026':(['Pumpkin, raw'],1),'i027':(['Asparagus, raw'],1),'i028':(['Onions, spring or scallions (includes tops and bulb), raw'],1),
'i033':(['Apples, raw, with skin'],1),'i034':(['Pears, raw'],1),'i035':(['Bananas, raw'],1),
'i036':(['Oranges, raw, all commercial varieties'],1),'i037':(['Lemons, raw, without peel'],1),
'i039':(['Kiwifruit, green, raw'],1),'i040':(['Grapes, red or green (European type, such as Thompson seedless), raw'],1),
'i041':(['Strawberries, raw'],1),'i042':(['Blueberries, raw'],1),'i043':(['Raspberries, raw'],1),
'i044':(['Plums, raw'],1),'i045':(['Peaches, yellow, raw'],1),'i046':(['Apricots, raw'],1),
'i047':(['Watermelon, raw'],1),'i049':(['Avocados, raw, all commercial varieties'],1),
'i050':(['Pineapple, raw, all varieties'],1),'i051':(['Mangos, raw'],1),
'i054':(['Chicken, broilers or fryers, breast, meat only, raw'],1),
'i059':(['Beef, ground, 90% lean meat / 10% fat, raw'],1),
'i070':(['Fish, salmon, Atlantic, farmed, raw'],1),'i071':(['Fish, cod, Atlantic, raw'],1),
'i077':(['Yogurt, plain, whole milk'],1),'i078':(['Yogurt, Greek, plain, whole milk'],1),
'i084':(['Cheese, parmesan, hard'],1),'i085':(['Butter, salted'],1),
'i087':(['Rice, white, long-grain, regular, raw, unenriched'],1),
'i088':(['Pasta, dry, enriched'],1),'i089':(['Spaghetti, dry, enriched'],1),
'i090':(['Wheat flour, white, all-purpose, enriched, bleached'],1),
'i092':(['Cereals, oats, regular and quick, not fortified, dry','Oats'],1),
'i093':(['Bread, white, commercially prepared (includes soft bread crumbs)'],1),
'i094':(['Bread crumbs, dry, grated, plain'],1),
'i095':(['Couscous, dry'],1),'i096':(['Bulgur, dry'],1),'i097':(['Quinoa, uncooked'],1),
'i103':(['Lentils, raw'],1),'i104':(['Chickpeas (garbanzo beans, bengal gram), mature seeds, canned, drained solids'],1),
'i105':(['Beans, white, mature seeds, raw'],1),'i109':(['Tofu, raw, firm, prepared with calcium sulfate'],1),
'i110':(['Salt, table'],1),'i111':(['Spices, pepper, black'],1),'i112':(['Spices, paprika'],1),
'i113':(['Spices, thyme, dried'],1),'i114':(['Spices, oregano, dried'],1),
'i115':(['Basil, fresh'],1),'i116':(['Dill weed, fresh'],1),'i117':(['Parsley, fresh'],1),
'i120':(['Spices, cinnamon, ground'],1),'i123':(['Spices, turmeric, ground'],1),
'i125':(['Ginger root, raw'],1),'i126':(['Sugars, granulated'],1),'i127':(['Honey'],1),
'i129':(['Seeds, sesame seeds, whole, dried'],1),'i130':(['Nuts, walnuts, english'],1),
'i131':(['Nuts, almonds'],1),'i132':(['Peanuts, all types, raw'],1),
'i135':(['Cocoa, dry powder, unsweetened'],1),'i136':(['Leavening agents, baking powder, double-acting, sodium aluminum sulfate'],1),
'i137':(['Tomato products, canned, puree, without salt added'],1),'i138':(['Tomato products, canned, paste, without salt added'],1),
'i144':(['Milk, reduced fat, fluid, 2% milkfat, with added vitamin A and vitamin D'],1.03),
'i145':(['Oil, sunflower, linoleic (less than 60%)','Oil, sunflower, high oleic (70% and over)'],0.92),
'i146':(['Oil, olive, salad or cooking'],0.91),'i147':(['Vinegar, distilled'],1.0),
'i148':(['Soy sauce made from soy and wheat (shoyu)'],1.16),
'i150':(['Water, tap, drinking'],1.0),'i152':(['Egg, whole, raw, fresh'],50),
'i156':(['Rice noodles, dry'],1),'i157':(['Chickpea flour (besan)'],1),
'i162':(['Cheese, cheddar'],1),'i163':(['Cheese, feta'],1),'i164':(['Cheese, ricotta, whole milk'],1),
'i166':(['Spices, cumin seed'],1),'i167':(['Coriander (cilantro) leaves, raw'],1),
'i171':(['Syrups, maple'],1),'i174':(['Seeds, sesame butter, tahini, from roasted and toasted kernels (most common type)'],1),
'i182':(['Limes, raw'],1),
}
FIELDS={'1008':'kcal','1003':'protein','1005':'carbs','1004':'fat','1079':'fiber','1093':'sodium_mg'}
def read_csv(z,name):
    names=[p for p in z.namelist() if p.rsplit('/',1)[-1]==name]
    if len(names)!=1: raise ValueError(f'Expected one {name}: {names}')
    with z.open(names[0]) as f:
        yield from csv.DictReader(io.TextIOWrapper(f,encoding='utf-8-sig',newline=''))
def build(path):
    with zipfile.ZipFile(path) as z:
        by_desc=defaultdict(list)
        for row in read_csv(z,'food.csv'):
            by_desc[row['description'].casefold()].append(row)
        matched={}
        for iid,(names,factor) in MAP.items():
            for n in names:
                candidates=by_desc[n.casefold()]
                if len(candidates)==1:
                    row=candidates[0];matched[iid]={'fdc_id':row['fdc_id'],'description':row['description'],'grams_per_unit':factor};break
        wanted={x['fdc_id'] for x in matched.values()};values=defaultdict(dict)
        for row in read_csv(z,'food_nutrient.csv'):
            if row['fdc_id'] in wanted and row['nutrient_id'] in FIELDS and row['amount']!='':
                value=float(row['amount'])
                if value>=0: values[row['fdc_id']][FIELDS[row['nutrient_id']]]=value
        records={}
        for iid,row in matched.items():
            v=values[row['fdc_id']]
            if all(k in v for k in ('kcal','protein','carbs','fat')):
                records[iid]={**row,**v}
        return {'source':'USDA FoodData Central SR Legacy, April 2018','source_url':'https://fdc.nal.usda.gov/download-datasets/','basis':'per 100 g edible portion; generic food mapping and volume/piece conversions approximate','ingredients':records}
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--zip',type=Path);args=parser.parse_args()
    path=args.zip or ROOT/'build-data/usda-sr.zip'
    if args.zip is None and not path.exists():
        path.parent.mkdir(parents=True,exist_ok=True)
        with urllib.request.urlopen(URL,timeout=45) as r:
            raw=r.read(30_000_001)
        if len(raw)>30_000_000: raise ValueError('Unexpected archive size')
        path.write_bytes(raw)
    result=build(path)
    out=ROOT/'app/src/main/assets/nutrition.json'
    out.write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    print(f"Imported {len(result['ingredients'])}/{len(MAP)} exact USDA descriptions with core nutrient fields")
if __name__=='__main__':main()
