# Plan: UNI-99 — Doanh thu trợ giá cho lượt đi của đối tượng được miễn vé

Nguồn: `SPECS.md` (APPROVED, approve 1 ngày 09/12/2026). Mỗi mục ghi câu hỏi hoặc dòng tài liệu nó bám vào.

## Framework

Spring Boot 3.4, Java 21 (`server/`). Một backend giữ công thức tiền. Không động `frontend/`, `api/`, `mobile/` (Q12: chưa làm màn hình). Không thêm endpoint, nhưng enum `RevenueClass` đổi nên `docs/api/` được sinh lại mới.

Phân công (Q1 a): Tuấn Anh chủ hai bảng `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine`, bảng Vành đai 1 và hàm tính. Kiên chủ phần đưa vào kỳ (`SettlementCalculator`, `SettlementRunServiceImpl`), theo mẫu `PassAllocation` (srs-08 Q81).

## Cách làm, tóm tắt

1. Interface mới `FreeTicketSubsidy` (module Thu). Cho một kỳ `MONTHLY`, nó tính trợ giá của tháng đó, ghi các bảng tính, và trả về các dòng trợ giá cho kỳ.
2. Kỳ (`SettlementRunServiceImpl`) gọi interface đó ở chỗ đang gọi `PassAllocation` và `RideQuery`, đưa dòng trợ giá vào `SettlementCalculator`.
3. `SettlementCalculator` cộng dòng trợ giá vào `SubsidyRevenueVnd` của sao kê và `TotalSubsidyVnd` của kỳ. `GrossRevenueVnd` chỉ gồm tiền hành khách. `NetPayableVnd = Gross + Subsidy − Cash − Deduction` (`08` §4.10).
4. Có `TotalSubsidyVnd > 0` thì phần duyệt hiện có tự đòi thêm Sở Tài chính (UP-CLR-06, 28; đã có mã, không sửa).

## Dữ liệu nguồn (đọc từ `tblRide`, không sửa chỗ ghi chuyến)

| Nhóm | Điều kiện chuyến trong tháng (`BusinessDate`) | Nguồn |
|---|---|---|
| Thẻ miễn phí `FREE_*` | `CoverageType = FREE_ENTITLEMENT`, `FareStatus = COVERED_BY_FREE`, `Status = COMPLETED`, có `PassengerId` | Q3 (b), Q5, Q8; `07` dòng 206 |
| Vành đai 1 | `CoverageType = FREE_ENTITLEMENT`, `FareStatus = WAIVED`, `Status = COMPLETED`, tuyến buýt (`ModeId` buýt) | Q3a; `TapServiceImpl.markRing1Waived`; NQ 68/2026 Điều 8 khoản 1 |
| Người dùng vé tháng (mẫu số) | `CoverageType = TIME_PASS`, vé thuộc sản phẩm `MULTI_MONTH` (phổ thông và ưu tiên), `Status = COMPLETED`, người = `tblRide.PassengerId`, nếu trống thì `tblPassengerTicket.PassengerId` | Q4 (a), Q5 |
| Giá ưu tiên | `tblTicketPrice` của `MULTI_MONTH`, `RiderClass = PRIORITY`, `ValidDuring` chứa ngày đầu tháng. Seed hiện là 250.000 | Q6, Q6a (b) |

Ghi chú diễn giải (người vận hành xem lại ở `approve 4`, không phải câu hỏi chặn):
- A1. Chuyến `OPEN` và `EXIT_INFERRED` bỏ qua cả ở đếm người lẫn ở số mét (Q5 "chuyến OPEN bỏ qua"; `README.md` Q8 "demo không suy luận quên xuống cho miễn phí/RING1").
- A2. "Danh sách ngoại lệ" Vành đai 1 (Q3b-2) = số chuyến `Status = OPEN` có điểm lên `ZoneCode = RING1` trên tuyến `IsSubsidized`, trong ngày hiệu lực, không phải tuyến du lịch (`Ring1WaiverCalculator.qualifiesForRing1Waiver` không có điểm xuống nên dùng riêng điểm lên). Chuyến buýt ví không quẹt ra bị đóng `EXIT_INFERRED` và trừ tiền thường, không nằm trong con số này.
- A3. Giá trị `InputDataHash` của kỳ (UP-CLR-21: chỉ `A:` phân bổ và `R:` chuyến lẻ) giữ nguyên. Nên nếu chuyến miễn phí đổi sau khi tính kỳ, cảnh báo "dữ liệu đã đổi" không bắt được phần trợ giá. Giới hạn này ghi vào overview, ngoài phạm vi UNI-99.

