Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-104
Nguồn tham chiếu: Bản đặc tả chức năng cải tiến ngữ cảnh cổng, kế hoạch thực hiện, bản đánh giá (`.vibe/UNI-104/SPECS.md`, `.vibe/UNI-104/PLAN.md`, `.vibe/UNI-104/REVIEW.md`)

# Chương 2 — Phân tích và thiết kế: Ngữ cảnh cổng soát vé

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng ngữ cảnh cổng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Điểm theo tuyến | Với mọi loại tuyến, danh sách điểm chỉ lấy từ chuỗi điểm của tuyến đã chọn | Nhân viên cổng | [1] |
| Thiết bị tự gắn | Chọn điểm thì thiết bị quẹt thẻ đang hoạt động của điểm đó được điền, chỉ để đọc | Nhân viên cổng | [1] |
| Thiếu hoặc nhiều thiết bị | Không có thiết bị: hiện thông báo; nhiều thiết bị: lấy mã nhỏ nhất | Nhân viên cổng | [1] |
| Bỏ một lần quẹt | Không còn chế độ một lần quẹt, chỉ còn luồng lên rồi xuống | Nhân viên cổng | [1] |
| Xóa khi đổi | Đổi tuyến, bỏ điểm hoặc chuyến mới thì xóa thiết bị đã gắn | Nhân viên cổng | [1] |
| Chỉ ở giao diện | Không đổi máy chủ | Nhóm phát triển | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Điểm thuộc tuyến qua biến thể lộ trình và số thứ tự, và máy chủ đã có lời gọi trả chuỗi điểm của tuyến theo thứ tự [1] [2]. Mỗi thiết bị quẹt thẻ gắn với một điểm [2]. Chỉ thiết bị đang hoạt động mới được gắn. Thiết bị hỏng hoặc đã ngừng dùng bị bỏ qua [3]. Khi một điểm có nhiều thiết bị hoạt động, trang lấy thiết bị có mã nhỏ nhất để kết quả ổn định [1].

Ví dụ. Một điểm có hai thiết bị hoạt động mã 5 và mã 3 thì trang gắn thiết bị mã 3 [3].

Giao diện web không tính cước [4].

## 2.3. Luồng xử lý

1. Nhân viên chọn tuyến. Trang gọi lời gọi chuỗi điểm của tuyến và điền danh sách điểm [1] [3].
2. Nhân viên chọn điểm lên. Trang tìm thiết bị hoạt động của điểm và điền vào ô chỉ đọc. Thiết bị này vẫn được gửi kèm lần quẹt [1].
3. Nhân viên quẹt lên. Khi sang bước xuống hoặc bấm "Chuyến mới", trang xóa điểm và thiết bị [1].
4. Nhân viên chọn điểm xuống, trang gắn thiết bị mới theo điểm đó, rồi nhân viên quẹt xuống [1].

Nếu điểm không có thiết bị hoạt động thì trang hiện thông báo thiếu thiết bị và chưa cho hoàn tất ngữ cảnh quẹt [1] [3]. Nếu tải chuỗi điểm bị lỗi, trang hiện thông báo lỗi và danh sách điểm rỗng. Bản đặc tả không có câu trả lời riêng cho trường hợp này [5].

## 2.4. Dữ liệu liên quan

Chức năng chỉ đọc: danh sách tuyến, danh sách thiết bị quẹt thẻ và chuỗi điểm của một tuyến, theo biến thể lộ trình đầu tiên và số thứ tự [1] [6]. Một tuyến có nhiều điểm theo thứ tự, và một thiết bị gắn với tối đa một điểm [2]. Chức năng không đổi cấu trúc dữ liệu và không đổi lời gọi quẹt [1].

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt.

**Kết đoạn.** Chương này gồm sáu yêu cầu, quy tắc chọn thiết bị kèm một ví dụ, bốn bước xử lý cùng hai nhánh lỗi và dữ liệu chỉ đọc.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Lọc điểm theo tuyến, tự gán thiết bị quẹt thẻ, bỏ chế độ một lần quẹt", mục 1 và mục 4 (câu trả lời duyệt ngày 06/11/2026). (`.vibe/UNI-104/SPECS.md`)
[2] Thiết kế cơ sở dữ liệu nhóm 02, mục 4.8 và mục 4.11. (`docs/database/02-organization-network.md`)
[3] Kết quả kiểm thử của chức năng, các ca về lọc điểm và chọn thiết bị. (`.vibe/UNI-104/TEST.md`)
[4] Mô tả công nghệ và luồng demo, mục 2: giao diện không tính cước. (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
[5] Bản đánh giá vòng một của chức năng, đề xuất về lỗi tải chuỗi điểm. (`.vibe/UNI-104/REVIEW.md`)
[6] Kế hoạch thực hiện chức năng, mục 1 và mục 2. (`.vibe/UNI-104/PLAN.md`)
