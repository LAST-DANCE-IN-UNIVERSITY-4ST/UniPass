# Delivery: UNI-52

## What landed

Mail OTP (đăng ký, đăng nhập nhân viên, quên mật khẩu) đổi từ thư văn bản thuần sang thư MIME nhiều phần: bản HTML có nhận diện UniPass và bản văn bản thuần thay thế, UTF-8 (SPECS §1.7–§1.11).

- `mail/otp.html`: mẫu HTML, bảng + CSS inline, rộng tối đa 600px, màu token design system; đầu thư "UniPass" + "Vé liên thông giao thông công cộng Hà Nội", mã 6 số cỡ lớn trong khung xanh nhạt, dòng hiệu lực N phút, hộp cảnh báo không chia sẻ mã, chân thư email tự động. Không ảnh, không hotline.
- `OtpMailTemplate`: lớp thuần, dựng tiêu đề, HTML (giá trị được escape) và văn bản thuần; câu riêng theo mục đích đã duyệt ở Q5; số phút từ `AUTH_OTP_TTL`.
- `MailOtpSender`: gửi bằng `MimeMessageHelper` thay cho `SimpleMailMessage`; chữ ký `OtpSender` và luồng OTP không đổi; mã không ghi log.
- Không endpoint, không migration, không thư viện mới, không biến môi trường mới.
- Overview UNI-13: chương 2 §2.4.1 (thêm `OtpMailTemplate`), chương 3 §3.2.4 (mẫu email OTP) và §3.4 (kết quả UNI-52).

## Files to add

- `server/src/main/resources/mail/otp.html` (mới)
- `server/src/main/java/vn/unipass/security/OtpMailTemplate.java` (mới)
- `server/src/main/java/vn/unipass/security/MailOtpSender.java` (sửa)
- `server/src/test/java/vn/unipass/security/OtpMailTemplateTest.java` (mới)
- `server/src/test/java/vn/unipass/security/MailOtpSenderTest.java` (mới)
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-13-dang-nhap.md` (sửa)
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-13-dang-nhap.md` (sửa)
- `.vibe/UNI-52/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`)

Không stage: `.env`, `.cursor/agent-gate.json`.

## Commit message

`UNI-52: send the OTP mail as branded HTML with a plain-text alternative`

## Human does this

1. Review the staged files (`git diff --cached`).
2. Chọn nhánh (Q8b): hiện đang ở `feat/update-skills-kienpt`. Muốn tách riêng thì `git switch -c feat/UNI-52` trước khi commit (file đã stage đi theo).
3. Commit with the message above.
4. Deploy using the steps below.

## Run

Từ `server/`, sau khi nạp `.env`:

- Unit: `.\mvnw.cmd -B "-Dtest=OtpMailTemplateTest,MailOtpSenderTest" test`
- Kịch bản auth: `.\mvnw.cmd -B "-Dtest=**/auth/*ScenarioTest" test` với `SEED_WALLET_DEMO=false` trong tiến trình (xem G1 ở `SPECS.md` §6)
- Cả bộ: `.\mvnw.cmd -B test` (cùng lưu ý trên)
- Container: build lại image server (`docker compose up -d --build server`) để máy chủ trong Docker dùng mẫu mới; xem mail ở Mailpit `http://127.0.0.1:8025`.

## Config

Không có biến mới. Biến liên quan (tên): `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM`, `AUTH_OTP_TTL`. Để chạy test kịch bản: `SEED_WALLET_DEMO` phải là `false` trong tiến trình test; `FARE_MEDIUM_TOKEN_PEPPER` phải có (sinh bằng `node scripts/init-env.mjs`).

## Tests that passed

| Phần | Lệnh | Kết quả |
|---|---|---|
| U1–U7 | `.\mvnw.cmd -B "-Dtest=OtpMailTemplateTest,MailOtpSenderTest" test` | 11/11 đạt |
| T1, T2 | `.\mvnw.cmd -B "-Dtest=**/auth/*ScenarioTest" test` | 83/83 đạt |
| Cả bộ | `.\mvnw.cmd -B test` | 382/382 đạt |
| T3 | 3 mail qua `MailOtpSender` thật tới Mailpit | Tiêu đề UTF-8 đúng, `multipart/alternative` (`text/plain` + `text/html`), HTML check 91,6%; người dùng xác nhận cùng `approve 4` |

Review: `KHỚP SPEC` (`SPECS.md` §6).

## Thay đổi thiết kế cần báo team

Không có (không bảng hay cột nào bị xóa, đổi tên hay di chuyển).

Phát hiện cần báo (không sửa trong UNI-52, chi tiết ở `SPECS.md` §6):

- G1: `SEED_WALLET_DEMO=true` làm 83 test kịch bản auth lỗi khóa ngoại khi dọn `tblPassenger`. Báo Kiên (`AuthScenarioSupport`) và Tuấn Anh (`WalletDemoSeeder`, UNI-26).
- G2: `scripts/unipass.sh test` không chạy trên Windows Git Bash khi `.env` có BOM; MSYS đổi `API_BASE_PATH`.
