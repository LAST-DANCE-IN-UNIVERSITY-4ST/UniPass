# Spec: UNI-13 — Backend đăng nhập (migration, seed, làm lần lượt từng endpoint)

Status: `APPROVED` (23/10/2026, "approve 1")
Database: `docs/database/01-iam-rbac.md`, `docs/database/02-organization-network.md` §4.1 (`tblOrganization`), `docs/database/03-passenger-identity-entitlement.md` §4.1 (`tblPassenger`), `docs/database/11-system-audit.md` (không đổi; `tblSystemLog` là migration V14)
P0: yes. Nhóm đăng nhập, `docs/database/00-danh-gia-va-pham-vi.md` §3 (42 bảng sau UNI-11)

Yêu cầu nghiệp vụ đã chốt ở UNI-11: `docs/specs/kien/srs-01-dang-nhap.md` v0.4 và `.vibe/UNI-11/SPECS.md` (Q20–Q60). Spec này không viết lại các yêu cầu đó. Mục 1 chỉ nêu những gì UNI-13 phải hiện thực, trỏ về mã yêu cầu.

## 1. Behavior

### 1.1 Thứ tự làm (người dùng đặt, 23/10/2026)

1. Migration database và seed data.
2. Implement từng API một, đủ luồng (controller, service, repository, test). Không gộp mọi API vào một bước.

Ghép với năm bước gate (Q61): ban đầu chạy bước 3–4 theo từng lát. Ngày 23/10/2026 người dùng đổi: "Không chia lat nữa mà code tất luôn". Bước 3 code hết lát 0–10 rồi review một lần; bước 4 chạy toàn bộ ca; bước 5 một lần.

Danh sách endpoint (Q63): chỉ làm đến lát 10, chưa làm lát 11–13 (admin). Lát 9–10 theo luồng quên mật khẩu ở Q65 và Q79. Từ 23/10/2026 (UNI-11 Q80, srs-01 v0.5) endpoint không tách nhân viên và hành khách: `POST auth/login`, `auth/login/verify-otp`, `auth/login/resend-otp`, `auth/register`, `auth/register/verify-otp`, `auth/register/resend-otp`, `auth/forgot-password`, `auth/forgot-password/verify-otp`, `auth/reset-password`, cùng `auth/me`, `auth/logout`, `auth/change-password`, `auth/csrf`. Phản hồi `auth/login`: nhân viên `otpRequired = true`, chưa có phiên; hành khách `otpRequired = false` kèm thông tin người dùng và phiên.

### 1.2 Migration

- `tblUserAccount`: giữ `UX_tblUserAccount_LoginIdentifier` toàn bảng của V02, một email một tài khoản (01 §4.1, srs-01 v0.5 UP-IAM-26, UNI-11 Q80, 23/10/2026). Bản trước của spec này đổi sang `(UserType, LoginIdentifier)`; Q80 bỏ thay đổi đó.
- `tblMfaFactor`: bảng mới, đủ cột ở 01 §4.5, cột audit AC-FULL (`docs/database/README.md`), ba `CHECK` và `UX (UserAccountId, FactorType)` ở 01 §4.5.
- `tblUserSession`, `tblUserSession_ATTRIBUTES`: script PostgreSQL của Spring Session JDBC, đổi tên bảng, chạy bằng Flyway (01 §4.4, srs-01 UP-IAM-14, UNI-11 Q60).
- `tblPassenger`: `CK_tblPassenger_Verification` thêm `EMAIL_OTP` (03 §4.1, UNI-11 Q41).
- Test schema hiện kiểm phiên bản Flyway là `14`, phải sửa theo phiên bản mới (UNI-11 SPECS §4a).

### 1.3 Seed

- 11 vai trò: 10 vai trò ở 01 §7 cộng `ORG_ADMIN`. `RoleScopeType` theo srs-01 §3.3: `ORGANIZATION` cho `OPERATOR_STAFF`, `OPERATOR_ACCOUNTANT`, `ORG_ADMIN`; `GLOBAL` cho tám vai trò còn lại. `DataScope` theo cột DataScope ở 01 §7 (srs-01 UP-IAM-15).
- Quyền và ma trận vai trò–quyền theo 01 §7, kể cả bốn quyền quản trị `STAFF:READ`, `STAFF:CREATE`, `STAFF:UPDATE`, `USER_ROLE:ASSIGN`. `IsSensitive = true` cho `SETTLEMENT:APPROVE` và `FAREPOLICY:MANAGE` (01 §7). Quyền của `FINANCE_VIEWER`: Q76.
- Tài khoản `SYSTEM` với `UserAccountId = 00000000-0000-7000-8000-000000000001`, không đăng nhập được (01 §3, srs-01 UP-IAM-06). Các cột còn lại: Q69.
- Năm tổ chức ở srs-01 §3.3 (UNI-11 Q12). Giá trị cột: Q58.
- 16 tài khoản nhân viên ở srs-01 §3.3, mỗi tài khoản có `tblStaff`, `tblMfaFactor` (`EMAIL_OTP`, `Destination` = email) và `tblUserRole` (`GrantedBy` = `SYSTEM`). Email và mật khẩu đọc từ `.env`, băm BCrypt. Migration và mã nguồn không chứa mật khẩu hay bản băm (srs-01 UP-IAM-17, UNI-11 Q28, Q51). `StaffCode`, `FullName`: Q59. Cơ chế seed: Q77.

### 1.4 Luồng và quy tắc phải hiện thực

