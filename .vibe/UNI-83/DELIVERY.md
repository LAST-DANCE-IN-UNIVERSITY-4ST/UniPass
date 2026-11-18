# DELIVERY: UNI-83 — Luồng nạp ví QR ZaloPay mượt hơn và ứng dụng di động cho hành khách

Trạng thái: giao theo `approve 4` của người dùng ngày 2026-11-12. **Ca trên thiết bị thật (T10–T13, S8–S13) chưa chạy**: máy này không có điện thoại. Người dùng đã chọn giao với giới hạn này (F4, G7). `REVIEW-2.md` chấm 1/3 ở lần soát lại gần nhất; điểm chỉ để tham khảo và đã được xử lý tiếp (bảng "Đã xử lý" cuối file).

## 1. Việc đã làm

**A. Luồng nạp ví qua QR ZaloPay**

- Màn QR (web và app): QR lớn, đếm ngược đổi màu dưới 2 phút, kết quả hiện ngay trong màn, nút "Tôi đã thanh toán", "Tạo mã mới" (nhập lại PIN, khoá idempotency mới), danh sách đơn nạp đang chờ, màn kết quả có mã giao dịch rút gọn và biên lai PDF.
- Cập nhật tức thì bằng WebSocket `{API_BASE_PATH}/ws/top-ups` (đăng nhập bắt buộc, chỉ chủ đơn, tối đa 5 đơn mỗi kết nối, 3 kết nối mỗi người, 30 tin `subscribe`, đóng sau 10 phút im lặng và 30 phút tuổi thọ); đọc dự phòng 15 giây khi socket sống, 3 rồi 5 giây khi không có.
- Đối soát nền: hỏi ZaloPay cho đơn mở; đơn đã chốt `FAILED` khi hết hạn của UniPass được hỏi lại trong 24 giờ (cách nhau 5 phút) để không mất tiền khách trả ở phút cuối.
- Backend: `GET /wallets/{id}/top-up-requests?status=PENDING`, `GET /payments/zalopay/return?fresh=`, `TopUpReconciliationScheduler`, `TopUpWebSocketHandler`, `TopUpSocketRegistry`, sự kiện `TopUpStatusChanged`. Không đổi bảng: dữ liệu QR lưu ở cột JSON sẵn có `ProviderPayload`.

**B. Ứng dụng di động `mobile/`** (Expo SDK 58, React Native 0.88, expo-router)

Đăng nhập, đăng ký, quên mật khẩu; Trang chủ với QR thẻ ảo; Vé; Ví (nạp QR, sổ cái, biên lai PDF); Chuyến đi (giờ chạy, tuyến, bản đồ Leaflet nhúng sẵn, lịch sử); Hồ sơ (CCCD, đơn miễn giảm có chụp hoặc chọn ảnh, đổi mật khẩu). Yêu cầu thẻ vật lý ngoài phạm vi. Mã dùng chung với web được chép nguyên văn bằng `scripts/sync-mobile-shared.mjs`.

## 2. File đã stage

- Backend: `controller/{TopUpPaymentController,ZaloPayCallbackController}`, `entity/Payment`, `repository/PaymentRepository`, `service/{TopUpPaymentService}`, `service/impl/{TopUpPaymentServiceImpl,WalletServiceImpl,TopUpReconciliationScheduler}`, `config/WebSocketConfig`, `websocket/*`, `domain/payment/*`, `constant/ResponseMessage`, `application.properties`, `pom.xml` (thêm `spring-boot-starter-websocket`).
- Kiểm thử backend: `wallet/{FakeZaloPayGatewayClient,WalletTopUpScenarioTest,ZaloPayTopUpScenarioTest,TopUpWebSocketScenarioTest}`, `websocket/TopUpWebSocketHandlerTest`.
- Frontend: `features/wallet/{components,lib}/*`, `services/walletService.ts`, từ điển `vi.json`, `en.json`; kiểm thử `tests/components/wallet/*`, `tests/unit/wallet/*`, `e2e/wallet-topup-flow.spec.ts`.
- Mobile: toàn bộ `mobile/` (145 tệp; `.gitignore` của app loại `node_modules`, `.env`, `.expo`).
- Script: `scripts/{init-env.mjs,sync-mobile-shared.mjs,check-mobile-i18n.mjs,vendor-leaflet.mjs}`, `docker-compose.yml`.
- Tài liệu: `docs/api/{do.md,thu.md,openapi.json}` (`scripts/unipass.sh docs` → `check=ok`), `docs/deploy/mobile-app.md`, hai trang `docs/overview/.../uni-83-qr-zalopay-va-app-mobile.md`, `docs/report/00-phan-cong.md`, toàn bộ `.vibe/UNI-83/`.

