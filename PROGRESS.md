# Development Progress

## Phase 1 – Foundation, CI/CD, Navigation Shell, Onboarding & Permissions
- **Date:** 2026-12-01
- **Status:** In progress (verifying CI build)
- **Implemented:**
  - Part 1.1: Java + XML + ViewBinding + Material 3 + MVVM + Room + Navigation Component (`BottomNavigationView`: Home, Music, Navigate, Rides, Settings) + shared `AppExecutors`.
  - Part 1.2 & 1.3: Permission Setup & iQOO/OriginOS "Keep the app reliable" checklist (Location, Notifications, Notification Listener, Bluetooth Connect, Microphone, Battery Optimization exemption, App Info deep link).
  - Part 1.4: GitHub Actions CI (`.github/workflows/android.yml`) and Release (`.github/workflows/release.yml`) workflows with `MAPS_API_KEY` manifest placeholder.
  - Part 1.6: Base-unit conversion helpers (`UnitConverter`: paise, metres, millis, tenths of km) + `UnitConverterTest`.
  - Screens 1, 2, 3: SplashScreen API, 4-page Onboarding with Skip, Permission Setup.
  - Module O1–O3 (initial): Dark (default) / Light / System theme switching persisted in Room (`UserSettings`).
