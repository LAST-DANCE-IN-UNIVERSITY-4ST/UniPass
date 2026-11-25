**● Use case: Xem mạng lưới và lịch chạy**

Biểu đồ chi tiết của use case Xem mạng lưới và lịch chạy mô tả những gì hành khách tra cứu trước khi đi. Hành khách là tác nhân duy nhất và không cần đăng nhập. Bốn use case con là Xem danh sách tuyến và điểm dừng, Xem thứ tự điểm dừng của tuyến, Xem lịch xe buýt của tuyến và Xem lịch tàu metro tại ga. Use case đầu chỉ cho hành khách chọn tuyến và điểm dừng nên không cần bảng kịch bản riêng, ba use case còn lại có kịch bản ở các bảng dưới đây.

Hình 2.30. Biểu đồ use case chi tiết Xem mạng lưới và lịch chạy

Bảng 2.38. Kịch bản use case Xem thứ tự điểm dừng của tuyến

| Tên use case | Xem thứ tự điểm dừng của tuyến |
|---|---|
| Mô tả | Hành khách xem một tuyến đi qua những điểm dừng nào, theo thứ tự, và mỗi điểm cách điểm đầu bao xa. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Không cần đăng nhập. Hệ thống đã có dữ liệu tuyến và điểm dừng. |
| Hậu điều kiện | Hành khách biết thứ tự điểm dừng và cự ly của tuyến mình định đi. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Chuyến đi”.<br>2. Hệ thống hiện màn “Chuyến đi” (“Tìm giờ chạy và tuyến, xem lại các chuyến đã đi.”) với hai thẻ “Tìm chuyến” và “Đã đi”, ô “Tìm tuyến, ga hoặc bến”, lựa chọn “Xe buýt” hoặc “Metro”, và lựa chọn “Giờ chạy” hoặc “Tuyến & bản đồ”.<br>3. A chọn “Tuyến & bản đồ” và gõ “01” vào ô tìm.<br>4. Hệ thống hiện khối “Tra cứu tuyến & điểm dừng”: các tuyến khớp từ khóa, mỗi dòng có loại xe, nút “Xem bản đồ” và tổng số tuyến. Tuyến đã có giờ công bố còn hiện ngày và chuyến kế tiếp.<br>5. A bấm “Xem bản đồ” ở tuyến 01.<br>6. Hệ thống mở hộp “Chi tiết tuyến” gồm “Tổng quãng đường”, “Số điểm dừng”, “Thời gian ước tính”, danh sách điểm dừng theo thứ tự “STT 1”, “STT 2”, … kèm cự ly cộng dồn từ gốc tuyến tính bằng mét, điểm “Cuối tuyến” và “Bản đồ vị trí các trạm”. |
| Luồng ngoại lệ | 4.1. Không có tuyến nào khớp từ khóa.<br>4.2. Màn hình hiện “Không có tuyến khớp từ khóa.”.<br>6.1. Hệ thống không lấy được thứ tự điểm dừng của tuyến.<br>6.2. Hộp “Chi tiết tuyến” báo lỗi và không hiện danh sách điểm. |

Bảng 2.39. Kịch bản use case Xem lịch xe buýt của tuyến

| Tên use case | Xem lịch xe buýt của tuyến |
|---|---|
| Mô tả | Hành khách xem giờ xuất bến của một tuyến buýt ở hai đầu tuyến. Lịch lấy từ thông báo điều chỉnh biểu đồ chạy xe mới nhất của Tổng công ty Vận tải Hà Nội [14]. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Không cần đăng nhập. Hệ thống đã lưu lịch công bố của tuyến. |
| Hậu điều kiện | Hành khách biết giờ xuất bến của tuyến. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Chuyến đi” và chọn thẻ “Tìm chuyến”.<br>2. Hệ thống hiện ô “Tìm tuyến, ga hoặc bến”, lựa chọn “Xe buýt”, “Metro” và lựa chọn “Giờ chạy” đang chọn sẵn.<br>3. A chọn “Xe buýt” và gõ “01” vào ô tìm.<br>4. Hệ thống hiện tuyến 01 với “Khung giờ”, “Nốt xe”, “Tần suất” hoặc số lượt mỗi ngày, và ghi chú “Đây là giờ xe rời hai đầu tuyến, không phải giờ từng điểm dừng. Nguồn: thông báo Transerco số …” [14].<br>5. A chọn ngày muốn đi, chọn chiều và chọn “Cả ngày”, “Sáng”, “Chiều” hoặc “Tối”.<br>6. Hệ thống hiện các giờ xuất bến “bến đầu → bến cuối” theo ngày, chiều và buổi đã chọn, và đánh dấu “Chuyến kế tiếp” hoặc “Chuyến đầu ngày”.<br>7. A bấm một chuyến.<br>8. Hệ thống hiện chi tiết giờ đi của chuyến đó. |
| Luồng ngoại lệ | 4.1. Hệ thống chưa lưu lịch công bố của tuyến.<br>4.2. Màn hình hiện “Chưa có biểu đồ giờ xuất bến.”.<br>6.1. Không có chuyến nào khớp ngày, chiều và buổi đã chọn.<br>6.2. Màn hình hiện “Không có chuyến khớp bộ lọc.”. |

Bảng 2.40. Kịch bản use case Xem lịch tàu metro tại ga

| Tên use case | Xem lịch tàu metro tại ga |
|---|---|
| Mô tả | Hành khách xem giờ tàu metro đi qua một ga. Lịch được chép từ trang của Hà Nội Metro [15]. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Không cần đăng nhập. Hệ thống đã lưu lịch tàu của tuyến và ga. |
| Hậu điều kiện | Hành khách biết giờ tàu hai chiều tại ga mình định lên. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Chuyến đi” và chọn thẻ “Tìm chuyến”.<br>2. Hệ thống hiện ô “Tìm tuyến, ga hoặc bến”, lựa chọn “Xe buýt”, “Metro” và lựa chọn “Giờ chạy”.<br>3. A chọn “Metro” và gõ “Cát Linh” vào ô tìm.<br>4. Hệ thống hiện ga Cát Linh của tuyến 2A với giờ mở cửa “Ga mở …”, “Tần suất”, “Tiện nghi” (thang máy, nhà vệ sinh, bãi xe, wifi) và ghi chú “Nguồn metrohanoi.vn, chụp ngày … Giờ tại ga, không dùng để tính cước.” [15].<br>5. A chọn ngày muốn đi. Hệ thống tự hiểu đó là ngày thường hay cuối tuần.<br>6. Hệ thống hiện các chuyến tàu qua ga theo hai chiều, mỗi chiều ghi “Đi” kèm ga cuối, và đánh dấu “Chuyến kế tiếp” hoặc “Chuyến đầu ngày”.<br>7. A bấm một chuyến tàu.<br>8. Hệ thống hiện giờ của chuyến tàu đó. |
| Luồng ngoại lệ | 4.1. Hệ thống chưa có lịch cho ga đó.<br>4.2. Màn hình hiện “Chưa có biểu đồ giờ xuất bến.”.<br>6.1. Chiều A chọn không có chuyến tại ga.<br>6.2. Màn hình hiện “Chiều này không có chuyến tại ga.”. |
