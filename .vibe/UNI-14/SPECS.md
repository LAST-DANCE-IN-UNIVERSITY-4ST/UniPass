# Spec: UNI-14 — Frontend đăng nhập (Next.js) theo backend UNI-13

Status: `APPROVED` (bản 3, 27/10/2026, "Đồng ý đề xuất + approve 1"; Q21 "Duyệt". Bản 1–2 ở branch `backup-fe` viết theo API UNI-13 cũ, không còn đúng)
Database: `docs/database/01-iam-rbac.md` (frontend không đọc bảng; dữ liệu đi qua API)
Backend: `server/src/main/java/vn/unipass/controller/AuthController.java`, `docs/api/chia-duyet.md`, `.vibe/UNI-13/SPECS.md`, `.vibe/UNI-13/DELIVERY.md`
P0: yes (nhóm đăng nhập, `docs/database/00-danh-gia-va-pham-vi.md` §3). Không có tiền, cước hay phân bổ trong task này

Ký hiệu: `AC` = `AuthController.java`, `EC` = `ErrorCode.java`, `API` = `docs/api/chia-duyet.md`.

## 1. Behavior

### 1.1 Gọi API

1. Mọi phản hồi có dạng `{ code, message, data? }`; `code` bằng HTTP status; `message` là câu tiếng Việt lấy từ `ResponseMessage` hoặc `ErrorCode` (`ApiResponse.java`; `API` dòng 7). Body lỗi chỉ có `code` và `message` (`GlobalExceptionHandler.java`, `RestSecurityErrorHandler.java`).
2. Lỗi từ máy chủ: frontend tra `message` trong bảng đối chiếu với các câu của `ErrorCode.java` (nhóm chung và nhóm AUTH) rồi hiện câu i18n theo ngôn ngữ đang chọn; câu không có trong bảng thì hiện nguyên văn. Lỗi mạng, phản hồi không đọc được và lỗi kiểm ở form có bản vi/en (Q23, thay Q14).
3. Trình duyệt gọi cùng gốc `<API_BASE_PATH>/auth/...` (dev `/api/v1`); `next.config.ts` dùng `rewrites` chuyển tới `${API_URL}<API_BASE_PATH>/...`. `API_URL` và tiền tố đọc từ `frontend/.env.local`, không có giá trị mặc định; thiếu thì dừng (Q13; `.vibe/UNI-13/DELIVERY.md` §Merge develop).
4. Trước request POST, frontend cần token CSRF: đọc cookie `XSRF-TOKEN`; chưa có thì gọi `GET /auth/csrf` trước. Mọi POST gửi header `X-XSRF-TOKEN` (`.vibe/UNI-13/DELIVERY.md` §Run 5; `AC` dòng 224–236; UNI-13 Q73).
5. Đăng nhập dùng cookie phiên `SESSION` HttpOnly do máy chủ đặt; frontend không giữ token đăng nhập (srs-01 UP-IAM-14; `SessionConfig.java`).

### 1.2 Đăng nhập (`/login`)

6. Một form chung cho nhân viên và hành khách, không chia Tab: `email`, `password`; gửi `POST /auth/login` (srs-01 UP-IAM-26; UNI-13 Q80; Q12 (a)). Email tối đa 150 ký tự (`LoginRequest.java`). Không có ô «Ghi nhớ đăng nhập» (Q12 (e)).
7. Kết quả 200 `data`: `{ otpRequired: true }` với nhân viên → mở Modal nhập OTP (Q12 (b)); `{ otpRequired: false, user }` với hành khách → đã đăng nhập (`LoginResponse.java`; UP-IAM-21, UP-IAM-24).
8. Lỗi (`API` dòng 141–145): 401 sai email hoặc mật khẩu; 403 khóa, vô hiệu hóa, chưa xác minh; 400 gửi mã quá sớm/quá số lần. Hiện theo mục 2.
9. Có liên kết sang `/register` và nút «Quên mật khẩu?» (UP-IAM-18, UP-IAM-13).
10. Hộp «Tài khoản thử nghiệm»: liệt kê 16 phần trước `@` của `StaffSeeder.java` dòng 43–59, ghép miền từ `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN`; biến trống thì ẩn hộp; bấm một email chỉ điền ô email, không điền mật khẩu (Q17; UNI-13 Q78).

### 1.3 OTP đăng nhập nhân viên (Modal)

