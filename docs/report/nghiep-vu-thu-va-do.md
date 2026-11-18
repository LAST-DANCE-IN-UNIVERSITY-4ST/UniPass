# Nghiệp vụ Thu (Tuấn Anh) và Đo (Bảo), và chúng nối với nhau thế nào

Trang này kể bằng ví dụ thật: một hành khách đi lại trong một tuần, phần nào do Thu lo, phần nào do Đo lo, và hai phần gặp nhau ở đâu. Nó bổ sung cho [00-phan-cong.md](00-phan-cong.md) (ai làm gì) và [03-giao-dien-module.md](../specs/architecture/03-giao-dien-module.md) (hàm nào gọi hàm nào).

Trạng thái ghi trong trang này tính đến **28/10/2026**. Những chỗ chưa chốt nằm ở mục 8 và để trống ô trả lời.

## 1. Hai module, một câu mỗi bên

| | Thu (Collect), Tuấn Anh | Đo (Measure), Bảo |
|---|---|---|
| Trả lời câu hỏi | **Bao nhiêu tiền?** | **Ai đã đi đâu, bao xa?** |
| Giữ | Giá, ví, sổ cái, thẻ, vé, thanh toán, chia giá vé thời gian | Tuyến, điểm dừng, thiết bị, hồ sơ hành khách, đối tượng ưu đãi, lần quẹt, chuyến, cảnh báo gian lận |
| Không bao giờ làm | Không biết xe đi tuyến nào, dừng ở đâu | Không tính tiền, không ghi sổ cái |
| Con số nó đưa cho bù trừ | Giá đã trả, trọng số DTi, các dòng phân bổ | `aᵢ` (số lần lên) và `bᵢ` (số mét đã đi) trên từng tuyến |

Công thức bù trừ cần cả hai. DTi chia giá vé theo `aᵢ × giá mở cửa + bᵢ × giá một km` của từng tuyến ([08 §1](../database/08-revenue-clearing.md)). Đo sinh ra `aᵢ`, `bᵢ`. Thu giữ giá mở cửa, giá một km và giá đã trả. Thiếu một bên thì không chia được.

Một quy tắc giữ hai bên không chồng chéo: **công thức cước chỉ nằm ở Thu**. Đo hỏi giá, không tự tính ([03 §3](../specs/architecture/03-giao-dien-module.md), ADR-0003).

## 2. Từ ngữ dùng trong trang này

| Từ | Nghĩa |
|---|---|
| Tạm giữ cước (`FARE_HOLD`) | Khách lên buýt thì ví bị giữ trước khoản tiền đi đến **cuối tuyến**, vì chưa biết khách xuống đâu |
| Hoàn phần thừa (`FARE_RELEASE`) | Khách xuống thì ví nhận lại phần giữ thừa: khoản giữ trừ cước thực |
| Quên xuống | Khách không quẹt xuống. Không hoàn, khoản đã giữ là cước cuối |
| Chuyến (`tblRide`) | Một lần lên và (nếu có) một lần xuống, đã ghép |
| Thẻ đang dùng | Mỗi tài khoản chỉ một thẻ `APP_QR` (thẻ ảo) hoặc `NFC_CARD` (thẻ cứng) ở trạng thái `ACTIVE` |
| QR 30 giây | Mã của thẻ ảo, đổi mỗi 30 giây, hết 30 giây thì không dùng được |
| Vành đai 1 (`RING1`) | Vùng mà buýt trợ giá lên ở đó được miễn cước từ 01/07/2026 đến 30/06/2027 |
| DTi | Cách chia một giá vé cho các tuyến theo số lần lên và số km |
| `RideQuery`, `NetworkQuery`, `Entitlement` | Các giao diện Đo đưa ra (chuyến, mạng lưới, đối tượng ưu đãi) |
| `Wallet`, `FareMedium`, `FareQuote` | Các giao diện Thu đưa ra (giữ/hoàn/trừ ví, tìm thẻ, tính cước) |

## 3. Một tuần của khách Lan

Lan là khách giả tưởng. Số tiền lấy từ các bài kiểm tra đã chốt ([00 §5](../database/00-danh-gia-va-pham-vi.md)) khi có, và được ghi rõ khi là ví dụ minh họa.

