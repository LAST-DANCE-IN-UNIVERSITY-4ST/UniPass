Các biểu đồ tuần tự của phân hệ Đo dưới đây ở mức thiết kế và được vẽ theo kịch bản phiên bản 3 [16]. Mỗi thông điệp trong biểu đồ là một hàm của một lớp thật trong chương trình, và mỗi bước của kịch bản ứng với đúng một thông điệp. Các lớp xếp từ trái sang phải theo tầng: người dùng, màn hình, bộ tiếp nhận, dịch vụ, rồi tầng dữ liệu. Bảng 2.29 ở cuối mục giải thích mục đích của từng hàm. Những việc phụ, như ghi nhật ký hay đóng gói dữ liệu trả về, không vẽ thành thông điệp riêng mà được nêu ngay trong bước liên quan.

**● Use case: Quẹt thẻ lên xe hoặc vào ga**

Kịch bản phiên bản 3 của chức năng quẹt thẻ lên xe buýt bằng ví như sau.
1. Hành khách đưa mã QR của thẻ ảo vào đầu đọc trên màn hình GateTapPanel.
2. Hàm submitQr() của lớp GateTapPanel được gọi. Hàm này cắt khoảng trắng của mã, chặn việc gửi trùng một mã trong thời gian ngắn và tạo số thứ tự cho lần quẹt.
3. Hàm submitQr() gửi yêu cầu POST /api/v1/taps tới lớp TapController, qua hàm processTap() của tầng gọi API phía giao diện.
4. Hàm processTap() của lớp TapController gọi hàm processTap() của lớp TapServiceImpl.
5. Hàm processTap() của TapServiceImpl gọi hàm processTapChecked(). Hàm này xem lần quẹt đã được xử lý chưa, vì cùng thiết bị, cùng số thứ tự và cùng ngày thì trả lại kết quả cũ mà không trừ tiền lần nữa. Hàm cũng kiểm tra thiết bị, tuyến và điểm dừng đang hoạt động.
6. Hàm processTapChecked() gọi hàm findByQr() của lớp FareMediumService để đọc mã QR.
7. Hàm findByQr() kiểm tra chữ ký và độ mới của mã, rồi trả về đối tượng FareMediumLookup chứa thẻ và ví của hành khách.
8. Hàm processTapChecked() gọi hàm tapIn() vì đây là lần quẹt lên.
9. Hàm tapIn() gọi hàm decideCoverage() để chọn cách tính tiền cho chuyến: miễn vé, vé thời gian còn hạn, hoặc trả bằng ví.
10. Hàm tapIn() gọi hàm insertOpen() của lớp RideJdbcRepository để lưu một chuyến đang mở.
11. Hàm insertOpen() trả mã chuyến về hàm tapIn().
12. Với xe buýt trả bằng ví, hàm tapIn() gọi hàm holdFare() của lớp RideWalletService để tạm giữ cước tính đến cuối tuyến.
13. Nếu số dư đủ, hàm holdFare() trả về đối tượng FareHoldResult chứa số tiền đã giữ.
14. Hàm tapIn() gọi hàm updateAfterTapIn() của RideJdbcRepository để ghi số tiền đã giữ và mã quy tắc giá vào chuyến.
15. Hàm updateAfterTapIn() trả về khi chuyến đã được cập nhật.
16. Hàm processTapChecked() gọi hàm checkAfterTap() của lớp FraudTravelAlertService để kiểm tra hai lần quẹt có đi kịp quãng đường hay không.
17. Hàm checkAfterTap() trả về sau khi kiểm tra, và phát một cảnh báo gian lận nếu cần.
18. Nếu số dư thấp hơn số tiền phải giữ, hàm holdFare() trả lỗi thiếu số dư. Lần quẹt lên bị từ chối, chuyến vừa mở bị hủy cùng giao dịch, và hành khách nhận một thông báo về việc thiếu số dư.
19. Hàm processTap() của TapServiceImpl trả đối tượng TapResponse về hàm processTap() của TapController.
20. Hàm processTap() của TapController trả kết quả đóng trong ApiResponse về lớp GateTapPanel.
21. Hàm submitQr() hiển thị cho hành khách kết quả cho qua cổng hoặc báo từ chối.

