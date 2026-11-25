Hệ thống UniPass gồm ba khối. Khối thứ nhất là cơ sở dữ liệu và bộ đệm. Khối thứ hai là máy chủ Java, nơi duy nhất tính tiền. Khối thứ ba là giao diện cho người dùng, gồm trang web và ứng dụng di động. Cơ sở dữ liệu, bộ đệm và máy chủ chạy bằng Docker Compose, còn trang web và ứng dụng di động chạy riêng bằng Node.js. Ngoài ra hệ thống gọi một số dịch vụ bên ngoài. Bảng dưới đây liệt kê từng công nghệ, nó là gì và nó làm việc gì trong UniPass.

Bảng 1.2. Các công nghệ sử dụng

| Lớp | Công nghệ | Là gì | Vai trò trong UniPass | Tài liệu |
|---|---|---|---|---|
| Dữ liệu | PostgreSQL 16 | Hệ quản trị cơ sở dữ liệu quan hệ mã nguồn mở | Lưu toàn bộ dữ liệu. Số tiền lưu là số nguyên đồng, cự ly lưu là mét | [19] |
| Dữ liệu | Flyway | Công cụ quản lý các lần thay đổi cấu trúc cơ sở dữ liệu | Mỗi lần đổi bảng là một tệp đánh số, tự chạy khi máy chủ khởi động. Ứng dụng kết nối bằng tài khoản không sở hữu bảng, nên không thể sửa sổ cái | [22] |
| Dữ liệu | Redis 8 | Kho dữ liệu nằm trong bộ nhớ | Chỉ truyền tín hiệu "người dùng X có thông báo mới" tới màn hình. Nội dung thông báo lưu ở PostgreSQL | [23] |
| Máy chủ | Java 21 và Spring Boot 3.4 | Ngôn ngữ lập trình và khung dựng ứng dụng Java | Một chương trình duy nhất chứa cả ba module. Các module gọi nhau trực tiếp trong chương trình, không gọi qua mạng | [20] |
| Máy chủ | Spring Data JPA và Hibernate | Thư viện nối các bảng cơ sở dữ liệu với đối tượng trong mã | Đọc và ghi dữ liệu. Hibernate chỉ kiểm tra cấu trúc bảng có khớp mã hay không, không tự tạo bảng | |
| Máy chủ | Spring Security và Spring Session | Thư viện đăng nhập, phân quyền và lưu phiên làm việc | Đăng nhập bằng email và mật khẩu, lưu phiên trong cơ sở dữ liệu, kiểm quyền theo vai trò ở mỗi yêu cầu | [21] |
| Máy chủ | Spring WebSocket | Kênh hai chiều giữa máy chủ và trình duyệt | Báo ngay cho màn hình nạp ví khi ZaloPay xác nhận đã thu tiền | |
| Máy chủ | Spring Mail | Thư viện gửi thư điện tử | Gửi mã OTP và hóa đơn | |
| Máy chủ | Lombok và MapStruct | Hai thư viện giảm mã viết lặp | Lombok sinh phần mã lặp. MapStruct chuyển dữ liệu giữa đối tượng bảng và đối tượng trả về cho người dùng | [26][25] |
| Máy chủ | springdoc | Thư viện sinh tài liệu API | Tạo tệp mô tả API và trang Swagger UI từ chú thích trong mã | [24] |
| Giao diện | Next.js 16, React 19 và TypeScript 5 | Khung dựng trang web, thư viện giao diện và ngôn ngữ có kiểm tra kiểu | Trang web cho hành khách trên màn hình hẹp và cổng soát vé trên màn hình rộng. Chỉ hiện số liệu máy chủ trả về, không tự tính giá | [27][28] |
| Giao diện | Ant Design 6 và Tailwind CSS 4 | Bộ thành phần giao diện dựng sẵn và bộ lớp tiện ích dàn trang | Ant Design cho bảng, biểu mẫu, hộp thoại. Tailwind cho bố cục và khoảng cách | [29][30] |
| Giao diện | Zustand 5 | Thư viện giữ trạng thái dùng chung của trang | Giữ thông tin như người đang đăng nhập và ngôn ngữ | [31] |
| Giao diện | Leaflet 1.9 và bản đồ OpenStreetMap | Thư viện bản đồ và dữ liệu bản đồ mở | Vẽ tuyến, điểm dừng và chọn điểm đi, điểm đến trên bản đồ | [32] |
| Giao diện | Recharts, qrcode.react, jsQR, pdfmake | Bốn thư viện nhỏ | Vẽ biểu đồ chi tiêu, vẽ mã QR của thẻ ảo, quét mã QR bằng camera ở trang cổng, xuất hóa đơn PDF | |
| Giao diện | Expo SDK 58 và React Native 0.88 | Bộ công cụ dựng ứng dụng điện thoại bằng JavaScript | Ứng dụng di động cho hành khách, giống trang web hành khách và dùng chung một phần mã với trang web | [33] |
| Dịch vụ ngoài | ZaloPay (môi trường thử) | Cổng thanh toán | Hành khách quét mã QR để nạp ví, ZaloPay báo kết quả về máy chủ | [43] |
| Dịch vụ ngoài | Cloudinary hoặc Supabase Storage | Dịch vụ lưu ảnh và tệp trên mạng | Lưu tệp minh chứng. Chọn một trong hai bằng một thiết lập của hệ thống | [44][45] |
| Dịch vụ ngoài | Gemini API | Dịch vụ AI của Google đọc được ảnh | Đọc ảnh căn cước công dân để điền sẵn thông tin khi hành khách xin xác minh | [46] |
| Dịch vụ ngoài | Photon | Dịch vụ tìm địa chỉ trên dữ liệu OpenStreetMap | Đổi địa chỉ hành khách gõ thành tọa độ cho chức năng tìm đường. Trang web gọi qua máy chủ của mình nên không lộ địa chỉ IP của hành khách | [47] |
| Chạy hệ thống | Docker Compose | Công cụ chạy nhiều chương trình cùng nhau | Dựng sáu dịch vụ: cơ sở dữ liệu, máy chủ, hộp thư thử, bộ đệm, trang xem nhật ký và bộ thu nhật ký của các container | [36] |

Nhóm chọn công nghệ theo bốn nguyên tắc sau.

Thứ nhất, chỉ một máy chủ giữ công thức. Công thức giá vé, tạm giữ và hoàn cước, và chia doanh thu chỉ nằm trong máy chủ Java. Nếu viết thêm một bản công thức ở nơi khác thì hai bản có thể ra số khác nhau. Trang web và ứng dụng di động không tính tiền.

Thứ hai, mọi số tiền là số nguyên đồng và mọi cự ly là mét. Giá vé và phần chia doanh thu phải cộng lại đúng từng đồng, mà số thực làm lệch phép chia. Vì vậy hệ thống từ chối số thực thay vì làm tròn hộ.

Thứ ba, cấu trúc cơ sở dữ liệu chỉ đổi qua Flyway. Mỗi thay đổi là một tệp có số thứ tự, nên cả nhóm và cơ sở dữ liệu luôn cùng một phiên bản. Hibernate chỉ kiểm tra, không tự sửa bảng.

Thứ tư, thông báo có hai phần tách bạch: PostgreSQL lưu nội dung, Redis chỉ chuyển tín hiệu tới màn hình. Mất Redis thì không mất thông báo.
