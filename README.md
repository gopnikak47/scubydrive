# ScubyDrive

[Tiếng Việt](README.md) | [English](README.en.md)

**Currently in development** · [MIT](LICENSE) · Android 10 (API 29)

*Một giao diện ô tô, theo cách của bạn.*

ScubyDrive là dự án mã nguồn mở hướng tới màn hình Android trên ô tô. Dự án kết hợp một skill kiểm tra thiết bị theo chế độ chỉ đọc với một launcher tiếng Việt được thiết kế để nhìn nhanh, thao tác rõ ràng và dễ cá nhân hóa.

Thay vì giả định mọi đầu Android đều có cùng khả năng, ScubyDrive hướng tới việc tìm hiểu những chức năng thiết bị thực sự hỗ trợ trước khi đề xuất cách kết nối hay tùy biến giao diện.

> **V6 – bản đang phát triển.** Mục tiêu thiết kế ban đầu là Zestech ZX10+, Android 10, màn hình ngang 2000 × 1200 (5:3). Các hình bên dưới là bản thiết kế mô phỏng, không phải giao diện đã kiểm chứng trên xe thật.

## V7 Bench – tích hợp Android thử nghiệm

[Tải ScubyDrive-v0.7.0-bench.apk](launcher/apk/ScubyDrive-v0.7.0-bench.apk) · [Kiểm tra build V7](launcher/verification/v7-bench/BUILD.md). APK đã build và ký thử nghiệm thành công; chưa chạy trên Android thật.

