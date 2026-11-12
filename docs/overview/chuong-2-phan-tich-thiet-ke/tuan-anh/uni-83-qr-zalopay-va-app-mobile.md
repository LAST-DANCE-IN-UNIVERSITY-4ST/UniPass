Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-83
Nguồn tham chiếu: `.vibe/UNI-83/SPECS.md`, `.vibe/UNI-83/PLAN.md`, `.vibe/UNI-83/TEST.md`, `docs/deploy/zalopay-sandbox.md`, https://developer.zalopay.vn/v2/general/overview.html

# Chương 2 — Phân tích và thiết kế luồng nạp ví bằng QR ZaloPay và ứng dụng di động

## 2.1. Vấn đề của luồng nạp ví trước UNI-83

Sau UNI-79, hành khách nạp ví bằng mã QR của ZaloPay Sandbox nhưng gặp ba điểm yếu: mã QR chỉ sống trong bộ nhớ trang (tải lại là mất đơn đang chờ), kết quả phải đợi một vòng hỏi lại định kỳ, và màn kết quả chỉ là một dòng chữ. Hành khách cũng chưa có ứng dụng trên điện thoại, trong khi vé và thẻ ảo dùng nhiều nhất trên điện thoại.

## 2.2. Thiết kế luồng nạp ví

| Quyết định | Nội dung | Nguồn |
|---|---|---|
| Chỉ nạp ví | Không thanh toán vé trực tiếp bằng ZaloPay | SPECS Q1 |
| Hết hạn đơn | Cấu hình bằng `ZALOPAY_EXPIRE_MINUTES`, đếm ngược trong màn QR; dưới 2 phút đổi màu cảnh báo | Q2, Q9 |
| Kết quả hiện ngay trong màn QR | Không chuyển trang | Q3 |
| "Tạo mã mới" | Nhập lại PIN, khoá idempotency mới | Q4 |
| Danh sách đơn chờ | `GET /wallets/{id}/top-up-requests?status=PENDING` | Q5, Q10 |
| Không có nút Huỷ, không có nút "Mở ZaloPay" | Chụp màn hình rồi quét ảnh trong app ZaloPay | Q6, Q7 |
| Màn QR của app | Chỉ nhận mã đơn từ tham số điều hướng; số tiền, hạn và cờ sandbox đọc từ máy chủ, QR chỉ hiện sau khi máy chủ xác nhận đơn thuộc người dùng | R3 |
| Cập nhật tức thì | WebSocket `{api.base-path}/ws/top-ups`, đọc dự phòng 15 giây khi socket sống, 3 rồi 5 giây khi không có | W1–W5 |
| Đối soát nền | Bộ lập lịch hỏi ZaloPay cho đơn `PENDING`, mỗi đơn cách nhau ít nhất 10 giây. Đơn đã chốt `FAILED` khi hết hạn của UniPass (sớm hơn hạn ZaloPay 1 phút) vẫn được hỏi lại trong 24 giờ, mỗi đơn cách nhau 5 phút; ZaloPay báo đã thu và số tiền khớp thì cộng ví đúng một lần | Q10, R1 |

Số dư luôn do backend ghi sau khi `v2/query` thấy đã thu tiền và số tiền khớp; WebSocket chỉ báo "có thay đổi", không mang số tiền. Không đổi bảng: dữ liệu mã giao dịch lưu ở cột JSON sẵn có `ProviderPayload` của `tblPayment`.

```mermaid
sequenceDiagram
    actor K as Hành khách
    participant UI as Web / App
    participant API as Spring Boot
    participant Z as ZaloPay Sandbox
    K->>UI: Nhập số tiền và PIN
    UI->>API: POST /wallets/{id}/top-up-requests
    API->>Z: v2/create
    API-->>UI: QR, hạn, mã đơn
    UI->>API: WebSocket subscribe(mã đơn)
    K->>Z: Quét QR và thanh toán
    Z->>API: callback (MAC key2)
    API->>API: Cộng ví, ghi sổ cái
    API-->>UI: top-up SUCCEEDED
```

## 2.3. Bảo mật của kênh WebSocket

Kết nối không có phiên đăng nhập bị từ chối 401; nguồn gốc (Origin) phải nằm trong `AUTH_CORS_ALLOWED_ORIGINS`; mỗi người tối đa 3 kết nối (kết nối thứ tư bị đóng), mỗi kết nối tối đa 30 tin `subscribe` (từ tin thứ 31 nhận `TOO_MANY`) và theo dõi tối đa 5 đơn, đóng sau 10 phút không có tin; chỉ chủ đơn nhận tin, người khác nhận `NOT_FOUND`; tin đẩy chỉ chứa mã đơn và trạng thái. Giới hạn trên do người dùng trả lời R2. Bộ nhớ nằm trong từng instance (kể cả thời điểm hỏi ZaloPay gần nhất của mỗi đơn), không dùng Redis hay Kafka (hạn chế đã chấp nhận: nhiều instance thì người dùng vẫn nhận kết quả qua đọc dự phòng 15 giây).

## 2.4. Ứng dụng di động cho hành khách

- Vị trí: `mobile/` ở gốc kho mã. Expo SDK 58, React Native 0.88, expo-router.
- Phạm vi: đăng nhập, đăng ký, quên mật khẩu, Trang chủ với QR thẻ ảo, Vé, Ví (nạp QR ZaloPay, sổ cái, biên lai PDF), Chuyến đi (giờ chạy, tuyến, bản đồ, lịch sử), Hồ sơ (danh tính CCCD, đơn miễn giảm kèm ảnh, đổi mật khẩu). Yêu cầu thẻ vật lý ngoài phạm vi; nhân viên dùng web.
- Dùng chung với web bằng cách chép nguyên văn types, i18n, services, store và hàm thuần (`scripts/sync-mobile-shared.mjs`). Không viết lại logic nghiệp vụ; mọi cước và số dư do backend trả.
- Phiên: cookie HttpOnly của hệ điều hành cộng CSRF từ `GET /auth/csrf`; backend không đổi.
- Bản đồ: Leaflet 1.9.4 nằm sẵn trong app (không gọi CDN), vẽ trong WebView; ô bản đồ OpenStreetMap France hoặc máy chủ đặt qua `EXPO_PUBLIC_MAP_TILE_URL`. WebView chỉ cho điều hướng `about:blank`, nên không liên kết hay chuyển hướng nào đưa bản đồ đi nơi khác.
- Phát hành: Expo Go để thử; `eas.json` cấu hình APK preview và AAB production, người vận hành tự chạy `eas build`.
- Chưa làm (thiết kế, chưa xây): đẩy thông báo, thẻ vật lý, nạp tự động.
