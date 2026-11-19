| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblFareMedium | tblTapEvent | FareMediumId | 1 - 0..* |
| tblStop | tblTapEvent | StopId | 1 - 0..*, khóa ngoại có thể trống |
| tblRouteVariant | tblTapEvent | RouteVariantId | 1 - 0..*, khóa ngoại có thể trống |
| tblFareMedium | tblRide | FareMediumId | 1 - 0..* |
| tblRoute | tblRide | RouteId | 1 - 0..* |
| tblRouteVariant | tblRide | RouteVariantId | 1 - 0..*, khóa ngoại có thể trống |
| tblStop | tblRide | OriginStopId | 1 - 0..*, khóa ngoại có thể trống |
| tblStop | tblRide | DestinationStopId | 1 - 0..*, khóa ngoại có thể trống |
| tblStop | tblAfcDevice | StopId | 1 - 0..*, khóa ngoại có thể trống |
| tblStop | tblStop | ParentStopId | 1 - 0..*, khóa ngoại có thể trống |
| tblRoute | tblRouteVariant | RouteId | 1 - 0..* |
