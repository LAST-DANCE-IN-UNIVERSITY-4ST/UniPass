# Delivery: UNI-73

## What landed

Module Chia & Duyệt (Kiên) đồng bộ với `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md`:

- **Sở Giao thông Vận tải** thay Sở Xây dựng: mã tổ chức `SGTVT`, tài khoản mẫu `SGTVT-001`, `SGTVT-002`, email `sgtvt.*` (seeder và migration V26), chữ trên giao diện (chân trang, hồ sơ, từ điển vi/en), tài liệu của Kiên.
- **Tự xác nhận sao kê**: sao kê `DRAFT` của kỳ `CALCULATED` quá 5 ngày kể từ `CalculatedAt` thì thành `AUTO_CONFIRMED` (tài khoản `SYSTEM`), tính như đã xác nhận để trình duyệt, thành `FINAL` khi kỳ `APPROVED`. Mỗi sao kê một giao dịch riêng.
- **Tệp đính kèm**: từ chối (sao kê hoặc kỳ) bắt buộc kèm ít nhất 1 tệp; xác nhận và duyệt tùy chọn. PDF, DOCX, XLSX, CSV, PNG, JPG, 5 MB, 5 tệp. Một bảng chung `tblStatementEvidence`; người duyệt tải tệp trước rồi gọi duyệt hoặc từ chối.
- **So sánh hai phiên bản** (`GET /settlement-runs/{id}/comparisons`, chỉ số tiền).
- **Danh sách việc chờ theo vai trò** (`GET /settlement-tasks`).
- **409 `CONCURRENT_UPDATE`** khi hai bên ghi cùng lúc.
- Tài liệu bàn giao cho task màn hình: `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md`.

## Files to add

Đã `git add` các file của task, gồm `docs/api/chia-duyet.md` và `docs/api/openapi.json` tạo lại, (không có `.env`, `.cursor/agent-gate.json`, `frontend/.next`):

- Migration: `server/src/main/resources/db/migration/V21__clearing_process_sync.sql`
- Server: `config/{ClearingProperties,AppConfig,OpenApiConfig}`, `enums/{OperatorStatementStatus,SettlementTaskType}`, `entity/StatementEvidence`, `service/calculator/{StatementDeadlineCalculator,SettlementVersionComparator,EvidenceValidator}`, `service/{OperatorStatementService,SettlementRunService,SettlementTaskService}`, `service/impl/{OperatorStatementServiceImpl,SettlementRunServiceImpl,SettlementTaskServiceImpl,EvidenceFileStore,StatementAutoConfirmScheduler}`, `controller/{SettlementRunController,OperatorStatementController,SettlementTaskController}`, `dto/response/clearing/*`, `mapper/SettlementRunMapper`, `repository/*`, `exception/{ErrorCode,GlobalExceptionHandler}`, `constant/ResponseMessage`, `database/StaffSeeder`, `application.properties`, `.env.example`
- Test: 4 file sửa (`IamSeedScenarioTest`, `ClearingSchemaScenarioTest`, `OperatorStatementScenarioTest`, `SettlementApprovalScenarioTest`), 2 file unit sửa (`EvidenceValidatorTest`, `SettlementApprovalCalculatorTest`), 2 file unit mới (`StatementDeadlineCalculatorTest`, `SettlementVersionComparatorTest`)
- Frontend (chỉ đổi chữ và hai email demo): `profile/page.tsx`, `Footer.tsx`, `LoginForm.tsx`, `demoStaffEmails.ts`, `vi.json`, `en.json`
- Cấu hình: `docker-compose.yml` (hai dòng môi trường mới của dịch vụ `server`)
- Tài liệu: `docs/specs/kien/{srs-08-bu-tru,00-module-chia,srs-01-dang-nhap,man-hinh-ky-duyet-sao-ke}.md`, `docs/database/{08-revenue-clearing,01-iam-rbac,00-danh-gia-va-pham-vi,README,can-cu-qd-3680}.md`, `docs/overview/**/kien/uni-73-*` (3 trang), `docs/overview/00-muc-luc.md`, các trang overview Kiên đổi tên cơ quan, `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md`
- Task: toàn bộ `.vibe/UNI-73/`

## Commit message

