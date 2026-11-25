# 4.1. Thời gian triển khai dự án

Dự án chia làm hai thời kỳ. Thời kỳ thứ nhất, từ ngày 01/08/2026, nhóm điều tra nghiệp vụ vé điện tử và thu cước giao thông công cộng Hà Nội, tìm các văn bản và tài liệu liên quan, rồi phân tích và thiết kế các bảng dữ liệu. Nhóm chỉ bắt đầu viết mã khi đã hiểu đủ nghiệp vụ và đã có thiết kế bảng. Thời kỳ thứ hai là triển khai, từ ngày 04/10/2026, khi bộ tài liệu thiết kế cơ sở dữ liệu đầu tiên được đưa vào kho mã, đến hạn nộp 20/11/2026. Kế hoạch triển khai ngày 07/10/2026 chia thời gian thành bảy mốc, từ chuẩn bị công cụ đến sửa lỗi cuối cùng. Bảng 4.1 đặt kế hoạch đó cạnh việc thực tế, lấy ngày từ lịch sử kho mã đến ngày 17/11/2026 và, với thời kỳ thứ nhất, từ thông tin do người vận hành cung cấp.

> **Ghi chú chèn hình — Hình 4.1.** Biểu đồ Gantt "Tiến độ thực hiện dự án từ 01/08/2026 đến 20/11/2026", sáu dải theo Bảng 4.1: Điều tra và thiết kế (từ 01/08), Chuẩn bị, Nền tảng và dữ liệu, Thu và phân bổ, Bù trừ và duyệt, Đo và hoàn thiện. Vẽ bằng Mermaid, gắn nhãn "chưa kiểm bằng script". Đặt ngay dưới đoạn văn này.

Hình 4.1. Biểu đồ Gantt tiến độ thực hiện dự án

Bảng 4.1. Kế hoạch và thực tế theo từng giai đoạn

| Giai đoạn | Thời gian kế hoạch | Việc thực tế đã làm | Thời gian thực tế |
|---|---|---|---|
| Điều tra nghiệp vụ, tài liệu và thiết kế | Không có trong kế hoạch ngày 07/10 | Tìm hiểu nghiệp vụ vé điện tử và thu cước, tìm văn bản căn cứ, phân tích yêu cầu, thiết kế các bảng dữ liệu. Kết quả là bộ tài liệu thiết kế đưa vào kho mã ngày 04/10 | Từ 01/08 đến 03/10 |
| Chuẩn bị | 07 đến 08/10 | Đưa tài liệu thiết kế dữ liệu và căn cứ pháp lý vào kho mã. Chốt quy trình làm việc năm bước có người duyệt và các quy ước viết mã cho máy chủ, giao diện web | 04 đến 15/10 |
| Nền tảng và dữ liệu | 09 đến 15/10 | Dựng máy chủ và lược đồ cơ sở dữ liệu ban đầu (14/10), khung giao diện web (14/10), quy ước về tiền, lỗi và chú thích hàm (15/10) | 14 đến 15/10 |
| Đăng nhập, giá, ví, bán vé | 16 đến 29/10 | Đăng nhập và phân quyền (26 đến 27/10). Dữ liệu giá và ba loại vé liên thông, tính cước vé lượt (27/10). Sổ cái và nạp ví, giữ cước, hoàn phần thừa, trừ một lần (28/10). Đơn vé, thanh toán và phát hành vé (30/10) | 26 đến 30/10 |
| Phân bổ, bù trừ, duyệt | 30/10 đến 06/11 | Ghi nhận các quyết định về bù trừ (30/10). Lược đồ bù trừ (31/10). Tính kỳ bù trừ tháng và duyệt theo cấu hình (01/11). Chia doanh thu vé theo tuyến và theo tháng (02/11). Đồng bộ quy trình kỳ, sao kê và duyệt với quy trình nghiệp vụ (04/11) | 30/10 đến 04/11 |
| Đo: quẹt thẻ và chuyến đi | 23 đến 29/10 | Quẹt lên, quẹt xuống, chuyến đi, miễn cước Vành đai 1 và cảnh báo hai lần quẹt không thể đi kịp (03/11). Hồ sơ miễn giảm (06/11) | 03 đến 06/11 |
| Web tối thiểu và hoàn thiện | 07 đến 13/11 | Hủy vé và mã PIN ví, lịch sử chuyến đi (05 đến 07/11). Nạp ví qua cổng thanh toán thử nghiệm (10 đến 11/11). Thông báo trong ứng dụng và email, ứng dụng di động cho hành khách, bản đồ tuyến (11 đến 12/11). Thống kê cho hành khách, cổng quẹt giả lập và màn thống kê quẹt cho nhân viên (13/11) | 05 đến 13/11 |
| Hoàn thiện nghiệp vụ và kiểm thử | 14 đến 20/11 | Xác thực căn cước, ca xe và mã chuyến, hồ sơ hành khách, văn bản pháp lý, dữ liệu Vành đai 1 (16/11). Gợi ý hành trình (16 đến 17/11). Hoàn phần chênh lệch khi hồ sơ miễn giảm được duyệt sau khi mua vé tháng (17/11). Viết báo cáo | 14 đến 20/11 |

Thời gian thực tế không đi đúng thứ tự của kế hoạch. Phần quẹt thẻ và chuyến đi, dự kiến ở tuần 23 đến 29/10, chỉ hoàn thành ngày 03/11 vì cần các phần giá, ví và đơn vé xong trước. Ba phần do thực tế đòi hỏi và không có trong kế hoạch ngày 07/10 là cổng thanh toán thử nghiệm, thông báo và ứng dụng di động. Gợi ý hành trình cũng được thêm sau, vào tuần 16 đến 17/11.

Công việc được chia theo ba khâu của dòng tiền: thu (giá, ví, bán vé, phân bổ doanh thu), đo (tuyến, điểm dừng, quẹt thẻ, chuyến đi, xác minh danh tính) và chia, duyệt (đăng nhập, phân quyền, kỳ bù trừ, sao kê, duyệt hai cấp). Người phụ trách từng khâu ghi ở mục 1.2. Phân công đổi ba lần, vào các ngày 11/10, 26/10 và 16/11/2026.

Trong thực tế các thành viên hỗ trợ nhau qua ranh giới phân công, nhất là ở tuần 05 đến 13/11, khi cả ba khâu phải nối với nhau để chạy được một chuyến đi từ đầu đến cuối. Phần việc ngoài phân công được ghi lại bằng ngày và lý do trong phân công báo cáo.

> **Ghi chú cho người vận hành.** Ngày thực tế lấy từ lịch sử kho mã. Nếu có bản xuất danh sách công việc, hãy đối chiếu rồi sửa cột "Thời gian thực tế" của Bảng 4.1.
