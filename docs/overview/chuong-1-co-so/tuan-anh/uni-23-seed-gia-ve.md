Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-23
Nguồn tham chiếu: `.vibe/UNI-23/SPECS.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/can-cu-qd-3316.md`, `docs/specs/tuan-anh/srs-04-gia.md`

# Chương 1 — Danh mục giá và ba sản phẩm vé

Phần này nói vì sao hệ thống cần một danh mục giá nằm trong cơ sở dữ liệu, căn cứ pháp lý của các mức giá, và các mức giá được chọn.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Hà Nội ban hành phương án vé liên thông đa phương thức. Quyết định 3553/QĐ-UBND ngày 30/06/2025 đính chính nội dung của quyết định này ([can-cu-qd-3316.md](../../../database/can-cu-qd-3316.md)). Mọi dòng giá của UniPass phải chỉ về văn bản làm căn cứ, nên hai văn bản được lưu thành dữ liệu.

Thông báo của Sở Xây dựng Hà Nội về vé điện tử liên thông cho biết giá vé tháng áp dụng từ 01/09/2026. Mức giá khớp với bảng dưới đây; ngày hiệu lực khác với QĐ 3316 và được ghi thành mục cần xác nhận ở mục 2.4.

### 1.1.2. Quy định giá

| Loại | Công thức hoặc mức giá | Nguồn |
|---|---|---|
| Vé lượt buýt | 3.000 đ + 450 đ/km | 04 §1 |
| Vé lượt metro | 8.000 đ + 850 đ/km | 04 §1 |
| Vé ngày đa phương thức | 50.000 đ | can-cu-qd-3316.md |
| Vé tuần đa phương thức | 200.000 đ | can-cu-qd-3316.md |
| Vé tháng đa phương thức | 500.000 đ phổ thông, 250.000 đ ưu tiên | can-cu-qd-3316.md |

Tiền mặt được làm tròn lên 1.000 đ; thanh toán điện tử không làm tròn (04 §1).

## 1.2. Công nghệ
Chức năng chỉ dùng migration Flyway trên PostgreSQL 16, đã có sẵn trong dự án. Không thêm thư viện.

## 1.3. Lý do chọn dữ liệu thay cho mã
Số tiền nằm trong bảng, không nằm trong mã Java. Khi nhà nước đổi giá, đội chỉ thêm dòng mới có `ValidDuring` mới; không phải sửa mã (04 §1: "Tuyệt đối không hard-code số tiền trong code").
