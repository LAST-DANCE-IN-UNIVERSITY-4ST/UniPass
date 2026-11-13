# Session

- Jira: UNI-88
- Title: Nút "Hủy kỳ" (VOID) cho người lập kỳ, để tạo lại và tính lại kỳ bù trừ khi demo (đổi hướng từ xóa cứng ngày 13/11/2026)
- Session: 2026-11-13
- Status: awaiting-1
- Updated: 2026-11-13

## Task

Người dùng giao ngày 13/11/2026 (nguyên văn, rút gọn):
- Hiện tại không xóa được kỳ trong lúc demo, khó test lại như ban đầu. "Tôi muốn thêm vào giao diện 1 nút xóa kỳ cho role người lập kỳ (trong menu thao tác của kỳ). Nếu bấm xóa thì xóa sạch data của kỳ đó (vì đây là bản demo nên có thể làm vậy)."
- Trả lời 7 câu mở đầu (xem `SPECS.md` §4, các ô Answer của Q1 đến Q7).
- Ràng buộc người dùng đặt ra: "Phần này không chỉnh docs nghiệp vụ, chỉ cần change code." và "Bỏ qua auto review round 1 và 2."

"Xong" nghĩa là: người lập kỳ bấm "Xóa kỳ" ở menu thao tác, xác nhận ở popup, toàn bộ dữ liệu của kỳ biến mất, tạo lại kỳ cùng tháng và tính lại được như lúc đầu; chức năng chỉ bật khi biến môi trường bật.

## Ghi chú phạm vi do người dùng đặt

| Mục | Người dùng nói | UniBot làm |
|---|---|---|
| Docs nghiệp vụ | "không chỉnh docs nghiệp vụ, chỉ cần change code" | Không sửa `docs/database/`, `docs/overview/`, `docs/report/`. Quy tắc "Schema change rule" trong `CLAUDE.md` đòi ghi nhật ký vào `docs/database/08-revenue-clearing.md`; người dùng đã chọn bỏ, nên thay đổi này chỉ ghi ở `SPECS.md`, `DELIVERY.md` (trong `.vibe/UNI-88/`). `docs/api/` vẫn xuất lại vì là tài liệu sinh từ mã |
| Review | "Bỏ qua auto review round 1 và 2" | Bước 4 không gọi `auto-review`, `auto-review-docs`, `auto-review-round2`; không có `REVIEW.md`, `REVIEW-2.md`. UniBot vẫn làm review tĩnh theo `unipass-review` ở bước 3 và 4 |

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-13 | 1 | opened | Mở UNI-88 qua UniBot, mode auto. Nhánh hiện tại là `feat/UNI-87`, đang có 4 tệp frontend của task khác (`SettlementFilterCard`, `SettlementScreen`, `StatementListScreen`, `StatementFilterCard`); ở bước 5 chỉ `git add` tệp của UNI-88 |
| 2026-11-13 | 1 | specs-written | `SPECS.md` có hành vi, bảng tham chiếu bảng con của kỳ, và bảng câu hỏi Q8 đến Q15 chờ trả lời. Q1 đến Q7 là câu trả lời đã có của người dùng |

| 2026-11-13 | 1 | change-direction | Người dùng đổi từ xóa cứng sang hủy kỳ bằng `VOID` ở mọi trạng thái ("Có thể làm theo luồng này không..."). Trả lời: không viết vào docs, có công tắc, quyền `settlement:void`, nhả phân bổ về `CALCULATED`, còn lại đồng ý. `SPECS.md` viết lại theo hướng `VOID`: Q1 đến Q10 đã có câu trả lời; còn mở Q11 (thao tác chặn và hiển thị kỳ `VOID`), Q12 (kỳ điều chỉnh), Q13 (lý do hủy). Hướng xóa cứng bị bỏ |

