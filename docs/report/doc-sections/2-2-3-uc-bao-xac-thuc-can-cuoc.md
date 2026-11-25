**● Use case: Xác thực căn cước**

Biểu đồ chi tiết của use case Xác thực căn cước có hai tác nhân: hành khách nộp ảnh căn cước và nhân viên đối soát duyệt. Hành khách chỉ cần xác thực một lần, sau đó mới có mã QR đi xe bằng ví và mới nộp được hồ sơ miễn giảm. Hai use case con là Nộp ảnh căn cước và Duyệt hồ sơ căn cước. Use case Đọc thông tin căn cước tự động mở rộng use case chính khi hành khách đã chọn đủ ảnh hai mặt, và hệ thống điền sẵn thông tin. Hồ sơ mà hệ thống đã đối chiếu khớp được duyệt tự động, nên nhân viên chỉ thấy những hồ sơ chưa đối chiếu được.

Hình 2.35. Biểu đồ use case chi tiết Xác thực căn cước

Bảng 2.49. Kịch bản use case Nộp ảnh căn cước

| Tên use case | Nộp ảnh căn cước |
|---|---|
| Mô tả | Hành khách chụp hai mặt căn cước công dân. Hệ thống tự đọc thông tin, để hành khách soát lại rồi gửi xác thực. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | - Hành khách đã đăng nhập.<br>- Hành khách chưa có hồ sơ căn cước đã xác thực. |
| Hậu điều kiện | Hồ sơ căn cước được xác thực ngay, hoặc ở trạng thái chờ nhân viên duyệt. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Xác thực căn cước”.<br>2. Hệ thống hiện màn “Xác thực căn cước một lần, đi xe bằng ví” với thanh bốn bước “Chụp 2 mặt căn cước”, “Đọc thông tin”, “Kiểm tra và xác nhận”, “Nhận mã QR”, hai ô ảnh “Ảnh CCCD mặt trước” và “Ảnh CCCD mặt sau” (“Bấm để chọn ảnh hoặc kéo thả vào đây”, JPEG hoặc PNG, tối đa 5 MB) và ba lời khuyên: đủ sáng không bị lóa, thấy rõ bốn góc thẻ, căn cước còn hạn.<br>3. A chọn ảnh mặt trước vào ô “Ảnh CCCD mặt trước” và ảnh mặt sau vào ô “Ảnh CCCD mặt sau”.<br>4. Hệ thống đọc ảnh, hiện “Đang đọc thông tin trên CCCD…” rồi “Đã đọc CCCD — kiểm tra và sửa nếu cần rồi gửi xác thực.”. Khối “Thông tin trên căn cước” được điền sẵn số CCCD, họ và tên, ngày sinh, giới tính, quốc tịch, ngày cấp, ngày hết hạn, quê quán, thường trú và đặc điểm nhận dạng.<br>5. A soát lại thông tin, sửa chỗ hệ thống đọc chưa đúng rồi bấm “Gửi xác thực”.<br>6. Hệ thống đối chiếu thông tin với ảnh. Nếu khớp, hệ thống báo “Căn cước đã được xác thực.” và hiện “Đã xác thực căn cước, mã QR đi xe đã sẵn sàng” cùng nút “Mở mã QR”.<br>7. A bấm “Mở mã QR”.<br>8. Hệ thống mở màn mã QR đi xe của A (use case Xem mã QR thẻ ảo). |
| Luồng ngoại lệ | 3.1. A chỉ chọn một mặt rồi bấm gửi.<br>3.2. Màn hình hiện “Cần chọn đủ ảnh mặt trước và mặt sau CCCD (JPEG/PNG).”.<br>3.3. A chọn ảnh khác loại căn cước hoặc đổi chỗ hai mặt.<br>3.4. Hệ thống từ chối ảnh.<br>4.1. Việc đọc ảnh bị gián đoạn vì mạng chậm.<br>4.2. Màn hình hiện “Đọc CCCD bị gián đoạn (mạng / Gemini chậm). Giữ nguyên ảnh và thử lại sau vài giây.” và giữ nguyên ảnh.<br>5.1. A để trống số CCCD.<br>5.2. Ô nhập báo “Nhập số CCCD” và hệ thống không gửi.<br>6.1. Thông tin không khớp ảnh, ảnh khó đọc hoặc căn cước hết hạn.<br>6.2. Hệ thống báo “Đã nộp ảnh. Chờ nhân viên duyệt.” và màn hiện “Đang chờ duyệt” kèm bốn số cuối căn cước. Nhân viên đối soát duyệt ở use case Duyệt hồ sơ căn cước.<br>6.3. Hồ sơ bị nhân viên từ chối.<br>6.4. Màn hình hiện “Hồ sơ bị từ chối — nộp lại” kèm lý do, và A nộp lại từ bước 3. |

