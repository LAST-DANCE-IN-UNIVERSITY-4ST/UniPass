## seq-do-01-quet-the-len-xe (sequence): Seq quet the len xe thiet ke
1. Hành khách gọi GateTapPanel: Đưa mã QR của thẻ ảo vào đầu đọc
2. GateTapPanel gọi GateTapPanel: submitQr(raw)
3. GateTapPanel gọi TapController: POST /api/v1/taps
4. TapController gọi TapServiceImpl: processTap(request)
5. TapServiceImpl gọi TapServiceImpl: processTapChecked(request)
6. TapServiceImpl gọi FareMediumServiceImpl: findByQr(qrCode)
7. FareMediumServiceImpl gọi FareMediumRepository: findById(fareMediumId)
8. FareMediumRepository trả về FareMediumServiceImpl: return FareMedium
9. FareMediumServiceImpl gọi FareMedium: getMediumType()
10. FareMedium gọi FareMedium: FareMedium()
11. FareMedium trả về FareMediumServiceImpl: return loại thẻ
12. FareMediumServiceImpl trả về TapServiceImpl: return FareMediumLookup
13. TapServiceImpl gọi TapServiceImpl: tapIn(request, businessDate, tappedAt, receivedAt, route, activeVariants, medium, vehicleReader)
14. TapServiceImpl gọi TapServiceImpl: decideCoverage(route, businessDate, passengerId, medium)
15. TapServiceImpl gọi TapServiceImpl: writeTap(request, tapType, businessDate, tappedAt, receivedAt, medium, ticketId)
16. TapServiceImpl gọi TapEventJdbcRepository: insert(businessDate, deviceId, deviceSeq, tappedAt, receivedAt, offline, tapType, fareMediumId)
17. TapEventJdbcRepository gọi TapEvent: INSERT TapEvent lần quẹt thẻ lên
18. TapEvent gọi TapEvent: TapEvent()
19. TapEvent trả về TapEventJdbcRepository: return mã lần quẹt
20. TapEventJdbcRepository trả về TapServiceImpl: return tapEventId
21. TapServiceImpl gọi RideJdbcRepository: insertOpen(draft)
22. RideJdbcRepository gọi Ride: INSERT Ride chuyến đang mở
23. Ride gọi Ride: Ride()
24. Ride trả về RideJdbcRepository: return mã chuyến
25. RideJdbcRepository trả về TapServiceImpl: return rideId
26. TapServiceImpl gọi RideWalletServiceImpl: holdFare(command)
27. RideWalletServiceImpl gọi RideWalletServiceImpl: postOnce(account, type, amountVnd, rideId, rideDate, method)
28. RideWalletServiceImpl gọi AccountBalanceJdbcRepository: lock(transitAccountId)
29. AccountBalanceJdbcRepository gọi AccountBalance: SELECT AccountBalance FOR UPDATE khóa dòng số dư
30. AccountBalance gọi AccountBalance: AccountBalance()
31. AccountBalance trả về AccountBalanceJdbcRepository: return số dư
32. AccountBalanceJdbcRepository trả về RideWalletServiceImpl: return số dư
33. RideWalletServiceImpl gọi LedgerServiceImpl: post(transitAccountId, type, direction, amountVnd, source)
34. LedgerServiceImpl gọi AccountBalanceJdbcRepository: debit(transitAccountId, amountVnd, now)
35. AccountBalanceJdbcRepository gọi AccountBalance: UPDATE AccountBalance trừ số tiền giữ
36. AccountBalance trả về AccountBalanceJdbcRepository: return số dư mới
37. AccountBalanceJdbcRepository trả về LedgerServiceImpl: return số dư mới
38. LedgerServiceImpl gọi LedgerEntryJdbcRepository: insert(businessDate, postedAt, transitAccountId, type, direction, amountVnd, balanceAfter, source)
39. LedgerEntryJdbcRepository gọi LedgerEntry: INSERT LedgerEntry dòng tạm giữ cước
40. LedgerEntry gọi LedgerEntry: LedgerEntry()
41. LedgerEntry trả về LedgerEntryJdbcRepository: return mã dòng sổ cái
42. LedgerEntryJdbcRepository trả về LedgerServiceImpl: return ledgerEntryId
43. LedgerServiceImpl trả về RideWalletServiceImpl: return LedgerEntryRecord
44. RideWalletServiceImpl trả về TapServiceImpl: return FareHoldResult
45. TapServiceImpl gọi RideJdbcRepository: updateAfterTapIn(rideId, businessDate, heldAmountVnd, fareRuleId)
46. RideJdbcRepository gọi Ride: UPDATE Ride số tiền giữ và mã quy tắc giá
47. Ride trả về RideJdbcRepository: return chuyến đã cập nhật
48. RideJdbcRepository trả về TapServiceImpl: return đã cập nhật chuyến
49. TapServiceImpl trả về TapController: return TapResponse
50. TapController trả về GateTapPanel: return ApiResponse
51. GateTapPanel trả về Hành khách: return Cho qua cổng hoặc báo từ chối