## Functions

| Hàm | Vào | Ra | Lỗi | Bám vào |
|---|---|---|---|---|
| `FreeTicketRevenueCalculator.valuePerTicketVnd(totalFreeM, freePersons, totalMonthM, monthPersons, priorityPriceVnd)` | số nguyên | `floor(totalFreeM × monthPersons × price ÷ (freePersons × totalMonthM))`, tính bằng `BigInteger` | `monthPersons = 0` hoặc `totalMonthM = 0` khi `freePersons > 0` → `AppException` `FREE_SUBSIDY_COHORT_EMPTY`. Đầu vào âm → `IllegalArgumentException` | QĐ 3316 §2.6; Q4, Q5, Q6a, Q7, Q10 |
| `FreeTicketRevenueCalculator.totalVnd(valuePerTicketVnd, freePersons)` | long, int | `value × persons` (`Math.multiplyExact`). `freePersons = 0` → 0 | tràn → `ArithmeticException` | Q7, Q10 |
| `Ring1SubsidyCalculator.rideSubsidyVnd(baseFareVnd, perKmVnd, distanceM)` | `tblRide.BaseFareVnd`, `PerKmVnd`, `DistanceM` | `FareCalculator.fareVnd(..., NONE, 1)`: cắt phần dưới 1 đồng, không làm tròn lên | thiếu một trong ba giá trị → `AppException` (không đoán số) | Q3a, Q3b-1; `FareCalculator.toVnd` |
| `FreeTicketSubsidyImpl.subsidyForRun(runId, periodStart, periodEnd)` | kỳ `MONTHLY` | danh sách `SubsidyLine(orgId, routeId, revenueClass, amountVnd, sourceCalcId)` | kỳ không phải một tháng dương lịch → `SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED` | Q11 |
| `DtiAllocationCalculator.splitByWeight` (có sẵn) | tổng trợ giá, trọng số `Σ FareWeightMilli` theo tuyến | chia phần dư lớn nhất, bằng nhau thì theo `RouteId` | không | Q9; `08` §4.4, §4.6 |
| `SettlementCalculator.calculate(windows, fares, subsidies, parties)` | thêm `List<SubsidyLine>` | thêm dòng `FREE_IMPUTED` / `RING1_SUBSIDY`, `SubsidyRevenueVnd`, `TotalSubsidyVnd` | tổ chức không có sao kê → `SETTLEMENT_PARTY_MISSING` (như dòng khác) | UP-CLR-12, 18; `08` §4.10 |

Quy trình `subsidyForRun` (trong giao dịch của kỳ):
1. Tháng = tháng của `periodStart`. Kỳ `DAILY` không gọi (Q11).
2. Đánh `VOID` mọi dòng tính tháng trước (chưa `VOID`) của tháng này; tính mới (Q11: tính lại kỳ thì tính lại).
3. Khối thẻ miễn phí: gom người, số mét; tính `valuePerTicketVnd`, tổng; ghi `tblFreeTicketMonthlyCalc` (`CohortDefinition = MULTI_MONTH_ALL_USERS`); chia về tuyến theo `Σ FareWeightMilli` của chuyến miễn phí, ghi `tblFreeTicketAllocationLine`; sinh dòng `FREE_IMPUTED`. Không có người miễn phí → ghi một dòng tổng 0, không sinh dòng kỳ (Q10).
4. Khối Vành đai 1: mỗi chuyến `rideSubsidyVnd`, cộng theo (tổ chức, tuyến); ghi `tblRing1SubsidyCalc` kèm số chuyến `OPEN` ngoại lệ, `tblRing1SubsidyLine`; sinh dòng `RING1_SUBSIDY`. Không có chuyến → dòng tổng 0, không sinh dòng kỳ (Q3b-3).
5. Dòng tiền bằng 0 không sinh dòng kỳ (ràng buộc `CK_tblSettlementLine_Amount > 0`).

