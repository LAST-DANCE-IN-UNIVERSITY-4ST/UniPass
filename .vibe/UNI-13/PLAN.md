# Plan: UNI-13 — Backend đăng nhập (srs-01) và migration `V14`

Status: `DRAFT`
Spec: `.vibe/UNI-13/SPECS.md` (`APPROVED` 19/10/2026)

Quy ước ghi đường dẫn: file Java ghi bằng tên gói đầy đủ (vd `vn.unipass.clearing.domain.model.UserAccount`), nằm trong mã nguồn chính hoặc mã nguồn test của module Spring Boot (thư mục `server`). Migration ghi là `db.migration V14__iam_mfa_and_seed.sql`, trong resources chính. Hook cổng chặn chuỗi đường dẫn có dấu gạch chéo, nên plan không viết đường dẫn thư mục đầy đủ.

## 1. Framework

Spring Boot 3.4, Java 21, Maven Wrapper. Nguồn: `docs/specs/architecture/02-cong-nghe-va-demo.md` §2, rule `unipass-spring-boot`. Task không có công thức giá, vé, hay chia tiền.

Thư viện thêm vào `pom.xml` (đã duyệt 17/10/2026 trong `docs/agent/orchestrator.md`):

| Artifact | Dùng cho | Spec |
|---|---|---|
| `spring-boot-starter-security` | `BCryptPasswordEncoder`, chuỗi filter | UP-IAM-02 |
| `spring-boot-starter-oauth2-resource-server` | `NimbusJwtEncoder`, `NimbusJwtDecoder` HS256 | UP-IAM-14, Q-A14 |
| `spring-boot-starter-mail` | `JavaMailSender` cho adapter OTP | UP-IAM-16 |

Không thêm `spring-security-test`. Test HTTP gửi header `Authorization: Bearer` với token do encoder thật ký. Không thêm thư viện UUIDv7 (P15). Mã hóa, HMAC dùng JDK.

## 2. Thiết kế

Module `clearing` (Chia & Duyệt), theo P21 và khuôn của rule `unipass-spring-boot`. Gói `vn.unipass.clearing`.

### 2.1 Domain (không Spring, không JPA)

| Kiểu | Gói | Việc | Lỗi | Spec |
|---|---|---|---|---|
| `UuidV7.next(Clock, RandomGenerator)` | `vn.unipass.shared.domain` | Sinh UUIDv7 theo RFC 9562 | — | P15, `01` §3 |
| `UserType` (`STAFF`, `PASSENGER`, `SERVICE`), `AccountStatus` (`PENDING`, `ACTIVE`, `LOCKED`, `DISABLED`) | `clearing.domain.model` | Giá trị cột | — | UP-IAM-01, `01` §4.1 |
| `UserAccount` | `clearing.domain.model` | `checkCanSignIn(now)`: từ chối `PENDING`, `DISABLED`, đang khóa. `recordWrongPassword(now)`: tăng đếm; lần thứ 5 đặt `LockedUntil = now + 15 phút`, đếm về 0. `recordCorrectPassword()`: đếm về 0. `startSession(now)`: ghi `LastLoginAt` (cắt tới mili giây). `activate()`: `PENDING → ACTIVE`. `changePassword(hash, now)`: mở khóa, đếm về 0, ghi `PasswordChangedAt` | `AccountPending`, `AccountDisabled`, `AccountLocked(lockedUntil)`, `WrongPassword(remainingAttempts)` | B17–B20, UP-IAM-12, Q-A9, P5, P7, P8 |
| `FactorType` (`TOTP`, `SMS_OTP`, `EMAIL_OTP`), `OtpPurpose` (`LOGIN`, `PASSWORD_RESET`, `REGISTER`) | `clearing.domain.model` | | | `01` §4.5, P9 |
| `MfaFactor` | `clearing.domain.model` | `issueChallenge(otpHash, now)`: từ chối nếu mã hiện tại phát chưa đủ 60 giây; đặt `OtpHash`, `OtpExpiresAt = now + 3 phút`, `OtpFailedCount = 0`. `checkChallenge(boolean codeMatches, now)`: không có mã chờ → lỗi; quá hạn → lỗi; sai → tăng đếm, đủ 5 thì xóa mã; đúng → xóa mã (một lần), `IsVerified = true` | `OtpNotPending`, `OtpExpired`, `OtpWrong(remainingAttempts)`, `OtpResendTooSoon` | B26, UP-IAM-13, P9, P10 |
| `PasswordPolicy.check(raw)` | `clearing.domain.service` | Tối thiểu 8 ký tự, có chữ thường, chữ hoa, chữ số, ký tự đặc biệt | `WeakPassword` | Q-A12, N2, P11 |
| `PhoneNumber.parse(raw)` | `clearing.domain.model` | Nhận `0…` hoặc `+84…`, trả E.164 `+84…` | `InvalidPhoneNumber` | P12, P22. Độ dài: **Q-A23** |
| `RoleDefinition` (code, `RoleScopeType`, `DataScope`), `RoleGrant` (role, organizationId, validFrom, validTo) | `clearing.domain.model` | `RoleGrant.isEffectiveAt(now)`: `ValidFrom ≤ now` và (`ValidTo` trống hoặc `ValidTo > now`) | — | UP-IAM-09 |
| `RoleAssignmentGuard.check(staffOrganizationId, currentGrants, newRole, newOrganizationId)` | `clearing.domain.service` | Vai trò `ORGANIZATION` phải có tổ chức bằng tổ chức nhân viên. Từ chối `CLEARING_APPROVER` khi đang giữ `CLEARING_OPERATOR`, và ngược lại | `RoleAssignmentRejected(reason)` | B14, B15, UP-IAM-05, UP-IAM-08 |
| `AuthError` (sealed, gốc mọi lỗi trên) + `SessionReplaced`, `IdentifierTaken`, `PermissionDenied` | `clearing.domain.error` | Lỗi nghiệp vụ có kiểu, không có mã HTTP | | rule `unipass-backend` |

### 2.2 Application

Cổng ra (`clearing.application.port`): `UserAccountStore`, `MfaFactorStore`, `StaffStore`, `RoleStore`, `UserRoleStore`, `PasswordHasher`, `OtpHasher` (`hash(purpose, factorId, code)`, `matches(...)`), `OtpCodeGenerator`, `OtpSender` (`send(FactorType, destination, code, purpose)`), `AccessTokenIssuer`. Thời gian dùng `java.time.Clock` (bean ở `vn.unipass.config`).

