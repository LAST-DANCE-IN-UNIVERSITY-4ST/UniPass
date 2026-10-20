# 01 – IAM & RBAC

## 1. Phạm vi

- Xác thực (authentication) cho 3 loại chủ thể: **nhân viên** (nhà vận hành, Trung tâm QL&ĐH, Sở Xây dựng, Sở Tài chính), **hành khách** (app), **dịch vụ/đối tác** (cổng thanh toán, hệ thống nhà vận hành).
- Phân quyền (authorization) bằng **RBAC** có phạm vi dữ liệu (data scope) và **tách nhiệm vụ** (separation of duties).
- Thiết bị AFC **không** đăng nhập bằng tài khoản người dùng; xác thực bằng chứng chỉ (xem `tblDeviceCredential`, domain 02). P0 dùng token thiết bị: secret riêng mỗi thiết bị, chỉ lưu bản băm **[Q33]**. Chỗ lưu chưa chốt **[Q35]**.
- Nhân viên chỉ có qua seed lúc triển khai **[Q27]**. Hành khách tự đăng ký bằng số điện thoại và OTP **[Q29]**.

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblUserAccount ||--o| tblStaff : "1-1 shared PK"
  tblUserAccount ||--o| tblServiceClient : "1-1 shared PK"
  tblUserAccount ||--o{ tblRefreshToken : "1-n"
  tblUserAccount ||--o{ tblMfaFactor : "1-n"
  tblUserAccount ||--o{ tblUserRole : "1-n"
  tblRole ||--o{ tblUserRole : "1-n"
  tblRole ||--o{ tblRolePermission : "1-n"
  tblPermission ||--o{ tblRolePermission : "1-n"
  tblRole ||--o{ tblRoleConflict : "n-n self"
  tblOrganization ||--o{ tblStaff : "1-n"
  tblOrganization ||--o{ tblUserRole : "scope"

  tblUserAccount {
    uuid UserAccountId PK
    varchar UserType
    varchar LoginIdentifier UK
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
```

`tblPassenger` (domain 03) liên kết 1–0..1 tới `tblUserAccount` qua `UserAccountId` (hành khách có thể chưa có tài khoản: trẻ em, khách quẹt thẻ ngân hàng).

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblUserAccount` | E – UUIDv7 | Điểm gốc của định danh; ID nằm trong JWT `sub` và mọi cột `CreatedBy` toàn hệ thống → không đoán được, sinh ở app |
| `tblStaff`, `tblServiceClient` | S – chung PK | Là *vai trò chuyên biệt* của một tài khoản: `StaffId = UserAccountId`. Không có ID thứ hai → không thể lệch pha, JOIN 1 bước |
| `tblRole`, `tblPermission` | R – `smallint` + Code | Vài chục dòng; mã (`SETTLEMENT_APPROVER`, `SETTLEMENT:APPROVE`) là thứ code/seed tham chiếu, `Id` chỉ để JOIN gọn |
| `tblUserRole` | bigint identity | Có thể có nhiều bản ghi (gán lại theo thời gian); PK riêng vì khóa tự nhiên chứa cột nullable (`OrganizationId`) |
| `tblRefreshToken` | E – UUIDv7 + lưu **hash** | Token thô chỉ trả cho client một lần; DB chỉ giữ `TokenHash` |
| `tblRolePermission`, `tblRoleConflict` | J – khóa ghép | Không cần ID riêng |

`UserAccountId = 00000000-0000-7000-8000-000000000001` được **seed cố định** cho tài khoản `SYSTEM` (job, migration, ingest thiết bị) để `CreatedBy NOT NULL` luôn hợp lệ.

## 4. Chi tiết bảng

### 4.1 `tblUserAccount` — tài khoản đăng nhập (AC-FULL)

> **Mục đích:** Đây là bảng gốc lưu thông tin đăng nhập (định danh, mật khẩu đã băm, trạng thái khóa/mở) dùng chung cho cả ba loại chủ thể của hệ thống: nhân viên, hành khách và tài khoản dịch vụ máy-máy. Mọi lượt đăng nhập, đổi mật khẩu, khóa tài khoản do nhập sai nhiều lần đều thao tác trên bảng này, và `UserAccountId` của nó chính là định danh (`sub`) được nhúng vào JWT cũng như cột `CreatedBy` của hầu hết các bảng khác trong toàn hệ thống. Tài khoản được tạo khi nhân viên được cấp quyền truy cập, khi hành khách đăng ký trên app, hoặc khi thiết lập một tài khoản dịch vụ đối tác; sau đó bảng này được dùng ở mọi bước xác thực và truy vết nguồn gốc dữ liệu.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| UserAccountId | uuid | NN | PK | UUIDv7 |
| UserType | varchar(10) | NN | | `STAFF`, `PASSENGER`, `SERVICE` |
| LoginIdentifier | citext | NN | UX | Email/SĐT chuẩn hóa E.164 – là *định danh đăng nhập*, không phải khóa; có thể đổi |
| PasswordHash | varchar(255) | NULL | | BCrypt (đổi từ Argon2id ngày 17/10/2026, **[Q32]**); NULL với hành khách chỉ dùng OTP |
| Status | varchar(15) | NN | | `PENDING`, `ACTIVE`, `LOCKED`, `DISABLED` |
| FailedLoginCount | smallint | NN | | Khóa tạm khi vượt ngưỡng |
| LockedUntil | timestamptz | NULL | | |
| LastLoginAt | timestamptz | NULL | | |
| PasswordChangedAt | timestamptz | NULL | | |
| MustChangePassword | bool | NN | | |

Ràng buộc: `CK_tblUserAccount_UserType_Status (Status <> 'PENDING' OR UserType = 'PASSENGER')` — chỉ hành khách tự đăng ký mới ở `PENDING`; nhân viên do seed nên `ACTIVE`, `SYSTEM` là `DISABLED` (UNI-13 P17, migration `V14`). Index: `UX (LoginIdentifier)`.

Khóa tạm 15 phút dùng `LockedUntil`, `Status` vẫn `ACTIVE`; P0 không dùng `LOCKED` (UNI-13 P7).

### 4.2 `tblStaff` — hồ sơ nhân viên (AC-FULL)

> **Mục đích:** Bảng lưu hồ sơ nghiệp vụ của nhân viên (mã nhân viên, họ tên, chức danh, tổ chức công tác) — là phần mở rộng 1-1 của `tblUserAccount`, tách riêng vì không phải mọi tài khoản đều là nhân viên (hành khách, tài khoản dịch vụ không cần các thông tin này). Dữ liệu này phục vụ việc xác định nhân viên thuộc đơn vị nào (nhà vận hành, Trung tâm QL&ĐH, Sở Xây dựng, Sở Tài chính...) để từ đó giới hạn phạm vi dữ liệu họ được thấy và được thao tác. Phòng Nhân sự/Quản trị hệ thống tạo và cập nhật bản ghi khi tuyển dụng, điều chuyển hoặc chấm dứt công tác nhân viên.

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

### 4.4 `tblRefreshToken` — phiên đăng nhập (AC-MIN)

> **Mục đích:** Bảng theo dõi các phiên đăng nhập còn hiệu lực của một tài khoản, cho phép ứng dụng (web/app) xin cấp lại access token mới mà không bắt người dùng đăng nhập lại liên tục. Nó phục vụ tình huống thực tế như: người dùng mở app sau vài ngày vẫn còn đăng nhập, hoặc hệ thống phát hiện một token cũ bị dùng lại (dấu hiệu rò rỉ/đánh cắp) thì thu hồi toàn bộ "gia đình" token liên quan (`FamilyId`) để chặn truy cập trái phép. Bản ghi được hệ thống backend tạo ra mỗi lần đăng nhập thành công hoặc mỗi lần làm mới token, và chỉ lưu bản băm của token (không lưu token gốc) vì lý do an toàn.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RefreshTokenId | uuid | NN | PK | |
| UserAccountId | uuid | NN | FK, IX | |
| TokenHash | bytea | NN | UX | SHA-256 |
| FamilyId | uuid | NN | IX | Nhóm xoay vòng; phát hiện dùng lại token cũ → thu hồi cả family |
| DeviceInfo | varchar(200) | NULL | | |
| IpAddress | inet | NULL | | |
| ExpiresAt | timestamptz | NN | | |
| RevokedAt | timestamptz | NULL | | |

### 4.5 `tblMfaFactor` (AC-FULL)

> **Mục đích:** Bảng lưu các phương thức xác thực đa lớp (MFA) mà một tài khoản đã đăng ký, ví dụ ứng dụng TOTP (Google Authenticator), OTP qua SMS hoặc email. Mục tiêu nghiệp vụ là tăng an toàn cho các thao tác nhạy cảm — ví dụ nhân viên Trung tâm QL&ĐH duyệt một đợt bù trừ doanh thu, hoặc thay đổi chính sách giá vé — bằng cách bắt buộc xác minh thêm ngoài mật khẩu. Người dùng (chủ yếu là nhân viên có quyền nhạy cảm) đăng ký yếu tố MFA khi được cấu hình bắt buộc, và hệ thống kiểm tra lại yếu tố này mỗi khi họ thực hiện hành động được đánh dấu `IsSensitive = true`.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| MfaFactorId | uuid | NN | PK | |
| UserAccountId | uuid | NN | FK, IX | |
| FactorType | varchar(15) | NN | | `TOTP`, `SMS_OTP`, `EMAIL_OTP` |
| SecretEnc | bytea | NULL | | Mã hóa phong bì (KMS). Dùng cho `TOTP`, NULL với `EMAIL_OTP` / `SMS_OTP` |
| Destination | varchar(150) | NULL | | Email hoặc số E.164 nhận mã **[Q23]** |
| OtpHash | varchar(255) | NULL | | Bản băm mã 6 số đang chờ. Không lưu mã thô. NULL khi không có mã chờ **[Q23]** |
| OtpExpiresAt | timestamptz | NULL | | Lúc sinh mã + 3 phút **[Q23]** |
| OtpFailedCount | smallint | NN | | Số lần nhập sai mã đang chờ. Đủ 5 thì hủy mã **[Q23]** |
| IsVerified | bool | NN | | |

**P0 [Q23, trả lời 17/10/2026]:** bảng này có code, chỉ dùng cho OTP quên mật khẩu. Yêu cầu quên mật khẩu → sinh mã ngẫu nhiên 6 chữ số, lưu `OtpHash` và `OtpExpiresAt`, `OtpFailedCount` về 0, gửi qua cổng `OtpSender` theo `FactorType`. Nhập đúng trước hạn → đặt mật khẩu mới, xóa `OtpHash` và `OtpExpiresAt` (dùng một lần), mở khóa tài khoản. Sai 5 lần → xóa mã, phải yêu cầu mã mới. P0 có một adapter gửi mail vào hộp thư dev. Email thật hoặc SMS là adapter khác, chọn bằng cấu hình `.env`.

`CK (OtpHash IS NULL OR OtpExpiresAt IS NOT NULL)`. `UX (UserAccountId, FactorType)`: một dòng cho mỗi tài khoản và loại yếu tố (UNI-13 P16). `UX_tblMfaFactor_VerifiedDestination (FactorType, Destination) WHERE IsVerified` (migration `V15`, UNI-13 B46): một địa chỉ đã xác minh chỉ thuộc một tài khoản, kể cả khi hai yêu cầu đăng ký hoặc liên kết chạy cùng lúc; dòng chưa xác minh được trùng.

**Bổ sung 19/10/2026 (UNI-13):** ngoài quên mật khẩu, bảng còn dùng cho OTP khi **nhân viên đăng nhập** (mật khẩu đúng → gửi mã về `EMAIL_OTP` → nhập đúng mới cấp token; hành khách đăng nhập không cần OTP) và OTP **đăng ký hành khách**. Hành khách đăng ký có hai dòng: `SMS_OTP` (số điện thoại, chưa dùng vì chưa có adapter SMS) và `EMAIL_OTP` (email, nhận mã). Mã băm bằng HMAC-SHA256 có khóa trong `.env`, đầu vào gồm mục đích (`LOGIN`, `PASSWORD_RESET`, `REGISTER`), `MfaFactorId` và mã, nên mã của mục đích này không dùng được cho mục đích khác. Xin mã mới phải cách mã đang chờ ít nhất 60 giây (tính từ `OtpExpiresAt − 3 phút`, không thêm cột).

**Bổ sung 20/10/2026 (UNI-13 §4.9, §4.10):** hành khách đăng ký bằng **một** phương thức (email hoặc số); `LoginIdentifier` là địa chỉ đó và có một yếu tố cùng loại. Sau khi đăng nhập, hành khách liên kết phương thức còn lại: tạo yếu tố thứ hai, gửi mã mục đích `LINK_CONTACT` tới địa chỉ mới; xác minh xong (`IsVerified = true`) thì đăng nhập được bằng địa chỉ đó (tra `Destination` của yếu tố đã xác minh khi không khớp `LoginIdentifier`). Một email hoặc một số chỉ thuộc một tài khoản: kiểm ở tầng ứng dụng trên `LoginIdentifier`, `Destination` đã xác minh và `tblPassenger` (`Email`, `PhoneHash`); ở DB có `UX_tblUserAccount_LoginIdentifier` và `UX_tblMfaFactor_VerifiedDestination` chặn khi hai yêu cầu chạy cùng lúc. Mỗi tài khoản tối đa một `EMAIL_OTP` và một `SMS_OTP` (đã có `UX (UserAccountId, FactorType)`).

**Bắt buộc MFA** cho các quyền `IsSensitive = true` (duyệt bù trừ, khóa kỳ, thay đổi giá).

### 4.6 `tblRole` (AC-FULL)

> **Mục đích:** Đây là danh mục các "vai trò" trong hệ thống — ví dụ nhân viên quầy bán vé, kế toán nhà vận hành, người lập bù trừ, người duyệt bù trừ, cán bộ giám sát của Sở Xây dựng... Vai trò gom nhóm một tập quyền hạn lại với nhau và quy định phạm vi dữ liệu mặc định (`DataScope`) mà người giữ vai trò đó được xem/thao tác, ví dụ chỉ dữ liệu của tổ chức mình hay toàn hệ thống. Danh mục này do quản trị hệ thống khai báo/seed từ đầu (các vai trò hệ thống không được xóa) và được gán cho từng tài khoản thông qua `tblUserRole`; khi quyền của một vai trò thay đổi, `PermissionsUpdatedAt` được cập nhật để làm mới cache quyền.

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

> **Mục đích:** Bảng này ghi nhận việc gán vai trò cho từng tài khoản cụ thể — ví dụ "tài khoản A giữ vai trò Kế toán nhà vận hành tại tổ chức Transerco từ ngày X". Nó phục vụ các tình huống thực tế như: một nhân viên có thể được cấp nhiều vai trò, một vai trò có thể được ủy quyền tạm thời (có `ValidFrom`/`ValidTo`, ví dụ nghỉ phép bàn giao quyền duyệt), và việc gán vai trò luôn gắn với phạm vi tổ chức (`OrganizationId`) để một nhân viên không thể vô tình có quyền trên dữ liệu của tổ chức khác. Quản trị hệ thống hoặc quản lý trực tiếp (`GrantedBy`) tạo/thu hồi các dòng này khi tuyển dụng, điều chuyển, hoặc ủy quyền tạm thời; hệ thống đọc bảng này ở mỗi lượt đăng nhập để xác định tập vai trò hiệu lực của người dùng.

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

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblUserAccount | tblStaff | 1 – 0..1 | StaffId | RESTRICT | Shared PK |
| tblUserAccount | tblServiceClient | 1 – 0..1 | ServiceClientId | RESTRICT | Shared PK |
| tblUserAccount | tblRefreshToken | 1 – n | UserAccountId | CASCADE | Token là dữ liệu phiên |
| tblUserAccount | tblMfaFactor | 1 – n | UserAccountId | CASCADE | |
| tblOrganization | tblStaff | 1 – n | OrganizationId | RESTRICT | |
| tblRole ↔ tblPermission | tblRolePermission | n – n | RoleId, PermissionId | CASCADE | Phân rã |
| tblUserAccount ↔ tblRole | tblUserRole | n – n | UserAccountId, RoleId | RESTRICT | Giữ lịch sử |
| tblRole ↔ tblRole | tblRoleConflict | n – n (self) | RoleId, ConflictRoleId | CASCADE | |
| tblPassenger | tblUserAccount | 0..1 – 1 | tblPassenger.UserAccountId | RESTRICT | Khai báo ở domain 03 |

## 6. Cơ chế phân quyền khi chạy

1. Đăng nhập → tải `tblUserRole` hợp lệ → gộp quyền từ `tblRolePermission` → cache theo `(UserAccountId, max(PermissionsUpdatedAt))`; JWT chỉ chứa `sub`, danh sách `RoleCode`, `OrganizationId` (không nhét toàn bộ permission).
2. **Kiểm quyền hành động:** `PermissionCode` của endpoint ∈ tập quyền.
3. **Kiểm phạm vi dữ liệu:** `DataScope` quyết định điều kiện lọc bắt buộc (`OrganizationId = :org` / `TransitAccountId = :own`). `:org` lấy từ `tblStaff.OrganizationId` **[Q34]**. Vai trò `ORGANIZATION` chỉ được gán với `OrganizationId` bằng tổ chức của nhân viên. Tầng truy vấn tự gắn điều kiện; có thể bật PostgreSQL Row Level Security cho bảng báo cáo.
4. **Tách nhiệm vụ theo chứng từ:** `tblSettlementApproval.DecidedBy ≠ tblSettlementRun.CalculatedBy` (domain 08), ngoài `tblRoleConflict`.
5. Quyền `IsSensitive` yêu cầu MFA còn hiệu lực trong phiên.

## 7. Role mẫu và ma trận quyền chính

| RoleCode | Chủ thể | DataScope | Ghi chú |
|---|---|---|---|
| `SYS_ADMIN` | Quản trị hệ thống | ALL | Không có quyền duyệt tiền |
| `PASSENGER` | Hành khách | OWN_RECORDS | |
| `OPERATOR_STAFF` | Nhân viên quầy/ga | OWN_ORGANIZATION | Bán vé, nạp ví tại quầy |
| `OPERATOR_ACCOUNTANT` | Kế toán nhà vận hành | OWN_ORGANIZATION | Xem đối soát của mình |
| `CLEARING_OPERATOR` | Trung tâm QL&ĐH – lập bù trừ (maker) | ALL | |
| `CLEARING_APPROVER` | Trung tâm QL&ĐH – duyệt bước 1 | ALL | Xung đột với `CLEARING_OPERATOR` |
| `REGULATOR_APPROVER` | Sở Xây dựng – duyệt bước 2, giám sát | ALL | |
| `FINANCE_VIEWER` | Sở Tài chính | ALL (đọc) | Xem trợ giá |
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

`org` = chỉ dữ liệu của tổ chức mình (`DataScope = OWN_ORGANIZATION`).

`USER_ROLE:ASSIGN` thuộc `SYS_ADMIN` **[Q22]**: người gán vai trò, ghi vào `tblUserRole.GrantedBy`. P0 seed đủ 10 vai trò ở bảng trên.

Bổ sung 19/10/2026 (UNI-13 P6), seed trong migration `V14`: `SYS_ADMIN` chỉ có `USER_ROLE:ASSIGN`. `FINANCE_VIEWER` có `SUBSIDY:READ` (quyền mới, xem trợ giá) và `SETTLEMENT:READ`. `IsSensitive = true` cho `SETTLEMENT:APPROVE`, `FAREPOLICY:MANAGE`, `USER_ROLE:ASSIGN`. `ResourceCode`, `ActionCode` tách từ `PermissionCode` theo dấu `:`. Tổng 15 quyền, 28 dòng `tblRolePermission`.

**Một phiên mỗi tài khoản (UNI-13 Q-A20, P19):** lúc cấp token ghi `LastLoginAt` và đưa cùng giá trị vào claim `login_at`. Mỗi request so hai giá trị; khác nhau (đã đăng nhập ở thiết bị khác) thì từ chối `SESSION_REPLACED`. Không thêm cột. Quyền đọc từ DB mỗi request, không cache (UNI-13 P20).

**Khóa và phiên [Q20, Q21, trả lời 17/10/2026]:** sai mật khẩu 5 lần liên tiếp → `LockedUntil` = now + 15 phút, hết giờ tự mở. Đặt lại mật khẩu bằng OTP cũng mở khóa. P0 chỉ có access token, sống 15 phút **[Q24]**, giá trị đọc từ `.env`. Khóa tài khoản theo QĐ 3680 Điều 12.8.đ ([can-cu-qd-3680.md](can-cu-qd-3680.md)). Đăng xuất hoặc hết hạn thì đăng nhập lại. Đăng xuất không thu hồi token ở máy chủ **[Q25]**. `tblRefreshToken` vẫn để trên giấy. Quên mật khẩu: sinh 6 chữ số, gửi về phương thức xác thực đã đăng ký, lưu bản băm trên `tblMfaFactor` (§4.5), hạn 3 phút, sai 5 lần thì hủy **[Q23]**.
