# SRS: Đăng nhập và phân quyền

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-01` |
| Phiên bản | 0.5 (23/10/2026, UNI-11: phiên dùng Spring Session JDBC; một endpoint đăng nhập chung, email duy nhất toàn hệ thống, Q80) |
| Trạng thái | `DRAFT` |
| Người phụ trách | Kiên. Chuyển từ Bảo ngày 11/10/2026, xem [module Chia](00-module-chia.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [01-iam-rbac.md](../../database/01-iam-rbac.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói:
- nhân viên và hành khách vào hệ thống thế nào;
- ai tạo tài khoản nhân viên;
- vai trò nào được làm việc gì;
- phiên đăng nhập sống bao lâu.

Kiên dùng tài liệu này khi viết migration và API đăng nhập.

Phần này nằm trong module Chia vì các quy tắc sau đều là quy tắc phân quyền ([08 §8](../../database/08-revenue-clearing.md)):
- duyệt bù trừ hai cấp;
- quyền `SETTLEMENT:APPROVE`;
- kế toán nhà vận hành chỉ thấy sao kê của tổ chức mình.

Hai module còn lại gọi kiểm tra quyền qua giao diện `AuthZ` ở [03-giao-dien-module.md](../architecture/03-giao-dien-module.md).

### 1.2 Phạm vi

**Nhân viên**
- Có hai loại tài khoản quản trị:
  - Một `SYS_ADMIN` toàn hệ thống.
  - Mỗi tổ chức một `ORG_ADMIN`.
- Cả hai được seed lúc triển khai.
- Admin tạo tài khoản nhân viên và gán vai trò. Không có đăng ký công khai.
- Đăng nhập gồm hai bước: email và mật khẩu, rồi OTP gửi qua email.

**Hành khách**
- Tự đăng ký bằng email và mật khẩu, xác minh bằng OTP qua email.
- Sau đó đăng nhập bằng email và mật khẩu, không cần OTP.

**Phiên đăng nhập:** lưu ở máy chủ. Trình duyệt chỉ giữ mã phiên trong cookie.

**Thiết bị quẹt:** xác thực bằng token thiết bị, không dùng tài khoản người dùng.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| `SYS_ADMIN` | Tạo, khóa, mở tài khoản nhân viên và gán vai trò ở mọi tổ chức. Cấp `ORG_ADMIN`. Xem thống kê toàn mạng. Không duyệt tiền |
| `ORG_ADMIN` | Tạo, khóa, mở tài khoản nhân viên và gán vai trò trong tổ chức của mình |
| Nhân viên nhà vận hành, Trung tâm QL&ĐH, Sở | Đăng nhập có OTP, làm việc trong phạm vi tổ chức của mình |
| Hành khách | Đăng ký bằng email, đăng nhập, quên mật khẩu |
| Thiết bị AFC (cổng, đầu đọc) | Gửi lần quẹt kèm token thiết bị |
| Job hệ thống | Ghi `CreatedBy` bằng tài khoản `SYSTEM` đã seed |

### 1.4 Giới hạn

**Không code trong đợt này:**
- Ép MFA riêng cho từng thao tác nhạy cảm. Nhân viên đã nhập OTP ở mỗi lần đăng nhập (UP-IAM-21).
- Refresh token và JWT cho người dùng: thay bằng phiên máy chủ (Q40).
- Tài khoản máy-máy.
- Bảng cấm hai vai trò: kiểm bằng điều kiện trong service.
- TOTP và SMS.
- Chứng chỉ mTLS cho thiết bị (Q33).

**Phạm vi P0 của `tblMfaFactor`:** có code, mỗi tài khoản `STAFF` và `PASSENGER` có một dòng `EMAIL_OTP`. Dòng đó giữ luôn mã đang chờ, kèm mục đích `REGISTER`, `LOGIN` hoặc `RESET_PASSWORD` (Q39, Q54).

### 1.5 Định nghĩa

- **RBAC:** phân quyền theo vai trò. Gán vai trò cho người, vai trò mang danh sách quyền.
- **Phiên:** một phiên của Spring Session JDBC, lưu ở `tblUserSession` và `tblUserSession_ATTRIBUTES` (Q60). Mỗi request, thư viện tìm phiên theo mã phiên trong cookie.
- **Vai trò duyệt tiền:** vai trò có `SETTLEMENT:RUN`, `SETTLEMENT:APPROVE` hoặc `STATEMENT:CONFIRM`. Gồm `CLEARING_OPERATOR`, `CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_APPROVER` (thêm 30/10/2026, Q93), `OPERATOR_ACCOUNTANT`.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [01-iam-rbac.md](../../database/01-iam-rbac.md) | Bảng và quy tắc |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Bảng P0 |
| [ADR-0001](../architecture/adr/0001-pham-vi-p0.md) | Không code phần để trên giấy |
| [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md) | Điều 12.4, 12.8: phân quyền, tài khoản đặc quyền, xác thực đa nhân tố, khóa tài khoản khi đăng nhập sai nhiều lần, giới hạn kết nối đồng thời |
| [NIST SP 800-63B-4](https://pages.nist.gov/800-63-4/sp800-63b.html) | Tham khảo về mật khẩu. UP-IAM-28 chọn khác, xem Q45 |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-IAM-01 | Hệ thống phải lưu một tài khoản đăng nhập với loại `STAFF`, `PASSENGER`, hoặc `SERVICE`. | P0 | 01 §4.1 | Test |
| UP-IAM-02 | Hệ thống phải từ chối đăng nhập khi mật khẩu không khớp bản băm đã lưu. Mật khẩu băm bằng BCrypt (`BCryptPasswordEncoder` có sẵn trong Spring Security), không lưu mật khẩu thô. | P0 | 01 §4.1, Q32 | Test |
| UP-IAM-03 | Hệ thống phải gắn nhân viên với đúng một tổ chức. `StaffId` trùng `UserAccountId`. | P0 | 01 §3, §4 | Test |
| UP-IAM-04 | Hệ thống phải chỉ cho gọi chức năng khi vai trò của người đó có quyền tương ứng. | P0 | 01 §1 | Test |
| UP-IAM-05 | Với vai trò có `DataScope = OWN_ORGANIZATION`, hệ thống phải giới hạn dữ liệu theo tổ chức của nhân viên (`tblStaff.OrganizationId`). Khi gán vai trò loại `ORGANIZATION`, `tblUserRole.OrganizationId` phải bằng `tblStaff.OrganizationId` của người đó, khác thì từ chối gán. | P0 | 01 §2, §4.2, Q34 | Test |
| UP-IAM-06 | Hệ thống phải có sẵn tài khoản `SYSTEM` với định danh seed cố định để mọi cột `CreatedBy` hợp lệ. Tài khoản `SYSTEM` không đăng nhập được. | P0 | 01 §3 | Xem xét seed |
| UP-IAM-07 | Hệ thống phải xác thực thiết bị quẹt bằng token thiết bị, không bằng tài khoản người dùng. Mỗi thiết bị AFC có một secret riêng. Máy chủ chỉ lưu bản băm. Thiết bị gửi token kèm mỗi lần quẹt. Token sai, thiết bị không `ACTIVE`, hoặc token đã thu hồi thì từ chối lần quẹt. Trang cổng soát vé trong demo là một thiết bị đã đăng ký, không đăng nhập bằng tài khoản. | P0 | 01 §1, domain 02 §4.12, QĐ 3680 Điều 12, Q33 | Test |
| UP-IAM-08 | Hệ thống phải từ chối gán `CLEARING_APPROVER` cho người đang giữ `CLEARING_OPERATOR`, và ngược lại. P0 kiểm bằng điều kiện trong service. | P0 | 01 §4.10, 00 §3 | Test |
| UP-IAM-09 | `AuthZ` chỉ tính vai trò có `ValidFrom ≤ thời điểm gọi` và `ValidTo` trống hoặc sau thời điểm gọi. | P0 | 01 §4.9 | Test |
| UP-IAM-10 | Bước duyệt 1 chỉ nhận người có `CLEARING_APPROVER` và có `tblStaff.OrganizationId` thuộc loại `CLEARING_CENTER`. Bước 2 chỉ nhận người có `REGULATOR_APPROVER` và có `tblStaff.OrganizationId` thuộc loại `REGULATOR`, cộng người có `FINANCE_APPROVER` thuộc loại `FINANCE_AUTHORITY` khi kỳ có trợ giá. Vai trò và loại tổ chức của mỗi bước đọc từ `tblApprovalPolicy`. Có quyền `SETTLEMENT:APPROVE` thôi thì chưa đủ. | P0 | 08 §4.11, §4.12 luật 2, Q15, Q93, Q100 | Test |
| UP-IAM-11 | Quyền `STATEMENT:CONFIRM` thuộc `OPERATOR_ACCOUNTANT`, với phạm vi `OWN_ORGANIZATION`: chỉ xác nhận hoặc từ chối sao kê của tổ chức mình. | P0 | Q16, srs-08 UP-CLR-13 | Test |
| UP-IAM-12 | Sai 5 lần liên tiếp thì khóa tài khoản 15 phút (`LockedUntil` = lúc khóa + 15 phút). Một lần sai là sai mật khẩu, hoặc (với nhân viên) sai OTP đăng nhập. Đang khóa thì từ chối cả mật khẩu lẫn OTP, kể cả khi đúng. Hết giờ thì tự mở. Đăng nhập thành công thì `FailedLoginCount` về 0. Với nhân viên, thành công nghĩa là đúng cả mật khẩu lẫn OTP. | P0 | Q20, Q39, QĐ 3680 Điều 12.8.đ | Test |
| UP-IAM-13 | Quên mật khẩu bắt đầu bằng việc người dùng nhập email. Sau đó hệ thống sinh mã ngẫu nhiên 6 chữ số, mục đích `RESET_PASSWORD`, gửi về email đã đăng ký của tài khoản (`tblMfaFactor.Destination`). Mã mới thay mã đang chờ của tài khoản, kể cả mã `LOGIN` (Q54). Mã chỉ lưu bản băm trên `tblMfaFactor`, có hạn 3 phút, dùng được một lần. Nhập sai 5 lần thì mã bị hủy, người dùng phải yêu cầu mã mới. Nhập đúng mã thì người dùng đặt mật khẩu mới theo UP-IAM-28. Đặt lại thành công thì mở khóa, `FailedLoginCount` về 0 và `MustChangePassword` về false. Phản hồi của yêu cầu quên mật khẩu giống nhau dù email có tồn tại hay không. Nhân viên và hành khách dùng chung một bộ endpoint quên và đặt lại mật khẩu; hệ thống tìm tài khoản theo email (UP-IAM-26, Q80). | P0 | Q20, Q23, Q39 | Test |
| UP-IAM-14 | Người dùng đăng nhập bằng phiên lưu ở máy chủ, không bằng JWT. Phiên do thư viện Spring Session JDBC quản lý (Q60), bảng đặt tên `tblUserSession` (bảng thuộc tính của thư viện là `tblUserSession_ATTRIBUTES`). Đăng nhập thành công thì máy chủ tạo phiên và gửi mã phiên trong cookie `HttpOnly`, `SameSite=Lax`, và `Secure` khi chạy HTTPS. Tên người dùng gắn với phiên (`PRINCIPAL_NAME`) là `UserAccountId`, không phải email, vì email đổi được còn `UserAccountId` thì không. Phiên không có, đã bị xóa hoặc đã hết hạn thì từ chối và người dùng phải đăng nhập lại. Thư viện lưu mã phiên nguyên văn trong `SESSION_ID`; lệch có chủ ý so với bản 22/10 (chỉ lưu bản băm), xem Q60. Mọi thời hạn đọc từ biến môi trường (`.env.example` và `.env`), code không có số mặc định, thiếu biến thì máy chủ không khởi động. Request đổi dữ liệu phải có chống CSRF của Spring Security. | P0 | Q40, Q24 | Test |
| UP-IAM-15 | Seed 11 vai trò theo ma trận quyền ở 01 §7, gồm cả `ORG_ADMIN`. Ngày 30/10/2026 (Q93), bổ sung vai trò thứ 12 `FINANCE_APPROVER` (`SETTLEMENT:READ`, `SETTLEMENT:APPROVE`). Các vai trò `FINANCE_VIEWER`, `FINANCE_APPROVER` (V60) và `SYS_ADMIN` (V61) có thêm `RIDE:READ` để xem thống kê toàn mạng như `SUPPORT_AGENT` của FMC. `SYS_ADMIN` có `STAFF:READ`, `STAFF:CREATE`, `STAFF:UPDATE`, `USER_ROLE:ASSIGN` với phạm vi `ALL`. `ORG_ADMIN` có cùng bốn quyền đó với phạm vi `OWN_ORGANIZATION`. `SYS_ADMIN` và `ORG_ADMIN` không có quyền duyệt tiền. | P0 | Q22, Q37, 01 §7 | Xem xét seed, Test |
| UP-IAM-16 | Gửi mã đi qua một interface `OtpSender` ở tầng `service`. Luồng OTP không biết kênh gửi. P0 có một bản cài đặt gửi mail bằng `JavaMailSender`. Trong giai đoạn dev, SMTP trỏ tới Mailpit chạy trong `docker-compose.yml`. Mailpit giữ lại mọi mail, kể cả mail gửi tới địa chỉ thật của người dùng. Người dev đọc mã ở giao diện web của Mailpit. Host và cổng SMTP đọc từ `.env` qua `spring.mail.*`. Muốn gửi email thật hoặc SMS thật thì chỉ viết bản cài đặt `OtpSender` mới và đổi cấu hình `.env`, không sửa các luồng OTP. | P0 | Q23, Q26 | Xem xét, Test |
| UP-IAM-17 | Không API nào chưa đăng nhập được tạo tài khoản `STAFF` hay gán vai trò nhân viên. Tài khoản `STAFF` có qua hai đường: (1) seed lúc triển khai (§3.3); (2) `SYS_ADMIN` hoặc `ORG_ADMIN` đã đăng nhập tạo, theo UP-IAM-19. Mật khẩu ban đầu của tài khoản seed đọc từ `.env` lúc seed, rồi băm như UP-IAM-02. Migration và mã nguồn không chứa mật khẩu hay bản băm của nó. | P0 | Q27, Q28, Q37 | Xem xét seed, Test |
| UP-IAM-18 | Hành khách tự đăng ký bằng email, mật khẩu và họ tên. Email đã thuộc bất kỳ tài khoản nào, kể cả tài khoản nhân viên, thì từ chối theo UP-IAM-26 (Q80). Đăng ký tạo `tblUserAccount` loại `PASSENGER`, trạng thái `PENDING`, `LoginIdentifier` là email đã chuẩn hóa. Đồng thời tạo một dòng `tblMfaFactor` loại `EMAIL_OTP` (`Destination` = email) và gửi OTP mục đích `REGISTER` qua `OtpSender`, với cùng luật hạn 3 phút, sai 5 lần thì hủy như UP-IAM-13. Nhập đúng OTP thì: tài khoản sang `ACTIVE`; `tblMfaFactor.IsVerified` thành true; tài khoản được gán vai trò `PASSENGER` với `GrantedBy` = tài khoản `SYSTEM`; và tạo `tblPassenger` có `FullName`, `Email`, `VerificationLevel = EMAIL_OTP`, `Status = ACTIVE`. Form đăng ký nhập họ tên, email và mật khẩu. Database không giữ họ tên trước khi xác minh; request xác minh OTP gồm email, mã và họ tên, màn hình giữ họ tên rồi gửi lại (Q44). Xác minh xong thì tạo phiên luôn theo UP-IAM-24, hành khách không phải đăng nhập lại (Q48). Đăng ký không bao giờ tạo tài khoản `STAFF`. Hồ sơ hành khách gắn với tài khoản theo srs-03 UP-PAX-02. Số điện thoại và minh chứng thuộc module khác (Q43). | P0 | Q29, Q41, 01 §4.1, §4.9 | Test |
| UP-IAM-19 | `SYS_ADMIN` tạo được tài khoản `STAFF` ở mọi tổ chức. `ORG_ADMIN` chỉ tạo được tài khoản `STAFF` ở tổ chức của mình (`tblStaff.OrganizationId` của admin). Tạo tài khoản sinh một lần các dòng sau: `tblUserAccount` (`STAFF`, `LoginIdentifier` = email, `Status = ACTIVE`, `MustChangePassword = true`, mật khẩu tạm do admin nhập theo UP-IAM-28); `tblStaff`; `tblMfaFactor` (`EMAIL_OTP`, `Destination` = email). Chỉ `SYS_ADMIN` cấp được vai trò `ORG_ADMIN` (Q46). Admin khóa nhân viên (`Status = DISABLED`, `tblStaff.IsActive = false`) thì mọi phiên của người đó bị thu hồi (UP-IAM-25). | P0 | Q37, Q38 | Test |
| UP-IAM-20 | Gán vai trò R cho nhân viên U. Hệ thống phải từ chối khi gặp một trong các trường hợp sau: (1) `OrganizationType` của tổ chức của U không nằm trong danh sách loại tổ chức được phép của R (§3.3; P0 là hằng số trong service, Q56); (2) người gán là `ORG_ADMIN` mà U thuộc tổ chức khác; (3) người gán là `ORG_ADMIN` và U là chính người gán; (4) R là `SYS_ADMIN`, hoặc R là `ORG_ADMIN` mà người gán không phải `SYS_ADMIN`; (5) U đang giữ `SYS_ADMIN` hoặc `ORG_ADMIN` và R là vai trò duyệt tiền (§1.5), hoặc ngược lại. P0 kiểm bằng điều kiện trong service, như UP-IAM-08. | P0 | Q36, Q37 | Test |
| UP-IAM-21 | Nhân viên đăng nhập hai bước, qua endpoint đăng nhập chung của UP-IAM-26. Bước 1: email và mật khẩu. Đúng thì hệ thống sinh OTP mục đích `LOGIN`, gửi qua `OtpSender` về `tblMfaFactor.Destination`, chưa tạo phiên, và phản hồi báo bước tiếp theo là nhập OTP. Bước 2: email và mã 6 số. Mã chỉ có khi bước 1 đã đúng mật khẩu. Đúng mã trước hạn thì tạo phiên theo UP-IAM-23. Sai thì tăng `tblMfaFactor.OtpFailedCount` và `tblUserAccount.FailedLoginCount` (UP-IAM-12). Lần đăng nhập OTP đầu tiên đúng thì `tblMfaFactor.IsVerified` thành true. Tài khoản `SYS_ADMIN` và `ORG_ADMIN` cũng đăng nhập theo cách này. **Chế độ demo (UNI-76):** khi `AUTH_STAFF_LOGIN_OTP_ENABLED=false`, bước 1 đúng mật khẩu thì tạo phiên ngay (UP-IAM-23), phản hồi `otpRequired = false` kèm người dùng, không sinh OTP, `IsVerified` giữ nguyên; `verify-otp` trả `OTP_NOT_AVAILABLE`, `resend-otp` không gửi gì. Khóa 5 lần (UP-IAM-12) và đổi mật khẩu bắt buộc (UP-IAM-27) vẫn áp dụng. Mặc định chuẩn là `true`; thiếu biến thì không khởi động. | P0 | Q39, QĐ 3680 Điều 12.8.d, UNI-76 | Test |
| UP-IAM-22 | Mã OTP đang chờ nằm trên `tblMfaFactor` kèm `OtpPurpose` (01 §4.5). Mã chỉ được chấp nhận đúng mục đích và đúng tài khoản đã sinh ra nó. Mỗi tài khoản chỉ có một mã đang chờ: sinh mã mới, với bất kỳ mục đích nào, thì mã cũ bị thay (Q54). Gửi lại mã phải cách lần gửi trước ít nhất 60 giây (`OtpSentAt`), và tối đa 5 lần trong 15 phút (`OtpSendCount`, `OtpSendWindowStartAt`). Vượt giới hạn thì từ chối. Giới hạn áp dụng cho cả ba mục đích `REGISTER`, `LOGIN`, `RESET_PASSWORD` (Q50). Các con số đọc từ `.env`. | P0 | Q39 | Test |
| UP-IAM-23 | Phiên của nhân viên: (1) cookie không có `Max-Age` hay `Expires`, nên đóng trình duyệt là mất cookie; (2) không có request nào trong 30 phút thì phiên hết hạn (`MAX_INACTIVE_INTERVAL` của phiên, thư viện tự gia hạn sau mỗi request); (3) phiên hết hạn sau 8 giờ kể từ lúc tạo (`CREATION_TIME`), dù vẫn đang thao tác. Thư viện không có sẵn giới hạn này, nên ứng dụng tự kiểm ở mỗi request và xóa phiên quá hạn; (4) mỗi nhân viên chỉ có một phiên còn hiệu lực, đăng nhập nơi mới thì phiên cũ bị hủy (kiểm soát phiên đồng thời của Spring Security với `SpringSessionBackedSessionRegistry`). Tài khoản có `MustChangePassword = true` chỉ gọi được API đổi mật khẩu và đăng xuất. | P0 | Q40, Q38, QĐ 3680 Điều 12.8.e | Test |
| UP-IAM-24 | Phiên của hành khách: đóng trình duyệt không mất phiên (cookie bền, dùng chức năng remember-me của Spring Session hoặc cấu hình cookie tương đương). Phiên hết hạn sau 30 ngày kể từ lúc tạo (`CREATION_TIME`), cùng cơ chế kiểm tự viết như UP-IAM-23 (3). Không giới hạn số phiên cùng lúc (Q47). | P0 | Q40, Q60 | Test |
| UP-IAM-25 | Đăng xuất thì máy chủ xóa phiên đó ngay và xóa cookie. Mã phiên cũ gửi lại sau đó bị từ chối. Tài khoản bị khóa bởi admin thì mọi phiên của người đó bị xóa (tìm bằng `PRINCIPAL_NAME` = `UserAccountId`). Đặt lại mật khẩu bằng OTP thì mọi phiên bị xóa. Đổi mật khẩu khi đang đăng nhập thì mọi phiên khác bị xóa, phiên đang dùng được giữ (Q49). Thư viện xóa hẳn dòng phiên, nên lý do (`LOGOUT`, `NEW_LOGIN`, `ACCOUNT_DISABLED`, `PASSWORD_CHANGED`) ghi vào `tblSystemLog` (Q60). | P0 | Q40, Q25 (thay), Q60 | Test |
| UP-IAM-26 | **Email duy nhất trên toàn hệ thống** (`UX (LoginIdentifier)`): một email chỉ thuộc một tài khoản, dù là `STAFF` hay `PASSENGER` (Q80). Email được chuẩn hóa bằng cách bỏ khoảng trắng hai đầu, và so sánh không phân biệt hoa thường (`citext`). **Một endpoint đăng nhập chung** cho nhân viên và hành khách: người dùng gửi email và mật khẩu, hệ thống tìm tài khoản theo email rồi đi theo loại tài khoản. `STAFF` thì đúng mật khẩu chưa tạo phiên, gửi OTP `LOGIN` và phản hồi báo phải nhập OTP (UP-IAM-21). `PASSENGER` thì đúng mật khẩu tạo phiên ngay (UP-IAM-24). Tài khoản `SERVICE` (kể cả `SYSTEM`) bị từ chối như sai mật khẩu. Phản hồi chỉ cho biết loại tài khoản sau khi đúng mật khẩu. Quên và đặt lại mật khẩu cũng dùng chung endpoint (UP-IAM-13). Đăng ký hành khách với email đã thuộc bất kỳ tài khoản nào thì từ chối và báo email đã được đăng ký, không nói tài khoản đó là nhân viên hay hành khách. Ngoại lệ: tài khoản đó là `PASSENGER` đang `PENDING` và đã tạo quá 24 giờ. Khi đó hệ thống dùng lại dòng cũ, ghi mật khẩu mới và gửi OTP `REGISTER` mới. Tài khoản `DISABLED` vẫn giữ email. Admin tạo nhân viên (UP-IAM-19) với email đã thuộc một tài khoản khác thì cũng bị từ chối. | P0 | Q42, Q80 | Test |
| UP-IAM-27 | Đăng nhập thành công với `MustChangePassword = true` thì phải đổi mật khẩu trước khi dùng chức năng khác (UP-IAM-23). Đổi mật khẩu cần mật khẩu hiện tại, mật khẩu mới theo UP-IAM-28 và khác mật khẩu hiện tại. Đổi xong thì `MustChangePassword = false` và ghi `PasswordChangedAt`. | P0 | Q38 | Test |
| UP-IAM-28 | Mật khẩu mới (đăng ký, mật khẩu tạm admin đặt, đổi mật khẩu, đặt lại mật khẩu) có tối thiểu 8 ký tự, và có ít nhất một chữ hoa, một chữ thường, một chữ số và một ký tự đặc biệt. Tối đa 64 ký tự. Ký tự đặc biệt là mọi ký tự không phải chữ cái và không phải chữ số (Q53). Không đạt thì từ chối. | P0 | Q45 | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole` | Ghi | Có |
| `tblMfaFactor` | Ghi | Có. Một dòng `EMAIL_OTP` mỗi tài khoản `STAFF` và `PASSENGER`, giữ mã đang chờ cho đăng ký, đăng nhập nhân viên, quên mật khẩu (Q39, Q54) |
| `tblUserSession`, `tblUserSession_ATTRIBUTES` | Ghi (qua Spring Session JDBC) | Có, từ 23/10/2026 (Q40, Q55, Q60). Thay `tblRefreshToken`. Schema là script PostgreSQL của thư viện, đổi tên bảng, chạy bằng Flyway |
| `tblRoleOrganizationType` | — | Giấy. P0 dùng hằng số trong service (Q56) |
| Token thiết bị | Đọc | Có (Q33). Bảng lưu chưa chốt (Q35) |
| Refresh token, service client, role conflict | — | Giấy |

