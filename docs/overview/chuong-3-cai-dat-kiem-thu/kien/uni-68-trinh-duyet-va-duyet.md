Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-68
Nguồn tham chiếu: `.vibe/UNI-68/SPECS.md` §6, `.vibe/UNI-68/PLAN.md`, `.vibe/UNI-68/TEST.md`, `docs/api/chia-duyet.md`

# Chương 3 — Cài đặt và thử nghiệm quy trình trình duyệt và phê duyệt thanh toán bù trừ

## 3.1. Kiến trúc

### 3.1.1. Website
Quy trình phê duyệt là nghiệp vụ quản lý tài chính liên ngành, được xây dựng hoàn chỉnh ở tầng Server API và cung cấp đầy đủ hợp đồng giao diện OpenAPI để sẵn sàng tích hợp với ứng dụng quản trị web sau này.

### 3.1.2. Backend
Hệ thống phát triển trên nền tảng **Spring Boot 3.4**, Java 21, tuân thủ nghiêm ngặt mô hình kiến trúc phân tầng (Layered Architecture) với nguyên tắc Dependency Rule:
- **Tầng Điều khiển (`controller`)**: `SettlementRunController` bổ sung 4 API endpoint quản lý quy trình trình duyệt và phê duyệt, được bảo vệ bằng Spring Security `@PreAuthorize`.
- **Tầng Dịch vụ (`service` & `service.impl`)**: `SettlementRunServiceImpl` thực hiện toàn bộ quy trình phối hợp nghiệp vụ, transaction management, kiểm soát tính toàn vẹn và ghi vết audit log. `SettlementRunRejectHelper` đảm bảo việc ghi nhận trạng thái từ chối độc lập bền vững (`REQUIRES_NEW`).
- **Tầng Tính toán thuần túy (`service.calculator`)**: `SettlementApprovalCalculator` chứa toàn bộ logic xác định chính sách áp dụng, so khớp vai trò và kiểm tra hoàn tất cấp duyệt. Hoàn toàn không phụ thuộc Spring framework hay database I/O, cho phép kiểm thử đơn vị với tốc độ micro-giây.
- **Tầng Truy xuất dữ liệu (`repository`)**: `SettlementApprovalRepository`, `ApprovalPolicyRepository`, `SettlementRunRepository`, `OperatorStatementRepository`.
- **Hệ thống xử lý ngoại lệ tập trung**: Mở rộng `ErrorCode` với các mã lỗi chuẩn REST HTTP (400, 403, 409, 422), được tự động định tuyến bởi `GlobalExceptionHandler`.

### 3.1.3. PostgreSQL
PostgreSQL 16 chạy trong Docker Compose, sử dụng các bảng `tblApprovalPolicy`, `tblSettlementApproval`, `tblSettlementRun`, `tblOperatorStatement` từ Flyway migration V20. Tuân thủ trigger kiểm soát khóa dữ liệu `unipass_settlement_run_lock()` và `TRG_tblOperatorStatement_Lock`.

## 3.2. Cài đặt phía server

### 3.2.1. Danh sách các API mới được xây dựng

Toàn bộ các API đều trả về cấu trúc chuẩn `ApiResponse<T>`, yêu cầu phiên đăng nhập hợp lệ và được kiểm soát phân quyền chặt chẽ:

| Phương thức, đường dẫn | Quyền yêu cầu | Mô tả chức năng | Mã phản hồi & Ngoại lệ nghiệp vụ |
|---|---|---|---|
| `POST /settlement-runs/{id}/submit` | `SETTLEMENT:RUN` | Người tạo kỳ trình duyệt khi mọi sao kê đã `CONFIRMED` và hash khớp. Kỳ chuyển sang `PENDING_APPROVAL`. | 200 OK, 403 `SETTLEMENT_RUN_NOT_MAKER`, 404 `SETTLEMENT_RUN_NOT_FOUND`, 409 `SETTLEMENT_RUN_NOT_CALCULATED`, 409 `SETTLEMENT_STATEMENTS_NOT_CONFIRMED`, 409 `SETTLEMENT_INPUT_DATA_CHANGED` |
| `POST /settlement-runs/{id}/approve` | `hasAnyAuthority('SETTLEMENT:APPROVE', 'SETTLEMENT:RUN')` | Phê duyệt kỳ theo cấp: Cấp 1 (`LEVEL_1_APPROVED`), Cấp 2 (`APPROVED`). Kiểm tra người lập không tự duyệt, không trùng người duyệt, đúng vai trò và tổ chức, hash không đổi. Khi `APPROVED`, chuyển toàn bộ sao kê sang `FINAL`. | 200 OK, 403 `UNAUTHORIZED`, 403 `APPROVAL_POLICY_NOT_MATCHED`, 404 `SETTLEMENT_RUN_NOT_FOUND`, 409 `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL`, 409 `APPROVER_ALREADY_DECIDED`, 409 `POLICY_ALREADY_APPROVED`, 409 `SETTLEMENT_INPUT_DATA_CHANGED`, 422 `MAKER_CANNOT_APPROVE` |
| `POST /settlement-runs/{id}/reject` | `hasAnyAuthority('SETTLEMENT:APPROVE', 'SETTLEMENT:RUN')` | Từ chối kỳ phê duyệt kèm lý do bắt buộc (tối đa 500 ký tự). Chuyển kỳ sang `REJECTED`, lưu lý do vào `Notes`. Cho phép tính lại kỳ sau đó. | 200 OK, 400 `APPROVAL_REJECT_REASON_REQUIRED`, 403 `UNAUTHORIZED`, 403 `APPROVAL_POLICY_NOT_MATCHED`, 404 `SETTLEMENT_RUN_NOT_FOUND`, 409 `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL`, 409 `APPROVER_ALREADY_DECIDED`, 409 `SETTLEMENT_INPUT_DATA_CHANGED`, 422 `MAKER_CANNOT_APPROVE` |
| `GET /settlement-runs/{id}/approvals` | `hasAnyAuthority('SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')` | Tra cứu lịch sử phê duyệt và từ chối của kỳ, sắp xếp theo phiên bản mới nhất. | 200 OK, 403 `UNAUTHORIZED`, 404 `SETTLEMENT_RUN_NOT_FOUND` |

### 3.2.2. Chi tiết các thành phần cài đặt mới và mở rộng

1. **Request và Response DTOs**:
   - `ApproveSettlementRunRequest`: Chứa trường `comment` (tùy chọn, tối đa 500 ký tự).
   - `RejectSettlementRunRequest`: Chứa trường `comment` bắt buộc (`@NotBlank`, `@Size(max = 500)`).
   - `SettlementApprovalResponse`: Chứa thông tin chi tiết một lượt duyệt (`settlementApprovalId`, `settlementRunId`, `approvalPolicyId`, `stepNo`, `runVersion`, `decision`, `decidedBy`, `decidedAt`, `comment`).
   - `SettlementRunSummaryResponse`: Bổ sung trường `notes` để phản ánh lý do từ chối phê duyệt gần nhất ra giao diện.

2. **Lớp tính toán thuần túy `SettlementApprovalCalculator`**:
   - `applicablePolicies`: Lọc danh sách chính sách áp dụng theo mức trợ giá của kỳ (`ALWAYS` hoặc `HAS_SUBSIDY`).
   - `policiesForStep`: Lọc chính sách của từng cấp duyệt (1 hoặc 2).
   - `requiredStepForStatus`: Ánh xạ `PENDING_APPROVAL -> 1`, `LEVEL_1_APPROVED -> 2`.
   - `matchPolicy`: Khớp vai trò đang hiệu lực và loại tổ chức của người gọi với chính sách của cấp duyệt hiện tại.
   - `isStepFullyApproved`: Kiểm tra toàn bộ chính sách của cấp đã được phê duyệt. Đảm bảo kỳ có trợ giá bắt buộc phải có cả Sở Giao thông Vận tải và Sở Tài chính cùng duyệt.

