# Nghiệp vụ cốt lõi của UniPass

Một file đọc nhanh: mỗi nghiệp vụ có ví dụ ngoài đời, file thiết kế, file code, rồi đến công thức tính cước và công thức chia tiền.

Chuỗi nghiệp vụ là: một người, một thẻ, trả bằng ví hoặc vé tháng, quẹt lên rồi quẹt xuống, cuối tháng chia tiền cho đúng nhà xe.

Cước và phân bổ doanh thu chỉ tính trong Spring Boot (`server/`). Next.js chỉ hiển thị số nguyên mà API trả về.

Nguồn khóa công thức:

- `docs/database/04-fare-product-catalog.md`
- `docs/database/08-revenue-clearing.md`

Mục lục đủ ba chương của từng mã: `docs/overview/00-muc-luc.md`. Dưới đây chỉ trỏ chương 1. Chương 2 và chương 3 nằm cùng tên file trong `chuong-2-phan-tich-thiet-ke/` và `chuong-3-cai-dat-kiem-thu/`.

## 1. Một tài khoản, một thẻ đang dùng

Ngoài đời giống thẻ xe buýt Hà Nội: một người chỉ có một thẻ đang hoạt động. Mất thẻ thì khóa thẻ cũ rồi phát thẻ mới. Không có hai thẻ cùng quẹt.

Thẻ ảo trên điện thoại đổi mã QR mỗi 30 giây, để người khác không chụp màn hình rồi dùng ké.

| | Đường dẫn |
|---|---|
| Bảng | `docs/database/03-passenger-identity-entitlement.md`, `docs/database/05-account-wallet.md` |
| Nghiệp vụ | `docs/overview/chuong-1-co-so/tuan-anh/uni-28-the-va-qr.md` |
| Code | vòng đời thẻ và QR trong `server/src/main/java/vn/unipass/` |

## 2. Tính tiền một chuyến

Ngoài đời giống taxi, nhưng đơn giá do thành phố khóa, không do tài xế ấn. Lên gần, xuống gần thì trả ít. Đi hết tuyến thì trả nhiều hơn.

Công thức nằm trong `FareCalculator`:

```text
Cước = giá mở cửa + cự ly × giá mỗi km
```

| Phương thức | Mở cửa | Mỗi km | Số đã khóa |
|---|---|---|---|
| Xe buýt | 3.000 đ | 450 đ | 1 km tiền mặt = 4.000 đ |
| Metro | 8.000 đ | 850 đ | Ga 1 → ga 2 tuyến 2A = 8.595 đ |
| Metro | 8.000 đ | 850 đ | Ga 1 → ga 12 = 18.625 đ |

Máy tính bằng số nguyên. 0,7 km được đưa vào dưới dạng 700 mét:

```text
8.000 × 1.000 + 700 × 850 = 8.595.000 phần nghìn đồng
8.595.000 / 1.000 = 8.595 đồng
```

Vé điện tử không làm tròn lên. Hai cách lấy cự ly:

- Vé điện tử: từ điểm lên đến điểm xuống. Metro trừ đúng một lần (`FARE_CHARGE`).
- Tiền mặt trên xe buýt: tính đến cuối tuyến, làm tròn lên nghìn đồng, không quẹt xuống. 3.000 + 450 × 1 km = 3.450, làm tròn lên thành 4.000 đồng. Nhân viên bấm vé lượt và in vé.

| | Đường dẫn |
|---|---|
| Bảng giá | `docs/database/04-fare-product-catalog.md` |
| Chuyến đi | `docs/database/07-afc-events-rides.md` |
| Nghiệp vụ | `docs/overview/chuong-1-co-so/tuan-anh/uni-24-tinh-cuoc.md` |
| Code | `server/src/main/java/vn/unipass/service/calculator/FareCalculator.java` |

`fareMilli` nhân giá mở cửa với 1.000 rồi cộng mét nhân giá mỗi km. `toVnd` với chế độ `NONE` cắt phần lẻ dưới 1 đồng. Chế độ `CEIL` làm tròn lên theo bước nghìn đồng, dùng cho tiền mặt.

## 3. Xe buýt điện tử: giữ lúc lên, trả phần thừa lúc xuống

Ngoài đời giống khách sạn tạm giữ tiền thẻ lúc nhận phòng, rồi chỉ thu đúng số đêm đã ở.

Lên xe buýt, hệ thống chưa biết khách xuống ở đâu, nên giữ số tiền của cả quãng đến cuối tuyến (`FARE_HOLD`). Xuống xe, trả lại phần đường khách không đi (`FARE_RELEASE`). Quên quẹt xuống thì không trả gì, khoản giữ nằm nguyên.