| 2026-11-13 | 1 | answers-3 | Người dùng làm rõ Q12 (kỳ điều chỉnh khác version tính lại) rồi "Duyệt đề xuất" cho Q11 (chặn thao tác và hiển thị kỳ `VOID`), Q12 (A, chặn hủy khi còn kỳ điều chỉnh), Q13 (A, không hỏi lý do). Mọi ô Answer đã có. Chờ `approve 1` (câu "Duyệt đề xuất" là câu trả lời, không phải cụm duyệt bước 1) |

| 2026-11-13 | 1 | approved | Người dùng gửi `approve 1`. `SPECS.md` về `APPROVED` |
| 2026-11-13 | 2 | auto-advance | covered by approve 1. `approvedThrough = 1`. Đọc `SettlementRunServiceImpl`, `OperatorStatementServiceImpl`, `TemporaryPassAllocation`, `PassAllocationJdbcRepository`, `SettlementRunRepository`, `ClearingProperties`, `V17`, `V20`, `V32`, `RunDetailView`, `clearingService`, test mẫu `SettlementApprovalScenarioTest` |
| 2026-11-13 | 2 | plan-written | `PLAN.md` (hủy kỳ một giao dịch, hàm chặn thao tác ghi, nhả phân bổ, migration V40 sửa hàm trigger kỳ và thêm quyền, công tắc `SETTLEMENT_RUN_VOID_ENABLED`) và `TEST.md` (T01–T30, UB-01–UB-08). Không có câu hỏi mới |
| 2026-11-13 | 3 | auto-advance | covered by approve 1. `approvedThrough = 2`. Code theo `PLAN.md`; có màn hình nên dừng ở `approve ui` |

| 2026-11-13 | 3 | coded | Backend: `V41__settlement_run_void.sql` (hàm trigger kỳ cho `→ VOID`, `VOID` cuối, quyền `SETTLEMENT:VOID` gắn `CLEARING_OPERATOR`; số `V41` vì `V40` đã có), `SettlementRunGuards`, `voidRun` (service, controller `POST /settlement-runs/{id}/void`), `voidable` ở `SettlementRunDetailResponse`, chặn thao tác ghi ở `SettlementRunServiceImpl` (8 hàm) và `OperatorStatementServiceImpl` (4 hàm), `PassAllocation.releaseFromRun` (+ `TemporaryPassAllocation`, `PassAllocationJdbcRepository`), `SettlementRunRepository.existsByAdjustsRunIdAndStatusNot`, `ClearingProperties.voidEnabled`, 3 mã lỗi, 1 thông điệp, `application.properties`, `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`. `mvnw compile` ok. Frontend: `types/clearing.ts`, `clearingService.ts` (`voidSettlementRun`, `voidable`), `RunDetailView` (mục "Hủy kỳ" + popup), `RunStatusTag` (nhãn `VOID`), `StatementDetailScreen` (ẩn nút, banner), `StatementListScreen` (nhãn kỳ đã hủy), `accessLabel.ts`, 2 từ điển. Chưa sửa tệp test (bước 4): `FakePassAllocation` cần `releaseFromRun`; `AuthScenarioSupport` và `EntitlementScenarioSupport` cần đặt `unipass.clearing.void-enabled` |
| 2026-11-13 | 3 | ui-review | `npx tsc --noEmit` 0 lỗi. `"ui": "pending"`, chờ `approve ui` |

| 2026-11-13 | 3 | build-fix | Người dùng chạy `docker compose up -d --build server`: `mvnw package` biên dịch cả test nên lỗi `FakePassAllocation` thiếu `releaseFromRun`. Đã thêm hàm vào `server/src/test/java/vn/unipass/clearing/FakePassAllocation.java` (giả lập nhả: xóa danh sách đã đánh dấu, trả số lượng). Hook chặn `test-compile` ở bước 3 nên chưa tự kiểm lại; người dùng chạy lại lệnh docker để kiểm |

