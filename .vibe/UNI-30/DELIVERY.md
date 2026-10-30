# Delivery: UNI-30

## What landed

Đơn vé, thanh toán và phát hành vé (module Thu, Tuấn Anh). Spec: `.vibe/UNI-30/SPECS.md` (Q1 đến Q10 có Answer). Kết quả: 417/417 test đạt, 46 test của UNI-30.

- **Tạo đơn (UP-SALE-01, 02, 03).** `POST /ticket-orders` (quyền `TICKET:PURCHASE`, 201). Mỗi dòng chốt giá từ `TicketPriceService` (UNI-25): vé tháng ưu tiên 250.000, phổ thông 500.000. Đơn ở `AWAITING_PAYMENT`, chưa trừ tiền.
- **Giá chốt lúc đặt.** Thanh toán dùng tổng đã lưu trên đơn. Đổi bảng giá sau đó, đơn cũ vẫn 500.000, đơn mới 600.000 (T4).
- **Thanh toán (Q1 a).** `POST /ticket-orders/{id}/payments` (200), chỉ `WALLET`. Ghi `tblPayment` (`TICKET_PURCHASE`, `IN`, `SUCCEEDED`), dòng sổ `TICKET_PURCHASE` `DR` gắn mã đơn, đơn `PAID` rồi `ISSUED`. Thiếu số dư: 422 và không để lại dấu vết (Q8).
- **Phát vé.** Dòng số lượng N phát N vé, `PassengerTicketId` là UUID v4 sinh trước khi ghi, chưa có hạn dùng, `AllocationStatus = PENDING`. Mã đơn `TO-YYYYMM-######`, mã vé `TK-YYYYMM-#######` từ hai sequence của V19 (Q6).
- **Chống gửi trùng (UP-SALE-05).** Cả hai lệnh chạy qua `IdempotencyService` (UNI-29), header `Idempotency-Key`. Gửi lại cùng khóa trả kết quả lần đầu.
- **Giới hạn (Q5).** Một vé mỗi dòng, một đến ba dòng mỗi đơn, mỗi sản phẩm một dòng, kiểm ở `CreateTicketOrderRequest`.
- Migration `V19__sales_numbers.sql`: chỉ hai `create sequence`. Không thư viện mới, không biến môi trường mới.

Quyết định thiết kế đã xác nhận ở `approve 4` (PLAN §3): D3 dòng sổ gắn `TicketOrderId`; D4 khóa dòng đơn khi thanh toán; D6 cột `IdempotencyKey` của đơn lưu SHA-256 của khóa đã ghép; D7 mã vé UUID v4.

Lưu ý: khách ưu tiên trong test là bean giả của `EntitlementService` (module Đo chưa nối, Q4); `PassengerEntitlementId` của dòng đơn để trống.

Chưa làm (SPECS §6): G1 mã quyền lợi từ module Đo; G2 API đọc, liệt kê, hủy đơn; hoàn tiền (thanh toán mới, Q10 a); G4 `tblPayment.Direction` là `char(2)` nên không ghi được `OUT`, cần quyết khi làm hoàn tiền.

## Files staged

Mã server (`server/src/main/java/vn/unipass/`):
- Sửa: `config/OpenApiConfig.java`, `constant/ResponseMessage.java`, `exception/ErrorCode.java`, `entity/{Payment,TicketPrice,TicketProduct}.java` (chỉ thêm ánh xạ cột)
- Mới: `controller/TicketOrderController.java`, `dto/request/ticket/`, `dto/response/ticket/{PassengerTicketResponse,PayTicketOrderResponse,PaymentResponse,TicketOrderLineResponse,TicketOrderResponse}.java`, `entity/{PassengerTicket,TicketOrder,TicketOrderLine}.java`, `enums/{AllocationStatus,OrderChannel,PassengerTicketStatus,TicketOrderStatus}.java`, `repository/{PassengerTicketRepository,TicketNumberJdbcRepository,TicketOrderLineRepository,TicketOrderRepository}.java`, `service/TicketOrderService.java`, `service/calculator/{TicketNumbers,TicketOrderCalculator}.java`, `service/impl/TicketOrderServiceImpl.java`
- Migration: `server/src/main/resources/db/migration/V19__sales_numbers.sql`

Test (`server/src/test/java/vn/unipass/`): sửa `SchemaMigrationTest.java` (phiên bản mong đợi 18 thành 19); mới `wallet/{TicketSalesScenarioSupport,TicketOrderHttpScenarioTest,TicketOrderScenarioTest}.java`, `service/calculator/{TicketNumbersTest,TicketOrderCalculatorTest}.java`, `dto/request/ticket/CreateTicketOrderRequestTest.java`.

Tài liệu: `docs/api/openapi.json`, `docs/api/thu.md`, `docs/overview/00-muc-luc.md` và ba trang `uni-30-don-ve-thanh-toan.md` (chương 1, 2, 3). Nhật ký task: cả thư mục `.vibe/UNI-30/`.

Không stage: `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task), `.cursor/agent-gate.json`, `.vibe/UNI-29/SESSION.md` (thuộc việc đóng UNI-29). `.env` không được đụng.

## Deploy steps

1. Chạy ứng dụng để Flyway áp dụng `V19`. Hai sequence `seqTicketOrderNo`, `seqTicketNo` dùng được ngay nhờ quyền mặc định từ V13.
2. Không cần đổi `.env`.
3. Endpoint mới nằm trong nhóm OpenAPI `1-thu`.

## Commit message

```
UNI-30: create ticket orders with fixed prices, pay from the wallet and issue one ticket per unit
```
