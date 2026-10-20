Trạng thái dán: Sẵn sàng dán
Người phụ trách: Kiên
Mã việc: UNI-13
Nguồn: `.vibe/UNI-13/SPECS.md` §1–§3, `.vibe/UNI-13/PLAN.md` §2–§4, `docs/database/01-iam-rbac.md`, `docs/specs/kien/srs-01-dang-nhap.md`

# Đăng nhập và phân quyền — phân tích và thiết kế

Dán thành một mục của Chương 2.

## Mục này nói gì

Nhân viên đăng nhập bằng email, mật khẩu và OTP qua mail; hành khách đăng ký bằng số điện thoại, email, OTP rồi đăng nhập bằng số điện thoại và mật khẩu. Kết quả đúng là một token 15 phút mang vai trò còn hiệu lực, và mọi module khác hỏi quyền qua giao diện `AuthZ`.

## Ai dùng

| Người dùng | Việc trong chức năng này |
|---|---|
| Nhân viên Trung tâm QL&ĐH, Sở Xây dựng, Sở Tài chính, Transerco, Metro | Đăng nhập hai bước, quên mật khẩu |
| Hành khách | Đăng ký, xác minh OTP, đăng nhập, quên mật khẩu |
| Module Thu, Đo | Gọi `AuthZ` để biết người đang đăng nhập có quyền không và bị giới hạn ở tổ chức nào |

## Việc hệ thống phải làm

| Mã | Phát biểu | Nguồn |
|---|---|---|
| UP-IAM-02 | Hệ thống phải từ chối đăng nhập khi mật khẩu không khớp bản băm BCrypt | srs-01 |
| UP-IAM-12 | Hệ thống phải khóa tài khoản 15 phút sau 5 lần sai mật khẩu liên tiếp, và từ chối cả mật khẩu đúng khi đang khóa | srs-01, SPECS Q-A9 |
| UP-IAM-13 | Hệ thống phải cho đặt lại mật khẩu bằng OTP 6 chữ số, hạn 3 phút, dùng một lần, sai 5 lần thì hủy | srs-01 |
| UP-IAM-14 | Hệ thống phải chỉ cấp access token HS256 sống đúng thời hạn đọc từ `.env` (15 phút) | srs-01, SPECS Q-A14 |
| UP-IAM-17 | Hệ thống phải chỉ tạo tài khoản nhân viên qua seed lúc triển khai, mật khẩu ban đầu đọc từ `.env` | srs-01 |
| UP-IAM-18 | Hệ thống phải cho hành khách tự đăng ký bằng số điện thoại, email, mật khẩu và OTP qua mail | srs-01, SPECS N8, P22 |
| UP-IAM-19 | Hệ thống phải từ chối mật khẩu mới dưới 8 ký tự hoặc thiếu chữ thường, chữ hoa, chữ số, ký tự đặc biệt | srs-01, SPECS N2 |
| UP-IAM-20 | Hệ thống phải bắt nhân viên nhập OTP gửi về mail trước khi cấp token | srs-01, SPECS Q-A13.2, N4 |
| UP-IAM-21 | Hệ thống phải làm phiên cũ hết hiệu lực khi tài khoản đăng nhập ở thiết bị khác | srs-01, SPECS Q-A20 |
| UP-IAM-04, 05, 09 | Hệ thống phải chỉ cho gọi chức năng khi vai trò còn hiệu lực có quyền, và giới hạn dữ liệu theo tổ chức của nhân viên với vai trò `OWN_ORGANIZATION` | srs-01 |
| UP-IAM-05, 08 | Hệ thống phải từ chối gán vai trò tổ chức khác tổ chức nhân viên, và từ chối một người giữ cả `CLEARING_OPERATOR` lẫn `CLEARING_APPROVER` | srs-01 |

## Không làm trong chức năng này

- Token thiết bị cho cổng soát vé (UP-IAM-07), kiểm duyệt bù trừ và sao kê (UP-IAM-10, 11).
- Ép MFA theo quyền nhạy cảm, refresh token, tài khoản máy-máy, bảng cấm hai vai trò.
- Adapter gửi SMS thật.
- Tạo hồ sơ hành khách `tblPassenger` khi đăng ký.
- Màn hình Next.js.

## Dữ liệu

| Bảng | Đọc hay ghi | Nguồn |
|---|---|---|
| `tblUserAccount` | Ghi | `01-iam-rbac.md` §4.1 |
| `tblStaff` | Ghi (seed), đọc | `01-iam-rbac.md` §4.2 |
| `tblMfaFactor` | Ghi (bảng mới ở migration `V14`) | `01-iam-rbac.md` §4.5 |
| `tblRole`, `tblPermission`, `tblRolePermission` | Ghi (seed `V14`), đọc | `01-iam-rbac.md` §4.6–4.8, §7 |
| `tblUserRole` | Ghi, đọc | `01-iam-rbac.md` §4.9 |
| `tblOrganization` | Ghi (seed 5 tổ chức `V14`), đọc | `02-organization-network.md` §4.1, srs-01 §3.3 |

