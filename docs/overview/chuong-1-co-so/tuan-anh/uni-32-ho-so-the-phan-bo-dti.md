Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-32
Nguồn tham chiếu: `.vibe/UNI-32/SPECS.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-06, 07, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-03..05, 09..11, `docs/database/06-ticket-sales.md` §4.6, `docs/database/08-revenue-clearing.md` §1, §4.3, §4.4

# Chương 1 — Hồ sơ thẻ cứng và phân bổ doanh thu vé thời gian (DTi)

Task này gộp năm việc nhỏ để làm nhanh trước demo: nhận hồ sơ xin thẻ cứng, một ranh giới nội bộ gọi là `SalesQuery`, hàm chia tiền DTi thuần, chia giá vé theo tháng, và job tính phân bổ cho Kiên đọc.

## 1.1. Khảo sát

### 1.1.1. Hồ sơ thẻ cứng — ai cần

Người không dùng điện thoại thông minh hoặc không muốn cài app vẫn cần đi xe buýt/metro. Họ đăng ký một thẻ chip vật lý bằng CCCD, số điện thoại và ảnh, nhận tại quầy 1 Kim Mã hoặc giao tận nơi.

### 1.1.2. Phân bổ doanh thu — vì sao cần chia

Vé tháng/tuần/ngày liên thông để hành khách trả một lần tiền nhưng đi cả buýt và metro của nhiều nhà vận hành khác nhau. Tiền phải được chia lại đúng theo số lượt và quãng đường mỗi nhà vận hành đã chở, theo công thức DTi (QĐ Phụ lục I mục 3.4). Vé kéo dài qua nhiều tháng còn phải chia giá theo số ngày hiệu lực của mỗi tháng trước khi chia DTi.

### 1.1.3. Yêu cầu

| Mã | Nội dung |
|---|---|
| UP-SALE-06, 07 | Hồ sơ thẻ cứng nhận CCCD, điện thoại, ba ảnh, đối tượng, địa chỉ; giao tận nơi bắt buộc địa chỉ |
| UP-CLR-03, 04, 05 | Chia DTi bằng số nguyên milli-VND; tổng dòng bằng giá vé |
| UP-CLR-09, 10, 11 | Vé qua nhiều tháng có một cửa sổ mỗi tháng; cửa sổ không có chuyến vào quỹ chưa chia |

Ca kiểm tra đã chốt: vé 300.000đ với trọng số 651.200/250.800 phải ra đúng 216.585 và 83.415; vé tháng 500.000đ kích hoạt 15/10 phải chia 283.333 (tháng 10) và 216.667 (tháng 11).

## 1.2. Các khái niệm

Hồ sơ thẻ đi từ `SUBMITTED` đến `ACTIVATED`; task này chỉ làm bước nộp. Mỗi vé thời gian đã kích hoạt có một hoặc nhiều "cửa sổ" — mỗi cửa sổ là phần hiệu lực của vé rơi vào một tháng dương lịch. Mỗi cửa sổ được chia tiền cho các tuyến đã đi trong cửa sổ đó theo trọng số DTi; tuyến nào có "trọng số" (tính từ số lượt lên xe và quãng đường theo giá mở cửa/giá km của phương thức) lớn hơn được chia nhiều hơn. Cửa sổ không có chuyến nào thì toàn bộ tiền vào một "quỹ chưa chia" đánh dấu trên chính dòng phân bổ, không chia về tuyến nào.

## 1.3. Những tình huống phải xử lý

| Tình huống | Hệ thống làm gì |
|---|---|
| Nộp hồ sơ, giao tận nơi, có địa chỉ | Nhận, lưu `SUBMITTED` |
| Nộp hồ sơ, giao tận nơi, thiếu địa chỉ | Từ chối 400 |
| Nộp hồ sơ, nhận tại 1 Kim Mã | Nhận, không cần địa chỉ |
| Vé đã kích hoạt, có chuyến trong cửa sổ | Chia tiền cửa sổ theo trọng số tuyến |
| Vé đã kích hoạt, cửa sổ không có chuyến | Toàn bộ tiền cửa sổ vào quỹ chưa chia |
| Kỳ bù trừ cần đọc phân bổ | Đọc qua giao diện riêng, không đọc trực tiếp bảng |
| Tính lại cùng cửa sổ hai lần | Lần hai không ghi thêm |

## 1.4. Công nghệ

Spring Boot 3.4 và PostgreSQL 16 như các task trước. Lưu ảnh hồ sơ thẻ vào đĩa cục bộ máy chủ (chưa phải hạ tầng lưu trữ thật). Số tiền và trọng số đều là số nguyên, chia bằng toán tử nguyên, không dùng số thực. Giao diện `RideQuery` của module Đo chưa có mã, dùng bản mặc định từ chối và bản giả cho test, giống cách đã làm với `NetworkQuery` ở UNI-27. Không thêm thư viện, không migration mới.
