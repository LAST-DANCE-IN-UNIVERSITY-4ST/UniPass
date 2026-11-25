Các biểu đồ tuần tự của phân hệ Đo dưới đây ở mức thiết kế và được vẽ theo kịch bản phiên bản 3 [16]. Mỗi thông điệp trong biểu đồ là một hàm của một lớp thật trong chương trình, và mỗi bước của kịch bản ứng với đúng một thông điệp mang cùng số thứ tự trên biểu đồ. Các lớp xếp từ trái sang phải theo tầng: người dùng, màn hình, bộ tiếp nhận, dịch vụ, kho dữ liệu (repository), rồi thực thể. Tầng dữ liệu được vẽ đúng như Spring Boot làm việc. Dịch vụ không chạm cơ sở dữ liệu trực tiếp mà gọi hàm của kho dữ liệu: find để đọc, save hoặc insert để thêm, save sau khi gọi hàm set của thực thể hoặc update để sửa. Với thực thể do JPA quản lý, nơi tạo dòng mới sẽ tạo thực thể bằng hàm builder().build() rồi mới gọi save. Với các kho dữ liệu viết bằng JDBC, mỗi câu lệnh INSERT, SELECT hoặc UPDATE là một thông điệp tới thực thể tương ứng. Bảng 2.37 ở cuối phần Đo liệt kê mọi thực thể tham gia. Những việc phụ, như ghi nhật ký hay đóng gói dữ liệu trả về, không vẽ thành thông điệp riêng mà được nêu ngay trong bước liên quan.

**● Use case: Quẹt thẻ lên xe hoặc vào ga**

