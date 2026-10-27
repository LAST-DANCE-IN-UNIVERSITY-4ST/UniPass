# 03 – Hành khách, Giấy tờ & Đối tượng ưu tiên/miễn phí

## 1. Phạm vi

Quản lý **ai là hành khách**, **đã xác thực bằng giấy tờ gì**, và **được hưởng ưu tiên/miễn phí theo căn cứ nào**. Domain này quyết định:

- Mức giá vé tháng ưu tiên 50% (học sinh/sinh viên, … — NQ 07/2019).
- Quyền đi miễn phí: người cao tuổi (từ đủ 60), hộ nghèo, … .
- Đầu vào đếm thẻ miễn phí cho bù trừ (domain 08, phần giấy nếu ngoài demo).

**P0 đến 20/11:** bốn bảng mục 4.1, 4.2, 4.4, 4.5 đã tinh gọn (≤ 8 cột nghiệp vụ mỗi bảng). Giám hộ, evidence, consent, văn bản pháp lý dạng bảng — giấy.

**Cột audit chuẩn** (catalog P0): `CreatedAt`, `CreatedBy`, `UpdatedAt`, `UpdatedBy`, `RowVersion`. Không liệt kê lại ở từng bảng dưới đây.

### Sai lệch so với bản thiết kế cũ đã chỉnh

