Trạng thái dán: Sẵn sàng dán
Người phụ trách: Kiên
Mã việc: UNI-13
Nguồn: `.vibe/UNI-13/PLAN.md` §3–§7, `.vibe/UNI-13/TEST.md`, `.vibe/UNI-13/SPECS.md` §6

# Đăng nhập và phân quyền — cài đặt và kiểm thử

Dán thành một mục của Chương 3.

## Mục này nói gì

Migration `V14` và backend đăng nhập trong module `clearing` đã cài xong, gồm quên mật khẩu ba bước (xin mã, kiểm mã lấy token, đặt mật khẩu mới); toàn bộ 202 test đã chạy và đều đạt, gồm phần sửa 3 lỗi review (xin lại mã luôn 202, unique index cho địa chỉ đã xác minh, 409 khi cạnh tranh).

## File đã viết

| File | Vai trò |
|---|---|
| `db/migration/V15__mfa_verified_destination_unique.sql` | Unique index `(FactorType, Destination)` cho yếu tố đã xác minh: một địa chỉ chỉ thuộc một tài khoản kể cả khi hai yêu cầu chạy cùng lúc |
| `clearing.adapter.persistence.UniqueViolations`, `ProblemDetailAdvice` (409 `CONCURRENT_UPDATE`) | Đổi lỗi unique lúc commit thành 409 `IDENTIFIER_TAKEN` / `CONTACT_TAKEN`; cập nhật đồng thời thành 409 thay vì 500 |
| `db/migration/V14__iam_mfa_and_seed.sql` | Bảng `tblMfaFactor`, ràng buộc `PENDING` chỉ cho hành khách, seed `SYSTEM`, 5 tổ chức, 10 vai trò, 15 quyền, 28 dòng vai trò–quyền |
| `vn.unipass.shared.domain.UuidV7` | Sinh UUIDv7 theo RFC 9562 |
| `vn.unipass.clearing.domain.model` (`UserAccount`, `MfaFactor`, `PhoneNumber`, `RoleGrant`, …) | Quy tắc khóa, OTP, chuẩn hóa số di động, hiệu lực vai trò |
| `vn.unipass.clearing.domain.service` (`PasswordPolicy`, `RoleAssignmentGuard`) | Quy tắc mật khẩu, phạm vi tổ chức, tách nhiệm vụ |
| `vn.unipass.clearing.domain.error` | Lỗi nghiệp vụ có kiểu |
| `vn.unipass.clearing.application.usecase` | Các use case ở Chương 2 |
| `vn.unipass.clearing.application.port` | Cổng ra: lưu trữ, băm, gửi OTP, cấp token, sinh id |
| `vn.unipass.clearing.api` (`AuthZ`, `AuthenticatedUser`) | Giao diện cho module khác |
| `vn.unipass.clearing.adapter.persistence` | Entity, repository, store JPA |
| `vn.unipass.clearing.adapter.crypto`, `adapter.mail` | BCrypt, HMAC-SHA256, mã 6 số, JWT HS256, gửi mail dev |
| `vn.unipass.clearing.adapter.web` | `AuthController`, DTO, mapper |
| `vn.unipass.clearing.config` | Cấu hình bảo mật, thuộc tính `.env`, seed nhân viên lúc khởi động |
| `vn.unipass.config` (`ProblemDetailAdvice`, `AuthProblems`, `ClockConfig`) | Đổi lỗi nghiệp vụ sang RFC 9457, đồng hồ dùng chung |
| `vn.unipass.config.OpenApiConfig`, chú thích OpenAPI trong `AuthController` | Tài liệu API OpenAPI 3 và Swagger UI (springdoc 2.8.17), bật bằng `SWAGGER_ENABLED`; nút Authorize kiểu Bearer JWT |
| `.env.example` | Giá trị demo đủ để `cp .env.example .env` rồi chạy; khóa demo công khai, phải đổi khi triển khai thật |
| `docker-compose.yml` (service `mailpit`) | Hộp mail giả lập Mailpit v1.31.4 nhận mọi thư OTP, xem ở `http://localhost:8025` |
| `clearing.adapter.mail` (`RoutingOtpSender`, `MailOtpSender`, `MailSmsOtpSender`) | Chọn kênh theo loại yếu tố: thư `[EMAIL]`, hoặc nội dung tin SMS trong thư `[SMS]` |
| `clearing.application.usecase` (`SavePassengerProfile`, `GetPassengerProfile`, `StartContactLink`, `VerifyContactLink`, `ContactUsage`, `AccountLookup`) | Hồ sơ hành khách, liên kết phương thức thứ hai, một email một số, đăng nhập bằng phương thức đã liên kết |
| `vn.unipass.shared.crypto` (`PhoneCrypto`) | Mã hóa AES-256-GCM và băm HMAC-SHA256 số điện thoại trong `tblPassenger` |
| `clearing.application.usecase.VerifyPasswordReset`, `clearing.adapter.crypto.NimbusResetTokenService` | Quên mật khẩu bước 2: kiểm mã, cấp token đặt lại HS256 (`purpose=PASSWORD_RESET`, hạn `PASSWORD_RESET_TOKEN_TTL_MINUTES`) mang `PasswordChangedAt` để chỉ dùng một lần |

