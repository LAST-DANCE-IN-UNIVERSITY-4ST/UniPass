Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-23
Nguồn tham chiếu: đặc tả yêu cầu phần Giá vé, thiết kế cơ sở dữ liệu phần quy tắc giá và mạng lưới, Quyết định 3316/QĐ-UBND (`docs/specs/tuan-anh/srs-04-gia.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/02-organization-network.md`, `docs/database/can-cu-qd-3316.md`)

# Chương 2 — Phân tích và thiết kế danh mục giá

Phần này nêu yêu cầu, giá trị của từng dòng dữ liệu được nạp, thứ tự nạp và các điểm chưa chốt. Chức năng không có luồng xử lý lúc chạy, vì chỉ nạp dữ liệu một lần khi hệ thống khởi động.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của danh mục giá

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-FARE-02 | Buýt dùng 3.000 + 450 đ/km, metro dùng 8.000 + 850 đ/km, theo dòng giá được nạp | Cán bộ giá | [1] |
| UP-FARE-03 | Thanh toán điện tử lấy cự ly lên đến xuống; tiền mặt lấy cự ly đến cuối tuyến và làm tròn lên nghìn đồng | Cán bộ giá | [1] |
| UP-FARE-05 | Giá vé tháng lấy theo sản phẩm, đối tượng và khoảng ngày hiệu lực | Phần bán vé | [1] |
| UP-FARE-07 | Dòng giá gắn Quyết định 3316 hoặc 3553 ở trạng thái chính thức | Cán bộ giá | [1][2] |

Cán bộ giá nhập văn bản và dòng giá có ngày hiệu lực. Phần bán vé và phần chuyến đi chỉ đọc dòng giá đang hiệu lực [1].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Giá vé lượt bằng giá mở cửa cộng cự ly nhân giá một km [2]. Giá mở cửa là khoản cố định mỗi lượt: 3.000 đ với buýt và 8.000 đ với metro. Giá một km là 450 đ với buýt và 850 đ với metro [2].

Mỗi dòng quy tắc là một cặp phương tiện và cách trả tiền, nên có bốn dòng. Hai dòng điện tử tính cự ly từ điểm lên đến điểm xuống và không làm tròn. Dòng tiền mặt buýt tính cự ly từ điểm lên đến cuối tuyến và làm tròn lên 1.000 đ. Dòng tiền mặt metro tính theo cặp ga và làm tròn lên 1.000 đ [2][3].

Hai cách trả tiền có cùng giá mở cửa và giá một km, chỉ khác cách làm tròn [3]. Bốn dòng đều ở trạng thái đang áp dụng và có hiệu lực từ 27/06/2025, không có ngày kết thúc [4].

Ba sản phẩm vé theo thời gian đều dùng chung buýt và metro, không gắn với một tuyến, yêu cầu người giữ vé đã định danh và bắt đầu tính hạn từ lần dùng đầu tiên [5]. Vé ngày có hạn 1 ngày, vé tuần 7 ngày, vé tháng 30 ngày [4][5]. Doanh thu của cả ba loại được chia cho các tuyến theo tỷ lệ sử dụng (pro-rata DTi) [5].

Bảng 2.2. Giá vé theo thời gian được nạp (đơn vị: đồng)

| Sản phẩm | Phổ thông | Ưu tiên | Căn cứ |
|---|---|---|---|
| Vé ngày | 50.000 | không có | [6] |
| Vé tuần | 200.000 | không có | [6] |
| Vé tháng | 500.000 | 250.000 | [6] |

Ví dụ kiểm chứng có số. Ga 1 đến ga 2 tuyến 2A, cự ly 0,7 km: 8.000 + 850 × 0,7 = 8.595 đ. Ga 1 đến ga 12, cự ly 12,5 km: 8.000 + 850 × 12,5 = 18.625 đ. Buýt tiền mặt 1 km: 3.000 + 450 × 1 = 3.450 đ, làm tròn lên thành 4.000 đ [2][7]. Trong công thức, giá mở cửa là phần cố định, 850 và 450 là giá một km, còn cự ly tính bằng km. Ba kết quả này là số cố định của dự án và được quote từ tài liệu, không tính lại ở đây [7].

## 2.3. Luồng xử lý

Danh mục được nạp một lần, theo các bước sau [8].

