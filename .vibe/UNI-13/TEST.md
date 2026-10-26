# Tests: UNI-13

Status: `APPROVED` (approve 2); kết quả bước 4 ngày 23/10/2026

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung cho mọi ca:
- Mật khẩu tài khoản seed đọc từ biến `SEED_STAFF_PASSWORD`, test không ghi giá trị (srs-01 UP-IAM-17).
- Email seed theo PLAN §4.1 với miền `SEED_STAFF_EMAIL_DOMAIN`. Viết tắt: `fmc.clearing-approver@…` là FMC-004.
- Mật khẩu mẫu của hành khách lấy từ ví dụ ở srs-01 §4 UP-IAM-28 (`Abcdef1!`) hoặc tạo theo UP-IAM-28.
- "Thời điểm t" là giờ của `MutableClock`. "+3m01s" là đồng hồ chỉnh thêm 3 phút 1 giây.
- Thời hạn kiểm theo giá trị `.env.example` ở PLAN §3.2, chép từ spec: OTP 3 phút, gửi lại 60 giây, 5 lần trong 15 phút, khóa 15 phút sau 5 lần sai, phiên nhân viên 30 phút và 8 giờ, phiên hành khách 30 ngày.
- Mọi request đổi dữ liệu gửi kèm token CSRF hợp lệ, trừ T37.

## Generated cases

### Lát 0 — migration và seed

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | SPECS §1.2 | function | Flyway chạy trên database trống | Phiên bản hiện tại `17`. Có bảng `tblMfaFactor`, `tblUserSession`, `tblUserSession_ATTRIBUTES` | Đạt |
| T2 | UP-IAM-26 v0.5, 01 §4.1, Q80 | function | Chèn `PASSENGER` `ab@x.com`, rồi `PASSENGER` `Ab@X.com`; rồi `STAFF` `ab@x.com` | Cả dòng thứ hai và dòng `STAFF` đều bị unique index từ chối: một email một tài khoản trên toàn hệ thống, không phân biệt hoa thường | Đạt |
| T3 | 01 §4.5 ràng buộc | function | Dòng `tblMfaFactor` có `OtpHash` mà `OtpPurpose` NULL; có `OtpPurpose = 'FOO'`; có `OtpHash` mà `OtpExpiresAt` NULL | Cả ba bị `CHECK` từ chối | Đạt |
| T4 | 01 §4.5 `UX (UserAccountId, FactorType)` | function | Hai dòng `EMAIL_OTP` cho cùng tài khoản | Dòng thứ hai bị từ chối | Đạt |
| T5 | 03 §4.1, Q41 | function | `tblPassenger` với `VerificationLevel = 'EMAIL_OTP'` | Được nhận | Đạt |
| T6 | UP-IAM-15, srs-01 §3.3 | function | Sau khởi động trên DB trống | Đúng 11 vai trò: `SYS_ADMIN`, `ORG_ADMIN`, `PASSENGER`, `OPERATOR_STAFF`, `OPERATOR_ACCOUNTANT`, `CLEARING_OPERATOR`, `CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_VIEWER`, `SUPPORT_AGENT`, `AUDITOR`. `RoleScopeType = ORGANIZATION` đúng cho `OPERATOR_STAFF`, `OPERATOR_ACCOUNTANT`, `ORG_ADMIN` | Đạt |
| T7 | UP-IAM-15, 01 §7, Q76 | function | Đọc ma trận quyền | `SYS_ADMIN` và `ORG_ADMIN` có đúng `STAFF:READ`, `STAFF:CREATE`, `STAFF:UPDATE`, `USER_ROLE:ASSIGN`, không có `SETTLEMENT:RUN`, `SETTLEMENT:APPROVE`, `STATEMENT:CONFIRM`. `FINANCE_VIEWER` có `SETTLEMENT:READ`. `IsSensitive = true` chỉ ở `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE` | Đạt |
| T8 | UP-IAM-06, 01 §3, Q69 | function | Đọc tài khoản `00000000-0000-7000-8000-000000000001` | `UserType = SERVICE`, `LoginIdentifier = system`, `Status = DISABLED`, `PasswordHash` NULL | Đạt |
| T9 | UP-IAM-17, srs-01 §3.3, Q58, Q59b, Q78 | function | Sau khởi động trên DB trống | Năm tổ chức `FMC`, `SXD`, `STC`, `TRANSERCO`, `METRO`; `IsSettlementParty = true` chỉ ở `TRANSERCO`, `METRO`. 16 tài khoản `STAFF` `ACTIVE` đúng email ở PLAN §4.1, mỗi tài khoản có `tblStaff` (đúng `StaffCode`, tổ chức), một `tblMfaFactor` `EMAIL_OTP` với `Destination` = email, một `tblUserRole` đúng vai trò; vai trò `ORGANIZATION` có `OrganizationId` = tổ chức của nhân viên | Đạt |
| T10 | UP-IAM-02 | function | Đọc `PasswordHash` của 16 tài khoản seed | Là chuỗi BCrypt (bắt đầu `$2`), khác giá trị `SEED_STAFF_PASSWORD`, và BCrypt khớp với giá trị đó | Đạt |
| T11 | UP-IAM-17 | function | Tìm giá trị `SEED_STAFF_PASSWORD` trong các file migration và mã nguồn Java chính | Không có | Đạt |
| T12 | Q77 (2) | function | Chạy seeder lần hai sau khi đổi `PasswordHash` của FMC-001 bằng SQL | Vẫn 16 tài khoản `STAFF`. `PasswordHash` của FMC-001 giữ giá trị đã đổi | Đạt |
| T13 | UP-IAM-14 | function | Khởi động context thiếu `AUTH_STAFF_SESSION_IDLE_TIMEOUT` | Context không khởi động | Đạt |
| T14 | Q77 (3) | function | Khởi động context thiếu `SEED_STAFF_PASSWORD`; và với giá trị `Abcde1!` | Cả hai lần context không khởi động | Đạt |

