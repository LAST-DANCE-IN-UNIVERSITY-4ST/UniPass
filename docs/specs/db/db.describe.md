## cls-01-nguoi-dung-phan-quyen (class): Lop thuc the Người dùng và phân quyền
- association: RolePermission (0..*) -> Role (1)
- association: RolePermission (0..*) -> Permission (1)
- association: UserRole (0..*) -> UserAccount (1)
- association: UserRole (0..*) -> Role (1)
- association: UserRole (0..*) -> Organization (0..1)
- association: UserRole (0..*) -> UserAccount (1)
- association: Staff (0..*) -> UserAccount (1)
- association: Staff (0..*) -> Organization (1)
- association: MfaFactor (0..*) -> UserAccount (1)
- association: Organization (0..*) -> Organization (0..1)

## cls-02-mang-luoi-thiet-bi (class): Lop thuc the Mạng lưới tuyến, điểm dừng và thiết bị
- association: RouteOperator (0..*) -> Route (1)
- association: RouteOperator (0..*) -> Organization (1)
- association: RouteVariant (0..*) -> Route (1)
- association: Stop (0..*) -> Stop (0..1)
- association: RouteVariantStop (0..*) -> RouteVariant (1)
- association: RouteVariantStop (0..*) -> Stop (1)
- association: AfcDevice (0..*) -> Organization (1)
- association: AfcDevice (0..*) -> Stop (0..1)
- association: AfcDevice (0..*) -> Vehicle (0..1)
- association: Vehicle (0..*) -> Organization (1)
- association: VehicleAssignment (0..*) -> Vehicle (1)
- association: VehicleAssignment (0..*) -> RouteVariant (1)
- association: Organization (0..*) -> Organization (0..1)

## cls-03-lich-chay-cong-bo (class): Lop thuc the Lịch chạy đã công bố
- association: RouteServiceWindow (0..*) -> TimetableNotice (1)
- association: TerminalDeparture (0..*) -> RouteServiceWindow (1)
- association: MetroStationSnapshot (0..*) -> MetroLineSnapshot (1)
- association: MetroStationDeparture (0..*) -> MetroStationSnapshot (1)
- association: PublishedRouteStop (0..*) -> RouteServiceWindow (1)
- association: Stop (0..*) -> Stop (0..1)

## cls-04-hanh-khach-uu-dai (class): Lop thuc the Hành khách, căn cước và ưu đãi
- association: Passenger (0..*) -> UserAccount (0..1)
- association: PassengerIdentity (0..*) -> Passenger (1)
- association: PassengerIdentity (0..*) -> UserAccount (0..1)
- association: PassengerEntitlement (0..*) -> Passenger (1)
- association: PassengerEntitlement (0..*) -> EntitlementType (1)
- association: EntitlementEvidence (0..*) -> PassengerEntitlement (1)

## cls-05-vi-the-thanh-toan (class): Lop thuc the Ví, thẻ và thanh toán
- association: TransitAccount (0..*) -> Passenger (0..1)
- association: AccountBalance (0..*) -> TransitAccount (1)
- association: WalletPin (0..*) -> TransitAccount (1)
- association: FareMedium (0..*) -> TransitAccount (0..1)
- association: PhysicalCardRequest (0..*) -> Passenger (0..1)
- association: PhysicalCardRequest (0..*) -> FareMedium (0..1)
- association: Payment (0..*) -> TransitAccount (0..1)
- association: LedgerEntry (0..*) -> TransitAccount (1)
- association: LedgerEntry (0..*) -> Payment (0..1)

## cls-06-gia-ve-ban-ve (class): Lop thuc the Giá vé và bán vé thời gian
- association: FareRule (0..*) -> TransportMode (1)
- association: FareRule (0..*) -> LegalDocument (1)
- association: TicketPrice (0..*) -> TicketProduct (1)
- association: TicketPrice (0..*) -> LegalDocument (1)
- association: TicketOrderLine (0..*) -> TicketOrder (1)
- association: TicketOrderLine (0..*) -> TicketProduct (1)
- association: TicketOrderLine (0..*) -> TicketPrice (0..1)
- association: TicketOrderLine (0..*) -> PassengerTicket (0..1)
- association: PassengerTicket (0..*) -> TicketOrderLine (0..1)
- association: PassengerTicket (0..*) -> TicketProduct (1)
- association: PassengerTicket (0..*) -> PassengerTicket (0..1)
- association: ConcessionRefundLine (0..*) -> ConcessionRefundReceipt (1)
- association: ConcessionRefundLine (0..*) -> PassengerTicket (1)

