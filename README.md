# UniPass

Hệ thống vé theo tài khoản cho giao thông công cộng Hà Nội: một danh tính, một thẻ đang dùng, ví hoặc vé thời gian, quẹt lên và quẹt xuống, rồi chia doanh thu cho nhà vận hành qua hai cấp duyệt (DTi). Hạn chốt tài liệu: **20/11/2026**. Phạm vi code: danh sách P0 trong `docs/database/00-danh-gia-va-pham-vi.md`.

## Nghiệp vụ

- Tiền là số nguyên VND, cự ly là số nguyên mét. Số thực bị từ chối, không làm tròn hộ.
- Cước = giá mở cửa + cự ly × giá một km. Buýt 3.000 + 450/km, metro 8.000 + 850/km. Công thức chỉ nằm ở backend Spring Boot; web và mobile chỉ hiển thị số API trả về.
- Tiền mặt: tính đến cuối tuyến, làm tròn lên 1.000 VND. Cước điện tử không làm tròn lên.
- Buýt điện tử: lên xe giữ cước đến cuối tuyến (`FARE_HOLD`), xuống xe hoàn phần thừa (`FARE_RELEASE`); không quẹt xuống thì không hoàn.
- Metro đi bằng ví: vào ga kiểm tra số dư tối thiểu 8.000 VND, ra ga trừ một lần đúng cặp ga.
- Vé thời gian: quẹt lên chỉ kiểm tra hạn; quẹt xuống để thống kê và chia DTi, không trừ ví.
- Chuyến buýt có trợ giá, cả điểm lên và điểm xuống đều trong Vành đai 1 (9 phường theo NQ 57/2025): miễn phí từ 01/07/2026 đến 30/06/2027 (NQ 68/2026). Buýt du lịch không miễn.
- Quên quẹt xuống rồi quẹt lên phương tiện khác: chuyến cũ được chốt (buýt giữ nguyên khoản đã giữ, metro tính đến ga cuối), tạo chuyến mới. Quẹt lên lặp trong cùng một chuyến chỉ tính một lần.
- Buýt có đầu đọc trên xe (cửa lên, cửa xuống). Điểm dừng xác định bằng GPS trong bán kính `GPS_STOP_RADIUS_METERS`; metro và BRT quẹt ở cổng ga.
- Mua vé: chọn vé, xác thực CCCD (đọc tự động), chọn đối tượng miễn giảm nếu có (kèm ảnh khuôn mặt làm minh chứng), xác nhận, trả bằng ví và PIN. Thẻ QR kích hoạt ngay khi CCCD xác thực, không cần mua vé; QR đổi mỗi 30 giây; mỗi tài khoản chỉ một thẻ `ACTIVE`.
- Hồ sơ miễn giảm luôn do nhân viên duyệt. Màn cổng chỉ hiện ảnh mặt của khách miễn giảm (nhóm miễn phí, hoặc nhóm ưu tiên đang dùng vé ưu tiên).
- Bù trừ có hai cấp duyệt: trung tâm điều hành, rồi Sở Xây dựng. Người tạo kỳ không được tự duyệt.
- AI chỉ gợi ý vé và báo cảnh báo gian lận, không bao giờ đặt số tiền.

Số liệu chuẩn: metro 2A ga 1 → 2 = 8.595 VND; ga 1 → 12 = 18.625 VND; buýt tiền mặt 1 km = 4.000 VND; vé 300.000 VND chia 216.585 + 83.415.

## Kiến trúc

| Thành phần | Công nghệ |
|---|---|
| `server/` | Spring Boot 3.4, Java 21, một tiến trình, gói `vn.unipass`. Phân tầng `controller` → `service` → `repository` → `entity`, công thức ở `service.calculator` |
| Cơ sở dữ liệu | PostgreSQL 16, Flyway tạo bảng lúc khởi động |
| `frontend/` | Next.js 16, Ant Design 6, Tailwind 4 (vi/en) |
| `mobile/` | Expo, app hành khách |
| `api/` | FastAPI, chỉ chấm điểm gợi ý vé, không đụng tiền |
| Docker Compose | `postgres`, `server`, `ai`, `mailpit`, `redis`, `logview`, `log-collector` (web chạy bằng `npm run dev`) |