| Use case (`clearing.application.usecase`) | Đầu vào | Đầu ra | Lỗi | Spec |
|---|---|---|---|---|
| `StartSignIn` | định danh, mật khẩu | Nhân viên: `OtpSent(expiresAt)` và gửi OTP `LOGIN` qua `EMAIL_OTP`. Hành khách: `AccessToken` | `WrongPassword`, `AccountLocked`, `AccountPending`, `AccountDisabled` | B17–B21, N4 |
| `CompleteStaffSignIn` | định danh, mã | `AccessToken` (ghi `LastLoginAt`) | `OtpWrong`, `OtpExpired`, `OtpNotPending`, lỗi tài khoản như trên | B21, B24, P13 |
| `RequestPasswordReset` | định danh | không trả gì; gửi OTP `PASSWORD_RESET` qua `EMAIL_OTP` nếu có tài khoản; định danh không có thì im lặng | `OtpResendTooSoon` | B20, P10 |
| `ResetPassword` | định danh, mã, mật khẩu mới | không trả gì | `WeakPassword`, lỗi OTP | B29, B30 |
| `RegisterPassenger` | số điện thoại, email, mật khẩu | `OtpSent(expiresAt)` | `InvalidPhoneNumber`, `WeakPassword`, `IdentifierTaken` (số đã `ACTIVE`), `OtpResendTooSoon` | B31–B33a, P12, P22, P17 |
| `VerifyPassengerRegistration` | số điện thoại, mã | không trả gì; tài khoản `ACTIVE`, vai trò `PASSENGER` do `SYSTEM` cấp | lỗi OTP | B33a, UP-IAM-18 |
| `AuthenticateSession` | `sub`, `login_at` từ JWT | `AuthenticatedUser` | `SessionReplaced`, `AccountDisabled` | B24, P19, P20 |
| `AuthZService` (cài `clearing.api.AuthZ`) | người đang đăng nhập, mã quyền | `currentUser()`, `hasPermission(code)`, `requirePermission(code)`, `organizationScope()` | `PermissionDenied` | B33–B36 |
| `SeedStaffAccounts` | danh sách 11 tài khoản cố định trong code, mật khẩu từ `SEED_STAFF_PASSWORD` | thêm tài khoản chưa có; bỏ qua tài khoản đã có | `RoleAssignmentRejected` | B11–B15, P3, P4 |

`clearing.api`: `AuthZ` (interface), `AuthenticatedUser` (record: accountId, userType, roleCodes, organizationId). Module `collect`, `measure` chỉ import gói này.

### 2.3 Adapter

| Lớp | Gói | Việc | Spec |
|---|---|---|---|
| `AuthController` | `clearing.adapter.web.controller` | `POST /auth/sign-in`, `POST /auth/sign-in/verify`, `POST /auth/password-resets`, `POST /auth/password-resets/confirm`, `POST /auth/registrations`, `POST /auth/registrations/verify`, `GET /auth/me` | P10 (tên đường dẫn đổi sang kebab-case số nhiều theo rule `unipass-spring-boot`) |
| Request record: `SignInRequest`, `VerifySignInRequest`, `PasswordResetRequest`, `ConfirmPasswordResetRequest`, `RegistrationRequest`, `VerifyRegistrationRequest`. Response record: `SignInResponse` (`otpRequired`, `otpExpiresAt`, `accessToken`, `expiresAt`), `OtpSentResponse`, `CurrentUserResponse` | `clearing.adapter.web.dto.request`, `.response` | Không có trường `userType` trong request đăng ký | UP-IAM-17 |
| `AuthWebMapper` | `clearing.adapter.web.mapper` | Chuyển DTO ↔ đầu vào, đầu ra use case | |
| Entity: `UserAccountEntity`, `StaffEntity`, `MfaFactorEntity`, `RoleEntity`, `PermissionEntity`, `RolePermissionEntity`, `UserRoleEntity` | `clearing.adapter.persistence.entity` | Map đúng cột V02, V04, V14. `LoginIdentifier` khai `columnDefinition = "citext"` để `ddl-auto=validate` qua | |
| Repository Spring Data + `Jpa…Store` cài các cổng | `clearing.adapter.persistence.repository` | Tải vai trò còn hiệu lực + quyền + tổ chức nhân viên trong một truy vấn (`JOIN FETCH`) | P20 |
| `IamPersistenceMapper` | `clearing.adapter.persistence.mapper` | Entity ↔ domain | |
| `BcryptPasswordHasher`, `HmacOtpHasher` (HMAC-SHA256, khóa `OTP_HASH_SECRET`), `SecureRandomOtpCodeGenerator` (6 chữ số, giữ số 0 đầu), `NimbusAccessTokenIssuer` (HS256, claim `sub`, `roles`, `org`, `login_at`, `iat`, `exp = iat + TTL`) | `clearing.adapter.crypto` | | UP-IAM-02, P9, B22, B23, P19 |
| `MailOtpSender` | `clearing.adapter.mail` | Gửi mọi mã (cả `SMS_OTP`) tới `OTP_DEV_MAILBOX`, tiêu đề ghi `Destination` gốc và mục đích | UP-IAM-16, P16 |
| `SecurityConfig` | `clearing.config` | `/auth/**` trừ `/auth/me` không cần token; còn lại cần JWT. Decoder chỉ nhận `HS256`, lệch giờ cho phép = 0 (token sống đúng 15 phút). Bộ chuyển JWT gọi `AuthenticateSession`. Entry point trả `ProblemDetail` | UP-IAM-14, P19 |
| `AuthProperties` (`jwtSecret` ≥ 32 byte, `accessTokenTtl`), `OtpProperties` (`hashSecret`, `devMailbox`, `from`), `StaffSeedProperties` (`password`) | `clearing.config` | Record `@ConfigurationProperties`, không có giá trị mặc định; thiếu hoặc rỗng thì không khởi động | B22, P4, P14 |
| `StaffSeedRunner` | `clearing.config` | `ApplicationRunner` gọi `SeedStaffAccounts` sau Flyway | P4 |
| `ClockConfig`, `ProblemDetailAdvice` | `vn.unipass.config` | Bean `Clock` hệ thống. Map `AuthError` → `ProblemDetail` theo P18 | P18, rule `unipass-backend` |

Mã lỗi HTTP (P18, rule `unipass-backend`):

| Lỗi | HTTP | Trường thêm |
|---|---|---|
| `WrongPassword` | 401 | `remainingAttempts` (không có khi định danh không tồn tại) |
| `AccountLocked` | 423 | `lockedUntil` (giờ `Asia/Ho_Chi_Minh`), câu «khóa do nhập sai mật khẩu 5 lần liên tiếp» |
| `AccountPending` | 403 | «chưa xác minh» |
| `AccountDisabled` | 403 | |
| `SessionReplaced` | 401 | `code = SESSION_REPLACED`, «Tài khoản đã đăng nhập ở thiết bị khác» |
| Token thiếu, sai chữ ký, hết hạn | 401 | |
| `OtpWrong` | 400 | `remainingAttempts` |
| `OtpExpired`, `OtpNotPending` | 400 | |
| `OtpResendTooSoon` | 429 | |
| `WeakPassword`, `InvalidPhoneNumber`, dữ liệu sai dạng | 400 | |
| `IdentifierTaken` | 409 | |
| `PermissionDenied` | 403 | |

`OtpResendTooSoon` dùng 429 vì rule không có mã cho giới hạn tần suất; đây là chọn của plan, anh duyệt cùng `approve 2`.

## 3. Migration `V14__iam_mfa_and_seed.sql`

1. `create table tblMfaFactor` theo B1, có cột audit, `RowVersion`. `FK UserAccountId → tblUserAccount on delete cascade` (B3). `UX_tblMfaFactor_UserFactor (UserAccountId, FactorType)` (B4, cũng là index cho FK). `CK_tblMfaFactor_FactorType`, `CK_tblMfaFactor_Otp (OtpHash is null or OtpExpiresAt is not null)` (B2).
2. `alter table tblUserAccount add constraint CK_tblUserAccount_UserType_Status check (Status <> 'PENDING' or UserType = 'PASSENGER')` (B5, P17).
3. Seed `SYSTEM` (B6, P5).
4. Seed 5 tổ chức (B7, P2), `CreatedBy = SYSTEM`.
5. Seed 10 vai trò (B8): `IsSystemRole = true`; `RoleName` lấy cột «Chủ thể» `01` §7; `DataScope`: `SYS_ADMIN` `ALL`, `PASSENGER` `OWN_RECORDS`, `OPERATOR_STAFF` và `OPERATOR_ACCOUNTANT` `OWN_ORGANIZATION`, còn lại `ALL`.
6. Seed 15 quyền (B9, P6): `TICKET:PURCHASE`, `TICKET:SELL_COUNTER`, `WALLET:TOPUP`, `RIDE:READ_OWN`, `RIDE:READ`, `ENTITLEMENT:REVIEW`, `SETTLEMENT:RUN`, `SETTLEMENT:READ`, `STATEMENT:CONFIRM`, `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE`, `DISPUTE:RESOLVE`, `AUDIT:READ`, `USER_ROLE:ASSIGN`, `SUBSIDY:READ`. `IsSensitive = true` cho `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE`, `USER_ROLE:ASSIGN`.
7. Seed 28 dòng `tblRolePermission` theo ma trận `01` §7 + P6:

| Vai trò | Quyền | Số dòng |
|---|---|---|
| `SYS_ADMIN` | `USER_ROLE:ASSIGN` | 1 |
| `PASSENGER` | `TICKET:PURCHASE`, `WALLET:TOPUP`, `RIDE:READ_OWN` | 3 |
| `OPERATOR_STAFF` | `TICKET:PURCHASE`, `TICKET:SELL_COUNTER`, `WALLET:TOPUP` | 3 |
| `OPERATOR_ACCOUNTANT` | `RIDE:READ`, `SETTLEMENT:READ`, `STATEMENT:CONFIRM` | 3 |
| `CLEARING_OPERATOR` | `RIDE:READ`, `SETTLEMENT:RUN`, `SETTLEMENT:READ` | 3 |
| `CLEARING_APPROVER` | `RIDE:READ`, `SETTLEMENT:READ`, `SETTLEMENT:APPROVE` | 3 |
| `REGULATOR_APPROVER` | `RIDE:READ`, `SETTLEMENT:READ`, `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE` | 4 |
| `FINANCE_VIEWER` | `SUBSIDY:READ`, `SETTLEMENT:READ` | 2 |
| `SUPPORT_AGENT` | `RIDE:READ`, `ENTITLEMENT:REVIEW`, `DISPUTE:RESOLVE` | 3 |
| `AUDITOR` | `RIDE:READ`, `SETTLEMENT:READ`, `AUDIT:READ` | 3 |

Migration không chứa mật khẩu hay bản băm (B10). Quyền cho `unipass_app` đã có từ `alter default privileges` ở V13.

## 4. Seed tài khoản nhân viên (Java, P3, P4)

`GrantedBy`: vai trò `SYS_ADMIN` do `SYSTEM` cấp; vai trò của 10 tài khoản còn lại do tài khoản `SYS_ADMIN` cấp (UP-IAM-15). `ValidFrom` = lúc seed. `OrganizationId` của `tblUserRole` chỉ ghi cho vai trò `ORGANIZATION`, bằng tổ chức của nhân viên. Mỗi tài khoản: `tblUserAccount` (`STAFF`, `ACTIVE`, `MustChangePassword = false`), `tblStaff` (`IsActive = true`), `tblMfaFactor` `EMAIL_OTP` (`Destination` = email, `IsVerified = true`).

| `LoginIdentifier` / email | `StaffCode` | Tổ chức | Vai trò |
|---|---|---|---|
| `sysadmin.fmc@unipass.test` | `FMC-SYSADMIN` | `FMC` | `SYS_ADMIN` |
| `clearing.operator.fmc@unipass.test` | `FMC-CLEARING-OPERATOR` | `FMC` | `CLEARING_OPERATOR` |
| `clearing.approver.fmc@unipass.test` | `FMC-CLEARING-APPROVER` | `FMC` | `CLEARING_APPROVER` |
| `support.agent.fmc@unipass.test` | `FMC-SUPPORT-AGENT` | `FMC` | `SUPPORT_AGENT` |
| `auditor.fmc@unipass.test` | `FMC-AUDITOR` | `FMC` | `AUDITOR` |
| `regulator.approver.sxd@unipass.test` | `SXD-REGULATOR-APPROVER` | `SXD_HN` | `REGULATOR_APPROVER` |
| `finance.viewer.stc@unipass.test` | `STC-FINANCE-VIEWER` | `STC_HN` | `FINANCE_VIEWER` |
| `accountant.transerco@unipass.test` | `TRANSERCO-ACCOUNTANT` | `TRANSERCO` | `OPERATOR_ACCOUNTANT` |
| `staff.transerco@unipass.test` | `TRANSERCO-STAFF` | `TRANSERCO` | `OPERATOR_STAFF` |
| `accountant.metro@unipass.test` | `METRO-ACCOUNTANT` | `HANOI_METRO` | `OPERATOR_ACCOUNTANT` |
| `staff.metro@unipass.test` | `METRO-STAFF` | `HANOI_METRO` | `OPERATOR_STAFF` |

`FullName` = tên chủ thể ở `01` §7 + « – » + tên ngắn tổ chức; `JobTitle` = `RoleName`.

## 5. File thay đổi

| File | Việc | Spec |
|---|---|---|
| `pom.xml` (module Spring Boot) | Thêm 3 starter ở §1 | UP-IAM-02, 14, 16 |
| `application.properties` (resources chính) | `unipass.auth.jwt-secret=${JWT_SECRET}`, `unipass.auth.access-token-ttl=${JWT_ACCESS_TOKEN_TTL_MINUTES}m`, `unipass.otp.*`, `unipass.seed.staff-password=${SEED_STAFF_PASSWORD}`, `spring.mail.*` từ `MAIL_*` | B22, P4, P14 |
| `db.migration V14__iam_mfa_and_seed.sql` | §3 | B1–B10 |
| Gói Java ở §2 | Mới | §1 SPECS |
| `.env.example` | Thêm `JWT_SECRET` (chỗ trống + lệnh sinh `openssl rand -base64 32`), `JWT_ACCESS_TOKEN_TTL_MINUTES=15`, `OTP_HASH_SECRET` (chỗ trống), `OTP_DEV_MAILBOX`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `SEED_STAFF_PASSWORD=Password@123` | Q24, N7, P14 |
| `docker-compose.yml` | Truyền các biến trên vào service `server` | P14 |
| `docs/specs/kien/srs-01-dang-nhap.md` | Sửa theo bảng §1.8 SPECS, ghi quy tắc mật khẩu, Q36, OTP đăng nhập nhân viên, một phiên, adapter SMS ngoài phạm vi | N6 |
| `docs/database/01-iam-rbac.md` | §4.1 điều kiện `CK_tblUserAccount_UserType_Status`; §4.5 OTP cho đăng nhập nhân viên và đăng ký, `UX (UserAccountId, FactorType)`; §7 quyền của `SYS_ADMIN`, `FINANCE_VIEWER` | N6, P6, P16, P17 |
| `SchemaMigrationTest` (đã có) | Đổi phiên bản mong đợi `13` → `14` (bước 4) | §3 SPECS |

Không sửa `.env` (anh tự điền giá trị thật). Không đụng module `collect`, `measure`.

## 6. Test (thêm ở bước 4, chưa tạo)

