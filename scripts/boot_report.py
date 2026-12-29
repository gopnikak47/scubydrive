#!/usr/bin/env python3
"""Analyze manually recorded isolated-bench startup observations; never invokes ADB."""
from __future__ import annotations

import argparse
import json
import math
import statistics
import sys
from pathlib import Path

SCENARIOS = {"cold_boot", "resume", "launcher_cold", "launcher_warm", "launcher_hot"}
MAX_TRIALS = 200
MAX_INPUT_BYTES = 128 * 1024


def _seconds(value):
    if type(value) not in (int, float) or not 0 <= value <= 3600 or not math.isfinite(value):
        raise ValueError("Timing must be a finite number of seconds between 0 and 3600.")
    return float(value)


def _summary(values):
    ordered = sorted(values)
    return {
        "n": len(ordered),
        "median_s": round(statistics.median(ordered), 3),
        "p95_s": round(ordered[math.ceil(.95 * len(ordered)) - 1], 3) if len(ordered) >= 20 else None,
        "worst_s": round(ordered[-1], 3),
    }


def analyze(data):
    """Summarize comparable baseline/candidate trials without treating them as safety evidence."""
    if not isinstance(data, dict) or data.get("schema_version") != 1:
        raise ValueError("Expected schema_version 1.")
    if data.get("environment") != "isolated_bench" or data.get("same_conditions_confirmed") is not True:
        raise ValueError("Only comparable, authorized isolated-bench observations are accepted.")
    scenario = data.get("scenario")
    if not isinstance(scenario, str) or scenario not in SCENARIOS:
        raise ValueError("Unknown startup scenario.")
    uncertainty = _seconds(data.get("timing_uncertainty_s"))
    groups = {}
    for phase in ("baseline", "candidate"):
        trials = data.get(phase)
        if not isinstance(trials, list) or not 1 <= len(trials) <= MAX_TRIALS:
            raise ValueError("Each phase requires 1 to 200 trials.")
        first, ready = [], []
        for trial in trials:
            if not isinstance(trial, dict) or set(trial) != {"first_ui_s", "interactive_s", "abnormal_behavior"}:
                raise ValueError("Each trial requires first_ui_s, interactive_s, abnormal_behavior.")
            if trial["abnormal_behavior"] is not False:
                raise ValueError("STOP: abnormal or unknown behavior; do not continue comparison.")
            a, b = _seconds(trial["first_ui_s"]), _seconds(trial["interactive_s"])
            if b < a:
                raise ValueError("Interactive UI cannot precede first meaningful UI.")
            first.append(a)
            ready.append(b)
        groups[phase] = {"first_ui": _summary(first), "interactive": _summary(ready)}
    deltas = {k: round(groups["candidate"][k]["median_s"] - groups["baseline"][k]["median_s"], 3)
              for k in ("first_ui", "interactive")}
    return {
        "schema_version": 1,
        "scenario": scenario,
        "timing_origin": "bench power-on or wake" if scenario in {"cold_boot", "resume"} else "ordinary app open",
        "timing_uncertainty_s": uncertainty,
        "phases": groups,
        "median_delta_s_candidate_minus_baseline": deltas,
        "within_combined_uncertainty": {k: abs(v) <= 2 * uncertainty for k, v in deltas.items()},
        "camera_compatibility_verified": False,
        "vehicle_installation_approved": False,
        "note": "Descriptive timings only. p95 uses nearest rank, shown only for n >= 20. No causal or safety conclusion.",
    }


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("input", type=Path, help="Local manually recorded JSON (not logs or device files).")
    args = parser.parse_args(argv)
    try:
        with args.input.open("rb") as stream:
            raw = stream.read(MAX_INPUT_BYTES + 1)
        if len(raw) > MAX_INPUT_BYTES:
            raise ValueError("Input too large.")
        result = analyze(json.loads(raw))
    except (OSError, UnicodeError, ValueError):
        # Don't echo untrusted raw input or filenames.
        print("Stopped: invalid, noncomparable, or abnormal observation input.", file=sys.stderr)
        return 2
    print(json.dumps(result, indent=2, allow_nan=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
