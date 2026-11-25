Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (mail gắn vào cả ba module)
Người phụ trách: Kiên
Mã Jira: UNI-98
Nguồn tham chiếu: `.vibe/UNI-98/SPECS.md`, `.vibe/UNI-98/PLAN.md`; `.vibe/UNI-81/SPECS.md`; `docs/database/09-dispute-notification-report.md` mục 4.5; `docs/agent/orchestrator.md`

# Chương 2 — Phân tích và thiết kế: mẫu email chung

## 2.1. Tác nhân và yêu cầu

Người nhận thư gồm hành khách (mã OTP, biên lai nạp ví, hoàn tiền, thông báo vé và ví) và nhân viên (kế toán nhà vận hành, người lập kỳ, người duyệt cấp 1 và cấp 2) [1].

Yêu cầu chức năng: mọi thư dùng một khung; thư thông báo có nút theo mã sự kiện; thư kỳ và sao kê có bảng chi tiết; địa chỉ web của nút do cấu hình; người chưa đăng nhập bấm nút thì đăng nhập xong quay về đúng trang [1].

Yêu cầu bổ sung trong lúc xem giao diện: bản in PDF đủ và chuẩn; tải tệp bằng chứng trong popup xác nhận sao kê và popup phê duyệt; bộ lọc màn phê duyệt kỳ; sửa lỗi người duyệt phiên bản trước bị báo "đã ký" ở phiên bản mới [1].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Thư không tính số tiền nào. Tiền in ra là số đã lưu, viết có dấu chấm ngăn nghìn và chữ đ (ví dụ chuyến metro ga 1 đến ga 2 là 8.595đ, con số khóa của dự án) [2]. Bảng 2.1 là bảng nút theo mã thông báo, trùng với bảng mã sang trang của chuông thông báo trên web [1].

Bảng 2.1. Nút hành động theo mã thông báo

| Mã thông báo | Nhãn nút | Trang mở |
|---|---|---|
| `SETTLEMENT_PENDING_APPROVAL` | Duyệt kỳ ngay | `/approvals/{kỳ}` |
| `SETTLEMENT_SUBMITTED`, `SETTLEMENT_STEP_APPROVED`, `SETTLEMENT_APPROVED`, `SETTLEMENT_REJECTED` | Xem kỳ đối soát | `/settlement/{kỳ}` |
| `SETTLEMENT_STATEMENT_READY`, `SETTLEMENT_STATEMENT_CONFIRMED`, `SETTLEMENT_STATEMENT_DISPUTED` | Xem sao kê | `/statements/{sao kê}` |
| `WALLET_TOPUP`, `WALLET_TOPUP_FAILED`, `TAP_DENIED_INSUFFICIENT_BALANCE` | Mở ví | `/wallet` |
| `TICKET_PURCHASED`, `TICKET_ACTIVATED`, `TICKET_CANCELLED` | Xem vé | `/tickets` |
| `TICKET_CONCESSION_REFUND` | Xem hóa đơn hoàn tiền | `/receipts/{hóa đơn}` |
| `RIDE_CHARGED` | Xem chuyến đi | `/trips` |
| Bốn mã hồ sơ đã duyệt hoặc đã nhận | Xem hồ sơ | `/profile` |
| Hai mã hồ sơ được nộp | Xem hồ sơ chờ duyệt | `/entitlements/review` |

Nguồn: [1]. Thiếu mã định danh thì nút mở trang danh sách; mã định danh không phải UUID không bao giờ vào đường dẫn [1].

Bản in: dòng ghi nợ (DR) không cấn trừ; in dòng "Tổng cộng (ghi có)" và một dòng "Ghi nợ (DR)" riêng, để người đọc tự đối chiếu. Ví dụ hai dòng ghi có 50.000đ và 100.000đ cùng một dòng ghi nợ 150.000đ cho tổng ghi có 150.000đ và ghi nợ -150.000đ, không có số nào được trừ sẵn [1].

## 2.3. Luồng xử lý

Luồng thư thông báo: nghiệp vụ gọi bộ phát thông báo; bộ phát lưu một dòng cho từng kênh, kèm payload JSON có mã sự kiện, mã định danh và (với kỳ, sao kê) danh sách dòng chi tiết; bộ quét định kỳ lấy dòng thư đến hạn, dựng thư từ khung chung, tiêu đề `[UniPass] <Tiêu đề>`, nút theo mã và bảng chi tiết, rồi gửi; lỗi thì thử lại như thiết kế thông báo [1][3].

Luồng nút: người nhận bấm nút, mở địa chỉ `WEB_BASE_URL` cộng đường dẫn; nếu chưa đăng nhập, web chuyển tới `/login?next=<trang>`; đăng nhập xong (hành khách, hoặc nhân viên sau mã OTP) về `next` nếu là đường dẫn nội bộ an toàn, tài khoản phải đổi mật khẩu thì đổi mật khẩu trước [1].

## 2.4. Dữ liệu liên quan

Không đọc hay ghi bảng mới và không có migration. Thư đọc `Title`, `Body` và `Payload` của bảng thông báo (đã có) [3]. Payload thêm khóa `mailDetails` (danh sách nhãn và giá trị) lúc phát thông báo kỳ và sao kê, và thông báo sao kê mới thêm `operatorStatementId`; thông báo cũ không có khóa này vẫn được gửi như trước [1]. Biến môi trường mới: `WEB_BASE_URL` [1].

## 2.5. Điểm chưa chốt

- Bản in và màn phê duyệt in vai trò của cấp duyệt khi máy chủ chưa trả tên người duyệt; muốn in tên người cụ thể cần thêm trường tên ở máy chủ [1].
- Xem đủ số liệu một phiên bản cũ của kỳ cần tham số phiên bản cho chi tiết kỳ ở máy chủ; chưa làm [1].
- Ba mã thông báo kỳ và sao kê chỉ có thông báo trong ứng dụng; có muốn gửi thư không là quyết định của UNI-81 và người dùng chưa yêu cầu đổi [4].
- Nhãn nút do người làm đặt; chưa có tài liệu quy định nhãn [1].

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ UNI-98, các câu trả lời của người dùng ngày 25/11/2026. (`.vibe/UNI-98/SPECS.md`)

[2] Quy tắc nghiệp vụ đã khóa: tiền là số nguyên đồng, số chuẩn 8.595đ. (`CLAUDE.md`)

[3] Thiết kế cơ sở dữ liệu thông báo, mục 4.5, và đặc tả chức năng thông báo. (`docs/database/09-dispute-notification-report.md`, `.vibe/UNI-81/SPECS.md`)

[4] Đặc tả chức năng thông báo, câu hỏi 17 về mã nào gửi kênh nào. (`.vibe/UNI-81/SPECS.md`)