| 2026-11-13 | 3 | ui-approved | Người dùng gửi `approve ui`. `"ui": "approved"`. Chạy lint, `check-i18n`, `check-design-tokens` |
| 2026-11-13 | 3 | static-review | `eslint` trên 7 tệp đã sửa: 0 lỗi, 1 cảnh báo `set-state-in-effect` có sẵn ở `StatementListScreen` (dòng 92, không phải mã mới). `check-i18n` ok (1607 khóa × 2). `check-design-tokens` 500, bằng mức cũ (không thêm lớp màu: nhãn `VOID` không dùng lớp palette). Review tĩnh theo `unipass-review`: không có công thức tiền, không đổi bảng/cột; chuyển trạng thái sang `VOID` và nhả phân bổ là đúng Q1, Q8, Q10, Q12; kiểm công tắc trước khi khóa dòng; `VOID` chặn ở 12 thao tác ghi; job tự xác nhận đã loại kỳ khác `CALCULATED`; `RunNo` không trùng vì `countByPeriodStart` đếm cả `VOID`; không log secret. Đã trả lời trước các câu CRITICAL (kỳ đã duyệt hủy được: Q1; phân bổ nhả: Q8; quyền: Q7). Không có Blocker |
| 2026-11-13 | 4 | auto-advance | covered by approve 1. `approvedThrough = 3`. Viết test |

