Hành khách nhập điểm đi và điểm đến, hệ thống trả về tối đa ba hành trình đi bằng xe buýt và tàu điện, kèm cước, thời gian ước tính và hướng dẫn từng bước. Chức năng này chỉ đọc dữ liệu: nó không ghi sổ cái, không đổi số dư, vé hay giá. Use case Gợi ý hành trình luôn gọi hai use case: Chọn điểm đi và điểm đến, vì không có hai điểm này thì không có gì để tìm; và Tính cước các chặng, vì mỗi hành trình đều phải hiện cước. Ba use case mở rộng là Cá nhân hóa theo vé và ví, Không tìm thấy hành trình và Xem thông tin lộ trình, mỗi use case chỉ chạy khi điều kiện của nó xảy ra. Use case Chọn điểm đi và điểm đến có hai use case mở rộng là Tìm địa chỉ, dùng dịch vụ tìm địa chỉ bên ngoài làm tác nhân hệ thống, và Dùng vị trí của tôi. Hành khách cũng có thể chọn điểm trên bản đồ hoặc chọn một trạm theo tên, hai cách này không cần use case riêng.

Hình 3.10. Biểu đồ use case chi tiết chức năng gợi ý hành trình

Bảng 3.19. Kịch bản use case gợi ý hành trình

| Tên use case | Gợi ý hành trình |
|---|---|
| Mô tả | Cho phép hành khách tìm các hành trình xe buýt và tàu điện từ điểm đi đến điểm đến, xếp theo mức phù hợp, kèm cước và thời gian ước tính. |
| Tác nhân | Hành khách. Khách chưa đăng nhập cũng dùng được. |
| Tiền điều kiện | Hành khách mở trang Tìm đường. Không cần đăng nhập. |
| Hậu điều kiện | Hành khách thấy tối đa ba phương án, trong đó một phương án đánh dấu Gợi ý cho bạn. Hệ thống không ghi dòng sổ cái nào, không đổi số dư, vé hay giá, và không lưu lịch sử gợi ý. |
| Luồng sự kiện chính | 1. Hành khách chọn điểm đi và điểm đến (use case Chọn điểm đi và điểm đến).<br>2. Hành khách bấm Tìm đường.<br>3. Hệ thống tìm các trạm gần mỗi điểm: quét trong 500 m, nếu không có trạm nào thì quét trong 1.000 m, mỗi lần lấy tối đa 7 trạm gần nhất.<br>4. Hệ thống dựng các hành trình gồm chặng đi bộ, xe buýt và tàu điện, với tối đa hai lần chuyển tuyến. Hai trạm chỉ nối được khi cách nhau tối đa 200 m.<br>5. Hệ thống tính cước từng chặng xe bằng công thức cước chung của hệ thống và cộng thành tổng cước (use case Tính cước các chặng). Chuyển giữa xe buýt và tàu điện không được giảm cước.<br>6. Hệ thống giữ các hành trình không bị hành trình khác hơn ở cả ba mặt: thời gian, cước và số lần chuyển, rồi xếp hạng.<br>7. Hệ thống trả về tối đa ba phương án, đánh dấu một phương án Gợi ý cho bạn. Chặng đi bộ ghi mét và số phút ước tính. |
| Luồng ngoại lệ | 1.1. Điểm đi trùng điểm đến, hoặc một điểm thiếu thông tin cần có.<br>1.2. Hệ thống từ chối với lỗi dữ liệu đầu vào.<br>1.3. Trạm được chọn theo tên không còn tồn tại.<br>1.4. Hệ thống báo không tìm thấy trạm.<br>3.1. Không có trạm nào trong 1.000 m quanh điểm đi hoặc điểm đến, hoặc hai nhóm trạm không nối được với nhau (use case Không tìm thấy hành trình).<br>3.2. Hệ thống trả danh sách rỗng kèm lý do.<br>5.1. Hành khách đã đăng nhập (use case Cá nhân hóa theo vé và ví). |

Bảng 3.20. Kịch bản use case chọn điểm đi và điểm đến

| Tên use case | Chọn điểm đi và điểm đến |
|---|---|
| Mô tả | Cho phép hành khách xác định điểm đi và điểm đến bằng địa chỉ, vị trí của mình, một điểm trên bản đồ hoặc một trạm có sẵn. |
| Tác nhân | Hành khách. Tác nhân hệ thống: dịch vụ tìm địa chỉ (OpenStreetMap), chỉ dùng khi hành khách gõ địa chỉ. |
| Tiền điều kiện | Hành khách đang ở trang Tìm đường. |
| Hậu điều kiện | Điểm đi và điểm đến đã chọn, mỗi điểm hiện một chấm ghim trên bản đồ. Vị trí của hành khách chỉ dùng trong yêu cầu hiện tại, không lưu ở máy chủ. |
| Luồng sự kiện chính | 1. Hành khách bấm ô điểm đi (hoặc điểm đến), hệ thống mở hộp thoại ba thẻ: Địa chỉ, Bản đồ, Điểm dừng.<br>2. Hành khách chọn một điểm: bấm lên bản đồ, hoặc chọn một trạm trong danh sách có ô lọc theo tên.<br>3. Hệ thống đóng hộp thoại, ghi nhãn điểm đã chọn vào ô và thả chấm ghim A hoặc B lên bản đồ của trang.<br>4. Hành khách lặp lại cho điểm còn lại. Mỗi lần chọn, hệ thống nhớ tối đa 8 điểm gần đây trong trình duyệt của chính hành khách. |
| Luồng ngoại lệ | 2.1. Hành khách gõ một địa chỉ ở thẻ Địa chỉ (use case Tìm địa chỉ).<br>2.2. Hệ thống gửi địa chỉ đã gõ tới dịch vụ tìm địa chỉ và hiện các kết quả để chọn. Hệ thống không gửi định danh của hành khách.<br>2.3. Địa chỉ không có trong kết quả: hệ thống hiện nút chọn vị trí chính xác trên bản đồ. Khi dịch vụ tắt, lỗi hoặc không thấy, hệ thống nêu đúng lý do.<br>2.4. Hành khách chọn Vị trí của tôi ở điểm đi (use case Dùng vị trí của tôi).<br>2.5. Trình duyệt hỏi quyền định vị. Bị từ chối, hết thời gian hoặc trang không mở bằng HTTPS thì hệ thống báo đúng lý do. Vị trí gần đúng quá 3.000 m hoặc nằm ngoài Hà Nội thì hệ thống cảnh báo. |