### Lát 1 — `POST auth/login`, nhánh nhân viên (endpoint chung, Q80)

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T15 | UP-IAM-21, UP-IAM-26 v0.5 | function | FMC-004, mật khẩu đúng | 200 `LOGIN_OTP_SENT`, `data.otpRequired = true`, không có `data.user`. Không có cookie `SESSION`. `OtpSender` nhận một mã 6 chữ số mục đích `LOGIN` gửi tới email FMC-004 | Đạt |
| T16 | UP-IAM-02, UP-IAM-12 | function | FMC-004, mật khẩu sai | 401 `LOGIN_FAILED`. `FailedLoginCount = 1`. Không có mail | Đạt |
| T17 | Q68 | function | Email không tồn tại | 401, cùng `message` như T16 | Đạt |
| T18 | UP-IAM-12 | function | Sai mật khẩu 5 lần liên tiếp tại t, rồi mật khẩu đúng | Lần đúng trả 403 `ACCOUNT_LOCKED`. `LockedUntil` = t + 15 phút. Không có mail | Đạt |
| T19 | UP-IAM-12 | function | Tiếp T18, đồng hồ +15m01s, mật khẩu đúng | 200 `LOGIN_OTP_SENT` | Đạt |
| T20 | Q68 | function | FMC-005 đặt `Status = DISABLED` bằng SQL, mật khẩu đúng | 403 `ACCOUNT_DISABLED` | Đạt |
| T21 | UP-IAM-26 v0.5 ("phản hồi giống hệt hành khách sai mật khẩu") | function | FMC-004 mật khẩu sai; hành khách `ACTIVE` (chèn bằng SQL) mật khẩu sai | Cả hai 401 `LOGIN_FAILED`, cùng mã HTTP và cùng body | Đạt |
| T22 | UP-IAM-06, UP-IAM-26 v0.5 | function | `system` với một mật khẩu bất kỳ | 401 `LOGIN_FAILED`, như sai mật khẩu | Đạt |
| T23 | UP-IAM-22 | function | T15, rồi đúng mật khẩu lần nữa ở +30s | 400 `OTP_RESEND_TOO_SOON`. `OtpSender` vẫn chỉ có một mail | Đạt |

### Lát 2 — `POST auth/login/verify-otp`, `POST auth/login/resend-otp`

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T24 | UP-IAM-21, 14, 23 | function | T15, nhập đúng mã ở +2m59s | 200 `LOGIN_SUCCESS`, `mustChangePassword = false`. Cookie `SESSION` có `HttpOnly`, `SameSite=Lax`, không có `Max-Age`, `Expires`. Dòng `tblUserSession` có `PRINCIPAL_NAME` = `UserAccountId` của FMC-004, `MAX_INACTIVE_INTERVAL = 1800`. `IsVerified = true`, `FailedLoginCount = 0` | Đạt |
| T25 | UP-IAM-13, 21 | function | T15, nhập đúng mã ở +3m01s | 400 `OTP_EXPIRED`. Không có phiên | Đạt |
| T26 | UP-IAM-12 | function | T15, nhập sai mã 5 lần, rồi nhập mã đúng | Mã bị xóa (`OtpHash` NULL). `LockedUntil` = lúc sai lần 5 + 15 phút. Lần nhập đúng bị từ chối (403 `ACCOUNT_LOCKED`) | Đạt |
| T27 | UP-IAM-12 ("một lần sai là sai mật khẩu, hoặc sai OTP"; "thành công nghĩa là đúng cả mật khẩu lẫn OTP") | function | Sai mật khẩu 4 lần, đúng mật khẩu (nhận mã), nhập sai mã 1 lần | Tài khoản bị khóa: lần đăng nhập đúng tiếp theo trả 403 `ACCOUNT_LOCKED` | Đạt |
| T28 | UP-IAM-22 | function | T15, `resend-otp` ở +60s | 200. Mail thứ hai có mã mới. Nhập mã cũ: 400 `OTP_INVALID`. Nhập mã mới: 200 | Đạt |
| T29 | UP-IAM-22, Q64b | function | T15, `resend-otp` ở +30s | 200 `OTP_RESENT_IF_PENDING`. Không có mail mới. Mã cũ vẫn dùng được | Đạt |
| T30 | Q64b | function | `resend-otp` cho FMC-006 (chưa qua bước 1) và cho email không tồn tại | Cả hai 200, `message` giống T29. Không có mail | Đạt |
| T31 | UP-IAM-22 | function | T15 tại t, `resend-otp` tại +60s, +120s, +180s, +240s, +300s | 5 mail đầu được gửi. Lần ở +300s trả 200 giống T29 nhưng không có mail thứ 6 | Đạt |
| T32 | UP-IAM-21 ("Mã chỉ có khi bước 1 đã đúng mật khẩu") | function | `verify-otp` cho FMC-006 với mã bất kỳ, chưa qua bước 1 | 400 `OTP_NOT_AVAILABLE` | Đạt |
| T33 | UP-IAM-23 (4), UP-IAM-25 | function | FMC-004 đăng nhập đủ hai bước ở client A, rồi ở client B | Dòng `tblUserSession` của A không còn; chỉ còn một dòng có `PRINCIPAL_NAME` của FMC-004. `tblSystemLog` có dòng lý do `NEW_LOGIN` | Đạt |

