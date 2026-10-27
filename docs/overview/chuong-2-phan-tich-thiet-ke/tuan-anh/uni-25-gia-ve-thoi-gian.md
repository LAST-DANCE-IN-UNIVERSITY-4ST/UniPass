Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-25
Nguồn tham chiếu: `.vibe/UNI-25/SPECS.md`, `.vibe/UNI-25/PLAN.md`, `docs/specs/tuan-anh/srs-04-gia.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế tra giá vé thời gian

## 2.1. Yêu cầu chức năng

- Tra giá vé thời gian theo mã sản phẩm, hành khách, hạng giá và ngày (UP-FARE-05).
- Hạng giá `PRIORITY` chỉ dùng khi sản phẩm cho phép và `Entitlement` xác nhận khách còn hiệu lực (UP-SALE-03).
- Kết quả mang mã dòng giá để bên bán vé chốt giá lên dòng đơn (UP-SALE-02).

## 2.2. Chọn hạng giá

Người gọi có thể để trống hạng giá để hệ thống tự chọn, hoặc nêu rõ `STANDARD` hay `PRIORITY`.

| Hạng yêu cầu | Sản phẩm cho ưu tiên | Khách được xác nhận | Kết quả |
|---|---|---|---|
| trống | có | có | `PRIORITY` |
| trống | có | không | `STANDARD` |
| trống | không | bất kỳ | `STANDARD` |
| `STANDARD` | bất kỳ | bất kỳ | `STANDARD` |
| `PRIORITY` | có | có | `PRIORITY` |
| `PRIORITY` | không, hoặc khách không được xác nhận | | Báo lỗi `PRIORITY_PRICE_NOT_ALLOWED` (422), **không** tự chuyển sang `STANDARD` |

Khách không có mã hành khách thì coi như không được xác nhận. Hệ thống chỉ hỏi `Entitlement` khi câu trả lời có thể đổi hạng giá.

## 2.3. Điều kiện "còn hiệu lực" của đối tượng ưu tiên

Giao diện `EntitlementService.hasValidPriorityEntitlement(passengerId, ngày)` của Bảo trả `true` khi hành khách có một dòng `tblPassengerEntitlement` với:
- `ApprovalStatus = APPROVED`,
- loại đối tượng có `EntitlementClass = PRIORITY` (nhóm miễn phí không tính),
- `ValidFrom` không muộn hơn ngày hỏi, và `ValidTo` rỗng hoặc chưa qua ngày hỏi (ngày `ValidTo` vẫn còn hiệu lực).

Ngày hỏi chính là ngày tra giá, nên khách được xác nhận hôm nay chưa chắc được xác nhận vào ngày mai.

## 2.4. Chọn dòng giá

Dòng giá được chọn theo ba điều kiện: sản phẩm, hạng giá và ngày nằm trong khoảng hiệu lực. Ràng buộc loại trừ của cơ sở dữ liệu bảo đảm tối đa một dòng khớp. Ngày trống thì lấy hôm nay theo giờ Việt Nam.

| Tình huống | Kết quả |
|---|---|
| Không có sản phẩm, hoặc sản phẩm ngừng bán | Lỗi `TICKET_PRODUCT_NOT_FOUND` (404) |
| Không có dòng giá tại ngày hỏi | Lỗi `TICKET_PRICE_NOT_FOUND` (404) |
| Khách được xác nhận nhưng thiếu dòng giá `PRIORITY` | Lỗi `TICKET_PRICE_NOT_FOUND` (404), **không** lùi về giá thường |

## 2.5. Thiết kế lớp

| Lớp | Việc |
|---|---|
| `TicketPriceServiceImpl` | Tra sản phẩm, hỏi `Entitlement` khi cần, chọn hạng, tra giá, ghi nhật ký `tblSystemLog` |
| `RiderClassSelector` | Quy tắc chọn hạng giá (hàm thuần, không Spring) |
| `TicketPriceRepository`, `TicketProductRepository` | Đọc `tblTicketPrice`, `tblTicketProduct` (lọc ngày bằng SQL) |
| `EntitlementService` | Giao diện của Bảo |
| `DenyAllEntitlementService` | Bản mặc định của production, không xác nhận ai |
| `TicketPriceQuote` | Kết quả: mã dòng giá, mã sản phẩm, hạng thực áp, số tiền, ngày |

Chức năng là hàm trong tầng `service` cho phần bán vé dùng, không có endpoint HTTP và không đổi tài liệu API.

## 2.6. Điểm cần xác nhận

- Bản thật của `EntitlementService` thuộc Bảo; chữ ký đã ghi trong tài liệu giao nhận.
- Vé tháng metro một tháng theo QĐ 3553 (280.000 / 140.000) và vé dài hạn chưa có dữ liệu giá, nên chưa tra được.
- Bên bán vé phải tự chặn mã hành khách trống khi bán vé thời gian, vì vé thời gian cần chủ vé định danh.
