# TEST — UNI-90

Spec: `.vibe/UNI-90/SPECS.md` APPROVED
Plan: `.vibe/UNI-90/PLAN.md`

Số khóa (`CLAUDE.md`): metro 2A ga 1→2 = 8,595; ga 1→12 = 18,625; bus tiền mặt 1 km = 4,000; bus điện tử 6 km: hold = cước đến cuối tuyến giả lập, release = hold − (3,000 + 450×6), quên xuống thì release 0; vé 300,000 với trọng số metro 651,200 và bus 250,800 = 216,585 + 83,415. Mọi ca dưới đây dùng các số này hoặc biểu thức từ `FareCalculator`. **Không** có số kỳ vọng mới tự tính (Q20).

Cột Result: `Chưa test` đến khi bước 4 chạy `scripts/test-report.mjs`. Ca có mã `GAP-nn` là ca spec chưa đủ nguồn hoặc code chưa làm: viết test nhưng `@Disabled("GAP-nn")` và liệt kê ở bảng khoảng trống (Q18).

## Generated cases

### A. Tap lặp và ca đi (Q1–Q8, Q24, T3, bảng 2.2 của PLAN)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T1 | Q3, Q4 (X1) | function | Ví đủ tiền. Bus ca 8h, tap-in cửa lên 3 lần liên tiếp cùng thẻ, ga khác nhau trong cùng ca | Một chuyến `OPEN`, một `FARE_HOLD`, cùng `rideId` ở cả 3 phản hồi, hai lần sau `repeatTap = true`; `tblTapEvent` có 3 dòng `IN`, hai dòng `IsRepeat` | Chưa test | | |
| T2 | Q5 (X2) | function | Ví đủ tiền. Bus ca 8h tap-in, quên tap-out, rồi tap-in metro ga 1 tuyến 2A | Chuyến bus đóng `EXIT_INFERRED`, hold giữ nguyên, release 0, điểm xuống = cuối tuyến; chuyến metro mới `OPEN`, không `FARE_HOLD` | Chưa test | | |
| T3 | Q6, Q7 (X3) | function | Ví đủ. Metro ga 1 tap-in, quên tap-out, rồi tap-in bus | Chuyến metro đóng `EXIT_INFERRED`, **một** `FARE_CHARGE` bằng cước ga 1 → ga cuối variant 2A = 18,625, không làm tròn; chuyến bus mới mở và hold | Chưa test | | |
| T4 | Q7 | function | Metro ga 1 tap-in lần hai cùng ga, cùng giờ tàu, cùng thiết bị | Replay: cùng `rideId`, không `FARE_CHARGE`, không chuyến mới | Chưa test | | |
| T5 | Q7 | function | Metro ga 1 tap-in, rồi tap-in lại ở ga 3 khi chuyến vẫn `OPEN` | Quên tap-out: chuyến ga 1 đóng, một `FARE_CHARGE` ga 1 → ga cuối, chuyến ga 3 mở | Chưa test | | |
| T6 | Q8 | function | Vé tháng (`TIME_PASS`) tap-in bus ca 8h, quên tap-out, tap-in metro | Chuyến bus đóng `EXIT_INFERRED`, cước 0, không dòng ví, không vào DTi; chuyến metro mở | Chưa test | | |
| T7 | Q8 | function | Vé miễn phí (`FREE_ENTITLEMENT`), cùng chuỗi như T6 | Giống T6 | Chưa test | | |
| T8 | Q24 (X4) | function | Tap-in chuyến 1, quên tap-out, tap-in chuyến 2 (đóng chuyến 1), rồi khách tap-out ở xe chuyến 1 | `INVALID_TAP_OUT_LOCATION`, chuyến 1 vẫn đóng, chuyến 2 vẫn `OPEN`, không dòng ví mới | Chưa test | | |
| T9 | Q24 | function | Tap-out lặp ngay sau tap-out thành công | Trả chuyến đã đóng, không ghi thêm dòng nào | Chưa test | | |
| T10 | Q4, bảng 2.2 | function | Gửi lại đúng `(deviceId, deviceSeq)` của tap-in đã nhận | Phát lại kết quả cũ, không dòng mới (đã có) | Chưa test | | |
| T11 | UNI-27 Q2 | function | Tap-in chuyến mới sau quên tap-out nhưng ví không đủ hold chuyến mới | `INSUFFICIENT_BALANCE` (422), toàn giao dịch hoàn lại: chuyến cũ **vẫn `OPEN`** | Chưa test | | |
| T12 | `07-afc` dòng 309 (X5) | function | Hai luồng cùng quẹt tap-in một thẻ, hai thiết bị, cùng lúc | Đúng một chuyến `OPEN`, một `FARE_HOLD`, luồng kia nhận replay hoặc `TAP_ALREADY_IN`, không trừ hai lần | Chưa test | | |
| T13 | `maxOpenHours` hiện có (X13) | function | Chuyến `OPEN` quá `maxOpenHours` rồi tap-out | Từ chối theo luật hiện có (`RIDE_TOO_OLD` hoặc mã tương đương trong code), hold không nhả | Chưa test | | |
| T14 | T3 | function | Metro quẹt ngoài khung giờ chạy (trước chuyến đầu), hai lần cách nhau dưới `TAP_SAME_TRIP_MINUTES` | Cùng chuyến, một lần tính | Chưa test | | |
| T15 | T3 | function | Cùng T14 nhưng cách nhau bằng hoặc hơn `TAP_SAME_TRIP_MINUTES` | Chuyến cũ đóng, chuyến mới mở | Chưa test | | |
| T16 | T3 | function | Metro tap-in ngày thứ Bảy | Dùng giờ tàu `weekend`, không dùng `weekday` | Chưa test | | |
| T17 | T3, S6 | function | BRT_01 (không có bảng giờ) tap-in hai lần cách nhau dưới N phút | Cùng chuyến, một lần tính | Chưa test | | |
| T18 | Bảng 2.2 (X6) | function | Thiết bị gửi lô tap sai thứ tự, `tappedAt` của tap-in thứ hai sớm hơn `BoardedAt` của chuyến đang mở | `GAP-01` spec chưa nói hành vi (tap lùi giờ). Không đoán số | Chưa test | | |

