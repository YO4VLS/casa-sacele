# Casa Săcele V9 — Android / DeX
Aplicație Android offline (WebView verificat pentru model, dashboard și navigare Android nativă, min API 24), adaptabilă pentru telefon și ferestre DeX. Repository-ul public nu conține planul proprietății, fotografii, coordonate, entități HA sau inventar personal. Modelul privat autorizat se distribuie separat și este verificat prin SHA-256. Site-ul existent nu este modificat.

## Instalare și migrare
- Instalează APK beta din CI (applicationId separat de V4/V5/V6/V7/V8). Importă originalul `Casa-Sacele-V9-privat.html`; nu modifica fișierul HTML. Exportă configurația JSON din V8 și import-o în V9 din Proiecte pentru migrare. Modelele V4/V5/V6/V7/V8 sunt acceptate ca legacy, Casa Live necesită V9.
- HA: URL HTTPS și token de sesiune în Setări; asociere de entități, citiri la cerere și control explicit numai light/switch cu confirmare nativă. Verifică dispozitivul fizic. Fără comenzi în fundal. Nu salvăm tokenul.

## V6
- Fotografii comprimate locale (max 8/proiect, 640px și circa 78KB JPEG fiecare). Camera nativă folosește miniatura trimisă de aplicația camerei; pentru calitate mai mare, alege din galerie; imaginile comprimate sunt incluse în JSON, fără upload.
- Măsurare foto planară cu patru puncte și referință de dimensiune cunoscută; estimare, nu LiDAR, nu scanare automată 3D, nu modificare automată a releveului.
- Flux camera_proxy_stream MJPEG și camera_proxy snapshot via HA HTTPS, fără redirect. Cadrele sunt afișate la maximum 2/s; se opresc la părăsirea modulului sau activității. Depinde de suportul integrației HA. Fără RTSP/HLS/WebRTC direct, nu s-a testat cu Tapo/Frigate real.
- Model termic RC per cameră, ipoteze UA, capacitate și putere utilă, exterior constant, posibilitate de inițializare din senzor HA. Nu este model termic validat; fără cuplare între camere, fără estimarea automată a puterii sobei.
- Export GeoJSON local de antene și parametri RF, coordonate manuale ale originii WGS84. Radio Propagation Lab contract v1 propune GeoJSON, importul în versiunea curentă neconfirmat. Nu transmite sau calculează propagare.
## V7 — Studio 3D
- Perspectivă cu rotație, zoom, pereți întregi sau secționați, vedere interioară din centrul camerei și plan editabil cu drag.
- Mobilier parametric, materiale și pardoseli procedurale, culori de iluminare, dimensiuni și rotații la 90°. Mobilierul poate fi deplasat în camera sa; sobele rămân fixe în studio.
- Studio folosește Canvas 2D cu proiecție perspectivă și sortare pe adâncime (nu PBR, fără coliziuni între mobile sau lumină fizică). Materialele sunt ilustrative; geometria existentă rămâne aproximativă. Modul vechi 3D și modulele V6 rămân disponibile.

## V8 — releveu, tur și renovare
- Fotografiere ghidată prin modulul V6, asociere manuală de fotografie comprimata cu un perete, cote introduse manual și starea verificării. Reper desenat pe planul peretelui, nu texturare calibrată sau scanare 3D metrică.
- Tur la persoana întâi, poziție virtuală și deplasare cu verificare simplificată a pereților/golurilor; fără coliziuni mobilier, senzori de poziție sau AR.
- Poziție solară conform formulelor NOAA Global Solar Position Calculations (https://gml.noaa.gov/grad/solcalc/solareqns.PDF), latitudine/longitudine și fus explicit. Proiecții geometrice pe podea prin ferestre exterioare, considerând grosimea zidului; nu includ obstacole, reflexii, transmisie, suprapuneri sau validarea orientării.
- Comparație de finisaje înainte/după fără duplicarea geometriei, calcul suprafețe pereți nete, tavan, pardoseală, plintă, costuri unitare manuale și export CSV. Nu reprezintă deviz validat sau recomandare pentru chirpici.

## V9 — Casa Live
- Monitorizare activă numai la cererea utilizatorului, în prim-plan, prin GET /api/states HTTPS la 15/30/60 s după finalizarea cererii precedente, fără suprapunerea cererilor. Nu este WebSocket sau monitorizare în fundal. Sesiunea rămâne în memoria aplicației, nu în JSON. Modelul primește numai starea, unitatea, denumirea și momentul actualizării.
- Asociere manuală a entităților HA cu încăperi sau inventar, marcaje în plan/perspectivă (fără ocluzie), alertă vizuală la praguri sau valoarea brută on. Nu înlocuiește un sistem de alarmare. Rețea/radio bazate exclusiv pe entități deja disponibile în HA; fără scanare sau transmisie.
- Ultima citire este separată de ultima schimbare a entității; valorile istorice/devansate nu sunt prezentate drept live. Jurnal local limitat la maximum 2000 de mostre, export CSV, salvare explicită sau autosalvare opțională a întregului proiect. Camera folosește fluxul MJPEG/fotograma HA disponibilă, fără upload.
- REST API: https://developers.home-assistant.io/docs/api/rest/. V9 live este read-only; comenzile explicite disponibile în modulele vechi rămân separate.

## Build
Java 17, Android SDK 35, Gradle 8.9 / AGP 8.7.3. `gradle -p mobile :app:assembleDebug`. CI produce APK de test semnat debug. Cheia debug a runnerului poate diferi între builduri; pentru actualizări stabile este necesară o cheie de release păstrată privat. Extensiile v4/v5/v6/v7/v8/v9 sunt cod generic fără date personale și necesită modelul privat verificat.

## V10 — Property workspace

The private V10 model is imported locally, not committed to this public repository.
The Android beta accepts V4–V10 model hashes. V10 is installed separately from V9; export the previous JSON configuration, import the V10 model and then import the JSON configuration to migrate compatible data.

- Local 2D and schematic 3D site editor, existing/proposed objects, dimensions, orientation, location and independent scenario copies.
- PV nominal capacity and geometric direct-sun shading samples; not a calibrated energy yield model.
- Local radio line of sight, ideal free-space loss and midpoint Fresnel clearance; no terrain, diffraction, Longley–Rice or measured coverage.
- Electrical, network and coax routes, length reserve and editable unit cost/loss.
- Local GeoJSON antenna and proposed RadioLinkSpec JSON export; receiving importer not verified.
- Existing V9 Home Assistant read-only polling retained.
- Geometry, overlap and placement warnings are schematic and not construction/permit verification. No passwords, exact coordinates or real equipment positions in public source.

## V11 — Operations and portable backup
- Work ledger: quantity, unit price, labor, payments, status, due date, CSV.
- One-day hourly energy balance (assumed direct irradiance and V10 geometry, explicit AC charge/discharge efficiency and limits, reserve SOC). No weather forecast, electrical sizing or battery chemistry model.
- Local read-only outdoor HA sensors, 30 s polling while open, stale indicators; no background safety alarms.
- Manually calibrated photograph wireframe projection of V10 proposed objects; not live ARCore, depth sensing, or measured alignment.
- Launch Radio & IoT Control Center by verified package names; existing RF file exports remain manual, no receiving importer verified.
- Portable unencrypted private JSON backup (up to 4 MB) of editable model, embedded photos, saved data and independently stored variants. Keep original private HTML separately. No HA secrets, external attachments or volatile live streams. Restore validates and rolls back on write failure; separate beta APK.
- Startup restore deferred until module validation dependencies initialized. Prior model versions remain supported.
