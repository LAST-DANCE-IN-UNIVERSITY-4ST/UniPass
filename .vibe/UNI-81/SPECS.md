# Spec: UNI-81 — Implement chức năng notification cho hệ thống

> Task này lúc đầu mang key UNI-80, trùng với task khác của anhnt9 (`.vibe/UNI-80`, giao diện màn của Tuấn Anh). Người dùng chốt key đúng là **UNI-81** ngày 2026-11-12. Các dòng "UNI-80" trong lịch sử câu trả lời bên dưới được ghi lại thành UNI-81.

Status: `APPROVED`
Database: [09-dispute-notification-report.md](../../docs/database/09-dispute-notification-report.md) §4.4–4.6, [11-system-audit.md](../../docs/database/11-system-audit.md) §4.2 và tham số `NOTIFICATION_RETENTION_DAYS`, [01-iam-rbac.md](../../docs/database/01-iam-rbac.md), [03-passenger-identity-entitlement.md](../../docs/database/03-passenger-identity-entitlement.md)
P0: **không**. Task được người dùng đưa vào phạm vi **P1** (Answer bước 0, 2026-11-11). `00-danh-gia-va-pham-vi.md` không định nghĩa mức P1 và không có bảng thông báo trong P0, nên Q1 hỏi cách ghi nhận.

## 1. Behavior

Chỉ gồm câu có nguồn. Câu nào phụ thuộc câu trả lời còn trống nằm ở mục 4, không viết ở đây.

