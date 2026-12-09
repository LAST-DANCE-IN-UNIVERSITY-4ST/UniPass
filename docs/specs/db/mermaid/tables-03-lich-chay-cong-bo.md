| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblTimetableNotice | Thông báo biểu đồ chạy xe đã công bố, là nguồn của lịch xe buýt. | TimetableNoticeId | NoticeCode | 13 |
| tblRouteServiceWindow | Khung giờ hoạt động của một tuyến theo một thông báo. | RouteServiceWindowId | không có | 22 |
| tblTerminalDeparture | Giờ xuất bến ở hai đầu tuyến trong một khung giờ. | TerminalDepartureId | không có | 12 |
| tblMetroLineSnapshot | Ảnh chụp danh sách tuyến metro từ trang của Hà Nội Metro. | MetroLineSnapshotId | LineCode | 12 |
| tblMetroStationSnapshot | Ảnh chụp thông tin từng ga metro. | MetroStationSnapshotId | không có | 25 |
| tblMetroStationDeparture | Giờ tàu qua một ga theo chiều và loại ngày. | MetroStationDepartureId | không có | 15 |
| tblPublishedRouteStop | Điểm dừng của tuyến theo thông báo đã công bố. | PublishedRouteStopId | không có | 12 |
| tblRoute | Tuyến buýt hoặc metro, có mã, tên, loại và cờ được trợ giá. | RouteId | RouteCode | 14 |
| tblStop | Điểm dừng hoặc ga, có tọa độ và vùng Vành đai 1 hay ngoài Vành đai 1. | StopId | StopCode | 14 |
