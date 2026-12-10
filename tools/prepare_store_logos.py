#!/usr/bin/env python3
"""Only explicit retailer assets. Never select a site's first logo or partner icon."""
import hashlib, io, json, urllib.parse, urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from PIL import Image, ImageOps
import cairosvg
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/main/assets/stores'
OUT.mkdir(parents=True,exist_ok=True)
FILES={
 0:['Lidl-Logo.svg','Lidl logo.png'],
 1:['Kaufland Logo.svg','Kaufland.png','Logo Kaufland.svg'],
 2:['Pennylogo.svg','Penny-Logo.svg','Penny Market logo 2014.png'],
 3:['Logo PROFI nou OK.png','Profi Logo.jpg'],
 4:['Le Carrefour.png','Carrefour International.jpg'],
 5:['Auchan Retail logo.svg','Auchan wordmark.svg'],
 7:['Logo selgros 2024.svg','Selgros.jpg'],
 8:['Logo METRO.svg','Metro Cash & Carry (logo).png','METRO Cash&Carry.png'],
}
HEAD={'User-Agent':'CulinaryAndroid/0.5 (https://github.com/SEREKOVS/Culinary; retailer identity)'}
def get(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers=HEAD),timeout=10) as r:
        raw=r.read(8_000_001)
        if len(raw)>8_000_000: raise ValueError('Asset too large')
        return raw
def process(pair):
    ix,names=pair
    for name in names:
        name=name.replace(' ','_');d=hashlib.md5(name.encode()).hexdigest();encoded=urllib.parse.quote(name,safe='')
        url=f'https://upload.wikimedia.org/wikipedia/commons/{d[0]}/{d[:2]}/{encoded}'
        try:
            raw=get(url)
            if name.lower().endswith('.svg'):
                raw=cairosvg.svg2png(bytestring=raw,output_width=360,unsafe=False)
            with Image.open(io.BytesIO(raw)) as im:
                im=ImageOps.exif_transpose(im).convert('RGBA');im.thumbnail((360,200),Image.Resampling.LANCZOS)
                im.save(OUT/f'{ix}.png')
            return str(ix),{'source':'https://commons.wikimedia.org/wiki/File:'+encoded,'asset_url':url,'note':'Retailer trademark; identification only; confirm rights before release.'}
        except Exception as e: print('Unavailable',ix,name,str(e))
    return str(ix),None
for old in OUT.glob('*.png'): old.unlink()
with ThreadPoolExecutor(max_workers=5) as pool:
    results=dict(pool.map(process,FILES.items()))
credits={k:v for k,v in results.items() if v}
(OUT/'sources.json').write_text(json.dumps(credits,ensure_ascii=False,indent=2),encoding='utf-8')
print(f'Packaged {len(credits)}/10 explicit store marks; missing stores use text only')
