Cơ sở dữ liệu của UniPass chạy trên PostgreSQL 16, mọi thay đổi cấu trúc là một tệp đánh số của Flyway. Phần nghiệp vụ gồm 61 bảng chia thành chín nhóm. Biểu đồ của từng nhóm được sinh trực tiếp từ các tệp Flyway nên bảng, thuộc tính, khóa và kiểu dữ liệu khớp với cơ sở dữ liệu thật. Trong biểu đồ, PK là khóa chính, FK là khóa ngoại, UK là cột duy nhất và "NULL" là cột được để trống.

Dưới mỗi biểu đồ, mỗi bảng là một dòng gồm tên bảng và các thuộc tính. Khóa chính và cột duy nhất có chỉ mục tự động. Một bảng chỉ được liệt kê ở nhóm đầu tiên chứa nó, các nhóm sau chỉ vẽ lại để nối quan hệ. Năm cột CreatedAt, CreatedBy, UpdatedAt, UpdatedBy và RowVersion có ở mọi bảng nên không liệt kê lại.

**● Nhóm bảng: Người dùng và phân quyền**

Nhóm này giữ tài khoản đăng nhập, vai trò, quyền và hồ sơ nhân viên. Một tài khoản có nhiều vai trò và một vai trò có nhiều quyền, nên hai quan hệ nhiều nhiều được tách qua bảng nối. Bảng tổ chức có thể lồng nhau để biểu diễn đơn vị cấp trên và đơn vị trực thuộc.

Hình 2.61. Biểu đồ thiết kế cơ sở dữ liệu nhóm người dùng và phân quyền

- tblUserAccount: UserAccountId (PK), UserType, LoginIdentifier (UK), PasswordHash, Status, FailedLoginCount, LockedUntil, LastLoginAt, PasswordChangedAt, MustChangePassword.
- tblRole: RoleId (PK), RoleCode (UK), RoleName, RoleScopeType, DataScope, IsSystemRole, PermissionsUpdatedAt.
- tblPermission: PermissionId (PK), PermissionCode (UK), ResourceCode, ActionCode, IsSensitive, Description.
- tblRolePermission: RoleId (PK, FK → tblRole), PermissionId (PK, FK → tblPermission), GrantedAt.
- tblUserRole: UserRoleId (PK), UserAccountId (FK → tblUserAccount), RoleId (FK → tblRole), OrganizationId (FK → tblOrganization), ValidFrom, ValidTo, GrantedBy (FK → tblUserAccount), Reason.
- tblStaff: StaffId (PK, FK → tblUserAccount), OrganizationId (FK → tblOrganization), StaffCode (UK), FullName, Email, PhoneNumber, JobTitle, IsActive.
- tblMfaFactor: MfaFactorId (PK), UserAccountId (FK → tblUserAccount), FactorType, SecretEnc, Destination, IsVerified, OtpPurpose, OtpHash, OtpExpiresAt, OtpFailedCount, OtpSentAt, OtpSendCount, OtpSendWindowStartAt.
- tblOrganization: OrganizationId (PK), OrganizationCode (UK), OrganizationName, OrganizationType, ParentOrganizationId (FK → tblOrganization), TaxCode, IsSettlementParty, IsActive.

**● Nhóm bảng: Mạng lưới tuyến, điểm dừng và thiết bị**

Nhóm này giữ mạng lưới: tuyến, nhà vận hành của tuyến, biến thể lộ trình, điểm dừng, thứ tự điểm dừng kèm cự ly cộng dồn, thiết bị soát vé, xe và ca xe. Cự ly luôn là số nguyên mét và lấy từ cự ly cộng dồn trên biến thể, không tính theo đường chim bay.

Hình 2.62. Biểu đồ thiết kế cơ sở dữ liệu nhóm mạng lưới tuyến, điểm dừng và thiết bị

