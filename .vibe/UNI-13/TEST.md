# Tests: UNI-13

Status: `APPROVED` («approve 2», 19/10/2026)

Cases below are generated from the spec. Leave Result empty until step 4.

Thời gian trong ca viết dạng `t0` (một mốc cố định do `Clock` giả đặt) cộng khoảng. Không có mốc ngay biên mà spec không nói rõ bên nào (hết hạn OTP đúng 3 phút, hết khóa đúng 15 phút, chờ đúng 60 giây).

Mật khẩu dùng trong ca: `Password@123` (N7, hợp lệ theo N2), `NewPass@2026` (mật khẩu mới hợp lệ theo N2), `WrongPass@1` (mật khẩu sai, hợp lệ về dạng).

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | B17, UP-IAM-02, P18 | function | Tài khoản `clearing.approver.fmc@unipass.test` `ACTIVE`, đếm 0. `StartSignIn` với `WrongPass@1` | `WrongPassword`, `remainingAttempts = 4`, không có token, không gửi OTP |Đạt (19/10/2026) |
| T2 | B18, UP-IAM-12, srs-01 §4 | function | Sai mật khẩu 5 lần liên tiếp, lần thứ 5 lúc `t0`; ngay sau đó nhập `Password@123` | Lần thứ 5 và lần nhập đúng đều `AccountLocked`, `lockedUntil = t0 + 15 phút` |Đạt (19/10/2026) |
| T3 | B18, UP-IAM-12, srs-01 §4 | function | Như T2, rồi lúc `t0 + 16 phút` nhập `Password@123` | Không bị khóa; nhân viên nhận `OtpSent`; `FailedLoginCount = 0` |Đạt (19/10/2026) |
| T4 | B18, Q-A9 | function | Như T2, rồi lúc `t0 + 16 phút` nhập `WrongPass@1` một lần | `WrongPassword`, `remainingAttempts = 4` (đếm lại từ 0), không bị khóa |Đạt (19/10/2026) |
| T5 | B21, B22, B23, Q-A13.2, N4 | function | `clearing.approver.fmc@unipass.test` nhập `Password@123`, rồi `CompleteStaffSignIn` với mã `OtpSender` giả nhận được | Bước 1: `OtpSent`, `OtpSender` giả nhận 1 mã 6 chữ số gửi tới `clearing.approver.fmc@unipass.test`, chưa có token. Bước 2: token có `sub` = id tài khoản, `roles = [CLEARING_APPROVER]`, `org` = id tổ chức `FMC` |Đạt (19/10/2026) |
| T6 | B21, N4 | function | Hành khách `ACTIVE` `+84912345678` nhập `Password@123` | Trả token ngay; `OtpSender` giả không nhận mã nào |Đạt (19/10/2026) |
| T7 | B29, UP-IAM-13, srs-01 §4 | function | Tài khoản bị khóa như T2. `RequestPasswordReset`, rồi `ResetPassword` với mã đúng và `NewPass@2026` lúc `t0 + 1 phút`; sau đó `StartSignIn` với `NewPass@2026` | Đặt lại thành công; `LockedUntil` trống, `FailedLoginCount = 0`; đăng nhập bằng `NewPass@2026` nhận `OtpSent` (không `AccountLocked`) |Đạt (19/10/2026) |
| T8 | B29, UP-IAM-13, srs-01 §4 | function | Mã đặt lại phát lúc `t1`; `ResetPassword` với mã đúng lúc `t1 + 3 phút 1 giây` | `OtpExpired`; mật khẩu không đổi |Đạt (19/10/2026) |
| T9 | B26, B29, UP-IAM-13, srs-01 §4 | function | Mã đặt lại phát; nhập mã sai 5 lần; rồi nhập mã đúng | 4 lần đầu `OtpWrong` với `remainingAttempts` 4, 3, 2, 1; lần 5 `OtpWrong` `remainingAttempts = 0`; mã đúng sau đó `OtpNotPending` |Đạt (19/10/2026) |
| T10 | B26, B29, srs-01 §4 | function | Đặt lại thành công như T7, rồi gọi `ResetPassword` lần nữa với cùng mã | `OtpNotPending` |Đạt (19/10/2026) |
| T11 | B6, P5, UP-IAM-06 | function | Flyway lên DB trống | Có đúng 1 dòng `UserAccountId = 00000000-0000-7000-8000-000000000001`, `UserType = SERVICE`, `LoginIdentifier = system`, `Status = DISABLED`, `PasswordHash` NULL |Đạt (19/10/2026) |
| T12 | B8, B9, UP-IAM-15, P6 | function | Flyway lên DB trống | 10 vai trò; `RoleScopeType = ORGANIZATION` đúng cho `OPERATOR_STAFF`, `OPERATOR_ACCOUNTANT`; 15 quyền; `IsSensitive = true` đúng cho `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE`, `USER_ROLE:ASSIGN`; 28 dòng `tblRolePermission` khớp bảng PLAN §3; `SYS_ADMIN` không có `SETTLEMENT:APPROVE` |Đạt (19/10/2026) |
| T13 | B7, P2 | function | Flyway lên DB trống | 5 tổ chức `FMC` (`CLEARING_CENTER`), `SXD_HN` (`REGULATOR`), `STC_HN` (`FINANCE_AUTHORITY`), `TRANSERCO` (`BUS_OPERATOR`), `HANOI_METRO` (`METRO_OPERATOR`); `IsSettlementParty = true` chỉ ở `TRANSERCO`, `HANOI_METRO` |Đạt (19/10/2026) |
| T14 | B2, B3, B4, B5, P17 | function | Trên DB đã migrate: (a) chèn `tblMfaFactor` có `OtpHash`, không có `OtpExpiresAt`; (b) chèn hai dòng `EMAIL_OTP` cho cùng tài khoản; (c) chèn `tblUserAccount` `STAFF` `PENDING`; (d) chèn `PASSENGER` `PENDING`; (e) xóa tài khoản có một `tblMfaFactor` | (a), (b), (c) bị từ chối; (d) được nhận; (e) dòng `tblMfaFactor` bị xóa theo |Đạt (19/10/2026) |
| T15 | B11, B12, UP-IAM-17, srs-01 §4 | function | Store giả rỗng; `SeedStaffAccounts` với danh sách PLAN §4 và mật khẩu `Password@123`; rồi `StartSignIn` từng định danh với `Password@123` | 11 tài khoản `STAFF` `ACTIVE`, mỗi tài khoản có 1 `tblStaff` đúng tổ chức, 1 `EMAIL_OTP` `IsVerified = true`, đúng vai trò ở PLAN §4; vai trò `ORGANIZATION` có `OrganizationId` = tổ chức nhân viên; cả 11 lần đăng nhập đều `OtpSent` |Đạt (19/10/2026) |
| T16 | B12, UP-IAM-02, srs-01 §4 | function | Sau T15 | `PasswordHash` của mỗi tài khoản là chuỗi BCrypt (bắt đầu bằng `$2`), khác `Password@123` |Đạt (19/10/2026) |
| T17 | P4 | function | Sau T15, đổi mật khẩu một tài khoản thành `NewPass@2026` bằng `ResetPassword`, rồi chạy `SeedStaffAccounts` lần nữa | Vẫn 11 tài khoản; tài khoản đã đổi đăng nhập bằng `NewPass@2026` được, bằng `Password@123` thì `WrongPassword` |Đạt (19/10/2026) |
| T18 | B1, V13 quyền mặc định | function | Flyway lên DB trống; `SET ROLE unipass_app` | `unipass_app` có `SELECT`, `INSERT`, `UPDATE`, `DELETE` trên `tblMfaFactor` |Đạt (19/10/2026) |
| T19 | B14, UP-IAM-05, srs-01 §4 | function | Seed một kế toán thuộc `TRANSERCO` với vai trò `OPERATOR_ACCOUNTANT` kèm tổ chức `HANOI_METRO` | `RoleAssignmentRejected`; tài khoản đó không có dòng `tblUserRole` nào |Đạt (19/10/2026) |
| T20 | B15, UP-IAM-08, srs-01 §4 | function | Seed một nhân viên `FMC` có `CLEARING_OPERATOR`, rồi gán thêm `CLEARING_APPROVER` | `RoleAssignmentRejected`; chỉ còn `CLEARING_OPERATOR` |Đạt (19/10/2026) |
| T21 | B15, UP-IAM-08 | function | Ngược T20: đang giữ `CLEARING_APPROVER`, gán thêm `CLEARING_OPERATOR` | `RoleAssignmentRejected` |Đạt (19/10/2026) |
| T22 | B32, B33a, UP-IAM-18, UP-IAM-17, P22, srs-01 §4 | function | `RegisterPassenger` (`0912345678`, `khach@example.com`, `Password@123`); `VerifyPassengerRegistration` với mã nhận được; rồi `StartSignIn` (`+84912345678`, `Password@123`) | Tài khoản `UserType = PASSENGER`, `ACTIVE`; có vai trò `PASSENGER` với `GrantedBy` = `00000000-0000-7000-8000-000000000001`; `EMAIL_OTP.IsVerified = true`; đăng nhập trả token | Thay bởi T63, T65 (spec đổi §4.9) |
| T23 | B16, B33a, UP-IAM-18, srs-01 §4 | function | `RegisterPassenger` như T22, không xác minh, rồi `StartSignIn` | `AccountPending`; tài khoản còn `PENDING` |Đạt (19/10/2026) |
| T24 | B35, UP-IAM-09, srs-01 §4 | function | Nhân viên có `CLEARING_APPROVER` với `ValidTo = t0 − 1 giây`; `AuthZ.hasPermission(SETTLEMENT:APPROVE)` lúc `t0` | `false` |Đạt (19/10/2026) |
| T25 | B33, UP-IAM-04, srs-01 §4 | function | `staff.transerco@unipass.test` (`OPERATOR_STAFF`); `AuthZ.requirePermission(SETTLEMENT:APPROVE)` | `PermissionDenied` |Đạt (19/10/2026) |
| T26 | B34, UP-IAM-05, Q34 | function | `accountant.transerco@unipass.test`; `AuthZ.organizationScope()` | Id tổ chức `TRANSERCO` |Đạt (19/10/2026) |
| T27 | B24, Q-A20, P19 | function | Hành khách đăng nhập lúc `t0` (token A), rồi lúc `t0 + 1 phút` (token B); `AuthenticateSession` với claim của A, rồi của B | A: `SessionReplaced`. B: trả `AuthenticatedUser` của tài khoản |Đạt (19/10/2026) |
| T28 | B30, Q-A12, N2 | function | `RegisterPassenger` với `Password123` (thiếu ký tự đặc biệt); `ResetPassword` với `Pass@1a` (7 ký tự) | Cả hai `WeakPassword`; không tạo tài khoản, mật khẩu cũ không đổi |Đạt (19/10/2026) |
| T29 | P10, B45 (Q-A53 sửa 20/10/2026) | function | `RequestPasswordReset` lúc `t0`, rồi lần nữa lúc `t0 + 59 giây` | Lần 2 không ném lỗi; `OtpSender` giả chỉ nhận 1 mã. (Trước 20/10/2026: lần 2 `OtpResendTooSoon`, Đạt 19/10/2026) | Đạt (20/10/2026) |
| T30 | P10 | function | `RequestPasswordReset` với `khongco@unipass.test` (không có tài khoản) | Không lỗi; `OtpSender` giả không nhận mã nào |Đạt (19/10/2026) |
| T31 | B19, Q-A19, P18 | function | `POST /auth/sign-in`, use case ném `AccountLocked(t0 + 15 phút)`; rồi ném `WrongPassword(4)` | Lần 1: 423, body có `lockedUntil` và lý do «khóa do nhập sai mật khẩu 5 lần liên tiếp». Lần 2: 401, body `remainingAttempts = 4` |Đạt (19/10/2026) |
| T32 | B20, P5 | function | `StartSignIn` (`system`, `Password@123`) | `AccountDisabled` |Đạt (19/10/2026) |
| T33 | P9 | function | Nhân viên nhận mã `LOGIN` từ `StartSignIn`; gọi `ResetPassword` với mã đó và `NewPass@2026` | Bị từ chối (`OtpWrong` hoặc `OtpNotPending`); mật khẩu không đổi |Đạt (19/10/2026) |
| T34 | N5 | function | Nhân viên có `tblStaff.IsActive = false`, nhập `Password@123` | `OtpSent` (không bị chặn) |Đạt (19/10/2026) |
| T35 | P12, P22, Q-A23 | function | `RegisterPassenger` (`0912345678`, `khach@example.com`, `Password@123`) | `LoginIdentifier = +84912345678`; `SMS_OTP` với `Destination = +84912345678`; `EMAIL_OTP` với `Destination = khach@example.com`; `OtpSender` giả nhận 1 mã cho `EMAIL_OTP`, `khach@example.com` | Thay bởi T61, T62 |
| T36 | P12 | function | Như T22 đã `ACTIVE`; `RegisterPassenger` lại với `0912345678` | `IdentifierTaken` | Thay bởi T69 |
| T37 | P12, P10 | function | `RegisterPassenger` lúc `t0` (mã M1); lại lúc `t0 + 61 giây` (mã M2); `VerifyPassengerRegistration` với M1, rồi M2 | M1: `OtpWrong`; M2: thành công, tài khoản `ACTIVE` | Thay bởi T70 |
| T38 | B22, UP-IAM-14, srs-01 §4 | function | `GET /auth/me` với token ký đúng khóa, `exp` = 1 giây trước lúc gọi | 401 |Đạt (19/10/2026) |
| T39 | B24, P18, P19 | function | `GET /auth/me` với token hợp lệ; `AuthenticateSession` (mock) ném `SessionReplaced` | 401, body `code = SESSION_REPLACED`, «Tài khoản đã đăng nhập ở thiết bị khác» |Đạt (19/10/2026) |
| T40 | B36 | function | `GET /auth/me` với token hợp lệ của `accountant.transerco@unipass.test` | 200, `roles = [OPERATOR_ACCOUNTANT]`, `organizationId` = id `TRANSERCO` |Đạt (19/10/2026) |
| T41 | B22 | function | `GET /auth/me` không có header `Authorization` | 401 |Đạt (19/10/2026) |
| T42 | B28, UP-IAM-16, P16, srs-01 §4 | function | `MailOtpSender` với `OTP_DEV_MAILBOX = dev-box@unipass.test`, gửi mã `000123` cho `EMAIL_OTP` `khach@example.com`, rồi cho `SMS_OTP` `+84912345678` | Hai thư, cả hai gửi tới `dev-box@unipass.test`, không tới `khach@example.com` hay số điện thoại; nội dung có `000123`; tiêu đề có `Destination` gốc |Đạt (19/10/2026) |
| T43 | B10, UP-IAM-17, srs-01 §4 | function | `git grep` chuỗi `Password@123` và tiền tố BCrypt `$2a$`, `$2b$`, `$2y$` trên migration và mã nguồn chính (trừ `.env.example`) | Không có kết quả |Đạt (19/10/2026) |

