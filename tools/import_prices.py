#!/usr/bin/env python3
"""Import authorized price observations. Does not fetch or claim live store inventory."""
import argparse,csv,datetime,json,sqlite3
from pathlib import Path
from decimal import Decimal
ROOT=Path(__file__).resolve().parents[1]
FIELDS={'ingredient_id','chain','store_id','product_id','product_name','pack_quantity','unit','price_lei','observed_at','source_url'}
def load(path,catalog):
    ingredients={x['id']:x for x in catalog['ingredients']}
    stores=set(catalog['stores']);out=[];seen=set()
    with path.open(encoding='utf-8-sig',newline='') as f:
        reader=csv.DictReader(f)
        if not FIELDS.issubset(reader.fieldnames or []):raise ValueError('Missing required columns: '+str(FIELDS-set(reader.fieldnames or [])))
        for n,r in enumerate(reader,2):
            i=ingredients.get(r['ingredient_id'])
            if not i or r['chain'] not in stores or i['unit']!=r['unit']:raise ValueError(f'line {n}: ingredient, chain or unit mismatch')
            date=datetime.date.fromisoformat(r['observed_at'])
            if date>datetime.date.today():raise ValueError(f'line {n}: future date')
            price=Decimal(r['price_lei']);qty=Decimal(r['pack_quantity'])
            if not price.is_finite() or not qty.is_finite() or price<=0 or qty<=0 or price*100!=int(price*100):raise ValueError(f'line {n}: invalid price or pack')
            if not r['source_url'].startswith('https://') or not r['store_id'].strip() or not r['product_id'].strip() or not r['product_name'].strip():raise ValueError(f'line {n}: missing provenance')
            key=(r['ingredient_id'],r['chain'],r['store_id'],r['product_id'],str(date))
            if key in seen:raise ValueError(f'line {n}: duplicate observation')
            seen.add(key);out.append({**r,'price_bani':int(price*100),'pack_quantity':float(qty),'observed_at':str(date)})
    return {'version':1,'kind':'dated_observations_not_live','records':out}
def main():
    p=argparse.ArgumentParser();p.add_argument('csv',type=Path);p.add_argument('--authorized',action='store_true');p.add_argument('--out',type=Path,default=ROOT/'build-data/price_observations.json');args=p.parse_args()
    if not args.authorized:p.error('Confirm you have permission to reuse and redistribute this data with --authorized')
    catalog=json.loads((ROOT/'app/src/main/assets/catalog.json').read_text(encoding='utf-8'))
    data=load(args.csv,catalog);args.out.parent.mkdir(parents=True,exist_ok=True);args.out.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8')
    print(f"Imported {len(data['records'])} dated observations. No live stock or full basket guarantee.")
if __name__=='__main__':main()
