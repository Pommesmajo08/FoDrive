# FoDrive – Projekt- & Übergabedokumentation

Android-App zum Aufzeichnen von Autofahrten: GPS, G-Kräfte, Durchschnittsgeschwindigkeit, 0–100-Messung,
Fahrstil-Score, Verlauf mit Karte, Statistik – plus ein Dashboard für **Android Auto**.
Sprache der App und der Kommunikation mit dem Nutzer: **Deutsch**.

> Stand: 01.12.2026. Dieses Dokument richtet sich an den Nutzer (Weiterarbeit am Heim-PC) **und** an
> einen KI-Agenten, der ohne Vorwissen übernehmen soll.

---

## 1. Schnellstart

```bat
:: Version MIT Android Auto bauen
gradlew.bat assembleFullRelease
:: Ergebnis: app\build\outputs\apk\full\release\app-full-release.apk  (manuell als FoDrive.apk ins Projektroot kopieren)

:: Version OHNE Android Auto („FoDrive Lite“, Paket de.fodrive.app.lite)
gradlew.bat assembleLiteRelease
:: Ergebnis: app\build\outputs\apk\lite\release\app-lite-release.apk  (Kopie: FoDrive-Lite.apk)

:: Testversion parallel zur installierten App (Paket de.fodrive.app.beta, „FoDrive Beta“)
gradlew.bat assembleFullBeta

:: Auf das per USB verbundene Handy installieren
adb install -r FoDrive.apk

:: Absturzprotokoll lesen
adb logcat -d -b crash
```

Unter Git Bash: `./gradlew assembleRelease` und vorher `export JAVA_HOME=...` setzen (siehe unten).

---

## 2. Entwicklungsumgebung

