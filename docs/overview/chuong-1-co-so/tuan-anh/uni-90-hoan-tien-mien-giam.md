Trạng thái dán: Chưa khớp spec (xem chương 3 mục 3.4 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm điểm duyệt hồ sơ của module Đo - Bảo
Người phụ trách: Tuấn Anh
Mã Jira: UNI-90 (phần C, mở lại 08/12/2026; thay phần B hoàn tiền của 17/11/2026)
Nguồn tham chiếu: Thông báo của Trung tâm Quản lý và Điều hành giao thông (28/08/2026); Nghị quyết 07/2019/NQ-HĐND; Quyết định 3316/QĐ-UBND; Nghị quyết 92/2026/NQ-HĐND; tài liệu phân tích yêu cầu của chức năng, mục 4e (xem danh sách cuối file). Tên file giữ nguyên "hoàn tiền miễn giảm" vì đổi tên cần người vận hành quyết; nội dung đã đổi.

> **Cập nhật 10/12/2026 (UNI-97 mục 4.16, Q110):** quy tắc chặn mua vé tháng khi hồ sơ chờ duyệt trong trang này **đã bị bỏ**. Hồ sơ chờ duyệt vẫn mua được mọi vé giá phổ thông; vé đó dùng đến hết hạn, không hoàn, không đổi giá lùi. Xem `uni-97-dang-ky-mien-giam.md`. Phần còn lại của trang giữ như lúc viết (08/12/2026). Các tên `ENTITLEMENT_REVIEW_PENDING`, `blockedByPendingReview`, `refuseWhenReviewPending`, `refuseMonthlyPassWhenReviewPending` nhắc trong trang này **đã gỡ khỏi mã** (`.vibe/UNI-97/PLAN.md` mục 16.1; kiểm bằng `docs/api`, không còn trường `blockedByPendingReview`). Hồ sơ nộp có thêm duyệt từng phần, xem `uni-97-dang-ky-mien-giam.md`.

# Chương 1 — Cơ sở: không hoàn chênh lệch, chặn mua vé tháng khi hồ sơ miễn giảm đang chờ duyệt

Chương này nêu bài toán của khách mua vé tháng trong lúc hồ sơ miễn giảm chờ duyệt, lý do bỏ việc hoàn tiền chênh lệch đã làm ngày 17/11/2026, căn cứ và tham chiếu của quy tắc chặn mua thay thế, năm mục tiêu và phạm vi.

## 1.1. Bài toán

Khách muốn hưởng giá ưu tiên phải nộp hồ sơ giấy tờ trên ứng dụng. Hệ thống xử lý và phê duyệt trong vòng 03 ngày làm việc, và chỉ sau khi tài khoản được duyệt đúng đối tượng thì khách mua vé [1]. Vé tháng đa phương thức có giá ưu tiên 250.000đ và giá phổ thông 500.000đ [1]. Khách nào mua vé tháng trong lúc chờ phải trả giá phổ thông, và khoản chênh 250.000đ phát sinh nếu hồ sơ được duyệt ngay sau đó.

Ngày 17/11/2026 hệ thống được thêm một luồng hoàn khoản chênh lệch về ví khi hồ sơ được duyệt. Ngày 08/12/2026 người vận hành chỉ ra rằng quy trình thực tế không có việc hoàn này. Các quy tắc hoàn trước đó chỉ là câu trả lời đồng ý theo đề xuất của nhóm, không có văn bản đi kèm. Theo quy tắc của dự án, một hành vi không có nguồn không được giữ như hành vi đã chốt [2][3]. Người vận hành quyết định bỏ hẳn luồng hoàn, kể cả các bảng và cột dữ liệu của nó, và thay bằng một quy tắc đơn giản hơn: trong lúc có hồ sơ chờ duyệt, khách không mua được vé tháng. Khi đó không còn ca nào cần hoàn.

## 1.2. Căn cứ pháp lý và quy định

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Thời gian và thứ tự duyệt | Hồ sơ đối tượng được xử lý và phê duyệt trong vòng 03 ngày làm việc. Sau khi tài khoản được duyệt đúng đối tượng, hành khách mới mua vé (cách đăng ký trên ứng dụng). Cách đăng ký qua web và thẻ vật lý không có bước chờ duyệt như vậy | [1] |
| Giá vé tháng đa phương thức | 250.000đ ưu tiên, 500.000đ phổ thông | [1] |
| Hoàn tiền và hiệu lực lùi | Nghị quyết 07/2019/NQ-HĐND và Quyết định 3316/QĐ-UBND không có điều khoản hoàn tiền hay hiệu lực lùi cho miễn, giảm giá vé | [2][3] |
| Hai nhóm mới từ 15/11/2026 | Bài viết nêu việc đăng ký trực tuyến, xử lý tối đa 3 ngày làm việc, "sau khi được phê duyệt, thẻ vé điện tử có giá trị sử dụng ngay". Bài không nêu hoàn tiền, hiệu lực lùi hay vé mua trước khi duyệt. Bài chỉ nói về người có tài năng cùng người thân, và người làm việc tại Khu công nghệ cao Hòa Lạc, nên không suy ra cho nhóm khác | [4] |

Bảng 1.1. Căn cứ và quy định liên quan

Các nguồn trên không cấm hoàn tiền. Chúng không nói gì về hoàn tiền, và đó là lý do việc hoàn không được giữ lại [1][2][3][4]. Một bản tin báo chí cho biết cơ quan chức năng chưa công bố cơ chế hoàn cho vé tháng giấy, bản tin này chỉ để tham khảo [5]. Kênh hỗ trợ của ứng dụng thẻ vé, theo đoạn trò chuyện người vận hành chuyển lại ngày 08/12/2026, trả lời rằng hệ thống không hỗ trợ hoàn trả, rút tiền hay đổi sang loại vé khác. Đoạn này không có ngày giờ, tên người trả lời hay đường dẫn, và chưa xác minh được người hay chương trình trả lời, nên không dùng làm căn cứ. Người vận hành cũng cho biết vé tháng giá thường mua trước khi duyệt giữ nguyên giá trị đến hết kỳ, còn giá ưu tiên chỉ áp từ lần mua sau khi hồ sơ được duyệt. Đây là lời của người vận hành, chưa có văn bản quy phạm riêng.

Quy tắc chặn mua vé tháng là lựa chọn thiết kế của người vận hành ngày 08/12/2026. Nó không phải điều khoản của văn bản nào của Hà Nội. Cách đăng ký trên ứng dụng chỉ cho mua sau khi được duyệt [1], và đây là điểm gần nhất với quy tắc này. Cách đăng ký qua web và thẻ vật lý không chặn [1]. Hệ thống UniPass chặn ở mọi kênh vì mọi đơn mua vé đi qua cùng một chỗ kiểm tra.

Bốn hệ thống vận tải nước ngoài được đọc từ trang của chính nhà vận hành, dùng làm tham khảo thiết kế. Bảng dưới đây ghi điều đã đọc và giới hạn của từng nguồn. Trích dẫn qua công cụ đọc có thể bị rút gọn, nên cần đối chiếu nguyên văn trước khi đưa vào luận văn.

| Hệ thống | Điều đọc được | Giới hạn |
|---|---|---|
| Singapore (SimplyGo) | Vé tháng ưu đãi chỉ mua được trên thẻ ưu đãi đã kích hoạt và còn hiệu lực. Chưa có thẻ thì trừ giá người lớn [6] | Không mô tả trạng thái chờ duyệt. Hai trang nói khác nhau về hoàn vé tháng chưa dùng, chưa chốt |
| Sydney (Opal) | Đến khi thẻ ưu đãi về, khách trả giá người lớn. Điều chỉnh giá chỉ khi lỗi đầu đọc hoặc sự cố, trong 90 ngày. Hoàn tiền chỉ cho số dư thẻ khi quyền ưu đãi hết hạn [7] | Nhiều liên kết cũ không còn. Chưa rõ giảm giá tính từ khi nào với thẻ ngân hàng |
| London (Oyster) | Giảm giá chỉ áp cho vé mua sau khi nạp quyền ưu đãi. Một ngoại lệ năm 2024: hoàn các chuyến trả theo lượt của người nộp đơn bị chậm do sự cố mạng của nhà vận hành [8] | Trang chính bị chặn truy cập tự động, đọc qua bản gương. Chưa nói vé mùa mua trong khoảng đó có được hoàn không |
| Seoul (Climate Card) | Thí điểm năm 2024 trả giá thường rồi hoàn theo kế hoạch ngay từ đầu. Từ tháng 7/2024 nạp thẳng giá giảm sau khi xác thực. Từ tháng 9/2026 không còn vé trả trước, cuối tháng tự áp ưu đãi lớn nhất [9] | Không trang nào nêu lý do bỏ mô hình hoàn sau. Hai câu trả lời chính thức mâu thuẫn về thời điểm bắt đầu hoàn, chưa chốt |

Bảng 1.2. Tham khảo quốc tế, không phải quy định của Hà Nội [6][7][8][9]

Trong các nguồn đã đọc, không hệ thống nào tự hoàn hay áp giảm lùi cho vé giá thường đã mua trước khi được duyệt ưu đãi. Các trường hợp hoàn có thật đều thuộc loại khác: hoàn theo kế hoạch thí điểm ở Seoul và hoàn do lỗi của nhà vận hành ở London [8][9].

## 1.3. Mục tiêu của chức năng

Mỗi mục tiêu trả lời được bằng đạt hoặc chưa đạt ở chương 3:

1. Khách có hồ sơ miễn giảm chờ duyệt, thuộc mọi loại, không mua được vé tháng ở bất kỳ hạng giá nào, cả lúc đặt đơn lẫn lúc thanh toán đơn đã đặt trước (mục 2.2 và 3.3) [1].
2. Vé ngày, vé tuần, vé lượt vẫn mua được, vé đã mua giữ nguyên, và khách đang có quyền miễn phí nhận thông báo riêng (mục 2.2 và 3.3).
3. Duyệt hồ sơ không còn hoàn tiền, còn hủy vé vẫn hoàn giá đã trả (mục 2.2 và 3.3).
4. Màn mua vé báo rõ lý do bị khóa, và khách thấy câu lỗi đúng khi máy chủ từ chối (mục 2.5 và 3.3).
5. Việc chia doanh thu cho nhà vận hành không đổi: vé 300.000đ với trọng số metro 651.200 và xe buýt 250.800 chia 216.585 và 83.415, tổng 300.000 (mục 2.6 và 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: chặn đơn có vé tháng khi có hồ sơ chờ duyệt, lúc đặt và lúc thanh toán; cờ khóa trên kệ vé; khung báo chờ duyệt trên màn mua vé; một hồ sơ chờ duyệt tại một thời điểm; duyệt hồ sơ không hoàn; hủy vé hoàn giá đã trả; tập lệnh bỏ các bảng, cột và mẫu thông báo của luồng hoàn.

Đã bỏ (người vận hành quyết ngày 08/12/2026): hoàn chênh lệch khi duyệt hồ sơ, hóa đơn hoàn tiền và trang xem hóa đơn, thông báo và thư điện tử hoàn tiền, khung điều khoản hứa hoàn, mười tám hàng kiểm thử của phần B. Lý do: luồng hoàn không có căn cứ chính thức [1][2][3] và quy tắc chặn mua làm không còn ca nào phải hoàn. Các hóa đơn và dòng hoàn đã tạo trong cơ sở dữ liệu cục bộ hoặc demo mất theo. Không mất: hoàn tiền khi hủy vé và sổ cái.

Giữ nguyên, không thuộc thay đổi này: quy tắc chia doanh thu cho nhà vận hành và quy tắc miễn cước chuyến xe buýt nằm trọn trong Vành đai 1, thời hạn 01/07/2026 đến 30/06/2027, theo Nghị quyết 68/2026/NQ-HĐND, Điều 8 khoản 1 [10].

Đã thiết kế nhưng chưa xây dựng:

- khách tự rút hồ sơ đang chờ. Trong code chưa có chức năng này, nên khách bị khóa mua vé tháng và khóa nộp thêm hồ sơ đến khi nhân viên xử lý xong;
- hạn chờ riêng cho việc chặn, và bù cho khách khi duyệt chậm quá 03 ngày làm việc;
- trần giá theo ngày hoặc tuần, tính tiền theo chi tiêu cuối tháng, hồi tố theo đợt chính sách;
- hai nhóm miễn giảm mới: cán bộ, nhân viên văn phòng ngoài khu công nghiệp (Nghị quyết 07/2019/NQ-HĐND Điều 2 khoản 3 điểm d) và người có tài năng cùng thành viên gia đình (Nghị quyết 92/2026/NQ-HĐND, Quy định Điều 9 khoản 4) [2][11];
- cập nhật sơ đồ thực thể và sơ đồ lớp của cơ sở dữ liệu, được sinh tự động, ghi là việc tiếp theo.

Điểm chưa được chốt: tên cơ quan duyệt cấp thứ hai. Tài liệu của dự án ghi Sở Giao thông Vận tải từ 04/11/2026, còn trang của Sở Xây dựng Hà Nội (08/2026) vẫn dùng tên Sở Xây dựng. Văn bản đổi tên chưa có.

**Kết đoạn.** Chương này nêu bài toán, lý do bỏ luồng hoàn, các nguồn nói về duyệt hồ sơ và sự vắng mặt của điều khoản hoàn, bốn tham khảo quốc tế, năm mục tiêu và phạm vi đã xây, đã bỏ, giữ nguyên và chưa xây dựng.

## Tài liệu tham chiếu

[1] Trung tâm Quản lý và Điều hành giao thông Hà Nội, thông báo thực hiện liên thông hệ thống vé điện tử đa phương thức giao thông công cộng thành phố Hà Nội, mục 3 (giá vé tháng) và mục 5 (cách đăng ký trên ứng dụng), đăng 28/08/2026. Nguồn: https://soxaydung.hanoi.gov.vn/quan-ly-giao-thong-van-tai/thuc-hien-lien-thong-he-thong-ve-dien-tu-da-phuong-thuc-giao-thong-cong-cong-thanh-pho-ha-noi-2661260828171045134.htm

[2] Nghị quyết 07/2019/NQ-HĐND của Hội đồng nhân dân Thành phố Hà Nội ngày 10/07/2019, Điều 2 khoản 3 và Điều 7 khoản 4, theo toàn văn do người vận hành cung cấp ngày 17/11/2026, và Quyết định 5290/QĐ-UBND ngày 09/10/2024. (docs/database/can-cu-qd-3316.md, mục 2.5)

[3] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của Ủy ban nhân dân Thành phố Hà Nội về giá vé. (docs/database/can-cu-qd-3316.md)

[4] Trang thông tin tuyên truyền, phổ biến pháp luật Hà Nội, "Hà Nội mở rộng đối tượng được miễn vé vận tải hành khách công cộng", đăng 14/11/2026, dẫn Nghị quyết 92/2026/NQ-HĐND ngày 27/01/2026 và Nghị quyết 40/2026/NQ-HĐND ngày 15/06/2026. Nguồn: https://pbgdpl.hanoi.gov.vn/pt_PT/tin-tuc-su-kien/-/asset_publisher/sxBNLsQSLyY8/content/ha-noi-mo-rong-oi-tuong-uoc-mien-ve-van-tai-hanh-khach-cong-cong?_101_INSTANCE_sxBNLsQSLyY8_viewMode=view

[5] Báo Mới, "Nhiều người vẫn giữ vé tháng giấy, xe buýt có được hoàn tiền sau ngày 1/7". Nguồn: https://baomoi.com/nhieu-nguoi-van-giu-ve-thang-giay-xe-buyt-co-duoc-hoan-tien-sau-ngay-1-7-c55526878.epi

[6] Land Transport Authority Singapore, SimplyGo, các trang thẻ ưu đãi: https://simplygo.com.sg/workfare-transport-concession-card/ ; https://simplygo.com.sg/persons-with-disabilities-concession-card/ ; https://www.simplygo.com.sg/concession-monthly-travel-cards/senior-citizen/senior-citizen-concession-card

[7] Transport for NSW, Opal: https://transportnsw.info/tickets-fares/eligibility-concessions/job-seekers-other-approved-centrelink-customers ; https://transportnsw.info/fare-adjustments ; https://transportnsw.info/document/2081/opal-refund-balance-transfer-policy.pdf ; https://transportnsw.info/opal-benefits

[8] Transport for London, Conditions of Carriage, mục 8.3.5, và thông cáo tháng 12/2024: https://content.tfl.gov.uk/tfl-conditions-of-carriage.pdf ; https://tigris.tfl.gov.uk/info-for/media/press-releases/2024/december/contactless-journey-history-and-refunds-restored ; https://foi.tfl.gov.uk/FOI-3904-2425/Book%203%20Discounts%20and%20Photocards%20-%20%20March%202025.pdf

[9] Seoul Metropolitan Government, các thông cáo về Climate Card: https://mediahub.seoul.go.kr/archives/2010350 ; https://mediahub.seoul.go.kr/archives/2011019 ; https://news.seoul.go.kr/traffic/archives/512725 ; https://mediahub.seoul.go.kr/archives/2018927

[10] Nghị quyết 68/2026/NQ-HĐND của Hội đồng nhân dân Thành phố Hà Nội, Điều 8 khoản 1 (miễn cước chuyến xe buýt trợ giá nằm trọn trong Vành đai 1 từ 01/07/2026 đến 30/06/2027), theo quy tắc nghiệp vụ đã khóa của dự án. (CLAUDE.md)

[11] Danh mục văn bản căn cứ, dòng về Nghị quyết 92/2026/NQ-HĐND ngày 27/01/2026, Điều 9 khoản 4. (docs/database/van-ban-can-cu.md)
