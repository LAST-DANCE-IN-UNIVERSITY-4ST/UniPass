## uc-bao-00-tong-quan (usecase): UC tong quan phan he Xac minh va giam sat
Tác nhân: Hành khách; Nhân viên đối soát
- association: Hành khách -> Quản lý hồ sơ cá nhân
- association: Hành khách -> Xác thực căn cước
- association: Nhân viên đối soát -> Xác thực căn cước
- association: Hành khách -> Duyệt minh chứng miễn giảm
- association: Nhân viên đối soát -> Duyệt minh chứng miễn giảm
- association: Nhân viên đối soát -> Xem thống kê quẹt thẻ

## uc-bao-01-ho-so-ca-nhan (usecase): UC chi tiet quan ly ho so ca nhan
Tác nhân: Hành khách
- association: Hành khách -> Quản lý hồ sơ cá nhân
- generalization: Cập nhật thông tin liên hệ -> Quản lý hồ sơ cá nhân
- generalization: Lưu ngày sinh -> Quản lý hồ sơ cá nhân
- generalization: Xóa số điện thoại -> Quản lý hồ sơ cá nhân
- generalization: Xem hồ sơ miễn giảm của tôi -> Quản lý hồ sơ cá nhân
- generalization: Xem lịch sử xác minh -> Quản lý hồ sơ cá nhân

## uc-bao-02-xac-thuc-can-cuoc (usecase): UC chi tiet xac thuc can cuoc
Tác nhân: Hành khách; Nhân viên đối soát
- association: Hành khách -> Xác thực căn cước
- association: Nhân viên đối soát -> Xác thực căn cước
- generalization: Nộp ảnh căn cước -> Xác thực căn cước
- generalization: Duyệt hồ sơ căn cước -> Xác thực căn cước
- extend: Đọc thông tin căn cước tự động -> Xác thực căn cước (điểm mở rộng: Hành khách chọn đủ hai mặt căn cước)

## uc-bao-03-xin-mien-giam (usecase): UC chi tiet duyet minh chung mien giam
Tác nhân: Hành khách; Nhân viên đối soát
- association: Hành khách -> Duyệt minh chứng miễn giảm
- association: Nhân viên đối soát -> Duyệt minh chứng miễn giảm
- include: Duyệt minh chứng miễn giảm -> Xác thực căn cước
- extend: Đọc giấy tờ minh chứng tự động -> Duyệt minh chứng miễn giảm (điểm mở rộng: Hành khách chọn ảnh minh chứng)
- extend: Bổ sung ảnh khuôn mặt -> Duyệt minh chứng miễn giảm (điểm mở rộng: Hồ sơ cần ảnh khuôn mặt)

## uc-bao-05-thong-ke-quet-the (usecase): UC chi tiet xem thong ke quet the
Tác nhân: Nhân viên đối soát
- association: Nhân viên đối soát -> Xem thống kê quẹt thẻ
- generalization: Xem tổng quan quẹt thẻ -> Xem thống kê quẹt thẻ
- generalization: Xem danh sách chuyến đi -> Xem thống kê quẹt thẻ
- generalization: Xem giao dịch quẹt -> Xem thống kê quẹt thẻ
- generalization: Xem mục cần kiểm tra -> Xem thống kê quẹt thẻ
- extend: Xuất danh sách ra CSV -> Xem thống kê quẹt thẻ (điểm mở rộng: Nhân viên bấm Xuất CSV)

