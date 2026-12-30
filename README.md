# ScubyDrive

**Màn hình Android trên xe, được thiết kế theo chính thiết bị bạn đang sử dụng.**

Tiếng Việt · [English](README.en.md)  
`Currently in development` · `V8 Native Bench` · [MIT](LICENSE)

[**Tải APK V8**](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) · [Cài đặt skill](INSTALLATION.md) · [Kết quả kiểm thử](launcher-v8/verification/BUILD.md)

![ScubyDrive V8, màn hình chính trên Android 10](docs/screenshots/v8-emulator/01-home-nav.png)

*Ảnh chụp trực tiếp từ Android 10 Emulator, 2000 × 1200 px, của một bản V8 cũ hơn. Mã nguồn hiện tại **đã thử trên xe thật**, xem [Đã thử trên xe thật](#đã-thử-trên-xe-thật). Bản đồ trên ảnh là hình minh họa, không phải dẫn đường trực tiếp.*

## ScubyDrive là gì?

Mỗi đầu màn hình Android (AHU) có một cấu hình khác nhau: phiên bản hệ điều hành, kích thước hiển thị, RAM và khả năng tích hợp. ScubyDrive hướng tới việc tạo một giao diện phù hợp với thiết bị thực tế, thay vì áp một cấu hình chung cho mọi xe.

Dự án gồm hai phần trong cùng một repository:

- **Scooby-Doo skill** cho Codex, Claude Code và các agent tương thích. Thu thập thông tin Android bằng ADB chỉ đọc, lập cấu hình và chuẩn bị bản build riêng cho thiết bị.
- **ScubyDrive Launcher V8** là ứng dụng Android native, với các màn hình bản đồ, âm thanh, điện thoại, ứng dụng và cài đặt. Mã nguồn và APK thử nghiệm đều được cung cấp.

Hiện đây là dự án mã nguồn mở đang phát triển, chưa phải launcher thay thế hệ thống của xe hay sản phẩm đã được chứng nhận để sử dụng khi lái xe.

## Những gì có trong V8

V8 được viết lại bằng Java và Android Views, không dùng WebView hay thư viện runtime bên thứ ba. Giao diện lấy cảm hứng từ bộ thiết kế ScubyDrive V6, sử dụng Material 3, Google Sans, icon Material Symbols Rounded, hình nền gốc và bố cục thích ứng.

| Tính năng | Trạng thái hiện tại |
| --- | --- |
| Trang chủ | Ba bố cục ưu tiên dẫn đường, âm thanh hoặc tối giản |
| Ứng dụng và cá nhân hóa | Lưới ứng dụng có thể sắp xếp, giao diện sáng/tối, 3 hình nền, cỡ chữ, chỉnh bố cục trang chủ |
| Bản đồ | Hình minh họa 2D gốc; mở Google Maps đã cài hoặc ứng dụng tương thích qua Android intent. Không có GPS hay bản đồ trực tiếp trong ScubyDrive |
| Âm thanh | Mở Spotify, YouTube Music hoặc trình phát tương thích; hiện tên bài, nghệ sĩ và ảnh bìa nếu trình phát đang chạy cung cấp (cần quyền đọc thông báo). Nhạc Bluetooth trên Android 9 không có ảnh bìa. Khi điện thoại bắt đầu phát nhạc Bluetooth, kể cả lúc đang mở ứng dụng khác, ScubyDrive mở trong chốc lát màn hình nhạc Bluetooth của xe để xe không tự tạm dừng. Không tích hợp dịch vụ streaming |
| Điện thoại và Bluetooth | Danh sách thiết bị Bluetooth: tìm, thêm, kết nối, xóa; hiện tên điện thoại đang kết nối. Khi có cuộc gọi, hiện thanh Nghe / Từ chối ngay trong ScubyDrive (cần quyền `ANSWER_PHONE_CALLS`). Nếu chủ xe bật quyền Trợ năng, khung gọi của ScubyDrive hiện trên mọi ứng dụng thay cho khung của xe, trừ khi camera đang mở; nút nhỏ còn lại phải giữ lâu mới mở, tránh chạm nhầm. Chưa xác minh gọi rảnh tay HFP |
| Apple CarPlay / Android Auto | Mở ứng dụng cài riêng nếu có: DiPlay cho CarPlay, Open Headunit cho Android Auto. Mở bên này thì ngắt bên kia; chiều CarPlay → Android Auto cần chủ xe cấp quyền đọc thông báo qua adb. Có từ hai điện thoại Android đang kết nối thì ScubyDrive hỏi dùng máy nào. ScubyDrive không chứa mã của hai dự án và không tự thực hiện projection |
| Picture-in-picture (PiP) | Dùng API PiP của Android nếu thiết bị hỗ trợ, không giả lập bằng overlay |
| Áp suất lốp (TPMS) | Mở ứng dụng TPMS đã cài (`com.syt.tmps`). Nếu chủ xe cấp `READ_LOGS` qua adb, Trang chủ hiện áp suất 4 bánh đọc từ log của ứng dụng đó. Sau khi bật xe mà chưa có số, ScubyDrive tự mở ứng dụng đó hơn một giây rồi quay lại |

Giao diện ưu tiên khả năng đọc, thao tác đơn giản và vùng chạm đủ rộng. Các màn hình nhỏ có thể cuộn thay vì cắt mất điều khiển. Đã thử trên một đầu Android trên xe; chưa xác minh chế độ lái xe hoặc khả năng tương thích với phần cứng khác.

## Từ thiết bị đến APK

```mermaid
flowchart LR
    A["Quét Android chỉ đọc"] --> B["Lưu hồ sơ, ngắt ADB"]
    B --> C["Lập cấu hình offline"]
    C --> D["Build launcher native"]
    D --> E["Kiểm tra APK trên môi trường cô lập"]
```

1. **Quét nhanh:** chỉ một thiết bị đã được người dùng cho phép, đang dừng ở nơi an toàn. Ngân sách ADB trên máy chủ mặc định 10 giây, tối đa 15 giây; không tự thử lại. Thu thập API, kích thước và mật độ màn hình, RAM, ABI cùng các thông tin Android được phép.
2. **Ngắt kết nối:** sau khi kết thúc hoặc ghi nhận kết quả một phần, không cần tiếp tục cấp nguồn cho AHU để thiết kế hay build.
3. **Lập kế hoạch:** chọn SDK, bố cục và mức tài nguyên; thiếu dữ liệu thiết yếu thì báo thiếu, không đoán.
4. **Tạo và kiểm tra:** sinh cấu hình Java/manifest từ kế hoạch, build APK độc lập, xác minh chữ ký, manifest, quyền và mã kiểm SHA-256.

Quét và lập kế hoạch không mặc định hãng xe, hãng AHU hay kích thước màn hình. Bộ lập kế hoạch hỗ trợ API 21 trở lên trong phạm vi đã xem xét; launcher V8 yêu cầu **Android 9 (API 28) trở lên**. Thiết bị cũ hơn cần launcher riêng. Giới hạn 10–15 giây là giới hạn thời gian chạy ADB cục bộ, không phải cam kết tổng thời gian bật xe.

[Chi tiết scanner](SCANNER.md) · [Quy trình build theo thiết bị](references/universal-build.md) · [Hướng dẫn skill](SKILL.md)

## Dùng thử và tự build

### 1. Thử bản V8 trên emulator

| Thông tin | APK đóng sẵn |
| --- | --- |
| APK | [ScubyDrive-v0.8.0-bench.apk](launcher-v8/apk/ScubyDrive-v0.8.0-bench.apk) |
| Package / version | `com.scubydrive.launcher` / `0.8.0-bench` (versionCode 1) |
| SDK | min 28 (Android 9), target 29, compile 36 |
| Kích thước | 781.967 byte (~764 KiB) |
| Quyền khai báo / thư viện native | 7 / 0, không có quyền Internet |
| Logo CarPlay, Android Auto | Không kèm theo, dùng biểu tượng trung tính |
| Ký APK | Chữ ký demo V3, không dùng cho phát hành production |

SHA-256:

```text
e46be71ede5facd2634c6fe6414d6825019dea336fdc0dbb55c61ce81563ae3d
```

Dùng emulator Android 9+ mới hoặc môi trường bench cô lập. Thử nghiệm này không thay launcher mặc định. Các bản V8 trước có thể dùng khóa ký khác nên không thể cập nhật đè; ưu tiên emulator sạch, không tự gỡ ứng dụng đang dùng.

### 2. Cài skill và tạo APK riêng

Clone repository, giữ nguyên cấu trúc thư mục chứa `SKILL.md`, `scripts/`, `references/` và `launcher-v8/`. Đưa toàn bộ thư mục đó vào thư mục skill của agent với tên `scooby-doo` theo [INSTALLATION.md](INSTALLATION.md). Việc cài skill không tự cài ứng dụng vào thiết bị Android.

Chuẩn bị Python 3.9+, Android SDK Platform Tools cho bước quét, JDK 17/21, SDK Build Tools 35.0.0 và Android SDK platform phù hợp (ít nhất max(targetSdk, 30)). Với bộ công cụ đã chuẩn bị:

```bash
# Build với hồ sơ giả lập mặc định Android 10, 2000 × 1200 px
bash launcher-v8/build.sh
```

**Logo CarPlay và Android Auto (tùy chọn).** Hai logo là nhãn hiệu của Apple và Google nên không có trong repository. Muốn dùng, bạn tự tải và đặt hai ảnh PNG nền trong suốt, khoảng 500 × 500 px, trước khi build:

```text
launcher-v8/src/main/assets/brand/carplay.png
launcher-v8/src/main/assets/brand/android_auto.png
```

Có thể lấy từ [CarPlay](https://commons.wikimedia.org/wiki/File:Apple_CarPlay_Logo.svg) và [Android Auto](https://commons.wikimedia.org/wiki/File:Android_Auto_icon_(2026_update).png) trên Wikimedia Commons. Git đã bỏ qua hai tệp này. Thiếu tệp thì app dùng biểu tượng trung tính. Hãy tự kiểm tra quy định nhãn hiệu trước khi phân phối APK có logo.

Để tạo bản build theo thiết bị, chỉ chạy bước quét sau khi đã xác nhận quyền và điều kiện an toàn. Lưu hồ sơ vào thư mục riêng ngoài repository công khai:

```bash
mkdir -p "$HOME/scubydrive-private"
python3 scripts/quick_scan.py --serial SERIAL --confirmed-authorized-stationary --output "$HOME/scubydrive-private/ahu-scan.json"
# Ngắt ADB ở đây. Các bước sau chỉ dùng tệp cục bộ.
python3 scripts/plan_launcher.py "$HOME/scubydrive-private/ahu-scan.json" --output "$HOME/scubydrive-private/launcher-plan.json"
bash launcher-v8/build.sh --plan "$HOME/scubydrive-private/launcher-plan.json"
```

### 3. Cấp quyền trên màn hình xe

Chủ xe tự cài và cấp quyền khi xe đã đỗ. Tính năng nào không được cấp quyền thì tự ẩn hoặc báo rõ, phần còn lại vẫn chạy. Các quyền này dùng cho APK đóng sẵn và bản tự build.

```bash
adb shell pm grant com.scubydrive.launcher android.permission.READ_LOGS
adb shell pm grant com.scubydrive.launcher android.permission.ANSWER_PHONE_CALLS
adb shell pm grant com.scubydrive.launcher android.permission.ACCESS_FINE_LOCATION
adb shell cmd notification allow_listener com.scubydrive.launcher/com.scubydrive.launcher.platform.ProjectionSwitch
```

| Quyền | Dùng để |
| --- | --- |
| `READ_LOGS` | Đọc áp suất lốp từ log của ứng dụng TPMS |
| `ANSWER_PHONE_CALLS` | Nghe, từ chối và kết thúc cuộc gọi |
| `ACCESS_FINE_LOCATION` | Tìm thiết bị Bluetooth ở gần (Android bắt buộc) |
| Đọc thông báo | Tên bài đang phát; chuyển từ CarPlay sang Android Auto |
| Trợ năng: “Khung gọi của ScubyDrive” | Hiện khung gọi trên mọi ứng dụng; giữ nhạc điện thoại khi đang mở ứng dụng khác. Bật trong Cài đặt → Hỗ trợ tiếp cận |

Trợ năng là quyền mạnh. ScubyDrive chỉ dùng khi có cuộc gọi hoặc khi điện thoại bắt đầu phát nhạc, chỉ nhận sự kiện từ ứng dụng gốc của đầu màn hình đã thử (`com.ts.MainUI`), và không tự nghe hay tắt máy. Trên màn hình khác, phần này không có tác dụng.

APK và các báo cáo được lưu tại `launcher-v8/build/`. Xem [hướng dẫn mã nguồn V8](launcher-v8/README.md) để biết cách cấu hình và chạy bộ test.

## Kiểm thử và tiến độ

### Đã thử trên xe thật

Ngày 30/12/2026, bản build từ mã nguồn này được cài và chạy trên đầu Android của chủ dự án: Android 9, 1024 × 600.

| Hạng mục | Kết quả trên xe |
| --- | --- |
| Cài đặt, mở app, chọn làm màn hình chính | Đạt, không ghi nhận crash |
| Trang chủ, Ứng dụng, Cài đặt ở 1024 × 600 | Hiển thị đúng |
| Áp suất 4 bánh trên Trang chủ | Khớp với ứng dụng TPMS |
| CarPlay không dây với iPhone (qua DiPlay) | Kết nối được, đôi lúc hơi giật hình |
| Chuyển CarPlay ↔ Android Auto | Đạt cả hai chiều: ngắt bên này rồi mở bên kia |
| Android Auto không dây với điện thoại thật (qua Open Headunit) | Chiếu được |
| Tên điện thoại đang kết nối, danh sách thiết bị Bluetooth đã thêm | Hiển thị đúng |
| Tên bài và nghệ sĩ từ điện thoại | Hiển thị đúng |
| Tắt máy rồi bật lại | Tự vào ScubyDrive; ứng dụng áp suất lốp tự mở rồi trở về |
| Phát nhạc điện thoại khi đang mở Google Maps | Xe chuyển sang chế độ nhạc Bluetooth rồi trở lại Google Maps; bấm Phát trên điện thoại, nhạc chạy bình thường |
| Thanh cuộc gọi trong ScubyDrive | Hiện số máy và nút Kết thúc trong cuộc gọi thật |

Còn thiếu, chưa thử trên xe:

- Nhạc chỉ qua Bluetooth. Xe đã giữ đúng chế độ nhạc Bluetooth và nhạc không bị ngắt, nhưng lúc thử tiếng đi qua Android Auto.
- Thêm và kết nối thiết bị mới trong danh sách Bluetooth.
- Khung gọi hiện trên ứng dụng khác, nút Nghe / Từ chối, camera lùi và xi nhan khi đang gọi hoặc đang chiếu.
- Sử dụng khi xe đang chạy.

Khung gọi và danh sách Bluetooth đã chạy đúng trên emulator 1024 × 600 với ứng dụng và dữ liệu giả lập.

**Nhạc hoặc hình bị giật khi dùng Android Auto không dây:** hãy ngắt xe khỏi Wi-Fi khác và ngắt ADB qua Wi-Fi. Trên xe thử nghiệm, tiếng ngắt quãng trùng với lúc ADB truyền dữ liệu qua một mạng Wi-Fi yếu.

APK đóng sẵn trong repository có cùng mã nguồn với bản đã thử trên xe, chỉ khác là không kèm logo CarPlay và Android Auto. Bản thân file này đã cài và mở trên emulator, chưa cài trên xe.

### Kiểm thử tự động

- Bản cập nhật ngày 30/12/2026 nâng baseline lên Android 9, tránh cắt nội dung trên màn hình ngắn, cải thiện vòng đời giao diện và trạng thái âm thanh.
- [Báo cáo xác minh](launcher-v8/verification/BUILD.md) của APK đóng sẵn ghi nhận 47 Python tests, 2 bộ Node tests và 2 bộ Java tests đạt; kiểm tra bố cục bằng Robolectric chạy trên các bản trước, với API 28, 29 và 36, gồm cả 800 × 480 và 1024 × 600.
- [GitHub Actions](https://github.com/gopnikak47/scubydrive/actions/runs/52762037728) cho [bản chạy trên xe thật](https://github.com/gopnikak47/scubydrive/pull/2) đã thành công, chạy test và build các hồ sơ giả lập API 28 và 29.
- APK trong repository đã được đối chiếu SHA-256 và kích thước với báo cáo; chữ ký và manifest được ghi trong [thư mục xác minh](launcher-v8/verification/).
- Số đo mở app của bản cũ trên giả lập CPU phần mềm không phải tốc độ khởi động Android trên xe.

Tiếp theo: thử nốt các mục còn thiếu trên xe khi đỗ, kiểm tra thêm nhiều kích thước màn hình.

## Các phiên bản trước

| Phiên bản | Nội dung |
| --- | --- |
| V7 Bench | [APK](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Báo cáo build](launcher/verification/v7-bench/BUILD.md). Bản thử nghiệm WebView lịch sử |
| V6 | [Bộ thiết kế](docs/screens/) · [Biến thể glass](docs/glass/) · [Sneak peek](docs/sneak-peek/) · [Ghi chú hình ảnh](docs/IMAGE-NOTES.md). Đây là mockup, không phải ảnh APK V8 |
| Hồ sơ tham khảo | [Honda City 2018 / Zestech ZX10+](profiles/honda-city-2018-zx10plus.json). Mục tiêu thử nghiệm, chưa xác minh phần cứng |

## Mã nguồn, an toàn và đóng góp

| Thành phần | Đường dẫn |
| --- | --- |
| Skill và hướng dẫn | [SKILL.md](SKILL.md), [INSTALLATION.md](INSTALLATION.md), [references/](references/) |
| Scanner, planner, bộ tạo cấu hình | [scripts/](scripts/) |
| Mã nguồn Android V8, file build và fixture | [launcher-v8/](launcher-v8/) |
| Kiểm thử | [tests/](tests/), [launcher-v8/tests/](launcher-v8/tests/) |
| Thiết kế và ảnh | [docs/](docs/) |

ScubyDrive không truy cập CAN, LIN, MCU, ECU, OBD, firmware, root, camera OEM hay dịch vụ xe. Để biết điện thoại nào đang kết nối, và để kết nối hoặc xóa thiết bị trong danh sách Bluetooth, app gọi một số hàm Bluetooth ẩn của Android. Quyền vị trí chỉ dùng để tìm thiết bị Bluetooth ở gần, app không đọc vị trí xe. Không có quyền Internet, quyền overlay hay thành phần tự chạy khi khởi động. Hai dịch vụ đọc thông báo và Trợ năng đều tắt cho đến khi chủ xe bật. App khai báo HOME để chủ xe tự chọn làm màn hình chính, không tự đặt mặc định. Không cài APK lên AHU đang kết nối xe bằng agent, không thay đổi launcher/camera gốc và không bỏ qua cơ chế an toàn. Khả năng hỗ trợ Android không đồng nghĩa với an toàn sử dụng trên xe.

Hoan nghênh báo lỗi và đề xuất tại [GitHub Issues](https://github.com/gopnikak47/scubydrive/issues). Khi chia sẻ kết quả, dùng fixture giả lập hoặc dữ liệu đã loại bỏ thông tin nhận dạng; không public serial, inventory ứng dụng, khóa ký, hồ sơ AHU thật hay dữ liệu cá nhân.

## Giấy phép và lời cảm ơn

- Ý tưởng, định hướng sản phẩm: [@gopnikak47](https://github.com/gopnikak47).
- Hỗ trợ thiết kế, kỹ thuật và tài liệu: Chiikawa, Google Stitch, Antigravity và Claude Code.
- Tham khảo kỹ thuật: [Open Headunit](https://github.com/andreknieriem/open-headunit) (AGPL-3.0) và [DiPlay](https://github.com/shihabal3amri/DiPlay) (GPL-3.0). Không nhúng mã nguồn hoặc binary của hai dự án vào APK hiện tại.
- Google Sans (SIL OFL 1.1), Material Symbols Rounded (Apache-2.0) và các tài sản bên thứ ba vẫn theo giấy phép tương ứng.

Mã nguồn gốc ScubyDrive được phát hành theo [MIT](LICENSE). Xem [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) để biết đầy đủ nguồn và điều kiện sử dụng. Dự án không liên kết, được chứng nhận hay bảo trợ bởi các thương hiệu được nhắc đến.
