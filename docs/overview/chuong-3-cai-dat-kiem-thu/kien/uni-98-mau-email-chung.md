Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (mail gắn vào cả ba module)
Người phụ trách: Kiên
Mã Jira: UNI-98
Nguồn tham chiếu: bảng ca kiểm thử và kết quả chạy (`.vibe/UNI-98/TEST.md`); đặc tả (`.vibe/UNI-98/SPECS.md`); kế hoạch (`.vibe/UNI-98/PLAN.md`); nhật ký làm việc (`.vibe/UNI-98/SESSION.md`)

> Lưu ý cho người dán: các ca tự động đều đạt (257 bài phía máy chủ, 91 bài giao diện của nhiệm vụ). Trạng thái dán vẫn là "Chưa khớp spec" vì chín ca màn hình (T21, T22, T32 đến T35, T38 đến T40) chờ người chạy xem, và vòng rà soát 1 và 2 được người dùng yêu cầu bỏ qua. Chỉ đổi sang "Sẵn sàng dán" sau khi người dùng xem xong các ca màn hình và gửi `approve 4`.

# Chương 3 — Cài đặt và thử nghiệm: mẫu email chung

## 3.1. Cách triển khai

Khung thư. Một tệp khung chung chứa phần đầu thương hiệu, vùng nội dung, nút và phần chân thư. Lớp điền khung thay các chỗ trống trong một lượt duyệt, nên một giá trị có chứa tên chỗ trống không bị điền lần hai, và mọi chữ đều được thoát ký tự HTML [1]. Một lỗi thật đã gặp khi xem thư: chú thích ở đầu tệp khung nhắc tên hai chỗ trống nên nội dung bị điền thêm vào chú thích; đã sửa và có ca kiểm tra mỗi chỗ trống đúng một lần ngoài chú thích [1].

Các mẫu thư. Thư mã OTP, biên lai nạp tiền và hóa đơn hoàn tiền chỉ còn phần thân và dùng khung chung, lời văn và giá trị giữ nguyên. Thông báo thường gửi dạng HTML trong khung, tiêu đề `[UniPass] <Tiêu đề>`, thân là chính `Title` và `Body` đã lưu [1].

Nút hành động. Một bảng thuần ánh xạ mã sự kiện trong payload sang nhãn nút và trang; bảng trùng với bảng của chuông thông báo trên web. Địa chỉ web đọc từ biến `WEB_BASE_URL`, bắt buộc, không có giá trị mặc định; trống hoặc không phải địa chỉ http, https thì máy chủ không khởi động [1].

Bảng chi tiết kỳ và sao kê. Lúc phát thông báo, tám chỗ phát ghi các dòng nhãn và giá trị vào payload; thư dựng bảng từ đó, tối đa 20 dòng, thoát ký tự. Thông báo cũ không có khóa này vẫn gửi như trước [1].

Quay lại trang đích. Người chưa đăng nhập mở một trang nội bộ được chuyển tới `/login?next=<trang>` và về trang đó sau đăng nhập; chỉ đường dẫn nội bộ an toàn được nhận [1].

Bản in PDF, popup tải tệp, bộ lọc. Bản in sao kê, kỳ và duyệt kỳ in nhãn tiếng Việt thay mã thô, thẻ số liệu, dòng tổng (ghi có) và dòng ghi nợ riêng, khối ký có cột cấp 1 và cấp 2, tệp bằng chứng đọc từ chi tiết từng sao kê. Tải tệp nằm trong cửa sổ xác nhận, từ chối sao kê và cửa sổ phê duyệt, từ chối kỳ; phần ngoài chỉ xem. Màn phê duyệt có thẻ bộ lọc năm, tháng, trạng thái, phiên bản, loại kỳ, tranh chấp [1].

Cấu hình. Biến `WEB_BASE_URL` thêm vào file mẫu cấu hình, danh sách khóa của `scripts/init-env.mjs`, `docker-compose.yml` và tài liệu triển khai [1]. Không có migration và không đổi API.

## 3.2. Giao diện và giao tiếp

Mail: khung xanh có chữ UniPass, tiêu đề, bảng chi tiết (thư kỳ và sao kê), nút và dòng "Nếu nút không mở được, sao chép liên kết", phần chân thư; rộng tối đa 600 px, co theo màn hình điện thoại [1]. Dòng kiểm tra hình thức nằm ở ca T22 (xem trong Mailpit).

Web: màn đăng nhập giữ bố cục, đổi hướng chuyển trang sau đăng nhập; năm bản in PDF; hai popup xác nhận và phê duyệt có chỗ tải tệp; thẻ bộ lọc ở `/approvals` [1]. Các thay đổi này không thêm lời gọi API: bản in kỳ đọc chi tiết từng sao kê bằng lời gọi sẵn có [1].

## 3.3. Kiểm thử

Các ca được sinh từ đặc tả. Phía máy chủ chạy JUnit 5 và các kịch bản dùng PostgreSQL 16 trong Docker Compose; phía giao diện chạy Vitest [2]. Kết quả ghi bằng `scripts/test-report.mjs` trên thư mục kết quả đã lọc riêng cho UNI-98, vì mã T của các nhiệm vụ khác trùng số (xem ghi chú chạy trong `.vibe/UNI-98/TEST.md`) [2].

Tổng kết: 257 bài phía máy chủ (gồm các lớp mail mới, các lớp mail cũ, và chín lớp kịch bản liên quan thông báo, sao kê, duyệt, OTP), không lỗi, không hỏng; 91 bài giao diện của nhiệm vụ, không lỗi [2]. Lần chạy đầu có một bài hỏng do tôi tính sai số dòng tối đa của bảng chi tiết trong bài kiểm thử; mã đúng, kỳ vọng sửa theo bảng ca [2].

