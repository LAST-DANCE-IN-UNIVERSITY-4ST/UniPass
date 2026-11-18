Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-83
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; kế hoạch triển khai; bảng kết quả kiểm thử; hướng dẫn triển khai ứng dụng di động; tài liệu cổng thanh toán ZaloPay (xem danh sách cuối file)

# Chương 2 — Phân tích và thiết kế: nạp ví bằng mã QR ZaloPay và ứng dụng di động

Chương này nêu ba điểm yếu của luồng nạp ví trước đây, các quyết định thiết kế của luồng mới, cách bảo vệ kênh cập nhật tức thì và phạm vi của ứng dụng di động cho hành khách.

## 2.1. Vấn đề của luồng nạp ví trước chức năng này

Trước chức năng này, hành khách đã nạp ví bằng mã QR của môi trường thử nghiệm ZaloPay (ZaloPay Sandbox), nhưng luồng còn ba điểm yếu [1][4]:

- Mã QR chỉ nằm trong bộ nhớ của trang. Khi hành khách rời trang, không có danh sách đơn nạp đang chờ để quay lại [1].
- Màn QR hỏi trạng thái mỗi 60 giây theo khuyến nghị của hướng dẫn QR, và máy cục bộ không có địa chỉ công khai nên cổng không thể gọi báo kết quả. Kết quả ở máy này chỉ đến từ việc truy vấn.
- Thành công chỉ hiện sau khi chuyển sang trang kết quả, sau tối đa 60 giây.

Hành khách cũng chưa có ứng dụng trên điện thoại. Người phụ trách yêu cầu làm ứng dụng giống bản web dành cho hành khách [2].

## 2.2. Thiết kế luồng nạp ví

| Quyết định | Nội dung | Căn cứ |
|---|---|---|
| Chỉ nạp ví | Không thanh toán vé trực tiếp bằng ZaloPay; mua vé vẫn trả từ ví | [2] |
| Thời hạn đơn | Cấu hình được, đếm ngược trên màn QR, còn dưới 2 phút thì đổi màu cảnh báo | [2] |
| Kết quả ngay trên màn QR | Không chuyển trang khi thanh toán xong | [2] |
| Tạo mã mới | Hành khách nhập lại PIN, đơn mới dùng khóa chống gửi trùng mới | [2] |
| Danh sách đơn chờ | Thêm một lệnh xem các đơn nạp đang chờ của ví | [2] |
| Nút hủy và nút mở ZaloPay | Không có. Hành khách chụp màn hình rồi quét ảnh trong ứng dụng ZaloPay | [2] |
| Màn QR của ứng dụng | Chỉ nhận mã đơn từ liên kết điều hướng. Số tiền, hạn và cờ môi trường thử nghiệm đọc từ máy chủ, và QR chỉ hiện sau khi máy chủ xác nhận đơn thuộc về người dùng | [3] |
| Cập nhật tức thì | Kênh WebSocket báo có thay đổi. Màn QR đọc dự phòng mỗi 15 giây khi kênh sống, và mỗi 3 giây rồi 5 giây khi kênh không có | [3][4] |
| Đối soát nền | Máy chủ định kỳ hỏi ZaloPay về các đơn đang chờ, mỗi đơn cách nhau ít nhất 10 giây | [4] |
| Đơn đã chốt thất bại | Đơn chốt thất bại khi hết hạn của UniPass (sớm hơn hạn ZaloPay 1 phút) vẫn được hỏi lại trong 24 giờ, mỗi đơn cách nhau 5 phút. Nếu ZaloPay báo đã thu và số tiền khớp thì cộng ví đúng một lần | [3] |

Bảng 2.1. Quyết định thiết kế của luồng nạp ví bằng mã QR

Người phụ trách đã thay mức hỏi 60 giây bằng nhịp đọc ngắn hơn ngày 12/11/2026, vì sau khi trả tiền ở ứng dụng thử nghiệm, màn nạp không tự hiện thành công. Lý do được nêu là hệ thống sắp phát hành cho khoảng một triệu người dùng nên cần mượt và chính xác [4].

