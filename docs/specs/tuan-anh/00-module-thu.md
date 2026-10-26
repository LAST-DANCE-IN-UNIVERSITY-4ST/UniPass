# Module THU — tiền vào và phân bổ DTi

| Mục | Giá trị |
|---|---|
| Người phụ trách | Tuấn Anh |
| Ngày chốt phân công | 11/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/03-tuan-anh.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Khách trả tiền ở module này. Bù trừ chia lại chính số tiền đó. Nếu giá trên vé sai, hoặc thu tiền hai lần, thì mọi dòng chia phía sau đều sai.

Từ 26/10/2026 phần bù trừ chia đôi. Module này giữ **khâu phân bổ**: lấy giá đã trả của vé thời gian, ghép với chuyến đi của Bảo, rồi chia thành các dòng theo tuyến. Kiên giữ khâu kỳ, sao kê và duyệt, và đọc các dòng này qua `PassAllocation`.

Module này dùng bên trong:

- `PricePaidVnd`: giá đã trả, chốt lúc đặt, của từng vé thời gian ([08 §4.3](../../database/08-revenue-clearing.md)).
- Mã dòng giá, giá mở cửa và giá một km theo phương thức, để tính trọng số DTi ([08 §1](../../database/08-revenue-clearing.md)).
- `a` và `b` của từng chuyến, lấy từ `RideQuery` của Bảo.

Module này đưa cho Kiên hai thứ:

- Các dòng phân bổ theo tuyến của từng cửa sổ tháng (`PassAllocation`). Tổng dòng bằng phần giá của cửa sổ ([08 §4.4](../../database/08-revenue-clearing.md)).
- `CashCollectedVnd`: tiền mặt mỗi tổ chức đã tự thu, để trừ vào số phải trả tổ chức đó ([08 §4.10](../../database/08-revenue-clearing.md)).

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-04-gia.md](srs-04-gia.md) | Giá vé lượt, giá vé thời gian, đổi giá | [04-fare-product-catalog.md](../../database/04-fare-product-catalog.md) |
| [srs-05-vi.md](srs-05-vi.md) | Tài khoản, số dư, một thẻ đang dùng, sổ cái, tạm giữ và hoàn | [05-account-wallet.md](../../database/05-account-wallet.md) |
| [srs-06-ban-ve.md](srs-06-ban-ve.md) | Đơn, thanh toán, phát vé, thẻ cứng, kích hoạt vé | [06-ticket-sales.md](../../database/06-ticket-sales.md) |
| [srs-11-nen-tang.md](../shared/srs-11-nen-tang.md) | Khóa chống gửi trùng | `tblIdempotencyKey` trong [11-system-audit.md](../../database/11-system-audit.md) |
| [srs-10a-goi-y-ve.md](srs-10a-goi-y-ve.md) | Gợi ý gói vé rẻ hơn | [10-ai.md](../../database/10-ai.md) |
| [srs-08-bu-tru.md](../kien/srs-08-bu-tru.md), chỉ `UP-CLR-03..05` và `UP-CLR-09..11` | Chia vé thời gian theo DTi, vé nằm hai tháng | [08-revenue-clearing.md](../../database/08-revenue-clearing.md) §4.3 và §4.4 |

Căn cứ giá: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md).

## 3. Bảng P0 (16)

| Nhóm | Bảng |
|---|---|
| Giá | `tblFareRule`, `tblTicketProduct`, `tblTicketPrice` |
| Ví | `tblTransitAccount`, `tblAccountBalance`, `tblFareMedium`, `tblLedgerEntry` |
| Bán vé | `tblTicketOrder`, `tblTicketOrderLine`, `tblPassengerTicket`, `tblPayment`, `tblPhysicalCardRequest` |
| Nền | `tblIdempotencyKey` |
| AI | `tblTicketRecommendation` |
| Phân bổ | `tblPassAllocation`, `tblPassAllocationLine` |

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `FareQuote`, `FareWeightRate` | Bảo |
| `PassAllocation` | Kiên |
| `Wallet`, `FareMedium`, `TicketLifecycle` | Bảo |
| `SalesQuery` (tiền mặt) | Kiên |

| Dùng | Của ai |
|---|---|
| `Entitlement` (giá ưu tiên) | Bảo |
| `RideQuery` (phân bổ DTi và gợi ý vé) | Bảo |
| `AuthZ` | Kiên |

## 5. Phần khó của module

