Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-14
Nguồn tham chiếu: `.vibe/UNI-14/SPECS.md`, `.vibe/UNI-13/SPECS.md`, `docs/specs/kien/srs-01-dang-nhap.md` v0.5, `docs/api/chia-duyet.md`

# Chương 1 — Giao diện đăng nhập trên website

Phần này nói vì sao chức năng đăng nhập cần một giao diện web riêng, giao diện đó phải tuân theo những gì backend UNI-13 đã chốt, và công nghệ được dùng.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Căn cứ pháp lý của đăng nhập và phân quyền (QĐ 3680/QĐ-UBND Điều 12) đã trình bày ở chương 1 của UNI-13 ([uni-13-dang-nhap.md](uni-13-dang-nhap.md)). Giao diện không thêm căn cứ mới. Nó hiện thực phía người dùng các yêu cầu đó: nhân viên nhập mã OTP ở mỗi lần đăng nhập, tài khoản sai nhiều lần thì bị khóa, đăng xuất có hiệu lực ngay.

### 1.1.2. Tham khảo quốc tế

Spec không nêu phần này.

## 1.2. Mô tả bài toán

Backend UNI-13 đã có 13 API dưới `/api/v1/auth` cho nhân viên và hành khách ([chia-duyet.md](../../../api/chia-duyet.md)). UNI-14 làm các màn hình web gọi những API đó:
- **Đăng nhập chung** cho nhân viên và hành khách bằng email và mật khẩu. Nhân viên nhập tiếp mã OTP 6 số gửi qua email (srs-01 UP-IAM-21, UP-IAM-26).
- **Đăng ký hành khách** hai bước: họ tên, email, mật khẩu, rồi mã xác minh email (UP-IAM-18).
- **Quên mật khẩu** ba bước: email, mã, mật khẩu mới (UP-IAM-13).
- **Đổi mật khẩu và đăng xuất**, kể cả khi tài khoản bị buộc đổi mật khẩu trước khi dùng chức năng khác (UP-IAM-23, 25, 27).

Phiên đăng nhập nằm ở máy chủ. Trình duyệt chỉ giữ cookie `SESSION` mà JavaScript không đọc được (UP-IAM-14), nên trang web không giữ token. Mở lại trang thì trang hỏi máy chủ `GET /auth/me` để biết ai đang đăng nhập (UNI-14 Q15).

Mã nguồn tạm của giao diện có sẵn ở nhánh `backup-fe`, nhưng viết theo bản API cũ (JWT, số điện thoại, `resetToken`). UNI-14 lấy lại phần giao diện dùng được và viết lại phần gọi API theo backend hiện tại.

## 1.3. Tính cấp thiết

- Không có giao diện thì nhân viên năm tổ chức và hành khách không dùng được các API đăng nhập đã làm ở UNI-13.
- Màn hình đăng nhập là cửa vào của mọi màn hình nghiệp vụ sau này (bảng điều khiển của nhân viên, vé của hành khách, duyệt bù trừ).
- Giao diện phải giữ đúng các điểm an toàn của backend: gửi token CSRF ở mọi request đổi dữ liệu, không tiết lộ email có tồn tại hay không khi quên mật khẩu, đưa người dùng về trang đăng nhập khi phiên hết hạn.

## 1.4. Công nghệ

### 1.4.1. Server

Không đổi. Dùng backend Spring Boot của UNI-13.

### 1.4.2. Giao diện website

- **Next.js 16.4.3** App Router, **TypeScript** strict.
- **Ant Design 6** (`antd`, `@ant-design/icons`, `@ant-design/nextjs-registry`) cho form, modal, ô nhập mã OTP; **Tailwind CSS 4** cho bố cục, màu theo token của hệ thống.
- **Zustand** giữ người dùng đang đăng nhập trong bộ nhớ.
- **i18n** hai ngôn ngữ `vi` (mặc định) và `en`.
- Next.js `rewrites` chuyển `/api/v1/*` của trang web tới Spring Boot, nên cookie phiên và cookie CSRF là cookie của chính trang web (UNI-14 Q13).
- **Vitest** và Testing Library để kiểm thử.

### 1.4.3. Cơ sở dữ liệu

Không đổi. Giao diện không đọc bảng nào, mọi dữ liệu đi qua API.

Kết đoạn: UNI-14 đưa chức năng đăng nhập của UNI-13 lên website bằng Next.js, giữ phiên ở máy chủ và chỉ hiển thị những gì API trả về.
