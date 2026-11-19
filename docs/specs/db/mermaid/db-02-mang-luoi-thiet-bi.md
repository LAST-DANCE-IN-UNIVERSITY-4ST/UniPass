| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblRoute | tblRouteOperator | RouteId | 1 - 0..* |
| tblOrganization | tblRouteOperator | OrganizationId | 1 - 0..* |
| tblRoute | tblRouteVariant | RouteId | 1 - 0..* |
| tblStop | tblStop | ParentStopId | 1 - 0..*, khóa ngoại có thể trống |
| tblRouteVariant | tblRouteVariantStop | RouteVariantId | 1 - 0..* |
| tblStop | tblRouteVariantStop | StopId | 1 - 0..* |
| tblOrganization | tblAfcDevice | OrganizationId | 1 - 0..* |
| tblStop | tblAfcDevice | StopId | 1 - 0..*, khóa ngoại có thể trống |
| tblVehicle | tblAfcDevice | VehicleId | 1 - 0..*, khóa ngoại có thể trống |
| tblOrganization | tblVehicle | OrganizationId | 1 - 0..* |
| tblVehicle | tblVehicleAssignment | VehicleId | 1 - 0..* |
| tblRouteVariant | tblVehicleAssignment | RouteVariantId | 1 - 0..* |
| tblOrganization | tblOrganization | ParentOrganizationId | 1 - 0..*, khóa ngoại có thể trống |
