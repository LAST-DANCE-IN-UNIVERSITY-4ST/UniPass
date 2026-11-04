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

Làm lần lượt từng bước. Các lệnh chạy được trên Ubuntu, macOS và Windows (PowerShell). Chỗ nào khác nhau có ghi riêng.

**Cần cài trước**

- Git.
- Docker (Docker Desktop trên Windows và macOS, Docker Engine trên Linux) kèm Compose v2. Kiểm tra: `docker compose version`.
- Node.js 18 trở lên, cho giao diện và công cụ sinh tài liệu. Kiểm tra: `node -v`.
- JDK 21, chỉ khi muốn chạy test Java ngoài Docker.

**Các bước**

1. Lấy mã nguồn.

   ```text
   git clone <địa-chỉ-repo> UniPass
   cd UniPass
   ```

2. Tạo `.env` bằng một lệnh. Script copy từ `.env.example`, điền các giá trị mặc định (`API_BASE_PATH=/api/v1`, cổng, tên database, thời hạn token) và tự sinh mật khẩu Postgres và khóa JWT ngẫu nhiên. Script cũng thử Docker một lần: nếu máy chặn `no-new-privileges` (Docker bản snap có AppArmor) nó tự thêm `SERVER_NO_NEW_PRIVILEGES=false`. Nó chỉ in tên biến, không in giá trị, và không ghi đè giá trị bạn đã đặt. Chạy lại bao nhiêu lần cũng được.

   ```text
   node scripts/init-env.mjs
   ```

3. (Tùy chọn) Mở `.env` để xem hoặc đổi giá trị. `.env` không được commit. Các biến:

   | Biến | Mặc định | Ghi chú |
   |---|---|---|
   | `POSTGRES_DB` | `unipass` | Tên database |
   | `POSTGRES_USER` | `unipass` | Chủ sở hữu bảng, dùng cho Flyway |
   | `POSTGRES_PASSWORD` | sinh ngẫu nhiên | Mật khẩu của `POSTGRES_USER` |
   | `POSTGRES_APP_USER` | `unipass_app` | User ứng dụng. Giữ nguyên giá trị này |
   | `POSTGRES_APP_PASSWORD` | sinh ngẫu nhiên | Khác `POSTGRES_PASSWORD` |
   | `POSTGRES_PORT` | `5432` | Cổng Postgres trên máy. Đổi nếu bận |
   | `SERVER_PORT` | `8080` | Cổng API trên máy. Đổi nếu bận |
   | `API_BASE_PATH` | `/api/v1` | Bắt đầu bằng `/`, không kết thúc bằng `/` |
   | `SERVER_NO_NEW_PRIVILEGES` | bỏ trống (hoặc `false` nếu script phát hiện máy chặn) | Chỉ cho máy dev bị lỗi `exec ...: operation not permitted` |
   | `JWT_SECRET_KEY` | sinh ngẫu nhiên, 128 ký tự | Khóa ký token |
   | `JWT_ACCESS_TOKEN_EXPIRATION` | `3600000` | Mili giây (1 giờ) |
   | `JWT_REFRESH_TOKEN_EXPIRATION` | `604800000` | Mili giây (7 ngày) |

   Không đưa mật khẩu vào mã nguồn hay image.

4. Kiểm tra cấu hình Compose đọc được `.env`:

   ```text
   docker compose config -q
   ```

   Không in gì là đúng. Báo `variable is not set` nghĩa là `.env` còn thiếu biến.

5. Dựng và chạy toàn bộ (Postgres và API). Lần đầu mất vài phút vì phải build.

   ```text
   docker compose up -d --build
   ```

6. Chờ API sẵn sàng. Trước hết xem cả hai container đang chạy: `docker compose ps` phải hiện `postgres` và `server` đều `Up`. Nếu `server` là `Exited`, chạy `docker compose logs server` để đọc lỗi (xem bảng sự cố bên dưới). Lệnh dưới in `UP` khi xong. Nếu chưa, đợi vài giây rồi chạy lại.

   ```text
   # Ubuntu, macOS
   curl -s http://localhost:8080/actuator/health/readiness

   # Windows PowerShell
   Invoke-RestMethod http://localhost:8080/actuator/health/readiness
   ```

   Đổi `8080` nếu bạn đặt `SERVER_PORT` khác. Xem log khi cần: `docker compose logs -f server`.

