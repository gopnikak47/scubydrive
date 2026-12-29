# Scooby-Doo Drive — UI and Bluetooth hands-free design

Objective: replace visual clutter with a distinct, glanceable original Android automotive UI while preserving OEM safety, camera, calling and vehicle integrations. Use the actual per-device quick-scan profile and responsive density, aspect ratio and orientation. The ZX10+ 2000×1200 is one example only; never hard-code it. Use the selected Stitch design or an original visual system, not the old demo. This is an offline design/testing module, not permission to replace the installed launcher.

## Primary screen concept

- Single dark neutral high-contrast surface with large time and Bluetooth connection state (only show verified connection information, otherwise "Unknown" or "Open Bluetooth"). No fake speed or vehicle metrics, distracting animations, tiny labels, extra badges, multiple dashboards or decorative clutter. A restrained low-contrast, downsampled local photo wallpaper is optional if requested.
- One broad navigation shortcut (user's installed maps app), one phone/hands-free shortcut (supported OEM calling interface), one audio/media shortcut with a visible, configurable YouTube-family tile prioritizing music listening, one DiPlay shortcut only if compatible and installed, and a compact "Apps" entry. Let the user reorder ordinary app shortcuts while stationary. Add a voice-assistant shortcut only if the user requests a manufacturer-supported app and its interaction is safe; no custom always-listening microphone.
- Make controls well separated and readable at arm's length. Use large tappable zones, simple icons with Vietnamese or user-preferred labels, clear contrast, restrained accent color, non-distracting day/night appearance. Avoid scrolling lists, dense text, typing, notification feeds, popup ads, or video thumbnails on the driving screen.
- Do not implement a fake instrument cluster, floating widgets, camera overlay, persistent top window, always-on foreground service, HUD, or mechanism to force home over a camera / call / navigation screen. Let normal Android lifecycle and OEM priority take precedence. Prototype as a standard layered Activity with no default-home or boot registration at first. Do not modify existing package or launcher.

Suggested hierarchy: header (time + phone connection status); navigation tile and phone tile; media and projection tile, with YouTube prominently available for audio through an official supported path; bottom row with a single optional app drawer/help control. Provide day/night design as static settings in the prototype, not auto brightness changes.
 
## Hands-free: capability assessment, not a replacement Bluetooth stack

Symptom reported by user: OEM Bluetooth hands-free is usable only while its application remains open. Do not assume a cause. The AHU may use standard Android Bluetooth HFP, proprietary hardware/service, or app-specific routing. The public Android Bluetooth Headset API describes a headset-profile service and does not prove that an AHU exposes the required hands-free client role or integration to third-party apps. Do not assume an HFP client can be implemented from a normal launcher.

- First ask user for exact visible OEM Bluetooth app name and ordinary paired-use behavior; request screenshots only if user supplies them voluntarily. Use supported UI and documentation. No private API discovery, service dumps, hidden intents, AT commands, vendor Bluetooth libraries, vehicle-bus probing, accessibility automation, binding arbitrary services, system permissions or process keep-alive tweaks. Do not read contact/call history, addresses or identifiers.
- In a safe parked manufacturer-approved evaluation, user or installer verifies ordinary pairing; observes whether call audio and microphone continue when exiting OEM app to existing home or map; tests incoming/outgoing test calls and ordinary reconnection only as supported, and not while driving. Record results, not personal phone data.
- If an officially supported, public Android integration for the actual device is available and sufficient, use narrowly scoped standard permission and supported intents only after approval; report connection state accurately. Do not create a new HFP stack or claim background reliability. If OEM app must remain in foreground or the required profile is proprietary, keep a direct supported shortcut to OEM Bluetooth app and request vendor assistance. No fake connected state, no coercing OEM app to background, no forcing service to persist. Do not grant call privileges, microphone background access or overlay for a shortcut.
- An offline launcher mockup may show example BT status but mark it as simulated. No diagnostic reads beyond the bundled scanner unless new safe workflow has been explicitly reviewed and authorized separately. Use the default phone/OEM call UI and existing hardware controls, not custom call handling.

## YouTube and media — audio-first, user preference

User preference: YouTube is a basic entertainment shortcut, primarily for listening to music rather than watching. Do not add a launcher-specific lock or extra user confirmation to ordinary supported audio playback. Show the YouTube-family tile prominently and let users reposition it; in a mockup, show it without a decorative lock. Label the actual app accurately (YouTube or YouTube Music). Use the installed official app and normal supported entry point, not a reimplementation, unofficial client, or download/extraction workaround.

- On the vehicle display, a normal YouTube app shortcut is suitable only when its actual supported integration preserves manufacturer/app video restrictions and the driver cannot view video while driving. Validate this on the target through the approved safety-gated workflow; do not assume it simply because the tile is unlocked.
- If that protection is not supported or not verifiable, expose an official supported audio-only route (such as YouTube Music, if available), without a custom audio lock. Do not expose a path that can show video to the driver while driving. The standalone mockup can illustrate the preferred tile, but must not claim real playback or support.
- Never embed video or video thumbnails in the driving launcher, bypass native restrictions, simulate parked state, add a manual "parked" override or derive parking from CAN, indicators, GPS, timers, or excluded vehicle interfaces. Video remains usable only through the manufacturer's verified supported parked-only mechanism.
- Preserve ordinary media controls wherever the public supported integration allows them. Do not change Android background-execution policies, grant additional privileges, evade subscription/app playback limits or install modified apps to keep YouTube playing.

## Build/test boundaries

1. Produce the offline design and implement a standalone native Android app from the per-device launcher plan, actual user-selected apps and language; build and verify an APK when the toolchain permits. Test in an emulator or authorized disconnected bench unit. Do not modify OEM packages, register for boot or change default home during prototype development.
2. Validate offline navigation, text size, target spacing, dark/light accessibility, and absence of overlays, persistent windows, polling, unnecessary background permissions, hidden APIs, or device/vehicle access. Do not bundle or reimplement the OEM Bluetooth/camera applications. Use a clear status placeholder until proven by Android-supported interfaces.
3. Separate install approval, manufacturer-supported procedure, device isolation and rollback are mandatory per SKILL.md. Never replace the vehicle-connected OEM home app yourself. Vendor/installer must verify camera priority, launch timing, open/close behavior and hands-free call/audio on supported hardware before any in-vehicle use. An emulator/bench test does not certify vehicle compatibility.
4. Confirm camera 360 never has a launcher overlay or forced re-entry; if camera display is missed, delayed, obscured or frozen, stop and refer to installer. Do not schedule auto-start, tune priorities or change OEM app lifecycle.
5. Collect user feedback and propose adjustments. Only after actual read-only discovery and supported integration confirmation can the design move from mockup to a proposed implementation.

Public technical references:
- https://developer.android.com/develop/connectivity/bluetooth/profiles
- https://developer.android.com/reference/android/bluetooth/BluetoothHeadset
- https://developer.android.com/design/ui/cars/guides/ux-requirements/adapt-parked-apps

These Android guidance documents do not establish Zestech firmware compatibility. Re-check official documentation matching the observed Android version.