### Lát 3 — `GET auth/me`, `POST auth/logout`, `GET auth/csrf`, kiểm quyền

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T34 | UP-IAM-14 | function | `GET auth/me` không cookie; và với cookie `SESSION` giả | Cả hai 401 `UNAUTHENTICATED` | Đạt |
| T35 | UP-IAM-04, 05, 14 | function | FMC-004 đã đăng nhập gọi `GET auth/me` | 200. `userAccountId` của FMC-004, `userType = STAFF`, `roles` = [`CLEARING_APPROVER`], `permissions` có `SETTLEMENT:APPROVE`, `organizationId` của `FMC` | Đạt |
| T36 | UP-IAM-25 | function | FMC-004 đăng xuất, rồi gửi lại cookie cũ tới `GET auth/me` | Đăng xuất 200 `LOGOUT_SUCCESS`, `Set-Cookie` xóa `SESSION`. Dòng phiên không còn. `tblSystemLog` có `LOGOUT`. Gọi lại: 401 | Đạt |
| T37 | UP-IAM-14, Q73 | function | `POST auth/logout` có phiên nhưng không có header CSRF; `GET auth/csrf` | `POST` trả 403. `GET auth/csrf` trả 200 kèm `headerName = X-XSRF-TOKEN`, token, và cookie `XSRF-TOKEN` không `HttpOnly` | Đạt |
| T38 | UP-IAM-23 (2) | function | FMC-004 đã đăng nhập; đặt `LAST_ACCESS_TIME` của phiên lùi 31 phút; gọi `GET auth/me` | 401 | Đạt |
| T39 | UP-IAM-23 (3) | function | FMC-004 đã đăng nhập; đặt `CREATION_TIME` lùi 8 giờ 1 phút, `LAST_ACCESS_TIME` là vừa xong; gọi `GET auth/me` | 401. Dòng phiên bị xóa | Đạt |
| T40 | UP-IAM-23, 27 | function | FMC-003 đặt `MustChangePassword = true` bằng SQL, đăng nhập đủ hai bước; gọi `GET auth/me`; gọi `POST auth/logout` | Đăng nhập trả `mustChangePassword = true`. `GET auth/me`: 403 `PASSWORD_CHANGE_REQUIRED`. Đăng xuất: 200 | Đạt |
| T41 | UP-IAM-09 | function | Vai trò của FMC-004 đặt `ValidTo` = hôm qua bằng SQL; FMC-004 đăng nhập, gọi `GET auth/me` và endpoint thử quyền `SETTLEMENT:APPROVE` | `permissions` không có `SETTLEMENT:APPROVE`. Endpoint thử quyền trả 403 | Đạt |
| T42 | UP-IAM-04, 15 | function | Endpoint thử quyền `SETTLEMENT:APPROVE`: FMC-001 (`SYS_ADMIN`) gọi; FMC-004 (`CLEARING_APPROVER`) gọi | FMC-001: 403. FMC-004: 200 | Đạt |
| T43 | UP-IAM-23 (4) | function | FMC-004 đăng nhập ở A, rồi ở B; A gọi `GET auth/me` | A: 401. B: 200 | Đạt |

### Lát 4 — `POST auth/change-password`

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T44 | UP-IAM-27 | function | Như T40, FMC-003 đổi mật khẩu: hiện tại đúng, mới `Abcdef1!` | 200 `PASSWORD_CHANGED`. `MustChangePassword = false`, `PasswordChangedAt` có giá trị. `GET auth/me` cùng phiên: 200. Đăng xuất rồi đăng nhập bằng `Abcdef1!`: nhận OTP | Đạt |
| T45 | UP-IAM-27 | function | Mật khẩu hiện tại sai | 400 `CURRENT_PASSWORD_INCORRECT`. Mật khẩu không đổi | Đạt |
| T46 | UP-IAM-27 ("khác mật khẩu hiện tại") | function | Mật khẩu mới bằng mật khẩu hiện tại | 400 `NEW_PASSWORD_SAME_AS_CURRENT` | Đạt |
| T47 | UP-IAM-28 | function | Mật khẩu mới `Abcde1!` | 400 `PASSWORD_POLICY_VIOLATION` | Đạt |

