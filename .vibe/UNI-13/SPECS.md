# Spec: UNI-13 — Backend đăng nhập (srs-01) và migration bổ sung

Status: `APPROVED` («Approve 1», 19/10/2026) cho phần đăng nhập; §4.4 Swagger `DRAFT`
Database: `docs/database/01-iam-rbac.md`, `docs/database/02-organization-network.md` (§4.1 `tblOrganization`), `docs/database/03-passenger-identity-entitlement.md` (liên kết `tblPassenger.UserAccountId`)
P0: yes — các bảng đăng nhập và `tblMfaFactor` nằm trong `docs/database/00-danh-gia-va-pham-vi.md` §3.

Phạm vi (Q-A1, trả lời 19/10/2026): «Chỉ tập trung vào update database + implement backend cho module login».

## 1. Behavior

Mỗi câu có nguồn là tài liệu, câu trả lời ở §4, hoặc đề xuất `P..` ở §4.1 (chưa có hiệu lực cho đến khi anh xác nhận).

### 1.1 Migration `V14` (SQL, không chứa bí mật)

- B1. Thêm bảng `tblMfaFactor`: `MfaFactorId` (uuid, PK), `UserAccountId` (uuid, NN, FK, IX), `FactorType` (`TOTP`, `SMS_OTP`, `EMAIL_OTP`), `SecretEnc` (bytea, NULL), `Destination` (varchar(150), NULL), `OtpHash` (varchar(255), NULL), `OtpExpiresAt` (timestamptz, NULL), `OtpFailedCount` (smallint, NN), `IsVerified` (bool, NN), cùng các cột audit như mọi bảng P0. Nguồn: `01-iam-rbac.md` §4.5, srs-01 §3.1.
- B2. `CK (OtpHash IS NULL OR OtpExpiresAt IS NOT NULL)`. Nguồn: `01-iam-rbac.md` §4.5.
- B3. FK `tblMfaFactor.UserAccountId → tblUserAccount` `ON DELETE CASCADE`. Nguồn: `01-iam-rbac.md` §5.
- B4. `UX (UserAccountId, FactorType)` trên `tblMfaFactor`. Nguồn: P16.
- B5. Ràng buộc `CK_tblUserAccount_UserType_Status`. Nguồn: P17.
- B6. Seed tài khoản `SYSTEM`, `UserAccountId = 00000000-0000-7000-8000-000000000001`. Nguồn: `01-iam-rbac.md` §3, UP-IAM-06. Các cột khác: P5.
- B7. Seed 5 tổ chức. Nguồn: srs-01 §3.3, Q12, `02-organization-network.md` §4.1. Mã và tên: P2.
- B8. Seed 10 vai trò ở `01-iam-rbac.md` §7. `OPERATOR_STAFF`, `OPERATOR_ACCOUNTANT` là `ORGANIZATION`, còn lại `GLOBAL`. Nguồn: srs-01 §3.3, UP-IAM-15.
- B9. Seed quyền và `tblRolePermission` theo `01-iam-rbac.md` §7, cộng phần bổ sung P6. Nguồn: UP-IAM-15, Q-A7.
- B10. Migration và mã nguồn không chứa mật khẩu hay bản băm. Nguồn: UP-IAM-17.

### 1.2 Seed tài khoản nhân viên (Java, chạy sau Flyway)

- B11. Seed 11 tài khoản `STAFF` theo srs-01 §3.3. `SUPPORT_AGENT` và `AUDITOR` thuộc Trung tâm QL&ĐH. Mỗi tài khoản có một `tblStaff`, một `tblMfaFactor` `EMAIL_OTP`, và vai trò của mình. Nguồn: srs-01 §3.3, Q-A3, Q-A16. Định danh và tên: P3, ghi cố định trong code (Q-A18).
- B12. Mật khẩu ban đầu đọc từ `.env`, băm BCrypt. Nguồn: UP-IAM-17, Q28, Q-A5. Tên biến và cách chạy: P4.
- B13. `StaffId = UserAccountId`, nhân viên thuộc đúng một tổ chức. Nguồn: UP-IAM-03.
- B14. Gán vai trò `ORGANIZATION` thì `tblUserRole.OrganizationId` = `tblStaff.OrganizationId`, khác thì từ chối. Nguồn: UP-IAM-05, Q34.
- B15. Từ chối gán `CLEARING_APPROVER` cho người đang giữ `CLEARING_OPERATOR` và ngược lại. Nguồn: UP-IAM-08.
- B16. Không API công khai nào tạo tài khoản `STAFF` hay gán vai trò nhân viên. Nguồn: UP-IAM-17.

### 1.3 Đăng nhập hai bước: mật khẩu, rồi OTP qua mail

- B17. Bước 1: mật khẩu không khớp bản băm BCrypt thì từ chối. Nguồn: UP-IAM-02.
- B18. Sai mật khẩu 5 lần liên tiếp → `LockedUntil` = lúc khóa + 15 phút. Đang khóa thì từ chối, kể cả khi mật khẩu đúng. Hết giờ tự mở và đếm lại từ 0. Đăng nhập đúng → `FailedLoginCount = 0`. Nguồn: UP-IAM-12, Q-A9. `Status` khi khóa: P7.
- B19. Thông báo lỗi nói rõ lý do và thời điểm hết khóa. Nguồn: Q-A19. Mã lỗi: P18.
- B20. Tài khoản `PENDING` hoặc `DISABLED` bị từ chối. Nguồn: srs-01 §4 (UP-IAM-18), P5.
- B21. Nhân viên: mật khẩu đúng → gửi OTP về mail của tài khoản, nhập đúng OTP thì mới cấp token. Hành khách: mật khẩu đúng là cấp token, không OTP khi đăng nhập. Nguồn: Q-A13.2, N4.
- B22. Chỉ cấp access token JWT HS256 (`NimbusJwtEncoder`, `NimbusJwtDecoder`). Khóa và thời hạn (15 phút) đọc từ `.env`, code không có giá trị mặc định, thiếu biến thì không khởi động. Không refresh token. Nguồn: UP-IAM-14, Q24, Q31, Q-A14.
- B23. JWT chứa `sub`, danh sách `RoleCode`, `OrganizationId` (nhân viên), không chứa permission. Nguồn: `01-iam-rbac.md` §6 bước 1.
- B24. Mỗi tài khoản chỉ có một phiên. Đăng nhập ở thiết bị mới thì token ở thiết bị cũ hết hiệu lực, và lần gọi kế tiếp của thiết bị cũ nhận thông báo đã đăng nhập ở nơi khác. Nguồn: Q-A20. Cách làm: P19.
- B25. Đăng xuất xóa token ở client. Nguồn: UP-IAM-14, Q25.

### 1.4 OTP dùng chung (đăng nhập, quên mật khẩu, đăng ký)

- B26. Mã ngẫu nhiên 6 chữ số, chỉ lưu bản băm ở `tblMfaFactor.OtpHash`, hạn 3 phút, dùng một lần, sai 5 lần thì hủy. Nguồn: UP-IAM-13, Q23.
- B27. Xử lý OTP nằm trong một thành phần riêng để sau này dễ đổi. Nguồn: Q-A10. Thiết kế: P9.
- B28. Domain chỉ biết cổng `OtpSender`. Dự án chỉ làm adapter mail (`JavaMailSender`); ở dev mọi OTP, kể cả OTP của yếu tố `SMS_OTP`, về hộp mail dev trong `.env`. Adapter SMS thật chưa làm trong dự án. Nguồn: UP-IAM-16, Q26, Q-A16, Q-A16.2.

### 1.5 Quên mật khẩu

- B29. Nhập đúng OTP → đặt mật khẩu mới, xóa mã, mở khóa, `FailedLoginCount = 0`. Nhập đúng sau 3 phút, sai 5 lần, hoặc dùng lại mã → từ chối. Nguồn: UP-IAM-13, srs-01 §4. Hình dạng luồng: P10.
- B30. Mật khẩu mới theo quy tắc ở Q-A12. Nguồn: Q-A12, N2.

### 1.6 Hành khách tự đăng ký

- B31. Điền thông tin → OTP gửi qua mail → nhập OTP → tạo thành công. Nguồn: Q-A13.
- B32. Thông tin điền gồm số điện thoại, email và mật khẩu. Không tạo `tblPassenger`; hồ sơ hành khách gắn với tài khoản sau, theo srs-03 UP-PAX-02. Nguồn: N8, N14, UP-IAM-18. Cách lưu: P22.
- B33a. Trước khi nhập OTP, tài khoản `PASSENGER` ở `PENDING`. Nhập đúng → `ACTIVE`, gán `PASSENGER` với `GrantedBy` = `SYSTEM`. Đăng ký không tạo `STAFF`. Nguồn: UP-IAM-18.
- B33b. Hồ sơ gắn với nhiều nhất một tài khoản (`UX_tblPassenger_UserAccount` đã có). Nguồn: srs-03 UP-PAX-02.

### 1.7 `AuthZ`

- B33. Chỉ cho gọi chức năng khi vai trò có quyền tương ứng. Nguồn: UP-IAM-04.
- B34. Vai trò `OWN_ORGANIZATION` lọc theo `tblStaff.OrganizationId`. Nguồn: UP-IAM-05, Q34.
- B35. Chỉ tính vai trò có `ValidFrom ≤ now` và `ValidTo` trống hoặc sau `now`. Nguồn: UP-IAM-09.
- B36. Trả lời: người đang đăng nhập, có quyền không, phạm vi tổ chức. Nguồn: `docs/specs/architecture/03-giao-dien-module.md` §2. Đọc từ DB mỗi lần gọi: P20.

### 1.8 Chỗ lệch so với srs-01 do câu trả lời ngày 19/10/2026

| Mục srs-01 | srs-01 đang ghi | Câu trả lời mới | Cần sửa tài liệu |
|---|---|---|---|
| §1.4, §3.1 | `tblMfaFactor` chỉ cho OTP quên mật khẩu và đăng ký; không ép MFA | Nhân viên cần OTP khi đăng nhập; hành khách chỉ dùng OTP khi đăng ký và quên mật khẩu (Q-A13.2, N4) | srs-01 §1.4, §3.1; `01-iam-rbac.md` §4.5 (N6) |
| UP-IAM-18 | Đăng ký nhập số điện thoại; hồ sơ gắn theo srs-03 | Điền cả số điện thoại và email (N8); OTP gửi về email; không tạo `tblPassenger` (N14) | srs-01 UP-IAM-18 (N6) |
| UP-IAM-18, UP-IAM-16 | Đăng ký bằng số điện thoại; OTP gửi qua `OtpSender` | Vẫn đăng ký bằng số điện thoại, nhưng OTP qua SMS chưa phát triển trong dự án (Q-A16.2); OTP đi qua adapter mail về hộp mail dev | Ghi rõ «adapter SMS ngoài phạm vi dự án» ở srs-01 UP-IAM-16 (N6) |
| UP-IAM-14, Q25 | Máy chủ không thu hồi token | Đăng nhập nơi khác thì phiên cũ hết hiệu lực (Q-A20) | srs-01 UP-IAM-14 (N6) |
| §3.3, Q36 | `SUPPORT_AGENT`, `AUDITOR` dưới Sở Tài chính | Tạm ở Trung tâm QL&ĐH (Q-A3) | srs-01 §3.3, Q36 (N6) |
| — | Không có quy tắc mật khẩu | Q-A12 | srs-01 (N6) |

## 2. Out of scope