11. Nhập mã 6 chữ số, gửi `POST /auth/login/verify-otp` `{ email, code }`, `code` khớp `\d{6}` (`OtpVerifyRequest.java`). Đúng thì phiên nhân viên được tạo và `data` là người dùng (UP-IAM-21, UP-IAM-23). Lỗi 400/401/403 hiện theo mục 2 (`API` dòng 192–196).
12. Nút «Gửi lại mã» gọi `POST /auth/login/resend-otp` `{ email }`, không cần mật khẩu (UNI-13 Q64b).
12a. Đóng Modal OTP (nút X) rồi bấm «Đăng nhập» lại: nếu máy chủ trả mã mới (`otpRequired`) thì mở Modal như thường. Đăng nhập lại mà máy chủ trả `OTP_RESEND_TOO_SOON` (đúng mật khẩu, mã trước còn chờ) thì gọi `POST /auth/login/resend-otp` `{ email }` rồi mở Modal cho email đó, thay vì báo lỗi. Trong thời gian chờ gửi lại, máy chủ không gửi mail mới và mã trước vẫn dùng được (Q24 sửa 27/10/2026; UNI-13 Q64b; `AuthServiceImpl` kiểm mật khẩu trước khi gửi mã).
13. Mọi màn nhập mã (đăng nhập, đăng ký, quên mật khẩu) ghi «Mã có hiệu lực 3 phút» và khóa nút «Gửi lại mã» 60 giây đếm ngược, bắt đầu từ lúc mã được gửi (Q18; srs-01 UP-IAM-13, UP-IAM-22).

### 1.4 Trạng thái đăng nhập

14. Store Zustand chỉ giữ `user` (`CurrentUserResponse`) trong bộ nhớ, không `persist` (Q15 (1)).
15. Khi mở hoặc tải lại trang, gọi `GET /auth/me`: 200 thì có `user`; 401 thì chưa đăng nhập (Q15 (2); `AC` dòng 186–195).
16. Nơi đến sau đăng nhập: `STAFF` → `/dashboard`, `PASSENGER` → `/tickets` (Q12 (d)); hai trang này chưa có, tạm rơi vào `not-found`. `mustChangePassword = true` thì đến `/change-password` thay vào đó (Q19; UP-IAM-23, UP-IAM-27).
17. `/login`, `/register` khi đã đăng nhập thì chuyển tới nơi đến ở mục 16 (Q15 (3)).
18. Bất kỳ API nào trả 401 khi đang có `user`: xóa `user`, về `/login` kèm câu «Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác. Vui lòng đăng nhập lại.» (Q15 (4); máy chủ không phân biệt hai trường hợp: `SessionCheckFilter.java`, `RestSecurityErrorHandler.java`, UP-IAM-23).
19. `GET /auth/me` trả 403 khi tài khoản phải đổi mật khẩu (`AC` dòng 186–188): frontend coi là đã đăng nhập nhưng phải đổi mật khẩu → `/change-password`. (Suy ra từ mục 16 và `SessionCheckFilter.java` dòng 82–84; `user` lúc đó lấy từ phản hồi đăng nhập nếu có.)
20. Không có hẹn giờ hết phiên ở client (Q15 (5)).

### 1.5 Quên mật khẩu (Modal trên `/login`, Q12 (c))

21. Ba bước, cùng một email (UP-IAM-13; UNI-13 Q65, Q79):
    1. `POST /auth/forgot-password` `{ email }` → 200, cùng câu dù email có tồn tại hay không (Q66). Giao diện hiện một câu trung tính theo ngôn ngữ đang chọn («Nếu email đã đăng ký, mã 6 chữ số đã được gửi tới hộp thư đó.»), không nói email có tồn tại hay không (sửa câu chữ 27/10/2026 theo F1 và Q23).
    2. `POST /auth/forgot-password/verify-otp` `{ email, code }` → 200 nếu mã đúng; mã chưa bị dùng (Q79).
    3. `POST /auth/reset-password` `{ email, code, newPassword }` → 200; tài khoản mở khóa, mọi phiên bị xóa (UP-IAM-13, UP-IAM-25; `AC` dòng 169–181). Thành công: đóng Modal, báo đổi xong, đăng nhập bằng mật khẩu mới.
22. Giữa bước 2 và 3, `email` và `code` chỉ nằm trong state của Modal; không vào store hay storage (Q79: bước 3 gửi lại mã).
23. «Gửi lại mã» ở bước 2 gọi lại `POST /auth/forgot-password` (UP-IAM-22; `AC` dòng 144–153).

### 1.6 Đăng ký hành khách (`/register`, Q16)

24. Một trang, cùng khung hai cột với `/login`, Steps 2 bước. Chỉ email; không có SĐT, không có bước hồ sơ, không có lựa chọn tài khoản nhân viên (UP-IAM-17, UP-IAM-18; `PassengerRegisterRequest.java`).
25. Bước 1: họ tên (≤150 ký tự), email (≤150 ký tự), mật khẩu, nhập lại mật khẩu → `POST /auth/register` `{ fullName, email, password }`. Lỗi 400 mật khẩu yếu, gửi mã quá sớm/quá số lần; 409 email đã có (`API` dòng 234–255).
26. Bước 2: mã 6 số → `POST /auth/register/verify-otp` `{ email, code, fullName }` với họ tên của bước 1 → đã đăng nhập → `/tickets` (`API` dòng 277–297; UP-IAM-18, UP-IAM-24). «Gửi lại mã» gọi `POST /auth/register/resend-otp` `{ email }`. Nút quay lại bước 1 để sửa email.

