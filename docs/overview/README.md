# Overview — bản để dán vào đồ án

Mỗi chức năng/module, sau khi hoàn thành, đều được tổ chức bám sát theo mẫu mục lục đồ án tốt nghiệp chuẩn tại [template.md](template.md). Mở file, chép nguyên mục vào chương tương ứng của báo cáo. Không chép từ `docs/database/` từng cột. Không chép từ `.vibe/`.

Mở đầu và kết luận chung của toàn đồ án nằm ở `docs/report/01-mo-dau.md` và `docs/report/06-ket-luan.md`.

## Chép vào đâu trong đồ án

| Mục trong đồ án | Lấy ở thư mục | Nội dung chi tiết theo mục lục chuẩn |
|---|---|---|
| Mở đầu | [docs/report/01-mo-dau.md](../report/01-mo-dau.md) | Bối cảnh, mục tiêu ABT, phạm vi 3 phân hệ Thu - Đo - Chia & Duyệt |
| **Chương 1. Bài toán và công nghệ** | `chuong-1-co-so/<người>/` | **1.1** Khảo sát (trong nước & quốc tế)<br>**1.2** Mô tả bài toán<br>**1.3** Tính cấp thiết<br>**1.4** Công nghệ kỹ thuật (Server, Web, CSDL) |
| **Chương 2. Phân tích và thiết kế** | `chuong-2-phan-tich-thiet-ke/<người>/` | **2.1** Yêu cầu chức năng<br>**2.2** Xác định yêu cầu (Nghiệp vụ, Hệ thống)<br>**2.3** Phân tích tĩnh & động (Use Case, Sequence, Activity)<br>**2.4** Thiết kế (Mô hình lớp thiết kế, Lược đồ CSDL) |
| **Chương 3. Cài đặt và thử nghiệm** | `chuong-3-cai-dat-kiem-thu/<người>/` | **3.1** Kiến trúc hệ thống<br>**3.2** Cài đặt Server (API, DB connection)<br>**3.3** Cài đặt Client (UI, kết nối API)<br>**3.4** Chạy thử nghiệm (Kịch bản, Test cases, Unit tests)<br>**3.5** Các giao diện kết quả (Admin, Vận hành, Hành khách, Đối soát) |
| Kết luận | [docs/report/06-ket-luan.md](../report/06-ket-luan.md) | Kết quả đạt được, hạn chế và hướng phát triển tiếp theo |

`<người>` là `tuan-anh` (Module Thu), `bao` (Module Đo), hoặc `kien` (Module Chia & Duyệt).

Dòng `Trạng thái dán: Sẵn sàng dán` nghĩa là các ca kiểm thử của chức năng đó đã chạy và khớp spec. Dòng `Chưa chạy test` hoặc `Chưa khớp spec` thì chưa đưa vào bản nộp.

Mục lục các chức năng đã viết: [00-muc-luc.md](00-muc-luc.md).

## Mẫu chuẩn (Master Template)

Xem chi tiết khung mục lục đầy đủ và các bảng biểu tại [docs/overview/template.md](template.md).