## seq-do-02-quet-the-xuong-xe (sequence): Seq quet the xuong xe thiet ke
1. Hành khách gọi GateTapPanel: Đưa mã QR vào đầu đọc khi xuống xe hoặc ra ga
2. GateTapPanel gọi GateTapPanel: submitQr(raw)
3. GateTapPanel gọi TapController: POST /api/v1/taps
4. TapController gọi TapServiceImpl: processTap(request)
5. TapServiceImpl gọi TapServiceImpl: processTapChecked(request)
6. TapServiceImpl gọi TapServiceImpl: tapOut(request, businessDate, tappedAt, receivedAt, route, activeVariants, medium, vehicleReader)
7. TapServiceImpl gọi RideJdbcRepository: findOpenByFareMedium(fareMediumId)
8. RideJdbcRepository gọi Ride: SELECT Ride chuyến đang mở của thẻ
9. Ride gọi Ride: Ride()
10. Ride trả về RideJdbcRepository: return chuyến đang mở
11. RideJdbcRepository trả về TapServiceImpl: return RideRecord
12. TapServiceImpl gọi TapServiceImpl: writeTap(request, tapType, businessDate, tappedAt, receivedAt, medium, ticketId)
13. TapServiceImpl gọi TapEventJdbcRepository: insert(businessDate, deviceId, deviceSeq, tappedAt, receivedAt, offline, tapType, fareMediumId)
14. TapEventJdbcRepository gọi TapEvent: INSERT TapEvent lần quẹt thẻ xuống
15. TapEvent gọi TapEvent: TapEvent()
16. TapEvent trả về TapEventJdbcRepository: return mã lần quẹt
17. TapEventJdbcRepository trả về TapServiceImpl: return tapEventId
Ghi chú: Cả điểm lên và điểm xuống trong Vành đai 1 thì miễn cước buýt
[alt] xe buýt trả bằng ví
  18. TapServiceImpl gọi TapServiceImpl: releaseBusHoldAtExit(open, routeVariantId, originSeqNo, alightSeqNo, ring1Waived)
  19. TapServiceImpl gọi RideWalletServiceImpl: releaseFare(command)
  20. RideWalletServiceImpl gọi LedgerEntryJdbcRepository: findActiveByRide(rideId, rideBusinessDate, type)
  21. LedgerEntryJdbcRepository gọi LedgerEntry: SELECT LedgerEntry dòng tạm giữ cước của chuyến
  22. LedgerEntry gọi LedgerEntry: LedgerEntry()
  23. LedgerEntry trả về LedgerEntryJdbcRepository: return dòng tạm giữ
  24. LedgerEntryJdbcRepository trả về RideWalletServiceImpl: return LedgerEntryRecord
  25. RideWalletServiceImpl gọi AccountBalanceJdbcRepository: lock(transitAccountId)
  26. AccountBalanceJdbcRepository gọi AccountBalance: SELECT AccountBalance FOR UPDATE khóa dòng số dư
  27. AccountBalance gọi AccountBalance: AccountBalance()
  28. AccountBalance trả về AccountBalanceJdbcRepository: return số dư
  29. AccountBalanceJdbcRepository trả về RideWalletServiceImpl: return số dư
  30. RideWalletServiceImpl gọi LedgerServiceImpl: post(transitAccountId, type, direction, amountVnd, source)
  31. LedgerServiceImpl gọi AccountBalanceJdbcRepository: credit(transitAccountId, amountVnd, now)
  32. AccountBalanceJdbcRepository gọi AccountBalance: UPDATE AccountBalance cộng phần tiền giữ thừa
  33. AccountBalance trả về AccountBalanceJdbcRepository: return số dư mới
  34. AccountBalanceJdbcRepository trả về LedgerServiceImpl: return số dư mới
  35. LedgerServiceImpl gọi LedgerEntryJdbcRepository: insert(businessDate, postedAt, transitAccountId, type, direction, amountVnd, balanceAfter, source)
  36. LedgerEntryJdbcRepository gọi LedgerEntry: INSERT LedgerEntry dòng hoàn cước
  37. LedgerEntry trả về LedgerEntryJdbcRepository: return mã dòng sổ cái
  38. LedgerEntryJdbcRepository trả về LedgerServiceImpl: return ledgerEntryId
  39. LedgerServiceImpl trả về RideWalletServiceImpl: return LedgerEntryRecord
  40. RideWalletServiceImpl trả về TapServiceImpl: return FareReleaseResult
[alt] else
  Ghi chú: Metro trả bằng ví, không có tiền giữ trước
  41. TapServiceImpl gọi TapServiceImpl: chargeMetroAtExit(transitAccountId, open, routeVariantId, fromSeqNo, toSeqNo)
  42. TapServiceImpl gọi RideWalletServiceImpl: chargeFare(command)
  43. RideWalletServiceImpl gọi LedgerServiceImpl: post(transitAccountId, type, direction, amountVnd, source)
  44. LedgerServiceImpl gọi LedgerEntryJdbcRepository: insert(businessDate, postedAt, transitAccountId, type, direction, amountVnd, balanceAfter, source)
  45. LedgerEntryJdbcRepository gọi LedgerEntry: INSERT LedgerEntry dòng trừ cước metro
  46. LedgerEntry trả về LedgerEntryJdbcRepository: return mã dòng sổ cái
  47. LedgerEntryJdbcRepository trả về LedgerServiceImpl: return ledgerEntryId
  48. LedgerServiceImpl trả về RideWalletServiceImpl: return LedgerEntryRecord
  49. RideWalletServiceImpl trả về TapServiceImpl: return FareChargeResult
50. TapServiceImpl gọi RideJdbcRepository: completeRide(rideId, businessDate, routeVariantId, tapOutId)
51. RideJdbcRepository gọi Ride: UPDATE Ride đóng chuyến, ghi điểm xuống, cự ly và số tiền cuối
52. Ride trả về RideJdbcRepository: return chuyến đã đóng
53. RideJdbcRepository trả về TapServiceImpl: return chuyến đã đóng
54. TapServiceImpl gọi TapServiceImpl: notifyRideCharged(transitAccountId, fareAmountVnd, releasedVnd, balanceVnd, route)
55. TapServiceImpl gọi NotificationPublisherImpl: publish(event)
56. NotificationPublisherImpl gọi Notification: builder(...).build()
57. Notification gọi Notification: Notification()
58. Notification trả về NotificationPublisherImpl: return Notification mới
59. NotificationPublisherImpl gọi NotificationRepository: save(notification)
60. NotificationRepository trả về NotificationPublisherImpl: return Notification
61. NotificationPublisherImpl trả về TapServiceImpl: return đã lưu thông báo
62. TapServiceImpl trả về TapController: return TapResponse
63. TapController trả về GateTapPanel: return ApiResponse
64. GateTapPanel trả về Hành khách: return Cho ra khỏi cổng

