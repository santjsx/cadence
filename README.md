# 2027

Minimal, offline-first **2027 habit instrument** for Android (Kotlin, Jetpack Compose, Glance) paired with a live product site.

- **Website:** https://santjsx.github.io/2027/
- **Releases (APK):** https://github.com/santjsx/2027/releases/latest
- **Repository:** https://github.com/santjsx/2027

## Core System
- **Four Weighted Pillars:** Mind `20%` (capped 100%), Body `20%` (uncapped), Career `50%` (uncapped), AI Arsenal `10%` (monthly milestone, excluded from Daily Pulse & weekly scores).
- **Green Day:** `≥ 5 of 8` daily habits completed.
- **Exact 2027 Calendar Math:** Non-leap year (`365` days), February has `4` exact weeks, partial Week 5 blocks scale pro-rata with unrounded `Double` intermediates.
- **8-State Pace-Adjusted Grading:** `Not Started` → `Missed Week` → `Superhuman` → `Overachiever` → `Target Achieved` → `Strong` → `On Track` → `Work Hard` (red pillar alerts remain visible even in Superhuman months).

## Tech Stack
- **UI & Motion:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Material 3, edge-to-edge, OLED Black & Warm Paper themes, custom Canvas visuals, spring-driven controls.
- **Architecture:** MVVM + unidirectional `StateFlow`, Hilt `2.52`, Room `2.6.1` (KSP), DataStore `1.1.1`, `kotlinx-datetime`, `kotlinx-serialization-json`.
- **Platform:** WorkManager `2.9.1` nightly reminders (`02:00 AM` grace cutoff), Jetpack Glance `1.1.1` 2×2 & 4×2 home widgets, JSON/CSV backup & restore via SAF, pooled haptic/tone feedback.

## Build & Test
```bash
git clone https://github.com/santjsx/2027.git
cd 2027
gradle testDebugUnitTest assembleDebug assembleRelease
```

## CI & Deployment
- **`.github/workflows/android.yml`** — Runs JUnit 4 scoring tests, builds `2027-release.apk` & `2027-debug.apk`, uploads build artifacts, and publishes tagged GitHub Releases (`v*`).
- **`.github/workflows/pages.yml`** — Deploys `website/` directly to GitHub Pages.
