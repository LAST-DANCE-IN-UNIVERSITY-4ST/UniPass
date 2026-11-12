# Danh sách ca kiểm thử: UNI-88

Kết quả: `Chưa test` cho tới step 4. Task không có số tiền hay công thức mới nên không có số mong đợi mới; các trạng thái, mã lỗi, đếm bản ghi đều lấy từ `SPECS.md`. Hồi quy các lớp clearing sẵn có giữ nguyên số khóa của chúng (8.595 ở ca cước, 216.585 + 83.415 ở ca phân bổ; `CLAUDE.md`), không tính lại.

## Generated cases

| ID | Spec | Loại | Đầu vào | Kết quả mong đợi | Kết quả | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T01 | B1, B2, Q1 | scenario | Công tắc bật. Người giữ `SETTLEMENT:VOID` hủy kỳ `DRAFT` | 200, `data.run.status = VOID`; DB `Status = VOID`; `data.voidable = false` | Đạt | SettlementRunVoidScenarioTest#uni88_t01_voidDraftRun | 13/11/2026 79f9af6 |
| T02 | B4, Q8 | scenario | Kỳ `CALCULATED` có phân bổ `INCLUDED_IN_SETTLEMENT` (dữ liệu demo); hủy kỳ | Mọi phân bổ từng thuộc kỳ về `CALCULATED` và `SettlementRunId` rỗng; số phân bổ nhả bằng số phân bổ trước đó của kỳ | Đạt | SettlementRunVoidScenarioTest#uni88_t02_allocationsAreReleased | 13/11/2026 79f9af6 |
| T03 | B2, Q1 | scenario | Một ca cho mỗi trạng thái: `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED` (hai trạng thái cuối đặt bằng SQL quản trị theo đúng các bước trigger cho phép) | Cả tám trạng thái: 200 và DB `Status = VOID` | Đạt | SettlementRunVoidScenarioTest#uni88_t03_everyStatusCanBeVoided (8 hàng tham số) | 13/11/2026 79f9af6 |
| T04 | B5, Q2 | scenario | Hủy kỳ tháng 10/2026, rồi tạo kỳ thường tháng 10/2026 mới | 201; kỳ mới `DRAFT`, `runNo` khác `runNo` kỳ đã hủy; hai dòng `tblSettlementRun` cùng `PeriodStart`, một `VOID` một `DRAFT` | Đạt | SettlementRunVoidScenarioTest#uni88_t04_monthCanBeOpenedAgain | 13/11/2026 79f9af6 |
| T05 | B5, Q8 | scenario | Sau T04, kỳ mới tính (`calculate`) | Kỳ mới `CALCULATED`, nhận lại đúng tập phân bổ đã nhả ở T02 (`SettlementRunId` = kỳ mới, `INCLUDED_IN_SETTLEMENT`); kỳ đã hủy không còn phân bổ nào | Đạt | SettlementRunVoidScenarioTest#uni88_t05_newRunTakesReleasedAllocations | 13/11/2026 79f9af6 |
| T06 | B2, Q10 | scenario | Hủy kỳ đã `VOID` lần nữa | 422 `SETTLEMENT_RUN_VOIDED`; DB giữ `VOID` | Đạt | SettlementRunVoidScenarioTest#uni88_t06_voidTwice | 13/11/2026 79f9af6 |
| T07 | Q12 A | scenario | Kỳ `REGULAR` đã `APPROVED`, có kỳ `ADJUSTMENT` (đặt bằng SQL quản trị) chưa `VOID` có `AdjustsRunId` = kỳ đó; hủy kỳ gốc | 422 `SETTLEMENT_RUN_HAS_ADJUSTMENT`; trạng thái và phân bổ của kỳ gốc không đổi | Đạt | SettlementRunVoidScenarioTest#uni88_t07_adjustmentBlocksVoid | 13/11/2026 79f9af6 |
| T08 | Q12 A | scenario | Như T07 nhưng kỳ `ADJUSTMENT` đã `VOID` | 200, kỳ gốc `VOID` | Đạt | SettlementRunVoidScenarioTest#uni88_t08_voidAdjustmentDoesNotBlock | 13/11/2026 79f9af6 |
| T09 | B7, Q6 | scenario | Công tắc tắt (`unipass.clearing.void-enabled=false`), người giữ quyền hủy | 403 `SETTLEMENT_RUN_VOID_DISABLED`; DB trạng thái không đổi | Đạt | SettlementRunVoidDisabledScenarioTest#uni88_t09_switchOffRefuses | 13/11/2026 79f9af6 |
| T10 | B8, Q7 | scenario | Người không giữ `SETTLEMENT:VOID` (người duyệt cấp 1, kế toán nhà vận hành, kiểm toán) hủy kỳ | 403; DB trạng thái không đổi | Đạt | SettlementRunVoidScenarioTest#uni88_t10_withoutPermissionForbidden (4 hàng tham số) | 13/11/2026 79f9af6 |
| T11 | B8, Q7 | scenario | Một người giữ `SETTLEMENT:VOID` khác người đã lập kỳ hủy kỳ | 200 (không cần là người lập kỳ đó) | Đạt | SettlementRunVoidScenarioTest#uni88_t11_anyHolderCanVoid | 13/11/2026 79f9af6 |
| T12 | B9, Q11 | scenario | Trên kỳ `VOID`: gọi `allocation-jobs`, `calculations`, `recalculations`, `submit`, `approve`, `reject`, tải lên và xóa tệp quyết định; trên sao kê của kỳ: xác nhận, từ chối, tải lên và xóa tệp | Mọi lệnh: 422 `SETTLEMENT_RUN_VOIDED`; DB không có hàng mới, không đổi trạng thái | Đạt | SettlementRunVoidScenarioTest#uni88_t12_writesAreRefused (12 hàng tham số) | 13/11/2026 79f9af6 |
| T13 | B2, Q2 | scenario | Hủy kỳ `CALCULATED` đã có sao kê, dòng kỳ; lấy chi tiết kỳ | Số sao kê, số dòng kỳ, số lượt duyệt, số tệp bằng chứng bằng đúng số trước khi hủy; GET `GET /settlement-runs/{id}` trả 200 với `status = VOID` | Đạt | SettlementRunVoidScenarioTest#uni88_t13_dataIsKept | 13/11/2026 79f9af6 |
| T14 | Q9 | scenario | Chi tiết kỳ: (a) người giữ quyền, công tắc bật, kỳ `CALCULATED`; (b) người không giữ quyền; (c) kỳ `VOID`; (d) công tắc tắt | `voidable` = `true`, `false`, `false`, `false` | Đạt | SettlementRunVoidScenarioTest#uni88_t14_voidableFlag; SettlementRunVoidDisabledScenarioTest#uni88_t14_switchOffVoidableFalse | 13/11/2026 79f9af6 |
| T15 | Q11 (2) | scenario | Danh sách kỳ sau khi hủy một kỳ | Kỳ `VOID` có trong danh sách với `status = VOID` | Đạt | SettlementRunVoidScenarioTest#uni88_t15_listShowsVoidRun | 13/11/2026 79f9af6 |
| T16 | B6, Q4 | scenario | Hủy kỳ; đọc `tblSystemLog` | Có thêm một dòng chứa "Settlement run voided", số kỳ, trạng thái trước khi hủy, số phân bổ đã nhả; các dòng log trước đó còn nguyên | Đạt | SettlementRunVoidScenarioTest#uni88_t16_systemLog | 13/11/2026 79f9af6 |
| T17 | Q10 | scenario | Vai ứng dụng (`unipass_app`) thử: sửa tổng tiền của kỳ `APPROVED`; xóa kỳ `APPROVED`; đổi kỳ `VOID` sang trạng thái khác | Cả ba bị trigger từ chối (ngoại lệ `settlement run ...`); kỳ `APPROVED` vẫn đổi được sang `VOID` ở T03 | Đạt | SettlementRunVoidScenarioTest#uni88_t17a_approvedFiguresStayLocked, t17b_approvedRunCannotBeDeleted, t17c_voidIsFinal | 13/11/2026 79f9af6 |
| T18 | B2, Q10 | scenario | Sau khi hủy, vai ứng dụng thử xóa một dòng kỳ, một lượt duyệt, một sao kê của kỳ `VOID` | Bị trigger từ chối (bốn trigger còn lại không đổi) | Đạt | SettlementRunVoidScenarioTest#uni88_t18_linesOfVoidRunStayLocked | 13/11/2026 79f9af6 |
| T19 | Q7 | scenario | Đọc `tblPermission`, `tblRolePermission` sau migration | `SETTLEMENT:VOID` có, `IsSensitive = true`, chỉ vai `CLEARING_OPERATOR` giữ | Đạt | SettlementRunVoidScenarioTest#uni88_t19_permissionSeed | 13/11/2026 79f9af6 |
| T20 | B9, Q11 | scenario | Kỳ `CALCULATED` có sao kê `DRAFT` quá hạn tự xác nhận; hủy kỳ; chạy job tự xác nhận sau hạn | Sao kê của kỳ `VOID` vẫn `DRAFT` (không bị tự xác nhận) | Đạt | SettlementRunVoidScenarioTest#uni88_t20_autoConfirmSkipsVoidRun | 13/11/2026 79f9af6 |
| T21 | B9 | function | `requireNotVoid` với kỳ `VOID` | Ném `AppException(SETTLEMENT_RUN_VOIDED)` | Đạt | SettlementRunGuardsTest#uni88_t21_voidRunIsRefused | 13/11/2026 79f9af6 |
| T22 | B9 | function | `requireNotVoid` với từng trạng thái khác: `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED` | Không ném lỗi | Đạt | SettlementRunGuardsTest#uni88_t22_otherStatusesPass (8 hàng tham số) | 13/11/2026 79f9af6 |
| T23 | B1, Q9 | screen | `RunDetailView` với `run.voidable = true` | Menu thao tác có mục "Hủy kỳ" | Đạt | voidRun.test.tsx (UNI-88 T23) | 13/11/2026 79f9af6 |
| T24 | B1, Q9 | screen | `RunDetailView` với `run.voidable = false` hoặc không có trường | Không có mục "Hủy kỳ" | Đạt | voidRun.test.tsx (UNI-88 T24) | 13/11/2026 79f9af6 |
| T25 | B3, Q5 | screen | Bấm "Hủy kỳ" | Hiện popup xác nhận; chưa gọi API; bấm "Hủy bỏ" thì API không được gọi | Đạt | voidRun.test.tsx (UNI-88 T25) | 13/11/2026 79f9af6 |
| T26 | B1, B3 | screen | Bấm "Hủy kỳ" rồi OK, API thành công | Gọi `voidSettlementRun` đúng một lần với id của kỳ; hiện thông báo thành công; gọi tải lại (`onReload`) | Đạt | voidRun.test.tsx (UNI-88 T26) | 13/11/2026 79f9af6 |
| T27 | B1 | screen | OK nhưng API trả lỗi (ví dụ 422) | Hiện thông báo lỗi của API; không gọi `onReload`; nút không kẹt ở trạng thái đang tải | Đạt | voidRun.test.tsx (UNI-88 T27) | 13/11/2026 79f9af6 |
| T28 | Q11 (2) | screen | `RunStatusTag` với `status = VOID` | Hiện nhãn "Đã hủy" (vi) / "Cancelled" (en) | Đạt | voidRun.test.tsx (UNI-88 T28) | 13/11/2026 79f9af6 |
| T29 | Q11 (1), (3) | screen | `StatementDetailScreen` của sao kê `DRAFT` thuộc kỳ `VOID` | Không có nút xác nhận, từ chối; có banner "Kỳ đã hủy" | Đạt | voidRun.test.tsx (UNI-88 T29 và T29 control) | 13/11/2026 79f9af6 |
| T30 | Q11 (3) | screen | `StatementListScreen` có sao kê của kỳ `VOID` | Dòng đó hiện nhãn "Kỳ đã hủy" và không có hành động xác nhận | Đạt | voidRun.test.tsx (UNI-88 T30) | 13/11/2026 79f9af6 |

