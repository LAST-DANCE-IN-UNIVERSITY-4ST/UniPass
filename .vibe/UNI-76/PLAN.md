# UNI-76 — PLAN (step 2)

Nguồn: SPECS.md Q1–Q10 (đã duyệt 11/11/2026), srs-01 UP-IAM-12, 21, 23, 26, 27.

## 1. File sửa

| File | Việc |
|---|---|
| `server/src/main/java/vn/unipass/config/AuthProperties.java` | Thêm `@NotNull Boolean staffLoginOtpEnabled` (không mặc định, Q2a) |
| `server/src/main/resources/application.properties` | `unipass.auth.staff-login-otp-enabled=${AUTH_STAFF_LOGIN_OTP_ENABLED}` |
| `server/src/main/java/vn/unipass/service/impl/AuthServiceImpl.java` | `login`: nhân viên + cờ `false` → tạo phiên ngay (`startStaffSessionWithoutOtp`). `verifyLoginOtp`: cờ `false` → `OTP_NOT_AVAILABLE`. `resendLoginOtp`: cờ `false` → không gửi gì, vẫn 200 (giữ cam kết "luôn 200" của Q64b). Log `tblSystemLog` "Staff logged in without OTP" |
| `server/src/main/java/vn/unipass/config/` (một lớp nhỏ hoặc `@PostConstruct` trong `AuthProperties` không phù hợp) | Cảnh báo `WARN` khi khởi động nếu `false` (Q3a): thêm `StaffOtpModeLogger` (ApplicationRunner) |
| `server/src/main/java/vn/unipass/controller/AuthController.java` | Chỉ sửa mô tả OpenAPI của `/login`, `verify-otp`, `resend-otp` (tiếng Anh) |
| `.env.example`, `docker-compose.yml`, `scripts/init-env.mjs` | Thêm tên biến `AUTH_STAFF_LOGIN_OTP_ENABLED` (giá trị mẫu `true`) |
| `server/src/test/java/vn/unipass/auth/AuthScenarioSupport.java` | Ghim `unipass.auth.staff-login-otp-enabled=true` trong `@TestPropertySource` để `.env` của dev không đổi kết quả test |
| `server/src/test/java/vn/unipass/auth/StaffLoginOtpOffScenarioTest.java` (mới) | Ca T1–T6 với cờ `false` |
| `server/src/test/java/vn/unipass/auth/IamSeedScenarioTest.java` | Ca thiếu biến thì không khởi động |
| `docs/api/` | Xuất lại bằng `node scripts/export-openapi.mjs` ở bước 4 |
| Docs (bước 4) | `docs/database/can-cu-qd-3680.md` (12.8.d), `docs/specs/kien/srs-01-dang-nhap.md` (UP-IAM-21), overview UNI-13 (3 chương), `docs/database` "Nhật ký thay đổi thiết kế" của domain đăng nhập nếu có |

Frontend không sửa (Q6a, Q10a). Không đổi schema, không migration. Không thư viện mới. Tôi không sửa `.env`.

## 2. Quyết định nhỏ

- `verify-otp` khi `false` dùng `OTP_NOT_AVAILABLE` (mã lỗi có sẵn, 400), không thêm mã lỗi mới.
- `resend-otp` khi `false` không gửi mail và vẫn trả 200, vì Q64b bắt buộc phản hồi như nhau dù có gửi hay không. Q7(b) "từ chối" được hiểu là không phát mã.
- Khi `false`, thứ tự kiểm giữ như cũ: khóa tài khoản, mật khẩu, trạng thái nhân viên (`rejectIfStaffNotActive`), rồi `recordSuccessfulLogin` + `startSession` (UP-IAM-12, 23, 27).
- `IsVerified` giữ nguyên (Q9a).

## 3. API docs

`/login` mô tả thêm nhánh nhân viên khi tắt OTP; `verify-otp` và `resend-otp` ghi hành vi khi tắt. Xuất `docs/api/chia-duyet.md` ở bước 4.

## 4. Overview paths

`docs/overview/chuong-1-co-so/kien/uni-13-dang-nhap.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-13-dang-nhap.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-13-dang-nhap.md`.