### Auf dem Arbeits-PC (Ausgangszustand)
Windows 11, **kein Android Studio**. Alles ohne Adminrechte in `C:\Users\f.fuehring\AndroidDev\` installiert:

| Komponente | Version | Pfad |
|---|---|---|
| JDK (Eclipse Temurin) | 17.0.21.1 | `AndroidDev\jdk17` |
| Gradle (nur zum Erzeugen des Wrappers) | 8.9 | `AndroidDev\gradle-8.9` |
| Android SDK cmdline-tools | latest (11076708) | `AndroidDev\sdk\cmdline-tools\latest` |
| SDK Platform | android-35 | `AndroidDev\sdk\platforms` |
| Build-Tools | 35.0.0 (+34.0.0, automatisch von AGP nachinstalliert) | `AndroidDev\sdk\build-tools` |
| Platform-Tools (adb) | 37.0.3 | `AndroidDev\sdk\platform-tools` |
| Android Auto Desktop Head Unit (DHU) | 2.0 (`extras;google;auto`) | `AndroidDev\sdk\extras\google\auto` |

Benutzer-Umgebungsvariablen: `JAVA_HOME=C:\Users\f.fuehring\AndroidDev\jdk17`,
`ANDROID_HOME=C:\Users\f.fuehring\AndroidDev\sdk`.
Download-Archive liegen noch in `AndroidDev\downloads` (können gelöscht werden).

### Zuhause einrichten
**Variante A (empfohlen, am einfachsten): Android Studio installieren.**
1. Android Studio installieren, Projektordner öffnen → Studio lädt SDK 35, Build-Tools und ein JDK selbst.
2. Für Android Auto: SDK Manager → Reiter „SDK Tools“ → **„Android Auto Desktop Head Unit Emulator“** anhaken.
3. `local.properties` wird von Studio automatisch angepasst.

**Variante B: wie auf dem Arbeits-PC nur per Kommandozeile** (z. B. für einen KI-Agenten):
```bash
# Ziel z. B. C:\Users\<NAME>\AndroidDev
JDK:      https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse  (zip)
SDK-Tools: https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip
# cmdline-tools MUSS nach  sdk\cmdline-tools\latest\  entpackt werden
export JAVA_HOME=.../jdk17
yes | sdkmanager.bat --licenses          # in Git Bash! (PowerShell-Pipe funktioniert NICHT)
sdkmanager.bat "platform-tools" "platforms;android-35" "build-tools;35.0.0" "extras;google;auto"
```
Gradle selbst muss nicht installiert werden – der Wrapper (`gradlew`) lädt Gradle 8.9 automatisch.

**In jedem Fall anpassen** (enthalten den Benutzernamen `f.fuehring`):
- `local.properties` → `sdk.dir=C\:/Users/<NAME>/AndroidDev/sdk` (Forward-Slashes verwenden! Datei ist in `.gitignore`)
- `tools/android-auto-test.bat` → Variable `SDK` und Pfad zur `dhu-fodrive.ini`

---

## 3. Funktionsumfang

**Handy-App (Jetpack Compose, 4 Tabs + Detailseite):**
- **Fahrt (Live):** pulsierender START-Button; während der Fahrt roter Tacho (animierter Bogen mit Glow,
  mitwachsende Skala, Max- und Limit-Markierung), REC-Anzeige, GPS-Genauigkeit/Satelliten, Distanz, Dauer,
  Fahrzeit, Ø gesamt, Ø in Bewegung, Max, Höhe, Anstieg, Himmelsrichtung, G-Meter mit Spur und Spitzenwerten,
  automatische 0–50/0–100-Messung (Live-„LAUNCH“-Timer), Zähler für harte Manöver, Fahrstil-Score.
- **Verlauf:** Fahrten nach Monat gruppiert, Score-Ring je Fahrt.
- **Fahrtdetail:** dunkle OSM-Karte mit nach Tempo eingefärbter Route (gelb → rot), Geschwindigkeits- und
  Höhenprofil, G-G-Diagramm, Längsbeschleunigung über Zeit, Spritkosten, Umbenennen, Löschen, Export GPX/CSV.
- **Statistik:** Gesamtwerte, km pro Tag (14 Tage), Rekorde.
- **Einstellungen:** Sprache (System/DE/EN/FR/ES/IT), km/h ↔ mph, Bildschirm an lassen, Tempo-Limit + Warnton, Verbrauch, Spritpreis.
- Aufzeichnung als **Foreground Service** (läuft bei ausgeschaltetem Display), Stopp auch aus der Benachrichtigung.
  Abgebrochene Fahrten (App gekillt) werden beim nächsten App-Start repariert.

**Android Auto:** Vollbild-Dashboard (Tacho links, G-Meter + Werte + Kacheln rechts) und dauerhaft
sichtbarer, selbst gezeichneter START/STOPP-Button.

---

## 4. Architektur & Dateien

Paket `de.fodrive.app`, minSdk 26, target/compileSdk 36 (AGP 8.7 mit `android.suppressUnsupportedCompileSdk=36`), Kotlin 2.0.21, AGP 8.7.3, KSP.
Kein ViewModel-Layer – Composables lesen direkt aus `Graph` (Service-Locator) und `LiveState`.

**Produkt-Varianten (Dimension `dist`):** `full` = mit Android Auto (Paket `de.fodrive.app`, „FoDrive“);
`lite` = ohne Android Auto (Paket `de.fodrive.app.lite`, „FoDrive Lite“, parallel installierbar). Beide mit Debug-Key
signiert. Android-Auto-Code, -Manifest und -Ressourcen liegen in `app/src/full/`, alles andere in `app/src/main/`.
`androidx.car.app` ist `fullImplementation`. Build-Typ `beta` (beide Varianten) = Paket `.beta`, Name „FoDrive Beta“.
**Die App wird nicht im Play Store veröffentlicht** (Entscheidung des Nutzers) – kein Upload-Schlüssel, kein AAB.

| Datei | Zweck |
|---|---|
| `FoDriveApp.kt` | Application: `Graph.init`, Notification-Channel, osmdroid-Konfiguration, Reparatur unterbrochener Fahrten |
| `MainActivity.kt` | Edge-to-Edge, Navigation (navigation-compose, String-Routen: `live`, `history`, `stats`, `settings`, `trip/{id}`), schwarz-rote Bottom-Bar |
| `data/Database.kt` | Room: `Trip` (Aggregatwerte), `TrackPoint` (1 Hz: lat/lon/alt/speed/bearing/accuracy/gLong/gLat), `TripDao`, `AppDatabase` (v1, keine Migrationen) |
| `data/Settings.kt` | `AppSettings` + `SettingsRepo` (SharedPreferences → StateFlow), `Graph`-Objekt (db + settings) |
| `tracking/TrackingService.kt` | Foreground Service (Typ location): LocationManager-GPS 1 Hz, GNSS-Status, Sensoren (GRAVITY + LINEAR_ACCELERATION, Fallback ACCELEROMETER), WakeLock, Warnton, DB-Schreiben (serieller IO-Dispatcher, Batches à 10 Punkte + alle 30 s), Benachrichtigung |
| `tracking/TripRecorder.kt` | Reine Rechenlogik einer Fahrt (keine Android-Abhängigkeiten) – Distanz, Zeiten, Maxima, Höhenmeter, 0–50/0–100, harte Manöver, Score |
| `tracking/GForceEstimator.kt` | Lageunabhängige Längs-/Querbeschleunigung (siehe 5.) |
| `tracking/LiveState.kt` | `LiveSnapshot` + globaler `StateFlow` – Brücke Service ↔ UI ↔ Android Auto |
| `ui/theme/Theme.kt` | Farbpalette, `RacingFont`, Typografie, `scoreColor()` – immer Dark Theme |
| `ui/Components.kt` | `racingCard()`, `SectionCard`, `SectionTitle`, `ScreenTitle`, `StatTile`, `StatGrid`, `ScoreBadge` (Ring), `RedButton` |
| `ui/Gauge.kt` | Compose-Tacho `SpeedGauge` |
| `ui/GMeter.kt` | Compose-G-Meter |
| `ui/Charts.kt` | `LineChart`, `GGDiagram`, `BarChart` (Canvas + TextMeasurer, keine Chart-Library) |
| `ui/TripMap.kt` | osmdroid-`MapView` in `AndroidView`, dunkler ColorMatrix-Filter, Route nach Tempo eingefärbt |
| `ui/LiveScreen.kt`, `HistoryScreen.kt`, `TripDetailScreen.kt`, `StatsScreen.kt`, `SettingsScreen.kt` | Screens |
| `util/Util.kt` | `G`-Konstante, `Geo` (Haversine, Winkeldifferenz, Kompass), `Fmt` (Formatierung passend zur App-Sprache) |
| `util/Lang.kt` | App-Sprache: `Lang.options`, `Lang.code` (aus Einstellungen), `Lang.wrap(context)`, `Lang.Res` (für CarContext) |
| `res/values*/strings.xml` | Alle UI-Texte. `values/` = Englisch (Fallback), `values-de/`, `-fr/`, `-es/`, `-it/` |
| `util/Exporter.kt` | GPX/CSV in `cacheDir/exports`, Teilen über FileProvider |
| `util/Backup.kt` | Backup/Restore: GZIP-JSON (`.fodrive`), gestreamt mit `JsonWriter`/`JsonReader`; Import überspringt Fahrten mit gleicher `startTime`, übernimmt Einstellungen (außer Sprache) |
| `ui/CompareScreen.kt` | Fahrtenvergleich (Route `compare/{a}/{b}`): VS-Kopf, `RoutesMap` (A rot, B weiß), `MultiLineChart` Tempo über Strecke, `CompareRow` mit gespiegelten Balken und Gewinner-Hervorhebung |
| `widget/FoDriveWidget.kt` | Home-Screen-Widget (klassische RemoteViews, `res/layout/widget_fodrive.xml`, `res/xml/widget_info.xml`): Leerlauf = letzte Fahrt, Aufnahme = Live-Tempo; Button startet/stoppt `TrackingService` per PendingIntent. Aktualisierung aus `FoDriveApp.keepWidgetUpdated()` |
| `res/values/bools.xml` | `has_android_auto` = false (main) / true (`src/full/res/values/bools.xml`) – blendet die Android-Auto-Einstellungen in der Lite-Version aus |
| `full: car/FoDriveCarService.kt` | `CarAppService` (Kategorie NAVIGATION, `ALLOW_ALL_HOSTS_VALIDATOR`) + `FoDriveSession` |
| `full: car/DashboardScreen.kt` | `NavigationTemplate` mit ActionStrip (Start/Stopp), registriert den SurfaceCallback, Berechtigungen/Start des Service |
| `full: car/DashboardRenderer.kt` | `SurfaceCallback`: zeichnet mit `android.graphics.Canvas` bei ~30 fps Tacho, G-Meter, Kacheln und den Button; `onClick(x, y)` löst Start/Stopp aus |
| `tools/android-auto-test.bat`, `tools/dhu-fodrive.ini` | Startet die DHU (adb forward 5277, 1280×720, Touch). Kopie liegt als „Android Auto Test.bat“ auf dem Desktop |
| `FoDrive.apk` | Zuletzt gebaute Release-APK mit Android Auto (`full`, Debug-Key) |
| `FoDrive-Lite.apk` | Zuletzt gebaute Release-APK ohne Android Auto (`lite`, Debug-Key) |
| `README.md`, `docs/banner.svg` | Projekt-README im Racing-Look auf **Englisch** (für GitHub, inkl. „Built with AI“ und Lizenz); Banner ist ein handgebautes SVG mit Tacho, ebenfalls englisch |
| `LICENSE`, `NOTICE` | Apache License 2.0 (Originaltext von apache.org, nicht verändern) + NOTICE mit Urheber „Pommesmajo08“, KI-Hinweis und Pflicht zur Kennzeichnung bei Weiterentwicklungen |

**Bibliotheken:** Compose BOM 2024.12.01 (Material3, material-icons-extended), activity-compose 1.9.3,
lifecycle 2.8.7, navigation-compose 2.8.5, Room 2.6.1 (KSP 2.0.21-1.0.28), coroutines 1.9.0,
osmdroid 6.1.20, `androidx.car.app:app` 1.4.0. **Keine Google Play Services** (bewusst – GPS über `LocationManager`).

---

## 5. Wichtige Fachlogik & Designentscheidungen

**G-Kräfte (`GForceEstimator`)**
1. Schwerkraftvektor → lineare Beschleunigung in die horizontale Ebene projizieren (Basis e1/e2 aus Handy-Y- bzw. Z-Achse).
2. Fahrtrichtung wird **gelernt**: Bei Geradeausfahrt (Gierrate < 4°/s, v > 3 m/s) und GPS-Längsbeschleunigung
   > 0,07 g wird die Richtung des über das GPS-Intervall gemittelten Sensorvektors (Vorzeichen aus GPS) gemittelt.
   Kalibriert nach 6 Samples.
3. Vorzeichen der Querbeschleunigung über Korrelation mit GPS-Querbeschleunigung (v · Gierrate).
4. Bis zur Kalibrierung werden GPS-abgeleitete Werte angezeigt/gespeichert.
Konvention: `gLong` + = beschleunigen, − = bremsen; `gLat` + = rechts. Im G-Meter: oben = Beschleunigen.

**TripRecorder**
- Fixes mit Genauigkeit > 40 m werden verworfen. Distanz zählt nur bei v > 0,7 m/s oder Sprung > max(accuracy, 8 m).
- Fahrzeit: v > 1 m/s. Höhenmeter mit 4-m-Hysterese. Maximalgeschwindigkeit nur bei Genauigkeit < 25 m.
- Harte Manöver (Mittelwert pro GPS-Intervall, mit Hysterese): Beschleunigen > 0,30 g, Bremsen < −0,35 g, Kurve > 0,40 g.
- 0–50/0–100: Start = letzter Fix mit v < 0,8 m/s; Abbruch bei Geschwindigkeitseinbruch > 3 m/s oder > 60 s; Zielzeit interpoliert.
- Score: `100 − (Bremsen·4 + Beschl.·3 + Kurven·3)·10 / max(km, 5) − Anteil_zu_schnell·40`, begrenzt 0–100.

**Android Auto**
- Nur Navigations-Apps bekommen eine freie Zeichenfläche → FoDrive meldet sich als `category.NAVIGATION`.
  **Damit nicht Play-Store-tauglich** → nur in der Variante `full`, nur privat nutzbar: In Android Auto Entwicklermodus (10× auf „Version“)
  und **„Unbekannte Quellen“** aktivieren.
- **Alle Daten kommen vom Handy.** Das Auto des Nutzers liefert keine Fahrzeugdaten – eine CarInfo-Anbindung
  (Tacho/Tank/km) wurde gebaut und auf Wunsch wieder entfernt. Nicht wieder einbauen.
- `Action.setBackgroundColor()` in der ActionStrip → **Absturz** („Background color can only be set for primary actions“). Nicht verwenden.
- Die ActionStrip blendet sich nach Inaktivität automatisch aus (Host-Verhalten, nicht abschaltbar) → deshalb
  wird der START/STOPP-Button selbst auf die Fläche gezeichnet und über `SurfaceCallback.onClick` (Car-API ≥ 5) ausgewertet.
  Die ActionStrip bleibt, weil `NavigationTemplate` sie verlangt.

**Design (Wunsch des Nutzers: „so cool wie möglich“, Rot/Schwarz)**
- Palette: Rot `#FF1E2D`, Tiefrot `#A8000F`, Glut `#FF6A3D`, Hintergrund `#07070A`, Flächen `#111116` / `#1A1A21` / `#24242D`,
  Text `#F4F4F7` / `#8E8E9A`. Beschleunigen orange `#FF9F1C`, Bremsen rot, Quer pink `#FF4D8D`, gut grün `#2BD67B`.
