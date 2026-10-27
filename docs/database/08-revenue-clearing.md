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
              = Σ (Base*1000 + DistanceM*PerKm) của từng ride hợp lệ trên tuyến i
                (P0: không lưu cột FareWeightMilli trên tblRide — tính lúc phân bổ từ DistanceM + FareWeightRate)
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

> **Mục đích:** Bảng này quy định "lịch" cho từng kỳ bù trừ (theo ngày hoặc theo tháng) — kỳ nào bắt đầu/kết thúc khi nào, và các mốc thời gian khóa dữ liệu (`SoftLockAt`, `HardLockAt`) để sau đó không ai được sửa dữ liệu chuyến đi/vé của kỳ đó nữa. Nó phục vụ bước đầu tiên của quy trình: "chốt dữ liệu" trước khi tính phân bổ doanh thu, đảm bảo số liệu đầu vào ổn định và có thể kiểm toán lại. Hệ thống (job tự động) tạo và cập nhật trạng thái các dòng này theo lịch vận hành; nhân viên trung tâm bù trừ (`CLEARING_OPERATOR`) chỉ tham chiếu để biết kỳ nào đang mở, đang khóa mềm hay đã đóng.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ClearingCalendarId | int | NN | PK | |
| PeriodType | varchar(10) | NN | | `DAILY`, `MONTHLY` |
| PeriodStart / PeriodEnd | date | NN | | End inclusive |
| SoftLockAt / HardLockAt | timestamptz | NULL | | |
| Status | varchar(12) | NN | | `SCHEDULED`, `OPEN`, `SOFT_LOCKED`, `CLOSED` |

`UX (PeriodType, PeriodStart)`.

### 4.2 `tblDeductionRule` — khấu trừ trước khi chia **[Q4]** (AC-FULL)

> **Mục đích:** Bảng này lưu danh mục các khoản phải trừ ra khỏi doanh thu trước khi chia tiền cho nhà vận hành, ví dụ phí bảo hiểm hành khách hay phí trung gian thanh toán, cùng cách tính (phần trăm, cố định theo vé, hay số tiền cố định) và thời gian áp dụng. Nó phục vụ bước "khấu trừ" trong quy trình bù trừ: khi gom sao kê (`tblOperatorStatement`), hệ thống tra các quy tắc đang hiệu lực để trừ đúng, đủ trước khi ra số tiền thực trả. Bộ phận tài chính/pháp chế là người cấu hình (thường gắn với văn bản pháp lý — `LegalDocumentId`), còn hệ thống tính toán bù trừ sẽ tự động áp dụng khi chạy kỳ.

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

> **Mục đích:** Mỗi dòng của bảng này đại diện cho kết quả tính toán "số tiền của một vé thời gian (vé tháng/tuần/ngày) sẽ được chia như thế nào cho các tuyến mà hành khách đã thực sự đi", vì khách trả tiền một lần nhưng có thể dùng vé đi nhiều tuyến/nhiều phương thức khác nhau trong suốt thời hạn vé. Nó là bước lõi của công thức DTi: tổng giá vé (`PricePaidVnd`) được giữ nguyên, còn "trọng số" (`TotalWeightMilli`, tính từ số lượt lên xe và quãng đường trên từng tuyến) quyết định tỷ lệ chia — kết quả chi tiết theo từng tuyến nằm ở `tblPassAllocationLine` liên kết. Hệ thống tự động tính bảng này khi vé hết hạn hoặc hết cửa sổ sử dụng (cuối ngày/cuối tháng), sau đó dữ liệu được đưa vào một kỳ `tblSettlementRun` để tổng hợp sao kê và chi trả cho nhà vận hành.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassAllocationId | uuid | NN | PK | |
| PassengerTicketId | uuid | NN | FK, IX | |
| WindowStart / WindowEnd | date | NN | | Phần thời hạn vé nằm trong một tháng dương lịch **[Q14]** |
| IsProvisional | bool | NN | | Luật Q14 không tạm tính: luôn `false` |
| PricePaidVnd | bigint | NN | | Phần giá của cửa sổ, chia theo số ngày hiệu lực **[Q14]** |
| TotalWeightMilli | bigint | NN | | Σ Weight các tuyến; 0 = không đi |
| FormulaVersion | varchar(20) | NN | | `DTI_QD3316_2025_v1` |
| AllocationBucket | varchar(20) | NN | | `ROUTE_PRORATA`, `DIRECT_SCOPE_ROUTE`, `UNALLOCATED_POOL` **[Q5]** |
| Status | varchar(12) | NN | | `CALCULATING`, `CALCULATED`, `INCLUDED_IN_SETTLEMENT`, `VOID` |
| CalculatedAt | timestamptz | NULL | | |
| SettlementRunId | uuid | NULL | FK | Kỳ đã nhận |

