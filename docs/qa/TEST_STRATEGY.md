# Honda H'ness Companion – Test Strategy (Phase 11)

## 1. Scope & Safety Boundaries
This strategy covers end-to-end quality assurance for **Honda H'ness Companion** (`com.achudh.hnesscompanion`, `minSdk 26`, `targetSdk 35`) across all 15 functional modules (**A–O**), 22 screens, and background services.

### Non-Negotiable Safety & Honesty Rules
- **No bike electronics interference:** The app must never modify, control, send commands to, or reverse-engineer the motorcycle's ECU, ABS, cluster, firmware, or factory Bluetooth unit.
- **No prohibited Bluetooth APIs:** No `BLUETOOTH_SCAN`, no GATT service scanning, no sniffing. Only `BLUETOOTH_CONNECT` + `getBondedDevices()` + A2DP/HFP profile proxies + `AudioDeviceCallback` + standard broadcasts.
- **Dual-device Bluetooth monitoring:** The app may label bonded devices (`Bike unit`, `Headset`, `Other`), monitor connection states live, and show/assist with active audio routes without ever silently forcing routes or disturbing Honda RoadSync. Any interference with the bike unit or RoadSync is an **S1 Blocker**.
- **Honest UI wording:** Ride speeds/distances are labelled GPS-based; odometer readings are "entered by you"; music controls state "controls the music app on this phone".

## 2. Key Risks & Mitigations
| Risk | Impact | Mitigation |
|---|---|---|
| OriginOS / Funtouch OS aggressive background killing on iQOO Neo 10 | Interrupted ride tracking, missed reminders, dead notification listener | Dedicated iQOO reliability checklist, foreground service `location`, WorkManager daily checks, 45-min & 2-hr soak tests |
| Bluetooth ACL flapping / dual-device race conditions | Stale UI state, crashes, notification spam | Debounced state updates, single Bluetooth state manager, lifecycle-safe receiver unregistration |
| Data loss during Room DB migration or `.zip` restore | Loss of rides, fuel logs, encrypted documents | `MigrationTestHelper` tests, WAL checkpoint before backup, automatic safety backup before restore |
| Missing `MAPS_API_KEY` or offline conditions | Navigation crash or blank map | Graceful "Map key not configured" banner + Google Maps hand-off (`mode=l`) |
| Sensitive data exposure | Leaks of RC/Insurance PDFs or personal info | AES-256-GCM Android Keystore encryption, `allowBackup="false"`, diagnostics export scrubbing |

## 3. Test Levels & Priority Order
### P0 Priority Order
1. **Music Controller (Module B)** – especially Previous Track visibility, Smart Previous, Spotify & YouTube Music compatibility.
2. **Bluetooth & Dual-Device Connection Management (Module J)** – 25-case real-device matrix (`Bike unit` + `Headset`).
3. **Ride Tracking & Data Safety (Module E)** – GPS accuracy filtering, screen-off continuity, crash recovery, CSV/GPX export.
4. **Backup & Restore (Module O13–O14)** – `.zip` integrity, schema checks, automatic safety backup, corrupt file handling.
5. **Reminders & Notifications (Modules G, K)** – WorkManager checks, Mark Done/Snooze actions, incoming call info.
6. **Smart Navigation (Module C)** – Routes API `TWO_WHEELER`/`DRIVE`, Google Maps hand-off, speed safety lock.
7. **Voice Assistant (Module D)** – user-initiated `SpeechRecognizer`, deterministic parser, TTS ducking, manual fallbacks.

### Test Levels
- **Unit Tests (JUnit):** Pure Java business logic (mileage, GPS filtering, command parser, unit conversions, analytics, backup validation, CSV/GPX).
- **Persistence & Migration Tests (Room / `MigrationTestHelper`):** DAO CRUD, foreign-key cascades, migration paths.
- **Instrumented UI & Stress Tests (Espresso + `adb shell monkey`):** Main user flows on API 35 emulator, rotation, 130% font scale, Dark/Light themes, process death.
- **Static Quality Gates:** Android Lint, StrictMode (debug), LeakCanary (debug), APK secret/key scan.
- **Real-Device Lab & 25-User Closed Beta:** iQOO Neo 10 (primary) + diverse API 35+ devices across 2 beta rounds (`beta.1`, `beta.2`, `rc.1`).

## 4. Environments & Tools
- **Primary Target Device:** iQOO Neo 10 (Android 15 / API 35, OriginOS / Funtouch OS).
- **Secondary Devices:** API 35+ phones across multiple OEMs (beta cohort T01–T25).
- **CI/CD:** GitHub Actions (`ubuntu-latest`, JDK 17, Gradle 8.11.1, `assembleDebug`, `testDebugUnitTest`, lint, release signing on `v*` tags).
- **Tools:** JUnit 4, Espresso, Android Lint, LeakCanary (debug), `adb logcat`, `adb shell monkey`, `apkanalyzer`.

## 5. Entry & Exit Criteria
- **Entry to Phase 11B–11C:** All Modules A–O implemented; CI debug build green.
- **Entry to 25-User Beta (11D–11E):** 11B automated gates green; 11C Bluetooth dual-device matrix executed with 0 open S1/S2 defects.
- **Release Exit Criteria (11H):**
  - 100% of P0 & P1 test cases **PASS** on real iQOO Neo 10.
  - Bluetooth cases 1–25 **PASS** with zero interference to bike unit or Honda RoadSync.
  - Two-round 25-user beta completed (>= 20/25 responses, all triaged).
  - **0 open S1, S2, S3** defects; all S4 documented in Known Limitations.
  - **0 crashes and 0 ANRs** in final regression (`rc.1`) and last 7 days of beta.
  - Signed `v1.0.0` APK + SHA-256 checksum verified.

## 6. Schedule (Sub-Phases 11A–11H)
- **11A:** Test Strategy, Test Cases, Defect Policy, Traceability Matrix.
- **11B:** Automated Tests (Unit, Room/Migrations, Espresso, Lint, StrictMode, LeakCanary, Monkey).
- **11C:** Dual-Device Bluetooth Lab & Audio Validation (25 cases × 3 runs).
- **11D–11E:** Beta Package (`v0.9.0-beta.1`), Diagnostics Export, 25-User Closed Beta (Rounds 1 & 2).
- **11F:** Defect Fix Loop & Regression Verification.
- **11G–11H:** Full Regression (`v0.9.0-rc.1`), Performance/Accessibility/Security Audit, `QA_SIGN_OFF.md`, `v1.0.0` Release.
