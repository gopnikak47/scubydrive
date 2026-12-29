# DiPlay isolated compatibility and installation gate

Official sources:
- https://github.com/shihabal3amri/DiPlay
- https://github.com/shihabal3amri/DiPlay/releases
- https://github.com/shihabal3amri/DiPlay/blob/main/docs/INSTALL.md
- https://developer.android.com/tools/adb

As reviewed 29 December 2026: upstream 0.2.23 is a public preview, with package com.shihab.diplay and Android 7.0+ (API 24+) minimum. It targets compatible BYD AHUs and other brands are unsupported. Core wired/wireless CarPlay does not require ADB. Upstream describes experimental authentication identity and non-Apple-certified status; compatibility/continued acceptance is uncertain. Some optional features relate to vehicle integrations, overlays, and ADB. Do NOT enable, retrieve credentials for, alter, or experiment with any of these. Re-check current release, requirements and support scope each time, even when the snapshot above differs.

## Preflight, offline only

- Confirm user wants DiPlay as a separate test; do not automatically download or install while scanning.
- Prefer the official upstream release page and exact user-approved version. Do not use unofficial mirrors, modified APKs, re-signing, credential extraction, authentication workarounds, or source builds with added authentication material.
- Inspect the APK locally using trusted Android SDK tooling (e.g., apksigner verify --print-certs and aapt/apkanalyzer for manifest metadata). Record SHA-256, signer, exact package/version/min SDK, native variants/ABI if applicable, declared permissions and relevant components. A valid signature only validates APK integrity relative to its signer; independently compare with upstream-published trusted identity/hash where available, otherwise mark provenance unverified. If identity does not match an already installed package, do not overwrite or remove it.
- Review official documentation and code relevant to overlays, launcher integration, camera/reversing behavior, ADB, vehicle services and permissions. Do not rely on a manifest alone to prove runtime behavior. Do not copy secrets, private keys or identity material. Do not claim a compatibility or safety guarantee.
- Verify the observed Android/API/ABI against requirements. For the ZX10+ the advertised Android 10 is theoretically above the minimum, but the brand is unsupported and actual performance/compatibility is untested.
- Explicitly flag risk that an Android projection application can obscure or delay camera display despite never sending CAN commands. App installation is a device write.
- Block if the software requests elevated/system/overlay/accessibility/device-admin privileges, remote ADB, vehicle interfaces, root, launcher change, broad permission grants, or any safety-relevant configuration change. Block if a critical uncertainty cannot be resolved. Ordinary user-facing permissions must be evaluated individually and requested normally only for the basic feature in an isolated test, never auto-granted.

## Installation boundary

No agent-executed installation/update/uninstall on a vehicle-connected AHU. If the user wishes to install on their vehicle, provide the official installation documentation and recommend manufacturer/qualified installer confirmation and supervision; do not supply steps that circumvent manufacturer safeguards. Require a separate isolated, disconnected bench unit (no vehicle bus/MCU links) for any agent-assisted ordinary APK installation trial. If isolation or manufacturer approval is not verifiable, stop at an offline assessment.

Only for an explicitly authorized isolated bench test, after the offline gate is passed: show the exact artifact hash, version, permissions, one proposed write operation, target selection, and uncertainty; ask for fresh approval and the rollback plan via supported app management. Do not run any other operation. Use the manufacturer-supported APK installation method. No -g, force reinstall, downgrades, appops, pm grant, settings changes, root, ADB integrations, auto-start or overlay. Do not override errors, restrictions, signature mismatch or installer protection. Do not automate rollback or uninstall on in-vehicle equipment.

Basic wired/wireless projection only; do not enable optional dashboard overlays, HUD, car hotspot automation via ADB, vehicle battery/wheel-speed data, parked-video, or integrations that use private vehicle interfaces. An isolated bench result does not establish in-car camera behavior. Any vehicle-connected validation must be performed by an authorized installer, stationary and per manufacturer instructions; compare camera observations only where safe. Stop at any display takeover/delay, instability or permission escalation.
