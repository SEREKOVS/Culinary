#!/usr/bin/env python3
"""Package illustrative, individually attributed Commons photographs for the APK."""
import io, json, time, urllib.parse, urllib.request, re
from html.parser import HTMLParser
from pathlib import Path
from PIL import Image, ImageOps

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
    if license_url.startswith('http://'):
        license_url='https://'+license_url[7:]
    # Do not assume a historical hardcoded attribution is accurate.
    if not re.fullmatch(r'https://creativecommons\.org/(?:licenses/(?:by|by-sa)/(?:2\.0|2\.5|3\.0|4\.0)(?:/[a-z-]+)?|publicdomain/zero/1\.0|publicdomain/mark/1\.0)/?',license_url):
        return None
    author=val('Artist')
    license_name=val('LicenseShortName')
    if not author or not license_name:return None
    if val('Restrictions'):return None
    title=page.get('title','')
    if not title.startswith('File:'):return None
    url=info.get('thumburl') or info.get('url','')
    if urllib.parse.urlparse(url).hostname!='upload.wikimedia.org' or not url.startswith('https://'):return None
    return {'title':title[5:],'author':author,'license':license_name,'license_url':license_url,
            'source':'https://commons.wikimedia.org/wiki/'+urllib.parse.quote(title.replace(' ','_'),safe=':'),
            'attribution':val('Attribution'),'credit':val('Credit'),
            'changes':'Redimensionată și recomprimată. Fotografie ilustrativă, nu a adaptării Culinary.','url':url}
def collect():
    names={name.replace('_',' '):key for key,(name,*_) in FILES.items()}
    result={}
    keys=list(names)
    for start in range(0,len(keys),15):
        batch=keys[start:start+15]
        args={'action':'query','format':'json','formatversion':'2','prop':'imageinfo',
              'iiprop':'url|extmetadata','iiurlwidth':'960','titles':'|'.join('File:'+n for n in batch)}
        try:
            data=json.loads(get('https://commons.wikimedia.org/w/api.php?'+urllib.parse.urlencode(args)))
            for p in data.get('query',{}).get('pages',[]):
                title=p.get('title','')
                key=names.get(title.removeprefix('File:').replace('_',' '))
                if key:
                    m=metadata(p)
                    if m:result[key]=m
        except Exception as exc:
            print('::warning::Commons metadata unavailable:',exc)
        time.sleep(1)
    return result
def main():
    verified=collect()
    credits={}
    for key in FILES:
        dest=OUT/(key+'.jpg')
        # Never retain an old image whose rights cannot currently be verified.
        if dest.exists():dest.unlink()
        m=verified.get(key)
        if not m:
            print('::warning::Skipping unverified Commons image',key)
            continue
        try:
            raw=get(m['url'])
            if len(raw)>25_000_000:raise ValueError('image too large')
            with Image.open(io.BytesIO(raw)) as im:
                img=ImageOps.exif_transpose(im).convert('RGB')
                img.thumbnail((960,960))
                img.save(dest,'JPEG',quality=84,optimize=True)
            credits[key]={k:v for k,v in m.items() if k!='url'}
            print('Packaged',key,m['title'])
        except Exception as exc:
            if dest.exists():dest.unlink()
            print('::warning::Image unavailable',key,str(exc))
        time.sleep(.5)
    (OUT/'credits.json').write_text(json.dumps(credits,ensure_ascii=False,indent=2),encoding='utf-8')
    print(f'Packaged {len(credits)}/{len(FILES)} verified photos')
if __name__=='__main__':main()