3. **Helper giao dịch độc lập `SettlementRunRejectHelper`**:
   - Được chú thích `@Transactional(propagation = Propagation.REQUIRES_NEW)`.
   - Thực thi cập nhật trực tiếp `Status = 'REJECTED'` và `Notes = reason` vào `tblSettlementRun`, commit ngay lập tức khi phát hiện mã băm đầu vào sai lệch trong quá trình phê duyệt/từ chối, tránh bị rollback khi phương thức chính ném exception 409.

4. **Tầng dịch vụ `SettlementRunServiceImpl`**:
   - Cài đặt `submitRun`: Khóa kỳ với `findForUpdate`, kiểm tra người tạo kỳ, kiểm tra trạng thái `CALCULATED`, kiểm tra 100% sao kê đã `CONFIRMED`, kiểm tra mã băm đầu vào, chuyển sang `PENDING_APPROVAL`, ghi log kiểm toán.
   - Cài đặt `approveRun`: Đọc kỳ qua `findById` (tránh giữ pessimistic write lock gây deadlock với transaction con), kiểm tra người lập không tự duyệt trước tiên (`MAKER_CANNOT_APPROVE` 422), kiểm tra trạng thái chờ duyệt, kiểm tra hash đầu vào (tự động chuyển `REJECTED` nếu lệch), kiểm tra không trùng người duyệt trong version, kiểm tra vai trò/tổ chức theo `tblApprovalPolicy`, ghi nhận bản ghi duyệt `APPROVED`, chuyển trạng thái `LEVEL_1_APPROVED` hoặc `APPROVED` (chuyển sao kê sang `FINAL`), ghi log kiểm toán.
   - Cài đặt `rejectRun`: Kiểm tra tương tự, ghi nhận bản ghi `REJECTED`, chuyển kỳ sang `REJECTED`, lưu lý do vào `Notes`.
   - Cài đặt `listApprovals`: Tra cứu toàn bộ bản ghi phê duyệt của kỳ, ánh xạ qua `SettlementRunMapper.toApproval`.

## 3.3. Chạy thử nghiệm và kết quả

### 3.3.1. Môi trường thử nghiệm
- **Hệ điều hành:** Windows 11.
- **Cơ sở dữ liệu:** PostgreSQL 16 chạy trong Docker Compose, Flyway migration V01–V20.
- **Tài khoản kiểm thử:** Sử dụng 17 tài khoản nhân viên được seed tự động từ `StaffSeeder` theo srs-01 §3.3 (`FMC-003`, `FMC-004`, `SGTVT-002`, `STC-003`, `STC-002`, `TRANSERCO-002`, `METRO-002`).

### 3.3.2. Bảng ca kiểm thử kịch bản chức năng (`SettlementApprovalScenarioTest.java`)

