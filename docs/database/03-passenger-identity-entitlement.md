# 03 – Hành khách, Giấy tờ & Đối tượng ưu tiên/miễn phí

## 1. Phạm vi

Quản lý **ai là hành khách**, **đã xác thực bằng giấy tờ gì**, và **được hưởng ưu tiên/miễn phí theo căn cứ nào**. Đây là domain quyết định:

- Mức giá vé tháng: học sinh, sinh viên, công nhân khu công nghiệp được hỗ trợ 50% (NQ 07/2019/NQ-HĐND, Điều 2 khoản 3 điểm c).
- Quyền đi miễn phí: người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu hộ nghèo (cùng nghị quyết, điểm b, và mục 3 phụ lục QĐ 5290/QĐ-UBND).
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
| `tblPassenger` | E – UUIDv7 | **Tách khỏi `UserAccountId`** (dù cùng là UUID): hành khách có thể tồn tại *không có tài khoản* (trẻ em do người giám hộ khai, hành khách quầy được định danh). Nếu dùng chung PK sẽ buộc phải tạo tài khoản ảo. Quan hệ 0..1 qua `UserAccountId` UNIQUE |
| `tblPassengerIdentity` | bigint identity | Không lộ ra API (nhạy cảm); khóa tự nhiên là `(IdentityType, IdNumberHash)` được đảm bảo bằng UNIQUE |
| `tblEntitlementType` | R – `smallint` + `EntitlementCode` | Danh mục nhỏ, gắn căn cứ pháp lý |
| `tblPassengerEntitlement` | E – UUIDv7 | Là *thực thể liên kết* bị tham chiếu tiếp (chuyến đi miễn phí, giấy tờ) → có PK riêng thay vì PK ghép |
| `tblEntitlementEvidence`, `tblPassengerConsent` | bigint identity | Chi tiết phụ |
| `tblGuardianLink` | J – khóa ghép `(ChildPassengerId, GuardianPassengerId, ValidFrom)` | |

Code P0 sinh lớp E bằng UUID v4 của Hibernate thay v7 (UNI-13 Q71c, xem README §4).

**Không bao giờ dùng CCCD/SĐT làm khóa.** SĐT bị thu hồi/cấp lại; CCCD đổi số (12 số) và là PII. Chúng chỉ là *thuộc tính tra cứu* có UNIQUE.

## 4. Chi tiết bảng

### 4.1 `tblPassenger` (AC-FULL)

> **Mục đích:** Đây là "hồ sơ hành khách" trung tâm của cả hệ thống vé – ghi nhận một người cụ thể là ai (họ tên, ngày sinh, liên hệ) và mức độ đã được xác thực đến đâu, tách biệt hoàn toàn với tài khoản đăng nhập app. Sở dĩ phải tách là vì không phải ai đi xe buýt/BRT/metro cũng có tài khoản: trẻ em được phụ huynh khai hộ, khách mua vé tại quầy được nhân viên định danh bằng giấy tờ, nhưng cả hai đều không cần (và có thể không có) tài khoản đăng nhập. Bảng này là nơi mọi nghiệp vụ khác – mua vé định danh, đăng ký ưu tiên/miễn phí, gắn thẻ NFC, tính bù trừ doanh thu theo hành khách – tra cứu về để biết "người này là ai và đã xác thực đủ chưa". Dữ liệu được tạo khi hành khách đăng ký trên app, được nhân viên quầy/nhà ga tạo hộ, hoặc được phụ huynh khai khi đăng ký thẻ cho con.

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
| VerificationLevel | varchar(20) | NN | | `NONE`, `EMAIL_OTP` (đã xác minh email lúc đăng ký app, 01 §4.1, **[Q41]**), `PHONE_OTP`, `EKYC_ID` (xác thực CCCD qua app), `COUNTER_VERIFIED` (nhân viên đối chiếu giấy tờ). Kiểu `varchar(20)` vì `COUNTER_VERIFIED` dài 16 ký tự |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |
| PreferredLanguage | varchar(5) | NN | | |

**Quy tắc xác thực theo hành động** (kiểm ở tầng dịch vụ; tài liệu Metro: mua qua app cần định danh CCCD):

