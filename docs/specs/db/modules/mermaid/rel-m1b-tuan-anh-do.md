| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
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
