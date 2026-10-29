Phân hệ Thu (Collect) lo phần tiền vào của hệ thống: tính giá, giữ ví, bán vé và cấp thẻ. Danh sách dưới đây gom các use case của phân hệ này theo từng tác nhân. Mã UC-THU chỉ dùng trong báo cáo để các mục sau gọi lại. Cột trạng thái ghi theo tình hình đến ngày 28/10/2026.

Bảng 2.1. Danh sách use case của phân hệ Thu

| Mã | Use case | Tác nhân | Yêu cầu SRS | Trạng thái |
|---|---|---|---|---|
| UC-THU-01 | Tính giá vé lượt | Hệ thống chuyến đi (Đo) | UP-FARE-01 đến 04 | Đã xây dựng |
| UC-THU-02 | Tra giá vé thời gian theo đối tượng | Phần bán vé | UP-FARE-05, UP-SALE-03 | Đã xây dựng |
| UC-THU-03 | Nhập dòng giá có ngày hiệu lực | Cán bộ giá | UP-FARE-06, 07 | Chỉ có dữ liệu giá nạp sẵn |
| UC-THU-04 | Nạp ví | Hành khách | UP-WAL-01 | Đã xây dựng |
| UC-THU-05 | Xem số dư | Hành khách | UP-WAL-01, 08 | Đã xây dựng |
| UC-THU-06 | Kích hoạt, đổi loại và khóa thẻ | Hành khách | UP-WAL-02 đến 04 | Đã xây dựng |
| UC-THU-07 | Lấy mã QR thẻ ảo, đổi mỗi 30 giây | Hành khách | UP-WAL-02 | Đã xây dựng |
| UC-THU-08 | Tra tài khoản và thẻ từ mã QR | Hệ thống chuyến đi (Đo) | UP-WAL-02 | Đã xây dựng |
| UC-THU-09 | Giữ cước khi lên buýt điện tử | Hệ thống chuyến đi (Đo) | UP-WAL-05 | Đã xây dựng |
| UC-THU-10 | Hoàn phần thừa khi xuống buýt | Hệ thống chuyến đi (Đo) | UP-WAL-06 | Đã xây dựng |
| UC-THU-11 | Trừ cước metro một lần | Hệ thống chuyến đi (Đo) | UP-WAL-07 | Đã xây dựng |
| UC-THU-12 | Mua vé và thanh toán | Hành khách | UP-SALE-01 đến 03, 05 | Đã thiết kế, chưa xây dựng |
| UC-THU-13 | Xin cấp thẻ vật lý | Hành khách | UP-SALE-06, 07 | Đã thiết kế, chưa xây dựng |
| UC-THU-14 | Kích hoạt vé tháng ở lần quẹt đầu | Hệ thống chuyến đi (Đo) | UP-SALE-09 | Đã thiết kế, chưa xây dựng |
| UC-THU-15 | Xem gợi ý gói vé | Hành khách | UP-AI-02 | Đã thiết kế, chưa xây dựng |
| UC-THU-16 | Phân bổ giá vé thời gian theo tuyến và theo tháng | Hệ thống bù trừ (Chia và Duyệt) | UP-CLR-03 đến 05, 09 đến 11 | Đã thiết kế, chưa xây dựng |
| UC-THU-17 | Bán vé lượt tại quầy | Nhân viên quầy | UP-SALE-04, 08 | Chưa chốt có làm hay không (câu hỏi Q11) |

Mười use case (UC-THU-01, 02 và 04 đến 11) đã chạy được và có kiểm thử. Các use case về bán vé, thẻ vật lý, gợi ý vé và phân bổ đã có thiết kế bảng và yêu cầu, chưa có mã. UC-THU-03 chỉ có dữ liệu giá nạp sẵn, vì ba màn hình của phân hệ không gồm màn hình nhập giá. UC-THU-17 phụ thuộc câu hỏi Q11: tài liệu phạm vi hiện ghi không bán vé lượt, trong khi hai yêu cầu UP-SALE-04 và 08 lại cần nó.
