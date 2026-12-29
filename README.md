# ScubyDrive

[Tiếng Việt](README.md) | [English](README.en.md)

Đang phát triển · [MIT](LICENSE) · Universal Android AHU

ScubyDrive kết hợp skill Scooby-Doo cho Codex, Claude Code và các agent tương thích với quy trình tạo launcher Android theo từng màn hình. Không mặc định một hãng xe, hãng AHU hoặc Android 10.

## ScubyDrive V8 Native Bench (`0.8.0-bench`) — Mới nhất

Launcher thế hệ mới được dựng lại **100% bằng native Android Views thuần Java** (không dùng `WebView`, không tái sử dụng giao diện V7 Bench), lấy cảm hứng bố cục, màu sắc Material 3, kiểu chữ và hình nền từ bộ thiết kế ScubyDrive V6 do chủ dự án cung cấp (`ScubyDrive-V6-Full-HD-31jtku.zip`).

- **Package:** `com.scubydrive.launcher` · **Phiên bản:** `0.8.0-bench` (`versionCode 1`)
- **APK đã ký & xác minh:** [ScubyDrive-v0.8.0-bench.apk](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) (`412,217 bytes` / ~403 KB)
- **SHA-256:** `e2cdcdc16e530d3a2f66442ace75d393b6f0b9e996bb36176e04061606f20a87`
- **Báo cáo xác minh chi tiết:** [launcher-v8/verification/BUILD.md](launcher-v8/verification/BUILD.md) · [signature.txt](launcher-v8/verification/signature.txt) · [permissions.txt](launcher-v8/verification/permissions.txt) · [manifest.txt](launcher-v8/verification/manifest.txt)
- **Cấu hình động từ `launcher-plan.json`:** `scripts/configure_launcher_v8.py` sinh `PlanConfig.java` và `AndroidManifest.xml` (không hard-code Android 10 hay dòng xe). Fixture mặc định là **synthetic** (`launcher-v8/fixtures/synthetic_plan_api29_2000x1200.json`), không phải dữ liệu quét AHU thật.
- **Tương thích Android & ABI:** `minSdk 21` (Android 5.0), `targetSdk` cấu hình theo plan (`29` ở bản bench fixture), `compileSdk 34` (Android 14). Không chứa thư viện native `.so` → tương thích universal (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`).
- **Quyền & thành phần nền:** **0 quyền `uses-permission`**, không `HOME` category, không `BOOT_COMPLETED`, không `receiver`/`service`/`provider`, không overlay, không CAN/OBD/MCU/ECU/OEM camera API.

### Ảnh chụp thật từ Android 10 Emulator (APK `0.8.0-bench`)

Tất cả ảnh dưới đây được chụp trực tiếp bằng `adb exec-out screencap -p` từ APK thật trên emulator Android 10 (API 29, `x86_64`, không phải mockup):

| Trang chủ (Dẫn đường · Tối) | Trang chủ (Nghe nhạc) | Trang chủ (Sáng) |
| --- | --- | --- |
| ![Home Navigation Dark](docs/screenshots/v8-emulator/01-home-nav.png) | ![Home Media Dark](docs/screenshots/v8-emulator/02-home-media.png) | ![Home Navigation Light](docs/screenshots/v8-emulator/15-home-light.png) |

| Lưới ứng dụng (4×2) | Trình phát nhạc | Chọn hình nền |
| --- | --- | --- |
| ![App Drawer](docs/screenshots/v8-emulator/04-app-drawer.png) | ![Audio Player](docs/screenshots/v8-emulator/06-audio-player.png) | ![Wallpaper Picker](docs/screenshots/v8-emulator/13-wallpaper-picker.png) |

| Kết nối điện thoại | Áp suất lốp (Chỉ đọc) | Cài đặt |
| --- | --- | --- |
| ![Phone Connection](docs/screenshots/v8-emulator/09-phone-connection.png) | ![TPMS Read-only](docs/screenshots/v8-emulator/11-tpms.png) | ![Settings](docs/screenshots/v8-emulator/12-settings.png) |

| Responsive `1280×720 @ 160 dpi` | Responsive `1024×600 @ 160 dpi` |
| --- | --- |
| ![Responsive 1280x720](docs/screenshots/v8-emulator/17-responsive-1280x720.png) | ![Responsive 1024x600](docs/screenshots/v8-emulator/18-responsive-1024x600.png) |

Xem toàn bộ 18 ảnh (gồm Tối giản, Dẫn đường, Nguồn nhạc, Điện thoại, Bluetooth, Trình sửa bố cục và kiểm tra chạm thực tế `16-touch-tap-apps.png`) tại [docs/screenshots/v8-emulator/](docs/screenshots/v8-emulator/).

### Build & Kiểm thử offline

```bash
# Build V8 APK từ fixture synthetic mặc định (API 29, 2000x1200@240dpi)
bash launcher-v8/build.sh

# Hoặc build từ launcher-plan.json riêng sinh bởi scripts/plan_launcher.py
bash launcher-v8/build.sh --plan /path/to/launcher-plan.json

# Chạy toàn bộ test offline (43 Python tests + 2 Node suites + 2 Java suites)
python3 -m unittest discover -s tests -v
node launcher/test-state.cjs
node launcher/test-bench.cjs
javac -d /tmp/bench-route-test launcher/src/main/java/com/scubydrive/demo/BenchRoute.java launcher/tests/BenchRouteTest.java
java -cp /tmp/bench-route-test com.scubydrive.demo.BenchRouteTest
javac -d /tmp/v8-core-test launcher-v8/src/main/java/com/scubydrive/launcher/model/*.java launcher-v8/tests/LauncherCoreTest.java
java -cp /tmp/v8-core-test com.scubydrive.launcher.LauncherCoreTest
```

### Số đo khởi động app trên Emulator (tách biệt khỏi OS boot)

- Môi trường: Android Emulator `37.3.10.0`, API 29 (`x86_64`), **giả lập CPU bằng phần mềm TCG (`-accel off`, VM không có `/dev/kvm`)**, SwiftShader GLES, 2048 MB RAM.
- Cold app startup (`am start -S -W`): `first_frame_ms=4921 ms`, `TotalTime=11218 ms`, `Displayed=+14s893ms`, **0 crash**.
- Số đo trên là thời gian mở ứng dụng trong giả lập phần mềm chậm — **không phải** tốc độ trên đầu xe AHU thật và **không phải** thời gian cold boot Android/OEM camera.

### Tính năng thật & Giới hạn đã biết

| Hạng mục | Trạng thái trên V8 Bench |
| --- | --- |
| Home (3 bố cục), App Drawer (4×2 + sắp xếp), Settings, Wallpaper Picker (3 ảnh gốc), Home Editor, Day/Night, cỡ chữ | Đã triển khai bằng native Views & kiểm thử trên emulator |
| Điều hướng Bản đồ | Sơ đồ `Canvas` gốc + mở ứng dụng bản đồ chính thức qua intent công khai (`Maps` / `geo:`) |
| Âm thanh | Phím điều khiển `AudioManager` chuẩn + mở `YouTube Music` (audio-first), `Spotify`, `CATEGORY_APP_MUSIC` |
| Điện thoại & Bluetooth | Mở `ACTION_DIAL` & `ACTION_BLUETOOTH_SETTINGS`; không đọc danh bạ/lịch sử gọi; trạng thái HFP nền ghi rõ *chưa xác minh* |
| Android Auto / Apple CarPlay | Kiểm tra gói Android Auto chính thức; CarPlay luôn hiển thị *Chưa hỗ trợ · Cần OEM* |
| PiP hệ thống | Kiểm tra `API >= 26` + `FEATURE_PICTURE_IN_PICTURE`; gọi API thật, không giả lập overlay |
| TPMS (Áp suất lốp) | Chỉ đọc, hiển thị `—` / *Chưa có dữ liệu* (chưa có API công khai xác minh) |
| Chữ ký APK | Khóa demo tạm thời (`CN=ScubyDrive V8 Bench Demo`), không dùng cho phát hành production |
| Nguồn tham chiếu thiết kế | Dùng bộ ảnh V6 export chủ dự án upload do link Google Stitch yêu cầu đăng nhập tài khoản Google |

## Quy trình universal

```mermaid
flowchart LR
    A[Chuẩn bị ADB đã cấp quyền] --> B[Quét nhanh chỉ đọc]
    B --> C[Lưu hồ sơ và ngắt ADB]
    C --> D[Phân tích và tối ưu offline]
    D --> E[Sinh PlanConfig và Manifest]
    E --> F[Build và xác minh APK độc lập]
```

```bash
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary --output ahu-scan.json
python3 scripts/plan_launcher.py ahu-scan.json --output launcher-plan.json
bash launcher-v8/build.sh --plan launcher-plan.json
```

[Scanner](SCANNER.md) · [Quy trình build universal](references/universal-build.md) · [Bàn giao Google Antigravity](docs/ANTIGRAVITY-HANDOFF.md) · [Hướng dẫn V8](launcher-v8/README.md)

## Hiện vật lịch sử (V7 Bench & V6 Mockup)

- **V7 Bench (`0.7.0-bench`, lịch sử — giữ nguyên không ghi đè):** [Tải ScubyDrive-v0.7.0-bench.apk](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Build V7](launcher/verification/v7-bench/BUILD.md) · [Test emulator API 29](https://github.com/gopnikak47/scubydrive/actions/runs/52516370225). Package `com.scubydrive.bench` (WebView).
- **V6 Concept & Mockups (lịch sử):** ![ScubyDrive V6 concept](docs/sneak-peek/01-app-intro.jpg) — [Bộ màn hình Stitch](docs/screens/) · [Glass variants](docs/glass/) · [Ghi chú ảnh](docs/IMAGE-NOTES.md). Đây là ảnh thiết kế lịch sử, không phải screenshot APK V8.
- [Hồ sơ mẫu Honda City 2018/Zestech ZX10+](profiles/honda-city-2018-zx10plus.json) (mục tiêu tham khảo lịch sử, chưa kiểm chứng phần cứng).

## Cấu trúc

- `launcher-v8/` — mã nguồn native Android V8, fixtures synthetic, tests, APK đã ký & báo cáo xác minh.
- `scripts/configure_launcher_v8.py` — cầu nối cấu hình `launcher-plan.json` → `PlanConfig.java` & `AndroidManifest.xml`.
- `docs/screenshots/v8-emulator/` — 18 screenshot thật từ emulator Android 10.
- `launcher/` — mã nguồn và APK Bench lịch sử (V6/V7).
- `SKILL.md`, `scripts/quick_scan.py`, `scripts/plan_launcher.py`, `tests/`, `references/` — quy trình universal và kiểm thử ngoại tuyến.

## An toàn, phạm vi và giấy phép

Không CAN/CAN FD, LIN, ECU, MCU, OBD, firmware, root, private APIs, dịch vụ OEM, camera, quyền hệ thống, daemon, tự khởi động hoặc đổi launcher mặc định. Không tự cài APK lên AHU nối xe. Android API tương thích không chứng minh camera 360, TPMS, Bluetooth, DiPlay hoặc phần cứng tương thích; cần quy trình đánh giá độc lập và nhà sản xuất/installer có thẩm quyền. Không bật video cho lái xe hay bypass cơ chế an toàn.

Mã nguồn gốc: [MIT](LICENSE). Ý tưởng và định hướng: [@gopnikak47](https://github.com/gopnikak47); hỗ trợ code, tài liệu, thiết kế: Chiikawa, Google Stitch và Antigravity. [Open Headunit](https://github.com/andreknieriem/open-headunit) và [DiPlay](https://github.com/shihabal3amri/DiPlay) là tham chiếu (AGPL-3.0/GPL-3.0), không được nhúng vào APK. [Third-party notices](THIRD_PARTY_NOTICES.md).

Không commit hồ sơ AHU thật, serial, inventory ứng dụng, khóa ký hoặc dữ liệu cá nhân. Xem [Issues](https://github.com/gopnikak47/scubydrive/issues) để đóng góp.