## Files to change (production)

| Tệp | Việc | Bám vào |
|---|---|---|
| `server/src/main/resources/db/migration/V57__free_ticket_subsidy.sql` (mới) | Tạo `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine` (`08` §4.5, §4.6), `tblRing1SubsidyCalc`, `tblRing1SubsidyLine` (bảng riêng, Q3b-3). Thêm vào `tblSettlementLine`: cột `SourceRing1CalcId uuid`, khóa ngoại cho `SourceFreeCalcId` và `SourceRing1CalcId`, giá trị `RING1_SUBSIDY` vào `CK_tblSettlementLine_Class`, ràng buộc `FREE_IMPUTED`/`RING1_SUBSIDY` ⇒ `STATE_SUBSIDY`. Mỗi tháng chỉ một dòng tính chưa `VOID` cho mỗi bảng tính. Không xóa, không đổi tên cột nào | Q2, Q3b, Q13; schema change rule: chỉ thêm |
| `server/.../entity/FreeTicketMonthlyCalc.java`, `FreeTicketAllocationLine.java`, `Ring1SubsidyCalc.java`, `Ring1SubsidyLine.java` (mới); `entity/SettlementLine.java` | Entity theo bảng; thêm `sourceRing1CalcId` | `unipass-spring-boot`; Hibernate `validate` |
| `enums/RevenueClass.java`; `enums/SubsidyCalcStatus.java` (mới: `CALCULATED`, `VOID`) | Thêm `RING1_SUBSIDY` | Q3b-3 |
| `repository/FreeTicketMonthlyCalcRepository`, `FreeTicketAllocationLineRepository`, `Ring1SubsidyCalcRepository`, `Ring1SubsidyLineRepository`, `SubsidyJdbcRepository` (mới) | Truy vấn gom chuyến theo bảng "Dữ liệu nguồn" | Q3–Q5, Q8, Q9 |
| `domain/clearing/SubsidyLine.java`, `FreeTicketMonthFigures.java` (mới) | Record bất biến, `long` tiền, không số thực | CLAUDE.md |
| `domain/clearing/SettlementCalculation.java` | `LineDraft` thêm `fundingSource`, `sourceFreeCalcId`, `sourceRing1CalcId` | Kiên |
| `service/calculator/FreeTicketRevenueCalculator.java`, `Ring1SubsidyCalculator.java` (mới) | Công thức thuần, kiểm thử không cần Spring | `unipass-backend` |
| `service/calculator/SettlementCalculator.java` | Nhận dòng trợ giá, bỏ `NO_SUBSIDY`; `Gross` chỉ gồm dòng `PASSENGER_FARE` | UP-CLR-12, 18 |
| `service/FreeTicketSubsidy.java`, `service/impl/FreeTicketSubsidyImpl.java` (mới) | Interface Thu và phần thật | Q1 (a) |
| `service/impl/SettlementRunServiceImpl.java` | Gom ba chỗ gọi `calculate` (tính, tính lại, băm dữ liệu) vào một hàm; gọi `subsidyForRun` cho kỳ `MONTHLY`; `writeLines` lấy `fundingSource` và các id nguồn từ dòng nháp; khi hủy kỳ gọi hủy dòng tính | Q11; UP-CLR-12 |
| `service/impl/SettlementLineEnricher.java` | Nhãn hiển thị cho `RING1_SUBSIDY` (`FREE_IMPUTED` đã có) | Q12: chỉ số liệu có sẵn |
| `exception/ErrorCode.java`, `ResponseMessage` | `FREE_SUBSIDY_COHORT_EMPTY`, `SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED` | `unipass-backend` |

Chỉ đọc, không sửa, nhưng phải kiểm lại ở bước 3 vì có thể đọc `SubsidyRevenueVnd` hoặc `Gross`: `OperatorStatementServiceImpl`, `SettlementNotifierImpl`, `SettlementVersionComparator`, `SettlementApprovalCalculator`.

