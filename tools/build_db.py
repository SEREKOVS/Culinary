#!/usr/bin/env python3
"""Build a fresh SQLite seed from the Android catalog; never replace production data."""
import argparse, json, sqlite3
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def build(path):
    if path.exists(): raise FileExistsError(f"Refusing to overwrite {path}")
    path.parent.mkdir(parents=True,exist_ok=True)
    data=json.loads((ROOT/'app/src/main/assets/catalog.json').read_text(encoding='utf-8'))
    with sqlite3.connect(path) as con:
        con.executescript((ROOT/'db/schema.sql').read_text(encoding='utf-8'))
        con.executemany("INSERT INTO ingredients(id,name,category,unit,allergens) VALUES(:id,:name,:category,:unit,:allergens)",data['ingredients'])
        con.executemany("INSERT INTO cuisines VALUES(:id,:name,:region)",data['cuisines'])
        con.executemany("INSERT INTO chains(name) VALUES(?)",[(x,) for x in data['stores']])
        for r in data['recipes']:
            con.execute("INSERT INTO recipes VALUES(:id,:title,:meal,:servings,:minutes,:steps,:review,:cuisine)",r)
            con.executemany("INSERT INTO recipe_ingredients VALUES(?,?,?)",[(r['id'],x['id'],x['quantity']) for x in r['ingredients']])
        assert con.execute("PRAGMA integrity_check").fetchone()[0]=='ok'
        assert con.execute("PRAGMA foreign_key_check").fetchall()==[]
        return {t:con.execute("SELECT COUNT(*) FROM "+t).fetchone()[0] for t in ('recipes','ingredients','cuisines','recipe_ingredients','chains','products','price_observations')}
if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('--db',type=Path,default=ROOT/'db/culinary.sqlite3')
    print(build(p.parse_args().db))
