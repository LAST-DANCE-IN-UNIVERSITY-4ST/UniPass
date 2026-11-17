Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-68
Nguồn tham chiếu: Bảng đối chiếu đặc tả của chức năng, mục 6 [.vibe/UNI-68/SPECS.md]; Hồ sơ kiểm thử [.vibe/UNI-68/TEST.md]; Tài liệu API nhóm Chia và Duyệt [docs/api/chia-duyet.md]

# Chương 3 — Cài đặt và thử nghiệm: trình duyệt và phê duyệt kỳ quyết toán

## 3.1. Cách triển khai

Giao diện. Chức năng chưa có màn hình web. Phần việc dừng ở máy chủ và tài liệu giao tiếp, để màn hình tích hợp sau [2].

Máy chủ. Máy chủ làm bốn việc: trình duyệt, duyệt, từ chối và tra cứu lịch sử. Mỗi việc áp dụng các quy tắc ở mục 2.2 theo đúng thứ tự: kiểm tra người lập không tự duyệt trước, rồi trạng thái kỳ, rồi mã băm, rồi người duyệt chưa quyết định, rồi khớp vai trò và tổ chức [1][2]. Hàm xác định người phải duyệt và hàm kiểm tra một cấp đã đủ lượt duyệt là các hàm thuần, không phụ thuộc khung phần mềm hay cơ sở dữ liệu, nên kiểm thử đơn vị được riêng [1]. Việc chuyển kỳ sang từ chối khi mã băm lệch chạy trong một giao dịch riêng, commit ngay, để lỗi trả về không làm mất nó [2].

Cơ sở dữ liệu. Chức năng dùng cấu hình bước duyệt, nhật ký duyệt, kỳ quyết toán và sao kê đã có sẵn, không thêm bảng mới [2]. Cơ sở dữ liệu giữ các ràng buộc: mỗi dòng cấu hình có một lượt duyệt trên một phiên bản, cấp của lượt duyệt khớp cấp của dòng cấu hình, và lượt duyệt chỉ thêm, không sửa [3].

## 3.2. Giao diện và giao tiếp

Chức năng cung cấp bốn lời gọi. Mọi lời gọi cần đăng nhập. Bảng 3.1 nêu mục đích và người được gọi.

Bảng 3.1. Các lời gọi của chức năng trình duyệt và phê duyệt

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Trình kỳ lên duyệt khi mọi sao kê đã xác nhận và mã băm khớp | `POST /settlement-runs/{id}/submit` | Người lập kỳ, có quyền SETTLEMENT:RUN [2] |
| Duyệt kỳ ở cấp hiện tại, ghi chú tùy chọn | `POST /settlement-runs/{id}/approve` | Người có quyền SETTLEMENT:APPROVE, đúng vai trò và tổ chức của cấp [2] |
| Từ chối kỳ, lý do bắt buộc, tối đa 500 ký tự | `POST /settlement-runs/{id}/reject` | Người có quyền SETTLEMENT:APPROVE, đúng vai trò và tổ chức của cấp [2] |
| Xem lịch sử các lượt duyệt và từ chối của kỳ | `GET /settlement-runs/{id}/approvals` | Người có quyền SETTLEMENT:RUN hoặc SETTLEMENT:APPROVE; kế toán nhà vận hành bị từ chối [2] |

Các mã lỗi nghiệp vụ trả về nằm ở mục 3.6.

## 3.3. Kiểm thử

Kiểm thử gồm 21 ca kịch bản chạy trên máy chủ thật với PostgreSQL 16 trong Docker Compose, và 17 ca kiểm thử đơn vị cho hàm thuần. Lần chạy được ghi lại ngày 01/11/2026, kết quả 38 ca đạt trên 38 ca, không ca thất bại, không ca bỏ qua, thời gian chạy 1 phút 32 giây [3][4]. Giá trị mong đợi của mọi ca lấy từ hành vi đã duyệt trong bảng hành vi (ký hiệu B1 đến B26) [2].

Bảng 3.2. Ca kịch bản của trình duyệt và phê duyệt kỳ quyết toán

