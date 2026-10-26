# Spec: UNI-11 — Đăng nhập: admin tổ chức, OTP mỗi lần đăng nhập nhân viên, phiên máy chủ, hành khách đăng ký bằng email

Status: `APPROVED` (22/10/2026, "approve 1")
Database: `docs/database/01-iam-rbac.md`, `docs/database/03-passenger-identity-entitlement.md`, `docs/database/02-organization-network.md` (`tblOrganization.OrganizationType`)
P0: yes. Đăng nhập là nhóm P0 ở `docs/database/00-danh-gia-va-pham-vi.md` §3. Task thêm hai bảng P0 của Spring Session JDBC, `tblUserSession` và `tblUserSession_ATTRIBUTES`, thay `tblRefreshToken` của thiết kế đầy đủ (Q55, Q60). OTP giữ trên `tblMfaFactor` (Q54). Vai trò theo loại tổ chức là hằng số trong service, không thêm bảng (Q56). P0 tổng 42 bảng

Yêu cầu chi tiết nằm ở `docs/specs/kien/srs-01-dang-nhap.md` v0.3. Mục 1 dưới đây tóm tắt và trỏ về mã yêu cầu.

## 1. Behavior

### 1.1 Quản trị tài khoản nhân viên

- `SYS_ADMIN` có toàn quyền quản trị tài khoản ở mọi tổ chức, cấp được `ORG_ADMIN`, và không có quyền nghiệp vụ tiền (Q37, srs-01 UP-IAM-15, UP-IAM-19).
- Mỗi tổ chức seed một `ORG_ADMIN`, mật khẩu đọc từ `.env` (Q37, Q28, srs-01 §3.3).
- `ORG_ADMIN` tạo tài khoản nhân viên cho tổ chức của mình, rồi gán vai trò. Chỉ được gán vai trò thuộc loại tổ chức của nhân viên đó, theo `tblRoleOrganizationType` (Q37, srs-01 UP-IAM-19, UP-IAM-20).
- `ORG_ADMIN` không tự gán vai trò cho mình. `SYS_ADMIN` và `ORG_ADMIN` không giữ vai trò duyệt tiền: `CLEARING_OPERATOR`, `CLEARING_APPROVER`, `REGULATOR_APPROVER`, `OPERATOR_ACCOUNTANT` (Q37, srs-01 UP-IAM-20).
- `AUDITOR` và `SUPPORT_AGENT` thuộc Trung tâm QL&ĐH (Q36).
- Các tài khoản nghiệp vụ ở srs-01 §3.3 vẫn được seed (Q37).
- Admin đặt mật khẩu tạm và bật `MustChangePassword`. Nhân viên phải đổi mật khẩu ở lần đăng nhập đầu (Q38, srs-01 UP-IAM-27).
- Nhân viên đăng nhập bằng email (Q38).
- Không API chưa đăng nhập nào tạo được tài khoản `STAFF` (srs-01 UP-IAM-17).

### 1.2 Đăng nhập nhân viên

- Đăng nhập gồm hai bước: email và mật khẩu, rồi OTP 6 số gửi qua email (Q39, srs-01 UP-IAM-21).
- Mã hết hạn sau 3 phút. Sai 5 lần thì mã bị hủy (Q23).
- Gửi lại mã cách nhau ít nhất 60 giây, tối đa 5 lần trong 15 phút (Q39).
- Nhập sai OTP cũng tính vào `FailedLoginCount`. Sai 5 lần liên tiếp thì khóa tài khoản 15 phút (Q39, Q20, srs-01 UP-IAM-12).
- Mã OTP đang chờ nằm trên `tblMfaFactor` kèm `OtpPurpose`. Mã của mục đích này không dùng được cho mục đích khác. Mỗi tài khoản một mã đang chờ; quên mật khẩu bắt đầu bằng nhập email, rồi mã mới thay mã cũ (Q39, Q54, srs-01 UP-IAM-13, UP-IAM-22).
- Mail đi qua cổng `OtpSender`. Bản dev dùng `JavaMailSender` trỏ tới Mailpit (Q26, srs-01 UP-IAM-16).

