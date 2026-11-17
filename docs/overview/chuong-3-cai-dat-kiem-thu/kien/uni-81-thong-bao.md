Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (thông báo gắn vào cả ba module)
Người phụ trách: Kiên
Mã Jira: UNI-81
Nguồn tham chiếu: bảng ca kiểm thử và kết quả chạy của chức năng thông báo (`.vibe/UNI-81/TEST.md`); đặc tả chức năng thông báo (`.vibe/UNI-81/SPECS.md`); báo cáo rà soát vòng 1 (`.vibe/UNI-81/REVIEW.md`); tài liệu API nhóm Chia và Duyệt (`docs/api/chia-duyet.md`)

> Lưu ý cho người dán: mọi ca kiểm thử đều đạt (41 ca chức năng và 15 ca đơn vị; 54 bài kiểm thử phía máy chủ và 24 bài kiểm thử giao diện). Trạng thái dán vẫn là "Chưa khớp spec" vì báo cáo rà soát vòng 1 kết luận không khớp: các phát hiện F1 đến F7 chưa được sửa và sáu câu hỏi nghiệp vụ quan trọng chưa có đáp án (mục 3.4). Chỉ đổi sang "Sẵn sàng dán" sau khi rà soát kết luận khớp đặc tả.

# Chương 3 — Cài đặt và thử nghiệm: chức năng thông báo

Chương này mô tả cách xây dựng, giao diện, kết quả kiểm thử và các giới hạn của chức năng thông báo.

## 3.1. Cách triển khai

Giao diện. Chuông trên thanh đầu trang hiện số thông báo chưa đọc và danh sách thả xuống mười thông báo mới nhất [1]. Trang hộp thư nhóm thông báo theo ngày Việt Nam (hôm nay, hôm qua, trước đó), có lọc chưa đọc, phân trang, thời gian tương đối, biểu tượng và màu theo loại [2]. Trang cài đặt kênh chỉ dành cho hành khách; khối giờ yên tĩnh chỉ hiện khi bật nhận thư [3]. Trình duyệt mở một luồng sự kiện bằng phiên đăng nhập hiện tại, và đồng thời tự hỏi lại mỗi 30 giây để một máy chủ trung gian giữ luồng cũng chỉ làm trễ vài giây [4]. Nội dung thông báo chỉ có tiếng Việt, còn giao diện có tiếng Việt và tiếng Anh [5].

Máy chủ. Máy chủ chia tầng: tiếp nhận yêu cầu, dịch vụ nghiệp vụ, truy cập dữ liệu. Các công thức thuần (điền mẫu, giờ yên tĩnh, thử lại, chọn kênh, chọn người duyệt đủ điều kiện, định dạng) không phụ thuộc khung phần mềm nên kiểm thử được riêng [6]. Dịch vụ ghi thông báo chạy trong giao dịch của nghiệp vụ gọi [7]. Việc gửi thư và dọn thông báo cũ do một bộ quét theo chu kỳ đảm nhiệm [8]. Cấu hình chỉ đọc từ biến môi trường, không có giá trị mặc định trong mã [9].

Cơ sở dữ liệu và Redis. Một bản di chuyển cơ sở dữ liệu tạo ba bảng thông báo, chỉ mục và dữ liệu mẫu cho hai mươi mã [10]. Redis chạy trong container, chỉ lắp vào địa chỉ nội bộ của máy, mật khẩu lấy từ file cấu hình môi trường, và việc kiểm tra sức khỏe máy chủ không phụ thuộc Redis để Redis mất không làm máy chủ báo hỏng [4].

Hai thay đổi dùng chung cần báo cho nhóm: file cấu hình container (thuộc Tuấn Anh) và cấu hình báo cáo kiểm thử của Maven, làm báo cáo của cả nhóm ghi tên ca bắt đầu bằng mã ca [11].

## 3.2. Giao diện và giao tiếp

Màn hình gồm: chuông trên thanh đầu trang (xem số chưa đọc, mở danh sách, đọc thông báo); trang hộp thư (lọc chưa đọc, phân trang, mở chi tiết); hộp thoại chi tiết (tiêu đề, nội dung, giờ nhận, bảng thông tin; mở ra thì đánh dấu đã đọc); trang cài đặt kênh (bật tắt thư, đặt giờ yên tĩnh) [2] [3]. Người dùng đã duyệt giao diện ngày 12/11/2026 [12].