| Hành động | VerificationLevel tối thiểu |
|---|---|
| Mua vé lượt ẩn danh tại quầy/TVM | Không cần (không có bản ghi `tblPassenger`) |
| Nạp ví, mua vé lượt trên app | `PHONE_OTP` hoặc `EMAIL_OTP` **[Q52]** |
| Mua vé ngày/tuần/tháng (vé định danh) | `EKYC_ID` hoặc `COUNTER_VERIFIED` |
| Đăng ký ưu tiên/miễn phí | `EKYC_ID`/`COUNTER_VERIFIED` + giấy tờ chứng minh |

Từ 22/10/2026 (UNI-11), hành khách đăng ký app bằng email. Hồ sơ mới vì vậy có `VerificationLevel = EMAIL_OTP`, và số điện thoại được nhập ở bước cập nhật minh chứng (srs-01 Q29). Ngày 22/10/2026 `EMAIL_OTP` được coi ngang `PHONE_OTP` cho nạp ví và mua vé lượt trên app **[Q52]**. Chủ module ví (Bảo) cần biết thay đổi này.

### 4.2 `tblPassengerIdentity` — giấy tờ định danh (AC-FULL)

> **Mục đích:** Bảng này lưu các giấy tờ dùng để xác minh danh tính thật của một hành khách – CCCD, CMND, hộ chiếu, giấy khai sinh (cho trẻ nhỏ chưa có CCCD) – và cho phép một người có nhiều giấy tờ (ví dụ vừa có giấy khai sinh vừa có CCCD khi đủ tuổi). Đây là nền tảng để hệ thống quyết định một người có đủ điều kiện mua vé định danh (vé tháng, vé ngày) hay đăng ký đối tượng ưu tiên/miễn phí hay không, vì những quyền lợi này bắt buộc phải gắn với một danh tính đã xác minh, tránh gian lận (một người dùng nhiều thẻ miễn phí). Vì số giấy tờ là dữ liệu cá nhân nhạy cảm, bảng không lưu số thật mà lưu dạng băm (hash) để đối chiếu/chống trùng và dạng mã hóa để khôi phục khi thật sự cần, chỉ nhân viên quầy hoặc hệ thống eKYC mới tạo/xác thực các bản ghi này.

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
| PhotoStorageKey | varchar(300) | NULL | | Key ảnh giấy tờ trên `PhotoStorageService` / `PHYSICAL_CARD_UPLOAD_DIR` (UNI-103 Q1 a, Q2 b) |
| PhotoSha256 | char(64) | NULL | | SHA-256 ảnh; chống chỉnh sửa |
| ReviewStatus | varchar(10) | NULL | | `PENDING`, `APPROVED`, `REJECTED` — hàng đợi duyệt COUNTER (UNI-103 Q1 a, Q4 a); null = bản ghi không qua luồng app |
| RejectReason | varchar(300) | NULL | | Bắt buộc khi `REJECTED` (UNI-103 Q6 a) |

Ràng buộc: `UX (IdentityType, IdNumberHash)`; `UX (PassengerId) WHERE IsPrimary`; `UX (PassengerId) WHERE ReviewStatus = 'PENDING'` (tối đa một hàng chờ duyệt / passenger — UNI-103 Q6 a, V29); `CK ReviewStatus ∈ {PENDING, APPROVED, REJECTED}` khi không null. Mỗi lần đọc bản mã hóa ghi `tblAuditLog`.

### 4.3 `tblGuardianLink` — phân rã n–n Passenger ↔ Passenger (AC-FULL)

> **Mục đích:** Bảng này ghi nhận ai là người giám hộ (bố mẹ, người giám hộ hợp pháp, người chăm sóc) của một hành khách trẻ em, và trong khoảng thời gian nào quan hệ đó có hiệu lực. Nó trả lời câu hỏi nghiệp vụ "ai được phép quản lý/thao tác thẻ NFC và ví của đứa trẻ này" – ví dụ khi phụ huynh cần nạp tiền, đăng ký đối tượng miễn phí `FREE_CHILD_UNDER6`, hoặc khiếu nại thay cho con vì trẻ chưa có tài khoản đăng nhập riêng. Một trẻ có thể có nhiều người giám hộ theo thời gian (ví dụ đổi người chăm sóc), nên quan hệ được thiết kế dạng n–n có hiệu lực từ ngày nào. Dữ liệu này do phụ huynh/người giám hộ khai khi đăng ký thẻ cho trẻ tại quầy hoặc trên app.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ChildPassengerId | uuid | NN | PK, FK | |
| GuardianPassengerId | uuid | NN | PK, FK | |
| ValidFrom | date | NN | PK | |
| ValidTo | date | NULL | | |
| Relationship | varchar(15) | NN | | `PARENT`, `LEGAL_GUARDIAN`, `CARER` |

