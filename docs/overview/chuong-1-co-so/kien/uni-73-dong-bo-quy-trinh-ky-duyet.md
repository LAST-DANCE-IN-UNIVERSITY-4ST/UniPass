Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-73
Nguồn tham chiếu: `.vibe/UNI-73/SPECS.md`, `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md`, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-30..33

# Chương 1 — Cơ sở và khảo sát quy trình lập kỳ, xác nhận sao kê và duyệt hai cấp

## 1.1. Khảo sát

Quy trình bù trừ doanh thu liên thông gồm ba việc: chia tiền cho từng nhà vận hành (sao kê), nhà vận hành xác nhận số liệu, và cơ quan quản lý chấp thuận. Tài liệu quy trình nghiệp vụ của nhóm (`docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md`) mô tả quy trình này theo bảy bước, từ mở kỳ đến phê duyệt, dựa trên Quyết định 3316/QĐ-UBND (công thức phân bổ theo tỷ trọng chuyến đi), Quyết định 3680/QĐ-UBND (Trung tâm Quản lý và Điều hành vận hành trung tâm thanh toán bù trừ, doanh thu phân chia theo tuyến và đơn vị vận hành, giao Sở Giao thông Vận tải quản lý nhà nước hệ thống thu soát vé tự động liên thông), Luật Giao dịch điện tử, Luật Kế toán và Luật Ngân sách Nhà nước.

## 1.2. Điểm cần đồng bộ

So với phần đã làm ở UNI-64 đến UNI-68, người phụ trách đã chốt tám quyết định (mục 13.1 của tài liệu quy trình). UNI-73 đưa các quyết định đó vào đặc tả, thiết kế bảng, mã và kiểm thử:

| Quyết định | Nội dung |
|---|---|
| Cơ quan duyệt cấp 2 | Sở Giao thông Vận tải |
| Tự xác nhận | Sao kê quá 5 ngày không trả lời thì hệ thống tự xác nhận |
| Tệp đính kèm | Từ chối bắt buộc kèm ít nhất 1 tệp, xác nhận và duyệt tùy chọn; PDF, DOCX, XLSX, CSV, PNG, JPG |
| So sánh phiên bản | Màn hình so sánh số tiền giữa hai phiên bản |
| Việc chờ | Danh sách việc chờ theo vai trò, không gửi thư |
| Giữ nguyên | Không tách khoản tranh chấp, không xác nhận nhanh khi tính lại; chữ ký số tạm thời chưa làm |

### Điểm chốt sau kiểm tra vòng 1

Sau vòng kiểm tra đầu (`.vibe/UNI-73/REVIEW.md`), người phụ trách chốt thêm năm điểm (Q13 đến Q17 trong `SPECS.md`):

| Điểm | Quyết định |
|---|---|
| Mốc tính hạn | Hạn xác nhận là `CalculatedAt` của kỳ cộng 5 ngày theo lịch. Đúng 5×24 giờ là đã quá hạn (Q13) |
| Xem tệp của người duyệt | Kế toán nhà vận hành không xem được lý do và tệp của người duyệt; giữ như hiện tại (Q14) |
| Gắn tệp vào lượt duyệt | Duyệt kỳ gắn mọi tệp chờ của người duyệt đó (Q15) |
| Trả lời cùng lúc | Bên ghi trước thắng, bên sau nhận lỗi 409 `CONCURRENT_UPDATE` (Q16) |
| Tệp chờ không có quyết định | Giữ nguyên, thiết kế chưa làm (Q17) |

## 1.3. Phạm vi

Task chỉ làm phần của module Chia và Duyệt. Phân bổ doanh thu vé thời gian (công thức DTi) và dữ liệu mạng lưới thuộc hai thành viên khác và không đổi.
