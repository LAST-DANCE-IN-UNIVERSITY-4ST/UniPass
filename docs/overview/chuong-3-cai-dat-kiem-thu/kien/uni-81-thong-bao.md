Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (thông báo gắn vào cả ba module, SPECS B16)
Người phụ trách: Kiên
Mã Jira: UNI-81
Nguồn tham chiếu: `.vibe/UNI-81/SPECS.md` §6, `.vibe/UNI-81/PLAN.md`, `.vibe/UNI-81/TEST.md`, `.vibe/UNI-81/REVIEW.md`, `docs/api/chia-duyet.md`

> Lưu ý cho người dán: mọi ca test trong `TEST.md` đều `Đạt` (41 ca T, 15 unit behavior; 54 test server, 24 Vitest). Trạng thái dán vẫn là `Chưa khớp spec` vì `REVIEW.md` vòng 1 kết luận `KHÔNG KHỚP`: các phát hiện F1 đến F7 chưa được sửa và 6 câu hỏi CRITICAL chưa có đáp án (xem mục 3.3.5). Đổi sang `Sẵn sàng dán` chỉ sau khi `unipass-review` kết luận `KHỚP SPEC`.

# Chương 3 — Cài đặt và thử nghiệm hệ thống thông báo

## 3.1. Kiến trúc

### 3.1.1. Website
Giao diện Next.js App Router với Ant Design 5 và Zustand:
- `NotificationBell` trên `AppHeader` (thay nút chuông giữ chỗ, SPECS B13): số chưa đọc và danh sách thả xuống 10 thông báo mới nhất.
- Trang `/notifications` (`NotificationInbox`): nhóm Hôm nay, Hôm qua, Trước đó theo ngày Việt Nam, lọc chưa đọc, phân trang, thời gian tương đối, biểu tượng và màu theo loại (Q32).
- Hộp thoại `NotificationDetailModal`: tiêu đề, nội dung, giờ nhận, bảng thông tin (Q21).
- Trang `/notifications/settings` (`NotificationPreferenceForm`) chỉ cho hành khách; nhân viên gõ đường dẫn thì bị chặn (Q16 (c)). Khối giờ yên tĩnh chỉ hiện khi bật email (Q31 (4)).
- Hook `useNotificationStream`: mở `EventSource` bằng cookie phiên, tải lại khi có sự kiện, và polling 30 giây chạy luôn để một proxy giữ luồng chỉ gây trễ vài giây (Q13 (2), Q14).
- Khóa i18n `notifications.*` trong `vi.json` và `en.json`.

### 3.1.2. Backend
Spring Boot 3.4, Java 21, phân tầng `controller` → `service` / `service.impl` (+ `service.calculator`) → `repository` → `entity`:
- **Controller**: `NotificationController`, `NotificationPreferenceController`, `NotificationStreamController` (đặt `Cache-Control: no-cache, no-transform` và `X-Accel-Buffering: no`). `NotificationStreamHub` giữ các `SseEmitter` và nằm ở package `controller` vì quy tắc tầng không cho `service.impl` dùng kiểu servlet (PLAN §13; REVIEW F10 nit nói có thể chuyển sang `config`).
- **Service**: `NotificationPublisherImpl` (ghi trong giao dịch người gọi, `REQUIRED`), `SettlementNotifierImpl`, `NotificationRecipientResolverImpl`, `NotificationDispatchServiceImpl` và `NotificationDispatchScheduler`, `NotificationServiceImpl`, `NotificationPreferenceServiceImpl`, `EmailNotificationSender`, `RedisNotificationSignal`.
- **Calculator** (hàm thuần): `NotificationRenderer`, `QuietHoursCalculator`, `NotificationRetryPolicy`, `NotificationChannelPolicy`, `ApproverEligibility`, `NotificationFormats`.
- **Mapper** MapStruct: `NotificationMapper`, `NotificationPreferenceMapper`.
- **Cấu hình**: `NotificationProperties`, `RedisConfig`. Mọi khóa đọc từ `.env`, không có giá trị mặc định trong mã.