Hình 2.18. Biểu đồ tuần tự quẹt thẻ lên xe hoặc vào ga

**● Use case: Quẹt thẻ xuống xe hoặc ra ga**

Kịch bản phiên bản 3 của chức năng quẹt thẻ khi xuống xe buýt hoặc ra ga metro, và hệ thống chốt tiền của chuyến, như sau.
1. Hành khách đưa mã QR vào đầu đọc khi xuống xe hoặc ra ga.
2. Hàm submitQr() của lớp GateTapPanel được gọi như ở lần quẹt lên.
3. Hàm submitQr() gửi yêu cầu POST /api/v1/taps tới lớp TapController.
4. Hàm processTap() của TapController gọi hàm processTap() của lớp TapServiceImpl.
5. Hàm processTap() của TapServiceImpl gọi hàm processTapChecked(). Hàm này kiểm tra thiết bị, tuyến, điểm dừng và nhận ra thẻ từ mã QR như ở lần quẹt lên.
6. Hàm processTapChecked() gọi hàm tapOut() vì đây là lần quẹt xuống.
7. Hàm tapOut() gọi hàm findOpenByFareMedium() của lớp RideJdbcRepository để tìm chuyến đang mở của thẻ.
8. Hàm findOpenByFareMedium() trả về đối tượng RideRecord của chuyến đang mở. Nếu thẻ không có chuyến đang mở thì lần quẹt xuống bị từ chối.
9. Hàm tapOut() gọi hàm resolveAlightingVariant() để xác định hướng tuyến và điểm xuống, rồi lấy cự ly giữa điểm lên và điểm xuống theo cự ly tích lũy của tuyến. Hàm tapOut() cũng xét miễn cước: xe buýt có trợ giá mà cả điểm lên và điểm xuống nằm trong Vành đai 1, trong thời gian miễn cước, thì được miễn toàn bộ.
10. Với xe buýt trả bằng ví, hàm tapOut() gọi hàm releaseBusHoldAtExit().
11. Hàm releaseBusHoldAtExit() gọi hàm releaseFare() của lớp RideWalletService để hoàn phần thừa, bằng số tiền đã giữ trừ cước thực của quãng đã đi. Chuyến được miễn thì hoàn toàn bộ số đã giữ.
12. Hàm releaseFare() trả về đối tượng FareReleaseResult chứa số tiền đã hoàn.
13. Với metro trả bằng ví, hàm tapOut() gọi hàm chargeMetroAtExit(). Metro không có tiền giữ trước.
14. Hàm chargeMetroAtExit() gọi hàm chargeFare() của RideWalletService để trừ cước một lần theo đúng cặp ga, không làm tròn.
15. Hàm chargeFare() trả về đối tượng FareChargeResult chứa số tiền đã trừ.
16. Hàm tapOut() gọi hàm completeRide() của RideJdbcRepository để đóng chuyến và ghi cước cuối. Sau đó hàm tapOut() gọi hàm notifyRideCharged() để gửi cho hành khách thông báo về cước của chuyến.
17. Hàm completeRide() trả về khi chuyến đã đóng.
18. Hàm processTap() của TapServiceImpl trả đối tượng TapResponse về hàm processTap() của TapController.
19. Hàm processTap() của TapController trả kết quả đóng trong ApiResponse về lớp GateTapPanel.
20. Hàm submitQr() hiển thị cho hành khách kết quả cho ra khỏi cổng. Nếu hành khách quên quẹt xuống thì ở lần quẹt lên kế tiếp, hàm closeForgottenRide() đóng chuyến cũ mà không hoàn tiền, và số đã giữ là cước cuối.

