# 01 – IAM & RBAC

## 1. Phạm vi

- Xác thực (authentication) cho 3 loại chủ thể: **nhân viên** (nhà vận hành, Trung tâm QL&ĐH, Sở Giao thông Vận tải, Sở Tài chính), **hành khách** (app), **dịch vụ/đối tác** (cổng thanh toán, hệ thống nhà vận hành).
- Phân quyền (authorization) bằng **RBAC** có phạm vi dữ liệu (data scope) và **tách nhiệm vụ** (separation of duties).
- Thiết bị AFC **không** đăng nhập bằng tài khoản người dùng; xác thực bằng chứng chỉ (xem `tblDeviceCredential`, domain 02). P0 dùng token thiết bị: secret riêng mỗi thiết bị, chỉ lưu bản băm **[Q33]**. Chỗ lưu chưa chốt **[Q35]**.
- Nhân viên có qua seed lúc triển khai, hoặc do `SYS_ADMIN` hay `ORG_ADMIN` (admin của từng tổ chức) tạo. Không có đăng ký công khai cho nhân viên **[Q27, Q37]**.
- Nhân viên đăng nhập bằng email, mật khẩu và OTP qua email, mỗi lần đăng nhập **[Q39]**.
- Hành khách tự đăng ký bằng email, mật khẩu và OTP qua email. Sau đó đăng nhập bằng email và mật khẩu, không cần OTP **[Q29, Q41]**.
- Phiên đăng nhập lưu ở máy chủ bằng thư viện Spring Session JDBC (`tblUserSession`, `tblUserSession_ATTRIBUTES`), không dùng JWT cho người dùng **[Q40, Q55, Q60]**. Thay đổi ngày 22–23/10/2026 theo UNI-11.

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblUserAccount ||--o| tblStaff : "1-1 shared PK"
  tblUserAccount ||--o| tblServiceClient : "1-1 shared PK"
  tblUserAccount ||--o{ tblUserSession : "1-n logic (PRINCIPAL_NAME)"
  tblUserSession ||--o{ tblUserSession_ATTRIBUTES : "1-n"
  tblUserAccount ||--o{ tblMfaFactor : "1-n"
  tblUserAccount ||--o{ tblUserRole : "1-n"
  tblRole ||--o{ tblUserRole : "1-n"
  tblRole ||--o{ tblRolePermission : "1-n"
  tblPermission ||--o{ tblRolePermission : "1-n"
  tblRole ||--o{ tblRoleConflict : "n-n self"
  tblRole ||--o{ tblRoleOrganizationType : "1-n"
  tblOrganization ||--o{ tblStaff : "1-n"
  tblOrganization ||--o{ tblUserRole : "scope"

  tblUserAccount {
    uuid UserAccountId PK
    varchar UserType
    varchar LoginIdentifier UK
  }
  tblUserSession {
    char PRIMARY_ID PK
    char SESSION_ID UK
    varchar PRINCIPAL_NAME
  }
  tblUserSession_ATTRIBUTES {
    char SESSION_PRIMARY_ID "PK, FK"
    varchar ATTRIBUTE_NAME PK
  }
  tblMfaFactor {
    uuid MfaFactorId PK
    uuid UserAccountId FK
    varchar FactorType
    varchar OtpPurpose
  }
  tblStaff {
    uuid StaffId "PK, FK"
    int OrganizationId FK
  }
  tblRole {
    smallint RoleId PK
    varchar RoleCode UK
    varchar DataScope
  }
  tblPermission {
    smallint PermissionId PK
    varchar PermissionCode UK
  }
  tblRolePermission {
    smallint RoleId "PK, FK"
    smallint PermissionId "PK, FK"
  }
  tblUserRole {
    bigint UserRoleId PK
    uuid UserAccountId FK
    smallint RoleId FK
    int OrganizationId FK
  }
  tblRoleOrganizationType {
    smallint RoleId "PK, FK"
    varchar OrganizationType PK
  }
```

`tblPassenger` (domain 03) liên kết 1–0..1 tới `tblUserAccount` qua `UserAccountId` (hành khách có thể chưa có tài khoản: trẻ em, khách quẹt thẻ ngân hàng).

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblUserAccount` | E – UUIDv7 | Điểm gốc của định danh; ID gắn với phiên đăng nhập và mọi cột `CreatedBy` toàn hệ thống → không đoán được, sinh ở app |
| `tblStaff`, `tblServiceClient` | S – chung PK | Là *vai trò chuyên biệt* của một tài khoản: `StaffId = UserAccountId`. Không có ID thứ hai → không thể lệch pha, JOIN 1 bước |
| `tblRole`, `tblPermission` | R – `smallint` + Code | Vài chục dòng; mã (`SETTLEMENT_APPROVER`, `SETTLEMENT:APPROVE`) là thứ code/seed tham chiếu, `Id` chỉ để JOIN gọn |
| `tblUserRole` | bigint identity | Có thể có nhiều bản ghi (gán lại theo thời gian); PK riêng vì khóa tự nhiên chứa cột nullable (`OrganizationId`) |
| `tblUserSession`, `tblUserSession_ATTRIBUTES` | Do thư viện | Schema của Spring Session JDBC: `PRIMARY_ID` và `SESSION_ID` là chuỗi UUID 36 ký tự do thư viện sinh. Không theo quy ước tên cột PascalCase vì thư viện cố định tên cột **[Q60]** |
| `tblMfaFactor` | E – UUIDv7 | Mã OTP chỉ lưu bản băm |
| `tblRolePermission`, `tblRoleConflict`, `tblRoleOrganizationType` | J – khóa ghép | Không cần ID riêng |

Code P0 sinh lớp E bằng UUID v4 của Hibernate thay v7 (UNI-13 Q71c, xem README §4).

`UserAccountId = 00000000-0000-7000-8000-000000000001` được **seed cố định** cho tài khoản `SYSTEM` (job, migration, ingest thiết bị) để `CreatedBy NOT NULL` luôn hợp lệ.

## 4. Chi tiết bảng

### 4.1 `tblUserAccount` — tài khoản đăng nhập (AC-FULL)

> **Mục đích:** Đây là bảng gốc lưu thông tin đăng nhập (định danh, mật khẩu đã băm, trạng thái khóa/mở) dùng chung cho cả ba loại chủ thể của hệ thống: nhân viên, hành khách và tài khoản dịch vụ máy-máy. Mọi lượt đăng nhập, đổi mật khẩu, khóa tài khoản do nhập sai nhiều lần đều thao tác trên bảng này. `UserAccountId` của nó là chủ của mỗi phiên đăng nhập (`tblUserSession`), và là giá trị của cột `CreatedBy` trong hầu hết các bảng khác. Tài khoản được tạo khi admin tạo nhân viên, khi hành khách đăng ký trên app, hoặc khi thiết lập một tài khoản dịch vụ đối tác; sau đó bảng này được dùng ở mọi bước xác thực và truy vết nguồn gốc dữ liệu.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| UserAccountId | uuid | NN | PK | UUIDv7 |
| UserType | varchar(10) | NN | | `STAFF`, `PASSENGER`, `SERVICE` |
| LoginIdentifier | citext | NN | UX | Email đã bỏ khoảng trắng hai đầu, so sánh không phân biệt hoa thường, với cả `STAFF` và `PASSENGER` **[Q38, Q29]**. Duy nhất trên toàn hệ thống: một email chỉ thuộc một tài khoản **[Q80]**. Là *định danh đăng nhập*, không phải khóa; có thể đổi |
| PasswordHash | varchar(255) | NULL | | BCrypt (đổi từ Argon2id ngày 17/10/2026, **[Q32]**). NULL với tài khoản không đăng nhập bằng mật khẩu (`SYSTEM`) |
| Status | varchar(15) | NN | | `PENDING`, `ACTIVE`, `LOCKED`, `DISABLED` |
| FailedLoginCount | smallint | NN | | Khóa tạm khi vượt ngưỡng |
| LockedUntil | timestamptz | NULL | | |
| LastLoginAt | timestamptz | NULL | | |
| PasswordChangedAt | timestamptz | NULL | | |
| MustChangePassword | bool | NN | | True khi admin vừa tạo nhân viên với mật khẩu tạm **[Q38]** |

Ràng buộc: `CK_UserType_Status`. Index: `UX (LoginIdentifier)` trên toàn bảng **[Q80, 23/10/2026]**, giữ như migration V02. Bản 22/10 (Q42) cho một email vừa là nhân viên vừa là hành khách; Q80 bỏ điều đó vì nhân viên và hành khách đăng nhập chung một endpoint, hệ thống nhận loại tài khoản từ email. Hệ quả:
- Không đăng ký tài khoản hành khách bằng email đã có tài khoản nhân viên.
- Không tạo nhân viên bằng email đã có tài khoản hành khách.

Vòng đời tài khoản `PASSENGER` **[Q41, Q42]**:
- Đăng ký tạo tài khoản `PENDING`.
- Nhập đúng OTP `REGISTER` thì sang `ACTIVE`.
- Tài khoản `PENDING` quá 24 giờ (tính từ `CreatedAt`) được dùng lại khi đăng ký lại cùng email: ghi mật khẩu mới, gửi OTP mới.
- Tài khoản `DISABLED` giữ email.

Mật khẩu mới: tối thiểu 8 ký tự, có chữ hoa, chữ thường, số và ký tự đặc biệt **[Q45]** (srs-01 UP-IAM-28).

### 4.2 `tblStaff` — hồ sơ nhân viên (AC-FULL)

> **Mục đích:** Bảng lưu hồ sơ nghiệp vụ của nhân viên (mã nhân viên, họ tên, chức danh, tổ chức công tác) — là phần mở rộng 1-1 của `tblUserAccount`, tách riêng vì không phải mọi tài khoản đều là nhân viên (hành khách, tài khoản dịch vụ không cần các thông tin này). Dữ liệu này phục vụ việc xác định nhân viên thuộc đơn vị nào (nhà vận hành, Trung tâm QL&ĐH, Sở Giao thông Vận tải, Sở Tài chính...) để từ đó giới hạn phạm vi dữ liệu họ được thấy và được thao tác. `SYS_ADMIN` hoặc `ORG_ADMIN` của tổ chức tạo và cập nhật bản ghi khi tuyển dụng, điều chuyển hoặc chấm dứt công tác nhân viên **[Q37]**.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| StaffId | uuid | NN | PK, FK→tblUserAccount | Chung PK (lớp S) |
| OrganizationId | int | NN | FK→tblOrganization | Nhân viên thuộc đúng 1 tổ chức tại một thời điểm |
| StaffCode | varchar(30) | NN | UX | Mã nhân viên nội bộ |
| FullName | varchar(150) | NN | | |
| Email, PhoneNumber | varchar | NULL | | PII |
| JobTitle | varchar(100) | NULL | | |
| IsActive | bool | NN | | |

Quan hệ: `tblUserAccount 1 — 0..1 tblStaff`. Nhân viên chuyển công tác → cập nhật `OrganizationId` và ghi `tblAuditLog`; các `tblUserRole` có `OrganizationId` cũ phải bị thu hồi (job/trigger).

### 4.3 `tblServiceClient` — tài khoản dịch vụ (AC-FULL)

> **Mục đích:** Bảng này cấp "tài khoản đăng nhập" cho các hệ thống máy-máy chứ không phải con người — ví dụ cổng thanh toán (VNPAY), hệ thống truyền dữ liệu của nhà vận hành bus/BRT/metro. Cũng giống `tblStaff`, đây là phần mở rộng 1-1 của `tblUserAccount` nhưng mang thông tin đặc thù cho tích hợp hệ thống: client secret, danh sách IP được phép gọi, hạn dùng secret. Nó được dùng khi các hệ thống đối tác gọi API của UniPass (ví dụ xác nhận thanh toán, nạp dữ liệu chuyến đi) và cần được xác thực, giới hạn quyền truy cập như một "người dùng" thông thường trong RBAC.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ServiceClientId | uuid | NN | PK, FK→tblUserAccount | Chung PK |
| ClientName | varchar(100) | NN | | Vd: `VNPAY_GATEWAY`, `TRANSERCO_BUS_FEED` |
| OrganizationId | int | NULL | FK→tblOrganization | Đối tác sở hữu |
| SecretHash | varchar(255) | NN | | Client secret đã băm |
| AllowedIpCidr | cidr[] | NULL | | Whitelist IP |
| SecretExpiresAt | timestamptz | NULL | | Bắt buộc xoay vòng |

### 4.4 `tblUserSession`, `tblUserSession_ATTRIBUTES` — phiên đăng nhập (Spring Session JDBC)

> **Thay đổi 22–23/10/2026 [Q40, Q55, Q60]:** phiên thay `tblRefreshToken` của bản trước, vì thiết kế không còn dùng JWT kèm refresh token cho người dùng. Ngày 23/10/2026 chọn thư viện Spring Session JDBC thay cho bảng tự viết. Schema là script PostgreSQL của thư viện (`org/springframework/session/jdbc/schema-postgresql.sql`), đổi tên bảng thành `tblUserSession` bằng cấu hình tên bảng của thư viện, và chạy bằng Flyway. Thư viện tự đặt tên bảng thuộc tính bằng tên bảng chính cộng `_ATTRIBUTES`.

> **Mục đích:** Hai bảng này giữ mỗi phiên làm việc của một người dùng trên web. Khi đăng nhập thành công (với nhân viên là sau khi nhập đúng OTP), thư viện tạo một phiên và đưa cho trình duyệt mã phiên trong cookie. Mỗi request, thư viện tra phiên theo mã đó để biết ai đang gọi và phiên còn hiệu lực không. Nhờ đó đăng xuất có hiệu lực ngay ở máy chủ, admin khóa nhân viên thì phiên của người đó bị xóa luôn, và mỗi nhân viên chỉ giữ một phiên tại một thời điểm (QĐ 3680 Điều 12.8.e).

`tblUserSession` (cột do thư viện cố định):

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PRIMARY_ID | char(36) | NN | PK | Khóa nội bộ của thư viện |
| SESSION_ID | char(36) | NN | UX | Mã phiên, lưu nguyên văn, chính là giá trị trong cookie **[Q60]** |
| CREATION_TIME | bigint | NN | | Mili giây epoch. Dùng để kiểm thời gian tối đa |
| LAST_ACCESS_TIME | bigint | NN | | |
| MAX_INACTIVE_INTERVAL | int | NN | | Giây. Nhân viên: 1800 (30 phút) **[Q40]** |
| EXPIRY_TIME | bigint | NN | IX | Thư viện dọn phiên hết hạn theo cột này |
| PRINCIPAL_NAME | varchar(100) | NULL | IX | `UserAccountId` dạng chuỗi. Không dùng email vì email đổi được, còn `UserAccountId` thì không (§4.1) |

`tblUserSession_ATTRIBUTES` (cột do thư viện cố định):

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SESSION_PRIMARY_ID | char(36) | NN | PK, FK→tblUserSession.PRIMARY_ID ON DELETE CASCADE | |
| ATTRIBUTE_NAME | varchar(200) | NN | PK | Vd `SPRING_SECURITY_CONTEXT` |
| ATTRIBUTE_BYTES | bytea | NN | | Giá trị thuộc tính, mặc định dùng JDK serialization |

Luật phiên **[Q40, Q47, Q49, Q60]**:
- **Nhân viên:**
  - Cookie không có `Max-Age`, nên đóng trình duyệt là mất.
  - Không thao tác 30 phút thì hết phiên (`MAX_INACTIVE_INTERVAL`, thư viện tự gia hạn).
  - Tối đa 8 giờ kể từ `CREATION_TIME`. Thư viện không có sẵn giới hạn này, ứng dụng tự kiểm.
  - Một phiên cùng lúc, qua kiểm soát phiên đồng thời của Spring Security với `SpringSessionBackedSessionRegistry`.
- **Hành khách:**
  - Đóng trình duyệt không mất phiên.
  - Tối đa 30 ngày kể từ `CREATION_TIME`, cùng cách kiểm tự viết.
  - Không giới hạn số phiên.
- **Xóa phiên:**
  - Đăng xuất xóa phiên đó.
  - Khóa tài khoản và đặt lại mật khẩu xóa mọi phiên của người đó.
  - Đổi mật khẩu xóa mọi phiên khác.
  - Tìm phiên theo `PRINCIPAL_NAME` (`FindByIndexNameSessionRepository`).
- **Lý do xóa** (`LOGOUT`, `NEW_LOGIN`, `ACCOUNT_DISABLED`, `PASSWORD_CHANGED`) ghi vào `tblSystemLog`, vì thư viện xóa hẳn dòng phiên.
- Mọi thời hạn đọc từ `.env` (srs-01 UP-IAM-14, UP-IAM-23, UP-IAM-24).

Rủi ro chấp nhận **[Q60]:** `SESSION_ID` lưu nguyên văn. Ai đọc được bảng này thì dùng được các phiên đang mở.

### 4.5 `tblMfaFactor` — phương thức nhận mã và mã OTP đang chờ (AC-FULL)

> **Mục đích:** Bảng lưu các phương thức xác thực thêm mà một tài khoản đã đăng ký, ví dụ ứng dụng TOTP (Google Authenticator), OTP qua SMS hoặc email. Mỗi phương thức cũng giữ *mã OTP đang chờ* của nó (nếu có): mã dùng cho việc gì, hết hạn lúc nào, đã nhập sai mấy lần, và đã gửi bao nhiêu lần. Trong P0, mỗi nhân viên và hành khách có một phương thức là email. Bảng này dùng khi hành khách xác minh email lúc đăng ký, khi nhân viên đăng nhập (mỗi lần), và khi ai đó quên mật khẩu. Bảng chỉ lưu bản băm của mã.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| MfaFactorId | uuid | NN | PK | |
| UserAccountId | uuid | NN | FK, IX | |
| FactorType | varchar(15) | NN | | `TOTP`, `SMS_OTP`, `EMAIL_OTP` |
| SecretEnc | bytea | NULL | | Mã hóa phong bì (KMS). Dùng cho `TOTP`, NULL với `EMAIL_OTP` / `SMS_OTP` |
| Destination | varchar(150) | NULL | | Email hoặc số E.164 nhận mã **[Q23]**. P0: email của tài khoản |
| IsVerified | bool | NN | | True sau lần đầu nhập đúng OTP gửi tới `Destination` |
| OtpPurpose | varchar(20) | NULL | | Mục đích của mã đang chờ: `REGISTER`, `LOGIN`, `RESET_PASSWORD` **[Q54]**. NULL khi không có mã chờ |
| OtpHash | varchar(255) | NULL | | BCrypt của mã 6 chữ số ngẫu nhiên đang chờ. Không lưu mã thô **[Q23]** |
| OtpExpiresAt | timestamptz | NULL | | `OtpSentAt` + 3 phút **[Q23]** |
| OtpFailedCount | smallint | NN | | Số lần nhập sai mã đang chờ. Đủ 5 thì hủy mã **[Q23]** |
| OtpSentAt | timestamptz | NULL | | Lần gửi gần nhất. Chặn gửi lại trong 60 giây **[Q39]** |
| OtpSendCount | smallint | NN | | Số lần đã gửi trong cửa sổ hiện tại **[Q39]** |
| OtpSendWindowStartAt | timestamptz | NULL | | Đầu cửa sổ 15 phút để đếm `OtpSendCount` **[Q39]** |

Ràng buộc:
- `CK ((OtpHash IS NULL) = (OtpExpiresAt IS NULL))`.
- `CK ((OtpHash IS NULL) = (OtpPurpose IS NULL))`.
- `CK (OtpPurpose IN ('REGISTER', 'LOGIN', 'RESET_PASSWORD'))`.
- `UX (UserAccountId, FactorType)`.

**P0 [Q23 ngày 17/10/2026, sửa theo Q39 và Q54 ngày 22/10/2026]:**
- Mỗi tài khoản `STAFF` và `PASSENGER` có một dòng `FactorType = EMAIL_OTP`, `Destination` = email.
- **Một mã đang chờ cho mỗi tài khoản.** Sinh mã mới, với bất kỳ mục đích nào, thì ghi đè mã cũ và `OtpFailedCount` về 0.
  - Ví dụ: nhân viên đang chờ OTP đăng nhập, rồi sang màn quên mật khẩu và nhập email. Mã đăng nhập bị thay bằng mã `RESET_PASSWORD`.
  - Điều này chấp nhận được, vì quên mật khẩu bắt đầu bằng bước nhập email, tức người dùng đã rời luồng đăng nhập **[Q54]**.
- **Đúng mục đích:** luồng nào chỉ nhận mã có `OtpPurpose` của luồng đó. Mã `LOGIN` không dùng được để đặt lại mật khẩu.
- **Nhập đúng trước hạn:** xóa `OtpHash`, `OtpExpiresAt`, `OtpPurpose`, vì mã chỉ dùng một lần.
- **Nhập sai:** tăng `OtpFailedCount`. Với `LOGIN`, tăng thêm `tblUserAccount.FailedLoginCount` (srs-01 UP-IAM-12). Sai đủ 5 thì xóa mã, phải yêu cầu mã mới.
- **Gửi mã:**
  - Nếu `OtpSendWindowStartAt` trống hoặc đã quá 15 phút: đặt `OtpSendWindowStartAt` = now và `OtpSendCount` = 0.
  - Từ chối nếu `OtpSendCount` ≥ 5, hoặc nếu `OtpSentAt` cách now chưa đủ 60 giây.
  - Gửi được thì `OtpSendCount` + 1 và `OtpSentAt` = now.
  - Giới hạn áp cho cả ba mục đích **[Q50]**.
- Mã gửi qua cổng `OtpSender`. Bản dev gửi bằng `JavaMailSender` vào Mailpit **[Q26]**.

**MFA trong P0:** nhân viên nhập OTP ở *mỗi lần đăng nhập* (srs-01 UP-IAM-21). Bắt buộc MFA lại *riêng cho từng thao tác* có quyền `IsSensitive = true` (duyệt bù trừ, khóa kỳ, thay đổi giá) vẫn để trên giấy.

### 4.6 `tblRole` (AC-FULL)

> **Mục đích:** Đây là danh mục các "vai trò" trong hệ thống — ví dụ nhân viên quầy bán vé, kế toán nhà vận hành, người lập bù trừ, người duyệt bù trừ, cán bộ giám sát của Sở Giao thông Vận tải... Vai trò gom nhóm một tập quyền hạn lại với nhau và quy định phạm vi dữ liệu mặc định (`DataScope`) mà người giữ vai trò đó được xem/thao tác, ví dụ chỉ dữ liệu của tổ chức mình hay toàn hệ thống. Danh mục này do quản trị hệ thống khai báo/seed từ đầu (các vai trò hệ thống không được xóa) và được gán cho từng tài khoản thông qua `tblUserRole`; khi quyền của một vai trò thay đổi, `PermissionsUpdatedAt` được cập nhật để làm mới cache quyền.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RoleId | smallint | NN | PK | identity |
| RoleCode | varchar(50) | NN | UX | |
| RoleName | varchar(150) | NN | | |
| RoleScopeType | varchar(15) | NN | | `GLOBAL`: gán không cần tổ chức. `ORGANIZATION`: bắt buộc `tblUserRole.OrganizationId` |
| DataScope | varchar(20) | NN | | `ALL`, `OWN_ORGANIZATION`, `OWN_RECORDS` – mặc định lọc dữ liệu (row-level) |
| IsSystemRole | bool | NN | | Role seed, không cho xóa |
| PermissionsUpdatedAt | timestamptz | NN | | Tăng khi đổi quyền → vô hiệu cache quyền (Redis key chứa mốc này) |

### 4.7 `tblPermission` (AC-FULL)

> **Mục đích:** Bảng danh mục các quyền hạn chi tiết nhất trong hệ thống, mỗi quyền gắn với một hành động cụ thể trên một loại tài nguyên nghiệp vụ, ví dụ `SETTLEMENT:APPROVE` (duyệt bù trừ), `TICKET:SELL_COUNTER` (bán vé tại quầy), `AUDIT:READ` (xem nhật ký kiểm toán). Đây là đơn vị nhỏ nhất để kiểm soát truy cập — một vai trò sẽ được gán một tập các quyền này thông qua `tblRolePermission`. Cờ `IsSensitive` đánh dấu các quyền liên quan đến tiền/chính sách giá để hệ thống bắt buộc xác thực MFA và ghi log đầy đủ khi sử dụng. Danh mục này do đội ngũ phát triển/quản trị hệ thống định nghĩa và seed sẵn, ít thay đổi trong vận hành hàng ngày.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PermissionId | smallint | NN | PK | |
| PermissionCode | varchar(80) | NN | UX | Định dạng `RESOURCE:ACTION`, vd `SETTLEMENT:APPROVE` |
| ResourceCode | varchar(50) | NN | | |
| ActionCode | varchar(30) | NN | | `READ`, `CREATE`, `UPDATE`, `DELETE`, `APPROVE`, `EXPORT`, `RUN`… |
| IsSensitive | bool | NN | | Bắt buộc MFA + ghi audit đầy đủ |
| Description | varchar(300) | NULL | | |

### 4.8 `tblRolePermission` — phân rã n–n Role ↔ Permission (AC-NONE)

> **Mục đích:** Đây là bảng nối thể hiện quan hệ nhiều-nhiều giữa vai trò và quyền hạn: một vai trò có thể có nhiều quyền, và một quyền có thể thuộc nhiều vai trò khác nhau (ví dụ `SETTLEMENT:READ` vừa thuộc vai trò kế toán nhà vận hành vừa thuộc vai trò kiểm toán). Bảng này cần tách riêng vì quan hệ n-n không thể biểu diễn trực tiếp bằng khóa ngoại đơn giữa hai bảng `tblRole` và `tblPermission`. Khi quản trị viên cấu hình hoặc điều chỉnh ma trận quyền (ví dụ bổ sung quyền mới cho một vai trò), thao tác thực chất là thêm/xóa dòng trong bảng này; hệ thống đọc bảng này ở bước đăng nhập để gộp toàn bộ quyền của người dùng.

| Cột | Kiểu | Null | Khóa |
|---|---|---|---|
| RoleId | smallint | NN | PK, FK→tblRole |
| PermissionId | smallint | NN | PK, FK→tblPermission |
| GrantedAt | timestamptz | NN | |

Index phụ: `IX (PermissionId, RoleId)` để trả lời "role nào có quyền này".

### 4.9 `tblUserRole` — phân rã n–n UserAccount ↔ Role (AC-FULL)

> **Mục đích:** Bảng này ghi nhận việc gán vai trò cho từng tài khoản cụ thể — ví dụ "tài khoản A giữ vai trò Kế toán nhà vận hành tại tổ chức Transerco từ ngày X". Nó phục vụ các tình huống thực tế như: một nhân viên có thể được cấp nhiều vai trò, một vai trò có thể được ủy quyền tạm thời (có `ValidFrom`/`ValidTo`, ví dụ nghỉ phép bàn giao quyền duyệt), và việc gán vai trò luôn gắn với phạm vi tổ chức (`OrganizationId`) để một nhân viên không thể vô tình có quyền trên dữ liệu của tổ chức khác. `SYS_ADMIN` hoặc `ORG_ADMIN` (`GrantedBy`) tạo/thu hồi các dòng này khi tuyển dụng, điều chuyển, hoặc ủy quyền tạm thời; hệ thống đọc bảng này ở mỗi request để xác định tập vai trò hiệu lực của người dùng.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| UserRoleId | bigint | NN | PK | |
| UserAccountId | uuid | NN | FK, IX | |
| RoleId | smallint | NN | FK | |
| OrganizationId | int | NULL | FK→tblOrganization | Phạm vi tổ chức (NULL = toàn cục). Dùng cho role `ORGANIZATION` |
| ValidFrom | timestamptz | NN | | |
| ValidTo | timestamptz | NULL | | Ủy quyền tạm thời |
| GrantedBy | uuid | NN | FK→tblUserAccount | |
| Reason | varchar(300) | NULL | | |

Ràng buộc: `UX (UserAccountId, RoleId, COALESCE(OrganizationId,0)) WHERE ValidTo IS NULL`; `CK`: role `ORGANIZATION` ⇒ `OrganizationId NOT NULL`.

### 4.10 `tblRoleConflict` — tách nhiệm vụ (AC-NONE)

> **Mục đích:** Bảng khai báo các cặp vai trò bị coi là xung đột lợi ích và không được phép cùng gán cho một người — ví dụ một người vừa là `CLEARING_OPERATOR` (người lập bù trừ) vừa là `CLEARING_APPROVER` (người duyệt bù trừ) thì có thể tự lập rồi tự duyệt hồ sơ của chính mình, vi phạm nguyên tắc tách nhiệm vụ (maker/checker) trong quy trình tài chính. Đây thực chất là một bảng nối n-n trên chính `tblRole` (tự tham chiếu) để liệt kê các cặp bị cấm. Quản trị hệ thống khai báo danh sách này khi thiết kế phân quyền, và hệ thống kiểm tra nó bằng trigger mỗi khi có người cố gắn thêm một vai trò mới vào `tblUserRole`, từ chối nếu tài khoản đã giữ vai trò xung đột.

| Cột | Kiểu | Null | Khóa |
|---|---|---|---|
| RoleId | smallint | NN | PK, FK |
| ConflictRoleId | smallint | NN | PK, FK |

`CK (RoleId < ConflictRoleId)` để mỗi cặp chỉ lưu một lần. Trigger khi insert `tblUserRole`: từ chối nếu người dùng đã giữ role xung đột (vd `CLEARING_OPERATOR` ↔ `CLEARING_APPROVER`).

### 4.11 `tblRoleOrganizationType` — vai trò được phép theo loại tổ chức (AC-NONE)

> **P0 [Q56, 22/10/2026]:** không tạo bảng. Ánh xạ (srs-01 §3.3) viết cứng thành hằng số trong service, giống cách P0 xử lý `tblRoleConflict`. Bảng này giữ trên giấy.

> **Mục đích:** Bảng nói vai trò nào được gán cho nhân viên thuộc loại tổ chức nào. Ví dụ: `CLEARING_APPROVER` chỉ dành cho nhân viên Trung tâm QL&ĐH, `OPERATOR_ACCOUNTANT` chỉ dành cho nhà vận hành. Khi `SYS_ADMIN` hay `ORG_ADMIN` gán vai trò, hệ thống tra bảng này để chặn việc admin Transerco cấp quyền duyệt bù trừ cho nhân viên của mình. Dữ liệu được seed, ít thay đổi.

| Cột | Kiểu | Null | Khóa |
|---|---|---|---|
| RoleId | smallint | NN | PK, FK→tblRole |
| OrganizationType | varchar(25) | NN | PK. `CHECK` cùng danh sách `tblOrganization.OrganizationType` |

Seed: xem srs-01 §3.3 **[Q36, Q37]**. `PASSENGER` không có dòng nào.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblUserAccount | tblStaff | 1 – 0..1 | StaffId | RESTRICT | Shared PK |
| tblUserAccount | tblServiceClient | 1 – 0..1 | ServiceClientId | RESTRICT | Shared PK |
| tblUserAccount | tblUserSession | 1 – n | `PRINCIPAL_NAME` = `UserAccountId` (logic, không có FK vật lý) | — | Schema của thư viện. Xóa phiên do ứng dụng làm (§4.4) |
| tblUserSession | tblUserSession_ATTRIBUTES | 1 – n | SESSION_PRIMARY_ID | CASCADE | Schema của thư viện |
| tblUserAccount | tblMfaFactor | 1 – n | UserAccountId | CASCADE | |
| tblRole | tblRoleOrganizationType | 1 – n | RoleId | CASCADE | Trên giấy (Q56) |
| tblOrganization | tblStaff | 1 – n | OrganizationId | RESTRICT | |
| tblRole ↔ tblPermission | tblRolePermission | n – n | RoleId, PermissionId | CASCADE | Phân rã |
| tblUserAccount ↔ tblRole | tblUserRole | n – n | UserAccountId, RoleId | RESTRICT | Giữ lịch sử |
| tblRole ↔ tblRole | tblRoleConflict | n – n (self) | RoleId, ConflictRoleId | CASCADE | |
| tblPassenger | tblUserAccount | 0..1 – 1 | tblPassenger.UserAccountId | RESTRICT | Khai báo ở domain 03 |

## 6. Cơ chế phân quyền khi chạy

1. Mỗi request đi qua bốn bước:
   - Đọc cookie phiên.
   - Spring Session tìm phiên theo mã phiên và kiểm hết hạn khi không thao tác. Ứng dụng kiểm thêm thời gian tối đa (§4.4).
   - Tải các `tblUserRole` hợp lệ.
   - Gộp quyền từ `tblRolePermission`, cache theo `(UserAccountId, max(PermissionsUpdatedAt))`.

   Không có JWT cho người dùng **[Q40]**.
2. **Kiểm quyền hành động:** `PermissionCode` của endpoint ∈ tập quyền.
3. **Kiểm phạm vi dữ liệu:** `DataScope` quyết định điều kiện lọc bắt buộc (`OrganizationId = :org` / `TransitAccountId = :own`). `:org` lấy từ `tblStaff.OrganizationId` **[Q34]**. Vai trò `ORGANIZATION` chỉ được gán với `OrganizationId` bằng tổ chức của nhân viên. Tầng truy vấn tự gắn điều kiện; có thể bật PostgreSQL Row Level Security cho bảng báo cáo.
4. **Tách nhiệm vụ theo chứng từ:** `tblSettlementApproval.DecidedBy ≠ tblSettlementRun.CalculatedBy` (domain 08), ngoài `tblRoleConflict`.
5. Quyền `IsSensitive` yêu cầu MFA còn hiệu lực trong phiên. P0: phiên nhân viên chỉ được tạo sau OTP (srs-01 UP-IAM-21). Bắt OTP lại riêng cho từng thao tác vẫn để trên giấy.
6. **Gán vai trò** (srs-01 UP-IAM-20): vai trò phải hợp với loại tổ chức của nhân viên (§4.11; P0 kiểm bằng hằng số trong service, Q56). `ORG_ADMIN` chỉ gán trong tổ chức mình và không tự gán. `SYS_ADMIN` và `ORG_ADMIN` không kiêm vai trò duyệt tiền **[Q37]**.

## 7. Role mẫu và ma trận quyền chính

| RoleCode | Chủ thể | DataScope | Ghi chú |
|---|---|---|---|
| `SYS_ADMIN` | Quản trị hệ thống | ALL | Quản trị tài khoản ở mọi tổ chức, cấp `ORG_ADMIN` và xem thống kê toàn mạng. Không có quyền duyệt tiền **[Q37]** |
| `ORG_ADMIN` | Quản trị tài khoản của một tổ chức | OWN_ORGANIZATION | Tạo nhân viên và gán vai trò trong tổ chức mình. Không có quyền duyệt tiền **[Q37]** |
| `PASSENGER` | Hành khách | OWN_RECORDS | |
| `OPERATOR_STAFF` | Nhân viên quầy/ga | OWN_ORGANIZATION | Bán vé, nạp ví tại quầy |
| `OPERATOR_ACCOUNTANT` | Kế toán nhà vận hành | OWN_ORGANIZATION | Xem đối soát của mình |
| `CLEARING_OPERATOR` | Trung tâm QL&ĐH – lập bù trừ (maker) | ALL | |
| `CLEARING_APPROVER` | Trung tâm QL&ĐH – duyệt bước 1 | ALL | Xung đột với `CLEARING_OPERATOR` |
| `REGULATOR_APPROVER` | Sở Giao thông Vận tải – duyệt bước 2, giám sát | ALL | |
| `FINANCE_VIEWER` | Sở Tài chính | ALL (đọc) | Xem trợ giá |
| `FINANCE_APPROVER` | Sở Tài chính – cùng duyệt cấp 2 khi kỳ có trợ giá | ALL | Thêm 30/10/2026 (UNI-55) **[Q93]** |
| `SUPPORT_AGENT` | Chăm sóc khách hàng | ALL (giới hạn trường PII) | Xử lý khiếu nại |
| `AUDITOR` | Kiểm toán | ALL (đọc) | Xem `tblAuditLog` |

| Permission | PASSENGER | OPERATOR_STAFF | OPERATOR_ACCOUNTANT | CLEARING_OPERATOR | CLEARING_APPROVER | REGULATOR_APPROVER | SUPPORT_AGENT | AUDITOR |
|---|---|---|---|---|---|---|---|---|
| `TICKET:PURCHASE` | ✔ | ✔ | | | | | | |
| `TICKET:SELL_COUNTER` | | ✔ | | | | | | |
| `WALLET:TOPUP` | ✔ | ✔ | | | | | | |
| `RIDE:READ_OWN` | ✔ | | | | | | | |
| `RIDE:READ` | | | org | ✔ | ✔ | ✔ | ✔ | ✔ |
| `ENTITLEMENT:REVIEW` | | | | | | | ✔ | |
| `SETTLEMENT:RUN` | | | | ✔ | | | | |
| `SETTLEMENT:READ` | | | org | ✔ | ✔ | ✔ | | ✔ |
| `STATEMENT:CONFIRM` **[Q16]** | | | org | | | | | |
| `SETTLEMENT:APPROVE` *(sensitive)* | | | | | ✔ (bước 1) | ✔ (bước 2) | | |
| `FAREPOLICY:MANAGE` *(sensitive)* | | | | | | ✔ | | |
| `DISPUTE:RESOLVE` | | | | | | | ✔ | |
| `AUDIT:READ` | | | | | | | | ✔ |
| `FRAUD:VIEW` *(sensitive)* | | | | | ✔ | ✔ | ✔ | ✔ |
| `GATE:TAP` | | ✔ | | | | | | |

`org` = chỉ dữ liệu của tổ chức mình (`DataScope = OWN_ORGANIZATION`).

**Bổ sung 2026-11-05 (UNI-73, quyền đọc kỳ):** `GET /settlement-runs` và `GET /settlement-runs/{id}` cần `SETTLEMENT:READ` (trước đó `SETTLEMENT:RUN`, UNI-66 Q11 (c) hoãn việc này). Người có phạm vi toàn bộ (người lập, hai người duyệt, `FINANCE_APPROVER`, kiểm toán, `FINANCE_VIEWER`) thấy kỳ đầy đủ. Kế toán nhà vận hành (`OWN_ORGANIZATION`) chỉ thấy đầu kỳ (số kỳ, tháng, trạng thái, phiên bản), sao kê và dòng của đơn vị mình; không có tổng tiền, mã băm đầu vào, người lập, ghi chú; danh sách chỉ gồm kỳ đã có sao kê của đơn vị mình, kỳ khác trả 404. Không đổi seed vai trò, không đổi bảng.

**Bổ sung 2026-11-03 (UNI-100 REVIEW-2 R2):** `GATE:TAP` — `POST /taps` chỉ `OPERATOR_STAFF` (Q5 a). Seed `V25__gate_tap_permission.sql`. `FRAUD:VIEW` seed `V23`.

Hai vai trò của Sở Tài chính không có cột riêng ở bảng trên. `FINANCE_VIEWER` và `FINANCE_APPROVER` đều có `SETTLEMENT:READ` và `RIDE:READ`. Từ migration V60, cả hai xem thống kê toàn mạng và lọc theo xe buýt hoặc metro như `SUPPORT_AGENT` của FMC. Chỉ `FINANCE_APPROVER` có thêm `SETTLEMENT:APPROVE` và được tính ở cấp 2 khi kỳ có trợ giá. Cấp duyệt lấy từ `tblApprovalPolicy` (domain 08 §4.11) **[Q76, Q93, Q100]**.

Quyền quản trị tài khoản và xem thống kê **[Q22, Q37]**

| Permission | SYS_ADMIN | ORG_ADMIN |
|---|---|---|
| `STAFF:READ` | ✔ | org |
| `STAFF:CREATE` | ✔ | org |
| `STAFF:UPDATE` (sửa, khóa, mở, đặt mật khẩu tạm) | ✔ | org |
| `USER_ROLE:ASSIGN` (gán và thu hồi) | ✔ | org |
| `RIDE:READ` (xem thống kê toàn mạng, lọc theo xe buýt hoặc metro, V61) | ✔ | |

Người gán ghi vào `tblUserRole.GrantedBy`. P0 seed 11 vai trò ở bảng trên; thêm `FINANCE_APPROVER` thành 12 (30/10/2026, Q93, seed bằng migration mới như UNI-13).

**Khóa và phiên [Q20 ngày 17/10/2026; Q39, Q40, Q54, Q55 ngày 22/10/2026; Q60 ngày 23/10/2026]:**
- Sai 5 lần liên tiếp thì `LockedUntil` = now + 15 phút, hết giờ tự mở. Một lần sai là sai mật khẩu, hoặc sai OTP đăng nhập của nhân viên. Đặt lại mật khẩu bằng OTP cũng mở khóa. Khóa tài khoản theo QĐ 3680 Điều 12.8.đ ([can-cu-qd-3680.md](can-cu-qd-3680.md)).
- Phiên do Spring Session JDBC lưu ở `tblUserSession` và `tblUserSession_ATTRIBUTES` (§4.4, Q60).
  - Nhân viên: không thao tác 30 phút thì hết phiên, tối đa 8 giờ, một phiên cùng lúc; đóng trình duyệt là mất phiên.
  - Hành khách: phiên sống 30 ngày.
- Đăng xuất thu hồi phiên ở máy chủ ngay. Câu này thay Q21, Q24, Q25 của ngày 17/10.
- **Chế độ demo (UNI-76, 11/11/2026):** biến `AUTH_STAFF_LOGIN_OTP_ENABLED` trong `.env`. `true` là chế độ chuẩn, đúng như trên. `false` chỉ để trình diễn: đúng mật khẩu thì nhân viên có phiên ngay, không gửi OTP, `IsVerified` giữ nguyên, khóa tài khoản sau 5 lần sai mật khẩu và ép đổi mật khẩu vẫn áp dụng. Server cảnh báo `WARN` khi khởi động với `false`. Đăng ký và quên mật khẩu vẫn cần OTP. Thiếu biến thì server không khởi động. Không đổi bảng hay cột.
- Mọi OTP (đăng ký, đăng nhập nhân viên, quên mật khẩu) đều 6 chữ số, lưu bản băm trên `tblMfaFactor` cùng mục đích (§4.5), hạn 3 phút, sai 5 lần thì hủy **[Q23, Q54]**.


## 8. Nhật ký thay đổi thiết kế

| Ngày | Task | Thay đổi | Lý do |
|---|---|---|---|
| 2026-11-23 | UNI-91 Q41 | Migration `V51__ai_model_permissions.sql` thêm hai quyền `AI:READ` (xem tập dữ liệu, phiên bản và thẻ mô hình xếp hạng hành trình) và `AI:MANAGE` (tạo, tải lên, xóa tập dữ liệu; huấn luyện; sửa, xóa, đưa phiên bản vào phục vụ) và gán cho `SYS_ADMIN`. Chỉ thêm dòng `tblPermission` và `tblRolePermission`, không đổi bảng hay cột. Không phải quyền tiền, không nhạy cảm. Ma trận §7: `SYS_ADMIN` nay có sáu quyền (bốn quyền tài khoản và hai quyền AI). Test `IamSeedScenarioTest.t7_permissionMatrix` cập nhật theo | Trang quản trị "Mô hình AI" cần quyền riêng; người dùng chốt `SYS_ADMIN` giữ cả hai (UNI-91 Q41, 23/11/2026) |
| 2026-12-02 | UNI-97 Q33, Q39 a | Migration `V52__ai_guard.sql` thêm ba quyền `AI:FRAUD_REVIEW` (nhạy cảm), `AI:MODEL_TRAIN`, `AI:MODEL_PROMOTE` và hai vai trò `AI_TRAINER` (`AI:READ`, `AI:MODEL_TRAIN`), `AI_APPROVER` (`AI:READ`, `AI:MODEL_PROMOTE`). `OPERATOR_STAFF` nhận `AI:FRAUD_REVIEW`. `SYS_ADMIN` không nhận `AI:MODEL_PROMOTE`. Hai tài khoản seed `FMC-007`, `FMC-008` thuộc FMC (srs-01 §3.3): nay có 14 vai trò và 19 tài khoản nhân viên. Chỉ thêm dòng, không đổi bảng hay cột. Test `IamSeedScenarioTest` T6, T7, T9, T10, T12 cập nhật theo | Người huấn luyện không được tự duyệt model của mình (QG6); nhân viên quầy xem và duyệt cảnh báo gian lận |
