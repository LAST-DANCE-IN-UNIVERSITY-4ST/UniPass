Đề tài đặt ra bốn mục tiêu theo dòng tiền của hệ thống (mục 1.1.2): thu tiền, đo chuyến đi, phân bổ doanh thu, chốt kỳ và duyệt. Cả bốn đã chạy được từ đầu đến cuối ở mức demo, trên dữ liệu mẫu và cổng thanh toán thử nghiệm, không dùng tiền thật. Bảng 5.1 tóm tắt kết quả theo từng mục tiêu.

Bảng 5.1. Kết quả đạt được theo mục tiêu đề tài

| Mục tiêu | Kết quả đạt được |
|---|---|
| Thu tiền | Giá vé lượt tính theo một công thức duy nhất trong máy chủ. Ví lưu bằng sổ cái chỉ ghi thêm và nạp được qua cổng thanh toán thử nghiệm. Bán được ba vé liên thông (ngày, tuần, tháng), hủy vé có hoàn tiền, gửi lại cùng một lệnh thanh toán không trừ tiền hai lần |
| Đo chuyến đi | Quản lý tuyến, điểm dừng, lịch chạy và bản đồ. Quẹt lên, quẹt xuống bằng cổng giả lập hoặc quét mã QR. Xe buýt giữ cước khi lên và hoàn phần thừa khi xuống, metro trừ một lần khi ra ga. Chuyến buýt trợ giá nằm trọn trong Vành đai 1 được miễn cước. Có xác thực căn cước, duyệt hồ sơ miễn giảm và gợi ý hành trình |
| Phân bổ doanh thu | Giá vé thời gian được chia theo tuyến và theo tháng, tổng các phần bằng đúng giá vé đã bán |
| Chốt kỳ và duyệt | Đăng nhập bằng mật khẩu và mã OTP, phân quyền theo vai trò. Mỗi tháng có một kỳ bù trừ, sao kê theo từng nhà vận hành, hai cấp duyệt và người lập kỳ không tự duyệt. Có thông báo trong ứng dụng và qua email |

Các giá trị bắt buộc dùng để kiểm chứng là 8.595 đồng (metro 2A, ga 1 đến ga 2), 18.625 đồng (ga 1 đến ga 12), 4.000 đồng (buýt tiền mặt 1 km) và phép chia 216.585 cộng 83.415 bằng 300.000 đồng. Kết quả chạy từng ca kiểm thử được ghi ở mục 4.4.

Một số phần mới dừng ở mức thiết kế, chưa có mã: dòng tiền mặt thu hộ trong bù trừ, trợ lý hội thoại, chuẩn thẻ EMV, dữ liệu địa lý PostGIS, phân vùng bảng, chi trả qua Kho bạc, khiếu nại, báo cáo và dự báo. Chuyến quên quẹt xuống mới được đóng khi khách quẹt lên chuyến mới, chưa có tác vụ đóng theo thời gian. Mục 5.4 đề xuất hướng xử lý các phần này.