## seq-do-03-goi-y-hanh-trinh (sequence): Seq goi y hanh trinh thiet ke
1. Hành khách gọi DirectionsScreen: Chọn điểm đi, điểm đến và bấm tìm đường
2. DirectionsScreen gọi DirectionsScreen: search(from, to)
3. DirectionsScreen gọi JourneyController: POST /api/v1/journeys/recommend
4. JourneyController gọi JourneyRecommendationServiceImpl: recommend(request)
5. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: loadSnapshot(day)
6. JourneyRecommendationServiceImpl gọi StopRepository: findByStatusOrderByStopId(status)
7. StopRepository trả về JourneyRecommendationServiceImpl: return List of Stop
8. JourneyRecommendationServiceImpl gọi RouteRepository: findByStatusOrderByRouteId(status)
9. RouteRepository trả về JourneyRecommendationServiceImpl: return List of Route
10. JourneyRecommendationServiceImpl gọi RouteVariantRepository: findValidOn(day)
11. RouteVariantRepository trả về JourneyRecommendationServiceImpl: return List of RouteVariant
12. JourneyRecommendationServiceImpl gọi RouteVariantStopRepository: findByRouteVariantIdInOrderByRouteVariantIdAscSeqNoAsc(routeVariantIds)
13. RouteVariantStopRepository trả về JourneyRecommendationServiceImpl: return List of RouteVariantStop
14. JourneyRecommendationServiceImpl gọi RouteVariantStop: getRouteVariantId()
15. RouteVariantStop gọi RouteVariantStop: RouteVariantStop()
16. RouteVariantStop trả về JourneyRecommendationServiceImpl: return mã biến thể của điểm dừng
17. JourneyRecommendationServiceImpl gọi RouteVariant: getRouteVariantId()
18. RouteVariant gọi RouteVariant: RouteVariant()
19. RouteVariant trả về JourneyRecommendationServiceImpl: return mã biến thể
20. JourneyRecommendationServiceImpl gọi Route: getRouteName()
21. Route gọi Route: Route()
22. Route trả về JourneyRecommendationServiceImpl: return tên tuyến
23. JourneyRecommendationServiceImpl gọi Stop: getLatitude()
24. Stop gọi Stop: Stop()
25. Stop trả về JourneyRecommendationServiceImpl: return vĩ độ của điểm dừng
26. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: resolve(point, snapshot)
27. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: nearby(point, resolved, snapshot)
28. JourneyRecommendationServiceImpl gọi PassengerAccountServiceImpl: findMyOpenAccountId()
29. PassengerAccountServiceImpl gọi PassengerRepository: findByUserAccountId(userAccountId)
30. PassengerRepository trả về PassengerAccountServiceImpl: return Passenger
31. PassengerAccountServiceImpl gọi Passenger: getPassengerId()
32. Passenger gọi Passenger: Passenger()
33. Passenger trả về PassengerAccountServiceImpl: return mã hành khách
34. PassengerAccountServiceImpl gọi TransitAccountRepository: findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(passengerId, status)
35. TransitAccountRepository trả về PassengerAccountServiceImpl: return TransitAccount
36. PassengerAccountServiceImpl gọi TransitAccount: getTransitAccountId()
37. TransitAccount gọi TransitAccount: TransitAccount()
38. TransitAccount trả về PassengerAccountServiceImpl: return mã ví
39. PassengerAccountServiceImpl trả về JourneyRecommendationServiceImpl: return mã ví nếu có
40. JourneyRecommendationServiceImpl gọi JourneyPlanner: plan(network, params, access, egress)
41. JourneyPlanner trả về JourneyRecommendationServiceImpl: return danh sách RawJourney
42. JourneyRecommendationServiceImpl gọi JourneyRecommendationServiceImpl: rank(raws, snapshot, origin, destination, day, priority, hasPass, lowWallet, balanceVnd)
43. JourneyRecommendationServiceImpl gọi FareServiceImpl: calculateFare(request)
44. FareServiceImpl gọi FareRuleRepository: findActive(modeCode, paymentClass, onDate)
45. FareRuleRepository trả về FareServiceImpl: return FareRule
46. FareServiceImpl gọi FareRule: getBaseFareVnd()
47. FareRule gọi FareRule: FareRule()
48. FareRule trả về FareServiceImpl: return giá mở cửa
49. FareServiceImpl trả về JourneyRecommendationServiceImpl: return FareQuoteResponse
50. JourneyRecommendationServiceImpl gọi JourneyParetoFilter: filter(items, minutes, fareVnd, transfers)
51. JourneyParetoFilter trả về JourneyRecommendationServiceImpl: return các hành trình không bị vượt trội
52. JourneyRecommendationServiceImpl trả về JourneyController: return JourneyRecommendResponse
53. JourneyController trả về DirectionsScreen: return ApiResponse
54. DirectionsScreen trả về Hành khách: return Hiển thị hành trình, đánh dấu Gợi ý cho bạn

