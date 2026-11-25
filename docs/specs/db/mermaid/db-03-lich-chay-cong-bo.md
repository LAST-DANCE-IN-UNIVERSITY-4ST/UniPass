| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblTimetableNotice | tblRouteServiceWindow | TimetableNoticeId | 1 - 0..* |
| tblRouteServiceWindow | tblTerminalDeparture | RouteServiceWindowId | 1 - 0..* |
| tblMetroLineSnapshot | tblMetroStationSnapshot | MetroLineSnapshotId | 1 - 0..* |
| tblMetroStationSnapshot | tblMetroStationDeparture | MetroStationSnapshotId | 1 - 0..* |
| tblRouteServiceWindow | tblPublishedRouteStop | RouteServiceWindowId | 1 - 0..* |
| tblStop | tblStop | ParentStopId | 1 - 0..*, khóa ngoại có thể trống |
