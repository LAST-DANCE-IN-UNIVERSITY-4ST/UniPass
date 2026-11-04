Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-68
Nguồn tham chiếu: `.vibe/UNI-68/SPECS.md`, `.vibe/UNI-68/PLAN.md`, `docs/database/08-revenue-clearing.md` §4.8, §4.11, §4.12, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-06, 07, 15, 16, 22, 26, 27, 28, `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-04, 10

# Chương 2 — Phân tích và thiết kế quy trình trình duyệt và phê duyệt thanh toán bù trừ

## 2.1. Yêu cầu chức năng

| Ca sử dụng | Tác nhân | Yêu cầu nghiệp vụ |
|---|---|---|
| Trình duyệt kỳ quyết toán | Người tạo kỳ (`CLEARING_OPERATOR`, maker) | UP-CLR-07, UP-CLR-26: Kỳ phải ở `CALCULATED`, mọi sao kê phiên bản hiện tại phải ở `CONFIRMED`, mã băm `InputDataHash` phải khớp; chuyển kỳ sang `PENDING_APPROVAL`. |
| Phê duyệt Cấp 1 | Cán bộ Trung tâm ĐHBTT (`CLEARING_APPROVER`) | UP-CLR-06, UP-CLR-15, UP-CLR-27: Kiểm tra khác người tạo kỳ; khớp vai trò và tổ chức FMC; kiểm tra hash; ghi nhận bản ghi duyệt, chuyển kỳ sang `LEVEL_1_APPROVED`. |
| Phê duyệt Cấp 2 (Cơ quan quản lý) | Cán bộ Sở Giao thông Vận tải (`REGULATOR_APPROVER`) | UP-CLR-06, UP-CLR-27, UP-CLR-28: Kỳ đang `LEVEL_1_APPROVED`; khớp chính sách cấp 2. Nếu kỳ không có trợ giá, chuyển sang `APPROVED`, chốt toàn bộ sao kê sang `FINAL`. |
| Phê duyệt Cấp 2 (Cơ quan tài chính) | Cán bộ Sở Tài chính (`FINANCE_APPROVER`) | UP-CLR-06, UP-CLR-27, UP-CLR-28: Áp dụng khi kỳ có trợ giá (`TotalSubsidyVnd > 0`). Yêu cầu cả Sở Giao thông Vận tải và Sở Tài chính cùng duyệt cấp 2 thì kỳ mới chuyển sang `APPROVED`. |
| Từ chối phê duyệt kỳ | Cán bộ phê duyệt Cấp 1 hoặc Cấp 2 | UP-CLR-22, UP-CLR-26: Bắt buộc cung cấp lý do từ chối (tối đa 500 ký tự); chuyển kỳ sang `REJECTED`, cập nhật `Notes`; cho phép maker tính lại kỳ. |
| Tra cứu lịch sử phê duyệt | Cán bộ điều hành (`SETTLEMENT:RUN`), Cán bộ duyệt (`SETTLEMENT:APPROVE`) | UP-CLR-26: Trả về danh sách chi tiết các lượt phê duyệt/từ chối theo từng cấp và phiên bản; từ chối kế toán nhà vận hành (`403 UNAUTHORIZED`). |

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ

| Quy tắc | Nguồn tham chiếu |
|---|---|
| Chỉ người tạo kỳ (`run.calculatedBy.equals(caller)`) mới có quyền gọi API trình duyệt kỳ (`submitRun`) | UP-CLR-07, srs-08 §3.3 |
| Điều kiện trình duyệt: Kỳ ở trạng thái `CALCULATED`; 100% sao kê của phiên bản hiện tại ở trạng thái `CONFIRMED`. Nếu có sao kê `DRAFT` hoặc `DISPUTED` thì trả về HTTP 409 `SETTLEMENT_STATEMENTS_NOT_CONFIRMED` | UP-CLR-07, UP-CLR-14, B3 |
| Kiểm tra toàn vẹn khi trình duyệt: Tính lại `InputDataHash`; nếu sai lệch so với dữ liệu tính toán ban đầu, kỳ bị giữ ở `CALCULATED`, trả về HTTP 409 `SETTLEMENT_INPUT_DATA_CHANGED` | UP-CLR-26, B4 |
| Người tạo kỳ tuyệt đối không được duyệt hoặc từ chối kỳ (`MAKER_CANNOT_APPROVE` - 422). Kiểm tra này được thực hiện trước tiên, trước khi kiểm tra vai trò | UP-CLR-07, Q4 |
| Kỳ chỉ có thể được phê duyệt hoặc từ chối khi đang ở trạng thái `PENDING_APPROVAL` (duyệt cấp 1) hoặc `LEVEL_1_APPROVED` (duyệt cấp 2). Các trạng thái khác trả về HTTP 409 `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` | UP-CLR-26, Q4, B12 |
| Tự động từ chối khi lệch hash lúc chờ duyệt: Nếu dữ liệu đầu vào bị đổi khi đang `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`, hệ thống tự động cập nhật `Status = REJECTED`, `Notes = "dữ liệu đầu vào đã đổi"` trong giao dịch độc lập, và trả về HTTP 409 `SETTLEMENT_INPUT_DATA_CHANGED` | UP-CLR-26, Q1 |
| Mọi người duyệt trong cùng một `RunVersion` phải là các cá nhân khác nhau (`APPROVER_ALREADY_DECIDED` - 409) | UP-CLR-15, B14 |
| Người duyệt phải khớp đúng vai trò và loại tổ chức theo `tblApprovalPolicy` của cấp hiện tại. Không khớp trả về HTTP 403 `APPROVAL_POLICY_NOT_MATCHED` | UP-CLR-28, UP-IAM-10, B13 |
| Kỳ không có trợ giá (`TotalSubsidyVnd = 0`): Chỉ cần Sở Giao thông Vận tải duyệt cấp 2 là hoàn tất phê duyệt (`APPROVED`) | UP-CLR-06, B9 |
| Kỳ có trợ giá (`TotalSubsidyVnd > 0`): Bắt buộc cả Sở Giao thông Vận tải và Sở Tài chính cùng duyệt cấp 2 (không phụ thuộc thứ tự ai duyệt trước). Nếu chỉ có Sở Giao thông Vận tải duyệt thì chưa chuyển sang `APPROVED` | UP-CLR-06, UP-CLR-28, Q93, B8 |
| Khi kỳ chuyển sang `APPROVED`, toàn bộ sao kê của phiên bản hiện tại chuyển sang trạng thái `FINAL` | UP-CLR-16, B19 |
| Từ chối phê duyệt bắt buộc phải có lý do (tối đa 500 ký tự, không rỗng). Nếu thiếu trả về HTTP 400 `APPROVAL_REJECT_REASON_REQUIRED` | UP-CLR-22, B20 |

### 2.2.2. Mô hình máy trạng thái của kỳ quyết toán (`SettlementRun`)

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Mở kỳ mới
    DRAFT --> CALCULATED : Tính toán doanh thu (v1)
    CALCULATED --> PENDING_APPROVAL : Trình duyệt (mọi sao kê CONFIRMED, hash khớp)
    CALCULATED --> CALCULATED : Lệch hash khi trình (ở lại CALCULATED)
    
    PENDING_APPROVAL --> LEVEL_1_APPROVED : Cấp 1 FMC duyệt
    PENDING_APPROVAL --> REJECTED : Cấp 1 từ chối / Tự động REJECTED khi lệch hash
    
    LEVEL_1_APPROVED --> APPROVED : Cấp 2 SGTVT (+ STC nếu có trợ giá) duyệt đủ (sao kê chuyển FINAL)
    LEVEL_1_APPROVED --> REJECTED : Cấp 2 từ chối / Tự động REJECTED khi lệch hash
    
    REJECTED --> CALCULATED : Người tạo kỳ tính lại (RunVersion tăng 1, sao kê v2 DRAFT)
    APPROVED --> [*] : Chuyển sang thanh toán giải ngân (PAYOUT)
```