Không có ca cho dòng srs-01 §4 «Đăng xuất rồi mở lại màn hình»: đó là màn hình Next.js, ngoài UNI-13 (Q-A1). Không có ca UP-IAM-07, UP-IAM-10, UP-IAM-11 (SPECS §2).

### Lần chạy ca kịch bản (bước 4, 19/10/2026)

| Lần | File | Kết quả | Ghi chú |
|---|---|---|---|
| 1 | `SignInScenarioTest`, `AuthControllerTest`, `IamMigrationTest`, `MailOtpSenderTest`, `SchemaMigrationTest` | 48/49 đạt; T28 lỗi `OtpResendTooSoon` | Lỗi ở test, không ở mã: test kiểm «mật khẩu cũ không đổi» bằng cách đăng nhập lại ngay, và lần đăng nhập đó xin mã LOGIN trong vòng 60 giây sau mã đặt lại, nên đụng luật P10. Sửa test: kiểm `PasswordHash` không đổi. Kết quả mong đợi của T28 giữ nguyên |
| 2 | như trên | 49/49 đạt | PostgreSQL 16 của `docker compose` |
| — | T43: tìm `Password@123` và `$2a$`/`$2b$`/`$2y$` trong `server/src/main` | Không có kết quả | Chuỗi chỉ có trong test, tài liệu và `.env.example` |

