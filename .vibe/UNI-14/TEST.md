# Tests: UNI-14

Status: `DRAFT`

Cases below are generated from `SPECS.md` bản 3. Leave Result empty until step 4. Câu tiếng Việt trong cột Expected chép từ `ErrorCode.java` / `ResponseMessage` (nguồn của `message` máy chủ, SPECS §1.1 mục 1) hoặc từ câu trả lời Q15.

## Generated cases

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.1 mục 4 | function | Cookie `XSRF-TOKEN=abc`; gọi một POST | Request có header `X-XSRF-TOKEN: abc`, không gọi `GET /auth/csrf` | Đạt |
| T2 | §1.1 mục 4 | function | Không có cookie `XSRF-TOKEN`; gọi một POST; `GET /auth/csrf` trả `data.token = "xyz"` | Gọi `GET <base>/auth/csrf` trước, rồi POST có header `X-XSRF-TOKEN: xyz` | Đạt |
| T3 | §1.1 mục 1–2 | function | Máy chủ trả 401 `{ code: 401, message: "Email hoặc mật khẩu không chính xác" }` | Ném `ApiError` có `status = 401`, `message = "Email hoặc mật khẩu không chính xác"` | Đạt |
| T4 | §1.1 mục 2 | function | `fetch` ném lỗi mạng | `ApiError` có `status = 0`; `authErrorMessage` trả câu lỗi mạng của ngôn ngữ đang chọn | Đạt |
| T5 | §1.4 mục 18 | function | Store `authenticated`; một API trả 401 | Store về `anonymous`, `user = null`, `notice = "SESSION_ENDED"`; `LoginForm` hiện câu Q15 (4) | Đạt |
| T6 | §1.1 mục 3, §3 | function | `NEXT_PUBLIC_API_BASE_PATH=/api/v1`; gọi từng hàm của `authService` | URL và thân đúng bảng SPECS §3, ví dụ `POST /api/v1/auth/login` thân `{ email, password }`; `POST /api/v1/auth/register/verify-otp` thân `{ email, code, fullName }` | Đạt |
| T7 | §1.2 mục 6–7, §1.4 mục 16 | screen | Form đăng nhập; máy chủ trả `{ otpRequired: false, user: { userType: "PASSENGER", mustChangePassword: false, … } }` | Store `authenticated`; điều hướng tới `/tickets` | Đạt |
| T8 | §1.2 mục 7, §1.3 mục 11, §1.4 mục 16 | screen | Đăng nhập trả `{ otpRequired: true }`; nhập mã `123456`; `login/verify-otp` trả user `STAFF` | Modal OTP mở; gửi `{ email, code: "123456" }`; điều hướng tới `/dashboard` | Đạt |
| T9 | §1.2 mục 8, §1.1 mục 2 | screen | Đăng nhập trả 401 `message = "Email hoặc mật khẩu không chính xác"` | Câu đó hiện trên form; vẫn ở `/login` | Đạt |
| T10 | §1.3 mục 12–13 | screen | Modal OTP vừa mở | Có chữ hiệu lực 3 phút; nút «Gửi lại mã» bị khóa và đếm 60 giây; sau 60 giây bấm được; bấm thì gọi `POST /auth/login/resend-otp` thân `{ email }` (không có `password`) và khóa lại 60 giây | Đạt |
| T11 | §1.4 mục 16, §1.7 | screen | Đăng nhập trả user `mustChangePassword: true` | Điều hướng tới `/change-password` | Đạt |
| T12 | §1.5 mục 21–22 | screen | Modal quên mật khẩu: email → mã đúng → mật khẩu mới `Password@123` | Gọi lần lượt `forgot-password {email}`, `forgot-password/verify-otp {email, code}`, `reset-password {email, code, newPassword}`; Modal đóng; hiện câu báo đổi xong | Đạt |
| T13 | §1.5 mục 21 | screen | Bước 2 quên mật khẩu, máy chủ trả 400 `message = "Mã OTP không đúng"` | Câu đó hiện; vẫn ở bước 2 | Đạt |
| T14 | §1.6 mục 25–26 | screen | Đăng ký: họ tên `Nguyễn Văn A`, email, mật khẩu `Password@123` hai lần → mã `123456`; verify trả user `PASSENGER` | Sang bước 2 sau `register`; `register/verify-otp` thân có `fullName: "Nguyễn Văn A"`; điều hướng tới `/tickets` | Đạt |
| T15 | §1.6 mục 25 | screen | Đăng ký, máy chủ trả 409 `message = "Email đã được đăng ký"` | Câu đó hiện; vẫn ở bước 1 | Đạt |
| T16 | §1.8 mục 30, §1.6 mục 25 | screen | Đăng ký với mật khẩu `password` (không chữ hoa, số, ký tự đặc biệt) | Form báo lỗi tại ô mật khẩu; không gọi `POST /auth/register` | Đạt |
| T17 | §1.7 mục 27 | screen | Đang `passwordChangeRequired`; đổi mật khẩu thành công; `GET /auth/me` sau đó trả user `STAFF`, `mustChangePassword: false` | Gọi `change-password {currentPassword, newPassword}`; điều hướng tới `/dashboard` | Đạt |
| T18 | §1.7 mục 29 | screen | Trên trang đổi mật khẩu, bấm «Đăng xuất» | Gọi `POST /auth/logout`; store `anonymous`; điều hướng tới `/login` | Đạt |
| T19 | §1.4 mục 17, §1.7 mục 28 | screen | (a) `SessionGate guest` khi store `authenticated` (PASSENGER); (b) `SessionGate signedIn` khi store `anonymous` | (a) điều hướng tới `/tickets`; (b) điều hướng tới `/login` | Đạt |
| T20 | §1.4 mục 15, 19 | function | `restoreSession` với `GET /auth/me` trả lần lượt 200 / 401 / 403 | Store lần lượt `authenticated` (có user) / `anonymous` / `passwordChangeRequired` | Đạt |
| T21 | §1.2 mục 10 | screen | (a) `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN` trống; (b) bằng `unipass.local`, bấm `fmc.sys-admin@unipass.local` | (a) không có hộp tài khoản thử nghiệm; (b) hộp có 16 email; ô email = `fmc.sys-admin@unipass.local`, ô mật khẩu trống | Đạt |
| T22 | §1.9 mục 31 | screen | Chuyển ngôn ngữ sang EN trên `/login` | Nhãn form đổi sang tiếng Anh; `check-i18n.mjs` đạt | Đạt |
| T24 | §1.7 mục 29; §6.1 R2 | screen | Trang đổi mật khẩu khi `authenticated`; `POST /auth/logout` trả lỗi mạng | Hiện câu lỗi mạng; vẫn ở trang; store vẫn `authenticated`, `user` còn nguyên; không điều hướng | Đạt |
| T25 | §1.6 mục 26; §6.1 R3 | screen | Đăng ký `fullName = "Nguyễn Văn A"` → bước 2 → bấm «Quay lại sửa email», giữ email, đổi họ tên thành `Nguyễn Văn B` → «Tiếp tục nhập mã» → mã `123456` | Không có ô mật khẩu ở lần thứ hai; `POST /auth/register` chỉ được gọi một lần; `register/verify-otp` gửi `fullName: "Nguyễn Văn B"` | Đạt |
| T26 | §1.1 mục 2 (Q23) | screen | Giao diện EN; đăng nhập trả 400 `message = "Đã vượt số lần gửi mã OTP, vui lòng thử lại sau"` | Hiện câu tiếng Anh của khóa `OTP_SEND_LIMIT_EXCEEDED`, không hiện câu tiếng Việt | Đạt |
| T27 | §1.3 mục 12a (Q24) | screen | Đăng nhập trả 400 `message = "Vui lòng chờ trước khi yêu cầu mã OTP mới"` | Gọi `POST /auth/login/resend-otp` thân `{ email }` (không có `password`); Modal OTP mở cho email vừa nhập; không hiện lỗi trên form | Đạt |
| T28 | §1.3 mục 12a (Q24) | screen | ~~Đăng nhập nhân viên → Modal mở → bấm X → bấm «Nhập mã đã gửi tới …»~~ | **Bỏ 27/10/2026:** người dùng gỡ nút «Nhập mã đã gửi tới …» khỏi `LoginForm.tsx` và đổi Q24 (đăng nhập lại thì gọi `resend-otp`, xem T27) | Bỏ |
| T23 | §1.9 mục 32–33 | function | Toàn bộ mã | `tsc --noEmit`, `npm run lint`, `npm run build`, `check-design-tokens.mjs`, `sync-claude-rules.mjs --check` đạt; không có `any` | Đạt |

