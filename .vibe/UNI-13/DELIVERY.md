# Delivery: UNI-13

## Merge develop `b23a19b` (26/10/2026)

Lần giao này là merge commit. Phần commit `d5eb2a0` ở dưới đã được giao trước đó.

- **Conflict:** giữ việc xóa `RegisterRequest`, `UserResponse`. `CsrfTokenResponse` giữ `headerName`, `token`, thêm `@Schema`. `UserAccount` giữ bản UNI-13.
- **Sửa bản git tự merge:**
  - `SecurityConfig`: lấy lại bản UNI-13 (CSRF bật, có `SessionCheckFilter`, không còn JWT), ghép tiền tố `API_BASE_PATH` cho endpoint public.
  - `AuthController`: đổi sang `/auth`, thêm lại import.
  - `pom.xml`: bỏ `jjwt.version`, `nimbus-jose-jwt.version` do merge thêm lại.
- **Theo develop:**
  - `SessionCheckFilter` ghép `API_BASE_PATH`.
  - 12 endpoint auth có `@Operation` và `@ApiResponses`; 9 DTO auth có `@Schema`.
  - `OpenApiConfig` dùng scheme cookie `SESSION`; Swagger UI gửi header CSRF (`springdoc.swagger-ui.csrf.enabled`).
  - `API_BASE_PATH` vào `.env.example`, `docker-compose.yml`. `scripts/init-env.mjs` thay `JWT_*` bằng khóa của UNI-13.
  - `scripts/export-openapi.mjs` đọc scheme xác thực từ tài liệu OpenAPI, không viết cứng "bearer".
  - Sinh lại `docs/api/` (`openapi.json`, `chia-duyet.md`, `thu.md`, `README.md`).
- **Test:** `.\mvnw.cmd -B clean test` **120/120 đạt**; `node scripts/export-openapi.mjs --check`: up to date.
- **Đã stage:** mọi file của merge (cả phần develop git đã stage sẵn), các file ở trên, `.vibe/UNI-13/`. Không stage `.env`, `.cursor/agent-gate.json`.
- **Commit message:** `UNI-13: merge develop, add API_BASE_PATH to session login and document the auth API in OpenAPI`
- **Người dùng làm:**
  1. Thêm `API_BASE_PATH=/api/v1` vào `.env`.
  2. Kiểm tra `git diff --cached --stat`, rồi `git commit` (merge đang dở nên git dùng merge commit).
  3. Push.

## What landed

Backend đăng nhập theo srs-01 v0.5 (UNI-11, gồm Q80), phạm vi lát 0–10. API admin (lát 11–13) chưa làm.

- **Migration:**
  - V15: bảng `tblMfaFactor` (mã OTP đang chờ, mục đích, bộ đếm gửi lại); `tblPassenger` nhận mức `EMAIL_OTP`.
  - V16: hai bảng phiên Spring Session JDBC `tblUserSession`, `tblUserSession_ATTRIBUTES`.
  - V17: tài khoản `SYSTEM`, 11 vai trò, 17 quyền, ma trận quyền, năm tổ chức.
- **Seed:** `StaffSeeder` tạo 16 nhân viên của srs-01 §3.3 lúc khởi động. Email dùng miền và mật khẩu chung đọc từ `.env`.
- **Phiên máy chủ thay JWT:**
  - Nhân viên: 30 phút không thao tác, tối đa 8 giờ, một phiên.
  - Hành khách: cookie 30 ngày, nhiều phiên.
  - Đăng xuất, đổi và đặt lại mật khẩu thu hồi phiên; lý do ghi `tblSystemLog`.
  - Có chống CSRF; CORS chỉ cho origin trong `.env`.
- **API** `/api/v1/auth`, chung cho nhân viên và hành khách:
  - `login`, `login/verify-otp`, `login/resend-otp`
  - `register`, `register/verify-otp`, `register/resend-otp`
  - `forgot-password`, `forgot-password/verify-otp`, `reset-password`
  - `me`, `logout`, `change-password`, `csrf`
- **Quy tắc:**
  - OTP 6 số qua email, hạn 3 phút, sai 5 lần thì hủy, gửi lại cách 60 giây và tối đa 5 lần trong 15 phút.
  - Khóa 15 phút sau 5 lần sai.
  - Mật khẩu 8–64 ký tự, đủ bốn loại ký tự, không quá 72 byte (`@StrongPassword`).
  - Email duy nhất toàn hệ thống.
- **Kiểm quyền mỗi request** theo vai trò còn hiệu lực (`SessionCheckFilter`, `CurrentUserService` làm giao diện `AuthZ` cho module khác).
- **Mail dev:** gửi qua Mailpit trong `docker-compose.yml`.
- **Đã bỏ:** `JwtService`, `CustomJwtDecoder`, `jjwt`, `nimbus-jose-jwt`, `spring-boot-starter-oauth2-resource-server`, biến `JWT_*`.
- **Sửa ngoài PLAN:** `GlobalExceptionHandler` được thêm `@Order(HIGHEST_PRECEDENCE)` để lỗi validation trả `ApiResponse`.