## seq-do-04-mo-ca-xe (sequence): Seq mo ca xe thiet ke
1. Tài xế gọi BusShiftPanel: Chọn xe, chiều, giờ xuất bến và bấm Đăng nhập ca
2. BusShiftPanel gọi VehicleShiftController: POST /api/v1/vehicle-shifts
3. VehicleShiftController gọi VehicleShiftServiceImpl: startShift(request)
4. VehicleShiftServiceImpl gọi VehicleRepository: findById(vehicleId)
5. VehicleRepository trả về VehicleShiftServiceImpl: return Vehicle
6. VehicleShiftServiceImpl gọi Vehicle: getStatus()
7. Vehicle gọi Vehicle: Vehicle()
8. Vehicle trả về VehicleShiftServiceImpl: return trạng thái xe
9. VehicleShiftServiceImpl gọi RouteVariantRepository: findById(routeVariantId)
10. RouteVariantRepository trả về VehicleShiftServiceImpl: return RouteVariant
11. VehicleShiftServiceImpl gọi RouteVariant: getRouteId()
12. RouteVariant gọi RouteVariant: RouteVariant()
13. RouteVariant trả về VehicleShiftServiceImpl: return mã tuyến
14. VehicleShiftServiceImpl gọi RouteRepository: findById(routeId)
15. RouteRepository trả về VehicleShiftServiceImpl: return Route
16. VehicleShiftServiceImpl gọi VehicleShiftServiceImpl: requirePublishedDeparture(route, variant, departTime)
17. VehicleShiftServiceImpl gọi RouteServiceWindowRepository: findByRouteCodeWithNotice(routeCode)
18. RouteServiceWindowRepository trả về VehicleShiftServiceImpl: return các khung giờ đã công bố của tuyến
19. VehicleShiftServiceImpl gọi TerminalDepartureRepository: findByWindowId(routeServiceWindowId)
20. TerminalDepartureRepository trả về VehicleShiftServiceImpl: return List of TerminalDeparture
21. VehicleShiftServiceImpl gọi TerminalDeparture: getDepartTime()
22. TerminalDeparture gọi TerminalDeparture: TerminalDeparture()
23. TerminalDeparture trả về VehicleShiftServiceImpl: return giờ xuất bến đã công bố
24. VehicleShiftServiceImpl gọi VehicleAssignmentRepository: lockActiveByVehicleId(vehicleId)
25. VehicleAssignmentRepository trả về VehicleShiftServiceImpl: return ca đang chạy của xe nếu có
26. VehicleShiftServiceImpl gọi VehicleAssignment: setEndReason(endReason)
27. VehicleAssignment gọi VehicleAssignment: VehicleAssignment()
28. VehicleShiftServiceImpl gọi VehicleAssignmentRepository: saveAndFlush(running)
29. VehicleAssignmentRepository trả về VehicleShiftServiceImpl: return ca cũ đã đóng
30. VehicleShiftServiceImpl gọi VehicleAssignment: builder(...).build()
31. VehicleAssignment trả về VehicleShiftServiceImpl: return VehicleAssignment mới
32. VehicleShiftServiceImpl gọi VehicleAssignmentRepository: saveAndFlush(shift)
33. VehicleAssignmentRepository trả về VehicleShiftServiceImpl: return VehicleAssignment
34. VehicleShiftServiceImpl trả về VehicleShiftController: return VehicleShiftResponse
35. VehicleShiftController trả về BusShiftPanel: return ApiResponse
36. BusShiftPanel trả về Tài xế: return Hiển thị Đang chạy ca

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
10. TopUpPaymentServiceImpl gọi TransitAccountRepository: findById(transitAccountId)
11. TransitAccountRepository trả về TopUpPaymentServiceImpl: return TransitAccount
12. TopUpPaymentServiceImpl gọi TransitAccount: getStatus()
13. TransitAccount gọi TransitAccount: TransitAccount()
14. TransitAccount trả về TopUpPaymentServiceImpl: return trạng thái ví
15. TopUpPaymentServiceImpl gọi WalletPinServiceImpl: verifyPin(transitAccountId, pin)
16. WalletPinServiceImpl gọi WalletPinRepository: findById(transitAccountId)
17. WalletPinRepository trả về WalletPinServiceImpl: return WalletPin
18. WalletPinServiceImpl gọi WalletPin: getPinHash()
19. WalletPin gọi WalletPin: WalletPin()
20. WalletPin trả về WalletPinServiceImpl: return mã PIN đã băm
[alt] mã PIN đúng
  21. WalletPinServiceImpl trả về TopUpPaymentServiceImpl: return xác nhận mã PIN
  22. TopUpPaymentServiceImpl gọi Payment: builder(...).build()
  23. Payment gọi Payment: Payment()
  24. Payment trả về TopUpPaymentServiceImpl: return Payment mới ở trạng thái chờ
  25. TopUpPaymentServiceImpl gọi PaymentRepository: saveAndFlush(payment)
  26. PaymentRepository trả về TopUpPaymentServiceImpl: return Payment
  27. TopUpPaymentServiceImpl gọi ZaloPayGatewayClient: createOrder(fields)
  28. ZaloPayGatewayClient gọi Cổng ZaloPay: Tạo đơn thanh toán
  29. Cổng ZaloPay trả về ZaloPayGatewayClient: return địa chỉ thanh toán
  30. ZaloPayGatewayClient trả về TopUpPaymentServiceImpl: return CreatedOrder
  31. TopUpPaymentServiceImpl gọi Payment: setProviderTxnId(appTransId)
  32. TopUpPaymentServiceImpl gọi PaymentRepository: save(payment)
  33. PaymentRepository trả về TopUpPaymentServiceImpl: return Payment
  34. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: present(payment)
[alt] else
  35. WalletPinServiceImpl gọi WalletPinServiceImpl: recordFailedAttempt(transitAccountId, now)
  36. WalletPinServiceImpl gọi WalletPinRepository: findById(transitAccountId)
  37. WalletPinRepository trả về WalletPinServiceImpl: return WalletPin
  38. WalletPinServiceImpl gọi WalletPin: setFailedAttempts(attempts)
  39. WalletPinServiceImpl gọi WalletPinRepository: save(row)
  40. WalletPinRepository trả về WalletPinServiceImpl: return WalletPin
  41. WalletPinServiceImpl trả về TopUpPaymentServiceImpl: return lỗi sai mã PIN
42. TopUpPaymentServiceImpl trả về TopUpPaymentController: return TopUpRequestResponse
43. TopUpPaymentController trả về WalletTopUpForm: return ApiResponse
44. WalletTopUpForm trả về Hành khách: return Hiển thị mã QR hoặc báo sai mã PIN

