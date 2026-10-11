# Module THU — tiền vào

| Mục | Giá trị |
|---|---|
| Người phụ trách | Bảo |
| Ngày chốt phân công | 11/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/03-bao.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Khách trả tiền ở module này. Bù trừ chia lại chính số tiền đó. Nếu giá trên vé sai, hoặc thu tiền hai lần, thì mọi dòng chia phía sau đều sai.

Module này đưa cho phần chia của Kiên ba thứ:

- `PricePaidVnd`: giá đã trả, chốt lúc đặt, của từng vé thời gian ([08 §4.3](../../database/08-revenue-clearing.md)).
- `CashCollectedVnd`: tiền mặt mỗi tổ chức đã tự thu, để trừ vào số phải trả tổ chức đó ([08 §4.10](../../database/08-revenue-clearing.md)).
- Mã dòng giá, giá mở cửa và giá một km theo phương thức, để tính trọng số DTi ([08 §1](../../database/08-revenue-clearing.md)).

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-04-gia.md](srs-04-gia.md) | Giá vé lượt, giá vé thời gian, đổi giá | [04-fare-product-catalog.md](../../database/04-fare-product-catalog.md) |
| [srs-05-vi.md](srs-05-vi.md) | Tài khoản, số dư, một thẻ đang dùng, sổ cái, tạm giữ và hoàn | [05-account-wallet.md](../../database/05-account-wallet.md) |
| [srs-06-ban-ve.md](srs-06-ban-ve.md) | Đơn, thanh toán, phát vé, thẻ cứng, kích hoạt vé | [06-ticket-sales.md](../../database/06-ticket-sales.md) |
| [srs-11-nen-tang.md](../shared/srs-11-nen-tang.md) | Khóa chống gửi trùng | `tblIdempotencyKey` trong [11-system-audit.md](../../database/11-system-audit.md) |
| [srs-10a-goi-y-ve.md](srs-10a-goi-y-ve.md) | Gợi ý gói vé rẻ hơn | [10-ai.md](../../database/10-ai.md) |

Căn cứ giá: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md).

## 3. Bảng P0 (14)

| Nhóm | Bảng |
|---|---|
| Giá | `tblFareRule`, `tblTicketProduct`, `tblTicketPrice` |
| Ví | `tblTransitAccount`, `tblAccountBalance`, `tblFareMedium`, `tblLedgerEntry` |
| Bán vé | `tblTicketOrder`, `tblTicketOrderLine`, `tblPassengerTicket`, `tblPayment`, `tblPhysicalCardRequest` |
| Nền | `tblIdempotencyKey` |
| AI | `tblTicketRecommendation` |

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `FareQuote`, `FareWeightRate` | Tuấn Anh, Kiên |
| `Wallet`, `FareMedium`, `TicketLifecycle` | Tuấn Anh |
| `SalesQuery` | Kiên |

| Dùng | Của ai |
|---|---|
| `Entitlement` (giá ưu tiên) | Tuấn Anh |
| `RideQuery` (gợi ý vé) | Tuấn Anh |
| `AuthZ` | Kiên |

## 5. Phần khó của module

- Sổ cái chỉ ghi thêm. Số dư sau một cụm giữ và hoàn phải khớp tổng sổ (UP-WAL-08, [srs-05](srs-05-vi.md) §3.2).
- Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần (UP-SALE-05).
- Giá chốt lúc đặt. Đổi bảng giá sau không đổi đơn cũ (UP-SALE-02, UP-FARE-06).
- Một tài khoản chỉ một thẻ đang dùng. QR thẻ ảo đổi mỗi 30 giây (UP-WAL-02).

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

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration bảng của mình. Seed ba vé đa phương thức. Hàm giá và ba số 8.595 / 18.625 / 4.000 |
| 16–22/10 | API ví và sổ cái. Đơn vé, thanh toán, khóa chống gửi trùng. Hồ sơ thẻ cứng |
| 23–29/10 | QR 30 giây. Kích hoạt vé ở lần quẹt đầu. `SalesQuery` cho Kiên |
| 30/10–06/11 | Màn hình mua vé, thẻ của tôi. Gợi ý vé |
| 07–13/11 | Chạy hết đường demo cùng nhóm. Docker Compose. Viết `03-bao.md` |
| 14–20/11 | Chạy lại bài kiểm tra. Chỉ sửa lỗi chặn demo |

## 9. Câu hỏi còn mở

| Mã | Câu hỏi | Trả lời |
|---|---|---|
| Q2 | Vé dài hạn phân bổ khi hết hạn hay theo tháng | |
| Q7 | Vé bổ sung khi đi quá chặng | |
| Q11 | Demo có vé lượt tại quầy và trả theo lượt bằng ví không | |

## 10. Ngoài phạm vi

Ma trận ga, mô phỏng đổi giá ΔG, ca bán riêng, lịch sử gắn thẻ, EMV, mua hộ trẻ em.