### 1.7 Đổi mật khẩu và đăng xuất (Q19)

27. Trang `/change-password` (cần đăng nhập): mật khẩu hiện tại, mật khẩu mới, nhập lại → `POST /auth/change-password` `{ currentPassword, newPassword }` (UP-IAM-27). Lỗi 400 sai mật khẩu hiện tại, trùng mật khẩu cũ, mật khẩu yếu (`API` dòng 44–49). Thành công: `mustChangePassword` của `user` thành `false`, báo thành công, chuyển tới nơi đến ở mục 16.
28. Chưa đăng nhập mà vào `/change-password` → `/login`.
29. Hàm đăng xuất: `POST /auth/logout`, xóa `user`, về `/login` (UP-IAM-25). Nút đăng xuất đặt trên trang `/change-password` (chưa có app shell).

### 1.8 Mật khẩu

30. Quy tắc nhắc và kiểm trước ở form: 8–64 ký tự, có chữ hoa, chữ thường, chữ số và ký tự đặc biệt, không quá 72 byte UTF-8 (UP-IAM-28; UNI-13 Q75; `EC` `PASSWORD_POLICY_VIOLATION`, `PASSWORD_TOO_LONG`). Máy chủ là nơi quyết định.

### 1.9 Giao diện chung

31. Chữ hiển thị qua `t('auth.*', { fallback })`, đủ `vi.json` và `en.json`, mặc định `vi`; `ConfigProvider` locale theo ngôn ngữ (`.claude/rules/unipass-frontend-i18n.md`).
32. Màu chỉ từ `src/styles/tokens.css` và `src/lib/theme/antd-theme.ts`; desktop ≥1024px và điện thoại 360–440px, safe-area, vùng bấm ≥48px (skill `unipass-design-system`, `unipass-responsive-ui`).
33. TypeScript strict, không `any`; DTO ở `src/types/` (`.claude/rules/unipass-frontend.md`). Icon dùng `@ant-design/icons` (Q21).
34. Không còn mock dữ liệu; mọi lời gọi tới backend UNI-13.

### 1.10 Đưa code tạm vào

35. Chỉ lấy file `frontend/` của commit `ed5b971` (branch `backup-fe`), sửa theo spec này. Không merge branch; không lấy `.vibe`, `docs/overview`, `.claude`, `.cursor`, `AGENTS.md` cũ. Riêng ba dòng locale `id` ở `.cursor/rules/unipass-frontend.mdc` sửa theo `ed5b971` rồi chạy `node scripts/sync-claude-rules.mjs` (Q20).
36. Kiểm thử: Vitest theo hướng dẫn testing của Next.js, `fetch` giả lập; ca chạy với backend thật ghi là ca thủ công; không thêm Playwright (Q22).

## 2. Out of scope

1. Sửa backend Spring Boot (UNI-13 đã giao).
2. Trang `/dashboard`, `/tickets`, app shell (header, sidebar). Chỉ điều hướng tới.
3. Số điện thoại, hồ sơ hành khách, liên kết phương thức thứ hai.
4. Endpoint admin (tạo nhân viên, khóa, gán vai trò; UNI-13 Q63).
5. Đăng nhập cho cổng AFC (UP-IAM-07).
6. Playwright, test end-to-end tự động (Q22).
7. Skill, rule, file agent ngoài ba dòng locale ở Q20.

## 3. Data

Frontend không đọc bảng. Trường đi qua API (`API`):

| API | Gửi | Nhận `data` |
|---|---|---|
| `GET /auth/csrf` | — | `headerName`, `token` |
| `POST /auth/login` | `email`, `password` | `otpRequired`, `user?` |
| `POST /auth/login/verify-otp` | `email`, `code` | người dùng |
| `POST /auth/login/resend-otp` | `email` | — |
| `POST /auth/register` | `fullName`, `email`, `password` | — |
| `POST /auth/register/verify-otp` | `email`, `code`, `fullName` | người dùng |
| `POST /auth/register/resend-otp` | `email` | — |
| `POST /auth/forgot-password` | `email` | — |
| `POST /auth/forgot-password/verify-otp` | `email`, `code` | — |
| `POST /auth/reset-password` | `email`, `code`, `newPassword` | — |
| `GET /auth/me` | cookie `SESSION` | người dùng |
| `POST /auth/logout` | cookie `SESSION` | — |
| `POST /auth/change-password` | `currentPassword`, `newPassword` | — |