| Ca | Tình huống | Kết quả mong đợi | Nguồn | Kết quả quan sát | Kết luận |
|---|---|---|---|---|---|
| T1 | Người lập trình kỳ khi mọi sao kê đã xác nhận và mã băm khớp | HTTP 200, kỳ sang chờ duyệt, ghi nhật ký | [2] B1 đến B5 | HTTP 200, kỳ ở chờ duyệt | Đạt |
| T2 | Trình kỳ khi còn một sao kê ở trạng thái nháp | HTTP 409, từ chối | [2] B3 | HTTP 409 | Đạt |
| T3 | Trình kỳ khi có một sao kê đang tranh chấp | HTTP 409, từ chối | [2] B3 | HTTP 409 | Đạt |
| T4 | Một cán bộ khác có quyền chạy kỳ gọi trình | HTTP 403, từ chối | [2] B1 | HTTP 403 | Đạt |
| T5 | Trình kỳ đang ở trạng thái nháp | HTTP 409, từ chối | [2] B2 | HTTP 409 | Đạt |
| T6 | Trình kỳ khi dữ liệu phân bổ đã bị sửa, mã băm lệch | HTTP 409, kỳ ở lại trạng thái đã tính | [2] B4 | HTTP 409, kỳ ở lại đã tính | Đạt |
| T7 | Người lập kỳ tự bấm duyệt | HTTP 422, từ chối | [2] B11 | HTTP 422 | Đạt |
| T8 | Cán bộ chỉ có quyền xem tài chính gọi duyệt | HTTP 403, từ chối | [2] B10 | HTTP 403 | Đạt |
| T9 | Cán bộ Sở Giao thông Vận tải duyệt khi kỳ ở chờ duyệt (cấp 1) | HTTP 403, từ chối | [2] B13 | HTTP 403 | Đạt |
| T10 | Cán bộ Trung tâm duyệt cấp 1 | HTTP 200, ghi lượt duyệt, kỳ sang đã duyệt cấp 1 | [2] B16, B17 | HTTP 200, kỳ ở đã duyệt cấp 1 | Đạt |
| T11 | Cán bộ Trung tâm duyệt thêm một lần nữa | HTTP 409, từ chối | [2] B14, B15 | HTTP 409 | Đạt |
| T12 | Cán bộ Trung tâm duyệt khi kỳ ở đã duyệt cấp 1 (cấp 2) | HTTP 403, từ chối | [2] B13 | HTTP 403 | Đạt |
| T13 | Từ chối với lý do để trống | HTTP 400, từ chối | [2] B20 | HTTP 400 | Đạt |
| T14 | Cán bộ Trung tâm từ chối cấp 1 kèm lý do | HTTP 200, kỳ sang từ chối, ghi chú lưu lý do | [2] B20, B21 | HTTP 200, kỳ từ chối, ghi chú đã cập nhật | Đạt |
| T15 | Người lập tính lại kỳ đã bị từ chối | HTTP 200, phiên bản bằng 2, kỳ về đã tính, sao kê mới ở nháp | [2] B21 | HTTP 200, phiên bản 2 ở đã tính | Đạt |
| T16 | Dữ liệu đầu vào đổi khi kỳ chờ duyệt, cán bộ bấm duyệt | HTTP 409, kỳ tự sang từ chối, ghi chú "dữ liệu đầu vào đã đổi", không ghi lượt duyệt | [2] B22 | HTTP 409, kỳ tự từ chối, ghi chú đúng | Đạt |
| T17 | Kỳ không trợ giá, cấp 1 duyệt rồi Sở Giao thông Vận tải duyệt cấp 2 | HTTP 200, kỳ sang đã duyệt, mọi sao kê sang trạng thái chốt | [2] B18, B19 | HTTP 200, kỳ đã duyệt, sao kê đã chốt | Đạt |
| T18 | Duyệt tiếp khi kỳ đã được duyệt | HTTP 409, từ chối | [2] B12 | HTTP 409 | Đạt |
| T19 | Cùng một người duyệt cấp 1 rồi duyệt cấp 2 | HTTP 409, từ chối | [2] B13 | HTTP 409 | Đạt |
| T20 | Cán bộ có quyền chạy kỳ hoặc duyệt xem lịch sử | HTTP 200, trả danh sách lịch sử | [2] B26 | HTTP 200, đủ bản ghi | Đạt |
| T21 | Kế toán nhà vận hành xem lịch sử | HTTP 403, từ chối | [2] B26 | HTTP 403 | Đạt |

Bảng 3.3. Ca kiểm thử đơn vị của hàm xác định người phải duyệt [3]