### Thứ Hai: Lan có ví và có thẻ ảo

| Việc | Ai | Điều xảy ra |
|---|---|---|
| Lan đăng ký bằng email và đăng nhập | Kiên | Có tài khoản đăng nhập và hồ sơ hành khách ([srs-01](../specs/kien/srs-01-dang-nhap.md)) |
| Lan nạp 100.000 đồng | **Thu** | Một dòng thanh toán, một dòng sổ cái loại nạp, số dư 100.000. Sổ cái không sửa dòng cũ, sai thì ghi dòng đảo ([srs-05](../specs/tuan-anh/srs-05-vi.md) UP-WAL-01, UP-WAL-08) |
| Lan bấm kích hoạt thẻ ảo | **Thu** | Một thẻ `APP_QR` ở `ACTIVE`. Bấm lần hai khi thẻ còn `ACTIVE` bị từ chối (UP-WAL-02) |
| App hiện QR | **Thu** | Mỗi 30 giây app xin QR mới. QR cũ vẫn dùng được đến hết 30 giây của nó |

Vì sao tách: tiền và thẻ là chuyện của Thu. Đo chưa tham gia, vì Lan chưa đi đâu.

### Thứ Ba: Lan đi buýt, xuống đúng lúc (ví dụ cốt lõi)

Ví dụ minh họa: điểm lên cách cuối tuyến 12 km, Lan xuống sau 6 km. Công thức khóa: buýt 3.000 + 450 đồng/km.

| Bước | Ai | Việc |
|---|---|---|
| 1 | Thiết bị trên xe | Gửi lần quẹt: thiết bị nào, số thứ tự mấy, ngày vận hành nào, QR |
| 2 | **Đo** | Kiểm trùng bằng (thiết bị, số thứ tự, ngày). Gửi lại cùng bộ ba thì không tạo thêm lần quẹt (UP-RIDE-02) |
| 3 | **Thu** (do Đo gọi `FareMedium`) | Từ QR tìm ra tài khoản và thẻ. QR quá 30 giây, sai chữ ký, hoặc thẻ đã khóa thì trả lỗi tương ứng và Đo từ chối cho lên |
| 4 | **Đo** | Hỏi điểm lên thuộc vùng nào (`NetworkQuery`). Nếu `RING1` trong thời gian miễn thì cước 0 và dừng ở đây (xem thứ Năm) |
| 5 | **Đo** gọi **Thu** (`Wallet`) | Đo đưa mã chuyến, tài khoản, tuyến và điểm lên. Thu hỏi Đo cự ly đến cuối tuyến (`NetworkQuery`), hỏi chính mình giá (`FareQuote`): 3.000 + 450 × 12 = **8.400 đồng**. Số dư 100.000 đủ, Thu ghi `FARE_HOLD` 8.400, số dư còn 91.600 |
| 6 | **Đo** | Mở chuyến `OPEN`, lưu `HeldAmountVnd = 8.400` |
| 7 | Lan xuống, quẹt ra | Thiết bị gửi lần quẹt xuống |
| 8 | **Đo** | Ghép với chuyến mở, tính cự ly bằng hiệu cự ly tích lũy hai điểm: 6.000 m |
| 9 | **Thu** | Cước thực = 3.000 + 450 × 6 = **5.700 đồng** (số khóa của bài buýt 6 km). Hoàn = 8.400 − 5.700 = **2.700 đồng**. Ghi `FARE_RELEASE` 2.700, số dư 94.300 |
| 10 | **Đo** | Chuyến `COMPLETED`, cước cuối 5.700 |

Điều kiểm tra được: số dư luôn bằng tổng các dòng sổ (`CR` trừ `DR`). Sau chuyến này: 100.000 − 8.400 + 2.700 = 94.300 (srs-05 §3.2).

Nếu số dư không đủ ở bước 5 thì Thu từ chối giữ cước, và Đo trả `DENY_INSUFFICIENT` cho thiết bị: khách không lên được ([07 mục B.5](../database/07-afc-events-rides.md)).

### Thứ Tư: Lan quên quẹt xuống