## Luồng chính

Nhân viên đăng nhập:

1. Nhân viên gửi email và mật khẩu đến `POST /auth/sign-in`.
2. Hệ thống kiểm tài khoản không bị khóa, không ở `PENDING` hay `DISABLED`, rồi so mật khẩu với bản băm BCrypt.
3. Mật khẩu đúng thì đếm sai về 0, sinh mã 6 chữ số, lưu bản băm HMAC của mã vào `tblMfaFactor`, gửi mã về hộp mail dev, và trả `otpRequired`.
4. Nhân viên gửi mã đến `POST /auth/sign-in/verify`.
5. Mã đúng trong 3 phút thì hệ thống xóa mã, ghi `LastLoginAt`, và trả access token mang `sub`, danh sách vai trò, tổ chức và `login_at`.

Hành khách đăng ký (6 bước) và đăng nhập:

1. Hành khách chọn phương thức đăng ký: email hoặc số điện thoại.
2. Hành khách gửi phương thức, địa chỉ và mật khẩu đến `POST /auth/registrations`. Hệ thống chuẩn hóa địa chỉ (email chữ thường, số `+84…`), từ chối nếu địa chỉ đã thuộc tài khoản khác, tạo tài khoản `PENDING` với một yếu tố cùng loại, rồi gửi mã đăng ký qua đúng kênh đó (ở dev: Mailpit, thư `[EMAIL]` hoặc `[SMS]`).
3. Hành khách gửi mã đến `POST /auth/registrations/verify`; tài khoản sang `ACTIVE`, được `SYSTEM` gán vai trò `PASSENGER`, và nhận access token ngay.
4. Hành khách lưu hồ sơ bằng `PUT /auth/me/profile` (họ tên, ngày sinh; giới tính, ngôn ngữ tùy chọn). Lần đầu tạo `tblPassenger`, các lần sau cập nhật. Bỏ qua bước này vẫn đăng nhập được.
5. Tài khoản đã `ACTIVE`: hành khách đăng nhập bằng địa chỉ đã đăng ký.
6. Sau khi đăng nhập, hành khách có thể liên kết phương thức còn lại bằng `POST /auth/me/contacts` rồi `POST /auth/me/contacts/verify` với mã gửi tới địa chỉ mới; liên kết xong đăng nhập được bằng cả hai, và liên kết số điện thoại nâng mức xác minh lên `PHONE_OTP`.

Quên mật khẩu:

1. Người dùng gửi định danh đến `POST /auth/password-resets`; câu trả lời luôn là 202 dù tài khoản có hay không, kể cả khi xin lại trong 60 giây (lúc đó không gửi mã mới). Ứng dụng tự đếm 60 giây trước khi cho gửi lại.
2. Người dùng gửi định danh và mã đến `POST /auth/password-resets/verify`; mã đúng thì nhận token đặt lại (hạn 10 phút), mật khẩu chưa đổi. Mã sai thì ở lại bước này.
3. Người dùng gửi token và mật khẩu mới đến `POST /auth/password-resets/confirm`; mật khẩu đổi, tài khoản mở khóa. Token chỉ dùng một lần vì nó mang `PasswordChangedAt` lúc cấp.

Mỗi lần gọi API có token:

1. Spring Security kiểm chữ ký HS256 và hạn token, không cho lệch giờ.
2. `AuthenticateSession` so `login_at` với `LastLoginAt`, rồi đọc vai trò còn hiệu lực từ DB.
3. Module khác hỏi `AuthZ.hasPermission`, `requirePermission`, `organizationScope`.

## Luồng lỗi

| Tình huống | Kết quả |
|---|---|
| Sai mật khẩu lần 1–4 | 401, kèm số lần còn lại |
| Sai mật khẩu lần thứ 5, hoặc đăng nhập khi đang khóa | 423, nói rõ lý do và giờ mở khóa |
| Tài khoản `PENDING` | 403 «Tài khoản chưa xác minh» |
| Tài khoản `DISABLED` (như `SYSTEM`) | 403 |
| OTP sai | 400, kèm số lần còn lại; lần thứ 5 thì hủy mã |
| OTP quá 3 phút, đã dùng, hoặc đã hủy | 400 |
| Xin mã mới trong 60 giây (đăng nhập nhân viên, đăng ký, liên kết) | 429 |
| Xin lại mã quên mật khẩu trong 60 giây | 202, không gửi mã mới |
| Mật khẩu yếu, số điện thoại sai dạng | 400 |
| Số điện thoại đã có tài khoản `ACTIVE` | 409 |
| Token thiếu, sai, hết hạn | 401 |
| Token đặt lại hết hạn, đã dùng, hoặc là access token | 401 `RESET_TOKEN_INVALID` |
| Token của phiên cũ | 401 `SESSION_REPLACED` «Tài khoản đã đăng nhập ở thiết bị khác» |
| Không có quyền | 403 |
| Hai yêu cầu cùng giành một địa chỉ (chặn bởi unique index) | 409 `IDENTIFIER_TAKEN` (đăng ký) hoặc `CONTACT_TAKEN` (liên kết) |
| Hai yêu cầu cùng sửa một dòng (vd hai lần xác nhận cùng token) | 409 `CONCURRENT_UPDATE` |

