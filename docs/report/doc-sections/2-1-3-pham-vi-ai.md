Phần AI của UniPass gồm ba tính năng ở ba mức kỹ thuật khác nhau. Gợi ý gói vé dùng một quy tắc tính toán cố định, kèm một mô hình học máy có huấn luyện. Gợi ý hành trình dùng một thuật toán tìm đường trên đồ thị, kèm một hàm xếp hạng có trọng số. Cảnh báo gian lận chỉ là một quy tắc, chưa cần mô hình học máy (đặc tả Một cảnh báo gian lận UP-SRS-10B, mục 1.2). Bảng dưới đây tóm tắt kỹ thuật và mức độ xây dựng của từng tính năng.

Bảng 2.1. Các tính năng AI của UniPass và mức độ xây dựng

| Tính năng | Kỹ thuật | Đã xây dựng | Đã thiết kế, chưa xây dựng |
|---|---|---|---|
| Gợi ý gói vé rẻ hơn | Quy tắc so sánh chi phí vé lượt với giá gói; hồi quy logistic ước lượng xác suất hành khách nhận gợi ý | Tính chi phí vé lượt trong 30 ngày, chọn gói rẻ hơn, ghi gợi ý, dịch vụ Python huấn luyện và phục vụ mô hình, màn hình hành khách xem gợi ý | Ghi nhận hành khách nhận hay bỏ gợi ý, chạy tự động theo lịch, theo dõi mô hình, kiểm định A/B |
| Gợi ý hành trình xe buýt và metro | Tìm trạm gần theo khoảng cách trên mặt cầu; tìm đường theo vòng (ý tưởng của RAPTOR); lọc Pareto; hàm xếp hạng có trọng số | Tìm trạm gần, tìm đường, tính cước từng chặng, lọc và xếp hạng trên máy chủ Java, hướng dẫn từng bước, trang web tìm đường | Dịch vụ xếp hạng riêng trên FastAPI, trang quản trị mô hình, màn hình trên ứng dụng di động, học từ lựa chọn của hành khách, lưu lịch sử gợi ý |
| Cảnh báo gian lận | Quy tắc: hai lần quẹt hợp lệ liên tiếp của cùng một thẻ cách nhau dưới một ngưỡng thời gian | Ghi cảnh báo, màn hình danh sách cảnh báo cho nhân viên giám sát | Mô hình phát hiện bất thường Isolation Forest, tự khóa thẻ, đẩy danh sách chặn xuống thiết bị |

Ngưỡng thời gian của quy tắc gian lận được đọc từ cấu hình chứ không viết cứng trong mã. Bản demo đặt ngưỡng 60 giây. Cảnh báo chỉ được ghi lại để nhân viên xem. Nó không khóa thẻ và không sửa chuyến đi.

Gợi ý hành trình không nằm trong danh sách bảng ưu tiên P0 ban đầu của dự án. Nhóm mở rộng phạm vi để thêm tính năng này vào ngày 13/11/2026, với điều kiện không thêm bảng và không đổi lược đồ cơ sở dữ liệu. Tính năng chỉ đọc mạng lưới tuyến, điểm dừng và bảng giá. Ngoài bảng nhật ký hệ thống, nó không ghi bảng nào khác.

Thiết kế cơ sở dữ liệu nhóm AI còn mô tả bốn tính năng khác: kiểm soát kỳ bù trừ trước khi duyệt, dự báo nhu cầu đi lại, mô phỏng thay đổi giá vé và trợ lý hỏi đáp trên báo cáo (thiết kế nhóm 10, mục 1). Bốn tính năng này đã được thiết kế nhưng chưa xây dựng trong đợt này. Hai lý do được ghi trong tài liệu hướng dẫn AI của nhóm. Dữ liệu chưa đủ: chuỗi lịch sử doanh thu mới có vài ngày, còn dữ liệu bất thường thật thì chưa có. Ngoài ra còn rủi ro: một con số sai do mô hình ngôn ngữ viết có thể đi vào hồ sơ trình Sở Giao thông Vận tải.