### B. Ca xe buýt và GPS (U1–U5)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T20 | U1 | function | Đăng nhập ca xe 01-01, tuyến 01, chiều A, lượt xuất bến 08:00 | Có ca `ACTIVE`, `TripKey` = `VehicleAssignmentId` | Chưa test | | |
| T21 | U1 | function | Đăng nhập ca mới khi ca cũ của cùng xe chưa đăng xuất | Ca cũ `AUTO_ENDED` với `EndAt`, ca mới `ACTIVE`; chỉ còn đúng một ca `EndAt is null` | Chưa test | | |
| T22 | U4 | function | Tap bus bằng thiết bị của xe chưa có ca | `DEVICE_NO_ACTIVE_SHIFT` | Chưa test | | |
| T23 | U2 | function | Tap bus với tọa độ cách điểm dừng gần nhất ≤ `GPS_STOP_RADIUS_METERS` | Điểm lên = điểm dừng gần nhất, ghi vào chuyến | Chưa test | | |
| T24 | U2 | function | Hai điểm dừng cùng biến thể trong bán kính | Lấy điểm có khoảng cách Haversine nhỏ nhất | Chưa test | | |
| T25 | U2 | function | Không điểm dừng nào trong bán kính | `STOP_NOT_FOUND_BY_GPS`, không chuyến, không hold | Chưa test | | |
| T26 | U3, U4 | function | Xe có hai thiết bị: tap-in ở cửa `BOARDING`, tap-out ở cửa `ALIGHTING` | Chuyến đóng đúng, một release; tap-in ở cửa `ALIGHTING` hoặc tap-out ở cửa `BOARDING` bị từ chối | Chưa test | | |
| T27 | U4 | function | Thiết bị đặt ở ga metro, gửi `routeId`, `stopId` như API cũ | Chạy như trước, không lỗi hồi quy | Chưa test | | |
| T28 | Q1, U5 | function | Phản hồi tap-in của xe | Có `tripKey`, `tripDepartTime`, `routeName`, `vehiclePlate` để màn AFC hiện | Chưa test | | |

