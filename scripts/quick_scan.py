#!/usr/bin/env python3
"""Fast, bounded Android-only AHU capture. Python 3.9+; no ADB writes."""
import argparse
import datetime as dt
import json
import os
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path

SCHEMA = "scuby.ahu.quick.v1"
DEFAULT_SECONDS = 10
MAX_SECONDS = 15
MAX_BYTES = 65536
SERIAL_RE = r"[A-Za-z0-9][A-Za-z0-9_.:\-]{0,127}"
# Fixed command strings only. Never interpolate device output, names or user input.
PROPS = {
    "android_api": "ro.build.version.sdk",
    "android_release": "ro.build.version.release",
    "manufacturer": "ro.product.manufacturer",
    "model": "ro.product.model",
    "board": "ro.product.board",
    "platform": "ro.board.platform",
    "soc_model": "ro.soc.model",
    "abi": "ro.product.cpu.abi",
    "abi_list": "ro.product.cpu.abilist",
    "security_patch": "ro.build.version.security_patch",
}
BASE = [(k, "getprop " + v) for k, v in PROPS.items()]
# Put build-critical fields before secondary evidence. No vendor services or full getprop.
BASE = BASE[:2] + [
    ("display_size", "wm size"), ("display_density", "wm density"),
    ("memory", "cat /proc/meminfo"),
] + BASE[2:] + [
    ("storage", "df -k /data"),
    ("cpu_online", "getconf _NPROCESSORS_ONLN"),
]
OPTIONAL = {
    "user_packages": "pm list packages -3",
    "diplay": "pm list packages com.shihab.diplay",
}
MARKER = re.compile(r"^SDU1\|([a-z_]+)\|(BEGIN|END)$")


# Harmless notices printed by "adb devices" when it has to start its local server.
DAEMON_NOTICE = re.compile(rb"\* daemon (?:not running[;.] starting (?:it )?now\b.*|started successfully.*)")


def drop_daemon_notices(raw):
    return b"\n".join(s for s in raw.splitlines() if not DAEMON_NOTICE.fullmatch(s.strip()))


class ScanError(Exception):
    pass


def fields(include_user_apps=False, check_diplay=False):
    return BASE + [(k, OPTIONAL[k]) for k, enabled in
                   (("user_packages", include_user_apps), ("diplay", check_diplay)) if enabled]


def shell_script(include_user_apps=False, check_diplay=False):
    # Verify normal shell UID on device BEFORE every other command in this one session.
    chunks = ['uid=$(id -u) || exit 66', '[ "$uid" = 2000 ] || exit 67',
              "printf 'SDU1|shell_uid|BEGIN\\n2000\\nSDU1|shell_uid|END\\n'"]
    for name, command in fields(include_user_apps, check_diplay):
        chunks += [f"printf 'SDU1|{name}|BEGIN\\n'",
                   command + " || exit 68",
                   f"printf '\\nSDU1|{name}|END\\n'"]
    return "; ".join(chunks)


def invoke(adb, argv, deadline, allowed):
    # Re-enforce exact allowlist at the process boundary. No arbitrary adb shell.
    if tuple(argv) not in allowed:
        raise ScanError("command_rejected")
    remaining = deadline - time.monotonic()
    if remaining <= 0:
        return b"", "deadline"
    try:
        p = subprocess.run([adb, *argv], capture_output=True, timeout=remaining,
                           check=False, shell=False)
    except subprocess.TimeoutExpired as err:
        return err.output or b"", "deadline"
    except OSError:
        return b"", "adb_unavailable"
    if len(p.stdout) > MAX_BYTES:
        return b"", "unexpected_output"
    stdout, stderr = p.stdout, p.stderr
    if tuple(argv) == ("devices",):
        stdout, stderr = drop_daemon_notices(stdout), drop_daemon_notices(stderr)
    if p.returncode or stderr.strip():
        return stdout, "adb_error"
    return stdout, None


def decode(raw):
    if len(raw) > MAX_BYTES:
        raise ScanError("unexpected_output")
    try:
        s = raw.decode("utf-8", errors="strict")
    except UnicodeError:
        raise ScanError("unexpected_output") from None
    if any(ord(c) < 32 and c not in "\r\n\t" for c in s):
        raise ScanError("unexpected_output")
    return s