Mọi đường dẫn API bắt đầu bằng `API_BASE_PATH` trong `.env` (mặc định `/api/v1`). Phân công: `docs/report/00-phan-cong.md`.

## Chạy dự án

Cần cài: Git, Docker + Compose v2, Node.js 18+ (chỉ để tạo `.env` một lần). Cách chạy giống hệt trên Ubuntu và Windows (PowerShell, CMD hoặc Git Bash).

```bash
node scripts/init-env.mjs        # chỉ lần đầu: tạo .env với mật khẩu ngẫu nhiên, biến đã có thì giữ nguyên
docker compose up -d --build     # dựng backend, Postgres, Redis, Mailpit, AI, log viewer
cd frontend && npm install && npm run dev    # web ở http://localhost:3000
```

Lệnh `docker compose` tự làm hết phần server: build backend và AI, chạy Postgres, Flyway tạo bảng, rồi tự nạp dữ liệu (mạng lưới thật metro 2A, 3.1, BRT_01, 7 tuyến Transerco, Vành đai 1, xe và đầu đọc, tài khoản nhân viên, hành khách mẫu và ví, danh mục miễn giảm, dữ liệu bù trừ mẫu). Lần đầu mất vài phút vì phải build image. Chờ đến khi `docker compose ps` báo `server` là `healthy`.

Web chạy bằng `npm run dev` trong `frontend/`. Lần đầu cần tạo `frontend/.env.local` bằng cách copy `frontend/.env.example`, rồi đặt `API_URL` trỏ tới backend (cổng `SERVER_PORT` trong `.env`, mặc định 8080) và `NEXT_PUBLIC_API_BASE_PATH` giống `API_BASE_PATH`.

| Địa chỉ | Dùng để |
|---|---|
| `http://localhost:3000` | Web hành khách và nhân viên (cổng AFC `/gate`), chạy bằng `npm run dev` |
| `http://localhost:8080/swagger-ui.html` | Swagger của backend |
| `http://localhost:8025` | Mailpit: mọi mail OTP |
| `http://localhost:3010` | Xem nhật ký nghiệp vụ (`tblSystemLog`) |

Mật khẩu của mọi tài khoản nhân viên mẫu là `SEED_STAFF_PASSWORD` trong `.env` (email dạng `<tên>@unipass.local`, danh sách trong `StaffSeeder.java`). Hành khách mẫu: `pax01`, `pax02`, `pax03` cùng tên miền đó; pax02 có sẵn 100.000 đ.

Tại Transerco và Metro Hà Nội, nhân viên vận hành (`OPERATOR_STAFF`) vào thẳng **Cổng soát vé** và có thể mở **Cảnh báo gian lận**. Quản lý vận hành (`OPERATOR_MANAGER`) vào **Tổng quan** để xem thống kê của đơn vị và có thể mở **Cảnh báo gian lận**. Quyền soát vé chỉ dành cho nhân viên vận hành.

| Đơn vị | Nhân viên | Quản lý |
|---|---|---|
| Transerco | `transerco.operator-staff` | `transerco.operator-manager` |
| Metro Hà Nội | `metro.operator-staff` | `metro.operator-manager` |

Mở **Tài khoản thử nghiệm** trên trang đăng nhập để chọn tài khoản theo đơn vị. Khi có mật khẩu demo, trang tự gửi biểu mẫu và tiếp tục bước OTP nếu được yêu cầu. Nếu chưa cấu hình mật khẩu, trang chỉ điền email. Chỉ bật đăng nhập nhanh trong môi trường demo vì trình duyệt có thể đọc các biến `NEXT_PUBLIC_*`.

