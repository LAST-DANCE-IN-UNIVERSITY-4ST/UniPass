Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-24
Nguồn tham chiếu: bản đặc tả, kế hoạch triển khai và bản ghi kiểm thử của nhiệm vụ tính cước (`.vibe/UNI-24/SPECS.md`, `.vibe/UNI-24/PLAN.md`, `.vibe/UNI-24/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm tính cước

Phần này mô tả cách chức năng tính cước được cài đặt, lời gọi báo cước, kết quả kiểm thử đơn vị và kiểm thử kịch bản, và đối chiếu với đặc tả.

## 3.1. Cách triển khai

Giao diện. Giao diện web chỉ hiển thị số tiền mà máy chủ trả, không tự tính cước [1].

Máy chủ. Chương trình dùng Spring Boot 3.4 và Java 21. Công thức nằm ở một lớp tính toán thuần số nguyên, không phụ thuộc Spring hay đồng hồ, nên kiểm thử được riêng. Lớp dịch vụ chọn dòng giá, gọi công thức, ghi nhật ký nghiệp vụ và báo lỗi. Lớp điều khiển nhận lời gọi và trả kết quả theo khuôn phản hồi chung [2].

Cơ sở dữ liệu. PostgreSQL 16. Chức năng không thêm bản cập nhật cơ sở dữ liệu và dùng bốn dòng quy tắc giá đã nạp ở chức năng danh mục giá. Truy vấn đọc quy tắc giá nối với danh mục phương thức, lọc theo ngày hiệu lực và trạng thái bằng SQL gốc, vì cột khoảng ngày không ánh xạ vào lớp dữ liệu [2][3].

Thay đổi đi kèm: bỏ lớp hằng số tiền cũ để không còn số tiền trong mã, và cấu hình để số thực bị từ chối bằng lỗi 400 cho mọi lời gọi [2][4].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình. Bảng 3.1 liệt kê lời gọi công khai duy nhất; hai thao tác còn lại (tra giá một km, tính lại theo dòng giá đã lưu) chỉ gọi trong cùng chương trình [2].

Bảng 3.1. Lời gọi báo cước vé lượt

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Báo cước một chuyến từ phương thức, cách trả tiền, cự ly mét và ngày (tùy chọn) | POST /api/v1/fares/quote | Công khai, không cần đăng nhập |

Phản hồi gồm số tiền, mã và số định danh dòng giá, giá mở cửa, giá một km, cách trả tiền, ngày và mô tả công thức. Lỗi 400 khi đầu vào sai, 404 khi không có dòng giá [2][4].

## 3.3. Kiểm thử

Kiểm thử chạy ngày 27/10/2026 trên Linux, JDK 21, PostgreSQL 16.13 bằng Docker, với cơ sở dữ liệu riêng tạo mới mỗi lần chạy [5]. Hàng đơn vị kiểm công thức thuần; ca kịch bản gọi cả ứng dụng với dữ liệu thật. Cả bộ test của dự án cho 168 test đạt, 0 lỗi, 0 bỏ qua [5].

Bảng 3.2. Kết quả kiểm thử đơn vị của công thức

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Metro 700 m, điện tử | 8.595 đ | [6] | Đúng như mong đợi | Đạt |
| Metro 12.500 m, điện tử | 18.625 đ | [6] | Đúng như mong đợi | Đạt |
| Buýt 1.000 m, tiền mặt | 4.000 đ | [6] | Đúng như mong đợi | Đạt |
| Buýt điện tử 1.234 m | 3.555 đ, phần lẻ 0,3 đ bị cắt | [7] | Đúng như mong đợi | Đạt |
| Phần nghìn đồng của metro 700 m | 8.595.000 | [8] | Đúng như mong đợi | Đạt |
| Làm tròn lên khi số đã tròn nghìn | Không cộng thêm 1.000 | [6] | Đúng như mong đợi | Đạt |
| Cự ly âm | Bị từ chối, không trả số | [7] | Đúng như mong đợi | Đạt |
| Kiểu làm tròn gần nhất chưa hỗ trợ | Báo lỗi không hỗ trợ | [7] | Đúng như mong đợi | Đạt |

Bảng 3.3. Kết quả kiểm thử kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Ba số bắt buộc qua lời gọi báo cước | 8.595 đ; 18.625 đ; 4.000 đ | [6] | Đúng như mong đợi | Đạt |
| Buýt điện tử 1.000 m | 3.450 đ, không làm tròn lên nghìn | [8][6] | Đúng như mong đợi | Đạt |
| Metro tiền mặt 700 m | 9.000 đ (8.595 làm tròn lên nghìn) | [6] | Đúng như mong đợi | Đạt |
| Buýt điện tử 1.234 m và cự ly 0 m | 3.555 đ; 3.000 đ (chỉ giá mở cửa) | [7][8] | Đúng như mong đợi | Đạt |
| Phản hồi mang mã dòng giá, giá mở cửa 8.000 đ, giá một km 850 đ; BRT như buýt | Đủ các trường; BRT ra 3.450 đ | [7][9] | Đúng như mong đợi | Đạt |
| Không gửi ngày, lúc 00:30 ngày 28/10 giờ Việt Nam | Lấy dòng giá của ngày 28/10 theo giờ Việt Nam | [7] | Đúng như mong đợi | Đạt |
| Ngày trước mọi dòng giá | Lỗi 404, không có số tiền | [7] | Đúng như mong đợi | Đạt |
| Thiếu cách trả, cự ly âm, cự ly 1000.5, thiếu phương thức | Cả bốn lỗi 400 | [7] | Đúng như mong đợi | Đạt |
| Đổi giá: dòng cũ đóng ngày 01/11/2026, dòng mới 3.500 đ + 500 đ/km | Ngày 31/10: 3.450 đ; ngày 01/11: 4.000 đ | [7] | Đúng như mong đợi | Đạt |
| Tính lại theo dòng đã đóng; dòng nháp; dòng đã ngừng | 3.450 đ; dòng nháp bị từ chối; dòng ngừng bị bỏ qua | [7] | Đúng như mong đợi | Đạt |
| Tra giá một km của buýt, metro, BRT | Buýt và BRT 3.000 đ + 450 đ/km; metro 8.000 đ + 850 đ/km | [6][7] | Đúng như mong đợi | Đạt |
| Hai dòng của buýt khác giá; thiếu dòng tiền mặt | Lỗi 409; lỗi 404 | [7] | Đúng như mong đợi | Đạt |
| Đọc mã nguồn tìm số tiền ghi cứng | Không còn lớp hằng số tiền và không còn số tiền cứng trong mã tính toán | [8] | Kiểm bằng đọc mã, không còn số cứng | Đạt |

Tổng cộng: 8 hàng đơn vị và 18 ca kịch bản, trong đó 17 ca chạy tự động qua 24 test và 1 ca kiểm bằng đọc mã. Đạt 26, không đạt 0, chưa chạy 0 [5].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, cước từ dòng giá đang hiệu lực: đạt, theo ca đọc mã và các ca đổi giá [5].

Mục tiêu 2, ba số kiểm chứng: đạt, ở cả kiểm thử đơn vị và kiểm thử kịch bản [5].

Mục tiêu 3, điện tử không làm tròn và tiền mặt làm tròn lên: đạt [5].

Mục tiêu 4, đổi giá không làm sai ngày đi trước ngày đổi: đạt [5].

Mục tiêu 5, không có dòng giá thì báo lỗi: đạt, ca ngày trước mọi dòng giá trả lỗi 404 [5]. Kết luận đối chiếu của đặc tả: khớp [7].

## 3.5. Giới hạn

Chức năng nhận cự ly từ nơi gọi, nên đúng cự ly (lên đến xuống hay lên đến cuối tuyến) do nơi gọi chịu trách nhiệm [7]. Chưa có chức năng quản trị đổi giá; dòng giá mới được thêm như dữ liệu. Giá buýt cũ chưa nạp, và kiểu làm tròn gần nhất chưa hỗ trợ [7].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Lớp điều khiển báo cước | `FareController` | `server/src/main/java/vn/unipass/controller/` |
| Lớp dịch vụ chọn dòng giá | `FareServiceImpl` | `server/src/main/java/vn/unipass/service/impl/` |
| Công thức thuần số nguyên | `FareCalculator` | `server/src/main/java/vn/unipass/service/calculator/` |
| Quy tắc giá trong chương trình | `FareRule`, `FareRuleRepository` | `server/src/main/java/vn/unipass/entity/`, `repository/` |
| Cách trả tiền, kiểu làm tròn | `PaymentClass`, `FareRoundingMode` | `server/src/main/java/vn/unipass/enums/` |
| Lỗi không có dòng giá, hai dòng khác giá, làm tròn chưa hỗ trợ | `FARE_RULE_NOT_FOUND`, `FARE_RULE_CONFLICT`, `FARE_ROUNDING_UNSUPPORTED` | `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| Giá một km theo phương thức | `FareWeightRateResponse`, `getFareWeightRate` | `server/src/main/java/vn/unipass/dto/response/fare/`, dịch vụ giá |
| Tính lại theo dòng đã lưu | `quoteByFareRuleId` | dịch vụ giá |
| Kiểm thử công thức | `FareCalculatorTest` | `server/src/test/java/vn/unipass/service/calculator/` |
| Kiểm thử kịch bản | `FareQuoteScenarioTest` | `server/src/test/java/vn/unipass/fare/` |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt tính cước, lời gọi báo cước, kết quả 8 hàng đơn vị và 18 ca kịch bản đều đạt, đối chiếu năm mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Quy tắc kiến trúc của dự án: giao diện web hiển thị số do máy chủ trả và không tự tính cước (`CLAUDE.md`, mục Architecture), và bản đặc tả nhiệm vụ tính cước, mục 1.11 (`.vibe/UNI-24/SPECS.md`).
[2] Kế hoạch triển khai nhiệm vụ tính cước, danh sách tệp và thiết kế (`.vibe/UNI-24/PLAN.md`).
[3] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 4.2 (`docs/database/04-fare-product-catalog.md`).
[4] Bản đặc tả nhiệm vụ tính cước đã được duyệt ngày 27/10/2026, mục 1.10 và 2 (`.vibe/UNI-24/SPECS.md`).
[5] Bản ghi kiểm thử của nhiệm vụ tính cước, các lần chạy ngày 27/10/2026, lần chạy 14:34 cho 168 test đạt (`.vibe/UNI-24/TEST.md`).
[6] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, UP-FARE-03 và UP-FARE-04 (`docs/specs/tuan-anh/srs-04-gia.md`).
[7] Bản đặc tả nhiệm vụ tính cước đã được duyệt ngày 27/10/2026, mục 1, 4 và đối chiếu ở mục 6 (`.vibe/UNI-24/SPECS.md`).
[8] Thiết kế cơ sở dữ liệu, quy tắc giá, mục 1, và thiết kế sự kiện thu soát vé, mục 4.4 C (`docs/database/04-fare-product-catalog.md`, `docs/database/07-afc-events-rides.md`).
[9] Thiết kế cơ sở dữ liệu, doanh thu và bù trừ, ví dụ tuyến BRT (`docs/database/08-revenue-clearing.md`).
