# 4.3. Những khó khăn gặp phải và cách giải quyết

Các khó khăn dưới đây đều là sự việc có ngày và có ghi lại trong kho mã hoặc trong tài liệu thiết kế. Khó khăn chung chung như thiếu thời gian hay khó phối hợp không được đưa vào, vì không gắn với sự việc nào kiểm tra được.

Bảng 4.3. Khó khăn và cách giải quyết

| STT | Khó khăn | Cách giải quyết |
|---|---|---|
| 1 | Thiết kế ban đầu không khớp quy trình bán vé và thu cước đang chạy của thành phố từ 01/07/2026: cước buýt điện tử trừ một lần khi xuống xe, một ví có nhiều thẻ cùng dùng, chưa có hồ sơ đăng ký thẻ cứng (đối chiếu ngày 07/10/2026) | Sửa thiết kế trước khi viết mã: giữ cước đến cuối tuyến khi lên xe và hoàn phần thừa khi xuống, mỗi tài khoản chỉ một thẻ đang dùng, thêm bảng hồ sơ thẻ cứng. Ghi lại trong tài liệu đánh giá phạm vi |
| 2 | Hai văn bản nói về miễn cước Vành đai 1 theo hai cách. Nghị quyết 68/2026/NQ-HĐND [5] nói "hành trình di chuyển trong phạm vi Vành đai 1", trong khi cách hiểu ban đầu của nhóm chỉ xét điểm lên | Nhóm không tự chọn mà đặt thành câu hỏi. Ngày 16/11/2026 người vận hành chốt: chỉ miễn khi cả điểm lên và điểm xuống nằm trong Vành đai 1, gồm chín phường theo Nghị quyết 57/2025/NQ-HĐND [6]. Tài liệu và mã được sửa theo |
| 3 | Quy trình duyệt bù trừ đổi ngay trong lúc làm. Ban đầu hai bước duyệt viết cứng trong mã, ngày 30/10/2026 yêu cầu đổi thành cấu hình đọc từ bảng, có thêm điều kiện cấp thứ ba khi kỳ có trợ giá. Ngày 04/11/2026 tên cơ quan duyệt cấp hai đổi từ Sở Xây dựng thành Sở Giao thông Vận tải | Thêm bảng cấu hình duyệt, thêm điều kiện áp dụng, thêm trạng thái "đã duyệt cấp một". Đổi tên cơ quan ở tài liệu và dữ liệu mẫu. Mọi thay đổi ghi vào nhật ký thay đổi thiết kế, kèm lựa chọn đã bỏ |
| 4 | Phân công đổi nhiều lần (11/10, 26/10, 16/11/2026), và có việc thành viên này làm hộ phần của thành viên khác để kịp tiến độ, gây nguy cơ sửa chồng lên nhau | Mỗi lần đổi đều ghi ngày, người quyết định và lý do trong tài liệu phân công. Việc làm hộ chỉ được làm trong phạm vi nêu rõ, không đổi chủ của bảng dữ liệu |
| 5 | Rà soát chức năng quẹt thẻ và chuyến đi phát hiện nhiều điểm mức nghiêm trọng vừa: có ca kiểm thử ghi "Đạt" nhưng chỉ kiểm một công thức chứ không kiểm cả luồng, chưa có xử lý chuyến quên quẹt xuống, và có nguy cơ hai đầu đọc cùng giữ cước một thẻ cùng lúc | Ghi từng phát hiện vào hồ sơ rà soát. Thêm khóa dòng thẻ khi quẹt lên và chỉ mục bảo đảm mỗi thẻ chỉ có một chuyến đang mở (03/11/2026). Chuyến quên xuống được đóng khi khách quẹt lên chuyến mới. Tác vụ đóng theo thời gian được ghi rõ là chưa làm |
| 6 | Chạy thử với người dùng ngày 13/11/2026 cho thấy thiếu cách xử lý metro trả bằng ví: không giữ cước được vì chưa biết ga xuống | Người vận hành chốt: khi vào ga chỉ kiểm tra ví đang hoạt động và số dư tối thiểu bằng giá mở cửa 8.000 đồng, mở một chuyến đang đi và không giữ cước. Khi ra ga mới trừ một lần đúng theo cặp ga. Bổ sung vào tài liệu về ví và về chuyến đi |
| 7 | Khi làm chức năng hủy vé (05/11/2026), nhóm phát hiện cột loại dòng tiền trong bảng thanh toán quá ngắn để ghi giá trị "OUT" mà ràng buộc dữ liệu cho phép, nên chưa từng ghi được | Đổi kiểu cột thành chuỗi dài hơn bằng một bản di chuyển dữ liệu mới và ghi vào nhật ký thay đổi thiết kế |
| 8 | Giờ xuất bến buýt và giờ tàu metro cần hiển thị cho hành khách nhưng thiết kế dữ liệu chưa có chỗ chứa, và không được làm ảnh hưởng đến cự ly tính cước | Thêm các bảng riêng cho giờ xuất bến, giờ tàu và điểm dừng hiển thị trên bản đồ (11/11/2026), không nối với bảng tuyến và điểm dừng dùng tính cước. Ghi lý do vào nhật ký thiết kế |

> **Ghi chú chèn hình — Hình 4.3 (tùy chọn).** Dòng thời gian các sự việc trong Bảng 4.3 theo ngày (07/10, 26/10, 30/10, 03/11, 04/11, 05/11, 11/11, 13/11, 16/11). Nếu người vận hành thấy Bảng 4.3 đã đủ rõ thì bỏ hình này và không dùng số 4.3 cho hình khác.

Hình 4.3. Dòng thời gian các khó khăn trong quá trình thực hiện
