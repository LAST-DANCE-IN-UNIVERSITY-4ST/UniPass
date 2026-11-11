# UNI-76 — SPECS (step 1)

Task: thêm một biến trong `.env`. `true`: nhân viên đăng nhập phải nhập OTP như hiện nay. `false`: nhân viên đăng nhập chỉ bằng email và mật khẩu, không OTP. Đăng ký hành khách giữ nguyên (cần OTP). Mục đích: demo không mất thời gian chờ mail OTP.

## 1. Hiện trạng (đọc từ tài liệu và code)

- Nhân viên đăng nhập hai bước: mật khẩu, rồi OTP `LOGIN` gửi qua email, đúng mã mới tạo phiên (srs-01 UP-IAM-21; `AuthServiceImpl.login` → `startStaffOtp`, trả `otpRequired = true`, chưa có phiên).
- Hành khách đúng mật khẩu thì có phiên ngay (UP-IAM-24, 26; `startPassengerSession`, trả `otpRequired = false` kèm `user`).
- OTP còn dùng ở đăng ký `REGISTER` (UP-IAM-18) và quên mật khẩu `RESET_PASSWORD` (UP-IAM-13). Hai luồng này không thuộc yêu cầu.
- Căn cứ: UP-IAM-21 và `docs/database/can-cu-qd-3680.md` mục 12.8.d ghi OTP mỗi lần đăng nhập của nhân viên là cách đáp ứng xác thực đa nhân tố của QĐ 3680. Tắt OTP là **lệch** khỏi hai dòng này.
- Mọi cấu hình đăng nhập hiện không có giá trị mặc định: thiếu biến thì server không khởi động (`AuthProperties`, srs-01 mục 3 và UNI-13 PLAN §3.2). Biến `AUTH_*` đi qua `.env` → `docker-compose.yml` → `application.properties` → `AuthProperties`.
- Frontend `LoginForm.tsx` đã rẽ nhánh theo `otpRequired`. Nếu backend trả `otpRequired = false` kèm `user` cho nhân viên thì màn hình hiện giờ vào thẳng, chưa cần sửa (cần xác nhận ở bước plan).
- Chưa có schema thay đổi: không thêm, đổi hay bỏ bảng hay cột.

## 2. Câu hỏi

| # | Câu hỏi | Lựa chọn | Answer |
|---|---|---|---|
| Q1 | Tên biến `.env`? | (a) `AUTH_STAFF_LOGIN_OTP_ENABLED` (cùng tiền tố `AUTH_`, map vào `unipass.auth.staff-login-otp-enabled`). (b) tên khác do bạn đặt | (a) `AUTH_STAFF_LOGIN_OTP_ENABLED`. Duyệt 11/11/2026. |
| Q2 | Thiếu biến thì sao? | (a) Không mặc định, thiếu thì server không khởi động, đúng quy ước mọi biến `AUTH_*`. Cả nhóm phải thêm biến vào `.env` của mình sau khi pull. (b) Mặc định `true` (an toàn, giữ hành vi cũ), thiếu biến vẫn chạy | (a) Không mặc định, thiếu thì server không khởi động. Duyệt. |
| Q3 | Căn cứ QĐ 3680 12.8.d và UP-IAM-21 đòi OTP mỗi lần đăng nhập của nhân viên. Tắt OTP là lệch. Ghi nhận thế nào? | (a) Coi `false` là **chế độ demo**, `true` là chế độ chuẩn cho triển khai thật. Ghi vào `docs/database/can-cu-qd-3680.md` (dòng 12.8.d), srs-01 UP-IAM-21 và overview UNI-13, và server in cảnh báo `WARN` mỗi lần khởi động khi `false`. (b) Như (a) nhưng không cảnh báo khi khởi động. (c) Không tắt được, bỏ task | (a) `false` là chế độ demo; ghi vào can-cu-qd-3680, srs-01 UP-IAM-21, overview UNI-13; WARN khi khởi động. Duyệt. |
| Q4 | Phạm vi "nhân viên": áp dụng cho mọi tài khoản `STAFF`, gồm cả `SYS_ADMIN` và `ORG_ADMIN` (UP-IAM-21 nói hai vai trò này cũng đăng nhập OTP)? | (a) Mọi `STAFF`, một biến chung. (b) Chỉ một số vai trò (nêu rõ) | (a) Mọi `STAFF`, một biến chung. Duyệt. |
| Q5 | Khi `false`: đúng mật khẩu thì tạo phiên ngay theo luật phiên nhân viên (cookie phiên, 30 phút không thao tác, 8 giờ tối đa, một phiên mỗi nhân viên, UP-IAM-23). `FailedLoginCount` về 0 ngay ở bước mật khẩu. Khóa 5 lần sai mật khẩu, 15 phút (UP-IAM-12) vẫn áp dụng. `MustChangePassword = true` vẫn ép đổi mật khẩu (UP-IAM-27). Tài khoản `DISABLED` hoặc không `ACTIVE` vẫn bị từ chối như hiện nay. Đúng ý bạn? | (a) Đúng. (b) Khác (nêu rõ) | (a) Đúng. Duyệt. |
| Q6 | Phản hồi `POST /login` khi `false` với nhân viên: trả `otpRequired = false` kèm `user` (cùng dạng hành khách), không đổi cấu trúc `LoginResponse`. Frontend không phải sửa. Chấp nhận? | (a) Chấp nhận. (b) Cần thêm trường mới cho frontend | (a) Chấp nhận. Duyệt. |
| Q7 | `login/verify-otp` và `login/resend-otp` khi `false`: | (a) Giữ nguyên endpoint, chạy bình thường nếu có mã chờ (không ai gọi tới vì bước 1 không phát mã). (b) Từ chối với lỗi rõ ràng khi `false`, tránh dùng một mã `LOGIN` còn sót từ lúc bật. | (b) Từ chối khi `false`. Duyệt. |
| Q8 | Đổi `true` → `false` (hoặc ngược lại) cần khởi động lại server (biến đọc lúc khởi động, như mọi `AUTH_*`). Chấp nhận, hay cần đổi nóng không restart? | (a) Cần restart. (b) Đổi nóng (cần nguồn SRS, đề xuất không làm) | (a) Cần restart. Duyệt. |
| Q9 | `tblMfaFactor.IsVerified` (UP-IAM-21: đúng OTP đầu tiên thì thành true): khi `false` không ai nhập OTP, giữ nguyên `IsVerified` như cũ (không tự đặt true)? Ghi log `tblSystemLog` khi nhân viên vào không OTP: "Staff logged in without OTP (OTP off)". | (a) Giữ nguyên `IsVerified`, có ghi log. (b) Khác | (a) Giữ nguyên `IsVerified`, có ghi log. Duyệt. |
| Q10 | Phạm vi file: backend (`AuthProperties`, `application.properties`, `AuthServiceImpl`), `.env.example` và `docker-compose.yml` (thêm tên biến, không giá trị bí mật), test kịch bản đăng nhập, `docs/api/` nếu mô tả `/login` đổi, tài liệu ở Q3. **Tôi không sửa `.env` thật**: bạn tự thêm biến. Frontend không sửa. Đúng? | (a) Đúng. (b) Thêm | (a) Đúng. Duyệt. |

