# Plan: UNI-66 — Tính kỳ, kèm bản tạm PassAllocation và seeder

Status: `APPROVED` (auto-advance, covered by `approve 1`, 31/10/2026)
Spec: `.vibe/UNI-66/SPECS.md` (`APPROVED`)

## 1. Framework

Spring Boot 3.4 (`server/`), Spring Data JPA, `JdbcTemplate`, Springdoc. Skill: `unipass-backend`, `unipass-clean-code`, `unipass-spring-boot`, `unipass-api-docs`. Entity, repository, enum phẳng; DTO trong gói con `clearing` (UNI-64 Q9g). Không migration mới, không màn hình, không thư viện mới (SPECS §5).

Công thức tiền: chỉ cộng các số đã có, không chia, không làm tròn (Q8). Số khóa: bài 216.585 + 83.415 = 300.000 (B10) và 209.924 + 290.076 = 500.000 (B11) đi từ seeder qua kỳ vào sao kê; 8.595 và 18.625 qua `FakeRideQuery` (Q13).

## 2. Hàm

| Hàm | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|
| `PassAllocation.windowsForRun(settlementRunId, periodStart, periodEnd)` | id kỳ, ngày đầu, ngày cuối (tính cả ngày cuối) | `List<PassAllocationWindow>`: phân bổ `CALCULATED` chưa thuộc kỳ nào, hoặc `INCLUDED_IN_SETTLEMENT` của chính kỳ này, có `WindowEnd` trong kỳ; mỗi phân bổ kèm các dòng theo tuyến | — | B1, Q1 (a) |
| `PassAllocation.markIncluded(settlementRunId, passAllocationIds)` | id kỳ, id phân bổ | — | `SETTLEMENT_ALLOCATION_CHANGED` (409) khi số phân bổ đổi được khác số id | B1, B32, Q1 (d) |
| `RideQuery.singleRideFares(from, to)` | hai ngày vận hành (tính cả hai đầu) | `List<SingleRideFare>`: (tổ chức, tuyến, ngày, cước đã gom, các `RideId`) | — | B3, Q3 |
| `SettlementCalculator.calculate(windows, fares, parties)` | phân bổ, cước vé lượt, tổ chức bù trừ (id, mã) | `SettlementCalculation`: dòng kỳ nháp, số của từng sao kê, tổng kỳ, id phân bổ nhận, id chuyến | `SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED` (422), `SETTLEMENT_PARTY_MISSING` (422) | B22–B27, B30, Q1 (b)(c), Q8, Q9 |
| `SettlementCalculator.inputDataHash(allocationIds, rideIds)` | hai tập id | 64 ký tự hex chữ thường | — | B31, Q4 |
| `SettlementNumbers.runNo(periodStart, sequence)` | ngày đầu kỳ, số thứ tự | `CLR-yyyyMMdd-NNN` | `IllegalArgumentException` khi số thứ tự < 1 | B16, Q7 (d) |
| `SettlementNumbers.statementNo(runNo, organizationCode, runVersion)` | | `<RunNo>-<mã>-V<version>` | | B28 |
| `SettlementRunService.createMonthlyRun(request)` | `CreateSettlementRunRequest` (`periodMonth` `yyyy-MM`) | `SettlementRunDetailResponse` (201) | `SETTLEMENT_PERIOD_IN_FUTURE` (422), `SETTLEMENT_RUN_ALREADY_EXISTS` (409) | B15–B19, Q5, Q7 |
| `SettlementRunService.calculateRun(settlementRunId)` | id kỳ | `SettlementRunDetailResponse` | `SETTLEMENT_RUN_NOT_FOUND` (404), `SETTLEMENT_RUN_NOT_MAKER` (403), `SETTLEMENT_RUN_NOT_DRAFT` (409), lỗi của calculator và của `markIncluded` | B21–B33, Q6, Q10 |
| `SettlementRunService.getRun(settlementRunId)` | id kỳ | `SettlementRunDetailResponse` | `SETTLEMENT_RUN_NOT_FOUND` (404) | B34, Q11 (b) |
| `SettlementRunService.listRuns(page, size)` | trang (từ 0), cỡ trang | `PageResponse<SettlementRunSummaryResponse>`, mới nhất trước (`PeriodStart` giảm dần, rồi `CreatedAt` giảm dần) | — | B34, Q11 (a) |

