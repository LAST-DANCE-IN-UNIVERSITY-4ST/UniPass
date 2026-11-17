Trạng thái dán: Chưa chạy test đầy đủ (xem chương 3 mục 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm điểm duyệt hồ sơ của module Đo - Bảo
Người phụ trách: Tuấn Anh
Mã Jira: UNI-90
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng, mục 4b và 4c; thiết kế cơ sở dữ liệu nhóm bán vé và nhóm doanh thu bù trừ, nhật ký thay đổi thiết kế (xem danh sách cuối file)

# Chương 2 — Phân tích và thiết kế: hoàn tiền khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng

Chương này nêu tác nhân và yêu cầu, quy tắc hoàn tiền kèm ba ví dụ có số, luồng xử lý, dữ liệu liên quan, điều khoản cho khách, công thức trong bù trừ doanh thu và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Hoàn chênh lệch | Hoàn phần chênh lệch giá về ví khi hồ sơ miễn giảm được duyệt | Nhân viên duyệt hồ sơ, hệ thống | [1] |
| Hóa đơn hoàn tiền | Mỗi lần duyệt có một hóa đơn nội bộ, mỗi vé một dòng | Hành khách | [1] |
| Thông báo | Thông báo trong ứng dụng và thư điện tử, có nút xem hóa đơn | Hành khách | [1] |
| Chia doanh thu | Phần hoàn gắn vào từng tháng từ ngày duyệt, khi chạy phân bổ doanh thu | Cán bộ chạy phân bổ | [1] |
| Điều khoản | Nêu rõ chính sách và công thức hoàn khi chọn miễn giảm và khi xác nhận đơn | Hành khách | [1] |

Bảng 2.1. Yêu cầu của chức năng

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

| Quy tắc | Nội dung | Căn cứ |
|---|---|---|
| Vé được xét | Vé tháng, kể cả vé tháng đa phương thức, ở trạng thái đã phát hành hoặc đang dùng, còn hiệu lực đến ngày duyệt, mua theo giá phổ thông, mua sau lúc khách nộp hồ sơ và trước lúc duyệt. Vé ngày, vé tuần, vé lượt không hoàn. Vé hết hạn hoặc đã hủy không hoàn | [1] |
| Hiệu lực miễn giảm | Từ lúc hồ sơ được duyệt, không tính lùi về ngày mua | [1] |
| Giá của nhóm miễn giảm | Hồ sơ ưu tiên: giá ưu tiên của sản phẩm tại ngày mua. Hồ sơ miễn phí: 0 | [1] |
| Chênh lệch | Giá phổ thông đã trả trừ giá của nhóm miễn giảm | [1] |
| Số tiền hoàn | Vé chưa quẹt: toàn bộ chênh lệch. Vé đang dùng: chênh lệch nhân số ngày hiệu lực từ ngày duyệt (tính cả ngày duyệt) chia tổng số ngày hiệu lực, làm tròn xuống đến đồng | [1] |
| Hoàn về đâu | Về ví UniPass, tự động ngay sau khi việc duyệt đã lưu, như khi hủy vé | [1] |
| Lỗi khi hoàn | Việc duyệt vẫn thành công, lỗi chỉ được ghi nhật ký | [1] |
| Chống hoàn hai lần | Mỗi cặp (vé, hồ sơ) chỉ hoàn một lần | [1] |
| Ai chịu | Nhà vận hành chia doanh thu trên số tiền khách thực trả. Phần ngân sách bù chênh lệch nằm ngoài vé | [1][2] |

Bảng 2.2. Quy tắc hoàn tiền

Quy ước đã dùng và còn chờ người phụ trách xác nhận [1]: "còn hiệu lực" tính theo 30 ngày lịch từ ngày kích hoạt, nên vé có hạn muộn hơn nửa ngày vẫn có thể có số ngày còn lại bằng 0 và không hoàn. "Ngày nộp hồ sơ" là ngày tạo hồ sơ đang được duyệt, nên hồ sơ nộp lại sau khi bị từ chối mở một mốc mới.

**Hai hồ sơ nâng hạng.** Người phụ trách chốt ngày 17/11/2026: mỗi khách hưởng mức cao nhất tại một thời điểm [1]. Duyệt hồ sơ thứ hai có mức cao hơn thì hoàn tiếp phần chênh lệch mới phát sinh, bằng giá khách đang chịu trừ giá của nhóm mới, nhân số ngày còn lại từ ngày duyệt thứ hai chia tổng số ngày hiệu lực [1]. Khoản này cộng dồn vào tổng đã hoàn, tổng không vượt giá đã trả [1]. Hồ sơ có mức thấp hơn hoặc bằng thì không hoàn [1]. Giá khách đang chịu lấy từ dòng hoàn gần nhất của vé [1][3]. Việc chặn nộp nhiều hồ sơ cùng lúc thuộc biểu mẫu nộp hồ sơ và chưa làm [1].

**Ba ví dụ.** Các số trong ba ví dụ này là số giả định của đặc tả: giá phổ thông 200.000đ, giá ưu tiên 100.000đ, vé 30 ngày. Chúng không phải giá thật và không phải số khóa của dự án [1]. Giá thật của vé tháng đa phương thức là 500.000đ và 250.000đ [4].

Ví dụ A, vé đã quẹt, hiệu lực từ 20/10 đến 18/11, hồ sơ duyệt ngày 10/11. Chênh lệch là 100.000đ. Số ngày còn lại từ ngày duyệt là 9 trên tổng 30 ngày. Khoản hoàn là 100.000 × 9 ÷ 30 = 30.000đ [1]. Tháng 10 có 12 ngày, đã chia, giữ 80.000đ. Tháng 11 có 18 ngày, từ 120.000đ xuống còn 90.000đ. Tổng nhà vận hành nhận 170.000đ, bằng số tiền khách thực trả [1].

Ví dụ B, hiệu lực từ 25/10 đến 23/11, hồ sơ duyệt ngày 28/10. Còn 27 ngày, khoản hoàn là 90.000đ. Khoản này chia theo ngày thành 13.333đ cho tháng 10 (4 ngày) và 76.667đ cho tháng 11 (23 ngày). Phần dư được chia theo quy tắc số dư lớn nhất, hòa thì tháng sớm hơn [1].

Ví dụ C, vé chưa quẹt. Hoàn đủ chênh lệch 100.000đ. Khoản hoàn chia vào cả hai tháng của vé theo số ngày, khi vé được kích hoạt. Với vé mua ngày 5/11, duyệt ngày 8/11 và quẹt lần đầu ngày 12/11, hiệu lực từ 12/11 đến 11/12, tháng 11 có 19 ngày và tháng 12 có 11 ngày [1].

Lý do không trừ khoản hoàn chung vào tổng giá vé: phân bổ doanh thu chia lại giá vé theo ngày cho mọi tháng ở mỗi lần chạy, nên phần hoàn sẽ bị chia cả vào tháng đã chốt. Ở ví dụ A, trừ chung cho tháng 11 là 170.000 × 18 ÷ 30 = 102.000đ, cộng tháng 10 là 80.000đ, tổng 182.000đ, vượt tiền thực thu 12.000đ. Vì vậy khoản hoàn được gắn vào từng tháng từ ngày duyệt [1][3].

## 2.3. Luồng xử lý

1. Nhân viên duyệt hồ sơ miễn giảm [1].
2. Sau khi việc duyệt đã lưu, hệ thống hoàn tiền trong một giao dịch riêng: tìm vé đủ điều kiện, hoàn từng vé vào ví, ghi hóa đơn. Lỗi tạm thời được thử lại tối đa 3 lần, lỗi khác chỉ ghi nhật ký và không hủy việc duyệt [1].
3. Hệ thống phát thông báo trong ứng dụng kèm mã hóa đơn, và thông báo thư điện tử dạng HTML có nút "Xem hóa đơn" [1].
4. Khách bấm thông báo, mở trang hóa đơn. Chỉ chủ hóa đơn xem được, người khác nhận lỗi không tìm thấy [1].
5. Hủy một vé đã được hoàn chênh lệch chỉ hoàn phần còn lại, bằng giá đã trả trừ tổng đã hoàn [1][3].
6. Khi chạy phân bổ doanh thu, phần tháng của vé bằng giá chia theo ngày trừ phần hoàn của tháng đó. Công thức chia theo trọng số giữa các tuyến giữ nguyên [1][5].

Chưa có nút chạy lại việc hoàn khi lỗi. Việc hoàn chỉ có khóa chống lặp. Phần chạy lại được ghi là đã thiết kế nhưng chưa xây dựng [1].

## 2.4. Dữ liệu liên quan

Chức năng chỉ thêm dữ liệu, không bỏ hay đổi tên cột hoặc bảng nào. Người phụ trách duyệt thay đổi này ngày 17/11/2026 và nó được ghi trong nhật ký thay đổi thiết kế [3].

- Vé đã phát hành thêm hai thông tin: tổng số tiền đã hoàn (mặc định 0, không vượt giá đã trả) và ngày hiệu lực của lần hoàn gần nhất. Ngày này để trống với vé chưa quẹt, nghĩa là tính từ ngày kích hoạt [1][3].
- Hóa đơn hoàn tiền: một hóa đơn cho mỗi lần duyệt, gồm số hóa đơn riêng, tổng hoàn và số dư ví sau hoàn [3].
- Dòng hóa đơn: một dòng cho mỗi vé, ghi giá khách đang chịu, giá của nhóm mới và phần chênh lệch. Mỗi cặp (vé, hồ sơ) chỉ có một dòng [3].
- Mẫu thông báo hoàn tiền, gửi qua ứng dụng và thư điện tử [1].
- Tên tiếng Việt của từng nhóm miễn giảm thay cho mã trong giao diện và thông báo [1].

Một vé có thể có nhiều dòng hoàn khi khách có hai hồ sơ nâng hạng, và mỗi hóa đơn có nhiều dòng, mỗi dòng thuộc một vé [3].

## 2.5. Điều khoản cho khách

Ở bước chọn miễn giảm và bước xác nhận đơn có khung nêu rõ các điểm sau [1]:

- miễn giảm có hiệu lực từ lúc hồ sơ được duyệt;
- công thức hoàn và việc làm tròn xuống;
- vé chưa quẹt hoàn đủ chênh lệch;
- phần đã đi trước lúc duyệt không hoàn [1].

## 2.6. Công thức trong bù trừ doanh thu

Với vé đã được hoàn, phần tháng chia cho các tuyến bằng giá chia theo ngày trừ tổng các lần hoàn của tháng đó. Mỗi lần hoàn chia theo số ngày từ ngày hiệu lực của chính lần đó trở đi, theo quy tắc số dư lớn nhất, hòa thì tháng sớm hơn [3][5]. Tháng đã phân bổ trước ngày duyệt không đổi [5].

## 2.7. Điểm chưa chốt

- Quy ước 30 ngày lịch và mốc ngày nộp hồ sơ ở 2.2 chờ người phụ trách xác nhận [1].
- Cửa sổ phân bổ và việc hoàn cùng tính ngày theo giờ Việt Nam. Người phụ trách đã chốt dùng giờ Việt Nam cho cả ngày hiệu lực của hồ sơ và việc hoàn [1].
- Luật chỉ mở và phân bổ kỳ của tháng đã kết thúc đã được người phụ trách và cán bộ phụ trách bù trừ đồng ý ngày 17/11/2026. Mã chưa sửa, nên tháng hiện tại vẫn mở được. Khi luật được áp dụng, ca hiếm "tháng chứa ngày duyệt đã bị chia" không còn. Hiện ca đó được xử lý bằng việc vẫn hoàn tiền cho khách, ghi nhật ký và không tạo dòng điều chỉnh [1].
- Chưa xây dựng: dòng điều chỉnh âm cho kỳ bù trừ, luồng trợ giá của ngân sách cho phần chênh lệch của vé ưu tiên, hóa đơn và thông báo trên ứng dụng di động, tải hóa đơn dạng PDF, nút chạy lại việc hoàn [1].
- Chưa xây dựng, hai nhóm miễn giảm mới. Nhóm cán bộ, nhân viên văn phòng cần luồng mua theo tổ chức và hạng giá thứ ba, và đòi đổi một ràng buộc của bảng giá. Nhóm người có tài năng cần quyết định phê duyệt của Chủ tịch Ủy ban nhân dân Thành phố và quy định giấy tờ, thời hạn. Năm câu hỏi về hai nhóm này còn mở [1][2].

**Kết đoạn.** Chương này nêu năm yêu cầu, chín quy tắc hoàn tiền cùng ba ví dụ có số, sáu bước xử lý, dữ liệu thêm vào, điều khoản cho khách, công thức trong bù trừ doanh thu và các điểm chưa chốt.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, mục 4b (câu hỏi R1 đến R15 và câu trả lời ngày 17/11/2026, ghi chú sau rà soát), mục 4c (cách chia doanh thu, ba ví dụ) và các câu trả lời trong biên bản rà soát ngày 17/11/2026. (.vibe/UNI-90/SPECS.md)

[2] Căn cứ giá vé QĐ 3316, mục 2.5 (nguồn tiền của phần miễn, giảm theo Nghị quyết 07/2019/NQ-HĐND và hướng triển khai tiếp cho hai nhóm mới). (docs/database/can-cu-qd-3316.md)

[3] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 7 (nhật ký thay đổi thiết kế, các dòng ngày 17/11/2026). (docs/database/06-ticket-sales.md)

[4] Thiết kế cơ sở dữ liệu nhóm danh mục sản phẩm và giá vé, mục 4.5 (giá vé tháng đa phương thức). (docs/database/04-fare-product-catalog.md)

[5] Thiết kế cơ sở dữ liệu nhóm doanh thu bù trừ, nhật ký thay đổi thiết kế, dòng ngày 17/11/2026 về cách tính một cửa sổ phân bổ. (docs/database/08-revenue-clearing.md)
