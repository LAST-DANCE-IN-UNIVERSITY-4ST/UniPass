# 4.4. Những bài học rút ra sau khi làm dự án

Mỗi bài học dưới đây gắn với một khó khăn ở mục 4.3 hoặc với một quy tắc nhóm đã áp dụng trong dự án.

1. **Văn bản mâu thuẫn thì hỏi, không tự chọn.** Khó khăn số 2 và số 3 cho thấy cùng một quy định có thể được hiểu theo hai cách, hoặc đổi giữa chừng. Nhóm áp dụng quy tắc mọi câu mô tả hành vi của hệ thống phải có nguồn, và hai tài liệu khác nhau là một câu hỏi cho người vận hành. Câu trả lời được ghi lại để cả nhóm tra cứu.

2. **Đối chiếu với quy trình đang chạy thật càng sớm càng tốt.** Khó khăn số 1 được phát hiện từ đối chiếu ngày 07/10/2026, khi chưa viết mã, nên chỉ phải sửa tài liệu. Khó khăn số 6 chỉ lộ ra khi chạy thử với người dùng ngày 13/11/2026, nên phải bổ sung giữa lúc đang hoàn thiện. Nếu có người dùng thử sớm hơn, phần sửa sẽ nhẹ hơn.

3. **Mỗi công thức tính tiền chỉ ở một nơi.** Công thức cước nằm trong một phần của máy chủ, giao diện web và ứng dụng di động chỉ hiển thị số nhận được. Nhờ vậy các giá trị bắt buộc như 8.595 đồng và 216.585 cộng 83.415 đồng không thể lệch giữa các màn hình.

4. **Kết quả "Đạt" chỉ có nghĩa khi ca kiểm thử kiểm đúng hành vi cần kiểm.** Khó khăn số 5 cho thấy một ca ghi "Đạt" nhưng chỉ kiểm một công thức thì chưa chứng minh được luồng quẹt thẻ. Từ đó nhóm yêu cầu giá trị mong đợi lấy từ tài liệu đặc tả, không sửa cho khớp với mã, và không ghi "khớp đặc tả" khi chưa có kết quả chạy.

5. **Thay đổi lược đồ dữ liệu phải qua người chủ bảng và để lại nhật ký.** Khó khăn số 3, 7 và 8 đều là thay đổi lược đồ. Quy tắc không tự xóa, đổi tên hay chuyển bảng, cột giúp mọi lần thay đổi đều có người quyết định, có lý do và có lựa chọn đã bỏ, nên người khác đọc lại vẫn hiểu.

6. **Chia việc theo luồng dữ liệu và ghi lại mọi lần đổi chia.** Phân công theo ba khâu của dòng tiền (thu, đo, chia và duyệt) giúp mỗi người có một khâu rõ ràng. Khó khăn số 4 cho thấy khi ranh giới đổi, phải ghi ngày, người quyết định và phạm vi, nếu không việc làm hộ dễ thành việc làm chồng.

7. **Kiểm tra ràng buộc dữ liệu cùng với kiểu dữ liệu.** Lỗi ở khó khăn số 7 tồn tại từ lúc tạo bảng vì không ai thử ghi giá trị mà ràng buộc cho phép. Với mỗi cột có danh sách giá trị cho phép, nên có một ca kiểm thử ghi thử từng giá trị.
