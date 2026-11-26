Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (mail gắn vào cả ba module; bản in và màn phê duyệt thuộc Chia & Duyệt)
Người phụ trách: Kiên
Mã Jira: UNI-98
Nguồn tham chiếu: Đặc tả template email chung và các yêu cầu bổ sung (`.vibe/UNI-98/SPECS.md`); kế hoạch (`.vibe/UNI-98/PLAN.md`); bảng ca kiểm thử (`.vibe/UNI-98/TEST.md`); đặc tả thông báo (`.vibe/UNI-81/SPECS.md`); đặc tả báo cáo in (`.vibe/UNI-78/SPECS.md`); đặc tả đồng bộ quy trình kỳ duyệt (`.vibe/UNI-73/SPECS.md`)

> Lưu ý cho người dán: vòng rà soát 1 và 2 của chuỗi kiểm tra bước 4 được người dùng yêu cầu bỏ qua (`.vibe/UNI-98/SESSION.md`). Các ca màn hình (xem mail trong Mailpit, xem bản in PDF, các popup) cần người chạy xem.

# Chương 1 — Mẫu email chung và các chỉnh sửa đi kèm

Chương này nêu vì sao hệ thống cần một mẫu email chung, các quy tắc đã giữ, mục tiêu và phạm vi đã làm.

## 1.1. Bài toán

Trước nhiệm vụ này hệ thống gửi thư từ ba chỗ riêng, mỗi chỗ tự dựng nội dung: thư mã OTP, thư biên lai nạp tiền và bộ gửi thông báo [1]. Ba tệp HTML (mã OTP, biên lai nạp tiền, hóa đơn hoàn tiền) chép lại bằng tay khung ngoài gồm nền, thẻ 600 px, phần đầu màu xanh và phần chân thư [1]. Mọi thông báo gửi qua thư còn lại, kể cả thông báo duyệt kỳ và sao kê, đi dưới dạng văn bản thuần, không có nút [1]. Vì vậy thư người dùng nhận không đồng nhất và chưa chuyên nghiệp [1].

Nhiệm vụ làm một mẫu thư dùng chung cho mọi thư hệ thống. Thư liên quan tới kỳ, duyệt kỳ và sao kê có nút dẫn tới trang web để người nhận thực hiện ngay, và địa chỉ web của nút cấu hình được theo môi trường để sau khi triển khai nút vẫn mở đúng web [1].

Trong lúc người dùng xem giao diện, nhiệm vụ nhận thêm các chỉnh sửa cùng nhóm màn hình Chia & Duyệt: bản in PDF của sao kê, kỳ và duyệt kỳ; chỗ tải tệp bằng chứng trong cửa sổ xác nhận sao kê và cửa sổ phê duyệt; bộ lọc màn phê duyệt kỳ; và lỗi báo người duyệt "đã ký" ở phiên bản mới của kỳ [1].

## 1.2. Căn cứ pháp lý và quy định

Nhiệm vụ không thêm căn cứ pháp lý mới. Các số liệu trong thư và bản in là số đã lưu của hệ thống, được in lại, không tính lại: tiền là số nguyên đồng, hai lớp duyệt và quy tắc người lập không tự duyệt giữ nguyên ở máy chủ [2].

Bảng 1.1. Quy tắc cần giữ và nguồn

| Quy tắc | Nội dung | Căn cứ |
|---|---|---|
| Mọi thư dùng một khung | Có phần đầu thương hiệu, vùng nội dung, nút tùy chọn và phần chân thư; mỗi thư có bản văn bản thuần đi kèm | Đặc tả nhiệm vụ, B1 và B7 [1] |
| Nút chỉ mở màn hình web | Nút dẫn tới màn hình tương ứng; không duyệt hoặc từ chối thẳng từ thư vì duyệt có hai cấp, người lập không tự duyệt, từ chối cần lý do và tệp | Đặc tả nhiệm vụ, câu hỏi 3 và quy tắc khóa [1][2] |
| Địa chỉ web đọc từ môi trường | Biến `WEB_BASE_URL` bắt buộc, không có giá trị mặc định trong mã | Quy ước cấu hình của dự án [2]; đặc tả nhiệm vụ, câu hỏi 2 [1] |
| Không đổi nội dung nghiệp vụ | Số tiền, mã OTP, hạn OTP, lý do từ chối in lại đúng như đã lưu | Đặc tả nhiệm vụ, B8 [1] |
| Không bịa số trên bản in | Trường API không có thì in dấu gạch ngang, không thay bằng số khác | Đặc tả báo cáo in, câu hỏi 16 [3] |
| Tệp của người duyệt và của sao kê | Xác nhận hoặc duyệt: tệp tùy chọn; từ chối: bắt buộc ít nhất 1 tệp | Đặc tả đồng bộ quy trình kỳ duyệt, B12 đến B14 [4] |
| Mã thông báo nào gửi thư | Do bảng mẫu thông báo quyết định; chưa đổi trong nhiệm vụ này | Đặc tả thông báo, câu hỏi 17 [5] |

## 1.3. Mục tiêu và phạm vi

Mục tiêu: một khung thư chung đẹp và chuyên nghiệp; nút hành động theo từng mã thông báo, khớp trang mà chuông thông báo trên web mở; bảng chi tiết (số tiền và thông tin cần thiết) trong thư kỳ và sao kê; bản in PDF đủ và chuẩn; popup tải tệp đúng chỗ; bộ lọc màn phê duyệt đủ dùng [1].

Làm: khung thư, bốn mẫu thân thư (OTP, biên lai nạp tiền, hoàn tiền, thông báo thường), ánh xạ mã thông báo sang nút, biến `WEB_BASE_URL`, quay lại trang đích sau đăng nhập, bảng chi tiết trong payload thông báo kỳ và sao kê, bản in PDF, popup tải tệp, bộ lọc [1].

Không làm: gửi thẳng quyết định duyệt từ thư; kênh PUSH, SMS, WEBHOOK; bản tiếng Anh của thư; xem đủ số liệu một phiên bản cũ của kỳ (cần tham số phiên bản cho chi tiết kỳ ở máy chủ); đổi bảng dữ liệu [1]. Phần hiển thị lịch sử phiên bản bị từ chối ở màn phê duyệt đã làm rồi bị gỡ theo yêu cầu người dùng [1].

Điểm chưa đổi: mã thông báo `SETTLEMENT_STATEMENT_CONFIRMED`, `SETTLEMENT_SUBMITTED` và `SETTLEMENT_STEP_APPROVED` vẫn chỉ có thông báo trong ứng dụng, không có thư [5].

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ UNI-98, các câu hỏi và câu trả lời của người dùng ngày 25/11/2026. (`.vibe/UNI-98/SPECS.md`)

[2] Quy tắc nghiệp vụ đã khóa và quy ước cấu hình của dự án. (`CLAUDE.md`, `.claude/rules/unipass-backend.md`)

[3] Đặc tả báo cáo in PDF của sao kê và kỳ, mục 6. (`.vibe/UNI-78/SPECS.md`)

[4] Đặc tả đồng bộ quy trình kỳ duyệt, mục tệp bằng chứng của nhà vận hành và của người duyệt. (`.vibe/UNI-73/SPECS.md`)

[5] Đặc tả chức năng thông báo, các câu hỏi về mã nào gửi kênh nào. (`.vibe/UNI-81/SPECS.md`, `server/src/main/resources/db/migration/V39__notification.sql`)
