Các biểu đồ tuần tự của phân hệ Chia và Duyệt dưới đây là chức năng đăng nhập và đăng ký tài khoản. Chúng cũng ở mức thiết kế và được vẽ theo kịch bản phiên bản 3 [16], cùng quy ước với các biểu đồ của phân hệ Đo ở phần sau: mỗi bước của kịch bản ứng với đúng một thông điệp, các lớp xếp từ trái sang phải theo tầng, và những việc phụ như ghi nhật ký hay đóng gói dữ liệu trả về được nêu trong bước liên quan. Mỗi chức năng có một biểu đồ trọn quy trình. Biểu đồ đăng nhập dùng chung cho hành khách và nhân viên, vì hai đối tượng cùng một màn hình và một địa chỉ gọi, chỉ khác ở nhánh sau khi mật khẩu đúng. Biểu đồ đăng ký gồm cả bước gửi mã OTP và bước xác minh mã. Hai use case tương ứng là đăng nhập (Bảng 3.6) và đăng ký tài khoản (Bảng 3.7). Bảng 3.28 ở cuối phần này giải thích mục đích của từng hàm. Việc ghi vào các thực thể UserAccount và Passenger được viết bằng lời trong thông điệp, vì chúng là thao tác đọc ghi cột dữ liệu chứ không phải một hàm riêng.

- Use case: Đăng nhập của hành khách và nhân viên

Kịch bản phiên bản 3 của chức năng đăng nhập bằng email và mật khẩu như sau. Hành khách có phiên ngay khi mật khẩu đúng. Nhân viên chưa có phiên, phải nhập thêm mã OTP gửi qua email. Hộp nhập mã OTP của nhân viên (lớp StaffOtpModal) nằm trong màn hình đăng nhập nên được vẽ chung một lifeline với lớp LoginForm.

1. Người dùng nhập email, mật khẩu trên màn hình đăng nhập rồi bấm Đăng nhập.
2. Hàm submit() của lớp LoginForm gửi yêu cầu POST /api/v1/auth/login tới lớp AuthController, qua hàm login() của tầng gọi API phía giao diện.
3. Hàm login() của AuthController gọi hàm login() của lớp AuthService.
4. Hàm login() của AuthService gọi hàm findByLoginIdentifier() của lớp UserAccountRepository để tìm tài khoản theo email.
5. Hàm findByLoginIdentifier() trả về tài khoản tìm được.
6. Khi người dùng là hành khách và mật khẩu đúng, hàm login() gọi hàm applyLoginAttempts() của lớp UserAccount để xóa bộ đếm đăng nhập sai và ghi thời điểm đăng nhập.
7. Hàm applyLoginAttempts() trả về sau khi bộ đếm được cập nhật.
8. Hàm login() gọi hàm startSession() của lớp UserSessionService để tạo phiên đăng nhập.
9. Hàm startSession() trả về sau khi đặt cookie phiên 30 ngày trên trình duyệt.
10. Hàm login() của AuthService trả đối tượng LoginResponse có thông tin người dùng về hàm login() của AuthController.
11. Khi người dùng là nhân viên và mật khẩu đúng, hàm login() gọi hàm issueAndSend() của lớp OtpService để gửi mã đăng nhập. Chưa có phiên nào được tạo.
12. Hàm issueAndSend() sinh mã 6 chữ số, lưu bản băm của mã, rồi gọi hàm send() để nhờ Dịch vụ email gửi mã về email của nhân viên. Mã gốc không được lưu.
13. Dịch vụ email báo đã gửi.
14. Hàm issueAndSend() trả về kết quả gửi cho hàm login(). Việc gửi bị từ chối khi hai lần gửi cách nhau dưới 60 giây hoặc quá 5 lần trong 15 phút.
15. Hàm login() của AuthService trả đối tượng LoginResponse có đánh dấu cần nhập mã OTP về hàm login() của AuthController.
16. Khi email không có, mật khẩu sai hoặc tài khoản bị khóa, hàm login() trả lỗi đăng nhập. Mỗi lần sai mật khẩu được tính vào bộ đếm, sai 5 lần liên tiếp thì khóa 15 phút. Email không có và mật khẩu sai dùng chung một thông báo lỗi.
17. Hàm login() của AuthController trả kết quả đóng trong ApiResponse về lớp LoginForm.
18. Hàm submit() chuyển hành khách tới trang của mình, hoặc mở ô nhập mã OTP cho nhân viên, hoặc hiển thị lỗi.
19. Nhân viên nhập mã OTP trên hộp nhập mã rồi bấm Xác nhận.
20. Hàm submitCode() của lớp StaffOtpModal gửi yêu cầu POST /api/v1/auth/login/verify-otp tới lớp AuthController, qua hàm verifyLoginOtp() của tầng gọi API phía giao diện.
21. Hàm verifyLoginOtp() của AuthController gọi hàm verifyLoginOtp() của lớp AuthService.
22. Hàm verifyLoginOtp() của AuthService gọi hàm verify() của lớp OtpService để kiểm tra mã.
23. Hàm verify() trả về kết quả: mã đúng, sai hoặc hết hạn.
24. Khi mã đúng và còn trong hạn 3 phút, hàm verifyLoginOtp() gọi hàm consume() của OtpService để hủy mã vừa dùng.
25. Hàm consume() trả về khi mã đã bị hủy.
26. Hàm verifyLoginOtp() gọi hàm startSession() của UserSessionService để tạo phiên đăng nhập.
27. Hàm startSession() trả về sau khi đặt cookie phiên 30 ngày.
28. Hàm verifyLoginOtp() của AuthService trả đối tượng CurrentUserResponse về hàm verifyLoginOtp() của AuthController.
29. Khi mã sai hoặc hết hạn, hàm verifyLoginOtp() trả lỗi tương ứng. Mã sai được tính một lần sai, sai 5 lần thì hủy mã và khóa tài khoản 15 phút.
30. Hàm verifyLoginOtp() của AuthController trả kết quả đóng trong ApiResponse về lớp StaffOtpModal.
31. Hàm submitCode() chuyển nhân viên tới trang của mình hoặc hiển thị lỗi.

