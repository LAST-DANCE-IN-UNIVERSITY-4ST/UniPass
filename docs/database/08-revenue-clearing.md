# 08 – Phân bổ doanh thu, Vé miễn phí & Bù trừ

## 1. Phạm vi

Domain tài chính cốt lõi của UniPass (web quản trị tiền). Trả lời:

- Vé lượt → doanh thu **trực tiếp** cho tuyến đã đi.
- Vé thời gian cần phân bổ → chia theo **công thức DTi** (QĐ Phụ lục I mục 3.4).
- Vé miễn phí → **quy đổi doanh thu trợ giá** rồi phân bổ về tuyến.
- Tổng hợp theo nhà vận hành → sao kê phải trả ròng → duyệt 2 cấp → chi trả.

```
tblRide (fact) ──► tblPassAllocation (+ lines)     ──┐
                 ──► tblFreeTicketMonthlyCalc (+…) ──┼──► tblSettlementRun
tblTicketOrder/Payment (tiền mặt thu hộ, khấu trừ) ──┘         │
                                                               ▼
                                                    tblSettlementLine
                                                               ▼
                                                    tblOperatorStatement
                                                               ▼
                                                    tblSettlementApproval (2 bước)
                                                               ▼
                                                    tblPayout
```

### Công thức đã tra cứu (bắt buộc đúng trước khi code)

**1) Phân bổ vé cần phân bổ (ngày / tuần / tháng liên tuyến / đa phương thức / dài hạn):**

\[
DT_i = \frac{a_i \times \text{Giá mở cửa} + b_i \times \text{Giá 1km}}{\sum_{j=1}^{n}(a_j \times \text{Giá mở cửa} + b_j \times \text{Giá 1km})} \times \text{Giá vé}
\]

- \(a_i\): số lần **lên xe** trên tuyến \(i\) (trong cửa sổ hiệu lực vé).
- \(b_i\): tổng **cự ly** (km) trên tuyến \(i\).
- Đơn giá mở cửa /km **theo phương thức của tuyến** (bus ≠ metro). Trong DB dùng trọng số nguyên:

```
WeightMilli_i = a_i * BaseFareVnd_mode * 1000 + DistanceM_i * PerKmVnd_mode
              = Σ FareWeightMilli của các ride hợp lệ trên tuyến i
Allocated_i   = floor(PricePaid * Weight_i / SumWeight)  + phân phần dư lớn nhất
```

**2) Doanh thu 1 vé không tính tiền:**

\[
DT_{free} = \frac{\bar{d}_{free}}{\bar{d}_{month}} \times \overline{P}_{priority\_month}
\]

Tổng = \(DT_{free} \times\) (số thẻ miễn phí **thực tế sử dụng** trong tháng).

**3) ΔG** — xem domain 04 (`tblFareAdjustmentRun`), không thuộc chu kỳ bù trừ hàng ngày.

### Sai lệch so với bản Notion cũ

