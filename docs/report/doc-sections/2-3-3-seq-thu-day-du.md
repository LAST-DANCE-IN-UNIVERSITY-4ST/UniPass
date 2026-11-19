Biểu đồ tuần tự được trình bày theo nhóm chức năng chính của từng phân hệ, mỗi nhóm một mục nhỏ, không tách thành các chức năng rời rạc. Bảng dưới đây liệt kê các nhóm đó.

Bảng 2.35. Nhóm chức năng chính của phân hệ Thu và phân hệ Đo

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

Nạp tiền vào ví là một chức năng gồm ba giai đoạn, mỗi giai đoạn có một biểu đồ ở mức thiết kế. Mỗi thông điệp là một hàm của một lớp thật trong chương trình, và mỗi bước dưới đây ứng với đúng một thông điệp mang cùng số thứ tự trên biểu đồ. Tầng dữ liệu được vẽ đúng như Spring Boot làm việc: dịch vụ gọi hàm của kho dữ liệu (repository), thực thể mới được tạo bằng hàm builder().build() rồi mới gọi save, và thực thể được sửa bằng hàm set rồi save. Hành khách nạp tiền qua cổng thanh toán ZaloPay bằng mã QR. Tiền chỉ được cộng vào ví khi cổng thanh toán xác nhận đã thu tiền, không cộng ngay khi hành khách bấm nạp.

Giai đoạn 1 là tạo yêu cầu nạp tiền. Các bước của biểu đồ như sau.
1. Hành khách nhập số tiền và bấm nạp.
2. WalletTopUpForm tự gọi hàm onAmountFinish(). Hàm này nhận số tiền và mở ô nhập mã PIN.
3. WalletTopUpForm yêu cầu nhập mã PIN.
4. Hành khách nhập mã PIN và xác nhận.
5. WalletTopUpForm tự gọi hàm confirmPin(). Hàm này tạo khóa chống nạp trùng rồi gửi yêu cầu nạp.
6. WalletTopUpForm gửi yêu cầu POST /api/v1/wallets/{transitAccountId}/top-up-requests tới TopUpPaymentController.
7. TopUpPaymentController gọi hàm createTopUp() của TopUpPaymentServiceImpl. Hàm này kiểm tra số tiền là bội số của 1.000 đồng và khóa chống nạp trùng rồi tạo yêu cầu nạp.
8. TopUpPaymentServiceImpl tự gọi hàm doCreate(). Hàm này tạo yêu cầu nạp trong một giao dịch.
9. TopUpPaymentServiceImpl tự gọi hàm requireOwnedAccount(). Hàm này kiểm tra người gửi là chủ ví.
10. TopUpPaymentServiceImpl gọi hàm findById() của TransitAccountRepository. Hàm này đọc TransitAccount theo mã.
11. TransitAccountRepository trả TransitAccount về TopUpPaymentServiceImpl.
12. TopUpPaymentServiceImpl gọi hàm getStatus() của TransitAccount. Hàm này đọc thuộc tính Status của TransitAccount.
13. TransitAccount tự khởi tạo bằng hàm khởi tạo TransitAccount().
14. TransitAccount trả trạng thái ví về TopUpPaymentServiceImpl.
15. TopUpPaymentServiceImpl gọi hàm verifyPin() của WalletPinServiceImpl. Hàm này so mã PIN với mã đã băm và khóa ví sau nhiều lần nhập sai.
16. WalletPinServiceImpl gọi hàm findById() của WalletPinRepository. Hàm này đọc WalletPin theo mã.
17. WalletPinRepository trả WalletPin về WalletPinServiceImpl.
18. WalletPinServiceImpl gọi hàm getPinHash() của WalletPin. Hàm này đọc thuộc tính PinHash của WalletPin.
19. WalletPin tự khởi tạo bằng hàm khởi tạo WalletPin().
20. WalletPin trả mã PIN đã băm về WalletPinServiceImpl.
21. Nếu mã PIN đúng: WalletPinServiceImpl trả xác nhận mã PIN về TopUpPaymentServiceImpl.
22. TopUpPaymentServiceImpl gọi hàm builder() của Payment. Hàm này tạo một Payment mới trong bộ nhớ.
23. Payment tự khởi tạo bằng hàm khởi tạo Payment().
24. Payment trả Payment mới ở trạng thái chờ về TopUpPaymentServiceImpl.
25. TopUpPaymentServiceImpl gọi hàm saveAndFlush() của PaymentRepository. Hàm này lưu Payment và ghi xuống cơ sở dữ liệu ngay.
26. PaymentRepository trả Payment về TopUpPaymentServiceImpl.
27. TopUpPaymentServiceImpl gọi hàm createOrder() của ZaloPayGatewayClient. Hàm này gửi lệnh tạo đơn tới ZaloPay.
28. ZaloPayGatewayClient gửi tới Cổng ZaloPay: tạo đơn thanh toán.
29. Cổng ZaloPay trả địa chỉ thanh toán về ZaloPayGatewayClient.
30. ZaloPayGatewayClient trả CreatedOrder về TopUpPaymentServiceImpl.
31. TopUpPaymentServiceImpl gọi hàm setProviderTxnId() của Payment. Hàm này ghi giá trị mới vào thuộc tính ProviderTxnId của Payment.
32. TopUpPaymentServiceImpl gọi hàm save() của PaymentRepository. Hàm này lưu Payment: thêm dòng mới hoặc cập nhật dòng đã có.
33. PaymentRepository trả Payment về TopUpPaymentServiceImpl.
34. TopUpPaymentServiceImpl tự gọi hàm present(). Hàm này đóng khoản thanh toán thành phản hồi gồm mã QR và hạn thanh toán.
35. Nếu không: WalletPinServiceImpl tự gọi hàm recordFailedAttempt(). Hàm này ghi thêm một lần nhập sai trong giao dịch riêng để không mất khi báo lỗi.
36. WalletPinServiceImpl gọi hàm findById() của WalletPinRepository. Hàm này đọc WalletPin theo mã.
37. WalletPinRepository trả WalletPin về WalletPinServiceImpl.
38. WalletPinServiceImpl gọi hàm setFailedAttempts() của WalletPin. Hàm này ghi giá trị mới vào thuộc tính FailedAttempts của WalletPin.
39. WalletPinServiceImpl gọi hàm save() của WalletPinRepository. Hàm này lưu WalletPin: thêm dòng mới hoặc cập nhật dòng đã có.
40. WalletPinRepository trả WalletPin về WalletPinServiceImpl.
41. WalletPinServiceImpl trả lỗi sai mã PIN về TopUpPaymentServiceImpl.
42. TopUpPaymentServiceImpl trả TopUpRequestResponse về TopUpPaymentController.
43. TopUpPaymentController trả ApiResponse về WalletTopUpForm.
44. WalletTopUpForm hiển thị mã QR hoặc báo sai mã PIN.

