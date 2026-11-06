# UniPass

Hệ thống vé theo tài khoản cho giao thông công cộng Hà Nội. Một danh tính, một thẻ đang dùng, ví hoặc vé thời gian. Hành khách quẹt lên và quẹt xuống, hệ thống tính cước, rồi chia doanh thu cho các nhà vận hành qua hai cấp duyệt (DTi).

Hạn chốt: **20/11/2026**. Phạm vi bảng đã code: danh sách P0 trong `docs/database/00-danh-gia-va-pham-vi.md` (khoảng 38 trong 91 bảng thiết kế).

## Nghiệp vụ trọng tâm

Luồng demo: đăng ký → mua vé thời gian hoặc nạp ví → quẹt lên, quẹt xuống → giữ và hoàn cước buýt → chia DTi → hai người duyệt → gợi ý vé → một cảnh báo gian lận.

Quy tắc đã chốt:

- Tiền là số nguyên VND, cự ly là số nguyên mét. Số thực bị từ chối, không làm tròn hộ.
- Cước một lượt = giá mở cửa + cự ly × giá một km. Buýt 3.000 + 450/km. Metro 8.000 + 850/km. Công thức nằm ở **một** backend Spring Boot, Next.js chỉ hiển thị số API trả về.
- Tiền mặt: tính đến cuối tuyến, làm tròn lên 1.000 VND, không quẹt xuống. Cước điện tử không làm tròn lên.
- Buýt điện tử: lên xe thì giữ cước đến cuối tuyến (`FARE_HOLD`), xuống xe thì hoàn phần thừa (`FARE_RELEASE`). Không quẹt xuống thì không hoàn.
- Vé thời gian: quẹt lên chỉ kiểm tra hạn, không trừ ví.
- Mỗi tài khoản chỉ có một `APP_QR` hoặc `NFC_CARD` đang `ACTIVE`. QR đổi mỗi 30 giây.
- Lên buýt ở điểm dừng trong Vành đai 1 miễn phí từ 01/07/2026 đến 30/06/2027 (trừ buýt du lịch). Người từ 60 tuổi trở lên thuộc diện `FREE_POOR`.
- Bù trừ có hai cấp duyệt: trung tâm điều hành, rồi Sở Xây dựng. Người tạo kỳ không được tự duyệt.
- AI chỉ gợi ý vé và báo cảnh báo gian lận. AI không bao giờ tự đặt số tiền.

Số liệu mẫu dùng để kiểm tra:

| Trường hợp | Kết quả |
|---|---|
| Metro 2A, ga 1 → ga 2 | 8.595 VND |
| Metro 2A, ga 1 → ga 12 | 18.625 VND |
| Buýt tiền mặt 1 km | 4.000 VND |
| Vé 300.000 VND, trọng số metro 651.200 và buýt 250.800 | 216.585 + 83.415 = 300.000 |

## Ai làm phần nào

| Người | Module | Phần việc |
|---|---|---|
| Tuấn Anh | **Thu** | Giá, ví, bán vé, thẻ vật lý, khóa chống ghi trùng, gợi ý vé, phân bổ DTi (chia giá vé thời gian theo tuyến và theo tháng), Docker Compose |
| Bảo | **Đo** | Tuyến và điểm dừng, hành khách và đối tượng, quẹt và chuyến đi, cảnh báo gian lận |
| Kiên | **Chia & Duyệt** | Đăng nhập và phân quyền, kỳ bù trừ, vé lượt và tiền mặt, sao kê, duyệt hai cấp |

Chi tiết: `docs/report/00-phan-cong.md`. Giao diện giữa các module: `docs/specs/architecture/03-giao-dien-module.md`.

## Kiến trúc

Một tiến trình Spring Boot 3.4 (Java 21), một PostgreSQL 16, một giao diện Next.js. Ba module là ba nhóm tính năng trong cùng một cây gói `vn.unipass`, gọi nhau bằng hàm, không gọi HTTP nội bộ.

Phân tầng, chỉ gọi xuống dưới: `controller` → `service` → `repository` → `entity`.

- `controller`: nhận HTTP, kiểm tra dữ liệu vào, trả `ApiResponse`. Không chứa quy tắc.
- `service`: mỗi hàm là một nghiệp vụ, giữ giao dịch, kiểm tra quyền, ném `AppException`.
- `service.calculator`: công thức bằng số nguyên, test được mà không cần Spring.
- `repository`, `entity`, `dto`, `mapper`: truy vấn, ánh xạ bảng, chuyển dữ liệu.

Mọi đường dẫn API bắt đầu bằng `API_BASE_PATH` trong `.env` (mặc định `/api/v1`). Controller chỉ viết phần tài nguyên, ví dụ `/fares`.