Hình 2.19. Biểu đồ tuần tự quẹt thẻ xuống xe hoặc ra ga

**● Use case: Xem gợi ý hành trình**

Kịch bản phiên bản 3 của chức năng gợi ý hành trình từ điểm đi đến điểm đến bằng xe buýt và metro như sau.
1. Hành khách chọn điểm đi và điểm đến, bằng địa chỉ, bản đồ, tên trạm hoặc vị trí của mình, rồi bấm tìm đường trên màn hình DirectionsScreen.
2. Hàm search() của lớp DirectionsScreen được gọi với hai điểm đã chọn.
3. Hàm search() gửi yêu cầu POST /api/v1/journeys/recommend tới lớp JourneyController, qua hàm recommendJourneys() của tầng gọi API phía giao diện.
4. Hàm recommend() của lớp JourneyController gọi hàm recommend() của lớp JourneyRecommendationServiceImpl.
5. Hàm recommend() của JourneyRecommendationServiceImpl xác định ngày theo giờ Việt Nam, mặc định mục ưu tiên cân bằng, rồi gọi hàm loadSnapshot() để nạp mạng lưới gồm tuyến, hướng tuyến và điểm dừng đang hoạt động của ngày đó.
6. Hàm recommend() gọi hàm resolve() để xác định điểm đi và điểm đến, là toạ độ hoặc trạm mà hành khách đã chọn.
7. Hàm recommend() gọi hàm nearby() để tìm các trạm gần điểm đi và gần điểm đến. Nếu bán kính nhỏ không có trạm thì mở rộng bán kính.
8. Hàm recommend() gọi hàm findMyOpenAccountId() của lớp PassengerAccountService để lấy tài khoản đi lại của hành khách, nếu có.
9. Hàm findMyOpenAccountId() trả về mã tài khoản. Từ đó hệ thống biết hành khách có vé thời gian còn hạn và ví có thấp hay không. Hai thông tin này chỉ dùng để xếp hạng và không ghi gì vào ví.
10. Hàm recommend() gọi hàm plan() của lớp JourneyPlanner để lập các hành trình hợp lệ gồm đi bộ, xe buýt và metro, trong giới hạn số lần chuyển tuyến.
11. Hàm plan() trả về danh sách RawJourney.
12. Hàm recommend() gọi hàm rank() để định giá và xếp hạng các hành trình thô. Hàm rank() làm các việc ở bước 13 đến 16.
13. Với mỗi chặng xe, hàm rank() gọi hàm calculateFare() của lớp FareService, nên cước trong gợi ý trùng với cước khi quẹt thẻ.
14. Hàm calculateFare() trả về đối tượng FareQuoteResponse chứa cước của chặng.
15. Hàm rank() gọi hàm filter() của lớp JourneyParetoFilter để giữ các hành trình không bị hành trình khác vượt trội ở cả thời gian, cước và số lần chuyển.
16. Hàm filter() trả về các hành trình còn lại. Hàm rank() xếp hạng chúng theo mục ưu tiên, giữ tối đa ba hành trình và đánh dấu một hành trình "Gợi ý cho bạn".
17. Hàm recommend() của JourneyRecommendationServiceImpl trả đối tượng JourneyRecommendResponse về hàm recommend() của JourneyController.
18. Hàm recommend() của JourneyController trả kết quả đóng trong ApiResponse về lớp DirectionsScreen.
19. Hàm search() hiển thị cho hành khách các hành trình cùng hướng dẫn từng bước.

Hình 2.20. Biểu đồ tuần tự gợi ý hành trình

Bảng 2.29. Các hàm trong biểu đồ tuần tự của phân hệ Đo