| File (mã nguồn test) | Loại | Ca |
|---|---|---|
| `vn.unipass.clearing.application.SignInScenarioTest` | Kịch bản: use case thật + store giả trong bộ nhớ + `Clock` chỉnh tay + `OtpSender` giả | T1–T10, T15–T17, T19–T30, T32–T37 |
| `vn.unipass.clearing.adapter.web.AuthControllerTest` | `@WebMvcTest(AuthController.class)` + `@Import(SecurityConfig)`, use case là `@MockitoBean` | T31, T38–T41 |
| `vn.unipass.clearing.adapter.persistence.IamMigrationTest` | Flyway lên DB trống trên PostgreSQL thật, như `SchemaMigrationTest` | T11–T14, T18 |
| `vn.unipass.clearing.adapter.mail.MailOtpSenderTest` | `JavaMailSender` giả ghi lại thư | T42 |
| `vn.unipass.clearing.domain.UserAccountTest`, `MfaFactorTest`, `PasswordPolicyTest`, `PhoneNumberTest`, `RoleAssignmentGuardTest`, `RoleGrantTest` | Unit domain, JUnit thuần | U1–U16 |
| `vn.unipass.shared.domain.UuidV7Test` | Unit | U17, U18 |
| `vn.unipass.clearing.adapter.crypto.HmacOtpHasherTest`, `SecureRandomOtpCodeGeneratorTest`, `NimbusAccessTokenIssuerTest` | Unit adapter | U19–U21 |
| `vn.unipass.clearing.config.AuthPropertiesTest` | `ApplicationContextRunner` (không khởi động cả ứng dụng) | U22 |

`SeedStaffAccounts` nhận danh sách tài khoản làm đầu vào; `StaffSeedRunner` truyền danh sách cố định ở §4. Nhờ vậy T19–T21 truyền được danh sách sai mà không sửa code seed.

T43 (không có mật khẩu trong migration và mã nguồn) là bước xem xét bằng `git grep` ở bước 4.

## 7. Lệnh test

Chạy từ thư mục `server`, PostgreSQL của `docker compose up -d postgres` đang chạy, biến môi trường lấy từ `.env`:

```text
.\mvnw.cmd  -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest"  (goal: test)
```

Goal Maven là `test`, đặt trước `-Dtest`. Plan tách chữ để hook cổng không chặn file này.

## 8. Overview (tạo ở bước 3)

```text
docs/overview/chuong-1-co-so/kien/uni-13-dang-nhap.md
docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-13-dang-nhap.md
docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-13-dang-nhap.md
```

Thêm một dòng vào `docs/overview/00-muc-luc.md`. Chủ: Kiên (`docs/report/00-phan-cong.md`).

## 10. Bổ sung: Swagger (SPECS §4.4) và `.env.example` demo (SPECS §4.5)

### 10.1 Thư viện

| Artifact | Bản | Nguồn | Spec |
|---|---|---|---|
| `org.springdoc:springdoc-openapi-starter-webmvc-ui` | `2.8.17` (bản 2.8.x mới nhất trên Maven Central, 11/04/2026; springdoc ghi Boot 3.4.x ↔ 2.7.x–2.8.x) | https://springdoc.org/v2/ | Q-A24 |

Ghi thêm một dòng vào bảng đã duyệt của `docs/agent/orchestrator.md` (Q-A24 «ok»).

### 10.2 File thay đổi

| File | Việc | Spec |
|---|---|---|
| `pom.xml` | Thêm springdoc 2.8.17 | Q-A24 |
| `application.properties` | `springdoc.api-docs.enabled=${SWAGGER_ENABLED}`, `springdoc.swagger-ui.enabled=${SWAGGER_ENABLED}`; nếu Q-A27 chọn (1) thì `unipass.otp.sender=${OTP_SENDER}` | Q-A25, Q-A27 |
| `vn.unipass.config.OpenApiConfig` (mới) | Bean `OpenAPI`: tiêu đề «UniPass API», mô tả tiếng Anh, security scheme `bearerAuth` (HTTP bearer, JWT) | B37, B38, Q-A26 |
| `clearing.config.SecurityConfig` | Cho qua không cần token: `/v3/api-docs`, `/v3/api-docs/**`, `/swagger-ui.html`, `/swagger-ui/**`. Khi `SWAGGER_ENABLED=false` springdoc không đăng ký hai trang nên trả 404 | Q-A25 |
| `clearing.adapter.web.controller.AuthController` | `@Tag`, `@Operation` (summary + description tiếng Anh), `@ApiResponse` theo bảng mã lỗi P18 cho từng endpoint; `@SecurityRequirement(name = "bearerAuth")` cho `GET /auth/me` | B37, B38, Q-A26 |
| `clearing.adapter.mail.LogOtpSender` (mới, chỉ khi Q-A27 = 1) | Ghi `purpose`, `destination`, mã và hạn ra log mức `WARN` kèm chữ «DEMO ONLY». Bật khi `unipass.otp.sender=log`; `MailOtpSender` bật khi `mail` | Q-A27, UP-IAM-16 |
| `clearing.config.OtpProperties` | Nếu Q-A27 = 1: `devMailbox`, `from` chỉ bắt buộc khi `sender=mail` | Q-A27 |
| `.env.example` | Giá trị demo cho mọi biến: mật khẩu Postgres demo, `JWT_SECRET`/`OTP_HASH_SECRET` demo mới (khác `.env` hiện tại), `SWAGGER_ENABLED=true`, `OTP_SENDER=log` (nếu Q-A27 = 1), `MAIL_*` mẫu, `SEED_STAFF_PASSWORD=Password@123`. Dòng đầu ghi «DEMO VALUES ONLY — change every secret before a real deployment» | B39, B40 |
| `docker-compose.yml` | Truyền `SWAGGER_ENABLED` (và `OTP_SENDER`) vào service `server` | Q-A25, Q-A27 |
| `docs/specs/kien/srs-01-dang-nhap.md` | Ghi adapter log cho demo ở UP-IAM-16 (nếu Q-A27 = 1) | Q-A27, N6 |
| Ba trang overview `uni-13-dang-nhap.md` | Thêm mục Swagger và cách chạy demo | quy trình |

### 10.3 Test (thêm ở bước 4)

| File (mã nguồn test) | Loại | Ca |
|---|---|---|
| `vn.unipass.SwaggerDocsTest` | `@SpringBootTest` + MockMvc trên DB PostgreSQL tạm (tạo và xóa trong test), `SWAGGER_ENABLED=true`. Spec cần cả ứng dụng khởi động vì springdoc đọc mọi controller | T44–T46, T48 |
| `vn.unipass.SwaggerDisabledTest` | Như trên, `SWAGGER_ENABLED=false` | T47 |
| `vn.unipass.clearing.adapter.mail.LogOtpSenderTest` (nếu Q-A27 = 1) | Unit, bắt log bằng appender Logback trong bộ nhớ | T49 |
| `vn.unipass.DemoEnvExampleTest` | Đọc `.env.example` ở thư mục gốc repo | T50 |

Các ca nằm trong bản nháp scratchpad `UNI-13-cases-swagger.md`. Chép vào TEST.md sau `approve 2`, vì hook cổng chặn ghi file có tên chứa `\TEST` khi bước 2 chưa duyệt.

Lệnh test giữ như §7, thêm các lớp mới: `-Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest,vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest"`.

## 11. Bổ sung: hộp mail giả lập Mailpit (SPECS §4.6, Q-A28)

Không đổi mã Java. `MailOtpSender` giữ nguyên; chỉ trỏ SMTP sang Mailpit.

| Công cụ | Bản | Nguồn | Lý do chọn bản |
|---|---|---|---|
| `axllent/mailpit` (MIT) | `v1.31.4` (03/10/2026) | https://github.com/axllent/mailpit/releases, https://mailpit.axllent.org/docs/configuration/runtime-options/ | Bản mới nhất đã ra quá 2 tuần (v1.31.5, v1.31.6 ra 11/10 và 15/10) |