### C. Miễn Vành đai 1 (R1 b, R2, R3)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T30 | R1 b | function | Bus trợ giá 01/07/2026–30/06/2027, ví đủ tiền, lên và xuống đều `RING1` | Hold lúc tap-in; lúc tap-out release bằng **toàn bộ** hold, cước 0, `FareStatus = WAIVED` | Chưa test | | |
| T31 | R1 b | function | Lên `RING1`, xuống `OUTSIDE` | Trả cước như bus thường: release = hold − (3,000 + 450×6) cho ca 6 km | Chưa test | | |
| T32 | R1 b | function | Lên `OUTSIDE`, xuống `RING1` | Trả cước như bus thường | Chưa test | | |
| T33 | R1 b, Q8 | function | Lên `RING1`, quên tap-out | Không miễn: hold giữ nguyên, release 0 | Chưa test | | |
| T34 | `00-danh-gia` | function | Cả hai đầu `RING1` nhưng ngày 01/07/2027 | Không miễn | Chưa test | | |
| T35 | `00-danh-gia` | function | Cả hai đầu `RING1`, tuyến du lịch | Không miễn (seed không còn tuyến du lịch, test dùng fixture) | Chưa test | | |
| T36 | Bảng 2.4, O1 | function | Chuyến được miễn của T30 | `CoverageType` theo câu O1 (mặc định `FREE_ENTITLEMENT`), không vào DTi theo dạng cũ | Chưa test | | |

### D. Seed dữ liệu thật (S1–S9, R2, R3, U3)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T40 | S6 | function | Khởi động trên DB trống, không đặt `SEED_NETWORK_DEMO` | Có tuyến metro 2A (12 ga) và 3.1 (8 ga), 7 tuyến bus Transerco, `BRT_01`; **không** có `BUS_01`, `BUS_02`, `BUS_TOUR_01`, `METRO_3A`, `METRO_G01` | Chưa test | | |
| T41 | S3 | function | Đếm điểm dừng tuyến 01 chiều A | Bằng 34, bằng số điểm trong `transerco-route-stops.json` | Chưa test | | |
| T42 | S5, locked | function | Cước metro 2A ga 1→2 và ga 1→12 trên mạng đã seed | 8,595 và 18,625 | Chưa test | | |
| T43 | U3 | function | Đếm xe tuyến 01 | Bằng `vehicleCount` của tuyến 01 trong file Transerco, mỗi xe hai thiết bị (`BOARDING`, `ALIGHTING`) | Chưa test | | |
| T44 | S7 | function | Thiết bị ở ga metro và BRT | Một thiết bị cố định mỗi ga/nhà chờ, `StopId` có, `VehicleId` rỗng | Chưa test | | |
| T45 | S2 | function | Chạy lại seeder lần hai | Không nhân đôi dữ liệu | Chưa test | | |
| T46 | R2 | function | `ZoneCode` các điểm dừng trong 9 phường | `RING1`; điểm ngoài `OUTSIDE`. Nếu Overpass không có dữ liệu thì tất cả `OUTSIDE` và ca ghi `GAP-02` | Chưa test | | |
| T47 | S9 | function | Chạy `node scripts/init-env.mjs` hai lần, lần hai khi `.env` đã có key | Biến cũ không đổi, chỉ thêm biến mới | Chưa test | | |
| T48 | S4 | screen | Màn danh sách điểm dừng, ga | Không hiển thị tên "suy ra" của cự ly; tên có dấu | Chưa test | | |

