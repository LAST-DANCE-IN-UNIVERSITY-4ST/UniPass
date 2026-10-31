# Spec: UNI-66 — Tính kỳ, kèm bản tạm PassAllocation và seeder

Status: `APPROVED` (31/10/2026, `approve 1`)
Database: `docs/database/08-revenue-clearing.md` §4.3, §4.4, §4.8–§4.10, §6, §7, §8; `docs/database/02-organization-network.md` (`tblOrganization`, `tblRoute`); `docs/database/06-ticket-sales.md` (`tblPassengerTicket`)
P0: có. `tblPassAllocation`, `tblPassAllocationLine`, `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement` thuộc P0 (`00-danh-gia-va-pham-vi.md` §3 dòng 47)

## 1. Behavior

Chỉ ghi câu có nguồn. Phần chưa có nguồn nằm ở §4.

### 1.1 Giao diện với module khác

| # | Hành vi | Nguồn |
|---|---|---|
| B1 | `PassAllocation` (bên cung cấp Tuấn Anh) có hai hàm. Đọc: các dòng phân bổ theo tuyến của những cửa sổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào, hoặc đã thuộc chính kỳ đó khi tính lại: `AllocatedAmountVnd`, `a` (`BoardingsCount`), `b` (`TotalDistanceM`), tổ chức, phương thức. Đánh dấu: ghi `Status = INCLUDED_IN_SETTLEMENT` và `SettlementRunId` cho các phân bổ kỳ đã nhận. Kỳ chỉ đọc, không tính lại | 03-giao-dien-module §2 dòng `PassAllocation`; srs-08 Q81; 08 §4.3 |
| B2 | Kiên viết chữ ký và một bản cài tạm đọc, đánh dấu trên `tblPassAllocation`. Tuấn Anh viết bản thật trong task phân bổ và nhận lại bản tạm | srs-08 §3.1 "Dữ liệu demo", Q81; 00-module-chia §4 |
| B3 | `RideQuery` (bên cung cấp Bảo) có hàm trả cước vé lượt gom theo tổ chức, tuyến và ngày vận hành trong kỳ, kèm các `RideId` | 03-giao-dien-module §2 dòng `RideQuery`; srs-08 Q82, Q83 |
| B4 | Một bản cài tạm của `RideQuery` (cách làm: Q3). Dòng `SINGLE_RIDE` chỉ kiểm bằng bản giả trong test đến khi Bảo xong | Task; srs-08 Q90 |
| B5 | Test dùng `FakePassAllocation` và `FakeRideQuery`, chỉ trả số đã chốt (8.595, 18.625, 216.585 / 83.415, 209.924 / 290.076), không đặt số mới | 03-giao-dien-module §3; 00-module-chia §4; `CLAUDE.md` (bảng số bắt buộc); 08 §7 |
| B6 | Ghi tên hàm, tham số, kết quả và lỗi của hai giao diện vào `docs/specs/architecture/03-giao-dien-module.md` (bước 4, cùng tài liệu của task) | Task; 03-giao-dien-module dòng 7 ("chốt ở PLAN.md của task Jira đầu tiên cần giao diện đó") |
| B7 | Bên dùng chỉ gọi interface ở tầng `service`, không gọi repository hay entity của bên cung cấp | 03-giao-dien-module §3 |

### 1.2 Seeder demo

| # | Hành vi | Nguồn |
|---|---|---|
| B8 | `ClearingDemoSeeder` chỉ chạy khi bật biến môi trường, không nằm trong migration, dùng id cố định, gặp dữ liệu đã có thì bỏ qua | srs-08 §3.1; 03-giao-dien-module §3; Q89 |
| B9 | Seeder tạo tạm 1 tuyến buýt và 1 tuyến metro, vé trong `tblPassengerTicket`, phân bổ và dòng phân bổ của hai bài 300.000đ và 500.000đ | srs-08 §3.1; Q89, Q91 |
| B10 | Bài 300.000đ: dòng metro 44 lượt, 352.000 m, `WeightMilli` 651.200.000 (8.000 và 850), `AllocatedAmountVnd` 216.585; dòng buýt 44 lượt, 264.000 m, `WeightMilli` 250.800.000 (3.000 và 450), `AllocatedAmountVnd` 83.415. Tổng 300.000 | 08 §7; `00-danh-gia-va-pham-vi.md` §5; srs-08 UP-CLR-04 |
| B11 | Bài 500.000đ, một cửa sổ: dòng buýt 20 lượt, 50.000 m, `WeightMilli` 82.500.000, `AllocatedAmountVnd` 209.924; dòng metro 10 lượt, 40.000 m, `WeightMilli` 114.000.000, `AllocatedAmountVnd` 290.076. Tổng 500.000 | 08 §7; srs-08 §4 dòng UP-CLR-04, Q17 |
| B12 | Seeder ghi các số trên như đã chốt, không tính DTi | 03-giao-dien-module §3 ("Công thức chỉ nằm ở bên cung cấp"); srs-08 §1.5 (phân bổ thuộc Tuấn Anh) |
| B13 | Seeder không ghi `tblRide` | srs-08 Q90; 03-giao-dien-module §3 |
| B14 | Báo Tuấn Anh (vé, phân bổ) và Bảo (tuyến tạm) về dữ liệu tạm, ghi ở `DELIVERY.md`. Không cần hỏi trước | srs-08 Q91; 00-module-chia §4 |

### 1.3 Tạo kỳ

