# 04 – Quy tắc giá, Sản phẩm vé & Điều chỉnh giá

## 1. Phạm vi

Toàn bộ **tham số giá có hiệu lực theo thời gian**, truy được về căn cứ pháp lý. Tuyệt đối không hard-code số tiền trong code.

### Công thức đã tra cứu trong phương án vé liên thông (Phụ lục I) và cách ánh xạ

| Công thức (nguyên văn nghiệp vụ) | Lưu ở | Ghi chú |
|---|---|---|
| Giá vé lượt = Giá mở cửa + Cự ly × Giá 1 km. Bus: **3.000 + 450/km**. Đường sắt đô thị: **8.000 + 850/km** | `tblFareRule` | Một engine cho cả bus và metro |
| Thanh toán điện tử: cự ly **lên → xuống**. Tiền mặt: cự ly **lên → cuối tuyến**, **làm tròn lên nghìn đồng** | `tblFareRule.DistanceBasis`, `RoundingUnitVnd`, `RoundingMode` | Hai quy tắc khác nhau, không phải hai bộ đơn giá |
| Giá vé ngày/tuần/tháng/dài hạn theo phạm vi và đối tượng ưu tiên | `tblTicketProduct` + `tblTicketPrice` | Giá tháng không tuyến tính (vd 12 tháng ≠ 12 × 1 tháng) |
| ΔG = 0,5·ΔCP + 0,5·ΔTN + ΔML; ΔML = ln(Ltt)/ln(Lg) − 1, nếu ≤ 0 thì lấy 0 | `tblFareAdjustmentRun` | Công cụ mô phỏng/đề xuất; không tự đổi giá |
| Phân bổ DTi, doanh thu vé miễn phí | Domain 08 | |

**Kiểm chứng:** bảng giá ga–ga của QĐ chính là công thức áp vào cự ly ga. Ga 1→Ga 2 tuyến 2A: 8.000 + 850 × 0,7 km = **8.595** ✔; Ga 1→Ga 12: 8.000 + 850 × 12,5 = **18.625** ✔; bus 1 km tiền mặt: 3.450 → làm tròn lên **4.000** ✔. Dùng đúng các ô này làm unit test của engine tính giá.