Ca hai phiên khi đổi mật khẩu (UP-IAM-25, Q49) cần hành khách đăng nhập, nên nằm ở lát 8 (T69).

### Lát 5 — `POST auth/register`

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T48 | UP-IAM-18, 26 | function | Họ tên, email `"  pax1@x.com "`, `Abcdef1!` | 200 `REGISTER_OTP_SENT`. `tblUserAccount` `PASSENGER`, `PENDING`, `LoginIdentifier = pax1@x.com`. `tblMfaFactor` `EMAIL_OTP`, `Destination = pax1@x.com`. `OtpSender` nhận mã mục đích `REGISTER`. Không có `tblPassenger`. Không bảng nào chứa họ tên | Đạt |
| T49 | UP-IAM-26 | function | Email đã có tài khoản `PASSENGER` `ACTIVE` (chèn bằng SQL) | 409 `EMAIL_ALREADY_REGISTERED` | Đạt |
| T50 | UP-IAM-26 | function | Email có tài khoản `PENDING` tạo 25 giờ trước | 200. Cùng `UserAccountId`. `PasswordHash` khớp mật khẩu mới. Mã `REGISTER` mới được gửi | Đạt |
| T51 | UP-IAM-26 | function | Email có tài khoản `PENDING` tạo 1 giờ trước | 409 `EMAIL_ALREADY_REGISTERED` | Đạt |
| T52 | UP-IAM-26 | function | `Ab@X.com` khi đã có `PASSENGER` `ab@x.com` | 409 `EMAIL_ALREADY_REGISTERED` | Đạt |
| T53 | UP-IAM-18, UP-IAM-26 v0.5, Q80 | function | Email của FMC-004 | 409 `EMAIL_ALREADY_REGISTERED`, cùng body như T49 (không nói đó là nhân viên). Không có tài khoản `PASSENGER` mới. Tài khoản `STAFF` không đổi | Đạt |
| T54 | UP-IAM-28, Q75 | function | Mật khẩu: `Abcdef1!`; `Abcde1!`; `abcdef1!`; `Abcdefg!`; `Abcdefg1`; 65 ký tự đủ bốn loại; `Aa1!` + 25 chữ `ế` (29 ký tự, 79 byte UTF-8) | `Abcdef1!`: 200. Bốn ca thiếu điều kiện và ca 65 ký tự: 400 `PASSWORD_POLICY_VIOLATION`. Ca 79 byte: 400 `PASSWORD_TOO_LONG` | Đạt |
| T55 | UP-IAM-26, Q42 | function | Email có tài khoản `PASSENGER` `DISABLED` | 409 `EMAIL_ALREADY_REGISTERED` | Đạt |

### Lát 6 — `POST auth/register/verify-otp`

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T56 | UP-IAM-18, 24, Q44, Q48, Q70 | function | T48, email, mã đúng, họ tên `Nguyễn Thị Mai` ở +1m | 200 `REGISTER_VERIFIED`. Cookie `SESSION` có `HttpOnly`, `Max-Age = 2592000`. Tài khoản `ACTIVE`, `IsVerified = true`, có `tblUserRole` `PASSENGER` với `GrantedBy` = `SYSTEM`. `tblPassenger`: `FullName = Nguyễn Thị Mai`, `Email = pax1@x.com`, `VerificationLevel = EMAIL_OTP`, `Status = ACTIVE`, `PreferredLanguage = vi`, `CreatedBy` = `UserAccountId`. Phiên có `MAX_INACTIVE_INTERVAL = 2592000`. `GET auth/me`: 200 | Đạt |
| T57 | UP-IAM-18 (cùng luật UP-IAM-13), 01 §4.5 | function | T48, sai mã 5 lần, rồi mã đúng | Lần đúng: 400 `OTP_NOT_AVAILABLE`. `FailedLoginCount` vẫn 0. Không có `tblPassenger` | Đạt |
| T58 | UP-IAM-18, 13 | function | T48, mã đúng ở +3m01s | 400 `OTP_EXPIRED`. Tài khoản vẫn `PENDING` | Đạt |
| T59 | PLAN §4 (hành vi plan định) | function | `verify-otp` cho email không có tài khoản `PENDING` | 400 `NO_PENDING_REGISTRATION` | Đạt |

### Lát 7 — `POST auth/register/resend-otp`

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T60 | UP-IAM-22, srs-01 §4 ("Xin lại OTP đăng ký sau 30 giây") | function | T48, `resend-otp` ở +30s | 400 `OTP_RESEND_TOO_SOON`. Không có mail mới | Đạt |
| T61 | UP-IAM-22 | function | T48, `resend-otp` ở +60s | 200 `REGISTER_OTP_SENT`, mail có mã mới. Mã cũ: 400 `OTP_INVALID`. Mã mới: 200 | Đạt |
| T62 | PLAN §4 (hành vi plan định) | function | `resend-otp` cho email `ACTIVE` và email không tồn tại | Cả hai 400 `NO_PENDING_REGISTRATION` | Đạt |

