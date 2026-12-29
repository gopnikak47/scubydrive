# Verified build — ScubyDrive V7 Bench

Build source commit: [11efccaf](https://github.com/gopnikak47/scubydrive/commit/11efccaf6cbd9345d4872fc68b6611e0859bf40e).
[GitHub Actions run 52515469854](https://github.com/gopnikak47/scubydrive/actions/runs/52515469854): completed successfully, 29 December 2026.

- Deliverable: [ScubyDrive-v0.7.0-bench.apk](../../apk/ScubyDrive-v0.7.0-bench.apk).
- Package `com.scubydrive.bench`, versionCode 3, versionName 0.7.0-bench, compile/target API 29, minimum API 23.
- 37,836 bytes; SHA-256 `8bf1213f6d174b1781c830e7c05a2b174338fcaf43143c0001c64ea640365fed`.
- Source tests: 25 Python mock/offline checks, two Node UI logic suites and pure Java exact-route tests passed in CI.
- Build toolchain: checksum-pinned Google SDK platform 29 rev 5, Build Tools 35.0.0, ECJ 3.39.0. Build succeeded; aapt manifest/badging and apksigner v1/v2/v3 checks passed. No requested permissions or HOME/BOOT receiver/services.
- Fresh ephemeral demo signing certificate, not release signing. The private key is not retained or distributed.
- The artifact ZIP SHA-256 was verified on download and the individual APK hash matched its build record.
- Not installed or executed on an emulator, bench AHU or vehicle. No runtime interaction, projection, camera, hands-free, vehicle safety or performance claim. Only isolated test use, per [bench guide](../../BENCH-V7.md).
