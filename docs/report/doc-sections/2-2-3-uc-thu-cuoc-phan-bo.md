**● Use case: Trả cước chuyến đi**

Biểu đồ chi tiết của use case Trả cước chuyến đi mô tả phần tiền của một chuyến đi. Hành khách là tác nhân duy nhất, vì cả ba use case con chỉ chạy khi hành khách đưa mã QR vào đầu đọc ở cổng hoặc trên xe. Ba use case con là Tạm giữ cước khi lên xe buýt, Hoàn phần thừa khi xuống xe buýt và Trừ cước metro khi ra ga. Cả ba cần biết giá của chuyến, nên use case chính gọi chung use case Tính giá vé lượt. Use case Miễn cước buýt trong Vành đai 1 là phần mở rộng của Hoàn phần thừa khi xuống xe buýt. Nó chỉ chạy khi điểm lên và điểm xuống đều nằm trong Vành đai 1, xe buýt có trợ giá và chuyến đi nằm trong thời gian miễn cước từ ngày 01/07/2026 đến ngày 30/06/2027 [5][6]. Khi đó hệ thống hoàn toàn bộ số tiền đã giữ. Hành khách có vé thời gian còn hạn hoặc thuộc diện miễn vé thì không bị giữ hay trừ tiền ở cả ba use case.

Hình 2.16. Biểu đồ use case chi tiết Trả cước chuyến đi

Bảng 2.26. Kịch bản use case Tạm giữ và hoàn cước xe buýt

| Tên use case | Tạm giữ cước khi lên xe buýt và hoàn phần thừa khi xuống |
|---|---|
| Mô tả | Hành khách đi xe buýt bằng ví. Hệ thống giữ trước cước tính đến cuối tuyến khi hành khách lên xe, và hoàn lại phần thừa khi hành khách xuống. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách có thẻ ảo đang dùng và ví đang hoạt động.<br>- Số dư ví không thấp hơn số tiền phải giữ.<br>- Hành khách không có vé thời gian còn hạn. |
| Hậu điều kiện | Ví của hành khách bị trừ đúng cước của quãng đã đi. |
| Luồng sự kiện chính | 1. Hành khách A đưa mã QR thẻ ảo vào đầu đọc khi lên xe buýt.<br>2. Hệ thống tìm ra thẻ và ví của A, tính cước từ điểm lên đến cuối tuyến (use case Tính giá vé lượt), tạm giữ số tiền đó trong ví, mở một chuyến đi rồi cho A lên xe.<br>3. A đi 6 km rồi đưa mã QR vào đầu đọc khi xuống xe.<br>4. Hệ thống ghép lượt xuống với chuyến đang mở, tính cước thực của quãng đã đi là 5.700 đồng [1], hoàn lại phần chênh giữa số đã giữ và 5.700 đồng, rồi đóng chuyến và cho A xuống. |
| Luồng ngoại lệ | 2.1. Số dư ví của A thấp hơn số tiền phải giữ.<br>2.2. Hệ thống từ chối cho lên xe, báo cho A và không giữ tiền.<br>2.3. A có vé thời gian còn hạn hoặc thuộc diện miễn vé.<br>2.4. Hệ thống chỉ kiểm tra hạn hoặc quyền miễn vé, không giữ và không trừ tiền.<br>4.1. A không đưa mã QR khi xuống xe.<br>4.2. Hệ thống không hoàn tiền, và số tiền đã giữ là cước cuối cùng.<br>4.3. Chuyến nằm trọn trong Vành đai 1 trong thời gian miễn cước (use case Miễn cước buýt trong Vành đai 1).<br>4.4. Hệ thống hoàn toàn bộ số tiền đã giữ. |

Bảng 2.27. Kịch bản use case Trừ cước metro khi ra ga

