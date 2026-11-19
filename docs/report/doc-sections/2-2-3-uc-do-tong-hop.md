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

**● Use case: Quẹt thẻ lên và xuống**

Biểu đồ chi tiết của use case Quẹt thẻ lên và xuống mô tả một chuyến đi từ lúc lên đến lúc xuống. Hành khách là tác nhân duy nhất, vì cả hai use case con chỉ chạy khi hành khách đưa mã QR vào đầu đọc trên xe buýt hoặc ở cổng ga metro. Hai use case con là Quẹt thẻ lên xe hoặc vào ga và Quẹt thẻ xuống xe hoặc ra ga. Cả hai đều dùng chung hai việc của hệ thống: nhận ra thẻ từ mã QR, và trả cước chuyến đi, tức use case của phân hệ Thu đã trình bày ở Hình 2.16.

Hình 2.31. Biểu đồ use case chi tiết Quẹt thẻ lên và xuống

Bảng 2.41. Kịch bản use case Quẹt thẻ lên xe hoặc vào ga

| Tên use case | Quẹt thẻ lên xe hoặc vào ga |
|---|---|
| Mô tả | Hành khách đưa mã QR của thẻ ảo vào đầu đọc khi lên xe buýt hoặc vào ga metro. Hệ thống nhận ra thẻ, chọn cách tính tiền, mở một chuyến đi và cho qua. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách có thẻ ảo đang dùng.<br>- Đầu đọc đã được cấu hình ở màn “Cổng soát vé”: nhân viên bấm biểu tượng bánh răng, mở “Cấu hình máy quét”, chọn “Tuyến”, “Điểm đặt máy (ga / điểm dừng)”, “Thiết bị AFC” và “Chiều di chuyển”, rồi bấm “Xong”.<br>- Với đầu đọc trên xe buýt, tài xế đã “Đăng nhập ca” (use case Mở ca xe). |
| Hậu điều kiện | Một chuyến đang mở được ghi cho hành khách. Lần quẹt được lưu dù được cho qua hay bị từ chối. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi”, thẻ “Mã QR đi xe”.<br>2. Hệ thống hiện mã QR thẻ ảo của A, tự làm mới sau 30 giây, cùng dòng “Sẵn sàng quét tại máy AFC”.<br>3. A đưa mã QR vào đầu đọc khi lên xe buýt tuyến 01 hoặc vào ga metro. Màn “Cổng soát vé” đang hiện “Sẵn sàng · Đưa mã QR vào” ở hướng “Lên xe” hoặc “Vào ga”.<br>4. Hệ thống đọc mã QR (bằng nút “Dùng camera”, hoặc mã dán vào ô “Mã QR hành khách” rồi nút “Gửi quẹt”), kiểm tra mã còn mới và đúng chữ ký, nhận ra thẻ và ví của A, rồi chọn cách tính tiền và mở một chuyến đang mở. Với xe buýt trả bằng ví, hệ thống tạm giữ cước tính đến cuối tuyến (use case Trả cước chuyến đi).<br>5. A xem kết quả trên màn “Cổng soát vé” rồi lên xe hoặc vào ga.<br>6. Hệ thống hiện ở “Kết quả tap-in” dòng “Tap-in thành công” kèm số tiền “Đã giữ (đến cuối tuyến)” với xe buýt, và gửi tới điện thoại của A thông báo “Tap-in thành công · Bấm để xem chi tiết”.<br>7. A bấm thông báo trên điện thoại.<br>8. Hệ thống hiện thẻ “Đang di chuyển” với “Trạm lên”, “Giờ lên”, “Đã đi” và tình trạng tiền: “Tạm giữ” kèm số tiền, “Vé hợp lệ · Không trừ ví”, “Miễn cước” hoặc “Chưa trừ ví · Sẽ tính cước khi quẹt ra ga”, cùng nút “Xem chi tiết và bản đồ”. |
| Luồng ngoại lệ | 3.1. Đầu đọc chưa được cấu hình đủ tuyến, điểm đặt máy hoặc thiết bị.<br>3.2. Màn hình hiện “Chọn đủ ngữ cảnh phía trên trước khi quẹt.” hoặc “Điểm này chưa có thiết bị AFC.”.<br>4.1. Mã QR đã quá 30 giây, sai chữ ký hoặc thẻ đang bị khóa.<br>4.2. Đầu đọc hiện “Quẹt bị từ chối” và không mở chuyến.<br>4.3. Số dư ví của A thấp hơn số tiền phải giữ.<br>4.4. Đầu đọc hiện “Chi tiết ví” với “Cần giữ đến cuối tuyến trước khi cho lên xe.” và “Cần giữ (đến cuối tuyến)”, hủy chuyến vừa mở, và điện thoại của A nhận thông báo ví thiếu tiền.<br>4.5. Đầu đọc, tuyến hoặc điểm dừng đang ngưng hoạt động.<br>4.6. Đầu đọc hiện “Quẹt bị từ chối” và nêu lý do.<br>4.7. Đầu đọc trên xe chưa có ca xe.<br>4.8. Màn hình hiện “Xe chưa mở ca. Tài xế đăng nhập ca (xe, chiều, lượt xuất bến) trước khi hành khách quẹt.”.<br>4.9. Đầu đọc gửi lại lần quẹt cũ vì mất mạng.<br>4.10. Hệ thống trả kết quả cũ, không mở thêm chuyến và không giữ thêm tiền.<br>4.11. A quẹt lên lần nữa ở một chuyến xe, tuyến hoặc ga khác khi chuyến cũ chưa quẹt xuống.<br>4.12. Hệ thống đóng chuyến cũ như một lần quên quẹt xuống rồi mở chuyến mới. |

