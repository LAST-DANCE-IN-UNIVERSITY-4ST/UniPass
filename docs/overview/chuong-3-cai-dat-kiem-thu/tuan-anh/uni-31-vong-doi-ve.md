Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-31
Nguồn tham chiếu: Bảng câu hỏi nghiệp vụ, kế hoạch triển khai, báo cáo kiểm thử và hai báo cáo đánh giá của chức năng (`.vibe/UNI-31/`)

# Chương 3 — Cài đặt và thử nghiệm vòng đời vé thời gian

Phần này mô tả cách cài đặt hai hàm kiểm vé và kích hoạt vé, kết quả của 14 ca kịch bản và 13 hàng đơn vị, và các giới hạn còn lại.

## 3.1. Cách triển khai

Giao diện: chức năng không có màn hình và không có lệnh gọi HTTP. Spec không nêu phần này.

Máy chủ: một giao diện hai hàm trong cùng tiến trình, một bản cài giữ luồng và giao dịch, một lớp tính toán thuần cho các quy tắc (còn hạn, cộng số ngày hiệu lực, chọn vé khi có nhiều vé), một bộ chuyển đổi kết quả và hai mã lỗi mới: vé không dùng được, và xung đột cập nhật đồng thời [1][2]. Mỗi lần gọi chạy trong một giao dịch riêng. Vé đang dùng đã quá hạn được ghi hết hạn ngay trong giao dịch đọc. Khi xung đột phiên bản dòng xảy ra, bản cài đọc lại và thử lại tối đa 3 lần rồi mới trả lỗi xung đột, nên không có lỗi hạ tầng nào lộ ra phần đo chuyến đi [3].

Cơ sở dữ liệu: PostgreSQL 16. Không có bản di chuyển mới; chức năng dùng lại bảng vé đã phát và bảng sản phẩm vé [1].

## 3.2. Giao diện và giao tiếp

Không có màn hình và không có lệnh gọi HTTP. Hai hàm được phần đo chuyến đi gọi trực tiếp trong tiến trình. Tài liệu API không đổi sau khi cài đặt [2].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Kiểm vé thời gian của một tài khoản còn hạn tại thời điểm quẹt; chỉ đọc, ngoài việc tự ghi hết hạn | Hàm kiểm hạn, nhận mã tài khoản đi lại và thời điểm quẹt, trả đúng hoặc sai (tên hàm ở mục 3.6) | Giao diện vòng đời vé |
| Kích hoạt vé ở lần quẹt đầu, trả mã vé, trạng thái, thời điểm bắt đầu và hạn | Hàm kích hoạt ở lần quẹt đầu, nhận mã tài khoản đi lại và thời điểm quẹt (tên hàm ở mục 3.6) | Giao diện vòng đời vé |

## 3.3. Kiểm thử

Các ca sinh từ đặc tả và chạy trên PostgreSQL 16 thật trong Docker, Linux, JDK 21. Kiểm thử gọi trực tiếp giao diện như phần đo chuyến đi sẽ gọi, không qua HTTP và không đăng nhập. Báo cáo kiểm thử không ghi ngày chạy [2].

