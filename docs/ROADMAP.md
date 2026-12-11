# Culinary — plan de producție

## Disponibil în prototip
Catalog local de 261 rețete draft, 382 ingrediente, 29 bucătării, 2090 legături; selectare multiplă, căutare, favorite locale, porții, meniuri 1–14 zile cu 3 sau 4 mese/zi, listă agregată, simulare explicită cu prețuri fictive, profil și ecran de abonament. Aplicația nu colectează date și nu efectuează plăți. Fotografiile sunt momentan înlocuite cu o pictogramă.

## Producție
1. Obține contract de reutilizare comercială și chei API pentru catalog și prețuri. Posibile surse: Oferoo (https://oferoo.ro/), Monitorul Prețurilor (https://monitorulpreturilor.info/), catalog direct al comerciantului. Verifică acoperirea, drepturile de caching, rate limits, prețuri pe magazin, disponibilitate, promoții și cost. Nu utiliza scraping neautorizat.
2. Normalizează SKU, GTIN, marcă, ambalaj, unitate, monedă, preț în bani, locație, momentul observării, condiții. Mapări ingredient–produs aprobate manual, fără inferențe de stoc. Prețurile expirate și cele cu condiții neîndeplinite nu intră în plan.
3. PostgreSQL/backend, actualizări programate, API versionat, migrații, rate limiting, backup, logs fără PII, secret management. Nu publica secrete sau snapshoturi neautorizate.
4. Prețul coșului se calculează în ambalaje întregi; alocă resturile și optimizează varietatea/bugetul; nu promite un cost maxim fără date complete.
5. Nutriție USDA FoodData Central (https://fdc.nal.usda.gov/); Open Food Facts (https://world.openfoodfacts.org/) conform ODbL pentru bază, condiții separate pentru imagini; verifică etichetele, alergeni, cantități, starea crud/gătit. Valori necunoscute nu sunt zero. Rețetele se revizuiesc editorial și practic.
6. Fotografii proprii/licențiate individual pentru preparate și produse; evidență sursă, licență și atribuire. Nu utiliza fotografii de ambalaj care nu corespund SKU.
7. Google Play Billing: produs lunar 5 RON, afișează prețul localizat returnat de Play, validare token server-side, confirmare, restore, grace period, refund, cancel, expiry, Play Console, politici, Data Safety și GDPR. Fără versiune gratuită publică; testul debug nu este un produs comercial.
8. Teste instrumentate, accesibilitate, performanță, verificare pe dispozitiv, signing separat release, AAB, target SDK conform cerințelor Play în momentul lansării, verificare marcă Culinary.
