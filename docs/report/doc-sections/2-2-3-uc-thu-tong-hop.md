Phân hệ Thu lo phần tiền vào của hệ thống: ví của hành khách, thẻ và mã QR, giá vé, vé thời gian, cước từng chuyến đi và việc chia doanh thu của vé thời gian. Bảng dưới đây liệt kê các use case của phân hệ, xếp theo sáu nhóm chức năng của biểu đồ tổng quan. Mỗi use case ghi tác nhân bắt đầu nó và tình trạng xây dựng theo mã nguồn hiện tại.

Bảng 2.25. Danh sách use case của phân hệ Thu

| STT | Nhóm chức năng | Use case | Tác nhân chính | Trạng thái |
|---|---|---|---|---|
| 1 | Dùng ví và nạp tiền | Xem ví của tôi | Hành khách | Đã xây dựng |
| 2 | Dùng ví và nạp tiền | Xem số dư ví | Hành khách | Đã xây dựng |
| 3 | Dùng ví và nạp tiền | Đặt hoặc đổi mã PIN ví | Hành khách | Đã xây dựng |
| 4 | Dùng ví và nạp tiền | Nạp tiền vào ví | Hành khách | Đã xây dựng |
| 5 | Dùng ví và nạp tiền | Xem sao kê ví | Hành khách | Đã xây dựng |
| 6 | Dùng ví và nạp tiền | Xem thống kê chi tiêu | Hành khách | Đã xây dựng |
| 7 | Dùng thẻ và mã QR | Xem danh sách thẻ của tôi | Hành khách | Đã xây dựng |
| 8 | Dùng thẻ và mã QR | Kích hoạt thẻ ảo | Hành khách | Đã xây dựng |
| 9 | Dùng thẻ và mã QR | Xem mã QR thẻ ảo, đổi mỗi 30 giây | Hành khách | Đã xây dựng |
| 10 | Dùng thẻ và mã QR | Khóa hoặc báo mất thẻ | Hành khách | Đã xây dựng ở máy chủ, chưa có màn hình |
| 11 | Dùng thẻ và mã QR | Xin cấp thẻ vật lý | Người xin thẻ vật lý | Đã xây dựng ở máy chủ, chưa có màn hình |
| 12 | Tra giá vé lượt | Tính giá vé lượt | Hành khách | Đã xây dựng |
| 13 | Tra giá vé lượt | Xem căn cứ pháp lý của giá vé | Hành khách | Đã xây dựng |
| 14 | Mua và quản lý vé thời gian | Mua vé thời gian | Hành khách | Đã xây dựng |
| 15 | Mua và quản lý vé thời gian | Xem vé đã mua | Hành khách | Đã xây dựng |
| 16 | Mua và quản lý vé thời gian | Hủy vé và nhận hoàn tiền | Hành khách | Đã xây dựng |
| 17 | Mua và quản lý vé thời gian | Xem hóa đơn hoàn tiền | Hành khách | Đã xây dựng |
| 18 | Trả cước chuyến đi | Tạm giữ cước khi lên xe buýt | Hành khách (quẹt thẻ) | Đã xây dựng |
| 19 | Trả cước chuyến đi | Hoàn phần thừa khi xuống xe buýt | Hành khách (quẹt thẻ) | Đã xây dựng |
| 20 | Trả cước chuyến đi | Trừ cước metro một lần khi ra ga | Hành khách (quẹt thẻ) | Đã xây dựng |
| 21 | Chạy phân bổ doanh thu vé | Phân bổ doanh thu vé thời gian | Nhân viên bù trừ | Đã xây dựng |

Phân hệ Thu có 21 use case. Có 19 use case đã xây dựng đầy đủ, gồm cả phần máy chủ và màn hình. Hai use case là Khóa hoặc báo mất thẻ và Xin cấp thẻ vật lý đã có phần xử lý ở máy chủ nhưng chưa có màn hình cho người dùng.

**● Use case: Tính giá vé lượt**