## cls-07-quet-the-chuyen-di (class): Lop thuc the Quẹt thẻ và chuyến đi
- association: TapEvent (0..*) -> FareMedium (1)
- association: TapEvent (0..*) -> Stop (0..1)
- association: TapEvent (0..*) -> RouteVariant (0..1)
- association: Ride (0..*) -> FareMedium (1)
- association: Ride (0..*) -> Route (1)
- association: Ride (0..*) -> RouteVariant (0..1)
- association: Ride (0..*) -> Stop (0..1)
- association: Ride (0..*) -> Stop (0..1)
- association: AfcDevice (0..*) -> Stop (0..1)
- association: Stop (0..*) -> Stop (0..1)
- association: RouteVariant (0..*) -> Route (1)

## cls-08-phan-bo-bu-tru (class): Lop thuc the Phân bổ doanh thu và bù trừ
- association: PassAllocation (0..*) -> PassengerTicket (1)
- association: PassAllocation (0..*) -> SettlementRun (0..1)
- association: PassAllocationLine (0..*) -> PassAllocation (1)
- association: SettlementRun (0..*) -> SettlementRun (0..1)
- association: SettlementLine (0..*) -> SettlementRun (1)
- association: SettlementLine (0..*) -> OperatorStatement (0..1)
- association: SettlementLine (0..*) -> PassAllocation (0..1)
- association: OperatorStatement (0..*) -> SettlementRun (1)
- association: SettlementApproval (0..*) -> SettlementRun (1)
- association: SettlementApproval (0..*) -> ApprovalPolicy (1)
- association: SettlementApproval (0..*) -> ApprovalPolicy (1)
- association: StatementEvidence (0..*) -> OperatorStatement (0..1)
- association: StatementEvidence (0..*) -> SettlementRun (0..1)
- association: StatementEvidence (0..*) -> SettlementApproval (0..1)
- association: PassengerTicket (0..*) -> PassengerTicket (0..1)

## cls-09-thong-bao-nhat-ky (class): Lop thuc the Thông báo và nhật ký hệ thống
- association: Notification (0..*) -> NotificationTemplate (1)
- association: Notification (0..*) -> Passenger (0..1)
- association: NotificationPreference (0..*) -> Passenger (1)

## erd-01-nguoi-dung-phan-quyen (erd): ERD Người dùng và phân quyền
- Một bản ghi của tblRole có nhiều bản ghi của tblRolePermission; mỗi bản ghi của tblRolePermission thuộc một tblRole
- Một bản ghi của tblPermission có nhiều bản ghi của tblRolePermission; mỗi bản ghi của tblRolePermission thuộc một tblPermission
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblUserRole; mỗi bản ghi của tblUserRole thuộc một tblUserAccount
- Một bản ghi của tblRole có nhiều bản ghi của tblUserRole; mỗi bản ghi của tblUserRole thuộc một tblRole
- Một bản ghi của tblOrganization có nhiều bản ghi của tblUserRole; mỗi bản ghi của tblUserRole thuộc một tblOrganization
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblStaff; mỗi bản ghi của tblStaff thuộc một tblUserAccount
- Một bản ghi của tblOrganization có nhiều bản ghi của tblStaff; mỗi bản ghi của tblStaff thuộc một tblOrganization
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblMfaFactor; mỗi bản ghi của tblMfaFactor thuộc một tblUserAccount
- Một bản ghi của tblOrganization có nhiều bản ghi của tblOrganization; mỗi bản ghi của tblOrganization thuộc một tblOrganization

