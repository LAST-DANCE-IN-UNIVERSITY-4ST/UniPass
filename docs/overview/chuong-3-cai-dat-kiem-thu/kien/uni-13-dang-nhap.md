Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-13
Nguồn tham chiếu: Đặc tả nhiệm vụ đăng nhập phía máy chủ, mục 6 [.vibe/UNI-13/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-13/PLAN.md]; Bản ghi kết quả kiểm thử [.vibe/UNI-13/TEST.md]

# Chương 3 — Cài đặt và thử nghiệm chức năng đăng nhập

Chương này nêu cách chức năng đăng nhập được cài đặt ở phía máy chủ, các lời gọi mà giao diện sử dụng, kết quả kiểm thử đã ghi nhận và phần chưa làm. Nhiệm vụ này chỉ làm phía máy chủ nên không có màn hình riêng [1].

## 3.1. Cách triển khai

Máy chủ viết bằng Spring Boot 3.4.13 và Java 21, chia tầng theo thứ tự: tầng nhận request, tầng xử lý nghiệp vụ, tầng truy cập dữ liệu, tầng thực thể [2]. Request đi qua bộ lọc phiên của Spring Session để đọc cookie phiên, sau đó qua lớp bảo mật của Spring Security (chống giả mạo yêu cầu, giới hạn nguồn gọi, kiểm phiên) rồi mới tới nghiệp vụ [2]. Phiên lưu ở máy chủ bằng Spring Session JDBC 3.4.7, không dùng token JWT cho người dùng [2][3].

Các quy tắc về thời gian và bộ đếm (mã OTP, lần sai, vòng đời phiên, hiệu lực vai trò, chuẩn hóa email) nằm trong một gói thuần, không phụ thuộc Spring, để kiểm thử mà không khởi động máy chủ [2]. Luật mật khẩu nằm trong một bộ kiểm riêng gắn lên ba loại request có mật khẩu mới [2].

Cơ sở dữ liệu là PostgreSQL 16, cấu trúc quản lý bằng Flyway. Nhiệm vụ này thêm ba bước thay đổi: bảng giữ mã OTP đang chờ, hai bảng phiên của Spring Session, và dữ liệu ban đầu gồm tài khoản hệ thống, 11 vai trò, 17 quyền, ma trận quyền và năm tổ chức [2]. Lúc khởi động, máy chủ tạo thêm 16 tài khoản nhân viên, đọc mật khẩu từ cấu hình rồi băm, và bỏ qua tài khoản đã có [2]. Ứng dụng kết nối bằng một tài khoản cơ sở dữ liệu không phải chủ lược đồ [2].

Thư OTP gửi qua một cổng gửi mã có thể thay kênh mà không sửa luồng OTP; bản cài đặt hiện tại gửi email, và môi trường phát triển dùng Mailpit 1.31.4 chạy trong Docker để giữ lại mọi thư [4][2]. Mỗi thư gồm một bản HTML rộng tối đa 600 pixel và một bản văn bản thuần, mã hóa UTF-8; số phút hiệu lực lấy từ cấu hình, mọi giá trị chèn vào mẫu đều được thoát ký tự HTML [5]. Thư chỉ viết bằng tiếng Việt, chào chung "Xin chào,", không chứa ảnh hay thông tin liên hệ hỗ trợ [5]. Tiêu đề và câu cuối thư đổi theo mục đích của mã (Bảng 3.1).

Bảng 3.1. Tiêu đề và câu cuối của thư OTP theo mục đích

| Mục đích | Tiêu đề | Câu cuối thư |
|---|---|---|
| Đăng ký | [UniPass] Mã xác minh đăng ký tài khoản | Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi. [5] |
| Đăng nhập nhân viên | [UniPass] Mã xác thực đăng nhập | Nếu không phải bạn đăng nhập, mật khẩu của bạn có thể đã bị lộ — hãy đổi mật khẩu ngay. [5] |
| Quên mật khẩu | [UniPass] Mã đặt lại mật khẩu | Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi. [5] |

Các thời hạn và ngưỡng đọc từ tệp cấu hình môi trường, gồm thời hạn phiên và OTP, nguồn gọi được phép, thông số thư và mật khẩu của tài khoản tạo sẵn. Thiếu một biến thì máy chủ không khởi động [6]. Biến cho phép tắt OTP khi nhân viên đăng nhập không có giá trị mặc định: giá trị chuẩn là bật, giá trị tắt chỉ dùng để trình diễn, và máy chủ ghi một cảnh báo mỗi lần khởi động ở chế độ tắt [6][7].

