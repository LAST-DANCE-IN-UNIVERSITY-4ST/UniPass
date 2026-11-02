# Delivery: UNI-64

## What landed

Migration và entity cho phân hệ bù trừ (Chia & Duyệt, Kiên), theo srs-08 §3.1 và các câu trả lời Q1–Q20 ở `SPECS.md` §4.

Migration `V20__clearing_approval.sql`:

- `tblSettlementRun`: CHECK `Status` thêm `LEVEL_1_APPROVED`; một kỳ `REGULAR` chưa `VOID` mỗi (`PeriodType`, `PeriodStart`) (UP-CLR-17).
- `tblOperatorStatement`: thêm `RunVersion`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`; CHECK `Status` thêm `CONFIRMED`, `DISPUTED`, `SUPERSEDED`; hai CK xác nhận; unique `(SettlementRunId, OrganizationId, RunVersion)`; `StatementNo` nới thành `varchar(60)` (Q4).
- `tblSettlementLine`: thêm `RunVersion`; index theo 08 §4.9 thay index V11.
- `tblSettlementApproval`: thêm `RunVersion`, `ApprovalPolicyId` (khóa ngoại ghép với `StepNo`); CK lý do khi từ chối; một lượt `APPROVED` mỗi dòng cấu hình mỗi version.
- Bảng mới `tblApprovalPolicy` (cột `AppliesWhen`, 5 cột audit, seed 3 dòng) và `tblStatementEvidence` (CK kích thước, CK loại tệp).
- Bốn trigger:
  - Kỳ: không giảm version; trong lúc chờ duyệt và từ `APPROVED` chỉ đổi `Status`, `Notes`, cột audit; kỳ đã duyệt không xóa, `Status` chỉ đi tiếp.
  - Sao kê: số không đổi sau khi ghi; không chuyển kỳ hay version; version cũ chỉ chuyển `SUPERSEDED`; không chèn, không xóa khi kỳ chờ duyệt hay đã duyệt; sau duyệt chỉ `CONFIRMED → FINAL → PAYOUT_SCHEDULED → PAID/PARTIALLY_PAID`.
  - Dòng kỳ: chỉ thêm, không sửa số, không xóa; chỉ gán `OperatorStatementId` một lần, vào sao kê cùng kỳ, version, tổ chức; không chèn khi kỳ chờ duyệt hay đã duyệt.
  - Nhật ký duyệt: chỉ thêm.
- Vai trò thứ 12 `FINANCE_APPROVER` với `SETTLEMENT:READ`, `SETTLEMENT:APPROVE`.

Java:

- `StaffSeeder` thêm `STC-003` (Sở Tài chính, "Người duyệt trợ giá", `FINANCE_APPROVER`): 17 nhân viên.
- 6 entity, 6 repository, 9 enum cho `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval`, `tblApprovalPolicy`, `tblStatementEvidence`. Gói phẳng `entity/`, `repository/`, `enums/` (Q9g).

Không có service, controller hay endpoint; `docs/api/` không đổi.

## Files to add

Đã `git add`:

| Nhóm | File |
|---|---|
| Migration | `server/src/main/resources/db/migration/V20__clearing_approval.sql` |
| Seeder | `server/src/main/java/vn/unipass/database/StaffSeeder.java` |
| Entity | `server/src/main/java/vn/unipass/entity/{SettlementRun,OperatorStatement,SettlementLine,SettlementApproval,ApprovalPolicy,StatementEvidence}.java` |
| Repository | `server/src/main/java/vn/unipass/repository/{SettlementRun,OperatorStatement,SettlementLine,SettlementApproval,ApprovalPolicy,StatementEvidence}Repository.java` |
| Enum | `server/src/main/java/vn/unipass/enums/{SettlementRunStatus,SettlementRunType,SettlementPeriodType,OperatorStatementStatus,RevenueClass,FundingSource,SettlementDirection,ApprovalDecision,ApprovalAppliesWhen}.java` |
| Test mới | `server/src/test/java/vn/unipass/clearing/ClearingSchemaScenarioTest.java`, `server/src/test/java/vn/unipass/enums/ClearingEnumsTest.java` |
| Test sửa (Q10) | `server/src/test/java/vn/unipass/SchemaMigrationTest.java`, `server/src/test/java/vn/unipass/auth/IamSeedScenarioTest.java` |
| Tài liệu thiết kế | `docs/database/08-revenue-clearing.md`, `docs/specs/kien/srs-08-bu-tru.md` |
| Overview | `docs/overview/chuong-1-co-so/kien/uni-64-migration-bu-tru.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-64-migration-bu-tru.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-64-migration-bu-tru.md`, `docs/overview/00-muc-luc.md` |
| Hồ sơ task | `.vibe/UNI-64/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`) |

Không stage `.env`, `.cursor/agent-gate.json`.

## Commit message

`UNI-64: add the clearing schema V20 with approval policy, statement evidence, lock triggers and FINANCE_APPROVER, plus clearing entities`

## Human does this

1. Xem các file đã stage (`git diff --cached --stat`).
2. Commit với message ở trên trên nhánh `feat/UNI-64`.
3. Push và mở PR vào `develop` khi muốn. Rồi gửi `approve 5`.

## Run

Từ gốc repo (cần Docker cho PostgreSQL):

```bash
unipass test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest,ClearingEnumsTest'
unipass test
```

Flyway tự áp V20 khi server khởi động. V20 thêm cột `NOT NULL` không mặc định vào 4 bảng bù trừ (Q5): DB dev nào đã tự chèn dòng vào các bảng này thì migration sẽ lỗi, phải xóa các dòng đó hoặc tạo lại DB.

Lưu ý máy Windows, Git Bash (gặp khi chạy task này, không phải lỗi mã):

- `.env` có BOM UTF-8 thì `scripts/unipass.sh` dừng ở dòng 1. Lưu lại `.env` dạng UTF-8 không BOM.
- Git Bash đổi `API_BASE_PATH=/api/v1` thành đường dẫn Windows khi gọi Java. Chạy với `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`.
- `SEED_WALLET_DEMO=true` làm `AuthScenarioSupport` (UNI-13) không xóa được hành khách. Để `false` khi chạy test.

## Config

Không thêm biến môi trường. `STC-003` dùng `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD` có sẵn. Test dùng `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_USER`, `POSTGRES_PASSWORD`.

## Tests that passed

| Phạm vi | Lệnh | Kết quả |
|---|---|---|
| Kịch bản T1–T68 | `unipass test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest'` | 107/107 (74 + 24 + 9) |
| Unit U1–U9 | `unipass test 'ClearingEnumsTest'` | 9/9 |
| Toàn bộ `server/` | `unipass test` | 511/511, 0 lỗi, 0 bỏ qua (31/10/2026) |