`CK (ChildPassengerId <> GuardianPassengerId)`. Người giám hộ quản lý thẻ NFC của trẻ (thẻ do ga cấp).

### 4.4 `tblEntitlementType` — danh mục đối tượng (AC-FULL)

> **Mục đích:** Đây là danh mục (catalog) liệt kê tất cả các nhóm đối tượng được hưởng chính sách ưu tiên hoặc miễn phí khi đi xe buýt/BRT/metro – người cao tuổi, trẻ em dưới 6 tuổi, người khuyết tật, người có công, học sinh/sinh viên, công nhân khu công nghiệp... – cùng với văn bản pháp luật làm căn cứ (ví dụ NQ 07/2019/NQ-HĐND) và quy tắc áp dụng (có tự động cấp theo tuổi không, có cần giấy tờ chứng minh không, hiệu lực bao lâu). Bảng này không gắn với một hành khách cụ thể nào mà là "luật chơi" dùng chung: khi tính giá vé hoặc xét duyệt hồ sơ ưu tiên, hệ thống tra bảng này để biết mức giảm giá và điều kiện áp dụng là gì. Dữ liệu do đội ngũ vận hành/nghiệp vụ cấu hình khi có chính sách mới hoặc thay đổi quy định, không phát sinh tự động theo giao dịch hằng ngày.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| EntitlementTypeId | smallint | NN | PK | |
| EntitlementCode | varchar(30) | NN | UX | Xem bảng seed |
| EntitlementName | varchar(150) | NN | | |
| EntitlementClass | varchar(10) | NN | | `FREE` (miễn vé) / `PRIORITY` (hỗ trợ 50% vé tháng đa phương thức) |
| AutoDerivedFromDob | bool | NN | | Hệ thống tự cấp theo tuổi |
| MinAgeYears / MaxAgeYears | smallint | NULL | | Ngưỡng tuổi |
| RequiresEvidence | bool | NN | | |
| DefaultValidityMonths | smallint | NULL | | Vd sinh viên theo năm học |
| LegalDocumentId | int | NN | FK→tblLegalDocument | NQ 07/2019/NQ-HĐND |

Seed:

| EntitlementCode | Class | Tự sinh theo tuổi | Ghi chú |
|---|---|---|---|
| `FREE_ELDERLY` | FREE | ✔ (từ đủ 60) | NQ 07 và QĐ 5290 ghi "người cao tuổi", không ghi "trên 60". Mốc trong seed là từ đủ 60 |
| `FREE_CHILD_UNDER6` | FREE | ✔ (< 6) | Đúng chữ "trẻ em dưới 6 tuổi". Hết khi tròn 6 tuổi |
| `FREE_DISABLED` | FREE | ✘ | Người khuyết tật. Giấy xác nhận |
| `FREE_MERIT` | FREE | ✘ | Người có công |
| `FREE_POOR` | FREE | ✘ | Nhân khẩu thuộc hộ nghèo. NQ 07 điểm b và QĐ 5290 mục 3 |
| `PRIORITY_STUDENT` | PRIORITY | ✘ | Học sinh phổ thông; sinh viên đại học, cao đẳng, trung học chuyên nghiệp, dạy nghề, không kể hệ vừa học vừa làm. QĐ 5290 mục a và chú thích [1] QĐ 3316 |
| `PRIORITY_IZ_WORKER` | PRIORITY | ✘ | Công nhân khu công nghiệp. Cùng hai chỗ trên. Chỉ áp vào vé tháng đa phương thức |

Vé tháng tập thể giảm 30% (NQ 07 điểm d, QĐ 5290 mục b) nằm ngoài phạm vi bài toán, không có mã seed.

