# UNI-76 — REVIEW (vòng 1)

Kết luận: `CHƯA CHẠY TEST`

Lý do: không có Blocker hay Major, nhưng ca "WARN khi khởi động với `false`" (SPECS Q3a) chưa có test và Result ghi "Chưa chạy với false" (`.vibe/UNI-76/SPECS.md:41`). Có một ô Result chưa đạt nên không được ghi `KHỚP SPEC`. Chạy tự động 97/97 đạt (`.vibe/UNI-76/TEST.md:24`), không có ca nào hỏng.

## Câu hỏi cho người

Không có câu hỏi CRITICAL mở. Q1 đến Q10 đều có Answer đã duyệt ngày 11/11/2026 (`.vibe/UNI-76/SPECS.md:19-28`). Lưu ý để người nắm: Q3 chấp nhận lệch QĐ 3680 12.8.d ở chế độ demo, đã ghi nhận ở `docs/database/can-cu-qd-3680.md:34`.

## Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa | Loại |
|---|---|---|---|---|---|---|---|
| 1 | Minor | Xác nhận | `server/src/main/java/vn/unipass/service/impl/AuthServiceImpl.java:120-124`, `StaffOtpModeNotice.java:22-27` | SPECS Q3a (WARN mỗi lần khởi động khi `false`) | Hành vi cảnh báo đúng trong mã nhưng không có test tự động nào khẳng định. `TEST.md` không có dòng T-id cho ca này (`TEST.md:7-20`); `SPECS.md:41` ghi "Chưa chạy với false" | Thêm test (ví dụ `OutputCaptureExtension`) hoặc cho người chạy tay một lần và ghi kết quả vào `TEST.md` | Mã |
| 2 | Minor | Xác nhận | `server/src/main/java/vn/unipass/controller/AuthController.java` (mô tả `/login`), `docs/api/chia-duyet.md:128` | PLAN §3 (`/login` mô tả nhánh nhân viên khi tắt OTP) | Diff controller chỉ sửa `verify-otp` và `resend-otp`. Mô tả `/login` vẫn nói nhân viên luôn nhận `otpRequired = true`, không có phiên. Khi `false` thì sai, tài liệu API mâu thuẫn với mã | Thêm câu về nhánh `false` vào `@Operation` của `/login`, xuất lại OpenAPI | Mã |
| 3 | Minor | Xác nhận | `docs/api/chia-duyet.md:371-410` (diff chứa `data.lines[]`, `aiBoardings`, `amountVnd`...) | PLAN §1 dòng `docs/api/` | File export chứa thay đổi không thuộc UNI-76 (trường `SettlementLineResponse`). Có thể do export lấy cả mã chưa commit của task khác. Cần để người xem trước khi stage | Xác nhận thay đổi đó đến từ nhánh nào; nếu không phải UNI-76 thì tách khỏi commit này | Tài liệu |
| 4 | Nit | Xác nhận | `.vibe/UNI-76/PLAN.md:12` so với `server/src/main/java/vn/unipass/config/StaffOtpModeNotice.java:15` | PLAN tên lớp | PLAN ghi `StaffOtpModeLogger`, mã dùng `StaffOtpModeNotice` | Sửa tên trong PLAN | Tài liệu |
| 5 | Nit | Nghi ngờ | `server/src/test/java/vn/unipass/auth/IamSeedScenarioTest.java:180-182` | SPECS Q2a | T85 truyền `--unipass.auth.staff-login-otp-enabled=` (giá trị rỗng) chứ không phải biến thiếu hẳn. Đường lỗi khác (Bean Validation `@NotNull` so với placeholder không giải được). Kết luận "không khởi động" vẫn đúng ở cả hai | Ghi rõ trong `DisplayName` là giá trị rỗng, hoặc thêm ca thiếu hẳn | Mã |
| 6 | Minor | Nghi ngờ | `.vibe/UNI-76/TEST.md:24` | `unipass-backend` (mọi `@SpringBootTest` đọc `AuthProperties`) | Chỉ chạy auth và hai test mail. Các nhóm khác (clearing, fare, network) chưa chạy lại; nền `AuthScenarioSupport` ghim `true` (`AuthScenarioSupport.java:55`) nhưng test nào không kế thừa nó sẽ thiếu `AUTH_STAFF_LOGIN_OTP_ENABLED` trong `.env` của máy khác và có thể không khởi động | Chạy toàn bộ `server` một lần, hoặc xác nhận mọi test Spring kế thừa nền có ghim | Mã |
| 7 | Nit | Xác nhận | `AuthServiceImpl.java:140-146` | UP-IAM-12 | Khi `false`, `verify-otp` vẫn trả `ACCOUNT_LOCKED` hoặc `ACCOUNT_DISABLED` trước khi trả `OTP_NOT_AVAILABLE`, cho người chưa đăng nhập bằng mật khẩu. Đây là hành vi sẵn có khi `true`, không do UNI-76 gây ra, nên chỉ ghi để biết | Không bắt buộc | Mã |

## Kiểm tra các điểm được yêu cầu

- Khóa, ép đổi mật khẩu, `DISABLED` khi `false`: mã giữ nguyên `rejectIfLocked` trước (`AuthServiceImpl.java:108`), kiểm mật khẩu và đếm sai (`:110-118`), rồi `startStaffSessionWithoutOtp` gọi `rejectIfStaffNotActive`, `recordSuccessfulLogin`, `startSession` (`:469-479`). Test T2, T3, T4, T5 bám Q5 (`StaffLoginOtpOffScenarioTest.java:37-82`). Đạt.
- Không bí mật hay giá trị mặc định: `application.properties` dùng `${AUTH_STAFF_LOGIN_OTP_ENABLED}` không fallback; `AuthProperties` dùng `@NotNull Boolean`. `true` trong `.env.example` và `scripts/init-env.mjs` chỉ là giá trị mẫu cho file `.env`, không phải mặc định của server. Đạt.
- `verify-otp` khi `false` trả `OTP_NOT_AVAILABLE` (400) (`AuthServiceImpl.java:143-146`, T6); `resend-otp` không gửi mail và vẫn 200, giữ cam kết Q64b (`:178-181`). Phù hợp Q7(b) theo cách hiểu ở `PLAN.md:26`.
- Q9: `IsVerified` không bị đụng (T9), có log `tblSystemLog` "Staff logged in without OTP" (T10, `AuthServiceImpl.java:476`).
- Đăng ký và quên mật khẩu vẫn cần OTP: T7, T8 đạt, mã không đổi.
- Test dẫn nguồn spec: mỗi `DisplayName` có Q/UP-IAM; `TEST.md` cột Nguồn đầy đủ. Đạt.
- Tài liệu khớp mã: `docs/database/01-iam-rbac.md:418`, `can-cu-qd-3680.md:34`, `srs-01` UP-IAM-21, ba trang overview UNI-13 đều mô tả đúng hành vi. Chỉ lệch ở phát hiện 2 và 4.

## Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| 1 | Nhắc cả nhóm thêm `AUTH_STAFF_LOGIN_OTP_ENABLED` vào `.env` sau khi pull, nếu không server không khởi động (Q2a) | Cách thông báo cho nhóm | Ghi một dòng vào `DELIVERY.md` hoặc ghi chú commit | Nhỏ | Có |
| 2 | Nhắc bật lại `true` trước buổi nộp thật | Quy trình triển khai | Ghi vào `DELIVERY.md` dòng "đặt `true` khi triển khai" | Nhỏ | Có |
