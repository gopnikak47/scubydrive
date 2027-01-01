# ScubyDrive

**Một màn hình Android trên ô tô, được thiết kế theo chính thiết bị của bạn.**

Tiếng Việt · [English](README.en.md)  
`Currently in development` · `V8 Native Bench` · [MIT License](LICENSE)

[**Tải APK V8**](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) · [Cài skill](INSTALLATION.md) · [Mã nguồn Android](launcher-v8/) · [Kết quả kiểm thử](#kiểm-thử-và-bằng-chứng)

![ScubyDrive V8 trên emulator Android 10](docs/screenshots/v8-emulator/01-home-nav.png)

*Ảnh chụp thật từ emulator Android 10, 2000 × 1200 px, của một bản V8 trước. Không phải ảnh APK mới nhất hay ảnh chụp trên xe; bản đồ là hình minh họa.*

## Vì sao có ScubyDrive?

Màn hình Android lắp thêm trên ô tô (Android head unit, AHU) rất đa dạng: cùng một tên phiên bản Android nhưng có thể khác API, RAM, độ phân giải và các ứng dụng tích hợp. Một launcher cũng không thể giải quyết mọi loại màn hình bằng một cấu hình duy nhất.

ScubyDrive kết hợp hai phần trong một dự án mã nguồn mở:

- **Scooby-Doo skill** cho Codex, Claude Code và các agent tương thích: quét cấu hình Android thực tế trong phạm vi chỉ đọc, lập kế hoạch tối ưu, rồi build APK riêng cho thiết bị.
- **ScubyDrive Launcher V8**: giao diện Android native, tập trung vào những gì người dùng cần trên một màn hình ô tô: dẫn đường, nhạc, điện thoại, kết nối và truy cập ứng dụng thuận tiện.

Mục tiêu là giảm sự rườm rà, dùng tài nguyên hợp lý và thích ứng với thiết bị sẵn có, chứ không sửa firmware hay thay thế các hệ thống an toàn của xe.

> **Cột mốc ngày 30/12/2026:** một bản build từ mã nguồn V8 đã chạy trên đầu Android 9, 1024 × 600 của chủ dự án. Apple CarPlay và Android Auto đã được thử qua hai ứng dụng nhận riêng; sau tối ưu, chủ dự án báo cả hai hoạt động tốt. Đây là kiểm thử trên một thiết bị, không phải chứng nhận tương thích toàn bộ xe hay an toàn khi lái.

## Những gì ScubyDrive V8 làm được

V8 sử dụng Java và Android Views thuần native, không WebView hay thư viện native `.so`. Giao diện lấy cảm hứng từ V6 và Material 3, dùng Google Sans, Material Symbols Rounded, hình nền gốc và bố cục thích ứng với màn hình ngắn.

| Tính năng | Cách hoạt động và giới hạn |
| --- | --- |
| Trang chủ | Ba bố cục ưu tiên dẫn đường, âm thanh hoặc tối giản; chỉnh lưới ứng dụng, cỡ chữ, hình nền và giao diện sáng/tối. Có thể được chủ thiết bị chọn làm Home, không tự đặt mặc định. |
| Dẫn đường | Mở Google Maps hoặc Vietmap Live đã cài trên thiết bị. Hình bản đồ trên Home là minh họa gốc, không phải bản đồ/GPS trực tiếp của ScubyDrive. |
| Âm nhạc | Điều khiển trình phát tương thích qua Android; mở Spotify hoặc YouTube Music đã cài. Tên bài, nghệ sĩ và ảnh bìa lấy từ phiên phát đang hoạt động nếu có quyền đọc thông báo và trình phát cung cấp. Không có hệ thống streaming riêng. |
| Apple CarPlay / Android Auto | Mở **DiPlay** và **Open Headunit** cài riêng. Có cơ chế kết thúc phiên đang dùng trước khi chuyển sang ứng dụng còn lại; chuyển CarPlay sang Android Auto cần quyền đọc thông báo. Có lựa chọn điện thoại khi nhiều máy Android được kết nối. **Khi mở xe**, ScubyDrive tự vào CarPlay hoặc Android Auto một lần khi điện thoại đã nối Bluetooth; chọn ưu tiên hoặc tắt trong Cài đặt. |
| Bluetooth và điện thoại | Hiện tên điện thoại, danh sách thiết bị đã ghép và chức năng tìm/thêm/kết nối/xóa thiết bị trên đơn vị tương thích. Thanh cuộc gọi trong launcher hỗ trợ điều khiển với quyền thích hợp; HFP và các trường hợp ngoài launcher chưa được kiểm thử đầy đủ. |
| TPMS | Đọc giá trị áp suất bốn bánh từ dữ liệu log mới, hợp lệ của ứng dụng TPMS tương thích (`com.syt.tmps`) khi được cấp quyền; nếu chưa có dữ liệu thì báo chưa có, không điền số giả. Ứng dụng TPMS được gọi chạy ngầm, không cần mở màn hình. Không đọc trực tiếp cảm biến hay bus của xe. |
| PiP | Gọi API cửa sổ thu nhỏ của Android nếu thiết bị hỗ trợ. Không giả lập PiP bằng overlay. |
| Tùy chỉnh theo máy | Bố cục theo dp, vùng chạm ưu tiên từ 48dp, cuộn khi chiều cao không đủ và tải hình nền giảm kích thước theo RAM. |

ScubyDrive không tự triển khai giao thức chiếu màn hình, không nhúng DiPlay hay Open Headunit. Người dùng cài riêng ứng dụng và phần cứng tương thích theo hướng dẫn của từng dự án. Khả năng đọc dễ và thao tác thuận tiện khi xe đỗ là mục tiêu thiết kế; chưa xác minh giao diện trong tình huống đang lái.

## Kiểm thử và bằng chứng

### Đã thử trên một màn hình xe thật

Kết quả do chủ dự án ghi nhận ngày **30/12/2026** tại một đầu Android **9 (API 28), 1024 × 600**. Bản thử cùng mã nguồn V8 có bổ sung logo Apple CarPlay và Android Auto.

| Hạng mục | Kết quả ghi nhận |
| --- | --- |
| Cài, mở và chủ thiết bị chọn ScubyDrive làm Home | Đạt; không ghi nhận crash |
| Home, Ứng dụng, Cài đặt ở 1024 × 600 | Hiển thị đúng |
| Dữ liệu áp suất bốn bánh | Khớp với ứng dụng TPMS trên máy |
| CarPlay không dây (DiPlay) | Kết nối và chiếu được |
| Android Auto không dây (Open Headunit) | Chiếu được; chủ dự án báo hoạt động tốt sau tối ưu |
| Chuyển qua lại CarPlay ↔ Android Auto | Đạt cả hai chiều, kết thúc bên này trước khi mở bên kia |
| Bluetooth | Hiện tên điện thoại đang kết nối và danh sách đã ghép |
| Nhạc | Hiện tên bài và nghệ sĩ; nhạc phát từ điện thoại không bị xe tự tạm dừng, chủ dự án báo đã nghe ổn với iPhone |
| Tắt rồi bật máy | Vào Home đã chọn rồi tự vào CarPlay; chủ dự án báo chạy ổn |
| Camera 360 | Nút trên Home mở đúng màn hình camera gốc; chủ dự án báo chạy ổn |
| Cuộc gọi ngay trong ScubyDrive | Hiện số máy và nút Kết thúc trong cuộc gọi thật |

Lần thử trước tối ưu ghi nhận CarPlay đôi lúc bị giật, và Android Auto ngắt quãng khi truyền dữ liệu ADB qua Wi-Fi yếu. Chủ dự án báo cả hai hoạt động tốt sau tối ưu; chưa có đo độ trễ, độ ổn định dài hạn hay đối chiếu nhiều thiết bị. Nếu cần kiểm tra thêm, ngắt ADB qua Wi-Fi và kiểm tra trong điều kiện xe đỗ, không thay đổi kết nối khi lái.

**Những phần chưa có kết quả trên xe đủ để xác nhận:** âm thanh chỉ qua Bluetooth (thử nhạc có âm thanh qua Android Auto), ghép thiết bị mới, cuộc gọi hiện trên ứng dụng khác và nút Nghe/Từ chối, camera lùi/360 và xi nhan trong cuộc gọi hoặc phiên chiếu, độ trễ khởi động/camera và sử dụng trong lúc lái. Khung cuộc gọi và danh sách Bluetooth đã được thử trên emulator với ứng dụng/dữ liệu giả lập.

### Phân biệt các bản và mức xác minh

| Bằng chứng | Phạm vi |
| --- | --- |
| [APK hiện tải được](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) | Không chèn logo của hai nền tảng. Cài mới và mở trên emulator Android 16 (1024 × 672), chưa cấp quyền; Home, Apps, Bluetooth, Settings và trình phát mở được. **Chính file này chưa có kết quả cài trên xe.** |
| Bản chạy trên xe thật | Cùng mã nguồn, có bổ sung logo riêng; các kết quả phần trên là do chủ dự án ghi nhận trên một máy Android 9. |
| [Ảnh Home ở đầu README](docs/screenshots/v8-emulator/01-home-nav.png) | Ảnh emulator Android 10 (2000 × 1200), bản V8 cũ `ccee1ebc…`. |
| [GitHub Actions](https://github.com/gopnikak47/scubydrive/actions/runs/53112748258) | Đạt test, build/xác minh APK và tải artifact cho mã nguồn tại [98cfca0](https://github.com/gopnikak47/scubydrive/commit/98cfca0dd9f7cfef406cee7fbd7ff387e664fe93); không chạy trên xe. |

[Báo cáo build](launcher-v8/verification/BUILD.md) ghi 47 Python tests, 2 bộ Node tests và 2 bộ Java tests đạt. Robolectric đã kiểm tra 14 màn hình và ba bố cục Home trên các bản cũ (API 28/29/36, gồm 800 × 480, 1024 × 600 và các kích thước khác); không phải kết quả chạy lại chính APK hiện tại. Các số đo startup trên giả lập CPU phần mềm cũng không đại diện thời gian khởi động Android/camera của xe thật.

## Tải và dùng thử

### APK native V8

| Thông tin | Giá trị |
| --- | --- |
| File | [ScubyDrive-v0.8.0-bench.apk](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) |
| Package | `com.scubydrive.launcher` |
| Version | `0.8.0-bench` (versionCode 1) |
| SDK | Min 28 (Android 9), target 29, compile 36 |
| Kích thước | 786.135 byte (~768 KiB) |
| Quyền / thư viện native | 7 quyền khai báo; 0 thư viện `.so`; không có quyền Internet |
| Chữ ký | APK Signature Scheme v3, khóa demo phát triển |

```text
SHA-256: 939f29bdc37f0007fa3b51e332a07d2f1b67ea80f38d3df57ee3af2f4a0935e6
```

[Kiểm tra checksum](launcher-v8/verification/SHA256SUMS.txt) · [Manifest](launcher-v8/verification/manifest.txt) · [Chữ ký](launcher-v8/verification/signature.txt)

Ưu tiên thử trên emulator Android 9 trở lên hoặc thiết bị bench cô lập. Tệp hiện tại là bản phát triển, **không phải bản phát hành production**. Bản V8 cũ có thể dùng khóa ký khác nên không cập nhật đè được; không tự gỡ ứng dụng đang hoạt động trên xe. Chủ thiết bị có thể chọn ScubyDrive làm Home nếu phù hợp, còn launcher gốc và cơ chế an toàn cần được giữ nguyên.

## Cài skill và tạo APK theo cấu hình thật

```mermaid
flowchart LR
    A["Quét chỉ đọc · 10–15 giây"] --> B["Lưu hồ sơ · ngắt ADB"]
    B --> C["Lập kế hoạch offline"]
    C --> D["Build native APK"]
    D --> E["Xác minh trên bench/emulator"]
```

### 1. Chuẩn bị

Clone repository; giữ nguyên thư mục chứa `SKILL.md`, `scripts/`, `references/` và `launcher-v8/`. Đặt toàn bộ vào thư mục skill của agent với tên `scooby-doo`, theo [INSTALLATION.md](INSTALLATION.md). Cài skill không cài ứng dụng Android.

Cần Python 3.9+, Android SDK Platform Tools, JDK 17/21 và Android SDK. Build script tự tìm Build Tools 35.0.0, 34.0.0 hoặc 33.0.2 theo thứ tự; có thể chỉ định thư mục công cụ bằng `ANDROID_BUILD_TOOLS` và file `android.jar` bằng `ANDROID_JAR`. Platform cần đáp ứng ít nhất `max(targetSdk, 30)`. APK đóng sẵn được build với JDK 21, Build Tools và Platform 36.

### 2. Quét nhanh, rồi ngắt ADB

Chỉ khi chủ thiết bị xác nhận đúng máy đã cấp quyền ADB, xe dừng an toàn và đồng ý quét:

```bash
mkdir -p "$HOME/scubydrive-private"
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary \
  --output "$HOME/scubydrive-private/ahu-scan.json"
# Ngắt ADB ngay khi có kết quả, kể cả kết quả một phần.
python3 scripts/plan_launcher.py "$HOME/scubydrive-private/ahu-scan.json" \
  --output "$HOME/scubydrive-private/launcher-plan.json"
bash launcher-v8/build.sh --plan "$HOME/scubydrive-private/launcher-plan.json"
```

Thời hạn ADB trên máy chủ mặc định 10 giây, tối đa 15 giây, không tự thử lại. Không cần giữ xe bật để lập kế hoạch, tải công cụ hay build. Đây không phải cam kết tổng thời gian cấp nguồn hoặc thời gian chạy firmware. Bộ lập kế hoạch hỗ trợ phân tích từ API 21; V8 yêu cầu Android 9/API 28+. Thiếu bằng chứng SDK/màn hình thì dừng build theo máy thay vì đoán.

Nếu chỉ muốn build thử bằng hồ sơ giả lập API 29:

```bash
bash launcher-v8/build.sh
```

APK, checksum, manifest, danh sách quyền và báo cáo chữ ký xuất tại `launcher-v8/build/`. Xem [SCANNER.md](SCANNER.md), [quy trình build](references/universal-build.md), [SKILL.md](SKILL.md) và [hướng dẫn V8](launcher-v8/README.md).

Logo Apple CarPlay và Android Auto không có trong repository. Bản build dùng biểu tượng trung tính nếu không có ảnh PNG được phép sử dụng ở `launcher-v8/src/main/assets/brand/carplay.png` và `android_auto.png`. Không phân phối tài sản nhãn hiệu khi chưa có quyền phù hợp.

### 3. Quyền tùy chọn và các ứng dụng riêng

Chủ thiết bị tự quyết định quyền nào cần bật, theo quy trình phù hợp trên thiết bị bench hoặc dưới hướng dẫn của nhà sản xuất/đơn vị lắp đặt. Không cần cấp mọi quyền cùng lúc để dùng giao diện cơ bản.

| Quyền / dịch vụ | Mục đích |
| --- | --- |
| `READ_LOGS` | Đọc giá trị TPMS từ ứng dụng tương thích; quyền mạnh, chỉ cấp nếu cần. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE_LOCATION` | Danh sách và tìm thiết bị Bluetooth; không dùng để lấy vị trí GPS. Một số thao tác ghép/kết nối dùng phương thức Bluetooth ẩn của Android, phụ thuộc từng máy. |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Hiển thị trạng thái mạng ở đầu giao diện. |
| `ANSWER_PHONE_CALLS` | Điều khiển cuộc gọi; không tự nghe hay kết thúc không có thao tác của người dùng. |
| Notification access — ProjectionSwitch | Đọc phiên media đang hoạt động và thông báo phiên chiếu cần thiết cho việc chuyển CarPlay/Android Auto. |
| Accessibility — CallBox | Tùy chọn mạnh, dành cho kiểu head unit tương thích: tương tác với hộp cuộc gọi gốc và hiển thị khung gọi riêng bằng cửa sổ Trợ năng; hỗ trợ chuyển chế độ nhạc trên máy đã thử. |

Hai dịch vụ notification listener và accessibility mặc định tắt, chỉ hoạt động sau khi chủ thiết bị bật. **Trợ năng có thể thực hiện cử chỉ và truy xuất cây giao diện**; cấu hình nhận sự kiện từ ứng dụng gốc `com.ts.MainUI`. Code có cơ chế tránh mở khung gọi trên camera và phiên chiếu có điều khiển riêng; hành vi này chưa được xác minh trên xe thật. Không giả định camera sẽ luôn được ưu tiên trên mọi head unit. [Hướng dẫn quyền chi tiết](launcher-v8/README.md#safety--limitations).

## Mã nguồn, an toàn và đóng góp

| Thành phần | Đường dẫn |
| --- | --- |
| Skill, tài liệu | [SKILL.md](SKILL.md), [INSTALLATION.md](INSTALLATION.md), [references/](references/) |
| Quét và lập kế hoạch | [scripts/](scripts/), [SCANNER.md](SCANNER.md) |
| Launcher V8 | [launcher-v8/](launcher-v8/) |
| Kiểm thử | [tests/](tests/), [launcher-v8/tests/](launcher-v8/tests/) |
| Thiết kế và ảnh chụp | [docs/](docs/) |

Skill chỉ thu thập dữ liệu Android được cho phép, không tự cài app, thay Home, bật wireless ADB hay sửa hệ thống xe. Launcher không dùng CAN/LIN, MCU, ECU, OBD, Vehicle HAL, root hay firmware; không truy cập trực tiếp camera OEM. Không khai báo `INTERNET`, `SYSTEM_ALERT_WINDOW`, receiver tự chạy khi boot hay provider; cửa sổ Trợ năng tùy chọn không đồng nghĩa với quyền overlay thông thường. Các ứng dụng ngoài có thể cần kết nối riêng.

Không dùng launcher để thử khi đang lái. Việc hỗ trợ API Android không đồng nghĩa đảm bảo an toàn sử dụng trên xe. Đóng góp qua [GitHub Issues](https://github.com/gopnikak47/scubydrive/issues): nêu Android API, kích thước màn hình và bước tái hiện, dùng fixture hoặc dữ liệu đã ẩn định danh; không gửi serial, danh sách app riêng, dữ liệu cá nhân, log thật hay khóa ký.

## Các phiên bản trước

| Phiên bản | Tài nguyên |
| --- | --- |
| V7 Bench | [APK](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Build report](launcher/verification/v7-bench/BUILD.md) — bản thử WebView lịch sử |
| V6 | [Bộ thiết kế](docs/screens/) · [Glass](docs/glass/) · [Sneak peek](docs/sneak-peek/) · [Ghi chú hình ảnh](docs/IMAGE-NOTES.md) — mockup, không phải ảnh APK V8 |
| Hồ sơ tham khảo | [Honda City 2018 / Zestech ZX10+](profiles/honda-city-2018-zx10plus.json) — mục tiêu tham khảo, không phải chứng nhận phần cứng |

## Giấy phép và lời cảm ơn

- Ý tưởng, phát triển và định hướng: [@gopnikak47](https://github.com/gopnikak47).
- Hỗ trợ kỹ thuật, thiết kế và tài liệu: Chiikawa, Claude Code, Antigravity và Google Stitch.
- **[Open Headunit](https://github.com/andreknieriem/open-headunit)** (AGPL-3.0) và **[DiPlay](https://github.com/shihabal3amri/DiPlay)** (GPL-3.0): cảm ơn các tác giả, cộng đồng đóng góp và dự án nhận chiếu màn hình độc lập. Không nhúng mã nguồn hay binary của hai dự án vào ScubyDrive APK.
- Google Sans (SIL OFL 1.1), Material Symbols Rounded (Apache-2.0) và các tài sản bên thứ ba giữ nguyên điều khoản giấy phép.

Mã nguồn gốc của ScubyDrive phát hành theo [MIT](LICENSE). Xem [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) để biết đầy đủ ghi công và điều kiện sử dụng. Dự án không liên kết, nhận chứng nhận hay bảo trợ từ Apple, Google hoặc nhà sản xuất xe.