Review: vòng 1 `KHÔNG KHỚP` (đã xử lý theo Q13–Q18), vòng 2 điểm 2/3 (thiếu ca test, đã bổ sung T65–T68 theo Q20). Kết luận cuối `KHỚP SPEC` (`SPECS.md` §6).

## Thay đổi thiết kế cần báo team

Không bảng hay cột nào bị xóa, đổi tên hay chuyển bảng. Thay đổi ghi ở `docs/database/08-revenue-clearing.md` §9.

| Báo ai | Nội dung | Chỗ ghi |
|---|---|---|
| Cả nhóm | Migration mới V20. Ai đang làm migration thì đánh số từ V21 | `server/src/main/resources/db/migration/` |
| Cả nhóm | 12 vai trò (thêm `FINANCE_APPROVER`), 17 nhân viên seed (thêm `STC-003`) | 01 §7, srs-01 §3.3 |
| Tuấn Anh | Trigger mới chỉ khóa bảng của Kiên; `tblPassAllocation`, `tblPassAllocationLine` không đổi. Task tính kỳ sẽ ghi dòng kỳ theo luật "chỉ thêm, không xóa" | 08 §4.9, §9 |
| Kiên (task tính kỳ, task duyệt) | Lỗi trigger trả `SQLSTATE P0001` kèm câu tiếng Anh; service cần đổi sang `ErrorCode` (REVIEW P1). Kỳ `PARTIALLY_PAID` chưa đi tiếp `PAID` (chi trả ngoài P0). Task tính lại phải chuyển sao kê version cũ sang `SUPERSEDED` trong cùng giao dịch tăng `RunVersion` (REVIEW P3). Luật không xóa bằng chứng sau `DISPUTED` để task bằng chứng làm (Q7) | `REVIEW.md` §4 |
| Kiên | `StatementNo` nới `varchar(30)` → `varchar(60)` | 08 §4.10, §9 |
