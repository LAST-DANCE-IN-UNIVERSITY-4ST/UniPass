# Delivery: UNI-14

## What landed

Frontend đăng nhập (Next.js 16.4.3 App Router, Ant Design 6, Tailwind 4, Zustand, i18n vi/en) gọi API `/api/v1/auth` của backend UNI-13. Code giao diện lấy từ commit `ed5b971` của nhánh `backup-fe` (chỉ phần `frontend/`), rồi viết lại phần gọi API theo backend hiện tại.

- **Gọi API** (`src/lib/api/apiClient.ts`, `src/services/authService.ts`, `src/types/`):
  - Gọi cùng gốc qua `rewrites` của `next.config.ts` (Q13).
  - Đọc phong bì `{ code, message, data }`.
  - Gửi header `X-XSRF-TOKEN` từ cookie `XSRF-TOKEN`; chưa có cookie thì gọi `GET /auth/csrf` trước.
  - Nhận 401 khi đang đăng nhập thì kết thúc phiên phía client.
  - Kiểm kiểu dữ liệu người dùng khi chạy.
- **Phiên** (`src/stores/authStore.ts`, `SessionBootstrap`, `SessionGate`, `restoreSession`, `destination`):
  - Không giữ token; người dùng chỉ nằm trong bộ nhớ; mở trang thì gọi `GET /auth/me`.
  - Nơi đến sau đăng nhập: `STAFF` → `/dashboard`, `PASSENGER` → `/tickets`, `mustChangePassword` → `/change-password`.
- **Màn hình:**
  - `/login`: form chung, Modal OTP nhân viên, Modal quên mật khẩu 3 bước, hộp 16 email nhân viên seed.
  - `/register`: đăng ký hành khách 2 bước.
  - `/change-password`: đổi mật khẩu và nút đăng xuất.
  - `OtpCodeStep` dùng chung cho ba màn nhập mã: hiệu lực 3 phút, khóa gửi lại 60 giây.
  - `PasswordPolicyHint`: danh sách 5 điều kiện mật khẩu.
- **Quyết định trong task** (SPECS §4, §6.1):
  - Lỗi của máy chủ hiện theo ngôn ngữ đang chọn, qua bảng đối chiếu 29 câu của `ErrorCode.java` (Q23).
  - Nhân viên đăng nhập lại khi mã cũ còn chờ thì gọi `POST /auth/login/resend-otp` rồi mở Modal (Q24).
  - Đăng xuất lỗi thì báo lỗi và ở lại trang (R2).
  - Đăng ký quay lại cùng email thì không gọi lại `register` (R3).
  - Next.js 16.4.0 → 16.4.3 vì `npm audit` báo lỗ hổng critical (R4).
- **Test** ở `frontend/tests/` theo bố cục người dùng chọn: `unit/auth/`, `components/auth/`, `e2e/README.md` (ca thủ công, không dùng Playwright theo Q22), `support/`.
- **Ngoài `frontend/`:**
  - `.cursor/rules/unipass-frontend.mdc` và `.claude/rules/unipass-frontend.md` bỏ locale `id` (Q20).
  - `docs/agent/orchestrator.md` thêm dòng duyệt `@ant-design/icons` (Q21).
- **Tài liệu:** ba trang `docs/overview/.../kien/uni-14-dang-nhap.md` và một dòng mục lục.
- **Không sửa backend.** Không có endpoint mới nên `docs/api/` không đổi.

## Files to add

Đã stage (`git diff --cached --name-status`):

- `.vibe/UNI-14/` — `SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`
- `.cursor/rules/unipass-frontend.mdc`, `.claude/rules/unipass-frontend.md`
- `docs/agent/orchestrator.md`
- `docs/overview/00-muc-luc.md`
- `docs/overview/chuong-1-co-so/kien/uni-14-dang-nhap.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-14-dang-nhap.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-14-dang-nhap.md`
- `frontend/.env.example`, `frontend/next.config.ts`, `frontend/package.json`, `frontend/package-lock.json`, `frontend/vitest.config.ts`
- `frontend/public/images/fmc-logo.svg`, `frontend/public/images/login-banner.jpg`
- `frontend/src/app/`:
  - `layout.tsx`, `globals.css`, `page.tsx`, `not-found.tsx`
  - `(auth)/layout.tsx`, `(auth)/login/page.tsx`, `(auth)/register/page.tsx`, `(auth)/change-password/page.tsx`
