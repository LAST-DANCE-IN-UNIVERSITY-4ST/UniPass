# Plan: UNI-52 — Làm lại mẫu email gửi mã OTP

Status: `APPROVED` (auto-advance, covered by approve 1)
Spec: `.vibe/UNI-52/SPECS.md` (APPROVED 29/10/2026)

## 1. Framework

Spring Boot 3.4, Java 21 (`server/`). Không có công thức tiền, không có endpoint mới hay đổi, không migration. Không thêm thư viện: `MimeMessageHelper` thuộc `spring-boot-starter-mail` đã duyệt (SPECS §1.7, §5). Không đụng tới các mốc giá (8.595; giữ/hoàn cước xe buýt; 216.585 + 83.415) vì task không chạm giá, cước hay phân bổ.

## 2. Functions

| Id | Hàm | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|---|
| F1 | `OtpMailTemplate.fromClasspath()` (static) | file `mail/otp.html` trên classpath | `OtpMailTemplate` giữ chuỗi mẫu HTML | Không đọc được file → `UncheckedIOException` lúc tạo bean, máy chủ không khởi động | §1.7 |
| F2 | `OtpMailTemplate.render(String code, OtpPurpose purpose, Duration ttl)` | mã, mục đích, thời hạn | `OtpMail(subject, html, text)` | Không | §1.3, §1.4, §1.7–§1.11 |
| F3 | `MailOtpSender.send(destination, code, purpose)` (sửa thân hàm, giữ chữ ký) | như cũ | gửi một `MimeMessage` multipart (văn bản thuần + HTML), UTF-8, `From` = `MAIL_FROM`, `To` = destination | `MessagingException` khi dựng mail → `MailPreparationException` của Spring (cùng họ `MailException` mà `SimpleMailMessage` đang ném hôm nay) | §1.1, §1.2, §1.5, §1.7 |

Ghi chú thiết kế:

- D1. `OtpMailTemplate` là lớp thuần trong gói `vn.unipass.security` cạnh `MailOtpSender`, không annotation Spring, không log, không đọc đồng hồ. `MailOtpSender` giữ nó ở trường `final` khởi tạo sẵn (`OtpMailTemplate.fromClasspath()`), nên mẫu được đọc một lần lúc tạo bean.
- D2. Câu theo mục đích (SPECS §1.10) nằm trong `OtpMailTemplate` bằng `switch` trên `OtpPurpose`, như hàm `action` hiện có. Thêm mục đích mới mà quên câu thì trình biên dịch báo (switch đầy đủ).
- D3. Chỗ trống trong `otp.html`: `{{subject}}`, `{{intro}}`, `{{code}}`, `{{ttlMinutes}}`, `{{notYou}}`. Mọi giá trị đi qua `escapeHtml` (thay `&`, `<`, `>`, `"`, `'`) trước khi thay vào. Bản văn bản thuần dựng trong Java, không escape.
- D4. Số phút = `ttl.toMinutes()`, như mã hiện tại (SPECS §1.4). `.env` hiện là 3 phút.
- D5. Mã OTP không xuất hiện trong log; dòng log giữ nguyên `"[MailOtpSender.send] {} code mailed"` (SPECS §1.5).
- D6. `MailOtpSender` không phải service nên không ghi `tblSystemLog` (giữ như hôm nay).

## 3. Files

| File | Việc | Spec |
|---|---|---|
| `server/src/main/resources/mail/otp.html` | mới: mẫu HTML, bảng + CSS inline, rộng tối đa 600px, bố cục §1.9 | §1.7, §1.9 |
| `server/src/main/java/vn/unipass/security/OtpMailTemplate.java` | mới: F1, F2, record `OtpMail` lồng trong lớp | §1.7–§1.11 |
| `server/src/main/java/vn/unipass/security/MailOtpSender.java` | sửa: F3, bỏ `SimpleMailMessage` và hàm `action` | §1.1, §1.2, §1.7 |

Không sửa: `OtpSender`, `OtpPurpose`, `OtpServiceImpl`, `AuthServiceImpl`, `AuthProperties`, `application.properties`, `.env.example`, `RecordingOtpSender`, test kịch bản hiện có.

## 4. Tests (thêm ở bước 4)

| File | Loại | Ca |
|---|---|---|
| `server/src/test/java/vn/unipass/security/OtpMailTemplateTest.java` | unit, JUnit 5, không Spring | U1–U6 |
| `server/src/test/java/vn/unipass/security/MailOtpSenderTest.java` | unit, JUnit 5 + Mockito (`spring-boot-starter-test`) cho `JavaMailSender` | U7 |
| Test kịch bản auth hiện có (`server/src/test/java/vn/unipass/auth/*ScenarioTest.java`) | chạy lại, không sửa | T1, T2 |

## 5. API docs

Không có endpoint thêm hay đổi. Không chạy `unipass-api-docs` export cho task này; `scripts/unipass.sh docs` chỉ chạy để xác nhận `check=ok` không đổi nếu môi trường cho phép.

## 6. Overview docs (bước 4, SPECS §1.13)

Không tạo bộ trang UNI-52. Sửa trang UNI-13 có sẵn:

- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-13-dang-nhap.md` — dòng Security ở bảng lớp thiết kế: thêm `OtpMailTemplate`.
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-13-dang-nhap.md` — §3.2: đoạn mẫu email OTP (HTML + văn bản thuần, ba mục đích); §3.4: thêm kết quả U1–U7 của UNI-52.
- `docs/overview/chuong-1-co-so/kien/uni-13-dang-nhap.md` — không đổi.

Không đụng `docs/report/` (task nhỏ, thuộc chức năng đăng nhập đã có).

## 7. Commands

Từ `server/`, sau khi nạp `.env` (cần PostgreSQL và Mailpit đang chạy cho test kịch bản):

- Unit: `.\mvnw.cmd -B "-Dtest=OtpMailTemplateTest,MailOtpSenderTest" test`
- Kịch bản auth: `.\mvnw.cmd -B "-Dtest=*ScenarioTest" test` hoặc cả bộ `.\mvnw.cmd -B test` (tương đương `scripts/unipass.sh test`)
- Xem mail: chạy máy chủ (`scripts/unipass.sh run`), gọi `POST /api/v1/auth/forgot-password` với một email seed, mở Mailpit `http://127.0.0.1:8025`.
