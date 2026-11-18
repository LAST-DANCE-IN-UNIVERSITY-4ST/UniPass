Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-80
Nguồn tham chiếu: Kế hoạch triển khai của chức năng; bảng kết quả kiểm thử, lần chạy 11/11/2026; biên bản rà soát vòng 1 (xem danh sách cuối file)

# Chương 3 — Cài đặt và thử nghiệm giao diện hành khách

Chương này mô tả cách triển khai ở máy chủ và giao diện, các màn hình và lệnh gọi, kết quả kiểm thử đã ghi, các việc rà soát còn mở và bảng tên khái niệm trong mã nguồn.

## 3.1. Cách triển khai

Chức năng không thêm tập lệnh tạo bảng, không thêm thư viện mới và không đổi công thức giá [1]. Giao diện dùng Next.js, Ant Design, Tailwind CSS và Zustand. Máy chủ dùng Spring Boot 3.4 và Java 21 trên PostgreSQL 16 [1].

**Máy chủ.** Máy chủ nhận bốn thay đổi [1]:

- Lệnh xem sổ cái nhận thêm tham số nhóm lọc, gồm nạp, chi tiêu và hoàn. Một hàm tính thuần túy quyết định mỗi thẻ thuộc nhóm nào. Khoảng ngày có ngày bắt đầu sau ngày kết thúc trả mã 400 [1].
- Câu trả lời về số dư có thêm kênh nạp tiền hiện có, để màn Ví biết trước nhãn cần hiện.
- Lệnh trả kết quả nạp tiền chỉ trả trạng thái, số tiền, mã đơn, hạn thanh toán và cờ môi trường thử nghiệm. Mã thanh toán và mã ví không được trả ra. Máy chủ hỏi cổng ZaloPay tối đa một lần mỗi 2 giây cho mỗi đơn, bằng bộ nhớ trong một tiến trình, nên giới hạn này chỉ đúng khi chạy một máy chủ.
- Câu trả lời kết quả nạp có thêm giờ thanh toán thật. Trang kết quả ghi số dư với nhãn "Số dư hiện tại", và dòng "Phí giao dịch: Miễn phí" bị bỏ khỏi biên lai và tệp PDF vì không có nguồn nào nói phí nạp bằng 0.

Phần lọc lịch sử chuyến đi được mô tả ở chức năng lọc lịch sử chuyến đi của người phụ trách module Đo [1]. Các phần cộng ví khi cổng báo thành công muộn, kiểm mã ứng dụng, thời hạn đơn và chốt chặn địa chỉ thử nghiệm đã có từ chức năng ZaloPay trước đó [1].

**Giao diện.** Menu hành khách có năm mục với biểu tượng riêng. Dải tiêu đề có chế độ gọn. Các trang mới gồm trang chủ, mục Chuyến đi với ba tab, mục Vé với hai tab và mục Ví với hai tab. Ba đường dẫn cũ chuyển hướng sang chỗ mới. Biên lai PDF dùng thư viện pdfmake, đã được duyệt ở một chức năng trước [1][2]. Ngày giờ hiển thị theo dạng ngày/tháng/năm giờ:phút, giờ Việt Nam. Số tiền chỉ là số nguyên đồng do máy chủ trả, giao diện không tính giá [1][2].

## 3.2. Giao diện và giao tiếp

Ảnh chụp 1280 px và 390 px được người phụ trách xem khi duyệt giao diện, nhưng không đính kèm trong tài liệu nguồn [3].

