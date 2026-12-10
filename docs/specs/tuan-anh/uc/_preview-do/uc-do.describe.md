## uc-do-00-tong-quan (usecase): UC tong quan phan he Do
Tác nhân: Hành khách; Tài xế
- association: Hành khách -> Xem mạng lưới và lịch chạy
- association: Hành khách -> Quẹt thẻ lên và xuống
- association: Hành khách -> Xem gợi ý hành trình
- association: Hành khách -> Xem lịch sử chuyến đi
- association: Tài xế -> Quản lý ca xe

## uc-do-01-mang-luoi-lich-chay (usecase): UC chi tiet xem mang luoi va lich chay
Tác nhân: Hành khách
- association: Hành khách -> Xem danh sách tuyến và điểm dừng
- association: Hành khách -> Xem thứ tự điểm dừng của tuyến
- association: Hành khách -> Xem lịch xe buýt của tuyến
- association: Hành khách -> Xem lịch tàu metro tại ga

## uc-do-02-quet-the-chuyen-di (usecase): UC chi tiet quet the len va xuong
Tác nhân: Hành khách
- association: Hành khách -> Quẹt thẻ lên xe hoặc vào ga
- association: Hành khách -> Quẹt thẻ xuống xe hoặc ra ga
- include: Quẹt thẻ lên xe hoặc vào ga -> Nhận ra thẻ từ mã QR
- include: Quẹt thẻ lên xe hoặc vào ga -> Trả cước chuyến đi
- include: Quẹt thẻ xuống xe hoặc ra ga -> Nhận ra thẻ từ mã QR
- include: Quẹt thẻ xuống xe hoặc ra ga -> Trả cước chuyến đi

## uc-do-03-ca-xe (usecase): UC chi tiet quan ly ca xe
Tác nhân: Tài xế
- association: Tài xế -> Mở ca xe
- association: Tài xế -> Đóng ca xe

## uc-do-04-lich-su-chuyen-di (usecase): UC chi tiet xem lich su chuyen di
Tác nhân: Hành khách
- association: Hành khách -> Xem lịch sử chuyến đi