### Chạy thử ứng dụng (ngoài ca, 19/10/2026)

Khởi động API một lần trên DB tạm `unipass_smoke` (đã xóa sau đó): Hibernate `ddl-auto=validate` qua, seed tạo 11 tài khoản `STAFF` mật khẩu BCrypt, 11 `tblStaff`, 11 `EMAIL_OTP` đã xác minh, 11 `tblUserRole` (hai vai trò tổ chức có `OrganizationId`). Phát hiện một lỗi: email gõ chữ hoa không tìm thấy tài khoản, vì Hibernate gửi tham số `varchar` nên PostgreSQL so `citext` như `text`. Đã sửa `LoginIdentifiers.normalize` (chữ thường cho email), chạy lại toàn bộ test 97/97 và chạy thử lại: email chữ hoa trả `WRONG_PASSWORD` với `remainingAttempts = 4`. Mật khẩu đúng của nhân viên trả 500 ở lần chạy thử vì không có SMTP (đúng dự đoán; cần hộp mail dev thật).

## Generated cases — bổ sung Swagger và demo (SPECS §4.4, §4.5)

Duyệt cùng «approve 2» (19/10/2026). T49 chỉ làm khi Q-A27 chọn cách (1).

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T44 | B37, Q-A25 | function | `SWAGGER_ENABLED=true`; `GET /v3/api-docs` không có token | 200, JSON OpenAPI 3 có đủ 7 đường dẫn: `/auth/sign-in`, `/auth/sign-in/verify`, `/auth/password-resets`, `/auth/password-resets/confirm`, `/auth/registrations`, `/auth/registrations/verify`, `/auth/me` |Đạt (19/10/2026) |
| T45 | B38, UP-IAM-14 | function | Như T44 | `components.securitySchemes.bearerAuth` có `type = http`, `scheme = bearer`, `bearerFormat = JWT`; `GET /auth/me` có `security` chứa `bearerAuth`; `POST /auth/sign-in` không có `security` |Đạt (19/10/2026) |
| T46 | B37, Q-A25 | function | `SWAGGER_ENABLED=true`; `GET /swagger-ui/index.html` không có token | 200, HTML |Đạt (19/10/2026) |
| T47 | Q-A25 | function | `SWAGGER_ENABLED=false`; `GET /v3/api-docs` và `GET /swagger-ui/index.html` không có token | Cả hai 404 |Đạt (19/10/2026) |
| T48 | Q-A26, P18 | function | Như T44 | Mỗi operation trong 7 đường dẫn có `summary` không rỗng; `POST /auth/sign-in` liệt kê các mã `200`, `400`, `401`, `403`, `423`, `429`; `GET /auth/me` liệt kê `200`, `401` |Đạt (19/10/2026) |
| T49 | Q-A27 (chỉ khi chọn 1), UP-IAM-16 | function | `LogOtpSender` gửi mã `000123` cho `EMAIL_OTP` `khach@example.com` | Một dòng log mức WARN có `DEMO ONLY`, `000123`, `khach@example.com`; không gọi `JavaMailSender` |Không làm: Q-A27 chưa có câu trả lời |
| T50 | B39 | function | Đọc `.env.example` | Mọi biến mà `application.properties` và `docker-compose.yml` dùng đều có giá trị khác rỗng; `JWT_SECRET`, `OTP_HASH_SECRET` giải base64 ra ≥ 32 byte (ý «khác `.env`» bỏ theo «T50 chọn b», 20/10/2026) | Đạt (20/10/2026, sau khi bỏ ý «khác `.env`» theo «T50 chọn b»; lần trước hỏng 2 test vì `.env` máy dùng khóa demo) |

