Biểu đồ tuần tự được trình bày theo nhóm chức năng chính của từng phân hệ, mỗi nhóm một mục nhỏ, không tách thành các chức năng rời rạc. Bảng dưới đây liệt kê các nhóm đó.

Bảng 2.24. Nhóm chức năng chính của phân hệ Thu và phân hệ Đo

| Phân hệ | Nhóm chức năng chính | Chức năng gồm |
|---|---|---|
| Thu | Ví | Mở ví khi hành khách dùng lần đầu, đặt mã PIN, nạp tiền, xem số dư, xem sao kê |
| Thu | Giá vé lượt | Tính giá một chuyến theo phương thức, cách trả tiền, cự ly và ngày đi |
| Thu | Cước chuyến đi | Tạm giữ cước khi lên xe buýt, hoàn phần thừa khi xuống xe, trừ cước metro một lần khi ra ga |
| Thu | Vé thời gian | Đặt mua vé và thanh toán đơn vé |
| Thu | Thẻ và mã QR | Quản lý thẻ của hành khách, xin cấp thẻ vật lý |
| Đo | Chuyến đi | Quẹt thẻ khi lên xe hoặc vào ga, quẹt thẻ khi xuống xe hoặc ra ga |

Mục này trình bày nhóm Ví trước, bắt đầu bằng chức năng Nạp tiền vào ví. Các nhóm còn lại được viết tiếp theo cùng cách: mỗi chức năng bắt đầu bằng một thao tác của con người, sau đó các thành phần của hệ thống trả lời nối tiếp nhau.

**● Use case: Nạp tiền vào ví**

Nạp tiền vào ví là một chức năng gồm ba giai đoạn, mỗi giai đoạn có một biểu đồ ở mức thiết kế. Mỗi thông điệp là một hàm của một lớp thật trong chương trình, và mỗi bước dưới đây ứng với đúng một thông điệp mang cùng số thứ tự trên biểu đồ. Hành khách nạp tiền qua cổng thanh toán ZaloPay bằng mã QR. Tiền chỉ được cộng vào ví khi cổng thanh toán xác nhận đã thu tiền, không cộng ngay khi hành khách bấm nạp.

Giai đoạn 1 là tạo yêu cầu nạp tiền. Các bước của biểu đồ như sau.
1. Hành khách nhập số tiền trên màn hình WalletTopUpForm và bấm nạp.
2. Hàm onAmountFinish() của WalletTopUpForm nhận số tiền và mở ô nhập mã PIN.
3. Màn hình yêu cầu hành khách nhập mã PIN của ví.
4. Hành khách nhập mã PIN và xác nhận.
5. Hàm confirmPin() của WalletTopUpForm tạo khóa chống nạp trùng cho lần nạp này.
6. Hàm confirmPin() gửi yêu cầu POST /api/v1/wallets/{transitAccountId}/top-up-requests tới lớp TopUpPaymentController.
7. Hàm createTopUp() của TopUpPaymentController gọi hàm createTopUp() của lớp TopUpPaymentServiceImpl, kèm khóa chống nạp trùng và địa chỉ IP của người gửi.
8. Hàm createTopUp() của TopUpPaymentServiceImpl gọi hàm doCreate(). Gửi lại cùng khóa chống nạp trùng với cùng số tiền thì nhận lại đúng kết quả đầu tiên, không tạo yêu cầu thứ hai.
9. Hàm doCreate() gọi hàm requireOwnedAccount() để kiểm tra người gửi là chủ ví, ví đang hoạt động, số tiền là số nguyên đồng và là bội số của 1.000 đồng.
10. Hàm doCreate() gọi hàm verifyPin() của lớp WalletPinService để kiểm tra mã PIN của ví.
11. Nếu mã PIN đúng, hàm verifyPin() trả về xác nhận.
12. Hàm doCreate() lưu một khoản thanh toán ở trạng thái chờ, rồi gọi hàm createOrder() của lớp ZaloPayGatewayClient để tạo đơn bên ZaloPay.
13. Hàm createOrder() gửi yêu cầu tạo đơn tới cổng ZaloPay.
14. Cổng ZaloPay trả về địa chỉ thanh toán.
15. Hàm createOrder() trả đối tượng CreatedOrder về hàm doCreate().
16. Hàm present() đóng khoản thanh toán thành phản hồi gồm mã QR và hạn thanh toán. Theo cấu hình mặc định, yêu cầu chỉ có hiệu lực trong 15 phút.
17. Nếu mã PIN sai, hàm verifyPin() trả lỗi sai mã PIN, không tạo yêu cầu nào và không gọi ZaloPay.
18. Hàm createTopUp() của TopUpPaymentServiceImpl trả đối tượng TopUpRequestResponse về TopUpPaymentController.
19. Hàm createTopUp() của TopUpPaymentController trả kết quả đóng trong ApiResponse về WalletTopUpForm.
20. WalletTopUpForm hiện mã QR cho hành khách, hoặc báo sai mã PIN.

