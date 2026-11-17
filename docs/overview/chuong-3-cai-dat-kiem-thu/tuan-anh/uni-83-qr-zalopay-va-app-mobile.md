Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-83
Nguồn tham chiếu: Kế hoạch triển khai; bảng kết quả kiểm thử ngày 12/11/2026; biên bản rà soát vòng 1 và vòng 2; hướng dẫn triển khai ứng dụng di động (xem danh sách cuối file)

# Chương 3 — Cài đặt và thử nghiệm: nạp ví bằng mã QR ZaloPay và ứng dụng di động

Chương này mô tả cách triển khai ở máy chủ, giao diện web và ứng dụng di động, các lệnh gọi, kết quả kiểm thử đã ghi, phần chưa kiểm trên thiết bị thật và bảng tên khái niệm trong mã nguồn.

## 3.1. Cách triển khai

**Máy chủ.** Dòng thanh toán lưu mã giao dịch và mã ứng dụng của đơn trong một cột sẵn có, đủ để dựng lại mã QR khi đơn còn chờ. Các khóa bí mật của cổng không được lưu ở đây [1][2]. Dịch vụ nạp qua cổng có các việc: liệt kê đơn chờ, kiểm tra quyền theo dõi đơn, đối soát đơn đang chờ và xác nhận kết quả khi hành khách quay về. Mỗi đơn chỉ được hỏi ZaloPay tối đa một lần mỗi 10 giây, hoặc mỗi 2 giây khi hành khách bấm nút xác nhận đã thanh toán [1]. Đối soát còn hỏi lại đơn đã chốt thất bại trong 24 giờ, mỗi đơn cách nhau 5 phút [1][3].

Bộ lập lịch đối soát nền đọc hai biến cấu hình: khoảng cách giữa các lượt và số đơn tối đa mỗi lượt. Mã không có giá trị dự phòng cho hai biến này, các giá trị nằm trong tập lệnh tạo tệp môi trường, tệp cấu hình và tệp triển khai [1][4].

Kênh WebSocket gồm một lớp cấu hình, một lớp xử lý kết nối và một bộ ghi nhớ theo dõi. Sự kiện đổi trạng thái đơn được phát sau khi giao dịch cơ sở dữ liệu hoàn tất. Giới hạn bộ đệm tin nhắn được đặt qua tham số của máy chủ Tomcat. Cách đặt này thay thế một cách đặt trước đó làm các kiểm thử có MockMvc không khởi động được [3]. Giới hạn kết nối được nêu ở chương 2.

**Giao diện web.** Màn QR có bảng quét mã, bảng kết quả, thẻ đơn chờ, hàm xử lý luồng nạp và hàm nối WebSocket. Địa chỉ WebSocket của web đọc từ một biến cấu hình riêng [1].

**Ứng dụng di động.** Màn QR nhận mã đơn rồi tìm đơn trong danh sách đơn chờ của chính người dùng, lấy QR, số tiền, hạn và cờ môi trường thử nghiệm từ đó. Đơn không thuộc người dùng thì không có mã QR [1][5]. Ứng dụng tổ chức theo thư mục định tuyến, gồm nhóm đăng nhập, nhóm màn có thanh dưới, màn thanh toán và màn đổi mật khẩu, kèm các thư mục tính năng. Hướng dẫn chạy và dựng bản cài nằm ở tài liệu triển khai riêng [5].

**Sửa sau rà soát mức Minor.** Bản đồ nạp Leaflet từ gói của ứng dụng và WebView chỉ cho điều hướng trang trống. Lớp gọi API quên mã CSRF khi đổi người dùng, nay gộp các lời gọi lấy mã và chỉ gửi lại khi gặp lỗi 403 với mã mới khác mã cũ. Bản phát hành bắt buộc địa chỉ API dùng HTTPS. Ứng dụng cho chụp hoặc chọn ảnh và hiện thông báo kèm nút mở Cài đặt khi bị từ chối quyền. Socket không nối lại khi máy chủ đóng với mã 1008. Màn QR đọc tiếp 5 phút sau khi đơn thất bại hoặc hết hạn để hiện khoản cộng muộn. Phía máy chủ, số kết nối được đếm nguyên tử theo người dùng, tuổi thọ kết nối tối đa 30 phút, đơn thất bại không bị bỏ quên, và kết nối đã đóng bị bỏ qua [2][3].

## 3.2. Giao diện và giao tiếp

Ảnh chụp màn hình không đính kèm trong tài liệu nguồn của chức năng. Người phụ trách đã chạy ứng dụng bằng Expo Go và duyệt giao diện [3].