Bảng 3.1. Các lời gọi giữa giao diện và máy chủ

| Mục đích | Cách gọi | Ai được gọi | Lỗi có thể gặp |
|---|---|---|---|
| Lấy danh sách thông báo của chính mình, mới nhất trước, có lọc chưa đọc | `GET /notifications` | Mọi tài khoản đã đăng nhập | 401 |
| Đếm thông báo chưa đọc | `GET /notifications/unread-count` | Mọi tài khoản đã đăng nhập | 401 |
| Đánh dấu một thông báo đã đọc | `POST /notifications/{id}/read` | Chủ thông báo | 401; 404 kể cả khi thông báo thuộc người khác |
| Đánh dấu tất cả đã đọc, trả số dòng đổi | `POST /notifications/read-all` | Mọi tài khoản đã đăng nhập | 401 |
| Đọc lựa chọn kênh | `GET /notifications/preferences` | Hành khách | 401; 403 với nhân viên |
| Bật tắt thư và đặt giờ yên tĩnh | `PATCH /notifications/preferences/{channel}` | Hành khách | 401; 403; 422 khi tắt kênh trong ứng dụng |
| Nhận luồng sự kiện tức thời | `GET /notifications/stream` | Mọi tài khoản (phiên đăng nhập) | 401 |

Nguồn của Bảng 3.1: [13]. Lựa chọn kênh dùng phương thức cập nhật một phần vì lớp gọi API của giao diện chỉ hỗ trợ các phương thức lấy, tạo, cập nhật một phần và xóa [14].

## 3.3. Kiểm thử

Các ca được sinh từ đặc tả, chạy bằng JUnit 5 ở phía máy chủ với cơ sở dữ liệu PostgreSQL 16 trong Docker Compose (lần chạy ngày 12/11/2026) và Vitest ở phía giao diện [15]. Redis và thư điện tử được thay bằng bản giả trong kiểm thử, nên chưa có lần chạy nào với Redis thật [16].

Tổng kết: 54 bài kiểm thử phía máy chủ (11, 12, 5, 19, 4 và 3 ở sáu lớp kiểm thử), không lỗi, không hỏng. Con số 24 bài kiểm thử giao diện do người giao việc báo và chưa đối chiếu với file kết quả Vitest [15].

Bảng 3.2. Bốn mươi mốt ca kịch bản chức năng

