# Plan: UNI-64 — Migration và entity bù trừ

Status: `APPROVED` (auto-advance, covered by `approve 1`, 31/10/2026)
Spec: `.vibe/UNI-64/SPECS.md` (`APPROVED`)

## 1. Framework

Spring Boot 3.4 (`server/`), Flyway, Spring Data JPA, Lombok. Không có endpoint, không có màn hình, không có công thức tiền. Skill: `unipass-backend`, `unipass-clean-code`, `unipass-spring-boot` (Q9). Gói phẳng (Q9g: A).

Task không tính giá, cước hay phân bổ, nên không có ca 8.595, giữ/nhả buýt hay 216.585 + 83.415 (các số khóa không đổi, SPECS §2).

## 2. Files

### 2.1 Migration

`server/src/main/resources/db/migration/V20__clearing_approval.sql` (Q1: một file). Thứ tự trong file:

| # | Phần | Spec |
|---|---|---|
| 1 | `tblSettlementRun`: thay `CK_tblSettlementRun_Status` (thêm `LEVEL_1_APPROVED`); unique index một phần `UX_tblSettlementRun_Regular (PeriodType, PeriodStart) WHERE RunType = 'REGULAR' AND Status <> 'VOID'` | B1, B2 |
| 2 | `tblOperatorStatement`: thêm `RunVersion smallint not null`, `ConfirmedBy uuid references tblUserAccount`, `ConfirmedAt timestamptz`, `ConfirmComment varchar(500)`; `StatementNo` → `varchar(60)`; thay `CK_tblOperatorStatement_Status`; thêm `CK_tblOperatorStatement_Confirmed`, `CK_tblOperatorStatement_DisputeReason`; bỏ `UX_tblOperatorStatement_Org`, thêm `UX_tblOperatorStatement_OrgVersion (SettlementRunId, OrganizationId, RunVersion)`; index `IX_tblOperatorStatement_ConfirmedBy` | B3–B6, B22 |
| 3 | `tblSettlementLine`: thêm `RunVersion smallint not null`; bỏ `IX_tblSettlementLine_Run`, tạo `IX_tblSettlementLine_RunVersion (SettlementRunId, RunVersion, OrganizationId, RevenueClass)` | B7, B26 |
| 4 | `tblApprovalPolicy`: tạo bảng (`ApprovalPolicyId smallint generated always as identity`, như `tblRole`), 5 cột AC-FULL; `UX_tblApprovalPolicy_Step (PolicyCode, StepNo, RequiredRoleCode)`, `UX_tblApprovalPolicy_IdStep (ApprovalPolicyId, StepNo)`, `CK_tblApprovalPolicy_AppliesWhen`; seed 3 dòng, `CreatedBy`/`UpdatedBy` = `SYSTEM` | B11, B12, B23 |
| 5 | `tblSettlementApproval`: thêm `RunVersion smallint not null`, `ApprovalPolicyId smallint not null`; `FK_tblSettlementApproval_PolicyStep (ApprovalPolicyId, StepNo) references tblApprovalPolicy (ApprovalPolicyId, StepNo)`; index `IX_tblSettlementApproval_PolicyStep`; `CK_tblSettlementApproval_RejectReason`; unique index một phần `UX_tblSettlementApproval_Approved (SettlementRunId, RunVersion, ApprovalPolicyId) WHERE Decision = 'APPROVED'` | B8–B10, B24 |
| 6 | `tblStatementEvidence`: tạo bảng theo 08 §4.14 + `CreatedAt`; `UX_tblStatementEvidence_StorageKey`; `CK_tblStatementEvidence_Size`, `CK_tblStatementEvidence_ContentType`; index `IX_tblStatementEvidence_Statement`, `IX_tblStatementEvidence_UploadedBy` | B13, B25 |
| 7 | Trigger khóa số sau duyệt và khóa version cũ (§3) | B15, B16 |
| 8 | Vai trò `FINANCE_APPROVER` và hai quyền, `CreatedBy` = `SYSTEM` | B14 |

