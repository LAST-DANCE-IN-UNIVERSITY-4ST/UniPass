| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblFareRule | Quy tắc giá: giá mở cửa, giá mỗi km và cách làm tròn theo loại xe và cách trả tiền. | FareRuleId | FareRuleCode | 17 |
| tblTransportMode | Danh mục loại hình vận tải: xe buýt, metro. | ModeId | ModeCode | 8 |
| tblLegalDocument | Văn bản của nhà nước làm căn cứ cho giá vé. | LegalDocumentId | DocumentCode | 14 |
| tblTicketProduct | Loại vé thời gian: vé ngày, tuần, tháng. | TicketProductId | ProductCode | 18 |
| tblTicketPrice | Giá của loại vé theo nhóm hành khách và thời gian hiệu lực. | TicketPriceId | không có | 11 |
| tblTicketOrder | Đơn mua vé, có trạng thái từ chờ thanh toán đến đã phát hành. | TicketOrderId | OrderNo, IdempotencyKey | 24 |
| tblTicketOrderLine | Dòng của đơn mua vé: loại vé, đơn giá và số lượng. | TicketOrderLineId | không có | 19 |
| tblPassengerTicket | Vé của hành khách: số vé, trạng thái, thời hạn và trạng thái phân bổ doanh thu. | PassengerTicketId | TicketNo | 29 |
| tblConcessionRefundReceipt | Hóa đơn hoàn tiền chênh lệch khi hồ sơ miễn giảm được duyệt sau lúc mua vé. | ConcessionRefundReceiptId | ReceiptNo, PassengerEntitlementId | 14 |
| tblConcessionRefundLine | Dòng chi tiết của hóa đơn hoàn tiền, mỗi dòng một vé. | ConcessionRefundLineId | không có | 19 |
