# Plan: UNI-14 — Frontend đăng nhập theo backend UNI-13

Status: `DRAFT`
Spec: `.vibe/UNI-14/SPECS.md` bản 3 (`APPROVED` 27/10/2026)

## 1. Framework

Next.js 16 App Router trong `frontend/` + Ant Design + Tailwind CSS v4 + Zustand, TypeScript strict (rule `unipass-frontend`, `unipass-nextjs`; skill `unipass-design-system`, `unipass-responsive-ui`). Không có công thức tiền. Không sửa backend (SPECS §2.1). Không có endpoint mới nên không có phần API docs (`unipass-api-docs` không áp dụng).

## 2. Cách đưa code tạm vào (SPECS §1.10 mục 35)

1. `git checkout backup-fe -- <file>` chỉ cho các file `frontend/` ở cột «Nguồn = ed5b971» của §4, rồi sửa tại chỗ. Không merge branch, không cherry-pick cả commit.
2. Không lấy: `frontend/public/images/bus-metro.png`, `login-banner.png` (không file nào dùng; `.png` trùng `.jpg`), `SessionWatcher.tsx`, `startSession.ts`, mọi file ngoài `frontend/` của `ed5b971` trừ ba dòng ở §4.7.
3. `package-lock.json` sinh lại bằng `npm install` trong `frontend/` sau khi sửa `package.json`, không chép từ `backup-fe`.

## 3. Hàm

| Hàm / thành phần | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|
| `apiRequest<T>(path, { method, body })` | đường dẫn dưới `/auth`, thân JSON | `data` của `{ code, message, data }` | `ApiError(status, message)`; `status = 0` khi không tới được máy chủ | §1.1 mục 1–4 |
| `ensureCsrfToken()` | — | token: cookie `XSRF-TOKEN`, chưa có thì `GET /auth/csrf` | `ApiError` | §1.1 mục 4 |
| `onUnauthorized` (trong `apiRequest`) | phản hồi 401 khi store đang có phiên | store về `anonymous` với thông báo hết phiên | — | §1.4 mục 18 |
| `authService.*` (13 hàm) | DTO của SPECS §3 | DTO của SPECS §3 | `ApiError` | §1.2–§1.7, §3 |
| `useAuthStore` | `signedIn(user)`, `passwordChangeRequired()`, `anonymous()`, `sessionEnded()`, `consumeNotice()`, `passwordChanged()` | `status` (`unknown` / `anonymous` / `authenticated` / `passwordChangeRequired`), `user`, `notice` | — | §1.4 mục 14–20 |
| `destinationFor(user)` | `CurrentUser` | `/change-password` nếu `mustChangePassword`; `/dashboard` cho `STAFF`; `/tickets` cho `PASSENGER` | — | §1.4 mục 16 |
| `restoreSession()` | — | `GET /auth/me`: 200 → `signedIn`; 401 → `anonymous`; 403 → `passwordChangeRequired` | lỗi khác → `anonymous` | §1.4 mục 15, 19 |
| `checkPasswordPolicy(password)` | chuỗi | danh sách điều kiện chưa đạt (rỗng = đạt) | — | §1.8 mục 30 |
| `demoStaffEmails(domain)` | miền từ `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN` | 16 email theo thứ tự `StaffSeeder`; miền trống → `[]` | — | §1.2 mục 10 |
| `authErrorMessage(error, t)` | lỗi bất kỳ | `message` máy chủ; lỗi mạng / không đọc được → câu vi/en | — | §1.1 mục 2 |
| `useCountdown(seconds)` | số giây | `secondsLeft`, `restart(n)` | — | §1.3 mục 13 |
| `SessionGate` | `mode`: `guest` / `signedIn` | `guest`: đã đăng nhập → `destinationFor`; `signedIn`: chưa đăng nhập → `/login` | — | §1.4 mục 17, §1.7 mục 28 |
| `SessionBootstrap` | — | gọi `restoreSession` một lần; khi store chuyển sang `anonymous` có `notice` thì `router.replace("/login")` | — | §1.4 mục 15, 18 |

