# Casa Săcele V5 — Android / DeX

Aplicație Android offline (WebView verificat pentru model, dashboard și navigare Android nativă, min API 24), adaptabilă pentru telefon și ferestre DeX. Repository-ul public nu conține planul proprietății, fotografii, coordonate, entități HA sau inventar personal. Modelul privat autorizat se distribuie separat și este verificat prin SHA-256. Site-ul existent nu este modificat.

## Instalare și migrare
1. Descarcă APK-ul beta din workflow-ul Android și instalează-l pe telefon. V5 folosește un applicationId separat, pentru a putea coexista cu V4 semnat debug.
2. Importă separat `Casa-Sacele-V5-privat.html` original. Aplicația verifică digestul înainte de executare; fișierul rămâne în spațiul privat al aplicației. Nu modifica HTML-ul.
3. Pentru migrare, exportă configurația JSON din V4 și import-o în V5 din Proiecte. Geometria și inventarul nu sunt publicate. V4 este acceptat ca model legacy, dar e necesar V5 pentru navigarea completă.
4. Opțional: HA — configurează sesiunea HTTPS în Setări, citește entitățile, asociază senzori în module. Tokenul este folosit doar în sesiune, nu este salvat în proiect. Control explicit numai light/switch, cu două confirmări native; alte domenii blocate. Verifică fizic dispozitivul înainte de confirmare. Nu există automatizări sau comenzi în fundal. Citirile și comenzile nu au fost testate cu o instanță reală.

## Module
Dashboard Android, model V4, inventar, inspecție/mentenanță și referințe foto, devize/CSV, entități HA, meteo/energie/temperaturi din senzori, istoric local al ultimelor 500 de citiri, scenarii. Simulările RF/termice, conurile camerelor și turul geometric moștenite nu sunt măsurători efective; fluxurile video, scanarea camerei și modelul termic dinamic sunt pentru dezvoltare ulterioară.

## Build
Java 17, Android SDK 35, Gradle 8.9 / AGP 8.7.3. `gradle -p mobile :app:assembleDebug`. CI produce APK de test semnat debug. Cheia debug a runnerului poate diferi între builduri; pentru actualizări stabile este necesară o cheie de release păstrată privat.

`v4-extension.js` și `v5-extension.js`: extensiile generice ale modelului privat. Necesită nucleul HTML verificat; nu includ datele personale. Nu reprezintă un motor de proiectare structurală sau electrică.
