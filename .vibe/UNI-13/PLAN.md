# Plan: UNI-13 — Backend đăng nhập

Status: `DRAFT`
Spec: `.vibe/UNI-13/SPECS.md` (APPROVED 23/10/2026)

## 1. Framework

Spring Boot 3.4.13, Java 21, Maven Wrapper, project Java hiện có (base package `vn.unipass`). Theo `unipass-spring-boot`, `unipass-backend`, `unipass-clean-code`. Không có công thức tiền. Không có màn hình (SPECS §2).

Ghi chú: skill và rule `unipass-spring-boot` còn ghi JWT. Theo Q72, không sửa chúng, và code theo spec (phiên Spring Session).

Đường dẫn trong file này viết theo package Java và thư mục `db/migration` của Flyway, để hook gate không hiểu nhầm là sửa code (xem SESSION.md).

## 2. Cách chạy theo lát (SPECS §1.1, Q61)

| Lát | Nội dung | Endpoint (sau tiền tố `v1` hiện có) | Spec |
|---|---|---|---|
| 0 | Migration, seed, nền tảng chung: dependency, cấu hình, phiên, CSRF, `OtpSender`, Mailpit | — | SPECS §1.2, §1.3, §1.5; UP-IAM-14, 16, 17; Q71c, Q72, Q73, Q77, Q78 |
| 1 | Đăng nhập chung, nhánh nhân viên (bước 1) | `POST auth/login` | UP-IAM-02, 12, 21, 22, 26; Q68, Q80 |
| 2 | Nhân viên nhập OTP, gửi lại OTP | `POST auth/login/verify-otp`, `POST auth/login/resend-otp` | UP-IAM-12, 14, 21, 22, 23; Q64b |
| 3 | Người đang đăng nhập, đăng xuất, lấy CSRF; kiểm quyền mỗi request | `GET auth/me`, `POST auth/logout`, `GET auth/csrf` | UP-IAM-04, 05, 09, 14, 23, 25; Q62 (C), Q73 |
| 4 | Đổi mật khẩu | `POST auth/change-password` | UP-IAM-25, 27, 28; Q49 |
| 5 | Hành khách đăng ký | `POST auth/register` | UP-IAM-18, 26, 28; Q75, Q80 |
| 6 | Hành khách xác minh OTP đăng ký | `POST auth/register/verify-otp` | UP-IAM-18, 24; Q48, Q70 |
| 7 | Hành khách xin gửi lại OTP đăng ký | `POST auth/register/resend-otp` | UP-IAM-22 |
| 8 | Đăng nhập chung, nhánh hành khách | `POST auth/login` (cùng lát 1) | UP-IAM-02, 12, 24, 26; Q68, Q74, Q80 |
| 9 | Quên mật khẩu | `POST auth/forgot-password` | UP-IAM-13, 22, 26; Q66, Q80 |
| 10 | Kiểm mã và đặt lại mật khẩu | `POST auth/forgot-password/verify-otp`, `POST auth/reset-password` | UP-IAM-13, 22, 25, 28; Q65, Q79 |

Đổi ngày 23/10/2026 (UNI-11 Q80, srs-01 v0.5): endpoint không tách nhân viên và hành khách; tài khoản tìm theo email quyết định nhánh. `POST auth/login` trả `LoginResponse(otpRequired, user)`: nhân viên `otpRequired = true` (thông điệp `LOGIN_OTP_SENT`), hành khách `otpRequired = false` kèm `user` (thông điệp `LOGIN_SUCCESS`).

Đổi ngày 23/10/2026 (Q61): "Không chia lat nữa mà code tất luôn". Lát chỉ còn là thứ tự đọc code và nhóm ca test. Bước 3 code hết lát 0–10, một lần `approve 3`; bước 4 chạy toàn bộ ca, một lần `approve 4`; bước 5 một lần.

`POST auth/login`, `POST auth/register` kiểu JWT cũ bị thay bằng bản mới cùng đường dẫn (Q63, Q80).

## 3. Thiết kế chung

### 3.1 Lớp domain (không import Spring, JPA, HTTP)

Package `vn.unipass.domain.auth`. Mỗi lớp một quy tắc, test bằng JUnit thuần với `Clock` cố định.

| Lớp | Hành động nghiệp vụ | Spec |
|---|---|---|
| *(chuyển sang `validator.password`, xem §3.1a)* | Luật mật khẩu | UP-IAM-28, Q53, Q75 |
| `EmailAddress` | Chuẩn hóa: bỏ khoảng trắng hai đầu. So sánh không phân biệt hoa thường để ở `citext` | UP-IAM-26 |
| `OtpState` | Bản ghi bất biến các cột OTP của `tblMfaFactor`. `issue(hash, purpose, now)` thay mã cũ, đếm lại sai về 0, hạn = now + TTL. `checkSend(now)`: từ chối nếu chưa đủ khoảng cách gửi lại, hoặc đã đủ số lần trong cửa sổ; mở cửa sổ mới khi trống hoặc đã quá cửa sổ. `verify(code, purpose, now, matcher)`: kết quả `ACCEPTED`, `WRONG_CODE`, `EXPIRED`, `NO_PENDING_CODE`, `WRONG_PURPOSE`; sai đủ ngưỡng thì xóa mã. `consume()` xóa mã | 01 §4.5, UP-IAM-13, 22 |
| `LoginAttempts` | `FailedLoginCount` và `LockedUntil`. `isLocked(now)`, `recordFailure(now)` (đủ ngưỡng thì `LockedUntil` = now + thời gian khóa), `recordSuccess()` (về 0), `clear()` khi đặt lại mật khẩu | UP-IAM-12, 13, Q67 |
| `SessionLifetime` | `isExpired(createdAt, userType, now)`: nhân viên tối đa 8 giờ, hành khách tối đa 30 ngày kể từ lúc tạo phiên | UP-IAM-23 (3), UP-IAM-24 |
| `RoleGrantValidity` | `isEffective(validFrom, validTo, now)`: `ValidFrom ≤ now` và (`ValidTo` trống hoặc sau now) | UP-IAM-09 |
| `OtpSender` (port) | `send(destination, code, purpose)`. Domain không biết kênh | UP-IAM-16 |