| Việc | Ai | Điều xảy ra |
|---|---|---|
| Bước 1 đến 6 như thứ Ba | Đo, Thu | Ví bị giữ 8.400, từ 94.300 còn 85.900 |
| Không có lần quẹt xuống | **Đo** | Khi quá hạn (job hoặc không có lần quẹt ra), Đo đóng chuyến là quên xuống. Cước cuối bằng đúng khoản đã giữ |
| Hoàn | **Thu** | **Không có dòng hoàn**. Thu không có hàm nào cho trường hợp này: không ai gọi hoàn thì không có dòng |

Ví chỉ còn 85.900 (94.300 sau chuyến thứ Ba trừ 8.400 đã giữ), và con số đó không đổi nữa. Đây là lý do tạm giữ đến **cuối tuyến**: người quên xuống bị tính tối đa, nên không ai lợi dụng bằng cách không quẹt ra (UP-WAL-06, UP-RIDE-06).

### Thứ Năm: Lan lên buýt ở điểm trong Vành đai 1

| Việc | Ai | Điều xảy ra |
|---|---|---|
| Quẹt lên ở điểm `RING1`, buýt trợ giá, trong 01/07/2026–30/06/2027, không phải buýt du lịch | **Đo** | Cước bằng 0 (UP-RIDE-07). Chuyến vẫn được lưu để chia DTi |
| Giữ cước | **Thu không được gọi** | Sổ cái không nhận dòng 0 đồng (ràng buộc `AmountVnd > 0` của `tblLedgerEntry`), nên Đo không gọi giữ cước khi cước bằng 0 |

Đây là ví dụ rõ nhất về ranh giới: *quyết định có thu tiền hay không* là của Đo (biết điểm dừng thuộc vùng nào), còn *thu bao nhiêu và ghi vào sổ* là của Thu.

### Thứ Sáu: Lan đi metro tuyến 2A

| Chặng | Cự ly (từ cự ly tích lũy do Đo giữ) | Cước (Thu tính) |
|---|---|---|
| Ga 1 → ga 2 | 700 m | **8.595 đồng** |
| Ga 1 → ga 12 | 12.500 m | **18.625 đồng** |

Metro khác buýt ở chỗ cổng ra bắt buộc quẹt lại thẻ đã quẹt vào, nên khi đi bằng ví không tạm giữ rồi hoàn. Cổng vào chỉ kiểm tra ví đủ tối thiểu 8.000 đồng và mở chuyến; lúc quẹt ra cổng ra, Thu mới ghi **một** dòng trừ (`FARE_CHARGE`) đúng cự ly ga vào → ga ra (UP-WAL-07). Hai tuyến metro khác nhau thì tính hai chuyến riêng, không cộng cự ly vào một cước (UP-NET-06).

### Thứ Bảy: Lan mua vé tháng

| Việc | Ai | Điều xảy ra |
|---|---|---|
| Hệ thống hỏi Lan có đối tượng ưu tiên không | **Đo** giữ dữ liệu, **Thu** hỏi (`Entitlement`) | Lan là sinh viên và đối tượng ưu tiên đã được duyệt và còn hiệu lực: giá `PRIORITY`. Nếu không: giá thường |
| Tra giá | **Thu** | Vé tháng ưu tiên bằng đúng 50% giá thường (250.000 so với 500.000) (UP-SALE-03, UP-FARE-05). Giá lưu thành dòng riêng, không nhân đôi trong mã |
| Thanh toán và phát vé | **Thu** | Đơn, dòng đơn, thanh toán, vé `ISSUED`. Gửi lại cùng khóa chống trùng thì không trừ tiền lần hai (UP-SALE-05) |
| Lan quẹt lần đầu bằng vé này | **Thu** (do Đo gọi `TicketLifecycle`) | Vé `ISSUED` chuyển sang `ACTIVE` ở lần quẹt đầu (UP-SALE-09) |

Hết hạn ưu đãi sinh viên không thu hồi vé tháng đã mua. Lần mua sau dùng giá mới (UP-PAX-06).

### Chủ Nhật trở đi: Lan đi bằng vé tháng

| Việc | Ai | Điều xảy ra |
|---|---|---|
| Quẹt lên | **Đo** (hỏi Thu về vé) | Chỉ kiểm tra vé còn hạn, đúng tuyến, chưa khóa. Vé hết hạn hoặc sai tuyến thì từ chối (UP-RIDE-09) |
| Quẹt xuống | **Đo** | Không trừ ví. Chuyến vẫn lưu, kèm mã vé (UP-RIDE-03) |