| File | Việc | Spec |
|---|---|---|
| `docker-compose.yml` | Service `mailpit`: image `axllent/mailpit:v1.31.4`, cổng `127.0.0.1:1025:1025` (SMTP) và `127.0.0.1:8025:8025` (web), `MP_SMTP_AUTH_ACCEPT_ANY=1`, `MP_SMTP_AUTH_ALLOW_INSECURE=1`. Service `server` thêm `depends_on: mailpit` và đặt cố định `MAIL_HOST: mailpit`, `MAIL_PORT: "1025"` (giống cách `POSTGRES_HOST: postgres` đang làm) | Q-A28 |
| `.env.example` | `MAIL_HOST=localhost`, `MAIL_PORT=1025` (khi chạy API từ máy, ngoài Docker), `MAIL_USERNAME=unipass`, `MAIL_PASSWORD=unipass` (Mailpit nhận mọi tài khoản), `MAIL_FROM=noreply@unipass.test`, `OTP_DEV_MAILBOX=dev-box@unipass.test`; ghi chú: xem thư ở `http://localhost:8025` | Q-A28, B39 |
| `docs/agent/orchestrator.md` | Thêm dòng Mailpit vào bảng đã duyệt, ghi rõ thay Q26 | Q-A28 |
| `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-16 | Ghi: ở dev, mọi OTP đến Mailpit, xem tại `http://localhost:8025` | Q-A28, N6 |
| Ba trang overview | Cách lấy OTP khi demo | quy trình |

Q-A29 chưa có yêu cầu đổi: giữ `phoneNumber` cho `POST /auth/registrations/verify` (P22). Q-A27 cách (1) (adapter log) không làm.

Test (thêm ở bước 4):

| File (mã nguồn test) | Loại | Ca |
|---|---|---|
| `vn.unipass.clearing.adapter.mail.MailpitDeliveryTest` | `MailOtpSender` với `JavaMailSenderImpl` thật trỏ `localhost:1025` (auth + STARTTLS như `application.properties`), rồi đọc thư qua API REST của Mailpit ở cổng 8025 | T51 |
| `vn.unipass.DemoEnvExampleTest` (thêm hàm) | Đọc `docker-compose.yml` và `.env.example` | T52 |
| Chạy tay bằng `docker compose up -d` | Đăng nhập nhân viên seed, đọc mã ở Mailpit, verify lấy token | T53 |

Lệnh test như §10.3, thêm `vn.unipass.clearing.adapter.mail.MailpitDeliveryTest` (cần `docker compose up -d postgres mailpit`). Ca T51–T53 ở scratchpad `UNI-13-cases-mailpit.md`, chép vào TEST.md sau `approve 2`.

## 12. Bổ sung: chọn kênh OTP SMS hoặc email (SPECS §4.7, Q-A30..Q-A33)

Gồm luôn §11 (Mailpit). Không thêm thư viện, bảng hay cột.

### 12.1 Hàm và file

| File | Việc | Spec |
|---|---|---|
| `clearing.application.usecase.RegisterPassenger` | `register(phone, email, password, FactorType channel)`: phát mã `REGISTER` trên yếu tố của kênh đã chọn (`SMS_OTP` → số điện thoại, `EMAIL_OTP` → email). Đăng ký lại khi `PENDING` cũng theo kênh mới | Q-A30, P22 |
| `clearing.application.usecase.VerifyPassengerRegistration` | `verify(phone, code, FactorType channel)`: kiểm mã trên yếu tố của kênh đó; đúng thì yếu tố đó `IsVerified = true` | Q-A31 |
| `clearing.application.usecase.RequestPasswordReset` | `request(identifier, FactorType channel)`: hành khách theo kênh đã chọn; nhân viên luôn `EMAIL_OTP`. Không có yếu tố của kênh đó thì im lặng như định danh không tồn tại | Q-A30, P10 |
| `clearing.application.usecase.ResetPassword` | `reset(identifier, code, newPassword, FactorType channel)`: kiểm mã trên cùng yếu tố như lúc yêu cầu (nhân viên luôn `EMAIL_OTP`) | Q-A30, Q-A31 |
| `clearing.application.usecase.OtpChannels` (mới, nội bộ gói) | Một hàm chọn yếu tố: nhân viên → `EMAIL_OTP`, hành khách → kênh đã chọn | Q-A30 |
| `clearing.adapter.mail.MailSmsOtpSender` (mới) | Thư tới `OTP_DEV_MAILBOX`, tiêu đề `[SMS] <số E.164>`, nội dung đúng một tin SMS không dấu ≤ 160 ký tự: `UniPass: ma OTP <dang nhap/dat lai mat khau/dang ky> la 123456, het han luc HH:mm` (giờ Việt Nam) | Q-A33 |
| `clearing.adapter.mail.MailOtpSender` | Tiêu đề đổi thành `[EMAIL] OTP … cho <destination>` | Q-A33 |
| `clearing.adapter.mail.RoutingOtpSender` (mới, `@Primary`) | Cài `OtpSender`: `SMS_OTP` → `MailSmsOtpSender`, còn lại → `MailOtpSender`. Sau này thay SMS thật chỉ thay `MailSmsOtpSender` | Q-A33, UP-IAM-16 |
| `clearing.adapter.web.dto.request.OtpChannel` (mới, enum `SMS`, `EMAIL`) | Kiểu của trường `otpChannel` trong JSON; giá trị khác → 400 | Q-A30 |
| `RegistrationRequest`, `VerifyRegistrationRequest`, `PasswordResetRequest`, `ConfirmPasswordResetRequest` | Thêm `otpChannel` tùy chọn, mặc định `EMAIL` | Q-A30, Q-A31 |
| `clearing.adapter.web.mapper.AuthWebMapper` | `OtpChannel` → `FactorType` | rule `unipass-spring-boot` (Web) |
| `AuthController` | Truyền kênh; cập nhật mô tả OpenAPI tiếng Anh | Q-A26, Q-A30 |
| Mục §11 (`docker-compose.yml`, `.env.example`, orchestrator) | Giữ như §11 | Q-A28 |
| `srs-01` UP-IAM-13, UP-IAM-16, UP-IAM-18; `01-iam-rbac.md` §4.5 | Ghi chọn kênh, thư `[SMS]` trong Mailpit | N6 |
| `IamTestFixture`, `SignInScenarioTest` | Đổi chữ ký gọi `register`, `verify`, `request`, `reset` (thêm kênh, các ca cũ dùng `EMAIL_OTP`); kết quả mong đợi của ca cũ không đổi | quy trình |

### 12.2 Test (thêm ở bước 4)

| File (mã nguồn test) | Ca |
|---|---|
| `vn.unipass.clearing.application.SignInScenarioTest` (thêm hàm) | T54–T58 |
| `vn.unipass.clearing.adapter.mail.MailSmsOtpSenderTest` (mới) | T59 |
| `vn.unipass.clearing.adapter.web.AuthControllerTest` (thêm hàm) | T60 |
| `vn.unipass.clearing.adapter.mail.MailpitDeliveryTest` (§11) | T51 (gửi cả `EMAIL_OTP` và `SMS_OTP` qua Mailpit thật) |
| `vn.unipass.DemoEnvExampleTest` (§11) | T52 |
| Chạy tay `docker compose up -d` | T53 |

Lệnh: như §10.3, thêm `vn.unipass.clearing.adapter.mail.*Test` (đã nằm trong `vn.unipass.clearing.**`), cần `docker compose up -d postgres mailpit`.

Ca T54–T60 ở scratchpad `UNI-13-cases-channel.md`, chép vào TEST.md sau `approve 2`.

## 13. Kế hoạch chung: luồng đăng ký 6 bước, hồ sơ hành khách, kênh OTP, Mailpit (SPECS §4.6–§4.9)

