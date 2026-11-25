Mỗi hướng dưới đây trả lời một giới hạn nêu ở mục 5.1, xếp theo thứ tự ưu tiên: phần liên quan đến tiền trước, mở rộng sau.

1. **Đóng chuyến quên quẹt xuống theo thời gian.** Thêm tác vụ định kỳ đóng chuyến đang mở quá lâu, vẫn giữ nguyên số tiền đã giữ.
2. **Dòng tiền mặt thu hộ trong bù trừ.** Cột tiền mặt hiện luôn bằng 0. Bổ sung dòng tiền mặt vào kỳ và sao kê khi có quy tắc nghiệp vụ được chốt.
3. **Chi trả cho nhà vận hành qua Kho bạc.** Hệ thống dừng ở hai cấp duyệt. Cần thiết kế và xây dựng bước chuyển tiền sau khi kỳ được duyệt.
4. **Khiếu nại và báo cáo.** Cho khách và nhà vận hành khiếu nại một chuyến hoặc một sao kê, và xem báo cáo tổng hợp, nối với kênh thông báo đã có.
5. **Trợ lý hội thoại tra cứu giá, tuyến và điểm dừng.** Trợ lý chỉ gọi các chức năng có sẵn của máy chủ và không tự viết số tiền. Trước khi làm cần chọn mô hình ngôn ngữ và quyết định dữ liệu có được rời khỏi máy hay không.
6. **Đo hiệu năng và tải.** Chưa có số đo thời gian đáp ứng, số người dùng đồng thời hay độ sẵn sàng. Cần đo bằng công cụ chuyên dụng, ghi rõ dữ liệu, máy chạy và ngày đo.
7. **Mở rộng kỹ thuật và phân tích.** Chuẩn thẻ EMV, dữ liệu địa lý PostGIS và phân vùng bảng khi có thiết bị đọc thật và số chuyến tăng. Dự báo và báo cáo do mô hình ngôn ngữ viết chỉ làm khi có đủ dữ liệu chuyến đi thật, mọi số tiền vẫn do máy chủ tính.