## seq-thu-02-nap-vi-xac-nhan (sequence): Seq nap vi xac nhan thanh toan thiet ke
1. Hành khách gọi Cổng ZaloPay: Quét mã QR và xác nhận thanh toán
2. Cổng ZaloPay gọi ZaloPayCallbackController: POST /api/v1/payments/zalopay/callback
3. ZaloPayCallbackController gọi TopUpPaymentServiceImpl: confirmFromCallback(callback)
Ghi chú: Kiểm tra chữ ký của ZaloPay và mã ứng dụng
4. TopUpPaymentServiceImpl gọi PaymentRepository: findByProviderCodeAndProviderTxnId(providerCode, providerTxnId)
5. PaymentRepository trả về TopUpPaymentServiceImpl: return Payment
6. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: acceptCollectedPayment(paymentId, gatewayAmount)
7. TopUpPaymentServiceImpl gọi PaymentRepository: findByIdForUpdate(paymentId)
8. PaymentRepository trả về TopUpPaymentServiceImpl: return Payment đã khóa dòng
9. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: creditIfCollected(payment, gatewayAmount)
10. TopUpPaymentServiceImpl gọi Payment: getAmountVnd()
11. Payment gọi Payment: Payment()
12. Payment trả về TopUpPaymentServiceImpl: return số tiền của yêu cầu
[alt] số tiền khớp và chưa cộng
  13. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: credit(payment)
  14. TopUpPaymentServiceImpl gọi LedgerServiceImpl: post(transitAccountId, type, direction, amountVnd, source)
  15. LedgerServiceImpl gọi TransitAccountRepository: existsById(transitAccountId)
  16. TransitAccountRepository trả về LedgerServiceImpl: return true
  17. LedgerServiceImpl gọi AccountBalanceJdbcRepository: credit(transitAccountId, amountVnd, now)
  18. AccountBalanceJdbcRepository gọi AccountBalance: UPDATE AccountBalance cộng số tiền nạp
  19. AccountBalance gọi AccountBalance: AccountBalance()
  20. AccountBalance trả về AccountBalanceJdbcRepository: return số dư mới
  21. AccountBalanceJdbcRepository trả về LedgerServiceImpl: return số dư mới
  22. LedgerServiceImpl gọi LedgerEntryJdbcRepository: insert(businessDate, postedAt, transitAccountId, type, direction, amountVnd, balanceAfter, source)
  23. LedgerEntryJdbcRepository gọi LedgerEntry: INSERT LedgerEntry dòng nạp tiền
  24. LedgerEntry gọi LedgerEntry: LedgerEntry()
  25. LedgerEntry trả về LedgerEntryJdbcRepository: return mã dòng sổ cái
  26. LedgerEntryJdbcRepository trả về LedgerServiceImpl: return ledgerEntryId
  27. LedgerServiceImpl trả về TopUpPaymentServiceImpl: return LedgerEntryRecord
  28. TopUpPaymentServiceImpl gọi Payment: setStatus(status)
  29. TopUpPaymentServiceImpl gọi Payment: setLedgerEntryId(ledgerEntryId)
  30. TopUpPaymentServiceImpl gọi PaymentRepository: save(payment)
  31. PaymentRepository trả về TopUpPaymentServiceImpl: return Payment đã cập nhật
  32. TopUpPaymentServiceImpl gọi TransitAccountRepository: findById(transitAccountId)
  33. TransitAccountRepository trả về TopUpPaymentServiceImpl: return TransitAccount
  34. TopUpPaymentServiceImpl gọi TransitAccount: getPassengerId()
  35. TransitAccount gọi TransitAccount: TransitAccount()
  36. TransitAccount trả về TopUpPaymentServiceImpl: return mã hành khách
  37. TopUpPaymentServiceImpl gọi NotificationPublisherImpl: publish(event)
  38. NotificationPublisherImpl gọi Notification: builder(...).build()
  39. Notification gọi Notification: Notification()
  40. Notification trả về NotificationPublisherImpl: return Notification mới
  41. NotificationPublisherImpl gọi NotificationRepository: save(notification)
  42. NotificationRepository trả về NotificationPublisherImpl: return Notification
  43. NotificationPublisherImpl trả về TopUpPaymentServiceImpl: return đã lưu thông báo
  44. TopUpPaymentServiceImpl trả về ZaloPayCallbackController: return ZaloPayCallbackResponse thành công
[alt] else
  45. TopUpPaymentServiceImpl trả về ZaloPayCallbackController: return từ chối hoặc đã cộng trước đó
46. ZaloPayCallbackController trả về Cổng ZaloPay: return kết quả xác nhận
47. Cổng ZaloPay trả về Hành khách: return Thanh toán thành công

## seq-thu-03-nap-vi-xem-ket-qua (sequence): Seq nap vi xem ket qua thiet ke
1. Hành khách gọi ZaloPayScanPanel: Giữ màn hình mã QR đang mở
2. ZaloPayScanPanel gọi TopUpPaymentController: GET /api/v1/wallets/{transitAccountId}/top-up-requests/{paymentId}
3. TopUpPaymentController gọi TopUpPaymentServiceImpl: getStatus(transitAccountId, paymentId, clientIp)
4. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: requireOwnedAccount(userId, transitAccountId, method)
5. TopUpPaymentServiceImpl gọi TransitAccountRepository: findById(transitAccountId)
6. TransitAccountRepository trả về TopUpPaymentServiceImpl: return TransitAccount
7. TopUpPaymentServiceImpl gọi PaymentRepository: findById(paymentId)
8. PaymentRepository trả về TopUpPaymentServiceImpl: return Payment
9. TopUpPaymentServiceImpl gọi Payment: getStatus()
10. Payment gọi Payment: Payment()
11. Payment trả về TopUpPaymentServiceImpl: return trạng thái khoản thanh toán
12. TopUpPaymentServiceImpl gọi TopUpPaymentServiceImpl: refreshFromGateway(payment)
13. TopUpPaymentServiceImpl gọi ZaloPayGatewayClient: queryOrder(appTransId)
14. ZaloPayGatewayClient gọi Cổng ZaloPay: Hỏi trạng thái đơn
15. Cổng ZaloPay trả về ZaloPayGatewayClient: return trạng thái đơn
16. ZaloPayGatewayClient trả về TopUpPaymentServiceImpl: return QueryResult
17. TopUpPaymentServiceImpl trả về TopUpPaymentController: return TopUpRequestResponse
18. TopUpPaymentController trả về ZaloPayScanPanel: return ApiResponse
19. ZaloPayScanPanel trả về Hành khách: return Hiển thị nạp thành công hoặc tiếp tục chờ

## seq-thu-04-kich-hoat-the-ao (sequence): Seq kich hoat the ao va lay ma QR thiet ke
1. Hành khách gọi MyCardPanel: Bấm Kích hoạt thẻ ảo
2. MyCardPanel gọi MyCardPanel: onActivate()
3. MyCardPanel gọi FareMediumController: POST /api/v1/fare-media/app-qr
4. FareMediumController gọi PassengerFareMediumServiceImpl: activateAppQr(transitAccountId)
5. PassengerFareMediumServiceImpl gọi PassengerFareMediumServiceImpl: requireOwner(userId, transitAccountId, method)
6. PassengerFareMediumServiceImpl gọi PassengerRepository: findByUserAccountId(userId)
7. PassengerRepository trả về PassengerFareMediumServiceImpl: return Passenger
8. PassengerFareMediumServiceImpl gọi Passenger: getPassengerId()
9. Passenger gọi Passenger: Passenger()
10. Passenger trả về PassengerFareMediumServiceImpl: return mã hành khách
11. PassengerFareMediumServiceImpl gọi PassengerIdentityRepository: existsByPassengerIdAndReviewStatus(passengerId, reviewStatus)
12. PassengerIdentityRepository trả về PassengerFareMediumServiceImpl: return căn cước đã được duyệt
13. PassengerFareMediumServiceImpl gọi FareMediumServiceImpl: activateCard(transitAccountId, mediumType, cardUid)
14. FareMediumServiceImpl gọi FareMediumRepository: findActiveCard(transitAccountId)
15. FareMediumRepository trả về FareMediumServiceImpl: return rỗng vì chưa có thẻ đang dùng
16. FareMediumServiceImpl gọi FareMedium: builder(...).build()
17. FareMedium gọi FareMedium: FareMedium()
18. FareMedium trả về FareMediumServiceImpl: return FareMedium mới ở trạng thái đang dùng
19. FareMediumServiceImpl gọi FareMediumRepository: saveAndFlush(medium)
20. FareMediumRepository trả về FareMediumServiceImpl: return FareMedium
21. FareMediumServiceImpl trả về PassengerFareMediumServiceImpl: return FareMediumResponse
22. PassengerFareMediumServiceImpl trả về FareMediumController: return FareMediumResponse
23. FareMediumController trả về MyCardPanel: return ApiResponse
24. MyCardPanel gọi FareMediumController: GET /api/v1/fare-media/{fareMediumId}/qr
25. FareMediumController gọi PassengerFareMediumServiceImpl: currentQr(fareMediumId)
26. PassengerFareMediumServiceImpl gọi FareMediumServiceImpl: issueQr(fareMediumId)
27. FareMediumServiceImpl gọi FareMediumRepository: findById(fareMediumId)
28. FareMediumRepository trả về FareMediumServiceImpl: return FareMedium
29. FareMediumServiceImpl gọi FareMedium: getMediumType()
30. FareMedium trả về FareMediumServiceImpl: return loại thẻ
31. FareMediumServiceImpl trả về PassengerFareMediumServiceImpl: return QrCodeResponse
32. PassengerFareMediumServiceImpl trả về FareMediumController: return QrCodeResponse
33. FareMediumController trả về MyCardPanel: return ApiResponse
34. MyCardPanel trả về Hành khách: return Hiển thị mã QR, tự làm mới sau 30 giây

