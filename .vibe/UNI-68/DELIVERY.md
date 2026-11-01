# Delivery: UNI-68 — Trình duyệt và duyệt theo cấu hình

## 1. Tóm tắt bàn giao (Task summary)

Task **UNI-68** do Kiên (kienpt) phụ trách thuộc module "Chia & Duyệt" (Split & Approve), hoàn thành đầy đủ quy trình trình duyệt và phê duyệt phân bổ doanh thu thanh quyết toán theo cấu hình:

1. **Trình duyệt kỳ quyết toán (`POST /settlement-runs/{id}/submit`)**:
   - Kiểm tra chỉ người lập kỳ (maker) mới có quyền trình duyệt (`SETTLEMENT_RUN_NOT_MAKER` 403).
   - Kiểm tra kỳ đang ở trạng thái `CALCULATED` (`SETTLEMENT_RUN_NOT_CALCULATED` 409).
   - Kiểm tra 100% các bảng sao kê nhà vận hành trong kỳ đã được xác nhận `CONFIRMED` (`SETTLEMENT_STATEMENTS_NOT_CONFIRMED` 409).
   - Kiểm tra mã băm đầu vào `InputDataHash` không thay đổi so với thời điểm tính toán (`SETTLEMENT_INPUT_DATA_CHANGED` 409).
   - Chuyển trạng thái kỳ sang `PENDING_APPROVAL`, cập nhật audit fields và ghi log hệ thống (`tblSystemLog`).

2. **Hàm thuần tính toán chính sách phê duyệt (`SettlementApprovalCalculator`)**:
   - Xác định danh sách chính sách áp dụng từ `tblApprovalPolicy` dựa vào mức trợ giá (`ALWAYS` hoặc `HAS_SUBSIDY`).
   - Khớp vai trò đang hiệu lực và loại tổ chức của người gọi với chính sách cấp duyệt tương ứng (`matchPolicy`).
   - Kiểm tra điều kiện hoàn tất cấp duyệt (`isStepFullyApproved`), đảm bảo kỳ có trợ giá bắt buộc phải có cả Sở Xây dựng và Sở Tài chính duyệt cấp 2.

3. **Phê duyệt kỳ quyết toán (`POST /settlement-runs/{id}/approve`)**:
   - Kiểm tra người lập không tự duyệt kỳ của mình (`MAKER_CANNOT_APPROVE` 422 - kiểm tra trước khi kiểm tra vai trò).
   - Kiểm tra trạng thái kỳ phải đang chờ duyệt (`PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`).
   - Kiểm tra mã băm dữ liệu đầu vào. Nếu phát hiện thay đổi, tự động chuyển kỳ sang `REJECTED`, cập nhật `Notes = "dữ liệu đầu vào đã đổi"` trong giao dịch độc lập `REQUIRES_NEW`, ghi log audit và trả HTTP 409.
   - Kiểm tra người duyệt chưa từng duyệt trong cùng phiên bản `RunVersion` (`APPROVER_ALREADY_DECIDED` 409).
   - Phê duyệt cấp 1 chuyển sang `LEVEL_1_APPROVED`.
   - Phê duyệt cấp 2 chuyển sang `APPROVED` và đồng thời chuyển toàn bộ bảng sao kê nhà vận hành sang trạng thái `FINAL`.

4. **Từ chối phê duyệt kỳ quyết toán (`POST /settlement-runs/{id}/reject`)**:
   - Bắt buộc nhập lý do từ chối tối đa 500 ký tự (`APPROVAL_REJECT_REASON_REQUIRED` 400).
   - Chuyển trạng thái kỳ sang `REJECTED`, lưu lý do vào cột `Notes`, ghi bản ghi từ chối vào `tblSettlementApproval`.
   - Cho phép người tạo kỳ thực hiện tính lại (`POST /recalculations`) sau khi bị từ chối với phiên bản `RunVersion` mới.

