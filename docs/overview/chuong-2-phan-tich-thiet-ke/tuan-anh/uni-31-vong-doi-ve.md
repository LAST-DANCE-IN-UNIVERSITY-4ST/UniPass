Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-31
Nguồn tham chiếu: Đặc tả Bán vé, thiết kế cơ sở dữ liệu nhóm Bán vé mục 4.4, tài liệu giao diện giữa các module, bảng câu hỏi nghiệp vụ, kế hoạch triển khai và hai báo cáo đánh giá của chức năng (`.vibe/UNI-31/`)

# Chương 2 — Phân tích và thiết kế vòng đời vé thời gian

Phần này nêu yêu cầu, quy tắc, thứ tự xử lý của hai hàm kiểm vé và kích hoạt vé, dữ liệu dùng lại, các quyết định thiết kế và điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Tác nhân là phần đo chuyến đi của hệ thống, gọi chức năng mỗi khi hành khách quẹt lên xe hoặc vào ga (tap-in). Lúc gọi không có người đăng nhập; phần đo chuyến đi gọi trực tiếp trong cùng tiến trình máy chủ, không qua HTTP [3][4].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-SALE-09 | Vé chuyển từ đã phát hành sang đang dùng ở lần quẹt đầu; hết hạn thì chuyển sang hết hạn | Phần đo chuyến đi | [1] |
| Kiểm hạn | Cho biết vé thời gian của một tài khoản còn hạn tại một thời điểm; chỉ kiểm hạn, không kiểm tuyến | Phần đo chuyến đi | [4][5] |
| Gọi lặp | Gọi lại khi vé đã đang dùng thì không đổi gì, vì mỗi lần quẹt có thể gọi nhiều lần | Phần đo chuyến đi | [4] |
| Không trừ ví | Không nhánh nào trừ ví | Phần đo chuyến đi | [5][7] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Lần quẹt hợp lệ đầu tiên ghi thời điểm kích hoạt, thời điểm bắt đầu bằng thời điểm kích hoạt, và hạn bằng thời điểm bắt đầu cộng số ngày hiệu lực của sản phẩm. Phép cộng tính theo lịch ngày, không cộng ngày lễ [2].

Số ngày hiệu lực của ba sản phẩm bán ra là 1 ngày cho vé ngày, 7 ngày cho vé tuần và 30 ngày cho vé tháng [6]. Ví dụ lấy từ kiểm thử: vé tháng kích hoạt ở thời điểm quẹt t có hạn bằng t cộng 30 ngày; vé ngày có hạn bằng t cộng 1 ngày [6].

Vé còn ở trạng thái đã phát hành luôn được coi là còn hạn vì chưa bắt đầu đếm ngày. Vé đang dùng còn hạn khi thời điểm quẹt không sau hạn; đúng thời điểm hạn vẫn còn hiệu lực. Vé ở các trạng thái khác (hết hạn, hủy, hoàn tiền, dùng hết) không còn hạn [4][6].

Vé thời gian không bao giờ làm ví bị trừ ở chức năng này [5][7].

Không có vé thời gian nào đang dùng được là kết quả bình thường, không phải lỗi hệ thống: hàm kiểm hạn trả "không", còn hàm kích hoạt báo vé không dùng được [4][6].

## 2.3. Luồng xử lý

Cả hai hàm đi qua các bước sau [4][6].

1. Hệ thống đọc các vé đã phát hành hoặc đang dùng của tài khoản.
2. Hệ thống chọn một vé. Trước hết là vé đang dùng còn hạn tại thời điểm quẹt có hạn xa nhất. Nếu không có, chọn vé đã phát hành mua gần nhất. Nếu cả hai nhóm rỗng nhưng có một vé đang dùng đã quá hạn, hệ thống vẫn chọn vé đó để bước 4 ghi hết hạn.
3. Nếu không có vé nào, hàm kiểm hạn trả "không" và hàm kích hoạt báo lỗi vé không dùng được.
4. Nếu vé đang dùng đã quá hạn, hệ thống ghi hết hạn ngay lúc đó, không chờ tiến trình riêng.
5. Hàm kiểm hạn trả kết quả theo trạng thái sau bước 4. Hàm này chỉ đọc, ngoài việc tự ghi hết hạn.
6. Hàm kích hoạt: nếu vé đã đang dùng thì trả nguyên, không ghi; nếu vé đã phát hành thì ghi thời điểm kích hoạt, thời điểm bắt đầu, hạn, đổi trạng thái sang đang dùng và lưu.

