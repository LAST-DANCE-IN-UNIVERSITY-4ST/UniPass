Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-25
Nguồn tham chiếu: đặc tả yêu cầu phần Giá vé và phần Bán vé, bảng giao diện giữa các module, thiết kế cơ sở dữ liệu phần sản phẩm vé và đối tượng ưu tiên (`docs/specs/tuan-anh/srs-04-gia.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/specs/architecture/03-giao-dien-module.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/03-passenger-identity-entitlement.md`)

# Chương 2 — Phân tích và thiết kế tra giá vé thời gian

Phần này nêu yêu cầu, quy tắc chọn hạng giá và dòng giá, điều kiện còn hiệu lực của đối tượng ưu tiên, luồng xử lý, dữ liệu dùng và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng tra giá vé thời gian

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-FARE-05 | Tra giá vé thời gian theo mã sản phẩm, hành khách, hạng giá và ngày | Phần bán vé | [1] |
| UP-SALE-03 | Hạng ưu tiên chỉ dùng khi sản phẩm cho phép và phần quản lý đối tượng xác nhận khách còn hiệu lực | Phần bán vé, phần quản lý đối tượng của Bảo | [2][3] |
| UP-SALE-02 | Kết quả mang mã dòng giá để chốt giá lên dòng đơn | Phần bán vé | [2] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Người gọi có thể để trống hạng giá để hệ thống tự chọn, hoặc nêu rõ phổ thông hay ưu tiên [4].

Bảng 2.2. Cách chọn hạng giá

| Hạng người gọi nêu | Sản phẩm cho ưu tiên | Khách được xác nhận | Kết quả |
|---|---|---|---|
| để trống | có | có | ưu tiên |
| để trống | có | không | phổ thông |
| để trống | không | bất kỳ | phổ thông |
| phổ thông | bất kỳ | bất kỳ | phổ thông |
| ưu tiên | có | có | ưu tiên |
| ưu tiên | không, hoặc khách chưa được xác nhận | | lỗi 422, không tự chuyển sang phổ thông |

Căn cứ của bảng: người gọi chọn hạng, hoặc để trống để tự chọn [4]. Khách không có mã hành khách coi như chưa được xác nhận, và hệ thống chỉ hỏi phần quản lý đối tượng khi câu trả lời có thể đổi hạng giá [5].

Một khách được xác nhận khi phần quản lý đối tượng thấy ba điều: hồ sơ đối tượng đã được duyệt, loại đối tượng thuộc nhóm ưu tiên (nhóm miễn vé không tính), và ngày hỏi nằm trong thời hạn của hồ sơ, tính cả ngày cuối [4]. Ngày hỏi là ngày tra giá, nên khách được xác nhận hôm nay chưa chắc được xác nhận vào ngày mai [4].

Dòng giá được chọn theo ba điều kiện: sản phẩm, hạng giá và ngày nằm trong khoảng hiệu lực. Cơ sở dữ liệu có ràng buộc loại trừ để tối đa một dòng khớp [1][6]. Ngày để trống thì lấy ngày hôm nay theo giờ Việt Nam [4].

Các lỗi: sản phẩm không có hoặc ngừng bán trả lỗi 404; không có dòng giá tại ngày hỏi trả lỗi 404; khách được xác nhận nhưng thiếu dòng giá ưu tiên cũng trả lỗi 404 và không lùi về giá thường [4].

Vé ngày và vé tuần chỉ có hạng phổ thông. Chỉ vé tháng cho phép giá ưu tiên [6].

Ví dụ có số. Vé tháng phổ thông là 500.000 đ; vé tháng ưu tiên là 250.000 đ, bằng một nửa giá thường của chính sản phẩm đó. Mã chỉ đọc con số 250.000 từ dòng giá, không tự nhân 0,5 [2][4][7].

## 2.3. Luồng xử lý

Một lời gọi tra giá đi theo các bước sau [4].