Vì sao vẫn lưu chuyến dù không trừ tiền: vì vé 500.000 đồng đó phải được chia cho các tuyến Lan đã đi.

### Cuối kỳ: chia giá vé tháng của Lan

Đây là chỗ hai module nối chặt nhất.

1. **Đo** đưa cho Thu danh sách chuyến của vé trong cửa sổ hiệu lực, qua `RideQuery`: tuyến, nhà vận hành, số mét, mã vé, giờ lên.
2. **Thu** hỏi chính mình giá mở cửa và giá một km của từng phương thức tại ngày đó (`FareWeightRate`), tính trọng số mỗi tuyến, rồi chia giá vé.
3. **Thu** ghi các dòng phân bổ theo tuyến (`PassAllocation`). Tổng các dòng bằng đúng giá vé.
4. **Kiên** đọc các dòng đó, thêm vé lượt và tiền mặt, gom sao kê từng tổ chức, cho qua hai cấp duyệt.

Ví dụ khóa để chia đúng ([00 §5](../database/00-danh-gia-va-pham-vi.md)): vé 300.000 đồng, trọng số metro 651.200, trọng số buýt 250.800, ra **216.585 + 83.415 = 300.000**. Cách ra: mỗi phần chia theo tỷ lệ rồi làm tròn xuống (216.585 và 83.414, cộng lại thiếu 1 đồng), đồng còn dư cộng vào dòng có phần lẻ lớn nhất, ở đây là buýt. Tổng luôn bằng giá vé.

Ví dụ thứ hai: vé 500.000 đồng, buýt 20 lượt 50 km, metro 10 lượt 40 km, ra **209.924 + 290.076 = 500.000** ([srs-08](../specs/kien/srs-08-bu-tru.md) Q17).

Ví dụ thứ ba, vé nằm hai tháng: vé tháng 500.000 đồng kích hoạt 15/10 được chia **283.333 cho tháng 10 và 216.667 cho tháng 11**. Chuyến ngày 14/11 thuộc cửa sổ tháng 11. Cửa sổ không có chuyến nào thì phần tiền vào quỹ chưa phân bổ (UP-CLR-09..11).

Nếu số mét hay số lần lên của Đo sai thì mọi dòng chia sai theo. Đó là lý do tiếp theo.

### Bất cứ lúc nào: cảnh báo gian lận

Hai lần quẹt cách nhau quá ngắn so với quãng đường giữa hai điểm thì **Đo** tạo một cảnh báo `IMPOSSIBLE_TRAVEL` (UP-AI-03). Cảnh báo không khóa thẻ và **không ghi số tiền** (UP-AI-04). Lý do: lần quẹt giả làm sai `aᵢ` và `bᵢ`, tức là làm lệch bù trừ.

### Gợi ý vé

**Thu** đọc các chuyến đã đi của khách qua `RideQuery` và gợi ý gói vé rẻ hơn. Máy chỉ gợi ý, không ghi số tiền ([srs-10a](../specs/tuan-anh/srs-10a-goi-y-ve.md)).

## 4. Ai gọi ai: các giao diện giữa Thu và Đo

Bảng này đầy đủ hơn mục 3 ở phần "gọi". Cột trạng thái là tình hình mã nguồn ngày 28/10/2026.