### Lát 8 — `POST auth/login`, nhánh hành khách (endpoint chung, Q80)

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T63 | UP-IAM-02, 18, 24, UP-IAM-26 v0.5 | function | Hành khách đã xác minh (T56), mật khẩu đúng | 200 `LOGIN_SUCCESS`, `data.otpRequired = false`, `data.user.userType = PASSENGER`. Cookie `SESSION` có `HttpOnly`, `Max-Age = 2592000`. `OtpSender` không nhận mail nào | Đạt |
| T64 | UP-IAM-18, Q68 | function | T48 chưa xác minh, mật khẩu đúng | 403 `ACCOUNT_PENDING_VERIFICATION`. Không có `tblPassenger` | Đạt |
| T65 | UP-IAM-12 | function | Sai mật khẩu 5 lần, rồi đúng | 403 `ACCOUNT_LOCKED` | Đạt |
| T66 | UP-IAM-24, Q47 | function | Đăng nhập ở client A rồi B; cả hai gọi `GET auth/me` | Cả hai 200 | Đạt |
| T67 | UP-IAM-24 | function | Đặt `CREATION_TIME` phiên lùi 30 ngày 1 phút, `LAST_ACCESS_TIME` vừa xong; gọi `GET auth/me` | 401 | Đạt |
| T68 | Q68, UP-IAM-26 v0.5 ("phản hồi chỉ cho biết loại tài khoản sau khi đúng mật khẩu") | function | Hành khách `DISABLED` (đặt bằng SQL): mật khẩu sai; rồi mật khẩu đúng | Sai: 401 `LOGIN_FAILED`. Đúng: 403 `ACCOUNT_DISABLED`. Không có phiên | Đạt |
| T69 | UP-IAM-25, Q49 | function | Hành khách đăng nhập ở A và B; A đổi mật khẩu sang mật khẩu hợp lệ khác | A gọi `GET auth/me`: 200. B: 401. `tblSystemLog` có `PASSWORD_CHANGED` | Đạt |

### Lát 9 — `POST auth/forgot-password` (endpoint chung, Q80)

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T70 | UP-IAM-13 | function | Hành khách `ACTIVE` gửi email | 200 `RESET_OTP_SENT_IF_EXISTS`. `OtpSender` nhận mã mục đích `RESET_PASSWORD` | Đạt |
| T71 | UP-IAM-13 | function | Email không tồn tại | Cùng mã HTTP và body như T70. Không có mail | Đạt |
| T72 | UP-IAM-22, Q66 | function | Gửi quên mật khẩu 6 lần, mỗi lần cách 60 giây, trong 15 phút | Lần 6: cùng mã HTTP và body như T70, không có mail thứ 6, `tblSystemLog` có dòng ghi việc vượt giới hạn | Đạt |
| T73 | UP-IAM-13, Q54, srs-01 §4 | function | FMC-004 qua bước 1 (có mã `LOGIN`), +60s gửi `auth/forgot-password`, rồi nhập mã `LOGIN` cũ ở `auth/login/verify-otp` | 400 `OTP_NOT_AVAILABLE` | Đạt |
| T74 | UP-IAM-13 v0.5, UP-IAM-26 v0.5 | function | `auth/forgot-password` với email FMC-004; rồi với `system` | FMC-004: cùng body như T70, `OtpSender` nhận mã `RESET_PASSWORD` gửi tới email FMC-004. `system`: cùng body, không có mail | Đạt |

### Lát 10 — kiểm mã và đặt lại mật khẩu

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T75 | Q79 (a) | function | T70, `forgot-password/verify-otp` mã đúng; lần khác mã sai | Mã đúng: 200 `RESET_OTP_VALID`, `OtpHash` vẫn còn. Mã sai: 400 `OTP_INVALID`, `OtpFailedCount = 1` | Đạt |
| T76 | UP-IAM-13, srs-01 §4 | function | Hành khách bị khóa (sai 5 lần), quên mật khẩu, `reset-password` mã đúng, mật khẩu mới hợp lệ | 200 `PASSWORD_RESET_SUCCESS`. `FailedLoginCount = 0`, `LockedUntil` NULL, `MustChangePassword = false`. Đăng nhập bằng mật khẩu mới: 200 | Đạt |
| T77 | UP-IAM-13 | function | `reset-password` mã đúng ở +3m01s | 400 `OTP_EXPIRED`. Mật khẩu không đổi | Đạt |
| T78 | UP-IAM-13 | function | Sai mã 5 lần ở `verify-otp`, rồi `reset-password` mã đúng | 400 `OTP_NOT_AVAILABLE` | Đạt |
| T79 | UP-IAM-13 | function | Đặt lại thành công, rồi dùng lại cùng mã | 400 `OTP_NOT_AVAILABLE` | Đạt |
| T80 | UP-IAM-22, srs-01 §4 ("Dùng mã LOGIN để đặt lại mật khẩu") | function | FMC-004 có mã `LOGIN` (T15), gửi mã đó tới `auth/reset-password` | 400 `OTP_NOT_AVAILABLE`. Mật khẩu không đổi | Đạt |
| T81 | UP-IAM-25, Q49 | function | Hành khách có phiên ở A, đặt lại mật khẩu | A gọi `GET auth/me`: 401. `tblSystemLog` có `PASSWORD_CHANGED` | Đạt |
| T82 | PLAN §4 (hành vi plan định) | function | `reset-password` mã đúng, mật khẩu mới `Abcde1!`; rồi cùng mã với mật khẩu hợp lệ | Lần 1: 400 `PASSWORD_POLICY_VIOLATION`. Lần 2: 200 | Đạt |