![Hình 3.12. Biểu đồ tuần tự đăng nhập của hành khách và nhân viên](../../specs/kien/uc/img/seq-01-dang-nhap.png)

Hình 3.12. Biểu đồ tuần tự đăng nhập của hành khách và nhân viên

- Use case: Đăng ký tài khoản hành khách

Kịch bản phiên bản 3 của chức năng đăng ký, từ lúc nhập thông tin đến lúc tài khoản được kích hoạt và hành khách có phiên đăng nhập. Hệ thống chưa lưu họ tên ở bước đăng ký. Màn hình giữ họ tên và gửi lại ở bước xác minh.

1. Hành khách nhập họ tên, email, mật khẩu trên màn hình đăng ký rồi bấm Đăng ký.
2. Hàm submitAccount() của lớp RegisterForm gửi yêu cầu POST /api/v1/auth/register tới lớp AuthController, qua hàm register() của tầng gọi API phía giao diện.
3. Hàm register() của AuthController gọi hàm register() của lớp AuthService.
4. Hàm register() của AuthService gọi hàm findByLoginIdentifier() của lớp UserAccountRepository để tìm email đã dùng chưa.
5. Hàm findByLoginIdentifier() trả về tài khoản tìm được, hoặc kết quả rỗng.
6. Khi email chưa dùng, hoặc thuộc tài khoản hành khách đang chờ xác minh và đã tạo quá 24 giờ, hàm register() tạo thực thể UserAccount mới hoặc ghi mật khẩu mới vào tài khoản cũ, ở trạng thái chờ xác minh.
7. UserAccount trả về tài khoản vừa ghi.
8. Hàm register() gọi hàm issueAndSend() của lớp OtpService để gửi mã đăng ký.
9. Hàm issueAndSend() gọi hàm send() để nhờ Dịch vụ email gửi mã 6 chữ số về email vừa đăng ký.
10. Dịch vụ email báo đã gửi.
11. Hàm issueAndSend() trả về kết quả gửi cho hàm register().
12. Hàm register() của AuthService trả về hàm register() của AuthController khi hoàn tất.
13. Khi email đã thuộc tài khoản khác, hàm register() trả lỗi email đã được đăng ký, không nói tài khoản đó là của nhân viên hay hành khách.
14. Hàm register() của AuthController trả kết quả đóng trong ApiResponse về lớp RegisterForm.
15. Hàm submitAccount() mở ô nhập mã OTP hoặc hiển thị lỗi.
16. Hành khách nhập mã OTP trên màn hình đăng ký rồi bấm Xác minh.
17. Hàm submitCode() của RegisterForm gửi yêu cầu POST /api/v1/auth/register/verify-otp, kèm họ tên đã nhập ở bước 1, tới lớp AuthController, qua hàm verifyRegistration() của tầng gọi API phía giao diện.
18. Hàm verifyRegistration() của AuthController gọi hàm verifyRegistration() của lớp AuthService.
19. Hàm verifyRegistration() của AuthService gọi hàm verify() của lớp OtpService để kiểm tra mã.
20. Hàm verify() trả về kết quả: mã đúng, sai hoặc hết hạn.
21. Khi mã đúng và còn trong hạn, hàm verifyRegistration() hủy mã, rồi chuyển thực thể UserAccount sang trạng thái hoạt động và gán vai trò hành khách.
22. UserAccount trả về sau khi đã ghi.
23. Hàm verifyRegistration() tạo thực thể Passenger với họ tên, email và mức xác minh bằng email.
24. Passenger trả về sau khi đã ghi.
25. Hàm verifyRegistration() gọi hàm startSession() của lớp UserSessionService để tạo phiên đăng nhập, nên hành khách không phải đăng nhập lại.
26. Hàm startSession() trả về sau khi đặt cookie phiên 30 ngày.
27. Hàm verifyRegistration() của AuthService trả đối tượng CurrentUserResponse về hàm verifyRegistration() của AuthController.
28. Khi mã sai hoặc hết hạn, hàm verifyRegistration() trả lỗi tương ứng và tài khoản vẫn ở trạng thái chờ xác minh.
29. Hàm verifyRegistration() của AuthController trả kết quả đóng trong ApiResponse về lớp RegisterForm.
30. Hàm submitCode() chuyển hành khách tới trang của mình hoặc hiển thị lỗi.

