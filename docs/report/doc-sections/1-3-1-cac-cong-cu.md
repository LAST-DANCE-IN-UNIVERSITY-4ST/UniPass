Nhóm làm việc theo cách sau. Mã nguồn lưu trên GitHub. Mỗi công việc là một task trên Jira và có một nhánh riêng trên GitHub, đặt tên theo mã task. Khi xong, nhánh được gộp vào nhánh chính qua một yêu cầu gộp (pull request) để người khác xem lại. Bảng dưới đây liệt kê các công cụ, xếp theo việc chúng phục vụ.

Bảng 1.1. Các công cụ sử dụng trong dự án

| Nhóm | Công cụ | Dùng để | Tài liệu |
|---|---|---|---|
| Quản lý công việc và mã nguồn | Git và GitHub | Lưu mã nguồn, chia nhánh theo từng task, gộp nhánh bằng yêu cầu gộp | [37] |
| Quản lý công việc và mã nguồn | Jira | Chia công việc thành các task có mã riêng và theo dõi tiến độ | [40] |
| Xây dựng và chạy | Docker và Docker Compose | Chạy phần máy chủ trên một máy bằng một lệnh: cơ sở dữ liệu, máy chủ, hộp thư thử, bộ đệm và trang xem nhật ký | [36] |
| Xây dựng và chạy | Maven Wrapper | Biên dịch và chạy máy chủ Java mà không cần cài Maven riêng | |
| Xây dựng và chạy | Node.js và npm | Chạy và đóng gói trang web, ứng dụng di động và các script hỗ trợ | |
| Tài liệu và thử thủ công | Swagger UI | Xem danh sách API và gọi thử từng API ngay trên trình duyệt. Tài liệu API được sinh từ chính mã nguồn | [39] |
| Tài liệu và thử thủ công | Mailpit | Hộp thư thử. Mọi thư hệ thống gửi, như mã OTP hay hóa đơn nạp ví, hiện ở đây và không gửi ra ngoài | [38] |
| Kiểm thử | JUnit 5 và Spring Boot Test | Kiểm thử từng hàm và kiểm thử cả luồng nghiệp vụ trên cơ sở dữ liệu thật ở phía máy chủ | |
| Kiểm thử | Vitest và Testing Library | Kiểm thử các màn hình của trang web | |
| Kiểm thử | Playwright | Điều khiển trình duyệt chạy theo kịch bản để kiểm thử trang web từ đầu đến cuối | |
| Kiểm thử | Jest | Kiểm thử ứng dụng di động | |
| Chất lượng mã | ESLint và trình biên dịch TypeScript | Phát hiện lỗi cú pháp và sai kiểu dữ liệu trước khi chạy | |
| Thiết kế và báo cáo | Visual Paradigm Community Edition | Vẽ biểu đồ use case, tuần tự, lớp và thực thể liên kết | [41] |
| Thiết kế và báo cáo | Mermaid | Viết biểu đồ bằng văn bản, sau đó chuyển sang Visual Paradigm | [42] |
| Thiết kế và báo cáo | Google Docs | Viết báo cáo chung của cả nhóm | |
| Trợ lý lập trình | Cursor và Claude Code | Trợ lý AI hỗ trợ viết và rà soát mã. Kết quả vẫn do thành viên đọc, kiểm thử và chịu trách nhiệm | |