| # | Hành vi | Nguồn |
|---|---|---|
| B1 | UNI-81 do Kiên làm owner, thuộc phạm vi P1. | Người dùng, bước 0, 2026-11-11 |
| B2 | Hệ thống có ba bảng thông báo: mẫu (`tblNotificationTemplate`), thông báo đã tạo (`tblNotification`), lựa chọn kênh của hành khách (`tblNotificationPreference`). | 09 §4.4, 4.5, 4.6 |
| B3 | Một mẫu có `TemplateCode`, `Channel`, `TitleTemplate`, `BodyTemplate` chứa placeholder `{{var}}`, và `IsActive`. | 09 §4.4 |
| B4 | Một thông báo lưu nội dung đã render, kênh, người nhận (`PassengerId` hoặc `UserAccountId`), `Payload` (deep link, ids), `Status` thuộc `PENDING`, `SENT`, `FAILED`, `READ`, và các mốc `ScheduledAt`, `SentAt`, `ReadAt`. | 09 §4.5 |
| B5 | Kênh trong thiết kế: `PUSH`, `EMAIL`, `SMS`, `IN_APP`, `WEBHOOK`. Đợt này làm thật `IN_APP` và `EMAIL`; ba kênh còn lại "designed, not built". | 09 §4.4; người dùng bước 0 |
| B6 | Hệ thống tra `tblNotificationPreference` trước khi gửi: hành khách bật hoặc tắt từng kênh và đặt giờ yên tĩnh (`QuietHoursStart`, `QuietHoursEnd`). | 09 §4.6 mục đích |
| B7 | Kiến trúc: Postgres là nguồn sự thật; Redis pub/sub chỉ đẩy tín hiệu có thông báo mới; web nhận qua SSE. Redis mất thì thông báo không mất vì Postgres còn giữ. | Người dùng chọn phương án B, bước 0 |
| B8 | Dùng Redis (container) và Spring Data Redis đã được duyệt. | Người dùng, "2 đúng", bước 0 |
| B9 | Gửi email dùng `JavaMailSender`, SMTP từ `.env`, dev gửi tới Mailpit. | docs/agent/orchestrator.md bảng Approved; `docker-compose.yml` |
| B10 | Thông báo được giữ 90 ngày (`NOTIFICATION_RETENTION_DAYS`). | 09 §2 bảng độ lớn; 11 dòng tham số |
| B11 | Số tiền trong thông báo chỉ lấy từ giá trị nghiệp vụ đã có. AI không ghi số tiền. | CLAUDE.md, Locked business rules |
| B12 | Module gọi nhau bằng interface ở tầng service, không gọi repository hoặc entity của module khác; hai service không gọi vòng tròn. | docs/specs/architecture/03-giao-dien-module.md |
| B13 | Nút chuông trên header đã có nhưng chưa có chức năng. | `frontend/src/components/layout/AppHeader.tsx` |
| B17 | Bấm một thông báo mở chi tiết và đánh dấu đã đọc. | Q21 |
| B18 | Hành khách nhận 10 sự kiện: `IDENTITY_RECEIVED`, `IDENTITY_REVIEWED`, `ENTITLEMENT_RECEIVED`, `ENTITLEMENT_REVIEWED`, `WALLET_TOPUP`, `WALLET_TOPUP_FAILED`, `TICKET_PURCHASED`, `TICKET_CANCELLED`, `TICKET_ACTIVATED`, `RIDE_CHARGED`. | Q5, Q17–Q20, Q23, Q30 |
| B19 | Nhân viên nhận: `IDENTITY_SUBMITTED` và `ENTITLEMENT_SUBMITTED` (người giữ quyền duyệt tương ứng) và các thông báo kỳ bù trừ. | Q22, Q24–Q28 |
| B20 | Mọi bước của kỳ bù trừ (tính, tính lại, trình duyệt, mỗi lần ký duyệt, từ chối kể cả tự động, nhà vận hành xác nhận hoặc từ chối sao kê) đều được báo cho các bên liên quan: người lập kỳ, nhân viên của tổ chức người lập có quyền `SETTLEMENT:READ`, người đã duyệt phiên bản này, kế toán nhà vận hành có sao kê trong kỳ, người duyệt bước kế tiếp; không báo hai lần và không báo người vừa thao tác. | Q24–Q28 |
| B21 | Nội dung thông báo nêu số liệu cụ thể (số kỳ, kỳ thời gian, tiền, tuyến, điểm dừng, giờ, lý do, bước tiếp theo), không viết chung chung. | Q29 |
| B14 | Sự kiện gửi thông báo đợt này: `IDENTITY_REVIEWED`, `ENTITLEMENT_REVIEWED`, `SETTLEMENT_PENDING_APPROVAL`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED`, `TICKET_ACTIVATED`, `RIDE_CHARGED`, `WALLET_TOPUP`. | Q5 |
| B15 | Người nhận là chủ nghiệp vụ của sự kiện, không đoán thêm người khác; không xác định được chủ thì không gửi và ghi `tblSystemLog`. Hành khách nhận sự kiện về hồ sơ, vé, chuyến, ví của chính họ. Với `SETTLEMENT_PENDING_APPROVAL`, người duyệt cấp đó là người có `RequiredRoleCode` và thuộc tổ chức loại `RequiredOrganizationType` của dòng `tblApprovalPolicy`, trừ người lập kỳ (`CalculatedBy`). | Q7; 08 §4.12 ràng buộc 1 và 2, §4.11 mục đích |
| B16 | UNI-81 gắn thông báo vào cả module của Kiên, Tuấn Anh và Bảo, kèm interface `NotificationPublisher` ở tầng service. | Q6 (lời sau) |

## 2. Out of scope

- `PUSH`, `SMS`, `WEBHOOK` (designed, not built).
- Khiếu nại (`tblDispute*`), báo cáo (`tblReportDefinition`, `tblReportRun`) của domain 09: vẫn trên giấy.
- `tblOutboxMessage` của domain 11 và Kafka (chờ Q3).
- Số tiền do AI hoặc LLM viết vào thông báo.

## 3. Data

Đọc hoặc ghi, đều theo 09, chưa thêm bảng nào ngoài `docs/database/`:

| Bảng | Dùng | Ghi chú |
|---|---|---|
| `tblNotificationTemplate` | Đọc, seed | Mẫu |
| `tblNotification` | Ghi, đọc, cập nhật `Status` | Có điểm lệch thiết kế ở Q4 |
| `tblNotificationPreference` | Đọc, ghi | Chỉ có `PassengerId`, nên nhân viên không có dòng lựa chọn (Q10) |
| `tblPassenger`, `tblUserAccount` | Đọc | Người nhận và địa chỉ email (Q8) |
| `tblSystemLog` | Ghi | Theo rule backend |

## 4. Questions

Trả lời trong cột Answer. Mỗi hàng có phương án khuyến nghị (R) để anh chỉ cần xác nhận hoặc đổi.

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | 00 §3; srs-09 UP-DSP-01; man-hinh-ky-duyet-sao-ke dòng 46; architecture/01-tong-quan dòng 28 | **Mâu thuẫn phạm vi.** Bốn tài liệu đang nói thông báo ở ngoài đợt này: UP-DSP-01 ghi "đợt này không được tạo bảng khiếu nại, thông báo, hoặc báo cáo"; màn duyệt sao kê ghi "Không có thông báo đẩy, không gửi thư"; 01-tong-quan liệt thông báo vào ngoài hệ thống; 00 §3 không có bảng thông báo và không định nghĩa "P1". Khi UNI-81 vào code, ta sửa các tài liệu đó thế nào? **(A)** Thêm mục "P1" vào 00 §3 gồm các bảng thông báo; sửa UP-DSP-01 chỉ còn khiếu nại và báo cáo; sửa dòng 46 màn duyệt sao kê (có chuông trong app, vẫn không gửi thư); sửa 01-tong-quan. **(B)** Chỉ thêm P1 vào 00 và ghi chú ngoại lệ ở UNI-81, các SRS cũ giữ nguyên. R: A, để tài liệu không tự mâu thuẫn khi hội đồng đọc. | A (người dùng, 2026-11-11) |
| Q2 | 09 §4.4–4.6; hạn 20/11 | **Bảng nào làm thật, và nếu thiếu thời gian cắt gì trước?** Còn khoảng 9 ngày tới 20/11. **(A)** Cả ba bảng. **(B)** Hai bảng `tblNotificationTemplate` và `tblNotification`; `tblNotificationPreference` để trên giấy (mọi người nhận đủ cả hai kênh). Thứ tự cắt khi trễ: giờ yên tĩnh, rồi trang cài đặt kênh, rồi EMAIL. R: A, cắt theo thứ tự trên nếu trễ. | A (người dùng, 2026-11-11) |
| Q3 | 11 §4.2; 00 §3 bảng "Nền" | **Hàng đợi gửi nằm ở đâu?** `tblOutboxMessage` (11 §4.2) đã thiết kế riêng và 00 §3 ghi "outbox" để trên giấy. **(A)** Dùng chính `tblNotification` (`Status = PENDING`, `ScheduledAt`) làm hàng đợi, bộ gửi quét bảng này; không tạo `tblOutboxMessage`. **(B)** Tạo cả `tblOutboxMessage` (thêm bảng vào P1). R: A. | A (người dùng, 2026-11-11) |
| Q4 | 09 §2 bảng độ lớn, §4.5 dòng "Index" | **Phân vùng, khóa chính và cột thiếu.** 09 thiết kế `tblNotification` phân vùng theo `BusinessDate`, khóa chính ghép `(NotificationId, BusinessDate)`, dọn partition sau 90 ngày. Dòng Index lại dùng cột `CreatedAt` mà bảng không có (hai chỗ trong cùng tài liệu lệch nhau). **(A)** Giữ nguyên thiết kế: phân vùng thật. **(B)** Giữ cột `BusinessDate` nhưng bảng thường, khóa chính `NotificationId`, một job xóa bản ghi quá 90 ngày; phân vùng "designed, not built" (đúng cách P0 xử lý phân vùng hiện nay). **(C)** Như B nhưng bỏ `BusinessDate`. Và cột thời gian tạo: dùng `ScheduledAt` hay thêm `CreatedAt` (sửa lại 09)? R: B và thêm `CreatedAt` vào 09. Đây không phải xóa cột, nhưng đổi khóa chính là lệch thiết kế gốc nên ghi vào "Nhật ký thay đổi thiết kế". | B (thêm CreatedAt) (người dùng, 2026-11-11) |
| Q5 | 09 §4.4 cột TemplateCode; 11 §4.2 EventType | **Những sự kiện nào gửi thông báo trong UNI-81?** 09 gợi ý bốn mã: `RIDE_CHARGED`, `TICKET_ACTIVATED`, `SETTLEMENT_PENDING_APPROVAL`, `DISPUTE_UPDATED` (khiếu nại để trên giấy nên mã này không dùng). Mã code hiện có thể phát: mua vé, nạp ví, duyệt định danh, duyệt ưu đãi, trình duyệt kỳ bù trừ, duyệt hoặc từ chối ở hai cấp, sao kê gửi nhà vận hành. Anh chọn danh sách mã và người nhận của từng mã (hành khách hay nhân viên). | "duyệt" (người dùng, 2026-11-11), áp dụng cho danh sách đề xuất: IDENTITY_REVIEWED, ENTITLEMENT_REVIEWED, SETTLEMENT_PENDING_APPROVAL, SETTLEMENT_APPROVED/SETTLEMENT_REJECTED, TICKET_ACTIVATED, RIDE_CHARGED, WALLET_TOPUP |
| Q6 | architecture/03 §58–64; CLAUDE.md bảng Owners | **Ai gắn lời gọi gửi thông báo vào code của người khác?** Kiên sở hữu thông báo. Sự kiện vé, ví, chuyến thuộc Tuấn Anh và Bảo. **(A)** UNI-81 chỉ cung cấp interface `NotificationPublisher` (tầng service) và gắn vào module của Kiên (bù trừ, duyệt, sao kê, định danh); Tuấn Anh và Bảo gọi interface đó ở task của họ. **(B)** UNI-81 cũng gắn vào code vé, ví, chuyến của Tuấn Anh và Bảo, rồi anh báo họ (tương tự Q91 về seed). R: A, vì sửa file của người khác ngoài `PLAN.md` của họ dễ xung đột merge. | Trước: "A, duyệt". Sau, cùng ngày: "implement thông báo cho cả module của Tuấn Anh và Bảo" (tức B, lời sau thay lời trước) (người dùng, 2026-11-11) |
| Q7 | 01-iam-rbac (RBAC); 00 §2 duyệt hai cấp | **Nhân viên nhận thông báo theo quy tắc nào?** Ví dụ `SETTLEMENT_PENDING_APPROVAL`: gửi cho mọi tài khoản có quyền duyệt cấp 1, hay cho người cụ thể? Maker không được duyệt kỳ của chính mình, nên có loại người làm maker khỏi danh sách người nhận không? Nếu không có sự kiện nhân viên nào trong Q5 thì để trống. | "xem nghiệp vụ thông báo nên của ai thì hiển thị cho đúng họ (không tự đoán)" (người dùng, 2026-11-11) |
| Q8 | 01-iam-rbac dòng 108, 139; 03 dòng 84 | **Email gửi tới đâu?** Có ba nơi giữ email: `LoginIdentifier` của tài khoản (duy nhất, đã dùng gửi OTP), `tblPassenger.Email`, `tblStaff.Email`. **(A)** Luôn dùng email của tài khoản đăng nhập (giống OTP). **(B)** Hành khách dùng `tblPassenger.Email` nếu có, không có thì dùng email tài khoản. R: A. | A (người dùng, 2026-11-11) |
| Q9 | `TopUpReceiptMailer`; WalletController | **Biên lai nạp ví đã gửi email trực tiếp.** Có chuyển sang đi qua thông báo không? **(A)** Giữ nguyên, thông báo nạp ví (nếu Q5 chọn) chỉ thêm bản `IN_APP`, không gửi email lần hai. **(B)** Chuyển hẳn sang thông báo (sửa code của Tuấn Anh, liên quan Q6). R: A. | A (người dùng, 2026-11-11) |
| Q10 | 09 §4.6 | **Lựa chọn kênh và giờ yên tĩnh.** 09 không nói: (1) hành khách chưa có dòng nào thì kênh bật hay tắt? (2) giờ yên tĩnh chặn kênh nào (chỉ `EMAIL`, hay cả `IN_APP`), thông báo bị chặn bị bỏ hay giữ tới hết giờ (đặt `ScheduledAt`)? (3) Có cho tắt kênh với thông báo liên quan tiền (trừ tiền, bù trừ) không? (4) Nhân viên không có bảng lựa chọn, nên luôn nhận đủ? R: (1) bật, (2) chỉ `EMAIL`, giữ tới hết giờ, (3) cho tắt `EMAIL`, `IN_APP` luôn có, (4) nhân viên luôn nhận. | theo R (người dùng, 2026-11-11) |
| Q11 | 09 §4.4 | **Render mẫu.** (1) Ngôn ngữ: chỉ tiếng Việt (bảng mẫu không có cột ngôn ngữ), trong khi UI có vi/en. (2) Thiếu biến thì lỗi (không tạo thông báo) hay để trống? (3) Định dạng tiền trong nội dung: `7.000đ` (dấu chấm ngăn nghìn). (4) Mẫu chỉ seed bằng Flyway, hay có màn hình sửa mẫu? R: (1) chỉ tiếng Việt, (2) lỗi và ghi `tblSystemLog`, (3) như ví dụ 09, (4) chỉ seed. | theo R (người dùng, 2026-11-11) |
| Q12 | 09 §4.5 | **Thử lại khi gửi lỗi.** 09 chỉ có `Status`, `ErrorMessage`, `ScheduledAt`. Spec không nói: chu kỳ quét, số lần thử, khoảng chờ giữa các lần, và khi nào `FAILED` là cuối cùng. Muốn đếm số lần thì cần thêm cột (thêm, không xóa). Đề xuất: quét 10 giây một lần, tối đa 3 lần, chờ 1 phút và 5 phút, sau đó `FAILED`; thêm cột `AttemptCount`. `IN_APP` coi là `SENT` ngay khi ghi. | theo R (người dùng, 2026-11-11) |
| Q13 | docker-compose.yml; orchestrator bảng Approved | **Redis: vận hành, lỗi và test.** (1) Tên kênh pub/sub và nội dung tín hiệu (chỉ id người nhận, không có nội dung thông báo, để dữ liệu cá nhân không đi qua Redis). (2) Redis chết thì server vẫn chạy, web quay về hỏi lại (polling) và không mất thông báo, đúng không? (3) Container `redis` chỉ bind `127.0.0.1`, có mật khẩu từ `.env` (không in giá trị). (4) Test: dùng bản giả (mock) cho Redis, hay duyệt thêm Testcontainers? R: (1) chỉ id, (2) đúng, (3) đúng, (4) mock, không thêm thư viện. | theo R (người dùng, 2026-11-11) |
| Q14 | docs/specs/kien/srs-01 (phiên); security | **SSE.** Không có tài liệu nói về thời gian: (1) nhịp heartbeat (đề xuất 25 giây), (2) khi phiên đăng nhập hết hạn thì đóng luồng, (3) một người mở nhiều tab thì nhiều luồng, mỗi luồng một `SseEmitter`, (4) xác thực bằng cookie phiên hiện tại, không thêm token. Đồng ý không? | theo R (người dùng, 2026-11-11) |
| Q15 | 01-iam-rbac (tblPermission) | **Quyền và danh sách API.** Đề xuất: người dùng đã đăng nhập chỉ thấy và sửa thông báo của chính mình (đối chiếu chủ sở hữu theo tài khoản); không thêm mã quyền mới. Endpoint: danh sách (phân trang, lọc chưa đọc), đếm chưa đọc, đánh dấu đã đọc một và tất cả, đọc và ghi lựa chọn kênh (hành khách), luồng SSE. Có cần quyền riêng cho nhân viên không, hay mọi nhân viên đã đăng nhập đều dùng? | theo R (người dùng, 2026-11-11) |
| Q16 | AppHeader; unipass-responsive-ui | **Màn hình (cần `approve ui`).** Đề xuất: (a) chuông trên header có số chưa đọc và danh sách thả xuống 10 mục mới nhất, đánh dấu đã đọc; (b) trang hộp thư đầy đủ có lọc chưa đọc và phân trang; (c) trang cài đặt kênh và giờ yên tĩnh cho hành khách. Làm cho cả hành khách và nhân viên (cùng thành phần). Anh chọn màn nào, nếu cắt theo Q2 thì bỏ (c) trước. | theo R (người dùng, 2026-11-11) |
| Q17 | 09 §4.4 (kênh theo mẫu); Q9 A | **Mã nào gửi kênh nào (bước 2, câu mới).** Mỗi dòng mẫu là một cặp (mã, kênh). Đề xuất: `IN_APP` cho cả 8 mã; thêm `EMAIL` cho `IDENTITY_REVIEWED`, `ENTITLEMENT_REVIEWED`, `TICKET_ACTIVATED`, `SETTLEMENT_PENDING_APPROVAL`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED`; không `EMAIL` cho `RIDE_CHARGED` (nhiều, mỗi chuyến một thư) và `WALLET_TOPUP` (đã có biên lai, Q9 A). Nội dung tiếng Việt từng mẫu là bản nháp ở `PLAN.md` mục 6, anh đọc khi duyệt bước 2. | "duyệt" (người dùng, 2026-11-11), áp dụng đề xuất R của câu này |
| Q18 | CLAUDE.md (thẻ kỳ hạn không trừ ví, tiền mặt không tap-out); `TapServiceImpl.tapOut` | **`RIDE_CHARGED` bắn khi nào, số tiền lấy đâu.** Đề xuất: chỉ khi tap-out của chuyến trả bằng ví (STORED_VALUE), số tiền là cước đã ghi trên chuyến (tạm giữ trừ phần trả lại, hệ thống đã tính sẵn), không tính lại. Không bắn với vé kỳ hạn (không trừ ví), tiền mặt (không có hành khách), hoặc chuyến không tap-out (không có release). | "duyệt" (người dùng, 2026-11-11), áp dụng đề xuất R của câu này |
| Q19 | 08 §4.12; `SettlementRunServiceImpl` | **Ai nhận kết quả duyệt.** Đề xuất: `SETTLEMENT_APPROVED` (duyệt xong cả hai cấp) và `SETTLEMENT_REJECTED` chỉ gửi người lập kỳ (`CalculatedBy`). Duyệt xong cấp 1 thì không báo người lập, mà bắn `SETTLEMENT_PENDING_APPROVAL` cho người duyệt cấp 2 đủ điều kiện. | "duyệt" (người dùng, 2026-11-11), áp dụng đề xuất R của câu này |
| Q20 | `TicketLifecycleServiceImpl.activateOnFirstTap`; 09 §4.4 ("vé vừa kích hoạt") | **`TICKET_ACTIVATED` là lúc nào.** Trong code, kích hoạt là lúc vé kỳ hạn chuyển ISSUED sang ACTIVE ở lần tap hợp lệ đầu tiên, còn thanh toán xong chỉ phát hành vé (ISSUED). **(A)** Chỉ bắn khi kích hoạt lần tap đầu; mua xong không có thông báo. **(B)** Thêm mã mới `TICKET_ISSUED` khi thanh toán xong (mã này không có trong 09). R: A. | "duyệt" (người dùng, 2026-11-11), áp dụng đề xuất R của câu này |
| Q21 | UI review 2026-11-11 | **Xem chi tiết thông báo (bước 3a, người dùng yêu cầu).** Bấm một thông báo ở chuông hoặc hộp thư thì mở hộp thoại chi tiết (tiêu đề, nội dung đầy đủ, giờ nhận, giờ đọc, trạng thái) và đánh dấu đã đọc nếu chưa đọc. Chưa có nút nhảy sang trang liên quan vì tài liệu chưa nói trang đích của từng mã. | "Nên có cho xem chi tiết thông báo" (người dùng, 2026-11-11) |
| Q22 | UI review, user request 2026-11-11 | **Hành khách gửi minh chứng hoặc danh tính, phía nhân viên chưa có thông báo.** Gửi `IDENTITY_SUBMITTED` cho nhân viên giữ quyền `IDENTITY:REVIEW` và `ENTITLEMENT_SUBMITTED` cho người giữ `ENTITLEMENT:REVIEW` (tài khoản hoạt động, vai trò còn hiệu lực). *Người nhận suy ra từ quyền duyệt trong `V32`, tài liệu chưa nói rõ hơn; chưa lọc theo tổ chức. [suy ra, chờ xác nhận]* | "Sao hành khách gửi minh chứng / danh tính lên phía nhân viên không có thông báo" (người dùng, 2026-11-11) |
| Q23 | user request 2026-11-11 | **Hành khách đã nộp cũng nhận thông báo thành công.** `IDENTITY_RECEIVED` và `ENTITLEMENT_RECEIVED`, chỉ trong app. | "Nộp minh chứng / thông báo thành công cũng có thông báo cho hành khách đã nộp" (người dùng, 2026-11-11) |
| Q24 | srs-08 UP-CLR-13; user request 2026-11-11 | **Nhà vận hành từ chối sao kê thì người lập kỳ phải có thông báo.** `SETTLEMENT_STATEMENT_DISPUTED`, kèm lý do và số tệp đính kèm. | "Khi nhà vận hành từ chối kỳ vẫn chưa có thông báo tới nhân viên lập kỳ" (người dùng, 2026-11-11) |
| Q25 | srs-08 UP-CLR-13, 22, 26; user request 2026-11-11 | **Tính kỳ, tính lại kỳ, hệ thống tự từ chối kỳ chưa có thông báo cho các bên.** Tính và tính lại: báo kế toán nhà vận hành có sao kê mới (`SETTLEMENT_STATEMENT_READY`, kèm hạn xác nhận). Tự từ chối vì dữ liệu đầu vào đổi: báo các bên như từ chối thường. | "Thao tác tính lại kì hoặc từ chối hoặc chấp nhận kì chưa có thông báo cho các bên => check và fix lại" (người dùng, 2026-11-11) |
| Q26 | srs-08 UP-CLR-14, 30; user request 2026-11-11 | **Nhà vận hành xác nhận sao kê (kể cả hệ thống tự xác nhận) thì người lập kỳ phải có thông báo.** `SETTLEMENT_STATEMENT_CONFIRMED` kèm tiến độ n/m; sao kê cuối cùng báo "đủ điều kiện trình duyệt". | "Tại sao đơn vị vận hành xác nhận sao kê mà bên người lập kì không hiện thông báo" (người dùng, 2026-11-11) |
| Q27 | user request 2026-11-11 | **Trình duyệt kỳ phải báo các role liên quan.** `SETTLEMENT_SUBMITTED` cho kế toán các đơn vị nhà vận hành (kèm sao kê của họ) và nhân viên FMC. FMC là mã tổ chức của Trung tâm Quản lý và Điều hành giao thông (`.vibe/UNI-13/PLAN.md`). *"Nhân viên FMC" được hiểu là nhân viên cùng tổ chức với người lập kỳ có quyền `SETTLEMENT:READ`. [suy ra, chờ xác nhận]* | "Trình duyệt kì cũng phải thông báo đến tất cả các role liên quan (các đơn vị nhà vận hành, fmc)" (người dùng, 2026-11-11) |
| Q28 | user request 2026-11-11 | **Mọi bước ký, duyệt hoặc từ chối của các bên đều phải được thông báo.** Gom vào `SettlementNotifier`: mỗi lần ký (`SETTLEMENT_STEP_APPROVED`), duyệt đủ hai cấp (`SETTLEMENT_APPROVED`), từ chối kể cả tự động (`SETTLEMENT_REJECTED`) đều báo các bên liên quan trong B20. | "Tất cả các bước ký / phê duyệt hoặc từ chối của các bên đều phải được thông báo" (người dùng, 2026-11-11) |
| Q29 | user request 2026-11-11 | **Nội dung thông báo phải chi tiết.** Viết lại 20 mẫu: nêu số liệu thật ở cả tiêu đề và nội dung. | "Message thông báo nên hiển thị chi tiết rõ ràng ra chứ đừng chung chung nhìn rất là basic" (người dùng, 2026-11-11) |
| Q30 | user request 2026-11-11 | **Bổ sung thông báo mua vé, hủy vé hoàn tiền, nạp ví thất bại hoặc hết hạn.** `TICKET_PURCHASED`, `TICKET_CANCELLED`, `WALLET_TOPUP_FAILED`. Hết hạn chỉ được phát hiện khi có người hỏi trạng thái hoặc cổng gọi lại (chưa có tác vụ nền quét đơn quá hạn). | "Bổ sung thông báo cho Mua vé thành công (trừ tiền ví và phát hành vé). Hủy vé hoặc hoàn tiền. Nạp ví thất bại hoặc hết hạn." (người dùng, 2026-11-11) |
| Q31 | UI review lần 1, 2026-11-11 | **Sửa theo lần xem giao diện đầu.** (1) Chuông phải tự cập nhật không cần tải lại trang. (2) Xem chi tiết thông báo (Q21). (3) Lưu cài đặt báo lỗi: thực ra là cảnh báo antd, dùng `App.useApp()`. (4) Giờ yên tĩnh chỉ hiện khi bật nhận email. | "Khi có thông báo phải tải lại trang mới hiển thị badge + thông báo", "Nên có cho xem chi tiết thông báo", "Sao bấm lưu cài đặt báo lỗi", "phần đặt giờ yên tĩnh cho email chỉ hiện khi bật nhận thông báo qua email" (người dùng, 2026-11-11) |
| Q32 | UI review, 2026-11-11 | **Giao diện trang thông báo và hộp thoại chi tiết cần chuyên nghiệp hơn.** Biểu tượng theo loại, nhóm theo ngày, thời gian tương đối, nền nổi cho thư chưa đọc, chi tiết có bảng thông tin. | "Làm sao diện page thông báo và thông chi tiết chuyên nghiệp và chuẩn hơn được không. Nhìn thô sơ và cơ bản quá" (người dùng, 2026-11-11) |
| Q33 | Jira, 2026-11-12 | **Key Jira của task.** UNI-80 đã thuộc task khác trên develop. | "Jirakey UNI-81" (người dùng, 2026-11-12) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring Data Redis (`spring-boot-starter-data-redis`) | library | https://docs.spring.io/spring-boot/reference/data/nosql.html | Có, 2026-11-11 | Đã duyệt. Ghim phiên bản ở bước 2 |
| Redis (image Docker) | tool | https://redis.io/docs/ | Có, 2026-11-11 | Đã duyệt. Ghim `redis:8.8.3-alpine` (tag đẩy 2026-10-26, hơn hai tuần) |
| `SseEmitter` (Spring MVC, có sẵn trong Spring Web) | library | https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-async.html | Không cần, không thêm thư viện | Dùng nếu Q14 được duyệt |
| Testcontainers | tool | https://testcontainers.com/ | Chưa, chỉ hỏi ở Q13 | Không dùng nếu Q13 chọn mock |