## Thiết kế hàm

| Hàm | Đầu vào | Đầu ra | Lỗi | File |
|---|---|---|---|---|
| `StartSignIn.signIn` | định danh, mật khẩu | `OtpRequired` (nhân viên) hoặc `SignedIn` (hành khách) | `WrongPassword`, `AccountLocked`, `AccountPending`, `AccountDisabled`, `OtpResendTooSoon` | `clearing.application.usecase.StartSignIn` |
| `CompleteStaffSignIn.verify` | định danh, mã | `AccessToken` | `OtpWrong`, `OtpExpired`, `OtpNotPending` | `clearing.application.usecase.CompleteStaffSignIn` |
| `RequestPasswordReset.request` | định danh | không | `OtpResendTooSoon` | `clearing.application.usecase.RequestPasswordReset` |
| `VerifyPasswordReset.verify` | định danh, mã | `ResetToken` | lỗi OTP | `clearing.application.usecase.VerifyPasswordReset` |
| `ResetPassword.reset` | token đặt lại, mật khẩu mới | không | `WeakPassword`, `ResetTokenInvalid` | `clearing.application.usecase.ResetPassword` |
| `RegisterPassenger.register` | phương thức, email hoặc số, mật khẩu | hạn của mã | `InvalidEmail`, `InvalidPhoneNumber`, `WeakPassword`, `IdentifierTaken`, `OtpResendTooSoon` | `clearing.application.usecase.RegisterPassenger` |
| `VerifyPassengerRegistration.verify` | phương thức, địa chỉ, mã | `AccessToken` | lỗi OTP, `IdentifierTaken` | `clearing.application.usecase.VerifyPassengerRegistration` |
| `SavePassengerProfile.save`, `GetPassengerProfile.get` | tài khoản, họ tên, ngày sinh, giới tính, ngôn ngữ | hồ sơ | `InvalidProfile`, `NotAPassenger`, `ProfileNotFound` | `clearing.application.usecase` |
| `StartContactLink.start`, `VerifyContactLink.verify` | tài khoản, phương thức, địa chỉ hoặc mã | hạn của mã; hồ sơ | `MethodAlreadyLinked`, `ContactTaken`, lỗi OTP | `clearing.application.usecase` |
| `AuthenticateSession.authenticate` | id tài khoản, `login_at` | `SessionUser` | `SessionReplaced`, `AccountDisabled` | `clearing.application.usecase.AuthenticateSession` |
| `AuthZService` (`AuthZ`) | mã quyền | có quyền, phạm vi tổ chức | `PermissionDenied`, `NotSignedIn` | `clearing.application.usecase.AuthZService` |
| `SeedStaffAccounts.seed` | 11 tài khoản cố định, mật khẩu từ `.env` | không | `RoleAssignmentRejected` | `clearing.application.usecase.SeedStaffAccounts` |

## Vòng nào giữ quy tắc

| Vòng | File | Việc |
|---|---|---|
| Domain | `UserAccount` | Khóa sau 5 lần sai, mở sau 15 phút, một phiên |
| Domain | `MfaFactor` | Hạn 3 phút, một lần dùng, hủy sau 5 lần sai, chờ 60 giây |
| Domain | `PasswordPolicy`, `PhoneNumber`, `RoleAssignmentGuard`, `RoleGrant` | Quy tắc mật khẩu, chuẩn hóa số, phạm vi tổ chức, tách nhiệm vụ, khoảng hiệu lực vai trò |
| Application | Các use case ở bảng trên | Ghép quy tắc với lưu trữ, gửi mã, cấp token |
| Adapter | `BcryptPasswordHasher`, `HmacOtpHasher`, `NimbusAccessTokenIssuer`, `NimbusResetTokenService`, `MailOtpSender`, `Jpa…Store`, `AuthController` | Băm, ký, gửi mail, đọc ghi PostgreSQL, HTTP |

Domain giữ quy tắc. Adapter không tính lại.

## Tài liệu API

Tài liệu OpenAPI 3 sinh từ chú thích trên `AuthController` (springdoc), xem bằng Swagger UI ở `/swagger-ui/index.html`, bản JSON ở `/v3/api-docs`. Hai trang chỉ có khi `SWAGGER_ENABLED=true` và không cần token; `GET /auth/me` khai báo yêu cầu Bearer JWT nên gọi thử được sau khi bấm Authorize. Mô tả viết bằng tiếng Anh (SPECS Q-A26).

## Kết đoạn

Thiết kế này được cài ở chương sau bằng các use case `StartSignIn`, `CompleteStaffSignIn`, `RequestPasswordReset`, `VerifyPasswordReset`, `ResetPassword`, `RegisterPassenger`, `VerifyPassengerRegistration`, `AuthenticateSession`, `AuthZService` và `SeedStaffAccounts`.