## erd-02-mang-luoi-thiet-bi (erd): ERD Mạng lưới tuyến, điểm dừng và thiết bị
- Một bản ghi của tblRoute có nhiều bản ghi của tblRouteOperator; mỗi bản ghi của tblRouteOperator thuộc một tblRoute
- Một bản ghi của tblOrganization có nhiều bản ghi của tblRouteOperator; mỗi bản ghi của tblRouteOperator thuộc một tblOrganization
- Một bản ghi của tblRoute có nhiều bản ghi của tblRouteVariant; mỗi bản ghi của tblRouteVariant thuộc một tblRoute
- Một bản ghi của tblStop có nhiều bản ghi của tblStop; mỗi bản ghi của tblStop thuộc một tblStop
- Một bản ghi của tblRouteVariant có nhiều bản ghi của tblRouteVariantStop; mỗi bản ghi của tblRouteVariantStop thuộc một tblRouteVariant
- Một bản ghi của tblStop có nhiều bản ghi của tblRouteVariantStop; mỗi bản ghi của tblRouteVariantStop thuộc một tblStop
- Một bản ghi của tblOrganization có nhiều bản ghi của tblAfcDevice; mỗi bản ghi của tblAfcDevice thuộc một tblOrganization
- Một bản ghi của tblStop có nhiều bản ghi của tblAfcDevice; mỗi bản ghi của tblAfcDevice thuộc một tblStop
- Một bản ghi của tblVehicle có nhiều bản ghi của tblAfcDevice; mỗi bản ghi của tblAfcDevice thuộc một tblVehicle
- Một bản ghi của tblOrganization có nhiều bản ghi của tblVehicle; mỗi bản ghi của tblVehicle thuộc một tblOrganization
- Một bản ghi của tblVehicle có nhiều bản ghi của tblVehicleAssignment; mỗi bản ghi của tblVehicleAssignment thuộc một tblVehicle
- Một bản ghi của tblRouteVariant có nhiều bản ghi của tblVehicleAssignment; mỗi bản ghi của tblVehicleAssignment thuộc một tblRouteVariant
- Một bản ghi của tblOrganization có nhiều bản ghi của tblOrganization; mỗi bản ghi của tblOrganization thuộc một tblOrganization

## erd-03-lich-chay-cong-bo (erd): ERD Lịch chạy đã công bố
- Một bản ghi của tblTimetableNotice có nhiều bản ghi của tblRouteServiceWindow; mỗi bản ghi của tblRouteServiceWindow thuộc một tblTimetableNotice
- Một bản ghi của tblRouteServiceWindow có nhiều bản ghi của tblTerminalDeparture; mỗi bản ghi của tblTerminalDeparture thuộc một tblRouteServiceWindow
- Một bản ghi của tblMetroLineSnapshot có nhiều bản ghi của tblMetroStationSnapshot; mỗi bản ghi của tblMetroStationSnapshot thuộc một tblMetroLineSnapshot
- Một bản ghi của tblMetroStationSnapshot có nhiều bản ghi của tblMetroStationDeparture; mỗi bản ghi của tblMetroStationDeparture thuộc một tblMetroStationSnapshot
- Một bản ghi của tblRouteServiceWindow có nhiều bản ghi của tblPublishedRouteStop; mỗi bản ghi của tblPublishedRouteStop thuộc một tblRouteServiceWindow
- Một bản ghi của tblStop có nhiều bản ghi của tblStop; mỗi bản ghi của tblStop thuộc một tblStop

## erd-04-hanh-khach-uu-dai (erd): ERD Hành khách, căn cước và ưu đãi
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblPassenger; mỗi bản ghi của tblPassenger thuộc một tblUserAccount
- Một bản ghi của tblPassenger có nhiều bản ghi của tblPassengerIdentity; mỗi bản ghi của tblPassengerIdentity thuộc một tblPassenger
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblPassengerIdentity; mỗi bản ghi của tblPassengerIdentity thuộc một tblUserAccount
- Một bản ghi của tblPassenger có nhiều bản ghi của tblPassengerEntitlement; mỗi bản ghi của tblPassengerEntitlement thuộc một tblPassenger
- Một bản ghi của tblEntitlementType có nhiều bản ghi của tblPassengerEntitlement; mỗi bản ghi của tblPassengerEntitlement thuộc một tblEntitlementType
- Một bản ghi của tblPassengerEntitlement có nhiều bản ghi của tblEntitlementEvidence; mỗi bản ghi của tblEntitlementEvidence thuộc một tblPassengerEntitlement