### 2.1 Luật trong `calculateRun` (một giao dịch)

1. Khóa kỳ (`select … for update`), không thấy → 404. Người gọi khác `CreatedBy` → 403 (Q6 A). `Status ≠ DRAFT` → 409 (Q10).
2. `windowsForRun` và `singleRideFares(PeriodStart, PeriodEnd)`. Tổ chức bù trừ: `tblOrganization.IsSettlementParty = true` (B27).
3. `SettlementCalculator.calculate`:
   - Phân bổ `DIRECT_SCOPE_ROUTE` → 422 (Q1 c). Phân bổ `UNALLOCATED_POOL` → nhận (hash, đánh dấu), không dòng (Q1 b).
   - `ROUTE_PRORATA`: mỗi dòng phân bổ có `AllocatedAmountVnd > 0` → một dòng `PASS_PRORATA`, `PASSENGER_FARE`, `CR`, số tiền giữ nguyên, `SourcePassAllocationId` (Q8 a).
   - Mỗi `SingleRideFare` có cước > 0 → một dòng `SINGLE_RIDE`, `PASSENGER_FARE`, `CR`, `SourceRideBusinessDate` (Q8 b). Mọi `RideId` vào hash, kể cả dòng 0 đồng.
   - Dòng của tổ chức không có trong danh sách bù trừ → 422 (Q9 A).
   - Mỗi tổ chức bù trừ một bộ số: Gross = Σ dòng `CR`; Subsidy, Cash, Deduction = 0; Net = Gross + Subsidy − Cash − Deduction (Q8 c). Tổng kỳ: Σ Gross, Σ Net, ba tổng còn lại = 0 (Q8 d). Cộng bằng `Math.addExact`.
4. Ghi sao kê (`DRAFT`, `RunVersion` của kỳ, `StatementNo`) trước, rồi dòng kỳ có sẵn `OperatorStatementId` của tổ chức (trigger V20 B34).
5. Ghi số vào kỳ: tổng, `InputDataHash`, `CalculatedAt` = giờ hiện tại, `Status = CALCULATED`, `UpdatedBy` = người gọi (Q5: `CalculatedBy` giữ người tạo).
6. `markIncluded(runId, id phân bổ nhận)`.
7. `tblSystemLog` một dòng.

Lỗi ở bất kỳ bước nào → cả giao dịch hủy, kỳ vẫn `DRAFT`.

### 2.2 Luật trong `createMonthlyRun`

`periodMonth` sai mẫu → 400 (`SETTLEMENT_PERIOD_INVALID`, qua Jakarta Validation). Tháng sau tháng hiện tại theo `Asia/Ho_Chi_Minh` → 422. `PeriodStart` = ngày 1, `PeriodEnd` = ngày cuối (Q7 a–c). Đã có kỳ `REGULAR` chưa `VOID` cùng `(MONTHLY, PeriodStart)` → 409; trùng lúc ghi (hai lệnh cùng lúc) bắt `DataIntegrityViolationException` của unique V20 → 409 (B17). Số thứ tự = số kỳ cùng `PeriodStart` + 1 (Q7 d). Kỳ mới: `REGULAR`, `MONTHLY`, `RunVersion` 1, `DRAFT`, `InputDataHash` = `"0"×64`, `FormulaVersion` = `DTI_QD3316_2025_v1`, năm tổng = 0, `CalculatedBy` = `CreatedBy` = `UpdatedBy` = người gọi, `CalculatedAt` trống, `AdjustsRunId` trống (B15, B18, B19, Q5). `tblSystemLog` một dòng.

## 3. Files

### 3.1 Production