Hình 2.13. Biểu đồ tuần tự giai đoạn tạo yêu cầu nạp tiền vào ví

Giai đoạn 2 là xác nhận thanh toán và cộng tiền vào ví. Hành khách quét mã QR trong ứng dụng ZaloPay, và từ đó ZaloPay gọi lại hệ thống.
1. Hành khách quét mã QR và xác nhận thanh toán.
2. Cổng ZaloPay POST /api/v1/payments/zalopay/callback.
3. ZaloPayCallbackController gọi hàm confirmFromCallback() của TopUpPaymentServiceImpl. Hàm này kiểm tra chữ ký của ZaloPay rồi xử lý kết quả thu tiền.
4. TopUpPaymentServiceImpl gọi hàm findByProviderCodeAndProviderTxnId() của PaymentRepository. Hàm này tìm khoản thanh toán theo mã đơn ZaloPay.
5. PaymentRepository trả Payment về TopUpPaymentServiceImpl.
6. TopUpPaymentServiceImpl tự gọi hàm acceptCollectedPayment(). Hàm này khóa dòng thanh toán và so số tiền ZaloPay báo với số tiền của yêu cầu.
7. TopUpPaymentServiceImpl gọi hàm findByIdForUpdate() của PaymentRepository. Hàm này đọc khoản thanh toán và khóa dòng.
8. PaymentRepository trả Payment đã khóa dòng về TopUpPaymentServiceImpl.
9. TopUpPaymentServiceImpl tự gọi hàm creditIfCollected(). Hàm này quyết định có cộng tiền hay không, và chỉ cộng một lần.
10. TopUpPaymentServiceImpl gọi hàm getAmountVnd() của Payment. Hàm này đọc thuộc tính AmountVnd của Payment.
11. Payment tự khởi tạo bằng hàm khởi tạo Payment().
12. Payment trả số tiền của yêu cầu về TopUpPaymentServiceImpl.
13. Nếu số tiền khớp và chưa cộng: TopUpPaymentServiceImpl tự gọi hàm credit(). Hàm này cộng tiền vào ví và đánh dấu yêu cầu nạp là thành công.
14. TopUpPaymentServiceImpl gọi hàm post() của LedgerServiceImpl. Hàm này ghi một dòng sổ cái và cập nhật số dư trong cùng một giao dịch.
15. LedgerServiceImpl gọi hàm existsById() của TransitAccountRepository. Hàm này kiểm tra TransitAccount có tồn tại.
16. TransitAccountRepository trả true về LedgerServiceImpl.
17. LedgerServiceImpl gọi hàm credit() của AccountBalanceJdbcRepository. Hàm này cộng số tiền vào số dư của ví.
18. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: UPDATE AccountBalance cộng số tiền nạp.
19. AccountBalance tự khởi tạo bằng hàm khởi tạo AccountBalance().
20. AccountBalance trả số dư mới về AccountBalanceJdbcRepository.
21. AccountBalanceJdbcRepository trả số dư mới về LedgerServiceImpl.
22. LedgerServiceImpl gọi hàm insert() của LedgerEntryJdbcRepository. Hàm này thêm một dòng mới cho LedgerEntry.
23. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: INSERT LedgerEntry dòng nạp tiền.
24. LedgerEntry tự khởi tạo bằng hàm khởi tạo LedgerEntry().
25. LedgerEntry trả mã dòng sổ cái về LedgerEntryJdbcRepository.
26. LedgerEntryJdbcRepository trả ledgerEntryId về LedgerServiceImpl.
27. LedgerServiceImpl trả LedgerEntryRecord về TopUpPaymentServiceImpl.
28. TopUpPaymentServiceImpl gọi hàm setStatus() của Payment. Hàm này ghi giá trị mới vào thuộc tính Status của Payment.
29. TopUpPaymentServiceImpl gọi hàm setLedgerEntryId() của Payment. Hàm này ghi giá trị mới vào thuộc tính LedgerEntryId của Payment.
30. TopUpPaymentServiceImpl gọi hàm save() của PaymentRepository. Hàm này lưu Payment: thêm dòng mới hoặc cập nhật dòng đã có.
31. PaymentRepository trả Payment đã cập nhật về TopUpPaymentServiceImpl.
32. TopUpPaymentServiceImpl gọi hàm findById() của TransitAccountRepository. Hàm này đọc TransitAccount theo mã.
33. TransitAccountRepository trả TransitAccount về TopUpPaymentServiceImpl.
34. TopUpPaymentServiceImpl gọi hàm getPassengerId() của TransitAccount. Hàm này đọc thuộc tính PassengerId của TransitAccount.
35. TransitAccount tự khởi tạo bằng hàm khởi tạo TransitAccount().
36. TransitAccount trả mã hành khách về TopUpPaymentServiceImpl.
37. TopUpPaymentServiceImpl gọi hàm publish() của NotificationPublisherImpl. Hàm này tạo và lưu thông báo cho hành khách.
38. NotificationPublisherImpl gọi hàm builder() của Notification. Hàm này tạo một Notification mới trong bộ nhớ.
39. Notification tự khởi tạo bằng hàm khởi tạo Notification().
40. Notification trả Notification mới về NotificationPublisherImpl.
41. NotificationPublisherImpl gọi hàm save() của NotificationRepository. Hàm này lưu Notification: thêm dòng mới hoặc cập nhật dòng đã có.
42. NotificationRepository trả Notification về NotificationPublisherImpl.
43. NotificationPublisherImpl trả đã lưu thông báo về TopUpPaymentServiceImpl.
44. TopUpPaymentServiceImpl trả ZaloPayCallbackResponse thành công về ZaloPayCallbackController.
45. Nếu không: TopUpPaymentServiceImpl trả từ chối hoặc đã cộng trước đó về ZaloPayCallbackController.
46. ZaloPayCallbackController kết quả xác nhận.
47. Cổng ZaloPay thanh toán thành công.