- tblTransportMode: ModeId (PK), ModeCode (UK), ModeName.
- tblRoute: RouteId (PK), RouteCode (UK), RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, ClosedDate, Status.
- tblRouteOperator: RouteId (PK, FK → tblRoute), OrganizationId (PK, FK → tblOrganization), ValidFrom (PK), ValidTo, ShareRatio, OperatorRole.
- tblRouteVariant: RouteVariantId (PK), RouteId (FK → tblRoute), DirectionCode, VariantName, Version, TotalDistanceM, ValidFrom, ValidTo.
- tblStop: StopId (PK), StopCode (UK), StopName, StopKind, ParentStopId (FK → tblStop), Latitude, Longitude, ZoneCode, Status.
- tblRouteVariantStop: RouteVariantId (PK, FK → tblRouteVariant), SeqNo (PK), StopId (FK → tblStop), CumulativeDistanceM, IsTerminal.
- tblAfcDevice: DeviceId (PK), DeviceSerial (UK), DeviceType, OrganizationId (FK → tblOrganization), StopId (FK → tblStop), VehicleId (FK → tblVehicle), FirmwareVersion, ClockOffsetSeconds, LastHeartbeatAt, Status, DoorRole.
- tblVehicle: VehicleId (PK), PlateNo (UK), OrganizationId (FK → tblOrganization), ModeId, Status.
- tblVehicleAssignment: VehicleAssignmentId (PK), VehicleId (FK → tblVehicle), RouteVariantId (FK → tblRouteVariant), DriverStaffId (FK → tblStaff), DepartTime, StartAt, EndAt, EndReason, Source.

**● Nhóm bảng: Lịch chạy đã công bố**

Nhóm này lưu lịch chạy đã công bố: biểu đồ giờ xuất bến của xe buýt theo thông báo của Tổng công ty Vận tải Hà Nội và giờ tàu của metro chép từ trang của Hà Nội Metro. Lịch chỉ để tra cứu và gợi ý hành trình, không dùng để tính cước.

Hình 2.63. Biểu đồ thiết kế cơ sở dữ liệu nhóm lịch chạy đã công bố

- tblTimetableNotice: TimetableNoticeId (PK), NoticeCode (UK), NoticeNumber, OperatorName, Title, SourceUrl, PublishedOn, EffectiveFrom.
- tblRouteServiceWindow: RouteServiceWindowId (PK), TimetableNoticeId (FK → tblTimetableNotice), RouteCode, RouteName, TerminalAName, TerminalBName, HeadwayMinutes, TerminalAFirst, TerminalALast, TerminalBFirst, TerminalBLast, TripsPerDay, VehicleCount, TerminalALatitude, TerminalALongitude, TerminalBLatitude, TerminalBLongitude.
- tblTerminalDeparture: TerminalDepartureId (PK), RouteServiceWindowId (FK → tblRouteServiceWindow), DirectionCode, TerminalName, VehicleNo, DepartTime, SortOrder.
- tblMetroLineSnapshot: MetroLineSnapshotId (PK), LineCode (UK), LineName, OperatingHoursText, Status, SourceUrl, FetchedOn.
- tblMetroStationSnapshot: MetroStationSnapshotId (PK), MetroLineSnapshotId (FK → tblMetroLineSnapshot), StationSlug, StationName, SortOrder, Address, Latitude, Longitude, PublishedDistanceM, StationType, Status, HoursStart, HoursEnd, FrequencyText, FrequencyMin, FrequencyMax, HasParking, HasElevator, HasWc, HasWifi.
- tblMetroStationDeparture: MetroStationDepartureId (PK), MetroStationSnapshotId (FK → tblMetroStationSnapshot), DayType, DirectionCode, DepartTime, ArriveTime, DwellSeconds, OriginName, DestName, SortOrder.
- tblPublishedRouteStop: PublishedRouteStopId (PK), RouteServiceWindowId (FK → tblRouteServiceWindow), DirectionCode, SortOrder, StopName, Latitude, Longitude.

**● Nhóm bảng: Hành khách, căn cước và ưu đãi**

