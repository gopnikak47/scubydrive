# ScubyDrive

[Tiếng Việt](README.md) | [English](README.en.md)

**Currently in development** · [MIT](LICENSE) · Android 10 (API 29)

*Your car. Your dashboard. Your way.*

ScubyDrive is an open-source project for Android automotive head units. It combines a strictly read-only device-audit skill with a Vietnamese-first launcher designed for quick recognition, clear controls and easy personalization.

Rather than assuming every head unit offers the same capabilities, ScubyDrive aims to understand what a device actually supports before recommending integration or interface customization.

> **V6 – development preview.** The first design target is the Zestech ZX10+, Android 10, and a 2000 × 1200 landscape display (5:3). The following images are design mockups, not screenshots verified on a real vehicle.

## V7 Bench – Android integration preview

[Download ScubyDrive-v0.7.0-bench.apk](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [V7 build verification](launcher/verification/v7-bench/BUILD.md). Build and demo signing passed; Android runtime remains untested.

Current Android source uses separate package `com.scubydrive.bench` (0.7.0-bench, API 29). [Bench guide](launcher/BENCH-V7.md) · [GitHub Actions build](https://github.com/gopnikak47/scubydrive/actions/workflows/build-v7-bench.yml). Isolated emulator/device use only: open installed Google Maps, Spotify and YouTube Music and existing dialer/Bluetooth UI through direct user actions; persist app appearance settings. DiPlay presence only with explicit consent; actual OEM hands-free, TPMS, PiP, projection and camera integration remain unverified and unimplemented. Not for a vehicle-connected head unit.

## V7 – Boot Diagnostics and launcher (development)

- [Proposed target profile](profiles/honda-city-2018-zx10plus.json): Honda City 2018, Zestech ZX10+ camera 360, Android 10; full restart on ignition is owner-reported, not measured.
- [Boot Diagnostics](references/boot-performance.md) distinguishes cold boot, resume and app startup. Optional snapshots are isolated-bench-only; the offline timing analyzer does not change Android, firmware, CAN/MCU, power or OEM camera behavior.
- V7 builds on the existing V6 interactive layout with six dock destinations, simulated YouTube Music/Spotify sources, a Boot Diagnostics settings screen, deferred decorative wallpaper, and playback tick suspension while idle.
- The downloadable APK below is still V6. V7 has not been built, rendered on Android, or tested in a vehicle. Owner-designed app logo/startup artwork is planned separately (no firmware logo changes).

## Sneak peek

![ScubyDrive V6 — currently in development](docs/sneak-peek/01-app-intro.jpg)

| Navigation | Now playing |
| --- | --- |
| ![Navigation](docs/sneak-peek/02-app-intro.jpg) | ![Music](docs/sneak-peek/03-app-intro.jpg) |
| Phone and connectivity | Personalization |
| ![Connectivity](docs/sneak-peek/04-app-intro.jpg) | ![Personalization](docs/sneak-peek/05-app-intro.jpg) |
| Apps | Vehicle information |
| ![Apps](docs/sneak-peek/06-app-intro.jpg) | ![Information](docs/sneak-peek/07-app-intro.jpg) |

[All 16 screens](docs/screens/) · [Two Glass variants](docs/glass/) · [Image notes](docs/IMAGE-NOTES.md)

The collection contains seven introduction cards, 16 UI screens and two Glass variants. Images were captured from Stitch's 2000 × 1200 renders, cropped slightly to 1980 × 1188 to exclude the capture cursor, without upscaling. The APK and mockup are separate parts of the project; the demo is not a pixel-identical implementation of the design.

## What ScubyDrive is designed to offer

- Three home layouts: navigation-first, music-first and minimal.
- An audio player with Spotify, YouTube Music, Bluetooth and USB/local sources, with official app integration subject to capability verification.
- Hands-free calling, phone connection, Android Auto and Apple CarPlay according to verified device support.
- App drawer, widget customization, wallpaper and text-size controls.
- Driving and parked modes. Pairing, widget editing and detailed settings are parked-only interactions in the demo.
- Static Glass styling with restrained reflections and high-contrast tonal surfaces, avoiding real-time blur on Android 10.
- Tire-pressure information only when a supported data source is available; otherwise an empty data state.

## One project, two connected components

```mermaid
flowchart LR
    A["Install ScubyDrive skill"] --> B["Read-only Android audit"]
    B --> C["Review device capabilities"]
    A --> D["Bundled launcher demo"]
    D --> E["Offline UI evaluation"]
    C --> F["Future integration after verification"]
    E --> F
```

| Component | Current status |
| --- | --- |
| Android audit skill | Source and mock-ADB tests included; does not modify the device |
| Offline launcher | V7 source in development; retained V6 demo APK built and signed |
| V6 design | 16 screens, two Glass variants, seven introduction cards |
| Connectivity, playback and driving/parked state | Simulated demo interactions and data |
| Actual music-app launching and media-session control | Planned, not implemented |
| Real-world 360 camera, TPMS, Android Auto and CarPlay compatibility | Unverified; not tested in a vehicle |

## Download and try

### 1. Install the skill with the bundled launcher

Download the repository or clone it:

```bash
git clone https://github.com/gopnikak47/scubydrive.git
```

Install the complete `scubydrive/` directory following the skill-loading instructions for a compatible agent environment, such as Codex or Claude Code. [SKILL.md](SKILL.md) is the entry point; the audit code, references and launcher are part of the same directory.

No second skill is required to find the launcher. Installing the skill does **not** automatically install an APK or change a head unit.

Read the [installation and audit guide](INSTALLATION.md) before using the skill with a device.

### 2. Try the launcher without a vehicle

- **Development APK:** [ScubyDrive-v0.6.0-demo.apk](launcher/apk/ScubyDrive-v0.6.0-demo.apk)
- **Launcher source:** [launcher/src](launcher/src/)
- **Build instructions:** [launcher/README.md](launcher/README.md)
- **Offline desktop preview:** open `launcher/src/main/assets/index.html` in a browser.

The APK is a standalone demonstration application. It is not registered as a replacement default home launcher.

| Specification | Value |
| --- | --- |
| Package ID | `com.scubydrive.demo` |
| Version | `0.6.0-demo` |
| Target Android | Android 10 / API 29 |
| Minimum Android | API 23 |
| Declared Android permissions | None |
| Signature | Demo certificate, v1/v2/v3 verified |

Test only in an emulator or on an Android bench device isolated from any vehicle. Android WebView, a real head unit and the OEM camera system have not yet been runtime-tested.

### 3. Test the source code

The scanner tests run offline in Python without a connected device:

```bash
python3 -m unittest discover -s tests -v
```

All 25 V7 offline Python scanner and timing-analysis tests passed; the Node VM launcher-state regression also passed. Synthetic DOM and APK verification artifacts are historical V6 checks. See the [APK and UI verification artifacts](launcher/verification/). These are not vehicle-safety or performance tests.

Perform a live read-only audit only on an explicitly authorized stationary target with a previously authorized ADB connection, following [the scanner workflow](SCANNER.md). Do not test while driving.

## Repository layout

```text
scubydrive/
├── SKILL.md              # Agent skill entry point
├── scripts/              # Read-only Android scanner
├── references/           # Evidence references and safety boundaries
├── tests/                # Mock-ADB regression tests
├── launcher/
│   ├── src/              # Offline demo source
│   ├── apk/              # Built demonstration APK
│   └── verification/     # Tests, manifest, signatures, checksum
├── docs/                 # Full-HD-plus design showcase
└── LICENSE               # MIT License
```

## Safety and roadmap

ScubyDrive does not modify CAN, ECU, MCU, firmware, the original camera application, vehicle-linked systems or driver-distraction protections. The skill never automatically grants permissions, installs an APK or changes the default launcher on a vehicle.

Next steps include emulator and isolated bench validation, verifying each supported app and connection method, and checking OEM camera precedence. Future Spotify/YouTube Music integration will use installed official apps and documented media-session controls where supported, without embedding or downloading music or bypassing video restrictions. The demo distinguishes simulated data from verified live state.

## Credits and references

- **Product concept, direction and feedback:** [@gopnikak47](https://github.com/gopnikak47).
- **Design, source and documentation assistance:** Chiikawa (AI assistant). V6 design concepts were created using Google Stitch.
- **Tooling and platforms:** Android SDK, Android Build Tools and Eclipse Compiler for Java; thanks to the open-source Android and media ecosystem.
- **[Open Headunit](https://github.com/andreknieriem/open-headunit)** — Andre Knieriem and contributors. Technical reference for planned Android Auto/Apple CarPlay connectivity (AGPL-3.0).
- **[DiPlay](https://github.com/shihabal3amri/DiPlay)** — Shihab Al Amri and contributors. Technical reference for CarPlay receiver support on compatible Android head units (GPL-3.0).
- Both projects are references for future integration, not source code or libraries embedded in the current ScubyDrive APK. Future integrations must respect their respective licenses and be verified separately.
- **Map:** a Google Maps reference provided by the project owner, used in mockups only; not live map integration.
- **Music example:** [Entropy – Beach Bunny](https://beachbunny.bandcamp.com/track/entropy), from [Emotional Creature (2022)](https://beachbunny.bandcamp.com/album/emotional-creature). Album artwork is shown as a player-interface reference only. The APK does not distribute standalone album art, recordings or lyrics.
- Third-party app icons, names and marks identify proposed features only; no affiliation, endorsement, certification or verified compatibility is implied. See [Third-party notices](THIRD_PARTY_NOTICES.md).

## Contributing and license

Original ScubyDrive software is released under the [MIT License](LICENSE). The license does not grant rights to reuse third-party copyrighted images, music, trademarks or materials.

Interface suggestions, demo bug reports and improvements are welcome through [Issues](https://github.com/gopnikak47/scubydrive/issues) and pull requests. Contributions should preserve the read-only audit scope, OEM camera priority and the distinction between mock states and verified capabilities.

**ScubyDrive is currently in development. It is not ready for use in a moving vehicle.**

