Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-38
Nguồn tham chiếu: Đặc tả Ví và thẻ (UP-WAL-02), tài liệu công nghệ và demo mục 2, tài liệu API nhóm Thu, bảng hành vi và câu hỏi nghiệp vụ của chức năng (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/api/thu.md`, `.vibe/UNI-38/SPECS.md`)

# Chương 1 — Ba màn hình hành khách: mua vé, thẻ và mã QR, gợi ý

Phần này nói vì sao hành khách cần ba màn hình trên điện thoại, các quy tắc hiển thị của từng màn hình, mục tiêu và phạm vi đã làm.

## 1.1. Bài toán

Các chức năng bán vé, thẻ ảo và gợi ý gói vé đã có phần máy chủ, nhưng hành khách chỉ dùng được khi có màn hình để thao tác. Nếu không có màn hình, các bước mua vé, xem thẻ và xem gợi ý phải chạy bằng lệnh kiểm thử, không phải do hành khách tự làm [4].

Chức năng này thêm ba màn hình cho hành khách trên điện thoại. Màn hình mua vé cho chọn gói, xem giá do máy chủ chốt và thanh toán bằng ví. Màn hình thẻ cho xem thẻ đang dùng và mã QR tự đổi mỗi 30 giây. Màn hình gợi ý cho xem gợi ý đổi gói rẻ hơn, chỉ đọc [1][4]. Không màn hình nào tính giá hay số tiền tiết kiệm; mọi số hiển thị lấy thẳng từ máy chủ [3].

## 1.2. Căn cứ pháp lý và quy định

Chức năng không dựa vào văn bản pháp luật. Căn cứ là đặc tả, tài liệu công nghệ và các quyết định của người phụ trách.

Bảng 1.1. Quy tắc hiển thị của ba màn hình

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Không tính giá ở giao diện | Màn hình hiện đúng số máy chủ trả, không tự tính giá | [3] |
| Giá chốt khi tạo đơn | Bước tạo đơn đã chốt giá của từng dòng theo ngày hôm nay và hạng khách, nên màn hình dùng chính bước này làm bước xem giá trước khi trả tiền | [2][4] |
| Mã QR | Thẻ ảo lấy mã QR mới mỗi 30 giây | [1][2] |
| Một thẻ đang dùng | Một tài khoản có tối đa một thẻ ứng dụng hoặc thẻ NFC đang hoạt động | [1] |
| Gợi ý hiển thị | Chỉ hiển thị gợi ý đang hiệu lực và chưa quá hạn; màn hình không có nút nhận hoặc bỏ | [4] |
| Ba gói đang bán | Vé ngày, vé tuần, vé tháng đa phương thức liên thông | [4] |
| Mua mỗi lần | Một gói mỗi lần | [4] |
| Số dư không đủ | Hiện lỗi và liên kết sang trang nạp ví | [4] |

## 1.3. Mục tiêu của chức năng

1. Hành khách chọn một gói, xem giá do máy chủ trả rồi trả bằng ví và thấy mã vé đã phát (mục 2.3 và 3.3) [4].
2. Hành khách tạo thẻ ảo nếu chưa có và xem mã QR tự đổi mỗi 30 giây (mục 2.3 và 3.3) [1][2].
3. Hành khách xem gợi ý gói rẻ hơn, hoặc thấy trạng thái trống khi chưa có (mục 2.3 và 3.3) [4].
4. Màn hình không tự tính giá hay mức tiết kiệm (mục 2.2 và 3.3) [3].
5. Thử lại sau lỗi mạng không tạo đơn hoặc lần trả tiền thứ hai (mục 2.2 và 3.3) [4].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: ba màn hình, hai lệnh đọc mới của máy chủ (tài khoản đi lại của người đăng nhập, gợi ý của người đăng nhập), thư viện vẽ mã QR [4].

Đã thiết kế nhưng chưa xây dựng: nạp ví trên màn hình mua vé (đã có trang ví riêng), nhận hoặc bỏ gợi ý, khóa thẻ, vé vật lý NFC, đăng ký lần đầu, đổi loại thẻ [4].

Spec không nêu khảo sát hệ thống tương tự trong nước.

**Kết đoạn.** Phần này nêu nhu cầu có màn hình cho hành khách, tám quy tắc hiển thị, năm mục tiêu và phạm vi đã làm của ba màn hình.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, yêu cầu UP-WAL-02 và phần mã QR thẻ ảo đổi mỗi 30 giây. (docs/specs/tuan-anh/srs-05-vi.md)
[2] Tài liệu API nhóm Thu, các lệnh về thẻ, đơn vé và thanh toán (sinh từ máy chủ đang chạy). (docs/api/thu.md)
[3] Tài liệu công nghệ và demo, mục 2: màn hình hiện đúng số máy chủ trả, không tự tính giá. (docs/specs/architecture/02-cong-nghe-va-demo.md)
[4] Bảng hành vi và câu hỏi nghiệp vụ của chức năng ba màn hình hành khách, các câu trả lời ngày 02/11/2026 và 03/11/2026. (.vibe/UNI-38/SPECS.md)
