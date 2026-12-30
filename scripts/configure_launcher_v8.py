#!/usr/bin/env python3
"""Configure ScubyDrive V8 native launcher build inputs from a launcher-plan.json."""
import argparse
import json
import re
from pathlib import Path

PLAN_SCHEMA = "scuby.launcher.plan.v1"
# V8 uses Android 9 platform APIs directly. The planner itself stays universal (API 21+).
V8_MIN_SDK = 28
SAFE_TOKEN = re.compile(r"^[A-Za-z0-9_.\-]{1,64}$")
SAFE_ABI = re.compile(r"^[A-Za-z0-9_\-]{1,32}$")
SAFE_HEX = re.compile(r"^[0-9a-fA-F]{64}$")


def java_str(value):
    if value is None:
        return '""'
    escaped = str(value).replace("\\", "\\\\").replace('"', '\\"').replace("\n", " ").replace("\r", " ")
    return f'"{escaped}"'


def validate_and_extract(plan):
    if not isinstance(plan, dict) or plan.get("schema") != PLAN_SCHEMA:
        raise ValueError(f"Expected plan schema {PLAN_SCHEMA}.")
    if plan.get("ready_for_codegen") is not True:
        blockers = plan.get("blocked_by") or ["unknown blocker"]
        raise ValueError("Plan is not ready for code generation: " + "; ".join(str(b) for b in blockers))

    android = plan.get("android")
    display = plan.get("display")
    resources = plan.get("resources")
    if not isinstance(android, dict) or not isinstance(display, dict) or not isinstance(resources, dict):
        raise ValueError("Plan missing required android/display/resources sections.")

    min_sdk = android.get("baseline_min_sdk")
    target_sdk = android.get("bench_target_sdk")
    compile_min = android.get("compile_sdk_minimum")
    for label, val in (("baseline_min_sdk", min_sdk), ("bench_target_sdk", target_sdk), ("compile_sdk_minimum", compile_min)):
        if type(val) is not int or not (21 <= val <= 37):
            raise ValueError(f"Invalid {label}: {val!r} (expected integer 21..37).")
    if min_sdk > target_sdk or compile_min < target_sdk:
        raise ValueError("Inconsistent SDK levels in plan (require minSdk <= targetSdk <= compileSdkMin).")

    if target_sdk < V8_MIN_SDK:
        raise ValueError(f"V8 requires Android 9 (API {V8_MIN_SDK}) or newer; this plan reports API {target_sdk}.")
    min_sdk = max(min_sdk, V8_MIN_SDK)

    release = str(android.get("reported_release") or f"API {target_sdk}")
    if not SAFE_TOKEN.match(release):
        release = f"API {target_sdk}"

    raw_abis = android.get("reported_abis") or []
    if not isinstance(raw_abis, list):
        raise ValueError("reported_abis must be a list.")
    abis = [str(a) for a in raw_abis if isinstance(a, str) and SAFE_ABI.match(a)]

    px = display.get("effective_px")
    if not (isinstance(px, list) and len(px) == 2 and all(type(n) is int and 1 <= n <= 32768 for n in px)):
        raise ValueError("Invalid display.effective_px.")
    dpi = display.get("effective_density_dpi")
    if type(dpi) is not int or not (1 <= dpi <= 10000):
        raise ValueError("Invalid display.effective_density_dpi.")
    min_touch_dp = display.get("min_touch_target_dp", 48)
    if type(min_touch_dp) is not int or not (48 <= min_touch_dp <= 120):
        min_touch_dp = 48
    layout_hint = str(display.get("layout_hint") or "wide_two_pane")
    if layout_hint not in ("wide_two_pane", "adaptive_single_pane"):
        layout_hint = "adaptive_single_pane"

    tier = str(resources.get("tier") or "lite")
    if tier not in ("lite", "balanced", "standard"):
        tier = "lite"
    ram_kib = resources.get("reported_ram_kib")
    ram_kib = ram_kib if type(ram_kib) is int and ram_kib > 0 else 0

    digest = plan.get("source_scan_sha256")
    digest_str = digest.lower() if isinstance(digest, str) and SAFE_HEX.match(digest) else ""

    source_status = str(plan.get("source_status") or "unknown")
    if source_status not in ("complete", "partial", "stopped"):
        source_status = "unknown"

    return {
        "min_sdk": min_sdk,
        "target_sdk": target_sdk,
        "compile_sdk_min": compile_min,
        "reported_release": release,
        "abis": abis,
        "width_px": px[0],
        "height_px": px[1],
        "dpi": dpi,
        "min_touch_dp": min_touch_dp,
        "layout_hint": layout_hint,
        "tier": tier,
        "ram_kib": ram_kib,
        "source_scan_sha256": digest_str,
        "source_status": source_status,
    }


