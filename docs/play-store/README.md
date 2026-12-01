# FoDrive – Play-Store-Release

## 1. Bauen

```bash
export JAVA_HOME="C:/Program Files/Amazon Corretto/jdk17.0.6_10"   # beliebiges JDK 17
./gradlew bundlePlayRelease
# → app/build/outputs/bundle/playRelease/app-play-release.aab   (diese Datei hochladen)
```

Vor **jedem** neuen Upload `versionCode` in `app/build.gradle.kts` erhöhen (und `versionName` anpassen),
dazu einen Changelog `fastlane/metadata/android/<sprache>/changelogs/<versionCode>.txt` anlegen.

### Varianten
| Variante | Inhalt | Signatur | Zweck |
|---|---|---|---|
| `play` | ohne Android Auto | Upload-Schlüssel | Play Store (`bundlePlayRelease`) |
| `full` | mit Android-Auto-Dashboard | Debug-Key | privat per adb (`assembleFullRelease`) |
| `*Beta` | wie oben, Paket `de.fodrive.app.beta` | Debug-Key | Test parallel zur installierten App |

**Warum ohne Android Auto?** Die Android-Auto-Version meldet sich als Navigations-App (nur so gibt es eine freie
Zeichenfläche) und akzeptiert jeden Host. Beides lehnt Google bei einer Nicht-Navigations-App ab.
Für Fahrdaten-Dashboards gibt es keine zulässige Android-Auto-Kategorie.

## 2. Upload-Schlüssel – UNBEDINGT SICHERN

- Schlüssel: `%USERPROFILE%\.android\fodrive-upload.jks` (Alias `fodrive-upload`)
- Passwort: steht in `keystore.properties` im Projektroot (von Git ignoriert)
- SHA-256: `91:1A:46:F8:45:6C:B2:A3:B6:8D:52:0A:52:47:93:73:A2:20:36:FB:BC:28:AB:1B:68:A3:92:93:FD:BE:C5:A2`

Beide Dateien in einen Passwortmanager oder auf einen USB-Stick sichern. Am Heim-PC `keystore.properties` ins
Projekt kopieren und `storeFile` anpassen. In der Play Console **„Play App Signing“** aktiviert lassen (Standard):
Dann verwaltet Google den eigentlichen App-Schlüssel, und ein verlorener Upload-Schlüssel kann über den Support
zurückgesetzt werden.

## 3. Play Console – Eingaben

**App erstellen:** Name „FoDrive“, Standardsprache Deutsch, App (nicht Spiel), kostenlos.
Paketname `de.fodrive.app` – **ist nach dem ersten Upload endgültig.**

**Store-Eintrag** (Texte in `fastlane/metadata/android/<sprache>/`):
- `title.txt` (≤ 30), `short_description.txt` (≤ 80), `full_description.txt` (≤ 4000) – für de-DE, en-US, fr-FR, es-ES, it-IT
- App-Symbol: `docs/play-store/graphics/icon-512.png`
- Feature-Grafik: `docs/play-store/graphics/feature-graphic-1024x500.png`
- **Screenshots fehlen noch:** mind. 2 Handy-Screenshots (am besten 4–8, nach einer echten Fahrt mit Daten:
  Live-Tacho, G-Meter, Fahrtdetail mit Karte, Statistik). `adb exec-out screencap -p > shot.png`
- Kategorie: **Auto & Fahrzeuge**

**Datenschutzerklärung:** `docs/privacy-policy.md` – vorher `[E-MAIL-ADRESSE EINTRAGEN]` ersetzen und öffentlich
hosten (z. B. GitHub Pages oder als öffentliche Datei im Repo), URL in der Console eintragen.

**Datensicherheit (Data safety)** – Empfehlung:
- „Erhebt oder teilt die App Nutzerdaten?“ → **Nein.** Standort und Sensordaten werden nur auf dem Gerät
  verarbeitet und nie an den Entwickler übertragen (laut Google keine „Erhebung“).
- Hinweis: Beim Anzeigen der Karte lädt osmdroid Kacheln von OpenStreetMap (IP + Kartenausschnitt). Das steht
  in der Datenschutzerklärung. Wer ganz vorsichtig sein will, gibt „Ungefährer Standort → geteilt → App-Funktion“ an.

**Berechtigungen / Deklarationen:**
- **Vordergrunddienst-Typ „location“:** Deklarationsformular ausfüllen. Begründung: „Aufzeichnung einer vom Nutzer
  gestarteten Fahrt (Strecke, Geschwindigkeit, G-Kräfte) bei ausgeschaltetem Bildschirm; jederzeit über die
  Benachrichtigung beendbar.“ Google verlangt dafür ein **kurzes Video** (YouTube-Link, nicht gelistet):
  Fahrt starten → Benachrichtigung zeigen → Bildschirm aus → Fahrt beenden.
- Standort im Hintergrund wird **nicht** genutzt (kein `ACCESS_BACKGROUND_LOCATION`) → keine Zusatzprüfung.

**Weitere Pflichtangaben:** Inhaltseinstufung (Fragebogen: keine kritischen Inhalte → USK 0 / PEGI 3),
Zielgruppe 18+ (vermeidet die Familienrichtlinien), keine Werbung, keine Regierungs-/Finanz-/Gesundheits-App.

**Neues privates Entwicklerkonto?** Dann verlangt Google vor dem Produktionsrelease einen **geschlossenen Test mit
mindestens 12 Testern über 14 Tage**. Also zuerst den Track „Geschlossener Test“ nutzen.

## 4. Hinweise / Risiken

- **OpenStreetMap-Kacheln:** Die Nutzungsrichtlinie der OSMF erlaubt den kostenlosen Kachelserver nur bei geringer
  Last und verbietet ihn für Apps mit hoher Verbreitung. Wächst die App, auf einen Kachelanbieter umstellen
  (z. B. MapTiler, Stadia Maps, Thunderforest – meist mit API-Schlüssel und Gratiskontingent).
- **Installation neben der privaten Version:** Play- und private Version haben dasselbe Paket `de.fodrive.app`, aber
  verschiedene Signaturen. Vor der Installation aus dem Play Store muss die private Version deinstalliert werden
  (dabei gehen die lokalen Fahrten verloren).
