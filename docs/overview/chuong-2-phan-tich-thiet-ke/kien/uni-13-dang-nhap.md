Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-13
Nguồn tham chiếu: `.vibe/UNI-13/SPECS.md`, `.vibe/UNI-13/PLAN.md`, `docs/specs/kien/srs-01-dang-nhap.md` v0.5, `docs/database/01-iam-rbac.md`

# Chương 2 — Phân tích và thiết kế chức năng đăng nhập

## 2.1. Yêu cầu chức năng

### 2.1.1. Hành khách
- Đăng ký bằng họ tên, email, mật khẩu; nhận mã OTP qua email; nhập mã để kích hoạt tài khoản và vào hệ thống ngay (UP-IAM-18).
- Xin gửi lại mã đăng ký (UP-IAM-22).
- Đăng nhập bằng email và mật khẩu, không cần OTP (UP-IAM-02, UP-IAM-26).

### 2.1.2. Nhân viên
- Đăng nhập hai bước: email và mật khẩu, rồi mã OTP qua email (UP-IAM-21). Chế độ demo (UNI-76): `AUTH_STAFF_LOGIN_OTP_ENABLED=false` thì đúng mật khẩu là có phiên ngay, phản hồi `otpRequired = false`; đăng ký và quên mật khẩu vẫn cần OTP.
- Bấm "Gửi lại" ở màn nhập OTP (UNI-13 Q64b).
- Đổi mật khẩu bắt buộc ở lần đăng nhập đầu khi có `MustChangePassword` (UP-IAM-27).

### 2.1.3. Dùng chung
- Quên mật khẩu: nhập email → nhập mã OTP → nhập mật khẩu mới (UP-IAM-13, UNI-13 Q65, Q79).
- Xem người đang đăng nhập, đăng xuất, đổi mật khẩu (UP-IAM-04, 25, 27).
- Lấy token CSRF trước request đổi dữ liệu đầu tiên (UP-IAM-14, Q73).

Các chức năng quản trị (tạo nhân viên, khóa, gán vai trò, UP-IAM-19, 20) chưa làm trong UNI-13 (Q63).

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ

| Quy tắc | Giá trị | Nguồn |
|---|---|---|
| Mật khẩu mới | 8–64 ký tự, có chữ hoa, chữ thường, chữ số, ký tự đặc biệt; không quá 72 byte UTF-8 | UP-IAM-28, Q53, Q75 |
| Khóa tài khoản | Sai 5 lần liên tiếp (mật khẩu, hoặc OTP đăng nhập của nhân viên) thì khóa 15 phút, hết giờ tự mở | UP-IAM-12, Q67 |
| Mã OTP | 6 chữ số, hạn 3 phút, sai 5 lần thì hủy, một mã chờ cho mỗi tài khoản, đúng mục đích mới nhận | UP-IAM-13, 22 |
| Gửi lại mã | Cách nhau ít nhất 60 giây, tối đa 5 lần trong 15 phút | UP-IAM-22 |
| Phiên nhân viên | Cookie không hạn, 30 phút không thao tác, tối đa 8 giờ, một phiên | UP-IAM-23 |
| Phiên hành khách | Cookie 30 ngày, không giới hạn số phiên | UP-IAM-24, Q47, Q74 |
| Email | Bỏ khoảng trắng hai đầu, không phân biệt hoa thường, duy nhất toàn hệ thống | UP-IAM-26, Q80 |
| Đăng ký lại | Chỉ khi tài khoản hành khách `PENDING` đã quá 24 giờ | UP-IAM-26, Q42 |

### 2.2.2. Yêu cầu hệ thống
- Mọi thời hạn và ngưỡng đọc từ biến môi trường; thiếu biến thì máy chủ không khởi động (UP-IAM-14).
- Mật khẩu và mã OTP chỉ lưu bản băm BCrypt; mật khẩu tài khoản seed không nằm trong mã nguồn hay migration (UP-IAM-02, 17).
- Lý do xóa phiên (`LOGOUT`, `NEW_LOGIN`, `ACCOUNT_DISABLED`, `PASSWORD_CHANGED`) ghi vào `tblSystemLog` (UP-IAM-25).
- Phản hồi không tiết lộ email có tồn tại hay không, và không tiết lộ loại tài khoản trước khi đúng mật khẩu (UP-IAM-13, 26, Q68).

## 2.3. Phân tích

### 2.3.1. Phân tích tĩnh

Tác nhân: Hành khách, Nhân viên (kể cả `SYS_ADMIN`, `ORG_ADMIN`), Hệ thống mail (Mailpit ở môi trường phát triển).

```mermaid
flowchart LR
  HK((Hành khách)) --> DK[Đăng ký + xác minh OTP]
  HK --> DN[Đăng nhập chung]
  NV((Nhân viên)) --> DN
  DN --> OTP[Nhập OTP đăng nhập<br/>chỉ nhân viên]
  HK --> QMK[Quên / đặt lại mật khẩu]
  NV --> QMK
  HK --> ME[Xem thông tin, đăng xuất, đổi mật khẩu]
  NV --> ME
  DK -.gửi mã.-> MAIL((Mail))
  OTP -.gửi mã.-> MAIL
  QMK -.gửi mã.-> MAIL
```