- UP-IAM-07 token thiết bị và Q35 (P1). UP-IAM-10, UP-IAM-11 kiểm duyệt bù trừ và sao kê: làm cùng API bù trừ. Nguồn: Q-A1.
- Ép MFA theo `IsSensitive`, refresh token, `tblRefreshToken`, `tblServiceClient`, `tblRoleConflict`, mTLS. Nguồn: srs-01 §1.4, §5.2.
- Adapter gửi SMS thật. Đăng ký bằng số điện thoại vẫn có. Nguồn: Q-A16, Q-A16.2.
- Màn hình Next.js. Nguồn: Q-A1.
- Tạo `tblPassenger`, `tblPassengerIdentity` khi đăng ký. Nguồn: N14.
- Thêm bảng hoặc cột ngoài `tblMfaFactor` đã có trong tài liệu. Nguồn: Q-A8.
- Thời gian trả lời `POST /auth/password-resets` khác nhau khi tài khoản có thật (gửi mail đồng bộ). Nguồn: Q-A55.
- Giới hạn số lần gọi theo IP và định danh; các đường dò tài khoản do spec đã duyệt (`remainingAttempts` P18, 423 Q-A19, 409 `IDENTIFIER_TAKEN`). Nguồn: Q-A59.
- Unique cho `tblPassenger.Email` / `PhoneHash` (bảng của Tuấn Anh). Nguồn: Q-A57.

## 3. Data

| Bảng | Đọc / ghi | Migration hiện có | Việc của UNI-13 |
|---|---|---|---|
| `tblUserAccount` | Ghi | `V02__iam.sql` | Seed `SYSTEM`; đăng nhập, khóa, `LastLoginAt` cho một phiên, đăng ký |
| `tblRole`, `tblPermission`, `tblRolePermission` | Ghi (seed), đọc | `V02__iam.sql` | Seed |
| `tblStaff`, `tblUserRole` | Ghi, đọc | `V04__staff.sql` | Seed nhân viên, gán vai trò, `AuthZ` |
| `tblOrganization` | Ghi (seed) | `V03__network.sql` | 5 tổ chức |
| `tblMfaFactor` | Ghi | Chưa có | Tạo trong `V14` |

`SchemaMigrationTest` đang khẳng định phiên bản cuối là `13`; bước 4 sửa thành `14`.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q-A1 | Lời giao; srs-01 §3 | UNI-13 gồm những yêu cầu nào? | Chỉ tập trung vào update database + implement backend cho module login |
| Q-A2 | srs-01 UP-IAM-07, Q35 | Lưu bản băm token thiết bị ở đâu, `V14` có tạo `tblDeviceCredential` không? | (để trống — xem P1, N1) |
| Q-A3 | srs-01 §3.3, Q36 | `SUPPORT_AGENT`, `AUDITOR` thuộc tổ chức nào? | ghi tạm ở Trung tâm QL&DH |
| Q-A4 | srs-01 §3.3; `02-organization-network.md` §4.1 | Mã, tên và thuộc tính của 5 tổ chức | Mã tên thì lấy theo tên tổ chức ở docs / phân tích các nguồn xem tên tổ chức họ để như nào, tên account thì để tên theo vai trò chứ không để tên linh tinh (→ P2, P3) |
| Q-A5 | UP-IAM-17, Q28 | Cách seed và nguồn mật khẩu | mật khẩu seed đọc từ .env default là Password@123 (→ P4, N7) |
| Q-A6 | `01-iam-rbac.md` §3 | Các cột của tài khoản `SYSTEM` | Đề xuất (→ P5) |
| Q-A7 | `01-iam-rbac.md` §7 | Quyền của `SYS_ADMIN`, `FINANCE_VIEWER`, `IsSensitive`, tách mã | Bổ sung (→ P6) |
| Q-A8 | UP-IAM-12; `01-iam-rbac.md` §4.1 | Có đổi `Status` sang `LOCKED` khi khóa không? | Đề xuất không làm thêm bảng / cột ở database nữa (→ P7) |
| Q-A9 | UP-IAM-12 | Hết khóa rồi sai một lần: khóa ngay hay đếm lại? | Đếm lại từ 0 |
| Q-A10 | UP-IAM-13 | Băm OTP bằng gì? | OPT được gen random sau đó gửi đến user để verify / xây dựng hàm xử lý OTP riêng để sau này dễ dàng thay đổi / chỉnh sửa liên quan (→ P9) |
| Q-A11 | UP-IAM-13 | Hình dạng luồng quên mật khẩu | Đề xuất tối ưu (→ P10) |
| Q-A12 | srs-01 | Quy tắc mật khẩu, `MustChangePassword` | Quy tắc là trên 8 kí tự có kí tự hoa và kí tự đặc biệt, chữ cái + số (→ P11, N2) |
| Q-A13 | UP-IAM-18 | Luồng đăng ký hành khách | Thứ tự đăng kí là: điền thông tin cần thiết + xác nhận otp qua mail gửi về mail dev => nhập otp => tạo thành công (→ P12, N3) |
| Q-A13.2 | srs-01 §1.4 | (anh thêm) | Khi login cũng cần otp để verify trước khi đăng nhập vào hệ thống. Luồng: điền thông tin => nhập otp => đăng nhập (→ P13, N4) |
| Q-A14 | UP-IAM-14 | HS256 hay RS256, tên biến `.env` | HS256 (→ P14) |
| Q-A15 | `01-iam-rbac.md` §3 | Sinh UUIDv7 | Đề xuât sao cho tối ưu nhất (→ P15) |
| Q-A16 | `01-iam-rbac.md` §4.5 | Ràng buộc và kênh gửi của `tblMfaFactor` | Gửi về mail (trong phạm vi đồ án chỉ xác thực otp qua mail không dùng sms) (→ P16) |
| Q-A16.2 | UP-IAM-18 | (anh làm rõ ngày 19/10/2026) | Vẫn có đăng kí bằng sms nhưng chức năng otp qua sms thì chưa phát triển trong phạm vi dự án này |
| Q-A17 | `01-iam-rbac.md` §4.1 | Điều kiện `CK_UserType_Status` | Đề xuất cho tôi (→ P17) |
| Q-A18 | srs-01 §3.3 | Dữ liệu tài khoản seed ở đâu | Ghi cố định trong code |
| Q-A19 | srs-01 §4 | Thông báo lỗi đăng nhập | Nếu đăng nhập sai nhiều lần in rõ lý do + thời gian khóa (in rõ) (→ P18) |
| Q-A20 | `01-iam-rbac.md` §4.2 | `tblStaff.IsActive = false` có chặn đăng nhập không? | Không chặn đăng nhập nếu thiết bị khác login thì tự logout ở thiết bị đang login + thông báo (→ P19, N5) |
| Q-A21 | `01-iam-rbac.md` §6 | Cache quyền | Đề xuất sao cho tối ưu nhất (→ P20) |
| Q-A22 | Orchestrator | Gói Java | Code theo template backend đã dựng (→ P21) |

### 4.1 Đề xuất chờ anh xác nhận

| Id | Cho câu | Đề xuất | Xác nhận |
|---|---|---|---|
| P1 | Q-A2 | UP-IAM-07 ngoài UNI-13 vì Q-A1 chỉ gồm đăng nhập. `V14` không tạo `tblDeviceCredential` | |
| P2 | Q-A4 | `FMC` — Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội (`CLEARING_CENTER`); `SXD_HN` — Sở Xây dựng thành phố Hà Nội (`REGULATOR`); `STC_HN` — Sở Tài chính thành phố Hà Nội (`FINANCE_AUTHORITY`); `TRANSERCO` — Tổng Công ty Vận tải Hà Nội (`BUS_OPERATOR`); `HANOI_METRO` — Công ty TNHH Một thành viên Đường sắt Hà Nội (`METRO_OPERATOR`). `IsSettlementParty` = true chỉ cho Transerco và Metro (02 §4.1: «chỉ các nhà vận hành»). `TaxCode`, `ParentOrganizationId` để NULL. Tên Trung tâm và Sở Xây dựng lấy từ trang Sở Xây dựng Hà Nội; tên pháp lý của công ty metro chưa tìm được văn bản gốc, chỉ có tên tiếng Anh «Hanoi Metro One Member Limited Company» (VOV) | |
| P3 | Q-A4, Q-A18 | Định danh đăng nhập là email theo vai trò và tổ chức, tên miền dự trữ `.test` (RFC 2606) để không trùng hộp thư thật: `sysadmin.fmc@unipass.test`, `clearing.operator.fmc@`, `clearing.approver.fmc@`, `support.agent.fmc@`, `auditor.fmc@`, `regulator.approver.sxd@`, `finance.viewer.stc@`, `accountant.transerco@`, `staff.transerco@`, `accountant.metro@`, `staff.metro@` (cùng đuôi `unipass.test`). `StaffCode` dạng `FMC-SYSADMIN`, `TRANSERCO-ACCOUNTANT`… `FullName` = tên chủ thể ở 01 §7 + tổ chức, vd «Quản trị hệ thống – Trung tâm QL&ĐH». `JobTitle` = tên vai trò | |
| P4 | Q-A5 | `V14` (SQL) seed `SYSTEM`, tổ chức, vai trò, quyền. Tài khoản nhân viên seed bằng một bean khởi động chạy sau Flyway, chỉ thêm khi `LoginIdentifier` chưa có, không ghi đè mật khẩu đã đổi. Một biến `SEED_STAFF_PASSWORD`; `.env.example` ghi `Password@123`; code không có giá trị mặc định (UP-IAM-17), thiếu biến thì không khởi động | |
| P5 | Q-A6 | `SYSTEM`: `UserType = SERVICE`, `LoginIdentifier = system`, `Status = DISABLED`, `PasswordHash` NULL, `CreatedBy = UpdatedBy` = chính nó. Không đăng nhập được | |
| P6 | Q-A7 | `SYS_ADMIN`: chỉ `USER_ROLE:ASSIGN` (`IsSensitive = true`, tài khoản đặc quyền theo QĐ 3680 Điều 12.4). `FINANCE_VIEWER`: thêm quyền `SUBSIDY:READ` và `SETTLEMENT:READ` (sao kê có dòng trợ giá, 08 §4.10). `IsSensitive = true` cho `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE`, `USER_ROLE:ASSIGN`. `ResourceCode`, `ActionCode` tách theo dấu `:` | |
| P7 | Q-A8 | Khóa tạm giữ `Status = ACTIVE`, chỉ dùng `LockedUntil > now`. `LOCKED` không dùng trong P0. Không thêm bảng hay cột | |
| P8 | Q-A9 | Lúc khóa đặt `FailedLoginCount = 0` và `LockedUntil`, nên khi hết khóa thì đếm lại từ 0 | |
| P9 | Q-A10 | Thành phần `OtpService` trong domain: sinh mã bằng `SecureRandom`, băm, kiểm hạn 3 phút, đếm sai 5 lần. Băm qua cổng `OtpHasher`, P0 dùng HMAC-SHA256 của JDK với khóa `OTP_HASH_SECRET` trong `.env` (mã 6 số chỉ có 10⁶ giá trị, băm không khóa thì lộ DB là dò ra ngay). Đầu vào băm = mục đích (`LOGIN`, `PASSWORD_RESET`, `REGISTER`) + `MfaFactorId` + mã, nên mã đăng nhập không dùng để đặt lại mật khẩu được, mà không cần thêm cột. Mã mới ghi đè mã cũ | |
| P10 | Q-A11 | Đường dẫn dưới tiền tố `/auth`: `POST /auth/login` (định danh + mật khẩu → gửi OTP); `POST /auth/login/verify` (định danh + OTP → token); `POST /auth/password/forgot` (định danh → luôn trả cùng một câu, kể cả khi không có tài khoản); `POST /auth/password/reset` (định danh + OTP + mật khẩu mới, một lần gọi); `POST /auth/register`; `POST /auth/register/verify`; `GET /auth/me`. Xin lại mã = gọi lại bước đầu; chờ 60 giây giữa hai lần xin, tính từ `OtpExpiresAt − 3 phút` nên không cần cột mới | |
| P11 | Q-A12 | Mật khẩu hợp lệ: ít nhất 8 ký tự, có chữ hoa, chữ thường, chữ số, ký tự đặc biệt. `Password@123` hợp lệ. Tài khoản seed `MustChangePassword = false`, không làm chức năng đổi mật khẩu khi đã đăng nhập (đổi bằng quên mật khẩu) | |
| P12 | Q-A13, Q-A16.2 | Đăng ký: số điện thoại hoặc email (xem N8) + mật khẩu (+ nhập lại mật khẩu). Số điện thoại: nhận `0…` hoặc `+84…`, chuẩn hóa về E.164 `+84…` rồi làm `LoginIdentifier`; tạo `tblMfaFactor` `SMS_OTP`, `Destination` = số đó. Email: `LoginIdentifier` = email, `tblMfaFactor` `EMAIL_OTP`. Cả hai loại OTP đều đi qua adapter mail về hộp mail dev. Định danh đang `PENDING` đăng ký lại → thay mật khẩu, gửi mã mới. Đã `ACTIVE` → từ chối. Không tạo `tblPassenger` (module hành khách làm sau, theo UP-PAX-02) | |
| P13 | Q-A13.2 | OTP khi đăng nhập áp dụng cho mọi tài khoản đăng nhập được (nhân viên và hành khách). Nhập sai OTP không tính vào 5 lần sai mật khẩu; sai OTP 5 lần thì hủy mã, phải nhập lại mật khẩu | |
| P14 | Q-A14 | Biến `.env`: `JWT_SECRET` (base64, ≥ 32 byte), `JWT_ACCESS_TOKEN_TTL_MINUTES=15`, `OTP_HASH_SECRET`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `OTP_DEV_MAILBOX`, `SEED_STAFF_PASSWORD`. Decoder chỉ nhận `HS256` | |
| P15 | Q-A15 | Tự viết lớp `UuidV7` nhỏ trong gói `shared` theo RFC 9562 (48 bit mili giây + `SecureRandom`), không thêm thư viện. Có unit test cho bit version/variant và thứ tự thời gian | |
| P16 | Q-A16, Q-A16.2 | `UX (UserAccountId, FactorType)`. Nhân viên có dòng `EMAIL_OTP`; hành khách có `SMS_OTP` hoặc `EMAIL_OTP` tùy định danh đăng ký. `Destination` giữ địa chỉ thật; adapter mail ở dev gửi mọi mã (cả `SMS_OTP`) tới `OTP_DEV_MAILBOX`, tiêu đề ghi rõ `Destination` gốc để nhóm biết mã của ai. Chọn adapter theo `FactorType` qua cấu hình; P0 chỉ có adapter mail | |
| P17 | Q-A17 | `CK_tblUserAccount_UserType_Status`: chỉ `PASSENGER` mới được ở `PENDING` (nhân viên do seed nên `ACTIVE`; `SYSTEM` là `DISABLED`). Viết `check (Status <> 'PENDING' or UserType = 'PASSENGER')` | |
| P18 | Q-A19 | Lỗi theo `ProblemDetail`. Sai mật khẩu → 401, kèm số lần còn lại trước khi khóa. Lần sai thứ 5 và mọi lần gọi khi đang khóa → 423, nói rõ «khóa do nhập sai mật khẩu 5 lần liên tiếp» kèm `lockedUntil` (giờ Việt Nam). `PENDING` → 403 «chưa xác minh email». `DISABLED` → 403. Định danh không tồn tại → 401 như sai mật khẩu nhưng không có số lần còn lại. OTP sai → 400 kèm số lần còn lại; mã hết hạn hoặc đã hủy → 400 | |
| P19 | Q-A20 | Một phiên mỗi tài khoản, không thêm cột: lúc cấp token ghi `LastLoginAt` và đưa cùng giá trị vào claim `login_at`. Mỗi request so claim với `LastLoginAt` trong DB; khác nhau → 401 mã `SESSION_REPLACED`, thông báo «Tài khoản đã đăng nhập ở thiết bị khác». Thiết bị cũ chỉ biết khi gọi request kế tiếp (không có đẩy thông báo tức thời). Điều này thay một phần Q25: máy chủ có làm token cũ mất hiệu lực | |
| P20 | Q-A21 | Không cache, không Redis. Mỗi request một truy vấn đọc tài khoản (`Status`, `LastLoginAt`), vai trò còn hiệu lực, quyền và `tblStaff.OrganizationId`. Đủ cho quy mô demo, đổi quyền có hiệu lực ngay | |
| P21 | Q-A22 | Đặt trong module `clearing` (module Chia, srs-01 thuộc module này) theo khuôn hexagonal đã dựng: `domain` (model, service, error), `application` (port, usecase), `adapter` (persistence, web), `config`. `AuthZ` công bố trong gói `api` của `clearing` để `collect` và `measure` gọi | |