- **Điều hướng.** Từ màn hình rộng từ 1024 px, menu có năm mục. Ở màn hình khoảng 390 px, thanh dưới có năm mục, nhãn không bị cắt và không tràn ngang [3].
- **Trang chủ.** Có số dư kèm nút ẩn hiện, mã QR thẻ và ba nút Nạp, Mua vé, Chuyến đi khi chưa có vé đang dùng. Khi có vé đang dùng, trang hiện vé kèm đếm ngược thay cho thẻ số dư [3].
- **Vé.** Tab Vé đã mua có hai nhóm Đang dùng và Đã hết hạn. Tab Mua vé có ba bước: chọn gói, xác nhận, thanh toán [3].
- **Ví.** Tab Nạp tiền có bốn mệnh giá nhanh, nhập PIN rồi chuyển sang cổng. Trang kết quả hiện số tiền, mã giao dịch, hạn thanh toán, nút "Kiểm tra lại" khi hết lượt chờ và nút tải biên lai PDF khi thành công. Tab Giao dịch có các nút lọc Tất cả, Nạp, Chi tiêu, Hoàn và chọn ngày [3].
- **Chuyến đi.** Tab Tìm chuyến có một ô tìm, một bộ lọc buýt hoặc metro, chuyển giữa danh sách và bản đồ. Tab Đã đi lọc theo ngày, loại xe và tên tuyến. Tab Gợi ý hiện thẻ "Tính năng đang phát triển" [3].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xem sổ cái ví, lọc theo nhóm và ngày | GET /wallets/{id}/ledger | Chủ ví |
| Xem số dư kèm kênh nạp tiền | GET /wallets/{id}/balance | Chủ ví |
| Tạo yêu cầu nạp tiền qua cổng | POST /wallets/{id}/top-up-requests | Chủ ví |
| Xem kết quả nạp sau khi quay về từ cổng | GET /payments/zalopay/return | Hành khách quay về từ cổng |
| Nhận thông báo kết quả từ cổng | POST /payments/zalopay/callback | Cổng ZaloPay |
| Xem lịch sử chuyến đi có bộ lọc | GET /rides/mine | Hành khách đã đăng nhập |
| Xem danh sách vé của mình | GET /passenger-tickets/mine | Hành khách đã đăng nhập |

Bảng 3.1. Các lệnh gọi giữa giao diện, máy chủ và cổng thanh toán

Đặc tả giao diện lập trình được xuất lại từ máy chủ đang chạy và kiểm khớp [3].

## 3.3. Kiểm thử

