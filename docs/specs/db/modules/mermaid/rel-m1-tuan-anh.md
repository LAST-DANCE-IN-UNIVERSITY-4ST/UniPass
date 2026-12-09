| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblTransportMode | tblFareRule | ModeId | 1 - 0..* | có |
| tblLegalDocument | tblFareRule | LegalDocumentId | 1 - 0..* | có |
| tblUserAccount | tblFareRule | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblFareRule | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTicketProduct | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTicketProduct | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTicketProduct | tblTicketPrice | TicketProductId | 1 - 0..* | có |
| tblLegalDocument | tblTicketPrice | LegalDocumentId | 1 - 0..* | có |
| tblUserAccount | tblTicketPrice | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTicketPrice | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassenger | tblTransitAccount | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTransitAccount | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTransitAccount | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTransitAccount | tblAccountBalance | TransitAccountId | 1 - 0..* | có |
| tblTransitAccount | tblFareMedium | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblFareMedium | IssuedByOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFareMedium | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblFareMedium | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTransitAccount | tblLedgerEntry | TransitAccountId | 1 - 0..* | có |
| tblTicketOrder | tblLedgerEntry | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPayment | tblLedgerEntry | PaymentId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblTicketOrder | BuyerTransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblTicketOrder | HolderPassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStaff | tblTicketOrder | SoldByStaffId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTicketOrder | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTicketOrder | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTicketOrder | tblTicketOrderLine | TicketOrderId | 1 - 0..* | có |
| tblTicketProduct | tblTicketOrderLine | TicketProductId | 1 - 0..* | có |
| tblTicketPrice | tblTicketOrderLine | TicketPriceId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblTicketOrderLine | ScopeRouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTicketOrderLine | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTicketOrderLine | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerEntitlement | tblTicketOrderLine | PassengerEntitlementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblTicketOrderLine | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTicketOrderLine | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTicketOrderLine | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTicketOrderLine | tblPassengerTicket | TicketOrderLineId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTicketProduct | tblPassengerTicket | TicketProductId | 1 - 0..* | có |
| tblTransitAccount | tblPassengerTicket | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblPassengerTicket | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblPassengerTicket | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblPassengerTicket | ScopeRouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblPassengerTicket | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblPassengerTicket | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblPassengerTicket | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerTicket | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPassengerTicket | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTicketOrder | tblPayment | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblPayment | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblPayment | CollectedByOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPayment | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPayment | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassenger | tblPhysicalCardRequest | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerEntitlement | tblPhysicalCardRequest | PassengerEntitlementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTicketOrder | tblPhysicalCardRequest | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblPhysicalCardRequest | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPhysicalCardRequest | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPhysicalCardRequest | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblIdempotencyKey | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblTicketRecommendation | TransitAccountId | 1 - 0..* | có |
| tblPassenger | tblTicketRecommendation | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblAiModelRegistry | tblTicketRecommendation | ModelId | 1 - 0..* | có |
| tblTicketProduct | tblTicketRecommendation | RecommendedProductId | 1 - 0..* | có |
| tblUserAccount | tblTicketRecommendation | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTicketRecommendation | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassengerTicket | tblPassAllocation | PassengerTicketId | 1 - 0..* | có |
| tblSettlementRun | tblPassAllocation | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassAllocation | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPassAllocation | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassAllocation | tblPassAllocationLine | PassAllocationId | 1 - 0..* | có |
| tblRoute | tblPassAllocationLine | RouteId | 1 - 0..* | có |
| tblOrganization | tblPassAllocationLine | OrganizationId | 1 - 0..* | có |
| tblTransitAccount | tblWalletPin | TransitAccountId | 1 - 0..* | có |
| tblUserAccount | tblLegalDocument | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblLegalDocument | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblAiModelRegistry | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblAiModelRegistry | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassenger | tblConcessionRefundReceipt | PassengerId | 1 - 0..* | có |
| tblTransitAccount | tblConcessionRefundReceipt | TransitAccountId | 1 - 0..* | có |
| tblPassengerEntitlement | tblConcessionRefundReceipt | PassengerEntitlementId | 1 - 0..* | có |
| tblUserAccount | tblConcessionRefundReceipt | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblConcessionRefundReceipt | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblConcessionRefundReceipt | tblConcessionRefundLine | ConcessionRefundReceiptId | 1 - 0..* | có |
| tblPassengerEntitlement | tblConcessionRefundLine | PassengerEntitlementId | 1 - 0..* | có |
| tblPassengerTicket | tblConcessionRefundLine | PassengerTicketId | 1 - 0..* | có |
| tblPayment | tblConcessionRefundLine | PaymentId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblConcessionRefundLine | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblConcessionRefundLine | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblOrganization | tblOrganization | ParentOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblOrganization | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblOrganization | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRoute | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRoute | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblRoute | tblRouteOperator | RouteId | 1 - 0..* | có |
| tblOrganization | tblRouteOperator | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblRouteOperator | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRouteOperator | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblRoute | tblRouteVariant | RouteId | 1 - 0..* | có |
| tblUserAccount | tblRouteVariant | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRouteVariant | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblStop | tblStop | ParentStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblStop | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblStop | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblRouteVariant | tblRouteVariantStop | RouteVariantId | 1 - 0..* | có |
| tblStop | tblRouteVariantStop | StopId | 1 - 0..* | có |
| tblUserAccount | tblRouteVariantStop | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRouteVariantStop | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblOrganization | tblAfcDevice | OrganizationId | 1 - 0..* | có |
| tblStop | tblAfcDevice | StopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblVehicle | tblAfcDevice | VehicleId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAfcDevice | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblAfcDevice | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblFareMedium | tblTapEvent | FareMediumId | 1 - 0..* | có |
| tblTransitAccount | tblTapEvent | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblTapEvent | PresentedTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTapEvent | StopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRouteVariant | tblTapEvent | RouteVariantId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblRide | FareMediumId | 1 - 0..* | có |
| tblTransitAccount | tblRide | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblRide | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblRide | PassengerTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblRide | RouteId | 1 - 0..* | có |
| tblRouteVariant | tblRide | RouteVariantId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblRide | OrganizationId | 1 - 0..* | có |
| tblStop | tblRide | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblRide | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareRule | tblRide | FareRuleId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblVehicle | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblVehicle | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblVehicle | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblVehicle | tblVehicleAssignment | VehicleId | 1 - 0..* | có |
| tblRouteVariant | tblVehicleAssignment | RouteVariantId | 1 - 0..* | có |
| tblStaff | tblVehicleAssignment | DriverStaffId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTransportMode | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTransportMode | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTimetableNotice | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTimetableNotice | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblTimetableNotice | tblRouteServiceWindow | TimetableNoticeId | 1 - 0..* | có |
| tblUserAccount | tblRouteServiceWindow | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRouteServiceWindow | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblRouteServiceWindow | tblTerminalDeparture | RouteServiceWindowId | 1 - 0..* | có |
| tblUserAccount | tblTerminalDeparture | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblTerminalDeparture | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblMetroLineSnapshot | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblMetroLineSnapshot | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblMetroLineSnapshot | tblMetroStationSnapshot | MetroLineSnapshotId | 1 - 0..* | có |
| tblUserAccount | tblMetroStationSnapshot | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblMetroStationSnapshot | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblMetroStationSnapshot | tblMetroStationDeparture | MetroStationSnapshotId | 1 - 0..* | có |
| tblUserAccount | tblMetroStationDeparture | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblMetroStationDeparture | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblRouteServiceWindow | tblPublishedRouteStop | RouteServiceWindowId | 1 - 0..* | có |
| tblUserAccount | tblPublishedRouteStop | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPublishedRouteStop | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
