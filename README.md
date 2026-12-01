<div align="center">

<img src="docs/banner.svg" alt="FoDrive – Fahrten-Tracker mit GPS, G-Kräften und Android Auto" width="100%"/>

<br/>

![Android](https://img.shields.io/badge/Android-8.0%2B-FF1E2D?style=for-the-badge&logo=android&logoColor=white&labelColor=07070A)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-FF1E2D?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=07070A)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-FF1E2D?style=for-the-badge&logo=jetpackcompose&logoColor=white&labelColor=07070A)
![Android Auto](https://img.shields.io/badge/Android_Auto-Dashboard-FF1E2D?style=for-the-badge&logo=androidauto&logoColor=white&labelColor=07070A)

**Der Fahrten-Tracker im Racing-Look.**
GPS, G-Kräfte, Beschleunigungsmessung und Fahrstil-Analyse – auf dem Handy und im Auto-Display.

[Features](#-features) · [Android Auto](#-android-auto) · [Installation](#-installation) · [Selbst bauen](#%EF%B8%8F-selbst-bauen) · [Technik](#-technik)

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
| 🧭 **Richtung** | Himmelsrichtung (N, NO, O, …) |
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

```
┌──────────────────────────────────────────────────────────────┐
│                                   FODRIVE        ● REC 12:48 │
│        ╭───────────╮              ─────────────────────────  │
│     ╭─╯     170     ╰─╮           ╭─────╮   LÄNGS   +0,32 g  │
│    │       KM/H        │          │  ●  │   QUER    −0,18 g  │
│    │      MAX 199      │          ╰─────╯   MAX      0,61 g  │
│     ╲                 ╱           ┌───────────┬───────────┐  │
│                                   │ 42,7 km   │ 0:38:12   │  │
│                                   │ Ø 67 km/h │ Score 91  │  │
│                                   ├───────────┴───────────┤  │
│                                   │  ■  FAHRT BEENDEN     │  │
└──────────────────────────────────────────────────────────────┘
```

- **Alle Daten kommen vom Handy** – das Auto muss nichts liefern, jedes Android-Auto-fähige Fahrzeug funktioniert.
- Großer, **immer sichtbarer Start/Stopp-Button** direkt im Dashboard.
- Aufnahme am Handy oder im Auto starten – beide Ansichten bleiben synchron.

> [!IMPORTANT]
> FoDrive nutzt für das Dashboard die Navigations-Schnittstelle von Android Auto und ist daher nur für die
> **private Nutzung** gedacht. Einmalig in der Android-Auto-App aktivieren:
> 1. Einstellungen → **10× auf „Version“** tippen (Entwicklermodus)
> 2. ⋮ → Entwicklereinstellungen → **„Unbekannte Quellen“** einschalten

---

## 📲 Installation

1. **`FoDrive.apk`** aufs Handy kopieren (USB, Mail, Cloud …)
2. Datei öffnen und **„Installation aus unbekannten Quellen“** erlauben
3. App starten, Standort und Benachrichtigungen erlauben – fertig 🏁

> [!TIP]
> Bei Samsung, Xiaomi & Co. die **Akku-Optimierung für FoDrive deaktivieren**, damit lange Fahrten
> nicht vom Energiesparmodus unterbrochen werden.

---

## 🛠️ Selbst bauen

**Voraussetzungen:** JDK 17 und Android SDK (Platform 35) – am einfachsten über
[Android Studio](https://developer.android.com/studio).

```bash
# Release-APK bauen
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk

# Direkt aufs verbundene Handy installieren
adb install -r app/build/outputs/apk/release/app-release.apk
```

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

## 🔧 Technik

<table>
<tr><td><b>Sprache & UI</b></td><td>Kotlin 2.0 · Jetpack Compose · Material 3 · eigene Canvas-Grafiken (Tacho, G-Meter, Charts)</td></tr>
<tr><td><b>Daten</b></td><td>Room (SQLite) · SharedPreferences · Kotlin Coroutines & Flow</td></tr>
<tr><td><b>Ortung</b></td><td>Android <code>LocationManager</code> (GPS, 1 Hz) – <b>ohne</b> Google Play Services</td></tr>
<tr><td><b>Sensoren</b></td><td>Schwerkraft- & Linearbeschleunigungs-Sensor (Fallback: Beschleunigungssensor)</td></tr>
<tr><td><b>Karte</b></td><td>osmdroid + OpenStreetMap, per Farbmatrix in den Dark-Look gebracht</td></tr>
<tr><td><b>Android Auto</b></td><td>Car App Library 1.4 · NavigationTemplate + eigene Zeichenfläche</td></tr>
<tr><td><b>Hintergrund</b></td><td>Foreground Service (Standort) + WakeLock</td></tr>
</table>

<details>
<summary><b>📁 Projektstruktur</b></summary>

```
app/src/main/java/de/fodrive/app/
├── FoDriveApp.kt            App-Start, Kanäle, Reparatur unterbrochener Fahrten
├── MainActivity.kt          Navigation & Bottom-Bar
├── car/                     🚗 Android Auto (Service, Screen, Dashboard-Renderer)
├── data/                    💾 Room-Datenbank & Einstellungen
├── tracking/                🛰️ Aufzeichnung, G-Kraft-Schätzung, Fahrt-Berechnung
├── ui/                      🎨 Screens, Tacho, G-Meter, Charts, Karte
│   └── theme/               🔴 Farben & Schrift
└── util/                    🧰 Formatierung, Geo-Mathe, GPX/CSV-Export
```

</details>

---

## 🔒 Datenschutz

Alle Fahrten bleiben **ausschließlich auf deinem Handy**. Kein Konto, keine Cloud, kein Tracking.
Internet wird nur für die Kartenkacheln von OpenStreetMap genutzt. Exportieren kannst du deine Daten
jederzeit als GPX oder CSV.

---

## 🗺️ Roadmap

- [x] GPS-Tracking mit Live-Cockpit
- [x] Lageunabhängige G-Kraft-Messung
- [x] 0–50 / 0–100 km/h, Fahrstil-Score
- [x] Verlauf, Karte, Diagramme, GPX/CSV-Export
- [x] Android-Auto-Dashboard
- [ ] Automatischer Start bei Verbindung mit Android Auto
- [ ] Fahrten vergleichen & Strecken-Segmente
- [ ] Backup & Wiederherstellung
- [ ] Home-Screen-Widget

---

<div align="center">

<sub>Gebaut mit ❤️ und viel 🔴 · Bitte immer aufmerksam fahren – Messungen nur dort, wo es erlaubt ist.</sub>

</div>
