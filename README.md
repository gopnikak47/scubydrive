# ScubyDrive

[Tiếng Việt](README.md) | [English](README.en.md)

Đang phát triển · [MIT](LICENSE) · Universal Android AHU

ScubyDrive kết hợp skill Scooby-Doo cho Codex, Claude Code và các agent tương thích với quy trình tạo launcher Android theo từng màn hình. Không mặc định một hãng xe, hãng AHU hoặc Android 10.

## Quy trình universal

```mermaid
flowchart LR
    A[Chuẩn bị ADB đã cấp quyền] --> B[Quét nhanh chỉ đọc]
    B --> C[Lưu hồ sơ và ngắt ADB]
    C --> D[Phân tích và tối ưu offline]
    D --> E[Code UI theo thiết bị]
    E --> F[Build và xác minh APK độc lập]
```

- Quét nhanh: mặc định 10 giây ngân sách ADB trên máy tính, tối đa 15 giây; một lần kiểm tra danh sách thiết bị và một phiên shell gộp. Không retry, không polling, không CAN/MCU. Lưu phần dữ liệu hoàn chỉnh nếu timeout/lỗi.
- Thiết bị có thể được ngắt kết nối và tắt theo cách thông thường khi an toàn ngay sau quét. Không cần duy trì xe để AI phân tích, thiết kế hay build.
- Tối ưu offline: dùng SDK/API, ABI, RAM, màn hình và mật độ đã đọc; chọn bố cục, tài nguyên và chiến lược startup. Không thay đổi hệ thống OEM.
- Code và build: agent dựng UI mới theo Stitch hoặc thiết kế được người dùng cung cấp, theo profile. Build APK standalone, xác minh manifest/chữ ký/hash và thử emulator phù hợp. Không cài APK lên AHU đang nối xe.

## Cài và sử dụng skill

Clone repository hoặc tải mã nguồn. Cài thư mục chứa [SKILL.md](SKILL.md) với tên skill scooby-doo trong Codex/Claude Code theo [INSTALLATION.md](INSTALLATION.md). Skill không tự cấp quyền, kết nối ADB, đổi Home hay cài APK.

Chuẩn bị Python 3.9+, Android Platform Tools và thư mục lưu hồ sơ riêng trên máy tính. Chỉ quét khi đã được chủ thiết bị cho phép, thiết bị đã kết nối ADB từ trước và xe dừng an toàn. Không nhập cờ xác nhận nếu chưa có xác nhận thực tế.

```bash
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary --output ahu-scan.json
```

Sau khi quét thông báo kết thúc, ngắt ADB. Tất cả bước sau không cần xe:

```bash
python3 scripts/plan_launcher.py ahu-scan.json --output launcher-plan.json
python3 -m unittest discover -s tests -v
```

Tệp launcher-plan.json chỉ định API, layout, tier tài nguyên và tính năng chưa xác minh. Thiếu hoặc mâu thuẫn dữ liệu thiết yếu thì dừng build theo thiết bị, không đoán. Ngân sách 10/15 giây không bao gồm Android khởi động, cấp quyền, chuẩn bị máy tính; chưa đo trên AHU thật và không đảm bảo firmware dừng tác vụ từ xa đúng hạn. Không tự quét lại.

[Scanner](SCANNER.md) · [Quy trình build universal](references/universal-build.md) · [Bàn giao Google Antigravity](docs/ANTIGRAVITY-HANDOFF.md)

## Tình trạng hiện tại

| Thành phần | Trạng thái |
| --- | --- |
| Quick Scan | Mã nguồn + kiểm thử tổng hợp ngoại tuyến; chưa đo tốc độ trên xe thật |
| Offline optimizer | Sinh kế hoạch theo API/màn hình/RAM/ABI, không ADB |
| Giao diện launcher mới | Bàn giao Antigravity/Stitch để triển khai, chưa có APK mới |
| V7 Bench | APK lịch sử đã build/ký và chạy trên emulator Android 10 |
| Camera 360, TPMS, OEM hands-free, projection, PiP thật | Chưa kiểm chứng trên AHU; không giả lập status thật |

## V7 Bench — bản lịch sử, không phải UI universal mới

[Tải ScubyDrive-v0.7.0-bench.apk](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Build V7](launcher/verification/v7-bench/BUILD.md) · [Test emulator API 29](https://github.com/gopnikak47/scubydrive/actions/runs/52516370225)

Package com.scubydrive.bench, target API 29. Bản này chỉ là app độc lập thử nghiệm; không thay Home OEM. Bản Android 10 của Honda City 2018/Zestech ZX10+ là mục tiêu lịch sử, không phải cấu hình đã kiểm chứng của mọi AHU. [Boot Diagnostics](references/boot-performance.md) phân biệt boot Android/resume với startup app và chỉ hướng dẫn đo trên thiết bị cô lập. [Hồ sơ mẫu](profiles/honda-city-2018-zx10plus.json).

## Thiết kế V6 — mockup lịch sử

![ScubyDrive V6 concept](docs/sneak-peek/01-app-intro.jpg)

[Xem bộ màn hình Stitch](docs/screens/) · [Glass variants](docs/glass/) · [Ghi chú ảnh](docs/IMAGE-NOTES.md). Đây là ảnh thiết kế, không phải screenshot APK mới. Giao diện thế hệ tiếp theo sẽ được dựng lại từ Stitch và xác minh bằng ảnh chụp emulator thật.

## Cấu trúc

- SKILL.md — workflow universal và giới hạn an toàn.
- scripts/quick_scan.py — quét Android nhanh, chỉ đọc.
- scripts/plan_launcher.py — cấu hình và tối ưu offline.
- tests/ — kiểm thử synthetic (không cần ADB thật).
- references/ — thông tin build, camera, Bluetooth, projection và thiết bị mẫu.
- launcher/ — mã nguồn và APK Bench lịch sử (V6/V7).
- docs/ANTIGRAVITY-HANDOFF.md — yêu cầu xây UI mới, build, test và cập nhật README.
- docs/ — mockup lịch sử.

## An toàn, phạm vi và giấy phép

Không CAN/CAN FD, LIN, ECU, MCU, OBD, firmware, root, private APIs, dịch vụ OEM, camera, quyền hệ thống, daemon, tự khởi động hoặc đổi launcher mặc định. Không tự cài APK lên AHU nối xe. Android API tương thích không chứng minh camera 360, TPMS, Bluetooth, DiPlay hoặc phần cứng tương thích; cần quy trình đánh giá độc lập và nhà sản xuất/installer có thẩm quyền. Không bật video cho lái xe hay bypass cơ chế an toàn. Mọi APK mới chỉ dành cho emulator/bench cô lập cho đến khi có xác minh thích hợp.

Mã nguồn gốc: [MIT](LICENSE). Ý tưởng và định hướng: [@gopnikak47](https://github.com/gopnikak47); hỗ trợ code, tài liệu, thiết kế: Chiikawa và Google Stitch. [Open Headunit](https://github.com/andreknieriem/open-headunit) và [DiPlay](https://github.com/shihabal3amri/DiPlay) là tham chiếu (AGPL-3.0/GPL-3.0), không được nhúng vào APK hiện tại. Tôn trọng giấy phép gốc; không dùng nhạc, artwork, nhãn hiệu hoặc tài sản giao diện bên thứ ba khi chưa có quyền. [Third-party notices](THIRD_PARTY_NOTICES.md).

Không commit hồ sơ AHU thật, serial, inventory ứng dụng, khóa ký hoặc dữ liệu cá nhân. Xem [Issues](https://github.com/gopnikak47/scubydrive/issues) để đóng góp.
