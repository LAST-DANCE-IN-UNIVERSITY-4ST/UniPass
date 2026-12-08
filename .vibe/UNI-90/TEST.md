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
| `bash scripts/unipass.sh test EntitlementPendingApplicationTest,EntitlementReviewSeniorTest,NotificationDeepLinkTest,NotificationUnitTest,SharedMailLayoutTest` | 73 chạy, 0 lỗi | 08/12/2026 |
| `bash scripts/unipass.sh test TicketOrderPendingReviewScenarioTest,TicketOrderFreeEntitlementScenarioTest,SchemaMigrationTest,TicketCancelScenarioTest` | 53 chạy, 0 lỗi, 1 bỏ qua (TC-08, GAP-01) | 08/12/2026 |
| `bash scripts/unipass.sh test` (toàn bộ backend) | 1546 chạy, 7 lỗi và 4 lỗi chạy, đều ngoài task này: `TicketDemoSeedScenarioTest` (4: seed bị luật "vé ngày, tuần, tháng cần căn cước và ảnh mặt" của UNI-97 chặn) và `Uni95Journey*` (7: xếp hạng hành trình UNI-95). Task này không sửa tệp nào của seed hay của hành trình (`git status` không có); chưa chạy lại trên bản sạch của HEAD | 08/12/2026 |
| `npx vitest run tests/components/tickets/ProductPickerPendingReview.test.tsx` | 4 chạy, 0 lỗi | 08/12/2026 |
| `npx vitest related --run` trên 5 tệp giao diện đã sửa | 139 chạy, 11 lỗi ở tệp không sửa (menu hành khách 7 mục thay vì 5, `NotificationBell` và `NotificationInbox` cần app router, hộp tài khoản mẫu ở `LoginForm`); chưa xác nhận trên bản sạch | 08/12/2026 |

---

## Phần B — Hoàn tiền miễn giảm (UNI-90, 17/11/2026)

Số liệu đều là ví dụ trong `SPECS.md` mục 4c (giá giả định 200.000đ và 100.000đ), lấy nguyên, không tính lại thành giá trị mới. Mã `TR-` là kiểm thử của phần B.