Flyway tạo bảng lúc khởi động bằng `POSTGRES_USER`. Ứng dụng chạy bằng user `unipass_app`, không sở hữu bảng và không sửa được sổ cái. Hibernate chỉ `validate`.

## Chạy dự án

**Cần cài trước:** Git, Docker + Compose v2 (`docker compose version`), Node.js 18+ (`node -v`).

### Backend: một lệnh duy nhất

```text
bash scripts/unipass.sh start
```

Lệnh này tự làm hết, không cần sửa gì tay:

1. Tạo/hoàn thiện `.env` (`node scripts/init-env.mjs`) — điền đủ **mọi** biến mà `server/src/main/resources/application.properties` cần, không thiếu biến nào: mật khẩu Postgres, khóa ký QR thẻ ảo, mật khẩu nhân viên seed, hạn mức bằng chứng tra soát, số ngày tự xác nhận sao kê, v.v. Biến đã có trong `.env` thì giữ nguyên, không ghi đè; chỉ in tên biến vừa thêm, không in giá trị.
2. Bật sẵn 5 cờ seed dữ liệu demo (`SEED_NETWORK_DEMO`, `SEED_WALLET_DEMO`, `SEED_TICKET_DEMO`, `SEED_ENTITLEMENT_CATALOG`, `SEED_CLEARING_DEMO` = `true`) nếu `.env` mới tạo.
3. Build và chạy toàn bộ bằng Docker Compose: `postgres`, `mailpit`, `ai` (gợi ý vé), `server` — chờ đến khi mỗi service tự báo khỏe (`--wait`), không cần tự `curl` kiểm tra tay.
4. In sẵn địa chỉ API, Swagger UI, Mailpit (hộp thư OTP).

Lần đầu mất vài phút vì phải build image. Các lần sau chạy lại chỉ vài giây (đã cache).

Dừng:

```text
bash scripts/unipass.sh down
```

Lệnh này không xóa dữ liệu (volume Postgres giữ nguyên). Muốn xóa sạch để dựng lại từ đầu: `docker compose down -v`.

Cài làm lệnh ngắn `unipass` (tùy chọn, 1 lần):

```text
ln -sf "$(pwd)/scripts/unipass.sh" ~/.local/bin/unipass
```

Sau đó chỉ cần gõ `unipass start` / `unipass down` từ bất kỳ đâu. Xem các lệnh khác (`unipass test`, `unipass docs`, `unipass` chạy trực tiếp trên máy không qua Docker): `unipass help`.

Windows (không có bash): chạy 2 lệnh tương đương tay —

```powershell
node scripts\init-env.mjs
docker compose up -d --build --wait postgres mailpit ai server
```

### Frontend

```text
cd frontend
npm install
npm run dev
```

Mở `http://localhost:3000`.

### Dữ liệu demo đã seed sẵn

`unipass start` đã bật 5 cờ seed ở trên cho `.env` mới. Mỗi seeder chỉ chạy một lần (idempotent) và tự bỏ qua nếu dữ liệu đã có — xem log: `docker compose logs server | grep -i seed`.

| Cờ | Dữ liệu |
|---|---|
| `SEED_NETWORK_DEMO` | Tuyến bus/metro/BRT, điểm dừng, thiết bị AFC |
| `SEED_WALLET_DEMO` | 3 hành khách demo `pax01/02/03` + ví (pax02 có sẵn 100.000đ) |
| `SEED_TICKET_DEMO` | Nạp thêm 3.000.000đ + 20 vé đã mua cho `pax02` (cần `SEED_WALLET_DEMO=true` chạy trước) |
| `SEED_ENTITLEMENT_CATALOG` | Danh mục loại ưu đãi |
| `SEED_CLEARING_DEMO` | Tuyến/vé/phân bổ mẫu cho kỳ quyết toán 300.000đ và 500.000đ |

Muốn tắt một cờ nào, sửa `.env` rồi chạy lại `bash scripts/unipass.sh start` (script build lại container khi `.env` đổi).

### Xem nhật ký `SystemLogService` (`tblSystemLog`)

Mỗi nghiệp vụ ghi **hai chỗ khác nhau**:

| Chỗ | Là gì | Xem bằng |
|---|---|---|
| Console Spring (`@Slf4j`) | Log kỹ thuật lúc chạy: vào hàm, cảnh báo, lỗi | `docker compose logs server` |
| `tblSystemLog` | Nhật ký nghiệp vụ `SystemLogService.log(...)` (Flyway V14): tên service, tên hàm, mức, nội dung | SQL vào Postgres, mục này |

