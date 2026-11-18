# UNI-76 — DELIVERY

Biến `AUTH_STAFF_LOGIN_OTP_ENABLED` bật/tắt OTP khi nhân viên đăng nhập. `true`: như cũ (UP-IAM-21). `false`: chế độ demo, đúng mật khẩu là có phiên ngay. Đăng ký và quên mật khẩu vẫn cần OTP.

## Commit message

`UNI-76: Add AUTH_STAFF_LOGIN_OTP_ENABLED to skip staff login OTP in demo mode`

## File đã stage

- Backend: `AuthProperties.java`, `AuthServiceImpl.java`, `AuthController.java`, `StaffOtpModeNotice.java` (mới), `application.properties`
- Cấu hình: `.env.example`, `docker-compose.yml`, `scripts/init-env.mjs`
- Test: `AuthScenarioSupport.java`, `IamSeedScenarioTest.java`, `StaffLoginOtpOffScenarioTest.java` (mới), `MailOtpSenderTest.java`, `TopUpReceiptMailerTest.java`
- Docs: `docs/database/01-iam-rbac.md`, `docs/database/can-cu-qd-3680.md`, `docs/specs/kien/srs-01-dang-nhap.md`, 3 trang overview UNI-13 (kien)
- API: `docs/api/*` (xuất lại toàn bộ; có kèm thay đổi cũ của task khác ở chia-duyet, do, thu, openapi.json vì file sinh tự động không tách được)
- `.vibe/UNI-76/` (cả thư mục)

## Triển khai

1. Mỗi người thêm vào `.env` thật dòng `AUTH_STAFF_LOGIN_OTP_ENABLED=true` (chuẩn) hoặc `false` (demo). Thiếu biến thì server không khởi động.
2. Đổi giá trị cần khởi động lại server. Docker Compose đã chuyển biến vào container.
3. Triển khai thật phải để `true` (QĐ 3680 Điều 12.8.d).

Tên biến môi trường: `AUTH_STAFF_LOGIN_OTP_ENABLED` (giá trị không phải bí mật).

## Kết quả kiểm thử

- JUnit: 97 ca (nhóm `vn.unipass.auth` + `MailOtpSenderTest` + `TopUpReceiptMailerTest`), 0 lỗi. `StaffLoginOtpOffScenarioTest` 10/10, `IamSeedScenarioTest` 10/10.
- Thủ công M1: khởi động với `false` có WARN `StaffOtpModeNotice`.
- `node scripts/export-openapi.mjs --check`: up to date.
- Chưa chạy lại nhóm clearing, fare, network. Review round 1: 0 Blocker, 0 Major. Round 2 bỏ theo yêu cầu người dùng.