| STT | Mã ca test | Mục tiêu kiểm thử | Dữ liệu đầu vào | Kết quả kỳ vọng | Kết quả thực tế | Trạng thái |
|---|---|---|---|---|---|---|
| 1 | T1 | Trình duyệt kỳ thành công | Kỳ CALCULATED, mọi sao kê CONFIRMED, hash khớp, gọi bởi maker | HTTP 200 OK, kỳ chuyển sang `PENDING_APPROVAL`, ghi log audit | HTTP 200 OK, status PENDING_APPROVAL | PASS |
| 2 | T2 | Chặn trình duyệt khi còn sao kê DRAFT | Kỳ có 1 sao kê Transerco CONFIRMED, 1 sao kê Metro DRAFT | HTTP 409 Conflict (`SETTLEMENT_STATEMENTS_NOT_CONFIRMED`) | HTTP 409 Conflict | PASS |
| 3 | T3 | Chặn trình duyệt khi có sao kê DISPUTED | Kỳ có sao kê bị khiếu nại DISPUTED | HTTP 409 Conflict (`SETTLEMENT_STATEMENTS_NOT_CONFIRMED`) | HTTP 409 Conflict | PASS |
| 4 | T4 | Chặn người không phải maker trình duyệt | Cán bộ khác có quyền `SETTLEMENT:RUN` gọi submit | HTTP 403 Forbidden (`SETTLEMENT_RUN_NOT_MAKER`) | HTTP 403 Forbidden | PASS |
| 5 | T5 | Chặn trình duyệt khi kỳ không ở CALCULATED | Gọi submit trên kỳ đang ở trạng thái DRAFT | HTTP 409 Conflict (`SETTLEMENT_RUN_NOT_CALCULATED`) | HTTP 409 Conflict | PASS |
| 6 | T6 | Chặn trình duyệt khi hash đầu vào bị lệch | Dữ liệu vé phân bổ bị sửa đổi trước khi trình | HTTP 409 Conflict (`SETTLEMENT_INPUT_DATA_CHANGED`), kỳ ở lại `CALCULATED` | HTTP 409 Conflict, kỳ ở lại CALCULATED | PASS |
| 7 | T7 | Người lập kỳ tự bấm duyệt | Người tạo kỳ (`FMC-003`) gọi POST approve | HTTP 422 Unprocessable Entity (`MAKER_CANNOT_APPROVE`) | HTTP 422 Unprocessable Entity | PASS |
| 8 | T8 | Chặn người không có quyền duyệt | Cán bộ `FINANCE_VIEWER` gọi POST approve | HTTP 403 Forbidden (`UNAUTHORIZED`) | HTTP 403 Forbidden | PASS |
| 9 | T9 | Chặn cán bộ SGTVT duyệt cấp 1 | Cán bộ SGTVT gọi duyệt khi kỳ đang `PENDING_APPROVAL` | HTTP 403 Forbidden (`APPROVAL_POLICY_NOT_MATCHED`) | HTTP 403 Forbidden | PASS |
| 10 | T10 | Cán bộ FMC duyệt cấp 1 thành công | Cán bộ FMC (`CLEARING_APPROVER`) gọi duyệt cấp 1 | HTTP 200 OK, ghi nhận bản ghi duyệt, kỳ chuyển `LEVEL_1_APPROVED` | HTTP 200 OK, LEVEL_1_APPROVED | PASS |
| 11 | T11 | Chặn người duyệt cấp 1 duyệt lại lần nữa | Cán bộ FMC gọi duyệt tiếp sau khi đã duyệt | HTTP 409 Conflict (`APPROVER_ALREADY_DECIDED`) | HTTP 409 Conflict | PASS |
| 12 | T12 | Chặn cán bộ FMC duyệt cấp 2 | Cán bộ FMC gọi duyệt khi kỳ đang `LEVEL_1_APPROVED` | HTTP 403 Forbidden (`APPROVAL_POLICY_NOT_MATCHED`) | HTTP 403 Forbidden | PASS |
| 13 | T13 | Chặn từ chối không có lý do | Cán bộ gọi POST reject với lý do rỗng | HTTP 400 Bad Request (`APPROVAL_REJECT_REASON_REQUIRED`) | HTTP 400 Bad Request | PASS |
| 14 | T14 | Cán bộ FMC từ chối cấp 1 thành công | Cán bộ FMC gọi reject kèm lý do hợp lệ | HTTP 200 OK, kỳ chuyển `REJECTED`, `Notes` lưu lý do từ chối | HTTP 200 OK, REJECTED, Notes cập nhật | PASS |
| 15 | T15 | Người tạo kỳ tính lại kỳ sau khi bị từ chối | Người tạo kỳ gọi POST recalculations trên kỳ REJECTED | HTTP 200 OK, `RunVersion` = 2, kỳ chuyển `CALCULATED`, sao kê v2 ở `DRAFT` | HTTP 200 OK, v2 CALCULATED | PASS |
| 16 | T16 | Tự động REJECTED khi hash lệch lúc chờ duyệt | Dữ liệu đầu vào bị đổi khi đang PENDING_APPROVAL, cán bộ bấm duyệt | HTTP 409 Conflict (`SETTLEMENT_INPUT_DATA_CHANGED`), kỳ tự động sang `REJECTED`, `Notes = "dữ liệu đầu vào đã đổi"` | HTTP 409 Conflict, tự động REJECTED, Notes lưu đúng | PASS |
| 17 | T17 | Phê duyệt hoàn tất kỳ không trợ giá | FMC duyệt cấp 1 (`LEVEL_1_APPROVED`), sau đó SGTVT duyệt cấp 2 | HTTP 200 OK, kỳ chuyển `APPROVED`, 100% sao kê chuyển sang `FINAL` | HTTP 200 OK, APPROVED, sao kê FINAL | PASS |
| 18 | T18 | Chặn duyệt tiếp kỳ đã APPROVED | Cán bộ gọi approve khi kỳ đã ở `APPROVED` | HTTP 409 Conflict (`SETTLEMENT_RUN_NOT_AWAITING_APPROVAL`) | HTTP 409 Conflict | PASS |
| 19 | T19 | Chặn cùng 1 người duyệt cả cấp 1 và cấp 2 | Cùng một cá nhân duyệt cấp 1 rồi duyệt tiếp cấp 2 | HTTP 409 Conflict (`APPROVER_ALREADY_DECIDED`) | HTTP 409 Conflict | PASS |
| 20 | T20 | Tra cứu lịch sử phê duyệt của kỳ | Cán bộ điều hành (maker) hoặc cán bộ duyệt gọi GET approvals | HTTP 200 OK, trả về danh sách lịch sử phê duyệt chi tiết | HTTP 200 OK, đủ bản ghi lịch sử | PASS |
| 21 | T21 | Chặn kế toán nhà vận hành xem lịch sử duyệt | Kế toán Transerco gọi GET approvals | HTTP 403 Forbidden (`UNAUTHORIZED`) | HTTP 403 Forbidden | PASS |

