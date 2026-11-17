Trạng thái dán: Chưa chạy test đầy đủ (xem chương 3 mục 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm điểm duyệt hồ sơ của module Đo - Bảo
Người phụ trách: Tuấn Anh
Mã Jira: UNI-90
Nguồn tham chiếu: Nghị quyết 07/2019/NQ-HĐND, Điều 2 khoản 3 và Điều 7 khoản 4; Nghị quyết 92/2026/NQ-HĐND; bảng giá vé; tài liệu phân tích yêu cầu của chức năng, mục 4b, 4c, 4d (xem danh sách cuối file)

# Chương 1 — Cơ sở: hoàn tiền khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng

Chương này nêu bài toán của khách mua vé tháng trước khi hồ sơ miễn giảm được duyệt, các văn bản làm căn cứ, năm mục tiêu và phạm vi của chức năng.

## 1.1. Bài toán

Khách mua vé tháng trong lúc hồ sơ miễn giảm còn chờ nhân viên duyệt phải trả giá đầy đủ, vì giá của vé được chốt ngay lúc đặt đơn. Vé tháng đa phương thức có giá phổ thông 500.000đ và giá ưu tiên 250.000đ [3]. Trước chức năng này, khi hồ sơ được duyệt sau đó, hệ thống không hoàn khoản chênh lệch. Việc duyệt hồ sơ cũng không đối chiếu với các vé đã mua trước đó [4].

Cách duy nhất còn lại là hủy vé chưa dùng rồi mua lại. Với vé đã quẹt thì không có cách nào [4]. Chức năng thêm việc hoàn phần chênh lệch về ví của khách ngay sau khi hồ sơ được duyệt [4].

## 1.2. Căn cứ pháp lý và quy định

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Miễn tiền vé | Miễn tiền vé cho người có công, người khuyết tật, người cao tuổi, trẻ em dưới 6 tuổi, nhân khẩu thuộc hộ nghèo | [1] |
| Hỗ trợ 50% vé tháng | Ngân sách Thành phố hỗ trợ 50% giá vé tháng cho học sinh, sinh viên, công nhân các khu công nghiệp | [1] |
| Dự toán ngân sách | Hằng năm trình Hội đồng nhân dân bố trí dự toán ngân sách để triển khai chính sách | [1] |
| Hoàn tiền và hiệu lực lùi | Nghị quyết không có điều khoản hoàn tiền, không có hiệu lực lùi và không nêu kênh chi trả của ngân sách cho nhà vận hành | [1] |
| Hiệu lực miễn giảm | Có hiệu lực từ lúc hồ sơ được duyệt, không truy hoàn cho các lượt quẹt trước đó | [4] |

Bảng 1.1. Căn cứ và quy định áp dụng cho việc hoàn tiền

Vì nghị quyết không nói về hoàn tiền, các quy tắc hoàn tiền ở chương 2 là quyết định của người vận hành dự án ngày 17/11/2026, không phải điều khoản của nghị quyết [1][4]. Nghị quyết 07/2019/NQ-HĐND Điều 2 khoản 3 do Quyết định 3316 và Quyết định 5290/QĐ-UBND viện dẫn cho việc miễn, giảm giá vé [1]. Cổng văn bản pháp luật ghi nghị quyết hết hiệu lực một phần nhưng không liệt kê điều nào [1].

## 1.3. Mục tiêu của chức năng

Mỗi mục tiêu trả lời được bằng đạt hoặc chưa đạt ở chương 3 [4]:

1. Hoàn đúng phần chênh lệch về ví cho vé tháng đủ điều kiện, khi hồ sơ miễn giảm được duyệt (mục 2.2 và 3.3) [4].
2. Số tiền hoàn là số nguyên đồng, làm tròn xuống, và không bị hoàn hai lần (mục 2.2 và 3.3).
3. Khách nhận hóa đơn hoàn tiền, thông báo trong ứng dụng và thư điện tử (mục 2.3 và 3.3).
4. Phần doanh thu chia cho nhà vận hành tính trên số tiền khách thực trả, và các tháng đã chia không bị đổi (mục 2.2 và 3.3).
5. Khách được thông báo điều khoản hoàn tiền khi mua vé (mục 2.2 và 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng [4]: hoàn tiền cho vé tháng, kể cả vé tháng đa phương thức, của khách có hồ sơ miễn giảm loại ưu tiên hoặc miễn phí được duyệt; hoàn về ví; hóa đơn; thông báo và thư điện tử; màn hóa đơn trên web.

Đã thiết kế nhưng chưa xây dựng [1][4]:

- hai nhóm miễn giảm mới: cán bộ, nhân viên văn phòng ngoài khu công nghiệp, hỗ trợ 30% vé tháng mua tập thể (Nghị quyết 07/2019/NQ-HĐND Điều 2 khoản 3 điểm d), và người có tài năng cùng thành viên gia đình, hỗ trợ 100% tiền vé (Nghị quyết 92/2026/NQ-HĐND, Quy định Điều 9 khoản 4) [1][2];
- hóa đơn trên ứng dụng di động;
- luồng trợ giá của ngân sách;
- dòng điều chỉnh âm cho kỳ bù trừ.

Điểm chưa được chốt: người phụ trách chưa trả lời năm câu hỏi về hai nhóm mới, gồm cách mua của nhóm văn phòng, giá của nhóm 30%, cách xác định thành viên gia đình, giấy tờ chứng minh và thời hạn, và có làm nhóm người có tài năng hay không [4].

**Kết đoạn.** Chương này nêu bài toán, các quy định trong nghị quyết và quyết định của người vận hành, năm mục tiêu, phạm vi đã xây dựng và hai nhóm miễn giảm chưa xây dựng.

## Tài liệu tham chiếu

[1] Căn cứ giá vé QĐ 3316, mục 2.5 (đối tượng miễn và giảm theo Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019 và Quyết định 5290/QĐ-UBND ngày 09/10/2024, nguồn tiền theo toàn văn nghị quyết do người vận hành dán ngày 17/11/2026). (docs/database/can-cu-qd-3316.md)

[2] Danh mục văn bản căn cứ, dòng về Quyết định 5290/QĐ-UBND và Nghị quyết 92/2026/NQ-HĐND ngày 27/01/2026, Điều 9 khoản 4. (docs/database/van-ban-can-cu.md)

[3] Thiết kế cơ sở dữ liệu nhóm danh mục sản phẩm và giá vé, mục 4.5 (giá vé tháng đa phương thức 500.000đ phổ thông, 250.000đ ưu tiên). (docs/database/04-fare-product-catalog.md)

[4] Tài liệu phân tích yêu cầu của chức năng, mục 4b (hoàn tiền khi duyệt miễn giảm, câu trả lời ngày 17/11/2026), mục 4c (cách chia doanh thu) và mục 4d (hai nhóm miễn giảm mới). (.vibe/UNI-90/SPECS.md)
