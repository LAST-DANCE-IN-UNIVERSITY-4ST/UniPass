# Delivery: UNI-98

## What landed

1. **Mẫu email chung.** Mọi thư hệ thống dùng một khung (`mail/layout.html`, lớp `MailLayout`): phần đầu thương hiệu, nội dung, nút hành động, phần chân thư, bản văn bản thuần đi kèm. Thư mã OTP, biên lai nạp tiền, hoàn tiền và mọi thông báo thường (trước là văn bản thuần) dùng khung này.
2. **Nút hành động.** Thông báo có nút theo mã sự kiện (duyệt kỳ ngay, xem kỳ, xem sao kê, mở ví, xem vé…), trùng trang mà chuông thông báo trên web mở. Nút chỉ mở màn hình web, không duyệt thẳng từ thư. Địa chỉ web lấy từ biến mới `WEB_BASE_URL`.
3. **Bảng chi tiết trong thư kỳ và sao kê.** Số tiền và thông tin cần thiết (mã kỳ, kỳ, phiên bản, tổng doanh thu, trợ giá, phải trả ròng, hạn xác nhận, lý do…) ghi vào payload lúc phát thông báo; thông báo sao kê mới mang thêm `operatorStatementId`.
4. **Quay lại trang đích sau đăng nhập** (`/login?next=`), chỉ nhận đường dẫn nội bộ.
5. **Bản in PDF** (sao kê, kỳ, duyệt kỳ, bảng phân rã, danh sách kỳ): nhãn tiếng Việt thay mã thô, thẻ số liệu, dòng tổng và dòng ghi nợ riêng, khối ký cấp 1 và cấp 2, tệp bằng chứng, bỏ việc in "Thực nhận" bằng doanh thu gốc.
6. **Tải tệp trong popup**: popup xác nhận sao kê (tùy chọn), từ chối sao kê (bắt buộc), phê duyệt kỳ (tùy chọn), từ chối kỳ (bắt buộc). Phần ngoài chỉ xem.
7. **Bộ lọc màn phê duyệt kỳ** (năm, tháng, trạng thái và cấp, phiên bản, loại kỳ, tranh chấp).
8. **Sửa lỗi**: người duyệt V1 bị báo "đã ký" ở V2 (màn chỉ tính lượt duyệt của phiên bản hiện hành); popup chi tiết quyết định bị lệch bố cục.

Đã làm rồi gỡ theo yêu cầu: mẫu mail khi sao kê được xác nhận (V52), hiển thị lịch sử phiên bản bị từ chối ở `/approvals`, phần tệp văn bản phê duyệt ở ngoài màn duyệt.

## Files to add

Stage đủ các file sau (đã `git add`, xem `git status`):

- Server: `config/MailProperties.java`, `AppConfig.java`; `security/MailLayout.java`, `MailHtml.java`, `NotificationMailTemplate.java`, sửa `OtpMailTemplate`, `TopUpReceiptTemplate`, `RefundReceiptMailTemplate`, `MailOtpSender`, `TopUpReceiptMailer`; `service/calculator/NotificationDeepLink.java`, `NotificationMailDetails.java`; `service/impl/EmailNotificationSender`, `NotificationDispatchServiceImpl`, `SettlementNotifierImpl`, `OperatorStatementServiceImpl`; `application.properties`; `mail/layout.html`, `mail/notification.html`, ba tệp thân thư.
- Server test: `MailLayoutTest`, `SharedMailLayoutTest`, `NotificationDeepLinkTest`, `NotificationMailTemplateTest`, `NotificationMailDetailsTest`, `MailPropertiesTest`; sửa `NotificationUnitTest`, `NotificationSettlementScenarioTest`.
- Cấu hình: `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`, `docs/deploy/backend-deploy.md`.
- Frontend: `nextPath.ts`, `destination.ts`, `ProtectedRoute`, `SessionGate`, `LoginForm`, `notificationLink.ts`; `reportLabels.ts`, `reportDocs.ts`, `runReportDocs.ts`, `loadStatementEvidence.ts`, `pdfReport.ts`, `pdfmake.d.ts`; `StatementEvidencePicker`, `ConfirmStatementModal`, `DisputeStatementModal`, `StatementEvidenceSection`, `StatementDetailScreen`; `DecisionEvidencePicker`, `ApproveRunModal`, `RejectRunModal`, `ApprovalDetailScreen`, `ApprovalFilterCard`, `ApprovalsListScreen`, `filterRuns.ts`, `ApprovalsTab`, `RunDetailView`; xóa `DecisionEvidenceUpload.tsx`.
- Frontend test: `nextPath.test.ts`, `notificationLink.test.ts`, `reportLabels.test.ts`, `reportDocsUni98.test.ts`, `filterRuns.test.ts`; sửa `ProtectedRoute.test.tsx`.
- Tài liệu: `docs/overview/chuong-{1,2,3}-.../kien/uni-98-mau-email-chung.md`, `docs/overview/00-muc-luc.md`, cả thư mục `.vibe/UNI-98/`.

