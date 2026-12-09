| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblTransportMode | Danh mục loại hình vận tải: xe buýt, metro. | ModeId | ModeCode | 8 |
| tblRoute | Tuyến buýt hoặc metro, có mã, tên, loại và cờ được trợ giá. | RouteId | RouteCode | 14 |
| tblRouteOperator | Nhà vận hành của một tuyến theo từng giai đoạn thời gian. | RouteId, OrganizationId, ValidFrom | không có | 11 |
| tblRouteVariant | Biến thể lộ trình của tuyến: chiều đi hoặc chiều về, có hiệu lực từ ngày nào. | RouteVariantId | không có | 13 |
| tblStop | Điểm dừng hoặc ga, có tọa độ và vùng Vành đai 1 hay ngoài Vành đai 1. | StopId | StopCode | 14 |
| tblRouteVariantStop | Thứ tự điểm dừng của một biến thể, kèm cự ly cộng dồn tính bằng mét. | RouteVariantId, SeqNo | không có | 10 |
| tblAfcDevice | Thiết bị soát vé đặt ở ga, điểm dừng hoặc trên xe. | DeviceId | DeviceSerial | 16 |
| tblVehicle | Xe buýt, có biển số và trạng thái. | VehicleId | PlateNo | 10 |
| tblVehicleAssignment | Ca xe: một xe chạy một biến thể vào một giờ xuất bến, có giờ bắt đầu và kết thúc. | VehicleAssignmentId | không có | 10 |
| tblOrganization | Tổ chức: nhà vận hành, trung tâm điều hành và các cơ quan duyệt, có thể lồng nhau. | OrganizationId | OrganizationCode | 13 |
