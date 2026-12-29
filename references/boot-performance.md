# FastBoot Optimizer / Boot Diagnostics

Target example: [Honda City 2018 + ZX10+](../profiles/honda-city-2018-zx10plus.json).
Profile fields are owner-reported hypotheses, not device evidence. A short key cycle reportedly restarts Android and shows a logo; this does not establish whether the cause is power wiring, firmware, or a head-unit setting.

## Never change vehicle startup behavior

No CAN, ECU, MCU, vendor camera/vehicle services, power settings, device settings, bootloader, ROM, boot animation, root, system partitions, startup privileges, autostart receivers, or OEM app changes. No daemon, polling, repeated restarts, forced launches, or benchmarks in a vehicle. Do not make or advise wiring changes. Smart Resume is a vendor/installer compatibility question, including battery draw and camera availability; not a device operation. Never infer that the boot-complete property means the camera is ready.

## Scan → record → optimize app source → verify

1. Read the profile. Confirm authorization, locally selected device, safe stationary conditions, and whether the hardware is physically isolated. Use the normal read-only scanner for the already-authorized parked device; no boot-performance test on the vehicle.
2. For an authorized **isolated bench** only, after ordinary Android startup and explicit separate confirmation, the existing scanner can capture two fixed generic metadata queries exactly once. If boot completion is absent or unexpected, stop; never poll, reboot, or retry.

   ```sh
   python3 scripts/ahu_scan.py --serial SERIAL --confirmed-authorized-stationary --confirmed-isolated-bench --boot-snapshot --output boot-snapshot.json
   ```

   The output is local. `sys.boot_completed` is a framework flag; `/proc/uptime` is elapsed kernel uptime at capture, not startup latency or a reliable power-transition classifier. Neither identifies specific slow apps, battery usage, standby support, OEM readiness or a CAN-related cause.
3. Collect manual timing observations on an isolated, authorized bench or emulator under identical conditions and a fixed scenario. Separate **whole AHU cold boot**, **resume**, and **launcher cold/warm/hot app startup**. For AHU phases the origin is the ordinary bench power-on or wake; for app phases it is app selection. First UI is the first meaningful interactive screen, not a logo or blank frame. Interactive means primary controls respond. Record timing uncertainty, trial count, and any abnormal behavior. No scripted in-vehicle timing; camera observations are separate under [camera latency](camera-latency.md) with installer supervision. Stop on any missed, delayed, black/frozen camera, abnormal behavior, heat or unexpected reboot. Do not attempt ADB remediation.
4. Analyze paired baseline and candidate **only** using the offline tool. Example fictitious input (not measured evidence):

   ```json
   {
     "schema_version": 1,
     "environment": "isolated_bench",
     "same_conditions_confirmed": true,
     "scenario": "launcher_cold",
     "timing_uncertainty_s": 0.1,
     "baseline": [{"first_ui_s": 3.0, "interactive_s": 4.0, "abnormal_behavior": false}],
     "candidate": [{"first_ui_s": 2.0, "interactive_s": 2.5, "abnormal_behavior": false}]
   }
   ```

   `python3 scripts/boot_report.py observations.json` emits median, worst and p95 when n >= 20, comparing like with like. Negative median delta is faster; small differences within combined timing uncertainty are inconclusive. Never fabricate or upload observations. A summary does not certify safety. Do not test repeatedly to hit a sample count if instability appears.
5. Optimize only offline launcher code: render usable controls early, keep assets local, defer decorative wallpaper, suspend idle simulated playback ticks, avoid realtime blur/network/storage initialization and polling, do not add permissions or background execution. Use Android 10-compatible app startup measurement (TTID and app-defined TTFD; `reportFullyDrawn` only after the local UI signals readiness and WebView visual state is ready). No system boot improvement is claimed.
6. Compare baseline with candidate on the isolated test environment. A 1–2 second launcher first-interface target is aspirational, not a promised or measured result. Record all limitations. Actual OEM behavior and installation remain a separate manufacturer/installer gate.

## Branding slot

The owner plans to design the ScubyDrive logo and boot animation. App-level assets only: keep the current dark static startup shell until approved artwork arrives. Use a small local image or static logo for the first frame; optional animation must not delay usable controls, auto-loop, use network, or replace an OEM boot screen. Android system boot logos/boot animations are firmware/OEM territory and are excluded.
 
## Official references

- [Android app startup time](https://developer.android.com/topic/performance/issues/launch-time)
- [WebViewClient.onPageFinished](https://developer.android.com/reference/android/webkit/WebViewClient#onPageFinished(android.webkit.WebView,java.lang.String))
- [WebView.postVisualStateCallback](https://developer.android.com/reference/android/webkit/WebView#postVisualStateCallback(long,android.webkit.WebView.VisualStateCallback))