### 3.1a Validator (yêu cầu 23/10/2026: "Những gì liên quan đến validate viết trong 1 package validator")

Package `vn.unipass.validator.password`, theo mẫu `validator/password` của roomie-finder-core:

| Lớp | Việc | Spec |
|---|---|---|
| `StrongPassword` | Annotation Bean Validation gắn lên `PassengerRegisterRequest.password`, `ChangePasswordRequest.newPassword`, `ResetPasswordRequest.newPassword`. Thông điệp là khóa `ErrorCode` (`PASSWORD_POLICY_VIOLATION`, ca 72 byte là `PASSWORD_TOO_LONG`) | UP-IAM-28, Q75 |
| `PasswordValidator` | `ConstraintValidator<StrongPassword, String>`. Hàm tĩnh `findViolation(String)` trả lý do đầu tiên (`TOO_SHORT`, `TOO_LONG_CHARS`, `TOO_LONG_BYTES`, `MISSING_UPPERCASE`, `MISSING_LOWERCASE`, `MISSING_DIGIT`, `MISSING_SPECIAL`) hoặc rỗng; `StaffSeeder` và unit test U1–U7 gọi hàm này | UP-IAM-28, Q53, Q75 |

Hệ quả: mật khẩu mới bị kiểm ở tầng request, trước service. Đổi mật khẩu với mật khẩu mới yếu trả `PASSWORD_POLICY_VIOLATION` trước cả khi kiểm mật khẩu hiện tại; đặt lại mật khẩu với mật khẩu yếu không đụng tới mã OTP.

Mọi ngưỡng và thời hạn truyền vào từ `AuthProperties` (đọc `.env`), domain không có số mặc định (UP-IAM-14, 22).

### 3.2 Cấu hình (`.env`, không có giá trị mặc định trong code)

`AuthProperties` (`@ConfigurationProperties` + `@Validated`, mọi trường `@NotNull`): thiếu biến thì máy chủ không khởi động (UP-IAM-14).