| Bản cũ | Vấn đề | Thiết kế mới |
|---|---|---|
| `revenue_settlements.total_revenue_share` một số | Không tách loại doanh thu, nguồn tiền, tiền mặt thu hộ, khấu trừ | `SettlementRun` → `SettlementLine` → `OperatorStatement` (gross / cash kept / deduction / net) |
| `pass_revenue_allocations` thiếu ràng buộc tổng = giá vé | Lệch vài đồng / sai mẫu số đa phương thức | Lưu tử/mẫu số, `formula_version`, làm tròn phần dư lớn nhất, CK tổng dòng = giá |
| `free_ticket_revenue_imputations` PK = tháng, không lưu đầu vào | Không tái lập / kiểm toán | `tblFreeTicketMonthlyCalc` lưu đủ biến số + dòng phân bổ tuyến |
| Duyệt chỉ có bảng approval | Thiếu phiên bản tính lại, bất biến sau duyệt | `RunVersion`, status machine, điều chỉnh = run mới loại `ADJUSTMENT` |
| Không có khấu trừ / tiền mặt thu hộ | Sao kê sai | `tblDeductionRule`, `CashCollectedVnd` trên statement |

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblPassengerTicket ||--o{ tblPassAllocation : "1-n windows"
  tblPassAllocation ||--o{ tblPassAllocationLine : "1-n"
  tblRoute ||--o{ tblPassAllocationLine : "1-n"
  tblPassAllocation ||--o{ tblSettlementLine : "source"
  tblFreeTicketMonthlyCalc ||--o{ tblFreeTicketAllocationLine : "1-n"
  tblSettlementRun ||--o{ tblSettlementLine : "1-n"
  tblSettlementRun ||--o{ tblOperatorStatement : "1-n"
  tblOrganization ||--o{ tblOperatorStatement : "1-n"
  tblOperatorStatement ||--o{ tblSettlementLine : "aggregates"
  tblSettlementRun ||--o{ tblSettlementApproval : "1-n steps"
  tblApprovalPolicy ||--o{ tblSettlementApproval : "defines"
  tblOperatorStatement ||--o{ tblPayout : "1-n"
  tblDeductionRule ||--o{ tblSettlementLine : "optional"

  tblSettlementRun {
    uuid SettlementRunId PK
    varchar RunNo UK
    varchar PeriodType
    date PeriodStart
    date PeriodEnd
    smallint RunVersion
    varchar Status
  }
  tblPassAllocation {
    uuid PassAllocationId PK
    uuid PassengerTicketId FK
    bigint PricePaidVnd
    bigint TotalWeightMilli
    varchar Status
  }
  tblOperatorStatement {
    uuid OperatorStatementId PK
    int OrganizationId FK
    bigint GrossRevenueVnd
    bigint CashCollectedVnd
    bigint DeductionVnd
    bigint NetPayableVnd
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblSettlementRun`, `tblPassAllocation`, `tblFreeTicketMonthlyCalc`, `tblOperatorStatement`, `tblPayout` | E – UUIDv7 + số chứng từ H | Chứng từ tài chính lộ ra web/duyệt/chi trả; UUID chống đoán; `RunNo`/`StatementNo`/`PayoutNo` để kế toán |
| `tblPassAllocationLine`, `tblFreeTicketAllocationLine`, `tblSettlementLine` | bigint identity | Dòng chi tiết; không cần UUID |
| `tblSettlementApproval` | bigint identity | Nhiều bước / nhiều lần từ chối-làm lại |
| `tblApprovalPolicy`, `tblDeductionRule`, `tblClearingCalendar` | R – int/smallint | Danh mục ít dòng |
| `tblUnallocatedRevenuePool` | R/E tùy kích thước | Quỹ chờ quyết định chính sách **[Q5]** |

**Bất biến:** sau `Status = APPROVED` (đủ 2 bước), **cấm UPDATE** số tiền trên run/line/statement (trigger). Sửa sai = tạo `SettlementRun` mới `PeriodType` giữ nguyên, `RunType = ADJUSTMENT`, `AdjustsRunId` trỏ run cũ.

## 4. Chi tiết bảng

### 4.1 `tblClearingCalendar` — lịch chốt kỳ (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ClearingCalendarId | int | NN | PK | |
| PeriodType | varchar(10) | NN | | `DAILY`, `MONTHLY` |
| PeriodStart / PeriodEnd | date | NN | | End inclusive |
| SoftLockAt / HardLockAt | timestamptz | NULL | | |
| Status | varchar(12) | NN | | `SCHEDULED`, `OPEN`, `SOFT_LOCKED`, `CLOSED` |

`UX (PeriodType, PeriodStart)`.

### 4.2 `tblDeductionRule` — khấu trừ trước khi chia **[Q4]** (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DeductionRuleId | int | NN | PK | |
| DeductionCode | varchar(30) | NN | UX | `PASSENGER_INSURANCE`, `PAYMENT_INTERMEDIARY_FEE` |
| CalcMethod | varchar(20) | NN | | `PERCENT_OF_GROSS`, `FIXED_PER_TICKET`, `FIXED_AMOUNT` |
| RateBps | int | NULL | | Basis points (100 = 1%) |
| FixedAmountVnd | bigint | NULL | | |
| AppliesToRevenueClass | varchar(20) | NN | | `ALL`, `MULTIMODAL_PASS`, `SINGLE`… |
| ValidDuring | daterange | NN | | |
| LegalDocumentId | int | NULL | FK | |
| Status | varchar(10) | NN | | |

### 4.3 `tblPassAllocation` — phân bổ một vé thời gian (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassAllocationId | uuid | NN | PK | |
| PassengerTicketId | uuid | NN | FK, IX | |
| WindowStart / WindowEnd | date | NN | | **[Q2]** cả đời vé hoặc từng tháng |
| IsProvisional | bool | NN | | `true` = tạm tính giữa chừng dài hạn |
| PricePaidVnd | bigint | NN | | Snapshot từ vé (phần thuộc cửa sổ) |
| TotalWeightMilli | bigint | NN | | Σ Weight các tuyến; 0 = không đi |
| FormulaVersion | varchar(20) | NN | | `DTI_QD3316_DRAFT_v1` |
| AllocationBucket | varchar(20) | NN | | `ROUTE_PRORATA`, `DIRECT_SCOPE_ROUTE`, `UNALLOCATED_POOL` **[Q5]** |
| Status | varchar(12) | NN | | `CALCULATING`, `CALCULATED`, `INCLUDED_IN_SETTLEMENT`, `VOID` |
| CalculatedAt | timestamptz | NULL | | |
| SettlementRunId | uuid | NULL | FK | Kỳ đã nhận |

`UX (PassengerTicketId, WindowStart, WindowEnd) WHERE Status <> 'VOID'`.

### 4.4 `tblPassAllocationLine` — phân rã 1–n theo tuyến (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassAllocationLineId | bigint | NN | PK | |
| PassAllocationId | uuid | NN | FK, IX | |
| RouteId | int | NN | FK | |
| OrganizationId | int | NN | FK | Snapshot nhà vận hành |
| ModeId | smallint | NN | | |
| BoardingsCount | int | NN | | \(a_i\) |
| TotalDistanceM | bigint | NN | | \(b_i\) mét |
| BaseFareVndUsed / PerKmVndUsed | int | NN | | Đơn giá theo mode |
| WeightMilli | bigint | NN | | Tử số |
| AllocatedAmountVnd | bigint | NN | | Sau làm tròn |
| RemainderRank | smallint | NULL | | Thứ tự nhận +1đ khi phân phần dư |

Ràng buộc ứng dụng (kiểm sau khi insert đủ dòng):  
`SUM(AllocatedAmountVnd) = PassAllocation.PricePaidVnd`  
`SUM(WeightMilli) = PassAllocation.TotalWeightMilli`.

**Làm tròn phần dư lớn nhất:**

1. `raw_i = Price * Weight_i / SumWeight` (số thực hoặc chia nguyên + dư).
2. `base_i = floor(raw_i)`.
3. `remainder = Price − Σ base_i`.
4. Cộng 1đ cho `remainder` dòng có phần thập phân lớn nhất (ổn định bằng `RouteId` nếu bằng nhau).

### 4.5 `tblFreeTicketMonthlyCalc` — quy đổi doanh thu vé miễn phí (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| FreeTicketMonthlyCalcId | uuid | NN | PK | |
| PeriodMonth | date | NN | UX | Ngày đầu tháng |
| CohortDefinition | varchar(40) | NN | | **[Q10]** vd `MONTH_PASS_PRIORITY_USERS` |
| AvgDistanceFreeM | bigint | NN | | \(\bar{d}_{free}\) |
| AvgDistanceMonthPassM | bigint | NN | | \(\bar{d}_{month}\) |
| AvgPriorityMonthPriceVnd | bigint | NN | | \(\overline{P}\) |
| ImputedValuePerTicketVnd | bigint | NN | | \(DT_{free}\) đã làm tròn |
| ActiveFreeTicketsCount | int | NN | | Số thẻ FREE **có ≥ 1 ride** trong tháng |
| TotalImputedRevenueVnd | bigint | NN | | `Imputed × Count` |
| FormulaVersion | varchar(20) | NN | | |
| Status | varchar(12) | NN | | |
| SettlementRunId | uuid | NULL | FK | |

`CK (AvgDistanceMonthPassM > 0 OR ActiveFreeTicketsCount = 0)`.

### 4.6 `tblFreeTicketAllocationLine` — chia trợ giá về tuyến **[Q3]** (AC-MIN)

QĐ chỉ quy định **tổng**. Đề xuất mặc định: phân bổ `TotalImputedRevenueVnd` theo DTi trên **tập ride dùng quyền FREE** trong tháng (cùng công thức trọng số).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| FreeTicketAllocationLineId | bigint | NN | PK | |
| FreeTicketMonthlyCalcId | uuid | NN | FK, IX | |
| RouteId | int | NN | FK | |
| OrganizationId | int | NN | FK | |
| BoardingsCount | int | NN | | |
| TotalDistanceM | bigint | NN | | |
| WeightMilli | bigint | NN | | |
| AllocatedAmountVnd | bigint | NN | | |

Nguồn tiền của các dòng này = `STATE_SUBSIDY` (không phải tiền HK).

### 4.7 `tblUnallocatedRevenuePool` — quỹ vé không đi **[Q5]** (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PoolId | uuid | NN | PK | |
| PeriodMonth | date | NN | | |
| SourcePassAllocationId | uuid | NN | FK | |
| AmountVnd | bigint | NN | | |
| Status | varchar(15) | NN | | `HELD`, `RELEASED_TO_SETTLEMENT`, `WRITTEN_OFF` |
| ResolutionNote | varchar(300) | NULL | | |

### 4.8 `tblSettlementRun` — kỳ bù trừ (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementRunId | uuid | NN | PK | |
| RunNo | varchar(30) | NN | UX | `CLR-20261004-001` |
| RunType | varchar(15) | NN | | `REGULAR`, `ADJUSTMENT` |
| PeriodType | varchar(10) | NN | | `DAILY`, `MONTHLY` |
| PeriodStart / PeriodEnd | date | NN | | |
| RunVersion | smallint | NN | | Tăng khi tính lại trước duyệt |
| AdjustsRunId | uuid | NULL | FK self | Run điều chỉnh |
| Status | varchar(20) | NN | | `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED`, `VOID` |
| InputDataHash | char(64) | NN | | Hash tập RideId/AllocationId đầu vào — chống sửa thầm |
| FormulaVersion | varchar(20) | NN | | |
| TotalGrossRevenueVnd | bigint | NN | | |
| TotalCashCollectedVnd | bigint | NN | | |
| TotalDeductionVnd | bigint | NN | | |
| TotalNetPayableVnd | bigint | NN | | |
| TotalSubsidyVnd | bigint | NN | | Phần nhà nước trợ giá (vé FREE) |
| CalculatedBy | uuid | NN | FK→tblUserAccount | Maker — `CLEARING_OPERATOR` |
| CalculatedAt | timestamptz | NULL | | |
| Notes | text | NULL | | |

Máy trạng thái:

```
DRAFT → CALCULATED → PENDING_APPROVAL → APPROVED → PAYOUT_IN_PROGRESS → CLOSED
                         ↓                ↓
                      DRAFT (recalc)   REJECTED → DRAFT
```

### 4.9 `tblSettlementLine` — chi tiết doanh thu theo org/tuyến/loại (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementLineId | bigint | NN | PK | |
| SettlementRunId | uuid | NN | FK, IX | |
| OperatorStatementId | uuid | NULL | FK, IX | Gán sau khi gom statement |
| OrganizationId | int | NN | FK | |
| RouteId | int | NULL | FK | NULL = dòng cấp org (khấu trừ chung) |
| RevenueClass | varchar(25) | NN | | `SINGLE_RIDE`, `PASS_DIRECT`, `PASS_PRORATA`, `FREE_IMPUTED`, `ADJUSTMENT`, `DEDUCTION`, `CASH_OFFSET` |
| FundingSource | varchar(20) | NN | | `PASSENGER_FARE`, `STATE_SUBSIDY`, `OPERATOR_CASH_KEPT` |
| Direction | char(2) | NN | | `CR` (org được hưởng), `DR` (trừ / nợ) |
| AmountVnd | bigint | NN | | `> 0` |
| SourcePassAllocationId | uuid | NULL | | |
| SourceFreeCalcId | uuid | NULL | | |
| SourceRideBusinessDate | date | NULL | | Với `SINGLE_RIDE` có thể gom theo ngày+tuyến |
| DeductionRuleId | int | NULL | FK | |
| Description | varchar(300) | NULL | | |

Index: `(SettlementRunId, OrganizationId, RevenueClass)`.

### 4.10 `tblOperatorStatement` — sao kê nhà vận hành (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| OperatorStatementId | uuid | NN | PK | |
| SettlementRunId | uuid | NN | FK | |
| OrganizationId | int | NN | FK | |
| StatementNo | varchar(30) | NN | UX | |
| GrossRevenueVnd | bigint | NN | | Σ line CR loại doanh thu |
| SubsidyRevenueVnd | bigint | NN | | Phần `STATE_SUBSIDY` |
| CashCollectedVnd | bigint | NN | | Tiền mặt org đã thu hộ (từ domain 06) |
| DeductionVnd | bigint | NN | | |
| NetPayableVnd | bigint | NN | | `Gross + Subsidy − CashCollected − Deduction` (có thể âm = org phải nộp lại) |
| Status | varchar(15) | NN | | `DRAFT`, `FINAL`, `PAYOUT_SCHEDULED`, `PAID`, `PARTIALLY_PAID` |

`UX (SettlementRunId, OrganizationId)`.  
`CK (NetPayableVnd = GrossRevenueVnd + SubsidyRevenueVnd - CashCollectedVnd - DeductionVnd)`.

### 4.11 `tblApprovalPolicy` — cấu hình bước duyệt (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ApprovalPolicyId | smallint | NN | PK | |
| PolicyCode | varchar(40) | NN | UX | `SETTLEMENT_DUAL_CONTROL` |
| StepNo | smallint | NN | PK | |
| RequiredRoleCode | varchar(50) | NN | | `CLEARING_APPROVER` (bước 1), `REGULATOR_APPROVER` (bước 2) |
| RequiredOrganizationType | varchar(25) | NULL | | `CLEARING_CENTER`, `REGULATOR` |
| IsMandatory | bool | NN | | |

Seed 2 bước bắt buộc theo Agenda: Trung tâm QL&ĐH GT và Sở Xây dựng.

### 4.12 `tblSettlementApproval` — nhật ký duyệt (AC-MIN)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementApprovalId | bigint | NN | PK | |
| SettlementRunId | uuid | NN | FK, IX | |
| StepNo | smallint | NN | | |
| Decision | varchar(10) | NN | | `APPROVED`, `REJECTED` |
| DecidedBy | uuid | NN | FK→tblUserAccount | |
| DecidedAt | timestamptz | NN | | |
| Comment | varchar(500) | NULL | | |

Ràng buộc ứng dụng / trigger:

1. `DecidedBy ≠ SettlementRun.CalculatedBy` (maker ≠ checker).
2. Người duyệt bước N phải có role đúng `ApprovalPolicy`.
3. Không APPROVED bước 2 nếu bước 1 chưa APPROVED trên cùng `RunVersion`.
4. Quyền `SETTLEMENT:APPROVE` là **IsSensitive** → MFA.

### 4.13 `tblPayout` — chi trả (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PayoutId | uuid | NN | PK | |
| PayoutNo | varchar(30) | NN | UX | |
| OperatorStatementId | uuid | NN | FK, IX | |
| OrganizationId | int | NN | FK | |
| BankAccountId | int | NN | FK→tblOrganizationBankAccount | |
| AmountVnd | bigint | NN | | `> 0` chỉ chi khi NetPayable > 0 |
| FundingSource | varchar(20) | NN | | `CLEARING_POOL`, `STATE_TREASURY` (trợ giá) |
| Status | varchar(15) | NN | | `PENDING`, `SUBMITTED`, `SETTLED`, `FAILED`, `CANCELLED` |
| SubmittedAt / SettledAt | timestamptz | NULL | | |
| BankReference | varchar(80) | NULL | | |
| FailureReason | varchar(300) | NULL | | |

Trường hợp `NetPayableVnd < 0`: không tạo payout; tạo chứng từ **thu hồi** (cùng bảng với `Direction` hoặc bảng `tblOperatorReceivable` — giai đoạn 1 dùng `tblSettlementLine` `CASH_OFFSET` + quy trình thủ công ghi nhận nộp quỹ).

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblPassengerTicket | tblPassAllocation | **1 – n** | PassengerTicketId | RESTRICT | Nhiều cửa sổ (dài hạn) |
| tblPassAllocation | tblPassAllocationLine | **1 – n** | PassAllocationId | CASCADE trước duyệt / RESTRICT sau | Chi tiết tuyến |
| tblFreeTicketMonthlyCalc | tblFreeTicketAllocationLine | **1 – n** | | CASCADE/RESTRICT tương tự | |
| tblSettlementRun | tblSettlementLine | **1 – n** | | RESTRICT sau CALCULATED | |
| tblSettlementRun | tblOperatorStatement | **1 – n** | | RESTRICT | 1 org / run |
| tblOperatorStatement | tblSettlementLine | **1 – n** | OperatorStatementId | RESTRICT | Gom dòng |
| tblSettlementRun ↔ bước duyệt | tblSettlementApproval | **1 – n** (+ policy) | | RESTRICT | Không phải n–n thuần |
| tblOperatorStatement | tblPayout | **1 – n** | | RESTRICT | Chi nhiều đợt |
| tblSettlementRun | tblSettlementRun | **1 – n** (self) | AdjustsRunId | RESTRICT | Run điều chỉnh |
| tblPassAllocation → tblSettlementLine | nguồn | **1 – n** | SourcePassAllocationId | RESTRICT | |

**Không có n–n cần bảng nối thêm:** quan hệ Allocation↔Route đã phân rã bằng `tblPassAllocationLine`; Run↔Organization bằng `tblOperatorStatement`.

## 6. Quy trình chạy kỳ (tóm tắt vận hành)

1. **Chốt dữ liệu:** `SOFT_LOCK` ngày D sau grace **[Q9]**; chỉ nhận `tblRideAdjustment`.
2. **Vé lượt ngày D:** gom `Σ FareAmountVnd` theo `(OrganizationId, RouteId)` → line `SINGLE_RIDE` / `PASSENGER_FARE`.
3. **Vé hết hạn / hết cửa sổ:** với mỗi `PassengerTicket` đủ điều kiện → tính `tblPassAllocation` (+ lines).  
   - Chỉ lấy ride `CoverageType = TIME_PASS` và `PassengerTicketId` khớp.  
   - Vé metro **không** đưa ride bus vào mẫu số (lọc theo `CoverageScope`).  
   - `TotalWeightMilli = 0` → `UNALLOCATED_POOL` **[Q5]**.
4. **Cuối tháng:** chạy `tblFreeTicketMonthlyCalc` + allocation lines (`STATE_SUBSIDY`).
5. **Khấu trừ** theo `tblDeductionRule` **[Q4]**; **tiền mặt thu hộ** từ `tblPayment` trong kỳ.
6. Gom `tblOperatorStatement`; hash đầu vào → `PENDING_APPROVAL`.
7. Duyệt bước 1 (Trung tâm) → bước 2 (Sở Xây dựng) → `APPROVED` → tạo `tblPayout`.
8. AI (domain 10) chỉ đọc run ở trạng thái `CALCULATED` để cảnh báo lệch; **không ghi** số tiền.

## 7. Ví dụ kiểm chứng (từ file ACF — vé đa phương thức 300.000đ)

Giả định: 22 ngày × (2 metro 8 km + 2 BRT 6 km); đơn giá QĐ.

| Tuyến | \(a\) | \(b\) | Weight (VND tương đương) |
|---|---|---|---|
| Metro | 44 | 352 km | 44×8.000 + 352×850 = **651.200** |
| BRT (bus) | 44 | 264 km | 44×3.000 + 264×450 = **250.800** |
| Tổng | | | **902.000** |

- Metro: \(300.000 × 651.200 / 902.000 = 216.585{,}366…\) → **216.585** (phần dư lớn nhất có thể +1).
- BRT: phần còn lại → **83.415**.
- Tổng dòng **đúng 300.000**. Unit test bắt buộc cho hàm phân bổ.

## 8. RBAC liên quan

| Permission | Role |
|---|---|
| `SETTLEMENT:RUN` | `CLEARING_OPERATOR` |
| `SETTLEMENT:READ` | Operator accountant (org), Clearing, Regulator, Finance, Auditor |
| `SETTLEMENT:APPROVE` (sensitive) | `CLEARING_APPROVER` (step 1), `REGULATOR_APPROVER` (step 2) |
| `PAYOUT:EXECUTE` (sensitive) | role tài chính Trung tâm (tách khỏi approver nếu có thể) |

`DataScope = OWN_ORGANIZATION` với kế toán nhà vận hành: chỉ thấy `tblOperatorStatement` của org mình.