- **Màn QR trên web.** Ở màn rộng, màn có ba cột: tên hệ thống kèm số tiền, mã QR kèm đếm ngược, ba bước hướng dẫn, và có hướng dẫn thử nghiệm thu gọn. Ở màn 390 px, nội dung xếp dọc: mã QR, số tiền, đếm ngược, ba bước. Đếm ngược đổi màu khi còn dưới 2 phút. Hết hạn thì hiện nút "Tạo mã mới", bấm vào mở ô PIN với số tiền cũ. Thanh toán xong, màn hiện số tiền, mã giao dịch có nút sao chép, số dư mới, "Xem biên lai" và "Về ví". Màn không có nút hủy [2][3].
- **Ví.** Thẻ "Đơn nạp đang chờ thanh toán" có đếm ngược và nút "Tiếp tục thanh toán" mở lại đúng mã QR [3].
- **Ứng dụng di động.** Các màn gồm đăng nhập, đăng ký, quên mật khẩu, trang chủ, vé, ví, chuyến đi và hồ sơ. Màn QR của ứng dụng cùng dùng lệnh gọi với web [5].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xem các đơn nạp đang chờ của ví, chỉ nhận trạng thái chờ | GET /wallets/{id}/top-up-requests?status=PENDING | Chủ ví |
| Tạo đơn nạp qua cổng | POST /wallets/{id}/top-up-requests | Chủ ví |
| Xem kết quả nạp, có thể đọc ngay bằng tham số mới | GET /payments/zalopay/return | Hành khách |
| Theo dõi trạng thái đơn theo thời gian thực | WebSocket tại đường dẫn gốc API cộng /ws/top-ups | Chủ đơn, tối đa 3 kết nối mỗi người |
| Lấy mã CSRF cho ứng dụng | GET /auth/csrf | Ứng dụng di động |

Bảng 3.1. Các lệnh gọi giữa giao diện, máy chủ và kênh theo dõi

Đặc tả giao diện lập trình đã được xuất lại và kiểm khớp [3].

## 3.3. Kiểm thử

