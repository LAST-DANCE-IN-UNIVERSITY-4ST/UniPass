# 4.2. Mức độ hoàn thành dự án

Mức độ hoàn thành được tính theo từng chức năng và chia ba loại: đã xây dựng (có mã chạy được trong kho mã ngày 17/11/2026), đã thiết kế chưa xây dựng (có trong tài liệu thiết kế, chưa có mã) và chưa chốt (còn chờ quyết định). Phạm vi của đợt này là 48 bảng dữ liệu ưu tiên cao, cộng ba bảng thông báo được đưa vào ngày 12/11/2026. Nhóm không tính phần trăm hoàn thành, vì nhiều chức năng có độ lớn rất khác nhau và không có số liệu nào cho phép quy đổi công bằng.

Bảng 4.2. Mức độ hoàn thành theo phân hệ và chức năng

| Phân hệ | Chức năng | Mức độ | Ghi chú |
|---|---|---|---|
| Thu | Tính cước vé lượt theo bảng giá và theo ngày áp dụng | Đã xây dựng | Công thức nằm ở một nơi duy nhất trong máy chủ |
| Thu | Giá vé thời gian theo đối tượng, ba loại vé liên thông (ngày, tuần, tháng) | Đã xây dựng | |
| Thu | Ví, sổ cái chỉ ghi thêm, nạp ví | Đã xây dựng | Nạp ví qua cổng thanh toán thử nghiệm, không dùng tiền thật |
| Thu | Giữ cước khi lên xe, hoàn phần thừa khi xuống xe, trừ một lần ở metro | Đã xây dựng | |
| Thu | Thẻ đang dùng, mã QR đổi mỗi 30 giây | Đã xây dựng | Mỗi tài khoản chỉ có một thẻ đang dùng |
| Thu | Đơn vé, thanh toán, phát hành vé, hủy vé hoàn tiền, mã PIN ví | Đã xây dựng | |
| Thu | Hồ sơ đăng ký thẻ cứng | Đã xây dựng | |
| Thu | Hoàn phần chênh lệch khi hồ sơ miễn giảm được duyệt sau khi mua vé tháng | Đã xây dựng | |
| Thu | Khóa chống gửi trùng lệnh thanh toán | Đã xây dựng | |
| Thu | Chia doanh thu vé thời gian theo tuyến và theo tháng | Đã xây dựng | Chạy bằng tác vụ phân bổ |
| Đo | Tuyến, điểm dừng, lịch chạy buýt và metro, bản đồ tuyến | Đã xây dựng | |
| Đo | Quẹt lên, quẹt xuống, tạo và đóng chuyến đi | Đã xây dựng | Cổng quẹt giả lập và quét mã QR bằng camera |
| Đo | Miễn cước chuyến buýt trợ giá nằm trọn trong Vành đai 1 | Đã xây dựng | Theo Nghị quyết 68/2026/NQ-HĐND [5] và Nghị quyết 57/2025/NQ-HĐND [6] |
| Đo | Ca xe và mã chuyến, lịch sử chuyến đi và bộ lọc | Đã xây dựng | |
| Đo | Gợi ý hành trình | Đã xây dựng | Chỉ xếp hạng và gợi ý, không viết số tiền |
| Đo | Chuyến quên quẹt xuống | Đã xây dựng một phần | Khi khách quẹt lên chuyến mới, chuyến cũ được đóng và giữ nguyên số tiền đã giữ. Tác vụ đóng chuyến theo thời gian chưa xây dựng |
| Xác minh | Xác thực căn cước, duyệt hồ sơ miễn giảm | Đã xây dựng | |
| Xác minh | Màn thống kê quẹt cho nhân viên | Đã xây dựng | |
| Chia và duyệt | Đăng nhập, mã OTP, phân quyền theo vai trò | Đã xây dựng | |
| Chia và duyệt | Tạo và tính kỳ bù trừ tháng | Đã xây dựng | |
| Chia và duyệt | Sao kê của nhà vận hành, xác nhận hoặc từ chối kèm bằng chứng | Đã xây dựng | |
| Chia và duyệt | Duyệt hai cấp theo cấu hình, người lập không tự duyệt | Đã xây dựng | |
| Chia và duyệt | Thông báo trong ứng dụng và email | Đã xây dựng | Đưa vào ngày 12/11/2026 |
| Chia và duyệt | Dòng tiền mặt thu hộ trong bù trừ | Đã thiết kế, chưa xây dựng | Cột tiền mặt luôn bằng 0 |
| Chung | Trợ lý hội thoại tra cứu giá, tuyến và điểm dừng | Đã thiết kế, chưa xây dựng | Chưa có mã và chưa có kết quả kiểm thử |
| Chung | Chuẩn thẻ EMV, dữ liệu địa lý PostGIS, phân vùng bảng, chi trả qua Kho bạc, báo cáo do mô hình ngôn ngữ viết, dự báo, khiếu nại, báo cáo, phần còn lại của nhật ký kiểm toán | Đã thiết kế, chưa xây dựng | Nêu trong phạm vi ngoài đợt này |