Cột `NOT NULL` mới không có mặc định (Q5). Mọi khóa ngoại mới có index, kể cả `IX_tblApprovalPolicy_CreatedBy`, `IX_tblApprovalPolicy_UpdatedBy` (sửa sau review vòng 1, Q17 F4: ngoại lệ "như V18" ở bản trước không có câu trả lời của người).

### 2.2 Java (production)

| File | Việc | Spec |
|---|---|---|
| `server/src/main/java/vn/unipass/database/StaffSeeder.java` | Thêm dòng `STC-003` ("Người duyệt trợ giá", `FINANCE_APPROVER`, `stc.finance-approver`). Javadoc "16" → "17" | B17 |
| `server/src/main/java/vn/unipass/entity/SettlementRun.java` | Entity `tblSettlementRun`, kế thừa `BaseEntity`, id `UUID` gán bởi code (như `Payment`) | B18 |
| `server/src/main/java/vn/unipass/entity/OperatorStatement.java` | Entity `tblOperatorStatement`, kế thừa `BaseEntity` | B18 |
| `server/src/main/java/vn/unipass/entity/SettlementLine.java` | Entity `tblSettlementLine`, id `Long` identity, `CreatedAt` | B18 |
| `server/src/main/java/vn/unipass/entity/SettlementApproval.java` | Entity `tblSettlementApproval`, id `Long` identity, `CreatedAt` | B18 |
| `server/src/main/java/vn/unipass/entity/ApprovalPolicy.java` | Entity `tblApprovalPolicy`, kế thừa `BaseEntity`, id `Short` identity; `RequiredRoleCode`, `RequiredOrganizationType` là `String` (Q9f) | B18 |
| `server/src/main/java/vn/unipass/entity/StatementEvidence.java` | Entity `tblStatementEvidence`, id `Long` identity, `CreatedAt` | B18 |
| `server/src/main/java/vn/unipass/repository/SettlementRunRepository.java` | `JpaRepository<SettlementRun, UUID>` | B19 |
| `server/src/main/java/vn/unipass/repository/OperatorStatementRepository.java` | `JpaRepository<OperatorStatement, UUID>` | B19 |
| `server/src/main/java/vn/unipass/repository/SettlementLineRepository.java` | `JpaRepository<SettlementLine, Long>` | B19 |
| `server/src/main/java/vn/unipass/repository/SettlementApprovalRepository.java` | `JpaRepository<SettlementApproval, Long>` | B19 |
| `server/src/main/java/vn/unipass/repository/ApprovalPolicyRepository.java` | `JpaRepository<ApprovalPolicy, Short>` + `List<ApprovalPolicy> findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc(String policyCode)` (Q9d) | B19 |
| `server/src/main/java/vn/unipass/repository/StatementEvidenceRepository.java` | `JpaRepository<StatementEvidence, Long>` | B19 |
| `server/src/main/java/vn/unipass/enums/SettlementRunStatus.java` | 9 giá trị của B1 | B20 |
| `server/src/main/java/vn/unipass/enums/SettlementRunType.java` | `REGULAR`, `ADJUSTMENT` | B20 |
| `server/src/main/java/vn/unipass/enums/SettlementPeriodType.java` | `DAILY`, `MONTHLY` | B20 |
| `server/src/main/java/vn/unipass/enums/OperatorStatementStatus.java` | 8 giá trị của B4 | B20 |
| `server/src/main/java/vn/unipass/enums/RevenueClass.java` | 7 giá trị của V11 `CK_tblSettlementLine_Class` | B20 |
| `server/src/main/java/vn/unipass/enums/FundingSource.java` | `PASSENGER_FARE`, `STATE_SUBSIDY`, `OPERATOR_CASH_KEPT` | B20 |
| `server/src/main/java/vn/unipass/enums/SettlementDirection.java` | `CR`, `DR` (Q9e) | B20 |
| `server/src/main/java/vn/unipass/enums/ApprovalDecision.java` | `APPROVED`, `REJECTED` | B20 |
| `server/src/main/java/vn/unipass/enums/ApprovalAppliesWhen.java` | `ALWAYS`, `HAS_SUBSIDY` | B20 |