| 2026-11-13 | 4 | tests-written | Backend: `SettlementRunVoidScenarioTest` (T01–T20, các ca tham số), `SettlementRunVoidDisabledScenarioTest` (T09, T14 tắt), `SettlementRunGuardsTest` (T21, T22); `AuthScenarioSupport` ghim `unipass.clearing.void-enabled=true`, `EntitlementScenarioSupport` đặt thuộc tính từ môi trường. Frontend: `tests/features/clearing/voidRun.test.tsx` (T23–T30) |
| 2026-11-13 | 4 | verified | Test mới đạt (T15 sửa đường dẫn JSON sai của chính test; T12 làm chặt). Hồi quy clearing 219 ca: 1 hỏng `ClearingSchemaScenarioTest#t52` ("kỳ APPROVED không thể thành VOID", luật UNI-64 Q2) mà SPECS Q1, Q10 đảo có chủ ý; ca được viết lại theo luật mới, lớp chạy lại 74/74. Frontend toàn bộ 426/439 (13 ca hỏng sẵn ở 7 tệp không thuộc task); `npm run build` ok. `docs/api/` xuất lại từ server Docker của người dùng, `check` up to date |
| 2026-11-13 | 4 | review-skipped | Người dùng: "Bỏ qua auto review round 1 và 2". Không gọi `auto-review`, `auto-review-docs`, `auto-review-round2`; không có `REVIEW.md`, `REVIEW-2.md`. `docs/overview/`, `docs/report/` không viết (Q3) |
| 2026-11-13 | 4 | awaiting-4 | `SPECS.md` §6 điền (KHỚP SPEC). Chờ người dùng `approve 4` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Vì sao không xóa được kỳ | `docs/database/08-revenue-clearing.md` §3 dòng 127 đến 129, §4.9 dòng 341, §6 dòng 489; `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-20; `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` mục 3 nguyên tắc 5 | Bất biến là thiết kế đã chốt (kiểm toán). Task này đảo ngược có chủ ý cho bản demo |
| Trigger khóa | `server/src/main/resources/db/migration/V20__clearing_approval.sql` (`TRG_tblSettlementRun_Lock`, `TRG_tblOperatorStatement_Lock`, `TRG_tblSettlementLine_Lock`, `TRG_tblSettlementApproval_AppendOnly`), `V26__clearing_process_sync.sql` (`TRG_tblStatementEvidence_Lock`), `V11__clearing.sql` | Năm trigger chặn xóa. Trigger kỳ chỉ chặn xóa từ `APPROVED` trở đi; trigger dòng kỳ chặn xóa ở mọi trạng thái |
| Bảng trỏ về kỳ | `V11__clearing.sql`, `V20`, `V26` | `tblOperatorStatement`, `tblSettlementLine`, `tblSettlementApproval`, `tblStatementEvidence` (hai khóa: sao kê và kỳ), `tblPassAllocation` (cột `SettlementRunId`), `tblSettlementRun.AdjustsRunId` (tự tham chiếu). `tblPassAllocationLine` trỏ vào phân bổ |
| Nút và menu thao tác | `frontend/src/features/clearing/components/RunDetailView.tsx` dòng 154 đến 194, 302 đến 317 | `actionMenuItems` do `isOperator` quyết định (quyền `SETTLEMENT:RUN` hoặc vai `CLEARING_OPERATOR`) |
| Quyền | `V17__iam_seed.sql`, `SettlementRunController.java` | `SETTLEMENT:RUN` gắn `CLEARING_OPERATOR`; không có quyền xóa kỳ |
| Số kỳ | `SettlementRunServiceImpl.java` dòng 158 | `RunNo` = số kỳ đang có của tháng + 1, nên xóa một kỳ giữa chừng có thể làm số kỳ mới trùng số kỳ còn lại (xem Q13) |

## References

- `docs/database/08-revenue-clearing.md`
- `docs/specs/kien/srs-08-bu-tru.md` (UP-CLR-17, 20, 29)
- `server/src/main/resources/db/migration/V11__clearing.sql`, `V17__iam_seed.sql`, `V20__clearing_approval.sql`, `V26__clearing_process_sync.sql`

| 2026-11-13 | 5 | approved | Người dùng commit `99fd835` rồi gửi `approve 5`. Đã xóa `.cursor/agent-gate.json` (về `{}`). Lưu ý: hai commit liền trước (`79f9af6`, `8532ebe`) cũng mang mã UNI-88 cho việc khác, trùng khóa Jira |

| 2026-11-13 | 4 | fix-after-delivery | Người dùng: "Task fix không cần theo workflow" rồi "bỏ qua hook" (chấp thuận rõ để mở gate). UniBot đặt gate tạm `approvedThrough = 3` cho UNI-88 chỉ để sửa nhỏ, sẽ đưa gate về `{}` sau khi xong. Nội dung: khi `SETTLEMENT_RUN_VOID_ENABLED=false` thì danh sách không hiện kỳ và sao kê `VOID`. Cách làm theo "xem nút hủy kỳ làm": server báo cờ `voidEnabled` trong từng kỳ của danh sách, frontend lọc ở `getSettlementRuns`. Công tắc bật thì vẫn hiện kèm nhãn "Đã hủy" (Q11). Mã kỳ giữ nguyên: kỳ mới là -003 vì RunNo và StatementNo có ràng buộc duy nhất và kỳ VOID còn trong database. `SPECS.md` Q11 (2), (3) được sửa tại đây, không viết lại |

| 2026-11-13 | 4 | fix-done | Backend: `SettlementRunSummaryResponse.voidEnabled`, `SettlementRunMapper` bỏ qua trường này, `listRuns` gán cờ cho từng kỳ. Frontend: `getSettlementRuns` bỏ kỳ `VOID` khi `voidEnabled === false`, `types/clearing.ts`. Test mới: `runListVoidFilter.test.ts` (U1–U3), `uni88_u4_listCarriesSwitchOn`, `uni88_u5_listCarriesSwitchOff`. Chạy: frontend 12/12 (voidRun + runListVoidFilter), `tsc` và eslint sạch; backend `SettlementRunVoidScenarioTest` 43, `SettlementRunVoidDisabledScenarioTest` 3, `SettlementRunScenarioTest` 38 đều đạt (sau `mvnw clean` vì `target/classes` còn migration cũ gây lỗi Flyway "more than one migration with version 40"). `docs/api/` chưa xuất lại (thêm trường `voidEnabled`), cần build lại server rồi chạy `node scripts/export-openapi.mjs`. Gate đã đưa về `{}` |