| # | Hành vi | Nguồn |
|---|---|---|
| B15 | P0 chỉ có kỳ `MONTHLY`, `RunType = REGULAR`, `AdjustsRunId` luôn NULL. Người lập được tạo kỳ cho tháng hiện tại | srs-08 UP-CLR-24, Q86, Q88; 08 §4.8 |
| B16 | `RunNo` = `CLR-<PeriodStart dạng yyyyMMdd>-<số thứ tự 3 chữ số>`. Kỳ tháng 10/2026 đầu tiên là `CLR-20261001-001` | srs-08 UP-CLR-23, Q85; 08 §4.8 |
| B17 | Mỗi `(PeriodType, PeriodStart)` chỉ có một kỳ `REGULAR` chưa `VOID`. Tạo kỳ thứ hai cho cùng tháng bị từ chối, HTTP 409 | srs-08 UP-CLR-17; 08 §4.8; V20 unique; `unipass-backend` (trùng → 409) |
| B18 | Kỳ mới ở `DRAFT` | srs-08 §3.3; 08 §4.8 máy trạng thái |
| B19 | Kỳ mới có `RunVersion = 1`; sao kê của lần tính đầu có hậu tố `V1` | srs-08 UP-CLR-23 (ví dụ `CLR-20261001-001-TRANSERCO-V1`); 08 §4.8 ("tăng khi tính lại") |
| B20 | Tạo và tính kỳ cần quyền `SETTLEMENT:RUN` (`CLEARING_OPERATOR`) | 08 §8; srs-08 §3.3 ("Người lập (`SETTLEMENT:RUN`)"); V17 |

### 1.4 Tính kỳ

| # | Hành vi | Nguồn |
|---|---|---|
| B21 | Tính kỳ chuyển `DRAFT → CALCULATED`: tính xong dòng kỳ và sao kê, lưu `InputDataHash` | srs-08 §3.3 dòng 1 |
| B22 | Kỳ tháng nhận mọi phân bổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào. Cửa sổ có tổng trọng số 0 (`UNALLOCATED_POOL`) không sinh dòng kỳ | srs-08 UP-CLR-11; 08 §4.3 mục 4, §6 bước 3 |
| B23 | Vé lượt ghi doanh thu trực tiếp cho tuyến của chuyến, không chia DTi. Mỗi (tổ chức, tuyến, ngày vận hành) một dòng `SINGLE_RIDE`, có `SourceRideBusinessDate`, nguồn tiền `PASSENGER_FARE` | srs-08 UP-CLR-02, Q83; 08 §4.9, §6 bước 2 |
| B24 | P0 chỉ sinh `SINGLE_RIDE` và `PASS_PRORATA`. Không sinh `CASH_OFFSET`: `CashCollectedVnd`, `TotalCashCollectedVnd` bằng 0 | 08 §4.9; srs-08 Q11 |
| B25 | Không tính doanh thu vé miễn phí. Chuyến của thẻ miễn phí không sinh dòng kỳ. `TotalSubsidyVnd`, `SubsidyRevenueVnd` bằng 0 | srs-08 UP-CLR-18 |
| B26 | Tổng dòng `PASS_PRORATA` của một tổ chức trong kỳ bằng tổng `AllocatedAmountVnd` của các dòng phân bổ thuộc tổ chức đó trong các phân bổ kỳ nhận. `GrossRevenueVnd` của sao kê bằng tổng dòng kỳ `CR` loại doanh thu của tổ chức | srs-08 UP-CLR-12; 08 §4.10 |
| B27 | Mỗi tổ chức có `IsSettlementParty = true` có một sao kê trong mỗi version của kỳ, kể cả khi mọi số bằng 0. Seed hiện có: TRANSERCO, METRO | srs-08 UP-CLR-25, Q87; 08 §4.10; V17 |
| B28 | `StatementNo` = `<RunNo>-<OrganizationCode>-V<RunVersion>`, ví dụ `CLR-20261001-001-TRANSERCO-V1` | srs-08 UP-CLR-23, Q85 |
| B29 | Sao kê mới ở `DRAFT` | 08 §4.10 ("hệ thống tạo bộ sao kê và dòng kỳ mới ở `DRAFT`"); srs-08 §3.3 |
| B30 | `NetPayableVnd = GrossRevenueVnd + SubsidyRevenueVnd − CashCollectedVnd − DeductionVnd` (công thức đã có, cách áp vào kỳ: Q8) | 08 §4.10; V11 `CK_tblOperatorStatement_Net` |
| B31 | `InputDataHash` là SHA-256 (hex) của các `PassAllocationId` và `RideId` vé lượt mà kỳ nhận, sắp xếp tăng dần (cách ghép chuỗi: Q4) | srs-08 UP-CLR-21, Q82; 08 §4.8 |
| B32 | Kỳ gọi hàm đánh dấu của `PassAllocation` cho các phân bổ đã nhận | srs-08 Q81; 08 §4.3 |
| B33 | Dòng kỳ có `AmountVnd > 0`, ghi `RunVersion` bằng của kỳ, và chỉ gán vào sao kê cùng kỳ, cùng version, cùng tổ chức | V11 `CK_tblSettlementLine_Amount`; V20 trigger (UNI-64 B16, B34) |

### 1.5 API

| # | Hành vi | Nguồn |
|---|---|---|
| B34 | API tạo kỳ, tính kỳ, xem kỳ (đường dẫn và nội dung trả về: Q11) | Task |
| B35 | Mỗi endpoint trả `ApiResponse<T>`, lỗi qua `AppException(ErrorCode)`, có chú thích OpenAPI tiếng Anh, `docs/api/` xuất lại ở bước 4 | `unipass-backend`, `unipass-spring-boot`, `unipass-api-docs` |
| B36 | Tạo kỳ và tính kỳ ghi `tblSystemLog` | `unipass-backend` (Service logging) |

## 2. Out of scope