Quy ước entity (B18a): Javadoc nêu file V và mục `docs/database/`; `@Getter @Setter @SuperBuilder` (lớp kế thừa `BaseEntity`) hoặc `@Builder` (ba lớp còn lại, như `SystemLog`), `@NoArgsConstructor @AllArgsConstructor @FieldDefaults(level = PRIVATE)`; tiền `Long` (B21); khóa ngoại map bằng cột id; enum `@Enumerated(EnumType.STRING)`; cột `char(n)` (`InputDataHash`, `Sha256`, `Direction`) có `@JdbcTypeCode(SqlTypes.CHAR)` như `Payment.direction`; `CreatedAt` của ba lớp không kế thừa dùng `@CreationTimestamp`, `updatable = false`. Hibernate kiểm khớp schema lúc khởi động (`ddl-auto=validate`).

Không có service, controller, DTO, mapper (SPECS §2). Không có endpoint nên không có phần API docs và không chạy `export-openapi.mjs`.

## 3. Trigger (V20 phần 7)

Bốn hàm, mỗi hàm một dòng chú thích nêu nguồn. "Kỳ đã khóa" = `Status IN ('APPROVED','PAYOUT_IN_PROGRESS','CLOSED')` (B15). So cột bằng `to_jsonb(new) - <cột được đổi>` với `to_jsonb(old) - <cột được đổi>`, nên cột thêm sau này cũng bị khóa. Hàm của sao kê và dòng kỳ đọc kỳ bằng `select … for share` (Q17 F2); không thấy kỳ thì để khóa ngoại báo `23503` (Q17 F3). Bảng sửa sau review vòng 1 (Q13–Q17).