Nhóm này giữ hành khách, hồ sơ căn cước, danh mục đối tượng miễn giảm, hồ sơ miễn giảm và ảnh minh chứng. Một hành khách gắn với tối đa một tài khoản đăng nhập, và có thể có nhiều hồ sơ qua các thời kỳ.

Hình 2.64. Biểu đồ thiết kế cơ sở dữ liệu nhóm hành khách, căn cước và ưu đãi

- tblPassenger: PassengerId (PK), UserAccountId (FK → tblUserAccount), FullName, DateOfBirth, Gender, PhoneNumberEnc, PhoneHash, Email, VerificationLevel, Status, PreferredLanguage.
- tblPassengerIdentity: PassengerIdentityId (PK), PassengerId (FK → tblPassenger), IdentityType, IdNumberHash, IdNumberEnc, IdNumberLast4, IssuedDate, ExpiryDate, VerifiedAt, VerifiedMethod, VerifiedBy (FK → tblUserAccount), IsPrimary, PhotoStorageKey, PhotoSha256, ReviewStatus, RejectReason, PhotoBackStorageKey, PhotoBackSha256, IdFullName, IdDateOfBirth, IdPlaceOfOrigin.
- tblEntitlementType: EntitlementTypeId (PK), EntitlementCode (UK), EntitlementName, EntitlementClass, AutoDerivedFromDob, MinAgeYears, MaxAgeYears, RequiresEvidence, DefaultValidityMonths, LegalDocumentId.
- tblPassengerEntitlement: PassengerEntitlementId (PK), PassengerId (FK → tblPassenger), EntitlementTypeId (FK → tblEntitlementType), ApprovalStatus, ValidFrom, ValidTo, SourceChannel, IssuerName, IssuerReference, ReviewedBy (FK → tblStaff), ReviewedAt, RejectReason, DocumentExpiry, MatchNote.
- tblEntitlementEvidence: EvidenceId (PK), PassengerEntitlementId (FK → tblPassengerEntitlement), DocumentType, StorageKey, Sha256, UploadedAt, RetentionUntil.

**● Nhóm bảng: Ví, thẻ và thanh toán**

Nhóm này giữ ví và tiền: tài khoản đi lại, số dư, mã PIN đã băm, thẻ, khoản thanh toán và sổ cái. Sổ cái chỉ thêm, không sửa, và số dư luôn bằng tổng các dòng sổ cái. Mọi số tiền là số nguyên đồng.

Hình 2.65. Biểu đồ thiết kế cơ sở dữ liệu nhóm ví, thẻ và thanh toán

- tblTransitAccount: TransitAccountId (PK), PassengerId (FK → tblPassenger), AccountType, Status, OpenedAt, ClosedAt.
- tblAccountBalance: TransitAccountId (PK, FK → tblTransitAccount), BalanceVnd, OverdraftLimitVnd, LastLedgerEntryId.
- tblWalletPin: TransitAccountId (PK, FK → tblTransitAccount), PinHash, PinSetAt, FailedAttempts, LockedUntil.
- tblFareMedium: FareMediumId (PK), TransitAccountId (FK → tblTransitAccount), MediumType, TokenHash, TokenLast4, KeyRef, Status, IssuedAt, ExpiresAt, IssuedByOrganizationId (FK → tblOrganization), BlockedAt, BlockReason.
- tblPhysicalCardRequest: PhysicalCardRequestId (PK), RequestNo (UK), Channel, PassengerId (FK → tblPassenger), PhoneNumber, IdNumberHash, PhotoFrontKey, PhotoBackKey, PortraitKey, RequestedClass, PassengerEntitlementId (FK → tblPassengerEntitlement), DeliveryMethod, DeliveryAddress, TicketOrderId (FK → tblTicketOrder), Status, FareMediumId (FK → tblFareMedium), SubmittedAt, ActivatedAt.
- tblPayment: PaymentId (PK), TicketOrderId (FK → tblTicketOrder), TransitAccountId (FK → tblTransitAccount), Purpose, Method, Direction, AmountVnd, Status, ProviderCode, ProviderTxnId, ProviderPayload, CollectedByOrganizationId (FK → tblOrganization), SalesShiftId, PaidAt, FailureCode, FailureMessage, LedgerEntryId, LedgerBusinessDate.
- tblLedgerEntry: LedgerEntryId (PK), BusinessDate (PK), PostedAt, TransitAccountId (FK → tblTransitAccount), EntryType, Direction, AmountVnd, BalanceAfterVnd, RideId, RideBusinessDate, TicketOrderId (FK → tblTicketOrder), PaymentId (FK → tblPayment), RideAdjustmentId, ReversalOfLedgerEntryId, ReversalOfBusinessDate.
- tblIdempotencyKey: IdempotencyKey (PK), UserAccountId (FK → tblUserAccount), RequestHash, ResponseCode, ResponseBody, Status, ExpiresAt.

