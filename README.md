# Culinary

Aplicație Android în limba română pentru planificarea meselor și cumpărături inteligente, cu bucătării din toată lumea. Abonament propus: **5 lei/lună**, fără reclame și fără nivel gratuit în producție.

## v0.23.2-dev
- 267 rețete în revizuire, 384 ingrediente, 29 bucătării, 2118 relații cantitative, 10 lanțuri de magazine configurate.
- Interfață Android nativă, crem-verde; onboarding în 8 pași (magazin, buget, obiective, bucătării, stil alimentar, profil opțional, echipamente, ritm de gătit), Acasă, Explorează, Meniu, Cumpărături, Profil.
- Căutare fără diacritice, filtre multiple, favorite salvate, rețete cu gramaje ajustabile, instrucțiuni, plan 1–14 zile, 3 sau 4 mese pe zi la alegere, listă agregată și bifabilă.
- Selecția de supermarket nu înseamnă acces la produsele lui: prețurile reale nu sunt importate. Simularea de prețuri este opțională, marcată DEMO, fără legătură cu comerciantul. Bugetul nu este garantat în modul real.
- Ecran de abonament demonstrativ; nicio plată efectivă.
- 55 fotografii candidate; ultima compilare documentată a acceptat 4. Pentru celelalte, placeholder explicit. Nutriția USDA este parțială; furnizorul de prețuri, motorul comercial, conturile și Google Play Billing lipsesc încă. Nu este versiune finală.

## Preferințe și fotografii
Selecția manuală Add/Skip a fost eliminată. Bucătăriile sunt preferințe, iar completările din alte bucătării sunt marcate. Filtrul alimentar și obiectivele folosesc informațiile orientative ale catalogului. Nu sunt recomandări medicale și nu garantează absența alergenilor. Gustările pot include deserturi. Filtrele și bugetul de simulare pot lăsa mese necompletate. Datele sunt draft, fără verificare nutrițională sau comercială. Fotografiile Commons sunt atribuite individual în aplicație; vezi tools/prepare_photos.py. Nu reprezintă o fotografie a rezultatului exact al rețetei.

## Compilare APK
GitHub Actions → **Build Culinary APK** → selectează rularea → Artifacts → Culinary-debug. Arhiva conține APK debug. Nu este release semnat pentru Play Store.

Local: JDK 17, Android SDK 35, Gradle 8.9:
```sh
python -m pip install Pillow==11.3.0 CairoSVG==2.8.2
python tools/prepare_photos.py
python tools/prepare_store_logos.py
gradle :app:assembleDebug
```
APK: app/build/outputs/apk/debug/app-debug.apk.

## Baza de date
Catalogul JSON este livrat în aplicație pentru funcționare offline. Schema SQLite și seed reproducibil:
```sh
python -m unittest discover -s tests -v
python tools/build_db.py
```
Rezultat: db/culinary.sqlite3. Nu suprascrie o bază existentă. Datele despre produse, prețuri, locații, fotografii și nutriție sunt tabele pregătite, dar goale până la import autorizat. Vezi docs/ROADMAP.md.

## Structură
- app/src/main/assets/catalog.json — catalogul internațional
- app/src/main/java/ro/culinary/app/MainActivity.java — prototip Android
- db/schema.sql — schema normalizată
- tools/build_db.py — construire SQLite
- tests/test_catalog.py — teste de integritate
- .github/workflows/android.yml — compilare și artifact APK

Acest repository este în prezent public; nu include chei API, credentiale sau date comerciale neautorizate. Numele Culinary necesită verificare de marcă. Catalogul propriu este draft; nu există validare culinară exhaustivă.

## Design v0.3
Paletă crem foarte deschis și verde pădure. CTA fix, grilă compactă de magazine cu artwork public identificabil (fallback nume complet), navigare cu pictograme vectoriale, obiective nutriționale orientative, bucătării grupate pe regiuni, plan automat de patru mese/zi, listă pe raioane și progres la bifare. Logourile sunt preluate la build din sursele publice consemnate în assets/stores/sources.json. Unele pot fi indisponibile; nu există afiliere. Verificarea drepturilor de utilizare și a identității grafice este necesară înainte de lansare.

