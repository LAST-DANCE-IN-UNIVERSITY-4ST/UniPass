Bảng 5.2 nêu sáu khó khăn có ngày và có ghi lại trong tài liệu thiết kế của dự án. Khó khăn chung như thiếu thời gian hay khó phối hợp không được đưa vào vì không gắn với sự việc kiểm tra được.

Bảng 5.2. Khó khăn và cách giải quyết

| STT | Khó khăn | Cách giải quyết |
|---|---|---|
| 1 | Thiết kế ban đầu không khớp quy trình bán vé đang chạy của thành phố: cước buýt điện tử trừ một lần khi xuống xe, một ví có nhiều thẻ cùng dùng, chưa có hồ sơ thẻ cứng (đối chiếu ngày 07/10/2026) | Sửa thiết kế trước khi viết mã: giữ cước đến cuối tuyến khi lên xe và hoàn phần thừa khi xuống, mỗi tài khoản một thẻ đang dùng, thêm hồ sơ thẻ cứng |
| 2 | Hai cách hiểu về miễn cước Vành đai 1: văn bản nói "hành trình trong phạm vi Vành đai 1" [4], còn nhóm ban đầu chỉ xét điểm lên | Không tự chọn mà đặt thành câu hỏi. Ngày 16/11/2026 nhóm chốt: miễn khi cả điểm lên và điểm xuống nằm trong chín phường Vành đai 1 [3]. Tài liệu và mã sửa theo |
| 3 | Quy trình duyệt bù trừ đổi giữa chừng: ngày 30/10/2026 hai bước duyệt viết cứng chuyển thành cấu hình, ngày 04/11/2026 cơ quan duyệt cấp hai đổi tên thành Sở Giao thông Vận tải | Thêm bảng cấu hình duyệt và trạng thái "đã duyệt cấp một", đổi tên cơ quan ở tài liệu và dữ liệu mẫu. Mọi thay đổi ghi vào nhật ký thiết kế |
| 4 | Rà soát chức năng quẹt thẻ cho thấy có ca kiểm thử ghi "Đạt" nhưng chỉ kiểm một công thức, và chưa có ràng buộc mỗi thẻ chỉ một chuyến đang mở | Ghi từng phát hiện vào hồ sơ rà soát và thêm ràng buộc mỗi thẻ chỉ một chuyến đang mở (03/11/2026) |
| 5 | Metro trả bằng ví không giữ cước được vì lúc vào ga chưa biết ga xuống (chạy thử ngày 13/11/2026) | Chốt: vào ga chỉ kiểm tra ví đang hoạt động và số dư tối thiểu 8.000 đồng, mở chuyến đang đi, ra ga mới trừ một lần theo đúng cặp ga |
| 6 | Cột loại dòng tiền trong bảng thanh toán quá ngắn để ghi giá trị "OUT" mà ràng buộc cho phép, nên chưa từng ghi được (phát hiện khi làm hủy vé, 05/11/2026) | Đổi kiểu cột bằng một bản di chuyển dữ liệu mới và ghi vào nhật ký thiết kế |
