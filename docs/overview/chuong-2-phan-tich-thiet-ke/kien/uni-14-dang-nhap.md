Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-14
Nguồn tham chiếu: `.vibe/UNI-14/SPECS.md`, `.vibe/UNI-14/PLAN.md`, `docs/specs/kien/srs-01-dang-nhap.md` v0.5, `docs/api/chia-duyet.md`

# Chương 2 — Phân tích và thiết kế giao diện đăng nhập

## 2.1. Yêu cầu chức năng

### 2.1.1. Hành khách
- Đăng ký tại `/register`: bước 1 nhập họ tên, email, mật khẩu, nhập lại mật khẩu; bước 2 nhập mã 6 số gửi qua email. Xác minh xong thì đã đăng nhập và vào `/tickets` (SPECS §1.6; Q16).
- Quay lại bước 1 để sửa: nếu email không đổi thì không đăng ký lại, chỉ cập nhật họ tên, mật khẩu giữ bản đã gửi (SPECS §6.1 R3).
- Đăng nhập bằng email và mật khẩu, vào `/tickets` (SPECS §1.2).

### 2.1.2. Nhân viên
- Đăng nhập bằng email và mật khẩu, rồi nhập mã OTP trong một Modal; xong thì vào `/dashboard` (SPECS §1.3; Q12).
- Nút «Gửi lại mã» trong Modal chỉ gửi email, không gửi lại mật khẩu (UNI-13 Q64b).
- Lỡ đóng Modal rồi bấm «Đăng nhập» lại khi mã vẫn đang chờ: trang gọi `resend-otp` rồi mở lại Modal (SPECS §1.3 mục 12a; Q24).
- Hộp «Tài khoản nhân viên thử nghiệm» liệt kê 16 email seed, chỉ điền email, không điền mật khẩu (SPECS §1.2 mục 10; Q17).

### 2.1.3. Dùng chung
- Quên mật khẩu trong một Modal trên trang đăng nhập: email → mã → mật khẩu mới (SPECS §1.5).
- Đổi mật khẩu tại `/change-password`; bắt buộc vào trang này khi tài khoản có `mustChangePassword` (SPECS §1.7; Q19).
- Đăng xuất (nút trên trang đổi mật khẩu, vì chưa có khung trang chung).
- Đổi ngôn ngữ vi/en; lỗi của máy chủ cũng hiện theo ngôn ngữ đang chọn (SPECS §1.1 mục 2; Q23).

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ trên giao diện

| Quy tắc | Giá trị trên giao diện | Nguồn |
|---|---|---|
| Mật khẩu mới | Kiểm trước khi gửi: 8–64 ký tự, chữ hoa, chữ thường, chữ số, ký tự đặc biệt, không quá 72 byte UTF-8. Danh sách gợi ý chỉ hiện 5 điều kiện; quá dài thì báo «Mật khẩu quá dài». Máy chủ vẫn là nơi quyết định | UP-IAM-28, UNI-13 Q75 |
| Mã OTP | 6 chữ số; ghi «Mã có hiệu lực 3 phút»; nút gửi lại khóa 60 giây | UP-IAM-13, UP-IAM-22; Q18 |
| Nơi đến sau đăng nhập | Phải đổi mật khẩu → `/change-password`; nhân viên → `/dashboard`; hành khách → `/tickets` | Q12 (d), Q19 |
| Phiên hết hoặc bị thay | API trả 401 khi đang đăng nhập → về `/login` với câu «Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác» | Q15 (4); UP-IAM-23 |
| Quên mật khẩu | Câu trung tính, không nói email có tồn tại hay không | UP-IAM-13, UNI-13 Q66 |
| Lỗi máy chủ | Câu đã biết của `ErrorCode.java` hiện theo vi/en; câu lạ hiện nguyên văn | Q23 |

### 2.2.2. Yêu cầu hệ thống
- Không giữ token đăng nhập trong trình duyệt; người dùng chỉ nằm trong bộ nhớ (Q15).
- Mọi POST gửi header `X-XSRF-TOKEN` lấy từ cookie `XSRF-TOKEN`, chưa có cookie thì gọi `GET /auth/csrf` trước (UNI-13 Q73).
- Địa chỉ backend và tiền tố API đọc từ `frontend/.env.local` (`API_URL`, `NEXT_PUBLIC_API_BASE_PATH`); thiếu thì dừng, không có giá trị mặc định (Q13).
- Chữ hiển thị đủ hai từ điển `vi.json`, `en.json`; màu chỉ lấy từ token; dùng được trên màn hình ≥1024px và điện thoại 360–440px.