## Chạy demo và xem tài liệu API

```text
cp .env.example .env
docker compose up -d --build
```

Mở `http://localhost:8080/swagger-ui/index.html`. Gọi `POST /auth/sign-in` với một tài khoản seed (vd `clearing.approver.fmc@unipass.test` / `Password@123`), mở `http://localhost:8025` (Mailpit) để đọc mã OTP, gọi `POST /auth/sign-in/verify`, chép `accessToken`, bấm Authorize, rồi gọi `GET /auth/me`. Mã đăng ký hành khách và đặt lại mật khẩu cũng đến Mailpit.

## Lệnh kiểm thử

Từ thư mục `server`, khi PostgreSQL của `docker compose up -d postgres` đang chạy và biến `POSTGRES_*` lấy từ `.env`:

```text
.\mvnw.cmd test -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest,vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest,vn.unipass.OptimisticLockTest"
```

## Ca kiểm thử

| Mã | Spec | Đầu vào | Kết quả đúng | Kết quả chạy |
|---|---|---|---|---|
| T1 | UP-IAM-02 | Sai mật khẩu một lần | 401, còn 4 lần | Đạt |
| T2 | UP-IAM-12 | Sai 5 lần rồi nhập đúng | Khóa đến lần thứ 5 + 15 phút | Đạt |
| T3 | UP-IAM-12 | Nhập đúng sau 16 phút | Đăng nhập được, đếm = 0 | Đạt |
| T4 | UP-IAM-12, Q-A9 | Sai 1 lần sau khi hết khóa | Còn 4 lần, không khóa | Đạt |
| T5 | UP-IAM-20 | Nhân viên nhập đúng mật khẩu rồi OTP | OTP về mail, rồi có token đúng vai trò và tổ chức | Đạt |
| T6 | UP-IAM-20 | Hành khách nhập đúng mật khẩu | Có token ngay, không gửi OTP | Đạt |
| T7 | UP-IAM-13 | Tài khoản khóa: xin mã, nhập mã đúng lấy token, đặt mật khẩu mới | Mở khóa, đăng nhập bằng mật khẩu mới | Đạt |
| T8 | UP-IAM-13 | Mã đúng sau 3 phút 1 giây | Bị từ chối | Đạt |
| T9 | UP-IAM-13 | Sai 5 lần rồi nhập đúng | Bị từ chối, phải xin mã mới | Đạt |
| T10 | UP-IAM-13 | Dùng lại mã đã đặt lại thành công | Bị từ chối | Đạt |
| T11–T14, T18 | UP-IAM-06, 15, B1–B5 | Migration trên DB trống | Seed và ràng buộc đúng như TEST.md | Đạt |
| T15–T17 | UP-IAM-17, UP-IAM-02 | Seed nhân viên | 11 tài khoản đăng nhập được, mật khẩu là BCrypt, chạy lại không ghi đè | Đạt |
| T19–T21 | UP-IAM-05, 08 | Gán sai tổ chức, gán hai vai trò xung đột | Bị từ chối | Đạt |
| T22–T23 | UP-IAM-18 | Đăng ký có và không nhập OTP | `ACTIVE` + `PASSENGER`; hoặc bị từ chối vì `PENDING` | Đạt |
| T24–T26 | UP-IAM-09, 04, 05 | Vai trò hết hạn, thiếu quyền, phạm vi tổ chức | Không có quyền; từ chối; tổ chức Transerco | Đạt |
| T27 | UP-IAM-21 | Đăng nhập ở thiết bị khác | Token cũ bị từ chối | Đạt |
| T28–T30 | UP-IAM-19, P10, Q-A53 | Mật khẩu yếu; xin lại mã quên mật khẩu trong 59 giây; định danh không có | Từ chối; im lặng, không gửi mã mới; im lặng | Đạt (T29 đổi kết quả theo Q-A53) |
| T31–T41 | P18, UP-IAM-14 | Gọi HTTP | Mã lỗi và trường đúng như TEST.md | Đạt |
| T42 | UP-IAM-16 | Gửi mã qua adapter mail | Thư đến hộp mail dev, không đến địa chỉ thật | Đạt |
| T43 | UP-IAM-17 | Tìm mật khẩu và bản băm trong mã nguồn | Không có | Đạt |
| T44–T48 | SPECS §4.4 | Trang Swagger bật và tắt | Đủ 7 đường dẫn, scheme Bearer, mô tả và mã lỗi; tắt thì 404 | Đạt |
| T50 | SPECS §4.5 | Đọc `.env.example` | Mọi biến có giá trị, khóa demo đủ 32 byte | Đạt |
| T51–T53 | SPECS §4.6 | Mailpit | Thư OTP `[EMAIL]`/`[SMS]` đến Mailpit; chạy thật cả luồng trên Docker | Đạt |
| T59 | Q-A33 | Định dạng thư `[SMS]`, `[EMAIL]` | Nội dung SMS đúng, ≤ 160 ký tự | Đạt |
| T61–T76 | SPECS §4.9 | Đăng ký 6 bước, hồ sơ, quên mật khẩu theo kênh, HTTP | Như TEST.md | Đạt |
| T77–T85 | SPECS §4.10 | Liên kết phương thức, một email một số | Như TEST.md | Đạt |
| T86–T93 | SPECS §4.11 | Quên mật khẩu 3 bước: mã đúng cho token, token dùng một lần, hết hạn, mật khẩu yếu giữ token, access token không dùng thay | Như TEST.md; chạy thật trên Docker | Đạt |
| T94–T100 | SPECS §4.12 | Xin lại mã luôn 202; unique index địa chỉ đã xác minh; lỗi unique và cập nhật đồng thời trả 409 | Như TEST.md; Docker: Flyway 15, xin lại 3 lần đều 202 và 1 thư | Đạt |

