#!/usr/bin/env python3
"""ScubyDrive allowlisted Android-layer evidence collector.

Replacement implementation, not a recovered copy of the original scanner.
Never run on a vehicle in motion. No device writes or vehicle-level access.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Callable

MAX_OUTPUT = 16384
TIMEOUT_SECONDS = 10
SERIAL_PATTERN = r"[A-Za-z0-9][A-Za-z0-9_.:\-]{0,127}"

# Harmless notices printed by "adb devices" when it has to start its local server.
DAEMON_NOTICE = re.compile(r"\* daemon (?:not running[;.] starting (?:it )?now\b.*|started successfully.*)")


def _drop_daemon_notices(text: str) -> str:
    return "\n".join(s for s in text.splitlines() if not DAEMON_NOTICE.fullmatch(s.strip()))


class ScanError(RuntimeError):
    """Generic, identifier-free failure; do not repeat an unexpected query."""

# Each query is a fixed tuple: it has no user-controlled shell arguments.
PROPERTY_QUERIES = {
    "manufacturer": ("shell", "getprop", "ro.product.manufacturer"),
    "model": ("shell", "getprop", "ro.product.model"),
    "board": ("shell", "getprop", "ro.product.board"),
    "platform": ("shell", "getprop", "ro.board.platform"),
    "soc_model": ("shell", "getprop", "ro.soc.model"),
    "cpu_abi": ("shell", "getprop", "ro.product.cpu.abi"),
    "cpu_abi_list": ("shell", "getprop", "ro.product.cpu.abilist"),
    "android_release": ("shell", "getprop", "ro.build.version.release"),
    "android_api": ("shell", "getprop", "ro.build.version.sdk"),
}
IDENTITY_QUERY = ("shell", "id", "-u")
CORE_QUERY = ("shell", "getconf", "_NPROCESSORS_ONLN")
MEMORY_QUERY = ("shell", "cat", "/proc/meminfo")
LOAD_QUERY = ("shell", "cat", "/proc/loadavg")
STORAGE_QUERY = ("shell", "df", "-k", "/data")
DISPLAY_QUERY = ("shell", "wm", "size")
DENSITY_QUERY = ("shell", "wm", "density")
USER_APPS_QUERY = ("shell", "pm", "list", "packages", "-3")
DIPLAY_QUERY = ("shell", "pm", "list", "packages", "com.shihab.diplay")
BOOT_COMPLETE_QUERY = ("shell", "getprop", "sys.boot_completed")
UPTIME_QUERY = ("shell", "cat", "/proc/uptime")

ALLOWED_QUERIES = frozenset(PROPERTY_QUERIES.values()) | {
    IDENTITY_QUERY, CORE_QUERY, MEMORY_QUERY, LOAD_QUERY,
    STORAGE_QUERY, DISPLAY_QUERY, DENSITY_QUERY,
    USER_APPS_QUERY, DIPLAY_QUERY, BOOT_COMPLETE_QUERY, UPTIME_QUERY,
}

# The CLI uses the OS-provided subprocess runner. Tests inject only a fake runner.
Runner = Callable[[tuple[str, ...]], str]


def run_adb(argv: tuple[str, ...]) -> str:
    # Enforce the fixed allowlist again at the process boundary, so even an
    # accidental call from another module cannot spawn an extra ADB command.
    if argv != ("devices",):
        if len(argv) < 3 or argv[0] != "-s" or argv[2:] not in ALLOWED_QUERIES:
            raise ScanError("Query rejected at subprocess boundary.")
        _validate_serial(argv[1])
    adb = shutil.which("adb")
    if not adb:
        raise ScanError("ADB is not available on this trusted local computer.")
    try:
        result = subprocess.run(
            [adb, *argv],
            shell=False, check=False, capture_output=True,
            timeout=TIMEOUT_SECONDS, text=True, encoding="utf-8", errors="strict",
        )
    except subprocess.TimeoutExpired:
        raise ScanError("ADB query timed out; stop without retrying.") from None
    except (OSError, UnicodeError):
        raise ScanError("ADB query could not be completed; stop.") from None
    stdout, stderr = result.stdout, result.stderr
    if argv == ("devices",):
        stdout, stderr = _drop_daemon_notices(stdout), _drop_daemon_notices(stderr)
    if result.returncode != 0 or stderr.strip():
        raise ScanError("ADB returned an error or unexpected diagnostic; stop.") from None
    if len(stdout.encode("utf-8")) > MAX_OUTPUT or "\x00" in stdout:
        raise ScanError("Unexpected ADB output size/format; stop.") from None
    return stdout


def _validate_serial(serial: str) -> None:
    if not re.fullmatch(SERIAL_PATTERN, serial):
        raise ScanError("Select an exact, previously authorized local ADB serial.")


def _check_response(value: str) -> str:
    # Protect the parser with the same boundary when an offline fake is injected.
    if not isinstance(value, str) or len(value.encode("utf-8")) > MAX_OUTPUT:
        raise ScanError("Unexpected query output; stop.")
    if any(ord(c) < 32 and c not in "\n\r\t" for c in value):
        raise ScanError("Unexpected control character in output; stop.")
    return value


def _validate_target(serial: str, runner: Runner) -> None:
    _validate_serial(serial)
    entries = [line.strip() for line in _check_response(runner(("devices",))).splitlines() if line.strip()]
    if not entries or entries[0] != "List of devices attached":
        raise ScanError("Unexpected ADB discovery response; stop.")
    if len(entries) != 2:
        raise ScanError("Exactly one previously authorized, selected device must be present.")
    fields = entries[1].split()
    if len(fields) != 2 or fields != [serial, "device"]:
        raise ScanError("Target is not the single selected authorized online device; stop.")


def _query(serial: str, args: tuple[str, ...], runner: Runner) -> str:
    if args not in ALLOWED_QUERIES:
        raise ScanError("Query rejected: not in the fixed read-only allowlist.")
    _validate_serial(serial)
    return _check_response(runner(("-s", serial, *args))).strip()


def _property(value: str) -> str | None:
    if not value:
        return None
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9 _.,()+:\-]{0,159}", value):
        raise ScanError("Unexpected build property format; stop.")
    return value


def _uint(value: str, upper: int = 1000000) -> int:
    if not re.fullmatch(r"[0-9]{1,12}", value):
        raise ScanError("Unexpected numeric response; stop.")
    n = int(value)
    if not 0 < n <= upper:
        raise ScanError("Unexpected numeric range; stop.")
    return n


def _memory(value: str) -> dict[str, int | None]:
    result: dict[str, int | None] = {"total_kib": None, "available_kib": None}
    for line in value.splitlines():
        # Parse standard /proc/meminfo layout only; do not preserve unused fields.
        match = re.fullmatch(r"([A-Za-z0-9_()]+):\s+([0-9]+)(?:\s+kB)?", line.strip())
        if not match:
            raise ScanError("Unexpected /proc/meminfo response; stop.")
        field, number = match.groups()
        name = {"MemTotal": "total_kib", "MemAvailable": "available_kib"}.get(field)
        if name:
            if result[name] is not None or not line.strip().endswith(" kB"):
                raise ScanError("Unexpected memory snapshot; stop.")
            result[name] = int(number)
    if not result["total_kib"] or (result["available_kib"] is not None and result["available_kib"] > result["total_kib"]):
        raise ScanError("Memory snapshot is invalid; stop.")
    return result


def _load(value: str) -> list[float]:
    m = re.fullmatch(r"([0-9]+\.[0-9]+)\s+([0-9]+\.[0-9]+)\s+([0-9]+\.[0-9]+)\s+[0-9]+/[0-9]+\s+[0-9]+", value)
    if not m:
        raise ScanError("Unexpected /proc/loadavg response; stop.")
    # Retain only load estimates; task/process identifiers are not reported.
    return [float(v) for v in m.groups()]


def _storage(value: str) -> dict[str, int]:
    lines = value.splitlines()
    if len(lines) != 2 or not re.fullmatch(
        r"Filesystem\s+1K-blocks\s+Used\s+Available\s+Use%\s+Mounted on",
        lines[0].strip(), re.I,
    ):
        raise ScanError("Unexpected /data storage response; stop.")
    m = re.fullmatch(r"\S+\s+([0-9]+)\s+([0-9]+)\s+([0-9]+)\s+([0-9]+)%\s+/data(?:/user/0)?", lines[1].strip())
    if not m:
        raise ScanError("Unexpected /data storage row; stop.")
    total, used, available, util = [int(v) for v in m.groups()]
    if total <= 0 or used > total or available > total or util > 100:
        raise ScanError("Unexpected /data storage values; stop.")
    return {"total_kib": total, "used_kib": used, "available_kib": available, "use_percent": util}


def _display(value: str) -> dict[str, str | None]:
    result: dict[str, str | None] = {"physical": None, "override": None}
    for line in value.splitlines():
        m = re.fullmatch(r"(Physical|Override) size:\s*([0-9]+)x([0-9]+)", line)
        if not m:
            raise ScanError("Unexpected display size format; stop.")
        name, w, h = m.groups()
        if result[name.lower()] is not None:
            raise ScanError("Unexpected duplicate display size; stop.")
        result[name.lower()] = f"{_uint(w, 32768)}x{_uint(h, 32768)}"
    if result["physical"] is None:
        raise ScanError("Physical display size was not reported; stop.")
    return result


def _density(value: str) -> dict[str, int | None]:
    result: dict[str, int | None] = {"physical": None, "override": None}
    for line in value.splitlines():
        m = re.fullmatch(r"(Physical|Override) density:\s*([0-9]+)", line)
        if not m:
            raise ScanError("Unexpected display density format; stop.")
        name, n = m.groups()
        if result[name.lower()] is not None:
            raise ScanError("Unexpected duplicate display density; stop.")
        result[name.lower()] = _uint(n, 10000)
    if result["physical"] is None:
        raise ScanError("Physical display density was not reported; stop.")
    return result


def _packages(value: str) -> list[str]:
    names: list[str] = []
    for line in value.splitlines():
        m = re.fullmatch(r"package:([A-Za-z_][A-Za-z0-9_]*(?:\.[A-Za-z_][A-Za-z0-9_]*)+)", line.strip())
        if not m:
            raise ScanError("Unexpected package-list response; stop.")
        names.append(m.group(1))
    if len(set(names)) != len(names):
        raise ScanError("Unexpected duplicate package names; stop.")
    return sorted(names)


def _boot_snapshot(serial: str, runner: Runner) -> dict:
    # One shot, no polling, no restart, no bootloader or vendor data.
    complete = _query(serial, BOOT_COMPLETE_QUERY, runner)
    if complete != "1":
        raise ScanError("Android boot completion is absent or uncertain; stop without polling.")
    raw = _query(serial, UPTIME_QUERY, runner)
    match = re.fullmatch(r"([0-9]{1,10}(?:\.[0-9]{1,3})?)\s+[0-9]{1,12}(?:\.[0-9]{1,3})?", raw)
    if not match:
        raise ScanError("Unexpected uptime response; stop.")
    return {
        "android_boot_completed_property": True,
        "kernel_uptime_seconds_at_snapshot": float(match.group(1)),
        "boot_duration_seconds": None,
        "sleep_resume_support": None,
        "camera_ready_verified": False,
        "note": "Uptime is not boot duration. This snapshot does not identify a power transition or prove OEM readiness.",
    }


def scan(
    serial: str,
    *,
    confirmed: bool,
    include_user_apps: bool = False,
    check_diplay: bool = False,
    boot_snapshot: bool = False,
    confirmed_isolated_bench: bool = False,
    runner: Runner = run_adb,
) -> dict:
    if not confirmed:
        raise ScanError("Confirm owner authorization and safe stationary conditions first.")
    if boot_snapshot and not confirmed_isolated_bench:
        raise ScanError("Boot snapshot requires separately confirmed isolated bench hardware.")
    _validate_target(serial, runner)
    if _query(serial, IDENTITY_QUERY, runner) != "2000":
        raise ScanError("Nonstandard ADB shell privilege; stop.")
    boot = _boot_snapshot(serial, runner) if boot_snapshot else None
    props = {}
    for key, args in PROPERTY_QUERIES.items():
        raw = _query(serial, args, runner)
        props[key] = _uint(raw, 1000) if key == "android_api" and raw else _property(raw)
    result = {
        "schema_version": 1,
        "scanner": "replacement-read-only",
        "observed_at_utc": dt.datetime.now(dt.timezone.utc).isoformat(),
        "device": props,
        "cpu_cores_reported_online": _uint(_query(serial, CORE_QUERY, runner), 1024),
        "memory": _memory(_query(serial, MEMORY_QUERY, runner)),
        "load_average_1_5_15_min": _load(_query(serial, LOAD_QUERY, runner)),
        "data_storage": _storage(_query(serial, STORAGE_QUERY, runner)),
        "display_size_reported": _display(_query(serial, DISPLAY_QUERY, runner)),
        "display_density_reported": _density(_query(serial, DENSITY_QUERY, runner)),
        "camera_latency_measured": False,
        "vehicle_compatibility_verified": False,
    }
    if boot is not None:
        result["boot_snapshot"] = boot
    if include_user_apps:
        result["user_packages"] = _packages(_query(serial, USER_APPS_QUERY, runner))
        result["contains_private_package_names"] = True
    if check_diplay:
        found = _packages(_query(serial, DIPLAY_QUERY, runner))
        if found not in ([], ["com.shihab.diplay"]):
            raise ScanError("Unexpected output for exact package check; stop.")
        result["diplay_exact_package_present"] = bool(found)
    return result


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Read-only, offline-first AHU evidence scanner.")
    parser.add_argument("--serial", required=True, help="Exactly one already-authorized local ADB serial; not included in output.")
    parser.add_argument("--confirmed-authorized-stationary", action="store_true", help="Attest explicitly authorized, safe stationary conditions.")
    parser.add_argument("--include-user-apps", action="store_true", help="Only after separate consent; package names may be sensitive.")
    parser.add_argument("--check-diplay", action="store_true", help="Check only exact known DiPlay package identity.")
    parser.add_argument("--boot-snapshot", action="store_true", help="One-shot generic boot completion and uptime snapshot, isolated bench only.")
    parser.add_argument("--confirmed-isolated-bench", action="store_true", help="Separately attest physically isolated, authorized bench hardware; not an in-vehicle AHU.")
    parser.add_argument("--output", type=Path, help="Write a new private local JSON file instead of stdout; no overwrite.")
    args = parser.parse_args(argv)
    try:
        report = scan(args.serial, confirmed=args.confirmed_authorized_stationary,
                      include_user_apps=args.include_user_apps, check_diplay=args.check_diplay,
                      boot_snapshot=args.boot_snapshot, confirmed_isolated_bench=args.confirmed_isolated_bench)
        data = json.dumps(report, ensure_ascii=False, indent=2) + "\n"
        if args.output:
            # Host-only file creation. No device writes; no overwrite.
            fd = os.open(args.output, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
            with os.fdopen(fd, "w", encoding="utf-8") as stream:
                stream.write(data)
        else:
            print(data, end="")
        return 0
    except ScanError as exc:
        print(f"Stopped: {exc}", file=sys.stderr)
        return 2
    except OSError:
        print("Stopped: could not write the local output file.", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())


