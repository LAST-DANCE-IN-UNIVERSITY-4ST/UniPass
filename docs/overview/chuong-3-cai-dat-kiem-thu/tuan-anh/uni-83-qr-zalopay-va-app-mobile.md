Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-83
Nguồn tham chiếu: `.vibe/UNI-83/SPECS.md`, `.vibe/UNI-83/PLAN.md`, `.vibe/UNI-83/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm luồng nạp ví QR và ứng dụng di động

## 3.1. Cài đặt phía server

- `Payment.providerPayload` lưu `{zpTransToken, appId}` để dựng lại QR khi đơn còn chờ.
- `TopUpPaymentService`: `listPending`, `canWatch`, `reconcilePending`, `confirmFromReturn(appTransId, ip, fresh)`. Mỗi đơn chỉ hỏi ZaloPay tối đa 10 giây một lần (2 giây khi người dùng bấm "Tôi đã thanh toán"). `reconcilePending` còn hỏi lại đơn `FAILED` trong 24 giờ, mỗi đơn cách nhau 5 phút (`PaymentRepository.findOpenGatewayTopUpsNewestFirst`).
- `TopUpReconciliationScheduler`: biến `ZALOPAY_RECONCILE_DELAY_SECONDS`, `ZALOPAY_RECONCILE_BATCH_SIZE` (không có giá trị dự phòng trong mã; đã vào `application.properties`, `scripts/init-env.mjs`, `docker-compose.yml`).
- WebSocket: `config/WebSocketConfig`, `websocket/TopUpWebSocketHandler`, `TopUpSocketRegistry`; sự kiện `TopUpStatusChanged` phát sau commit. Giới hạn: 3 kết nối mỗi người, 30 `subscribe` mỗi kết nối, đóng sau 10 phút không có tin. Giới hạn bộ đệm tin nhắn đặt qua `WebServerFactoryCustomizer<TomcatServletWebServerFactory>`.
- Endpoint mới: `GET /wallets/{id}/top-up-requests?status=PENDING`; `GET /payments/zalopay/return` nhận thêm `fresh`. Xem `docs/api/thu.md`, `docs/api/openapi.json`.

## 3.2. Cài đặt phía web

`features/wallet`: `ZaloPayScanPanel`, `TopUpOutcome`, `PendingTopUps`, `lib/topUpFlow.ts`, `lib/topUpSocket.ts` (biến `NEXT_PUBLIC_WS_URL`).

## 3.3. Cài đặt ứng dụng di động

Màn QR (`PayScreen`) nhận mã đơn, rồi tìm đơn trong danh sách đơn chờ của chính người dùng (cuộc gọi theo chủ ví) và lấy QR, số tiền, hạn, cờ sandbox từ đó; đơn không thuộc người dùng thì không vẽ QR. Cấu trúc `mobile/app` (expo-router: `(auth)`, `(app)/(tabs)`, `pay`, `change-password`) và `mobile/src/features/*`. Hướng dẫn chạy và dựng bản cài: `mobile/README.md`, `docs/deploy/mobile-app.md`.

### Sửa sau rà soát (Minor)

Bản đồ nạp Leaflet từ gói app; WebView chỉ cho `about:blank`. `apiClient` quên token CSRF khi đổi người dùng, gộp lời gọi lấy token, chỉ gửi lại 403 khi token mới khác token cũ. Bản phát hành bắt buộc API `https`. Chụp ảnh hoặc chọn ảnh, có thông báo kèm nút mở Cài đặt khi bị từ chối quyền. Socket không nối lại khi máy chủ đóng mã 1008. Màn QR đọc tiếp 5 phút sau khi đơn thất bại hoặc hết hạn để hiện khoản cộng muộn. Máy chủ: đếm kết nối nguyên tử theo người dùng, tuổi thọ tối đa 30 phút, không quên đơn khi `FAILED`, không lỗi khi cổng không trả token, bỏ qua kết nối đã đóng.

## 3.4. Kiểm thử

| Lớp | Kết quả (12/11/2026) |
|---|---|
| Backend `ZaloPayTopUpScenarioTest` | 37 ca đạt (gồm T32, T33: đối soát đơn `FAILED`) |
| Backend `TopUpWebSocketHandlerTest` (10, gồm T30–T31: giới hạn kết nối và `subscribe`) và `TopUpWebSocketScenarioTest` T26–T29 (WebSocket thật) | Đạt |
| Web Vitest (ví) và Playwright `wallet-topup-flow`, `trips-filters` | Đạt (6 ca Playwright) |
| Mobile jest-expo (M1–M18: CSRF, 401, lỗi mạng, https bản phát hành, bản đồ trong app, chính sách mật khẩu, giờ chạy, đổi mật khẩu) | 37 ca đạt |
| `tsc`, `expo-doctor` (20/20), `expo export` android và ios | Sạch, dựng được |

Chưa kiểm trên thiết bị thật (S8–S11, T10–T13): môi trường không có điện thoại hay giả lập. Người dùng đã chạy thử bằng Expo Go và duyệt giao diện (`approve ui`). Lỗi có sẵn không do UNI-83 ghi ở `.vibe/UNI-80/TEST.md`.