### 1.3 Phiên đăng nhập

- Phiên lưu ở máy chủ bằng Spring Session JDBC (`tblUserSession`, `tblUserSession_ATTRIBUTES`). Trình duyệt chỉ giữ mã phiên trong cookie HttpOnly. Thư viện lưu mã phiên nguyên văn; lý do xóa phiên ghi vào `tblSystemLog` (Q40, Q60, srs-01 UP-IAM-14, UP-IAM-23, UP-IAM-25).
- **Nhân viên** (Q40, srs-01 UP-IAM-23):
  - Cookie không đặt hạn, nên đóng trình duyệt là mất phiên.
  - Không thao tác 30 phút thì hết phiên. Tối đa 8 giờ.
  - Mỗi người một phiên. Đăng nhập nơi khác thì phiên cũ bị thu hồi.
- **Hành khách:** cookie sống 30 ngày (Q40, srs-01 UP-IAM-24).
- Đăng xuất thì máy chủ thu hồi phiên ngay. Khóa tài khoản thì mọi phiên của người đó bị thu hồi (Q40, srs-01 UP-IAM-25).
- Các thời hạn đọc từ `.env`. Thiếu biến thì máy chủ không khởi động (cùng cách làm với Q24, srs-01 UP-IAM-14).

### 1.4 Hành khách

- Đăng ký bằng email, mật khẩu và họ tên trên cùng một form (Q29, Q41, Q44). Database không giữ họ tên trước khi xác minh. Request xác minh OTP gồm email, mã và họ tên do màn hình gửi lại (Q44).
- Nhập đúng OTP đăng ký thì tạo phiên luôn (Q48). Hành khách không giới hạn số phiên cùng lúc (Q47).
- `EMAIL_OTP` được coi ngang `PHONE_OTP` cho nạp ví và mua vé lượt trên app (Q52, 03 §4.1).
- Tài khoản tạo ở trạng thái `PENDING`. OTP mục đích `REGISTER` được gửi qua email (srs-01 UP-IAM-18).
- Nhập đúng OTP thì tài khoản sang `ACTIVE`, được gán vai trò `PASSENGER` (người gán là `SYSTEM`), và tạo `tblPassenger` với `VerificationLevel = EMAIL_OTP` (Q41, srs-01 UP-IAM-18).
- Đăng nhập bằng email và mật khẩu, không cần OTP (srs-01 UP-IAM-02, UP-IAM-12).
- Quên mật khẩu: nhận mã qua email, mục đích `RESET_PASSWORD` (srs-01 UP-IAM-13).
- Email là duy nhất trong từng loại tài khoản (`UserType`). Tài khoản `PENDING` quá 24 giờ thì email đó được đăng ký lại. Tài khoản `DISABLED` giữ email (Q42, srs-01 UP-IAM-26).

### 1.5 Mật khẩu

Mọi mật khẩu phải có 8–64 ký tự, gồm chữ hoa, chữ thường, số và ký tự đặc biệt. Ký tự đặc biệt là mọi ký tự không phải chữ cái và không phải chữ số (Q45, Q53, srs-01 UP-IAM-28).

Đặt lại mật khẩu thì thu hồi mọi phiên. Đổi mật khẩu khi đang đăng nhập thì thu hồi mọi phiên khác (Q49, srs-01 UP-IAM-25). Chỉ `SYS_ADMIN` cấp `ORG_ADMIN` (Q46). Giới hạn gửi lại OTP áp cho cả ba mục đích (Q50). Email và mật khẩu tài khoản seed đọc từ `.env` (Q28, Q51). Áp dụng cho mật khẩu hành khách, mật khẩu tạm admin đặt và mật khẩu đổi sau đó.

## 2. Out of scope

- Số điện thoại và minh chứng của hành khách: thuộc module khác (Q43).
- Refresh token và JWT cho người dùng: thay bằng phiên máy chủ (Q40).
- Tài khoản máy-máy. Bảng cấm trùng vai trò `tblRoleConflict` (kiểm bằng điều kiện trong service).
- TOTP và SMS.
- Migration và code: bước 3, sau `approve 2`.