- Schrift: `sans-serif-condensed` Bold (oft kursiv), Überschriften in Großbuchstaben mit Laufweite.
- Karten mit dunklem Verlauf + feinem rotem Verlaufsrand, Glow-Effekte über mehrfach gezeichnete Bögen/Radialverläufe.
- Neue UI-Elemente bitte in diesem Stil halten und die Bausteine aus `Components.kt` wiederverwenden.

---

**Mehrsprachigkeit**
- Keine Texte im Code hart verdrahten – immer `stringResource(R.string.…)` bzw. `getString` und den Schlüssel in
  **allen** `values*/strings.xml` anlegen (Lint `MissingTranslation` bricht sonst den Release-Build ab).
- Sprachwahl liegt in `AppSettings.language` ("" = System). `MainActivity` und `TrackingService` wrappen ihren
  Context in `attachBaseContext(Lang.wrap(...))`; die Activity ruft bei Sprachwechsel `recreate()` auf.
  Android Auto nutzt `Lang.Res(carContext)`. Systemsprache ohne Übersetzung → Englisch.
- Zahlen/Datum/Währung über `Fmt` (nutzt `Lang.locale`) – kein `Locale.GERMANY` mehr verwenden.
  GPX/CSV-Export bleibt bewusst `Locale.US`.