## Unit behaviors

| ID | Hành vi | Oracle | Lỗi bắt được |
|---|---|---|---|
| UB-01 | Kỳ `VOID` bị từ chối mọi thao tác ghi bằng một lỗi nghiệp vụ riêng, các trạng thái khác không bị ảnh hưởng | SPECS B9, Q11 (1) | Kế toán xác nhận sao kê của kỳ đã hủy; lỗi sai "không phải DRAFT" che mất lý do thật |
| UB-02 | `VOID` là trạng thái cuối: không hủy lại, không đổi sang trạng thái khác | SPECS B2, Q10 | Kỳ đã hủy "sống lại" hoặc bị hủy hai lần làm nhả phân bổ hai lần |
| UB-03 | Hủy nhả đúng các phân bổ của kỳ về `CALCULATED`, kỳ mới nhận lại được | SPECS B4, B5, Q8 | Kỳ mới tạo ra thiếu toàn bộ phần vé thời gian |
| UB-04 | Hủy không xóa, không sửa sao kê, dòng kỳ, lượt duyệt, tệp | SPECS B4, Q2 | Hủy kỳ làm mất bằng chứng kiểm toán |
| UB-05 | Mọi đường khác vẫn không xóa, không sửa số của kỳ đã khóa | SPECS §1 "Hành vi hiện tại phải giữ nguyên", Q10 | Sửa trigger mở quá rộng |
| UB-06 | Công tắc tắt thì server từ chối, quyền thiếu thì từ chối | SPECS B7, B8 | Chức năng demo lộ ra ở môi trường thật |
| UB-07 | Kỳ `ADJUSTMENT` còn hoạt động chặn việc hủy kỳ gốc | SPECS Q12 A | Kỳ điều chỉnh trỏ về kỳ gốc đã hủy |
| UB-08 | Nút "Hủy kỳ" chỉ hiện khi server báo `voidable`; xác nhận bắt buộc trước khi gọi API | SPECS B1, B3, Q9, Q5 | Người dùng không quyền thấy nút; bấm nhầm là hủy ngay |

