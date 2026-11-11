Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-13
Nguồn tham chiếu: `.vibe/UNI-13/SPECS.md`, `docs/specs/kien/srs-01-dang-nhap.md` v0.5, `docs/database/01-iam-rbac.md`, `docs/database/can-cu-qd-3680.md`

# Chương 1 — Đăng nhập và phân quyền

Phần này nói vì sao UniPass cần một chức năng đăng nhập riêng cho nhân viên và hành khách, căn cứ nào quy định cách làm, và công nghệ được chọn.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND Hà Nội về hệ thống thu soát vé tự động, Điều 12, yêu cầu ([can-cu-qd-3680.md](../../../database/can-cu-qd-3680.md)):
- phân quyền theo vai trò (Điều 12.4);
- quản lý chặt tài khoản đặc quyền (Điều 12.8.a);
- xác thực đa nhân tố (Điều 12.8.d);
- khóa tài khoản khi đăng nhập sai nhiều lần (Điều 12.8.đ);
- giới hạn số kết nối đồng thời (Điều 12.8.e).

Trung tâm Quản lý và Điều hành giao thông thành phố tổ chức thanh toán bù trừ với các đơn vị vận hành (Điều 19.1). Vì vậy nhân viên của năm tổ chức cùng dùng hệ thống: Trung tâm, Sở Giao thông Vận tải, Sở Tài chính, Transerco, Hanoi Metro.

### 1.1.2. Tham khảo quốc tế

Hướng dẫn NIST SP 800-63B-4 về mật khẩu được đọc làm tham khảo. UniPass chọn chính sách khác có chủ ý: tối thiểu 8 ký tự, đủ chữ hoa, chữ thường, chữ số và ký tự đặc biệt (srs-01 UP-IAM-28, Q45).

## 1.2. Mô tả bài toán

Hệ thống có hai nhóm người đăng nhập:
- **Nhân viên** của năm tổ chức. Tài khoản do triển khai tạo sẵn, hoặc do quản trị viên tạo. Mỗi lần đăng nhập phải nhập mật khẩu rồi nhập mã OTP gửi qua email.
- **Hành khách** tự đăng ký bằng email, mật khẩu và họ tên, xác minh email bằng mã OTP. Sau đó đăng nhập chỉ bằng email và mật khẩu.

Hai nhóm dùng chung một màn hình và một API đăng nhập. Hệ thống tìm tài khoản theo email rồi đi theo loại tài khoản. Vì thế một email chỉ thuộc một tài khoản trên toàn hệ thống (srs-01 UP-IAM-26).

Phiên đăng nhập lưu ở máy chủ, trình duyệt chỉ giữ mã phiên trong cookie (UP-IAM-14). Nhờ vậy đăng xuất có hiệu lực ngay, và mỗi nhân viên chỉ giữ một phiên. Phiên nhân viên hết hạn sau 30 phút không thao tác và tối đa 8 giờ. Phiên hành khách sống 30 ngày (UP-IAM-23, UP-IAM-24).

Đăng nhập là nền của phân quyền: mỗi request biết người gọi giữ vai trò nào còn hiệu lực, có quyền nào, thuộc tổ chức nào (UP-IAM-04, 05, 09). Các module khác, trong đó có duyệt bù trừ hai cấp, dựa vào thông tin này.

## 1.3. Tính cấp thiết

- Tiền bù trừ giữa các nhà vận hành chỉ được người đúng vai trò, đúng tổ chức lập và duyệt. Thiếu phân quyền thì không giữ được quy tắc người lập không tự duyệt.
- OTP mỗi lần đăng nhập của nhân viên đáp ứng yêu cầu xác thực đa nhân tố của QĐ 3680 Điều 12.8.d. Riêng khi trình diễn, biến `AUTH_STAFF_LOGIN_OTP_ENABLED=false` (UNI-76) bỏ bước OTP cho nhân viên để buổi demo không phải chờ thư. Đây là chế độ lệch khỏi điều khoản đó, nên mặc định là `true` và server cảnh báo mỗi lần khởi động ở chế độ `false`.
- Khóa 15 phút sau 5 lần sai, một phiên cho mỗi nhân viên, đăng xuất thu hồi ngay là các biện pháp Điều 12.8 nêu.

## 1.4. Công nghệ

### 1.4.1. Server

- **Spring Boot 3.4.13**, Java 21, kiến trúc phân tầng Controller → Service → Repository → Entity.
- **Spring Security 6.4** với **phiên lưu ở máy chủ** bằng **Spring Session JDBC 3.4.7** (bảng `tblUserSession`, `tblUserSession_ATTRIBUTES`). Không dùng JWT cho người dùng (UNI-11 Q40, Q60).
- Mật khẩu và mã OTP băm bằng **BCrypt** (`BCryptPasswordEncoder`).
- Mail OTP gửi qua **JavaMailSender** (`spring-boot-starter-mail`). Môi trường phát triển dùng **Mailpit** v1.31.4 chạy trong Docker để giữ lại mọi mail.
- Chống CSRF bằng cookie `XSRF-TOKEN` và header `X-XSRF-TOKEN`.

### 1.4.2. Giao diện website

Spec không nêu phần này. UNI-13 chỉ làm backend.

### 1.4.3. Cơ sở dữ liệu

PostgreSQL 16, lược đồ quản lý bằng Flyway. UNI-13 thêm ba migration:
- V15: bảng `tblMfaFactor` giữ mã OTP đang chờ.
- V16: hai bảng phiên của Spring Session.
- V17: tài khoản `SYSTEM`, 11 vai trò, 17 quyền, năm tổ chức.

Kết đoạn: chức năng đăng nhập của UniPass bám QĐ 3680 Điều 12, dùng phiên máy chủ của Spring Session JDBC, và phục vụ chung cho nhân viên năm tổ chức lẫn hành khách qua một API đăng nhập.