| File | Việc | Spec |
|---|---|---|
| `server/src/main/java/vn/unipass/service/PassAllocation.java` | Interface hai hàm, Javadoc: bên cung cấp Tuấn Anh, bản tạm, luật đọc Q1 | B1, B7 |
| `server/src/main/java/vn/unipass/service/RideQuery.java` | Interface một hàm, Javadoc: bên cung cấp Bảo, luật chuyến nào được tính thuộc Bảo | B3, B7 |
| `server/src/main/java/vn/unipass/domain/clearing/PassAllocationWindow.java` | Record `(UUID passAllocationId, AllocationBucket bucket, List<PassAllocationRouteLine> lines)` | B1 |
| `server/src/main/java/vn/unipass/domain/clearing/PassAllocationRouteLine.java` | Record `(int routeId, int organizationId, short modeId, int boardingsCount, long totalDistanceM, long allocatedAmountVnd)` | B1 |
| `server/src/main/java/vn/unipass/domain/clearing/SingleRideFare.java` | Record `(int organizationId, int routeId, LocalDate businessDate, long fareAmountVnd, List<Long> rideIds)` | B3 |
| `server/src/main/java/vn/unipass/domain/clearing/SettlementParty.java` | Record `(int organizationId, String organizationCode)` | B27 |
| `server/src/main/java/vn/unipass/domain/clearing/SettlementCalculation.java` | Record kết quả: `List<LineDraft> lines`, `List<StatementFigures> statements`, các tổng kỳ, `Set<UUID> acceptedAllocationIds`, `Set<Long> rideIds`; hai record lồng `LineDraft`, `StatementFigures` | B22–B27 |
| `server/src/main/java/vn/unipass/enums/AllocationBucket.java` | `ROUTE_PRORATA`, `DIRECT_SCOPE_ROUTE`, `UNALLOCATED_POOL` (V11 `CK_tblPassAllocation_Bucket`) | Q1 |
| `server/src/main/java/vn/unipass/service/calculator/SettlementCalculator.java` | `calculate`, `inputDataHash` (thuần, `MessageDigest` SHA-256) | B22–B27, B30, B31, Q1, Q4, Q8, Q9 |
| `server/src/main/java/vn/unipass/service/calculator/SettlementNumbers.java` | `runNo`, `statementNo` (thuần, như `TicketNumbers`) | B16, B28 |
| `server/src/main/java/vn/unipass/repository/PassAllocationJdbcRepository.java` | SQL đọc phân bổ và dòng (một câu, join) và câu `update … set Status = 'INCLUDED_IN_SETTLEMENT', SettlementRunId = ?, UpdatedAt, UpdatedBy, RowVersion + 1 where PassAllocationId = any(?) and (SettlementRunId is null and Status = 'CALCULATED' or SettlementRunId = ?)` trả số dòng | B2, Q2 |
| `server/src/main/java/vn/unipass/service/impl/TemporaryPassAllocation.java` | `@Service` bản tạm, gọi `PassAllocationJdbcRepository`; Javadoc "Tuấn Anh thay bằng bản thật thì xóa lớp này và repository" | B2, Q2 |
| `server/src/main/java/vn/unipass/service/impl/NotConnectedRideQuery.java` | `@Service` bản tạm: trả danh sách rỗng, log WARN; Javadoc "Bảo thay bằng bản thật thì xóa" | B4, Q3 (A) |
| `server/src/main/java/vn/unipass/repository/SettlementRunRepository.java` | Thêm `findForUpdate(UUID)` (`@Lock(PESSIMISTIC_WRITE)`), `existsByRunTypeAndPeriodTypeAndPeriodStartAndStatusNot(...)`, `countByPeriodStart(LocalDate)`, `findAllByOrderByPeriodStartDescCreatedAtDesc(Pageable)` | B17, Q7 |
| `server/src/main/java/vn/unipass/repository/OperatorStatementRepository.java` | Thêm `findBySettlementRunIdAndRunVersionOrderByStatementNo(UUID, Short)` | Q11 (b) |
| `server/src/main/java/vn/unipass/repository/SettlementLineRepository.java` | Thêm `findBySettlementRunIdAndRunVersionOrderBySettlementLineId(UUID, Short)` | Q11 (b) |
| `server/src/main/java/vn/unipass/repository/OrganizationRepository.java` | Thêm `findByIsSettlementPartyTrueOrderByOrganizationCode()` | B27 |
| `server/src/main/java/vn/unipass/service/SettlementRunService.java` | Interface bốn hàm | B34 |
| `server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java` | Bốn hàm theo §2.1, §2.2; `@Slf4j`, `SystemLogService`; `Clock` | B15–B36 |
| `server/src/main/java/vn/unipass/dto/request/clearing/CreateSettlementRunRequest.java` | `periodMonth`: `@NotBlank`, `@Pattern("\\d{4}-(0[1-9]\|1[0-2])")`, thông điệp `SETTLEMENT_PERIOD_INVALID`; `@Schema` | Q7 (a) |
| `server/src/main/java/vn/unipass/dto/response/clearing/SettlementRunSummaryResponse.java` | Id, `RunNo`, loại, chu kỳ, `PeriodStart`, `PeriodEnd`, `RunVersion`, `Status`, năm tổng, `InputDataHash`, `CalculatedBy`, `CalculatedAt`, `CreatedAt` | Q11 (a) |
| `server/src/main/java/vn/unipass/dto/response/clearing/SettlementRunDetailResponse.java` | `run` (summary), `statements`, `lines` | Q11 (b) |
| `server/src/main/java/vn/unipass/dto/response/clearing/OperatorStatementResponse.java` | Id, `StatementNo`, `RunVersion`, id, mã, tên tổ chức, năm số tiền, `Status` | Q11 (b) |
| `server/src/main/java/vn/unipass/dto/response/clearing/SettlementLineResponse.java` | Id, id sao kê, id tổ chức, id tuyến, loại, nguồn tiền, chiều, số tiền, phân bổ nguồn, ngày vận hành | Q11 (b) |
| `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java` | MapStruct: entity → ba DTO (tên tổ chức lấy từ map truyền vào) | `unipass-spring-boot` |
| `server/src/main/java/vn/unipass/controller/SettlementRunController.java` | `@RequestMapping("/settlement-runs")`, bốn endpoint §4, `@PreAuthorize("hasAuthority('SETTLEMENT:RUN')")` | B20, B34, B35, Q11 |
| `server/src/main/java/vn/unipass/exception/ErrorCode.java` | Thêm `SETTLEMENT_PERIOD_INVALID` (400), `SETTLEMENT_PERIOD_IN_FUTURE` (422), `SETTLEMENT_RUN_ALREADY_EXISTS` (409), `SETTLEMENT_RUN_NOT_DRAFT` (409), `SETTLEMENT_RUN_NOT_MAKER` (403), `SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED` (422), `SETTLEMENT_PARTY_MISSING` (422), `SETTLEMENT_ALLOCATION_CHANGED` (409). Không sửa mã cũ | §2 |
| `server/src/main/java/vn/unipass/constant/ResponseMessage.java` | Dùng lại `SETTLEMENT_CREATED_SUCCESS` (tạo), `SETTLEMENT_DETAIL_SUCCESS` (xem) đã có; thêm `SETTLEMENT_CALCULATED_SUCCESS`, `SETTLEMENT_LIST_SUCCESS` (sửa ở bước 3: hai thông điệp đã có sẵn trong enum) | B35 |
| `server/src/main/java/vn/unipass/config/OpenApiConfig.java` | Tag `SettlementRun`; nhóm `3-chia-duyet` thêm `base + "/settlement-runs/**"` | B35 |
| `server/src/main/java/vn/unipass/database/ClearingDemoSeeder.java` | `@ConditionalOnProperty(name = "unipass.seed.clearing-demo.enabled", havingValue = "true")`, `CommandLineRunner`, `@Transactional`; §3.3 | B8–B14, Q12, Q14 |
| `server/src/main/resources/application.properties` | `unipass.seed.clearing-demo.enabled=${SEED_CLEARING_DEMO:false}` (như `SEED_WALLET_DEMO`) | Q12 (a) |
| `.env.example` | Thêm `SEED_CLEARING_DEMO=false` cạnh `SEED_WALLET_DEMO` (tệp mẫu, không phải `.env`) | Q12 (a) |