- Racing-Begriffe START, MAX, REC, LAUNCH, READY TO DRIVE, STANDBY sind absichtlich in allen Sprachen gleich.
- Neue Sprache: `values-xx/strings.xml` anlegen und in `Lang.options` eintragen.

## 6. Aktueller Stand & offene Punkte

**Erledigt und gebaut:** komplette Handy-App, Racing-Design, Android-Auto-Dashboard. Release-Build läuft fehlerfrei.
**Version 1.2.0 (02.12.2026):** Roadmap-Punkte umgesetzt – Auto-Start mit Android Auto (Einstellung `autoStartCar`,
Start in `DashboardScreen.maybeAutoStart()` beim Öffnen von FoDrive im Auto, Stopp in `onDestroy` beim Trennen,
nur wenn auto-gestartet), Backup & Wiederherstellung (Einstellungen), Home-Screen-Widget, Fahrtenvergleich
(im Verlauf Fahrt lange drücken → zweite antippen → „Vergleich“). Noch **nicht auf dem Gerät getestet**.
Offen aus der Roadmap: Strecken-Segmente (wiederkehrende Abschnitte mit Zeitnahme).

**Getestet:**
- Auf dem Handy des Nutzers installiert (per adb, Gerät `002783617001683`). Modell/Android-Version noch nicht ermittelt.
- In der DHU: erster Start stürzte ab (Hintergrundfarbe in der ActionStrip) → behoben, danach lief das Dashboard.

