**● Use case: Dùng ví và nạp tiền**

Biểu đồ chi tiết của use case Dùng ví và nạp tiền mở rộng nhóm chức năng về ví của hành khách. Hành khách là tác nhân duy nhất. Bốn use case con là Nạp tiền vào ví, Xem số dư ví, Xem sao kê ví và Xem thống kê chi tiêu. Mọi use case con đều bắt đầu bằng việc mở ví của mình, nên use case Xem ví của tôi được gọi chung ở use case chính. Use case Đặt hoặc đổi mã PIN ví là phần mở rộng của Nạp tiền vào ví. Nó chỉ chạy khi hành khách chưa có mã PIN, vì hệ thống đòi mã PIN trước khi nạp tiền.

Hình 2.10. Biểu đồ use case chi tiết Dùng ví và nạp tiền

Bảng 2.20. Kịch bản use case Nạp tiền vào ví

| Tên use case | Nạp tiền vào ví |
|---|---|
| Mô tả | Hành khách nạp tiền vào ví bằng mã QR của cổng thanh toán ZaloPay. Tiền chỉ vào ví khi ZaloPay xác nhận đã thu tiền. |
| Tác nhân | Hành khách. Cổng thanh toán ZaloPay là hệ thống ngoài tham gia. |
| Tiền điều kiện | Hành khách đã đăng nhập và có ví đang hoạt động. |
| Hậu điều kiện | Số tiền hành khách nạp được cộng vào ví. |
| Luồng sự kiện chính | 1. Hành khách A mở màn hình Ví, chọn nạp tiền và nhập số tiền 100.000 đồng.<br>2. Hệ thống kiểm tra số tiền là số nguyên đồng, là bội số của 1.000 đồng và nằm trong giới hạn mỗi lần nạp, rồi yêu cầu A nhập mã PIN của ví.<br>3. A nhập mã PIN và xác nhận nạp.<br>4. Hệ thống kiểm tra mã PIN, tạo một yêu cầu nạp đang chờ thanh toán, rồi hiện mã QR của ZaloPay kèm đồng hồ đếm ngược thời gian quét mã.<br>5. A mở ứng dụng ZaloPay, quét mã QR và xác nhận thanh toán.<br>6. Hệ thống nhận kết quả thu tiền từ ZaloPay, cộng 100.000 đồng vào ví của A, rồi hiện "Nạp tiền thành công" cùng số dư ví hiện tại. |
| Luồng ngoại lệ | 1.1. Ví của A chưa có mã PIN.<br>1.2. Hệ thống hiện lời nhắc "Bạn cần thiết lập mã PIN trước khi nạp tiền" cùng nút "Thiết lập mã PIN ngay" (use case Đặt hoặc đổi mã PIN ví).<br>2.1. Số tiền để trống, không phải bội số của 1.000 đồng hoặc ngoài giới hạn mỗi lần nạp.<br>2.2. Hệ thống báo lỗi ngay trên ô nhập và không tạo yêu cầu nạp.<br>4.1. Mã PIN sai.<br>4.2. Hệ thống từ chối và không tạo yêu cầu nạp.<br>5.1. A không thanh toán trong thời hạn của mã QR.<br>5.2. Hệ thống báo "Mã QR đã hết hạn" và cho biết ví chưa được cộng tiền. A tạo mã mới để nạp tiếp và nhập lại mã PIN. |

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
| Luồng sự kiện chính | 1. Hành khách A mở màn hình thẻ của mình.<br>2. Hệ thống tải danh sách thẻ và số dư ví của A, thấy A có một thẻ ảo đang dùng, rồi hiện mã QR của thẻ cùng dòng "Sẵn sàng quét tại máy AFC".<br>3. A giữ màn hình mở và đưa mã QR vào đầu đọc ở cổng.<br>4. Hệ thống tự lấy mã mới cứ sau 30 giây. Mỗi mã chỉ có hiệu lực 30 giây, nên một mã chụp lại sẽ nhanh chóng hết dùng được. |
| Luồng ngoại lệ | 2.1. A chưa có thẻ ảo đang dùng.<br>2.2. Hệ thống hiện "Chưa có thẻ ảo đang dùng. Kích hoạt để nhận mã QR". Nếu căn cước của A đã được duyệt thì có nút "Kích hoạt thẻ ảo", còn nếu chưa thì hiện lời nhắc cần xác thực căn cước.<br>2.3. A bấm "Kích hoạt thẻ ảo" (use case Kích hoạt thẻ ảo).<br>2.4. Hệ thống gắn một thẻ ảo đang dùng cho ví của A rồi hiện mã QR. Mỗi tài khoản chỉ có một thẻ ảo hoặc thẻ chip đang dùng.<br>4.1. Thẻ của A bị khóa, báo mất hoặc hết hạn.<br>4.2. Hệ thống không cấp mã QR. |