## Design v0.4
Buget: slider 10–2.000 lei, pas 10 lei, editare exactă 1–100.000 lei și cost țintă/persoană/zi. Carduri cu pictograme, fotografii existente pentru bucătării și selecție multiplă, filtre orientative pentru ingrediente de evitat, durată maximă și preferință de repetare. Schimbare individuală a mesei cu recalcularea listei și salvarea planului. Alergenii declarați sunt vizibili în detalii, dar catalogul draft nu garantează siguranța în alergii. Prețurile reale, fotografiile complete și nutriția validată rămân neintegrate.

## v0.5 — integritate vizuală și date culinare
Aliniere grile la marginea superioară, surse logo explicite fără fallback arbitrar către parteneri, fallback la numele magazinului. 22 rețete editoriale proprii cu pași parametrizați după gramajul din catalog; restul sunt draft scurt. Porțiile din detalii sunt independente de plan. Motorul folosește un scor euristic pentru tema culinară zilnică, varietate, priorități, familii de ingrediente și repetări; nu este optimizator medical sau garanție de compatibilitate. Import USDA SR Legacy: `python tools/import_usda.py`; mapări generice și conversii ml/bucăți aproximative; totaluri numai când fiecare ingredient are date. Prețurile reale rămân neintegrate: `python tools/import_prices.py date.csv --authorized` validează observații datate, nu descarcă date și nu le conectează încă la coș. Format CSV: ingredient_id,chain,store_id,product_id,product_name,pack_quantity,unit,price_lei,observed_at,source_url. Nu utiliza fără drepturi de reutilizare. Surse de referință: https://fdc.nal.usda.gov/download-datasets/ și https://monitorulpreturilor.info/Home/ .

