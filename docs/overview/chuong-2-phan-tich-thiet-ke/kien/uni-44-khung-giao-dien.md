Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-44
Nguồn tham chiếu: Đặc tả nhiệm vụ khung giao diện [.vibe/UNI-44/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-44/PLAN.md]; Bản ghi giao hàng [.vibe/UNI-44/DELIVERY.md]

# Chương 2 — Phân tích và thiết kế khung giao diện và điều hướng

Chương này nêu các yêu cầu của từng nhóm người dùng, quy tắc điều hướng kèm ví dụ, luồng kiểm soát truy cập và các dữ kiện khung đọc.

## 2.1. Tác nhân và yêu cầu

Khung có hai tác nhân: nhân viên và hành khách. Nhân viên thuộc năm tổ chức; hành khách tự đăng ký tài khoản [1][2].

Bảng 2.1. Yêu cầu chức năng của khung giao diện

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Thanh bên của nhân viên | Thanh bên cố định bên trái, nền xanh đậm; mở rộng 240 pixel hoặc thu gọn 80 pixel; nút thu gọn ở góc trên bên phải của thanh bên và trên thanh tiêu đề | Nhân viên | [3] |
| Danh mục của nhân viên | 7 mục: tổng quan, bù trừ, sao kê đơn vị, duyệt bù trừ, quản lý nhân viên, cổng soát vé, cảnh báo gian lận | Nhân viên | [4] |
| Danh mục của hành khách | 5 mục: vé, thẻ và mã QR, ví điện tử, lịch sử chuyến đi, hồ sơ cá nhân | Hành khách | [4] |
| Điện thoại | Ngăn kéo điều hướng cho cả hai nhóm dưới 1024 pixel; thanh điều hướng cuối màn hình với 5 nút cho hành khách dưới 768 pixel | Nhân viên, hành khách | [5][3] |
| Thanh tiêu đề | Biểu trưng FMC, tên "UniPass" và dòng "Hệ thống Vé điện tử Liên thông Hà Nội"; nút đổi ngôn ngữ vi và en; họ tên hoặc email; nhãn loại tài khoản | Nhân viên, hành khách | [6] |
| Menu tài khoản | Mở từ thanh tiêu đề: hồ sơ cá nhân, đổi mật khẩu, đăng xuất | Nhân viên, hành khách | [6][3] |
| Hồ sơ cá nhân | Hiển thị thông tin định danh, mỗi trường một dòng, kèm bảng phím tắt tiện ích và thông tin bảo mật, hỗ trợ kỹ thuật | Nhân viên, hành khách | [3] |
| Đổi mật khẩu | Nằm trong khung, có form đổi mật khẩu và bảng quy tắc mật khẩu | Nhân viên, hành khách | [3] |
| Trang giữ chỗ | Thẻ có tên trang, đường dẫn phân cấp, nhãn "Đang phát triển" | Nhân viên, hành khách | [7] |

Yêu cầu phi chức năng:
- Khung dùng được trên màn hình từ 1024 pixel trở lên, trên máy tính bảng và trên điện thoại rộng 360 đến 440 pixel [8].
- Mọi màu lấy từ bộ màu của hệ thống thiết kế, không dùng mã màu thô [7].
- Mọi nhãn menu, chú thích và tiêu đề có tiếng Việt và tiếng Anh [7].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Người chưa đăng nhập vào bất kỳ trang nào của khung đều bị chuyển về trang đăng nhập [7]. Tài khoản bị buộc đổi mật khẩu bị chuyển về trang đổi mật khẩu cho đến khi đổi xong [7][9]. Nhân viên vào trang dành cho hành khách, hoặc hành khách vào trang dành cho nhân viên, bị chuyển về trang chủ của loại tài khoản mình [7]. Trang hồ sơ cá nhân và trang đổi mật khẩu dành cho cả hai loại [3].

Ví dụ trong các ca kiểm thử: tài khoản nhân viên mở trang vé thì được chuyển về trang tổng quan; tài khoản hành khách mở trang bù trừ thì được chuyển về trang vé [10].

Danh mục hiển thị theo loại tài khoản của người đang đăng nhập: nhân viên thấy 7 mục, hành khách thấy 5 mục [4][10].

## 2.3. Luồng xử lý