| Biến | Giá trị dev trong `.env.example` | Spec |
|---|---|---|
| `AUTH_STAFF_SESSION_IDLE_TIMEOUT` | `30m` | UP-IAM-23 (2) |
| `AUTH_STAFF_SESSION_MAX_LIFETIME` | `8h` | UP-IAM-23 (3) |
| `AUTH_PASSENGER_SESSION_MAX_LIFETIME` | `30d` | UP-IAM-24, Q74 (cũng là `MAX_INACTIVE_INTERVAL` và `Max-Age` cookie của hành khách) |
| `AUTH_OTP_TTL` | `3m` | UP-IAM-13 |
| `AUTH_OTP_MAX_FAILED_ATTEMPTS` | `5` | UP-IAM-13 |
| `AUTH_OTP_RESEND_INTERVAL` | `60s` | UP-IAM-22 |
| `AUTH_OTP_SEND_WINDOW` | `15m` | UP-IAM-22 |
| `AUTH_OTP_MAX_SENDS_PER_WINDOW` | `5` | UP-IAM-22 |
| `AUTH_LOGIN_MAX_FAILED_ATTEMPTS` | `5` | UP-IAM-12 |
| `AUTH_LOGIN_LOCK_DURATION` | `15m` | UP-IAM-12 |
| `AUTH_PASSENGER_PENDING_REUSE_AFTER` | `24h` | UP-IAM-26 |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM` | `localhost`, `1025`, địa chỉ gửi dev | UP-IAM-16 |
| `CORS_ALLOWED_ORIGINS` | origin Next.js dev | Q73 |
| `SEED_STAFF_EMAIL_DOMAIN` | `unipass.local` | Q78 |
| `SEED_STAFF_PASSWORD` | để trống, có chú thích; `.env` của người dùng là `Password@123` | Q77, Q78 |

Bỏ `JWT_SECRET_KEY`, `JWT_ACCESS_TOKEN_EXPIRATION`, `JWT_REFRESH_TOKEN_EXPIRATION` (Q72). `application.properties` thêm `spring.session.jdbc.table-name=tblUserSession`, `spring.session.jdbc.initialize-schema=never`, `spring.session.timeout=${AUTH_STAFF_SESSION_IDLE_TIMEOUT}`, `spring.mail.*` từ biến trên.

### 3.3 Phiên (UP-IAM-14, 23, 24, 25)

- Spring Session JDBC, cookie mặc định `SESSION`. `DefaultCookieSerializer`: `HttpOnly`, `SameSite=Lax`, `Secure` tự bật khi request HTTPS, `rememberMeRequestAttribute` = `SpringSessionRememberMeServices.REMEMBER_ME_LOGIN_ATTR`.
- Đăng nhập thành công (`UserSessionService.startSession`): đổi mã phiên (chống cố định phiên), đặt `SecurityContext` có principal `AuthenticatedUser` (`Serializable`, `AuthenticatedPrincipal`, `getName()` = `UserAccountId`) nên `PRINCIPAL_NAME` = `UserAccountId`. Lưu thuộc tính `UNIPASS_USER_TYPE`.
  - Nhân viên: `MaxInactiveInterval` = `AUTH_STAFF_SESSION_IDLE_TIMEOUT`, không đặt cờ remember-me nên cookie không có `Max-Age`/`Expires`. Trước khi tạo phiên mới, xóa mọi phiên cũ của người đó và ghi `NEW_LOGIN` vào `tblSystemLog` (UP-IAM-23 (4)).
  - Hành khách: `MaxInactiveInterval` = `AUTH_PASSENGER_SESSION_MAX_LIFETIME`, đặt cờ remember-me nên cookie có `Max-Age` bằng giá trị đó. Không xóa phiên khác (Q47).
- Một phiên cho nhân viên làm bằng `FindByIndexNameSessionRepository.findByPrincipalName` + `deleteById`, không bằng `SpringSessionBackedSessionRegistry.expireNow`. Lý do: registry chỉ đánh dấu phiên cũ, không xóa dòng, và không có chỗ ghi lý do `NEW_LOGIN` mà UP-IAM-25 cần. Kết quả quan sát được giống nhau: máy thứ nhất bị từ chối. Xin xác nhận khi duyệt plan.
- `SessionCheckFilter` (gộp hai filter theo yêu cầu 23/10/2026), chạy mỗi request có phiên:
- (1) phiên quá thời gian tối đa theo `SessionLifetime` thì xóa phiên, trả 401.
- (2)–(4) (Q62 C, UP-IAM-04, 09): mỗi request đã đăng nhập, đọc lại tài khoản và các `tblUserRole` còn hiệu lực, gộp mã vai trò (`ROLE_<RoleCode>`) và mã quyền (`SETTLEMENT:APPROVE`...) làm authority. Tài khoản không còn `ACTIVE` thì xóa phiên, trả 401. `MustChangePassword = true` thì chỉ cho `auth/change-password` và `auth/logout`, còn lại 403 (UP-IAM-23). Chưa cache quyền (01 §6 có cache; P0 đọc trực tiếp).
- `CurrentUserService` (giao diện `AuthZ` cho module khác, UP-IAM-04, 05): `currentUserId()`, `currentOrganizationId()` (từ `tblStaff.OrganizationId`, Q34), `hasPermission(code)`. Thay `SecurityContextService` và `SecurityUtils` cũ.
- `UserSessionService.revokeAll(userId, reason, keepSessionId)`: xóa phiên theo `PRINCIPAL_NAME`, ghi lý do (`LOGOUT`, `NEW_LOGIN`, `PASSWORD_CHANGED`) vào `tblSystemLog`. `ACCOUNT_DISABLED` để task admin (Q63).

### 3.4 Bảo mật HTTP (UP-IAM-14, Q73)

`SecurityConfig` viết lại: bỏ resource server và `STATELESS`; CSRF bật với `CookieCsrfTokenRepository.withHttpOnlyFalse()` và `SpaCsrfTokenRequestHandler` theo mục Single-Page Applications của tài liệu Spring Security 6.4; CORS chỉ cho `CORS_ALLOWED_ORIGINS`, có credentials; `RestSecurityErrorHandler` (401 và 403) trả `ApiResponse`. Endpoint công khai: lát 1, 2, 5–10, `GET auth/csrf`, cùng các đường công khai hiện có (fares, transit, swagger, actuator). `OpenApiConfig` đổi scheme bearer JWT sang cookie `SESSION`.

### 3.5 OTP (UP-IAM-13, 16, 21, 22)

`OtpService`: sinh 6 chữ số bằng `SecureRandom`, băm BCrypt, cập nhật `tblMfaFactor` qua `OtpState`, gửi qua `OtpSender`. `MailOtpSender` (adapter, `JavaMailSender`) gửi mail tiếng Việt tới `Destination`, nội dung nêu mục đích và hạn 3 phút. Dev gửi vào Mailpit.

### 3.6 Lỗi và thông điệp

`ErrorCode` thêm (mã HTTP trong danh sách cho phép của rule): `LOGIN_FAILED` (401, đổi từ 400; một câu chung cho sai email và sai mật khẩu, Q68), `ACCOUNT_LOCKED` (403, "tạm khóa, thử lại sau", Q68), `ACCOUNT_DISABLED` (403), `ACCOUNT_PENDING_VERIFICATION` (403, "chưa xác minh email"), `OTP_INVALID` (400), `OTP_EXPIRED` (400), `OTP_NOT_AVAILABLE` (400, không có mã chờ hoặc mã đã hủy), `OTP_RESEND_TOO_SOON` (400), `OTP_SEND_LIMIT_EXCEEDED` (400), `PASSWORD_POLICY_VIOLATION` (400), `PASSWORD_TOO_LONG` (400, Q75), `EMAIL_ALREADY_REGISTERED` (409), `CURRENT_PASSWORD_INCORRECT` (400), `NEW_PASSWORD_SAME_AS_CURRENT` (400), `PASSWORD_CHANGE_REQUIRED` (403), `NO_PENDING_REGISTRATION` (400). `UNAUTHENTICATED` đổi câu thành "Chưa đăng nhập hoặc phiên đã hết hạn". Các mã validation (`EMAIL_REQUIRED`, `EMAIL_INVALID`, `FULL_NAME_REQUIRED`...) theo cách `GlobalExceptionHandler` đang map.

`ResponseMessage` thêm: `LOGIN_OTP_SENT`, `OTP_RESENT_IF_PENDING`, `CSRF_TOKEN_ISSUED`, `PASSWORD_CHANGED`, `REGISTER_OTP_SENT`, `REGISTER_VERIFIED`, `RESET_OTP_SENT_IF_EXISTS`, `RESET_OTP_VALID`, `PASSWORD_RESET_SUCCESS`. Giữ `LOGIN_SUCCESS`, `LOGOUT_SUCCESS`, `GET_PROFILE_SUCCESS`. Bỏ `INTROSPECT_SUCCESS`, `REFRESH_TOKEN_SUCCESS`.

## 4. Hàm theo lát

### Lát 0 — migration, seed, nền tảng

| Hàm hoặc file | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|
| Migration `V15__iam_login.sql` | — | Giữ `UX_tblUserAccount_LoginIdentifier` của V02 (Q80); tạo `tblMfaFactor` đủ cột 01 §4.5 + AC-FULL, `FK` tới `tblUserAccount` `ON DELETE CASCADE`, `IX (UserAccountId)`, ba `CHECK`, `UX (UserAccountId, FactorType)`, `CHECK FactorType IN ('TOTP','SMS_OTP','EMAIL_OTP')`; `CK_tblPassenger_Verification` thêm `EMAIL_OTP`; grant cho `unipass_app` | — | SPECS §1.2 |
| Migration `V16__user_session.sql` | — | Chép nguyên `schema-postgresql.sql` trong jar `spring-session-jdbc` (bản Spring Boot 3.4.13 quản lý), chỉ đổi `SPRING_SESSION` thành `tblUserSession` (bảng thuộc tính thành `tblUserSession_ATTRIBUTES`); grant cho `unipass_app` | — | 01 §4.4, Q60 |
| Migration `V17__iam_seed.sql` | — | `SYSTEM` (Q69); 11 vai trò (RoleName lấy cột "Chủ thể" 01 §7, `RoleScopeType` srs-01 §3.3, `DataScope` 01 §7, `IsSystemRole = true`); 17 quyền (13 ở ma trận 01 §7 + 4 quyền quản trị; `ResourceCode`/`ActionCode` tách theo dấu `:`; `IsSensitive` cho `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE`); ma trận vai trò–quyền 01 §7 (ô "org" và ✔ đều là có quyền) + `FINANCE_VIEWER` có `SETTLEMENT:READ` (Q76); năm tổ chức (mã Q58, tên chính thức Q59b (3), `IsSettlementParty` true chỉ Transerco và Metro, `IsActive = true`). Mọi `CreatedBy`/`UpdatedBy`/`GrantedBy` = `SYSTEM` | — | SPECS §1.3 |
| `SchemaMigrationTest` | — | Phiên bản Flyway mong đợi `17` | — | SPECS §1.2 |
| `StaffSeeder` (thay `DataSeeder`, `CommandLineRunner`) | `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD` | 16 tài khoản ở bảng §4.1 dưới: `tblUserAccount` (`STAFF`, `ACTIVE`, `MustChangePassword = false`), `tblStaff`, `tblMfaFactor` (`EMAIL_OTP`, `Destination` = email, `IsVerified = false`), `tblUserRole` (`ValidFrom` = lúc seed, `OrganizationId` = tổ chức với vai trò `ORGANIZATION`, NULL với `GLOBAL`). Tài khoản đã có thì bỏ qua | Thiếu biến hoặc mật khẩu không đạt `PasswordValidator.findViolation` thì ném lỗi, máy chủ không khởi động (Q77 (3)) | UP-IAM-17, Q77, Q78, Q59b |
| ID của entity mới | — | UUID v4. `MfaFactor`, `Passenger`: `@GeneratedValue(strategy = GenerationType.UUID)` như `TransitAccount`. `UserAccount`: `UUID.randomUUID()` gán trước khi lưu, vì hành khách tự đăng ký có `CreatedBy` = chính ID của mình (Q70). `StaffId` = `UserAccountId` (01 §3, lớp S). Dòng gán ID tay được lưu với `RowVersion` null để Hibernate 6.6 insert thay vì merge | — | Q71c (đổi 23/10/2026) |
| `pom.xml` | — | Thêm `spring-session-jdbc`, `spring-boot-starter-mail` (phiên bản theo Boot). Bỏ `spring-boot-starter-oauth2-resource-server`, `nimbus-jose-jwt`, `jjwt-api`, `jjwt-impl`, `jjwt-jackson` | — | Q72, Q71c |
| `docker-compose.yml` | — | Thêm service `mailpit` image `axllent/mailpit:v1.31.4` (bản mới nhất đã ra ít nhất 2 tuần: 03/10/2026), cổng `127.0.0.1:1025` và `127.0.0.1:8025`. Service Java nhận thêm các biến §3.2 | — | UP-IAM-16, orchestrator dòng 46 |
| `.env.example` | — | Biến §3.2, bỏ `JWT_*` | — | Q72, Q78 |
| Domain §3.1, `AuthProperties`, `SecurityConfig`, `SessionConfig`, `SpaCsrfTokenRequestHandler`, `RestSecurityErrorHandler` (401 và 403, thay `JwtAuthenticationEntryPoint`), `AuthenticatedUser`, `SessionCheckFilter`, `UserSessionService`, `OtpService`, `MailOtpSender`, `CurrentUserService`, `AppConfig` (thêm bean `Clock` UTC) | — | §3 | — | §3 |
| Entity mới | — | `MfaFactor`, `Staff`, `Role`, `Permission`, `UserRole`, `Organization`, `Passenger` (chỉ cột P0 đã có). `UserAccount` bỏ `unique = true` trên `LoginIdentifier`, ID gán bằng `UUID.randomUUID()`, thêm `loginAttempts()` và `applyLoginAttempts()` | — | 01 §4, 03 §4.1 |
| Xóa | — | `JwtService`, `CustomJwtDecoder`, `JwtAuthenticationEntryPoint`, `AuthResponse`, `LoginRequest`, `RegisterRequest`, `PredefinedRole`, `SecurityUtils`, `SecurityContextService`; `AuthServiceImpl.login/register` cũ | — | Q72, Q63 |

#### 4.1 Bảng seed nhân viên (srs-01 §3.3, Q59b, Q78)

Email = `<phần trước @>@${SEED_STAFF_EMAIL_DOMAIN}`. `FullName` = `JobTitle` + tên ngắn tổ chức.

| StaffCode | Tổ chức | JobTitle (cột "Tài khoản seed") | Vai trò | Phần trước @ |
|---|---|---|---|---|
| FMC-001 | FMC | Quản trị hệ thống | `SYS_ADMIN` | `fmc.sys-admin` |
| FMC-002 | FMC | Quản trị tổ chức | `ORG_ADMIN` | `fmc.org-admin` |
| FMC-003 | FMC | Người lập kỳ | `CLEARING_OPERATOR` | `fmc.clearing-operator` |
| FMC-004 | FMC | Người duyệt bước 1 | `CLEARING_APPROVER` | `fmc.clearing-approver` |
| FMC-005 | FMC | Chăm sóc khách hàng | `SUPPORT_AGENT` | `fmc.support-agent` |
| FMC-006 | FMC | Kiểm toán | `AUDITOR` | `fmc.auditor` |
| SXD-001 | SXD | Quản trị tổ chức | `ORG_ADMIN` | `sxd.org-admin` |
| SXD-002 | SXD | Người duyệt bước 2 | `REGULATOR_APPROVER` | `sxd.regulator-approver` |
| STC-001 | STC | Quản trị tổ chức | `ORG_ADMIN` | `stc.org-admin` |
| STC-002 | STC | Cán bộ xem trợ giá | `FINANCE_VIEWER` | `stc.finance-viewer` |
| TRANSERCO-001 | TRANSERCO | Quản trị tổ chức | `ORG_ADMIN` | `transerco.org-admin` |
| TRANSERCO-002 | TRANSERCO | Kế toán | `OPERATOR_ACCOUNTANT` | `transerco.operator-accountant` |
| TRANSERCO-003 | TRANSERCO | Nhân viên quầy | `OPERATOR_STAFF` | `transerco.operator-staff` |
| METRO-001 | METRO | Quản trị tổ chức | `ORG_ADMIN` | `metro.org-admin` |
| METRO-002 | METRO | Kế toán | `OPERATOR_ACCOUNTANT` | `metro.operator-accountant` |
| METRO-003 | METRO | Nhân viên quầy, ga | `OPERATOR_STAFF` | `metro.operator-staff` |

Tên ngắn tổ chức: "Trung tâm QL&ĐH", "Sở Xây dựng", "Sở Tài chính", "Transerco", "Metro" (srs-01 §3.3). Phần trước @ ghép từ mã tổ chức và `RoleCode` (Q78 (1) chỉ cho ví dụ, chưa cố định cách ghép); xin xác nhận khi duyệt plan.

### Lát 1–10 — service và controller

| Lát | Hàm (service) | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|---|
| 1, 8 | `AuthService.login` | `LoginRequest(email, password)` | Nhân viên: 200 `LOGIN_OTP_SENT` + `LoginResponse(otpRequired = true)`, không có phiên, OTP `LOGIN` gửi tới `Destination`. Hành khách: 200 `LOGIN_SUCCESS` + `LoginResponse(otpRequired = false, user)`, phiên hành khách, không gửi OTP | `LOGIN_FAILED` (email không có, sai mật khẩu, tài khoản `SERVICE`/`SYSTEM`; cùng một câu cho mọi loại); `ACCOUNT_LOCKED`; sau khi đúng mật khẩu: `ACCOUNT_DISABLED`, `ACCOUNT_PENDING_VERIFICATION` (hành khách), `OTP_RESEND_TOO_SOON`, `OTP_SEND_LIMIT_EXCEEDED` (nhân viên) | UP-IAM-02, 12, 21, 22, 24, 26; Q68, Q80 |
| 2 | `AuthService.verifyLoginOtp` | `OtpVerifyRequest(email, code)` | 200 `LOGIN_SUCCESS` + `CurrentUserResponse` (có `mustChangePassword`); phiên nhân viên; `IsVerified = true`; `LastLoginAt`; `FailedLoginCount = 0`; mã bị xóa | `OTP_INVALID` (tăng `OtpFailedCount` và `FailedLoginCount`), `OTP_EXPIRED`, `OTP_NOT_AVAILABLE`, `ACCOUNT_LOCKED`, `ACCOUNT_DISABLED` | UP-IAM-12, 21, 23 |
| 2 | `AuthService.resendLoginOtp` | `EmailRequest(email)` | 200 `OTP_RESENT_IF_PENDING` luôn giống nhau. Chỉ gửi khi tài khoản `STAFF` có mã `LOGIN` chờ và qua giới hạn gửi | — | Q64b, UP-IAM-22 |
| 3 | `AuthService.getCurrentUser` | phiên | 200 `CurrentUserResponse(userAccountId, userType, email, fullName, organizationId, roles, permissions, mustChangePassword)` | `UNAUTHENTICATED`, `PASSWORD_CHANGE_REQUIRED` | UP-IAM-04, 09, 14, 23 |
| 3 | `AuthService.logout` | phiên | 200 `LOGOUT_SUCCESS`, phiên bị xóa, cookie xóa, `tblSystemLog` `LOGOUT` | `UNAUTHENTICATED` | UP-IAM-25 |
| 3 | `AuthController.csrf` | — | 200 `CSRF_TOKEN_ISSUED` + `CsrfTokenResponse(headerName, token)`, cookie `XSRF-TOKEN` | — | Q73 |
| 4 | `AuthService.changePassword` | `ChangePasswordRequest(currentPassword, newPassword)` | 200 `PASSWORD_CHANGED`; `MustChangePassword = false`; `PasswordChangedAt`; phiên khác bị xóa (`PASSWORD_CHANGED`), phiên này giữ | `CURRENT_PASSWORD_INCORRECT`, `NEW_PASSWORD_SAME_AS_CURRENT`, `PASSWORD_POLICY_VIOLATION`, `PASSWORD_TOO_LONG` | UP-IAM-25, 27, 28 |
| 5 | `AuthService.register` | `PassengerRegisterRequest(fullName, email, password)` | 200 `REGISTER_OTP_SENT`; tài khoản `PASSENGER` `PENDING` (dùng lại dòng `PENDING` quá 24 giờ, ghi mật khẩu mới); `tblMfaFactor` `EMAIL_OTP`; OTP `REGISTER`. Họ tên không lưu (Q44) | `EMAIL_ALREADY_REGISTERED` (email thuộc bất kỳ tài khoản nào, kể cả nhân viên; trừ hành khách `PENDING` quá 24 giờ; câu báo không nói loại tài khoản), `PASSWORD_POLICY_VIOLATION`, `PASSWORD_TOO_LONG`, lỗi validation | UP-IAM-18, 26, 28; Q80 |
| 6 | `AuthService.verifyRegistration` | `PassengerVerifyRequest(email, code, fullName)` | 200 `REGISTER_VERIFIED` + `CurrentUserResponse`; `ACTIVE`; `IsVerified`; `tblUserRole` `PASSENGER` (`GrantedBy` = `SYSTEM`); `tblPassenger` (`FullName`, `Email`, `EMAIL_OTP`, `ACTIVE`, `PreferredLanguage = vi`, `CreatedBy` = chính tài khoản); phiên hành khách | `OTP_INVALID` (không tăng `FailedLoginCount`), `OTP_EXPIRED`, `OTP_NOT_AVAILABLE`, `NO_PENDING_REGISTRATION` | UP-IAM-18, 24; Q44, Q48, Q70 |
| 7 | `AuthService.resendRegistrationOtp` | `EmailRequest(email)` | 200 `REGISTER_OTP_SENT`; mã `REGISTER` mới thay mã cũ | `NO_PENDING_REGISTRATION`, `OTP_RESEND_TOO_SOON`, `OTP_SEND_LIMIT_EXCEEDED` | UP-IAM-22 |
| 9 | `AuthService.requestPasswordReset` | `EmailRequest(email)` | 200 `RESET_OTP_SENT_IF_EXISTS` luôn giống nhau. Gửi OTP `RESET_PASSWORD` (thay mọi mã chờ) chỉ khi email thuộc tài khoản nhân viên hoặc hành khách `ACTIVE` và qua giới hạn gửi; vượt giới hạn thì không gửi, ghi `tblSystemLog` | — | UP-IAM-13, 22, 26; Q54, Q66, Q80 |
| 10 | `AuthService.verifyPasswordResetOtp` | `OtpVerifyRequest(email, code)` | 200 `RESET_OTP_VALID`; mã giữ nguyên | `OTP_INVALID` (tăng `OtpFailedCount`), `OTP_EXPIRED`, `OTP_NOT_AVAILABLE` | Q79 (a) |
| 10 | `AuthService.resetPassword` | `ResetPasswordRequest(email, code, newPassword)` | 200 `PASSWORD_RESET_SUCCESS`; mật khẩu mới; mã bị xóa; `FailedLoginCount = 0`, `LockedUntil` trống, `MustChangePassword = false`, `PasswordChangedAt`; mọi phiên bị xóa (`PASSWORD_CHANGED`) | `PASSWORD_POLICY_VIOLATION`, `PASSWORD_TOO_LONG` (kiểm trước mã, mã giữ nguyên), `OTP_INVALID`, `OTP_EXPIRED`, `OTP_NOT_AVAILABLE` | UP-IAM-13, 25, 28; Q79 (a) |

Mỗi hàm service có log `@Slf4j` vào/ra và ghi `SystemLogService.log` (rule backend). Không log mật khẩu, mã OTP, mã phiên.

Controller: một `AuthController` cho mọi endpoint (người dùng yêu cầu 23/10/2026: "Hãy gộp các controller vào AuthController không chia"). Đường dẫn không tách nhân viên và hành khách (Q80). DTO trong `dto.request.auth`, `dto.response.auth`. `UserMapper` (MapStruct) đổi sang `CurrentUserResponse`.

Hành vi spec không nêu mà plan tự định (xin duyệt cùng plan):
- `NO_PENDING_REGISTRATION` khi xin gửi lại hoặc xác minh OTP cho email không có tài khoản `PENDING` (T59, T62).
- Mật khẩu yếu ở bước đặt lại thì giữ mã (T82).
- Mã đúng nhưng sai mục đích (ví dụ mã `LOGIN` gửi tới đặt lại mật khẩu) trả `OTP_NOT_AVAILABLE` và không tính là một lần sai (T73, T80). UP-IAM-22 chỉ nói "từ chối".
- Bước 1 đăng nhập nhân viên gửi lại trong 60 giây thì trả `OTP_RESEND_TOO_SOON` (T23), vì UP-IAM-22 áp giới hạn cho mọi lần gửi mã.

## 5. File thay đổi

Package gốc `vn.unipass`.

| Package hoặc vị trí | File | Lát |
|---|---|---|
| `db/migration` | `V15__iam_login.sql`, `V16__user_session.sql`, `V17__iam_seed.sql` (mới) | 0 |
| gốc project Java | `pom.xml` (sửa) | 0 |
| `resources` | `application.properties` (sửa) | 0 |
| gốc repo | `docker-compose.yml`, `.env.example` (sửa). `.env` của người dùng: thêm biến mới, `SEED_STAFF_PASSWORD=Password@123`, bỏ `JWT_*` | 0 |
| `validator.password` | `StrongPassword`, `PasswordValidator` (mới) | 0 |
| `domain.auth` | `EmailAddress`, `OtpPurpose`, `OtpState`, `OtpVerification`, `LoginAttempts`, `SessionLifetime`, `RoleGrantValidity`, `OtpSender` (mới) | 0 |
| `config` | `AuthProperties`, `SessionConfig` (mới); `SecurityConfig`, `AppConfig`, `OpenApiConfig` (sửa) | 0 |
| `security` | `AuthenticatedUser`, `SpaCsrfTokenRequestHandler`, `RestSecurityErrorHandler`, `SessionCheckFilter`, `MailOtpSender` (mới, 5 file sau khi gộp theo yêu cầu 23/10/2026); `JwtService`, `CustomJwtDecoder`, `JwtAuthenticationEntryPoint` (xóa) | 0 |
| `util` | `SecurityUtils`, `SecurityContextService` (xóa) | 0 |
| `entity` | `MfaFactor`, `Staff`, `Role`, `Permission`, `UserRole`, `Organization`, `Passenger` (mới); `UserAccount` (sửa) | 0 |
| `enums` | `RoleScopeType`, `DataScope`, `FactorType`, `PassengerVerificationLevel`, `PassengerStatus`, `SessionRevokeReason` (mới) | 0 |
| `repository` | `MfaFactorRepository`, `StaffRepository`, `RoleRepository`, `UserRoleRepository`, `OrganizationRepository`, `PassengerRepository` (mới); `UserAccountRepository` (sửa: `findByLoginIdentifier`, email duy nhất toàn hệ thống, Q80) | 0 |
| `database` | `StaffSeeder` (mới); `DataSeeder` (xóa) | 0 |
| `service`, `service.impl` | `OtpService`, `UserSessionService`, `CurrentUserService` (lát 0, dùng chung nhiều nơi; `CurrentUserService` là giao diện `AuthZ` cho module khác); `AuthService` + `AuthServiceImpl` chứa mọi luồng của `AuthController`: đăng nhập chung và OTP nhân viên (lát 1, 2, 8), người đang đăng nhập, đăng xuất, đổi mật khẩu (lát 3–4), hành khách đăng ký (lát 5–7), quên và đặt lại mật khẩu (lát 9–10). Gộp theo yêu cầu 23/10/2026 | 0–10 |
| `controller` | `AuthController` sửa, chứa mọi endpoint lát 1–10 | 1–10 |
| `dto.request.auth` | `LoginRequest` (viết lại: email, mật khẩu), `OtpVerifyRequest`, `EmailRequest`, `ChangePasswordRequest`, `PassengerRegisterRequest`, `PassengerVerifyRequest`, `ResetPasswordRequest` (mới); `RegisterRequest` (xóa) | 1–10 |
| `dto.response.auth` | `CurrentUserResponse`, `CsrfTokenResponse`, `LoginResponse` (mới); `AuthResponse`, `UserResponse` (xóa) | 0, 1, 3 |
| `mapper` | `UserMapper` (sửa) | 3 |
| `constant`, `exception` | `ResponseMessage`, `ErrorCode` (sửa theo §3.6; mỗi lát chỉ thêm mục mình dùng); `PredefinedRole` (xóa) | 0–10 |

Không đổi: các bảng ngoài SPECS §3, fare, wallet, công thức tiền.

## 5a. Merge develop `b23a19b` (26/10/2026, xem §9)

| Package hoặc vị trí | File |
|---|---|
| `config` | `SecurityConfig` (bản UNI-13 + `API_BASE_PATH`), `OpenApiConfig` (scheme cookie `SESSION`) |
| `security` | `SessionCheckFilter` (nhận `apiBasePath`) |
| `controller` | `AuthController` (`/auth`, annotation OpenAPI) |
| `dto.request.auth`, `dto.response.auth` | 9 DTO auth: `@Schema`; `CsrfTokenResponse`; `RegisterRequest`, `UserResponse` giữ xóa |
| `entity` | `UserAccount` (giữ bản UNI-13) |
| `resources` | `application.properties` (`springdoc.swagger-ui.csrf.enabled`) |
| gốc repo | `.env.example`, `docker-compose.yml` (`API_BASE_PATH`), `scripts/init-env.mjs` (khóa của UNI-13 thay `JWT_*`) |
| `docs/api` | `openapi.json`, `chia-duyet.md`, `README.md`: sinh lại bằng `node scripts/export-openapi.mjs` ở bước 4 |

## 6. Test (tạo ở bước 4 của từng lát, chưa tạo bây giờ)

Vị trí: thư mục test Java của project, package `vn.unipass`.

### 6.1 Ca scenario (T-id trong TEST.md)

`@SpringBootTest` + `MockMvc` trên PostgreSQL thật, giống cách `SchemaMigrationTest` đang làm: lớp nền `AuthScenarioSupport` tạo database `unipass_auth_test` trống, Flyway chạy, `StaffSeeder` chạy. Bean thay thế trong test: `RecordingOtpSender` (fake của cổng `OtpSender`, giữ mã đã gửi theo email) và `MutableClock` (đồng hồ cố định, chỉnh được). Hết hạn phiên kiểm bằng cách sửa `LAST_ACCESS_TIME`/`CREATION_TIME` của dòng `tblUserSession` bằng SQL rồi gọi lại. Một controller chỉ có trong test (`PermissionProbeController`, `@PreAuthorize("hasAuthority('SETTLEMENT:APPROVE')")`) để kiểm UP-IAM-04.

| File | Lát | Ca |
|---|---|---|
| `SchemaMigrationTest` (sửa) | 0 | T1–T5 |
| `auth.IamSeedScenarioTest` | 0 | T6–T14 |
| `auth.StaffLoginScenarioTest` (nhánh nhân viên của `auth/login`) | 1 | T15–T23 |
| `auth.StaffLoginOtpScenarioTest` | 2 | T24–T33 |
| `auth.SessionScenarioTest` | 3 | T34–T43 |
| `auth.ChangePasswordScenarioTest` | 4 | T44–T47 |
| `auth.PassengerRegisterScenarioTest` | 5 | T48–T55 |
| `auth.PassengerVerifyScenarioTest` | 6 | T56–T59 |
| `auth.PassengerResendOtpScenarioTest` | 7 | T60–T62 |
| `auth.PassengerLoginScenarioTest` (nhánh hành khách của `auth/login`) | 8 | T63–T69 |
| `auth.ForgotPasswordScenarioTest` | 9 | T70–T74 |
| `auth.ResetPasswordScenarioTest` | 10 | T75–T82 |
| Thủ công với Mailpit và `docker compose` | 1, 3 | T83, T84 |

### 6.2 Unit test (U-id trong TEST.md)

JUnit 5 thuần, không boot Spring, `Clock` cố định.

| File | Lát | Ca |
|---|---|---|
| `validator.password.PasswordValidatorTest` | 0 | U1–U7 |
| `domain.auth.EmailAddressTest` | 0 | U8 |
| `domain.auth.OtpStateTest` | 0 | U9–U17 |
| `domain.auth.LoginAttemptsTest` | 0 | U18–U21 |
| `domain.auth.SessionLifetimeTest` | 0 | U22–U23 |
| `domain.auth.RoleGrantValidityTest` | 0 | U24–U26 |

### 6.3 Lệnh test

Chạy trong thư mục có `pom.xml` của project Java, sau khi PostgreSQL của `docker compose` đã chạy, và nạp biến `.env` vào môi trường PowerShell:

```powershell
Get-Content ..\.env | Where-Object { $_ -match '^[A-Z_]+=' } | ForEach-Object { $k, $v = $_ -split '=', 2; Set-Item "env:$k" $v }
.\mvnw.cmd -B test-compile
.\mvnw.cmd -B -Dtest="SchemaMigrationTest,IamSeedScenarioTest" test
.\mvnw.cmd -B -Dtest="PasswordValidatorTest,EmailAddressTest,OtpStateTest,LoginAttemptsTest,SessionLifetimeTest,RoleGrantValidityTest" test
```

Mỗi lát sau chạy `-Dtest` với các file của lát đó. Lát 10 chạy thêm toàn bộ: `.\mvnw.cmd -B test`.

## 7. Overview (tạo ở bước 4 sau khi test qua, chưa tạo bây giờ)

Skill `unipass-implement` và rule `unipass-backend` cấm viết tài liệu ở bước 3; ba trang dưới viết ở bước 4.

Chủ module: Kiên (srs-01). Theo `unipass-overview-docs`:

- `docs/overview/chuong-1-co-so/kien/uni-13-dang-nhap.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-13-dang-nhap.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-13-dang-nhap.md`
- Một dòng trong `docs/overview/00-muc-luc.md`

Rule `unipass-backend` nói tài liệu chỉ viết sau bước 4, còn orchestrator nói viết cuối bước 3 với cột test `Chưa chạy`. Plan theo orchestrator, vì orchestrator là quy trình gốc.

## 8. Giá vé

Task không chạm giá, cước, phân bổ. Không cần ca 8.595, hold/release, 216.585 + 83.415.

## 9. Merge develop `b23a19b` (approve 2 ngày 26/10/2026)

Develop (PR #22) thêm `API_BASE_PATH` + `WebConfig` (tiền tố cho mọi controller), skill `unipass-api-docs`, `docs/api/` sinh từ Swagger. Develop vẫn là bản JWT, nên các DTO nó gắn `@Schema` (`AuthResponse`, `UserResponse`, `RegisterRequest`) đã bị UNI-13 xóa.

1. Conflict: giữ xóa `RegisterRequest`, `UserResponse`. `CsrfTokenResponse` giữ `headerName`, `token`, thêm `@Schema`. `UserAccount` giữ bản UNI-13.
2. `SecurityConfig`: bản UNI-13 (CSRF cookie, `SessionCheckFilter`, không JWT). Danh sách public của UNI-13 viết tương đối, ghép `API_BASE_PATH` như develop.
3. `SessionCheckFilter`: `/auth/change-password`, `/auth/logout` ghép `API_BASE_PATH`.
4. API docs theo `unipass-api-docs`: `@Tag`, `@Operation`, `@ApiResponses` (mã lỗi lấy từ `AuthServiceImpl`), `@SecurityRequirements` rỗng cho endpoint public; `@Schema` cho DTO auth; `OpenApiConfig` dùng scheme cookie `SESSION`; Swagger UI gửi header CSRF.
5. Env: `API_BASE_PATH` vào `.env.example`, `docker-compose.yml`. `init-env.mjs` thay `JWT_*` bằng khóa của UNI-13; `SEED_STAFF_PASSWORD` không sinh ngẫu nhiên vì phải qua UP-IAM-28.
6. Test: không đổi giá trị mong đợi. `AuthScenarioSupport.API = "/api/v1/auth"` khớp `API_BASE_PATH=/api/v1` trong `.env`. Bước 4 chạy lại `.\mvnw.cmd -B clean test` (120 test), rồi `node scripts/export-openapi.mjs`.
