# Vị trí đỗ xe (CarParking)

App Android lưu vị trí đỗ xe trong hầm — chạy offline, dữ liệu chỉ lưu trên điện thoại.

## Tính năng

- Quản lý nhiều xe (mặc định sẵn **2 ô tô + 2 xe máy**): thêm, sửa tên/biển số/loại xe, xoá xe.
- Lưu vị trí đỗ nhanh cho từng xe:
  - Toà: **RIVER A, RIVER B, PARK 1, PARK 2, PARK 3**
  - Tầng hầm: **B1, B2, B3**
  - Ghi chú tuỳ chọn: số cột, gần thang máy/cầu thang...
- Bấm **"Đã lấy xe"** khi lấy xe ra — vị trí được xoá và ghi vào lịch sử.
- Tab **Lịch sử**: xem lại các lần đỗ trước đây.

## Lấy file APK cài vào điện thoại

APK được build tự động bởi **GitHub Actions** mỗi lần push lên nhánh `main`
(hoặc vào tab Actions → *Build APK* → *Run workflow*):

1. Mở repo trên GitHub → tab **Actions**.
2. Chọn lần chạy **Build APK** gần nhất (xanh ✓).
3. Mục **Artifacts** ở dưới cùng trang → tải **`car-parking-debug-apk`**.
4. Giải nén file zip, chép `app-debug.apk` vào điện thoại và cài đặt
   (cho phép "Cài đặt từ nguồn không xác định" nếu máy hỏi).

> Bản debug APK cài trực tiếp thoải mái cho dùng cá nhân; mỗi build mới
> vẫn giữ nguyên dữ liệu cũ vì cùng một `applicationId`.

## Dữ liệu mặc định

Lần đầu mở app sẽ có sẵn:

| Xe | Loại |
|---|---|
| Ô tô 1 | Ô tô |
| Ô tô 2 | Ô tô |
| Xe máy 1 | Xe máy |
| Xe máy 2 | Xe máy |

Bấm biểu tượng **✎** trên thẻ xe để đổi tên/biển số, hoặc xoá và thêm xe mới.

## Tự build trên máy (không cần GitHub Actions)

Cần JDK 17 + Android SDK:

```bash
./gradlew assembleDebug
# APK tại: app/build/outputs/apk/debug/app-debug.apk
```

Trên Windows dùng `gradlew.bat assembleDebug`.

## Công nghệ

- Kotlin + Jetpack Compose (Material 3), Gradle 8.9 / AGP 8.7.3, compile SDK 35
- Lưu trữ cục bộ bằng SharedPreferences + JSON — không cần backend, không cần mạng