Các ca kịch bản máy chủ gọi lệnh thật. Các ca đơn vị kiểm hàm tính ở máy chủ, web và ứng dụng di động. Ca màn hình do người phụ trách xem khi chạy giao diện. Môi trường là Linux, Chromium 1208 cho Playwright, ngày chạy 12/11/2026 [3]. Giá trị mong đợi lấy từ câu trả lời của người phụ trách và kế hoạch triển khai [2][3][4].

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Ví có 2 đơn đang chờ chưa hết hạn và 1 đơn đã thành công; xem đơn chờ | Đúng 2 đơn, mới nhất trước, mỗi đơn có liên kết mở ZaloPay, mã đơn, hạn và số tiền | Quyết định danh sách đơn chờ [2] | Đúng như mong đợi | Đạt |
| Có 1 đơn chờ đã quá hạn và 1 đơn thất bại | Danh sách không có đơn nào | Quyết định danh sách đơn chờ [4] | Đúng như mong đợi | Đạt |
| Ví khác gọi; ví không tồn tại | 403; 404 | Quy tắc chỉ chủ ví được đọc [4] | Đúng như mong đợi | Đạt |
| Lọc theo trạng thái thành công, trạng thái không hợp lệ, hoặc không có trạng thái | 400 cho cả ba | Danh sách chỉ nhận trạng thái chờ [4] | Đúng như mong đợi (3 ca) | Đạt |
| Xem kết quả của đơn đang chờ | Thân trả về không có mã giao dịch, liên kết, mã thanh toán và mã ví | Yêu cầu trả kết quả gọn [4] | Đúng như mong đợi | Đạt |
| Tạo đơn thành công rồi đọc cột lưu mã giao dịch | Chỉ có mã giao dịch và mã ứng dụng, không có khóa bí mật | Giả định kỹ thuật của kế hoạch [4] | Đúng như mong đợi | Đạt |
| Tạo đơn hai lần cùng khóa chống gửi trùng | Cùng một thanh toán, danh sách chờ chỉ có một đơn | Quy tắc khóa chống gửi trùng của chức năng ví [4] | Đúng như mong đợi | Đạt |
| Chạy lại toàn bộ ca nạp qua cổng của hai chức năng trước | Tất cả vẫn đạt | Hồi quy [3] | 35 ca đạt | Đạt |
| Hồi quy giá: 8.595đ, 18.625đ, 4.000đ, chia vé 300.000đ thành 216.585đ + 83.415đ | Các giá trị khóa không đổi | Số khóa của dự án [6] | 36 ca đạt ở các bộ kiểm cước và phân bổ | Đạt |
| Đối soát nền: đơn đang chờ, ZaloPay báo đã thu đúng số tiền, chạy hai lượt cách 11 giây, không có màn nào mở | Đơn thành công; số dư tăng 100.000đ; đúng một dòng sổ cái nạp | Kế hoạch, thay đổi ngày 12/11/2026 [4] | Đúng như mong đợi | Đạt |
| Đơn chờ quá 16 phút, ZaloPay báo chưa thanh toán | Đơn thất bại, số dư không đổi | Hướng dẫn của ZaloPay: sau 15 phút phải tự truy vấn [4] | Đúng như mong đợi | Đạt |
| Hai đơn mở và giới hạn lượt là 1 | ZaloPay chỉ được hỏi một lần | Kế hoạch, thay đổi ngày 12/11/2026 [4] | Đúng như mong đợi | Đạt |
| ZaloPay báo đã thu nhưng số tiền khác đơn | Đơn vẫn chờ, số dư không đổi | Quy tắc kiểm số tiền của chức năng nạp qua ZaloPay [4] | Đúng như mong đợi | Đạt |
| Hỏi kết quả hai lần trong 10 giây, một lần đọc ngay sau 3 giây, một lần sau 11 giây | ZaloPay được hỏi 1, 2 rồi 3 lần | Kế hoạch, thay đổi ngày 12/11/2026 [4] | Đúng như mong đợi | Đạt |
| Đơn đã chốt thất bại khi hết hạn, sau đó ZaloPay báo đã thu 100.000đ | Đơn thành công; số dư 100.000đ; một dòng sổ cái | Câu trả lời về hỏi lại đơn thất bại [3] | Đúng như mong đợi | Đạt |
| Đối soát chạy mỗi phút với một đơn thất bại | Đơn chỉ bị hỏi lại một lần trong 5 phút | Câu trả lời về hỏi lại đơn thất bại [3] | Đúng như mong đợi | Đạt |
| Kênh theo dõi: chủ ví xem được đơn, người khác nhận "không tìm thấy", tin đẩy chỉ có mã đơn và trạng thái, tối đa 5 đơn mỗi kết nối, đóng kết nối thì quên theo dõi | Như mô tả | Giới hạn của kênh theo dõi [3][4] | Đúng như mong đợi (nhóm ca của lớp xử lý) | Đạt |
| Kết nối WebSocket thật: không phiên; chủ đơn nhận thành công ngay sau thông báo từ cổng; người khác; đơn thất bại | 401; nhận tin thành công; không tìm thấy; nhận tin thất bại và ví không cộng | Giới hạn của kênh theo dõi [3] | Đúng như mong đợi (4 ca) | Đạt |
| Kết nối thứ tư của cùng một người | Bị đóng, người khác không bị ảnh hưởng | Tối đa 3 kết nối mỗi người [3] | Đúng như mong đợi | Đạt |
| Tin đăng ký thứ 31 trên một kết nối | Bị từ chối vì quá nhiều | Tối đa 30 tin đăng ký [3] | Đúng như mong đợi | Đạt |
| Kết nối quá 30 phút vẫn còn gửi tín hiệu duy trì | Kết nối cũ bị đóng, kết nối mới không bị đóng | Tuổi thọ tối đa 30 phút [3] | Đúng như mong đợi | Đạt |
| 12 lượt bắt tay đồng thời của một người | 12 − 3 = 9 lượt bị đóng, giữ 3 | Tối đa 3 kết nối mỗi người [3] | Đúng như mong đợi | Đạt |
| Kết nối đã đóng; đẩy tin thất bại rồi thành công | Không thêm theo dõi; hai tin được đẩy, danh sách rỗng sau tin thành công | Phát hiện rà soát vòng 1 và vòng 2 [3] | Đúng như mong đợi | Đạt |
| Ứng dụng: lớp gọi API, mã CSRF, lỗi 401, lỗi mạng, địa chỉ HTTPS bản phát hành, ô bản đồ, trang bản đồ không gọi CDN, socket đóng mã 1008 | Theo mô tả của từng ca | Câu trả lời về xác thực và bản đồ của ứng dụng [2][3] | Đúng như mong đợi (nhóm ca M1 đến M18) | Đạt |
| Kiểm đơn vị phía web: trạng thái bảng quét, màu đếm ngược theo ngưỡng 2 phút, gộp đơn chờ không trùng, bảng quét, thẻ đơn chờ, nhịp đọc: dưới 120 giây đầu đọc mỗi 3 giây, từ giây thứ 120 đọc mỗi 5 giây | Như mô tả | Quyết định thiết kế ở chương 2 [2][4] | Đúng như mong đợi | Đạt |
| Kiểm đơn vị: từ điển bản dịch web và ứng dụng | Cùng bộ khóa, không thiếu | Quy ước dịch vi/en [3] | Đúng như mong đợi (không thiếu khóa; web có 1548 khóa) | Đạt |
| Ứng dụng gửi yêu cầu POST có mã CSRF; nhận 401 khi có phiên | Máy chủ trả 200; phiên kết thúc | Câu trả lời về xác thực của ứng dụng [2] | Chưa chạy, vì cần thiết bị thật | Chưa chạy |