Môi trường: Linux, JDK 21, PostgreSQL 16 trong Docker, Node 20, Chromium 1208 cho Playwright, ngày chạy 11/11/2026 [3]. Các ca kịch bản gọi lệnh thật của máy chủ. Các ca đơn vị kiểm hàm tính ở cả máy chủ và giao diện. Các ca màn hình do người phụ trách tự xem khi chạy giao diện, kết hợp Playwright cho bốn màn [3]. Giá trị mong đợi của các ca lấy từ câu trả lời của người phụ trách và các giả định kỹ thuật của kế hoạch [1][3].

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Sổ cái: ngày bắt đầu sau ngày kết thúc; nhóm lọc không hợp lệ | 400, không có dữ liệu | Giả định kỹ thuật của kế hoạch [1] | Đúng như mong đợi | Đạt |
| Sổ cái có một lần nạp 100.000đ, một chuyến buýt, một lần mua vé, một điều chỉnh; lọc nhóm nạp | Chỉ dòng nạp 100.000đ, tổng 1 | Phân nhóm sổ cái [1] | Đúng như mong đợi | Đạt |
| Cùng dữ liệu; lọc nhóm chi tiêu | Thẻ chuyến (một thẻ, không tách tạm giữ và hoàn) và dòng mua vé; không có nạp và điều chỉnh | Phân nhóm sổ cái [1] | Đúng như mong đợi | Đạt |
| Cùng dữ liệu; không lọc | Có cả điều chỉnh; thẻ chuyến vẫn gộp một thẻ | Phân nhóm sổ cái [1] | Đúng như mong đợi | Đạt |
| Lọc nhóm hoàn khi ví chưa có khoản hoàn | 200, danh sách rỗng, tổng 0 | Quy ước danh sách rỗng của máy chủ [1] | Đúng như mong đợi | Đạt |
| Số trang âm, kích thước 0 hoặc 1000 | Trang 0; kích thước 20 và 100; không lỗi | Giới hạn trang có sẵn [1] | Đúng như mong đợi | Đạt |
| Số trang vượt tổng trang | 200, danh sách rỗng, tổng đúng | Giới hạn trang có sẵn [1] | Đúng như mong đợi | Đạt |
| Người khác đọc sổ cái; ví không tồn tại | 403; 404 | Quy tắc chỉ chủ ví được đọc [1] | Đúng như mong đợi | Đạt |
| Lịch sử chuyến: ngày bắt đầu sau ngày kết thúc | 400 | Giả định kỹ thuật của kế hoạch [1] | Đúng như mong đợi | Đạt |
| Lọc metro với 2 chuyến metro và 3 chuyến buýt | 2 chuyến | Câu trả lời về lọc lịch sử [1] | Đúng như mong đợi | Đạt |
| Lọc theo một ngày có 2 chuyến lên xe, 3 chuyến ngoài ngày; có chuyến lúc 23:59 | 2 chuyến; chuyến 23:59 vẫn thuộc ngày đó, tính theo giờ Việt Nam | Câu trả lời về lọc lịch sử [1] | Đúng như mong đợi | Đạt |
| Ô tìm khớp mã tuyến, tên tuyến, điểm lên, điểm xuống, chữ hoa và thường | Đúng chuyến khớp, không phân biệt hoa thường | Câu trả lời về lọc lịch sử [1] | Đúng như mong đợi | Đạt |
| Ô tìm là ký tự phần trăm, gạch dưới, 1 ký tự, 101 ký tự, toàn khoảng trắng | Hai ký tự đặc biệt không khớp mọi dòng; 1 ký tự và 101 ký tự trả 400; khoảng trắng coi như không có ô tìm | Giả định kỹ thuật của kế hoạch [1] | Đúng như mong đợi | Đạt |
| Chuyến chưa quẹt xuống; chuyến không có điểm lên | Vẫn trả, không lỗi | Giả định kỹ thuật của kế hoạch [1] | Đúng như mong đợi | Đạt |
| Tài khoản khác có chuyến khớp ô tìm | Không lộ chuyến của người khác | Quy tắc đọc của chính chủ [1] | Đúng như mong đợi | Đạt |
| Cổng báo thành công sau khi đơn hết hạn, chữ ký và số tiền đúng | Đơn thành công, ví tăng đúng một lần, một dòng sổ cái nạp, có dòng log cảnh báo | Câu trả lời về nạp qua ZaloPay [1] | Đúng như mong đợi (chạy lại 11/11/2026) | Đạt |
| Lặp lại đúng thông báo trên | Mã trả lời đã xử lý, ví và sổ cái không đổi | Câu trả lời về nạp qua ZaloPay [1] | Đúng như mong đợi | Đạt |
| Đơn đã hủy nhận thông báo hợp lệ | Cộng một lần như ca trên | Giả định kỹ thuật của kế hoạch [1] | Không áp dụng, vì không có đường nào đặt đơn nạp qua cổng thành đã hủy | Không áp dụng |
| Thông báo sai mã ứng dụng; sai chữ ký; lệch số tiền; không có đơn; thân rỗng | Từ chối ở mỗi ca, ví không đổi | Câu trả lời về nạp qua ZaloPay [1] | Đúng như mong đợi | Đạt |
| Tạo đơn khi cổng giả từ chối | 502, không còn thanh toán kẹt ở trạng thái chờ | Giả định kỹ thuật của kế hoạch [1] | Chưa có ca, vì cổng giả luôn chấp nhận đơn | Chưa chạy |
| Tạo đơn thành công: thời hạn đơn gửi cổng | Bằng thời gian chờ cấu hình cộng 60 giây; lời gọi cổng ngoài giao dịch | Câu trả lời về nạp qua ZaloPay [1] | Thời hạn đơn 960 giây đúng; phần gọi cổng ngoài giao dịch bỏ, xem mục 3.4 | Đạt một phần |
| Trang kết quả nạp, đơn thành công | Chỉ có trạng thái, số tiền, mã đơn, cờ thử nghiệm, hạn; không có mã thanh toán và mã ví | Câu trả lời về nạp qua ZaloPay [1] | Đúng như mong đợi | Đạt |
| Hỏi kết quả hai lần trong 2 giây cho đơn đang chờ | Cổng chỉ được hỏi một lần | Câu trả lời về nạp qua ZaloPay [1] | Đúng như mong đợi | Đạt |
| Mã đơn không tồn tại | 404 | Quy ước lỗi của máy chủ [1] | Đúng như mong đợi | Đạt |
| Khởi động với địa chỉ cổng thật, không bật cờ cho phép | Máy chủ từ chối khởi động; qua khi bật cờ hoặc khi là địa chỉ thử nghiệm | Câu trả lời về địa chỉ thử nghiệm [1] | Đúng như mong đợi (4 ca) | Đạt |
| Nạp 9.999đ, 10.500đ, 20.000.001đ; cùng khóa khác số tiền; PIN sai | 400; 409 khi khác số tiền; 400 khi PIN sai; không thêm dòng nào | Giới hạn nạp và mã PIN của chức năng trước [4] | Đúng như mong đợi | Đạt |
| Danh sách vé có vé đang dùng, hết hạn, đã hủy | Đủ vé, mới nhất trước, hiệu lực đúng, không lộ vé người khác | Câu trả lời về lịch sử mua vé của chức năng trước [4] | Đúng như mong đợi (2 ca) | Đạt |
| Kênh nạp khi bật nạp trực tiếp và không có cổng | Kênh nạp trực tiếp; luật chọn: cổng thắng, sau đó nạp trực tiếp, nếu không thì không có kênh | Câu trả lời về địa chỉ thử nghiệm, kế hoạch mục 5 [1] | Đúng như mong đợi (7 ca) | Đạt |
| Hồi quy giá: ga 1 đến ga 2 metro 2A, ga 1 đến ga 12, buýt tiền mặt 1 km, chia vé 300.000đ | 8.595đ; 18.625đ; 4.000đ; 216.585đ + 83.415đ = 300.000đ | Số khóa của dự án [5] | Đúng ở các bộ kiểm giá và phân bổ; riêng một ca cổng quẹt thẻ metro lỗi vì mã ga đổi ở chức năng trước | Đạt, kèm một lỗi ngoài phạm vi |

