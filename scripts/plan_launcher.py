#!/usr/bin/env python3
"""Generate an offline, evidence-driven launcher build plan; never calls ADB."""
import argparse
import hashlib
import json
import re
from pathlib import Path

SCHEMA = "scuby.launcher.plan.v1"
SCAN_SCHEMA = "scuby.ahu.quick.v1"
# Known Android release/API pairs; device properties can be spoofed.
KNOWN_MAJOR = {21:5,22:5,23:6,24:7,25:7,26:8,27:8,28:9,29:10,30:11,
               31:12,32:12,33:13,34:14,35:15,36:16,37:17}

def valid_int(v, lo, hi):
    return type(v) is int and lo <= v <= hi

def effective(obj, validator):
    if not isinstance(obj, dict):
        return None
    for k in ("override", "physical"):
        if validator(obj.get(k)):
            return obj[k]
    return None

def build_plan(scan, digest=None):
    if not isinstance(scan, dict) or scan.get("schema") != SCAN_SCHEMA:
        raise ValueError("Expected a ScubyDrive quick-scan v1 JSON; do not infer from a vehicle model.")
    evidence = scan.get("evidence")
    completed = scan.get("completed_fields")
    if not isinstance(evidence, dict) or not isinstance(completed, list):
        raise ValueError("Invalid evidence envelope.")
    if scan.get("status") not in ("complete", "partial", "stopped"):
        raise ValueError("Invalid capture status.")
    def verified(k):
        return evidence.get(k) if k in completed and scan["status"] != "stopped" else None
    api = verified("android_api")
    api = api if valid_int(api, 1, 1000) else None
    release = verified("android_release")
    release = release if isinstance(release, str) else None
    size = effective(verified("display_size"), lambda v: isinstance(v, list) and
                     len(v) == 2 and all(valid_int(n, 1, 32768) for n in v))
    density = effective(verified("display_density"), lambda v: valid_int(v, 1, 10000))
    memory = verified("memory")
    mem = memory.get("MemTotal") if isinstance(memory, dict) else None
    mem = mem if valid_int(mem, 1, 2**40) else None
    raw_abis = verified("abi_list") or verified("abi")
    abis = (raw_abis.split(",") if isinstance(raw_abis, str) and
            re.fullmatch(r"[A-Za-z0-9_\-]+(?:,[A-Za-z0-9_\-]+)*", raw_abis) else [])
    blocked = []
    warnings = []
    if api is None:
        blocked.append("No verified Android API level; do not guess the SDK.")
    elif api < 21:
        blocked.append("API below 21; native baseline not supported. Assess legacy toolchain separately.")
    elif api not in KNOWN_MAJOR:
        blocked.append("API not yet in reviewed baseline; verify official SDK and platform before build.")
    if api in KNOWN_MAJOR and release:
        major = re.match(r"^(\d+)(?:\.|$)", release)
        if major and int(major[1]) != KNOWN_MAJOR[api]:
            blocked.append("Reported Android release and API disagree; verify independently.")
    if size is None or density is None:
        blocked.append("Effective display size or density unknown; no device-specific layout claim.")
    if not mem:
        warnings.append("RAM unknown; use conservative native-lite tier.")
    if not abis:
        warnings.append("ABI unknown; pure Java/Kotlin only, no native libraries.")
    if scan["status"] != "complete":
        warnings.append("Capture incomplete. Use only completed fields; never automatically rescan.")
    width_dp = round(size[0] * 160 / density, 1) if size and density else None
    height_dp = round(size[1] * 160 / density, 1) if size and density else None
    tier = "lite" if mem is None or mem <= 2*1024*1024 else "balanced" if mem <= 4*1024*1024 else "standard"
    aspect = round(max(size)/min(size), 3) if size else None
    return {
        "schema": SCHEMA, "source_scan_sha256": digest, "source_status": scan["status"],
        "ready_for_codegen": not blocked, "blocked_by": blocked, "warnings": warnings,
        "android": {"reported_release": release, "reported_api": api,
                    "baseline_min_sdk": 21 if api and api >= 21 else None,
                    "bench_target_sdk": api if api and api >= 21 and api in KNOWN_MAJOR else None,
                    "compile_sdk_minimum": api if api and api >= 21 and api in KNOWN_MAJOR else None,
                    "reported_abis": abis, "native_libraries": "none_by_default"},
        "display": {"effective_px": size, "effective_density_dpi": density,
                    "approx_dp": [width_dp, height_dp] if size and density else None,
                    "long_to_short_aspect": aspect, "responsive": True,
                    "layout_hint": ("wide_two_pane" if aspect and aspect >= 1.65 else "adaptive_single_pane"),
                    "min_touch_target_dp": 48, "test_actual_orientation_and_insets": True},
        "resources": {"reported_ram_kib": mem, "tier": tier, "rendering": "native_views_preferred",
                      "startup": "render essentials first; defer decoration and noncritical setup",
                      "wallpaper": "bounded, local, downsampled static asset; no animated backgrounds",
                      "background_work": "none by default", "unnecessary_dependencies": "avoid"},
        "feature_policy": {
            "ordinary_app_shortcuts": "user_selected_and_supported_public_intents_only",
            "maps": "launch installed app; live embed requires supported SDK and separate review",
            "audio": "supported audio-only route; preserve native video restrictions",
            "bluetooth_hfp": "unverified; OEM supported UI fallback",
            "tpms": "unverified; no values until supported interface is independently confirmed",
            "diplay": "unverified; assess official package separately",
            "pip": "unverified; require API and supported app capability; no overlay",
            "camera": "OEM only; no interception or takeover",
            "can_vehicle_access": "prohibited",
            "default_home_boot_daemon": "prohibited",
        },
        "build": {
            "type": "standalone_bench_apk", "permissions_default": [],
            "package": "new_unique_package_not_oem",
            "compile_target_policy": "Match observed API for isolated bench baseline; compile with installed SDK >= target. Do not lower target to bypass protections; production target follows current Android policy.",
            "steps": ["design original UI or import user-authorized Stitch design",
                      "write native Android source using plan; use supported public app intents",
                      "build offline from trusted prepared Android SDK/Gradle; no ADB",
                      "verify APK signature, package, min/target SDK, permissions and native ABIs",
                      "run emulator at reported API and size; capture real screenshots and startup timings",
                      "deliver APK, SHA-256, source, build instructions and limitations"],
        },
    }

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("scan", type=Path)
    p.add_argument("--output", type=Path, required=True)
    a = p.parse_args()
    try:
        raw = a.scan.read_bytes()
        if len(raw) > 262144:
            raise ValueError("Scan file too large.")
        plan = build_plan(json.loads(raw), hashlib.sha256(raw).hexdigest())
        with a.output.open("x", encoding="utf-8") as dest:
            json.dump(plan, dest, indent=2, ensure_ascii=False)
            dest.write("\n")
    except (ValueError, OSError) as err:
        p.error(str(err))
    print("Offline plan:", "ready for code generation" if plan["ready_for_codegen"] else "blocked")
    for reason in plan["blocked_by"]:
        print("-", reason)
    return 0 if plan["ready_for_codegen"] else 1

if __name__ == "__main__":
    raise SystemExit(main())
