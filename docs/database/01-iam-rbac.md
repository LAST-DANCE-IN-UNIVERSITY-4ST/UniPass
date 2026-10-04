# 01 – IAM & RBAC

## 1. Phạm vi

- Xác thực (authentication) cho 3 loại chủ thể: **nhân viên** (nhà vận hành, Trung tâm QL&ĐH, Sở Xây dựng, Sở Tài chính), **hành khách** (app), **dịch vụ/đối tác** (cổng thanh toán, hệ thống nhà vận hành).
- Phân quyền (authorization) bằng **RBAC** có phạm vi dữ liệu (data scope) và **tách nhiệm vụ** (separation of duties).
- Thiết bị AFC **không** đăng nhập bằng tài khoản người dùng; xác thực bằng chứng chỉ (xem `tblDeviceCredential`, domain 02).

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
    uuid StaffId PK_FK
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
    smallint RoleId PK_FK
    smallint PermissionId PK_FK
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

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| UserAccountId | uuid | NN | PK | UUIDv7 |
| UserType | varchar(10) | NN | | `STAFF`, `PASSENGER`, `SERVICE` |
| LoginIdentifier | citext | NN | UX | Email/SĐT chuẩn hóa E.164 – là *định danh đăng nhập*, không phải khóa; có thể đổi |
| PasswordHash | varchar(255) | NULL | | Argon2id; NULL với hành khách chỉ dùng OTP |
| Status | varchar(15) | NN | | `PENDING`, `ACTIVE`, `LOCKED`, `DISABLED` |
| FailedLoginCount | smallint | NN | | Khóa tạm khi vượt ngưỡng |
| LockedUntil | timestamptz | NULL | | |
| LastLoginAt | timestamptz | NULL | | |
| PasswordChangedAt | timestamptz | NULL | | |
| MustChangePassword | bool | NN | | |

Ràng buộc: `CK_UserType_Status`. Index: `UX (LoginIdentifier)`.

### 4.2 `tblStaff` — hồ sơ nhân viên (AC-FULL)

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

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ServiceClientId | uuid | NN | PK, FK→tblUserAccount | Chung PK |
| ClientName | varchar(100) | NN | | Vd: `VNPAY_GATEWAY`, `TRANSERCO_BUS_FEED` |
| OrganizationId | int | NULL | FK→tblOrganization | Đối tác sở hữu |
| SecretHash | varchar(255) | NN | | Client secret đã băm |
| AllowedIpCidr | cidr[] | NULL | | Whitelist IP |
| SecretExpiresAt | timestamptz | NULL | | Bắt buộc xoay vòng |

### 4.4 `tblRefreshToken` — phiên đăng nhập (AC-MIN)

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

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| MfaFactorId | uuid | NN | PK | |
| UserAccountId | uuid | NN | FK, IX | |
| FactorType | varchar(15) | NN | | `TOTP`, `SMS_OTP`, `EMAIL_OTP` |
| SecretEnc | bytea | NULL | | Mã hóa phong bì (KMS) |
| IsVerified | bool | NN | | |

**Bắt buộc MFA** cho các quyền `IsSensitive = true` (duyệt bù trừ, khóa kỳ, thay đổi giá).

### 4.6 `tblRole` (AC-FULL)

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

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PermissionId | smallint | NN | PK | |
| PermissionCode | varchar(80) | NN | UX | Định dạng `RESOURCE:ACTION`, vd `SETTLEMENT:APPROVE` |
| ResourceCode | varchar(50) | NN | | |
| ActionCode | varchar(30) | NN | | `READ`, `CREATE`, `UPDATE`, `DELETE`, `APPROVE`, `EXPORT`, `RUN`… |
| IsSensitive | bool | NN | | Bắt buộc MFA + ghi audit đầy đủ |
| Description | varchar(300) | NULL | | |

### 4.8 `tblRolePermission` — phân rã n–n Role ↔ Permission (AC-NONE)

| Cột | Kiểu | Null | Khóa |
|---|---|---|---|
| RoleId | smallint | NN | PK, FK→tblRole |
| PermissionId | smallint | NN | PK, FK→tblPermission |
| GrantedAt | timestamptz | NN | |

Index phụ: `IX (PermissionId, RoleId)` để trả lời "role nào có quyền này".

### 4.9 `tblUserRole` — phân rã n–n UserAccount ↔ Role (AC-FULL)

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
3. **Kiểm phạm vi dữ liệu:** `DataScope` quyết định điều kiện lọc bắt buộc (`OrganizationId = :org` / `TransitAccountId = :own`). Tầng truy vấn tự gắn điều kiện; có thể bật PostgreSQL Row Level Security cho bảng báo cáo.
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
| `SETTLEMENT:APPROVE` *(sensitive)* | | | | | ✔ (bước 1) | ✔ (bước 2) | | |
| `FAREPOLICY:MANAGE` *(sensitive)* | | | | | | ✔ | | |
| `DISPUTE:RESOLVE` | | | | | | | ✔ | |
| `AUDIT:READ` | | | | | | | | ✔ |

`org` = chỉ dữ liệu của tổ chức mình (`DataScope = OWN_ORGANIZATION`).