### 3.2 Test (bước 4)

| File | Việc |
|---|---|
| `server/src/test/java/vn/unipass/clearing/FakePassAllocation.java` | Bản giả của `PassAllocation`: trả các cửa sổ test đặt vào (chỉ số đã chốt), ghi lại lời gọi `markIncluded` |
| `server/src/test/java/vn/unipass/clearing/FakeRideQuery.java` | Bản giả của `RideQuery`: trả các dòng test đặt vào (8.595, 18.625), mặc định rỗng |
| `server/src/test/java/vn/unipass/clearing/SettlementRunScenarioTest.java` | Kịch bản trên PostgreSQL thật (`extends AuthScenarioSupport`): seeder thật, `TemporaryPassAllocation` thật, `FakeRideQuery` `@Primary`, HTTP qua `MockMvc`, đăng nhập `FMC-003` (Q14 B). Dọn bảng bù trừ bằng `truncate … cascade` (lệnh `TRUNCATE` không gọi trigger chặn xóa của V20) |
| `server/src/test/java/vn/unipass/service/calculator/SettlementCalculatorTest.java` | Unit, không Spring: `calculate`, `inputDataHash`, đầu vào lấy từ `FakePassAllocation`, `FakeRideQuery` |
| `server/src/test/java/vn/unipass/service/calculator/SettlementNumbersTest.java` | Unit: `runNo`, `statementNo` |

