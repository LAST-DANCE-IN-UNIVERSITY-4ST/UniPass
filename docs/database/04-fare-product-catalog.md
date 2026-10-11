# 04 – Quy tắc giá, Sản phẩm vé & Điều chỉnh giá

## 1. Phạm vi

Toàn bộ **tham số giá có hiệu lực theo thời gian**, truy được về căn cứ pháp lý. Tuyệt đối không hard-code số tiền trong code.

### Công thức đã tra cứu trong phương án vé liên thông (Phụ lục I) và cách ánh xạ

| Công thức (nguyên văn nghiệp vụ) | Lưu ở | Ghi chú |
|---|---|---|
| Giá vé lượt = Giá mở cửa + Cự ly × Giá 1 km. Bus: **3.000 + 450/km**. Đường sắt đô thị: **8.000 + 850/km** | `tblFareRule` | Một engine cho cả bus và metro |
| Thanh toán điện tử: cự ly **lên → xuống**. Tiền mặt: cự ly **lên → cuối tuyến**, **làm tròn lên nghìn đồng** | `tblFareRule.DistanceBasis`, `RoundingUnitVnd`, `RoundingMode` | Hai quy tắc khác nhau, không phải hai bộ đơn giá |
| Giá vé ngày/tuần/tháng/dài hạn theo phạm vi và đối tượng ưu tiên | `tblTicketProduct` + `tblTicketPrice` | Giá tháng không tuyến tính (vd 12 tháng ≠ 12 × 1 tháng) |
| ΔG = 0,5·ΔCP + 0,5·ΔTN + ΔML; QĐ viết ΔML = (ln(Ltt)/ln(Lg) − 1) × 100%, nếu ≤ 0 thì lấy 0 | `tblFareAdjustmentRun` | Công cụ mô phỏng/đề xuất; không tự đổi giá. Ba số hạng đang lưu cùng dạng tỷ lệ, chưa nhân 100 |
| Phân bổ DTi, doanh thu vé miễn phí | Domain 08 | |

**Kiểm chứng:** bảng giá ga–ga của QĐ chính là công thức áp vào cự ly ga. Ga 1→Ga 2 tuyến 2A: 8.000 + 850 × 0,7 km = **8.595** ✔; Ga 1→Ga 12: 8.000 + 850 × 12,5 = **18.625** ✔; bus 1 km tiền mặt: 3.450 → làm tròn lên **4.000** ✔. Dùng đúng các ô này làm unit test của engine tính giá.

> **Căn cứ giá:** QĐ 3316/QĐ-UBND ngày 27/06/2025 đã ký. QĐ 3553/QĐ-UBND ngày 30/06/2025 thay bảng vé tháng và vé dài hạn đường sắt đô thị: vé 01 tháng từ 200.000 / 100.000 thành **280.000 / 140.000** (phổ thông / ưu tiên). Bảng đầy đủ, ma trận ga và giai đoạn hiệu lực nằm ở [can-cu-qd-3316.md](can-cu-qd-3316.md). Dòng giá gắn `tblLegalDocument` trạng thái `OFFICIAL`. Vé dài hạn chép đúng ô trong bảng, vì một số mốc không đúng một nửa giá phổ thông.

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

> **Mục đích:** Bảng này lưu danh mục các văn bản pháp lý (quyết định UBND, nghị quyết HĐND, dự thảo phương án giá...) làm căn cứ cho mọi mức giá và quy tắc tính vé trong hệ thống. Nó phục vụ việc truy vết "giá này lấy từ đâu, văn bản nào, còn hiệu lực hay đã bị thay thế" — rất quan trọng khi bị kiểm toán, thanh tra hoặc khi có khiếu nại về giá vé. Bộ phận pháp chế/quản lý giá là người nhập văn bản mới vào đây trước, sau đó các bảng giá (`tblFareRule`, `tblTicketPrice`, `tblFareAdjustmentRun`) mới được phép tham chiếu đến nó làm căn cứ ban hành.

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

