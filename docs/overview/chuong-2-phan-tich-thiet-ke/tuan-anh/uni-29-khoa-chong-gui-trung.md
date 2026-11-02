Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-29
Nguồn tham chiếu: `.vibe/UNI-29/SPECS.md`, `.vibe/UNI-29/PLAN.md`, `docs/database/11-system-audit.md` §4.3, `docs/database/05-account-wallet.md`, `docs/specs/shared/srs-11-nen-tang.md`

# Chương 2 — Phân tích và thiết kế khóa chống gửi trùng

## 2.1. Yêu cầu chức năng

- Lưu khóa cho lệnh tạo đơn (`TICKET_ORDER`) và thanh toán (`PAYMENT`) (UP-PLT-01).
- Cùng khóa, cùng nội dung: trả kết quả lần đầu, không chạy lại (UP-SALE-05).
- Cùng khóa, khác nội dung, hoặc lần đầu còn đang chạy: lỗi 409.
- Lần đầu lỗi thì khóa không còn, gửi lại cùng khóa chạy lại từ đầu.
- Khóa hết hạn sau 7 ngày.

## 2.2. Giao diện

`IdempotencyService.execute` là hàm Java dùng chung cho tạo đơn và thanh toán, không có endpoint HTTP. Người gọi đưa vào: loại lệnh, người dùng đang đăng nhập (rỗng nếu là hệ thống), khóa của khách, dấu vân tay của lệnh, và phần việc cần chạy. Hàm trả về kết quả kèm cờ `replayed` cho biết đó là bản lặp. Hai lệnh thật (đơn vé, thanh toán vé) chưa có; chúng sẽ gọi hàm này ở task bán vé.

## 2.3. Khóa lưu và dấu vân tay

Khóa lưu trong bảng là `<LOẠI>:<mã người dùng hoặc SYSTEM>:<khóa của khách>`. Có mã người dùng trong khóa nên hai người dùng cùng một mã không đụng nhau và không lấy được kết quả của nhau. Khóa của khách tối đa 70 ký tự để khóa lưu không vượt cột 120 ký tự (tính ra 12 + 1 + 36 + 1 + 70 = 120 cho loại dài nhất).

Dấu vân tay là chuỗi nối các trường nghiệp vụ của lệnh theo thứ tự cố định, ví dụ tài khoản và số tiền. Hệ thống chỉ lưu SHA-256 của chuỗi này (64 ký tự hex). Hai lệnh cùng khóa mà khác dấu vân tay thì bị từ chối.

## 2.4. Thứ tự trong một lần gọi

| Bước | Việc |
|---|---|
| 1 | Ghép khóa lưu; khóa của khách rỗng hoặc quá 70 ký tự thì `IDEMPOTENCY_KEY_INVALID` (400) |
| 2 | Xin khóa tư vấn của PostgreSQL gắn với transaction; không xin được nghĩa là lần đầu đang chạy, trả `IDEMPOTENCY_CONFLICT` (409) ngay |
| 3 | Tìm dòng của khóa. Còn hạn và khác dấu vân tay: 409. Còn hạn và đã `COMPLETED`: trả kết quả đã lưu. Quá 7 ngày: coi như không có |
| 4 | Ghi dòng `IN_PROGRESS`, chạy phần việc, ghi `COMPLETED` cùng mã phản hồi và nội dung phản hồi |

Cả bốn bước nằm trong cùng transaction với phần việc của người gọi. Phần việc lỗi thì cả transaction hoàn tác, dòng khóa biến mất cùng các thay đổi khác, nên gửi lại cùng khóa được chạy lại. Nhờ vậy không bao giờ có dòng kẹt `IN_PROGRESS`.

## 2.5. Vì sao dùng khóa tư vấn

Bảng đã có khóa chính trên cột khóa. Nếu chỉ dựa vào khóa chính, lần gửi thứ hai phải chờ lần đầu xong mới biết kết quả. Nhóm muốn lần hai nhận 409 ngay, trong khi vẫn giữ khóa và phần việc cùng một transaction. Khóa tư vấn cho phép thử mà không chờ.

## 2.6. Quyết định thiết kế

Dòng quá hạn được xóa rồi thêm dòng mới trong lúc giữ khóa tư vấn. Không có tiến trình dọn dòng quá hạn trong đợt này (đã thiết kế, chưa xây dựng). Trạng thái `FAILED` của bảng không được ghi, vì lỗi hoàn tác cả dòng khóa. Chi tiết ở `PLAN.md` mục 3.

## 2.7. Điểm cần xác nhận

- Nhóm xem lại cách dùng khóa tư vấn (D1 trong `PLAN.md`) khi duyệt.
- Hai chỗ chống trùng của ví (nạp ví qua `providerTxnId`, giữ cước theo chuyến đi) chưa chuyển sang bảng này; việc đó thuộc task bán vé.
