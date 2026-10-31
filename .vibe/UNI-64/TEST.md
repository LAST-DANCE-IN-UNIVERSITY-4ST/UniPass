# Tests: UNI-64

Status: `APPROVED` (auto-advance, covered by `approve 1`, 31/10/2026)

Cases below are generated from the spec. Leave Result empty until step 4.

Fixture chung: một kỳ `MONTHLY` `REGULAR` do `FMC-003` lập (`CalculatedBy`), một sao kê Transerco và một dòng kỳ `PASS_PRORATA` của cùng version, chèn bằng SQL trong một giao dịch rồi rollback. "Bị từ chối bởi trigger" = `SQLException` có thông điệp của trigger; CHECK = SQLSTATE `23514`; unique = `23505`; khóa ngoại = `23503`.

## Generated cases

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | B1–B14, "Xong khi" Flyway trên DB trống | function | `SchemaMigrationTest`: Flyway migrate DB trống | Version hiện tại `20`; migrate lần hai không chạy gì (UNI-23 T16 giữ nguyên) | Đạt |
| T2 | B18, B18a | function | Khởi động ứng dụng trên DB mới (`ddl-auto=validate`) | Khởi động được: 6 entity khớp schema sau V20 | Đạt |
| T3 | B12, UP-CLR-28, 08 §4.11 | function | Đọc `tblApprovalPolicy` | Đúng 3 dòng: (`SETTLEMENT_DUAL_CONTROL`, 1, `CLEARING_APPROVER`, `CLEARING_CENTER`, true, `ALWAYS`), (…, 2, `REGULATOR_APPROVER`, `REGULATOR`, true, `ALWAYS`), (…, 2, `FINANCE_APPROVER`, `FINANCE_AUTHORITY`, true, `HAS_SUBSIDY`); `CreatedBy` = `UpdatedBy` = `SYSTEM` | Đạt |
| T4 | B14, UP-IAM-15, 01 §7 dòng 371, 393 | function | Đọc `tblRole`, `tblRolePermission` | 12 vai trò, có `FINANCE_APPROVER` (`GLOBAL`, `ALL`); quyền của `FINANCE_APPROVER` đúng là `SETTLEMENT:READ`, `SETTLEMENT:APPROVE` | Đạt |
| T5 | B17, srs-01 §3.3 dòng 160, Q93e | function | Đọc nhân viên seed | 17 nhân viên; `STC-003` thuộc `STC`, chức danh "Người duyệt trợ giá", email `stc.finance-approver@<SEED_STAFF_EMAIL_DOMAIN>`, vai trò `FINANCE_APPROVER`, `OrganizationId` của grant rỗng (vai trò `GLOBAL`) | Đạt |
| T6 | B1, Q96, Q97 | function | Đặt `Status` kỳ = `LEVEL_1_APPROVED`; rồi đặt `FINALIZED` | `LEVEL_1_APPROVED` nhận; `FINALIZED` → `23514` | Đạt |
| T7 | B2, UP-CLR-17, srs-08 §4 | function | Kỳ `REGULAR` thứ hai cùng (`MONTHLY`, `PeriodStart`) | `23505` | Đạt |
| T8 | B2 | function | Kỳ thứ nhất `VOID`, tạo kỳ `REGULAR` thứ hai cùng tháng | Nhận | Đạt |
| T9 | B6, UP-CLR-14 | function | Sao kê Transerco version 1 và version 2 cùng kỳ (kỳ ở version 2 khi chèn version 2); rồi thêm một sao kê Transerco version 2 nữa | Hai version đầu nhận; bản trùng → `23505` | Đạt |
| T10 | B5, 08 §4.10 | function | Đặt sao kê `CONFIRMED` không có `ConfirmedBy`, `ConfirmedAt` | `23514` | Đạt |
| T11 | B5, UP-CLR-13 | function | Đặt sao kê `DISPUTED` có người, thời điểm, không có `ConfirmComment` | `23514` | Đạt |
| T12 | B22, Q4, UP-CLR-23 | function | `StatementNo` = `CLR-20261001-001-TRANSERCO-V11` | Nhận (31 ký tự, vượt `varchar(30)` cũ) | Đạt |
| T13 | B9, UP-CLR-22, srs-08 §4 | function | Lượt `REJECTED` không có `Comment` | `23514` | Đạt |
| T14 | B10, UP-CLR-28 | function | Hai lượt `APPROVED` cùng (kỳ, `RunVersion`, `ApprovalPolicyId` cấp 1) | Lượt hai → `23505` | Đạt |
| T15 | B10 | function | Lượt `APPROVED` cấp 1 ở version 1; kỳ `REJECTED`, tính lại thành `DRAFT` version 2 (UP-CLR-22); rồi lượt `APPROVED` cấp 1 ở version 2 cùng kỳ. Sửa fixture sau Q14: kỳ đang chờ duyệt không đổi `RunVersion` được nữa | Cả hai nhận (unique theo version) | Đạt |
| T16 | B24, Q8a | function | Lượt duyệt `ApprovalPolicyId` của dòng cấp 1 nhưng `StepNo = 2` | `23503` | Đạt |
| T17 | B25, Q7 | function | Bằng chứng `SizeBytes = 0` | `23514` | Đạt |
| T18 | B25, Q7 | function | Bằng chứng `ContentType = 'application/msword'` (tệp Word; srs-08 §4 UP-CLR-29 lấy ví dụ `.docx`). Sửa đầu vào ở bước 4: tên loại `.docx` dài 71 ký tự, vượt `ContentType varchar(50)` (08 §4.14), DB từ chối bằng lỗi độ dài `22001` trước khi tới CHECK | `23514` | Đạt |
| T19 | B13 | function | Hai bằng chứng cùng `StorageKey` | `23505` | Đạt |
| T20 | B15, UP-CLR-08, Q2 | function | Kỳ `APPROVED`: tăng `TotalGrossRevenueVnd` | Bị từ chối bởi trigger | Đạt |
| T21 | B15, Q2 | function | Kỳ `APPROVED`: đổi `Notes`, rồi `Status → PAYOUT_IN_PROGRESS`, rồi `→ CLOSED` | Cả ba nhận | Đạt |
| T22 | B15, Q2 | function | Kỳ `APPROVED`: `Status → DRAFT` | Bị từ chối bởi trigger | Đạt |
| T23 | B15, Q2b | function | Xóa kỳ `APPROVED` | Bị từ chối bởi trigger | Đạt |
| T24 | B15, Q2 | function | Kỳ `APPROVED`: tăng `GrossRevenueVnd` và `NetPayableVnd` của sao kê cùng 1 (giữ `CK_tblOperatorStatement_Net`) | Bị từ chối bởi trigger | Đạt |
| T25 | B15, Q2c | function | Kỳ `APPROVED`: sao kê `CONFIRMED → FINAL → PAYOUT_SCHEDULED → PAID` | Cả ba bước nhận | Đạt |
| T26 | B15, Q2c | function | Kỳ `APPROVED`: sao kê `FINAL → DISPUTED` | Bị từ chối bởi trigger | Đạt |
| T27 | B15, Q2b | function | Kỳ `APPROVED`: xóa sao kê | Bị từ chối bởi trigger | Đạt |
| T28 | B15, Q2 | function | Kỳ `APPROVED`: sửa `AmountVnd` của dòng kỳ; xóa dòng kỳ (hai ca riêng) | Mỗi ca bị từ chối bởi trigger | Đạt |
| T29 | B16, UP-CLR-20, srs-08 §4 ("Sửa số tiền của sao kê `SUPERSEDED`") | function | Kỳ lên version 2; sao kê version 1 chuyển `SUPERSEDED`, rồi tăng `GrossRevenueVnd` và `NetPayableVnd` cùng 1 | Chuyển `SUPERSEDED` nhận, số tiền và `ConfirmComment` giữ nguyên; bước tăng số bị từ chối bởi trigger | Đạt |
| T30 | B16, Q3a | function | Kỳ lên version 2; sao kê version 1 `DISPUTED → CONFIRMED`; xóa sao kê version 1 (hai ca riêng) | Mỗi ca bị từ chối bởi trigger | Đạt |
| T31 | B16, Q3b | function | Kỳ lên version 2; sửa `AmountVnd` dòng kỳ version 1; xóa dòng kỳ version 1 (hai ca riêng) | Mỗi ca bị từ chối bởi trigger | Đạt |
| T32 | B16, Q3c | function | Kỳ ở version 2; chèn sao kê version 1; chèn dòng kỳ version 1 (hai ca riêng) | Mỗi ca bị từ chối bởi trigger | Đạt |
| T33 | B16, 08 §4.9 ("Gán sau khi gom statement") | function | Kỳ `CALCULATED` version 1; gán `OperatorStatementId` cho dòng kỳ version 1 | Nhận (version hiện tại của kỳ chưa khóa không bị chặn) | Đạt |
| T34 | B18, B19, B20 | function | Lưu qua repository một kỳ, một sao kê, một dòng kỳ, một lượt duyệt, một bằng chứng; đọc lại | Đọc lại đúng enum (`CALCULATED`, `DRAFT`, `PASS_PRORATA`, `PASSENGER_FARE`, `CR`, `APPROVED`) và số tiền `long`; `findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc("SETTLEMENT_DUAL_CONTROL")` trả 3 dòng, `AppliesWhen` là `ALWAYS`, `ALWAYS`, `HAS_SUBSIDY` theo thứ tự cấp | Đạt |
| T35 | B17, UNI-13 Q77 | function | Chạy `StaffSeeder` lần hai (`IamSeedScenarioTest` T12) | Vẫn 17 nhân viên; 17 hash BCrypt (T10) | Đạt |
| T37 | B28, Q12, UP-CLR-08 | function | Kỳ `APPROVED` version 1; chèn sao kê Metro version 1; chèn dòng kỳ version 1 (hai ca riêng) | Mỗi ca bị từ chối bởi trigger | Đạt |
| T36 | §1.1 "Mọi khóa ngoại mới có index", B32 | function | Đọc `pg_indexes` | Có `IX_tblOperatorStatement_ConfirmedBy`, `IX_tblSettlementApproval_PolicyStep`, `IX_tblStatementEvidence_Statement`, `IX_tblStatementEvidence_UploadedBy`, `IX_tblApprovalPolicy_CreatedBy`, `IX_tblApprovalPolicy_UpdatedBy`, `IX_tblSettlementLine_RunVersion`; không còn `IX_tblSettlementLine_Run` | Đạt |