| Ca | Tình huống | Kết quả mong đợi | Nguồn | Kết quả quan sát | Kết luận |
|---|---|---|---|---|---|
| U1 | Ba dòng cấu hình, trợ giá bằng 0 | Chỉ hai dòng luôn áp dụng, không có Sở Tài chính | [2] B6 | Hai dòng, không có Sở Tài chính | Đạt |
| U2 | Ba dòng cấu hình, trợ giá 100.000 đồng | Cả ba dòng | [2] B6 | Ba dòng, có Sở Tài chính | Đạt |
| U3 | Kỳ có trợ giá, chỉ Sở Giao thông Vận tải duyệt cấp 2 | Cấp 2 chưa đủ | [2] B8 | Chưa đủ | Đạt |
| U4 | Kỳ có trợ giá, Sở Giao thông Vận tải duyệt trước, Sở Tài chính sau | Cấp 2 đủ | [2] B8 | Đủ | Đạt |
| U5 | Kỳ có trợ giá, Sở Tài chính duyệt trước, Sở Giao thông Vận tải sau | Cấp 2 đủ | [2] B8 | Đủ | Đạt |
| U6 | Kỳ không trợ giá, Sở Giao thông Vận tải duyệt cấp 2 | Cấp 2 đủ | [2] B9 | Đủ | Đạt |
| U7 | Cấp 1 đã có lượt duyệt của Trung tâm | Cấp 1 đủ | [2] B7, B17 | Đủ | Đạt |
| U8 | Cấp 1 chưa ai duyệt | Cấp 1 chưa đủ | [2] B7, B17 | Chưa đủ | Đạt |
| U9 | Cán bộ Trung tâm khớp dòng cấp 1 | Khớp dòng cấp 1 | [2] B13 | Khớp dòng cấp 1 | Đạt |
| U10 | Cán bộ Sở Giao thông Vận tải khớp dòng cấp 1 | Không khớp | [2] B13 | Không khớp | Đạt |
| U11 | Cán bộ Sở Tài chính duyệt cấp 2 khi kỳ không trợ giá | Không khớp | [2] B13 | Không khớp | Đạt |
| U12 | Cán bộ Sở Tài chính duyệt cấp 2 khi kỳ có trợ giá | Khớp dòng của Sở Tài chính | [2] B13 | Khớp | Đạt |
| U13 | Đúng vai trò nhưng sai loại tổ chức | Không khớp | [2] B13 | Không khớp | Đạt |
| U14 | Tài khoản có hai vai trò, trong đó có vai trò duyệt cấp 1 | Khớp dòng cấp 1 | [2] B13 | Khớp dòng cấp 1 | Đạt |
| U15 | Kỳ ở chờ duyệt | Cấp cần duyệt là 1 | [2] B12 | 1 | Đạt |
| U16 | Kỳ ở đã duyệt cấp 1 | Cấp cần duyệt là 2 | [2] B12 | 2 | Đạt |
| U17 | Kỳ ở đã tính hoặc đã duyệt | Báo lỗi xung đột | [2] B12 | Lỗi xung đột | Đạt |

