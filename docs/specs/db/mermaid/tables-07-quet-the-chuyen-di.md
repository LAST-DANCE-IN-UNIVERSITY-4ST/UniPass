| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblTapAttempt | Lần quẹt bị từ chối trước khi ghi thành lượt quẹt. | TapAttemptId | không có | 13 |
| tblTapEvent | Lượt quẹt thẻ đã được chấp nhận hoặc từ chối, chỉ thêm, không sửa. | TapEventId, BusinessDate | không có | 21 |
| tblRide | Chuyến đi ghép từ lượt quẹt lên và quẹt xuống, kèm cự ly và cước. | RideId, BusinessDate | không có | 39 |
| tblAfcDevice | Thiết bị soát vé đặt ở ga, điểm dừng hoặc trên xe. | DeviceId | DeviceSerial | 16 |
| tblFareMedium | Thẻ của hành khách: thẻ ảo có mã QR, thẻ chip hoặc thẻ vật lý. | FareMediumId | không có | 17 |
| tblStop | Điểm dừng hoặc ga, có tọa độ và vùng Vành đai 1 hay ngoài Vành đai 1. | StopId | StopCode | 14 |
| tblRoute | Tuyến buýt hoặc metro, có mã, tên, loại và cờ được trợ giá. | RouteId | RouteCode | 14 |
| tblRouteVariant | Biến thể lộ trình của tuyến: chiều đi hoặc chiều về, có hiệu lực từ ngày nào. | RouteVariantId | không có | 13 |
