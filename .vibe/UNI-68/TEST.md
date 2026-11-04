# Test: UNI-68 — Trình duyệt và duyệt theo cấu hình

Trạng thái: `VERIFIED`

## 1. Scenario test cases (`SettlementApprovalScenarioTest.java`)

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | B1, B2, B3, B4, B5 | function | `POST /settlement-runs/{id}/submit` khi kỳ CALCULATED, mọi sao kê đã CONFIRMED, hash khớp | 200 OK, kỳ chuyển sang `PENDING_APPROVAL`, cập nhật audit | PASS |
| T2 | B3 | function | `POST /settlement-runs/{id}/submit` khi còn sao kê ở trạng thái DRAFT | Bị từ chối HTTP 409 Conflict (`SETTLEMENT_STATEMENTS_NOT_CONFIRMED`) | PASS |
| T3 | B3 | function | `POST /settlement-runs/{id}/submit` khi có sao kê ở trạng thái DISPUTED | Bị từ chối HTTP 409 Conflict (`SETTLEMENT_STATEMENTS_NOT_CONFIRMED`) | PASS |
| T4 | B1 | function | `POST /settlement-runs/{id}/submit` gọi bởi user khác (không phải người tạo kỳ) | Bị từ chối HTTP 403 Forbidden (`SETTLEMENT_RUN_NOT_MAKER`) | PASS |
| T5 | B2 | function | `POST /settlement-runs/{id}/submit` khi kỳ không ở CALCULATED (ví dụ đang DRAFT hoặc PENDING_APPROVAL) | Bị từ chối HTTP 409 Conflict (`SETTLEMENT_RUN_NOT_CALCULATED`) | PASS |
| T6 | B4 | function | `POST /settlement-runs/{id}/submit` khi hash đầu vào bị lệch | Bị từ chối HTTP 409 Conflict (`SETTLEMENT_INPUT_DATA_CHANGED`), kỳ ở lại `CALCULATED` | PASS |
| T7 | B11 | function | Người lập kỳ gọi `POST /settlement-runs/{id}/approve` | Bị từ chối HTTP 422 Unprocessable Entity (`MAKER_CANNOT_APPROVE`) | PASS |
| T8 | B10 | function | Cán bộ không có quyền `SETTLEMENT:APPROVE` (như `FINANCE_VIEWER` hoặc khách) gọi duyệt | Bị từ chối HTTP 403 Forbidden (`UNAUTHORIZED`) | PASS |
| T9 | B13 | function | Cán bộ SXD (`REGULATOR_APPROVER`) duyệt cấp 1 khi kỳ đang `PENDING_APPROVAL` | Bị từ chối HTTP 403 Forbidden (`APPROVAL_POLICY_NOT_MATCHED`) | PASS |
| T10 | B16, B17 | function | Cán bộ FMC (`CLEARING_APPROVER`) duyệt cấp 1 khi kỳ đang `PENDING_APPROVAL` | 200 OK, ghi bản ghi duyệt, kỳ chuyển sang `LEVEL_1_APPROVED` | PASS |
| T11 | B14, B15 | function | Cán bộ FMC gọi duyệt cấp 1 lần nữa sau khi đã duyệt | Bị từ chối HTTP 409 Conflict (`APPROVER_ALREADY_DECIDED`) | PASS |
| T12 | B13 | function | Cán bộ FMC (`CLEARING_APPROVER`) gọi duyệt cấp 2 khi kỳ đang `LEVEL_1_APPROVED` | Bị từ chối HTTP 403 Forbidden (`APPROVAL_POLICY_NOT_MATCHED`) | PASS |
| T13 | B20 | function | Người duyệt gọi `POST .../reject` với lý do rỗng | Bị từ chối HTTP 400 Bad Request (`APPROVAL_REJECT_REASON_REQUIRED`) | PASS |
| T14 | B20, B21 | function | Cán bộ FMC từ chối cấp 1 kèm lý do "Cần rà soát lại số liệu Transerco" | 200 OK, lưu bản ghi `REJECTED`, kỳ chuyển sang `REJECTED`, `Notes` lưu lý do | PASS |
| T15 | B21 | function | Người lập tính lại kỳ sau khi bị từ chối (`POST .../recalculations`) | 200 OK, `RunVersion` tăng lên 2, sao kê V2 ở DRAFT, tính lại thành công | PASS |
| T16 | B22 | function | Kỳ đang `PENDING_APPROVAL`, dữ liệu đầu vào bị đổi (lệch hash), cấp 1 bấm duyệt | Bị từ chối HTTP 409 Conflict (`SETTLEMENT_INPUT_DATA_CHANGED`), kỳ tự động chuyển sang `REJECTED`, `Notes` lưu "dữ liệu đầu vào đã đổi", không ghi bản ghi duyệt | PASS |
| T17 | B18, B19 | function | Kỳ không có trợ giá: Cấp 1 FMC duyệt xong (`LEVEL_1_APPROVED`), sau đó SXD (`REGULATOR_APPROVER`) duyệt cấp 2 | 200 OK, kỳ chuyển sang `APPROVED`, toàn bộ sao kê của version chuyển sang `FINAL` | PASS |
| T18 | B12 | function | Kỳ đã `APPROVED`, người duyệt bấm duyệt tiếp | Bị từ chối HTTP 409 Conflict (`SETTLEMENT_RUN_NOT_AWAITING_APPROVAL`) | PASS |
| T19 | B13 | function | Cùng một người duyệt cấp 1 rồi duyệt tiếp cấp 2 | Bị từ chối HTTP 409 Conflict (`APPROVER_ALREADY_DECIDED`) | PASS |
| T20 | B26 | function | `GET /settlement-runs/{id}/approvals` với session cán bộ có quyền `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | 200 OK, trả về danh sách lịch sử phê duyệt của kỳ | PASS |
| T21 | B26 | function | Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`) gọi `GET .../approvals` | Bị từ chối HTTP 403 Forbidden (`UNAUTHORIZED`) | PASS |