Bảng 3.1. Kết quả các ca kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Mua vé ngày, vé ở trạng thái đã phát hành; kích hoạt ở thời điểm quẹt t | Đang dùng; thời điểm kích hoạt và bắt đầu bằng t; hạn bằng t cộng 1 ngày | UP-SALE-09 [4]; số ngày hiệu lực 1 [2] | Đạt | Đạt |
| Mua vé tuần, kích hoạt | Hạn bằng t cộng 7 ngày | Số ngày hiệu lực 7 [2] | Đạt | Đạt |
| Mua vé tháng, kích hoạt | Hạn bằng t cộng 30 ngày | Số ngày hiệu lực 30 [2] | Đạt | Đạt |
| Vé vừa phát, chưa quẹt; hỏi còn hạn | Còn hạn | Quy tắc vé chưa quẹt [5] | Đạt | Đạt |
| Vé ngày đang dùng, hỏi còn hạn cùng ngày, trước hạn | Còn hạn | Quy tắc kiểm hạn [5] | Đạt | Đạt |
| Vé ngày đang dùng, hỏi còn hạn sau hạn 1 ngày | Không còn hạn (vé hết hạn bị từ chối) | Ca kiểm tra đã chốt [4] | Đạt | Đạt |
| Vé đã đang dùng, kích hoạt lần hai ở thời điểm khác | Trạng thái, thời điểm bắt đầu và hạn không đổi; không lỗi | Quy tắc gọi lặp [5] | Đạt | Đạt |
| Tài khoản không có vé đã phát hành hoặc đang dùng (chưa mua, hoặc vé hết hạn, hủy, hoàn tiền, dùng hết) | Hàm kiểm hạn trả không; hàm kích hoạt báo vé không dùng được | Quy tắc không có vé [5] | Đạt | Đạt |
| Vé đang dùng quá hạn, hỏi còn hạn | Không còn hạn; đọc lại thấy vé đã hết hạn, không cần tiến trình riêng | Quy tắc tự ghi hết hạn [5] | Đạt | Đạt |
| Tài khoản có vé đang dùng còn hạn và một vé đã phát hành mua sau | Chọn vé đang dùng còn hạn, không đụng vé đã phát hành | Quy tắc chọn vé [5] | Đạt | Đạt |
| Kiểm tĩnh bản cài: có tham chiếu dịch vụ ví không | Không có kết quả; không phụ thuộc ví | Quy tắc không trừ ví [6] | Đạt, không có kết quả | Đạt |
| Vé đang dùng đã quá hạn (chưa dọn) cạnh một vé đã phát hành còn dùng được | Không bị chặn bởi vé hết hạn; chọn và kích hoạt vé đã phát hành | Quy tắc chọn vé sau vòng đánh giá một [7] | Đạt | Đạt |
| Năm luồng cùng lúc hỏi còn hạn trên một vé đang dùng đã quá hạn | Cả năm trả không, không luồng nào lỗi hạ tầng; vé cuối cùng là hết hạn | Yêu cầu không lộ lỗi hạ tầng [7] | Đạt | Đạt |
| Năm luồng cùng lúc kích hoạt một vé đã phát hành | Cả năm trả cùng trạng thái, bắt đầu và hạn; không luồng nào lỗi; vé cuối cùng đang dùng | Ca bổ sung của vòng đánh giá hai [7] | Đạt | Đạt |

Bảng 3.2. Kết quả các hàng kiểm thử đơn vị (16 test cho 13 hàng: 15 của lớp tính toán và 1 của bộ chuyển đổi)

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Hỏi còn hạn theo trạng thái: đã phát hành; đang dùng so với hạn; bốn trạng thái còn lại | Đã phát hành luôn còn hạn; đang dùng so đúng hướng; bốn trạng thái kia không còn hạn | Quy tắc kiểm hạn [5] | Đạt | Đạt |
| Cộng số ngày hiệu lực 1, 7, 30 ngày | Đúng số ngày theo lịch, không cộng ngày lễ | Thiết kế bán vé mục 4.4 [2] | Đạt | Đạt |
| Chọn vé: ưu tiên vé đang dùng; không có thì vé đã phát hành mới nhất; rỗng | Đúng thứ tự; rỗng không phải lỗi | Quy tắc chọn vé [5] | Đạt | Đạt |
| Bộ chuyển đổi chép bốn trường kết quả | Bằng đúng giá trị trên vé, không tính lại | Quy tắc chuyển đổi [6] | Đạt | Đạt |
| Chọn vé khi có vé đang dùng quá hạn và vé đã phát hành còn dùng được | Chọn vé đã phát hành | Quy tắc chọn vé sau vòng đánh giá một [7] | Đạt | Đạt |
| Chọn vé khi chỉ có một vé đang dùng quá hạn | Vẫn trả vé đó để nơi gọi ghi hết hạn | Quy tắc tự ghi hết hạn [5] | Đạt | Đạt |