`UX (PassengerTicketId, WindowStart, WindowEnd) WHERE Status <> 'VOID'`.

**Cửa sổ theo tháng [Q14, trả lời 17/10/2026]:** vé thời gian có một cửa sổ cho mỗi tháng dương lịch mà thời hạn vé chạm tới. Ngày hiệu lực thứ k là ngày kích hoạt + (k − 1), k = 1..`ValidityDays`.

1. Phần giá tháng m = `PricePaid × số ngày hiệu lực trong tháng m / ValidityDays`, làm tròn như §4.4, bằng nhau thì theo `WindowStart`. Tổng các phần = `PricePaid`.
2. DTi của cửa sổ chỉ dùng ride có `BusinessDate` trong cửa sổ. Cửa sổ cuối kéo đến ngày của `ValidTo` (domain 06 §4.4).
3. Ví dụ: vé tháng 500.000đ kích hoạt 15/10. Tháng 10 có 17 ngày → 283.333,33. Tháng 11 có 13 ngày → 216.666,67. Phần dư 1đ cho tháng 11 → **283.333 + 216.667 = 500.000**.
4. Kỳ tháng m nhận cửa sổ có `WindowEnd` trong tháng m. Cửa sổ không có ride → `UNALLOCATED_POOL` **[Q5]**.

### 4.4 `tblPassAllocationLine` — phân rã 1–n theo tuyến (AC-MIN)

> **Mục đích:** Đây là phần "chi tiết" của một `tblPassAllocation` — mỗi dòng cho biết trong tổng số tiền của một vé thời gian, tuyến nào (của nhà vận hành nào, phương thức nào) được chia bao nhiêu tiền, dựa trên số lần lên xe và tổng quãng đường hành khách đã đi trên tuyến đó. Nó phục vụ trực tiếp cho công thức DTi và là căn cứ để sau này tổng hợp doanh thu theo từng nhà vận hành/tuyến trong `tblSettlementLine`. Hệ thống tự sinh các dòng này ngay khi tính `tblPassAllocation`, và phải đảm bảo tổng tiền các dòng cộng lại đúng bằng giá vé đã trả (có áp dụng quy tắc làm tròn phần dư lớn nhất để không bị lệch vài đồng).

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

> **Mục đích:** Vé miễn phí (cho đối tượng ưu tiên) không thu tiền, nhưng nhà vận hành vẫn phải được bù đắp chi phí chở khách — bảng này tính ra "mỗi thẻ miễn phí trong tháng tương đương bao nhiêu tiền doanh thu" dựa trên quãng đường trung bình của nhóm dùng vé miễn phí so với nhóm mua vé tháng ưu tiên, nhân với giá vé tháng ưu tiên trung bình. Nó phục vụ bước "quy đổi doanh thu vé miễn phí" trong quy trình bù trừ — biến một chính sách an sinh xã hội thành một khoản tiền trợ giá cụ thể (`TotalImputedRevenueVnd`) để sau đó chia cho các tuyến (`tblFreeTicketAllocationLine`) và đưa vào sao kê. Hệ thống chạy tính toán này vào cuối mỗi tháng, dựa trên số liệu chuyến đi thực tế của các thẻ miễn phí, trước khi gộp vào kỳ bù trừ.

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