## Files to add

Đã stage: mọi file `server/` của task (mã, migration V15–V17, test), `docker-compose.yml`, `.env.example`, `docs/overview/` (ba trang UNI-13 và mục lục), `docs/database/README.md`, `01-iam-rbac.md`, `03-passenger-identity-entitlement.md` (ghi chú UUID v4, Q71c), `docs/agent/orchestrator.md` (rút JUG), `.vibe/UNI-13/` (SESSION, SPECS, PLAN, TEST, DELIVERY).

Không stage: `.env` (file cục bộ, có `SEED_STAFF_PASSWORD`), `.cursor/agent-gate.json`, `.claude/settings.json` (thay đổi không thuộc UNI-13).

Kiểm lại bằng `git status` và `git diff --cached --stat` trước khi commit.

## Commit message

`UNI-13: implement server-side session login with staff email OTP, passenger sign-up and password reset`

## Human does this

1. Review và stage các file bằng `git add` (đã stage sẵn; kiểm lại danh sách ở trên).
2. Commit bằng message ở trên.
3. Push và deploy theo các bước dưới.

## Run

1. Thêm các biến mới của `.env.example` vào `.env`. Đặt `SEED_STAFF_PASSWORD` là một mật khẩu đạt UP-IAM-28 (người dùng chọn `Password@123` cho dev).
2. Database dev cũ `unipass` đang lệch checksum Flyway ở V14 từ trước UNI-13. Một trong hai cách:
   - Tạo lại database: `docker compose down`, xóa volume `unipass_pg`, rồi `docker compose up -d postgres mailpit`.
   - Hoặc chạy `flyway repair` trên database đó.
3. Chạy server trong thư mục có `pom.xml`, sau khi nạp `.env` vào môi trường:
   ```powershell
   Get-Content ..\.env | Where-Object { $_ -match '^[A-Z_]+=' } | ForEach-Object { $k, $v = $_ -split '=', 2; Set-Item "env:$k" $v }
   .\mvnw.cmd spring-boot:run
   ```
4. Xem mail OTP ở Mailpit: http://127.0.0.1:8025
5. Frontend gọi `GET /api/v1/auth/csrf` trước, rồi gửi cookie `XSRF-TOKEN` cùng header `X-XSRF-TOKEN` ở mọi request POST.

Chạy test (cần PostgreSQL và `.env` như trên):

```powershell
.\mvnw.cmd -B clean test
```

## Config

Biến môi trường mới, chỉ ghi tên:
- `AUTH_STAFF_SESSION_IDLE_TIMEOUT`, `AUTH_STAFF_SESSION_MAX_LIFETIME`, `AUTH_PASSENGER_SESSION_MAX_LIFETIME`
- `AUTH_OTP_TTL`, `AUTH_OTP_MAX_FAILED_ATTEMPTS`, `AUTH_OTP_RESEND_INTERVAL`, `AUTH_OTP_SEND_WINDOW`, `AUTH_OTP_MAX_SENDS_PER_WINDOW`
- `AUTH_LOGIN_MAX_FAILED_ATTEMPTS`, `AUTH_LOGIN_LOCK_DURATION`, `AUTH_PASSENGER_PENDING_REUSE_AFTER`
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM`
- `CORS_ALLOWED_ORIGINS`
- `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD`

Đã bỏ: `JWT_SECRET_KEY`, `JWT_ACCESS_TOKEN_EXPIRATION`, `JWT_REFRESH_TOKEN_EXPIRATION`.

Service `server` trong `docker-compose.yml` nhận các biến trên; `MAIL_HOST` trỏ tới container `mailpit`.

## Tests that passed

Ngày 23/10/2026, `.\mvnw.cmd -B clean test`: **120/120 đạt, `BUILD SUCCESS`**.

| Nhóm | Ca | Kết quả |
|---|---|---|
| Migration và seed | T1–T14 | Đạt |
| Đăng nhập nhân viên, OTP | T15–T33 | Đạt |
| Phiên và phân quyền | T34–T43 | Đạt |
| Đổi mật khẩu | T44–T47 | Đạt |
| Hành khách đăng ký, xác minh, gửi lại mã | T48–T62 | Đạt |
| Đăng nhập hành khách | T63–T69 | Đạt |
| Quên và đặt lại mật khẩu | T70–T82 | Đạt |
| Thủ công với Mailpit | T83, T84 | Đạt |
| Unit test (`PasswordValidator`, `EmailAddress`, `OtpState`, `LoginAttempts`, `SessionLifetime`, `RoleGrantValidity`) | U1–U26 (29 test) | Đạt |

Đối chiếu spec (SPECS §6): `KHỚP SPEC`.