## 6. Đối chiếu spec

Skill: `unipass-review`. Bước 1 đặt kết luận `CHƯA CÓ MÃ`, bảng truy vết để trống.

Kết luận (cập nhật bước 4, 2026-11-12): `CHƯA KẾT LUẬN KHỚP SPEC`. 41 ca T đều `Đạt` và 15 unit behavior U1 đến U15 đều `Đạt` (`TEST.md`; 54 test server, 24 Vitest). Nhưng `REVIEW.md` vòng 1 còn 2 Major (F1 xác nhận, F2 nghi ngờ), các Minor F3 đến F7 chưa sửa, và 6 câu hỏi CRITICAL chưa có đáp án (xem mục 6.1). Ba điểm tin cậy thấp ở bước 3 (Q22, Q27, cước 0) vẫn chưa được người xác nhận. Kết luận `KHỚP SPEC` chỉ đặt sau khi F1 đến F7 được sửa hoặc người chấp nhận, và các câu hỏi ở mục 6.1 được trả lời.

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 (theo `TEST.md`) |
|---|---|---|---|---|
| B2–B4, Q3, Q4 | `V37__notification.sql`, `Notification*`, `NotificationRepository` | T1, T15 | Đạt (đọc tĩnh) | Đạt (T1, T15) |
| B5, Q12 | `NotificationDispatchServiceImpl`, `EmailNotificationSender`, `NotificationRetryPolicy` | T3, T13, T14, U6 | Đạt (đọc tĩnh) | Đạt (T3, T13, T14, U6). Còn mở F6: giữ khóa dòng suốt lúc gọi SMTP |
| B6, Q10 | `NotificationChannelPolicy`, `QuietHoursCalculator`, `NotificationPreferenceServiceImpl` | T10, T11, U3–U5 | Đạt (đọc tĩnh) | Đạt (T10, T11, U3 đến U5) |
| B7, Q13, Q14, Q31 (1) | `RedisNotificationSignal`, `RedisConfig`, `NotificationStreamHub`, `NotificationStreamController`, `useNotificationStream` | T16, T18, T39 | Đạt (đọc tĩnh), chưa chạy với Redis thật | Đạt (T16, T18, T39) với Redis giả, chưa chạy với Redis thật. Còn mở F2: chưa đặt timeout Redis, T16 không bắt được |
| B10, Q4 B | `NotificationRepository.deleteOlderThan`, `NotificationDispatchScheduler` | T15, U8 | Đạt (đọc tĩnh) | Đạt (T15, U8) |
| B11, Q29 | `NotificationRenderer`, `NotificationFormats` (tiền là `long`, không số thực) | U1, U2, U11–U13, T38 | Đạt (đọc tĩnh) | Đạt (U1, U2, U11 đến U13, T38) |
| B14, B15, Q5, Q18–Q20 | các điểm gắn ở 6 service (xem PLAN §14.1) | T2–T9 | Đạt (đọc tĩnh) | Đạt (T2 đến T9). Còn mở: chuyến cước 0 không báo (câu 5); F3: lỗi mẫu hoặc ghi DB có thể làm hỏng giao dịch nghiệp vụ |
| B15, B19, Q22 | `PassengerIdentityApplicationServiceImpl`, `PassengerEntitlementApplicationServiceImpl`, `NotificationPublisherImpl.publishToPermissionHolders` | T24, T25 | Đạt (đọc tĩnh); người nhận suy ra, chờ xác nhận | Đạt (T24, T25). Quy tắc người nhận vẫn là suy ra, chưa xác nhận (câu 2) |
| B18, Q23, Q30 | các service nộp hồ sơ, `TicketOrderServiceImpl`, `TopUpPaymentServiceImpl` | T26, T35–T37 | Đạt (đọc tĩnh); nạp hết hạn chỉ phát khi có người hỏi | Đạt (T26, T35 đến T37). Nạp hết hạn chỉ phát khi có người hỏi |
| B20, Q24–Q28 | `SettlementNotifierImpl`, `SettlementRunServiceImpl`, `SettlementRunRejectHelper`, `OperatorStatementServiceImpl` | T27–T34, U14, U15 | Đạt (đọc tĩnh); người nhận FMC suy ra, chờ xác nhận | Đạt (T27 đến T34, U14, U15). Còn mở: F1 (kế toán thấy tổng cả kỳ), F5 (tài khoản bị khóa), người nhận FMC và người cấp 2 còn lại (câu 1, 3, 4, 6) |
| B13, B17, Q15, Q16, Q21, Q31, Q32 | `NotificationController`, `NotificationPreferenceController`, các màn trong `features/notifications` | T12, T19–T21, T40, T41 | Đạt qua kiểm tra giao diện của người dùng ("approve ui" 2026-11-12) | Đạt (T12, T19 đến T23, T39 đến T41, Vitest) và qua kiểm tra giao diện của người dùng ("approve ui" 2026-11-12) |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | `mvnw compile`, `npx tsc --noEmit`, `check-i18n` đạt; ESLint chạy trên file của task không có cảnh báo (cấu hình ESLint có sẵn lỗi thiếu plugin `react-hooks`, nên rule `set-state-in-effect` chưa được áp dụng); `check-design-tokens` không báo file nào của task | Test server (`Notification*Test`) và Vitest đã chạy, kết quả ở `TEST.md`. Bước 4 chưa đổi nhận xét về ESLint |
| Logic | Đã đọc tĩnh từng điểm gắn. Rủi ro đã ghi: một giá trị `null` truyền vào `Map.of` ở điểm gắn sẽ làm hỏng giao dịch nghiệp vụ (chưa thấy chỗ nào có thể null), và JPQL mới chỉ được Hibernate kiểm khi khởi động lần đầu | Rủi ro `Map.of` với giá trị null và lỗi ghi DB: REVIEW F3 xác nhận là chưa có biện pháp. JPQL mới đã được Hibernate kiểm khi các test scenario khởi động, không có lỗi |
| Ca trong TEST.md | Chưa chạy | 41/41 `Đạt` |
| Unit test | Chưa chạy | 15/15 `Đạt` (19 test trong `NotificationUnitTest`); tổng 54 test server, 24 Vitest |