## 2. Unit behaviors (`SettlementApprovalCalculatorTest.java`)

| Id | Spec section | Given | When | Then | Oracle | Catches | Result |
|---|---|---|---|---|---|---|---|
| U1 | B6 | Danh sách 3 policy, kỳ không có trợ giá (`TotalSubsidyVnd = 0`) | `applicablePolicies` | Chỉ trả về 2 policy có `AppliesWhen = ALWAYS` | Kích thước 2, không có STC | Áp dụng nhầm policy trợ giá khi không có trợ giá | PASS |
| U2 | B6 | Danh sách 3 policy, kỳ có trợ giá (`TotalSubsidyVnd = 100.000`) | `applicablePolicies` | Trả về đủ cả 3 policy | Kích thước 3, có STC | Bỏ sót policy trợ giá của Sở Tài chính | PASS |
| U3 | B8 | Kỳ có trợ giá (`TotalSubsidyVnd > 0`), chỉ có SXD duyệt cấp 2 | `isStepFullyApproved(2, ...)` | Trả về `false` | Bằng `false` | Phê duyệt kỳ khi còn thiếu Sở Tài chính duyệt | PASS |
| U4 | B8 | Kỳ có trợ giá, cả SXD và STC đều duyệt cấp 2 (SXD trước, STC sau) | `isStepFullyApproved(2, ...)` | Trả về `true` | Bằng `true` | Chặn nhầm kỳ có trợ giá đã đủ 2 Sở duyệt | PASS |
| U5 | B8 | Kỳ có trợ giá, cả STC và SXD đều duyệt cấp 2 (STC trước, SXD sau) | `isStepFullyApproved(2, ...)` | Trả về `true` | Bằng `true` | Phụ thuộc sai thứ tự duyệt giữa 2 Sở ở cấp 2 | PASS |
| U6 | B9 | Kỳ không có trợ giá, SXD duyệt cấp 2 | `isStepFullyApproved(2, ...)` | Trả về `true` | Bằng `true` | Bắt buộc Sở Tài chính duyệt khi không có trợ giá | PASS |
| U7 | B7, B17 | Cấp 1, FMC đã duyệt | `isStepFullyApproved(1, ...)` | Trả về `true` | Bằng `true` | Không chuyển LEVEL_1_APPROVED khi cấp 1 đã duyệt | PASS |
| U8 | B7, B17 | Cấp 1, chưa có ai duyệt | `isStepFullyApproved(1, ...)` | Trả về `false` | Bằng `false` | Cho phép chuyển LEVEL_1_APPROVED khi chưa ai duyệt | PASS |
| U9 | B13 | Step 1, người dùng có vai trò `CLEARING_APPROVER`, tổ chức `CLEARING_CENTER` | `matchPolicy` | Trả về đúng policy cấp 1 | Match policy Step 1 | Từ chối nhầm cán bộ hợp lệ ở bước 1 | PASS |
| U10 | B13 | Step 1, người dùng có vai trò `REGULATOR_APPROVER`, tổ chức `REGULATOR` | `matchPolicy` | Trả về `Optional.empty()` | Rỗng | Cho phép cán bộ cấp 2 duyệt bước 1 | PASS |
| U11 | B13 | Step 2, người dùng có vai trò `FINANCE_APPROVER`, tổ chức `FINANCE_AUTHORITY` khi kỳ không có trợ giá | `matchPolicy` | Trả về `Optional.empty()` | Rỗng | Cho phép Sở Tài chính duyệt kỳ không có trợ giá | PASS |
| U12 | B13 | Step 2, người dùng có vai trò `FINANCE_APPROVER`, tổ chức `FINANCE_AUTHORITY` khi kỳ có trợ giá | `matchPolicy` | Trả về đúng policy Step 2 | Match policy STC | Từ chối Sở Tài chính duyệt kỳ có trợ giá | PASS |
| U13 | B13 | Người dùng có vai trò `CLEARING_APPROVER` nhưng loại tổ chức không phải `CLEARING_CENTER` | `matchPolicy` | Trả về `Optional.empty()` | Rỗng | Bỏ qua kiểm tra loại tổ chức của người duyệt | PASS |
| U14 | B13 | Người dùng có nhiều vai trò (`SUPPORT_AGENT`, `CLEARING_APPROVER`), tổ chức `CLEARING_CENTER` | `matchPolicy` | Match đúng policy cấp 1 | Match policy Step 1 | Lỗi khi người dùng có nhiều hơn 1 vai trò | PASS |
| U15 | B12 | Trạng thái kỳ là `PENDING_APPROVAL` | `requiredStepForStatus` | Trả về `1` | Giá trị 1 | Sai cấp duyệt tương ứng của trạng thái | PASS |
| U16 | B12 | Trạng thái kỳ là `LEVEL_1_APPROVED` | `requiredStepForStatus` | Trả về `2` | Giá trị 2 | Sai cấp duyệt tương ứng của trạng thái | PASS |
| U17 | B12 | Trạng thái kỳ là `CALCULATED` hoặc `APPROVED` | `requiredStepForStatus` | Ném `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` | Ngoại lệ 409 | Cho phép duyệt kỳ không ở trạng thái chờ duyệt | PASS |

## 3. Kết quả chạy kiểm thử

- Lệnh chạy: `mvnw test "-Dtest=SettlementApprovalCalculatorTest,SettlementApprovalScenarioTest"`
- Tổng số ca kiểm thử: 38 (21 scenario test cases + 17 unit test cases).
- Số ca thành công: 38/38 (100%).
- Số ca thất bại: 0.
- Lỗi phát sinh: 0.
- Bỏ qua: 0.
- Kết luận: Toàn bộ các yêu cầu nghiệp vụ UP-CLR-06, 07, 15, 16, 22, 26, 27, 28 và UP-IAM-04, 10 đều đạt kết quả PASS.
