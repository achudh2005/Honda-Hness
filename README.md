# Honda H'ness Companion

Local-first Android companion app for the **Honda H'ness CB350**, tailored for the **iQOO Neo 10** (Java, XML + ViewBinding, Material Design 3, MVVM + Room).

## Highlights
- **Privacy & Honesty First:** All motorcycle data, odometer readings, fuel logs, rides, and documents stay on-device.
- **CI/CD:** GitHub Actions builds the debug APK and runs unit tests on every push (`android.yml`) and creates signed releases on `v*` tags (`release.yml`).
- **Maps API Key:** Never committed. Provided via `local.properties` (`MAPS_API_KEY=...`) or the `MAPS_API_KEY` GitHub secret. Restrict the key in Google Cloud Console by package name (`com.achudh.hnesscompanion`) and signing SHA-1.

## License
MIT