Khi hai lần quẹt gần nhau cùng ghi hết hạn lên một vé và xung đột phiên bản dòng, hệ thống đọc lại và thử lại tối đa 3 lần; hết số lần thì trả lỗi xung đột cập nhật. Giao diện này không có bộ điều khiển HTTP để dịch lỗi hạ tầng, nên không để lỗi của khung phần mềm lộ ra phần đo chuyến đi [7].

## 2.4. Dữ liệu liên quan

Chức năng dùng lại dữ liệu đã có: trạng thái vé, thời điểm kích hoạt, thời điểm bắt đầu và hạn của vé đã phát, cùng số ngày hiệu lực của sản phẩm [2]. Một tài khoản đi lại có thể có nhiều vé, mỗi vé thuộc một tài khoản [2]. Không thêm bảng hay cột nào [4].

## 2.5. Quyết định thiết kế

Hai hàm riêng, một hàm đọc và một hàm ghi, thay vì một hàm gộp, để hàm kiểm hạn không có tác dụng phụ ngoài ý muốn; người phụ trách chấp nhận theo đề xuất ngày 02/11/2026 [4]. Không có tiến trình định kỳ quét vé hết hạn; hàm tự so hạn và ghi hết hạn ngay lúc gọi, và không đổi trạng thái phân bổ doanh thu, việc đó thuộc chức năng phân bổ riêng [4]. Khi hệ thống tự ghi mà không có người đăng nhập, người ghi là tài khoản hệ thống [4].

Hai lỗi do vòng đánh giá thứ nhất tìm ra đã được sửa. Thứ nhất, bản đầu chọn nhầm một vé đang dùng đã quá hạn và chặn một vé đã phát hành còn dùng được; bản sửa chỉ xét vé đang dùng còn hạn tại thời điểm quẹt, và khi hòa thì chọn theo mã vé để kết quả ổn định. Thứ hai, lỗi xung đột phiên bản của hạ tầng có thể lộ ra ngoài; bản sửa thêm cơ chế thử lại nêu ở mục 2.3. Vòng đánh giá thứ hai cho 3 trên 3 tiêu chí và nêu thêm ca còn thiếu là kích hoạt đồng thời, đã được bổ sung kiểm thử [7].

## 2.6. Điểm chưa chốt

Chữ ký hai hàm đã ghi vào tài liệu giao diện giữa các module để người phụ trách phần đo chuyến đi đọc; chưa có mã nào ở phần đó gọi thật vì phần quẹt chưa xây dựng [3][4]. Quy tắc chọn vé khi có nhiều vé là đề xuất của chức năng, cần xác nhận lại khi phần đo chuyến đi nối vào [4]. Số lần thử lại là 3 là lựa chọn kỹ thuật của vòng đánh giá, không phải số do đặc tả chốt; cần xác nhận lại nếu tải đồng thời tăng cao [7].

**Kết đoạn.** Phần này nêu bốn yêu cầu, các quy tắc về hạn và kiểm hạn, sáu bước xử lý, dữ liệu dùng lại, các quyết định thiết kế kèm hai lỗi đã sửa và các điểm chưa chốt của vòng đời vé thời gian.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-09. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[2] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, Đơn hàng và Thanh toán, mục 4.4 (vé đã phát). (docs/database/06-ticket-sales.md)
[3] Tài liệu giao diện giữa các module, dòng về giao diện vòng đời vé. (docs/specs/architecture/03-giao-dien-module.md)
[4] Bảng câu hỏi nghiệp vụ của chức năng vòng đời vé, các câu trả lời ngày 02/11/2026. (.vibe/UNI-31/SPECS.md)
[5] Quy tắc nghiệp vụ đã chốt của dự án: vé thời gian chỉ kiểm hạn khi quẹt lên, không trừ ví. (CLAUDE.md)
[6] Báo cáo kiểm thử của chức năng, bảng ca kịch bản và hàng đơn vị. (.vibe/UNI-31/TEST.md)
[7] Báo cáo đánh giá vòng một và vòng hai của chức năng. (.vibe/UNI-31/REVIEW.md, .vibe/UNI-31/REVIEW-2.md)