Thay đổi so với v0.2:
- `tblMfaFactor` thêm `OtpPurpose`, `OtpSentAt`, `OtpSendCount`, `OtpSendWindowStartAt` (Q54). Lý do: ô OTP dùng chung mà không có mục đích thì mã đăng nhập dùng được để đặt lại mật khẩu, và không đếm được số lần gửi lại.
- Phiên dùng Spring Session JDBC (`tblUserSession`, `tblUserSession_ATTRIBUTES`) thay `tblRefreshToken` (Q55, Q60).
- Unique index trên `tblUserAccount` giữ `(LoginIdentifier)` toàn bảng như migration V02. Bản 22/10 từng đổi sang `(UserType, LoginIdentifier)`; Q80 ngày 23/10/2026 bỏ thay đổi đó.

### 3.2 Thuộc tính chất lượng

- Định danh đăng nhập chuẩn hóa được, và được phép đổi. Định danh đó không phải khóa chính.
- Mã OTP và mật khẩu không bao giờ lưu dạng thô.
- Mã phiên lưu nguyên văn trong `tblUserSession.SESSION_ID`, theo cách của Spring Session JDBC (Q60). Rủi ro chấp nhận: ai đọc được bảng này thì dùng được các phiên đang mở. Chỉ tài khoản database của ứng dụng được đọc bảng.