Bảng 3.21. Kịch bản use case cá nhân hóa theo vé và ví

| Tên use case | Cá nhân hóa theo vé và ví |
|---|---|
| Mô tả | Cho phép hệ thống điều chỉnh cước hiển thị và thứ hạng của các hành trình theo vé thời gian đang dùng được và số dư ví của hành khách đã đăng nhập. |
| Tác nhân | Hành khách đã đăng nhập. |
| Tiền điều kiện | Hành khách đã đăng nhập và đã bấm Tìm đường. |
| Hậu điều kiện | Thứ hạng và cước hiển thị đã điều chỉnh. Hệ thống không ghi vé, ví hay sổ cái. |
| Luồng sự kiện chính | 1. Hệ thống kiểm tra hành khách có vé thời gian dùng được tại thời điểm khởi hành hay không, bằng một phép đọc không ghi vào vé.<br>2. Có vé dùng được: cước các chặng nằm trong phạm vi vé hiện 0 đồng, và khi xếp hạng cước biên bằng 0. Cả ba vé mẫu của hệ thống đều đi được xe buýt lẫn tàu điện.<br>3. Hệ thống đọc số dư ví. Số dư dưới 20.000 đồng được coi là ví thấp, và hệ số của cước trong xếp hạng tăng 1,5 lần.<br>4. Số dư thấp hơn cước của hành trình: hệ thống hiện cảnh báo nhưng không chặn. |
| Luồng ngoại lệ | 1.1. Khách chưa đăng nhập.<br>1.2. Hệ thống dùng thang điểm chung, không cá nhân hóa. Hệ thống không cá nhân hóa theo tuổi. |

Bảng 3.22. Kịch bản use case không tìm thấy hành trình

| Tên use case | Không tìm thấy hành trình |
|---|---|
| Mô tả | Cho phép hệ thống báo rõ lý do khi không dựng được hành trình nào. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã bấm Tìm đường với hai điểm hợp lệ. |
| Hậu điều kiện | Hành khách thấy danh sách trống kèm một trong ba lý do. Hệ thống không ghi gì. |
| Luồng sự kiện chính | 1. Hệ thống quét trạm quanh điểm đi và điểm đến.<br>2. Không có trạm nào quanh điểm đi trong 1.000 m: lý do là không có trạm gần điểm đi.<br>3. Không có trạm nào quanh điểm đến trong 1.000 m: lý do là không có trạm gần điểm đến.<br>4. Có trạm ở cả hai đầu nhưng không có đường nối trong giới hạn hai lần chuyển tuyến: lý do là hai khu vực chưa nối được với nhau.<br>5. Hệ thống trả danh sách rỗng kèm lý do và giao diện hiển thị lý do đó. |
| Luồng ngoại lệ | Không có. |

Bảng 3.23. Kịch bản use case xem thông tin lộ trình

| Tên use case | Xem thông tin lộ trình |
|---|---|
| Mô tả | Cho phép hành khách mở một phương án để xem từng bước đi: lên xe hay tàu nào, ở đâu, xuống đâu và cước từng chặng. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hệ thống đã trả ít nhất một phương án. |
| Hậu điều kiện | Hành khách thấy bản đồ vẽ đường đi qua các điểm dừng, tổng quãng đường và danh sách bước đánh số. Hệ thống không ghi gì. |
| Luồng sự kiện chính | 1. Hành khách chọn một phương án trong danh sách kết quả.<br>2. Hệ thống hiện danh sách bước đánh số. Với mỗi chặng xe, bước ghi tuyến cần lên (ví dụ Bus 01), ga hoặc trạm lên, hướng đi, số điểm dừng đi qua cùng quãng đường và thời gian, ga hoặc trạm xuống, thời gian chờ và cước.<br>3. Với chặng đi bộ, bước ghi đi bộ tới ga hoặc trạm nào, hoặc tới nơi cần đến, kèm mét và số phút ước tính.<br>4. Với chặng xe buýt, hệ thống nhắc quẹt thẻ khi xuống. Cước hiển thị là cước thực đến điểm xuống, không phải số tiền tạm giữ đến cuối tuyến. |
| Luồng ngoại lệ | 2.1. Hai đoạn đi bộ liền nhau ở cuối hành trình.<br>2.2. Hệ thống gộp thành một đoạn đi bộ từ trạm xuống xe tới đích. |