Người dùng (`CurrentUserResponse`): `userAccountId`, `userType` (`STAFF`/`PASSENGER`), `email`, `fullName`, `organizationId?`, `roles[]`, `permissions[]`, `mustChangePassword`.

## 4. Questions

Câu Q1–Q11 thuộc bản cũ ở `backup-fe`. Câu mới đánh số từ Q12. Ngày 27/10/2026 người dùng trả lời "Đồng ý đề xuất + approve 1" (Q12–Q20, Q22) và chọn "Duyệt" cho Q21.

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q12 | `backup-fe:.vibe/UNI-14/SPECS.md` §4 (Q2, Q3, Q4, Q5, Q8 đã trả lời 20/10/2026) | Giữ các câu trả lời cũ còn hợp với backend mới không? (a) Một form chung, không chia Tab (Q4). (b) OTP nhân viên là Modal riêng (Q5). (c) Quên mật khẩu là Modal trên trang đăng nhập, 3 bước: email → OTP → mật khẩu mới (Q3). (d) Nhân viên vào `/dashboard`, hành khách vào `/tickets`; hai trang này chưa có nên tạm rơi vào `not-found` (Q2). (e) Bỏ ô «Ghi nhớ đăng nhập» (Q8). Đề xuất: giữ cả năm | "Đồng ý đề xuất": giữ cả năm |
| Q13 | `SecurityConfig.java` (đã có CORS theo `CORS_ALLOWED_ORIGINS`), `WebConfig.java` (`API_BASE_PATH`), `backup-fe:frontend/next.config.ts` (rewrites `/api/:path*` → `${API_URL}/:path*`, viết khi backend chưa có CORS) | Backend nay đã có CORS và tiền tố `/api/v1`. Trình duyệt gọi API thế nào? (a) Giữ proxy `rewrites` của Next.js: trình duyệt gọi cùng gốc `/api/v1/auth/...`, Next chuyển tới `${API_URL}/api/v1/auth/...`. Cookie `SESSION`, `XSRF-TOKEN` là cookie của chính trang web; không cần CORS. `API_URL` đọc từ `frontend/.env.local`, không có giá trị mặc định. (b) Gọi thẳng `http://localhost:8080/api/v1` với `credentials: "include"`; cần `CORS_ALLOWED_ORIGINS=http://localhost:3000` ở backend. Đề xuất (a) | "Đồng ý đề xuất": (a) |
| Q14 | `GlobalExceptionHandler.java`, `RestSecurityErrorHandler.java`, `ErrorCode.java`; code tạm `authErrorMessage.ts` chọn câu theo `code` dạng chữ (`WRONG_PASSWORD`…) | Body lỗi chỉ có `code` (số HTTP) và `message` (tiếng Việt). Không có khóa lỗi, không có số lần sai còn lại, không có giờ mở khóa. Nhiều lỗi cùng một status (403: khóa, vô hiệu hóa, chưa xác minh, thiếu CSRF). Hiện lỗi thế nào? (a) Hiện nguyên `message` của máy chủ (tiếng Việt cả khi giao diện đang tiếng Anh); chỉ lỗi mạng, lỗi không đọc được và lỗi kiểm ở form là có bản vi/en. (b) So khớp câu tiếng Việt để dịch: dễ gãy khi backend đổi câu. (c) Thêm khóa lỗi vào body ở backend: sửa backend, cần task khác. Đề xuất (a) | "Đồng ý đề xuất": (a) |
| Q15 | srs-01 UP-IAM-14, 23, 24; `SessionConfig.java` (cookie HttpOnly); code tạm `authStore.ts` (lưu `accessToken` vào `sessionStorage`), `SessionWatcher.tsx` (hẹn giờ theo `expiresAt`) | Không còn token và `expiresAt`. Đề xuất: (1) Store Zustand chỉ giữ `user` trong bộ nhớ, không `persist`. (2) Khi mở hoặc tải lại trang, gọi `GET /auth/me`: 200 thì có `user`; 401 thì chưa đăng nhập. (3) Trang `/login`, `/register` khi đã đăng nhập thì chuyển tới nơi đến ở Q12 (d). (4) Bất kỳ API nào trả 401 khi đang có `user`: xóa `user`, về `/login` kèm câu «Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác. Vui lòng đăng nhập lại.» (máy chủ không phân biệt hai trường hợp, §1.3 mục 12). (5) Bỏ `SessionWatcher` hẹn giờ. Đồng ý không? | "Đồng ý đề xuất": cả năm ý |
| Q16 | srs-01 UP-IAM-18; `PassengerRegisterRequest.java`, `PassengerVerifyRequest.java`; câu trả lời cũ Q9–Q11 (Steps 3 bước có hồ sơ, chọn Email/SĐT, ngôn ngữ) | Backend chỉ đăng ký bằng email, gửi họ tên ở cả hai bước, không có bước hồ sơ. Đề xuất `/register` thành Steps 2 bước, cùng khung hai cột với `/login`: (1) họ tên, email, mật khẩu, nhập lại mật khẩu → `POST /auth/register`; (2) mã 6 số, nút gửi lại (`/auth/register/resend-otp`), nút quay lại sửa email → `POST /auth/register/verify-otp` kèm họ tên của bước 1 → đã đăng nhập → `/tickets`. Bỏ Segmented Email/SĐT, bỏ bước hồ sơ và nút «Để sau». Đồng ý không? | "Đồng ý đề xuất" |
| Q17 | `backup-fe:frontend/src/features/auth/components/LoginForm.tsx` (11 email `*@unipass.test` cũ); `StaffSeeder.java` dòng 43–59 (16 tài khoản, email `<tổ chức>.<vai trò>@<SEED_STAFF_EMAIL_DOMAIN>`); UNI-13 Q78 (miền dev `unipass.local`) | Hộp «Tài khoản thử nghiệm» trên trang đăng nhập: (a) bỏ hẳn; (b) giữ, liệt kê 16 phần trước `@` của `StaffSeeder`, miền đọc từ biến `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN` trong `frontend/.env.local`; biến trống thì ẩn hộp; không điền mật khẩu. Đề xuất (b) | "Đồng ý đề xuất": (b) |
| Q18 | srs-01 UP-IAM-13 (hạn 3 phút), UP-IAM-22 (gửi lại cách 60 giây); backend đọc hai số này từ `.env` (`AUTH_OTP_TTL`, `AUTH_OTP_RESEND_INTERVAL`) và không trả về cho frontend | Màn nhập mã (đăng nhập, đăng ký, quên mật khẩu) hiện thời gian thế nào? (a) Ghi chữ «Mã có hiệu lực 3 phút» và khóa nút «Gửi lại mã» 60 giây đếm ngược, theo số của srs-01; nếu `.env` đặt khác thì máy chủ vẫn quyết định và trả lỗi 400. (b) Không hiện số; nút gửi lại bấm được ngay, máy chủ từ chối nếu sớm. Đề xuất (a) | "Đồng ý đề xuất": (a) |
| Q19 | srs-01 UP-IAM-23, 25, 27; `AC` dòng 197–220; seed nhân viên có `MustChangePassword = false` (UNI-13 Q77 (4)); admin tạo nhân viên chưa làm (UNI-13 Q63) | UNI-14 có làm (1) trang `/change-password` (mật khẩu hiện tại, mật khẩu mới, nhập lại) — bắt buộc chuyển tới khi `mustChangePassword = true`, và vào được khi đã đăng nhập; (2) hàm đăng xuất `POST /auth/logout` trong store/service, và một nút đăng xuất trên trang đổi mật khẩu (chưa có app shell)? Đề xuất làm cả hai | "Đồng ý đề xuất": làm cả hai |
| Q20 | `.cursor/rules/unipass-frontend.mdc` dòng 11, 56, 117 vẫn ghi locale `id`; `unipass-frontend-i18n.mdc` và `check-i18n.mjs` đã chỉ có `vi`, `en`; commit `ed5b971` sửa ba dòng này | Đưa phần sửa rule bỏ locale `id` của `ed5b971` sang (sửa `.mdc`, chạy `node scripts/sync-claude-rules.mjs`)? Phần còn lại của `.claude/`, `.cursor/`, `AGENTS.md` trên `backup-fe` là bản cũ hơn `main`, không lấy. Đề xuất: lấy ba dòng locale | "Đồng ý đề xuất": lấy ba dòng |
| Q21 | orchestrator bảng duyệt (Ant Design: `antd`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`); code tạm dùng `@ant-design/icons` cho icon | `@ant-design/icons` (gói icon chính thức của Ant Design) chưa có tên trong bảng duyệt. Duyệt thêm không? Không duyệt thì bỏ icon | "Duyệt" (27/10/2026) |
| Q23 | Q14; ảnh màn hình người dùng 27/10/2026 (trang EN hiện «Vui lòng chờ trước khi yêu cầu mã OTP mới»); `ErrorCode.java` | Hiện lỗi theo ngôn ngữ giao diện thế nào? (a) Frontend đối chiếu câu tiếng Việt của `ErrorCode.java` sang khóa i18n vi/en, câu lạ hiện nguyên văn, unit test giữ bảng khớp `ErrorCode.java`; (b) sửa backend thêm khóa lỗi (task khác) | "Map câu server → i18n" (27/10/2026). Thay Q14 |
| Q24 | srs-01 UP-IAM-21, UP-IAM-22; `AuthController.login` trả 400 `OTP_RESEND_TOO_SOON` khi đăng nhập lại trong thời gian chờ | Nhân viên lỡ đóng Modal OTP rồi đăng nhập lại thì phải chờ. Xử lý: (a) mở lại Modal, dùng mã cũ; (b) hỏi xác nhận khi bấm X; (c) cả hai | "Mở lại modal, dùng mã cũ" (27/10/2026). **Sửa cùng ngày:** "Khi user click model nhập otp bấm đăng nhập lại thì nó phải call đến /resend-otp để gửi lại chứ không phải giữ nguyên lấy theo otp cũ" |
| Q22 | code tạm thêm `vitest`, `@testing-library/react`, `@testing-library/dom`, `jsdom`, `@vitejs/plugin-react`, `vite-tsconfig-paths`, `@playwright/test`; orchestrator duyệt "Next.js App Router, Vitest, Playwright" theo hướng dẫn testing của Next.js | Bước 4 kiểm bằng Vitest (gói theo hướng dẫn Vitest của Next.js), `fetch` giả lập, không cần backend. Playwright (chạy trình duyệt thật với backend, PostgreSQL, Mailpit) có làm trong UNI-14 không? Đề xuất: chỉ Vitest; các ca màn hình chạy tay với backend thật được ghi là ca thủ công trong TEST.md, không thêm `@playwright/test` | "Đồng ý đề xuất": chỉ Vitest |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Next.js App Router, Vitest | tool | https://nextjs.org/docs/app/guides/testing/vitest | Đã duyệt 2026-10-07; Q22 | approved (không dùng Playwright) |
| Next.js `rewrites` | tool (có sẵn trong Next.js) | https://nextjs.org/docs/app/api-reference/config/next-config-js/rewrites | Q13 | approved |
| Ant Design (`antd`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`) | tool | https://ant.design/docs/react/use-with-next | Đã duyệt 2026-10-14 | approved |
| `@ant-design/icons` | library | https://ant.design/components/icon | Q21, 27/10/2026 | approved |
| Tailwind CSS v4 | tool | https://tailwindcss.com/docs | Đã duyệt 2026-10-14 | approved |
| Zustand | tool | https://zustand.docs.pmnd.rs/guides/typescript | Đã duyệt 2026-10-14 | approved |
| Spring Security CSRF cho SPA | docs | https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html#csrf-integration-javascript-spa | Không cần (backend đã chọn, UNI-13 Q73) | đọc để gửi header |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC` (bước 4, 27/10/2026: T1–T27 đạt bằng Vitest (T28 bỏ theo Q24 sửa), M1–M4 đạt do người dùng chạy với backend thật, U1–U11 đạt; `npm run test` 15 file 92/92; mọi câu hỏi CRITICAL R1–R4, Q23, Q24 đã có câu trả lời; không còn Blocker hay Major)