| Ca | Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|---|
| T1 | Giao dịch nghiệp vụ bị hủy sau khi gọi gửi thông báo | Không có thông báo nào được lưu | [8] [15] | Đạt | Đạt |
| T2 | Duyệt hồ sơ định danh | Hành khách đúng nhận thông báo kết quả trong ứng dụng | [11] [15] | Đạt | Đạt |
| T3 | Từ chối hồ sơ ưu đãi kèm lý do | Nội dung nêu lý do; có thêm thông báo thư ở trạng thái chờ gửi | [17] [15] | Đạt | Đạt |
| T4 | Trình duyệt kỳ có nhiều tài khoản | Chỉ tài khoản đúng vai trò và loại tổ chức của cấp 1 nhận; người lập kỳ không nhận | [18] [15] | Đạt | Đạt |
| T5 | Cấp 1 rồi cấp 2 duyệt xong | Người lập kỳ không bị hỏi duyệt; nhận thông báo một cấp đã ký và thông báo duyệt đủ | [19] [15] | Đạt | Đạt |
| T6 | Lần quét đầu tiên của vé kỳ hạn mới phát hành | Thông báo kích hoạt vé đúng một lần | [20] [15] | Đạt | Đạt |
| T7 | Quét ra chuyến bus 6 km trả bằng ví; chuyến metro ga 1 đến ga 2 | Có thông báo trừ cước, số tiền bằng cước đã ghi trên chuyến; metro là 8.595đ | [21] [22] [15] | Đạt | Đạt |
| T8 | Chỉ quét lên; vé kỳ hạn đã kích hoạt | Không có thông báo trừ cước | [21] [15] | Đạt | Đạt |
| T9 | Nạp ví thành công | Thông báo trong ứng dụng, không có thư | [23] [15] | Đạt | Đạt |
| T10 | Lựa chọn kênh: chưa có dòng, tắt thư, giờ yên tĩnh | Đúng kênh; thư lùi tới 06:00 | [3] [15] | Đạt | Đạt |
| T11 | Tắt kênh trong ứng dụng; nhân viên đọc lựa chọn kênh | Lỗi 422; lỗi 403 | [3] [15] | Đạt | Đạt |
| T12 | Hộp thư của A; A đọc thông báo của B | Chỉ thấy của A; thông báo của B trả về không tìm thấy | [13] [15] | Đạt | Đạt |
| T13 | Gửi thư lỗi ba lần | Hẹn lại sau 1 phút, sau 5 phút, rồi thất bại | [8] [15] | Đạt | Đạt |
| T14 | Gửi thư được | Trạng thái đã gửi, có giờ gửi, tới thư đăng nhập | [8] [15] | Đạt | Đạt |
| T15 | Dọn thông báo cũ | Chỉ thông báo cũ hơn 90 ngày bị xóa | [24] [15] | Đạt | Đạt |
| T16 | Kênh tín hiệu bị lỗi | Thông báo vẫn trong cơ sở dữ liệu, nghiệp vụ không lỗi | [4] [15] | Đạt | Đạt |
| T17 | Mẫu thiếu biến | Không tạo thông báo, có cảnh báo trong nhật ký, nghiệp vụ thành công | [25] [15] | Đạt | Đạt |
| T18 | Luồng sự kiện khi chưa và đã đăng nhập | 401; 200 | [4] [15] | Đạt | Đạt |
| T19 | Chuông trên thanh đầu trang | Hiện số chưa đọc và mười thông báo mới nhất; đọc thì giảm 1 | [1] [15] | Đạt | Đạt |
| T20 | Trang hộp thư | Lọc chưa đọc, phân trang | [2] [15] | Đạt | Đạt |
| T21 | Trang cài đặt kênh | Hành khách chỉnh được; nhân viên bị chặn | [2] [15] | Đạt | Đạt |
| T22 | Hộp thoại chi tiết | Hiện nội dung đầy đủ, đánh dấu đã đọc | [26] [15] | Đạt | Đạt |
| T23 | Nạp ví ở cửa sổ khác | Chuông tăng không cần tải lại trang | [27] [15] | Đạt | Đạt |
| T24 | Hành khách nộp hồ sơ định danh | Nhân viên có quyền duyệt định danh nhận thông báo hồ sơ được nộp | [28] [15] | Đạt | Đạt |
| T25 | Nộp hồ sơ ưu đãi kèm 2 ảnh | Thông báo nêu "2 tệp minh chứng" | [28] [15] | Đạt | Đạt |
| T26 | Hành khách đã nộp hồ sơ | Nhận thông báo đã nhận hồ sơ, chỉ trong ứng dụng | [29] [15] | Đạt | Đạt |
| T27 | Nhà vận hành từ chối sao kê | Người lập kỳ và nhân viên FMC nhận thông báo kèm lý do | [30] [15] | Đạt | Đạt |
| T28 | Tính và tính lại kỳ | Kế toán từng tổ chức nhận sao kê của chính mình | [31] [15] | Đạt | Đạt |
| T29 | Tự từ chối vì dữ liệu đổi | Thông báo từ chối "tự động bởi hệ thống"; yêu cầu trả lỗi xung đột | [31] [15] | Đạt | Đạt |
| T30 | Xác nhận sao kê và tự xác nhận | Tiến độ n trên m; "đủ điều kiện để trình duyệt" | [32] [15] | Đạt | Đạt |
| T31 | Trình duyệt kỳ | Người duyệt cấp 1, kế toán, nhân viên FMC nhận; không ai nhận hai lần | [33] [15] | Đạt | Đạt |
| T32 | Cấp 2 có hai người, người của cơ quan quản lý ký trước | Một thông báo một cấp đã ký; không hỏi duyệt lần nữa | [34] [15] | Đạt | Đạt |
| T33 | Cấp 1 ký xong, rồi cấp 2 đủ | Người cấp 2 nhận thông báo cần duyệt; đủ hai cấp thì có thông báo duyệt đủ | [19] [15] | Đạt | Đạt |
| T34 | Người duyệt từ chối | Thông báo từ chối; người lập kỳ nhận lời nhắc cần tính lại kỳ | [34] [15] | Đạt | Đạt |
| T35 | Thanh toán đơn 2 vé bằng ví | Thông báo mua vé nêu số đơn, số tiền, số dư; thiếu tiền thì không báo | [35] [15] | Đạt | Đạt |
| T36 | Hủy vé có tiền; hủy vé miễn phí | Nêu số hoàn và số dư; "không có khoản hoàn" | [35] [15] | Đạt | Đạt |
| T37 | Nạp ví qua cổng thanh toán thất bại hoặc quá hạn | Thông báo nạp thất bại, ví không đổi | [35] [15] | Đạt | Đạt |
| T38 | Mọi mã thông báo tạo ở luồng thật | Không thông báo nào bị bỏ vì thiếu biến | [25] [15] | Đạt | Đạt |
| T39 | Nạp ví ở cửa sổ khác | Chuông tăng ngay (luồng sự kiện) hoặc sau tối đa 30 giây (hỏi lại định kỳ) | [4] [15] | Đạt | Đạt |
| T40 | Tắt công tắc thư | Khối giờ yên tĩnh ẩn; khi lưu thì giờ yên tĩnh rỗng | [36] [15] | Đạt | Đạt |
| T41 | Trang thông báo và hộp thoại | Biểu tượng, nhóm theo ngày, thời gian tương đối | [2] [15] | Đạt | Đạt |