Ghi chú trên biểu đồ: Kiểm tra chữ ký của ZaloPay và mã ứng dụng
Một yêu cầu đã bị đánh dấu thất bại do quá hạn vẫn được cộng tiền đúng một lần nếu ZaloPay xác nhận đã thu tiền. Hai lần xác nhận cho cùng một yêu cầu chỉ cộng tiền một lần.

Hình 2.14. Biểu đồ tuần tự giai đoạn xác nhận thanh toán và cộng tiền

Giai đoạn 3 là xem kết quả nạp tiền. Màn hình giữ mã QR hỏi hệ thống để biết khi nào tiền đã vào ví.
1. Hành khách giữ màn hình mã QR đang mở.
2. ZaloPayScanPanel gửi yêu cầu GET /api/v1/wallets/{transitAccountId}/top-up-requests/{paymentId} tới TopUpPaymentController.
3. TopUpPaymentController gọi hàm getStatus() của TopUpPaymentServiceImpl. Hàm này kiểm tra người hỏi là chủ ví rồi trả trạng thái của yêu cầu nạp.
4. TopUpPaymentServiceImpl tự gọi hàm requireOwnedAccount(). Hàm này kiểm tra người gửi là chủ ví.
5. TopUpPaymentServiceImpl gọi hàm findById() của TransitAccountRepository. Hàm này đọc TransitAccount theo mã.
6. TransitAccountRepository trả TransitAccount về TopUpPaymentServiceImpl.
7. TopUpPaymentServiceImpl gọi hàm findById() của PaymentRepository. Hàm này đọc Payment theo mã.
8. PaymentRepository trả Payment về TopUpPaymentServiceImpl.
9. TopUpPaymentServiceImpl gọi hàm getStatus() của Payment. Hàm này đọc thuộc tính Status của Payment.
10. Payment tự khởi tạo bằng hàm khởi tạo Payment().
11. Payment trả trạng thái khoản thanh toán về TopUpPaymentServiceImpl.
12. TopUpPaymentServiceImpl tự gọi hàm refreshFromGateway(). Hàm này hỏi lại cổng thanh toán nếu yêu cầu còn chờ rồi cập nhật trạng thái.
13. TopUpPaymentServiceImpl gọi hàm queryOrder() của ZaloPayGatewayClient. Hàm này hỏi ZaloPay trạng thái của đơn.
14. ZaloPayGatewayClient gửi tới Cổng ZaloPay: hỏi trạng thái đơn.
15. Cổng ZaloPay trả trạng thái đơn về ZaloPayGatewayClient.
16. ZaloPayGatewayClient trả QueryResult về TopUpPaymentServiceImpl.
17. TopUpPaymentServiceImpl trả TopUpRequestResponse về TopUpPaymentController.
18. TopUpPaymentController trả ApiResponse về ZaloPayScanPanel.
19. ZaloPayScanPanel hiển thị nạp thành công hoặc tiếp tục chờ.

Hình 2.15. Biểu đồ tuần tự giai đoạn xem kết quả nạp tiền

Bảng 2.36. Thực thể tham gia chức năng Nạp tiền vào ví

| Thực thể | Bảng cơ sở dữ liệu | Cách truy cập | Việc hệ thống làm với thực thể | Hình |
|---|---|---|---|---|
| TransitAccount | tblTransitAccount | JPA | Đọc ví theo mã, kiểm tra ví đang hoạt động và lấy mã hành khách để gửi thông báo | 2.13, 2.14, 2.15 |
| WalletPin | tblWalletPin | JPA | Đọc mã PIN đã băm để kiểm tra, ghi thêm một lần nhập sai | 2.13 |
| Payment | tblPayment | JPA | Tạo khoản thanh toán ở trạng thái chờ, ghi mã giao dịch ZaloPay, đổi sang thành công và ghi mã dòng sổ cái, đọc trạng thái | 2.13, 2.14, 2.15 |
| AccountBalance | tblAccountBalance | JDBC | Cộng số tiền nạp vào số dư của ví | 2.14 |
| LedgerEntry | tblLedgerEntry | JDBC | Thêm một dòng nạp tiền vào sổ cái | 2.14 |
| Notification | tblNotification | JPA | Tạo thông báo nạp tiền thành công cho hành khách | 2.14 |

Khóa chống nạp trùng (IdempotencyKey, bảng tblIdempotencyKey) cũng tham gia ở giai đoạn 1 vì yêu cầu tạo lệnh nạp được bọc trong bước kiểm tra khóa này, nhưng không vẽ thành thông điệp riêng để biểu đồ không quá dài.

**● Use case: Kích hoạt thẻ ảo và lấy mã QR**

Thẻ ảo chỉ được kích hoạt khi căn cước của hành khách đã được duyệt, và mỗi ví chỉ có một thẻ đang dùng. Mã QR được ký lại mỗi lần lấy và chỉ có hiệu lực 30 giây.