### Ca thủ công với backend thật (Q22)

Chạy backend UNI-13 theo `.vibe/UNI-13/DELIVERY.md` §Run, Mailpit, `npm run dev`.

| Id | Spec section | Input | Expected | Result |
|---|---|---|---|---|
| M1 | §1.6 | Đăng ký hành khách mới, lấy mã ở Mailpit | Vào `/tickets` (404 tạm); tải lại trang vẫn đăng nhập (`GET /auth/me` 200) | Đạt (người dùng chạy với backend thật, 27/10/2026: "M1-M4 kết quả như mong đợi") |
| M2 | §1.2, §1.3 | Đăng nhập `fmc.sys-admin@unipass.local` + mật khẩu seed, mã ở Mailpit | Vào `/dashboard` (404 tạm) | Đạt (người dùng chạy với backend thật, 27/10/2026: "M1-M4 kết quả như mong đợi") |
| M3 | §1.5 | Quên mật khẩu của tài khoản M1, mã ở Mailpit, đặt mật khẩu mới, đăng nhập lại bằng mật khẩu mới | Đăng nhập được | Đạt (người dùng chạy với backend thật, 27/10/2026: "M1-M4 kết quả như mong đợi") |
| M4 | §1.4 mục 18; UP-IAM-23 | Đăng nhập cùng một nhân viên ở trình duyệt thứ hai, rồi thao tác ở trình duyệt thứ nhất (tải lại trang) | Trình duyệt thứ nhất về `/login` với câu của Q15 (4) | Đạt (người dùng chạy với backend thật, 27/10/2026: "M1-M4 kết quả như mong đợi") |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.8 mục 30 | mật khẩu `Password@123` | `checkPasswordPolicy` | đạt (danh sách lỗi rỗng) | UNI-13 Q77 ("`Password@123` đạt UP-IAM-28") | chặn nhầm mật khẩu hợp lệ của seed |
| U2 | §1.8 mục 30 | mật khẩu 7 ký tự `Pass@12` và 8 ký tự `Pass@123` | `checkPasswordPolicy` | 7 ký tự bị báo thiếu độ dài; 8 ký tự đạt | UP-IAM-28 "8–64 ký tự" | sai biên dưới (`< 8` thành `<= 8` hoặc ngược lại) |
| U3 | §1.8 mục 30 | mật khẩu 64 và 65 ký tự ASCII đủ bốn loại | `checkPasswordPolicy` | 64 đạt; 65 bị báo quá dài | UP-IAM-28 "8–64 ký tự" | sai biên trên |
| U4 | §1.8 mục 30 | bốn mật khẩu 8+ ký tự, mỗi cái thiếu một loại: chữ hoa / chữ thường / chữ số / ký tự đặc biệt | `checkPasswordPolicy` | mỗi cái bị báo đúng điều kiện còn thiếu | UP-IAM-28 | bỏ sót một loại ký tự |
| U5 | §1.8 mục 30 | `Aa1@` + 30 ký tự `ệ` (34 ký tự, quá 72 byte UTF-8) | `checkPasswordPolicy` | bị báo quá 72 byte dù ≤ 64 ký tự | UNI-13 Q75 "không quá 72 byte UTF-8" | đếm ký tự thay vì byte |
| U6 | §1.4 mục 16 | user `STAFF` / `PASSENGER` với `mustChangePassword: false`; user bất kỳ với `mustChangePassword: true` | `destinationFor` | `/dashboard` / `/tickets` / `/change-password` | Q12 (d), Q19 | đưa người phải đổi mật khẩu vào trang chức năng |
| U7 | §1.2 mục 10 | miền `""` và `unipass.local` | `demoStaffEmails` | `[]`; 16 email, phần tử đầu `fmc.sys-admin@unipass.local`, cuối `metro.operator-staff@unipass.local` | Q17; `StaffSeeder.java` dòng 44, 59 | hiện email sai miền hoặc thiếu tài khoản seed |
| U8 | §1.1 mục 2 | giao diện EN; `ApiError(403, "Tài khoản đang tạm khóa, vui lòng thử lại sau")`; `ApiError(400, "Câu lạ")`; một `Error` thường | `authErrorMessage` | câu đã biết → câu tiếng Anh của `ACCOUNT_LOCKED`; câu lạ → nguyên văn; lỗi thường → câu chung tiếng Anh | Q23 (thay Q14 (a), 27/10/2026); `ErrorCode.ACCOUNT_LOCKED` | hiện tiếng Việt trên giao diện EN, hoặc nuốt mất câu lạ của máy chủ |
| U11 | §1.1 mục 2 | bảng đối chiếu của frontend | so với `server/.../exception/ErrorCode.java` | mọi khóa trong bảng có trong `ErrorCode.java` với đúng câu tiếng Việt | Q23 | backend đổi câu mà frontend không biết, lỗi lại hiện tiếng Việt |
| U9 | §1.3 mục 13 | `useCountdown` sau `restart(60)` | đồng hồ giả chạy 59 rồi 60 giây | còn 1 rồi 0 giây | Q18 (60 giây) | nút gửi lại mở sớm hoặc không bao giờ mở |
| U10 | §1.4 mục 18 | store `authenticated` | `sessionEnded()` rồi `consumeNotice()` | lần đầu `status = anonymous`, `user = null`, `notice = "SESSION_ENDED"` (LoginForm hiện câu Q15 (4) cho mã này, ca T5); sau `consumeNotice` `notice = null` | Q15 (4) | thông báo hết phiên hiện mãi hoặc không hiện |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
| `frontend/tests/unit/auth/passwordPolicy.test.ts` | `npm run test` (= `vitest run`) trong `frontend/` | U1–U5: 10/10 đạt | 27/10/2026 |
| `frontend/tests/unit/auth/destination.test.ts` | như trên | U6: 4/4 đạt | |
| `frontend/tests/unit/auth/demoStaffEmails.test.ts` | như trên | U7: 2/2 đạt | |
| `frontend/tests/unit/auth/authErrorMessage.test.ts` | như trên | U8: 3/3 đạt; U11: 29/29 đạt | U8 viết lại theo Q23 (thay Q14); U11 đọc `server/.../exception/ErrorCode.java` làm oracle |
| `frontend/tests/unit/auth/useCountdown.test.ts` | như trên | U9: 1/1 đạt | Đồng hồ giả của Vitest |
| `frontend/tests/unit/auth/authStore.test.ts` | như trên | U10: 1/1 đạt | |
| Cả bộ (T + U), lần 1 | `npm run test` | 15 file, 60/60 đạt | Trước Q23, Q24 |
| Cả bộ (T + U), lần 2 | `npm run test` | 15 file, 93/93 đạt | Sau Q23, Q24 bản đầu (T26–T28, U8, U11) |
| Cả bộ (T + U), lần 3 | `npm run test` | **15 file, 92/92 đạt** | Sau Q24 sửa (T27 gọi `resend-otp`; T28 bỏ). Kèm `tsc --noEmit`, `lint`, `check-i18n` (136 × 2), `check-design-tokens` (34 file), `next build` đạt |

