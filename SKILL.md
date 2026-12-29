---
name: scubydrive
description: Audit an owned, authorized Android automotive head unit (AHU) through a strict read-only ADB workflow, compare reported hardware and firmware with published specifications, diagnose Android performance and cold-boot/resume/launcher readiness, evaluate camera-360 foreground/display latency without touching vehicle systems, assess basic DiPlay CarPlay compatibility, and design an uncluttered automotive launcher with safe Bluetooth hands-free, audio-first YouTube-family media and configurable app shortcuts. Use for Zestech ZX10+ or other AHUs, configuration verification, performance baselines, parked-camera observations, planning controlled app-compatibility tests, and offline launcher prototyping. Works with Codex and Claude Code on a trusted local computer.
---

# ScubyDrive — AHU Detective

## Objective

Collect reproducible evidence about the Android layer of an aftermarket head unit, distinguish reported values from verified facts, and propose risk-aware Android-only improvements. Treat the vehicle and its safety-relevant functions as outside the agent's control. Preserve camera 360/rear camera priority and all existing vehicle functions. Never claim that absence of a CAN command guarantees camera safety.

## Hard safety boundaries

- Run only on a user-owned or explicitly authorized device. Require the user to confirm the device is a known target, stationary in a safe setting, and not being used for driving. Prefer an isolated bench AHU where practicable. Never operate or ask the user to operate a vehicle in motion for a test.
- Do not discover networks, scan ports, enable wireless ADB, pair unknown hosts, bypass debugging authorization, unlock the device, elevate privileges, or change ADB/device settings. Use only an already user-authorized local USB or already configured local ADB connection. Do not broadcast device identifiers.
- Never touch CAN/CAN FD, LIN, ECU, OBD, MCU, vehicle HAL, vendor automotive services, vehicle data streams, hardware interfaces, serial buses, or vendor device nodes. Do not query, send, replay, simulate, reverse engineer, or decode signals to or from vehicle systems. Avoid vendor-specific endpoints, private APIs, system service dumps, GPIO, UART, /dev, /sys, and unknown files.
- Never alter, stop, disable, clear data for, re-sign, replace, force-launch, over-prioritize, relaunch on boot, grant extra privileges to, or patch OEM camera/360/parking/ADAS/vehicle integration apps. Do not change launcher, overlay policy, activity launch behavior, process priorities, background limits, power management, wiring, calibration, CAN box settings, floating windows, system partitions, or firmware. No root, bootloader, remount, OTA, flashing, hidden engineering menus, password bypasses, or broad permission grants.
- Treat all device write operations as prohibited in the default workflow. No arbitrary ADB shell; invoke the bundled allowlisted scanner only. Do not substitute new shell commands if a query fails. Stop on unexpected output, non-shell privileges, connection instability or a timeout. Never benchmark/stress-test a connected in-vehicle AHU.
- A pre-existing user authorization permits inspection only, not installation. No live AHU installation, uninstall, update, or setting change without separate explicit approval and a documented safety gate. For a vehicle-connected AHU, use only a manufacturer/installer-confirmed supported procedure handled under their supervision; do not execute device writes yourself. A disconnected, isolated test unit is necessary for agent-assisted app-install experiments. See the DiPlay reference.
- Minimize data. Do not read logs, screenshots, files, contacts, location, networks, Bluetooth identifiers, VINs, authentication material, or app data. Ask separately before listing third-party package names. Redact identifiers in any shared report. Keep outputs local unless user explicitly authorizes sharing.

## V7 Bench Android application
- [Bench guide](launcher/BENCH-V7.md): independent app package com.scubydrive.bench (API 29 target), test artifact built via CI, if successful. It runs only on an emulator/isolated test device; an on-screen acknowledgment is not physical-isolation proof. No installation or system modification follows from skill loading.
- Explicit test consent allows app-local checking of the fixed ordinary app entry points for Google Maps, Spotify and YouTube Music and exact DiPlay presence, without package enumeration. The normal user click opens the installed ordinary app, dialer or Bluetooth settings; no actual call, pairing or settings operation is performed by ScubyDrive. No OEM hands-free, video-driving integration, TPMS, DiPlay launch, system PiP, camera or projection capability is claimed. App appearance settings use private preferences.
- Respect all authorization/installer and isolation requirements in hard boundaries. Never use this on the vehicle-connected AHU, and never instruct bypassing installation/signature restrictions.

## Unified skill and launcher package

- Loading the skill makes the bundled offline launcher component discoverable in [launcher/](launcher/README.md). Skill installation alone never writes to an Android device, changes a home app, starts a vehicle service, or installs an APK.
- The launcher is designed as a normal standalone Activity for an Android 10 (API 29) emulator or an explicitly authorized isolated bench unit. The APK and source must actually exist, and any limitations must be disclosed. Offline artifact construction and device installation are separate activities. If hardware requirements are uncertain, retain the mockup/preview and the OEM launcher.
- Use the locally packaged replacement scanner solely under the existing hard safety boundaries. See [SCANNER.md](SCANNER.md) for provenance, tests, and exclusions. Do not transfer local reports or device identifiers to a repository.

## Boot Diagnostics (V7 development)