Thêm sau vòng review 1 (`REVIEW.md` F1, F3, F5; Q13, Q14, Q16, Q17):

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T38 | B29, Q13 | function | Dòng kỳ của kỳ đang mở, đổi `SettlementRunId` sang kỳ `APPROVED` | Bị từ chối bởi trigger ("cannot move") | Đạt |
| T39 | B29, Q13 | function | Đổi `SettlementRunId` của sao kê sang kỳ khác | Bị từ chối bởi trigger | Đạt |
| T40 | B29, Q13 | function | Kỳ version 2; hạ `RunVersion` của dòng kỳ version 2 xuống 1 | Bị từ chối bởi trigger | Đạt |
| T41 | B29, Q13, UP-CLR-20 | function | Kỳ version 2; hạ `RunVersion` của kỳ xuống 1 | Bị từ chối bởi trigger ("cannot lower its version from 2 to 1") | Đạt |
| T42 | B30, Q14 | function | Kỳ `CALCULATED`; tăng `GrossRevenueVnd`, `NetPayableVnd` của sao kê `CONFIRMED` | Bị từ chối bởi trigger ("keeps its figures") | Đạt |
| T43 | B30, Q14 | function | Kỳ `CALCULATED`; sao kê `DRAFT → CONFIRMED` kèm `ConfirmedBy`, `ConfirmedAt` | Nhận | Đạt |
| T44 | B30, Q14, 08 §4.9 | function | Kỳ `CALCULATED`; tăng `AmountVnd` của dòng kỳ | Bị từ chối bởi trigger | Đạt |
| T45 | B30, Q14 | function | Dòng kỳ đã gán sao kê Transerco; gán lại sang sao kê Metro | Bị từ chối bởi trigger ("only its statement can be set, once") | Đạt |
| T46 | B30, Q14 | function | Kỳ `LEVEL_1_APPROVED`; tăng `TotalGrossRevenueVnd` | Bị từ chối bởi trigger ("is awaiting approval") | Đạt |
| T47 | B30, Q14 | function | Kỳ `LEVEL_1_APPROVED` → `APPROVED` kèm `Notes` | Nhận | Đạt |
| T48 | B31, Q16 | function | Sửa `Decision`, `Comment` của lượt duyệt; xóa lượt duyệt (hai ca riêng) | Mỗi ca bị từ chối bởi trigger ("append-only") | Đạt |
| T49 | B15, Q2 | function | Kỳ `PAYOUT_IN_PROGRESS`; giảm `TotalNetPayableVnd` | Bị từ chối bởi trigger | Đạt |
| T50 | B15, Q2b | function | Xóa kỳ `CLOSED` | Bị từ chối bởi trigger | Đạt |
| T51 | B15, Q2 | function | Kỳ `APPROVED → CLOSED` (nhảy bước) | Bị từ chối bởi trigger | Đạt |
| T52 | B15, Q2 | function | Kỳ `APPROVED → VOID` | Bị từ chối bởi trigger | Đạt |
| T53 | B15, Q2c | function | Sao kê kỳ `APPROVED`: `PAYOUT_SCHEDULED → PARTIALLY_PAID` | Nhận | Đạt |
| T54 | B15, Q2 | function | Sao kê kỳ `APPROVED`: đổi `ConfirmComment` | Bị từ chối bởi trigger | Đạt |
| T55 | B15, Q2 | function | Qua `SettlementRunRepository.saveAndFlush`: kỳ `CALCULATED → APPROVED → PAYOUT_IN_PROGRESS`, đổi `UpdatedBy` | Nhận; `@UpdateTimestamp`, `@Version` không bị trigger chặn; số tiền giữ nguyên | Đạt |
| T56 | B32, Q17 (F3) | function | Chèn dòng kỳ với `SettlementRunId` không có | `23503` (khóa ngoại), không phải lỗi trigger | Đạt |

