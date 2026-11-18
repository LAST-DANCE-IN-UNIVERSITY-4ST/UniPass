Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-23
Nguồn tham chiếu: Quyết định 3316/QĐ-UBND và 3553/QĐ-UBND của UBND Hà Nội, đặc tả yêu cầu phần Giá vé, thiết kế cơ sở dữ liệu phần quy tắc giá và sản phẩm vé (`docs/database/can-cu-qd-3316.md`, `docs/database/04-fare-product-catalog.md`, `docs/specs/tuan-anh/srs-04-gia.md`)

# Chương 1 — Danh mục giá và ba sản phẩm vé

Phần này nói vì sao hệ thống cần một danh mục giá nằm trong cơ sở dữ liệu, các quy định làm căn cứ cho mức giá, các mục tiêu của chức năng và phạm vi đã làm.

## 1.1. Bài toán

Giá vé buýt và metro của Hà Nội do văn bản của UBND Thành phố quy định, và văn bản có thể được đính chính hoặc thay thế. Quyết định 3316/QĐ-UBND ngày 27/06/2025 đã được đính chính bằng Quyết định 3553/QĐ-UBND ngày 30/06/2025 chỉ ba ngày sau khi ký [1][3]. Nếu số tiền nằm trong mã chương trình, mỗi lần văn bản đổi thì phải sửa mã và phát hành lại, và người kiểm toán không biết một mức giá lấy từ văn bản nào.

Thiết kế cơ sở dữ liệu của hệ thống yêu cầu không ghi cứng số tiền trong mã, và mọi tham số giá phải truy được về căn cứ pháp lý [5]. Chức năng này tạo danh mục dữ liệu đó: hai văn bản căn cứ, hai phương thức vận tải, bốn quy tắc giá vé lượt, ba sản phẩm vé theo thời gian và bốn mức giá của chúng. Việc tính cước và bán vé ở các chức năng khác chỉ đọc danh mục này.

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định giá được nạp vào danh mục

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Công thức vé lượt | Giá vé lượt bằng giá mở cửa cộng cự ly di chuyển nhân giá một km | [1] |
| Vé lượt xe buýt | 3.000 đ cộng 450 đ mỗi km | [1][5] |
| Vé lượt đường sắt đô thị | 8.000 đ cộng 850 đ mỗi km | [1][5] |
| Thanh toán điện tử | Cự ly tính từ điểm lên đến điểm xuống, không làm tròn | [1][4] |
| Tiền mặt, xe buýt | Cự ly tính từ điểm lên đến cuối tuyến, làm tròn lên hàng nghìn đồng | [1][4] |
| Tiền mặt, đường sắt đô thị | Tính theo cặp ga, làm tròn lên hàng nghìn đồng | [1][4] |
| Vé ngày, vé tuần, vé tháng đa phương thức | Dùng chung xe buýt và metro, không giới hạn số tuyến; thời hạn tính từ lần dùng đầu tiên: 1 ngày, 1 tuần, 30 ngày | [1] |
| Giá vé đa phương thức | Vé ngày 50.000 đ, vé tuần 200.000 đ, vé tháng 500.000 đ (phổ thông) và 250.000 đ (ưu tiên) | [2] |
| Hạng ưu tiên | Vé ngày và vé tuần một giá cho mọi người; chỉ vé tháng có giá ưu tiên | [1][2] |
| Hiệu lực | Quyết định 3316 có hiệu lực từ ngày ký, 27/06/2025 | [1] |

Quyết định 3553 chỉ sửa Điều 4 khoản 2 và mục 1 của Phụ lục III, nên các mức giá đa phương thức ở Phụ lục IV vẫn thuộc Quyết định 3316 [3]. Vì vậy mọi dòng giá của chức năng này chỉ về Quyết định 3316 [7].

Thông báo của Trung tâm Quản lý và Điều hành giao thông ngày 28/08/2026 cho biết vé đa phương thức dùng được từ 01/09/2026 và nêu cùng mức giá tháng 500.000 đ và 250.000 đ [6].

## 1.3. Mục tiêu của chức năng

1. Số tiền và quy tắc giá nằm trong dữ liệu, không nằm trong mã [5] (xem mục 3.2 chương 3).
2. Hai văn bản căn cứ và hai phương thức vận tải được lưu đủ (xem mục 2.2 chương 2 và các ca kiểm thử văn bản, phương thức ở mục 3.3).
3. Bốn quy tắc giá vé lượt và ba sản phẩm cùng bốn mức giá có đúng giá trị của bảng 1.1 (xem mục 3.3).
4. Mỗi dòng giá chỉ về một văn bản căn cứ và không bị xóa nhầm khi còn được dùng [5] (xem mục 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: một đợt cập nhật cơ sở dữ liệu tạo hai danh mục mới, thêm các ràng buộc liên kết và nạp 15 dòng dữ liệu ban đầu [7].

Đã thiết kế nhưng chưa xây dựng: chương trình tính cước, giao diện đọc giá, bảng giá sinh sẵn theo cặp ga và mô phỏng điều chỉnh giá [4]. Các loại vé khác trong quyết định (vé lượt bán riêng, vé một tuyến, vé dài hạn, vé tập thể, vé miễn phí) không được nạp [7].

Điểm này chưa được chốt hoàn toàn: ngày bắt đầu hiệu lực của giá vé theo thời gian. Người phụ trách chọn 27/06/2025 theo Quyết định 3316 [7], trong khi thông báo ngày 28/08/2026 nói vé liên thông áp dụng từ 01/09/2026 [6]. Giá buýt cũ theo Quyết định 5290/QĐ-UBND chưa được nạp [7].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán danh mục giá, mười quy định được nạp, bốn mục tiêu, phạm vi đã làm và điểm về ngày hiệu lực chưa chốt.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Thành phố Hà Nội về phương án vé liên thông đa phương thức, Phụ lục I mục 3.1.1 và 3.2.1, Điều 4 (đọc qua tổng hợp tại `docs/database/can-cu-qd-3316.md`, mục 2).
[2] Quyết định 3316/QĐ-UBND, Phụ lục IV, giá vé đa phương thức (`docs/database/can-cu-qd-3316.md`, mục 3.3).
[3] Quyết định 3553/QĐ-UBND ngày 30/06/2025 của UBND Thành phố Hà Nội đính chính Quyết định 3316 (`docs/database/can-cu-qd-3316.md`, mục 1).
[4] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, mục 1.4, 3 và 5.1 (`docs/specs/tuan-anh/srs-04-gia.md`).
[5] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 1 (`docs/database/04-fare-product-catalog.md`).
[6] Thông báo của Trung tâm Quản lý và Điều hành giao thông đăng trên trang Sở Xây dựng Hà Nội ngày 28/08/2026, tổng hợp tại `docs/database/can-cu-qd-3316.md`, mục 5.
[7] Bản đặc tả nhiệm vụ seed giá vé đã được người phụ trách duyệt ngày 27/10/2026, mục 1, 2 và các câu trả lời ở mục 4 (`.vibe/UNI-23/SPECS.md`).