Không stage: `.env`, `.cursor/agent-gate.json`, `frontend/test-results/`, và `.claude/settings.json` (đang có thay đổi riêng không thuộc task này).

## Commit message

`UNI-98: shared HTML mail template with action buttons and detail tables, PDF report fixes, evidence upload in approval popups, approvals filters`

## Human does this

1. Xem các file đã stage (`git status`, `git diff --cached`).
2. **Trước khi chạy bản mới ở mọi môi trường**: thêm `WEB_BASE_URL` (địa chỉ web công khai, ví dụ `https://unipass.example`) vào `.env`; thiếu biến thì server không khởi động. Chạy `node scripts/init-env.mjs` bổ sung mẫu cho môi trường dev.
3. Commit bằng message trên.
4. Xem 9 ca màn hình ở `TEST.md` (T21, T22, T32–T35, T38–T40): thư trong Mailpit (`http://127.0.0.1:8025`), năm bản in PDF, các popup, màn duyệt V2. Tạo thông báo kỳ hoặc sao kê **mới** để thấy bảng chi tiết (thông báo cũ chỉ có câu văn và nút).
5. Deploy theo các bước dưới.

## Run

- Server: `bash scripts/unipass.sh start` (hoặc Windows: `node scripts\init-env.mjs; docker compose up -d --build --wait postgres mailpit server`).
- Test: `bash scripts/unipass.sh test MailLayoutTest,SharedMailLayoutTest,NotificationDeepLinkTest,NotificationMailTemplateTest,NotificationMailDetailsTest,MailPropertiesTest,NotificationUnitTest,NotificationSettlementScenarioTest`; frontend (PowerShell, `D:` viết hoa): `cd frontend; npx vitest run tests/unit/auth/nextPath.test.ts tests/unit/notifications/notificationLink.test.ts tests/unit/clearing/reportLabels.test.ts tests/unit/clearing/reportDocsUni98.test.ts tests/unit/approvals/filterRuns.test.ts`.
- Kiểm tra `docs/api` (không đổi): `bash scripts/unipass.sh docs` trên WSL (Git Bash thiếu `setsid`).
- Frontend dev: `cd frontend; npm run dev`.

## Config

Biến môi trường mới (chỉ tên): `WEB_BASE_URL` (không bí mật, bắt buộc). Đã thêm vào `.env.example`, `scripts/init-env.mjs` (KEYS), `docker-compose.yml` (server) và `docs/deploy/backend-deploy.md`. Không có biến frontend mới.

## Tests that passed

- Máy chủ: 257 bài, 0 lỗi (mail mới và cũ, 9 lớp kịch bản: thông báo, sao kê, duyệt, OTP). Chạy bằng `scripts/unipass.sh test` trên PostgreSQL 16 của Docker Compose.
- Giao diện: 91 bài của nhiệm vụ, 0 lỗi; các test cũ liên quan (`ProtectedRoute` sau khi cập nhật, `reportDocs`, `destination`) đạt.
- `TEST.md`: 30 ca Đạt, 9 ca Chờ người chạy (màn hình), 0 Không đạt.
- `check-i18n`: OK. `tsc --noEmit`: không lỗi trong `src/`.
- Không chạy: vòng rà soát 1 và 2 (người dùng bỏ qua); `scripts/unipass.sh docs` (không đổi API, Git Bash thiếu `setsid`); Playwright (không có e2e cho task này).
- Đã biết, có từ trước và không do task: `npm run lint` toàn dự án hỏng cấu hình; 31 bài Vitest hỏng ở 30 tệp không liên quan; `check-design-tokens` báo 483 màu lệch toàn dự án.

## Thay đổi thiết kế cần báo team

Không có thay đổi bảng hay cột nào (không migration). Cần báo: **Tuấn Anh** (giữ `docker-compose.yml`): biến mới `WEB_BASE_URL` truyền vào dịch vụ `server`, môi trường deploy phải đặt giá trị trước khi chạy bản mới. Báo Bảo nếu dùng chung khung thư cho thông báo của phân hệ Đo (không đổi mã của Bảo).
