# ScubyDrive

**An Android in-car interface shaped around the device you actually own.**

[Tiếng Việt](README.md) · English  
`Currently in development` · `V8 Native Bench` · [MIT License](LICENSE)

[**Download V8 APK**](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) · [Install the skill](INSTALLATION.md) · [Android source](launcher-v8/) · [Test results](#testing-and-evidence)

![ScubyDrive V8 on an Android 10 emulator](docs/screenshots/v8-emulator/01-home-nav.png)

*Actual emulator capture, Android 10, 2000 × 1200 px, from an earlier V8 build. This is neither a screenshot of the latest APK nor an in-car photo; the map is an illustration.*

## Why ScubyDrive?

Aftermarket Android head units (AHUs) vary enormously. Two units marketed with the same Android version may report different API levels, memory, screen sizes and built-in apps. A single fixed launcher configuration cannot account for every device.

ScubyDrive brings two components together in one open-source project:

- **Scooby-Doo skill** for Codex, Claude Code and compatible agents: capture a bounded, read-only Android snapshot, plan for the device and build a corresponding APK.
- **ScubyDrive Launcher V8**: a native Android interface for navigation, music, phone, connectivity and straightforward access to apps.

The aim is to make better use of the hardware already installed, with less visual clutter and a lighter interface. This is not a firmware modification or a replacement for vehicle safety systems.

> **30 December 2026 milestone:** a build from the V8 source ran on the project owner's Android 9, 1024 × 600 head unit. Apple CarPlay and Android Auto were tested through separate receiver apps; after optimization, the owner reported both projections working well. This is a single-device test, not universal compatibility or driver-safety certification.

## What V8 does

V8 uses Java and native Android Views, without WebView or native `.so` libraries. Its V6-inspired Material 3 interface uses Google Sans, Material Symbols Rounded, original wallpapers and responsive layouts for short displays.

| Feature | Behavior and boundaries |
| --- | --- |
| Home | Three presets for navigation, audio and a minimal layout; reorganize the app grid, change font size, wallpaper and light/dark theme. The owner may select ScubyDrive as Home; it never makes itself the default. |
| Navigation | Opens installed Google Maps or Vietmap Live. The Home map preview is an original illustration, not a live map or GPS feed provided by ScubyDrive. |
| Music | Controls a compatible Android player and opens installed Spotify or YouTube Music. Track title, artist and cover come from the active media session when notification access is enabled and metadata is available. No built-in streaming service. |
| Apple CarPlay / Android Auto | Launches separately installed **DiPlay** and **Open Headunit**. Ends the active projection before opening the other; CarPlay-to-Android-Auto switching requires notification access. Multiple connected Android phones can be selected. **When the car starts**, ScubyDrive opens CarPlay or Android Auto once, as soon as the phone is connected by Bluetooth; choose the priority or turn it off in Settings. |
| Bluetooth and phone | Shows connected phone names and paired devices; searching, pairing, connecting and removing devices are implemented for compatible units. The in-launcher call bar supports user actions with appropriate permissions; HFP and cross-app scenarios are not fully validated. |
| Tire pressure (TPMS) | Displays fresh, valid readings logged by a compatible installed TPMS app (`com.syt.tmps`) when permission is granted; missing data is indicated rather than fabricated. The TPMS app is started in the background, without opening its screen. Does not directly read vehicle sensors or buses. |
| Picture-in-picture | Uses Android's system PiP API on supported devices, not a simulated overlay. |
| Device adaptation | dp-based responsive layouts, touch targets designed to be at least 48dp, scrolling when height is constrained, and RAM-tier wallpaper downsampling. |

ScubyDrive does not implement phone-projection protocols or bundle DiPlay or Open Headunit. Install compatible receiver software/hardware separately using each upstream project's guidance. Readability and straightforward controls are design goals; the interface has not been validated while driving.

## Testing and evidence

### Tested in a real car

The following results were reported by the project owner on **30 December 2026** for a single **Android 9 (API 28), 1024 × 600** head unit. The in-car V8 source build included the two optional projection logos.

| Item | Reported result |
| --- | --- |
| Install, launch and owner-selected Home | Passed; no crash recorded |
| Home, Apps and Settings at 1024 × 600 | Displayed correctly |
| Four tire pressures | Matched the installed TPMS app |
| Wireless CarPlay through DiPlay | Connected and projected |
| Wireless Android Auto through Open Headunit | Projected; owner reported it working well after optimization |
| Switching CarPlay ↔ Android Auto | Passed both directions, ending the current session before opening the other |
| Bluetooth | Connected phone name and paired-device list displayed |
| Music | Track title and artist displayed; music played from the phone is no longer paused by the unit; the owner reports it plays through with an iPhone |
| Power cycle | Returns to selected Home, then opens CarPlay by itself; the owner reports it works |
| 360 camera | The Home button opens the unit's own camera screen; the owner reports it works |
| In-launcher call bar | Displayed the number and End button during a real call |

An earlier test before optimization reported occasional CarPlay stutter; wireless Android Auto audio interruptions coincided with ADB traffic over weak Wi-Fi. The owner later reported both projections working well. No quantified latency, long-term reliability or cross-device results are claimed. For further checks, end wireless ADB and check connectivity in a parked setting; do not change settings while driving.

**Still unverified in the car:** Bluetooth-only music (audio in the relevant test came through Android Auto), pairing a new Bluetooth device, cross-app call bar and Answer/Decline actions, reverse/360 camera and turn indicators during calls or projection, OS boot/camera latency and use while driving. The call bar and Bluetooth list were tested on an emulator with stand-in apps and simulated data.

### Which evidence belongs to which build?

| Evidence | Scope |
| --- | --- |
| [Downloadable APK](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) | Neutral icons instead of the two platform logos. Fresh install and smoke test reported on an Android 16 emulator at 1024 × 672, with permissions not granted; Home, Apps, Bluetooth, Settings and player opened. **This exact file has not been tested in the car.** |
| Physical head-unit build | Same source, optional logos added; owner-reported results above on one Android 9 unit. |
| [Home image at the top](docs/screenshots/v8-emulator/01-home-nav.png) | Earlier `ccee1ebc…` V8 build on Android 10 emulator, 2000 × 1200. |
| [GitHub Actions](https://github.com/gopnikak47/scubydrive/actions/runs/53112748258) | Successful offline tests, APK build/verification and artifact upload for [98cfca0](https://github.com/gopnikak47/scubydrive/commit/98cfca0dd9f7cfef406cee7fbd7ff387e664fe93); not an in-car test. |

The [build report](launcher-v8/verification/BUILD.md) records 47 passing Python tests, two Node suites and two Java suites. Robolectric layout checks covered 14 screens and all three Home presets on earlier builds (API 28/29/36 and sizes including 800 × 480 and 1024 × 600); they were not a fresh layout test of this exact APK. Earlier software-CPU-emulator startup measurements do not represent Android OS or camera boot times in a vehicle.

## Try ScubyDrive

### V8 native bench APK

| Detail | Value |
| --- | --- |
| File | [ScubyDrive-v0.8.0-bench.apk](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) |
| Package | `com.scubydrive.launcher` |
| Version | `0.8.0-bench` (versionCode 1) |
| SDK | Min 28 (Android 9), target 29, compile 36 |
| Size | 781,967 bytes (~764 KiB) |
| Permissions / native libraries | 7 declared permissions; 0 native `.so` libraries; no Internet permission |
| Signing | APK Signature Scheme v3, development demo key |

```text
SHA-256: ba5dae2b045a00d5e22710edcd2e74174a2da2fe07f90ebaefe6852d91f830c8
```

[Checksum](launcher-v8/verification/SHA256SUMS.txt) · [Manifest](launcher-v8/verification/manifest.txt) · [Signature](launcher-v8/verification/signature.txt)

Start with an Android 9+ emulator or an isolated bench unit. The current artifact is a development build, **not a production release**. Earlier V8 builds may use different signing keys, preventing an in-place update; do not uninstall a working in-car app. The owner may select ScubyDrive as Home where appropriate, while preserving the original launcher and safety functions.

## Install the skill and build for your device

```mermaid
flowchart LR
    A["Read-only scan · 10–15 s"] --> B["Save report · disconnect ADB"]
    B --> C["Plan offline"]
    C --> D["Build native APK"]
    D --> E["Verify on bench/emulator"]
```

### 1. Prepare

Clone the repository. Preserve the folder containing `SKILL.md`, `scripts/`, `references/` and `launcher-v8/`; install the whole folder in the compatible agent's skill directory as `scooby-doo` using [INSTALLATION.md](INSTALLATION.md). Installing the skill does not install the Android app.

Prepare Python 3.9+, Android SDK Platform Tools, JDK 17/21 and Android SDK. The script checks Build Tools 35.0.0, 34.0.0 and 33.0.2 in that order, or accepts an explicit tool directory via `ANDROID_BUILD_TOOLS` and platform JAR via `ANDROID_JAR`. The platform needs to satisfy at least `max(targetSdk, 30)`. The committed APK was built with JDK 21 and Build Tools/Platform 36.

### 2. Scan briefly, then disconnect

Run only when the device owner confirms the exact already-authorized ADB target, safe stationary conditions and permission for a read-only scan:

```bash
mkdir -p "$HOME/scubydrive-private"
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary \
  --output "$HOME/scubydrive-private/ahu-scan.json"
# Disconnect ADB immediately, even with a partial result.
python3 scripts/plan_launcher.py "$HOME/scubydrive-private/ahu-scan.json" \
  --output "$HOME/scubydrive-private/launcher-plan.json"
bash launcher-v8/build.sh --plan "$HOME/scubydrive-private/launcher-plan.json"
```

The host-side ADB deadline defaults to 10 seconds and is capped at 15 seconds, with no automatic retry. The AHU need not remain powered while planning, downloading tools or building. This is not a guarantee about total vehicle power-on time or firmware execution. The planning tool can assess API 21+, while V8 requires Android 9/API 28+. Missing SDK/display evidence blocks a device-specific build rather than triggering guesswork.

For a build with the default synthetic API 29 profile only:

```bash
bash launcher-v8/build.sh
```

APK, checksum, manifest, permissions and signature reports are written to `launcher-v8/build/`. See [SCANNER.md](SCANNER.md), [universal build workflow](references/universal-build.md), [SKILL.md](SKILL.md) and the [V8 source guide](launcher-v8/README.md).

Apple CarPlay and Android Auto logos are not included in the repository. The build uses neutral icons unless authorized PNG images are supplied at `launcher-v8/src/main/assets/brand/carplay.png` and `android_auto.png`. Do not distribute trademark assets without appropriate rights.

### 3. Optional permissions and separate apps

The owner chooses which permissions are needed through a suitable bench procedure or manufacturer/installer-approved process. Basic launcher use does not require enabling everything.

| Permission / service | Purpose |
| --- | --- |
| `READ_LOGS` | Reads TPMS values from a compatible app's logs; powerful permission, grant only if needed. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE_LOCATION` | Lists and discovers nearby Bluetooth devices; no GPS position is read. Some pairing/connection operations use hidden Android Bluetooth methods, with device-dependent behavior. |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Shows network state in the launcher header. |
| `ANSWER_PHONE_CALLS` | User-initiated call controls; no autonomous answering or hangup. |
| Notification access — ProjectionSwitch | Accesses active media sessions and relevant projection notifications for switching between receiver apps. |
| Accessibility — CallBox | Powerful opt-in function for compatible head units: interacts with the unit's own call box and displays an accessibility-window call bar; also supports the tested unit's audio mode transition. |

Both notification listener and accessibility services are inactive until the owner enables them. **Accessibility can perform gestures and retrieve window content**; event delivery is scoped to the unit's `com.ts.MainUI` app. The implementation attempts to avoid displaying its call bar over camera screens and projections with their own call controls; this behavior is not verified in the car. Do not assume camera priority works on every unit. [Detailed permissions and limitations](launcher-v8/README.md#safety--limitations).

## Source, safety and contributing

| Component | Location |
| --- | --- |
| Skill and guidance | [SKILL.md](SKILL.md), [INSTALLATION.md](INSTALLATION.md), [references/](references/) |
| Scanner and planner | [scripts/](scripts/), [SCANNER.md](SCANNER.md) |
| V8 launcher | [launcher-v8/](launcher-v8/) |
| Tests | [tests/](tests/), [launcher-v8/tests/](launcher-v8/tests/) |
| Designs and screenshots | [docs/](docs/) |

The skill captures approved Android-only evidence. It never installs apps, changes Home, enables wireless ADB or modifies vehicle systems automatically. The launcher does not access CAN/LIN, MCU, ECU, OBD, Vehicle HAL, root, firmware or OEM cameras directly. It declares no `INTERNET`, `SYSTEM_ALERT_WINDOW`, boot receiver or provider; the opt-in accessibility windows are not ordinary system-overlay permission. External apps may require their own connectivity.

Do not test while driving. API compatibility is not a vehicle-safety guarantee. Contributions are welcome through [GitHub Issues](https://github.com/gopnikak47/scubydrive/issues). Share the Android API, display size and steps to reproduce using synthetic fixtures or sanitized data, not private app inventories, live logs, device serials, personal information or signing keys.

## Previous versions

| Version | Resources |
| --- | --- |
| V7 Bench | [APK](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Build report](launcher/verification/v7-bench/BUILD.md) — historical WebView bench build |
| V6 | [Design screens](docs/screens/) · [Glass](docs/glass/) · [Sneak peek](docs/sneak-peek/) · [Image notes](docs/IMAGE-NOTES.md) — mockups, not V8 APK captures |
| Reference profile | [Honda City 2018 / Zestech ZX10+](profiles/honda-city-2018-zx10plus.json) — reference target, not hardware certification |

## License and credits

- Concept, development and direction: [@gopnikak47](https://github.com/gopnikak47).
- Technical, design and documentation assistance: Chiikawa, Claude Code, Antigravity and Google Stitch.
- **[Open Headunit](https://github.com/andreknieriem/open-headunit)** (AGPL-3.0) and **[DiPlay](https://github.com/shihabal3amri/DiPlay)** (GPL-3.0): thanks to their authors and contributors for the independent phone-projection receiver projects. Neither project's source nor binary is bundled in the ScubyDrive APK.
- Google Sans (SIL OFL 1.1), Material Symbols Rounded (Apache-2.0) and third-party assets retain their respective license terms.

Original ScubyDrive source is released under the [MIT License](LICENSE). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for attribution and terms. This project is not affiliated with, certified or endorsed by Apple, Google or any vehicle manufacturer.
