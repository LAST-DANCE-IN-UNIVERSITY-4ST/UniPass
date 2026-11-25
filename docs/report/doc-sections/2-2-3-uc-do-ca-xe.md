**● Use case: Quản lý ca xe**

Biểu đồ chi tiết của use case Quản lý ca xe có tài xế là tác nhân. Đầu đọc đặt trên xe buýt chỉ biết xe đang chạy tuyến nào, chiều nào và đã đến điểm dừng nào khi tài xế mở ca. Ba use case con là Mở ca xe, Đóng ca xe và Xem ca xe đang chạy. Use case cuối chỉ cho tài xế xem lại ca của xe mình nên không có bảng kịch bản riêng.

Hình 2.32. Biểu đồ use case chi tiết Quản lý ca xe

Bảng 2.43. Kịch bản use case Mở ca xe

| Tên use case | Mở ca xe |
|---|---|
| Mô tả | Tài xế mở ca cho một chuyến xuất bến của xe. Trong ca, mọi lần quẹt trên đầu đọc của xe được gắn với tuyến, chiều và chuyến đó. |
| Tác nhân | Tài xế. |
| Tiền điều kiện | - Tài xế đã đăng nhập và có quyền vận hành đầu đọc.<br>- Giờ xuất bến nằm trong lịch công bố của tuyến. |
| Hậu điều kiện | Xe có đúng một ca đang chạy. |
| Luồng sự kiện chính | 1. Tài xế B mở menu “Cổng soát vé” trên đầu đọc đặt trên xe buýt.<br>2. Hệ thống hiện màn “Cổng soát vé” với dòng “Bấm biểu tượng bánh răng để chọn tuyến và điểm đặt máy.”.<br>3. B bấm biểu tượng bánh răng, mở “Cấu hình máy quét”, chọn “Tuyến” 01 rồi bấm “Xong”.<br>4. Hệ thống hiện khung ca xe với dòng “Xe chưa mở ca. Tài xế đăng nhập ca (xe, chiều, lượt xuất bến) trước khi hành khách quẹt.” cùng các ô “Xe”, “Chiều đi”, “Chiều về”, “Giờ xuất bến” và nút “Đăng nhập ca”.<br>5. B chọn xe trong ô “Chọn xe”, chọn “Chiều đi”, chọn một giờ trong ô “Chọn lượt xuất bến” rồi bấm “Đăng nhập ca”.<br>6. Hệ thống kiểm tra xe, tuyến và giờ xuất bến có trong lịch công bố. Nếu xe còn một ca đang chạy thì hệ thống đóng ca đó với lý do tự kết thúc. Hệ thống mở ca mới, ghi nhật ký và hiện “Đang chạy ca” kèm tuyến, chiều, giờ xuất bến và nút “Đăng xuất ca”.<br>7. Hành khách bắt đầu quẹt thẻ lên xe.<br>8. Hệ thống dùng ca này để xác định tuyến, chiều và điểm dừng cho các lần quẹt trên đầu đọc của xe. |
| Luồng ngoại lệ | 5.1. B chưa chọn xe hoặc lượt xuất bến.<br>5.2. Nút “Đăng nhập ca” chưa dùng được và hệ thống không mở ca.<br>6.1. Không tìm thấy xe hoặc tuyến B chọn.<br>6.2. Màn hình hiện “Không thực hiện được. Thử lại.” và hệ thống không mở ca.<br>6.3. Giờ xuất bến B chọn không có trong lịch công bố của tuyến và chiều đó.<br>6.4. Hệ thống từ chối với lý do “Lượt xuất bến không có trong bảng giờ đã công bố của tuyến và chiều này” và không mở ca. |

Bảng 2.44. Kịch bản use case Đóng ca xe

| Tên use case | Đóng ca xe |
|---|---|
| Mô tả | Tài xế đóng ca khi xe kết thúc một chuyến. |
| Tác nhân | Tài xế. |
| Tiền điều kiện | Xe có một ca đang chạy. |
| Hậu điều kiện | Ca đóng với lý do tài xế đăng xuất. |
| Luồng sự kiện chính | 1. Tài xế B mở màn “Cổng soát vé” của xe đang có ca.<br>2. Hệ thống hiện khung “Đang chạy ca” kèm tuyến, chiều di chuyển, giờ xuất bến và nút “Đăng xuất ca”.<br>3. B bấm “Đăng xuất ca” khi xe kết thúc chuyến.<br>4. Hệ thống đóng ca với lý do tài xế đăng xuất, ghi nhật ký và hiện lại khung “Xe chưa mở ca. Tài xế đăng nhập ca (xe, chiều, lượt xuất bến) trước khi hành khách quẹt.”.<br>5. Hành khách đưa mã QR vào đầu đọc của xe.<br>6. Hệ thống từ chối các lần quẹt trên đầu đọc của xe cho đến khi có ca mới. |
| Luồng ngoại lệ | 4.1. Ca đã được đóng trước đó, kể cả khi hệ thống tự đóng.<br>4.2. Hệ thống báo “Ca của xe đã đóng” và không đổi gì.<br>4.3. Không tìm thấy ca B muốn đóng.<br>4.4. Màn hình hiện “Không thực hiện được. Thử lại.”. |
