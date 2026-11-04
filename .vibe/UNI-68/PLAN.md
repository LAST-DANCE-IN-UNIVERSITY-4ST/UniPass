# Plan: UNI-68 — Trình duyệt và duyệt theo cấu hình

Trạng thái: `DRAFT`
Framework: Spring Boot 3.4 (`server/`)
Quy ước: `.cursor/rules/unipass-spring-boot.mdc`, `unipass-clean-code`, `unipass-api-docs`, `unipass-unit-test`

## 1. Nguồn và căn cứ

- Spec: `.vibe/UNI-68/SPECS.md` (`APPROVED`, Q1–Q4 đã chốt)
- Yêu cầu: UP-CLR-06, 07, 15, 16, 22, 26, 27, 28, UP-IAM-04, 10
- Thiết kế CSDL: `docs/database/08-revenue-clearing.md` §4.8, §4.10, §4.11, §4.12; `docs/database/01-iam-rbac.md` §4.4, §7; `V20__clearing_approval.sql`
- Không thêm migration mới. Toàn bộ bảng, cột, khóa ngoại, unique index, ràng buộc CHECK và trigger đã hoàn tất ở V20.

## 2. Thiết kế hàm và lớp nghiệp vụ

### 2.1 Hàm thuần: `SettlementApprovalCalculator`

Lớp tiện ích thuần không có I/O và không phụ thuộc Spring Framework (`server/src/main/java/vn/unipass/service/calculator/SettlementApprovalCalculator.java`):

1. `List<ApprovalPolicy> applicablePolicies(List<ApprovalPolicy> allPolicies, long totalSubsidyVnd)`
   - Input: danh sách tất cả chính sách (`ApprovalPolicy`), số tiền trợ giá của kỳ (`totalSubsidyVnd`).
   - Output: danh sách chính sách áp dụng cho kỳ:
     - Policy có `AppliesWhen == ALWAYS`: luôn áp dụng.
     - Policy có `AppliesWhen == HAS_SUBSIDY`: chỉ áp dụng khi `totalSubsidyVnd > 0`.
   - Nguồn: srs-08 UP-CLR-06, UP-CLR-28, Q93, Q100a–d; Spec §1.2 B6, B7.

2. `List<ApprovalPolicy> policiesForStep(List<ApprovalPolicy> applicablePolicies, short stepNo)`
   - Input: danh sách chính sách áp dụng, cấp phê duyệt `stepNo` (1 hoặc 2).
   - Output: danh sách chính sách thuộc cấp đó (`policy.getStepNo() == stepNo`).
   - Nguồn: Spec §1.2 B7.

3. `short requiredStepForStatus(SettlementRunStatus status)`
   - Input: trạng thái hiện tại của kỳ.
   - Output: `1` nếu `PENDING_APPROVAL`, `2` nếu `LEVEL_1_APPROVED`.
   - Error: ném `AppException(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL)` nếu trạng thái khác.
   - Nguồn: Spec §1.3 B12; Q4.

4. `Optional<ApprovalPolicy> matchPolicy(List<ApprovalPolicy> stepPolicies, Set<String> callerRoleCodes, String callerOrgType)`
   - Input: các chính sách của cấp hiện tại, tập hợp các vai trò đang hiệu lực của người gọi, loại tổ chức của người gọi.
   - Output: `Optional<ApprovalPolicy>` khớp với vai trò và loại tổ chức của người gọi (`callerRoleCodes.contains(policy.getRequiredRoleCode()) && policy.getRequiredOrganizationType().equals(callerOrgType)`).
   - Nguồn: srs-01 UP-IAM-10; srs-08 UP-CLR-28; Spec §1.3 B13.

5. `boolean isStepFullyApproved(short stepNo, List<ApprovalPolicy> applicablePolicies, List<SettlementApproval> currentVersionApprovals)`
   - Input: cấp duyệt (`stepNo`), danh sách chính sách áp dụng cho kỳ, danh sách các lượt duyệt của `RunVersion` hiện tại.
   - Output: `true` nếu mọi chính sách thuộc cấp `stepNo` đều đã có ít nhất một lượt `APPROVED` trong `currentVersionApprovals`; `false` nếu còn thiếu.
   - Nguồn: srs-08 UP-CLR-27, UP-CLR-28; Spec §1.2 B8, B9, §1.3 B17, B18.
   - Đảm bảo kiểm tra: Nếu kỳ có trợ giá (`totalSubsidyVnd > 0`) mà chỉ có SXD duyệt (`REGULATOR_APPROVER`) thì `isStepFullyApproved(2, ...)` trả về `false` (chờ STC `FINANCE_APPROVER`).

### 2.2 Mở rộng `SettlementRunService` & `SettlementRunServiceImpl`

Các nghiệp vụ mới trong `SettlementRunService`:

