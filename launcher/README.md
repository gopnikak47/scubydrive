# ScubyDrive — launcher demo and V7 Bench

**Current Android source: [V7 Bench](BENCH-V7.md).** The Android APK uses a separate package (`com.scubydrive.bench`, version 0.7.0-bench, versionCode 3), with isolated-test-only app shortcuts and app-private appearance settings. The V6 APK and desktop mockup below are historical; they do not describe the current Android runtime. [V7 Bench APK](apk/ScubyDrive-v0.7.0-bench.apk) was successfully built and statically verified. See [V7 verification](verification/v7-bench/BUILD.md). No vehicle installation or safety verification is implied.

## Historical V6 desktop mockup

A standalone **offline** Android Activity and interactive UI mockup. Original launcher source is MIT licensed (see LICENSE). Product and service names are independent third-party references; no affiliation or endorsement is implied. This companion does not implement or replace the OEM Home app. It accompanies the read-only ScubyDrive AHU audit skill in the integrated package.

- Package: `com.scubydrive.demo`
- Source version: `0.7.0-dev` (versionCode 2); retained downloadable APK is the older `0.6.0-demo` (versionCode 1).
- Target/compile SDK: 29 (Android 10); min SDK: 23
- Landscape layout (designed for 2000 × 1200, scales to other landscape sizes)
- MAIN + LAUNCHER is the normal app-picker launch entry; no HOME intent category, accessibility service, boot receiver, overlays, device admin, or permissions.
- The display, features, and states are mockups only. **No actual** location, call, contact, Android Auto, CarPlay, Bluetooth, TPMS, sensors, media session, Spotify, YouTube Music, ADB, vehicle bus, or OEM camera integration. Spotify and YouTube Music are labels for simulated audio sources only; no account link, service playback, API, or data access. Audio, song progress, and the sample paired phone name `Hanh's Pixel 11 Fold` are fabricated demo states. No real song, lyrics, official album artwork, third-party map screenshot, or private device data is packaged.
- Entropy / Beach Bunny / Emotional Creature / 2022 / 3:41 credits: [artist release](https://beachbunny.bandcamp.com/album/emotional-creature). The cover-like artwork is original illustrative SVG; no copyrighted music or recordings are included.
- The map and coastal wallpaper are original static SVG illustrations; no third-party navigation data.
- A manual “Demo · Lái xe / Demo · Đã đỗ” switch simulates driving/parking. It is not a real vehicle safety interlock. Settings, pairing, widgets, wallpaper, music-source changes, help and PiP are restricted in the mock driving state. No actual vehicle-linked functionality.
- WebView loads bundled local HTML/CSS/JS, does not grant access to other local files or content providers, and blocks network loads. No JS bridge and no external dependencies at runtime.

## Run the offline preview on a desktop
Open `src/main/assets/index.html` in a browser. It displays the source mockup, not a running Android application. The full-screen map is a stylized schematic, not Google Maps. Android 10 WebView version and actual display/touch behavior require validation on an appropriate isolated test device or emulator before any installation plan.

## Build the APK on Linux
Prerequisites: a compatible Java runtime, zip/unzip, Android SDK Platform 29, Android SDK Build Tools 35.0.0 for Linux, and Eclipse ECJ 3.39.0. Obtain Android SDK components from official channels under their terms. The source does not redistribute the SDK or compiler. Place files like so or set the documented environment variables:

- `ANDROID_JAR` = path to API 29 `android.jar`
- `ANDROID_BUILD_TOOLS` = path to the directory containing aapt, d8, zipalign, apksigner
- `ECJ_JAR` = path to ECJ 3.39.0 jar (from Maven Central)
- `DEMO_KEYSTORE` = (optional) existing demo keystore path with the build script's alias and test password

```sh
./build.sh
```

Expected artifact from current source: `build/ScubyDrive-v0.7.0-bench.apk`. The GitHub Actions workflow also packages this APK and static verification text. The build script compiles Java bytecode, generates DEX, assembles resources and assets, aligns and signs with a locally generated demo certificate, and verifies the signature and manifest. It intentionally excludes the test private key from source control and from the distributed package. This is not release signing. A later build with a new key cannot update an installed instance using an older signing certificate. Do not use the included demo signing workflow as the release signing process.

Exact tested component archives:
- Google repository `platform-29_r05.zip`, SHA-1 `9d8a7e0ffa5168dbca6c60355b9129c6c7572aff`.
- Google repository `build-tools_r35_linux.zip`, SHA-1 `2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc`.
- Maven Central `org.eclipse.jdt:ecj:3.39.0`, SHA-1 `da787c5669578ffd5324bf29c18b361904a5a1bb`.

## V7 launcher development

The V6 interactive layout is the starting point (not a pixel-identical recreation of the Stitch screenshots). The six-destination dock, expanded app drawer with direct audio-source simulations, connection and Settings screens, and parked-only Boot Diagnostics screen run by bundled local HTML/CSS/JS. Primary home controls render before decorative wallpaper is enabled; the simulated playback timer runs only when playing and visible. Native app readiness is reported once following the local readiness flag and WebView visual-state callback. This is an app-start marker, not an OS boot or vehicle safety metric. [Profile and boot guide](../references/boot-performance.md).

The owner is designing brand/logo assets separately; the startup placeholder is local and does not intentionally add a delay. No OEM logo, firmware animation or boot settings are changed.

The earlier V7 design-only milestone was unbuilt locally. The new bench build runs through the GitHub Actions workflow; see its artifact and checks for the current build result. Retained APK and `verification/` apply to V6 only. No Android runtime, PiP, OEM connectivity or hardware compatibility has been verified.

## Safety and scope
Build and review offline. This package has not been installed or executed on any Android head unit, vehicle or OEM camera system. It does not establish physical-device compatibility, driver safety, legality, or data availability. The ScubyDrive skill remains a strict read-only Android inspection workflow. Do not install or replace the launcher on an actual vehicle-connected AHU without separate manufacturer/installer-approved procedure, authorization and evaluation. Do not use this demonstration while driving; preserve all existing OEM controls and camera display priority.

## Verification
The build produces `badging.txt`, `permissions.txt`, `manifest.txt`, `signature.txt` and `SHA256SUMS.txt` under `build/`. Use these to independently verify package ID, SDK targets, declared permissions and signing schemes.

### V7 checks (offline)

- Python ADB and timing-analysis tests: 25 passed using fictitious data.
- `node test-state.cjs`: passed; includes new dock, ready flag, deferred decoration, idle playback timer, Boot Diagnostics, and park gates.
- `node test-dom.cjs`: not rerun successfully here (LinkeDOM absent).
- Optional `CHROMIUM_PATH=/path/to/chromium node test-browser.cjs` tests desktop layout/event smoke checks at three resolutions; Playwright and a working Chromium are required. Not run successfully here (browser binary absent). Optional `PREVIEW_DIR` may point to an existing local folder for screenshots.
- SDK/ECJ absent, so V7 has not been compiled or executed on API 29. No APK was replaced.

### Historical V6 tested results
- `node test-state.cjs`: passed the offline demo-state regression using a minimal stub; confirms logic/strings, not graphical layout.
- `node test-dom.cjs`: passed using LinkeDOM 0.18.12, including parsed HTML, event dispatch, simulated park/drive restrictions, audio source selection and pairing. To rerun with the DOM parser, install LinkeDOM 0.18.12 locally as a development dependency. It is not part of the APK.
- APK structure and signature verified statically with official aapt/APKSigner. `aapt dump permissions` shows only the package name (no requested permissions). The only start intent category is `android.intent.category.LAUNCHER`.
- Actual WebView visual rendering and Android installation were not tested. A local headless browser executable was unavailable and the corresponding download was denied; no vehicle or emulator was connected. The APK is an unvalidated stand-alone design demonstration.

