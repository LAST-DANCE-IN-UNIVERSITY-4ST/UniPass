# 4.5. Kế hoạch phát triển trong tương lai

Mỗi mục dưới đây trả lời một giới hạn đã nêu ở Bảng 4.2 hoặc ở mục 4.3. Chúng được xếp theo thứ tự ưu tiên: trước hết là phần đã thiết kế mà chưa xây dựng và ảnh hưởng đến tiền, sau đó là mở rộng dữ liệu và công cụ.

1. **Đóng chuyến quên quẹt xuống theo thời gian.** Hiện chuyến chỉ được đóng khi khách quẹt lên chuyến mới. Cần tác vụ định kỳ đóng các chuyến đang mở quá lâu, vẫn giữ nguyên số tiền đã giữ như thiết kế.

2. **Dòng tiền mặt thu hộ trong bù trừ.** Cột tiền mặt trong kỳ bù trừ hiện luôn bằng 0. Khi có quy tắc nghiệp vụ được chốt, bổ sung dòng tiền mặt vào kỳ và sao kê của nhà vận hành.

3. **Chi trả cho nhà vận hành qua Kho bạc.** Hệ thống dừng ở bước hai cấp duyệt sao kê. Cần thiết kế và xây dựng bước chuyển tiền sau khi kỳ được duyệt.

4. **Khiếu nại và báo cáo.** Khách và nhà vận hành chưa có chức năng khiếu nại một chuyến hay một sao kê, và chưa có báo cáo tổng hợp. Cần xây dựng nối với kênh thông báo đã có.

5. **Kỳ điều chỉnh và vé miễn phí theo tháng.** Hai phần này còn để trên giấy. Cần để sửa số liệu sau khi kỳ đã khóa và để tính doanh thu của vé miễn phí.

6. **Trợ lý hội thoại tra cứu.** Đề xuất một trợ lý cho khách hỏi giá, tuyến và điểm dừng và xin gợi ý hành trình. Trợ lý chỉ gọi các chức năng có sẵn của máy chủ, không tự viết số tiền, và mọi con số lấy từ máy chủ. Nhóm cần chọn mô hình ngôn ngữ và quyết định dữ liệu có được rời khỏi máy hay không trước khi bắt đầu.

7. **Đo hiệu năng và tải.** Nhóm chưa đo thời gian đáp ứng, số người dùng đồng thời và độ sẵn sàng. Cần đo bằng công cụ chuyên dụng, ghi rõ khối lượng dữ liệu, máy chạy và ngày đo, rồi mới đưa con số vào báo cáo.

8. **Chuẩn thẻ EMV, dữ liệu địa lý PostGIS và phân vùng bảng.** Khi số chuyến đi tăng và thiết bị đọc thật được đưa vào, cần xây dựng ba phần này theo thiết kế đã có.

9. **Dự báo và báo cáo do mô hình ngôn ngữ viết.** Chỉ làm sau khi có đủ dữ liệu chuyến đi thật. Mô hình chỉ giải thích và dự báo, mọi số tiền vẫn do máy chủ tính.

10. **Hoàn thiện kiểm thử.** Gom kết quả chạy của từng chức năng thành một báo cáo kiểm thử duy nhất, bổ sung kiểm thử đầu cuối cho các màn hình chưa có, và hoàn thiện phần còn lại của nhật ký kiểm toán.
