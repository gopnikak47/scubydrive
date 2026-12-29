# ScubyDrive

[Tiếng Việt](README.md) | [English](README.en.md)

In development · [MIT](LICENSE) · Universal Android AHU workflow

ScubyDrive combines the Scooby-Doo skill for Codex, Claude Code and compatible agents with device-specific launcher generation. No vehicle make, head-unit brand, fixed screen or Android version is assumed.

## Universal workflow

1. Prepare authorized local ADB and the host tools while the vehicle is off.
2. Quick read-only scan: 10-second default host ADB budget, maximum 15 seconds, one local device list and one batched shell session. No polling or retries; preserve completed parsed data on timeout.
3. Save the private report, disconnect ADB, and allow normal power-off when safe. No need to keep the vehicle powered for subsequent work.
4. Analyze and optimize offline: Android API, ABI, display, density, RAM tier, app startup and resource choices.
5. Code an original responsive launcher from the supplied Stitch design and device plan. Build a standalone APK; verify signature, SDK, permissions, ABI and SHA-256; test a matching emulator when available.

## Install and use

Clone the project and install the folder containing [SKILL.md](SKILL.md) as scooby-doo according to [INSTALLATION.md](INSTALLATION.md). Skill setup does not connect to ADB, authorize a device, install an APK or change the default home.

Prepare Python 3.9+, official Android Platform Tools and a private writable local output folder. Only run with actual owner authorization, safe stationary conditions, and a previously authorized local ADB target.

```bash
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary --output ahu-scan.json
```

Disconnect ADB immediately after the scan ends. All subsequent work is offline:

```bash
python3 scripts/plan_launcher.py ahu-scan.json --output launcher-plan.json
python3 -m unittest discover -s tests -v
```

The plan selects API/SDK, responsive layout and resource tier from completed fields. Missing or inconsistent critical evidence blocks a device-specific build. The host budget does not include boot/authorization/setup, is not a measured real-world AHU scan time, and does not guarantee remote firmware cancellation. Never automatically rescan.

[Scanner](SCANNER.md) · [Universal build contract](references/universal-build.md) · [Google Antigravity handoff](docs/ANTIGRAVITY-HANDOFF.md)

## Current status

| Component | Status |
| --- | --- |
| Quick Scan | Implemented; synthetic offline tests; no real AHU speed measurements |
| Offline optimizer | Evidence-driven SDK/display/RAM/ABI plan, no ADB |
| New launcher UI | Antigravity/Stitch handoff, new APK not yet built |
| Historical V7 Bench | Built, demo signed, tested on an Android 10 emulator |
| Real camera/TPMS/OEM hands-free/projection/PiP | Unverified on actual AHU |

## Historical V7 Bench

[Download ScubyDrive-v0.7.0-bench.apk](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Build verification](launcher/verification/v7-bench/BUILD.md) · [API 29 emulator run](https://github.com/gopnikak47/scubydrive/actions/runs/52516370225)

Standalone com.scubydrive.bench (target API 29); not a replacement default home. Honda City 2018/Zestech ZX10+ is a historical example only, not an authenticated hardware profile. [Boot Diagnostics](references/boot-performance.md) separates OS boot/resume and app startup and restricts benchmarks to isolated bench devices. [Example profile](profiles/honda-city-2018-zx10plus.json).

## Historical V6 design mockups

![ScubyDrive V6 concept](docs/sneak-peek/01-app-intro.jpg)

[Stitch screens](docs/screens/) · [Glass variants](docs/glass/) · [Image notes](docs/IMAGE-NOTES.md). These are design mockups, not screenshots of a new APK. Rebuild the next UI separately and capture actual emulator screenshots.

## Repository

- SKILL.md — universal workflow and safety boundaries.
- scripts/quick_scan.py — bounded read-only capture.
- scripts/plan_launcher.py — offline build/optimization plan.
- tests/ — synthetic tests without real ADB.
- references/ — build guidance and optional capability assessment.
- launcher/ — historical standalone V6/V7 source and APK.
- docs/ANTIGRAVITY-HANDOFF.md — next UI implementation, build, test, README update.
- docs/ — historical design assets.

## Safety and license

No CAN/CAN FD, LIN, ECU, MCU, OBD, firmware, root, private APIs, vehicle services, camera manipulation, overlays, persistent daemon, boot receivers or default-home replacement. Never install on a vehicle-connected AHU using the agent. API compatibility is not proof of camera, TPMS, audio, projection or hardware support. No driver-visible video or bypass of native restrictions. A real vehicle evaluation requires appropriate manufacturer/installer supervision.

Original software: [MIT](LICENSE). Product vision: [@gopnikak47](https://github.com/gopnikak47); design/documentation assistance: Chiikawa and Google Stitch. [Open Headunit](https://github.com/andreknieriem/open-headunit) and [DiPlay](https://github.com/shihabal3amri/DiPlay) are references (AGPL-3.0/GPL-3.0), not embedded code. Respect third-party licenses, artwork and trademarks; see [Third-party notices](THIRD_PARTY_NOTICES.md).

Keep real AHU reports, serials, app inventory, signing keys and personal data out of Git. Contributions welcome via [Issues](https://github.com/gopnikak47/scubydrive/issues).
