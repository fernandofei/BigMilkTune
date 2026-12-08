<p align="center">
  <img src="play-store/feature-graphic-1024x500.png" alt="BigMilkTune — Multi-Instrument String Tuner & Metronome for Android & Wear OS" width="820" />
</p>

<h1 align="center">BigMilkTune</h1>

<p align="center">
  <strong>Multi-Instrument String Tuner &amp; Haptic Metronome for Android Phones &amp; Wear OS Watches</strong><br/>
  11 String Instruments + Chromatic · 35 Tunings · 100% Free · Open Source · No Ads · 100% Offline
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Wear%20OS-2.0%2B%20(API%2026%2B)-2EE57D?style=flat-square&logo=wearos&logoColor=white" alt="Wear OS 2.0+" />
  <img src="https://img.shields.io/badge/Version-1.2.0-D91E3A?style=flat-square&logoColor=white" alt="Version 1.2.0" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" />
</p>

---

**BigMilkTune** is a free, lightweight, open-source multi-instrument string tuner and sample-accurate haptic metronome built with Kotlin & Jetpack Compose for **Android 7.0+ Phones & Tablets** (Material 3, ~1.5 MB) and **Wear OS 2.0+ Smartwatches** (Compose for Wear OS, ~2.5 MB), sharing a single pure-Kotlin DSP engine (`:shared`).

## Android Phone Screenshots

| Multi-Instrument Tuner | Instrument & Tuning Picker | Metronome | About |
| :---: | :---: | :---: | :---: |
| <img src="play-store/screenshots-phone/01-phone-tuner.png" width="175" /> | <img src="play-store/screenshots-phone/02-phone-tunings.png" width="175" /> | <img src="play-store/screenshots-phone/03-phone-metronome.png" width="175" /> | <img src="play-store/screenshots-phone/04-phone-about.png" width="175" /> |

## Wear OS Watch Screenshots

| Home | Tuner | Instrument Picker |
| :---: | :---: | :---: |
| <img src="play-store/screenshots/01-home.png" width="175" /> | <img src="play-store/screenshots/02-tuner.png" width="175" /> | <img src="play-store/screenshots/03-tunings.png" width="175" /> |

| Metronome | Options | About |
| :---: | :---: | :---: |
| <img src="play-store/screenshots/04-metronome.png" width="175" /> | <img src="play-store/screenshots/05-metronome-options.png" width="175" /> | <img src="play-store/screenshots/06-about.png" width="175" /> |

---

## Supported Instruments & Tunings (35 Presets)

| Instrument | Strings / Courses | Built-in Tunings |
| :--- | :--- | :--- |
| **Electric Guitar** | 6 & 7-string | Standard (`E A D G B e`), Drop D, Eb (Half-Step Down), D Standard, Drop C, 7-String Standard (`B E A D G B e`) |
| **Acoustic Guitar** | 6-string | Standard, Drop D, Open G, Open D, DADGAD, Open C |
| **Bass Guitar** | 4 & 5-string | 4-String Standard (`E1 A1 D2 G2`), 4-String Drop D, 4-String Eb, 5-String Standard (`B0 E1 A1 D2 G2`) |
| **Ukulele** | 4-string | Standard High-G (`G4 C4 E4 A4`), Low-G (`G3 C4 E4 A4`), Baritone (`D3 G3 B3 E4`), Traditional D Tuning |
| **Banjo** | 4 & 5-string | 5-String Open G (`g4 D3 G3 B3 D4`), 5-String Double C, 5-String Open D, 4-String Tenor Jazz (`C3 G3 D4 A4`) |
| **Cavaquinho** | 4-string | Brazilian Standard (`D4 G4 B4 D5`), Portuguese Standard (`D4 G4 B4 E5`), C Tuning / Minho (`C4 G4 A4 D5`) |
| **Viola Caipira** | 10-string (5 courses) | Cebolao in D (`A2 D3 F#3 A3 D4`), Cebolao in E (`B2 E3 G#3 B3 E4`), Rio Abaixo / Open G (`G2 D3 G3 B3 D4`) |
| **Classical Viola** | 4-string bowed | Standard (`C3 G3 D4 A4`) |
| **Violin** | 4-string bowed | Standard (`G3 D4 A4 E5`) |
| **Mandolin** | 8-string (4 courses) | Standard (`G3 D4 A4 E5`) |
| **Cello** | 4-string bowed | Standard (`C2 G2 D3 A3`) |
| **Chromatic** | Universal | All 12 notes (`28 Hz – 1600 Hz`) |

---

## Device Compatibility

