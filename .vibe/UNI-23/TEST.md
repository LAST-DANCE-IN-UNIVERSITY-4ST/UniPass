# Tests: UNI-23

Status: `APPROVED` (auto-advance từ approve 1, 27/10/2026)

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Mọi ca chạy trên database trống đã qua Flyway (`classpath:db/migration`), trong `SchemaMigrationTest` (PLAN F2). `DisplayName` bắt đầu bằng `UNI-23 T…`.
- "Seed" là dữ liệu do `V18__fare_catalog_seed.sql` tạo. Mọi giá trị mong đợi chép từ SPECS §1.x, không tính lại.
- SYSTEM = `00000000-0000-7000-8000-000000000001`.
- Ngày tính theo kiểu `daterange` mặc định `[)`: "bắt đầu 2025-06-27, không ngày kết thúc" nghĩa là cận dưới 2025-06-27 và cận trên rỗng.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.1, §1.11, task "migration chạy sạch" | function | Flyway `migrate` trên database trống | Không lỗi. Phiên bản hiện tại `18` | Đạt |
| T2 | §1.7, task | function | Đọc `tblTicketProduct` | Đúng 3 dòng: `MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH`. Cả ba `CoverageScope = MULTIMODAL`. `ValidityDays` lần lượt 1, 7, 30 | Đạt |
| T3 | §1.7 (bảng, 04 §4.4) | function | Đọc các cột còn lại của ba sản phẩm | Cả ba: `ProductGroup = TIME_PASS`, `DurationValue = 1`, `ActivationPolicy = ON_FIRST_USE`, `RequiresScopeRoute = false`, `RequiresIdentifiedHolder = true`, `AllocationMethod = PRORATA_DTI`, `IsActive = true`. `DurationUnit` = `DAY`, `WEEK`, `MONTH`. `AllowsPriorityPrice` = false, false, true | Đạt |
| T4 | §1.8, task | function | Đọc `tblTicketPrice` nối `tblTicketProduct` | Đúng 4 dòng: (`MULTI_DAY`, `STANDARD`, 50000), (`MULTI_WEEK`, `STANDARD`, 200000), (`MULTI_MONTH`, `STANDARD`, 500000), (`MULTI_MONTH`, `PRIORITY`, 250000) | Đạt |
| T5 | §1.8, 04 §4.5 (vé ngày, tuần chỉ `STANDARD`) | function | Với mỗi sản phẩm, đếm dòng giá `PRIORITY` | `MULTI_DAY` 0, `MULTI_WEEK` 0, `MULTI_MONTH` 1. Sản phẩm có `AllowsPriorityPrice = true` đúng là sản phẩm có dòng `PRIORITY` | Đạt |
| T6 | §1.5 | function | Đọc `tblFareRule` nối `tblTransportMode` | Đúng 4 dòng: `BUS_ELECTRONIC_2025` (BUS, ELECTRONIC), `BUS_CASH_2025` (BUS, CASH), `METRO_ELECTRONIC_2025` (METRO, ELECTRONIC), `METRO_CASH_2025` (METRO, CASH). Dòng BUS: `BaseFareVnd = 3000`, `PerKmVnd = 450`. Dòng METRO: `BaseFareVnd = 8000`, `PerKmVnd = 850` | Đạt |
| T7 | §1.6 | function | Đọc `DistanceBasis`, `RoundingMode`, `RoundingUnitVnd` của bốn dòng | `ELECTRONIC` (cả buýt, metro): `BOARD_TO_ALIGHT`, `NONE`, 1. `BUS_CASH_2025`: `BOARD_TO_TERMINAL`, `CEIL`, 1000. `METRO_CASH_2025`: `BOARD_TO_ALIGHT`, `CEIL`, 1000 | Đạt |
| T8 | §1.5, §1.9, Q4, Q5, Q9 | function | Đọc `Status`, `ValidDuring` của 4 dòng `tblFareRule` và `ValidDuring` của 4 dòng `tblTicketPrice` | `Status = ACTIVE` cho cả 4 dòng giá vé lượt. Cả 8 dòng: cận dưới `2025-06-27`, không cận trên | Đạt |
| T9 | §1.3 | function | Đọc `tblLegalDocument` | Đúng 2 dòng: `3316/QĐ-UBND` ký 2025-06-27 và `3553/QĐ-UBND` ký 2025-06-30, cả hai `DocumentStatus = OFFICIAL`, `IssuingBody = UBND Thành phố Hà Nội`. `DocumentCode` của dòng 3316 là `QD_VE_LIEN_THONG_2025` | Đạt |
| T10 | §1.9, Q6 | function | Nối `LegalDocumentId` của `tblFareRule` và `tblTicketPrice` tới `tblLegalDocument` | Cả 4 dòng giá vé lượt và 4 dòng giá vé thời gian gắn `3316/QĐ-UBND`. Không dòng nào gắn `3553/QĐ-UBND` | Đạt |
| T11 | §1.4, Q3, Q8 | function | Đọc `tblTransportMode` | Đúng 2 dòng: `ModeId = 1`, `ModeCode = BUS`, `ModeName = Xe buýt`; `ModeId = 2`, `ModeCode = METRO`, `ModeName = Đường sắt đô thị` | Đạt |
| T12 | §1.3, §1.4 (khóa ngoại, 04 §5) | function | Chèn một dòng `tblFareRule` với `ModeId = 99`; một dòng `tblFareRule` với `LegalDocumentId` không tồn tại; một dòng `tblTicketPrice` với `LegalDocumentId` không tồn tại. Mỗi dòng hợp lệ ở các cột còn lại | Cả ba bị từ chối, SQLState `23503` | Đạt |
| T13 | §1.3, §1.4 (ON DELETE RESTRICT, 04 §5) | function | `delete` dòng `tblTransportMode` `BUS`; `delete` dòng `tblLegalDocument` `3316/QĐ-UBND` | Cả hai bị từ chối, SQLState `23503`, vì còn dòng con trỏ tới | Đạt |
| T14 | §1.10 | function | Đọc `CreatedBy`, `UpdatedBy` của mọi dòng seed ở 5 bảng | Tất cả bằng SYSTEM | Đạt |
| T15 | §1.3, §1.4 (index cho khóa ngoại, `unipass-backend`) | function | Đọc danh mục index | Có `IX_tblFareRule_Mode`, `IX_tblFareRule_LegalDocument`, `IX_tblTicketPrice_LegalDocument` | Đạt |
| T16 | task "migration chạy sạch" | function | Chạy `migrate` lần hai trên cùng database | Không lỗi, không áp thêm migration. Số dòng vẫn: 2 văn bản, 2 mode, 4 quy tắc, 3 sản phẩm, 4 giá | Đạt |
| T17 | UP-FARE-04, 04 §4.2 và §1 (số khóa; seed khớp công thức, không phải test engine) | function | Với dòng `METRO_ELECTRONIC_2025`: `BaseFareVnd * 1000 + 700 * PerKmVnd` và `BaseFareVnd * 1000 + 12500 * PerKmVnd`. Với dòng `BUS_CASH_2025`: `BaseFareVnd * 1000 + 1000 * PerKmVnd` | 8595000, 18625000 (milli-VND, tức 8.595 và 18.625 VND, 04 §4.2, UP-FARE-04); 3450000 (3.450 VND, 04 §1, trước khi làm tròn lên thành 4.000) | Đạt |

## Unit behaviors

Task không thêm lớp Java, hàm hay công thức nào: toàn bộ là một migration SQL. Không có hành vi cấp đơn vị để viết thành U-row (`unipass-unit-test`: không bịa hàng không có Catches). Các quy tắc dữ liệu được kiểm bằng ca T1–T17 trên Flyway thật. Ca engine 8.595 / 18.625 / 4.000 và chia 216.585 + 83.415 thuộc task engine và task chia của Tuấn Anh.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| (không có) | | | | | | |

## Unit-test run

| Lệnh | Kết quả | Ghi chú |
|---|---|---|
| `cd server && set -a && . ../.env && set +a && POSTGRES_HOST=localhost POSTGRES_PORT=5435 sh ./mvnw -B -Dtest=SchemaMigrationTest test` | Đạt: 24 test, 0 lỗi, 0 bỏ qua, `BUILD SUCCESS` (27/10/2026 10:48, PostgreSQL 16.13) | Người dùng chạy và dán kết quả. Flyway áp V01–V18 trên database trống; lần `migrate` thứ hai không áp gì |