**● Nhóm bảng: Giá vé và bán vé thời gian**

Nhóm này giữ giá và việc bán vé: quy tắc giá, văn bản căn cứ, loại vé, giá vé, đơn mua, dòng đơn, vé của hành khách và hóa đơn hoàn tiền chênh lệch khi hồ sơ miễn giảm được duyệt sau lúc mua.

Hình 2.66. Biểu đồ thiết kế cơ sở dữ liệu nhóm giá vé và bán vé thời gian

- tblFareRule: FareRuleId (PK), FareRuleCode (UK), ModeId (FK → tblTransportMode), PaymentClass, BaseFareVnd, PerKmVnd, DistanceBasis, RoundingMode, RoundingUnitVnd, ValidDuring, LegalDocumentId (FK → tblLegalDocument), Status.
- tblLegalDocument: LegalDocumentId (PK), DocumentCode (UK), DocumentNo, Title, IssuingBody, SignedDate, EffectiveDate, DocumentStatus, FileKey.
- tblTicketProduct: TicketProductId (PK), ProductCode (UK), ProductGroup, CoverageScope, DurationUnit, DurationValue, ValidityDays, ActivationPolicy, RequiresScopeRoute, RequiresIdentifiedHolder, AllowsPriorityPrice, AllocationMethod, IsActive.
- tblTicketPrice: TicketPriceId (PK), TicketProductId (FK → tblTicketProduct), RiderClass, PriceVnd, ValidDuring, LegalDocumentId (FK → tblLegalDocument).
- tblTicketOrder: TicketOrderId (PK), OrderNo (UK), Channel, BuyerTransitAccountId (FK → tblTransitAccount), HolderPassengerId (FK → tblPassenger), SalesShiftId, SoldByStaffId (FK → tblStaff), Status, CurrencyCode, SubtotalVnd, DiscountVnd, TotalAmountVnd, PaidAmountVnd, PlacedAt, PaidAt, IssuedAt, CancelledAt, IdempotencyKey (UK), Note.
- tblTicketOrderLine: TicketOrderLineId (PK), TicketOrderId (FK → tblTicketOrder), LineNo, TicketProductId (FK → tblTicketProduct), TicketPriceId (FK → tblTicketPrice), RiderClassApplied, Quantity, UnitPriceVnd, LineAmountVnd, ScopeRouteId (FK → tblRoute), OriginStopId (FK → tblStop), DestinationStopId (FK → tblStop), PassengerEntitlementId (FK → tblPassengerEntitlement), SupplementOfTicketId (FK → tblPassengerTicket).
- tblPassengerTicket: PassengerTicketId (PK), TicketNo (UK), TicketOrderLineId (FK → tblTicketOrderLine), TicketProductId (FK → tblTicketProduct), TransitAccountId (FK → tblTransitAccount), PassengerId (FK → tblPassenger), FareMediumId (FK → tblFareMedium), RiderClassApplied, PricePaidVnd, ScopeRouteId (FK → tblRoute), OriginStopId (FK → tblStop), DestinationStopId (FK → tblStop), SupplementOfTicketId (FK → tblPassengerTicket), Status, PurchasedAt, ActivatedAt, ValidFrom, ValidTo, AllocationStatus, AllocationWindowStart, AllocationWindowEnd, LegalDocumentId, RefundedVnd, RefundEffectiveFrom.
- tblConcessionRefundReceipt: ConcessionRefundReceiptId (PK), ReceiptNo (UK), PassengerId (FK → tblPassenger), TransitAccountId (FK → tblTransitAccount), PassengerEntitlementId (FK → tblPassengerEntitlement, UK), TotalRefundVnd, BalanceAfterVnd, ApprovedAt, DeletedAt.
- tblConcessionRefundLine: ConcessionRefundLineId (PK), ConcessionRefundReceiptId (FK → tblConcessionRefundReceipt), PassengerEntitlementId (FK → tblPassengerEntitlement), PassengerTicketId (FK → tblPassengerTicket), PaymentId (FK → tblPayment), LineNo, StandardPriceVnd, ConcessionPriceVnd, DifferenceVnd, ValidityDays, RefundDays, EffectiveFrom, RefundVnd, DeletedAt.

