# | Đồng ý toàn bộ (cùng câu trả lời Q16, Q18, Q19 ngày 2026-11-25). |
| Đồng ý toàn bộ (cùng câu trả lời Q16, Q18, Q19 ngày 2026-11-25). |
| A: thêm dòng riêng "Ghi nợ (DR)" và dòng tổng cộng, không cấn trừ trong báo cáo (người dùng chọn "Thêm dòng riêng, không cấn trừ (Recommended)" 2026-11-25). |
| Đồng ý toàn bộ (người dùng chọn "Đồng ý toàn bộ (Recommended)" 2026-11-25). |
| Sửa luôn cho đồng nhất: cả 5 bản in (sao kê, kỳ, duyệt, bảng phân rã chi tiết kỳ, danh sách kỳ) (người dùng chọn "Sửa luôn cho đồng nhất (Recommended)" 2026-11-25). |
Spec: UNI-98 — Template email chung

Status: `APPROVED`
Database: không đọc, không ghi bảng nào. `tblNotification` giữ nguyên (`docs/database/09-dispute-notification-report.md` §4.5)
P0: không thuộc 38 bảng P0 vì không đụng bảng. Chức năng thông báo nằm trong P1 theo UNI-81 (`.vibe/UNI-81/SESSION.md`). Người dùng đã giao task này nên coi là trong phạm vi; Q1 xác nhận lại phạm vi.

## 1. Hiện trạng (đọc từ code, không phải quyết định)