Use case Tính giá vé lượt trả lời câu hỏi "chuyến này giá bao nhiêu". Câu hỏi này luôn bắt đầu từ một việc của hành khách. Hành khách quẹt thẻ khi lên xe hoặc vào ga, quẹt thẻ khi xuống xe hoặc ra ga, hoặc mở chức năng xem gợi ý hành trình. Hệ thống chuyến đi và hệ thống gợi ý hành trình nhận thao tác đó và hỏi giá từ bốn thông tin: phương thức, cách trả tiền, cự ly và ngày đi.

Trong biểu đồ, Hành khách là tác nhân chính. Ba use case đầu là ba việc hành khách làm, và cả ba đều gọi use case Tính giá vé lượt. Use case này gọi tiếp hai use case dùng chung với các chức năng khác: Chọn quy tắc giá theo ngày, và Tính số tiền theo công thức. Các trường hợp lỗi không tách thành use case riêng mà nằm trong luồng ngoại lệ của bảng kịch bản, vì chúng không thêm chức năng nào cho hành khách.

Hình 2.9. Biểu đồ use case chi tiết Tính giá vé lượt

Bảng 2.19. Kịch bản use case Tính giá vé lượt

| Tên use case | Tính giá vé lượt |
|---|---|
| Mô tả | Hành khách đi một chuyến bằng thẻ, ví của hành khách bị trừ đúng cước của chuyến theo công thức của Quyết định 3316/QĐ-UBND [16]. |
| Tác nhân | Hành khách. Hệ thống chuyến đi nhận lượt quẹt thẻ và hỏi giá. |
| Tiền điều kiện | - Hành khách có ví đang hoạt động, số dư ít nhất 8.000 đồng khi đi metro.<br>- Bảng giá có quy tắc đang áp dụng cho ngày đi. |
| Hậu điều kiện | Hành khách đi hết chuyến và ví được trừ đúng cước của chuyến. |
| Luồng sự kiện chính | 1. Hành khách A quẹt thẻ khi vào ga 1 Cát Linh, tuyến metro 2A.<br>2. Hệ thống ghi lượt vào, hỏi giá với cự ly 0 mét để biết mức tối thiểu là 8.000 đồng, kiểm tra ví của A đủ mức này, mở một chuyến đi mà không giữ tiền, rồi cho A qua cổng.<br>3. Hành khách A đi đến ga 2 La Thành và quẹt thẻ khi ra ga.<br>4. Hệ thống xác định ga vào và ga ra, chọn quy tắc giá của ngày đi (use case Chọn quy tắc giá theo ngày), tính cước của hai ga là 8.595 đồng (use case Tính số tiền theo công thức) [16], trừ ví của A một lần, đóng chuyến đi rồi cho A ra cổng. |
| Luồng ngoại lệ | 2.1. Ví của hành khách bị khóa hoặc số dư dưới 8.000 đồng.<br>2.2. Hệ thống từ chối lượt vào, không mở chuyến đi và không trừ tiền.<br>4.1. Không có quy tắc giá nào áp dụng cho ngày đi.<br>4.2. Hệ thống không tính được cước, không ghi lượt ra và không trừ ví của hành khách. |

Với xe buýt, thanh toán điện tử đi theo cùng các bước nhưng khác ở tiền: khi hành khách lên xe, hệ thống tạm giữ cước tính đến cuối tuyến, và khi hành khách xuống xe, hệ thống hoàn lại phần thừa so với cước thực của quãng đã đi. Cước thực bằng 3.000 đồng cộng 450 đồng mỗi ki-lô-mét [16]. Hành khách không quẹt thẻ khi xuống thì không được hoàn.

Ba ví dụ có số của chức năng này lấy từ quyết định [16]. Metro tuyến 2A từ ga 1 đến ga 2, thanh toán điện tử, giá 8.595 đồng. Metro tuyến 2A từ ga 1 đến ga 12, giá 18.625 đồng. Xe buýt đi 1 km, thanh toán bằng tiền mặt, giá 4.000 đồng.

**● Use case: Dùng ví và nạp tiền**

