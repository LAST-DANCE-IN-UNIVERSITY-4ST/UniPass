# Tests: UNI-99

Status: `ĐÃ CHẠY, CHỜ NGƯỜI TRẢ LỜI R1–R4` (T1–T16 và unit U1–U12 đạt ngày 09/12/2026; T12 chưa có ca cho nhánh DAILY, xem F1 trong `REVIEW.md`; 7 lỗi hồi quy `Uni95Journey*Test` chưa kiểm trên `develop`)

Cases below are generated from the spec. Leave Result empty until step 4; then fill only via `scripts/test-report.mjs` (labels: `Đạt` / `Không đạt` / `Lỗi chạy` / `Chưa test` / `Chờ người chạy`).

Nguồn số: bộ số mẫu của Q15 (người vận hành đã chấp nhận), ca bắt buộc 216.585 + 83.415 (CLAUDE.md). Các số sau là số học từ quy tắc đã chốt, **người vận hành kiểm lại**: 270.732 + 104.268 (chia 375.000 theo `08` §4.4, phần dư lớn nhất), 124.998 (Q7, cắt xuống ở bước cuối), 5.700 và 3.555 (Q3a công thức 3.000 + 450/km, Q3b-1 cắt phần lẻ).

## Generated cases

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q3 (b), Q4, Q5, Q6a, Q7, Q8, Q15 | function | Tháng có 3 người miễn phí (3 chuyến `COVERED_BY_FREE` hoàn tất, tổng 30.000 m), 2 người vé tháng `MULTI_MONTH` (tổng 40.000 m), giá ưu tiên 250.000 | `tblFreeTicketMonthlyCalc`: `ImputedValuePerTicketVnd = 125.000`, `ActiveFreeTicketsCount = 3`, `TotalImputedRevenueVnd = 375.000` | Đạt | FreeTicketSubsidyScenarioTest#T1, T2 3 free riders over 30,000 m and 2 month-pass riders over 40,000 m at 250,000: 125,000 each, 375,000 in total, split 270,732 and 104,268 over the two routes | 09/12/2026 8f033be |
| T2 | Q9; `08` §4.4 | function | T1, chuyến miễn phí ở hai tuyến, tổng trọng số `FareWeightMilli` 651.200 và 250.800 | Hai dòng `tblFreeTicketAllocationLine` = 270.732 và 104.268, tổng 375.000 | Đạt | FreeTicketSubsidyScenarioTest#T1, T2 3 free riders over 30,000 m and 2 month-pass riders over 40,000 m at 250,000: 125,000 each, 375,000 in total, split 270,732 and 104,268 over the two routes | 09/12/2026 8f033be |
| T3 | Q8 | function | Một người có hai chuyến miễn phí (hai lượt trong tháng) | Người đó đếm 1 lần trong `ActiveFreeTicketsCount` | Đạt | FreeTicketSubsidyScenarioTest#T3 a rider with two free rides is one rider (Q8): 10,000 m over 1 rider and 20,000 m over 1 month-pass rider gives 125,000 | 09/12/2026 8f033be |
| T4 | Q5, A1 | function | Một chuyến miễn phí `OPEN` và một chuyến `EXIT_INFERRED` trong tháng | Cả hai bị bỏ qua: không vào số người, không vào số mét | Đạt | FreeTicketSubsidyScenarioTest#T4 an OPEN free ride and an EXIT_INFERRED free ride are left out of the riders and the metres (Q5, A1) | 09/12/2026 8f033be |
| T5 | Q10 | function | Có người miễn phí, không có chuyến vé tháng nào | Lỗi `FREE_SUBSIDY_COHORT_EMPTY`, kỳ không chuyển sang `CALCULATED`, không ghi dòng nào | Đạt | FreeTicketSubsidyScenarioTest#T5 free riders but nobody on a month pass: FREE_SUBSIDY_COHORT_EMPTY and no calculation is left behind (Q10) | 09/12/2026 8f033be |
| T6 | Q10 | function | Tháng không có chuyến miễn phí | Một dòng `tblFreeTicketMonthlyCalc` tổng 0, không dòng kỳ `FREE_IMPUTED` | Đạt | FreeTicketSubsidyScenarioTest#T6 a month with no free ride: one calculation row with total 0 and no subsidy line (Q10) | 09/12/2026 8f033be |
| T7 | Q3a, Q3b-1 | function | Hai chuyến Vành đai 1 `WAIVED` hoàn tất: 6.000 m và 1.234 m, cùng tuyến và nhà vận hành | Trợ giá 5.700 + 3.555 = 9.255, một dòng `RING1_SUBSIDY` 9.255. Không làm tròn lên | Đạt | FreeTicketSubsidyScenarioTest#T7 two finished waived bus rides of 6,000 m and 1,234 m: 5,700 + 3,555 = 9,255 on one RING1_SUBSIDY line, not rounded up (Q3a, Q3b-1) | 09/12/2026 8f033be |
| T8 | Q3a, Q3b-2, A2 | function | Thêm một chuyến buýt `OPEN` có điểm lên `RING1` trên tuyến có trợ giá | Tiền thêm 0; số chuyến ngoại lệ lưu ở `tblRing1SubsidyCalc` = 1; chuyến không vào dòng kỳ | Đạt | FreeTicketSubsidyScenarioTest#T8 a Ring 1 boarding still OPEN is paid 0 and counted as an exception (Q3a, Q3b-2) | 09/12/2026 8f033be |
| T9 | Q3a ("chỉ buýt") | function | Một chuyến metro có `FareStatus = WAIVED` (chuyến giả lập) | Không được tính vào trợ giá Vành đai 1 | Đạt | FreeTicketSubsidyScenarioTest#T9 a waived ride on a metro line is not a Ring 1 bus ride and earns nothing (Q3a: buses only) | 09/12/2026 8f033be |
| T10 | Q3 (b) | function | Cùng người, chuyến `WAIVED` Vành đai 1 và chuyến `COVERED_BY_FREE` | Hai khoản tính riêng, không đếm trùng: chuyến `WAIVED` không vào khối thẻ miễn phí, chuyến `COVERED_BY_FREE` không vào khối Vành đai 1 | Đạt | FreeTicketSubsidyScenarioTest#T10 the same rider with a free-entitlement ride and a waived ride is counted once in each, never twice in one (Q3 b) | 09/12/2026 8f033be |
| T11 | UP-CLR-12, `08` §4.10, Q11 | function | Kỳ `MONTHLY` có T1 + T7 và doanh thu hành khách `G` đã có | Dòng `FREE_IMPUTED` (`STATE_SUBSIDY`) và `RING1_SUBSIDY` (`STATE_SUBSIDY`) đúng tuyến, tổ chức; `SubsidyRevenueVnd` sao kê = tổng dòng trợ giá của tổ chức; `TotalSubsidyVnd` kỳ = 375.000 + 9.255 = 384.255; `GrossRevenueVnd` giữ nguyên `G`; `NetPayableVnd = G + SubsidyRevenueVnd` | Đạt | SettlementRunSubsidyScenarioTest#T11, T14 a recalculation after the rides exist adds 375,000 FREE_IMPUTED + 9,255 RING1_SUBSIDY = 384,255 as subsidy, gross unchanged, net = gross + subsidy | 09/12/2026 8f033be |
| T12 | Q11 | function | Kỳ `DAILY` cùng tháng | Không dòng trợ giá, `TotalSubsidyVnd = 0` | Đạt | FreeTicketSubsidyScenarioTest#T12 a period that is not one calendar month (a day) is refused with SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED (Q11) | 09/12/2026 8f033be |
| T13 | UP-CLR-06, 28, Q93 | function | Kỳ T11 (`TotalSubsidyVnd > 0`) đã duyệt cấp 1 và Sở Giao thông Vận tải duyệt | Kỳ chưa `APPROVED`, còn chờ Sở Tài chính; Sở Tài chính duyệt thì `APPROVED` | Đạt | SettlementRunSubsidyScenarioTest#T13 a run with subsidy is not APPROVED after the transport department; the Finance department closes it (UP-CLR-06, 28) | 09/12/2026 8f033be |
| T14 | Q11 | function | Tính lại kỳ (`RunVersion` + 1) | Dòng tính cũ `VOID`, đúng một dòng tính mới chưa `VOID` mỗi bảng tính; tổng trợ giá không nhân đôi | Đạt | FreeTicketSubsidyScenarioTest#T14 a recalculation voids the old calculation of the month and writes one new, with the same totals (Q11); SettlementRunSubsidyScenarioTest#T11, T14 a recalculation after the rides exist adds 375,000 FREE_IMPUTED + 9,255 RING1_SUBSIDY = 384,255 as subsidy, gross unchanged, net = gross + subsidy | 09/12/2026 8f033be |
| T15 | srs-08 (hủy kỳ), Q11 | function | Hủy kỳ có trợ giá | Dòng tính của kỳ chuyển `VOID`; kỳ mới của cùng tháng tính được lại | Đạt | FreeTicketSubsidyScenarioTest#T15 voiding the run voids its calculations, so the month can be calculated again by a new run (Q11) | 09/12/2026 8f033be |
| T16 | UP-CLR-02, 11, 18 (hồi quy) | function | Kỳ tháng không có chuyến miễn phí, kỳ có vé lẻ và vé tháng như các test cũ | Số kỳ, sao kê, `InputDataHash` y như trước UNI-99; Sở Tài chính không bị đòi | Đạt | SettlementRunSubsidyScenarioTest#T16 a month without a free ride keeps subsidy 0 on the run and every statement, and the run needs no Finance step (UP-CLR-18 regression) | 09/12/2026 8f033be |

