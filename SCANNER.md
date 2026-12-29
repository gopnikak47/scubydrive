# Quick Scan: scope and limits

The universal default is scripts/quick_scan.py. The historical scripts/ahu_scan.py and boot_report.py are retained with their original synthetic tests; do not invoke the per-query legacy scanner for the universal live workflow. Boot observations are separate, isolated-bench-only.

- Read-only local ADB, exactly one explicitly selected previously authorized online target, shell UID 2000.
- Fixed queries: reported API/release, effective display and overrides, RAM, board/platform/SoC properties, ABI and security patch, /data capacity, online CPU count if supported. No full getprop, logs, vendor services or device identifiers. Packages only with separate consent.
- One device list plus one shell batch. Default 10s shared local subprocess budget, range 1–15s with no automatic retry. No timing guarantee for firmware, boot, setup or host scheduling.
- Completed records are persisted even after a recognized timeout or transport loss. Field format failure stops parsing. Unknowns remain unknown. On completion/partial/stop, disconnect and allow normal power-off when safe. Continue from the local JSON only.
- No vehicle networks, MCU, CAN, ECU, private APIs, root, camera, ADB writes, settings or installation.

The scanner collects reported Android-layer facts, not tamper-proof physical hardware. Memory reservations and filesystem capacity may differ from advertised RAM/flash. Model and ABI do not prove a physical chipset. Do not infer OEM integration or safety from package presence. No real-vehicle timing measurements yet.

See [SKILL.md](SKILL.md), [universal build](references/universal-build.md) and [installation](INSTALLATION.md).

Offline verification: python3 -m unittest discover -s tests -v. Synthetic fixtures only; no hardware required. Do not publish actual reports or app inventory.