Đi 6 km: khoản giữ bằng cước đến cuối tuyến mô phỏng. Khoản hoàn bằng khoản giữ trừ (3.000 + 450 × 6). Quên xuống thì hoàn bằng 0.

Vé tháng khác vé lượt. Lúc lên chỉ kiểm tra vé còn hạn. Lúc xuống không trừ ví. Chuyến đó chỉ để đếm lượt và chia doanh thu.

| | Đường dẫn |
|---|---|
| Ví | `docs/database/05-account-wallet.md` |
| Nghiệp vụ | `docs/overview/chuong-1-co-so/tuan-anh/uni-27-giu-hoan-tru-cuoc.md` |
| Code | `server/src/main/java/vn/unipass/service/impl/RideWalletServiceImpl.java`, gọi từ `TapServiceImpl` |

## 4. Bán vé và nạp ví

Ngoài đời giống mua vé tháng ở quầy, hoặc chuyển tiền vào ví rồi dùng số dư đó để đi.

Sổ ví chỉ ghi thêm, không sửa dòng cũ. Nạp tiền là một dòng cộng. Mua vé là một dòng trừ. Gửi cùng một lệnh hai lần thì khóa chống trùng chặn lần sau, để không bị trừ hai lần.

Học sinh và sinh viên mua vé tháng ưu tiên bằng 50% giá. Vé tháng một tuyến thuộc trọn nhà xe tuyến đó. Vé tháng liên tuyến và vé đi cả buýt lẫn metro phải chia theo mục 6.

| Nghiệp vụ | File | Code |
|---|---|---|
| Nạp ví | `docs/overview/chuong-1-co-so/tuan-anh/uni-26-so-cai-nap-vi.md` | sổ cái ví |
| Chống gửi trùng | `docs/overview/chuong-1-co-so/tuan-anh/uni-29-khoa-chong-gui-trung.md` | `tblIdempotencyKey` |
| Mua vé, thanh toán, phát hành | `docs/overview/chuong-1-co-so/tuan-anh/uni-30-don-ve-thanh-toan.md` | đơn vé |
| Vé còn hạn, kích hoạt, hết hạn | `docs/overview/chuong-1-co-so/tuan-anh/uni-31-vong-doi-ve.md` | vòng đời vé |
| Giá vé tháng theo đối tượng | `docs/overview/chuong-1-co-so/tuan-anh/uni-25-gia-ve-thoi-gian.md` | bảng giá thời gian |

## 5. Quẹt lên, quẹt xuống

Ngoài đời giống cửa metro Cát Linh: quẹt vào ga, quẹt ra ga khác. Hệ thống ghép hai lần quẹt thành một chuyến.

Đi xe buýt trong vành đai 1, từ 01/07/2026 đến 30/06/2027, được miễn cước. Xe buýt du lịch không được miễn. Người từ 60 tuổi thuộc diện miễn `FREE_POOR`.

| | Đường dẫn |
|---|---|
| Sự kiện quẹt | `docs/database/07-afc-events-rides.md` |
| Nghiệp vụ quẹt | `docs/overview/chuong-1-co-so/bao/uni-100-tap-ride.md` |
| Cổng | `docs/overview/chuong-1-co-so/bao/uni-71-cong-chon-ngu-canh.md`, `uni-101-gate-camera-qr.md` |
| Code | `TapController`, `TapServiceImpl`, `RideController` trong `server/src/main/java/vn/unipass/` |

## 6. Chia vé tháng cho đúng nhà xe

Ngoài đời, một người mua vé tháng 300.000 đồng rồi đi cả metro lẫn xe buýt. Metro và Transerco không được chia đôi. Ai chở nhiều lượt và chở đường dài hơn thì nhận nhiều hơn. Tổng các phần phải đúng 300.000 đồng.

Công thức trong `docs/database/08-revenue-clearing.md` mục 1, code ở `DtiAllocationCalculator`:

```text
Trọng số tuyến = số lượt lên × giá mở cửa + số km × giá mỗi km
Tiền tuyến     = giá vé × trọng số tuyến / tổng trọng số
```

Đơn giá lấy theo loại tuyến: xe buýt 3.000 và 450, metro 8.000 và 850.

Trong máy, cự ly để mét và trọng số để phần nghìn đồng, cho khỏi số lẻ:

```text
WeightMilli = số lượt × giá mở cửa × 1.000 + số mét × giá mỗi km
```

Mỗi tuyến lấy phần nguyên. Đồng lẻ còn lại đưa cho tuyến có phần thập phân lớn hơn. Hòa thì tuyến có mã nhỏ hơn nhận trước. Tổng các dòng luôn bằng đúng giá vé.

### Ví dụ 300.000 đồng

