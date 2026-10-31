Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-64
Nguồn tham chiếu: `.vibe/UNI-64/SPECS.md`, `.vibe/UNI-64/PLAN.md`, `docs/database/08-revenue-clearing.md` §3, §4.8–§4.14, §9

# Chương 2 — Phân tích và thiết kế lược đồ bù trừ

## 2.1. Yêu cầu chức năng

UNI-64 không có ca sử dụng cho người dùng. Các yêu cầu được đáp ứng ở mức dữ liệu:

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| UP-CLR-01 | Lưu kỳ, dòng kỳ, sao kê, bằng chứng, cấu hình người duyệt, lượt duyệt | V20 thêm `tblApprovalPolicy`, `tblStatementEvidence` và các cột còn thiếu |
| UP-CLR-08 | Sau khi duyệt, số của kỳ không sửa | Trigger khóa kỳ, sao kê, dòng kỳ từ `APPROVED`; số của kỳ khóa trong lúc chờ duyệt (`PENDING_APPROVAL`, `LEVEL_1_APPROVED`; `REJECTED` mở lại để tính version mới); số của sao kê và dòng kỳ khóa ngay khi ghi (Q2, Q14) |
| UP-CLR-14 | Tính lại tạo version mới | Sao kê, dòng kỳ không đổi số sau khi ghi, nên sửa số chỉ đi được bằng version mới (Q14) |
| UP-CLR-17 | Mỗi tháng một kỳ `REGULAR` chưa `VOID` | Unique một phần trên `tblSettlementRun` |
| UP-CLR-20 | Version cũ giữ nguyên số, người, thời điểm, lý do | Trigger khóa sao kê và dòng kỳ của version cũ; kỳ không hạ `RunVersion`, dòng không đổi kỳ hay version (Q3, Q13) |
| srs-08 §3.3 (Q97) | Dấu vết duyệt nằm ở `tblSettlementApproval` | Trigger cấm sửa, xóa lượt duyệt (Q16) |
| UP-CLR-28 (phần seed) | Ba dòng cấu hình người duyệt | Seed trong V20 |
| UP-IAM-15 | Vai trò thứ 12 `FINANCE_APPROVER` | Seed trong V20, tài khoản `STC-003` trong `StaffSeeder` |

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ

| Quy tắc | Nguồn |
|---|---|
| Kỳ đã khóa là kỳ ở `APPROVED`, `PAYOUT_IN_PROGRESS` hoặc `CLOSED`. Kỳ đã khóa chỉ được đổi `Status`, `Notes` và cột audit, `Status` chỉ đi tiếp `APPROVED → PAYOUT_IN_PROGRESS → CLOSED`, không xóa được | SPECS Q2, Q2b |
| Sao kê của kỳ đã khóa chỉ đổi `Status`: `CONFIRMED → FINAL`, `FINAL → PAYOUT_SCHEDULED`, rồi `PAID` hoặc `PARTIALLY_PAID`; không xóa được | Q2, Q2b, Q2c |
| Dòng kỳ của kỳ đã khóa không sửa, không xóa | Q2 |
| Không chèn sao kê hay dòng kỳ mới vào kỳ đã khóa | Q12 |
| Sao kê của version cũ chỉ được chuyển `SUPERSEDED`, không xóa; dòng kỳ của version cũ không sửa, không xóa | Q3a, Q3b |
| Sao kê và dòng kỳ chỉ được chèn cho version hiện tại của kỳ | Q3c |
| Ở mọi trạng thái, sao kê và dòng kỳ không đổi `SettlementRunId`, `RunVersion`; kỳ không giảm `RunVersion` | Q13 |
| Ở mọi trạng thái, số của sao kê và dòng kỳ không đổi sau khi ghi. Sao kê chỉ đổi `Status`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment` và cột audit. Dòng kỳ chỉ được gán `OperatorStatementId` một lần, khi cột đang trống. Sai số thì tính lại thành version mới | Q14 |
| Kỳ ở `PENDING_APPROVAL`, `LEVEL_1_APPROVED` chỉ đổi `Status`, `Notes` và cột audit | Q14 |
| Kỳ ở `PENDING_APPROVAL`, `LEVEL_1_APPROVED` không nhận thêm và không bị xóa sao kê, dòng kỳ: người duyệt sau thấy đúng bộ dòng người duyệt trước đã thấy | Q18 |
| Dòng kỳ không xóa ở mọi trạng thái; sai thì tính lại thành version mới | Q18, 08 §4.9 |
| Dòng kỳ chỉ được gán vào sao kê cùng kỳ, cùng version, cùng tổ chức với dòng | Q19 |
| Luật nào chặt hơn thì áp: kỳ đã khóa và version cũ vẫn theo các dòng Q2, Q3 ở trên | Q14 (B30) |
| Sao kê version cũ của kỳ đã khóa vẫn được chuyển `SUPERSEDED`, không đổi số: luật version cũ xét trước luật kỳ đã khóa | Q15 |
| Lượt duyệt chỉ thêm: không sửa, không xóa | Q16 |
| Sao kê `CONFIRMED` hoặc `DISPUTED` phải có người và thời điểm; `DISPUTED` phải có lý do | 08 §4.10 |
| Lượt duyệt `REJECTED` phải có lý do; mỗi dòng cấu hình tối đa một lượt `APPROVED` trên một version | Q84, Q100b |
| Bằng chứng chỉ nhận PDF, PNG, JPG, kích thước lớn hơn 0 | Q7 |

### 2.2.2. Yêu cầu hệ thống

- Cột `NOT NULL` mới không có giá trị mặc định, Flyway chạy được trên cơ sở dữ liệu trống (Q5).
- Mọi khóa ngoại mới có index, kể cả `CreatedBy`, `UpdatedBy` của `tblApprovalPolicy` (SPECS §1.1, Q17).
- Trigger của sao kê và dòng kỳ đọc kỳ bằng `select … for share`, nên lệnh ghi sao kê hay dòng kỳ phải chờ giao dịch đang duyệt kỳ kết thúc (Q17).
- Chèn sao kê hay dòng kỳ cho kỳ không tồn tại thì khóa ngoại báo lỗi `23503`, không phải lỗi trigger (Q17).
- Không lưu mật khẩu trong migration: tài khoản `STC-003` dùng `SEED_STAFF_PASSWORD` trong `.env`.

## 2.3. Phân tích

### 2.3.1. Phân tích tĩnh

```mermaid
erDiagram
  tblSettlementRun ||--o{ tblOperatorStatement : "1 sao kê / tổ chức / version"
  tblSettlementRun ||--o{ tblSettlementLine : "dòng kỳ theo version"
  tblOperatorStatement ||--o{ tblSettlementLine : "gom"
  tblOperatorStatement ||--o{ tblStatementEvidence : "bằng chứng"
  tblSettlementRun ||--o{ tblSettlementApproval : "lượt duyệt theo version"
  tblApprovalPolicy ||--o{ tblSettlementApproval : "(ApprovalPolicyId, StepNo)"
```

### 2.3.2. Phân tích động

Trạng thái kỳ theo srs-08 §3.3: `DRAFT → CALCULATED → PENDING_APPROVAL → LEVEL_1_APPROVED → APPROVED → PAYOUT_IN_PROGRESS → CLOSED`. Từ `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED` kỳ có thể sang `REJECTED`, rồi người lập tính lại thành version mới. Về bước chuyển trạng thái, trigger của UNI-64 chỉ giữ ba điểm: kỳ từ `APPROVED` chỉ đi tiếp `PAYOUT_IN_PROGRESS → CLOSED`; sao kê của kỳ đã khóa chỉ đi tiếp `CONFIRMED → FINAL → PAYOUT_SCHEDULED → PAID` hoặc `PARTIALLY_PAID`; sao kê version cũ chỉ sang `SUPERSEDED` (Q2, Q2c, Q3a). Ngoài trạng thái, trigger giữ số: kỳ chờ duyệt không đổi số, kỳ không hạ version, sao kê và dòng kỳ không đổi số sau khi ghi (Q13, Q14). Các bước chuyển còn lại (ví dụ `CALCULATED → PENDING_APPROVAL`, sang `REJECTED`) do service của task tính kỳ và task duyệt kiểm.

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

| Tầng | Lớp |
|---|---|
| Entity | `SettlementRun`, `OperatorStatement`, `ApprovalPolicy` (kế thừa `BaseEntity`); `SettlementLine`, `SettlementApproval`, `StatementEvidence` |
| Repository | Sáu `JpaRepository`; `ApprovalPolicyRepository.findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc` |
| Enum | `SettlementRunStatus`, `SettlementRunType`, `SettlementPeriodType`, `OperatorStatementStatus`, `RevenueClass`, `FundingSource`, `SettlementDirection`, `ApprovalDecision`, `ApprovalAppliesWhen` |
| Seeder | `StaffSeeder` thêm `STC-003` |

Khóa ngoại được ánh xạ bằng cột id (`UUID settlementRunId`), không dùng `@ManyToOne`, như các entity đang có (Q9). Lớp đặt thẳng trong `entity/`, `repository/`, `enums/` (Q9g).

### 2.4.2. Lược đồ cơ sở dữ liệu

| Bảng | Thay đổi ở V20 |
|---|---|
| `tblSettlementRun` | CHECK `Status` thêm `LEVEL_1_APPROVED`; unique `(PeriodType, PeriodStart) WHERE RunType = 'REGULAR' AND Status <> 'VOID'` |
| `tblOperatorStatement` | Thêm `RunVersion`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`; CHECK `Status` thêm `CONFIRMED`, `DISPUTED`, `SUPERSEDED`; hai CK xác nhận; unique `(SettlementRunId, OrganizationId, RunVersion)` |
| `tblSettlementLine` | Thêm `RunVersion`; index `(SettlementRunId, RunVersion, OrganizationId, RevenueClass)` |
| `tblApprovalPolicy` (mới) | Cột theo 08 §4.11, `AppliesWhen`, 5 cột audit; index `CreatedBy`, `UpdatedBy`; seed 3 dòng |
| `tblSettlementApproval` | Thêm `RunVersion`, `ApprovalPolicyId`; khóa ngoại ghép `(ApprovalPolicyId, StepNo)`; CK lý do khi từ chối; unique lượt `APPROVED`; trigger chỉ thêm |
| `tblStatementEvidence` (mới) | Cột theo 08 §4.14, `CreatedAt`; CK kích thước, CK loại tệp |
| `tblRole`, `tblRolePermission` | `FINANCE_APPROVER` với `SETTLEMENT:READ`, `SETTLEMENT:APPROVE` |

Ba seed của V20:

| PolicyCode | StepNo | RequiredRoleCode | RequiredOrganizationType | AppliesWhen |
|---|---|---|---|---|
| `SETTLEMENT_DUAL_CONTROL` | 1 | `CLEARING_APPROVER` | `CLEARING_CENTER` | `ALWAYS` |
| `SETTLEMENT_DUAL_CONTROL` | 2 | `REGULATOR_APPROVER` | `REGULATOR` | `ALWAYS` |
| `SETTLEMENT_DUAL_CONTROL` | 2 | `FINANCE_APPROVER` | `FINANCE_AUTHORITY` | `HAS_SUBSIDY` |

### 2.4.3. Thay đổi so với thiết kế gốc

Không bảng hay cột nào bị xóa hoặc đổi tên. Các thay đổi đã ghi ở `docs/database/08-revenue-clearing.md` §2, §4 và §9:

| Thay đổi | Lý do | Câu |
|---|---|---|
| `StatementNo` từ `varchar(30)` lên `varchar(60)` | Mẫu số dài 31 ký tự từ version 11 của Transerco | Q4 |
| `tblApprovalPolicy` có 5 cột audit; `tblStatementEvidence` có `CreatedAt` | Theo quy ước AC-FULL và AC-MIN (README) | Q6 |
| `UX (ApprovalPolicyId, StepNo)` và khóa ngoại ghép | `StepNo` của lượt duyệt luôn khớp dòng cấu hình | Q8a |
| CK `SizeBytes > 0`, CK loại tệp | Chặn tệp sai ở DB | Q7 |
| Index dòng kỳ cũ `IX_tblSettlementLine_Run` thay bằng index có `RunVersion` | Theo 08 §4.9 | Q8b |
| Sơ đồ 08 §2 thêm `tblStatementEvidence` | Sót từ UNI-55 | Q12b |
| Khóa bằng trigger. Số của sao kê và dòng kỳ khóa ngay khi ghi; số của kỳ khóa từ `PENDING_APPROVAL` (bản đầu chỉ khóa từ `APPROVED`, theo Q2). Luật "dòng chỉ thêm" của 08 §4.9 giữ ở DB, chỉ trừ việc gán `OperatorStatementId` một lần | Sửa số sau khi kế toán xác nhận hay sau cấp 1 làm cấp sau duyệt số chưa thấy | Q14 |
| Sao kê, dòng kỳ không đổi kỳ hay version; kỳ không hạ `RunVersion` | Không chuyển dòng vào kỳ đã duyệt, không biến version cũ thành hiện tại | Q13 |
| `tblSettlementApproval` chỉ thêm | Nhật ký duyệt là dấu vết của Q97 | Q16 |
| Kỳ đang chờ duyệt không nhận thêm, không bị xóa sao kê, dòng kỳ; dòng kỳ không xóa ở mọi trạng thái | Chèn hay xóa dòng sau cấp 1 cũng làm cấp 2 duyệt bộ dòng cấp 1 chưa thấy | Q18 |
| Dòng kỳ chỉ gán vào sao kê cùng kỳ, version, tổ chức | Không cho một dòng của kỳ đang mở vào sao kê đã duyệt, sao kê `SUPERSEDED` hay sao kê của tổ chức khác | Q19 |

Kết đoạn: lược đồ sau V20 giữ ở cơ sở dữ liệu những điểm không được phép sai: số đã ghi, số đã duyệt, version cũ và nhật ký duyệt; các bước chuyển còn lại để cho service của các task sau.