## 3.2. Giao diện và giao tiếp

Nhiệm vụ không có màn hình. Giao diện web của đăng nhập là phần việc khác và gọi các lời gọi dưới đây [1]. Mọi lời gọi có tiền tố chung của máy chủ. Lời gọi đổi dữ liệu cần cookie chống giả mạo yêu cầu và một header mang cùng giá trị [8].

Bảng 3.2. Các lời gọi của chức năng đăng nhập

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Đăng nhập chung bằng email và mật khẩu. Nhân viên nhận yêu cầu nhập OTP; hành khách nhận thông tin người dùng và cookie phiên 30 ngày | POST /auth/login | Hành khách, nhân viên |
| Nhân viên nhập mã OTP, nhận thông tin người dùng và cookie phiên không hạn | POST /auth/login/verify-otp | Nhân viên |
| Gửi lại mã đăng nhập, luôn trả thành công | POST /auth/login/resend-otp | Nhân viên |
| Hành khách đăng ký, mã gửi qua email | POST /auth/register | Hành khách |
| Xác minh email kèm họ tên, nhận thông tin người dùng và cookie phiên 30 ngày | POST /auth/register/verify-otp | Hành khách |
| Gửi lại mã đăng ký, hoặc báo lỗi vượt giới hạn gửi | POST /auth/register/resend-otp | Hành khách |
| Quên mật khẩu, luôn trả cùng một phản hồi | POST /auth/forgot-password | Hành khách, nhân viên |
| Kiểm mã đặt lại mật khẩu mà chưa dùng mã | POST /auth/forgot-password/verify-otp | Hành khách, nhân viên |
| Đặt mật khẩu mới bằng mã; mọi phiên cũ bị xóa | POST /auth/reset-password | Hành khách, nhân viên |
| Xem người đang đăng nhập, vai trò và quyền | GET /auth/me | Hành khách, nhân viên |
| Đăng xuất, cookie bị xóa | POST /auth/logout | Hành khách, nhân viên |
| Đổi mật khẩu; các phiên khác bị xóa | POST /auth/change-password | Hành khách, nhân viên |
| Lấy mã chống giả mạo yêu cầu | GET /auth/csrf | Hành khách, nhân viên |

Nguồn của bảng: danh sách lời gọi trong đặc tả nhiệm vụ [1].

Lỗi nghiệp vụ trả về với mã HTTP và thông điệp riêng. Đăng nhập sai trả mã 401. Tài khoản bị khóa, bị vô hiệu, đang chờ xác minh hoặc buộc đổi mật khẩu trả mã 403. Lỗi mã OTP (sai, hết hạn, không có mã chờ, gửi lại quá sớm, vượt số lần gửi) và lỗi mật khẩu (không đạt chính sách, quá dài) trả mã 400. Email đã đăng ký trả mã 409 [1].

## 3.3. Kiểm thử

Các ca kiểm thử được sinh từ đặc tả, gồm 84 ca kịch bản chạy trên PostgreSQL và Mailpit thật, và 26 hàng kiểm thử đơn vị không khởi động Spring [9]. Môi trường: Windows 11, JDK 21, PostgreSQL 16 và Mailpit chạy bằng Docker; kịch bản dùng một cơ sở dữ liệu riêng tạo mới mỗi lần chạy [9]. Bảng 3.3 gom các ca theo nhóm; mỗi nhóm có mã ca trong cột đầu.

Bảng 3.3. Kết quả kiểm thử kịch bản và kiểm thử đơn vị của chức năng đăng nhập (chạy ngày 23/10/2026)