T34 dùng thời điểm cố định `2026-10-31T10:00:00+07:00` cho `DecidedAt`, `UploadedAt` (REVIEW F5).

Thêm sau Q18 (REVIEW D1) và cho Q15:

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T57 | B33, Q18 | function | Kỳ `PENDING_APPROVAL`; chèn sao kê Metro | Bị từ chối bởi trigger ("awaiting approval") | Đạt |
| T58 | B33, Q18 | function | Kỳ `LEVEL_1_APPROVED`; chèn dòng kỳ | Bị từ chối bởi trigger | Đạt |
| T59 | B33, Q18 | function | Kỳ chuyển `PENDING_APPROVAL`; xóa sao kê `CONFIRMED` | Bị từ chối bởi trigger | Đạt |
| T60 | B33, Q18, 08 §4.9 | function | Kỳ `CALCULATED`; xóa dòng kỳ version hiện tại | Bị từ chối bởi trigger ("append-only") | Đạt |
| T61 | B16, Q15 (A) | function | Kỳ version 2 `APPROVED`; sao kê version 1 `DISPUTED → SUPERSEDED` | Nhận, số tiền giữ nguyên | Đạt |

Thêm sau vòng review 2 (`REVIEW-2.md` N1, N4; Q19, Q20):

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T62 | B34, Q19 | function | Dòng kỳ của kỳ đang mở gán vào sao kê đã duyệt của kỳ khác | Bị từ chối bởi trigger ("cannot join statement") | Đạt |
| T63 | B34, Q19, UP-CLR-20 | function | Dòng kỳ version 2 gán vào sao kê version 1 `SUPERSEDED` | Bị từ chối bởi trigger | Đạt |
| T64 | B34, Q19 | function | Dòng kỳ Transerco gán vào sao kê Metro cùng kỳ | Bị từ chối bởi trigger | Đạt |
| T65 | B32, Q17 (F2) | function | Kỳ đã commit; kết nối A đổi kỳ sang `APPROVED` chưa commit; kết nối B đặt `lock_timeout = 500ms` rồi chèn dòng kỳ | `55P03`: lệnh ghi của B phải chờ giao dịch duyệt (không có `for share` thì B chèn được vào kỳ sắp duyệt) | Đạt |
| T66 | B11, Q100a | function | Thêm dòng cấu hình trùng (`SETTLEMENT_DUAL_CONTROL`, 1, `CLEARING_APPROVER`) | `23505` | Đạt |
| T67 | B11, Q100a | function | Dòng cấu hình `AppliesWhen = 'NEVER'` | `23514` | Đạt |
| T68 | B13, 08 §5 (RESTRICT) | function | Xóa sao kê còn bằng chứng | `23503` | Đạt |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4. Không có calculator hay service: hành vi đơn vị là enum Java phải khớp đúng danh sách giá trị CHECK của spec, vì `@Enumerated(STRING)` ghi tên hằng vào cột.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | B1 | `SettlementRunStatus` | đọc `values()` | đúng 9 tên: `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED`, `VOID` | 08 §4.8, Q96 | thiếu `LEVEL_1_APPROVED` hoặc thêm `FINALIZED` (Q97) |
| U2 | B20 | `SettlementRunType` | `values()` | `REGULAR`, `ADJUSTMENT` | 08 §4.8 | tên lệch CHECK, ghi kỳ lỗi `23514` |
| U3 | B20 | `SettlementPeriodType` | `values()` | `DAILY`, `MONTHLY` | 08 §4.8 | như U2 |
| U4 | B4 | `OperatorStatementStatus` | `values()` | đúng 8 tên: `DRAFT`, `CONFIRMED`, `DISPUTED`, `SUPERSEDED`, `FINAL`, `PAYOUT_SCHEDULED`, `PAID`, `PARTIALLY_PAID` | 08 §4.10 | thiếu `SUPERSEDED`, sao kê cũ không chuyển được |
| U5 | B20 | `RevenueClass` | `values()` | đúng 7 tên: `SINGLE_RIDE`, `PASS_DIRECT`, `PASS_PRORATA`, `FREE_IMPUTED`, `ADJUSTMENT`, `DEDUCTION`, `CASH_OFFSET` | 08 §4.9 | bỏ `CASH_OFFSET` khỏi enum (Q11 giữ giá trị CHECK) làm đọc dòng cũ lỗi |
| U6 | B20 | `FundingSource` | `values()` | `PASSENGER_FARE`, `STATE_SUBSIDY`, `OPERATOR_CASH_KEPT` | 08 §4.9 | tên lệch CHECK |
| U7 | B20, Q9e | `SettlementDirection` | `values()` | `CR`, `DR` | 08 §4.9 | tên dài hơn `char(2)` hoặc lệch CHECK |
| U8 | B9, B20 | `ApprovalDecision` | `values()` | `APPROVED`, `REJECTED` | 08 §4.12 | tên lệch CHECK |
| U9 | B11, B20 | `ApprovalAppliesWhen` | `values()` | `ALWAYS`, `HAS_SUBSIDY` | 08 §4.11, Q100a | tên lệch `CK_tblApprovalPolicy_AppliesWhen` |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `ClearingSchemaScenarioTest`, `SchemaMigrationTest`, `IamSeedScenarioTest` (T1–T37) | `unipass test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest'` | 75/75 đạt (42 + 24 + 9), 31/10/2026 | Lần 1: 2 ca hỏng do test viết sai, đã sửa test, không sửa số mong đợi: T9 đọc số dòng sau lệnh lỗi (giao dịch đã hủy); T18 đầu vào `.docx` vượt `varchar(50)`, đổi sang `application/msword` (ghi ở dòng T18) |
| `server/src/test/java/vn/unipass/enums/ClearingEnumsTest.java` (U1–U9) | `unipass test 'ClearingEnumsTest'` | 9/9 đạt, 31/10/2026 | |
| Toàn bộ `server/` | `unipass test` | 479/479 đạt, 0 lỗi, 0 bỏ qua, 31/10/2026 | Chạy một lần vì V20 đổi schema dùng chung |
| Sau vòng review 1: `ClearingSchemaScenarioTest`, `SchemaMigrationTest`, `IamSeedScenarioTest`, `ClearingEnumsTest` (T1–T56, U1–U9) | `unipass test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest,ClearingEnumsTest'` | 104/104 đạt (62 + 24 + 9 + 9), 31/10/2026 | V20 sửa theo Q13, Q14, Q16, Q17. T15 sửa fixture (ghi ở dòng T15). Không sửa số mong đợi nào |
| Sau vòng review 1: toàn bộ `server/` | `unipass test` | 499/499 đạt, 0 lỗi, 0 bỏ qua, 31/10/2026 | |
| Sau Q18: bốn lớp của task (T1–T61, U1–U9) | `unipass test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest,ClearingEnumsTest'` | 109/109 đạt (67 + 24 + 9 + 9), 31/10/2026 | Không sửa số mong đợi nào |
| Sau Q18: toàn bộ `server/` | `unipass test` | 504/504 đạt, 0 lỗi, 0 bỏ qua, 31/10/2026 | |
| Sau Q19, Q20: bốn lớp của task (T1–T68, U1–U9) | `unipass test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest,ClearingEnumsTest'` | 116/116 đạt (74 + 24 + 9 + 9), 31/10/2026 | Không sửa số mong đợi nào |
| Sau Q19, Q20: toàn bộ `server/` | `unipass test` | 511/511 đạt, 0 lỗi, 0 bỏ qua, 31/10/2026 | Lần chạy cuối trước `approve 4` |

Môi trường chạy (Windows, Git Bash): `scripts/unipass.sh` dừng ở dòng 1 của `.env` vì file có BOM UTF-8. Lệnh đã chạy làm đúng các bước của `cmd_test` (nạp `.env` vào tiến trình, `docker compose` lấy cổng Postgres, `mvnw test`), thêm ba điều chỉnh chỉ trong tiến trình test: bỏ BOM khi nạp, `MSYS2_ENV_CONV_EXCL=API_BASE_PATH` (Git Bash đổi `/api/v1` thành đường dẫn Windows), `SEED_WALLET_DEMO=false` (giá trị mặc định ở `application.properties`; `.env` máy này bật seeder ví demo, làm `AuthScenarioSupport` của UNI-13 không xóa được hành khách). Không sửa `.env`, không in giá trị nào.