Bảng 3.3. Mười lăm ca đơn vị [15]

| Ca | Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|---|
| U1 | Điền số tiền vào mẫu | 8595 thành `8.595đ` | [25] [15] | Đạt | Đạt |
| U2 | Mẫu thiếu biến | Báo lỗi thiếu biến | [25] [15] | Đạt | Đạt |
| U3 | Giờ yên tĩnh 22:00 đến 06:00 | Lúc 23:00 hẹn 06:00 hôm sau; lúc 12:00 gửi ngay | [3] [15] | Đạt (2 bài) | Đạt |
| U4 | Không có giờ yên tĩnh | Gửi ngay | [3] [15] | Đạt | Đạt |
| U5 | Chọn kênh | Mặc định bật; tắt thư thì bỏ thư; kênh trong ứng dụng luôn có | [3] [15] | Đạt | Đạt |
| U6 | Thử lại | 1 phút, 5 phút, rồi thất bại | [8] [15] | Đạt | Đạt |
| U7 | Người duyệt đủ điều kiện | Không phải người lập kỳ, không phải người đã duyệt | [18] [15] | Đạt | Đạt |
| U8 | Mốc xóa | Hôm nay trừ 90 ngày | [24] [15] | Đạt | Đạt |
| U9 | Chuyển thông báo sang dữ liệu trả về | Khớp trường, không lộ mã tin nhà cung cấp và thông điệp lỗi | [13] [15] | Đạt | Đạt |
| U10 | Chuyển lựa chọn kênh sang dữ liệu trả về | Khớp trường | [13] [15] | Đạt | Đạt |
| U11 | Đổi mét sang kilômét | 6400 m thành "6,4" | [25] [15] | Đạt | Đạt |
| U12 | Che số căn cước | `****1234`; không có số thì "không rõ" | [25] [15] | Đạt | Đạt |
| U13 | Đổi giờ sang múi giờ Việt Nam | UTC 07:05 thành `14:05 11/11/2026` | [25] [15] | Đạt | Đạt |
| U14 | Cấp 2 có hai vai trò | Bỏ người đã ký, giữ người còn lại | [34] [15] | Đạt | Đạt |
| U15 | Quyền còn hiệu lực | Chỉ quyền còn hạn, mỗi người một lần | [34] [15] | Đạt | Đạt |

Tổng kết bảng 3.2 và 3.3: 56 ca đạt, 0 ca không đạt, 0 ca chưa chạy. Mười lăm ca đơn vị nằm chung một lớp kiểm thử có 19 bài, vì ca U3 có hai bài và còn có các bài của ca T13 và T14 [15].

Hai ô bằng chứng đã sửa tay. Công cụ ghép ca tìm mã ca trong tên bài kiểm thử, nên hai bài của chức năng khác (có chữ "T1" và "T5" trong tên) bị gắn nhầm vào ca T1 và T5 của chức năng này. Hai ô bằng chứng đó đã được gỡ phần gắn nhầm; chạy lại công cụ với chế độ ghi sẽ gắn nhầm lại cho tới khi hai bài đổi tên (phát hiện F9 của báo cáo rà soát) [37].

## 3.4. Kết quả đối chiếu với đặc tả

Bảng 3.4. Đối chiếu mục tiêu với kiểm thử