7. Mở tài liệu API và thử gọi.

   - Swagger UI: `http://localhost:8080/swagger-ui.html` (chọn nhóm Collect, Measure hoặc Clearing).
   - Thử báo giá buýt 1 km. Kết quả đúng là `fareVnd` = 3450.

   ```text
   # Ubuntu, macOS
   curl -s -X POST http://localhost:8080/api/v1/fares/quote -H "Content-Type: application/json" -d '{"transportMode":"BUS","distanceMetres":1000}'

   # Windows PowerShell
   Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/fares/quote -ContentType "application/json" -Body '{"transportMode":"BUS","distanceMetres":1000}'
   ```

   Nếu bạn đổi `API_BASE_PATH`, thay `/api/v1` bằng giá trị đó.

8. Chạy giao diện Next.js (cổng 3000).

   ```text
   cd frontend
   npm install
   npm run dev
   ```

   Mở `http://localhost:3000`. Frontend hiện chỉ có trang mẫu, chưa có màn hình đăng nhập.

9. Chạy test migration (cần Postgres đang chạy từ bước 5 và các biến `POSTGRES_*` có trong môi trường shell).

   ```text
   # Ubuntu, macOS
   set -a; . ./.env; set +a
   cd server
   sh ./mvnw test

   # Windows PowerShell (recommended: loads .env + starts Postgres)
   .\scripts\unipass-test.ps1
   # Or one test class:
   .\scripts\unipass-test.ps1 -TestClasses "TapRideScenarioTest,RideQueryScenarioTest,Ring1WaiverCalculatorTest"

   # Manual: nạp .env rồi mvnw (Maven không đọc .env tự động)
   Get-Content .env | ForEach-Object {
     if ($_ -match '^\s*([^#=\s]+)\s*=\s*(.*)$') {
       $v = $matches[2].Trim().Trim('"').Trim("'")
       if ($v -ne "") { Set-Item "env:$($matches[1])" $v }
     }
   }
   cd server
   .\mvnw.cmd test
   ```

10. Dừng và dọn.

    ```text
    docker compose down        # dừng, giữ dữ liệu
    docker compose down -v     # dừng và xóa database để dựng lại schema từ đầu
    ```

**Đổi biến trong `.env` thì chạy lại thế nào**

Docker Compose chỉ đọc `.env` lúc chạy `docker compose up`. Container đang chạy giữ giá trị cũ, và `docker compose restart` không đọc lại `.env`. Làm lần lượt:

1. Sửa `.env` và lưu. Mỗi biến một dòng, không dính hai biến vào nhau (`SERVER_PORT=8088POSTGRES_PORT=5435` là sai).
2. Xóa biến cũ còn trong terminal. Biến đặt trong shell **thắng** `.env`. Bước 9 ở trên nạp `.env` vào shell, nên sau khi chạy test phải xóa hoặc mở terminal mới.

   ```text
   # Ubuntu, macOS
   unset POSTGRES_PORT SERVER_PORT API_BASE_PATH JWT_SECRET_KEY POSTGRES_PASSWORD POSTGRES_APP_PASSWORD

   # Windows PowerShell
   Remove-Item Env:POSTGRES_PORT, Env:SERVER_PORT, Env:API_BASE_PATH, Env:JWT_SECRET_KEY, Env:POSTGRES_PASSWORD, Env:POSTGRES_APP_PASSWORD -ErrorAction SilentlyContinue
   ```

3. Xem giá trị mà Compose **thực sự đọc** (bước này quan trọng nhất; nếu sai thì mọi lệnh sau đều chạy với giá trị cũ):

   ```text
   # Ubuntu, macOS
   docker compose config --environment | grep -E '^(POSTGRES_PORT|SERVER_PORT|API_BASE_PATH)='

   # Windows PowerShell
   docker compose config --environment | Select-String '^(POSTGRES_PORT|SERVER_PORT|API_BASE_PATH)='
   ```

   Kết quả phải đúng số bạn vừa đặt. Nếu vẫn hiện số cũ: file `.env` chưa lưu, bạn sửa nhầm file (`.env.example` không được Compose đọc), hoặc `cp .env.example .env` đã ghi đè `.env` bằng giá trị mặc định. Sửa lại `.env`, rồi chạy lại lệnh này. Đừng chạy `docker compose up` khi chưa thấy số đúng.