### Kiểm thủ công

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T83 | UP-IAM-16 | function | `docker compose up`, nhân viên FMC-004 qua bước 1 | Giao diện Mailpit cổng 8025 có mail tới email FMC-004 chứa mã 6 chữ số. Mail không ra khỏi máy | Đạt (thủ công 23/10/2026) |
| T84 | UP-IAM-14 | function | Đổi `AUTH_STAFF_SESSION_IDLE_TIMEOUT` thành `20m`, khởi động lại, nhân viên đăng nhập | Dòng phiên có `MAX_INACTIVE_INTERVAL = 1200`. Không sửa code | Đạt (thủ công 23/10/2026) |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

Ranh giới ở đúng mốc (đúng 3 phút, đúng 15 phút khóa, đúng 8 giờ, đúng 30 ngày) không được spec nói là trong hay ngoài, nên không test tại mốc; chỉ test hai bên cách mốc 1 giây hoặc 1 phút. Riêng gửi lại OTP, spec nói "ít nhất 60 giây" nên 60 giây là được.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | UP-IAM-28 | `PasswordValidator` | `findViolation("Abcdef1!")` | Rỗng (không vi phạm) | srs-01 §4 UP-IAM-28 | Đếm sai độ dài tối thiểu (8 bị coi là thiếu) |
| U2 | UP-IAM-28 | `PasswordValidator` | `findViolation("Abcde1!")` | Lỗi `TOO_SHORT` | srs-01 §4 UP-IAM-28 | Nhận mật khẩu 7 ký tự |
| U3 | UP-IAM-28 | `PasswordValidator` | `findViolation` từng mật khẩu: `abcdef1!` (thiếu hoa), `ABCDEF1!` (thiếu thường), `Abcdefg!` (thiếu số), `Abcdefg1` (thiếu đặc biệt) | Mỗi ca một lỗi đúng loại thiếu | srs-01 §4 UP-IAM-28 | Bỏ sót một trong bốn loại ký tự |
| U4 | UP-IAM-28, Q53 | `PasswordValidator` | `findViolation` chuỗi 64 ký tự ASCII đủ bốn loại; chuỗi 65 ký tự đủ bốn loại | 64: rỗng. 65: `TOO_LONG_CHARS` | UP-IAM-28 (tối đa 64) | Lệch một ở giới hạn trên |
| U5 | UP-IAM-28, Q53 | `PasswordValidator` | `findViolation("Abcdefế1")` | Lỗi thiếu ký tự đặc biệt | Q53 (đặc biệt = không phải chữ cái, không phải chữ số) | Coi chữ có dấu tiếng Việt là ký tự đặc biệt |
| U6 | UP-IAM-28, Q53 | `PasswordValidator` | `findViolation("Abcdef1_")` | Rỗng (không vi phạm) | Q53 | Chỉ nhận một tập ký tự đặc biệt cố định như `!@#$` |
| U7 | Q75 | `PasswordValidator` | `findViolation("Aa1!" + 25 lần "ế")` (29 ký tự, 79 byte UTF-8) | Lỗi `TOO_LONG_BYTES` | Q75 (không quá 72 byte UTF-8) | Chỉ đếm ký tự, để BCrypt gặp mật khẩu quá 72 byte |
| U8 | UP-IAM-26 | — | `EmailAddress.of("  Ab@X.com  ")` | Giá trị `Ab@X.com` | UP-IAM-26 (bỏ khoảng trắng hai đầu) | Không cắt khoảng trắng, hoặc tự đổi chữ thường làm mất email gốc |
| U9 | 01 §4.5 | `OtpState` rỗng, đồng hồ t | `issue(hash, LOGIN, t)` | `purpose = LOGIN`, `expiresAt = t + 3m`, `failedCount = 0`, `sentAt = t`, `sendCount = 1` | 01 §4.5 (`OtpExpiresAt` = `OtpSentAt` + 3 phút) | Hạn tính từ thời điểm khác, hoặc không ghi lần gửi |
| U10 | UP-IAM-13 | Mã `LOGIN` phát lúc t | `verify(mã đúng, LOGIN, t + 2m59s)` | `ACCEPTED` | UP-IAM-13 (hạn 3 phút) | Từ chối mã còn hạn |
| U11 | UP-IAM-13 | Mã `LOGIN` phát lúc t | `verify(mã đúng, LOGIN, t + 3m01s)` | `EXPIRED` | UP-IAM-13 | Nhận mã quá hạn |
| U12 | UP-IAM-13, 01 §4.5 | Mã `LOGIN` phát lúc t | `verify(mã sai)` 5 lần, rồi `verify(mã đúng)` | Bốn lần đầu `WRONG_CODE` và `failedCount` tăng 1..4; lần 5 `WRONG_CODE` và mã bị xóa; lần sau `NO_PENDING_CODE` | UP-IAM-13 (sai 5 lần thì hủy) | Không hủy mã sau 5 lần sai, hoặc hủy ở lần 4 |
| U13 | UP-IAM-22, 01 §4.5 | Mã `RESET_PASSWORD` đang chờ | `verify(mã đúng, LOGIN, …)` | `WRONG_PURPOSE`. Mã vẫn còn | UP-IAM-22 (chỉ chấp nhận đúng mục đích) | Dùng mã của mục đích này cho mục đích khác |
| U14 | UP-IAM-22 | Gửi lần đầu lúc t | `checkSend(t + 59s)`; `checkSend(t + 60s)` | 59s: `RESEND_TOO_SOON`. 60s: cho phép | UP-IAM-22 ("ít nhất 60 giây") | Lệch một giây ở khoảng cách gửi lại |
| U15 | UP-IAM-22, 01 §4.5 | Đã gửi 5 lần lúc t, t+60s, …, t+240s | `checkSend(t + 300s)` | `SEND_LIMIT_EXCEEDED` | UP-IAM-22 (tối đa 5 lần trong 15 phút) | Cho gửi lần 6 trong cửa sổ |
| U16 | 01 §4.5 | Như U15, cửa sổ bắt đầu lúc t | `checkSend(t + 15m01s)` | Cho phép, cửa sổ mới bắt đầu, `sendCount` đếm lại | 01 §4.5 (quá 15 phút thì mở cửa sổ mới) | Không bao giờ mở lại cửa sổ |
| U17 | UP-IAM-22, Q54 | Mã `LOGIN` đang chờ, `failedCount = 2` | `issue(hash mới, RESET_PASSWORD, now)` | `purpose = RESET_PASSWORD`, `failedCount = 0`, mã cũ không còn khớp | 01 §4.5 (mã mới ghi đè, `OtpFailedCount` về 0) | Giữ hai mã chờ, hoặc mang số lần sai sang mã mới |
| U18 | UP-IAM-12 | `LoginAttempts` rỗng, đồng hồ t | `recordFailure(t)` 4 lần; rồi lần 5 | Sau 4 lần: chưa khóa. Sau lần 5: `lockedUntil = t + 15m` | UP-IAM-12 | Khóa sớm hoặc muộn một lần, sai thời gian khóa |
| U19 | UP-IAM-12 | Khóa lúc t | `isLocked(t + 14m59s)` | true | UP-IAM-12 | Mở khóa trước 15 phút |
| U20 | UP-IAM-12 | Khóa lúc t | `isLocked(t + 15m01s)` | false | UP-IAM-12 (hết giờ tự mở) | Không tự mở khóa |
| U21 | UP-IAM-12, UP-IAM-13 | `failedCount = 3`; và trạng thái đang khóa | `recordSuccess()`; `clear()` | `recordSuccess`: `failedCount = 0`. `clear`: `failedCount = 0`, `lockedUntil` trống | UP-IAM-12 (thành công về 0), UP-IAM-13 (đặt lại thì mở khóa) | Không đặt lại bộ đếm, hoặc đặt lại mật khẩu không mở khóa |
| U22 | UP-IAM-23 (3) | Phiên `STAFF` tạo lúc t | `isExpired(t, STAFF, t + 7h59m)`; `isExpired(t, STAFF, t + 8h01m)` | false; true | UP-IAM-23 (tối đa 8 giờ) | Không giới hạn 8 giờ, hoặc tính từ lần truy cập cuối |
| U23 | UP-IAM-24 | Phiên `PASSENGER` tạo lúc t | `isExpired(t, PASSENGER, t + 29d23h59m)`; `isExpired(t, PASSENGER, t + 30d1m)` | false; true | UP-IAM-24 (30 ngày) | Dùng giới hạn 8 giờ của nhân viên cho hành khách |
| U24 | UP-IAM-09 | `ValidFrom` = hôm qua, `ValidTo` trống | `isEffective(…, now)` | true | UP-IAM-09 | Bỏ vai trò không có `ValidTo` |
| U25 | UP-IAM-09 | `ValidTo` = hôm qua | `isEffective(…, now)` | false | UP-IAM-09 | Tính vai trò đã hết hạn |
| U26 | UP-IAM-09 | `ValidFrom` = ngày mai | `isEffective(…, now)` | false | UP-IAM-09 | Tính vai trò chưa tới ngày hiệu lực |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `validator.password.PasswordValidatorTest` | `.\mvnw.cmd -B -Dtest="PasswordValidatorTest,EmailAddressTest,OtpStateTest,LoginAttemptsTest,SessionLifetimeTest,RoleGrantValidityTest" test` | 10/10 đạt (U1–U7; U3 có 4 ca tham số) | JUnit thuần, không khởi động Spring |
| `domain.auth.EmailAddressTest` | như trên | 1/1 đạt (U8) | |
| `domain.auth.OtpStateTest` | như trên | 9/9 đạt (U9–U17) | `Clock` cố định qua `Instant` |
| `domain.auth.LoginAttemptsTest` | như trên | 4/4 đạt (U18–U21) | |
| `domain.auth.SessionLifetimeTest` | như trên | 2/2 đạt (U22–U23) | |
| `domain.auth.RoleGrantValidityTest` | như trên | 3/3 đạt (U24–U26) | |
| Toàn bộ (kịch bản + unit) | `.\mvnw.cmd -B clean test` (sau khi nạp `.env`, PostgreSQL và Mailpit chạy bằng `docker compose`) | 120/120 đạt, `BUILD SUCCESS` | 91 test kịch bản (T1–T82 + 3 test schema có từ trước) + 29 unit test |
| Toàn bộ, sau merge develop `b23a19b` (26/10/2026, PLAN §9) | `.\mvnw.cmd -B clean test`, nạp `.env` vào tiến trình, `API_BASE_PATH=/api/v1` đặt cho tiến trình vì `.env` chưa có khóa này | 120/120 đạt, `BUILD SUCCESS` | Không đổi test, không đổi giá trị mong đợi |
| API docs | `API_BASE_PATH=/api/v1 docker compose up -d --build server`; `node scripts/export-openapi.mjs`; `node scripts/export-openapi.mjs --check` | Ghi 4 file `docs/api`; `--check`: up to date | 12 endpoint `/api/v1/auth/*` có trong `chia-duyet.md`. `me`, `logout`, `change-password` ghi cookie `SESSION`; 9 endpoint còn lại public. Sửa `export-openapi.mjs`: dòng Authentication đọc scheme từ tài liệu thay vì viết cứng `bearerAuth` |