Ghi chú: quyết định ngày 12/11/2026 đưa thông báo vào đợt này, nên dòng thông báo trong Bảng 4.2 khác với danh sách ngoài phạm vi ghi ở quy ước chung. Khiếu nại và báo cáo, cũng nằm trong cùng nhóm tài liệu, vẫn chưa xây dựng.

> **Ghi chú chèn hình — Hình 4.2.** Biểu đồ cột chồng "Số chức năng theo mức độ hoàn thành của từng phân hệ", bốn cột Thu, Đo, Xác minh, Chia và duyệt, mỗi cột chia ba màu: đã xây dựng, đã xây dựng một phần, đã thiết kế chưa xây dựng. Số liệu đếm từ Bảng 4.2, nên vẽ sau khi người vận hành chốt Bảng 4.2.

Hình 4.2. Số chức năng theo mức độ hoàn thành của từng phân hệ

Về từng phân hệ, kết quả chạy được từ đầu đến cuối như sau.

Phân hệ Thu: hành khách đăng ký, nạp ví, mua một trong ba loại vé liên thông, nhận vé và hủy vé để được hoàn tiền. Giá vé lượt đúng các giá trị bắt buộc của đồ án: ga 1 đến ga 2 tuyến 2A là 8.595 đồng, ga 1 đến ga 12 là 18.625 đồng, buýt tiền mặt 1 km là 4.000 đồng. Vé 300.000 đồng với trọng số metro 651.200 và buýt 250.800 được chia thành 216.585 và 83.415 đồng.

Phân hệ Đo và Xác minh: khách quẹt lên và quẹt xuống ở buýt hoặc metro, hệ thống tạo chuyến đi, giữ và hoàn cước, miễn cước trong Vành đai 1 và báo cảnh báo khi hai lần quẹt không thể đi kịp. Nhân viên xem thống kê quẹt và duyệt hồ sơ căn cước, hồ sơ miễn giảm.

Phân hệ Chia và duyệt: kỳ bù trừ được tính từ các dòng phân bổ và chuyến đi, nhà vận hành xác nhận sao kê, rồi hai cấp duyệt lần lượt là Trung tâm quản lý và điều hành giao thông và Sở Giao thông Vận tải. Người lập kỳ không tự duyệt kỳ của mình.

Kiểm thử: máy chủ có 152 tệp kiểm thử, giao diện web có 90 tệp kiểm thử đơn vị và 5 tệp kiểm thử đầu cuối, ứng dụng di động có 5 tệp kiểm thử. Kết quả chạy của từng chức năng được ghi trong bảng kiểm thử ở mục 3.4.2. Số tệp kiểm thử chỉ cho biết có bao nhiêu tệp, không cho biết tỷ lệ chức năng được kiểm tra.
