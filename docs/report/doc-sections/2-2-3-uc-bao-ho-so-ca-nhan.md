**● Use case: Quản lý hồ sơ cá nhân**

Biểu đồ chi tiết của use case Quản lý hồ sơ cá nhân có hành khách là tác nhân duy nhất. Hành khách chỉ xem và sửa được hồ sơ của chính mình. Năm use case con là Cập nhật thông tin liên hệ, Lưu ngày sinh, Xóa số điện thoại, Xem hồ sơ miễn giảm của tôi và Xem lịch sử xác minh. Họ tên, ngày sinh và số căn cước lấy từ căn cước nên không sửa ở màn này. Ngày sinh chỉ lưu được một lần. Hai use case Lưu ngày sinh và Xóa số điện thoại là các nút trên cùng màn hình nên được nêu trong kịch bản của use case Cập nhật thông tin liên hệ, còn Xem lịch sử xác minh chỉ cho xem lại các hồ sơ đã nộp nên không có bảng riêng.

Hình 2.34. Biểu đồ use case chi tiết Quản lý hồ sơ cá nhân

Bảng 2.47. Kịch bản use case Cập nhật thông tin liên hệ

| Tên use case | Cập nhật thông tin liên hệ |
|---|---|
| Mô tả | Hành khách thêm hoặc đổi số điện thoại, giới tính và ngôn ngữ của mình. Số điện thoại được lưu ở mức đã quy định: mã hóa khi lưu và che bớt khi hiển thị. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập và đã xác thực căn cước. |
| Hậu điều kiện | Thông tin liên hệ mới được lưu vào hồ sơ. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Hồ sơ cá nhân”.<br>2. Hệ thống hiện màn hồ sơ gồm khối “Thông tin theo căn cước” (họ và tên, ngày sinh, số căn cước, trạng thái), khối “Thông tin liên hệ” (số điện thoại, giới tính, ngôn ngữ), khối “Hồ sơ miễn giảm” và mục “Lịch sử”. Dòng “Họ tên, ngày sinh và số căn cước lấy từ căn cước, không sửa ở đây.” nhắc những mục không sửa được.<br>3. A gõ số điện thoại mới vào ô “Số điện thoại”, chọn “Nữ” trong ô “Giới tính” rồi bấm “Lưu”.<br>4. Hệ thống kiểm tra số điện thoại gồm 9 đến 11 chữ số, lưu thông tin mới và báo “Đã lưu thông tin.”. Ô số điện thoại hiện “Đang lưu:” kèm số đã che bớt.<br>5. A bấm “Xóa số điện thoại”.<br>6. Hệ thống hỏi “Xóa số điện thoại đã lưu?” với hai nút “Xóa” và “Hủy”.<br>7. A bấm “Xóa”.<br>8. Hệ thống xóa số điện thoại và báo “Đã xóa số điện thoại.”. Ô số điện thoại hiện “Chưa có số điện thoại.”. |
| Luồng ngoại lệ | 2.1. A chưa xác thực căn cước nên hệ thống chưa có thông tin định danh.<br>2.2. Màn hình hiện dòng nhắc xác thực căn cước khi mua vé và nút “Đến Trang chủ để mua vé”.<br>2.3. Hệ thống không tải được hồ sơ.<br>2.4. Màn hình hiện “Chưa tải được hồ sơ. Vui lòng thử lại.” và nút “Tải lại”.<br>3.1. A bấm “Lưu” khi chưa đổi gì.<br>3.2. Hệ thống báo “Chưa có thay đổi nào.”.<br>3.3. Số điện thoại không đúng 9 đến 11 chữ số.<br>3.4. Ô nhập báo “Số điện thoại gồm 9 đến 11 chữ số.” và hệ thống không lưu.<br>3.5. A chưa có ngày sinh trong hồ sơ, nhập ngày sinh vào khối “Thông tin theo căn cước” và bấm “Lưu”.<br>3.6. Hệ thống lưu và báo “Đã lưu ngày sinh. Ngày sinh không đổi được sau khi lưu.”. Từ lúc này ngày sinh không sửa được.<br>6.1. A bấm “Hủy” trong hộp xác nhận.<br>6.2. Hệ thống đóng hộp và giữ nguyên số điện thoại. |

Bảng 2.48. Kịch bản use case Xem hồ sơ miễn giảm của tôi

| Tên use case | Xem hồ sơ miễn giảm của tôi |
|---|---|
| Mô tả | Hành khách xem các hồ sơ xin miễn, giảm giá vé của mình đang ở trạng thái nào và làm tiếp khi hồ sơ cần bổ sung. |
| Tác nhân | Hành khách. |
| Tiền điều kiện | Hành khách đã đăng nhập. |
| Hậu điều kiện | Hành khách biết hồ sơ của mình đã được duyệt, đang chờ duyệt hay bị từ chối. |
| Luồng sự kiện chính | 1. Hành khách A mở menu “Hồ sơ cá nhân”.<br>2. Hệ thống hiện màn hồ sơ với khối “Hồ sơ miễn giảm”. Mỗi hồ sơ có nhãn “Đã duyệt”, “Chờ duyệt” hoặc “Bị từ chối”, và ngày “Áp dụng từ”, “đến”.<br>3. A xem hồ sơ đang “Chờ duyệt”.<br>4. Hệ thống hiện dòng “Nhân viên đang kiểm tra giấy tờ. Bạn sẽ nhận thông báo khi có kết quả.”.<br>5. A chọn mục “Lịch sử”, thẻ “Danh tính”.<br>6. Hệ thống hiện danh sách các lần nộp hồ sơ danh tính của A kèm ảnh căn cước mặt trước, mặt sau đã nộp. |
| Luồng ngoại lệ | 2.1. A chưa nộp hồ sơ miễn giảm nào.<br>2.2. Khối “Hồ sơ miễn giảm” hiện “Chưa có hồ sơ miễn giảm.” cùng nút “Nộp hồ sơ khi mua vé” để A đi nộp (use case Nộp hồ sơ miễn giảm).<br>2.3. Hồ sơ cần ảnh khuôn mặt thì nhân viên mới duyệt được.<br>2.4. Màn hình hiện “Hồ sơ cần ảnh khuôn mặt của bạn thì nhân viên mới duyệt được.” cùng nút “Bổ sung ảnh khuôn mặt”.<br>2.5. Hồ sơ bị từ chối.<br>2.6. Màn hình hiện “Lý do” mà nhân viên đã ghi và nút “Nộp lại hồ sơ”.<br>6.1. A chưa có hồ sơ danh tính nào.<br>6.2. Màn hình hiện “Chưa có hồ sơ danh tính.”. |
