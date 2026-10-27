# Delivery: UNI-25 — Tra giá vé thời gian theo đối tượng

## Tóm tắt

Thêm hàm `TicketPriceService.getTimePassPrice(productCode, passengerId, requestedClass, onDate)` tra giá vé ngày, tuần, tháng từ `tblTicketPrice` theo sản phẩm, hạng giá và ngày. Không có endpoint, không migration.

- **Chọn hạng giá** (`RiderClassSelector`, hàm thuần): `riderClass` để trống thì tự chọn `PRIORITY` khi sản phẩm cho phép và `Entitlement` xác nhận khách, ngược lại `STANDARD`. Yêu cầu `STANDARD` giữ nguyên. Yêu cầu `PRIORITY` mà không đủ điều kiện thì báo `PRIORITY_PRICE_NOT_ALLOWED` (422), không tự hạ về `STANDARD`.
- **Giá ưu tiên là một dòng riêng** trong `tblTicketPrice` (V18), không tính bằng "×0,5" trong mã. Vé tháng ưu tiên ra **250.000**, bằng một nửa giá thường **500.000**. Vé ngày 50.000, vé tuần 200.000.
- Đủ điều kiện ưu tiên mà thiếu dòng giá `PRIORITY` tại ngày hỏi thì báo `TICKET_PRICE_NOT_FOUND` (404), không lùi về giá thường.
- **Giao diện `EntitlementService`** (của Bảo): `boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate)`. Khi chưa có bean nào, ứng dụng dùng `DenyAllEntitlementService` (không xác nhận ai). Bản giả "xác nhận" chỉ nằm trong test.
- Kết quả `TicketPriceQuote` mang `ticketPriceId` để bên bán vé chốt giá lên dòng đơn. Ngày trống thì lấy hôm nay giờ Việt Nam.
- Ba mã lỗi mới: `TICKET_PRODUCT_NOT_FOUND` (404), `TICKET_PRICE_NOT_FOUND` (404), `PRIORITY_PRICE_NOT_ALLOWED` (422).
- Theo quyết định của người dùng, `passengerId` được ghi vào log Spring và `tblSystemLog` (bản demo).

## Files staged

| File |
|---|
| `server/src/main/java/vn/unipass/enums/RiderClass.java` (mới) |
| `server/src/main/java/vn/unipass/entity/TicketProduct.java` (mới) |
| `server/src/main/java/vn/unipass/entity/TicketPrice.java` (mới) |
| `server/src/main/java/vn/unipass/repository/TicketProductRepository.java` (mới) |
| `server/src/main/java/vn/unipass/repository/TicketPriceRepository.java` (mới) |
| `server/src/main/java/vn/unipass/service/EntitlementService.java` (mới) |
| `server/src/main/java/vn/unipass/service/TicketPriceService.java` (mới) |
| `server/src/main/java/vn/unipass/service/impl/TicketPriceServiceImpl.java` (mới) |
| `server/src/main/java/vn/unipass/service/impl/DenyAllEntitlementService.java` (mới) |
| `server/src/main/java/vn/unipass/service/calculator/RiderClassSelector.java` (mới) |
| `server/src/main/java/vn/unipass/dto/response/ticket/TicketPriceQuote.java` (mới) |
| `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| `server/src/test/java/vn/unipass/service/calculator/RiderClassSelectorTest.java` (mới) |
| `server/src/test/java/vn/unipass/fare/TicketPriceScenarioTest.java` (mới) |
| `server/src/test/java/vn/unipass/fare/TicketPriceDefaultEntitlementScenarioTest.java` (mới) |
| `docs/overview/chuong-1-co-so/tuan-anh/uni-25-gia-ve-thoi-gian.md` (mới) |
| `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-25-gia-ve-thoi-gian.md` (mới) |
| `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-25-gia-ve-thoi-gian.md` (mới) |
| `docs/overview/00-muc-luc.md` |
| `.vibe/UNI-25/DELIVERY.md` |

`docs/api/` không đổi (task không có endpoint; `scripts/unipass.sh docs` báo `check=ok` và không có diff).

## Không stage

| File | Lý do |
|---|---|
| `.env.example` | Thay đổi có từ trước, không phải của UNI-25 |
| `.mcp.json` | Có từ trước, không phải của UNI-25 |
| `.vibe/UNI-25/PLAN.md`, `SESSION.md`, `SPECS.md`, `TEST.md` | Log của task, giống cách làm ở UNI-23 và UNI-24 |

## Commit message đề xuất

```
UNI-25: look up time pass prices by product, rider class and day with a priority entitlement check

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

## Chạy và triển khai

1. Không có migration. Cần V18 (UNI-23) đã áp, vì giá lấy từ `tblTicketProduct` và `tblTicketPrice` đã nạp ở đó.
2. Chạy server: `unipass` hoặc `scripts/unipass.sh`.
3. Hàm chỉ gọi được từ mã Java (phần bán vé). Không có URL để thử.

## Việc cần làm bên ngoài task

- **Báo Bảo chữ ký giao diện:** `EntitlementService.hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate)`. Hợp đồng ở Javadoc: dòng `tblPassengerEntitlement` có `ApprovalStatus = APPROVED`, loại đối tượng `EntitlementClass = PRIORITY` (nhóm `FREE` không tính), `ValidFrom` không muộn hơn ngày hỏi, `ValidTo` rỗng hoặc chưa qua ngày hỏi (tính cả ngày `ValidTo`). Bảo thêm một `@Service` cài giao diện này là bản đó tự được dùng. Đến khi đó, không khách nào nhận giá ưu tiên.
- **Bên bán vé** (UP-SALE-02): gọi lại `getTimePassPrice` trong chính giao dịch tạo đơn và lưu `ticketPriceId` làm bản chụp giá; tự chặn `passengerId` trống khi bán vé thời gian (hàm trả `STANDARD` cho khách ẩn danh khi tự chọn hạng).
- **Che hoặc bỏ `passengerId` khỏi log** trước khi chạy thật.

## Biến môi trường (chỉ tên)

Không thêm biến mới.

## Kết quả test (bước 4)

Người dùng chạy ngày 27/10/2026: ba lớp **34 test**, cả bộ **202 test**, 0 lỗi, `BUILD SUCCESS`. `RiderClassSelectorTest` U1 đến U7, `TicketPriceScenarioTest` và `TicketPriceDefaultEntitlementScenarioTest` T1 đến T20 đạt. T18 đạt bằng review tĩnh (không còn số tiền cứng, không có phép tính giá ưu tiên). Review `unipass-review`: `KHỚP SPEC`, không Blocker hay Major, 4 phát hiện Minor đã xử lý hoặc chấp nhận.

## Còn mở

- **G3:** ưu tiên hết hạn giữa tháng sau khi đã mua vé tháng giá ưu tiên: spec im lặng việc vé còn dùng đủ 30 ngày hay không. Nên hỏi người duyệt.
- **G4:** khi có endpoint, lấy `passengerId` từ phiên đăng nhập, không từ tham số.
- **G5:** giá vé tháng metro theo QĐ 3553 (280.000 / 140.000) và vé dài hạn chưa có dữ liệu giá.
- Mỗi lần tra giá ghi một dòng `tblSystemLog`; xem lại nếu bên bán vé gọi dày.
