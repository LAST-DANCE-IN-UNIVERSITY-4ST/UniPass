# Plan: UNI-73 — Đồng bộ module Chia và Duyệt với quy trình nghiệp vụ kỳ, xác nhận sao kê, duyệt hai cấp

Status: `APPROVED` (auto-advance sau `approve 1`, 04/11/2026)
Framework: Spring Boot (`server/`), một backend, công thức tiền không đổi. Không có màn hình (Q12 A), không có công thức chia tiền mới.
Nguồn: `SPECS.md` B1–B22 và Q1–Q12; `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` (QT).

Ghi chú về cách hiểu các câu trả lời (người dùng đã cho phép tối ưu thiết kế ở Q4):

- **Q2:** thời hạn xác nhận = `tblSettlementRun.CalculatedAt` của phiên bản hiện tại + 5 ngày. `CalculatedAt` đặt lại mỗi lần tính lại, nên hạn mới tự đúng (QT §13.2 b, c) và kiểm thử điều khiển được bằng `Clock`. Không thêm cột. Q2 ghi "`CreatedAt` của sao kê", nhưng cùng lần tính, và `CreatedAt` không điều khiển được bằng `Clock`.
- **Q4:** một bảng lưu tệp chung: `tblStatementEvidence` (không đổi tên). Thêm `SettlementRunId`, `SettlementApprovalId`; `OperatorStatementId` cho phép NULL; CHECK đúng một trong `OperatorStatementId` hoặc `SettlementRunId`. Người duyệt tải tệp **trước** (tệp "chờ quyết định": `SettlementApprovalId` NULL), rồi gọi duyệt hoặc từ chối; lượt quyết định gắn các tệp chờ của người đó vào lượt duyệt. Tái dùng `EvidenceStorage`, `EvidenceValidator` và cách tải của UNI-67.
- **Q6:** dùng lại `EVIDENCE_MAX_FILE_SIZE_BYTES` và `EVIDENCE_MAX_FILES_PER_STATEMENT` cho cả hai (đã có trong `.env.example`). Không thêm biến.
- **Q1:** đổi hẳn sang `SGTVT` (mã tổ chức), `SGTVT-001`, `SGTVT-002`, `sgtvt.*`. Dữ liệu đã chạy được cập nhật bằng migration V26, tài khoản mới bằng seeder.

## 1. Functions

| Function | Input → Output | Lỗi | Spec |
|---|---|---|---|
| `StatementDeadlineCalculator.deadline(calculatedAt, days)`, `isOverdue(calculatedAt, days, now)` (thuần) | thời điểm tính, số ngày, giờ hiện tại → hạn, quá hạn hay chưa | `days` ≤ 0 | B4, B5, B10 |
| `EvidenceValidator.validateContentType(contentType, fileName)` (sửa) | MIME, tên tệp → hợp lệ | `EVIDENCE_FILE_TYPE_UNSUPPORTED` | B11 |
| `OperatorStatementService.autoConfirmOverdueStatements()` | không → số sao kê vừa tự xác nhận | không ném lỗi từng dòng, ghi log | B3, B4, B9 |
| `OperatorStatementService.disputeStatement(...)` (sửa) | thêm kiểm: sao kê có ít nhất 1 tệp | `STATEMENT_DISPUTE_EVIDENCE_REQUIRED` (400) | B12 |
| `OperatorStatementService.getStatement/listStatements` (sửa) | trả thêm `confirmDeadlineAt`, `autoConfirmed` | — | B9, B10 |
| `SettlementRunService.submitRun(...)` (sửa) | chấp nhận `CONFIRMED` hoặc `AUTO_CONFIRMED` | `SETTLEMENT_STATEMENTS_NOT_CONFIRMED` | B6 |
| `SettlementRunService.approveRun(...)` (sửa) | `CONFIRMED` và `AUTO_CONFIRMED` → `FINAL`; gắn tệp chờ vào lượt duyệt (tùy chọn) | như UNI-68 | B8, B15 |
| `SettlementRunService.rejectRun(...)` (sửa) | bắt buộc ≥ 1 tệp chờ; gắn vào lượt từ chối | `APPROVAL_REJECT_EVIDENCE_REQUIRED` (400) | B14 |
| `SettlementRunService.uploadDecisionEvidence / deleteDecisionEvidence / downloadDecisionEvidence` | tệp của người duyệt, trước quyết định | `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL`, `MAKER_CANNOT_APPROVE`, các lỗi tệp, `EVIDENCE_NOT_FOUND`, `EVIDENCE_LOCKED_AFTER_DISPUTE` | B14–B16 |
| `SettlementRunService.listApprovals` (sửa) | thêm danh sách tệp của từng lượt | — | B14–B16 |
| `SettlementRunService.compareVersions(runId, fromVersion?, toVersion?)` | → `SettlementRunComparisonResponse` | `SETTLEMENT_RUN_NOT_FOUND`, `SETTLEMENT_VERSION_NOT_FOUND` (404) | B18 |
| `SettlementVersionComparator.compare(from, to)` (thuần) | hai danh sách dòng kỳ → chênh lệch theo tổ chức, tuyến (VND, mét, lượt lên) | — | B18 |
| `SettlementTaskService.listTasks()` | người gọi → danh sách việc chờ theo quyền | — | B19 |
| `StatementAutoConfirmScheduler.run()` (`@Scheduled`) | gọi `autoConfirmOverdueStatements()` theo chu kỳ trong `.env` | — | B4 |
| `StaffSeeder` (sửa) | seed `SGTVT-001`, `SGTVT-002`, `sgtvt.*` | — | B1 |