**Noch zu prüfen (der Nutzer testet gerade):**
1. Reagiert der gezeichnete START/STOPP-Button in Android Auto **beim ersten Tippen**? (Mögliche Probleme: erster Tipp
   holt nur die ActionStrip zurück, oder `onClick` kommt bei älteren Hosts nicht an.)
2. Funktioniert der **Start der Aufnahme aus Android Auto** auf Android 14+? Start eines Foreground Service mit
   Standort aus dem Hintergrund könnte blockiert werden → dann erscheint ein CarToast „bitte am Handy starten“.
   Mögliche Lösung: Hinweis/Activity-Start oder Start über `CarContext.startCarApp` prüfen.
3. Echte Fahrt: Plausibilität der G-Kräfte, der Kalibrierung, der 0–100-Messung und der Harsh-Event-Schwellen.

**Bekannte Einschränkungen / Ideen:**
- Release-APKs (`full` und `lite`) sind mit dem **Debug-Key** signiert (`signingConfig = debug` in `app/build.gradle.kts`) – für private
  Nutzung okay, für Updates auf anderen PCs: Debug-Keystore liegt in `%USERPROFILE%\.android\debug.keystore`.
  **Zuhause wird ein anderer Debug-Key erzeugt → Installation über die alte App schlägt fehl** (Signaturkonflikt).
  Lösung: `debug.keystore` vom Arbeits-PC mitnehmen oder die App vorher deinstallieren (löscht die Fahrten!).