- Follow [boot performance](references/boot-performance.md) and the [Honda City 2018 / ZX10+ target profile](profiles/honda-city-2018-zx10plus.json). Confirm all hardware/firmware properties separately; the profile is not live evidence.
- Distinguish OS cold boot, standby/resume, and app startup. On an authorized **isolated bench** only, the scanner's explicit boot-snapshot option adds one boot-complete property and generic kernel uptime query. It will not poll or read logs. Do not use the flag on a vehicle-connected AHU. Readiness is not boot duration or camera availability.
- Analyze user-recorded comparable bench observations offline using `scripts/boot_report.py`. Do not benchmark a connected vehicle, change power or OEM boot behavior, or automate startup. Preserve the existing manufacturer/installer gate. Any abnormal behavior stops the evaluation.
- V7 launcher source defers decoration and idle demo work and reports app readiness; no daemon, boot receiver, HOME category or device privileges. The old V6 APK is retained as an explicitly labeled artifact. No V7 APK is claimed until built and verified.

## Workflow

1. Establish target and scope. Ask for exact AHU model, whether it is vehicle-connected or isolated, owner authorization, an already-authorized local ADB connection, and what the user wants to verify. Explain scan is read-only and may still impose small load. Do not run if user has not confirmed safe stationary conditions.
2. Get the manufacturer reference from the user or current authoritative documentation. For the ZX10+ Cao cấp 360, read [reference profile](references/zestech-zx10-plus.md). Treat advertised specs as hypotheses, not device facts.
3. Identify the exact already-authorized local ADB serial without exposing it in reports. The scanner requires exactly one authorized online target, performs its own limited local device listing, and aborts on any mismatch. Use only the supplied scanner from the skill directory:
   ```bash
   python3 scripts/ahu_scan.py --serial SERIAL --confirmed-authorized-stationary
   ```
   On Windows, use the installed Python launcher if needed. Use `--output PATH` to save JSON locally; use `--include-user-apps` only after separate consent. Use `--check-diplay` only to check its exact known package. Never use the acknowledgement flag until the user has actually confirmed authority and safe conditions. Do not run against a device if no local ADB is available; request the user run the scanner on their connected trusted computer. Never fabricate output.
4. Produce a hardware evidence table: advertised value, observed raw evidence, interpretation, confidence, discrepancy, limits. Distinguish build property claims, kernel-reported values, and inferences. Android total visible RAM can be smaller than marketed RAM due to reservations; /data capacity is not total flash capacity. ABI, core count and platform strings alone do not prove the exact silicon. Display overrides may not equal native panel resolution. Unsupported/empty properties are unknown, not false.
5. For Android performance, inspect only the small one-shot snapshot (memory, storage, load, non-sensitive build/property data). Do not infer a single cause of delay from one snapshot. Suggest conservative user-level mitigations that do not modify OEM services, camera, platform settings, or vehicle integrations. Examples: avoid unnecessary nonessential user apps during evaluation, avoid heavy simultaneous navigation/media in a controlled test, and compare an unchanged baseline. No automatic modifications. Require manufacturer/installer review for any setting potentially affecting camera behavior.
6. For camera-360 foreground latency, follow [camera latency reference](references/camera-latency.md). Use external observation in stationary, controlled, manufacturer-approved test conditions; do not inject events or manipulate the camera app. Distinguish visible signal onset, first visible camera UI, and first usable image. Make no finding about CAN latency or component-level cause from external footage alone.
7. For launcher design or hands-free requests, follow [launcher and Bluetooth reference](references/launcher.md). Design and prototype offline first. Keep camera display/vehicle integration under OEM control. Treat a replacement home app and any live installation as separate high-risk changes requiring manufacturer confirmation, isolation, approval and rollback; never replace the OEM default launcher or configure background privileges on a vehicle-connected AHU. Do not claim hands-free can persist until supported Bluetooth behavior has been verified. Keep the YouTube-family tile prominent and ordinary supported audio unlocked; preserve native video safety restrictions and do not expose a driver-visible video launch path unless the manufacturer-supported restriction is verified.
8. For DiPlay, follow [compatibility and installation gate](references/diplay.md). Read current official release docs, ascertain package identity and Android/ABI compatibility, review APK provenance/signature/permissions and relevant interaction risks. Default outcome is compatibility assessment, not install. Never enable vehicle-linked options, overlays, optional ADB integrations, HUD, wheel speed, battery or parked-video features. Basic CarPlay only, if the safety gate is met.
9. Report findings and before/after comparisons, documentation sources, exact scope, unavailable data, risk classifications, and next safe actions. Separate recommendations from actions performed. If any camera delay, missed activation, frozen/black image, abnormal display, reboot, heat or instability is observed, stop tests immediately and recommend restoring the supported configuration via the authorized installer; do not attempt emergency ADB remediation.
10. Do not share user device data with third-party projects unless explicitly requested and redacted.

## Output format

- Target and execution environment (local Codex or Claude Code; ADB transport status but never the serial).
- Authorization/safety scope and evidence date.
- Findings table: item | expected | observed evidence | interpretation | confidence (high/medium/low/unknown).
- Discrepancy list, including plausible non-fraud explanations.
- Performance observations, no unsupported causal conclusions.
- Boot diagnostics: scenario, timing origin, observed boot-completion metadata if explicitly collected on an isolated bench, comparable trial counts and uncertainty, median/p95/worst where supported, and unknown resume support. Never equate app readiness with AHU or camera readiness.
- Camera latency: external observations, trial counts, timing uncertainty, worst observed, compare baseline only where equivalent; state if not measured.
- Launcher assessment: target resolution, basic app shortcuts, hands-free supported integration/fallback, YouTube/audio integration and preserved native video safety restrictions, camera non-interference constraints, mockup/test status.
- DiPlay assessment: version/source, requirements, support status, APK inspection outcome, camera/overlay risk, compatibility gate, installation status (not tested unless actually tested).
- Risk-ordered recommendations: safe observation; user-level change requiring confirmation; vendor/installer-only; forbidden.
- Stop conditions and residual uncertainties. Do not claim a safety certification, zero interference, or compatibility without evidence.