## seq-thu-05-mua-ve-tao-don (sequence): Seq mua ve tao don thiet ke
1. Hành khách gọi BuyTicketFlow: Chọn loại vé và bấm Xem giá và tiếp tục
2. BuyTicketFlow gọi BuyTicketFlow: continueToOrder(transitAccountId, productCode, idempotencyKey)
3. BuyTicketFlow gọi TicketOrderController: POST /api/v1/ticket-orders
4. TicketOrderController gọi TicketOrderServiceImpl: createOrder(request, idempotencyKey)
5. TicketOrderServiceImpl gọi TicketOrderServiceImpl: requireOwnedActiveAccount(userId, transitAccountId)
6. TicketOrderServiceImpl gọi TransitAccountRepository: findById(transitAccountId)
7. TransitAccountRepository trả về TicketOrderServiceImpl: return TransitAccount
8. TicketOrderServiceImpl gọi TransitAccount: getStatus()
9. TransitAccount gọi TransitAccount: TransitAccount()
10. TransitAccount trả về TicketOrderServiceImpl: return trạng thái ví
11. TicketOrderServiceImpl gọi TicketOrderServiceImpl: placeOrder(userId, account, request, clientKey)
12. TicketOrderServiceImpl gọi TicketOrderServiceImpl: priceLine(account, line)
13. TicketOrderServiceImpl gọi TicketProductRepository: findByProductCode(productCode)
14. TicketProductRepository trả về TicketOrderServiceImpl: return TicketProduct
15. TicketOrderServiceImpl gọi TicketProduct: getProductCode()
16. TicketProduct gọi TicketProduct: TicketProduct()
17. TicketProduct trả về TicketOrderServiceImpl: return mã loại vé
18. TicketOrderServiceImpl gọi TicketPriceServiceImpl: getTimePassPrice(productCode, passengerId, null, null)
19. TicketPriceServiceImpl trả về TicketOrderServiceImpl: return TicketPriceQuote
20. TicketOrderServiceImpl gọi TicketOrder: builder(...).build()
21. TicketOrder gọi TicketOrder: TicketOrder()
22. TicketOrder trả về TicketOrderServiceImpl: return TicketOrder mới ở trạng thái chờ thanh toán
23. TicketOrderServiceImpl gọi TicketOrderRepository: saveAndFlush(order)
24. TicketOrderRepository trả về TicketOrderServiceImpl: return TicketOrder
25. TicketOrderServiceImpl gọi TicketOrderLine: builder(...).build()
26. TicketOrderLine gọi TicketOrderLine: TicketOrderLine()
27. TicketOrderLine trả về TicketOrderServiceImpl: return TicketOrderLine mới
28. TicketOrderServiceImpl gọi TicketOrderLineRepository: saveAndFlush(line)
29. TicketOrderLineRepository trả về TicketOrderServiceImpl: return TicketOrderLine
30. TicketOrderServiceImpl trả về TicketOrderController: return TicketOrderResponse
31. TicketOrderController trả về BuyTicketFlow: return ApiResponse
32. BuyTicketFlow trả về Hành khách: return Hiển thị Xác nhận đơn hàng và số tiền cần trả

