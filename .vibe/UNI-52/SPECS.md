# Spec: UNI-52 — Làm lại mẫu email gửi mã OTP

Status: `APPROVED` (approve 1, 29/10/2026)
Database: không đọc hay ghi bảng nào. Liên quan: `docs/database/01-iam-rbac.md` §4.5 (`tblMfaFactor`, chỉ để biết ba mục đích OTP)
P0: có — srs-01 UP-IAM-16 là P0 (`docs/specs/kien/srs-01-dang-nhap.md` dòng 108)

## 1. Behavior

Chỉ những câu có nguồn. Phần giao diện và nội dung mail chờ Q1 đến Q6.

1.1. Mã được gửi qua cổng `OtpSender`; luồng OTP không biết kênh gửi. Bản cài đặt P0 gửi mail bằng `JavaMailSender`. Muốn đổi kênh thì chỉ viết bản cài đặt mới, không sửa luồng OTP (srs-01 UP-IAM-16). Task này chỉ sửa bản cài đặt mail `MailOtpSender`, không sửa `OtpSender`, `OtpService`, `AuthService`.

1.2. Ở máy dev, SMTP trỏ tới Mailpit; mail chứa mã 6 số hiện trong Mailpit và không ra khỏi máy (srs-01 bảng kiểm thử UP-IAM-16, dòng 213). Host, cổng, địa chỉ gửi đọc từ `.env` (`MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM`; `application.properties` dòng 64–68). Task không đổi biến môi trường.

1.3. Mail có ba mục đích: `REGISTER` (xác minh email đăng ký), `LOGIN` (OTP đăng nhập nhân viên), `RESET_PASSWORD` (quên mật khẩu) (`OtpPurpose.java`; `docs/database/01-iam-rbac.md` §4.5; overview UNI-13 §2.1).

1.4. Thời hạn mã hiển thị trong mail lấy từ `unipass.auth.otp-ttl` (`AuthProperties.otpTtl`), không viết cứng 3 phút (overview UNI-13 §2.2 "hạn 3 phút"; quy tắc `.env` trong `unipass-backend`).

1.5. Mã OTP không được ghi vào log (chú thích hiện có ở `MailOtpSender.send`, UP-IAM-16). Mail không tiết lộ thông tin nào cho biết email có tồn tại trong hệ thống ngoài việc người nhận nhận được mã (overview UNI-13 §2.2, UP-IAM-13, Q68).

1.6. Unit test các luồng OTP vẫn chạy với `OtpSender` giả, không cần máy chủ mail (srs-01 dòng 214). Các test kịch bản hiện có không đổi.

1.7. Mail gửi dạng multipart: một bản HTML và một bản văn bản thuần thay thế, dựng bằng `MimeMessageHelper` của `spring-boot-starter-mail`. Mẫu HTML là file `server/src/main/resources/mail/otp.html` có chỗ trống dạng `{{ten}}`, thay bằng `String.replace` sau khi escape HTML. Không thêm Thymeleaf (Q1).

1.8. Mail chỉ bằng tiếng Việt (Q2). Lời chào chung "Xin chào,"; cổng `OtpSender` giữ nguyên chữ ký (Q3).

1.9. Bố cục (Q4): khung rộng tối đa 600px, bảng + CSS inline; đầu thư nền `#006b45` chữ trắng "UniPass" và dòng phụ "Vé liên thông giao thông công cộng Hà Nội"; thân nền trắng; mã 6 số cỡ chữ lớn, giãn chữ, trong khung nền `#e8f7ef`; dòng "Mã có hiệu lực trong N phút và chỉ dùng được một lần."; hộp cảnh báo "Không chia sẻ mã này với bất kỳ ai, kể cả nhân viên UniPass."; chân thư chữ xám "Đây là email tự động, vui lòng không trả lời." và "© 2026 UniPass". Không dùng ảnh logo.

1.10. Câu theo mục đích (Q5):

| Mục đích | Tiêu đề | Câu mở | Câu "không phải bạn" |
|---|---|---|---|
| `REGISTER` | [UniPass] Mã xác minh đăng ký tài khoản | Cảm ơn bạn đã đăng ký UniPass. Nhập mã dưới đây để xác minh địa chỉ email. | Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi. |
| `LOGIN` | [UniPass] Mã xác thực đăng nhập | Có yêu cầu đăng nhập vào tài khoản nhân viên UniPass của bạn. Nhập mã dưới đây để hoàn tất. | Nếu không phải bạn đăng nhập, mật khẩu của bạn có thể đã bị lộ — hãy đổi mật khẩu ngay. |
| `RESET_PASSWORD` | [UniPass] Mã đặt lại mật khẩu | Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản UniPass của bạn. Nhập mã dưới đây để tiếp tục. | Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi. |