## erd-05-vi-the-thanh-toan (erd): ERD Ví, thẻ và thanh toán
- Một bản ghi của tblPassenger có nhiều bản ghi của tblTransitAccount; mỗi bản ghi của tblTransitAccount thuộc một tblPassenger
- Một bản ghi của tblTransitAccount có nhiều bản ghi của tblAccountBalance; mỗi bản ghi của tblAccountBalance thuộc một tblTransitAccount
- Một bản ghi của tblTransitAccount có nhiều bản ghi của tblWalletPin; mỗi bản ghi của tblWalletPin thuộc một tblTransitAccount
- Một bản ghi của tblTransitAccount có nhiều bản ghi của tblFareMedium; mỗi bản ghi của tblFareMedium thuộc một tblTransitAccount
- Một bản ghi của tblPassenger có nhiều bản ghi của tblPhysicalCardRequest; mỗi bản ghi của tblPhysicalCardRequest thuộc một tblPassenger
- Một bản ghi của tblFareMedium có nhiều bản ghi của tblPhysicalCardRequest; mỗi bản ghi của tblPhysicalCardRequest thuộc một tblFareMedium
- Một bản ghi của tblTransitAccount có nhiều bản ghi của tblPayment; mỗi bản ghi của tblPayment thuộc một tblTransitAccount
- Một bản ghi của tblTransitAccount có nhiều bản ghi của tblLedgerEntry; mỗi bản ghi của tblLedgerEntry thuộc một tblTransitAccount
- Một bản ghi của tblPayment có nhiều bản ghi của tblLedgerEntry; mỗi bản ghi của tblLedgerEntry thuộc một tblPayment

## erd-06-gia-ve-ban-ve (erd): ERD Giá vé và bán vé thời gian
- Một bản ghi của tblTransportMode có nhiều bản ghi của tblFareRule; mỗi bản ghi của tblFareRule thuộc một tblTransportMode
- Một bản ghi của tblLegalDocument có nhiều bản ghi của tblFareRule; mỗi bản ghi của tblFareRule thuộc một tblLegalDocument
- Một bản ghi của tblTicketProduct có nhiều bản ghi của tblTicketPrice; mỗi bản ghi của tblTicketPrice thuộc một tblTicketProduct
- Một bản ghi của tblLegalDocument có nhiều bản ghi của tblTicketPrice; mỗi bản ghi của tblTicketPrice thuộc một tblLegalDocument
- Một bản ghi của tblTicketOrder có nhiều bản ghi của tblTicketOrderLine; mỗi bản ghi của tblTicketOrderLine thuộc một tblTicketOrder
- Một bản ghi của tblTicketProduct có nhiều bản ghi của tblTicketOrderLine; mỗi bản ghi của tblTicketOrderLine thuộc một tblTicketProduct
- Một bản ghi của tblTicketPrice có nhiều bản ghi của tblTicketOrderLine; mỗi bản ghi của tblTicketOrderLine thuộc một tblTicketPrice
- Một bản ghi của tblPassengerTicket có nhiều bản ghi của tblTicketOrderLine; mỗi bản ghi của tblTicketOrderLine thuộc một tblPassengerTicket
- Một bản ghi của tblTicketOrderLine có nhiều bản ghi của tblPassengerTicket; mỗi bản ghi của tblPassengerTicket thuộc một tblTicketOrderLine
- Một bản ghi của tblTicketProduct có nhiều bản ghi của tblPassengerTicket; mỗi bản ghi của tblPassengerTicket thuộc một tblTicketProduct
- Một bản ghi của tblPassengerTicket có nhiều bản ghi của tblPassengerTicket; mỗi bản ghi của tblPassengerTicket thuộc một tblPassengerTicket
- Một bản ghi của tblConcessionRefundReceipt có nhiều bản ghi của tblConcessionRefundLine; mỗi bản ghi của tblConcessionRefundLine thuộc một tblConcessionRefundReceipt
- Một bản ghi của tblPassengerTicket có nhiều bản ghi của tblConcessionRefundLine; mỗi bản ghi của tblConcessionRefundLine thuộc một tblPassengerTicket