Bảng 3.2. Kết quả kiểm thử kịch bản và kiểm thử đơn vị

Ca màn hình: 7 ca web (màn QR ba cột, 390 px, thành công ngay trên màn, đổi màu dưới 2 phút, hết hạn với nút tạo mã mới, thẻ đơn chờ, không có nút hủy) đã được duyệt giao diện, trong đó ba ca có thêm Playwright đạt. Các ca màn hình còn lại chưa test [3]:

- toàn bộ màn của ứng dụng trên Android và iOS qua Expo Go;
- nạp ví và mã QR trên ứng dụng;
- bản đồ tuyến và lịch sử trên ứng dụng;
- hồ sơ danh tính và đơn miễn giảm trên ứng dụng;
- màn QR web khi trả bằng ứng dụng ZaloPay Sandbox, kể cả khi tab ở nền;
- trả tiền rồi đóng trình duyệt và mở lại sau vài phút.

Kết quả chạy tổng hợp ngày 12/11/2026 [3]:

- Máy chủ, ca nạp qua cổng: 35 ca đạt trong lần chạy đầu. Sau khi thêm các ca đối soát đơn thất bại, bộ này được 37 ca đạt, cùng 14 ca của lớp xử lý WebSocket và 4 ca WebSocket thật, tổng 55 ca đạt.
- Máy chủ, bộ sổ cái ví: 21 ca đạt. Bộ nạp ví có một ca lỗi có sẵn, do thân biên lai email khác nhau giữa hai lần gọi, không thuộc chức năng này.
- Web: Vitest 368 đạt, 7 lỗi có sẵn không do chức năng này. Playwright 6 ca đạt.
- Kiểm tra kiểu, kiểm tra mã nguồn của thư mục ví, kiểm tra bản dịch (1548 khóa), kiểm tra màu và khoảng cách: sạch.
- Ứng dụng di động: kiểm tra kiểu và công cụ kiểm phiên bản thư viện Expo (20 trên 20) sạch. Hai gói Android và iOS dựng được.
- Đặc tả giao diện lập trình: xuất và kiểm khớp.

Chưa kiểm trên thiết bị thật: môi trường kiểm thử không có điện thoại hay trình giả lập. Người phụ trách đã chạy Expo Go và duyệt giao diện [3].

## 3.4. Kết quả đối chiếu với đặc tả

Vòng rà soát thứ nhất ngày 12/11/2026 kết luận chưa khớp vì còn ô kết quả trống. Năm phát hiện được sửa: đối soát đơn thất bại, màn QR đọc số tiền từ máy chủ, giới hạn kết nối, bỏ giá trị dự phòng của biến cấu hình, và kiểm tên miền bản đồ [3][7]. Các phát hiện khác được hoãn: ô kết quả cần máy thật, bộ nhớ chống hỏi dồn trong từng máy chủ, nguồn Leaflet và ô bản đồ tình nguyện, nghi ngờ lỗi CSRF cần thử trên thiết bị, kiểm tra chặn địa chỉ không phải HTTPS ở bản phát hành, chụp ảnh, lỗi hiếm khi cổng không trả mã, và hai điểm nhỏ về giao diện [7]. Điểm của vòng rà soát thứ hai là 1 trên 3, chỉ để tham khảo: tiêu chí chưa đạt là khớp đặc tả do ô kết quả trống và tài liệu còn chỗ lệch mã. Tiêu chí an toàn mã đạt, không còn lỗi Blocker hay Major [8].

Đối chiếu nội dung đã duyệt:

1. Chỉ nạp ví, cộng đúng một lần, đơn chờ, hỏi lại đơn thất bại: đạt theo các ca nạp qua cổng và đối soát [3].
2. Kênh WebSocket có giới hạn 3 kết nối, 30 tin đăng ký, 10 phút im lặng, 30 phút tuổi thọ: đạt theo các ca của lớp xử lý và WebSocket thật [3].
3. Màn QR web theo thiết kế: đạt theo bảy ca màn hình đã duyệt [3].
4. Ứng dụng di động theo phạm vi đã duyệt: đạt ở phần hàm và lớp gọi API; chưa kiểm trên thiết bị thật [3].

