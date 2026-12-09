# Luna Download – Android Video Downloader

<a href="https://github.com/goodluan3010/luna-video-downloader/releases/download/v0.1.10/Luna-Download-0.1.10-arm64.apk"><kbd>⬇ Tải APK / Download APK v0.1.10 · ARM64</kbd></a> · [APK đa kiến trúc / Universal APK](https://github.com/goodluan3010/luna-video-downloader/releases/download/v0.1.10/Luna-Download-0.1.10-Android.apk) · [Releases](https://github.com/goodluan3010/luna-video-downloader/releases)

## Cài trên Android 10 trở lên

1. Tải APK ở trên và mở tệp `.apk` trong **Tải xuống**.
2. Nếu Android chặn cài từ nguồn này, bấm **Cài đặt** trên thông báo rồi bật **Cho phép từ nguồn này** cho ứng dụng đang mở tệp, chẳng hạn Chrome hoặc ứng dụng Tệp.
3. Quay lại màn hình cài đặt APK và bấm **Cài đặt**.

## Install on Android 10 or later

1. Download the APK above and open the `.apk` file from **Downloads**.
2. If Android blocks installs from that source, tap **Settings** in the prompt and turn on **Allow from this source** for the app opening the file, such as Chrome or Files.
3. Go back to the APK installer and tap **Install**. [Google's installation guide](https://support.google.com/pixelphone/answer/7391672?hl=en)

**Quick start** — Tap **🇻🇳 VI** at the top of the app and choose **🇬🇧 English**. Paste a public video link, tap **Add to queue**, then **Start downloads**. MP4 files are saved to `Downloads/Luna Download`.

[Hướng dẫn chi tiết / Detailed guide](docs/huong-dan.md)

## Video hướng dẫn / Video walkthrough

https://github.com/user-attachments/assets/e36cf332-927e-4ac6-b234-9bcb1243cb6e

[Tải MP4 / Download MP4](https://github.com/goodluan3010/luna-video-downloader/releases/download/v0.1.10/Luna-Download-huong-dan.mp4)

Mở menu **⋮** ở góc trên để **Kiểm tra cập nhật**, **Ủng hộ** hoặc **Góp ý**. Open **⋮** in the top corner for **Check for updates**, **Support**, and **Feedback**.

<img src="docs/luna-download-android.png" alt="Giao diện Luna Download với ô nhập link và hàng đợi tải video" width="360">

## Ủng hộ Luna Download / Support this project

Chọn **⋮ → Ủng hộ** để xem mã QR và sao chép email PayPal. Choose **⋮ → Support** to view the QR code and copy the PayPal email.

- **Chuyển khoản Việt Nam / Vietnam bank transfer** · NCB · `190004403669` · **HUYNH NGUYEN MINH LUAN**
- **PayPal** · `khngoc92@gmail.com`

<img src="docs/luna-support-vietqr.png" alt="Mã VietQR NCB để ủng hộ Luna Download / NCB VietQR to support Luna Download" width="260">

## Sử dụng

App nhận link video lẻ từ YouTube, TikTok, Facebook Reels, Instagram Reels, Douyin, X (Twitter), Dailymotion và Bilibili. Một số video Douyin có thể bị giới hạn truy cập.

Ứng dụng Android tải video công khai trực tiếp trên thiết bị. Dán link hoặc chọn Luna Download từ menu **Chia sẻ**, bấm **Thêm vào hàng đợi**, rồi bấm **Tải hàng đợi**. App xử lý từng video theo thứ tự thêm. Có thể thêm link trong lúc đang tải. Lượt bị lỗi có nút **Thử lại** để đưa trở lại hàng đợi.

Bấm lá cờ ở đầu app để đổi giữa **🇻🇳 Tiếng Việt** và **🇬🇧 English**.

Tệp MP4 được lưu trong `Downloads/Luna Download` và có thể xem bằng **Mở video** hoặc **Mở thư mục chứa**. Hàng đợi được giữ khi đóng app.

Nhấn giữ tên video hoặc dòng link ở bên trái mục trong hàng đợi. **Sao chép link** và **Mở link video** dùng link gốc đã thêm. **Xóa khỏi hàng đợi** gỡ mục khi lượt tải đã dừng hoặc chưa chạy và giữ lại tệp đã lưu.

## Góp ý / Feedback

Bạn muốn Luna Download nâng cấp gì? Hãy gửi đề xuất hoặc báo lỗi trên GitHub.

How could we make Luna Download better? Share your ideas or report a bug on GitHub.

Chọn **⋮ → Góp ý / Feedback** để mở GitHub Issues.

- [Đề xuất tính năng / Request a feature](https://github.com/goodluan3010/luna-video-downloader/issues/new?title=Feature%20request%3A%20)
- [Báo lỗi / Report a bug](https://github.com/goodluan3010/luna-video-downloader/issues/new?title=Bug%3A%20)

## Build

- JDK 17 trở lên, Gradle 8.13 và Android SDK Platform 35.
- Đặt `ANDROID_HOME` tới Android SDK, sau đó chạy `gradle :app:assembleDebug`.
- Thêm `-PlunaAbi=arm64-v8a` để tạo APK nhỏ hơn cho điện thoại Android ARM 64-bit.
- Bản thử yêu cầu Android 10 trở lên. Bộ tải và bộ ghép video chạy trực tiếp trên thiết bị.

## Mã nguồn và giấy phép

© 2026 Luân Huỳnh. [Facebook của Luân Huỳnh](https://www.facebook.com/luan.minh.735/)

Mã nguồn trong dự án này được cung cấp theo GPL-3.0 khi phân phối kèm ứng dụng. Văn bản giấy phép và thông báo thư viện nằm trong `app/src/main/assets/licenses`.

- [youtubedl-android 0.18.1](https://github.com/yausername/youtubedl-android/tree/0.18.1) cung cấp bộ tích hợp Android, Python, QuickJS và gói FFmpeg được đóng kèm.
- [yt-dlp 2026.12.06](https://github.com/yt-dlp/yt-dlp/tree/2026.12.06) cung cấp bộ tải trong `app/src/main/res/raw/ytdlp`.
- [FFmpeg](https://ffmpeg.org/) được cài và chạy cục bộ từ dependency của youtubedl-android.