## Ghi chú chạy bước 4

1. **Bố cục test theo yêu cầu người dùng (27/10/2026)**, thay quy ước «colocate» của rule `unipass-nextjs` trong task này: `frontend/tests/unit/auth/` (hàm, client API, service, store, hook), `frontend/tests/components/auth/` (màn hình), `frontend/tests/e2e/` (README ca thủ công M1–M4, không Playwright theo Q22), `frontend/tests/support/` (`fakeApi.ts` giả `fetch` ở ranh giới mạng, `setup.ts` dọn trạng thái sau mỗi test, giả `matchMedia` cho Ant Design).
2. **Sửa vòng 1:** T25 lỗi. Quay lại bước 1 cùng email vẫn hiện ô mật khẩu, vì `Form.useWatch("email")` không lấy email của đăng ký đang chờ khi form gắn lại. Sửa `RegisterForm.tsx`: theo dõi email bằng state (`onValuesChange`), đặt lại từ đăng ký đang chờ khi bấm «Quay lại sửa email». Chạy lại: đạt. Không đổi giá trị mong đợi nào.
3. **Đổi mã để test được bằng đồng hồ giả:** `useCountdown.ts` tính số giây còn lại từ thời điểm kết thúc (đọc `Date.now()` mỗi giây) thay vì trừ dần từng nhịp. Hành vi theo spec giữ nguyên (3 phút, 60 giây).
4. **Gợi ý mật khẩu (người dùng yêu cầu 27/10/2026):** danh sách dưới ô mật khẩu mới bỏ hai dòng «Tối đa 64 ký tự» và «Không quá 72 byte», còn 5 dòng: ít nhất 8 ký tự, chữ hoa, chữ thường, chữ số, ký tự đặc biệt. Câu chữ giữ như cũ. Form vẫn kiểm giới hạn 64 ký tự và 72 byte (§1.8 mục 30); vượt giới hạn thì báo «Mật khẩu quá dài» (cùng câu `ErrorCode.PASSWORD_TOO_LONG`). T16 không đổi. (Có một bản thử gọn một dòng cùng ngày; người dùng bỏ, trả về danh sách.)
5. **Đổi spec giữa bước 4 (27/10/2026):** Q23 thay Q14, nên U8 viết lại (câu đã biết của máy chủ hiện theo ngôn ngữ giao diện) và thêm U11, T26. Q24 thêm T27, T28. Đây là thay đổi theo câu trả lời mới, không phải sửa giá trị mong đợi cho test đạt.
6. M1–M4 cần backend thật (PostgreSQL, Mailpit, `.env`) nên agent không chạy. Người dùng chạy theo `frontend/tests/e2e/README.md`.
