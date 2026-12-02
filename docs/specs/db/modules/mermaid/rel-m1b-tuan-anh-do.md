| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblOrganization | tblOrganization | ParentOrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblOrganization | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblOrganization | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblRoute | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblRoute | UpdatedBy | 1 - 0..* | có |
| tblRoute | tblRouteOperator | RouteId | 1 - 0..* | có |
| tblOrganization | tblRouteOperator | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblRouteOperator | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblRouteOperator | UpdatedBy | 1 - 0..* | có |
| tblRoute | tblRouteVariant | RouteId | 1 - 0..* | có |
| tblUserAccount | tblRouteVariant | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblRouteVariant | UpdatedBy | 1 - 0..* | có |
| tblStop | tblStop | ParentStopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblStop | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblStop | UpdatedBy | 1 - 0..* | có |
| tblRouteVariant | tblRouteVariantStop | RouteVariantId | 1 - 0..* | có |
| tblStop | tblRouteVariantStop | StopId | 1 - 0..* | có |
| tblUserAccount | tblRouteVariantStop | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblRouteVariantStop | UpdatedBy | 1 - 0..* | có |
| tblOrganization | tblAfcDevice | OrganizationId | 1 - 0..* | có |
| tblStop | tblAfcDevice | StopId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblVehicle | tblAfcDevice | VehicleId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAfcDevice | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblAfcDevice | UpdatedBy | 1 - 0..* | có |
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
| tblUserAccount | tblVehicle | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblVehicle | UpdatedBy | 1 - 0..* | có |
| tblVehicle | tblVehicleAssignment | VehicleId | 1 - 0..* | có |
| tblRouteVariant | tblVehicleAssignment | RouteVariantId | 1 - 0..* | có |
| tblStaff | tblVehicleAssignment | DriverStaffId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblTransportMode | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTransportMode | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblTimetableNotice | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTimetableNotice | UpdatedBy | 1 - 0..* | có |
| tblTimetableNotice | tblRouteServiceWindow | TimetableNoticeId | 1 - 0..* | có |
| tblUserAccount | tblRouteServiceWindow | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblRouteServiceWindow | UpdatedBy | 1 - 0..* | có |
| tblRouteServiceWindow | tblTerminalDeparture | RouteServiceWindowId | 1 - 0..* | có |
| tblUserAccount | tblTerminalDeparture | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblTerminalDeparture | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblMetroLineSnapshot | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblMetroLineSnapshot | UpdatedBy | 1 - 0..* | có |
| tblMetroLineSnapshot | tblMetroStationSnapshot | MetroLineSnapshotId | 1 - 0..* | có |
| tblUserAccount | tblMetroStationSnapshot | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblMetroStationSnapshot | UpdatedBy | 1 - 0..* | có |
| tblMetroStationSnapshot | tblMetroStationDeparture | MetroStationSnapshotId | 1 - 0..* | có |
| tblUserAccount | tblMetroStationDeparture | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblMetroStationDeparture | UpdatedBy | 1 - 0..* | có |
| tblRouteServiceWindow | tblPublishedRouteStop | RouteServiceWindowId | 1 - 0..* | có |
| tblUserAccount | tblPublishedRouteStop | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPublishedRouteStop | UpdatedBy | 1 - 0..* | có |
| tblFareMedium | tblFraudAlert | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblFraudAlert | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFraudAlert | ReviewedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFraudAlert | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblFraudAlert | UpdatedBy | 1 - 0..* | có |
| tblFraudAlert | tblFraudAlertRide | FraudAlertId | 1 - 0..* | có |
| tblRide | tblFraudAlertRide | RideId | 1 - 0..* | có |
| tblRide | tblFraudAlertRide | RideBusinessDate | 1 - 0..* | có |
| tblUserAccount | tblFraudAlertRide | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblFraudAlertRide | UpdatedBy | 1 - 0..* | có |
| tblAiModelRegistry | tblAiFeatureSnapshot | ModelId | 1 - 0..* | có |
| tblUserAccount | tblAiFeatureSnapshot | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblAiFeatureSnapshot | UpdatedBy | 1 - 0..* | có |
| tblFraudAlert | tblAiLabel | FraudAlertId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAiLabel | LabeledBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblAiLabel | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblAiLabel | UpdatedBy | 1 - 0..* | có |