### 4.2 Câu hỏi vòng 2

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| N1 | Q-A1, Q-A2 | Q-A2 còn trống. Anh đồng ý P1 (token thiết bị ngoài UNI-13) không? | Đề xuất cho tôi (→ giữ P1, đã duyệt cùng P1–P21) |
| N2 | Q-A12 | «Trên 8 kí tự» là tối thiểu 8 hay tối thiểu 9? Có bắt buộc chữ thường không? | Mật khẩu tối thiểu 8 kí tự có chữ thương + hoa + kí tự đặc biệt + số |
| N3 | Q-A13 | «Thông tin cần thiết» khi đăng ký gồm những trường nào? | Đăng kí gồm đầy đủ các thông tin của Passeder |
| N4 | Q-A13.2 | OTP khi đăng nhập áp dụng cho cả nhân viên và hành khách (P13)? | OTP đăng nhập dùng cho nhân viên, hành khách chỉ dùng otp khi verify đăng kí + khi quên password |
| N5 | Q-A20 | Nhân viên có `tblStaff.IsActive = false` thì có chặn đăng nhập không? | Không |
| N6 | §1.8 | Ở bước 3 mình có được sửa srs-01 và `01-iam-rbac.md` theo bảng §1.8 không? | SỬa cho tôi |
| N7 | UP-IAM-17 | `Password@123` chỉ nằm trong `.env` và `.env.example`, code không có giá trị mặc định? | nằm trong cả 2. Code seed đọc từ đây ra |
| N8 | Q-A16.2, UP-IAM-18 | Hành khách đăng ký bằng số điện thoại thôi, hay chọn được số điện thoại hoặc email? | Điền thông tin có cả sdt + mail |

| N14 | N3, N9–N13 | (anh trả lời vòng 3, 19/10/2026) | Không tạo tblPassenger làm như ban đầu specs mô tả |

Xác nhận P1–P21: «P1-P21 approve» (19/10/2026). P12 giữ ý «không tạo `tblPassenger`» (N14 thay N3). P13 bị N4 thu hẹp: OTP đăng nhập chỉ cho nhân viên. P12 về loại định danh được P22 thay.

| Id | Cho câu | Hệ quả rút ra (không chọn thêm gì ngoài câu trả lời) | Xác nhận |
|---|---|---|---|
| P22 | N8, N14, UP-IAM-18, Q-A16 | Đăng ký nhập số điện thoại + email + mật khẩu. `LoginIdentifier` = số điện thoại chuẩn hóa E.164 (UP-IAM-18 «nhập số điện thoại»); hành khách đăng nhập bằng số điện thoại. Hai dòng `tblMfaFactor`: `SMS_OTP` với `Destination` = số điện thoại (đúng UP-IAM-18, chưa dùng vì chưa có adapter SMS), và `EMAIL_OTP` với `Destination` = email — nơi duy nhất lưu email khi không có `tblPassenger`. OTP đăng ký và quên mật khẩu gửi qua `EMAIL_OTP` (Q-A16), ở dev về hộp mail dev. Nhập đúng OTP đăng ký → `EMAIL_OTP.IsVerified = true`, tài khoản `ACTIVE` | «Approve», rồi «Approve 1» (19/10/2026) |

### 4.2b Câu hỏi mở ở bước 2

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A23 | P12, P22; `01-iam-rbac.md` §4.1 (E.164) | P12 nhận `0…` hoặc `+84…` nhưng không nói độ dài. Sau tiền tố có bao nhiêu chữ số? | 9 chữ số (số di động 10 số tính cả số 0, sau đợt chuyển 11 → 10 số theo QĐ 798/QĐ-BTTTT năm 2018) | số điện thoại validate theo form số việt nam (19/10/2026, cùng «approve 3»). Áp dụng: `0` hoặc `+84`, rồi đầu số di động `3`, `5`, `7`, `8`, `9`, rồi 8 chữ số (đầu số 03/05/07/08/09 sau QĐ 798/QĐ-BTTTT) |

### 4.3 Câu hỏi vòng 3 (do N3, N8) — không còn áp dụng sau N14

N9–N13 hỏi cách lưu hồ sơ `tblPassenger`. N14 bỏ việc tạo hồ sơ, nên cả năm câu không còn áp dụng.

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| N9 | `03-passenger-identity-entitlement.md` §4.1, §6.4; srs-03 UP-PAX-07 | Số điện thoại lưu ở `tblPassenger.PhoneNumberEnc` (mã hóa cột) và `PhoneHash` (HMAC của số E.164). Tài liệu không nói thuật toán và khóa. Dùng gì? | AES-256-GCM và HMAC-SHA256 có sẵn trong JDK, không thêm thư viện. Khóa `PII_ENCRYPTION_KEY`, `PII_HASH_KEY` trong `.env`. Đặt trong gói `shared` để module hành khách dùng lại | Không còn áp dụng (N14) |
| N10 | `01-iam-rbac.md` §4.1 (một cột `LoginIdentifier`, UX); Q-A8 | Có cả số điện thoại và email, nhưng chỉ có một `LoginIdentifier`. Hành khách đăng nhập bằng gì? | `LoginIdentifier` = số điện thoại E.164 (đúng UP-IAM-18). Email lưu ở `tblPassenger.Email` và `tblMfaFactor.Destination`, chỉ để nhận OTP. Đăng nhập bằng số điện thoại | Không còn áp dụng (N14); xem P22 |
| N11 | Q-A16, N4; `03` §4.1 `VerificationLevel` | OTP đăng ký và quên mật khẩu gửi về email (yếu tố `EMAIL_OTP`). Số điện thoại vì thế chưa được xác minh. Sau khi nhập đúng OTP đăng ký, `VerificationLevel` là gì? | `NONE`, vì chỉ email được xác minh và `03` §4.1 không có mức cho email. Hệ quả: theo bảng `03` §4.1, nạp ví trên app cần `PHONE_OTP` — module ví sẽ chặn. Nếu anh muốn demo nạp ví ngay sau đăng ký thì chọn `PHONE_OTP` và ghi rõ là lệch có chủ ý | Không còn áp dụng (N14) |
| N12 | `V05__passenger.sql` (`Status` chỉ có `ACTIVE`, `SUSPENDED`, `CLOSED`) | Tạo `tblPassenger` lúc nào? | Tạo cùng tài khoản `PENDING` ở bước điền thông tin, `Status = ACTIVE` (tài khoản `PENDING` nên chưa đăng nhập được). Đăng ký lại khi còn `PENDING` thì cập nhật hồ sơ và gửi mã mới. Số điện thoại hoặc email đã thuộc tài khoản `ACTIVE` thì từ chối | Không còn áp dụng (N14) |
| N13 | srs-03 (thư mục `bao`), `docs/specs/architecture/03-giao-dien-module.md` | `tblPassenger` thuộc module hành khách của Bảo. UNI-13 ghi thẳng vào bảng này được không, hay cần Bảo đồng ý? Trường bắt buộc khi đăng ký là gì? Có kèm CCCD (`tblPassengerIdentity`) không? | Ghi thẳng, báo Bảo. Bắt buộc: `FullName`, số điện thoại, email, mật khẩu. Tùy chọn: `DateOfBirth`, `Gender` (`MALE`, `FEMALE`, `OTHER`). `PreferredLanguage` mặc định `vi` (nhận `vi`, `en`, `id` như i18n của frontend). Không kèm CCCD | Không còn áp dụng (N14) |