## 3. Data

| Bảng | Đọc hay ghi | Thay đổi |
|---|---|---|
| `tblUserAccount` | Ghi | Unique `(UserType, LoginIdentifier)` thay unique `LoginIdentifier` (Q42) |
| `tblStaff`, `tblUserRole`, `tblRole`, `tblPermission`, `tblRolePermission` | Ghi | Seed thêm vai trò `ORG_ADMIN` và quyền `STAFF:READ`, `STAFF:CREATE`, `STAFF:UPDATE` (Q37) |
| `tblMfaFactor` | Ghi | Giữ `OtpHash`, `OtpExpiresAt`, `OtpFailedCount`. Thêm `OtpPurpose`, `OtpSentAt`, `OtpSendCount`, `OtpSendWindowStartAt`, `UX (UserAccountId, FactorType)` (Q54, 01 §4.5) |
| `tblUserSession`, `tblUserSession_ATTRIBUTES` | Ghi (qua Spring Session JDBC) | Mới trong P0, 01 §4.4. Thay `tblRefreshToken` của thiết kế đầy đủ (Q55, Q60) |
| `tblRoleOrganizationType` | — | Giấy (01 §4.11). P0 dùng hằng số trong service (Q56) |
| `tblPassenger` | Ghi | `VerificationLevel` thêm `EMAIL_OTP` (Q41) |
| `tblOrganization` | Đọc | Lấy `OrganizationType` |

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q37 | 01 §7, srs-01 UP-IAM-15, UP-IAM-17, Q22, Q27 | Có giữ `SYS_ADMIN` toàn cục không, ai tạo `ORG_ADMIN`? Admin tổ chức gán được vai trò nào? Admin có được tự gán, hoặc kiêm vai trò duyệt tiền không? Các tài khoản nghiệp vụ ở §3.3 còn seed không? | "SYS_ADMIN có toàn quyền. Có thể cấp account ORG_ADMIN". Khi được hỏi lại về quyền duyệt tiền: "Câu 1: chọn a" (a = toàn quyền quản trị tài khoản ở mọi tổ chức, không có quyền nghiệp vụ tiền). Tự gán và kiêm vai trò tiền: "Duyệt như đề xuất" (cấm cả hai). Seed tài khoản nghiệp vụ: "Duyệt đề xuất" |
| Q36 | srs-01 §3.3, Q36 | `SUPPORT_AGENT` và `AUDITOR` thuộc tổ chức nào? | "AUDITOR, SUPPORT_AGENT để ở Trung Tâm QL&DH" |
| Q38 | 01 §4.1 `MustChangePassword` | Nhân viên nhận mật khẩu ban đầu thế nào, đăng nhập bằng gì? | Mật khẩu tạm và `MustChangePassword`: "Duyệt". Đăng nhập bằng email: "Duyệt" |
| Q39 | srs-01 §1.4, §5.2, 01 §4.5 | Kênh OTP cho nhân viên? Sai OTP có tính vào `FailedLoginCount` không? Giới hạn gửi lại thế nào? | "Qua OTP email (dùng mailpit ở backend)". Tính sai OTP và giới hạn gửi lại 60 giây, 5 lần trong 15 phút: "Duyệt" |
| Q26 | orchestrator.md dòng 44, srs-01 Q26 | Hiện có cổng nhận mail nào được duyệt chưa? | "hiện tại được approve cổng nào để nhận mail? nếu chưa có thì duyệt mailpit". Repo chưa có cổng nào, nên Mailpit được duyệt |
| Q40 | srs-01 UP-IAM-14, Q21, Q24, Q25 | Phiên dùng session máy chủ hay JWT? Thời hạn bao lâu? Hành khách dùng cơ chế nào? | "Tôi chưa rõ khái niệm này nhưng nhân viên mỗi lần thoát / truy cập lại web phải login lại". Sau khi nghe giải thích: "thực hiện theo đề xuất cách session" (30 phút không thao tác, tối đa 8 giờ, 1 phiên). Hành khách: "session cho hành khách tôi chấp nhận đề xuất" (cookie 30 ngày) |
| Q29 | srs-01 UP-IAM-18, can-cu-qd-3316 §5.3 | Bỏ hẳn số điện thoại để dùng email? | "Số điện thoại được dùng ở bước cập nhật minh chứng .." |
| Q41 | 03 §4.1 | Đăng ký nhập gì? Tạo `tblPassenger` lúc nào? | "Tạo sau khi xác minh OTP duyệt đề xuất" (bắt nhập họ tên, tạo `tblPassenger` sau khi OTP đúng) |
| Q42 | 01 §4.1 `UX (LoginIdentifier)` | Tài khoản `PENDING` quá hạn, tài khoản `DISABLED`, email trùng giữa nhân viên và hành khách xử lý thế nào? | "Duyệt đề xuất" (`PENDING` quá 24 giờ thì được đăng ký lại; `DISABLED` giữ email; duy nhất theo loại tài khoản) |
| Q43 | 03 §4.6, srs-03 | Minh chứng là gì, lưu ở đâu? | "Ngoài phạm vi module này bước minh chứng ở module khác" |
| Q45 | NIST SP 800-63B-4 | Chính sách mật khẩu? | "Tôi bổ sung password có độ dài tối thiểu 8 ký tự bao gồm hoa thường + ký tự đặc biệt + số" |
| Q54 | 01 §4.5 | Mã OTP lưu ở bảng riêng `tblOtpChallenge`, hay trên `tblMfaFactor` (mỗi tài khoản một mã đang chờ, mã mới thay mã cũ)? | Chọn `tblMfaFactor`. Về việc mã đăng nhập bị thay khi quên mật khẩu: "bấm quên mật khẩu thì phải nhập mail rồi mới đến bước lấy mã otp cơ" |
| Q55 | 01 §4.4 | Phiên: (A) bảng `tblUserSession` thay `tblRefreshToken`, hay (B) JWT kèm cột `SessionVersion`? | "Duyệt A" |
| Q60 | 01 §4.4, Spring Session JDBC reference | Phiên: dùng thư viện Spring Session JDBC hay bảng `tblUserSession` tự viết? Thư viện cần 2 bảng, lưu mã phiên nguyên văn, không lưu lý do thu hồi, không có sẵn giới hạn tối đa 8 giờ | "Dùng thư viện" |
| Q80 | srs-01 UP-IAM-26, Q42 | Đăng nhập tách endpoint nhân viên và hành khách hay dùng chung? Email trùng giữa nhân viên và hành khách xử lý thế nào? | "hiện tại api end point đang chia làm 2 cho nhân viên và passender tôi muốn dùng chung api. user là nhân viên thì đăng nhập vào nhân viên / user là khách hàng thì đăng nhập là khách hàng, user là nhân viên không thể dùng để tạo khách hàng với email nhân viên" |
| Q56 | 01 §4.10, §4.11, srs-01 UP-IAM-08 | Ánh xạ vai trò sang loại tổ chức: tạo bảng `tblRoleOrganizationType`, hay hằng số trong service và để bảng trên giấy (như `tblRoleConflict`)? | "theo đề xuất của bạn không thêm bảng" |
| Q57 | `docs/database/00-danh-gia-va-pham-vi.md` §3, `docs/report/00-phan-cong.md`, migration V01–V14 | Người dùng nói P0 có 32 bảng. Danh sách P0 ở 00 §3 trước UNI-11 có 40 bảng (dòng tổng ghi "khoảng 39"; phân công ghi 14 + 13 + 12). Migration V01–V14 tạo 40 bảng: 39 bảng P0 (thiếu `tblMfaFactor`) cộng `tblSystemLog`. Sau UNI-11 là 41 (42 nếu Q56 tạo bảng). Con số 32 lấy từ đâu? | "Do tôi đếm sai / thiếu nên gây nhầm". P0 sau UNI-11 là 41 bảng; 42 sau Q60 (Spring Session JDBC cần 2 bảng) |
| Q44 | 03 §4.1 `FullName` NOT NULL, Q41 | `tblPassenger` chỉ được tạo sau khi OTP đúng, nhưng họ tên nhập ở bước đăng ký. Họ tên được giữ ở đâu trong khoảng giữa? (a) Client gửi lại họ tên kèm request xác minh OTP, không đổi schema. (b) Thêm cột `DisplayName` trên `tblUserAccount` | "Đăng kí nhập luôn họ tên, email, password để phục vụ cho việc này". Hỏi lại chỗ giữ họ tên: "Màn hình gửi lại" |
| Q46 | Q37 | `ORG_ADMIN` có được cấp `ORG_ADMIN` cho người khác trong tổ chức mình không, hay chỉ `SYS_ADMIN` được cấp? | "duyệt" (chỉ `SYS_ADMIN`) |
| Q47 | Q40 | Một hành khách được bao nhiêu phiên cùng lúc (điện thoại và máy tính)? | "duyệt" (không giới hạn) |
| Q48 | srs-01 UP-IAM-18 | Hành khách nhập đúng OTP đăng ký thì tự đăng nhập luôn, hay quay về màn hình đăng nhập? | "duyệt" (tự đăng nhập luôn) |
| Q49 | Q40 | Đổi hoặc đặt lại mật khẩu thì có thu hồi mọi phiên đang mở của tài khoản đó không? | "duyệt" (có) |
| Q50 | Q39 | Giới hạn gửi lại OTP (60 giây, 5 lần trong 15 phút) có áp dụng cho cả OTP đăng ký và OTP quên mật khẩu không? | "duyệt" (có) |
| Q51 | Q28, Q38 | Email của các tài khoản seed lấy ở đâu: đọc từ `.env` cùng mật khẩu, hay ghi cố định trong seed? | "lấy từ .env" |
| Q52 | 03 §4.1 bảng xác thực theo hành động | Nạp ví và mua vé lượt trên app đang cần mức `PHONE_OTP`. Hành khách mới đăng ký chỉ có `EMAIL_OTP`. `EMAIL_OTP` có được coi ngang `PHONE_OTP` không? Câu này ảnh hưởng module của Tuấn Anh | "duyệt" (có) |
| Q53 | Q45, Q32 (BCrypt) | Mật khẩu dài tối đa bao nhiêu ký tự? BCrypt chỉ băm 72 byte đầu, và chữ tiếng Việt có dấu chiếm 2–3 byte. "Ký tự đặc biệt" có phải là mọi ký tự không phải chữ cái và không phải số không? | "duyệt" (tối đa 64; có) |