| ID | Case | Expected | Nguồn | Result |
|---|---|---|---|---|
| TR-01 | Vé `ACTIVE`, 30 ngày, chênh lệch 100.000đ, duyệt 10/11 với hiệu lực 20/10 đến 18/11 (N = 9) | Hoàn 30.000đ | SPECS 4c ví dụ A | Đạt: ConcessionRefundCalculatorTest, ConcessionRefundServiceImplTest |
| TR-02 | Cùng vé, tháng 10 (12 ngày) và tháng 11 (18 ngày) | Phần tháng 10 = 80.000đ, tháng 11 = 90.000đ, tổng 170.000đ | SPECS 4c ví dụ A | Đạt: ConcessionRefundCalculatorTest, ConcessionRefundAllocationScenarioTest |
| TR-03 | Hiệu lực 25/10 đến 23/11, duyệt 28/10 (N = 27) | Hoàn 90.000đ; chia theo ngày 13.333đ (tháng 10) và 76.667đ (tháng 11) | SPECS 4c ví dụ B | Đạt: ConcessionRefundCalculatorTest |
| TR-04 | Vé `ISSUED`, quét lần đầu 12/11, hoàn 100.000đ | Chia 100.000đ vào hai tháng theo số ngày hiệu lực (19 và 11 ngày) | SPECS 4c ví dụ C | Đạt: ConcessionRefundCalculatorTest, ConcessionRefundServiceImplTest, ConcessionRefundAllocationScenarioTest |
| TR-05 | Làm tròn xuống | Chênh lệch 100.000đ, N = 20, T = 30 cho 66.666đ | Lời bạn 17/11 | Đạt: ConcessionRefundCalculatorTest |
| TR-06 | Vé `EXPIRED`, `CANCELLED`, đã hoàn | Không hoàn, không sinh dòng hóa đơn | SPECS 4b R1 | Đạt: ConcessionRefundServiceImplTest (vé hết hạn); vé CANCELLED nằm ngoài câu truy vấn, chưa có ca riêng |
| TR-07 | Vé ngày, tuần, vé lượt | Không hoàn | SPECS 4b R1 | Đạt: ConcessionRefundServiceImplTest (vé tuần); vé ngày và vé lượt chưa có ca riêng |
| TR-08 | Vé mua trước lúc nộp hồ sơ | Không hoàn | SPECS 4b R3 | Đạt: ConcessionRefundScenarioTest (cơ sở dữ liệu thật) |
| TR-09 | Duyệt hai lần (chạy lại) | Hóa đơn thứ hai không tạo, ví không cộng lần hai | SPECS 4b R10 | Đạt: ConcessionRefundScenarioTest, ConcessionRefundServiceImplTest |
| TR-10 | Hồ sơ `FREE`, vé đã trả 200.000đ chưa quét | Hoàn 200.000đ | SPECS 4b R2 | Đạt: ConcessionRefundCalculatorTest, ConcessionRefundServiceImplTest |
| TR-11 | Ví khóa hoặc lỗi hoàn | Việc duyệt vẫn thành công, vé đó không hoàn, có log | SPECS 4b R5 | Đạt: ví không hoạt động (ConcessionRefundServiceImplTest); lỗi bất ngờ khi hoàn không hủy việc duyệt, thử 3 lần và ghi ERROR (EntitlementReviewRefundFailureTest) |
| TR-12 | Khách khác mở hóa đơn | 404, không lộ dữ liệu | SPECS 4b R9 | Đạt: ConcessionRefundScenarioTest, RefundReceiptView.test.tsx |
| TR-13 | Thông báo | 1 thông báo IN_APP có `refundReceiptId`, 1 thông báo EMAIL; mail là HTML có nút xem hóa đơn và bản text | SPECS 4b R8 | Đạt: ConcessionRefundScenarioTest, RefundReceiptMailTemplateTest |
| TR-14 | Màn hóa đơn | Hiện số hóa đơn, vé, công thức, số hoàn, số dư sau; bấm thông báo mở `/receipts/{id}` | SPECS 4b R9 | Đạt: notificationLink.test.ts, RefundReceiptView.test.tsx |
| TR-15 | Ghi chú điều khoản ở bước chọn miễn giảm và xác nhận đơn | Có chính sách và công thức (R13) | SPECS 4b R13 | Đạt: ConcessionRefundPolicyNote.test.tsx |
| TR-16 | Rà soát B1: hủy vé sau khi hoàn chênh lệch | Chỉ hoàn phần còn lại; ví 500.000đ, không phải 750.000đ | Rà soát UNI-90 REVIEW B1 | Đạt: ConcessionRefundScenarioTest |
| TR-17 | Duyệt hồ sơ thứ hai có mức cao hơn: vé đã hoàn theo giá nhóm 100.000đ, duyệt tiếp nhóm miễn phí, còn 9 trên 30 ngày | Hoàn thêm 30.000đ, `RefundedVnd` cộng dồn 96.666đ; phân bổ trừ từng dòng hoàn (hai khoản 30.000đ từ 02/11 và 20.000đ từ 08/11: tháng 10 giữ 283.333đ, tháng 11 còn 166.667đ) | Lời bạn 17/11 (Q4), SPECS 4c | Đạt: ConcessionRefundServiceImplTest, ConcessionRefundAllocationScenarioTest |
| TR-18 | Duyệt hồ sơ thứ hai có mức thấp hơn hoặc bằng | Không hoàn, không sinh dòng hóa đơn | Lời bạn 17/11 (Q4) | Đạt: ConcessionRefundServiceImplTest |

Unit behaviors (`unipass-unit-test`): TR-01 đến TR-05 và TR-10 cho `ConcessionRefundCalculator`; TR-02 đến TR-04 cho phân bổ; TR-06 đến TR-09, TR-11 cho `ConcessionRefundServiceImpl`.

