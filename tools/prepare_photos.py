#!/usr/bin/env python3
"""Package illustrative, individually attributed Commons photographs for the APK."""
import hashlib, io, json, time, urllib.parse, urllib.request
from pathlib import Path
from PIL import Image, ImageOps

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/main/assets/photos'
OUT.mkdir(parents=True,exist_ok=True)
# Illustrative dish photos: source attribution and license per file; not photos of our exact recipes.
FILES={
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
HEADERS={'User-Agent':'CulinaryAndroid/0.16 (https://github.com/SEREKOVS/Culinary; recipe image packaging)'}
def get(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers=HEADERS),timeout=15) as response:
        return response.read(25_000_001)
credits={}
for key,(name,author,license,license_url) in FILES.items():
    normalized=name.replace(' ','_')
    digest=hashlib.md5(normalized.encode('utf-8')).hexdigest()
    encoded=urllib.parse.quote(normalized,safe='')
    base=f'https://upload.wikimedia.org/wikipedia/commons/{digest[0]}/{digest[:2]}/{encoded}'
    thumb=f'https://upload.wikimedia.org/wikipedia/commons/thumb/{digest[0]}/{digest[:2]}/{encoded}/960px-{encoded}'
    dest=OUT/(key+'.jpg')
    try:
        if not dest.exists():
            last=None
            for url in (thumb,base):
                try:
                    raw=get(url)
                    with Image.open(io.BytesIO(raw)) as im:
                        img=ImageOps.exif_transpose(im).convert('RGB')
                        img.thumbnail((960,960))
                        img.save(dest,'JPEG',quality=84,optimize=True)
                    break
                except Exception as e:
                    last=e
            else:
                raise RuntimeError(last)
        credits[key]={'title':name,'author':author,'license':license,'license_url':license_url,'source':'https://commons.wikimedia.org/wiki/File:'+encoded,'changes':'Redimensionată și recomprimată; decupaj la afișare. Fotografie ilustrativă.'}
        print('Packaged',key,name)
    except Exception as e:
        print('::warning::Image unavailable',key,str(e))
    time.sleep(0.5)
(OUT/'credits.json').write_text(json.dumps(credits,ensure_ascii=False,indent=2),encoding='utf-8')
print(f'Packaged {len(credits)}/{len(FILES)} photos')