Các bước của biểu đồ như sau.
1. Hành khách bấm Kích hoạt thẻ ảo.
2. MyCardPanel tự gọi hàm onActivate(). Hàm này gửi yêu cầu kích hoạt thẻ ảo.
3. MyCardPanel gửi yêu cầu POST /api/v1/fare-media/app-qr tới FareMediumController.
4. FareMediumController gọi hàm activateAppQr() của PassengerFareMediumServiceImpl. Hàm này kiểm tra căn cước đã được duyệt rồi kích hoạt thẻ ảo.
5. PassengerFareMediumServiceImpl tự gọi hàm requireOwner(). Hàm này kiểm tra người gửi là chủ ví.
6. PassengerFareMediumServiceImpl gọi hàm findByUserAccountId() của PassengerRepository. Hàm này tìm hồ sơ hành khách theo tài khoản đăng nhập.
7. PassengerRepository trả Passenger về PassengerFareMediumServiceImpl.
8. PassengerFareMediumServiceImpl gọi hàm getPassengerId() của Passenger. Hàm này đọc thuộc tính PassengerId của Passenger.
9. Passenger tự khởi tạo bằng hàm khởi tạo Passenger().
10. Passenger trả mã hành khách về PassengerFareMediumServiceImpl.
11. PassengerFareMediumServiceImpl gọi hàm existsByPassengerIdAndReviewStatus() của PassengerIdentityRepository. Hàm này kiểm tra hành khách có hồ sơ căn cước ở trạng thái đã duyệt.
12. PassengerIdentityRepository trả căn cước đã được duyệt về PassengerFareMediumServiceImpl.
13. PassengerFareMediumServiceImpl gọi hàm activateCard() của FareMediumServiceImpl. Hàm này kiểm tra ví chưa có thẻ đang dùng, tạo thẻ mới ở trạng thái đang dùng và lưu.
14. FareMediumServiceImpl gọi hàm findActiveCard() của FareMediumRepository. Hàm này tìm thẻ đang dùng của ví.
15. FareMediumRepository trả rỗng vì chưa có thẻ đang dùng về FareMediumServiceImpl.
16. FareMediumServiceImpl gọi hàm builder() của FareMedium. Hàm này tạo một FareMedium mới trong bộ nhớ.
17. FareMedium tự khởi tạo bằng hàm khởi tạo FareMedium().
18. FareMedium trả FareMedium mới ở trạng thái đang dùng về FareMediumServiceImpl.
19. FareMediumServiceImpl gọi hàm saveAndFlush() của FareMediumRepository. Hàm này lưu FareMedium và ghi xuống cơ sở dữ liệu ngay.
20. FareMediumRepository trả FareMedium về FareMediumServiceImpl.
21. FareMediumServiceImpl trả FareMediumResponse về PassengerFareMediumServiceImpl.
22. PassengerFareMediumServiceImpl trả FareMediumResponse về FareMediumController.
23. FareMediumController trả ApiResponse về MyCardPanel.
24. MyCardPanel gửi yêu cầu GET /api/v1/fare-media/{fareMediumId}/qr tới FareMediumController.
25. FareMediumController gọi hàm currentQr() của PassengerFareMediumServiceImpl. Hàm này kiểm tra thẻ là của người hỏi rồi lấy mã QR hiện tại.
26. PassengerFareMediumServiceImpl gọi hàm issueQr() của FareMediumServiceImpl. Hàm này ký và tạo mã QR có hiệu lực 30 giây.
27. FareMediumServiceImpl gọi hàm findById() của FareMediumRepository. Hàm này đọc FareMedium theo mã.
28. FareMediumRepository trả FareMedium về FareMediumServiceImpl.
29. FareMediumServiceImpl gọi hàm getMediumType() của FareMedium. Hàm này đọc thuộc tính MediumType của FareMedium.
30. FareMedium trả loại thẻ về FareMediumServiceImpl.
31. FareMediumServiceImpl trả QrCodeResponse về PassengerFareMediumServiceImpl.
32. PassengerFareMediumServiceImpl trả QrCodeResponse về FareMediumController.
33. FareMediumController trả ApiResponse về MyCardPanel.
34. MyCardPanel hiển thị mã QR, tự làm mới sau 30 giây.

Hình 2.38. Biểu đồ tuần tự kích hoạt thẻ ảo và lấy mã QR

**● Use case: Mua và hủy vé thời gian**

Mua vé gồm hai biểu đồ: tạo đơn chờ thanh toán, rồi thanh toán bằng ví và phát hành vé. Hủy vé hoàn phần đã trả vào ví khi vé chưa dùng và doanh thu chưa phân bổ.

