# E2E (thủ công)

UNI-14 Q22: không dùng Playwright. Các ca dưới đây chạy tay trên trình duyệt với backend thật. Kết quả ghi ở `.vibe/UNI-14/TEST.md` → «Ca thủ công với backend thật».

Chuẩn bị:

1. Backend UNI-13 chạy theo `.vibe/UNI-13/DELIVERY.md` §Run (PostgreSQL, Mailpit, `.\mvnw.cmd spring-boot:run`).
2. `frontend/.env.local` theo `frontend/.env.example`.
3. `npm run dev` trong `frontend/`, mở http://localhost:3000. Mã OTP xem ở Mailpit http://127.0.0.1:8025.

| Id | Làm | Kết quả mong đợi |
|---|---|---|
| M1 | Đăng ký hành khách mới, nhập mã từ Mailpit | Vào `/tickets` (404 tạm); tải lại trang vẫn đăng nhập |
| M2 | Đăng nhập `fmc.sys-admin@unipass.local` với mật khẩu seed, nhập mã từ Mailpit | Vào `/dashboard` (404 tạm) |
| M3 | Quên mật khẩu của tài khoản M1, đặt mật khẩu mới, đăng nhập lại | Đăng nhập được bằng mật khẩu mới |
| M4 | Đăng nhập cùng một nhân viên ở trình duyệt thứ hai, rồi tải lại trang ở trình duyệt thứ nhất | Trình duyệt thứ nhất về `/login` với câu «Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác…» |
