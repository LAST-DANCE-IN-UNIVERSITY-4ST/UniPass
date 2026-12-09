**● Use case: Xem lịch sử chuyến đi**

Biểu đồ chi tiết của use case Xem lịch sử chuyến đi có hành khách là tác nhân. Hành khách chỉ xem được chuyến của chính mình. Use case Lọc chuyến đi mở rộng use case chính khi hành khách nhập điều kiện lọc.

Hình 2.33. Biểu đồ use case chi tiết Xem lịch sử chuyến đi

Bảng 2.45. Kịch bản use case Xem lịch sử chuyến đi

| Tên use case | Xem lịch sử chuyến đi |
|---|---|
| Mô tả | Hành khách xem lại các chuyến mình đã đi, chuyến mới nhất ở trên cùng. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập. |
| Hậu điều kiện | Hành khách thấy các chuyến của mình. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Chuyến đi” và chọn thẻ “Đã đi”.<br>2. Hệ thống hiện “Danh sách chuyến” cùng số chuyến, chuyến lên xe gần nhất ở trên cùng. Mỗi dòng có loại tuyến (“Tuyến metro”, “Tuyến xe buýt”), điểm lên, điểm xuống (hoặc “Chưa quẹt xuống”), giờ lên, thời gian đi, quãng đường, “Cước đã ghi nhận” hoặc “Chưa chốt cước”, và nút “Xem chi tiết”.<br>3. A cuộn xuống để xem các chuyến cũ hơn.<br>4. Hệ thống hiện các trang tiếp theo.<br>5. A bấm “Xem chi tiết” ở một chuyến.<br>6. Hệ thống mở hộp “Chi tiết chuyến đi” với “Giờ lên”, “Giờ xuống”, “Thời gian trên xe”, “Cước đã ghi nhận” và bản đồ điểm lên, điểm xuống (“Vị trí ước tính, không phải vị trí xe thật.”). Chuyến quên quẹt xuống có dòng “Không ghi nhận lượt quẹt xuống; hệ thống tự đóng chuyến.”.<br>7. A bấm “Đóng”.<br>8. Hệ thống đóng hộp và giữ nguyên danh sách. |
| Luồng ngoại lệ | 2.1. A chưa đi chuyến nào.<br>2.2. Màn hình hiện “Bạn chưa có chuyến đi nào”. |

Bảng 2.46. Kịch bản use case Lọc chuyến đi

| Tên use case | Lọc chuyến đi |
|---|---|
| Mô tả | Hành khách thu hẹp danh sách chuyến theo ngày, loại xe, tuyến hoặc từ khóa. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập và đang xem lịch sử chuyến đi. |
| Hậu điều kiện | Danh sách chỉ còn các chuyến thỏa điều kiện. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Chuyến đi” và chọn thẻ “Đã đi”.<br>2. Hệ thống hiện “Danh sách chuyến” cùng thanh lọc gồm ô “Tìm tuyến hoặc điểm lên, điểm xuống”, các lựa chọn “Tất cả”, “Xe buýt”, “Metro”, hai ô “Từ ngày”, “Đến ngày” và nút “Xóa bộ lọc”.<br>3. A chọn “Metro”, chọn khoảng ngày trong hai ô “Từ ngày”, “Đến ngày” và gõ “Cát Linh” vào ô tìm.<br>4. Hệ thống chỉ giữ các chuyến metro của A trong khoảng ngày đó có mã tuyến, tên tuyến, tên điểm lên hoặc tên điểm xuống chứa từ khóa, không phân biệt chữ hoa chữ thường, và cập nhật số chuyến.<br>5. A xem danh sách đã lọc rồi bấm “Xóa bộ lọc”.<br>6. Hệ thống bỏ mọi điều kiện lọc và hiện lại toàn bộ danh sách. |
| Luồng ngoại lệ | 4.1. Không có chuyến nào khớp bộ lọc.<br>4.2. Màn hình hiện “Không có chuyến nào khớp bộ lọc”.<br>4.3. Ngày bắt đầu sau ngày kết thúc, từ khóa ngắn hơn 2 hoặc dài hơn 100 ký tự.<br>4.4. Hệ thống báo điều kiện lọc không hợp lệ và giữ nguyên danh sách cũ. |
