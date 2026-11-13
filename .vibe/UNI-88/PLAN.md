# Plan: UNI-88 — Hủy kỳ bù trừ (`VOID`) cho người lập kỳ

Status: `APPROVED` (chạy auto sau `approve 1`, 13/11/2026)
Framework: Spring Boot 3.4 (`server/`) cho phần hủy kỳ, nhả phân bổ, quyền, công tắc. Next.js (`frontend/`) chỉ hiển thị nút, popup, nhãn. Không có công thức tiền, không tính tiền ở giao diện.
Spec: [SPECS.md](SPECS.md). Mỗi dòng dưới đây ghi mục spec hoặc câu hỏi nó thực hiện (B# = câu hành vi số # ở §1 của SPECS, Q# = ô Answer).

## 1. Cách làm

```
POST /settlement-runs/{id}/void              (quyền SETTLEMENT:VOID)
  └─ SettlementRunServiceImpl.voidRun        (@Transactional, một giao dịch)
       1. công tắc tắt          → 403 SETTLEMENT_RUN_VOID_DISABLED            (B7, Q6)
       2. findForUpdate(run)    → 404 nếu không có                            (khóa dòng, hai người bấm cùng lúc chỉ một thắng)
       3. đã VOID               → 422 SETTLEMENT_RUN_VOIDED                   (B2, Q10: VOID là trạng thái cuối)
       4. còn kỳ ADJUSTMENT chưa VOID trỏ về kỳ này → 422 SETTLEMENT_RUN_HAS_ADJUSTMENT   (Q12 A)
       5. passAllocation.releaseFromRun(runId) → số phân bổ nhả về CALCULATED, SettlementRunId rỗng   (B4, Q8)
       6. run.status = VOID, updatedBy = người gọi, saveAndFlush             (trigger V20 cho phép ở migration mới, Q10)
       7. systemLogService.log("Settlement run voided: <runNo> (was <STATUS>), released <n> allocation(s) by <user>")   (B6, Q4)
       8. trả SettlementRunDetailResponse (status VOID, voidable = false)
```

- Sao kê, dòng kỳ, lượt duyệt, tệp bằng chứng không bị đụng (B4, Q2). Không xóa tệp trên kho.
- Chặn thao tác ghi trên kỳ `VOID` (B9, Q11): một hàm dùng chung `SettlementRunGuards.requireNotVoid(run)` gọi **đầu** mỗi thao tác ghi, trước kiểm người lập và kiểm trạng thái cũ, để lỗi là "kỳ đã hủy" thay vì "không phải DRAFT". Các thao tác: `runAllocationJob`, `calculateRun`, `recalculateRun`, `submitRun`, `approveRun`, `rejectRun`, `uploadDecisionEvidence`, `deleteDecisionEvidence`, và ở `OperatorStatementServiceImpl`: `confirmStatement`, `disputeStatement`, `uploadEvidence`, `deleteEvidence`. Job tự xác nhận sao kê chỉ quét kỳ `CALCULATED` nên đã loại kỳ `VOID` (`OperatorStatementRepository` dòng 27, 36), không đổi.
- `voidable` (Q9): `SettlementRunDetailResponse.voidable` = công tắc bật **và** người gọi có `SETTLEMENT:VOID` **và** kỳ chưa `VOID`. Tính trong `detailOf` và `detailOfOrganization` (một nơi), dùng `currentUserService.hasPermission`.
- Số kỳ mới không trùng: `countByPeriodStart` đếm mọi kỳ của tháng kể cả `VOID` (`SettlementRunRepository` dòng 31, 32), nên không sửa (B5).
- Kỳ `VOID` thôi chiếm index một kỳ thường mỗi tháng nhờ `Status <> 'VOID'` (V20 dòng 14 đến 15) và `existsBy...StatusNot(VOID)` trong `createMonthlyRun` (dòng 151). Không sửa.

## 2. Functions

| Hàm | Input | Output | Lỗi | Spec |
|---|---|---|---|---|
| `SettlementRunService.voidRun(UUID settlementRunId)` | id kỳ | `SettlementRunDetailResponse` | 403 `SETTLEMENT_RUN_VOID_DISABLED`; 404 `SETTLEMENT_RUN_NOT_FOUND`; 422 `SETTLEMENT_RUN_VOIDED`; 422 `SETTLEMENT_RUN_HAS_ADJUSTMENT` | B1 đến B8, Q1, Q4, Q6, Q8, Q12 |
| `PassAllocation.releaseFromRun(UUID settlementRunId)` (interface module Thu) | id kỳ | `int` số phân bổ đã nhả | không | B4, Q8 |
| `TemporaryPassAllocation.releaseFromRun` | như trên | như trên | không | B4, Q8 |
| `PassAllocationJdbcRepository.releaseFromRun(runId, updatedBy, now)` | | số dòng đổi: `update tblPassAllocation set Status='CALCULATED', SettlementRunId=null, UpdatedAt, UpdatedBy, RowVersion=RowVersion+1 where SettlementRunId=? and Status='INCLUDED_IN_SETTLEMENT'` | không | B4, Q8 |
| `SettlementRunRepository.existsByAdjustsRunIdAndStatusNot(UUID, SettlementRunStatus)` | id kỳ gốc, `VOID` | `boolean` | không | Q12 A |
| `SettlementRunGuards.requireNotVoid(SettlementRun)` (static, thuần) | kỳ | không trả | 422 `SETTLEMENT_RUN_VOIDED` khi `status == VOID` | B9, Q11 (1) |
| `SettlementRunController.voidRun` `POST /settlement-runs/{id}/void` | id | `ApiResponse<SettlementRunDetailResponse>` message `SETTLEMENT_VOIDED_SUCCESS` | như `voidRun` | B1, B2, B8 |
| Frontend `voidSettlementRun(id)` trong `clearingService.ts` | id | `Promise<SettlementRunDetail>` | lỗi của API | B1 |
| Frontend `RunDetailView`: mục menu "Hủy kỳ" + `modal.confirm` | `run.voidable` | gọi API khi bấm OK, `onReload()` | thông báo lỗi từ API | B1, B3, Q5, Q9 |

Quyền: không kiểm vai trong code; `@PreAuthorize("hasAuthority('SETTLEMENT:VOID')")`. Quyền do DB cấp (B8, Q7).

## 3. Files

Backend (`server/src/main/java/vn/unipass/`):

| File | Thay đổi | Spec |
|---|---|---|
| `controller/SettlementRunController.java` | Thêm `voidRun` (`@Operation`, `@ApiResponses` tiếng Anh, `@PreAuthorize`) | B1, B8 |
| `service/SettlementRunService.java` | Thêm `voidRun` | B2 |
| `service/impl/SettlementRunServiceImpl.java` | Cài `voidRun`; gọi `requireNotVoid` ở 7 thao tác ghi; `detailOf`, `detailOfOrganization` đặt `voidable` | B2, B9, Q9, Q11 |
| `service/impl/SettlementRunGuards.java` | Mới, lớp tiện ích có hàm `requireNotVoid` | Q11 |
| `service/impl/OperatorStatementServiceImpl.java` | Gọi `requireNotVoid` ở `confirmStatement`, `disputeStatement`, `uploadEvidence`, `deleteEvidence` (sau khi đã lấy được kỳ) | Q11 |
| `service/PassAllocation.java` | Thêm `releaseFromRun` (module Thu, Tuấn Anh) | Q8 |
| `service/impl/TemporaryPassAllocation.java` | Cài `releaseFromRun` | Q8 |
| `repository/PassAllocationJdbcRepository.java` | Thêm `releaseFromRun` | Q8 |
| `repository/SettlementRunRepository.java` | Thêm `existsByAdjustsRunIdAndStatusNot` | Q12 |
| `config/ClearingProperties.java` | Thêm thành phần `Boolean voidEnabled` (`@NotNull`) | Q6 |
| `dto/response/clearing/SettlementRunDetailResponse.java` | Thêm `Boolean voidable` (có `@Schema`, tiếng Anh) | Q9 |
| `exception/ErrorCode.java` | Thêm `SETTLEMENT_RUN_VOID_DISABLED` (403), `SETTLEMENT_RUN_VOIDED` (422), `SETTLEMENT_RUN_HAS_ADJUSTMENT` (422) | B2, B7, Q11, Q12 |
| `constant/ResponseMessage.java` | Thêm `SETTLEMENT_VOIDED_SUCCESS("Hủy kỳ quyết toán thành công")` | B1 |
| `resources/application.properties` | `unipass.clearing.void-enabled=${SETTLEMENT_RUN_VOID_ENABLED}` (không giá trị mặc định) | Q6 |
| `resources/db/migration/V41__settlement_run_void.sql` | Mới (số `V41` vì `V40` là bản mới nhất lúc code): xem mục 4 | Q7, Q10 |

Cấu hình môi trường (một thay đổi chung, tên `SETTLEMENT_RUN_VOID_ENABLED`): `.env.example` (giá trị mẫu `false`, một dòng chú thích), `scripts/init-env.mjs` (`KEYS`), `docker-compose.yml` (`SETTLEMENT_RUN_VOID_ENABLED: ${SETTLEMENT_RUN_VOID_ENABLED:-false}`). Không sửa `.env`.

Frontend (`frontend/src/`):

| File | Thay đổi | Spec |
|---|---|---|
| `types/clearing.ts` | `SettlementRunStatus` thêm `"VOID"`; `SettlementRunDetail` thêm `voidable?: boolean` | B1, B2 |
| `services/clearingService.ts` | Thêm `voidSettlementRun`; `getSettlementRun` nhận `voidable` từ phản hồi | B1, Q9 |
| `features/clearing/components/RunDetailView.tsx` | Mục menu "Hủy kỳ" (chỉ khi `run.voidable`), popup xác nhận, gọi API, tải lại | B1, B3, Q5 |
| `features/clearing/components/RunStatusTag.tsx` | Nhãn và màu cho `VOID` ("Đã hủy") | Q11 (2) |
| `features/statements/components/StatementDetailScreen.tsx` | Ẩn nút xác nhận, từ chối khi kỳ `VOID`; banner "Kỳ đã hủy" | Q11 (3) |
| `features/statements/components/StatementListScreen.tsx` | Nhãn "Kỳ đã hủy" cạnh sao kê của kỳ `VOID`. **Tệp này đang có sửa đổi chưa commit của task UNI-87** (xem mục 8) | Q11 (3) |
| `features/profile/lib/accessLabel.ts` | Nhãn tiếng Việt và tiếng Anh cho quyền `SETTLEMENT:VOID` (nếu tệp liệt kê quyền theo mã) | Q7 |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Khóa mới: `clearing.statusVoid`, `clearing.voidRun`, `clearing.voidRunConfirmTitle`, `clearing.voidRunConfirmContent`, `clearing.voidRunOk`, `clearing.voidRunSuccess`, `clearing.voidedRunBanner` | B1, B3, Q11 |

Không đụng: V11, V17, V20, V26, `docs/database/`, `docs/overview/`, `docs/report/` (SPECS Q3).

Chạm chéo module cần báo: `PassAllocation` và `TemporaryPassAllocation` thuộc module Thu (Tuấn Anh): thêm hàm `releaseFromRun` (xem `docs/specs/architecture/03-giao-dien-module.md`). Ghi trong `DELIVERY.md`. Phần còn lại thuộc Kiên.

## 4. Migration `V41__settlement_run_void.sql`

Một tệp, hai việc (Q10, Q7). Đầu tệp ghi nguồn: `SPECS.md` Q7, Q10; `V20__clearing_approval.sql` dòng 123 đến 172. Hàm trigger có một dòng chú thích phía trên (quy tắc `unipass-backend`).

1. **Sửa hàm `unipass_settlement_run_lock()` bằng `create or replace function`** (trigger `TRG_tblSettlementRun_Lock` giữ nguyên, nó gọi hàm này). Giữ nguyên toàn bộ logic V20, chỉ thêm:
   - Đầu hàm: nếu `tg_op = 'UPDATE'` và `old.Status = 'VOID'` thì `raise exception 'settlement run % is void and cannot change'` (`VOID` là trạng thái cuối, Q10).
   - Ở nhánh kỳ từ `APPROVED` trở đi (`old.Status in ('APPROVED','PAYOUT_IN_PROGRESS','CLOSED')`): cho `new.Status = 'VOID'` đi qua kiểm chuyển trạng thái, **nhưng** vẫn kiểm số tiền và cột khác không đổi (giữ phép so `to_jsonb(new) - changeable`). `DELETE` kỳ `APPROVED` trở đi vẫn bị chặn.
   - Kỳ `PENDING_APPROVAL`, `LEVEL_1_APPROVED`: phép khóa số đã cho đổi `status` (`changeable` có `status`), nên `→ VOID` đi qua; không đổi.
   - Kỳ `DRAFT`, `CALCULATED`, `REJECTED`: hàm hiện trả `new` không kiểm gì, đi qua; không đổi.
   - Bốn trigger còn lại (sao kê, dòng kỳ, lượt duyệt, tệp) **không đổi**.
2. **Quyền:** `insert into tblPermission` (`SETTLEMENT:VOID`, `ResourceCode = split_part`, `IsSensitive = true`, `CreatedBy`/`UpdatedBy` = SYSTEM `00000000-0000-7000-8000-000000000001`) với `where not exists`; `insert into tblRolePermission` gắn `CLEARING_OPERATOR` với `where not exists`. Mẫu: `V32__identity_review_permission_split.sql`.

Không thêm bảng, không đổi cột, không tạo chỉ mục. Không sửa `docs/database/` (SPECS Q3): `DELIVERY.md` ghi rõ trigger đã đổi.

## 5. API docs (`unipass-api-docs`)

- Endpoint mới: `POST /settlement-runs/{settlementRunId}/void`. Tag `SettlementRun` (đã có). Không công khai (cần đăng nhập và quyền `SETTLEMENT:VOID`). Nhóm OpenAPI hiện có (không thêm nhóm).
- Mã lỗi ghi trong `@ApiResponses` (tiếng Anh): 403 `SETTLEMENT_RUN_VOID_DISABLED` (công tắc tắt) hoặc thiếu quyền; 404 `SETTLEMENT_RUN_NOT_FOUND`; 422 `SETTLEMENT_RUN_VOIDED`, `SETTLEMENT_RUN_HAS_ADJUSTMENT`.
- DTO `SettlementRunDetailResponse.voidable` có `@Schema(description = ...)` tiếng Anh. Các endpoint ghi khác của kỳ và sao kê thêm mã `422 SETTLEMENT_RUN_VOIDED` vào `@ApiResponses`.
- Bước 4: `scripts/unipass.sh docs` chạy lại tới `check=ok`; stage `docs/api/chia-duyet.md` và `docs/api/openapi.json`. Không có chuỗi `/api/v1` trong controller.

## 6. Mapper

Không thêm mapper, không sửa mapper. `SettlementRunDetailResponse` đang được dựng bằng builder trong `detailOf` từ các mapper có sẵn (`settlementRunMapper.toSummary`, `toStatement`); `voidable` là giá trị service tính (công tắc, quyền, trạng thái), không sao chép từ entity, nên không thay hàm viết tay nào. Không có entity mới ra response.

## 7. Test

| Việc | File | Lệnh |
|---|---|---|
| Scenario hủy kỳ trên PostgreSQL thật (công tắc bật) | `server/src/test/java/vn/unipass/clearing/SettlementRunVoidScenarioTest.java` (mới, dùng chung khung của `SettlementApprovalScenarioTest`: `AuthScenarioSupport`, `FakeRideQuery`, bộ nhớ giả cho kho tệp) | từ `server/`, PowerShell: `.\mvnw.cmd test -Dtest=SettlementRunVoidScenarioTest` |
| Scenario công tắc tắt | `server/src/test/java/vn/unipass/clearing/SettlementRunVoidDisabledScenarioTest.java` (mới, `@TestPropertySource(properties = "unipass.clearing.void-enabled=false")`) | `.\mvnw.cmd test -Dtest=SettlementRunVoidDisabledScenarioTest` |
| Unit `requireNotVoid` (không Spring) | `server/src/test/java/vn/unipass/service/SettlementRunGuardsTest.java` (mới) | `.\mvnw.cmd test -Dtest=SettlementRunGuardsTest` |
| `FakePassAllocation` (tệp test sẵn có) phải cài hàm mới của interface | `server/src/test/java/vn/unipass/clearing/FakePassAllocation.java` | biên dịch cùng lệnh trên |
| Màn hình `RunDetailView`, `RunStatusTag`, `StatementDetailScreen` | `frontend/tests/features/clearing/voidRun.test.tsx` (mới; vitest chỉ nhận `tests/**`) | PowerShell, `D:` viết hoa, từ `frontend/`: `npm test -- tests/features/clearing/voidRun.test.tsx` |

Biến `SETTLEMENT_RUN_VOID_ENABLED` phải có trong môi trường chạy test (`application.properties` không có giá trị mặc định); các lớp test đặt `unipass.clearing.void-enabled` bằng `@TestPropertySource`, riêng `.env` người dùng tự thêm biến (xem mục 9). Chạy hồi quy các lớp `SettlementRunScenarioTest`, `SettlementApprovalScenarioTest`, `OperatorStatementScenarioTest`, `ClearingSchemaScenarioTest` để chứng minh trigger vẫn chặn các đường khác.

Không có số tiền hay công thức mới. Ca khóa 8.595, bus hold/release, 216.585 + 83.415 không bị đụng; hồi quy các lớp trên giữ chúng nguyên.

## 8. Overview docs

Không viết (SPECS Q3: "không viết vào docs"). `docs/overview/` và `docs/report/` không đổi. Review chain `auto-review`, `auto-review-docs`, `auto-review-round2` bỏ qua theo yêu cầu người dùng; UniBot vẫn làm review tĩnh theo `unipass-review`.

## 9. Rủi ro đã biết

- **Biến môi trường mới không có giá trị mặc định** (quy tắc `.env`): `.env` của người dùng chưa có `SETTLEMENT_RUN_VOID_ENABLED` nên server sẽ không khởi động cho tới khi họ thêm (hoặc chạy `node scripts/init-env.mjs` nếu tập lệnh bổ sung khóa còn thiếu; tôi chưa kiểm). Ghi ở `DELIVERY.md`. Tôi không sửa `.env`.
- **Mã khác tài liệu:** `docs/database/08-revenue-clearing.md` và SRS UP-CLR-20 vẫn viết "kỳ đã duyệt không đổi, không xóa". Sau task này kỳ `APPROVED`, `PAYOUT_IN_PROGRESS`, `CLOSED` đổi được sang `VOID`. Người dùng chọn không sửa tài liệu; `DELIVERY.md` nêu rõ.
- **Tệp frontend đang có thay đổi chưa commit của UNI-87:** `StatementListScreen.tsx` (đã sửa, chưa stage), cùng `SettlementScreen.tsx`, `SettlementFilterCard.tsx` (đã stage), `StatementFilterCard.tsx` (mới). UNI-88 sửa thêm `StatementListScreen.tsx`. Ở bước 5 tôi chỉ `git add` tệp của UNI-88 và báo rõ tệp này mang cả thay đổi của UNI-87, để người dùng quyết định commit chung hay tách.
- Phân bổ của kỳ `APPROVED` bị hủy được nhả về `CALCULATED` (Q8) dù kỳ đó từng được duyệt: đây là hệ quả của câu trả lời, chỉ chấp nhận trong bản demo.
- `markIncluded` của kỳ mới ném 409 `SETTLEMENT_ALLOCATION_CHANGED` nếu một phân bổ vừa nhả bị kỳ khác lấy mất giữa chừng; hành vi sẵn có, không đổi.