| Hàm / trigger | Bảng, sự kiện | Luật | Spec |
|---|---|---|---|
| `unipass_settlement_run_lock()` / `TRG_tblSettlementRun_Lock` | `tblSettlementRun`, `BEFORE UPDATE OR DELETE` | Mọi trạng thái: không giảm `RunVersion` (Q13). `PENDING_APPROVAL`, `LEVEL_1_APPROVED`: chỉ đổi `Status`, `Notes`, `UpdatedAt`, `UpdatedBy`, `RowVersion` (Q14). Kỳ đã khóa: cấm xóa; chỉ đổi 5 cột đó; `Status` chỉ giữ nguyên, `APPROVED → PAYOUT_IN_PROGRESS`, `PAYOUT_IN_PROGRESS → CLOSED` | B15, B29, B30 |
| `unipass_operator_statement_lock()` / `TRG_tblOperatorStatement_Lock` | `tblOperatorStatement`, `BEFORE INSERT OR UPDATE OR DELETE` | Chèn: kỳ chưa khóa (Q12), không đang chờ duyệt (Q18) và `RunVersion` bằng của kỳ (Q3c). Xóa: không khi kỳ đang chờ duyệt (Q18). Sửa: không đổi `SettlementRunId`, `RunVersion` (Q13). Version cũ: cấm xóa; chỉ đổi `Status` (giữ nguyên hoặc thành `SUPERSEDED`) và 3 cột audit (Q3a, Q15). Kỳ đã khóa: cấm xóa; chỉ đổi `Status` và 3 cột audit; `Status` chỉ giữ nguyên, `CONFIRMED → FINAL`, `FINAL → PAYOUT_SCHEDULED`, `PAYOUT_SCHEDULED → PAID`, `PAYOUT_SCHEDULED → PARTIALLY_PAID` (Q2, Q2b, Q2c). Còn lại: chỉ đổi `Status`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment` và 3 cột audit (Q14) | B15, B16, B29, B30 |
| `unipass_settlement_line_lock()` / `TRG_tblSettlementLine_Lock` | `tblSettlementLine`, `BEFORE INSERT OR UPDATE OR DELETE` | Chèn: kỳ chưa khóa (Q12), không đang chờ duyệt (Q18) và `RunVersion` bằng của kỳ (Q3c). Xóa: không bao giờ (Q18, 08 §4.9). Sửa: không đổi `SettlementRunId`, `RunVersion` (Q13). Version cũ hoặc kỳ đã khóa: cấm sửa, cấm xóa (Q2, Q3b). Còn lại: chỉ gán `OperatorStatementId` một lần khi đang trống (Q14), và chỉ vào sao kê cùng kỳ, version, tổ chức (Q19, hàm phụ `unipass_settlement_line_check_statement`, áp cả lúc chèn) | B15, B16, B29, B30, B34 |
| `unipass_settlement_approval_append_only()` / `TRG_tblSettlementApproval_AppendOnly` | `tblSettlementApproval`, `BEFORE UPDATE OR DELETE` | Luôn từ chối: lượt duyệt chỉ thêm (Q16) | B31 |

Mọi lỗi trigger dùng `raise exception` như V09, V11, thông điệp tiếng Anh nêu luật.

## 4. Docs owed (bước 4, B27)

| File | Ghi gì |
|---|---|
| `docs/database/08-revenue-clearing.md` | §4.10 `StatementNo varchar(60)`; §4.11 cột AC-FULL, `UX (ApprovalPolicyId, StepNo)`; §4.12 khóa ngoại ghép `(ApprovalPolicyId, StepNo)`; §4.14 `CreatedAt`, `CK SizeBytes > 0`, `CK ContentType`; §9 một dòng nhật ký cho `StatementNo` (Q4); §2 sơ đồ mermaid thêm `tblOperatorStatement ||--o{ tblStatementEvidence : "1-n evidence"` và khối cột `tblStatementEvidence` (`StatementEvidenceId` PK, `OperatorStatementId` FK, `RunVersion`, `StorageKey` UK, `Sha256`), sửa sót của UNI-55 (Q12b) |
| `docs/specs/kien/srs-08-bu-tru.md` | §3.1 dòng `tblOperatorStatement`: `StatementNo varchar(60)` (Q4) |
| `docs/overview/chuong-1-co-so/kien/uni-64-migration-bu-tru.md` | Chương 1: cơ sở (UP-CLR-01, 08, 17, 20, 28, UP-IAM-15) |
| `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-64-migration-bu-tru.md` | Chương 2: bảng, ràng buộc, trigger; mục "Thay đổi so với thiết kế gốc" (StatementNo, cột audit, khóa ngoại ghép, CK bằng chứng) |
| `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-64-migration-bu-tru.md` | Chương 3: file, lệnh, kết quả test |

Không có bảng hay cột nào bị xóa, đổi tên, chuyển bảng. `DELIVERY.md` mục "Thay đổi thiết kế cần báo team" ghi `StatementNo` nới kiểu và vai trò thứ 12, nhân viên thứ 17.

## 5. Tests (bước 4, chưa tạo)

| File | Loại | Ca |
|---|---|---|
| `server/src/test/java/vn/unipass/clearing/ClearingSchemaScenarioTest.java` (mới) | Kịch bản: cả ứng dụng trên DB mới qua `AuthScenarioSupport` (Flyway V01–V20, `StaffSeeder`, `ddl-auto=validate`). Mỗi ca chạy trong một giao dịch JDBC rồi rollback, nên trigger không cản dọn dữ liệu | T2–T32 |
| `server/src/test/java/vn/unipass/SchemaMigrationTest.java` (sửa, Q10) | Version mong đợi `"19"` → `"20"`, ghi nguồn UNI-64 Q1 | T1 |
| `server/src/test/java/vn/unipass/auth/IamSeedScenarioTest.java` (sửa, Q10) | T6: thêm `FINANCE_APPROVER` (12 vai trò). T9: 17 nhân viên, `GLOBAL` 7 → 8, thêm `STC-003`. T10, T12: 16 → 17. Ghi nguồn Q93 ngay dòng | T4, T5, T33 |
| `server/src/test/java/vn/unipass/enums/ClearingEnumsTest.java` (mới) | Unit, JUnit thuần, không Spring | U1–U9 |

Lệnh (từ gốc repo, nạp `.env` và bật DB):

```bash
bash scripts/unipass.sh test 'ClearingEnumsTest'
bash scripts/unipass.sh test 'ClearingSchemaScenarioTest,SchemaMigrationTest,IamSeedScenarioTest'
bash scripts/unipass.sh test
```

Lệnh cuối chạy toàn bộ test một lần trước `approve 4`, vì V20 đổi schema mọi test dùng chung.