### 3.3 Dữ liệu seed lúc triển khai

Theo câu trả lời ngày 17/10/2026 (Q27) và 22/10/2026 (Q36, Q37). Vai trò của từng tài khoản lấy theo cột "Chủ thể" ở 01 §7.

| Tổ chức | `OrganizationType` | Tài khoản seed | Vai trò |
|---|---|---|---|
| Trung tâm Quản lý và Điều hành giao thông (FMC, Cấp 5) | `CLEARING_CENTER` | Quản trị hệ thống | `SYS_ADMIN` |
| | | Quản trị tổ chức | `ORG_ADMIN` |
| | | Người lập kỳ | `CLEARING_OPERATOR` |
| | | Người duyệt bước 1 (người khác người lập, UP-IAM-08) | `CLEARING_APPROVER` |
| | | Chăm sóc khách hàng (Q30, Q36) | `SUPPORT_AGENT` |
| | | Kiểm toán (Q30, Q36) | `AUDITOR` |
| | | Người huấn luyện AI (`FMC-007`, `fmc.ai-trainer`, thêm 01/12/2026, UNI-97 Q33) | `AI_TRAINER` |
| | | Người duyệt model AI (`FMC-008`, `fmc.ai-approver`, thêm 01/12/2026, UNI-97 Q33) | `AI_APPROVER` |
| Sở Giao thông Vận tải (trước đây Sở Giao thông vận tải trong QĐ 3680) | `REGULATOR` | Quản trị tổ chức | `ORG_ADMIN` |
| | | Người duyệt bước 2 | `REGULATOR_APPROVER` |
| Sở Tài chính | `FINANCE_AUTHORITY` | Quản trị tổ chức | `ORG_ADMIN` |
| | | Cán bộ xem trợ giá | `FINANCE_VIEWER` |
| | | Người duyệt trợ giá (`STC-003`, email `stc.finance-approver@<SEED_STAFF_EMAIL_DOMAIN>`, thêm 30/10/2026, Q93e) | `FINANCE_APPROVER` |
| Transerco | `BUS_OPERATOR` | Quản trị tổ chức | `ORG_ADMIN` |
| | | Kế toán | `OPERATOR_ACCOUNTANT` |
| | | Nhân viên quầy (Q30) | `OPERATOR_STAFF` |
| Đơn vị vận hành đường sắt đô thị (Metro) | `METRO_OPERATOR` | Quản trị tổ chức | `ORG_ADMIN` |
| | | Kế toán | `OPERATOR_ACCOUNTANT` |
| | | Nhân viên quầy, ga (Q30) | `OPERATOR_STAFF` |

