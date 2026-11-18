Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-31
Nguồn tham chiếu: Đặc tả Bán vé (UP-SALE-09), thiết kế cơ sở dữ liệu nhóm Bán vé mục 4.4, tài liệu giao diện giữa các module, bảng câu hỏi nghiệp vụ của chức năng (`docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/database/06-ticket-sales.md`, `docs/specs/architecture/03-giao-dien-module.md`, `.vibe/UNI-31/SPECS.md`)

# Chương 1 — Vòng đời vé thời gian

Phần này nói vé ngày, vé tuần, vé tháng đã mua bắt đầu có hạn dùng từ lúc nào, và phần đo chuyến đi hỏi hạn vé qua đâu khi hành khách quẹt lên xe hoặc vào ga.

## 1.1. Bài toán

Vé thời gian được phát ra ở trạng thái đã phát hành nhưng chưa có ngày hiệu lực [2]. Nếu hạn dùng tính từ lúc mua, hành khách mua trước rồi dùng sau sẽ mất những ngày chưa đi. Vì vậy thiết kế đặt hạn bắt đầu ở lần quẹt hợp lệ đầu tiên, không phải lúc mua [2].

Chức năng này làm hai việc: chuyển vé từ đã phát hành sang đang dùng ở lần quẹt đầu và tính ngày hết hạn; và trả lời cho phần đo chuyến đi câu hỏi vé của tài khoản này còn hạn không [1][3]. Phần đo chuyến đi thuộc một người phụ trách khác, nên hai bên nối nhau qua một giao diện riêng [3].

## 1.2. Căn cứ pháp lý và quy định

Chức năng không dựa vào văn bản pháp luật. Căn cứ là yêu cầu của đặc tả và thiết kế cơ sở dữ liệu.

Bảng 1.1. Quy tắc vòng đời vé thời gian

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Kích hoạt | Vé tháng chuyển từ đã phát hành sang đang dùng ở lần quẹt đầu; hết hạn thì chuyển sang hết hạn | [1] |
| Ngày hiệu lực | Lần quẹt hợp lệ đầu ghi thời điểm kích hoạt; hạn bằng thời điểm bắt đầu cộng số ngày hiệu lực của sản phẩm, tính theo lịch ngày, không cộng ngày lễ | [2] |
| Số ngày hiệu lực | Vé ngày 1 ngày, vé tuần 7 ngày, vé tháng 30 ngày | [4][6] |
| Quẹt lên xe hoặc vào ga | Chỉ kiểm vé còn hạn; không trừ ví | [5][7] |
| Vé chưa quẹt | Luôn coi là còn hạn, vì chưa bắt đầu đếm ngày | [4] |
| Vé quá hạn | Bị từ chối; hệ thống tự ghi hết hạn ở lần gọi phát hiện, không có tiến trình chạy riêng | [4] |

Ca kiểm tra đã chốt: quẹt lần đầu với vé đã phát hành thì vé thành đang dùng [1].

## 1.3. Mục tiêu của chức năng

1. Kích hoạt vé ở lần quẹt đầu và đặt hạn đúng 1, 7 hoặc 30 ngày (mục 2.2 và 3.3) [2][6].
2. Trả lời đúng vé còn hạn hay không, từ chối vé quá hạn (mục 2.3 và 3.3) [1].
3. Gọi lại khi vé đã đang dùng thì không đổi gì (mục 2.3 và 3.3).
4. Không trừ ví ở nhánh nào (mục 2.2 và 3.3) [5].
5. Hai lần quẹt gần nhau trên cùng một vé không làm lỗi hạ tầng lộ ra phần đo chuyến đi (mục 2.3 và 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: giao diện hai hàm cho phần đo chuyến đi, gồm kiểm vé còn hạn và kích hoạt ở lần quẹt đầu [4].

Đã thiết kế nhưng chưa xây dựng: tiến trình quét vé quá hạn và đẩy trạng thái phân bổ doanh thu khi vé hết hạn; phần đo chuyến đi gọi giao diện này (chưa có mã nào gọi thật) [4].

Điểm này chưa được chốt: quy tắc chọn vé khi một tài khoản có nhiều vé thời gian cùng lúc là đề xuất của chức năng, chưa có nguồn nghiệp vụ nào chốt riêng [4].

**Kết đoạn.** Phần này nêu sự cố mất ngày khi tính hạn từ lúc mua, sáu quy tắc vòng đời vé, năm mục tiêu và phạm vi đã làm của chức năng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-09 và bảng ca kiểm tra mục 4. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[2] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, Đơn hàng và Thanh toán, mục 4.4 (vé đã phát). (docs/database/06-ticket-sales.md)
[3] Tài liệu giao diện giữa các module, dòng về giao diện vòng đời vé. (docs/specs/architecture/03-giao-dien-module.md)
[4] Bảng câu hỏi nghiệp vụ của chức năng vòng đời vé, các câu trả lời ngày 02/11/2026. (.vibe/UNI-31/SPECS.md)
[5] Quy tắc nghiệp vụ đã chốt của dự án: vé thời gian chỉ kiểm hạn khi quẹt lên, không trừ ví. (CLAUDE.md)
[6] Dữ liệu danh mục sản phẩm vé: số ngày hiệu lực 1, 7, 30 của ba sản phẩm bán ra, đã ghi trong bảng ca kiểm thử. (.vibe/UNI-31/TEST.md)
[7] Thiết kế cơ sở dữ liệu nhóm 06, mục 6 (quy tắc vé thời gian chỉ kiểm hạn khi quẹt lên). (docs/database/06-ticket-sales.md)