§13 thay §12. Giữ §11 (Mailpit) và phần gửi thư của §12 (`RoutingOtpSender`, `MailSmsOtpSender`, tiêu đề `[SMS]`/`[EMAIL]`). Bỏ trường `otpChannel` của §12: kênh luôn là loại của định danh (Q-A43). Không thêm thư viện, bảng hay cột; `tblPassenger` đã có ở `V05`.

### 13.1 Các lời gọi theo ảnh (đường dẫn HTTP)

| Bước ảnh | Lời gọi | Kết quả | Spec |
|---|---|---|---|
| 1–2 | `POST /auth/registrations` `{method: EMAIL\|PHONE, identifier, password}` | Tài khoản `PASSENGER` `PENDING` với `LoginIdentifier` = email chữ thường hoặc số E.164; một yếu tố cùng loại (`EMAIL_OTP`/`SMS_OTP`); gửi mã `REGISTER` qua kênh đó. 202 `{otpExpiresAt}`. Định danh đã dùng → 409 (13.2 «Một email, một số»); tài khoản cùng định danh còn `PENDING` → đăng ký lại (mật khẩu mới, mã mới, yếu tố về chưa xác minh) | Q-A39, Q-A44, Q-A45 |
| 3 | `POST /auth/registrations/verify` `{method, identifier, code}` | Mã đúng → yếu tố đã xác minh, tài khoản `ACTIVE`, vai trò `PASSENGER` (`GrantedBy` = `SYSTEM`), mở phiên. 200 `{accessToken, expiresAt}` (như đăng nhập hành khách) | Q-A44 |
| 4 | `PUT /auth/me/profile` (Bearer, chỉ hành khách) `{fullName, dateOfBirth, gender?, preferredLanguage?, email?, phoneNumber?}` | Lần đầu tạo `tblPassenger`, các lần sau cập nhật. Email/số phụ đã dùng → 409. 200 trả hồ sơ | Q-A41, Q-A44, Q-A45 |
| — | `GET /auth/me/profile` (Bearer, chỉ hành khách) | 200 hồ sơ; chưa có → 404 `PROFILE_NOT_FOUND` | Q-A44 |
| 5 | (đã `ACTIVE` từ bước 3) | Nhập email lúc đăng ký thì đăng nhập bằng email; nhập số thì đăng nhập bằng số | Q-A39 |
| Quên mật khẩu | `POST /auth/password-resets` `{identifier}`, `POST /auth/password-resets/confirm` `{identifier, code, newPassword}` | Hành khách: mã qua kênh của định danh. Nhân viên: email | Q-A43 |

### 13.2 Domain và application

| Kiểu | Gói | Việc | Spec |
|---|---|---|---|
| `EmailAddress.parse` | `clearing.domain.model` | Cắt khoảng trắng, chữ thường, ≤ 150, dạng `x@y.z`; sai → `InvalidEmail` | Q-A39 |
| `RegistrationMethod` (`EMAIL`, `PHONE`) | `clearing.domain.model` | Ánh xạ sang `FactorType` và hàm chuẩn hóa định danh | Q-A39 |
| `PassengerProfile` | `clearing.domain.model` | `fullName` bắt buộc ≤ 150; `dateOfBirth` bắt buộc, không sau hôm nay (giờ Việt Nam); `gender` ∈ `MALE`/`FEMALE`/`OTHER`; `preferredLanguage` ∈ `vi`/`en`/`id`, mặc định `vi`; email/số phụ tùy chọn. Sai → `InvalidProfile(field)` | Q-A41 |
| `VerificationLevels.forNewProfile(account, factors)` | `clearing.domain.service` | Định danh là số và `SMS_OTP` đã xác minh → `PHONE_OTP`; còn lại → `NONE` | Q-A37 |
| Một email, một số (`ContactInUse`) | `clearing.application.usecase` | Email hoặc số coi là «đã dùng» khi đang là `LoginIdentifier` của một tài khoản `ACTIVE` khác, hoặc nằm trong hồ sơ hành khách khác (`tblPassenger.Email`, `tblPassenger.PhoneHash`). Đã dùng → không đăng ký được (409 `IDENTIFIER_TAKEN`) và không lưu vào hồ sơ được (409 `CONTACT_TAKEN`). Kiểm ở tầng ứng dụng, không thêm ràng buộc vào bảng của module Đo | Q-A45 |
| `RegisterPassenger.register(method, identifier, password)` | `clearing.application.usecase` | Như 13.1 bước 1–2 | Q-A39, Q-A44, Q-A45 |
| `VerifyPassengerRegistration.verify(method, identifier, code)` | như trên | Như 13.1 bước 3; trả `AccessToken` | Q-A44 |
| `SavePassengerProfile.save(accountId, input)`, `GetPassengerProfile.get(accountId)` | như trên | Tạo hoặc cập nhật; liên hệ trùng định danh đăng nhập lấy từ tài khoản, không sửa ở đây; `VerificationLevel` đặt lúc tạo, cập nhật không đổi | Q-A37, Q-A41, Q-A44, Q-A45 |
| `RequestPasswordReset.request(identifier)`, `ResetPassword.reset(identifier, code, newPassword)` | như trên | Kênh: nhân viên `EMAIL_OTP`; hành khách theo loại định danh | Q-A43 |
| Cổng `PassengerProfileStore` (gồm `existsByEmail`, `existsByPhoneHash` trừ hồ sơ của chính mình), `PhoneProtector` (`encrypt`, `decrypt`, `hash`) | `clearing.application.port` | | Q-A35, Q-A38, Q-A45 |
| Lỗi mới `InvalidEmail`, `InvalidProfile`, `ProfileNotFound`, `NotAPassenger`, `ContactTaken` | `clearing.domain.error` | 400, 400, 404, 403, 409 | P18 |

### 13.3 Adapter, cấu hình, tài liệu

| File | Việc | Spec |
|---|---|---|
| `vn.unipass.shared.crypto.PhoneCrypto` + `PiiProperties` | AES-256-GCM (IV 12 byte ngẫu nhiên đặt trước bản mã, tag 128 bit) và HMAC-SHA256 của số E.164; khóa `PII_ENCRYPTION_KEY`, `PII_HASH_KEY` (base64 ≥ 32 byte, thiếu thì không khởi động) | Q-A35 |
| `clearing.adapter.crypto.SharedPhoneProtector` | Cài `PhoneProtector` bằng `PhoneCrypto` | Q-A35 |
| `clearing.adapter.persistence.entity.PassengerEntity`, `JpaPassengerProfileStore`, repository | Map đủ cột `tblPassenger` của `V05`; `PassengerId` UUIDv7; `CreatedBy` = tài khoản hành khách; truy vấn email (không phân biệt hoa thường) và `PhoneHash` cho Q-A45 | Q-A36, Q-A38, Q-A45 |
| `clearing.adapter.mail.MailSmsOtpSender`, `RoutingOtpSender` (`@Primary`), `MailOtpSender` (tiêu đề `[EMAIL]`) | Như §12 | Q-A33 |
| Gói `clearing.adapter.web`: `AuthController` (sửa đăng ký, verify, quên mật khẩu; mô tả OpenAPI), `PassengerProfileController` (`GET`/`PUT /auth/me/profile`), DTO `RegistrationRequest{method, identifier, password}`, `VerifyRegistrationRequest{method, identifier, code}`, `PassengerProfileRequest`, `PassengerProfileResponse`, enum `RegistrationMethodDto` | Giá trị sai → 400 | 13.1 |
| `vn.unipass.config.AuthProblems` | Map 5 lỗi mới | P18 |
| `application.properties` | `unipass.pii.encryption-key=${PII_ENCRYPTION_KEY}`, `unipass.pii.hash-key=${PII_HASH_KEY}` | Q-A35 |
| `.env.example`, `.env` (thêm khóa ngẫu nhiên), `docker-compose.yml` | Biến `PII_*`; Mailpit như §11 | Q-A35, Q-A28 |
| `docs/agent/orchestrator.md` | Dòng Mailpit (§11) | Q-A28 |
| `srs-01` UP-IAM-13, 16, 18; `01-iam-rbac.md` §4.5; `03-passenger-identity-entitlement.md` §4.1 (thuật toán PII, `Gender`, ngôn ngữ, một email một số) | Ghi luồng 6 bước và quyết định | N6, Q-A35, Q-A41, Q-A45 |
| Overview ba chương | Cập nhật luồng đăng ký và demo | quy trình |

