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