## 2.3. Phân tích tĩnh

Mô hình cấu trúc dữ liệu và thực thể liên quan đến quy trình phê duyệt:

```mermaid
erDiagram
    tblSettlementRun ||--o{ tblSettlementApproval : "lưu trữ lịch sử các lượt duyệt"
    tblSettlementRun ||--o{ tblOperatorStatement : "quản lý sao kê các đơn vị"
    tblApprovalPolicy ||--o{ tblSettlementApproval : "quy định điều kiện áp dụng cho từng lượt duyệt"
    tblUserAccount ||--o{ tblSettlementApproval : "người thực hiện quyết định"

    tblApprovalPolicy {
        smallint ApprovalPolicyId PK
        varchar PolicyCode
        smallint StepNo "1 hoặc 2"
        varchar RequiredRoleCode "CLEARING_APPROVER, REGULATOR_APPROVER, FINANCE_APPROVER"
        varchar RequiredOrganizationType "CLEARING_CENTER, REGULATOR, FINANCE_AUTHORITY"
        boolean IsMandatory "Bắt buộc duyệt"
        varchar AppliesWhen "ALWAYS hoặc HAS_SUBSIDY"
    }

    tblSettlementApproval {
        bigint SettlementApprovalId PK
        uuid SettlementRunId FK
        smallint ApprovalPolicyId FK
        smallint StepNo
        smallint RunVersion
        varchar Decision "APPROVED hoặc REJECTED"
        uuid DecidedBy FK
        timestamptz DecidedAt
        varchar Comment "Lý do khi từ chối hoặc ghi chú khi duyệt"
    }

    tblSettlementRun {
        uuid SettlementRunId PK
        varchar RunNo
        smallint RunVersion
        varchar Status "CALCULATED, PENDING_APPROVAL, LEVEL_1_APPROVED, APPROVED, REJECTED"
        bigint TotalGrossRevenueVnd
        bigint TotalSubsidyVnd
        varchar InputDataHash "SHA-256 mã băm dữ liệu đầu vào"
        text Notes "Lý do từ chối gần nhất hoặc ghi chú"
        uuid CalculatedBy FK "Người tạo kỳ / maker"
    }

    tblOperatorStatement {
        uuid OperatorStatementId PK
        uuid SettlementRunId FK
        smallint RunVersion
        int OrganizationId FK
        varchar Status "DRAFT, CONFIRMED, DISPUTED, SUPERSEDED, FINAL"
    }
```

