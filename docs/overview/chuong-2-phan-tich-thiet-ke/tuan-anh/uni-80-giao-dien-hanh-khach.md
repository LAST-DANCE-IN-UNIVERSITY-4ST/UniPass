Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-80
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng (hiện trạng, đối chiếu hệ thống vé trên thế giới, câu hỏi và câu trả lời); kế hoạch triển khai; ghi nhận khảo sát nguồn (xem danh sách cuối file)

# Chương 2 — Phân tích và thiết kế lại giao diện hành khách

Chương này nêu các điểm bất tiện của giao diện cũ, bảng đối chiếu với các hệ thống vé khác, thiết kế bốn mục chính, luồng nạp tiền qua cổng thanh toán thử nghiệm, cách phân loại sổ cái, các ranh giới an toàn và phần chưa làm.

## 2.1. Vì sao phải thiết kế lại

Trước chức năng này, hành khách có năm mục menu gồm Vé, Thẻ, Ví, Lịch sử và Gợi ý. Việc đọc mã của các màn hình cho thấy năm điểm làm việc chồng nhau [1]:

- Hai loại lịch sử nằm ở hai trang: sổ cái tiền ở trang Ví, chuyến đã đi ở trang Lịch sử.
- Số dư hiện ở cả trang Ví và trang Thẻ.
- Trang Vé có bốn tab. Hai tab "Tìm chuyến" và "Tuyến và bản đồ" có hai ô tìm kiếm gần giống nhau. Trang Gợi ý thực chất là bản sao của tab "Tìm chuyến".
- Mọi trang mở bằng một ảnh cảnh quan lớn. Ảnh của trang Vé còn mang ba nhãn chung chung "Nhanh chóng", "Tiện lợi", "An toàn" không chứa thông tin.
- Một số câu chữ viết theo lối của người lập trình, ví dụ câu giải thích rằng số dư là số nguyên đồng do hệ thống trả về.

## 2.2. Đối chiếu với các hệ thống vé trên thế giới

Phần đối chiếu chỉ dùng thông tin đọc từ trang của từng hãng. Không nguồn nào quy định một bố cục chuẩn, nên bảng dưới đây liệt kê các mẫu lặp lại ở nhiều hệ thống [2].

| Mẫu thấy ở nhiều hệ thống | Hệ thống | Cách áp dụng trong UniPass |
|---|---|---|
| Màn chính gồm số dư và các việc hay làm như nạp tiền, mua vé, mã QR | Ventra, Transit, TfL Oyster | Trang chủ hành khách [2] |
| Lịch sử là tính năng được dùng nhiều nhất, lọc bằng nút chọn nhanh | Ventra (81% người thử dùng, báo cáo năm 2015), SimplyGo (xem lại 180 ngày) | Nút lọc "Tất cả, Nạp, Chi tiêu, Hoàn" ở trang Ví; bộ lọc ngày, loại xe và ô tìm tên ở lịch sử chuyến [2] |
| Vé có ngày hết hạn kèm đếm ngược; vé hết hạn chuyển xuống lịch sử | Passport, Metro Transit | Nhóm "Đang dùng" kèm thời gian còn lại, nhóm "Đã hết hạn" [2] |
| Nạp nhanh bằng mệnh giá gợi ý, có trần nạp | Octopus, Suica (trần 20.000 yên) | Bốn mệnh giá 50.000đ, 100.000đ, 200.000đ, 500.000đ trong khoảng 10.000đ đến 20.000.000đ [2][6] |
| Tự động nạp, cảnh báo số dư thấp | EZ-Link, Ventra, SimplyGo | Chưa làm, ghi là đã thiết kế nhưng chưa xây dựng. Tự động nạp cần ủy quyền thanh toán định kỳ và ngưỡng cảnh báo chưa có nguồn [2] |

Bảng 2.1. Mẫu giao diện ở các hệ thống vé và cách áp dụng [2]

Khảo sát có bốn hạn chế. Không tìm thấy tài liệu về hệ thống OMNY. Không có nghiên cứu trải nghiệm người dùng chính thức của TfL. Báo cáo của Ventra đã cũ, từ năm 2015. Các bài viết về thẻ MeGO và MoMo ở Hà Nội mang tính truyền thông [2].

## 2.3. Thiết kế mới

### a. Bốn mục chính và hồ sơ

Người phụ trách chọn gộp menu hành khách còn bốn mục chính cùng hồ sơ, và bỏ banner trang trí để mỗi trang có tiêu đề gọn [3].