## 3.5. Giới hạn

- Các ca trên thiết bị thật chưa chạy, nên chưa thể ghi kết luận khớp đặc tả đầy đủ [3][7].
- Bộ nhớ chống hỏi dồn nằm trong từng máy chủ. Khi chạy nhiều máy chủ, cần thêm cột thời điểm hỏi cổng gần nhất qua quy trình đổi thiết kế [2][7].
- Leaflet và ô bản đồ tình nguyện được chấp nhận cho bản thử, cần đổi trước khi phát hành thật [7].
- Mã CSRF của ứng dụng cần thử trên thiết bị thật [7].
- Chưa làm: thông báo đẩy, thẻ vật lý, nạp tự động [2].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Cột lưu mã giao dịch của dòng thanh toán | providerPayload (zpTransToken, appId), bảng tblPayment | server, gói entity |
| Dịch vụ nạp qua cổng | TopUpPaymentService: listPending, canWatch, reconcilePending, confirmFromReturn | server, gói service |
| Truy vấn đơn nạp đang mở | PaymentRepository.findOpenGatewayTopUpsNewestFirst | server, gói repository |
| Bộ lập lịch đối soát nền | TopUpReconciliationScheduler | server |
| Biến cấu hình đối soát | ZALOPAY_RECONCILE_DELAY_SECONDS, ZALOPAY_RECONCILE_BATCH_SIZE | scripts/init-env.mjs, docker-compose.yml, application.properties |
| Kênh WebSocket | WebSocketConfig, TopUpWebSocketHandler, TopUpSocketRegistry, sự kiện TopUpStatusChanged | server, gói config và websocket |
| Nguồn gốc cho phép của WebSocket | AUTH_CORS_ALLOWED_ORIGINS | cấu hình máy chủ |
| Địa chỉ WebSocket phía web | NEXT_PUBLIC_WS_URL | frontend |
| Màn QR và thẻ đơn chờ trên web | ZaloPayScanPanel, TopUpOutcome, PendingTopUps | frontend/src/features/wallet |
| Hàm luồng nạp và nối WebSocket | topUpFlow.ts, topUpSocket.ts | frontend/src/features/wallet/lib |
| Màn QR của ứng dụng | PayScreen | mobile/src/features/wallet |
| Lớp gọi API của ứng dụng | apiClient | mobile/src/lib |
| Bản đồ của ứng dụng | MapView | mobile/src/features/map |
| Tập lệnh chép mã dùng chung | scripts/sync-mobile-shared.mjs | scripts |
| Địa chỉ API của ứng dụng | EXPO_PUBLIC_API_BASE_URL | mobile |
| Bộ kiểm thử kịch bản nạp qua cổng và WebSocket | ZaloPayTopUpScenarioTest, TopUpWebSocketHandlerTest, TopUpWebSocketScenarioTest | server/src/test |

Bảng 3.3. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai ở máy chủ, web và ứng dụng, các màn hình và năm lệnh gọi, kết quả kiểm thử đã ghi cùng phần chưa kiểm trên thiết bị thật, kết quả đối chiếu bốn nội dung, năm giới hạn và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng, mục 1 đến 3 (máy chủ, web, ứng dụng) và mục 5b (thay đổi ngày 12/11/2026). (.vibe/UNI-83/PLAN.md)

[2] Tài liệu phân tích yêu cầu của chức năng, mục 2 (22 câu hỏi và câu trả lời của người phụ trách). (.vibe/UNI-83/SPECS.md)

[3] Bảng ca kiểm thử và kết quả đã ghi của chức năng, các lần chạy ngày 12/11/2026. (.vibe/UNI-83/TEST.md)

[4] Tài liệu phân tích yêu cầu, phần ghi nhận sau rà soát vòng 1 ngày 12/11/2026 (câu hỏi và câu trả lời), và kế hoạch triển khai mục 0 và 5b. (.vibe/UNI-83/SPECS.md, .vibe/UNI-83/PLAN.md)

[5] Hướng dẫn triển khai ứng dụng di động. (docs/deploy/mobile-app.md)

[6] Quy ước dự án, bảng số khóa của dự án (8.595đ, 18.625đ, 4.000đ, 216.585đ + 83.415đ). (CLAUDE.md)

[7] Biên bản rà soát vòng 1 của chức năng, bảng "Đã xử lý". (.vibe/UNI-83/REVIEW.md)

[8] Biên bản rà soát vòng 2 của chức năng, điểm 1 trên 3. (.vibe/UNI-83/REVIEW-2.md)
