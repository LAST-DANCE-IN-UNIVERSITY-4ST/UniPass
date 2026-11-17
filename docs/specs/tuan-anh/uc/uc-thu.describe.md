## uc-thu-00-tong-quan (usecase): UC tong quan phan he Thu
Tác nhân: Hành khách; Người xin thẻ vật lý; Nhân viên bù trừ
- association: Hành khách -> Dùng ví và nạp tiền
- association: Hành khách -> Dùng thẻ và mã QR
- association: Người xin thẻ vật lý -> Dùng thẻ và mã QR
- association: Hành khách -> Tra giá vé lượt
- association: Hành khách -> Mua và quản lý vé thời gian
- association: Hành khách -> Trả cước chuyến đi
- association: Nhân viên bù trừ -> Chạy phân bổ doanh thu vé

## uc-thu-01-tinh-gia-ve-luot (usecase): UC chi tiet tinh gia ve luot
Tác nhân: Hành khách
- association: Hành khách -> Quẹt thẻ lên xe hoặc vào ga
- association: Hành khách -> Quẹt thẻ xuống xe hoặc ra ga
- association: Hành khách -> Xem gợi ý hành trình
- include: Quẹt thẻ lên xe hoặc vào ga -> Tính giá vé lượt
- include: Quẹt thẻ xuống xe hoặc ra ga -> Tính giá vé lượt
- include: Xem gợi ý hành trình -> Tính giá vé lượt
- include: Tính giá vé lượt -> Chọn quy tắc giá theo ngày
- include: Tính giá vé lượt -> Tính số tiền theo công thức

## uc-thu-02-the-va-ma-qr (usecase): UC chi tiet the va ma QR
Tác nhân: Hành khách; Người xin thẻ vật lý
- association: Hành khách -> Dùng thẻ và mã QR
- association: Người xin thẻ vật lý -> Xin cấp thẻ vật lý
- generalization: Kích hoạt thẻ ảo -> Dùng thẻ và mã QR
- generalization: Xem mã QR thẻ ảo -> Dùng thẻ và mã QR
- generalization: Khóa hoặc báo mất thẻ -> Dùng thẻ và mã QR
- generalization: Xin cấp thẻ vật lý -> Dùng thẻ và mã QR
- include: Dùng thẻ và mã QR -> Xem danh sách thẻ của tôi
- extend: Kích hoạt thẻ ảo -> Xem mã QR thẻ ảo (điểm mở rộng: Chưa có thẻ ảo đang dùng)

## uc-thu-03-vi-va-nap-tien (usecase): UC chi tiet vi va nap tien
Tác nhân: Hành khách
- association: Hành khách -> Dùng ví và nạp tiền
- generalization: Nạp tiền vào ví -> Dùng ví và nạp tiền
- generalization: Xem số dư ví -> Dùng ví và nạp tiền
- generalization: Xem sao kê ví -> Dùng ví và nạp tiền
- generalization: Xem thống kê chi tiêu -> Dùng ví và nạp tiền
- include: Dùng ví và nạp tiền -> Xem ví của tôi
- extend: Đặt hoặc đổi mã PIN ví -> Nạp tiền vào ví (điểm mở rộng: Chưa có mã PIN)

## uc-thu-04-ve-thoi-gian (usecase): UC chi tiet ve thoi gian
Tác nhân: Hành khách
- association: Hành khách -> Mua và quản lý vé thời gian
- generalization: Mua vé thời gian -> Mua và quản lý vé thời gian
- generalization: Hủy vé và nhận hoàn tiền -> Mua và quản lý vé thời gian
- generalization: Xem hóa đơn hoàn tiền -> Mua và quản lý vé thời gian
- include: Mua và quản lý vé thời gian -> Xem vé đã mua
- extend: Xác thực căn cước công dân -> Mua vé thời gian (điểm mở rộng: Căn cước chưa được duyệt)
- extend: Xin xét miễn, giảm giá vé -> Mua vé thời gian (điểm mở rộng: Thuộc đối tượng miễn giảm)

## uc-thu-06-tra-cuoc-chuyen-di (usecase): UC chi tiet tra cuoc chuyen di
Tác nhân: Hành khách
- association: Hành khách -> Trả cước chuyến đi
- generalization: Tạm giữ cước khi lên xe buýt -> Trả cước chuyến đi
- generalization: Hoàn phần thừa khi xuống xe buýt -> Trả cước chuyến đi
- generalization: Trừ cước metro khi ra ga -> Trả cước chuyến đi
- include: Trả cước chuyến đi -> Tính giá vé lượt
- extend: Miễn cước buýt trong Vành đai 1 -> Hoàn phần thừa khi xuống xe buýt (điểm mở rộng: Chuyến nằm trong Vành đai 1)

## uc-thu-07-phan-bo-doanh-thu (usecase): UC chi tiet phan bo doanh thu ve
Tác nhân: Nhân viên bù trừ
- association: Nhân viên bù trừ -> Chạy phân bổ doanh thu vé
- generalization: Phân bổ doanh thu vé thời gian -> Chạy phân bổ doanh thu vé
- generalization: Xem kết quả phân bổ doanh thu -> Chạy phân bổ doanh thu vé
- include: Chạy phân bổ doanh thu vé -> Chọn quy tắc giá theo ngày
- extend: Trừ phần hoàn ưu đãi -> Phân bổ doanh thu vé thời gian (điểm mở rộng: Vé đã được hoàn ưu đãi)

