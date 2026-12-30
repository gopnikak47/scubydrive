# ScubyDrive

**An Android in-car interface shaped around the device you actually own.**

[Tiếng Việt](README.md) · English  
`Currently in development` · `V8 Native Bench` · [MIT](LICENSE)

[**Download V8 APK**](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) · [Install the skill](INSTALLATION.md) · [Verification results](launcher-v8/verification/BUILD.md)

![ScubyDrive V8 home screen on Android 10](docs/screenshots/v8-emulator/01-home-nav.png)

*Actual Android 10 emulator capture, 2000 × 1200 px, from an older V8 build. The current source **has been tested in a real car**, see [Tested in a real car](#tested-in-a-real-car). The map is an illustration, not live navigation.*

## What is ScubyDrive?

Android automotive head units (AHUs) vary widely in operating system, screen size, memory and integration capabilities. ScubyDrive aims to tailor an interface to the device's reported configuration instead of assuming the same hardware across every vehicle.

The repository combines two parts:

- **Scooby-Doo skill** for Codex, Claude Code and compatible agents. Capture read-only Android evidence over ADB, generate a device-specific plan and prepare a corresponding build.
- **ScubyDrive Launcher V8**, a native Android app with navigation shortcuts, audio, phone, apps and settings. Both the source and a bench APK are available.

ScubyDrive is an open-source project in active development, not an OEM launcher replacement or a product certified for use while driving.

## What's in V8

V8 is rebuilt with Java and native Android Views, without WebView or third-party runtime dependencies. It draws on the ScubyDrive V6 design, using Material 3, Google Sans, Material Symbols Rounded icons, original wallpapers and responsive layouts.

| Feature | Current scope |
| --- | --- |
| Home | Three presets focused on navigation, audio or a minimal layout |
| Apps and personalization | Reorderable app grid, light/dark themes, three wallpapers, font size and home layout editing |
| Maps | Original 2D illustration; opens installed Google Maps or a compatible app through an Android intent. No live GPS or embedded live map |
| Audio | Opens Spotify, YouTube Music or a compatible music app; shows the title, artist and, when the running player supplies one, the cover (needs notification access). Bluetooth music has no cover on Android 9. When Bluetooth music starts on the phone, even with another app open, ScubyDrive briefly opens the car's own Bluetooth music screen so the car does not pause it. No streaming-service integration |
| Phone and Bluetooth | Bluetooth device list: search, add, connect, remove; shows the connected phone. Calls show an Answer / Decline bar inside ScubyDrive (needs `ANSWER_PHONE_CALLS`). If the owner turns on accessibility access, ScubyDrive's call bar appears over any app in place of the car's own, except over the camera; the small button left on screen must be held to open, which prevents accidental taps. Hands-free HFP is unverified |
| Apple CarPlay / Android Auto | Opens separately installed apps when present: DiPlay for CarPlay, Open Headunit for Android Auto. Opening one ends the other; CarPlay to Android Auto needs notification access granted by the owner over adb. With two or more Android phones connected, ScubyDrive asks which one to use. ScubyDrive contains no code from either project and performs no projection itself |
| Picture-in-picture (PiP) | Calls the Android system PiP API when supported, rather than simulating an overlay |
| Tire pressure (TPMS) | Opens the installed TPMS app (`com.syt.tmps`). If the owner grants `READ_LOGS` over adb, Home shows four wheel pressures read from that app's log. If no value arrives after the car starts, ScubyDrive opens that app for just over a second and returns |

The interface prioritizes legibility, straightforward actions and generous touch targets. Short displays can scroll instead of clipping controls. Tested on one in-car head unit; driving-mode enforcement and compatibility with other hardware have not been verified.

## From device to APK

```mermaid
flowchart LR
    A["Read-only Android scan"] --> B["Save report, disconnect ADB"]
    B --> C["Plan offline"]
    C --> D["Build native launcher"]
    D --> E["Verify APK in an isolated environment"]
```

1. **Scan quickly:** select one previously authorized, safely stationary device. The shared host-side ADB budget defaults to 10 seconds, with a 15-second maximum and no automated retries. Capture permitted API, display size and density, memory, ABI and other Android-layer properties.
2. **Disconnect:** once the scan completes or saves a partial result, the AHU does not need to remain powered for design or build work.
3. **Plan offline:** choose an SDK baseline, responsive layout and resource tier. If essential evidence is missing, report it rather than guessing.
4. **Build and verify:** generate Java configuration and a manifest from the plan, build a standalone APK, then check its signature, manifest, permissions and checksum.

Scanning and planning do not assume a vehicle make, head-unit brand or fixed screen size. The planner handles the reviewed API 21+ range, while the **V8 launcher requires Android 9 (API 28) or later**. Older devices need a separate launcher. The ADB budget is a host-side time limit, not a guarantee of total vehicle power-on time.

[Scanner details](SCANNER.md) · [Device-specific build workflow](references/universal-build.md) · [Skill instructions](SKILL.md)

## Try it or build your own

### 1. Try the V8 bench APK on an emulator

| Detail | Committed APK |
| --- | --- |
| APK | [ScubyDrive-v0.8.0-bench.apk](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) |
| Package / version | `com.scubydrive.launcher` / `0.8.0-bench` (versionCode 1) |
| SDK | min 28 (Android 9), target 29, compile 36 |
| Size | 781,967 bytes (~764 KiB) |
| Declared permissions / native libraries | 7 / 0, no Internet permission |
| CarPlay and Android Auto logos | Not included; neutral icons are used |
| APK signing | V3 development demo signature, not for production |

SHA-256:

```text
e46be71ede5facd2634c6fe6414d6825019dea336fdc0dbb55c61ce81563ae3d
```

Use a fresh Android 9+ emulator or an isolated bench environment. This app does not replace the default launcher. Earlier V8 builds may have different signing keys, preventing an in-place update; prefer a clean emulator instead of uninstalling an existing app.

### 2. Install the skill and build for your device

Clone this repository and preserve the folder containing `SKILL.md`, `scripts/`, `references/` and `launcher-v8/`. Place the complete folder in your agent's skill directory as `scooby-doo`, following [INSTALLATION.md](INSTALLATION.md). Installing the skill does not install the Android app on a device.

Prepare Python 3.9+, Android SDK Platform Tools for scanning, JDK 17/21, SDK Build Tools 35.0.0 and a suitable Android SDK platform (at least max(targetSdk, 30)). Once the toolchain is ready:

```bash
# Build using the default synthetic Android 10 profile, 2000 × 1200 px
bash launcher-v8/build.sh
```

**CarPlay and Android Auto logos (optional).** They are Apple and Google trademarks, so they are not in this repository. To use them, add your own transparent PNGs, about 500 × 500 px, before building:

```text
launcher-v8/src/main/assets/brand/carplay.png
launcher-v8/src/main/assets/brand/android_auto.png
```

Possible sources on Wikimedia Commons: [CarPlay](https://commons.wikimedia.org/wiki/File:Apple_CarPlay_Logo.svg), [Android Auto](https://commons.wikimedia.org/wiki/File:Android_Auto_icon_(2026_update).png). Git ignores both files, and neutral icons are used without them. Check the trademark rules before distributing an APK that contains the logos.

For a device-specific build, scan only after confirming authorization and safe conditions. Keep device reports in a private folder outside the public repository:

```bash
mkdir -p "$HOME/scubydrive-private"
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary --output "$HOME/scubydrive-private/ahu-scan.json"
# Disconnect ADB here. The remaining steps use local files only.
python3 scripts/plan_launcher.py "$HOME/scubydrive-private/ahu-scan.json" --output "$HOME/scubydrive-private/launcher-plan.json"
bash launcher-v8/build.sh --plan "$HOME/scubydrive-private/launcher-plan.json"
```

### 3. Grant permissions on the head unit

The owner installs the app and grants these while parked. A feature without its permission hides itself or says so; the rest keeps working. They apply to the committed APK and to your own build.

```bash
adb shell pm grant com.scubydrive.launcher android.permission.READ_LOGS
adb shell pm grant com.scubydrive.launcher android.permission.ANSWER_PHONE_CALLS
adb shell pm grant com.scubydrive.launcher android.permission.ACCESS_FINE_LOCATION
adb shell cmd notification allow_listener com.scubydrive.launcher/com.scubydrive.launcher.platform.ProjectionSwitch
```

| Permission | Used for |
| --- | --- |
| `READ_LOGS` | Reading tire pressures from the TPMS app's log |
| `ANSWER_PHONE_CALLS` | Answering, declining and ending calls |
| `ACCESS_FINE_LOCATION` | Finding nearby Bluetooth devices (required by Android) |
| Notification access | The current song; switching from CarPlay to Android Auto |
| Accessibility: “Khung gọi của ScubyDrive” | The call bar over any app; keeping phone music playing while another app is open. Turn it on in Settings → Accessibility |

Accessibility is a powerful permission. ScubyDrive uses it only during a call or when phone music starts, receives events only from the tested head unit's own app (`com.ts.MainUI`), and never answers or hangs up by itself. On other head units it has no effect.

The APK and verification reports are written to `launcher-v8/build/`. See the [V8 source guide](launcher-v8/README.md) for configuration and test commands.

## Verification and development status

### Tested in a real car

On 30 December 2026, a build from this source was installed and run on the project owner's Android head unit: Android 9, 1024 × 600.

| Item | Result in the car |
| --- | --- |
| Install, launch, selection as the Home app | Passed, no crash recorded |
| Home, Apps and Settings at 1024 × 600 | Displayed correctly |
| Four tire pressures on Home | Matched the TPMS app |
| Wireless CarPlay with an iPhone (through DiPlay) | Connected, with occasional stutter |
| Switching CarPlay ↔ Android Auto | Passed both ways: one ends, then the other opens |
| Wireless Android Auto with a real phone (through Open Headunit) | Projects |
| Connected phone's name and list of paired Bluetooth devices | Displayed correctly |
| Song title and artist from the phone | Displayed correctly |
| Powering off and on | Boots into ScubyDrive; the tire app opens by itself and returns |
| Playing phone music while Google Maps is open | The unit switches to Bluetooth music mode and Google Maps comes back; pressing Play on the phone also works |
| Call bar inside ScubyDrive | Showed the number and End button during a real call |

Not tested in the car yet:

- Bluetooth-only music. The unit stayed in its Bluetooth music mode and the music was not cut, but the sound came through Android Auto during that test.
- Adding and connecting a new device from the Bluetooth list.
- The call bar over other apps, its Answer and Decline buttons, and the reverse camera and turn signals during a call or projection.
- Use while driving.

The call bar and Bluetooth list worked on a 1024 × 600 emulator with stand-in apps and data.

**If sound or picture stutters with wireless Android Auto:** disconnect the car from other Wi-Fi networks and end any ADB session over Wi-Fi. In the test car, the gaps in sound coincided with ADB traffic over a weak Wi-Fi network.

The APK committed here has the same source as the build tested in the car, only without the CarPlay and Android Auto logos. This exact file was installed and opened on an emulator, not in the car.

### Automated checks

- The 30 December 2026 update raises the baseline to Android 9, addresses clipping on short displays, improves UI lifecycle behavior and follows audio playback state.
- The committed APK's [verification report](launcher-v8/verification/BUILD.md) records 47 passing Python tests, two Node suites and two Java suites, plus Robolectric layout checks run on earlier builds with API 28, 29 and 36, including 800 × 480 and 1024 × 600.
- [GitHub Actions](https://github.com/gopnikak47/scubydrive/actions/runs/52762037728) succeeded for the [real-car version](https://github.com/gopnikak47/scubydrive/pull/2), running tests and building synthetic API 28 and 29 profiles.
- The committed APK's SHA-256 and byte size match the report. Signing and manifest evidence lives in [verification/](launcher-v8/verification/).
- Older software-emulator app-start timings are not vehicle Android boot times.

Next: finish the remaining in-car checks while parked, and test more screen sizes.

## Previous versions

| Version | Contents |
| --- | --- |
| V7 Bench | [APK](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Build report](launcher/verification/v7-bench/BUILD.md). Historical WebView bench app |
| V6 | [Design screens](docs/screens/) · [Glass variants](docs/glass/) · [Sneak peek](docs/sneak-peek/) · [Image notes](docs/IMAGE-NOTES.md). These are design mockups, not V8 APK screenshots |
| Reference profile | [Honda City 2018 / Zestech ZX10+](profiles/honda-city-2018-zx10plus.json). A proposed test target, hardware unverified |

## Source, safety and contributions

| Component | Location |
| --- | --- |
| Skill and instructions | [SKILL.md](SKILL.md), [INSTALLATION.md](INSTALLATION.md), [references/](references/) |
| Scanner, planner and configuration generator | [scripts/](scripts/) |
| V8 Android source, build script and fixtures | [launcher-v8/](launcher-v8/) |
| Tests | [tests/](tests/), [launcher-v8/tests/](launcher-v8/tests/) |
| Design and screenshots | [docs/](docs/) |

ScubyDrive does not access CAN, LIN, MCU, ECU, OBD, firmware, root, OEM cameras or vehicle services. To know which phone is connected and to connect or remove devices in the Bluetooth list, it calls a few hidden Android Bluetooth methods. Location permission is used only to find nearby Bluetooth devices; the car's position is never read. It declares no Internet or overlay permission and no boot components. Its notification and accessibility services stay off until the owner turns them on. It offers a HOME filter so the owner can choose it as the Home app, and never makes itself the default. Do not use the agent to install an APK on a vehicle-connected AHU, change the OEM launcher or camera, or bypass safety restrictions. Android API compatibility is not evidence of safe in-vehicle operation.

Bug reports and contributions are welcome via [GitHub Issues](https://github.com/gopnikak47/scubydrive/issues). Share synthetic or de-identified evidence only; keep serials, app inventories, signing keys, real AHU reports and personal data out of public Git.

## License and acknowledgments

- Product concept and direction: [@gopnikak47](https://github.com/gopnikak47).
- Design, engineering and documentation assistance: Chiikawa, Google Stitch, Antigravity and Claude Code.
- Technical references: [Open Headunit](https://github.com/andreknieriem/open-headunit) (AGPL-3.0) and [DiPlay](https://github.com/shihabal3amri/DiPlay) (GPL-3.0). Neither project's code or binaries are embedded in the current APK.
- Google Sans (SIL OFL 1.1), Material Symbols Rounded (Apache-2.0) and other third-party assets remain subject to their respective licenses.

ScubyDrive's original software is released under the [MIT License](LICENSE). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for full attribution and applicable terms. The project is not affiliated with, certified by or endorsed by the referenced brands.
