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
- association: Hành khách -> Kích hoạt thẻ ảo
- association: Hành khách -> Xem mã QR thẻ ảo
- association: Hành khách -> Khóa hoặc báo mất thẻ
- association: Người xin thẻ vật lý -> Xin cấp thẻ vật lý
- include: Kích hoạt thẻ ảo -> Xem danh sách thẻ của tôi
- include: Xem mã QR thẻ ảo -> Xem danh sách thẻ của tôi
- include: Khóa hoặc báo mất thẻ -> Xem danh sách thẻ của tôi
- extend: Kích hoạt thẻ ảo -> Xem mã QR thẻ ảo (điểm mở rộng: Chưa có thẻ ảo đang dùng)

## uc-thu-03-vi-va-nap-tien (usecase): UC chi tiet vi va nap tien
Tác nhân: Hành khách
- association: Hành khách -> Nạp tiền vào ví
- association: Hành khách -> Xem sao kê ví
- extend: Đặt hoặc đổi mã PIN ví -> Nạp tiền vào ví (điểm mở rộng: Chưa có mã PIN khi nạp tiền)

## uc-thu-04-ve-thoi-gian (usecase): UC chi tiet ve thoi gian
Tác nhân: Hành khách
- association: Hành khách -> Mua vé thời gian
- association: Hành khách -> Hủy vé và nhận hoàn tiền
- association: Hành khách -> Xem hóa đơn hoàn tiền
- association: Hành khách -> Xem vé đã mua
- include: Mua vé thời gian -> Xem vé đã mua
- include: Hủy vé và nhận hoàn tiền -> Xem vé đã mua
- include: Xem hóa đơn hoàn tiền -> Xem vé đã mua
- extend: Xác thực căn cước công dân -> Mua vé thời gian (điểm mở rộng: Căn cước chưa được duyệt)
- extend: Xin xét miễn, giảm giá vé -> Mua vé thời gian (điểm mở rộng: Thuộc đối tượng miễn giảm)

## uc-thu-06-tra-cuoc-chuyen-di (usecase): UC chi tiet tra cuoc chuyen di
Tác nhân: Hành khách
- association: Hành khách -> Tạm giữ cước khi lên xe buýt
- association: Hành khách -> Hoàn phần thừa khi xuống xe buýt
- association: Hành khách -> Trừ cước metro khi ra ga
- include: Tạm giữ cước khi lên xe buýt -> Tính giá vé lượt
- include: Hoàn phần thừa khi xuống xe buýt -> Tính giá vé lượt
- include: Trừ cước metro khi ra ga -> Tính giá vé lượt
- extend: Miễn cước buýt trong Vành đai 1 -> Hoàn phần thừa khi xuống xe buýt (điểm mở rộng: Chuyến nằm trong Vành đai 1)

## uc-thu-07-phan-bo-doanh-thu (usecase): UC chi tiet phan bo doanh thu ve
Tác nhân: Nhân viên bù trừ
- association: Nhân viên bù trừ -> Phân bổ doanh thu vé thời gian
- association: Nhân viên bù trừ -> Xem kết quả phân bổ doanh thu
- include: Phân bổ doanh thu vé thời gian -> Chọn quy tắc giá theo ngày
- extend: Trừ phần hoàn ưu đãi -> Phân bổ doanh thu vé thời gian (điểm mở rộng: Vé đã được hoàn ưu đãi)