Không có hành vi unit mới cho Swagger: phần này là cấu hình và chú thích, quy tắc nghiệp vụ không đổi. Nếu Q-A27 chọn (1), hành vi duy nhất là T49.

## Generated cases — bổ sung Mailpit (SPECS §4.6, Q-A28)

Duyệt cùng «approve 2» (19/10/2026).

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T51 | Q-A28, UP-IAM-16 | function | Mailpit chạy ở `localhost:1025`/`8025`; `MailOtpSender` với `OTP_DEV_MAILBOX = dev-box@unipass.test`, SMTP auth + STARTTLS bật, gửi mã `000123` mục đích `LOGIN` cho `EMAIL_OTP` `clearing.approver.fmc@unipass.test` | Mailpit có đúng một thư mới: người nhận `dev-box@unipass.test`, tiêu đề chứa `clearing.approver.fmc@unipass.test`, nội dung chứa `000123` |Đạt (20/10/2026) |
| T52 | Q-A28, B39 | function | Đọc `docker-compose.yml` và `.env.example` | Compose có service `mailpit` dùng `axllent/mailpit:v1.31.4`, mở cổng `1025` và `8025`; service `server` có `MAIL_HOST: mailpit`; `.env.example` có `MAIL_PORT=1025` |Đạt (20/10/2026) |
| T53 | Q-A28, UP-IAM-20 | function | `docker compose up -d` trên DB đã chạy được; `POST /auth/sign-in` với `clearing.approver.fmc@unipass.test` / `Password@123`; đọc mã ở Mailpit; `POST /auth/sign-in/verify` | Bước 1: 200, `otpRequired = true`. Mailpit có thư chứa mã 6 số. Bước 2: 200, có `accessToken`. `GET /auth/me` với token: 200, `roles = [CLEARING_APPROVER]` |Đạt (20/10/2026) |

## Generated cases — luồng đăng ký 6 bước (SPECS §4.6–§4.9, PLAN §13)

Ca cũ bị thay vì spec đổi (không chạy lại với kết quả cũ): T22 → T63, T65; T35 → T61, T62; T36 → T69; T37 → T70; T54–T58, T60 (bản §12) → T61–T63, T72–T73, T76. T23 giữ ý nghĩa, đầu vào đổi sang `method = PHONE`. T6, T27, T28 giữ kết quả, chỉ đổi cách tạo hành khách.

Duyệt cùng «approve 2» (20/10/2026).

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T61 | Q-A39 | function | `register(EMAIL, "Khach@Example.com", Password@123)` | Tài khoản `PASSENGER` `PENDING`, `LoginIdentifier = khach@example.com`; đúng một yếu tố `EMAIL_OTP`, `Destination = khach@example.com`; `OtpSender` nhận 1 tin `EMAIL_OTP`, mục đích `REGISTER` |Đạt (20/10/2026) |
| T62 | Q-A39 | function | `register(PHONE, "0912345678", Password@123)` | `LoginIdentifier = +84912345678`; đúng một yếu tố `SMS_OTP`; `OtpSender` nhận 1 tin `SMS_OTP` tới `+84912345678` |Đạt (20/10/2026) |
| T63 | Q-A44 | function | Như T62 rồi `verify(PHONE, "0912345678", mã)` | Trả access token có `sub` = id tài khoản, `roles = [PASSENGER]`; tài khoản `ACTIVE`; vai trò `PASSENGER` do `SYSTEM` cấp; `SMS_OTP.IsVerified = true`; chưa có `tblPassenger` |Đạt (20/10/2026) |
| T64 | Q-A44 | function | Như T63, không lưu hồ sơ, rồi `signIn("+84912345678", Password@123)` | Trả token (đăng nhập được khi chưa có hồ sơ) |Đạt (20/10/2026) |
| T65 | Q-A41, Q-A37, Q-A35 | function | Hành khách đăng ký bằng số (T63); `save(id, {fullName "Nguyễn Văn A", dateOfBirth 2000-01-15})` | Một hồ sơ: `UserAccountId` = tài khoản, `FullName`, `DateOfBirth` đúng, `VerificationLevel = PHONE_OTP`, `Status = ACTIVE`, `PreferredLanguage = vi`, `Email` trống; số điện thoại trong hồ sơ giải mã ra `+84912345678`, `PhoneHash` = hash của `+84912345678` |Đạt (20/10/2026) |
| T66 | Q-A37, Q-A41 | function | Hành khách đăng ký bằng email `khach@example.com`; `save(id, {fullName, dateOfBirth})` | `VerificationLevel = NONE`; `Email = khach@example.com`; `PhoneNumberEnc`, `PhoneHash` trống |Đạt (20/10/2026) |
| T67 | Q-A44 | function | Sau T65, `save(id, {fullName "Nguyễn Văn B", dateOfBirth 2000-01-15, gender MALE})` | Cùng `PassengerId`; `FullName = Nguyễn Văn B`, `Gender = MALE`; `VerificationLevel` vẫn `PHONE_OTP` |Đạt (20/10/2026) |
| T68 | Q-A41 | function | Lần lưu đầu: (a) không có `fullName`; (b) `dateOfBirth` = ngày mai; (c) `gender = X`; (d) `preferredLanguage = fr` | Cả bốn `InvalidProfile`; không tạo hồ sơ |Đạt (20/10/2026) |
| T69 | Q-A39 | function | Sau T63, `register(PHONE, "0912345678", …)` | `IdentifierTaken` |Đạt (20/10/2026) |
| T70 | Q-A44, P10 | function | `register(PHONE, …)` lúc `t0` (M1); lại lúc `t0 + 61 giây` (M2); verify với M1, rồi M2 | M1: `OtpWrong`; M2: thành công |Đạt (20/10/2026) |
| T71 | Q-A39 | function | `register(EMAIL, "0912345678", …)`; `register(PHONE, "khach@example.com", …)` | `InvalidEmail`; `InvalidPhoneNumber` |Đạt (20/10/2026) |
| T72 | Q-A43 | function | Hành khách đăng ký bằng số, `ACTIVE`; `request("+84912345678")`; `reset("+84912345678", mã, NewPass@2026)`; đăng nhập bằng mật khẩu mới | Tin `SMS_OTP` mục đích `PASSWORD_RESET`; đăng nhập trả token |Đạt (20/10/2026) |
| T73 | Q-A43 | function | Hành khách đăng ký bằng email, `ACTIVE`; `request("khach@example.com")` | Tin `EMAIL_OTP` mục đích `PASSWORD_RESET` tới `khach@example.com` |Đạt (20/10/2026) |
| T74 | Q-A43 | function | Nhân viên `request("clearing.approver.fmc@unipass.test")` | Tin `EMAIL_OTP` (không đổi so với T7) |Đạt (20/10/2026) |
| T75 | Q-A44, UP-IAM-04 | function | HTTP: `GET /auth/me/profile` không token; với token nhân viên; với token hành khách chưa có hồ sơ | 401; 403 `NOT_A_PASSENGER`; 404 `PROFILE_NOT_FOUND` |Đạt (20/10/2026) |
| T76 | 13.1 | function | HTTP: `POST /auth/registrations` với `"method": "FAX"`; `POST /auth/registrations/verify` hợp lệ (use case giả trả token) | 400; 200 có `accessToken` |Đạt (20/10/2026) |

