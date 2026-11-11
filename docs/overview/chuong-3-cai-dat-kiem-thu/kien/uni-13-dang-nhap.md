Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-13
Nguồn tham chiếu: `.vibe/UNI-13/SPECS.md` §6, `.vibe/UNI-13/PLAN.md`, `.vibe/UNI-13/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm chức năng đăng nhập

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. UNI-13 chỉ làm backend; giao diện gọi các API ở mục 3.2.2.

### 3.1.2. Backend
Spring Boot 3.4.13, Java 21. Request đi qua bộ lọc của Spring Session (đọc cookie `SESSION`), rồi Spring Security (CSRF, CORS, `SessionCheckFilter`), rồi `AuthController` → `AuthServiceImpl` → repository JPA. Quy tắc thời gian và bộ đếm nằm ở gói `domain.auth`, không phụ thuộc Spring. Luật mật khẩu nằm ở `validator.password`.

### 3.1.3. PostgreSQL
PostgreSQL 16 chạy bằng `docker compose`. Flyway áp V01–V17. Ứng dụng kết nối bằng tài khoản `unipass_app`, không phải chủ lược đồ.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
`pom.xml` thêm `spring-session-jdbc` và `spring-boot-starter-mail`, bỏ `spring-boot-starter-oauth2-resource-server`, `nimbus-jose-jwt`, `jjwt-*`. Cấu hình đọc từ `.env`:
- thời hạn phiên và OTP: `AUTH_*`;
- bật hoặc tắt OTP khi nhân viên đăng nhập: `AUTH_STAFF_LOGIN_OTP_ENABLED` (UNI-76; `true` chuẩn, `false` chỉ để demo; không có giá trị mặc định);
- mail: `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM`;
- CORS: `CORS_ALLOWED_ORIGINS`;
- tài khoản seed: `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD`.

Thiếu một biến thì máy chủ không khởi động (ca T13, T14).

### 3.2.2. Các API

Tiền tố `/api/v1/auth`. Mọi phản hồi theo `ApiResponse<T>`; request đổi dữ liệu cần cookie `XSRF-TOKEN` và header `X-XSRF-TOKEN` cùng giá trị.

| Phương thức | Đường dẫn | Việc | Phản hồi chính |
|---|---|---|---|
| POST | `/login` | Đăng nhập chung bằng email, mật khẩu | Nhân viên: `otpRequired = true`. Hành khách: `otpRequired = false`, thông tin người dùng, cookie phiên 30 ngày |
| POST | `/login/verify-otp` | Nhân viên nhập mã OTP | Thông tin người dùng, cookie phiên không hạn |
| POST | `/login/resend-otp` | Gửi lại mã đăng nhập | Luôn 200 |
| POST | `/register` | Hành khách đăng ký | 200, mã `REGISTER` gửi qua email |
| POST | `/register/verify-otp` | Xác minh email, kèm họ tên | Thông tin người dùng, cookie phiên 30 ngày |
| POST | `/register/resend-otp` | Gửi lại mã đăng ký | 200 hoặc lỗi giới hạn gửi |
| POST | `/forgot-password` | Quên mật khẩu | Luôn cùng một phản hồi |
| POST | `/forgot-password/verify-otp` | Kiểm mã, chưa dùng mã | 200 |
| POST | `/reset-password` | Đặt mật khẩu mới bằng mã | 200, mọi phiên cũ bị xóa |
| GET | `/me` | Người đang đăng nhập, vai trò, quyền | Thông tin người dùng |
| POST | `/logout` | Đăng xuất | 200, cookie bị xóa |
| POST | `/change-password` | Đổi mật khẩu | 200, phiên khác bị xóa |
| GET | `/csrf` | Lấy token CSRF | Tên header và token |

Lỗi nghiệp vụ trả qua `AppException(ErrorCode)` và `GlobalExceptionHandler`: `LOGIN_FAILED` (401), `ACCOUNT_LOCKED`, `ACCOUNT_DISABLED`, `ACCOUNT_PENDING_VERIFICATION`, `PASSWORD_CHANGE_REQUIRED` (403), `OTP_INVALID`, `OTP_EXPIRED`, `OTP_NOT_AVAILABLE`, `OTP_RESEND_TOO_SOON`, `OTP_SEND_LIMIT_EXCEEDED`, `PASSWORD_POLICY_VIOLATION`, `PASSWORD_TOO_LONG` (400), `EMAIL_ALREADY_REGISTERED` (409).

### 3.2.3. Cơ sở dữ liệu và kết nối
- Migration V15 tạo `tblMfaFactor`. V16 tạo hai bảng phiên từ script PostgreSQL của Spring Session JDBC 3.4.7. V17 seed `SYSTEM`, 11 vai trò, 17 quyền, ma trận quyền và năm tổ chức.
- `StaffSeeder` tạo 16 tài khoản nhân viên lúc khởi động, mật khẩu đọc từ `.env` rồi băm BCrypt, và bỏ qua tài khoản đã có.
- URL JDBC có `stringtype=unspecified` để phép so sánh email trên cột `citext` không phân biệt hoa thường.

### 3.2.4. Mẫu email OTP (UNI-52)

Mã OTP được gửi qua cổng `OtpSender`, và bản cài đặt `MailOtpSender` dùng `JavaMailSender` để gửi. UNI-52 chỉ đổi cách trình bày thư, không đổi cổng hay luồng OTP. Mỗi thư là một thư MIME nhiều phần, gồm một bản HTML và một bản văn bản thuần thay thế cho trình đọc thư không hiển thị HTML, mã hóa UTF-8. Phần HTML lấy từ mẫu `server/src/main/resources/mail/otp.html`. Mẫu được dựng bằng bảng và CSS viết trực tiếp trên thẻ, rộng tối đa 600px, và dùng các màu của hệ thống thiết kế UniPass. Lớp `OtpMailTemplate` thay các chỗ trống trong mẫu bằng tiêu đề, câu mở đầu, mã, số phút hiệu lực và câu cảnh báo. Mọi giá trị đều được thoát ký tự HTML trước khi đưa vào. Số phút đọc từ `AUTH_OTP_TTL` trong `.env`, không viết cứng trong mã. Tiêu đề và hai câu riêng thay đổi theo mục đích của mã:

| Mục đích | Tiêu đề | Câu cuối thư |
|---|---|---|
| Đăng ký | [UniPass] Mã xác minh đăng ký tài khoản | Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi. |
| Đăng nhập nhân viên | [UniPass] Mã xác thực đăng nhập | Nếu không phải bạn đăng nhập, mật khẩu của bạn có thể đã bị lộ — hãy đổi mật khẩu ngay. |
| Quên mật khẩu | [UniPass] Mã đặt lại mật khẩu | Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi. |

Thư chỉ viết bằng tiếng Việt và chào chung "Xin chào,", vì cổng `OtpSender` không mang họ tên hay ngôn ngữ của người dùng. Thư không chứa ảnh hay thông tin liên hệ hỗ trợ.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Windows 11, JDK 21, PostgreSQL 16 (`postgres:16-alpine`) và Mailpit v1.31.4 chạy bằng Docker. Test kịch bản dùng database riêng `unipass_auth_test`, tạo mới mỗi lần chạy. Lệnh: `.\mvnw.cmd -B clean test` sau khi nạp `.env`. Kết quả ngày 23/10/2026: **120/120 test đạt**.

**Ca kịch bản (84 ca, TEST.md):**

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Migration và seed | T1–T14 | Bảng mới, email duy nhất toàn hệ thống, ràng buộc OTP, 11 vai trò, 17 quyền, 16 nhân viên, không có mật khẩu trong mã nguồn, thiếu cấu hình thì không khởi động | Đạt |
| Đăng nhập, nhánh nhân viên | T15–T23 | Mật khẩu đúng thì gửi OTP, chưa có phiên; sai 5 lần khóa 15 phút; email lạ và sai mật khẩu trả cùng phản hồi; `system` bị từ chối | Đạt |
| OTP đăng nhập | T24–T33 | Đúng mã trong 3 phút tạo phiên 1800 giây; mã quá hạn; sai mã 5 lần khóa; gửi lại 60 giây và 5 lần/15 phút; đăng nhập nơi khác xóa phiên cũ | Đạt |
| Phiên và phân quyền | T34–T43 | Không có hoặc giả cookie bị 401; đăng xuất thu hồi ngay; thiếu CSRF bị 403; 31 phút không thao tác, quá 8 giờ thì hết phiên; vai trò hết hạn không có quyền | Đạt |
| Đổi mật khẩu | T44–T47 | Lần đầu đổi mật khẩu; mật khẩu hiện tại sai; trùng mật khẩu cũ; mật khẩu yếu | Đạt |
| Đăng ký hành khách | T48–T62 | Đăng ký, xác minh tạo hồ sơ `EMAIL_OTP`, đăng ký lại sau 24 giờ, email nhân viên bị từ chối, chính sách mật khẩu, gửi lại mã | Đạt |
| Đăng nhập, nhánh hành khách | T63–T69 | Không cần OTP, cookie 30 ngày, nhiều phiên cùng lúc, phiên quá 30 ngày hết hạn, đổi mật khẩu xóa phiên khác | Đạt |
| Quên và đặt lại mật khẩu | T70–T82 | Cùng phản hồi dù email có hay không, giới hạn gửi, mã đặt lại thay mã đăng nhập, mã dùng một lần, đặt lại mở khóa và xóa mọi phiên | Đạt |
| Thủ công | T83, T84 | Mail OTP thật hiện trong Mailpit; đổi thời hạn phiên trong `.env` không cần sửa code | Đạt |

**Kiểm thử đơn vị (26 hàng U, 29 test JUnit, không khởi động Spring):**

| Lớp | Ca | Kết quả |
|---|---|---|
| `PasswordValidator` | U1–U7 | Đạt |
| `EmailAddress` | U8 | Đạt |
| `OtpState` | U9–U17 | Đạt |
| `LoginAttempts` | U18–U21 | Đạt |
| `SessionLifetime` | U22–U23 | Đạt |
| `RoleGrantValidity` | U24–U26 | Đạt |

**Bổ sung UNI-52 (mẫu email OTP, ngày 29/10/2026):** thêm 11 test JUnit không khởi động Spring. `OtpMailTemplateTest` (U1–U6) kiểm tra tiêu đề và câu riêng của từng mục đích, mã và số phút có mặt ở cả hai bản thư, số phút lấy theo cấu hình, giá trị được thoát ký tự HTML, mẫu không còn chỗ trống chưa thay và không có ảnh. `MailOtpSenderTest` (U7) kiểm tra thư gửi đi có đúng người nhận, người gửi và tiêu đề, và có cả phần `text/plain` lẫn `text/html`. Chạy lại 83 ca kịch bản đăng nhập, tất cả đạt. Cả bộ test của máy chủ đạt 382/382. Ba thư mẫu gửi vào Mailpit hiển thị đúng tiêu đề tiếng Việt, và công cụ kiểm tra HTML của Mailpit chấm 91,6%.

**Bổ sung UNI-76 (tắt OTP đăng nhập nhân viên, ngày 11/11/2026):** thêm `StaffLoginOtpOffScenarioTest` (T1–T10, cờ `false`: có phiên ngay, sai mật khẩu và khóa vẫn tính, ép đổi mật khẩu, tài khoản vô hiệu bị từ chối, `verify-otp` trả `OTP_NOT_AVAILABLE`, `resend-otp` không gửi, đăng ký và quên mật khẩu vẫn cần OTP, `IsVerified` giữ nguyên, có ghi log) và T85 trong `IamSeedScenarioTest` (thiếu biến thì không khởi động). Chạy lại nhóm test đăng nhập cùng hai test mail: 97 ca, tất cả đạt.

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`.

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| Migration, seed | V15, V16, V17, `StaffSeeder` | T1–T14 | Đạt |
| Cấu hình từ `.env`, mail | `AuthProperties`, `MailOtpSender` | T13, T83, T84 | Đạt |
| Mẫu email OTP (UNI-52) | `OtpMailTemplate`, `mail/otp.html`, `MailOtpSender` | UNI-52 U1–U7, T1, T2, T3 (máy kiểm) | Đạt |
| Luật OTP, khóa, mật khẩu | `OtpState`, `LoginAttempts`, `PasswordValidator` | U1–U21 | Đạt |
| Phiên, cookie, xóa phiên | `SessionConfig`, `UserSessionServiceImpl`, `SessionCheckFilter` | U22–U23, T24, T33, T36, T38, T39, T56, T63, T67 | Đạt |
| Kiểm quyền mỗi request | `SessionCheckFilter`, `CurrentUserServiceImpl` | U24–U26, T35, T41, T42 | Đạt |
| Đăng nhập chung, OTP nhân viên | `AuthController`, `AuthServiceImpl.login`, `verifyLoginOtp`, `resendLoginOtp` | T15–T33, T63–T68 | Đạt |
| Đăng ký hành khách | `AuthServiceImpl.register`, `verifyRegistration`, `resendRegistrationOtp` | T48–T62 | Đạt |
| Quên, đặt lại, đổi mật khẩu | `AuthServiceImpl.requestPasswordReset`, `verifyPasswordResetOtp`, `resetPassword`, `changePassword` | T44–T47, T69–T82 | Đạt |

## 3.5. Các giao diện kết quả
Spec không nêu phần này. UNI-13 chỉ làm backend.

Kết đoạn: 84 ca kịch bản và 26 hàng kiểm thử đơn vị của chức năng đăng nhập đều đạt trên PostgreSQL và Mailpit thật, và mã khớp spec srs-01 v0.5 ở phạm vi UNI-13.