Giai đoạn 1 là tạo đơn. Các bước của biểu đồ như sau.
1. Hành khách chọn loại vé và bấm Xem giá và tiếp tục.
2. BuyTicketFlow tự gọi hàm continueToOrder(). Hàm này gửi yêu cầu tạo đơn cho loại vé đã chọn.
3. BuyTicketFlow gửi yêu cầu POST /api/v1/ticket-orders tới TicketOrderController.
4. TicketOrderController gọi hàm createOrder() của TicketOrderServiceImpl. Hàm này chạy việc tạo đơn một lần theo khóa chống trùng.
5. TicketOrderServiceImpl tự gọi hàm requireOwnedActiveAccount(). Hàm này kiểm tra người gửi là chủ ví và ví đang hoạt động.
6. TicketOrderServiceImpl gọi hàm findById() của TransitAccountRepository. Hàm này đọc TransitAccount theo mã.
7. TransitAccountRepository trả TransitAccount về TicketOrderServiceImpl.
8. TicketOrderServiceImpl gọi hàm getStatus() của TransitAccount. Hàm này đọc thuộc tính Status của TransitAccount.
9. TransitAccount tự khởi tạo bằng hàm khởi tạo TransitAccount().
10. TransitAccount trả trạng thái ví về TicketOrderServiceImpl.
11. TicketOrderServiceImpl tự gọi hàm placeOrder(). Hàm này tính giá từng dòng, tính tổng và lưu đơn hàng.
12. TicketOrderServiceImpl tự gọi hàm priceLine(). Hàm này tìm loại vé và lấy giá của ngày hôm nay.
13. TicketOrderServiceImpl gọi hàm findByProductCode() của TicketProductRepository. Hàm này tìm loại vé theo mã.
14. TicketProductRepository trả TicketProduct về TicketOrderServiceImpl.
15. TicketOrderServiceImpl gọi hàm getProductCode() của TicketProduct. Hàm này đọc thuộc tính ProductCode của TicketProduct.
16. TicketProduct tự khởi tạo bằng hàm khởi tạo TicketProduct().
17. TicketProduct trả mã loại vé về TicketOrderServiceImpl.
18. TicketOrderServiceImpl gọi hàm getTimePassPrice() của TicketPriceServiceImpl. Hàm này lấy giá vé thời gian theo đối tượng của hành khách.
19. TicketPriceServiceImpl trả TicketPriceQuote về TicketOrderServiceImpl.
20. TicketOrderServiceImpl gọi hàm builder() của TicketOrder. Hàm này tạo một TicketOrder mới trong bộ nhớ.
21. TicketOrder tự khởi tạo bằng hàm khởi tạo TicketOrder().
22. TicketOrder trả TicketOrder mới ở trạng thái chờ thanh toán về TicketOrderServiceImpl.
23. TicketOrderServiceImpl gọi hàm saveAndFlush() của TicketOrderRepository. Hàm này lưu TicketOrder và ghi xuống cơ sở dữ liệu ngay.
24. TicketOrderRepository trả TicketOrder về TicketOrderServiceImpl.
25. TicketOrderServiceImpl gọi hàm builder() của TicketOrderLine. Hàm này tạo một TicketOrderLine mới trong bộ nhớ.
26. TicketOrderLine tự khởi tạo bằng hàm khởi tạo TicketOrderLine().
27. TicketOrderLine trả TicketOrderLine mới về TicketOrderServiceImpl.
28. TicketOrderServiceImpl gọi hàm saveAndFlush() của TicketOrderLineRepository. Hàm này lưu TicketOrderLine và ghi xuống cơ sở dữ liệu ngay.
29. TicketOrderLineRepository trả TicketOrderLine về TicketOrderServiceImpl.
30. TicketOrderServiceImpl trả TicketOrderResponse về TicketOrderController.
31. TicketOrderController trả ApiResponse về BuyTicketFlow.
32. BuyTicketFlow hiển thị Xác nhận đơn hàng và số tiền cần trả.

Hình 2.39. Biểu đồ tuần tự mua vé, giai đoạn tạo đơn

Giai đoạn 2 là thanh toán và phát hành vé. Việc ghi khoản thanh toán, dòng sổ cái và số dư nằm trong cùng một giao dịch.
1. Hành khách nhập mã PIN và bấm Thanh toán bằng ví.
2. BuyTicketFlow tự gọi hàm pay(). Hàm này gửi yêu cầu thanh toán đơn hàng kèm mã PIN.
3. BuyTicketFlow gửi yêu cầu POST /api/v1/ticket-orders/{ticketOrderId}/payments tới TicketOrderController.
4. TicketOrderController gọi hàm payOrder() của TicketOrderServiceImpl. Hàm này kiểm tra người trả là chủ ví, kiểm tra mã PIN rồi thanh toán đơn.
5. TicketOrderServiceImpl gọi hàm findById() của TicketOrderRepository. Hàm này đọc TicketOrder theo mã.
6. TicketOrderRepository trả TicketOrder về TicketOrderServiceImpl.
7. TicketOrderServiceImpl gọi hàm verifyPin() của WalletPinServiceImpl. Hàm này so mã PIN với mã đã băm và khóa ví sau nhiều lần nhập sai.
8. WalletPinServiceImpl trả xác nhận mã PIN về TicketOrderServiceImpl.
9. TicketOrderServiceImpl tự gọi hàm settleOrder(). Hàm này khóa đơn, ghi khoản thanh toán và dòng sổ cái, đánh dấu đã trả rồi phát hành vé.
10. TicketOrderServiceImpl gọi hàm findByIdForUpdate() của TicketOrderRepository. Hàm này đọc đơn hàng và khóa dòng để hai lần trả không chạy cùng lúc.
11. TicketOrderRepository trả TicketOrder đã khóa dòng về TicketOrderServiceImpl.
12. TicketOrderServiceImpl gọi hàm getStatus() của TicketOrder. Hàm này đọc thuộc tính Status của TicketOrder.
13. TicketOrder tự khởi tạo bằng hàm khởi tạo TicketOrder().
14. TicketOrder trả trạng thái chờ thanh toán về TicketOrderServiceImpl.
15. TicketOrderServiceImpl gọi hàm builder() của Payment. Hàm này tạo một Payment mới trong bộ nhớ.
16. Payment tự khởi tạo bằng hàm khởi tạo Payment().
17. Payment trả Payment mới của lần mua vé về TicketOrderServiceImpl.
18. TicketOrderServiceImpl gọi hàm saveAndFlush() của PaymentRepository. Hàm này lưu Payment và ghi xuống cơ sở dữ liệu ngay.
19. PaymentRepository trả Payment về TicketOrderServiceImpl.
20. TicketOrderServiceImpl gọi hàm post() của LedgerServiceImpl. Hàm này ghi một dòng sổ cái và cập nhật số dư trong cùng một giao dịch.
21. LedgerServiceImpl gọi hàm debit() của AccountBalanceJdbcRepository. Hàm này trừ số tiền khỏi số dư của ví.
22. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: UPDATE AccountBalance trừ giá vé.
23. AccountBalance tự khởi tạo bằng hàm khởi tạo AccountBalance().
24. AccountBalance trả số dư mới về AccountBalanceJdbcRepository.
25. AccountBalanceJdbcRepository trả số dư mới về LedgerServiceImpl.
26. LedgerServiceImpl gọi hàm insert() của LedgerEntryJdbcRepository. Hàm này thêm một dòng mới cho LedgerEntry.
27. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: INSERT LedgerEntry dòng mua vé.
28. LedgerEntry tự khởi tạo bằng hàm khởi tạo LedgerEntry().
29. LedgerEntry trả mã dòng sổ cái về LedgerEntryJdbcRepository.
30. LedgerEntryJdbcRepository trả ledgerEntryId về LedgerServiceImpl.
31. LedgerServiceImpl trả LedgerEntryRecord về TicketOrderServiceImpl.
32. TicketOrderServiceImpl gọi hàm setLedgerEntryId() của Payment. Hàm này ghi giá trị mới vào thuộc tính LedgerEntryId của Payment.
33. TicketOrderServiceImpl gọi hàm save() của PaymentRepository. Hàm này lưu Payment: thêm dòng mới hoặc cập nhật dòng đã có.
34. TicketOrderServiceImpl gọi hàm setStatus() của TicketOrder. Hàm này ghi giá trị mới vào thuộc tính Status của TicketOrder.
35. TicketOrderServiceImpl gọi hàm saveAndFlush() của TicketOrderRepository. Hàm này lưu TicketOrder và ghi xuống cơ sở dữ liệu ngay.
36. TicketOrderRepository trả TicketOrder đã thanh toán về TicketOrderServiceImpl.
37. TicketOrderServiceImpl tự gọi hàm issueTickets(). Hàm này tạo vé thời gian cho từng dòng của đơn.
38. TicketOrderServiceImpl gọi hàm builder() của PassengerTicket. Hàm này tạo một PassengerTicket mới trong bộ nhớ.
39. PassengerTicket tự khởi tạo bằng hàm khởi tạo PassengerTicket().
40. PassengerTicket trả PassengerTicket mới ở trạng thái chờ kích hoạt về TicketOrderServiceImpl.
41. TicketOrderServiceImpl gọi hàm saveAllAndFlush() của PassengerTicketRepository. Hàm này lưu cùng lúc nhiều PassengerTicket và ghi xuống cơ sở dữ liệu ngay.
42. PassengerTicketRepository trả các vé đã lưu về TicketOrderServiceImpl.
43. TicketOrderServiceImpl gọi hàm setStatus() của TicketOrder. Hàm này ghi giá trị mới vào thuộc tính Status của TicketOrder.
44. TicketOrderServiceImpl gọi hàm saveAndFlush() của TicketOrderRepository. Hàm này lưu TicketOrder và ghi xuống cơ sở dữ liệu ngay.
45. TicketOrderServiceImpl trả PayTicketOrderResponse về TicketOrderController.
46. TicketOrderController trả ApiResponse về BuyTicketFlow.
47. BuyTicketFlow hiển thị Mua vé thành công.