Bước 3 (27/10/2026): `CHƯA CHẠY TEST`; R1–R4 đã trả lời và đã sửa theo câu trả lời; F2, F5 đã xử lý.

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| §1.1 mục 1–2 (phong bì; dịch câu máy chủ theo Q23) | `lib/api/apiClient.ts`, `features/auth/lib/authErrorMessage.ts` (`SERVER_ERROR_MESSAGES`, `serverErrorCode`), `types/api.ts` | T3, T4, T26, U8, U11 | Đọc khớp; F2 | Đạt |
| §1.3 mục 12a (Q24 sửa: đăng nhập lại khi mã đang chờ → `resend-otp`, mở Modal) | `LoginForm.tsx` (`resendAndAskForCode`, `askForCode`) | T27 | — | Đạt |
| §1.1 mục 3 (proxy cùng gốc, biến bắt buộc) | `next.config.ts`, `.env.example`, `apiBasePath()` | T6, T23 | Đọc khớp; `next build` đạt |  Đạt |
| §1.1 mục 4 (CSRF) | `ensureCsrfToken`, `apiRequest` | T1, T2 | Đọc khớp |  Đạt |
| §1.2 mục 6–9 (form chung, `otpRequired`/`user`, lỗi) | `LoginForm.tsx`, `authService.login` | T7–T9 | Đọc khớp |  Đạt |
| §1.2 mục 10 (hộp demo) | `demoStaffEmails.ts`, `LoginForm.tsx` | T21, U7 | Đọc khớp `StaffSeeder.java` dòng 44–59 |  Đạt |
| §1.3 mục 11–13 (OTP nhân viên, gửi lại, 3 phút / 60 giây) | `StaffOtpModal.tsx`, `OtpCodeStep.tsx`, `useCountdown.ts` | T8, T10, U9 | Đọc khớp |  Đạt |
| §1.4 mục 14–20 (store, `/auth/me`, nơi đến, 401, 403) | `authStore.ts`, `restoreSession.ts`, `destination.ts`, `SessionBootstrap.tsx`, `SessionGate.tsx`, `app/page.tsx` | T5, T11, T19, T20, U6, U10 | Đọc khớp; R1 |  Đạt |
| §1.5 mục 21–23 (quên mật khẩu 3 bước) | `ForgotPasswordModal.tsx` | T12, T13 | Đọc khớp; F1 |  Đạt |
| §1.6 mục 24–26 (đăng ký 2 bước) | `RegisterForm.tsx`, `register/page.tsx` | T14–T16 | Đọc khớp |  Đạt |
| §6.1 R3 (quay lại bước 1 cùng email: không gọi lại `register`) | `RegisterForm.tsx` `sameEmail`, `keepsPendingEmail`, `submitAccount` | T25 | Đọc khớp |  Đạt |
| §1.7 mục 27–29 (đổi mật khẩu, đăng xuất) | `ChangePasswordForm.tsx`, `change-password/page.tsx` | T17, T18 | Đọc khớp |  Đạt |
| §6.1 R2 (đăng xuất lỗi: báo lỗi, ở lại) | `ChangePasswordForm.tsx` `signOut` | T24 | Đọc khớp |  Đạt |
| §6.1 R4 (Next.js 16.4.3) | `package.json` `next`, `eslint-config-next` = `16.4.3` | T23 | `npm audit`: 0 lỗ hổng; `next build` đạt |  Đạt |
| §1.8 mục 30 (quy tắc mật khẩu) | `passwordPolicy.ts`, `PasswordPolicyHint.tsx` | T16, U1–U5 | Đọc khớp `PasswordValidator.java` (ký tự đặc biệt = không phải chữ, không phải chữ số) |  Đạt |
| §1.9 mục 31–34 (i18n, token màu, TS strict, icon) | mọi file; `vi.json`, `en.json` | T22, T23 | `tsc --noEmit` đạt, `lint` đạt, `check-i18n` OK (106 khóa × 2), `check-design-tokens` OK (34 file); F2 |  Đạt |
| §1.10 mục 35 (lấy file `frontend/` của `ed5b971`, ba dòng locale) | `git restore --source=backup-fe --worktree`; `.cursor/rules/unipass-frontend.mdc` | T23 | `sync-claude-rules.mjs --check` đạt |  Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt (F2 đã sửa, F5 đã xử lý); `tsc`, `lint`, `check-i18n` (108 khóa × 2), `check-design-tokens` (34 file), `sync-claude-rules --check`, `next build` đạt | Đạt: `tsc --noEmit`, `npm run lint`, `check-i18n` (136 khóa × 2), `check-design-tokens` (34 file), `sync-claude-rules --check`, `next build` (Next.js 16.4.3) |
| Logic | Đạt khi đọc tĩnh; R1–R4 đã có câu trả lời | Mọi dòng trace ở bảng trên có ca T đạt; sửa một lỗi thật ở R3 (T25, TEST.md «Ghi chú chạy bước 4» mục 2) |
| Ca trong TEST.md | Chưa chạy | T1–T27 đạt (Vitest; T28 bỏ theo Q24 sửa); M1–M4 đạt (người dùng, 27/10/2026) |
| Unit test | Chưa chạy | U1–U11 đạt; `npm run test`: 15 file, 92/92 |

