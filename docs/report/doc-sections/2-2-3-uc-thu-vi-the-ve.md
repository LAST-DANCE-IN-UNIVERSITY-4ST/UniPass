**● Use case: Dùng ví và nạp tiền**

Biểu đồ chi tiết của use case Dùng ví và nạp tiền mở rộng nhóm chức năng về ví của hành khách. Hành khách là tác nhân duy nhất. Bốn use case con là Nạp tiền vào ví, Xem số dư ví, Xem sao kê ví và Xem thống kê chi tiêu. Mọi use case con đều bắt đầu bằng việc mở ví của mình, nên use case Xem ví của tôi được gọi chung ở use case chính. Use case Đặt hoặc đổi mã PIN ví là phần mở rộng của Nạp tiền vào ví. Nó chỉ chạy khi hành khách chưa có mã PIN, vì hệ thống đòi mã PIN trước khi nạp tiền.

Hình 2.10. Biểu đồ use case chi tiết Dùng ví và nạp tiền

Bảng 2.20. Kịch bản use case Nạp tiền vào ví

| Tên use case | Nạp tiền vào ví |
|---|---|
| Mô tả | Hành khách nạp tiền vào ví bằng mã QR của cổng thanh toán ZaloPay. Tiền chỉ vào ví khi ZaloPay xác nhận đã thu tiền. |
| Tác nhân | Hành khách. Cổng thanh toán ZaloPay là hệ thống ngoài tham gia. |
| Tiền điều kiện | - Hành khách đã đăng nhập và có ví đang hoạt động.<br>- Ví đã có mã PIN 6 số.<br>- Kênh nạp tiền qua ZaloPay đang bật. |
| Hậu điều kiện | Số tiền hành khách nạp được cộng vào ví. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Ví”.<br>2. Hệ thống hiện màn “Ví” gồm số dư, khoản “Đang tạm giữ”, nút “Nạp tiền” và hai thẻ “Giao dịch”, “Nạp tiền”.<br>3. A bấm nút “Nạp tiền”.<br>4. Hệ thống mở màn “Nạp tiền vào ví” gồm ô “Nhập số tiền cần nạp”, các số tiền gợi ý 50.000, 100.000, 200.000 và 500.000 đồng, nút “Nạp tiền” và danh sách “Đơn nạp đang chờ thanh toán” nếu có.<br>5. A bấm số tiền gợi ý 100.000 đồng rồi bấm nút “Nạp tiền”.<br>6. Hệ thống kiểm tra số tiền là số nguyên đồng, từ 10.000 đến 20.000.000 đồng mỗi lần và là bội số của 1.000 đồng, rồi mở bước “Xác nhận bằng mã PIN” kèm dòng “Nhập mã PIN để xác nhận nạp 100.000đ vào ví.”.<br>7. A nhập mã PIN 6 số rồi bấm “Xác nhận nạp tiền”.<br>8. Hệ thống kiểm tra mã PIN, tạo một yêu cầu nạp đang chờ thanh toán và mở màn mã QR của ZaloPay. Màn này có mã QR, dòng “Thời gian quét mã QR để thanh toán còn” cùng đồng hồ đếm ngược, “Mã giao dịch” kèm nút sao chép, ba bước hướng dẫn “Mở ứng dụng ZaloPay”, “Trong app, chọn Thanh Toán và quét mã này”, “Xác nhận thanh toán ở ứng dụng”, dòng “Đang chờ thanh toán...”, nút “Tôi đã thanh toán” và nút “Về ví”.<br>9. A mở ứng dụng ZaloPay, quét mã QR và xác nhận thanh toán.<br>10. Hệ thống nhận kết quả thu tiền từ ZaloPay, cộng 100.000 đồng vào ví của A và chuyển màn mã QR sang biên lai.<br>11. A xem biên lai “Giao dịch thành công” gồm thời gian, mã giao dịch, loại “Nạp tiền vào ví”, số dư sau giao dịch, rồi bấm “Tải biên lai PDF” nếu cần và bấm “Hoàn tất”.<br>12. Hệ thống đưa A về màn “Ví” với số dư mới và dòng nạp tiền ở thẻ “Giao dịch”. |
| Luồng ngoại lệ | 4.1. Ví của A chưa có mã PIN.<br>4.2. Màn hình hiện “Bạn cần thiết lập mã PIN trước khi nạp tiền” và nút “Thiết lập mã PIN ngay” để mở màn “Thiết lập mã PIN ví”. Mã PIN gồm đúng 6 chữ số (use case Đặt hoặc đổi mã PIN ví).<br>4.3. Kênh nạp tiền đang tắt.<br>4.4. Màn hình hiện “Nạp tiền hiện chưa khả dụng. Vui lòng thử lại sau.”.<br>5.1. Số tiền để trống, dưới 10.000 đồng, trên 20.000.000 đồng hoặc không là bội số của 1.000 đồng.<br>5.2. Ô nhập báo “Vui lòng nhập số tiền cần nạp”, “Số tiền nạp tối thiểu là 10.000đ”, “Số tiền nạp tối đa là 20.000.000đ mỗi lần” hoặc “Số tiền nạp phải là bội số của 1.000đ”, và hệ thống không tạo yêu cầu nạp.<br>7.1. Mã PIN sai.<br>7.2. Hệ thống báo “Mã PIN không đúng” và không tạo yêu cầu nạp. Nếu A nhập sai nhiều lần, hệ thống báo “Mã PIN đã bị khóa tạm thời do nhập sai nhiều lần, vui lòng thử lại sau”.<br>7.3. ZaloPay không tạo được đơn.<br>7.4. Hệ thống báo “Cổng ZaloPay không tạo được đơn nạp” và ví chưa được cộng tiền.<br>9.1. A bấm “Tôi đã thanh toán” khi ZaloPay chưa báo thu tiền.<br>9.2. Hệ thống hiện “Chưa thấy thanh toán. Thử lại sau vài giây.”.<br>9.3. A không thanh toán trong thời hạn của mã QR.<br>9.4. Hệ thống hiện “Mã QR đã hết hạn. Tạo một lần nạp mới.” và ví chưa được cộng tiền. Nếu A rời màn mã QR sớm thì đơn vẫn giữ đến hết giờ, và A tiếp tục từ “Đơn nạp đang chờ thanh toán” bằng nút “Tiếp tục thanh toán”. |