## erd-07-quet-the-chuyen-di (erd): ERD Quẹt thẻ và chuyến đi
- Một bản ghi của tblFareMedium có nhiều bản ghi của tblTapEvent; mỗi bản ghi của tblTapEvent thuộc một tblFareMedium
- Một bản ghi của tblStop có nhiều bản ghi của tblTapEvent; mỗi bản ghi của tblTapEvent thuộc một tblStop
- Một bản ghi của tblRouteVariant có nhiều bản ghi của tblTapEvent; mỗi bản ghi của tblTapEvent thuộc một tblRouteVariant
- Một bản ghi của tblFareMedium có nhiều bản ghi của tblRide; mỗi bản ghi của tblRide thuộc một tblFareMedium
- Một bản ghi của tblRoute có nhiều bản ghi của tblRide; mỗi bản ghi của tblRide thuộc một tblRoute
- Một bản ghi của tblRouteVariant có nhiều bản ghi của tblRide; mỗi bản ghi của tblRide thuộc một tblRouteVariant
- Một bản ghi của tblStop có nhiều bản ghi của tblRide; mỗi bản ghi của tblRide thuộc một tblStop
- Một bản ghi của tblStop có nhiều bản ghi của tblAfcDevice; mỗi bản ghi của tblAfcDevice thuộc một tblStop
- Một bản ghi của tblStop có nhiều bản ghi của tblStop; mỗi bản ghi của tblStop thuộc một tblStop
- Một bản ghi của tblRoute có nhiều bản ghi của tblRouteVariant; mỗi bản ghi của tblRouteVariant thuộc một tblRoute

## erd-08-phan-bo-bu-tru (erd): ERD Phân bổ doanh thu và bù trừ
- Một bản ghi của tblPassengerTicket có nhiều bản ghi của tblPassAllocation; mỗi bản ghi của tblPassAllocation thuộc một tblPassengerTicket
- Một bản ghi của tblSettlementRun có nhiều bản ghi của tblPassAllocation; mỗi bản ghi của tblPassAllocation thuộc một tblSettlementRun
- Một bản ghi của tblPassAllocation có nhiều bản ghi của tblPassAllocationLine; mỗi bản ghi của tblPassAllocationLine thuộc một tblPassAllocation
- Một bản ghi của tblSettlementRun có nhiều bản ghi của tblSettlementRun; mỗi bản ghi của tblSettlementRun thuộc một tblSettlementRun
- Một bản ghi của tblSettlementRun có nhiều bản ghi của tblSettlementLine; mỗi bản ghi của tblSettlementLine thuộc một tblSettlementRun
- Một bản ghi của tblOperatorStatement có nhiều bản ghi của tblSettlementLine; mỗi bản ghi của tblSettlementLine thuộc một tblOperatorStatement
- Một bản ghi của tblPassAllocation có nhiều bản ghi của tblSettlementLine; mỗi bản ghi của tblSettlementLine thuộc một tblPassAllocation
- Một bản ghi của tblSettlementRun có nhiều bản ghi của tblOperatorStatement; mỗi bản ghi của tblOperatorStatement thuộc một tblSettlementRun
- Một bản ghi của tblSettlementRun có nhiều bản ghi của tblSettlementApproval; mỗi bản ghi của tblSettlementApproval thuộc một tblSettlementRun
- Một bản ghi của tblApprovalPolicy có nhiều bản ghi của tblSettlementApproval; mỗi bản ghi của tblSettlementApproval thuộc một tblApprovalPolicy
- Một bản ghi của tblOperatorStatement có nhiều bản ghi của tblStatementEvidence; mỗi bản ghi của tblStatementEvidence thuộc một tblOperatorStatement
- Một bản ghi của tblSettlementRun có nhiều bản ghi của tblStatementEvidence; mỗi bản ghi của tblStatementEvidence thuộc một tblSettlementRun
- Một bản ghi của tblSettlementApproval có nhiều bản ghi của tblStatementEvidence; mỗi bản ghi của tblStatementEvidence thuộc một tblSettlementApproval
- Một bản ghi của tblPassengerTicket có nhiều bản ghi của tblPassengerTicket; mỗi bản ghi của tblPassengerTicket thuộc một tblPassengerTicket

## erd-09-thong-bao-nhat-ky (erd): ERD Thông báo và nhật ký hệ thống
- Một bản ghi của tblNotificationTemplate có nhiều bản ghi của tblNotification; mỗi bản ghi của tblNotification thuộc một tblNotificationTemplate
- Một bản ghi của tblPassenger có nhiều bản ghi của tblNotification; mỗi bản ghi của tblNotification thuộc một tblPassenger
- Một bản ghi của tblPassenger có nhiều bản ghi của tblNotificationPreference; mỗi bản ghi của tblNotificationPreference thuộc một tblPassenger