### 4.4 Bổ sung ngày 19/10/2026: Swagger (gộp vào UNI-13)

Lời giao: «viết swagger + bổ sung value cho các env cho tôi», rồi «Gộp vào UNI-13». Vì đổi phạm vi, task quay lại bước 1 cho phần này (orchestrator: đổi spec thì cập nhật bước hiện tại và hỏi lại). Phần đăng nhập đã qua bước 4 (97/97) giữ nguyên.

Hành vi dự kiến (chưa có hiệu lực cho đến khi Q-A24..Q-A26 có câu trả lời):

- B37. Có trang tài liệu API tự sinh từ controller (OpenAPI 3) và giao diện Swagger UI để gọi thử. Nguồn: lời giao 19/10/2026.
- B38. Trang có nút Authorize nhận Bearer token, để gọi được các API cần đăng nhập như `GET /auth/me`. Nguồn: lời giao, UP-IAM-14.

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A24 | `docs/agent/orchestrator.md` (bảng đã duyệt); https://springdoc.org/v2/ (bảng tương thích: Spring Boot 3.4.x ↔ springdoc-openapi 2.7.x–2.8.x) | Thư viện `org.springdoc:springdoc-openapi-starter-webmvc-ui` chưa có trong danh sách đã duyệt. Anh duyệt thêm không, bản nào? | Duyệt bản 2.8.x mới nhất tương thích Boot 3.4, ghi vào bảng đã duyệt của orchestrator | ok |
| Q-A25 | `SecurityConfig` (mọi đường dẫn ngoài `/auth/**` và health cần token) | Trang `/swagger-ui.html` và `/v3/api-docs` mở cho ai, lúc nào? | Mở không cần token, nhưng chỉ khi `.env` có `SWAGGER_ENABLED=true`; `false` thì cả hai trang tắt hẳn (404). `.env.example` ghi `true` cho dev | ok |
| Q-A26 | `.cursor/skills/unipass-spring-boot/SKILL.md` («Left out: … OpenAPI code generation») | Chỉ sinh tài liệu từ code đang có (không sinh code từ file OpenAPI). Có cần chú thích tiếng Việt cho từng endpoint, mã lỗi và ví dụ body không? | Có: tiêu đề và mô tả ngắn tiếng Việt cho 7 endpoint, liệt kê mã lỗi theo P18, không sinh code | mô tả bằng tiếng anh |

«approve 1» cho §4.4 ngày 19/10/2026.

### 4.5 Bổ sung ngày 19/10/2026: `.env.example` chạy demo ngay

Lời giao: «.env.example thì điền các giá trị để demo khi người khác pull code về cp .env.example .env là chạy được để demo ngay không cần phải điền value nữa».

- B39. `.env.example` có đủ giá trị demo cho mọi biến, để `cp .env.example .env` rồi `docker compose up` là chạy được. Nguồn: lời giao trên.
- B40. Các khóa trong `.env.example` là khóa demo công khai, và file ghi rõ «chỉ dùng demo, đổi khi triển khai thật». (20/10/2026, anh chọn «T50 chọn b»: bỏ yêu cầu «khác khóa trong `.env` hiện tại», vì đó là trạng thái máy, không phải của mã.) Nguồn: P14 (khóa ≥ 32 byte), rule `unipass-backend` (Secrets).

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A27 | srs-01 UP-IAM-16, UP-IAM-20; SPECS Q26 (không dùng Mailpit); rule `unipass-backend` (không ghi token vào log) | Không thể commit tài khoản SMTP thật (mật khẩu ứng dụng Gmail là bí mật của người dùng). Không có SMTP thì nhân viên không đăng nhập được và hành khách không đăng ký được, nên «chạy được ngay» chưa đủ cho demo. Chọn cách nào? (1) Thêm adapter `OtpSender` thứ hai ghi mã OTP ra log máy chủ, chọn bằng `OTP_SENDER=log` (UP-IAM-16 cho phép thêm adapter và chọn bằng `.env`), `.env.example` đặt `log`, ai có SMTP thì đặt `mail`; (2) giữ chỉ adapter mail, mỗi người tự điền SMTP; (3) cách khác | (1). Mã OTP xuất hiện trong log là lệch có chủ ý so với rule «không ghi token vào log», chỉ cho demo; chế độ `mail` không ghi mã ra log | |

### 4.6 Bổ sung ngày 19/10/2026: hộp mail giả lập và định danh khi xác minh đăng ký

Lời giao: «Dùng thư viện mail dev để giả lập nhận mail otp. Còn sao trong api lại verify qua phoneNumber ?». Câu đầu trả lời Q-A27 theo cách (3) «cách khác». Phần này quay lại bước 1.

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A28 | SPECS Q26 («Không dùng Mailpit»); https://mailpit.axllent.org/docs/configuration/runtime-options/ | Q26 ngày 17/10 đã loại Mailpit. Lần này anh muốn công cụ mail dev nào, và câu này có thay Q26 không? | Mailpit (image `axllent/mailpit`, MIT): thêm service `mailpit` vào `docker-compose.yml`, SMTP cổng 1025, giao diện xem thư ở `http://localhost:8025`, bật `MP_SMTP_AUTH_ACCEPT_ANY=1` và `MP_SMTP_AUTH_ALLOW_INSECURE=1` nên không cần đổi code gửi mail. `.env.example`: `MAIL_HOST=mailpit`, `MAIL_PORT=1025`. Không dùng adapter log (Q-A27 cách 1). Ghi Mailpit vào bảng đã duyệt của orchestrator | «Hãy chỉnh lại otp nhận qua thư viện mail dev để nhận chứ không thì các account được seed lấy otp ở đâu để login ?» (19/10/2026). Thay Q26 và Q-A27. Công cụ: Mailpit theo đề xuất, trừ khi anh nêu công cụ khác |
| Q-A29 | srs-01 UP-IAM-18; SPECS P22 (`LoginIdentifier` = số điện thoại, OTP gửi về email) | `POST /auth/registrations/verify` đang nhận `phoneNumber` vì số điện thoại là định danh của tài khoản `PENDING` (P22). Anh muốn xác minh bằng gì? | (a) giữ số điện thoại; (b) nhận email (email phải tra qua `tblMfaFactor.Destination`, không có ràng buộc duy nhất); (c) `/auth/registrations` trả `registrationId` (id tài khoản) và verify nhận id đó + mã. Đề xuất (a), vì người dùng vừa nhập số điện thoại ở bước trước và cũng đăng nhập bằng số đó | |

### 4.7 Bổ sung ngày 20/10/2026: chọn kênh OTP (SMS hoặc email)

Lời giao: «Xây dựng lại cho tôi user có thể chọn 2 phương thức xác thực otp bằng sms / email. Nếu 1. dùng email thì gửi otp đến mailpit 2. dùng sms thì gửi otp đến smspit». Thay Q-A16 («chỉ xác thực otp qua mail không dùng sms») và Q-A16.2 («otp qua sms chưa phát triển»). Phần này quay lại bước 1.

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A30 | Lời giao; SPECS P22, N4 | Người dùng chọn kênh ở những luồng nào? Nhân viên seed chỉ có email (srs-01 §3.3), không có số điện thoại | Hành khách chọn `otpChannel` = `SMS` hoặc `EMAIL` khi đăng ký và khi quên mật khẩu (mỗi lần gọi chọn lại, không lưu lựa chọn vì Q-A8 không thêm cột). Nhân viên giữ email (Mailpit) cho đăng nhập và quên mật khẩu. Không gửi trường thì mặc định `EMAIL` | đồng ý đề xuất (20/10/2026) |
| Q-A31 | `tblMfaFactor` một mã chờ trên mỗi yếu tố (P16) | Khi xác minh, server cần biết mã nằm ở yếu tố nào. Bước verify nhận gì? | Bước verify gửi lại cùng `otpChannel` đã chọn; mã kiểm trên yếu tố đó (`SMS_OTP` hoặc `EMAIL_OTP`). Xác minh đúng thì yếu tố đó `IsVerified = true` | đồng ý đề xuất (20/10/2026) |
| Q-A32 | https://github.com/octdanb/smspit, https://github.com/TwanLuttik/smspit, https://github.com/valentinesamuel/smsPit (cùng hai dự án nhỏ khác cùng tên) | «smspit» là dự án nào? Cả ba đều 0–4 sao, chưa có bản phát hành chính thức | `octdanb/smspit` (MIT): giả lập API gửi tin của Twilio (`POST /2010-04-01/Accounts/{sid}/Messages.json`), có CI, image `ghcr.io/octdanb/octavenz-smspit`, giao diện xem tin ở cổng 8025 (trùng Mailpit, đổi sang cổng khác). Adapter SMS viết theo API Twilio bằng `RestClient` của Spring, không thêm thư viện; sau này đổi sang Twilio thật chỉ cần đổi `.env` (UP-IAM-16). Rủi ro: dự án không có bản cố định, chỉ có `latest` | «Tôi muốn dùng cách 1» (20/10/2026): không dùng smspit; adapter SMS gửi OTP thành thư riêng vào Mailpit (tiêu đề `[SMS]`), không thêm công cụ |
| Q-A33 | rule `unipass-backend` (Secrets); Q-A32 = cách 1 | Thư SMS giả lập trong Mailpit trông thế nào? | Không thêm biến `.env` (dùng chung SMTP Mailpit). Adapter `MailSmsOtpSender` (kênh `SMS_OTP`) gửi tới `OTP_DEV_MAILBOX`, tiêu đề `[SMS] <số điện thoại>`, nội dung đúng như một tin SMS: «UniPass: ma OTP <mục đích> la 123456, het han luc HH:mm» (không dấu, ≤ 160 ký tự). Kênh `EMAIL_OTP` giữ thư hiện tại, tiêu đề đổi thành `[EMAIL] …`. `OtpSender` chọn adapter theo `FactorType` | đồng ý đề xuất (20/10/2026) |

### 4.8 Bổ sung ngày 20/10/2026: đăng ký tạo luôn hồ sơ hành khách

Lời giao: «Khi đăng kí tạo luôn passenger, các thông tin đăng kí gồm những thông tin cần cho cả passenger». Thay N14 («Không tạo tblPassenger») và P22 ở phần «không tạo `tblPassenger`». Các câu N9–N13 (trước đây «không còn áp dụng») cần trả lời lại dưới đây. Phần này quay lại bước 1; PLAN §12 (chọn kênh OTP) chờ cùng.

