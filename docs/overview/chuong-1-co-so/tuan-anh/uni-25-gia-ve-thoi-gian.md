Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-25
Nguồn tham chiếu: `.vibe/UNI-25/SPECS.md`, `docs/specs/tuan-anh/srs-04-gia.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/06-ticket-sales.md`, `docs/database/03-passenger-identity-entitlement.md`

# Chương 1 — Tra giá vé thời gian theo đối tượng

Phần này nói vì sao giá vé ngày, tuần, tháng được tra từ bảng giá theo đối tượng và ngày, ai được hưởng giá ưu tiên, và các mức giá được chọn.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Hà Nội quy định giá vé thời gian đa phương thức ([can-cu-qd-3316.md](../../../database/can-cu-qd-3316.md)). Vé tháng có hai mức: phổ thông và ưu tiên. Hạng ưu tiên bằng 50% giá phổ thông, dành cho học sinh, sinh viên và công nhân khu công nghiệp ([03-passenger-identity-entitlement.md](../../../database/03-passenger-identity-entitlement.md) mục 4.4).

| Sản phẩm | Phổ thông | Ưu tiên |
|---|---|---|
| Vé ngày (`MULTI_DAY`) | 50.000 đồng | không có |
| Vé tuần (`MULTI_WEEK`) | 200.000 đồng | không có |
| Vé tháng (`MULTI_MONTH`) | 500.000 đồng | 250.000 đồng |

Nhóm miễn phí (người cao tuổi, trẻ em dưới 6 tuổi, người có công và các nhóm khác) không hưởng giá ưu tiên mà đi miễn phí; chức năng này không xử lý nhóm đó.

### 1.1.2. Yêu cầu

- Giá vé tháng lấy theo sản phẩm, đối tượng và khoảng ngày hiệu lực (srs-04, UP-FARE-05).
- Khách có ưu tiên đã duyệt và sản phẩm cho phép thì được giá `PRIORITY`. Vé tháng ưu tiên bằng 50% giá thường của chính sản phẩm đó (srs-06, UP-SALE-03).
- Giá trên dòng đơn được chốt lúc đặt, theo sản phẩm, đối tượng và ngày (srs-06, UP-SALE-02), nên kết quả tra giá phải mang mã dòng giá để lưu làm bản chụp.

## 1.2. Vì sao lưu giá ưu tiên thành một dòng riêng

Giá ưu tiên là một dòng riêng trong `tblTicketPrice`, không tính bằng cách nhân 0,5 trong mã. Khi nhà nước đổi mức hỗ trợ, đội chỉ thêm dòng giá mới có ngày hiệu lực, không phải sửa mã. Dòng giá cũ không bị sửa hay xóa, nên đơn đã đặt luôn giữ đúng giá cũ.

## 1.3. Vì sao phải hỏi module Đo

Ai được hưởng ưu tiên là kết quả xét duyệt của hành khách, nằm ở bảng của module Đo (Bảo). Module Thu không đọc bảng đó, mà hỏi qua giao diện `Entitlement` (xem [03-giao-dien-module.md](../../../specs/architecture/03-giao-dien-module.md)). Khi chưa có bản thật của Bảo, ứng dụng dùng bản mặc định không xác nhận ai, nên chưa khách nào nhận giá ưu tiên cho đến khi Bảo nối bản thật. Cách này an toàn hơn việc cho nhầm giá thấp.

## 1.4. Công nghệ

Chức năng chỉ dùng Spring Boot, JPA và PostgreSQL đã có trong dự án. Không thêm thư viện.