## v0.6 — profil și bucătărie
Profil opțional pentru un singur adult (19–78 ani), local în SharedPreferences: vârstă, înălțime, greutate, sex pentru calcul, activitate. Estimare orientativă Mifflin–St Jeor (https://doi.org/10.1093/ajcn/51.2.241), multiplicatori de activitate aproximativi 1.2/1.55/1.725. Nu se calculează deficit automat, nu se recomandă dietă medicală. Ținte manuale opționale de energie/proteine sunt salvate pentru panoul v0.7, nu garantează atingerea lor și nu modifică porțiile familiei. Profilul se poate șterge prin dezactivarea lui. Echipamente vizuale și metadate editoriale pentru 114 rețete; filtre în generare, înlocuire și restaurare, inclusiv rețete fără gătit. Air fryer și microunde sunt opțiuni pentru extindere, fără rețete dedicate. Ingrediente preferate cu scor pozitiv și excluse strict pe ID; nu echivalează cu siguranța pentru alergii. Prețurile reale, acoperirea nutriției și fotografiile complete rămân neintegrate/incomplete. Datele personale nu sunt trimise pe server în acest prototip.

## v0.7 — nutriție zilnică
Panou per zi cu energie și macronutrienți pe porție, progres către reperele opționale de calorii și proteine, detalii pe mese și marcarea datelor incomplete. Totalul zilei este afișat numai dacă toate cele patru mese au date complete. Optimizare euristică în două treceri a combinațiilor zilnice, cu filtre de ingrediente, dietă, timp, echipamente, preferințe culinare și limită de buget în simulare. Țintele personale sunt repere, nu garanții, nu prescripții medicale și nu modifică porțiile individuale ale familiei. Prețurile reale rămân neintegrate; importul USDA poate eșua sau avea mapări lipsă. Testele Java pentru scor și totaluri rulează în CI. Testarea interfeței pe dispozitiv și validarea culinară sunt încă necesare.

## v0.8 — coș de cumpărături și prețuri datate
Calcul cu ambalaje întregi, costul cantității utilizate și restul rămas; bani calculați în unități întregi. Corecție v0.16: cele patru observații Auchan din seed-ul v0.8 au fost eliminate deoarece linkurile nu susțineau verificarea exactă a produselor și prețurilor. Nu trebuie tratate ca prețuri reale. Prețurile manuale sunt locale, pe lanț/ingredient, și au prioritate. Import local JSON prin selectorul Android, formatul `tools/import_prices.py date.csv --authorized`; maximum 1 MB, cu validarea unităților, datei și sursei. Observațiile din diverse magazine ale aceluiași lanț pot diferi; totalul este o estimare, nu garanție de stoc/preț. Datele mai vechi de 30 zile nu intră în total; lipsurile sunt explicite. Nu se declară buget respectat când coșul are date incomplete. Simularea fictivă este dezactivată în UI. Nu există sincronizare comercială automată; este necesar un acord/sursă autorizată pentru acoperirea tuturor produselor. Prețurile nu optimizează automat meniul în această versiune. Teste de matematică Java în CI. Sursa de referință pentru cercetare: https://monitorulpreturilor.info/ .

## v0.9 — catalog și gătit ghidat
126 rețete (16 gustări, dintre care 12 noi), 184 ingrediente, 791 legături rețetă–ingredient. Toate cele 126 au instrucțiuni detaliate editoriale cu referințe la cantități și echipamente; testele verifică exact corespondența ingredientelor, nu gustul, timpul efectiv sau validarea medicală. Rețetele nu au fost testate în bucătărie. Filtre pe tipul mesei, listă bifabilă de ingrediente pregătite, indicator de progres în modul gătit, ajustare porții și credite foto cu link la licență. 19 fișiere foto configurate (9 noi, surse și licențe CC documentate); descărcarea în build poate eșua. Fotografiile sunt ilustrative, nu garanție de aspect final. Fotografiile pentru toate rețetele, verificarea practică a gramajelor și prețurile complete rămân de realizat. Gustările internaționale pot completa meniurile cu bucătării selectate.

## v0.10 — catalog cu proveniență și fotografii proporționale
134 rețete, 208 ingrediente, 860 legături; 8 adaptări după surse oficiale NHLBI/NIH și USDA. `recipe_sources.json` separă valorile publicate pentru rețeta originală de estimările Culinary; conversiile volum/masă și gramajele nespecificate sunt aproximări editoriale. Nu afirmăm că adaptările au fost testate. Politica NHLBI: https://www.nhlbi.nih.gov/about/contact/trademark-branding-and-logo ; fără logo/endorsement. Carduri 4:3, FIT_CENTER fără întindere ori decupaj, numărul de rețete pe bucătărie. Filtre de explorare: pește, fără sare adăugată (allowlist conservator, etichete necesare), sodiu estimat <=140 mg/porție, proteine >=20 g/porție, fibre >=6 g/porție, surse oficiale. Pragurile sunt criterii numerice de căutare, nu declarații nutriționale legale sau recomandări medicale. În plan, preferința de pește crește scorul, iar fără sare adăugată exclude ingredientele incerte; lipsa unei opțiuni rămâne explicită. 22 fotografii configurate pentru descărcare, nu toate rețetele ilustrate; surse Creative Commons și credite existente. Nu se modifică abonamentul. Extinderea catalogului, fotografiile originale, testarea practică și mapările nutriționale suplimentare rămân necesare.

## v0.11 — rețete documentate și garnituri
147 rețete, 234 ingrediente, 975 legături; 21 rețete cu surse oficiale (13 noi adaptate din NHLBI). 5 garnituri separate, neincluse automat ca mese principale. Căutare după ingredient sau titlu, filtre garnituri/deserturi/fotografii, afișare cantități cu până la 3 zecimale. 26 fotografii configurate pentru descărcare, dintre care 4 noi cu licență și autor verificate pe Commons; imaginile sunt ilustrative, nu fotografii ale adaptărilor. 15 mapări USDA suplimentare propuse prin descrieri exacte, nu toate garantat disponibile. Valorile de referință sunt ale surselor, nu ale adaptărilor; gramajele sunt aproximări și necesită testare practică. Se păstrează separarea prețurilor și nutriției incomplete. Fără modificări de abonament. Ținta de 500 de rețete și fotografierea integrală rămân neatinse.

## v0.12 — mic dejun, cereale integrale și leguminoase
157 rețete, 255 ingrediente, 1061 legături; 31 rețete cu surse documentate (10 noi din NHLBI, USDA Standardized Recipes Project și Nutrition.gov). Sursele publicate au porții diferite: valorile originale sunt separate și nu reprezintă analiza adaptării. Rețetele necesită verificare practică; conversiile sunt aproximative. Explorarea catalogului nu mai modifică preferințele meniului, afișează numărul rezultatelor și încarcă câte 30 de carduri. 29 fotografii configurate (3 noi din Commons, licențe și autori verificați), importul poate eșua; imaginile sunt ilustrative. 15 mapări USDA suplimentare, acoperirea efectivă depinde de import. Obiectivul de 500 de rețete și fotografierea integrală nu sunt atinse. Nu se modifică abonamentul.

## v0.13 — varietăți de legume și măsline
163 rețete, 266 ingrediente, 1118 asocieri; 37 rețete cu surse documentate. Șase adaptări NIH/USDA: dovlecei cu cheddar, fusilli integrale cu năut, tocăniță de dovlecei galbeni, supă butternut cu mere, farfalle cu dovlecel și salată de zece legume. Dovlecel verde/zucchini și galben, măsline verzi și Kalamata (Kalamata disponibilă în catalog, fără rețetă dedicată), ingrediente de cereale integrale și condimente. Măslinele în saramură nu sunt clasificate fără sare adăugată. Excluderea dovlecelului generic acoperă și galbenul; excluderea măslinelor generice acoperă variantele negre/verzi/Kalamata. Prima rețetă dedicată microundelor. 30 fotografii configurate (una nouă CC BY-SA 3.0), disponibilitatea efectivă depinde de build. Opt mapări USDA candidate suplimentare. Adaptările sunt aproximative și netestate practic. Nu se modifică abonamentul; catalogul și fotografiile rămân incomplete față de obiectiv.

## v0.14 — pește, fructe de mare și preparate mediteraneene
176 rețete, 287 ingrediente, 1242 asocieri, 50 rețete cu proveniență documentată. 13 adaptări din pagini Nutrition.gov și MedlinePlus consultate direct, inclusiv variante de macrou, ton, cod, somon și creveți, Caprese, orzo și salate. 21 ingrediente noi; variantele de pește conservat nu sunt tratate ca fără sare adăugată. Filtru separat de fructe de mare; extinderea excluderilor la variante de ingrediente. 34 fotografii configurate (4 noi cu licențe și autori verificați în Commons); nu sunt imagini ale preparatelor gătite de Culinary. 12 mapări nutriționale candidate USDA. Cantitățile convertite și porțiile adaptate nu sunt verificate prin gătire; sursele publice nu certifică adaptările sau aprobarea comercială a tuturor materialelor. Numărul de fotografii efectiv descărcate și importul USDA depind de compilare. Nu se modifică abonamentul.

## v0.15 — preparate românești de familie
186 rețete, 299 ingrediente, 1370 asocieri, 60 rețete cu proveniență documentată (21 românești în total). Zece preparate românești noi cu referințe culinare JamilaCuisine; instrucțiuni redactate independent, pe baza ingredientelor și tehnicii culinare, fără preluarea fotografiilor, videoclipurilor sau textelor autorului. Nu se pretinde permisiune comercială pentru materialele originale ori testare a adaptărilor. Gramajele legumelor și condimentelor nespecificate sunt aproximative. 37 fotografii configurate, inclusiv 3 noi din Commons cu licențe și credite separate. Filtrul surselor a fost redenumit pentru a distinge referințele private de cele instituționale. Excluderile de ingrediente acoperă și variantele asociate. Patru mapări USDA candidate noi. Compilarea și descărcarea fotografiilor depind de CI; fără modificări la abonament.

## v0.16 — musaca, fripturi și leguminoase
194 rețete, 309 ingrediente, 1472 asocieri, 68 rețete cu referințe documentate; 28 rețete românești. Opt rețete noi, șapte românești cu referințe JamilaCuisine și una Food Hero/MedlinePlus. Instrucțiuni redactate independent, nu texte sau fotografii copiate. Cantități convertite și porții aproximative; adaptările nu sunt testate practic. Două fotografii ilustrative noi, cu autor și licență CC BY-SA 4.0 documentate (39 configurate în total), descărcarea nu este încă confirmată. Trei mapări USDA candidate. Două garnituri noi. Seed-ul de prețuri a fost golit deoarece cele patru observații anterioare nu puteau fi verificate exact; datele introduse/importate de utilizator sunt păstrate. Fără modificări la abonament.

## v0.17 — air fryer, grătar și mic dejun
204 rețete, 322 ingrediente, 1546 asocieri, 78 rețete cu referințe. Zece rețete noi, cinci dedicate air fryer-ului, o variantă de frigărui la grătar, două pentru mic dejun și două salate. Referințe consultate: Mississippi State University Extension P3578 și MedlinePlus/Food Hero. Cantități și porții adaptate editorial; rețetele nu au fost gătite/testate de Culinary. Temperaturile de siguranță sunt preluate din ghidul FoodSafety.gov. Filtre Air fryer și Grătar, echipamentul afișat în rețetă. 42 fișiere foto candidate (3 noi), nu 42 fotografii garantate: importatorul solicită extmetadata de la Wikimedia Commons, acceptă numai licențe CC BY/BY-SA și domeniu public indicate prin URL permis, autor identificat și fără restricții suplimentare raportate. Fotografiile fără metadate verificabile sunt omise, inclusiv cele vechi; creditul se preia din sursă, nu din valorile vechi introduse manual. Imaginile sunt ilustrative; corespondența vizuală și drepturile comerciale ale altor elemente ale aplicației rămân de revizuit. Cinci mapări USDA candidate. Compilarea finală și numărul fotografiilor împachetate necesită confirmare. Fără modificări la abonament.

## v0.18 — preparate italiene și de inspirație asiatică
214 rețete, 332 ingrediente, 1637 asocieri, 88 referințe culinare documentate. Zece adaptări noi după pagini Food Hero/MedlinePlus și Good Food consultate direct, inclusiv risotto fără vin, penne cu ratatouille, ramen, tofu și paste cu creveți. Instrucțiuni redactate independent; conversii și porții aproximative, fără testare practică. Șase mapări USDA candidate; ultimele date CI v0.17 confirmă 148 ingrediente cu valori de bază și numai 4 fotografii acceptate din 42 candidate. Două fotografii candidate noi cu pagini Commons identificate, supuse verificării la compilare (44 candidate, nu imagini garantate). Nu sunt copiate fotografiile autorilor rețetelor. Nu se modifică abonamentul. Acoperirea foto, drepturile comerciale și verificarea rețetelor necesită muncă suplimentară.

## v0.19 — mic dejun, gustări, deserturi și sosuri
224 rețete, 339 ingrediente, 1703 asocieri, 98 rețete cu referințe. Zece adaptări noi din paginile Food Hero/MedlinePlus consultate direct, inclusiv biscuiți banane-ovăz fără zahăr adăugat, chipsuri de mere, omletă la microunde, smoothie cu tofu, brioșe și muesli. Instrucțiuni redactate independent, cantități aproximative; adaptările nu sunt testate practic. Sosurile sunt categorie separată și nu pot ocupa un loc de masă în generator. Șase mapări USDA candidate și două fotografii Commons candidate (46 în total), acceptate numai la verificarea metadatelor. Nu există acoperire foto completă. Fără modificări la abonament.

## v0.20 — bucătării turcească, grecească, libaneză, indiană și mexicană
233 rețete, 351 ingrediente, 1806 asocieri, 107 rețete cu referințe. Nouă adaptări din pagini consultate direct The Mediterranean Dish, Good Food și Food Hero/MedlinePlus. Instrucțiuni redactate independent, gramaje și porții aproximative; adaptările nu sunt testate practic. Două garnituri și două sosuri noi, fără includerea lor ca mese principale. Trei fotografii candidate Commons identificate prin pagini publice, supuse verificării la compilare (49 candidate, nu imagini garantate). Trei mapări USDA candidate. Fără modificări la abonament.

## v0.21 — preparate franceze, spaniole, germane și britanice
243 rețete, 364 ingrediente, 1902 asocieri, 117 rețete cu referințe. Zece adaptări după pagini Good Food, Turespaña, Just Like Oma și German World consultate direct. Instrucțiuni redactate independent, gramaje și porții aproximative. Adaptările nu sunt testate practic. Trei acompaniamente noi; variante fără vin pentru supă de ceapă și pui chasseur. Șapte mapări USDA candidate. Patru pagini Commons candidate suplimentare, verificate automat la compilare (53 candidate). CI v0.20 confirmă 159 ingrediente cu date USDA și 4 fotografii acceptate din 49; acoperirea foto rămâne insuficientă. Fără modificări la abonament.

## v0.22 — preparate portugheze, ungurești, poloneze și suedeze
251 rețete, 376 ingrediente, 1983 asocieri, 125 referințe. Opt adaptări după pagini VisitPortugal, Good Food și Polish Your Kitchen consultate direct. Instrucțiuni redactate independent, conversii și porții aproximative, fără testare practică; chiftelele de cod sunt o adaptare la cuptor, iar cartofii Hasselback omit sarea. Codul sărat/desărat este exclus din filtrul fără sare adăugată. Șase mapări USDA candidate; batonul de scorțișoară folosit pentru aromatizare nu trebuie contabilizat ca ingredient consumat (maparea este omisă). Două fotografii candidate Commons cu pagini identificate (55 candidate în total); CI v0.21 confirmă doar 4 fotografii acceptate și 166 ingrediente cu date USDA. Acoperirea foto, verificarea practică și datele de preț rămân incomplete. Fără modificări la abonament.

## v0.23 — număr de mese configurabil și catalog
267 rețete, 384 ingrediente, 2118 asocieri, 141 referințe documentate. Alegerea 3 mese (mic dejun, prânz, cină) sau 4 (include gustare) înainte de generare, modificabilă din Meniu, salvată local. Generatorul, înlocuirile, totalurile nutriționale și lista de cumpărături folosesc numărul selectat. Implicit 4 pentru utilizatorii existenți; planurile v0.22 se regenerează. 16 adaptări Food Hero/MedlinePlus, porții și conversii aproximative, fără testare practică; 8 ingrediente noi. Fotografiile și valorile USDA suplimentare rămân de completat. Prioritate: creșterea ritmului de adăugare a rețetelor documentate, fără duplicare și fără a inventa gramaje. Fără modificări la abonament. CI și testarea pe telefon trebuie confirmate.

## v0.23.1 — remediere ANR și pornire
Remediere raportată pe telefon: ecran negru la deschidere și «Culinary nu răspunde» la generare. Inițializarea catalogului și generarea rulează pe executor serial separat de UI, cu ecran crem și indicator de progres; onboarding-ul nu mai generează înainte de configurare. Planul salvat compatibil se restaurează fără optimizare repetată. Filtrarea candidaților se face o dată per tip de masă; scorurile, familiile și nutriția sunt memorate în cache, iar sortarea nu mai recalculează scorurile per comparație. Se păstrează regulile și 3/4 mese. 267 rețete, 384 ingrediente, nicio modificare comercială. Compilarea și testul ANR/timp pe telefon trebuie confirmate.

## Regulă de livrare APK
După compilare reușită, extrage `app-debug.apk` din artifactul `Culinary-debug` și livrează utilizatorului direct fișierul `.apk`, fără ZIP. Verifică rezultatul compilării și existența fișierului înainte de a oferi linkul.

## v0.23.2 — ecran de pregătire a meniului
Ecran dedicat crem-verde cu logo, pictogramă, sumar zile/persoane/mese, trei etape raportate de generator și bară animată. Durată vizuală minimă 5 secunde doar pentru generarea meniului solicitată de utilizator; dacă procesarea durează mai mult, rămâne vizibil până la final. Pornirea normală nu este întârziată artificial. Calculele rămân pe executorul separat, fără sleep pe UI; erorile au buton de reîncercare, iar animațiile și callbackurile sunt curățate la distrugerea activității. 267 rețete și 384 ingrediente, fără schimbări de catalog. Compilarea și aspectul pe dispozitiv necesită confirmare.
