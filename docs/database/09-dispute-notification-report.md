# 09 – Khiếu nại, Thông báo & Báo cáo

## 1. Phạm vi

Các kênh **tương tác sau giao dịch** giữa hành khách / nhà vận hành / cơ quan quản lý với hệ thống tiền:

- Khiếu nại cước, chuyến đi, phân bổ, sao kê.
- Thông báo đẩy tới app / email / SMS / webhook nội bộ.
- Báo cáo định kỳ và ad-hoc gửi đúng người nhận theo RBAC.

Domain này **không tự sửa tiền**. Mọi chấp nhận khiếu nại tạo chứng từ ở domain 07 (`tblRideAdjustment`) hoặc 08 (`SettlementRun` loại `ADJUSTMENT`).

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblPassenger ||--o{ tblDispute : "opens"
  tblOrganization ||--o{ tblDispute : "opens as operator"
  tblDispute ||--o{ tblDisputeItem : "1-n"
  tblDispute ||--o{ tblDisputeStatusHistory : "1-n"
  tblRide ||--o{ tblDisputeItem : "optional"
  tblLedgerEntry ||--o{ tblDisputeItem : "optional"
  tblSettlementRun ||--o{ tblDisputeItem : "optional"
  tblPassenger ||--o{ tblNotification : "1-n"
  tblUserAccount ||--o{ tblNotification : "1-n staff"
  tblNotificationTemplate ||--o{ tblNotification : "1-n"
  tblReportDefinition ||--o{ tblReportInstance : "1-n"
  tblReportInstance ||--o{ tblReportRecipient : "n-n decomposed"
  tblUserAccount ||--o{ tblReportRecipient : "receives"
  tblOrganization ||--o{ tblReportRecipient : "receives as org"

  tblDispute {
    uuid DisputeId PK
    varchar DisputeNo UK
    varchar Category
    varchar Status
    bigint ClaimedAmountVnd
  }
  tblDisputeItem {
    bigint DisputeItemId PK
    uuid DisputeId FK
    varchar SubjectType
    bigint ClaimedAmountVnd
  }
  tblNotification {
    bigint NotificationId PK
    date BusinessDate PK
    varchar Channel
    varchar Status
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblDispute` | E – UUIDv7 + `DisputeNo` (H) | Hồ sơ lộ ra app/web; số chứng từ để CSKH tra |
| `tblDisputeItem`, `tblDisputeStatusHistory` | bigint identity | Chi tiết |
| `tblNotification` | **F** – bigint + partition `BusinessDate` | Khối lượng lớn, TTL ngắn; archive/drop partition sau 90 ngày |
| `tblNotificationTemplate`, `tblReportDefinition` | R – int + Code | Danh mục |
| `tblReportInstance` | E – UUIDv7 | Mỗi lần chạy báo cáo |
| `tblReportRecipient` | J – khóa ghép hoặc bigint nếu cần trạng thái gửi phức tạp | Phân rã n–n Instance ↔ Recipient |

## 4. Chi tiết bảng

### 4.1 `tblDispute` — hồ sơ khiếu nại (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DisputeId | uuid | NN | PK | |
| DisputeNo | varchar(30) | NN | UX | `DS-YYYYMM-######` |
| OpenedByType | varchar(15) | NN | | `PASSENGER`, `OPERATOR`, `REGULATOR`, `SYSTEM` |
| PassengerId | uuid | NULL | FK, IX | |
| OrganizationId | int | NULL | FK, IX | Nhà vận hành mở khiếu nại sao kê |
| OpenedByUserAccountId | uuid | NN | FK | |
| Category | varchar(25) | NN | | `FARE_OVERCHARGE`, `MISSING_TAP_OUT`, `WRONG_ALLOCATION`, `STATEMENT_MISMATCH`, `ENTITLEMENT`, `OTHER` |
| Status | varchar(20) | NN | | `OPEN`, `IN_REVIEW`, `WAITING_CUSTOMER`, `RESOLVED_ACCEPTED`, `RESOLVED_REJECTED`, `CANCELLED` |
| Priority | varchar(10) | NN | | `LOW`, `NORMAL`, `HIGH` |
| SubjectSummary | varchar(300) | NN | | |
| ClaimedAmountVnd | bigint | NULL | | Tổng yêu cầu |
| AcceptedAmountVnd | bigint | NULL | | Sau giải quyết |
| AssignedToStaffId | uuid | NULL | FK→tblStaff | |
| RelatedRideAdjustmentId | uuid | NULL | | Kết quả chấp nhận → domain 07 |
| RelatedSettlementRunId | uuid | NULL | | Kỳ điều chỉnh → domain 08 |
| OpenedAt / ResolvedAt | timestamptz | NN / NULL | | |
| SlaDueAt | timestamptz | NULL | | |

### 4.2 `tblDisputeItem` — phân rã n–n Dispute ↔ đối tượng tranh chấp (AC-FULL)

Một hồ sơ có thể gắn nhiều chuyến / nhiều dòng sổ cái / một kỳ bù trừ.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DisputeItemId | bigint | NN | PK | |
| DisputeId | uuid | NN | FK, IX | |
| SubjectType | varchar(20) | NN | | `RIDE`, `LEDGER_ENTRY`, `SETTLEMENT_RUN`, `PASS_ALLOCATION`, `PAYMENT` |
| RideId / RideBusinessDate | bigint / date | NULL | | |
| LedgerEntryId / LedgerBusinessDate | bigint / date | NULL | | |
| SettlementRunId | uuid | NULL | | |
| PassAllocationId | uuid | NULL | | |
| PaymentId | uuid | NULL | | |
| ClaimedAmountVnd | bigint | NULL | | |
| AcceptedAmountVnd | bigint | NULL | | |
| Decision | varchar(12) | NULL | | `PENDING`, `ACCEPTED`, `REJECTED`, `PARTIAL` |
| DecisionNote | varchar(300) | NULL | | |

`CK (num_nonnulls(RideId, LedgerEntryId, SettlementRunId, PassAllocationId, PaymentId) = 1)` — exclusive arc theo `SubjectType`.

### 4.3 `tblDisputeStatusHistory` (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DisputeStatusHistoryId | bigint | NN | PK | |
| DisputeId | uuid | NN | FK, IX | |
| FromStatus / ToStatus | varchar(20) | NN | | |
| ChangedBy | uuid | NN | FK | |
| ChangedAt | timestamptz | NN | | |
| Note | varchar(500) | NULL | | |

### 4.4 `tblNotificationTemplate` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| NotificationTemplateId | int | NN | PK | |
| TemplateCode | varchar(50) | NN | UX | `RIDE_CHARGED`, `TICKET_ACTIVATED`, `SETTLEMENT_PENDING_APPROVAL`, `DISPUTE_UPDATED` |
| Channel | varchar(10) | NN | | `PUSH`, `EMAIL`, `SMS`, `IN_APP`, `WEBHOOK` |
| TitleTemplate | varchar(200) | NN | | Có placeholder `{{var}}` |
| BodyTemplate | text | NN | | |
| IsActive | bool | NN | | |

### 4.5 `tblNotification` — thông báo đã tạo (AC-MIN, partition)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| NotificationId | bigint | NN | PK | |
| BusinessDate | date | NN | PK | |
| NotificationTemplateId | int | NN | FK | |
| Channel | varchar(10) | NN | | |
| PassengerId | uuid | NULL | IX | |
| UserAccountId | uuid | NULL | IX | Nhân viên / approver |
| Title | varchar(200) | NN | | Đã render |
| Body | text | NN | | |
| Payload | jsonb | NULL | | Deep link, ids |
| Status | varchar(12) | NN | | `PENDING`, `SENT`, `FAILED`, `READ` |
| ScheduledAt / SentAt / ReadAt | timestamptz | NULL | | |
| ProviderMsgId | varchar(80) | NULL | | |
| ErrorMessage | varchar(300) | NULL | | |

Index: `(PassengerId, CreatedAt DESC)`, `(UserAccountId, Status)` WHERE chưa đọc.

### 4.6 `tblNotificationPreference` — opt-in theo kênh (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerId | uuid | NN | PK, FK | |
| Channel | varchar(10) | NN | PK | |
| IsEnabled | bool | NN | | |
| QuietHoursStart / QuietHoursEnd | time | NULL | | |

Quan hệ **1 – n** từ passenger (thực chất khóa ghép = 1 dòng / kênh). Marketing còn phụ thuộc `tblPassengerConsent` (domain 03).

### 4.7 `tblReportDefinition` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ReportDefinitionId | int | NN | PK | |
| ReportCode | varchar(50) | NN | UX | `DAILY_OPERATOR_STATEMENT`, `MONTHLY_SUBSIDY`, `RIDE_VOLUME` |
| ReportName | varchar(150) | NN | | |
| RequiredPermissionCode | varchar(80) | NN | | Kiểm trước khi chạy/xem |
| DefaultCron | varchar(40) | NULL | | |
| QueryKey | varchar(80) | NN | | Key tới job/SQL đã duyệt (không nhận SQL tự do từ UI) |
| IsActive | bool | NN | | |

### 4.8 `tblReportInstance` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ReportInstanceId | uuid | NN | PK | |
| ReportDefinitionId | int | NN | FK, IX | |
| PeriodStart / PeriodEnd | date | NN | | |
| Parameters | jsonb | NN | | Lọc org, tuyến… đã validate |
| Status | varchar(12) | NN | | `QUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED` |
| StorageKey | varchar(300) | NULL | | File PDF/Parquet trên object storage |
| RowCount | bigint | NULL | | |
| GeneratedBy | uuid | NULL | FK | NULL = job hệ thống |
| GeneratedAt | timestamptz | NULL | | |
| ErrorMessage | varchar(500) | NULL | | |

### 4.9 `tblReportRecipient` — phân rã n–n Instance ↔ người nhận (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ReportInstanceId | uuid | NN | PK, FK | |
| RecipientUserAccountId | uuid | NULL | PK, FK | |
| RecipientOrganizationId | int | NULL | PK, FK | Gửi tới hòm thư org |
| DeliveryChannel | varchar(10) | NN | PK | |
| DeliveryStatus | varchar(12) | NN | | `PENDING`, `SENT`, `FAILED` |
| SentAt | timestamptz | NULL | | |

`CK (num_nonnulls(RecipientUserAccountId, RecipientOrganizationId) = 1)`.  
PK ghép đủ 4 cột (hoặc dùng bigint identity + UX) để một instance gửi nhiều kênh cho cùng người.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblPassenger / tblOrganization | tblDispute | 1 – n | | RESTRICT | |
| tblDispute | tblDisputeItem | **1 – n** | DisputeId | CASCADE | Exclusive arc tới ride/ledger/… |
| tblDispute ↔ Ride/Ledger/Run/… | tblDisputeItem | **n – n** | | RESTRICT | Phân rã |
| tblDispute | tblDisputeStatusHistory | 1 – n | | CASCADE | |
| tblNotificationTemplate | tblNotification | 1 – n | | RESTRICT | |
| tblPassenger / tblUserAccount | tblNotification | 1 – n | | RESTRICT | |
| tblPassenger | tblNotificationPreference | 1 – n | khóa ghép | CASCADE | |
| tblReportDefinition | tblReportInstance | 1 – n | | RESTRICT | |
| tblReportInstance ↔ User/Org | tblReportRecipient | **n – n** | | CASCADE | Phân rã |

## 6. Quy tắc nghiệp vụ

1. **Chấp nhận khiếu nại cước:** `RESOLVED_ACCEPTED` chỉ khi đã tạo `tblRideAdjustment` (và/hoặc hoàn ví qua ledger). Không `UPDATE` trực tiếp `tblRide` đã khóa.
2. **Khiếu nại sao kê:** gắn `SettlementRunId`; nếu chấp nhận → Trung tâm tạo run `ADJUSTMENT`, không sửa run `APPROVED`.
3. **Thông báo settlement:** gửi cho user có `SETTLEMENT:APPROVE` còn hiệu lực; tôn trọng MFA/out-of-band không nằm ở bảng này.
4. **Báo cáo không nhận SQL từ client** — chỉ `QueryKey` whitelist; kết quả lọc thêm theo `DataScope` của người xem.
5. **RBAC:** `DISPUTE:CREATE` (passenger own / operator org), `DISPUTE:RESOLVE` (`SUPPORT_AGENT` / clearing), `REPORT:RUN`, `REPORT:READ`.
6. PII trong body thông báo: không nhúng số CCCD/số thẻ; chỉ TicketNo che, số tiền, deep link.
