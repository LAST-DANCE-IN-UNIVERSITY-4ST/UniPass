# Triển khai ứng dụng di động hành khách (`mobile/`)

Nguồn: [Expo EAS Build](https://docs.expo.dev/build/introduction/), [Expo SDK 58](https://docs.expo.dev/). Người vận hành tự chạy các lệnh dưới đây; agent không đăng nhập Expo và không chạy `eas build`.

## Điều kiện

- Node 22.13 trở lên (SDK 58). Ví dụ: `export PATH=$HOME/.nvm/versions/node/v24.13.1/bin:$PATH`.
- Backend chạy được từ điện thoại: địa chỉ LAN cho Expo Go; **HTTPS** cho bản cài (APK, AAB).
- `AUTH_CORS_ALLOWED_ORIGINS` của backend chứa nguồn gốc cho WebSocket nếu web dùng; ứng dụng di động không gửi Origin trình duyệt. Mỗi người tối đa 3 kết nối WebSocket, 30 tin `subscribe` mỗi kết nối, đóng sau 10 phút không có tin.

## Cấu hình

`mobile/.env` (sao từ `mobile/env.sample`, không commit):

| Tên | Ví dụ |
|---|---|
| `EXPO_PUBLIC_API_BASE_URL` | `https://api.example.vn` |
| `EXPO_PUBLIC_API_BASE_PATH` | `/api/v1` |

Hai giá trị này được nhúng vào ứng dụng lúc dựng. Không đặt bí mật vào đây. Bản phát hành chỉ nhận địa chỉ `https://` (app báo lỗi cấu hình nếu là `http://`). Biến tuỳ chọn `EXPO_PUBLIC_MAP_TILE_URL` đặt máy chủ ô bản đồ `https`; mặc định là OpenStreetMap France, máy chủ tình nguyện không dành cho tải lớn, nên đặt nhà cung cấp riêng trước khi phát hành công khai.

## Thử nhanh (Expo Go)

```bash
cd mobile && npm install && npm run start
```

## Dựng bản cài

```bash
npx eas-cli login
npx eas-cli build --profile preview --platform android      # APK nội bộ
npx eas-cli build --profile production --platform android   # AAB cho cửa hàng
```

iOS cần tài khoản Apple Developer, ngoài phạm vi đợt này.

## Kiểm tra trước khi dựng

```bash
cd mobile && npm run typecheck && npm test && npx expo-doctor
EXPO_PUBLIC_API_BASE_URL=https://api.example.vn EXPO_PUBLIC_API_BASE_PATH=/api/v1 npx expo export --platform all
```

## Giới hạn đã biết

- Chưa thử trên thiết bị thật ngoài Expo Go của người vận hành; không thể cam kết chạy trên mọi điện thoại.
- Khoá phiên là cookie hệ điều hành; nếu một bản Android hay iOS không giữ cookie, dừng lại và báo (SPECS Q15) thay vì sửa backend.
- Bộ nhớ cooldown hỏi ZaloPay nằm trong từng instance backend; chạy nhiều instance thì mỗi instance hỏi riêng (an toàn về tiền nhờ khoá hàng, chỉ tốn thêm lượt hỏi). Cấu hình `ZALOPAY_RECONCILE_*` không còn giá trị dự phòng trong mã, phải có trong `.env`/`application.properties`.
- Bản phát hành phải dùng `https`/`wss`; app báo lỗi cấu hình khi `EXPO_PUBLIC_API_BASE_URL` là `http://` ngoài Expo Go và chế độ phát triển (`config.ts`, ca M13).
- Leaflet nằm sẵn trong app; bản đồ chỉ cần mạng để tải ô nền.
- WebSocket: tối đa 3 kết nối mỗi người, đóng sau 10 phút im lặng và sau tối đa 30 phút tuổi thọ (app tự nối lại, bắt tay kiểm lại phiên đăng nhập). Đăng xuất làm mất phiên ngay nhưng kết nối đang mở chỉ bị đóng ở lần quét kế tiếp (tối đa vài phút) hoặc khi hết 30 phút; tin đẩy chỉ chứa mã đơn và trạng thái.
- Cooldown hỏi ZaloPay nằm trong bộ nhớ từng instance (mỗi instance hỏi riêng khi chạy nhiều instance). Tiền vẫn đúng nhờ khoá hàng và kiểm số tiền; chỉ có thể hỏi nhiều hơn mức cần.