Bảng 2.50. Kịch bản use case Duyệt hồ sơ căn cước

| Tên use case | Duyệt hồ sơ căn cước |
|---|---|
| Mô tả | Nhân viên đối soát xem ảnh và thông tin của hồ sơ căn cước mà hệ thống chưa đối chiếu được, rồi duyệt hoặc từ chối kèm lý do. |
| Tác nhân | Nhân viên đối soát. |
| Tiền điều kiện | - Nhân viên đã đăng nhập và có quyền duyệt danh tính.<br>- Có hồ sơ căn cước đang chờ duyệt. |
| Hậu điều kiện | Hồ sơ được duyệt hoặc bị từ chối. Hành khách nhận kết quả. |
| Luồng sự kiện chính | 1. Nhân viên đối soát B mở menu “Duyệt danh tính”.<br>2. Hệ thống hiện thẻ chỉ số “Chờ duyệt”, “Đã duyệt”, “Đã từ chối”, “Tổng hồ sơ”, các thẻ lọc cùng tên, ô “Tìm theo tên hoặc số giấy tờ” và “Danh sách hồ sơ” bên trái. Dòng ghi chú cho biết hồ sơ đã đối chiếu khớp được duyệt tự động, chỉ hồ sơ chưa đối chiếu được mới chờ nhân viên.<br>3. B chọn một hồ sơ trong danh sách.<br>4. Hệ thống hiện “Chi tiết hồ sơ”: ảnh CCCD mặt trước và mặt sau, họ và tên, số CCCD, loại giấy tờ, mức xác thực, thời điểm nộp, phương thức và mã hồ sơ, cùng hai nút “Duyệt hồ sơ” và “Từ chối”.<br>5. B đối chiếu ảnh với thông tin rồi bấm “Duyệt hồ sơ”.<br>6. Hệ thống đánh dấu hồ sơ đã xác thực, báo “Đã duyệt hồ sơ của” kèm tên hành khách, chuyển hồ sơ sang thẻ “Đã duyệt” và gửi cho hành khách thông báo đã được xác thực. |
| Luồng ngoại lệ | 1.1. Có hồ sơ mới trong lúc B đang xem.<br>1.2. Màn hình hiện “Có hồ sơ mới. Danh sách đã được cập nhật.”.<br>2.1. Không có hồ sơ nào.<br>2.2. Màn hình hiện “Không có hồ sơ nào”.<br>5.1. B bấm “Từ chối”.<br>5.2. Hệ thống mở hộp “Từ chối hồ sơ” với ô “Lý do từ chối”. Nếu B để trống, ô báo “Nhập lý do từ chối.”. Lý do này được gửi tới hành khách để họ nộp lại. Hệ thống báo “Đã từ chối hồ sơ của” kèm tên hành khách.<br>6.1. Hệ thống không xử lý được hồ sơ.<br>6.2. Màn hình hiện “Chưa xử lý được hồ sơ. Vui lòng thử lại.”. |