1. Phần bán vé gửi mã sản phẩm, mã hành khách (có thể trống), hạng giá (có thể trống) và ngày (có thể trống).
2. Hệ thống tìm sản phẩm theo mã. Không có hoặc ngừng bán thì trả lỗi 404.
3. Hệ thống xác định ngày; nếu trống thì lấy ngày hôm nay theo giờ Việt Nam.
4. Nếu câu trả lời có thể đổi hạng giá, hệ thống hỏi phần quản lý đối tượng của Bảo xem khách có được xác nhận vào ngày đó không.
5. Hệ thống chọn hạng giá theo bảng 2.2. Yêu cầu ưu tiên mà không đủ điều kiện thì trả lỗi 422.
6. Hệ thống tìm dòng giá theo sản phẩm, hạng và ngày. Không có thì trả lỗi 404.
7. Hệ thống ghi một dòng nhật ký nghiệp vụ và trả mã dòng giá, mã sản phẩm, hạng thực áp, số tiền và ngày.

Chức năng là một hàm trong chương trình máy chủ cho phần bán vé gọi, không có lời gọi qua HTTP [4].

## 2.4. Dữ liệu liên quan

Chức năng chỉ đọc hai danh mục: sản phẩm vé và giá của sản phẩm. Một sản phẩm có nhiều mức giá, mỗi mức giá thuộc một sản phẩm và một hạng [6]. Sản phẩm cho biết có cho phép giá ưu tiên hay không và còn bán hay không [6].

Hồ sơ đối tượng ưu tiên của hành khách thuộc module Đo (Bảo). Module Thu không đọc dữ liệu này mà chỉ hỏi qua một giao diện do Bảo cung cấp [3][4]. Khi giao diện thật chưa có, chương trình dùng một bản mặc định không xác nhận ai [4].

## 2.5. Điểm chưa chốt

Bản thật của giao diện hỏi đối tượng ưu tiên thuộc Bảo. Theo đặc tả, đến khi bản thật được nối, chưa khách nào nhận giá ưu tiên [4][8].

Giá vé tháng metro một tháng theo Quyết định 3553 (280.000 đ phổ thông, 140.000 đ ưu tiên) và vé dài hạn chưa có dữ liệu giá nên chưa tra được [4][8].

Hàm tin mã hành khách do người gọi đưa vào. Khi có lời gọi qua HTTP, mã này cần lấy từ phiên đăng nhập để tránh một người xem giá của người khác [8].

Nếu giá đổi đúng ngày giữa lúc hiển thị và lúc tạo đơn, hai giá có thể khác nhau. Đề xuất là bên bán vé tra lại giá ngay trong giao dịch tạo đơn [8].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu ba yêu cầu, bảng chọn hạng giá, điều kiện còn hiệu lực của đối tượng ưu tiên, bảy bước của một lời gọi, dữ liệu chỉ đọc và bốn điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, yêu cầu UP-FARE-05 (`docs/specs/tuan-anh/srs-04-gia.md`).
[2] Đặc tả yêu cầu phần Bán vé, mã UP-SRS-06, yêu cầu UP-SALE-02 và UP-SALE-03 (`docs/specs/tuan-anh/srs-06-ban-ve.md`).
[3] Bảng giao diện giữa các module, mục 2 và 3, dòng giao diện đối tượng ưu tiên (`docs/specs/architecture/03-giao-dien-module.md`).
[4] Bản đặc tả nhiệm vụ tra giá vé thời gian đã được duyệt ngày 27/10/2026, mục 1 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-25/SPECS.md`).
[5] Bản ghi kiểm thử của nhiệm vụ tra giá vé thời gian, các ca về khách không có mã hành khách (`.vibe/UNI-25/TEST.md`).
[6] Thiết kế cơ sở dữ liệu, quy tắc giá, sản phẩm vé và điều chỉnh giá, mục 4.4 và 4.5 (`docs/database/04-fare-product-catalog.md`).
[7] Thiết kế cơ sở dữ liệu, quy tắc giá, mục 4.5, và dữ liệu giá đã nạp ở chức năng danh mục giá (`docs/database/04-fare-product-catalog.md`).
[8] Bản đặc tả nhiệm vụ tra giá vé thời gian, mục 2 và các đề xuất bổ sung ở mục 6.3 (`.vibe/UNI-25/SPECS.md`).
