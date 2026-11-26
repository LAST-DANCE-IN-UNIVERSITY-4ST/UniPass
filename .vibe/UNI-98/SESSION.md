# UNI-98 — SESSION

- Jira: UNI-98
- Title: Template email chung (HTML chuẩn, đẹp, chuyên nghiệp) cho mọi email hệ thống; email kỳ / sao kê có nút hành động dẫn tới trang web
- Session: 2026-11-25
- Status: awaiting-4
- Updated: 2026-11-25

## Task

Người dùng (Kiên) yêu cầu: hiện email gửi về chưa có một template chung, nên không đồng nhất, không đẹp, không chuẩn. Làm một template cho mọi email; email phải chuẩn, đẹp, chuyên nghiệp. Email duyệt kỳ, liên quan kỳ hoặc sao kê có nút hành động / thực hiện ngay.

Người dùng đã trả lời (2026-11-25): mã Jira là UNI-98; nút hành động là link tới trang web, và "khi deploy thì nó vẫn link tới được web" (base URL web phải cấu hình được theo môi trường).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-25 | 0 | opened | Gate file `.cursor/agent-gate.json` chuyển từ UNI-91 sang UNI-98, mode auto. Nhánh `develop`, working tree sạch |
| 2026-11-25 | 1 | analyze | Đọc 3 sender, 3 template, `NotificationDispatchServiceImpl`, enum 22 mã thông báo, route frontend, env |
| 2026-11-25 | 1 | awaiting-1 | Chờ Answer và `approve 1` |
| 2026-11-25 | 1 | answers | Q1–Q10 điền theo lời người dùng "duyệt các đề xuất" (nhận mọi khuyến nghị). Chờ cụm từ `approve 1` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Chỗ gửi mail hiện có | `server/src/main/java/vn/unipass/security/MailOtpSender.java`, `TopUpReceiptMailer.java`, `service/impl/EmailNotificationSender.java` | 3 chỗ gọi `JavaMailSender`; 3 file HTML `mail/otp.html`, `topup-receipt.html`, `refund-receipt.html` lặp lại khung ngoài (header xanh, footer) bằng tay |
| Mail thông báo thường | `NotificationDispatchServiceImpl.sendOne` | Mọi mã thông báo trừ hoàn tiền gửi bằng `EmailNotificationSender.send` = văn bản thuần, không HTML, không nút |
| Link tới web hiện nay | `NotificationDispatchServiceImpl.sendRefundMail` | Lấy `corsAllowedOrigins.get(0)` làm gốc web. Đây là mượn cấu hình CORS, không phải cấu hình link |
| Route web cho kỳ và sao kê | `frontend/src/app/(dashboard)/` | `/approvals`, `/approvals/{runId}`, `/settlement/{runId}`, `/statements`, `/statements/{statementId}`, `/receipts/{id}`, `/notifications`, `/wallet`, `/tickets` |
| Payload thông báo kỳ | `SettlementNotifierImpl.payloadOf` | Chỉ có `settlementRunId` và `code`. Thông báo `SETTLEMENT_STATEMENT_READY` không mang `statementId` |
| Đăng nhập quay lại trang cũ | grep `next=`, `redirect=`, `returnTo` trong `frontend/src` | Không có. Mở link khi chưa đăng nhập sẽ vào `/login`, sau đó không quay lại trang đích |
| Thư viện template | `docs/agent/orchestrator.md` bảng đã duyệt | Chỉ có `spring-boot-starter-mail`. Thymeleaf, MJML chưa được duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| `spring-boot-starter-mail` | library | https://docs.spring.io/spring-boot/reference/io/email.html | no (đã duyệt 2026-10-17) | dùng tiếp |
| Thymeleaf, MJML | library | — | yes (SPECS Q6) | chờ trả lời |
| 2026-11-25 | 1→2 | approve 1 | Người dùng gửi `approve 1`. Gate: step 2, approvedThrough 1. auto-advance: covered by approve 1 |
| 2026-11-25 | 2 | Q11 | Trang đích khớp bảng của web (người dùng chọn). SPECS cập nhật bảng nút |
| 2026-11-25 | 2 | plan | PLAN.md và TEST.md viết xong (22 ca T, 9 ca U) |
| 2026-11-25 | 2→3 | auto-advance | covered by approve 1 |
| 2026-11-25 | 3 | implement | Server: MailLayout, MailHtml, NotificationMailTemplate, NotificationDeepLink, MailProperties, 3 template cũ bọc khung, 3 sender dùng MailHtml, dispatch luôn HTML, payload sao kê có operatorStatementId, WEB_BASE_URL (env, init-env, compose, deploy doc). Frontend: nextPath.ts, ProtectedRoute, SessionGate, LoginForm, notificationLink. `mvnw compile` sạch; `tsc --noEmit` không lỗi trong src (còn lỗi cũ ở `.next/types/validator.ts` về route /recommendations đã bị xóa, không thuộc task) |
| 2026-11-25 | 3a | ui-review | `"ui": "pending"`; chờ `approve ui` |
| 2026-11-25 | 3 | fix | Docker build lỗi biên dịch test: NotificationUnitTest còn gọi EmailNotificationSender.send (đã bỏ) và dựng dispatch bằng AuthProperties. Sửa 4 chỗ dựng và 3 stub sang sendHtml + MailProperties, giữ giá trị kỳ vọng (Q9). `./mvnw -B -q -DskipTests package` (đúng lệnh Dockerfile) chạy sạch. Bài học: kiểm tra biên dịch bằng lệnh Dockerfile, không chỉ `compile` |
| 2026-11-25 | 3a | fix | Người dùng gửi ảnh mail PENDING_APPROVAL: nội dung và nút bị nhân đôi ngoài khung. Nguyên nhân: chú thích trong layout.html chứa tên chỗ trống (content, button) nên MailLayout điền cả vào chú thích. Đã sửa chú thích; thêm vào ca U1 kiểm tra mỗi chỗ trống đúng một lần |
| 2026-11-25 | 3 | scope+ | Người dùng hỏi mail kỳ/sao kê có thể gửi số tiền và chi tiết: thêm B9, Q12 (chụp lúc phát thông báo), Q13 (đủ các số chính). Code: NotificationMailDetails, 8 chỗ phát ghi mailDetails vào payload, NotificationMailTemplate dựng bảng. Package sạch (đúng lệnh Dockerfile). TEST thêm T23–T25, U10–U11 |
| 2026-11-25 | 1 | scope++ | Người dùng yêu cầu sửa bản in PDF sao kê, kỳ, duyệt (chọn: làm tiếp trong UNI-98). Phân tích mã in, ghi SPECS 5b: 9 khoảng trống G1–G9, Q15–Q19. Chờ trả lời trước khi sửa mã in. Gate vẫn: step 3, ui pending |
| 2026-11-25 | 1 | answers | Q15–Q19 (bản in PDF) trả lời đủ: đồng nhất 5 bản in; thêm toàn bộ thông tin; DR dòng riêng không cấn trừ; chữ ký cấp 1, cấp 2; danh sách kỳ in khoảng ngày |
| 2026-11-25 | 3 | implement-pdf | In PDF: reportLabels.ts mới; reportDocs.ts, runReportDocs.ts viết lại (thẻ số liệu, lưới thông tin, dòng tổng, DR riêng, khối ký cấp 1-2, chân trang có mã, nhãn tiếng Việt, bỏ gán Thực nhận bằng doanh thu gốc); pdfReport.ts thêm 2 token. `tsc --noEmit` sạch. Đã dựng PDF thử bằng pdfmake trong node và xem ảnh (PyMuPDF): sao kê, kỳ, danh sách. Sửa 4 lỗi bố cục thấy được: phụ đề lặp V1, tiêu đề mục mồ côi cuối trang, chữ ký lệch hàng, cột Phiên bản bị xuống dòng. ui: pending (thêm 5 bản in vào danh sách xem) |
| 2026-11-25 | 3 | fix-pdf | Người dùng báo bản in không có tên người duyệt. Tôi định thêm tên vào API (Java), người dùng chỉ ra tab phê duyệt đã hiển thị được bằng formatStaffDisplayName (API không trả tên, tab dùng vai trò và đơn vị của cấp). Hoàn tác toàn bộ phần Java (git checkout các file DTO, mapper, SettlementRunServiceImpl; xóa StaffNameResolver; gỡ 2 dòng ở OperatorStatementServiceImpl). Bản in dùng đúng cách của tab: approverDisplay, makerDisplay, confirmerDisplay trong reportLabels.ts. Không đổi API |
| 2026-11-25 | 3 | scope+ | Người dùng yêu cầu: chỗ xác nhận sao kê của các bộ phận có cho gửi tài liệu nhưng popup không có chỗ upload, upload ở ngoài là sai, chuyển vào popup. Q21 (SPECS 5c). Làm: StatementEvidencePicker mới (tải nhiều tệp, tiến độ, xem, xóa) dùng trong popup Xác nhận (tùy chọn) và popup Từ chối (bắt buộc, thay khối cũ trong DisputeStatementModal); StatementEvidenceSection chỉ còn xem và tải về. `tsc --noEmit` sạch |
| 2026-11-25 | 3 | fix-pdf | Ảnh người dùng: sao kê có tệp bằng chứng nhưng bản in ghi "-". Nguyên nhân: evidenceFiles nằm cạnh statement trong chi tiết sao kê, và chi tiết kỳ không trả tệp. Sửa: bản in sao kê nhận evidenceFiles; bản in kỳ đọc chi tiết từng sao kê lúc bấm in (loadStatementEvidence). tsc sạch. B14, T36
| 2026-11-25 | 3 | scope+ | Người dùng yêu cầu bổ sung bộ lọc cho role duyệt cấp 1, cấp 2 (ảnh danh sách kỳ). Hỏi: chọn năm/tháng, phiên bản, loại kỳ, tranh chấp; không thêm khoảng ngày hay tiền (Q22, SPECS 5d). Làm ApprovalFilterCard mới, ApprovalsListScreen dùng nó, lọc phía trình duyệt. tsc sạch. T37, U14
| 2026-11-25 | 3 | fix | Người dùng báo: kỳ V1 bị từ chối, V2 trình lại, người duyệt vẫn bị báo đã ký cấp 1. Nguyên nhân: ApprovalDetailScreen tìm lượt duyệt của người dùng trong mọi phiên bản. Server đã kiểm theo phiên bản. Sửa: chỉ tính lượt duyệt của phiên bản hiện hành (cả cấp 1 và cấp 2). tsc sạch. B15, T38
| 2026-11-25 | 3 | scope+fix | Người dùng: popup duyệt cấp 1, cấp 2 phải gửi được tài liệu; tệp V1 hiện ở V2; V1 đã từ chối không hiện ở /approvals. Q23, B16: DecisionEvidencePicker mới dùng ở popup Phê duyệt (tùy chọn) và Từ chối (bắt buộc); DecisionEvidenceUpload chỉ xem và chỉ tệp phiên bản hiện hành. tsc sạch. Câu hỏi còn mở: cách hiện V1 đã từ chối ở danh sách /approvals
| 2026-11-25 | 3 | scope+ | Q24 A: danh sách /approvals thêm dòng lịch sử cho phiên bản đã từ chối (đọc nhật ký duyệt của kỳ từ V2 trở lên). Cũng đã xong: popup Phê duyệt có chỗ tải tệp (Q23), phần ngoài chỉ xem và chỉ phiên bản hiện hành (B16). tsc sạch. T39-T41
| 2026-11-25 | 3 | fix | Người dùng hỏi: bấm V1 lịch sử lại hiện V2, tệp từ chối không hiện. Nguyên nhân: chi tiết kỳ chỉ có phiên bản hiện hành, dòng V1 trỏ tới cùng trang. Làm: dòng lịch sử mở ?version=n, trang mở tab Duyệt và hiện PastVersionNotice (quyết định, lý do, tệp) với ghi chú số liệu là của phiên bản hiện hành. Xem đủ số liệu V1 cần API mới, chưa làm. tsc sạch. B18, T42
| 2026-11-25 | 3 | fix | Ảnh người dùng: trang lịch sử V1 vẫn hiện nút duyệt, từ chối của V2. Sửa: viewingHistory ẩn mọi nút duyệt và khung quyết định, thay bằng dòng báo và liên kết Mở phiên bản hiện hành. tsc sạch. B19, T43
| 2026-11-25 | 3 | fix-ui | Ảnh người dùng: popup Chi tiết quyết định phê duyệt (tab Duyệt) bị vỡ, tệp dài đẩy bảng tràn khỏi khung. Sửa: bảng Descriptions table-fixed, ô nội dung min-w-0 và xuống dòng, rộng popup min(650px, 94vw). tsc sạch
| 2026-11-25 | 3 | fix | Ảnh người dùng: bấm dòng V2 lại ra màn lịch sử V1, mất nút duyệt. Nguyên nhân (suy ra từ code, chưa tái hiện được trong trình duyệt): pastVersion giữ trong state, chỉ đọc lúc mount; màn được giữ sống giữa các lần vào nên V2 còn mang giá trị V1. Sửa: đọc ?version từ useSearchParams mỗi lần render, activeTab theo đó. tsc sạch. T44
| 2026-11-25 | 3 | fix-ui | Người dùng báo popup Chi tiết quyết định phê duyệt vẫn lệch layout (bản table-fixed chưa đủ). Thay Descriptions bằng lưới tự dựng DetailRow (nhãn 150px, giá trị minmax(0,1fr), một cột trên điện thoại). tsc sạch
| 2026-11-25 | 3 | revert | Người dùng yêu cầu bỏ phần hiển thị lịch sử quay lại như đầu tiên. Hủy Q24, B17–B19: bỏ dòng lịch sử ở /approvals, bỏ PastVersionNotice và chế độ xem phiên bản cũ ở màn duyệt, bỏ T41–T44. Giữ: B15, B16, Q22, Q23. tsc sạch
| 2026-11-25 | 3 | fix | Ảnh người dùng: phần Văn bản phê duyệt / Tờ trình đính kèm ở V2 dễ gây hiểu nhầm. Gỡ hẳn DecisionEvidenceUpload và chỗ dùng nó. Tệp quyết định còn: tải ở popup, xem ở tab Duyệt. tsc sạch. SPECS 5i
| 2026-11-25 | 3a | approve ui | Người dùng gửi `approve ui` sau khi xem các màn (kèm nhiều yêu cầu sửa trong lúc xem: bản in PDF, popup tải tệp, bộ lọc, V2). `"ui": "approved"`. Tiếp: lint, check-i18n, check-design-tokens, rà soát tĩnh
| 2026-11-25 | 3 | checks | Sau approve ui: `npm run lint` toàn dự án hỏng sẵn (cấu hình ESLint: rule react-hooks/set-state-in-effect không thấy plugin, không do task này); đã lint các file đổi bằng bản cấu hình tạm bỏ dòng đó (đã xóa): chỉ còn cảnh báo set-state-in-effect cùng kiểu mã cũ (mức warn trong cấu hình thật). Sửa import thừa. check-i18n OK (2487 khóa × 2). check-design-tokens: 483 màu lệch toàn dự án có sẵn; hai file mới (picker) đã đổi sang token danger. tsc sạch
| 2026-11-25 | 3 | review | unipass-review tĩnh: SPECS mục 6 điền, kết luận CHƯA CHẠY TEST, không có câu CRITICAL chưa trả lời |
| 2026-11-25 | 3→4 | auto-advance | covered by approve 1. Gate: step 4, approvedThrough 3 |
| 2026-11-25 | 4 | cancel | Người dùng nói đã tự bỏ phần mail khi sao kê được xác nhận (V52, sửa T30) và không làm nữa. Lúc nãy tôi phát hiện V52 và sửa T30 đã biến mất khỏi cây làm việc và khôi phục nhầm; đã gỡ lại: xóa V52 (cả bản trong target/classes), trả T30 về như UNI-81, hủy Q14, T26 khỏi SPECS, PLAN, TEST. Giữ T12, T23 (payload sao kê, mailDetails)
| 2026-11-25 | 4 | fix-test | Lần chạy đầu: 116 bài, 1 hỏng (U11: tôi tính sai số dòng, bảng tối đa 20 dòng dùng được thì dòng markup + Dòng 1..19; mã đúng, sửa kỳ vọng của test theo TEST.md U11, không đổi mã) |
| 2026-11-25 | 4 | skip | Người dùng: bỏ qua review-1 và review-2. Không gọi auto-review (REVIEW.md) và auto-review-round2 (REVIEW-2.md); không có điểm round 2. Tài liệu overview tự viết, rà soát cuối bằng unipass-review của UniBot |
| 2026-11-25 | 4 | tests | Server: 257 bài Đạt (mail mới và cũ, 9 lớp scenario). Frontend: 91 bài của nhiệm vụ Đạt; toàn bộ Vitest 660 bài có 31 hỏng có sẵn ở tệp không liên quan (ghi trong TEST.md). test-report.mjs chạy trên surefire-uni98 đã lọc (mã T trùng giữa các nhiệm vụ). TEST.md: 30 Đạt, 9 Chờ người chạy |
| 2026-11-25 | 4 | api-docs | `scripts/unipass.sh docs` không chạy được trên Git Bash (thiếu setsid). Không đổi controller, DTO hay endpoint nên docs/api không đổi (git diff rỗng). Người dùng chạy `bash scripts/unipass.sh docs` trên WSL nếu muốn xác nhận check=ok |
| 2026-11-25 | 4 | docs | docs/overview: 3 trang uni-98-mau-email-chung.md, 00-muc-luc.md cập nhật |
| 2026-11-25 | 4 | awaiting-4 | Báo cáo bước 4 gửi người dùng; chờ `approve 4`. Gate: awaitingApproval true |
| 2026-11-25 | 4→5 | approve 4 | Người dùng gửi `approve 4`. Gate: step 5, approvedThrough 4 |
| 2026-11-25 | 5 | deliver | DELIVERY.md viết; đã git add 76 file của task và cả .vibe/UNI-98; không stage .env, agent-gate.json, test-results, .claude/settings.json. Chờ người dùng commit rồi `approve 5` |