Hình 2.40. Biểu đồ tuần tự mua vé, giai đoạn thanh toán và phát hành vé

Hủy vé và hoàn tiền có các bước sau.
1. Hành khách bấm Hủy vé rồi bấm Hủy vé trong hộp xác nhận.
2. MyTicketsList tự gọi hàm onCancel(). Hàm này gửi yêu cầu hủy vé.
3. MyTicketsList gửi yêu cầu POST /api/v1/passenger-tickets/{passengerTicketId}/cancel tới PassengerTicketController.
4. PassengerTicketController gọi hàm cancelTicket() của TicketOrderServiceImpl. Hàm này chạy việc hủy vé một lần theo khóa chống trùng.
5. TicketOrderServiceImpl tự gọi hàm doCancelTicket(). Hàm này kiểm tra vé chưa dùng và chưa phân bổ, hoàn phần đã trả vào ví và đánh dấu vé đã hủy.
6. TicketOrderServiceImpl gọi hàm findMine() của PassengerAccountServiceImpl. Hàm này lấy tài khoản đi lại đang mở của người đăng nhập.
7. PassengerAccountServiceImpl trả TransitAccountResponse về TicketOrderServiceImpl.
8. TicketOrderServiceImpl gọi hàm findById() của PassengerTicketRepository. Hàm này đọc PassengerTicket theo mã.
9. PassengerTicketRepository trả PassengerTicket về TicketOrderServiceImpl.
10. TicketOrderServiceImpl gọi hàm getStatus() của PassengerTicket. Hàm này đọc thuộc tính Status của PassengerTicket.
11. PassengerTicket tự khởi tạo bằng hàm khởi tạo PassengerTicket().
12. PassengerTicket trả trạng thái vé về TicketOrderServiceImpl.
13. TicketOrderServiceImpl gọi hàm getAllocationStatus() của PassengerTicket. Hàm này đọc thuộc tính AllocationStatus của PassengerTicket.
14. PassengerTicket trả trạng thái phân bổ của vé về TicketOrderServiceImpl.
15. TicketOrderServiceImpl gọi hàm findById() của TicketOrderLineRepository. Hàm này đọc TicketOrderLine theo mã.
16. TicketOrderLineRepository trả TicketOrderLine về TicketOrderServiceImpl.
17. TicketOrderServiceImpl gọi hàm getTicketOrderId() của TicketOrderLine. Hàm này đọc thuộc tính TicketOrderId của TicketOrderLine.
18. TicketOrderLine tự khởi tạo bằng hàm khởi tạo TicketOrderLine().
19. TicketOrderLine trả mã đơn hàng về TicketOrderServiceImpl.
20. TicketOrderServiceImpl gọi hàm builder() của Payment. Hàm này tạo một Payment mới trong bộ nhớ.
21. Payment tự khởi tạo bằng hàm khởi tạo Payment().
22. Payment trả Payment mới của khoản hoàn tiền về TicketOrderServiceImpl.
23. TicketOrderServiceImpl gọi hàm post() của LedgerServiceImpl. Hàm này ghi một dòng sổ cái và cập nhật số dư trong cùng một giao dịch.
24. LedgerServiceImpl gọi hàm credit() của AccountBalanceJdbcRepository. Hàm này cộng số tiền vào số dư của ví.
25. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: UPDATE AccountBalance cộng tiền hoàn.
26. AccountBalance tự khởi tạo bằng hàm khởi tạo AccountBalance().
27. AccountBalance trả số dư mới về AccountBalanceJdbcRepository.
28. AccountBalanceJdbcRepository trả số dư mới về LedgerServiceImpl.
29. LedgerServiceImpl gọi hàm insert() của LedgerEntryJdbcRepository. Hàm này thêm một dòng mới cho LedgerEntry.
30. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: INSERT LedgerEntry dòng hoàn tiền.
31. LedgerEntry tự khởi tạo bằng hàm khởi tạo LedgerEntry().
32. LedgerEntry trả mã dòng sổ cái về LedgerEntryJdbcRepository.
33. LedgerEntryJdbcRepository trả ledgerEntryId về LedgerServiceImpl.
34. LedgerServiceImpl trả LedgerEntryRecord về TicketOrderServiceImpl.
35. TicketOrderServiceImpl gọi hàm setLedgerEntryId() của Payment. Hàm này ghi giá trị mới vào thuộc tính LedgerEntryId của Payment.
36. TicketOrderServiceImpl gọi hàm saveAndFlush() của PaymentRepository. Hàm này lưu Payment và ghi xuống cơ sở dữ liệu ngay.
37. PaymentRepository trả Payment về TicketOrderServiceImpl.
38. TicketOrderServiceImpl gọi hàm setStatus() của PassengerTicket. Hàm này ghi giá trị mới vào thuộc tính Status của PassengerTicket.
39. TicketOrderServiceImpl gọi hàm saveAndFlush() của PassengerTicketRepository. Hàm này lưu PassengerTicket và ghi xuống cơ sở dữ liệu ngay.
40. PassengerTicketRepository trả PassengerTicket đã hủy về TicketOrderServiceImpl.
41. TicketOrderServiceImpl trả PassengerTicketResponse về PassengerTicketController.
42. PassengerTicketController trả ApiResponse về MyTicketsList.
43. MyTicketsList cập nhật danh sách vé.

