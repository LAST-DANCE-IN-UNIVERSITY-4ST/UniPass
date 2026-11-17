Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-23
Nguồn tham chiếu: bản đặc tả, kế hoạch triển khai và bản ghi kiểm thử của nhiệm vụ seed giá vé (`.vibe/UNI-23/SPECS.md`, `.vibe/UNI-23/PLAN.md`, `.vibe/UNI-23/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm danh mục giá

Phần này mô tả cách danh mục giá được nạp vào cơ sở dữ liệu, kết quả 17 ca kiểm thử và các điểm còn lại.

## 3.1. Cách triển khai

Giao diện. Chức năng không có màn hình. Spec không nêu phần này [3].

Máy chủ. Không thêm lớp chương trình nào. Toàn bộ chức năng là một bản cập nhật cơ sở dữ liệu [3][5].

Cơ sở dữ liệu. PostgreSQL 16 chạy bằng Docker Compose. Công cụ quản lý phiên bản (Flyway) áp các bản cập nhật khi máy chủ khởi động. Bản cập nhật mới tạo hai danh mục (văn bản căn cứ, phương thức vận tải), thêm ba liên kết kèm ba chỉ mục, rồi nạp 15 dòng: 2 văn bản, 2 phương thức, 4 quy tắc giá, 3 sản phẩm, 4 mức giá [5]. Các bản cập nhật cũ không bị sửa vì Flyway kiểm tra mã băm của tệp đã chạy [5]. Hai tài liệu phạm vi được sửa để ghi thêm hai bảng mới vào danh sách phạm vi code [5].

## 3.2. Giao diện và giao tiếp

Chức năng không thêm màn hình và không thêm hay đổi lời gọi nào giữa giao diện và máy chủ [3][5]. Việc đọc giá thuộc nhiệm vụ tính cước, trình bày ở chức năng khác.

## 3.3. Kiểm thử

Các ca kiểm thử chạy trên cơ sở dữ liệu PostgreSQL 16.13 thật bằng Docker, trong một cơ sở dữ liệu riêng tạo mới mỗi lần chạy, bằng công cụ Maven trên Linux với JDK 21 [4]. Lần chạy ngày 27/10/2026 cho 24 test đạt trên 24 test, trong đó có 17 ca kịch bản của chức năng này [4].

Bảng 3.1. Kết quả kiểm thử danh mục giá

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Chạy cập nhật trên cơ sở dữ liệu trống, rồi chạy lần hai | Lần một lên phiên bản 18 không lỗi; lần hai không áp gì, số dòng giữ nguyên (2 văn bản, 2 phương thức, 4 quy tắc, 3 sản phẩm, 4 giá) | [3] | Đúng như mong đợi, 27/10/2026 | Đạt |
| Đọc ba sản phẩm vé theo thời gian | Ba sản phẩm ngày, tuần, tháng, đều dùng chung buýt và metro, hạn 1, 7, 30 ngày; chỉ vé tháng cho phép giá ưu tiên | [2][3] | Đúng như mong đợi | Đạt |
| Đọc bốn mức giá vé theo thời gian | 50.000, 200.000, 500.000 (phổ thông) và 250.000 (ưu tiên, chỉ vé tháng) | [1][3] | Đúng như mong đợi | Đạt |
| Đọc bốn quy tắc giá vé lượt | Buýt 3.000 + 450 đ/km, metro 8.000 + 850 đ/km, mỗi phương tiện có hai cách trả tiền | [2][3] | Đúng như mong đợi | Đạt |
| Đọc cách tính cự ly và làm tròn của bốn quy tắc | Điện tử: lên đến xuống, không làm tròn; tiền mặt buýt: đến cuối tuyến, làm tròn lên 1.000; tiền mặt metro: cặp ga, làm tròn lên 1.000 | [3] | Đúng như mong đợi | Đạt |
| Đọc trạng thái và hiệu lực của quy tắc và giá | Bốn quy tắc ở trạng thái đang áp dụng; cả tám dòng có hiệu lực từ 27/06/2025, không ngày kết thúc | [3] | Đúng như mong đợi | Đạt |
| Đọc hai văn bản căn cứ và hai phương thức | Hai quyết định 3316 và 3553 ở trạng thái chính thức; xe buýt mã 1, đường sắt đô thị mã 2 | [3] | Đúng như mong đợi | Đạt |
| Kiểm tra mọi dòng giá gắn với văn bản nào | Bốn quy tắc và bốn giá đều gắn Quyết định 3316, không dòng nào gắn Quyết định 3553 | [3] | Đúng như mong đợi | Đạt |
| Chèn dòng có phương thức hoặc văn bản không tồn tại | Cả ba lần chèn bị từ chối bởi ràng buộc liên kết | [2][3] | Đúng như mong đợi | Đạt |
| Xóa phương thức xe buýt hoặc Quyết định 3316 khi còn dòng con | Cả hai lần xóa bị từ chối | [2][3] | Đúng như mong đợi | Đạt |
| Kiểm tra chỉ mục và người tạo | Có ba chỉ mục cho ba liên kết; mọi dòng nạp do tài khoản hệ thống tạo | [3] | Đúng như mong đợi | Đạt |
| Đối chiếu dữ liệu nạp với công thức tại các số cố định | Metro điện tử 8.595 đ và 18.625 đ; buýt tiền mặt 1 km là 3.450 đ trước khi làm tròn lên 4.000 đ | [2] | Đúng như mong đợi | Đạt |

Tổng cộng 17 ca: 17 đạt, 0 không đạt, 0 chưa chạy [4]. Nhiệm vụ không thêm hàm chương trình nên không có ca kiểm thử đơn vị. Ca của chương trình tính cước (8.595 / 18.625 / 4.000) và của chia doanh thu (216.585 + 83.415) thuộc nhiệm vụ khác của cùng người phụ trách [4].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, số tiền nằm trong dữ liệu: đạt. Các quy tắc và mức giá được đọc ra từ cơ sở dữ liệu ở các ca về quy tắc giá và giá vé [4].

Mục tiêu 2, lưu đủ hai văn bản và hai phương thức: đạt, theo ca đọc văn bản và phương thức [4].

Mục tiêu 3, đúng giá trị của bảng 1.1: đạt, theo các ca về sản phẩm, giá vé và quy tắc giá [4].

Mục tiêu 4, mỗi dòng giá chỉ về một văn bản và không bị xóa nhầm: đạt, theo ca kiểm tra văn bản gắn và ca xóa [4]. Kết luận đối chiếu của bản đặc tả: khớp [3][4].

## 3.5. Giới hạn

Chức năng chỉ tạo và nạp danh mục. Chương trình tính cước, giao diện đọc giá, bảng giá sinh sẵn theo cặp ga và mô phỏng điều chỉnh giá chưa xây dựng [3]. Giá buýt cũ và ngày hiệu lực của giá vé theo thời gian còn chờ người duyệt, đã nêu ở mục 2.5 chương 2 [3].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Bản cập nhật cơ sở dữ liệu nạp danh mục giá | `V18__fare_catalog_seed.sql` | `server/src/main/resources/db/migration/` |
| Danh mục văn bản căn cứ | `tblLegalDocument` | bản cập nhật V18 |
| Danh mục phương thức vận tải | `tblTransportMode` | bản cập nhật V18 |
| Quy tắc giá vé lượt | `tblFareRule` | `V06__fare.sql`, dữ liệu ở V18 |
| Sản phẩm vé theo thời gian | `tblTicketProduct` | `V06__fare.sql`, dữ liệu ở V18 |
| Mức giá của sản phẩm | `tblTicketPrice` | `V06__fare.sql`, dữ liệu ở V18 |
| Lớp kiểm thử cập nhật | `SchemaMigrationTest` | `server/src/test/java/vn/unipass/SchemaMigrationTest.java` |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách nạp danh mục, giao diện không có, kết quả 17 ca đạt, đối chiếu bốn mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Thành phố Hà Nội, Phụ lục IV (`docs/database/can-cu-qd-3316.md`, mục 3.3).
[2] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 1 và 5 (`docs/database/04-fare-product-catalog.md`).
[3] Bản đặc tả nhiệm vụ seed giá vé đã được duyệt ngày 27/10/2026, mục 1, 2, 3 và đối chiếu ở mục 6 (`.vibe/UNI-23/SPECS.md`).
[4] Bản ghi kiểm thử của nhiệm vụ seed giá vé, 17 ca kịch bản và lần chạy ngày 27/10/2026 (`.vibe/UNI-23/TEST.md`).
[5] Kế hoạch triển khai nhiệm vụ seed giá vé, mục 1 và 2 (`.vibe/UNI-23/PLAN.md`).
