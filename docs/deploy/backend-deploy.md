# Hướng dẫn deploy backend UniPass (Render và Oracle VM)

Tài liệu của UNI-79 (10/11/2026), chỉ là hướng dẫn: **không có lệnh nào ở đây đã được chạy**, không có secret nào được ghi. Mọi con số về gói miễn phí cần kiểm lại trên trang chính thức ngay trước khi deploy, vì nhà cung cấp đổi chính sách.

## 1. Dự án cần chạy những gì

Nguồn: `docker-compose.yml`, `server/Dockerfile`, `frontend/next.config.ts`, `scripts/init-env.mjs`.

| Thành phần | Công nghệ | Ghi chú cho việc deploy |
|---|---|---|
| Backend `server` | Spring Boot 3.4, Java 21, Docker (`server/Dockerfile`) | Cổng 8080, health `GET /actuator/health/readiness`. Flyway chạy khi khởi động. |
| Cơ sở dữ liệu | **PostgreSQL 16** (không phải MySQL) | Flyway tự tạo role `unipass_app` (callback `AppDatabaseRoleCallback`, `docker/postgres/init/01-app-role.sh`), nên tài khoản `POSTGRES_USER` phải có quyền tạo role. Trên Postgres do nhà cung cấp quản lý cần kiểm điều này trước (chưa kiểm chứng với Render). |
| Frontend | Next.js | Gọi API **cùng origin** qua `rewrites` (`API_URL` + `NEXT_PUBLIC_API_BASE_PATH`), nên cookie phiên `SESSION` (SameSite=Lax) hoạt động và không cần CORS. Frontend phải được deploy theo (Render Web Service, Oracle VM, hoặc nơi khác) và phải tới được backend qua `API_URL`. |
| Thư điện tử | Mailpit trong compose (SMTP dev) | Đăng nhập nhân viên có OTP qua mail, đăng ký hành khách cũng vậy. Ngoài compose cần một máy chủ SMTP thật; Render không có sẵn SMTP. |
| `ai` (FastAPI chấm điểm gợi ý vé) | Python | Tuỳ chọn: khi không gọi được, hệ thống dùng xác suất trung tính (`AI_RECOMMENDATION_TIMEOUT_MS`). |
| Lưu tệp bằng chứng | Supabase Storage (ngoài) | `SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET`. Không có thì chỉ tính năng tải bằng chứng lỗi. |
| Cổng thanh toán | ZaloPay Sandbox | Callback cần URL HTTPS khi lên tên miền (mục 5). Máy local xác nhận bằng query khi khách quay về. |

## 2. So sánh