| Mục | Nội dung | Căn cứ |
|---|---|---|
| Trang chủ | Ba nút (Nạp tiền, Mua vé, Chuyến đi), mã QR của thẻ ảo, vé đang dùng kèm đếm ngược. Số dư chỉ hiện khi chưa có vé đang dùng | [3] |
| Vé | Hai tab: Vé đã mua (nhóm Đang dùng và Đã hết hạn) và Mua vé | [3][4] |
| Ví | Thẻ số dư; tab Giao dịch và tab Nạp tiền | [3][4] |
| Chuyến đi | Tab Tìm chuyến (một ô tìm, chọn buýt hoặc metro, xem giờ chạy hoặc bản đồ tuyến), tab Đã đi, tab Gợi ý | [3][4] |
| Hồ sơ | Không đổi | [3] |

Bảng 2.2. Bốn mục chính và hồ sơ của hành khách

Quy tắc hiển thị số dư theo câu trả lời của người phụ trách: hành khách không mua vé mà đi theo lượt thì thẻ hiện số dư, hành khách đã mua vé thì thẻ không cần hiện số dư [3]. Mỗi chức năng có một biểu tượng riêng. Ba đường dẫn cũ của Thẻ, Lịch sử và Gợi ý được chuyển sang trang chủ, tab lịch sử và tab gợi ý của mục Chuyến đi. Sau khi đăng nhập, hành khách vào trang chủ [4].

Về tab Gợi ý, người phụ trách quyết định bỏ phần gợi ý vé và chuyển sang gợi ý chuyến đi, ghi là tính năng đang phát triển. Tab này hiện thẻ thông báo và không gọi lệnh gợi ý vé [3].

### b. Khối dùng chung

Dải tiêu đề của trang có thêm chế độ gọn, chỉ gồm tiêu đề và phụ đề, không có ảnh cảnh quan. Chế độ này dùng ở mọi trang hành khách và trang của nhân viên giữ nguyên. Trang chủ ẩn hàng đường dẫn "Trang chủ > Trang chủ" [4].

### c. Luồng nạp tiền qua cổng thanh toán thử nghiệm

Người phụ trách đồng ý dùng môi trường thử nghiệm (sandbox) của ZaloPay và yêu cầu kiểm kỹ để tránh rủi ro [3]. Luồng gồm các bước [4]:

1. Màn Ví hỏi số dư. Câu trả lời kèm kênh nạp hiện có: cổng thử nghiệm, nạp trực tiếp để demo, hoặc không có kênh.
2. Hành khách chọn mệnh giá và nhập PIN. Màn Ví gửi yêu cầu nạp.
3. Máy chủ tạo đơn ở cổng ZaloPay rồi trả địa chỉ trang thanh toán. Màn Ví chuyển hành khách sang cổng.
4. Sau khi thanh toán, cổng đưa hành khách về trang kết quả kèm mã đơn.
5. Trang kết quả hỏi máy chủ. Máy chủ hỏi cổng, tối đa một lần cho mỗi đơn trong mỗi 2 giây, rồi trả trạng thái, số tiền, mã đơn, hạn thanh toán và giờ thanh toán [4].

Màn Ví biết kênh nạp từ câu trả lời của máy chủ. Kênh cổng thử nghiệm hiện nhãn "SANDBOX: tiền giả lập". Kênh nạp trực tiếp hiện nhãn "Chế độ demo" và cộng tiền ngay. Khi không có kênh, biểu mẫu nạp bị ẩn. Nhãn "tiền giả lập" lấy từ câu trả lời của máy chủ, không viết cứng trong giao diện [4][5].

Trang kết quả không tự quyết định tiền đã vào ví, chỉ hiện điều máy chủ trả lời [1][4]. Biên lai ghi giờ thanh toán thật và dòng "Số dư hiện tại", là số dư lúc mở biên lai chứ không phải số dư tại lúc nạp. Biên lai không in dòng phí giao dịch, vì không có nguồn nào nói phí nạp bằng 0 [4][8].

Khi cổng báo thanh toán thành công sau lúc đơn đã bị đánh dấu thất bại do hết hạn, máy chủ vẫn cộng ví đúng một lần. Lần báo lặp lại nhận mã trả lời "đã xử lý" và ví không đổi. Thông báo sai mã ứng dụng, sai chữ ký hoặc lệch số tiền bị từ chối [3][7].

### d. Sổ cái và lịch sử chuyến

Các nút lọc sổ cái là cách đọc cho hành khách, không phải loại bút toán. Việc phân nhóm là giả định kỹ thuật của kế hoạch [4]:

- nhóm Nạp gồm các dòng nạp tiền;
- nhóm Chi tiêu gồm thẻ chuyến (khoản tạm giữ và khoản hoàn lại gộp thành một thẻ), khoản tạm giữ chưa hoàn, khoản trừ cước, mua vé và phụ thu;
- nhóm Hoàn gồm khoản hoàn đứng riêng;
- điều chỉnh và đảo bút toán chỉ hiện ở "Tất cả".

