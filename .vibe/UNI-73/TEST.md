# Tests: UNI-73

Status: `APPROVED` (auto-advance sau `approve 1`)

Mọi số lấy từ `SPECS.md`, `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` hoặc số khóa trong `srs-08` §4. Không tính lại số tiền khóa (216.585 + 83.415 = 300.000, 209.924 + 290.076 = 500.000). Cột Result để trống đến bước 4.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | B3, B4 | function | Kỳ `CALCULATED`, một sao kê `DRAFT` quá 5 ngày kể từ `CalculatedAt`; chạy `autoConfirmOverdueStatements()` | Sao kê `AUTO_CONFIRMED`, `ConfirmedBy` = tài khoản `SYSTEM`, kỳ vẫn `CALCULATED` | Đạt (04/11/2026), ca `UNI-73 T1` |
| T2 | B4 | function | Sao kê `DRAFT` mới 4 ngày 23 giờ | Không đổi | Đạt (04/11/2026), ca `UNI-73 T2` |
| T3 | B4 | function | Sao kê đã `DISPUTED` quá 5 ngày | Không đổi (không tự xác nhận) | Đạt (04/11/2026), ca `UNI-73 T3` |
| T4 | B5 | function | Tính lại kỳ sau 6 ngày, sao kê phiên bản mới `DRAFT`, chạy job ngay | Sao kê mới không tự xác nhận (hạn tính từ lần tính mới) | Đạt (04/11/2026), ca `UNI-73 T4` |
| T5 | B6 | function | Hai sao kê: một `CONFIRMED`, một `AUTO_CONFIRMED`; `submit` | 200, kỳ `PENDING_APPROVAL` | Đạt (04/11/2026), ca `UNI-73 T5` |
| T6 | B6 | function | Một sao kê `DRAFT`; `submit` | 409 `SETTLEMENT_STATEMENTS_NOT_CONFIRMED` | Đạt (04/11/2026) qua ca UNI-67 đã sửa (tải tệp rồi từ chối sao kê) và UNI-73 T13 |
| T7 | B7 | function | Sao kê `AUTO_CONFIRMED`; kế toán gọi `dispute` | 409 `STATEMENT_NOT_DRAFT` | Đạt (04/11/2026), ca `UNI-73 T7` |
| T8 | B7 | function | Sao kê `AUTO_CONFIRMED`; kế toán gọi `confirm` | 409 `STATEMENT_NOT_DRAFT` | Đạt (04/11/2026), ca `UNI-73 T8` |
| T9 | B8 | function | Kỳ có sao kê `CONFIRMED` và `AUTO_CONFIRMED`, hai cấp duyệt xong | Kỳ `APPROVED`, cả hai sao kê `FINAL` | Đạt (04/11/2026), ca `UNI-73 T9` |
| T10 | B9, B10 | function | Đọc sao kê `AUTO_CONFIRMED` và `DRAFT` | `autoConfirmed` đúng; `confirmDeadlineAt` = `CalculatedAt` + 5 ngày | Đạt (04/11/2026), ca `UNI-73 T10` |
| T11 | B11 | function | Tải lên `.docx`, `.xlsx`, `.csv` hợp lệ (≤ 5 MB) vào sao kê `DRAFT` | 201 cho cả ba | Đạt (04/11/2026), ca `UNI-73 T11` |
| T12 | B11 | function | Tải lên `.exe`, `.xlsm`, tệp 6 MB, tệp thứ 6 | 400: `EVIDENCE_FILE_TYPE_UNSUPPORTED`, `EVIDENCE_FILE_TYPE_UNSUPPORTED`, `EVIDENCE_FILE_SIZE_EXCEEDED`, `EVIDENCE_FILE_COUNT_EXCEEDED` | Đạt (04/11/2026) qua ca UNI-67: tệp `.xlsm` (T9), 6 MB, tệp thứ 6 (T10), và `EvidenceValidatorTest` |
| T13 | B12 | function | Kế toán `dispute` có lý do, chưa có tệp | 400 `STATEMENT_DISPUTE_EVIDENCE_REQUIRED`, sao kê vẫn `DRAFT` | Đạt (04/11/2026), ca `UNI-73 T13` |
| T14 | B12 | function | Tải 1 tệp, rồi `dispute` có lý do | 200, `DISPUTED`, tệp giữ nguyên | Đạt (04/11/2026) qua ca UNI-67 đã sửa (tải 1 tệp rồi từ chối) |
| T15 | B13 | function | Tải 0 tệp, `confirm` | 200 `CONFIRMED` (tệp tùy chọn) | Đạt (04/11/2026) qua ca UNI-66/67 hiện có (xác nhận không tệp) |
| T16 | B14 | function | Cấp 1 `reject` có lý do, chưa tải tệp | 400 `APPROVAL_REJECT_EVIDENCE_REQUIRED`, kỳ vẫn `PENDING_APPROVAL` | Đạt (04/11/2026), ca `UNI-73 T16` |
| T17 | B14, B16 | function | Cấp 1 tải 1 tệp rồi `reject` có lý do | 200, kỳ `REJECTED`; danh sách lượt duyệt của lượt `REJECTED` có tệp đó | Đạt (04/11/2026), ca `UNI-73 T17` |
| T18 | B15 | function | Cấp 1 `approve` không tệp; cấp 2 tải 1 tệp rồi `approve` | Cả hai 200; lượt cấp 2 có tệp, lượt cấp 1 không có | Đạt (04/11/2026), ca `UNI-73 T18` |
| T19 | B16 | function | Xóa tệp chờ của chính mình trước quyết định; xóa tệp đã gắn vào lượt duyệt | 200; 409 `EVIDENCE_LOCKED_AFTER_DISPUTE` | Đạt (04/11/2026), ca `UNI-73 T19` |
| T20 | B14 | function | Người lập kỳ gọi tải tệp quyết định | 422 `MAKER_CANNOT_APPROVE` | Đạt (04/11/2026), ca `UNI-73 T20` |
| T21 | B14 | function | Tải tệp quyết định khi kỳ `CALCULATED` | 409 `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` | Đạt (04/11/2026), ca `UNI-73 T21` |
| T22 | B17 | function | Hash đầu vào lệch lúc chờ duyệt | Kỳ `REJECTED` "dữ liệu đầu vào đã đổi", không cần tệp | Đạt (04/11/2026) qua ca UNI-68 hiện có (hash lệch tự `REJECTED`) |
| T23 | B18 | function | Kỳ có phiên bản 1 và 2; `comparisons` mặc định | Chênh lệch theo tổ chức, tuyến và loại doanh thu: số tiền VND (= phiên bản 2 trừ phiên bản 1) | Đạt (04/11/2026), ca `UNI-73 T23` |
| T24 | B18 | function | Kế toán Metro gọi `comparisons` | Chỉ có dòng của Metro | Đạt (04/11/2026), ca `UNI-73 T24` |
| T25 | B18 | function | `comparisons` kỳ chỉ có phiên bản 1, hoặc `fromVersion` không tồn tại | 404 `SETTLEMENT_VERSION_NOT_FOUND` | Đạt (04/11/2026), ca `UNI-73 T25` |
| T26 | B19 | function | Kế toán Transerco gọi `GET /settlement-tasks` khi sao kê của họ `DRAFT` | 1 việc `CONFIRM_STATEMENT` kèm `confirmDeadlineAt`; không thấy việc của Metro | Đạt (04/11/2026), ca `UNI-73 T26` |
| T27 | B19 | function | Người lập, kỳ có sao kê `DISPUTED` | Việc `RECALCULATE` | Đạt (04/11/2026), ca `UNI-73 T27` |
| T28 | B19 | function | Người lập, mọi sao kê `CONFIRMED` hoặc `AUTO_CONFIRMED` | Việc `SUBMIT`, kèm `autoConfirmedStatementNos` | Đạt (04/11/2026), ca `UNI-73 T28` |
| T29 | B19 | function | Người duyệt cấp 1 khi kỳ `PENDING_APPROVAL`; người duyệt cấp 2 cùng lúc | Cấp 1 thấy việc `APPROVE_RUN`; cấp 2 không thấy | Đạt (04/11/2026), ca `UNI-73 T29` |
| T30 | B19 | function | Người lập gọi khi không có việc | Danh sách rỗng, không `null` | Đạt (04/11/2026), ca `UNI-73 T30` |
| T31 | B1 | function | Đăng nhập tài khoản `sgtvt.regulator-approver` duyệt cấp 2 (kỳ không trợ giá) | Kỳ `APPROVED` | Đạt (04/11/2026), ca `UNI-73 T31` |
| T32 | B1 | function | Sau migration: tổ chức `SGTVT` tên "Sở Giao thông Vận tải thành phố Hà Nội", loại `REGULATOR`; không còn mã `SXD` | Đúng | Đạt (04/11/2026), ca `UNI-73 T32` |
| T33 | B2 | function | Cấp 1 duyệt bước 2 | 403 `APPROVAL_POLICY_NOT_MATCHED` (không đổi) | Đạt (04/11/2026) qua ca UNI-68 T9 (đã đổi sang SGTVT) |
| T34 | B20, B21 | function | Chạy lại các ca UNI-66, 67, 68 hiện có (T1–T21 của UNI-68, UNI-67) | Vẫn đạt, trừ các ca `dispute` không tệp (đổi theo B12) | Đạt (04/11/2026): các ca UNI-64..68 và UNI-73 đạt (IamSeed 9, ClearingSchema 74, OperatorStatement 41, SettlementApproval 32, SettlementRun 35) |