| Giao diện | Bên cung cấp | Bên dùng | Dùng khi nào (ví dụ trên) | Trạng thái |
|---|---|---|---|---|
| `FareQuote` (`FareService.calculateFare`) | Thu | Đo, gợi ý vé | Tính cước thực khi xuống (5.700), cước metro (8.595) | Có mã (UNI-24) |
| `FareQuote` theo mã dòng giá (`quoteByFareRuleId`) | Thu | Thu, Đo | Tính lại một chuyến cũ đúng giá cũ (UP-FARE-06) | Có mã (UNI-24) |
| `FareWeightRate` (`getFareWeightRate`) | Thu | Thu (chia DTi) | Giá mở cửa và giá một km tại ngày chuyến | Có mã (UNI-24) |
| `Wallet` (`RideWalletService`: giữ, hoàn, trừ) | Thu | Đo | Bước 5 và 9 của thứ Ba; metro thứ Sáu | Có mã (UNI-27) |
| `FareMedium` (`FareMediumService.findByQr`) | Thu | Đo | Bước 3 của thứ Ba: từ QR ra tài khoản và thẻ | Có mã (UNI-28). Tra thẻ NFC theo UID chưa có |
| `TicketLifecycle` | Thu | Đo | Vé `ISSUED` thành `ACTIVE`, kiểm vé còn hạn | Chưa làm (task bán vé) |
| `Entitlement` (`EntitlementService`) | Đo | Thu | Giá `PRIORITY` thứ Bảy | Thu có giao diện và bản mặc định từ chối mọi khách (UNI-25); chờ bản thật của Đo |
| `NetworkQuery` | Đo | Thu, Kiên | Cự ly đến cuối tuyến, cự ly hai điểm, vùng của điểm dừng, nhà vận hành của tuyến | Thu có giao diện tạm và bản giả (UNI-27); Đo có bản riêng trong PR #34, chưa merge, **hai bản khác nhau** (mục 8) |
| `RideQuery` | Đo | Thu (chia DTi, gợi ý vé), Kiên | Cuối kỳ: chuyến của từng vé | Chưa làm |
| `PassAllocation` | Thu | Kiên | Các dòng phân bổ theo tuyến | Chưa làm |
| `SalesQuery` | Thu | Thu, Kiên | Tiền mặt mỗi tổ chức đã thu | Chưa làm |

Mỗi giao diện là một interface ở tầng `service`. Bên dùng không gọi bảng của bên cung cấp. Bên dùng chưa có bản thật thì viết bản giả trả **đúng các số đã chốt** (8.595, 18.625, 4.000, buýt 6 km, 651.200 / 250.800), không tự đặt số mới ([03 §3](../specs/architecture/03-giao-dien-module.md)).

## 5. Dữ liệu dùng chung

| Dữ liệu | Chủ sở hữu | Ai đọc | Chỗ nối |
|---|---|---|---|
| `tblFareMedium` (thẻ) | Thu | Đo | `tblTapEvent.FareMediumId` và `tblRide.FareMediumId` trỏ vào thẻ. Thẻ đã khóa vẫn giữ `TransitAccountId`, nên chuyến cũ vẫn tra được về đúng tài khoản |
| `tblLedgerEntry` (sổ cái) | Thu | Thu, Kiên | Dòng giữ, hoàn, trừ mang `RideId` và ngày vận hành của chuyến (liên kết logic, không khóa ngoại). `tblRide` do Đo giữ |
| `tblPassengerTicket` (vé đã phát) | Thu | Đo | `tblRide.PassengerTicketId` là chuyến đi bằng vé thời gian |
| `tblPassenger`, `tblPassengerEntitlement` | Đo | Thu (qua `Entitlement`) | Chọn giá `PRIORITY` hay giá thường |
| `tblStop.ZoneCode` | Đo | Đo | Quyết định miễn cước Vành đai 1 |
| `tblRouteVariantStop` (cự ly tích lũy) | Đo | Thu (qua `NetworkQuery`) | Cự ly đến cuối tuyến và giữa hai điểm |
| `tblFareRule` (dòng giá) | Thu | Thu | Giá mở cửa, giá một km theo phương thức và ngày; Đo không đọc bảng này |
| `tblRide` (chuyến) | Đo | Thu (qua `RideQuery`), Kiên | Nguồn của `aᵢ`, `bᵢ` |

Quy tắc: **một người sở hữu một bảng**. Không chuyển bảng của người này cho người kia nếu chưa có quyết định của nhóm ([CLAUDE.md](../../CLAUDE.md), mục Owners).

## 6. Những quy tắc nghiệp vụ nằm ở chỗ giáp ranh