Khi backend khởi động, Flyway áp dụng V62 và V63 để tạo vai trò quản lý và giới hạn quyền. `StaffSeeder` tạo các tài khoản quản lý còn thiếu. Nếu email quản lý đã thuộc về nhân sự đang hoạt động của đúng đơn vị, hệ thống giữ nguyên tài khoản và mật khẩu, chỉ bổ sung vai trò quản lý nếu chưa từng được cấp.

Dừng: `docker compose down` (giữ dữ liệu). Xóa sạch để dựng lại từ đầu, kể cả sau khi pull migration mới: `docker compose down -v`.

Muốn đọc CCCD tự động hoặc lưu ảnh minh chứng, điền `GEMINI_API_KEY` và khóa lưu ảnh (`CLOUDINARY_*`) vào `.env` rồi chạy lại `docker compose up -d --build`. Không có khóa thì phần đó báo chưa cấu hình, các phần còn lại vẫn chạy.

Phím tắt cho Ubuntu / WSL / Git Bash: `bash scripts/unipass.sh start` làm hai bước đầu và tự đổi cổng API nếu 8080 bận; `bash scripts/unipass.sh down` để dừng.

### Mobile (tùy chọn)

```bash
cd mobile && npm install && npx expo start
```

Git Bash trên Windows: chạy `export MSYS2_ENV_CONV_EXCL=API_BASE_PATH` trước khi chạy server bằng Maven.

### Chạy test

| Việc | Ubuntu / WSL / Git Bash | Windows PowerShell |
|---|---|---|
| Test backend (cần Postgres đang chạy) | `bash scripts/unipass.sh test ClassA,ClassB` | `.\scripts\unipass-test.ps1 -TestClasses "FareCalculatorTest"` |
| Web | `cd frontend && npm test` | giống Ubuntu, chạy ở PowerShell |
| Mobile | `cd mobile && npm test` | giống Ubuntu |
| Sinh lại `docs/api` | `bash scripts/unipass.sh docs` | `node scripts/export-openapi.mjs` |

### Sự cố thường gặp

| Triệu chứng | Cách xử lý |
|---|---|
| Server không healthy, báo thiếu biến | Chạy lại `node scripts/init-env.mjs`, rồi `docker compose up -d --build` và xem `docker compose logs server` |
| Đổi mật khẩu Postgres mà không vào được | Dữ liệu cũ còn trong volume: `docker compose down -v` rồi chạy lại |
| Sau khi pull có migration mới mà lỗi Flyway | Xóa volume như trên (`docker compose down -v`) |
| `operation not permitted` trong log server (Docker snap) | `init-env.mjs` tự thêm `SERVER_NO_NEW_PRIVILEGES=false`; chạy lại |

Log kỹ thuật: `docker compose logs server`. Nhật ký nghiệp vụ nằm ở bảng `tblSystemLog`, xem qua `http://localhost:3010`.

## Tài liệu

| Thư mục | Nội dung |
|---|---|
| `docs/database` | Thiết kế bảng, công thức, văn bản pháp lý căn cứ (`van-ban-can-cu.md`) |
| `docs/specs` | Đặc tả nghiệp vụ theo người phụ trách |
| `docs/api` | API tiếng Anh, sinh tự động từ server, không sửa tay |
| `docs/report`, `docs/overview` | Chương báo cáo đồ án và bản nháp theo chức năng |
| `docs/agent` | Quy trình năm bước khi làm một task |
| `.vibe/<mã Jira>` | Hồ sơ từng task: spec, kế hoạch, test, bàn giao |

## Làm một task với UniBot

Gọi `UniBot <mã Jira> <việc cần làm>`. UniBot phân tích và hỏi câu nghiệp vụ còn thiếu, chờ `approve 1`, rồi tự lập kế hoạch, code, review, test và viết tài liệu, dừng chờ `approve 4`. Task có màn hình thì dừng thêm một lần để bạn xem giao diện và gửi `approve ui`. UniBot không bao giờ commit hay push: bạn commit. Chi tiết: `docs/agent/orchestrator.md`, `CLAUDE.md`.
