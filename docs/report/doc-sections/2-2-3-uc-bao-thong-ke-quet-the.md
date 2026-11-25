**● Use case: Xem thống kê quẹt thẻ**

Biểu đồ chi tiết của use case Xem thống kê quẹt thẻ có nhân viên đối soát là tác nhân. Màn hình chỉ cho xem, không sửa dữ liệu, và mỗi lần xem tối đa một số ngày nhất định, không vượt quá hôm nay. Bốn use case con ứng với bốn thẻ của màn hình: Xem tổng quan quẹt thẻ, Xem danh sách chuyến đi, Xem giao dịch quẹt và Xem mục cần kiểm tra. Use case Xuất danh sách ra CSV mở rộng use case chính khi nhân viên bấm “Xuất CSV”.

Hình 2.37. Biểu đồ use case chi tiết Xem thống kê quẹt thẻ

Bảng 2.53. Kịch bản use case Xem tổng quan quẹt thẻ

| Tên use case | Xem tổng quan quẹt thẻ |
|---|---|
| Mô tả | Nhân viên đối soát xem số lượt quẹt, số chuyến và cước ghi nhận của một kỳ để bố trí nhân sự và thiết bị. |
| Tác nhân | Nhân viên đối soát. |
| Tiền điều kiện | Nhân viên đã đăng nhập và có quyền xem thống kê. |
| Hậu điều kiện | Nhân viên nắm được lưu lượng, giờ cao điểm, ga và tuyến đông khách. |
| Luồng sự kiện chính | 1. Nhân viên đối soát B mở menu “Tổng quan”.<br>2. Hệ thống hiện màn “Thống kê quẹt thẻ và chuyến đi” với “Kỳ” gồm ngày bắt đầu và kết thúc, giờ cập nhật theo giờ Việt Nam, dòng nhắc mỗi lần xem tối đa số ngày quy định và không quá hôm nay. Bộ lọc phía trên gồm “Tất cả”, “Bus”, “Metro”, ô “Tuyến (chọn nhiều)”, ô “Ga / điểm dừng” (chỉ dùng được khi chọn đúng một tuyến), nút “Xóa lọc” và nút “Áp dụng”. Bốn thẻ là “Tổng quan”, “Chuyến đi”, “Giao dịch quẹt”, “Cần kiểm tra”.<br>3. B chọn “Metro”, chọn một tuyến rồi bấm “Áp dụng”.<br>4. Hệ thống tính lại và hiện các chỉ số: “Lượt quẹt lên”, “Lượt quẹt xuống”, “Chuyến hoàn tất”, “Chuyến đang đi”, “Quá hạn chưa quẹt xuống”, “Quẹt bị từ chối”, “Tỷ lệ hoàn tất” và “Tổng cước ghi nhận”. Mỗi chỉ số có dòng giải thích cách tính.<br>5. B cuộn xuống thẻ “Tổng quan”.<br>6. Hệ thống hiện “Lưu lượng quẹt” theo giờ hoặc theo ngày, “Giờ cao điểm” theo thứ trong tuần và giờ, “Top 10 ga lên nhiều nhất”, “Top 10 ga xuống nhiều nhất”, “Bus và Metro”, “Tuyến đông khách nhất” và “Cặp ga đi - đến phổ biến”. |
| Luồng ngoại lệ | 3.1. B chọn ga khi chưa chọn tuyến hoặc chọn nhiều tuyến.<br>3.2. Ô ga hiện “Chọn đúng một tuyến để lọc theo ga” và chưa dùng được.<br>4.1. Kỳ đã chọn không có dữ liệu.<br>4.2. Màn hình hiện “Chưa có dữ liệu trong kỳ này”.<br>4.3. Hệ thống không tải được dữ liệu.<br>4.4. Màn hình báo “Không tải được dữ liệu. Hãy thử lại.”. |

Bảng 2.54. Kịch bản use case Xem danh sách chuyến đi

