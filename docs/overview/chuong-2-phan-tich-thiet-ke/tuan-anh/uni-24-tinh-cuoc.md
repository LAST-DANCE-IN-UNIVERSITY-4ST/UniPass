Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-24
Nguồn tham chiếu: đặc tả yêu cầu phần Giá vé, bảng giao diện giữa các module, thiết kế cơ sở dữ liệu phần quy tắc giá (`docs/specs/tuan-anh/srs-04-gia.md`, `docs/specs/architecture/03-giao-dien-module.md`, `docs/database/04-fare-product-catalog.md`)

# Chương 2 — Phân tích và thiết kế tính cước

Phần này nêu yêu cầu của chức năng, cách chọn dòng giá, quy tắc tính và các lỗi, ví dụ có số, luồng xử lý, dữ liệu dùng và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng tính cước

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-FARE-01 đến 04 | Báo cước một chuyến từ phương thức, cự ly (mét), cách thanh toán và ngày; trả số tiền và mã dòng giá | Phần chuyến đi của Bảo, phần gợi ý vé của Tuấn Anh, hành khách xem giá | [1][2] |
| Giá một km | Trả giá mở cửa và giá một km của một phương thức tại một ngày, để tính trọng số chia doanh thu | Phần chia doanh thu | [2] |
| UP-FARE-06 | Tính lại cước theo đúng một dòng giá đã lưu, kể cả dòng đã đóng, để chuyến cũ không bị tính lại theo giá mới | Phần chuyến đi | [1][3] |
| Xe BRT | Tính như xe buýt thường | Mọi tác nhân trên | [4] |

Báo cước là lời gọi công khai, không cần đăng nhập [3].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Dòng giá được chọn theo bốn điều kiện cùng lúc: phương thức, cách trả tiền (điện tử hoặc tiền mặt), ngày nằm trong khoảng hiệu lực, và trạng thái đang áp dụng [5]. Cơ sở dữ liệu có ràng buộc loại trừ để tối đa một dòng khớp [5]. Khi người gọi không gửi ngày, hệ thống lấy ngày hôm nay theo giờ Việt Nam [3][6].

Nếu không có dòng khớp, hệ thống trả lỗi 404 và không bao giờ trả 0 đ hay một giá mặc định [3]. Cự ly âm, số thực như 1000.5, thiếu trường hoặc JSON hỏng đều bị từ chối bằng lỗi 400 [3][7].

Cước tính bằng phần nghìn đồng: giá mở cửa nhân 1.000, cộng cự ly (mét) nhân giá một km; kết quả chia 1.000 rồi làm tròn theo dòng giá [8]. Thanh toán điện tử không làm tròn, phần lẻ dưới một đồng bị cắt. Tiền mặt làm tròn lên nghìn đồng và không cộng thêm khi số đã tròn [3][9].

Khi tra giá cho phần chia doanh thu, hai dòng điện tử và tiền mặt của một phương thức phải cùng giá mở cửa và giá một km. Nếu bằng nhau, hệ thống trả giá chung; nếu khác nhau, hệ thống trả lỗi 409. Thiếu dòng thì trả lỗi 404 [3][10]. Khi tính lại theo một dòng giá đã lưu, dòng đang áp dụng và dòng đã đóng đều được dùng, dòng nháp bị từ chối [3][11]. Dòng có cách làm tròn chưa hỗ trợ bị từ chối bằng lỗi 422 [3].

Ví dụ có số, quote từ tài liệu. Metro ga 1 đến ga 2 tuyến 2A, 700 m, điện tử: 8.000 × 1.000 + 700 × 850 = 8.595.000 phần nghìn đồng, tức 8.595 đ. Metro 12.500 m, điện tử: 18.625 đ. Buýt tiền mặt 1.000 m: 3.450 đ làm tròn lên thành 4.000 đ [1][8]. Trong công thức, 8.000 là giá mở cửa metro, 850 là giá một km, 700 là cự ly tính bằng mét.

Ví dụ đổi giá, dùng giá giả định của kiểm thử. Dòng buýt điện tử cũ đóng từ ngày 01/11/2026 và dòng mới có giá mở cửa 3.500 đ, 500 đ/km. Với cự ly 1.000 m, ngày 31/10/2026 ra 3.450 đ theo dòng cũ, ngày 01/11/2026 ra 4.000 đ theo dòng mới [11].

## 2.3. Luồng xử lý

Các bước của một lời gọi báo cước [6].