### E. Clearing: settlement và statement cực khó (Q18, Q21; owner Kiên)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T50 | locked (X9) | function | Vé thời gian 300,000, trọng số metro 651,200 và bus 250,800 | 216,585 + 83,415 = 300,000, tổng dòng phân bổ bằng giá vé | Chưa test | | |
| T51 | `08` Q14 (X9) | function | Vé nằm hai tháng, chuyến liên thông bus + metro | Giá chia theo số ngày hiệu lực mỗi tháng rồi DTi, tổng vẫn bằng giá | Chưa test | | |
| T52 | `07-afc` dòng 77 (X10) | function | Chuyến qua nửa đêm | Ngày vận hành là ngày lên xe, dòng kỳ rơi đúng kỳ | Chưa test | | |
| T53 | `08` bảng thay đổi (X11) | function | Chạy settlement lần hai khi sao kê đã `CONFIRMED` | Version mới, sao kê cũ `SUPERSEDED`, số cũ không đổi, dòng kỳ không xóa | Chưa test | | |
| T54 | CLAUDE.md (X12) | function | Người lập kỳ tự duyệt | Từ chối (maker cannot approve), 422 | Chưa test | | |
| T55 | CLAUDE.md (X12) | function | Cấp 2 duyệt trước cấp 1 | Từ chối | Chưa test | | |
| T56 | `08` | function | Kỳ có chuyến buýt quên tap-out (`EXIT_INFERRED`) và chuyến metro đóng tự động | Cước dòng kỳ = số đã giữ (bus) và `FARE_CHARGE` (metro); chuyến vé thời gian `ExitInferred` không vào tử số DTi | Chưa test | | |
| T57 | Q8 | function | Hai chuyến cùng ca, tap-in lặp | Dòng kỳ chỉ đếm một chuyến | Chưa test | | |
| T58 | Q8 | function | Chuyến Ring 1 được miễn (T30) | Không có dòng `SINGLE_RIDE` tiền; xử lý theo O1 | Chưa test | | |
| T59 | `08`, `README` Q8 (X14) | function | Vé hết hạn khi ví còn hold chưa nhả | `GAP-03` spec không nói. Chỉ ghi lại hành vi hiện tại, không đoán | Chưa test | | |
| T60 | `08` | function | Statement chốt rồi nhà vận hành xác nhận, tự xác nhận sau hạn (`AUTO_CONFIRMED`) | Trạng thái và số đúng như `StatementAutoConfirmScheduler` | Chưa test | | |
| T61 | `08` | function | Hai sao kê cùng kỳ khác tổ chức | Mỗi dòng kỳ chỉ gán vào một sao kê cùng kỳ, version, tổ chức (trigger) | Chưa test | | |

