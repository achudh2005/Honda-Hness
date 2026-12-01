# Defect Severity, Priority & Fix Policy

## 1. Severity Definitions
| Severity | Name | Definition | Examples |
|---|---|---|---|
| **S1** | **Blocker** | App crash, ANR, data loss/corruption, security/privacy leak, safety rule violation, or **any interference with motorcycle Bluetooth unit / Honda RoadSync**. | Crash on ride stop; unencrypted document readable externally; app drops bike BT connection; API key in APK. |
| **S2** | **Critical** | Core P0/P1 feature completely unusable with no reasonable workaround. | Previous Track does nothing on Spotify; Ride tracking stops recording when screen turns off; Backup restore fails on valid zip. |
| **S3** | **Major** | Feature produces wrong output or fails in a specific edge case, but a workaround exists. | Mileage chart axis clipped; Bluetooth status takes >5s to update on reconnect; Light mode contrast below 4.5:1 on one card. |
| **S4** | **Minor / Cosmetic** | Minor UI alignment, typo, non-blocking visual glitch, or polish item. | Minor padding mismatch at 130% font scale; truncation of long station name. |

## 2. Priority Rules
- **P0 (Immediate):** All S1 blockers and S2 criticals on P0 modules (Music, Bluetooth, Ride Tracking, Backup/Restore). Fix before any beta or release tag.
- **P1 (High):** S2 on P1 modules, S3 on P0 modules. Must be resolved before `v0.9.0-rc.1`.
- **P2 (Normal):** S3 on P1/P2 modules, S4 polish items. Resolve if low-risk; otherwise document S4 in Known Limitations.

## 3. Mandatory Fix & Regression Loop (Sub-Phase 11F)
Every defect fix must follow all 6 steps:
1. **Reproduce & Root-Cause:** Identify exact root cause. Never "fix" by swallowing exceptions, ignoring errors, or hiding UI.
2. **Focused Fix:** Implement in a clean commit referencing the issue (e.g., `fix(bluetooth): debounce ACL flapping (#12)`).
3. **Regression Test:** Add at least one automated test (JUnit/Room/Espresso) or a new manual case in `TEST_CASES.md`.
4. **Device Re-Test:** Re-run the failed case and surrounding module cases on a real device (iQOO Neo 10).
5. **Green CI:** Full GitHub Actions workflow must pass.
6. **Evidence Closure:** Close the issue only with a comment recording test evidence, device, build, and commit hash.