- `frontend/src/components/LanguageSwitcher.tsx`, `frontend/src/components/providers/Providers.tsx`
- `frontend/src/features/auth/components/`:
  - `ChangePasswordForm.tsx`, `ForgotPasswordModal.tsx`, `LoginBanner.tsx`, `LoginForm.tsx`, `OtpCodeStep.tsx`
  - `PasswordPolicyHint.tsx`, `RegisterForm.tsx`, `SessionBootstrap.tsx`, `SessionGate.tsx`, `StaffOtpModal.tsx`
- `frontend/src/features/auth/hooks/useCountdown.ts`
- `frontend/src/features/auth/lib/`: `authErrorMessage.ts`, `demoStaffEmails.ts`, `destination.ts`, `passwordPolicy.ts`, `restoreSession.ts`
- `frontend/src/lib/api/apiClient.ts`, `frontend/src/lib/i18n/i18nContext.tsx`, `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json`, `frontend/src/lib/theme/antd-theme.ts`
- `frontend/src/services/authService.ts`, `frontend/src/stores/authStore.ts`, `frontend/src/styles/tokens.css`, `frontend/src/types/api.ts`, `frontend/src/types/auth.ts`
- `frontend/tests/`:
  - `unit/auth/` (9 file)
  - `components/auth/` (6 file)
  - `support/fakeApi.ts`, `support/setup.ts`
  - `e2e/README.md`
- **Xóa** `.gitkeep` ở:
  - `src/app/(auth)/login`, `src/app/(auth)/register`, `src/components`, `src/services`, `src/types`, `src/styles`: người dùng đồng ý (F5).
  - `src/store`: người dùng chọn «Xóa luôn».
  - `src/hooks`: **không do agent xóa**, đã có sẵn trong index. Người dùng xác nhận trước khi commit; muốn giữ thì chạy `git restore --staged --worktree frontend/src/hooks/.gitkeep`.

Không stage: `.env`, `frontend/.env`, `frontend/.env.local`, `.cursor/agent-gate.json`.

## Commit message

`UNI-14: add the Next.js login, staff OTP, passenger sign-up, password reset and change-password screens on the UNI-13 session API`

## Human does this

1. Kiểm tra bằng `git status` và `git diff --cached --stat`, quyết định về `frontend/src/hooks/.gitkeep`.
2. Commit với message ở trên.
3. Push và mở PR vào `develop` hoặc `main` theo quy trình nhóm.

## Run

1. Backend UNI-13 chạy theo `.vibe/UNI-13/DELIVERY.md` §Run (PostgreSQL, Mailpit, `.\mvnw.cmd spring-boot:run`, `.env` có `API_BASE_PATH=/api/v1`).
2. Frontend:
   ```powershell
   cd frontend
   copy .env.example .env.local   # rồi sửa giá trị nếu cần
   npm install
   npm run dev                    # http://localhost:3000
   ```
3. Mã OTP xem ở Mailpit: http://127.0.0.1:8025.
4. Kiểm tra:
   ```powershell
   npm run test          # vitest run
   npx tsc --noEmit
   npm run lint
   npm run build         # cần API_URL và NEXT_PUBLIC_API_BASE_PATH
   ```

## Config

Biến môi trường mới của `frontend/` (chỉ tên): `API_URL`, `NEXT_PUBLIC_API_BASE_PATH`, `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN`. Backend không đổi biến.

## Tests that passed

Ngày 27/10/2026:

| Lần chạy | Lệnh | Kết quả |
|---|---|---|
| Ca kịch bản T1–T27 + unit U1–U11 | `npm run test` | **15 file, 92/92 đạt** (T28 bỏ theo Q24 sửa) |
| Ca thủ công M1–M4 với backend thật | theo `frontend/tests/e2e/README.md` | Đạt (người dùng chạy) |
| Kiểm tra tĩnh | `tsc --noEmit`, `npm run lint`, `check-i18n.mjs` (136 × 2), `check-design-tokens.mjs` (34 file), `sync-claude-rules.mjs --check`, `next build` | Đạt |
| Bảo mật gói | `npm audit` | 0 lỗ hổng |

Đối chiếu spec (SPECS §6): `KHỚP SPEC`.
