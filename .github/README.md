# MyCleanTV Launcher

![MyCleanTV Launcher](../docs/mycleantv-banner.png)

MyCleanTV Launcher là màn hình chính (launcher) cho Android TV và Google TV, thay thế giao diện Home của hãng. Launcher có lưới ứng dụng, hàng đầu với các ứng dụng truyền hình và giải trí phổ biến tại Việt Nam, hình nền và giao diện theo mùa lễ. Không có quyền truy cập mạng, không gửi dữ liệu đi đâu.

Ứng dụng chạy trên Android 8.0 trở lên. Hướng dẫn cài đặt và tùy chỉnh chi tiết nằm trong [../docs/launcher.md](../docs/launcher.md).

## Nguồn gốc và ghi công

MyCleanTV Launcher được xây dựng trên [CleanYourTV](https://github.com/Gathin23/cleanyourtv) của Gathin, phát hành theo giấy phép MIT. Bản quyền gốc được giữ nguyên trong [../LICENSE](../LICENSE). Hướng dẫn gốc của dự án là [../README.md](../README.md).

Đây là bản cá nhân, độc lập, không phải bản phát hành chính thức của CleanYourTV.

## Khác gì so với bản gốc

Các thay đổi trong mã nguồn so với CleanYourTV:

- **Ứng dụng Việt Nam đứng đầu:** hàng đầu tiên mặc định gồm Live TV (`com.android.tv`), YouTube, FPT Play, VTVgo, TV360 và Disney+ (thay cho Netflix, Prime Video và Hotstar).
- **Lưới 6 cột** thay cho 4 cột.
- **Ngày âm lịch bật mặc định** dưới đồng hồ.
- **Nút trên thanh trên dạng biểu tượng tròn:** Wi-Fi, Cài đặt và Inputs chỉ hiện biểu tượng.
- **Giao diện theo mùa lễ** (`holiday_themes`): Tết, Trung thu, Halloween, Giáng sinh và các mùa trong năm, có cánh hoa đào và hoa mai, tuyết hoặc lá rơi và **12 ảnh nền Full HD có sẵn trong APK**. Bật mặc định, tự đổi theo ngày; đổi hoặc tắt bằng nút bảng màu trên thanh trên.
- **Chọn hình nền từ bộ nhớ TV** (`wallpaper_from_storage`): duyệt ảnh trong bộ nhớ trong hoặc USB, giữ một bản 1080p trong thư mục của launcher. Bật mặc định; Android chỉ hỏi quyền đọc ảnh khi bạn mở mục này.
- **Ẩn ứng dụng khỏi launcher:** giữ OK trên ứng dụng rồi chọn **Ẩn ứng dụng**. Hiện lại tại Cài đặt launcher > **Ứng dụng đã ẩn**. Ứng dụng vẫn được cài trên TV, chỉ không hiện trong launcher.
- **Chọn ngôn ngữ riêng cho launcher:** Cài đặt launcher > **Ngôn ngữ**, gồm Ngôn ngữ hệ thống (mặc định) và Tiếng Việt. Dành cho thiết bị không có tiếng Việt như Fire TV; ngôn ngữ của TV và ứng dụng khác không đổi.
- **Đổi banner ứng dụng:** nhấn giữ OK trên một ứng dụng, chọn **Đổi banner** rồi chọn ảnh từ bộ nhớ TV (ảnh 16:9 là vừa nhất; ảnh khác tỷ lệ bị cắt cho đầy khung, logo nền trong suốt thì thu vừa khung). Trong màn hình đó, **Dùng banner mặc định** đưa về banner gốc.
- **Chữ có đổ bóng** trên màn hình chính, để đọc được trên hình nền sáng.
- **Bỏ thanh dock riêng** (`dock_row`): mọi ứng dụng nằm trong một lưới đều nhau, hàng kế tiếp hiện một phần (`next_row_peek`), phím phải/trái đi sang hàng kế tiếp (`row_wrap`), các hàng mờ dần dưới đồng hồ (`fade_rows`). Đặt `dock_row` thành `true` nếu muốn có lại thanh dock.
- **Tên ứng dụng ở dock** (`dock_names`): tắt mặc định.
- **Nút Tín hiệu** trên thanh trên, chỉ dùng khi TV có ứng dụng riêng `local.channellogo`.

Các thiết lập trên đều lấy từ `launcher/app/src/main/res/values/config.xml` và [../themes/README.md](../themes/README.md). Mục nào tắt mặc định thì phải bật trong `config.xml` hoặc trong `config.json` của chủ đề.

## Tải về

Tải file APK mới nhất:

https://github.com/hoangnv9221/nvh_tv_launcher/releases/latest/download/MyCleanTV-Launcher.apk

APK đã có sẵn 12 ảnh nền Full HD. Ảnh gốc nằm trong [launcher/app/src/main/assets/wallpapers](../launcher/app/src/main/assets/wallpapers).

APK do GitHub Actions dựng (xem mục [Tự dựng APK](#tự-dựng-apk)). Yêu cầu Android 8.0 trở lên (SDK 26).

## Cài đặt trên Android TV và Google TV

1. Bật gỡ lỗi ADB trên TV. Trên Google TV, vào Cài đặt > Cài đặt thiết bị > Giới thiệu, nhấn OK vào **Số bản dựng** bảy lần, rồi vào Tùy chọn nhà phát triển và bật **Gỡ lỗi USB** hoặc **Gỡ lỗi mạng/ADB**. Chi tiết xem [../docs/TROUBLESHOOTING.md](../docs/TROUBLESHOOTING.md).
2. Trên máy tính có `adb`, kết nối tới TV:

   ```
   adb connect <tv ip>:5555
   adb install -r MyCleanTV-Launcher.apk
   adb shell cmd package set-home-activity com.gathin.tvhome/.MainActivity
   ```

3. Nhấn nút Home trên điều khiển để kiểm tra. Nếu MyCleanTV Launcher mở ra, nó đã là Home.

**Cảnh báo:** không tắt launcher gốc của TV trước khi đã xác nhận MyCleanTV Launcher là Home. Nếu tắt trước, TV có thể không còn màn hình chính để quay lại.

Khi cài xong, tắt gỡ lỗi ADB trong Tùy chọn nhà phát triển.

**Quay lại launcher gốc:** chọn launcher gốc của TV làm Home (theo cách hãng hướng dẫn, thường là nhấn Home và chọn ứng dụng mặc định), rồi trên máy tính chạy:

```
adb uninstall com.gathin.tvhome
```

### Quyền tùy chọn

Hai lệnh `pm grant` có trong `launcher/build-and-install.sh`. Không bắt buộc:

```
adb shell pm grant com.gathin.tvhome android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.gathin.tvhome android.permission.WRITE_SECURE_SETTINGS
```

Quyền vị trí được script cấp cho launcher. Android cần quyền này để đọc tên mạng Wi-Fi. Quyền `WRITE_SECURE_SETTINGS` chỉ được script cấp khi bật `RESTORE_KEY_SERVICES=1`, để khôi phục các dịch vụ phím sau khi launcher bị buộc dừng. Không cần cấp quyền này nếu không dùng tính năng đó.

## Fire TV

Trạng thái hiện tại, nói thẳng:

- Theo yêu cầu hệ thống của APK (SDK 26 trở lên), Fire OS 7 và Fire OS 8 cài được và mở launcher như một ứng dụng thông thường. **Phiên bản này chưa được thử trên Fire TV thật.**
- Fire OS giữ quyền Home cho launcher của Amazon. Vì vậy MyCleanTV Launcher **không thể đặt làm Home mặc định** trên Fire TV. Lệnh `cmd package set-home-activity` trả về `Success` nhưng Home vẫn mở launcher của Amazon ([../docs/TROUBLESHOOTING.md](../docs/TROUBLESHOOTING.md), mục Fire TV).
- Tùy chọn `stock_home_redirect` đưa người dùng về launcher này khi Home của Amazon mở ra. Theo báo cáo, tùy chọn này chỉ chạy trên Fire TV Stick 4K (AFTKM, Fire OS 8). Xem [../examples/amazon-fire-tv-stick-4k-2023/debloat.txt](../examples/amazon-fire-tv-stick-4k-2023/debloat.txt) và phần chú thích `stock_home_redirect` trong `config.xml`.
- Fire OS 6 trở xuống (SDK 25 trở xuống) không cài được APK này.
- Fire TV Stick 4K Select chạy Vega OS, không phải Android, nên không cài được APK.

Cách cài trên Fire TV:

- Bật **Gỡ lỗi ADB** trong Cài đặt > My Fire TV > Tùy chọn nhà phát triển (Developer options). Sau đó chạy `adb connect <tv ip>:5555` và `adb install -r MyCleanTV-Launcher.apk` như trên.
- Hoặc dùng ứng dụng Downloader, nhập đường dẫn APK ở mục [Tải về](#tải-về).

## Tự dựng APK

Workflow **Build APK** (`.github/workflows/nvh-apk.yml`) dựng APK trên GitHub Actions. Mỗi lần chạy có sẵn file `.apk` để tải thẳng, không nén zip, ở cuối trang của lần chạy (cần đăng nhập GitHub). Đẩy một tag có dạng `mctv-v*` sẽ tạo một bản phát hành (release) kèm file APK.

APK được ký bằng secret của kho lưu trữ `NVH_DEBUG_KEYSTORE_BASE64`. Nếu không có secret này, APK là bản dùng thử: các bản dựng sau không cập nhật đè lên được.

## Thương hiệu

Tên YouTube, Disney+, FPT Play, VTVgo, TV360 và các ứng dụng khác thuộc về chủ sở hữu tương ứng, chỉ được nhắc tới để nhận diện ứng dụng. Dự án này không liên kết với các đơn vị đó.

## Giấy phép

MIT. Xem [../LICENSE](../LICENSE).
