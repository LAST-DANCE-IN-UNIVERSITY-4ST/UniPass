Chức năng đăng nhập dùng chung một endpoint cho hành khách và nhân viên. Hệ thống tìm tài khoản theo email rồi đi tiếp theo loại tài khoản: hành khách đúng mật khẩu có phiên ngay, nhân viên phải nhập thêm mã OTP gửi qua email. Tác nhân Người dùng trong biểu đồ là hành khách hoặc nhân viên, kế thừa từ biểu đồ tổng quan. Dịch vụ email là tác nhân hệ thống, chỉ tham gia khi hệ thống gửi mã OTP.

Use case Đăng nhập luôn gọi use case Nhập email và mật khẩu, là màn hình đăng nhập mà người dùng thao tác. Ba use case mở rộng là Khóa tài khoản tạm thời, Đổi mật khẩu bắt buộc và Xác thực OTP nhân viên. Mỗi use case mở rộng chỉ chạy khi điều kiện của nó xảy ra, và Đăng nhập vẫn đủ nghĩa khi chúng không xảy ra: hành khách không đi qua bước OTP. Use case Xác thực OTP nhân viên luôn gọi use case Gửi mã OTP. Sai email hoặc mật khẩu, OTP sai hoặc hết hạn là các luồng từ chối, được ghi trong luồng ngoại lệ của bảng kịch bản.

![Hình 2.2. Biểu đồ use case chi tiết chức năng đăng nhập](../../specs/kien/uc/img/uc-01-dang-nhap.png)

Hình 2.2. Biểu đồ use case chi tiết chức năng đăng nhập

Bảng 2.6. Kịch bản use case đăng nhập

| Tên use case | Đăng nhập |
|---|---|
| Mô tả | Cho phép hành khách và nhân viên vào hệ thống bằng email và mật khẩu. Nhân viên xác thực thêm bằng mã OTP gửi qua email. |
| Tác nhân | Người dùng (hành khách hoặc nhân viên). Tác nhân hệ thống: Dịch vụ email. |
| Tiền điều kiện | - Tài khoản đã có: hành khách đã đăng ký và xác minh OTP, nhân viên do admin tạo hoặc seed lúc triển khai.<br>- Tài khoản không đang bị khóa. |
| Hậu điều kiện | Nhân viên hoặc hành khách đăng nhập thành công vào hệ thống |
| Luồng sự kiện chính | 1. Người dùng nhập email, mật khẩu (use case Nhập email và mật khẩu) rồi bấm Đăng nhập.<br>2. Hệ thống kiểm tra email, mật khẩu và tài khoản không bị khóa, tạo phiên đăng nhập rồi chuyển người dùng tới trang của mình. |
| Luồng ngoại lệ | 2.1. Email không có trong hệ thống, mật khẩu sai hoặc tài khoản thuộc loại dịch vụ.<br>2.2. Hệ thống từ chối bằng cùng một phản hồi cho mọi trường hợp. Mỗi lần mật khẩu sai được tính vào bộ đếm đăng nhập sai.<br>2.3. Sai 5 lần liên tiếp (use case Khóa tài khoản tạm thời).<br>2.4. Hệ thống khóa tài khoản 15 phút và từ chối cả mật khẩu lẫn OTP đúng trong thời gian khóa.<br>2.5. Hết 15 phút tài khoản tự mở, hoặc người dùng đặt lại mật khẩu bằng OTP.<br>2.6. Tài khoản là nhân viên (use case Xác thực OTP nhân viên).<br>2.7. Hệ thống chưa tạo phiên, sinh mã OTP 6 chữ số, nhờ Dịch vụ email gửi về email của nhân viên (use case Gửi mã OTP) và mở ô nhập mã.<br>2.8. Nhân viên nhập mã OTP.<br>2.9. Hệ thống kiểm tra mã trong hạn 3 phút, tạo phiên rồi chuyển nhân viên tới trang của mình.<br>2.10. Mã OTP sai.<br>2.11. Hệ thống từ chối và tính một lần sai. Sai 5 lần thì hủy mã và khóa tài khoản 15 phút.<br>2.12. Mã OTP quá 3 phút.<br>2.13. Hệ thống từ chối. Nhân viên bấm Gửi lại mã, hai lần gửi cách nhau ít nhất 60 giây, tối đa 5 lần trong 15 phút.<br>2.14. Tài khoản có cờ đổi mật khẩu bắt buộc (use case Đổi mật khẩu bắt buộc).<br>2.15. Hệ thống chuyển người dùng tới trang đổi mật khẩu. Tới khi đổi xong, người dùng chỉ dùng được chức năng đổi mật khẩu và đăng xuất. |