## 2.3. Phân tích

### 2.3.1. Phân tích tĩnh

```mermaid
flowchart LR
  HK((Hành khách)) --> LG[/login: đăng nhập chung/]
  NV((Nhân viên)) --> LG
  LG --> OTP[Modal OTP<br/>chỉ nhân viên]
  LG --> QMK[Modal quên mật khẩu]
  HK --> RG[/register: đăng ký 2 bước/]
  HK --> CP[/change-password: đổi mật khẩu, đăng xuất/]
  NV --> CP
  LG -. Next.js rewrites .-> API[(Spring Boot<br/>/api/v1/auth)]
  RG -.-> API
  CP -.-> API
```

Khái niệm phía client: Người dùng hiện tại (`CurrentUser`, trả về từ `/auth/me`), Trạng thái phiên (`unknown`, `anonymous`, `authenticated`, `passwordChangeRequired`), Thông báo hết phiên (`SESSION_ENDED`).

### 2.3.2. Phân tích động

Đăng nhập của nhân viên (SPECS §1.2, §1.3):

```mermaid
sequenceDiagram
  participant B as Trình duyệt (LoginForm)
  participant N as Next.js rewrites
  participant A as Spring Boot /auth
  B->>N: GET /api/v1/auth/csrf (khi chưa có cookie XSRF-TOKEN)
  N->>A: GET /api/v1/auth/csrf
  A-->>B: cookie XSRF-TOKEN
  B->>N: POST /api/v1/auth/login (email, mật khẩu) + X-XSRF-TOKEN
  N->>A: chuyển tiếp
  alt nhân viên
    A-->>B: 200 otpRequired = true
    B->>B: mở Modal OTP
    B->>N: POST /api/v1/auth/login/verify-otp (email, mã)
    N->>A: chuyển tiếp
    A-->>B: 200 người dùng + cookie SESSION
    B->>B: store = authenticated → /dashboard
  else mã trước còn chờ (OTP_RESEND_TOO_SOON)
    A-->>B: 400
    B->>N: POST /api/v1/auth/login/resend-otp (email)
    B->>B: mở lại Modal OTP
  else sai mật khẩu
    A-->>B: 401 «Email hoặc mật khẩu không chính xác»
    B->>B: hiện câu theo ngôn ngữ đang chọn
  end
```

Mở hoặc tải lại trang: `SessionBootstrap` gọi `GET /auth/me` một lần. Kết quả 200 → `authenticated`; 401 → `anonymous`; 403 → `passwordChangeRequired`. `SessionGate` dựa vào trạng thái này để chuyển trang: khách vào trang cần đăng nhập thì về `/login`, người đã đăng nhập vào `/login` hay `/register` thì về trang của mình.

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

| Tầng | Thành phần |
|---|---|
| Trang (App Router) | `app/(auth)/login/page.tsx`, `register/page.tsx`, `change-password/page.tsx`, `app/page.tsx`, `app/not-found.tsx` |
| Thành phần màn hình | `LoginForm`, `StaffOtpModal`, `OtpCodeStep` (dùng chung cho 3 màn nhập mã), `ForgotPasswordModal`, `RegisterForm`, `ChangePasswordForm`, `PasswordPolicyHint`, `LoginBanner`, `LanguageSwitcher` |
| Phiên | `SessionBootstrap`, `SessionGate`, `restoreSession`, `destinationFor`, store `useAuthStore` |
| Gọi API | `authService` (12 hàm theo SPECS §3, kiểm kiểu dữ liệu người dùng khi chạy), `apiClient` (phong bì `{code, message, data}`, CSRF, xử lý 401) |
| Hàm thuần | `checkPasswordPolicy`, `demoStaffEmails`, `authErrorMessage` (bảng 29 câu của `ErrorCode.java`), `useCountdown` |
| Cấu hình | `next.config.ts` (`rewrites`), `.env.example`, `vi.json`, `en.json`, `antd-theme.ts`, `tokens.css` |

### 2.4.2. Lược đồ cơ sở dữ liệu

Không đổi. Giao diện không đọc bảng trực tiếp; dữ liệu đi qua các API ở `docs/api/chia-duyet.md`.

Kết đoạn: thiết kế tách phần gọi API, trạng thái phiên và màn hình. Mọi quy tắc chỉ được nhắc ở giao diện, còn máy chủ UNI-13 là nơi quyết định.