**● Use case: Dùng thẻ và mã QR**

Biểu đồ chi tiết của use case Dùng thẻ và mã QR có hai tác nhân. Hành khách dùng thẻ ảo của mình. Người xin thẻ vật lý là người chưa dùng ứng dụng, chỉ gửi yêu cầu xin cấp thẻ chip và không cần đăng nhập. Bốn use case con là Kích hoạt thẻ ảo, Xem mã QR thẻ ảo, Khóa hoặc báo mất thẻ và Xin cấp thẻ vật lý. Mọi chức năng về thẻ bắt đầu từ danh sách thẻ của hành khách, nên use case Xem danh sách thẻ của tôi được gọi chung ở use case chính. Use case Kích hoạt thẻ ảo là phần mở rộng của Xem mã QR thẻ ảo. Nó chỉ chạy khi hành khách chưa có thẻ ảo đang dùng, và khi đó màn hình mời hành khách kích hoạt để nhận mã QR.

Hình 2.11. Biểu đồ use case chi tiết Dùng thẻ và mã QR

Bảng 2.21. Kịch bản use case Xem mã QR thẻ ảo

| Tên use case | Xem mã QR thẻ ảo |
|---|---|
| Mô tả | Hành khách mở mã QR của thẻ ảo để đưa vào đầu đọc ở cổng khi lên xe hoặc vào ga. Mã QR đổi sau mỗi 30 giây. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập và có ví đang hoạt động. |
| Hậu điều kiện | Màn hình hiện mã QR còn hiệu lực của thẻ ảo đang dùng. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi” và chọn thẻ “Mã QR đi xe”.<br>2. Hệ thống tải thẻ và số dư ví của A rồi hiện màn thẻ ảo: mã QR của thẻ đang dùng, dòng “Sẵn sàng quét tại máy AFC”, bốn số cuối của thẻ, số dư ví kèm nút “Ẩn số dư” hoặc “Hiện số dư”, và dòng “QR tự làm mới; hết hạn sau 30 giây.”. Nếu A có vé thời gian, màn còn hiện “Vé dùng để quẹt” với ngày bắt đầu, ngày hết hạn và thời gian còn lại.<br>3. A giữ màn hình mở và đưa mã QR vào đầu đọc ở cổng.<br>4. Hệ thống tự lấy mã mới cứ sau 30 giây. Mỗi mã chỉ có hiệu lực 30 giây, nên một mã chụp lại sẽ nhanh chóng hết dùng được.<br>5. Khi cần đưa mã cho cổng thử, A bấm “Sao chép mã cho cổng”.<br>6. Hệ thống sao chép mã QR hiện tại và báo “Đã sao chép mã QR.”. |
| Luồng ngoại lệ | 2.1. A chưa có tài khoản liên thông.<br>2.2. Màn hình hiện “Chưa có tài khoản liên thông. Nạp ví hoặc mua vé trước.”.<br>2.3. A chưa có thẻ ảo đang dùng.<br>2.4. Màn hình hiện “Chưa có thẻ ảo đang dùng. Kích hoạt để nhận mã QR.” cùng nút “Kích hoạt thẻ ảo”. Nếu căn cước của A chưa được duyệt thì màn nhắc xác thực căn cước trước.<br>2.5. A bấm “Kích hoạt thẻ ảo” (use case Kích hoạt thẻ ảo).<br>2.6. Hệ thống gắn một thẻ ảo đang dùng cho ví của A rồi hiện mã QR. Mỗi tài khoản chỉ có một thẻ ảo hoặc thẻ chip đang dùng.<br>2.7. Hệ thống không lấy được mã.<br>2.8. Màn hình hiện “Không lấy được mã QR.”. Thẻ bị khóa, báo mất hoặc hết hạn cũng không được cấp mã. |