- Keine automatisierten Tests. `TripRecorder` und `GForceEstimator` sind Android-frei und gut unit-testbar.
- Einstellungen „Tempo-Limit“ greifen erst ab der nächsten Fahrt.
- Bei aggressivem Energiesparen (Samsung/Xiaomi/Huawei) Akku-Optimierung für FoDrive deaktivieren.
- Ideen: Rundenzeiten/Strecken-Segmente, Fahrten-Vergleich, Home-Screen-Widget, Backup/Import der Datenbank,
  Auto-Start der Aufnahme bei Bluetooth-/Android-Auto-Verbindung.

---

## 7. Android-Auto-Test (Desktop Head Unit)

Einmalig am Handy: USB-Debugging an; Android-Auto-Einstellungen → 10× auf „Version“ (Entwicklermodus);
⋮ → Entwicklereinstellungen → „Unbekannte Quellen“ an.
Bei jedem Test: Handy per USB verbinden → in Android Auto ⋮ → **„Head Unit Server starten“** →
`tools\android-auto-test.bat` ausführen → in der DHU FoDrive öffnen.
DHU-Konfiguration: `tools\dhu-fodrive.ini` (1280×720, 160 dpi, Touch, Nachtmodus).

---

## 8. Stolperfallen für Agenten (Windows)

- Android Auto DHU: Stabiler Kanal liefert nur 2.0 (Build 2022, funktioniert mit aktuellem Android Auto nicht mehr zuverlässig) → **DHU 2.1 aus dem Beta-Kanal**: `sdkmanager --channel=1 "extras;google;auto"`. DHU liest Befehle von der Konsole und beendet sich ohne stdin → immer im eigenen Fenster starten (`tools/android-auto-test.bat`, findet SDK und .ini selbst).
- `sdkmanager --licenses` per PowerShell-Pipe funktioniert nicht → in Git Bash `yes | cmd //c sdkmanager.bat --licenses`.
- `local.properties` mit Forward-Slashes schreiben; ein `echo` mit Backslashes in Bash erzeugte einen ungültigen Pfad.
- `sed` mit Windows-Pfaden in Ersetzungen vermeiden (`\U`, `\f`, `\t` werden interpretiert) → Python oder Edit-Tool nutzen.
- In `TripDetailScreen` gibt es lokale Variablen namens `de` (Locale) – vollqualifizierte Namen `de.fodrive...`
  sind dort verdeckt → Importe verwenden.
- Widget-Layouts (RemoteViews): nur erlaubte Views verwenden (FrameLayout, LinearLayout, TextView, ImageView, …) –
  ein einfaches `<View>` führt zu „Widget kann nicht geladen werden“ (`Class not allowed to be inflated android.view.View`,
  im Logcat des Launchers unter `AppWidgetHostView`).
- In Composables Room-Flows immer mit `remember { dao.observe...() }` erzeugen, sonst wird bei jeder Recomposition neu abonniert.
- Build mit Git Bash: `export JAVA_HOME="/c/Users/<NAME>/AndroidDev/jdk17" && ./gradlew assembleRelease`.
- „Prozess kann nicht auf die Datei zugreifen“ / `clean` schlägt fehl → `./gradlew --stop` und neu bauen (Gradle-Daemon hält Lint-Jars offen).
- JDK 26 läuft nicht mit Gradle 8.9 → immer ein JDK 17 als `JAVA_HOME` setzen.
- adb: `<SDK>\platform-tools\adb.exe`; nach `adb install -r` mit `adb logcat -c` das Log leeren und nach dem Test
  `adb logcat -d -b crash` auslesen.

## 9. Zusammenarbeit mit dem Nutzer
- Kommuniziert auf Deutsch, möchte, dass fehlende Tools einfach selbst installiert werden.
- Legt großen Wert auf eine optisch beeindruckende Oberfläche (Rot/Schwarz).
- Testet auf dem eigenen Handy und in der DHU und schickt Screenshots von Fehlern → Logcat auslesen, Ursache beheben, direkt per adb installieren.