| Hàm | Lớp | Việc làm | Hình |
|---|---|---|---|
| submitQr | GateTapPanel | Nhận mã QR từ đầu đọc, chặn gửi trùng, tạo số thứ tự rồi gửi lần quẹt | 2.18, 2.19 |
| processTap | TapController | Nhận yêu cầu quẹt và chuyển cho dịch vụ | 2.18, 2.19 |
| processTap | TapServiceImpl | Điểm vào của dịch vụ quẹt thẻ, bắt lỗi và ghi lần quẹt bị từ chối | 2.18, 2.19 |
| processTapChecked | TapServiceImpl | Kiểm tra gửi lại, thiết bị, tuyến, điểm dừng, nhận ra thẻ, rồi chọn quẹt lên hoặc xuống | 2.18, 2.19 |
| findByQr | FareMediumService | Đọc mã QR, kiểm tra chữ ký và độ mới, trả về thẻ và ví | 2.18 |
| tapIn | TapServiceImpl | Xử lý quẹt lên: mở chuyến và giữ cước | 2.18 |
| decideCoverage | TapServiceImpl | Chọn cách tính tiền của chuyến: miễn vé, vé thời gian hoặc ví | 2.18 |
| insertOpen | RideJdbcRepository | Lưu một chuyến đang mở | 2.18 |
| holdFare | RideWalletService | Tạm giữ cước đến cuối tuyến, từ chối khi thiếu số dư | 2.18 |
| updateAfterTapIn | RideJdbcRepository | Ghi số tiền đã giữ và mã quy tắc giá vào chuyến | 2.18 |
| checkAfterTap | FraudTravelAlertService | Kiểm tra hai lần quẹt có đi kịp quãng đường, phát cảnh báo nếu không | 2.18 |
| tapOut | TapServiceImpl | Xử lý quẹt xuống: chốt tiền và đóng chuyến | 2.19 |
| findOpenByFareMedium | RideJdbcRepository | Tìm chuyến đang mở của một thẻ | 2.19 |
| resolveAlightingVariant | TapServiceImpl | Xác định hướng tuyến và điểm xuống của chuyến | 2.19 |
| releaseBusHoldAtExit | TapServiceImpl | Tính cước thực của quãng xe buýt đã đi và xét miễn Vành đai 1 | 2.19 |
| releaseFare | RideWalletService | Hoàn phần thừa của tiền đã giữ | 2.19 |
| chargeMetroAtExit | TapServiceImpl | Chuẩn bị trừ cước metro theo cặp ga | 2.19 |
| chargeFare | RideWalletService | Trừ cước metro một lần | 2.19 |
| completeRide | RideJdbcRepository | Đóng chuyến và ghi cước cuối | 2.19 |
| search | DirectionsScreen | Nhận hai điểm của hành khách, gọi API và hiển thị kết quả | 2.20 |
| recommend | JourneyRecommendationServiceImpl | Điều phối việc gợi ý hành trình | 2.20 |
| loadSnapshot | JourneyRecommendationServiceImpl | Nạp mạng lưới tuyến và điểm dừng đang hoạt động | 2.20 |
| resolve | JourneyRecommendationServiceImpl | Đổi điểm hành khách chọn thành toạ độ trên mạng lưới | 2.20 |
| nearby | JourneyRecommendationServiceImpl | Tìm các trạm gần một điểm | 2.20 |
| findMyOpenAccountId | PassengerAccountService | Lấy tài khoản đi lại của hành khách nếu có | 2.20 |
| plan | JourneyPlanner | Lập các hành trình hợp lệ trên mạng tuyến | 2.20 |
| calculateFare | FareService | Tính cước từng chặng xe | 2.20 |
| filter | JourneyParetoFilter | Bỏ các hành trình bị hành trình khác vượt trội | 2.20 |
| rank | JourneyRecommendationServiceImpl | Định giá, loại hành trình bị vượt trội, xếp hạng, giữ tối đa ba hành trình và đánh dấu một gợi ý | 2.20 |