`PASSENGER` không có tài khoản seed: hành khách tự đăng ký (UP-IAM-18). Mật khẩu ban đầu và email của từng tài khoản đọc từ `.env` (Q28, Q51).

`RoleScopeType` khi seed 12 vai trò (vai trò thứ 12 `FINANCE_APPROVER` thêm 30/10/2026, Q93):
- `ORGANIZATION` (gán phải kèm tổ chức, UP-IAM-05): `OPERATOR_STAFF`, `OPERATOR_ACCOUNTANT`, `ORG_ADMIN`.
- `GLOBAL`: chín vai trò còn lại.

Mỗi tài khoản seed có một dòng `tblStaff` và một dòng `tblMfaFactor` (`EMAIL_OTP`, dùng cho OTP đăng nhập và quên mật khẩu). Seed thêm tài khoản `SYSTEM` (UP-IAM-06).

Vai trò nào được gán cho nhân viên thuộc loại tổ chức nào (Q36, Q37). P0 viết cứng thành hằng số trong service, `tblRoleOrganizationType` để trên giấy (Q56).

| Vai trò | `OrganizationType` được phép |
|---|---|
| `SYS_ADMIN` | `CLEARING_CENTER` |
| `ORG_ADMIN` | `CLEARING_CENTER`, `REGULATOR`, `FINANCE_AUTHORITY`, `BUS_OPERATOR`, `METRO_OPERATOR` |
| `CLEARING_OPERATOR`, `CLEARING_APPROVER`, `SUPPORT_AGENT`, `AUDITOR` | `CLEARING_CENTER` |
| `REGULATOR_APPROVER` | `REGULATOR` |
| `FINANCE_VIEWER`, `FINANCE_APPROVER` | `FINANCE_AUTHORITY` |
| `OPERATOR_ACCOUNTANT`, `OPERATOR_STAFF` | `BUS_OPERATOR`, `METRO_OPERATOR` |