## Ghi chú chạy bước 4

Lần chạy kịch bản đầu có lỗi. Theo `docs/agent/unit-test.md` §4, không giá trị mong đợi nào bị sửa. Hai loại sửa:

Sửa mã sản phẩm (lỗi thật, trong file của PLAN trừ khi ghi khác):
- `LoginRequest`, `EmailRequest`, `OtpVerifyRequest`, `ResetPasswordRequest`: bỏ `@Email`. Có `@Email` thì `system` bị 400 `EMAIL_INVALID`, trái UP-IAM-26 v0.5 ("từ chối như sai mật khẩu", T22, T74). `PassengerRegisterRequest` giữ `@Email`.
- `UserAccount.LoginIdentifier`: `columnDefinition = "citext"`; `application.properties`: URL JDBC thêm `stringtype=unspecified`. Không có hai chỗ này thì Hibernate từ chối khởi động (kiểu cột `citext` khác `varchar`), và tham số `varchar` làm phép so sánh `citext` phân biệt hoa thường, trái UP-IAM-26.
- `GlobalExceptionHandler` (ngoài danh sách PLAN): thêm `@Order(HIGHEST_PRECEDENCE)`. `spring.mvc.problemdetails.enabled=true` làm lỗi validation trả `ProblemDetail` thay `ApiResponse` (T47, T54, T82).