Kịch bản phiên bản 3 của chức năng quẹt thẻ lên xe buýt hoặc vào ga metro bằng ví như sau.
1. Hành khách đưa mã QR của thẻ ảo vào đầu đọc.
2. GateTapPanel tự gọi hàm submitQr(). Hàm này cắt khoảng trắng của mã, chặn gửi trùng một mã trong thời gian ngắn và tạo số thứ tự cho lần quẹt.
3. GateTapPanel gửi yêu cầu POST /api/v1/taps tới TapController.
4. TapController gọi hàm processTap() của TapServiceImpl. Hàm này là điểm vào của dịch vụ quẹt thẻ, bắt lỗi và ghi lần quẹt bị từ chối.
5. TapServiceImpl tự gọi hàm processTapChecked(). Hàm này kiểm tra lần quẹt gửi lại, thiết bị, tuyến, điểm dừng, nhận ra thẻ rồi chọn quẹt lên hoặc quẹt xuống.
6. TapServiceImpl gọi hàm findByQr() của FareMediumServiceImpl. Hàm này kiểm tra chữ ký và độ mới của mã QR rồi trả về thẻ và ví của hành khách.
7. FareMediumServiceImpl gọi hàm findById() của FareMediumRepository. Hàm này đọc FareMedium theo mã.
8. FareMediumRepository trả FareMedium về FareMediumServiceImpl.
9. FareMediumServiceImpl gọi hàm getMediumType() của FareMedium. Hàm này đọc thuộc tính MediumType của FareMedium.
10. FareMedium tự khởi tạo bằng hàm khởi tạo FareMedium().
11. FareMedium trả loại thẻ về FareMediumServiceImpl.
12. FareMediumServiceImpl trả FareMediumLookup về TapServiceImpl.
13. TapServiceImpl tự gọi hàm tapIn(). Hàm này xử lý lần quẹt lên: mở chuyến và giữ cước.
14. TapServiceImpl tự gọi hàm decideCoverage(). Hàm này chọn cách tính tiền cho chuyến: miễn vé, vé thời gian còn hạn hoặc trả bằng ví.
15. TapServiceImpl tự gọi hàm writeTap(). Hàm này ghi lần quẹt vào dữ liệu.
16. TapServiceImpl gọi hàm insert() của TapEventJdbcRepository. Hàm này thêm một dòng mới cho TapEvent.
17. TapEventJdbcRepository làm việc với thực thể TapEvent: INSERT TapEvent lần quẹt thẻ lên.
18. TapEvent tự khởi tạo bằng hàm khởi tạo TapEvent().
19. TapEvent trả mã lần quẹt về TapEventJdbcRepository.
20. TapEventJdbcRepository trả tapEventId về TapServiceImpl.
21. TapServiceImpl gọi hàm insertOpen() của RideJdbcRepository. Hàm này thêm một chuyến ở trạng thái đang mở.
22. RideJdbcRepository làm việc với thực thể Ride: INSERT Ride chuyến đang mở.
23. Ride tự khởi tạo bằng hàm khởi tạo Ride().
24. Ride trả mã chuyến về RideJdbcRepository.
25. RideJdbcRepository trả rideId về TapServiceImpl.
26. TapServiceImpl gọi hàm holdFare() của RideWalletServiceImpl. Hàm này tạm giữ cước tính đến cuối tuyến.
27. RideWalletServiceImpl tự gọi hàm postOnce(). Hàm này khóa số dư, trả lại kết quả cũ nếu đã ghi, từ chối khi số dư thiếu, rồi ghi đúng một dòng sổ cái.
28. RideWalletServiceImpl gọi hàm lock() của AccountBalanceJdbcRepository. Hàm này khóa dòng số dư của ví để hai lần trừ tiền không chạy cùng lúc.
29. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: SELECT AccountBalance FOR UPDATE khóa dòng số dư.
30. AccountBalance tự khởi tạo bằng hàm khởi tạo AccountBalance().
31. AccountBalance trả số dư về AccountBalanceJdbcRepository.
32. AccountBalanceJdbcRepository trả số dư về RideWalletServiceImpl.
33. RideWalletServiceImpl gọi hàm post() của LedgerServiceImpl. Hàm này ghi một dòng sổ cái và cập nhật số dư trong cùng một giao dịch.
34. LedgerServiceImpl gọi hàm debit() của AccountBalanceJdbcRepository. Hàm này trừ số tiền khỏi số dư của ví.
35. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: UPDATE AccountBalance trừ số tiền giữ.
36. AccountBalance trả số dư mới về AccountBalanceJdbcRepository.
37. AccountBalanceJdbcRepository trả số dư mới về LedgerServiceImpl.
38. LedgerServiceImpl gọi hàm insert() của LedgerEntryJdbcRepository. Hàm này thêm một dòng mới cho LedgerEntry.
39. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: INSERT LedgerEntry dòng tạm giữ cước.
40. LedgerEntry tự khởi tạo bằng hàm khởi tạo LedgerEntry().
41. LedgerEntry trả mã dòng sổ cái về LedgerEntryJdbcRepository.
42. LedgerEntryJdbcRepository trả ledgerEntryId về LedgerServiceImpl.
43. LedgerServiceImpl trả LedgerEntryRecord về RideWalletServiceImpl.
44. RideWalletServiceImpl trả FareHoldResult về TapServiceImpl.
45. TapServiceImpl gọi hàm updateAfterTapIn() của RideJdbcRepository. Hàm này ghi số tiền giữ và mã quy tắc giá vào chuyến.
46. RideJdbcRepository làm việc với thực thể Ride: UPDATE Ride số tiền giữ và mã quy tắc giá.
47. Ride trả chuyến đã cập nhật về RideJdbcRepository.
48. RideJdbcRepository trả đã cập nhật chuyến về TapServiceImpl.
49. TapServiceImpl trả TapResponse về TapController.
50. TapController trả ApiResponse về GateTapPanel.
51. GateTapPanel cho qua cổng hoặc báo từ chối.

Hình 2.18. Biểu đồ tuần tự quẹt thẻ lên xe hoặc vào ga

**● Use case: Quẹt thẻ xuống xe hoặc ra ga**