Ghi chú: Lệch PLAN ghi ở F5. Theo R4, Next.js đã nâng từ 16.4.0 lên 16.4.3.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Khôi phục phiên khi `GET /auth/me` lỗi mạng hoặc 500 | §1.4 mục 15 chỉ nói 200 và 401; mục 19 nói 403 | `features/auth/lib/restoreSession.ts:17` | Mã hiện coi mọi lỗi khác là «chưa đăng nhập»: hiện form đăng nhập, dù phiên trên máy chủ có thể vẫn còn. Giữ vậy, hay hiện lỗi kèm nút thử lại? Đề xuất: giữ (đăng nhập lại vẫn được) | "Các vấn đề làm theo đề xuất" (27/10/2026): giữ |
| R2 | CRITICAL | Đăng xuất khi `POST /auth/logout` lỗi | §1.7 mục 29 không nói nhánh lỗi | `ChangePasswordForm.tsx:57–60` | Mã hiện vẫn xóa `user` và về `/login`. Nếu máy chủ chưa xóa phiên thì cookie hành khách (30 ngày) còn dùng được, trong khi người dùng tưởng đã thoát (máy dùng chung). Đề xuất: báo lỗi và ở lại trang; chỉ xóa `user` khi máy chủ trả 200 | "Các vấn đề làm theo đề xuất" (27/10/2026): báo lỗi, ở lại trang |
| R3 | CRITICAL | Quay lại bước 1 đăng ký rồi gửi lại cùng email | §1.6 mục 26 («quay lại bước 1 để sửa email»); UNI-13 Q80 | `RegisterForm.tsx:69`; backend `AuthServiceImpl.java:202–208` | Đăng ký `PENDING` chưa quá 24 giờ thì gửi lại cùng email bị 409 «Email đã được đăng ký», nên người dùng quay lại để sửa họ tên hay mật khẩu sẽ kẹt ở bước 1. Đề xuất: nếu email không đổi thì không gọi lại `register`; cập nhật họ tên (gửi ở bước verify) rồi sang lại bước 2; mật khẩu giữ bản đã gửi lần đầu và giao diện ghi rõ điều này. Đổi email thì gọi `register` như cũ | "Các vấn đề làm theo đề xuất" (27/10/2026) |
| R4 | CRITICAL (bảo mật) | Phiên bản Next.js | — | `frontend/package.json` `"next": "16.4.0"` (có từ trước UNI-14) | `npm audit`: next 16.0.0–16.4.0 có lỗ hổng critical (GHSA-2464-fhr4-w9xw RCE ở Image Optimization với SVG; GHSA-p3m5-59mp-jv5r; GHSA-673q-mjm6-r5xr). Bản sửa: 16.4.3. Nâng `next` và `eslint-config-next` lên `16.4.3` ngay trong UNI-14, hay để task khác? | "Các vấn đề làm theo đề xuất" (27/10/2026): nâng lên 16.4.3 trong UNI-14 |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | `ForgotPasswordModal.tsx:150` | §1.5 mục 21.1 («hiện `message` trung tính của máy chủ») | Bước 2 hiện câu trung tính lấy từ i18n, không hiện câu máy chủ trả về. Ý nghĩa vẫn trung tính (không lộ email có tồn tại hay không), và có bản tiếng Anh | **Đã xử lý bước 4:** giữ mã; §1.5 mục 21.1 sửa câu chữ cho khớp (theo Q23, chữ hiện theo ngôn ngữ đang chọn) |
| F2 | Minor | Xác nhận | `lib/api/apiClient.ts:91` | rule `unipass-frontend` §TypeScript («parse/narrow before use») | `data` được ép kiểu `as T`, không kiểm khi chạy. Backend đổi tên trường thì giao diện đọc `undefined` mà không báo lỗi | Thêm type guard cho `CurrentUser`, `LoginResponse`. **Đã sửa 27/10/2026:** `authService.ts` có `toCurrentUser`, `toLoginResponse`; sai dạng thì ném `ApiError(0)` → câu lỗi chung |
| F3 | Minor | Xác nhận | `app/not-found.tsx:22` | Không có câu nào trong spec | Thêm vào để người đã đăng nhập không kẹt ở 404 (`/dashboard`, `/tickets` chưa có; `/login` lại đẩy về 404): nút dẫn tới `/change-password`, trang duy nhất đang có nút đăng xuất | Giữ, hoặc bỏ nếu bạn không muốn |
| F4 | Minor | Xác nhận | `features/auth/lib/demoStaffEmails.ts` | Q17 | Danh sách 16 email chép tay từ `StaffSeeder.java`; seeder đổi thì danh sách lệch | Chấp nhận theo Q17; ghi chú trong file đã trỏ về `StaffSeeder.java` |
| F5 | Minor | Xác nhận | PLAN §4.2–§4.3 | PLAN | Lệch PLAN: (1) chưa xóa sáu file `.gitkeep`, vì CLAUDE.md yêu cầu người dùng xác nhận đúng thao tác xóa; (2) store không có `passwordChanged()`, `ChangePasswordForm` gọi lại `GET /auth/me` sau khi đổi; (3) `app/layout.tsx` bọc `AntdRegistry` trong `<Suspense>`, vì `cacheComponents: true` của HEAD làm `next build` lỗi `Math.random()` khi prerender | **Đã xử lý 27/10/2026** theo "làm theo đề xuất": đã xóa sáu `.gitkeep` rỗng; (2), (3) giữ như mô tả |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Lỗi không dịch được và không có số lần sai còn lại, giờ mở khóa | `ErrorCode.java`, Q14 | Task backend thêm khóa lỗi (`error: "LOGIN_FAILED"`) và `remainingAttempts`, `lockedUntil` vào body lỗi; frontend chọn câu theo khóa | M | Có, sau UNI-14 |
| P2 | CSRF cookie bị máy chủ thay sau đăng nhập | `.vibe/UNI-13/DELIVERY.md` §Run 5 | Mã đọc cookie ở mỗi POST nên tự theo token mới. Kiểm bằng ca thủ công M2 (đăng nhập rồi đổi mật khẩu) | S | Có |
| P3 | Frontend chưa có service trong `docker-compose.yml` | — | Tuấn Anh (chủ Docker Compose) thêm service `frontend` với `API_URL=http://server:8080` | S | Có, task khác |
