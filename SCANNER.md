# Scanner provenance and boundaries

The original user skill's SKILL.md and four linked reference pages were recovered from the registered cloud skill. The original Python scanner was not accessible in the cloud skill resource or prior exported archive (access unavailable). This package therefore includes a **new, separately implemented conservative replacement** at `scripts/ahu_scan.py`, not a verified byte-for-byte reproduction. The references were retained except for removal of project-specific user observations and adjustment to the unified offline launcher package.

## Command scope

The replacement limits itself to one explicitly selected, already authorized local device, exactly one target online, normal ADB shell UID 2000, and a fixed allowlist of generic Android-layer metadata/snapshot read queries. It runs commands without a host shell, with a ten-second timeout and bounded accepted output. No arbitrary shell arguments, vehicle interface access, device-setting writes, installation, or retry after failure is supplied. No root or privilege elevation is attempted.

Queries read:
- Non-unique Android build properties: product manufacturer/model/board, platform, SoC model claim, CPU ABI and Android release/API.
- Logical online processor count.
- Total/available visible memory and one-shot load average (process identifiers are discarded).
- Linux-reported `/data` capacity (underlying device path is discarded) and display size/density.
- **Only with separate explicit consent**, package names for third-party apps; or exact known DiPlay package identity presence.

The scanner does not inspect app content, logs, screenshots, contacts, VIN, GPS, network configuration, Bluetooth identifiers, camera interfaces, vehicle services, hidden APIs or low-level hardware. Reported strings are evidence, not proof of specific SoC, panel configuration, total flash storage, camera timing, or safe actual driving operation.

- With explicit isolated-bench confirmation and the separate `--boot-snapshot` flag only: generic `sys.boot_completed` and `/proc/uptime`, once each, after validated target/UID. Stops without polling if boot completion is not exactly 1. Default scan unchanged. Uptime is not elapsed boot duration. See [boot performance](references/boot-performance.md).

The companion `scripts/boot_report.py` analyzes comparable manually recorded isolated-bench timings entirely offline. It does not invoke ADB, infer a cause, or certify vehicle/camera compatibility.

## Verification

Offline tests use hard-coded fictitious ADB responses only. They cover explicit authorization, selected target, rejected multiple/offline/unauthorized device, normal shell privileges, unexpected output, fixed allowlist, exact optional package check, default minimized data, and absence of device serial in output.

No real ADB device was contacted; runtime compatibility with specific Android builds is unverified. Some versions may return unfamiliar formats or lack a command. Stop and report the limitation rather than attempting extra commands or escalating privilege.

