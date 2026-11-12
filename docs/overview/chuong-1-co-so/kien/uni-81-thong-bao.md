Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (thông báo gắn vào cả ba module, SPECS B16)
Người phụ trách: Kiên
Mã Jira: UNI-81
Nguồn tham chiếu: `.vibe/UNI-81/SPECS.md`, `docs/database/09-dispute-notification-report.md` §4.4 đến §4.6 và §7, `docs/database/11-system-audit.md` (`NOTIFICATION_RETENTION_DAYS`), `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-13, 14, 22, 26, 27, 28, 30, 32, 33, `docs/database/08-revenue-clearing.md` §4.11, §4.12, `docs/specs/architecture/03-giao-dien-module.md`

> Lưu ý cho người dán: tài liệu này chưa kết luận `KHỚP SPEC`. Các ca test đều `Đạt` (41 ca T, 15 unit behavior, xem chương 3) nhưng `REVIEW.md` vòng 1 còn các phát hiện F1 đến F7 chưa sửa và 6 câu hỏi CRITICAL chưa có đáp án. Chỗ nào phụ thuộc chúng được ghi rõ là "chưa chốt".

# Chương 1 — Cơ sở lý thuyết và khảo sát hệ thống thông báo cho hành khách và nhân viên

Hệ thống vé điện tử dựa trên tài khoản (ABT) của UniPass có nhiều sự kiện mà người dùng cần biết ngay: chuyến đi vừa bị trừ tiền, ví vừa được nạp, hồ sơ định danh vừa được duyệt, kỳ bù trừ đang chờ chữ ký. Trước UNI-81, nút chuông trên header chỉ là chỗ giữ chỗ (SPECS B13) và người dùng phải mở từng màn hình để thấy việc (`docs/specs/kien/man-hinh-ky-duyet-sao-ke.md`). UNI-81 đưa thông báo vào hệ thống ở mức P1 theo quyết định của người dùng ngày 11/11/2026 (SPECS B1, Q1 A).

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước và trong tài liệu dự án

- Thiết kế cơ sở dữ liệu của dự án đã có ba bảng thông báo ở domain 09: mẫu (`tblNotificationTemplate`), thông báo đã tạo (`tblNotification`) và lựa chọn kênh của hành khách (`tblNotificationPreference`) (`docs/database/09-dispute-notification-report.md` §4.4 đến §4.6). Trước UNI-81 cả ba bảng nằm "trên giấy".
- Thời gian giữ thông báo là 90 ngày (`NOTIFICATION_RETENTION_DAYS`, `docs/database/11-system-audit.md`).
- Thông báo trong kỳ bù trừ phải đi tới đúng người duyệt của từng cấp và không tới người lập kỳ khi cần duyệt (`docs/database/08-revenue-clearing.md` §4.12 ràng buộc 1 và 2, UP-CLR-27, UP-CLR-28).
- Luật bất biến của dự án: tiền là số nguyên VND, AI không ghi số tiền (`CLAUDE.md`, SPECS B11). Vì vậy thông báo chỉ hiển thị số tiền đã có ở nghiệp vụ, không tính lại.

### 1.1.2. Tham khảo kỹ thuật

- Mẫu **transactional outbox**: ghi thông báo trong cùng giao dịch cơ sở dữ liệu của nghiệp vụ để không có thông báo "ma" khi giao dịch bị hủy, và một bộ quét đọc bảng để gửi thư (SPECS Q3 A).
- **Pub/Sub làm tín hiệu**: Redis chỉ báo "người X có thông báo mới", nội dung nằm ở PostgreSQL, nên Redis mất thì không mất thông báo (SPECS B7, Q13).
- **Server-Sent Events (SSE)** để đẩy tín hiệu tới trình duyệt qua một kết nối HTTP một chiều (SPECS Q14). Spring MVC có sẵn `SseEmitter`, không thêm thư viện.

Spec không nêu khảo sát hệ thống thông báo của các hệ thống vé nước ngoài. Spec không nêu phần này.

## 1.2. Mô tả bài toán

UNI-81 giải quyết các nghiệp vụ sau (nguồn: SPECS B2 đến B21, Q5, Q17 đến Q32):

1. **Tạo thông báo từ sự kiện nghiệp vụ.** Một service nghiệp vụ gọi `NotificationPublisher` ngay sau khi đã ghi dữ liệu của mình, trong cùng giao dịch. Có 20 mã thông báo: 10 gửi hành khách (nhận hồ sơ, kết quả duyệt định danh và ưu đãi, nạp ví thành công hoặc thất bại, mua vé, hủy vé, kích hoạt vé, trừ cước chuyến đi) và 10 gửi nhân viên (hồ sơ được nộp, các bước của kỳ bù trừ và sao kê).
2. **Hai kênh làm thật.** `IN_APP` (hiện ngay, trạng thái `SENT`) và `EMAIL` (trạng thái `PENDING`, bộ quét gửi qua `JavaMailSender`, thử lại tối đa 3 lần, chờ 1 phút rồi 5 phút, sau đó `FAILED`). `PUSH`, `SMS`, `WEBHOOK` là "designed, not built" (SPECS B5, Q12).
3. **Lựa chọn kênh và giờ yên tĩnh của hành khách.** Chưa có dòng lựa chọn thì bật cả hai kênh; tắt được `EMAIL`; `IN_APP` luôn có; giờ yên tĩnh chỉ giữ thư `EMAIL` tới hết giờ; nhân viên luôn nhận đủ (SPECS Q10).
4. **Chọn đúng người nhận.** Người nhận là chủ nghiệp vụ của sự kiện, không đoán thêm người khác (B15). Người duyệt một cấp là người có vai trò và thuộc loại tổ chức của dòng `tblApprovalPolicy`, trừ người lập kỳ (08 §4.12). Với hồ sơ nộp, kế toán nhà vận hành và nhân viên FMC, quy tắc người nhận được suy ra từ quyền hoặc tổ chức và **chưa được người xác nhận** (SPECS Q22, Q27, câu hỏi CRITICAL 2 và 3 của `REVIEW.md`).
5. **Nội dung chi tiết.** Mỗi thông báo nêu số liệu thật: số kỳ, kỳ thời gian, số tiền dạng `7.000đ`, tuyến, điểm dừng, giờ (múi giờ Việt Nam), lý do, bước tiếp theo (SPECS B21, Q11, Q29).
6. **Hộp thư và đẩy tức thời.** Chuông trên header (số chưa đọc, 10 thông báo mới nhất), trang `/notifications` (lọc chưa đọc, phân trang), trang cài đặt `/notifications/settings` (chỉ hành khách), hộp thoại chi tiết, luồng SSE kèm polling 30 giây (SPECS Q14, Q16, Q21, Q31, Q32).
7. **Dọn dẹp.** Xóa thông báo cũ hơn 90 ngày (SPECS B10, Q4 B).

Ngoài phạm vi (SPECS mục 2): `PUSH`, `SMS`, `WEBHOOK`, khiếu nại, báo cáo, `tblOutboxMessage` và Kafka, số tiền do AI viết. Thông báo nạp ví hết hạn chỉ phát khi có người hỏi trạng thái, chưa có tác vụ nền quét đơn quá hạn (SPECS Q30; `REVIEW.md` đề xuất P3: designed, not built).

## 1.3. Tính cấp thiết

- **Người dùng thấy việc ngay.** Hành khách biết chuyến vừa trừ bao nhiêu và ví còn bao nhiêu; người duyệt biết kỳ nào đang chờ họ, không phải mở màn hình để tìm.
- **Không mất thông báo.** Ghi trong giao dịch nghiệp vụ và để PostgreSQL là nguồn sự thật nên giao dịch hủy thì không có thông báo, còn Redis hay SSE lỗi thì thông báo vẫn nằm đó và trình duyệt vẫn hỏi lại được.
- **Giữ nguyên luật tiền.** Thông báo không tạo ra số tiền mới, giữ các số khóa 8.595đ (metro 2A ga 1 đến 2) và hold/release của bus 6 km chỉ để đối chiếu (PLAN §11).
- **Hạn 20/11/2026.** Phần thông báo được cắt theo thứ tự đã thống nhất nếu trễ: giờ yên tĩnh, trang cài đặt kênh, rồi `EMAIL` (SPECS Q2).

## 1.4. Công nghệ

### 1.4.1. Server
- **Spring Boot 3.4**, Java 21, kiến trúc phân tầng: `controller` → `service` / `service.impl` (+ `service.calculator` cho hàm thuần) → `repository` → `entity`; DTO qua MapStruct (`NotificationMapper`, `NotificationPreferenceMapper`).
- Hàm thuần không dùng Spring: `NotificationRenderer` (render mẫu, tiền là `long`), `QuietHoursCalculator`, `NotificationRetryPolicy`, `ApproverEligibility`, `NotificationChannelPolicy`, `NotificationFormats`.
- **Spring Data Redis** (`spring-boot-starter-data-redis`) cho pub/sub, đã được duyệt ngày 11/11/2026 (SPECS B8; bảng Approved của `docs/agent/orchestrator.md`).
- `JavaMailSender` gửi email, SMTP từ `.env`, môi trường dev gửi tới Mailpit (SPECS B9).
- `SseEmitter` của Spring MVC cho luồng SSE (SPECS Q14).
- Cấu hình chỉ đọc từ biến môi trường, không có giá trị mặc định trong mã: `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `NOTIFICATION_RETENTION_DAYS`, `NOTIFICATION_DISPATCH_INTERVAL`, `NOTIFICATION_MAX_ATTEMPTS`, `NOTIFICATION_RETRY_DELAYS`, `NOTIFICATION_SSE_HEARTBEAT`, `NOTIFICATION_REDIS_CHANNEL`, `NOTIFICATION_TIMEZONE`.

