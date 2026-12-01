<div align="center">

<img src="docs/banner.svg" alt="FoDrive – Fahrten-Tracker mit GPS, G-Kräften und Android Auto" width="100%"/>

<br/>

![Android](https://img.shields.io/badge/Android-8.0%2B-FF1E2D?style=for-the-badge&logo=android&logoColor=white&labelColor=07070A)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-FF1E2D?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=07070A)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-FF1E2D?style=for-the-badge&logo=jetpackcompose&logoColor=white&labelColor=07070A)
![Android Auto](https://img.shields.io/badge/Android_Auto-Dashboard-FF1E2D?style=for-the-badge&logo=androidauto&logoColor=white&labelColor=07070A)
![Target SDK](https://img.shields.io/badge/Target_SDK-36-FF1E2D?style=for-the-badge&logo=android&logoColor=white&labelColor=07070A)
![Sprachen](https://img.shields.io/badge/Sprachen-DE_·_EN_·_FR_·_ES_·_IT-FF1E2D?style=for-the-badge&logo=googletranslate&logoColor=white&labelColor=07070A)

**Der Fahrten-Tracker im Racing-Look.**
GPS, G-Kräfte, Beschleunigungsmessung und Fahrstil-Analyse – auf dem Handy und im Auto-Display.

[Features](#-features) · [Sprachen](#-sprachen) · [Android Auto](#-android-auto) · [Installation](#-installation) · [Selbst bauen](#%EF%B8%8F-selbst-bauen) · [Play Store](#-play-store-release) · [Technik](#-technik)

</div>

---

## 🏁 Auf einen Blick

<table>
<tr>
<td width="33%" valign="top">

### 🔴 Live-Cockpit
Animierter Tacho mit leuchtendem Bogen, Max-Markierung und Tempo-Limit. Alle Fahrdaten in Echtzeit.

</td>
<td width="33%" valign="top">

### 🎯 G-Kräfte
Lageunabhängiges G-Meter: Die App lernt selbst, wo im Auto „vorne“ ist – egal wie das Handy montiert ist.

</td>
<td width="33%" valign="top">

### ⏱️ Performance
Automatische 0–50- und 0–100-km/h-Messung, sobald du aus dem Stand losfährst.

</td>
</tr>
<tr>
<td valign="top">

### 🗺️ Routen-Analyse
Dunkle Karte mit nach Tempo eingefärbter Route, Geschwindigkeits- und Höhenprofil, G-G-Diagramm.

</td>
<td valign="top">

### 🏆 Fahrstil-Score
0–100 Punkte für jede Fahrt – starkes Bremsen, Beschleunigen, scharfe Kurven und Rasen kosten Punkte.

</td>
<td valign="top">

### 🚗 Android Auto
Vollbild-Dashboard mit Tacho und G-Meter direkt im Auto-Display, Start/Stopp per Fingertipp.

</td>
</tr>
</table>

---

## ✨ Features

### Während der Fahrt
| | |
|---|---|
| 🏎️ **Tacho** | Skala wächst mit dem Tempo mit, glüht rot bei Überschreitung des Limits |
| 📍 **GPS-Status** | Genauigkeit in Metern und Anzahl genutzter Satelliten |
| 📏 **Fahrdaten** | Distanz · Dauer · reine Fahrzeit · Ø gesamt · Ø in Bewegung · Höchstgeschwindigkeit |
| ⛰️ **Höhe** | Aktuelle Höhe und gesammelte Höhenmeter |
| 🧭 **Richtung** | Himmelsrichtung (N, NO, O, … – je nach Sprache) |
| 🎯 **G-Meter** | Längs-, Quer- und Gesamtbeschleunigung mit leuchtender Spur und Spitzenwerten |
| ⏱️ **Launch-Timer** | Läuft live mit, 0–50 und 0–100 km/h werden automatisch gespeichert |
| 🔔 **Tempo-Warnung** | Warnton + rote Anzeige bei Überschreitung deines Limits |
| 🌙 **Hintergrund** | Zeichnet weiter auf, auch bei ausgeschaltetem Bildschirm |

### Nach der Fahrt
| | |
|---|---|
| 🗺️ **Karte** | OpenStreetMap im Dark-Look, Route von 🟡 langsam bis 🔴 schnell |
| 📈 **Diagramme** | Geschwindigkeit, Höhenprofil und Längsbeschleunigung über die Zeit |
| 🎯 **G-G-Diagramm** | Alle Beschleunigungen der Fahrt als Punktwolke |
| ⛽ **Kosten** | Geschätzter Verbrauch und Spritkosten (Verbrauch & Preis einstellbar) |
| ✏️ **Verwalten** | Fahrten umbenennen, löschen und als **GPX** oder **CSV** exportieren |
| 📊 **Statistik** | Gesamt-km, Fahrzeit, km pro Tag, persönliche Rekorde |

### Einstellungen
| | |
|---|---|
| 🌍 **Sprache** | Systemsprache oder fest: Deutsch, English, Français, Español, Italiano – wechselt sofort |
| 📐 **Einheiten** | km/h oder mph |
| 🔆 **Display** | Bildschirm während der Aufzeichnung anlassen |
| 🚨 **Tempo-Limit** | Eigenes Limit mit optionalem Warnton |
| ⛽ **Fahrzeug** | Verbrauch (l/100 km) und Spritpreis für die Kostenschätzung |

---

## 🌍 Sprachen

FoDrive spricht **Deutsch, Englisch, Französisch, Spanisch und Italienisch** – auf dem Handy, in der
Benachrichtigung und im Android-Auto-Dashboard.

- **Systemsprache** (Standard): Die App folgt der Handysprache. Nicht unterstützte Sprachen → Englisch.
- Oder in den **Einstellungen → Sprache** fest auswählen – die Oberfläche baut sich sofort neu auf.
- **Zahlen, Datum und Währung** passen sich an: `12,5 km · 1,75 €` auf Deutsch, `12.5 km · €1.75` auf Englisch.
- Racing-Begriffe wie **START, MAX, REC, LAUNCH** bleiben bewusst in allen Sprachen gleich.

<details>
<summary><b>➕ Neue Sprache hinzufügen</b></summary>

<br/>

1. `app/src/main/res/values/strings.xml` (Englisch) nach `values-xx/strings.xml` kopieren und übersetzen
2. Sprache in `util/Lang.kt` → `Lang.options` eintragen (Name in der eigenen Sprache)
3. Bauen – Lint bricht den Release-Build ab, falls ein Text fehlt

</details>

---

## 🎯 So funktionieren die G-Kräfte

Ein Handy weiß nicht, wie es im Auto liegt. FoDrive findet es selbst heraus:

```mermaid
flowchart LR
    A["📱 Sensoren<br/>Schwerkraft + Beschleunigung"] --> B["⬇️ Projektion<br/>auf die Fahrbahn-Ebene"]
    C["🛰️ GPS<br/>Tempo-Änderung + Kurs"] --> D["🧠 Fahrtrichtung lernen<br/>beim Beschleunigen/Bremsen"]
    B --> D
    D --> E["🎯 Längs-G<br/>Beschleunigen / Bremsen"]
    D --> F["↔️ Quer-G<br/>Links- / Rechtskurve"]

    style A fill:#1A1A21,stroke:#FF1E2D,color:#F4F4F7
    style B fill:#1A1A21,stroke:#FF1E2D,color:#F4F4F7
    style C fill:#1A1A21,stroke:#FF1E2D,color:#F4F4F7
    style D fill:#A8000F,stroke:#FF1E2D,color:#FFFFFF
    style E fill:#1A1A21,stroke:#FF9F1C,color:#F4F4F7
    style F fill:#1A1A21,stroke:#FF4D8D,color:#F4F4F7
```

Nach den ersten paar Beschleunigungs- und Bremsvorgängen ist der Sensor kalibriert. Bis dahin zeigt die App
aus dem GPS berechnete Werte. **Tipp:** Je fester die Halterung, desto genauer das Ergebnis.

---

## 🏆 Fahrstil-Score

Jede Fahrt startet mit **100 Punkten**. Abzüge werden auf die gefahrene Strecke umgerechnet – eine
Vollbremsung auf 100 km wiegt also weniger als auf 5 km.

| Ereignis | Schwelle | Gewicht |
|---|---|:---:|
| 🔴 Starkes Bremsen | < −0,35 g | ●●●● |
| 🟠 Starkes Beschleunigen | > 0,30 g | ●●● |
| 🩷 Scharfe Kurve | > 0,40 g | ●●● |
| ⚠️ Zeit über dem Limit | Anteil an der Fahrzeit | bis −40 |

<p>
<img src="https://img.shields.io/badge/85–100-Entspannt-2BD67B?style=flat-square&labelColor=07070A"/>
<img src="https://img.shields.io/badge/65–84-Sportlich-FFB020?style=flat-square&labelColor=07070A"/>
<img src="https://img.shields.io/badge/0–64-Wild-FF1E2D?style=flat-square&labelColor=07070A"/>
</p>

---

## 🚗 Android Auto

<img src="docs/scr.png" alt="FoDrive – Fahrten-Tracker mit GPS, G-Kräften und Android Auto" width="100%"/>

- **Alle Daten kommen vom Handy** – das Auto muss nichts liefern, jedes Android-Auto-fähige Fahrzeug funktioniert.
- Großer, **immer sichtbarer Start/Stopp-Button** direkt im Dashboard.
- Aufnahme am Handy oder im Auto starten – beide Ansichten bleiben synchron.

> [!IMPORTANT]
> FoDrive nutzt für das Dashboard die Navigations-Schnittstelle von Android Auto. Das ist im Play Store nicht
> erlaubt – Android Auto gibt es daher nur in der **privaten Variante `full`** (nicht in der Play-Store-Version).
> Einmalig in der Android-Auto-App aktivieren:
> 1. Einstellungen → **10× auf „Version“** tippen (Entwicklermodus)
> 2. ⋮ → Entwicklereinstellungen → **„Unbekannte Quellen“** einschalten

---

## 📲 Installation

1. **`FoDrive.apk`** (private Variante mit Android Auto) aufs Handy kopieren (USB, Mail, Cloud …)
   – oder per USB: `adb install -r FoDrive.apk`
2. Datei öffnen und **„Installation aus unbekannten Quellen“** erlauben
3. App starten, Standort und Benachrichtigungen erlauben – fertig 🏁

> [!NOTE]
> Die private APK ist mit dem Debug-Key des jeweiligen PCs signiert. Ein Update von einem anderen PC schlägt mit
> `INSTALL_FAILED_UPDATE_INCOMPATIBLE` fehl → entweder den `debug.keystore` mitnehmen oder zum Testen die
> **Beta-Variante** nutzen, die als „FoDrive Beta“ parallel installiert wird (siehe unten).

> [!TIP]
> Bei Samsung, Xiaomi & Co. die **Akku-Optimierung für FoDrive deaktivieren**, damit lange Fahrten
> nicht vom Energiesparmodus unterbrochen werden.

---

## 🛠️ Selbst bauen

**Voraussetzungen:** **JDK 17** (neuere JDKs wie 26 laufen nicht mit Gradle 8.9) und Android SDK mit
**Platform 36** + Build-Tools – am einfachsten über [Android Studio](https://developer.android.com/studio).
In `local.properties` den SDK-Pfad eintragen: `sdk.dir=C\:/Users/<NAME>/AppData/Local/Android/Sdk`

### Varianten

| Variante | Android Auto | Signatur | Paket | Wofür |
|---|:---:|---|---|---|
| **`full`** | ✅ | Debug-Key | `de.fodrive.app` | Private Nutzung per APK |
| **`play`** | ❌ | Upload-Schlüssel | `de.fodrive.app` | Google Play Store |
| **`…Beta`** | wie oben | Debug-Key | `de.fodrive.app.beta` | Test parallel zur installierten App („FoDrive Beta“) |

```bash
export JAVA_HOME="C:/Program Files/<JDK 17>"      # Git Bash

# Private Version mit Android Auto
./gradlew assembleFullRelease
# → app/build/outputs/apk/full/release/app-full-release.apk

# Testversion, die neben der normalen App installiert wird
./gradlew assembleFullBeta
adb install -r app/build/outputs/apk/full/beta/app-full-beta.apk

# Play-Store-Bundle
./gradlew bundlePlayRelease
# → app/build/outputs/bundle/playRelease/app-play-release.aab
```

> [!TIP]
> Meldet Windows „Der Prozess kann nicht auf die Datei zugreifen“, hält der Gradle-Daemon noch Dateien offen:
> `./gradlew --stop` und erneut bauen.

<details>
<summary><b>🖥️ Android Auto am PC testen (Desktop Head Unit)</b></summary>

<br/>

1. Im SDK Manager **„Android Auto Desktop Head Unit Emulator“** installieren
2. Handy per USB verbinden (USB-Debugging an)
3. In Android Auto: ⋮ → **„Head Unit Server starten“**
4. `tools/android-auto-test.bat` ausführen (Pfade darin ggf. anpassen)
5. Im Fenster FoDrive öffnen

</details>

---

## 🏪 Play-Store-Release

Die Variante **`play`** ist auf die Anforderungen von Google Play zugeschnitten:

- ✅ **Target SDK 36** (Pflicht für neue Apps seit 31.08.2026)
- ✅ **App Bundle (.aab)**, signiert mit eigenem **Upload-Schlüssel** – Play App Signing übernimmt den Rest
- ✅ **Ohne Android Auto** (Navigations-Kategorie ist für Nicht-Navi-Apps nicht erlaubt)
- ✅ Kein Standort im Hintergrund – nur während einer vom Nutzer gestarteten Aufzeichnung
- ✅ 16-KB-Page-Size-kompatibel, R8-minifiziert
- ✅ Store-Texte in 5 Sprachen, App-Icon 512 × 512, Feature-Grafik 1024 × 500, Datenschutzerklärung

**Signieren:** Gradle liest den Upload-Schlüssel aus `keystore.properties` im Projektroot
(**nicht im Repo** – `*.jks`, `*.keystore` und `keystore.properties` stehen in `.gitignore`):

```properties
storeFile=C:/Users/<NAME>/.android/fodrive-upload.jks
storePassword=…
keyAlias=fodrive-upload
keyPassword=…
```

> [!CAUTION]
> Schlüssel **und** `keystore.properties` sicher aufbewahren (Passwortmanager / USB-Stick). Ohne sie können keine
> Updates hochgeladen werden.

**Vor jedem Upload** `versionCode` in `app/build.gradle.kts` erhöhen und einen Changelog
`fastlane/metadata/android/<sprache>/changelogs/<versionCode>.txt` anlegen.

| Material | Ort |
|---|---|
| 📋 Checkliste für die Play Console (Data Safety, FGS-Deklaration, Testphase …) | [`docs/play-store/README.md`](docs/play-store/README.md) |
| 🔒 Datenschutzerklärung (DE/EN) | [`docs/privacy-policy.md`](docs/privacy-policy.md) |
| 📝 Store-Texte (Titel, Kurz- & Langbeschreibung, Changelogs) | [`fastlane/metadata/android/`](fastlane/metadata/android/) |
| 🎨 App-Icon & Feature-Grafik | [`docs/play-store/graphics/`](docs/play-store/graphics/) |

<p align="center">
<img src="docs/play-store/graphics/feature-graphic-1024x500.png" alt="FoDrive Feature-Grafik" width="70%"/>
</p>

---

## 🔧 Technik

<table>
<tr><td><b>Sprache & UI</b></td><td>Kotlin 2.0 · Jetpack Compose · Material 3 · eigene Canvas-Grafiken (Tacho, G-Meter, Charts)</td></tr>
<tr><td><b>Daten</b></td><td>Room (SQLite) · SharedPreferences · Kotlin Coroutines & Flow</td></tr>
<tr><td><b>Ortung</b></td><td>Android <code>LocationManager</code> (GPS, 1 Hz) – <b>ohne</b> Google Play Services</td></tr>
<tr><td><b>Sensoren</b></td><td>Schwerkraft- & Linearbeschleunigungs-Sensor (Fallback: Beschleunigungssensor)</td></tr>
<tr><td><b>Karte</b></td><td>osmdroid + OpenStreetMap, per Farbmatrix in den Dark-Look gebracht</td></tr>
<tr><td><b>Android Auto</b></td><td>Car App Library 1.4 · NavigationTemplate + eigene Zeichenfläche (nur Variante <code>full</code>)</td></tr>
<tr><td><b>Hintergrund</b></td><td>Foreground Service (Standort) + WakeLock</td></tr>
<tr><td><b>Sprachen</b></td><td>Android-String-Ressourcen (5 Sprachen) · eigene Sprachwahl per <code>Lang.wrap()</code> · lokalisierte Zahlen-/Datumsformate</td></tr>
<tr><td><b>Build</b></td><td>Gradle 8.9 · AGP 8.7.3 · compile/target SDK 36 · min SDK 26 · Produkt-Varianten <code>play</code> / <code>full</code></td></tr>
</table>

<details>
<summary><b>📁 Projektstruktur</b></summary>

```
app/src/
├── main/                        Gemeinsamer Code (beide Varianten)
│   ├── java/de/fodrive/app/
│   │   ├── FoDriveApp.kt        App-Start, Kanäle, Reparatur unterbrochener Fahrten
│   │   ├── MainActivity.kt      Navigation & Bottom-Bar, Sprachwechsel
│   │   ├── data/                💾 Room-Datenbank & Einstellungen
│   │   ├── tracking/            🛰️ Aufzeichnung, G-Kraft-Schätzung, Fahrt-Berechnung
│   │   ├── ui/                  🎨 Screens, Tacho, G-Meter, Charts, Karte
│   │   │   └── theme/           🔴 Farben & Schrift
│   │   └── util/                🧰 Formatierung, Sprache (Lang), Geo-Mathe, GPX/CSV-Export
│   └── res/values*/strings.xml  🌍 Texte: Englisch (Standard), -de, -fr, -es, -it
└── full/                        Nur private Variante
    ├── AndroidManifest.xml      Android-Auto-Service & -Berechtigungen
    └── java/…/car/              🚗 Android Auto (Service, Screen, Dashboard-Renderer)

docs/play-store/                 🏪 Release-Checkliste & Store-Grafiken
docs/privacy-policy.md           🔒 Datenschutzerklärung
fastlane/metadata/android/       📝 Store-Texte in 5 Sprachen
```

</details>

---

## 🔒 Datenschutz

Alle Fahrten bleiben **ausschließlich auf deinem Handy**. Kein Konto, keine Cloud, kein Tracking.
Internet wird nur für die Kartenkacheln von OpenStreetMap genutzt. Exportieren kannst du deine Daten
jederzeit als GPX oder CSV. Details: [Datenschutzerklärung](docs/privacy-policy.md).

---

## 🗺️ Roadmap

- [x] GPS-Tracking mit Live-Cockpit
- [x] Lageunabhängige G-Kraft-Messung
- [x] 0–50 / 0–100 km/h, Fahrstil-Score
- [x] Verlauf, Karte, Diagramme, GPX/CSV-Export
- [x] Android-Auto-Dashboard
- [x] Mehrsprachig: Deutsch, Englisch, Französisch, Spanisch, Italienisch
- [x] Play-Store-Variante (Target SDK 36, App Bundle, Store-Texte & Grafiken)
- [ ] Veröffentlichung im Play Store (Screenshots, geschlossener Test)
- [ ] Automatischer Start bei Verbindung mit Android Auto
- [ ] Fahrten vergleichen & Strecken-Segmente
- [ ] Backup & Wiederherstellung
- [ ] Home-Screen-Widget

---

<div align="center">

<sub>Gebaut mit ❤️ und viel 🔴 · Bitte immer aufmerksam fahren – Messungen nur dort, wo es erlaubt ist.</sub>

</div>
