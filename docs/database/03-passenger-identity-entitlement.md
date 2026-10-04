# 03 – Hành khách, Giấy tờ & Đối tượng ưu tiên/miễn phí

## 1. Phạm vi

Quản lý **ai là hành khách**, **đã xác thực bằng giấy tờ gì**, và **được hưởng ưu tiên/miễn phí theo căn cứ nào**. Đây là domain quyết định:

- Mức giá vé tháng (ưu tiên = giảm 50% so với phổ thông, theo QĐ).
- Quyền đi miễn phí (≥ 60 tuổi, < 6 tuổi, người khuyết tật, người có công – theo NQ 07/2019/NQ-HĐND và tài liệu mua vé Metro).
- Số thẻ miễn phí **thực tế sử dụng** trong tháng (đầu vào công thức doanh thu vé miễn phí – domain 08).

### Sai lệch so với bản thiết kế cũ cần sửa

| Bản cũ | Vấn đề | Thiết kế mới |
|---|---|---|
| `passengers.national_id NOT NULL UNIQUE`, `identity_verified_at NOT NULL` | Trẻ < 6 tuổi (nhóm miễn phí) không có CCCD; trẻ chưa đủ tuổi cấp CCCD được nhà ga cấp thẻ NFC; khách nước ngoài/khách quẹt thẻ ngân hàng không có CCCD | Tách `tblPassengerIdentity` (nhiều loại giấy tờ), `tblGuardianLink` cho trẻ em; `VerificationLevel` thay cho cờ bắt buộc |
| CCCD lưu thô, UNIQUE | Dữ liệu cá nhân (NĐ 13/2023) bị lộ khi rò rỉ DB | Lưu **hash có khóa (HMAC)** để tra/chống trùng + **bản mã hóa** + 4 số cuối |
| "Chưa mô hình hóa ưu tiên/miễn phí" | Không tính được giá và số thẻ miễn phí | `tblEntitlementType` + `tblPassengerEntitlement` + `tblEntitlementEvidence` |

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblUserAccount ||--o| tblPassenger : "0..1 login"
  tblPassenger ||--o{ tblPassengerIdentity : "1-n"
  tblPassenger ||--o{ tblGuardianLink : "as child"
  tblPassenger ||--o{ tblGuardianLink : "as guardian"
  tblPassenger ||--o{ tblPassengerEntitlement : "n-n decomposed"
  tblEntitlementType ||--o{ tblPassengerEntitlement : "n-n decomposed"
  tblPassengerEntitlement ||--o{ tblEntitlementEvidence : "1-n"
  tblPassenger ||--o{ tblPassengerConsent : "1-n"
  tblLegalDocument ||--o{ tblEntitlementType : "basis"

  tblPassenger {
    uuid PassengerId PK
    uuid UserAccountId FK_UK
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
| `tblPassenger` | E – UUIDv7 | **Tách khỏi `UserAccountId`** (dù cùng là UUID): hành khách có thể tồn tại *không có tài khoản* (trẻ em do người giám hộ khai, hành khách quầy được định danh). Nếu dùng chung PK sẽ buộc phải tạo tài khoản ảo. Quan hệ 0..1 qua `UserAccountId` UNIQUE |
| `tblPassengerIdentity` | bigint identity | Không lộ ra API (nhạy cảm); khóa tự nhiên là `(IdentityType, IdNumberHash)` được đảm bảo bằng UNIQUE |
| `tblEntitlementType` | R – `smallint` + `EntitlementCode` | Danh mục nhỏ, gắn căn cứ pháp lý |
| `tblPassengerEntitlement` | E – UUIDv7 | Là *thực thể liên kết* bị tham chiếu tiếp (chuyến đi miễn phí, giấy tờ) → có PK riêng thay vì PK ghép |
| `tblEntitlementEvidence`, `tblPassengerConsent` | bigint identity | Chi tiết phụ |
| `tblGuardianLink` | J – khóa ghép `(ChildPassengerId, GuardianPassengerId, ValidFrom)` | |

**Không bao giờ dùng CCCD/SĐT làm khóa.** SĐT bị thu hồi/cấp lại; CCCD đổi số (12 số) và là PII. Chúng chỉ là *thuộc tính tra cứu* có UNIQUE.

## 4. Chi tiết bảng

### 4.1 `tblPassenger` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerId | uuid | NN | PK | UUIDv7 |
| UserAccountId | uuid | NULL | FK→tblUserAccount, UX | 0..1 tài khoản đăng nhập app |
| FullName | varchar(150) | NN | | |
| DateOfBirth | date | NULL | | **Bắt buộc** khi có đối tượng miễn phí theo tuổi; dùng để tự sinh quyền |
| Gender | varchar(10) | NULL | | |
| PhoneNumberEnc | bytea | NULL | | Mã hóa cột; tra cứu qua `PhoneHash` |
| PhoneHash | bytea | NULL | IX | HMAC chuẩn hóa E.164 |
| Email | varchar(150) | NULL | | |
| VerificationLevel | varchar(15) | NN | | `NONE`, `PHONE_OTP`, `EKYC_ID` (xác thực CCCD qua app), `COUNTER_VERIFIED` (nhân viên đối chiếu giấy tờ) |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |
| PreferredLanguage | varchar(5) | NN | | |

**Quy tắc xác thực theo hành động** (kiểm ở tầng dịch vụ; tài liệu Metro: mua qua app cần định danh CCCD):

| Hành động | VerificationLevel tối thiểu |
|---|---|
| Mua vé lượt ẩn danh tại quầy/TVM | Không cần (không có bản ghi `tblPassenger`) |
| Nạp ví, mua vé lượt trên app | `PHONE_OTP` |
| Mua vé ngày/tuần/tháng (vé định danh) | `EKYC_ID` hoặc `COUNTER_VERIFIED` |
| Đăng ký ưu tiên/miễn phí | `EKYC_ID`/`COUNTER_VERIFIED` + giấy tờ chứng minh |

### 4.2 `tblPassengerIdentity` — giấy tờ định danh (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerIdentityId | bigint | NN | PK | |
| PassengerId | uuid | NN | FK, IX | 1 hành khách – n giấy tờ |
| IdentityType | varchar(12) | NN | | `CCCD`, `CMND`, `PASSPORT`, `BIRTH_CERT`, `OTHER` |
| IdNumberHash | bytea | NN | UX (với IdentityType) | HMAC-SHA256(số, pepper trong KMS) |
| IdNumberEnc | bytea | NN | | AES-GCM, khóa phong bì |
| IdNumberLast4 | char(4) | NN | | Hiển thị |
| IssuedDate / ExpiryDate | date | NULL | | |
| VerifiedAt | timestamptz | NULL | | |
| VerifiedMethod | varchar(15) | NULL | | `EKYC_CHIP_NFC`, `COUNTER_MANUAL` |
| VerifiedBy | uuid | NULL | FK→tblUserAccount | Nhân viên (nếu quầy) |
| IsPrimary | bool | NN | | |

Ràng buộc: `UX (IdentityType, IdNumberHash)`; `UX (PassengerId) WHERE IsPrimary`. Mỗi lần đọc bản mã hóa ghi `tblAuditLog`.

### 4.3 `tblGuardianLink` — phân rã n–n Passenger ↔ Passenger (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ChildPassengerId | uuid | NN | PK, FK | |
| GuardianPassengerId | uuid | NN | PK, FK | |
| ValidFrom | date | NN | PK | |
| ValidTo | date | NULL | | |
| Relationship | varchar(15) | NN | | `PARENT`, `LEGAL_GUARDIAN`, `CARER` |

`CK (ChildPassengerId <> GuardianPassengerId)`. Người giám hộ quản lý thẻ NFC của trẻ (thẻ do ga cấp).

### 4.4 `tblEntitlementType` — danh mục đối tượng (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| EntitlementTypeId | smallint | NN | PK | |
| EntitlementCode | varchar(30) | NN | UX | Xem bảng seed |
| EntitlementName | varchar(150) | NN | | |
| EntitlementClass | varchar(10) | NN | | `FREE` (vé không tính tiền) / `PRIORITY` (giá ưu tiên) |
| AutoDerivedFromDob | bool | NN | | Hệ thống tự cấp theo tuổi |
| MinAgeYears / MaxAgeYears | smallint | NULL | | Ngưỡng tuổi |
| RequiresEvidence | bool | NN | | |
| DefaultValidityMonths | smallint | NULL | | Vd sinh viên theo năm học |
| LegalDocumentId | int | NN | FK→tblLegalDocument | NQ 07/2019/NQ-HĐND |

Seed:

| EntitlementCode | Class | Tự sinh theo tuổi | Ghi chú |
|---|---|---|---|
| `FREE_ELDERLY` | FREE | ✔ (≥ 60) | Tài liệu Metro ghi "trên 60 tuổi" – cần xác nhận ngưỡng ≥60 hay >60 **[Q]** |
| `FREE_CHILD_UNDER6` | FREE | ✔ (< 6) | Hết hiệu lực khi tròn 6 tuổi |
| `FREE_DISABLED` | FREE | ✘ | Giấy xác nhận khuyết tật |
| `FREE_MERIT` | FREE | ✘ | Người có công với cách mạng |
| `PRIORITY_STUDENT` | PRIORITY | ✘ | HS phổ thông, SV ĐH/CĐ/TCCN, học nghề (không kể hệ vừa học vừa làm) |
| `PRIORITY_IZ_WORKER` | PRIORITY | ✘ | Công nhân khu công nghiệp |

### 4.5 `tblPassengerEntitlement` — phân rã n–n Passenger ↔ EntitlementType (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerEntitlementId | uuid | NN | PK | |
| PassengerId | uuid | NN | FK, IX | |
| EntitlementTypeId | smallint | NN | FK | |
| ApprovalStatus | varchar(10) | NN | | `PENDING`, `APPROVED`, `REJECTED`, `REVOKED`, `EXPIRED` |
| ValidFrom | date | NN | | |
| ValidTo | date | NULL | | NULL = vô thời hạn |
| SourceChannel | varchar(15) | NN | | `APP`, `COUNTER`, `AUTO_DOB`, `BULK_IMPORT` |
| IssuerName | varchar(200) | NULL | | Trường học/doanh nghiệp/cơ quan cấp |
| IssuerReference | varchar(60) | NULL | | Mã SV, số giấy xác nhận |
| ReviewedBy | uuid | NULL | FK→tblStaff | |
| ReviewedAt | timestamptz | NULL | | |
| RejectReason | varchar(300) | NULL | | |

Ràng buộc: `EX (PassengerId =, EntitlementTypeId =, daterange(ValidFrom, ValidTo) &&) WHERE ApprovalStatus = 'APPROVED'`.

**Quy tắc ưu tiên áp dụng (domain 07):** `FREE` > vé thời gian còn hiệu lực > ví. Người có cả quyền miễn phí lẫn vé tháng được đi theo quyền miễn phí (không trừ vé tháng); đây cũng là điều kiện để đếm đúng "thẻ miễn phí thực tế sử dụng".

### 4.6 `tblEntitlementEvidence` (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| EvidenceId | bigint | NN | PK | |
| PassengerEntitlementId | uuid | NN | FK, IX | |
| DocumentType | varchar(30) | NN | | `STUDENT_CARD`, `DISABILITY_CERT`, `MERIT_CERT`, `WORKER_CONFIRM`… |
| StorageKey | varchar(300) | NN | | Đường dẫn object storage (S3), không lưu file trong DB |
| Sha256 | char(64) | NN | | Chống chỉnh sửa |
| UploadedAt | timestamptz | NN | | |
| RetentionUntil | date | NULL | | Hết hạn lưu trữ theo chính sách dữ liệu cá nhân |

### 4.7 `tblPassengerConsent` (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ConsentId | bigint | NN | PK | |
| PassengerId | uuid | NN | FK, IX | |
| ConsentCode | varchar(30) | NN | | `TERMS`, `PRIVACY`, `MARKETING`, `AI_PERSONALIZATION` |
| ConsentVersion | varchar(10) | NN | | |
| GrantedAt | timestamptz | NN | | |
| WithdrawnAt | timestamptz | NULL | | |

Gợi ý vé bằng AI (`tblTicketRecommendation`, domain 10) chỉ chạy khi có `AI_PERSONALIZATION` hợp lệ.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblUserAccount | tblPassenger | 1 – 0..1 | UserAccountId (UNIQUE) | RESTRICT | |
| tblPassenger | tblPassengerIdentity | 1 – n | PassengerId | RESTRICT | |
| tblPassenger ↔ tblPassenger | tblGuardianLink | n – n (self) | Child…, Guardian… | RESTRICT | Phân rã |
| tblPassenger ↔ tblEntitlementType | tblPassengerEntitlement | n – n | PassengerId, EntitlementTypeId | RESTRICT | Phân rã, có hiệu lực |
| tblPassengerEntitlement | tblEntitlementEvidence | 1 – n | PassengerEntitlementId | RESTRICT | |
| tblPassenger | tblPassengerConsent | 1 – n | PassengerId | RESTRICT | |
| tblLegalDocument | tblEntitlementType | 1 – n | LegalDocumentId | RESTRICT | |

## 6. Quy tắc nghiệp vụ

1. **Job hằng ngày** sinh/đóng `tblPassengerEntitlement` cho `AutoDerivedFromDob` theo `DateOfBirth` (tròn 60 tuổi → cấp `FREE_ELDERLY`; tròn 6 tuổi → đóng `FREE_CHILD_UNDER6`). Vì vậy truy vấn giá/đếm thẻ miễn phí chỉ cần đọc một bảng.
2. Ưu tiên sinh viên hết hạn theo năm học → job nhắc gia hạn 30 ngày trước; hết hạn thì vé tháng đang dùng **không bị thu hồi** (giá đã trả theo thời điểm mua); chỉ ảnh hưởng lần mua sau.
3. Hành khách ẩn danh (vé lượt quầy, thẻ ngân hàng) không có bản ghi ở đây: `PassengerId` trong `tblPassengerTicket`/`tblRide` cho phép NULL. Khớp QĐ: vé lượt là vé không định danh.
4. Dữ liệu PII chia 3 mức: **mã hóa cột** (số giấy tờ, SĐT), **hash** (tra cứu), **hiển thị che** (4 số cuối). `SUPPORT_AGENT` mặc định chỉ thấy che; xem đầy đủ cần quyền `PASSENGER:READ_PII` và ghi audit.