### 3.1.3. PostgreSQL và Redis
- `V39__notification.sql` tạo `tblNotificationTemplate`, `tblNotification`, `tblNotificationPreference` và seed các mẫu theo cặp (mã, kênh). Bốn điểm lệch thiết kế gốc: `docs/database/09-dispute-notification-report.md` §7.
- Redis `redis:8.8.3-alpine` trong `docker-compose.yml`, bind `127.0.0.1`, mật khẩu từ `.env`. `management.health.redis.enabled=false` để Redis mất không làm hỏng health check của server (Q13 (2)).
- Hai thay đổi dùng chung cần báo team: `docker-compose.yml` (Tuấn Anh) và `server/pom.xml` (cấu hình `maven-surefire-plugin` ghi `@DisplayName` bắt đầu bằng T-id vào báo cáo JUnit 5 để `scripts/test-report.mjs` ghép ca; ảnh hưởng báo cáo test của cả nhóm).

## 3.2. Cài đặt phía server

### 3.2.1. Danh sách API mới

Toàn bộ trả `ApiResponse<T>` (trừ luồng SSE), yêu cầu đăng nhập. Chi tiết OpenAPI ở `docs/api/chia-duyet.md` (tag Notification).

| Phương thức, đường dẫn | Quyền | Mô tả | Mã phản hồi và ngoại lệ |
|---|---|---|---|
| `GET /notifications` | Mọi tài khoản đã đăng nhập | Danh sách thông báo của chính mình, mới nhất trước, `unreadOnly` | 200, 401 |
| `GET /notifications/unread-count` | Mọi tài khoản | Số thông báo chưa đọc | 200, 401 |
| `POST /notifications/{notificationId}/read` | Chủ thông báo | Đánh dấu đã đọc một thông báo | 200, 401, 404 `NOTIFICATION_NOT_FOUND` (kể cả khi thuộc người khác) |
| `POST /notifications/read-all` | Mọi tài khoản | Đánh dấu tất cả đã đọc, trả số dòng đổi | 200, 401 |
| `GET /notifications/preferences` | Hành khách | Đọc lựa chọn kênh | 200, 401, 403 `NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY` |
| `PATCH /notifications/preferences/{channel}` | Hành khách | Bật tắt `EMAIL`, đặt giờ yên tĩnh | 200, 401, 403, 422 `NOTIFICATION_CHANNEL_NOT_CONFIGURABLE` (với `IN_APP`) |
| `GET /notifications/stream` | Mọi tài khoản (cookie phiên) | Luồng SSE `text/event-stream` | 200, 401 |

`PATCH` thay cho `PUT` ở lựa chọn kênh vì `apiRequest` của frontend chỉ có GET, POST, PATCH, DELETE (PLAN §13).

Lưu ý tài liệu API: `node scripts/export-openapi.mjs` chạy thành công và cập nhật `docs/api/chia-duyet.md`, `docs/api/openapi.json`. Mô tả của một số endpoint trong đó còn ghi nguồn "UNI-80" vì chú thích OpenAPI nằm trong mã production; đây là việc của người sửa mã, docs không sửa.

### 3.2.2. Cách thông báo được tạo (tóm tắt)

1. Service nghiệp vụ gọi `NotificationPublisher.publish` (hoặc `SettlementNotifier`) sau khi đã ghi dữ liệu của mình, trong cùng giao dịch.
2. `NotificationPublisherImpl` chọn kênh theo `tblNotificationPreference`, render mẫu bằng `NotificationRenderer`, ghi `tblNotification` (`IN_APP` là `SENT`, `EMAIL` là `PENDING`).
3. Sau commit, `RedisNotificationSignal.send` đẩy id người nhận. Redis lỗi chỉ ghi log.
4. `NotificationDispatchScheduler` gọi `NotificationDispatchServiceImpl.dispatchDue` để gửi thư và thử lại; mỗi ngày nghiệp vụ dọn dòng quá 90 ngày.

Các lời gọi vào service của Bảo và Tuấn Anh chỉ thêm một lời gọi sau khi nghiệp vụ đã ghi, không đổi logic có sẵn (PLAN §3.3). Ngoài ra `frontend/src/services/identityService.ts` (của Bảo) được sửa một dòng `body: { rejectReason }` để lý do từ chối không bị bọc JSON hai lần (PLAN §14.2).