## 2.4. Phân tích động

### 2.4.1. Quy trình trình duyệt kỳ quyết toán (`submitRun`)

```mermaid
sequenceDiagram
    actor Maker as Người tạo kỳ (FMC-003)
    participant C as SettlementRunController
    participant S as SettlementRunServiceImpl
    participant Calc as SettlementApprovalCalculator
    participant StRepo as OperatorStatementRepository
    participant DB as PostgreSQL

    Maker->>C: POST /settlement-runs/{id}/submit
    C->>S: submitRun(runId)
    S->>DB: findForUpdate(runId)
    Note over S: Kiểm tra quyền: caller == run.calculatedBy (403 nếu sai)
    Note over S: Kiểm tra trạng thái: run.status == CALCULATED (409 nếu sai)
    S->>StRepo: findByRunIdAndVersion(runId, version)
    Note over S: Kiểm tra 100% sao kê đã CONFIRMED (409 nếu còn DRAFT/DISPUTED)
    S->>S: recomputeInputDataHash(run)
    Note over S: So khớp mã băm đầu vào (409 nếu sai lệch)
    S->>DB: run.setStatus(PENDING_APPROVAL)
    S->>DB: Ghi tblSystemLog
    S-->>C: Trả về SettlementRunDetailResponse
    C-->>Maker: 200 OK (Kỳ chuyển sang PENDING_APPROVAL)
```

### 2.4.2. Quy trình phê duyệt hai cấp (`approveRun`)