Biểu đồ chi tiết của use case Dùng ví và nạp tiền mở rộng nhóm chức năng về ví của hành khách. Hành khách là tác nhân duy nhất. Hai use case con là Nạp tiền vào ví và Xem sao kê ví. Use case Đặt hoặc đổi mã PIN ví là phần mở rộng của Nạp tiền vào ví. Nó chỉ chạy khi hành khách chưa có mã PIN, vì hệ thống đòi mã PIN trước khi nạp tiền.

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

Bảng 2.58. Kịch bản use case Xem sao kê ví

| Tên use case | Xem sao kê ví |
|---|---|
| Mô tả | Hành khách xem lịch sử giao dịch của ví, lọc theo loại và ngày, và mở chi tiết một giao dịch để xem biên lai. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập. |
| Hậu điều kiện | Hành khách đọc được từng giao dịch của ví và tải biên lai. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Ví” và chọn thẻ “Giao dịch”.<br>2. Hệ thống hiện “Lịch sử giao dịch” kèm số giao dịch. Giao dịch được nhóm theo ngày (“Hôm nay”, “Hôm qua”, …), mỗi dòng có tên giao dịch (ví dụ “Một chuyến”), số tiền giữ, hoàn và số dư (“Giữ”, “hoàn”, “Dư”).<br>3. A chọn loại “Chi tiêu” trong dãy “Tất cả”, “Nạp”, “Chi tiêu”, “Hoàn” và chọn khoảng ngày trong hai ô “Từ ngày”, “Đến ngày”.<br>4. Hệ thống chỉ hiện các giao dịch thỏa điều kiện và cập nhật số giao dịch. Nút “Xem thêm” hiện thêm các giao dịch cũ hơn.<br>5. A bấm một giao dịch.<br>6. Hệ thống mở màn “Chi tiết giao dịch” gồm “Thông tin giao dịch”: trạng thái (“Đang tạm giữ”, “Đã chốt” hoặc “Thành công”), thời điểm ghi nhận, mã giao dịch, loại giao dịch, nguồn tiền “Ví UniPass”, tuyến, điểm lên, điểm xuống, “Đã giữ”, “Đã hoàn”, “Thực trả”, số tiền, số dư sau giao dịch và ngày nghiệp vụ.<br>7. A bấm “Sao chép mã” hoặc “Tải biên lai”.<br>8. Hệ thống báo “Đã sao chép mã giao dịch” hoặc tạo biên lai để tải về. Nút “Xem lịch sử chuyến” đưa A sang màn lịch sử chuyến đi và nút “Về lịch sử giao dịch” đưa A về danh sách. |
| Luồng ngoại lệ | 2.1. Ví chưa có giao dịch nào.<br>2.2. Màn hình hiện “Chưa có giao dịch nào”.<br>4.1. Không có giao dịch nào khớp bộ lọc.<br>4.2. Màn hình hiện “Không có giao dịch nào khớp bộ lọc”, và nút “Xóa lọc” bỏ mọi điều kiện.<br>6.1. Giao dịch không có trong ví của A.<br>6.2. Màn hình hiện “Không tìm thấy giao dịch này” và nút “Về lịch sử giao dịch”. |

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

Bảng 2.61. Kịch bản use case Kích hoạt thẻ ảo

| Tên use case | Kích hoạt thẻ ảo |
|---|---|
| Mô tả | Hành khách nhận thẻ ảo gắn với ví để có mã QR đi xe. Mỗi tài khoản chỉ có một thẻ ảo hoặc thẻ chip đang dùng. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập. Căn cước đã được xác thực. |
| Hậu điều kiện | Ví có một thẻ ảo đang dùng và màn hình hiện mã QR. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi” và chọn thẻ “Mã QR đi xe”.<br>2. Hệ thống tải danh sách thẻ của A, thấy chưa có thẻ ảo đang dùng nên hiện “Chưa có thẻ ảo đang dùng. Kích hoạt để nhận mã QR.” cùng nút “Kích hoạt thẻ ảo”.<br>3. A bấm “Kích hoạt thẻ ảo”.<br>4. Hệ thống gắn một thẻ ảo đang dùng cho ví của A rồi hiện mã QR, bốn số cuối của thẻ và dòng “Sẵn sàng quét tại máy AFC”.<br>5. A xem lại danh sách thẻ trên cùng màn hình.<br>6. Hệ thống hiện thẻ ảo đang dùng của A. Mã QR tự làm mới sau mỗi 30 giây. |
| Luồng ngoại lệ | 2.1. Căn cước của A chưa được xác thực.<br>2.2. Màn hình hiện “Cần xác thực căn cước để nhận mã QR đi xe” cùng nút “Xác thực ngay” để mở use case Xác thực căn cước.<br>2.3. A chưa có tài khoản liên thông.<br>2.4. Màn hình hiện “Chưa có tài khoản liên thông. Nạp ví hoặc mua vé trước.”.<br>4.1. Hệ thống không gắn được thẻ.<br>4.2. Màn hình hiện “Không kích hoạt được thẻ ảo.”.<br>4.3. Ví đã có một thẻ ảo hoặc thẻ chip đang dùng.<br>4.4. Hệ thống từ chối kích hoạt thẻ thứ hai. |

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

