#!/usr/bin/env python3
"""Package illustrative, individually attributed Commons photographs for the APK."""
import io, json, time, urllib.parse, urllib.request, re, os, hashlib, unicodedata
from html.parser import HTMLParser
from pathlib import Path
from PIL import Image, ImageOps
Image.MAX_IMAGE_PIXELS=40_000_000

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/main/assets/photos'
OUT.mkdir(parents=True,exist_ok=True)
# Illustrative dish photos: source attribution and license per file; not photos of our exact recipes.
FILES={
 'r248':("Mizeria - 2024.03.16.jpg","","",""),
 'r251':("Hasselback Potatoes.jpg","","",""),
 'r234':("French Onion Soup.jpg","","",""),
 'r237':("Gazpacho.jpg","","",""),
 'r238':("Salmorejo.jpg","","",""),
 'r240':("Kartoffelpuffer mit Apfelmus.jpg","","",""),
 'r225':("Mercimek çorbası.jpg","","",""),
 'r227':("فتوش لبناني.jpg","","",""),
 'r232':("Pico de gallo.jpg","","",""),
 'r218':("Dried apple slices.jpg","","",""),
 'r222':("Blueberry muffins, whole and partial.jpg","","",""),
 'r210':("Tofu scr.jpg","","",""),
 'r211':("Asparagus Risotto 001.jpg","","",""),
 'r196':("Sweet potato fries.jpg","","",""),
 'r197':("Roasted Brussels sprouts - December 2023 - Sarah Stierch 01.jpg","","",""),
 'r195':("Home-made chicken wings.jpg","","",""),
 'r188':("Fasole batuta.jpg","Toniher","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r193':("Potato-gratin.jpg","Guido Arnold","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r177':("Ciorba radauteana.jpg","Romaniancook","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r184':(".Ardei umpluti.jpg","Gazela74","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r185':("Salată de vinete.png","AncaMosoiu","CC0 1.0","https://creativecommons.org/publicdomain/zero/1.0/"),
 'r164':("Fish Tacos.jpg","MaxMahem","CC BY-SA 2.0","https://creativecommons.org/licenses/by-sa/2.0/"),
 'r166':("Watermelon & Feta Salad.jpg","Shoshanah","CC BY 2.0","https://creativecommons.org/licenses/by/2.0/"),
 'r168':("Tuna Melt 2.jpg","mosespreciado","CC BY 2.0","https://creativecommons.org/licenses/by/2.0/"),
 'r174':("Quinoa salad (3329169850).jpg","Karen and Brad Emerson","CC BY 2.0","https://creativecommons.org/licenses/by/2.0/"),
 'r161':("Butternut Squash Soup.jpg","Visitor7","CC BY-SA 3.0","https://creativecommons.org/licenses/by-sa/3.0/"),
 'r148':("Lentil soup.jpg","Gaurav Dhwaj Khadka","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r149':("Red beans and rice.jpg","Paul Goyette","CC BY-SA 2.0","https://creativecommons.org/licenses/by-sa/2.0/"),
 'r151':("Mango smoothie homemade.jpg","Shafana jasmine","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r127':("Baked salmon with dill and lemon.jpg","MOs810","CC BY-SA 3.0","https://creativecommons.org/licenses/by-sa/3.0/"),
 'r142':("Flickr sa ku ra 10556400--Chicken salad.jpg","sakura","CC BY 2.0","https://creativecommons.org/licenses/by/2.0/"),
 'r143':("Minestrone 001.JPG","Arnaud 25","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r147':("Yogurt parfait.jpg","Fatimah Bello","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r092':("Chicken teriyaki closeup.JPG","BrokenSphere","CC BY-SA 3.0","https://creativecommons.org/licenses/by-sa/3.0/"),
 'r101':("ButterChicken.jpg","Interesting009","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r066':("Greek souvlaki.jpg","NikosLikomitros","CC0 1.0","https://creativecommons.org/publicdomain/zero/1.0/"),
 'r012':("GreekSalad.jpg","Action st","CC BY-SA 3.0","https://creativecommons.org/licenses/by-sa/3.0/"),
 'r030':("Fruit Salad.jpg","athulvis","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r033':("Hummus.jpg","Donovan Govan","CC BY-SA 3.0","https://creativecommons.org/licenses/by-sa/3.0/"),
 'r037':("Shakshuka picture.jpg","Agustina Cordo","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r057':("Ratatouille 001.jpg","Arnaud 25","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r095':("Fried rice with egg.jpg","ProjectManhattan","CC BY-SA 3.0","https://creativecommons.org/licenses/by-sa/3.0/"),
 'r100':("Chana-masala.jpg","Yugaljoshi","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r103':("Shrimp Pad Thai 2026-09-11 classic 01.jpg","P1898","CC BY 4.0","https://creativecommons.org/licenses/by/4.0/"),
 'r113':("Avocado toast.jpg","Pequeño mar","CC BY-SA 4.0","https://creativecommons.org/licenses/by-sa/4.0/"),
 'r001':('Ciorbă cu perișoare.jpg','Sacha47','CC BY-SA 4.0','https://creativecommons.org/licenses/by-sa/4.0/'),
 'r002':('Chicken and potatoes.jpg','Biser Todorov','CC BY 4.0','https://creativecommons.org/licenses/by/4.0/'),
 'r003':('Bolognese spaghetti.jpg','Linason Blessing','CC BY 4.0','https://creativecommons.org/licenses/by/4.0/'),
 'r005':('Banana oatmeal.jpg','Shisma','CC BY 4.0','https://creativecommons.org/licenses/by/4.0/'),
 'r045':('PizzaMargherita.jpg','SIG SG 510','CC0 1.0','https://creativecommons.org/publicdomain/zero/1.0/'),
 'r048':('Roast chicken tacos.jpg','ProtoplasmaKid','CC BY-SA 4.0','https://creativecommons.org/licenses/by-sa/4.0/'),
 'r050':('Guacamole with Homemade Tortilla Chips.jpg','Robert Loescher','CC BY-SA 4.0','https://creativecommons.org/licenses/by-sa/4.0/'),
 'r052':('American panecakes.jpg','Hortensja Bukietowa','CC BY-SA 4.0','https://creativecommons.org/licenses/by-sa/4.0/'),
 'r053':('Cheeseburger.jpg','Renee Comet / National Cancer Institute','Public domain','https://creativecommons.org/publicdomain/mark/1.0/'),
 'r065':('Greek yoghurt with honey.jpg','ProjectManhattan','CC BY-SA 3.0','https://creativecommons.org/licenses/by-sa/3.0/'),
}
HEADERS={'User-Agent':'CulinaryAndroid/0.22 (https://github.com/SEREKOVS/Culinary; recipe image packaging)'}
def get(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers=HEADERS),timeout=15) as response:
        return response.read(25_000_001)
class PlainText(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts=[]
    def handle_data(self,data):
        self.parts.append(data)
def clean(value):
    p=PlainText()
    p.feed(str(value or ''))
    return ' '.join(' '.join(p.parts).split())[:1000]
def metadata(page):
    info=page.get('imageinfo',[])
    if not info or page.get('missing') is not None:
        return None
    info=info[0]
    ext=info.get('extmetadata',{})
    def val(k):return clean(ext.get(k,{}).get('value',''))
    license_url=val('LicenseUrl')
    license_url=re.sub(r'/deed\.[A-Za-z-]+/?$', '/', license_url)
    if license_url.startswith('http://'):
        license_url='https://'+license_url[7:]
    # Do not assume a historical hardcoded attribution is accurate.
    if not re.fullmatch(r'https://creativecommons\.org/(?:licenses/(?:by|by-sa)/(?:2\.0|2\.5|3\.0|4\.0)(?:/[a-z-]+)?|publicdomain/zero/1\.0|publicdomain/mark/1\.0)/?',license_url):
        return None
    author=val('Artist')
    license_name=val('LicenseShortName')
    if not author or not license_name:return None
    if val('Restrictions').casefold() not in ('','none','no restrictions'):return None
    title=page.get('title','')
    if not title.startswith('File:'):return None
    url=info.get('thumburl') or info.get('url','')
    if urllib.parse.urlparse(url).hostname!='upload.wikimedia.org' or not url.startswith('https://'):return None
    return {'title':title[5:],'author':author,'license':license_name,'license_url':license_url,
            'source':'https://commons.wikimedia.org/wiki/'+urllib.parse.quote(title.replace(' ','_'),safe=':'),
            'attribution':val('Attribution'),'credit':val('Credit'),
            'description':val('ImageDescription'), 'changes':'Redimensionată și recomprimată. Fotografie ilustrativă, nu a adaptării Culinary.','url':url}
def norm(value):
    return ' '.join(value.replace('_',' ').split()).casefold()

def api(host, args):
    return json.loads(get('https://'+host+'/w/api.php?'+urllib.parse.urlencode(args)))

def canonical(title, aliases):
    key=norm(title);seen=set()
    while key in aliases and key not in seen:
        seen.add(key);key=aliases[key]
    return key

def article_files():
    sources=json.loads((ROOT/'tools/photo_articles.json').read_text(encoding='utf-8'))
    result={}
    for lang in sorted(set(v[0] for v in sources.values())):
        entries={k:v[1] for k,v in sources.items() if v[0]==lang}
        titles=list(dict.fromkeys(entries.values()))
        for start in range(0,len(titles),20):
            batch=titles[start:start+20]
            try:
                q=api(lang+'.wikipedia.org',{'action':'query','format':'json','formatversion':'2','prop':'pageimages','piprop':'name','pilicense':'free','redirects':'1','titles':'|'.join(batch)}).get('query',{})
                aliases={norm(x['from']):norm(x['to']) for x in q.get('normalized',[])+q.get('redirects',[])}
                for page in q.get('pages',[]):
                    name=page.get('pageimage')
                    if not name or not re.search(r'\.(?:jpe?g|png|webp)$',name,re.I) or page.get('missing') is not None:continue
                    for key,title in entries.items():
                        if title in batch and canonical(title,aliases)==norm(page.get('title','')):result[key]=name
            except Exception as exc:print('::warning::Article image lookup unavailable:',lang,exc)
            time.sleep(.25)
    return result

def collect(candidates):
    names=list(dict.fromkeys(n for choices in candidates.values() for n in choices))
    result={}
    for start in range(0,len(names),12):
        batch=names[start:start+12]
        try:
            q=api('commons.wikimedia.org',{'action':'query','format':'json','formatversion':'2','prop':'imageinfo','iiprop':'url|extmetadata|mime','iiurlwidth':'800','redirects':'1','titles':'|'.join('File:'+n for n in batch)}).get('query',{})
            aliases={norm(x['from']):norm(x['to']) for x in q.get('normalized',[])+q.get('redirects',[])}
            pages={norm(p.get('title','')):p for p in q.get('pages',[])}
            for name in batch:
                page=pages.get(canonical('File:'+name,aliases))
                if page:
                    m=metadata(page)
                    if m:result[name]=m
        except Exception as exc:print('::warning::Commons metadata unavailable:',exc)
        time.sleep(.25)
    return result

def words(value):
    value=unicodedata.normalize('NFKD',value.casefold())
    value=''.join(c for c in value if not unicodedata.combining(c))
    return set(re.findall(r'[a-z0-9]+',value))

# Require meaningful dish/ingredient evidence, not merely a keyword in a category.
def matching(query, info):
    required=words(query)
    if not required:return False
    actual=words(info.get('title','')+' '+info.get('description',''))
    synonyms={'omelette':{'omelet','omelett'},'yogurt':{'yoghurt','yogourt'},'chickpeas':{'chickpea','garbanzo','garbanzos'},'chickpea':{'chickpeas','garbanzo','garbanzos'},'potatoes':{'potato'},'potato':{'potatoes'},'beans':{'bean'},'bean':{'beans'},'noodles':{'noodle'},'mushrooms':{'mushroom'},'mushroom':{'mushrooms'},'pancakes':{'pancake'},'pepper':{'peppers','capsicum'},'peppers':{'pepper','capsicum'},'tomato':{'tomatoes'},'tomatoes':{'tomato'},'egg':{'eggs'},'eggs':{'egg'},'koftesi':{'koftesi','kofte'},'ciorba':{'ciorba'},'dhal':{'dal','daal'},'dal':{'dhal','daal'},'tacos':{'taco'},'taco':{'tacos'},'crepes':{'crepe'},'rice':{'rice','pilaf','pilav'},'cheese':{'cheese','branza','cheddar','parmesan','mozzarella'},'salad':{'salad','salata'},'cream':{'cream','smantana'},'baked':{'baked','roasted','oven'}}
    return all(token in actual or bool(synonyms.get(token,set()) & actual) for token in required)

def search_dish(query):
    # No automatic broadening: skip if the file title/description does not support all terms.
    try:
        q=api('commons.wikimedia.org',{'action':'query','format':'json','formatversion':'2','generator':'search','gsrnamespace':'6','gsrlimit':'10','gsrsearch':query+' filetype:bitmap','prop':'imageinfo','iiprop':'url|extmetadata|mime','iiurlwidth':'800'}).get('query',{})
        pages=sorted(q.get('pages',[]),key=lambda page:page.get('index',999))
        for page in pages:
            m=metadata(page)
            if m and matching(query,m):yield m
    except Exception as exc:print('::warning::Dish search unavailable:',query,exc)
    time.sleep(.25)

def save_image(key,m,credits,used,recipes,kind):
    if m['source'] in used:return False
    dest=OUT/(key+'.jpg')
    try:
        raw=get(m['url'])
        if len(raw)>25_000_000:raise ValueError('image too large')
        with Image.open(io.BytesIO(raw)) as im:
            img=ImageOps.exif_transpose(im).convert('RGB')
            if min(img.size)<220:raise ValueError('resolution too low')
            img.thumbnail((800,800))
            img.save(dest,'JPEG',quality=82,optimize=True)
        credits[key]={k:v for k,v in m.items() if k not in ('url','description')}
        credits[key].update({'recipe_title':recipes[key],'selection':kind,'sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
        used.add(m['source'])
        print('Packaged',key,recipes[key],m['title'])
        return True
    except Exception as exc:
        if dest.exists():dest.unlink()
        print('::warning::Image unavailable',key,str(exc))
        return False

def cached(recipes):
    credits={};used=set()
    try:
        old=json.loads((OUT/'credits.json').read_text(encoding='utf-8'))
    except Exception:return credits,used
    for key,m in old.items():
        dest=OUT/(key+'.jpg')
        try:
            if key not in recipes or m.get('recipe_title')!=recipes[key] or m.get('source') in used:continue
            if not m.get('author') or not m.get('license') or not m.get('source','').startswith('https://commons.wikimedia.org/wiki/File:'):continue
            if not re.fullmatch(r'https://creativecommons\.org/(?:licenses/(?:by|by-sa)/(?:2\.0|2\.5|3\.0|4\.0)(?:/[a-z-]+)?|publicdomain/zero/1\.0|publicdomain/mark/1\.0)/?',m.get('license_url','')):continue
            if hashlib.sha256(dest.read_bytes()).hexdigest()!=m.get('sha256'):continue
            with Image.open(dest) as im:im.verify()
            credits[key]=m;used.add(m['source'])
        except Exception:continue
    return credits,used

def main():
    catalog=json.loads((ROOT/'app/src/main/assets/catalog.json').read_text(encoding='utf-8'))
    recipes={r['id']:r['title'] for r in catalog['recipes']}
    queries=json.loads((ROOT/'tools/photo_queries.json').read_text(encoding='utf-8'))
    exact=json.loads((ROOT/'tools/photo_exact.json').read_text(encoding='utf-8'))
    credits,used=cached(recipes)
    candidates={key:[name] for key,(name,*_) in FILES.items() if key in recipes and key not in credits}
    for key,names in exact.items():
        if key in recipes and key not in credits:candidates.setdefault(key,[]).extend(n for n in names if n not in candidates.get(key,[]))
    for key,name in article_files().items():
        if key in recipes and key not in credits and name not in candidates.setdefault(key,[]):candidates[key].append(name)
    verified=collect(candidates)
    for key in recipes:
        if key in credits:continue
        for name in candidates.get(key,[]):
            m=verified.get(name)
            if m and save_image(key,m,credits,used,recipes,'named-file-or-article'):break
        if key in credits:continue
        if key in queries:
            for m in search_dish(queries[key]):
                if save_image(key,m,credits,used,recipes,'title-description-match'):break
        if key not in credits:print('::warning::No verified photo',key,recipes[key])
    for path in OUT.glob('r*.jpg'):
        if path.stem not in credits:path.unlink()
    (OUT/'credits.json').write_text(json.dumps(credits,ensure_ascii=False,indent=2),encoding='utf-8')
    report={'total':len(recipes),'packaged':len(credits),'candidate_recipes':len(set(candidates)|set(queries)|set(credits)),'missing':[{'id':k,'title':v} for k,v in recipes.items() if k not in credits]}
    (ROOT/'photo_coverage.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    print(f"Packaged {len(credits)}/{len(recipes)} recipe photos (verified attribution and downloaded files)")
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'],'a',encoding='utf-8') as f:f.write(f"### Recipe photos\n\nPackaged **{len(credits)}/{len(recipes)}**. Remaining: **{len(recipes)-len(credits)}**.\n")
if __name__=='__main__':main()