`PASSENGER` không có dòng nào, vì vai trò này không gán cho nhân viên.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-IAM-02 | Đăng nhập sai mật khẩu | Bị từ chối |
| UP-IAM-04 | Nhân viên không có quyền duyệt bù trừ gọi API duyệt | Bị từ chối |
| UP-IAM-05 | Nhân viên tổ chức A đọc dữ liệu tổ chức B | Không thấy dữ liệu B |
| UP-IAM-08 | Gán `CLEARING_APPROVER` cho người đang giữ `CLEARING_OPERATOR` | Bị từ chối |
| UP-IAM-09 | Người có vai trò duyệt đã hết `ValidTo` gọi API duyệt | Bị từ chối |
| UP-IAM-10 | `CLEARING_APPROVER` duyệt bước 2 | Bị từ chối |
| UP-IAM-11 | Kế toán tổ chức A xác nhận sao kê của tổ chức B | Bị từ chối |
| UP-IAM-12 | Sai mật khẩu lần thứ 5 liên tiếp, rồi nhập đúng ngay | Bị từ chối, tài khoản khóa 15 phút |
| UP-IAM-12 | Nhân viên đúng mật khẩu, sai OTP 5 lần | Mã bị hủy, tài khoản khóa 15 phút |
| UP-IAM-12 | Nhập đúng sau khi hết 15 phút khóa | Đăng nhập được, `FailedLoginCount` = 0 |
| UP-IAM-13 | Tài khoản đang khóa đặt lại mật khẩu bằng OTP đúng | Mở khóa, đăng nhập được bằng mật khẩu mới |
| UP-IAM-13 | Nhập mã đúng sau 3 phút | Bị từ chối |
| UP-IAM-13 | Nhập sai 5 lần, rồi nhập mã đúng | Bị từ chối, phải yêu cầu mã mới |
| UP-IAM-13 | Dùng lại mã đã đặt lại mật khẩu thành công | Bị từ chối |
| UP-IAM-13 | Quên mật khẩu với email không tồn tại | Phản hồi giống email có tồn tại, không có mail nào được gửi |
| UP-IAM-14 | Gọi API không có cookie phiên, hoặc với mã phiên giả | Bị từ chối |
| UP-IAM-14 | Đổi biến thời hạn trong `.env` rồi khởi động lại | Phiên mới sống theo giá trị mới, không cần sửa code |
| UP-IAM-14 | Xóa biến thời hạn phiên khỏi `.env` rồi khởi động | Máy chủ không khởi động |
| UP-IAM-14 | Xem `tblUserSession` sau khi nhân viên đăng nhập | `PRINCIPAL_NAME` là `UserAccountId` của nhân viên, `MAX_INACTIVE_INTERVAL` là 1800 giây |
| UP-IAM-25 | Admin khóa nhân viên đang đăng nhập | Không còn dòng `tblUserSession` nào có `PRINCIPAL_NAME` của người đó; `tblSystemLog` có lý do `ACCOUNT_DISABLED` |
| UP-IAM-15 | `SYS_ADMIN` gọi API duyệt bù trừ | Bị từ chối |
| UP-IAM-15 | `SYS_ADMIN` xem thống kê toàn mạng và lọc theo phương tiện | Xem được Tổng quan, Tuyến và ga, Ngoại lệ. Lọc riêng được xe buýt và metro. |
| UP-IAM-16 | Yêu cầu OTP trên máy dev | Mail chứa mã 6 số hiện trong Mailpit, không ra khỏi máy |
| UP-IAM-16 | Unit test các luồng OTP với `OtpSender` giả | Chạy không cần máy chủ mail |
| UP-IAM-17 | Sau khi triển khai trên DB trống | Có đủ các tài khoản và vai trò ở §3.3, đăng nhập được |
| UP-IAM-17 | Gọi API tạo nhân viên khi chưa đăng nhập, hoặc bằng phiên hành khách | Bị từ chối |
| UP-IAM-17 | Tìm mật khẩu hoặc bản băm trong migration và mã nguồn | Không có |
| UP-IAM-02 | Xem `PasswordHash` sau khi seed hoặc đăng ký | Là chuỗi BCrypt, không phải mật khẩu thô |
| UP-IAM-05 | Gán `OPERATOR_ACCOUNTANT` của Metro cho kế toán thuộc Transerco | Bị từ chối |
| UP-IAM-07 | Gửi lần quẹt với token thiết bị sai, hoặc không có token | Bị từ chối |
| UP-IAM-07 | Gửi lần quẹt từ thiết bị `RETIRED` với token đúng | Bị từ chối |
| UP-IAM-18 | Hành khách đăng ký, nhập đúng OTP | Tài khoản `ACTIVE`, có vai trò `PASSENGER`, có `tblPassenger` với `VerificationLevel = EMAIL_OTP`, đăng nhập được |
| UP-IAM-18 | Hành khách đăng ký nhưng chưa nhập OTP, rồi đăng nhập | Bị từ chối, tài khoản còn `PENDING`, chưa có `tblPassenger` |
| UP-IAM-19 | `ORG_ADMIN` Transerco tạo nhân viên cho Metro | Bị từ chối |
| UP-IAM-19 | `SYS_ADMIN` tạo nhân viên cho Metro | Tạo được, `MustChangePassword = true` |
| UP-IAM-19 | Admin khóa nhân viên đang đăng nhập, nhân viên gọi API tiếp | Bị từ chối, phiên đã bị thu hồi |
| UP-IAM-20 | `ORG_ADMIN` Transerco gán `CLEARING_APPROVER` cho kế toán Transerco | Bị từ chối (loại tổ chức không hợp) |
| UP-IAM-20 | `ORG_ADMIN` tự gán `OPERATOR_STAFF` cho chính mình | Bị từ chối |
| UP-IAM-20 | `SYS_ADMIN` gán `CLEARING_OPERATOR` cho một `ORG_ADMIN` | Bị từ chối (vai trò duyệt tiền) |
| UP-IAM-20 | `ORG_ADMIN` gán `ORG_ADMIN` cho người khác | Bị từ chối (Q46) |
| UP-IAM-18 | Hành khách nhập đúng OTP đăng ký kèm họ tên | Có phiên ngay, không phải đăng nhập lại; `tblPassenger.FullName` đúng họ tên gửi kèm |
| UP-IAM-22 | Xin lại OTP đăng ký sau 30 giây | Bị từ chối |
| UP-IAM-24 | Hành khách đăng nhập trên hai trình duyệt | Cả hai phiên dùng được |
| UP-IAM-25 | Đặt lại mật khẩu bằng OTP, rồi phiên cũ gọi API | Bị từ chối |
| UP-IAM-25 | Đổi mật khẩu khi đang đăng nhập trên hai trình duyệt | Trình duyệt đang đổi vẫn dùng được, trình duyệt kia bị từ chối |
| UP-IAM-28 | Mật khẩu 65 ký tự đủ bốn loại | Bị từ chối |
| UP-IAM-21 | Nhân viên nhập đúng mật khẩu | Chưa có phiên, có mail OTP `LOGIN` trong Mailpit |
| UP-IAM-21 | Nhân viên nhập đúng OTP trong 3 phút | Có phiên, gọi được API theo vai trò |
| UP-IAM-22 | Dùng mã `LOGIN` để đặt lại mật khẩu | Bị từ chối |
| UP-IAM-22 | Xin gửi lại mã sau 30 giây | Bị từ chối |
| UP-IAM-22 | Xin mã mới, rồi nhập mã cũ | Bị từ chối |
| UP-IAM-13 | Nhân viên đang chờ OTP đăng nhập, sang quên mật khẩu và nhập email, rồi nhập mã đăng nhập cũ ở màn đăng nhập | Bị từ chối, mã đã bị mã `RESET_PASSWORD` thay |
| UP-IAM-23 | Nhân viên không thao tác 31 phút rồi gọi API | Bị từ chối, phải đăng nhập lại |
| UP-IAM-23 | Nhân viên thao tác liên tục quá 8 giờ | Bị từ chối, phải đăng nhập lại |
| UP-IAM-23 | Nhân viên đăng nhập ở máy thứ hai, máy thứ nhất gọi API | Máy thứ nhất bị từ chối |
| UP-IAM-23 | Xem cookie phiên của nhân viên | Không có `Max-Age` và `Expires`, có `HttpOnly` |
| UP-IAM-24 | Hành khách đăng nhập, đóng trình duyệt rồi mở lại | Vẫn còn phiên, cookie có `HttpOnly` |
| UP-IAM-24 | Phiên hành khách tạo đã quá 30 ngày gọi API | Bị từ chối |
| UP-IAM-25 | Đăng xuất, rồi gửi lại mã phiên cũ | Bị từ chối |
| UP-IAM-26 | Đăng ký hành khách bằng email đã có tài khoản `PASSENGER` `ACTIVE` | Bị từ chối, báo email đã đăng ký |
| UP-IAM-26 | Đăng ký lại email có tài khoản `PENDING` tạo 25 giờ trước | Được, nhận OTP mới |
| UP-IAM-26 | Đăng ký lại email có tài khoản `PENDING` tạo 1 giờ trước | Bị từ chối |
| UP-IAM-26 | Đăng ký hành khách bằng `Ab@X.com` khi đã có `ab@x.com` | Bị từ chối |
| UP-IAM-26 | Đăng ký hành khách bằng email của một nhân viên | Bị từ chối, báo email đã được đăng ký, không nói đó là nhân viên |
| UP-IAM-26 | Admin tạo nhân viên bằng email của một hành khách | Bị từ chối |
| UP-IAM-26 | Nhân viên gửi email và mật khẩu đúng tới endpoint đăng nhập chung | Chưa có phiên, phản hồi báo phải nhập OTP, có mail OTP `LOGIN` |
| UP-IAM-26 | Hành khách gửi email và mật khẩu đúng tới endpoint đăng nhập chung | Có phiên ngay, không có mail OTP |
| UP-IAM-26 | Nhân viên gửi mật khẩu sai tới endpoint đăng nhập chung | Bị từ chối, phản hồi giống hệt hành khách sai mật khẩu |
| UP-IAM-26 | Đăng nhập bằng email `system` của tài khoản `SYSTEM` | Bị từ chối như sai mật khẩu |
| UP-IAM-27 | Nhân viên mới đăng nhập, gọi API khác trước khi đổi mật khẩu | Bị từ chối |
| UP-IAM-28 | Mật khẩu `Abcdef1!` (8 ký tự, đủ bốn loại) | Được nhận |
| UP-IAM-28 | Mật khẩu `Abcde1!` (7 ký tự) | Bị từ chối |
| UP-IAM-28 | Mật khẩu `abcdef1!` (thiếu chữ hoa) | Bị từ chối |
| UP-IAM-28 | Mật khẩu `Abcdefg!` (thiếu số) | Bị từ chối |
| UP-IAM-28 | Mật khẩu `Abcdefg1` (thiếu ký tự đặc biệt) | Bị từ chối |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

