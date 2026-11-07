# SRS: Bán vé và đăng ký thẻ cứng

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-06` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Tuấn Anh, [module Thu](00-module-thu.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [06-ticket-sales.md](../../database/06-ticket-sales.md), `tblIdempotencyKey` trong [11-system-audit.md](../../database/11-system-audit.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói đặt vé, thu tiền, phát hành vé, và nhận hồ sơ xin thẻ cứng khi người không dùng app.

### 1.2 Phạm vi

Đơn hàng, dòng đơn, vé đã phát, thanh toán, hồ sơ thẻ vật lý, và khóa chống gửi trùng lệnh tạo đơn hoặc thanh toán.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Hành khách trên web hoặc app | Mua vé, xin thẻ, trả tiền |
| Nhân viên quầy | Bán vé lượt không cần hồ sơ. Cấp thẻ tại 1 Kim Mã |
| Phần bù trừ của Kiên | Đọc vé thời gian và tiền mặt thu hộ |

### 1.4 Giới hạn

Không code ca bán riêng. Tiền mặt demo ghi tổ chức thu trên dòng thanh toán.

### 1.5 Định nghĩa

Giá chốt lúc đặt là số tiền ghi trên dòng đơn tại thời điểm đặt. Đổi bảng giá sau không đổi đơn đó. Thẻ cứng là thẻ chip đăng ký bằng căn cước, điện thoại, và ba ảnh.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [06-ticket-sales.md](../../database/06-ticket-sales.md) | Quy tắc mục 6 và thẻ vật lý |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Vé tháng ưu tiên 50%, giao thẻ 3–5 ngày |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-SALE-01 | Hệ thống phải lưu đơn, dòng đơn, vé đã phát, thanh toán, và hồ sơ thẻ vật lý. | P0 | 06, P0 | Xem xét migration |
| UP-SALE-02 | Giá trên dòng đơn phải chốt lúc đặt, theo sản phẩm, đối tượng, và ngày hiệu lực. | P0 | 06 §6.1 | Test |
| UP-SALE-03 | Khách có ưu tiên đã duyệt, và sản phẩm cho phép, phải được giá `PRIORITY`. Vé tháng ưu tiên demo bằng 50% giá thường của chính sản phẩm đó. | P0 | 06 §6.1, 00 §4 | Test |
| UP-SALE-04 | Vé lượt tại quầy không bắt buộc tài khoản người mua. Hệ thống phát thẻ giấy `PAPER_QR_TICKET`. | P0 | 06 §6.2 | Test |
| UP-SALE-05 | Gửi lại cùng khóa idempotency của lệnh tạo đơn hoặc thanh toán không được tạo thêm đơn và không trừ tiền lần nữa. | P0 | 06 §6.5 | Test |
| UP-SALE-06 | Hồ sơ thẻ web phải nhận căn cước, điện thoại, ba ảnh, đối tượng, địa chỉ, và đơn vé kèm theo. Trạng thái đi từ nộp đến kích hoạt. | P0 | 06 §4.6 | Chứng minh |
| UP-SALE-07 | Nhận thẻ tại quầy 1 Kim Mã không bắt buộc địa chỉ giao. Giao tận nơi thì bắt buộc địa chỉ. | P0 | 06 §4.6 | Test |
| UP-SALE-08 | Tiền mặt thu hộ ghi tổ chức đã thu, để phần bù trừ trừ vào số phải trả tổ chức đó. | P0 | 06 §6.7 | Test |
| UP-SALE-09 | Vé tháng chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu. Hết hạn thì `EXPIRED`. | P0 | 06 §4.4 | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblTicketOrder`, `tblTicketOrderLine`, `tblPassengerTicket`, `tblPayment`, `tblPhysicalCardRequest` | Ghi | Có |
| `tblIdempotencyKey` | Ghi | Có |
| Ca bán | — | Giấy |

### 3.2 Thuộc tính chất lượng

Một dòng đơn số lượng N phát hành N vé. Hoàn tiền là thanh toán mới, không sửa dòng đã thu.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-SALE-03 | Mua vé tháng khi ưu tiên còn hiệu lực | Giá bằng một nửa giá thường của sản phẩm |
| UP-SALE-05 | Gọi thanh toán hai lần cùng khóa | Một lần trừ tiền |
| UP-SALE-09 | Quẹt lần đầu với vé `ISSUED` | Vé thành `ACTIVE` |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q2 | Vé dài hạn phân bổ khi hết hạn hay theo từng tháng | Cửa sổ trên vé | |
| Q7 | Tiền vé bổ sung khi đi quá chặng | Mặc định trong database là chênh cước. Chưa được người duyệt xác nhận lại | |
| Q11 | Demo có bán vé lượt tại quầy và trả theo lượt bằng ví không. `00 §3` ghi không bán vé lượt. UP-SALE-04 và UP-SALE-08 lại cần | Không bán thì UP-SALE-04 và tiền mặt thu hộ (UP-SALE-08) không có dữ liệu demo. Sao kê không có dòng `CASH_OFFSET` | |

Mua hộ trẻ em cần bảng người giám hộ. Bảng đó để trên giấy, nên mua hộ trẻ chưa code.

### 5.2 Ngoài phạm vi

Ca thu ngân.

~~Ngưỡng hoàn tiền cần hai người duyệt, vì MFA chưa code.~~ **Đổi quyết định (UNI-75 Q1, 05/11/2026):** hành khách tự hủy vé `ISSUED` của mình (`POST /passenger-tickets/{id}/cancel`) được hoàn 100% `PricePaidVnd` ngay lập tức, không qua duyệt, không cần MFA — đơn giản hơn dòng cũ ở trên để kịp 20/11. Lý do và các lựa chọn đã cân nhắc: `docs/database/06-ticket-sales.md` §7 "Nhật ký thay đổi thiết kế"; chi tiết điều kiện được hủy: `.vibe/UNI-75/SPECS.md` Q1-Q4.
