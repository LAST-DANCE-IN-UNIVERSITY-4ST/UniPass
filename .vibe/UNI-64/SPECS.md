# Spec: UNI-64 — Migration và entity bù trừ

Status: `APPROVED` (31/10/2026, `approve 1`)
Database: `docs/database/08-revenue-clearing.md` §3, §4.8–§4.12, §4.14, §5, §9; `docs/database/01-iam-rbac.md` §7; `docs/database/README.md` (AC-FULL, AC-MIN)
P0: có. Sáu bảng của Kiên thuộc P0 (`00-danh-gia-va-pham-vi.md` §3, sửa ở UNI-55 thành 46 bảng)

## 1. Behavior

Chỉ ghi câu có nguồn. Phần chưa có nguồn nằm ở §4.

### 1.1 Migration mới (một file `V20__clearing_approval.sql`, Q1)

| # | Bảng | Thay đổi | Nguồn |
|---|---|---|---|
| B1 | `tblSettlementRun` | CHECK `Status` thêm `LEVEL_1_APPROVED`: `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED`, `VOID` | srs-08 §3.1, UP-CLR-27; 08 §4.8; Q96 |
| B2 | `tblSettlementRun` | Unique `(PeriodType, PeriodStart) WHERE RunType = 'REGULAR' AND Status <> 'VOID'` | srs-08 §3.1, UP-CLR-17; 08 §4.8 |
| B3 | `tblOperatorStatement` | Thêm `RunVersion smallint NN`, `ConfirmedBy uuid NULL` FK `tblUserAccount`, `ConfirmedAt timestamptz NULL`, `ConfirmComment varchar(500) NULL` | srs-08 §3.1; 08 §4.10; Q16 |
| B4 | `tblOperatorStatement` | CHECK `Status`: `DRAFT`, `CONFIRMED`, `DISPUTED`, `SUPERSEDED`, `FINAL`, `PAYOUT_SCHEDULED`, `PAID`, `PARTIALLY_PAID` | srs-08 §3.1; 08 §4.10 |
| B5 | `tblOperatorStatement` | `CK (Status NOT IN ('CONFIRMED','DISPUTED') OR (ConfirmedBy IS NOT NULL AND ConfirmedAt IS NOT NULL))` và `CK (Status <> 'DISPUTED' OR ConfirmComment IS NOT NULL)` | 08 §4.10 |
| B6 | `tblOperatorStatement` | Unique đổi từ `(SettlementRunId, OrganizationId)` thành `(SettlementRunId, OrganizationId, RunVersion)` | srs-08 §3.1 ("Unique đổi thành"); 08 §4.10 |
| B7 | `tblSettlementLine` | Thêm `RunVersion smallint NN` | srs-08 §3.1; 08 §4.9 |
| B8 | `tblSettlementApproval` | Thêm `RunVersion smallint NN`, `ApprovalPolicyId smallint NN` FK `tblApprovalPolicy` có index | srs-08 §3.1; 08 §4.12; Q100b |
| B9 | `tblSettlementApproval` | `CK (Decision <> 'REJECTED' OR Comment IS NOT NULL)` | srs-08 §3.1, UP-CLR-22; 08 §4.12; Q84 |
| B10 | `tblSettlementApproval` | Unique `(SettlementRunId, RunVersion, ApprovalPolicyId) WHERE Decision = 'APPROVED'` | srs-08 §3.1, UP-CLR-28; 08 §4.12; Q100b |
| B11 | `tblApprovalPolicy` (mới) | Cột theo 08 §4.11: `ApprovalPolicyId smallint` PK, `PolicyCode varchar(40) NN`, `StepNo smallint NN`, `RequiredRoleCode varchar(50) NN`, `RequiredOrganizationType varchar(25) NULL`, `IsMandatory bool NN`, `AppliesWhen varchar(20) NN`. `UX (PolicyCode, StepNo, RequiredRoleCode)`. `CK (AppliesWhen IN ('ALWAYS','HAS_SUBSIDY'))` | srs-08 §3.1, UP-CLR-28; 08 §4.11; Q100a |
| B12 | `tblApprovalPolicy` | Seed 3 dòng: (`SETTLEMENT_DUAL_CONTROL`, 1, `CLEARING_APPROVER`, `CLEARING_CENTER`, true, `ALWAYS`), (…, 2, `REGULATOR_APPROVER`, `REGULATOR`, true, `ALWAYS`), (…, 2, `FINANCE_APPROVER`, `FINANCE_AUTHORITY`, true, `HAS_SUBSIDY`) | 08 §4.11 bảng seed; UP-CLR-28; Q93e, Q100d |
| B13 | `tblStatementEvidence` (mới) | Cột theo 08 §4.14: `StatementEvidenceId bigint` PK, `OperatorStatementId uuid NN` FK có index, `RunVersion smallint NN`, `FileName varchar(255) NN`, `ContentType varchar(50) NN`, `SizeBytes bigint NN`, `StorageKey varchar(300) NN UX`, `Sha256 char(64) NN`, `UploadedBy uuid NN` FK `tblUserAccount`, `UploadedAt timestamptz NN`. ON DELETE RESTRICT | srs-08 §3.1, UP-CLR-29; 08 §4.14, §5; Q94a |
| B14 | `tblRole`, `tblRolePermission` | Thêm vai trò `FINANCE_APPROVER` (`GLOBAL`, `ALL`, `IsSystemRole = true`, tạo bởi `SYSTEM`) với `SETTLEMENT:READ`, `SETTLEMENT:APPROVE`. Tổng 12 vai trò | srs-01 UP-IAM-15; 01 §7 dòng 371, 393, 404; Q93e ("seed như UNI-13": vai trò trong migration) |
| B15 | Trigger | Khi kỳ ở `APPROVED`, `PAYOUT_IN_PROGRESS` hoặc `CLOSED`: kỳ và sao kê của kỳ chỉ được đổi `Status`, `Notes` (chỉ kỳ có cột này) và các cột audit (`UpdatedAt`, `UpdatedBy`, `RowVersion`); dòng kỳ cấm sửa, cấm xóa; `Status` của kỳ chỉ đi tiếp `APPROVED → PAYOUT_IN_PROGRESS → CLOSED`. Cấm xóa kỳ và sao kê của kỳ (Q2b). `Status` của sao kê chỉ đi `CONFIRMED → FINAL`, `FINAL → PAYOUT_SCHEDULED → PAID` hoặc `PARTIALLY_PAID`; không về `DRAFT`, `CONFIRMED`, `DISPUTED` (Q2c) | srs-08 §3.1, UP-CLR-08; 08 §3 "Bất biến"; Q88; Q2, Q2b, Q2c |
| B16 | Trigger | Version cũ (`RunVersion` < `RunVersion` của kỳ): sao kê chỉ được đổi `Status` thành `SUPERSEDED` (và cột audit); dòng kỳ cấm sửa, cấm xóa. Cấm `INSERT` sao kê hay dòng kỳ có `RunVersion` khác `RunVersion` hiện tại của kỳ | srs-08 §3.1, UP-CLR-20; 08 §4.10; Q3 |
| B28 | Trigger | Cấm `INSERT` sao kê hay dòng kỳ vào kỳ ở `APPROVED`, `PAYOUT_IN_PROGRESS`, `CLOSED` | srs-08 UP-CLR-08; Q12 |
| B29 | Trigger | Ở mọi trạng thái: sao kê và dòng kỳ không đổi `SettlementRunId`, `RunVersion`; kỳ không giảm `RunVersion` | srs-08 UP-CLR-08, UP-CLR-20; Q13 (A) |
| B30 | Trigger | Ở mọi trạng thái: sao kê chỉ đổi `Status`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment` và cột audit; dòng kỳ chỉ được gán `OperatorStatementId` một lần khi đang trống. Kỳ ở `PENDING_APPROVAL`, `LEVEL_1_APPROVED` chỉ đổi `Status`, `Notes` và cột audit. Các luật chặt hơn của B15, B16 vẫn áp | 08 §4.9 "Dòng chỉ thêm, không sửa, không xóa"; srs-08 UP-CLR-14; Q14 (B) |
| B31 | Trigger | `tblSettlementApproval` chỉ thêm: cấm `UPDATE`, `DELETE` | srs-08 §3.3 (Q97); 08 §4.12; Q16 (A) |
| B32 | Trigger, index | Trigger đọc kỳ bằng `select … for share` (F2); không thấy kỳ thì để khóa ngoại báo `23503` (F3); index `IX_tblApprovalPolicy_CreatedBy`, `IX_tblApprovalPolicy_UpdatedBy` (F4) | Q17; §1.1 "Mọi khóa ngoại mới có index" |
| B33 | Trigger | Kỳ đang chờ duyệt (`PENDING_APPROVAL`, `LEVEL_1_APPROVED`): cấm chèn, cấm xóa sao kê và dòng kỳ. Dòng kỳ không xóa được ở mọi trạng thái; sai thì tính lại thành version mới | 08 §4.9 "Dòng chỉ thêm, không sửa, không xóa"; srs-08 UP-CLR-08, UP-CLR-14; Q18 (C) |
| B34 | Trigger | Dòng kỳ chỉ được gán (lúc chèn hay lúc sửa) vào sao kê cùng `SettlementRunId`, `RunVersion`, `OrganizationId` với dòng | 08 §4.9, §4.10; srs-08 UP-CLR-08, UP-CLR-20; Q19 (A) |
| B22 | `tblOperatorStatement` | `StatementNo` đổi `varchar(30)` → `varchar(60)` | srs-08 UP-CLR-23; Q4 |
| B23 | `tblApprovalPolicy` | Thêm 5 cột AC-FULL (`CreatedAt`, `CreatedBy`, `UpdatedAt`, `UpdatedBy`, `RowVersion`). Unique `(ApprovalPolicyId, StepNo)` để làm đích khóa ngoại ghép | README dòng 86; Q6a; Q8a |
| B24 | `tblSettlementApproval` | Khóa ngoại ghép `(ApprovalPolicyId, StepNo)` → `tblApprovalPolicy (ApprovalPolicyId, StepNo)`: `StepNo` của lượt duyệt luôn bằng của dòng cấu hình | 08 §4.12; Q8a |
| B25 | `tblStatementEvidence` | Thêm `CreatedAt timestamptz NN default now()`. `CK (SizeBytes > 0)`. `CK (ContentType IN ('application/pdf','image/png','image/jpeg'))` | 08 §4.14; Q6b; Q7 |
| B26 | `tblSettlementLine` | Tạo index `(SettlementRunId, RunVersion, OrganizationId, RevenueClass)` theo 08 §4.9, bỏ index cũ `IX_tblSettlementLine_Run` (chỉ bỏ index, không bỏ cột) | 08 §4.9; Q8b |
| B27 | Tài liệu | Ghi vào `docs/database/08-revenue-clearing.md`: §4.10 kiểu `StatementNo` `varchar(60)` và §9 một dòng nhật ký (Q4); §4.11 cột audit, unique `(ApprovalPolicyId, StepNo)`; §4.12 khóa ngoại ghép; §4.14 `CreatedAt` và hai CK; §2 sơ đồ mermaid thêm quan hệ `tblOperatorStatement ||--o{ tblStatementEvidence` và khối cột `tblStatementEvidence` (sửa sót của UNI-55, Q12b). Ghi `srs-08` §3.1 dòng `StatementNo`. Làm ở bước 4 cùng tài liệu của task | Q4, Q6, Q7, Q8, Q12b |

Mọi khóa ngoại mới có index (`unipass-backend`, mục Database). Mọi hàm trigger có một dòng chú thích nêu nguồn (`unipass-backend`).

### 1.2 Seeder

| # | Thay đổi | Nguồn |
|---|---|---|
| B17 | `StaffSeeder` thêm `STC-003`, tổ chức `STC`, chức danh "Người duyệt trợ giá", vai trò `FINANCE_APPROVER`, email `stc.finance-approver@<SEED_STAFF_EMAIL_DOMAIN>`, mật khẩu từ `SEED_STAFF_PASSWORD`. Tổng 17 nhân viên. Tài khoản đã có thì bỏ qua (giữ luật UNI-13 Q77) | srs-01 §3.3 dòng 160; Q93e |

### 1.3 Mã Java

| # | Thay đổi | Nguồn |
|---|---|---|
| B18a | Viết theo cấu trúc backend hiện tại: lớp mới nằm thẳng trong `vn.unipass.entity`, `vn.unipass.repository`, `vn.unipass.enums` (không gói con), như `TicketOrderLine`, `TicketOrderLineRepository`, `RiderClass`. Mỗi entity có Javadoc nêu file V và mục `docs/database/`, Lombok `@Getter @Setter @SuperBuilder @NoArgsConstructor @AllArgsConstructor @FieldDefaults(PRIVATE)`, cột kiểu bọc (`Long`, `Short`, `Integer`). Khóa ngoại map bằng cột id, không `@ManyToOne`. `tblSettlementRun`, `tblOperatorStatement`, `tblApprovalPolicy` kế thừa `BaseEntity`. Enum chiều tiền riêng `SettlementDirection` (`CR`, `DR`). Repository `@Repository` + `JpaRepository`, chỉ thêm hàm khi cần (task này: `findByPolicyCode` cho test seed). `RequiredRoleCode`, `RequiredOrganizationType` là `String`, như `Role.roleCode`, `Organization.organizationType` | Q9 (a)–(e), sửa 31/10/2026; Q9f. Gói phẳng (Q9g: A). Áp dụng `unipass-backend`, `unipass-clean-code`, `unipass-spring-boot` (Q9 bổ sung) |
| B18 | Entity cho 6 bảng của Kiên: `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval`, `tblApprovalPolicy`, `tblStatementEvidence`. Cột theo migration sau khi chạy V11 và migration mới | `00-module-chia.md` dòng 39; `CLAUDE.md` (Owners); 08 §4.8–§4.12, §4.14 |
| B19 | Repository Spring Data cho 6 entity | Task |
| B20 | Enum cho các cột có CHECK: trạng thái kỳ, loại kỳ, chu kỳ, trạng thái sao kê, loại doanh thu, nguồn tiền, chiều `CR`/`DR`, quyết định duyệt, `AppliesWhen` | 08 §4.8–§4.12; `unipass-spring-boot` (`@Enumerated(EnumType.STRING)`) |
| B21 | Kiểu tiền là `long` (cột `bigint`), không có `null` cho cột tiền NN | `unipass-backend` (Money, Null) |

## 2. Out of scope

- Service, controller, API, màn hình. Task này không có endpoint, nên không có `docs/api/`.
- Luật duyệt ở mức ứng dụng (08 §4.12 luật 2–7: đúng vai trò và loại tổ chức, khác người, cấp 2 sau cấp 1, kiểm `InputDataHash`). Thuộc task duyệt.
- Q101 (lý do "dữ liệu đầu vào đã đổi" ghi ở đâu): srs-08 §3.3 để task code duyệt chốt.
- Luật tệp bằng chứng (loại, 5 MB, 5 tệp, không xóa sau `DISPUTED`, interface lưu trữ, biến `.env`): thuộc task bằng chứng, trừ phần ràng buộc DB hỏi ở Q7.
- `tblPassAllocation`, `tblPassAllocationLine`: bảng của Tuấn Anh. Không tạo entity, không sửa.
- Seeder demo bù trừ (Q89–Q91 của UNI-55): task khác.
- Trang overview UNI-13 (ghi 11 vai trò, 16 nhân viên): UNI-55 đã quyết không sửa.
- Số khóa (8.595, 18.625, 4.000, 216.585 + 83.415): task không tính tiền, không đổi.

## 3. Data

| Bảng | Đọc / ghi | Ghi chú |
|---|---|---|
| `tblSettlementRun`, `tblOperatorStatement`, `tblSettlementLine`, `tblSettlementApproval` | Sửa schema | V11 tạo; migration mới thêm cột, CHECK, unique, trigger |
| `tblApprovalPolicy`, `tblStatementEvidence` | Tạo mới | 08 §4.11, §4.14 |
| `tblRole`, `tblRolePermission` | Seed thêm | Vai trò thứ 12 |
| `tblUserAccount`, `tblStaff`, `tblMfaFactor`, `tblUserRole` | Ghi qua `StaffSeeder` | Tài khoản thứ 17 |
| `tblOrganization` | Đọc | `STC` (V17) |

Không bảng hay cột nào bị xóa hoặc đổi tên. Unique `UX_tblOperatorStatement_Org` được thay theo srs-08 §3.1. Index `IX_tblSettlementLine_Run` được thay theo 08 §4.9 (Q8b). `StatementNo` nới từ `varchar(30)` lên `varchar(60)` (Q4, ghi nhật ký 08 §9).

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | V15/V17 của UNI-13 (schema và seed tách file); `git ls-tree` mọi nhánh (chưa ai dùng V20) | Số và số file migration. Đề xuất: **(A)** một file `V20__clearing_approval.sql` gồm cả cột, trigger, `tblApprovalPolicy` và seed vai trò. (B) hai file: `V20__clearing_approval.sql` (schema, trigger, seed 3 dòng cấu hình) và `V21__finance_approver_seed.sql` (vai trò, quyền), như UNI-13 tách schema và seed | 31/10/2026: "Một file V20" |
| Q2 | 08 §3 "cấm UPDATE số tiền trên run/line/statement"; srs-08 UP-CLR-08; 08 §4.10 (sao kê sang `FINAL` khi kỳ `APPROVED`) | Tài liệu nói "khóa số" nhưng không nói cột nào, mà sau `APPROVED` sao kê vẫn phải đổi `Status` sang `FINAL`. Đề xuất trigger khi kỳ đang `APPROVED` (hoặc sau đó: `PAYOUT_IN_PROGRESS`, `CLOSED`): **(a)** `tblSettlementRun`: cấm đổi mọi cột trừ `Status`, `Notes`, `UpdatedAt`, `UpdatedBy`, `RowVersion`; cấm xóa. **(b)** `tblOperatorStatement` của kỳ đó: cấm đổi mọi cột trừ `Status` và ba cột audit; cấm xóa. **(c)** `tblSettlementLine` của kỳ đó: cấm sửa, cấm xóa. **(d)** `Status` của kỳ chỉ được đi tiếp `APPROVED → PAYOUT_IN_PROGRESS → CLOSED` (không về `DRAFT`, `REJECTED`, `VOID`). Duyệt cả bốn ý, hay sửa ý nào? | 31/10/2026: "Khóa mọi cột trừ Status, Notes và các cột audit. Cấm xóa dòng kỳ. Status của kỳ chỉ được đi tiếp sang PAYOUT_IN_PROGRESS, CLOSED". Còn hai ý chưa nói: Q2b, Q2c |
| Q2b | Q2 (a)(b) đề xuất "cấm xóa" cả kỳ và sao kê; câu trả lời Q2 chỉ nói "Cấm xóa dòng kỳ" | Kỳ đã `APPROVED` (và sau đó) cùng các sao kê của nó có bị cấm xóa không? Đề xuất: **có**, cấm xóa cả kỳ và sao kê, vì xóa một trong hai cũng làm mất số đã duyệt (08 §3 "Bất biến") | 31/10/2026: "Q2b-c : Duyệt" (cấm xóa cả kỳ và sao kê) |
| Q2c | 08 §4.10 (`Status` sao kê: `FINAL`, `PAYOUT_SCHEDULED`, `PAID`, `PARTIALLY_PAID`); Q2 (d) chỉ nói về kỳ | Khi kỳ đã `APPROVED`, `Status` của sao kê được đổi những bước nào? Đề xuất: chỉ `CONFIRMED → FINAL` và `FINAL → PAYOUT_SCHEDULED → PAID` hoặc `PARTIALLY_PAID`. Không cho quay về `DRAFT`, `CONFIRMED`, `DISPUTED`. Nếu không giới hạn, cột `Status` còn mở thì sao kê đã chốt vẫn đổi ngược được | 31/10/2026: "Q2b-c : Duyệt" (theo đề xuất) |
| Q3 | srs-08 §3.1, UP-CLR-20 ("giữ nguyên số tiền, sản lượng, người xác nhận hoặc từ chối, thời điểm và lý do"); §3.3 (version cũ chuyển `SUPERSEDED`) | Khóa version cũ (`RunVersion` của dòng < `RunVersion` của kỳ). Đề xuất: **(a)** `tblOperatorStatement`: cấm xóa; cấm đổi mọi cột trừ `Status` và ba cột audit; `Status` chỉ được đổi thành `SUPERSEDED`. **(b)** `tblSettlementLine`: cấm sửa, cấm xóa. **(c)** Thêm: cấm `INSERT` sao kê hay dòng kỳ có `RunVersion` khác `RunVersion` hiện tại của kỳ, để không ai chèn thêm vào version cũ. Duyệt (a)(b)(c), hay chỉ (a)(b)? | 31/10/2026: "Sao kê cũ chỉ được đổi Status thành SUPERSEDED. Dòng kỳ cũ cấm sửa và cấm xóa. Thêm ý (c): cấm chèn dòng có RunVersion khác version hiện tại" |
| Q4 | V11 `StatementNo varchar(30)`; V03 `OrganizationCode varchar(30)`; srs-08 UP-CLR-23 mẫu `<RunNo>-<OrganizationCode>-V<RunVersion>` | `CLR-20261001-001-TRANSERCO-V1` dài 29 ký tự. Từ version 11 của Transerco đã 31 ký tự, vượt `varchar(30)`, lưu sao kê sẽ lỗi. Mã tổ chức dài tới 30 ký tự thì vượt ngay version 1. **(A)** nới `StatementNo` thành `varchar(60)` (16 + 1 + 30 + 2 + 5 chữ số của `smallint` = 54), ghi nhật ký thay đổi thiết kế 08 §9. (B) giữ `varchar(30)`, chấp nhận lỗi khi tính lại quá 10 lần. (C) giữ `varchar(30)` và đổi mẫu số (hỏi lại Q85). Đề xuất A | 31/10/2026: "Nới thành varchar(60) và ghi vào nhật ký thay đổi thiết kế 08 §9" |
| Q5 | srs-08 §3.1 (cột `NN`); chưa có code nào ghi 4 bảng này | Cột mới `NN` (`RunVersion` ở 3 bảng, `ApprovalPolicyId`) thêm không có giá trị mặc định. DB trống thì chạy được; DB dev đã có dòng tự chèn tay thì migration lỗi, phải xóa DB. Đề xuất: **(A)** thêm `NOT NULL` không mặc định (đúng thiết kế, tiêu chí "DB trống"). (B) thêm mặc định `1` cho `RunVersion` (không làm được cho `ApprovalPolicyId`) | 31/10/2026: "Không mặc định, đúng thiết kế. Chạy được trên DB trống" |
| Q6 | README dòng 86–87 (AC-FULL: `CreatedAt`, `CreatedBy`, `UpdatedAt`, `UpdatedBy`, `RowVersion`; AC-MIN: `CreatedAt` +`CreatedBy`); 08 §4.11 ghi AC-FULL, §4.14 ghi AC-MIN, nhưng bảng cột không liệt kê cột audit | **(a)** `tblApprovalPolicy` thêm đủ 5 cột AC-FULL? Đề xuất có. **(b)** `tblStatementEvidence` đã có `UploadedBy`, `UploadedAt`. Đề xuất thêm `CreatedAt timestamptz NN default now()` như `tblSettlementApproval` (có cả `DecidedAt` và `CreatedAt`), không thêm `CreatedBy` vì trùng `UploadedBy` | 31/10/2026: "tblApprovalPolicy thêm đủ 5 cột AC-FULL. tblStatementEvidence thêm CreatedAt" |
| Q7 | 08 §4.14 (`SizeBytes > 0`, `ContentType` là 3 loại, `RunVersion` bằng của sao kê, luật 3 không xóa sau `DISPUTED`) | Ràng buộc DB của `tblStatementEvidence` trong task này. Đề xuất: **(a)** `CK (SizeBytes > 0)`; **(b)** `CK (ContentType IN ('application/pdf','image/png','image/jpeg'))`; **(c)** `RunVersion` bằng của sao kê và luật không xóa, không thay: để task bằng chứng làm (service hoặc trigger lúc đó). Hay làm trigger (c) luôn ở đây? | 31/10/2026: "CK SizeBytes > 0 và CK ContentType (3 loại). Luật không xóa, không thay tệp để task bằng chứng làm" |
| Q8 | 08 §4.12 (`StepNo` "bằng `StepNo` của dòng cấu hình"); 08 §4.9 index `(SettlementRunId, RunVersion, OrganizationId, RevenueClass)`; V11 có `IX_tblSettlementLine_Run (SettlementRunId, OrganizationId, RevenueClass)` | **(a)** `tblSettlementApproval.StepNo` phải bằng `StepNo` của dòng cấu hình: kiểm ở DB (thêm unique `(ApprovalPolicyId, StepNo)` cho `tblApprovalPolicy` và FK ghép) hay để service duyệt kiểm? Đề xuất DB, vì rẻ và chống ghi sai. **(b)** Index dòng kỳ: tạo index mới theo 08 §4.9 và bỏ `IX_tblSettlementLine_Run` cũ (index thừa, không phải cột)? Đề xuất có | 31/10/2026: "(a) Kiểm ở DB bằng khóa ngoại ghép. (b) Có" |
| Q9 | `entity/`, `enums/`, `repository/` đang phẳng (14 entity); `unipass-spring-boot` ("quá năm lớp thì thêm gói con theo tính năng", "không chuyển lớp cũ"); mẫu `FareMedium` map khóa ngoại bằng cột id | Cách viết mã Java. Đề xuất: **(a)** lớp mới vào gói con `clearing` (`entity.clearing`, `repository.clearing`, `enums.clearing`), lớp cũ giữ nguyên. **(b)** Khóa ngoại map bằng cột id (`UUID settlementRunId`), không `@ManyToOne`, như `FareMedium`. **(c)** `tblSettlementRun`, `tblOperatorStatement`, `tblApprovalPolicy` kế thừa `BaseEntity` (có `RowVersion`); ba bảng còn lại không. **(d)** Repository chỉ là `JpaRepository`, thêm hàm tìm khi task sau cần (task này chỉ thêm `findByPolicyCode` cho test seed). **(e)** Enum chiều tiền mới `SettlementDirection` (`CR`, `DR`), không dùng lại `LedgerDirection` của ví. **(f)** `RequiredOrganizationType`, `RequiredRoleCode` để `String`, vì chưa có enum loại tổ chức và mã vai trò | 31/10/2026: "Gói con clearing. Khóa ngoại map bằng cột id. Ba bảng kế thừa BaseEntity. Enum riêng SettlementDirection. Repository chỉ thêm hàm khi cần" (ý a–e). **Sửa cùng ngày:** "với Q9 sửa lại cho tôi viết theo cấu trúc backend hiện tại". Ý (a) đổi: không gói con `clearing`, lớp mới vào thẳng `entity/`, `repository/`, `enums/` như các lớp đang có. Ý (b)–(e) đã khớp cấu trúc hiện tại, giữ. **Bổ sung cùng ngày:** "Q9 dùng skill unipass-backend, unipass-clean-code, unipass-springboot". Hai nguồn lệch về gói: Q9g |
| Q9g | `.claude/rules/unipass-spring-boot.md` ("When a layer folder holds more than about five classes, add a sub-package per feature … `clearing` … Do not move existing classes"); code hiện tại: `entity/` (20 lớp), `repository/`, `enums/`, `service/` phẳng, chỉ `dto/request`, `dto/response` có gói con `auth`, `fare`, `ticket`, `wallet` | Câu "viết theo cấu trúc backend hiện tại" cho ra gói phẳng; skill `unipass-spring-boot` bảo lớp mới vào gói con `clearing` vì `entity/` đã quá năm lớp. Chọn: **(A)** phẳng, như code hiện tại: `entity/SettlementRun.java`, `repository/SettlementRunRepository.java`, `enums/SettlementRunStatus.java`. (B) gói con theo skill: `entity/clearing/SettlementRun.java`, `repository/clearing/…`, `enums/clearing/…`, lớp cũ giữ nguyên. Đề xuất A, vì đó là câu sửa Q9 gần nhất của bạn và mọi lớp entity, repository, enum đang có đều phẳng; phần còn lại của ba skill (Lombok, chú thích mỗi hàm, tiền `long`, không `null`, `@Enumerated(STRING)`, index cho khóa ngoại, không bí mật trong mã) áp dụng đủ | 31/10/2026: "Q9g chọn A dto có gói con code theo cấu trúc server hiện tại". Entity, repository, enum phẳng; DTO (nếu task sau có) theo gói con như `dto/request/<feature>`. Task này không có DTO |
| Q9f | Q9 (f); 01 §4 (`tblRole.RoleCode` là chuỗi), 02 §4.1 (`OrganizationType` là chuỗi) | `tblApprovalPolicy.RequiredRoleCode` và `RequiredOrganizationType` trong entity để `String`, hay tạo enum mới? Đề xuất `String`: repo chưa có enum mã vai trò và loại tổ chức, tạo mới thì phải đồng bộ với seed của UNI-13 | 31/10/2026, suy từ câu sửa Q9 "viết theo cấu trúc backend hiện tại": `String`, vì `Role.roleCode` và `Organization.organizationType` đang là `String`. Người dùng sửa nếu không đúng ý |
| Q10 | `SchemaMigrationTest` (assert version "19"); `IamSeedScenarioTest` T6 (11 vai trò), T9, T10, T12 (16 nhân viên) của UNI-13 | Thêm V20, vai trò 12 và nhân viên 17 làm 5 test cũ của bạn hỏng. Đề xuất sửa số mong đợi trong 5 test đó theo Q93 (12 vai trò, 17 nhân viên, version mới), ghi rõ nguồn Q93 ngay dòng test, và thêm `FINANCE_APPROVER`, `STC-003` vào danh sách mong đợi. Không sửa giá trị nào khác. Được không? | 31/10/2026: "Q10 duyệt" |
| Q12 | srs-08 UP-CLR-08 ("Sau khi duyệt, số của kỳ không sửa"); 08 §3 "Bất biến"; câu trả lời Q2 (sửa, xóa) và Q3c (chèn sai version). Phát hiện ở bước 3 khi đọc tĩnh | Trigger hiện chặn sửa và xóa sau duyệt, nhưng kỳ `APPROVED` vẫn **chèn thêm** được sao kê hay dòng kỳ mới nếu cùng `RunVersion` (ví dụ thêm một dòng `PASS_PRORATA` cho Metro sau khi Sở Xây dựng đã duyệt), làm số của kỳ đã duyệt đổi mà không ai duyệt lại. (A) Chặn: trigger từ chối `INSERT` sao kê và dòng kỳ khi kỳ ở `APPROVED`, `PAYOUT_IN_PROGRESS`, `CLOSED`. (B) Để mở, task chạy kỳ tự giữ. Đề xuất A (một điều kiện thêm vào hai hàm trigger đã có, thêm ca T37) | 31/10/2026: "Q12: chon A" |
| Q12b | 08 §2 (sơ đồ mermaid không có `tblStatementEvidence`), 08 §4.14 và §5 (đã có từ UNI-55) | Người dùng phát hiện UNI-55 thêm `tblStatementEvidence` nhưng quên sơ đồ quan hệ ở 08 §2. (A) Gộp vào B27 của UNI-64 (bước 4). (B) Sửa ngay bằng task tài liệu riêng | 31/10/2026: "Chọn đề xuất A". Chỉ là tài liệu, không đổi code hay test |
| Q13 | REVIEW.md F1, R1; srs-08 UP-CLR-08, UP-CLR-20; Q3c, Q12 (chỉ nói `INSERT`) | Lách khóa bằng `UPDATE`: (1) đổi `SettlementRunId` của sao kê/dòng kỳ từ kỳ đang mở sang kỳ đã duyệt; (2) hạ `RunVersion` của dòng xuống version cũ; (3) hạ `tblSettlementRun.RunVersion` (2 → 1) làm version cũ thành "hiện tại", sửa được. (A) Cấm đổi `SettlementRunId`, `RunVersion` của sao kê và dòng kỳ ở mọi trạng thái, cấm giảm `RunVersion` của kỳ. (B) Áp luật `INSERT` cho `UPDATE` khi hai cột đó đổi, cấm giảm `RunVersion` của kỳ. (C) Để service giữ. Đề xuất A | 31/10/2026: "Duyệt đề xuất" (A) |
| Q14 | REVIEW.md R2; 08 §4.9 "Dòng chỉ thêm, không sửa, không xóa"; 08 §5 "RESTRICT sau CALCULATED"; srs-08 UP-CLR-14 (tính lại = version mới); câu trả lời Q2 (khóa từ `APPROVED`) | Trước `APPROVED`, số tiền của sao kê đã `CONFIRMED` và của dòng kỳ vẫn sửa được (ví dụ sửa `AmountVnd` sau khi cấp 1 duyệt, cấp 2 duyệt số cấp 1 chưa thấy). `InputDataHash` chỉ băm id, không bắt được. (A) Giữ Q2, khóa từ `APPROVED`; ghi 08 §4.9, §5 là luật service. (B) Sao kê và dòng kỳ: cột số khóa ngay từ lúc chèn ở mọi trạng thái (sai thì tính lại thành version mới); dòng kỳ chỉ được gán `OperatorStatementId` một lần khi đang trống; sao kê vẫn đổi được `Status`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`. Kỳ: cột số khóa cả khi `PENDING_APPROVAL`, `LEVEL_1_APPROVED`. (C) Khóa từ `PENDING_APPROVAL`. Đề xuất B | 31/10/2026: "Duyệt đề xuất" (B) |
| Q15 | REVIEW.md R3; Q2c, Q3a | Sao kê version cũ trong kỳ đã duyệt: Q3a (chỉ được thành `SUPERSEDED`) hay Q2c (chỉ 4 bước tiến) thắng? (A) Q3a thắng, như mã hiện tại: chuyển `SUPERSEDED` không đổi số. (B) Q2c thắng: không đổi gì. (C) Chỉ cho `→ SUPERSEDED` khi kỳ chưa khóa. Đề xuất A | 31/10/2026: "Duyệt đề xuất" (A, giữ mã hiện tại) |
| Q16 | REVIEW.md R4; srs-08 §3.3 "dấu vết người duyệt … nằm ở `tblSettlementApproval`" (Q97); 08 §4.12 "nhật ký duyệt" | `tblSettlementApproval` hiện sửa và xóa được, kể cả sau duyệt. (A) Trigger trong V20: chỉ thêm, cấm `UPDATE`, `DELETE`. (B) Để task duyệt làm. (C) Không khóa. Đề xuất A | 31/10/2026: "Duyệt đề xuất" (A) |
| Q17 | REVIEW.md F2–F5 (Minor, trong file của `PLAN.md`) | UniBot sửa luôn: F2 trigger đọc kỳ bằng `select … for share` để lệnh ghi dòng con chờ giao dịch duyệt; F3 không thấy kỳ thì để khóa ngoại báo `23503`; F4 thêm index cho `tblApprovalPolicy.CreatedBy`, `UpdatedBy` (đúng câu spec "mọi khóa ngoại mới có index", bỏ ngoại lệ tự đặt ở `PLAN.md`); F5 thêm ca test cho `PAYOUT_IN_PROGRESS`, `CLOSED`, bước nhảy `APPROVED → CLOSED`/`VOID`, `PARTIALLY_PAID`, `save()` qua JPA của kỳ đã duyệt. Đồng ý? | 31/10/2026: "Duyệt đề xuất" (đồng ý sửa F2–F5) |
| Q18 | REVIEW.md D1; 08 §4.9 "Dòng chỉ thêm, không sửa, không xóa"; Q12 (chặn chèn từ `APPROVED`); Q14 (khóa cột, không nói chèn và xóa) | Kỳ đang chờ duyệt (`PENDING_APPROVAL`, `LEVEL_1_APPROVED`) vẫn chèn được sao kê và dòng kỳ mới cùng version, và xóa được sao kê và dòng kỳ của version hiện tại: cấp 2 có thể duyệt một bộ dòng cấp 1 chưa thấy. (A) Giữ mã, task duyệt tự kiểm. (B) Trigger chặn chèn, xóa sao kê và dòng kỳ khi kỳ đang chờ duyệt. (C) Như B, thêm cấm xóa dòng kỳ ở mọi trạng thái (đúng chữ 08 §4.9); sai thì tính lại thành version mới. Đề xuất C | 31/10/2026: "Duyệt Q18: C" |
| Q19 | REVIEW-2.md N1; 08 §4.9 (`OperatorStatementId` gán sau khi gom sao kê), §4.10 (một sao kê mỗi tổ chức mỗi version); Q14 (chỉ gán một lần khi trống) | Gán `OperatorStatementId` cho dòng kỳ hiện chỉ kiểm "một lần, khi trống". Một dòng của kỳ đang mở gắn được vào sao kê đã duyệt của kỳ khác, sao kê `SUPERSEDED`, hay sao kê của nhà vận hành khác. (A) Trigger dòng kỳ kiểm sao kê được gán có cùng `SettlementRunId`, `RunVersion`, `OrganizationId` với dòng. (B) Khóa ngoại ghép tới unique mới `(OperatorStatementId, SettlementRunId, RunVersion, OrganizationId)` của `tblOperatorStatement`. (C) Để service, ghi rõ ở 08 §4.9. Đề xuất A | 31/10/2026: "Q19: A" |
| Q20 | REVIEW-2.md N2–N5 (Minor, trong file của `PLAN.md` và tài liệu B27) | UniBot sửa luôn: N2 Javadoc của `SettlementRun`, `OperatorStatement`, `SettlementLine` theo luật sau Q14, Q18; N3 08 §3, §4.12, §5 ("RESTRICT sau CALCULATED" thành "không xóa") cho khớp trigger; N4 thêm ca test cho unique và CHECK của `tblApprovalPolicy` (B11), cấm xóa sao kê còn bằng chứng (B13), và một ca hai kết nối cho `for share` (dùng `lock_timeout`, không `sleep`); N5 sửa ba chỗ chữ ở overview. Đồng ý? | 31/10/2026: "Q20: đồng ý" |
| Q11 | git: nhánh hiện tại `feat/UNI-55`, đã merge vào develop | Làm UNI-64 trên nhánh nào? Đề xuất bạn tự tạo `feat/UNI-64` từ `develop` trước bước 3 (agent không tạo nhánh) | 31/10/2026: "đã tạo nhánh feat/UNI-64" (kiểm: `git branch --show-current` = `feat/UNI-64`) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện hay công cụ | | | | Flyway, Spring Data JPA, Lombok đã có |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC` (bước 4, 31/10/2026: T1–T68 và U1–U9 đạt, toàn bộ `server/` 511/511; mọi câu hỏi Q1–Q20 đã có trả lời; không còn Blocker, Major mở)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1, B2 | `V20__clearing_approval.sql` §1 | T6, T7, T8 | Khớp khi đọc | Đạt (T1, T6–T8) |
| B3–B6, B22 | V20 §2 | T9–T12 | Khớp khi đọc | Đạt |
| B7, B26 | V20 §3 | T31–T33, T36 | Khớp khi đọc | Đạt |
| B11, B12, B23 | V20 §4 | T3, T34, T66, T67 | Khớp khi đọc | Đạt |
| B8–B10, B24 | V20 §5 | T13–T16 | Khớp khi đọc | Đạt. T15 sửa fixture sau Q14, không sửa kỳ vọng (TEST.md) |
| B13, B25 | V20 §6 | T17–T19, T68 | Khớp khi đọc | Đạt. T18 đổi đầu vào sang `application/msword`, không sửa kỳ vọng (TEST.md) |
| B15 | V20 §7 `unipass_settlement_run_lock`, `unipass_operator_statement_lock`, `unipass_settlement_line_lock` | T20–T28; thêm T49–T55 (REVIEW F5) | Khớp khi đọc | Đạt (T20–T28, T49–T55) |
| B16 | V20 §7 `unipass_operator_statement_lock`, `unipass_settlement_line_lock` | T29–T33, T61 | Khớp khi đọc | Đạt. Q15 (sao kê version cũ của kỳ đã khóa sang `SUPERSEDED`) có ca T61 |
| B28 | V20 §7 `unipass_operator_statement_lock`, `unipass_settlement_line_lock` (nhánh `INSERT`) | T37 | Khớp khi đọc (thêm ở bước 3, Q12) | Đạt |
| B29 | V20 §7 ba trigger khóa (`V20:138`, `V20:205-208`, `V20:283-286`) | T38–T41 | Thêm sau review vòng 1 (Q13) | Đạt |
| B30 | V20 §7 ba trigger khóa (`V20:142-146`, `V20:243-245`, `V20:303-306`) | T33, T42–T47 | Thêm sau review vòng 1 (Q14) | Đạt |
| B31 | V20 §7 `unipass_settlement_approval_append_only` | T48 | Thêm sau review vòng 1 (Q16) | Đạt |
| B32 | V20 §4 (index), §7 (`for share`, `if not found`) | T36, T56, T65 | Thêm sau review vòng 1 (Q17) | Đạt: F2 (T65, hai kết nối), F3 (T56), F4 (T36) |
| B33 | V20 §7 `unipass_operator_statement_lock`, `unipass_settlement_line_lock` | T57–T60 | Thêm sau Q18 | Đạt |
| B34 | V20 §7 `unipass_settlement_line_check_statement`, `unipass_settlement_line_lock` | T62–T64 | Thêm sau Q19 | Đạt |
| B14 | V20 §8 | T4 | Khớp khi đọc | Đạt |
| B17 | `StaffSeeder.STAFF` | T5, T35 | Khớp khi đọc | Đạt |
| B18–B21, B18a | 6 entity, 6 repository, 9 enum | T2, T34, U1–U9 | Khớp khi đọc | Đạt |
| B27 | `docs/database/08-revenue-clearing.md` §2, §4.10, §4.11, §4.12, §4.14, §9; `srs-08` §3.1 | Đọc tài liệu | Làm ở bước 4 | Đã ghi: 08 dòng 80, 107 (sơ đồ), 353, 387, 417, 465–467, 562–564; srs-08 dòng 102 |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt khi đọc: gói phẳng, Javadoc nguồn, Lombok như lớp cũ, tiền `Long`, `char(n)` có `@JdbcTypeCode(CHAR)`, khóa ngoại nghiệp vụ có index, không bí mật | Đạt: bốn hàm trigger đều có chú thích nguồn; mọi khóa ngoại mới có index, kể cả `tblApprovalPolicy.CreatedBy`, `UpdatedBy` (Q17, T36) |
| Logic | Đạt khi đọc. Không có công thức tiền | Đạt: bốn trigger khớp PLAN §3 và B15, B16, B28–B32. Không có công thức tiền, không số khóa nào đổi |
| Ca trong TEST.md | Chưa chạy | Đạt hết T1–T68: ba lớp kịch bản 107/107 (74 + 24 + 9); toàn bộ `server/` 511/511, 0 lỗi, 0 bỏ qua (31/10/2026, sau Q19, Q20). Không sửa số mong đợi ngoài Q10 |
| Unit test | Chưa chạy | Đạt U1–U9: `ClearingEnumsTest` 9/9 (31/10/2026) |

Ghi chú bước 3:

- Không có câu hỏi CRITICAL mới: luật khóa (trạng thái, cột, xóa) theo đúng Q2, Q2b, Q2c, Q3.
- Q12 (CRITICAL, phát hiện khi đọc tĩnh): kỳ đã duyệt vẫn chèn được sao kê hay dòng kỳ mới cùng `RunVersion`. Trả lời "Q12: chon A": hai trigger chặn `INSERT` vào kỳ đã khóa. Đã sửa V20, thêm T37.
- Chỗ spec không nói, code để mở (không CRITICAL): sao kê `PARTIALLY_PAID` không đi tiếp `PAID`, vì Q2c không liệt kê bước này; chi trả ngoài P0.
- Khóa ngoại `CreatedBy`/`UpdatedBy` của `tblApprovalPolicy` không có index riêng, như V18 (cột audit).

Ghi chú bước 4 (sau review vòng 1):

- Ghi chú bước 3 cuối cùng không còn đúng: đã thêm hai index theo Q17 (F4).
- Số test lấy từ `server/target/surefire-reports/*.txt` (31/10/2026 18:14–18:17), khớp TEST.md.
- Q15 có ca T61; F2 có ca hai kết nối T65 (sau Q20).
- D1 trả lời ở Q18 (C), sửa V20, ca T57–T60.

Ghi chú bước 4 (sau review vòng 2):

- N1 trả lời ở Q19 (A): dòng kỳ chỉ gán vào sao kê cùng kỳ, version, tổ chức; ca T62–T64.
- N2–N5 sửa theo Q20: Javadoc ba entity, 08 §3, §4.12, §5, ba chỗ chữ ở overview, ca T65–T68.
- Ba vòng sửa đã dùng hết (vòng 1: Q13–Q17; vòng 2: Q18; vòng 3: Q19, Q20).