Hằng số: `OTP_VALID_MINUTES = 3`, `RESEND_WAIT_SECONDS = 60` (Q18; srs-01 UP-IAM-13, UP-IAM-22).

## 4. File (`frontend/` trừ khi ghi khác)

### 4.1 Cấu hình và gói

| File | Việc | Nguồn | Spec |
|---|---|---|---|
| `package.json` | Thêm `antd`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`, `@ant-design/icons`, `zustand`; dev: `vitest`, `@vitejs/plugin-react`, `jsdom`, `@testing-library/react`, `@testing-library/dom`, `vite-tsconfig-paths`; script `"test": "vitest run"`. Phiên bản lấy theo `ed5b971`. Không thêm `@playwright/test`. Theo SPECS §6.1 R4 (27/10/2026): `next`, `eslint-config-next` lên `16.4.3` | sửa HEAD | §1.9 mục 33, §1.10 mục 36; Q21, Q22 |
| `package-lock.json` | Sinh lại bằng `npm install` | mới | — |
| `next.config.ts` | Giữ các tùy chọn của HEAD; thêm `rewrites`: `${NEXT_PUBLIC_API_BASE_PATH}/:path*` → `${API_URL}${NEXT_PUBLIC_API_BASE_PATH}/:path*`; thiếu một trong hai biến thì báo lỗi rõ ràng | sửa HEAD + `ed5b971` | §1.1 mục 3; Q13 |
| `.env.example` | `API_URL=http://localhost:8080`, `NEXT_PUBLIC_API_BASE_PATH=/api/v1`, `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN=unipass.local`, kèm chú thích | sửa | §1.1 mục 3, §1.2 mục 10 |
| `vitest.config.ts` | Plugin React, `vite-tsconfig-paths`, `environment: "jsdom"`, biến `NEXT_PUBLIC_*` cho test | mới | §1.10 mục 36 |

### 4.2 App Router

| File | Việc | Nguồn | Spec |
|---|---|---|---|
| `src/app/layout.tsx` | `AntdRegistry` → `Providers`, `lang="vi"`, viewport safe-area | `ed5b971` | §1.9 mục 31–32 |
| `src/app/globals.css` | `@layer theme, base, antd, components, utilities;`, import tokens | `ed5b971` | §1.9 mục 32 |
| `src/app/page.tsx` | Trang gốc: theo trạng thái đăng nhập chuyển tới `destinationFor` hoặc `/login` | sửa `ed5b971` | §1.4 mục 16 |
| `src/app/not-found.tsx` | 404, chữ qua i18n | sửa `ed5b971` | §1.4 mục 16, §1.9 mục 31 |
| `src/app/(auth)/layout.tsx` | Trả `children` | `ed5b971` | — |
| `src/app/(auth)/login/page.tsx` | Khung hai cột, `LoginForm` trong `SessionGate mode="guest"` | sửa `ed5b971` | §1.2, §1.4 mục 17 |
| `src/app/(auth)/register/page.tsx` | Khung hai cột, `RegisterForm` trong `SessionGate mode="guest"` | sửa `ed5b971` | §1.6, §1.4 mục 17 |
| `src/app/(auth)/change-password/page.tsx` | Khung hai cột, `ChangePasswordForm` trong `SessionGate mode="signedIn"` | mới | §1.7 |
| Xóa `src/app/(auth)/login/.gitkeep`, `register/.gitkeep` | Thư mục đã có file | — | — |

### 4.3 Dùng chung

