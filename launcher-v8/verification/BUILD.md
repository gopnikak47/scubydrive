# Verified Build — ScubyDrive V8 Native Bench (`0.8.0-bench`)

- **Deliverable:** [ScubyDrive-v0.8.0-bench.apk](../apk/ScubyDrive-v0.8.0-bench.apk)
- **Package:** `com.scubydrive.launcher`, `versionCode 1`, `versionName 0.8.0-bench`
- **Size:** `749,133 bytes` (~732 KB)
- **SHA-256:** `1f03efa79b41c38160d57db11efd1730f2f70854d62043725998be96ed9ba130`
- **Typography, icons & map preview:** Bundled **Google Sans** static subset (`Regular`, `Medium`, `Bold`; ~72 KB each, 512 glyphs, full Vietnamese coverage, SIL OFL 1.1) with Stitch-matched negative letter-spacing/tight line-height + **Material Symbols Rounded** (`launcher-v8/src/main/res/drawable/`, 30 icons + M3 brand logo & adaptive icon, Apache-2.0) + original generated flat 2D urban navigation map illustrations (`map_preview_dark.jpg`, `map_preview_light.jpg`) rendered via `MapPreviewView` over the instant `MapSchematicView` fallback (zero copyrighted Google Maps screenshots/tiles).
- **Plan fixture:** `launcher-v8/fixtures/synthetic_plan_api29_2000x1200.json` (**synthetic test fixture only** — not a real vehicle or AHU scan)
- **SDK compatibility:** `minSdkVersion 28` (Android 9), `targetSdkVersion 29` (from plan fixture), `compileSdkVersion 34` (Android 14)
- **ABIs:** Universal pure Java — zero `.so` native libraries (`native-code:` absent from `badging.txt`)
- **Requested permissions:** None (`aapt2 dump permissions` lists only `package: com.scubydrive.launcher`)
- **Manifest audit:** Single exported `MainActivity` with `MAIN` + `LAUNCHER` only. Zero `HOME` category, `BOOT_COMPLETED`, `receiver`, `service`, `provider`, `SYSTEM_ALERT_WINDOW`, or `WebView`. Android 11+ `<queries>` entries cover only allowlisted official apps/actions (`Maps`, `YouTube Music`, `Spotify`, `Android Auto`, `ACTION_DIAL`, `ACTION_BLUETOOTH_SETTINGS`, `geo:`, `CATEGORY_APP_MUSIC`).

## Toolchain & Signing

- JDK `21` (`javac --release 8 -encoding UTF-8 -Xlint:deprecation`)
- Android SDK Build Tools `35.0.0` (`aapt2`, `d8 --min-api 28`, `zipalign -f -p 4`, `apksigner`)
- Android SDK Platform `34` (`compileSdk=34 >= max(targetSdk, 30)`)
- Signing: Fresh ephemeral demo certificate (`CN=ScubyDrive V8 Bench Demo`, RSA-2048, SHA-256 cert digest `ca305ea562f822aa9c17c807f828d47672ff557f653688216247fdf64f71d68d`). Verified with the v3 scheme, which Android 9+ supports; v1 and v2 are not needed at this minSdk (`signature.txt`). **Not a production release key; private keystore is never committed.**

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

All 14 screens and 3 home presets were rendered at 2000x1200@240, 1280x720, 1024x600, 800x480 and 600x1024 (portrait) without clipped controls; screens too tall for a short display scroll. The current build was rendered at all five sizes on API 28; API 29 and 36 were rendered on earlier builds. These checks ran outside this repository and are not part of CI.

## Android 10 (API 29) Emulator Verification

> The emulator results and screenshot below belong to the earlier build `ccee1ebc…`, before the 30 December 2026 fixes. The current APK has not been re-run on an emulator.

- **Emulator:** Android Emulator `37.3.10.0`, AVD `scuby_api29_x64` (`system-images;android-29;default;x86_64`), **software CPU emulation (TCG, `-accel off`, no `/dev/kvm`)**, SwiftShader GLES, 2048 MB RAM.
- **Install & stability:** `adb install -r -t` succeeded; **zero crashes** (`NO CRASHES FOUND` in `adb logcat -d *:E` for `com.scubydrive|AndroidRuntime|FATAL EXCEPTION`).
- **App startup timing (TCG software emulation only — NOT AHU hardware speed, NOT OS boot):**
  - `ScubyDriveStartup: first_frame_ms=11857` (`screen=HOME`, `api=29`, `plan_tier=balanced`)
  - `ActivityTaskManager: Fully drawn +19s635ms`, `Displayed +25s393ms` (`am start -S -W` reported `WaitTime: 15898`, `Status: timeout` due to software TCG launch latency >15s; activity reached `mCurrentFocus=MainActivity` and rendered cleanly).
- **Exported screenshot:** Per owner request, exactly **1 single screenshot** exported in [docs/screenshots/v8-emulator/01-home-nav.png](../../docs/screenshots/v8-emulator/01-home-nav.png) (`2000×1200 @ 240 dpi`, dark Navigation Home showing Stitch-aligned flush-left Google Sans clock/date, calm header pills, `MapPreviewView` original dark 2D urban navigation map thumbnail, tightened `YouTube Music` / `Điện thoại` cards, taller bottom status strip with 2-line `Apple CarPlay / Android Auto` and silver sedan TPMS tile, and larger Material 3 dock).
- Previous multi-screen capture (prior to the Google Sans + Material 3 icon upgrade) remains in Git history at commit `399e0c5`.

## Limitations

- Not tested on a physical AHU or vehicle. Emulator software timing is not predictive of real AHU cold boot or OEM camera latency.
- Visual reference was the owner-supplied ScubyDrive V6 export archive (`ScubyDrive-V6-Full-HD-31jtku.zip`) because Google Stitch (`stitch.google.com`) requires interactive Google Sign-In unavailable in the remote build environment.
- No live Google Maps tiles, Bluetooth HFP background reliability, Apple CarPlay, TPMS sensors, or OEM camera integration.