Kịch bản phiên bản 3 của chức năng quẹt thẻ khi xuống xe buýt hoặc ra ga metro, và hệ thống chốt tiền của chuyến, như sau.
1. Hành khách đưa mã QR vào đầu đọc khi xuống xe hoặc ra ga.
2. GateTapPanel tự gọi hàm submitQr(). Hàm này cắt khoảng trắng của mã, chặn gửi trùng một mã trong thời gian ngắn và tạo số thứ tự cho lần quẹt.
3. GateTapPanel gửi yêu cầu POST /api/v1/taps tới TapController.
4. TapController gọi hàm processTap() của TapServiceImpl. Hàm này là điểm vào của dịch vụ quẹt thẻ, bắt lỗi và ghi lần quẹt bị từ chối.
5. TapServiceImpl tự gọi hàm processTapChecked(). Hàm này kiểm tra lần quẹt gửi lại, thiết bị, tuyến, điểm dừng, nhận ra thẻ rồi chọn quẹt lên hoặc quẹt xuống.
6. TapServiceImpl tự gọi hàm tapOut(). Hàm này xử lý lần quẹt xuống: chốt tiền và đóng chuyến.
7. TapServiceImpl gọi hàm findOpenByFareMedium() của RideJdbcRepository. Hàm này tìm chuyến đang mở của thẻ.
8. RideJdbcRepository làm việc với thực thể Ride: SELECT Ride chuyến đang mở của thẻ.
9. Ride tự khởi tạo bằng hàm khởi tạo Ride().
10. Ride trả chuyến đang mở về RideJdbcRepository.
11. RideJdbcRepository trả RideRecord về TapServiceImpl.
12. TapServiceImpl tự gọi hàm writeTap(). Hàm này ghi lần quẹt vào dữ liệu.
13. TapServiceImpl gọi hàm insert() của TapEventJdbcRepository. Hàm này thêm một dòng mới cho TapEvent.
14. TapEventJdbcRepository làm việc với thực thể TapEvent: INSERT TapEvent lần quẹt thẻ xuống.
15. TapEvent tự khởi tạo bằng hàm khởi tạo TapEvent().
16. TapEvent trả mã lần quẹt về TapEventJdbcRepository.
17. TapEventJdbcRepository trả tapEventId về TapServiceImpl.
18. Nếu xe buýt trả bằng ví: TapServiceImpl tự gọi hàm releaseBusHoldAtExit(). Hàm này tính phần hoàn khi xuống xe buýt, hoàn đủ khi cả chuyến được miễn cước.
19. TapServiceImpl gọi hàm releaseFare() của RideWalletServiceImpl. Hàm này hoàn phần cước giữ thừa.
20. RideWalletServiceImpl gọi hàm findActiveByRide() của LedgerEntryJdbcRepository. Hàm này tìm dòng sổ cái còn hiệu lực của chuyến theo loại dòng.
21. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: SELECT LedgerEntry dòng tạm giữ cước của chuyến.
22. LedgerEntry tự khởi tạo bằng hàm khởi tạo LedgerEntry().
23. LedgerEntry trả dòng tạm giữ về LedgerEntryJdbcRepository.
24. LedgerEntryJdbcRepository trả LedgerEntryRecord về RideWalletServiceImpl.
25. RideWalletServiceImpl gọi hàm lock() của AccountBalanceJdbcRepository. Hàm này khóa dòng số dư của ví để hai lần trừ tiền không chạy cùng lúc.
26. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: SELECT AccountBalance FOR UPDATE khóa dòng số dư.
27. AccountBalance tự khởi tạo bằng hàm khởi tạo AccountBalance().
28. AccountBalance trả số dư về AccountBalanceJdbcRepository.
29. AccountBalanceJdbcRepository trả số dư về RideWalletServiceImpl.
30. RideWalletServiceImpl gọi hàm post() của LedgerServiceImpl. Hàm này ghi một dòng sổ cái và cập nhật số dư trong cùng một giao dịch.
31. LedgerServiceImpl gọi hàm credit() của AccountBalanceJdbcRepository. Hàm này cộng số tiền vào số dư của ví.
32. AccountBalanceJdbcRepository làm việc với thực thể AccountBalance: UPDATE AccountBalance cộng phần tiền giữ thừa.
33. AccountBalance trả số dư mới về AccountBalanceJdbcRepository.
34. AccountBalanceJdbcRepository trả số dư mới về LedgerServiceImpl.
35. LedgerServiceImpl gọi hàm insert() của LedgerEntryJdbcRepository. Hàm này thêm một dòng mới cho LedgerEntry.
36. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: INSERT LedgerEntry dòng hoàn cước.
37. LedgerEntry trả mã dòng sổ cái về LedgerEntryJdbcRepository.
38. LedgerEntryJdbcRepository trả ledgerEntryId về LedgerServiceImpl.
39. LedgerServiceImpl trả LedgerEntryRecord về RideWalletServiceImpl.
40. RideWalletServiceImpl trả FareReleaseResult về TapServiceImpl.
41. Nếu không: TapServiceImpl tự gọi hàm chargeMetroAtExit(). Hàm này chuẩn bị lệnh trừ cước metro khi ra ga.
42. TapServiceImpl gọi hàm chargeFare() của RideWalletServiceImpl. Hàm này trừ cước metro một lần cho cặp ga đi và ga đến.
43. RideWalletServiceImpl gọi hàm post() của LedgerServiceImpl. Hàm này ghi một dòng sổ cái và cập nhật số dư trong cùng một giao dịch.
44. LedgerServiceImpl gọi hàm insert() của LedgerEntryJdbcRepository. Hàm này thêm một dòng mới cho LedgerEntry.
45. LedgerEntryJdbcRepository làm việc với thực thể LedgerEntry: INSERT LedgerEntry dòng trừ cước metro.
46. LedgerEntry trả mã dòng sổ cái về LedgerEntryJdbcRepository.
47. LedgerEntryJdbcRepository trả ledgerEntryId về LedgerServiceImpl.
48. LedgerServiceImpl trả LedgerEntryRecord về RideWalletServiceImpl.
49. RideWalletServiceImpl trả FareChargeResult về TapServiceImpl.
50. TapServiceImpl gọi hàm completeRide() của RideJdbcRepository. Hàm này đóng chuyến và ghi điểm xuống, cự ly và số tiền cuối cùng.
51. RideJdbcRepository làm việc với thực thể Ride: UPDATE Ride đóng chuyến, ghi điểm xuống, cự ly và số tiền cuối.
52. Ride trả chuyến đã đóng về RideJdbcRepository.
53. RideJdbcRepository trả chuyến đã đóng về TapServiceImpl.
54. TapServiceImpl tự gọi hàm notifyRideCharged(). Hàm này báo cho hành khách số tiền của chuyến.
55. TapServiceImpl gọi hàm publish() của NotificationPublisherImpl. Hàm này tạo và lưu thông báo cho hành khách.
56. NotificationPublisherImpl gọi hàm builder() của Notification. Hàm này tạo một Notification mới trong bộ nhớ.
57. Notification tự khởi tạo bằng hàm khởi tạo Notification().
58. Notification trả Notification mới về NotificationPublisherImpl.
59. NotificationPublisherImpl gọi hàm save() của NotificationRepository. Hàm này lưu Notification: thêm dòng mới hoặc cập nhật dòng đã có.
60. NotificationRepository trả Notification về NotificationPublisherImpl.
61. NotificationPublisherImpl trả đã lưu thông báo về TapServiceImpl.
62. TapServiceImpl trả TapResponse về TapController.
63. TapController trả ApiResponse về GateTapPanel.
64. GateTapPanel cho ra khỏi cổng.

