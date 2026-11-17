Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-30
Nguồn tham chiếu: Đặc tả Bán vé (UP-SALE-01, 02, 03, 05), thiết kế cơ sở dữ liệu nhóm Bán vé, tài liệu công nghệ và demo mục 3, bảng câu hỏi nghiệp vụ của chức năng (`docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/database/06-ticket-sales.md`, `.vibe/UNI-30/SPECS.md`)

# Chương 1 — Đơn vé, thanh toán và phát hành vé

Phần này nói vì sao hệ thống lưu đơn và dòng đơn khi hành khách mua vé thời gian, các quy tắc về giá, thanh toán và phát vé, mục tiêu và phạm vi đã làm.

## 1.1. Bài toán

Hành khách chọn vé ngày, vé tuần hoặc vé tháng rồi trả tiền từ ví. Trong bản demo, vé tháng giá 500.000 đồng cho hành khách phổ thông và 250.000 đồng cho đối tượng ưu tiên [3]. Bảng giá có thể đổi theo thời gian. Nếu hệ thống chỉ trừ tiền mà không lưu giá đã áp dụng lúc đặt, khi bảng giá đổi thì không còn chứng cứ hành khách đã mua với giá nào [1].

Chức năng này lưu mỗi lần mua thành một đơn gồm các dòng, ghi giá đã chốt ở từng dòng. Khi hành khách trả tiền, hệ thống trừ ví đúng tổng đơn rồi phát vé. Hành khách chỉ nhìn thấy một thao tác thanh toán; hệ thống ghi lại đơn, thanh toán, dòng sổ cái và vé để đối chiếu về sau [1][2].

## 1.2. Căn cứ pháp lý và quy định

Các số tiền vé trong chức năng là giá của bản demo, không lấy từ một quyết định giá của thành phố [3]. Quy tắc nghiệp vụ lấy từ đặc tả và thiết kế cơ sở dữ liệu.

Bảng 1.1. Quy tắc đơn vé, thanh toán và phát vé

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Lưu đơn | Hệ thống lưu đơn, dòng đơn, vé đã phát và thanh toán | [1] |
| Giá chốt lúc đặt | Giá dòng đơn chốt theo sản phẩm, đối tượng và ngày hiệu lực; đổi bảng giá sau đó không đổi đơn cũ | [1] |
| Giá ưu tiên | Khách có ưu tiên đã duyệt, sản phẩm cho phép, được giá ưu tiên; vé tháng ưu tiên bằng 50% giá thường của chính sản phẩm (250.000 đồng so với 500.000 đồng) | [1][3] |
| Thanh toán | Mỗi lần trả tiền là một dòng thanh toán gắn với đơn; thanh toán bằng ví ghi một dòng ghi nợ vào sổ cái | [2] |
| Trạng thái đơn | Chờ thanh toán, đã thanh toán, đã phát vé | [2] |
| Số vé | Dòng đơn số lượng N phát đúng N vé | [1][2] |
| Hạn dùng | Vé thời gian phát ra chưa có ngày hiệu lực; hạn bắt đầu ở lần quẹt đầu | [2][3] |
| Gửi lại cùng khóa | Không tạo thêm đơn, không trừ tiền lần hai | [1] |
| Giới hạn đợt này | Mỗi dòng một vé, tối đa 3 dòng mỗi đơn, mỗi sản phẩm một dòng | [4] |

Ca kiểm tra đã chốt: hành khách ưu tiên mua vé tháng phải trả đúng 250.000 đồng, và đổi bảng giá sau đó không làm đổi đơn đã đặt [1].

## 1.3. Mục tiêu của chức năng

1. Tạo đơn nhiều dòng với giá chốt theo bảng giá và hạng khách (mục 2.2 và 3.3).
2. Thanh toán đơn bằng ví đúng tổng đơn và phát vé (mục 2.3 và 3.3).
3. Đổi bảng giá sau khi đặt không làm đổi đơn cũ (mục 2.2 và 3.3).
4. Gửi lại cùng khóa chống gửi trùng không tạo thêm đơn và không trừ tiền lần hai (mục 2.3 và 3.3).
5. Thanh toán lỗi không để lại dấu vết (mục 2.3 và 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: tạo đơn, thanh toán đơn bằng ví, phát vé thời gian chưa có hạn dùng, kiểm quyền của người mua [4].

Đã thiết kế nhưng chưa xây dựng: đọc lại, liệt kê hoặc hủy đơn, hoàn tiền, thanh toán qua cổng thanh toán, bán qua quầy, mua hộ người khác [4][1].

Điểm này chưa được chốt: việc xác định hành khách ưu tiên trong chức năng hiện chạy qua một hàm giả của kiểm thử, vì phần xác minh đối tượng chưa nối vào. Spec không nêu thời điểm nối.

**Kết đoạn.** Phần này nêu sự cố mất chứng cứ giá khi chỉ trừ tiền, chín quy tắc của đơn vé, năm mục tiêu và phạm vi đã làm của chức năng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-01, 02, 03, 05, mục 1.5, mục 3 và mục 4. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[2] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, Đơn hàng và Thanh toán, mục 3, 4.2 đến 4.5 và mục 5. (docs/database/06-ticket-sales.md)
[3] Tài liệu công nghệ và demo, mục 3 (bảng giá demo) và mục 4 (luồng demo). (docs/specs/architecture/02-cong-nghe-va-demo.md)
[4] Bảng câu hỏi nghiệp vụ của chức năng đơn vé, các câu trả lời ngày 30/10/2026. (.vibe/UNI-30/SPECS.md)