| Nhóm | Mã yêu cầu ở srs-01 |
|---|---|
| Mật khẩu: BCrypt, chính sách 8–64 ký tự, bốn loại ký tự | UP-IAM-02, UP-IAM-28 |
| Khóa 15 phút sau 5 lần sai (mật khẩu hoặc OTP đăng nhập nhân viên) | UP-IAM-12 |
| OTP: 6 số, BCrypt, hạn 3 phút, sai 5 lần thì hủy, một mã đang chờ, đúng mục đích, gửi lại cách 60 giây và tối đa 5 lần trong 15 phút | UP-IAM-13, UP-IAM-22 |
| Cổng `OtpSender`, adapter `JavaMailSender`, Mailpit trong `docker-compose.yml` | UP-IAM-16 |
| Phiên Spring Session JDBC, cookie `HttpOnly`, `SameSite=Lax`, `PRINCIPAL_NAME` = `UserAccountId`, CSRF, thời hạn từ `.env` không có số mặc định | UP-IAM-14 |
| Phiên nhân viên: cookie không hạn, 30 phút không thao tác, tối đa 8 giờ, một phiên, `MustChangePassword` chỉ cho đổi mật khẩu và đăng xuất | UP-IAM-23 |
| Phiên hành khách: cookie bền, tối đa 30 ngày, không giới hạn số phiên | UP-IAM-24 |
| Xóa phiên khi đăng xuất, khóa tài khoản, đặt lại mật khẩu, đổi mật khẩu; lý do ghi `tblSystemLog` | UP-IAM-25 |
| Email chuẩn hóa, duy nhất toàn hệ thống; một endpoint đăng nhập chung, đi theo loại tài khoản tìm được từ email; `SERVICE` bị từ chối như sai mật khẩu; đăng ký bằng email của bất kỳ tài khoản nào bị từ chối, trừ hành khách `PENDING` quá 24 giờ (Q80) | UP-IAM-26 |
| Hành khách đăng ký, xác minh OTP kèm họ tên, tạo `tblPassenger` (`EMAIL_OTP`), gán `PASSENGER`, tạo phiên luôn | UP-IAM-18 |
| Hành khách đăng nhập không OTP, qua endpoint chung | UP-IAM-02, UP-IAM-12, UP-IAM-26 |
| Nhân viên đăng nhập hai bước qua endpoint chung, phản hồi bước 1 báo phải nhập OTP | UP-IAM-21, UP-IAM-26 |
| Quên và đặt lại mật khẩu, một bộ endpoint chung tìm tài khoản theo email, phản hồi giống nhau dù email có tồn tại hay không | UP-IAM-13 |
| Đổi mật khẩu | UP-IAM-27 |
| Kiểm quyền theo vai trò còn hiệu lực (nếu nằm trong UNI-13, Q62) | UP-IAM-04, UP-IAM-05, UP-IAM-09 |

Admin tạo nhân viên, khóa, gán vai trò (UP-IAM-19, UP-IAM-20, UP-IAM-08) chưa làm trong UNI-13 (Q63).

### 1.5 Thay phần đăng nhập JWT hiện có

UNI-11 SPECS §4a ghi hiện trạng: `AuthController`, `AuthServiceImpl`, `JwtService`, `CustomJwtDecoder`, `SecurityConfig` dùng JWT, `STATELESS`, CSRF tắt; `pom.xml` có `jjwt-*` không được duyệt; `.env.example` có `JWT_*`; skill và rule `unipass-spring-boot` vẫn ghi JWT. Cách xử lý: Q72.

## 2. Out of scope

- Những gì srs-01 §1.4 và §5.2 đã loại: refresh token, JWT cho người dùng, tài khoản máy-máy, TOTP, SMS, ép MFA riêng cho thao tác nhạy cảm, bảng `tblRoleConflict` và `tblRoleOrganizationType`.
- Số điện thoại và minh chứng hành khách (UNI-11 Q43).
- Màn hình Next.js. Task này chỉ làm backend.
- Endpoint admin lát 11–13: tạo nhân viên, khóa và mở, gán vai trò (UP-IAM-19, 20, 08). Người dùng: "tạm thời chưa làm API 11-13" (Q63).
- Sửa skill và rule `unipass-spring-boot`. Người dùng: "không sửa skill, rule" (Q72). Khi skill còn ghi JWT, code theo spec này.
- Token thiết bị UP-IAM-07: chỗ lưu còn chờ Q35 (module Đo). Đề xuất để task khác (Q62).
- Duyệt bù trừ (UP-IAM-10, 11): thuộc srs-08.

## 3. Data