### 1.4.2. Giao diện website
- **Next.js App Router**, TypeScript, Ant Design 5, Zustand (`notificationStore`), hai ngôn ngữ `vi` và `en` cho giao diện (nội dung thông báo chỉ tiếng Việt, SPECS Q11).
- `EventSource` nhận tín hiệu, polling 30 giây chạy song song để một proxy giữ luồng lại cũng chỉ trễ vài giây (PLAN §13b).

### 1.4.3. Cơ sở dữ liệu và hạ tầng
- **PostgreSQL 16**, Flyway `V39__notification.sql` (ba bảng, chỉ mục, seed 20 mã mẫu theo cặp mã và kênh).
- **Redis** (image `redis:8.8.3-alpine`, tag ghim) chạy trong `docker-compose.yml`, bind `127.0.0.1`, mật khẩu từ `.env`. File `docker-compose.yml` thuộc Tuấn Anh, cần báo.
- Bốn điểm lệch so với thiết kế gốc của 09 (khóa chính và phân vùng, `CreatedAt`, `AttemptCount`, ràng buộc duy nhất của mẫu) được ghi ở `docs/database/09-dispute-notification-report.md` §7. Chưa có bảng hay cột nào bị xóa.
- Thay đổi dùng chung: `server/pom.xml` thêm cấu hình `maven-surefire-plugin` (báo cáo JUnit 5 ghi `@DisplayName`, bắt đầu bằng T-id, để `scripts/test-report.mjs` ghép ca). Thay đổi này ảnh hưởng báo cáo test của cả nhóm và cần báo cho Tuấn Anh, Bảo.

Kết đoạn: chương 1 đặt bài toán thông báo ở mức P1 cho ba module, chọn PostgreSQL làm nguồn sự thật, Redis và SSE chỉ làm đường báo tín hiệu, và nêu rõ những điểm quy tắc người nhận còn chờ người xác nhận.