Kết quả đúng đầy đủ của từng ca nằm trong `.vibe/UNI-13/TEST.md`. Lần chạy đầu T28 lỗi do cách test kiểm «mật khẩu không đổi»; test được sửa, kết quả mong đợi giữ nguyên.

## Unit test

| File | Lệnh | Kết quả |
|---|---|---|
| `UserAccountTest`, `MfaFactorTest`, `PasswordPolicyTest`, `PhoneNumberTest`, `RoleAssignmentGuardTest`, `RoleGrantTest` (U1–U16) | Lệnh ở trên | 38/38 đạt |
| `UuidV7Test` (U17–U18) | Lệnh ở trên | 2/2 đạt |
| `HmacOtpHasherTest`, `SecureRandomOtpCodeGeneratorTest`, `NimbusAccessTokenIssuerTest`, `AuthPropertiesTest` (U19–U22) | Lệnh ở trên | 8/8 đạt |
| `SwaggerDocsTest`, `SwaggerDisabledTest`, `DemoEnvExampleTest` (T44–T48, T50) | Lệnh ở trên, thêm `vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest` | 31/31 đạt |
| `PhoneCryptoTest`, `EmailAddressTest`, `PassengerProfileTest`, `VerificationLevelsTest` (U23–U27) | Lệnh ở trên | 10/10 đạt |
| `NimbusResetTokenServiceTest` (U28) | Lệnh ở trên | 1/1 đạt |
| `UniqueViolationsTest` (U29), `OptimisticLockTest` (T100) | Lệnh ở trên | 4/4 và 1/1 đạt |
| Toàn bộ lệnh (20/10/2026, sau sửa 3 lỗi review) | Lệnh ở trên | 202/202 đạt |

## Đối chiếu đặc tả

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| B1–B10 (migration) | `V14__iam_mfa_and_seed.sql` | T11–T14, T18, T43 | Đạt |
| B11–B16 (seed nhân viên) | `SeedStaffAccounts`, `StaffSeedRunner`, `RoleAssignmentGuard` | T15–T17, T19–T21 | Đạt |
| B17–B25 (đăng nhập) | `StartSignIn`, `CompleteStaffSignIn`, `UserAccount`, `SessionStarter`, `NimbusAccessTokenIssuer`, `IamConfig` | T1–T6, T27, T31–T34, T38–T41 | Đạt |
| B26–B28 (OTP) | `MfaFactor`, `OtpChallenges`, `HmacOtpHasher`, `MailOtpSender` | T8–T10, T29, T33, T42 | Đạt |
| B29–B30, B42–B44 (quên mật khẩu 3 bước) | `RequestPasswordReset`, `VerifyPasswordReset`, `ResetPassword`, `NimbusResetTokenService`, `PasswordPolicy` | T7–T10, T28–T30, T86–T93 | Đạt |
| B31–B33b (đăng ký) | `RegisterPassenger`, `VerifyPassengerRegistration`, `PhoneNumber` | T22, T23, T35–T37 | Đạt |
| B33–B36 (`AuthZ`) | `AuthZService`, `SessionUser`, `AuthenticateSession`, `SessionJwtConverter` | T24–T26, T40 | Đạt |

## Kết đoạn

Các ca trong bảng đều đạt: toàn bộ 202 test (ca kịch bản, HTTP, unit, tài liệu API và cấu hình demo), khớp đặc tả srs-01 bản 0.3, phần bổ sung Swagger, Mailpit, đăng ký 6 bước và quên mật khẩu ba bước.