1. `SettlementRunDetailResponse submitRun(UUID settlementRunId)`
   - Quyền: `SETTLEMENT:RUN` (chỉ người tạo kỳ `run.getCalculatedBy().equals(caller)`).
   - Kiểm tra:
     - Kỳ phải ở trạng thái `CALCULATED`. Nếu không $\rightarrow$ ném `SETTLEMENT_RUN_NOT_CALCULATED` (409).
     - Mọi sao kê của kỳ ở `RunVersion` hiện tại phải có trạng thái `CONFIRMED`. Nếu có sao kê ở `DRAFT` hoặc `DISPUTED` $\rightarrow$ ném `SETTLEMENT_STATEMENTS_NOT_CONFIRMED` (409).
     - Tính lại `InputDataHash` hiện tại. Nếu lệch với `run.getInputDataHash()` $\rightarrow$ kỳ giữ nguyên ở `CALCULATED`, ném `SETTLEMENT_INPUT_DATA_CHANGED` (409).
   - Chuyển trạng thái: `run.setStatus(SettlementRunStatus.PENDING_APPROVAL)`, `run.setUpdatedBy(caller)`.
   - Ghi `systemLogService.log(...)`.
   - Nguồn: Spec §1.1 B1–B5.

2. `SettlementRunDetailResponse approveRun(UUID settlementRunId, ApproveSettlementRunRequest request)`
   - Quyền: `SETTLEMENT:APPROVE`.
   - Kiểm tra theo thứ tự:
     - Maker check: `if (run.getCalculatedBy().equals(caller))` $\rightarrow$ ném `MAKER_CANNOT_APPROVE` (422).
     - Status check: Nếu không phải `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED` $\rightarrow$ ném `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` (409).
     - Hash check: Tính lại hash đầu vào hiện tại. Nếu lệch $\rightarrow$ tự động chuyển kỳ sang `REJECTED`, cập nhật `Notes = "dữ liệu đầu vào đã đổi"` trong giao dịch độc lập được commit ngay (`rejectDueToDataChanged`), ghi `tblSystemLog`, rồi ném `SETTLEMENT_INPUT_DATA_CHANGED` (409).
     - Duplicate approver check: Nếu `settlementApprovalRepository.existsBySettlementRunIdAndRunVersionAndDecidedBy(settlementRunId, runVersion, caller)` $\rightarrow$ ném `APPROVER_ALREADY_DECIDED` (409).
     - Policy match check: Xác định step (1 hoặc 2) qua `SettlementApprovalCalculator.requiredStepForStatus(run.getStatus())`. Lấy các vai trò hợp lệ và loại tổ chức của caller. Nếu không khớp policy nào của step $\rightarrow$ ném `APPROVAL_POLICY_NOT_MATCHED` (403).
     - Policy already approved check: Nếu policy đã có lượt `APPROVED` trong version này $\rightarrow$ ném `POLICY_ALREADY_APPROVED` (409).
   - Ghi nhận:
     - Tạo và lưu `SettlementApproval` với `decision = APPROVED`, `approvalPolicyId = matchedPolicy.getApprovalPolicyId()`, `stepNo = matchedPolicy.getStepNo()`, `runVersion = run.getRunVersion()`, `decidedBy = caller`, `decidedAt = now`, `comment = request.getComment()`.
   - Chuyển trạng thái kỳ:
     - Lấy danh sách approvals của version hiện tại.
     - Nếu `isStepFullyApproved(1, ...)` $\rightarrow$ kỳ chuyển `LEVEL_1_APPROVED`.
     - Nếu `isStepFullyApproved(2, ...)` $\rightarrow$ kỳ chuyển `APPROVED`. Đồng thời, chuyển toàn bộ sao kê `CONFIRMED` của version hiện tại sang `FINAL` (`TRG_tblOperatorStatement_Lock` cho phép).
   - Lưu kỳ và ghi `tblSystemLog`.
   - Nguồn: Spec §1.3 B10–B19, §1.4 B22; Q1, Q3, Q4.

3. `SettlementRunDetailResponse rejectRun(UUID settlementRunId, RejectSettlementRunRequest request)`
   - Quyền: `SETTLEMENT:APPROVE`.
   - Kiểm tra theo thứ tự:
     - Maker check: `if (run.getCalculatedBy().equals(caller))` $\rightarrow$ ném `MAKER_CANNOT_APPROVE` (422).
     - Status check: Nếu không phải `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED` $\rightarrow$ ném `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` (409).
     - Reason check: Nếu comment rỗng hoặc dài > 500 ký tự $\rightarrow$ ném `APPROVAL_REJECT_REASON_REQUIRED` (400).
     - Hash check: Nếu lệch $\rightarrow$ tự động chuyển kỳ sang `REJECTED`, ghi `Notes = "dữ liệu đầu vào đã đổi"` trong giao dịch độc lập, ghi `tblSystemLog`, ném `SETTLEMENT_INPUT_DATA_CHANGED` (409).
     - Duplicate approver check: Nếu caller đã duyệt trong version $\rightarrow$ ném `APPROVER_ALREADY_DECIDED` (409).
     - Policy match check: Kiểm tra caller có vai trò và tổ chức khớp với policy của step hiện tại. Nếu không khớp $\rightarrow$ ném `APPROVAL_POLICY_NOT_MATCHED` (403).
   - Ghi nhận:
     - Tạo và lưu `SettlementApproval` với `decision = REJECTED`, `comment = request.getComment().trim()`.
     - Chuyển trạng thái kỳ: `run.setStatus(SettlementRunStatus.REJECTED)`, `run.setNotes(request.getComment().trim())`.
   - Lưu kỳ và ghi `tblSystemLog`.
   - Nguồn: Spec §1.4 B20–B22; Q1, Q3, Q4.

