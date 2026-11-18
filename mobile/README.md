# UniPass mobile (hành khách)

App React Native (Expo SDK 58, expo-router) cho hành khách, cùng chức năng với web: đăng nhập / đăng ký / quên mật khẩu, Trang chủ và QR thẻ ảo, Vé, Ví (nạp qua QR ZaloPay), Chuyến đi (giờ chạy, tuyến, bản đồ, lịch sử), Hồ sơ (danh tính, miễn giảm, đổi mật khẩu). Yêu cầu thẻ vật lý không có trong app (UNI-83 Q14). Nhân viên dùng web.

Mọi tính cước, số dư, trạng thái đơn do backend Spring Boot trả về; app chỉ hiển thị.

## Chạy thử với Expo Go

Cần Node 22.13 trở lên (SDK 58). Máy này dùng Node 24: `export PATH=$HOME/.nvm/versions/node/v24.13.1/bin:$PATH`.

```bash
cd mobile
npm install            # .npmrc đã bật legacy-peer-deps
cp env.sample .env     # sửa EXPO_PUBLIC_API_BASE_URL thành địa chỉ LAN của máy chạy backend, ví dụ http://192.168.1.10:8080
npm run start          # quét QR bằng Expo Go (điện thoại và máy cùng Wi-Fi)
```

Điện thoại không truy cập được `localhost` của máy tính. Backend phải cho phép nguồn gốc và nghe trên địa chỉ LAN (`docker compose up`). Với Expo Go, địa chỉ `http://` chạy được.

## Biến môi trường (không có bí mật)

| Tên | Ý nghĩa |
|---|---|
| `EXPO_PUBLIC_API_BASE_URL` | Địa chỉ API, không có đường dẫn con, ví dụ `https://api.example.vn`. Địa chỉ WebSocket suy ra từ đây. |
| `EXPO_PUBLIC_API_BASE_PATH` | Cùng giá trị `API_BASE_PATH` của backend, ví dụ `/api/v1`. |
| `EXPO_PUBLIC_MAP_TILE_URL` | Tuỳ chọn. Máy chủ ô bản đồ (`https`, có `{z}/{x}/{y}`). Để trống dùng OpenStreetMap France, máy chủ tình nguyện chỉ hợp cho tải nhẹ; đặt nhà cung cấp riêng trước khi phát hành công khai. |

Bản phát hành (không phải Expo Go) chỉ nhận `EXPO_PUBLIC_API_BASE_URL` dạng `https://`; địa chỉ `http://` làm app báo lỗi cấu hình ngay khi mở.

## Kiểm tra

```bash
npm run typecheck      # tsc --noEmit
npm test               # jest-expo + Testing Library
npx expo-doctor
npx expo export --platform all
node ../scripts/check-mobile-i18n.mjs   # khoá i18n còn thiếu
```

## Dựng bản cài đặt (người vận hành tự chạy)

Cấu hình trong `eas.json` (`preview` ra APK nội bộ, `production` ra AAB). Cần tài khoản Expo và đăng nhập `eas login`; agent không chạy lệnh này.

```bash
npx eas-cli build --profile preview --platform android
```

Bản phát hành phải trỏ tới API HTTPS: hệ điều hành chặn HTTP thường ngoài Expo Go và chế độ phát triển. Hướng dẫn đầy đủ: `docs/deploy/mobile-app.md`.

## Bản đồ

Leaflet 1.9.4 nằm sẵn trong app (`src/features/map/leafletBundle.ts`, sinh và kiểm hash bằng `node ../scripts/vendor-leaflet.mjs`), nên bản đồ không phụ thuộc CDN. Chỉ ô bản đồ cần mạng.

## Đồng bộ code dùng chung với web

Kiểu dữ liệu, từ điển i18n, services, store và các hàm thuần được chép nguyên văn từ `frontend/src` bằng `npm run sync-shared`. Không sửa tay các file đó trong `mobile/src`; sửa ở `frontend/` rồi chạy lại. Khoá chỉ app dùng nằm ở `i18n/mobile.vi.json` và `i18n/mobile.en.json`.

## Phiên đăng nhập

Phiên là cookie HttpOnly `SESSION` do hệ điều hành giữ. CSRF lấy từ `GET /auth/csrf` rồi gửi header `X-XSRF-TOKEN` (UNI-83 Q15). Không cần đổi backend.