## 3.3. Chạy thử nghiệm và kết quả

### 3.3.1. Môi trường thử nghiệm
- **Hệ điều hành:** Windows 11.
- **Cơ sở dữ liệu:** PostgreSQL 16 trong Docker Compose, Flyway tới `V39`.
- **Redis và email:** bản giả (`NotificationSignal`, `JavaMailSender`) trong test, không thêm Testcontainers (SPECS Q13 (4) R). Vì vậy chưa có lần chạy nào với Redis thật.
- **Lệnh server:** `cd server && sh ./mvnw -B -Dtest='Notification*Test' test` (ngày 12/11/2026).
- **Lệnh frontend:** `cd frontend && npx vitest run src/features/notifications`.
- **Kết quả tổng:** 54 test server (11 + 12 + 5 + 19 + 4 + 3, 0 lỗi, 0 fail) và 24 Vitest, đều đạt. Con số Vitest do người giao việc báo, chưa đối chiếu với `frontend/test-results/vitest.json` ở bước này.

### 3.3.2. Ca kịch bản chức năng (41 ca T, copy từ `TEST.md`)

Mỗi hàng: mã ca, mục tiêu, kết quả kỳ vọng (từ `TEST.md`), kết quả. Cột bằng chứng đầy đủ nằm ở `TEST.md`.

