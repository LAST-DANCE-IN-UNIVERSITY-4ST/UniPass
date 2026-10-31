# Tests: UNI-66

Status: `APPROVED` (auto-advance, covered by `approve 1`, 31/10/2026)

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung: đồng hồ test cố định 31/10/2026 10:00 (+07:00), trừ khi ca ghi khác. "Seeder" = gọi `ClearingDemoSeeder.run()`. Đăng nhập người lập bằng `FMC-003` (Q14 B). `FakeRideQuery` là bean `@Primary`, mặc định rỗng. Số tiền chỉ là số đã chốt (B10, B11, B5); tổng theo tổ chức chỉ so bằng nhau với nguồn (Q13).

## Generated cases

File: `server/src/test/java/vn/unipass/clearing/SettlementRunScenarioTest.java`.

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | B8, Q12 (a) | function | Ngữ cảnh test không bật `unipass.seed.clearing-demo.enabled` | Không có bean `ClearingDemoSeeder`; `tblPassAllocation` trống | Đạt |
| T2 | B9, B10, B11, Q12 (b)–(e) | function | Seeder | 2 tuyến `DEMO-BUS-01` (`BUS_CITY`, mode 1), `DEMO-METRO-01` (`METRO_LINE`, mode 2); 2 vé `DEMO-CLR-300K` (300.000), `DEMO-CLR-500K` (500.000), `MULTI_MONTH`, `STANDARD`, `EXPIRED`, `FINALIZED`; 2 phân bổ `CALCULATED`, `ROUTE_PRORATA`, cửa sổ 01/10–30/10/2026, `TotalWeightMilli` 902.000.000 và 196.500.000; 4 dòng đúng B10, B11 (lượt, mét, đơn giá, `WeightMilli`, `AllocatedAmountVnd` 216.585 / 83.415 / 209.924 / 290.076, tổ chức METRO / TRANSERCO, `RemainderRank` 1 ở dòng buýt). 1 hành khách `NONE`, `UserAccountId` trống; 1 ví `STORED_VALUE` `ACTIVE` gắn hành khách đó; hai vé ghi `TransitAccountId` và `PassengerId` của hai dòng này (Q15). `CreatedBy` = `SYSTEM` | Đạt |
| T3 | B8 | function | Seeder chạy hai lần | Vẫn 2 tuyến, 2 vé, 2 phân bổ, 4 dòng | Đạt |
| T4 | B13, Q14 B | function | Seeder | `tblRide` 0 dòng; `tblSettlementRun` 0 dòng | Đạt |
| T5 | B15, B16, B18, B19, Q5, Q7 (a)(d) | function | `FMC-003` `POST /settlement-runs` `{"periodMonth":"2026-10"}` | 201; `RunNo` `CLR-20261001-001`; `REGULAR`, `MONTHLY`, 2026-10-01 đến 2026-10-31, `RunVersion` 1, `DRAFT`; `InputDataHash` = `"0"×64`; `FormulaVersion` `DTI_QD3316_2025_v1`; năm tổng 0; `CalculatedBy` = `CreatedBy` = `FMC-003`; `CalculatedAt`, `AdjustsRunId` trống | Đạt |
| T6 | B17 | function | Tạo kỳ 2026-10 lần hai | 409 `SETTLEMENT_RUN_ALREADY_EXISTS`; vẫn 1 kỳ | Đạt |
| T7 | Q7 (c) | function | `periodMonth` 2026-11 lúc 31/10/2026 10:00 (+07:00) | 422 `SETTLEMENT_PERIOD_IN_FUTURE`; không có kỳ | Đạt |
| T8 | Q7 (c)(d) | function | `periodMonth` 2026-09 | 201; `RunNo` `CLR-20260901-001`; 2026-09-01 đến 2026-09-30 | Đạt |
| T9 | Q7 (b) | function | Đồng hồ 31/10/2026 17:30 UTC (01/11/2026 00:30 giờ Việt Nam), `periodMonth` 2026-11 | 201 (tháng 11 là tháng hiện tại theo giờ Việt Nam) | Đạt |
| T10 | Q7 (a) | function | `periodMonth` `2026-13`, `202610`, rỗng (ba hàng, có id) | 400 `SETTLEMENT_PERIOD_INVALID` | Đạt |
| T11 | B20, Q11 (c) | function | `FMC-004` (`CLEARING_APPROVER`) gọi tạo, tính, xem, danh sách; kế toán Transerco gọi xem | 403 cả năm lời gọi | Đạt |
| T12 | B22, B26, Q8 (a), Q13 | function | Seeder, tạo kỳ 2026-10, `FMC-003` `POST /settlement-runs/{id}/calculations` | 200, `CALCULATED`. 4 dòng `PASS_PRORATA`, `PASSENGER_FARE`, `CR`, `RunVersion` 1: 216.585 (METRO, `DEMO-METRO-01`, nguồn vé 300K), 83.415 (TRANSERCO, `DEMO-BUS-01`, 300K), 209.924 (TRANSERCO, 500K), 290.076 (METRO, 500K). Σ `PASS_PRORATA` của mỗi tổ chức = Σ `AllocatedAmountVnd` của tổ chức đó trong `tblPassAllocationLine` (so bằng nhau); Σ toàn kỳ = Σ `AllocatedAmountVnd` toàn bộ | Đạt |
| T13 | B27–B30, B33, Q8 (c) | function | Như T12 | 2 sao kê `DRAFT`, `RunVersion` 1: `CLR-20261001-001-TRANSERCO-V1`, `CLR-20261001-001-METRO-V1`; `GrossRevenueVnd` = Σ dòng `CR` của tổ chức (so bằng nhau); `SubsidyRevenueVnd`, `CashCollectedVnd`, `DeductionVnd` = 0; `NetPayableVnd` = `GrossRevenueVnd`; mỗi dòng có `OperatorStatementId` của sao kê cùng tổ chức | Đạt |
| T14 | B21, Q5, Q8 (d) | function | Như T12 | `TotalGrossRevenueVnd` = Σ Gross hai sao kê; `TotalNetPayableVnd` = Σ Net; `TotalSubsidyVnd`, `TotalCashCollectedVnd`, `TotalDeductionVnd` = 0; `CalculatedAt` = đồng hồ; `CalculatedBy` = `FMC-003` | Đạt |
| T15 | B31, Q4 | function | Như T12 | `InputDataHash` = SHA-256 (JDK `MessageDigest`) của chuỗi `A:<id nhỏ>\nA:<id lớn>` của hai phân bổ, UTF-8, hex chữ thường | Đạt |
| T16 | B32, Q1 (d) | function | Như T12 | Hai phân bổ `INCLUDED_IN_SETTLEMENT`, `SettlementRunId` = kỳ | Đạt |
| T17 | Q10 | function | Tính kỳ đã `CALCULATED` lần hai | 409 `SETTLEMENT_RUN_NOT_DRAFT`; vẫn 4 dòng, 2 sao kê | Đạt |
| T18 | Q6 (A) | function | Cấp thêm `CLEARING_OPERATOR` cho `FMC-004`, `FMC-004` tính kỳ do `FMC-003` tạo | 403 `SETTLEMENT_RUN_NOT_MAKER`; kỳ vẫn `DRAFT` | Đạt |
| T19 | §2.1 | function | Tính kỳ với id không có | 404 `SETTLEMENT_RUN_NOT_FOUND` | Đạt |
| T20 | B23, Q8 (b), Q13 | function | Seeder; `FakeRideQuery`: (METRO, `DEMO-METRO-01`, 05/10/2026, 8.595, [101]), (METRO, `DEMO-METRO-01`, 06/10/2026, 18.625, [102]); tính kỳ 2026-10 | Thêm 2 dòng `SINGLE_RIDE`, METRO, `DEMO-METRO-01`, `PASSENGER_FARE`, `CR`: 8.595 ngày 05/10, 18.625 ngày 06/10 (`SourceRideBusinessDate`); `GrossRevenueVnd` của METRO = Σ dòng `CR` của METRO (so bằng nhau) | Đạt |
| T21 | B31, Q4 | function | Như T20 | `InputDataHash` = SHA-256 của `A:<id nhỏ>\nA:<id lớn>\nR:101\nR:102` | Đạt |
| T22 | B27, Q13 | function | Không seeder; `FakeRideQuery`: (METRO, tuyến tạm, 05/10/2026, 8.595, [101]) | Sao kê TRANSERCO có năm số bằng 0; sao kê METRO `GrossRevenueVnd` 8.595; không dòng `PASS_PRORATA` | Đạt |
| T23 | B27, Q4 | function | Không seeder, không chuyến; tính kỳ | 2 sao kê, mọi số 0; năm tổng 0; không dòng kỳ; `InputDataHash` = `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` (SHA-256 chuỗi rỗng) | Đạt |
| T24 | B22, Q1 (b) | function | Seeder; thêm phân bổ `UNALLOCATED_POOL` (`TotalWeightMilli` 0, không dòng) có `WindowEnd` 2026-10-30; tính kỳ | Không dòng kỳ nào trỏ tới phân bổ đó; phân bổ đó `INCLUDED_IN_SETTLEMENT`; id của nó có trong chuỗi băm | Đạt |
| T25 | Q1 (c), §2.1 | function | Seeder; thêm phân bổ `DIRECT_SCOPE_ROUTE` `WindowEnd` 2026-10-30; tính kỳ | 422 `SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED`; kỳ `DRAFT`; 0 dòng, 0 sao kê; mọi phân bổ vẫn `CALCULATED` | Đạt |
| T26 | Q9 (A), §2.1 | function | `FakeRideQuery`: một dòng của tổ chức `FMC` (`IsSettlementParty = false`), 8.595; tính kỳ | 422 `SETTLEMENT_PARTY_MISSING`; kỳ `DRAFT`; 0 dòng, 0 sao kê | Đạt |
| T27 | Q1 (a) | function | Seeder; thêm phân bổ `CALCULATED` `WindowEnd` 2026-11-02, phân bổ `VOID` và `CALCULATING` `WindowEnd` 2026-10-30, phân bổ đã thuộc kỳ 2026-09 (`INCLUDED_IN_SETTLEMENT`, `WindowEnd` 2026-10-30); tính kỳ 2026-10 | Chỉ 4 dòng của hai phân bổ seeder; bốn phân bổ thêm giữ nguyên trạng thái và kỳ | Đạt |
| T28 | Q1 (d) | function | Gọi `TemporaryPassAllocation.markIncluded(kỳ, [id phân bổ VOID])` | `AppException` `SETTLEMENT_ALLOCATION_CHANGED` (409) | Đạt |
| T29 | Q1 (a) | function | Sau T12, gọi `windowsForRun(kỳ, 2026-10-01, 2026-10-31)` | Trả lại hai phân bổ đã thuộc kỳ này, mỗi phân bổ 2 dòng | Đạt |
| T30 | Q11 (b) | function | Sau T12, `GET /settlement-runs/{id}`; `GET` id không có | 200: `run` (`CLR-20261001-001`, `CALCULATED`), 2 `statements` (mã và tên tổ chức), 4 `lines`; 404 `SETTLEMENT_RUN_NOT_FOUND` | Đạt |
| T31 | Q11 (a) | function | Tạo kỳ 2026-09 rồi 2026-10, `GET /settlement-runs?page=0&size=10` | 200, `totalElements` 2, phần tử đầu `CLR-20261001-001`, sau `CLR-20260901-001` | Đạt |
| T32 | B36 | function | Tạo rồi tính kỳ | `tblSystemLog` có một dòng tạo kỳ và một dòng tính kỳ chứa `RunNo` | Đạt |
| T33 | Q1 (d), §2.1 (REVIEW F1 vòng 1: F2) | function | Seeder; trigger chỉ có trong test bỏ qua lệnh đánh dấu cửa sổ 500K (giả lập "phân bổ vừa đổi"); tính kỳ 2026-10 | 409 `SETTLEMENT_ALLOCATION_CHANGED`; kỳ vẫn `DRAFT`, `InputDataHash` vẫn `"0"×64`; 0 dòng, 0 sao kê; không phân bổ nào `INCLUDED_IN_SETTLEMENT` | Đạt |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4. Files: `server/src/test/java/vn/unipass/service/calculator/SettlementNumbersTest.java`, `SettlementCalculatorTest.java`, và một ca cho `NotConnectedRideQuery` trong `SettlementCalculatorTest` (cùng gói kiểm thử giao diện tạm, không Spring).

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | B16 | Ngày 2026-10-01, số thứ tự 1 | `runNo` | `CLR-20261001-001` | srs-08 UP-CLR-23 | Sai mẫu ngày (dùng `yyyyMM`), thiếu số 0 đệm |
| U2 | B16 | Số thứ tự 0 | `runNo` | `IllegalArgumentException` | `TicketNumbers` (bộ đếm từ 1), Q7 (d) | Số kỳ `000` |
| U3 | B28 | `CLR-20261001-001`, `TRANSERCO`, version 1 | `statementNo` | `CLR-20261001-001-TRANSERCO-V1` | srs-08 UP-CLR-23 | Thiếu `V`, sai thứ tự phần |
| U4 | B22, Q8 (a), B10 | `FakePassAllocation` cửa sổ 300.000đ (B10) | `calculate` | 2 dòng `PASS_PRORATA` `CR` `PASSENGER_FARE`: METRO 216.585, TRANSERCO 83.415, nguồn = id phân bổ | 08 §7; `00-danh-gia-va-pham-vi.md` §5 | Chia lại hay làm tròn lại số của Tuấn Anh; sai tổ chức |
| U5 | B22, B11 | `FakePassAllocation` cửa sổ 500.000đ (B11) | `calculate` | TRANSERCO 209.924, METRO 290.076 | 08 §7, Q17 | Như U4 |
| U6 | B26, B30, Q8 (c)(d) | Chỉ cửa sổ 300.000đ, hai tổ chức bù trừ | `calculate` | Sao kê METRO Gross 216.585, TRANSERCO Gross 83.415, Net = Gross, ba số kia 0; tổng kỳ Gross 300.000, Net 300.000, ba tổng kia 0 | `CLAUDE.md` 216.585 + 83.415 = 300.000 | Quên một tổ chức trong tổng; Net trừ sai |
| U7 | B26, Q13 | Cửa sổ 300.000đ và 500.000đ | `calculate` | Σ `PASS_PRORATA` mỗi tổ chức = Σ `allocatedAmountVnd` các dòng phân bổ của tổ chức đó (so bằng nhau) | srs-08 UP-CLR-12 | Mất dòng khi gom |
| U8 | B23, Q8 (b) | `FakeRideQuery`: METRO 8.595 ngày 05/10, METRO 18.625 ngày 06/10 | `calculate` | 2 dòng `SINGLE_RIDE` `CR` `PASSENGER_FARE`, đúng ngày và tuyến, 8.595 và 18.625 | `CLAUDE.md` (8.595, 18.625); Q83 | Gom nhiều ngày thành một dòng; sai ngày nguồn |
| U9 | B33, Q8 (a)(b) | Dòng phân bổ `allocatedAmountVnd` 0; dòng vé lượt cước 0, `rideIds` [7] | `calculate` | Không dòng kỳ 0 đồng; `rideIds` vẫn có 7 | V11 `CK_tblSettlementLine_Amount`; Q8 (b) | Dòng 0 đồng làm DB từ chối; mất id khỏi hash |
| U10 | Q1 (b) | Cửa sổ `UNALLOCATED_POOL` không dòng | `calculate` | Không dòng kỳ; id có trong `acceptedAllocationIds` | srs-08 UP-CLR-11; Q1 (b) | Bỏ sót đánh dấu cửa sổ không đi |
| U11 | Q1 (c) | Cửa sổ `DIRECT_SCOPE_ROUTE` | `calculate` | `AppException` `SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED` | Q1 (c) | Tiền vé tuyến cố định bị bỏ âm thầm |
| U12 | Q9 (A) | Dòng vé lượt của tổ chức không có trong danh sách bù trừ | `calculate` | `AppException` `SETTLEMENT_PARTY_MISSING` | Q9 (A) | Tiền nằm ngoài sao kê |
| U13 | B27 | Không cửa sổ, không chuyến, hai tổ chức | `calculate` | Hai sao kê, năm số 0; không dòng | srs-08 UP-CLR-25 | Thiếu sao kê bằng 0 |
| U14 | B31, Q4 | Hai tập rỗng | `inputDataHash` | `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855` | SHA-256 chuỗi rỗng (FIPS 180-4), Q4 | Băm `null` hay ký tự thừa |
| U15 | B31, Q4 | Phân bổ {b, a} (a < b), không chuyến | `inputDataHash` | Bằng SHA-256 (JDK) của `A:a\nA:b`; bằng kết quả của {a, b} | Q4 | Không sắp xếp; thiếu tiền tố |
| U16 | B31, Q4 | Chuyến {10, 9}, không phân bổ | `inputDataHash` | Bằng SHA-256 (JDK) của `R:9\nR:10` (theo số, không theo chữ) | Q4 | Sắp theo chuỗi (`10` trước `9`) |
| U17 | B4, Q3 (A) | `NotConnectedRideQuery` | `singleRideFares(2026-10-01, 2026-10-31)` | Danh sách rỗng, không ném lỗi | Q3 (A) | Bản tạm chặn tính kỳ |
| U18 | Q9 (A) (REVIEW F1) | Dòng vé lượt 0 đồng của tổ chức không có trong danh sách bù trừ | `calculate` | `AppException` `SETTLEMENT_PARTY_MISSING` | Q9 (A): "dòng … của một tổ chức không có `IsSettlementParty`" thì 422, không trừ dòng 0 đồng | Bỏ qua dòng 0 đồng trước khi kiểm tổ chức |
| U19 | Q9 (A) (REVIEW-2 R1) | Dòng phân bổ 0 đồng (`ROUTE_PRORATA`) của tổ chức không có trong danh sách bù trừ | `calculate` | `AppException` `SETTLEMENT_PARTY_MISSING` | Q9 (A) | Như U18, cho nhánh dòng phân bổ |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `server/src/test/java/vn/unipass/clearing/SettlementRunScenarioTest.java` (T1–T32) | `mvnw -B -Dtest=SettlementRunScenarioTest test` (Git Bash, `.env` nạp trong bộ nhớ, `SEED_WALLET_DEMO=false`, `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`; xem ghi chú) | Đạt 34/34 (T10 ba hàng), 0 lỗi, 0 bỏ qua (31/10/2026) | Lượt đầu hỏng vì môi trường (403 do `ValidFrom` của vai trò seed muộn hơn đồng hồ test cố định); sửa fixture, không sửa số mong đợi, không sửa mã |
| `server/src/test/java/vn/unipass/service/calculator/SettlementCalculatorTest.java` (U4–U17), `SettlementNumbersTest.java` (U1–U3) | `mvnw -B -Dtest=SettlementCalculatorTest,SettlementNumbersTest test` | Đạt 17/17 (31/10/2026) | Không Spring, không DB |
| `server/src/test/java/vn/unipass/clearing/ClearingSchemaScenarioTest.java` (UNI-64, hồi quy) | `mvnw -B -Dtest=SettlementRunScenarioTest,ClearingSchemaScenarioTest test` | Đạt 74/74 (31/10/2026) | 74 là số của riêng lớp `ClearingSchemaScenarioTest` (surefire `tests="74"`); lần chạy chung đó là 108 = 74 + 34 |
| Toàn bộ `server/` | `mvnw -B test` (cùng cách nạp môi trường) | Đạt 562/562, 0 lỗi, 0 bỏ qua (31/10/2026) | Trước T33, U18 |
| Toàn bộ `server/` sau REVIEW vòng 1 | `mvnw -B test` (cùng cách nạp môi trường) | Đạt 564/564, 0 lỗi, 0 bỏ qua (01/11/2026) | 562 + T33 + U18. Log: `server/target/unipass-test-all.log` |
| Sau `REVIEW-2.md` (R1: thêm U19; R2: chỉ chú thích ở `SettlementRunRepository`, `ClearingDemoSeeder`) | `mvnw -B -Dtest=SettlementCalculatorTest,SettlementNumbersTest test` | Đạt 19/19 (16 + 3), biên dịch toàn bộ sạch (01/11/2026) | Vòng sửa 2/3. R2 không đổi hành vi nên không chạy lại kịch bản |
| `docs/api/` sau REVIEW-docs (mô tả 422 `SETTLEMENT_PARTY_MISSING` ghi rõ dòng 0 đồng) | Như lần export trước | `export=ok`, `check=ok` (01/11/2026) | |
| `docs/api/` | Các bước của `scripts/unipass.sh docs` (server tạm cổng 8090, `node scripts/export-openapi.mjs`, rồi `--check`), chạy tay vì lỗi BOM của `.env` | `export=ok`, `check=ok` (01/11/2026) | `chia-duyet.md` thêm nhóm `SettlementRun` (4 endpoint); `openapi.json` thêm 3 đường dẫn, các đường dẫn cũ còn đủ (phần "xóa" trong diff là đổi thứ tự); `README.md` chỉ khác ký tự xuống dòng |
| Sau REVIEW vòng 1 (F1: kiểm tổ chức trước dòng 0 đồng; F2: thêm T33; thêm U18) | `mvnw -B -Dtest=SettlementRunScenarioTest,SettlementCalculatorTest,SettlementNumbersTest,ClearingSchemaScenarioTest test` | Đạt 127/127: kịch bản 35/35, unit 18/18 (15 + 3), UNI-64 74/74 (01/11/2026) | Vòng sửa 1/3. Chỉ đổi thứ tự hai lệnh trong `SettlementCalculator`; không đổi số mong đợi |

Ghi chú môi trường (31/10/2026), không phải lỗi của mã:

1. `scripts/unipass.sh test` dừng ở dòng 1 của `.env`: tệp có BOM UTF-8, `set -e` làm script thoát. Agent không đọc, không sửa `.env`; nạp `.env` như `load_env` nhưng bỏ BOM trong bộ nhớ, không in giá trị nào. Người dùng nên lưu `.env` dạng UTF-8 không BOM.
2. Git Bash đổi `API_BASE_PATH=/api/v1` thành đường dẫn Windows trước khi đưa cho Java (`WebConfig` từ chối). Chạy với `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`, hoặc chạy trong WSL.
3. `.env` đang bật `SEED_WALLET_DEMO=true`: `WalletDemoSeeder` tạo ví khi ngữ cảnh đầu tiên khởi động, rồi `AuthScenarioSupport` không xóa được `tblPassenger` (FK của `tblTransitAccount`), nên mọi lớp test dựa trên `AuthScenarioSupport`, kể cả `ClearingSchemaScenarioTest` cũ, hỏng 100%. Chạy test với `SEED_WALLET_DEMO=false`. Lớp test mới tự đặt `unipass.seed.wallet-demo.enabled=false` bằng `@TestPropertySource`.