- Tính lại kỳ (`RunVersion` tăng, sao kê cũ `SUPERSEDED`), xác nhận sao kê, trình duyệt, duyệt, bằng chứng (UP-CLR-13, 14, 20, 22, 26–29): task sau. Xem Q10.
- Sản lượng theo tuyến trên sao kê (UP-CLR-19): không có trong danh sách yêu cầu của task.
- Bản thật của `PassAllocation` (Tuấn Anh) và `RideQuery` (Bảo). Công thức DTi và chia theo tháng (UP-CLR-03..05, 09, 10).
- Dòng tiền mặt, khấu trừ, trợ giá, kỳ `DAILY`, kỳ `ADJUSTMENT` (Q11, UP-CLR-18, Q86, Q88).
- Màn hình (frontend). Task này không có file `frontend/`.
- Số khóa 8.595, 18.625, 216.585 + 83.415, 209.924 + 290.076: chỉ trích, không tính lại.

## 3. Data

| Bảng | Đọc / ghi | Ghi chú |
|---|---|---|
| `tblSettlementRun` | Ghi | Tạo kỳ, tính kỳ |
| `tblSettlementLine` | Ghi | `PASS_PRORATA`, `SINGLE_RIDE` |
| `tblOperatorStatement` | Ghi | Một sao kê mỗi tổ chức bù trừ |
| `tblOrganization` | Đọc | `IsSettlementParty`, `OrganizationCode` |
| `tblPassAllocation`, `tblPassAllocationLine` | Đọc, đánh dấu (bản tạm); seeder ghi | Bảng của Tuấn Anh (Q81, Q91) |
| `tblPassengerTicket` | Seeder ghi | Bảng của Tuấn Anh (Q91) |
| `tblRoute` | Seeder ghi | Bảng của Bảo, tuyến tạm (Q89) |
| `tblRide` | Không đọc, không ghi trong bản tạm (Q3) | Bảng của Bảo (Q90) |
| `tblSystemLog` | Ghi | Nhật ký |