## Unit behaviors

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | B4 | `calculatedAt` = 01/11 00:00, 5 ngày | `isOverdue` lúc 06/11 00:00 | `true` | QT §13.2 a2: "5 ngày" | Hạn tính nhầm |
| U2 | B4 | như U1 | `isOverdue` lúc 05/11 23:59 | `false` | QT §13.2 a2 | Sai biên ±1 |
| U3 | B10 | như U1 | `deadline` | 06/11 00:00 | QT §8.1 | Hạn sai |
| U4 | B4 | `days` = 0 hoặc âm | `deadline` | ném lỗi | srs không cho hạn không dương | Cấu hình sai |
| U5 | B11 | `application/pdf`+`.pdf`, `docx`, `xlsx`, `text/csv`+`.csv`, `application/vnd.ms-excel`+`.csv`, `image/png`+`.png`, `image/jpeg`+`.jpg` | `validateContentType` | hợp lệ | QT §13.1 mục 4 | Thiếu loại tệp |
| U6 | B11 | `.xlsm`, `.doc`, `.xls`, `.exe`, MIME khớp nhưng sai đuôi | `validateContentType` | `EVIDENCE_FILE_TYPE_UNSUPPORTED` | QT §13.1 mục 4 | Nhận quá rộng |
| U7 | B11 | 5 MB đúng; 5 MB + 1 | `validateSize` | hợp lệ; lỗi | QT §13.1 mục 4 | Sai biên |
| U8 | B11 | đã có 4 tệp; đã có 5 tệp | `validateCount` | hợp lệ; lỗi | QT §13.1 mục 4 | Sai biên |
| U9 | B18 | từ: Transerco/tuyến A `PASS_PRORATA` 100.000 đ; đến: 120.000 đ | `compare` | từ 100.000, đến 120.000, chênh +20.000 đ; tổng tổ chức chênh +20.000 đ | Phép trừ số nguyên, QT §13.1 mục 5 | Dấu sai, mất tuyến |
| U10 | B18 | tuyến có ở phiên bản 1 nhưng mất ở phiên bản 2; tuyến mới ở phiên bản 2 | `compare` | chênh âm bằng giá trị cũ; chênh dương bằng giá trị mới | như U9 | Bỏ sót dòng |
| U11 | B18 | hai phiên bản giống hệt | `compare` | mọi chênh lệch bằng 0 | như U9 | Báo đổi khi không đổi |
| U12 | B2 | `SettlementApprovalCalculator`: kỳ có trợ giá, chỉ `REGULATOR_APPROVER` duyệt | `isStepFullyApproved(2)` | `false` | srs-08 UP-CLR-28 (không đổi) | Hồi quy |
| U13 | B1 | tên policy test | — | dùng nhãn `AP_SGTVT_STEP2` | QT §13.1 mục 7 | Còn tên cũ |

