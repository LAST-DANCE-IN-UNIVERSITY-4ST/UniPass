| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblTransportMode | tblFareRule | ModeId | 1 - 0..* |
| tblLegalDocument | tblFareRule | LegalDocumentId | 1 - 0..* |
| tblTicketProduct | tblTicketPrice | TicketProductId | 1 - 0..* |
| tblLegalDocument | tblTicketPrice | LegalDocumentId | 1 - 0..* |
| tblTicketOrder | tblTicketOrderLine | TicketOrderId | 1 - 0..* |
| tblTicketProduct | tblTicketOrderLine | TicketProductId | 1 - 0..* |
| tblTicketPrice | tblTicketOrderLine | TicketPriceId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassengerTicket | tblTicketOrderLine | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống |
| tblTicketOrderLine | tblPassengerTicket | TicketOrderLineId | 1 - 0..*, khóa ngoại có thể trống |
| tblTicketProduct | tblPassengerTicket | TicketProductId | 1 - 0..* |
| tblPassengerTicket | tblPassengerTicket | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống |
| tblConcessionRefundReceipt | tblConcessionRefundLine | ConcessionRefundReceiptId | 1 - 0..* |
| tblPassengerTicket | tblConcessionRefundLine | PassengerTicketId | 1 - 0..* |
