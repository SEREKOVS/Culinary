# Culinary

Aplicație Android în limba română pentru planificarea meselor și cumpărături inteligente, cu bucătării din toată lumea. Abonament propus: **5 lei/lună**, fără reclame și fără nivel gratuit în producție.

## v0.2.0-dev
- 114 rețete în revizuire, 184 ingrediente, 29 bucătării, 757 relații cantitative, 10 lanțuri de magazine configurate.
- Interfață Android nativă, crem-verde; onboarding în 3 pași (magazin, buget/persoane/zile, Add/Skip), Acasă, Explorează, Meniu, Cumpărături, Profil.
- Căutare fără diacritice, filtre multiple, favorite salvate, rețete cu gramaje ajustabile, instrucțiuni, plan 1–14 zile cu mic dejun, gustare, prânz și cină, listă agregată și bifabilă.
- Selecția de supermarket nu înseamnă acces la produsele lui: prețurile reale nu sunt importate. Simularea de prețuri este opțională, marcată DEMO, fără legătură cu comerciantul. Bugetul nu este garantat în modul real.
- Ecran de abonament demonstrativ; nicio plată efectivă.
- Fotografii ilustrative pentru un subset de 10 rețete, împachetate la compilare dacă sursa este accesibilă. Pentru celelalte, placeholder explicit. Calorii verificate, furnizor de prețuri, motor comercial, conturi și Google Play Billing lipsesc încă. Nu este versiune finală.

## Preferințe și fotografii
Add prioritizează; Skip exclude; rețetele neanalizate pot completa planul. Gustările pot include deserturi. Filtrele și bugetul de simulare pot lăsa mese necompletate. Datele sunt draft, fără verificare nutrițională sau comercială. Fotografiile Commons sunt atribuite individual în aplicație; vezi tools/prepare_photos.py. Nu reprezintă o fotografie a rezultatului exact al rețetei.

## Compilare APK
GitHub Actions → **Build Culinary APK** → selectează rularea → Artifacts → Culinary-debug. Arhiva conține APK debug. Nu este release semnat pentru Play Store.

Local: JDK 17, Android SDK 35, Gradle 8.9:
```sh
python -m pip install Pillow==11.3.0
python tools/prepare_photos.py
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