| Quy tắc | Đo làm gì | Thu làm gì | Nguồn |
|---|---|---|---|
| Một tài khoản một thẻ đang dùng | Nhận thẻ qua `FareMedium`, không tự kiểm | Giữ ràng buộc, từ chối thẻ thứ hai | UP-WAL-02 |
| QR đổi mỗi 30 giây | Thiết bị gửi QR lên để tra | Cấp QR, kiểm chữ ký và tuổi | 05 §4.3 |
| Buýt điện tử: giữ đến cuối tuyến, hoàn phần thừa, quên xuống thì không hoàn | Ghép lần quẹt, tính cự ly, đóng chuyến quên xuống | Tính cước, ghi dòng giữ và hoàn | UP-WAL-05, 06; UP-RIDE-04..06 |
| Miễn cước Vành đai 1 | Biết điểm lên thuộc vùng nào, quyết cước 0 | Không ghi dòng 0 đồng | UP-RIDE-07 |
| Vé thời gian: quẹt lên chỉ kiểm hạn, quẹt xuống không trừ ví | Gọi kiểm vé, lưu chuyến | Giữ trạng thái vé, kích hoạt ở lần quẹt đầu | UP-RIDE-03, UP-SALE-09 |
| Ưu đãi quyết giá | Duyệt và giữ đối tượng, mốc **từ 60 tuổi** (không phải trên 60) | Chọn giá `PRIORITY` khi có đối tượng ưu tiên còn hiệu lực | UP-PAX-03, UP-SALE-03 |
| Tiền mặt: tính đến cuối tuyến, làm tròn lên nghìn, không quẹt xuống (buýt 1 km = 4.000) | Không bắt quẹt xuống cho chuyến tiền mặt | Tính cước, ghi tiền mặt thu hộ theo tổ chức | UP-FARE-03; UP-SALE-08 (Q11: phần tiền mặt chưa chốt) |
| Quẹt đúp, gửi lại | Chặn bằng (thiết bị, số thứ tự, ngày) | Mỗi chuyến chỉ một dòng giữ, một dòng hoàn, một dòng trừ; gọi lại trả dòng cũ | UP-RIDE-02; UNI-27 |
| Cước đã chốt không bị tính lại khi đổi giá | Chuyến đã lưu nhà vận hành tại lúc đi | Đổi giá = thêm dòng mới, đóng dòng cũ | UP-FARE-06, UP-RIDE-08 |
| Máy không ghi tiền | Cảnh báo gian lận chỉ báo | Gợi ý vé chỉ gợi ý | UP-AI-04 |

## 7. Các bài kiểm tra bắt buộc và người giữ

| Bài | Kết quả đúng | Người giữ | Hai module gặp nhau ở đâu |
|---|---|---|---|
| Metro ga 1 → ga 2 | 8.595 | Thu | Đo cung cấp 700 m, Thu tính |
| Metro ga 1 → ga 12 | 18.625 | Thu | Đo cung cấp 12.500 m |
| Buýt 1 km tiền mặt | 4.000 | Thu | Đo cung cấp cự ly đến cuối tuyến |
| Buýt điện tử 6 km | Giữ đến cuối tuyến giả lập; hoàn = giữ − (3.000 + 450×6); quên xuống = không hoàn | **Đo** giữ bài; Thu cung cấp ví | Đo quẹt và đóng chuyến, Thu ghi dòng |
| Vé 300.000 | 216.585 + 83.415 | Thu giữ phép chia; Kiên kiểm tổng | Đo cung cấp chuyến |

## 8. Điểm Thu và Đo cần chốt với nhau

Ghi theo kết quả đọc PR #34 của Bảo và mã của Thu. **Chốt UNI-58 (2026-10-30).**

