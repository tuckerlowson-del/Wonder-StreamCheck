# Wonder StreamCheck

**Wonder Studios streaming control platform — Android first.**

Wonder StreamCheck is being built as a coordinated streaming control system:
- **Android:** first control-centre app and local monitoring interface.
- **iPhone 14 companion:** planned camera, microphone and device-status bridge, subject to iOS permissions and APIs.
- **Windows:** planned desktop control centre.

## Current status

Version **0.1.0** is the initial Android foundation:
- Dark streaming-dashboard interface.
- Device and broadcast status placeholders.
- Opt-in microphone loudness monitor showing dBFS levels.
- Android runtime permission request for microphone access.
- GitHub Actions workflow to build and upload a debug APK.

This is an early development build. Device pairing, camera preview, network diagnostics, simulator, reports and actual platform broadcasting integrations are not implemented yet.

## Build

Requirements: JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs the Android build workflow for pushes to `main`, pull requests, and manual dispatch (where available).

## Privacy and safety

- Microphone monitoring is opt-in and begins only after the user taps **START MIC MONITOR** and grants Android's microphone permission.
- Audio samples are processed locally to calculate loudness. The app does not save or upload microphone audio.
- Remote device control is not implemented. Future pairing must use explicit device approval, authenticated sessions, encrypted transport and visible connection controls.
- iOS system settings cannot be bypassed; the iPhone companion will expose only capabilities Apple permits.

## Project structure

- `app/` — native Kotlin Android application.
- `.github/workflows/android-build.yml` — Android CI and debug APK artifact workflow.

## License

No license has been selected yet. All rights reserved by default; do not redistribute or reuse this project without permission.