4. Áp dụng. Chọn lệnh theo biến bạn đổi:

   | Biến đổi | Lệnh |
   |---|---|
   | `SERVER_PORT`, `POSTGRES_PORT`, `API_BASE_PATH`, `JWT_*`, `SERVER_NO_NEW_PRIVILEGES` | `docker compose up -d --force-recreate` |
   | Đổi mã Java hoặc `Dockerfile` | `docker compose up -d --build` |
   | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_APP_PASSWORD` | `docker compose down -v` rồi `docker compose up -d --build` |

   Nhóm cuối phải xóa volume: Postgres chỉ đọc các biến này lần đầu tạo database, đổi sau đó không có tác dụng với dữ liệu cũ. **`-v` xóa toàn bộ dữ liệu.**

5. Kiểm tra cổng thật đang mở: `docker compose ps`. Cột PORTS phải hiện giá trị mới, ví dụ `0.0.0.0:8088->8080/tcp`. Dùng cổng đó khi gọi API: `http://localhost:8088/swagger-ui.html`.

**Sự cố thường gặp**

| Triệu chứng | Cách xử lý |
|---|---|
| `variable is not set` khi `docker compose up` | Thiếu biến trong `.env`. Chạy lại `node scripts/init-env.mjs` |
| API thoát ngay, log báo `API_BASE_PATH must start with '/'` | Sửa `API_BASE_PATH`, ví dụ `/api/v1` |
| Đổi `SERVER_PORT` hoặc `POSTGRES_PORT` mà Docker vẫn chạy cổng cũ | Biến đặt trong terminal đang thắng `.env`, hoặc container chưa được tạo lại. Làm các bước ở mục «Đổi biến trong `.env`» |
| `invalid hostPort: 8088POSTGRES_PORT=5435` | Hai biến bị dính trên một dòng trong `.env`. Tách mỗi biến một dòng |
| `Bind for 0.0.0.0:5432 failed: port is already allocated` | Một container khác trên máy (dự án khác) đang giữ cổng đó. Xem ai giữ: `docker ps --format '{{.Names}} {{.Ports}}'`. Đặt `POSTGRES_PORT` hoặc `SERVER_PORT` sang cổng trống, kiểm tra bằng lệnh ở bước 3 của mục «Đổi biến trong `.env`», rồi `docker compose up -d --force-recreate` |
| `port is already allocated` | Đặt `SERVER_PORT` hoặc `POSTGRES_PORT` sang cổng trống rồi `docker compose up -d` lại |
| Đổi mật khẩu Postgres mà vẫn không vào được | Database cũ còn trong volume. Chạy `docker compose down -v` rồi lên lại |
| `exec /opt/java/...: operation not permitted` trong `docker compose logs server` | Docker trên máy này (thường là bản snap có AppArmor) chặn `no-new-privileges`. Thêm `SERVER_NO_NEW_PRIVILEGES=false` vào `.env` rồi `docker compose up -d` lại. Chỉ dùng cho máy dev |
| Mở `swagger-ui.html` không có gì, `curl` báo lỗi kết nối | Container `server` đã thoát. `docker compose ps -a` thấy `Exited`. Đọc `docker compose logs server`. Lỗi `operation not permitted` xử lý ở dòng trên |
| `curl` trả về trang web lạ hoặc rỗng | Cổng `SERVER_PORT` đang bị chương trình khác giữ. Kiểm tra bằng `ss -ltnp \| grep 8080` (Linux) hoặc `netstat -ano \| findstr 8080` (Windows), rồi đổi `SERVER_PORT` |
| `Permission denied` khi chạy `./mvnw` | Dùng `sh ./mvnw` hoặc `chmod +x server/mvnw` |

**Dữ liệu demo (seed)**

Mặc định DB chỉ có bảng rỗng. Bật từng cờ trong `.env` rồi chạy lại `docker compose up -d` (đổi `environment:` của service `server` nên Compose tự tạo lại container):

| Biến | Bật gì |
|---|---|
| `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD` | Tài khoản nhân viên (luôn chạy, không phải cờ bật/tắt) |
| `SEED_NETWORK_DEMO=true` | Tuyến bus/metro/BRT, điểm dừng, thiết bị AFC |
| `SEED_WALLET_DEMO=true` | 3 hành khách demo `pax01/02/03` + ví (pax02 có sẵn 100.000đ) |
| `SEED_ENTITLEMENT_CATALOG=true` | Danh mục loại ưu đãi (chưa gán cho hành khách cụ thể) |

Xem log để biết seeder có chạy không (không phải log Flyway — đây là `CommandLineRunner` ghi qua `@Slf4j`): `docker compose logs server | grep -i seed`. Mỗi seeder chỉ chạy một lần; thấy dòng "already exist, nothing to do" nghĩa là đã có dữ liệu từ trước.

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
