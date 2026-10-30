Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-30
Nguồn tham chiếu: `.vibe/UNI-30/SPECS.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-01, 02, 03, 05, `docs/database/06-ticket-sales.md`, `docs/specs/architecture/02-cong-nghe-va-demo.md` §3

# Chương 1 — Đơn vé, thanh toán và phát hành vé

Phần này nói hành khách mua vé thời gian như thế nào, vì sao cần có đơn và dòng đơn, và hệ thống phải bảo đảm điều gì khi trừ tiền và phát vé.

## 1.1. Khảo sát

### 1.1.1. Bài toán mua vé

Hành khách chọn vé ngày, vé tuần hoặc vé tháng rồi trả tiền từ ví. Giá vé thay đổi theo thời gian và theo đối tượng: vé tháng là 500.000 đồng cho hành khách phổ thông và 250.000 đồng cho đối tượng ưu tiên ([02-cong-nghe-va-demo.md](../../../specs/architecture/02-cong-nghe-va-demo.md) §3). Nếu hệ thống chỉ trừ tiền mà không lưu lại giá đã áp dụng, khi bảng giá đổi thì không còn chứng cứ hành khách đã mua với giá nào.

### 1.1.2. Yêu cầu

| Mã | Nội dung |
|---|---|
| UP-SALE-01 | Lưu đơn, dòng đơn, vé và thanh toán |
| UP-SALE-02 | Giá của dòng đơn được chốt lúc đặt; đổi bảng giá sau đó không làm đổi đơn cũ |
| UP-SALE-03 | Giá ưu tiên bằng 50% giá thường |
| UP-SALE-05 | Gửi lại cùng khóa không tạo thêm đơn và không trừ tiền lần hai |

Ca kiểm tra đã chốt: hành khách ưu tiên mua vé tháng phải trả đúng 250.000 đồng, và việc đổi bảng giá sau đó không làm đổi đơn đã đặt.

## 1.2. Các khái niệm

Đơn gồm một hoặc nhiều dòng. Mỗi dòng ghi sản phẩm, số lượng, đơn giá và nhóm giá đã áp dụng. Thanh toán là một dòng riêng, gắn với đơn. Vé được phát sau khi thanh toán xong, mỗi vé là một dòng riêng thuộc đúng dòng đơn đã sinh ra nó ([06-ticket-sales.md](../../../database/06-ticket-sales.md) §3, §4).

Đơn đi qua ba trạng thái: chờ thanh toán (`AWAITING_PAYMENT`), đã thanh toán (`PAID`), đã phát vé (`ISSUED`). Vé thời gian được phát ở trạng thái `ISSUED` nhưng chưa có ngày hiệu lực; hạn dùng chỉ bắt đầu khi hành khách quẹt lần đầu.

## 1.3. Những tình huống phải xử lý

| Tình huống | Hệ thống làm gì |
|---|---|
| Tạo đơn | Chốt giá theo bảng giá lúc đó, lưu đơn ở trạng thái chờ thanh toán, chưa trừ tiền |
| Thanh toán đủ số dư | Trừ ví đúng tổng đơn, đơn thành `PAID` rồi `ISSUED`, phát một vé cho mỗi đơn vị số lượng |
| Thanh toán thiếu số dư | Từ chối 422, không để lại dòng thanh toán, vé hay dòng sổ nào |
| Gửi lại cùng khóa | Trả kết quả lần đầu, không tạo thêm đơn, không trừ thêm |
| Thanh toán đơn đã xong bằng khóa khác | Từ chối 409 |
| Đổi bảng giá sau khi đặt | Đơn cũ vẫn trả giá cũ; đơn mới theo giá mới |
| Người khác thanh toán đơn của mình | Từ chối 403 |

## 1.4. Công nghệ

Spring Boot 3.4 và PostgreSQL 16 như các task trước. Số tiền là số nguyên đồng. Mã đơn và mã vé lấy từ hai sequence của PostgreSQL. Mã định danh của vé sinh trong ứng dụng trước khi ghi vào cơ sở dữ liệu. Khóa chống gửi trùng dùng lại phần của UNI-29. Không thêm thư viện.