**● Use case: Mua và quản lý vé thời gian**

Biểu đồ chi tiết của use case Mua và quản lý vé thời gian cũng chỉ có hành khách là tác nhân. Ba use case con là Mua vé thời gian, Hủy vé và nhận hoàn tiền, và Xem hóa đơn hoàn tiền. Cả ba đều dùng chung danh sách vé đã mua, nên use case Xem vé đã mua được gọi ở use case chính. Use case Mua vé thời gian có hai phần mở rộng. Xác thực căn cước công dân chỉ chạy khi căn cước của hành khách chưa được duyệt. Xin xét miễn, giảm giá vé chỉ chạy khi hành khách cho biết mình thuộc đối tượng miễn hoặc giảm giá vé.

Hình 2.12. Biểu đồ use case chi tiết Mua và quản lý vé thời gian

Bảng 2.22. Kịch bản use case Mua vé thời gian

| Tên use case | Mua vé thời gian |
|---|---|
| Mô tả | Hành khách chọn một vé thời gian dùng chung cho xe buýt và metro, thanh toán bằng ví và nhận vé. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập, có ví đang hoạt động và số dư không thấp hơn giá vé. |
| Hậu điều kiện | Hành khách có một vé ở trạng thái chờ kích hoạt, và vé bắt đầu tính thời hạn ở lần quẹt thẻ đầu tiên. |
| Luồng sự kiện chính | 1. Hành khách A mở màn hình Chọn thẻ vé, chọn vé tháng Buýt + Metro rồi bấm "Xem giá và tiếp tục".<br>2. Hệ thống kiểm tra căn cước của A đã được duyệt, rồi hỏi "Bạn có thuộc đối tượng được miễn, giảm giá vé không?".<br>3. A chọn "Không" và bấm "Tiếp tục".<br>4. Hệ thống tạo đơn hàng chờ thanh toán, chốt giá vé tháng thông thường là 500.000 đồng theo giá của ngày hôm nay [1], rồi hiện màn hình "Xác nhận đơn hàng" kèm ô nhập mã PIN.<br>5. A kiểm tra thông tin vé, nhập mã PIN của ví và bấm "Thanh toán bằng ví".<br>6. Hệ thống trừ 500.000 đồng từ ví của A, phát hành vé ở trạng thái "Chờ kích hoạt", rồi hiện "Mua vé thành công" cùng mã vé và thời hạn sử dụng. |
| Luồng ngoại lệ | 2.1. Căn cước của A chưa được duyệt.<br>2.2. Hệ thống mở bước "Xác thực căn cước công dân" (use case Xác thực căn cước công dân). Nếu hồ sơ đang chờ duyệt thì A vẫn mua được vé giá thường, còn vé ưu tiên và vé miễn phí cần hồ sơ đã duyệt.<br>3.1. A chọn "Có, tôi thuộc đối tượng miễn giảm".<br>3.2. Hệ thống chuyển sang bước xin xét miễn, giảm giá vé (use case Xin xét miễn, giảm giá vé).<br>5.1. Số dư ví của A thấp hơn giá vé.<br>5.2. Hệ thống từ chối thanh toán và không trừ tiền. Đơn hàng vẫn giữ nguyên để A thanh toán lại sau khi nạp thêm tiền. |

Bảng 2.23. Kịch bản use case Hủy vé và nhận hoàn tiền

| Tên use case | Hủy vé và nhận hoàn tiền |
|---|---|
| Mô tả | Hành khách hủy một vé chưa dùng và nhận lại đủ số tiền đã trả vào ví. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách có một vé ở trạng thái chờ kích hoạt, và doanh thu của vé chưa bắt đầu được phân bổ. |
| Hậu điều kiện | Vé bị hủy và số tiền đã trả được hoàn vào ví. |
| Luồng sự kiện chính | 1. Hành khách A mở mục "Vé của tôi", chọn Vé đã mua, chọn vé tháng chưa dùng và bấm "Hủy vé".<br>2. Hệ thống hỏi "Hủy vé này?" và cho biết "Vé sẽ bị hủy và 500.000đ được hoàn lại ngay vào ví của bạn".<br>3. A bấm "Hủy vé" để xác nhận.<br>4. Hệ thống hủy vé, hoàn 500.000 đồng vào ví của A rồi cập nhật danh sách vé. |
| Luồng ngoại lệ | 4.1. Vé đã được dùng, hoặc doanh thu của vé đã bắt đầu được phân bổ.<br>4.2. Hệ thống từ chối hủy và báo "Hủy vé thất bại". |