Tổng hợp: 14 ca kịch bản đạt, 0 không đạt, 0 chưa chạy; 13 hàng đơn vị đạt. Chạy riêng từng lớp: lớp tính toán 15 trên 15, bộ chuyển đổi 1 trên 1, kịch bản 13 trên 13 (ca kiểm tĩnh không tính). Cả bộ dự án 548 trên 548, 0 lỗi, 0 thất bại [2].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (kích hoạt ở lần quẹt đầu, hạn 1, 7, 30 ngày): đạt, ba ca vé ngày, tuần, tháng. Mục tiêu 2 (kiểm hạn đúng, từ chối vé quá hạn): đạt, các ca vé chưa quẹt, còn hạn, quá hạn. Mục tiêu 3 (gọi lặp không đổi gì): đạt. Mục tiêu 4 (không trừ ví): đạt, kiểm tĩnh bản cài không phụ thuộc dịch vụ ví. Mục tiêu 5 (không lộ lỗi hạ tầng khi quẹt đồng thời): đạt, hai ca năm luồng [2]. Kết luận đối chiếu: khớp đặc tả, sau khi sửa hai lỗi của vòng đánh giá một và bổ sung ca của vòng hai [4][7].

## 3.5. Giới hạn

Chưa có phần đo chuyến đi nào gọi giao diện này, nên chưa chạy qua một lần quẹt thật [4]. Quy tắc chọn vé khi có nhiều vé và số lần thử lại là 3 là lựa chọn của chức năng, chưa có nguồn nghiệp vụ chốt [4][7]. Không có tiến trình quét vé quá hạn, nên vé chỉ được ghi hết hạn khi có người gọi; trạng thái phân bổ doanh thu khi vé hết hạn thuộc chức năng phân bổ riêng [4].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Giao diện vòng đời vé | TicketLifecycle | server/src/main/java/vn/unipass/service |
| Bản cài giao diện | TicketLifecycleServiceImpl | server/src/main/java/vn/unipass/service/impl |
| Quy tắc thuần: còn hạn, cộng ngày, chọn vé | TicketLifecycleCalculator | server/src/main/java/vn/unipass/service/calculator |
| Kết quả kích hoạt | TicketActivationResult | server/src/main/java/vn/unipass/dto/response/ticket |
| Bộ chuyển đổi kết quả | TicketLifecycleMapper | server/src/main/java/vn/unipass/mapper |
| Hàm kiểm hạn | isUsable(transitAccountId, at) | TicketLifecycle |
| Hàm kích hoạt ở lần quẹt đầu | activateOnFirstTap(transitAccountId, at) | TicketLifecycle |
| Truy vấn vé theo tài khoản và trạng thái | findByTransitAccountIdAndStatusIn | PassengerTicketRepository trong server/src/main/java/vn/unipass/repository |
| Mã lỗi vé không dùng được | PASSENGER_TICKET_NOT_USABLE | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Mã lỗi xung đột cập nhật | CONCURRENT_UPDATE_CONFLICT | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Cơ chế thử lại | withRetry, MAX_ATTEMPTS | TicketLifecycleServiceImpl |
| Bảng vé đã phát, bảng sản phẩm vé | tblPassengerTicket, tblTicketProduct | server/src/main/resources/db/migration (bản 08 và 06) |
| Kiểm thử | TicketLifecycleCalculatorTest, TicketLifecycleMapperTest, TicketLifecycleScenarioTest | server/src/test |

**Kết đoạn.** Phần này nêu cách cài đặt, hai hàm gọi, 14 ca kịch bản và 13 hàng đơn vị đều đạt, đối chiếu năm mục tiêu, các giới hạn và bảng tham chiếu mã nguồn của vòng đời vé thời gian.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng vòng đời vé. (.vibe/UNI-31/PLAN.md)
[2] Báo cáo chạy kiểm thử của chức năng vòng đời vé, gồm số ngày hiệu lực 1, 7, 30 và kết quả chạy cả bộ. (.vibe/UNI-31/TEST.md)
[3] Báo cáo đánh giá vòng một, phát hiện về xung đột phiên bản. (.vibe/UNI-31/REVIEW.md)
[4] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-09 và bảng ca kiểm tra mục 4; thiết kế cơ sở dữ liệu nhóm 06 mục 4.4. (docs/specs/tuan-anh/srs-06-ban-ve.md, docs/database/06-ticket-sales.md)
[5] Bảng câu hỏi nghiệp vụ của chức năng vòng đời vé, các câu trả lời ngày 02/11/2026. (.vibe/UNI-31/SPECS.md)
[6] Quy tắc nghiệp vụ đã chốt của dự án: vé thời gian chỉ kiểm hạn khi quẹt lên, không trừ ví. (CLAUDE.md)
[7] Báo cáo đánh giá vòng một và vòng hai. (.vibe/UNI-31/REVIEW.md, .vibe/UNI-31/REVIEW-2.md)
