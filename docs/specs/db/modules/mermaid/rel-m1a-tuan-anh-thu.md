| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblTransportMode | tblFareRule | ModeId | 1 - 0..* | có |
| tblLegalDocument | tblFareRule | LegalDocumentId | 1 - 0..* | có |
| tblUserAccount | tblFareRule | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblFareRule | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblTicketProduct | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTicketProduct | UpdatedBy | 1 - 0..* | có |
| tblTicketProduct | tblTicketPrice | TicketProductId | 1 - 0..* | có |
| tblLegalDocument | tblTicketPrice | LegalDocumentId | 1 - 0..* | có |
| tblUserAccount | tblTicketPrice | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTicketPrice | UpdatedBy | 1 - 0..* | có |
| tblPassenger | tblTransitAccount | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTransitAccount | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTransitAccount | UpdatedBy | 1 - 0..* | có |
| tblTransitAccount | tblAccountBalance | TransitAccountId | 1 - 0..* | có |
| tblTransitAccount | tblFareMedium | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblFareMedium | IssuedByOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFareMedium | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblFareMedium | UpdatedBy | 1 - 0..* | có |
| tblTransitAccount | tblLedgerEntry | TransitAccountId | 1 - 0..* | có |
| tblTicketOrder | tblLedgerEntry | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPayment | tblLedgerEntry | PaymentId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblTicketOrder | BuyerTransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblTicketOrder | HolderPassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStaff | tblTicketOrder | SoldByStaffId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTicketOrder | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTicketOrder | UpdatedBy | 1 - 0..* | có |
| tblTicketOrder | tblTicketOrderLine | TicketOrderId | 1 - 0..* | có |
| tblTicketProduct | tblTicketOrderLine | TicketProductId | 1 - 0..* | có |
| tblTicketPrice | tblTicketOrderLine | TicketPriceId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblTicketOrderLine | ScopeRouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTicketOrderLine | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTicketOrderLine | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerEntitlement | tblTicketOrderLine | PassengerEntitlementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblTicketOrderLine | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTicketOrderLine | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTicketOrderLine | UpdatedBy | 1 - 0..* | có |
| tblTicketOrderLine | tblPassengerTicket | TicketOrderLineId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTicketProduct | tblPassengerTicket | TicketProductId | 1 - 0..* | có |
| tblTransitAccount | tblPassengerTicket | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblPassengerTicket | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblPassengerTicket | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblPassengerTicket | ScopeRouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblPassengerTicket | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblPassengerTicket | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblPassengerTicket | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerTicket | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPassengerTicket | UpdatedBy | 1 - 0..* | có |
| tblTicketOrder | tblPayment | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblPayment | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblPayment | CollectedByOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPayment | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPayment | UpdatedBy | 1 - 0..* | có |
| tblPassenger | tblPhysicalCardRequest | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerEntitlement | tblPhysicalCardRequest | PassengerEntitlementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTicketOrder | tblPhysicalCardRequest | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblPhysicalCardRequest | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPhysicalCardRequest | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPhysicalCardRequest | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblIdempotencyKey | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblTicketRecommendation | TransitAccountId | 1 - 0..* | có |
| tblPassenger | tblTicketRecommendation | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblAiModelRegistry | tblTicketRecommendation | ModelId | 1 - 0..* | có |
| tblTicketProduct | tblTicketRecommendation | RecommendedProductId | 1 - 0..* | có |
| tblUserAccount | tblTicketRecommendation | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTicketRecommendation | UpdatedBy | 1 - 0..* | có |
| tblPassengerTicket | tblPassAllocation | PassengerTicketId | 1 - 0..* | có |
| tblSettlementRun | tblPassAllocation | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassAllocation | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPassAllocation | UpdatedBy | 1 - 0..* | có |
| tblPassAllocation | tblPassAllocationLine | PassAllocationId | 1 - 0..* | có |
| tblRoute | tblPassAllocationLine | RouteId | 1 - 0..* | có |
| tblOrganization | tblPassAllocationLine | OrganizationId | 1 - 0..* | có |
| tblTransitAccount | tblWalletPin | TransitAccountId | 1 - 0..* | có |
| tblUserAccount | tblLegalDocument | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblLegalDocument | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblAiModelRegistry | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblAiModelRegistry | UpdatedBy | 1 - 0..* | có |
| tblAiModelRegistry | tblAiModelRegistry | ParentModelId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAiModelRegistry | TrainedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAiModelRegistry | ApprovedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblConcessionRefundReceipt | PassengerId | 1 - 0..* | có |
| tblTransitAccount | tblConcessionRefundReceipt | TransitAccountId | 1 - 0..* | có |
| tblPassengerEntitlement | tblConcessionRefundReceipt | PassengerEntitlementId | 1 - 0..* | có |
| tblUserAccount | tblConcessionRefundReceipt | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblConcessionRefundReceipt | UpdatedBy | 1 - 0..* | có |
| tblConcessionRefundReceipt | tblConcessionRefundLine | ConcessionRefundReceiptId | 1 - 0..* | có |
| tblPassengerEntitlement | tblConcessionRefundLine | PassengerEntitlementId | 1 - 0..* | có |
| tblPassengerTicket | tblConcessionRefundLine | PassengerTicketId | 1 - 0..* | có |
| tblPayment | tblConcessionRefundLine | PaymentId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblConcessionRefundLine | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblConcessionRefundLine | UpdatedBy | 1 - 0..* | có |
