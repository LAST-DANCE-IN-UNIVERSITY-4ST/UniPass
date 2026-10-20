Trạng thái dán: Sẵn sàng dán
Người phụ trách: Kiên
Mã việc: UNI-13
Nguồn: `.vibe/UNI-13/SPECS.md` §1, `docs/database/01-iam-rbac.md`, `docs/specs/kien/srs-01-dang-nhap.md`

# Đăng nhập và phân quyền — cơ sở

Dán thành một mục của Chương 1.

## Mục này nói gì

Chức năng đăng nhập của UniPass dựa trên quy tắc phân quyền theo vai trò và quy tắc an toàn tài khoản của QĐ 3680/QĐ-UBND Điều 12, cụ thể hóa trong srs-01 và thiết kế bảng `01-iam-rbac.md`.

## Khái niệm

| Từ | Nghĩa trong bài | Nguồn |
|---|---|---|
| RBAC | Phân quyền theo vai trò: gán vai trò cho người, vai trò mang danh sách quyền | srs-01 §1.5 |
| Phạm vi dữ liệu (`DataScope`) | Vai trò thấy toàn bộ dữ liệu (`ALL`), chỉ dữ liệu của tổ chức mình (`OWN_ORGANIZATION`), hay chỉ dữ liệu của chính mình (`OWN_RECORDS`) | `01-iam-rbac.md` §4.6 |
| OTP | Mã dùng một lần gồm 6 chữ số, sống 3 phút, nhập sai 5 lần thì bị hủy | srs-01 UP-IAM-13 |
| Access token (JWT) | Chuỗi đã ký mà trình duyệt gửi kèm mỗi lần gọi API; sống 15 phút, không có token làm mới | srs-01 UP-IAM-14 |
| Tách nhiệm vụ | Người lập kỳ bù trừ không được giữ vai trò duyệt kỳ đó | srs-01 UP-IAM-08 |
| Tài khoản `SYSTEM` | Tài khoản cố định để ghi người tạo cho dữ liệu do hệ thống sinh ra; không đăng nhập được | `01-iam-rbac.md` §3 |

## Quy tắc đã có trong tài liệu

- Tài khoản có ba loại: nhân viên, hành khách, dịch vụ ([srs-01](../../../specs/kien/srs-01-dang-nhap.md) UP-IAM-01).
- Mật khẩu chỉ lưu bản băm BCrypt (srs-01 UP-IAM-02).
- Nhân viên thuộc đúng một tổ chức; vai trò gắn tổ chức phải đúng tổ chức của nhân viên (srs-01 UP-IAM-03, UP-IAM-05).
- Sai mật khẩu 5 lần liên tiếp thì khóa 15 phút; hết giờ tự mở và đếm lại từ 0 (srs-01 UP-IAM-12, theo QĐ 3680 Điều 12.8.đ).
- Quên mật khẩu bằng OTP gửi về mail; đặt lại thành công thì mở khóa (srs-01 UP-IAM-13).
- Nhân viên đăng nhập hai bước: mật khẩu rồi OTP qua mail; hành khách chỉ cần mật khẩu (srs-01 UP-IAM-20).
- Mỗi tài khoản chỉ có một phiên; đăng nhập ở thiết bị khác thì phiên cũ hết hiệu lực (srs-01 UP-IAM-21).
- Tài khoản nhân viên chỉ có qua seed lúc triển khai; hành khách tự đăng ký bằng số điện thoại và email (srs-01 UP-IAM-17, UP-IAM-18).
- Mật khẩu mới có ít nhất 8 ký tự, gồm chữ thường, chữ hoa, chữ số và ký tự đặc biệt (srs-01 UP-IAM-19).
- Seed đủ 10 vai trò và ma trận quyền; `SYS_ADMIN` không có quyền duyệt tiền (srs-01 UP-IAM-15, `01-iam-rbac.md` §7).
- Vai trò chỉ được tính trong khoảng `ValidFrom` – `ValidTo` (srs-01 UP-IAM-09).

## Kết đoạn

Các quy tắc trên là đủ để đọc phần thiết kế đăng nhập, OTP và phân quyền ở chương sau.