Không bảng hay cột nào bị xóa, đổi tên hay chuyển chủ. Không có migration mới.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | 08 §4.3 (`Status`: `CALCULATING`, `CALCULATED`, `INCLUDED_IN_SETTLEMENT`, `VOID`; `AllocationBucket`: `ROUTE_PRORATA`, `DIRECT_SCOPE_ROUTE`, `UNALLOCATED_POOL`); srs-08 UP-CLR-11; 08 §4.9 (`PASS_DIRECT` để trên giấy) | Hàm đọc của `PassAllocation` trả phân bổ nào? Đề xuất: **(a)** chỉ phân bổ `Status = CALCULATED` và `SettlementRunId` trống, cộng phân bổ `INCLUDED_IN_SETTLEMENT` của chính kỳ này (khi tính lại); bỏ `CALCULATING`, `VOID`. **(b)** Phân bổ `UNALLOCATED_POOL`: kỳ vẫn "nhận" (đưa `PassAllocationId` vào hash và đánh dấu `INCLUDED_IN_SETTLEMENT`) nhưng không sinh dòng kỳ, vì UP-CLR-11 nói "kỳ nhận mọi phân bổ có `WindowEnd` trong kỳ". **(c)** Gặp phân bổ `DIRECT_SCOPE_ROUTE` (P0 không làm `PASS_DIRECT`): tính kỳ báo lỗi 422, không ghi gì, để tiền không bị bỏ sót âm thầm. **(d)** Hàm đánh dấu nhận `SettlementRunId` và danh sách `PassAllocationId`; nếu có phân bổ không còn `CALCULATED` (hay không thuộc kỳ này) thì báo lỗi 409 và cả lần tính bị hủy. Duyệt (a)–(d)? | 31/10/2026: "duyệt (a)–(d), chấp nhận UNALLOCATED_POOL không vào sao kê, [Q5] để sau". Câu hỏi chính sách srs-08 Q5 (tiền của cửa sổ không đi thuộc về ai) vẫn mở, task này không trả lời |
| Q2 | 00-module-chia §4; UNI-64 §2 (không tạo entity cho bảng của Tuấn Anh); `AccountBalanceJdbcRepository` (mẫu SQL trong `repository/`) | Bản tạm `PassAllocation`: một lớp `service/impl/TemporaryPassAllocation` (Spring bean) gọi `repository/PassAllocationJdbcRepository` (SQL bằng `JdbcTemplate`), **không** tạo entity JPA cho `tblPassAllocation`, `tblPassAllocationLine`, để bảng vẫn của Tuấn Anh. Tuấn Anh thay bằng bản thật thì xóa hai lớp này. Được không? | 31/10/2026: "duyệt" |
| Q3 | 03-giao-dien-module §2 (`RideQuery`); srs-08 Q90 ("chỉ kiểm bằng bản giả trong test", seeder không ghi `tblRide`); `NotConnectedNetworkQuery` (bản mặc định từ chối) | Bản tạm `RideQuery` làm gì? **(A)** Trả danh sách rỗng và ghi log WARN "RideQuery chưa nối": kỳ demo không có dòng `SINGLE_RIDE` đến khi Bảo xong; vì seeder không ghi `tblRide` nên đọc bảng cũng ra rỗng. **(B)** Đọc `tblRide` bằng SQL, tự đoán điều kiện (loại `STORED_VALUE`, trạng thái cước nào là đã thu): luật của Bảo, dễ sai. **(C)** Ném lỗi như `NotConnectedNetworkQuery`: tính kỳ thất bại đến khi Bảo xong, demo bị chặn. Đề xuất A. Chữ ký đề xuất: `List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to)`, mỗi dòng `(OrganizationId, RouteId, BusinessDate, FareAmountVnd, List<Long> rideIds)`; chuyến nào được tính (không tiền mặt Q11, không vé miễn phí UP-CLR-18, không vé thời gian) là luật của bên cung cấp | 31/10/2026: "A" |
| Q4 | srs-08 UP-CLR-21, Q82 ("SHA-256 của các `PassAllocationId` và `RideId` vé lượt, sắp xếp tăng dần"); `PassAllocationId` là uuid, `RideId` là bigint (V10) | Tài liệu không nói cách ghép hai loại id thành chuỗi để băm. Đề xuất: danh sách `PassAllocationId` (chuỗi uuid chữ thường) sắp tăng dần, rồi danh sách `RideId` (số thập phân) sắp tăng theo số; mỗi id một dòng, tiền tố `A:` cho phân bổ và `R:` cho chuyến; nối bằng `\n`, mã hóa UTF-8; kết quả là 64 ký tự hex chữ thường. Kỳ không có đầu vào thì băm chuỗi rỗng. Duyệt, hay cách khác? | 31/10/2026: "Q4–Q5: duyệt" |
| Q5 | V11 (`InputDataHash`, `FormulaVersion`, các cột tổng, `CalculatedBy` đều `NOT NULL`, không mặc định); 08 §4.3 (`FormulaVersion` của phân bổ `DTI_QD3316_2025_v1`) | Kỳ mới ở `DRAFT` chưa tính nhưng các cột này bắt buộc. Đề xuất: `InputDataHash` = 64 chữ số `0` (khác hẳn hash của tập rỗng, để biết "chưa tính"); `FormulaVersion` = `DTI_QD3316_2025_v1`; năm cột tổng = 0; `CalculatedBy` = người tạo; `CalculatedAt` trống đến khi tính. Duyệt? | 31/10/2026: "Q4–Q5: duyệt" |
| Q6 | 08 §4.8 (`CalculatedBy`: "Maker — `CLEARING_OPERATOR`"); srs-08 UP-CLR-07 ("Người tạo kỳ không được là người duyệt"); V11 trigger chỉ so `CalculatedBy` | Ai được tính kỳ? **(A)** Chỉ người tạo kỳ; `CalculatedBy` luôn là người tạo, trigger maker ≠ checker của V11 bao luôn UP-CLR-07. Người khác gọi tính thì 403. **(B)** Mọi người có `SETTLEMENT:RUN`; `CalculatedBy` là người tính gần nhất; task duyệt phải kiểm thêm `CreatedBy`. Đề xuất A | 31/10/2026: "A" |
| Q7 | srs-08 UP-CLR-24, Q86 ("được tạo kỳ tháng hiện tại để demo"); 08 §4.1 ("End inclusive"); `LedgerBusinessDate.VIETNAM`; `AppConfig` (`Clock` UTC) | **(a)** Đầu vào: tháng dạng `yyyy-MM` (ví dụ `2026-10`); `PeriodStart` ngày 1, `PeriodEnd` ngày cuối tháng (tính cả ngày đó). **(b)** "Tháng hiện tại" theo giờ Việt Nam (`Asia/Ho_Chi_Minh`). **(c)** Được tạo tháng đã qua và tháng hiện tại; tháng tương lai bị từ chối 422. **(d)** Số thứ tự trong `RunNo` = số kỳ đã có cùng `PeriodStart` (mọi loại, mọi trạng thái) + 1; P0 không hủy kỳ nên thực tế luôn `001`. Duyệt (a)–(d)? | 31/10/2026: "duyệt (a)–(d)" |
| Q8 | `unipass-backend` ("Clearing formulas": hỏi trước khi code công thức chia, bù trừ, cộng tiền); 08 §4.9, §4.10; srs-08 UP-CLR-02, 12, 18, Q11 | **CRITICAL – tiền.** Cách ghi số tiền khi tính kỳ. **(a)** `PASS_PRORATA`: một dòng kỳ cho mỗi `tblPassAllocationLine` có `AllocatedAmountVnd > 0`: `AmountVnd` = `AllocatedAmountVnd` (không đổi), `OrganizationId`, `RouteId` lấy từ dòng phân bổ, `SourcePassAllocationId` = phân bổ, `FundingSource = PASSENGER_FARE`, `Direction = CR`. Dòng 0 đồng bỏ qua (CK `AmountVnd > 0`). Cách khác: gom theo (tổ chức, tuyến), mất `SourcePassAllocationId`. **(b)** `SINGLE_RIDE`: một dòng cho mỗi dòng của `RideQuery` có cước > 0: `AmountVnd` = cước đã gom, `SourceRideBusinessDate` = ngày, `PASSENGER_FARE`, `CR`. **(c)** Sao kê: `GrossRevenueVnd` = Σ dòng `CR` (`PASS_PRORATA` + `SINGLE_RIDE`) của tổ chức; `SubsidyRevenueVnd`, `CashCollectedVnd`, `DeductionVnd` = 0; `NetPayableVnd` = Gross + Subsidy − Cash − Deduction. **(d)** Kỳ: `TotalGrossRevenueVnd` = Σ Gross các sao kê; `TotalSubsidyVnd`, `TotalCashCollectedVnd`, `TotalDeductionVnd` = 0; `TotalNetPayableVnd` = Σ Net các sao kê. Không làm tròn ở bất kỳ bước nào. Duyệt (a)–(d)? | 31/10/2026: "duyệt (a)–(d)" |
| Q9 | srs-08 UP-CLR-25 (sao kê cho tổ chức `IsSettlementParty`); 08 §4.9 (dòng kỳ gom vào sao kê); V20 trigger (dòng chỉ gán vào sao kê cùng tổ chức) | Dòng phân bổ hay dòng vé lượt của một tổ chức **không** có `IsSettlementParty = true` (hoặc không có trong `tblOrganization`) thì sao? **(A)** Tính kỳ báo lỗi 422, không ghi gì, ghi log. **(B)** Vẫn ghi dòng kỳ nhưng không gán sao kê. Đề xuất A, vì B làm tiền nằm ngoài mọi sao kê | 31/10/2026: "A" |
| Q10 | srs-08 §3.3 (tính lại: `CALCULATED`/`REJECTED → DRAFT → CALCULATED`, version tăng, sao kê cũ `SUPERSEDED`); danh sách yêu cầu của task (không có UP-CLR-14, 20, 22) | Task này chỉ làm lần tính đầu (`DRAFT → CALCULATED`, version 1)? Gọi tính kỳ khi kỳ không ở `DRAFT` thì 409. Tính lại để task sau, nhưng chữ ký `PassAllocation` đã nhận "phân bổ thuộc chính kỳ này". Đồng ý? | 31/10/2026: "Q10–Q11: duyệt" |
| Q11 | Task ("API tạo, tính, xem kỳ"); 00-module-chia §6 (màn "Chốt kỳ"); 08 §8 (`SETTLEMENT:READ` có cả kế toán nhà vận hành với `OWN_ORGANIZATION`); `CurrentUserService` (chưa có hàm phạm vi dữ liệu) | **(a)** Đường dẫn: `POST /settlement-runs` (thân `{"periodMonth": "2026-10"}`, trả 201), `POST /settlement-runs/{id}/calculations` (tính), `GET /settlement-runs/{id}` (xem), `GET /settlement-runs` (danh sách mới nhất trước, phân trang `PageResponse`, cho màn chốt kỳ). **(b)** Xem kỳ trả: thông tin kỳ và các tổng; các sao kê của version hiện tại (`StatementNo`, mã và tên tổ chức, năm số tiền, trạng thái); các dòng kỳ của version hiện tại (loại, tổ chức, tuyến, số tiền, phân bổ nguồn hoặc ngày vận hành). **(c)** Quyền xem: task này chỉ mở cho `SETTLEMENT:RUN` (người lập). Mở cho `SETTLEMENT:READ` (người duyệt, kế toán chỉ thấy tổ chức mình) ở task sao kê, khi có lọc phạm vi tổ chức. Nếu mở `SETTLEMENT:READ` ngay mà không lọc thì kế toán Metro thấy sao kê Transerco. Duyệt (a)–(c)? | 31/10/2026: "Q10–Q11: duyệt" |
| Q12 | srs-08 §3.1, Q89, Q91; 08 §7; V03 (`tblRoute.RouteId` identity, `RouteCode` unique, không có cột tổ chức); V18 (sản phẩm tháng `MULTI_MONTH` 500.000đ, không có sản phẩm 300.000đ); `WalletDemoSeeder` | Chi tiết seeder. **(a)** Biến môi trường `SEED_CLEARING_DEMO` → `unipass.seed.clearing-demo.enabled`. **(b)** Tuyến tạm tìm bằng mã cố định `DEMO-BUS-01` (`BUS_CITY`, `ModeId` 1) và `DEMO-METRO-01` (`METRO_LINE`, `ModeId` 2), `ACTIVE`, mở từ 01/10/2026; không ép `RouteId` (cột identity), để không đụng seed mạng lưới của Bảo. Tổ chức của dòng phân bổ: buýt → `TRANSERCO`, metro → `METRO` (V17). **(c)** Hai vé sản phẩm `MULTI_MONTH`, `STANDARD`, không gắn hành khách hay ví; vé bài 300.000đ có `PricePaidVnd` 300.000 dù giá tháng là 500.000 (bài lấy từ ví dụ ACF, không có sản phẩm 300.000đ). Số vé `DEMO-CLR-300K`, `DEMO-CLR-500K`. **(d)** Cả hai vé kích hoạt 01/10/2026, hiệu lực 30 ngày, một cửa sổ 01/10–30/10/2026, nên kỳ tháng 10 nhận cả hai. Vé `EXPIRED`, `AllocationStatus = FINALIZED`. **(e)** Phân bổ: `CALCULATED`, `ROUTE_PRORATA`, `IsProvisional = false`, `FormulaVersion = DTI_QD3316_2025_v1`, `PricePaidVnd` = giá vé, `TotalWeightMilli` 902.000.000 và 196.500.000 (08 §7: tổng 902.000 và 196,5 triệu). `RemainderRank` = 1 cho dòng nhận thêm 1đ (buýt ở cả hai bài, 08 §7), dòng còn lại trống. Duyệt (a)–(e)? | 31/10/2026: "duyệt (a)–(e)" |
| Q12f | Câu trả lời Q12 của người dùng; `StaffSeeder` dòng 46 (`FMC-003`, "Người lập kỳ", `CLEARING_OPERATOR`, email `fmc.clearing-operator@<SEED_STAFF_EMAIL_DOMAIN>`) | (Người dùng thêm, không có trong bảng hỏi ban đầu) | 31/10/2026: "dùng tài khoản CLEARING_OPERATOR seed ở UNI-13". Áp vào đâu: chờ Q14 |
| Q13 | `CLAUDE.md` ("Cite them, never recompute them into new expected values"); srs-08 UP-CLR-12; 08 §7 | Test tổng kỳ. Với cả hai bài trong tháng 10, tổng theo tổ chức là số mới (Transerco 83.415 + 209.924, Metro 216.585 + 290.076). Đề xuất: test **không** đặt số tổng mới; kiểm từng dòng `PASS_PRORATA` bằng đúng số đã chốt (216.585, 83.415, 209.924, 290.076), và kiểm Σ `PASS_PRORATA` mỗi tổ chức **bằng** Σ `AllocatedAmountVnd` đọc từ nguồn (so bằng nhau, không hằng số mới). `FakeRideQuery` trả hai dòng metro 8.595 và 18.625 ở hai ngày khác nhau, nên mỗi dòng `SINGLE_RIDE` là một số đã chốt; `GrossRevenueVnd` kiểm bằng Σ dòng kỳ của tổ chức. Một ca chỉ có dữ liệu Metro để kiểm sao kê Transerco bằng 0 (UP-CLR-25). Duyệt? | 31/10/2026: "duyệt" |
| Q14 | Q12f; `WalletDemoSeeder` (ghi `CreatedBy`, `UpdatedBy` = tài khoản `SYSTEM`); V11 (`tblPassAllocation.CreatedBy` NN); câu Q6 (A: chỉ người tạo kỳ được tính) | "Dùng tài khoản `CLEARING_OPERATOR` seed ở UNI-13" (`FMC-003`) áp vào chỗ nào? **(A)** Seeder ghi `CreatedBy`, `UpdatedBy` của tuyến, vé, phân bổ bằng `FMC-003` thay vì `SYSTEM`. **(B)** Seeder vẫn ghi bằng `SYSTEM` (dữ liệu tạm do hệ thống tạo, như `WalletDemoSeeder`); `FMC-003` là người tạo và tính kỳ trong kịch bản demo và trong test HTTP (đăng nhập bằng email của `FMC-003`), seeder **không** tạo kỳ. **(C)** Seeder tạo luôn kỳ tháng 10 bằng `FMC-003` (kỳ `DRAFT`, chưa tính). Đề xuất B: seeder chỉ tạo dữ liệu đầu vào của Tuấn Anh và Bảo; kỳ phải đi qua API để demo đúng luồng người lập | 31/10/2026: "Q14 duyệt B". Seeder ghi bằng `SYSTEM`, không tạo kỳ; `FMC-003` tạo và tính kỳ trong demo và test HTTP |
| Q15 | V08 trigger `TRG_tblPassengerTicket_Product` ("this product requires an identified holder": `RequiresIdentifiedHolder = true` thì `TransitAccountId` bắt buộc); V18 (cả ba sản phẩm `MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH` đều `RequiresIdentifiedHolder = true`); V07 (`tblTransitAccount.PassengerId` cho phép trống); câu trả lời Q12 (c) "không gắn hành khách hay ví". Phát hiện ở bước 3 | Q12 (c) không chạy được: DB từ chối vé `MULTI_MONTH` không có `TransitAccountId`. Vé demo gắn vào đâu? **(A)** Seeder tạo thêm một ví tạm `STORED_VALUE`, `ACTIVE`, không hành khách, không tài khoản đăng nhập, không số dư (id cố định nhóm `8103`); hai vé gắn vào ví này. **(B)** Seeder tạo một hành khách demo đầy đủ (tài khoản, hồ sơ, ví) như `WalletDemoSeeder`. **(C)** Gắn vào ví của `PAX-02` của `WalletDemoSeeder`; seeder bù trừ chỉ chạy khi `SEED_WALLET_DEMO=true` cũng bật. Đề xuất A: ít dữ liệu nhất, không cần mật khẩu, không phụ thuộc seeder khác. Bảng `tblTransitAccount` của Tuấn Anh, ghi vào phần báo team (Q91) | 31/10/2026: "Q15: chọn D. Hành khách demo không tài khoản đăng nhập, VerificationLevel = NONE, ví STORED_VALUE gắn hành khách, vé ghi cả TransitAccountId và PassengerId, CreatedBy = SYSTEM. Báo Bảo (tblPassenger) và Tuấn Anh (tblTransitAccount, tblPassengerTicket)". Thay Q12 (c) phần "không gắn hành khách hay ví" |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện hay công cụ | | | | SHA-256 bằng `java.security.MessageDigest` (JDK). Spring Data JPA, `JdbcTemplate`, Springdoc đã có |