![Hình 3.13. Biểu đồ tuần tự đăng ký tài khoản hành khách](../../specs/kien/uc/img/seq-02-dang-ky.png)

Hình 3.13. Biểu đồ tuần tự đăng ký tài khoản hành khách

Bảng 3.28. Các hàm trong biểu đồ tuần tự đăng nhập và đăng ký

| Hàm | Lớp | Việc làm | Hình |
|---|---|---|---|
| submit | LoginForm | Nhận email và mật khẩu, gọi API đăng nhập, rồi chuyển trang hoặc mở ô nhập mã OTP | 2.21 |
| submitCode | StaffOtpModal | Gửi mã OTP của nhân viên và chuyển trang khi mã đúng | 2.21 |
| submitAccount | RegisterForm | Nhận họ tên, email, mật khẩu, gọi API đăng ký rồi mở ô nhập mã OTP | 2.22 |
| submitCode | RegisterForm | Gửi mã OTP kèm họ tên để kích hoạt tài khoản và chuyển trang | 2.22 |
| login | AuthController | Nhận yêu cầu đăng nhập và chuyển cho dịch vụ xác thực | 2.21 |
| verifyLoginOtp | AuthController | Nhận mã OTP đăng nhập của nhân viên và chuyển cho dịch vụ xác thực | 2.21 |
| register | AuthController | Nhận yêu cầu đăng ký và chuyển cho dịch vụ xác thực | 2.22 |
| verifyRegistration | AuthController | Nhận mã OTP đăng ký và chuyển cho dịch vụ xác thực | 2.22 |
| login | AuthService | Tìm tài khoản, kiểm tra khóa và mật khẩu, rồi tạo phiên cho hành khách hoặc yêu cầu mã OTP cho nhân viên | 2.21 |
| verifyLoginOtp | AuthService | Kiểm tra mã OTP của nhân viên và tạo phiên khi mã đúng | 2.21 |
| register | AuthService | Tạo tài khoản hành khách chờ xác minh và gửi mã OTP | 2.22 |
| verifyRegistration | AuthService | Kiểm tra mã OTP, kích hoạt tài khoản, tạo hồ sơ hành khách và phiên đăng nhập | 2.22 |
| findByLoginIdentifier | UserAccountRepository | Tìm tài khoản theo email | 2.21, 2.22 |
| applyLoginAttempts | UserAccount | Cập nhật bộ đếm đăng nhập sai và thời điểm khóa | 2.21 |
| issueAndSend | OtpService | Sinh mã 6 chữ số, lưu bản băm, kiểm tra giới hạn gửi rồi gửi mã | 2.21, 2.22 |
| verify | OtpService | Kiểm tra mã nhập vào theo bản băm, hạn dùng và số lần sai | 2.21, 2.22 |
| consume | OtpService | Hủy mã sau khi đã dùng một lần | 2.21 |
| send | MailOtpSender | Gửi mã OTP tới email người dùng qua Dịch vụ email | 2.21, 2.22 |
| startSession | UserSessionService | Tạo phiên đăng nhập và đặt cookie phiên 30 ngày | 2.21, 2.22 |
