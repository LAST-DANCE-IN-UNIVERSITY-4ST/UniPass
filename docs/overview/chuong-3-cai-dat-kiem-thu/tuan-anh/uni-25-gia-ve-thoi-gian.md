Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-25
Nguồn tham chiếu: bản đặc tả, kế hoạch triển khai và bản ghi kiểm thử của nhiệm vụ tra giá vé thời gian (`.vibe/UNI-25/SPECS.md`, `.vibe/UNI-25/PLAN.md`, `.vibe/UNI-25/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm tra giá vé thời gian

Phần này mô tả cách cài đặt chức năng tra giá vé thời gian, kết quả kiểm thử đơn vị và kiểm thử kịch bản, và đối chiếu với đặc tả.

## 3.1. Cách triển khai

Giao diện. Chức năng không có màn hình. Giao diện web chỉ hiển thị giá mà máy chủ trả [1].

Máy chủ. Quy tắc chọn hạng giá nằm ở một lớp thuần, không phụ thuộc Spring, nên kiểm thử được riêng. Lớp dịch vụ tra sản phẩm, hỏi giao diện đối tượng ưu tiên khi cần, gọi lớp chọn hạng, tra dòng giá và ghi nhật ký nghiệp vụ. Giao diện đối tượng ưu tiên do Bảo cung cấp được khai báo cùng một bản mặc định không xác nhận ai; bản mặc định chỉ được dùng khi ứng dụng chưa có bản thật [2].

Cơ sở dữ liệu. PostgreSQL 16. Chức năng không thêm bản cập nhật cơ sở dữ liệu và dùng dòng sản phẩm, dòng giá đã nạp ở chức năng danh mục giá. Truy vấn đọc giá theo sản phẩm, hạng giá và khoảng ngày hiệu lực bằng SQL gốc, vì cột khoảng ngày không ánh xạ vào lớp dữ liệu [2].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình và không có lời gọi qua HTTP, nên tài liệu API không đổi (đã kiểm sau khi sinh lại) [2][3]. Phần bán vé gọi hàm tra giá ngay trong chương trình máy chủ. Hàm này không có bảng lời gọi giao diện và máy chủ.

## 3.3. Kiểm thử

Kiểm thử chạy ngày 27/10/2026 trên Linux, JDK 21, PostgreSQL 16.13 bằng Docker, với cơ sở dữ liệu riêng tạo mới mỗi lần chạy [4]. Hàng đơn vị kiểm quy tắc chọn hạng; ca kịch bản gọi cả ứng dụng với dữ liệu thật. Ba lớp kiểm thử của chức năng cho 34 test đạt, và cả bộ test của dự án cho 202 test đạt, 0 lỗi, 0 bỏ qua [4].

Bảng 3.1. Kết quả kiểm thử đơn vị của quy tắc chọn hạng giá

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Hạng để trống, sản phẩm cho ưu tiên, khách được xác nhận | Hạng ưu tiên | [5] | Đúng như mong đợi | Đạt |
| Hạng để trống, khách chưa được xác nhận | Hạng phổ thông | [5] | Đúng như mong đợi | Đạt |
| Hạng để trống, sản phẩm không cho ưu tiên | Hạng phổ thông | [5] | Đúng như mong đợi | Đạt |
| Người gọi nêu hạng phổ thông | Giữ hạng phổ thông | [5] | Đúng như mong đợi | Đạt |
| Người gọi nêu hạng ưu tiên, đủ điều kiện | Hạng ưu tiên | [5] | Đúng như mong đợi | Đạt |
| Người gọi nêu hạng ưu tiên, khách chưa được xác nhận | Báo lỗi, không hạ về phổ thông | [5] | Đúng như mong đợi | Đạt |
| Người gọi nêu hạng ưu tiên, sản phẩm không cho ưu tiên | Báo lỗi | [5] | Đúng như mong đợi | Đạt |

Bảng 3.2. Kết quả kiểm thử kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Vé tháng, khách được xác nhận, tự chọn hạng | Hạng ưu tiên, 250.000 đ, mang mã dòng giá đúng; bằng một nửa giá thường | [5][6] | Đúng như mong đợi | Đạt |
| Vé tháng, khách được xác nhận nhưng nêu hạng phổ thông | 500.000 đ, hạng phổ thông | [5] | Đúng như mong đợi | Đạt |
| Khách chưa xác nhận, hoặc không có mã hành khách, để trống hạng | Hạng phổ thông | [5] | Đúng như mong đợi | Đạt |
| Nêu hạng ưu tiên khi khách chưa xác nhận, không có mã hành khách, hoặc với vé ngày, vé tuần | Báo lỗi 422 | [5] | Đúng như mong đợi | Đạt |
| Giá phổ thông của vé ngày, tuần, tháng | 50.000 đ; 200.000 đ; 500.000 đ | [6] | Đúng như mong đợi | Đạt |
| Thiếu dòng giá ưu tiên; ngày trước mọi dòng giá | Lỗi 404, không lùi về giá thường | [5] | Đúng như mong đợi | Đạt |
| Sản phẩm không có, ngừng bán, hoặc mã sản phẩm trống | Lỗi 404 | [5] | Đúng như mong đợi | Đạt |
| Đổi giá: ngày trước và sau ngày đổi; ngày để trống lúc 00:30 ngày 28/10 giờ Việt Nam | Ngày trước giữ giá cũ, ngày sau lấy giá mới; ngày trống lấy ngày 28/10 | [5] | Đúng như mong đợi | Đạt |
| Khách chỉ được xác nhận vào ngày 27/10, hỏi ngày 27/10 và ngày 28/10 | Ngày 27/10 hạng ưu tiên 250.000 đ; ngày 28/10 hạng phổ thông 500.000 đ | [5] | Đúng như mong đợi | Đạt |
| Chưa có giao diện thật, hạng để trống và hạng ưu tiên | Phổ thông 500.000 đ; báo lỗi | [5] | Đúng như mong đợi | Đạt |
| Đọc mã nguồn tìm số tiền ghi cứng và phép tính giá ưu tiên | Không còn số tiền cứng, không có phép nhân hay chia ra giá ưu tiên | [5] | Kiểm bằng đọc mã, không có | Đạt |

Tổng cộng: 7 hàng đơn vị và 20 ca kịch bản, trong đó 19 ca chạy tự động và 1 ca kiểm bằng đọc mã. Đạt 27, không đạt 0, chưa chạy 0 [4].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, đúng giá vé ngày, tuần, tháng từ bảng giá: đạt, theo ca giá phổ thông và ca đọc mã [4].

Mục tiêu 2, vé tháng ưu tiên 250.000 đ bằng 50% giá thường: đạt [4].

Mục tiêu 3, chỉ khách được xác nhận mới nhận giá ưu tiên: đạt, theo các ca không đủ điều kiện và ca hỏi đúng ngày [4].

Mục tiêu 4, kết quả mang mã dòng giá: đạt [4].

Mục tiêu 5, không có dòng giá thì báo lỗi: đạt [4]. Kết luận đối chiếu của đặc tả: khớp [5].

Đặc tả ghi nhận hai điểm nhỏ chấp nhận cho bản demo: mã hành khách được ghi vào nhật ký nghiệp vụ ở bản xây dựng đầu, và mỗi lần tra giá ghi một dòng nhật ký bằng một giao dịch riêng [5]. Mục thứ nhất đã được bỏ sau đợt rà soát và kiểm thử chạy lại [4][5].

## 3.5. Giới hạn

Hàm tin mã hành khách do người gọi đưa vào, nên khi có lời gọi qua HTTP cần lấy mã từ phiên đăng nhập [5]. Giá vé tháng metro một tháng theo Quyết định 3553 và vé dài hạn chưa có dữ liệu giá [5]. Việc ghi một dòng nhật ký mỗi lần tra giá cần xem lại khi có tải lớn [5].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Hàm tra giá vé thời gian | `TicketPriceService`, `TicketPriceServiceImpl`, `getTimePassPrice` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Quy tắc chọn hạng giá | `RiderClassSelector` | `server/src/main/java/vn/unipass/service/calculator/` |
| Hạng giá phổ thông, ưu tiên | `RiderClass` | `server/src/main/java/vn/unipass/enums/` |
| Sản phẩm và giá trong chương trình | `TicketProduct`, `TicketPrice`, `TicketProductRepository`, `TicketPriceRepository` | `server/src/main/java/vn/unipass/entity/`, `repository/` |
| Giao diện hỏi đối tượng ưu tiên | `EntitlementService` | `server/src/main/java/vn/unipass/service/` |
| Bản mặc định không xác nhận ai | `DenyAllEntitlementService` | `server/src/main/java/vn/unipass/service/impl/` |
| Kết quả tra giá | `TicketPriceQuote` | `server/src/main/java/vn/unipass/dto/response/ticket/` |
| Lỗi không có sản phẩm, không có dòng giá, hạng ưu tiên không được phép | `TICKET_PRODUCT_NOT_FOUND`, `TICKET_PRICE_NOT_FOUND`, `PRIORITY_PRICE_NOT_ALLOWED` | `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| Kiểm thử quy tắc chọn hạng | `RiderClassSelectorTest` | `server/src/test/java/vn/unipass/service/calculator/` |
| Kiểm thử kịch bản | `TicketPriceScenarioTest`, `TicketPriceDefaultEntitlementScenarioTest` | `server/src/test/java/vn/unipass/fare/` |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt tra giá vé thời gian, kết quả 7 hàng đơn vị và 20 ca kịch bản đều đạt, đối chiếu năm mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Quy tắc kiến trúc của dự án: giao diện web hiển thị số do máy chủ trả (`CLAUDE.md`, mục Architecture).
[2] Kế hoạch triển khai nhiệm vụ tra giá vé thời gian, danh sách tệp và thiết kế (`.vibe/UNI-25/PLAN.md`).
[3] Bản đặc tả nhiệm vụ tra giá vé thời gian đã được duyệt ngày 27/10/2026, mục 1 và câu trả lời về lời gọi HTTP ở mục 4 (`.vibe/UNI-25/SPECS.md`).
[4] Bản ghi kiểm thử của nhiệm vụ tra giá vé thời gian, các lần chạy ngày 27/10/2026, lần chạy lại sau rà soát cho 34 test và 202 test (`.vibe/UNI-25/TEST.md`).
[5] Bản đặc tả nhiệm vụ tra giá vé thời gian, mục 1, 4 và đối chiếu ở mục 6 (`.vibe/UNI-25/SPECS.md`).
[6] Quyết định 3316/QĐ-UBND ngày 27/06/2025, Phụ lục IV, và đặc tả yêu cầu phần Bán vé, UP-SALE-03 (`docs/database/can-cu-qd-3316.md`, mục 3.3; `docs/specs/tuan-anh/srs-06-ban-ve.md`).