Ghi chú: người nhận suy ra (Q22, Q27), nạp hết hạn (Q30), tên sản phẩm vé là mã, chuyến cước 0 không báo, xem PLAN §14.3.

### 6.1 Câu hỏi CRITICAL từ REVIEW vòng 1 (đang MỞ, chưa có đáp án của người)

Nguồn: `.vibe/UNI-81/REVIEW.md` bảng "Câu hỏi cho người". Cột Answer để trống cho tới khi người trả lời. Docs không chọn thay.

| # | Mức | Câu hỏi | Answer |
|---|---|---|---|
| 1 | CRITICAL (quyền xem) | Kế toán nhà vận hành có được thấy tổng doanh thu và thực chi toàn kỳ trong thông báo không, hay chỉ số liệu sao kê của tổ chức mình? (liên quan F1) | MỞ |
| 2 | CRITICAL (eligibility) | Mọi nhân viên đang hoạt động giữ quyền `IDENTITY:REVIEW` hoặc `ENTITLEMENT:REVIEW`, ở mọi tổ chức, đều nhận thông báo, đúng không? (Q22) | MỞ |
| 3 | CRITICAL (eligibility) | "Nhân viên FMC" là nhân viên cùng tổ chức với người lập kỳ có `SETTLEMENT:READ`, đúng chưa? Nếu người lập kỳ thuộc tổ chức khác FMC thì sao? (Q27) | MỞ |
| 4 | CRITICAL (phê duyệt) | Người duyệt cấp 2 còn lại có cần biết đồng nghiệp đã ký không, hay chỉ các bên đã liệt kê? | MỞ |
| 5 | CRITICAL (tiền) | Chuyến cước 0 (miễn phí Ring 1, `FREE_POOR`) có cần thông báo "đi miễn phí" không? (Q18) | MỞ |
| 6 | CRITICAL (tiền, phê duyệt) | Người duyệt kỳ và kế toán nhà vận hành phải là tài khoản `ACTIVE`, đúng không? (liên quan F5) | MỞ |