Mã nguồn Android hiện dùng package riêng `com.scubydrive.bench` (0.7.0-bench, API 29). [Thông tin bản Bench](launcher/BENCH-V7.md) · [GitHub Actions build](https://github.com/gopnikak47/scubydrive/actions/workflows/build-v7-bench.yml). Bản này chỉ dành cho trình giả lập hoặc thiết bị Android đã cô lập khỏi xe. Mở Google Maps, Spotify, YouTube Music đã cài và giao diện gọi/Bluetooth chuẩn Android thông qua thao tác người dùng; lưu thiết lập giao diện riêng. DiPlay chỉ kiểm tra sự hiện diện package sau khi đồng ý; TPMS, hands-free OEM, PiP thật, projection và camera chưa tích hợp/kiểm chứng. Không dùng trên AHU đang kết nối xe.

## V7 – Boot Diagnostics và launcher (đang phát triển)

- [Hồ sơ thiết bị dự kiến](profiles/honda-city-2018-zx10plus.json): Honda City 2018, Zestech ZX10+ camera 360, Android 10; khởi động lại Android khi bật xe là hiện tượng do chủ dự án báo cáo, chưa đo thực tế.
- [Boot Diagnostics](references/boot-performance.md): phân biệt cold boot, resume và thời gian mở launcher. Snapshot tùy chọn chỉ dành cho thiết bị thử độc lập; công cụ phân tích thời gian chạy ngoại tuyến, không thay đổi Android, firmware, CAN/MCU, cơ chế nguồn hoặc camera OEM.
- Mã nguồn V7 sử dụng giao diện V6 làm nền, thêm dock 6 mục, nguồn âm thanh mô phỏng YouTube Music/Spotify, mục Khởi động trong Cài đặt, tải hình nền trang trí sau khung giao diện chính và ngừng timer playback giả lập khi không dùng.
- APK hiện có bên dưới vẫn là V6. Chưa có APK V7 biên dịch/kiểm chứng hoặc kết quả thử nghiệm trên xe. Logo và artwork khởi động ứng dụng sẽ được tích hợp sau khi chủ dự án thiết kế (không thay logo firmware).

## Xem trước giao diện

![ScubyDrive V6 — currently in development](docs/sneak-peek/01-app-intro.jpg)

| Dẫn đường | Nghe nhạc |
| --- | --- |
| ![Dẫn đường](docs/sneak-peek/02-app-intro.jpg) | ![Nghe nhạc](docs/sneak-peek/03-app-intro.jpg) |
| Kết nối điện thoại | Cá nhân hóa |
| ![Kết nối điện thoại](docs/sneak-peek/04-app-intro.jpg) | ![Cá nhân hóa](docs/sneak-peek/05-app-intro.jpg) |
| Ứng dụng | Thông tin trên xe |
| ![Ứng dụng](docs/sneak-peek/06-app-intro.jpg) | ![Thông tin trên xe](docs/sneak-peek/07-app-intro.jpg) |

[Xem đủ 16 màn hình](docs/screens/) · [Hai biến thể Glass](docs/glass/) · [Ghi chú hình ảnh](docs/IMAGE-NOTES.md)

Bộ ảnh gồm 7 ảnh giới thiệu, 16 màn hình và 2 biến thể Glass. Ảnh được lấy từ bản render 2000 × 1200 của Stitch, cắt mép nhỏ còn 1980 × 1188 để loại bỏ con trỏ khi chụp, không nâng độ phân giải giả tạo. Bản APK và giao diện thiết kế là hai phần khác nhau của dự án; APK thử nghiệm chưa tái tạo chính xác từng điểm ảnh của mockup.

## Những gì ScubyDrive hướng tới

- Trang chủ với ba bố cục linh hoạt: ưu tiên bản đồ, ưu tiên nhạc hoặc tối giản.
- Trình phát nhạc với các nguồn Spotify, YouTube Music, Bluetooth và USB/nhạc cục bộ; hỗ trợ ứng dụng chính thức khi khả năng tương thích đã được xác minh.
- Gọi rảnh tay, kết nối điện thoại, Android Auto và Apple CarPlay theo khả năng của thiết bị.
- Ngăn ứng dụng, tùy chỉnh widget, hình nền và cỡ chữ.
- Hai chế độ Lái xe và Đã đỗ. Các thao tác cần nhìn lâu như ghép nối, chỉnh widget và cài đặt chỉ nằm ở chế độ đỗ trong bản mô phỏng.
- Giao diện Glass tĩnh, sử dụng bề mặt tối có viền phản sáng nhẹ và độ tương phản cao, không yêu cầu hiệu ứng làm mờ thời gian thực trên Android 10.
- Hiển thị thông tin áp suất lốp chỉ khi có nguồn dữ liệu được hỗ trợ; nếu không có dữ liệu, hiển thị trạng thái trống.

## Một dự án, hai thành phần đi cùng nhau

```mermaid
flowchart LR
    A["Cài skill ScubyDrive"] --> B["Kiểm tra Android chỉ đọc"]
    B --> C["Đối chiếu khả năng thiết bị"]
    A --> D["Launcher demo đi kèm"]
    D --> E["Thử giao diện ngoại tuyến"]
    C --> F["Bộ tích hợp tương lai sau khi xác minh"]
    E --> F
```

| Thành phần | Hiện trạng |
| --- | --- |
| Skill kiểm tra Android | Đã có mã nguồn và kiểm thử ADB giả lập, không tự thay đổi thiết bị |
| Launcher ngoại tuyến | Mã nguồn V7 đang phát triển; APK demo V6 đã biên dịch và ký |
| Giao diện V6 | 16 màn hình, 2 biến thể Glass, 7 ảnh giới thiệu |
| Kết nối, phát nhạc, trạng thái Lái/Đỗ | Dữ liệu và tương tác mô phỏng trong demo |
| Mở ứng dụng nhạc thật, điều khiển phiên phát | Hướng tích hợp tiếp theo, chưa triển khai |
| Tương thích camera 360, TPMS, Android Auto/CarPlay trên AHU thật | Chưa xác minh, chưa thử trên xe |

## Tải và dùng thử

### 1. Cài skill kèm launcher

Tải toàn bộ thư mục mã nguồn hoặc clone repository:

```bash
git clone https://github.com/gopnikak47/scubydrive.git
```

Cài thư mục `scubydrive/` theo hướng dẫn cài skill của công cụ AI tương thích mà bạn dùng, ví dụ Codex hoặc Claude Code. Tệp [SKILL.md](SKILL.md) là điểm vào của skill; mã kiểm tra, tài liệu tham chiếu và launcher đi cùng trong một thư mục.

Không cần cài thêm một skill riêng để tìm launcher. Tuy nhiên, cài skill **không** tự cài APK hoặc thay đổi bất kỳ thiết lập nào trên đầu Android.

Đọc [hướng dẫn cài đặt và kiểm tra](INSTALLATION.md) trước khi sử dụng với thiết bị.

### 2. Thử launcher mà không cần xe

- **APK thử nghiệm:** [ScubyDrive-v0.6.0-demo.apk](launcher/apk/ScubyDrive-v0.6.0-demo.apk)
- **Mã nguồn launcher:** [launcher/src](launcher/src/)
- **Hướng dẫn biên dịch:** [launcher/README.md](launcher/README.md)
- **Xem bản ngoại tuyến trên máy tính:** mở `launcher/src/main/assets/index.html` bằng trình duyệt.

APK là ứng dụng thử nghiệm độc lập, không đăng ký làm launcher mặc định thay thế hệ thống.

| Thông số | Giá trị |
| --- | --- |
| Package ID | `com.scubydrive.demo` |
| Phiên bản | `0.6.0-demo` |
| Android mục tiêu | Android 10 / API 29 |
| Android tối thiểu | API 23 |
| Quyền Android được khai báo | Không có |
| Chữ ký | Chứng chỉ demo, xác minh v1/v2/v3 |

Chỉ thử trên trình giả lập hoặc một thiết bị Android được cô lập khỏi xe. Chưa có kết quả thử nghiệm Android WebView, AHU hay camera trên xe thực tế.

### 3. Kiểm thử mã nguồn

Bài kiểm thử scanner chạy ngoại tuyến bằng Python, không cần cắm thiết bị:

```bash
python3 -m unittest discover -s tests -v
```

25/25 bài kiểm thử Python (ADB giả lập và phân tích thời gian ngoại tuyến) đã đạt với mã nguồn V7. Kiểm thử logic launcher V7 qua Node VM đã đạt. Kiểm thử DOM và APK trong thư mục verification là kết quả lịch sử của V6. Xem [kết quả kiểm tra APK và giao diện](launcher/verification/) để đối chiếu. Đây chưa phải kiểm thử hiệu năng hoặc độ an toàn trên ô tô thật.

Chỉ khi có thiết bị được ủy quyền rõ ràng, trạng thái dừng an toàn và kết nối ADB đã được cho phép từ trước mới thực hiện kiểm tra chỉ đọc theo [quy trình scanner](SCANNER.md). Không chạy kiểm tra trên xe đang di chuyển.

## Cấu trúc repository

```text
scubydrive/
├── SKILL.md              # Điểm vào skill
├── scripts/              # Scanner Android chỉ đọc
├── references/           # Tài liệu tham chiếu và giới hạn an toàn
├── tests/                # Kiểm thử ADB giả lập
├── launcher/
│   ├── src/              # Mã nguồn launcher thử nghiệm
│   ├── apk/              # APK demo đã biên dịch
│   └── verification/     # Kiểm thử, manifest, chữ ký, checksum
├── docs/                 # Bộ ảnh giới thiệu và mockup HD
└── LICENSE               # Giấy phép MIT
```

## Nguyên tắc an toàn và lộ trình

ScubyDrive không can thiệp CAN, ECU, MCU, firmware, camera gốc, hệ thống liên quan đến xe hoặc các cơ chế bảo vệ người lái. Skill không tự cấp quyền, cài đặt APK hay thay đổi launcher mặc định trên xe.

Bước tiếp theo là thử trên trình giả lập và thiết bị cô lập, xác minh hành vi của từng ứng dụng, phương thức kết nối và ưu tiên camera gốc. Việc mở Spotify/YouTube Music thật sẽ dùng ứng dụng chính thức đã cài và cơ chế điều khiển phiên phát được hỗ trợ, không nhúng, tải nhạc hay phát video trái với giới hạn của thiết bị. Bản thử nghiệm đang phân biệt rõ dữ liệu mô phỏng với trạng thái thực.

## Ghi công và nguồn tham chiếu

- **Ý tưởng, định hướng sản phẩm và phản hồi:** [@gopnikak47](https://github.com/gopnikak47).
- **Hỗ trợ thiết kế, mã nguồn và tài liệu:** Chiikawa (trợ lý AI). Bộ giao diện V6 được xây dựng trong Google Stitch.
- **Công cụ và nền tảng:** Android SDK, Android Build Tools, Eclipse Compiler for Java; cảm ơn cộng đồng mã nguồn mở Android và hệ sinh thái âm thanh.
- **[Open Headunit](https://github.com/andreknieriem/open-headunit)** — Andre Knieriem và cộng đồng đóng góp. Tham chiếu kỹ thuật cho hướng kết nối Android Auto/Apple CarPlay (AGPL-3.0).
- **[DiPlay](https://github.com/shihabal3amri/DiPlay)** — Shihab Al Amri và cộng đồng đóng góp. Tham chiếu kỹ thuật cho bộ nhận CarPlay trên đầu Android tương thích (GPL-3.0).
- Hai dự án trên là nguồn tham khảo cho lộ trình tích hợp, không phải mã nguồn hay thư viện được nhúng trong APK ScubyDrive hiện tại. Mọi tích hợp tương lai phải tuân thủ giấy phép gốc và được kiểm thử riêng.
- **Bản đồ:** ảnh tham chiếu Google Maps do chủ dự án cung cấp, dùng trong mockup; không phải tích hợp bản đồ trực tiếp.
- **Nhạc mẫu:** [Entropy – Beach Bunny](https://beachbunny.bandcamp.com/track/entropy), album [Emotional Creature (2022)](https://beachbunny.bandcamp.com/album/emotional-creature). Bìa album chỉ xuất hiện để minh họa giao diện trình phát; không phân phối riêng bìa, bản thu nhạc hay lời bài hát trong APK.
- Các biểu tượng, tên ứng dụng và nhãn hiệu của bên thứ ba chỉ dùng để mô tả chức năng dự kiến. Không hàm ý liên kết, tài trợ, chứng nhận hoặc xác nhận tương thích từ các bên đó. Xem [thông báo quyền của bên thứ ba](THIRD_PARTY_NOTICES.md).

## Đóng góp và giấy phép

Mã nguồn gốc của ScubyDrive được phát hành theo [giấy phép MIT](LICENSE). Giấy phép không cấp quyền sử dụng lại tài sản hình ảnh, nhạc, nhãn hiệu hoặc tài liệu có bản quyền của bên thứ ba.

Bạn có thể đề xuất cải tiến giao diện, báo lỗi trong bản demo hoặc đóng góp mã nguồn qua [Issues](https://github.com/gopnikak47/scubydrive/issues) và pull request. Khi đóng góp, vui lòng giữ nguyên nguyên tắc kiểm tra chỉ đọc, bảo vệ camera gốc và phân biệt tính năng mô phỏng với khả năng đã được xác minh.

**ScubyDrive hiện đang phát triển. Chưa phải bản dành cho xe đang lưu thông.**

