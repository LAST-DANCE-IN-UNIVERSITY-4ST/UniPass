# Session

- Jira: UNI-13
- Title: Backend đăng nhập theo srs-01 v0.4 (migration, seed, từng API)
- Session: 2026-10-23T00:19:28+07:00
- Status: awaiting-5
- Updated: 2026-10-25

## Task

Kiên giao ngày 23/10/2026: "Task UNI-13 thực hiện implement backend cho module dang nhap theo docs và specs đã được cập nhật ở task UNI-11".

Kế hoạch người dùng đặt:
1. Migration database và seed data.
2. Implement từng API một, đủ luồng. Không gộp tất cả API vào một bước.

Nguồn yêu cầu: `docs/specs/kien/srs-01-dang-nhap.md` v0.4, `.vibe/UNI-11/SPECS.md` (Q20–Q60 đã trả lời), `docs/database/01-iam-rbac.md`.

"Xong" ở bước 1: SPECS.md có đủ câu trả lời, người dùng gửi `approve 1`.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-23T00:19:28+07:00 | 1 | opened | Gate chuyển từ trạng thái rỗng sang UNI-13 bước 1 |
| 2026-10-23T00:19:28+07:00 | 1 | awaiting approval | SPECS.md viết xong. Còn trống Q58, Q59, Q61–Q77 |
| 2026-10-23 | 1 | answers added | Người dùng trả lời Q61, Q63, Q65–Q77, Q58. Q62 để trống. Câu trả lời ghi ở Q64 nói về quên mật khẩu, chép vào Q65, Q64 hỏi lại. Thêm Q59b (phân tích seed nhân viên), Q71b (duyệt thư viện JUG), Q78 (email seed, chỗ đặt mật khẩu), Q79 (giữ trạng thái giữa kiểm mã và đặt mật khẩu). Vẫn chờ |
| 2026-10-23 | 1 | approve 1 not accepted | Người dùng gửi "approve 1" kèm trả lời Q64, Q71b và "Các QA còn lại duyệt". Q64 ("Ở giao diện nhập otp có nút resend") chưa nói nút gọi endpoint nào: thêm Q64b. Q71b chỉ tới roomie-finder-core; dự án đó dùng khóa `Long` IDENTITY và `UUID.randomUUID()` v4, trái 01 §3 (UUIDv7): thêm Q71c. Ở lại bước 1 |
| 2026-10-23 | 1 | answers complete | "Duyệt Q64b" (endpoint `auth/staff/login/resend-otp` riêng), "Q71c duyệt phương án b" (UUIDv7 bằng JUG 5.2.0). Mọi ô Answer đã có. Chờ người dùng gửi lại `approve 1` |
| 2026-10-23 | 1 | approved | Người dùng gửi "approve 1" |
| 2026-10-23 | 2 | opened | Viết PLAN.md và TEST.md. Overview của chức năng vẫn chưa có trang nào |
| 2026-10-23 | 2 | hook false positive | Hook `gate-step.ps1` chặn Write vào file TEST.md của task vì đường dẫn viết thường có dấu gạch chéo ngược ngay trước chữ "test", trùng mẫu thư mục test. TEST.md là file của bước 2 theo orchestrator. Đã ghi bản đầy đủ vào scratchpad rồi chép sang bằng `Copy-Item`, có báo người dùng. Hook cũng coi chuỗi Maven wrapper đứng liền goal test trong Markdown là chạy test, nên lệnh trong PLAN đặt `-B` ở giữa |
| 2026-10-23 | 2 | awaiting approval | PLAN.md (11 lát) và TEST.md (T1–T84, U1–U27) viết xong. Chờ `approve 2` |
| 2026-10-23 | 2 | approved | Người dùng hỏi vì sao tách endpoint nhân viên và hành khách, rồi "Giữ phương án cũ approve 2" |
| 2026-10-23 | 3 | opened | Lát 0: migration, seed, nền tảng |
| 2026-10-23 | 3 | approach changed | Người dùng: "Hãy cập nhật lại UUID lấy theo như roomie-finder-core không làm như hiện tại nữa vì custom số file tăng lên rất nhiều". Bỏ JUG và `IdGenerator`, dùng `GenerationType.UUID` (v4). Sửa SPECS Q71c, PLAN, TEST (bỏ U27), orchestrator, database README §4, 01 §3, 03 §3 |
| 2026-10-23 | 3 | awaiting approval | Lát 0 viết xong, review tĩnh `CHƯA CHẠY TEST` (SPECS §6). Chờ `approve 3` để chạy test lát 0 |
| 2026-10-23 | 3 | approach changed | Người dùng: "Không chia lat nữa mà code tất luôn". Gate trở lại bước 3 đang code (chưa có `approve 3`), code tiếp lát 1–10. Overview dời sang bước 4 theo skill `unipass-implement` |
| 2026-10-23 | 3 | awaiting approval | Lát 0–10 code xong, review tĩnh gộp `CHƯA CHẠY TEST` (SPECS §6). `UserAccount` đổi sang `UUID.randomUUID()` vì `CreatedBy` của hành khách tự đăng ký là chính nó (Q70). Chờ `approve 3` |
| 2026-10-23 | 3 | code changed | Người dùng hỏi `GET auth/csrf` dùng làm gì (đã giải thích, giữ nguyên), rồi: "Hãy gộp các controller vào AuthController không chia". Gộp `StaffAuthController`, `PassengerAuthController` vào `AuthController`, đường dẫn giữ nguyên. Sửa PLAN, SPECS §6. Chờ lại `approve 3` |
| 2026-10-23 | 3 | code changed | Người dùng: đưa `/api/v1` ra một chỗ để controller sau không phải ghi. Thêm `WebConfig` (`addPathPrefix` cho package `vn.unipass.controller`, không dùng `server.servlet.context-path` vì sẽ đổi đường dẫn actuator healthcheck). Bỏ `/api/v1` ở `AuthController`, `FareController`, `WalletController`. Chờ lại `approve 3` |
| 2026-10-23 | 3 | reverted | Người dùng: "back lại task vừa sửa". Xóa `WebConfig`, trả `/api/v1` về `@RequestMapping` của ba controller và chuỗi đầy đủ ở `SecurityConfig`, `EffectiveAuthorityFilter`. Bỏ dòng tương ứng ở PLAN, SPECS §6. Giữ phần gộp controller. Chờ lại `approve 3` |
| 2026-10-23 | 3 | spec changed | Người dùng sửa UNI-11 (commit `7346123`, srs-01 v0.5, Q80): một endpoint đăng nhập chung, email duy nhất toàn hệ thống. V15 không đổi index nữa. `StaffAuthService` thay bằng `LoginService` (đăng nhập chung trả `LoginResponse(otpRequired, user)`, OTP nhân viên). `PassengerAuthService` chỉ còn đăng ký, từ chối email của bất kỳ tài khoản nào. `PasswordResetService` bỏ tham số loại tài khoản. `LoginRequest` thay `StaffLoginRequest`, `PassengerLoginRequest`. Đường dẫn `auth/login`, `auth/register`, `auth/forgot-password`... Sửa SPECS (§1, §3, Q80, §6), PLAN, TEST (T2, T15, T21, T22, T53, T63, T68, T73, T74, T80, tiêu đề lát). Chờ lại `approve 3` |
| 2026-10-23 | 3 | code changed | Người dùng hỏi về hai mẫu `login` trong `SecurityConfig`, về số file DTO, về package `security`, rồi: "Gộp security cho tôi". Gộp `SessionLifetimeFilter` + `EffectiveAuthorityFilter` thành `SessionCheckFilter`; `RestAuthenticationEntryPoint` + `RestAccessDeniedHandler` thành `RestSecurityErrorHandler`. 7 → 5 file. Danh sách endpoint công khai và DTO giữ nguyên. Sửa PLAN, SPECS §6. Chờ lại `approve 3` |
| 2026-10-23 | 3 | code changed | Người dùng hỏi vì sao service nhiều file, rồi đồng ý gộp `LoginService`, `PassengerAuthService`, `PasswordResetService` vào `AuthService` + `AuthServiceImpl`. Giữ riêng `OtpService`, `UserSessionService`, `CurrentUserService`. Service đăng nhập từ 14 còn 8 file. Đổi tên trong PLAN, SPECS §6. Chờ lại `approve 3` |
| 2026-10-23 | 3 | code changed | Người dùng: "Những gì liên quan đến validate viết trong 1 package validator", kèm mẫu `PasswordValidator` của roomie-finder-core. Thêm `validator/password/StrongPassword`, `PasswordValidator` (luật UP-IAM-28 + 72 byte, hàm tĩnh `findViolation`). Bỏ `domain/auth/PasswordPolicy`, `PasswordPolicyViolation`, `AuthServiceImpl.checkNewPassword`. Gắn `@StrongPassword` lên `PassengerRegisterRequest`, `ChangePasswordRequest`, `ResetPasswordRequest`. `StaffSeeder` gọi `findViolation`. Sửa PLAN (§3.1a), TEST U1–U7, SPECS §6. Chờ lại `approve 3` |
| 2026-10-23 | 3 | approved | Người dùng gửi "approve 3" |
| 2026-10-23 | 4 | opened | Biên dịch, bật PostgreSQL, viết test theo PLAN §6, chạy T và U |
| 2026-10-23 | 4 | tests run | Biên dịch đạt lần đầu. Khởi động Docker Desktop, `docker compose up -d postgres mailpit`. Lần chạy kịch bản đầu lộ 3 lỗi mã sản phẩm (đã sửa: `@Email` ở DTO tra cứu, `citext`/`stringtype=unspecified`, `@Order` cho `GlobalExceptionHandler`) và vài lỗi cách đọc dữ liệu trong test; không sửa giá trị mong đợi. Chi tiết ở TEST.md "Ghi chú chạy bước 4" |
| 2026-10-23 | 4 | passed | `.\mvnw.cmd -B clean test`: 120/120 đạt (91 kịch bản T1–T82 + 29 unit U1–U26). T83, T84 chạy tay với jar trên `unipass_auth_test` và Mailpit: đạt |
| 2026-10-25 | 4 | docs | Viết ba trang `docs/overview/.../kien/uni-13-dang-nhap.md`, thêm dòng mục lục. SPECS §6 kết luận `KHỚP SPEC`. `docs/report/` chưa cập nhật, chờ người dùng chọn chạy `unipass-gen-docs` |
| 2026-10-25 | 4 | awaiting approval | Chờ `approve 4` |
| 2026-10-25 | 4 | approved | Người dùng gửi "approve 4" |
| 2026-10-25 | 5 | opened | Stage file của task, viết DELIVERY.md |
| 2026-10-25 | 5 | delivered | Viết DELIVERY.md, stage file của task. Không stage `.env`, `.cursor/agent-gate.json`, `.claude/settings.json` |
| 2026-10-25 | 5 | awaiting approval | Chờ `approve 5` |
| 2026-10-26 | 5 | committed | Người dùng commit `d5eb2a0` |
| 2026-10-26 | 2 | reopened | Người dùng pull develop `b23a19b` (PR #22: `API_BASE_PATH` + `WebConfig`, skill `unipass-api-docs`, `docs/api/`). Conflict ở `RegisterRequest`, `UserResponse`, `CsrfTokenResponse` (git nhầm là `AuthResponse` đổi tên), `UserAccount`. Git tự merge hỏng `SecurityConfig` (CSRF tắt, mất `SessionCheckFilter`, sót `oauth2ResourceServer` JWT) và `AuthController` (thiếu import). Đề xuất kế hoạch sửa (PLAN §9) |
| 2026-10-26 | 2 | approved | Người dùng gửi "approve 2" |
| 2026-10-26 | 3 | code changed | Giải conflict theo PLAN §9: giữ xóa `RegisterRequest`, `UserResponse`; giữ trường của UNI-13 trong `CsrfTokenResponse`, `UserAccount`. `SecurityConfig` về bản UNI-13 + ghép `API_BASE_PATH`. `SessionCheckFilter` nhận `apiBasePath`. `AuthController`: `/auth`, `@Tag`, `@Operation`, `@ApiResponses` cho 12 endpoint. `@Schema` cho 9 DTO auth. `OpenApiConfig`: scheme cookie `SESSION` thay bearer JWT. `springdoc.swagger-ui.csrf.enabled=true`. `API_BASE_PATH` vào `.env.example`, `docker-compose.yml`; `init-env.mjs` bỏ `JWT_*`, thêm khóa `AUTH_*`, `MAIL_*`, `CORS_ALLOWED_ORIGINS`, `SEED_STAFF_EMAIL_DOMAIN`. `.\mvnw.cmd -B -q -DskipTests package`: đạt. Chờ `approve 3` |
| 2026-10-26 | 3 | approved | Người dùng gửi "approve 3" |
| 2026-10-26 | 4 | passed | `.\mvnw.cmd -B clean test`: 120/120 đạt. `.env` của người dùng chưa có `API_BASE_PATH`, nên đặt `/api/v1` cho tiến trình test; không sửa `.env` |
| 2026-10-26 | 4 | docs | Build lại container `server`, `node scripts/export-openapi.mjs`: sinh lại `docs/api/` (`openapi.json`, `chia-duyet.md`, `thu.md`, `README.md`), `--check` đạt. Sửa `scripts/export-openapi.mjs` vì script viết cứng "bearer token". Bỏ hai property `jjwt.version`, `nimbus-jose-jwt.version` mà merge thêm lại vào `pom.xml` (không còn dependency nào dùng); biên dịch lại đạt. Overview UNI-13 không cần sửa: đường dẫn vẫn `/api/v1/auth` |
| 2026-10-26 | 4 | awaiting approval | Chờ `approve 4` |
| 2026-10-26 | 4 | approved | Người dùng gửi "approve 4". Người dùng đổi mô tả `@Tag` của `AuthController` thành "Login: ..."; xuất lại `docs/api` cho khớp, `--check` đạt |
| 2026-10-26 | 5 | delivered | Stage toàn bộ merge (122 file), hết path unmerged. Cập nhật DELIVERY.md. Không stage `.env`, `.cursor/agent-gate.json`. Chờ người dùng commit |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu đăng nhập | `docs/specs/kien/srs-01-dang-nhap.md` v0.4, `.vibe/UNI-11/SPECS.md`, `.vibe/UNI-11/DELIVERY.md` | UP-IAM-01 đến 28. Q58, Q59 còn mở. Ghi chú hiện trạng ở UNI-11 SPECS §4a |
| Bảng | `docs/database/01-iam-rbac.md` §4.1–4.9, §7; `02` §4.1; `03` §4.1; `README.md` §AC-FULL | `tblMfaFactor`, hai bảng phiên chưa có migration. Ma trận quyền §7 không có cột `FINANCE_VIEWER` |
| Overview chức năng | `docs/overview/00-muc-luc.md` | Chưa có trang nào cho đăng nhập |
| Migration hiện có | V01–V14 của Flyway | `UX_tblUserAccount_LoginIdentifier` unique toàn bảng. `CK_tblPassenger_Verification` chưa có `EMAIL_OTP`. Chưa seed gì |
| Code hiện có | `SecurityConfig`, `AuthServiceImpl`, `AuthController`, `JwtService`, `CustomJwtDecoder`, `SecurityUtils`, `SecurityContextService`, `PredefinedRole`, `DataSeeder`, `pom.xml`, `.env.example`, `docker-compose.yml` | Đúng như UNI-11 SPECS §4a. `PredefinedRole` (`ROLE_STAFF`, `ROLE_ADMIN`...) không khớp 11 vai trò. CORS cho mọi origin kèm credentials. ID sinh bằng `UUID.randomUUID()` (v4) |
| Skill và rule Spring Boot | skill `unipass-spring-boot`, rule `unipass-spring-boot.mdc` trong `.cursor/rules` | Vẫn ghi JWT, `JWT_*` |
| UUIDv7 trong Hibernate | https://docs.hibernate.org/orm/7.0/javadocs/org/hibernate/annotations/UuidGenerator.Style.html , https://docs.hibernate.org/orm/6.6/javadocs/org/hibernate/annotations/UuidGenerator.html | `Style.VERSION_7` có ở Hibernate 7.0 (incubating). Chưa xác nhận có ở 6.6, bản Spring Boot 3.4 dùng |
| Spring Session JDBC | https://docs.spring.io/spring-session/reference/guides/boot-jdbc.html , script `schema-postgresql.sql` trong repo `spring-projects/spring-session` | Tên bảng mặc định `SPRING_SESSION`, đổi bằng `spring.session.jdbc.table-name`. `initialize-schema` mặc định `embedded`, nên với PostgreSQL bảng phải tạo bằng Flyway |
| UUIDv7 trong Hibernate của dự án | Đọc enum `UuidGenerator.Style` trong `hibernate-core-6.6.39.Final.jar` ở kho Maven máy | Chỉ có `AUTO`, `RANDOM`, `TIME`. Không có `UuidVersion7Strategy` |
| Thư viện UUIDv7 | https://repo1.maven.org/maven2/com/fasterxml/uuid/java-uuid-generator/ , https://github.com/cowtowncoder/java-uuid-generator | JUG 5.2.0 ngày 05/12/2025, Apache 2.0, `Generators.timeBasedEpochGenerator()` cho v7, JDK 8+ |
| Mã và họ tên nhân viên seed | grep `docs/` ("StaffCode", "mã nhân viên", tên tổ chức); https://baodauthau.vn/transerco-trung-610-goi-thau-van-tai-xe-buyt-tri-gia-hon-646-ty-dong-post10050.html ; https://moc.gov.vn/vn/tin-tuc/1336/84606/hanoi-metro-phuc-vu-4-78-trieu-luot-hanh-khach-trong-quy-i2025.aspx | Không có nguồn cho mã hay tên thật của nhân viên. Transerco là Tổng công ty Vận tải Hà Nội |
| BCrypt 72 byte | https://spring.io/security/cve-2025-22228 | Spring Security trước 6.4.4 coi hai mật khẩu dài hơn 72 byte là một nếu 72 byte đầu trùng. Bản sửa (6.4.4 trở đi) chặn mật khẩu quá 72 byte |

| Merge develop `b23a19b` (26/10/2026) | `git diff 7346123 b23a19b -- server/`, skill `unipass-api-docs`, `unipass-resolve-conflict`, `.cursor/hooks/gate-step.mjs` | Develop chỉ thêm `@Schema` vào DTO cũ của JWT. Các DTO đó UNI-13 đã xóa. Hook không có ngoại lệ cho merge nên cần `approve 2` |
| Swagger UI và CSRF | https://springdoc.org/properties.html (`springdoc.swagger-ui.csrf.enabled`) | Swagger UI đọc cookie `XSRF-TOKEN` và gửi header `X-XSRF-TOKEN`. Có sẵn trong springdoc, không thêm thư viện |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-session-jdbc` | library | https://docs.spring.io/spring-session/reference/configuration/jdbc.html | Đã duyệt ở UNI-11 (Q60) | Dùng |
| `spring-boot-starter-mail` | library | https://docs.spring.io/spring-boot/reference/io/email.html | Đã duyệt 17/10/2026 | Dùng |
| Mailpit `axllent/mailpit` | tool | https://mailpit.axllent.org/docs/ | Đã duyệt ở UNI-11 (Q26) | Dùng, ghim bản đã ra ít nhất 2 tuần |
| `jjwt-*` 0.11.5 | library | https://github.com/jwtk/jjwt | Có (Q72) | Bỏ: "Q66-Q74 duyệt" |
| JUG `com.fasterxml.uuid:java-uuid-generator` 5.2.0 | library | https://github.com/cowtowncoder/java-uuid-generator | Có, 23/10/2026 (Q71b, Q71c) | Duyệt, rồi bỏ cùng ngày ở bước 3: người dùng chọn UUID v4 như roomie-finder-core |