| Bản cũ | Vấn đề | Thiết kế P0 tinh gọn |
|---|---|---|
| CCCD bắt buộc trên passenger | Trẻ / khách không CCCD | Tách `tblPassengerIdentity` (hash + 4 số cuối; không lưu bản mã hóa AES trong P0) |
| Nhiều cột duyệt / issuer / phone enc | Khó đọc, ngoài demo | Cắt; email login lấy từ `tblUserAccount` |
| Đủ mọi mã entitlement | Phình seed | Seed demo: `FREE_ELDERLY`, `FREE_POOR`, `PRIORITY_STUDENT` |

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblUserAccount ||--o| tblPassenger : "0..1 login"
  tblPassenger ||--o{ tblPassengerIdentity : "1-n"
  tblPassenger ||--o{ tblPassengerEntitlement : "n-n decomposed"
  tblEntitlementType ||--o{ tblPassengerEntitlement : "n-n decomposed"

  tblPassenger {
    uuid PassengerId PK
    uuid UserAccountId "FK, UK"
    date DateOfBirth
    varchar VerificationLevel
  }
  tblPassengerIdentity {
    bigint PassengerIdentityId PK
    uuid PassengerId FK
    varchar IdentityType
    bytea IdNumberHash
  }
  tblPassengerEntitlement {
    uuid PassengerEntitlementId PK
    uuid PassengerId FK
    smallint EntitlementTypeId FK
    date ValidFrom
    date ValidTo
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblPassenger` | E – UUIDv7 | Tách khỏi `UserAccountId`; quan hệ 0..1 qua `UserAccountId` UNIQUE |
| `tblPassengerIdentity` | bigint identity | Khóa tự nhiên `(IdentityType, IdNumberHash)` UNIQUE |
| `tblEntitlementType` | R – `smallint` + `EntitlementCode` | Danh mục nhỏ |
| `tblPassengerEntitlement` | E – UUIDv7 | Thực thể liên kết có hiệu lực |

Code P0 sinh lớp E bằng UUID v4 của Hibernate thay v7 (UNI-13 Q71c, xem README §4).

**Không bao giờ dùng CCCD/SĐT làm khóa.** SĐT bị thu hồi/cấp lại; CCCD đổi số (12 số) và là PII. Chúng chỉ là *thuộc tính tra cứu* có UNIQUE.

## 4. Chi tiết bảng

### 4.1 `tblPassenger` (AC-FULL, P0)

> **Mục đích:** Hồ sơ hành khách, tách tài khoản đăng nhập. Nạp ví / mua vé / ưu đãi tra cứu từ đây.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerId | uuid | NN | PK | UUIDv7 |
| UserAccountId | uuid | NULL | FK→tblUserAccount, UX | 0..1 tài khoản app |
| FullName | varchar(150) | NN | | |
| DateOfBirth | date | NULL | | Bắt buộc khi tự cấp miễn phí theo tuổi |
| VerificationLevel | varchar(20) | NN | | `NONE`, `EMAIL_OTP`, `PHONE_OTP`, `EKYC_ID`, `COUNTER_VERIFIED` |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |

Giấy / cắt: Gender, PhoneEnc/Hash, Email (dùng `tblUserAccount.LoginIdentifier`), PreferredLanguage.

**Quy tắc xác thực tối thiểu** (tầng dịch vụ; chi tiết srs-01 / srs-06):

| Hành động | VerificationLevel tối thiểu |
|---|---|
| Nạp ví, mua trên app | `EMAIL_OTP` hoặc `PHONE_OTP` |
| Mua vé thời gian định danh | `EKYC_ID` hoặc `COUNTER_VERIFIED` |
| Đăng ký ưu tiên/miễn phí | `EKYC_ID` / `COUNTER_VERIFIED` |

### 4.2 `tblPassengerIdentity` (AC-FULL, P0)

> **Mục đích:** Giấy tờ định danh (CCCD, …) — hash chống trùng + 4 số cuối hiển thị. Demo không lưu bản mã hóa AES.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerIdentityId | bigint | NN | PK | |
| PassengerId | uuid | NN | FK, IX | |
| IdentityType | varchar(12) | NN | | `CCCD`, `CMND`, `PASSPORT`, `BIRTH_CERT`, `OTHER` |
| IdNumberHash | bytea | NN | UX (với IdentityType) | HMAC-SHA256(số, pepper KMS/env) |
| IdNumberLast4 | char(4) | NN | | Hiển thị che |
| IsPrimary | bool | NN | | |

`UX (IdentityType, IdNumberHash)`; `UX (PassengerId) WHERE IsPrimary`.

Giấy: `IdNumberEnc`, ngày cấp/hết hạn, VerifiedAt/Method/By.

### 4.3 `tblGuardianLink` (giấy)

Quan hệ giám hộ. Ngoài phạm vi code đến 20/11.

### 4.4 `tblEntitlementType` (AC-FULL, P0)

> **Mục đích:** Danh mục đối tượng miễn / ưu tiên.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| EntitlementTypeId | smallint | NN | PK | |
| EntitlementCode | varchar(30) | NN | UX | |
| EntitlementName | varchar(150) | NN | | |
| EntitlementClass | varchar(10) | NN | | `FREE` / `PRIORITY` |
| AutoDerivedFromDob | bool | NN | | Tự cấp theo tuổi |
| MinAgeYears | smallint | NULL | | |
| MaxAgeYears | smallint | NULL | | |

Seed P0 (demo):

| EntitlementCode | Class | Tự sinh theo tuổi | Ghi chú |
|---|---|---|---|
| `FREE_ELDERLY` | FREE | ✔ từ đủ 60 | NQ 07 / QĐ 5290 |
| `FREE_POOR` | FREE | ✘ | Hộ nghèo |
| `PRIORITY_STUDENT` | PRIORITY | ✘ | Giá vé tháng ưu tiên 50% |

Giấy (có thể bổ sung seed sau): `FREE_CHILD_UNDER6`, `FREE_DISABLED`, `FREE_MERIT`, `PRIORITY_IZ_WORKER`, `RequiresEvidence`, `DefaultValidityMonths`, `LegalDocumentId`.

### 4.5 `tblPassengerEntitlement` (AC-FULL, P0)

> **Mục đích:** Hành khách X được duyệt đối tượng Y trong khoảng ngày — nguồn `Entitlement` cho Tuấn Anh.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerEntitlementId | uuid | NN | PK | |
| PassengerId | uuid | NN | FK, IX | |
| EntitlementTypeId | smallint | NN | FK | |
| ApprovalStatus | varchar(10) | NN | | `PENDING`, `APPROVED`, `REJECTED`, `REVOKED`, `EXPIRED` |
| ValidFrom | date | NN | | |
| ValidTo | date | NULL | | NULL = vô thời hạn |

`EX (PassengerId, EntitlementTypeId, daterange) WHERE ApprovalStatus = 'APPROVED'`.

Giấy: SourceChannel, Issuer*, Reviewed*, RejectReason.

**Ưu tiên áp dụng khi đi (domain 07):** `FREE` > vé thời gian > ví.

### 4.6–4.7 `tblEntitlementEvidence`, `tblPassengerConsent` (giấy)

Minh chứng upload và đồng ý điều khoản / AI. Ngoài phạm vi code Đo đến 20/11 (gợi ý vé Tuấn Anh có thể giả định consent ở tầng app nếu cần).

## 5. Bảng quan hệ (P0)

| Cha | Con | Loại | FK | ON DELETE |
|---|---|---|---|---|
| tblUserAccount | tblPassenger | 1 – 0..1 | UserAccountId UNIQUE | RESTRICT |
| tblPassenger | tblPassengerIdentity | 1 – n | PassengerId | RESTRICT |
| tblPassenger ↔ tblEntitlementType | tblPassengerEntitlement | n – n | PassengerId, EntitlementTypeId | RESTRICT |

## 6. Quy tắc nghiệp vụ

1. Job (hoặc lệnh demo) theo `DateOfBirth`: đủ 60 → cấp `FREE_ELDERLY` `APPROVED`. Truy vấn giá / miễn phí chỉ cần đọc `tblPassengerEntitlement`.
2. Hành khách ẩn danh (vé quầy) có thể không có `tblPassenger`: `PassengerId` trên chuyến cho phép NULL ở thiết kế đầy đủ; P0 `tblRide` không lưu `PassengerId` (lấy qua medium nếu cần).
3. PII P0: **hash** (tra) + **4 số cuối** (che). Không lưu bản mã hóa cột trong migration P0.

## 7. Ngoài phạm vi / đã cắt (tinh gọn 10/2026)

Giám hộ, consent, evidence file, LegalDocument FK, phone/email trên passenger, AES giấy tờ, issuer/reviewer entitlement, đủ catalog đối tượng ngoài ba mã seed demo.