1.11. Không ghi hotline, email hay địa chỉ hỗ trợ (Q6).

1.12. Phần dựng nội dung là lớp thuần `OtpMailTemplate` (mã, mục đích, thời hạn → tiêu đề, HTML, văn bản thuần), unit test không cần Spring. Một test `MailOtpSender` với `JavaMailSender` giả (Mockito) kiểm mail multipart, đúng người nhận. Người dùng xem giao diện trong Mailpit ở bước 4 (Q7).

1.13. Tài liệu: bổ sung trang overview UNI-13 có sẵn, không tạo bộ trang UNI-52 (Q8).

## 2. Out of scope

- Logic OTP: sinh mã, hạn, đếm sai, gửi lại, giới hạn số lần gửi (UP-IAM-13, 22). Không đổi.
- Kênh SMS, email thật qua nhà cung cấp, cấu hình SMTP xác thực/TLS.
- Màn hình frontend nhập mã.
- Mail khác ngoài OTP (thông báo, báo cáo `09`: "designed, not built" theo `CLAUDE.md`).

## 3. Data

Không bảng, không migration. File dự kiến chạm (chờ Q1, Q7 để chốt ở `PLAN.md`):

- `server/src/main/java/vn/unipass/security/MailOtpSender.java` (sửa)
- Mẫu mail mới (lớp Java hoặc file trong `server/src/main/resources/`, tùy Q1)
- Test mới cho phần dựng nội dung mail

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `orchestrator.md` bảng approved; `pom.xml`; Spring Boot email docs | **Cách dựng mail HTML.** (a) Không thêm thư viện: dùng `MimeMessageHelper` (có sẵn trong `spring-boot-starter-mail` đã duyệt), gửi **HTML + bản văn bản thuần thay thế** (multipart), mẫu HTML để ở file `server/src/main/resources/mail/otp.html` với chỗ trống `{{code}}`, `{{ttl}}`…, thay bằng `String.replace` sau khi escape HTML. (b) Thêm Thymeleaf (`spring-boot-starter-thymeleaf`) — thư viện mới, cần duyệt. **Đề xuất (a)**: chỉ có một mẫu, ít biến, không cần engine | Duyệt theo đề xuất (29/10/2026) |
| Q2 | srs-01, overview UNI-13/14 (giao diện vi/en, mặc định vi) | **Ngôn ngữ mail.** Cổng `OtpSender` không biết ngôn ngữ người dùng. (a) Chỉ tiếng Việt. (b) Song ngữ Việt trên, Anh dưới trong cùng một mail. (c) Theo ngôn ngữ người dùng — phải đổi cổng `OtpSender` và luồng OTP, trái 1.1. **Đề xuất (a)** | Duyệt theo đề xuất (29/10/2026) |
| Q3 | `OtpSender.send(destination, code, purpose)` | **Lời chào.** Cổng không có họ tên. (a) Chào chung "Xin chào," — không đổi cổng. (b) Chào theo họ tên — phải đổi chữ ký `OtpSender` và mọi chỗ gọi trong `OtpServiceImpl`, `AuthServiceImpl`, `RecordingOtpSender`. **Đề xuất (a)** | Duyệt theo đề xuất (29/10/2026) |
| Q4 | `MailOtpSender` hiện tại; design system §3 | **Bố cục và nhận diện.** Đề xuất: khung rộng tối đa 600px, bảng + CSS inline (để Gmail/Outlook hiển thị đúng); đầu thư nền xanh `#006b45` chữ trắng "UniPass" + dòng phụ "Vé liên thông giao thông công cộng Hà Nội"; thân nền trắng; **mã 6 số cỡ chữ lớn, giãn chữ, khung viền xanh nhạt `#e8f7ef`** để dễ đọc; dòng "Mã có hiệu lực trong N phút và chỉ dùng được một lần"; hộp cảnh báo "Không chia sẻ mã này với bất kỳ ai, kể cả nhân viên UniPass"; chân thư chữ xám "Đây là email tự động, vui lòng không trả lời." + "© 2026 UniPass". **Không dùng ảnh logo** (không có file logo được duyệt; ảnh ngoài thường bị chặn). Đồng ý bố cục này, hay muốn sửa gì (thêm/bớt dòng, đổi chữ dòng phụ)? | Duyệt theo đề xuất (29/10/2026) |
| Q5 | srs-01 UP-IAM-13, 16, 21; overview UNI-13 §2.1 | **Câu riêng theo mục đích** (đề xuất, cần duyệt câu chữ vì liên quan an toàn tài khoản): <br>• Tiêu đề: `REGISTER` → "[UniPass] Mã xác minh đăng ký tài khoản"; `LOGIN` → "[UniPass] Mã xác thực đăng nhập"; `RESET_PASSWORD` → "[UniPass] Mã đặt lại mật khẩu". <br>• Câu mở: `REGISTER` "Cảm ơn bạn đã đăng ký UniPass. Nhập mã dưới đây để xác minh địa chỉ email."; `LOGIN` "Có yêu cầu đăng nhập vào tài khoản nhân viên UniPass của bạn. Nhập mã dưới đây để hoàn tất."; `RESET_PASSWORD` "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản UniPass của bạn. Nhập mã dưới đây để tiếp tục." <br>• Câu "không phải bạn": `REGISTER`/`RESET_PASSWORD` "Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi."; `LOGIN` "Nếu không phải bạn đăng nhập, mật khẩu của bạn có thể đã bị lộ — hãy đổi mật khẩu ngay." <br>Đồng ý, hay sửa câu nào? | Duyệt theo đề xuất (29/10/2026) |
| Q6 | srs-01 không nhắc | **Thông tin liên hệ hỗ trợ** (hotline, email hỗ trợ, địa chỉ) trong chân thư: repo không có nguồn nào ghi. (a) Không ghi. (b) Ghi — bạn cho nội dung. **Đề xuất (a)**, không tự bịa số điện thoại | Duyệt theo đề xuất (29/10/2026) |
| Q7 | `unipass-unit-test`; srs-01 dòng 213–214 | **Kiểm thử.** Đề xuất: tách phần dựng nội dung thành lớp thuần `OtpMailTemplate` (nhận mã, mục đích, thời hạn → tiêu đề, HTML, văn bản thuần), unit test không cần Spring hay máy chủ mail: mỗi mục đích ra đúng tiêu đề Q5; HTML và văn bản thuần đều chứa mã và số phút; ký tự đặc biệt được escape. Thêm 1 test `MailOtpSender` với `JavaMailSender` giả (Mockito) kiểm mail gửi là multipart có cả HTML và văn bản, đúng người nhận. Phần "nhìn có chuyên nghiệp không" do bạn mở Mailpit (`http://127.0.0.1:8025`) xem bằng mắt ở bước 4. Đồng ý? | Duyệt theo đề xuất (29/10/2026) |
| Q8 | `docs/overview/` (đã có trang UNI-13 cho đăng nhập); git: đang ở nhánh `feat/update-skills-kienpt` | **Tài liệu và nhánh.** (a) Tài liệu: thêm đoạn về mẫu mail vào chương 3 trang `uni-13-dang-nhap.md` có sẵn, hay tạo bộ 3 trang `uni-52-mau-email-otp.md` riêng? Đề xuất: **sửa trang UNI-13** (thay đổi nhỏ, cùng chức năng). (b) Nhánh: tạo `feat/UNI-52` từ `main` như các task trước, hay làm trên nhánh hiện tại? | Duyệt theo đề xuất (29/10/2026). Ghi chú của UniBot: (b) không có đề xuất cụ thể, nên UniBot không tạo hay đổi nhánh; người dùng tự chọn nhánh khi commit |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-boot-starter-mail` (`JavaMailSender`, `MimeMessageHelper`) | library | https://docs.spring.io/spring-boot/reference/io/email.html | Không, đã duyệt 2026-10-17 | approved |
| Mailpit | tool | https://mailpit.axllent.org/docs/ | Không, đã duyệt 2026-10-22 | approved |
| Thymeleaf | library | https://www.thymeleaf.org/ | Q1 | không dùng |

## 6. Đối chiếu spec

Skill: `unipass-review`. Step 1 sets the verdict to `CHƯA CÓ MÃ` and leaves the trace empty. Do not write Đạt before tests have run.

Kết luận: `KHỚP SPEC` (bước 4, 29/10/2026; phần xem bằng mắt của T3 do người dùng xác nhận cùng `approve 4`)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| §1.1 cổng không đổi | `OtpSender` không sửa; `MailOtpSender.send` giữ chữ ký | T1 | Đạt (đọc tĩnh) | Đạt (83/83) |
| §1.2 mail tới Mailpit qua `.env` | `MailOtpSender` dùng `JavaMailSender`, `authProperties.mailFrom()`; không đổi `application.properties` | T3, U7 | Đạt (đọc tĩnh) | Đạt |
| §1.3, §1.10 câu theo mục đích | `OtpMailTemplate.wordingOf` (switch đầy đủ ba mục đích) | U1, U2, U7 | Đạt (đọc tĩnh, chữ khớp bảng §1.10) | Đạt |
| §1.4 thời hạn từ `.env` | `render(..., authProperties.otpTtl())`, `ttl.toMinutes()` | U3, U4 | Đạt (đọc tĩnh) | Đạt |
| §1.5 không log mã | Dòng log chỉ có `purpose` | — (đọc mã; log của lần gửi thử chỉ có `REGISTER/LOGIN/RESET_PASSWORD code mailed`) | Đạt (đọc tĩnh) | Đạt |
| §1.6 test OTP dùng bản giả | `RecordingOtpSender` không đổi | T1 | Đạt (đọc tĩnh) | Đạt |
| §1.7 HTML + văn bản thuần, escape | `MimeMessageHelper(message, true, UTF-8)`, `setText(text, html)`; `escapeHtml` cho mọi chỗ trống | U5, U7, T2, T3 | Đạt (đọc tĩnh) | Đạt |
| §1.8, §1.9, §1.11 bố cục, lời chào, không ảnh, không hotline | `mail/otp.html` | U6, T3 | Đạt (đọc tĩnh) | Đạt (máy kiểm) |
| §1.13 tài liệu | overview UNI-13 chương 2 §2.4.1, chương 3 §3.2.4, §3.4 | — | — | Đã viết |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: một chú thích mỗi hàm có nguồn; constructor injection; không secret; màu lấy từ token design system | Đạt: test không có `if`/vòng lặp/`try` trong thân, số liệu có trích nguồn |
| Logic | Đạt (đọc tĩnh); `.\mvnw.cmd -B -q compile` sạch | Đạt |
| Ca trong TEST.md | Chưa chạy | T1 83/83, T2 đạt, T3 máy kiểm đạt |
| Unit test | Chưa chạy | 11/11 (U1–U7); cả bộ 382/382 |

API: không endpoint thêm hay đổi; `git diff -- docs/api` rỗng. `scripts/unipass.sh docs` không chạy (cần `setsid`, Linux/WSL) và không cần vì không có endpoint đổi. Không đổi rule hay skill nên không cần `sync-claude-rules --check`.

Ghi chú:

- R1 (Minor, chấp nhận): lỗi dựng mail ném `MailPreparationException` (họ `MailException` của Spring), không phải `AppException`. Hôm nay `SimpleMailMessage` cũng ném họ này khi gửi lỗi, nên hành vi với luồng OTP không đổi. Đây là adapter hạ tầng, không phải domain.
- R2 (Minor, chấp nhận): thiếu file mẫu → `IllegalStateException`/`UncheckedIOException` lúc tạo bean, máy chủ không khởi động — đúng ý "thiếu thì dừng" như `.env`.
- R3 (Info): `ttl.toMinutes()` cắt phần giây (90 giây hiện "1 phút"), giữ nguyên như mã cũ (PLAN D4). `.env` hiện 3 phút nên không ảnh hưởng.
- Không có CRITICAL: task không chạm tiền, duyệt, quyền hay trạng thái.
- G1 (phát hiện ngoài phạm vi, không sửa): khi `.env` có `SEED_WALLET_DEMO=true` (giá trị của `.env.example`, UNI-26), `WalletDemoSeeder` tạo hành khách có ví lúc khởi động context test, rồi `AuthScenarioSupport.resetToSeededState` (dòng 115, `delete from tblPassenger`) vỡ khóa ngoại `tblTransitAccount_PassengerId_fkey` → cả 83 test kịch bản auth lỗi. Không do UNI-52. Cách chạy tạm: đặt `SEED_WALLET_DEMO=false` trong tiến trình test. Nên mở task riêng (chủ: Kiên cho `AuthScenarioSupport`, Tuấn Anh cho seeder).
- G2 (phát hiện ngoài phạm vi, không sửa): `scripts/unipass.sh test` trên Windows Git Bash dừng ở dòng 1 nếu `.env` có BOM, và MSYS đổi `API_BASE_PATH=/api/v1` thành đường dẫn Windows.
