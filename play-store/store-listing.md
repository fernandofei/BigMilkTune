# BigMilkTune — Google Play Store Listing & Submission Guide (v1.2.0)

## 1. App Identity (Multi-Form-Factor: Android & Wear OS)
- **App Name:** `BigMilkTune`
- **Application ID (Package Name):** `com.bigmilk.guitar` (kept consistent for seamless Play Console & device updates across Android and Wear OS)
- **Version Name:** `1.2.0`
- **Version Codes (distinct as required by Google Play):**
  - **Android Phone & Tablet (`:mobile`):** `versionCode = 10003` (`play-store/BigMilkTune-mobile-1.2.0-release.aab`, `minSdk = 24` / Android 7.0+, `targetSdk = 36`)
  - **Wear OS (`:app`):** `versionCode = 20003` (`play-store/BigMilkTune-wear-1.2.0-release.aab`, `minSdk = 26` / Wear OS 2.0+, `targetSdk = 35`)
- **Price:** Free
- **Category:** Music & Audio
- **Contains Ads:** No
- **In-App Purchases:** No
- **Form Factors:** Android (Phones, Foldables, Tablets — Android 7.0+) & Wear OS (Wear OS 2.0, 3.0, 4.0, 5.0+, round & square)

---

## 2. Store Listing Copy — English (`en-US`, Default)

### App Name (max 30 chars — 11 chars)
```
BigMilkTune
```

### Short Description (max 80 chars — 79 chars)
```
Free multi-instrument string tuner (11 instruments) & haptic metronome. No ads.
```

### Full Description (max 4000 chars)
```
BigMilkTune puts a fast, studio-grade multi-instrument string tuner and sample-accurate haptic metronome on your Android phone, tablet, and Wear OS smartwatch — completely free, 100% offline, and ad-free.

Designed with a high-contrast dark OLED interface, 1-tap instrument switching, rotary crown & touch support across Wear OS generations, and real-time YIN pitch tracking, BigMilkTune lets you tune virtually any string instrument and practice rhythm anywhere.

BROAD DEVICE COMPATIBILITY
• Works on Android 7.0 (Nougat) through Android 16+ — including older and compact smartphones, tablets, and foldables
• Works across Wear OS 2.0, 3.0, 4.0, and 5.0+ smartwatches (Pixel Watch, Samsung Galaxy Watch, TicWatch, Fossil, OnePlus Watch, Xiaomi Watch, round and square displays)

MULTI-INSTRUMENT STRING TUNER (11 INSTRUMENTS + CHROMATIC · 35 TUNINGS)
• Real-time YIN pitch detection engine (44.1 kHz, 28 Hz – 1600 Hz) with instrument-tailored frequency ranges — from 5-string bass low B0 (30.9 Hz) to violin and cavaquinho high E5 (659.3 Hz)
• Curved arc gauge with ±5 cent emerald-green sweet spot and subtle haptic pulse when locked in tune
• Tap any string to hear an instrument-matched synthesized reference tone and lock onto that target string

SUPPORTED INSTRUMENTS & TUNINGS
• Electric Guitar: Standard, Drop D, Eb (Half-Step Down), D Standard, Drop C, 7-String Standard
• Acoustic Guitar: Standard, Drop D, Open G, Open D, DADGAD, Open C
• Bass Guitar: 4-String Standard (E-A-D-G), 4-String Drop D, 4-String Eb, 5-String Standard (B-E-A-D-G)
• Ukulele: Standard High-G (G-C-E-A), Low-G, Baritone (D-G-B-E), Traditional D Tuning
• Banjo: 5-String Open G, 5-String Double C, 5-String Open D, 4-String Tenor Jazz
• Cavaquinho: Brazilian Standard (D-G-B-D), Portuguese Standard (D-G-B-E), C Tuning (Minho)
• Viola Caipira (10-String / 5 Courses): Cebolao in D, Cebolao in E, Rio Abaixo (Open G)
• Classical Viola: Standard (C-G-D-A)
• Violin: Standard (G-D-A-E)
• Mandolin (8-String / 4 Courses): Standard (G-D-A-E)
• Cello: Standard (C-G-D-A)
• Chromatic Mode: All 12 notes (28 Hz – 1600 Hz)

SAMPLE-ACCURATE HAPTIC METRONOME
• Zero-drift 44.1 kHz PCM audio engine (30 – 240 BPM)
• Adjust BPM smoothly via slider, −5/−1/+1/+5 buttons, Tap Tempo, or your Wear OS rotary crown
• Time signatures: 2/4, 3/4, 4/4, 5/4, 6/8, 7/8, and Free
• Subdivisions: Quarter (1x), Eighth (2x), Triplet (3x), Sixteenth (4x)
• 4 sound presets: Classic woodblock, Digital Click, Drum rim/hi-hat, and Silent (visual + haptic only)
• Configurable beat-1 accent and haptic vibration so you can feel the tempo while playing

PRIVACY FIRST
• 100% free, no ads, no accounts, no tracking, works completely offline
• Microphone audio is processed strictly on-device in real time and is never recorded or transmitted
```

### Release Notes / What's New (`en-US`, max 500 chars)
```
BigMilkTune v1.2.0 — Rebrand & Broad Compatibility Update!
• Renamed to BigMilkTune to reflect full multi-instrument support (11 string instruments + Chromatic, 35 tunings)
• Expanded Android compatibility down to Android 7.0 (API 24+) with responsive layouts for older/compact phones, tablets & foldables
• Expanded Wear OS compatibility down to Wear OS 2.0 (API 26+) supporting older & newer round and square smartwatches
```

---

## 3. Play Console Submission Checklist

- **App access:** All functionality is available without special access.
- **Ads:** No, my app does not contain ads.
- **Content rating (IARC):** No violence, no user interaction, no location sharing, no purchases -> Everyone.
- **Target audience:** 13+ (avoids extra Families Policy review paperwork).
- **Data Safety:**
  - *Does your app collect or share any of the required user data types?* -> **No**.
- **Privacy Policy URL:**
  - `https://fernandofei.github.io/BigMilkTune/privacy-policy.html`
- **Upload Bundles & Assets (Closed Testing -> Production):**
  1. Upload `play-store/BigMilkTune-mobile-1.2.0-release.aab` (`versionCode = 10003`) to the **Android (Phone)** track.
  2. Upload `play-store/BigMilkTune-wear-1.2.0-release.aab` (`versionCode = 20003`) to the **Wear OS** track.
  3. Upload `play-store/icon-512x512.png`, `play-store/feature-graphic-1024x500.png`, the 4 phone screenshots from `play-store/screenshots-phone/` under **Phone**, and the 6 square PNGs from `play-store/screenshots/` under **Wear OS**.
