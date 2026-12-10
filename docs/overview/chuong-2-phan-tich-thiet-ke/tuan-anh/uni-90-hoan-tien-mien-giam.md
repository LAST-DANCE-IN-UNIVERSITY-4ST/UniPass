Trạng thái dán: Chưa khớp spec (xem chương 3 mục 3.4 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm điểm duyệt hồ sơ của module Đo - Bảo
Người phụ trách: Tuấn Anh
Mã Jira: UNI-90 (phần C, mở lại 08/12/2026; thay phần B hoàn tiền của 17/11/2026)
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng, mục 4e; thiết kế cơ sở dữ liệu nhóm bán vé và nhóm doanh thu bù trừ, nhật ký thay đổi thiết kế dòng 08/12/2026 (xem danh sách cuối file). Tên file giữ nguyên "hoàn tiền miễn giảm" vì đổi tên cần người vận hành quyết; nội dung đã đổi.

> **Cập nhật 10/12/2026 (UNI-97 mục 4.16, Q110):** quy tắc chặn mua vé tháng khi hồ sơ chờ duyệt trong trang này **đã bị bỏ**. Hồ sơ chờ duyệt vẫn mua được mọi vé giá phổ thông; vé đó dùng đến hết hạn, không hoàn, không đổi giá lùi. Xem `uni-97-dang-ky-mien-giam.md`. Phần còn lại của trang giữ như lúc viết (08/12/2026). Các tên `ENTITLEMENT_REVIEW_PENDING`, `blockedByPendingReview`, `refuseWhenReviewPending`, `refuseMonthlyPassWhenReviewPending` nhắc trong trang này **đã gỡ khỏi mã** (`.vibe/UNI-97/PLAN.md` mục 16.1; kiểm bằng `docs/api`, không còn trường `blockedByPendingReview`). Hồ sơ nộp có thêm duyệt từng phần, xem `uni-97-dang-ky-mien-giam.md`.

# Chương 2 — Phân tích và thiết kế: không hoàn chênh lệch, chặn mua vé tháng khi hồ sơ miễn giảm đang chờ duyệt

Chương này nêu tác nhân và yêu cầu, quy tắc chặn mua kèm hai ví dụ có số, luồng xử lý, dữ liệu bị bỏ và dữ liệu giữ lại, câu chữ cho khách, việc chia doanh thu và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Chặn vé tháng khi chờ duyệt | Khách có hồ sơ miễn giảm chờ duyệt không đặt và không thanh toán được đơn có vé tháng | Hành khách, hệ thống | Quyết định của người vận hành 08/12/2026; tham chiếu [1][2] |
| Báo rõ trên màn mua vé | Vé tháng bị khóa chọn kèm một câu giải thích. Vé ngày và vé tuần chọn được | Hành khách | Quyết định của người vận hành 08/12/2026 |
| Một hồ sơ chờ tại một thời điểm | Khách đang có hồ sơ chờ không nộp thêm hồ sơ khác | Hành khách | Quyết định thiết kế vận hành 08/12/2026, chưa có văn bản quy phạm riêng |
| Duyệt không hoàn tiền | Việc duyệt hồ sơ chỉ đặt ngày hiệu lực và gửi thông báo đã duyệt | Nhân viên duyệt hồ sơ, hệ thống | Quyết định của người vận hành 08/12/2026; các nguồn không có điều khoản hoàn [3][4] |
| Hủy vé hoàn giá đã trả | Giữ nguyên chức năng có từ trước | Hành khách | Chức năng có sẵn |
| Chia doanh thu giữ nguyên | Bỏ bước trừ phần hoàn, không đổi kết quả chia | Cán bộ chạy phân bổ | Số khóa của dự án |

Bảng 2.1. Yêu cầu của chức năng

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

| Quy tắc | Nội dung | Căn cứ |
|---|---|---|
| Hồ sơ nào khóa | Mọi hồ sơ miễn giảm đang chờ duyệt, thuộc loại nào cũng khóa, kể cả loại miễn phí | Quyết định của người vận hành 08/12/2026 |
| Vé nào bị chặn | Mọi vé tháng ở mọi hạng giá, gồm vé tháng đa phương thức. Vé ngày, vé tuần, vé lượt không bị chặn. Lý do: chỉ chặn vé tháng ưu đãi thì khách chờ duyệt vẫn mua được vé tháng giá phổ thông rồi mất khoản chênh, đúng ca không có hoàn | Quyết định của người vận hành 08/12/2026; tham chiếu [2]; vé ngày và vé tuần một giá [3] |
| Đơn hỗn hợp | Đơn có một vé tháng cùng vé ngày hoặc vé tuần bị từ chối cả đơn, không tạo dòng nào | Quyết định của người vận hành 08/12/2026 |
| Hai thời điểm chặn | Lúc đặt đơn, và lúc thanh toán một đơn có vé tháng đã đặt từ trước khi khách nộp hồ sơ. Đơn đã đặt vẫn giữ, thanh toán được sau khi hồ sơ được xử lý | Quyết định của người vận hành 08/12/2026 |
| Thứ tự kiểm tra | Khách đang có quyền miễn phí còn hiệu lực nhận thông báo riêng rằng không cần mua vé, kiểm tra này đi trước | Quy tắc có sẵn của dự án, quyền miễn phí không mua vé |
| Khi nào mở khóa | Ngay khi hồ sơ được duyệt hoặc bị từ chối. Không đặt hạn chờ riêng: hồ sơ quá 03 ngày làm việc chưa duyệt vẫn khóa, và đó là lỗi xử lý của nhân viên | Quyết định của người vận hành 08/12/2026; hạn 03 ngày [1] |
| Rút hồ sơ | Đã thiết kế, chưa xây dựng: code chưa có chức năng khách rút hồ sơ chờ | Quyết định của người vận hành 08/12/2026 |
| Vé đã mua | Giữ nguyên, quẹt vào ra như thường. Chỉ việc mua vé tháng mới bị chặn | Lời của người vận hành 08/12/2026, chưa có văn bản quy phạm riêng |
| Duyệt hồ sơ | Hiệu lực từ lúc duyệt, ngày tính theo giờ Việt Nam. Không hoàn tiền | Quyết định của người vận hành 08/12/2026 |
| Hủy vé | Hoàn giá đã trả về ví | Chức năng có sẵn |

Bảng 2.2. Quy tắc chặn mua vé tháng

Ví dụ một. Khách nộp hồ sơ sinh viên và đang chờ. Khách muốn mua vé tháng đa phương thức, giá phổ thông 500.000đ [1]. Hệ thống từ chối đơn, ví không bị trừ. Khi hồ sơ được duyệt, khách đặt lại và nhận giá ưu tiên 250.000đ [1]. Khoản chênh không phát sinh, nên không cần hoàn.

Ví dụ hai. Cũng khách đó chọn vé ngày. Vé ngày và vé tuần chỉ có một giá [3], nên khách mua bình thường dù hồ sơ còn chờ.

## 2.3. Luồng xử lý

1. Khách nộp hồ sơ miễn giảm. Từ lúc này đến khi nhân viên xử lý, khách bị khóa nộp thêm hồ sơ khác. Nhân viên xử lý trong tối đa 03 ngày làm việc [1].
2. Màn mua vé đọc kệ vé từ máy chủ. Mỗi vé có một cờ cho biết vé đó có bị khóa không. Màn chỉ đọc cờ, không tự quyết quy tắc.
3. Khi khách đặt đơn, máy chủ kiểm tra theo thứ tự: quyền miễn phí còn hiệu lực, rồi hồ sơ chờ. Đơn có vé tháng mà khách có hồ sơ chờ bị từ chối với lỗi xung đột.
4. Khi khách thanh toán một đơn đã đặt, máy chủ kiểm tra lại cùng điều kiện, để bao cả đơn đặt trước khi nộp hồ sơ.
5. Nhân viên duyệt hoặc từ chối hồ sơ. Việc duyệt đặt ngày hiệu lực và gửi thông báo đã duyệt, không hoàn tiền. Khóa mở ngay.
6. Khách đặt lại đơn. Nếu hồ sơ đã được duyệt, giá theo nhóm đã duyệt như luồng giá hiện có.

## 2.4. Dữ liệu liên quan

Người vận hành chọn bỏ hẳn các đối tượng dữ liệu của luồng hoàn ngày 08/12/2026, sau khi đã được hỏi các phương án giữ nguyên, giữ nhưng không dùng, thay bằng thứ khác, hoặc bỏ kèm phần mất. Lý do người vận hành nêu: không cần thiết nữa, vì luồng không có căn cứ chính thức và việc chặn mua làm không còn ca nào phải hoàn. Thay đổi được ghi trong nhật ký thay đổi thiết kế của hai nhóm dữ liệu liên quan [5][6].

Đã bỏ:

- bảng hóa đơn hoàn tiền và bảng dòng hóa đơn, cùng dãy số hóa đơn;
- hai cột của vé đã phát hành: tổng đã hoàn và ngày hiệu lực của lần hoàn, cùng ràng buộc của chúng;
- hai mẫu thông báo hoàn tiền (trong ứng dụng và thư điện tử) và các thông báo đã gửi theo mẫu đó.

Phần mất: chức năng hoàn chênh lệch và các ca kiểm thử của nó, mọi hóa đơn và dòng hoàn đã tạo trong cơ sở dữ liệu cục bộ hoặc demo, và khả năng bật lại bằng cờ.

Không mất: hoàn tiền khi hủy vé, các dòng thanh toán và sổ cái đã ghi. Ba cột kiểm toán vẫn nằm cuối bảng vé. Chức năng không thêm bảng hay cột nào, chỉ thêm một mã lỗi và một trường cờ trong phản hồi kệ vé [5][6].

## 2.5. Câu chữ cho khách

Câu chữ viết theo quy tắc của dự án: xưng "bạn", giọng tự nhiên, không gạch dài.

- Khung trên màn mua vé khi có hồ sơ chờ: "Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng." Khung hứa hoàn tiền của phần B không còn [1].
- Khi máy chủ từ chối đơn có vé tháng, câu lỗi trùng câu trên.
- Khi nộp thêm hồ sơ lúc đang có hồ sơ chờ: "Bạn đang có một hồ sơ ưu đãi chờ duyệt. Vui lòng đợi xử lý xong trước khi gửi hồ sơ mới." Màn nộp hồ sơ ghi chú rằng hồ sơ đã nộp không tự hủy được.

Chưa đối chiếu hết: một câu ở bước chọn miễn giảm vẫn nói khách "có thể tiếp tục mua với giá phổ thông" khi hồ sơ chờ duyệt. Câu này đúng với vé ngày và vé tuần, chưa đúng với vé tháng. Việc sửa câu thuộc phần mã nguồn và đang chờ xử lý (xem mục 3.5).

## 2.6. Chia doanh thu

Phần chia doanh thu quay về chia giá đã trả theo ngày cho từng tháng, không còn bước trừ phần hoàn, vì dòng hoàn đã bị bỏ. Số khóa của dự án giữ nguyên: vé 300.000đ, trọng số metro 651.200 và xe buýt 250.800, chia 216.585 và 83.415, tổng 300.000 [5][6].

## 2.7. Điểm chưa chốt

- Rút hồ sơ chờ chưa có. Khách bị khóa đến khi nhân viên xử lý. Hướng phát triển: cho khách rút khi nhân viên chưa tiếp nhận.
- Không có hạn chờ cho việc chặn. Hướng phát triển: hạn chờ, bù khi duyệt chậm quá 03 ngày, tham khảo London năm 2024 [7].
- Tên Sở duyệt cấp hai chờ văn bản đổi tên.
- Sơ đồ thực thể và sơ đồ lớp của cơ sở dữ liệu còn mô tả hai bảng đã bỏ. Hai sơ đồ này được sinh tự động và ghi là việc tiếp theo.
- Hai nhóm miễn giảm mới (nhóm văn phòng cần mua theo tổ chức và hạng giá thứ ba, nhóm người có tài năng cần quyết định phê duyệt của Chủ tịch Ủy ban nhân dân Thành phố) chưa xây dựng [8][9].

**Kết đoạn.** Chương này nêu sáu yêu cầu, mười quy tắc chặn mua cùng hai ví dụ, sáu bước xử lý, dữ liệu đã bỏ và dữ liệu giữ lại, câu chữ cho khách, việc chia doanh thu và các điểm chưa chốt.

## Tài liệu tham chiếu

[1] Trung tâm Quản lý và Điều hành giao thông Hà Nội, thông báo thực hiện liên thông hệ thống vé điện tử đa phương thức giao thông công cộng thành phố Hà Nội, mục 3 và mục 5, đăng 28/08/2026. Nguồn: https://soxaydung.hanoi.gov.vn/quan-ly-giao-thong-van-tai/thuc-hien-lien-thong-he-thong-ve-dien-tu-da-phuong-thuc-giao-thong-cong-cong-thanh-pho-ha-noi-2661260828171045134.htm

[2] Tham khảo thiết kế quốc tế, không phải quy định của Hà Nội: Singapore, SimplyGo, thẻ ưu đãi phải kích hoạt trước khi mua vé tháng ưu đãi. Nguồn: https://simplygo.com.sg/workfare-transport-concession-card/ ; Seoul, Climate Card, từ tháng 7/2024 nạp thẳng giá giảm sau khi xác thực. Nguồn: https://mediahub.seoul.go.kr/archives/2011019

[3] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của Ủy ban nhân dân Thành phố Hà Nội về giá vé (vé tháng có hai hạng giá, vé ngày và vé tuần một giá). (docs/database/can-cu-qd-3316.md, mục 2.5)

[4] Nghị quyết 07/2019/NQ-HĐND của Hội đồng nhân dân Thành phố Hà Nội ngày 10/07/2019, theo toàn văn do người vận hành cung cấp ngày 17/11/2026 (không có điều khoản hoàn tiền hay hiệu lực lùi). (docs/database/can-cu-qd-3316.md)

[5] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 7 (nhật ký thay đổi thiết kế, dòng ngày 08/12/2026). (docs/database/06-ticket-sales.md)

[6] Thiết kế cơ sở dữ liệu nhóm doanh thu bù trừ, nhật ký thay đổi thiết kế, dòng ngày 08/12/2026. (docs/database/08-revenue-clearing.md)

[7] Transport for London, thông cáo tháng 12/2024 về hoàn các chuyến trả theo lượt cho người nộp đơn bị chậm do sự cố mạng. Nguồn: https://tigris.tfl.gov.uk/info-for/media/press-releases/2024/december/contactless-journey-history-and-refunds-restored

[8] Nghị quyết 92/2026/NQ-HĐND ngày 27/01/2026, Quy định Điều 9 khoản 4. (docs/database/van-ban-can-cu.md)

[9] Nghị quyết 07/2019/NQ-HĐND, Điều 2 khoản 3 điểm d, và Quyết định 5290/QĐ-UBND ngày 09/10/2024, Phụ lục mục b (vé tháng tập thể từ 30 người). (docs/database/can-cu-qd-3316.md, mục 2.5)