**Không stage** (không thuộc UNI-83 hoặc agent không được đọc): `.env.example` (người dùng tự thêm hai dòng `ZALOPAY_RECONCILE_*`; agent bị chặn đọc nên để người dùng tự kiểm và thêm), `.cursor/hooks/gate-step.mjs`, `frontend/package-lock.json` (thay đổi không do UNI-83), `node_modules/` ở gốc, tệp PDF trong `assets/`, `.cursor/agent-gate.json`.

## 3. Tin nhắn commit đề xuất

```
UNI-83: smoother ZaloPay QR top-up with live status and a React Native passenger app
```

Gợi ý thân: màn QR mới, WebSocket và đối soát nền (kể cả đơn FAILED), ứng dụng `mobile/` (Expo), Leaflet nhúng sẵn.

## 4. Chạy và triển khai

1. Backend: `cd server && sh ./mvnw -q compile`; `bash scripts/unipass.sh docs` nếu đổi API. Không có migration mới.
2. Web: thêm `NEXT_PUBLIC_WS_URL` (ví dụ `ws://localhost:8080`) vào `frontend/.env.local`; `npm run dev`.
3. App: `export PATH=$HOME/.nvm/versions/node/v24.13.1/bin:$PATH; cd mobile && npm install && cp env.sample .env`, đặt `EXPO_PUBLIC_API_BASE_URL` là địa chỉ LAN của backend; `npm run start`, quét QR bằng Expo Go.
4. Bản cài: `npx eas-cli build --profile preview --platform android` do người vận hành tự chạy (API phải là `https`). Chi tiết `docs/deploy/mobile-app.md`.
5. Người dùng tự commit, đẩy và triển khai.

## 5. Biến môi trường (không có giá trị bí mật)

`ZALOPAY_RECONCILE_DELAY_SECONDS` (10), `ZALOPAY_RECONCILE_BATCH_SIZE` (100): đã có trong `application.properties`, `scripts/init-env.mjs`, `docker-compose.yml`; **cần có trong `.env.example`** (người dùng thêm). Web: `NEXT_PUBLIC_WS_URL`. App: `EXPO_PUBLIC_API_BASE_URL`, `EXPO_PUBLIC_API_BASE_PATH`, tuỳ chọn `EXPO_PUBLIC_MAP_TILE_URL` (xem `mobile/env.sample`).

## 6. Kết quả kiểm thử (chi tiết `TEST.md`)

- Backend: `ZaloPayTopUpScenarioTest` 37, `TopUpWebSocketScenarioTest` 4, `TopUpWebSocketHandlerTest` 14 → 55 đạt. Hồi quy giá (T9: 8.595; 18.625; 4.000; 216.585 + 83.415) 36 ca đạt.
- Web: Vitest ví và Playwright `wallet-topup-flow`, `trips-filters` đạt; `eslint` 0 lỗi, `check-i18n` 1548 khoá.
- Mobile: jest 37/37, `tsc` sạch, `expo-doctor` 20/20, `expo export` android và ios dựng được, `check-mobile-i18n` thiếu 0.
- Lỗi có sẵn không do UNI-83: `WalletTopUpScenarioTest.t15` và các lỗi ghi ở `.vibe/UNI-80/TEST.md`.

## 7. Quyết định và giới hạn còn lại

- Chưa thử trên thiết bị thật (T10–T13, S8–S13); S10 là ca duy nhất xác nhận bản đồ chạy với Leaflet nhúng và WebView chỉ cho `about:blank`.
- Cooldown hỏi ZaloPay nằm trong bộ nhớ từng instance (R6): chạy nhiều instance thì mỗi instance hỏi riêng; tiền vẫn đúng nhờ khoá hàng. Muốn chặn bằng DB phải thêm cột qua quy trình đổi thiết kế.
- Thư viện bổ sung ngoài bộ đã duyệt: `@react-native/jest-preset@0.88.1` (peer bắt buộc của `jest-expo`).
- Nit giữ lại: G8, G9 (`REVIEW-2.md`). Chưa quyết từ UNI-80: R1/F3 (tách `createOrder` khỏi giao dịch DB), R5/F1 (khoá ZaloPay mặc định trong `init-env.mjs`).
