# Tests: UNI-24

Status: `APPROVED` (A1 = (a)); kết quả bước 4: tất cả đạt

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V18), database `unipass_fare_test`, `MockMvc`, đồng hồ cố định. `DisplayName` bắt đầu bằng `UNI-24 T…` hoặc `UNI-24 U…`.
- "Seed" là 4 dòng `tblFareRule` của V18. Mọi giá trị mong đợi chép từ SPECS, UP-FARE-04 hoặc Answer của Q5; các ca có "fixture" dùng giá do chính test chèn vào, kèm phép tính ghi ngay ở cột Expected.
- Ngày "D0" = 2026-10-27 (nằm trong `[2025-06-27,)`), yêu cầu: `POST /api/v1/fares/quote`, CSRF theo mẫu của `AuthScenarioSupport`.
- Giá trị cố định không tính lại thành số mới (CLAUDE.md "Mandatory figures").

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.6, UP-FARE-04 | function | `METRO`, `ELECTRONIC`, 700 m, `onDate = D0` | 200, `fareVnd = 8595`, `fareRuleCode = METRO_ELECTRONIC_2025` |  Đạt |
| T2 | §1.6, UP-FARE-04 | function | `METRO`, `ELECTRONIC`, 12.500 m, D0 | 200, `fareVnd = 18625` |  Đạt |
| T3 | §1.6, UP-FARE-04 | function | `BUS`, `CASH`, 1.000 m, D0 | 200, `fareVnd = 4000`, `fareRuleCode = BUS_CASH_2025` |  Đạt |
| T4 | §1.5, Q6 srs-04, 04 §1 | function | `BUS`, `ELECTRONIC`, 1.000 m, D0 | `fareVnd = 3450` (3.450 theo 04 §1, điện tử không làm tròn lên nghìn) |  Đạt |
| T5 | §1.5, UP-FARE-03 | function | `METRO`, `CASH`, 700 m, D0 | `fareVnd = 9000` (8.595 làm tròn lên nghìn; `fareRuleCode = METRO_CASH_2025`) |  Đạt |
| T6 | §1.4, Q5 (a) | function | `BUS`, `ELECTRONIC`, 1.234 m, D0 | `fareVnd = 3555` (3.555,3 đồng bị cắt phần lẻ, ví dụ ở Q5) |  Đạt |
| T7 | §1.4 (biên cự ly 0) | function | `BUS`, `ELECTRONIC`, 0 m, D0 | `fareVnd = 3000` (chỉ giá mở cửa, 04 §1) |  Đạt |
| T8 | Q2 | function | Như T1 | Response có `fareRuleId` (số nguyên khớp dòng `METRO_ELECTRONIC_2025`), `baseFareVnd = 8000`, `perKmVnd = 850`, `paymentClass = ELECTRONIC`, `onDate = 2026-10-27` |  Đạt |
| T9 | §1.2, Q8 | function | `BRT`, `ELECTRONIC`, 1.000 m, D0 | `fareVnd = 3450`, `fareRuleCode = BUS_ELECTRONIC_2025` (BRT tính như buýt, 08 ví dụ BRT) |  Đạt |
| T10 | Q1, D5 | function | Không gửi `onDate`; đồng hồ cố định ở `2026-10-27T17:30:00Z` (00:30 ngày 28/10 giờ Việt Nam); fixture: dòng buýt điện tử mới từ 2026-10-28 | Giá lấy theo dòng mới (ngày Việt Nam 28/10), không theo dòng cũ (ngày UTC 27/10). Fixture: base 3.500, 500/km, 1.000 m = 3.500 + 500 = 4.000 |  Đạt |
| T11 | §1.2, Q4 | function | `BUS`, `ELECTRONIC`, 1.000 m, `onDate = 2025-06-26` (trước ngày hiệu lực) | HTTP 404, `message` của `FARE_RULE_NOT_FOUND`; không có `fareVnd` |  Đạt |
| T12 | §1.10, Q1 | function | (a) thiếu `paymentClass`; (b) `distanceMetres = -1`; (c) `distanceMetres = 1000.5`; (d) thiếu `transportMode` | Cả bốn: HTTP 400, không tính cước, không làm tròn số thực |  Đạt |
| T13 | §1.8, UP-FARE-06 | function | Fixture: đóng dòng `BUS_ELECTRONIC_2025` ở 2026-11-01 (ngày kết thúc loại trừ) và thêm dòng mới từ 2026-11-01 (base 3.500, 500/km). Hỏi `BUS`, `ELECTRONIC`, 1.000 m ở 2026-10-31 và 2026-11-01 | 2026-10-31: `3450` và mã `BUS_ELECTRONIC_2025`. 2026-11-01: `4000` (3.500 + 500) và mã dòng mới |  Đạt |
| T14 | §1.9, Q7 (ii), D2 | function | Như T13; gọi `quoteByFareRuleId(id dòng cũ, 1000)` sau khi đóng; và `quoteByFareRuleId(id dòng DRAFT, 1000)` | Dòng cũ đã đóng: `3450`. Dòng `DRAFT`: `FARE_RULE_NOT_FOUND` |  Đạt |
| T15 | §1.2 (`Status = ACTIVE`) | function | Fixture: chèn dòng `RETIRED` cùng (buýt, điện tử) có `ValidDuring` bao D0 với giá khác | Hỏi D0 vẫn ra `3450` của dòng ACTIVE; dòng RETIRED không được chọn |  Đạt |
| T16 | §1.7, Q6 (c), UP-FARE-02 | function | `getFareWeightRate(BUS, D0)` và `(METRO, D0)` và `(BRT, D0)` | BUS: base 3.000, 450/km. METRO: base 8.000, 850/km. BRT: giống BUS |  Đạt |
| T17 | Q6 (c), D3 | function | Fixture: đổi giá/km của riêng dòng `BUS_CASH_2025` thành 500; gọi `getFareWeightRate(BUS, D0)`. Rồi fixture khác: bỏ dòng cash của buýt (đóng từ trước D0) | Lần một: `FARE_RULE_CONFLICT` (409). Lần hai: `FARE_RULE_NOT_FOUND` |  Đạt |
| T18 | §1.1, Q9 | function | Đọc `server/src/main` | Không còn lớp `FareConstants`; không còn số `3000`, `450`, `8000`, `850` ở mã nguồn production (kiểm bằng review, không bằng test động) |  Đạt (review tĩnh: grep không còn số tiền cứng trong tính toán; `FareConstants` đã xóa) |

