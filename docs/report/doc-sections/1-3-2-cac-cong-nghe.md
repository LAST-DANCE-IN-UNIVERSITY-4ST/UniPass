Hệ thống gồm một cơ sở dữ liệu, một chương trình API và một trang web. Ba phần này chạy cùng nhau bằng Docker Compose.

Bảng 1.2. Các công nghệ sử dụng

| Phần | Công nghệ | Vai trò |
|---|---|---|
| Cơ sở dữ liệu | PostgreSQL 16 | Lưu toàn bộ dữ liệu. Tiền là số nguyên VND, cự ly là mét |
| Ngôn ngữ và nền tảng backend | Java 21, Spring Boot 3.4 | API bán vé, tính giá, quẹt thẻ, chia doanh thu DTi |
| Truy cập dữ liệu | Spring Data JPA, Flyway | Truy vấn PostgreSQL; Flyway quản lý các lần thay đổi cấu trúc bảng (migration) |
| Bảo mật | Spring Security, Spring Session JDBC | Đăng nhập, phân quyền và lưu phiên làm việc trong cơ sở dữ liệu |
| Tiện ích backend | Lombok, MapStruct, Spring Mail | Giảm mã lặp, chuyển đổi giữa entity và DTO, gửi thư |
| Tài liệu API | springdoc OpenAPI | Sinh tài liệu và trang Swagger UI từ chú thích trong mã |
| Giao diện web | Next.js 16, React 19, TypeScript 5 | Hiện số liệu mà API trả về. Không tự tính giá |
| Thành phần giao diện | Ant Design 6, Tailwind CSS 4 | Bộ thành phần có sẵn và lớp tiện ích để dàn trang |
| Quản lý trạng thái | Zustand 5 | Giữ trạng thái chung của trang web |
| Đóng gói và chạy | Docker Compose | Dựng cả hệ thống trên một máy |

Có ba lựa chọn đã được nhóm ghi lại kèm lý do.

Thứ nhất, nhóm làm một trang web, không làm ứng dụng cài trên điện thoại. Điện thoại và máy tính mở cùng một trang: màn hình hẹp dành cho hành khách, màn hình máy tính đóng vai cổng soát vé. Khi bảo vệ, hội đồng chỉ cần nhìn hai trình duyệt.

Thứ hai, công thức giá, tạm giữ cước và chia DTi chỉ nằm trong Spring Boot. Nhóm không dựng thêm backend bằng ngôn ngữ khác, vì một bản công thức thứ hai sẽ cho số lệch với bản đầu, và thời gian không đủ để đối chiếu trước hạn 20/11/2026. Trang Next.js chỉ hiển thị kết quả API trả về.

Thứ ba, mọi số tiền trong mã là số nguyên VND, mọi cự ly là mét, không dùng số thực cho cước. Giá vé và phần chia DTi phải cộng lại đúng từng đồng, mà số thực làm lệch phép chia. Vì vậy hệ thống từ chối tạo số tiền từ số thực, không làm tròn hộ.
