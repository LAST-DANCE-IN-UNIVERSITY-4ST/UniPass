Bài toán AI của UniPass là gợi ý hành trình. Hành khách chọn điểm đi và điểm đến bằng cách gõ địa chỉ, chạm lên bản đồ, dùng vị trí hiện tại hoặc chọn một trạm theo tên. Hệ thống tìm các trạm gần mỗi đầu, tìm các cách đi bằng xe buýt và metro giữa các trạm đó, tính cước từng chặng xe, rồi trả về tối đa ba phương án. Một phương án được đánh dấu "Gợi ý cho bạn", hai phương án còn lại là phương án thay thế. Mỗi phương án nêu các bước đi bộ, lên xe, xuống xe, thời gian và cước.

Cùng một cặp điểm đi và điểm đến, mỗi hành khách cần một câu trả lời khác. Người không vội và ví còn ít tiền thường chọn cách rẻ nhất. Người sắp trễ giờ chọn cách nhanh nhất. Người đang giữ vé tháng đa phương thức không phải trả thêm cho chặng xe nào, vì vé thời gian chỉ được kiểm hạn khi quẹt lên và không trừ tiền ví. Với người này, tiêu chí rẻ nhất không còn ý nghĩa. Vì vậy hệ thống không dừng ở việc tìm đường ngắn nhất mà còn xếp hạng các cách đi theo từng hành khách. Việc xếp hạng dựa trên ba thông tin: mức ưu tiên hành khách chọn trên màn hình (nhanh nhất, cân bằng hoặc tiết kiệm), hành khách có vé thời gian đang dùng được hay không, và số dư ví có thấp hay không. Hệ thống không cá nhân hóa theo tuổi (đặc tả chức năng gợi ý hành trình, mục hành vi 14 và 15).

Nguyên tắc chung của dự án là phần AI được đưa ra gợi ý nhưng không bao giờ ghi một số tiền. Thiết kế cơ sở dữ liệu của nhóm AI nói rõ AI phục vụ đề xuất và cảnh báo, không nằm trên đường tính tiền (thiết kế nhóm 10, mục 1). Từ nguyên tắc này, phần AI của gợi ý hành trình được tách khỏi phần tính toán cố định (tất định) theo bốn quy tắc.

Thứ nhất, mọi con số tiền được tính trước khi mô hình chạy. Cước từng chặng và cước của cả hành trình do một công thức duy nhất trên máy chủ Spring Boot tính ra. Quyết định kiến trúc số 0003 của nhóm giữ công thức giá ở một nơi, vì một bản sao thứ hai ở dịch vụ khác sẽ lệch dần. Mô hình chỉ nhận các số đã tính xong và trả về một thứ hạng.

Thứ hai, dịch vụ học máy bị giới hạn quyền. Bản sửa đổi ngày 02/11/2026 của quyết định kiến trúc trên cho phép một ngoại lệ duy nhất: một dịch vụ Python dùng FastAPI [35] để huấn luyện và phục vụ mô hình. Ngày 18/11/2026, nhóm áp dụng ngoại lệ này cho mô hình xếp hạng hành trình. Dịch vụ chỉ nhận các con số máy chủ đã tính xong, kể cả cước dùng làm một đặc trưng, và không trả về số tiền nào. Dịch vụ không có kết nối nào tới cơ sở dữ liệu, nên không có đường nào để nó ghi vào sổ cái, số dư, bảng giá hay bảng bù trừ.

Thứ ba, mô hình lỗi không làm hỏng nghiệp vụ. Khi dịch vụ xếp hạng lỗi, quá thời gian chờ hoặc trả thiếu ứng viên, máy chủ giữ thứ tự của một hàm điểm quy tắc, ghi cảnh báo vào nhật ký hệ thống và vẫn trả kết quả cho hành khách. Thứ tự xếp hạng không làm đổi cước hay số hành trình trả về (đặc tả chức năng gợi ý hành trình).

Thứ tư, câu giải thích không do mô hình ngôn ngữ lớn (Large Language Model, LLM) viết. Hướng dẫn từng bước của một hành trình và câu cho biết vì sao hành trình được xếp đầu đều sinh từ các mẫu câu có tham số, và mọi con số trong câu lấy từ kết quả tính của máy chủ. Cách này tránh trường hợp một câu văn tự sinh ra con số không có trong kết quả tính.

Gợi ý hành trình dùng một thuật toán tìm đường trên đồ thị, kèm một mô hình lựa chọn rời rạc có hệ số học từ dữ liệu mô phỏng và một hàm điểm quy tắc làm dự phòng. Các thành phần đã xây dựng và kỹ thuật của từng thành phần được nêu trong bảng dưới đây.

Bảng 2.1. Các thành phần đã xây dựng của gợi ý hành trình

| Thành phần | Kỹ thuật |
|---|---|
| Tìm trạm gần | Khoảng cách trên mặt cầu theo công thức haversine, quét bán kính 500 m rồi 1.000 m |
| Tìm đường | Tìm đường theo vòng theo ý tưởng của RAPTOR, tối đa 2 lần chuyển |
| Tính cước | Công thức cước duy nhất trên máy chủ, tính cho từng chặng xe |
| Lọc phương án | Lọc Pareto theo tổng thời gian, cước và số lần chuyển |
| Xếp hạng | Mô hình logit đa thức chạy trên dịch vụ FastAPI, hệ số học từ dữ liệu mô phỏng |
| Dự phòng | Hàm điểm quy tắc trên máy chủ, dùng khi dịch vụ xếp hạng lỗi |
| Giải thích | Câu sinh từ mẫu câu theo phần đóng góp của từng yếu tố |
| Giao diện | Trang web tìm đường |

Các phần đã thiết kế nhưng chưa xây dựng gồm trang quản trị mô hình, màn hình trên ứng dụng di động, học từ lựa chọn thật của hành khách, lưu lịch sử gợi ý và đăng ký mô hình xếp hạng trong bảng đăng ký mô hình.

Gợi ý hành trình không nằm trong danh sách bảng ưu tiên P0 ban đầu của dự án. Nhóm mở rộng phạm vi để thêm tính năng này vào ngày 13/11/2026, với điều kiện không thêm bảng và không đổi lược đồ cơ sở dữ liệu. Tính năng chỉ đọc mạng lưới tuyến, điểm dừng và bảng giá. Ngoài bảng nhật ký hệ thống, nó không ghi bảng nào khác.

Thiết kế cơ sở dữ liệu nhóm AI còn mô tả bốn tính năng khác: kiểm soát kỳ bù trừ trước khi duyệt, dự báo nhu cầu đi lại, mô phỏng thay đổi giá vé và trợ lý hỏi đáp trên báo cáo (thiết kế nhóm 10, mục 1). Bốn tính năng này đã được thiết kế nhưng chưa xây dựng trong đợt này. Hai lý do được ghi trong tài liệu hướng dẫn AI của nhóm. Dữ liệu chưa đủ: chuỗi lịch sử doanh thu mới có vài ngày, còn dữ liệu bất thường thật thì chưa có. Ngoài ra còn rủi ro: một con số sai do mô hình ngôn ngữ viết có thể đi vào hồ sơ trình Sở Giao thông Vận tải.
