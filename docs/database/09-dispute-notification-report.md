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

> **Mục đích:** Bảng này lưu từng hồ sơ khiếu nại mà hành khách, nhà vận hành hoặc cơ quan quản lý mở ra khi họ thấy có sai sót về tiền hoặc chuyến đi — ví dụ bị trừ cước sai, không ghi nhận tap-out, phân bổ doanh thu không đúng, hoặc số liệu trên sao kê không khớp. Mỗi hồ sơ gồm loại khiếu nại, mức độ ưu tiên, số tiền yêu cầu/được chấp nhận, trạng thái xử lý và hạn xử lý (SLA). Nhân viên CSKH hoặc bộ phận clearing là người xử lý; khi hồ sơ được chấp nhận, hệ thống sẽ liên kết sang chứng từ điều chỉnh ở domain Ride/Settlement chứ bảng này không tự sửa tiền.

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

> **Mục đích:** Một hồ sơ khiếu nại thường không chỉ nói chung chung mà phải chỉ rõ "sai ở đâu" — bảng này lưu từng đối tượng cụ thể bị tranh chấp trong một hồ sơ, ví dụ một chuyến đi bị tính tiền sai, một dòng sổ cái cụ thể, hoặc một kỳ bù trừ doanh thu. Mỗi dòng ghi số tiền yêu cầu, số tiền được chấp nhận và quyết định (chấp nhận/từ chối/một phần) cho riêng đối tượng đó. Nhân viên xử lý khiếu nại dùng bảng này để tách một khiếu nại lớn (ví dụ sao kê cả tháng) thành nhiều mục nhỏ và ra quyết định riêng cho từng mục, thay vì xử lý gộp cả hồ sơ.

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

> **Mục đích:** Bảng này ghi lại nhật ký từng lần trạng thái của một khiếu nại thay đổi (ví dụ từ "Đang tiếp nhận" sang "Đang xem xét" rồi "Đã giải quyết – chấp nhận"), kèm người thực hiện thay đổi, thời điểm và ghi chú. Mục đích chính là phục vụ truy vết/kiểm toán: khi hành khách hoặc cơ quan quản lý thắc mắc "khiếu nại của tôi đã được xử lý như thế nào, ai duyệt, lúc nào", nhân viên CSKH hoặc kiểm toán nội bộ có thể tra lại toàn bộ lịch sử xử lý thay vì chỉ thấy trạng thái hiện tại. Dữ liệu được hệ thống tự động tạo mỗi khi `tblDispute.Status` thay đổi.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DisputeStatusHistoryId | bigint | NN | PK | |
| DisputeId | uuid | NN | FK, IX | |
| FromStatus / ToStatus | varchar(20) | NN | | |
| ChangedBy | uuid | NN | FK | |
| ChangedAt | timestamptz | NN | | |
| Note | varchar(500) | NULL | | |

### 4.4 `tblNotificationTemplate` (AC-FULL)

> **Mục đích:** Bảng này lưu các mẫu nội dung thông báo dùng chung cho toàn hệ thống — tiêu đề và nội dung có sẵn placeholder (ví dụ `{{amount}}`, `{{rideDate}}`) để hệ thống tự động điền thông tin cụ thể khi gửi. Mỗi mẫu gắn với một loại sự kiện nghiệp vụ (chuyến đi vừa bị tính tiền, vé vừa kích hoạt, kỳ bù trừ cần duyệt, khiếu nại có cập nhật...) và một kênh gửi (push, email, SMS...). Đội vận hành/sản phẩm là người tạo và duyệt nội dung mẫu này trước, để khi hệ thống gửi thông báo hàng loạt thì nội dung luôn nhất quán, đúng chính tả và đã được kiểm duyệt — không phải soạn tay từng lần.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| NotificationTemplateId | int | NN | PK | |
| TemplateCode | varchar(50) | NN | UX | `RIDE_CHARGED`, `TICKET_ACTIVATED`, `SETTLEMENT_PENDING_APPROVAL`, `DISPUTE_UPDATED`, `TAP_DENIED_INSUFFICIENT_BALANCE` |
| Channel | varchar(10) | NN | | `PUSH`, `EMAIL`, `SMS`, `IN_APP`, `WEBHOOK` |
| TitleTemplate | varchar(200) | NN | | Có placeholder `{{var}}` |
| BodyTemplate | text | NN | | |
| IsActive | bool | NN | | |