Số dư luôn do máy chủ ghi, sau khi truy vấn cổng thấy đã thu tiền và số tiền khớp với đơn. Kênh WebSocket chỉ báo có thay đổi, không mang số tiền [3][4]. Dữ liệu mã giao dịch lưu trong cột sẵn có của dòng thanh toán, nên chức năng không đổi bảng [3].

Máy chủ giữ nguyên quy tắc cộng ví: khóa dòng, một dòng sổ cái nạp, kiểm số tiền, và gửi lặp không cộng hai lần. Nhờ vậy ví chỉ được cộng đúng một lần dù màn hình, thông báo từ cổng và đối soát nền cùng chạy [4].

Luồng xử lý:

1. Hành khách nhập số tiền và PIN. Giao diện gửi yêu cầu tạo đơn nạp [4].
2. Máy chủ tạo đơn ở cổng ZaloPay rồi trả mã QR, hạn và mã đơn [4].
3. Giao diện đăng ký theo dõi mã đơn qua WebSocket [3].
4. Hành khách quét mã bằng ứng dụng ZaloPay Sandbox và thanh toán [2].
5. Khi cổng có địa chỉ công khai, cổng gọi báo kết quả cho máy chủ kèm chữ ký xác thực. Máy chủ cộng ví, ghi sổ cái và báo trạng thái thành công cho giao diện [4].
6. Khi cổng không gọi được, đối soát nền hoặc lần đọc của màn hình hỏi cổng và đi đến cùng kết quả [4].

## 2.3. Bảo mật của kênh WebSocket

Người phụ trách trả lời rằng kênh WebSocket nằm trong phạm vi và cần giới hạn. Các giới hạn là [3]:

- mỗi người tối đa 3 kết nối, kết nối thứ tư bị đóng;
- mỗi kết nối tối đa 30 tin đăng ký theo dõi, từ tin thứ 31 nhận lỗi quá nhiều;
- kết nối bị đóng sau 10 phút không có tin;
- kết nối bị đóng sau tối đa 30 phút tuổi thọ, người phụ trách chấp nhận ngày 12/11/2026. Ứng dụng tự nối lại và bắt tay kiểm tra lại phiên đăng nhập [3][6].

Các điều kiện còn lại gồm: kết nối không có phiên đăng nhập bị từ chối với mã 401; nguồn gốc (Origin) của trình duyệt phải nằm trong danh sách cho phép của cấu hình, còn ứng dụng di động không gửi nguồn gốc trình duyệt [6]; mỗi kết nối theo dõi tối đa 5 đơn [5]; chỉ chủ đơn nhận tin, người khác nhận "không tìm thấy" [5]; tin đẩy chỉ chứa mã đơn và trạng thái [3].

Bộ nhớ theo dõi nằm trong từng máy chủ, kể cả thời điểm hỏi ZaloPay gần nhất của mỗi đơn. Người phụ trách chấp nhận đây là giới hạn của đợt này khi chạy một máy chủ. Tiền vẫn đúng nhờ khóa dòng và kiểm số tiền. Khi chạy nhiều máy chủ, cổng có thể bị hỏi thừa một lần nhưng ví không bị cộng thừa [3][4].

## 2.4. Ứng dụng di động cho hành khách

Ứng dụng nằm ở thư mục riêng cạnh giao diện web, dùng Expo SDK 58 và định tuyến theo thư mục [2][6]. Người phụ trách duyệt bộ thư viện tối thiểu và yêu cầu ứng dụng chạy đúng trên mọi điện thoại, không có lỗi thư viện [2].