### 4.5 `tblPassengerEntitlement` — phân rã n–n Passenger ↔ EntitlementType (AC-FULL)

> **Mục đích:** Đây là bảng ghi nhận cụ thể "hành khách X đã được duyệt hưởng đối tượng ưu tiên/miễn phí Y, có hiệu lực từ ngày nào đến ngày nào" – tức là kết quả xét duyệt chứ không phải danh mục chung chung. Nó phục vụ hai việc nghiệp vụ quan trọng: (1) khi hành khách mua vé hoặc quẹt thẻ, hệ thống tra bảng này để biết có nên tính giá ưu tiên hoặc cho đi miễn phí hay không; (2) đây chính là nguồn dữ liệu để đếm số hành khách thuộc diện miễn phí thực tế đang có hiệu lực, phục vụ công thức bù trừ doanh thu vé miễn phí giữa các đơn vị vận hành (domain 08). Bản ghi được tạo khi hành khách nộp hồ sơ xin ưu tiên và được nhân viên duyệt (`ReviewedBy`), hoặc do hệ thống tự sinh theo ngày sinh (ví dụ tự động cấp miễn phí khi tròn 60 tuổi, tự động đóng khi tròn 6 tuổi).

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

> **Mục đích:** Bảng này lưu thông tin về các minh chứng/giấy tờ mà hành khách nộp kèm khi xin hưởng một đối tượng ưu tiên/miễn phí cụ thể – ví dụ thẻ sinh viên, giấy xác nhận khuyết tật, giấy chứng nhận người có công – phục vụ việc nhân viên xét duyệt hồ sơ (`tblPassengerEntitlement`) có căn cứ để phê duyệt hoặc từ chối, và để tra cứu/giải trình lại sau này nếu có khiếu nại hoặc thanh tra. File thật không lưu trong CSDL mà lưu trên kho lưu trữ đối tượng (S3), bảng chỉ giữ đường dẫn và mã băm để chống chỉnh sửa. Dữ liệu được tạo khi hành khách tải giấy tờ lên app hoặc nhân viên quầy scan/nhập khi hành khách nộp hồ sơ trực tiếp.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| EvidenceId | bigint | NN | PK | |
| PassengerEntitlementId | uuid | NN | FK, IX | |
| DocumentType | varchar(30) | NN | | `STUDENT_CARD`, `DISABILITY_CERT`, `MERIT_CERT`, `WORKER_CONFIRM`… |
| StorageKey | varchar(300) | NN | | Đường dẫn object storage (S3), không lưu file trong DB |
| Sha256 | char(64) | NN | | Chống chỉnh sửa |
| UploadedAt | timestamptz | NN | | |
| RetentionUntil | date | NULL | | Hết hạn lưu trữ theo chính sách dữ liệu cá nhân |
| ReviewStatus | varchar(10) | NULL | | `ACCEPTED`, `REJECTED`; rỗng khi chưa duyệt. Nhân viên chấm từng phần của hồ sơ (UNI-97 §4.18 Q128) |
| RejectReason | varchar(300) | NULL | | Ghi chú của nhân viên khi phần này bị từ chối |

### 4.7 `tblPassengerConsent` (AC-MIN)

> **Mục đích:** Bảng này ghi lại các lần hành khách đồng ý (hoặc rút lại đồng ý) với từng loại điều khoản – điều khoản sử dụng dịch vụ, chính sách quyền riêng tư, nhận thông tin marketing, cho phép AI dùng dữ liệu để cá nhân hóa gợi ý vé. Mục đích chính là tuân thủ pháp luật về bảo vệ dữ liệu cá nhân (NĐ 13/2023): hệ thống phải chứng minh được tại một thời điểm hành khách đã đồng ý phiên bản điều khoản nào, và phải tôn trọng việc rút lại đồng ý (ví dụ ngừng chạy tính năng gợi ý vé bằng AI nếu hành khách rút consent `AI_PERSONALIZATION`). Bản ghi được tạo tự động mỗi khi hành khách bấm "đồng ý" trên app hoặc khi nhân viên thu thập đồng ý tại quầy, và các dịch vụ khác (ví dụ domain 10 – gợi ý vé AI) phải kiểm tra bảng này trước khi xử lý dữ liệu cá nhân.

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