Bảng 3.1. Nhóm ca kiểm thử và kết quả

| Nhóm | Ca | Kết quả |
|---|---|---|
| Khung và ba mẫu cũ trong khung chung | T1, T2, T3, T13, U1 đến U4 | Đạt |
| Nút theo mã, bảng nút, đường dẫn đối chiếu với web | T4 đến T8, T19, T20, U5, U6 | Đạt |
| Cấu hình địa chỉ web | T9, T11, U7 | Đạt |
| Thoát ký tự, số tiền giữ nguyên (8.595đ) | T8, T10 | Đạt |
| Bảng chi tiết kỳ và sao kê, thông báo cũ | T12, T23 đến T25, U10, U11 | Đạt |
| Gửi thư HTML và thử lại | T14 | Đạt |
| Quay lại trang đích sau đăng nhập | T15 đến T18, U8, U9 | Đạt |
| Bản in PDF: nhãn, tệp, dòng ghi nợ, danh sách | T27 đến T31, T36, U12, U13 | Đạt |
| Bộ lọc màn phê duyệt (logic) | T37, U14 | Đạt |
| Màn hình, mail trong Mailpit, popup, màn duyệt | T21, T22, T32 đến T35, T38 đến T40 | Chờ người chạy |

Nguồn của Bảng 3.1: [2]. Số kỳ vọng lấy từ đặc tả: con số khóa 8.595đ [3], bảng nút theo mã [1], và các số của kịch bản bản in (ghi có 150.000đ, ghi nợ -150.000đ) [1].

## 3.4. Kết quả đối chiếu với đặc tả

Mọi hành vi B1 đến B16 của đặc tả có mã và có ca tự động, trừ phần nhìn màn hình ở chín ca chờ người chạy [2]. Phần hiển thị lịch sử phiên bản bị từ chối (Q24, B17 đến B19) đã làm rồi gỡ theo yêu cầu người dùng, nên không còn trong mã [1]. Kết luận bước 4: `KHÔNG KẾT LUẬN` cho đến khi chín ca màn hình có người xem.

## 3.5. Giới hạn

- Chưa có kiểm thử trình duyệt tự động cho các ca màn hình; người dùng đã xem nhiều lần trong lúc làm và yêu cầu sửa, nhưng các ca chưa được ghi nhận Đạt [2].
- Bản in và màn phê duyệt in vai trò của cấp duyệt khi máy chủ chưa trả tên người; trang kỳ chưa xem được đủ số liệu một phiên bản cũ [1].
- Thông báo kỳ và sao kê `SETTLEMENT_SUBMITTED`, `SETTLEMENT_STEP_APPROVED`, `SETTLEMENT_STATEMENT_CONFIRMED` vẫn chỉ có thông báo trong ứng dụng [4].
- `npm run lint` toàn dự án hỏng sẵn do cấu hình ESLint; các tệp đã sửa được lint riêng. Toàn bộ Vitest có 31 bài hỏng ở các tệp không liên quan, có từ trước nhiệm vụ này [2].
- `WEB_BASE_URL` bắt buộc: môi trường đã triển khai phải thêm biến này trước khi chạy bản mới [1].
- Chưa kiểm tra Mailpit với dữ liệu thật ở mọi mã thông báo; ca T22 chờ người xem [2].

## 3.6. Tham chiếu mã nguồn

Máy chủ: `MailLayout`, `MailHtml`, `NotificationMailTemplate`, `NotificationDeepLink`, `NotificationMailDetails`, `MailProperties`; sửa `OtpMailTemplate`, `TopUpReceiptTemplate`, `RefundReceiptMailTemplate`, `MailOtpSender`, `TopUpReceiptMailer`, `EmailNotificationSender`, `NotificationDispatchServiceImpl`, `SettlementNotifierImpl`, `OperatorStatementServiceImpl`; tệp `mail/layout.html`, `mail/notification.html` và ba tệp thân thư [1].

Giao diện: `nextPath.ts`, `destination.ts` (hàm `landingFor`), `ProtectedRoute`, `SessionGate`, `LoginForm`, `notificationLink.ts`, `reportLabels.ts`, `reportDocs.ts`, `runReportDocs.ts`, `loadStatementEvidence.ts`, `pdfReport.ts`, `StatementEvidencePicker`, `DecisionEvidencePicker`, `ConfirmStatementModal`, `DisputeStatementModal`, `ApproveRunModal`, `RejectRunModal`, `StatementEvidenceSection`, `ApprovalFilterCard`, `filterRuns.ts`, `ApprovalsListScreen`, `ApprovalDetailScreen`, `ApprovalsTab` [1].

## Tài liệu tham chiếu

[1] Đặc tả, kế hoạch và nhật ký của nhiệm vụ UNI-98. (`.vibe/UNI-98/SPECS.md`, `.vibe/UNI-98/PLAN.md`, `.vibe/UNI-98/SESSION.md`)

[2] Bảng ca kiểm thử và kết quả chạy của nhiệm vụ UNI-98. (`.vibe/UNI-98/TEST.md`)

[3] Quy tắc nghiệp vụ đã khóa, bảng số bắt buộc. (`CLAUDE.md`)

[4] Thiết kế mẫu thông báo theo mã và kênh. (`server/src/main/resources/db/migration/V39__notification.sql`, `.vibe/UNI-81/SPECS.md`)
