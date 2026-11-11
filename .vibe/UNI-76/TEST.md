# UNI-76 — TEST (step 2)

Không chạm giá/ví/phân bổ nên không có số liệu khóa. Mọi expected lấy từ SPECS Q1–Q10 và srs-01.

## Scenario (JUnit, Spring + PostgreSQL, `StaffLoginOtpOffScenarioTest`, cờ = false)

| # | Case | Expected | Nguồn | Result |
|---|---|---|---|---|
| T1 | Nhân viên đúng mật khẩu | 200, `otpRequired=false`, có `user`, có cookie `SESSION`, không có mail OTP | Q5, Q6 | Đạt |
| T2 | Nhân viên sai mật khẩu | 401 `LOGIN_FAILED`, `FailedLoginCount` = 1 | Q5, UP-IAM-12 | Đạt |
| T3 | Sai mật khẩu 5 lần rồi đúng | Khóa 15 phút, bị từ chối `ACCOUNT_LOCKED` | Q5, UP-IAM-12 | Đạt |
| T4 | Nhân viên `MustChangePassword=true`, đúng mật khẩu | Có phiên, `user.mustChangePassword=true` | Q5, UP-IAM-27 | Đạt |
| T5 | Nhân viên `DISABLED` | Bị từ chối, không có phiên | Q5 | Đạt |
| T6 | `verify-otp` và `resend-otp` | `verify-otp`: 400 `OTP_NOT_AVAILABLE`; `resend-otp`: 200, không có mail | Q7 | Đạt |
| T7 | Đăng ký hành khách + xác minh | Vẫn gửi OTP `REGISTER`, cần mã | Task, UP-IAM-18 | Đạt |
| T8 | Quên mật khẩu nhân viên | Vẫn gửi OTP `RESET_PASSWORD` | UP-IAM-13 | Đạt |
| T9 | Đúng mật khẩu, `IsVerified` | Không đổi (false) | Q9 | Đạt |
| T10 | Ghi log | `tblSystemLog` có dòng "Staff logged in without OTP" | Q9 | Đạt |
| T11 | Thiếu biến `staff-login-otp-enabled` | Không khởi động, lỗi nêu `staffLoginOtpEnabled` | Q2a | Đạt (T85) |
| T12 | Cờ `true` (hồi quy) | Các ca T15–T33 của UNI-13 vẫn đạt | Q1, UP-IAM-21 | Đạt |

## Lần chạy

Lệnh: `mvnw -B -Dtest='vn.unipass.auth.*Test,MailOtpSenderTest,TopUpReceiptMailerTest' test` (cách chạy ở memory running-server-tests: `.env` BOM, `API_BASE_PATH`, `SEED_WALLET_DEMO=false`, `AUTH_STAFF_LOGIN_OTP_ENABLED=true` export trong shell vì `.env` thật chưa có biến). Kết quả 97 ca, 0 lỗi, gồm `StaffLoginOtpOffScenarioTest` 10/10, `IamSeedScenarioTest` 10/10 (T85 = T11), hồi quy đăng nhập T12 đạt. Chưa chạy lại nhóm clearing/fare/network (không đổi, nền `AuthScenarioSupport` ghim cờ `true`); báo cáo surefire cũ của các nhóm này không phải lần chạy này.

| M1 | Khởi động server với `AUTH_STAFF_LOGIN_OTP_ENABLED=false` | Log có WARN `StaffOtpModeNotice` | Đạt |