| STT | Mã ca | Mục tiêu | Kỳ vọng | Kết quả |
|---|---|---|---|---|
| 1 | T1 | Giao dịch nghiệp vụ rollback | Không có dòng nào trong `tblNotification` | Đạt |
| 2 | T2 | Duyệt hồ sơ định danh | `IDENTITY_REVIEWED` `IN_APP` cho đúng hành khách | Đạt |
| 3 | T3 | Từ chối hồ sơ ưu đãi kèm lý do | Nội dung có lý do; thêm dòng `EMAIL` `PENDING` | Đạt |
| 4 | T4 | `submitRun`, nhiều tài khoản | Chỉ tài khoản đủ vai trò và loại tổ chức cấp 1 nhận; người lập kỳ không nhận | Đạt |
| 5 | T5 | Cấp 1 rồi cấp 2 duyệt xong | Người lập kỳ không bị hỏi duyệt; nhận `SETTLEMENT_STEP_APPROVED` và `SETTLEMENT_APPROVED` | Đạt |
| 6 | T6 | Tap đầu tiên của vé kỳ hạn `ISSUED` | `TICKET_ACTIVATED` một lần | Đạt |
| 7 | T7 | Tap-out bus 6 km trả bằng ví; metro ga 1 đến 2 | `RIDE_CHARGED` với số tiền bằng `fareAmountVnd`; metro 8.595đ | Đạt |
| 8 | T8 | Chỉ quét lên; vé kỳ hạn đã kích hoạt | Không có `RIDE_CHARGED` | Đạt |
| 9 | T9 | Nạp ví thành công | `WALLET_TOPUP` `IN_APP`, không `EMAIL` | Đạt |
| 10 | T10 | Preference: chưa có dòng, tắt `EMAIL`, giờ yên tĩnh | Đúng kênh; `EMAIL` lùi tới 06:00 | Đạt |
| 11 | T11 | Tắt `IN_APP`; nhân viên đọc preference | 422; 403 | Đạt |
| 12 | T12 | Hộp thư của A; A đọc thông báo của B | Chỉ của A; 404 cho của B | Đạt |
| 13 | T13 | `EMAIL` lỗi ba lần | `PENDING` +1 phút, +5 phút, rồi `FAILED` | Đạt |
| 14 | T14 | `EMAIL` gửi được | `SENT`, `SentAt`, tới email đăng nhập | Đạt |
| 15 | T15 | `purge` | Chỉ dòng cũ hơn 90 ngày bị xóa | Đạt |
| 16 | T16 | `NotificationSignal` lỗi | Thông báo vẫn trong DB, nghiệp vụ không lỗi | Đạt |
| 17 | T17 | Mẫu thiếu biến | Không tạo dòng, có WARN, nghiệp vụ thành công | Đạt |
| 18 | T18 | Luồng SSE không và có đăng nhập | 401; 200 `text/event-stream` | Đạt |
| 19 | T19 | Chuông trên header | Số chưa đọc, 10 mục mới nhất, đọc thì giảm 1 | Đạt |
| 20 | T20 | Trang `/notifications` | Lọc chưa đọc, phân trang | Đạt |
| 21 | T21 | Trang `/notifications/settings` | Hành khách chỉnh được; nhân viên bị chặn | Đạt |
| 22 | T22 | Hộp thoại chi tiết | Hiện nội dung đầy đủ, đánh dấu đã đọc | Đạt |
| 23 | T23 | Nạp ví ở cửa sổ khác | Chuông tăng không cần tải lại | Đạt |
| 24 | T24 | Nộp hồ sơ định danh | Nhân viên có `IDENTITY:REVIEW` nhận `IDENTITY_SUBMITTED` | Đạt |
| 25 | T25 | Nộp hồ sơ ưu đãi kèm 2 ảnh | `ENTITLEMENT_SUBMITTED` nêu "2 tệp minh chứng" | Đạt |
| 26 | T26 | Hành khách đã nộp | `IDENTITY_RECEIVED`, `ENTITLEMENT_RECEIVED`, chỉ `IN_APP` | Đạt |
| 27 | T27 | Nhà vận hành từ chối sao kê | Người lập kỳ và nhân viên FMC nhận kèm lý do | Đạt |
| 28 | T28 | Tính và tính lại kỳ | Kế toán từng tổ chức nhận sao kê của chính mình | Đạt |
| 29 | T29 | Tự từ chối do dữ liệu đổi | `SETTLEMENT_REJECTED` "tự động bởi hệ thống"; yêu cầu 409 | Đạt |
| 30 | T30 | Xác nhận sao kê và tự xác nhận | Tiến độ n/m, "đủ điều kiện để trình duyệt" | Đạt |
| 31 | T31 | Trình duyệt kỳ | Người duyệt cấp 1, kế toán, nhân viên FMC; không ai nhận hai lần | Đạt |
| 32 | T32 | Cấp 2 có hai người, regulator ký trước | Một `SETTLEMENT_STEP_APPROVED`; không hỏi duyệt lần nữa | Đạt |
| 33 | T33 | Cấp 1 ký xong, rồi cấp 2 đủ | Người cấp 2 nhận "cần duyệt"; đủ hai cấp thì `SETTLEMENT_APPROVED` | Đạt |
| 34 | T34 | Người duyệt từ chối | `SETTLEMENT_REJECTED`; người lập "Bạn cần tính lại kỳ" | Đạt |
| 35 | T35 | Thanh toán đơn 2 vé bằng ví | `TICKET_PURCHASED` nêu số đơn, số tiền, số dư; thiếu tiền thì không báo | Đạt |
| 36 | T36 | Hủy vé có tiền; hủy vé miễn phí | Số hoàn và số dư; "không có khoản hoàn" | Đạt |
| 37 | T37 | Nạp ví ZaloPay thất bại hoặc quá hạn | `WALLET_TOPUP_FAILED`, ví không đổi | Đạt |
| 38 | T38 | Mọi mã tạo ở luồng thật | Không thông báo nào bị bỏ vì thiếu biến | Đạt |
| 39 | T39 | Nạp ví ở cửa sổ khác | Chuông tăng (SSE) hoặc tối đa 30 giây (polling) | Đạt |
| 40 | T40 | Tắt công tắc email | Khối giờ yên tĩnh ẩn; lưu thì rỗng | Đạt |
| 41 | T41 | Trang thông báo và hộp thoại | Biểu tượng, nhóm theo ngày, thời gian tương đối | Đạt |

Số khóa dùng làm đối chiếu (trích, không tính lại): metro 2A ga 1 đến 2 là 8.595đ, chạy ở T7. Phép giữ và hoàn bus 6 km của T7 là 5.700đ trừ, 4.050đ hoàn, cùng phép tính với test bus hold/release của Bảo.

