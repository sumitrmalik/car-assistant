# CHANGELOG

## 2026-12-16 - Step 1: Project skeleton (IOT)
- Added Android Auto car app skeleton (Kotlin, Car App Library, IOT category).
- Added `HomeScreen` template screen and `CarAssistantService`/`CarAssistantSession`.
- Added manifest with Android Auto IOT descriptor and required permissions placeholders.
- No house-control actions yet. No secrets.

### Added by build run (2026-12-16)
- Gradle wrapper 8.14.3.
- `local.properties` pointing to installed Android SDK.
- AGP 8.13.0, Kotlin 2.2.20.
- `compileSdk`/`targetSdk` set to 36 (installed SDK platform).
- Debug build succeeded:
  `car-assistant/app/build/outputs/apk/debug/app-debug.apk`
- `adb devices`: phone attached later: `RZCY11GRCTW`.
- Debug APK installed on S24+ with `adb install -r`.
- Phone launcher activity started once for install verification.
- Android Auto developer mode enabled on phone.
- Android Auto head unit server started on phone.
- DHU 2.0 installed to `SDK\extras\google\auto`.
- `adb forward tcp:5277 tcp:5277` set.
- DHU launched with `--adb=5277` and connected.
- First DHU app launch failed:
  `IllegalArgumentException: Min API level not declared in manifest (androidx.car.app.minCarApiLevel)`
- Fix: added `androidx.car.app.minCarAppApiLevel = 1` to `AndroidManifest.xml`.
- Rebuilt debug APK and reinstalled on S24+.

### Test (DHU first, then parked car)
1. Connect Samsung S24+ with USB debugging enabled and accept the USB debugging prompt.
2. Install debug app on Samsung S24+.
3. Enable Android Auto developer mode on phone; start Desktop Head Unit (DHU).
4. Launch DHU, open "Car Assistant". Expect "Home controls" screen with 5 device rows and "No action sent" note.
5. Parked car test (wired/wireless): confirm same screen appears. Do not test while driving.

### Undo
- Delete `car-assistant/` folder or revert this commit.
