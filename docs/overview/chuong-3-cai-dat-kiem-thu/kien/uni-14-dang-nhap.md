Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-14
Nguồn tham chiếu: `.vibe/UNI-14/SPECS.md` §6, `.vibe/UNI-14/PLAN.md`, `.vibe/UNI-14/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm giao diện đăng nhập

## 3.1. Kiến trúc

### 3.1.1. Website
Next.js 16.4.3 App Router. Trình duyệt chỉ gọi đường dẫn cùng gốc `/api/v1/auth/...`; `next.config.ts` dùng `rewrites` chuyển tiếp tới Spring Boot theo `API_URL`. Thứ tự trong một màn hình:
1. Thành phần màn hình (`LoginForm`…) gọi `authService`.
2. `authService` gọi `apiClient`; `apiClient` thêm header CSRF, đọc phong bì `{ code, message, data }` và đổi lỗi thành `ApiError`.
3. Kết quả cập nhật store `useAuthStore`; `SessionGate` theo trạng thái đó mà chuyển trang.

### 3.1.2. Backend
Không đổi, dùng backend UNI-13 (`AuthController`, phiên Spring Session JDBC, CSRF cookie).

### 3.1.3. PostgreSQL
Không đổi.

## 3.2. Cài đặt phía server
Spec không nêu phần này. UNI-14 không sửa backend (SPECS §2.1).

## 3.3. Cài đặt phía client

### 3.3.1. Khởi tạo
- `frontend/package.json` thêm `antd`, `@ant-design/icons`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`, `zustand`; thêm `vitest`, `@testing-library/react`, `@testing-library/dom`, `jsdom`, `@vitejs/plugin-react`, `vite-tsconfig-paths` cho kiểm thử. `next` và `eslint-config-next` nâng lên 16.4.3 vì 16.4.0 bị `npm audit` báo lỗ hổng nghiêm trọng (SPECS §6.1 R4).
- `frontend/.env.example`: `API_URL`, `NEXT_PUBLIC_API_BASE_PATH`, `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN`.
- `app/layout.tsx` bọc `AntdRegistry` trong `<Suspense>`, vì `cacheComponents` của Next.js không cho giá trị ngẫu nhiên khi dựng trang tĩnh.
- Mã giao diện lấy từ commit `ed5b971` của nhánh `backup-fe`, chỉ phần `frontend/`, rồi sửa theo backend hiện tại.

### 3.3.2. Giao diện

| Đường dẫn | Màn hình | Ghi chú |
|---|---|---|
| `/login` | Khung hai cột: banner bên trái, form bên phải | Form email + mật khẩu, «Quên mật khẩu?», liên kết đăng ký, hộp tài khoản thử nghiệm, nút đổi ngôn ngữ |
| `/login` (Modal) | Nhập mã OTP nhân viên | 6 ô mã ở giữa, chữ «hiệu lực 3 phút», nút «Gửi lại mã» đếm 60 giây |
| `/login` (Modal) | Quên mật khẩu | Steps 3 bước: Email → Mã xác thực → Mật khẩu mới |
| `/register` | Đăng ký hành khách | Steps 2 bước; danh sách 5 điều kiện mật khẩu tự đánh dấu khi gõ |
| `/change-password` | Đổi mật khẩu | Cảnh báo khi bị buộc đổi; nút «Đăng xuất» |
| `/` và 404 | Chuyển trang | `/` đưa tới `/login` hoặc trang của người dùng; 404 cho `/dashboard`, `/tickets` (chưa làm) |

### 3.3.3. Kết nối API

`authService` có 12 hàm cho 12 endpoint của SPECS §3; `GET /auth/csrf` được `apiClient` tự gọi khi chưa có cookie. Các điểm chính:
- POST nào cũng gửi `X-XSRF-TOKEN` đọc từ cookie `XSRF-TOKEN` (UNI-13 Q73).
- Dữ liệu người dùng được kiểm kiểu khi chạy (`toCurrentUser`); sai dạng thì báo lỗi chung, không dùng dữ liệu hỏng (SPECS §6.2 F2).
- 401 khi đang đăng nhập → store về `anonymous` với thông báo `SESSION_ENDED` → `/login` (Q15).
- Câu lỗi của máy chủ được đối chiếu với 29 câu của `ErrorCode.java` để hiện theo vi/en; câu lạ hiện nguyên văn (Q23).

## 3.4. Chạy thử nghiệm

**Môi trường:** Windows 11, Node.js 24, Vitest 4.1 với jsdom. `fetch` được giả ở ranh giới mạng (`tests/support/fakeApi.ts`), không cần backend. Lệnh: `npm run test` trong `frontend/`. Kết quả ngày 27/10/2026: **15 file, 92/92 test đạt**. Kèm `tsc --noEmit`, `npm run lint`, `check-i18n` (136 khóa × 2 ngôn ngữ), `check-design-tokens` (34 file), `next build` đều đạt.

Thư mục test theo yêu cầu của người dùng: `frontend/tests/unit/auth/`, `frontend/tests/components/auth/`, `frontend/tests/e2e/` (README ca thủ công, không dùng Playwright theo Q22).

