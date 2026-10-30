Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-30
Nguồn tham chiếu: `.vibe/UNI-30/SPECS.md`, `.vibe/UNI-30/PLAN.md`, `docs/database/06-ticket-sales.md`, `docs/database/05-account-wallet.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`

# Chương 2 — Phân tích và thiết kế đơn vé, thanh toán, phát hành vé

## 2.1. Yêu cầu chức năng

- Tạo đơn nhiều dòng, mỗi dòng chốt giá theo bảng giá và nhóm đối tượng của người mua (UP-SALE-01, 02, 03).
- Thanh toán đơn bằng ví; chỉ hỗ trợ phương thức `WALLET` trong đợt này.
- Sau khi trừ tiền, đơn chuyển `PAID` rồi `ISSUED`; dòng số lượng N phát N vé.
- Gửi lại cùng khóa chống gửi trùng trả kết quả lần đầu (UP-SALE-05).
- Giới hạn của đợt này: mỗi dòng một vé, tối đa ba dòng mỗi đơn, mỗi sản phẩm một dòng.

## 2.2. Giao diện

| Lệnh | Đường dẫn | Quyền | Thành công |
|---|---|---|---|
| Tạo đơn | `POST /ticket-orders` | `TICKET:PURCHASE` | 201 |
| Thanh toán đơn | `POST /ticket-orders/{id}/payments` | `TICKET:PURCHASE` | 200 |

Cả hai nhận header `Idempotency-Key` (tối đa 70 ký tự). Thiếu hoặc rỗng thì 400. Đường dẫn đầy đủ có tiền tố từ `API_BASE_PATH`.

## 2.3. Dữ liệu

Dùng ba bảng đã có ở V08: `tblTicketOrder`, `tblTicketOrderLine`, `tblPassengerTicket`, cùng `tblPayment`. Migration V19 chỉ thêm hai sequence cho số thứ tự đơn và số thứ tự vé. Không đổi hay bỏ bảng, cột nào.

Mã đơn có dạng `TO-YYYYMM-######`, mã vé có dạng `TK-YYYYMM-#######`. Khi số thứ tự dài hơn độ rộng thì mã dài ra, không cắt.

## 2.4. Thứ tự khi tạo đơn

| Bước | Việc |
|---|---|
| 1 | Kiểm tài khoản đi lại tồn tại, thuộc người gọi và đang `ACTIVE` |
| 2 | Bọc phần còn lại trong `IdempotencyService.execute` |
| 3 | Với mỗi dòng: tìm sản phẩm, kiểm là vé thời gian bán được, lấy giá từ `TicketPriceService` (UNI-25) |
| 4 | Tính tiền dòng và tổng bằng phép nhân, cộng chính xác; tràn số thì báo lỗi, không làm tròn |
| 5 | Ghi đơn `AWAITING_PAYMENT` và các dòng với giá đã chốt |

## 2.5. Thứ tự khi thanh toán

| Bước | Việc |
|---|---|
| 1 | Tìm đơn (không có thì 404), kiểm người gọi là chủ tài khoản mua (403), kiểm phương thức |
| 2 | Khóa dòng đơn; đơn không còn chờ thanh toán thì 409 |
| 3 | Ghi dòng thanh toán thành công, rồi dòng sổ `TICKET_PURCHASE` `DR` gắn mã đơn. Thiếu số dư thì cả giao dịch hoàn tác |
| 4 | Đơn thành `PAID`, phát vé, đơn thành `ISSUED` |

Thanh toán dùng tổng tiền đã lưu trên đơn, không tính lại theo giá hiện hành. Đó là điều làm cho việc đổi bảng giá không ảnh hưởng đơn cũ.

## 2.6. Quyết định thiết kế

- Đơn được tạo thẳng ở `AWAITING_PAYMENT`, bỏ qua `DRAFT` vì chưa có bước giỏ hàng.
- Dòng sổ gắn mã đơn thay vì mã thanh toán, theo [05-account-wallet.md](../../../database/05-account-wallet.md); mã thanh toán được ghi lại trên dòng thanh toán qua `LedgerEntryId`.
- Hai khóa khác nhau thanh toán cùng một đơn được tuần tự hóa bằng khóa dòng đơn: chỉ một lệnh thành công.
- Vé dùng UUID ngẫu nhiên phiên bản 4, sinh trước khi ghi cơ sở dữ liệu.
- Cột `IdempotencyKey` của đơn lưu SHA-256 của khóa đã ghép, vì cột có giới hạn 80 ký tự.

## 2.7. Điểm cần xác nhận

- Hành khách ưu tiên hiện được xác định qua một hàm giả trong test, vì module Đo chưa nối. Mã quyền lợi của dòng đơn để trống đến khi module Đo cung cấp hàm trả mã.
- Chưa có API đọc lại, liệt kê hoặc hủy đơn, và chưa có luồng hoàn tiền (đã thiết kế, chưa xây dựng). Lỗi cột `Direction char(2)` không chứa được `OUT` cần xử lý trước khi làm hoàn tiền.