| T77 | Q-A47 | function | Hành khách đăng ký bằng email `khach@example.com`, `ACTIVE`; `StartContactLink(id, PHONE, "0987654321")` | `OtpSender` nhận 1 tin `SMS_OTP` tới `+84987654321`, mục đích `LINK_CONTACT`; yếu tố `SMS_OTP` chưa xác minh |Đạt (20/10/2026) |
| T78 | Q-A46, Q-A47 | function | Sau T77, `VerifyContactLink(id, PHONE, mã)`; rồi `signIn("0987654321", Password@123)` và `signIn("khach@example.com", Password@123)` | `SMS_OTP` đã xác minh; cả hai lần đăng nhập trả token của cùng tài khoản |Đạt (20/10/2026) |
| T79 | Q-A47, Q-A37, Q-A49 | function | Hành khách đăng ký bằng email đã có hồ sơ (`NONE`); liên kết và xác minh số `0987654321` | Hồ sơ: số giải mã ra `+84987654321`, `PhoneHash` = hash của số đó, `VerificationLevel = PHONE_OTP` |Đạt (20/10/2026) |
| T80 | Q-A45, Q-A47 | function | Tài khoản A đăng ký bằng số `0912345678` (`ACTIVE`); tài khoản B (đăng ký bằng email) gọi `StartContactLink(B, PHONE, "0912345678")` | `ContactTaken`; không gửi mã |Đạt (20/10/2026) |
| T81 | Q-A47, Q-A48 | function | Hành khách đăng ký bằng số gọi `StartContactLink(id, PHONE, "0987654321")`; hành khách đã liên kết email gọi lại `StartContactLink(id, EMAIL, "khac@example.com")` | Cả hai `MethodAlreadyLinked` |Đạt (20/10/2026) |
| T82 | Q-A45 | function | Tài khoản B đã liên kết số `0987654321` (T78); người khác `register(PHONE, "0987654321", …)` | `IdentifierTaken` |Đạt (20/10/2026) |
| T83 | Q-A50 | function | Sau T78, `request("0987654321")`; `reset("0987654321", mã, NewPass@2026)`; đăng nhập bằng email với mật khẩu mới | Tin `SMS_OTP` mục đích `PASSWORD_RESET` tới `+84987654321`; đăng nhập trả token |Đạt (20/10/2026) |
| T84 | Q-A49 | function | HTTP: `PUT /auth/me/profile` với thân có thêm `"email": "x@example.com"` | 200; `email` trong hồ sơ không đổi (trường thừa bị bỏ qua) |Đạt (20/10/2026) |
| T85 | Q-A47 | function | HTTP: `POST /auth/me/contacts` với token nhân viên; không có token | 403 `NOT_A_PASSENGER`; 401 |Đạt (20/10/2026) |
Ca giữ từ §12, đổi đầu vào: T59 (thư `[SMS]`/`[EMAIL]`), T51–T53 (Mailpit; T53 chạy tay cả 6 bước với hai phương thức).


## Generated cases — quên mật khẩu 3 bước (SPECS §4.11, PLAN §14)

Các ca cũ T7–T10, T17, T28, T33, T72, T83 giữ kết quả mong đợi; chỉ đổi cách gọi sang `verify` (bước 2) rồi `confirm` (bước 3).

Duyệt cùng «approve 2» (20/10/2026).

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T86 | B42, B44 | function | `request(APPROVER)`; `VerifyPasswordReset.verify(APPROVER, mã đúng)`; rồi `verify` lại cùng mã | Lần 1 trả `resetToken` có `sub` = tài khoản, `purpose = PASSWORD_RESET`; mật khẩu chưa đổi (`signIn` bằng `Password@123` vẫn được). Lần 2: `OtpNotPending` | Đạt |
| T87 | B42, UP-IAM-13 | function | `request(APPROVER)`; `verify` với `000000` năm lần, rồi mã đúng | `remainingAttempts` 4, 3, 2, 1, 0; mã đúng sau đó `OtpNotPending`; không có token | Đạt |
| T88 | B43 | function | Tài khoản bị khóa (5 lần sai mật khẩu); `request`, `verify` lấy token; `confirm(token, NewPass@2026)`; `signIn(APPROVER, NewPass@2026)` | Đổi thành công, hết khóa, `FailedLoginCount = 0`, đăng nhập nhận `OtpSent` | Đạt |
| T89 | B44 | function | Sau T88, `confirm(cùng token, Another@2026)` | `ResetTokenInvalid`; mật khẩu vẫn là `NewPass@2026` | Đạt |
| T90 | B44, Q-A51 | function | Lấy token lúc `t0`; `confirm` lúc `t0 + 10 phút 1 giây` | `ResetTokenInvalid` | Đạt |
| T91 | Q-A52 | function | Lấy token; `confirm(token, "Pass@1a")`; rồi `confirm(token, NewPass@2026)` | Lần 1 `WeakPassword`; lần 2 thành công | Đạt |
| T92 | B44 | function | `confirm(access token đăng nhập của hành khách, NewPass@2026)` | `ResetTokenInvalid` | Đạt |
| T93 | B42, B43, Q-A52 | function | HTTP: (a) `POST /auth/password-resets/verify` (use case giả trả token); (b) `POST /auth/password-resets/confirm` với `resetToken` mà use case báo `ResetTokenInvalid`; (c) `/confirm` với thân kiểu cũ `{identifier, code, newPassword}`; (d) `GET /auth/me` với `resetToken` thật làm Bearer | (a) 200 có `resetToken`, `expiresAt`; (b) 401 `RESET_TOKEN_INVALID`; (c) 400; (d) 401 | Đạt (a–d, `AuthControllerTest`); chạy thật trên Docker: 202 → 400 `OTP_WRONG` còn 4 → 200 token → `/auth/me` với token 401 → yếu 400 → 204 → dùng lại 401 `RESET_TOKEN_INVALID` |