### F. Flow mua vé (Q10–Q17)

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T70 | Q11 | screen | Màn ưu đãi, chọn **Không** | Bỏ qua chọn đối tượng, giá thường | Chưa test | | |
| T71 | Q11 | screen | Chọn **Có**, "tôi muốn nhận ưu đãi", chọn đối tượng | Hiện danh sách đối tượng và vùng tải giấy tờ | Chưa test | | |
| T72 | Q11 | screen | Hồ sơ `APPROVED` còn hiệu lực | Bỏ qua bước căn cước và ưu đãi | Chưa test | | |
| T73 | Q12 | function | Hồ sơ `PENDING`, chọn vé ưu tiên | Bị chặn; vé giá thường vẫn mua được | Chưa test | | |
| T74 | Q13, Q11 | screen | Bước ảnh mặt: tải 3 tệp mỗi tệp ≤ 5 MB | Chấp nhận | Chưa test | | |
| T75 | Q13 | screen | Tải 4 tệp, hoặc một tệp > 5 MB | Từ chối, báo lỗi | Chưa test | | |
| T76 | Q14, Q17 | screen | Màn xác nhận | Hiện: "kích hoạt ở lần quẹt đầu tiên", giá vé, đối tượng, điều kiện sử dụng; không có chữ không có nguồn | Chưa test | | |
| T77 | Q15 | function | Ví đủ tiền, nhập đúng PIN | Trừ ví một lần, vé `ISSUED`, QR động hiện | Chưa test | | |
| T78 | Q15 | function | Nhập sai PIN | Từ chối, không trừ tiền (theo luật khóa PIN hiện có) | Chưa test | | |
| T79 | Q15 | screen | Ví thiếu số dư | Điều hướng nạp ZaloPay, nạp xong quay lại đúng bước thanh toán | Chưa test | | |
| T80 | Q16 | function | Vé giá 0 (`FREE_POOR`) | Không bước thanh toán, vẫn gọi API phát hành, vé `ISSUED` | Chưa test | | |
| T81 | UP-SALE-05 | function | Gửi lại cùng khóa idempotency tạo đơn và thanh toán | Không đơn thứ hai, không trừ lần hai | Chưa test | | |
| T82 | Q17, UP-SALE-09 | function | Vé tháng `ISSUED`, quẹt hợp lệ lần đầu | `ACTIVE`, `ValidFrom = ActivatedAt`, `ValidTo` đúng; quẹt lần hai không đổi | Chưa test | | |
| T83 | Q17 (X7) | function | Hai thiết bị quẹt vé tháng lần đầu cùng lúc | Chỉ kích hoạt một lần, `ValidTo` không lệch | Chưa test | | |
| T84 | Q17 (X8) | function | Vé tháng hết hạn đúng lúc đang đi: tap-in hợp lệ, tap-out sau hạn | Tap-out vẫn xử lý, chuyến không kẹt `OPEN`. Nếu code từ chối thì ghi `GAP-04` | Chưa test | | |

### G. Hồi quy và màn hình ca xe

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T90 | locked | function | Ca hiện có `UNI-100 T1`, `UNI-27 T4`: bus 6 km tap-in rồi tap-out | Hold, release = hold − (3,000 + 450×6) | Chưa test | | |
| T91 | locked | function | Ca hiện có `UNI-27 T13` | Metro 8,595 và 18,625 | Chưa test | | |
| T92 | UNI-58 Q4 | function | Bus quên tap-out | Có FARE_HOLD, không FARE_RELEASE | Chưa test | | |
| T93 | U5 | screen | Màn `/gate` bus: chưa có ca | Hiện `NO_ACTIVE_SHIFT`, không cho quẹt | Chưa test | | |
| T94 | U5, Q1 | screen | Màn `/gate` bus: sau khi đăng nhập ca | Hiện tuyến, chiều, giờ xuất bến, biển xe, trạng thái ca | Chưa test | | |
| T95 | Q1 | screen | Màn AFC sau tap-in | Hiện rõ chuyến và giờ bắt đầu; cùng thông tin trên màn khách | Chưa test | | |
| T96 | Q11, Q26 | screen | Màn staff xác thực căn cước và đối tượng sau khi làm lại | Đủ thông tin để duyệt, không mất chức năng cũ | Chưa test | | |

## Unit behaviors

Thiết kế từ spec, không từ code (`unipass-unit-test`). Mỗi dòng nói hành vi, oracle và lỗi nó bắt.