Bảng 2.63. Kịch bản use case Xem hóa đơn hoàn tiền

| Tên use case | Xem hóa đơn hoàn tiền |
|---|---|
| Mô tả | Hành khách xem hóa đơn khi hồ sơ miễn giảm được duyệt sau lúc mua vé tháng và hệ thống hoàn phần chênh lệch giá vào ví. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách đã đăng nhập.<br>- Hồ sơ miễn giảm của hành khách được duyệt sau khi đã mua vé tháng. |
| Hậu điều kiện | Hành khách thấy số tiền được hoàn và cách tính. |
| Luồng sự kiện chính | 1. Hành khách A bấm biểu tượng chuông “Thông báo” ở thanh trên cùng.<br>2. Hệ thống hiện danh sách thông báo mới nhất cùng nút “Đánh dấu tất cả đã đọc” và “Xem tất cả thông báo”, trong đó có thông báo hoàn tiền chênh lệch vé tháng.<br>3. A bấm thông báo hoàn tiền.<br>4. Hệ thống đưa A tới hóa đơn “Hoàn tiền chênh lệch vé tháng” với dòng “Đã hoàn vào ví UniPass vì hồ sơ miễn giảm được duyệt sau khi bạn mua vé.”, số hóa đơn, người nhận, nhóm miễn giảm, căn cứ và “Số dư ví sau hoàn tiền”.<br>5. A xem phần “Chi tiết từng vé”.<br>6. Hệ thống hiện cho từng vé “Giá trước lần duyệt này”, “Giá sau miễn giảm”, “Chênh lệch” và “Số ngày được hoàn” (số ngày trên tổng số ngày của vé, tính từ ngày duyệt), cùng dòng cách tính: chênh lệch giá nhân số ngày còn lại từ ngày duyệt chia tổng số ngày của vé, làm tròn xuống đến đồng.<br>7. A bấm “In hóa đơn” hoặc bấm “Xem ví của tôi”.<br>8. Hệ thống mở hộp in hóa đơn, hoặc đưa A tới màn “Ví” với số dư đã cộng phần hoàn. |
| Luồng ngoại lệ | 4.1. Hóa đơn không thuộc tài khoản của A hoặc không có.<br>4.2. Màn hình hiện “Không tìm thấy hóa đơn hoàn tiền này trong tài khoản của bạn.” cùng nút “Quay lại thông báo”. |

**● Use case: Trả cước chuyến đi**

Biểu đồ chi tiết của use case Trả cước chuyến đi mô tả phần tiền của một chuyến đi. Hành khách là tác nhân duy nhất, vì cả ba use case con chỉ chạy khi hành khách đưa mã QR vào đầu đọc ở cổng hoặc trên xe. Ba use case con là Tạm giữ cước khi lên xe buýt, Hoàn phần thừa khi xuống xe buýt và Trừ cước metro khi ra ga. Cả ba cần biết giá của chuyến, nên use case chính gọi chung use case Tính giá vé lượt. Use case Miễn cước buýt trong Vành đai 1 là phần mở rộng của Hoàn phần thừa khi xuống xe buýt. Nó chỉ chạy khi điểm lên và điểm xuống đều nằm trong Vành đai 1, xe buýt có trợ giá và chuyến đi nằm trong thời gian miễn cước từ ngày 01/07/2026 đến ngày 30/06/2027 [4][3]. Khi đó hệ thống hoàn toàn bộ số tiền đã giữ. Hành khách có vé thời gian còn hạn hoặc thuộc diện miễn vé thì không bị giữ hay trừ tiền ở cả ba use case.