### 3.3.3. Ca unit behavior (U1 đến U15, `NotificationUnitTest.java`)

| STT | Mã ca | Mục tiêu | Kỳ vọng (từ `TEST.md`) | Kết quả |
|---|---|---|---|---|
| 1 | U1 | Render tiền | 8595 thành `8.595đ` | Đạt |
| 2 | U2 | Thiếu biến | Ném `NOTIFICATION_TEMPLATE_VARIABLE_MISSING` | Đạt |
| 3 | U3 | Giờ yên tĩnh 22:00 đến 06:00 | 23:00 thì 06:00 hôm sau; 12:00 thì ngay | Đạt (2 test) |
| 4 | U4 | Không có giờ yên tĩnh | Gửi ngay | Đạt |
| 5 | U5 | Chọn kênh | Mặc định bật; `EMAIL` tắt thì bỏ; `IN_APP` luôn có | Đạt |
| 6 | U6 | Thử lại | 1 phút, 5 phút, rồi `FAILED` | Đạt |
| 7 | U7 | Người duyệt đủ điều kiện | Không phải maker, không phải người đã duyệt | Đạt |
| 8 | U8 | Mốc xóa | Hôm nay trừ 90 ngày | Đạt |
| 9 | U9 | `NotificationMapper` | Khớp trường, không lộ `ProviderMsgId`, `ErrorMessage` | Đạt |
| 10 | U10 | `NotificationPreferenceMapper` | Khớp trường | Đạt |
| 11 | U11 | Km từ mét | 6400 thành `6,4` | Đạt |
| 12 | U12 | CCCD che | `****1234`; null thành "không rõ" | Đạt |
| 13 | U13 | Giờ Việt Nam | UTC 07:05 thành `14:05 11/11/2026` | Đạt |
| 14 | U14 | Cấp 2 có hai vai trò | Bỏ người đã ký, giữ người còn lại | Đạt |
| 15 | U15 | Quyền còn hiệu lực | Chỉ quyền còn hạn, mỗi người một lần | Đạt |

`NotificationUnitTest` có 19 test: U1 đến U15 (U3 có 2 test), T13 và 2 test T14 chạy chung lớp.

### 3.3.4. Hai điểm bằng chứng đã sửa tay

`scripts/test-report.mjs` tìm T-id trong tên test, nên tên test của `NotificationRideScenarioTest#T7` (có chữ "UNI-100 T1") và `NotificationProfileScenarioTest#T3` (có chữ "UNI-102 T5") bị gắn nhầm vào T1 và T5. Hai ô bằng chứng của T1 và T5 trong `TEST.md` đã được gỡ phần gắn nhầm (REVIEW F9). Chạy lại script với `--write` sẽ gắn nhầm lại cho tới khi hai tên test được đổi.

### 3.3.5. Điểm còn mở, chưa kết luận `KHỚP SPEC`

Nguồn: `.vibe/UNI-81/REVIEW.md` vòng 1 (kết luận `KHÔNG KHỚP`).

| Mã | Mức | Nội dung | Trạng thái |
|---|---|---|---|
| F1 | Major, xác nhận | Kế toán một nhà vận hành nhận tổng doanh thu và thực chi cả kỳ (kể cả tổ chức khác) trong `SETTLEMENT_SUBMITTED`, `SETTLEMENT_APPROVED` | Chưa sửa, chờ câu CRITICAL 1 |
| F2 | Major, nghi ngờ | Chưa có timeout Redis; Redis chết có thể làm chậm phản hồi nghiệp vụ. T16 dùng Redis giả nên không bắt được | Chưa sửa |
| F3 | Minor, nghi ngờ | Giá trị null trong `Map.of` hoặc lỗi ghi DB có thể làm rollback giao dịch nghiệp vụ | Chưa sửa |
| F4 | Minor, xác nhận | Module thông báo đọc `PassengerRepository`, `UserAccountRepository` trực tiếp (trái B12) | Chưa sửa |
| F5 | Minor, xác nhận | Hai truy vấn ứng viên không lọc trạng thái tài khoản | Chưa sửa, chờ câu CRITICAL 6 |
| F6 | Minor, nghi ngờ | `dispatchDue` giữ khóa dòng và một kết nối DB suốt lúc gọi SMTP | Chưa sửa |
| F7 | Minor, nghi ngờ | Hai câu hành vi trong nội dung mẫu không có nguồn ("sao kê chuyển sang trạng thái chốt"; "bạn đã có thể nộp hồ sơ ưu đãi") | Chưa sửa |
| F8, F9 | Minor, tài liệu | `TEST.md` bảng Unit-test run và `SPECS.md` §6, `PLAN.md` | Đã sửa ở bước docs |
| F10, F11 | Nit | `NotificationStreamHub` ở package `controller`; `REDIS_PASSWORD` rỗng vẫn khởi động | Chưa sửa |

