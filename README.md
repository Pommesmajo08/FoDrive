<div align="center">

<img src="docs/banner.svg" alt="FoDrive – drive tracker with GPS, G-forces and Android Auto" width="100%"/>

<br/>

<br/>

![Android](https://img.shields.io/badge/Android-8.0%2B-FF1E2D?style=for-the-badge&logo=android&logoColor=white&labelColor=07070A)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-FF1E2D?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=07070A)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-FF1E2D?style=for-the-badge&logo=jetpackcompose&logoColor=white&labelColor=07070A)
![Android Auto](https://img.shields.io/badge/Android_Auto-Dashboard-FF1E2D?style=for-the-badge&logo=androidauto&logoColor=white&labelColor=07070A)
![Target SDK](https://img.shields.io/badge/Target_SDK-36-FF1E2D?style=for-the-badge&logo=android&logoColor=white&labelColor=07070A)
![Languages](https://img.shields.io/badge/Languages-DE_·_EN_·_FR_·_ES_·_IT-FF1E2D?style=for-the-badge&logo=googletranslate&logoColor=white&labelColor=07070A)
![License](https://img.shields.io/badge/License-Apache_2.0-FF1E2D?style=for-the-badge&logo=apache&logoColor=white&labelColor=07070A)
![Built with AI](https://img.shields.io/badge/Built_with_AI-Claude-FF1E2D?style=for-the-badge&logo=anthropic&logoColor=white&labelColor=07070A)

**The drive tracker with a racing look.**
GPS, G-forces, acceleration timing and driving style analysis – on your phone and on your car's display.

[Features](#-features) · [Languages](#-languages) · [Android Auto](#-android-auto) · [Installation](#-installation) · [Build it yourself](#%EF%B8%8F-build-it-yourself) · [Tech](#-tech) · [AI](#-built-with-ai) · [License](#-license)

</div>

---

## 🏁 At a glance

<table>
<tr>
<td width="33%" valign="top">

### 🔴 Live cockpit
Animated speedometer with a glowing arc, max marker and speed limit. All drive data in real time.

</td>
<td width="33%" valign="top">

### 🎯 G-forces
Mount-independent G-meter: the app learns by itself where "forward" is in your car – no matter how the phone is mounted.

</td>
<td width="33%" valign="top">

### ⏱️ Performance
Automatic 0–50 and 0–100 km/h timing as soon as you pull away from a standstill.

</td>
</tr>
<tr>
<td valign="top">

### 🗺️ Route analysis
Dark map with the route coloured by speed, speed and elevation profile, G-G diagram.

</td>
<td valign="top">

### 🏆 Driving score
0–100 points for every trip – hard braking, acceleration, sharp corners and speeding cost points.

</td>
<td valign="top">

### 🚗 Android Auto
Full-screen dashboard with speedometer and G-meter right on the car display, start/stop with one tap.

</td>
</tr>
</table>

---

## ✨ Features

### While driving
| | |
|---|---|
| 🏎️ **Speedometer** | Scale grows with your speed, glows red when you exceed the limit |
| 📍 **GPS status** | Accuracy in metres and number of satellites in use |
| 📏 **Drive data** | Distance · duration · moving time · overall avg · moving avg · top speed |
| ⛰️ **Altitude** | Current altitude and accumulated climb |
| 🧭 **Heading** | Compass direction (N, NE, E, … – depending on language) |
| 🎯 **G-meter** | Longitudinal, lateral and total acceleration with glowing trail and peak values |
| ⏱️ **Launch timer** | Runs live, 0–50 and 0–100 km/h are saved automatically |
| 🔔 **Speed warning** | Alert sound + red display when you exceed your limit |
| 🌙 **Background** | Keeps recording with the screen off |

### After the drive
| | |
|---|---|
| 🗺️ **Map** | OpenStreetMap in dark style, route from 🟡 slow to 🔴 fast |
| 📈 **Charts** | Speed, elevation profile and longitudinal acceleration over time |
| 🎯 **G-G diagram** | All accelerations of the trip as a scatter plot |
| ⛽ **Costs** | Estimated fuel used and fuel cost (consumption & price adjustable) |
| ✏️ **Manage** | Rename, delete and export trips as **GPX** or **CSV** |
| ⚔️ **Compare** | Long-press two trips → head-to-head: both routes on one map, speed over distance, every stat side by side with the winner highlighted |
| 📊 **Statistics** | Total km, drive time, km per day, personal records |
| 📱 **Widget** | Home screen widget in racing look: last trip when idle, live speed while driving, start/stop with one tap |

### Settings
| | |
|---|---|
| 🌍 **Language** | System language or fixed: Deutsch, English, Français, Español, Italiano – switches instantly |
| 📐 **Units** | km/h or mph |
| 🔆 **Display** | Keep the screen on while recording |
| 🚨 **Speed limit** | Your own limit with optional alert sound |
| ⛽ **Vehicle** | Consumption (l/100 km) and fuel price for the cost estimate |
| 🚗 **Android Auto** | Auto-start recording when FoDrive opens in the car, auto-stop on disconnect (FoDrive only) |
| 💾 **Backup** | Save all trips and settings to one file and restore them – duplicates are skipped |

---

## 🌍 Languages

FoDrive speaks **German, English, French, Spanish and Italian** – on the phone, in the notification and on
the Android Auto dashboard.

- **System language** (default): the app follows your phone's language. Unsupported languages → English.
- Or pick a fixed language in **Settings → Language** – the UI rebuilds instantly.
- **Numbers, dates and currency** adapt: `12,5 km · 1,75 €` in German, `12.5 km · €1.75` in English.
- Racing terms like **START, MAX, REC, LAUNCH** intentionally stay the same in every language.

<details>
<summary><b>➕ Add a new language</b></summary>

<br/>

1. Copy `app/src/main/res/values/strings.xml` (English) to `values-xx/strings.xml` and translate it
2. Add the language to `util/Lang.kt` → `Lang.options` (name written in that language)
3. Build – lint fails the release build if a string is missing

</details>

---

## 🎯 How the G-forces work

A phone doesn't know how it sits in the car. FoDrive figures it out by itself:

```mermaid
flowchart LR
    A["📱 Sensors<br/>gravity + acceleration"] --> B["⬇️ Projection<br/>onto the road plane"]
    C["🛰️ GPS<br/>speed change + course"] --> D["🧠 Learn direction of travel<br/>while accelerating/braking"]
    B --> D
    D --> E["🎯 Longitudinal G<br/>accelerating / braking"]
    D --> F["↔️ Lateral G<br/>left / right turn"]

    style A fill:#1A1A21,stroke:#FF1E2D,color:#F4F4F7
    style B fill:#1A1A21,stroke:#FF1E2D,color:#F4F4F7
    style C fill:#1A1A21,stroke:#FF1E2D,color:#F4F4F7
    style D fill:#A8000F,stroke:#FF1E2D,color:#FFFFFF
    style E fill:#1A1A21,stroke:#FF9F1C,color:#F4F4F7
    style F fill:#1A1A21,stroke:#FF4D8D,color:#F4F4F7
```

After the first few acceleration and braking manoeuvres the sensor is calibrated. Until then the app shows
values calculated from GPS. **Tip:** the firmer the mount, the more accurate the result.

---

## 🏆 Driving score

Every trip starts with **100 points**. Deductions are scaled to the distance driven – so one emergency stop
weighs less on a 100 km trip than on a 5 km trip.

| Event | Threshold | Weight |
|---|---|:---:|
| 🔴 Hard braking | < −0.35 g | ●●●● |
| 🟠 Hard acceleration | > 0.30 g | ●●● |
| 🩷 Sharp corner | > 0.40 g | ●●● |
| ⚠️ Time above the limit | Share of drive time | up to −40 |

<p>
<img src="https://img.shields.io/badge/85–100-Relaxed-2BD67B?style=flat-square&labelColor=07070A"/>
<img src="https://img.shields.io/badge/65–84-Sporty-FFB020?style=flat-square&labelColor=07070A"/>
<img src="https://img.shields.io/badge/0–64-Wild-FF1E2D?style=flat-square&labelColor=07070A"/>
</p>

---

## 🚗 Android Auto

<img src="docs/scr.png" alt="FoDrive dashboard in Android Auto" width="100%"/>

- **All data comes from the phone** – the car doesn't need to provide anything, every Android Auto-capable vehicle works.
- Large, **always visible start/stop button** right on the dashboard.
- Start recording on the phone or in the car – both views stay in sync.
- Optional **auto-start**: recording begins as soon as FoDrive opens in the car and ends when Android Auto disconnects.

> [!IMPORTANT]
> FoDrive uses Android Auto's navigation interface for its dashboard and is therefore intended for
> **private use only**. Android Auto is included in **FoDrive** (`full`), not in **FoDrive Lite**.
> Enable it once in the Android Auto app:
> 1. Settings → tap **"Version" 10 times** (developer mode)
> 2. ⋮ → Developer settings → turn on **"Unknown sources"**

---

## 📲 Installation

FoDrive comes in two versions – both can be installed at the same time:

| APK | App name | Android Auto | Package |
|---|---|:---:|---|
| **`FoDrive.apk`** | FoDrive | ✅ | `de.fodrive.app` |
| **`FoDrive-Lite.apk`** | FoDrive Lite | ❌ | `de.fodrive.app.lite` |

1. Copy the APK you want to your phone (USB, email, cloud …) – or via USB: `adb install -r FoDrive.apk`
2. Open the file and allow **"Install from unknown sources"**
3. Launch the app, allow location and notifications – done 🏁

> [!NOTE]
> The APKs are signed with the debug key of the PC that built them. Updating from a different PC fails with
> `INSTALL_FAILED_UPDATE_INCOMPATIBLE` → either bring the `debug.keystore` along or use the **beta variant**
> for testing, which installs alongside as "FoDrive Beta" (see below).

> [!TIP]
> On Samsung, Xiaomi & co., **disable battery optimisation for FoDrive** so long trips aren't interrupted by
> power saving.

---

## 🛠️ Build it yourself

**Requirements:** **JDK 17** (newer JDKs such as 26 don't work with Gradle 8.9) and the Android SDK with
**Platform 36** + build tools – easiest via [Android Studio](https://developer.android.com/studio).
Set the SDK path in `local.properties`: `sdk.dir=C\:/Users/<NAME>/AppData/Local/Android/Sdk`

### Variants

| Variant | Android Auto | Package | App name |
|---|:---:|---|---|
| **`full`** | ✅ | `de.fodrive.app` | FoDrive |
| **`lite`** | ❌ | `de.fodrive.app.lite` | FoDrive Lite |
| **`…Beta`** (build type) | as variant | package + `.beta` | FoDrive Beta – for testing alongside the installed app |

All variants are signed with the debug key and can be installed directly via `adb`.

```bash
export JAVA_HOME="C:/Program Files/<JDK 17>"      # Git Bash

# Both versions at once
./gradlew assembleRelease

# With Android Auto
./gradlew assembleFullRelease
# → app/build/outputs/apk/full/release/app-full-release.apk

# Without Android Auto (Lite)
./gradlew assembleLiteRelease
# → app/build/outputs/apk/lite/release/app-lite-release.apk

# Test build that installs next to the regular app
./gradlew assembleFullBeta
adb install -r app/build/outputs/apk/full/beta/app-full-beta.apk
```

> [!TIP]
> If Windows reports "The process cannot access the file", the Gradle daemon is still holding files open:
> run `./gradlew --stop` and build again.

<details>
<summary><b>🖥️ Test Android Auto on your PC (Desktop Head Unit)</b></summary>

<br/>

1. Install **"Android Auto Desktop Head Unit Emulator"** in the SDK Manager
2. Connect the phone via USB (USB debugging on)
3. In Android Auto: ⋮ → **"Start head unit server"**
4. Run `tools/android-auto-test.bat` (adjust the paths inside if necessary)
5. Open FoDrive in the window

</details>

---

## 🔧 Tech

<table>
<tr><td><b>Language & UI</b></td><td>Kotlin 2.0 · Jetpack Compose · Material 3 · custom Canvas graphics (speedometer, G-meter, charts)</td></tr>
<tr><td><b>Data</b></td><td>Room (SQLite) · SharedPreferences · Kotlin Coroutines & Flow</td></tr>
<tr><td><b>Location</b></td><td>Android <code>LocationManager</code> (GPS, 1 Hz) – <b>without</b> Google Play Services</td></tr>
<tr><td><b>Sensors</b></td><td>Gravity & linear acceleration sensor (fallback: accelerometer)</td></tr>
<tr><td><b>Map</b></td><td>osmdroid + OpenStreetMap, turned dark with a colour matrix</td></tr>
<tr><td><b>Android Auto</b></td><td>Car App Library 1.4 · NavigationTemplate + custom drawing surface (<code>full</code> variant only)</td></tr>
<tr><td><b>Background</b></td><td>Foreground service (location) + WakeLock</td></tr>
<tr><td><b>Languages</b></td><td>Android string resources (5 languages) · own language picker via <code>Lang.wrap()</code> · localised number/date formats</td></tr>
<tr><td><b>Build</b></td><td>Gradle 8.9 · AGP 8.7.3 · compile/target SDK 36 · min SDK 26 · product flavors <code>full</code> (with Android Auto) / <code>lite</code> (without)</td></tr>
</table>

<details>
<summary><b>📁 Project structure</b></summary>

```
app/src/
├── main/                        Shared code (full + lite)
│   ├── java/de/fodrive/app/
│   │   ├── FoDriveApp.kt        App start, channels, repair of interrupted trips
│   │   ├── MainActivity.kt      Navigation & bottom bar, language switching
│   │   ├── data/                💾 Room database & settings
│   │   ├── tracking/            🛰️ Recording, G-force estimation, trip calculation
│   │   ├── ui/                  🎨 Screens, speedometer, G-meter, charts, map
│   │   │   └── theme/           🔴 Colours & font
│   │   └── util/                🧰 Formatting, language (Lang), geo maths, GPX/CSV export
│   └── res/values*/strings.xml  🌍 Strings: English (default), -de, -fr, -es, -it
└── full/                        Variant with Android Auto only
    ├── AndroidManifest.xml      Android Auto service & permissions
    └── java/…/car/              🚗 Android Auto (service, screen, dashboard renderer)
```

</details>

---

## 🔒 Privacy

All trips stay **on your phone only**. No account, no cloud, no tracking.
The internet is only used for OpenStreetMap map tiles. You can export your data at any time as GPX or CSV.

---

## 🗺️ Roadmap

- [x] GPS tracking with live cockpit
- [x] Mount-independent G-force measurement
- [x] 0–50 / 0–100 km/h, driving score
- [x] History, map, charts, GPX/CSV export
- [x] Android Auto dashboard
- [x] Multilingual: German, English, French, Spanish, Italian
- [x] Two versions: with Android Auto (FoDrive) and without (FoDrive Lite)
- [x] Auto-start with Android Auto
- [x] Compare trips
- [x] Backup & restore
- [x] Home screen widget
- [ ] Route segments (timed sections you drive repeatedly)

---

## 🤖 Built with AI

FoDrive was developed with the help of **artificial intelligence** – most of the code, translations,
graphics and documentation were created with **Claude** (Anthropic). The idea, requirements, design wishes,
testing on real devices and all decisions came from the human behind the project.

> [!NOTE]
> AI-generated code can contain bugs. The app has been tested on a real device but is not a certified
> measuring instrument – values such as G-forces or 0–100 times are estimates.

---

## 📄 License

FoDrive is licensed under the **[Apache License 2.0](LICENSE)**.

| | |
|---|---|
| ✅ **Allowed** | Use (including commercially), modify, develop further, redistribute |
| 📌 **Required** | Include the license and the [`NOTICE`](NOTICE) file · mark modified files as changed |
| ❌ **Not allowed** | Passing the project off as your own without crediting the original · using the name or brand "FoDrive" for your own versions without attribution |

Anyone who develops FoDrive further and publishes it must make clear that their version is based on
**FoDrive by Pommesmajo08**.

---

<div align="center">

<sub>Built with ❤️, lots of 🔴 and 🤖 AI · © 2026 Pommesmajo08 · Apache 2.0 · Always drive attentively – only take measurements where it is legal.</sub>

</div>