Thêm một điểm tài liệu chưa nhất quán, docs không tự chọn: `09-dispute-notification-report.md` §6 mục 6 viết "PII trong body thông báo: không nhúng số CCCD/số thẻ; chỉ TicketNo che", còn `IDENTITY_RECEIVED` và `IDENTITY_REVIEWED` đang nêu CCCD che bốn số cuối (Q29 yêu cầu nội dung chi tiết). Cần người xác nhận mức che được chấp nhận.

## 7. Thay đổi so với thiết kế gốc

Chưa có bảng hay cột nào bị xóa. Có bốn lệch so với `docs/database/09-dispute-notification-report.md`, đã ghi vào "Nhật ký thay đổi thiết kế" của 09 (mục 7) và trang overview chương 2 (bước 4, 2026-11-12). `DELIVERY.md` do bước 5 ghi:

| Điểm | Thiết kế gốc | UNI-81 | Lý do |
|---|---|---|---|
| Khóa chính và phân vùng của `tblNotification` | Phân vùng theo `BusinessDate`, khóa ghép | Bảng thường, khóa chính `NotificationId`, job xóa sau 90 ngày | Q4 B |
| Cột thời gian tạo | Chỉ mục dùng `CreatedAt` nhưng bảng không có cột | Thêm `CreatedAt` | Q4 B |
| Cột đếm thử lại | Không có | Thêm `AttemptCount` | Q12 |
| Ràng buộc duy nhất của `tblNotificationTemplate` | `TemplateCode` | `(TemplateCode, Channel)` | Q17: một mã có thể có hai kênh |

Migration là `V37__notification.sql` (develop đã dùng V33 đến V36). Chủ bảng: Kiên (thông báo thuộc phạm vi P1). Người cần báo: Tuấn Anh (`docker-compose.yml`, ví, vé, nạp ví) và Bảo (định danh, ưu đãi, tap).
