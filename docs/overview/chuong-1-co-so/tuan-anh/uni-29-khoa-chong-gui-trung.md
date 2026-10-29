Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-29
Nguồn tham chiếu: `.vibe/UNI-29/SPECS.md`, `docs/specs/shared/srs-11-nen-tang.md` UP-PLT-01, `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-05, `docs/database/11-system-audit.md` §4.3, `docs/database/06-ticket-sales.md`

# Chương 1 — Khóa chống gửi trùng

Phần này nói vì sao lệnh tạo đơn và lệnh thanh toán cần một khóa chống gửi trùng, và khóa đó giải quyết việc gì.

## 1.1. Khảo sát

### 1.1.1. Vì sao có thể bị trừ tiền hai lần

Ứng dụng của hành khách gửi lệnh thanh toán lên máy chủ. Mạng điện thoại có thể chậm hoặc ngắt giữa chừng, nên ứng dụng không biết lệnh đã được xử lý hay chưa và gửi lại. Người dùng cũng có thể bấm nút hai lần. Nếu máy chủ coi mỗi lần gửi là một lệnh mới thì ví bị trừ tiền hai lần, hoặc một khách có hai đơn vé giống nhau ([11-system-audit.md](../../../database/11-system-audit.md) §4.3).

### 1.1.2. Yêu cầu

| Mã | Nội dung |
|---|---|
| UP-PLT-01 | Hệ thống phải lưu khóa idempotency cho lệnh tạo đơn và thanh toán |
| UP-SALE-05 | Gửi lại cùng khóa của lệnh tạo đơn hoặc thanh toán không được tạo thêm đơn và không trừ tiền lần nữa |

Ca kiểm tra đã chốt: gọi thanh toán hai lần cùng khóa thì chỉ trừ tiền một lần.

## 1.2. Khóa chống gửi trùng là gì

Khóa là một mã do ứng dụng khách tự sinh và gửi kèm lệnh. Cùng mã thì máy chủ hiểu là cùng một lệnh. Lần đầu máy chủ xử lý và lưu kết quả cùng mã đó. Lần sau gặp lại mã, máy chủ trả đúng kết quả đã lưu, không xử lý lại.

## 1.3. Những tình huống phải xử lý

| Tình huống | Hệ thống làm gì |
|---|---|
| Gửi lại cùng khóa, cùng nội dung, lần đầu đã xong | Trả lại kết quả lần đầu, không trừ tiền lần nữa |
| Cùng khóa nhưng nội dung khác (ví dụ số tiền khác) | Từ chối 409; không đổi gì |
| Lần đầu còn đang chạy thì lần hai đến | Từ chối 409 ngay, không chờ |
| Lần đầu lỗi (ví dụ thiếu số dư) | Không lưu gì; sau khi khách nạp tiền, gửi lại cùng khóa thì xử lý bình thường |
| Hai người dùng gửi cùng mã | Hai lệnh độc lập, không lộ kết quả cho nhau |
| Khóa quá 7 ngày | Coi như chưa có |

## 1.4. Công nghệ

PostgreSQL 16 giữ bảng `tblIdempotencyKey` (có sẵn từ migration V12). Việc chặn hai lần gửi đồng thời dùng khóa tư vấn (advisory lock) của PostgreSQL. SHA-256 của JDK dùng để tạo dấu vân tay của lệnh. Không thêm thư viện.
