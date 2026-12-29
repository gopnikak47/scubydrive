# ScubyDrive V7 Bench — Android 10 (API 29)

**This is an isolated-device test app, not a replacement vehicle launcher.** Package `com.scubydrive.bench` is deliberately different from V6 (`com.scubydrive.demo`). Unvalidated on any vehicle, AHU and Android emulator. Do not install or use on the vehicle-connected Honda City head unit; see [safety gate](../SKILL.md) for manufacturer-supervised procedures. No automatic installation or ADB write is included.

## What is implemented

- A real Android 10 standalone Activity with local-only WebView and the V6-derived home, dock, app drawer, media, navigation, phone, settings, Bluetooth, connection, TPMS and startup screens.
- Once the user separately attests that this is an isolated test device, check only the three predefined normal app launch intents for Google Maps, Spotify, YouTube Music and the exact DiPlay package presence. Display only local availability booleans, not package lists, app data, credentials or phone identifiers. Missing/unsupported entries remain disabled; no auto-install or fallback to web.
- Open those three installed apps with a direct, user-initiated standard Android launch intent. No automatic playback, no embedded music/video, no background media control, no subscription bypass. App publisher identity and video behavior are not certified by package presence; this is an isolated bench-only path, never a vehicle-driving video path.
- Public `ACTION_DIAL` and `ACTION_BLUETOOTH_SETTINGS` open existing Android UI if resolvable. The launcher never places a call, reads contacts, pairs, controls Bluetooth, changes system settings or claims OEM hands-free support.
- Persist static theme, font size and home preset through app-private SharedPreferences. No device setting changes; reset clears these app preferences only.
- Native back navigation can exit the app at Home. No persistent overlay, forced return, boot receiver, HOME category, accessibility, background service, network or declared permissions.
- Render local controls first and defer decorative wallpaper. Android app readiness is reported after WebView visual state and drawing, not an AHU boot measurement.

The desktop `index.html` remains the V6 style interaction mockup; `bench.html` is the new real Android UI. Desktop viewing of `bench.html` cannot open native routes. The native packaged page never displays a fabricated track, phone pairing or tire pressure as a real state.

## Not implemented, deliberately

OEM hands-free background behavior, actual TPMS, CarPlay/Android Auto, DiPlay launch/install, system PiP, live navigation embedded inside ScubyDrive, vehicle state, firmware boot animation, CAN/MCU, camera 360, power management, default-home replacement, and OEM app controls. DiPlay presence is not proof of compatibility. The prior mockup PiP screen remains desktop-only. A verified, safe, public API and separate test/installation approval are needed for each hardware-dependent integration.

## Verified test APK

[Download the exact V7 Bench APK](apk/ScubyDrive-v0.7.0-bench.apk) · [Build verification](verification/v7-bench/BUILD.md) · [Successful CI run](https://github.com/gopnikak47/scubydrive/actions/runs/52515469854). SHA-256: `8bf1213f6d174b1781c830e7c05a2b174338fcaf43143c0001c64ea640365fed`. Build and static checks passed. Runtime compatibility remains untested.

## Build and validation

The GitHub Actions workflow `.github/workflows/build-v7-bench.yml` builds with Android platform 29, Build Tools 35.0.0, ECJ 3.39.0, fresh demo signing, static signature/manifest checks and an APK artifact with SHA-256. It never uploads the signing private key. A future independently signed APK may not update a prior bench build; do not bypass signature errors. This is development signing and not a release certificate.

Locally run:
```sh
python3 -m unittest discover -s tests -v
node launcher/test-state.cjs
node launcher/test-bench.cjs
mkdir -p /tmp/bench-route-test
javac -d /tmp/bench-route-test launcher/src/main/java/com/scubydrive/demo/BenchRoute.java launcher/tests/BenchRouteTest.java
java -cp /tmp/bench-route-test com.scubydrive.demo.BenchRouteTest
```

The finite custom URL navigation in the WebView does not expose a Javascript interface or accept arbitrary package names/Intent URIs. Android handles only exact listed commands when a foreground local main-frame navigation carries a user gesture. Legacy no-gesture callback rejects them. The Android interaction/compatibility path still requires an emulator or isolated bench test.

## References

- [PackageManager.getLaunchIntentForPackage](https://developer.android.com/reference/android/content/pm/PackageManager#getLaunchIntentForPackage(java.lang.String))
- [WebResourceRequest](https://developer.android.com/reference/android/webkit/WebResourceRequest)
- [Android Bluetooth settings action](https://developer.android.com/reference/android/provider/Settings#ACTION_BLUETOOTH_SETTINGS)
- [Intent.ACTION_DIAL](https://developer.android.com/reference/android/content/Intent#ACTION_DIAL)
