# Plan: UNI-98 — Template email chung

Spec: `.vibe/UNI-98/SPECS.md` (APPROVED, Q1–Q11 có Answer). Framework: Spring Boot (server) cho mail; Next.js (frontend) cho "đăng nhập xong quay lại trang đích" (Q5 B). Không có công thức tiền nào được thêm hay đổi: mail chỉ in lại số tiền có sẵn trong `Body` / biên lai (B8).

## 1. Thiết kế

Một khung, nhiều thân:

```
mail/layout.html  (khung: preheader ẩn, header UniPass, {{content}}, {{button}} + link dự phòng, footer)
  <- OtpMailTemplate        (thân mail/otp.html)
  <- TopUpReceiptTemplate   (thân mail/topup-receipt.html)
  <- RefundReceiptMailTemplate (thân mail/refund-receipt.html, nút "Xem hóa đơn hoàn tiền")
  <- NotificationMailTemplate (thân mail/notification.html, nút theo mã thông báo)
```

- `MailLayout.wrap(Page)`: điền khung, escape HTML mọi giá trị chữ, nút chỉ hiện khi `Action` khác null. Nút là bảng + thẻ `a` (không ảnh, không script), có dòng "Nếu nút không mở được, sao chép liên kết" dưới nút. Rộng tối đa 600 px, co theo màn hình điện thoại. Màu theo token design system đang dùng trong 3 mail hiện tại (`#006b45`, `#e8f7ef`, `#ccebd9`, `#f6f9f8`, `#e4ebe8`, `#233b3b`, `#718582`). Giữ chữ "UniPass" và dòng "Vé liên thông giao thông công cộng Hà Nội" (Q7).
- `NotificationDeepLink` (thuần, `service.calculator`): mã + payload → nhãn nút + đường dẫn, đúng bảng cuối mục 5 của SPECS (Q4, Q11). Một bản sao phía web đã có: `notificationLink.ts`; hai bên phải khớp (ca T20, U6).
- `MailProperties` (`unipass.mail.web-base-url` = `WEB_BASE_URL`, bắt buộc, không mặc định): gốc link của mọi nút. Bỏ chỗ mượn `corsAllowedOrigins.get(0)` (Q2 A). Gốc được bỏ dấu `/` ở cuối.
- Mọi mail gửi qua `MailHtml.buildMessage(...)` (multipart: text + HTML); ba lớp gửi mail bỏ đoạn dựng `MimeMessage` lặp lại, giữ nguyên chữ ký hàm công khai và constructor để test cũ vẫn dựng được.
- `EmailNotificationSender.send` (văn bản thuần) bị bỏ: `NotificationDispatchServiceImpl.sendOne` luôn gửi HTML qua `NotificationMailTemplate` (hoàn tiền giữ nhánh riêng, cũng qua khung). Tiêu đề thư: `[UniPass] <Title>` (Q8). Thân: dòng đầu là `Title`, `Body` giữ xuống dòng (`<br>`), không sửa chữ.
- Bảng chi tiết trong mail kỳ và sao kê (B9, Q12 A, Q13): `NotificationMailDetails` (thuần, `service.calculator`) gom các cặp nhãn-giá trị; `SettlementNotifierImpl` (6 chỗ phát) và `OperatorStatementServiceImpl` (2 chỗ phát: từ chối, xác nhận) ghi vào payload khóa `mailDetails` lúc phát thông báo. `NotificationMailTemplate` đọc khóa này, dựng bảng (escape, tối đa 20 dòng), thêm vào bản thuần. Thông báo cũ không có khóa thì không bảng. Không đổi bảng dữ liệu, không tính lại tiền.
- Payload thông báo sao kê mới: `SettlementNotifierImpl.calculated` thêm `operatorStatementId` (tìm theo `statementNo`), như `DISPUTED` và `CONFIRMED` đã có (Q4 A). Thông báo cũ không có id thì rơi về `/statements`.
- Frontend: người chưa đăng nhập mở link → `/login?next=<đường dẫn>`; đăng nhập xong (hành khách hoặc nhân viên qua OTP) về `next` nếu hợp lệ, không thì `destinationFor`. `next` chỉ nhận đường dẫn nội bộ (bắt đầu bằng một `/`, không `//`, không `\`, không `:` trước dấu `/` đầu, không `/login` và `/register`). Cần đổi mật khẩu thì vẫn vào `/change-password` trước (không dùng `next`). Không thêm chuỗi i18n, không màn hình mới.
- Không thêm thư viện (Q6 A), không migration, không endpoint mới (không đổi `docs/api/`).

## 2. Functions

| Hàm | Vào | Ra | Lỗi |
|---|---|---|---|
| `MailLayout.fromClasspath()` | — | Layout đã nạp | `IllegalStateException` nếu thiếu file (như `OtpMailTemplate`) |
| `MailLayout.wrap(Page)` | `Page(subject, preheader, contentHtml, Action action)`; `Action(label, url)` hoặc null | HTML đầy đủ | `IllegalArgumentException` nếu `url` không bắt đầu `http://` hay `https://` |
| `MailHtml.escape(String)` | chữ | chữ đã escape 5 ký tự | — |
| `MailHtml.buildMessage(JavaMailSender, from, to, subject, html, text)` | | `MimeMessage` multipart UTF-8 | `MailPreparationException` |
| `NotificationDeepLink.of(payloadJson)` | JSON payload (mã đọc từ trường `code` của payload, như web) | `Optional<Link(label, path)>`; chỉ nhận id đúng dạng UUID | — (payload hỏng = không id, không ném lỗi) |
| `NotificationMailTemplate.render(title, body, payloadJson, webBaseUrl)` | | `NotificationMail(subject, html, text)` | — |
| `MailProperties.webBaseUrl()` | env `WEB_BASE_URL` | gốc bỏ `/` cuối | khởi động lỗi nếu trống hoặc không phải `http(s)://` |
| `SettlementNotifierImpl.calculated` | | payload có thêm `operatorStatementId` | — |
| `nextPath.safeNextPath(raw)` (TS) | chuỗi hoặc null | đường dẫn nội bộ hoặc null | — |
| `nextPath.loginHrefFor(pathname, search)` (TS) | | `/login?next=...` hoặc `/login` | — |

## 3. Files to change

Server, mới:

| File | Ghi chú |
|---|---|
| `server/src/main/resources/mail/layout.html` | Khung chung |
| `server/src/main/resources/mail/notification.html` | Thân mail thông báo thường |
| `server/src/main/java/vn/unipass/security/MailLayout.java` | |
| `server/src/main/java/vn/unipass/security/MailHtml.java` | |
| `server/src/main/java/vn/unipass/security/NotificationMailTemplate.java` | |
| `server/src/main/java/vn/unipass/service/calculator/NotificationDeepLink.java` | |
| `server/src/main/java/vn/unipass/service/calculator/NotificationMailDetails.java` | Dòng chi tiết của mail kỳ và sao kê (B9) |
| `server/src/main/java/vn/unipass/config/MailProperties.java` | Đăng ký trong `AppConfig` |

Server, sửa:

| File | Sửa gì |
|---|---|
| `server/src/main/resources/mail/otp.html`, `topup-receipt.html`, `refund-receipt.html` | Chỉ còn phần thân; khung chuyển sang `layout.html` |
| `server/src/main/java/vn/unipass/security/OtpMailTemplate.java`, `TopUpReceiptTemplate.java`, `RefundReceiptMailTemplate.java` | Bọc thân bằng `MailLayout`. Chữ, giá trị, `render` giữ nguyên |
| `server/src/main/java/vn/unipass/security/MailOtpSender.java`, `TopUpReceiptMailer.java` | Dùng `MailHtml.buildMessage` |
| `server/src/main/java/vn/unipass/service/impl/EmailNotificationSender.java` | Dùng `MailHtml.buildMessage`; bỏ `send` văn bản thuần |
| `server/src/main/java/vn/unipass/service/impl/NotificationDispatchServiceImpl.java` | `sendOne` luôn HTML; link từ `MailProperties`, bỏ `corsAllowedOrigins` |
| `server/src/main/java/vn/unipass/service/impl/SettlementNotifierImpl.java` | Payload sao kê mới có `operatorStatementId`; mọi payload kỳ và sao kê có `mailDetails` (B9) |
| `server/src/main/java/vn/unipass/service/impl/OperatorStatementServiceImpl.java` | Payload từ chối và xác nhận sao kê có `mailDetails` (B9) |
| `server/src/main/resources/mail/notification.html` | Thêm chỗ cho bảng chi tiết |
| `server/src/main/java/vn/unipass/config/AppConfig.java` | `MailProperties.class` |
| `server/src/main/resources/application.properties` | `unipass.mail.web-base-url=${WEB_BASE_URL}` |
| `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml` | Biến `WEB_BASE_URL` (mẫu `http://localhost:3000`) |
| `docs/deploy/backend-deploy.md` | Thêm `WEB_BASE_URL` vào bảng biến, ghi chú phải đặt trước khi chạy bản mới |

Frontend:

| File | Sửa gì |
|---|---|
| `frontend/src/features/auth/lib/nextPath.ts` (mới) | `safeNextPath`, `loginHrefFor` |
| `frontend/src/components/layout/ProtectedRoute.tsx` | Chưa đăng nhập → `loginHrefFor(pathname, search)` |
| `frontend/src/features/auth/components/LoginForm.tsx` | `enter` dùng `next` an toàn khi không cần đổi mật khẩu |
| `frontend/src/features/auth/components/SessionGate.tsx` | Người đã đăng nhập đang ở `/login?next=…` cũng về `next` (nếu không sẽ tranh chuyển hướng với `LoginForm`) |
| `frontend/src/features/auth/lib/nextPath.ts` | thêm `nextFromLocation()` |
| `frontend/src/features/notifications/lib/notificationLink.ts` | `SETTLEMENT_STATEMENT_READY` mở chi tiết khi có `operatorStatementId` |

In báo cáo PDF (mục 5b của SPECS, Q15–Q19; chỉ `frontend/`, không đổi API):

| File | Sửa gì |
|---|---|
| `frontend/src/features/clearing/lib/reportLabels.ts` (mới) | Nhãn tiếng Việt của trạng thái kỳ, trạng thái sao kê, quyết định, cấp duyệt; danh sách tệp bằng chứng |
| `frontend/src/features/clearing/lib/reportDocs.ts` | Thẻ số liệu, lưới thông tin, tiêu đề mục, dòng tổng (ghi có) và dòng ghi nợ riêng, khối ký có cột cấp duyệt, chân trang có mã tài liệu và số trang; sao kê in hạn, người, ghi chú, bằng chứng; bỏ thay "Thực nhận" bằng doanh thu gốc |
| `frontend/src/features/clearing/lib/runReportDocs.ts` | Báo cáo kỳ: người lập, tiền mặt, ghi chú, mã băm, bảng sao kê có tiền mặt, hạn và dòng tổng, bảng lượt duyệt đủ cột; danh sách kỳ in khoảng ngày; phân rã chi tiết dùng cùng khung |
| `frontend/src/features/clearing/lib/loadStatementEvidence.ts` (mới) | Đọc tệp bằng chứng của từng sao kê của kỳ lúc bấm in (B14) |
| `frontend/src/features/clearing/components/RunDetailView.tsx`, `frontend/src/features/approvals/components/ApprovalDetailScreen.tsx`, `frontend/src/features/statements/components/StatementDetailScreen.tsx` | Nút in truyền tệp bằng chứng vào bản in (B14) |
| `frontend/src/features/clearing/lib/pdfReport.ts` | Đọc thêm hai token màu (`--color-primary-soft`, `--color-surface-muted`) |
| `frontend/src/types/pdfmake.d.ts` | Thêm hai thuộc tính kiểu (`lineHeight`, `noWrap`) |
| `frontend/tests/unit/clearing/reportDocs.test.ts` (sửa, Q9) và `frontend/tests/unit/clearing/reportLabels.test.ts` (mới) | T27–T31, U12–U13 |

Các màn gọi hàm in giữ nguyên (`PrintReportButton`, `StatementDetailScreen`, `RunDetailView`, `ApprovalDetailScreen`, `SettlementScreen`, `SettlementBreakdownTreeTable`): chữ ký hàm công khai không đổi.

Tải tệp bằng chứng trong popup (mục 5c, Q21; chỉ `frontend/`):

| File | Sửa gì |
|---|---|
| `frontend/src/features/statements/components/StatementEvidencePicker.tsx` (mới) | Chỗ chọn nhiều tệp, tiến độ, xem trước, xóa; dùng chung cho hai popup |
| `frontend/src/features/statements/components/ConfirmStatementModal.tsx` | Thêm chỗ tải tệp (tùy chọn) và giữ nút tắt khi đang tải |
| `frontend/src/features/statements/components/DisputeStatementModal.tsx` | Dùng chung chỗ tải tệp (bắt buộc); hành vi giữ nguyên |
| `frontend/src/features/statements/components/StatementEvidenceSection.tsx` | Chỉ xem, xem trước, tải về; bỏ tải lên và xóa |
| `frontend/src/features/statements/components/StatementDetailScreen.tsx` | Truyền tệp và hàm làm mới cho popup xác nhận; bỏ `onFilesChanged` của phần ngoài |

Bộ lọc màn Phê duyệt kỳ (mục 5d, Q22; chỉ `frontend/`):

| File | Sửa gì |
|---|---|
| `frontend/src/features/approvals/components/ApprovalFilterCard.tsx` (mới) | Thẻ bộ lọc: năm, tháng, trạng thái và cấp duyệt, phiên bản, loại kỳ, tranh chấp, tìm kiếm; nút Tải lại và Đặt lại |
| `frontend/src/features/approvals/components/ApprovalsListScreen.tsx` | Dùng thẻ bộ lọc; lọc phía trình duyệt theo từng trường đã chọn |

Tệp của người duyệt trong popup (mục 5f, Q23; chỉ `frontend/`):

| File | Sửa gì |
|---|---|
| `frontend/src/features/approvals/components/DecisionEvidencePicker.tsx` (mới) | Chỗ tải nhiều tệp của người duyệt (tiến độ, xem trước, xóa), dùng chung cho hai popup |
| `frontend/src/features/approvals/components/ApproveRunModal.tsx` | Thêm chỗ tải tệp (tùy chọn) |
| `frontend/src/features/approvals/components/RejectRunModal.tsx` | Dùng chung chỗ tải tệp (bắt buộc), hành vi giữ nguyên |
| `frontend/src/features/approvals/components/DecisionEvidenceUpload.tsx` (xóa, mục 5i) | Gỡ phần "Văn bản phê duyệt / Tờ trình đính kèm" ở màn duyệt |
| `frontend/src/features/approvals/components/ApprovalDetailScreen.tsx` | Truyền tệp lọc theo phiên bản và phiên bản; làm mới lượt duyệt sau khi tải tệp ở popup duyệt |

Đã hủy (mục 5h): `PastVersionNotice.tsx`, dòng lịch sử ở `ApprovalsListScreen.tsx` và chế độ lịch sử ở `ApprovalDetailScreen.tsx`.

Đã hủy (người dùng 2026-11-25): mẫu mail cho SETTLEMENT_STATEMENT_CONFIRMED (Q14, V52). Test `NotificationSettlementScenarioTest` chỉ thêm T12 và T23 (phía dữ liệu của payload).

Màn hình bị ảnh hưởng (bước 3a): chỉ hành vi của `/login` và của mọi trang `(dashboard)` khi chưa đăng nhập; không đổi bố cục.

## 4. Tests (bước 4 mới tạo, bước 2 chưa tạo)

Server (JUnit 5, không boot Spring, trừ chỗ ghi rõ):

| File | Kind |
|---|---|
| `server/src/test/java/vn/unipass/security/MailLayoutTest.java` (mới) | U1–U4 |
| `server/src/test/java/vn/unipass/security/NotificationMailTemplateTest.java` (mới) | U5, T4–T8, T10, T13 |
| `server/src/test/java/vn/unipass/notification/NotificationDeepLinkTest.java` (mới) | U6 |
| `server/src/test/java/vn/unipass/config/MailPropertiesTest.java` (mới) | U7, T9, T11 |
| `server/src/test/java/vn/unipass/security/OtpMailTemplateTest.java`, `TopUpReceiptTemplateTest.java`, `RefundReceiptMailTemplateTest.java`, `MailOtpSenderTest.java`, `TopUpReceiptMailerTest.java` (sửa phần HTML, giữ giá trị kỳ vọng, Q9) | T1–T3 |
| `server/src/test/java/vn/unipass/notification/NotificationUnitTest.java` (sửa) | T12, T14 |

Frontend (Vitest, thư mục `frontend/tests/`, theo `vitest.config.ts`): `frontend/tests/auth/nextPath.test.ts`, `frontend/tests/notifications/notificationLink.test.ts` (mới); T15–T19 chạy ở mức hàm/hook, T21 là kiểm tra người nhìn màn hình.

Mail nhìn bằng mắt: gửi từng loại vào Mailpit (`http://127.0.0.1:8025`), người dùng xem T22.

Lệnh chạy:

- Server: `bash scripts/unipass.sh test MailLayoutTest,NotificationMailTemplateTest,NotificationDeepLinkTest,MailPropertiesTest,OtpMailTemplateTest,TopUpReceiptTemplateTest,RefundReceiptMailTemplateTest,MailOtpSenderTest,TopUpReceiptMailerTest,NotificationUnitTest` (Windows: `.\scripts\unipass-test.ps1 -TestClasses "..."`).
- Frontend (PowerShell, đường dẫn `D:` viết hoa): `cd frontend; npx vitest run tests/auth/nextPath.test.ts tests/notifications/notificationLink.test.ts`.
- Cần `WEB_BASE_URL` trong `.env` (chạy `node scripts/init-env.mjs` bổ sung).

## 5. Figures

Task chỉ in lại số tiền có sẵn, không tính. Ca T8 cite 8.595đ (Metro 2A ga 1 → ga 2, `CLAUDE.md` bảng số bắt buộc) như một `Body` có sẵn, kiểm tra mail không đổi con số.

## 6. Docs sau bước 4

`docs/overview/chuong-1-co-so/kien/uni-98-mau-email-chung.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-98-mau-email-chung.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-98-mau-email-chung.md`; cập nhật `docs/overview/00-muc-luc.md`; mục `docs/deploy/backend-deploy.md` ở trên. `docs/api/` không đổi (không có endpoint mới hay đổi; chạy `unipass.sh docs` chỉ để kiểm tra).

## 7. Thay đổi cấu hình triển khai (báo team)

Biến môi trường mới `WEB_BASE_URL`, bắt buộc. Môi trường đã deploy (Tuấn Anh giữ Docker Compose) phải thêm biến trước khi chạy bản mới, nếu không server không khởi động. Không đổi bảng hay cột.