```mermaid
sequenceDiagram
    actor Approver as Cán bộ duyệt
    participant C as SettlementRunController
    participant S as SettlementRunServiceImpl
    participant Calc as SettlementApprovalCalculator
    participant Helper as SettlementRunRejectHelper
    participant DB as PostgreSQL

    Approver->>C: POST /settlement-runs/{id}/approve (comment)
    C->>S: approveRun(runId, request)
    S->>DB: findById(runId)
    Note over S: 1. Kiểm tra: caller != run.calculatedBy (422 MAKER_CANNOT_APPROVE)
    Note over S: 2. Kiểm tra: status in (PENDING_APPROVAL, LEVEL_1_APPROVED) (409)
    S->>S: recomputeInputDataHash(run)
    alt Mã băm bị sai lệch (Dữ liệu đầu vào biến động)
        S->>Helper: rejectDueToDataChanged(runId, "dữ liệu đầu vào đã đổi")
        Note over Helper,DB: Transaction REQUIRES_NEW commit REJECTED và Notes
        S-->>C: Ném AppException(SETTLEMENT_INPUT_DATA_CHANGED - 409)
        C-->>Approver: 409 Conflict
    else Mã băm toàn vẹn khớp đúng
        Note over S: 3. Kiểm tra: caller chưa từng duyệt trong version này (409)
        S->>Calc: matchPolicy(stepPolicies, callerRoles, callerOrgType)
        Note over S: 4. Kiểm tra: khớp vai trò và tổ chức của cấp (403 nếu không khớp)
        S->>DB: Lưu tblSettlementApproval (decision = APPROVED)
        S->>Calc: isStepFullyApproved(stepNo, applicablePolicies, approvals)
        alt Cấp 1 đủ điều kiện
            S->>DB: run.setStatus(LEVEL_1_APPROVED)
        else Cấp 2 đủ điều kiện (SGTVT + STC nếu có trợ giá)
            S->>DB: run.setStatus(APPROVED)
            S->>DB: Cập nhật mọi sao kê CONFIRMED sang FINAL
        end
        S->>DB: Ghi tblSystemLog
        S-->>C: Trả về SettlementRunDetailResponse
        C-->>Approver: 200 OK (Kỳ cập nhật trạng thái tương ứng)
    end
```

## 2.5. Thiết kế chi tiết thành phần phần mềm

### 2.5.1. Hàm thuần `SettlementApprovalCalculator`

Lớp logic thuần túy không phụ thuộc framework, cung cấp 5 phương thức cốt lõi:
1. `applicablePolicies(List<ApprovalPolicy>, long totalSubsidyVnd)`: Lọc các chính sách áp dụng cho kỳ dựa trên mức trợ giá (`ALWAYS` hoặc `HAS_SUBSIDY`).
2. `policiesForStep(List<ApprovalPolicy>, short stepNo)`: Lọc chính sách theo cấp duyệt tương ứng (cấp 1 hoặc cấp 2).
3. `requiredStepForStatus(SettlementRunStatus)`: Ánh xạ trạng thái kỳ sang cấp duyệt: `PENDING_APPROVAL -> 1`, `LEVEL_1_APPROVED -> 2`. Ném ngoại lệ 409 nếu ở trạng thái khác.
4. `matchPolicy(List<ApprovalPolicy>, Set<String> roles, String orgType)`: Tìm kiếm chính sách khớp với vai trò và loại tổ chức của người gọi trong cấp duyệt hiện tại.
5. `isStepFullyApproved(short stepNo, List<ApprovalPolicy>, List<SettlementApproval>)`: Kiểm tra toàn bộ các chính sách bắt buộc của cấp `stepNo` đã có quyết định `APPROVED` trong phiên bản hiện tại hay chưa. Đảm bảo nếu kỳ có trợ giá mà chỉ có Sở Giao thông Vận tải duyệt thì trả về `false`.

### 2.5.2. Helper xử lý giao dịch độc lập `SettlementRunRejectHelper`

Cung cấp phương thức `rejectDueToDataChanged(UUID settlementRunId, String reason)` được đánh dấu `@Transactional(propagation = Propagation.REQUIRES_NEW)`. Khi phát hiện mã băm đầu vào sai lệch trong quá trình gọi API duyệt hoặc từ chối, helper này được gọi để cập nhật trạng thái `REJECTED` và `Notes` vào CSDL trong một giao dịch độc lập được commit ngay lập tức, trước khi phương thức chính ném ra `AppException(SETTLEMENT_INPUT_DATA_CHANGED)` làm rollback giao dịch ngoài.