- Sổ cái chỉ ghi thêm. Số dư sau một cụm giữ và hoàn phải khớp tổng sổ (UP-WAL-08, [srs-05](srs-05-vi.md) §3.2).
- Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần (UP-SALE-05).
- Giá chốt lúc đặt. Đổi bảng giá sau không đổi đơn cũ (UP-SALE-02, UP-FARE-06).
- Một tài khoản chỉ một thẻ đang dùng. QR thẻ ảo đổi mỗi 30 giây (UP-WAL-02).
- Chia DTi với làm tròn phần dư lớn nhất, ổn định khi bằng nhau. Tổng dòng bằng phần giá (UP-CLR-03..05).
- Chia giá vé theo ngày giữa các tháng, cùng luật phần dư. Chuyến chỉ thuộc cửa sổ có `BusinessDate` của nó (UP-CLR-09..11).

## 6. Màn hình

| Màn hình | Người dùng |
|---|---|
| Mua vé và thanh toán | Hành khách, điện thoại |
| Thẻ của tôi, QR đổi mỗi 30 giây | Hành khách, điện thoại |
| Xem gợi ý vé | Hành khách |

Việc chung: Docker Compose chạy demo (một Postgres, một API, một web), theo [02-cong-nghe-va-demo.md](../architecture/02-cong-nghe-va-demo.md) §2 và §5.

## 7. Bài kiểm tra bắt buộc

| Bài | Kết quả đúng | Nguồn |
|---|---|---|
| Metro ga 1 → ga 2 tuyến 2A | 8.595đ | [00 §5](../../database/00-danh-gia-va-pham-vi.md) |
| Metro ga 1 → ga 12 | 18.625đ | 00 §5 |
| Buýt 1 km tiền mặt | 4.000đ | [srs-04](srs-04-gia.md) UP-FARE-04 |
| Vé tháng ưu tiên | 250.000đ, bằng 50% giá thường | [00 §4](../../database/00-danh-gia-va-pham-vi.md) |
| Vé 300.000đ, trọng số metro 651.200 và buýt 250.800 | 216.585 + 83.415 = 300.000 | [00 §5](../../database/00-danh-gia-va-pham-vi.md) |
| Vé 500.000đ, buýt 20 lượt 50 km, metro 10 lượt 40 km | 209.924 + 290.076 = 500.000 | [srs-08](../kien/srs-08-bu-tru.md) Q17 |
| Vé tháng 500.000đ kích hoạt 15/10 | Tháng 10: 283.333, tháng 11: 216.667 | [srs-08](../kien/srs-08-bu-tru.md) UP-CLR-09 |
| Chuyến ngày 14/11 của vé kích hoạt 15/10 | Thuộc cửa sổ tháng 11 | [srs-08](../kien/srs-08-bu-tru.md) UP-CLR-10 |
| Cửa sổ tháng 11 không có chuyến | `UNALLOCATED_POOL`, không có dòng kỳ | [srs-08](../kien/srs-08-bu-tru.md) UP-CLR-11 |

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration bảng của mình. Seed ba vé đa phương thức. Hàm giá và ba số 8.595 / 18.625 / 4.000. Hàm chia DTi thuần số nguyên và bài 216.585 + 83.415 |
| 16–22/10 | API ví và sổ cái. Đơn vé, thanh toán, khóa chống gửi trùng. Hồ sơ thẻ cứng. Chia giá vé theo tháng (500.000đ → 283.333 + 216.667) |
| 23–29/10 | QR 30 giây. Kích hoạt vé ở lần quẹt đầu. `SalesQuery` (tiền mặt) cho Kiên. Bảng phân bổ và bài 209.924 + 290.076 |
| 30/10–06/11 | Job phân bổ đọc `RideQuery` thật của Bảo, mở `PassAllocation` cho Kiên. Màn hình mua vé, thẻ của tôi. Gợi ý vé |
| 07–13/11 | Chạy hết đường demo cùng nhóm. Docker Compose. Viết `03-tuan-anh.md` |
| 14–20/11 | Chạy lại bài kiểm tra. Chỉ sửa lỗi chặn demo |

## 9. Câu hỏi còn mở

| Mã | Câu hỏi | Trả lời |
|---|---|---|
| Q2 | Vé dài hạn phân bổ khi hết hạn hay theo tháng | |
| Q7 | Vé bổ sung khi đi quá chặng | |
| Q11 | Demo có vé lượt tại quầy và trả theo lượt bằng ví không | |
| Q14 | Vé nằm trong hai tháng | 17/10/2026: chia theo ngày, DTi từng tháng |
| Q17 | Bài 500.000đ | 17/10/2026: có |

## 10. Ngoài phạm vi

Ma trận ga, mô phỏng đổi giá ΔG, ca bán riêng, lịch sử gắn thẻ, EMV, mua hộ trẻ em.
