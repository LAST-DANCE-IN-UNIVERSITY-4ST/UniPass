Mã nguồn nằm trên GitHub, mỗi công việc là một task trên Jira và có một nhánh riêng theo mã task (ví dụ nhánh `feat/UNI-28`). Nhánh được gộp vào nhánh chính qua pull request.

Bảng 1.1. Các công cụ sử dụng trong dự án

| Công cụ | Dùng để |
|---|---|
| Git, GitHub | Quản lý mã nguồn, chia nhánh theo task, gộp nhánh bằng pull request |
| Jira | Theo dõi công việc; mỗi task có mã dạng UNI-nn |
| Docker Compose | Chạy cả hệ thống demo trên một máy: một PostgreSQL, một API, một web |
| Mailpit | Hộp thư thử chạy trong Docker Compose |
| Maven Wrapper | Build và chạy backend mà không cần cài Maven riêng |
| Swagger UI (springdoc) | Xem và gọi thử các API, đồng thời xuất tài liệu API |
| JUnit 5 | Kiểm thử đơn vị và kiểm thử tích hợp phía backend |
| Vitest | Kiểm thử phía giao diện |