Chính sách ở Q45 lệch NIST SP 800-63B-4. Bản này yêu cầu tối thiểu 15 ký tự khi mật khẩu dùng một mình (trường hợp đăng nhập của hành khách), và cấm ép quy tắc ghép ký tự. Theo câu trả lời của người dùng, đây là lựa chọn có chủ ý.

## 4a. Phạm vi task và ghi chú bàn giao

Người dùng chốt ngày 22/10/2026: "Task UNI-11 chỉ dừng ở phạm vi cập nhật docs, specs nghiệp vụ cho task khác đọc hiểu và implement sau chưa code gì cả". UNI-11 không có migration, code hay test.

Ghi chú cho task implement sau. Đây là hiện trạng repo ngày 22/10/2026, không phải yêu cầu:

| Hạng mục | Hiện trạng | Việc task code cần làm |
|---|---|---|
| Đăng nhập hiện có | `AuthController`, `AuthServiceImpl`, `JwtService`, `CustomJwtDecoder`, `SecurityConfig` dùng JWT, refresh token, `SessionCreationPolicy.STATELESS`, CSRF tắt. `SecurityUtils` đọc `userId` từ JWT | Thay bằng phiên Spring Session JDBC (srs-01 UP-IAM-14, 23–25). Bật CSRF. `Authentication.getName()` phải trả `UserAccountId` để `PRINCIPAL_NAME` đúng |
| Thư viện | `pom.xml` có `jjwt-*` 0.11.5, không nằm trong bảng đã duyệt của orchestrator. Chưa có `spring-boot-starter-mail` | Bỏ `jjwt`. Thêm `spring-boot-starter-mail` và `spring-session-jdbc` (đã duyệt) |
| Cấu hình | `.env.example` có `JWT_*`, chưa có biến phiên, OTP, SMTP, email và mật khẩu tài khoản seed | Thêm biến theo srs-01 UP-IAM-14, 16, 22, 23, 24, §3.3 |
| Seed | Migration chưa seed tổ chức, vai trò, quyền, tài khoản `SYSTEM` hay nhân viên. `DataSeeder` rỗng | Seed theo srs-01 §3.3. Chờ Q58, Q59 |
| Bảng | `tblMfaFactor` và hai bảng phiên chưa có migration. Bảng phiên lấy từ script PostgreSQL của Spring Session, đổi tên thành `tblUserSession`. `UX_tblUserAccount_LoginIdentifier` đang unique trên toàn bảng | Migration mới theo 01 §4.4, §4.5, `UX (UserType, LoginIdentifier)` |
| Test schema | `SchemaMigrationTest` kiểm phiên bản Flyway hiện tại là `14` | Sửa khi thêm migration |
| Mailpit | Chưa có trong `docker-compose.yml` | Ghim một bản phát hành đã ra ít nhất 2 tuần. Ngày 22/10/2026 các tag gần nhất: v1.31.6 (15/10), v1.31.5 (11/10), v1.31.4 (03/10). Nguồn: https://github.com/axllent/mailpit/tags |
| Skill và rule | `unipass-spring-boot` (`.claude`, `.cursor`) và `.cursor/rules/unipass-spring-boot.mdc` vẫn ghi JWT, `JWT_*` | Sửa trước khi code, nếu không agent sẽ code theo JWT |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Mailpit (`axllent/mailpit`) | tool | https://mailpit.axllent.org/docs/ | Có, 22/10/2026 | Duyệt (Q26) |
| NIST SP 800-63B-4 | standard | https://pages.nist.gov/800-63-4/sp800-63b.html | Có, 22/10/2026 | Tham khảo. Người dùng chọn chính sách khác (Q45) |