Bảng 3.2. Kết quả kiểm thử kịch bản (31 ca)

Tổng hợp 31 ca kịch bản: 28 đạt, 1 đạt một phần, 1 không áp dụng, 1 chưa chạy, 0 không đạt [3]. Trong bảng 3.2, một số hàng gộp nhiều ca của cùng một nhóm.

Kiểm đơn vị: 10 hàng đạt, 1 hàng chưa có ca riêng [3]. Các hàng đạt gồm quy tắc phân nhóm sổ cái (11 ca), chốt chặn địa chỉ (host giả mạo không qua), bộ chuyển kết quả nạp (không lộ trường nội bộ), nhóm vé và đếm ngược (ví dụ 90 giờ ra "3 ngày 18 giờ", 5 giờ 7 phút ra "5 giờ 7 phút", 59 giây ra "dưới 1 phút"), bộ lọc chuyến (ngày bắt đầu 00:00 và kết thúc 23:59:59.999 theo múi giờ +07:00), mệnh giá nhanh, menu, biên lai PDF và trang đích theo vai. Hàm định dạng tiền chưa có ca riêng, vì hàm không đổi và đang được hai bộ kiểm khác dùng, đều đạt [3].

Kiểm màn hình: 15 ca. 12 ca đã được duyệt giao diện, trong đó bốn màn có thêm Playwright đạt, 5 ca. Hai ca đã duyệt nhưng chưa chụp lại: bước mua vé ở 390 px, và trang tìm chuyến vì dữ liệu giả thiếu làm ảnh chụp lỗi. Một ca chưa test: phóng chữ 200%, xoay màn hình và đọc bằng trình đọc màn hình [3].

Kết quả chạy theo lớp [3]:

- Máy chủ, nhóm ca của chức năng và ví: 83 ca. Sau khi sửa 3 ca viết sai dữ liệu mẫu, bộ sổ cái 21 ca và bộ lọc chuyến 10 ca đạt [3].
- Máy chủ, nhóm vé, giá, phân bổ: 107 ca, 1 lỗi ở ca cổng quẹt thẻ metro.
- Máy chủ, nhóm ví khác: 73 ca, 6 lỗi và 2 lỗi chạy, không thuộc chức năng này.
- Chạy toàn bộ một lượt: 999 ca, 358 lỗi chạy, trong đó 265 dòng báo cơ sở dữ liệu hết kết nối khi nhiều ngữ cảnh Spring cùng mở. Kết quả này không được dùng, và các nhóm được chạy lại riêng.
- Vitest: 337 đạt, 7 lỗi, cả 7 không do chức năng này.
- Playwright: 5 ca đạt.
- Kiểm tra kiểu, kiểm tra mã nguồn các tệp đổi, kiểm tra bản dịch (1470 khóa) và kiểm tra màu và khoảng cách: sạch.
- Đặc tả giao diện lập trình: xuất và kiểm khớp.

Các lỗi không do chức năng này: một ca cổng quẹt thẻ metro và ba ca nạp dữ liệu mạng lưới lỗi vì mã ga đổi ở chức năng trước; một ca phát lại nạp tiền khác biệt do mã biên lai email đã có sẵn; các ca thẻ vật lý, nạp vé demo, đếm tập lệnh tạo bảng và lưu bằng chứng lỗi ở tệp không thuộc chức năng này; bảy ca Vitest ở menu nhân viên, email demo, đăng nhập, biểu mẫu ưu đãi, thẻ gợi ý và biểu mẫu nạp [3].

Rủi ro đã biết, chưa sửa: sổ cái tải toàn bộ dòng của một tài khoản rồi cắt trang trong bộ nhớ, vì cần gộp tạm giữ và hoàn lại thành một thẻ. Tài khoản có rất nhiều dòng sẽ chậm, và cần truy vấn phân trang ở cơ sở dữ liệu khi lên sản xuất [1][6].

## 3.4. Kết quả đối chiếu với đặc tả

Vòng rà soát thứ nhất kết luận chưa khớp đặc tả vì còn ô kết quả chưa đạt và ba lỗi mức Major. Biên lai nạp tiền đã sửa. Hai việc còn lại chờ người phụ trách quyết. Các số khóa của dự án không bị đổi [6].

Đối chiếu từng nội dung đã duyệt:

1. Bốn mục chính, tiêu đề gọn, số dư theo vé đang dùng: đạt theo các ca màn hình đã duyệt [3].
2. Nạp tiền qua cổng thử nghiệm, nhãn môi trường thử nghiệm, kết quả hỏi lại máy chủ: đạt, riêng ca cổng giả từ chối đơn chưa có ca chạy [3].
3. Sổ cái lọc theo nhóm và ngày: đạt theo các ca sổ cái [3].
4. Lịch sử chuyến đi có bộ lọc: đạt theo các ca lọc chuyến [3].
5. Biên lai nạp tiền: đã sửa và có ca đơn vị cho biên lai PDF [3][6].
6. Khả năng truy cập (phóng chữ, xoay màn hình, trình đọc màn hình): chưa đạt, vì chưa test [3].

Phạm vi rà soát có giới hạn: các thành phần danh sách chuyến, danh sách sổ cái, danh sách vé, màn vé, thẻ chủ, bảng giờ chạy, khám phá tuyến, dải tiêu đề và cấu hình menu chưa được đọc kỹ, nên không thể coi là đã sạch [6].

## 3.5. Giới hạn

Việc còn mở theo biên bản rà soát vòng 1 [6]:

| Việc | Trạng thái | Căn cứ |
|---|---|---|
| Khóa cấu hình ZaloPay còn ghi sẵn trong tập lệnh tạo tệp môi trường, cấu hình và tệp triển khai | Mở, chờ người phụ trách quyết | [6] |
| Lời gọi tạo đơn ở cổng nằm trong giao dịch cơ sở dữ liệu; cổng chậm giữ kết nối, có thể có đơn mồ côi ở cổng nếu việc lưu lỗi; hiện có giới hạn thời gian chờ | Mở, chờ người phụ trách quyết | [6] |
| Biên lai nạp tiền | Đã sửa | [6] |
| Năm phát hiện mức Minor về mã (cửa 2 giây, vé đã phát hành quá hạn, mã phương thức viết cứng, lỗi 400 chưa ghi nhật ký, lỗi đọc số dư) | Mở | [6] |
| Sổ cái lọc trong bộ nhớ | Rủi ro đã biết | [6] |
| Ca cổng giả từ chối đơn, hai ca chụp màn hình, ca truy cập | Chưa đạt, kết quả chưa đổi | [3][6] |

