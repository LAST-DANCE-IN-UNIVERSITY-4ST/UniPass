# UniPass

Hệ thống vé theo tài khoản cho giao thông công cộng Hà Nội: một danh tính, một thẻ đang dùng, ví hoặc vé thời gian, quẹt lên và quẹt xuống, rồi chia doanh thu hai cấp (DTi).

Tiền là số nguyên VND. Cự ly là mét. Công thức giá nằm ở một backend Spring Boot. Next.js chỉ hiển thị số mà API trả về.

## Kiến trúc

Một tiến trình Spring Boot, ba module trong cùng process. Module gọi nhau qua cổng đã khóa, không gọi HTTP nội bộ và không tách microservice.

| Module | Gói Java | Phần việc |
|---|---|---|
| Thu | `vn.unipass.collect` | Giá, ví, bán vé, đăng ký thẻ vật lý, khóa chống ghi trùng, gợi ý vé |
| Đo | `vn.unipass.measure` | Tuyến và điểm dừng, hành khách và đối tượng, quẹt và chuyến đi, một cảnh báo gian lận |
| Chia và duyệt | `vn.unipass.clearing` | Đăng nhập và phân quyền, phân bổ DTi, kỳ bù trừ, sao kê, duyệt hai cấp |

Trong mỗi module, phụ thuộc hướng vào trong:

- `domain` giữ tiền, mét và quy tắc. Không gọi Spring, JPA hay HTTP.
- `application` là một ca sử dụng. Đọc và ghi qua port.
- `adapter/web` nhận HTTP, đổi sang DTO, rồi gọi ca sử dụng.
- `adapter/persistence` là entity JPA và repository. Không tính lại công thức giá.

`vn.unipass.shared` chỉ có hai kiểu dùng chung: tiền VND và cự ly mét. `vn.unipass.config` giữ cấu hình tiến trình.

PostgreSQL 16 giữ dữ liệu. Flyway trong Spring Boot migrate lúc khởi động bằng user `POSTGRES_USER`. Ứng dụng đọc ghi bằng user `unipass_app`, user này không sở hữu bảng và không sửa được sổ cái. Script nằm ở `server/src/main/resources/db/migration`. `spring.sql.init` tắt. Hibernate chỉ `validate`, không tạo bảng. Log ra stdout bằng Logback của `spring-boot-starter-logging`. Image API build từ `server/Dockerfile`: nhiều tầng, user không phải root, filesystem chỉ đọc.

Phạm vi bảng là danh sách P0 trong `docs/database/00-danh-gia-va-pham-vi.md`. Bảng chỉ có trên giấy không được tạo. Cột trỏ tới bảng đó vẫn được giữ, không có khóa ngoại. Phân vùng theo ngày đã thiết kế và chưa dựng: khóa chính của bảng fact vẫn là khóa ghép `(id, businessdate)`.

## Thư mục

| Thư mục | Việc của thư mục |
|---|---|
| `docs/database` | Thiết kế bảng, cột, kiểu và công thức. Đây là nguồn sự thật cho dữ liệu. |
| `docs/specs` | Đặc tả nghiệp vụ và quyết định kiến trúc theo từng người phụ trách. |
| `docs/report` | Các chương báo cáo đồ án. |
| `docs/overview` | Bản nháp theo từng chức năng để dán vào báo cáo. |
| `docs/agent` | Quy trình năm bước khi làm một task. |
| `.vibe` | Hồ sơ của từng task Jira: spec, kế hoạch, test, bàn giao. |
| `.cursor` và `.claude` | Rule và skill cho agent. Không chứa mã nghiệp vụ. |
| `server` | Backend Spring Boot. `pom.xml` và Maven Wrapper, mã Java dưới `src/main/java/vn/unipass`, migration dưới `src/main/resources/db/migration`, image trong `Dockerfile`. |
| `frontend` | Giao diện Next.js. |

## Chạy

Cần Docker. Postgres dùng `postgres:16-alpine`. API build từ `server/Dockerfile`.

```text
Copy-Item .env.example .env
```

Điền `POSTGRES_PASSWORD` và `POSTGRES_APP_PASSWORD` trong `.env`. Hai mật khẩu này khác nhau. File `.env` không được commit. Không đưa mật khẩu vào image.

```text
docker compose up -d --build
```

Postgres chỉ lắng nghe trên `127.0.0.1` cổng `POSTGRES_PORT` (mặc định 5432). API lắng nghe `SERVER_PORT` (mặc định 8080). Nếu cổng 8080 đã có process khác, đặt `SERVER_PORT` sang cổng trống trước khi `docker compose up`. Trong mạng Compose, API nối tới host `postgres` cổng 5432. Khi process Spring Boot lên, Flyway áp `V01` đến `V13`. Sẵn sàng khi `http://localhost:<SERVER_PORT>/actuator/health/readiness` trả về UP.

Test migration, khi Postgres đang chạy và biến trong `.env` đã có trong môi trường:

```text
cd server
./mvnw test
```

Image Docker bỏ qua test vì lúc build không có Postgres. Muốn dựng lại schema thì xóa volume `unipass_unipass_pg` rồi `docker compose up -d` lại.

Các file SQL chỉ tạo bảng P0. Chưa có dữ liệu giá, tuyến hay vé mẫu.