| Tình huống (mã ca) | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Chạy cấu trúc dữ liệu trên cơ sở dữ liệu trống và khởi động máy chủ (T1–T14) | Có bảng mới; email duy nhất toàn hệ thống; ràng buộc OTP; 11 vai trò, 17 quyền, 16 nhân viên; không có mật khẩu trong mã nguồn; thiếu cấu hình thì không khởi động | Yêu cầu UP-IAM-14, 15, 17, 26 [10] | Đạt | Đạt |
| Nhân viên đăng nhập bước một (T15–T23) | Đúng mật khẩu thì gửi OTP và chưa có phiên; sai 5 lần thì khóa 15 phút; email lạ và sai mật khẩu trả cùng phản hồi; tài khoản hệ thống bị từ chối | Yêu cầu UP-IAM-12, 21, 26 [10] | Đạt | Đạt |
| Nhân viên nhập OTP đăng nhập (T24–T33) | Đúng mã trong 3 phút thì tạo phiên 1800 giây; mã quá hạn bị từ chối; sai mã 5 lần thì khóa; gửi lại cách 60 giây và tối đa 5 lần trong 15 phút; đăng nhập nơi khác xóa phiên cũ | Yêu cầu UP-IAM-12, 22, 23 [10] | Đạt | Đạt |
| Phiên và phân quyền (T34–T43) | Không có hoặc giả cookie thì 401; đăng xuất thu hồi ngay; thiếu mã chống giả mạo thì 403; 31 phút không thao tác hoặc quá 8 giờ thì hết phiên; vai trò hết hạn không có quyền | Yêu cầu UP-IAM-09, 14, 23, 25 [10] | Đạt | Đạt |
| Đổi mật khẩu (T44–T47) | Lần đầu buộc đổi; mật khẩu hiện tại sai bị từ chối; trùng mật khẩu cũ bị từ chối; mật khẩu yếu bị từ chối | Yêu cầu UP-IAM-27, 28 [10] | Đạt | Đạt |
| Hành khách đăng ký (T48–T62) | Xác minh tạo hồ sơ mức OTP qua email; đăng ký lại sau 24 giờ; email nhân viên bị từ chối; chính sách mật khẩu; gửi lại mã | Yêu cầu UP-IAM-18, 22, 26, 28 [10] | Đạt | Đạt |
| Hành khách đăng nhập (T63–T69) | Không cần OTP; cookie 30 ngày; nhiều phiên cùng lúc; phiên quá 30 ngày hết hạn; đổi mật khẩu xóa phiên khác | Yêu cầu UP-IAM-24, 25, 26 [10] | Đạt | Đạt |
| Quên và đặt lại mật khẩu (T70–T82) | Cùng phản hồi dù email có hay không; giới hạn gửi; mã đặt lại thay mã đăng nhập; mã dùng một lần; đặt lại mở khóa và xóa mọi phiên | Yêu cầu UP-IAM-13, 22, 25 [10] | Đạt | Đạt |
| Kiểm tra thủ công (T83, T84) | Thư OTP thật hiện trong Mailpit; đổi thời hạn phiên trong cấu hình không cần sửa mã | Yêu cầu UP-IAM-14, 16 [10] | Đạt | Đạt |
| Kiểm tra mật khẩu (U1–U7), chuẩn hóa email (U8) | Theo chính sách mật khẩu và quy tắc email | Yêu cầu UP-IAM-26, 28 [10] | Đạt | Đạt |
| Trạng thái mã OTP (U9–U17), bộ đếm khóa (U18–U21) | Theo luật hạn 3 phút, 5 lần sai, khóa 15 phút | Yêu cầu UP-IAM-12, 13, 22 [10] | Đạt | Đạt |
| Vòng đời phiên (U22–U23), hiệu lực vai trò (U24–U26) | Theo thời hạn phiên và khoảng hiệu lực của vai trò | Yêu cầu UP-IAM-09, 23, 24 [10] | Đạt | Đạt |

Tổng kết: 120 trên 120 test đạt (91 test kịch bản và 29 test đơn vị), không ca nào không đạt, không ca nào chưa chạy; lệnh chạy là toàn bộ bộ test bằng Maven sau khi nạp cấu hình môi trường, ngày 23/10/2026 [9].