## Generated cases — sửa 3 lỗi review (SPECS §4.12, PLAN §15)

Đổi kết quả mong đợi theo Q-A53 (sửa, «frontend tự đếm 60 giây»): T29 cũ «Lần 2 `OtpResendTooSoon`; 1 mã» thành «Lần 2 không lỗi; `OtpSender` giả vẫn chỉ nhận 1 mã».

Duyệt cùng «approve 2» (20/10/2026).

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T94 | B45, Q-A54 | function | `request(APPROVER)` lúc `t0` (mã A); `request(APPROVER)` lúc `t0 + 30 giây`; `request("khongco@unipass.test")`; rồi `verify(APPROVER, mã A)` lúc `t0 + 40 giây` | Cả ba lời gọi đều không ném lỗi; `OtpSender` giả chỉ nhận 1 mã (mã A); `verify` với mã A trả `resetToken` | Đạt (20/10/2026) |
| T95 | B45 | function | HTTP `POST /auth/password-resets` hai lần liền với cùng định danh có thật (use case thật không chạy; use case giả trả về bình thường) và một lần với định danh không có | Cả ba 202, thân rỗng | Đạt; chạy thật trên Docker: 3 lời gọi (lặp lại + không tồn tại) đều 202, Mailpit nhận đúng 1 thư |
| T96 | B45 | function | `GET /v3/api-docs` | `/auth/password-resets` post không có response `429`; `/auth/password-resets/confirm` post có response `409` | Đạt (20/10/2026) |
| T97 | B46 | function | DB sau `V15`: hai tài khoản; (a) hai `EMAIL_OTP` `IsVerified = true` cùng `Destination`; (b) một đã xác minh, một chưa, cùng `Destination`; (c) hai chưa xác minh cùng `Destination`; (d) `EMAIL_OTP` và `SMS_OTP` đã xác minh cùng chuỗi `Destination` | (a) lỗi unique `ux_tblmfafactor_verifieddestination`, SQLSTATE `23505`; (b), (c), (d) ghi được | Đạt (20/10/2026) |
| T98 | B47 | function | HTTP, use case giả ném `DataIntegrityViolationException` có cause Hibernate `ConstraintViolationException`: (a) `/auth/registrations/verify` với ràng buộc `ux_tblmfafactor_verifieddestination`; (b) `/auth/registrations` với ràng buộc `ux_tbluseraccount_loginidentifier`; (c) `/auth/me/contacts/verify` (có token) với `ux_tblmfafactor_verifieddestination`; (d) `/auth/registrations/verify` với ràng buộc khác (`fk_x`) | (a) 409 `IDENTIFIER_TAKEN`; (b) 409 `IDENTIFIER_TAKEN`; (c) 409 `CONTACT_TAKEN`; (d) 500, thân không chứa tên lớp exception hay SQL | Đạt; (d) kiểm bằng «lỗi đi tiếp, vẫn là `DataIntegrityViolationException`, không thành 409» vì `MockMvc` không chạy trang lỗi 500 của Spring Boot (SPECS §6.5 ghi chú 1) |
| T99 | B48, Q-A58 | function | HTTP `/auth/password-resets/confirm`, use case giả ném `ObjectOptimisticLockingFailureException` | 409, `code = CONCURRENT_UPDATE`, `detail = «Yêu cầu bị xử lý trùng, hãy thử lại»`, thân không chứa `Exception` | Đạt (20/10/2026) |
| T100 | B48 (tiền đề L3) | function | DB thật: giao dịch ngoài đọc tài khoản seed qua `JpaUserAccountStore`; giao dịch `REQUIRES_NEW` đọc cùng tài khoản, `changePassword`, lưu, commit; giao dịch ngoài `changePassword` rồi lưu và commit | Giao dịch ngoài hỏng với `OptimisticLockingFailureException`; mật khẩu trong DB là của giao dịch trong | Đạt (20/10/2026) |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | UP-IAM-12 | `UserAccount` `ACTIVE`, đếm 0 | `recordWrongPassword` 4 lần | Chưa khóa; `WrongPassword.remainingAttempts = 1` ở lần 4 | UP-IAM-12 («5 lần») | Khóa ở lần 4 (lệch một) |
| U2 | UP-IAM-12, Q-A9, P8 | Đã sai 4 lần | `recordWrongPassword` lần 5 lúc `t0` | `LockedUntil = t0 + 15 phút`; `FailedLoginCount = 0` | UP-IAM-12, P8 | Khóa sai thời lượng; không đưa đếm về 0 |
| U3 | UP-IAM-12 | Bị khóa lúc `t0` | `checkCanSignIn(t0 + 14 phút)` | `AccountLocked(lockedUntil = t0 + 15 phút)` | UP-IAM-12 | Mở khóa sớm |
| U4 | UP-IAM-12 | Đã sai 3 lần | `recordCorrectPassword()` | `FailedLoginCount = 0` | UP-IAM-12 | Không đưa đếm về 0, lần sai sau bị cộng dồn |
| U5 | B16, B20, P5 | Tham số: `PENDING`; `DISABLED` | `checkCanSignIn(t0)` | `AccountPending`; `AccountDisabled` | srs-01 §4, P5 | Cho tài khoản chưa xác minh hoặc bị vô hiệu đăng nhập |
| U6 | UP-IAM-13 | Bị khóa, đếm 0 | `changePassword(hash, t0 + 1 phút)` | `LockedUntil` trống; `checkCanSignIn` không lỗi | UP-IAM-13 | Đặt lại mật khẩu mà vẫn khóa |
| U7 | UP-IAM-13, B26 | `MfaFactor` không có mã chờ | `issueChallenge(h, t0)` | `OtpExpiresAt = t0 + 3 phút`; `OtpFailedCount = 0` | UP-IAM-13 («hạn 3 phút») | Hạn sai |
| U8 | UP-IAM-13 | Mã chờ phát lúc `t0` | `checkChallenge(false, t0 + 1 phút)` 5 lần, rồi `checkChallenge(true, …)` | `remainingAttempts` 4, 3, 2, 1, 0; lần cuối `OtpNotPending` | UP-IAM-13 («sai 5 lần thì mã bị hủy») | Không hủy mã sau 5 lần sai |
| U9 | UP-IAM-13 | Mã chờ phát lúc `t0` | `checkChallenge(true, t0 + 3 phút 1 giây)` | `OtpExpired` | UP-IAM-13 | Nhận mã quá hạn |
| U10 | UP-IAM-13, P22 | Mã chờ phát lúc `t0` | `checkChallenge(true, t0 + 1 phút)` hai lần | Lần 1 nhận, `IsVerified = true`; lần 2 `OtpNotPending` | UP-IAM-13 («dùng được một lần») | Mã dùng lại được |
| U11 | P10 | Mã phát lúc `t0` | `issueChallenge` lúc `t0 + 59 giây`; rồi lúc `t0 + 61 giây` | Lần 1 `OtpResendTooSoon`; lần 2 nhận, `OtpExpiresAt = t0 + 61 giây + 3 phút` | P10 («chờ 60 giây») | Không giới hạn xin mã, hoặc khóa xin mã mãi |
| U12 | Q-A12, N2 | Tham số: `Abcdef1!` (8 ký tự đủ loại); `Abcde1!` (7); `abcdef1!` (thiếu hoa); `ABCDEF1!` (thiếu thường); `Abcdefg!` (thiếu số); `Abcdefg1` (thiếu đặc biệt) | `PasswordPolicy.check` | Nhận; còn lại `WeakPassword` | N2 («tối thiểu 8 kí tự có chữ thường + hoa + kí tự đặc biệt + số») | Lệch một ở độ dài; bỏ sót một loại ký tự |
| U13 | P12, Q-A23 | Tham số: `0912345678`; `+84912345678`; `0312345678`; `912345678` (thiếu tiền tố); `0912a45678` (có chữ); `091234567` (thiếu một số); `09123456789` (thừa một số); `0112345678` (đầu số 01 không phải di động); `0212345678` (đầu số 02) | `PhoneNumber.parse` | `+84912345678`; `+84912345678`; `+84312345678`; năm dòng sau `InvalidPhoneNumber` | P12, Q-A23 | Không chuẩn hóa nên hai cách viết thành hai tài khoản; nhận số không phải di động Việt Nam |
| U14 | UP-IAM-05, Q34, `V04` trigger | Nhân viên thuộc tổ chức A. Tham số: vai trò `ORGANIZATION` kèm tổ chức B; kèm A; không kèm tổ chức; vai trò `GLOBAL` không kèm tổ chức | `RoleAssignmentGuard.check` | Từ chối; nhận; từ chối; nhận | UP-IAM-05, `01` §4.9 | Gán vai trò tổ chức khác |
| U15 | UP-IAM-08 | Tham số: đang giữ `CLEARING_OPERATOR` + gán `CLEARING_APPROVER`; giữ `CLEARING_APPROVER` + gán `CLEARING_OPERATOR`; giữ `AUDITOR` + gán `CLEARING_APPROVER` | `RoleAssignmentGuard.check` | Từ chối; từ chối; nhận | UP-IAM-08 | Chỉ chặn một chiều; chặn nhầm vai trò không xung đột |
| U16 | UP-IAM-09 | Tham số `ValidFrom` / `ValidTo` so với `t0`: `t0` / trống; `t0 + 1 giây` / trống; `t0 − 1 ngày` / `t0`; `t0 − 1 ngày` / `t0 + 1 giây` | `RoleGrant.isEffectiveAt(t0)` | `true`; `false`; `false`; `true` | UP-IAM-09 («`ValidFrom ≤`», «`ValidTo` … sau») | Dùng `<` thay `≤` ở `ValidFrom`, hoặc `≥` ở `ValidTo` |
| U17 | P15, RFC 9562 §5.7 | `Clock` cố định, nguồn ngẫu nhiên cố định | `UuidV7.next` | `version() = 7`; `variant() = 2` | RFC 9562 §5.7 | Sinh UUID v4 hoặc sai bit |
| U18 | P15, RFC 9562 §5.7 | Hai `Clock` cách nhau 1 mili giây | `UuidV7.next` mỗi lần | Chuỗi id sau xếp sau chuỗi id trước | RFC 9562 §5.7 (48 bit mili giây đứng đầu) | Đặt sai vị trí timestamp |
| U19 | P9 | Khóa HMAC cố định; factor F; mã `000123` | `hash(LOGIN, F, 000123)` rồi `matches` với (`LOGIN`, F), (`PASSWORD_RESET`, F), (`LOGIN`, F'), mã `000124` | `true`; `false`; `false`; `false` | P9 | Mã đăng nhập dùng để đặt lại mật khẩu được |
| U20 | UP-IAM-13 («6 chữ số») | Nguồn ngẫu nhiên giả trả 123 | `SecureRandomOtpCodeGenerator.next()` | `000123` | UP-IAM-13 | Mất số 0 đầu nên mã ít hơn 6 chữ số |
| U21 | UP-IAM-14, B23, P19 | TTL cấu hình 7 phút; `Clock` `t0` | `NimbusAccessTokenIssuer.issue(...)` rồi giải bằng decoder cùng khóa | `exp − iat = 7 phút`; có `sub`, `roles`, `org`, `login_at` | srs-01 §4 («đổi biến thời hạn … sống theo giá trị mới») | TTL viết cứng 15 phút |
| U22 | UP-IAM-14, Q24, B22 | Tham số: thiếu `unipass.auth.access-token-ttl`; `jwt-secret` 31 byte | Khởi động `ApplicationContextRunner` với `AuthProperties` | Context không khởi động | Q24 («Thiếu biến thì máy chủ không khởi động»), Nimbus HS256 ≥ 256 bit | Có giá trị mặc định ẩn trong code; nhận khóa yếu |

## Unit behaviors bổ sung

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U23 | Q-A35 | Khóa AES cố định | Mã hóa `+84912345678` hai lần rồi giải mã | Hai bản mã khác nhau; cả hai giải ra `+84912345678` | Q-A35 (IV ngẫu nhiên) | IV cố định làm lộ số trùng nhau |
| U24 | Q-A35 | Khóa HMAC cố định | Băm `+84912345678` hai lần; băm `+84912345679` | Hai lần đầu bằng nhau; lần ba khác | Q-A35, `03` §4.1 («tra cứu qua `PhoneHash`») | Băm có muối ngẫu nhiên nên không tra được |
| U25 | Q-A39 | Tham số: `Khach@Example.com`; `khach@example`; `@example.com`; chuỗi 151 ký tự | `EmailAddress.parse` | `khach@example.com`; ba dòng sau `InvalidEmail` | Q-A39 | Hai tài khoản chỉ khác chữ hoa |
| U26 | Q-A41 | Hôm nay theo giờ Việt Nam là `2026-10-20` | `PassengerProfile` với `dateOfBirth` = `2026-10-20`; `2026-10-21` | Nhận; `InvalidProfile` | Q-A41 («không ở tương lai») | Nhận ngày sinh tương lai |
| U27 | Q-A37 | Tham số: định danh số + `SMS_OTP` đã xác minh; định danh email + `EMAIL_OTP` đã xác minh | `VerificationLevels.forNewProfile` | `PHONE_OTP`; `NONE` | Q-A37 | Gán `PHONE_OTP` khi chỉ xác minh email |

### Lần chạy bước 4 cho §4.6–§4.10 (20/10/2026)

| Lần | Lệnh / cách chạy | Kết quả | Ghi chú |
|---|---|---|---|
| 1 | `.\mvnw.cmd test -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest,vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest"` (Postgres + Mailpit của `docker compose`) | 172/174 đạt | Hỏng: `DemoEnvExampleTest.t50_demoKeysDifferFromLocalEnv` (JWT_SECRET, OTP_HASH_SECRET). Nguyên nhân: `.env` trên máy được chép từ `.env.example`, không phải lỗi mã. Chưa sửa kết quả mong đợi; chờ anh quyết |
| T53 | `docker compose up -d --build server`, script gọi HTTP thật và đọc Mailpit | Đạt | Đăng ký bằng số → thư `[SMS]` → verify 200 có token → hồ sơ 404 rồi lưu 200 (`PHONE_OTP`, số giải mã đúng) → đăng nhập bằng số → liên kết email (thư `[EMAIL]`) → đăng nhập bằng email → đăng ký lại số cũ 409 → nhân viên đăng nhập bằng OTP Mailpit, `/auth/me` = `CLEARING_APPROVER`, org 1 |

## Unit behaviors bổ sung

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U28 | B44, Q-A51 | TTL 10 phút, `Clock` `t0`, `PasswordChangedAt = t1` | `issue(id, t1)` rồi `read` | `exp − iat = 10 phút`; đọc ra đúng `id` và `t1`; token có `purpose = PASSWORD_RESET` | Q-A51, B44 | TTL viết cứng; thiếu claim mục đích nên token đăng nhập lẫn với token đặt lại |

## Unit behaviors bổ sung

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U29 | B47 | Tham số: `DataIntegrityViolationException` bọc Hibernate `ConstraintViolationException` tên `ux_tblmfafactor_verifieddestination`; tên `UX_tblUserAccount_LoginIdentifier`; tên `fk_x`; không có cause Hibernate | `UniqueViolations.isAddressTaken` | `true`; `true`; `false`; `false` | PLAN §15.3; PostgreSQL lưu tên chữ thường | So tên phân biệt hoa thường nên không bao giờ khớp; coi mọi vi phạm là trùng địa chỉ |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `UserAccountTest` (U1–U6) | `.\mvnw.cmd test -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest"` (từ `server`) | 7/7 đạt | U5 tham số hóa 2 dòng |
| `MfaFactorTest` (U7–U11) | như trên | 5/5 đạt | |
| `PasswordPolicyTest` (U12) | như trên | 6/6 đạt | 1 nhận + 5 từ chối |
| `PhoneNumberTest` (U13) | như trên | 9/9 đạt | Theo Q-A23 |
| `RoleAssignmentGuardTest` (U14–U15) | như trên | 7/7 đạt | |
| `RoleGrantTest` (U16) | như trên | 4/4 đạt | |
| `UuidV7Test` (U17–U18) | như trên | 2/2 đạt | |
| `HmacOtpHasherTest` (U19) | như trên | 4/4 đạt | |
| `SecureRandomOtpCodeGeneratorTest` (U20) | như trên | 1/1 đạt | |
| `NimbusAccessTokenIssuerTest` (U21) | như trên | 1/1 đạt | |
| `AuthPropertiesTest` (U22) | như trên | 2/2 đạt | `ApplicationContextRunner`, không khởi động cả ứng dụng |
| Toàn bộ lệnh (ca kịch bản + unit) | như trên | 97/97 đạt, `BUILD SUCCESS` | Chạy lại sau khi sửa `LoginIdentifiers`: 97/97 đạt |
| `SwaggerDocsTest` (T44–T46, T48), `SwaggerDisabledTest` (T47), `DemoEnvExampleTest` (T50) | `.\mvnw.cmd test -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest,vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest"` | 31/31 đạt ở lần chạy đầu | Bổ sung Swagger; hai `@SpringBootTest` chạy cả ứng dụng trên DB tạm (đã xóa) |
| Toàn bộ lệnh sau bổ sung | như trên | 128/128 đạt, `BUILD SUCCESS` | 97 test cũ vẫn đạt |
| `PhoneCryptoTest` (U23–U24), `EmailAddressTest` (U25), `PassengerProfileTest` (U26), `VerificationLevelsTest` (U27) | lệnh ở bảng trên | 10/10 đạt | |
| Toàn bộ lệnh 20/10/2026 | như trên | 172/174 (2 ý T50 phụ thuộc `.env` máy) | |
| Toàn bộ lệnh sau «T50 chọn b» (20/10/2026) | như trên | 172/172 đạt, `BUILD SUCCESS` | Bỏ 2 test của ý T50 «khác `.env`» |
| `NimbusResetTokenServiceTest` (U28), `AuthPropertiesTest` (U22 thêm ý `PASSWORD_RESET_TOKEN_TTL_MINUTES`) | như trên | 1/1 và 3/3 đạt | |
| Toàn bộ lệnh sau quên mật khẩu 3 bước (20/10/2026) | như trên | 187/187 đạt, `BUILD SUCCESS` ở lần chạy đầu | T7–T10, T17, T28, T33, T72, T83 viết lại theo `verify` + `confirm`, kết quả mong đợi giữ nguyên; thêm T86–T93, U28, 2 dòng Swagger cho `/auth/password-resets/verify` |
| `UniqueViolationsTest` (U29) | như trên | 4/4 đạt | |
| Toàn bộ lệnh sau sửa 3 lỗi review (20/10/2026), thêm `vn.unipass.OptimisticLockTest` vào `-Dtest` | `.\mvnw.cmd test -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest,vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest,vn.unipass.OptimisticLockTest"` | 202/202 đạt, `BUILD SUCCESS` ở lần chạy đầu | T29 đổi kết quả theo Q-A53; `SchemaMigrationTest` mong 15. Docker: Flyway lên 15, có `ux_tblmfafactor_verifieddestination` |