Hình 2.13. Biểu đồ tuần tự giai đoạn tạo yêu cầu nạp tiền vào ví

Giai đoạn 2 là xác nhận thanh toán và cộng tiền vào ví. Hành khách quét mã QR trong ứng dụng ZaloPay, và từ đó ZaloPay gọi lại hệ thống.
1. Hành khách quét mã QR và xác nhận thanh toán trên ứng dụng ZaloPay.
2. Cổng ZaloPay gửi kết quả thu tiền bằng yêu cầu POST /api/v1/payments/zalopay/callback tới lớp ZaloPayCallbackController.
3. Hàm zaloPayCallback() của ZaloPayCallbackController gọi hàm confirmFromCallback() của lớp TopUpPaymentServiceImpl. Hàm này kiểm tra chữ ký của ZaloPay và mã ứng dụng trước khi làm tiếp.
4. Hàm confirmFromCallback() gọi hàm acceptCollectedPayment() để kiểm tra mã đơn và so số tiền ZaloPay báo với số tiền của yêu cầu.
5. Hàm acceptCollectedPayment() gọi hàm creditIfCollected() để quyết định có cộng tiền hay không.
6. Nếu số tiền khớp và yêu cầu chưa được cộng, hàm creditIfCollected() gọi hàm credit().
7. Hàm credit() gọi hàm post() của lớp LedgerService để ghi một dòng nạp tiền cộng đúng số tiền đó vào ví.
8. Hàm post() trả về đối tượng LedgerEntryRecord của dòng vừa ghi.
9. Hàm credit() chuyển yêu cầu sang thành công, rồi gọi hàm publish() của lớp NotificationPublisher để gửi thông báo cho hành khách.
10. Hàm publish() trả về khi thông báo đã được lưu.
11. Hàm confirmFromCallback() trả đối tượng ZaloPayCallbackResponse báo đã cộng tiền về ZaloPayCallbackController.
12. Nếu chữ ký hoặc số tiền sai, hoặc yêu cầu đã được cộng trước đó, hàm confirmFromCallback() trả về từ chối và không cộng tiền lần nữa.
13. Hàm zaloPayCallback() trả kết quả xác nhận cho ZaloPay.
14. ZaloPay báo thanh toán thành công cho hành khách.
Một yêu cầu đã bị đánh dấu thất bại do quá hạn vẫn được cộng tiền đúng một lần nếu ZaloPay xác nhận đã thu tiền. Hai lần xác nhận cho cùng một yêu cầu chỉ cộng tiền một lần.

Hình 2.14. Biểu đồ tuần tự giai đoạn xác nhận thanh toán và cộng tiền

Giai đoạn 3 là xem kết quả nạp tiền. Màn hình giữ mã QR hỏi hệ thống để biết khi nào tiền đã vào ví.
1. Hành khách giữ màn hình ZaloPayScanPanel đang hiện mã QR.
2. ZaloPayScanPanel gửi yêu cầu GET /api/v1/wallets/{transitAccountId}/top-up-requests/{paymentId} tới lớp TopUpPaymentController.
3. Hàm getStatus() của TopUpPaymentController gọi hàm getStatus() của lớp TopUpPaymentServiceImpl, kèm địa chỉ IP của người hỏi.
4. Hàm getStatus() của TopUpPaymentServiceImpl kiểm tra người hỏi là chủ ví. Nếu yêu cầu còn chờ, hàm gọi hàm refreshFromGateway() để hỏi lại cổng thanh toán. Yêu cầu quá thời hạn 15 phút mà chưa thanh toán thì chuyển sang thất bại.
5. Hàm getStatus() trả đối tượng TopUpRequestResponse về TopUpPaymentController.
6. TopUpPaymentController trả kết quả đóng trong ApiResponse về ZaloPayScanPanel.
7. ZaloPayScanPanel hiện nạp thành công, hoặc tiếp tục chờ.

Hình 2.15. Biểu đồ tuần tự giai đoạn xem kết quả nạp tiền