### 4.5 `tblNotification` — thông báo đã tạo (AC-MIN, partition)

> **Mục đích:** Bảng này lưu từng thông báo cụ thể đã được hệ thống tạo ra (nội dung đã render xong từ mẫu ở mục 4.4) và gửi tới một hành khách hoặc một nhân viên — ví dụ "Chuyến đi của bạn vừa bị trừ 7.000đ" hay "Có một kỳ bù trừ đang chờ bạn duyệt". Bảng ghi rõ kênh gửi, trạng thái (đang chờ/đã gửi/thất bại/đã đọc) và các mốc thời gian gửi/đọc, phục vụ cho app hiển thị hộp thư thông báo và cho đội vận hành tra lỗi khi khách báo "không nhận được thông báo". Vì khối lượng bản ghi rất lớn và chỉ cần giữ ngắn hạn, bảng được phân vùng theo ngày và dọn dẹp sau 90 ngày.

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

> **Mục đích:** Bảng này lưu lựa chọn của từng hành khách về việc có muốn nhận thông báo qua một kênh cụ thể hay không (ví dụ bật push nhưng tắt SMS), kèm khung giờ yên tĩnh không muốn bị làm phiền. Đây là nơi hệ thống tra cứu trước khi gửi bất kỳ thông báo nào, để tôn trọng quyền riêng tư và tránh làm phiền khách ngoài ý muốn — hành khách tự thiết lập trong app, còn hệ thống gửi thông báo sẽ đọc bảng này mỗi lần gửi để quyết định có gửi hay không và gửi vào lúc nào.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerId | uuid | NN | PK, FK | |
| Channel | varchar(10) | NN | PK | |
| IsEnabled | bool | NN | | |
| QuietHoursStart / QuietHoursEnd | time | NULL | | |

Quan hệ **1 – n** từ passenger (thực chất khóa ghép = 1 dòng / kênh). Marketing còn phụ thuộc `tblPassengerConsent` (domain 03).

### 4.7 `tblReportDefinition` (AC-FULL)

> **Mục đích:** Bảng này là danh mục các loại báo cáo được phép chạy trong hệ thống — ví dụ "Sao kê vận hành hàng ngày", "Báo cáo trợ giá hàng tháng", "Sản lượng chuyến đi". Mỗi định nghĩa quy định quyền cần có để chạy/xem báo cáo, lịch chạy tự động (cron) mặc định và tham chiếu tới câu truy vấn/job đã được duyệt sẵn (không cho phép chạy SQL tùy ý từ giao diện, để tránh rủi ro bảo mật và hiệu năng). Đội kỹ thuật/vận hành khai báo và bảo trì danh mục này; đây là "thực đơn" để các bên liên quan (cơ quan quản lý, nhà vận hành, ban điều hành) chọn loại báo cáo cần khi tạo một lần chạy cụ thể.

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

> **Mục đích:** Bảng này ghi lại từng lần một báo cáo thực sự được chạy — ví dụ "Sao kê vận hành hàng ngày" chạy cho ngày 03/10/2026 với tham số lọc theo một nhà vận hành cụ thể. Mỗi lần chạy lưu khoảng thời gian dữ liệu, tham số đã dùng, trạng thái chạy (đang chờ/đang chạy/thành công/thất bại), số dòng kết quả và đường dẫn file xuất ra (PDF/Parquet...) trên kho lưu trữ. Dữ liệu được tạo bởi job lập lịch (cron) chạy tự động hoặc do một người dùng có quyền `REPORT:RUN` chủ động bấm chạy; kết quả này sau đó được gửi tới người nhận ở bảng 4.9.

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