- **Phạm vi.** Đăng nhập, đăng ký kèm mã OTP, Trang chủ với mã QR của thẻ ảo, Vé, Ví (giao dịch, nạp bằng QR ZaloPay, PIN, kết quả), Chuyến đi (giờ chạy, tuyến và bản đồ, lịch sử có lọc), Hồ sơ và đổi mật khẩu [2]. Hồ sơ danh tính và đơn miễn giảm kèm ảnh cũng có trong ứng dụng, theo câu trả lời "làm hết" [2][5]. Nhân viên dùng bản web [2]. Yêu cầu thẻ vật lý chưa có trong ứng dụng [2].
- **Dùng chung với web.** Các tệp thuần như kiểu dữ liệu, dịch vụ gọi API, từ điển và hàm thuần được chép nguyên văn từ web bằng một tập lệnh chạy tay. Không viết lại logic nghiệp vụ. Cước và số dư do máy chủ trả [2].
- **Phiên đăng nhập.** Ứng dụng giữ cookie phiên trong kho cookie gốc của hệ điều hành, lấy mã CSRF bằng lệnh riêng của máy chủ và gửi trong tiêu đề. Ứng dụng không lưu mật khẩu hay token. Máy chủ không đổi [2].
- **Bản đồ.** Thư viện Leaflet 1.9.4 nằm sẵn trong ứng dụng, vẽ trong WebView, ô bản đồ lấy từ OpenStreetMap France hoặc máy chủ do cấu hình chỉ định. WebView chỉ cho điều hướng trang trống, nên không liên kết nào đưa bản đồ đi nơi khác [2][6].
- **Phát hành.** Expo Go để chạy thử. Tệp cấu hình dựng bản cài Android có sẵn, người vận hành tự chạy lệnh dựng, vì việc này cần tài khoản Expo [2][6]. Bản cài phải gọi máy chủ qua HTTPS [2].
- **Chưa làm.** Thông báo đẩy, thẻ vật lý và nạp tự động được ghi là đã thiết kế nhưng chưa xây dựng [2].

## 2.5. Điểm chưa chốt

- Hai câu trả lời "làm hết đi" và "chính xác hết luôn" cho phạm vi màn hình của ứng dụng chưa nói rõ có gồm yêu cầu thẻ vật lý hay không, vì đề xuất ban đầu để thẻ vật lý lại đợt sau. Người phụ trách cần xác nhận [2].
- Thư viện Leaflet và ô bản đồ OpenStreetMap tình nguyện được chấp nhận cho bản thử. Cần đổi trước khi phát hành thật [7].
- Kiểm tra trên thiết bị thật chưa làm, xem chương 3 [5].

**Kết đoạn.** Chương này nêu ba điểm yếu của luồng cũ, mười quyết định thiết kế của luồng nạp bằng QR cùng luồng xử lý sáu bước, các giới hạn của kênh WebSocket, phạm vi và cách phát hành ứng dụng di động, và ba điểm chưa chốt.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, mục 1 (điều đã xác nhận từ mã nguồn, phần A và phần B). (.vibe/UNI-83/SPECS.md)

[2] Tài liệu phân tích yêu cầu của chức năng, mục 2 (22 câu hỏi và câu trả lời của người phụ trách). (.vibe/UNI-83/SPECS.md)

[3] Tài liệu phân tích yêu cầu của chức năng, phần ghi nhận sau rà soát vòng 1 ngày 12/11/2026 (câu hỏi R1 đến R6 và câu trả lời). (.vibe/UNI-83/SPECS.md)

[4] Kế hoạch triển khai của chức năng, mục 0 (giả định kỹ thuật) và mục 5b (thay đổi theo yêu cầu ngày 12/11/2026). (.vibe/UNI-83/PLAN.md)

[5] Bảng ca kiểm thử và kết quả đã ghi của chức năng, ngày 12/11/2026. (.vibe/UNI-83/TEST.md)

[6] Hướng dẫn triển khai ứng dụng di động. (docs/deploy/mobile-app.md)

[7] Biên bản rà soát vòng 1 của chức năng, phát hiện về thư viện bản đồ, trạng thái hoãn. (.vibe/UNI-83/REVIEW.md)
