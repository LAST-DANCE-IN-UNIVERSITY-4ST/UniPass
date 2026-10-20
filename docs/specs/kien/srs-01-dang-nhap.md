# SRS: Đăng nhập và phân quyền

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-01` |
| Phiên bản | 0.3 (19/10/2026, theo câu trả lời trong `.vibe/UNI-13/SPECS.md`) |
| Trạng thái | `DRAFT` |
| Người phụ trách | Kiên. Chuyển từ Tuấn Anh ngày 11/10/2026, xem [module Chia](00-module-chia.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [01-iam-rbac.md](../../database/01-iam-rbac.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói nhân viên vào hệ thống thế nào, và vai trò nào được làm việc gì. Dùng cho Kiên khi viết migration và API đăng nhập.

Phần này nằm trong module Chia vì duyệt bù trừ hai cấp, quyền `SETTLEMENT:APPROVE`, và việc kế toán nhà vận hành chỉ thấy sao kê của tổ chức mình đều là quy tắc phân quyền ([08 §8](../../database/08-revenue-clearing.md)). Hai module còn lại gọi kiểm tra quyền qua giao diện `AuthZ` ở [03-giao-dien-module.md](../architecture/03-giao-dien-module.md).

### 1.2 Phạm vi

Nhân viên đăng nhập bằng định danh và mật khẩu đã băm. Tài khoản nhân viên được seed sẵn lúc triển khai. Hệ thống biết người đó thuộc tổ chức nào và có những quyền nào. Hành khách tự đăng ký tài khoản app. Thiết bị quẹt xác thực bằng token thiết bị, không dùng tài khoản người dùng.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Nhân viên nhà vận hành, Trung tâm QL&ĐH, Sở | Đăng nhập và làm việc trong phạm vi tổ chức của mình |
| Hành khách | Tự đăng ký tài khoản app, đăng nhập, quên mật khẩu |
| Thiết bị AFC (cổng, đầu đọc) | Gửi lần quẹt kèm token thiết bị |
| Job hệ thống | Ghi `CreatedBy` bằng tài khoản `SYSTEM` đã seed |

### 1.4 Giới hạn

Không code trong đợt này: ép MFA theo quyền nhạy cảm, refresh token, tài khoản máy-máy, bảng cấm hai vai trò, adapter gửi SMS thật. Bảng `tblMfaFactor` có code, dùng cho ba việc: OTP khi nhân viên đăng nhập (UP-IAM-20), OTP quên mật khẩu (Q23), và OTP xác minh khi hành khách đăng ký (Q29). Không dùng chứng chỉ mTLS cho thiết bị trong P0 (Q33). Kiểm tra trùng vai trò bằng điều kiện trong service. Không có refresh token nên đăng xuất hoặc token hết hạn thì người dùng phải đăng nhập lại (Q21). Mỗi tài khoản chỉ có một phiên: đăng nhập ở thiết bị khác thì phiên cũ hết hiệu lực (UP-IAM-21).

### 1.5 Định nghĩa

RBAC là phân quyền theo vai trò: gán vai trò cho người, vai trò mang danh sách quyền.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [01-iam-rbac.md](../../database/01-iam-rbac.md) | Bảng và quy tắc |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Bảng P0 |
| [ADR-0001](../architecture/adr/0001-pham-vi-p0.md) | Không code phần để trên giấy |
| [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md) | Điều 12.4, 12.8: phân quyền, tài khoản đặc quyền, khóa tài khoản khi đăng nhập sai nhiều lần |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-IAM-01 | Hệ thống phải lưu một tài khoản đăng nhập với loại `STAFF`, `PASSENGER`, hoặc `SERVICE`. | P0 | 01 §4.1 | Test |
| UP-IAM-02 | Hệ thống phải từ chối đăng nhập khi mật khẩu không khớp bản băm đã lưu. Mật khẩu băm bằng BCrypt (`BCryptPasswordEncoder` có sẵn trong Spring Security), không lưu mật khẩu thô. | P0 | 01 §4.1, Q32 | Test |
| UP-IAM-03 | Hệ thống phải gắn nhân viên với đúng một tổ chức. `StaffId` trùng `UserAccountId`. | P0 | 01 §3, §4 | Test |
| UP-IAM-04 | Hệ thống phải chỉ cho gọi chức năng khi vai trò của người đó có quyền tương ứng. | P0 | 01 §1 | Test |
| UP-IAM-05 | Với vai trò có `DataScope = OWN_ORGANIZATION`, hệ thống phải giới hạn dữ liệu theo tổ chức của nhân viên (`tblStaff.OrganizationId`). Khi gán vai trò loại `ORGANIZATION`, `tblUserRole.OrganizationId` phải bằng `tblStaff.OrganizationId` của người đó, khác thì từ chối gán. | P0 | 01 §2, §4.2, Q34 | Test |
| UP-IAM-06 | Hệ thống phải có sẵn tài khoản `SYSTEM` với định danh seed cố định để mọi cột `CreatedBy` hợp lệ. | P0 | 01 §3 | Xem xét seed |
| UP-IAM-07 | Hệ thống phải xác thực thiết bị quẹt bằng token thiết bị, không bằng tài khoản người dùng. Mỗi thiết bị AFC có một secret riêng. Máy chủ chỉ lưu bản băm. Thiết bị gửi token kèm mỗi lần quẹt. Token sai, thiết bị không `ACTIVE`, hoặc token đã thu hồi thì từ chối lần quẹt. Trang cổng soát vé trong demo là một thiết bị đã đăng ký, không đăng nhập bằng tài khoản. | P0 | 01 §1, domain 02 §4.12, QĐ 3680 Điều 12, Q33 | Test |
| UP-IAM-08 | Hệ thống phải từ chối gán `CLEARING_APPROVER` cho người đang giữ `CLEARING_OPERATOR`, và ngược lại. P0 kiểm bằng điều kiện trong service. | P0 | 01 §4.10, 00 §3 | Test |
| UP-IAM-09 | `AuthZ` chỉ tính vai trò có `ValidFrom ≤ thời điểm gọi` và `ValidTo` trống hoặc sau thời điểm gọi. | P0 | 01 §4.9 | Test |
| UP-IAM-10 | Bước duyệt 1 chỉ nhận người có `CLEARING_APPROVER` và có `tblStaff.OrganizationId` thuộc loại `CLEARING_CENTER`. Bước 2 chỉ nhận người có `REGULATOR_APPROVER` và có `tblStaff.OrganizationId` thuộc loại `REGULATOR`. Có quyền `SETTLEMENT:APPROVE` thôi thì chưa đủ. | P0 | 08 §4.11, §4.12 luật 2, Q15 | Test |
| UP-IAM-11 | Quyền `STATEMENT:CONFIRM` thuộc `OPERATOR_ACCOUNTANT`, với phạm vi `OWN_ORGANIZATION`: chỉ xác nhận hoặc từ chối sao kê của tổ chức mình. | P0 | Q16, srs-08 UP-CLR-13 | Test |
| UP-IAM-12 | Sai mật khẩu 5 lần liên tiếp thì khóa tài khoản 15 phút (`LockedUntil` = lúc khóa + 15 phút). Đang khóa thì từ chối, kể cả khi mật khẩu đúng. Hết giờ thì tự mở. Đăng nhập đúng thì `FailedLoginCount` về 0. | P0 | Q20, QĐ 3680 Điều 12.8.đ | Test |
| UP-IAM-13 | Người dùng yêu cầu quên mật khẩu thì hệ thống sinh mã ngẫu nhiên 6 chữ số, gửi về phương thức xác thực đã đăng ký của tài khoản (`tblMfaFactor`, email hoặc số điện thoại). Mã chỉ lưu bản băm trên `tblMfaFactor`, có hạn 3 phút, dùng được một lần. Nhập sai 5 lần thì mã bị hủy, người dùng phải yêu cầu mã mới. Quên mật khẩu gồm ba bước: (1) yêu cầu mã — câu trả lời luôn giống nhau dù tài khoản có hay không, kể cả khi xin lại trong 60 giây (khi đó không gửi mã mới, mã cũ vẫn dùng được; ứng dụng tự đếm 60 giây); (2) nhập mã, hệ thống xác nhận mã đúng thì trả về token đặt lại, có hạn `PASSWORD_RESET_TOKEN_TTL_MINUTES` (mặc định 10 phút) và chưa đổi mật khẩu; (3) gửi token cùng mật khẩu mới. Token chỉ dùng được một lần; token hết hạn, đã dùng hoặc không phải token đặt lại bị từ chối (401 `RESET_TOKEN_INVALID`). Mật khẩu mới không đạt quy tắc thì token vẫn dùng lại được. Đặt lại thành công thì mở khóa và `FailedLoginCount` về 0. | P0 | Q20, Q23, UNI-13 Q-A51..Q-A54 | Test |
| UP-IAM-16 | Gửi mã đi qua một cổng (port) `OtpSender` của domain. Domain không biết kênh gửi. P0 có một adapter gửi mail bằng `JavaMailSender`. Trong giai đoạn dev, mọi mail OTP gửi tạm về một hộp mail dev cấu hình trong `.env`, để nhóm xác nhận mã, chưa gửi tới địa chỉ thật của người dùng. Muốn thêm email thật hoặc SMS thật thì chỉ viết adapter mới và đổi cấu hình `.env`, không sửa domain hay luồng đặt lại mật khẩu. Có hai adapter theo kênh: `EMAIL_OTP` gửi thư `[EMAIL]`, `SMS_OTP` gửi nội dung tin SMS (không dấu, ≤ 160 ký tự) thành thư `[SMS] <số>`; ở dev cả hai về hộp mail dev. Adapter SMS thật nằm ngoài phạm vi dự án; khi có chỉ thay adapter `SMS_OTP` (UNI-13 Q-A16.2, Q-A32, Q-A33). Hộp mail dev là Mailpit chạy trong `docker compose`: mọi mã OTP (kể cả của tài khoản seed) xem tại `http://localhost:8025` (UNI-13 Q-A28, thay câu «không dùng Mailpit» của Q26). | P0 | Q23, Q-A16.2, Q-A28 | Xem xét, Test |
| UP-IAM-14 | Hệ thống chỉ cấp access token, không có refresh token. Token là JWT, ký bằng `NimbusJwtEncoder` và kiểm bằng `NimbusJwtDecoder` của Spring Security OAuth2 Resource Server (Q31). Khóa ký đặt trong `.env`, không commit. Token sống 15 phút, áp dụng cho cả nhân viên và hành khách. Giá trị này đọc từ biến môi trường (`.env.example` và `.env` đều ghi 15), không viết cứng trong code. Token hết hạn hoặc người dùng đăng xuất thì phải đăng nhập lại. Đăng xuất xóa token ở phía client. Đăng xuất không thu hồi token ở máy chủ; riêng khi tài khoản đăng nhập ở thiết bị khác thì token cũ hết hiệu lực (UP-IAM-21). | P0 | Q21, Q25, Q-A20 | Test |
| UP-IAM-15 | Seed đủ 10 vai trò và ma trận quyền ở 01 §7. Thêm quyền `USER_ROLE:ASSIGN` cho `SYS_ADMIN` để mọi `GrantedBy` có người cấp hợp lệ. `SYS_ADMIN` không có quyền duyệt tiền. | P0 | Q22, 01 §7 | Xem xét seed, Test |
| UP-IAM-17 | Tài khoản `STAFF` của cơ quan nhà nước, đơn vị vận hành hệ thống và đơn vị vận tải chỉ có qua seed lúc triển khai (§3.3). Hệ thống không có API đăng ký công khai cho nhân viên. Không API công khai nào được tạo tài khoản `STAFF` hay gán vai trò nhân viên. Mật khẩu ban đầu của từng tài khoản seed đọc từ `.env` lúc seed, rồi băm như UP-IAM-02. Migration và mã nguồn không chứa mật khẩu hay bản băm của nó. | P0 | Q27, Q28 | Xem xét seed, Test |
| UP-IAM-18 | Hành khách tự đăng ký theo 6 bước: (1) chọn email hoặc số điện thoại; (2) nhập địa chỉ đó và mật khẩu; (3) nhập OTP gửi qua đúng kênh đó (email → `EMAIL_OTP`, số → `SMS_OTP`; ở dev cả hai xem ở Mailpit `[EMAIL]`/`[SMS]`); (4) hoàn thiện hồ sơ: họ tên, ngày sinh bắt buộc, giới tính và ngôn ngữ tùy chọn; (5) tài khoản `ACTIVE`; (6) dùng hệ thống. Định danh đăng nhập là địa chỉ đã chọn (email chữ thường, số E.164 theo dạng di động Việt Nam). Nhập đúng OTP thì tài khoản `ACTIVE`, được gán `PASSENGER` (`GrantedBy` = `SYSTEM`) và đăng nhập được ngay, kể cả khi chưa có hồ sơ; hồ sơ (`tblPassenger`) tạo ở lần lưu đầu và sửa được về sau (`PUT /auth/me/profile`). Email hoặc số đã thuộc tài khoản khác (định danh, phương thức đã liên kết, hoặc trong hồ sơ khác) thì không đăng ký, không liên kết được. Sau khi đăng nhập, hành khách liên kết thêm phương thức còn lại (`POST /auth/me/contacts`), chỉ khi đã xác minh OTP gửi tới địa chỉ đó; liên kết xong đăng nhập được bằng cả hai; liên kết số điện thoại nâng `VerificationLevel` lên `PHONE_OTP`. Mỗi tài khoản một email và một số, cố định khi đã xác minh. Đăng ký không bao giờ tạo tài khoản `STAFF`. | P0 | Q29, 01 §4.1, §4.9, UNI-13 §4.9, §4.10 (Q-A39..Q-A50), Q-A23 | Test |
| UP-IAM-19 | Mật khẩu mới (đăng ký, đặt lại) có ít nhất 8 ký tự, gồm chữ thường, chữ hoa, chữ số và ký tự đặc biệt. Mật khẩu ban đầu của tài khoản seed (`SEED_STAFF_PASSWORD`, `.env.example` ghi `Password@123`) theo cùng quy tắc. | P0 | UNI-13 Q-A12, N2 | Test |
| UP-IAM-20 | Nhân viên đăng nhập hai bước: mật khẩu đúng thì hệ thống gửi OTP 6 chữ số về mail của tài khoản (yếu tố `EMAIL_OTP`), nhập đúng OTP thì mới cấp token. Cùng luật OTP của UP-IAM-13. Nhập sai OTP không tính vào 5 lần sai mật khẩu. Hành khách chỉ dùng OTP khi đăng ký và khi quên mật khẩu; đăng nhập chỉ cần mật khẩu. Mã OTP gắn với mục đích (đăng nhập, đặt lại, đăng ký): mã của mục đích này không dùng được cho mục đích khác. | P0 | UNI-13 Q-A13.2, N4, P9, P13 | Test |
| UP-IAM-21 | Mỗi tài khoản chỉ có một phiên. Đăng nhập thành công ghi `LastLoginAt` và đưa cùng giá trị vào claim `login_at` của token. Request mang token có `login_at` khác `LastLoginAt` bị từ chối 401 với mã `SESSION_REPLACED` và câu «Tài khoản đã đăng nhập ở thiết bị khác». Thiết bị cũ biết ở lần gọi kế tiếp. | P0 | UNI-13 Q-A20, P19 | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole` | Ghi | Có |
| `tblMfaFactor` | Ghi | Có, từ 17/10/2026 (Q23). Dùng cho OTP đăng nhập nhân viên, OTP quên mật khẩu và OTP đăng ký hành khách. Mỗi tài khoản một dòng cho mỗi `FactorType` (UNI-13 P16) |
| Token thiết bị | Đọc | Có (Q33). Bảng lưu chưa chốt (Q35) |
| Refresh token, service client, role conflict | — | Giấy |

Cột thêm vào `tblMfaFactor` so với 01 §4.5: `Destination` (email hoặc số E.164 để gửi mã), `OtpHash`, `OtpExpiresAt`, `OtpFailedCount`.

### 3.2 Thuộc tính chất lượng

Định danh đăng nhập chuẩn hóa được, và được phép đổi. Định danh đó không phải khóa chính.

### 3.3 Dữ liệu seed lúc triển khai

Theo câu trả lời ngày 17/10/2026 (Q27). Vai trò của từng tài khoản lấy theo cột "Chủ thể" ở 01 §7.

| Tổ chức | `OrganizationType` | Tài khoản seed | Vai trò |
|---|---|---|---|
| Trung tâm Quản lý và Điều hành giao thông (FMC, Cấp 5) | `CLEARING_CENTER` | Quản trị hệ thống | `SYS_ADMIN` |
| | | Người lập kỳ | `CLEARING_OPERATOR` |
| | | Người duyệt bước 1 (người khác người lập, UP-IAM-08) | `CLEARING_APPROVER` |
| | | Chăm sóc khách hàng (Q30, Q36) | `SUPPORT_AGENT` |
| | | Kiểm toán (Q30, Q36) | `AUDITOR` |
| Sở Xây dựng (trước đây Sở Giao thông vận tải trong QĐ 3680) | `REGULATOR` | Người duyệt bước 2 | `REGULATOR_APPROVER` |
| Sở Tài chính | `FINANCE_AUTHORITY` | Cán bộ xem trợ giá | `FINANCE_VIEWER` |
| Transerco | `BUS_OPERATOR` | Kế toán | `OPERATOR_ACCOUNTANT` |
| | | Nhân viên quầy (Q30) | `OPERATOR_STAFF` |
| Đơn vị vận hành đường sắt đô thị (Metro) | `METRO_OPERATOR` | Kế toán | `OPERATOR_ACCOUNTANT` |
| | | Nhân viên quầy, ga (Q30) | `OPERATOR_STAFF` |

`PASSENGER` không có tài khoản seed: hành khách tự đăng ký (UP-IAM-18). Mật khẩu ban đầu của từng tài khoản đọc từ `.env` (Q28).

`RoleScopeType` khi seed 10 vai trò: `OPERATOR_STAFF` và `OPERATOR_ACCOUNTANT` là `ORGANIZATION` (gán phải kèm tổ chức, UP-IAM-05). Tám vai trò còn lại là `GLOBAL`.

Mỗi tài khoản seed có một dòng `tblStaff` và một dòng `tblMfaFactor` `EMAIL_OTP` (OTP đăng nhập UP-IAM-20 và quên mật khẩu UP-IAM-13). Cùng với tài khoản `SYSTEM` (UP-IAM-06: `UserType = SERVICE`, `LoginIdentifier = system`, `Status = DISABLED`, không có mật khẩu nên không đăng nhập được).

Mã tổ chức, định danh và tên tài khoản seed (UNI-13 P2, P3; ghi cố định trong code, Q-A18):

| Mã tổ chức | Tên | Tài khoản (email, cũng là định danh đăng nhập) |
|---|---|---|
| `FMC` | Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội | `sysadmin.fmc@`, `clearing.operator.fmc@`, `clearing.approver.fmc@`, `support.agent.fmc@`, `auditor.fmc@` |
| `SXD_HN` | Sở Xây dựng thành phố Hà Nội | `regulator.approver.sxd@` |
| `STC_HN` | Sở Tài chính thành phố Hà Nội | `finance.viewer.stc@` |
| `TRANSERCO` | Tổng Công ty Vận tải Hà Nội | `accountant.transerco@`, `staff.transerco@` |
| `HANOI_METRO` | Công ty TNHH Một thành viên Đường sắt Hà Nội | `accountant.metro@`, `staff.metro@` |

Mọi tài khoản dùng đuôi `unipass.test` (tên miền dự trữ RFC 2606). `IsSettlementParty = true` chỉ ở `TRANSERCO` và `HANOI_METRO`.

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
| UP-IAM-12 | Nhập đúng sau khi hết 15 phút khóa | Đăng nhập được, `FailedLoginCount` = 0 |
| UP-IAM-13 | Tài khoản đang khóa đặt lại mật khẩu bằng OTP đúng | Mở khóa, đăng nhập được bằng mật khẩu mới |
| UP-IAM-13 | Nhập mã đúng sau 3 phút | Bị từ chối |
| UP-IAM-13 | Nhập sai 5 lần, rồi nhập mã đúng | Bị từ chối, phải yêu cầu mã mới |
| UP-IAM-13 | Dùng lại mã đã đặt lại mật khẩu thành công | Bị từ chối |
| UP-IAM-13 | Nhập mã đúng ở bước 2 | Nhận token đặt lại, mật khẩu chưa đổi |
| UP-IAM-13 | Xin lại mã trong 60 giây, và xin mã cho định danh không có | Cùng câu trả lời 202; không gửi mã mới |
| UP-IAM-13 | Dùng lại token đặt lại đã đổi mật khẩu thành công, hoặc token quá hạn | Bị từ chối, phải làm lại từ bước 1 |
| UP-IAM-16 | Yêu cầu quên mật khẩu trên máy dev | Mail chứa mã 6 số đến hộp mail dev ghi trong `.env`, không đến `Destination` của người dùng |
| UP-IAM-16 | Unit test luồng đặt lại mật khẩu với `OtpSender` giả | Chạy không cần máy chủ mail |
| UP-IAM-14 | Gọi API bằng token đã quá 15 phút | Bị từ chối, phải đăng nhập lại |
| UP-IAM-14 | Đổi biến thời hạn trong `.env` rồi khởi động lại | Token mới sống theo giá trị mới, không cần sửa code |
| UP-IAM-14 | Đăng xuất rồi mở lại màn hình | Phải đăng nhập lại |
| UP-IAM-15 | `SYS_ADMIN` gọi API duyệt bù trừ | Bị từ chối |
| UP-IAM-17 | Sau khi triển khai trên DB trống | Có đủ các tài khoản và vai trò ở §3.3, đăng nhập được |
| UP-IAM-17 | Gọi API đăng ký công khai để tạo tài khoản `STAFF` hoặc xin vai trò nhân viên | Bị từ chối |
| UP-IAM-17 | Tìm mật khẩu hoặc bản băm trong migration và mã nguồn | Không có |
| UP-IAM-02 | Xem `PasswordHash` sau khi seed hoặc đăng ký | Là chuỗi BCrypt, không phải mật khẩu thô |
| UP-IAM-05 | Gán `OPERATOR_ACCOUNTANT` của Metro cho kế toán thuộc Transerco | Bị từ chối |
| UP-IAM-07 | Gửi lần quẹt với token thiết bị sai, hoặc không có token | Bị từ chối |
| UP-IAM-07 | Gửi lần quẹt từ thiết bị `RETIRED` với token đúng | Bị từ chối |
| UP-IAM-18 | Hành khách tự đăng ký theo 6 bước: (1) chọn email hoặc số điện thoại; (2) nhập địa chỉ đó và mật khẩu; (3) nhập OTP gửi qua đúng kênh đó (email → `EMAIL_OTP`, số → `SMS_OTP`; ở dev cả hai xem ở Mailpit `[EMAIL]`/`[SMS]`); (4) hoàn thiện hồ sơ: họ tên, ngày sinh bắt buộc, giới tính và ngôn ngữ tùy chọn; (5) tài khoản `ACTIVE`; (6) dùng hệ thống. Định danh đăng nhập là địa chỉ đã chọn (email chữ thường, số E.164 theo dạng di động Việt Nam). Nhập đúng OTP thì tài khoản `ACTIVE`, được gán `PASSENGER` (`GrantedBy` = `SYSTEM`) và đăng nhập được ngay, kể cả khi chưa có hồ sơ; hồ sơ (`tblPassenger`) tạo ở lần lưu đầu và sửa được về sau (`PUT /auth/me/profile`). Email hoặc số đã thuộc tài khoản khác (định danh, phương thức đã liên kết, hoặc trong hồ sơ khác) thì không đăng ký, không liên kết được. Sau khi đăng nhập, hành khách liên kết thêm phương thức còn lại (`POST /auth/me/contacts`), chỉ khi đã xác minh OTP gửi tới địa chỉ đó; liên kết xong đăng nhập được bằng cả hai; liên kết số điện thoại nâng `VerificationLevel` lên `PHONE_OTP`. Mỗi tài khoản một email và một số, cố định khi đã xác minh. Đăng ký không bao giờ tạo tài khoản `STAFF`. | P0 | Q29, 01 §4.1, §4.9, UNI-13 §4.9, §4.10 (Q-A39..Q-A50), Q-A23 | Test |
| UP-IAM-18 | Hành khách tự đăng ký theo 6 bước: (1) chọn email hoặc số điện thoại; (2) nhập địa chỉ đó và mật khẩu; (3) nhập OTP gửi qua đúng kênh đó (email → `EMAIL_OTP`, số → `SMS_OTP`; ở dev cả hai xem ở Mailpit `[EMAIL]`/`[SMS]`); (4) hoàn thiện hồ sơ: họ tên, ngày sinh bắt buộc, giới tính và ngôn ngữ tùy chọn; (5) tài khoản `ACTIVE`; (6) dùng hệ thống. Định danh đăng nhập là địa chỉ đã chọn (email chữ thường, số E.164 theo dạng di động Việt Nam). Nhập đúng OTP thì tài khoản `ACTIVE`, được gán `PASSENGER` (`GrantedBy` = `SYSTEM`) và đăng nhập được ngay, kể cả khi chưa có hồ sơ; hồ sơ (`tblPassenger`) tạo ở lần lưu đầu và sửa được về sau (`PUT /auth/me/profile`). Email hoặc số đã thuộc tài khoản khác (định danh, phương thức đã liên kết, hoặc trong hồ sơ khác) thì không đăng ký, không liên kết được. Sau khi đăng nhập, hành khách liên kết thêm phương thức còn lại (`POST /auth/me/contacts`), chỉ khi đã xác minh OTP gửi tới địa chỉ đó; liên kết xong đăng nhập được bằng cả hai; liên kết số điện thoại nâng `VerificationLevel` lên `PHONE_OTP`. Mỗi tài khoản một email và một số, cố định khi đã xác minh. Đăng ký không bao giờ tạo tài khoản `STAFF`. | P0 | Q29, 01 §4.1, §4.9, UNI-13 §4.9, §4.10 (Q-A39..Q-A50), Q-A23 | Test |
| UP-IAM-19 | Đặt mật khẩu `Password123` (thiếu ký tự đặc biệt) hoặc 7 ký tự | Bị từ chối |
| UP-IAM-20 | Nhân viên nhập đúng mật khẩu | Chưa có token; mã OTP đến hộp mail dev; nhập đúng mã thì có token |
| UP-IAM-20 | Hành khách nhập đúng mật khẩu | Có token ngay, không gửi OTP |
| UP-IAM-21 | Đăng nhập ở thiết bị A, rồi ở thiết bị B, rồi A gọi API | A bị từ chối 401 `SESSION_REPLACED` |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

Không có câu hỏi Q1–Q10 nào thuộc riêng phần đăng nhập. Thiếu quy tắc thì hỏi, không tự thêm.

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q12 | Seed có mấy tổ chức | UP-IAM-10 cần ít nhất một `CLEARING_CENTER` và một `REGULATOR` | 17/10/2026: năm tổ chức ở §3.3: Trung tâm QL&ĐH, Sở Xây dựng, Sở Tài chính, Transerco, Metro |
| Q27 | Tài khoản nhân viên tạo thế nào | UP-IAM-17 | 17/10/2026: seed sẵn lúc triển khai, không cho tự đăng ký công khai |
| Q28 | Mật khẩu ban đầu của tài khoản seed lấy ở đâu | UP-IAM-17 | 17/10/2026: đọc từ `.env` lúc seed |
| Q29 | Hành khách có tự đăng ký tài khoản app không | UP-IAM-18 | 17/10/2026: có, hành khách tự đăng ký |
| Q30 | Vai trò `OPERATOR_STAFF`, `SUPPORT_AGENT`, `AUDITOR` có seed tài khoản không | §3.3 | 17/10/2026: có |
| Q31 | Thư viện cấp và kiểm token | UP-IAM-14 | 17/10/2026: `spring-boot-starter-security` và `spring-boot-starter-oauth2-resource-server` (Nimbus JOSE), đã ghi vào bảng đã duyệt của orchestrator |
| Q32 | Băm mật khẩu | UP-IAM-02 | 17/10/2026: BCrypt có sẵn trong Spring Security, không thêm BouncyCastle. 01 §4.1 đổi từ Argon2id sang BCrypt |
| Q33 | Trang cổng soát vé xác thực bằng tài khoản hay chứng chỉ | UP-IAM-07 | 17/10/2026: thiết bị xác thực bằng token thiết bị, không bằng tài khoản người dùng. mTLS bằng chứng chỉ chỉ mô tả trên giấy |
| Q34 | Phạm vi tổ chức lấy từ `tblUserRole` hay `tblStaff` | UP-IAM-05, 10 | 17/10/2026: lấy từ `tblStaff.OrganizationId` |
| Q35 | Lưu bản băm token thiết bị ở đâu. Đề xuất: đưa `tblDeviceCredential` (domain 02 §4.12) vào P0, thêm cột băm secret cạnh `CertThumbprint`, giữ `ValidFrom/ValidTo` và `REVOKED` để xoay vòng và thu hồi. Bảng này thuộc module Đo nên cần chủ module đồng ý | UP-IAM-07, danh sách P0 | |
| Q36 | Tổ chức của `SUPPORT_AGENT` và `AUDITOR`. Tạm đặt ở Trung tâm QL&ĐH. Kiểm toán thường độc lập với đơn vị lập kỳ | §3.3 | 19/10/2026 (UNI-13 Q-A3): ghi tạm ở Trung tâm QL&ĐH |
| Q20 | Sai mật khẩu mấy lần thì khóa, khóa bao lâu | UP-IAM-12, 13 | 17/10/2026: 5 lần liên tiếp, khóa 15 phút, tự mở hoặc đặt lại mật khẩu bằng OTP. Nằm dưới trần 100 lần của NIST SP 800-63B |
| Q21 | Phiên đăng nhập (access token) sống bao lâu | UP-IAM-14 | 17/10/2026: thời hạn đặt trong `.env`. Không có refresh token. Đăng xuất hoặc token hết hạn thì đăng nhập lại |
| Q22 | Seed những vai trò nào và ai được gán vai trò | UP-IAM-15 | 17/10/2026: đủ 10 vai trò của 01 §7, `SYS_ADMIN` có `USER_ROLE:ASSIGN` |
| Q23 | OTP quên mật khẩu | UP-IAM-13, 16 | 17/10/2026: sinh 6 chữ số, gửi về phương thức xác thực đã đăng ký, rồi đặt mật khẩu mới. Lưu trên `tblMfaFactor` (đưa vào P0). Hạn 3 phút, sai 5 lần thì hủy. Gửi qua mail dev, thiết kế để sau này thay bằng mail thật hoặc SMS dễ dàng |
| Q26 | Công cụ cho adapter mail dev | UP-IAM-16 | 17/10/2026: dùng `spring-boot-starter-mail` (`JavaMailSender`), đã ghi vào bảng đã duyệt của orchestrator. Không dùng Mailpit (19/10/2026, UNI-13 Q-A28: đổi sang dùng Mailpit làm hộp mail dev). SMTP cấu hình bằng `spring.mail.*`, giá trị lấy từ `.env`. Giai đoạn dev gửi tạm mọi OTP về một hộp mail dev để xác nhận. Địa chỉ và tài khoản SMTP của hộp mail đó ghi trong `.env`, không commit |
| Q24 | Thời hạn token nhân viên và hành khách | UP-IAM-14 | 17/10/2026: 15 phút cho cả hai, ghi trong `.env.example` và `.env`. Code không có số mặc định. Thiếu biến thì máy chủ không khởi động |
| Q25 | Đăng xuất có thu hồi token ở máy chủ không | UP-IAM-14 | 17/10/2026: không thu hồi. Đăng xuất chỉ xóa token ở client. Rủi ro chấp nhận: token bị lộ vẫn dùng được đến lúc hết hạn, nên thời hạn ở Q24 càng ngắn càng an toàn |

Quyền `SETTLEMENT:APPROVE` seed với `IsSensitive` (01 §7). P0 không ép MFA (§1.4). Đây là chỗ lệch có chủ ý so với 08 §4.12 luật 4.

### 5.2 Ngoài phạm vi

Đăng nhập nhiều bước. Token làm mới. Tài khoản đối tác máy-máy.