> **Mục đích:** Bảng này là bước tiếp theo của `tblFreeTicketMonthlyCalc` — sau khi đã biết tổng số tiền trợ giá tương đương của vé miễn phí trong tháng, cần chia số tiền đó về từng tuyến cụ thể (tuyến nào chở nhiều lượt khách miễn phí hơn thì được chia nhiều hơn), dùng cùng cách tính trọng số như công thức DTi. Nó phục vụ cho việc nhà vận hành nhận được khoản trợ giá đúng theo tuyến mình khai thác, nguồn tiền ở đây là `STATE_SUBSIDY` (ngân sách nhà nước) chứ không phải tiền hành khách trả. Hệ thống tự tính các dòng này cùng lúc với `tblFreeTicketMonthlyCalc` vào cuối tháng, trước khi đưa vào kỳ bù trừ.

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

> **Mục đích:** Có những vé thời gian mà hành khách mua nhưng không dùng để lên xe lần nào trong suốt thời hạn hiệu lực (trọng số phân bổ bằng 0) — tiền đã thu nhưng không biết chia cho tuyến/nhà vận hành nào, nên được giữ tạm ở "quỹ chờ" này thay vì mất đi hoặc chia sai. Nó phục vụ việc minh bạch hoá dòng tiền trong trường hợp ngoại lệ của phân bổ doanh thu, chờ quyết định chính sách (xử lý: trả lại, ghi nhận vào kỳ bù trừ sau, hay xóa sổ). Hệ thống tự động đẩy khoản tiền vào đây khi phát hiện `tblPassAllocation` có `TotalWeightMilli = 0`; bộ phận nghiệp vụ/chính sách (trung tâm bù trừ, cơ quan quản lý) là người quyết định trạng thái cuối cùng (`RELEASED_TO_SETTLEMENT` hay `WRITTEN_OFF`).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PoolId | uuid | NN | PK | |
| PeriodMonth | date | NN | | |
| SourcePassAllocationId | uuid | NN | FK | |
| AmountVnd | bigint | NN | | |
| Status | varchar(15) | NN | | `HELD`, `RELEASED_TO_SETTLEMENT`, `WRITTEN_OFF` |
| ResolutionNote | varchar(300) | NULL | | |

### 4.8 `tblSettlementRun` — kỳ bù trừ (AC-FULL)

> **Mục đích:** Đây là "chứng từ gốc" đại diện cho một lần chạy bù trừ doanh thu trọn vẹn — gắn với một khoảng thời gian cụ thể (một ngày hoặc một tháng), gom toàn bộ doanh thu vé lượt, kết quả phân bổ vé thời gian và quy đổi vé miễn phí thành các con số tổng (tổng doanh thu, tổng khấu trừ, tổng phải trả ròng...). Nó phục vụ như "đầu mối" xuyên suốt toàn bộ vòng đời bù trừ: từ tính toán (`DRAFT` → `CALCULATED`), trình duyệt 2 cấp (`PENDING_APPROVAL` → `APPROVED`), đến chi trả (`PAYOUT_IN_PROGRESS` → `CLOSED`); nếu phát hiện sai sót sau khi đã duyệt thì không sửa trực tiếp mà phải tạo một run mới loại `ADJUSTMENT` trỏ về run cũ. Nhân viên trung tâm bù trừ (`CLEARING_OPERATOR`, vai trò "maker") khởi tạo và tính toán run này; sau đó các cấp phê duyệt (Trung tâm QL&ĐH GT, Sở Xây dựng) và bộ phận chi trả sẽ tiếp tục xử lý trên cùng bản ghi.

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
          │   ↑            ↓
          │   └ DRAFT ← REJECTED
          └─ có sao kê DISPUTED → DRAFT (recalc, RunVersion + 1)