5. **Tra cứu lịch sử phê duyệt (`GET /settlement-runs/{id}/approvals`)**:
   - Cung cấp danh sách lịch sử phê duyệt, từ chối sắp xếp theo thứ tự phiên bản mới nhất.
   - Bảo mật phân quyền cho các vai trò quản trị thanh toán (`SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE`), kế toán nhà vận hành không có quyền truy cập (`UNAUTHORIZED` 403).

## 2. Danh sách tệp bàn giao (Files staged)

```text
.vibe/UNI-68/DELIVERY.md
.vibe/UNI-68/PLAN.md
.vibe/UNI-68/REVIEW-2.md
.vibe/UNI-68/REVIEW.md
.vibe/UNI-68/SESSION.md
.vibe/UNI-68/SPECS.md
.vibe/UNI-68/TEST.md
docs/api/chia-duyet.md
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/kien/uni-68-trinh-duyet-va-duyet.md
docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-68-trinh-duyet-va-duyet.md
docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-68-trinh-duyet-va-duyet.md
server/src/main/java/vn/unipass/constant/ResponseMessage.java
server/src/main/java/vn/unipass/controller/SettlementRunController.java
server/src/main/java/vn/unipass/dto/request/clearing/ApproveSettlementRunRequest.java
server/src/main/java/vn/unipass/dto/request/clearing/RejectSettlementRunRequest.java
server/src/main/java/vn/unipass/dto/response/clearing/SettlementApprovalResponse.java
server/src/main/java/vn/unipass/dto/response/clearing/SettlementRunSummaryResponse.java
server/src/main/java/vn/unipass/exception/ErrorCode.java
server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java
server/src/main/java/vn/unipass/repository/SettlementApprovalRepository.java
server/src/main/java/vn/unipass/service/calculator/SettlementApprovalCalculator.java
server/src/main/java/vn/unipass/service/impl/SettlementRunRejectHelper.java
server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java
server/src/main/java/vn/unipass/service/SettlementRunService.java
server/src/test/java/vn/unipass/clearing/SettlementApprovalScenarioTest.java
server/src/test/java/vn/unipass/service/calculator/SettlementApprovalCalculatorTest.java
```

## 3. Commit message đề xuất

```text
feat: [UNI-68] submit and approve settlement runs based on approval policy
```
hoặc theo mẫu ngắn:
```text
UNI-68: submit and approve settlement runs based on approval policy
```

## 4. Hướng dẫn chạy và vận hành (Deployment & Run instructions)

1. **Khởi động dịch vụ phụ thuộc:**
   ```bash
   docker compose up -d postgres
   ```
2. **Biên dịch và kiểm tra kiểu:**
   ```bash
   ./mvnw clean compile
   ```
3. **Chạy toàn bộ kiểm thử của task:**
   ```bash
   ./mvnw test "-Dtest=SettlementApprovalCalculatorTest,SettlementApprovalScenarioTest"
   ```

## 5. Danh sách biến môi trường (Environment variables)

Không có biến môi trường mới. Các biến hiện hữu sử dụng:
- `POSTGRES_DB`
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `POSTGRES_PORT`
- `JWT_SECRET`
- `SPRING_PROFILES_ACTIVE`

## 6. Kết quả kiểm thử Bước 4 (Test results)

- Lệnh chạy: `mvnw test "-Dtest=SettlementApprovalCalculatorTest,SettlementApprovalScenarioTest"`
- Tổng số ca kiểm thử: **38 ca**
- Kết quả: **38/38 PASS (100%)**
  - Kịch bản tích hợp (`SettlementApprovalScenarioTest`): **21/21 PASS**
  - Kiểm thử đơn vị thuần túy (`SettlementApprovalCalculatorTest`): **17/17 PASS**
- Thời gian chạy: 1 phút 32 giây.

## 7. Thay đổi thiết kế cần báo team (Schema change notification)

**Không có.**
Không thêm bảng mới ngoài P0, không xóa, đổi tên hoặc di chuyển bất kỳ cột/bảng nào của cơ sở dữ liệu.