Nguồn đã đọc: `docs/database/03-passenger-identity-entitlement.md` §4.1 (cột `tblPassenger`), §6.4; `V05__passenger.sql`; srs-03 (người phụ trách: Tuấn Anh, module Đo) UP-PAX-02, UP-PAX-07; `docs/specs/architecture/02-cong-nghe-va-demo.md` §3 (Đo: hồ sơ hành khách — Tuấn Anh).

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A34 | `03` §4.1; `V05__passenger.sql` | Form đăng ký gồm những trường nào, trường nào bắt buộc? | Bắt buộc: `fullName` (≤ 150), `phoneNumber`, `email`, `password`, `otpChannel` (mặc định `EMAIL`). Tùy chọn: `dateOfBirth` (không ở tương lai; `03` §4.1 chỉ bắt buộc khi có đối tượng miễn phí theo tuổi), `gender` (`MALE`, `FEMALE`, `OTHER`; tài liệu không liệt kê giá trị), `preferredLanguage` (`vi`, `en`, `id` như i18n frontend; mặc định `vi`). Không kèm CCCD (`tblPassengerIdentity`) và đối tượng ưu tiên | |
| Q-A35 | `03` §4.1 (`PhoneNumberEnc` mã hóa cột, `PhoneHash` HMAC E.164), §6.4; srs-03 UP-PAX-07 | Tài liệu không nêu thuật toán và khóa mã hóa số điện thoại. Dùng gì? | AES-256-GCM (IV ngẫu nhiên 12 byte đặt trước bản mã) cho `PhoneNumberEnc`, HMAC-SHA256 của số E.164 cho `PhoneHash`, đều có sẵn trong JDK. Khóa `PII_ENCRYPTION_KEY`, `PII_HASH_KEY` trong `.env` (base64 ≥ 32 byte; `.env.example` có khóa demo). Đặt trong gói `shared` để module hành khách dùng lại | đồng ý đề xuất (20/10/2026) |
| Q-A36 | `V05` (`Status` chỉ `ACTIVE`, `SUSPENDED`, `CLOSED`); UP-PAX-02 | Tạo `tblPassenger` lúc nào? | Cùng lúc tạo tài khoản `PENDING` ở `POST /auth/registrations`, `tblPassenger.UserAccountId` = tài khoản đó, `Status = ACTIVE` (tài khoản `PENDING` nên chưa đăng nhập được). Đăng ký lại khi còn `PENDING` thì cập nhật hồ sơ | |
| Q-A37 | `03` §4.1 `VerificationLevel` (`NONE`, `PHONE_OTP`, …; nạp ví trên app cần `PHONE_OTP`) | Sau khi nhập đúng OTP đăng ký, `VerificationLevel` là gì? | Xác minh qua kênh `SMS` → `PHONE_OTP` (đã xác minh số điện thoại). Qua `EMAIL` → giữ `NONE` (`03` không có mức cho email). Lúc tạo: `NONE` | đồng ý đề xuất (20/10/2026) |
| Q-A38 | srs-03 (Tuấn Anh); `03-giao-dien-module.md` (module khác chỉ gọi qua `api`) | `tblPassenger` thuộc module Đo của Tuấn Anh. UNI-13 ghi thẳng vào bảng này, hay phải chờ Tuấn Anh làm giao diện? | Ghi thẳng từ module `clearing` qua một cổng `PassengerProfileStore` và entity riêng trong persistence của `clearing`; báo Tuấn Anh để module Đo đọc lại cùng bảng. Không sửa migration `V05` | đồng ý đề xuất (20/10/2026) |

### 4.9 Bổ sung ngày 20/10/2026: luồng đăng ký 6 bước theo ảnh (thay §4.7 phần đăng ký và §4.8)

Lời giao: «implement theo flow như ảnh cho tôi». Ảnh: 1. Chọn phương thức đăng ký (email hoặc số điện thoại) → 2. Nhập thông tin (email / số điện thoại và mật khẩu) → 3. Xác minh OTP (nhận mã qua email hoặc SMS) → 4. Hoàn thiện hồ sơ (họ tên, ngày sinh và thông tin tùy chọn) → 5. Tạo tài khoản thành công (`ACTIVE`, đăng nhập được) → 6. Sử dụng hệ thống.

Thay: P22 (số điện thoại luôn là định danh, nhập cả số và email), N8 (điền cả số và email), Q-A30/Q-A31 cho đăng ký (`otpChannel` riêng), Q-A34, Q-A36 (§4.8). Giữ: Q-A33 (thư `[SMS]`/`[EMAIL]` trong Mailpit), Q-A35, Q-A37, Q-A38 (§4.8, vẫn cần trả lời). Bước 6 thuộc module khác, ngoài UNI-13.

Luồng đề xuất:

| Bước ảnh | API | Kết quả |
|---|---|---|
| 1 + 2 | `POST /auth/registrations` `{method: EMAIL\|PHONE, identifier, password}` | Tài khoản `PASSENGER` `PENDING`, `LoginIdentifier` = email (chữ thường) hoặc số E.164; một yếu tố `EMAIL_OTP` hoặc `SMS_OTP`; gửi mã `REGISTER` qua kênh đó (Mailpit). 202 + `otpExpiresAt` |
| 3 | `POST /auth/registrations/verify` `{method, identifier, code}` | Mã đúng: yếu tố `IsVerified = true`, tài khoản vẫn `PENDING`. 200 + `registrationToken` (JWT ngắn hạn chỉ dùng để hoàn thiện hồ sơ) |
| 4 + 5 | `POST /auth/registrations/complete` (Bearer `registrationToken`) `{fullName, dateOfBirth, …}` | Tạo `tblPassenger`, tài khoản `ACTIVE`, gán `PASSENGER` (`GrantedBy` = `SYSTEM`). 201 |
| Đăng nhập | `POST /auth/sign-in` `{identifier, password}` | Hành khách đăng nhập bằng email hoặc số điện thoại đã đăng ký |

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A39 | Ảnh bước 1–2; `01` §4.1 (`LoginIdentifier` UX, «Email/SĐT chuẩn hóa E.164») | Định danh đăng nhập là thứ người dùng chọn ở bước 1? | Có: chọn email thì đăng nhập bằng email, chọn số điện thoại thì đăng nhập bằng số. Một email hay số đã thuộc tài khoản `ACTIVE` thì từ chối (409); còn `PENDING` thì đăng ký lại, mã cũ hết hiệu lực | đồng ý đề xuất (20/10/2026); nhắc lại «user nhập email thì đăng nhập bằng email, nhập số điện thoại thì đăng nhập bằng điện thoại» |
| Q-A40 | Ảnh bước 3 → 4 | Bước 4 là lời gọi riêng; làm sao chứng minh người gọi vừa xác minh OTP? | Bước 3 trả `registrationToken`: JWT HS256 cùng khóa, claim `purpose = REGISTRATION`, sống 15 phút (dùng `JWT_ACCESS_TOKEN_TTL_MINUTES`), chỉ được nhận ở `/auth/registrations/complete`; token đăng nhập thường không dùng được ở đây và ngược lại. Quá hạn thì xác minh lại từ bước 2 | đồng ý đề xuất (20/10/2026), rồi được Q-A44 thay: không dùng `registrationToken` |
| Q-A41 | Ảnh bước 4; `03` §4.1 | Bước 4 gồm trường nào, trường nào bắt buộc? | Bắt buộc: `fullName` (≤ 150), `dateOfBirth` (không ở tương lai). Tùy chọn: `gender` (`MALE`/`FEMALE`/`OTHER`), `preferredLanguage` (`vi`/`en`/`id`, mặc định `vi`), và liên hệ còn lại (`phoneNumber` nếu đăng ký bằng email, `email` nếu bằng số) — chỉ lưu vào `tblPassenger`, không dùng để đăng nhập, không xác minh | đồng ý đề xuất (20/10/2026) |
| Q-A42 | Ảnh bước 5 («có thể đăng nhập») | Bước 5 có tự đăng nhập luôn không? | Không: trả 201, người dùng đăng nhập ở màn đăng nhập (đúng chữ «có thể đăng nhập») | đồng ý đề xuất (20/10/2026), rồi được Q-A44 thay |
| Q-A43 | srs-01 UP-IAM-13 | Quên mật khẩu của hành khách gửi mã qua kênh nào? | Qua kênh của định danh đăng nhập: email → `EMAIL_OTP` (Mailpit `[EMAIL]`), số → `SMS_OTP` (Mailpit `[SMS]`). Không cần trường chọn kênh. Nhân viên vẫn email | đồng ý đề xuất (20/10/2026) |
| Q-A44 | Ảnh bước 3 (bỏ dở) | Đã xác minh OTP nhưng chưa hoàn thiện hồ sơ thì sao? | Tài khoản vẫn `PENDING`, chưa đăng nhập được. Gọi lại bước 2 với cùng định danh thì bắt đầu lại (mật khẩu mới, mã mới, bỏ trạng thái đã xác minh) | «vẫn login được và Hành khách có thể cập nhật thông tin sau» (20/10/2026) |

### 4.10 Bổ sung ngày 20/10/2026: một email một số; liên kết phương thức thứ hai

Lời giao (trong lúc viết PLAN §13):

1. «QA39: user nhập email thì đăng nhập bằng email, nhập số điện thoại thì đăng nhập bằng điện thoại. Số điện thoại và email đã dùng thì không cập nhật / đăng kí được nữa» — ghi là câu trả lời Q-A39 (khớp đề xuất) và Q-A45 dưới đây.
2. «nếu hành khách có thể đăng ký bằng email hoặc số điện thoại, bạn nên cho phép liên kết thêm phương thức còn lại sau khi đăng nhập. Chỉ liên kết khi phương thức đó đã được xác minh và không thuộc tài khoản khác.» — thay phần «liên hệ còn lại … không xác minh» của Q-A41.

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A45 | Lời giao 1 | Một email hoặc số đã dùng thì không đăng ký, không cập nhật vào tài khoản khác | «Đã dùng» = đang là định danh đăng nhập của tài khoản `ACTIVE`, hoặc là phương thức đã liên kết (đã xác minh) của tài khoản khác, hoặc nằm trong hồ sơ hành khách khác. Kiểm ở tầng ứng dụng (409), không thêm ràng buộc vào bảng của module Đo. Tài khoản cùng định danh còn `PENDING` (chưa từng xác minh) không tính là đã dùng | Số điện thoại và email đã dùng thì không cập nhật / đăng kí được nữa |
| Q-A46 | Lời giao 2; `01` §4.1 (một cột `LoginIdentifier`) | Sau khi liên kết, hành khách đăng nhập được bằng phương thức thứ hai không? | Có: đăng nhập tra `LoginIdentifier` trước, không thấy thì tra yếu tố `EMAIL_OTP`/`SMS_OTP` đã xác minh của tài khoản hành khách (`tblMfaFactor.Destination`); Q-A45 bảo đảm không trùng. Không thêm cột | đồng ý đề xuất (20/10/2026) |
| Q-A47 | Lời giao 2 | Liên kết gồm những lời gọi nào? | (a) `POST /auth/me/contacts` `{method, identifier}` (Bearer hành khách): chỉ nhận phương thức chưa có (đăng ký bằng email thì liên kết số và ngược lại); đã dùng → 409; gửi mã mục đích mới `LINK_CONTACT` tới chính địa chỉ đó (Mailpit `[SMS]`/`[EMAIL]`). (b) `POST /auth/me/contacts/verify` `{method, code}`: mã đúng → yếu tố đã xác minh, ghi vào hồ sơ (`Email` hoặc `PhoneNumberEnc`/`PhoneHash`); liên kết số điện thoại thì `VerificationLevel` lên `PHONE_OTP`. Luật mã giữ như UP-IAM-13 (6 số, 3 phút, sai 5 lần hủy, chờ 60 giây) | đồng ý đề xuất (20/10/2026) |
| Q-A48 | Lời giao 1 («không cập nhật được nữa») | Đã liên kết rồi có đổi hoặc gỡ phương thức không? | Không trong UNI-13: mỗi tài khoản tối đa một email và một số, đã xác minh thì cố định. Đổi số/email để task sau | đồng ý đề xuất (20/10/2026) |
| Q-A49 | PLAN §13 bước 4; Q-A41 | Bước 4 (hồ sơ) còn trường `email`, `phoneNumber` không? | Bỏ: `PUT /auth/me/profile` chỉ nhận `fullName`, `dateOfBirth`, `gender`, `preferredLanguage`. Email/số trong hồ sơ lấy từ phương thức đăng ký và phương thức đã liên kết. Liên kết trước khi có hồ sơ thì lưu ở yếu tố, ghi vào hồ sơ lúc hồ sơ được tạo | đồng ý đề xuất (20/10/2026) |
| Q-A50 | Q-A43 | Có cả hai phương thức thì quên mật khẩu gửi mã đi đâu? | Gửi qua kênh của định danh người dùng gõ vào (gõ email → email, gõ số → SMS) | đồng ý đề xuất (20/10/2026) |