- **Android Phones, Foldables & Tablets:** Android **7.0 Nougat (API 24)** through Android **16+ (API 36)**, responsive layouts for compact and large screens, all CPU architectures (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`).
- **Wear OS Smartwatches:** Wear OS **2.0 (API 26)** through **Wear OS 5.0+ (API 35+)** — compatible with Pixel Watch, Samsung Galaxy Watch, TicWatch, Fossil, OnePlus Watch, Xiaomi Watch, and both round and square displays.

---

## Features

### Multi-Instrument String Tuner
- **Adaptive YIN Pitch Detection Engine (`44.1 kHz`, `27.5 Hz – 1600 Hz`):** Fast, stable fundamental frequency detection tailored per instrument, including 2x-decimated low-end tracking for 4 & 5-string bass (`B0 = 30.87 Hz`), median filtering, and smooth spring needle animation.
- **Curved Arc Gauge:** Smooth `-50¢` to `+50¢` visual gauge with a glowing emerald-green `±5¢` sweet spot and subtle haptic pulse when locked in tune.
- **Instrument-Matched Reference Tones + String Lock:** Tap any string to hear a synthesized reference tone tailored to the instrument (plucked electric, acoustic, bright, harmonic-enhanced bass, or bowed string) and lock onto that target string.

### Sample-Accurate Haptic Metronome
- **Sample-Accurate PCM Audio Engine (`44.1 kHz`):** Streams audio directly via `AudioTrack` for zero drift from **30 to 240 BPM**.
- **Flexible Controls:** BPM slider, `−5/−1/+1/+5`, **Tap Tempo**, plus Wear OS **rotary crown** & touch BPM control.
- **Time Signatures:** `2/4`, `3/4`, `4/4`, `5/4`, `6/8`, `7/8`, and `Free`.
- **Subdivisions:** Quarter (`1x`), Eighth (`2x`), Triplet (`3x`), and Sixteenth (`4x`).
- **4 Sound Presets:** `Classic` (woodblock), `Click`, `Drum` (rimshot / hi-hat), and `Silent` (visual + haptic only).
- **Beat-1 Accent & Haptic Pulse:** Feel the tempo while playing.

---

## How to Install (Free)

Download the signed APK for your device from **[Releases](https://github.com/fernandofei/BigMilkTune/releases/latest)**:

### Android Phone / Tablet (`BigMilkTune-phone-v1.2.0.apk`)
1. Download **`BigMilkTune-phone-v1.2.0.apk`** on your Android device from **[Releases](https://github.com/fernandofei/BigMilkTune/releases/latest)**.
2. Tap the APK to install (allow "Install unknown apps" for your browser/files app if prompted).

### Wear OS Watch (`BigMilkTune-wear-v1.2.0.apk`)
- **From your Android Phone (No PC):** Download `BigMilkTune-wear-v1.2.0.apk`, enable **Wireless debugging** on your watch, and send it with **Wear Installer 2** or **Bugjaeger**.
- **From Mac / Linux / Windows (ADB Wi-Fi):**
  ```bash
  adb pair <WATCH_IP>:<PAIR_PORT> <6_DIGIT_CODE>
  adb connect <WATCH_IP>:<CONNECT_PORT>
  adb -s <WATCH_IP>:<CONNECT_PORT> install -r BigMilkTune-wear-v1.2.0.apk
  ```

---

## Project Structure & Build

- `:shared` — Shared adaptive YIN pitch detector (`minSdk = 24`), 11-instrument + Chromatic tuning catalog (35 tunings), multi-timbre tone generator, sample-accurate metronome engine, ViewModel, and comprehensive unit tests.
- `:mobile` — Android Phone & Tablet app (Material 3 Compose, `com.bigmilk.guitar`, `minSdk = 24`, `targetSdk = 36`, `versionCode = 10003`, `versionName = "1.2.0"`).
- `:app` — Wear OS Watch app (Compose for Wear OS, `com.bigmilk.guitar`, `minSdk = 26`, `targetSdk = 35`, `versionCode = 20003`, `versionName = "1.2.0"`).
- `play-store/` — Signed release AABs (`BigMilkTune-mobile-1.2.0-release.aab`, `BigMilkTune-wear-1.2.0-release.aab`), Play Console store listing copy, icons, feature graphic, and screenshots.
- `release-pack/` — Signed release APKs, `RELEASE_NOTES.md`, and `SHA256SUMS.txt`.

```bash
# Run shared unit tests (verifies all 11 instruments & 35 tunings)
./gradlew :shared:testDebugUnitTest

# Build Phone + Wear OS signed release AABs & APKs
./gradlew :mobile:bundleRelease :app:bundleRelease :mobile:assembleRelease :app:assembleRelease
```

---

## Privacy

BigMilkTune works **100% offline** with zero ads, zero analytics, and zero data collection. Microphone audio (`RECORD_AUDIO`) is analyzed exclusively on-device in real time and is never recorded or transmitted. See the [Privacy Policy](https://fernandofei.github.io/BigMilkTune/privacy-policy.html).

## Author & License

Created by **Fernando Morgado Leitao**.  
Released under the [MIT License](LICENSE).
