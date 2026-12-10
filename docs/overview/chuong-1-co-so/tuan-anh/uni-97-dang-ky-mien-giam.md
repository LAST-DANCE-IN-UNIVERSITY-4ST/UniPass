Trạng thái dán: Chưa khớp spec (chưa có `approve 4`; xem chương 3 mục 3.4 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm màn duyệt hồ sơ của nhân viên
Người phụ trách: Tuấn Anh
Mã Jira: UNI-97 (lát đăng ký miễn giảm, 10/12/2026; thay một phần UNI-90 ngày 08/12/2026)
Nguồn tham chiếu: `.vibe/UNI-97/SPECS.md` mục 4.16, 4.17, 4.18 (Q109 đến Q137); `docs/database/03-passenger-identity-entitlement.md` mục 4.6 và nhật ký thay đổi thiết kế; `docs/database/06-ticket-sales.md` mục 1.1 và nhật ký thay đổi thiết kế

# Chương 1 — Cơ sở: đăng ký miễn giảm không mất dữ liệu, hồ sơ chờ duyệt vẫn mua được vé, nhân viên duyệt từng phần

Chương này nêu bài toán của khách khi đăng ký miễn, giảm giá vé: bỏ dở giữa chừng, chờ duyệt, bị từ chối. Nó cũng nêu vì sao quy tắc cũ được thay.

## 1.1. Bài toán

Khách muốn hưởng giá ưu tiên hoặc miễn vé phải nộp căn cước, giấy tờ minh chứng và ảnh khuôn mặt. Ba chỗ làm khách mất công hoặc bị chặn không cần thiết:

1. **Bỏ dở là mất hết.** Khách đã tải đủ ảnh, tới màn xác nhận rồi thoát. Vào lại phải làm từ đầu.
2. **Chờ duyệt thì không mua được vé tháng.** Ngày 08/12/2026 hệ thống chặn vé tháng khi hồ sơ còn chờ, để khỏi phải hoàn chênh lệch. Khách vẫn cần đi lại trong 3 ngày làm việc chờ duyệt.
3. **Bị từ chối là nộp lại cả bộ.** Nhân viên chỉ nhập một lý do chung, khách không biết sai ở căn cước, giấy tờ hay ảnh mặt, và phải tải lại tất cả.

## 1.2. Căn cứ

| Nội dung | Nguồn |
|---|---|
| Hồ sơ ưu tiên, miễn phí do nhân viên xử lý trong 03 ngày làm việc | `docs/database/06-ticket-sales.md` mục 1.1; thông báo của Trung tâm Quản lý và Điều hành giao thông ngày 28/08/2026 (xem `van-ban-can-cu.md`) |
| Không hoàn chênh lệch khi duyệt muộn | `docs/database/06-ticket-sales.md`, nhật ký thay đổi thiết kế ngày 08/12/2026 (V56) |
| Người từ 60 tuổi được miễn vé, chỉ cần quẹt | `CLAUDE.md` mục "Locked business rules"; SPECS UNI-97 mục 4.11 |
| Quyết định đổi cách xử lý ngày 10/12/2026 | Lời người vận hành (Tuấn Anh), ghi ở SPECS UNI-97 mục 4.16 đến 4.18 |

Bảng 1.1. Căn cứ

Việc cho mua vé khi chờ duyệt và việc duyệt từng phần là **lựa chọn thiết kế của người vận hành**, không phải điều khoản của văn bản nào. Chưa có văn bản của Hà Nội nêu cách xử lý khách nộp lại phần bị từ chối.

## 1.3. Mục tiêu

- Khách thoát giữa chừng rồi vào lại vẫn thấy màn xác nhận với đủ dữ liệu đã nhập.
- Hồ sơ đang chờ duyệt không chặn việc mua vé. Khách mua giá phổ thông và được báo bằng một thông báo ngắn, không có lời hứa hoàn tiền.
- Nhân viên chấm căn cước, giấy tờ minh chứng, ảnh khuôn mặt thành ba phần riêng, mỗi phần Đạt hoặc Không đạt kèm ghi chú.
- Khách bị từ chối chỉ nộp lại phần Không đạt. Phần Đạt được giữ.

## 1.4. Phạm vi và giới hạn

| Trong phạm vi | Ngoài phạm vi (thiết kế, chưa xây dựng) |
|---|---|
| Nháp lưu trên trình duyệt (IndexedDB), 7 ngày | Lưu nháp trên server, trạng thái `DRAFT` |
| Bỏ chặn vé tháng khi `PENDING` (đảo quyết định E2, E6 của UNI-90) | Hoàn chênh lệch giá, đổi giá lùi |
| Duyệt từng phần, thêm hai cột trên `tblEntitlementEvidence` (V58) | Thu hồi căn cước đã duyệt |
| Căn cước eKYC tự duyệt, người từ 60 tuổi chờ nhân viên | Đọc chip căn cước bằng NFC trên app `mobile/` |
| Nhân viên xem ảnh căn cước chỉ khi hồ sơ còn chờ duyệt, mỗi lần xem được ghi nhật ký (Q135) | Rút hoặc sửa hồ sơ đã nộp |
| Nộp lại giữ nguyên giấy tờ cũ đã Đạt, nhân viên tự đối chiếu bằng mắt (Q137) | Màn duyệt căn cước riêng và đường HTTP `/identities` (Q136) |
| Quy tắc "từ chối căn cước thì hồ sơ chờ bị từ chối theo" (Q123), chỉ ở mức service | Kiểm lại hạn giấy tờ và đối chiếu lại với căn cước mới khi nộp lại (Q137) |

Bảng 1.2. Phạm vi

## Tài liệu tham chiếu

[1] `.vibe/UNI-97/SPECS.md`, mục 4.16 đến 4.18.
[2] `docs/database/03-passenger-identity-entitlement.md`, mục 4.6 và mục 7.
[3] `docs/database/06-ticket-sales.md`, mục 1.1 và mục 7.