## Unit-test run

Điền ở bước 4 sau khi các ca trên đạt.

| File | Command | Result | Note |
|---|---|---|---|
| `StatementDeadlineCalculatorTest` (U1–U4, U3 hai ca) | `./mvnw -o -B -Dtest='StatementDeadlineCalculatorTest,SettlementVersionComparatorTest,EvidenceValidatorTest,SettlementApprovalCalculatorTest' test` (từ `server/`, 04/11/2026) | 7 ca đạt | Không cần CSDL |
| `SettlementVersionComparatorTest` (U9–U11) | như trên | 5 ca đạt | Số liệu 100.000 → 120.000, +20.000: lấy từ U9; không có số tiền khóa nào |
| `EvidenceValidatorTest` (U5–U8) | như trên | 22 ca đạt | Có DOCX, XLSX, CSV; `.xlsm`, MIME không khớp bị từ chối |
| `SettlementApprovalCalculatorTest` (U12, U13) | như trên | 17 ca đạt | Nhãn `AP_SGTVT_STEP2` |
| Ca có CSDL T1–T34 (`OperatorStatementScenarioTest`, `SettlementApprovalScenarioTest`, `ClearingSchemaScenarioTest`, `IamSeedScenarioTest`, `SettlementRunScenarioTest`) | `sh ./mvnw -o -B test -Dtest=...` trên cơ sở dữ liệu riêng `unipass_uni73` (Postgres trong Docker, đã xóa sau khi chạy), `SEED_WALLET_DEMO=false`, `SEED_CLEARING_DEMO=false`, `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`, hai biến `STATEMENT_AUTO_CONFIRM_*` truyền trực tiếp | **190 ca đạt** (IamSeed 9, ClearingSchema 74, OperatorStatement 40, SettlementApproval 32, SettlementRun 35); thêm T30 rồi chạy lại `OperatorStatementScenarioTest`: **41 ca đạt** | Đã chạy 04/11/2026. Lần đầu lỗi vì file migration V26 cũ trong `target/classes` (sửa bằng `mvnw clean`), dữ liệu demo trong cơ sở dữ liệu chung (dùng cơ sở dữ liệu riêng, tắt `SEED_CLEARING_DEMO`), phiên đăng nhập hết hạn khi tua đồng hồ (đặt lại đồng hồ), và một lỗi thật: người lập tải tệp quyết định nhận 403 thay vì 422 (sửa quyền endpoint). Cũ: cần Postgres và hai biến `.env` mới `STATEMENT_AUTO_CONFIRM_DAYS`, `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL`. Người dùng chạy `scripts/unipass.sh test`, hoặc quy trình trong bộ nhớ "running-server-tests" (SEED_WALLET_DEMO=false, MSYS2_ENV_CONV_EXCL=API_BASE_PATH) |

## Bổ sung 05/11/2026: quyền đọc kỳ

| Id | Hành vi | Kỳ vọng (nguồn: SPECS §7) | Kết quả |
|---|---|---|---|
| T11 (đổi) | B27 | Người duyệt và kế toán: POST tạo, tính kỳ 403 | Đạt |
| T35 | B23, B24 | Người duyệt, kiểm toán, `FINANCE_VIEWER` đọc kỳ đầy đủ: có tổng, hash, 2 sao kê, 4 dòng | Đạt |
| T36 | B25, Q18 | Kế toán Transerco: không có 5 tổng, hash, người lập, ghi chú; 1 sao kê TRANSERCO; 2 dòng | Đạt |
| T37 | B25, Q19 | Danh sách kế toán 1 kỳ, không có tổng; kỳ nháp 404 | Đạt |

Lệnh: `sh ./mvnw -B -Dtest='SettlementRunScenarioTest,SettlementApprovalScenarioTest,OperatorStatementScenarioTest' test` (CSDL riêng): 38 + 32 + 43, 0 lỗi.