Luồng kiểm soát truy cập khi người dùng mở một trang trong khung [7][10]:
1. Người dùng nhập hoặc bấm một đường dẫn của khung.
2. Thành phần bảo vệ trang đọc trạng thái đăng nhập và loại tài khoản từ kho trạng thái.
3. Nếu chưa đăng nhập, hệ thống chuyển về trang đăng nhập.
4. Nếu tài khoản bị buộc đổi mật khẩu, hệ thống chuyển về trang đổi mật khẩu.
5. Nếu đường dẫn thuộc loại tài khoản khác, hệ thống chuyển về trang chủ của loại tài khoản đang đăng nhập (trang tổng quan cho nhân viên, trang vé cho hành khách).
6. Nếu hợp lệ, hệ thống dựng khung gồm thanh tiêu đề, thanh bên và nội dung.

Luồng đăng xuất: người dùng chọn đăng xuất trong menu tài khoản; giao diện gọi máy chủ xóa phiên, xóa thông tin người dùng trong kho trạng thái và chuyển về trang đăng nhập [6][10].

Không có sơ đồ nào được vẽ cho khung giao diện này, nên các bước trên được viết thẳng từ đặc tả.

## 2.4. Dữ liệu liên quan

Khung không đọc cơ sở dữ liệu. Nó đọc hai dữ kiện từ kho trạng thái đăng nhập: người dùng hiện tại (kể cả loại tài khoản và cờ buộc đổi mật khẩu) và trạng thái phiên [11]. Việc đăng xuất đi qua một lời gọi của máy chủ [11].

## 2.5. Điểm chưa chốt

Ba mục trong danh mục có tên khác nhau giữa các phần của cùng đặc tả. Mục bù trừ của nhân viên được gọi là "Bù trừ và Đối soát" ở mục 1.2 nhưng là "Chốt kỳ bù trừ" ở câu trả lời về danh sách đường dẫn [4][12]. Tên mục vé của hành khách ở mục 1.2 khác tên "Vé tháng" trong câu hỏi về danh sách đường dẫn [4][12]. Tên mục thẻ của hành khách ở mục 1.2 là "Thẻ ảo và QR", còn câu hỏi dùng một tên khác [4][12]. Người phụ trách cần chọn tên chính thức cho cả ba.

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu của nhân viên và hành khách, quy tắc điều hướng kèm ví dụ chuyển trang, luồng kiểm soát truy cập và đăng xuất, hai dữ kiện khung đọc, và một điểm chưa chốt về tên ba mục.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 1.2 và 1.3 (người dùng). (docs/specs/kien/srs-01-dang-nhap.md)
[2] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3.3 (năm tổ chức tạo sẵn).
[3] Bản ghi giao hàng của nhiệm vụ khung giao diện, mục 1 (thanh bên, hồ sơ cá nhân, đổi mật khẩu, trang giữ chỗ). (.vibe/UNI-44/DELIVERY.md)
[4] Đặc tả nhiệm vụ khung giao diện, mục 1.2 (danh mục theo loại tài khoản). (.vibe/UNI-44/SPECS.md)
[5] Đặc tả nhiệm vụ khung giao diện, mục 4, câu hỏi về trải nghiệm trên điện thoại và câu trả lời. (.vibe/UNI-44/SPECS.md)
[6] Đặc tả nhiệm vụ khung giao diện, mục 1.3 (thanh tiêu đề). (.vibe/UNI-44/SPECS.md)
[7] Đặc tả nhiệm vụ khung giao diện, mục 1.1, 1.4, 1.5 và 1.6 (khung, trang giữ chỗ, bảo vệ phiên, ngôn ngữ). (.vibe/UNI-44/SPECS.md)
[8] Quy chuẩn giao diện đáp ứng nhiều kích thước màn hình của UniPass (skill unipass-responsive-ui), được viện dẫn ở mục 1 của đặc tả khung giao diện. (.cursor/skills/unipass-responsive-ui/SKILL.md)
[9] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-23 và UP-IAM-27 (đổi mật khẩu bắt buộc).
[10] Bản ghi kết quả kiểm thử khung giao diện, các ca kiểm tra điều hướng, đăng xuất và danh mục. (.vibe/UNI-44/TEST.md)
[11] Đặc tả nhiệm vụ khung giao diện, mục 3 (dữ liệu). (.vibe/UNI-44/SPECS.md)
[12] Đặc tả nhiệm vụ khung giao diện, mục 4, câu hỏi về danh sách đường dẫn và câu trả lời. (.vibe/UNI-44/SPECS.md)