`MutableClock` của `AuthScenarioSupport` đặt giờ cố định 31/10/2026 10:00 (+07:00) cho các ca "tháng hiện tại".

### 3.3 Seeder (`ClearingDemoSeeder`)

Bảng nhóm id cố định (phần thứ tư của UUID, như `WalletDemoSeeder`): `8101` vé, `8102` phân bổ, `8103` ví, `8104` hành khách (Q15). Đã có vé `8101-…01` thì bỏ qua hết. `CreatedBy`/`UpdatedBy` = `SYSTEM` (Q14 B). Ghi bằng `JdbcTemplate` (bảng của người khác, không có entity, Q2).

| Bảng | Dòng | Nguồn |
|---|---|---|
| `tblRoute` | `DEMO-BUS-01` (`BUS_CITY`, `ModeId` 1, "Tuyến buýt tạm (demo bù trừ)"), `DEMO-METRO-01` (`METRO_LINE`, `ModeId` 2, "Tuyến metro tạm (demo bù trừ)"); `IsSubsidized = false`, `OpenedDate` 01/10/2026, `ACTIVE`. Có mã rồi thì dùng lại | Q12 (b) |
| `tblPassenger` | Một hành khách demo "Hành khách demo bù trừ", không tài khoản đăng nhập (`UserAccountId` trống), không email, `VerificationLevel = NONE`, `ACTIVE`, `vi` | Q15 |
| `tblTransitAccount` | Một ví `STORED_VALUE`, `ACTIVE`, gắn hành khách trên, mở 01/10/2026 00:00 (+07:00); không dòng số dư | Q15 |
| `tblPassengerTicket` | `DEMO-CLR-300K` (300.000), `DEMO-CLR-500K` (500.000); `MULTI_MONTH`, `STANDARD`, `TransitAccountId` và `PassengerId` của hai dòng trên, không thẻ (Q15); `EXPIRED`; mua và kích hoạt 01/10/2026 00:00 (+07:00), `ValidFrom` 01/10/2026 00:00, `ValidTo` 30/10/2026 23:59:59 (+07:00); `AllocationStatus = FINALIZED`, cửa sổ 01/10–30/10/2026 | Q12 (c)(d) |
| `tblPassAllocation` | Mỗi vé một dòng: cửa sổ 01/10–30/10/2026, `IsProvisional = false`, `PricePaidVnd` = giá vé, `TotalWeightMilli` 902.000.000 / 196.500.000, `DTI_QD3316_2025_v1`, `ROUTE_PRORATA`, `CALCULATED`, `CalculatedAt` = lúc seed | Q12 (e); 08 §7 |
| `tblPassAllocationLine` | Bài 300.000đ: metro (`DEMO-METRO-01`, METRO, mode 2, 44, 352.000, 8.000, 850, 651.200.000, 216.585, rank trống); buýt (`DEMO-BUS-01`, TRANSERCO, mode 1, 44, 264.000, 3.000, 450, 250.800.000, 83.415, rank 1). Bài 500.000đ: buýt (20, 50.000, 3.000, 450, 82.500.000, 209.924, rank 1); metro (10, 40.000, 8.000, 850, 114.000.000, 290.076, rank trống) | B10, B11, Q12 (e) |