Hai lần bổ sung sau đó:
- Mẫu thư OTP (29/10/2026): thêm 11 test đơn vị kiểm tiêu đề và câu riêng của từng mục đích, có mã và số phút ở cả hai bản thư, số phút theo cấu hình, giá trị được thoát ký tự HTML, mẫu không còn chỗ trống chưa thay và không có ảnh, và thư gửi đi có đủ người nhận, người gửi, tiêu đề cùng hai phần văn bản và HTML. Chạy lại 83 ca kịch bản đăng nhập, tất cả đạt; cả bộ test của máy chủ đạt 382 trên 382. Ba thư mẫu gửi vào Mailpit hiển thị đúng tiêu đề tiếng Việt, công cụ kiểm tra HTML của Mailpit chấm 91,6%. Phần xem thư bằng mắt do người phụ trách xác nhận khi duyệt [11].
- Tắt OTP khi nhân viên đăng nhập, chế độ trình diễn (11/11/2026): thêm 10 ca kịch bản cho chế độ tắt (có phiên ngay; sai mật khẩu và khóa vẫn tính; ép đổi mật khẩu; tài khoản vô hiệu bị từ chối; kiểm OTP đăng nhập báo không có mã; gửi lại OTP không gửi gì; đăng ký và quên mật khẩu vẫn cần OTP; trạng thái xác minh giữ nguyên; có ghi nhật ký) và một ca kiểm tra thiếu biến thì không khởi động. Chạy lại nhóm test đăng nhập cùng hai test thư: 97 ca, tất cả đạt [7].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, nhân viên đăng nhập hai bước và hành khách một bước: đạt, theo các nhóm đăng nhập nhân viên, OTP đăng nhập và hành khách đăng nhập ở Bảng 3.3 [9].

Mục tiêu 2, khóa 15 phút sau 5 lần sai: đạt, theo nhóm đăng nhập nhân viên, nhóm OTP đăng nhập và các test đơn vị về bộ đếm khóa [9].

Mục tiêu 3, phiên ở máy chủ, đăng xuất có hiệu lực ngay, một phiên cho mỗi nhân viên: đạt, theo nhóm phiên và phân quyền và nhóm OTP đăng nhập [9].

Mục tiêu 4, một email một tài khoản và phản hồi không tiết lộ: đạt, theo nhóm cấu trúc dữ liệu, nhóm đăng ký và nhóm quên mật khẩu [9].

Mục tiêu 5, biết vai trò còn hiệu lực của người gọi: đạt, theo nhóm phiên và phân quyền và các test đơn vị về hiệu lực vai trò [9].

Mục tiêu 6, chính sách mật khẩu: đạt, theo nhóm đổi mật khẩu, đăng ký và các test đơn vị về mật khẩu [9].

Bản ghi kiểm thử kết luận mã khớp đặc tả ở phạm vi nhiệm vụ này [9].

## 3.5. Giới hạn

