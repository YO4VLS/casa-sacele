# Casa Săcele — Android / DeX

Aplicație Android offline (WebView, min API 24), cu model local privat, compatibilă cu orientare adaptivă și ferestre redimensionabile. Nu include planul proprietății, fotografii, coordonate, entități Home Assistant sau inventar personal. Repository-ul public păstrează exclusiv codul generic și digestul SHA-256 al modelului autorizat. Site-ul existent nu este modificat.

## Instalare
1. Descarcă artefactul APK din workflow-ul Android și instalează-l pe telefon.
2. Descarcă separat fișierul privat `Casa-Sacele-V4-privat.html` din ChatGPT.
3. Pornește aplicația și selectează Import model. Integritatea lui este verificată înainte de executare; este stocat în spațiul privat al aplicației. Nu modifica fișierul HTML (digestul nu ar mai corespunde). Configurația se editează în aplicație și se salvează separat ca JSON.
4. Opțional: HA — configurează entity_id în Inventar, apoi URL HTTPS și token de acces numai pentru citiri GET. Tokenul este folosit doar în sesiune, nu este salvat în proiect. API-ul nu este verificat cu o instanță reală; HTTPS cu certificat de încredere obligatoriu.

## Build
Java 17, Android SDK 35, Gradle 8.9 / AGP 8.7.3. `gradle -p mobile :app:assembleDebug`. CI produce APK de test semnat cu cheia debug, nu versiune de distribuție. Cheia debug a runnerului poate diferi între builduri; pentru actualizări stabile este necesară o cheie de release păstrată privat.

`v4-extension.js`: extensia generică folosită de modelul privat, tur geometric, secțiuni, trasee conceptuale, editor curte, variante locale, citire HA. Necesită nucleul modelului privat; nu include date personale. Nu este un motor de proiectare structurală sau electrică și nu certifică rezultatele simulărilor.