Đề xuất của UniBot nếu bạn muốn duyệt nhanh: Q1(a), Q2(a), Q3(a), Q4(a), Q5(a), Q6(a), Q7(b), Q8(a), Q9(a), Q10(a). Không dùng làm đáp án cho tới khi bạn ghi vào cột Answer.

## 3. Test (đề xuất, chưa có số liệu khóa)

Task không chạm giá, ví hay phân bổ nên không cần số liệu khóa. Các ca dự kiến (chốt ở bước 2 sau khi có Answer): `true`, nhân viên đúng mật khẩu thì chỉ nhận `otpRequired = true`, chưa có phiên (hành vi hiện tại không đổi); `false`, nhân viên đúng mật khẩu có phiên ngay; `false`, sai mật khẩu vẫn tính lần sai và khóa; `false`, đăng ký hành khách vẫn cần OTP; `false`, quên mật khẩu vẫn cần OTP; `false` với `MustChangePassword`; thiếu biến thì không khởi động (nếu Q2a).

## 4. Đối chiếu spec (mục 6)

| Câu spec | Mã | Test | Kết quả |
|---|---|---|---|
| Q1, Q2 biến `AUTH_STAFF_LOGIN_OTP_ENABLED`, không mặc định | `AuthProperties.staffLoginOtpEnabled`, `application.properties`, `.env.example`, `docker-compose.yml`, `scripts/init-env.mjs` | T11 (T85) | Đạt |
| Q3 cảnh báo khi false | `StaffOtpModeNotice` | Thủ công M1: khởi động server với false, log có dòng WARN `StaffOtpModeNotice` (11/11/2026) | Đạt |
| Q4, Q5, Q6 nhân viên có phiên ngay, khóa, ép đổi mật khẩu | `AuthServiceImpl.login`, `startStaffSessionWithoutOtp` | T1–T5 | Đạt |
| Q7 verify-otp, resend-otp | `AuthServiceImpl.verifyLoginOtp`, `resendLoginOtp` | T6 | Đạt |
| Đăng ký, quên mật khẩu vẫn OTP | không đổi | T7, T8 | Đạt |
| Q9 IsVerified, log | `startStaffSessionWithoutOtp` | T9, T10 | Đạt |
| Q1 hồi quy cờ true | không đổi | T12 (StaffLoginOtpScenarioTest, StaffLoginScenarioTest) | Đạt |

Kết luận: KHỚP SPEC cho code và test đã chạy (97/97). Mục thủ công M1 đã đạt. Còn `.env` thật của mỗi người phải thêm biến.