### 4.11 Mở lại ngày 20/10/2026: quên mật khẩu 3 bước

Lời giao: «1. user bấm quên password 2. nhập otp được gửi về (hệ thống xác nhận otp đúng mới qua bước 3) 3. nhập new pass rồi đổi» và «Mở lại UNI-13 và cập nhật theo mô tả trên của tôi». Thay P10 phần «nhập mã và mật khẩu mới trong một lần gọi».

Hành vi (có hiệu lực từ «approve 1» ngày 20/10/2026, cùng Q-A51..Q-A53):

- B41. `POST /auth/password-resets` `{identifier}`: giữ như hiện tại (gửi mã `PASSWORD_RESET` qua kênh của định danh; câu trả lời giống nhau dù tài khoản có hay không).
- B42. `POST /auth/password-resets/verify` `{identifier, code}` (mới): mã đúng trong 3 phút → xóa mã (dùng một lần), trả `resetToken`. Mã sai → 400 `OTP_WRONG` kèm số lần còn lại; sai 5 lần hủy mã; quá hạn → 400 `OTP_EXPIRED` (luật UP-IAM-13 không đổi). Mật khẩu chưa đổi ở bước này.
- B43. `POST /auth/password-resets/confirm` `{resetToken, newPassword}` (sửa body): token hợp lệ → kiểm quy tắc mật khẩu (Q-A12), đổi mật khẩu, mở khóa, `FailedLoginCount = 0`. Không còn nhận `identifier` + `code`.
- B44. `resetToken`: JWT HS256 cùng khóa `JWT_SECRET`, claim `purpose = PASSWORD_RESET`, `sub` = tài khoản, và giá trị `PasswordChangedAt` lúc phát. Token đăng nhập không dùng được ở `/confirm`, và `resetToken` không dùng được như token đăng nhập. Đổi mật khẩu xong thì `PasswordChangedAt` đổi nên token cũ hết hiệu lực (dùng một lần, không thêm cột).

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A51 | B44; UP-IAM-14 (token đăng nhập 15 phút từ `.env`) | `resetToken` sống bao lâu, đặt ở đâu? | 10 phút, biến mới `PASSWORD_RESET_TOKEN_TTL_MINUTES=10` trong `.env` / `.env.example`, không có giá trị mặc định trong mã | đồng ý đề xuất (20/10/2026) |
| Q-A52 | B43; Q-A12 | `resetToken` bị từ chối (hết hạn, đã dùng, sai mục đích) thì trả gì, frontend làm gì? | 401 `RESET_TOKEN_INVALID` «Phiên đặt lại mật khẩu không hợp lệ hoặc đã hết hạn, hãy yêu cầu mã mới»; frontend quay về bước 1. Mật khẩu yếu ở bước 3 → 400 `WEAK_PASSWORD`, token vẫn dùng được để nhập lại | đồng ý đề xuất (20/10/2026) |
| Q-A53 | P10 (chờ 60 giây giữa hai lần xin mã) | Ở bước 2 người dùng bấm «gửi lại mã» thì sao? | Gọi lại `POST /auth/password-resets`; vẫn giữ luật chờ 60 giây (429 nếu sớm hơn); mã mới thay mã cũ | đồng ý đề xuất (20/10/2026) |

### 4.12 Mở lại ngày 20/10/2026: sửa 3 lỗi review

Lời giao: anh review thấy 3 lỗi (lộ tài khoản qua 429 ở quên mật khẩu; DB thiếu unique cho địa chỉ đã xác minh; confirm đồng thời văng 500), «QA53: frontend tự đếm 60 giây», «Mở lại UNI-13 để fix lỗi này».

Đã kiểm mã: cả 3 lỗi có thật.

- L1. `RequestPasswordReset.request` gọi `OtpChallenges.issue`; trong 60 giây thì `MfaFactor.issueChallenge` ném `OtpResendTooSoon` → 429. Định danh không tồn tại luôn 202. Trái P10 («câu trả lời giống nhau»), và trái OWASP Forgot Password Cheat Sheet (cùng thông báo cho tài khoản có và không có).
- L2. `tblMfaFactor` (V14) chỉ có `UX_tblMfaFactor_UserFactor (UserAccountId, FactorType)`. Quy tắc «một email, một số» (Q-A45) chỉ kiểm ở `ContactUsage`; hai giao dịch song song cùng qua kiểm rồi cùng ghi. DB dev (20/10/2026): 19 dòng, 0 cặp `(FactorType, Destination)` đã xác minh bị trùng.
- L3. Hai lời gọi `/auth/password-resets/confirm` cùng token cùng lúc: cả hai đọc `PasswordChangedAt` cũ, cả hai đổi; lời gọi thứ hai hỏng ở `@Version` lúc commit → `ObjectOptimisticLockingFailureException` → 500. Kết quả bảo mật vẫn đúng (chỉ một lần đổi), chỉ sai mã trả về. `ProblemDetailAdvice` chỉ bắt `AuthError`.

Hành vi (có hiệu lực từ «Đồng ý các đề xuất và approve 1», 20/10/2026):

- B45 (thay Q-A53 cũ). `POST /auth/password-resets` luôn 202, kể cả khi xin lại trong 60 giây. Trong 60 giây thì không gửi mã mới, mã cũ vẫn dùng được. Frontend tự đếm 60 giây trước khi cho bấm «gửi lại mã». Swagger bỏ dòng 429 của endpoint này. Các 429 khác (đăng nhập nhân viên sau mật khẩu đúng, đăng ký, liên kết) giữ nguyên.
- B46. Migration mới `V15` (không sửa `V14` đã commit): `create unique index UX_tblMfaFactor_VerifiedDestination on tblMfaFactor (FactorType, Destination) where IsVerified`. Có dòng trùng thì migration hỏng, không tự xóa dữ liệu.
- B47. Vi phạm unique do cạnh tranh trả 409 thay vì 500: theo luồng đăng ký → `IDENTIFIER_TAKEN`; theo luồng liên kết → `CONTACT_TAKEN`. Gồm `UX_tblMfaFactor_VerifiedDestination` mới và `UX_tblUserAccount_LoginIdentifier` (V02) khi hai người đăng ký cùng định danh cùng lúc.
- B48. `OptimisticLockingFailureException` trả 409 `CONCURRENT_UPDATE`, không có stack trace, áp dụng cho mọi endpoint.