## seq-thu-06-mua-ve-thanh-toan (sequence): Seq mua ve thanh toan bang vi thiet ke
1. Hành khách gọi BuyTicketFlow: Nhập mã PIN và bấm Thanh toán bằng ví
2. BuyTicketFlow gọi BuyTicketFlow: pay()
3. BuyTicketFlow gọi TicketOrderController: POST /api/v1/ticket-orders/{ticketOrderId}/payments
4. TicketOrderController gọi TicketOrderServiceImpl: payOrder(ticketOrderId, request, idempotencyKey)
5. TicketOrderServiceImpl gọi TicketOrderRepository: findById(ticketOrderId)
6. TicketOrderRepository trả về TicketOrderServiceImpl: return TicketOrder
7. TicketOrderServiceImpl gọi WalletPinServiceImpl: verifyPin(transitAccountId, pin)
8. WalletPinServiceImpl trả về TicketOrderServiceImpl: return xác nhận mã PIN
9. TicketOrderServiceImpl gọi TicketOrderServiceImpl: settleOrder(userId, ticketOrderId)
10. TicketOrderServiceImpl gọi TicketOrderRepository: findByIdForUpdate(ticketOrderId)
11. TicketOrderRepository trả về TicketOrderServiceImpl: return TicketOrder đã khóa dòng
12. TicketOrderServiceImpl gọi TicketOrder: getStatus()
13. TicketOrder gọi TicketOrder: TicketOrder()
14. TicketOrder trả về TicketOrderServiceImpl: return trạng thái chờ thanh toán
15. TicketOrderServiceImpl gọi Payment: builder(...).build()
16. Payment gọi Payment: Payment()
17. Payment trả về TicketOrderServiceImpl: return Payment mới của lần mua vé
18. TicketOrderServiceImpl gọi PaymentRepository: saveAndFlush(payment)
19. PaymentRepository trả về TicketOrderServiceImpl: return Payment
20. TicketOrderServiceImpl gọi LedgerServiceImpl: post(transitAccountId, type, direction, amountVnd, source)
21. LedgerServiceImpl gọi AccountBalanceJdbcRepository: debit(transitAccountId, amountVnd, now)
22. AccountBalanceJdbcRepository gọi AccountBalance: UPDATE AccountBalance trừ giá vé
23. AccountBalance gọi AccountBalance: AccountBalance()
24. AccountBalance trả về AccountBalanceJdbcRepository: return số dư mới
25. AccountBalanceJdbcRepository trả về LedgerServiceImpl: return số dư mới
26. LedgerServiceImpl gọi LedgerEntryJdbcRepository: insert(businessDate, postedAt, transitAccountId, type, direction, amountVnd, balanceAfter, source)
27. LedgerEntryJdbcRepository gọi LedgerEntry: INSERT LedgerEntry dòng mua vé
28. LedgerEntry gọi LedgerEntry: LedgerEntry()
29. LedgerEntry trả về LedgerEntryJdbcRepository: return mã dòng sổ cái
30. LedgerEntryJdbcRepository trả về LedgerServiceImpl: return ledgerEntryId
31. LedgerServiceImpl trả về TicketOrderServiceImpl: return LedgerEntryRecord
32. TicketOrderServiceImpl gọi Payment: setLedgerEntryId(ledgerEntryId)
33. TicketOrderServiceImpl gọi PaymentRepository: save(payment)
34. TicketOrderServiceImpl gọi TicketOrder: setStatus(status)
35. TicketOrderServiceImpl gọi TicketOrderRepository: saveAndFlush(order)
36. TicketOrderRepository trả về TicketOrderServiceImpl: return TicketOrder đã thanh toán
37. TicketOrderServiceImpl gọi TicketOrderServiceImpl: issueTickets(order, line, product, month, now, userId)
38. TicketOrderServiceImpl gọi PassengerTicket: builder(...).build()
39. PassengerTicket gọi PassengerTicket: PassengerTicket()
40. PassengerTicket trả về TicketOrderServiceImpl: return PassengerTicket mới ở trạng thái chờ kích hoạt
41. TicketOrderServiceImpl gọi PassengerTicketRepository: saveAllAndFlush(tickets)
42. PassengerTicketRepository trả về TicketOrderServiceImpl: return các vé đã lưu
43. TicketOrderServiceImpl gọi TicketOrder: setStatus(status)
44. TicketOrderServiceImpl gọi TicketOrderRepository: saveAndFlush(order)
45. TicketOrderServiceImpl trả về TicketOrderController: return PayTicketOrderResponse
46. TicketOrderController trả về BuyTicketFlow: return ApiResponse
47. BuyTicketFlow trả về Hành khách: return Hiển thị Mua vé thành công

## seq-thu-07-huy-ve (sequence): Seq huy ve va hoan tien thiet ke
1. Hành khách gọi MyTicketsList: Bấm Hủy vé rồi bấm Hủy vé trong hộp xác nhận
2. MyTicketsList gọi MyTicketsList: onCancel(passengerTicketId)
3. MyTicketsList gọi PassengerTicketController: POST /api/v1/passenger-tickets/{passengerTicketId}/cancel
4. PassengerTicketController gọi TicketOrderServiceImpl: cancelTicket(passengerTicketId, idempotencyKey)
5. TicketOrderServiceImpl gọi TicketOrderServiceImpl: doCancelTicket(userId, passengerTicketId)
6. TicketOrderServiceImpl gọi PassengerAccountServiceImpl: findMine()
7. PassengerAccountServiceImpl trả về TicketOrderServiceImpl: return TransitAccountResponse
8. TicketOrderServiceImpl gọi PassengerTicketRepository: findById(passengerTicketId)
9. PassengerTicketRepository trả về TicketOrderServiceImpl: return PassengerTicket
10. TicketOrderServiceImpl gọi PassengerTicket: getStatus()
11. PassengerTicket gọi PassengerTicket: PassengerTicket()
12. PassengerTicket trả về TicketOrderServiceImpl: return trạng thái vé
13. TicketOrderServiceImpl gọi PassengerTicket: getAllocationStatus()
14. PassengerTicket trả về TicketOrderServiceImpl: return trạng thái phân bổ của vé
15. TicketOrderServiceImpl gọi TicketOrderLineRepository: findById(ticketOrderLineId)
16. TicketOrderLineRepository trả về TicketOrderServiceImpl: return TicketOrderLine
17. TicketOrderServiceImpl gọi TicketOrderLine: getTicketOrderId()
18. TicketOrderLine gọi TicketOrderLine: TicketOrderLine()
19. TicketOrderLine trả về TicketOrderServiceImpl: return mã đơn hàng
20. TicketOrderServiceImpl gọi Payment: builder(...).build()
21. Payment gọi Payment: Payment()
22. Payment trả về TicketOrderServiceImpl: return Payment mới của khoản hoàn tiền
23. TicketOrderServiceImpl gọi LedgerServiceImpl: post(transitAccountId, type, direction, amountVnd, source)
24. LedgerServiceImpl gọi AccountBalanceJdbcRepository: credit(transitAccountId, amountVnd, now)
25. AccountBalanceJdbcRepository gọi AccountBalance: UPDATE AccountBalance cộng tiền hoàn
26. AccountBalance gọi AccountBalance: AccountBalance()
27. AccountBalance trả về AccountBalanceJdbcRepository: return số dư mới
28. AccountBalanceJdbcRepository trả về LedgerServiceImpl: return số dư mới
29. LedgerServiceImpl gọi LedgerEntryJdbcRepository: insert(businessDate, postedAt, transitAccountId, type, direction, amountVnd, balanceAfter, source)
30. LedgerEntryJdbcRepository gọi LedgerEntry: INSERT LedgerEntry dòng hoàn tiền
31. LedgerEntry gọi LedgerEntry: LedgerEntry()
32. LedgerEntry trả về LedgerEntryJdbcRepository: return mã dòng sổ cái
33. LedgerEntryJdbcRepository trả về LedgerServiceImpl: return ledgerEntryId
34. LedgerServiceImpl trả về TicketOrderServiceImpl: return LedgerEntryRecord
35. TicketOrderServiceImpl gọi Payment: setLedgerEntryId(ledgerEntryId)
36. TicketOrderServiceImpl gọi PaymentRepository: saveAndFlush(payment)
37. PaymentRepository trả về TicketOrderServiceImpl: return Payment
38. TicketOrderServiceImpl gọi PassengerTicket: setStatus(status)
39. TicketOrderServiceImpl gọi PassengerTicketRepository: saveAndFlush(ticket)
40. PassengerTicketRepository trả về TicketOrderServiceImpl: return PassengerTicket đã hủy
41. TicketOrderServiceImpl trả về PassengerTicketController: return PassengerTicketResponse
42. PassengerTicketController trả về MyTicketsList: return ApiResponse
43. MyTicketsList trả về Hành khách: return Cập nhật danh sách vé