Seed gợi ý: QĐ 3316/QĐ-UBND ngày 27/06/2025 (`OFFICIAL`, phương án và giá buýt, giá lượt metro, giá đa phương thức), QĐ 3553/QĐ-UBND ngày 30/06/2025 (`OFFICIAL`, giá tháng và dài hạn metro), QĐ 3680/QĐ-UBND ngày 16/7/2024 (tiêu chuẩn AFC), NQ 07/2019/NQ-HĐND (ưu tiên/miễn phí), QĐ 5290/QĐ-UBND ngày 9/10/2024 (giá bus hiện hành đến khi AFC triển khai).

### 4.2 `tblFareRule` — quy tắc tính vé lượt (AC-FULL)

> **Mục đích:** Bảng này lưu công thức tính giá vé lượt theo cự ly di chuyển (Giá mở cửa + Cự ly × Giá/km), áp dụng chung cho cả bus và metro, phân biệt theo phương tiện và hình thức thanh toán (điện tử hay tiền mặt). Đây là "nguồn sự thật" duy nhất để engine tính tiền thực tế mỗi khi khách lên/xuống phương tiện — mọi vé lượt bán ra đều phải tính qua công thức này, không được lấy số tiền có sẵn ở đâu khác. Đội kỹ thuật vé/giá cấu hình bảng này mỗi khi có văn bản giá mới, còn hệ thống soát vé (AFC) và backend tính giá là bên đọc và áp dụng khi xử lý từng lượt đi.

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

> **Mục đích:** Bảng này lưu sẵn giá vé đã tính trước cho từng cặp ga metro (ví dụ Ga 1 → Ga 12 là 18.625đ), giúp app bán vé và màn hình quầy vé hiển thị/tra cứu giá ngay lập tức mà không cần tính toán lại mỗi lần. Đây chỉ là bảng "cache" sinh ra tự động từ `tblFareRule`, phục vụ tình huống hành khách hoặc nhân viên bán vé muốn xem nhanh giá giữa hai ga cụ thể; tuyệt đối không dùng để trừ tiền thực tế khi khách đi tàu. Hệ thống tự động dựng lại (regenerate) toàn bộ bảng này mỗi khi `tblFareRule` thay đổi, nên dữ liệu ở đây luôn chỉ mang tính tham khảo/hiển thị.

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

> **Mục đích:** Bảng này định nghĩa các "loại sản phẩm vé" mà hành khách có thể mua — vé lượt, vé ngày/tuần/tháng, vé liên tuyến hay đa phương thức, vé bổ sung... — cùng các quy tắc áp dụng như thời hạn sử dụng, phạm vi tuyến được đi, và cách phân bổ doanh thu giữa các đơn vị vận hành. Nó phục vụ cả việc bán vé (app/quầy vé biết có những loại vé nào để chào bán) lẫn việc tính toán vận hành phía sau (ví dụ vé tháng liên tuyến phải chia doanh thu theo `PRORATA_DTI` cho từng tuyến khách đã đi). Đội sản phẩm/kinh doanh vé là người thiết lập danh mục này dựa trên quyết định của cơ quan quản lý, còn hệ thống bán vé và hệ thống phân bổ doanh thu (domain 08) là bên sử dụng để biết cách xử lý từng loại vé.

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

Seed bài toán chỉ ba sản phẩm `CoverageScope = MULTIMODAL`, `DurationUnit` là `DAY`, `WEEK`, `MONTH` và `DurationValue = 1`. Bảng dưới là cách QĐ phân loại mọi vé. Các dòng không phải đa phương thức ngày/tuần/tháng nằm ngoài phạm vi, không seed.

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

> **Mục đích:** Bảng này lưu số tiền của vé ngày, vé tuần và vé tháng đa phương thức, theo từng giai đoạn hiệu lực. Vé tháng có hạng phổ thông và hạng ưu tiên 50% cho học sinh, sinh viên, công nhân khu công nghiệp. Vé ngày và vé tuần một giá. Bộ phận quản lý giá nhập dữ liệu vào đây mỗi khi có văn bản giá mới, và vì không được sửa giá cũ (chỉ đóng hiệu lực rồi thêm dòng mới) nên lịch sử giá tại mọi thời điểm luôn tra cứu lại chính xác được.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TicketPriceId | int | NN | PK | |
| TicketProductId | int | NN | FK, IX | |
| RiderClass | varchar(10) | NN | | `STANDARD`, `PRIORITY` (50% vé tháng). Không có hạng vé tập thể |
| PriceVnd | bigint | NN | | Đã gồm bảo hiểm và chi phí trung gian thanh toán theo ghi chú QĐ |
| ValidDuring | daterange | NN | | |
| LegalDocumentId | int | NN | FK | |

