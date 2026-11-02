# Session

- Jira: UNI-52
- Title: Làm lại mẫu email gửi mã OTP (Mailpit)
- Session: 2026-10-29
- Status: done
- Updated: 2026-10-29

## Task

Người dùng (Kiên) giao ngày 29/10/2026 qua UniBot. Thuộc module Chia & Duyệt (đăng nhập, Kiên).

Lời giao: "thực hiện fix template của mail send otp được gửi về mailpit. Hiện tại đã có logic + đã gửi về được mailpit nhưng template thư quá đơn giản bình thường hãy fix chỉnh lại template mail cho chuyên nghiệp hơn".

Xong khi: mail OTP (đăng ký, đăng nhập nhân viên, quên mật khẩu) hiện trong Mailpit với giao diện chuyên nghiệp, vẫn chứa mã 6 số; luồng OTP không đổi (srs-01 UP-IAM-16).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-29 | 1 | opened | Gate `mode: auto`. Mail hiện tại là `SimpleMailMessage` văn bản thuần ở `MailOtpSender`; chưa có test nào cho adapter này |
| 2026-10-29 | 1 | awaiting approval | `SPECS.md` viết xong, 8 câu hỏi (Q1 đến Q8). Chờ trả lời và `approve 1` |
| 2026-10-29 | 1 | answers | "Duyệt Q1-Q8 theo đề xuất". Q8(b) (nhánh) không có đề xuất cụ thể: UniBot không tạo hay đổi nhánh, vẫn ở `feat/update-skills-kienpt` |
| 2026-10-29 | 1 | approved | `approve 1` |
| 2026-10-29 | 2 | auto-advance | covered by approve 1 |
| 2026-10-29 | 2 | plan written | `PLAN.md` (F1 đến F3, D1 đến D6, 3 file production) và `TEST.md` (T1 đến T3, U1 đến U7). Không có câu hỏi mới. Không endpoint, không migration, không thư viện mới |
| 2026-10-29 | 3 | auto-advance | covered by approve 1 |
| 2026-10-29 | 3 | implemented | F1 đến F3: `mail/otp.html` (mới), `OtpMailTemplate` (mới), `MailOtpSender` (sửa). `mvnw compile` sạch. Review tĩnh: R1–R3 Minor/Info, không CRITICAL |
| 2026-10-29 | 4 | auto-advance | covered by approve 1 |
| 2026-10-29 | 4 | env block | `scripts/unipass.sh test` dừng ở dòng 1 vì `.env` có BOM; nạp `.env` trong Git Bash thì MSYS đổi `API_BASE_PATH=/api/v1` thành đường dẫn Windows. Nạp `.env` trong tiến trình PowerShell (không in, không ghi file) thì context dừng vì `.env` không có khóa `FARE_MEDIUM_TOKEN_PEPPER` (UNI-28). UniBot không sửa `.env`. T1, T2 chưa chạy được |
| 2026-10-29 | 4 | unit tests | U1–U7: 11/11 đạt (`OtpMailTemplateTest`, `MailOtpSenderTest`) |
| 2026-10-29 | 4 | preview | 3 mail mẫu gửi qua `MailOtpSender` thật tới Mailpit cục bộ (script nháp ở scratchpad, không nằm trong repo). Tiêu đề, multipart, UTF-8 đúng; HTML check 91,6% |
| 2026-10-29 | 4 | awaiting | Dừng theo quy tắc 7 (môi trường): chờ người dùng chạy `node scripts/init-env.mjs` rồi báo để chạy T1, T2; chờ người dùng xem 3 mail trong Mailpit. Chưa viết overview vì T1, T2 chưa đạt |
| 2026-10-29 | 4 | user | Người dùng gửi `approve 4` khi T1, T2 chưa chạy; đã bổ sung `FARE_MEDIUM_TOKEN_PEPPER` vào `.env`. UniBot chưa nhận `approve 4`, mở lại bước 4 để chạy T1, T2 |
| 2026-10-29 | 4 | verified | T1 lần 2 lỗi 83 ca vì `SEED_WALLET_DEMO=true` (G1, có từ UNI-26). Lần 3 với `SEED_WALLET_DEMO=false` trong tiến trình: 83/83. Cả bộ 382/382. Overview UNI-13 chương 2, 3 cập nhật. `docs/api` không đổi. Review: `KHỚP SPEC`. Lưu ý: các file của task đã ở trạng thái staged trước khi UniBot stage (không do UniBot) |
| 2026-10-29 | 4 | awaiting | Chờ người dùng xác nhận lại `approve 4` sau khi xem kết quả |
| 2026-10-29 | 4 | approved | `approve 4` (sau khi xem kết quả T1, T2, cả bộ và mail trong Mailpit) |
| 2026-10-29 | 5 | opened | Viết `DELIVERY.md`, stage file của task |
| 2026-10-29 | 5 | staged | 7 file của task và cả thư mục `.vibe/UNI-52/` đã stage. Chờ người dùng commit và `approve 5` |
| 2026-10-29 | 5 | done | `approve 5`. Người dùng commit `6e38f30` trên nhánh `feat/UNI-52`. Task đóng. Dòng `done` này chưa nằm trong `6e38f30` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu gửi OTP | `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-16, Q23, Q26, bảng kiểm thử dòng 213–214 | Gửi qua cổng `OtpSender`; bản cài đặt P0 dùng `JavaMailSender`; dev trỏ Mailpit; mail chứa mã 6 số; đổi kênh chỉ viết bản cài đặt mới. Không nói gì về giao diện hay nội dung mail |
| Quy tắc OTP | `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-13-dang-nhap.md` §2.2 | 6 chữ số, hạn 3 phút (từ `.env`), sai 5 lần hủy, ba mục đích; không tiết lộ email có tồn tại hay không |
| Mã hiện có | `server/.../security/MailOtpSender.java`, `domain/auth/OtpSender.java`, `OtpPurpose.java`, `config/AuthProperties.java`, `application.properties` (`MAIL_FROM`, `MAIL_HOST`, `MAIL_PORT`) | Thư văn bản thuần, tiêu đề "UniPass - Mã xác thực <hành động>". Cổng chỉ nhận `destination`, `code`, `purpose` (không có họ tên) |
| Thư viện | `docs/agent/orchestrator.md` bảng approved; `server/pom.xml` | `spring-boot-starter-mail` đã duyệt; nó kéo theo `spring-context-support` có `MimeMessageHelper` (gửi HTML + văn bản thay thế). Không có Thymeleaf/FreeMarker trong `pom.xml`, chưa được duyệt |
| Màu thương hiệu | `.claude/skills/unipass-design-system/SKILL.md` §3 | `--color-primary #07965f`, `--color-primary-dark #006b45`, `--color-page #f6f9f8`, `--color-text #233b3b`, `--color-text-muted #718582` |
| Test hiện có | `server/src/test/.../auth/RecordingOtpSender.java` | Các test kịch bản OTP dùng bản giả; `MailOtpSender` chưa có test |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-boot-starter-mail` (`MimeMessageHelper`) | library | https://docs.spring.io/spring-boot/reference/io/email.html | Không cần, đã duyệt 2026-10-17 | approved |
| Mailpit | tool | https://mailpit.axllent.org/docs/ | Không cần, đã duyệt 2026-10-22 | approved |
| Thymeleaf (template engine) | library | https://www.thymeleaf.org/ | Q1 | chờ trả lời |
