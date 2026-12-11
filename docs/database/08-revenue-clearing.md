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
  tblOperatorStatement ||--o{ tblStatementEvidence : "1-n evidence"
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
  tblStatementEvidence {
    bigint StatementEvidenceId PK
    uuid OperatorStatementId FK
    smallint RunVersion
    varchar StorageKey UK
    char Sha256
    uuid UploadedBy FK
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

Từ UNI-64 (V20) trigger khóa sớm hơn: số của sao kê và dòng kỳ không đổi ngay từ lúc ghi, số của run không đổi trong lúc chờ duyệt, dòng kỳ không xóa, kỳ chờ duyệt không nhận thêm hay mất sao kê, dòng kỳ. Chi tiết và câu trả lời ở §9 (Q13, Q14, Q18, Q19).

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

**Ai ghi `Status = INCLUDED_IN_SETTLEMENT` và `SettlementRunId` [Q81, trả lời 30/10/2026]:** kỳ của Kiên gọi hàm đánh dấu của giao diện `PassAllocation`. Tuấn Anh, chủ bảng, viết phần thật của hàm đó. Kỳ chỉ đọc phân bổ chưa thuộc kỳ nào, hoặc đã thuộc chính kỳ đó khi tính lại version mới. Phân bổ vẫn thuộc cùng kỳ qua các version.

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

> **Mục đích:** Đây là "chứng từ gốc" đại diện cho một lần chạy bù trừ doanh thu trọn vẹn — gắn với một khoảng thời gian cụ thể (một ngày hoặc một tháng), gom toàn bộ doanh thu vé lượt, kết quả phân bổ vé thời gian và quy đổi vé miễn phí thành các con số tổng (tổng doanh thu, tổng khấu trừ, tổng phải trả ròng...). Nó phục vụ như "đầu mối" xuyên suốt toàn bộ vòng đời bù trừ: từ tính toán (`DRAFT` → `CALCULATED`), trình duyệt 2 cấp (`PENDING_APPROVAL` → `APPROVED`), đến chi trả (`PAYOUT_IN_PROGRESS` → `CLOSED`); nếu phát hiện sai sót sau khi đã duyệt thì không sửa trực tiếp mà phải tạo một run mới loại `ADJUSTMENT` trỏ về run cũ. Nhân viên trung tâm bù trừ (`CLEARING_OPERATOR`, vai trò "maker") khởi tạo và tính toán run này; sau đó các cấp phê duyệt (Trung tâm QL&ĐH GT, Sở Giao thông Vận tải) và bộ phận chi trả sẽ tiếp tục xử lý trên cùng bản ghi.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementRunId | uuid | NN | PK | |
| RunNo | varchar(30) | NN | UX | `CLR-20261004-001`. Ngày là `PeriodStart` dạng `yyyyMMdd`, rồi số thứ tự 3 chữ số. Kỳ tháng 10/2026: `CLR-20261001-001` **[Q85]** |
| RunType | varchar(15) | NN | | `REGULAR`, `ADJUSTMENT`. P0 chỉ tạo `REGULAR` **[Q88]** |
| PeriodType | varchar(10) | NN | | `DAILY`, `MONTHLY`. P0 chỉ tạo `MONTHLY`, được tạo kỳ tháng hiện tại **[Q86]** |
| PeriodStart / PeriodEnd | date | NN | | |
| RunVersion | smallint | NN | | Tăng khi tính lại trước duyệt |
| AdjustsRunId | uuid | NULL | FK self | Run điều chỉnh. P0 luôn NULL **[Q88]** |
| Status | varchar(20) | NN | | `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED` **[Q96]**, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED`, `VOID` |
| InputDataHash | char(64) | NN | | Hash tập RideId/AllocationId đầu vào — chống sửa thầm. SHA-256 (hex) của các `PassAllocationId` và `RideId` vé lượt mà kỳ nhận, sắp xếp tăng dần **[Q82]**. Tính lại và so lúc trình duyệt và trước mỗi lượt duyệt; lệch thì không trình, không ghi lượt duyệt **[Q95]** |
| FormulaVersion | varchar(20) | NN | | |
| TotalGrossRevenueVnd | bigint | NN | | |
| TotalCashCollectedVnd | bigint | NN | | P0 luôn 0 **[Q11]** |
| TotalDeductionVnd | bigint | NN | | |
| TotalNetPayableVnd | bigint | NN | | |
| TotalSubsidyVnd | bigint | NN | | Phần nhà nước trợ giá (vé FREE) |
| CalculatedBy | uuid | NN | FK→tblUserAccount | Maker — `CLEARING_OPERATOR` |
| CalculatedAt | timestamptz | NULL | | |
| Notes | text | NULL | | |

Máy trạng thái:

```
DRAFT → CALCULATED → PENDING_APPROVAL → LEVEL_1_APPROVED → APPROVED → PAYOUT_IN_PROGRESS → CLOSED
          │   ↑              │                  │
          │   │              └──────┬───────────┘
          │   └── DRAFT ← REJECTED ←┘  (một lượt từ chối; tính lại, RunVersion + 1)
          └─ có sao kê DISPUTED: đứng ở CALCULATED, không trình được, chờ tính lại (RunVersion + 1)
```

Thay đổi 30/10/2026 (UNI-55): thêm `LEVEL_1_APPROVED` **[Q96]**; sao kê `DISPUTED` không còn đưa run về `DRAFT` **[Q98]**; không có `FINALIZED`, `APPROVED` đã khóa số **[Q97]**. `PAYOUT_IN_PROGRESS` và `CLOSED` thuộc chi trả, ngoài P0.

`CALCULATED → PENDING_APPROVAL` chỉ khi mọi `tblOperatorStatement` của run có `RunVersion` = run và `Status = CONFIRMED` **[Q16]**, và `InputDataHash` không đổi **[Q95]**.

`PENDING_APPROVAL → LEVEL_1_APPROVED` khi mọi dòng `tblApprovalPolicy` cấp 1 phải áp dụng đã có lượt `APPROVED` ở `RunVersion` hiện tại. `LEVEL_1_APPROVED → APPROVED` khi mọi dòng cấp 2 phải áp dụng đã có lượt `APPROVED`, thứ tự nào cũng được **[Q93, Q100c]**.

**Bị người duyệt từ chối [Q84, trả lời 30/10/2026]:** run lưu `REJECTED`. Người lập phải tính lại: `RunVersion` tăng, run đi `REJECTED → DRAFT → CALCULATED`, bộ sao kê mới ở `DRAFT` chờ kế toán xác nhận lại, rồi duyệt lại từ bước 1. Không trình lại cùng version, vì lượt duyệt bước 1 cũ sẽ vẫn được tính.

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
| RevenueClass | varchar(25) | NN | | `SINGLE_RIDE`, `PASS_DIRECT`, `PASS_PRORATA`, `FREE_IMPUTED`, `RING1_SUBSIDY`, `ADJUSTMENT`, `DEDUCTION`, `CASH_OFFSET` |
| FundingSource | varchar(20) | NN | | `PASSENGER_FARE`, `STATE_SUBSIDY`, `OPERATOR_CASH_KEPT` |
| Direction | char(2) | NN | | `CR` (org được hưởng), `DR` (trừ / nợ) |
| AmountVnd | bigint | NN | | `> 0` |
| SourcePassAllocationId | uuid | NULL | | |
| SourceFreeCalcId | uuid | NULL | | |
| SourceRing1CalcId | uuid | NULL | FK | Bản tính trợ giá Vành đai 1 sinh dòng `RING1_SUBSIDY` (UNI-99, V59) |
| SourceRideBusinessDate | date | NULL | | Với `SINGLE_RIDE` có thể gom theo ngày+tuyến. P0: mỗi (tổ chức, tuyến, ngày vận hành) một dòng `SINGLE_RIDE`, cột này bắt buộc có **[Q83]** |
| DeductionRuleId | int | NULL | FK | |
| Description | varchar(300) | NULL | | |

Index: `(SettlementRunId, RunVersion, OrganizationId, RevenueClass)`. Dòng chỉ thêm, không sửa, không xóa. Version cũ được giữ để đối chiếu.

P0 sinh `SINGLE_RIDE` và `PASS_PRORATA`. Từ UNI-99 (V59) kỳ tháng còn sinh `FREE_IMPUTED` và `RING1_SUBSIDY`, cả hai có `FundingSource = STATE_SUBSIDY` và đúng một nguồn (`SourceFreeCalcId` hoặc `SourceRing1CalcId`). Không sinh `CASH_OFFSET` **[Q11]**. `DEDUCTION`, `ADJUSTMENT`, `PASS_DIRECT` để trên giấy.

### 4.10 `tblOperatorStatement` — sao kê nhà vận hành (AC-FULL)

> **Mục đích:** Đây là bản "sao kê tổng hợp" cho một nhà vận hành trong một kỳ bù trừ cụ thể — gộp tất cả các dòng chi tiết (`tblSettlementLine`) của tổ chức đó lại thành các con số dễ hiểu: tổng doanh thu, tổng trợ giá, tiền mặt đã thu hộ, khoản bị khấu trừ, và cuối cùng là số tiền thực phải trả ròng (có thể âm nếu org phải nộp lại tiền). Nó phục vụ trực tiếp cho hai bước sau trong quy trình: trình duyệt 2 cấp và tạo lệnh chi trả — là "con số mà nhà vận hành nhìn vào" để biết mình được/phải trả bao nhiêu. Hệ thống tự động tạo và tính ra bảng này khi gom xong các dòng chi tiết của một kỳ; kế toán của từng nhà vận hành chỉ được xem sao kê của chính tổ chức mình (`DataScope = OWN_ORGANIZATION`).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| OperatorStatementId | uuid | NN | PK | |
| SettlementRunId | uuid | NN | FK | |
| RunVersion | smallint | NN | | Version của run sinh ra sao kê này **[Q16]** |
| OrganizationId | int | NN | FK | |
| StatementNo | varchar(60) | NN | UX | Mỗi version một số: `<RunNo>-<OrganizationCode>-V<RunVersion>`, ví dụ `CLR-20261001-001-TRANSERCO-V1` **[Q85]**. Nới từ `varchar(30)` ở UNI-64 (Q4): từ version 11 của Transerco số đã dài 31 ký tự |
| GrossRevenueVnd | bigint | NN | | Σ line CR loại doanh thu |
| SubsidyRevenueVnd | bigint | NN | | Phần `STATE_SUBSIDY` |
| CashCollectedVnd | bigint | NN | | Tiền mặt org đã thu hộ (từ domain 06). P0 luôn 0 **[Q11]** |
| DeductionVnd | bigint | NN | | |
| NetPayableVnd | bigint | NN | | `Gross + Subsidy − CashCollected − Deduction` (có thể âm = org phải nộp lại) |
| Status | varchar(20) | NN | | `DRAFT`, `CONFIRMED`, `AUTO_CONFIRMED` (UNI-73), `DISPUTED`, `SUPERSEDED`, `FINAL`, `PAYOUT_SCHEDULED`, `PAID`, `PARTIALLY_PAID` |
| ConfirmedBy | uuid | NULL | FK→tblUserAccount | Kế toán nhà vận hành xác nhận hoặc từ chối **[Q16]** |
| ConfirmedAt | timestamptz | NULL | | |
| ConfirmComment | varchar(500) | NULL | | Bắt buộc khi `DISPUTED` |

`UX (SettlementRunId, OrganizationId, RunVersion)`. Mỗi tổ chức có `IsSettlementParty = true` có một sao kê trong mỗi version, kể cả khi mọi số bằng 0 **[Q87]**.  
`CK (Status NOT IN ('CONFIRMED','DISPUTED') OR (ConfirmedBy IS NOT NULL AND ConfirmedAt IS NOT NULL))`.  
`CK (Status <> 'DISPUTED' OR ConfirmComment IS NOT NULL)`.

**Xác nhận của nhà vận hành [Q16, trả lời 17/10/2026]:** sau khi run `CALCULATED`, kế toán của từng tổ chức (`STATEMENT:CONFIRM`, `OWN_ORGANIZATION`) xác nhận (`CONFIRMED`) hoặc từ chối kèm lý do và ít nhất 1 tệp (`DISPUTED`). Quá 5 ngày không trả lời thì hệ thống tự xác nhận (`AUTO_CONFIRMED`, `ConfirmedBy` là `SYSTEM`; UNI-73) sao kê của version hiện tại. Khi từ chối có thể đính kèm bằng chứng (`tblStatementEvidence`, §4.14) **[Q94]**. Một sao kê `DISPUTED` giữ run ở `CALCULATED`, không trình được, đến khi người lập tính lại **[Q98, thay ý "run về `DRAFT`"]**. Tính lại thì `RunVersion` tăng, hệ thống tạo bộ sao kê và dòng kỳ mới ở `DRAFT`. Mọi sao kê của version cũ chuyển `SUPERSEDED` và giữ nguyên số tiền, người, thời điểm, lý do. Trigger cấm sửa số và cấm xóa sao kê hay dòng kỳ có `RunVersion` nhỏ hơn của run. Run `APPROVED` thì sao kê của version hiện tại sang `FINAL`.

**Sản lượng trên sao kê [Q18, trả lời 17/10/2026]:** màn hình sao kê hiện theo tuyến và phương thức Σ `BoardingsCount` (aᵢ) và Σ `TotalDistanceM` (bᵢ, hiện km) của các `tblPassAllocationLine` mà run nhận. Đọc lúc xem, không thêm cột.  
`CK (NetPayableVnd = GrossRevenueVnd + SubsidyRevenueVnd - CashCollectedVnd - DeductionVnd)`.

### 4.11 `tblApprovalPolicy` — cấu hình bước duyệt (AC-FULL, P0 từ 30/10/2026 **[Q100]**)

> **Mục đích:** Bảng này định nghĩa trước "quy trình duyệt" bắt buộc cho việc bù trừ doanh thu — cần bao nhiêu bước, mỗi bước ai (vai trò/loại tổ chức nào) có quyền duyệt, bước nào là bắt buộc. Nó phục vụ nguyên tắc kiểm soát kép (dual-control) trong tài chính: đảm bảo một kỳ bù trừ không thể tự động chi tiền mà phải qua ít nhất 2 cấp phê duyệt độc lập (theo đề án hiện tại là Trung tâm Quản lý & Điều hành giao thông rồi đến Sở Giao thông Vận tải). Đây là bảng cấu hình tĩnh, ít thay đổi — do quản trị hệ thống/nghiệp vụ thiết lập khi triển khai, và được `tblSettlementApproval` tham chiếu để kiểm tra mỗi quyết định duyệt có đúng người, đúng bước hay không.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ApprovalPolicyId | smallint | NN | PK | |
| PolicyCode | varchar(40) | NN | UX (cùng `StepNo`, `RequiredRoleCode`) | `SETTLEMENT_DUAL_CONTROL` |
| StepNo | smallint | NN | | Cấp duyệt: 1 hoặc 2 |
| RequiredRoleCode | varchar(50) | NN | | `CLEARING_APPROVER` (cấp 1), `REGULATOR_APPROVER` (cấp 2), `FINANCE_APPROVER` (cấp 2) **[Q93]** |
| RequiredOrganizationType | varchar(25) | NULL | | `CLEARING_CENTER`, `REGULATOR`, `FINANCE_AUTHORITY` |
| IsMandatory | bool | NN | | |
| AppliesWhen | varchar(20) | NN | | `ALWAYS`, `HAS_SUBSIDY` (chỉ khi `TotalSubsidyVnd > 0`) **[Q100a]** |

`UX (PolicyCode, StepNo, RequiredRoleCode)` **[Q100a]**. `CK (AppliesWhen IN ('ALWAYS', 'HAS_SUBSIDY'))`. `UX (ApprovalPolicyId, StepNo)` làm đích cho khóa ngoại ghép của `tblSettlementApproval` (UNI-64 Q8a). Bảng có 5 cột AC-FULL (`CreatedAt`, `CreatedBy`, `UpdatedAt`, `UpdatedBy`, `RowVersion`, UNI-64 Q6a). Migration: V20.

Seed 3 dòng trong migration **[Q93e, Q100d]**:

| PolicyCode | StepNo | RequiredRoleCode | RequiredOrganizationType | IsMandatory | AppliesWhen |
|---|---|---|---|---|---|
| `SETTLEMENT_DUAL_CONTROL` | 1 | `CLEARING_APPROVER` | `CLEARING_CENTER` | true | `ALWAYS` |
| `SETTLEMENT_DUAL_CONTROL` | 2 | `REGULATOR_APPROVER` | `REGULATOR` | true | `ALWAYS` |
| `SETTLEMENT_DUAL_CONTROL` | 2 | `FINANCE_APPROVER` | `FINANCE_AUTHORITY` | true | `HAS_SUBSIDY` |

**P0 [Q13 đổi bằng Q100, 30/10/2026]:** service đọc bảng này để biết ai phải duyệt một kỳ. Bảng chỉ sửa bằng migration hoặc seed, không có màn quản trị **[Q100d]**. Điều kiện `HAS_SUBSIDY` được tính trong code; bảng chỉ chọn trong các điều kiện code đã có. P0 không tính trợ giá (UP-CLR-18), nên demo chỉ dùng hai dòng `ALWAYS`.

### 4.12 `tblSettlementApproval` — nhật ký duyệt (AC-MIN)

> **Mục đích:** Bảng này ghi lại lịch sử từng quyết định duyệt hoặc từ chối đối với một kỳ bù trừ, theo đúng từng bước quy định ở `tblApprovalPolicy` (ai duyệt, duyệt lúc nào, đồng ý hay từ chối, ghi chú gì). Nó phục vụ cho yêu cầu minh bạch và chống gian lận trong bước "duyệt 2 cấp": người tính toán (maker) không được tự duyệt, bước sau chỉ được duyệt khi bước trước đã được duyệt, và nếu bị từ chối thì kỳ bù trừ quay lại trạng thái nháp để tính lại. Người thực hiện là các cấp phê duyệt được phân quyền (`CLEARING_APPROVER`, `REGULATOR_APPROVER`), thao tác này đòi hỏi xác thực nhiều lớp (MFA) do mức độ nhạy cảm cao.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SettlementApprovalId | bigint | NN | PK | |
| SettlementRunId | uuid | NN | FK, IX | |
| ApprovalPolicyId | smallint | NN | FK→tblApprovalPolicy, IX | Dòng cấu hình mà lượt này đáp ứng **[Q100b]** |
| StepNo | smallint | NN | | Bằng `StepNo` của dòng cấu hình |
| RunVersion | smallint | NN | | `RunVersion` của run lúc quyết định |
| Decision | varchar(10) | NN | | `APPROVED`, `REJECTED` |
| DecidedBy | uuid | NN | FK→tblUserAccount | |
| DecidedAt | timestamptz | NN | | |
| Comment | varchar(500) | NULL | | Bắt buộc khi `Decision = 'REJECTED'` **[Q84]** |

`CK (Decision <> 'REJECTED' OR Comment IS NOT NULL)` **[Q84]**.
`UX (SettlementRunId, RunVersion, ApprovalPolicyId) WHERE Decision = 'APPROVED'`: mỗi dòng cấu hình có tối đa một lượt duyệt trên một version **[Q100b]**.
`FK (ApprovalPolicyId, StepNo) → tblApprovalPolicy (ApprovalPolicyId, StepNo)`: `StepNo` của lượt duyệt luôn bằng của dòng cấu hình, kiểm ở DB (UNI-64 Q8a, V20).

Ràng buộc ứng dụng / trigger:

1. `DecidedBy ≠ SettlementRun.CalculatedBy` (maker ≠ checker).
2. Người duyệt phải có `RequiredRoleCode` và thuộc tổ chức loại `RequiredOrganizationType` của dòng `ApprovalPolicyId`; dòng đó phải áp dụng cho kỳ (`AppliesWhen`) **[Q100c]**.
3. Không ghi lượt cấp 2 khi kỳ chưa `LEVEL_1_APPROVED` trên cùng `RunVersion` **[Q96]**.
4. Quyền `SETTLEMENT:APPROVE` là **IsSensitive** → MFA (P0 chưa ép MFA).
5. Mọi `DecidedBy` trong cùng `RunVersion` khác nhau **[Q100c]**.
6. Chỉ lượt có `RunVersion` = `SettlementRun.RunVersion` mới được tính.
7. Trước khi ghi, tính lại `InputDataHash`; lệch thì không ghi **[Q95]**, và hệ thống tự chuyển run sang `REJECTED` với lý do "dữ liệu đầu vào đã đổi" **[Q101]**.
8. Lượt duyệt chỉ thêm: không sửa, không xóa (trigger `TRG_tblSettlementApproval_AppendOnly`, UNI-64 Q16). Các luật khóa kỳ, sao kê, dòng kỳ bằng trigger ghi ở §9 (UNI-64).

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

### 4.14 `tblStatementEvidence` — bằng chứng đính kèm khi từ chối sao kê (AC-MIN, P0 từ 30/10/2026 **[Q94]**)

> **Mục đích:** Khi kế toán nhà vận hành từ chối sao kê (`DISPUTED`), họ có thể gửi kèm tệp làm bằng chứng, ví dụ bảng đối soát nội bộ hay ảnh chụp chứng từ, để người lập kỳ biết sai ở đâu. Bảng theo mẫu `tblEntitlementEvidence` (domain 03 §4.6): tệp thật không lưu trong CSDL, bảng chỉ giữ khóa lưu trữ và mã băm để chống sửa.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| StatementEvidenceId | bigint | NN | PK | |
| OperatorStatementId | uuid | NULL | FK→tblOperatorStatement, IX | Sao kê của một version cụ thể. NULL khi là tệp của người duyệt (V26) |
| SettlementRunId | uuid | NULL | FK→tblSettlementRun, IX | Kỳ của tệp người duyệt. Đúng một trong `OperatorStatementId` và `SettlementRunId` có giá trị (V26, UNI-73) |
| SettlementApprovalId | bigint | NULL | FK→tblSettlementApproval, IX | Lượt duyệt hoặc từ chối mà tệp thuộc về. NULL khi tệp còn chờ quyết định (V26, UNI-73) |
| RunVersion | smallint | NN | | Bằng `RunVersion` của sao kê |
| FileName | varchar(255) | NN | | Tên tệp người dùng tải lên |
| ContentType | varchar(100) | NN | | `application/pdf`, `image/png`, `image/jpeg`, `text/csv`, `application/vnd.ms-excel` (csv), DOCX, XLSX (V26, UNI-73) |
| SizeBytes | bigint | NN | | `> 0`, không quá giới hạn trong `.env` |
| StorageKey | varchar(300) | NN | UX | Khóa của tệp trong chỗ lưu trữ, không phải đường dẫn tuyệt đối |
| Sha256 | char(64) | NN | | Chống chỉnh sửa |
| UploadedBy | uuid | NN | FK→tblUserAccount | Kế toán của tổ chức sở hữu sao kê |
| UploadedAt | timestamptz | NN | | |
| CreatedAt | timestamptz | NN | | `default now()`, cột AC-MIN (UNI-64 Q6b) |

`CK (SizeBytes > 0)`. `CK (ContentType IN ('application/pdf', 'image/png', 'image/jpeg'))` (UNI-64 Q7, V20). Tên loại của `.docx` dài 71 ký tự, vượt `varchar(50)`, nên DB từ chối bằng lỗi độ dài trước khi tới CHECK; task bằng chứng kiểm loại tệp ở service trước khi ghi.

Luật **[Q94c–f, sửa 04/11/2026 bằng UNI-73 Q105, Q106, UP-CLR-33]**: tệp chung cho sao kê và lượt duyệt của người duyệt (`SettlementRunId`, `SettlementApprovalId`); loại tệp PDF, DOCX, XLSX, CSV, PNG, JPG; từ chối bắt buộc ít nhất 1 tệp; xác nhận, duyệt tùy chọn. Mục 1 và 2 dưới đây là luật cũ của sao kê:

1. Chỉ nhận PDF, PNG, JPG. Tối đa 5 MB mỗi tệp, 5 tệp mỗi sao kê. Các giới hạn đọc từ `.env`.
2. Đính kèm là tùy chọn. Chỉ tải lên được khi sao kê đang `DRAFT` và người tải là kế toán của tổ chức đó, trước khi gửi quyết định từ chối.
3. Sau khi sao kê thành `DISPUTED`: không xóa, không thay tệp. Tệp giữ nguyên khi sao kê chuyển `SUPERSEDED` (như UP-CLR-20).
4. Người có `SETTLEMENT:READ` đúng phạm vi tổ chức xem và tải được.
5. Tệp lưu trên kho đối tượng Supabase Storage, bucket và thông tin cấu hình đọc từ `.env`. Code đi qua interface `EvidenceStorage` (cập nhật 01/11/2026) **[Q94b]**.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblPassengerTicket | tblPassAllocation | **1 – n** | PassengerTicketId | RESTRICT | Nhiều cửa sổ (dài hạn) |
| tblPassAllocation | tblPassAllocationLine | **1 – n** | PassAllocationId | CASCADE trước duyệt / RESTRICT sau | Chi tiết tuyến |
| tblFreeTicketMonthlyCalc | tblFreeTicketAllocationLine | **1 – n** | | CASCADE/RESTRICT tương tự | |
| tblSettlementRun | tblSettlementLine | **1 – n** | | RESTRICT | Dòng kỳ không xóa ở mọi trạng thái (trigger V20, UNI-64 Q18) |
| tblSettlementRun | tblOperatorStatement | **1 – n** | | RESTRICT | 1 org / run |
| tblOperatorStatement | tblSettlementLine | **1 – n** | OperatorStatementId | RESTRICT | Gom dòng |
| tblSettlementRun ↔ bước duyệt | tblSettlementApproval | **1 – n** (+ policy) | | RESTRICT | Không phải n–n thuần |
| tblApprovalPolicy | tblSettlementApproval | **1 – n** | ApprovalPolicyId | RESTRICT | Lượt duyệt đáp ứng dòng cấu hình nào **[Q100b]** |
| tblOperatorStatement | tblStatementEvidence | **1 – n** | OperatorStatementId | RESTRICT | Tối đa 5 tệp mỗi sao kê **[Q94]** |
| tblOperatorStatement | tblPayout | **1 – n** | | RESTRICT | Chi nhiều đợt |
| tblSettlementRun | tblSettlementRun | **1 – n** (self) | AdjustsRunId | RESTRICT | Run điều chỉnh |
| tblPassAllocation → tblSettlementLine | nguồn | **1 – n** | SourcePassAllocationId | RESTRICT | |

**Không có n–n cần bảng nối thêm:** quan hệ Allocation↔Route đã phân rã bằng `tblPassAllocationLine`; Run↔Organization bằng `tblOperatorStatement`.

## 6. Quy trình chạy kỳ (tóm tắt vận hành)

1. **Chốt dữ liệu:** `SOFT_LOCK` ngày D sau grace **[Q9]**; chỉ nhận `tblRideAdjustment`.
2. **Vé lượt ngày D:** gom `Σ FareAmountVnd` theo `(OrganizationId, RouteId)` → line `SINGLE_RIDE` / `PASSENGER_FARE`. P0 lấy qua `RideQuery` của Bảo, một dòng mỗi (tổ chức, tuyến, ngày) **[Q83]**.
3. **Hết cửa sổ tháng:** với mỗi `PassengerTicket` có cửa sổ kết thúc trong kỳ → tính `tblPassAllocation` (+ lines) theo §4.3 **[Q14]**.  
   - Chỉ lấy ride `CoverageType = TIME_PASS` và `PassengerTicketId` khớp.  
   - Vé metro **không** đưa ride bus vào mẫu số (lọc theo `CoverageScope`).  
   - `TotalWeightMilli = 0` → `UNALLOCATED_POOL` **[Q5]**.
4. **Cuối tháng:** chạy `tblFreeTicketMonthlyCalc` + allocation lines (`STATE_SUBSIDY`).
5. **Khấu trừ** theo `tblDeductionRule` **[Q4]**; **tiền mặt thu hộ** từ `tblPayment` trong kỳ. P0 bỏ cả hai bước: khấu trừ để giấy, tiền mặt bằng 0 **[Q11]**.
6. Gom `tblOperatorStatement`; hash đầu vào → `CALCULATED`.
6b. Kế toán từng nhà vận hành xác nhận sao kê, hoặc từ chối kèm lý do và có thể kèm tệp **[Q94]**. Đủ `CONFIRMED` và `InputDataHash` không đổi → người lập trình duyệt → `PENDING_APPROVAL` **[Q95]**. Có `DISPUTED` → run đứng ở `CALCULATED` đến khi tính lại **[Q16, Q98]**.
7. Duyệt cấp 1 (Trung tâm) → `LEVEL_1_APPROVED` → cấp 2 (Sở Giao thông Vận tải; thêm Sở Tài chính nếu kỳ có trợ giá, thứ tự nào cũng được) → `APPROVED` **[Q93, Q96, Q100]** → tạo `tblPayout` (ngoài P0).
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
| `SETTLEMENT:READ` | Operator accountant (org), Clearing, Regulator, Finance (`FINANCE_VIEWER`, `FINANCE_APPROVER`), Auditor |
| `STATEMENT:CONFIRM` | `OPERATOR_ACCOUNTANT` (org) **[Q16]**, kèm tải tệp bằng chứng **[Q94]** |
| `SETTLEMENT:APPROVE` (sensitive) | `CLEARING_APPROVER` (cấp 1), `REGULATOR_APPROVER` (cấp 2), `FINANCE_APPROVER` (cấp 2, khi kỳ có trợ giá) **[Q93]**. Cấp nào lấy từ `tblApprovalPolicy` **[Q100]** |
| `PAYOUT:EXECUTE` (sensitive) | role tài chính Trung tâm (tách khỏi approver nếu có thể) |

`DataScope = OWN_ORGANIZATION` với kế toán nhà vận hành: chỉ thấy `tblOperatorStatement` của org mình.

## 9. Nhật ký thay đổi thiết kế

Không bảng hay cột nào bị xóa hoặc đổi tên. Các dòng dưới đây ghi phần thiết kế được giữ nhưng P0 không dùng, các bảng, cột, ràng buộc và trạng thái được thêm. Người quyết định: Kiên (chủ module Chia & Duyệt).

| Ngày | Jira | Bảng.cột | Thay đổi | Lý do (lời người quyết định) | Lựa chọn | Lựa chọn bị bỏ |
|---|---|---|---|---|---|---|
| 30/10/2026 | UNI-55 | `tblSettlementLine.RevenueClass = 'CASH_OFFSET'`, `tblOperatorStatement.CashCollectedVnd`, `tblSettlementRun.TotalCashCollectedVnd` | Không sinh dòng `CASH_OFFSET`. Hai cột tiền mặt luôn bằng 0. Bù trừ không đọc tiền mặt từ `SalesQuery` | Q11: "Bỏ không làm dòng tiền mặt" | (B) giữ cột và giá trị CHECK, không dùng | (A) làm dòng tiền mặt; (D) bỏ cột. Hệ quả: sao kê không trừ tiền mặt nhà vận hành đã giữ |
| 30/10/2026 | UNI-55 | `tblApprovalPolicy` (cả bảng) | Lúc đầu: không làm, hai bước viết cứng (Q13: "duyệt"). **Đổi cùng ngày:** đưa vào P0, service đọc bảng | Q100: "duyệt B" | Thêm bảng vào P0 | Viết cứng trong service |
| 30/10/2026 | UNI-55 | `tblApprovalPolicy.AppliesWhen` (cột mới), khóa của bảng | Thêm `AppliesWhen` (`ALWAYS`, `HAS_SUBSIDY`). Khóa sửa từ "`PolicyCode` UX, `StepNo` PK" (mâu thuẫn: một quy trình nhiều dòng) thành PK `ApprovalPolicyId` và UX `(PolicyCode, StepNo, RequiredRoleCode)`. Seed thêm dòng `FINANCE_APPROVER` cấp 2 | Q100a "duyệt", Q93 | Thêm cột, sửa khóa | Giữ thiết kế cũ (không biểu diễn được hai người duyệt cùng cấp và điều kiện trợ giá) |
| 30/10/2026 | UNI-55 | `tblSettlementApproval.ApprovalPolicyId` (cột mới) | FK sang `tblApprovalPolicy`, UX một lượt `APPROVED` mỗi dòng cấu hình mỗi version | Q100b "duyệt" | Thêm cột | Phân biệt hai Sở bằng `StepNo` 2 và 3 |
| 30/10/2026 | UNI-55 | `tblSettlementRun.Status` | Thêm giá trị `LEVEL_1_APPROVED`. Không thêm `FINALIZED` | Q96 "A", Q97 "duyệt A" | Thêm giá trị CHECK | Suy cấp từ `tblSettlementApproval`; thêm `FINALIZED` |
| 30/10/2026 | UNI-55 | `tblStatementEvidence` (bảng mới) | Bằng chứng đính kèm khi nhà vận hành từ chối sao kê, §4.14 | Q94 "chọn B", Q94a "duyệt A" | Bảng mới ở P0 | Chỉ ghi lý do bằng chữ; cột trên `tblOperatorStatement` |
| 30/10/2026 | UNI-55 | `tblSettlementRun.Status` khi có sao kê `DISPUTED` | Run giữ `CALCULATED` thay vì về `DRAFT` (không đổi schema, đổi hành vi của Q16) | Q98 "duyệt" | Giữ `CALCULATED` | Về `DRAFT`; thêm trạng thái `DISPUTED` cho run |
| 30/10/2026 | UNI-55 | `tblSettlementApproval.Comment` | Thêm `CK (Decision <> 'REJECTED' OR Comment IS NOT NULL)` | Q84: "Q84 duyệt đề xuất" (từ chối phải ghi lý do, để người lập biết sửa gì) | Thêm ràng buộc | Để `Comment` tùy chọn |
| 30/10/2026 | UNI-55 | `tblSettlementRun.RunType = 'ADJUSTMENT'`, `tblSettlementRun.AdjustsRunId` | P0 không tạo kỳ điều chỉnh. `AdjustsRunId` luôn NULL. Vẫn chặn sửa số sau duyệt (UP-CLR-08) | Q88: "duyệt" | (B) giữ cột, không dùng | Làm nút tạo kỳ điều chỉnh. Hệ quả: sai sót sau duyệt chưa sửa được trong hệ thống |
| 31/10/2026 | UNI-64 | `tblOperatorStatement.StatementNo` | Kiểu `varchar(30)` → `varchar(60)`. Không đổi tên, không đổi mẫu số | Q4: "Nới thành varchar(60) và ghi vào nhật ký thay đổi thiết kế 08 §9". Mẫu `<RunNo>-<OrganizationCode>-V<RunVersion>` dài 31 ký tự từ version 11 của Transerco; `OrganizationCode` dài tới 30 | (A) nới cột | (B) giữ `varchar(30)`, lỗi khi tính lại quá 10 lần; (C) đổi mẫu số Q85 |
| 31/10/2026 | UNI-64 | `tblApprovalPolicy` (5 cột audit, `UX (ApprovalPolicyId, StepNo)`), `tblSettlementApproval` (khóa ngoại ghép), `tblStatementEvidence.CreatedAt` và hai CK, index `IX_tblSettlementLine_Run` | Thêm cột audit theo AC-FULL/AC-MIN; `StepNo` của lượt duyệt kiểm bằng khóa ngoại ghép; CK kích thước và loại tệp; index dòng kỳ thay bằng `(SettlementRunId, RunVersion, OrganizationId, RevenueClass)` theo §4.9 | Q6 "tblApprovalPolicy thêm đủ 5 cột AC-FULL. tblStatementEvidence thêm CreatedAt"; Q7; Q8 "(a) Kiểm ở DB bằng khóa ngoại ghép. (b) Có" | Thêm cột, ràng buộc; thay index (không bỏ cột) | Để service kiểm `StepNo`; giữ index V11 |
| 31/10/2026 | UNI-64 | Trigger `TRG_tblSettlementRun_Lock`, `TRG_tblOperatorStatement_Lock`, `TRG_tblSettlementLine_Lock`, `TRG_tblSettlementApproval_AppendOnly` | Mọi trạng thái: sao kê, dòng kỳ không đổi `SettlementRunId`, `RunVersion`; kỳ không giảm `RunVersion`; số tiền của sao kê và dòng kỳ không đổi sau khi ghi (sao kê chỉ đổi trạng thái và cột xác nhận, dòng kỳ chỉ gán `OperatorStatementId` một lần); lượt duyệt chỉ thêm. Kỳ đang chờ duyệt (`PENDING_APPROVAL`, `LEVEL_1_APPROVED`): chỉ đổi `Status`, `Notes`, cột audit; không chèn, không xóa sao kê và dòng kỳ (Q18). Dòng kỳ không xóa ở mọi trạng thái (Q18). Kỳ từ `APPROVED`: như trên, không xóa, không chèn sao kê, dòng kỳ mới, `Status` chỉ đi tiếp; sao kê chỉ `CONFIRMED → FINAL → PAYOUT_SCHEDULED → PAID/PARTIALLY_PAID`. Version cũ: sao kê chỉ chuyển `SUPERSEDED`, dòng kỳ không sửa, không xóa; không chèn khác version hiện tại. Dòng kỳ chỉ gán vào sao kê cùng kỳ, version, tổ chức | Q2, Q2b–c "Duyệt", Q3, Q12 "chon A", Q13–Q16 "Duyệt đề xuất", Q18 "Duyệt Q18: C", Q19 "A" | Khóa bằng trigger | Để service tự giữ; khóa số chỉ từ `APPROVED` (Q14 A) |
| 04/11/2026 | UNI-73 | `tblOperatorStatement.Status` | Thêm giá trị `AUTO_CONFIRMED`; CHECK `ConfirmedBy`/`ConfirmedAt` gồm giá trị mới; trigger cho `AUTO_CONFIRMED → FINAL` (V26) | Q103: "Đồng ý". Sao kê để quá 5 ngày thì hệ thống tự xác nhận (quy trình QT §13.1 mục 1 phương án C) | Thêm giá trị, giữ cột | Không có hạn (kỳ treo vô hạn); chỉ hiện đồng hồ |
| 04/11/2026 | UNI-73 | `tblStatementEvidence` | `OperatorStatementId` cho phép NULL; thêm `SettlementRunId`, `SettlementApprovalId`; CHECK đúng một chủ; `ContentType` `varchar(50)` → `varchar(100)`; thêm DOCX, XLSX, CSV; trigger khóa tệp đã gắn lượt duyệt (V26). Không đổi tên bảng | Q105: "Dùng chung chỗ lưu tệp ... tối ưu cho cả 2"; Q106: "Đồng ý" | Dùng chung một bảng (phương án C của Q4) | Bảng mới riêng cho người duyệt |
| 04/11/2026 | UNI-73 | `tblOrganization`, `tblRole`, `tblStaff`, `tblUserAccount`, `tblMfaFactor` (dữ liệu seed) | Mã tổ chức `SXD` → `SGTVT`; tên "Sở Giao thông Vận tải thành phố Hà Nội"; mô tả vai trò `REGULATOR_APPROVER`; mã nhân viên `SGTVT-00n`; email `sgtvt.*` (V26, `StaffSeeder`). Không đổi cấu trúc bảng | Q102: "Đổi ở tất cả các tài liệu liên quan + tài khoản được seed trong server" | Đổi cả mã và tài khoản (phương án B của Q1) | Chỉ đổi tên hiển thị; giữ nguyên |
| 17/11/2026 | UNI-90 | `tblPassAllocation.PricePaidVnd` (cách tính một cửa sổ), nguồn `tblConcessionRefundLine` (số tiền và ngày hiệu lực của từng lần hoàn) | Phần tháng của vé có khoản hoàn = giá chia theo ngày − phần hoàn của tháng đó; phần hoàn của tháng = tổng các lần hoàn, mỗi lần chia theo số ngày từ ngày hiệu lực của chính lần đó trở đi, số dư lớn nhất, hòa thì tháng sớm hơn. Tháng đã phân bổ trước ngày duyệt không đổi. Công thức DTi giữ nguyên | Khách mua vé tháng giá `STANDARD` rồi mới được duyệt miễn giảm được hoàn chênh lệch (SPECS UNI-90 4c). `PassAllocationServiceImpl` chia lại giá vé theo ngày cho mọi tháng ở mỗi lần chạy, nên trừ chung vào giá vé sẽ chia cả phần hoàn vào tháng đã chốt (ví dụ vượt 12.000đ) | Nhà vận hành chia trên số tiền khách thực trả (Hướng 2); phần ngân sách bù chênh lệch ngoài vé, "designed, not built" (NQ 07/2019 Điều 2 khoản 3, Điều 7 khoản 4) | Trừ chung vào `PricePaidVnd` (vượt chi, bỏ); Hướng 1: nhà nước bù để nhà xe giữ phần chia tính theo giá `STANDARD` (cần luồng trợ giá chưa có nguồn, bỏ); dòng điều chỉnh âm cho tháng đã chia (P0 chưa sinh `ADJUSTMENT`, "designed, not built") |
| 09/12/2026 | UNI-99 | `tblFreeTicketMonthlyCalc` (+`TotalDistanceFreeM`, `TotalDistanceMonthPassM`, `MonthPassPersonsCount`), `tblFreeTicketAllocationLine`, `tblRing1SubsidyCalc`, `tblRing1SubsidyLine` (V59) | Bốn bảng vào P0 và được ghi dữ liệu. Hai bảng Vành đai 1 là bảng mới. Mỗi tháng chỉ một bản tính chưa `VOID` | Q2, Q3 (b), Q13: người vận hành duyệt 09/12/2026 | Thêm bảng, thêm cột | Dùng chung bảng một nhóm miễn; không lưu đầu vào |
| 09/12/2026 | UNI-99 | `tblSettlementLine.RevenueClass`, `SourceRing1CalcId`, `SourceFreeCalcId` | Thêm giá trị `RING1_SUBSIDY`, cột `SourceRing1CalcId` (FK), FK cho `SourceFreeCalcId`, hai CHECK nguồn và nguồn tiền. Không xóa, không đổi tên cột | Q3b, Q11 | Thêm giá trị, cột, ràng buộc | Gộp Vành đai 1 vào `FREE_IMPUTED` |
| 08/12/2026 | UNI-90 (mở lại) | `tblPassAllocation.PricePaidVnd` (cách tính một cửa sổ) | Quay về chia `PricePaidVnd` theo ngày cho từng tháng, không trừ phần hoàn: dòng hoàn (`tblConcessionRefundLine`) đã bỏ ở V56 | Luồng hoàn chênh lệch bị bỏ (xem `06-ticket-sales.md`, dòng 08/12/2026). Số khóa vẫn giữ: vé 300.000 VND, trọng số metro 651.200 và bus 250.800 cho 216.585 + 83.415 = 300.000 | Bỏ bước trừ phần hoàn; không đổi cột | Giữ bước trừ với dữ liệu rỗng (mã chết, bỏ) |
