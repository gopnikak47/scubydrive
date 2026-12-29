# ScubyDrive

A portable skill for authorized, strictly read-only Android automotive head-unit (AHU) evidence collection, offline launcher design, and safe preparation of an optional standalone demonstration app.

> The skill is not a vehicle diagnostic tool and the launcher is not a certified automotive application. No compatibility with a specific vehicle, firmware, Bluetooth implementation, CarPlay provider, camera, or OEM system is assumed.

## What's inside

- `SKILL.md` — installable agent instructions, including hard safety boundaries.
- `references/` — device comparison profile, observable camera-latency protocol, launcher/media design, and projection compatibility gate.
- `scripts/ahu_scan.py` — a fixed-allowlist Android-layer evidence collector. See [scanner provenance and boundaries](SCANNER.md).
- `tests/` — offline fake-ADB tests, no connected hardware required.
- `launcher/` — standalone demo app distribution and build instructions. The skill exposes this component; skill installation does not automatically install an APK or alter the head unit.

## Use the skill

1. Extract or clone this project. Follow the skill-loading instructions for your supported agent environment, naming the installed skill directory `scubydrive/` and retaining `SKILL.md` at its root.
2. Ask the agent to plan an offline launcher prototype, review possible Android compatibility, or compare a confirmed AHU's manufacturer specifications with its actual Android-layer evidence.
3. For a read-only scan, use only a trusted local computer with official Android SDK Platform Tools and Python 3.10+. A connected AHU needs explicit owner authorization, safe stationary conditions, and an already-authorized local ADB connection. Prefer a physically disconnected bench unit; do not enable debugging, change settings, connect over the network, change vehicle state, or install an APK for the scan.
4. For offline tests, no device or SDK is needed:

   ```bash
   python3 -m unittest discover -s tests -v
   ```

Do not run the live scanner merely to see whether it works. Only after explicit authorization and target validation under the documented safety gate may the agent invoke:

```bash
python3 scripts/ahu_scan.py --serial SERIAL --confirmed-authorized-stationary --output report.json
```

Replace `SERIAL` locally with the exact already-authorized selected device. It is deliberately excluded from the report. The scanner requires exactly one authorized online device and produces a new local output file without overwriting one. If a query is unavailable, errors, times out, or yields unexpected output, stop; do not substitute arbitrary commands. The collector does not measure camera safety or establish hardware compatibility. `--include-user-apps` requires separate explicit consent because package names may be private. The default excludes app names.

## Boot diagnostics (optional)

The [V7 boot guide](references/boot-performance.md) describes the Honda City 2018 / ZX10+ target, the optional isolated-bench-only boot snapshot, and the local manual timing analyzer. No extra ADB commands are permitted. Retain the default scanner on a vehicle-connected unit and do not benchmark it. Neither skill nor launcher changes OEM power/boot/camera behavior.

## Use the launcher demo

The launcher is an ordinary standalone visual prototype targeting Android 10 (API 29), with no default-home registration, vehicle interfaces or access to live OEM data. A skill-aware agent can find the bundled demo source and APK in `launcher/` and explain its offline use. The APK may be used for an emulator or, after a separately documented safety gate and approval, an isolated bench unit. Do not install it on a vehicle-connected AHU using the skill.

The agent must **never** auto-install, change the home app, modify system settings or OEM components, bypass permissions, force a camera transition, or claim verified projection/camera/phone/audio support. Embedded screens and simulated examples are design only; they must not resemble confirmed live sensor readings or pairing status. See [launcher reference](references/launcher.md).

## Scope and responsibility

ScubyDrive is independently developed. Android, Apple CarPlay, Google Maps, YouTube, Beach Bunny and vehicle/product names are references to their respective owners, not evidence of endorsement or compatibility. The repository should contain only user-approved, public-safe materials. Keep locally collected reports and device identifiers out of Git. Do not publish real device screenshots or map imagery containing personal data.

A package does not convey permission to access or change a real device. Stop when authorization, isolation, documented supported behavior, or safety is uncertain.