Ghi chú trên biểu đồ: Cả điểm lên và điểm xuống trong Vành đai 1 thì miễn cước buýt Metro trả bằng ví, không có tiền giữ trước

Hình 2.19. Biểu đồ tuần tự quẹt thẻ xuống xe hoặc ra ga

**● Use case: Xem gợi ý hành trình**

Kịch bản phiên bản 3 của chức năng gợi ý hành trình từ điểm đi đến điểm đến bằng xe buýt và metro như sau.
1. Hành khách chọn điểm đi, điểm đến và bấm tìm đường.
2. DirectionsScreen tự gọi hàm search(). Hàm này lấy điểm đi, điểm đến và gửi yêu cầu tìm đường.
3. DirectionsScreen gửi yêu cầu POST /api/v1/journeys/recommend tới JourneyController.
4. JourneyController gọi hàm recommend() của JourneyRecommendationServiceImpl. Hàm này dựng các hành trình gợi ý từ điểm đi đến điểm đến.
5. JourneyRecommendationServiceImpl tự gọi hàm loadSnapshot(). Hàm này đọc mạng lưới điểm dừng, tuyến và biến thể đang hoạt động trong ngày.
6. JourneyRecommendationServiceImpl gọi hàm findByStatusOrderByStopId() của StopRepository. Hàm này đọc Stop theo điều kiện nêu trong tên hàm.
7. StopRepository trả list of Stop về JourneyRecommendationServiceImpl.
8. JourneyRecommendationServiceImpl gọi hàm findByStatusOrderByRouteId() của RouteRepository. Hàm này đọc Route theo điều kiện nêu trong tên hàm.
9. RouteRepository trả list of Route về JourneyRecommendationServiceImpl.
10. JourneyRecommendationServiceImpl gọi hàm findValidOn() của RouteVariantRepository. Hàm này đọc RouteVariant theo điều kiện nêu trong tên hàm.
11. RouteVariantRepository trả list of RouteVariant về JourneyRecommendationServiceImpl.
12. JourneyRecommendationServiceImpl gọi hàm findByRouteVariantIdInOrderByRouteVariantIdAscSeqNoAsc() của RouteVariantStopRepository. Hàm này đọc RouteVariantStop theo điều kiện nêu trong tên hàm.
13. RouteVariantStopRepository trả list of RouteVariantStop về JourneyRecommendationServiceImpl.
14. JourneyRecommendationServiceImpl gọi hàm getRouteVariantId() của RouteVariantStop. Hàm này đọc thuộc tính RouteVariantId của RouteVariantStop.
15. RouteVariantStop tự khởi tạo bằng hàm khởi tạo RouteVariantStop().
16. RouteVariantStop trả mã biến thể của điểm dừng về JourneyRecommendationServiceImpl.
17. JourneyRecommendationServiceImpl gọi hàm getRouteVariantId() của RouteVariant. Hàm này đọc thuộc tính RouteVariantId của RouteVariant.
18. RouteVariant tự khởi tạo bằng hàm khởi tạo RouteVariant().
19. RouteVariant trả mã biến thể về JourneyRecommendationServiceImpl.
20. JourneyRecommendationServiceImpl gọi hàm getRouteName() của Route. Hàm này đọc thuộc tính RouteName của Route.
21. Route tự khởi tạo bằng hàm khởi tạo Route().
22. Route trả tên tuyến về JourneyRecommendationServiceImpl.
23. JourneyRecommendationServiceImpl gọi hàm getLatitude() của Stop. Hàm này đọc thuộc tính Latitude của Stop.
24. Stop tự khởi tạo bằng hàm khởi tạo Stop().
25. Stop trả vĩ độ của điểm dừng về JourneyRecommendationServiceImpl.
26. JourneyRecommendationServiceImpl tự gọi hàm resolve(). Hàm này đổi điểm người dùng chọn thành điểm dừng hoặc tọa độ.
27. JourneyRecommendationServiceImpl tự gọi hàm nearby(). Hàm này tìm các điểm dừng gần điểm đã chọn.
28. JourneyRecommendationServiceImpl gọi hàm findMyOpenAccountId() của PassengerAccountServiceImpl. Hàm này tìm ví đang mở của hành khách đang đăng nhập.
29. PassengerAccountServiceImpl gọi hàm findByUserAccountId() của PassengerRepository. Hàm này tìm hồ sơ hành khách theo tài khoản đăng nhập.
30. PassengerRepository trả Passenger về PassengerAccountServiceImpl.
31. PassengerAccountServiceImpl gọi hàm getPassengerId() của Passenger. Hàm này đọc thuộc tính PassengerId của Passenger.
32. Passenger tự khởi tạo bằng hàm khởi tạo Passenger().
33. Passenger trả mã hành khách về PassengerAccountServiceImpl.
34. PassengerAccountServiceImpl gọi hàm findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc() của TransitAccountRepository. Hàm này đọc TransitAccount theo điều kiện nêu trong tên hàm.
35. TransitAccountRepository trả TransitAccount về PassengerAccountServiceImpl.
36. PassengerAccountServiceImpl gọi hàm getTransitAccountId() của TransitAccount. Hàm này đọc thuộc tính TransitAccountId của TransitAccount.
37. TransitAccount tự khởi tạo bằng hàm khởi tạo TransitAccount().
38. TransitAccount trả mã ví về PassengerAccountServiceImpl.
39. PassengerAccountServiceImpl trả mã ví nếu có về JourneyRecommendationServiceImpl.
40. JourneyRecommendationServiceImpl gọi hàm plan() của JourneyPlanner. Hàm này tìm các hành trình có thể đi.
41. JourneyPlanner trả danh sách RawJourney về JourneyRecommendationServiceImpl.
42. JourneyRecommendationServiceImpl tự gọi hàm rank(). Hàm này tính giá, chấm điểm và xếp hạng các hành trình.
43. JourneyRecommendationServiceImpl gọi hàm calculateFare() của FareServiceImpl. Hàm này tính giá một hành trình bằng công thức duy nhất của máy chủ.
44. FareServiceImpl gọi hàm findActive() của FareRuleRepository. Hàm này đọc quy tắc giá đang áp dụng.
45. FareRuleRepository trả FareRule về FareServiceImpl.
46. FareServiceImpl gọi hàm getBaseFareVnd() của FareRule. Hàm này đọc thuộc tính BaseFareVnd của FareRule.
47. FareRule tự khởi tạo bằng hàm khởi tạo FareRule().
48. FareRule trả giá mở cửa về FareServiceImpl.
49. FareServiceImpl trả FareQuoteResponse về JourneyRecommendationServiceImpl.
50. JourneyRecommendationServiceImpl gọi hàm filter() của JourneyParetoFilter. Hàm này loại các hành trình bị hành trình khác vượt trội.
51. JourneyParetoFilter trả các hành trình không bị vượt trội về JourneyRecommendationServiceImpl.
52. JourneyRecommendationServiceImpl trả JourneyRecommendResponse về JourneyController.
53. JourneyController trả ApiResponse về DirectionsScreen.
54. DirectionsScreen hiển thị hành trình, đánh dấu Gợi ý cho bạn.

