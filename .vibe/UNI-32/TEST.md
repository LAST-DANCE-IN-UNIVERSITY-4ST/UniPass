# Test: UNI-32

Số tiền/trọng số lấy từ `SPECS.md` §1.C3, §1.D3 (đã tự kiểm lại bằng công thức, khớp đúng số của `srs-08`). Không tính lại thành số mới.

## Generated cases

| id | Spec | Kind | Input (việc làm) | Expected | Result |
|---|---|---|---|---|---|
| T1 | A2, A5 (review G2) | function | Nộp hồ sơ `DeliveryMethod = COURIER`, có `DeliveryAddress` | `201`, `Status = SUBMITTED`, `Channel = WEB`, `DeliveryAddress` lưu đúng, `PassengerEntitlementId = NULL` | Đạt |
| T2 | A2, Q3(2) | function | Nộp hồ sơ `COURIER`, không có `DeliveryAddress` | `400 DELIVERY_ADDRESS_REQUIRED`, không ghi dòng nào | Đạt |
| T3 | A2 | function | Nộp hồ sơ `PICKUP_KIM_MA`, không có `DeliveryAddress` | `201`, `Status = SUBMITTED`, `DeliveryAddress = NULL` | Đạt |
| T4 | A3, Q1 | function | Nộp hồ sơ với ba tệp ảnh | `PhotoFrontKey`/`PhotoBackKey`/`PortraitKey` là đường dẫn dưới `UPLOAD_DIR`; đọc lại tệp trên đĩa thấy đúng byte đã gửi | Đạt |
| T5 | A1 | function | Nộp hồ sơ với số CCCD | `IdNumberHash` lưu là HMAC-SHA256 (32 byte), không phải chuỗi CCCD gốc; không có cột/log nào chứa số CCCD gốc | Đạt |
| T6 | B3 | function | Tài khoản có một vé `ISSUED` (chưa quẹt) và một vé `ACTIVE` (đã quẹt) | `SalesQuery.timePassesActivatedBy` chỉ trả vé `ACTIVE`, không trả vé `ISSUED` | Đạt |
| T7 | C3 (số đã chốt) | function | Vé 300.000đ, trọng số 651.200 và 250.800 | `216.585` và `83.415`, tổng `300.000` | Đạt — qua U3 (phép tính thuần `DtiAllocationCalculator.splitByWeight`, không cần lặp lại qua DB vì không liên quan đến `FareService`/`RideQuery`) |
| T8 | C3 (số đã chốt, Q17) | function | Vé 500.000đ, buýt 20 lượt/50.000 m, metro 10 lượt/40.000 m (giá buýt 3.000+450/km, metro 8.000+850/km qua `FareService.getFareWeightRate`) | `WeightMilli` buýt 82.500.000, metro 114.000.000; chia `209.924` buýt, `290.076` metro, tổng `500.000` | Đạt — qua U1, U2, U4 (phần cộng trọng số thuần); dây chuyền `FareService`→`RideQuery`→ghi DB được kiểm riêng ở T9/T11 với dữ liệu khác |
| T9 | D3, E2 | function | Vé tháng 500.000đ kích hoạt 15/10 (30 ngày hiệu lực, cửa sổ tháng 11 là 01/11-13/11); chuyến trong tháng 11 (ví dụ 05/11, tránh biên ngày 30/31 giữa công thức cửa sổ và `ValidTo`) | Chuyến thuộc cửa sổ tháng 11 (`WindowStart` 01/11, `WindowEnd` 13/11); phần giá cửa sổ 11 = `216.667`; `AllocationBucket = ROUTE_PRORATA` | Đạt |
| T10 | E4, UP-CLR-11 | function | Một vé tháng khác, cũng kích hoạt 15/10, cửa sổ tháng 11 không có chuyến nào (`FakeRideQuery` trả rỗng) | `AllocationBucket = UNALLOCATED_POOL`, `TotalWeightMilli = 0`, không có dòng `tblPassAllocationLine` nào | Đạt |
| T11 | E3 | function | Cửa sổ của T9 (có chuyến buýt và metro, trọng số theo dữ liệu chuyến giả) | `SUM(AllocatedAmountVnd) = PassAllocation.PricePaidVnd`; `SUM(WeightMilli) = TotalWeightMilli` | Đạt |
| T12 | E3 (UX đã có ở DB) | function | Gọi `allocateDueWindows(asOf)` hai lần liên tiếp cho cùng cửa sổ | Lần hai không ghi thêm dòng nào (không lỗi, không trùng) — khớp `UX_tblPassAllocation_Window` đã có | Đạt |
| T13 | E5, Q81, Q5 | function | Gọi trực tiếp `PassAllocationService.findForPeriod` rồi `markIncludedInSettlement` trên phân bổ của T9/T11 | `findForPeriod` trả đúng phân bổ có `WindowEnd` trong kỳ; sau khi đánh dấu, `Status = INCLUDED_IN_SETTLEMENT`, gọi lại `findForPeriod` không trả phân bổ đó nữa (trừ khi cùng kỳ) | Đạt |
| T14 | A3, Q1 (review F1, F2) | function | Gửi `photoFront` không phải ảnh thật (sai magic byte), tên tệp có `../../../../tmp/evil.jpg` | `400 INVALID_PHOTO_FORMAT`; không có tệp nào ghi ra `/tmp/evil.jpg` | Đạt |
| T15 | B3 (review F3) | function | Vé đã kích hoạt rồi bị đặt `Status = CANCELLED` bằng tay | `SalesQuery.timePassesActivatedBy` không trả vé đó | Đạt |
| T16 | E5 (review R1) | function | Phân bổ của cửa sổ T9/T11 bị đặt `Status = VOID` | `findForPeriod` không trả phân bổ đó, dù `WindowEnd` vẫn trong kỳ | Đạt |
| T17 | E5 (review R2) | function | Hai vé khác nhau, phân bổ 1 đã `INCLUDED_IN_SETTLEMENT` dưới kỳ A; gọi `markIncludedInSettlement([phân bổ 1, phân bổ 2], kỳ B)` | Phân bổ 1 vẫn thuộc kỳ A (không bị cướp sang kỳ B); phân bổ 2 được đánh dấu đúng kỳ B | Đạt |