Sửa test (cách đọc dữ liệu, không đổi oracle):
- Cột `citext` đọc ra `PGobject`, cột `smallint` đọc ra `Integer`: so sánh qua `String.valueOf` và số nguyên.
- `MutableClock` cắt về micro giây, đúng độ chính xác `timestamptz`; trước đó PostgreSQL làm tròn nano giây nên `LockedUntil` lệch 1 µs và lần gửi lại ở đúng +60 s bị coi là sớm.
- T13, T14: ứng dụng thứ hai nhận cấu hình bằng tham số dòng lệnh. `SpringApplicationBuilder.properties` có độ ưu tiên thấp hơn `application.properties`, nên lần đầu ứng dụng thứ hai nối vào database dev `unipass` và dừng ở Flyway validate (lệch checksum V14 có sẵn ở database dev), không làm thay đổi gì.
- T37: cookie `XSRF-TOKEN` là `jakarta.servlet.http.Cookie`, không phải `MockCookie`.

T83, T84 chạy tay: jar chạy trên database `unipass_auth_test` (database dev `unipass` lệch checksum V14 từ trước UNI-13, Flyway không cho khởi động), Mailpit `axllent/mailpit:v1.31.4`. T83: mail tới `fmc.org-admin@unipass.local`, chủ đề "UniPass - Mã xác thực đăng nhập", có mã 6 chữ số. T84: `AUTH_STAFF_SESSION_IDLE_TIMEOUT=20m`, đăng nhập `sxd.org-admin` đủ hai bước, `MAX_INACTIVE_INTERVAL = 1200`.
