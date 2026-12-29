# Install Scooby-Doo (ScubyDrive project)

The skill is portable plain Markdown plus Python scripts/references. Install the repository folder containing SKILL.md in the compatible agent's skill directory with name scooby-doo; retain its relative scripts/ and references/ paths. For Claude Code use the documented project/user skill directory (e.g. ~/.claude/skills/scooby-doo/); for Codex use its documented project/user skill directory (e.g. ~/.agents/skills/scooby-doo/ where supported). Refresh the skill list if necessary. No device setup or authorization changes are performed by installing a skill. Check your agent's current documentation for location variants.

## Prepare

Use a trusted local computer with Python 3.9+, official Android SDK Platform Tools and a new writable PRIVATE output folder outside the public repository. Prepare build tools separately before or after the scan: a compatible Android SDK and JDK/Gradle or documented SDK-only pipeline. Never wait for downloads/builds with the vehicle powered.

Select exactly one already-authorized local ADB target; the user must confirm ownership/authorization and safe stationary conditions. Do not enable remote ADB, bypass authorization, change device settings or start an engine for this task. The skill only uses the existing connection.

## Fast capture

From the skill folder, after the user explicitly confirms:

    python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary --output ahu-scan.json

Replace SERIAL locally; choose a private unused output path. 10 seconds default / 15 seconds maximum configured host ADB budget, no retry. On Windows use a compatible Python launcher. Optional --include-user-apps requires separate consent; --check-diplay only checks an exact known package. No installation, CAN/MCU or OEM service probing.

After complete/partial/stopped output, disconnect immediately and let the user switch off normally when safe. The deadline is host-local, not an absolute real-world timing guarantee or remote task cancellation guarantee.

## Offline continuation

    python3 scripts/plan_launcher.py ahu-scan.json --output launcher-plan.json

Use local paths or run from a private directory with absolute script paths. The plan drives Android API, ABI, responsive layout, RAM tier and source/build requirements. Do not guess unknown SDK/display evidence. Build a standalone app from the user's design through [universal-build.md](references/universal-build.md); verify actual APK if produced. No automatic real-AHU installation. For new Stitch UI implementation see [Antigravity handoff](docs/ANTIGRAVITY-HANDOFF.md).

## Testing

    python3 -m unittest discover -s tests -v

Tests use synthetic responses and require no connected AHU. An actual APK must be tested on an isolated emulator or separately approved bench. Never replace the OEM launcher or modify vehicle-connected Android. Maintain camera priority and do not infer hardware compatibility or functional safety from this skill.
