# Session

- Jira: UNI-14
- Title: Frontend đăng nhập (Next.js) theo backend UNI-13, đưa code tạm từ branch `backup-fe` vào `feat/UNI-14`
- Session: 2026-10-26T21:50:46+07:00
- Status: awaiting-5
- Updated: 2026-10-26T21:50:46+07:00

## Task

Người yêu cầu: Kiên (kienpt). "Task UNI-14 implement frontend cho module login theo task backend UNI-13 (UNI-13 done). Hiện tại tôi có code tạm frontend ở backup-fe branch. Hãy phân tích và bổ sung nó vào nhánh hiện tại và chỉnh sửa cho phù hợp với specs backend UNI-13."

Done nghĩa là: màn hình đăng nhập, OTP nhân viên, quên mật khẩu, đăng ký hành khách chạy được với API `/api/v1/auth/*` của UNI-13 đã merge (PR #23, commit `268d9cc`), qua đủ năm bước.

Lịch sử: `backup-fe` (commit `ed5b971`, 21/10/2026) có bộ `.vibe/UNI-14/` cũ (SPECS bản 2, đã tới `awaiting-3`) và code viết theo bản UNI-13 cũ (JWT, `/auth/sign-in`, `resetToken`, SĐT, `PUT /auth/me/profile`). Backend UNI-13 sau đó đổi sang phiên máy chủ + CSRF và đổi endpoint, nên mở lại UNI-14 từ bước 1 trên `feat/UNI-14`. Các file `.vibe` cũ chỉ dùng làm tham khảo, không chép nguyên.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-26T21:50:46+07:00 | 1 | opened | UniBot auto mode. Gate file còn trạng thái UNI-13 (chờ `approve 5`); UNI-13 đã merge ở PR #23 nên đặt lại gate cho UNI-14 |
| 2026-10-26T21:50:46+07:00 | 1 | awaiting-1 | SPECS.md viết theo `AuthController` hiện tại; 11 câu hỏi Q12–Q22 chờ trả lời |
| 2026-10-26 | 1 | refused | Người dùng gửi `approve 1` khi Q12–Q22 chưa có câu trả lời; chưa nhận, hỏi lại |
| 2026-10-27 | 1 | answered | "Đồng ý đề xuất + approve 1" (Q12–Q20, Q22); Q21 hỏi riêng, trả lời "Duyệt" |
| 2026-10-27 | 1 | approved | `approve 1`, mọi ô Answer đã điền. SPECS `APPROVED` |
| 2026-10-27 | 2 | opened | auto-advance: covered by approve 1 |
| 2026-10-27 | 2 | done | PLAN.md (file, hàm, lệnh) và TEST.md (T1–T23, M1–M4, U1–U10). Không có câu hỏi mới |
| 2026-10-27 | 3 | opened | auto-advance: covered by approve 1 |
| 2026-10-27 | 3 | code | Lấy 20 file `frontend/` từ `ed5b971` (`git restore --source=backup-fe --worktree`), viết lại tầng API/store/kiểu, sửa form, thêm `OtpCodeStep`, `PasswordPolicyHint`, `SessionBootstrap`, `SessionGate`, `ChangePasswordForm`, trang `/change-password`. `npm install`; `tsc`, `lint`, `check-i18n`, `check-design-tokens`, `sync-claude-rules --check`, `next build` đạt |
| 2026-10-27 | 3 | awaiting-3 | Review `CHƯA CHẠY TEST`; dừng vì 4 câu CRITICAL R1–R4 (SPECS §6.1) và việc xóa `.gitkeep` (F5) |
| 2026-10-27 | 3 | answered | "Các vấn đề làm theo đề xuất": R1 giữ; R2 báo lỗi, ở lại; R3 không gọi lại `register` khi email không đổi; R4 nâng next 16.4.3; F3 giữ; F5 xóa sáu `.gitkeep`. Người dùng dán log `next dev` có lời nhắc nâng cấp; `package.json` chưa đổi |
| 2026-10-27 | 3 | fixed | R2 `signOut` chỉ xóa `user` khi máy chủ trả 200; R3 cùng email thì không gọi lại `register`; R4 next 16.4.3 (`npm audit` 0); F2 type guard trong `authService.ts`; F5 xóa sáu `.gitkeep`. Thêm T24, T25. `tsc`, `lint`, i18n (108×2), token, sync, `next build` đạt |
| 2026-10-27 | 4 | opened | auto-advance: covered by approve 1 |
| 2026-10-27 | 4 | layout | Người dùng đổi chỗ test hai lần, chốt: `frontend/tests/unit/auth/`, `tests/components/auth/`, `tests/e2e/` (README thủ công, giữ Q22) |
| 2026-10-27 | 4 | incident | Một lệnh PowerShell đọc `package.json` ở sai thư mục rồi ghi lại, vô tình tạo `package.json` rỗng ở gốc repo; agent đã xóa file rỗng đó. `frontend/src/store/.gitkeep` bị xóa, không do agent, chưa khôi phục, hỏi người dùng |
| 2026-10-27 | 4 | tests | Sửa vòng 1 (T25, `RegisterForm`). `npm run test`: 60/60; `tsc`, `lint`, i18n, token, sync, `next build` đạt |
| 2026-10-27 | 4 | waiting | M1–M4 cần backend thật; chờ người dùng chạy. Chưa viết `docs/overview/` |
| 2026-10-27 | 4 | ui change | Người dùng: gợi ý mật khẩu quá dài. Thử bản một dòng; người dùng bỏ: "Trả text lại về như cũ, bỏ không quá 72 byte và tối đa 64 ký tự khỏi giao diện". `PasswordPolicyHint` còn 5 dòng; vượt 64 ký tự / 72 byte báo «Mật khẩu quá dài». `npm run test` 60/60, `tsc`, `lint`, i18n (107×2), token đạt |
| 2026-10-27 | 4 | waiting | Vẫn chờ M1–M4 và quyết định về `frontend/src/store/.gitkeep` |
| 2026-10-27 | 4 | ui change | Người dùng: danh sách điều kiện mật khẩu cách ô nhập xuống một chút. Thêm `mt-2` ở `PasswordPolicyHint`. Test màn hình 20/20, `lint`, token đạt |
| 2026-10-27 | 4 | ui change | Người dùng: ô OTP nhân viên lệch trái. `OtpCodeStep` cho `Input.OTP` `w-full justify-center` (áp cho cả đăng ký, quên mật khẩu). Test màn hình 20/20, `tsc`, `lint`, token đạt |
| 2026-10-27 | 4 | spec change | Người dùng báo: (1) trang EN hiện lỗi tiếng Việt; (2) lỡ đóng Modal OTP thì phải chờ mới đăng nhập lại được. Trả lời: Q23 "Map câu server → i18n" (thay Q14), Q24 "Mở lại modal, dùng mã cũ". Sửa `authErrorMessage.ts` (bảng 29 câu của `ErrorCode.java`), `LoginForm.tsx`, `vi.json`, `en.json`; thêm T26–T28, U11, viết lại U8. `npm run test` 93/93; `tsc`, `lint`, i18n (137×2), token, `next build` đạt |
| 2026-10-27 | 4 | spec change | Người dùng sửa Q24: "bấm đăng nhập lại thì phải call /resend-otp để gửi lại". `LoginForm` gặp `OTP_RESEND_TOO_SOON` thì gọi `POST /auth/login/resend-otp { email }` rồi mở Modal. Người dùng đã tự gỡ nút «Nhập mã đã gửi tới …» khỏi `LoginForm.tsx` (thay đổi trên đĩa); agent bỏ khóa i18n `auth.staffOtp.reopen` và ca T28. Báo người dùng: trong thời gian chờ gửi lại, `resend-otp` không gửi mail mới (UP-IAM-22, UNI-13 Q64b). `npm run test` 92/92; `tsc`, `lint`, i18n (136×2), token, `next build` đạt |
| 2026-10-27 | 4 | manual | Người dùng: "M1-M4 kết quả như mong đợi"; "Xóa luôn" (`frontend/src/store/.gitkeep`) |
| 2026-10-27 | 4 | docs | Viết `docs/overview/` chương 1–3 `kien/uni-14-dang-nhap.md`, thêm dòng mục lục (Sẵn sàng dán). `docs/report/` chưa có trang nội dung đăng nhập, không sửa |
| 2026-10-27 | 4 | awaiting-4 | Review cuối `KHỚP SPEC`: T1–T27, M1–M4, U1–U11 đạt; R1–R4, Q23, Q24 đã trả lời; F1 xử lý bằng sửa câu chữ §1.5 mục 21.1. Chờ `approve 4` |
| 2026-10-27 | 4 | approved | `approve 4` |
| 2026-10-27 | 5 | deliver | Stage 81 file của UNI-14 (`git diff --cached --stat`), viết `DELIVERY.md`. `frontend/src/hooks/.gitkeep` đã có sẵn trong index ở trạng thái xóa, không do agent; hỏi người dùng. Chờ người dùng commit rồi `approve 5` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Hợp đồng API đăng nhập | `server/src/main/java/vn/unipass/controller/AuthController.java`, `docs/api/chia-duyet.md` | 13 endpoint dưới `/api/v1/auth`: `login`, `login/verify-otp`, `login/resend-otp`, `register`, `register/verify-otp`, `register/resend-otp`, `forgot-password`, `forgot-password/verify-otp`, `reset-password`, `me`, `logout`, `change-password`, `csrf` |
| Dạng phản hồi và lỗi | `dto/response/ApiResponse.java`, `exception/ErrorCode.java`, `exception/GlobalExceptionHandler.java`, `security/RestSecurityErrorHandler.java` | Mọi phản hồi `{ code, message, data? }`, `code` = HTTP status, `message` tiếng Việt. Lỗi không có khóa máy (`LOGIN_FAILED`…) trong body, không có `remainingAttempts`, `lockedUntil` |
| DTO | `dto/request/auth/*.java`, `dto/response/auth/LoginResponse.java`, `CurrentUserResponse.java`, `CsrfTokenResponse.java` | Đăng nhập bằng `email`; `LoginResponse { otpRequired, user? }`; `CurrentUserResponse { userAccountId, userType, email, fullName, organizationId, roles, permissions, mustChangePassword }` |
| Phiên, CSRF, CORS | `config/SecurityConfig.java`, `config/SessionConfig.java`, `security/SpaCsrfTokenRequestHandler.java`, `security/SessionCheckFilter.java`, `.vibe/UNI-13/DELIVERY.md` §Run 5 | Cookie `SESSION` HttpOnly SameSite=Lax; CSRF cookie `XSRF-TOKEN` + header `X-XSRF-TOKEN`; CORS theo `CORS_ALLOWED_ORIGINS`; 401 khi hết phiên; 403 `PASSWORD_CHANGE_REQUIRED` khi phải đổi mật khẩu |
| Tài khoản seed | `server/src/main/java/vn/unipass/database/StaffSeeder.java`, UNI-13 Q78 | 16 email `<tổ chức>.<vai trò>@<SEED_STAFF_EMAIL_DOMAIN>`, miền dev `unipass.local` |
| Yêu cầu nghiệp vụ | `docs/specs/kien/srs-01-dang-nhap.md` v0.5 (UP-IAM-12, 13, 14, 18, 21–28) | Như UNI-13 |
| Code tạm | `git show ed5b971` trên `backup-fe` | 33 file `frontend/`; tầng gọi API, store, kiểu dữ liệu, thông báo lỗi viết theo API cũ; các component giao diện dùng lại được |
| Quy ước frontend | `.claude/rules/unipass-frontend.md`, `unipass-frontend-i18n.md`, skill `unipass-design-system`, `unipass-responsive-ui` | Next.js App Router + Ant Design + Tailwind + Zustand, vi/en mặc định vi |
| Proxy Next.js | https://nextjs.org/docs/app/api-reference/config/next-config-js/rewrites | `rewrites` có sẵn trong Next.js |
| Vitest với Next.js | https://nextjs.org/docs/app/guides/testing/vitest | Gói cài theo hướng dẫn: `vitest`, `@vitejs/plugin-react`, `jsdom`, `@testing-library/react`, `@testing-library/dom`, `vite-tsconfig-paths` |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Next.js App Router, Vitest, Playwright | tool | https://nextjs.org/docs/app/guides/testing/vitest | Đã duyệt 2026-10-07 (orchestrator) | approved |
| Ant Design + Next.js registry | tool | https://ant.design/docs/react/use-with-next | Đã duyệt 2026-10-14 | approved |
| Tailwind CSS | tool | https://tailwindcss.com/docs | Đã duyệt 2026-10-14 | approved |
| Zustand | tool | https://zustand.docs.pmnd.rs/guides/typescript | Đã duyệt 2026-10-14 | approved |
| `@ant-design/icons` | library | https://ant.design/components/icon | Q21, 27/10/2026 | approved |