def render_plan_config_java(cfg, is_synthetic):
    abis_csv = ",".join(cfg["abis"])
    return f"""package com.scubydrive.launcher.config;

/**
 * Generated from launcher-plan.json by scripts/configure_launcher_v8.py.
 * Do not edit manually; regenerate from the active device/synthetic plan.
 */
public final class PlanConfig {{
    public static final int MIN_SDK = {cfg["min_sdk"]};
    public static final int TARGET_SDK = {cfg["target_sdk"]};
    public static final int COMPILE_SDK_MIN = {cfg["compile_sdk_min"]};
    public static final String REPORTED_RELEASE = {java_str(cfg["reported_release"])};
    public static final String RESOURCE_TIER = {java_str(cfg["tier"])};
    public static final String LAYOUT_HINT = {java_str(cfg["layout_hint"])};
    public static final int PLAN_WIDTH_PX = {cfg["width_px"]};
    public static final int PLAN_HEIGHT_PX = {cfg["height_px"]};
    public static final int PLAN_DPI = {cfg["dpi"]};
    public static final int MIN_TOUCH_TARGET_DP = {cfg["min_touch_dp"]};
    public static final long REPORTED_RAM_KIB = {cfg["ram_kib"]}L;
    public static final String REPORTED_ABIS = {java_str(abis_csv)};
    public static final String SOURCE_STATUS = {java_str(cfg["source_status"])};
    public static final String SOURCE_SCAN_SHA256 = {java_str(cfg["source_scan_sha256"])};
    public static final boolean IS_SYNTHETIC = {"true" if is_synthetic else "false"};

    private PlanConfig() {{}}
}}
"""


def render_manifest(template_text, cfg):
    # From target API 36 Android stops calling onBackPressed() unless the app opts out.
    # The attribute only exists since API 33, so older compile SDKs must not see it.
    back_compat = ('\n        android:enableOnBackInvokedCallback="false"' if cfg["target_sdk"] >= 33 else "")
    return (
        template_text
        .replace("@MIN_SDK@", str(cfg["min_sdk"]))
        .replace("@TARGET_SDK@", str(cfg["target_sdk"]))
        .replace("@BACK_COMPAT@", back_compat)
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("plan", type=Path, help="Path to launcher-plan.json (scuby.launcher.plan.v1)")
    parser.add_argument("--manifest-template", type=Path, required=True)
    parser.add_argument("--out-manifest", type=Path, required=True)
    parser.add_argument("--out-java", type=Path, required=True)
    parser.add_argument("--out-env", type=Path, help="Optional shell env summary output")
    parser.add_argument("--synthetic", action="store_true", help="Mark generated PlanConfig as synthetic test fixture")
    args = parser.parse_args()

    raw = args.plan.read_bytes()
    if len(raw) > 262144:
        parser.error("Plan file too large.")
    try:
        cfg = validate_and_extract(json.loads(raw))
    except (ValueError, json.JSONDecodeError) as err:
        parser.error(str(err))

    template_text = args.manifest_template.read_text(encoding="utf-8")
    args.out_manifest.parent.mkdir(parents=True, exist_ok=True)
    args.out_java.parent.mkdir(parents=True, exist_ok=True)
    args.out_manifest.write_text(render_manifest(template_text, cfg), encoding="utf-8")
    args.out_java.write_text(render_plan_config_java(cfg, args.synthetic), encoding="utf-8")
    if args.out_env is not None:
        args.out_env.parent.mkdir(parents=True, exist_ok=True)
        args.out_env.write_text(
            f"PLAN_MIN_SDK={cfg['min_sdk']}\n"
            f"PLAN_TARGET_SDK={cfg['target_sdk']}\n"
            f"PLAN_COMPILE_SDK_MIN={cfg['compile_sdk_min']}\n"
            f"PLAN_TIER={cfg['tier']}\n"
            f"PLAN_LAYOUT_HINT={cfg['layout_hint']}\n"
            f"PLAN_WIDTH_PX={cfg['width_px']}\n"
            f"PLAN_HEIGHT_PX={cfg['height_px']}\n"
            f"PLAN_DPI={cfg['dpi']}\n",
            encoding="utf-8",
        )
    print(
        f"Configured V8 launcher: minSdk={cfg['min_sdk']} targetSdk={cfg['target_sdk']} "
        f"tier={cfg['tier']} layout={cfg['layout_hint']} "
        f"display={cfg['width_px']}x{cfg['height_px']}@{cfg['dpi']}dpi synthetic={args.synthetic}"
    )


if __name__ == "__main__":
    main()