| Id | Đơn vị | Hành vi | Oracle (nguồn) | Lỗi bắt |
|---|---|---|---|---|
| U1 | `TripKeyCalculator.resolveTripKey` | Giờ quẹt đúng bằng một giờ tàu thì lấy chính giờ đó | Q1 | Lệch một chuyến ở mốc biên |
| U2 | `TripKeyCalculator.resolveTripKey` | Giờ quẹt giữa hai giờ tàu lấy giờ trước | Q1 | Lấy giờ sau |
| U3 | `TripKeyCalculator.resolveTripKey` | Trước chuyến đầu, sau chuyến cuối trả rỗng | T3 | Gán nhầm vào chuyến hôm trước |
| U4 | `TripKeyCalculator.resolveTripKey` | Thứ Bảy, Chủ Nhật chọn `weekend`, còn lại `weekday` | T3 | Dùng nhầm bảng giờ |
| U5 | `TripKeyCalculator.isSameTripWindow` | `< N` phút cùng chuyến, `= N` và `> N` khác chuyến | T3 | Sai ranh giới |
| U6 | `GpsStopMatcher.nearestStop` | Chọn điểm có Haversine nhỏ nhất | U2 | Lấy điểm đầu danh sách |
| U7 | `GpsStopMatcher.nearestStop` | Đúng bằng R vẫn nhận, hơn R trả rỗng | U2 | Sai ranh giới bán kính |
| U8 | `GpsStopMatcher.nearestStop` | Danh sách rỗng trả rỗng | U2 | Ngoại lệ không bắt |
| U9 | `Ring1WaiverCalculator.isRing1Waived` | Cả hai đầu RING1, trợ giá, trong ngày: miễn | R1 b | Chỉ xét điểm lên |
| U10 | `Ring1WaiverCalculator.isRing1Waived` | Một đầu ngoài, hoặc ngày 30/06/2027 là miễn, 01/07/2027 không | `00-danh-gia` | Sai cửa sổ ngày |
| U11 | `Ring1WaiverCalculator.isRing1Waived` | Tuyến du lịch, không trợ giá: không miễn | R3 | Miễn nhầm tuyến |
| U12 | `TapSessionResolver.decideTapIn` | Cùng tuyến, cùng TripKey: `REPLAY` | Q3 | Mở chuyến mới |
| U13 | `TapSessionResolver.decideTapIn` | Khác tuyến hoặc khác ca: `CLOSE_AND_OPEN` | Q5 | Coi là replay |
| U14 | `TapSessionResolver.decideTapIn` | Metro khác ga: `CLOSE_AND_OPEN` | Q7 | Từ chối `TAP_ALREADY_IN` như cũ |
| U15 | `VehicleShiftService.startShift` | Một xe tối đa một ca `ACTIVE` | U1 | Hai ca cùng lúc |
| U16 | `RideFareCalculator` (chốt metro quên xuống) | Cước ga lên → ga cuối là một giá trị, không làm tròn | Q6, `can-cu-qd-3316` §4.1 | Làm tròn nghìn như tiền mặt |
| U17 | `DtiAllocationCalculator` | 300,000, trọng số 651,200 và 250,800 | locked: 216,585 + 83,415 | Chia sai phần dư |
| U18 | `SettlementApprovalCalculator` | Người lập không phải người duyệt | CLAUDE.md | Tự duyệt |

## Bảng khoảng trống (điền ở bước 4)

| Mã | Tình huống | Vì sao spec chưa trả lời | Hành vi hiện tại của hệ thống | Hỏi ai |
|---|---|---|---|---|
| GAP-01 | Tap lùi giờ / lô offline sai thứ tự (T18) | Q9 của `07-afc` ghi "không nhận tap muộn" nhưng không nói tap lùi giờ trong cùng ngày | Điền khi chạy | Tuấn Anh |
| GAP-02 | Ranh giới Vành đai 1 thiếu dữ liệu (T46) | Phụ thuộc Overpass | Điền khi chạy | Bạn |
| GAP-03 | Hold còn lại khi vé hết hạn (T59) | Không có quy tắc | Điền khi chạy | Kiên |
| GAP-04 | Tap-out sau khi vé hết hạn (T84) | `TicketLifecycle` chỉ nói tap-in kiểm hạn | Điền khi chạy | Tuấn Anh |

## Unit-test run

| Lệnh | Kết quả | Ngày |
|---|---|---|
| Chưa chạy | | |