## 2. Files to change

Production (Java):

- `server/src/main/java/vn/unipass/enums/OperatorStatementStatus.java`
- `server/src/main/java/vn/unipass/entity/StatementEvidence.java`
- `server/src/main/java/vn/unipass/config/ClearingProperties.java` (mới), `AppConfig.java`
- `server/src/main/java/vn/unipass/service/calculator/StatementDeadlineCalculator.java` (mới), `SettlementVersionComparator.java` (mới), `EvidenceValidator.java`
- `server/src/main/java/vn/unipass/repository/StatementEvidenceRepository.java`, `OperatorStatementRepository.java`, `SettlementRunRepository.java`, `SettlementLineRepository.java`, `SettlementApprovalRepository.java`
- `server/src/main/java/vn/unipass/exception/ErrorCode.java` (thêm `CONCURRENT_UPDATE` 409), `exception/GlobalExceptionHandler.java` (409 khi xung đột khóa lạc quan, REVIEW R4), `constant/ResponseMessage.java`
- `server/src/main/java/vn/unipass/service/OperatorStatementService.java`, `service/impl/OperatorStatementServiceImpl.java`
- `server/src/main/java/vn/unipass/service/SettlementRunService.java`, `service/impl/SettlementRunServiceImpl.java`
- `server/src/main/java/vn/unipass/service/SettlementTaskService.java` (mới), `service/impl/SettlementTaskServiceImpl.java` (mới)
- `server/src/main/java/vn/unipass/service/impl/StatementAutoConfirmScheduler.java` (mới)
- `server/src/main/java/vn/unipass/controller/SettlementRunController.java`, `OperatorStatementController.java`, `SettlementTaskController.java` (mới)
- `server/src/main/java/vn/unipass/dto/response/clearing/OperatorStatementResponse.java`, `StatementEvidenceResponse.java`, `SettlementApprovalResponse.java`, `SettlementRunComparisonResponse.java` (mới), `SettlementTaskResponse.java` (mới)
- `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java`
- `server/src/main/java/vn/unipass/database/StaffSeeder.java`
- `server/src/main/java/vn/unipass/service/impl/EvidenceFileStore.java` (mới, dùng chung cho sao kê và người duyệt)
- `frontend/src/features/auth/lib/demoStaffEmails.ts` (chỉ đổi hai email demo `sxd.*` thành `sgtvt.*`, theo REVIEW F1; không làm màn hình)
- `frontend/src/app/(dashboard)/profile/page.tsx` dòng 271, `frontend/src/lib/i18n/dictionaries/vi.json` và `en.json` dòng 256 (chỉ đổi chữ "Sở Xây dựng" thành "Sở Giao thông Vận tải", người dùng đồng ý 04/11/2026)
- Cùng yêu cầu của người dùng (04/11/2026, "Đổi cho tôi"): chân trang, "department", "copyright" và nguồn trong `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json`, `frontend/src/components/common/Footer.tsx`, `frontend/src/features/auth/components/LoginForm.tsx`: "Sở Xây dựng Hà Nội" thành "Sở Giao thông Vận tải Hà Nội", "Hanoi Department of Construction" thành "Hanoi Department of Transport". Chỉ đổi chữ
- `server/src/main/java/vn/unipass/config/OpenApiConfig.java` (nếu nhóm API cần thêm đường dẫn)

Cấu hình, migration:

- `server/src/main/resources/db/migration/V21__clearing_process_sync.sql` (mới)
- `docker-compose.yml` (thêm hai biến `STATEMENT_AUTO_CONFIRM_*` vào `environment` của `server`, người dùng yêu cầu 04/11/2026; phần của Tuấn Anh, cần báo)
- `server/src/main/resources/application.properties`, `.env.example` (thêm `STATEMENT_AUTO_CONFIRM_DAYS`, `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL`; tên biến thôi, không giá trị bí mật)

Tests (thêm ở bước 4): xem §3.

Tài liệu:

- Specs: `docs/specs/kien/srs-08-bu-tru.md`, `00-module-chia.md`, `srs-01-dang-nhap.md`; mới `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` (bàn giao màn hình, Q12); `docs/specs/architecture/03-giao-dien-module.md` nếu có nhắc.
- Thiết kế (chỉ phần của Kiên): `docs/database/08-revenue-clearing.md` (§4.8, §4.10–§4.14 sao kê, duyệt, tệp; §6, §8, §9; **không** sửa §4.3, §4.4, §4.6, §7 là công thức DTi và phân bổ của Tuấn Anh), `01-iam-rbac.md`, `00-danh-gia-va-pham-vi.md` (chỉ dòng bảng của Kiên), `README.md` (chỉ dòng `Q#` của Kiên), `can-cu-qd-3680.md` (chỉ chỗ gọi tên cơ quan duyệt).
- Báo cáo: `docs/report/01-mo-dau.md` (tên cơ quan), `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` (sửa liên kết tương đối sau khi chuyển thư mục, đánh dấu phần đã vào mã).
- API: `docs/api/` tạo lại bằng `scripts/unipass.sh docs` (cần chạy được CSDL).

### Phạm vi theo phân công (CLAUDE.md "Owners", `docs/specs/kien/00-module-chia.md`)

Task này chỉ sửa phần của **Kiên**: đăng nhập và RBAC (seed tổ chức, vai trò, tài khoản), kỳ, sao kê, tệp đính kèm, duyệt hai cấp, `tblApprovalPolicy`.

Không sửa, chỉ báo chủ sở hữu ở `DELIVERY.md` mục "Thay đổi thiết kế cần báo team":

| Của ai | Không đụng | Ghi chú |
|---|---|---|
| Tuấn Anh | `tblPassAllocation*`, `PassAllocation`, `TemporaryPassAllocation`, `PassAllocationJdbcRepository`, UP-CLR-03..05, 09..11 trong srs-08, 08 §4.3–4.4, §7 (công thức DTi), `docs/specs/tuan-anh/`, `docs/overview/**/tuan-anh/`, `docs/database/06-ticket-sales.md`, `10-ai.md`, Docker Compose | Nếu có chỗ nhắc "Sở Xây dựng", ghi tên file để Tuấn Anh tự đổi |
| Bảo | `docs/specs/bao/` (có `srs-02-mang-luoi.md` nhắc "Sở Xây dựng"), `docs/database/02-organization-network.md`, `docs/overview/**/bao/`, mã `RideQuery`, `NetworkQuery`, bảng tuyến, điểm dừng, chuyến | Hàng tổ chức `SGTVT` do seed của Kiên (UNI-13), nên V26 đổi dữ liệu hàng đó; tài liệu 02 do Bảo đổi |

So sánh phiên bản chỉ đọc `tblSettlementLine` của Kiên. Số lượt lên và cự ly nằm ở `tblPassAllocationLine` (Tuấn Anh, không lưu theo phiên bản của kỳ), nên so sánh chỉ gồm số tiền theo tổ chức, tuyến, loại doanh thu (đúng với QT §8.3 "đơn vị nào, tuyến nào đổi số và đổi bao nhiêu"). TEST T23, U9, U10 đã sửa theo đó.

## 3. Test files (bước 4, chưa tạo)

| File | Loại |
|---|---|
| `server/src/test/java/vn/unipass/clearing/StatementAutoConfirmScenarioTest.java` | Scenario (Spring + CSDL) |
| `server/src/test/java/vn/unipass/clearing/DecisionEvidenceScenarioTest.java` | Scenario |
| `server/src/test/java/vn/unipass/clearing/SettlementComparisonScenarioTest.java` | Scenario |
| `server/src/test/java/vn/unipass/clearing/SettlementTaskScenarioTest.java` | Scenario |
| `server/src/test/java/vn/unipass/clearing/OperatorStatementScenarioTest.java`, `SettlementRunScenarioTest.java`, `SettlementApprovalScenarioTest.java`, `ClearingSchemaScenarioTest.java` | Sửa theo yêu cầu mới |
| `server/src/test/java/vn/unipass/auth/IamSeedScenarioTest.java` | Sửa: `SGTVT` |
| `server/src/test/java/vn/unipass/service/calculator/StatementDeadlineCalculatorTest.java`, `SettlementVersionComparatorTest.java`, `EvidenceValidatorTest.java`, `SettlementApprovalCalculatorTest.java` | Unit |