### 3.3.3. Bảng ca kiểm thử đơn vị thuần túy (`SettlementApprovalCalculatorTest.java`)

| STT | Mã ca test | Mục tiêu kiểm thử | Dữ liệu kiểm thử | Kết quả kỳ vọng | Kết quả thực tế | Trạng thái |
|---|---|---|---|---|---|---|
| 1 | U1 | Lọc chính sách áp dụng khi không trợ giá | 3 policies, `totalSubsidyVnd = 0` | Chỉ trả về 2 chính sách `ALWAYS` (không có STC) | Kích thước 2, không có STC | PASS |
| 2 | U2 | Lọc chính sách áp dụng khi có trợ giá | 3 policies, `totalSubsidyVnd = 100.000` | Trả về đủ cả 3 chính sách (có STC) | Kích thước 3, có STC | PASS |
| 3 | U3 | **Kỳ có trợ giá mà chỉ SGTVT duyệt thì chưa APPROVED** | Có trợ giá, cấp 2 chỉ có SGTVT duyệt | `isStepFullyApproved(2)` trả về `false` | Bằng `false` | PASS |
| 4 | U4 | Kỳ có trợ giá, cả SGTVT và STC đều duyệt (SGTVT trước, STC sau) | Có trợ giá, đủ 2 quyết định duyệt | `isStepFullyApproved(2)` trả về `true` | Bằng `true` | PASS |
| 5 | U5 | Kỳ có trợ giá, cả STC và SGTVT đều duyệt (STC trước, SGTVT sau) | Có trợ giá, đủ 2 quyết định duyệt (đảo thứ tự) | `isStepFullyApproved(2)` trả về `true` | Bằng `true` | PASS |
| 6 | U6 | Kỳ không có trợ giá, SGTVT duyệt cấp 2 | Không trợ giá, chỉ cần SGTVT duyệt | `isStepFullyApproved(2)` trả về `true` | Bằng `true` | PASS |
| 7 | U7 | Kiểm tra cấp 1 khi FMC đã duyệt | Cấp 1, có bản ghi FMC APPROVED | `isStepFullyApproved(1)` trả về `true` | Bằng `true` | PASS |
| 8 | U8 | Kiểm tra cấp 1 khi chưa ai duyệt | Cấp 1, danh sách approvals rỗng | `isStepFullyApproved(1)` trả về `false` | Bằng `false` | PASS |
| 9 | U9 | Khớp chính sách cấp 1 cho cán bộ FMC | Vai trò `CLEARING_APPROVER`, tổ chức `CLEARING_CENTER` | Khớp đúng chính sách `AP_FMC_STEP1` | Khớp policy Step 1 | PASS |
| 10 | U10 | Chặn cán bộ SGTVT khớp chính sách cấp 1 | Vai trò `REGULATOR_APPROVER`, tổ chức `REGULATOR` | Trả về `Optional.empty()` | Rỗng | PASS |
| 11 | U11 | Chặn STC duyệt cấp 2 khi kỳ không có trợ giá | Vai trò `FINANCE_APPROVER` trên kỳ không trợ giá | Trả về `Optional.empty()` | Rỗng | PASS |
| 12 | U12 | Khớp chính sách STC duyệt cấp 2 khi kỳ có trợ giá | Vai trò `FINANCE_APPROVER` trên kỳ có trợ giá | Khớp đúng chính sách `AP_STC_STEP2_SUBSIDY` | Khớp policy STC | PASS |
| 13 | U13 | Chặn khi vai trò đúng nhưng loại tổ chức sai | Vai trò `CLEARING_APPROVER`, tổ chức `REGULATOR` | Trả về `Optional.empty()` | Rỗng | PASS |
| 14 | U14 | Xử lý tài khoản có nhiều vai trò đồng thời | Vai trò gồm `SUPPORT_AGENT` và `CLEARING_APPROVER` | Khớp đúng chính sách `AP_FMC_STEP1` | Khớp policy Step 1 | PASS |
| 15 | U15 | Xác định cấp duyệt cho trạng thái `PENDING_APPROVAL` | Status `PENDING_APPROVAL` | Trả về cấp `1` | Giá trị 1 | PASS |
| 16 | U16 | Xác định cấp duyệt cho trạng thái `LEVEL_1_APPROVED` | Status `LEVEL_1_APPROVED` | Trả về cấp `2` | Giá trị 2 | PASS |
| 17 | U17 | Chặn xác định cấp duyệt cho các trạng thái không chờ duyệt | Status `CALCULATED`, `APPROVED`, `REJECTED` | Ném `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` | Ngoại lệ 409 | PASS |