Hình 2.16. Biểu đồ use case chi tiết Trả cước chuyến đi

Bảng 2.26. Kịch bản use case Tạm giữ và hoàn cước xe buýt

| Tên use case | Tạm giữ cước khi lên xe buýt và hoàn phần thừa khi xuống |
|---|---|
| Mô tả | Hành khách đi xe buýt bằng ví. Hệ thống giữ trước cước tính đến cuối tuyến khi hành khách lên xe, và hoàn lại phần thừa khi hành khách xuống. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách có thẻ ảo đang dùng và ví đang hoạt động.<br>- Số dư ví không thấp hơn số tiền phải giữ.<br>- Hành khách không có vé thời gian còn hạn.<br>- Đầu đọc trên xe đã được cấu hình ở màn “Cổng soát vé” (tuyến, điểm đặt máy, chiều di chuyển) và tài xế đã “Đăng nhập ca”. |
| Hậu điều kiện | Ví của hành khách bị trừ đúng cước của quãng đã đi. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi”, thẻ “Mã QR đi xe”.<br>2. Hệ thống hiện mã QR thẻ ảo của A cùng dòng “Sẵn sàng quét tại máy AFC”.<br>3. A lên xe buýt tuyến 01 và đưa mã QR vào đầu đọc ở cửa lên. Màn “Cổng soát vé” của đầu đọc đang hiện “Sẵn sàng · Đưa mã QR vào”, hướng “Lên xe”.<br>4. Hệ thống đọc mã QR (bằng nút “Dùng camera”, hoặc mã dán vào ô “Mã QR hành khách” rồi nút “Gửi quẹt”), tìm ra thẻ và ví của A, tính cước từ điểm lên đến cuối tuyến (use case Tính giá vé lượt), tạm giữ số tiền đó trong ví và mở một chuyến đi. Đầu đọc hiện “Tap-in thành công” kèm “Đã giữ (đến cuối tuyến)” và số dư, còn điện thoại của A hiện “Tap-in thành công · Bấm để xem chi tiết”.<br>5. A bấm thông báo trên điện thoại.<br>6. Hệ thống hiện thẻ “Đang di chuyển” với “Trạm lên”, “Giờ lên”, “Đã đi”, “Tạm giữ” kèm số tiền và nút “Xem chi tiết và bản đồ”.<br>7. A đi 6 km, rồi đưa mã QR vào đầu đọc ở cửa xuống. Màn “Cổng soát vé” đang ở hướng “Xuống”.<br>8. Hệ thống ghép lượt xuống với chuyến đang mở, tính cước thực của quãng đã đi là 5.700 đồng [16], hoàn lại phần chênh giữa số đã giữ và 5.700 đồng, rồi đóng chuyến. Đầu đọc hiện “Tap-out thành công” kèm “Cước” và “Đã hoàn (không đi hết tuyến)”.<br>9. A mở lại màn thẻ.<br>10. Hệ thống hiện “Hành trình hoàn tất!” cùng “Biên lai chuyến đi”: số biên lai, tuyến, trạm lên, điểm xuống, thời gian, quãng đường, “Tổng tiền vé” và nút “Tải biên lai”. |
| Luồng ngoại lệ | 4.1. Số dư ví của A thấp hơn số tiền phải giữ.<br>4.2. Đầu đọc hiện “Chi tiết ví” với dòng “Cần giữ đến cuối tuyến trước khi cho lên xe.” và “Cần giữ (đến cuối tuyến)”. Hệ thống không cho lên xe và không giữ tiền.<br>4.3. A có vé thời gian còn hạn hoặc thuộc diện miễn vé.<br>4.4. Hệ thống chỉ kiểm tra hạn hoặc quyền miễn vé, không giữ và không trừ tiền. Thẻ của A hiện “Vé hợp lệ · Không trừ ví” hoặc “Miễn cước”.<br>8.1. A không đưa mã QR khi xuống xe.<br>8.2. Hệ thống không hoàn tiền, và số tiền đã giữ là cước cuối cùng. Biên lai ghi “Không quẹt xuống · Tính đến cuối tuyến”.<br>8.3. Chuyến nằm trọn trong Vành đai 1 trong thời gian miễn cước (use case Miễn cước buýt trong Vành đai 1).<br>8.4. Hệ thống hoàn toàn bộ số tiền đã giữ. Biên lai ghi “Chuyến miễn cước”. |

