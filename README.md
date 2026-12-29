# ScubyDrive

**Currently in development** · MIT licensed source · Android 10 target

*Your car. Your dashboard. Your way.*

A Vietnamese-first Android head-unit project that brings two things together: a read-only diagnostic agent skill and a lightweight automotive launcher concept. The skill helps you collect evidence about what the Android layer reports; the launcher provides one place for navigation, audio, hands-free phone, and supported app shortcuts.

> **V6 sneak peek — development preview.** Designed for Android 10 (API 29) and a 2000 × 1200, 5:3 landscape display, initially using the Zestech ZX10+ as the design target. Not a production release or safety certification.

## Sneak peek

![ScubyDrive V6](docs/sneak-peek/01-app-intro.jpg)

The images are design mockups, not screenshots from a running APK on an actual vehicle. The design frames render at 2000 × 1200. This gallery uses native-resolution captures cropped to 1980 × 1188 (still exceeds Full HD) to exclude the browser pointer; no upscaling. [All 16 screens](docs/screens/) · [Glass variants](docs/glass/). Native Stitch ZIP export was unavailable, so these previews are captured from the original rendered image assets. The Android demo’s complete independent source is included under `launcher/src/`.

| Navigation | Now playing |
| --- | --- |
| ![Navigation](docs/sneak-peek/02-app-intro.jpg) | ![Music](docs/sneak-peek/03-app-intro.jpg) |
| Phone & connectivity | Personalization |
| ![Connectivity](docs/sneak-peek/04-app-intro.jpg) | ![Personalization](docs/sneak-peek/05-app-intro.jpg) |
| Apps | Information |
| ![Apps](docs/sneak-peek/06-app-intro.jpg) | ![Information](docs/sneak-peek/07-app-intro.jpg) |

## One project, two connected components

```mermaid
flowchart LR
    A[Install ScubyDrive skill] --> B[Read-only Android device audit]
    B --> C[Review supported apps and capability limits]
    A --> D[Launcher demo included in the skill package]
    D --> E[Offline UI / simulator]
    C --> F[Future capability adapter, only after verification]
    E --> F
```

- **Skill:** reports observed Android-level properties and distinguishes unknowns from verified evidence. It does not change the head unit.
- **Launcher:** Vietnamese UI with switchable driving/parked demonstration modes, media player with simulated Spotify/YouTube Music source choices, connection screen, app drawer, wallpaper and widgets. Hardware integration is intentionally deferred.
- **Driving vs parked:** the driving view emphasizes quick actions and legibility. Pairing, wallpaper and layout changes belong in the parked view. The demo mode is simulated and never inferred from vehicle data.
- **Static Glass:** optional translucent edges and restrained highlights, not dynamic blur. No real-time shader or native Liquid Glass API is required.

## Design goals

- One glance, one clear next action.
- Realistic mockups without implying live vehicle readings or an active phone connection.
- Responsive high-contrast controls and compact typography on a 5:3 display.
- Android 10 first. Preserve the original reverse/360 camera priority and existing vehicle protections.

## Usage and safety

See [Installation and scanner guide](INSTALLATION.md) for the full workflow. Install or copy the complete skill directory into a compatible agent skill workspace following that agent's skill-installation instructions. The included `SKILL.md` describes the authorized read-only workflow and exposes the launcher demo alongside it. Installing this skill does **not** install software on a connected head unit.

The bundled [APK demo](launcher/apk/ScubyDrive-v0.6.0-demo.apk) is accompanied by [source and build instructions](launcher/README.md). It was compiled for API 29, signed with a demo certificate, and declares no permissions. The APK is a standalone visual prototype inspired by the Stitch design; Spotify/YouTube Music are simulated choices, not live integrations; it is not a pixel-identical, hardware-connected implementation.

Run the launcher demo in an Android emulator or on a disconnected, isolated Android test device. Never set it as the default vehicle launcher, override an OEM camera, change vehicle-linked settings, or install the APK on an in-vehicle AHU without a manufacturer-supported procedure and separate authorization. A demo appearance alone is not evidence that a vehicle integration is safe.

## Credits and boundaries

- Product concept, direction, and feedback: [@gopnikak47](https://github.com/gopnikak47).
- UI design, documentation, and implementation support: Chiikawa (AI assistant), with Google Stitch used for the V6 visual concepts.
- Android tooling: Android SDK, Android Build Tools and Eclipse Compiler for Java (build dependencies, not bundled).
- Thanks to the open-source Android and media ecosystem for the documented APIs and tooling.

- Visuals: original ScubyDrive concept developed in Google Stitch.
- Map: user-provided Google Maps reference shown in mockups only, not a live map integration. Google Maps, Android Auto, Apple CarPlay and Bluetooth names are used for descriptive compatibility context; no affiliation or endorsement implied.
- Music example: [Entropy — Beach Bunny](https://beachbunny.bandcamp.com/track/entropy), from *Emotional Creature* (2022). The visual sneak peek may show the official album cover from the [artist’s release page](https://beachbunny.bandcamp.com/album/emotional-creature) solely as a player-design reference. The APK includes only original illustrative placeholder artwork and schematic map; no standalone album cover, song recording or lyrics are distributed as part of the APK.
- This is an early design/development preview. Original project software is available under the [MIT License](LICENSE) ([OSI reference](https://opensource.org/license/mit)). Third-party marks and source imagery retain their respective rights and are not licensed under MIT; see [Third-party notices](THIRD_PARTY_NOTICES.md).

---

## Tiếng Việt

ScubyDrive hướng đến một giao diện ô tô vừa đủ thông tin, thao tác rõ ràng và dễ cá nhân hóa. Cài một skill để dùng quy trình kiểm tra Android chỉ đọc và truy cập bản launcher thử nghiệm đi kèm. Đây là bản phát triển, chưa xác nhận tương thích phần cứng xe thật.