22 ngày, mỗi ngày 2 lượt metro 8 km và 2 lượt buýt 6 km.

| Tuyến | Lượt lên | Km | Trọng số |
|---|---|---|---|
| Metro | 44 | 352 | 44 × 8.000 + 352 × 850 = 651.200 |
| Buýt | 44 | 264 | 44 × 3.000 + 264 × 450 = 250.800 |
| Cộng | | | 902.000 |

- Metro: 300.000 × 651.200 / 902.000 = 216.585,366… → **216.585 đồng**
- Buýt: phần còn lại → **83.415 đồng**
- 216.585 + 83.415 = **300.000**

### Ví dụ 500.000 đồng

| Tuyến | Lượt | Cự ly | WeightMilli |
|---|---|---|---|
| Buýt | 20 | 50.000 m | 20 × 3.000 × 1.000 + 50.000 × 450 = 82.500.000 |
| Metro | 10 | 40.000 m | 10 × 8.000 × 1.000 + 40.000 × 850 = 114.000.000 |

Buýt có phần lẻ lớn hơn nên nhận đồng dư. Kết quả **209.924 + 290.076 = 500.000**. Không dùng 209.900 và 290.100, vì hai số đó ra từ tỷ lệ phần trăm đã làm tròn trước.

Vé mua nhưng không đi lần nào thì trọng số bằng 0. Tiền không bị chia bừa. Nó vào quỹ chờ, chờ chính sách xử lý.

Vé trải qua hai tháng thì chia theo số ngày hiệu lực từng tháng, cùng kiểu phần dư lớn nhất. Tổng vẫn đúng giá vé. Hàm là `splitByDays`.

| | Đường dẫn |
|---|---|
| Công thức và ví dụ | `docs/database/08-revenue-clearing.md` mục 1, 4.3 và 7 |
| Nghiệp vụ | `docs/overview/chuong-1-co-so/tuan-anh/uni-32-ho-so-the-phan-bo-dti.md` |
| Code | `server/src/main/java/vn/unipass/service/calculator/DtiAllocationCalculator.java` |

## 7. Chốt tháng, sao kê, hai người duyệt

Ngoài đời giống công ty chốt công cuối tháng. Kế toán từng nhà xe xem bảng của mình, đồng ý hoặc khiếu nại. Người lập bảng không được tự ký duyệt. Trung tâm điều hành duyệt trước. Sở Giao thông Vận tải duyệt sau. Kỳ có trợ giá thì Sở Tài chính cũng ký. Thứ tự giữa Sở GTVT và Sở Tài chính không cố định.

Thứ tự trong `docs/database/08-revenue-clearing.md` mục 6:

1. Khóa số liệu chuyến trong kỳ.
2. Vé lượt cộng thẳng cho đúng nhà xe, đúng tuyến. Không chia.
3. Vé tháng chạy phân bổ ở mục 6.
4. Kế toán Transerco và kế toán Metro xác nhận sao kê của đơn vị mình. Còn sao kê bị khiếu nại thì kỳ đứng lại, phải tính lại.
5. Người lập kỳ trình duyệt.
6. Cấp 1 là Trung tâm, cấp 2 là Sở GTVT. Duyệt xong thì số khóa. Chi tiền ra tài khoản nhà xe được thiết kế nhưng kỳ này chưa làm.

| Nghiệp vụ | File | Code |
|---|---|---|
| Tạo và tính kỳ | `docs/overview/chuong-1-co-so/kien/uni-66-tinh-ky.md` | dịch vụ kỳ bù trừ |
| Kế toán xác nhận sao kê | `docs/overview/chuong-1-co-so/kien/uni-67-xac-nhan-sao-ke.md` | sao kê nhà xe |
| Trình và duyệt hai cấp | `docs/overview/chuong-1-co-so/kien/uni-68-trinh-duyet-va-duyet.md` | phê duyệt |
| Nối cả quy trình | `docs/overview/chuong-1-co-so/kien/uni-73-dong-bo-quy-trinh-ky-duyet.md` | cùng các lớp trên |
| Bảng trên màn tính toán | cùng file database 08 | `frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx` chỉ hiển thị |

## 8. Gợi ý vé, không được ghi số tiền

So tiền đi lẻ trong 30 ngày với giá vé tháng. Rẻ hơn thì gợi ý mua vé tháng. Không rẻ hơn thì chỉ hiện phép so. Mô hình AI không được ghi một số tiền nào.

| | Đường dẫn |
|---|---|
| Nghiệp vụ | `docs/overview/chuong-1-co-so/tuan-anh/uni-37-goi-y-ve.md` |
| Code | `TicketRecommendationServiceImpl` và `RecommendationCard.tsx` |
