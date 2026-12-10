#!/usr/bin/env python3
"""Package retailer identification marks. No affiliation implied; review trademark rights before release."""
import hashlib, io, json, urllib.parse, urllib.request, re
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from PIL import Image, ImageOps
import cairosvg
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/main/assets/stores'
OUT.mkdir(parents=True,exist_ok=True)
# Wikimedia file pages; artwork rights and trademark restrictions are separate.
COMMONS={
 0:('Lidl-Logo.svg','https://commons.wikimedia.org/wiki/File:Lidl-Logo.svg'),
 1:('Kaufland Logo.svg','https://commons.wikimedia.org/wiki/File:Kaufland_Logo.svg'),
 2:('Penny-Logo.svg','https://commons.wikimedia.org/wiki/File:Penny-Logo.svg'),
 3:('Logo PROFI nou OK.png','https://commons.wikimedia.org/wiki/File:Logo_PROFI_nou_OK.png'),
 5:('Auchan Retail logo.svg','https://commons.wikimedia.org/wiki/File:Auchan_Retail_logo.svg'),
 7:('Logo selgros 2024.svg','https://commons.wikimedia.org/wiki/File:Logo_selgros_2024.svg'),
 8:('Logo METRO.svg','https://commons.wikimedia.org/wiki/File:Logo_METRO.svg'),
}
# For remaining retailers use their own published site icon or header logo when available.
SITES={0:'https://www.lidl.ro/',1:'https://www.kaufland.ro/',2:'https://www.penny.ro/',3:'https://www.profi.ro/',4:'https://carrefour.ro/',5:'https://www.auchan.ro/',6:'https://www.mega-image.ro/',7:'https://www.selgros.ro/',8:'https://www.metro.ro/',9:'https://www.supeco.ro/'}
HEAD={'User-Agent':'CulinaryAndroid/0.3 (https://github.com/SEREKOVS/Culinary; store identification)'}
def get(url):
    if not url.startswith('https://'): raise ValueError('Expected HTTPS')
    with urllib.request.urlopen(urllib.request.Request(url,headers=HEAD),timeout=10) as r:
        raw=r.read(8_000_001)
        if len(raw)>8_000_000: raise ValueError('Asset too large')
        return raw,r.headers.get('Content-Type','')
def image(raw,mime,url):
    if 'svg' in mime or url.lower().split('?')[0].endswith('.svg') or b'<svg' in raw[:500]:
        raw=cairosvg.svg2png(bytestring=raw,output_width=360,unsafe=False)
    with Image.open(io.BytesIO(raw)) as im:
        im=ImageOps.exif_transpose(im).convert('RGBA')
        if im.width<16 or im.height<16: raise ValueError('Icon too small')
        im.thumbnail((360,200),Image.Resampling.LANCZOS)
        return im
def site_candidates(site):
    # Extract the retailer site's own logo candidates, not an arbitrary image search.
    try:
        from html.parser import HTMLParser
        class Parser(HTMLParser):
            def __init__(self): super().__init__();self.logos=[];self.icons=[]
            def handle_starttag(self,tag,attrs):
                a=dict(attrs)
                if tag=='img' and a.get('src') and 'logo' in (' '.join([a.get('alt',''),a.get('class',''),a.get('src','')])).lower(): self.logos.append(a['src'])
                if tag=='link' and 'icon' in a.get('rel','').lower() and a.get('href'): self.icons.append(a['href'])
        p=Parser();p.feed(get(site)[0].decode('utf-8','replace'))
        return [urllib.parse.urljoin(site,x) for x in (p.logos[:3]+p.icons[:3]+['/favicon.ico']) if x and not x.startswith('data:')]
    except Exception: return [urllib.parse.urljoin(site,'/favicon.ico')]
def process(ix):
    candidates=[]
    if ix in COMMONS:
        name,source=COMMONS[ix];name=name.replace(' ','_');d=hashlib.md5(name.encode()).hexdigest();url=f'https://upload.wikimedia.org/wikipedia/commons/{d[0]}/{d[:2]}/{urllib.parse.quote(name,safe="")}'
        candidates.append((url,source))
    candidates += [(url,SITES[ix]) for url in site_candidates(SITES[ix])]
    for url,source in candidates:
        try:
            raw,mime=get(url);im=image(raw,mime,url);im.save(OUT/f'{ix}.png')
            return str(ix),{'source':source,'asset_url':url,'note':'Retailer trademark; identification only; no affiliation; verify commercial use before release.'}
        except Exception as e: print('Asset candidate unavailable',ix,url,str(e))
    print('::warning::No logo available for',ix)
    return str(ix),None
with ThreadPoolExecutor(max_workers=5) as pool:
    results=dict(pool.map(process,SITES))
credits={k:v for k,v in results.items() if v}
(OUT/'sources.json').write_text(json.dumps(credits,ensure_ascii=False,indent=2),encoding='utf-8')
print(f'Packaged {len(credits)}/{len(SITES)} store logos/icons')
