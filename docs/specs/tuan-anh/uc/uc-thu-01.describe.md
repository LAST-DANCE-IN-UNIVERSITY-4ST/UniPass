## uc-thu-01-tinh-gia-ve-luot (usecase): UC chi tiet tinh gia ve luot
Tác nhân: Hành khách
- association: Hành khách -> Quẹt thẻ lên xe hoặc vào ga
- association: Hành khách -> Quẹt thẻ xuống xe hoặc ra ga
- association: Hành khách -> Xem gợi ý hành trình
- association: Hành khách -> Xem gợi ý gói vé
- include: Quẹt thẻ lên xe hoặc vào ga -> Tính giá vé lượt
- include: Quẹt thẻ xuống xe hoặc ra ga -> Tính giá vé lượt
- include: Xem gợi ý hành trình -> Tính giá vé lượt
- include: Xem gợi ý gói vé -> Tính giá vé lượt
- include: Tính giá vé lượt -> Chọn quy tắc giá theo ngày
- include: Tính giá vé lượt -> Tính số tiền theo công thức