## 6. Đối chiếu spec

Skill: `unipass-review`. Step 1 sets the verdict to `CHƯA CÓ MÃ` and leaves the trace empty.

Kết luận: `KHỚP SPEC` (bước 4, 01/11/2026, theo `REVIEW.md` vòng 1 của `auto-review`; F1, F2 đã sửa và chạy lại 127/127. Vòng 2 ghi ở `REVIEW-2.md`; vòng đó kết luận khác thì đổi dòng này theo)

Bước 3 (31/10/2026): `CHƯA CHẠY TEST`, đọc tĩnh xong, `mvnw compile` sạch, không Blocker.

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1, B7, Q1 | `service/PassAllocation.java`; `domain/clearing/PassAllocationWindow.java`, `PassAllocationRouteLine.java` | T27, T29 | Khớp khi đọc | Đạt |
| B2, Q1 (a)(d), Q2 | `service/impl/TemporaryPassAllocation.java`; `repository/PassAllocationJdbcRepository.java` (`TAKEABLE`, `markIncluded`) | T16, T27, T28, T29, T33 | Khớp khi đọc | Đạt |
| B3, B4, Q3 (A) | `service/RideQuery.java`; `service/impl/NotConnectedRideQuery.java`; `domain/clearing/SingleRideFare.java` | U17 | Khớp khi đọc | Đạt |
| B5 | `FakePassAllocation`, `FakeRideQuery` (test) | U4–U13, U18, T20–T22, T26 | Viết ở bước 4 | Đạt: chỉ trả số đã chốt (`REVIEW.md` dòng 16) |
| B8–B14, Q12, Q14, Q15 | `database/ClearingDemoSeeder.java`; `application.properties`; `.env.example` | T1–T4 | Khớp khi đọc | Đạt (T1–T4). B14 ghi ở `DELIVERY.md` tại bước 5 |
| B15–B19, Q5, Q7 | `SettlementRunServiceImpl.createMonthlyRun`; `SettlementNumbers.runNo` | T5–T10, U1, U2 | Khớp khi đọc | Đạt |
| B20, Q11 (c) | `SettlementRunController` (`@PreAuthorize SETTLEMENT:RUN` ×4) | T11 | Khớp khi đọc | Đạt |
| B21, B32, Q6, Q10 | `SettlementRunServiceImpl.calculateRun` | T12–T19, T33 | Khớp khi đọc | Đạt |
| B22–B27, B30, Q1 (b)(c), Q8, Q9 | `SettlementCalculator.calculate` (kiểm tổ chức bù trừ trước khi bỏ dòng 0 đồng, REVIEW F1) | T12–T14, T20, T22–T26, U4–U13, U18, U19 | Khớp khi đọc | Đạt |
| B28 | `SettlementNumbers.statementNo` | T13, U3 | Khớp khi đọc | Đạt |
| B31, Q4 | `SettlementCalculator.inputDataHash` | T15, T21, T23, T24, U14–U16 | Khớp khi đọc | Đạt |
| B33 | `SettlementRunServiceImpl.writeStatements`, `writeLines` (sao kê trước, dòng có sẵn id sao kê) | T13 | Khớp khi đọc | Đạt |
| B34, B35, Q11 (a)(b) | `SettlementRunController`; `dto/*/clearing/*`; `SettlementRunMapper`; `OpenApiConfig` | T30, T31; `docs/api/chia-duyet.md` (`export=ok`, `check=ok`) | Khớp khi đọc | Đạt |
| B36 | `systemLogService.log` trong `createMonthlyRun`, `calculateRun` | T32 | Khớp khi đọc | Đạt |
| B6 | `docs/specs/architecture/03-giao-dien-module.md` §2.1 | Đọc tài liệu | Làm ở bước 4 | Đạt khi đọc: chữ ký khớp `PassAllocation.java`, `RideQuery.java` |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt khi đọc: tầng đi xuống (controller → service → calculator/repository), SQL chỉ trong `repository`, công thức cộng chỉ trong `SettlementCalculator`, tiền `long` với `Math.addExact`, mỗi hàm một chú thích, `@Slf4j` và `tblSystemLog`, lỗi qua `ErrorCode`, không bí mật | Đạt (`REVIEW.md` vòng 1: không Blocker, không Major) |
| Logic | Đạt khi đọc: Q1–Q15 có mã tương ứng; không chia, không làm tròn; số khóa chỉ là hằng có nguồn ở seeder | Đạt. F1 sửa: Q9 (A) áp cho mọi dòng, kể cả dòng 0 đồng |
| Ca trong TEST.md | Chưa chạy | Đạt hết T1–T33: `SettlementRunScenarioTest` 35/35 (T10 ba hàng), 01/11/2026. Lần đầu (T1–T32) 34/34, 31/10/2026 |
| Unit test | Chưa chạy | Đạt 19/19: `SettlementCalculatorTest` 16 (U4–U19), `SettlementNumbersTest` 3 (U1–U3), 01/11/2026 (U19 thêm sau `REVIEW-2.md` R1). Hồi quy: `ClearingSchemaScenarioTest` (UNI-64) 74/74; toàn bộ `server/` 564/564 ngày 01/11/2026 (562/562 ngày 31/10 trước khi thêm T33, U18) |