Hình 2.20. Biểu đồ tuần tự gợi ý hành trình

Các thực thể sau tham gia nhưng chưa vẽ thành thông điệp riêng để biểu đồ không quá dài: AfcDevice, Route và Stop (kiểm tra thiết bị, tuyến và điểm dừng đang hoạt động khi quẹt), PassengerEntitlement, PassengerTicket và TicketProduct (chọn cách tính tiền theo miễn vé, vé thời gian hoặc ví), VehicleAssignment, Vehicle, RouteVariant và RouteVariantStop (xác định chuyến xe khi đầu đọc gắn trên xe buýt), TransitAccount (kiểm tra ví đang hoạt động), IdempotencyKey (chống tính tiền hai lần khi gửi lại cùng một lần quẹt).

Bảng 2.37. Thực thể tham gia các chức năng của phân hệ Đo

| Thực thể | Bảng cơ sở dữ liệu | Cách truy cập | Việc hệ thống làm với thực thể | Hình |
|---|---|---|---|---|
| FareMedium | tblFareMedium | JPA | Đọc thẻ theo mã trong mã QR, đọc loại thẻ | 2.18 |
| TapEvent | tblTapEvent | JDBC | Thêm một dòng cho mỗi lần quẹt, lên hoặc xuống | 2.18, 2.19 |
| Ride | tblRide | JDBC | Thêm chuyến đang mở khi quẹt lên, ghi số tiền giữ, đóng chuyến khi quẹt xuống | 2.18, 2.19 |
| AccountBalance | tblAccountBalance | JDBC | Khóa dòng số dư, trừ tiền giữ hoặc cước, cộng phần giữ thừa | 2.18, 2.19 |
| LedgerEntry | tblLedgerEntry | JDBC | Đọc dòng tạm giữ của chuyến, thêm dòng tạm giữ, hoàn cước hoặc trừ cước | 2.18, 2.19 |
| Notification | tblNotification | JPA | Tạo thông báo cước chuyến đi cho hành khách | 2.19 |
| Stop | tblStop | JPA | Đọc các điểm dừng đang hoạt động và vị trí của chúng | 2.20 |
| Route | tblRoute | JPA | Đọc các tuyến đang hoạt động và tên tuyến | 2.20 |
| RouteVariant | tblRouteVariant | JPA | Đọc các biến thể tuyến có hiệu lực trong ngày | 2.20 |
| RouteVariantStop | tblRouteVariantStop | JPA | Đọc thứ tự điểm dừng của từng biến thể | 2.20 |
| Passenger | tblPassenger | JPA | Đọc hành khách theo tài khoản đăng nhập | 2.20 |
| TransitAccount | tblTransitAccount | JPA | Đọc ví đang mở của hành khách | 2.20 |
| FareRule | tblFareRule | JPA | Đọc quy tắc giá đang áp dụng để tính giá hành trình | 2.20 |