- Chức năng quản trị tài khoản nhân viên (tạo, khóa, gán vai trò) chưa xây dựng, theo đặc tả nhiệm vụ [1].
- Nhiệm vụ không có giao diện; giao diện web đăng nhập là phần việc riêng [1].
- Thư OTP chỉ có tiếng Việt, chào chung, không ảnh và không thông tin hỗ trợ [5].
- Chế độ trình diễn tắt OTP của nhân viên lệch khỏi quy định xác thực đa nhân tố, chỉ dùng khi trình diễn [7].
- Thư viện phiên lưu mã phiên nguyên văn thay vì bản băm; đặc tả ghi nhận đây là lệch có chủ ý so với bản trước [12].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Nhận request đăng nhập | AuthController | server/src/main/java/vn/unipass/controller/AuthController.java |
| Nghiệp vụ đăng nhập, đăng ký, quên và đổi mật khẩu | AuthServiceImpl | server/src/main/java/vn/unipass/service/impl/AuthServiceImpl.java |
| Sinh, băm và gửi mã OTP | OtpService | server/src/main/java/vn/unipass/service/OtpService.java |
| Tạo và xóa phiên | UserSessionService | server/src/main/java/vn/unipass/service/UserSessionService.java |
| Người đang đăng nhập và quyền | CurrentUserService | server/src/main/java/vn/unipass/service/CurrentUserService.java |
| Trạng thái mã OTP | OtpState | server/src/main/java/vn/unipass/domain/auth/OtpState.java |
| Bộ đếm lần sai và khóa | LoginAttempts | server/src/main/java/vn/unipass/domain/auth/LoginAttempts.java |
| Vòng đời phiên | SessionLifetime | server/src/main/java/vn/unipass/domain/auth/SessionLifetime.java |
| Hiệu lực của vai trò | RoleGrantValidity | server/src/main/java/vn/unipass/domain/auth/RoleGrantValidity.java |
| Chuẩn hóa email | EmailAddress | server/src/main/java/vn/unipass/domain/auth/EmailAddress.java |
| Cổng gửi mã | OtpSender | server/src/main/java/vn/unipass/domain/auth/OtpSender.java |
| Bản gửi mã bằng email | MailOtpSender | server/src/main/java/vn/unipass/security/MailOtpSender.java |
| Dựng thư OTP | OtpMailTemplate, mail/otp.html | server/src/main/java/vn/unipass/security/OtpMailTemplate.java; server/src/main/resources/mail/otp.html |
| Luật mật khẩu | PasswordValidator, StrongPassword | server/src/main/java/vn/unipass/validator/password/ |
| Kiểm phiên mỗi request | SessionCheckFilter | server/src/main/java/vn/unipass/security/SessionCheckFilter.java |
| Chống giả mạo yêu cầu | SpaCsrfTokenRequestHandler | server/src/main/java/vn/unipass/security/SpaCsrfTokenRequestHandler.java |
| Cấu hình phiên và bảo mật | SessionConfig, SecurityConfig | server/src/main/java/vn/unipass/config/ |
| Cấu hình thời hạn từ môi trường | AuthProperties | server/src/main/java/vn/unipass/config/AuthProperties.java |
| Cảnh báo khi tắt OTP nhân viên | StaffOtpModeNotice | server/src/main/java/vn/unipass/config/StaffOtpModeNotice.java |
| Tạo sẵn 16 nhân viên | StaffSeeder | server/src/main/java/vn/unipass/database/StaffSeeder.java |
| Bảng mã OTP đang chờ | V15 (MfaFactor) | server/src/main/resources/db/migration/V15__iam_login.sql |
| Bảng phiên | V16 (tblUserSession) | server/src/main/resources/db/migration/V16__user_session.sql |
| Vai trò, quyền, tổ chức tạo sẵn | V17 | server/src/main/resources/db/migration/V17__iam_seed.sql |
| Biến bật tắt OTP nhân viên | AUTH_STAFF_LOGIN_OTP_ENABLED | server/src/main/resources/application.properties |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt phía máy chủ, mười ba lời gọi, kết quả 120 trên 120 test cùng hai lần bổ sung, đối chiếu sáu mục tiêu, các giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ đăng nhập phía máy chủ, phiên bản đã duyệt 23/10/2026, mục 1 (thứ tự làm, danh sách lời gọi, phần chưa làm, không có giao diện). (.vibe/UNI-13/SPECS.md)
[2] Kế hoạch cài đặt chức năng đăng nhập phía máy chủ, mục về công nghệ, cấu trúc dữ liệu và dữ liệu tạo sẵn. (.vibe/UNI-13/PLAN.md)
[3] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 3, yêu cầu UP-IAM-14 (phiên lưu ở máy chủ, không dùng JWT). (docs/specs/kien/srs-01-dang-nhap.md)
[4] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-16 (cổng gửi mã, Mailpit ở môi trường phát triển).
[5] Đặc tả nhiệm vụ làm lại mẫu thư gửi mã OTP, phiên bản đã duyệt 29/10/2026, mục 1 (bố cục, tiêu đề, câu theo mục đích, giới hạn). (.vibe/UNI-52/SPECS.md)
[6] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-14 và UP-IAM-21 (cấu hình từ biến môi trường, chế độ trình diễn).
[7] Đặc tả nhiệm vụ tắt OTP khi nhân viên đăng nhập (chế độ trình diễn), kết quả kiểm thử ngày 11/11/2026. (.vibe/UNI-76/SPECS.md, .vibe/UNI-76/TEST.md)
[8] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-14 (cookie và chống giả mạo yêu cầu).
[9] Bản ghi kết quả kiểm thử đăng nhập phía máy chủ, chạy ngày 23/10/2026: 120 trên 120 test đạt. (.vibe/UNI-13/TEST.md)
[10] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3 (các yêu cầu UP-IAM) và mục 4 (bảng kiểm tra).
[11] Bản ghi kết quả kiểm thử mẫu thư OTP, ngày 29/10/2026. (.vibe/UNI-52/TEST.md)
[12] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-14 (ghi chú về mã phiên lưu nguyên văn).