Khái niệm chính: Tài khoản (`tblUserAccount`), Hồ sơ nhân viên (`tblStaff`), Hồ sơ hành khách (`tblPassenger`), Phương thức nhận mã (`tblMfaFactor`), Vai trò và quyền (`tblRole`, `tblPermission`, `tblUserRole`), Phiên (`tblUserSession`).

### 2.3.2. Phân tích động

Đăng nhập chung (UP-IAM-21, 24, 26):

```mermaid
sequenceDiagram
  participant C as Trình duyệt
  participant A as AuthController
  participant S as AuthServiceImpl
  participant O as OtpService
  participant U as UserSessionService
  participant DB as PostgreSQL
  C->>A: POST /api/v1/auth/login (email, mật khẩu)
  A->>S: login
  S->>DB: tìm tài khoản theo email
  alt đang khóa
    S-->>C: 403 ACCOUNT_LOCKED
  else sai mật khẩu
    S->>DB: FailedLoginCount + 1
    S-->>C: 401 LOGIN_FAILED
  else nhân viên
    S->>O: issueAndSend(LOGIN)
    O->>DB: lưu bản băm mã
    S-->>C: 200 otpRequired = true
    C->>A: POST /api/v1/auth/login/verify-otp (email, mã)
    A->>S: verifyLoginOtp
    S->>U: startSession (xóa phiên cũ, NEW_LOGIN)
    U->>DB: tblUserSession
    S-->>C: 200 + cookie SESSION
  else hành khách
    S->>U: startSession (cookie 30 ngày)
    S-->>C: 200 otpRequired = false + thông tin người dùng
  end
```

Quên mật khẩu (UP-IAM-13, Q79): `forgot-password` gửi mã `RESET_PASSWORD` (thay mọi mã đang chờ) → `forgot-password/verify-otp` kiểm mã nhưng chưa dùng → `reset-password` kiểm lại mã, đặt mật khẩu mới, mở khóa, xóa mọi phiên.

Mỗi request có phiên đi qua `SessionCheckFilter`: kiểm tuổi tối đa của phiên, kiểm tài khoản còn `ACTIVE`, nạp quyền từ vai trò còn hiệu lực, chặn mọi API trừ đổi mật khẩu và đăng xuất khi `MustChangePassword`.

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

| Tầng | Lớp |
|---|---|
| Controller | `AuthController` (mọi endpoint `/api/v1/auth/...`) |
| Service | `AuthService` / `AuthServiceImpl` (đăng nhập, đăng ký, quên mật khẩu, người đang đăng nhập); `OtpService`; `UserSessionService`; `CurrentUserService` (giao diện `AuthZ` cho module khác) |
| Domain (không phụ thuộc Spring) | `OtpState`, `LoginAttempts`, `SessionLifetime`, `RoleGrantValidity`, `EmailAddress`, cổng `OtpSender` |
| Validator | `@StrongPassword` + `PasswordValidator` |
| Security | `SessionCheckFilter`, `RestSecurityErrorHandler`, `SpaCsrfTokenRequestHandler`, `AuthenticatedUser`, `MailOtpSender` (adapter của `OtpSender`), `OtpMailTemplate` (dựng tiêu đề, bản HTML và bản văn bản thuần của mail OTP từ mẫu `mail/otp.html`, UNI-52) |
| Repository, Entity | `UserAccount`, `Staff`, `Passenger`, `MfaFactor`, `Role`, `Permission`, `UserRole`, `Organization` |

### 2.4.2. Lược đồ cơ sở dữ liệu

| Bảng | Vai trò trong chức năng | Thay đổi ở UNI-13 |
|---|---|---|
| `tblUserAccount` | Tài khoản, băm mật khẩu, bộ đếm khóa | Giữ `UX (LoginIdentifier)` toàn bảng (Q80); seed `SYSTEM` |
| `tblMfaFactor` | Một dòng `EMAIL_OTP` mỗi tài khoản, giữ mã chờ, mục đích, bộ đếm gửi lại | Mới (V15) |
| `tblUserSession`, `tblUserSession_ATTRIBUTES` | Phiên của Spring Session, `PRINCIPAL_NAME` = `UserAccountId` | Mới (V16) |
| `tblRole`, `tblPermission`, `tblRolePermission` | 11 vai trò, 17 quyền, ma trận của 01 §7 | Seed (V17) |
| `tblOrganization` | Năm tổ chức | Seed (V17) |
| `tblStaff`, `tblUserRole` | 16 nhân viên seed và vai trò | Seed lúc khởi động (`StaffSeeder`) |
| `tblPassenger` | Hồ sơ hành khách sau khi xác minh email | Thêm mức `EMAIL_OTP` |
| `tblSystemLog` | Lý do xóa phiên, sự kiện đăng nhập | Không đổi |

Kết đoạn: thiết kế gom mọi luồng đăng nhập vào một controller và một service, đặt quy tắc thời gian và bộ đếm vào lớp domain thuần để kiểm thử độc lập, và dùng phiên máy chủ để thu hồi phiên ngay khi cần.