| # | Hiện trạng | Nguồn |
|---|---|---|
| H1 | Có 3 chỗ gọi `JavaMailSender`, mỗi chỗ tự dựng `MimeMessage`: `MailOtpSender`, `TopUpReceiptMailer`, `EmailNotificationSender` | `server/src/main/java/vn/unipass/security/`, `service/impl/EmailNotificationSender.java` |
| H2 | Có 3 file HTML riêng: `mail/otp.html`, `mail/topup-receipt.html`, `mail/refund-receipt.html`. Khung ngoài (nền, thẻ 600 px, header xanh, footer) được chép lại ở từng file | `server/src/main/resources/mail/` |
| H3 | Mọi thông báo EMAIL còn lại gửi bằng `EmailNotificationSender.send`: văn bản thuần, tiêu đề là `Title`, thân là `Body`, không có nút | `NotificationDispatchServiceImpl.sendOne` |
| H4 | Chỉ thông báo hoàn tiền (`refundReceiptId` trong payload) gửi HTML có nút "Xem hóa đơn". Gốc link lấy từ `corsAllowedOrigins.get(0)` | `NotificationDispatchServiceImpl.sendRefundMail` |
| H5 | 22 mã thông báo; 8 mã thuộc kỳ và sao kê: `SETTLEMENT_PENDING_APPROVAL`, `SETTLEMENT_SUBMITTED`, `SETTLEMENT_STEP_APPROVED`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED`, `SETTLEMENT_STATEMENT_READY`, `SETTLEMENT_STATEMENT_DISPUTED`, `SETTLEMENT_STATEMENT_CONFIRMED` (chú thích của enum ghi 21 mã, đếm thực tế là 22) | `enums/NotificationTemplateCode.java` |
| H6 | Payload của thông báo kỳ chỉ có `code` và `settlementRunId`. Thông báo sao kê không mang `statementId` | `SettlementNotifierImpl.payloadOf`, `NotificationPublisherImpl.payloadJson` |
| H7 | Web có trang `/approvals/{runId}`, `/settlement/{runId}`, `/statements`, `/statements/{statementId}`, `/receipts/{id}` | `frontend/src/app/(dashboard)/` |
| H8 | Web chưa có "đăng nhập xong quay lại trang cũ" | grep `next=`, `redirect=`, `returnTo` không ra kết quả |
| H9 | `AUTH_OTP_TTL`, `MAIL_FROM` đọc từ env, không có giá trị mặc định trong code | `AuthProperties`, `application.properties` |

## 2. Behavior (chỉ ghi câu có nguồn)

Các câu dưới đây ghi lại yêu cầu của người dùng ngày 2026-11-25. Chi tiết nào chưa có nguồn nằm ở mục 4 và chưa được viết thành hành vi.

- B1. Mọi email hệ thống dùng chung một khung (header thương hiệu, vùng nội dung, nút hành động tùy chọn, footer). Nguồn: yêu cầu người dùng "implement 1 template cho các email".
- B2. Email gửi về phải chuẩn, đẹp, chuyên nghiệp, đồng nhất. Nguồn: yêu cầu người dùng.
- B3. Email duyệt kỳ, liên quan tới kỳ và sao kê có nút bấm hành động. Nguồn: yêu cầu người dùng "có nút bấm hành động hoặc thực hiện ngay".
- B4. Nút hành động là link tới trang web. Nguồn: trả lời của người dùng 2026-11-25.
- B5. Gốc link của web cấu hình theo môi trường để sau khi deploy link vẫn mở đúng web. Nguồn: trả lời của người dùng 2026-11-25. Tên biến và cách cấu hình: Q2.
- B6. Mọi cấu hình đọc từ env, không có giá trị mặc định trong code; biến mới thêm vào `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml`. Nguồn: `CLAUDE.md`, `.claude/rules/unipass-backend.md`.
- B7. Email vẫn có bản văn bản thuần đi kèm HTML (đang là hành vi của OTP, biên lai nạp tiền, hoàn tiền). Nguồn: `OtpMailTemplate`, `RefundReceiptMailTemplate` (H1, H2); giữ nguyên.
- B9. Mail của 8 mã kỳ và sao kê có bảng chi tiết (nhãn và giá trị) ngoài câu văn: số liệu và thông tin cần thiết của kỳ hoặc sao kê đó. Số tiền chỉ in lại số đã lưu của kỳ hoặc sao kê, không tính lại. Nguồn: yêu cầu người dùng 2026-11-25 "có thể gửi cả số tiền, các thông tin chi tiết khác cần thiết"; Q12, Q13.
- B8. Không đổi số tiền, mã OTP, hạn OTP, lý do từ chối hay bất kỳ giá trị nghiệp vụ nào được in trong email; chỉ đổi cách trình bày. Nguồn: khóa nghiệp vụ trong `CLAUDE.md` (tiền là số nguyên VND, định dạng do `TopUpReceiptTemplate.vnd` và `NotificationFormats`).

## 3. Out of scope

- Gửi mail kiểu khác: kênh PUSH, SMS, WEBHOOK vẫn "designed, not built" (`UNI-81`).
- Đổi logic gửi, thử lại, giờ yên tĩnh, tùy chọn kênh của thông báo (`UNI-81`).
- Nút duyệt hoặc từ chối chạy thẳng từ email mà không qua màn hình web (xem Q3).
- Bản tiếng Anh của email: nội dung thông báo chỉ có tiếng Việt (`docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-81-thong-bao.md` mục 3.1).
- Đổi bảng, cột, migration.

## 4. Data

Không đọc, không ghi bảng mới. Đọc `tblNotification.Title`, `Body`, `Payload` (đã có) để dựng mail. Biến môi trường mới nếu Q2 chọn phương án A: một biến gốc URL web (không phải bí mật).

## 5. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | H1, H3, H5 | Phạm vi mail dùng template chung: (A) tất cả: OTP, biên lai nạp tiền, hoàn tiền, và mọi thông báo EMAIL (22 mã, hiện là văn bản thuần); (B) chỉ OTP, biên lai nạp tiền, hoàn tiền và nhóm kỳ, sao kê. Khuyến nghị A vì yêu cầu là "mọi email không đồng nhất". |  A (người dùng 2026-11-25: "duyệt các đề xuất"): tất cả mail dùng template chung. |
| Q2 | H4, B5, `.env.example`, `docker-compose.yml` | Gốc link web lấy từ đâu khi deploy? (A) Biến mới `WEB_BASE_URL` (không có mặc định trong code, đặt trong `.env.example` mẫu `http://localhost:3000`, `init-env.mjs`, `docker-compose.yml`, `docs/deploy/backend-deploy.md`), bỏ cách mượn `corsAllowedOrigins[0]` ở H4; (B) giữ mượn `CORS_ALLOWED_ORIGINS` phần tử đầu. Khuyến nghị A: CORS có thể liệt kê nhiều origin (có cả `:3010` của logview) nên phần tử đầu không đảm bảo là web chính. Đây là thay đổi cấu hình triển khai: khi chuyển sang A, môi trường đã deploy phải thêm biến này trước khi chạy bản mới (thiếu biến thì server không khởi động, đúng quy ước "không giá trị mặc định"). |  A: biến mới WEB_BASE_URL, bỏ mượn CORS (người dùng: "duyệt các đề xuất"). |
| Q3 | H5, H6, B3, B4 | Nút "thực hiện ngay" trong email kỳ chỉ **mở màn hình web** tương ứng, người dùng thao tác duyệt, từ chối, ghi lý do và bằng chứng trên web. Không duyệt thẳng bằng một lần bấm trong email, vì duyệt có hai cấp, người lập không tự duyệt, từ chối cần lý do và bằng chứng (`CLAUDE.md`, "Locked business rules"), và link trong email có thể bị chuyển tiếp. Đúng ý bạn không? (A) Đúng, chỉ mở màn hình. (B) Muốn duyệt thẳng từ email, nói rõ cách xác thực. |  Chỉ mở màn hình web, không duyệt thẳng từ email (người dùng: "duyệt các đề xuất"). |
| Q4 | H5, H7 | Nhãn nút và trang đích cho từng mã (đề xuất ở bảng bên dưới Q10). Bạn xác nhận hoặc sửa. Riêng sao kê: payload thiếu `statementId` (H6), nên (A) thêm `statementId` vào payload của thông báo sao kê rồi mở `/statements/{statementId}` (sửa `SettlementNotifierImpl`, thông báo cũ đã lưu không có `statementId` nên rơi về danh sách), hoặc (B) luôn mở danh sách `/statements`. Khuyến nghị A. |  Bảng nhãn nút và trang đích như đề xuất; sao kê chọn A: thêm statementId vào payload, thông báo cũ rơi về /statements (người dùng: "duyệt các đề xuất"). |
| Q5 | H8 | Người nhận bấm nút khi chưa đăng nhập sẽ vào `/login`, sau đó **không** quay lại trang đích (H8). (A) Chấp nhận trong task này: sau khi đăng nhập họ tự mở lại, hoặc dùng trang chủ. (B) Làm thêm "đăng nhập xong quay lại" trong `frontend/` (thêm tham số đích, kiểm tra chỉ cho đường dẫn nội bộ để tránh chuyển hướng mở). Khuyến nghị B vì nút "thực hiện ngay" mà phải mò tìm lại trang thì mất ý nghĩa, nhưng nó thêm màn hình và mở rộng phạm vi sang frontend (cần `approve ui`). |  B: làm "đăng nhập xong quay lại trang đích" trong frontend/, chỉ nhận đường dẫn nội bộ; cần approve ui (người dùng: "duyệt các đề xuất"). |
| Q6 | `docs/agent/orchestrator.md` bảng đã duyệt | Cách dựng template: (A) không thêm thư viện: một file khung `mail/layout.html` và các file thân `mail/*.html`, một lớp Java điền chỗ trống và escape HTML (như `OtpMailTemplate` đang làm); (B) thêm Thymeleaf hoặc MJML (chưa được duyệt). Khuyến nghị A. |  A: không thêm thư viện, file khung mail/layout.html (người dùng: "duyệt các đề xuất"). |
| Q7 | B1, B2 | Thương hiệu: logo. Ảnh trong email bị nhiều trình đọc chặn mặc định, nên đề xuất giữ chữ "UniPass" và dòng "Vé liên thông giao thông công cộng Hà Nội" trên nền xanh `#006b45` như hiện tại (token màu của design system), không nhúng ảnh. Đồng ý? Có cần địa chỉ liên hệ, hotline, đường dẫn trang chính sách trong footer không? (không có tài liệu nào quy định, nên mặc định không thêm) |  Giữ chữ UniPass trên nền xanh, không ảnh, không thêm hotline hay địa chỉ (người dùng: "duyệt các đề xuất"). |
| Q8 | B7 | Sau khi sửa, mail của mọi mã đều là HTML. Mail thông báo thường đang gửi `Title` làm tiêu đề thư và `Body` làm thân văn bản thuần. Đề xuất: tiêu đề thư giữ `[UniPass] <Title>`, thân HTML hiển thị `Title` là dòng đầu, `Body` giữ xuống dòng, thêm bảng "thông tin" nếu thông báo có sẵn các cặp nhãn-giá trị. Cần biết `Body` hiện có chứa các cặp đó không. Tôi sẽ không đổi nội dung tiếng Việt của `Body`. Đồng ý? |  Đồng ý: tiêu đề [UniPass] <Title>, thân HTML từ Body, không đổi nội dung tiếng Việt (người dùng: "duyệt các đề xuất"). |
| Q9 | B8, test | Các test hiện có (`OtpMailTemplateTest`, `TopUpReceiptTemplateTest`, `RefundReceiptMailTemplateTest`, `NotificationUnitTest`) kiểm tra chuỗi đặc trưng trong mail. Khi đổi khung, chúng phải sửa phần dựng HTML nhưng giữ nguyên các giá trị kỳ vọng (mã OTP, số tiền, hạn). Đồng ý cho sửa các file test này chỉ ở phần HTML? |  Đồng ý sửa 4 file test mail chỉ ở phần HTML, giữ giá trị kỳ vọng (người dùng: "duyệt các đề xuất"). |
| Q10 | `CLAUDE.md` | Người nhận mail kỳ là nhân viên (`forStaff`), nên email chứa số tiền gộp của kỳ (tổng doanh thu, phải trả ròng) gửi tới hộp thư cá nhân. Đây là dữ liệu đã nằm sẵn trong `Body` thông báo hiện tại. Giữ nguyên, hay chỉ gửi tiêu đề và nút, không đưa số tiền vào email? |  Giữ nguyên số tiền gộp trong Body (người dùng: "duyệt các đề xuất"). |
| Q11 | notificationLink.ts (web), navConfig.ts | Kiểm tra trang đích theo vai trò (đã hứa ở Q4): web đã có bảng mã → trang cho chuông thông báo. Với `SETTLEMENT_SUBMITTED`, `STEP_APPROVED`, `APPROVED`, `REJECTED` web mở `/settlement/{runId}`, không phải `/approvals/{runId}`; `/approvals` chỉ cho vai trò `SETTLEMENT:APPROVE`, người lập và nhân viên trung tâm bấm vào sẽ bị đẩy về `/dashboard`. Nút trong email đi đâu? (A) Khớp bảng của web. (B) Giữ bảng đề xuất cũ (mọi mã kỳ đi `/approvals`). Khuyến nghị A. | A: khớp bảng của web (người dùng chọn "Khớp bảng của web (Recommended)" 2026-11-25). |
| Q12 | B9; SettlementNotifierImpl, OperatorStatementServiceImpl | Bảng chi tiết lấy số liệu từ đâu: (A) chụp lúc phát thông báo: ghi sẵn các cặp nhãn-giá trị vào payload (jsonb `mailDetails`, không đổi bảng), mail khớp thông báo trong chuông, không đọc thêm bảng khi gửi; thông báo cũ chưa có thì mail như hiện tại (chỉ câu văn). (B) đọc lại từ DB lúc gửi mail. Khuyến nghị A. | A: chụp lúc phát thông báo (người dùng chọn "Chụp lúc phát thông báo (Recommended)" 2026-11-25). |
| Q13 | B9; SettlementRun, OperatorStatement | Dòng trong bảng: kỳ (5 mã): mã kỳ, kỳ đối soát, phiên bản, cấp duyệt (nếu có), người lập hoặc người ký hoặc người từ chối, tổng doanh thu, trợ giá, phải trả ròng, lý do từ chối (nếu bị từ chối). Sao kê (3 mã): mã sao kê, đơn vị, kỳ, doanh thu gộp, trợ giá, tiền mặt đã thu, khấu trừ, phải trả ròng, hạn xác nhận (sao kê mới) hoặc lý do và số bằng chứng (bị từ chối). | Đủ các số chính (người dùng chọn "Đủ các số chính (Recommended)" 2026-11-25). |

