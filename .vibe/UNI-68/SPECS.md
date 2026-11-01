# Spec: UNI-68 — Trình duyệt và duyệt theo cấu hình

Status: `APPROVED` (01/11/2026, `approve 1`)
Database: `docs/database/08-revenue-clearing.md` §4.8, §4.10, §4.11, §4.12; `docs/database/01-iam-rbac.md` §4.4, §7
P0: có. `tblSettlementRun`, `tblApprovalPolicy`, `tblSettlementApproval`, `tblOperatorStatement` đều thuộc danh sách P0 (`docs/database/00-danh-gia-va-pham-vi.md` §3 dòng 47, 51; `docs/specs/kien/srs-08-bu-tru.md` §3.1).

## 1. Behavior

Chỉ ghi câu có nguồn trích dẫn từ tài liệu đặc tả hoặc quy định dự án, và câu trả lời của người dùng.

### 1.1 Trình duyệt kỳ quyết toán (`CALCULATED → PENDING_APPROVAL`)

| # | Hành vi | Nguồn |
|---|---|---|
| B1 | Người lập kỳ (`run.calculatedBy == caller`) với quyền `SETTLEMENT:RUN` (`CLEARING_OPERATOR`) được gọi API trình duyệt kỳ (`POST /settlement-runs/{settlementRunId}/submit`). Người không phải người lập hoặc không có quyền `SETTLEMENT:RUN` bị từ chối, HTTP 403 `SETTLEMENT_RUN_NOT_MAKER` hoặc `UNAUTHORIZED` | docs/specs/kien/srs-08-bu-tru.md §3.3; docs/database/08-revenue-clearing.md §4.8 |
| B2 | Thao tác trình duyệt chỉ được chấp nhận khi kỳ đang ở trạng thái `CALCULATED`. Nếu kỳ ở trạng thái khác (`DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `REJECTED`, v.v.) thì bị từ chối, HTTP 409 `SETTLEMENT_RUN_NOT_CALCULATED` | docs/specs/kien/srs-08-bu-tru.md §3.3; docs/database/08-revenue-clearing.md §4.8; Q4 |
| B3 | Mọi sao kê của kỳ ở `RunVersion` hiện tại phải có trạng thái `CONFIRMED`. Nếu còn ít nhất một sao kê chưa xác nhận (ở trạng thái `DRAFT` hoặc `DISPUTED`) thì bị từ chối trình duyệt, HTTP 409 `SETTLEMENT_STATEMENTS_NOT_CONFIRMED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-14, kiểm tra dòng 151, 152; Task ("Trình lúc còn sao kê chưa xác nhận: bị từ chối"); Q4 |
| B4 | Lúc trình duyệt, hệ thống tính lại `InputDataHash` từ dữ liệu đầu vào hiện tại (các `PassAllocationId` và `RideId` mà kỳ nhận). Nếu hash tính lại khác hash đã lưu trong `run.inputDataHash`: kỳ ở lại `CALCULATED`, hệ thống từ chối trình duyệt và yêu cầu người lập tính lại version mới, HTTP 409 `SETTLEMENT_INPUT_DATA_CHANGED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-26; Q95; Q1; docs/database/08-revenue-clearing.md §4.8 |
| B5 | Khi thỏa mãn mọi điều kiện, kỳ chuyển trạng thái sang `PENDING_APPROVAL`, cập nhật `updatedBy`, `updatedAt`, ghi nhật ký hệ thống | docs/specs/kien/srs-08-bu-tru.md §3.3; UP-CLR-14 |

### 1.2 Hàm thuần xác định chính sách phê duyệt ("ai phải duyệt")

| # | Hành vi | Nguồn |
|---|---|---|
| B6 | Hàm thuần đọc cấu hình từ `tblApprovalPolicy` dựa trên thông tin kỳ (`TotalSubsidyVnd`). Dòng cấu hình có `AppliesWhen = 'ALWAYS'` luôn áp dụng; dòng cấu hình có `AppliesWhen = 'HAS_SUBSIDY'` chỉ áp dụng khi kỳ có `TotalSubsidyVnd > 0` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-06, UP-CLR-28, Q93, Q100a–d; docs/database/08-revenue-clearing.md §4.11; Q3 |
| B7 | Cấu hình P0 gồm 3 dòng: Cấp 1 (`StepNo = 1`): `CLEARING_APPROVER`, loại tổ chức `CLEARING_CENTER`, `ALWAYS`; Cấp 2 (`StepNo = 2`): `REGULATOR_APPROVER`, loại tổ chức `REGULATOR`, `ALWAYS`; Cấp 2 (`StepNo = 2`): `FINANCE_APPROVER`, loại tổ chức `FINANCE_AUTHORITY`, `HAS_SUBSIDY` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-28; V20 tblApprovalPolicy; docs/database/08-revenue-clearing.md §4.11 |
| B8 | Khi kỳ có `TotalSubsidyVnd > 0`, cấp 2 có 2 dòng cấu hình áp dụng độc lập (Sở Xây dựng và Sở Tài chính, thứ tự nào duyệt trước cũng được). Nếu kỳ có trợ giá mà chỉ Sở Xây dựng duyệt thì kỳ chưa `APPROVED` mà vẫn tiếp tục ở `LEVEL_1_APPROVED` chờ Sở Tài chính duyệt | docs/specs/kien/srs-08-bu-tru.md UP-CLR-06, UP-CLR-28 kiểm tra dòng 167; Task ("Unit test: kỳ có trợ giá mà chỉ Sở Xây dựng duyệt thì chưa APPROVED") |
| B9 | Khi kỳ không có trợ giá (`TotalSubsidyVnd = 0`), cấp 2 chỉ cần Sở Xây dựng duyệt (`ALWAYS`), không yêu cầu Sở Tài chính. Khi Sở Xây dựng duyệt xong thì hoàn tất cấp 2 | docs/specs/kien/srs-08-bu-tru.md UP-CLR-27, UP-CLR-28; docs/database/08-revenue-clearing.md §4.11 |

### 1.3 Phê duyệt kỳ và chuyển trạng thái (`PENDING_APPROVAL → LEVEL_1_APPROVED → APPROVED`)

| # | Hành vi | Nguồn |
|---|---|---|
| B10 | Người gọi API phê duyệt phải có quyền `SETTLEMENT:APPROVE` (UP-IAM-04). Cán bộ không có quyền này (ví dụ `FINANCE_VIEWER`, hoặc khách vãng lai) gọi API duyệt bị từ chối, HTTP 403 `UNAUTHORIZED` | docs/specs/kien/srs-01-dang-nhap.md UP-IAM-04, 15; docs/specs/kien/srs-08-bu-tru.md UP-CLR-28 kiểm tra dòng 169; Task ("Người không có quyền gọi API duyệt: bị từ chối") |
| B11 | Người tạo kỳ không được tự phê duyệt kỳ đó (`run.calculatedBy == caller`). Hệ thống kiểm tra người lập không tự duyệt trước khi kiểm tra vai trò: Người lập bấm duyệt bị từ chối ngay, HTTP 422 `MAKER_CANNOT_APPROVE` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-07, kiểm tra dòng 147; docs/database/08-revenue-clearing.md §4.12 luật 1; Task ("Người lập bấm duyệt: bị từ chối"); Q4 |
| B12 | Kỳ phải ở trạng thái chờ duyệt tương ứng với cấp duyệt: `PENDING_APPROVAL` đối với cấp 1, hoặc `LEVEL_1_APPROVED` đối với cấp 2. Nếu kỳ ở trạng thái khác (chưa trình `DRAFT`, `CALCULATED`, hoặc đã `APPROVED`, `REJECTED`) thì bị từ chối, HTTP 409 `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` | docs/database/08-revenue-clearing.md §4.12 luật 3; docs/specs/kien/srs-08-bu-tru.md §3.3; Q4 |
| B13 | Quyền `SETTLEMENT:APPROVE` thôi chưa đủ: Người duyệt phải có vai trò `RequiredRoleCode` và thuộc tổ chức loại `RequiredOrganizationType` khớp với một dòng cấu hình `tblApprovalPolicy` đang áp dụng cho cấp hiện tại của kỳ (cấp 1 khi `PENDING_APPROVAL`, cấp 2 khi `LEVEL_1_APPROVED`, có lọc `AppliesWhen`). Bước 1 chỉ nhận `CLEARING_APPROVER` thuộc `CLEARING_CENTER`. Bước 2 chỉ nhận `REGULATOR_APPROVER` thuộc `REGULATOR`, hoặc `FINANCE_APPROVER` thuộc `FINANCE_AUTHORITY` (khi có trợ giá). `CLEARING_APPROVER` duyệt bước 2 hoặc người không khớp chính sách bị từ chối, HTTP 403 `APPROVAL_POLICY_NOT_MATCHED` | docs/specs/kien/srs-01-dang-nhap.md UP-IAM-10, kiểm tra dòng 198; docs/specs/kien/srs-08-bu-tru.md UP-CLR-28; docs/database/08-revenue-clearing.md §4.12 luật 2; Q3, Q4 |
| B14 | Mọi người duyệt trong cùng một `RunVersion` phải là những người khác nhau (`caller` chưa từng có quyết định nào trong `RunVersion` hiện tại của kỳ). Cùng một người duyệt cấp 1 rồi cấp 2 bị từ chối, HTTP 409 `APPROVER_ALREADY_DECIDED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-15, kiểm tra dòng 153; docs/database/08-revenue-clearing.md §4.12 luật 5; Q4 |
| B15 | Mỗi dòng cấu hình `ApprovalPolicy` có tối đa một lượt `APPROVED` trên một `RunVersion`. Lượt duyệt thứ hai cho cùng một dòng cấu hình bị từ chối, HTTP 409 `POLICY_ALREADY_APPROVED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-28; docs/database/08-revenue-clearing.md §4.12; V20 unique index `UX_tblSettlementApproval_Approved`; Q4 |
| B16 | Khi ghi lượt duyệt `APPROVED`: hệ thống thêm bản ghi vào `tblSettlementApproval` với `SettlementRunId`, `ApprovalPolicyId`, `StepNo`, `RunVersion`, `Decision = APPROVED`, `DecidedBy`, `DecidedAt`, `Comment` (tùy chọn) | docs/database/08-revenue-clearing.md §4.12; V20 tblSettlementApproval |
| B17 | Kỳ chuyển `PENDING_APPROVAL → LEVEL_1_APPROVED` khi mọi dòng cấu hình cấp 1 phải áp dụng đã có lượt `APPROVED` ở `RunVersion` hiện tại | docs/specs/kien/srs-08-bu-tru.md UP-CLR-27, kiểm tra dòng 165 |
| B18 | Kỳ chuyển `LEVEL_1_APPROVED → APPROVED` khi mọi dòng cấu hình cấp 2 phải áp dụng đã có lượt `APPROVED` ở `RunVersion` hiện tại | docs/specs/kien/srs-08-bu-tru.md UP-CLR-27, kiểm tra dòng 166, 168 |
| B19 | Khi kỳ chuyển sang `APPROVED`, toàn bộ sao kê của kỳ ở version hiện tại (`tblOperatorStatement`) đang ở trạng thái `CONFIRMED` tự động chuyển sang trạng thái `FINAL` | docs/specs/kien/srs-08-bu-tru.md §3.3; docs/database/08-revenue-clearing.md §4.10; Task ("APPROVED (sao kê FINAL)") |

### 1.4 Từ chối kỳ và tự động REJECTED khi lệch hash

| # | Hành vi | Nguồn |
|---|---|---|
| B20 | Người duyệt có quyền từ chối kỳ bù trừ (`Decision = REJECTED`). Khi từ chối, bắt buộc phải có lý do (`comment` không được rỗng, tối đa 500 ký tự). Người duyệt từ chối mà không ghi lý do bị từ chối, HTTP 400 `APPROVAL_REJECT_REASON_REQUIRED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-22, kiểm tra dòng 159; docs/database/08-revenue-clearing.md §4.12; V20 CK_tblSettlementApproval_RejectReason; Task ("API duyệt và từ chối (bắt buộc lý do)"); Q4 |
| B21 | Khi người duyệt từ chối có lý do: hệ thống ghi nhận lượt `REJECTED` vào `tblSettlementApproval` và chuyển trạng thái kỳ sang `REJECTED`. Người lập phải thực hiện tính lại kỳ (tăng `RunVersion`, kỳ chuyển `REJECTED → DRAFT → CALCULATED`) trước khi có thể trình duyệt lại. Không trình lại trên cùng version | docs/specs/kien/srs-08-bu-tru.md UP-CLR-22, kiểm tra dòng 160 |
| B22 | Trước mỗi lượt duyệt (cả duyệt và từ chối), hệ thống tính lại `InputDataHash` từ dữ liệu đầu vào hiện tại. Nếu hash lệch so với `run.inputDataHash` đã lưu và kỳ đang `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`: hệ thống không ghi lượt duyệt của người dùng; hệ thống lưu trạng thái kỳ sang `REJECTED` và cập nhật trường `Notes` là `"dữ liệu đầu vào đã đổi"` trong một giao dịch độc lập được commit (không để bị rollback), ghi nhận lịch sử vào `tblSystemLog`, rồi trả về lỗi HTTP 409 `SETTLEMENT_INPUT_DATA_CHANGED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-26, Q101, kiểm tra dòng 164; docs/database/08-revenue-clearing.md §4.12 luật 7; Task ("Hash lệch khi đang chờ duyệt thì tự REJECTED"); Q1, Q4 |

### 1.5 API endpoints

| # | Endpoint | Method | Quyền / Vai trò | Mô tả |
|---|---|---|---|---|
| B23 | `/settlement-runs/{settlementRunId}/submit` | POST | `SETTLEMENT:RUN` (chỉ người tạo kỳ) | Trình duyệt kỳ (`CALCULATED → PENDING_APPROVAL`) |
| B24 | `/settlement-runs/{settlementRunId}/approve` | POST | `SETTLEMENT:APPROVE` (vai trò & tổ chức theo cấu hình) | Phê duyệt kỳ (chuyển `LEVEL_1_APPROVED` hoặc `APPROVED`). Request body tùy chọn `{"comment": "..."}` |
| B25 | `/settlement-runs/{settlementRunId}/reject` | POST | `SETTLEMENT:APPROVE` (vai trò & tổ chức theo cấu hình) | Từ chối kỳ kèm lý do bắt buộc (chuyển `REJECTED`). Request body bắt buộc `{"comment": "..."}` |
| B26 | `/settlement-runs/{settlementRunId}/approvals` | GET | `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | Danh sách lịch sử các lượt duyệt/từ chối của kỳ. Kế toán nhà vận hành chưa xem |

## 2. Out of scope

- Giao diện web người dùng (frontend): task này chỉ thực hiện backend Spring Boot.
- Chi trả thực tế qua ngân hàng (`tblPayout`).
- Kỳ điều chỉnh `ADJUSTMENT` (chưa làm ở P0 theo UP-CLR-08, Q88).
- Trợ giá thực tế từ ngân sách nhà nước (P0 trợ giá = 0, chỉ hỗ trợ unit test cấu hình trợ giá).
- Bổ sung bảng CSDL mới hay thay đổi cấu trúc bảng CSDL đã di trú ở V20.

## 3. Data

Các bảng và cột đọc/ghi (tất cả đều đã có sẵn trong migration V11, V17, V20, không thêm migration mới):

- `tblSettlementRun`:
  - Đọc/Ghi: `SettlementRunId`, `RunNo`, `RunVersion`, `Status`, `InputDataHash`, `TotalGrossRevenueVnd`, `TotalNetPayableVnd`, `TotalSubsidyVnd`, `CalculatedBy`, `Notes`, `UpdatedBy`, `UpdatedAt`.
- `tblApprovalPolicy`:
  - Đọc: `ApprovalPolicyId`, `PolicyCode`, `StepNo`, `RequiredRoleCode`, `RequiredOrganizationType`, `IsMandatory`, `AppliesWhen`.
- `tblSettlementApproval`:
  - Đọc/Ghi: `SettlementApprovalId`, `SettlementRunId`, `ApprovalPolicyId`, `StepNo`, `RunVersion`, `Decision`, `DecidedBy`, `DecidedAt`, `Comment`, `CreatedAt`.
- `tblOperatorStatement`:
  - Đọc/Ghi: `OperatorStatementId`, `SettlementRunId`, `RunVersion`, `Status` (chuyển sang `FINAL` khi kỳ `APPROVED`), `UpdatedBy`, `UpdatedAt`.
- `tblStaff`, `tblOrganization`, `tblUserRole`, `tblRole`, `tblUserAccount`:
  - Đọc: kiểm tra quyền `SETTLEMENT:APPROVE`, `RequiredRoleCode`, `RequiredOrganizationType`, quan hệ người dùng và tổ chức.
- `tblSystemLog`:
  - Ghi: nhật ký các thao tác trình duyệt, phê duyệt, từ chối và tự động chuyển `REJECTED` khi lệch hash.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `docs/specs/kien/srs-08-bu-tru.md` §3.3 dòng 134-135; Q101 | Khi hash đầu vào bị lệch lúc đang chờ duyệt (`PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`), srs-08 §3.3 ghi "Lý do này ghi ở đâu (lượt REJECTED của tài khoản SYSTEM, hay tblSystemLog) chốt ở bước 1 của task code". Bạn chọn phương án nào: (a) Ghi 1 lượt duyệt `REJECTED` vào `tblSettlementApproval` với tài khoản `SYSTEM` và ghi `tblSystemLog`; hay (b) Chuyển kỳ sang `REJECTED`, ghi lý do vào trường `Notes` của `tblSettlementRun` và ghi `tblSystemLog` (không ghi vào `tblSettlementApproval` để tránh vướng khóa ngoại và unique index của policy)? Đề xuất: chọn (b). | chọn (b). Lưu REJECTED và Notes trước rồi mới trả 409 (không để giao dịch hoàn tác); Notes giữ lý do gần nhất, lịch sử ở tblSystemLog. Hash lệch lúc trình thì ở lại CALCULATED, trả 409. |
| Q2 | `docs/specs/kien/srs-08-bu-tru.md` §1.3, §3.3 | Về thiết kế endpoint duyệt và từ chối: Nên tách thành 2 endpoint rõ ràng `POST /settlement-runs/{settlementRunId}/approve` (comment tùy chọn) và `POST /settlement-runs/{settlementRunId}/reject` (comment bắt buộc, tối đa 500 ký tự); hay dùng chung 1 endpoint `POST /settlement-runs/{settlementRunId}/approvals` với request body `{"decision": "APPROVED" / "REJECTED", "comment": "..."}`? Đề xuất: Cung cấp cả 2 endpoint `approve` và `reject` để tường minh và tiện cho gọi API lẫn tài liệu Swagger, đồng thời có `GET .../approvals` để xem lịch sử duyệt. | chọn (a). Q2b: GET .../approvals cho SETTLEMENT:RUN và SETTLEMENT:APPROVE, kế toán nhà vận hành chưa xem. |
| Q3 | `docs/database/08-revenue-clearing.md` §4.11, §4.12; `srs-08` UP-CLR-28 | Khi gọi API duyệt hoặc từ chối, người duyệt có cần truyền `approvalPolicyId` trong request body không, hay hệ thống tự động suy ra `approvalPolicyId` từ vai trò (`RequiredRoleCode`) và loại tổ chức (`RequiredOrganizationType`) của người đăng nhập khớp với chính sách của cấp hiện tại? Đề xuất: Hệ thống tự động suy ra để đảm bảo an toàn và người dùng không phải tra mã policy. | chọn (a), cấp lấy từ trạng thái kỳ, lọc AppliesWhen, không khớp thì 403. |
| Q4 | `server/src/main/java/vn/unipass/exception/ErrorCode.java` | Đề xuất bổ sung các mã lỗi cụ thể vào `ErrorCode`: (1) `SETTLEMENT_STATEMENTS_NOT_CONFIRMED` (409 Conflict): Còn sao kê chưa xác nhận khi trình duyệt; (2) `SETTLEMENT_INPUT_DATA_CHANGED` (409 Conflict): Dữ liệu đầu vào đã đổi (hash lệch); (3) `SETTLEMENT_RUN_NOT_PENDING_APPROVAL` (409 Conflict): Kỳ không ở trạng thái chờ duyệt; (4) `APPROVAL_REJECT_REASON_REQUIRED` (400 Bad Request): Từ chối duyệt nhưng không có lý do; (5) `APPROVAL_POLICY_NOT_MATCHED` (403 Forbidden): Người duyệt không đúng vai trò hoặc tổ chức quy định; (6) `APPROVER_ALREADY_DECIDED` (409 Conflict): Người duyệt đã có lượt quyết định trong version hiện tại; (7) `POLICY_ALREADY_APPROVED` (409 Conflict): Bước duyệt này đã được duyệt trong version hiện tại. Bạn có đồng ý với bộ mã lỗi này không? | đồng ý, thêm SETTLEMENT_RUN_NOT_CALCULATED (409), đổi (3) thành SETTLEMENT_RUN_NOT_AWAITING_APPROVAL, không xóa hai mã cũ. Kiểm người lập không tự duyệt trước kiểm vai trò. |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring Data JPA (`ApprovalPolicyRepository`, `SettlementApprovalRepository`, `SettlementRunRepository`) | tool | https://docs.spring.io/spring-data/jpa/reference/ | conventions approved | Dùng sẵn của Spring Data JPA |
| Spring Web MVC (`@RestController`, `@PostMapping`) | tool | https://docs.spring.io/spring-framework/reference/web/webmvc.html | conventions approved | Dùng sẵn của Spring Boot |
| Spring Security (`@PreAuthorize`) | tool | https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html | conventions approved | Dùng sẵn cho phân quyền gọi API |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1–B5 (Trình duyệt) | `SettlementRunServiceImpl.java` (`submitRun`) | T1–T6 | Đạt (tĩnh) | Đạt (T1–T6 PASS) |
| B6–B9 (Chính sách duyệt) | `SettlementApprovalCalculator.java` (`applicablePolicies`, `isStepFullyApproved`) | U1–U8 | Đạt (tĩnh) | Đạt (U1–U8 PASS) |
| B10–B19 (Phê duyệt kỳ) | `SettlementRunServiceImpl.java` (`approveRun`), `SettlementApprovalCalculator.java` | T7–T12, T17–T19, U9–U17 | Đạt (tĩnh) | Đạt (T7–T12, T17–T19, U9–U17 PASS) |
| B20–B22 (Từ chối & lệch hash) | `SettlementRunServiceImpl.java` (`rejectRun`), `SettlementRunRejectHelper.java` | T13–T16 | Đạt (tĩnh) | Đạt (T13–T16 PASS) |
| B23–B26 (API endpoints) | `SettlementRunController.java` | T1, T10, T14, T20, T21 | Đạt (tĩnh) | Đạt (T1, T10, T14, T20, T21 PASS) |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt | Đạt |
| Logic | Đạt | Đạt |
| Ca trong TEST.md | Chưa chạy | Đạt (21/21 PASS) |
| Unit test | Chưa chạy | Đạt (17/17 PASS) |

Ghi chú: Toàn bộ 38 ca kiểm thử (21 kịch bản tích hợp và 17 kiểm thử đơn vị thuần túy) đã chạy thành công 100%. Mã nguồn và tài liệu đáp ứng đầy đủ các nguyên tắc Clean Code và Locked Business Rules.

### 6.1 Câu hỏi cần xác nhận

Không có (Q1–Q4 đã được người dùng trả lời và thống nhất tại Bước 1).

### 6.2 Phát hiện

Không có.

### 6.3 Đề xuất bổ sung

Không có.
