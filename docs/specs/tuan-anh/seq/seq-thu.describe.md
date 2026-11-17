## seq-do-01-quet-the-len-xe (sequence): Seq quet the len xe thiet ke
1. Hành khách gọi GateTapPanel: Đưa mã QR của thẻ ảo vào đầu đọc
2. GateTapPanel gọi GateTapPanel: submitQr(raw)
3. GateTapPanel gọi TapController: POST /api/v1/taps
4. TapController gọi TapServiceImpl: processTap(request)
5. TapServiceImpl gọi TapServiceImpl: processTapChecked(request)
6. TapServiceImpl gọi FareMediumService: findByQr(qrCode)
7. FareMediumService trả về TapServiceImpl: return FareMediumLookup
8. TapServiceImpl gọi TapServiceImpl: tapIn(request, businessDate, route, medium)
9. TapServiceImpl gọi TapServiceImpl: decideCoverage(route, passengerId, medium, mode)
10. TapServiceImpl gọi RideJdbcRepository: insertOpen(draft)
11. RideJdbcRepository trả về TapServiceImpl: return rideId
12. TapServiceImpl gọi RideWalletService: holdFare(command)
[alt] đủ số dư để giữ cước
  13. RideWalletService trả về TapServiceImpl: return FareHoldResult
  14. TapServiceImpl gọi RideJdbcRepository: updateAfterTapIn(rideId, businessDate, heldAmountVnd, fareRuleId)
  15. RideJdbcRepository trả về TapServiceImpl: return chuyến đã ghi số tiền giữ
  16. TapServiceImpl gọi FraudTravelAlertService: checkAfterTap(medium, tappedAt, priorAllow)
  17. FraudTravelAlertService trả về TapServiceImpl: return đã kiểm tra hai lần quẹt
[alt] else
  18. RideWalletService trả về TapServiceImpl: return lỗi thiếu số dư
19. TapServiceImpl trả về TapController: return TapResponse
20. TapController trả về GateTapPanel: return ApiResponse
21. GateTapPanel trả về Hành khách: return Cho qua cổng hoặc báo từ chối

## seq-do-02-quet-the-xuong-xe (sequence): Seq quet the xuong xe thiet ke
1. Hành khách gọi GateTapPanel: Đưa mã QR vào đầu đọc khi xuống xe hoặc ra ga
2. GateTapPanel gọi GateTapPanel: submitQr(raw)
3. GateTapPanel gọi TapController: POST /api/v1/taps
4. TapController gọi TapServiceImpl: processTap(request)
5. TapServiceImpl gọi TapServiceImpl: processTapChecked(request)
6. TapServiceImpl gọi TapServiceImpl: tapOut(request, businessDate, route, medium)
7. TapServiceImpl gọi RideJdbcRepository: findOpenByFareMedium(fareMediumId)
8. RideJdbcRepository trả về TapServiceImpl: return RideRecord đang mở
9. TapServiceImpl gọi TapServiceImpl: resolveAlightingVariant(open, activeVariants, stopId)
Ghi chú: Cả điểm lên và điểm xuống trong Vành đai 1 thì miễn cước buýt
[alt] xe buýt trả bằng ví
  10. TapServiceImpl gọi TapServiceImpl: releaseBusHoldAtExit(open, routeVariantId, originSeqNo, alightSeqNo, ring1Waived)
  11. TapServiceImpl gọi RideWalletService: releaseFare(command)
  12. RideWalletService trả về TapServiceImpl: return FareReleaseResult
[alt] else
  Ghi chú: Metro trả bằng ví, không có tiền giữ trước
  13. TapServiceImpl gọi TapServiceImpl: chargeMetroAtExit(transitAccountId, open, routeVariantId, fromSeqNo, toSeqNo)
  14. TapServiceImpl gọi RideWalletService: chargeFare(command)
  15. RideWalletService trả về TapServiceImpl: return FareChargeResult
16. TapServiceImpl gọi RideJdbcRepository: completeRide(rideId, businessDate, routeVariantId, tapOutId)
17. RideJdbcRepository trả về TapServiceImpl: return chuyến đã đóng
18. TapServiceImpl trả về TapController: return TapResponse
19. TapController trả về GateTapPanel: return ApiResponse
20. GateTapPanel trả về Hành khách: return Cho ra khỏi cổng

## seq-do-03-goi-y-hanh-trinh (sequence): Seq goi y hanh trinh thiet ke
1. Hành khách gọi DirectionsScreen: Chọn điểm đi, điểm đến và bấm tìm đường
2. DirectionsScreen gọi DirectionsScreen: search(from, to)
3. DirectionsScreen gọi JourneyController: POST /api/v1/journeys/recommend
4. JourneyController gọi JourneyRecommendationServiceImpl: recommend(request)
5. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: loadSnapshot(day)
6. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: resolve(point, snapshot)
7. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: nearby(point, resolved, snapshot)
8. JourneyRecommendationServiceImpl gọi PassengerAccountService: findMyOpenAccountId()
9. PassengerAccountService trả về JourneyRecommendationServiceImpl: return tài khoản đi lại nếu có
10. JourneyRecommendationServiceImpl gọi JourneyPlanner: plan(network, params, access, egress)
11. JourneyPlanner trả về JourneyRecommendationServiceImpl: return danh sách RawJourney
12. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: rank(raws, snapshot, priority, hasPass, lowWallet)
13. JourneyRecommendationServiceImpl gọi FareService: calculateFare(request)
14. FareService trả về JourneyRecommendationServiceImpl: return FareQuoteResponse
15. JourneyRecommendationServiceImpl gọi JourneyParetoFilter: filter(items, minutes, fareVnd, transfers)
16. JourneyParetoFilter trả về JourneyRecommendationServiceImpl: return các hành trình không bị vượt trội
17. JourneyRecommendationServiceImpl trả về JourneyController: return JourneyRecommendResponse
18. JourneyController trả về DirectionsScreen: return ApiResponse
19. DirectionsScreen trả về Hành khách: return Hiển thị hành trình, đánh dấu Gợi ý cho bạn