## Unit-test run

Chạy theo trình tự trong bộ nhớ dự án (nạp `.env` bỏ BOM, `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`, `SEED_WALLET_DEMO=false`), PostgreSQL cục bộ của Docker Compose.

| Command | Result | Run at |
|---|---|---|
| `sh ./mvnw -B -Dtest=SettlementRunGuardsTest,SettlementRunVoidScenarioTest,SettlementRunVoidDisabledScenarioTest test` (từ `server/`) | 53 ca: 52 đạt, 1 hỏng là T15 vì đường dẫn JSON viết sai (`.length()` đếm số trường của dòng khớp, ra 17). Đã sửa đường dẫn thành `hasSize(1)`, kỳ vọng "đúng một kỳ VOID trong danh sách" giữ nguyên, chạy lại đạt | 13/11/2026 79f9af6 |
| `... -Dtest=SettlementRunVoidScenarioTest#uni88_t12_writesAreRefused* test` | 12/12 đạt, sau khi làm chặt T12 (kiểm DB không đổi sau lệnh bị từ chối) | 13/11/2026 79f9af6 |
| `... -Dtest=SettlementRunScenarioTest,SettlementApprovalScenarioTest,OperatorStatementScenarioTest,ClearingSchemaScenarioTest,NotificationSettlementScenarioTest,SettlementCalculatorTest test` (hồi quy clearing) | 219 ca: 218 đạt, 1 hỏng: `ClearingSchemaScenarioTest#t52` khẳng định "kỳ APPROVED không thể thành VOID" (luật UNI-64 Q2). Luật này bị SPECS UNI-88 Q1, Q10 đảo có chủ ý, nên ca được viết lại thành "kỳ APPROVED có thể thành VOID" (đổi oracle theo spec đã duyệt, không đổi để cho qua). Chạy lại `ClearingSchemaScenarioTest`: 74/74 đạt. Các ca khóa 8.595, 216.585 + 83.415 và bus hold/release trong các lớp trên không đổi, đạt | 13/11/2026 79f9af6 |
| `npm test -- tests/features/clearing/voidRun.test.tsx` (từ `frontend/`, PowerShell, `D:` viết hoa) | 9/9 đạt (T23 đến T30, T29 có một ca đối chứng) | 13/11/2026 79f9af6 |
| `npx tsc --noEmit`, `npx eslint` trên tệp đã sửa, `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs`, `check-design-tokens.mjs` | tsc 0 lỗi; eslint 0 lỗi (1 cảnh báo có sẵn ở `StatementListScreen`); i18n ok (1607 khóa × 2); design tokens 500 (bằng mức cũ) | 13/11/2026 79f9af6 |
| `npm test` (toàn bộ frontend) | 426/439 đạt, 13 hỏng ở 7 tệp không thuộc task: `navConfig` (9 mục thay vì 7), `demoStaffEmails` (9 email thay vì 16), `NotificationBell`, `NotificationInbox`, `LoginForm`, `EntitlementApplyForm`, `RecommendationCard` (lỗi "app router not mounted" và đếm số lượng). Không tệp nào trong số này import tệp UNI-88 đã sửa | 13/11/2026 79f9af6 |
| `npm run build` (từ `frontend/`) | Thành công, route `/settlement/[runId]` và `/statements/[statementId]` sinh ra | 13/11/2026 79f9af6 |
| `node scripts/export-openapi.mjs http://localhost:8080` rồi `--check` (server Docker của người dùng đã build từ mã UNI-88) | Ghi 5 tệp, `docs/api is up to date`; `docs/api/chia-duyet.md` và `openapi.json` có `POST /settlement-runs/{id}/void` và trường `voidable` | 13/11/2026 79f9af6 |
