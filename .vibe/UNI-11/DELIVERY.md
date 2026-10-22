# Delivery: UNI-11

## What landed

Chỉ docs và specs nghiệp vụ, không có code. Người dùng chốt ngày 22/10/2026: "Task UNI-11 chỉ dừng ở phạm vi cập nhật docs, specs nghiệp vụ cho task khác đọc hiểu và implement sau chưa code gì cả".

Workflow đăng nhập mới:
- **Admin:** `SYS_ADMIN` toàn hệ thống. Mỗi tổ chức có một `ORG_ADMIN`, tạo nhân viên và gán vai trò.
- **Nhân viên:** nhập OTP qua email ở mỗi lần đăng nhập.
- **Phiên:** lưu ở máy chủ bằng thư viện Spring Session JDBC (`tblUserSession`, `tblUserSession_ATTRIBUTES`). Quyết định ngày 23/10/2026, sau commit đầu (Q60).
  - Nhân viên: 30 phút không thao tác, tối đa 8 giờ, một phiên cùng lúc.
  - Hành khách: 30 ngày.
- **Hành khách:** đăng ký bằng email, mật khẩu và họ tên, xác minh bằng OTP. Đăng nhập không cần OTP.
- **Mật khẩu:** 8–64 ký tự, có chữ hoa, chữ thường, số và ký tự đặc biệt.
- **Mail dev:** gửi vào Mailpit.

P0 sau UNI-11 có 42 bảng.

Spec chính cho task code: `docs/specs/kien/srs-01-dang-nhap.md` v0.3. Ghi chú hiện trạng repo cho task code nằm ở `SPECS.md` §4a. Câu hỏi còn mở cho task code: Q58, Q59 (srs-01 §5.1).

## Files to add

Đã commit trong `4c9c780`:

- `.vibe/UNI-11/SESSION.md`, `.vibe/UNI-11/SPECS.md`
- `docs/agent/orchestrator.md`
- `docs/database/00-danh-gia-va-pham-vi.md`, `01-iam-rbac.md`, `03-passenger-identity-entitlement.md`, `README.md`, `can-cu-qd-3680.md`
- `docs/report/00-phan-cong.md`
- `docs/specs/kien/00-module-chia.md`, `docs/specs/kien/srs-01-dang-nhap.md`

Commit thứ hai (chưa tạo), cho Q60 Spring Session JDBC:

- `.vibe/UNI-11/DELIVERY.md`, `SESSION.md`, `SPECS.md`
- `docs/agent/orchestrator.md`
- `docs/database/00-danh-gia-va-pham-vi.md`, `01-iam-rbac.md`, `README.md`
- `docs/report/00-phan-cong.md`
- `docs/specs/kien/00-module-chia.md`, `docs/specs/kien/srs-01-dang-nhap.md`

Commit message đề xuất: `UNI-11: use Spring Session JDBC for login sessions in the specs`

## Commit message

`UNI-11: update login, staff OTP, session and passenger email sign-up specs`

## Human does this

1. Đã review và commit (`4c9c780`).
2. Push và mở PR khi muốn. Không có gì để deploy.

## Run

Không có. Task không có code.

## Config

Không có biến môi trường mới trong task này. Task code sau sẽ thêm biến theo srs-01 UP-IAM-14, 16, 22, 23, 24 và §3.3.

## Tests that passed

Không có. Người dùng đồng ý bỏ qua bước 2–4 vì task chỉ có docs.