`EX (TicketProductId =, RiderClass =, ValidDuring &&)`. **Quy tắc tra giá:** vé tháng tìm `(Product, RiderClass)`. Vé ngày và vé tuần chỉ có `STANDARD`.

Seed bài toán (VND, phổ thông / ưu tiên). Các ô khác trong [can-cu-qd-3316.md](can-cu-qd-3316.md) chỉ để đối chiếu văn bản:

| Sản phẩm | Giá | Trong bài toán |
|---|---|---|
| Vé ngày đa phương thức | 50.000 | Có |
| Vé tuần đa phương thức | 200.000 | Có |
| Vé tháng đa phương thức | 500.000 / 250.000 | Có |
| Vé buýt, vé metro, vé dài hạn, vé lượt, vé tập thể | Xem căn cứ | Không |

### 4.6 `tblNetworkLengthSnapshot` (AC-FULL)

> **Mục đích:** Bảng này lưu "ảnh chụp" tổng chiều dài mạng lưới bus + metro tại một năm cụ thể (ví dụ năm gốc và năm tính toán), dùng làm đầu vào cho thành phần ΔML trong công thức điều chỉnh giá ΔG. Nó phục vụ tình huống hàng năm cơ quan quản lý cần đánh giá "mạng lưới đã mở rộng bao nhiêu" để quyết định có điều chỉnh giá vé hay không, thay vì phải tính lại chiều dài mạng lưới thủ công mỗi lần. Dữ liệu có thể do hệ thống tự tính từ domain 02 (quản lý tuyến/lộ trình) hoặc nhập thủ công, và được `tblFareAdjustmentRun` sử dụng làm căn cứ khi chạy mô phỏng điều chỉnh giá.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| NetworkLengthSnapshotId | int | NN | PK | |
| SnapshotYear | smallint | NN | UX (với ModeId) | |
| ModeId | smallint | NN | FK | |
| TotalLengthM | bigint | NN | | |
| ComputedFrom | varchar(15) | NN | | `ROUTE_VARIANTS` (tự tính từ domain 02) / `MANUAL` |

`Lg`, `Ltt` của công thức ΔML = tổng chiều dài **bus + metro** của năm gốc/năm tính.

### 4.7 `tblFareAdjustmentRun` — mô phỏng ΔG (AC-FULL)

> **Mục đích:** Bảng này ghi lại mỗi lần hệ thống chạy thử công thức điều chỉnh giá ΔG (dựa trên biến động chi phí vận hành, thu nhập bình quân và độ mở rộng mạng lưới), cùng toàn bộ số liệu đầu vào/đầu ra và kết quả đề xuất. Nó phục vụ tình huống cơ quan quản lý muốn mô phỏng "nếu điều chỉnh giá theo công thức này thì ra số bao nhiêu phần trăm" trước khi quyết định có ban hành chính thức hay không — bảng chỉ lưu kết quả tính toán/đề xuất, không tự động thay đổi giá vé đang áp dụng. Bộ phận quản lý giá tạo ra các lượt chạy này; khi một lượt chạy được phê duyệt (`ADOPTED`), nó gắn với văn bản pháp lý chính thức và từ đó mới sinh ra dòng `tblFareRule`/`tblTicketPrice` mới có hiệu lực.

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
2. **Giai đoạn chuyển tiếp:** QĐ 5290/2024 áp dụng giá bus cũ đến khi AFC triển khai. Giá liên thông đa phương thức áp dụng sau khi AFC được đưa vào thực hiện. QĐ 3553 lùi ngày hết hiệu lực của giá metro cũ (QĐ 07/2021 và QĐ 4083/2024) từ 01/07/2025 sang 01/08/2025. Dùng `ValidDuring`/`Status` để chạy song song hai chế độ, không cần nhánh code.
3. Không dùng bảng ga–ga làm nguồn tính tiền ở tầng chuyến đi; tầng chuyến đi luôn gọi engine công thức (giá bus tính theo km lẻ nên không thể liệt kê hết).