Sáu câu hỏi CRITICAL (kế toán thấy tổng kỳ, người nhận hồ sơ, định nghĩa nhân viên FMC, người cấp 2 còn lại, chuyến cước 0, trạng thái tài khoản người nhận) chưa có đáp án của người; xem `SPECS.md` mục 6.1.

Kết đoạn: 41 ca T và 15 unit behavior của UNI-81 đều `Đạt`, nhưng phát hiện F1 đến F7 và sáu câu hỏi CRITICAL còn mở nên chương này chưa được ghi là khớp spec.

## 3.4. Bảng đối chiếu đặc tả và kiểm thử

| Nhóm đặc tả (SPECS.md) | Thành phần mã nguồn | Ca kiểm thử | Kết quả | Kết luận |
|---|---|---|---|---|
| B2–B4, Q3, Q4 (bảng, outbox, 90 ngày) | `V39__notification.sql`, `Notification*`, `NotificationRepository` | T1, T15 | Đạt | Đạt test |
| B5, Q12 (kênh, thử lại) | `NotificationDispatchServiceImpl`, `EmailNotificationSender`, `NotificationRetryPolicy` | T3, T13, T14, U6 | Đạt | Đạt test; F6 mở |
| B6, Q10 (kênh, giờ yên tĩnh) | `NotificationChannelPolicy`, `QuietHoursCalculator`, `NotificationPreferenceServiceImpl` | T10, T11, U3 đến U5 | Đạt | Đạt test |
| B7, Q13, Q14, Q31 (1) (Redis, SSE) | `RedisNotificationSignal`, `RedisConfig`, `NotificationStreamHub`, `NotificationStreamController`, `useNotificationStream` | T16, T18, T39 | Đạt (Redis giả) | Đạt test; F2 mở, chưa chạy Redis thật |
| B11, Q29 (nội dung, tiền) | `NotificationRenderer`, `NotificationFormats` | U1, U2, U11 đến U13, T38 | Đạt | Đạt test; F7 mở |
| B14, B15, Q5, Q18 đến Q20 | Điểm gắn ở 6 service | T2 đến T9 | Đạt | Đạt test; câu CRITICAL 5 mở |
| B15, B19, Q22 (hồ sơ cho nhân viên) | `PassengerIdentityApplicationServiceImpl`, `PassengerEntitlementApplicationServiceImpl`, `NotificationPublisherImpl` | T24, T25 | Đạt | Đạt test; quy tắc người nhận chờ xác nhận (câu 2) |
| B18, Q23, Q30 | Service nộp hồ sơ, `TicketOrderServiceImpl`, `TopUpPaymentServiceImpl` | T26, T35 đến T37 | Đạt | Đạt test; nạp hết hạn chỉ phát khi có người hỏi |
| B20, Q24 đến Q28 (kỳ bù trừ) | `SettlementNotifierImpl`, `SettlementRunServiceImpl`, `SettlementRunRejectHelper`, `OperatorStatementServiceImpl` | T27 đến T34, U14, U15 | Đạt | Đạt test; F1, F5 và câu 1, 3, 4, 6 mở |
| B13, B17, Q15, Q16, Q21, Q31, Q32 (giao diện, API) | `NotificationController`, `NotificationPreferenceController`, `features/notifications` | T12, T19 đến T23, T39 đến T41 | Đạt (Vitest) và người dùng duyệt giao diện (`approve ui` 12/11/2026) | Đạt test |
