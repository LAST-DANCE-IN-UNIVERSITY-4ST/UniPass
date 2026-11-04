# Review: UNI-68 — Trình duyệt và duyệt theo cấu hình

Kết luận: `KHỚP SPEC`

## 1. Câu hỏi cho người

Không có (Toàn bộ các câu hỏi nghiệp vụ quan trọng Q1–Q4 đã được người dùng làm rõ và ghi nhận tại `SPECS.md` §4 trong Bước 1).

## 2. Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa | Phân loại |
|---|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | `SettlementRunServiceImpl.java:232` | UP-CLR-22 (B22) | Ban đầu `approveRun` dùng `findForUpdate`, khi gọi `rejectDueToDataChanged` (`REQUIRES_NEW`) bị deadlock lock hàng | Đã sửa chuyển sang `findById` để không giữ lock bi quan trên giao dịch cha, cho phép giao dịch con cập nhật `REJECTED` tức thì | Mã (Đã sửa) |
| F2 | Minor | Xác nhận | `SettlementRunSummaryResponse.java:29` | B20 | DTO trả về thiếu trường `notes` dẫn đến API không thể hiện lý do từ chối | Đã bổ sung trường `String notes` vào DTO phản hồi | Mã (Đã sửa) |

Hiện tại không còn phát hiện Blocker hay Major nào chưa xử lý. Toàn bộ 38 ca kiểm thử (21 kịch bản tích hợp và 17 kiểm thử đơn vị) đều đạt kết quả PASS.

## 3. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Thông báo webhook / email khi có kỳ cần duyệt | srs-08 §4 | Bổ sung hàng đợi gửi thông báo đến các cán bộ duyệt khi kỳ chuyển `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED` | M | Sau 20/11 |
| P2 | Chức năng hủy trình duyệt (Cancel Submission) | srs-08 §4 | Cho phép người lập rút lại kỳ về `CALCULATED` khi chưa có ai phê duyệt cấp nào | S | Sau 20/11 |
| P3 | Lịch sử từ chối chi tiết qua các phiên bản | tblSettlementApproval | Hiện tại `tblSettlementApproval` đã lưu theo `RunVersion`, có thể cung cấp thêm API so sánh thay đổi giữa các phiên bản | M | Sau 20/11 |

## 4. Cập nhật docs

| Hạng mục | Tệp tài liệu cập nhật | Lý do / Nội dung |
|---|---|---|
| Tài liệu tổng quan Chương 1 | `docs/overview/chuong-1-co-so/kien/uni-68-trinh-duyet-va-duyet.md` | Bổ sung bối cảnh, mô tả bài toán và kiến trúc quy trình duyệt theo cấu hình |
| Tài liệu tổng quan Chương 2 | `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-68-trinh-duyet-va-duyet.md` | Phân tích use case, ràng buộc nghiệp vụ, sơ đồ lớp và sơ đồ tuần tự quy trình duyệt 2 cấp |
| Tài liệu tổng quan Chương 3 | `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-68-trinh-duyet-va-duyet.md` | Cập nhật chi tiết cài đặt, danh sách API, kết quả chạy 38 ca test và bảng đối chiếu đặc tả |
| Mục lục tài liệu tổng quan | `docs/overview/00-muc-luc.md` | Thêm dòng liên kết bài báo cáo chức năng UNI-68 |
| Hợp đồng giao diện API | `docs/api/chia-duyet.md` | Bổ sung 4 endpoints REST: `/submit`, `/approve`, `/reject`, `/approvals` |
| Bảng đối chiếu đặc tả | `.vibe/UNI-68/SPECS.md` §6 | Cập nhật kết luận `KHỚP SPEC` và kết quả thực tế các ca kiểm thử T1–T21, U1–U17 |

