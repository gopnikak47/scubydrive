# Verified Build — ScubyDrive V8 Native Bench (`0.8.0-bench`)

- **Deliverable:** [ScubyDrive-v0.8.0-bench.apk](../apk/ScubyDrive-v0.8.0-bench.apk)
- **Package:** `com.scubydrive.launcher`, `versionCode 1`, `versionName 0.8.0-bench`
- **Size:** `781,967 bytes` (~764 KB)
- **SHA-256:** `ba5dae2b045a00d5e22710edcd2e74174a2da2fe07f90ebaefe6852d91f830c8`
- **Typography, icons & map preview:** Bundled **Google Sans** static subset (`Regular`, `Medium`, `Bold`; ~72 KB each, 512 glyphs, full Vietnamese coverage, SIL OFL 1.1) with Stitch-matched negative letter-spacing/tight line-height + **Material Symbols Rounded** (`launcher-v8/src/main/res/drawable/`, 30 icons + M3 brand logo & adaptive icon, Apache-2.0) + original generated flat 2D urban navigation map illustrations (`map_preview_dark.jpg`, `map_preview_light.jpg`) rendered via `MapPreviewView` over the instant `MapSchematicView` fallback (zero copyrighted Google Maps screenshots/tiles).
- **Plan fixture:** `launcher-v8/fixtures/synthetic_plan_api29_2000x1200.json` (**synthetic test fixture only** — not a real vehicle or AHU scan)
- **SDK compatibility:** `minSdkVersion 28` (Android 9), `targetSdkVersion 29` (from plan fixture), `compileSdkVersion 36` (Android 16)
- **ABIs:** Universal pure Java — zero `.so` native libraries (`native-code:` absent from `badging.txt`)
- **Requested permissions:** Seven, listed in [permissions.txt](permissions.txt) and explained in the [launcher README](../README.md). No `INTERNET`.
- **Logos:** Built from committed files only, so the CarPlay and Android Auto logos are not included.
- **Manifest audit:** Exported `MainActivity` with `LAUNCHER` and `HOME` filters, and two services that stay off until the owner allows them: `ProjectionSwitch` (notification access) and `CallBox` (accessibility). Zero `BOOT_COMPLETED`, `receiver`, `provider`, `SYSTEM_ALERT_WINDOW`, or `WebView`. Android 11+ `<queries>` entries cover only allowlisted official apps/actions (`Maps`, `YouTube Music`, `Spotify`, `Android Auto`, `ACTION_DIAL`, `ACTION_BLUETOOTH_SETTINGS`, `geo:`, `CATEGORY_APP_MUSIC`).

## Toolchain & Signing

- JDK `21` (`javac --release 8 -encoding UTF-8 -Xlint:deprecation`)
- Android SDK Build Tools `36.0.0` (`aapt2`, `d8 --min-api 28`, `zipalign -f -p 4`, `apksigner`)
- Android SDK Platform `36` (`compileSdk=36 >= max(targetSdk, 30)`)
- Signing: Demo certificate (`CN=ScubyDrive V8 Bench Demo`, RSA-2048, SHA-256 cert digest `1e4ad5ad4e4d588f1da1bc17e254c94f9a3ace58816a9702033e79ea2749effc`). Verified with the v3 scheme, which Android 9+ supports; v1 and v2 are not needed at this minSdk (`signature.txt`). **Not a production release key; private keystore is never committed.**

## Verification Artifacts

- [SHA256SUMS.txt](SHA256SUMS.txt)
- [signature.txt](signature.txt)
- [badging.txt](badging.txt)
- [permissions.txt](permissions.txt)
- [manifest.txt](manifest.txt)

## Offline Tests (All Passed)

- `python3 -m unittest discover -s tests -v`: **47 tests OK** (includes `tests/test_v8_plan_config.py`)
- `node launcher/test-state.cjs`: **PASS** (historical V6/V7 regression)
- `node launcher/test-bench.cjs`: **PASS** (historical V7 regression)
- `com.scubydrive.demo.BenchRouteTest`: **PASS** (historical V7 route test)
- `com.scubydrive.launcher.LauncherCoreTest`: **PASS** (V8 state, allowlist, capability gates, responsive metrics)

## Layout Checks (Robolectric, not an emulator)

All 14 screens and 3 home presets were rendered at 2000x1200@240, 1280x720, 1024x600, 800x480 and 600x1024 (portrait) without clipped controls; screens too tall for a short display scroll. These ran on earlier builds, not on this APK. These checks ran outside this repository and are not part of CI.

## Android 10 (API 29) Emulator Verification

> The emulator results and screenshot below belong to the earlier build `ccee1ebc…`, before the 30 December 2026 fixes. This APK was installed fresh on an Android 16 emulator at 1024x672 with no permissions granted; Home, Apps, Bluetooth, Settings and the player opened without a crash.

- **Emulator:** Android Emulator `37.3.10.0`, AVD `scuby_api29_x64` (`system-images;android-29;default;x86_64`), **software CPU emulation (TCG, `-accel off`, no `/dev/kvm`)**, SwiftShader GLES, 2048 MB RAM.
- **Install & stability:** `adb install -r -t` succeeded; **zero crashes** (`NO CRASHES FOUND` in `adb logcat -d *:E` for `com.scubydrive|AndroidRuntime|FATAL EXCEPTION`).
- **App startup timing (TCG software emulation only — NOT AHU hardware speed, NOT OS boot):**
  - `ScubyDriveStartup: first_frame_ms=11857` (`screen=HOME`, `api=29`, `plan_tier=balanced`)
  - `ActivityTaskManager: Fully drawn +19s635ms`, `Displayed +25s393ms` (`am start -S -W` reported `WaitTime: 15898`, `Status: timeout` due to software TCG launch latency >15s; activity reached `mCurrentFocus=MainActivity` and rendered cleanly).
- **Exported screenshot:** Per owner request, exactly **1 single screenshot** exported in [docs/screenshots/v8-emulator/01-home-nav.png](../../docs/screenshots/v8-emulator/01-home-nav.png) (`2000×1200 @ 240 dpi`, dark Navigation Home showing Stitch-aligned flush-left Google Sans clock/date, calm header pills, `MapPreviewView` original dark 2D urban navigation map thumbnail, tightened `YouTube Music` / `Điện thoại` cards, taller bottom status strip with 2-line `Apple CarPlay / Android Auto` and silver sedan TPMS tile, and larger Material 3 dock).
- Previous multi-screen capture (prior to the Google Sans + Material 3 icon upgrade) remains in Git history at commit `399e0c5`.

## Limitations

- The same source, built with the two logos, ran on one Android 9 head unit; this exact file did not. See the [test results](../../README.en.md#tested-in-a-real-car). Emulator software timing is not predictive of real AHU cold boot or OEM camera latency.
- Visual reference was the owner-supplied ScubyDrive V6 export archive (`ScubyDrive-V6-Full-HD-31jtku.zip`) because Google Stitch (`stitch.google.com`) requires interactive Google Sign-In unavailable in the remote build environment.
- No live Google Maps tiles or OEM camera integration. CarPlay and Android Auto run in separate apps; tire values come from the installed TPMS app.