Bảng 2.42. Kịch bản use case Quẹt thẻ xuống xe hoặc ra ga

| Tên use case | Quẹt thẻ xuống xe hoặc ra ga |
|---|---|
| Mô tả | Hành khách đưa mã QR vào đầu đọc khi xuống xe hoặc ra ga. Hệ thống đóng chuyến đang mở, ghi cự ly và chốt số tiền của chuyến. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách có một chuyến đang mở.<br>Đầu đọc đã được cấu hình ở màn “Cổng soát vé”: nhân viên bấm biểu tượng bánh răng, mở “Cấu hình máy quét”, chọn “Tuyến”, “Điểm đặt máy (ga / điểm dừng)”, “Thiết bị AFC” và “Chiều di chuyển”, rồi bấm “Xong”. |
| Hậu điều kiện | Chuyến được đóng với cự ly và số tiền cuối cùng. Chuyến được lưu để hành khách xem lại và để chia doanh thu. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi”, thẻ “Mã QR đi xe”.<br>2. Hệ thống hiện mã QR thẻ ảo của A cùng chuyến “Đang di chuyển”.<br>3. A đưa mã QR vào đầu đọc khi xuống xe buýt hoặc ra ga metro. Màn “Cổng soát vé” đang ở hướng “Xuống xe” hoặc “Ra ga”.<br>4. Hệ thống nhận ra thẻ, tìm chuyến đang mở của A và xác định điểm xuống. Với xe buýt trả bằng ví, hệ thống hoàn lại phần tiền giữ thừa, bằng số tiền đã giữ trừ cước của quãng đã đi theo công thức 3.000 + 450 × số km. Nếu cả chuyến nằm trong Vành đai 1 trên tuyến có trợ giá thì hệ thống hoàn đủ vì chuyến được miễn cước [5][6]. Với metro trả bằng ví, hệ thống trừ cước đúng một lần theo cặp ga, ví dụ ga 1 đến ga 2 của tuyến 2A là 8.595 đồng. Với vé thời gian, hệ thống không trừ ví. Hệ thống đóng chuyến, ghi cự ly bằng mét và gửi cho A một thông báo về cước của chuyến.<br>5. A xem “Kết quả tap-out” trên đầu đọc rồi xuống xe hoặc ra ga.<br>6. Hệ thống hiện “Tap-out thành công” kèm “Cước” và, với xe buýt, số tiền “Đã hoàn (không đi hết tuyến)”.<br>7. A mở lại màn thẻ.<br>8. Hệ thống hiện “Hành trình hoàn tất!” cùng “Biên lai chuyến đi”: số biên lai, tuyến, trạm lên, điểm xuống, thời gian, quãng đường, phương thức, “Tổng tiền vé” và nút “Tải biên lai”. |
| Luồng ngoại lệ | 3.1. A quên quẹt xuống khi xuống xe buýt.<br>3.2. Phần tiền đã giữ không được hoàn. Biên lai ghi “Không quẹt xuống · Tính đến cuối tuyến”, và khi A quẹt lên ở chuyến tiếp theo, hệ thống đóng chuyến quên quẹt và mở chuyến mới.<br>4.1. A không có chuyến đang mở.<br>4.2. Đầu đọc hiện “Tap-out thất bại” và từ chối lần quẹt xuống.<br>4.3. Đầu đọc không thuộc chuyến đang mở của A.<br>4.4. Hệ thống từ chối lần quẹt xuống.<br>4.5. Không có quy tắc giá nào áp dụng cho ngày đi của chuyến metro.<br>4.6. Hệ thống không tính được cước nên không trừ ví của A. |

**● Use case: Quản lý ca xe**

Biểu đồ chi tiết của use case Quản lý ca xe có tài xế là tác nhân. Đầu đọc đặt trên xe buýt chỉ biết xe đang chạy tuyến nào, chiều nào và đã đến điểm dừng nào khi tài xế mở ca. Hai use case con là Mở ca xe và Đóng ca xe. Use case Đóng ca xe chỉ đóng ca đang chạy nên không có bảng kịch bản riêng.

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

**● Use case: Xem lịch sử chuyến đi**

Biểu đồ chi tiết của use case Xem lịch sử chuyến đi có hành khách là tác nhân. Hành khách chỉ xem được chuyến của chính mình.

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