## Unit behaviors

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q15, Q7 | Miễn phí 30.000 m / 3 người; vé tháng 40.000 m / 2 người; giá 250.000 | `valuePerTicketVnd`, `totalVnd` | 125.000 và 375.000 | Q15 (người vận hành chấp nhận) | Nhầm trung bình theo chuyến thay vì theo người; nhầm giá 500.000 |
| U2 | Q7 | Miễn phí 10.000 m / 3 người; vé tháng 40.000 m / 2 người; giá 250.000 | như U1 | 41.666 và 124.998 | Q7: cắt xuống ở bước cuối, tổng = một vé × số người. Số học: 10.000×2×250.000 ÷ (3×40.000) = 41.666,67 | Làm tròn giữa chừng; làm tròn nửa lên; nhân trước khi cắt |
| U3 | Q10 | Có người miễn phí, `monthPersons = 0` | `valuePerTicketVnd` | `AppException` `FREE_SUBSIDY_COHORT_EMPTY` | Q10 | Chia cho 0 hoặc trả 0 im lặng |
| U4 | Q10 | `freePersons = 0` | `totalVnd` | 0 | Q10 | Ném lỗi ở tháng không ai đi miễn phí |
| U5 | Q3a | `base = 3.000`, `perKm = 450`, `6.000 m` | `rideSubsidyVnd` | 5.700 | Q3a, công thức CLAUDE.md | Sai đơn vị mét/km |
| U6 | Q3a, Q3b-1 | `3.000`, `450`, `1.234 m` | `rideSubsidyVnd` | 3.555 (3.555,3 cắt phần lẻ, không làm tròn lên 4.000) | Q3a "không làm tròn lên", Q3b-1 | Dùng quy tắc làm tròn của tiền mặt (lên 1.000) |
| U7 | Q3a | `distanceM` hoặc `baseFareVnd` trống | `rideSubsidyVnd` | `AppException`, không trả 0 | Q3a (không đoán số) | Che dữ liệu thiếu bằng 0 |
| U8 | 00 §5, CLAUDE.md | Vé 300.000, trọng số 651.200 và 250.800 | `DtiAllocationCalculator.splitByWeight` | 216.585 + 83.415 = 300.000 | CLAUDE.md "Mandatory figures" | Chia sai phần dư |
| U9 | Q9, `08` §4.4 | Tổng 375.000, trọng số 651.200 và 250.800 | `splitByWeight` | 270.732 + 104.268 = 375.000 | `08` §4.4: phần dư 1 đ về dòng có phần thập phân lớn nhất (.7073 > .2927) | Mất hoặc dư 1 đ |
| U10 | `08` §4.10, UP-CLR-12 | Hai dòng `PASSENGER_FARE` 1.000 và 500, một dòng trợ giá 375.000 của cùng tổ chức | `SettlementCalculator.calculate` | `gross = 1.500`, `subsidy = 375.000`, `net = 376.500`, `totalSubsidy = 375.000` | `08` §4.10 `Net = Gross + Subsidy − Cash − Deduction` | Gộp trợ giá vào `Gross`; đếm hai lần |
| U11 | UP-CLR-18 (cũ), hồi quy | Không có dòng trợ giá | `calculate` | `subsidy = 0`, các số khác như trước | Các ca đang có của `SettlementCalculatorTest` | Làm hỏng kỳ không có trợ giá |
| U12 | UP-CLR-12, 21 | Dòng trợ giá của tổ chức không có sao kê | `calculate` | `SETTLEMENT_PARTY_MISSING` | Q9 (A) của UNI-66 | Tiền trợ giá nằm ngoài mọi sao kê |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `FreeTicketRevenueCalculatorTest` (U1–U4) | `mvnw -o test -Dtest=...` (env từ `.env` + 2 tên JOURNEY_* đặt tạm) | Đạt 5/5 | 09/12/2026 |
| `Ring1SubsidyCalculatorTest` (U5–U7) | như trên | Đạt 3/3 | |
| `DtiAllocationCalculatorTest` (U8, U9) | như trên | Đạt 10/10 | 216.585 + 83.415; 270.732 + 104.268 |
| `SettlementCalculatorTest` (U10–U12) | như trên | Đạt 19/19 | |
| `ClearingEnumsTest` (RING1_SUBSIDY) | như trên | Đạt 9/9 | |
| Hồi quy `vn.unipass.clearing.*`, `service.calculator.*`, `enums.*`, `SchemaMigrationTest` (V57) | như trên | 601 chạy, 7 lỗi, cả 7 ở `Uni95Journey*Test` (hành trình UNI-95, không đụng code UNI-99) | Chưa kiểm xem lỗi này có sẵn trên `develop` hay do 2 biến JOURNEY_* đặt tạm; người vận hành xác nhận |