4. `List<SettlementApprovalResponse> listApprovals(UUID settlementRunId)`
   - Quyền: `hasAnyAuthority('SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')`.
   - Đọc danh sách approvals của kỳ sắp xếp `runVersion desc, stepNo asc, decidedAt asc`.
   - Nguồn: Spec §1.5 B26; Q2b.

5. Giao dịch độc lập cho hash mismatch:
   - `void rejectDueToDataChanged(UUID settlementRunId, String reason)` với `@Transactional(propagation = Propagation.REQUIRES_NEW)` để commit ngay việc chuyển `REJECTED` và lưu `Notes` trước khi ném ngoại lệ 409 (đáp ứng Q1).

### 2.3 Cập nhật `SettlementRunController`

Thêm các endpoint:
- `POST /settlement-runs/{settlementRunId}/submit`: Trình duyệt kỳ (`@PreAuthorize("hasAuthority('SETTLEMENT:RUN')")`).
- `POST /settlement-runs/{settlementRunId}/approve`: Duyệt kỳ (`@PreAuthorize("hasAuthority('SETTLEMENT:APPROVE')")`).
- `POST /settlement-runs/{settlementRunId}/reject`: Từ chối kỳ (`@PreAuthorize("hasAuthority('SETTLEMENT:APPROVE')")`).
- `GET /settlement-runs/{settlementRunId}/approvals`: Xem lịch sử duyệt (`@PreAuthorize("hasAnyAuthority('SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')")`).

## 3. Danh sách file thay đổi và thêm mới

### 3.1 Production code (`server/src/main/`)

1. `server/src/main/java/vn/unipass/exception/ErrorCode.java` (sửa: thêm 8 mã lỗi đã chốt).
2. `server/src/main/java/vn/unipass/constant/ResponseMessage.java` (sửa: thêm các response message phê duyệt).
3. `server/src/main/java/vn/unipass/dto/request/clearing/ApproveSettlementRunRequest.java` (mới: request body duyệt với comment tùy chọn).
4. `server/src/main/java/vn/unipass/dto/request/clearing/RejectSettlementRunRequest.java` (mới: request body từ chối với comment bắt buộc).
5. `server/src/main/java/vn/unipass/dto/response/clearing/SettlementApprovalResponse.java` (mới: DTO trả về lịch sử duyệt).
6. `server/src/main/java/vn/unipass/service/calculator/SettlementApprovalCalculator.java` (mới: hàm thuần ai phải duyệt và kiểm tra hoàn tất cấp duyệt).
7. `server/src/main/java/vn/unipass/repository/SettlementApprovalRepository.java` (sửa: thêm query methods tìm kiếm và kiểm tra).
8. `server/src/main/java/vn/unipass/service/SettlementRunService.java` (sửa: khai báo `submitRun`, `approveRun`, `rejectRun`, `listApprovals`).
9. `server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java` (sửa: triển khai 4 nghiệp vụ trên cùng helper `rejectDueToDataChanged`).
10. `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java` (sửa: thêm mapping `toApprovalResponse`).
11. `server/src/main/java/vn/unipass/controller/SettlementRunController.java` (sửa: thêm 4 endpoint API).

### 3.2 Test code (`server/src/test/`) — tạo ở bước 4

1. `server/src/test/java/vn/unipass/service/calculator/SettlementApprovalCalculatorTest.java` (mới: unit tests cho hàm thuần).
2. `server/src/test/java/vn/unipass/clearing/SettlementApprovalScenarioTest.java` (mới: scenario tests end-to-end cho luồng duyệt và các lỗi vi phạm).

### 3.3 Tài liệu (`docs/`) — tạo ở bước 4

1. `docs/overview/chuong-1-co-so/kien/uni-68-trinh-duyet-va-duyet.md`
2. `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-68-trinh-duyet-va-duyet.md`
3. `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-68-trinh-duyet-va-duyet.md`
4. Cập nhật `docs/overview/00-muc-luc.md`

## 4. Lệnh chạy test

```powershell
.\mvnw.cmd test -Dtest="SettlementApprovalCalculatorTest,SettlementApprovalScenarioTest"
```

## 5. API docs (theo `unipass-api-docs`)

- Tag: `SettlementRun`
- Group: `clearing`
- Endpoints:
  - `POST /settlement-runs/{settlementRunId}/submit` (private, `SETTLEMENT:RUN`, 200, 403, 404, 409)
  - `POST /settlement-runs/{settlementRunId}/approve` (private, `SETTLEMENT:APPROVE`, 200, 400, 403, 404, 409, 422)
  - `POST /settlement-runs/{settlementRunId}/reject` (private, `SETTLEMENT:APPROVE`, 200, 400, 403, 404, 409, 422)
  - `GET /settlement-runs/{settlementRunId}/approvals` (private, `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE`, 200, 403, 404)