> **Mục đích:** Bảng này ghi nhận một bản báo cáo đã chạy xong (ở bảng 4.8) được gửi cho ai — có thể là một nhân viên/người dùng cụ thể hoặc cả một tổ chức (ví dụ gửi hòm thư chung của một nhà vận hành hay cơ quan quản lý) — qua kênh nào (email, hệ thống nội bộ...) và trạng thái gửi có thành công hay không. Vì một lần chạy báo cáo có thể cần gửi tới nhiều người/tổ chức qua nhiều kênh khác nhau, bảng này tách riêng từng lượt gửi để dễ theo dõi và xử lý lại nếu gửi thất bại, phục vụ việc phân phối báo cáo định kỳ cho các bên liên quan theo đúng danh sách và quyền hạn.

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
7. **Quét QR bị từ chối vì thiếu số dư:** khi giữ cước (`FARE_HOLD`) lúc lên xe, hoặc khi vào ga / ra ga metro, trả `INSUFFICIENT_BALANCE`, hệ thống gửi `TAP_DENIED_INSUFFICIENT_BALANCE` (kênh `IN_APP`) cho chủ ví. Nội dung nêu giờ quét, điểm dừng, tuyến, số dư hiện tại và số tiền cần nạp. Số cần nạp là phần còn thiếu làm tròn lên nghìn đồng, tối thiểu 10.000đ (9.765đ thành 10.000đ). Không ghi đúng số cước cần giữ vào thông báo; máy nhân viên vẫn hiện số cần giữ đúng từng đồng. Lượt lên xe bị hoàn tác nên thông báo lưu trong giao dịch riêng. Mỗi lần quét bị từ chối tạo một thông báo, chưa chống lặp. Bấm thông báo mở màn nạp tiền với số đã điền sẵn.

## 7. Nhật ký thay đổi thiết kế

Từ 12/11/2026 ba bảng thông báo (`tblNotificationTemplate`, `tblNotification`, `tblNotificationPreference`) được code ở mức **P1** theo UNI-81 (chủ bảng: Kiên). Khiếu nại (§4.1 đến §4.3) và báo cáo (§4.7 đến §4.9) vẫn **để trên giấy**. Kênh làm thật: `IN_APP` và `EMAIL`; `PUSH`, `SMS`, `WEBHOOK` là "designed, not built". Migration: `V39__notification.sql`. Không có bảng hay cột nào bị xóa. Có bốn lệch so với thiết kế gốc ở §4.4 và §4.5, nguồn là các ô Answer của `.vibe/UNI-81/SPECS.md`:

| Ngày | Task | Thay đổi | Lý do (Answer) |
|---|---|---|---|
| 2026-11-11 | UNI-81 Q4 **B** | `tblNotification` là bảng thường, khóa chính `NotificationId`, không phân vùng theo `BusinessDate`, không khóa ghép. Giữ cột `BusinessDate`. Một tác vụ xóa dòng quá 90 ngày thay cho dọn partition. Phân vùng: "designed, not built" | Người dùng chọn B (2026-11-11): đúng cách P0 xử lý phân vùng hiện nay; `NOTIFICATION_RETENTION_DAYS` = 90 (11-system-audit) |
| 2026-11-11 | UNI-81 Q4 **B** | Thêm cột `CreatedAt` vào `tblNotification` | Chỉ mục ở §4.5 dùng `CreatedAt` nhưng bảng không có cột này; người dùng chọn "thêm CreatedAt" |
| 2026-11-11 | UNI-81 Q12 | Thêm cột `AttemptCount` vào `tblNotification` (số lần thử gửi) | Thử lại tối đa 3 lần, chờ 1 phút rồi 5 phút, sau đó `FAILED`; cần đếm số lần. Người dùng duyệt theo đề xuất R (2026-11-11) |
| 2026-11-11 | UNI-81 Q17 | `tblNotificationTemplate`: ràng buộc duy nhất đổi từ `TemplateCode` thành `(TemplateCode, Channel)`; thêm chỉ mục cho khóa ngoại `NotificationTemplateId` | Mỗi dòng mẫu là một cặp (mã, kênh), một mã có thể có hai dòng `IN_APP` và `EMAIL`. Người dùng duyệt "duyệt" (2026-11-11) |
| 2026-11-13 | UNI-87 | Thêm mẫu `TAP_DENIED_INSUFFICIENT_BALANCE` (`IN_APP`) vào `tblNotificationTemplate`, thêm bằng migration `V40__notification_tap_denied_balance.sql`; thêm quy tắc §6 mục 7. Không đổi cột hay bảng | Người dùng yêu cầu báo khi quét QR mà ví không đủ tiền và chọn tạo migration V40. Nội dung mẫu do người làm soạn, chưa có dòng Answer trong SPECS vì đây là sửa nhỏ ngoài quy trình 5 gate |
| 2026-11-17 | UNI-90 | `tblNotificationTemplate` thêm `TICKET_CONCESSION_REFUND` (IN_APP, EMAIL) (V49); thư HTML cho thông báo này | Thông báo hoàn tiền chênh lệch vé tháng, bấm mở hóa đơn; thư EMAIL của mã này gửi dạng HTML kèm bản text và nút "Xem hóa đơn" | SPECS UNI-90 4b R8, R9. Các thông báo khác vẫn gửi dạng text | Một mã mới, hai mẫu; `EmailNotificationSender.sendHtml` | Gửi bằng bộ gửi biên lai nạp ví (bỏ qua tùy chọn kênh của khách, bỏ) |
| 2026-12-08 | UNI-90 (mở lại) | **Bỏ** hai mẫu `TICKET_CONCESSION_REFUND` (IN_APP, EMAIL) trong `tblNotificationTemplate` và các thông báo đã dùng mẫu (V56); bỏ thư HTML `refund-receipt.html` và `RefundReceiptMailTemplate` | Luồng hoàn chênh lệch miễn giảm bị bỏ nên không còn thông báo hoàn tiền (xem `06-ticket-sales.md`, dòng 08/12/2026). `tblNotification.NotificationTemplateId` có khóa ngoại tới mẫu (V39), nên thông báo cũ phải xóa trước mẫu | Mất lịch sử các thông báo hoàn chênh lệch đã gửi | Giữ mẫu nhưng không dùng (bỏ: mẫu thừa) |
| 2026-12-10 | — | §6 mục 7: thông báo thiếu số dư thêm số cần nạp (làm tròn lên nghìn, tối thiểu 10.000đ) và mở màn nạp với số đã điền. Không thêm cột. Máy nhân viên vẫn hiện số cần giữ đúng từng đồng | Người dùng yêu cầu (10/12/2026): ví 0đ quét không đủ thì khách thấy số cần nạp đã làm tròn và nút Nạp tiền điền sẵn số đó |

Chưa thống nhất, cần người xác nhận (docs không tự chọn): §6 mục 3 viết thông báo kỳ bù trừ gửi cho user có `SETTLEMENT:APPROVE`, còn UNI-81 chọn người duyệt theo `RequiredRoleCode` và `RequiredOrganizationType` của `tblApprovalPolicy` (08 §4.12, SPECS B15). §6 mục 6 viết "không nhúng số CCCD/số thẻ", còn thông báo định danh đang nêu CCCD che bốn số cuối (SPECS Q29). Hai điểm này nằm trong danh sách mở của `.vibe/UNI-81/SPECS.md` mục 6.1.