| Tên use case | Trừ cước metro khi ra ga |
|---|---|
| Mô tả | Hành khách đi metro bằng ví. Hệ thống không giữ tiền khi vào ga và chỉ trừ cước một lần, đúng theo cặp ga, khi hành khách ra ga. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách có thẻ ảo đang dùng, ví đang hoạt động và số dư ít nhất bằng giá mở cửa của metro, tức 8.000 đồng [1]. |
| Hậu điều kiện | Ví của hành khách bị trừ đúng một lần theo cặp ga đã đi. |
| Luồng sự kiện chính | 1. Hành khách A đưa mã QR thẻ ảo vào đầu đọc khi vào ga 1 Cát Linh, tuyến 2A.<br>2. Hệ thống kiểm tra ví của A đang hoạt động và còn ít nhất 8.000 đồng, mở một chuyến đi mà không giữ tiền, rồi cho A vào ga.<br>3. A đến ga 2 La Thành và đưa mã QR vào đầu đọc khi ra ga.<br>4. Hệ thống xác định cặp ga vào và ra, lấy giá của cặp ga là 8.595 đồng [1], trừ đúng số tiền đó một lần, đóng chuyến rồi cho A ra ga. |
| Luồng ngoại lệ | 2.1. Ví của A bị khóa hoặc có dưới 8.000 đồng.<br>2.2. Hệ thống từ chối cho vào ga và không mở chuyến.<br>4.1. Không có quy tắc giá nào áp dụng cho ngày đi.<br>4.2. Hệ thống không tính được cước nên không trừ ví của A. |

**● Use case: Chạy phân bổ doanh thu vé**

Biểu đồ chi tiết của use case Chạy phân bổ doanh thu vé có nhân viên bù trừ là tác nhân. Một vé thời gian dùng chung cho nhiều tuyến, nên doanh thu của vé phải chia cho các tuyến mà hành khách đã đi, theo công thức chia doanh thu DTi của quyết định về vé liên thông [1]. Hai use case con là Phân bổ doanh thu vé thời gian và Xem kết quả phân bổ doanh thu. Cả hai cần giá mở cửa và giá một ki-lô-mét của từng phương thức, nên use case chính gọi chung use case Chọn quy tắc giá theo ngày. Use case Trừ phần hoàn ưu đãi là phần mở rộng của Phân bổ doanh thu vé thời gian. Nó chỉ chạy khi hành khách đã được hoàn tiền ưu đãi, và khi đó phần hoàn được trừ khỏi phần của đúng tháng đã tính. Việc phân bổ chạy cùng lúc với việc tạo kỳ bù trừ tháng, và việc tạo kỳ có use case riêng.

Hình 2.17. Biểu đồ use case chi tiết Chạy phân bổ doanh thu vé

Bảng 2.28. Kịch bản use case Phân bổ doanh thu vé thời gian

| Tên use case | Phân bổ doanh thu vé thời gian |
|---|---|
| Mô tả | Nhân viên bù trừ chạy việc chia doanh thu của các vé thời gian đã hết một cửa sổ tháng thành các dòng theo tuyến và theo tháng. Tổng các dòng bằng đúng giá vé. |
| Tác nhân | Nhân viên bù trừ. |
| Tiền điều kiện | - Nhân viên có quyền lập kỳ bù trừ.<br>- Có vé thời gian đã dùng và đã hết một cửa sổ tháng trong kỳ. |
| Hậu điều kiện | Mỗi cửa sổ tháng đến hạn có các dòng phân bổ theo tuyến, và kỳ bù trừ vẫn ở trạng thái nháp. |
| Luồng sự kiện chính | 1. Nhân viên bù trừ B mở màn hình kỳ bù trừ, chọn tháng cần chốt và bấm tạo kỳ.<br>2. Hệ thống tìm mọi cửa sổ tháng của vé thời gian đã kết thúc trong kỳ mà chưa được phân bổ. Với mỗi cửa sổ, hệ thống lấy các chuyến của vé trong cửa sổ, tính trọng số từng tuyến theo số lần lên xe và cự ly (use case Chọn quy tắc giá theo ngày), rồi chia phần giá của tháng đó cho các tuyến theo trọng số và làm tròn để tổng đúng bằng giá. Ví dụ vé 300.000 đồng có trọng số metro 651.200 và xe buýt 250.800 được chia thành 216.585 đồng và 83.415 đồng. Hệ thống tính kỳ để đưa các dòng phân bổ vào kỳ rồi báo "Đã mở kỳ, chạy phân bổ và tính kỳ thành công". |
| Luồng ngoại lệ | 2.1. Một phân bổ đã thuộc kỳ khác, có thể kỳ đó đã được duyệt.<br>2.2. Hệ thống bỏ qua phân bổ đó và không kéo nó sang kỳ này. Các phân bổ còn lại vẫn chạy tiếp.<br>2.3. Việc phân bổ hoặc tính kỳ chưa xong.<br>2.4. Hệ thống báo đã mở kỳ nhưng phân bổ hoặc tính kỳ chưa xong. B mở chi tiết kỳ và bấm "Tính kỳ" để chạy lại. |