```

`CALCULATED → PENDING_APPROVAL` chỉ khi mọi `tblOperatorStatement` của run có `RunVersion` = run và `Status = CONFIRMED` **[Q16]**.

`UX (PeriodType, PeriodStart) WHERE RunType = 'REGULAR' AND Status <> 'VOID'`: mỗi kỳ chỉ có một run thường. Sửa sai sau duyệt dùng run `ADJUSTMENT`.

### 4.9 `tblSettlementLine` — chi tiết doanh thu theo org/tuyến/loại (AC-MIN)

> **Mục đích:** Bảng này là lớp "sổ cái chi tiết" của một kỳ bù trừ — mỗi dòng ghi một khoản tiền cụ thể (doanh thu vé lượt, phần vé thời gian được phân bổ, trợ giá vé miễn phí, khoản khấu trừ, hay tiền mặt đã thu hộ...) gắn với một tổ chức, một tuyến (hoặc cấp tổ chức nói chung) và đánh dấu rõ là tiền "được cộng" (`CR`) hay "bị trừ/nợ" (`DR`). Nó phục vụ bước tổng hợp trong quy trình bù trừ: từ các nguồn khác nhau (phân bổ vé thời gian, quy đổi vé miễn phí, quy tắc khấu trừ, tiền mặt thu hộ) gom lại thành các dòng đồng nhất để sau đó cộng dồn ra sao kê theo từng nhà vận hành. Hệ thống tự sinh các dòng này khi chạy một `tblSettlementRun`, dựa trên dữ liệu từ `tblPassAllocation`, `tblFreeTicketMonthlyCalc`, `tblDeductionRule` và dữ liệu thanh toán.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementLineId | bigint | NN | PK | |
| SettlementRunId | uuid | NN | FK, IX | |
| RunVersion | smallint | NN | | Version của run sinh ra dòng này **[Q16]** |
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

Index: `(SettlementRunId, RunVersion, OrganizationId, RevenueClass)`. Dòng chỉ thêm, không sửa, không xóa. Version cũ được giữ để đối chiếu.

### 4.10 `tblOperatorStatement` — sao kê nhà vận hành (AC-FULL)

> **Mục đích:** Đây là bản "sao kê tổng hợp" cho một nhà vận hành trong một kỳ bù trừ cụ thể — gộp tất cả các dòng chi tiết (`tblSettlementLine`) của tổ chức đó lại thành các con số dễ hiểu: tổng doanh thu, tổng trợ giá, tiền mặt đã thu hộ, khoản bị khấu trừ, và cuối cùng là số tiền thực phải trả ròng (có thể âm nếu org phải nộp lại tiền). Nó phục vụ trực tiếp cho hai bước sau trong quy trình: trình duyệt 2 cấp và tạo lệnh chi trả — là "con số mà nhà vận hành nhìn vào" để biết mình được/phải trả bao nhiêu. Hệ thống tự động tạo và tính ra bảng này khi gom xong các dòng chi tiết của một kỳ; kế toán của từng nhà vận hành chỉ được xem sao kê của chính tổ chức mình (`DataScope = OWN_ORGANIZATION`).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| OperatorStatementId | uuid | NN | PK | |
| SettlementRunId | uuid | NN | FK | |
| RunVersion | smallint | NN | | Version của run sinh ra sao kê này **[Q16]** |
| OrganizationId | int | NN | FK | |
| StatementNo | varchar(30) | NN | UX | Mỗi version một số |
| GrossRevenueVnd | bigint | NN | | Σ line CR loại doanh thu |
| SubsidyRevenueVnd | bigint | NN | | Phần `STATE_SUBSIDY` |
| CashCollectedVnd | bigint | NN | | Tiền mặt org đã thu hộ (từ domain 06) |
| DeductionVnd | bigint | NN | | |
| NetPayableVnd | bigint | NN | | `Gross + Subsidy − CashCollected − Deduction` (có thể âm = org phải nộp lại) |
| Status | varchar(20) | NN | | `DRAFT`, `CONFIRMED`, `DISPUTED`, `SUPERSEDED`, `FINAL`, `PAYOUT_SCHEDULED`, `PAID`, `PARTIALLY_PAID` |
| ConfirmedBy | uuid | NULL | FK→tblUserAccount | Kế toán nhà vận hành xác nhận hoặc từ chối **[Q16]** |
| ConfirmedAt | timestamptz | NULL | | |
| ConfirmComment | varchar(500) | NULL | | Bắt buộc khi `DISPUTED` |

`UX (SettlementRunId, OrganizationId, RunVersion)`.  
`CK (Status NOT IN ('CONFIRMED','DISPUTED') OR (ConfirmedBy IS NOT NULL AND ConfirmedAt IS NOT NULL))`.  
`CK (Status <> 'DISPUTED' OR ConfirmComment IS NOT NULL)`.

**Xác nhận của nhà vận hành [Q16, trả lời 17/10/2026]:** sau khi run `CALCULATED`, kế toán của từng tổ chức (`STATEMENT:CONFIRM`, `OWN_ORGANIZATION`) xác nhận (`CONFIRMED`) hoặc từ chối kèm lý do (`DISPUTED`) sao kê của version hiện tại. Một sao kê `DISPUTED` đưa run về `DRAFT`. Tính lại thì `RunVersion` tăng, hệ thống tạo bộ sao kê và dòng kỳ mới ở `DRAFT`. Mọi sao kê của version cũ chuyển `SUPERSEDED` và giữ nguyên số tiền, người, thời điểm, lý do. Trigger cấm sửa số và cấm xóa sao kê hay dòng kỳ có `RunVersion` nhỏ hơn của run. Run `APPROVED` thì sao kê của version hiện tại sang `FINAL`.

**Sản lượng trên sao kê [Q18, trả lời 17/10/2026]:** màn hình sao kê hiện theo tuyến và phương thức Σ `BoardingsCount` (aᵢ) và Σ `TotalDistanceM` (bᵢ, hiện km) của các `tblPassAllocationLine` mà run nhận. Đọc lúc xem, không thêm cột.  
`CK (NetPayableVnd = GrossRevenueVnd + SubsidyRevenueVnd - CashCollectedVnd - DeductionVnd)`.

### 4.11 `tblApprovalPolicy` — cấu hình bước duyệt (AC-FULL)

> **Mục đích:** Bảng này định nghĩa trước "quy trình duyệt" bắt buộc cho việc bù trừ doanh thu — cần bao nhiêu bước, mỗi bước ai (vai trò/loại tổ chức nào) có quyền duyệt, bước nào là bắt buộc. Nó phục vụ nguyên tắc kiểm soát kép (dual-control) trong tài chính: đảm bảo một kỳ bù trừ không thể tự động chi tiền mà phải qua ít nhất 2 cấp phê duyệt độc lập (theo đề án hiện tại là Trung tâm Quản lý & Điều hành giao thông rồi đến Sở Xây dựng). Đây là bảng cấu hình tĩnh, ít thay đổi — do quản trị hệ thống/nghiệp vụ thiết lập khi triển khai, và được `tblSettlementApproval` tham chiếu để kiểm tra mỗi quyết định duyệt có đúng người, đúng bước hay không.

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

> **Mục đích:** Bảng này ghi lại lịch sử từng quyết định duyệt hoặc từ chối đối với một kỳ bù trừ, theo đúng từng bước quy định ở `tblApprovalPolicy` (ai duyệt, duyệt lúc nào, đồng ý hay từ chối, ghi chú gì). Nó phục vụ cho yêu cầu minh bạch và chống gian lận trong bước "duyệt 2 cấp": người tính toán (maker) không được tự duyệt, bước sau chỉ được duyệt khi bước trước đã được duyệt, và nếu bị từ chối thì kỳ bù trừ quay lại trạng thái nháp để tính lại. Người thực hiện là các cấp phê duyệt được phân quyền (`CLEARING_APPROVER`, `REGULATOR_APPROVER`), thao tác này đòi hỏi xác thực nhiều lớp (MFA) do mức độ nhạy cảm cao.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementApprovalId | bigint | NN | PK | |
| SettlementRunId | uuid | NN | FK, IX | |
| StepNo | smallint | NN | | |
| RunVersion | smallint | NN | | `RunVersion` của run lúc quyết định |
| Decision | varchar(10) | NN | | `APPROVED`, `REJECTED` |
| DecidedBy | uuid | NN | FK→tblUserAccount | |
| DecidedAt | timestamptz | NN | | |
| Comment | varchar(500) | NULL | | |

Ràng buộc ứng dụng / trigger:

1. `DecidedBy ≠ SettlementRun.CalculatedBy` (maker ≠ checker).
2. Người duyệt bước N phải có role đúng `ApprovalPolicy`.
3. Không APPROVED bước 2 nếu bước 1 chưa APPROVED trên cùng `RunVersion`.
4. Quyền `SETTLEMENT:APPROVE` là **IsSensitive** → MFA (P0 chưa ép MFA).
5. `DecidedBy` bước 2 ≠ `DecidedBy` bước 1 trên cùng `RunVersion`: hai người khác nhau.
6. Chỉ bước có `RunVersion` = `SettlementRun.RunVersion` mới được tính.

### 4.13 `tblPayout` — chi trả (AC-FULL)

> **Mục đích:** Đây là bước cuối cùng của toàn bộ chu trình bù trừ — lệnh chi trả tiền thực tế cho nhà vận hành vào tài khoản ngân hàng đã đăng ký, chỉ được tạo sau khi sao kê (`tblOperatorStatement`) của kỳ đó đã được duyệt đủ 2 cấp và số tiền phải trả ròng dương. Nó phục vụ việc theo dõi tiến độ chi trả thực tế (đã gửi lệnh, ngân hàng đã xử lý, thất bại...) tách biệt với việc "tính toán số tiền phải trả", để kế toán/tài chính có thể đối soát với ngân hàng. Bộ phận tài chính của Trung tâm (lý tưởng là tách biệt với người phê duyệt) là người thực hiện thao tác này sau khi `tblOperatorStatement` chuyển trạng thái `FINAL`.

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
3. **Hết cửa sổ tháng:** với mỗi `PassengerTicket` có cửa sổ kết thúc trong kỳ → tính `tblPassAllocation` (+ lines) theo §4.3 **[Q14]**.  
   - Chỉ lấy ride `CoverageType = TIME_PASS` và `PassengerTicketId` khớp.  
   - Vé metro **không** đưa ride bus vào mẫu số (lọc theo `CoverageScope`).  
   - `TotalWeightMilli = 0` → `UNALLOCATED_POOL` **[Q5]**.
4. **Cuối tháng:** chạy `tblFreeTicketMonthlyCalc` + allocation lines (`STATE_SUBSIDY`).
5. **Khấu trừ** theo `tblDeductionRule` **[Q4]**; **tiền mặt thu hộ** từ `tblPayment` trong kỳ.
6. Gom `tblOperatorStatement`; hash đầu vào → `CALCULATED`.
6b. Kế toán từng nhà vận hành xác nhận sao kê. Đủ `CONFIRMED` → người lập trình duyệt → `PENDING_APPROVAL`. Có `DISPUTED` → `DRAFT` **[Q16]**.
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

Ví dụ thứ hai (Q17, vé tháng 500.000đ, một cửa sổ):

| Tuyến | \(a\) | \(b\) | WeightMilli |
|---|---|---|---|
| Buýt | 20 | 50.000 m | 20×3.000×1000 + 50.000×450 = **82.500.000** |
| Metro | 10 | 40.000 m | 10×8.000×1000 + 40.000×850 = **114.000.000** |

- Buýt: 500.000 × 82,5 / 196,5 = 209.923,66 → floor 209.923. Metro: 290.076,34 → floor 290.076. Dư 1đ cho buýt (phần lẻ ,66 > ,34).
- **209.924 + 290.076 = 500.000.** Không dùng 209.900 / 290.100, vì hai số đó ra từ tỷ lệ phần trăm đã làm tròn.

## 8. RBAC liên quan

| Permission | Role |
|---|---|
| `SETTLEMENT:RUN` | `CLEARING_OPERATOR` |
| `SETTLEMENT:READ` | Operator accountant (org), Clearing, Regulator, Finance, Auditor |
| `STATEMENT:CONFIRM` | `OPERATOR_ACCOUNTANT` (org) **[Q16]** |
| `SETTLEMENT:APPROVE` (sensitive) | `CLEARING_APPROVER` (step 1), `REGULATOR_APPROVER` (step 2) |
| `PAYOUT:EXECUTE` (sensitive) | role tài chính Trung tâm (tách khỏi approver nếu có thể) |

`DataScope = OWN_ORGANIZATION` với kế toán nhà vận hành: chỉ thấy `tblOperatorStatement` của org mình.