| Mục tiêu (mục 1.3) | Ca kiểm thử | Kết quả | Ghi chú |
|---|---|---|---|
| 1. Tạo thông báo trong giao dịch nghiệp vụ | T1, T2 đến T9, T24 đến T38 | Đạt | Điểm gắn ở sáu dịch vụ; quy tắc người nhận hồ sơ nộp chờ xác nhận [37] |
| 2. Hai kênh, thử lại | T3, T13, T14, U6 | Đạt | Phát hiện F6 còn mở: bộ quét giữ khóa dòng suốt lúc gọi SMTP [37] |
| 3. Kênh và giờ yên tĩnh | T10, T11, T21, T40, U3 đến U5 | Đạt | |
| 4. Chọn đúng người nhận | T4, T5, T24, T27, T31 đến T34, U7, U14, U15 | Đạt test | Phát hiện F1 và F5 và các câu hỏi 1, 3, 4, 6 còn mở [37] |
| 5. Hộp thư, chuông, tín hiệu tức thời | T12, T16, T18 đến T23, T39 đến T41 | Đạt | Chạy với Redis giả; phát hiện F2 (chưa có thời hạn chờ Redis) còn mở [16] [37] |
| 6. Xóa thông báo quá 90 ngày | T15, U8 | Đạt | |

Báo cáo rà soát vòng 1 kết luận không khớp. Các phát hiện còn mở nằm trong Bảng 3.5.

Bảng 3.5. Phát hiện của báo cáo rà soát vòng 1

| Mã | Mức | Nội dung | Trạng thái |
|---|---|---|---|
| F1 | Nghiêm trọng, đã xác nhận | Kế toán một nhà vận hành nhận tổng doanh thu và thực chi cả kỳ, kể cả của tổ chức khác, trong thông báo trình duyệt và duyệt đủ | Chưa sửa, chờ câu hỏi 1 |
| F2 | Nghiêm trọng, nghi ngờ | Chưa có thời hạn chờ Redis; Redis chết có thể làm chậm phản hồi nghiệp vụ. Ca T16 dùng Redis giả nên không bắt được | Chưa sửa |
| F3 | Nhẹ, nghi ngờ | Giá trị rỗng trong dữ liệu mẫu hoặc lỗi ghi cơ sở dữ liệu có thể làm hủy giao dịch nghiệp vụ | Chưa sửa |
| F4 | Nhẹ, đã xác nhận | Phần thông báo đọc trực tiếp bảng hành khách và bảng tài khoản, trái quy tắc gọi qua tầng dịch vụ | Chưa sửa |
| F5 | Nhẹ, đã xác nhận | Hai truy vấn ứng viên không lọc trạng thái tài khoản | Chưa sửa, chờ câu hỏi 6 |
| F6 | Nhẹ, nghi ngờ | Bộ quét gửi thư giữ khóa dòng và một kết nối cơ sở dữ liệu suốt lúc gọi máy chủ thư | Chưa sửa |
| F7 | Nhẹ, nghi ngờ | Hai câu mô tả hành vi trong nội dung mẫu không có nguồn | Chưa sửa |
| F8, F9 | Nhẹ, tài liệu | Bảng kết quả kiểm thử đơn vị trống; ô bằng chứng gắn nhầm | Đã sửa ở bước tài liệu |
| F10, F11 | Rất nhẹ | Vị trí của bộ giữ luồng sự kiện; mật khẩu Redis rỗng vẫn khởi động | Chưa sửa |

Nguồn của Bảng 3.5: [37]. Sáu câu hỏi nghiệp vụ quan trọng (kế toán thấy tổng kỳ, người nhận hồ sơ, định nghĩa nhân viên FMC, người cấp 2 còn lại, chuyến cước 0, trạng thái tài khoản người nhận) chưa có đáp án của người dùng [37].

## 3.5. Giới hạn

- Chưa có lần chạy nào với Redis thật, vì kiểm thử dùng bản giả và đặc tả không thêm công cụ kiểm thử bằng container [16].
- Thông báo nạp ví quá hạn chỉ phát khi có người hỏi trạng thái, vì chưa có tác vụ nền quét đơn quá hạn [38].
- Các phát hiện và câu hỏi ở Bảng 3.5 chưa xử lý; việc đổi trạng thái dán chờ chúng [37].

## 3.6. Tham chiếu mã nguồn