## seq-thu-01-nap-vi-tao-yeu-cau (sequence): Seq nap vi tao yeu cau thiet ke
1. Hành khách gọi WalletTopUpForm: Nhập số tiền và bấm nạp
2. WalletTopUpForm gọi WalletTopUpForm: onAmountFinish(values)
3. WalletTopUpForm trả về Hành khách: return Yêu cầu nhập mã PIN
4. Hành khách gọi WalletTopUpForm: Nhập mã PIN và xác nhận
5. WalletTopUpForm gọi WalletTopUpForm: confirmPin(values)
6. WalletTopUpForm gọi TopUpPaymentController: POST /api/v1/wallets/{transitAccountId}/top-up-requests
7. TopUpPaymentController gọi TopUpPaymentServiceImpl: createTopUp(transitAccountId, request, idempotencyKey, clientIp)
8. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: doCreate(userId, transitAccountId, amount, pin)
9. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: requireOwnedAccount(userId, transitAccountId, method)
10. TopUpPaymentServiceImpl gọi WalletPinService: verifyPin(transitAccountId, pin)
[alt] mã PIN đúng
  11. WalletPinService trả về TopUpPaymentServiceImpl: return xác nhận mã PIN
  12. TopUpPaymentServiceImpl gọi ZaloPayGatewayClient: createOrder(fields)
  13. ZaloPayGatewayClient gọi Cổng ZaloPay: Tạo đơn thanh toán
  14. Cổng ZaloPay trả về ZaloPayGatewayClient: return địa chỉ thanh toán
  15. ZaloPayGatewayClient trả về TopUpPaymentServiceImpl: return CreatedOrder
  16. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: present(payment)
[alt] else
  17. WalletPinService trả về TopUpPaymentServiceImpl: return lỗi sai mã PIN
18. TopUpPaymentServiceImpl trả về TopUpPaymentController: return TopUpRequestResponse
19. TopUpPaymentController trả về WalletTopUpForm: return ApiResponse
20. WalletTopUpForm trả về Hành khách: return Hiển thị mã QR hoặc báo sai mã PIN

## seq-thu-02-nap-vi-xac-nhan (sequence): Seq nap vi xac nhan thanh toan thiet ke
1. Hành khách gọi Cổng ZaloPay: Quét mã QR và xác nhận thanh toán
2. Cổng ZaloPay gọi ZaloPayCallbackController: POST /api/v1/payments/zalopay/callback
3. ZaloPayCallbackController gọi TopUpPaymentServiceImpl: confirmFromCallback(callback)
Ghi chú: Kiểm tra chữ ký của ZaloPay và mã ứng dụng
4. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: acceptCollectedPayment(paymentId, gatewayAmount)
5. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: creditIfCollected(payment, gatewayAmount)
[alt] số tiền khớp và chưa cộng
  6. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: credit(payment)
  7. TopUpPaymentServiceImpl gọi LedgerService: post(transitAccountId, type, direction, amountVnd, source)
  8. LedgerService trả về TopUpPaymentServiceImpl: return LedgerEntryRecord
  9. TopUpPaymentServiceImpl gọi NotificationPublisher: publish(event)
  10. NotificationPublisher trả về TopUpPaymentServiceImpl: return đã gửi thông báo
  11. TopUpPaymentServiceImpl trả về ZaloPayCallbackController: return ZaloPayCallbackResponse thành công
[alt] else
  12. TopUpPaymentServiceImpl trả về ZaloPayCallbackController: return từ chối hoặc đã cộng trước đó
13. ZaloPayCallbackController trả về Cổng ZaloPay: return kết quả xác nhận
14. Cổng ZaloPay trả về Hành khách: return Thanh toán thành công

## seq-thu-03-nap-vi-xem-ket-qua (sequence): Seq nap vi xem ket qua thiet ke
1. Hành khách gọi ZaloPayScanPanel: Giữ màn hình mã QR đang mở
2. ZaloPayScanPanel gọi TopUpPaymentController: GET /api/v1/wallets/{transitAccountId}/top-up-requests/{paymentId}
3. TopUpPaymentController gọi TopUpPaymentServiceImpl: getStatus(transitAccountId, paymentId, clientIp)
4. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: refreshFromGateway(payment)
5. TopUpPaymentServiceImpl trả về TopUpPaymentController: return TopUpRequestResponse
6. TopUpPaymentController trả về ZaloPayScanPanel: return ApiResponse
7. ZaloPayScanPanel trả về Hành khách: return Hiển thị nạp thành công hoặc tiếp tục chờ