**● Use case: Mua và quản lý vé thời gian**

Biểu đồ chi tiết của use case Mua và quản lý vé thời gian cũng chỉ có hành khách là tác nhân. Ba use case con là Mua vé thời gian, Hủy vé và nhận hoàn tiền, và Xem hóa đơn hoàn tiền. Cả ba đều dùng chung danh sách vé đã mua, nên use case Xem vé đã mua được gọi ở use case chính. Use case Mua vé thời gian có hai phần mở rộng. Xác thực căn cước công dân chỉ chạy khi căn cước của hành khách chưa được duyệt. Xin xét miễn, giảm giá vé chỉ chạy khi hành khách cho biết mình thuộc đối tượng miễn hoặc giảm giá vé.

Hình 2.12. Biểu đồ use case chi tiết Mua và quản lý vé thời gian

Bảng 2.22. Kịch bản use case Mua vé thời gian

| Tên use case | Mua vé thời gian |
|---|---|
| Mô tả | Hành khách chọn một vé thời gian dùng chung cho xe buýt và metro, thanh toán bằng ví và nhận vé. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách đã đăng nhập và có ví đang hoạt động.<br>- Ví đã có mã PIN và số dư không thấp hơn giá vé. |
| Hậu điều kiện | Hành khách có một vé ở trạng thái chờ kích hoạt, và vé bắt đầu tính thời hạn ở lần quẹt thẻ đầu tiên. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Trang chủ” và đi đến phần “Mua vé”.<br>2. Hệ thống hiện bộ chọn “Chọn thẻ vé” gồm các thẻ vé ngày, tuần, tháng dùng cho “Buýt + Metro”, thẻ “Hay dùng” được đánh dấu, và nút “Xem giá và tiếp tục”. Thanh các bước phía trên gồm “Chọn loại vé”, “Căn cước”, “Miễn giảm”, “Ảnh khuôn mặt”, “Xác nhận & thanh toán”.<br>3. A chọn vé tháng rồi bấm “Xem giá và tiếp tục”.<br>4. Hệ thống thấy căn cước của A đã được duyệt nên bỏ qua bước “Căn cước”, và hiện bước “Miễn giảm” với câu hỏi “Bạn có thuộc đối tượng được miễn, giảm giá vé không?” cùng hai lựa chọn “Không” và “Có, tôi thuộc đối tượng miễn giảm”.<br>5. A chọn “Không” rồi bấm “Tiếp tục”.<br>6. Hệ thống tạo đơn hàng chờ thanh toán, chốt giá vé tháng thông thường theo giá của ngày hôm nay, rồi hiện bước “Xác nhận & thanh toán” với “Xác nhận đơn hàng”: loại vé, “Số tiền cần trả” là 500.000 đồng [16], “Thông tin vé” (“Thời hạn vé được tính từ lần quẹt đầu tiên”), “Điều kiện sử dụng”, “Căn cứ pháp lý”, ô “Nhập mã PIN ví để thanh toán”, nút “Thanh toán bằng ví” và nút “Chọn lại”.<br>7. A kiểm tra thông tin vé, nhập mã PIN của ví rồi bấm “Thanh toán bằng ví”.<br>8. Hệ thống trừ 500.000 đồng từ ví của A, phát hành vé ở trạng thái “Chờ kích hoạt” và hiện màn “Mua vé thành công”: “Vé của bạn” với mã vé và thời hạn “Tính từ lần quẹt đầu tiên”, “Thông tin thanh toán” (mã đơn hàng, hình thức “Ví UniPass”, giá niêm yết, “Đã thanh toán”, số dư ví còn lại) và “Bước tiếp theo” gồm ba việc cần làm.<br>9. A bấm “Mở mã QR để đi”.<br>10. Hệ thống mở màn “Vé của tôi” ở thẻ “Mã QR đi xe” và hiện mã QR để quẹt. |
| Luồng ngoại lệ | 4.1. Căn cước của A chưa được duyệt.<br>4.2. Hệ thống mở bước “Xác thực căn cước công dân” kèm dòng “Thông tin căn cước dùng để xác nhận chủ thẻ và xét miễn, giảm giá vé.” (use case Xác thực căn cước công dân). Nếu hồ sơ đang chờ duyệt, màn hiện “Hồ sơ đang chờ duyệt. Bạn vẫn mua được vé giá thường. Vé ưu tiên và vé miễn phí cần hồ sơ đã duyệt.”.<br>5.1. A chọn “Có, tôi thuộc đối tượng miễn giảm”.<br>5.2. Hệ thống chuyển sang bước xin xét miễn, giảm giá vé (use case Xin xét miễn, giảm giá vé). Khi có hồ sơ đang chờ, hệ thống hiện thêm bước “Ảnh khuôn mặt” (“Tải ảnh chân dung rõ mặt, nhìn thẳng, đủ sáng.”, tối đa 3 ảnh, mỗi ảnh không quá 5 MB).<br>7.1. Ví của A chưa có mã PIN.<br>7.2. Hệ thống hiện “Ví của bạn chưa có mã PIN. Tạo mã PIN 6 số ngay bên dưới để thanh toán.”.<br>7.3. Số dư ví của A thấp hơn giá vé.<br>7.4. Hệ thống hiện “Số dư ví không đủ để thanh toán” cùng nút “Nạp tiền vào ví”, không trừ tiền. Đơn hàng vẫn giữ nguyên để A thanh toán lại sau khi nạp thêm tiền. |