**● Nhóm bảng: Quẹt thẻ và chuyến đi**

Nhóm này giữ lượt quẹt thẻ và chuyến đi. Mỗi lượt quẹt được ghi lại dù được chấp nhận hay bị từ chối, và chuyến đi được ghép từ lượt quẹt lên với lượt quẹt xuống. Chuyến chụp lại nhà vận hành của tuyến lúc đi.

Hình 2.67. Biểu đồ thiết kế cơ sở dữ liệu nhóm quẹt thẻ và chuyến đi

- tblTapAttempt: TapAttemptId (PK), BusinessDate, AttemptedAt, DeviceId, DeviceSeq, TapType, RouteId, StopId, FareMediumId, TransitAccountId, ResultCode, DenyReason.
- tblTapEvent: TapEventId (PK), BusinessDate (PK), DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType, FareMediumId (FK → tblFareMedium), TransitAccountId (FK → tblTransitAccount), PresentedTicketId (FK → tblPassengerTicket), StopId (FK → tblStop), RouteVariantId (FK → tblRouteVariant), VehicleId, ResultCode, DenyReason, RawEventId, RawReceivedDate, TripKey, IsRepeat.
- tblRide: RideId (PK), BusinessDate (PK), TapInId, TapInBusinessDate, TapOutId, TapOutBusinessDate, FareMediumId (FK → tblFareMedium), TransitAccountId (FK → tblTransitAccount), PassengerId (FK → tblPassenger), PassengerTicketId (FK → tblPassengerTicket), CoverageType, RouteId (FK → tblRoute), RouteVariantId (FK → tblRouteVariant), OrganizationId (FK → tblOrganization), ModeId, OriginStopId (FK → tblStop), DestinationStopId (FK → tblStop), BoardedAt, AlightedAt, DistanceM, DistanceSource, ExitInferred, FareRuleId (FK → tblFareRule), BaseFareVnd, PerKmVnd, PaymentClass, HeldAmountVnd, ReleasedAmountVnd, FareAmountVnd, FareWeightMilli, Status, FareStatus, LedgerEntryId, LedgerBusinessDate, MatchedAt, ChargedAt, MatchingVersion, TripKey.

**● Nhóm bảng: Phân bổ doanh thu và bù trừ**

Nhóm này giữ việc chia doanh thu vé thời gian cho các tuyến và kỳ bù trừ giữa các nhà vận hành: phân bổ, dòng phân bổ, kỳ bù trừ, sao kê, quyết định duyệt hai cấp, chính sách duyệt và tệp minh chứng.

Hình 2.68. Biểu đồ thiết kế cơ sở dữ liệu nhóm phân bổ doanh thu và bù trừ