Docs đã sửa ở bước 1 theo yêu cầu người dùng:

| File | Thay đổi |
|---|---|
| `docs/specs/kien/srs-01-dang-nhap.md` | v0.3: UP-IAM-12 đến 18 sửa, UP-IAM-19 đến 28 mới, §3.3 seed, §5.1 Q26–Q53 |
| `docs/database/01-iam-rbac.md` | §1, §2, §3, §4.1, §4.5 (OTP có mục đích), §5, §6, §7. §4.4 `tblUserSession` thay `tblRefreshToken`. Mới trên giấy: §4.11 `tblRoleOrganizationType` (Q56) |
| `docs/database/03-passenger-identity-entitlement.md` | `VerificationLevel` thêm `EMAIL_OTP` |
| `docs/database/00-danh-gia-va-pham-vi.md` | Nhóm đăng nhập P0, số bảng |
| `docs/database/README.md` | Số bảng domain 01, các dòng Q20–Q25 |
| `docs/database/can-cu-qd-3680.md` | Điều 12.8.a, 12.8.d, 12.8.e |
| `docs/specs/kien/00-module-chia.md` | Bảng P0, chức năng, Q23, Q26, ngoài phạm vi |
| `docs/report/00-phan-cong.md` | Câu "không code MFA" |
| `docs/agent/orchestrator.md` | Mailpit được duyệt. Phần JWT của resource-server không còn dùng cho người dùng |

## 6. Đối chiếu spec

Skill: `unipass-review`. Step 1 sets the verdict to `CHƯA CÓ MÃ` and leaves the trace empty. Do not write Đạt before tests have run.

Kết luận: `CHƯA CÓ MÃ`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | | |
| Logic | | |
| Ca trong TEST.md | Chưa chạy | |
| Unit test | Chưa chạy | |

Ghi chú:
