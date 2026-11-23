Gợi ý hành trình chạy trên ba lớp. Giao diện web Next.js chỉ hiển thị kết quả mà máy chủ trả về và không tính cước. Máy chủ Spring Boot giữ dữ liệu, giữ mọi phép tính tiền, chạy thuật toán tìm đường, rồi gọi dịch vụ AI qua giao thức HTTP. Dịch vụ AI viết bằng Python 3.12 với FastAPI [35], chạy trong một container riêng tên ai ở cổng 8000. Dịch vụ này chỉ xếp hạng. Trong cấu hình Docker Compose, container ai không có biến kết nối cơ sở dữ liệu nào, nên dịch vụ không đọc và không ghi được bảng nào. Các lớp, cơ sở dữ liệu và luồng dữ liệu giữa chúng được vẽ ở hình dưới đây.

Hình 2.1. Kiến trúc tổng thể của gợi ý hành trình

Hành khách chọn điểm đi, điểm đến và mức ưu tiên trên giao diện web. Giao diện gửi yêu cầu tới máy chủ. Trong máy chủ, các thành phần chạy nối tiếp theo thứ tự đánh số trên hình: tìm trạm gần, tìm đường bằng RAPTOR, tính cước, rồi lọc Pareto và sắp theo hàm điểm quy tắc để giữ 5 ứng viên. Các thành phần này chỉ đọc mạng lưới tuyến, điểm dừng và bảng giá từ cơ sở dữ liệu PostgreSQL. Bộ gọi xếp hạng gửi đặc trưng của 5 ứng viên cùng hồ sơ hành khách sang dịch vụ AI, nhận lại thứ tự, xác suất chọn và phần đóng góp của từng yếu tố. Khi phải dùng dự phòng, bộ gọi ghi một cảnh báo vào nhật ký hệ thống. Dịch vụ AI nạp tệp mô hình khi khởi động. Tệp này do script huấn luyện ngoại tuyến ghi ra, gồm mã mô hình, phiên bản và năm hệ số β. Hình vẽ theo ký hiệu biểu đồ thành phần UML: mỗi lớp là một gói (package), và mỗi mũi tên nét đứt là một quan hệ phụ thuộc, trong đó thành phần ở gốc mũi tên dùng thành phần ở đầu mũi tên. Vai trò của từng thành phần được nêu trong bảng dưới đây.

Bảng 2.2. Các thành phần của gợi ý hành trình theo lớp

| Thành phần | Chạy ở | Việc làm | Không làm |
|---|---|---|---|
| Tìm và tính hành trình | Máy chủ Spring Boot | Tìm trạm gần, chạy RAPTOR, tính cước từng chặng, lọc Pareto, sắp theo quy tắc, giữ 5 ứng viên | Không dùng mô hình học máy |
| Xếp hạng hành trình | Dịch vụ AI, lời gọi xếp hạng (POST /journeys/rank) | Nhận đặc trưng của các ứng viên và hồ sơ hành khách, trả thứ tự, độ hữu dụng, xác suất chọn và phần đóng góp của từng yếu tố | Không tính cước, không trả số tiền |
| Hiển thị và giải thích | Giao diện web | Hiện tối đa 3 hành trình, nhãn cho biết ai xếp hạng, câu giải thích sinh từ mẫu câu | Không tính cước, không gọi mô hình ngôn ngữ lớn |

Bên trong dịch vụ AI, mã nguồn chia làm ba tầng. Tầng miền (domain) chứa các hàm tính thuần: hàm tính độ hữu dụng, hàm softmax và hàm xếp hạng. Tầng này không phụ thuộc FastAPI, nên kiểm thử được mà không cần chạy máy chủ web. Tầng ứng dụng (application) gọi các hàm miền cho ca sử dụng xếp hạng, và chứa phần mô phỏng hành khách dùng để huấn luyện ngoại tuyến. Tầng giao tiếp (app) khai báo lời gọi HTTP xếp hạng, kiểm tra dữ liệu đầu vào và nạp mô hình. Mô hình là một tệp JSON chứa mã mô hình, phiên bản và năm hệ số β, được nạp một lần cho mỗi tiến trình rồi giữ trong bộ nhớ. Thiếu tệp mô hình thì lời gọi trả mã 503, và máy chủ Spring Boot chuyển sang phương án dự phòng.

Gợi ý hành trình chạy theo bảy bước.

1. Máy chủ nhận điểm đi và điểm đến dưới dạng tọa độ hoặc mã trạm.
2. Máy chủ tìm các trạm gần mỗi đầu và tính đoạn đi bộ tới trạm.
3. Thuật toán RAPTOR tìm các cách đi giữa hai tập trạm, với tối đa 2 lần chuyển.
4. Máy chủ tính cước từng chặng xe bằng công thức cước duy nhất, áp dụng miễn cước Vành đai 1 và vé thời gian, rồi cộng thành cước của hành trình.
5. Máy chủ lọc Pareto, sắp các hành trình còn lại theo hàm điểm quy tắc và giữ 5 ứng viên đầu.
6. Ở chế độ dùng mô hình, máy chủ gửi đặc trưng của 5 ứng viên và hồ sơ hành khách tới lời gọi xếp hạng. Máy chủ chỉ nhận kết quả khi thứ tự trả về nêu đủ và đúng từng ứng viên đã gửi. Khi dịch vụ lỗi, quá thời gian, trả mã 503, trả thân rỗng hoặc thiếu ứng viên, máy chủ giữ thứ tự của hàm điểm quy tắc, ghi cảnh báo vào nhật ký hệ thống và vẫn trả kết quả bình thường cho hành khách.
7. Máy chủ lấy 3 hành trình đầu, sinh hướng dẫn từng bước và trả kết quả. Kết quả có thêm mã của bộ xếp hạng: mã mô hình và phiên bản khi mô hình xếp hạng, hoặc một mã riêng khi quy tắc xếp hạng.

Một biến cấu hình chọn giữa hai chế độ: dùng mô hình (có dự phòng) hoặc chỉ dùng quy tắc. Ở bước 7, giao diện web hiện nhãn "AI xếp hạng" hoặc "Xếp hạng theo quy tắc" tùy theo bộ đã xếp. Khi mô hình xếp hạng, giao diện so phần đóng góp của hành trình đứng đầu với hành trình thứ hai, chọn yếu tố có chênh lệch lớn nhất và hiện câu dạng "Xếp đầu vì …". Câu này sinh từ mẫu câu tiếng Việt và tiếng Anh, không dùng mô hình ngôn ngữ lớn. Thứ tự xếp hạng không làm đổi cước, tổng cước hay số hành trình trả về. Mô hình chỉ đổi thứ tự, hành trình được đánh dấu "Gợi ý cho bạn" và câu giải thích.

Mô hình xếp hạng hành trình chưa có dòng trong bảng đăng ký mô hình của cơ sở dữ liệu. Nhóm quyết định không đổi lược đồ cơ sở dữ liệu trước hạn nộp, nên mã và phiên bản của mô hình được ghi trong tệp mô hình, trả kèm mỗi kết quả và ghi vào nhật ký.