```
UNI-73: sync settlement run, statement confirmation and approval with the business process

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

## Human does this

1. Xem các file đã stage (`git status`, `git diff --staged`).
2. Thêm hai biến vào `.env` (xem mục Config). Người dùng đã thêm ngày 04/11/2026.
3. (Đã chạy, xem mục Tests.) Nếu chạy lại: `SEED_CLEARING_DEMO=false`, `SEED_WALLET_DEMO=false`, cơ sở dữ liệu riêng, `.env` không BOM, `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`; chạy `mvnw clean` nếu `target` còn file migration của nhánh khác (nhánh UNI-69 có migration V26 riêng, số trùng với V26 của UNI-73; một trong hai phải đổi số khi gộp).
4. `docs/api/` đã tạo lại và đã stage.
5. Commit bằng câu ở trên.
6. Triển khai: migration V26 chạy khi server khởi động (Flyway). V26 cập nhật dữ liệu đã seed (`SXD` thành `SGTVT`, tài khoản nhân viên). Nếu có ai đang đăng nhập bằng `sxd.*` thì đổi sang `sgtvt.*`.

## Run

Từ `server/` (Windows: `.\mvnw.cmd`):

- Unit test thuần: `./mvnw -o -B -Dtest='StatementDeadlineCalculatorTest,SettlementVersionComparatorTest,EvidenceValidatorTest,SettlementApprovalCalculatorTest' test`
- Ca có CSDL: `./mvnw -B -Dtest='OperatorStatementScenarioTest,SettlementApprovalScenarioTest,ClearingSchemaScenarioTest,IamSeedScenarioTest' test` (cần Postgres)

## Config

Tên biến môi trường (không ghi giá trị bí mật):

- Mới: `STATEMENT_AUTO_CONFIRM_DAYS` (số ngày, ví dụ 5), `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL` (chu kỳ quét, ISO-8601 như `PT5M`). Không có giá trị mặc định trong mã: thiếu thì server không khởi động.
- Dùng lại: `EVIDENCE_MAX_FILE_SIZE_BYTES`, `EVIDENCE_MAX_FILES_PER_STATEMENT`, `SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET`.

## Tests that passed

Chạy ngày 04/11/2026 trên Postgres trong Docker (cơ sở dữ liệu riêng `unipass_uni73`, đã xóa sau khi chạy; hai biến `STATEMENT_AUTO_CONFIRM_*` truyền trực tiếp, `SEED_WALLET_DEMO=false`, `SEED_CLEARING_DEMO=false`).

| Nhóm | Kết quả |
|---|---|
| Unit thuần (`StatementDeadlineCalculatorTest` 7, `SettlementVersionComparatorTest` 5, `EvidenceValidatorTest` 22, `SettlementApprovalCalculatorTest` 17) | **51 ca đạt** |
| Kịch bản có CSDL (`IamSeedScenarioTest` 9, `ClearingSchemaScenarioTest` 74, `OperatorStatementScenarioTest` 41, `SettlementApprovalScenarioTest` 32, `SettlementRunScenarioTest` 35) | **191 ca đạt** |
| `docs/api` | Tạo lại bằng `scripts/export-openapi.mjs` (server tạm trên cổng 8090), kiểm tra: "docs/api is up to date" |
| Lint, `check-i18n`, `check-design-tokens` cho frontend | Chưa chạy (chỉ đổi chữ, không thêm khóa) |

Lỗi thật tìm thấy khi chạy và đã sửa: người lập kỳ tải tệp quyết định nhận 403 thay vì 422. Chưa có ca riêng cho trigger khóa tệp đã gắn lượt duyệt và cho việc ghi cùng lúc (409 `CONCURRENT_UPDATE`).

Đánh giá: `REVIEW.md` (vòng 1) 0 Blocker; `REVIEW-2.md` điểm 0/3 được viết trước khi chạy ca CSDL và tạo `docs/api` (hai việc điểm đó còn thiếu); nay cả hai đã xong. Kết luận `SPECS.md` mục 6: `KHỚP SPEC`.

## Sau khi gộp `develop` (05/11/2026)

- Số migration của UNI-73 là **V26** (`V26__clearing_process_sync.sql`), vì `develop` đã có V21 (AI) đến V25. Cơ sở dữ liệu dev đã áp dụng V21 cũ của UNI-73 sẽ làm Flyway báo lỗi: xóa volume cơ sở dữ liệu hoặc sửa bảng `flyway_schema_history`.
- `.env` cần thêm bốn biến mới của `develop`: `AI_RECOMMENDATION_SERVICE_URL`, `AI_RECOMMENDATION_TIMEOUT_MS`, `PHYSICAL_CARD_UPLOAD_DIR`, `PHYSICAL_CARD_ID_NUMBER_PEPPER` (bí mật, ít nhất 32 ký tự), cùng hai biến `STATEMENT_AUTO_CONFIRM_*`.
- `RideQuery` (giao diện của module Đo) giữ hai hàm của `develop` và thêm hàm `default singleRideFares` cho kỳ quyết toán (trả rỗng đến khi Bảo bổ sung). Báo Bảo.
- Test của UNI-73 sau khi gộp: 293 ca (clearing, IAM, schema migration, unit) đạt. `docs/api` tạo lại, `check` đạt. `SchemaMigrationTest` sửa từ 25 thành 26; `IamSeedScenarioTest` thêm `FRAUD:VIEW` (nhạy cảm từ V23).
- Lỗi có sẵn trên `develop` (không do UNI-73, chạy trên bản `develop` gốc vẫn lỗi y hệt): `TicketPriceScenarioTest` (3 failure, 5 error, bean `EntitlementService` trùng, Tuấn Anh), `NetworkCatalogScenarioTest` (T10 mong 8 nhận 24), `NetworkDemoSeederTest` (T1, T3, T9) (Bảo), `PassAllocationScenarioTest` (6 error, Tuấn Anh).

## Thay đổi thiết kế cần báo team

Không xóa, không đổi tên, không chuyển bảng hay cột nào. Các thay đổi có ghi ở `docs/database/08-revenue-clearing.md` §9 và srs-08 Q102–Q118:

| Thay đổi | Bảng, cột | Chủ bảng | Nơi ghi lý do |
|---|---|---|---|
| Thêm trạng thái `AUTO_CONFIRMED`, sửa trigger khóa | `tblOperatorStatement.Status` | Kiên | 08 §9, srs-08 Q103, UP-CLR-30 |
| Dùng chung bảng tệp: `OperatorStatementId` cho NULL, thêm `SettlementRunId`, `SettlementApprovalId`, `ContentType` `varchar(100)`, thêm DOCX/XLSX/CSV | `tblStatementEvidence` | Kiên | 08 §9, srs-08 Q105, Q106, UP-CLR-33 |
| Đổi dữ liệu seed `SXD` thành `SGTVT` (tổ chức, vai trò, nhân viên, tài khoản, OTP) | `tblOrganization`, `tblRole`, `tblStaff`, `tblUserAccount`, `tblMfaFactor` | Kiên (seed UNI-13) | 08 §9, srs-08 Q102 |

Báo người khác, không sửa vì ngoài phạm vi của Kiên:

- **Bảo**: `docs/report/01-mo-dau.md` (dòng 31), `docs/specs/bao/srs-02-mang-luoi.md`, `docs/database/02-organization-network.md` vẫn ghi "Sở Xây dựng" và mã `SXD` của tổ chức cấp 2; hàng `tblOrganization` đã đổi sang `SGTVT` bằng V26.
- **Tuấn Anh**: `docker-compose.yml` (phần Docker Compose của Tuấn Anh) đã được thêm hai dòng `STATEMENT_AUTO_CONFIRM_DAYS` và `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL` trong phần `environment` của `server`, theo yêu cầu của Kiên 04/11/2026, đã stage; báo Tuấn Anh; các tài liệu của Tuấn Anh (`docs/specs/tuan-anh/`, `docs/overview/**/tuan-anh/`, `docs/database/06`, `10`) nếu còn nhắc "Sở Xây dựng" thì tự đổi. Bảng `tblPassAllocation*` và công thức DTi không đổi.

Chưa làm, ghi là thiết kế (không xây dựng): chữ ký số của người duyệt (tạm thời chưa làm), tách khoản tranh chấp, xác nhận nhanh khi tính lại, lịch làm việc cho hạn 5 ngày, dọn tệp chờ quyết định không bao giờ được gửi (Q17), thông báo gửi đi.

## Bổ sung 05/11/2026: quyền đọc kỳ

Commit đề xuất: `UNI-73: let SETTLEMENT:READ roles read settlement runs, scoped by organization for operator accountants`

Tệp: xem `PLAN.md` mục bổ sung. Không biến môi trường mới, không migration. Kiểm thử: `TEST.md` mục bổ sung (113 ca đạt, 3 lớp). Việc cần làm sau: khôi phục cổng UNI-69 (`{"task":"UNI-69","vibe":".vibe/UNI-69","step":1,"approvedThrough":0,"awaitingApproval":true,"mode":"auto"}`).