| Tên use case | Xem danh sách chuyến đi |
|---|---|
| Mô tả | Nhân viên đối soát xem từng chuyến trong kỳ và mở chi tiết một chuyến để biết các lần quẹt và cước. |
| Tác nhân | Nhân viên đối soát. |
| Tiền điều kiện | Nhân viên đã đăng nhập và có quyền xem thống kê. |
| Hậu điều kiện | Nhân viên đọc được chuyến, các lần quẹt và cước của chuyến. |
| Luồng sự kiện chính | 1. Nhân viên đối soát B mở màn “Thống kê quẹt thẻ và chuyến đi” và chọn thẻ “Chuyến đi”.<br>2. Hệ thống hiện danh sách chuyến với cột “Hành khách”, “Loại vé”, “Tuyến”, “Lên → Xuống”, “Giờ lên”, “Thời lượng”, bộ lọc “Loại vé”, số kết quả và nút “Xuất CSV”.<br>3. B bấm một chuyến.<br>4. Hệ thống mở hộp “Chi tiết chuyến đi” với “Dòng thời gian” (quẹt lên, quẹt xuống hoặc “Chưa có lượt quẹt xuống”), khối “Cước” (“Cước ghi nhận”, “Đã giữ khi lên xe”, “Đã hoàn khi xuống xe”) và “Các lần quẹt”, trong đó lần quẹt gửi muộn có nhãn “gửi muộn”.<br>5. B bấm “Đóng”.<br>6. Hệ thống đóng hộp và giữ nguyên danh sách. |
| Luồng ngoại lệ | 2.1. Không có chuyến nào trong kỳ.<br>2.2. Màn hình hiện “Chưa có dữ liệu trong kỳ này”.<br>4.1. Chuyến không có lần quẹt gắn với nó.<br>4.2. Khối “Các lần quẹt” hiện “Không có lần quẹt gắn với chuyến này.”. |

Bảng 2.55. Kịch bản use case Xem giao dịch quẹt

| Tên use case | Xem giao dịch quẹt |
|---|---|
| Mô tả | Nhân viên đối soát xem từng lần quẹt, được chấp nhận hay bị từ chối, và xuất danh sách ra tệp CSV. |
| Tác nhân | Nhân viên đối soát. |
| Tiền điều kiện | Nhân viên đã đăng nhập và có quyền xem thống kê. |
| Hậu điều kiện | Nhân viên xem được các lần quẹt và có tệp CSV khi cần. |
| Luồng sự kiện chính | 1. Nhân viên đối soát B mở màn “Thống kê quẹt thẻ và chuyến đi” và chọn thẻ “Giao dịch quẹt”.<br>2. Hệ thống hiện danh sách lần quẹt với hai bộ lọc loại (“Tất cả”, “Quẹt lên”, “Quẹt xuống”) và kết quả (“Tất cả”, “Chấp nhận”, “Từ chối”), số kết quả, dòng “CSV lấy tối đa … dòng mới nhất” và nút “Xuất CSV”.<br>3. B chọn “Từ chối” ở bộ lọc kết quả.<br>4. Hệ thống chỉ giữ các lần quẹt bị từ chối và cập nhật số kết quả.<br>5. B bấm “Xuất CSV”.<br>6. Hệ thống tạo tệp CSV gồm các dòng đang lọc, tối đa số dòng mới nhất đã ghi và tải về máy của B. |
| Luồng ngoại lệ | 2.1. Không có lần quẹt nào trong kỳ.<br>2.2. Màn hình hiện “Chưa có dữ liệu trong kỳ này”. |

Bảng 2.56. Kịch bản use case Xem mục cần kiểm tra

| Tên use case | Xem mục cần kiểm tra |
|---|---|
| Mô tả | Nhân viên đối soát xem những việc cần xử lý trong kỳ, như chuyến quá hạn chưa quẹt xuống. |
| Tác nhân | Nhân viên đối soát. |
| Tiền điều kiện | Nhân viên đã đăng nhập và có quyền xem thống kê. |
| Hậu điều kiện | Nhân viên biết việc nào cần kiểm tra trước. |
| Luồng sự kiện chính | 1. Nhân viên đối soát B mở màn “Thống kê quẹt thẻ và chuyến đi” và chọn thẻ “Cần kiểm tra”.<br>2. Hệ thống hiện các mục cần kiểm tra trong kỳ, tối đa 100 mục mới nhất (“Chỉ hiện 100 mục mới nhất của kỳ.”), mỗi mục có nút “Xem”.<br>3. B bấm “Xem” ở một mục.<br>4. Hệ thống đưa B tới thẻ hoặc màn có dữ liệu của mục đó. |
| Luồng ngoại lệ | 2.1. Không có gì cần kiểm tra.<br>2.2. Màn hình hiện “Không có gì cần kiểm tra trong kỳ này.”. |