Ghi chú: hai sửa ngay khi đọc tĩnh (trong file của `PLAN.md`): bỏ kiểm "số âm → 400" tự đặt trong calculator (spec không có; số âm do DB `CK_tblSettlementLine_Amount` từ chối, cả lần tính hủy); bỏ `Propagation.SUPPORTS` thừa ở `windowsForRun`.

Ghi chú bước 4:

- F1 (Minor, mã): `SettlementCalculator.addPassLine` và `addSingleRideLine` gọi `requireParty` trước khi bỏ dòng 0 đồng, nên dòng 0 đồng của tổ chức ngoài bù trừ cũng trả 422 `SETTLEMENT_PARTY_MISSING` (Q9 A). Thêm U18. Không đổi số mong đợi nào.
- F2 (Minor, test): thêm T33. Một trigger chỉ có trong test bỏ qua lệnh đánh dấu cửa sổ 500K; tính kỳ trả 409 `SETTLEMENT_ALLOCATION_CHANGED`, kỳ vẫn `DRAFT`, không ghi gì (Q1 d).
- F3 (Minor, tài liệu): điền cột "Kết quả bước 4" và hai dòng "Ca trong TEST.md", "Unit test" ở trên theo `TEST.md` mục "Unit-test run".
- F4 (Minor, tài liệu): chương 3 sửa đường dẫn thành `docs/api/chia-duyet.md`, số lượt chạy theo `TEST.md`, thêm T33, U18 và chép bảng đối chiếu này. Báo cáo surefire `TEST-vn.unipass.clearing.ClearingSchemaScenarioTest.xml` ghi `tests="74"` cho riêng lớp UNI-64 (khớp `.vibe/UNI-64/TEST.md` dòng 128: 74 + 24 + 9 + 9). Vậy 74/74 là số của riêng lớp UNI-64, không phải tổng khi chạy chung.
- Lần chạy sau review (01/11/2026): `SettlementRunScenarioTest,SettlementCalculatorTest,SettlementNumbersTest,ClearingSchemaScenarioTest` đạt 127/127 = 35 + 18 + 74. Vòng sửa 1/3.
- `docs/api`: export và `--check` đạt (01/11/2026), chạy tay từng bước của `scripts/unipass.sh docs` vì `.env` có BOM. Nhóm sinh ra là `docs/api/chia-duyet.md`.
- Môi trường (không phải lỗi của mã), theo `TEST.md`: (1) `.env` có BOM UTF-8 làm `scripts/unipass.sh` dừng ở dòng 1; agent nạp `.env` trong bộ nhớ và bỏ BOM, không in giá trị. Người dùng nên lưu `.env` dạng UTF-8 không BOM. (2) Git Bash đổi `API_BASE_PATH=/api/v1` thành đường dẫn Windows; chạy với `MSYS2_ENV_CONV_EXCL=API_BASE_PATH` hoặc trong WSL. (3) `SEED_WALLET_DEMO=true` làm hỏng mọi lớp dựa trên `AuthScenarioSupport`; chạy test với `SEED_WALLET_DEMO=false`. (4) Fixture test dời `ValidFrom` của vai trò nhân viên seed về 2020 để không muộn hơn đồng hồ test cố định; không sửa số mong đợi, không sửa mã.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| — | | Không có câu hỏi CRITICAL mới ngoài Q15 (đã trả lời) | | | | |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| S1 | Minor | Xác nhận | `SettlementRunServiceImpl.listRuns` (`MAX_PAGE_SIZE` 100) | Q11 (a) không nói giới hạn trang | `size=500` trả 400 `INVALID_KEY`. Là kiểm hình dạng đầu vào, không phải luật nghiệp vụ; đã ghi trong mô tả OpenAPI | Giữ; người dùng sửa nếu muốn giới hạn khác |
| F1 | Minor | Xác nhận, đã sửa | `SettlementCalculator.addPassLine`, `addSingleRideLine` | Q9 (A) | Dòng 0 đồng của tổ chức ngoài bù trừ bị bỏ trước khi kiểm tổ chức, kỳ thành `CALCULATED` | Đã sửa: `requireParty` chạy trước. U18 đạt (`REVIEW.md` F1) |
| F2 | Minor | Xác nhận, đã sửa | `SettlementRunScenarioTest` | Q1 (d) | Chưa có ca kiểm rằng lỗi của `markIncluded` trong `calculateRun` hủy cả lần tính | Đã thêm T33, đạt (`REVIEW.md` F2) |
| F3 | Minor | Xác nhận, đã sửa | `SPECS.md` §6 | `unipass-review` §7 | Cột bước 4 trống trong khi chương 3 đã ghi "Đạt" | Đã điền theo `TEST.md` (`REVIEW.md` F3) |
| F4 | Minor | Xác nhận, đã sửa | Chương 3 `uni-66-tinh-ky.md` | `TEST.md` | Đường dẫn `docs/api/3-chia-duyet.md` không có; số lượt chạy cũ | Đã sửa (`REVIEW.md` F4) |
| R1 | Minor | Xác nhận, đã sửa | `SettlementCalculatorTest` | Q9 (A) | U18 chỉ phủ dòng vé lượt 0 đồng; dòng phân bổ 0 đồng của tổ chức ngoài bù trừ chưa có ca | Thêm U19, đạt (`REVIEW-2.md` R1) |
| R2 | Minor | Xác nhận, đã sửa | `SettlementRunRepository.findAllByOrderByPeriodStartDescCreatedAtDesc`, bốn hàm id của `ClearingDemoSeeder` | `unipass-backend` (mỗi hàm một chú thích) | Thiếu chú thích | Đã thêm (chỉ chú thích, không đổi hành vi) |
| R3 | Minor | Ghi nhận, chưa có ca | `SettlementRunServiceImpl.createMonthlyRun` (bắt `DataIntegrityViolationException`) | UP-CLR-17 | Nhánh 409 khi hai người tạo cùng tháng cùng lúc chưa có test; nhánh này cũng đổi mọi lỗi toàn vẹn khi chèn kỳ thành `SETTLEMENT_RUN_ALREADY_EXISTS` (không tìm thấy đầu vào nào chạm tới hôm nay) | Khoảng trống test đã biết; thêm ca hai luồng ở task tính lại kỳ nếu cần |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Tính lại kỳ (version 2, sao kê cũ `SUPERSEDED`) | Q10 để task sau | Task kế tiếp: `calculateRun` nhận `CALCULATED`/`REJECTED`, tăng `RunVersion`, chuyển sao kê cũ; `windowsForRun` đã nhận phân bổ của chính kỳ | M | Có |
| P2 | Xem kỳ cho người duyệt và kế toán (lọc tổ chức) | Q11 (c) để task sao kê | Thêm `SETTLEMENT:READ` với lọc `OWN_ORGANIZATION` theo `CurrentUserService.currentOrganizationId()` | S | Có |
| P3 | Tổng dòng của cửa sổ `ROUTE_PRORATA` khác giá cửa sổ, hoặc không có dòng | Q1, Q8; 03 §2 chỉ là cam kết của bên cung cấp | `REVIEW.md` P1. Quy tắc tiền: hỏi người dùng trước | S | Có |
| P4 | Bên cung cấp trả số tiền âm: người gọi nhận 500 | Q8 chỉ nói dòng 0 đồng | `REVIEW.md` P2: hỏi có cần `ErrorCode` riêng | S | Có |
| P5 | Số tiền phân bổ đổi sau khi đọc mà hash không thấy | srs-08 Q82; 03 §2.1 | `REVIEW.md` P3: bản thật khóa dòng; băm số tiền cần người dùng quyết | M | Có (khóa) |
| P6 | `periodMonth` không có cận dưới | Q7 (c) | `REVIEW.md` P4: hỏi tháng nhỏ nhất | S | Có |
