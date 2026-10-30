Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-30
Nguồn tham chiếu: `.vibe/UNI-30/SPECS.md` §6, `.vibe/UNI-30/PLAN.md`, `.vibe/UNI-30/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm đơn vé, thanh toán, phát hành vé

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Task này chỉ có backend.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `TicketOrderController` nhận yêu cầu, `TicketOrderServiceImpl` giữ luồng và giao dịch. Quy tắc thuần nằm ở `service.calculator`: `TicketOrderCalculator` (tiền dòng, tổng đơn, dấu vân tay, trạng thái phân bổ ban đầu) và `TicketNumbers` (mã đơn, mã vé).

### 3.1.3. PostgreSQL
PostgreSQL 16. Migration V19 thêm hai sequence `seqTicketOrderNo` và `seqTicketNo`.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm bốn enum, ba entity mới (`TicketOrder`, `TicketOrderLine`, `PassengerTicket`), bốn repository, tám DTO, bốn mã lỗi mới (`TICKET_ORDER_NOT_FOUND`, `TICKET_ORDER_NOT_PAYABLE`, `PAYMENT_METHOD_NOT_SUPPORTED`, `TICKET_PRODUCT_NOT_SELLABLE`). Ba entity có sẵn (`TicketProduct`, `TicketPrice`, `Payment`) được thêm ánh xạ cột.

### 3.2.2. Các API
Hai endpoint `POST /ticket-orders` và `POST /ticket-orders/{id}/payments`, nhóm `1-thu`. Tài liệu ở `docs/api/thu.md` và `docs/api/openapi.json`, `check=ok`.

### 3.2.3. Cơ sở dữ liệu và kết nối
Tạo đơn và thanh toán mỗi lệnh chạy trong một giao dịch cùng khóa chống gửi trùng. Thanh toán khóa dòng đơn để hai khóa khác nhau không cùng thành công.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker, database `unipass_wallet_test`. Module Đo chưa nối nên test dùng một hàm giả xác nhận hành khách ưu tiên. Lệnh chạy: `scripts/unipass.sh test`. Cả bộ: 417 test, 0 lỗi (371 test cũ và 46 test mới).

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Tạo đơn | T1, T2 | Ưu tiên 250.000, phổ thông 500.000, đơn chờ thanh toán, chưa có thanh toán, vé hay dòng sổ | Đạt |
| Ca chốt | T3 | Ưu tiên có ví 600.000 mua vé tháng: trừ đúng 250.000, số dư 350.000, đơn `ISSUED`, một vé chưa có hạn | Đạt |
| Đổi bảng giá | T4 | Giá đổi sang 600.000 sau khi đặt: đơn cũ vẫn 500.000, đơn mới 600.000 | Đạt |
| Nhiều dòng, nhiều vé | T5, T6 | Hai dòng 50.000 và 200.000 cho tổng 250.000; dòng số lượng 3 phát 3 vé khác nhau | Đạt |
| Giới hạn | T7 | Số lượng 2, bốn dòng, trùng sản phẩm, không dòng, số lượng 0: 400 | Đạt |
| Chống gửi trùng | T8, T9, T16 | Gửi lại cùng khóa trả bản lặp; khác nội dung 409; thiếu hoặc quá dài 400 | Đạt |
| Trạng thái | T10, T11 | Đơn đã xong thanh toán lại 409; thiếu số dư 422 rồi nạp tiền và thanh toán lại cùng khóa thành công | Đạt |
| Quyền | T12, T13 | 403, 404, 401, tài khoản bị khóa 422 | Đạt |
| Phương thức, sản phẩm | T14, T15 | Cổng thanh toán 400; sản phẩm không có 404 | Đạt |
| Đồng thời | T17, T18 | Bốn luồng tạo đơn cho mã đôi một khác nhau; bốn luồng thanh toán cùng một đơn chỉ một luồng thành công | Đạt |
| Kiểm tĩnh | T19 | V19 chỉ có `create sequence`; controller không chứa `/api/v1` và không gọi repository; không dùng `double` hay `float` | Đạt |

**Hàng kiểm thử đơn vị (21 test cho U1 đến U7):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1, U2 | Tiền dòng 150.000 và 250.000, tràn số báo lỗi; tổng đơn có và không giảm giá | Đạt |
| U3, U4 | Mã đơn và mã vé đủ độ rộng, dài ra khi vượt, không cắt | Đạt |
| U5 | Trạng thái phân bổ ban đầu theo cách phân bổ | Đạt |
| U6 | Giới hạn yêu cầu: một vé mỗi dòng, một đến ba dòng, không trùng sản phẩm | Đạt |
| U7 | Dấu vân tay không phụ thuộc thứ tự dòng | Đạt |

Test cũ `SchemaMigrationTest` được đổi phiên bản mong đợi từ 18 sang 19 vì V19 thêm vào.

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`; các quyết định thiết kế D3, D4, D6, D7 chờ người dùng xác nhận.