Bảng 3.6. Khái niệm và tên trong mã

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Giao diện gọi gửi thông báo của các module | `NotificationPublisher`, `NotificationPublisherImpl` | server/src/main/java/vn/unipass/service, service/impl |
| Giao diện thông báo của kỳ bù trừ | `SettlementNotifier` | server/src/main/java/vn/unipass/service |
| Chọn người nhận | `NotificationRecipientResolverImpl`, `ApproverEligibility` | service/impl, service/calculator |
| Điền mẫu | `NotificationRenderer` | service/calculator |
| Giờ yên tĩnh | `QuietHoursCalculator` (phương thức `scheduleAt`) | service/calculator |
| Chính sách thử lại | `NotificationRetryPolicy` | service/calculator |
| Chọn kênh | `NotificationChannelPolicy` | service/calculator |
| Định dạng ngày giờ, km, số căn cước che | `NotificationFormats` | service/calculator |
| Bộ quét gửi thư và dọn cũ | `NotificationDispatchScheduler`, `NotificationDispatchServiceImpl` | service/impl |
| Gửi thư | `EmailNotificationSender` (dùng `JavaMailSender`) | service/impl |
| Tín hiệu Redis | `RedisNotificationSignal`, `RedisConfig` | service/impl, config |
| Giữ các luồng sự kiện | `NotificationStreamHub`, `NotificationStreamController` (`SseEmitter`) | controller |
| API hộp thư và lựa chọn kênh | `NotificationController`, `NotificationPreferenceController` | controller |
| Chuyển thông báo sang dữ liệu trả về | `NotificationMapper`, `NotificationPreferenceMapper` | mapper |
| Cấu hình | `NotificationProperties`; biến `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `NOTIFICATION_RETENTION_DAYS`, `NOTIFICATION_DISPATCH_INTERVAL`, `NOTIFICATION_MAX_ATTEMPTS`, `NOTIFICATION_RETRY_DELAYS`, `NOTIFICATION_SSE_HEARTBEAT`, `NOTIFICATION_REDIS_CHANNEL`, `NOTIFICATION_TIMEZONE` | config, file môi trường |
| Ba bảng dữ liệu | `tblNotificationTemplate`, `tblNotification`, `tblNotificationPreference`; bản di chuyển `V39__notification.sql` | server/src/main/resources/db/migration |
| Lỗi chọn kênh sai, không tìm thấy, chỉ dành hành khách | `NOTIFICATION_CHANNEL_NOT_CONFIGURABLE`, `NOTIFICATION_NOT_FOUND`, `NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY`, `NOTIFICATION_TEMPLATE_VARIABLE_MISSING` | exception/ErrorCode |
| Chuông, hộp thư, chi tiết, cài đặt | `NotificationBell`, `NotificationInbox`, `NotificationDetailModal`, `NotificationPreferenceForm` | frontend/src/features/notifications/components |
| Nhận luồng sự kiện và hỏi lại 30 giây | `useNotificationStream`, `notificationStore` | frontend/src/features/notifications/hooks, frontend/src/stores |
| Lớp kiểm thử đơn vị | `NotificationUnitTest` | server/src/test |

**Kết đoạn.** Chương 3 gồm cách triển khai giao diện, máy chủ và dữ liệu, bảng bảy lời gọi, 41 ca chức năng và 15 ca đơn vị đều đạt, đối chiếu sáu mục tiêu, các phát hiện còn mở, ba giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về màn hình, mục chuông trên thanh đầu trang. (`.vibe/UNI-81/SPECS.md`)

[2] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về giao diện trang thông báo. (`.vibe/UNI-81/SPECS.md`)

[3] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về lựa chọn kênh, giờ yên tĩnh và trang cài đặt. (`.vibe/UNI-81/SPECS.md`)

[4] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về Redis và luồng sự kiện. (`.vibe/UNI-81/SPECS.md`)

[5] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về ngôn ngữ nội dung. (`.vibe/UNI-81/SPECS.md`)

[6] Quy ước phân tầng của máy chủ UniPass, công thức thuần kiểm thử không cần khung phần mềm. (`CLAUDE.md`)

[7] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về nơi đặt hàng đợi gửi (ghi trong giao dịch nghiệp vụ). (`.vibe/UNI-81/SPECS.md`)

[8] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thử lại khi gửi lỗi. (`.vibe/UNI-81/SPECS.md`)

[9] Quy ước cấu hình của máy chủ UniPass, chỉ đọc từ biến môi trường. (`.claude/skills/unipass-backend/SKILL.md`)

[10] Thiết kế cơ sở dữ liệu miền thông báo, mục 4.4 đến 4.6 và mục 7. (`docs/database/09-dispute-notification-report.md`)

[11] Báo cáo triển khai chức năng thông báo, phần thay đổi dùng chung. (`.vibe/UNI-81/PLAN.md`)

[12] Nhật ký làm việc chức năng thông báo, ghi nhận duyệt giao diện ngày 12/11/2026. (`.vibe/UNI-81/SESSION.md`)

[13] Tài liệu API nhóm Chia và Duyệt, nhãn thông báo. (`docs/api/chia-duyet.md`)

[14] Bản kế hoạch triển khai chức năng thông báo, mục giao diện lập trình. (`.vibe/UNI-81/PLAN.md`)

[15] Bảng ca kiểm thử và kết quả chạy chức năng thông báo, lần chạy ngày 12/11/2026. (`.vibe/UNI-81/TEST.md`)

[16] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về cách kiểm thử Redis bằng bản giả. (`.vibe/UNI-81/SPECS.md`)

[17] Đặc tả chức năng thông báo, câu trả lời về mã nào gửi kênh nào, ngày 11/11/2026. (`.vibe/UNI-81/SPECS.md`)

[18] Thiết kế bù trừ doanh thu, mục 4.12 ràng buộc 1 và 2; đặc tả chức năng thông báo, bảng hành vi về người nhận. (`docs/database/08-revenue-clearing.md`, `.vibe/UNI-81/SPECS.md`)

[19] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về người nhận kết quả duyệt. (`.vibe/UNI-81/SPECS.md`)

[20] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thời điểm gửi thông báo kích hoạt vé. (`.vibe/UNI-81/SPECS.md`)

[21] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thời điểm gửi thông báo trừ cước. (`.vibe/UNI-81/SPECS.md`)

[22] Quy tắc nghiệp vụ đã khóa của dự án, bảng số bắt buộc: metro 2A ga 1 đến ga 2 là 8.595 đồng. (`CLAUDE.md`)

[23] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về biên lai nạp ví và mã nào gửi kênh nào. (`.vibe/UNI-81/SPECS.md`)

[24] Thiết kế kiểm toán hệ thống, bảng tham số thời gian giữ thông báo 90 ngày. (`docs/database/11-system-audit.md`)

[25] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về cách điền mẫu và nội dung chi tiết. (`.vibe/UNI-81/SPECS.md`)

[26] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về xem chi tiết thông báo. (`.vibe/UNI-81/SPECS.md`)

[27] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về việc chuông phải tự cập nhật. (`.vibe/UNI-81/SPECS.md`)

[28] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo hồ sơ được nộp cho nhân viên. (`.vibe/UNI-81/SPECS.md`)

[29] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo thành công cho hành khách đã nộp. (`.vibe/UNI-81/SPECS.md`)

[30] Đặc tả chức năng thông báo và đặc tả bù trừ, câu trả lời ngày 11/11/2026 về nhà vận hành từ chối sao kê. (`.vibe/UNI-81/SPECS.md`, `docs/specs/kien/srs-08-bu-tru.md`)

[31] Đặc tả chức năng thông báo và đặc tả bù trừ, câu trả lời ngày 11/11/2026 về tính, tính lại và tự từ chối kỳ. (`.vibe/UNI-81/SPECS.md`, `docs/specs/kien/srs-08-bu-tru.md`)

[32] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về xác nhận sao kê. (`.vibe/UNI-81/SPECS.md`)

[33] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo trình duyệt kỳ. (`.vibe/UNI-81/SPECS.md`)

[34] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo mọi bước ký, duyệt, từ chối. (`.vibe/UNI-81/SPECS.md`)

[35] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo mua vé, hủy vé, nạp ví thất bại. (`.vibe/UNI-81/SPECS.md`)

[36] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về khối giờ yên tĩnh chỉ hiện khi bật thư. (`.vibe/UNI-81/SPECS.md`)

[37] Báo cáo rà soát vòng 1 chức năng thông báo, kết luận không khớp. (`.vibe/UNI-81/REVIEW.md`)

[38] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo nạp ví quá hạn. (`.vibe/UNI-81/SPECS.md`)