> **Cảnh báo:** bản QĐ đọc được là dự thảo (chưa có số/ngày). Tất cả dòng giá nạp từ nó phải gắn `tblLegalDocument.DocumentStatus = 'DRAFT'` và chỉ chuyển `ACTIVE` khi có bản chính thức **[Q1]**. Ngoài ra bảng giá trong tài liệu "Mua vé Metro" (vé tháng 280.000 / 140.000) *trùng với bảng bus liên tuyến*, còn QĐ ghi metro vé tháng là 200.000 / 100.000 – chứng tỏ giá phải là dữ liệu có nguồn và hiệu lực, không phải hằng số.

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblLegalDocument ||--o{ tblFareRule : "basis"
  tblLegalDocument ||--o{ tblTicketPrice : "basis"
  tblTransportMode ||--o{ tblFareRule : "1-n"
  tblFareRule ||--o{ tblMetroFareMatrix : "derives"
  tblStop ||--o{ tblMetroFareMatrix : "from"
  tblStop ||--o{ tblMetroFareMatrix : "to"
  tblTicketProduct ||--o{ tblTicketPrice : "1-n"
  tblTransportMode ||--o{ tblNetworkLengthSnapshot : "1-n"
  tblNetworkLengthSnapshot ||--o{ tblFareAdjustmentRun : "base"
  tblNetworkLengthSnapshot ||--o{ tblFareAdjustmentRun : "calc"
  tblLegalDocument ||--o{ tblFareAdjustmentRun : "adopted by"

  tblFareRule {
    int FareRuleId PK
    smallint ModeId FK
    varchar PaymentClass
    int BaseFareVnd
    int PerKmVnd
    daterange ValidDuring
  }
  tblTicketPrice {
    int TicketPriceId PK
    int TicketProductId FK
    varchar RiderClass
    bigint PriceVnd
    daterange ValidDuring
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblLegalDocument`, `tblFareRule`, `tblTicketProduct`, `tblTicketPrice` | R – `int` identity + Code | Rất nhỏ nhưng được **snapshot vào từng chuyến đi/vé** (`FareRuleId`, `TicketPriceId`) – `int` giữ cột đó 4 byte trong bảng hàng trăm triệu dòng. **Không sửa dòng đã dùng**: đổi giá = thêm dòng mới + đóng `ValidDuring` dòng cũ ⇒ ID cũ luôn tái hiện đúng giá cũ |
| `tblMetroFareMatrix` | J – khóa ghép | Bảng cache dẫn xuất; dựng lại hoàn toàn khi đổi `FareRule` |
| `tblNetworkLengthSnapshot` | R | |
| `tblFareAdjustmentRun` | E – UUIDv7 | Chứng từ có luồng trạng thái, tham chiếu từ báo cáo |

## 4. Chi tiết bảng

### 4.1 `tblLegalDocument` — văn bản pháp lý (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| LegalDocumentId | int | NN | PK | |
| DocumentCode | varchar(40) | NN | UX | Mã nội bộ, vd `QD_VE_LIEN_THONG_2025` |
| DocumentNo | varchar(60) | NULL | | Số hiệu chính thức (NULL khi dự thảo) |
| Title | varchar(300) | NN | | |
| IssuingBody | varchar(150) | NN | | |
| SignedDate / EffectiveDate | date | NULL | | |
| DocumentStatus | varchar(12) | NN | | `DRAFT`, `OFFICIAL`, `SUPERSEDED` |
| FileKey | varchar(300) | NULL | | |

Seed gợi ý: phương án vé liên thông (DRAFT), QĐ 3680/QĐ-UBND ngày 16/7/2024 (tiêu chuẩn AFC), NQ 07/2019/NQ-HĐND (ưu tiên/miễn phí), QĐ 5290/QĐ-UBND ngày 9/10/2024 (giá bus hiện hành đến khi AFC triển khai).

### 4.2 `tblFareRule` — quy tắc tính vé lượt (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| FareRuleId | int | NN | PK | |
| FareRuleCode | varchar(40) | NN | UX | `BUS_ELECTRONIC_2025`, `METRO_CASH_2025` |
| ModeId | smallint | NN | FK | |
| PaymentClass | varchar(10) | NN | | `ELECTRONIC`, `CASH` |
| BaseFareVnd | int | NN | | Giá mở cửa |
| PerKmVnd | int | NN | | Giá 1 km |
| DistanceBasis | varchar(20) | NN | | `BOARD_TO_ALIGHT`, `BOARD_TO_TERMINAL` |
| RoundingMode | varchar(10) | NN | | `NONE`, `HALF_UP`, `CEIL` |
| RoundingUnitVnd | int | NN | | 1 (điện tử) / 1000 (tiền mặt) |
| ValidDuring | daterange | NN | | |
| LegalDocumentId | int | NN | FK | |
| Status | varchar(10) | NN | | `DRAFT`, `ACTIVE`, `RETIRED` |

`EX (ModeId =, PaymentClass =, ValidDuring &&) WHERE Status='ACTIVE'`.

**Công thức tính (số nguyên, không float):**

```
fare_milli  = BaseFareVnd * 1000 + DistanceM * PerKmVnd        -- milli-VND
fare_vnd    = round_by(RoundingMode, fare_milli / 1000, RoundingUnitVnd)
```

Ví dụ: `8000*1000 + 700*850 = 8.595.000` → `8.595` VND. Giá điện tử trong bảng QĐ là bội của 5 đồng (không tròn nghìn) nên `RoundingUnitVnd = 1` cho điện tử **[Q6]**.

### 4.3 `tblMetroFareMatrix` — cache giá theo cặp ga (AC-NONE)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| FareRuleId | int | NN | PK, FK | |
| RouteId | int | NN | PK, FK | Cặp ga cùng một tuyến |
| FromStopId | int | NN | PK, FK | |
| ToStopId | int | NN | PK, FK | |
| DistanceM | int | NN | | `ABS(Cum_to − Cum_from)` |
| FareVnd | int | NN | | |
| GeneratedAt | timestamptz | NN | | |

Chỉ phục vụ **hiển thị/bán vé lượt theo cặp ga** (app, quầy) và tra cứu nhanh. Nguồn sự thật vẫn là `tblFareRule` + cự ly. Có test đối chiếu từng ô với Phụ lục III của QĐ.

### 4.4 `tblTicketProduct` — danh mục loại vé (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TicketProductId | int | NN | PK | |
| ProductCode | varchar(40) | NN | UX | `BUS_MONTH_MULTI_1M`, `MULTIMODAL_WEEK` |
| ProductGroup | varchar(12) | NN | | `SINGLE` (vé lượt), `TIME_PASS`, `SUPPLEMENT` (vé bổ sung) |
| CoverageScope | varchar(20) | NN | | `BUS_SINGLE_ROUTE`, `BUS_MULTI_ROUTE`, `METRO`, `MULTIMODAL` |
| DurationUnit | varchar(6) | NULL | | `DAY`, `WEEK`, `MONTH` (NULL với SINGLE) |
| DurationValue | smallint | NULL | | 1 ngày, 1 tuần, 1..12 tháng |
| ValidityDays | smallint | NULL | | Ngày, tuần = 1/7; **tháng = 30 × số tháng** theo QĐ (30 ngày kể từ lần dùng đầu) **[Q]** |
| ActivationPolicy | varchar(12) | NN | | `ON_FIRST_USE` (vé thời gian), `ON_PURCHASE` (vé lượt: hết hạn cuối ngày) |
| RequiresScopeRoute | bool | NN | | `true` với `BUS_SINGLE_ROUTE` |
| RequiresIdentifiedHolder | bool | NN | | `true` với vé thời gian |
| AllowsPriorityPrice | bool | NN | | `true` chỉ với vé tháng/dài hạn |
| AllocationMethod | varchar(25) | NN | | `NONE` (vé lượt), `DIRECT_TO_SCOPE_ROUTE`, `PRORATA_DTI` |
| IsActive | bool | NN | | |

Quy tắc `AllocationMethod` mặc định (theo QĐ mục 3.4):

| Sản phẩm | AllocationMethod |
|---|---|
| Vé lượt | `NONE` – tính thẳng cho tuyến đã đi |
| Vé tháng bus **một tuyến** | `DIRECT_TO_SCOPE_ROUTE` |
| Vé tháng **metro** (1 tháng) | `DIRECT_TO_SCOPE_ROUTE` nếu chỉ một tuyến; `PRORATA_DTI` giữa các tuyến metro nếu vé đi nhiều tuyến **[Q]** |
| Vé ngày, vé tuần (mọi phạm vi) | `PRORATA_DTI` |
| Vé tháng bus **liên tuyến**, vé tháng **đa phương thức** | `PRORATA_DTI` |
| Vé dài hạn 2–12 tháng | `PRORATA_DTI` (QĐ liệt kê vé dài hạn là "vé cần phân bổ"; thời điểm phân bổ **[Q2]**) |

### 4.5 `tblTicketPrice` — giá vé thời gian (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TicketPriceId | int | NN | PK | |
| TicketProductId | int | NN | FK, IX | |
| RiderClass | varchar(10) | NN | | `STANDARD`, `PRIORITY` |
| PriceVnd | bigint | NN | | Đã gồm bảo hiểm và chi phí trung gian thanh toán theo ghi chú QĐ |
| ValidDuring | daterange | NN | | |
| LegalDocumentId | int | NN | FK | |

`EX (TicketProductId =, RiderClass =, ValidDuring &&)`. **Quy tắc tra giá:** tìm `(Product, RiderClass = lớp của hành khách)`; nếu sản phẩm không có dòng `PRIORITY` (ví dụ vé ngày/tuần) thì dùng `STANDARD`.

Ví dụ nạp từ QĐ (VND, vé tháng, phổ thông / ưu tiên):

| Sản phẩm | 1 tháng | 12 tháng |
|---|---|---|
| Bus một tuyến | 140.000 / 70.000 | 1.580.000 / 790.000 |
| Bus liên tuyến | 280.000 / 140.000 | 3.158.000 / 1.580.000 |
| Đường sắt đô thị | 200.000 / 100.000 | 2.255.000 / 1.130.000 |
| Đa phương thức | 500.000 / 250.000 | 5.640.000 / 2.820.000 |
| Vé ngày: bus 30.000, metro 40.000, đa phương thức 50.000 · Vé tuần: bus 120.000, metro 160.000, đa phương thức 200.000 (không có hạng ưu tiên) | | |

### 4.6 `tblNetworkLengthSnapshot` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| NetworkLengthSnapshotId | int | NN | PK | |
| SnapshotYear | smallint | NN | UX (với ModeId) | |
| ModeId | smallint | NN | FK | |
| TotalLengthM | bigint | NN | | |
| ComputedFrom | varchar(15) | NN | | `ROUTE_VARIANTS` (tự tính từ domain 02) / `MANUAL` |

`Lg`, `Ltt` của công thức ΔML = tổng chiều dài **bus + metro** của năm gốc/năm tính.

### 4.7 `tblFareAdjustmentRun` — mô phỏng ΔG (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| FareAdjustmentRunId | uuid | NN | PK | |
| BaseYear / CalcYear | smallint | NN | | |
| BaseOperatingCostVnd / CalcOperatingCostVnd | bigint | NN | | Chi phí vận hành VTHKCC |
| BaseAvgMonthlyIncomeVnd / CalcAvgMonthlyIncomeVnd | bigint | NN | | Thu nhập BQ tháng |
| BaseNetworkSnapshotId / CalcNetworkSnapshotId | int | NN | FK | |
| WeightCp / WeightTn | numeric(4,3) | NN | | 0,500 / 0,500 theo QĐ (lưu để công thức có phiên bản) |
| DeltaCp | numeric(9,6) | NN | | Calc/Base − 1 |
| DeltaTn | numeric(9,6) | NN | | |
| DeltaMlRaw | numeric(9,6) | NN | | `ln(Ltt)/ln(Lg) − 1` |
| DeltaMl | numeric(9,6) | NN | | `GREATEST(DeltaMlRaw, 0)` |
| DeltaG | numeric(9,6) | NN | | `WeightCp·DeltaCp + WeightTn·DeltaTn + DeltaMl` |
| Status | varchar(10) | NN | | `DRAFT`, `SUBMITTED`, `ADOPTED`, `REJECTED` |
| AdoptedLegalDocumentId | int | NULL | FK | Văn bản quyết định điều chỉnh |
| Notes | text | NULL | | |

`CK (DeltaMl >= 0)`, `CK (abs(DeltaG - (WeightCp*DeltaCp + WeightTn*DeltaTn + DeltaMl)) < 0.000001)`. Hệ thống **không tự áp** ΔG: nếu được thông qua thì tạo `tblFareRule`/`tblTicketPrice` mới (ACTIVE) kèm `AdoptedLegalDocumentId`.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE |
|---|---|---|---|---|
| tblLegalDocument | tblFareRule | 1 – n | LegalDocumentId | RESTRICT |
| tblLegalDocument | tblTicketPrice | 1 – n | LegalDocumentId | RESTRICT |
| tblLegalDocument | tblFareAdjustmentRun | 1 – n (tùy chọn) | AdoptedLegalDocumentId | RESTRICT |
| tblTransportMode | tblFareRule | 1 – n | ModeId | RESTRICT |
| tblFareRule | tblMetroFareMatrix | 1 – n | FareRuleId | CASCADE (cache) |
| tblStop | tblMetroFareMatrix | 1 – n ×2 | FromStopId, ToStopId | RESTRICT |
| tblTicketProduct | tblTicketPrice | 1 – n | TicketProductId | RESTRICT |
| tblTransportMode | tblNetworkLengthSnapshot | 1 – n | ModeId | RESTRICT |
| tblNetworkLengthSnapshot | tblFareAdjustmentRun | 1 – n ×2 | BaseNetworkSnapshotId, CalcNetworkSnapshotId | RESTRICT |

(Không có n–n trong domain; "sản phẩm ↔ đối tượng ưu tiên" được biểu diễn bằng `RiderClass`, ánh xạ từ `tblEntitlementType.EntitlementClass` ở domain 03.)

## 6. Quy tắc nghiệp vụ

1. **Bất biến theo hiệu lực:** dòng giá đã được tham chiếu không được `UPDATE` giá trị; chỉ đóng `ValidDuring` và tạo dòng mới.
2. **Giai đoạn chuyển tiếp:** QĐ nêu QĐ 5290/2024 áp dụng giá bus cũ đến khi AFC triển khai, giá liên thông chỉ áp dụng sau đó → dùng `ValidDuring`/`Status` để chạy song song hai chế độ, không cần nhánh code.
3. Không dùng bảng ga–ga làm nguồn tính tiền ở tầng chuyến đi; tầng chuyến đi luôn gọi engine công thức (giá bus tính theo km lẻ nên không thể liệt kê hết).