def check_target(raw, serial):
    lines = [s.strip() for s in decode(raw).splitlines() if s.strip()]
    if lines != ["List of devices attached", serial + "\tdevice"] and (
        len(lines) != 2 or lines[0] != "List of devices attached" or
        lines[1].split() != [serial, "device"]
    ):
        raise ScanError("target_not_single_authorized_online_device")


def parse_sections(raw, expected, truncated=False):
    """Accept only completed records in order. Never keep partial/raw device output."""
    # A dead transport can truncate the next marker or a UTF-8 code point.
    # Drop only the unfinished line on an explicit transport failure.
    if truncated and raw and not raw.endswith(b"\n"):
        raw = raw[:raw.rfind(b"\n")+1]
    out = {}
    active = None
    values = []
    names = ["shell_uid", *expected]
    for line in decode(raw).splitlines():
        m = MARKER.fullmatch(line)
        if m:
            name, event = m.groups()
            if event == "BEGIN":
                if active is not None or len(out) >= len(names) or name != names[len(out)]:
                    raise ScanError("unexpected_output")
                active, values = name, []
            else:
                if active != name:
                    raise ScanError("unexpected_output")
                out[name] = "\n".join(values).strip()
                active = None
        elif active is not None:
            values.append(line)
        elif line.strip():
            raise ScanError("unexpected_output")
    return out, active is not None


def parse_integer(value, maximum):
    if not re.fullmatch(r"[0-9]{1,10}", value):
        raise ValueError()
    n = int(value)
    if not 0 < n <= maximum:
        raise ValueError()
    return n


def prop(value):
    if not value:
        return None
    if len(value) > 160 or not value.isprintable():
        raise ValueError()
    return value


def display(value, kind):
    out = {"physical": None, "override": None}
    pattern = (r"(Physical|Override) size:\s*(\d+)x(\d+)" if kind == "display_size"
               else r"(Physical|Override) density:\s*(\d+)")
    for line in value.splitlines():
        m = re.fullmatch(pattern, line.strip())
        if not m or out[m[1].lower()] is not None:
            raise ValueError()
        out[m[1].lower()] = ([parse_integer(m[2], 32768), parse_integer(m[3], 32768)]
                             if kind == "display_size" else parse_integer(m[2], 10000))
    if out["physical"] is None:
        raise ValueError()
    return out


def normalize(name, value):
    if name == "android_api":
        return parse_integer(value, 1000) if value else None
    if name in PROPS:
        return prop(value)
    if name in ("display_size", "display_density"):
        return display(value, name)
    if name == "memory":
        out = {}
        for line in value.splitlines():
            m = re.fullmatch(r"(MemTotal|MemAvailable|MemFree|SwapTotal|SwapFree):\s+(\d+)\s+kB", line)
            if m:
                if m[1] in out:
                    raise ValueError()
                out[m[1]] = int(m[2])
        if not out.get("MemTotal") or out.get("MemAvailable", 0) > out["MemTotal"]:
            raise ValueError()
        return out
    if name == "storage":
        rows = value.splitlines()
        if len(rows) != 2:
            raise ValueError()
        m = re.fullmatch(r"\S+\s+(\d+)\s+(\d+)\s+(\d+)\s+(\d+)%\s+/data(?:/user/0)?", rows[1].strip())
        if not m:
            raise ValueError()
        total, used, free, percent = map(int, m.groups())
        if not total or max(used, free) > total or percent > 100:
            raise ValueError()
        return {"total_kib": total, "available_kib": free, "used_kib": used}
    if name == "cpu_online":
        return parse_integer(value, 1024)
    if name in OPTIONAL:
        pkgs = []
        for line in value.splitlines():
            m = re.fullmatch(r"package:([A-Za-z0-9_]+(?:\.[A-Za-z0-9_]+)+)", line.strip())
            if not m:
                raise ValueError()
            pkgs.append(m[1])
        if name == "diplay":
            # Package manager filter is substring; do not retain any other matches.
            return "com.shihab.diplay" in pkgs
        return sorted(set(pkgs))
    raise ValueError()