## Unit behaviors

Mọi hàng nằm trong `FareCalculatorTest`, hàm thuần, không Spring, không DB.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.6, UP-FARE-04 | Metro: base 8.000, 850/km, `NONE`, đơn vị 1 | Cự ly 700 m | 8.595 | UP-FARE-04 (04 §1: 8.000×1000 + 700×850 = 8.595.000 milli) | Hằng số sai, chia 1000 sớm |
| U2 | §1.6, UP-FARE-04 | Như U1 | Cự ly 12.500 m | 18.625 | UP-FARE-04 | Nhân km kiểu số thực |
| U3 | §1.6, UP-FARE-03 | Buýt: base 3.000, 450/km, `CEIL`, đơn vị 1.000 | Cự ly 1.000 m (3.450 trước làm tròn) | 4.000 | UP-FARE-04 | Quên làm tròn tiền mặt |
| U4 | §1.4, Q5 (a) | Buýt: base 3.000, 450/km, `NONE`, đơn vị 1 | Cự ly 1.234 m | 3.555 | Q5: 3.555,3 cắt phần lẻ | Làm tròn lên hoặc làm tròn gần nhất |
| U5 | §1.4, 07 §C | Metro: base 8.000, 850/km | Tính `fare_milli` ở 700 m | 8.595.000 | 04 §1 dòng "Ví dụ: 8000×1000 + 700×850 = 8.595.000" | Mất độ chính xác milli |
| U6 | §1.5, UP-FARE-03 | `CEIL`, đơn vị 1.000, base 3.000, 1.000/km | Cự ly 1.000 m (đúng 4.000) | 4.000 (không cộng thêm 1.000) | UP-FARE-03: làm tròn lên nghìn | CEIL cộng nhầm một bội khi đã tròn |
| U7 | §1.10 | Bất kỳ giá | Cự ly -1 | Ném `IllegalArgumentException`, không trả số | 1.10: cự ly âm bị từ chối | Cự ly âm ra giá thấp hơn giá mở cửa |
| U8 | A1 | `HALF_UP` | Bất kỳ | Theo trả lời A1: (a) ném lỗi không hỗ trợ; (b) làm tròn gần nhất, nửa lên | Trả lời A1 | Đoán quy tắc tiền |

## Unit-test run

| Lệnh | Kết quả | Ghi chú |
|---|---|---|
| Biên dịch: `cd server && sh ./mvnw -B -q -DskipTests test-compile` | Đạt (exit 0), 27/10/2026 | Chỉ biên dịch, chưa chạy test |
| Hai lớp của task: nạp `.env`, `POSTGRES_HOST=localhost POSTGRES_PORT=5435`, rồi Maven wrapper với lọc `FareCalculatorTest,FareQuoteScenarioTest` | Chưa chạy riêng | Chờ người dùng chạy và dán kết quả (không có `POSTGRES_PASSWORD` trong môi trường của UniBot) |
| Cả bộ test, người dùng chạy 27/10/2026 14:26 (cùng cách nạp `.env`, không lọc) | **Chưa đạt: 168 test, 107 lỗi, 0 fail** | Đọc `server/target/surefire-reports`: `FareCalculatorTest` 8/8 đạt (U1 đến U8). `SchemaMigrationTest` 24/24 đạt. Mọi lớp scenario (9 lớp auth của UNI-13 và `FareQuoteScenarioTest` 24 ca) lỗi vì ứng dụng không khởi động: `IllegalStateException: SEED_STAFF_PASSWORD does not pass srs-01 UP-IAM-28: TOO_SHORT`. Lỗi cấu hình môi trường, không phải mã. Chưa có ca T nào chạy |
| Cả bộ test, người dùng chạy 27/10/2026 14:34 (nạp `.env`, `POSTGRES_PORT=5435`, không lọc) | **Đạt: 168 test, 0 lỗi, 0 fail, 0 bỏ qua, `BUILD SUCCESS`** | `FareCalculatorTest` 8/8 (U1 đến U8). `FareQuoteScenarioTest` 24/24 (T1 đến T17). Test cũ của UNI-13 và `SchemaMigrationTest` đều đạt, nên D6 (`accept-float-as-int=false`) và F17 (handler `HttpMessageNotReadableException`) không làm hỏng phần khác. Lần trước lỗi `SEED_STAFF_PASSWORD` đã được người dùng sửa trong môi trường |