| File | Việc | Nguồn | Spec |
|---|---|---|---|
| `src/components/LanguageSwitcher.tsx` | Giữ | `ed5b971` | §1.9 mục 31 |
| `src/components/providers/Providers.tsx` | `I18nProvider` → `StyleProvider layer` → `ConfigProvider` (locale vi/en) → `SessionBootstrap` | sửa `ed5b971` | §1.9 mục 31, §1.4 mục 15 |
| `src/lib/api/apiClient.ts` | Viết lại: phong bì `ApiResponse`, `ApiError(status, message)`, CSRF, 401 | viết lại | §1.1, §1.4 mục 18 |
| `src/lib/i18n/i18nContext.tsx` | Giữ | `ed5b971` | §1.9 mục 31 |
| `src/lib/i18n/dictionaries/vi.json`, `en.json` | Khóa `common`, `nav` của HEAD + `auth.*` mới; bỏ khóa của API cũ (SĐT, hồ sơ, `resetToken`, mã lỗi chữ) | sửa | §1.9 mục 31 |
| `src/lib/theme/antd-theme.ts` | Giữ | `ed5b971` | §1.9 mục 32 |
| `src/styles/tokens.css` | Giữ | `ed5b971` | §1.9 mục 32 |
| `src/types/api.ts` | `ApiEnvelope<T> { code, message, data? }` | mới | §1.1 mục 1 |
| `src/types/auth.ts` | Viết lại theo SPECS §3 | viết lại | §3 |
| `src/services/authService.ts` | Viết lại: 13 hàm theo SPECS §3 | viết lại | §1.2–§1.7, §3 |
| `src/stores/authStore.ts` | Viết lại: không `persist`, không token | viết lại | §1.4 mục 14–20 |
| Xóa `.gitkeep` ở `src/components/`, `src/services/`, `src/types/`, `src/styles/` | Thư mục đã có file. `src/store/.gitkeep`, `src/hooks/.gitkeep` giữ nguyên (rule dùng `stores/`) | — | — |

### 4.4 Tính năng `src/features/auth/`

| File | Việc | Nguồn | Spec |
|---|---|---|---|
| `lib/destination.ts` | `destinationFor` | mới (thay `startSession.ts`) | §1.4 mục 16 |
| `lib/restoreSession.ts` | `restoreSession` | mới | §1.4 mục 15, 19 |
| `lib/passwordPolicy.ts` | `checkPasswordPolicy`, dùng ở đăng ký, quên mật khẩu, đổi mật khẩu | mới | §1.8 mục 30 |
| `lib/demoStaffEmails.ts` | 16 phần trước `@` của `StaffSeeder.java` dòng 44–59 | mới | §1.2 mục 10 |
| `lib/authErrorMessage.ts` | Viết lại theo Q14 | viết lại | §1.1 mục 2 |
| `hooks/useCountdown.ts` | Giữ `useCountdown`, `RESEND_WAIT_SECONDS`; bỏ `secondsUntil`; thêm `OTP_VALID_MINUTES` | sửa `ed5b971` | §1.3 mục 13 |
| `components/SessionBootstrap.tsx` | Mới | mới | §1.4 mục 15, 18 |
| `components/SessionGate.tsx` | Mới | mới | §1.4 mục 17, §1.7 mục 28 |
| `components/OtpCodeStep.tsx` | Ô mã 6 số, chữ «hiệu lực 3 phút», nút «Gửi lại mã» khóa 60 giây; dùng chung cho đăng nhập, đăng ký, quên mật khẩu | mới (tách từ `StaffOtpModal.tsx` cũ) | §1.3 mục 11–13 |
| `components/LoginBanner.tsx` | Giữ | `ed5b971` | §1.9 mục 32 |
| `components/LoginForm.tsx` | Sửa: ô `email`; xử lý `otpRequired`/`user`; thông báo hết phiên từ store; hộp demo theo `demoStaffEmails` | sửa `ed5b971` | §1.2, §1.4 mục 18 |
| `components/StaffOtpModal.tsx` | Sửa: dùng `OtpCodeStep`; gửi lại bằng `resendLoginOtp({ email })`, không giữ mật khẩu | sửa `ed5b971` | §1.3 |
| `components/ForgotPasswordModal.tsx` | Sửa: 3 bước `forgot-password` → `verify-otp` → `reset-password`; giữ `email`, `code` trong state | sửa `ed5b971` | §1.5 |
| `components/RegisterForm.tsx` | Sửa: Steps 2 bước, bỏ SĐT và hồ sơ | sửa `ed5b971` | §1.6 |
| `components/ChangePasswordForm.tsx` | Mới: đổi mật khẩu + nút đăng xuất | mới | §1.7 |
| `components/PasswordPolicyHint.tsx` | Danh sách điều kiện mật khẩu, đánh dấu điều kiện đã đạt | mới | §1.8 mục 30 |

