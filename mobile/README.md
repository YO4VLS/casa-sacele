# Casa Săcele V6 — Android / DeX
Aplicație Android offline (WebView verificat pentru model, dashboard și navigare Android nativă, min API 24), adaptabilă pentru telefon și ferestre DeX. Repository-ul public nu conține planul proprietății, fotografii, coordonate, entități HA sau inventar personal. Modelul privat autorizat se distribuie separat și este verificat prin SHA-256. Site-ul existent nu este modificat.

## Instalare și migrare
- Instalează APK beta din CI (applicationId separat de V4/V5). Importă originalul `Casa-Sacele-V6-privat.html`; nu modifica fișierul HTML. Exportă configurația JSON din V5 și import-o în V6 din Proiecte pentru migrare. Modelele V4/V5 sunt acceptate ca legacy, dar noile module necesită V6.
- HA: URL HTTPS și token de sesiune în Setări; asociere de entități, citiri la cerere și control explicit numai light/switch cu confirmare nativă. Verifică dispozitivul fizic. Fără comenzi în fundal. Nu salvăm tokenul.

## V6
- Fotografii comprimate locale (max 8/proiect, 640px și circa 78KB JPEG fiecare). Camera nativă folosește miniatura trimisă de aplicația camerei; pentru calitate mai mare, alege din galerie; imaginile comprimate sunt incluse în JSON, fără upload.
- Măsurare foto planară cu patru puncte și referință de dimensiune cunoscută; estimare, nu LiDAR, nu scanare automată 3D, nu modificare automată a releveului.
- Flux camera_proxy_stream MJPEG și camera_proxy snapshot via HA HTTPS, fără redirect. Cadrele sunt afișate la maximum 2/s; se opresc la părăsirea modulului sau activității. Depinde de suportul integrației HA. Fără RTSP/HLS/WebRTC direct, nu s-a testat cu Tapo/Frigate real.
- Model termic RC per cameră, ipoteze UA, capacitate și putere utilă, exterior constant, posibilitate de inițializare din senzor HA. Nu este model termic validat; fără cuplare între camere, fără estimarea automată a puterii sobei.
- Export GeoJSON local de antene și parametri RF, coordonate manuale ale originii WGS84. Radio Propagation Lab contract v1 propune GeoJSON, importul în versiunea curentă neconfirmat. Nu transmite sau calculează propagare.
- Motor 3D V5 păstrat; upgrading grafic și scanare automată necesită o etapă separată.

## Build
Java 17, Android SDK 35, Gradle 8.9 / AGP 8.7.3. `gradle -p mobile :app:assembleDebug`. CI produce APK de test semnat debug. Cheia debug a runnerului poate diferi între builduri; pentru actualizări stabile este necesară o cheie de release păstrată privat. Extensiile v4/v5/v6 sunt cod generic fără date personale și necesită modelul privat verificat.