Không có màn hình / API đọc bảng này. Mở `psql` **trong** container Postgres (lấy user/db từ biến môi trường của container, không cần gõ mật khẩu):

```powershell
docker compose exec postgres sh -c "psql -U \"`$POSTGRES_USER\" -d \"`$POSTGRES_DB\""
```

Git Bash / WSL:

```text
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Trong `psql`, các dòng mới nhất:

```sql
SELECT LogId, CreatedAt, ServiceName, MethodName, LogLevel, Message
FROM tblSystemLog
ORDER BY LogId DESC
LIMIT 50;
```

Lọc theo một nghiệp vụ (ví dụ lập kỳ / job phân bổ / tính kỳ):

```sql
SELECT CreatedAt, ServiceName, MethodName, LogLevel, Message
FROM tblSystemLog
WHERE ServiceName IN ('SettlementRunService', 'PassAllocationService')
ORDER BY LogId DESC
LIMIT 50;
```

Một lệnh, không vào shell `psql` (PowerShell):

```powershell
docker compose exec postgres sh -c "psql -U \"`$POSTGRES_USER\" -d \"`$POSTGRES_DB\" -c \"SELECT LogId, CreatedAt, ServiceName, MethodName, LogLevel, left(Message, 120) AS Message FROM tblSystemLog ORDER BY LogId DESC LIMIT 30;\""
```

Cột: `LogId`, `ServiceName` (tên lớp service), `MethodName` (tên hàm), `LogLevel` (`INFO` / `WARN` / `ERROR`), `Message`, `CreatedAt` (timestamptz). Bảng **không** có user đăng nhập.

DGUI: DBeaver / pgAdmin kết nối `127.0.0.1` cổng `POSTGRES_PORT` (mặc định 5432), database `POSTGRES_DB`, user `POSTGRES_USER` — giá trị lấy từ `.env`, không commit file đó.

### Sự cố thường gặp

| Triệu chứng | Cách xử lý |
|---|---|
| `docker compose logs server` báo thiếu biến / server không healthy | `.env` còn thiếu biến. Chạy lại `node scripts/init-env.mjs`, không bao giờ ghi đè biến đã có |
| Cổng 8080 đang bận | `unipass start` tự dò cổng trống (8088, 8089, …) và in ra địa chỉ đúng, không cần tự sửa `SERVER_PORT` |
| Đổi mật khẩu Postgres mà vẫn không vào được | Database cũ còn trong volume. `docker compose down -v` rồi `unipass start` lại |
| `exec ...: operation not permitted` trong log server | Docker bản snap (AppArmor) chặn `no-new-privileges`. `init-env.mjs` tự phát hiện và thêm `SERVER_NO_NEW_PRIVILEGES=false` vào `.env`; chạy lại `unipass start` |
| Test Java (`unipass test` hoặc `cd server && sh ./mvnw test`) | Cần `unipass` script nạp `.env` trước; trên Windows dùng `scripts\unipass-test.ps1` |

## Tài liệu

| Thư mục | Nội dung |
|---|---|
| `docs/database` | Thiết kế bảng, cột, công thức. Nguồn sự thật cho dữ liệu |
| `docs/specs` | Đặc tả nghiệp vụ theo từng người phụ trách và quyết định kiến trúc |
| `docs/api` | Tài liệu API tiếng Anh, sinh tự động từ server đang chạy (`node scripts/export-openapi.mjs`) |
| `docs/report`, `docs/overview` | Chương báo cáo đồ án và bản nháp theo chức năng |
| `docs/agent` | Quy trình năm bước khi làm một task |
| `.vibe` | Hồ sơ từng task Jira: spec, kế hoạch, test, bàn giao |
| `server`, `frontend` | Backend Spring Boot và giao diện Next.js |

## Làm một task với UniBot

UniBot là agent điều phối. Gọi `UniBot <mã Jira> <việc hoặc tính năng>`. Nó phân tích và hỏi các câu nghiệp vụ còn thiếu, chờ bạn trả lời và `approve 1`, rồi tự chạy kế hoạch, code, review, test và tài liệu, dừng lại chờ `approve 4`. Task có màn hình thì UniBot dừng thêm một lần ngay sau khi code xong các màn (chỉ chạy `tsc`): bạn tự `npm run dev` trong `frontend/` để xem, nhắn chỗ cần chỉnh hoặc gửi `approve ui` / `đồng ý giao diện`; chỉ sau đó UniBot mới chạy eslint, kiểm tra và test. UniBot không bao giờ commit hay push: bạn commit. Quy trình đầy đủ: `docs/agent/orchestrator.md`, quy tắc: `CLAUDE.md` và `AGENTS.md`.