## seq-thu-08-phan-bo-doanh-thu (sequence): Seq phan bo doanh thu ve thoi gian thiet ke
1. Nhân viên bù trừ gọi CreateRunModal: Chọn tháng đối soát và bấm Tạo kỳ mới
2. CreateRunModal gọi CreateRunModal: handleSubmit()
3. CreateRunModal gọi SettlementRunController: POST /api/v1/settlement-runs/{settlementRunId}/allocation-jobs
4. SettlementRunController gọi SettlementRunServiceImpl: runAllocationJob(settlementRunId)
5. SettlementRunServiceImpl gọi SettlementRunRepository: findById(settlementRunId)
6. SettlementRunRepository trả về SettlementRunServiceImpl: return SettlementRun
7. SettlementRunServiceImpl gọi SettlementRun: getPeriodEnd()
8. SettlementRun gọi SettlementRun: SettlementRun()
9. SettlementRun trả về SettlementRunServiceImpl: return ngày cuối kỳ
10. SettlementRunServiceImpl gọi PassAllocationServiceImpl: allocateDueWindows(asOf)
11. PassAllocationServiceImpl gọi SalesQueryServiceImpl: timePassesActivatedBy(asOf)
12. SalesQueryServiceImpl gọi PassengerTicketRepository: findByActivatedAtIsNotNullAndActivatedAtLessThanEqualAndStatusIn(asOf, statuses)
13. PassengerTicketRepository trả về SalesQueryServiceImpl: return List of PassengerTicket
14. SalesQueryServiceImpl gọi PassengerTicket: getPricePaidVnd()
15. PassengerTicket gọi PassengerTicket: PassengerTicket()
16. PassengerTicket trả về SalesQueryServiceImpl: return giá vé đã trả
17. SalesQueryServiceImpl trả về PassAllocationServiceImpl: return List of TimePassForAllocation
18. PassAllocationServiceImpl gọi DtiAllocationCalculator: monthlyWindows(activatedAt, validityDays)
19. DtiAllocationCalculator trả về PassAllocationServiceImpl: return các cửa sổ tháng
20. PassAllocationServiceImpl gọi DtiAllocationCalculator: splitByDays(pricePaidVnd, windows)
21. DtiAllocationCalculator trả về PassAllocationServiceImpl: return phần giá của từng tháng
22. PassAllocationServiceImpl gọi PassAllocationRepository: existsByPassengerTicketIdAndWindowStartAndWindowEndAndStatusNot(ticketId, windowStart, windowEnd, status)
23. PassAllocationRepository trả về PassAllocationServiceImpl: return chưa phân bổ
24. PassAllocationServiceImpl gọi PassAllocationServiceImpl: allocateWindow(passengerTicketId, share)
25. PassAllocationServiceImpl gọi RideQueryImpl: ridesOfTicketInWindow(passengerTicketId, windowStart, windowEnd)
26. RideQueryImpl gọi RideJdbcRepository: aggregateByTicket(passengerTicketId, windowStart, windowEnd)
27. RideJdbcRepository gọi Ride: SELECT Ride các chuyến của vé trong cửa sổ, gộp theo tuyến
28. Ride gọi Ride: Ride()
29. Ride trả về RideJdbcRepository: return số lần lên và cự ly theo tuyến
30. RideJdbcRepository trả về RideQueryImpl: return List of RouteUsage
31. RideQueryImpl trả về PassAllocationServiceImpl: return List of RouteUsage
32. PassAllocationServiceImpl gọi FareServiceImpl: getFareWeightRate(transportMode, onDate)
33. FareServiceImpl gọi FareRuleRepository: findActive(modeCode, paymentClass, onDate)
34. FareRuleRepository trả về FareServiceImpl: return FareRule
35. FareServiceImpl gọi FareRule: getBaseFareVnd()
36. FareRule gọi FareRule: FareRule()
37. FareRule trả về FareServiceImpl: return giá mở cửa
38. FareServiceImpl trả về PassAllocationServiceImpl: return FareWeightRateResponse
39. PassAllocationServiceImpl gọi DtiAllocationCalculator: weightMilli(boardingsCount, totalDistanceM, baseFareVnd, perKmVnd)
40. DtiAllocationCalculator trả về PassAllocationServiceImpl: return trọng số của tuyến
41. PassAllocationServiceImpl gọi PassAllocation: builder(...).build()
42. PassAllocation gọi PassAllocation: PassAllocation()
43. PassAllocation trả về PassAllocationServiceImpl: return PassAllocation mới ở trạng thái đã tính
44. PassAllocationServiceImpl gọi PassAllocationRepository: save(allocation)
45. PassAllocationRepository trả về PassAllocationServiceImpl: return PassAllocation
46. PassAllocationServiceImpl gọi DtiAllocationCalculator: splitByWeight(priceVnd, routeWeights)
47. DtiAllocationCalculator trả về PassAllocationServiceImpl: return phần tiền của từng tuyến, tổng đúng bằng giá vé
48. PassAllocationServiceImpl gọi PassAllocationLine: builder(...).build()
49. PassAllocationLine gọi PassAllocationLine: PassAllocationLine()
50. PassAllocationLine trả về PassAllocationServiceImpl: return PassAllocationLine mới của một tuyến
51. PassAllocationServiceImpl gọi PassAllocationLineRepository: save(line)
52. PassAllocationLineRepository trả về PassAllocationServiceImpl: return PassAllocationLine
53. PassAllocationServiceImpl trả về SettlementRunServiceImpl: return đã phân bổ
54. SettlementRunServiceImpl trả về SettlementRunController: return SettlementRunDetailResponse
55. SettlementRunController trả về CreateRunModal: return ApiResponse
56. CreateRunModal trả về Nhân viên bù trừ: return Báo đã mở kỳ, chạy phân bổ và tính kỳ thành công