1. Máy chủ khởi động. Công cụ quản lý phiên bản cơ sở dữ liệu (Flyway) áp các bản cập nhật chưa chạy, theo thứ tự số [8].
2. Bản cập nhật mới tạo hai danh mục: văn bản căn cứ và phương thức vận tải.
3. Bản cập nhật thêm ba liên kết: quy tắc giá trỏ tới phương thức, quy tắc giá và giá vé trỏ tới văn bản căn cứ. Mỗi liên kết có một chỉ mục.
4. Bản cập nhật nạp dòng cha trước: hai văn bản, hai phương thức. Sau đó nạp dòng con: bốn quy tắc, ba sản phẩm, bốn mức giá. Dòng con tìm dòng cha theo mã, không ghi số định danh cố định.
5. Lần khởi động sau, công cụ thấy bản cập nhật đã chạy và không áp lại [10].

Phần này không có hình vẽ.

## 2.4. Dữ liệu liên quan

Mỗi văn bản căn cứ lưu số hiệu, ngày ký, cơ quan ban hành và trạng thái chính thức. Hai văn bản được nạp: Quyết định 3316/QĐ-UBND ký 27/06/2025 và Quyết định 3553/QĐ-UBND ký 30/06/2025, cùng do UBND Thành phố Hà Nội ban hành [2][4].

Mỗi phương thức vận tải có một mã và một tên: xe buýt có mã 1, đường sắt đô thị có mã 2 [8]. Danh mục này thuộc phần Đo của Bảo và người phụ trách đã báo Bảo [8].

Một phương thức có nhiều quy tắc giá, mỗi quy tắc thuộc một phương thức. Một văn bản căn cứ có nhiều quy tắc giá và nhiều mức giá vé, mỗi dòng thuộc một văn bản. Một sản phẩm vé có nhiều mức giá, mỗi mức giá thuộc một sản phẩm [5][8].

Các liên kết này từ chối xóa dòng cha khi còn dòng con trỏ tới [5]. Một dòng giá đã được dùng không bị sửa; đổi giá bằng cách thêm dòng mới và đóng hiệu lực dòng cũ [5].

Mọi dòng nạp ghi người tạo và người sửa là tài khoản hệ thống [8].

## 2.5. Điểm chưa chốt

Ngày hiệu lực của giá vé theo thời gian. Người phụ trách chọn 27/06/2025 theo Quyết định 3316, trong khi thông báo ngày 28/08/2026 nói vé đa phương thức áp dụng từ 01/09/2026 [8][9]. Bản thiết kế xác định cách xử lý nếu sai nghiệp vụ: thêm một dòng giá mới có khoảng hiệu lực khác, không sửa bản cập nhật đã chạy [8]. Người duyệt cần xác nhận ngày này.

Giá buýt cũ theo Quyết định 5290/QĐ-UBND chưa được nạp, nên ngày đi trước 01/09/2026 vẫn dùng dòng giá mới [8][9].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu của danh mục giá, quy tắc giá và ví dụ có số, thứ tự nạp dữ liệu, quan hệ giữa các danh mục và hai điểm chưa chốt về ngày hiệu lực và giá buýt cũ.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, mục 1.3 và 3 (`docs/specs/tuan-anh/srs-04-gia.md`).
[2] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Thành phố Hà Nội, Phụ lục I mục 3.2.1 và Điều 4 (`docs/database/can-cu-qd-3316.md`, mục 2).
[3] Đặc tả yêu cầu phần Giá vé, mục 3 (UP-FARE-03) và mục 5.1, câu trả lời về làm tròn và cự ly tiền mặt (`docs/specs/tuan-anh/srs-04-gia.md`).
[4] Bản đặc tả nhiệm vụ seed giá vé đã được duyệt ngày 27/10/2026, mục 1.3, 1.5 đến 1.9 (`.vibe/UNI-23/SPECS.md`).
[5] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 3, 4.4 và 5 (`docs/database/04-fare-product-catalog.md`).
[6] Quyết định 3316/QĐ-UBND, Phụ lục IV, giá vé đa phương thức (`docs/database/can-cu-qd-3316.md`, mục 3.3).
[7] Thiết kế cơ sở dữ liệu, quy tắc giá, mục 1, đoạn kiểm chứng; con số cố định của dự án: 8.595 đ, 18.625 đ, 4.000 đ (`docs/database/04-fare-product-catalog.md`).
[8] Bản đặc tả nhiệm vụ seed giá vé đã được duyệt ngày 27/10/2026, mục 1.1 đến 1.11, 3 và các phát hiện ở mục 6.3 (`.vibe/UNI-23/SPECS.md`).
[9] Thông báo của Trung tâm Quản lý và Điều hành giao thông đăng trên trang Sở Xây dựng Hà Nội ngày 28/08/2026 (`docs/database/can-cu-qd-3316.md`, mục 5).
[10] Bản ghi kiểm thử của nhiệm vụ seed giá vé, ca chạy cập nhật lần hai, kết quả ngày 27/10/2026 (`.vibe/UNI-23/TEST.md`).
