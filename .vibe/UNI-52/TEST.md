# Tests: UNI-52

Status: `APPROVED` (auto-advance, covered by approve 1)

Cases below are generated from the spec. Leave Result empty until step 4.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.1, §1.6 | function | Chạy lại các test kịch bản auth hiện có (`*ScenarioTest` trong `vn.unipass.auth`), không sửa | Tất cả đạt như trước; luồng OTP không đổi | **Đạt 83/83** (`.\mvnw.cmd -B "-Dtest=**/auth/*ScenarioTest" test`, 29/10/2026). Lần 1: thiếu `FARE_MEDIUM_TOKEN_PEPPER` trong `.env` (người dùng bổ sung). Lần 2: 83 lỗi ở `AuthScenarioSupport.resetToSeededState` (khóa ngoại `tblTransitAccount` → `tblPassenger`) vì `.env` bật `SEED_WALLET_DEMO=true` (UNI-26). Lần 3: đặt `SEED_WALLET_DEMO=false` chỉ trong tiến trình test, không sửa `.env` hay mã → đạt. Xem G1 ở `SPECS.md` §6 |
| T2 | §1.7 (F1) | function | Khởi động context Spring trong test kịch bản (bean `MailOtpSender` được tạo, đọc `mail/otp.html`) | Context khởi động, không lỗi đọc mẫu | **Đạt** (cùng lần chạy T1: context khởi động 11 lớp test). Cả bộ máy chủ `.\mvnw.cmd -B test`: **382/382 đạt** |
| T3 | §1.2, §1.9, §1.10 | screen | Máy chủ + Mailpit chạy; gọi `forgot-password` với email nhân viên seed | Mailpit có một mail tiêu đề "[UniPass] Mã đặt lại mật khẩu", hiển thị HTML theo bố cục §1.9, mã 6 số; tab Text có bản văn bản thuần. Người dùng xem bằng mắt | **Một phần**: chưa qua HTTP (máy chủ không khởi động được, cùng lý do T1). Đã gửi 3 mail (một mail mỗi mục đích) qua `MailOtpSender` thật + `JavaMailSenderImpl` tới Mailpit `127.0.0.1:1025`. API Mailpit xác nhận: tiêu đề UTF-8 đúng ba câu §1.10; cấu trúc `multipart/mixed` → `related` → `alternative` (`text/plain` + `text/html`, UTF-8); HTML check 91,6%. **Đạt phần máy kiểm.** Phần xem bằng mắt do người dùng xác nhận cùng `approve 4` |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.10 | Mẫu từ classpath; mã `123456`, thời hạn 3 phút | `render` cho từng mục đích (3 dòng tham số: `REGISTER`, `LOGIN`, `RESET_PASSWORD`) | `subject` đúng chữ của bảng §1.10 | SPECS §1.10 (Q5) | Tiêu đề lẫn mục đích, sai chữ đã duyệt |
| U2 | §1.10 | Như U1 | `render` cho từng mục đích (3 dòng) | Cả `html` và `text` chứa câu mở và câu "không phải bạn" của mục đích đó | SPECS §1.10 (Q5) | Câu cảnh báo `LOGIN` bị dùng cho mục đích khác, hoặc bản văn bản thuần thiếu câu |
| U3 | §1.4, §1.7, §1.2 | Mã `123456`, thời hạn 3 phút, `LOGIN` | `render` | `html` và `text` đều chứa `123456` và câu "Mã có hiệu lực trong 3 phút và chỉ dùng được một lần." | SPECS §1.2 (mail chứa mã 6 số), §1.9 (câu hiệu lực), overview UNI-13 §2.2 (3 phút) | Mất mã hoặc câu thời hạn ở một trong hai bản |
| U4 | §1.4 | Thời hạn 5 phút | `render` | Có "trong 5 phút", không có "trong 3 phút" | SPECS §1.4 (không viết cứng) | Viết cứng 3 phút trong mẫu |
| U5 | §1.7 | Mã `<b>&"` (đầu vào giả, để thử escape) | `render` | `html` chứa `&lt;b&gt;&amp;&quot;` và không chứa `<b>&"`; `text` chứa nguyên `<b>&"` | SPECS §1.7 (escape HTML) | Chèn giá trị vào HTML mà không escape |
| U6 | §1.8, §1.9, §1.11 | Mã `123456`, 3 phút, `REGISTER` | `render` | `html` chứa "Xin chào,", "UniPass", "Vé liên thông giao thông công cộng Hà Nội", "Không chia sẻ mã này với bất kỳ ai, kể cả nhân viên UniPass.", "Đây là email tự động, vui lòng không trả lời.", "© 2026 UniPass"; không còn `{{`; không có thẻ `<img` | SPECS §1.8, §1.9 (Q2, Q3, Q4) | Quên thay một chỗ trống, thiếu dòng đã duyệt, thêm ảnh logo |
| U7 | §1.2, §1.7, §1.12 | `JavaMailSender` giả (Mockito) trả `MimeMessage` thật; `MAIL_FROM` = `no-reply@unipass.test` | `MailOtpSender.send("staff@unipass.test", "123456", RESET_PASSWORD)` | Gửi đúng một mail; người nhận `staff@unipass.test`; người gửi `no-reply@unipass.test`; tiêu đề "[UniPass] Mã đặt lại mật khẩu"; nội dung thô có `multipart/alternative`, `text/plain`, `text/html` | SPECS §1.7 (multipart), §1.10 | Chỉ gửi HTML (client không đọc HTML thì trống), sai người nhận, sai tiêu đề |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `OtpMailTemplateTest`, `MailOtpSenderTest` | `.\mvnw.cmd -B "-Dtest=OtpMailTemplateTest,MailOtpSenderTest" test` (từ `server/`, 29/10/2026) | **11/11 đạt**, BUILD SUCCESS | U1 ×3, U2 ×3, U3, U4, U5, U6, U7. Không cần `.env`, không khởi động Spring. Chạy trước T1/T2 vì T1/T2 bị chặn bởi môi trường, không phải vì lỗi |