1. **Job hằng ngày** sinh/đóng `tblPassengerEntitlement` cho `AutoDerivedFromDob` theo `DateOfBirth` (tròn 60 tuổi → cấp `FREE_ELDERLY`; tròn 6 tuổi → đóng `FREE_CHILD_UNDER6`), **chỉ khi** `VerificationLevel ∈ {EKYC_ID, COUNTER_VERIFIED}` (bảng hành động §4.1 — đăng ký ưu tiên/miễn phí). Vì vậy truy vấn giá/đếm thẻ miễn phí chỉ cần đọc một bảng. `DateOfBirth` tự khai qua app **khóa sau lần ghi đầu**; sửa sau qua quầy/eKYC (UNI-100 follow-up 2026-11-03).
2. Ưu tiên sinh viên hết hạn theo năm học → job nhắc gia hạn 30 ngày trước; hết hạn thì vé tháng đang dùng **không bị thu hồi** (giá đã trả theo thời điểm mua); chỉ ảnh hưởng lần mua sau.
3. Hành khách ẩn danh (vé lượt quầy, thẻ ngân hàng) không có bản ghi ở đây: `PassengerId` trong `tblPassengerTicket`/`tblRide` cho phép NULL. Khớp QĐ: vé lượt là vé không định danh.
4. Dữ liệu PII chia 3 mức: **mã hóa cột** (số giấy tờ, SĐT), **hash** (tra cứu), **hiển thị che** (4 số cuối). `SUPPORT_AGENT` mặc định chỉ thấy che; xem đầy đủ cần quyền `PASSENGER:READ_PII` và ghi audit.
5. **Thời gian xét duyệt (tham chiếu TRAMOC):** sau xác thực CCCD gắn chip trên app Thẻ vé giao thông HN hoặc website, xét duyệt đối tượng ưu tiên/miễn phí thường **2–5 ngày làm việc**; khách nên đăng ký và chờ kết quả **trước** khi mua vé ưu tiên hoặc vé liên thông. Thông báo Sở 28/08/2026 nêu **3 ngày làm việc** cho hồ sơ ưu tiên/miễn phí (`docs/database/06-ticket-sales.md` §4.6). UniPass demo không mô phỏng SLA dài; màn nộp hồ sơ vẫn hiển thị lưu ý thời gian chờ. Chi tiết đối chiếu hoàn chênh khi mua vé trước khi duyệt: `docs/database/06-ticket-sales.md` §1.1.

## 7. Nhật ký thay đổi thiết kế

| Ngày | Task | Thay đổi | Lý do (Answer) |
|---|---|---|---|
| 2026-11-05 | UNI-102 Q3 **b** | Đưa `tblEntitlementEvidence` vào phạm vi **code P0** (migration V27); giữ schema §4.6 | Admin và hành khách cần lịch sử minh chứng / lần duyệt, không chỉ một cột path trên entitlement |
| 2026-11-06 | UNI-103 Q1 **a** | Thêm cột `PhotoStorageKey`, `PhotoSha256`, `ReviewStatus`, `RejectReason` trên `tblPassengerIdentity` (migration V28); không bảng hàng đợi mới | Human: tái dùng identity + ảnh + trạng thái duyệt; map `COUNTER_MANUAL` → `COUNTER_VERIFIED` |
| 2026-11-06 | UNI-103 Q6 **a** / REVIEW F1 | Unique partial `UX_tblPassengerIdentity_Passenger_Pending` trên `(PassengerId) WHERE ReviewStatus = 'PENDING'` (migration V29) | Chặn đua hai POST tạo hai hàng PENDING cùng passenger |
| 2026-11-17 | UNI-90 | `tblEntitlementType.EntitlementName` (dữ liệu, migration V50) | Tên nhóm là tiếng Việt thay cho mã: Người cao tuổi, Trẻ em dưới 6 tuổi, Nhân khẩu thuộc hộ nghèo, Người khuyết tật, Người có công, Học sinh, sinh viên, Công nhân khu công nghiệp; thông báo đã lưu cũng thay mã bằng tên | Thông báo, mail và hóa đơn in cột này và đang hiện mã như `PRIORITY_STUDENT`. Tên lấy theo cách NQ 07/2019 Điều 2 khoản 3 gọi từng nhóm | Chỉ đổi dòng còn trùng mã; không bỏ cột hay dòng | Giữ mã và dịch ở giao diện (thông báo và mail do server dựng, bỏ) |
| 2026-12-04 | UNI-97 (theo UNI-90 Q16, Q17) | **Không đổi lược đồ.** Người có quyền `FREE` đang hiệu lực không mua vé và không có vé 0 đồng: giao diện bỏ bộ chọn vé; `createOrder` từ chối 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS`. Chức năng gốc (miễn 100% cước) giữ nguyên, thực hiện ở lần quẹt (`FREE > vé thời gian > ví`, §4.5). Q16 cũ ("vé `FREE_POOR` giá 0 bỏ thanh toán") bị thay | Người vận hành xác nhận hướng (a) ngày 04/12/2026; chọn 409 thay cho 422. Bảng giá không có hạng giá `FREE` nên không có gói 0 đồng để bán |
| 2026-12-04 | UNI-97 Q82 | `tblPassengerConsent` vào **code P0** (migration V53), đúng bảng §4.7, **không đổi cột**. Ghi một dòng `PRIVACY` mỗi lần hành khách gửi CCCD hoặc hồ sơ miễn giảm sau khi tích đồng ý chính sách | Người vận hành chọn "Đưa tblPassengerConsent vào P0" ngày 04/12/2026; cần bằng chứng đồng ý theo NĐ 13/2023/NĐ-CP. `WithdrawnAt` chưa có màn rút lại (designed, not built) |
| 2026-12-07 | UNI-97 §4.15 (Q101, Q102, Q104) | **Không đổi lược đồ.** Ảnh mặt chỉ được tính khi nằm trên căn cước `APPROVED` hoặc hồ sơ ưu tiên `APPROVED`, không tính hồ sơ `PENDING`. Duyệt hồ sơ `FREE_ELDERLY` (nhân viên, cần ảnh mặt): đủ 60 tuổi tính đến ngày duyệt, nhân viên được sửa ngày sinh (ghi vào `tblPassengerIdentity.IdDateOfBirth` và `tblPassenger.DateOfBirth`, một dòng `tblSystemLog` nêu ngày cũ và mới), đồng thời duyệt căn cước `PENDING`; từ chối hồ sơ này cũng từ chối căn cước `PENDING` để khách nộp lại | Người vận hành chốt Q101, Q102, Q104 ngày 07/12/2026; hội đồng cần vết ai sửa ngày sinh. Người phụ trách bảng: Bảo |
| 2026-12-07 | — (tham chiếu vận hành) | Quy tắc §6 mục 5 | Ghi SLA duyệt 2–5 ngày làm việc (TRAMOC) và khuyến nghị chờ duyệt trước khi mua vé ưu tiên/liên thông | Người vận hành yêu cầu ghi lưu ý hệ thống vé HN ngày 07/12/2026 | Chỉ tài liệu | — |
| 2026-12-10 | UNI-97 §4.18 (Q125 đến Q131) | **Thêm hai cột** `ReviewStatus` (`ACCEPTED`, `REJECTED`, cho phép rỗng) và `RejectReason` (varchar(300)) vào `tblEntitlementEvidence` (migration V58, không xóa hay đổi tên cột nào). Nhân viên duyệt hồ sơ miễn giảm theo ba khung: căn cước, giấy tờ minh chứng, ảnh khuôn mặt, mỗi khung Đạt hoặc Không đạt kèm ghi chú riêng. Trạng thái từng phần nằm trên từng file; căn cước dùng cột `ReviewStatus`, `RejectReason` đã có của `tblPassengerIdentity`. Hồ sơ bị từ chối thì khách chỉ nộp lại phần Không đạt, server chép các file không bị từ chối sang hồ sơ mới | Người vận hành (Tuấn Anh) chọn "trạng thái trên từng file minh chứng" ngày 10/12/2026. Chức năng gốc (duyệt, từ chối kèm lý do, lưu minh chứng) giữ nguyên; thêm khả năng từ chối từng phần |