| Bảng | Đọc hay ghi | Thay đổi trong UNI-13 |
|---|---|---|
| `tblUserAccount` | Ghi | Không đổi schema; giữ unique `LoginIdentifier` toàn bảng (Q80) |
| `tblMfaFactor` | Ghi | Bảng mới (01 §4.5) |
| `tblUserSession`, `tblUserSession_ATTRIBUTES` | Ghi qua thư viện | Bảng mới (01 §4.4) |
| `tblPassenger` | Ghi | `CHECK` thêm `EMAIL_OTP` |
| `tblRole`, `tblPermission`, `tblRolePermission` | Seed, đọc | Không đổi schema |
| `tblOrganization` | Seed, đọc | Không đổi schema. Bảng domain 02 (Q58) |
| `tblStaff`, `tblUserRole` | Seed, ghi, đọc | Không đổi schema |
| `tblSystemLog` | Ghi | Không đổi schema. Ghi lý do xóa phiên |

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q61 | `docs/agent/orchestrator.md` (năm bước, một gate mỗi bước), yêu cầu "từng API một" | Ghép "từng API một" với năm bước thế nào? Đề xuất: bước 1 và 2 làm một lần cho cả task (SPECS, PLAN, TEST đủ mọi endpoint). Bước 3 và 4 chạy theo lát: lát 0 là migration và seed, rồi mỗi endpoint một lát. Mỗi lát: code → dừng chờ `approve 3` → chạy test của lát đó → dừng chờ `approve 4` → sang lát sau. Bước 5 làm một lần ở cuối. Hay mỗi endpoint là một vòng năm bước riêng? | "duyệt". **Đổi ngày 23/10/2026, khi lát 0 đang chờ `approve 3`:** "Không chia lat nữa mà code tất luôn". Bước 3 code toàn bộ lát 0–10, một lần review, một lần `approve 3`; bước 4 chạy toàn bộ T và U |
| Q62 | srs-01 §1.2, UP-IAM-04, 05, 07, 09, 19, 20 | UNI-13 gồm những nhóm nào? (A) đăng nhập, phiên, OTP, mật khẩu của nhân viên và hành khách; (B) endpoint admin: tạo nhân viên, khóa và mở, gán và thu hồi vai trò (UP-IAM-19, 20); (C) kiểm quyền cho module khác: nạp quyền từ vai trò còn hiệu lực ở mỗi request, `@PreAuthorize` theo mã quyền, tổ chức của người đang gọi (UP-IAM-04, 05, 09); (D) token thiết bị UP-IAM-07. Đề xuất: A + B + C. D để task khác vì Q35 chưa chốt | Để trống ngày 23/10/2026. B đã loại qua Q63. Hỏi lại: A, hay A + C? Trả lời: "Các QA còn lại duyệt" (A + C) |
| Q63 | srs-01 UP-IAM-13, 18, 21, 25, 26, 27; hiện có `POST auth/login`, `POST auth/register`, `GET auth/me` dưới tiền tố `v1` của AuthController | Duyệt danh sách và thứ tự endpoint (đường dẫn viết sau tiền tố hiện có). Đề xuất: **lát 0** migration + seed. **1** `POST auth/staff/login` (email, mật khẩu → gửi OTP). **2** `POST auth/staff/login/verify-otp` (tạo phiên). **3** `GET auth/me`, `POST auth/logout`, `GET auth/csrf`. **4** `POST auth/change-password`. **5** `POST auth/passenger/register`. **6** `POST auth/passenger/register/verify-otp`. **7** `POST auth/passenger/register/resend-otp`. **8** `POST auth/passenger/login`. **9** `POST auth/staff/forgot-password`, `POST auth/passenger/forgot-password`. **10** `POST auth/staff/reset-password`, `POST auth/passenger/reset-password`. Nếu Q62 có B: **11** `POST admin/staff`. **12** `PATCH admin/staff/{id}/status`. **13** `POST admin/staff/{id}/roles` và thu hồi vai trò. Nhân viên đi trước vì seed đã có tài khoản để thử. Bỏ `POST auth/login`, `POST auth/register` cũ | "Chỉ làm đến API 9-10 tạm thời chưa làm API 11-13". Lát 10 đổi theo Q65, Q79 |
| Q64 | srs-01 UP-IAM-21, UP-IAM-22 | Nhân viên xin gửi lại OTP đăng nhập bằng cách nào? (a) Gửi lại bước 1 (email + mật khẩu), giới hạn 60 giây / 5 lần áp lên đó. (b) Endpoint riêng chỉ cần email, chỉ chạy khi đang có mã `LOGIN` chờ. Đề xuất (a): không thêm endpoint, và không ai gửi được mã đăng nhập khi chưa biết mật khẩu | Câu trả lời ngày 23/10/2026 ("Nghiệp vụ là bấm quên password => nhập email => nhập otp nếu đúng => nhập new password để change") nói về quên mật khẩu, đã chép vào Q65. Câu này hỏi gửi lại OTP **đăng nhập** của nhân viên, hỏi lại. Trả lời: "Ở giao diện nhập otp có nút resend". Nút gửi lại gọi endpoint nào (gọi lại bước 1 hay endpoint `auth/staff/login/resend-otp` riêng) chưa rõ: Q64b |
| Q64b | Q64, srs-01 UP-IAM-21, UP-IAM-22, lát 7 (`auth/passenger/register/resend-otp`) | Nút "Gửi lại" ở màn nhập OTP đăng nhập gọi gì? (a) Gọi lại bước 1 với email + mật khẩu; màn hình phải giữ mật khẩu trong bộ nhớ. (b) Endpoint riêng `POST auth/staff/login/resend-otp` chỉ cần email; chỉ gửi khi tài khoản đang có mã `LOGIN` chờ (tức bước 1 đã đúng mật khẩu), giới hạn 60 giây / 5 lần trong 15 phút; phản hồi giống nhau dù có gửi hay không. Đề xuất (b): màn hình không phải giữ mật khẩu, cùng kiểu với nút gửi lại khi đăng ký (lát 7). Endpoint này thuộc lát 2 | "Duyệt Q64b" (b) |
| Q65 | srs-01 UP-IAM-13 "Nhập đúng mã thì người dùng đặt mật khẩu mới" | Đặt lại mật khẩu là (a) một request gồm email, mã, mật khẩu mới; hay (b) hai request: xác minh mã, rồi đặt mật khẩu (cần giữ trạng thái "đã xác minh" ở đâu đó giữa hai request)? Đề xuất (a). Màn hình vẫn có thể chia hai bước, chỉ gửi một lần | "Nghiệp vụ là bấm quên password => nhập email => nhập otp nếu đúng => nhập new password để change"; Q65: "theo nghiệp vụ Q64". Tức là (b): kiểm mã trước, đúng mới nhập mật khẩu mới. Cách giữ trạng thái giữa hai request: Q79 |
| Q66 | srs-01 UP-IAM-13 (phản hồi giống nhau), UP-IAM-22 (vượt giới hạn thì từ chối) | Quên mật khẩu khi đã vượt giới hạn gửi lại: trả lỗi thì lộ email có tồn tại. Đề xuất: vẫn trả cùng phản hồi thành công, không gửi mail, ghi `tblSystemLog`. Đồng ý không? | "Q66-Q74 duyệt" |
| Q67 | 01 §4.1 (`Status` có `LOCKED`, cột `LockedUntil`), srs-01 UP-IAM-12 (hết giờ tự mở) | Sai 5 lần thì (a) chỉ đặt `LockedUntil`, `Status` giữ `ACTIVE`; hay (b) đổi `Status = LOCKED` và trả về `ACTIVE` khi hết giờ? Đề xuất (a): tự mở không cần job. `LOCKED` không dùng trong P0 | "Q66-Q74 duyệt" |
| Q68 | srs-01 UP-IAM-12, UP-IAM-18 | Đăng nhập thất bại báo gì? Đề xuất: sai email hoặc sai mật khẩu báo chung một câu. Tài khoản đang khóa báo "tạm khóa, thử lại sau" (không kèm giờ mở). `DISABLED` báo "tài khoản đã bị vô hiệu hóa". Hành khách `PENDING` báo "chưa xác minh email" | "Q66-Q74 duyệt" |
| Q69 | 01 §3 (chỉ cố định `UserAccountId`), srs-01 UP-IAM-06 | Tài khoản `SYSTEM`: `UserType`, `LoginIdentifier` (NN), `Status`? Đề xuất `UserType = SERVICE`, `LoginIdentifier = system`, `Status = DISABLED`, `PasswordHash` NULL, `CreatedBy` = chính nó | "Q66-Q74 duyệt" |
| Q70 | 03 §4.1 `PreferredLanguage` NN, README AC-FULL `CreatedBy` NN; srs-01 UP-IAM-18 không nêu | Hành khách tự đăng ký: (1) `tblPassenger.PreferredLanguage` = ? Đề xuất `vi`. (2) `CreatedBy` của `tblUserAccount`, `tblMfaFactor`, `tblPassenger` = chính tài khoản đó hay `SYSTEM`? Code cũ dùng chính tài khoản. Đề xuất chính tài khoản | "Q66-Q74 duyệt" (`vi`; chính tài khoản) |
| Q71 | 01 §3 và 03 §3 (UUIDv7 sinh ở ứng dụng); code hiện dùng `UUID.randomUUID()` (v4); Hibernate 6.6 chưa xác nhận có `VERSION_7` | Sinh UUIDv7 thế nào? (a) Viết một lớp nhỏ theo RFC 9562 §5.7 (48 bit thời gian mili giây + bit ngẫu nhiên từ `SecureRandom`), không thêm thư viện. (b) Thêm thư viện ngoài (cần duyệt). (c) Giữ v4, lệch docs. Đề xuất (a) | "Ưu tiên dùng thư viện / cách làm tối ưu dễ". Hibernate 6.6.39 (bản dự án dùng) chỉ có `AUTO`, `RANDOM`, `TIME`, không có v7. Thư viện cụ thể cần duyệt: Q71b |
| Q72 | UNI-11 SPECS §4a, orchestrator dòng 43 | Bỏ hẳn phần JWT người dùng: xóa `JwtService`, `CustomJwtDecoder`, `AuthResponse` có token, `PredefinedRole` cũ; bỏ `jjwt-*`, `nimbus-jose-jwt`, `spring-boot-starter-oauth2-resource-server` khỏi `pom.xml`; bỏ `JWT_*` khỏi `.env.example`. Đồng thời sửa skill `unipass-spring-boot` (`.claude` và `.cursor`) và rule `unipass-spring-boot.mdc` sang phiên. Đồng ý không? | "Q66-Q74 duyệt", "Q72: không sửa skill, rule". Bỏ phần JWT trong code, `pom.xml`, `.env.example`. Không sửa skill và rule |
| Q73 | srs-01 UP-IAM-14 (CSRF, `SameSite=Lax`), `SecurityConfig` hiện cho CORS mọi origin kèm credentials | (1) Origin của frontend đọc từ `.env` (`CORS_ALLOWED_ORIGINS`), bỏ `*`. (2) CSRF theo hướng dẫn SPA của Spring Security: token trong cookie `XSRF-TOKEN` (đọc được bằng JS), frontend gửi lại ở header `X-XSRF-TOKEN`; `GET auth/csrf` để lấy token trước request đầu. Áp cả cho request đăng nhập. Đồng ý không? | "Q66-Q74 duyệt" |
| Q74 | srs-01 UP-IAM-24 (chỉ nói tối đa 30 ngày), UP-IAM-23 (nhân viên 30 phút không thao tác) | Phiên hành khách có hết hạn khi không thao tác không? Đề xuất không: `MAX_INACTIVE_INTERVAL` của phiên hành khách bằng 30 ngày, cùng giới hạn 30 ngày từ `CREATION_TIME` | "Q66-Q74 duyệt" |
| Q75 | srs-01 UP-IAM-28 (tối đa 64 ký tự, UNI-11 Q53), https://spring.io/security/cve-2025-22228 | BCrypt chỉ dùng 72 byte. Spring Security bản đã sửa CVE-2025-22228 (Spring Boot 3.4.13 dùng bản này) chặn mật khẩu quá 72 byte. 64 ký tự tiếng Việt có dấu có thể quá 72 byte. Đề xuất: thêm điều kiện "không quá 72 byte UTF-8", báo lỗi "mật khẩu quá dài". Hay chỉ cho ký tự ASCII trong mật khẩu? | "Các Q/A còn lại duyệt" (thêm điều kiện không quá 72 byte UTF-8) |
| Q76 | 01 §7 (ma trận quyền không có cột `FINANCE_VIEWER`; dòng vai trò ghi "Xem trợ giá", "ALL (đọc)") | `FINANCE_VIEWER` được seed những quyền nào? Đề xuất `SETTLEMENT:READ`. Hay để trống đến khi module bù trừ cần? | "Các Q/A còn lại duyệt" (`SETTLEMENT:READ`) |
| Q77 | srs-01 UP-IAM-17, §3.3, UNI-11 Q28, Q38, Q51 | Cơ chế seed: (1) vai trò, quyền, ma trận, `SYSTEM`, năm tổ chức viết trong migration SQL; (2) 16 tài khoản nhân viên do `DataSeeder` tạo lúc khởi động, đọc `.env` theo mẫu `SEED_<TỔ CHỨC>_<VAI TRÒ>_EMAIL` và `_PASSWORD`, băm BCrypt, bỏ qua tài khoản đã có (không ghi đè mật khẩu); (3) thiếu biến hoặc mật khẩu không đạt UP-IAM-28 thì máy chủ không khởi động; (4) tài khoản seed có `MustChangePassword = false` (Q38 chỉ nói tài khoản admin tạo). Đồng ý cả bốn ý không? | "Đều lấy từ 1 variable từ .env với value là Password@123". Mọi tài khoản seed dùng chung một biến mật khẩu. `Password@123` đạt UP-IAM-28 (12 ký tự, đủ bốn loại, dưới 72 byte). Ý (1), (3), (4): "Các Q/A còn lại duyệt". Email và chỗ đặt giá trị: Q78 |
| Q58 | srs-01 §3.3, 02 §4.1 | Seed năm tổ chức cần `OrganizationCode` (NN, UX) và `OrganizationName`. `IsSettlementParty = true` chỉ cho Transerco và Metro (02 §4.1). Bảng thuộc domain 02. Đề xuất: UNI-13 seed, mã `FMC`, `SXD`, `STC`, `TRANSERCO`, `METRO`; tên lấy cột "Tổ chức" ở srs-01 §3.3; `IsActive = true`; `ParentOrganizationId`, `TaxCode` NULL. Nếu Tuấn Anh đã seed tổ chức ở task khác thì UNI-13 chỉ đọc | "Các Q/A còn lại duyệt". Tên đầy đủ chính thức: tùy chọn ở Q59b |
| Q59 | srs-01 §3.3, 01 §4.2 | Seed nhân viên cần `StaffCode` (NN, UX) và `FullName` (NN). Đề xuất ghi cố định trong seeder: `StaffCode` = `<mã tổ chức>-<vai trò>` (vd `FMC-SYS_ADMIN`), `FullName` = tên tài khoản ở cột "Tài khoản seed" (vd "Quản trị hệ thống"). Hay đọc từ `.env` như email? | "StaffCode và Fullname hãy phân tích các nguồn để seed cho chính xác và chuẩn". Phân tích và đề xuất mới: Q59b |
| Q59b | `docs/` (grep "StaffCode", "mã nhân viên", tên tổ chức), 01 §4.2 (`StaffCode` "Mã nhân viên nội bộ", `JobTitle` NULL), 01 §4.9 (vai trò có lịch sử, đổi được), srs-01 §3.3, 02 §4.1 | Kết quả phân tích: (1) Không tài liệu nào trong repo, và không văn bản công khai nào, cho mã hay họ tên thật của nhân viên năm tổ chức. Tự đặt họ tên người thật kiểu "Nguyễn Văn A" là bịa dữ liệu. (2) `StaffCode` là mã nội bộ, còn vai trò thay đổi theo thời gian (01 §4.9), nên mã không nên chứa vai trò như đề xuất cũ `FMC-SYS_ADMIN`. Đề xuất mới: `StaffCode` = `<OrganizationCode>-<số thứ tự 3 chữ số>` theo thứ tự dòng ở srs-01 §3.3 (`FMC-001` đến `FMC-006`, `SXD-001`, `SXD-002`, `STC-001`, `STC-002`, `TRANSERCO-001` đến `003`, `METRO-001` đến `003`). `JobTitle` = cột "Tài khoản seed" (vd "Kế toán"). `FullName` = chức danh kèm tên ngắn tổ chức (vd "Kế toán Transerco", "Quản trị hệ thống Trung tâm QL&ĐH"), để dễ nhận ra trên màn hình và không bịa tên người. `tblStaff.Email` = email đăng nhập. (3) Tùy chọn cho Q58: `OrganizationName` dùng tên chính thức thay tên ngắn ở §3.3: "Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội", "Sở Xây dựng thành phố Hà Nội", "Sở Tài chính thành phố Hà Nội", "Tổng Công ty Vận tải Hà Nội (Transerco)", "Công ty TNHH MTV Đường sắt Hà Nội (Hanoi Metro)". Nguồn: Transerco là "Tổng công ty Vận tải Hà Nội" (https://baodauthau.vn/transerco-trung-610-goi-thau-van-tai-xe-buyt-tri-gia-hon-646-ty-dong-post10050.html); Hanoi Metro (https://moc.gov.vn/vn/tin-tuc/1336/84606/hanoi-metro-phuc-vu-4-78-trieu-luot-hanh-khach-trong-quy-i2025.aspx); tên Trung tâm và hai Sở theo `docs/database/can-cu-qd-3316.md`. Tên pháp lý đủ của Hanoi Metro chưa thấy nguyên văn trong nguồn đã đọc. Duyệt (2), và chọn tên ở (3)? | "Các QA còn lại duyệt" (mã `<tổ chức>-NNN`, `JobTitle`, `FullName` theo chức danh, tên tổ chức chính thức ở (3)) |
| Q71b | Q71; https://repo1.maven.org/maven2/com/fasterxml/uuid/java-uuid-generator/ ; https://github.com/cowtowncoder/java-uuid-generator | Thư viện chưa có trong bảng duyệt của orchestrator, cần bạn duyệt. Đề xuất `com.fasterxml.uuid:java-uuid-generator` (JUG) **5.2.0** (phát hành 05/12/2025), Apache 2.0, của FasterXML (cùng nhóm làm Jackson mà Spring Boot đã dùng). Một dòng: `Generators.timeBasedEpochGenerator().generate()` cho UUID v7. Phương án khác: `com.github.f4b6a3:uuid-creator`. Duyệt JUG 5.2.0 không? | "làm như cách mà dự án roomie-finder-core làm UUID". Đọc dự án đó: khóa chính là `Long` với `GenerationType.IDENTITY` (`BaseEntity`, `AuditableEntity`); `UUID.randomUUID()` (v4) chỉ dùng cho mã JWT (`JwtService`) và mật khẩu ngẫu nhiên (`AuthServiceImpl`). Không có UUIDv7, không có thư viện UUID. Làm theo đó là dùng v4, lệch 01 §3 và 03 §3 (UUIDv7): Q71c |
| Q71c | Q71b, 01 §3, 03 §3, cột `uuid` ở V02 và V05 | Theo roomie-finder-core thì sinh ID bằng `UUID.randomUUID()` (v4), giống code UniPass hiện có. Cột vẫn kiểu `uuid`, không đổi schema. Đổi so với docs: ID không còn tăng theo thời gian (index B-tree kém gọn hơn), và 01 §3, 03 §3 phải ghi lại là v4. Chọn (a) dùng v4 như roomie-finder-core và sửa hai câu docs đó; hay (b) vẫn UUIDv7 bằng JUG 5.2.0 theo docs? | "Q71c duyệt phương án b". JUG 5.2.0 được duyệt. **Đổi ngày 23/10/2026, giữa bước 3 lát 0:** "Hãy cập nhật lại UUID lấy theo như roomie-finder-core không làm như hiện tại nữa vì custom số file tăng lên rất nhiều". Tức phương án (a): ID sinh bằng UUID v4 của Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`), như entity hiện có. Bỏ JUG và `IdGenerator`. 01 §3 và 03 §3 sửa thành v4 |
| Q78 | Q77, UNI-11 Q51 ("lấy từ .env"), srs-01 UP-IAM-17 | (1) Email 16 tài khoản seed: (a) 16 biến `.env` riêng; hay (b) một biến tên miền `SEED_STAFF_EMAIL_DOMAIN` và phần trước `@` cố định theo tổ chức và chức danh, vd `transerco.ketoan@<miền>`? Đề xuất (b), miền dev `unipass.local` (Mailpit giữ mọi mail). (2) Giá trị `Password@123`: chỉ ghi vào `.env` của bạn, còn `.env.example` để trống kèm chú thích? Hay ghi luôn vào `.env.example` (file được commit; srs-01 UP-IAM-17 kiểm "không có mật khẩu trong migration và mã nguồn")? Đề xuất để trống ở `.env.example` | "Các QA còn lại duyệt" ((1) b, miền `unipass.local`; (2) để trống ở `.env.example`) |
| Q80 (UNI-11) | srs-01 v0.5 UP-IAM-13, 18, 21, 26; 01 §4.1 (commit `7346123`) | Đăng nhập tách endpoint nhân viên và hành khách hay dùng chung? Email trùng giữa nhân viên và hành khách? Người dùng sửa UNI-11 khi UNI-13 đang ở bước 3 | "hiện tại api end point đang chia làm 2 cho nhân viên và passender tôi muốn dùng chung api. user là nhân viên thì đăng nhập vào nhân viên / user là khách hàng thì đăng nhập là khách hàng, user là nhân viên không thể dùng để tạo khách hàng với email nhân viên" (chép từ UNI-11 SPECS). Thay Q42 phần "duy nhất theo loại tài khoản", thay phần tách endpoint của Q63 |
| Q79 | Q65, srs-01 UP-IAM-13 (mã dùng một lần, hạn 3 phút), UP-IAM-22 | Luồng hai bước: kiểm mã, rồi nhập mật khẩu mới. Giữ "đã kiểm mã đúng" bằng cách nào? (a) `POST auth/<loại>/forgot-password/verify-otp` (email, mã) chỉ kiểm, không xóa mã; sai thì tăng `OtpFailedCount`. Sau đó `POST auth/<loại>/reset-password` (email, mã, mật khẩu mới) kiểm lại và mới xóa mã. Phải xong trong hạn 3 phút của mã. Không thêm bảng hay số mới. (b) Bước kiểm xóa mã và ghi "được đặt lại mật khẩu" vào một phiên ẩn danh của Spring Session, có hạn riêng (cần thêm một biến thời hạn trong `.env`). Đề xuất (a). Lát 10 vì vậy gồm verify-otp và reset-password | "Các QA còn lại duyệt" (a) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-session-jdbc` | library | https://docs.spring.io/spring-session/reference/configuration/jdbc.html | Có, UNI-11 Q60 | Đã duyệt |
| `spring-boot-starter-mail` | library | https://docs.spring.io/spring-boot/reference/io/email.html | Có, 17/10/2026 | Đã duyệt |
| Mailpit | tool | https://mailpit.axllent.org/docs/ | Có, UNI-11 Q26 | Đã duyệt. Ghim bản đã ra ít nhất 2 tuần trước ngày code |
| Hibernate `UuidGenerator` | docs | https://docs.hibernate.org/orm/6.6/javadocs/org/hibernate/annotations/UuidGenerator.html | Q71 | Bản 6.6.39 không có v7, không dùng |
| JUG `com.fasterxml.uuid:java-uuid-generator` 5.2.0 | library | https://github.com/cowtowncoder/java-uuid-generator | Có, 23/10/2026 (Q71b, Q71c) | Duyệt rồi bỏ cùng ngày: người dùng chọn UUID v4 như roomie-finder-core |
| CVE-2025-22228 | advisory | https://spring.io/security/cve-2025-22228 | Q75 | Thêm giới hạn 72 byte UTF-8 |
| `jjwt-*` | library | https://github.com/jwtk/jjwt | Q72 | Bỏ |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Từ 23/10/2026 bước 3 code hết lát 0–10 (Q61 đổi), nên review này gộp mọi lát.

Kết luận: `KHỚP SPEC` (bước 4, 23/10/2026: T1–T84 đạt, U1–U26 đạt, `.\mvnw.cmd -B clean test` 120/120)

### Lát 0 — migration, seed, nền tảng

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| §1.2 giữ unique `LoginIdentifier` (Q80), `tblMfaFactor`, `CK` passenger | `V15__iam_login.sql` (không còn đổi index) | T1–T5 | Đọc khớp 01 §4.1, §4.5, 03 §4.1 | Đạt |
| §1.2 hai bảng phiên | `V16__user_session.sql` (chép script spring-session-jdbc 3.4.7, đổi tên bảng) | T1 | Đọc khớp 01 §4.4 | Đạt |
| §1.3 `SYSTEM`, 11 vai trò, 17 quyền, ma trận, 5 tổ chức | `V17__iam_seed.sql` | T6–T8, T9 (tổ chức) | Đọc khớp 01 §7, srs-01 §3.3, Q58, Q59b, Q69, Q76 | Đạt |
| §1.3 16 nhân viên, mật khẩu từ `.env`, bỏ qua tài khoản đã có, sai chính sách thì dừng | `StaffSeeder` | T9–T12, T14 | Đọc khớp PLAN §4.1, Q77, Q78 | Đạt |
| UP-IAM-14 thời hạn từ `.env`, không số mặc định | `AuthProperties`, `application.properties`, `.env.example` | T13 | Đọc khớp | Đạt |
| UP-IAM-16 cổng `OtpSender`, mail, Mailpit | `OtpSender`, `MailOtpSender`, `docker-compose.yml` | T83 (lát 1) | Đọc khớp | Đạt |
| UP-IAM-13, 22 luật OTP | `OtpState`, `OtpServiceImpl` | U9–U17 | Đọc khớp 01 §4.5 | Đạt |
| UP-IAM-12 khóa tài khoản | `LoginAttempts` | U18–U21 | Đọc khớp; có một lựa chọn ở Ghi chú (1) | Đạt |
| UP-IAM-28, Q75 mật khẩu | `validator.password.PasswordValidator` + `@StrongPassword` trên ba DTO mật khẩu mới | U1–U7 | Đọc khớp | Đạt |
| UP-IAM-14, 23, 24, 25 phiên, cookie, xóa phiên | `SessionConfig`, `UserSessionServiceImpl`, `SessionCheckFilter` (1), `SessionLifetime` | U22–U23; T24, T33, T38, T39, T56, T63, T67 (lát sau) | Đọc khớp | Đạt |
| UP-IAM-04, 05, 09 kiểm quyền mỗi request | `SessionCheckFilter` (2)–(4), `CurrentUserServiceImpl`, `RoleGrantValidity` | U24–U26; T35, T41, T42 (lát 3) | Đọc khớp | Đạt |
| UP-IAM-14, Q73 CSRF, CORS | `SecurityConfig`, `SpaCsrfTokenRequestHandler` | T37 (lát 3) | Đọc khớp | Đạt |
| §1.5, Q72 bỏ JWT | Xóa `JwtService`, `CustomJwtDecoder`, `JwtAuthenticationEntryPoint`, `AuthResponse`, `LoginRequest`, `RegisterRequest`, `PredefinedRole`, `SecurityUtils`, `SecurityContextService`, `DataSeeder`; `pom.xml`, `.env.example` | — | Không còn tham chiếu (grep) | Đạt |
| Q71c (đổi) ID UUID v4 | `UserAccount`: `UUID.randomUUID()`; `MfaFactor`, `Passenger`: `GenerationType.UUID` | — | Đọc khớp | Đạt |

### Lát 1–10 — endpoint

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Một controller (yêu cầu 23/10/2026), endpoint chung (Q80) | `AuthController`, đường dẫn `auth/login`, `auth/register`, `auth/forgot-password`... không tách loại tài khoản | — | Đọc khớp UP-IAM-26 v0.5 | Đạt |
| UP-IAM-21, 26, 12, 22, Q68 đăng nhập chung, nhánh nhân viên | `AuthController.login`, `AuthServiceImpl.login`, `startStaffOtp` | T15–T23 | Đọc khớp: tìm theo email, `SERVICE` bị từ chối như sai mật khẩu, khóa kiểm trước mật khẩu, sai mật khẩu tăng đếm, đúng thì `otpRequired = true`, gửi trong 60 giây báo `OTP_RESEND_TOO_SOON` | Đạt |
| UP-IAM-21, 12, 23 bước 2 nhân viên | `AuthServiceImpl.verifyLoginOtp`, `UserSessionServiceImpl.startSession` | T24–T27, T32, T33 | Đọc khớp: chỉ tài khoản `STAFF`, sai mã tăng cả hai bộ đếm, đúng mã đặt `IsVerified`, xóa phiên cũ (`NEW_LOGIN`) | Đạt |
| Q64b gửi lại OTP đăng nhập | `AuthServiceImpl.resendLoginOtp` | T28–T31 | Đọc khớp: luôn 200, chỉ gửi khi tài khoản `STAFF` có mã `LOGIN` chờ | Đạt |
| UP-IAM-04, 09, 14, 23, 25 me, logout, csrf | `AuthController`, `AuthServiceImpl.getCurrentUser/logout`, `SessionCheckFilter`, `RestSecurityErrorHandler` | T34–T43 | Đọc khớp | Đạt |
| UP-IAM-25, 27, 28 đổi mật khẩu | `AuthServiceImpl.changePassword`, `@StrongPassword` trên `ChangePasswordRequest.newPassword` | T44–T47, T69 | Đọc khớp: giữ phiên hiện tại, xóa phiên khác; mật khẩu mới yếu bị từ chối ở tầng request, trước khi kiểm mật khẩu hiện tại | Đạt |
| UP-IAM-18, 26, 28 đăng ký | `AuthServiceImpl.register` | T48–T55 | Đọc khớp: email của bất kỳ tài khoản nào bị từ chối, kể cả nhân viên (Q80); chỉ dùng lại hành khách `PENDING` quá 24 giờ; không lưu họ tên | Đạt |
| UP-IAM-18, 24, Q44, Q48, Q70 xác minh đăng ký | `AuthServiceImpl.verifyRegistration` | T56–T59 | Đọc khớp: `ACTIVE`, vai trò `PASSENGER` do `SYSTEM` gán, `tblPassenger` `EMAIL_OTP`/`vi`, tạo phiên 30 ngày | Đạt |
| UP-IAM-22 gửi lại mã đăng ký | `AuthServiceImpl.resendRegistrationOtp` | T60–T62 | Đọc khớp | Đạt |
| UP-IAM-02, 12, 24, 26, Q68 đăng nhập chung, nhánh hành khách | `AuthServiceImpl.login`, `startPassengerSession` | T63–T68 | Đọc khớp: trạng thái `PENDING`/`DISABLED` chỉ báo sau khi đúng mật khẩu, `otpRequired = false` kèm người dùng | Đạt |
| UP-IAM-13, 22, 26, Q54, Q66 quên mật khẩu | `AuthServiceImpl.requestPasswordReset`, `AuthController.forgotPassword` | T70–T74 | Đọc khớp: tìm theo email, bỏ qua `SERVICE`; Ghi chú (4) | Đạt |
| UP-IAM-13, 25, 28, Q79 kiểm mã, đặt lại | `AuthServiceImpl.verifyPasswordResetOtp/resetPassword` | T75–T82 | Đọc khớp: mật khẩu yếu kiểm trước mã, đặt lại mở khóa và xóa mọi phiên | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt, có ghi chú (2), (3) | Đạt, có ghi chú (2), (7) |
| Logic | Đạt khi đọc tĩnh | Đạt: mọi dòng trace có ca test đạt |
| Ca trong TEST.md | Chưa chạy | 84/84 đạt (T83, T84 thủ công) |
| Unit test | Chưa chạy | 26/26 hàng U đạt (29 test JUnit, không khởi động Spring) |

Ghi chú: (1) `LoginAttempts.recordFailure`: sau khi hết giờ khóa, lần sai kế tiếp đếm lại từ 1 (spec không nói rõ; nếu không làm vậy thì một lần sai sau khi mở khóa sẽ khóa lại ngay). (2) `CurrentUserServiceImpl.loadEffectiveAccess` chạy ở mỗi request nên log ở mức DEBUG và không ghi `tblSystemLog`, lệch rule "log INFO mọi hàm service". (3) Bước 3 không được chạy Maven nên chưa biên dịch; `SchemaMigrationTest` vẫn kiểm phiên bản `14`, sửa thành `17` ở bước 4. (4) Quên mật khẩu chỉ gửi mã cho tài khoản `ACTIVE` (tài khoản đang khóa vẫn là `ACTIVE`); spec không nói về `PENDING`, `DISABLED`, nên hai loại này không nhận mã và vẫn nhận cùng phản hồi. (5) Lỗi nghiệp vụ dùng `@Transactional(noRollbackFor = AppException.class)` để số lần sai vẫn được lưu khi request trả lỗi. (6) `GET auth/csrf` trả token gốc (cùng giá trị cookie `XSRF-TOKEN`), lấy từ `DeferredCsrfToken`, vì token trong body được che (xor) sẽ không khớp khi gửi qua header. (7) Bước 4 sửa thêm mã sản phẩm, ghi ở TEST.md "Ghi chú chạy bước 4": bỏ `@Email` ở bốn DTO tra cứu (T22, T74); `citext` cho `LoginIdentifier` và `stringtype=unspecified` ở URL JDBC; `@Order(HIGHEST_PRECEDENCE)` cho `GlobalExceptionHandler` (file ngoài danh sách PLAN) để lỗi validation trả `ApiResponse`. (3) đã xử lý: `SchemaMigrationTest` kiểm phiên bản `17`. Database dev `unipass` của máy đang lệch checksum V14 từ trước UNI-13 (Flyway không cho khởi động); không thuộc task này, cần `flyway repair` hoặc tạo lại database.