### Nút hành động theo mã (chốt sau Q4 và Q11)

Đích mirror đúng bảng mã → trang của chuông thông báo trên web, để bấm từ email hay từ chuông đều tới cùng một trang. Chỉ đổi một dòng ở web: `SETTLEMENT_STATEMENT_READY` mở chi tiết khi payload có `operatorStatementId` (Q4 A), thiếu thì về `/statements`. Nhãn nút do tôi đặt.

| Mã | Nhãn nút | Đích (thiếu id thì rơi về trang danh sách) |
|---|---|---|
| `SETTLEMENT_PENDING_APPROVAL` | Duyệt kỳ ngay | `/approvals/{settlementRunId}`, hoặc `/approvals` |
| `SETTLEMENT_SUBMITTED`, `SETTLEMENT_STEP_APPROVED`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED` | Xem kỳ đối soát | `/settlement/{settlementRunId}`, hoặc `/settlement` |
| `SETTLEMENT_STATEMENT_READY`, `SETTLEMENT_STATEMENT_CONFIRMED`, `SETTLEMENT_STATEMENT_DISPUTED` | Xem sao kê | `/statements/{operatorStatementId}`, hoặc `/statements` |
| `WALLET_TOPUP`, `WALLET_TOPUP_FAILED`, `TAP_DENIED_INSUFFICIENT_BALANCE` | Mở ví | `/wallet` |
| `TICKET_PURCHASED`, `TICKET_ACTIVATED`, `TICKET_CANCELLED` | Xem vé | `/tickets` |
| `TICKET_CONCESSION_REFUND` | Xem hóa đơn hoàn tiền | `/receipts/{refundReceiptId}`, hoặc `/tickets` |
| `RIDE_CHARGED` | Xem chuyến đi | `/trips` |
| `IDENTITY_REVIEWED`, `IDENTITY_RECEIVED`, `ENTITLEMENT_REVIEWED`, `ENTITLEMENT_RECEIVED` | Xem hồ sơ | `/profile` |
| `IDENTITY_SUBMITTED`, `ENTITLEMENT_SUBMITTED` | Xem hồ sơ chờ duyệt | `/entitlements/review` |

Mã chưa có trong bảng: mail không có nút, vẫn dùng khung chung.

### 5b. Mở rộng: sửa các bản in PDF (người dùng 2026-11-25, làm tiếp trong UNI-98)

Yêu cầu: "Fix các màn in sao kê, kỳ... đang in thiếu hoặc mất thông tin. Hãy chỉnh sửa lại các màn in sao cho đúng, chuẩn và chuyên nghiệp, chi tiết hơn nữa, đẹp hơn nữa". Người dùng chọn các bản in: sao kê đơn vị, kỳ đối soát (chốt kỳ), duyệt kỳ. Mã Jira: làm tiếp trong UNI-98 (người dùng chọn).

Nội dung bản in đã có nguồn: UNI-78 SPECS mục 6 (Q15–Q23). Q16: "Trường API không có thì in '-', không bịa số". Code: `reportDocs.ts`, `runReportDocs.ts`, `reportBasis.ts`, `pdfReport.ts`, `PrintReportButton.tsx`. In từ `StatementDetailScreen` (sao kê), `SettlementScreen`, `RunDetailView`, `SettlementBreakdownTreeTable` (kỳ), `ApprovalDetailScreen` (duyệt).

Khoảng trống tôi đọc thấy trong code in (chưa xem được bản PDF thật; xin người dùng bổ sung chỗ khác nếu có):

| # | Khoảng trống | Chỗ trong code | Dữ liệu API đã có nhưng chưa in |
|---|---|---|---|
| G1 | Mã trạng thái thô in ra chữ Anh: `CONFIRMED`, `CALCULATED`, `APPROVED`, `REJECTED` | `text(statement.status)`, `text(run.status)`, `a.decision` | Nhãn tiếng Việt đã dùng trên màn hình |
| G2 | "Thực nhận" in bằng doanh thu gốc khi thiếu số: `netPayableVnd ?? grossRevenueVnd`, trái Q16 (không bịa số) | `reportDocs.ts`, `runReportDocs.ts` | In `-` khi thiếu |
| G3 | Thông tin kỳ thiếu: người lập kỳ, tiền mặt đã thu, ghi chú kỳ, mã băm dữ liệu đầu vào, ngày trình | `infoSection`, `totalsSection` | `calculatedByName`, `totalCashCollectedVnd`, `notes`, `inputDataHash` |
| G4 | Sao kê thiếu: hạn xác nhận, người xác nhận, ghi chú xác nhận, tự động xác nhận, tệp bằng chứng | thông tin sao kê | `confirmDeadlineAt`, `confirmedByName`, `confirmComment`, `autoConfirmed`, `evidenceFiles` |
| G5 | Lượt duyệt thiếu ghi chú, lý do từ chối, bằng chứng, nhãn cấp duyệt (chỉ in số cấp) | `approvalsSection` | `comment`, `evidenceFiles`, `approvalLevel` |
| G6 | Thống kê theo tuyến bỏ các dòng ghi nợ (DR) nên tổng theo tuyến có thể lệch số liệu tổng sao kê; bảng chi tiết vé không có dòng tổng | `aggregateByRoute`, `lineTable` | Dòng `direction = DR` |
| G7 | Bảng "Sao kê theo đơn vị" của báo cáo kỳ thiếu tiền mặt đã thu và hạn xác nhận; không có dòng tổng cộng | `summarySection` | |
| G8 | Khối ký chỉ có "Người lập" và "Xác nhận của đơn vị"; không có chỗ ký cho từng cấp duyệt (cấp 1, cấp 2) | `baseDefinition` | `approvals` có tên và thời điểm |
| G9 | Danh sách kỳ chỉ in tháng của kỳ, không in khoảng ngày | `buildRunListReportDoc` | `periodStart`, `periodEnd` |

Lỗi người dùng báo 2026-11-25 (ảnh bản in): sao kê đơn vị có tệp bằng chứng nhưng bản in ghi "Tệp bằng chứng: -". Nguyên nhân: API chi tiết sao kê trả tệp ở trường `evidenceFiles` cạnh `statement`, không nằm trong `statement`; chi tiết kỳ không trả tệp của sao kê. Bản in đọc `statement.evidenceFiles` nên luôn rỗng. B14: bản in sao kê in tệp từ `evidenceFiles` của chi tiết sao kê; bản in kỳ đọc chi tiết từng sao kê của kỳ lúc bấm in (`getOperatorStatement`) để in tên và dung lượng tệp; sao kê không đọc được thì không in tệp, không bịa danh sách. Nguồn: UNI-78 Q16 (in đủ, trường không có in "-").

Hành vi mới (B10–B12), có nguồn: B10 mọi trạng thái in bằng nhãn tiếng Việt như màn hình (nguồn: yêu cầu "chuẩn và chuyên nghiệp"; nhãn lấy từ chính nhãn của màn hình, không đặt chữ mới); B11 trường API không có in `-` và không bao giờ thay bằng số khác (nguồn: UNI-78 Q16); B12 số liệu chỉ in lại số API trả, không tính lại (nguồn: UNI-78 `reportDocs.ts` ghi chú và `reportBasis.ts`).

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q15 | UNI-78 Q15–Q23, G1–G9 | Phạm vi sửa: ba bản in bạn chọn (sao kê, kỳ, duyệt) dùng chung các hàm dựng PDF với bản in bảng phân rã chi tiết kỳ (`buildBreakdownReportDoc`) và danh sách kỳ (`buildRunListReportDoc`), nên sửa khung và bảng chung sẽ đổi cả hai. Sửa luôn hai bản đó cho đồng nhất (khuyến nghị), hay giữ nguyên? | |
| Q16 | G3, G4, G5, G7 | Thêm vào bản in các dòng ở cột "Dữ liệu API đã có" của G3, G4, G5, G7 (người lập kỳ, tiền mặt đã thu, ghi chú kỳ, mã băm, hạn xác nhận, người xác nhận, ghi chú, tệp bằng chứng liệt kê tên, ghi chú và lý do của từng lượt duyệt). Đồng ý toàn bộ, hay bỏ dòng nào? | |
| Q17 | G6; `aggregateByRoute` ghi "no rule for it in the spec" | Dòng ghi nợ (DR) hiện bị bỏ khỏi thống kê theo tuyến. Không có tài liệu nào quy định cách cấn trừ. Chọn: (A) giữ nguyên cách cộng chỉ các dòng ghi có và thêm một dòng riêng "Ghi nợ (DR)" cùng tổng cộng để người đọc đối chiếu, không cấn trừ trong báo cáo (khuyến nghị); (B) cấn trừ DR vào từng tuyến (cần bạn xác nhận công thức, vì là công thức cộng trừ tiền). | |
| Q18 | G8 | Khối ký: thêm hàng chữ ký "Cấp 1" và "Cấp 2" với tên người duyệt và thời điểm lấy từ lượt duyệt đã có (để trống khi chưa duyệt), bên cạnh "Người lập" và "Xác nhận của đơn vị". Đồng ý? | |
| Q19 | G9 | Danh sách kỳ in khoảng ngày (`01/10/2026 – 31/10/2026`) thay cho chỉ tháng. Đồng ý? | |

### 5c. Mở rộng: tải tệp bằng chứng trong popup xác nhận sao kê (người dùng 2026-11-25)

Yêu cầu: "Chỉnh lại chỗ xác nhận sao kê của các bộ phận. Hiện tại có cho gửi tài liệu nhưng popup không có chỗ upload, upload ở phần bên ngoài là sai. Hãy chuyển nó vào popup".

Nguồn hành vi: UNI-73 SPECS B13 "Nhà vận hành xác nhận sao kê: tệp tùy chọn", B12 "từ chối: bắt buộc lý do và ít nhất 1 tệp", B11 (loại và dung lượng tệp); backend chỉ nhận tệp khi sao kê `DRAFT` (`uploadEvidence`, `STATEMENT_NOT_DRAFT`). Hiện trạng: popup từ chối (`DisputeStatementModal`) đã có chỗ tải tệp; popup xác nhận (`ConfirmStatementModal`) không có; phần "Tài liệu & Bằng chứng đối soát" ở ngoài (`StatementEvidenceSection`) có nút tải lên và xóa.

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q21 | UNI-73 B11–B13, `StatementEvidenceSection`, `ConfirmStatementModal`, `DisputeStatementModal` | Chỗ tải tệp chỉ nằm trong hai popup (Xác nhận: tùy chọn; Từ chối: bắt buộc). Phần bên ngoài chỉ còn xem, xem trước và tải về, không còn nút tải lên hay xóa. | Có. Lời người dùng 2026-11-25: "upload ở phần bên ngoài là sai. Hãy chuyển nó vào popup". Làm đúng như vậy. |

### 5d. Mở rộng: bộ lọc màn Phê duyệt kỳ cho cấp 1 và cấp 2 (người dùng 2026-11-25)

Yêu cầu: "Bổ sung bộ lọc cho role duyệt cấp 1, cấp 2; hiện tại bộ lọc đang ít và thiếu" (kèm ảnh danh sách kỳ). Hiện trạng: `ApprovalsListScreen` chỉ có ô tìm theo mã kỳ hoặc tháng và một danh sách trạng thái (Tất cả, chờ tôi duyệt, chờ cấp 1, chờ cấp 2, hoàn tất, bị từ chối). Màn Chốt kỳ có `SettlementFilterCard` (năm, tháng, trạng thái, loại kỳ, từ khóa). Lọc làm phía trình duyệt trên danh sách đã tải (`getSettlementRuns`), không đổi API.

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q22 | `ApprovalsListScreen.tsx`, `SettlementFilterCard.tsx`; dữ liệu `SettlementRunSummary` (`periodStart`, `runVersion`, `hasSubsidy`, `totalSubsidyVnd`, `disputedStatementsCount`, `status`) | Bộ lọc nào thêm? Năm và tháng đối soát, phiên bản, loại kỳ (có trợ giá hay không), tranh chấp sao kê (có hay không); giữ ô tìm kiếm và danh sách trạng thái; không thêm khoảng ngày cập nhật hay khoảng tiền. | Người dùng chọn: "Năm và tháng đối soát", "Phiên bản", "Loại kỳ: có trợ giá / không", "Tranh chấp sao kê: có / không" và "Không thêm" khoảng ngày cập nhật và khoảng tổng phân bổ (2026-11-25). |

### 5e. Lỗi: kỳ V2 báo "Bạn đã ký duyệt kỳ này ở Cấp 1" (người dùng 2026-11-25)

Hiện tượng: người duyệt cấp 1 duyệt V1, rồi từ chối ở cấp 2 hoặc kỳ bị từ chối; kỳ tính lại thành V2 và trình duyệt lại; màn duyệt báo người đó đã ký cấp 1 và không cho duyệt. Nguyên nhân: `ApprovalDetailScreen` tìm người đã duyệt trong mọi lượt duyệt của kỳ, không lọc theo phiên bản. Server đúng: `approveRun` và `rejectRun` chỉ chặn khi người đó đã quyết định trong cùng phiên bản (`existsBySettlementRunIdAndRunVersionAndDecidedBy`, `APPROVER_ALREADY_DECIDED`). B15: người duyệt đã quyết định ở phiên bản trước vẫn duyệt được phiên bản mới; chỉ lượt của phiên bản hiện hành tính. Nguồn: `SettlementRunServiceImpl` dòng 619 và 759 (quy tắc theo phiên bản), `RunProgressSteps` đã lọc theo phiên bản, "UP-CLR-15" (người duyệt khác nhau trong một phiên bản).

### 5f. Tệp của người duyệt cấp 1, cấp 2 trong popup, và tệp theo phiên bản (người dùng 2026-11-25)

Yêu cầu: "Màn ký phê duyệt của cấp 1, cấp 2 cũng phải được gửi tài liệu chứ?" và "Văn bản phê duyệt / Tờ trình đính kèm (1 tệp) của V1 lại hiện ở cả V2?".

Nguồn hành vi: UNI-73 SPECS B14–B17 (tệp của người duyệt: tùy chọn khi duyệt, bắt buộc khi từ chối; tệp chờ được gắn vào quyết định khi lưu: `attachPendingEvidence` trong `approveRun` và `rejectRun`). Hiện trạng: `RejectRunModal` đã có chỗ tải tệp; `ApproveRunModal` không có; phần "Văn bản phê duyệt / Tờ trình đính kèm" bên ngoài (`DecisionEvidenceUpload`) có nút tải lên và xóa, và liệt kê tệp của mọi lượt duyệt của mọi phiên bản (`run.approvals.flatMap`, không lọc phiên bản).

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q23 | UNI-73 B14–B17, `ApproveRunModal`, `RejectRunModal`, `DecisionEvidenceUpload`; cùng nguyên tắc Q21 | Chỗ tải tệp của người duyệt chỉ nằm trong hai popup (Phê duyệt: tùy chọn; Từ chối: bắt buộc). Phần bên ngoài chỉ còn xem, xem trước, tải về, và chỉ liệt kê tệp của phiên bản hiện hành; tệp phiên bản trước nằm ở tab Duyệt. | Có. Người dùng hỏi popup cấp 1, cấp 2 phải gửi được tài liệu và tệp V1 không được hiện ở V2 (2026-11-25); làm theo nguyên tắc đã chốt ở Q21 (tải trong popup). |

B16: tệp đính kèm quyết định của phiên bản trước không hiện ở phiên bản sau (lượt duyệt thuộc `runVersion` của nó, như B15).

### 5g. Danh sách /approvals hiện phiên bản đã từ chối (người dùng 2026-11-25)

Yêu cầu: "Kỳ V1 đã từ chối tại sao không hiển thị ở màn /approvals". Hiện trạng: `ApprovalsListScreen` có một dòng cho mỗi kỳ (`getSettlementRuns`); khi kỳ bị từ chối rồi tính lại, cùng kỳ chuyển từ V1 sang V2 (`rejectRun` đặt `REJECTED`, tính lại tăng `runVersion`), nên V1 không còn là dòng riêng; lượt từ chối của V1 vẫn nằm trong nhật ký duyệt (`getSettlementApprovals`, có `runVersion`, `stepNo`, `comment`, `decidedAt`).

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q24 | `ApprovalsListScreen.tsx`, `SettlementRunServiceImpl.rejectRun`, `getSettlementApprovals` | Hiện V1 đã từ chối ở danh sách thế nào? (A) thêm dòng lịch sử cho mỗi phiên bản đã từ chối; (B) chỉ gắn thẻ vào dòng V2; (C) thêm công tắc "hiện phiên bản cũ". | A: dòng lịch sử cho mỗi phiên bản đã từ chối (người dùng chọn "Thêm dòng lịch sử cho mỗi phiên bản đã từ chối (Recommended)" 2026-11-25). |

B17: kỳ có phiên bản từ V2 trở lên có thêm một dòng "(lịch sử)" cho mỗi phiên bản trước có lượt từ chối: mã kỳ, tháng, phiên bản cũ, trạng thái "Bị từ chối", "Bị từ chối ở Cấp n" (lý do ở tooltip), ngày từ chối; tổng phân bổ in `-` vì danh sách không có số của bản cũ, không lấy số của bản mới. Bộ lọc áp cho mọi dòng. Dữ liệu từ nhật ký duyệt của các kỳ có phiên bản từ V2 trở lên; lỗi đọc thì không có dòng lịch sử.

B18 (người dùng hỏi 2026-11-25: "click vào bản V1 lại hiển thị bản V2, các tệp từ chối cũng không hiện"): chi tiết kỳ (`GET /settlement-runs/{id}`) chỉ có phiên bản hiện hành; chỉ danh sách sao kê (`?version=`) và so sánh phiên bản (`/comparisons`) nhận tham số phiên bản. Nên bấm dòng lịch sử V1 mở trang kỳ với `?version=1`: trang mở tab Duyệt và hiện khung "Bạn đang xem lịch sử phiên bản V1" với các quyết định của V1 (cấp, người, thời điểm, lý do hoặc ý kiến, tệp đính kèm xem trước và tải về), ghi rõ số liệu bên dưới là của phiên bản hiện hành. Xem đủ số liệu V1 (dòng phân bổ, tổng) cần API mới (tham số phiên bản cho chi tiết kỳ), chưa làm.

B19 (người dùng hỏi 2026-11-25 kèm ảnh: "bản V1 từ chối lại hiện cả nút approve"): trang mở từ dòng lịch sử V1 vẫn là dữ liệu V2 đang chờ duyệt, nên các nút "Từ chối kỳ", "Phê duyệt kỳ" và khung "Đang chờ quyết định của bạn" của V2 hiện ra. Một phiên bản đã đóng thì không ai quyết định trên đó: khi trang mở ở phiên bản cũ (`?version=n`, n nhỏ hơn phiên bản hiện hành) mọi nút duyệt và từ chối ẩn, khung quyết định đổi thành dòng báo đang xem lịch sử kèm liên kết "Mở phiên bản hiện hành". Quy tắc cấp duyệt và người lập vẫn do server kiểm theo phiên bản hiện hành (B15).

### 5h. Bỏ phần lịch sử phiên bản đã từ chối (người dùng 2026-11-25: "Bỏ phần hiển thị lịch sử quay lại như đầu tiên")

Q24 (dòng lịch sử V1 ở `/approvals`), B17, B18 (khung lịch sử khi mở `?version=`) và B19 (ẩn nút duyệt khi xem lịch sử) **bị hủy**. `/approvals` trở lại một dòng cho mỗi kỳ (phiên bản hiện hành); màn duyệt không có chế độ xem phiên bản cũ. Giữ nguyên các sửa khác: B15 (chỉ tính lượt duyệt của phiên bản hiện hành), B16 (phần văn bản đính kèm chỉ tệp phiên bản hiện hành), Q22 (bộ lọc), Q23 (tải tệp trong popup). Lịch sử các phiên bản vẫn xem ở tab Duyệt và tab Phiên bản.

### 5i. Bỏ phần "Văn bản phê duyệt / Tờ trình đính kèm" ở màn duyệt (người dùng 2026-11-25: "Bỏ phần này vì bản V2 mà hiển thị file upload của V1 thì dễ gây hiểu nhầm")

Phần `DecisionEvidenceUpload` ở màn duyệt bị **gỡ hẳn** (B16 được thay: không còn phần nào ở ngoài hiện tệp của quyết định). Tệp đính kèm quyết định chỉ còn hai chỗ: tải trong popup Phê duyệt và Từ chối (Q23), và xem ở tab Duyệt (mỗi lượt duyệt ghi rõ phiên bản và tệp của nó, nên không lẫn giữa V1 và V2).

Q14 (thêm mẫu mail khi sao kê được xác nhận) **bị hủy** theo người dùng (2026-11-25: "tôi bỏ phần thông báo này rồi... không làm nữa"): không có migration V52, `SETTLEMENT_STATEMENT_CONFIRMED` vẫn chỉ có thông báo trong ứng dụng (UNI-81 Q17), test T30 của UNI-81 giữ nguyên.

## 6. Đối chiếu spec

Skill: `unipass-review`. Rà soát tĩnh bước 3 và kết quả bước 4 (2026-11-25). Vòng rà soát 1 và 2 bị bỏ theo người dùng.

Kết luận: `KHỚP SPEC` ở mọi ca tự động (30 ca T Đạt, 0 Không đạt, 0 Lỗi chạy, 0 Chưa test). 9 ca màn hình (T21, T22, T32 đến T35, T38 đến T40) `Chờ người chạy`: người dùng xem và gửi `approve 4` thì mới chốt.

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1, B2, B7, Q6, Q7 (khung chung, bản thuần) | `MailLayout`, `MailHtml`, `layout.html`, ba mẫu cũ bọc khung | T1–T3, T13, U1–U4 | Khớp tĩnh | Đạt |
| B3, B4, Q4, Q11 (nút theo mã) | `NotificationDeepLink`, `NotificationMailTemplate`, `notificationLink.ts` | T4–T7, T19, T20, U5, U6 | Khớp tĩnh | Đạt |
| B5, B6, Q2 (`WEB_BASE_URL`) | `MailProperties`, `application.properties`, `.env.example`, `init-env.mjs`, `docker-compose.yml`, `backend-deploy.md` | T9, T11, U7 | Khớp tĩnh | Đạt |
| B8, B9, Q12, Q13 (bảng chi tiết kỳ, sao kê) | `NotificationMailDetails`, `SettlementNotifierImpl`, `OperatorStatementServiceImpl`, `NotificationMailTemplate` | T12, T23–T25, U10, U11 | Khớp tĩnh | Đạt |
| Q4 A (`operatorStatementId` trong payload sao kê mới) | `SettlementNotifierImpl.calculated` | T12 | Khớp tĩnh | Đạt |
| Q5 B (đăng nhập quay lại trang đích) | `nextPath.ts`, `ProtectedRoute`, `SessionGate`, `LoginForm` | T15–T18, T21, U8, U9 | Khớp tĩnh | Đạt (tự động); màn hình chờ người xem |
| Q15–Q19, B10–B14 (bản in PDF) | `reportLabels.ts`, `reportDocs.ts`, `runReportDocs.ts`, `loadStatementEvidence.ts`, `pdfReport.ts` | T27–T32, T36, U12, U13 | Khớp tĩnh; đã dựng PDF thử và xem ảnh | Đạt (tự động); in thử PDF thật chờ người xem |
| Q21 (tải tệp trong popup xác nhận, từ chối sao kê) | `StatementEvidencePicker`, `ConfirmStatementModal`, `DisputeStatementModal`, `StatementEvidenceSection` | T33–T35 | Khớp tĩnh | Đạt (tự động); màn hình chờ người xem |
| Q22 (bộ lọc `/approvals`) | `ApprovalFilterCard`, `ApprovalsListScreen` | T37, U14 | Khớp tĩnh | Đạt (tự động); màn hình chờ người xem |
| Q23, B15, B16, 5i (tệp người duyệt trong popup; chỉ tính lượt duyệt phiên bản hiện hành; bỏ phần tệp ngoài) | `DecisionEvidencePicker`, `ApproveRunModal`, `RejectRunModal`, `ApprovalDetailScreen` | T38–T40 | Khớp tĩnh | Đạt (tự động); màn hình chờ người xem |
| Hủy Q24, B17–B19 (5h) | Đã gỡ khỏi mã | — | Khớp tĩnh | Đạt (không còn mã) |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt tĩnh: tiền là số nguyên, định dạng `7.000đ` của UNI-81; không công thức tiền mới; cấu hình qua env, không mặc định; mỗi hàm Java một dòng chú thích nguồn; không `/api/v1` trong controller | |
| Logic | Đạt tĩnh và đạt khi chạy. Rủi ro đã nêu: (1) `npm run lint` toàn dự án hỏng sẵn do cấu hình ESLint, đã lint riêng các file đổi; (2) `check-design-tokens` còn 483 màu lệch có sẵn của dự án; (3) `WEB_BASE_URL` bắt buộc: môi trường đã deploy phải thêm biến trước khi chạy bản mới; (4) mail kỳ hiển thị số tiền gộp tới hộp thư cá nhân (người dùng đã đồng ý, Q10); (5) tên người duyệt, người xác nhận bản in là vai trò khi API không trả tên (API chưa có `decidedByName`) | Đạt. Lỗi thật tìm ra khi xem: chú thích trong khung thư bị điền (đã sửa, có ca); trạng thái "đã ký" tính qua mọi phiên bản (đã sửa) |
| Ca trong TEST.md | Chưa chạy | 30 Đạt, 9 Chờ người chạy |
| Unit test | Chưa chạy | Đạt: 257 bài máy chủ, 91 bài giao diện của nhiệm vụ |

Câu hỏi CRITICAL: không có câu nào chưa có đáp án (không đụng công thức tiền, không đổi quy tắc duyệt phía server). Q17 (dòng ghi nợ DR không cấn trừ) đã có đáp án.

Ghi chú: các yêu cầu thêm trong lúc xem giao diện (mục 5b–5i) đã vào SPECS và PLAN; 5h hủy phần lịch sử phiên bản.