**Ca kịch bản (TEST.md):**

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Gọi API | T1–T6 | Header CSRF từ cookie; chưa có cookie thì lấy `/auth/csrf` trước; lỗi thành `ApiError` với câu máy chủ; mất mạng hiện câu theo ngôn ngữ; 401 khi đang đăng nhập kết thúc phiên; 12 hàm gọi đúng đường dẫn và thân | Đạt |
| Đăng nhập | T7–T9, T11, T21, T22, T26 | Hành khách vào `/tickets`; nhân viên qua Modal OTP vào `/dashboard`; sai mật khẩu hiện câu máy chủ; phải đổi mật khẩu thì vào `/change-password`; hộp 16 email thử nghiệm; giao diện tiếng Anh; lỗi máy chủ hiện tiếng Anh | Đạt |
| OTP nhân viên | T10, T27 | «Hiệu lực 3 phút», khóa gửi lại 60 giây, gửi lại chỉ bằng email; đăng nhập lại khi mã còn chờ thì gọi `resend-otp` và mở Modal | Đạt |
| Phiên | T5, T19, T20 | Thông báo hết phiên; chặn trang theo trạng thái; `/auth/me` 200/401/403 | Đạt |
| Quên mật khẩu | T12, T13 | Ba endpoint đúng thứ tự, gửi lại mã ở bước 3; mã sai giữ ở bước 2 | Đạt |
| Đăng ký | T14–T16, T25 | Họ tên gửi lại ở bước xác minh; 409 giữ ở bước 1; mật khẩu yếu không gửi request; quay lại cùng email không đăng ký lại | Đạt |
| Đổi mật khẩu, đăng xuất | T17, T18, T24 | Đổi xong vào trang của người dùng; đăng xuất về `/login`; đăng xuất lỗi thì ở lại, vẫn đăng nhập | Đạt |
| Kiểm tra tĩnh | T23 | `tsc`, `lint`, `build`, token màu, đồng bộ rule | Đạt |
| Thủ công với backend thật | M1–M4 | Đăng ký qua Mailpit; nhân viên đăng nhập với OTP; quên mật khẩu rồi đăng nhập lại; đăng nhập ở trình duyệt thứ hai đẩy trình duyệt thứ nhất về `/login` | Đạt (người dùng chạy 27/10/2026) |

T28 bị bỏ khi người dùng đổi Q24.

**Kiểm thử đơn vị (`frontend/tests/unit/auth/`):**

| Hàm | Ca | Kết quả |
|---|---|---|
| `checkPasswordPolicy` | U1–U5 (biên 7/8 và 64/65 ký tự, thiếu từng loại ký tự, quá 72 byte) | Đạt |
| `destinationFor` | U6 | Đạt |
| `demoStaffEmails` | U7 | Đạt |
| `authErrorMessage` | U8, U11 (29 câu khớp `ErrorCode.java`) | Đạt |
| `useCountdown` | U9 (đồng hồ giả, 59 → 1 giây, 60 → 0) | Đạt |
| `useAuthStore` | U10 | Đạt |

Trong lúc kiểm thử, ca T25 tìm ra một lỗi thật: quay lại bước 1 với cùng email vẫn hiện ô mật khẩu. Lỗi đã sửa ở `RegisterForm.tsx` mà không đổi giá trị mong đợi nào.

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`.

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| §1.1 gọi API, CSRF, lỗi theo ngôn ngữ | `apiClient.ts`, `authErrorMessage.ts`, `next.config.ts` | T1–T6, T26, U8, U11 | Đạt |
| §1.2 đăng nhập, hộp thử nghiệm | `LoginForm.tsx`, `demoStaffEmails.ts` | T7–T9, T21, U7 | Đạt |
| §1.3 OTP nhân viên | `StaffOtpModal.tsx`, `OtpCodeStep.tsx`, `useCountdown.ts`, `LoginForm.tsx` | T8, T10, T27, U9 | Đạt |
| §1.4 phiên, nơi đến | `authStore.ts`, `restoreSession.ts`, `destination.ts`, `SessionBootstrap.tsx`, `SessionGate.tsx` | T5, T11, T19, T20, U6, U10 | Đạt |
| §1.5 quên mật khẩu | `ForgotPasswordModal.tsx` | T12, T13 | Đạt |
| §1.6 đăng ký | `RegisterForm.tsx` | T14–T16, T25 | Đạt |
| §1.7 đổi mật khẩu, đăng xuất | `ChangePasswordForm.tsx` | T17, T18, T24 | Đạt |
| §1.8 quy tắc mật khẩu | `passwordPolicy.ts`, `PasswordPolicyHint.tsx` | T16, U1–U5 | Đạt |
| §1.9 i18n, token, TypeScript | mọi file, `vi.json`, `en.json` | T22, T23 | Đạt |

## 3.5. Các giao diện kết quả

### 3.5.1. Phía quản trị viên
Spec không nêu phần này.

### 3.5.2. Phía nhân viên vận hành
Màn hình `/login` với Modal nhập mã OTP 6 số; hộp tài khoản thử nghiệm khi đặt `NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN`. Ảnh chụp do người phụ trách chèn khi dán vào đồ án.

### 3.5.3. Phía hành khách
Màn hình `/register` hai bước và `/login`; Modal quên mật khẩu; trang `/change-password`. Ảnh chụp do người phụ trách chèn khi dán vào đồ án.

### 3.5.4. Phía nhà vận hành và quyết toán
Spec không nêu phần này.

Kết đoạn: 27 ca kịch bản tự động, 4 ca thủ công với backend thật và 11 hàng kiểm thử đơn vị của giao diện đăng nhập đều đạt; giao diện khớp spec UNI-14 và gọi đúng các API của UNI-13.