### 4.5 Ảnh

| File | Nguồn |
|---|---|
| `public/images/login-banner.jpg`, `public/images/fmc-logo.svg` | `ed5b971` |

### 4.6 Test (bước 4)

**Đổi 27/10/2026 theo yêu cầu người dùng:** test không đặt cạnh mã mà nằm ở `frontend/tests/`: `unit/auth/` (U1–U10, T1–T6, T20), `components/auth/` (T5, T7–T19, T21, T22, T24, T25), `e2e/README.md` (M1–M4, thủ công), `support/` (`fakeApi.ts`, `setup.ts`). Bảng dưới là kế hoạch ban đầu, giữ để đối chiếu.

| File | Ca |
|---|---|
| `src/lib/api/apiClient.test.ts` | T1–T5 |
| `src/services/authService.test.ts` | T6 |
| `src/features/auth/components/LoginForm.test.tsx` | T7–T9, T11, T21 |
| `src/features/auth/components/StaffOtpModal.test.tsx` | T8 (bước OTP), T10 |
| `src/features/auth/components/ForgotPasswordModal.test.tsx` | T12, T13 |
| `src/features/auth/components/RegisterForm.test.tsx` | T14–T16, T25 |
| `src/features/auth/components/ChangePasswordForm.test.tsx` | T17, T18, T24 |
| `src/features/auth/components/SessionGate.test.tsx` | T19 |
| `src/features/auth/lib/restoreSession.test.ts` | T20 |
| `src/features/auth/lib/passwordPolicy.test.ts` | U1–U5 |
| `src/features/auth/lib/destination.test.ts` | U6 |
| `src/features/auth/lib/demoStaffEmails.test.ts` | U7 |
| `src/features/auth/lib/authErrorMessage.test.ts` | U8 |
| `src/features/auth/hooks/useCountdown.test.ts` | U9 |
| `src/stores/authStore.test.ts` | U10 |

Giả lập: `fetch` bằng `vi.stubGlobal` (ranh giới mạng), `next/navigation` bằng `vi.mock` (ranh giới framework), đồng hồ bằng `vi.useFakeTimers()` có sẵn trong Vitest. Không thêm thư viện ngoài §4.1.

### 4.7 Ngoài `frontend/`

| File | Việc | Spec |
|---|---|---|
| `.cursor/rules/unipass-frontend.mdc` | Ba dòng 11, 56, 117: bỏ locale `id` (như `ed5b971`) | §1.10 mục 35; Q20 |
| `.claude/rules/unipass-frontend.md` | Sinh lại bằng `node scripts/sync-claude-rules.mjs` | Q20 |
| `docs/agent/orchestrator.md` | Thêm dòng duyệt `@ant-design/icons` (27/10/2026, UNI-14 Q21) vào bảng Approved | Q21 |

### 4.8 Tài liệu (bước 4, sau khi test đạt)

- `docs/overview/chuong-1-co-so/kien/uni-14-dang-nhap.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-14-dang-nhap.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-14-dang-nhap.md`
- Một dòng UNI-14 trong `docs/overview/00-muc-luc.md`

`docs/report/`: không có trang nào phải sửa trừ khi `unipass-overview-docs` chỉ ra.

## 5. Lệnh

Trong `frontend/`:

```powershell
npm install
npx tsc --noEmit
npm run lint
npm run build          # cần API_URL và NEXT_PUBLIC_API_BASE_PATH trong .env.local
npm run test           # vitest run
```

Ở gốc repo:

```powershell
node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs
node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs
node scripts/sync-claude-rules.mjs --check
```

Ca thủ công M1–M4 (TEST.md): backend UNI-13 chạy theo `.vibe/UNI-13/DELIVERY.md` §Run, Mailpit ở http://127.0.0.1:8025, `npm run dev`.

## 6. Tiền, cước, phân bổ

Không có trong task này (SPECS dòng P0). Không có ca 8.595, hold/release hay 216.585 + 83.415.