Lệnh (từ `server/`): `./mvnw test -Dtest='*Clearing*,*Statement*,*SettlementApproval*,*DecisionEvidence*,*SettlementComparison*,*SettlementTask*,*EvidenceValidator*,*StatementDeadline*,*SettlementVersionComparator*,IamSeedScenarioTest'` (Windows: `.\mvnw.cmd`). Cần CSDL và biến `.env` mới; nếu không chạy được ở máy này thì người dùng chạy `unipass test`.

## 4. API (thêm hoặc đổi), tiền tố `/api/v1` do `WebConfig`

| Endpoint | Quyền | Ghi chú |
|---|---|---|
| `POST /settlement-runs/{id}/decision-evidence` (multipart `file`) | `SETTLEMENT:APPROVE` | Tải tệp chờ quyết định. 201 |
| `DELETE /settlement-runs/{id}/decision-evidence/{evidenceId}` | `SETTLEMENT:APPROVE` | Chỉ tệp chờ của chính người tải |
| `GET /settlement-runs/{id}/decision-evidence/{evidenceId}/download` | `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | Tải tệp của lượt duyệt |
| `GET /settlement-runs/{id}/comparisons?fromVersion&toVersion` | `SETTLEMENT:READ` | Mặc định hiện tại so với liền trước. Nhà vận hành chỉ thấy đơn vị mình |
| `GET /settlement-tasks` | `STATEMENT:CONFIRM`, `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | Việc chờ theo quyền người gọi |
| `POST /settlement-runs/{id}/approve`, `/reject` | không đổi (JSON) | `reject` kiểm ≥ 1 tệp chờ; `approve` gắn tệp chờ nếu có |
| `POST /operator-statements/{id}/dispute` | không đổi (JSON) | Kiểm ≥ 1 tệp đã tải |
| `OperatorStatementResponse` | thêm `confirmDeadlineAt`, `autoConfirmed` | B9, B10 |

## 5. Overview docs (tạo ở bước 4)

- `docs/overview/chuong-1-co-so/kien/uni-73-dong-bo-quy-trinh-ky-duyet.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-73-dong-bo-quy-trinh-ky-duyet.md` (có mục "Thay đổi so với thiết kế gốc")
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-73-dong-bo-quy-trinh-ky-duyet.md`

## 6. API docs (`unipass-api-docs`)

Bước 3: chú thích OpenAPI tiếng Anh cho 5 endpoint mới và các endpoint đổi. Bước 4: `scripts/unipass.sh docs` (lặp đến `check=ok`), stage `docs/api/`.

## 7. Rủi ro đã thấy

- `.env` thiếu hai biến mới thì ứng dụng không khởi động (đúng quy tắc không có giá trị mặc định). Người dùng thêm vào `.env`; `.env.example` ghi tên biến.
- Test cũ gọi `dispute` không tệp sẽ trả 400 theo luật mới. Sửa test theo spec, không đổi số mong đợi nào về tiền.
- Migration V26 đổi dữ liệu đã seed (tên, mã tổ chức, mã nhân viên, email). Cần chạy trên CSDL có V17 đã áp dụng.
- Không có `docs/specs/backend`; mọi chỗ ghi đường dẫn đó thay bằng `docs/specs/kien/`.

## Bổ sung 05/11/2026: quyền đọc kỳ (SPECS §7)

Tệp: `SettlementRunController` (hai `@PreAuthorize` READ, mô tả OpenAPI), `SettlementRunServiceImpl` (`operatorScopeOrganizationId`, `detailOfOrganization`, `getRun`, `listRuns`), `SettlementRunMapper.toHeader`, `SettlementRunSummaryResponse` (`@JsonInclude(NON_NULL)`), `SettlementRunRepository.findOfOrganization`, `SettlementLineRepository` (hàm theo tổ chức), `SettlementRunScenarioTest` (T11 đổi, T35–T37), docs: `01-iam-rbac.md`, `srs-08` (UP-CLR-35, Q119), `man-hinh-ky-duyet-sao-ke.md`, overview UNI-66 và UNI-73, `docs/api`. Không migration.
