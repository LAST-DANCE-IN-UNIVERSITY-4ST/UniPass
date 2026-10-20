# Delivery: UNI-13

## What landed

- **Migration `V14__iam_mfa_and_seed.sql`**: bảng `tblMfaFactor` (OTP), ràng buộc «chỉ hành khách được `PENDING`», seed tài khoản `SYSTEM`, 5 tổ chức, 10 vai trò, 15 quyền, 28 dòng vai trò–quyền. Không có mật khẩu trong migration.
- **Seed nhân viên lúc khởi động**: 11 tài khoản `STAFF` theo srs-01 §3.3 (`StaffSeedRunner`), mật khẩu ban đầu từ `SEED_STAFF_PASSWORD`.
- **Đăng nhập**: nhân viên 2 bước (mật khẩu → OTP qua mail); hành khách bằng mật khẩu, dùng email/số đã đăng ký hoặc đã liên kết. Khóa 15 phút sau 5 lần sai, một phiên mỗi tài khoản (`SESSION_REPLACED`), JWT HS256 15 phút, lỗi RFC 9457 có `code`.
- **Quên mật khẩu**: OTP 6 số, hạn 3 phút, sai 5 lần hủy, chờ 60 giây; kênh theo địa chỉ gõ vào (nhân viên luôn email).
- **Đăng ký hành khách 6 bước**: chọn email hoặc số → OTP qua đúng kênh → `ACTIVE` và nhận token → hồ sơ `tblPassenger` (`GET`/`PUT /auth/me/profile`, số điện thoại AES-256-GCM + HMAC-SHA256) → liên kết phương thức còn lại (`/auth/me/contacts`). Một email, một số cho một tài khoản.
- **`AuthZ`** cho module khác: người đang đăng nhập, có quyền không, phạm vi tổ chức.
- **Gửi OTP**: `RoutingOtpSender` → thư `[EMAIL]` hoặc tin SMS trong thư `[SMS]`; dev dùng **Mailpit** trong `docker compose`.
- **Swagger** (springdoc 2.8.17) ở `/swagger-ui/index.html`, bật bằng `SWAGGER_ENABLED`.
- **`.env.example`** có giá trị demo đủ để `cp .env.example .env` rồi chạy.
- Tài liệu: srs-01 v0.3, `docs/database/01-iam-rbac.md`, `docs/database/03-passenger-identity-entitlement.md`, `docs/agent/orchestrator.md` (springdoc, Mailpit), ba trang `docs/overview/.../kien/uni-13-dang-nhap.md`, mục lục.

## Commit message

`UNI-13: add login with mail/SMS OTP, passenger sign-up and profile, AuthZ, V14 IAM migration and seed, Swagger and Mailpit`

## Human does this

1. Review the staged files (`git diff --cached`).
2. Commit with the message above.
3. Báo Tuấn Anh: UNI-13 ghi trực tiếp vào `tblPassenger` của module Đo (SPECS Q-A38); migration `V05` không đổi.
4. Deploy using the steps below.

Không stage: `.env`, `.cursor/agent-gate.json`, và các file làm việc `.vibe/UNI-13/SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md` (quy trình chỉ stage `DELIVERY.md`; anh tự quyết có commit chúng không).

## Run

```text
cp .env.example .env
docker compose up -d --build
```

- API: `http://localhost:8080`, health `http://localhost:8080/actuator/health`.
- Swagger: `http://localhost:8080/swagger-ui/index.html`.
- Mailpit (mọi OTP): `http://localhost:8025`.
- Tài khoản nhân viên seed: xem srs-01 §3.3, ví dụ `clearing.approver.fmc@unipass.test` / giá trị `SEED_STAFF_PASSWORD`.

Test (từ thư mục `server`, cần `docker compose up -d postgres mailpit`, biến `POSTGRES_*` từ `.env`):

```text
.\mvnw.cmd test -Dtest="vn.unipass.clearing.**.*Test,vn.unipass.shared.**.*Test,vn.unipass.SchemaMigrationTest,vn.unipass.Swagger*Test,vn.unipass.DemoEnvExampleTest"
```

Volume Postgres giữ mật khẩu của lần khởi tạo đầu: nếu đổi `POSTGRES_PASSWORD` trong `.env` sau khi volume đã có, phải đổi mật khẩu role trong DB hoặc tạo lại volume (`docker compose down -v`, mất dữ liệu).

## Config

Tên biến (giá trị demo ở `.env.example`; đổi mọi khóa khi triển khai thật):

`POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_APP_USER`, `POSTGRES_APP_PASSWORD`, `POSTGRES_HOST`, `POSTGRES_PORT`, `SERVER_PORT`, `JWT_SECRET`, `JWT_ACCESS_TOKEN_TTL_MINUTES`, `OTP_HASH_SECRET`, `OTP_DEV_MAILBOX`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `SEED_STAFF_PASSWORD`, `SWAGGER_ENABLED`, `PII_ENCRYPTION_KEY`, `PII_HASH_KEY`.

Trong Docker, `server` luôn gửi mail tới `mailpit:1025` (đặt cố định ở `docker-compose.yml`); `MAIL_HOST`/`MAIL_PORT` trong `.env` dùng khi chạy API ngoài Docker.

## Tests that passed

| Lần chạy | Kết quả |
|---|---|
| Toàn bộ lệnh ở trên, 20/10/2026 | 172/172 đạt, `BUILD SUCCESS` (sau khi bỏ ý T50 «khóa demo khác `.env`» theo «T50 chọn b») |
| Ca kịch bản | T1–T21, T23–T34, T38–T48, T50–T53, T59, T61–T85 đạt; T22, T35–T37, T54–T58, T60 được thay bởi ca mới vì spec đổi; T49 không áp dụng |
| Unit | U1–U27 đạt |
| T53 chạy thật trên Docker | Đạt: đăng ký bằng số → `[SMS]` trong Mailpit → verify có token → hồ sơ 404 rồi lưu (`PHONE_OTP`) → đăng nhập bằng số → liên kết email (`[EMAIL]`) → đăng nhập bằng email → đăng ký lại số cũ 409 → nhân viên đăng nhập bằng OTP Mailpit, `/auth/me` = `CLEARING_APPROVER` |

Chi tiết: `.vibe/UNI-13/TEST.md`. Đối chiếu spec: `.vibe/UNI-13/SPECS.md` §6, §6.1–§6.3 (`KHỚP SPEC`).