Bảng 3.3. Việc còn mở sau rà soát vòng 1

Giới hạn tốc độ hỏi cổng nằm trong bộ nhớ một tiến trình, chỉ đúng khi chạy một máy chủ. Khi chạy nhiều bản, cần chuyển sang bảng khóa chống gửi trùng hoặc khóa hàng [6]. Chưa làm: hành trình đa phương tiện, tự động nạp, cảnh báo số dư thấp, nội dung tab Gợi ý [1].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Quy tắc phân nhóm sổ cái | LedgerCategoryRules | server, gói service/calculator |
| Tham số nhóm lọc sổ cái | category (TOPUP, SPEND, REFUND) | server, lệnh xem sổ cái |
| Kênh nạp tiền trong câu trả lời số dư | topUpChannel, TopUpChannel (GATEWAY_SANDBOX, GATEWAY_LIVE, DIRECT_DEMO, NONE), WalletBalanceResponse | server, gói enums và dto |
| Kết quả nạp trả về trang kết quả | TopUpReturnResponse, TopUpPaymentMapper, trường paidAt | server |
| Chốt chặn địa chỉ cổng | ZaloPayProperties, cờ ZALOPAY_ALLOW_PRODUCTION | server, cấu hình |
| Khóa cấu hình ZaloPay | ZALOPAY_KEY1, ZALOPAY_KEY2, ZALOPAY_APP_ID | tập lệnh init-env.mjs, application.properties |
| Lời gọi tạo đơn ở cổng | createOrder (trong createTopUp), zaloPayRestTemplate | server |
| Menu hành khách | navConfig.ts, BottomNav.tsx | frontend/src/components/layout |
| Dải tiêu đề gọn | PageHero (compact, hideBreadcrumb) | frontend/src/components/layout |
| Trang chủ | PassengerHome, MyCardPanel | frontend/src/features |
| Vé: nhóm và đếm ngược | TicketsScreen, MyTicketsList, ticketGrouping.ts | frontend/src/features/tickets |
| Ví: nạp, giao dịch, biên lai | WalletPanel, WalletTopUpForm, QuickAmountChips, LedgerCategoryChips, TopUpResultPanel, TopUpReceipt, topUpReceiptPdf.ts | frontend/src/features/wallet |
| Chuyến đi và bộ lọc lịch sử | RideHistoryFilters, rideFilter.ts | frontend/src/features |
| Bộ kiểm thử kịch bản chính | WalletStatementScenarioTest, RideHistoryFilterScenarioTest, ZaloPayTopUpScenarioTest | server/src/test |

Bảng 3.4. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai, các màn hình và bảy lệnh gọi, 31 ca kịch bản, 11 hàng đơn vị và 15 ca màn hình cùng kết quả chạy theo lớp, kết quả đối chiếu sáu nội dung, các việc còn mở và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng, mục 0 (giả định kỹ thuật), mục 1 đến 3 và mục 5 (thay đổi so với kế hoạch); tài liệu phân tích yêu cầu, mục 4 (19 câu trả lời của người phụ trách). (.vibe/UNI-80/PLAN.md, .vibe/UNI-80/SPECS.md)

[2] Tài liệu phân tích yêu cầu của chức năng, mục References (thư viện biểu tượng và pdfmake đã duyệt ở chức năng trước). (.vibe/UNI-80/SPECS.md)

[3] Bảng ca kiểm thử và kết quả đã ghi của chức năng, lần chạy ngày 11/11/2026. (.vibe/UNI-80/TEST.md)

[4] Tổng quan chức năng hủy vé, mã PIN ví và lịch sử chuyến đi, chương 2, mục 2.2; tổng quan chức năng sao kê ví và lịch sử mua vé, chương 2, mục 2.4. (docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-75-huy-ve-pin-vi-lich-su-chuyen-di.md, docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md)

[5] Quy ước dự án, bảng số khóa của dự án (8.595đ, 18.625đ, 4.000đ, 216.585đ + 83.415đ). (CLAUDE.md)

[6] Biên bản rà soát vòng 1 của chức năng. (.vibe/UNI-80/REVIEW.md)
