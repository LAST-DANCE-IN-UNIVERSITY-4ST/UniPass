Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-84
Nguồn tham chiếu: `.vibe/UNI-84/SPECS.md`, `docs/database/08-revenue-clearing.md` §4.9, §6, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-02, UP-CLR-19

# Chương 1 — Cơ sở và khảo sát quãng đường của dòng vé lượt trên sao kê

## 1.1. Khảo sát

Sao kê nhà vận hành và bảng tính toán của kỳ bù trừ liệt kê từng dòng doanh thu. Mỗi dòng cho biết số lượt, quãng đường và đơn giá để người đọc đối chiếu với số tiền. Với vé tháng, ba con số này lấy từ các dòng phân bổ theo tuyến (`tblPassAllocationLine`). Với vé lượt, mỗi dòng gom các chuyến của một nhà vận hành, một tuyến và một ngày vận hành, và số tiền là tổng cước đã thu của các chuyến đó.

Khi xem sao kê của một kỳ thử, một dòng vé lượt ghi 3.000 đồng nhưng cột quãng đường hiện 22 km. Với đơn giá buýt 3.000 đồng mở cửa cộng 450 đồng mỗi km, 22 km phải thu hơn 12.000 đồng, nên hai số không thể cùng đúng.

## 1.2. Nguyên nhân tìm được

| Chỗ | Điều xảy ra |
|---|---|
| Phía server | Dòng vé lượt không lưu quãng đường, và khi làm giàu dữ liệu để trả về, server chỉ điền quãng đường cho dòng vé tháng. Trường `totalDistanceM` của dòng vé lượt luôn rỗng. Số lượt bị gán cứng bằng 1, mã và tên tuyến cũng rỗng |
| Phía giao diện | Khi API không trả quãng đường, màn hình tự điền 22 km cho buýt và 13 km cho metro, và 16 hoặc 24 lượt khi thiếu số lượt. Đây là số bịa, không đến từ dữ liệu |
| Dữ liệu thử | Chuyến của dòng đó lên và xuống cùng một điểm dừng nên quãng đường ghi nhận là 0 m. Cước 3.000 đồng khớp công thức với 0 km |

Tài liệu thiết kế chỉ nói về quãng đường trên sao kê cho vé tháng (`08-revenue-clearing.md`, câu hỏi Q18: đọc lúc xem, không thêm cột). Tài liệu không nói gì về quãng đường của dòng vé lượt, nên đó là một câu hỏi mở và đã được người phụ trách trả lời trong `SPECS.md`.

## 1.3. Phạm vi

Task chỉ sửa cách đọc và cách hiển thị quãng đường, số lượt và tên tuyến của dòng vé lượt. Số tiền, cách gom dòng và mã băm dữ liệu đầu vào của kỳ không đổi. Không có thay đổi lược đồ cơ sở dữ liệu. Công thức tính cước thuộc module Thu và không bị đụng tới.