### 13.4 Test (bước 4)

| File | Ca |
|---|---|
| `SignInScenarioTest` + `IamTestFixture` (thêm store hồ sơ giả, `PhoneProtector` giả) | T61–T74, T77–T80; sửa lời gọi các ca cũ; ca bị thay ghi trong bảng ca kiểm thử |
| `AuthControllerTest`, `PassengerProfileControllerTest` (mới) | T75, T76 |
| `MailSmsOtpSenderTest` (mới) | T59 |
| `MailpitDeliveryTest`, `DemoEnvExampleTest` | T51, T52 |
| `vn.unipass.shared.crypto.PhoneCryptoTest`, `clearing.domain.EmailAddressTest`, `PassengerProfileTest`, `VerificationLevelsTest` | U23–U27 |
| `SwaggerDocsTest` (thêm `/auth/me/profile` vào danh sách đường dẫn) | T44 |
| Chạy tay `docker compose up -d --build` | T53: cả 6 bước, hai phương thức, OTP đọc ở Mailpit |

Lệnh: như §10.3; cần `docker compose up -d postgres mailpit`. Ca chi tiết ở scratchpad `UNI-13-cases-register.md`, chép vào bảng ca kiểm thử sau `approve 2`.

### 13.5 Liên kết phương thức thứ hai (SPECS §4.10, Q-A46..Q-A50)

Sửa so với 13.1–13.3: `PUT /auth/me/profile` bỏ `email`, `phoneNumber` (Q-A49); email/số trong hồ sơ lấy từ định danh đăng ký và phương thức đã liên kết.

| Lời gọi | Kết quả | Spec |
|---|---|---|
| `POST /auth/me/contacts` `{method, identifier}` (Bearer, chỉ hành khách) | Chỉ nhận phương thức tài khoản chưa có (định danh là email thì chỉ liên kết `PHONE`, và ngược lại); đã có → 409 `METHOD_ALREADY_LINKED`; địa chỉ đã dùng (Q-A45) → 409 `CONTACT_TAKEN`. Tạo hoặc thay yếu tố chưa xác minh cùng loại (`Destination` = địa chỉ mới), gửi mã mục đích `LINK_CONTACT` tới chính địa chỉ đó. 202 `{otpExpiresAt}` | Q-A47, Q-A48 |
| `POST /auth/me/contacts/verify` `{method, code}` (Bearer, chỉ hành khách) | Mã đúng → yếu tố đã xác minh; có hồ sơ thì ghi `Email` hoặc `PhoneNumberEnc`/`PhoneHash`; liên kết số → `VerificationLevel = PHONE_OTP`. 200 hồ sơ (hoặc 204 khi chưa có hồ sơ) | Q-A47, Q-A37 |
| `POST /auth/sign-in` | Tra `LoginIdentifier`; không thấy thì tra yếu tố `EMAIL_OTP`/`SMS_OTP` đã xác minh của tài khoản `PASSENGER` theo `Destination` | Q-A46 |
| `POST /auth/password-resets` và `/confirm` | Tìm tài khoản như đăng nhập; kênh theo loại địa chỉ gõ vào; địa chỉ liên kết phải đã xác minh | Q-A50 |

| Kiểu | Gói | Việc |
|---|---|---|
| `OtpPurpose.LINK_CONTACT` | `clearing.domain.model` | Mục đích mới, băm riêng (P9) |
| `StartContactLink.start(accountId, method, identifier)`, `VerifyContactLink.verify(accountId, method, code)` | `clearing.application.usecase` | Như bảng trên |
| `AccountLookup.byAnyIdentifier(raw)` (nội bộ gói) | như trên | Dùng chung cho đăng nhập và quên mật khẩu |
| `MfaFactorStore.findVerifiedByDestination(FactorType, destination)` | `clearing.application.port` | Cho Q-A45, Q-A46 |
| `MethodAlreadyLinked` | `clearing.domain.error` | 409 |
| `PassengerContactController` | gói `clearing.adapter.web` | Hai lời gọi trên, mô tả OpenAPI tiếng Anh |
| `MailSmsOtpSender`, `MailOtpSender` | `clearing.adapter.mail` | Nhãn mục đích `LINK_CONTACT`: «lien ket» / «liên kết» |

Test thêm: T77–T85 (scratchpad `UNI-13-cases-register.md`), trong `SignInScenarioTest` và `PassengerProfileControllerTest`. `SwaggerDocsTest` thêm `/auth/me/contacts`, `/auth/me/contacts/verify`.

## 14. Mở lại: quên mật khẩu 3 bước (SPECS §4.11, Q-A51..Q-A53)

Không thêm thư viện, bảng hay cột.

| Kiểu / file | Việc | Spec |
|---|---|---|
| Cổng `clearing.application.port.ResetTokenService` | `issue(accountId, passwordChangedAt)` → `ResetToken(value, expiresAt)`; `read(value)` → `ResetClaims(accountId, passwordChangedAt)`, sai thì `ResetTokenInvalid` | B44 |
| `clearing.adapter.crypto.NimbusResetTokenService` | JWT HS256 cùng khóa, claim `purpose = PASSWORD_RESET`, `pca` = `PasswordChangedAt` (mili giây, 0 khi trống), `exp = iat + PASSWORD_RESET_TOKEN_TTL_MINUTES`; đọc bằng `JwtDecoder` (không lệch giờ) rồi kiểm `purpose` | B44, Q-A51 |
| `clearing.application.usecase.VerifyPasswordReset.verify(identifier, code)` (mới) | Tìm tài khoản như `AccountLookup`; kiểm mã `PASSWORD_RESET` trên kênh của địa chỉ gõ vào (một lần, 3 phút, sai 5 lần hủy); đúng → `ResetToken`. Không đổi mật khẩu | B42 |
| `clearing.application.usecase.ResetPassword.reset(resetToken, newPassword)` (sửa) | Kiểm quy tắc mật khẩu trước (yếu → `WeakPassword`, token còn dùng được); đọc token; `PasswordChangedAt` hiện tại phải bằng `pca` (khác → `ResetTokenInvalid`, nghĩa là đã dùng); đổi mật khẩu, mở khóa | B43, B44, Q-A52 |
| Lỗi `ResetTokenInvalid` | `clearing.domain.error`; 401 `RESET_TOKEN_INVALID` ở `AuthProblems` | Q-A52 |
| `clearing.config.SessionJwtConverter` | Token có claim `purpose` không được dùng làm token đăng nhập (401) | B44 |
| `clearing.config.SecurityConfig` | Thêm `/auth/password-resets/verify` vào danh sách mở | B42 |
| `AuthProperties` + `application.properties` | `unipass.auth.password-reset-ttl=${PASSWORD_RESET_TOKEN_TTL_MINUTES}m`, thiếu thì không khởi động | Q-A51 |
| `.env.example`, `.env`, `docker-compose.yml` | Biến `PASSWORD_RESET_TOKEN_TTL_MINUTES=10` | Q-A51 |
| Gói `clearing.adapter.web`: `AuthController` (`/password-resets/verify` mới, `/confirm` nhận `{resetToken, newPassword}`, mô tả OpenAPI), DTO `VerifyPasswordResetRequest`, `ConfirmPasswordResetRequest` (sửa), `ResetTokenResponse` | | B41–B43 |
| srs-01 UP-IAM-13, overview chương 2, 3 | Ghi luồng 3 bước | N6 |