| Tiêu chí | Render (miễn phí) | Oracle Cloud VM (Always Free) | Google Cloud Run (ghi chú) |
|---|---|---|---|
| Chạy đủ bộ như compose | Không: mỗi thành phần là một dịch vụ riêng; không có Mailpit/SMTP | **Có**: `docker compose up` nguyên bộ trên một máy | Không có Postgres miễn phí đi kèm |
| Giới hạn đã xác minh | Ngủ sau 15 phút không có request, thức dậy ~1 phút; 750 giờ/tháng/workspace; Postgres miễn phí **hết hạn sau 30 ngày** (+14 ngày ân hạn), 1 GB, không sao lưu; ổ đĩa tạm; "không dành cho production" ([Render Free](https://render.com/docs/free)) | Tài liệu Oracle ghi Ampere A1 tới 4 OCPU/24 GB ([Always Free](https://docs.oracle.com/iaas/Content/FreeTier/resourceref.htm)). **Chưa xác minh:** có nguồn thứ ba nói hạn mức đã giảm một nửa từ 15/06/2026; có cơ chế thu hồi VM nhàn rỗi | Hạn mức theo request (nguồn tìm kiếm: 2 triệu request, 180.000 vCPU-giây, 360.000 GiB-giây, vùng Tier 1), cần tài khoản billing ([giá](https://cloud.google.com/run/pricing)); trang giá không tải được nội dung khi nghiên cứu |
| Công sức | Thấp nhất | Cao nhất: tự cài Docker, HTTPS, vá lỗi, sao lưu | Trung bình |
| Rủi ro lúc demo | Dịch vụ ngủ: phải "làm nóng" trước buổi demo | Phải còn hạn mức và VM không bị thu hồi; đăng ký cần thẻ | Khởi động lạnh của Spring |
| Hợp với dự án | Nhanh nhất để có URL công khai; thiếu SMTP | **Giống môi trường dev nhất** | Kém hợp |

## 3. Đề xuất

**Ưu tiên Oracle VM chạy nguyên `docker-compose.yml`** cho demo, vì dự án có 4–5 thành phần, có OTP qua mail (Mailpit đã được duyệt và chạy sẵn trong compose), và frontend gọi cùng origin. **Phương án nhanh/dự phòng: Render** (backend + frontend + Postgres), kèm một SMTP ngoài. Cloud Run để sau.

Điều kiện để chọn Oracle: tạo được tài khoản và còn hạn mức A1 trong console (kiểm trực tiếp, đừng tin con số trong tài liệu này), và chấp nhận tự làm HTTPS. Nếu không đạt thì dùng Render.

Cả hai nền tảng đều không phải production: dùng cho demo, đồ án, kiểm thử.

## 4. Các bước

### 4.1 Oracle VM (compose)

1. Tạo VM Ubuntu (shape Ampere A1 Flex hoặc AMD micro theo hạn mức hiện có), gắn IP công khai. Mở trong Security List chỉ cổng 22 (SSH) và 80/443 (web). **Không** mở 5432, 8025, 1025.
2. Cài Docker Engine và Docker Compose plugin theo tài liệu Docker cho Ubuntu.
3. `git clone` kho mã. Chạy `node scripts/init-env.mjs` để tạo `.env` (script sinh bí mật ngẫu nhiên, chỉ in tên khoá). Sandbox ZaloPay công khai đã có trong `.env.example` (`ZALOPAY_APP_ID`, `ZALOPAY_KEY1`, `ZALOPAY_KEY2`). Bổ sung SMTP thật nếu không dùng Mailpit, Supabase nếu cần. **Không** dán giá trị vào chat hay commit `.env`.
4. Đặt `CORS_ALLOWED_ORIGINS` theo tên miền web thật, `SEED_NETWORK_DEMO=true` nếu muốn dữ liệu demo (gồm ga thật của UNI-79), `PAYMENT_DIRECT_TOPUP_ENABLED=false`.
5. `docker compose up -d --build`; xem `docker compose ps` và nhật ký `server` tới khi `readiness` lên `UP`.
6. HTTPS: đặt một reverse proxy trước web (cổng 80/443) và cấp chứng chỉ (Let's Encrypt). Công cụ này (Caddy hay nginx+certbot) **chưa nằm trong danh sách đã duyệt** của `docs/agent/orchestrator.md`: cần duyệt trước khi dùng.
7. Đọc mã OTP trong Mailpit qua đường hầm SSH (`ssh -L 8025:127.0.0.1:8025 …`), vì giao diện Mailpit chỉ gắn `127.0.0.1`.
8. Giữ VM "không nhàn rỗi" bằng chính lưu lượng demo; kiểm cảnh báo thu hồi trong console. Sao lưu: `pg_dump` định kỳ ra máy khác.

### 4.2 Render

1. Tạo **Postgres** (miễn phí hết hạn sau 30 ngày: tạo sát ngày demo, ghi nhớ ngày hết hạn). Lấy host, tên DB, user/mật khẩu từ trang dịch vụ.
2. Tạo **Web Service** cho backend: chọn runtime Docker, thư mục gốc `server`, Dockerfile `server/Dockerfile`, health check `/actuator/health/readiness`. Điền biến môi trường theo mục 6 (`POSTGRES_HOST` v.v. từ bước 1). Kiểm tra role `unipass_app` được tạo (nếu tài khoản không đủ quyền, đây là chỗ sẽ lỗi khi Flyway chạy).
3. Tạo **Web Service** thứ hai cho frontend (Node: `npm ci && npm run build`, khởi chạy `npm start`), đặt `API_URL` trỏ tới URL nội bộ/công khai của backend và `NEXT_PUBLIC_API_BASE_PATH` khớp `API_BASE_PATH`.
4. Mail OTP trên **gói free Render**: đặt `MAIL_TRANSPORT=resend_api`, `MAIL_PASSWORD` = API key Resend (`re_...`), `MAIL_FROM=onboarding@resend.dev` (hoặc domain đã xác minh). Render free **chặn SMTP** cổng 587 — không dùng `MAIL_TRANSPORT=smtp` ở đó. Tùy chọn `MAIL_DEMO_SINK_TO` để mọi thư về một inbox demo. Local vẫn dùng Mailpit (`MAIL_TRANSPORT=smtp`).
5. Dịch vụ miễn phí ngủ sau 15 phút: mở trang và gọi API trước buổi demo ~2 phút để "làm nóng". Dùng công cụ ping ngoài để giữ thức là thêm công cụ chưa duyệt.
6. Ổ đĩa tạm: ảnh thẻ vật lý lưu ở `PHYSICAL_CARD_UPLOAD_DIR` sẽ mất khi dịch vụ ngủ; chỉ dùng cho demo.

## 5. ZaloPay Sandbox khi đã có URL công khai

Nguồn: [ZaloPay API v2](https://developer.zalopay.vn/v2/general/overview.html). Các bước trên máy local: [zalopay-sandbox.md](zalopay-sandbox.md).

- `ZALOPAY_REDIRECT_URL` = `https://<tên-miền-web>/wallet/topup-result`.
- `ZALOPAY_CALLBACK_URL` = `https://<tên-miền-api>/<API_BASE_PATH>/payments/zalopay/callback` (HTTPS, cổng 443). Không có callback thì hệ thống vẫn xác nhận bằng `v2/query` khi khách quay về.
- `ZALOPAY_ENABLED=true` cùng `ZALOPAY_APP_ID`, `ZALOPAY_KEY1`, `ZALOPAY_KEY2`. Bộ sandbox công khai nằm trong FAQ của ZaloPay và trong `.env.example`. Mọi giao dịch sandbox là **tiền giả lập**; màn nạp có nhãn SANDBOX.

## 6. Biến môi trường (chỉ tên)

Nhóm và ý nghĩa; danh sách đầy đủ và giá trị mặc định cho dev nằm ở `scripts/init-env.mjs`.

| Nhóm | Khoá |
|---|---|
| Postgres | `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_APP_USER`, `POSTGRES_APP_PASSWORD` |
| API | `SERVER_PORT`, `API_BASE_PATH`, `CORS_ALLOWED_ORIGINS` |
| Phiên và OTP | `AUTH_STAFF_SESSION_IDLE_TIMEOUT`, `AUTH_STAFF_SESSION_MAX_LIFETIME`, `AUTH_PASSENGER_SESSION_MAX_LIFETIME`, `AUTH_OTP_*`, `AUTH_LOGIN_*` |
| Mail | `MAIL_TRANSPORT` (`smtp` \| `resend_api`), `MAIL_RESEND_API_URL`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_DEMO_SINK_TO`, `MAIL_SMTP_*` (chỉ khi `smtp`; dev Mailpit: auth/tls `false`) |
| Thẻ, mã QR | `FARE_MEDIUM_QR_SIGNING_KEY`, `FARE_MEDIUM_QR_PUBLIC_KEY`, `FARE_MEDIUM_TOKEN_PEPPER`, `FARE_MEDIUM_QR_KEY_REF`, `PHYSICAL_CARD_UPLOAD_DIR`, `PHYSICAL_CARD_ID_NUMBER_PEPPER` |
| Dữ liệu demo | `SEED_NETWORK_DEMO`, `SEED_WALLET_DEMO`, `SEED_TICKET_DEMO`, `SEED_ENTITLEMENT_CATALOG`, `SEED_CLEARING_DEMO`, `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD` |
| Lưu tệp | `SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET`, `SUPABASE_READ_TIMEOUT_SECONDS`, `SUPABASE_WRITE_TIMEOUT_SECONDS`, `SUPABASE_SIGNED_URL_TTL_SECONDS`, `FILE_CACHE_PRIVATE_MAX_AGE_SECONDS`, `STORAGE_PROVIDER` (`supabase` hoặc `cloudinary`), và khi dùng Cloudinary: `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_SIGNED_URL_TTL_SECONDS`, `CLOUDINARY_TIMEOUT_SECONDS` |
| Thanh toán | `ZALOPAY_ENABLED`, `ZALOPAY_APP_ID`, `ZALOPAY_KEY1`, `ZALOPAY_KEY2`, `ZALOPAY_CREATE_URL`, `ZALOPAY_QUERY_URL`, `ZALOPAY_REDIRECT_URL`, `ZALOPAY_CALLBACK_URL`, `ZALOPAY_EXPIRE_MINUTES`, `PAYMENT_DIRECT_TOPUP_ENABLED` |
| Frontend | `API_URL`, `NEXT_PUBLIC_API_BASE_PATH` |

## 7. Danh sách kiểm sau khi deploy

1. `readiness` của backend báo `UP`; đăng nhập nhân viên và hành khách được (OTP nhận được).
2. Mở `/wallet`, nạp thử 10.000 qua ZaloPay Sandbox, thấy trang kết quả và số dư chỉ tăng sau khi xác nhận.
3. Mở chi tiết một tuyến metro: bản đồ OpenStreetMap hiện đúng vị trí ga (cần mạng ra ngoài tới `tile.openstreetmap.org`).
4. Không cổng nào ngoài 22/80/443 mở ra Internet; `.env` không nằm trong kho mã.

## 8. Chưa biết / cần kiểm

- Render: tài khoản Postgres có tạo được role `unipass_app` hay không; thời gian khởi động thực tế của Spring trên gói miễn phí.
- Oracle: hạn mức Always Free hiện hành và chính sách thu hồi VM nhàn rỗi tại thời điểm đăng ký.
- Công cụ chưa được duyệt: reverse proxy HTTPS, dịch vụ SMTP ngoài, công cụ ping giữ thức.