| Id | Docs checked | Question | Đề xuất | Answer |
|---|---|---|---|---|
| Q-A53 (sửa) | P10; OWASP Forgot Password Cheat Sheet | Xin lại mã trong 60 giây trả gì? | Luôn 202; frontend tự đếm 60 giây | «QA53: frontend tự đếm 60 giây» (20/10/2026) |
| Q-A54 | B45; Q-A53 | Xin lại trong 60 giây: bỏ qua (mã cũ còn dùng được) hay thay mã mới? | Bỏ qua, không gửi gì; mã cũ còn hiệu lực đến hết 3 phút. Thay mã mới thì mất tác dụng chống spam 60 giây | đồng ý đề xuất (20/10/2026) |
| Q-A55 | OWASP cheat sheet (thời gian trả lời cũng phải giống nhau); `MailOtpSender` gửi SMTP đồng bộ | Tài khoản có thật thì trả lời chậm hơn vì phải gửi mail. Có xử lý lần này không? | Không làm lần này, ghi vào phạm vi ngoài. Gửi mail bất đồng bộ cần thêm hàng đợi hoặc `@Async` và kiểm lại test Mailpit; nên làm cùng việc giới hạn số lần gọi (Q-A59) | đồng ý đề xuất (20/10/2026) |
| Q-A56 | B46; `docs/database/01-iam-rbac.md` §3 | Unique trên `tblMfaFactor` thêm như B46? | Có: partial unique index `where IsVerified`, migration `V15`, cập nhật `01-iam-rbac.md` | đồng ý đề xuất (20/10/2026) |
| Q-A57 | V05 (`tblPassenger.Email`, `PhoneHash` chỉ có index thường; bảng của Tuấn Anh); Q-A49 (hồ sơ không nhập liên hệ, chỉ lấy từ yếu tố đã xác minh) | Có thêm unique cho `tblPassenger.Email` / `PhoneHash` không? | Không làm ở UNI-13: địa chỉ trong hồ sơ chỉ đến từ yếu tố đã xác minh nên B46 đã chặn. Báo Tuấn Anh để cân nhắc ở module Đo | đồng ý đề xuất (20/10/2026) |
| Q-A58 | B48; P18 | Lời gọi thua khi cập nhật đồng thời trả gì? | 409 `CONCURRENT_UPDATE` «Yêu cầu bị xử lý trùng, hãy thử lại», dùng chung mọi endpoint. Với `/confirm`, thử lại bằng cùng token sẽ nhận 401 `RESET_TOKEN_INVALID` vì mật khẩu đã đổi | đồng ý đề xuất (20/10/2026) |
| Q-A59 | P18 (sai mật khẩu trả `remainingAttempts` chỉ khi tài khoản có thật), Q-A19 (423 nói rõ giờ mở khóa), 409 `IDENTIFIER_TAKEN` khi đăng ký; OWASP (giới hạn số lần gọi) | Sửa L1 vẫn còn các đường dò tài khoản ở đăng nhập và đăng ký do spec đã duyệt. Làm gì? | Giữ như spec đã duyệt; ghi vào phạm vi ngoài là «chưa giới hạn số lần gọi theo IP và định danh». Làm việc đó cần thư viện hoặc gateway mới, phải hỏi anh trước | đồng ý đề xuất (20/10/2026) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` | library | https://docs.spring.io/spring-security/reference/servlet/oauth2/ | Không (đã duyệt 17/10/2026) | approved |
| `spring-boot-starter-mail` | library | https://docs.spring.io/spring-boot/reference/io/email.html | Không (đã duyệt 17/10/2026) | approved |
| Hibernate `UuidGenerator.Style` 6.6 | doc | https://docs.hibernate.org/orm/6.6/javadocs/org/hibernate/annotations/UuidGenerator.Style.html | — | Nguồn cho P15 |
| Nimbus HMAC JWT | doc | https://connect2id.com/products/nimbus-jose-jwt/examples/jwt-with-hmac | — | Nguồn cho P14 |
| Trang Sở Xây dựng Hà Nội, liên thông vé điện tử | doc | https://soxaydung.hanoi.gov.vn/quan-ly-giao-thong-van-tai/thuc-hien-lien-thong-he-thong-ve-dien-tu-da-phuong-thuc-giao-thong-cong-cong-thanh-pho-ha-noi-2661260828171045134.htm | — | Tên Trung tâm và Sở (P2) |
| Transerco | doc | https://baodauthau.vn/transerco-trung-610-goi-thau-van-tai-xe-buyt-tri-gia-hon-646-ty-dong-post10050.html | — | Tên Tổng Công ty Vận tải Hà Nội (P2) |
| Hanoi Metro | doc | https://kynguyenvuonminh.vov.vn/en/economy/hanoi-metros-profits-nearly-triple-in-first-half-of-2025-post1222189.vov | — | Tên tiếng Anh công ty metro (P2) |
| Thư viện sinh UUIDv7 | library | — | Có (Q-A15) | Không thêm, tự viết (P15) |

## 6. Đối chiếu spec

Skill: `unipass-review`. Step 1 sets the verdict to `CHƯA CÓ MÃ` and leaves the trace empty. Do not write Đạt before tests have run.

Kết luận: `KHỚP SPEC` (bước 4, 19/10/2026)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1–B5 bảng `tblMfaFactor`, ràng buộc | `V14__iam_mfa_and_seed.sql` | T14, T18 | Đọc khớp |Đạt |
| B6–B10 seed `SYSTEM`, tổ chức, vai trò, quyền, không có mật khẩu | `V14__iam_mfa_and_seed.sql` | T11–T13, T43 | Đọc khớp |Đạt |
| B11–B16 seed nhân viên, phạm vi tổ chức, tách nhiệm vụ | `SeedStaffAccounts`, `StaffSeedRunner`, `RoleAssignmentGuard`, `StaffSeed` | T15–T17, T19–T21 | Đọc khớp |Đạt |
| B17–B20 mật khẩu, khóa 15 phút, `PENDING`, `DISABLED` | `UserAccount`, `StartSignIn` | T1–T4, T23, T32, T34 | Đọc khớp |Đạt |
| B19, P18 thông báo và mã lỗi | `AuthProblems`, `ProblemDetailAdvice`, `ProblemAuthenticationEntryPoint` | T31, T38, T39, T41 | Đọc khớp |Đạt |
| B21 OTP đăng nhập chỉ cho nhân viên | `StartSignIn`, `CompleteStaffSignIn` | T5, T6 | Đọc khớp |Đạt |
| B22–B23 JWT HS256, TTL từ `.env`, claim | `IamConfig`, `AuthProperties`, `NimbusAccessTokenIssuer`, `SessionStarter` | T5, T38 | Đọc khớp |Đạt |
| B24 một phiên | `UserAccount.startSession`, `AuthenticateSession`, `SessionJwtConverter` | T27, T39 | Đọc khớp |Đạt |
| B26–B28 OTP dùng chung, gửi mail dev | `MfaFactor`, `OtpChallenges`, `HmacOtpHasher`, `SecureRandomOtpCodeGenerator`, `MailOtpSender` | T8–T10, T29, T33, T42 | Đọc khớp |Đạt |
| B29–B30 quên mật khẩu, quy tắc mật khẩu | `RequestPasswordReset`, `ResetPassword`, `PasswordPolicy` | T7, T28, T30 | Đọc khớp |Đạt |
| B31–B33b đăng ký hành khách | `RegisterPassenger`, `VerifyPassengerRegistration`, `PhoneNumber` | T22, T23, T35–T37 | Đọc khớp; độ dài số theo đề xuất Q-A23 chưa có câu trả lời |Đạt |
| B33–B36 `AuthZ` | `AuthZ`, `AuthZService`, `SessionUser`, `SecurityContextCurrentSession`, `AuthController.me` | T24–T26, T40 | Đọc khớp; chữ ký `organizationScope` lệch PLAN (ghi chú 1) |Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: domain không import Spring hay JPA; mỗi hàm có một chú thích nguồn; không có mật khẩu hay khóa trong mã; lỗi có kiểu, map ở `vn.unipass.config`. `mvnw compile` thành công |Đạt |
| Logic | Đọc khớp, kèm các lệch ghi dưới | Đạt: mọi B1–B36 có mã và ca đạt; sửa `LoginIdentifiers` (email chữ hoa) sau lần chạy thử |
| Ca trong TEST.md | Chưa chạy | 43/43 đạt (lần 2; lần 1 T28 lỗi do test, đã sửa test) |
| Unit test | Chưa chạy | U1–U22 đạt; toàn bộ lệnh 97/97 |

Ghi chú:

1. `AuthZ.organizationScope(permissionCode)` nhận mã quyền, PLAN ghi `organizationScope()`. Lý do: phạm vi phụ thuộc vai trò nào cấp quyền đó (vd kế toán có `RIDE:READ` theo tổ chức). T26 sẽ gọi với `SETTLEMENT:READ`.
2. PLAN tách `RoleStore` và `UserRoleStore`; mã gộp thành `RoleStore`. Không có `RolePermissionEntity`; `RoleEntity` dùng `@ManyToMany` qua `tblRolePermission`.
3. Thêm lớp hỗ trợ không có tên trong PLAN, cùng các gói đã liệt kê: cổng `IdGenerator`, `CurrentSession`; `OtpChallenges`, `SessionStarter`, `LoginIdentifiers`, `SessionUser`, `SignInResult`; lỗi `NotSignedIn`; `AuthProblems`, `IamConfig`, `SessionAuthentication`, `SessionRejected`, `SecurityContextCurrentSession`, `UuidV7IdGenerator`.
4. `RoleAssignmentRejected` trả 422 (rule `unipass-backend`: luật nghiệp vụ); P18 không nêu. Mọi problem có thêm trường `code`.
5. `StaffSeed` có thêm `roleOrganizationCode` để T19 truyền được tổ chức vai trò khác tổ chức nhân viên; danh sách seed thật dùng hàm tạo 6 tham số (cùng tổ chức).
6. SMTP bật `auth` và `starttls` cố định; tắt health mail để `/actuator/health` không DOWN khi chưa có mail. `docs/specs/architecture/02-cong-nghe-va-demo.md` §5 ghi demo «không cần máy chủ mail», nhưng UP-IAM-20 làm nhân viên cần OTP qua mail để đăng nhập: buổi demo cần SMTP của hộp mail dev và có mạng.
7. Q-A23 trả lời cùng «approve 3» («validate theo form số việt nam»). Bước 4 đổi `PhoneNumber` sang đầu số di động 3/5/7/8/9 + 8 chữ số; U13 bổ sung dòng đầu số 01, 02.
8. `SchemaMigrationTest` còn khẳng định phiên bản `13`; sẽ đỏ cho đến khi bước 4 sửa thành `14` như PLAN §5.
9. Bước 4 chạy thử ứng dụng trên DB tạm: `ddl-auto=validate` qua, seed đúng 11 tài khoản. Phát hiện email chữ hoa không tìm thấy tài khoản (tham số `varchar` so với `citext`); đã sửa `LoginIdentifiers` (chữ thường) và chạy lại 97/97.
10. Quan sát, không phải lệch spec: mã LOGIN, PASSWORD_RESET, REGISTER dùng chung một `OtpHash` của yếu tố `EMAIL_OTP`, nên luật chờ 60 giây (P10) áp cho mọi mục đích. Nhân viên vừa xin mã đặt lại rồi đăng nhập ngay trong 60 giây sẽ nhận 429. Đây là hệ quả của P9 + P10 và Q-A8 (không thêm cột).
11. Lỗi gửi mail (SMTP không tới được) trả 500 mặc định của Spring, không phải `ProblemDetail`. Spec không nêu mã cho trường hợp này.

«approve 1» cho §4.7 ngày 20/10/2026. Lỗi mật khẩu DB: anh chọn A (sửa `.env` về mật khẩu volume đang dùng); đã làm.

Hệ quả của Q-A44 (cách hiểu ghi lại để anh xác nhận ở bước 2): nhập đúng OTP ở bước 3 thì tài khoản `ACTIVE` và có vai trò `PASSENGER` ngay, đăng nhập được dù chưa có hồ sơ. Bước 3 trả access token thường để màn hình đi thẳng sang bước 4. Bước 4 là `PUT /auth/me/profile` (cần token, chỉ hành khách), dùng cả lần đầu lẫn cập nhật sau; `GET /auth/me/profile` đọc hồ sơ. `tblPassenger` tạo ở lần lưu hồ sơ đầu tiên (vì `FullName` NOT NULL). Thay Q-A40 (`registrationToken`) và Q-A42.

«Approve 1» cho §4.8, §4.9 ngày 20/10/2026.

«approve 1» cho §4.10 ngày 20/10/2026.

«approve 1» cho §4.11 ngày 20/10/2026.

### 6.1 Đối chiếu phần bổ sung Swagger và `.env.example` (bước 3)

Kết luận: `KHỚP SPEC` (bước 4, 19/10/2026; T49 không áp dụng vì Q-A27 chưa trả lời)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B37 tài liệu OpenAPI + Swagger UI | `pom.xml` (springdoc 2.8.17), `OpenApiConfig`, chú thích `AuthController`, `application.properties` | T44, T46, T48 | Đọc khớp | Đạt |
| B38 Authorize Bearer, `/auth/me` cần token | `OpenApiConfig` (`bearerAuth`), `@Operation(security)` trên `me()` | T45 | Đọc khớp | Đạt |
| Q-A25 bật/tắt, không cần token | `springdoc.*.enabled=${SWAGGER_ENABLED}`, `SecurityConfig.API_DOCS` | T44, T47 | Đọc khớp | Đạt |
| Q-A26 mô tả tiếng Anh | `@Tag`, `@Operation`, `@ApiResponse` trên 7 endpoint, mã lỗi theo P18 | T48 | Đọc khớp | Đạt |
| B39, B40 `.env.example` demo | `.env.example` (khóa demo mới khác `.env`, dòng «DEMO VALUES ONLY»), `docker-compose.yml` (`SWAGGER_ENABLED`) | T50 | Đọc khớp | Đạt |
| Q-A27 OTP khi không có SMTP | — | T49 | Chưa làm: Q-A27 chưa có câu trả lời | Không áp dụng |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: chú thích OpenAPI chỉ ở adapter web và `vn.unipass.config`; domain không đổi; `mvnw compile` thành công | Đạt |
| Logic | Đọc khớp, trừ Q-A27 | Đạt cho B37–B40 |
| Ca trong TEST.md | Chưa chạy | T44–T48, T50 đạt ở lần chạy đầu |
| Unit test | Không có hành vi unit mới | Toàn bộ lệnh 128/128 |

Lần chạy lại 20/10/2026: ý «khóa demo khác `.env`» của T50 hỏng vì `.env` trên máy đã được chép từ `.env.example`; mã và `.env.example` không đổi. Anh chọn «T50 chọn b» (20/10/2026): bỏ ý đó khỏi B40 và T50; chạy lại T50 đạt.

Ghi chú: `.env.example` để `MAIL_*` là giá trị mẫu Gmail; ứng dụng khởi động được, nhưng gửi OTP sẽ lỗi cho đến khi điền SMTP thật hoặc Q-A27 chọn adapter log. `.env` của anh được thêm `SWAGGER_ENABLED=true` để máy chủ khởi động.

### 6.2 Đối chiếu phần bổ sung Mailpit (bước 3)

Kết luận: `CHƯA CHẠY TEST`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q-A28 hộp mail giả lập nhận OTP | `docker-compose.yml` (service `mailpit` v1.31.4, cổng 1025/8025, nhận mọi AUTH; `server` gửi tới `mailpit:1025`, chờ `mailpit`) | T51, T52 | Đọc khớp; `docker compose config` hợp lệ | |
| B39 `.env.example` chạy demo ngay | `.env.example` (`MAIL_HOST=localhost`, `MAIL_PORT=1025`, tài khoản giả, `MAIL_FROM`, `OTP_DEV_MAILBOX`) | T52 | Đọc khớp | |
| UP-IAM-20 tài khoản seed lấy OTP để đăng nhập | Không đổi mã; thư đến Mailpit | T53 | Chưa chạy: cần DB khởi động được (mật khẩu `.env` lệch volume) | |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: không đổi mã Java; image ghi bản cố định; cổng chỉ mở trên 127.0.0.1 | |
| Logic | Đọc khớp | |
| Ca trong TEST.md | Chưa chạy | |
| Unit test | Không có hành vi unit mới | |

Ghi chú: Q-A29 giữ `phoneNumber` (P22). Orchestrator thêm dòng Mailpit; srs-01 UP-IAM-16 và Q26 ghi lại thay đổi.

### 6.3 Đối chiếu luồng đăng ký 6 bước, hồ sơ, liên kết, kênh OTP (bước 3)

Kết luận: `KHỚP SPEC` (bước 4, 20/10/2026: mọi ca T51–T53, T59, T61–T85 và U23–U27 đạt)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q-A39 định danh = phương thức đã chọn | `RegistrationMethod`, `EmailAddress`, `RegisterPassenger`, `UserAccount.newPassenger` | T61, T62, T71 | Đọc khớp | Đạt |
| Q-A44 OTP đúng → `ACTIVE`, đăng nhập được khi chưa có hồ sơ | `VerifyPassengerRegistration` (trả token) | T63, T64 | Đọc khớp | Đạt |
| Q-A41, Q-A36, Q-A49 hồ sơ bước 4, tạo lần đầu, sửa sau, không nhập liên hệ | `PassengerProfile.checkDetails`, `SavePassengerProfile`, `GetPassengerProfile`, `PassengerProfileController` | T65–T68, T75, T84 | Đọc khớp | Đạt |
| Q-A35 mã hóa và băm số điện thoại | `shared.crypto.PhoneCrypto`, `PiiProperties`, `SharedPhoneProtector`, `JpaPassengerProfileStore` | T65, T66, U23, U24 | Đọc khớp | Đạt |
| Q-A37 mức xác minh | `VerificationLevels`, `PassengerProfile.linkPhone` | T65, T66, T79, U27 | Đọc khớp | Đạt |
| Q-A38 ghi `tblPassenger` từ `clearing` | `PassengerEntity` (tên entity `ClearingPassenger`), `PassengerJpaRepository`; không sửa `V05` | T65 | Đọc khớp; cần báo Tuấn Anh | Đạt |
| Q-A45 một email một số | `ContactUsage` (định danh tài khoản không `PENDING`, yếu tố đã xác minh, hồ sơ khác) | T69, T80, T82 | Đọc khớp | Đạt |
| Q-A46 đăng nhập bằng phương thức đã liên kết | `AccountLookup`, `MfaFactorStore.findVerifiedByDestination` | T78 | Đọc khớp | Đạt |
| Q-A47, Q-A48 liên kết | `StartContactLink`, `VerifyContactLink`, `PassengerContactController`, `OtpPurpose.LINK_CONTACT` | T77–T81, T85 | Đọc khớp | Đạt |
| Q-A43, Q-A50 quên mật khẩu theo kênh | `RequestPasswordReset`, `ResetPassword` qua `AccountLookup` | T72–T74, T83 | Đọc khớp | Đạt |
| Q-A33 thư `[SMS]`/`[EMAIL]` | `RoutingOtpSender`, `MailSmsOtpSender`, `MailOtpSender` | T59 | Đọc khớp | Đạt |
| Q-A28 Mailpit | `docker-compose.yml`, `.env.example` (§6.2) | T51–T53 | Đọc khớp | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: domain không import Spring/JPA; mỗi hàm một chú thích nguồn; không có khóa trong mã (khóa PII đọc từ `.env`); `mvnw compile` thành công | Đạt |
| Logic | Đọc khớp | Đạt |
| Ca trong TEST.md | Chưa chạy | T51–T53, T59, T61–T85 đạt; T53 chạy thật trên Docker |
| Unit test | Chưa chạy | U23–U27 đạt; toàn bộ lệnh 172/172 sau «T50 chọn b» |

Ghi chú:

1. Lớp hỗ trợ không có tên trong PLAN §13: `PassengerAccounts` (kiểm người gọi là hành khách, đọc địa chỉ đã xác minh). `ContactUsage`, `AccountLookup` đúng vai trò PLAN ghi («Một email, một số», `AccountLookup.byAnyIdentifier`).
2. Test cũ (`SignInScenarioTest`, `IamTestFixture`, `AuthControllerTest`, `SwaggerDocsTest`) gọi chữ ký cũ nên chưa biên dịch được; bước 4 sửa như PLAN §13.4.
3. Nếu OTP đăng ký đúng nhưng địa chỉ vừa bị tài khoản khác liên kết, lời gọi trả 409 và yếu tố của tài khoản `PENDING` đã ghi là xác minh; tài khoản vẫn `PENDING` nên không đăng nhập được.
4. Chưa kiểm được mapping Hibernate của `PassengerEntity` (`bytea`, `date`) cho đến khi chạy test có DB.
5. Bước 4: mapping Hibernate của `PassengerEntity` qua (`SwaggerDocsTest` khởi động cả ứng dụng trên DB tạm; T53 lưu và đọc hồ sơ thật).
### 6.4 Đối chiếu quên mật khẩu 3 bước (bước 3)

Kết luận: `KHỚP SPEC` (bước 4, 20/10/2026: T86–T93, U28 và các ca cũ viết lại đều đạt; 187/187; chạy thật trên Docker đạt)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B41, Q-A53 xin mã, gửi lại giữ luật 60 giây | `RequestPasswordReset` (không đổi) | T88 | Đọc khớp | Đạt |
| B42 kiểm mã riêng, trả token, chưa đổi mật khẩu | `VerifyPasswordReset`, `OtpChallenges.check` (xóa mã khi đúng; giữ số lần sai nhờ `noRollbackFor`), `POST /auth/password-resets/verify`, `ResetTokenResponse` | T86, T87, T89, T93 | Đọc khớp | Đạt |
| B43 token + mật khẩu mới; Q-A52 mật khẩu yếu giữ token | `ResetPassword.reset(resetToken, newPassword)`: `PasswordPolicy` chạy trước khi đọc token; `changePassword` mở khóa, đếm về 0 | T7, T28, T90 | Đọc khớp | Đạt |
| B44 token HS256 `purpose=PASSWORD_RESET`, `pca`, dùng một lần | `NimbusResetTokenService` (cùng `JwtEncoder`/`JwtDecoder`, không lệch giờ), so `pca` với `PasswordChangedAt` | T10, T91, T92, U28 | Đọc khớp | Đạt |
| B44 hai loại token không dùng thay nhau | `SessionJwtConverter` từ chối JWT có claim `purpose`; `NimbusResetTokenService.read` từ chối JWT thiếu `purpose` | T92, T93 | Đọc khớp | Đạt |
| Q-A51 hạn 10 phút từ `.env` | `AuthProperties.passwordResetTtl` (bắt buộc, không mặc định), `unipass.auth.password-reset-ttl`, `PASSWORD_RESET_TOKEN_TTL_MINUTES` trong `.env.example`, `.env`, compose | T91, U28 | Đọc khớp | Đạt |
| Q-A52 lỗi token | `ResetTokenInvalid` → 401 `RESET_TOKEN_INVALID` trong `AuthProblems` | T90–T93 | Đọc khớp | Đạt |
| Mở đường dẫn | `SecurityConfig.OPEN_POSTS` thêm `/auth/password-resets/verify` | T93 | Đọc khớp | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: domain không import Spring; mỗi hàm một chú thích nguồn; không có khóa trong mã; OpenAPI tiếng Anh; `mvnw compile` thành công | Đạt |
| Logic | Đọc khớp | Đạt |
| Ca trong TEST.md | Chưa chạy | T86–T93 đạt; T7–T10, T17, T28, T33, T72, T83 viết lại vẫn đạt; luồng 3 bước chạy thật trên Docker + Mailpit |
| Unit test | Chưa chạy | U28 đạt; U22 thêm ý biến mới; toàn bộ lệnh 187/187 |

Ghi chú:

1. `PasswordChangedAt` so ở mức mili giây (PostgreSQL lưu micro giây, `Instant.toEpochMilli` cắt cùng cách ở lúc cấp và lúc dùng). Tài khoản chưa đổi mật khẩu lần nào thì `pca = 0`.
2. Token đặt lại thiếu `login_at` nên trước đây cũng đã bị `SessionJwtConverter` từ chối; kiểm `purpose` làm việc này rõ ràng.
3. Test cũ (`IamTestFixture`, `SignInScenarioTest` T7–T10, T17, T28, T33, T72, T83, `AuthControllerTest`, `AuthPropertiesTest`, `TestDatabase`, `PassengerProfileControllerTest`, `SwaggerDocsTest`) gọi chữ ký cũ hoặc thiếu thuộc tính mới nên chưa biên dịch / khởi động được; bước 4 sửa như PLAN §14.
4. srs-01 UP-IAM-13 và overview chương 2, 3 đã cập nhật; chương 3 ghi «Chưa dán» đến khi bước 4 xong.
5. Bước 4: `AuthProperties` kiểm `PASSWORD_RESET_TOKEN_TTL_MINUTES` sau cùng (trước đó kiểm đầu tiên làm test «khóa 31 byte» hỏng vì lý do khác). Đổi thứ tự kiểm, không đổi hành vi.
6. Chạy thật xong đã đặt lại mật khẩu `auditor.fmc@unipass.test` về `Password@123`.

### 6.5 Đối chiếu sửa 3 lỗi review (bước 3)

Kết luận: `KHỚP SPEC` (bước 4, 20/10/2026: T29, T94–T100, U29 đạt; 202/202; Docker: Flyway 15, xin lại 3 lần đều 202 và chỉ 1 thư)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B45, Q-A53, Q-A54 luôn 202, xin lại trong 60 giây không gửi | `RequestPasswordReset.request` bắt `OtpResendTooSoon` (ném trước khi lưu và gửi; `OtpChallenges` không có `@Transactional` riêng nên không đánh dấu rollback); `AuthController` bỏ 429, sửa mô tả | T29, T94, T95, T96 | Đọc khớp | Đạt |
| B46, Q-A56 unique địa chỉ đã xác minh | `V15__mfa_verified_destination_unique.sql`; `01-iam-rbac.md` | T97 | Đọc khớp | Đạt |
| B47 vi phạm unique lúc commit → 409 theo luồng | `UniqueViolations.isAddressTaken` (tên ràng buộc, không phân biệt hoa thường); `AuthController.identifierTakenOnRace` cho `/registrations`, `/registrations/verify`; `PassengerContactController.verify` → `ContactTaken`; ràng buộc khác ném lại | T98, U29 | Đọc khớp | Đạt |
| B48, Q-A58 cập nhật đồng thời → 409 `CONCURRENT_UPDATE` | `ProblemDetailAdvice.handleConcurrentUpdate`; OpenAPI 409 ở `/confirm` | T99, T100 | Đọc khớp | Đạt |
| Q-A55, Q-A57, Q-A59 phạm vi ngoài | SPECS §2 | — | Đọc khớp | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: domain không đổi; mỗi hàm một chú thích nguồn; không sửa `V14`; không thêm thư viện; OpenAPI tiếng Anh; `mvnw compile` thành công | Đạt |
| Logic | Đọc khớp | Đạt |
| Ca trong TEST.md | Chưa chạy | T29 (kết quả mới), T94–T100 đạt; T98 (d) kiểm như ghi chú 1 |
| Unit test | Chưa chạy | U29 đạt; toàn bộ lệnh 202/202 |

Ghi chú:

1. T98 (d) «ràng buộc khác → 500»: `MockMvc` không chạy trang lỗi của Spring Boot, nên trong test lỗi sẽ ném ra khỏi `perform` thay vì thành 500. Bước 4 kiểm «lỗi không bị đổi thành 409 và giữ nguyên lớp `DataIntegrityViolationException`». Thân 500 không có stack trace là mặc định của Spring Boot (`server.error.include-stacktrace=never`, `include-message=never`); không có cấu hình nào trong dự án đổi giá trị này.
2. Lời gọi thua cuộc đua đăng ký vẫn đã gửi mã OTP trước khi commit hỏng; tài khoản và yếu tố của nó không được lưu nên mã đó vô dụng.
3. `SchemaMigrationTest` đang mong phiên bản 14; bước 4 đổi thành 15.
4. Bước 4: `OptimisticLockTest` nằm ở gói `vn.unipass` (dùng `TestDatabase`) nên lệnh test thêm `vn.unipass.OptimisticLockTest`; DELIVERY và overview cập nhật lệnh.