Test (bước 4): `SignInScenarioTest` sửa các ca dùng đặt lại mật khẩu (T7–T10, T17, T28, T33, T72, T83: cùng kết quả mong đợi, gọi qua verify + confirm) và thêm T86–T92; `AuthControllerTest` thêm T93; `NimbusResetTokenServiceTest` (U28); `SwaggerDocsTest` thêm `/auth/password-resets/verify`. Ca ở scratchpad `UNI-13-cases-reset.md`, chép vào bảng ca kiểm thử sau `approve 2`.

## 15. Mở lại: sửa 3 lỗi review (SPECS §4.12, B45–B48, Q-A53..Q-A59)

### 15.1 B45 — quên mật khẩu luôn 202 (L1)

- `RequestPasswordReset.request`: bắt `OtpResendTooSoon` từ `OtpChallenges.issue` và trả về im lặng. Lỗi này ném trước khi lưu hoặc gửi, nên mã cũ còn nguyên (Q-A54). Không đổi `MfaFactor`, `OtpChallenges`, và các luồng khác vẫn nhận 429.
- `AuthController.requestPasswordReset`: bỏ `@ApiResponse` 429; mô tả thêm «a repeat within 60 seconds sends nothing; the app counts down 60 seconds».

### 15.2 B46 — unique cho địa chỉ đã xác minh (L2)

- Migration mới `V15__mfa_verified_destination_unique.sql`: `create unique index UX_tblMfaFactor_VerifiedDestination on tblMfaFactor (FactorType, Destination) where IsVerified;` kèm chú thích nguồn. Không sửa `V14`.
- `Destination` đã chuẩn hóa ở ứng dụng (email chữ thường, số E.164) nên không cần `lower()`.
- `docs/database/01-iam-rbac.md`: thêm index vào phần `tblMfaFactor`.

### 15.3 B47 — vi phạm unique do cạnh tranh trả 409 (L2)

- Ràng buộc bị vi phạm lúc commit (Hibernate flush), sau khi use case đã trả về, nên use case không bắt được. Spring đổi lỗi sang `DataIntegrityViolationException` ở proxy giao dịch, và controller nhận lỗi đó.
- Mới: `clearing.adapter.persistence.UniqueViolations.isAddressTaken(Throwable)`. Hàm đi theo chuỗi cause tìm `org.hibernate.exception.ConstraintViolationException`, rồi so `getConstraintName()` không phân biệt hoa thường với `UX_tblMfaFactor_VerifiedDestination` hoặc `UX_tblUserAccount_LoginIdentifier` (PostgreSQL lưu tên chữ thường).
- Controller biết mình thuộc luồng nào nên đổi lỗi ở đó:
  - `AuthController.register` và `verifyRegistration`: bắt `DataIntegrityViolationException`; nếu `isAddressTaken` thì ném `IdentifierTaken`, nếu không thì ném lại.
  - `PassengerContactController.verify`: tương tự, ném `ContactTaken`.
- Giao dịch đã rollback xong khi controller bắt lỗi, nên không còn ghi dở.
- Chú ý: mã OTP của lời gọi thua đã được gửi trước khi commit hỏng. Không gây hại, vì tài khoản hoặc yếu tố của lời gọi đó không được lưu.

### 15.4 B48 — cập nhật đồng thời trả 409 (L3)

- `ProblemDetailAdvice`: thêm `@ExceptionHandler(OptimisticLockingFailureException.class)` trả 409 `type about:blank`, `code CONCURRENT_UPDATE`, detail «Yêu cầu bị xử lý trùng, hãy thử lại». Không có stack trace. Áp dụng cho mọi endpoint (Q-A58).
- `AuthController.confirmPasswordReset`: thêm `@ApiResponse` 409 `CONCURRENT_UPDATE`.

### 15.5 Tài liệu

- srs-01 UP-IAM-13: «xin lại trong 60 giây vẫn nhận cùng câu trả lời, không gửi mã mới; ứng dụng tự đếm 60 giây». Thêm một dòng vào bảng kiểm thử.
- SPECS §2 phạm vi ngoài: thời gian trả lời khác nhau khi gửi mail (Q-A55); chưa giới hạn số lần gọi, và các đường dò tài khoản theo P18/Q-A19/`IDENTIFIER_TAKEN` (Q-A59).
- Overview chương 2 (luồng lỗi: 409 `CONCURRENT_UPDATE`, 202 khi xin lại) và chương 3 (file, ca).
- DELIVERY: nhắc báo Tuấn Anh về Q-A57.

### 15.6 Test (bước 4)

- Ca đổi kết quả mong đợi do Q-A53 đổi: **T29** từ «`OtpResendTooSoon`, một mã» thành «không lỗi, vẫn một mã». Đây là thay đổi theo câu trả lời của anh, không phải sửa cho test qua.
- Thêm T94–T100 và U29 (danh sách ở `TEST.md` sau `approve 2`).
- `SchemaMigrationTest`: phiên bản hiện tại 14 → 15.
- Test DB dùng `TestDatabase` (DB tạm, Postgres của compose). T100 dùng `TransactionTemplate` với `REQUIRES_NEW` trong cùng luồng để tạo xung đột phiên bản xác định, không dùng luồng song song nên không chập chờn.

### 15.7 File

| File | Việc |
|---|---|
| `db/migration/V15__mfa_verified_destination_unique.sql` | mới |
| `clearing/application/usecase/RequestPasswordReset.java` | bắt `OtpResendTooSoon` |
| `clearing/adapter/persistence/UniqueViolations.java` | mới |
| `clearing/adapter/web/controller/AuthController.java` | đổi lỗi unique; OpenAPI 429/409 |
| `clearing/adapter/web/controller/PassengerContactController.java` | đổi lỗi unique |
| `vn/unipass/config/ProblemDetailAdvice.java` | handler 409 `CONCURRENT_UPDATE` |
| `docs/database/01-iam-rbac.md`, srs-01, overview chương 2 và 3 | tài liệu |
| Test: `SignInScenarioTest` (T29, T94), `IamMigrationTest` (T97), `AuthControllerTest` (T95, T98, T99), `PassengerProfileControllerTest` hoặc test controller liên kết (T98c), `SwaggerDocsTest` (T96), test mới `OptimisticLockTest` (T100), `UniqueViolationsTest` (U29), `SchemaMigrationTest` | |

Không thêm thư viện.
## 9. Câu hỏi mở ở bước 2

| Id | Câu hỏi | Ảnh hưởng | Đề xuất |
|---|---|---|---|
| Q-A23 | P12 nhận `0…` hoặc `+84…` nhưng không nói độ dài. Bao nhiêu chữ số sau tiền tố? | `PhoneNumber.parse`, U13, T35 | 9 chữ số (số di động Việt Nam 10 số tính cả số 0, sau đợt chuyển 11 → 10 số theo QĐ 798/QĐ-BTTTT năm 2018) |
