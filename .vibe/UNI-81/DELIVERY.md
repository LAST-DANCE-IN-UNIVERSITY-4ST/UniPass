# UNI-81 — Hệ thống thông báo (Delivery)

## Tóm tắt

Thông báo cho hành khách và nhân viên. PostgreSQL `tblNotification` là nguồn sự thật và hàng đợi gửi (outbox). Redis chỉ gửi tín hiệu "tài khoản X có thông báo mới" (nội dung chỉ là mã tài khoản). Web nhận qua SSE, có polling 30 giây dự phòng. Kênh IN_APP và EMAIL chạy thật. 20 mã sự kiện: định danh, minh chứng, ví, vé, chuyến đi, các bước kỳ quyết toán và sao kê.

## Kết quả kiểm thử

- Server: 54 test (6 lớp Notification*) đạt. Vitest thông báo: 24 test đạt. 41 ca T và U1–U15 đạt trong `TEST.md`.
- Lỗi có sẵn, không thuộc task: `TapRideScenarioTest.T6`, `SchemaMigrationTest` (đòi 26 migration), `navConfig.test.ts` U1 và U9 (mục menu từ develop).
- Chưa kết luận KHỚP SPEC: REVIEW F1–F7 chưa sửa, 6 câu hỏi CRITICAL chưa có trả lời (xem `.vibe/UNI-81/REVIEW.md`, `SPECS.md` §6.1).
- Review vòng 2: bỏ theo yêu cầu.

## Biến môi trường mới (chạy `node scripts/init-env.mjs`)

REDIS_HOST, REDIS_PORT, REDIS_PASSWORD (có thể để trống), NOTIFICATION_RETENTION_DAYS, NOTIFICATION_DISPATCH_INTERVAL, NOTIFICATION_MAX_ATTEMPTS, NOTIFICATION_RETRY_DELAYS, NOTIFICATION_SSE_HEARTBEAT, NOTIFICATION_REDIS_CHANNEL, NOTIFICATION_TIMEZONE.

## Triển khai

1. Cập nhật `.env` bằng `node scripts/init-env.mjs`.
2. `docker compose up` (có service `redis` ghim `redis:8.8.3-alpine`).
3. Flyway chạy `V39__notification.sql`. Nếu DB dev đã chạy bản V37 notification cũ (nay là V39): reset DB hoặc `flyway repair`.

## Thay đổi thiết kế cần báo team

- Bảng `tblNotification` không partition, khóa chính `NotificationId`, thêm `CreatedAt` và `AttemptCount`; unique `(TemplateCode, Channel)` ở bảng mẫu. Ghi tại `docs/database/09-dispute-notification-report.md`, mục "Nhật ký thay đổi thiết kế".
- Tuấn Anh: `docker-compose.yml` (redis), `WalletServiceImpl`, `TopUpPaymentServiceImpl`, `TicketOrderServiceImpl`, `TicketLifecycleServiceImpl` (thêm gọi `NotificationPublisher`), `server/pom.xml` (cấu hình surefire dùng `@DisplayName` để `test-report.mjs` nhận mã T, dùng chung cho mọi test).
- Bảo: `IdentityReviewServiceImpl`, `EntitlementReviewServiceImpl`, `PassengerIdentityApplicationServiceImpl`, `PassengerEntitlementApplicationServiceImpl`, `TapServiceImpl`, `frontend/src/services/identityService.ts` (sửa một dòng: body `{ rejectReason }`), `IdentityVerificationUnitTest`, `EntitlementApplicationUnitTest`, `EntitlementScenarioSupport` (hàm khởi tạo nhận `NotificationPublisher`, xóa `tblNotification` trước khi xóa hành khách).
- Hai chỗ tài liệu 09 mâu thuẫn với code (CCCD che 4 số cuối; người nhận theo `tblApprovalPolicy` thay vì `SETTLEMENT:APPROVE`): chờ người quyết định.
- Mô tả OpenAPI sinh ra còn chữ "UNI-80" ở các controller của task khác, không thuộc UNI-81.

## Commit message đề xuất

`UNI-81: add notification system (outbox in PostgreSQL, Redis signal, SSE, in-app and email)`
