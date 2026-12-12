<p align="center">
  <img src="iconApp.png" alt="MediMinder App Icon" width="128" height="128" />
</p>

<h1 align="center">MediMinder</h1>

<p align="center">
  <strong>Moderne Android- &amp; Wear OS-App für Medikamenten-Erinnerungen, Schnell-Einnahme und Langzeitstatistik im Material-3-Glas-Design.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-1.0-72E8F8?style=flat-square" alt="Version 1.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Wear%20OS-3.0%2B%20(API%2030)-4285F4?style=flat-square&logo=wearos&logoColor=white" alt="Wear OS 3.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.3%20%7C%20Compose%20M3-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Compose" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" />
</p>

---

## Überblick

**MediMinder** hilft dir dabei, deine Medikamente und Nahrungsergänzungsmittel zuverlässig im Blick zu behalten — komplett **offline-first**, ohne Cloud-Zwang und mit nahtloser **Wear OS Companion-App** sowie einem blitzschnellen **Home-Screen-Widget**.

### Highlights

- **Medikamente verwalten**: Konfigurierbare Liste mit Name, Dosierung, Darreichungsform (Tablette, Kapsel, Tropfen, Spray, Injektion, Pulver, Sonstiges), Häufigkeit (täglich, 2×/3× täglich, bestimmte Wochentage, alle X Tage, bei Bedarf), Akzentfarbe, Notizen und optionalem **Bestandszähler**.
- **Flexible Reminder**: Beliebig viele Erinnerungszeiten mit Wochentags-Auswahl und Mehrfach-Zuordnung von Medikamenten.
  - **Einstellbare Reminder-Art**: *Benachrichtigung (Ton + Vibration)*, *Nur Vibration (diskret)*, *Alarm (dringend / Vollbild)* oder *Still*.
  - Direkte Aktionen in der Benachrichtigung: **Eingenommen**, **Schlummern (Snooze)** und **Überspringen**.
- **Schnelle & vorzeitige Einnahme**:
  - **Responsives Home-Screen-Widget (Jetpack Glance)**: Im kompakten 2×1-Format zeigt es nur die nächste offene Uhrzeit und einen sofort reagierenden Haken-Button (`✓`); größer skaliert zeigt es den gesamten Tagesüberblick.
  - **Wear OS Companion-App & Tile**: Moderne Material-3-Expressive-Optik mit rundem Scroll-Morphing (`TransformingLazyColumn`), 1-Tap-Bestätigung (*Früher nehmen* / *Eingenommen*), eigener Kachel (Tile) und bidirektionalem **Wearable Data Layer Sync**.
- **Langzeitstatistik**: Einnahmetreue in %, aktuelle & Rekord-Serie, Zeiträume (**7 Tage · 30 Tage · 90 Tage · Gesamt**), Tages-Balkendiagramm, 28-Tage-Heatmap, Pro-Medikament-Auswertung und Verlauf mit Quelle (*App*, *Widget*, *Watch*, *Hinweis*).
- **Biometrische App-Sperre**: Optionaler Schutz per Fingerabdruck, Gesichtserkennung oder Geräte-PIN mit wählbarer Sperr-Verzögerung (*Sofort*, *1 Min.*, *5 Min.*).
- **Stylisches Material-3-Design mit Transparenz-Effekten**:
  - Atmosphärischer Verlaufshintergrund mit halbtransparenten Glass-Karten und weichem Scroll-Fade.
  - **Dunkel-, Hell- und System-Modus**, optionales **Material You (Dynamic Color)** sowie **6 frei wählbare Akzentfarben** (*Cyan*, *Smaragd*, *Indigo*, *Koralle*, *Bernstein*, *Violett*).
  - Optionale **Symbol-only Navigationsleiste** für einen besonders minimalistischen Look.

---

## Architektur & Module

| Modul | Beschreibung |
| :--- | :--- |
| **`:app`** | Smartphone- & Tablet-App (Jetpack Compose Material 3, Room, DataStore, BiometricPrompt, AlarmManager, Jetpack Glance Widget, Wearable Data Layer) |
| **`:wear`** | Wear OS Companion-App (Wear Compose Material 3 mit `TransformingLazyColumn`, ProtoLayout Tile, WearableListenerService & lokale Offline-Zwischenspeicherung) |
| **`:shared`** | Gemeinsames Kotlin-Modul mit serialisierbaren Sync-Modellen, Enums und Data-Layer-Pfaden |

Beide Apps teilen sich dieselbe `applicationId` (`uk.sotsog.medireminder`) und Release-Signatur, damit der Google Play Services Wearable Data Layer zuverlässig zwischen Smartphone und Uhr synchronisiert.

---

## Installation

### Fertige Release-APKs (empfohlen)
Lade die aktuellen signierten APKs aus den **[GitHub Releases](https://github.com/sotsoguk/mediminder/releases)** herunter:
- `MediMinder-v1.0-phone.apk` → auf dem Android-Smartphone installieren
- `MediMinder-v1.0-wear.apk` → per ADB / WLAN-Debugging (oder *Wear Installer 2*) auf der Wear OS Uhr installieren

> **Tipp:** Kompatibel mit **Obtainium** für automatische Updates direkt aus GitHub Releases.

### Selbst bauen

```bash
# Unit-Tests ausführen
./gradlew :app:testDebugUnitTest

# Debug-APKs bauen
./gradlew :app:assembleDebug :wear:assembleDebug

# Signierte Release-APKs bauen (optional mit keystore.properties im Projektroot)
./gradlew :app:assembleRelease :wear:assembleRelease
```

---

## Datenschutz

Alle Daten (Medikamente, Erinnerungen, Einnahme-Verlauf und Statistiken) bleiben **ausschließlich lokal** auf deinem Smartphone und deiner gekoppelten Wear OS Uhr. Es gibt keine Cloud, kein Tracking und keine Analytik.

## Lizenz

Dieses Projekt steht unter der [MIT-Lizenz](LICENSE).