def capture(adb, serial, seconds=DEFAULT_SECONDS, include_user_apps=False, check_diplay=False,
            runner=invoke):
    if not re.fullmatch(SERIAL_RE, serial) or not 1 <= seconds <= MAX_SECONDS:
        raise ScanError("invalid_input")
    start = time.monotonic()
    deadline = start + seconds
    expected = [k for k, _ in fields(include_user_apps, check_diplay)]
    device_cmd = ("devices",)
    shell_cmd = ("-s", serial, "shell", shell_script(include_user_apps, check_diplay))
    allowed = frozenset((device_cmd, shell_cmd))
    result = {
        "schema": SCHEMA, "captured_at_utc": dt.datetime.now(dt.timezone.utc).isoformat(),
        "deadline_seconds": seconds, "status": "stopped", "stop_reason": None,
        "evidence": {k: None for k in expected}, "completed_fields": [],
        "limitations": [
            "Device-reported Android values; not authenticated physical hardware or native panel.",
            "MemTotal is OS-visible RAM; /data is filesystem capacity, not total flash.",
            "No vehicle buses, OEM services, logs, private data, or device writes.",
            "A host timeout stops local ADB work; no claim of firmware/remote process cancellation.",
        ],
    }
    try:
        raw, error = runner(adb, device_cmd, deadline, allowed)
        if error:
            raise ScanError(error)
        check_target(raw, serial)
        raw, error = runner(adb, shell_cmd, deadline, allowed)
        sections, incomplete = parse_sections(raw, expected, truncated=error in ("deadline", "adb_error"))
        if sections.get("shell_uid") != "2000":
            raise ScanError(error or "shell_uid_not_verified")
        for key in expected:
            if key not in sections:
                break
            try:
                value = normalize(key, sections[key])
            except ValueError:
                error = error or "unrecognized_field_format"
                break
            # Explicit serial is never retained, including as substring in reported values.
            if serial in json.dumps(value, ensure_ascii=False):
                value = None
            result["evidence"][key] = value
            result["completed_fields"].append(key)
        complete = len(result["completed_fields"]) == len(expected) and not error and not incomplete
        result["status"] = "complete" if complete else "partial"
        result["stop_reason"] = None if complete else (error or "incomplete_output")
    except ScanError as err:
        result["stop_reason"] = str(err)
    except KeyboardInterrupt:
        result["stop_reason"] = "cancelled"
    finally:
        result["elapsed_seconds"] = round(time.monotonic() - start, 3)
    return result


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--serial", required=True, help="Locally selected authorized device; never written to profile.")
    p.add_argument("--confirmed-authorized-stationary", action="store_true")
    p.add_argument("--seconds", type=int, default=DEFAULT_SECONDS, choices=range(1, MAX_SECONDS + 1),
                   help="Total host ADB budget, default 10s, maximum 15s; no retries.")
    p.add_argument("--include-user-apps", action="store_true", help="Requires separate consent.")
    p.add_argument("--check-diplay", action="store_true", help="Exact known package presence only.")
    p.add_argument("--output", required=True, type=Path, help="New local JSON file; no overwrite.")
    args = p.parse_args()
    if not args.confirmed_authorized_stationary:
        p.error("Confirm authorized stationary target first. No ADB was run.")
    if not re.fullmatch(SERIAL_RE, args.serial):
        p.error("Invalid selected serial.")
    adb = shutil.which("adb")
    if not adb:
        p.error("Official Android Platform Tools adb not found; no scan.")
    # Preflight writable destination BEFORE the live scan; create exclusively.
    try:
        with args.output.open("x", encoding="utf-8") as out:
            result = capture(adb, args.serial, args.seconds, args.include_user_apps, args.check_diplay)
            json.dump(result, out, ensure_ascii=False, indent=2)
            out.write("\n")
            out.flush()
            os.fsync(out.fileno())
    except OSError:
        print("Local result file unavailable. Stop; do not retry ADB.", file=sys.stderr)
        return 2
    print("ADB capture ended:", result["status"], f"({result['elapsed_seconds']}s).")
    print("Disconnect ADB; the user may switch off normally when safe. Continue offline only.")
    return 0 if result["status"] == "complete" else 1


if __name__ == "__main__":
    sys.exit(main())