### 3.3.4. Tổng kết kiểm thử

- **Tổng số ca kiểm thử:** 38 ca (21 kịch bản tích hợp + 17 kiểm thử đơn vị).
- **Tỷ lệ thành công:** 38/38 (100%).
- **Thời gian chạy:** 1 phút 32 giây.
- **Tuân thủ quy tắc locked business rules:** Đảm bảo toàn diện các yêu cầu bắt buộc: người lập không tự duyệt, không trùng người duyệt, kỳ có trợ giá chỉ Sở Giao thông Vận tải duyệt thì chưa `APPROVED`, lệch hash tự động chuyển `REJECTED` bền vững, khi `APPROVED` toàn bộ sao kê chuyển sang `FINAL`.

## 3.4. Bảng đối chiếu đặc tả và kiểm thử

| Nhóm đặc tả (SPECS.md) | Thành phần mã nguồn thực thi | Danh sách ca kiểm thử liên quan | Kết quả kiểm thử | Kết luận |
|---|---|---|---|---|
| B1–B5: Trình duyệt kỳ quyết toán | `SettlementRunServiceImpl.java` (`submitRun`) | T1, T2, T3, T4, T5, T6 | 6/6 PASS | Đạt (Khớp spec) |
| B6–B9: Cơ chế xác định chính sách duyệt | `SettlementApprovalCalculator.java` (`applicablePolicies`, `isStepFullyApproved`) | U1, U2, U3, U4, U5, U6, U7, U8 | 8/8 PASS | Đạt (Khớp spec) |
| B10–B19: Quy trình phê duyệt 2 cấp | `SettlementRunServiceImpl.java` (`approveRun`), `SettlementApprovalCalculator.java` | T7–T12, T17–T19, U9–U17 | 18/18 PASS | Đạt (Khớp spec) |
| B20–B22: Từ chối duyệt & xử lý lệch hash | `SettlementRunServiceImpl.java` (`rejectRun`), `SettlementRunRejectHelper.java` | T13, T14, T15, T16 | 4/4 PASS | Đạt (Khớp spec) |
| B23–B26: Giao diện API REST | `SettlementRunController.java` | T1, T10, T14, T20, T21 | 5/5 PASS | Đạt (Khớp spec) |