Không có câu hỏi Q1–Q10 nào thuộc riêng phần đăng nhập. Thiếu quy tắc thì hỏi, không tự thêm.

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q12 | Seed có mấy tổ chức | UP-IAM-10 cần ít nhất một `CLEARING_CENTER` và một `REGULATOR` | 17/10/2026: năm tổ chức ở §3.3: Trung tâm QL&ĐH, Sở Giao thông Vận tải, Sở Tài chính, Transerco, Metro |
| Q27 | Tài khoản nhân viên tạo thế nào | UP-IAM-17, 19 | 17/10/2026: seed sẵn lúc triển khai, không cho tự đăng ký công khai. **Sửa 22/10/2026 (Q37):** thêm đường admin đã đăng nhập tạo tài khoản. Vẫn không có đăng ký công khai |
| Q28 | Mật khẩu ban đầu của tài khoản seed lấy ở đâu | UP-IAM-17 | 17/10/2026: đọc từ `.env` lúc seed |
| Q29 | Hành khách có tự đăng ký tài khoản app không | UP-IAM-18 | 17/10/2026: có, hành khách tự đăng ký. **Sửa 22/10/2026:** đăng ký bằng email thay số điện thoại. "Số điện thoại được dùng ở bước cập nhật minh chứng". Lệch luồng app chính thức ở [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md) §5.3 (nhập số điện thoại) có chủ ý |
| Q30 | Vai trò `OPERATOR_STAFF`, `SUPPORT_AGENT`, `AUDITOR` có seed tài khoản không | §3.3 | 17/10/2026: có |
| Q31 | Thư viện cấp và kiểm token | UP-IAM-14 | 17/10/2026: `spring-boot-starter-security` và `spring-boot-starter-oauth2-resource-server` (Nimbus JOSE). **Sửa 22/10/2026 (Q40):** người dùng dùng phiên máy chủ, không dùng JWT. `spring-boot-starter-security` vẫn dùng. **Sửa 23/10/2026 (Q60):** thêm `spring-session-jdbc` |
| Q32 | Băm mật khẩu | UP-IAM-02 | 17/10/2026: BCrypt có sẵn trong Spring Security, không thêm BouncyCastle. 01 §4.1 đổi từ Argon2id sang BCrypt |
| Q33 | Trang cổng soát vé xác thực bằng tài khoản hay chứng chỉ | UP-IAM-07 | 17/10/2026: thiết bị xác thực bằng token thiết bị, không bằng tài khoản người dùng. mTLS bằng chứng chỉ chỉ mô tả trên giấy |
| Q34 | Phạm vi tổ chức lấy từ `tblUserRole` hay `tblStaff` | UP-IAM-05, 10 | 17/10/2026: lấy từ `tblStaff.OrganizationId` |
| Q35 | Lưu bản băm token thiết bị ở đâu. Đề xuất: đưa `tblDeviceCredential` (domain 02 §4.12) vào P0, thêm cột băm secret cạnh `CertThumbprint`, giữ `ValidFrom/ValidTo` và `REVOKED` để xoay vòng và thu hồi. Bảng này thuộc module Đo nên cần chủ module đồng ý | UP-IAM-07, danh sách P0 | |
| Q36 | Tổ chức của `SUPPORT_AGENT` và `AUDITOR` | §3.3 | 22/10/2026: "AUDITOR, SUPPORT_AGENT để ở Trung Tâm QL&DH" |
| Q20 | Sai mật khẩu mấy lần thì khóa, khóa bao lâu | UP-IAM-12, 13 | 17/10/2026: 5 lần liên tiếp, khóa 15 phút, tự mở hoặc đặt lại mật khẩu bằng OTP. Nằm dưới trần 100 lần của NIST SP 800-63B |
| Q21 | Phiên đăng nhập sống bao lâu | UP-IAM-14 | 17/10/2026: thời hạn đặt trong `.env`, không có refresh token. **Thay 22/10/2026 bằng Q40** |
| Q22 | Seed những vai trò nào và ai được gán vai trò | UP-IAM-15 | 17/10/2026: đủ 10 vai trò của 01 §7, `SYS_ADMIN` có `USER_ROLE:ASSIGN`. **Sửa 22/10/2026 (Q37):** thêm `ORG_ADMIN`, cũng có `USER_ROLE:ASSIGN` trong tổ chức của mình |
| Q23 | OTP quên mật khẩu | UP-IAM-13, 16 | 17/10/2026: sinh 6 chữ số, gửi về phương thức xác thực đã đăng ký, rồi đặt mật khẩu mới. Hạn 3 phút, sai 5 lần thì hủy. **Sửa 22/10/2026 (Q39, Q54):** mã vẫn lưu trên `tblMfaFactor`, thêm mục đích và bộ đếm gửi lại |
| Q26 | Công cụ cho adapter mail dev | UP-IAM-16 | 17/10/2026: `spring-boot-starter-mail` (`JavaMailSender`), không dùng Mailpit. **Sửa 22/10/2026:** "hiện tại được approve cổng nào để nhận mail? nếu chưa có thì duyệt mailpit". Repo chưa có cổng nào được duyệt, nên Mailpit được duyệt làm SMTP dev, `JavaMailSender` giữ nguyên |
| Q24 | Thời hạn token nhân viên và hành khách | UP-IAM-14 | 17/10/2026: 15 phút cho cả hai. **Thay 22/10/2026 bằng Q40.** Cách làm giữ nguyên: thời hạn ghi trong `.env.example` và `.env`, code không có số mặc định, thiếu biến thì máy chủ không khởi động |
| Q25 | Đăng xuất có thu hồi token ở máy chủ không | UP-IAM-14 | 17/10/2026: không thu hồi. **Thay 22/10/2026 bằng Q40:** đăng xuất thu hồi phiên ở máy chủ ngay (UP-IAM-25) |
| Q37 | Admin tổ chức | UP-IAM-15, 17, 19, 20 | 22/10/2026: "SYS_ADMIN có toàn quyền. Có thể cấp account ORG_ADMIN". Hỏi lại về quyền duyệt tiền: "chọn a" (toàn quyền quản trị tài khoản, không có quyền nghiệp vụ tiền). Admin không tự gán và không kiêm vai trò duyệt tiền: "Duyệt như đề xuất". Vẫn seed tài khoản nghiệp vụ, thêm một `ORG_ADMIN` mỗi tổ chức: "Duyệt đề xuất" |
| Q38 | Mật khẩu ban đầu và định danh đăng nhập của nhân viên | UP-IAM-19, 27 | 22/10/2026: admin đặt mật khẩu tạm và bật `MustChangePassword`: "Duyệt". Nhân viên đăng nhập bằng email: "Duyệt" |
| Q39 | OTP mỗi lần đăng nhập nhân viên | UP-IAM-12, 21, 22 | 22/10/2026: "Qua OTP email (dùng mailpit ở backend)". Sai OTP tính vào `FailedLoginCount`, gửi lại cách 60 giây, tối đa 5 lần trong 15 phút: "Duyệt" |
| Q40 | Phiên đăng nhập | UP-IAM-14, 23, 24, 25 | 22/10/2026: "nhân viên mỗi lần thoát / truy cập lại web phải login lại", rồi "thực hiện theo đề xuất cách session" (phiên máy chủ; nhân viên 30 phút không thao tác, tối đa 8 giờ, 1 phiên). Hành khách: "session cho hành khách tôi chấp nhận đề xuất" (cookie 30 ngày) |
| Q41 | Đăng ký hành khách nhập gì, tạo hồ sơ lúc nào | UP-IAM-18 | 22/10/2026: bắt nhập họ tên. `tblPassenger` tạo sau khi OTP đúng: "Tạo sau khi xác minh OTP duyệt đề xuất" |
| Q42 | Email trùng | UP-IAM-26 | 22/10/2026: "Duyệt đề xuất". `PENDING` quá 24 giờ thì được đăng ký lại, `DISABLED` giữ email, duy nhất theo loại tài khoản. **Phần "duy nhất theo loại tài khoản" bị thay 23/10/2026 bằng Q80** |
| Q80 | Đăng nhập tách endpoint nhân viên và hành khách, hay dùng chung? Email trùng giữa nhân viên và hành khách xử lý thế nào? | UP-IAM-13, 18, 21, 26 | 23/10/2026: "hiện tại api end point đang chia làm 2 cho nhân viên và passender tôi muốn dùng chung api. user là nhân viên thì đăng nhập vào nhân viên / user là khách hàng thì đăng nhập là khách hàng, user là nhân viên không thể dùng để tạo khách hàng với email nhân viên". Hệ quả: email duy nhất trên toàn hệ thống, `UX (LoginIdentifier)` |
| Q43 | Minh chứng hành khách | UP-IAM-18 | 22/10/2026: "Ngoài phạm vi module này bước minh chứng ở module khác" |
| Q45 | Chính sách mật khẩu | UP-IAM-28 | 22/10/2026: "password có độ dài tối thiểu 8 ký tự bao gồm hoa thường + ký tự đặc biệt + số". Lệch có chủ ý so với NIST SP 800-63B-4: bản này yêu cầu 15 ký tự khi mật khẩu dùng một mình, và không ép quy tắc ghép ký tự |
| Q54 | Mã OTP lưu ở bảng riêng `tblOtpChallenge`, hay trên `tblMfaFactor` (mỗi tài khoản một mã đang chờ) | UP-IAM-13, 21, 22 | 22/10/2026: giữ trên `tblMfaFactor`. Về việc mã đăng nhập bị thay khi bấm quên mật khẩu: "bấm quên mật khẩu thì phải nhập mail rồi mới đến bước lấy mã otp cơ" |
| Q55 | Phiên lưu bằng bảng `tblUserSession` thay `tblRefreshToken` (A), hay JWT kèm cột `SessionVersion` (B) | UP-IAM-14, 23, 24, 25 | 22/10/2026: "Duyệt A" |
| Q56 | Ánh xạ vai trò sang loại tổ chức (§3.3): tạo bảng `tblRoleOrganizationType`, hay hằng số trong service và để bảng trên giấy (như `tblRoleConflict`) | UP-IAM-20 | 22/10/2026: "theo đề xuất của bạn không thêm bảng" (hằng số trong service) |
| Q60 | Phiên: dùng thư viện Spring Session JDBC hay bảng `tblUserSession` tự viết? Thư viện có sẵn hết hạn khi không thao tác, giới hạn phiên đồng thời, tìm và xóa phiên theo người dùng. Không có sẵn giới hạn tối đa 8 giờ. Lưu mã phiên nguyên văn, không lưu lý do thu hồi, cần 2 bảng | UP-IAM-14, 23, 24, 25 | 23/10/2026: "Dùng thư viện". Chấp nhận lưu mã phiên nguyên văn và ghi lý do thu hồi vào `tblSystemLog`. P0 thành 42 bảng |
| Q58 | Seed năm tổ chức ở §3.3 cần `OrganizationCode` (NN, UX) và `OrganizationName`, docs chưa ghi giá trị. `IsSettlementParty = true` chỉ cho Transerco và Metro (02 §4.1). Bảng `tblOrganization` thuộc domain 02: task nào seed, task đăng nhập hay task mạng lưới? | §3.3, UP-IAM-17 | 23/10/2026 (UNI-13 Q58, Q59b): UNI-13 seed. Mã `FMC`, `SXD`, `STC`, `TRANSERCO`, `METRO`. Tên chính thức: "Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội", "Sở Giao thông Vận tải thành phố Hà Nội", "Sở Tài chính thành phố Hà Nội", "Tổng Công ty Vận tải Hà Nội (Transerco)", "Công ty TNHH MTV Đường sắt Hà Nội (Hanoi Metro)". `IsActive = true` | **Đổi 04/11/2026 (UNI-73, Q102 của srs-08): mã `SXD` thành `SGTVT`, mã nhân viên `SGTVT-00n`, email `sgtvt.*`.**
| Q59 | Seed tài khoản nhân viên cần `tblStaff.StaffCode` (NN, UX) và `FullName` (NN), docs chưa ghi giá trị. Ghi cố định trong seed hay đọc từ `.env` như email và mật khẩu (Q51)? | §3.3, UP-IAM-17 | 23/10/2026 (UNI-13 Q59b): ghi cố định trong seed. `StaffCode` = `<OrganizationCode>-<số thứ tự 3 chữ số>` theo thứ tự dòng ở §3.3 (`FMC-001` đến `FMC-006`, `SXD-001`, `SXD-002`, `STC-001`, `STC-002`, `TRANSERCO-001` đến `003`, `METRO-001` đến `003`). `JobTitle` = cột "Tài khoản seed". `FullName` = chức danh kèm tên ngắn tổ chức (vd "Kế toán Transerco"), không bịa tên người |
| Q44 | Họ tên nhập lúc đăng ký nhưng `tblPassenger` tạo sau OTP. Giữ họ tên ở đâu: (a) client gửi lại kèm request xác minh OTP; (b) thêm cột `DisplayName` trên `tblUserAccount` | UP-IAM-18 | 22/10/2026: "Đăng kí nhập luôn họ tên, email, password để phục vụ cho việc này". Hỏi lại chỗ giữ họ tên: "Màn hình gửi lại" (a) |
| Q46 | `ORG_ADMIN` có được cấp `ORG_ADMIN` cho người khác trong tổ chức mình không | UP-IAM-19, 20 | 22/10/2026: "duyệt" (không, chỉ `SYS_ADMIN`) |
| Q47 | Một hành khách được bao nhiêu phiên cùng lúc | UP-IAM-24 | 22/10/2026: "duyệt" (không giới hạn) |
| Q48 | Nhập đúng OTP đăng ký thì tự đăng nhập luôn, hay quay về màn hình đăng nhập | UP-IAM-18 | 22/10/2026: "duyệt" (tự đăng nhập luôn) |
| Q49 | Đổi hoặc đặt lại mật khẩu có thu hồi mọi phiên đang mở không | UP-IAM-13, 25, 27 | 22/10/2026: "duyệt" (có) |
| Q50 | Giới hạn gửi lại OTP có áp dụng cho `REGISTER` và `RESET_PASSWORD` không | UP-IAM-22 | 22/10/2026: "duyệt" (có) |
| Q51 | Email của tài khoản seed đọc từ `.env` hay ghi cố định trong seed | §3.3 | 22/10/2026: "lấy từ .env" |
| Q52 | `EMAIL_OTP` có được coi ngang `PHONE_OTP` cho nạp ví và mua vé lượt trên app không (03 §4.1). Ảnh hưởng module của Bảo | UP-IAM-18, srs-05 | 22/10/2026: "duyệt" (có) |
| Q53 | Mật khẩu dài tối đa bao nhiêu ký tự (BCrypt chỉ băm 72 byte đầu)? "Ký tự đặc biệt" có phải là mọi ký tự không phải chữ cái và không phải số không? | UP-IAM-28 | 22/10/2026: "duyệt" (tối đa 64; có) |

Quyền `SETTLEMENT:APPROVE` seed với `IsSensitive` (01 §7). P0 không ép MFA riêng cho từng thao tác (§1.4). Nhân viên đã nhập OTP ở mỗi lần đăng nhập (UP-IAM-21). Đây là chỗ lệch có chủ ý so với 08 §4.12 luật 4.

### 5.2 Ngoài phạm vi

- Token làm mới.
- Tài khoản đối tác máy-máy.
- TOTP, SMS.
- Số điện thoại và minh chứng của hành khách: module khác.