> **Phần B bị thay bằng phần C (08/12/2026).** Mã nguồn và test của TR-01 đến TR-18 bị xóa theo `SPECS.md` mục 4e. Các dòng trên giữ lại như lịch sử, không còn chạy.

## Phần C — Bỏ luồng hoàn và chặn mua vé tháng khi hồ sơ chờ duyệt (UNI-90, 08/12/2026)

Mọi số mong đợi lấy từ `SPECS.md` mục 4e hoặc `CLAUDE.md`, không tính lại. Mã `TC-` là kiểm thử phần C. Kind: `function` hoặc `screen`. Cột Result là `Chưa test` đến khi bước 4 chạy `scripts/test-report.mjs`.

### C-I. Chặn mua vé tháng khi hồ sơ chờ duyệt (E2, E6, E7)

| ID | Kind | Case | Expected | Nguồn | Result |
|---|---|---|---|---|---|
| TC-01 | function | Khách có hồ sơ `PENDING`, đặt đơn có vé tháng (hạng giá nào cũng vậy) | 409 `ENTITLEMENT_REVIEW_PENDING`; không tạo đơn, không trừ ví; có dòng log WARN | SPECS 4e E6, E7 | Đạt (TicketOrderPendingReviewScenarioTest, EntitlementPendingApplicationTest) |
| TC-02 | function | Khách có hồ sơ `PENDING`, đặt đơn chỉ có vé ngày | Đặt đơn thành công như thường | SPECS 4e E6 (vé ngày không chặn) | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-03 | function | Khách có hồ sơ `PENDING`, đặt đơn chỉ có vé tuần | Đặt đơn thành công | SPECS 4e E6 | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-04 | function | Khách có hồ sơ `PENDING`, đơn gồm một vé tháng và một vé ngày | 409 `ENTITLEMENT_REVIEW_PENDING`, không tạo dòng nào (cả đơn bị từ chối) | SPECS 4e E6 (chặn mọi đơn có vé tháng) | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-05 | function | Khách không có hồ sơ nào, đặt vé tháng | Đặt đơn thành công, giá phổ thông | SPECS 4e E7 | Đạt (TicketOrderPendingReviewScenarioTest, EntitlementPendingApplicationTest) |
| TC-06 | function | Hồ sơ `PENDING` được duyệt (`APPROVED`), khách đặt vé tháng ngay sau đó | Không bị chặn; giá theo nhóm đã duyệt như luồng giá hiện có (không đổi) | SPECS 4e E7 (mở khóa khi duyệt) | Đạt (TicketOrderPendingReviewScenarioTest, EntitlementPendingApplicationTest) |
| TC-07 | function | Hồ sơ `PENDING` bị từ chối (`REJECTED`), khách đặt vé tháng | Không bị chặn, giá phổ thông | SPECS 4e E7 | Đạt (TicketOrderPendingReviewScenarioTest, EntitlementPendingApplicationTest) |
| TC-08 | function | Khách rút hồ sơ đang chờ | **GAP-01**: chưa có chức năng rút hồ sơ trong code (đã tìm, không thấy). Viết ca, `@Disabled("GAP-01")`, ghi "designed, not built" | SPECS 4e E7 ("rút" mở khóa) | GAP-01: `@Disabled`, designed, not built |
| TC-09 | function | Khách đang có quyền `FREE` hiệu lực và cũng có hồ sơ `PENDING` khác, đặt vé | 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS` (kiểm tra `FREE` trước, giữ nguyên mã cũ) | SPECS 4e (theo mẫu `refuseWhenFreeEntitled`), UNI-97 | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-10 | function | Hồ sơ chờ quá 03 ngày làm việc chưa duyệt | Vẫn bị chặn, không có hạn chờ riêng, không tự mở khóa | SPECS 4e E7 (lời người vận hành: lỗi xử lý của nhân viên) | Đạt (EntitlementPendingApplicationTest) |
| TC-11 | function | Khách có vé tháng còn hiệu lực rồi nộp hồ sơ ưu tiên | Vé cũ giữ nguyên, quẹt vào ra bình thường; chỉ việc mua vé tháng mới bị chặn | SPECS 4e S3 (vé cũ giữ nguyên) | Chờ người chạy (chưa có ca riêng; code chỉ chặn ở createOrder, không đọc vé đã mua) |
| TC-29 | function | Đơn có vé tháng đặt trước khi khách nộp hồ sơ, sau đó hồ sơ `PENDING`, khách thanh toán; rồi hồ sơ được xử lý và khách thanh toán lại | Lần đầu 409 `ENTITLEMENT_REVIEW_PENDING`; sau khi xử lý thanh toán 200 | SPECS 4e E9 | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-12 | function | Kệ vé của khách có hồ sơ `PENDING` | Vé tháng có `blockedByPendingReview = true`; vé ngày, tuần `false` | SPECS 4e E6 | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-13 | function | Kệ vé của khách không có hồ sơ chờ | Mọi vé `blockedByPendingReview = false` | SPECS 4e E7 | Đạt (TicketOrderPendingReviewScenarioTest) |
| TC-14 | screen | Màn mua vé khi có hồ sơ chờ | Vé tháng khóa chọn; hiện khung "Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng."; vé ngày, tuần chọn được | SPECS 4e E1, E6 | Đạt (ProductPickerPendingReview.test.tsx) |
| TC-15 | screen | Server vẫn trả 409 `ENTITLEMENT_REVIEW_PENDING` (kệ cũ hoặc đua thời gian) | Màn hiện đúng câu lỗi tiếng Việt, không treo, không mất giỏ | SPECS 4e E7 | Đạt (ProductPickerPendingReview.test.tsx, ở mức hàm chọn câu lỗi) |
| TC-16 | screen | Màn mua vé khi hồ sơ không chờ | Không hiện khung chờ duyệt, không khung hoàn tiền | SPECS 4e E1 | Đạt (ProductPickerPendingReview.test.tsx) |

### C-II. Bỏ luồng hoàn chênh lệch (hành vi 1 đến 5)

| ID | Kind | Case | Expected | Nguồn | Result |
|---|---|---|---|---|---|
| TC-20 | function | Duyệt hồ sơ khi khách có vé tháng mua trước đó (dữ liệu dựng như ca cũ của phần B) | `ValidFrom` là ngày Việt Nam, thông báo `ENTITLEMENT_REVIEWED` gửi; **không** có biên lai, không cộng ví, số dư ví không đổi, không thông báo hoàn | SPECS 4e hành vi 1, 2 | Chờ người chạy (tĩnh: EntitlementReviewServiceImpl không còn phụ thuộc hoàn tiền; EntitlementReviewSeniorTest đạt) |
| TC-21 | function | Hủy vé `ISSUED` | Hoàn `PricePaidVnd` về ví như trước UNI-90; thông báo `TICKET_CANCELLED` không có câu "đã được hoàn đủ trước đó" | SPECS 4e hành vi 3 | Đạt (TicketCancelScenarioTest, 8 ca) |
| TC-22 | function | Chia doanh thu vé 300,000 VND, trọng số metro 651,200 và bus 250,800, không còn đọc dòng hoàn | 216,585 + 83,415 = 300,000 | `CLAUDE.md` (số khóa), SPECS 4e hành vi 3 | Đạt (DtiAllocationCalculatorTest, ClearingSchemaScenarioTest trong lần chạy toàn bộ; PassAllocationScenarioTest không còn đọc dòng hoàn) |
| TC-23 | function | Chạy migration V56 trên cơ sở có dữ liệu của V49 (một biên lai, một dòng hoàn, hai thông báo hoàn) | Không còn bảng `tblConcessionRefundReceipt`, `tblConcessionRefundLine`, sequence `SEQ_ConcessionRefundReceiptNo`, hai cột trên `tblPassengerTicket`, `CK_tblPassengerTicket_Refunded`, hai dòng mẫu và các thông báo đó; `tblPayment` và sổ cái không bị sửa; `DeletedAt`, `CreatedBy`, `UpdatedBy` vẫn là ba cột cuối | SPECS 4e mục 5, PLAN C3.2 | Chờ người chạy (SchemaMigrationTest kiểm V56 trên cơ sở mới, chưa dựng dữ liệu V49 để xóa) |
| TC-24 | function | Cơ sở mới chạy toàn bộ migration từ V1 đến V56 | Hibernate `validate` qua, schema test báo phiên bản 56 | SPECS 4e mục 5 | Đạt (SchemaMigrationTest: phiên bản 56; cả bộ scenario khởi động Hibernate validate) |
| TC-25 | function | Gọi `GET /refund-receipts/{id}` | Không còn route (404 theo mặc định của ứng dụng); không có trong OpenAPI | SPECS 4e E3 (hết hiệu lực), PLAN C5 | Chờ người chạy (tĩnh: grep không còn controller, OpenApiConfig không còn đường dẫn; chưa gọi HTTP) |
| TC-26 | function | Tạo thông báo với mã `TICKET_CONCESSION_REFUND` | Không còn mã này; liên kết sâu của các thông báo còn lại giữ nguyên | SPECS 4e hành vi 1, 5 | Đạt (NotificationDeepLinkTest 38 ca, NotificationUnitTest; enum không còn mã) |
| TC-27 | screen | Mở `/receipts/{id}` và menu | Không còn trang, không còn mục menu `refund-receipts` | SPECS 4e hành vi 5 | Chờ người chạy (tĩnh: grep không còn trang, mục menu) |
| TC-28 | screen | Màn mua vé, tóm tắt đơn | Không còn khung `ConcessionRefundPolicyNote` | SPECS 4e E1 | Chờ người chạy (tĩnh: grep không còn ConcessionRefundPolicyNote) |

### C-III. Unit behaviors (`unipass-unit-test`)

| ID | Hành vi (từ spec, không từ code) | Oracle | Lỗi bắt được |
|---|---|---|---|
| U-C1 | Đơn có vé tháng bị chặn khi có hồ sơ chờ; vé ngày, tuần, lượt không | TC-01 đến TC-04 | Chặn nhầm vé ngày hoặc vé tuần; không chặn đơn hỗn hợp |
| U-C2 | Mở khóa khi duyệt, từ chối (và rút khi có chức năng) | TC-05 đến TC-08 | Hồ sơ đã xử lý vẫn khóa mua |
| U-C3 | Thứ tự kiểm tra: `FREE` trước, chờ duyệt sau | TC-09 | Mã lỗi sai cho khách `FREE` |
| U-C4 | Cờ `blockedByPendingReview` trên kệ khớp quy tắc chặn của `createOrder` | TC-12, TC-13 | Màn hiện khác server |
| U-C5 | Duyệt hồ sơ không còn tạo hoàn, không đổi ví | TC-20 | Còn sót lời gọi hoàn |
| U-C6 | Hủy vé hoàn đúng `PricePaidVnd` | TC-21 | Công thức hủy sai sau khi bỏ cột |
| U-C7 | Phân bổ không còn trừ dòng hoàn, tổng giữ 300,000 | TC-22 | Phân bổ lệch sau khi bỏ phần đọc dòng hoàn |

### C-IV. Bảng khoảng trống phần C (điền ở bước 4)

| Mã | Mô tả | Xử lý |
|---|---|---|
| GAP-01 | Chưa có chức năng khách rút hồ sơ đang chờ (TC-08) | `@Disabled("GAP-01")`, "designed, not built"; E7 vẫn đúng khi hồ sơ bị từ chối hoặc được duyệt |