- tblPassAllocation: PassAllocationId (PK), PassengerTicketId (FK → tblPassengerTicket), WindowStart, WindowEnd, IsProvisional, PricePaidVnd, TotalWeightMilli, FormulaVersion, AllocationBucket, Status, CalculatedAt, SettlementRunId (FK → tblSettlementRun).
- tblPassAllocationLine: PassAllocationLineId (PK), PassAllocationId (FK → tblPassAllocation), RouteId (FK → tblRoute), OrganizationId (FK → tblOrganization), ModeId, BoardingsCount, TotalDistanceM, BaseFareVndUsed, PerKmVndUsed, WeightMilli, AllocatedAmountVnd, RemainderRank.
- tblSettlementRun: SettlementRunId (PK), RunNo (UK), RunType, PeriodType, PeriodStart, PeriodEnd, RunVersion, AdjustsRunId (FK → tblSettlementRun), Status, InputDataHash, FormulaVersion, TotalGrossRevenueVnd, TotalCashCollectedVnd, TotalDeductionVnd, TotalNetPayableVnd, TotalSubsidyVnd, CalculatedBy (FK → tblUserAccount), CalculatedAt, Notes.
- tblSettlementLine: SettlementLineId (PK), SettlementRunId (FK → tblSettlementRun), OperatorStatementId (FK → tblOperatorStatement), OrganizationId (FK → tblOrganization), RouteId (FK → tblRoute), RevenueClass, FundingSource, Direction, AmountVnd, SourcePassAllocationId (FK → tblPassAllocation), SourceFreeCalcId, SourceRideBusinessDate, DeductionRuleId, Description, RunVersion.
- tblOperatorStatement: OperatorStatementId (PK), SettlementRunId (FK → tblSettlementRun), OrganizationId (FK → tblOrganization), StatementNo (UK), GrossRevenueVnd, SubsidyRevenueVnd, CashCollectedVnd, DeductionVnd, NetPayableVnd, Status, RunVersion, ConfirmedBy (FK → tblUserAccount), ConfirmedAt, ConfirmComment.
- tblSettlementApproval: SettlementApprovalId (PK), SettlementRunId (FK → tblSettlementRun), StepNo (FK → tblApprovalPolicy), Decision, DecidedBy (FK → tblUserAccount), DecidedAt, Comment, RunVersion, ApprovalPolicyId (FK → tblApprovalPolicy).
- tblApprovalPolicy: ApprovalPolicyId (PK), PolicyCode, StepNo, RequiredRoleCode, RequiredOrganizationType, IsMandatory, AppliesWhen.
- tblStatementEvidence: StatementEvidenceId (PK), OperatorStatementId (FK → tblOperatorStatement), RunVersion, FileName, ContentType, SizeBytes, StorageKey (UK), Sha256, UploadedBy (FK → tblUserAccount), UploadedAt, SettlementRunId (FK → tblSettlementRun), SettlementApprovalId (FK → tblSettlementApproval).

**● Nhóm bảng: Thông báo và nhật ký hệ thống**

Nhóm này giữ mẫu thông báo, thông báo đã gửi, lựa chọn nhận thông báo của hành khách và nhật ký nghiệp vụ của hệ thống.

Hình 2.69. Biểu đồ thiết kế cơ sở dữ liệu nhóm thông báo và nhật ký hệ thống

- tblNotificationTemplate: NotificationTemplateId (PK), TemplateCode, Channel, TitleTemplate, BodyTemplate, IsActive.
- tblNotification: NotificationId (PK), BusinessDate, NotificationTemplateId (FK → tblNotificationTemplate), Channel, PassengerId (FK → tblPassenger), UserAccountId (FK → tblUserAccount), Title, Body, Payload, Status, ScheduledAt, SentAt, ReadAt, ProviderMsgId, ErrorMessage, AttemptCount.
- tblNotificationPreference: PassengerId (PK, FK → tblPassenger), Channel (PK), IsEnabled, QuietHoursStart, QuietHoursEnd.
- tblSystemLog: LogId (PK), ServiceName, MethodName, LogLevel, Message.