## Unit behaviors

Mỗi hàng là một test trong `DtiAllocationCalculatorTest` (U1-U9), `PhysicalCardRequestMapperTest` (U10), `PassAllocationMapperTest` (U11).

| id | Hành vi | Oracle (từ spec) | Lỗi nó bắt | Result |
|---|---|---|---|---|
| U1 | `weightMilli(boardingsCount=20, distanceM=50000, baseFareVnd=3000, perKmVnd=450)` | `82.500.000` (C1, tự tính lại ở `SPECS.md`) | Nhân sai đơn vị (mét thay vì km, hoặc thiếu ×1000 ở vé mở cửa) | Đạt |
| U2 | `weightMilli(10, 40000, 8000, 850)` | `114.000.000` | Như U1, mode metro | Đạt |
| U3 | `splitByWeight(300000, [651200, 250800])` | `[216585, 83415]`, tổng `300000` (số đã chốt) | Chia sai phần dư, hoặc tổng lệch | Đạt |
| U4 | `splitByWeight(500000, [82500000, 114000000])` | `[209924, 290076]`, tổng `500000` (số đã chốt, Q17) | Chia sai phần dư khi mẫu số lớn | Đạt |
| U5 | `splitByWeight(price, [w, w])` khi hai trọng số bằng nhau và phần dư bằng nhau | Dòng có `RouteId` nhỏ hơn nhận phần dư (C2) | Không ổn định giữa hai lần gọi | Đạt |
| U6 | `monthlyWindows(activatedAt=2026-10-15T08:00, validityDays=1)` (vé ngày) | Một cửa sổ duy nhất, `WindowStart = WindowEnd = 2026-10-15` | Sinh thêm cửa sổ tháng sau không cần thiết | Đạt |
| U7 | `monthlyWindows(activatedAt=2026-10-15T08:00, validityDays=30)` (vé tháng) | Hai cửa sổ: tháng 10 (15–31, 17 ngày), tháng 11 (1–13, 13 ngày) — ngày thứ 30 là 13/11 | Tính sai biên cửa sổ, lệch 1 ngày | Đạt |
| U8 | `splitByDays(500000, [17 ngày, 13 ngày])` | `[283333, 216667]`, tổng `500000` (số đã chốt D3) | Chia sai phần dư theo ngày | Đạt |
| U9 | `splitByDays(price, [w ngày, w ngày])` khi hai cửa sổ bằng ngày và phần dư bằng nhau | Cửa sổ có `WindowStart` sớm hơn nhận phần dư (D2) | Không ổn định, khác khóa phụ của U5 | Đạt |
| U10 | `PhysicalCardRequestMapper.toResponse` chép `physicalCardRequestId`, `requestNo`, `status`, `deliveryMethod`, `submittedAt` | Bằng đúng giá trị trên entity, không tính lại | Mất trường hoặc gán nhầm | Đạt |
| U11 | `PassAllocationMapper.toResponse`/`toLineResponse` chép các trường của `PassAllocation`/`PassAllocationLine` | Bằng đúng giá trị trên entity | Mất trường hoặc gán nhầm | Đạt |

## Unit-test run

| File | Command | Result | Note |
|---|---|---|---|
| `DtiAllocationCalculatorTest` | `scripts/unipass.sh test DtiAllocationCalculatorTest` | 9/9, 0 lỗi | U1-U9 |
| `PhysicalCardRequestMapperTest` | `scripts/unipass.sh test PhysicalCardRequestMapperTest` | 1/1, 0 lỗi | U10 |
| `PassAllocationMapperTest` | `scripts/unipass.sh test PassAllocationMapperTest` | 2/2, 0 lỗi | U11 (hai hàm mapper) |
| `PhysicalCardRequestScenarioTest` | `scripts/unipass.sh test PhysicalCardRequestScenarioTest` | 6/6, 0 lỗi | T1-T5, T14 (T14 thêm sau review F1/F2) |
| `SalesQueryScenarioTest` | `scripts/unipass.sh test SalesQueryScenarioTest` | 2/2, 0 lỗi | T6, T15 (T15 thêm sau review F3) |
| `PassAllocationScenarioTest` | `scripts/unipass.sh test PassAllocationScenarioTest` | 6/6, 0 lỗi | T9, T10, T11, T12, T13, T16, T17 (T9+T11 trong một test; T16/T17 thêm sau review R1/R2) |
| `scripts/unipass.sh docs` | — | `export=ok`, `check=ok` | Thêm `docs/api/thu.md`, `docs/api/openapi.json` cho endpoint mới |
| Cả bộ | `scripts/unipass.sh test` | 574/574, 0 lỗi, 0 thất bại | Gồm toàn bộ test UNI-24 đến UNI-31 và các lớp test mới của UNI-32 |