Bảng 2.27. Kịch bản use case Trừ cước metro khi ra ga

| Tên use case | Trừ cước metro khi ra ga |
|---|---|
| Mô tả | Hành khách đi metro bằng ví. Hệ thống không giữ tiền khi vào ga và chỉ trừ cước một lần, đúng theo cặp ga, khi hành khách ra ga. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách có thẻ ảo đang dùng, ví đang hoạt động và số dư ít nhất bằng giá mở cửa của metro, tức 8.000 đồng [16].<br>- Cổng ga đã được cấu hình ở màn “Cổng soát vé” (tuyến 2A, điểm đặt máy là ga 1 Cát Linh). |
| Hậu điều kiện | Ví của hành khách bị trừ đúng một lần theo cặp ga đã đi. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Vé của tôi”, thẻ “Mã QR đi xe”.<br>2. Hệ thống hiện mã QR thẻ ảo của A cùng dòng “Sẵn sàng quét tại máy AFC”.<br>3. A đưa mã QR vào đầu đọc ở cổng ga 1 Cát Linh, tuyến 2A. Màn “Cổng soát vé” đang ở hướng “Vào ga”.<br>4. Hệ thống kiểm tra ví của A đang hoạt động và còn ít nhất 8.000 đồng, mở một chuyến đi mà không giữ tiền, rồi cho A vào ga. Đầu đọc hiện “Tap-in thành công”, và thẻ của A hiện “Chưa trừ ví · Sẽ tính cước khi quẹt ra ga”.<br>5. A đến ga 2 La Thành và đưa mã QR vào đầu đọc ở cổng ra. Màn “Cổng soát vé” đang ở hướng “Ra ga”.<br>6. Hệ thống xác định cặp ga vào và ra, lấy giá của cặp ga là 8.595 đồng [16], trừ đúng số tiền đó một lần, đóng chuyến rồi cho A ra ga. Đầu đọc hiện “Tap-out thành công” kèm “Cước”.<br>7. A mở lại màn thẻ.<br>8. Hệ thống hiện “Hành trình hoàn tất!” cùng “Biên lai chuyến đi” với “Tổng tiền vé”. |
| Luồng ngoại lệ | 4.1. Ví của A bị khóa hoặc có dưới 8.000 đồng.<br>4.2. Đầu đọc hiện “Quẹt bị từ chối”, không mở chuyến và không cho vào ga.<br>6.1. Không có quy tắc giá nào áp dụng cho ngày đi.<br>6.2. Hệ thống không tính được cước nên không trừ ví của A. |

**● Use case: Chạy phân bổ doanh thu vé**

Biểu đồ chi tiết của use case Chạy phân bổ doanh thu vé có nhân viên bù trừ là tác nhân. Một vé thời gian dùng chung cho nhiều tuyến, nên doanh thu của vé phải chia cho các tuyến mà hành khách đã đi, theo công thức chia doanh thu DTi của quyết định về vé liên thông [16]. Hai use case con là Phân bổ doanh thu vé thời gian và Xem kết quả phân bổ doanh thu. Cả hai cần giá mở cửa và giá một ki-lô-mét của từng phương thức, nên use case chính gọi chung use case Chọn quy tắc giá theo ngày. Use case Trừ phần hoàn ưu đãi là phần mở rộng của Phân bổ doanh thu vé thời gian. Nó chỉ chạy khi hành khách đã được hoàn tiền ưu đãi, và khi đó phần hoàn được trừ khỏi phần của đúng tháng đã tính. Việc phân bổ chạy cùng lúc với việc tạo kỳ bù trừ tháng, và việc tạo kỳ có use case riêng.