Tổng kết: 38 ca đạt, 0 ca không đạt, 0 ca chưa chạy [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 đạt: sáu ca trình duyệt (T1 đến T6) đạt [2][3]. Mục tiêu 2 đạt: các ca duyệt hai cấp và hàm xác định người phải duyệt (T10, T17, U1 đến U8) đạt, gồm cả kỳ có trợ giá ở mức hàm [2][3]. Mục tiêu 3 đạt: các ca T7, T8, T9, T11, T12, T19 và U9 đến U17 đạt [2][3]. Mục tiêu 4 đạt: các ca T13, T14, T15 đạt [2][3]. Mục tiêu 5 đạt: ca T16 đạt [2][3]. Mục tiêu 6 đạt: ca T20 và T21 đạt [2][3]. Kết luận đối chiếu của chức năng là khớp đặc tả [2].

## 3.5. Giới hạn

Chức năng chưa có màn hình web [1]. Chi trả qua ngân hàng, kỳ điều chỉnh và trợ giá thực từ ngân sách nằm ngoài chức năng [2]. Lần chạy ngày 01/11/2026 diễn ra trước thay đổi đặc tả ngày 04/11/2026 về tệp đính kèm bắt buộc khi từ chối [5]. Các ca kiểm thử T13 và T14 chỉ kiểm lý do, không kiểm tệp đính kèm [3][5].

## 3.6. Tham chiếu mã nguồn

Bảng 3.4. Khái niệm và tên trong mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Nơi nhận bốn lời gọi | SettlementRunController | server/src/main/java/vn/unipass/controller/SettlementRunController.java |
| Quy trình trình duyệt, duyệt, từ chối, tra cứu | SettlementRunServiceImpl (submitRun, approveRun, rejectRun, listApprovals) | server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java |
| Hàm thuần xác định người phải duyệt | SettlementApprovalCalculator (applicablePolicies, policiesForStep, requiredStepForStatus, matchPolicy, isStepFullyApproved) | server/src/main/java/vn/unipass/service/calculator/SettlementApprovalCalculator.java |
| Giao dịch riêng chuyển kỳ sang từ chối | SettlementRunRejectHelper (rejectDueToDataChanged, REQUIRES_NEW) | server/src/main/java/vn/unipass/service/impl/SettlementRunRejectHelper.java |
| Yêu cầu duyệt và từ chối | ApproveSettlementRunRequest, RejectSettlementRunRequest | server/src/main/java/vn/unipass/dto/request/clearing/ |
| Phản hồi một lượt duyệt | SettlementApprovalResponse | server/src/main/java/vn/unipass/dto/response/clearing/SettlementApprovalResponse.java |
| Truy xuất lượt duyệt và cấu hình | SettlementApprovalRepository, ApprovalPolicyRepository | server/src/main/java/vn/unipass/repository/ |
| Cấu hình bước duyệt, nhật ký duyệt, kỳ, sao kê | tblApprovalPolicy, tblSettlementApproval, tblSettlementRun, tblOperatorStatement | server/src/main/resources/db/migration/V20__clearing_approval.sql |
| Mã băm dữ liệu đầu vào | InputDataHash | cột của tblSettlementRun |
| Trạng thái kỳ | CALCULATED, PENDING_APPROVAL, LEVEL_1_APPROVED, APPROVED, REJECTED | cột Status của tblSettlementRun |
| Lỗi: sao kê chưa xác nhận | SETTLEMENT_STATEMENTS_NOT_CONFIRMED (409) | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Lỗi: dữ liệu đầu vào đã đổi | SETTLEMENT_INPUT_DATA_CHANGED (409) | như trên |
| Lỗi: không phải người lập kỳ | SETTLEMENT_RUN_NOT_MAKER (403) | như trên |
| Lỗi: kỳ chưa ở trạng thái đã tính | SETTLEMENT_RUN_NOT_CALCULATED (409) | như trên |
| Lỗi: kỳ không chờ duyệt | SETTLEMENT_RUN_NOT_AWAITING_APPROVAL (409) | như trên |
| Lỗi: người lập tự duyệt | MAKER_CANNOT_APPROVE (422) | như trên |
| Lỗi: người duyệt đã quyết định | APPROVER_ALREADY_DECIDED (409) | như trên |
| Lỗi: dòng cấu hình đã duyệt | POLICY_ALREADY_APPROVED (409) | như trên |
| Lỗi: không khớp vai trò hoặc tổ chức | APPROVAL_POLICY_NOT_MATCHED (403) | như trên |
| Lỗi: từ chối thiếu lý do | APPROVAL_REJECT_REASON_REQUIRED (400) | như trên |
| Ca kịch bản | SettlementApprovalScenarioTest | server/src/test/java/vn/unipass/clearing/SettlementApprovalScenarioTest.java |
| Ca kiểm thử đơn vị | SettlementApprovalCalculatorTest | server/src/test/java/vn/unipass/service/calculator/SettlementApprovalCalculatorTest.java |

**Kết đoạn.** Chương này nêu cách triển khai ở máy chủ và cơ sở dữ liệu, bốn lời gọi, 38 ca kiểm thử đạt, đối chiếu sáu mục tiêu, các giới hạn và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Nhật ký kế hoạch triển khai của chức năng trình duyệt và duyệt, phần kiến trúc và phạm vi. (.vibe/UNI-68/PLAN.md)

[2] Bảng hành vi B1 đến B26, phạm vi và bảng đối chiếu đặc tả của chức năng trình duyệt và duyệt, phê duyệt ngày 01/11/2026, mục 1, 2, 3 và 6. (.vibe/UNI-68/SPECS.md)

[3] Hồ sơ kiểm thử của chức năng, ca T1 đến T21 và U1 đến U17, phần kết quả chạy. (.vibe/UNI-68/TEST.md)

[4] Biên bản bàn giao của chức năng, thời gian chạy kiểm thử 1 phút 32 giây. (.vibe/UNI-68/DELIVERY.md)

[5] Đặc tả yêu cầu phần mềm "Chia doanh thu và duyệt" (UP-SRS-08), yêu cầu UP-CLR-22, phiên bản 0.4 ngày 04/11/2026. (docs/specs/kien/srs-08-bu-tru.md)