Seeder không ghi `tblRide` (B13), không tạo kỳ (Q14 B). Số là hằng có chú thích nguồn 08 §7, không tính.

## 4. API docs

| Method, path | Tag | Public | Lỗi nghiệp vụ | DTO cần `@Schema` |
|---|---|---|---|---|
| `POST /settlement-runs` (201) | `SettlementRun` | Không, `SETTLEMENT:RUN` | 400 `SETTLEMENT_PERIOD_INVALID`, 409 `SETTLEMENT_RUN_ALREADY_EXISTS`, 422 `SETTLEMENT_PERIOD_IN_FUTURE` | `CreateSettlementRunRequest`, `SettlementRunDetailResponse` |
| `POST /settlement-runs/{settlementRunId}/calculations` (200) | `SettlementRun` | Không, `SETTLEMENT:RUN` | 403 `SETTLEMENT_RUN_NOT_MAKER`, 404 `SETTLEMENT_RUN_NOT_FOUND`, 409 `SETTLEMENT_RUN_NOT_DRAFT`, 409 `SETTLEMENT_ALLOCATION_CHANGED`, 422 `SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED`, 422 `SETTLEMENT_PARTY_MISSING` | `SettlementRunDetailResponse`, `OperatorStatementResponse`, `SettlementLineResponse` |
| `GET /settlement-runs/{settlementRunId}` (200) | `SettlementRun` | Không, `SETTLEMENT:RUN` | 404 `SETTLEMENT_RUN_NOT_FOUND` | như trên |
| `GET /settlement-runs?page=&size=` (200) | `SettlementRun` | Không, `SETTLEMENT:RUN` | — | `SettlementRunSummaryResponse` |

Nhóm Springdoc `3-chia-duyet`. Bước 4: `scripts/unipass.sh docs` đến khi `check=ok`; tệp sinh ra thật (sửa sau export 01/11/2026): `docs/api/openapi.json`, `docs/api/chia-duyet.md`, `docs/api/README.md`.

## 5. Docs owed (bước 4)

| File | Ghi gì |
|---|---|
| `docs/specs/architecture/03-giao-dien-module.md` | §2 dòng `PassAllocation`, `RideQuery`: tên hàm, tham số, kết quả, lỗi; bản tạm và người thay (B6) |
| `docs/specs/kien/00-module-chia.md` | §4: tên interface, bản tạm, seeder `SEED_CLEARING_DEMO` |
| `docs/overview/chuong-1-co-so/kien/uni-66-tinh-ky.md` | Chương 1 |
| `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-66-tinh-ky.md` | Chương 2 |
| `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-66-tinh-ky.md` | Chương 3 |
| `docs/overview/00-muc-luc.md` | Ba dòng mục lục |

Không có thay đổi schema, nên không có dòng nhật ký 08 §9.

## 6. Test command

Từ gốc repo (nạp `.env`, Git Bash hoặc WSL):

```text
scripts/unipass.sh test 'SettlementCalculatorTest,SettlementNumbersTest'
scripts/unipass.sh test SettlementRunScenarioTest
scripts/unipass.sh test
```

Lệnh cuối chạy toàn bộ `server/` để bắt hồi quy (ví dụ `SchemaMigrationTest`, `ClearingSchemaScenarioTest`).
