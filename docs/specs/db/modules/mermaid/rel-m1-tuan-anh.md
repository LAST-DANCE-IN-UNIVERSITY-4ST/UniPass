| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblTransportMode | tblFareRule | ModeId | 1 - 0..* | có |
| tblLegalDocument | tblFareRule | LegalDocumentId | 1 - 0..* | có |
| tblUserAccount | tblFareRule | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblFareRule | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTicketProduct | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTicketProduct | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTicketProduct | tblTicketPrice | TicketProductId | 1 - 0..* | có |
| tblLegalDocument | tblTicketPrice | LegalDocumentId | 1 - 0..* | có |
| tblUserAccount | tblTicketPrice | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTicketPrice | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassenger | tblTransitAccount | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTransitAccount | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTransitAccount | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTransitAccount | tblAccountBalance | TransitAccountId | 1 - 0..* | có |
| tblTransitAccount | tblFareMedium | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblFareMedium | IssuedByOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFareMedium | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblFareMedium | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTransitAccount | tblLedgerEntry | TransitAccountId | 1 - 0..* | có |
| tblTicketOrder | tblLedgerEntry | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPayment | tblLedgerEntry | PaymentId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblTicketOrder | BuyerTransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblTicketOrder | HolderPassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStaff | tblTicketOrder | SoldByStaffId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTicketOrder | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTicketOrder | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTicketOrder | tblTicketOrderLine | TicketOrderId | 1 - 0..* | có |
| tblTicketProduct | tblTicketOrderLine | TicketProductId | 1 - 0..* | có |
| tblTicketPrice | tblTicketOrderLine | TicketPriceId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblTicketOrderLine | ScopeRouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTicketOrderLine | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblTicketOrderLine | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerEntitlement | tblTicketOrderLine | PassengerEntitlementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblTicketOrderLine | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTicketOrderLine | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTicketOrderLine | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTicketOrderLine | tblPassengerTicket | TicketOrderLineId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTicketProduct | tblPassengerTicket | TicketProductId | 1 - 0..* | có |
| tblTransitAccount | tblPassengerTicket | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblPassengerTicket | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblPassengerTicket | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblRoute | tblPassengerTicket | ScopeRouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblPassengerTicket | OriginStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblStop | tblPassengerTicket | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerTicket | tblPassengerTicket | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerTicket | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassengerTicket | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTicketOrder | tblPayment | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblPayment | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblPayment | CollectedByOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPayment | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPayment | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassenger | tblPhysicalCardRequest | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassengerEntitlement | tblPhysicalCardRequest | PassengerEntitlementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTicketOrder | tblPhysicalCardRequest | TicketOrderId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblFareMedium | tblPhysicalCardRequest | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPhysicalCardRequest | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPhysicalCardRequest | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblIdempotencyKey | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblTicketRecommendation | TransitAccountId | 1 - 0..* | có |
| tblPassenger | tblTicketRecommendation | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblAiModelRegistry | tblTicketRecommendation | ModelId | 1 - 0..* | có |
| tblTicketProduct | tblTicketRecommendation | RecommendedProductId | 1 - 0..* | có |
| tblUserAccount | tblTicketRecommendation | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTicketRecommendation | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassengerTicket | tblPassAllocation | PassengerTicketId | 1 - 0..* | có |
| tblSettlementRun | tblPassAllocation | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassAllocation | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassAllocation | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassAllocation | tblPassAllocationLine | PassAllocationId | 1 - 0..* | có |
| tblRoute | tblPassAllocationLine | RouteId | 1 - 0..* | có |
| tblOrganization | tblPassAllocationLine | OrganizationId | 1 - 0..* | có |
| tblTransitAccount | tblWalletPin | TransitAccountId | 1 - 0..* | có |
| tblUserAccount | tblLegalDocument | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblLegalDocument | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAiModelRegistry | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAiModelRegistry | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblAiModelRegistry | tblAiModelRegistry | ParentModelId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAiModelRegistry | TrainedBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAiModelRegistry | ApprovedBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassenger | tblConcessionRefundReceipt | PassengerId | 1 - 0..* | có |
| tblTransitAccount | tblConcessionRefundReceipt | TransitAccountId | 1 - 0..* | có |
| tblPassengerEntitlement | tblConcessionRefundReceipt | PassengerEntitlementId | 1 - 0..* | có |
| tblUserAccount | tblConcessionRefundReceipt | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblConcessionRefundReceipt | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblConcessionRefundReceipt | tblConcessionRefundLine | ConcessionRefundReceiptId | 1 - 0..* | có |
| tblPassengerEntitlement | tblConcessionRefundLine | PassengerEntitlementId | 1 - 0..* | có |
| tblPassengerTicket | tblConcessionRefundLine | PassengerTicketId | 1 - 0..* | có |
| tblPayment | tblConcessionRefundLine | PaymentId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblConcessionRefundLine | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblConcessionRefundLine | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblOrganization | tblOrganization | ParentOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblOrganization | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblOrganization | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRoute | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRoute | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblRoute | tblRouteOperator | RouteId | 1 - 0..* | có |
| tblOrganization | tblRouteOperator | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblRouteOperator | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRouteOperator | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblRoute | tblRouteVariant | RouteId | 1 - 0..* | có |
| tblUserAccount | tblRouteVariant | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRouteVariant | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblStop | tblStop | ParentStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblStop | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblStop | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblRouteVariant | tblRouteVariantStop | RouteVariantId | 1 - 0..* | có |
| tblStop | tblRouteVariantStop | StopId | 1 - 0..* | có |
| tblUserAccount | tblRouteVariantStop | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRouteVariantStop | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblOrganization | tblAfcDevice | OrganizationId | 1 - 0..* | có |
| tblStop | tblAfcDevice | StopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblVehicle | tblAfcDevice | VehicleId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAfcDevice | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAfcDevice | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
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
| tblUserAccount | tblVehicle | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblVehicle | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblVehicle | tblVehicleAssignment | VehicleId | 1 - 0..* | có |
| tblRouteVariant | tblVehicleAssignment | RouteVariantId | 1 - 0..* | có |
| tblStaff | tblVehicleAssignment | DriverStaffId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTransportMode | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTransportMode | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTimetableNotice | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTimetableNotice | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblTimetableNotice | tblRouteServiceWindow | TimetableNoticeId | 1 - 0..* | có |
| tblUserAccount | tblRouteServiceWindow | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRouteServiceWindow | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblRouteServiceWindow | tblTerminalDeparture | RouteServiceWindowId | 1 - 0..* | có |
| tblUserAccount | tblTerminalDeparture | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblTerminalDeparture | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblMetroLineSnapshot | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblMetroLineSnapshot | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblMetroLineSnapshot | tblMetroStationSnapshot | MetroLineSnapshotId | 1 - 0..* | có |
| tblUserAccount | tblMetroStationSnapshot | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblMetroStationSnapshot | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblMetroStationSnapshot | tblMetroStationDeparture | MetroStationSnapshotId | 1 - 0..* | có |
| tblUserAccount | tblMetroStationDeparture | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblMetroStationDeparture | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblRouteServiceWindow | tblPublishedRouteStop | RouteServiceWindowId | 1 - 0..* | có |
| tblUserAccount | tblPublishedRouteStop | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPublishedRouteStop | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblFareMedium | tblFraudAlert | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblFraudAlert | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFraudAlert | ReviewedBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblFraudAlert | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblFraudAlert | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblFraudAlert | tblFraudAlertRide | FraudAlertId | 1 - 0..* | có |
| tblRide | tblFraudAlertRide | RideId | 1 - 0..* | có |
| tblRide | tblFraudAlertRide | RideBusinessDate | 1 - 0..* | có |
| tblUserAccount | tblFraudAlertRide | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblFraudAlertRide | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblAiModelRegistry | tblAiFeatureSnapshot | ModelId | 1 - 0..* | có |
| tblUserAccount | tblAiFeatureSnapshot | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAiFeatureSnapshot | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblFraudAlert | tblAiLabel | FraudAlertId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAiLabel | LabeledBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAiLabel | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblAiLabel | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