Hình 2.17. Biểu đồ use case chi tiết Chạy phân bổ doanh thu vé

Bảng 2.28. Kịch bản use case Phân bổ doanh thu vé thời gian

| Tên use case | Phân bổ doanh thu vé thời gian |
|---|---|
| Mô tả | Nhân viên bù trừ chạy việc chia doanh thu của các vé thời gian đã hết một cửa sổ tháng thành các dòng theo tuyến và theo tháng. Tổng các dòng bằng đúng giá vé. |
| Tác nhân | Nhân viên bù trừ. |
| Tiền điều kiện | - Nhân viên có quyền lập kỳ bù trừ.<br>- Có vé thời gian đã dùng và đã hết một cửa sổ tháng trong kỳ. |
| Hậu điều kiện | Mỗi cửa sổ tháng đến hạn có các dòng phân bổ theo tuyến, và kỳ bù trừ vẫn ở trạng thái nháp. |
| Luồng sự kiện chính | 1. Nhân viên bù trừ B mở menu “Chốt kỳ bù trừ”.<br>2. Hệ thống hiện màn “Chốt kỳ bù trừ” (“Quản lý, tính toán và phê duyệt kỳ bù trừ doanh thu vé liên thông Bus – Metro”) với danh sách các kỳ và nút “Lập kỳ đối soát”.<br>3. B bấm “Lập kỳ đối soát”.<br>4. Hệ thống mở hộp “Mở kỳ đối soát bù trừ mới” với ô “Tháng đối soát” (không cho chọn tháng sau tháng hiện tại), nút “Tạo kỳ mới”, nút “Hủy” và dòng ghi chú rằng tạo kỳ sẽ chạy phân bổ DTi cho vé tháng hết cửa sổ rồi tính kỳ.<br>5. B chọn tháng đối soát và bấm “Tạo kỳ mới”.<br>6. Hệ thống tìm mọi cửa sổ tháng của vé thời gian đã kết thúc trong kỳ mà chưa được phân bổ. Với mỗi cửa sổ, hệ thống lấy các chuyến của vé trong cửa sổ, tính trọng số từng tuyến theo số lần lên xe và cự ly (use case Chọn quy tắc giá theo ngày), rồi chia phần giá của tháng đó cho các tuyến theo trọng số và làm tròn để tổng đúng bằng giá. Ví dụ vé 300.000 đồng có trọng số metro 651.200 và xe buýt 250.800 được chia thành 216.585 đồng và 83.415 đồng. Hệ thống tính kỳ để đưa các dòng phân bổ vào kỳ rồi báo “Đã mở kỳ, chạy job phân bổ và tính kỳ thành công”.<br>7. B mở chi tiết của kỳ vừa tạo.<br>8. Hệ thống hiện chi tiết kỳ với thanh các bước “Lập kỳ”, “Tính toán” (“Đã tính toán”), các bước duyệt tiếp theo, và các dòng phân bổ theo tuyến trong sao kê. |
| Luồng ngoại lệ | 3.1. B bấm “Hủy” trong hộp.<br>3.2. Hệ thống đóng hộp và không tạo kỳ.<br>5.1. B chưa chọn tháng.<br>5.2. Hệ thống báo “Vui lòng chọn tháng đối soát” và không tạo kỳ.<br>6.1. Một phân bổ đã thuộc kỳ khác, có thể kỳ đó đã được duyệt.<br>6.2. Hệ thống bỏ qua phân bổ đó và không kéo nó sang kỳ này. Các phân bổ còn lại vẫn chạy tiếp.<br>6.3. Việc phân bổ hoặc tính kỳ chưa xong.<br>6.4. Hệ thống báo “Đã mở kỳ nhưng job phân bổ / tính kỳ chưa xong. Mở chi tiết kỳ rồi bấm Tính kỳ.”. B mở chi tiết kỳ và bấm “Tính kỳ” để chạy lại. |