Việc lọc diễn ra sau khi gộp thẻ, nên một thẻ chuyến không bị tách đôi. Phân loại chỉ là cách hiển thị và không đổi số dư [4].

Lịch sử chuyến lọc theo khoảng ngày, tính theo giờ Việt Nam cả ngày, theo loại xe và theo một ô tìm dài 2 đến 100 ký tự. Ô tìm so khớp mã tuyến, tên tuyến, điểm lên và điểm xuống, không phân biệt hoa thường. Khoảng ngày có ngày bắt đầu sau ngày kết thúc bị từ chối [4].

## 2.4. Ranh giới an toàn

Đường nạp qua cổng chỉ chạy khi máy chủ khởi động được. Nếu địa chỉ ZaloPay không phải địa chỉ của môi trường thử nghiệm, tiến trình từ chối khởi động, trừ khi người vận hành bật cờ cho phép môi trường thật [3][4]. Máy chủ chỉ coi địa chỉ là hợp lệ khi chính xác là địa chỉ thử nghiệm, nên địa chỉ giả mạo có đuôi trùng không qua được [7].

Hai việc còn chờ người phụ trách quyết, nêu ở 2.5. Chuyển khoản thật ở môi trường sản xuất cần giấy phép trung gian thanh toán và hợp đồng thương nhân riêng. Luận văn không đánh giá phần pháp lý này [3].

## 2.5. Điểm chưa chốt

- Khóa cấu hình ZaloPay còn được ghi sẵn trong tập lệnh tạo tệp môi trường và có giá trị mặc định trong cấu hình. Kế hoạch có nói bỏ, nhưng bỏ sẽ làm các tệp môi trường hiện có thiếu khóa không khởi động được. Chờ người phụ trách quyết [4][8].
- Lời gọi tạo đơn ở cổng ZaloPay vẫn nằm trong giao dịch cơ sở dữ liệu của lệnh tạo yêu cầu nạp. Người phụ trách đã duyệt việc tách ra, nhưng kế hoạch giữ nguyên vì nếu cổng từ chối thì đơn tạm cũng quay lui cùng giao dịch. Rủi ro là cổng chậm giữ kết nối cơ sở dữ liệu. Chờ người phụ trách quyết [3][4][8].
- Chưa làm: tìm hành trình từ điểm đi đến điểm đến bằng nhiều phương tiện, giá chuyển tuyến, hoàn tiền vé đã dùng, tự động nạp, cảnh báo số dư thấp, và nội dung thật của tab Gợi ý [3].

**Kết đoạn.** Chương này nêu năm điểm bất tiện của giao diện cũ, bảng đối chiếu với các hệ thống vé trên thế giới, thiết kế bốn mục chính, luồng nạp tiền qua cổng thử nghiệm, cách phân loại sổ cái, ranh giới an toàn và ba điểm chưa chốt.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, mục 1 (hiện trạng xác nhận từ mã nguồn các màn hình). (.vibe/UNI-80/SPECS.md)

[2] Tài liệu phân tích yêu cầu của chức năng, mục 2 (đối chiếu các hệ thống vé trên thế giới), và ghi nhận khảo sát nguồn: trang trợ giúp của Transit, Ventra, Passport, Metro Transit, EZ-Link, SimplyGo, Octopus, Suica Mobile, TfL Oyster. Ngày truy cập từng trang không được ghi trong tài liệu nguồn. (.vibe/UNI-80/SPECS.md, .vibe/UNI-80/SESSION.md)

[3] Tài liệu phân tích yêu cầu của chức năng, mục 4 (19 câu hỏi và câu trả lời của người phụ trách). (.vibe/UNI-80/SPECS.md)

[4] Kế hoạch triển khai của chức năng, mục 0 (giả định kỹ thuật), mục 1 và mục 5 (thay đổi so với kế hoạch). (.vibe/UNI-80/PLAN.md)

[5] Tài liệu phân tích yêu cầu của chức năng, câu hỏi về nhãn môi trường thử nghiệm và chốt chặn địa chỉ cổng thanh toán. (.vibe/UNI-80/SPECS.md)

[6] Tổng quan chức năng hủy vé, mã PIN ví và lịch sử chuyến đi, chương 2, mục 2.2 (giới hạn số tiền nạp 10.000đ đến 20.000.000đ, bội số 1.000đ). (docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-75-huy-ve-pin-vi-lich-su-chuyen-di.md)

[7] Bảng ca kiểm thử và kết quả đã ghi của chức năng, ngày chạy 11/11/2026. (.vibe/UNI-80/TEST.md)

[8] Biên bản rà soát vòng 1 của chức năng, các phát hiện về biên lai nạp tiền, khóa cấu hình ZaloPay và vị trí lời gọi tạo đơn. (.vibe/UNI-80/REVIEW.md)