**● Use case: Mở ca xe**

Đầu đọc trên xe buýt chỉ biết xe chạy tuyến nào, chiều nào nhờ ca xe mà tài xế mở. Mỗi xe chỉ có một ca đang chạy, ca cũ tự đóng khi mở ca mới.

Mở ca xe có các bước sau.
1. Tài xế chọn xe, chiều, giờ xuất bến và bấm Đăng nhập ca.
2. BusShiftPanel gửi yêu cầu POST /api/v1/vehicle-shifts tới VehicleShiftController.
3. VehicleShiftController gọi hàm startShift() của VehicleShiftServiceImpl. Hàm này kiểm tra xe, tuyến và giờ xuất bến, đóng ca đang chạy của xe rồi mở ca mới.
4. VehicleShiftServiceImpl gọi hàm findById() của VehicleRepository. Hàm này đọc Vehicle theo mã.
5. VehicleRepository trả Vehicle về VehicleShiftServiceImpl.
6. VehicleShiftServiceImpl gọi hàm getStatus() của Vehicle. Hàm này đọc thuộc tính Status của Vehicle.
7. Vehicle tự khởi tạo bằng hàm khởi tạo Vehicle().
8. Vehicle trả trạng thái xe về VehicleShiftServiceImpl.
9. VehicleShiftServiceImpl gọi hàm findById() của RouteVariantRepository. Hàm này đọc RouteVariant theo mã.
10. RouteVariantRepository trả RouteVariant về VehicleShiftServiceImpl.
11. VehicleShiftServiceImpl gọi hàm getRouteId() của RouteVariant. Hàm này đọc thuộc tính RouteId của RouteVariant.
12. RouteVariant tự khởi tạo bằng hàm khởi tạo RouteVariant().
13. RouteVariant trả mã tuyến về VehicleShiftServiceImpl.
14. VehicleShiftServiceImpl gọi hàm findById() của RouteRepository. Hàm này đọc Route theo mã.
15. RouteRepository trả Route về VehicleShiftServiceImpl.
16. VehicleShiftServiceImpl tự gọi hàm requirePublishedDeparture(). Hàm này kiểm tra giờ xuất bến có trong lịch đã công bố của tuyến và chiều.
17. VehicleShiftServiceImpl gọi hàm findByRouteCodeWithNotice() của RouteServiceWindowRepository. Hàm này lấy các khung giờ đã công bố của tuyến.
18. RouteServiceWindowRepository trả các khung giờ đã công bố của tuyến về VehicleShiftServiceImpl.
19. VehicleShiftServiceImpl gọi hàm findByWindowId() của TerminalDepartureRepository. Hàm này lấy các giờ xuất bến của một khung giờ.
20. TerminalDepartureRepository trả list of TerminalDeparture về VehicleShiftServiceImpl.
21. VehicleShiftServiceImpl gọi hàm getDepartTime() của TerminalDeparture. Hàm này đọc thuộc tính DepartTime của TerminalDeparture.
22. TerminalDeparture tự khởi tạo bằng hàm khởi tạo TerminalDeparture().
23. TerminalDeparture trả giờ xuất bến đã công bố về VehicleShiftServiceImpl.
24. VehicleShiftServiceImpl gọi hàm lockActiveByVehicleId() của VehicleAssignmentRepository. Hàm này đọc ca đang chạy của xe và khóa dòng.
25. VehicleAssignmentRepository trả ca đang chạy của xe nếu có về VehicleShiftServiceImpl.
26. VehicleShiftServiceImpl gọi hàm setEndReason() của VehicleAssignment. Hàm này ghi giá trị mới vào thuộc tính EndReason của VehicleAssignment.
27. VehicleAssignment tự khởi tạo bằng hàm khởi tạo VehicleAssignment().
28. VehicleShiftServiceImpl gọi hàm saveAndFlush() của VehicleAssignmentRepository. Hàm này lưu VehicleAssignment và ghi xuống cơ sở dữ liệu ngay.
29. VehicleAssignmentRepository trả ca cũ đã đóng về VehicleShiftServiceImpl.
30. VehicleShiftServiceImpl gọi hàm builder() của VehicleAssignment. Hàm này tạo một VehicleAssignment mới trong bộ nhớ.
31. VehicleAssignment trả VehicleAssignment mới về VehicleShiftServiceImpl.
32. VehicleShiftServiceImpl gọi hàm saveAndFlush() của VehicleAssignmentRepository. Hàm này lưu VehicleAssignment và ghi xuống cơ sở dữ liệu ngay.
33. VehicleAssignmentRepository trả VehicleAssignment về VehicleShiftServiceImpl.
34. VehicleShiftServiceImpl trả VehicleShiftResponse về VehicleShiftController.
35. VehicleShiftController trả ApiResponse về BusShiftPanel.
36. BusShiftPanel hiển thị Đang chạy ca.

Hình 2.43. Biểu đồ tuần tự mở ca xe

Bảng 2.85. Thực thể tham gia chức năng mở ca xe của phân hệ Đo

| Thực thể | Bảng cơ sở dữ liệu | Cách truy cập | Việc hệ thống làm với thực thể | Hình |
|---|---|---|---|---|
| Vehicle | tblVehicle | JPA | Đọc xe và trạng thái xe | 2.43 |
| RouteVariant | tblRouteVariant | JPA | Đọc biến thể tuyến của ca | 2.43 |
| Route | tblRoute | JPA | Đọc tuyến để kiểm tra lịch, đọc tên tuyến của chuyến | 2.43 |
| TerminalDeparture | tblTerminalDeparture | JPA | Đọc các giờ xuất bến đã công bố | 2.43 |
| VehicleAssignment | tblVehicleAssignment | JPA | Tạo ca mới, đóng ca đang chạy hoặc ca được chọn | 2.43 |