1. Người gọi gửi phương thức, cách trả tiền, cự ly mét và, nếu có, ngày.
2. Hệ thống kiểm tra đầu vào. Sai thì trả lỗi 400.
3. Hệ thống xác định ngày: lấy ngày gửi, nếu thiếu thì lấy ngày hôm nay theo giờ Việt Nam. BRT được đổi thành buýt.
4. Hệ thống tìm dòng giá theo bốn điều kiện ở mục 2.2. Không có thì trả lỗi 404.
5. Hệ thống tính cước theo công thức của dòng giá.
6. Hệ thống ghi một dòng nhật ký nghiệp vụ và trả số tiền, mã dòng giá, giá mở cửa, giá một km, cách trả tiền, ngày và mô tả công thức.

Hai thao tác còn lại, tra giá một km và tính lại theo dòng đã lưu, dùng chung bước tìm dòng giá và chỉ được gọi trong cùng một chương trình, không qua giao thức HTTP [3][6].

## 2.4. Dữ liệu liên quan

Chức năng chỉ đọc. Mỗi dòng quy tắc giá lưu phương thức, cách trả tiền, giá mở cửa, giá một km, cách tính cự ly, cách làm tròn, đơn vị làm tròn, trạng thái và khoảng ngày hiệu lực [5]. Một phương thức có nhiều dòng giá, mỗi dòng thuộc một phương thức [5]. Chức năng không thêm bảng và không đổi dữ liệu đã nạp [3]. Chuyến đã đi lưu bản chụp mã dòng giá và hai đơn giá, nên không bị tính lại khi giá đổi [3][12].

## 2.5. Điểm chưa chốt

Ngày hiệu lực của giá vé theo thời gian còn lệch giữa Quyết định 3316 và thông báo của Sở Xây dựng, đã ghi ở chức năng danh mục giá [13].

Giá buýt cũ theo Quyết định 5290/QĐ-UBND chưa được nạp, nên ngày đi trước 27/06/2025 trả lỗi 404 [3].

Chưa có chức năng quản trị để thêm dòng giá mới và đóng dòng cũ trong một giao dịch. Người phụ trách chọn chỉ cần bộ máy đọc đúng theo ngày [3][11].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu tính cước, quy tắc chọn dòng giá và công thức, ba ví dụ có số, sáu bước của một lời gọi, dữ liệu chỉ đọc và ba điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, UP-FARE-01 đến UP-FARE-06 và mục 4 (`docs/specs/tuan-anh/srs-04-gia.md`).
[2] Bảng giao diện giữa các module, mục 2, dòng báo cước và dòng giá một km (`docs/specs/architecture/03-giao-dien-module.md`).
[3] Bản đặc tả nhiệm vụ tính cước đã được duyệt ngày 27/10/2026, mục 1 đến 3 và các câu trả lời ở mục 4 (`.vibe/UNI-24/SPECS.md`).
[4] Thiết kế cơ sở dữ liệu, doanh thu và bù trừ, ví dụ tuyến BRT (`docs/database/08-revenue-clearing.md`), cùng câu trả lời của người phụ trách rằng BRT tính như buýt (`.vibe/UNI-24/SPECS.md`, mục 4).
[5] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 4.2 (`docs/database/04-fare-product-catalog.md`).
[6] Kế hoạch triển khai nhiệm vụ tính cước, mục thiết kế luồng và danh sách tệp (`.vibe/UNI-24/PLAN.md`).
[7] Quy tắc nghiệp vụ của dự án: số thực không được làm tròn mà bị từ chối (`CLAUDE.md`, mục Locked business rules).
[8] Thiết kế cơ sở dữ liệu, sự kiện thu soát vé và chuyến đi, mục 4.4 C (`docs/database/07-afc-events-rides.md`).
[9] Đặc tả yêu cầu phần Giá vé, UP-FARE-03 và mục 5.1; câu trả lời của người phụ trách ngày 27/10/2026 về cắt phần lẻ (`.vibe/UNI-24/SPECS.md`, mục 4).
[10] Câu trả lời của người phụ trách ngày 27/10/2026 về việc tra giá cho phần chia doanh thu (`.vibe/UNI-24/SPECS.md`, mục 4).
[11] Bản ghi kiểm thử của nhiệm vụ tính cước, các ca về đổi giá và tính lại dòng đã đóng, ngày 27/10/2026 (`.vibe/UNI-24/TEST.md`).
[12] Thiết kế cơ sở dữ liệu, sự kiện thu soát vé và chuyến đi, mục 4.4 (`docs/database/07-afc-events-rides.md`).
[13] Quyết định 3316/QĐ-UBND và thông báo ngày 28/08/2026 của Trung tâm Quản lý và Điều hành giao thông (`docs/database/can-cu-qd-3316.md`, mục 2.9 và 5).