Hình 2.41. Biểu đồ tuần tự hủy vé và hoàn tiền

**● Use case: Chạy phân bổ doanh thu vé**

Nhân viên bù trừ tạo kỳ, hệ thống chia doanh thu của vé thời gian cho các tuyến theo trọng số. Phép chia chỉ dùng số nguyên đồng và tổng các phần bằng đúng giá vé.

Các bước của biểu đồ như sau.
1. Nhân viên bù trừ chọn tháng đối soát và bấm Tạo kỳ mới.
2. CreateRunModal tự gọi hàm handleSubmit(). Hàm này gửi yêu cầu chạy phân bổ doanh thu của kỳ.
3. CreateRunModal gửi yêu cầu POST /api/v1/settlement-runs/{settlementRunId}/allocation-jobs tới SettlementRunController.
4. SettlementRunController gọi hàm runAllocationJob() của SettlementRunServiceImpl. Hàm này gọi việc phân bổ doanh thu cho các cửa sổ tháng đến hạn trong kỳ.
5. SettlementRunServiceImpl gọi hàm findById() của SettlementRunRepository. Hàm này đọc SettlementRun theo mã.
6. SettlementRunRepository trả SettlementRun về SettlementRunServiceImpl.
7. SettlementRunServiceImpl gọi hàm getPeriodEnd() của SettlementRun. Hàm này đọc thuộc tính PeriodEnd của SettlementRun.
8. SettlementRun tự khởi tạo bằng hàm khởi tạo SettlementRun().
9. SettlementRun trả ngày cuối kỳ về SettlementRunServiceImpl.
10. SettlementRunServiceImpl gọi hàm allocateDueWindows() của PassAllocationServiceImpl. Hàm này phân bổ doanh thu của mọi vé thời gian có cửa sổ tháng đã kết thúc.
11. PassAllocationServiceImpl gọi hàm timePassesActivatedBy() của SalesQueryServiceImpl. Hàm này lấy các vé thời gian đã kích hoạt tới ngày chốt.
12. SalesQueryServiceImpl gọi hàm findByActivatedAtIsNotNullAndActivatedAtLessThanEqualAndStatusIn() của PassengerTicketRepository. Hàm này đọc PassengerTicket theo điều kiện nêu trong tên hàm.
13. PassengerTicketRepository trả list of PassengerTicket về SalesQueryServiceImpl.
14. SalesQueryServiceImpl gọi hàm getPricePaidVnd() của PassengerTicket. Hàm này đọc thuộc tính PricePaidVnd của PassengerTicket.
15. PassengerTicket tự khởi tạo bằng hàm khởi tạo PassengerTicket().
16. PassengerTicket trả giá vé đã trả về SalesQueryServiceImpl.
17. SalesQueryServiceImpl trả list of TimePassForAllocation về PassAllocationServiceImpl.
18. PassAllocationServiceImpl gọi hàm monthlyWindows() của DtiAllocationCalculator. Hàm này chia thời hạn của vé thành các cửa sổ tháng.
19. DtiAllocationCalculator trả các cửa sổ tháng về PassAllocationServiceImpl.
20. PassAllocationServiceImpl gọi hàm splitByDays() của DtiAllocationCalculator. Hàm này chia giá vé cho từng tháng theo số ngày.
21. DtiAllocationCalculator trả phần giá của từng tháng về PassAllocationServiceImpl.
22. PassAllocationServiceImpl gọi hàm existsByPassengerTicketIdAndWindowStartAndWindowEndAndStatusNot() của PassAllocationRepository.
23. PassAllocationRepository trả chưa phân bổ về PassAllocationServiceImpl.
24. PassAllocationServiceImpl tự gọi hàm allocateWindow(). Hàm này tính trọng số của từng tuyến trong một cửa sổ và lưu phân bổ.
25. PassAllocationServiceImpl gọi hàm ridesOfTicketInWindow() của RideQueryImpl. Hàm này lấy các chuyến của vé trong cửa sổ, gộp theo tuyến.
26. RideQueryImpl gọi hàm aggregateByTicket() của RideJdbcRepository. Hàm này đếm số lần lên và cộng cự ly của vé theo tuyến.
27. RideJdbcRepository làm việc với thực thể Ride: SELECT Ride các chuyến của vé trong cửa sổ, gộp theo tuyến.
28. Ride tự khởi tạo bằng hàm khởi tạo Ride().
29. Ride trả số lần lên và cự ly theo tuyến về RideJdbcRepository.
30. RideJdbcRepository trả list of RouteUsage về RideQueryImpl.
31. RideQueryImpl trả list of RouteUsage về PassAllocationServiceImpl.
32. PassAllocationServiceImpl gọi hàm getFareWeightRate() của FareServiceImpl. Hàm này lấy giá mở cửa và giá mỗi km của loại xe trong ngày.
33. FareServiceImpl gọi hàm findActive() của FareRuleRepository. Hàm này đọc quy tắc giá đang áp dụng.
34. FareRuleRepository trả FareRule về FareServiceImpl.
35. FareServiceImpl gọi hàm getBaseFareVnd() của FareRule. Hàm này đọc thuộc tính BaseFareVnd của FareRule.
36. FareRule tự khởi tạo bằng hàm khởi tạo FareRule().
37. FareRule trả giá mở cửa về FareServiceImpl.
38. FareServiceImpl trả FareWeightRateResponse về PassAllocationServiceImpl.
39. PassAllocationServiceImpl gọi hàm weightMilli() của DtiAllocationCalculator. Hàm này tính trọng số của tuyến từ số lần lên và cự ly.
40. DtiAllocationCalculator trả trọng số của tuyến về PassAllocationServiceImpl.
41. PassAllocationServiceImpl gọi hàm builder() của PassAllocation. Hàm này tạo một PassAllocation mới trong bộ nhớ.
42. PassAllocation tự khởi tạo bằng hàm khởi tạo PassAllocation().
43. PassAllocation trả PassAllocation mới ở trạng thái đã tính về PassAllocationServiceImpl.
44. PassAllocationServiceImpl gọi hàm save() của PassAllocationRepository. Hàm này lưu PassAllocation: thêm dòng mới hoặc cập nhật dòng đã có.
45. PassAllocationRepository trả PassAllocation về PassAllocationServiceImpl.
46. PassAllocationServiceImpl gọi hàm splitByWeight() của DtiAllocationCalculator. Hàm này chia giá vé cho các tuyến theo trọng số, làm tròn để tổng đúng bằng giá.
47. DtiAllocationCalculator trả phần tiền của từng tuyến, tổng đúng bằng giá vé về PassAllocationServiceImpl.
48. PassAllocationServiceImpl gọi hàm builder() của PassAllocationLine. Hàm này tạo một PassAllocationLine mới trong bộ nhớ.
49. PassAllocationLine tự khởi tạo bằng hàm khởi tạo PassAllocationLine().
50. PassAllocationLine trả PassAllocationLine mới của một tuyến về PassAllocationServiceImpl.
51. PassAllocationServiceImpl gọi hàm save() của PassAllocationLineRepository. Hàm này lưu PassAllocationLine: thêm dòng mới hoặc cập nhật dòng đã có.
52. PassAllocationLineRepository trả PassAllocationLine về PassAllocationServiceImpl.
53. PassAllocationServiceImpl trả đã phân bổ về SettlementRunServiceImpl.
54. SettlementRunServiceImpl trả SettlementRunDetailResponse về SettlementRunController.
55. SettlementRunController trả ApiResponse về CreateRunModal.
56. CreateRunModal báo đã mở kỳ, chạy phân bổ và tính kỳ thành công.