Mọi hàm mới có một dòng chú thích mục đích. Ghi `SystemLogService.log` cho việc tính trợ giá (số tháng, tổng, số chuyến `OPEN` ngoại lệ).

## Tests (bước 4 mới thêm)

| Tệp | Loại |
|---|---|
| `server/src/test/java/vn/unipass/service/calculator/FreeTicketRevenueCalculatorTest.java` | Unit (JUnit 5) |
| `server/src/test/java/vn/unipass/service/calculator/Ring1SubsidyCalculatorTest.java` | Unit |
| `server/src/test/java/vn/unipass/service/calculator/SettlementCalculatorTest.java` (thêm ca) | Unit |
| `server/src/test/java/vn/unipass/service/calculator/DtiAllocationCalculatorTest.java` (đã có ca 216.585 + 83.415; thêm ca chia 375.000) | Unit |
| `server/src/test/java/vn/unipass/clearing/FreeTicketSubsidyScenarioTest.java` | Scenario, cần Postgres |
| `server/src/test/java/vn/unipass/clearing/SettlementRunSubsidyScenarioTest.java` | Scenario |
| `server/src/test/java/vn/unipass/enums/ClearingEnumsTest.java` (thêm `RING1_SUBSIDY` vào danh sách `RevenueClass`) | Unit, đổi theo Q3b-3 |
| `server/src/test/java/vn/unipass/SchemaMigrationTest.java` (không sửa; chạy lại để kiểm V57 giữ luật DeletedAt và CreatedBy, UpdatedBy cuối bảng) | Chạy lại |

Lệnh: `bash scripts/unipass.sh test FreeTicketRevenueCalculatorTest,Ring1SubsidyCalculatorTest,SettlementCalculatorTest,DtiAllocationCalculatorTest,FreeTicketSubsidyScenarioTest,SettlementRunSubsidyScenarioTest` (log ở `server/target/unipass-test.log`). Sau đó chạy lại toàn bộ lớp `clearing` để chắc kỳ cũ không đổi (`SettlementRunScenarioTest`, `SettlementApprovalScenarioTest`, `OperatorStatementScenarioTest`).

Con số bắt buộc (CLAUDE.md): 216.585 + 83.415 = 300.000 (chủ Tuấn Anh) có trong ca U8.

## Docs (bước 4, sau khi test qua)

Ba trang overview cho chức năng:
- `docs/overview/chuong-1-co-so/tuan-anh/uni-99-doanh-thu-tro-gia.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-99-doanh-thu-tro-gia.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-99-doanh-thu-tro-gia.md`

Cập nhật theo Q2 và schema change rule (chỉ thêm), ghi ngày 09/12/2026, UNI-99, người quyết định:
- `docs/database/00-danh-gia-va-pham-vi.md`: đưa bốn bảng vào P0 (hàng "Bù trừ"), bỏ "Vé miễn phí tháng" khỏi cột ngoài P0.
- `docs/database/08-revenue-clearing.md`: bốn bảng mới, `RING1_SUBSIDY`, cột `SourceRing1CalcId`, mục "Nhật ký thay đổi thiết kế".
- `docs/specs/kien/srs-08-bu-tru.md`: viết lại UP-CLR-18; thêm yêu cầu mới và dòng test; Q3 và Q10 của bảng câu hỏi.
- `docs/database/README.md`: Q3 và Q10 đã chốt.
- `.vibe/UNI-99/DELIVERY.md`, mục "Thay đổi thiết kế cần báo team": báo Kiên (chủ `tblSettlementLine`, kỳ bù trừ) và Bảo (chủ `tblRide`, chỉ đọc).

`docs/api/`: sinh lại bằng `node scripts/export-openapi.mjs` vì `RING1_SUBSIDY` thêm vào enum (đã làm 09/12/2026).

Ngoài phạm vi, ghi "designed, not built": bảo hiểm hành khách (Q14), miễn vé ngày lễ Tết (Q16), cảnh báo dữ liệu đổi cho phần trợ giá (A3).