Bảng 2.23. Kịch bản use case Hủy vé và nhận hoàn tiền

| Tên use case | Hủy vé và nhận hoàn tiền |
|---|---|
| Mô tả | Hành khách hủy một vé chưa dùng và nhận lại đủ số tiền đã trả vào ví. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách có một vé ở trạng thái chờ kích hoạt, và doanh thu của vé chưa bắt đầu được phân bổ. |
| Hậu điều kiện | Vé bị hủy và số tiền đã trả được hoàn vào ví. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi”.<br>2. Hệ thống hiện màn “Vé của tôi” với hai thẻ “Mã QR đi xe” và “Vé đã mua”.<br>3. A chọn thẻ “Vé đã mua”.<br>4. Hệ thống hiện nút “Mua vé khác” và danh sách vé chia nhóm “Đang dùng” và “Đã hết hạn”. Mỗi vé có mã vé, ngày mua, thời gian “Còn lại” và nút “Hủy vé”.<br>5. A bấm “Hủy vé” ở vé tháng chưa dùng.<br>6. Hệ thống hiện hộp xác nhận “Hủy vé này?” kèm dòng “Vé sẽ bị hủy và 500.000đ được hoàn lại ngay vào ví của bạn.” và hai nút “Hủy vé”, “Hủy”.<br>7. A bấm “Hủy vé” trong hộp xác nhận.<br>8. Hệ thống hủy vé, hoàn 500.000 đồng vào ví của A rồi cập nhật danh sách vé. |
| Luồng ngoại lệ | 6.1. A bấm “Hủy” trong hộp xác nhận.<br>6.2. Hệ thống đóng hộp và không đổi gì.<br>7.1. Vé đã được dùng, hoặc doanh thu của vé đã bắt đầu được phân bổ.<br>7.2. Hệ thống từ chối hủy và hiện “Hủy vé thất bại” hoặc lý do từ chối. Vé giữ nguyên. |