Hình 2.42. Biểu đồ tuần tự phân bổ doanh thu vé thời gian

Bảng 2.84. Thực thể tham gia các chức năng ví, thẻ, vé và phân bổ của phân hệ Thu

| Thực thể | Bảng cơ sở dữ liệu | Cách truy cập | Việc hệ thống làm với thực thể | Hình |
|---|---|---|---|---|
| TransitAccount | tblTransitAccount | JPA | Đọc ví, kiểm tra chủ ví và trạng thái ví | 2.39 |
| AccountBalance | tblAccountBalance | JPA và JDBC | Đọc số dư, trừ giá vé, cộng tiền hoàn | 2.40, 2.41 |
| LedgerEntry | tblLedgerEntry | JDBC | Đọc các dòng tạm giữ và sao kê, ghi dòng mua vé, dòng hoàn tiền | 2.40, 2.41 |
| Ride | tblRide | JDBC | Đọc điểm lên và điểm xuống, tổng hợp chuyến cho sao kê, chi tiêu và phân bổ | 2.42 |
| Passenger | tblPassenger | JPA | Đọc hành khách theo tài khoản đăng nhập | 2.40 |
| FareMedium | tblFareMedium | JPA | Tạo thẻ ảo mới, đọc thẻ để cấp mã QR | 2.40 |
| TicketProduct | tblTicketProduct | JPA | Đọc loại vé theo mã | 2.41 |
| TicketOrder | tblTicketOrder | JPA | Tạo đơn chờ thanh toán, đổi trạng thái sang đã trả rồi đã phát hành | 2.39, 2.40 |
| TicketOrderLine | tblTicketOrderLine | JPA | Tạo dòng đơn hàng, đọc dòng đơn khi hủy vé | 2.39, 2.41 |
| Payment | tblPayment | JPA | Tạo khoản thanh toán mua vé và khoản hoàn tiền | 2.40, 2.41 |
| PassengerTicket | tblPassengerTicket | JPA | Tạo vé khi thanh toán, đổi trạng thái sang đã hủy, đọc vé cho phân bổ | 2.40, 2.41, 2.42 |
| SettlementRun | tblSettlementRun | JPA | Đọc ngày cuối kỳ để chạy phân bổ | 2.44 |
| FareRule | tblFareRule | JPA | Đọc giá mở cửa và giá mỗi km để tính trọng số | 2.44 |
| PassAllocation | tblPassAllocation | JPA | Tạo phân bổ của một vé trong một cửa sổ tháng | 2.44 |
| PassAllocationLine | tblPassAllocationLine | JPA | Tạo dòng phân bổ theo tuyến | 2.44 |

Khóa chống trùng (IdempotencyKey, bảng tblIdempotencyKey) và thông báo (Notification) cũng tham gia ở các chức năng mua vé và hủy vé nhưng không vẽ thành thông điệp riêng để biểu đồ không quá dài.