| Mã | Điểm | Vì sao quan trọng | Trả lời |
|---|---|---|---|
| T1 | `NetworkQuery` có hai bản khác nhau cùng tên. Thu: cự ly theo số thứ tự điểm và hàm đến cuối tuyến. Đo: cự ly theo mã điểm dừng, thêm vùng và nhà vận hành. Thống nhất một chữ ký | Gộp hai bản sẽ không biên dịch được, và nếu vá sơ sài thì số thứ tự bị đưa vào chỗ mã điểm dừng, sai âm thầm | **UNI-58 Q2 (a):** giữ chữ ký Thu (`distanceMetres` / `distanceToTerminalMetres` theo `routeVariantId` + `SeqNo`). Thêm trên cùng interface: `zoneCode(stopId)`, `operatorOrganizationId(routeId, onDate)`. Không đổi sang StopId |
| T2 | Chuyến có lưu mã dòng giá không. Tài liệu hiện nói có (UP-FARE-06, UP-RIDE-08); PR #34 cắt cột này | Hoàn phần thừa cần tính lại cước thực đúng dòng giá lúc giữ. Phương án: chọn dòng giá theo ngày chuyến thay vì mã | **UNI-58 Q8 (a):** bắt buộc snapshot `FareRuleId` trên chuyến |
| T3 | Chuyến và lần quẹt có lưu biến thể lộ trình không (PR #34 cắt cột này) | Cự ly cần biết chiều đi hay chiều về của tuyến | **UNI-58 Q9 (a):** có `RouteVariantId` trên `tblRide` (và tap nếu cần) |
| T4 | Tra thẻ NFC theo UID: Thu cung cấp hàm (UID băm bằng khóa của Thu), hay Đo tự làm | Đo không có khóa băm của Thu nên không tự tra được | **UNI-58 Q10:** demo chỉ nhận diện bằng quẹt QR app; bỏ quẹt NFC |
| T5 | Tạm giữ tính từ điểm lên đến cuối tuyến, hay cả chiều dài tuyến (PR #34 viết "TotalDistanceM") | Lên giữa tuyến mà giữ cả tuyến thì giữ thừa, và khách quên xuống bị thu thừa | **UNI-58 Q3:** tạm giữ cước full từ điểm lên đến terminal biến thể; không tap-out thì không release |
| T6 | Thiết bị buýt trong seed demo đặt ở điểm `RING1` | Mọi chuyến từ thiết bị đó miễn phí, nên không trình diễn được bài buýt 6 km | **UNI-58 Q11:** đồng ý — thiết bị/điểm lên demo mặc định ngoài `RING1`; ≥1 điểm `RING1` cho bài miễn; seed gắn sai thì task mạng chuyển |
| T7 | Cự ly hai điểm dùng giá trị tuyệt đối | Xuống trước điểm lên vẫn ra cước, không báo lỗi | **UNI-58 Q12 (a):** `toSeqNo` trước `fromSeqNo` → lỗi nghiệp vụ, không lấy trị tuyệt đối |
| T8 | `RideQuery` chưa trả phương thức (buýt hay metro) của chuyến, và `CoverageType` bị cắt | Thu cần phương thức để lấy giá mở cửa, giá một km, và cần phân biệt chuyến của vé tháng với vé lượt khi chia DTi | **UNI-58 Q13:** trường tối thiểu gồm RideId, TapInId, TapOutId, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, RouteId, RouteVariantId, FareRuleId, BaseFareVnd, HeldAmountVnd, PaymentClass (chỉ điện tử), FareStatus, Status, FareWeightMilli, BusinessDate, OrganizationId, DistanceM, ModeId, FareAmountVnd |
| T9 | Mã chuyến phải ổn định qua các lần gửi lại | Thu chống giữ hai lần theo mã chuyến | **UNI-58 Q14:** đồng ý; Đo sinh `RideId` lúc tạo chuyến `OPEN` (sau tap-in ALLOW); Thu chỉ nhận `RideId` |

## 9. Quy tắc làm việc giữa hai người

1. **Đổi chữ ký giao diện thì báo bên kia trước**, rồi sửa [03-giao-dien-module.md](../specs/architecture/03-giao-dien-module.md) cùng PR.
2. **Không sửa migration đã chạy.** Đổi bảng bằng migration mới.
3. **Bỏ, đổi tên hoặc chuyển một bảng hay cột** thì hỏi lý do, đưa phương án giữ đúng nghiệp vụ ban đầu nhất, và ghi câu trả lời vào tài liệu của bảng đó, trang overview của chức năng, `SPECS.md` và `DELIVERY.md` ([CLAUDE.md](../../CLAUDE.md), quy tắc đổi thiết kế). Người sở hữu bảng được báo.
4. **Bản giả trả đúng số đã chốt**, không tự đặt số mới.
5. **Công thức cước chỉ ở Thu**; **quyết định ai miễn cước, ai là chuyến, ai là cảnh báo chỉ ở Đo**.
6. Mỗi người giữ bài kiểm tra của mình (mục 7) và chạy lại trước khi nộp.
