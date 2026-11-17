Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-14
Nguồn tham chiếu: Đặc tả nhiệm vụ giao diện đăng nhập, bản 3 [.vibe/UNI-14/SPECS.md]; Kế hoạch cài đặt giao diện đăng nhập [.vibe/UNI-14/PLAN.md]; Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5 [docs/specs/kien/srs-01-dang-nhap.md]; Tài liệu API module Chia và Duyệt [docs/api/chia-duyet.md]

# Chương 2 — Phân tích và thiết kế giao diện đăng nhập

Chương này nêu các yêu cầu của từng nhóm người dùng, quy tắc hiển thị kèm ví dụ số, luồng xử lý của màn hình đăng nhập và các dữ kiện giao diện giữ.

## 2.1. Tác nhân và yêu cầu

Giao diện có hai tác nhân: hành khách và nhân viên. Cả hai dùng chung màn hình đăng nhập, hộp thoại quên mật khẩu và trang đổi mật khẩu [1][2].

Bảng 2.1. Yêu cầu chức năng của giao diện đăng nhập

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Đăng ký | Bước 1 nhập họ tên, email, mật khẩu, nhập lại mật khẩu; bước 2 nhập mã 6 số gửi qua email. Xác minh xong thì đã đăng nhập và vào trang vé | Hành khách | [3] |
| Sửa khi đăng ký | Quay lại bước 1 để sửa: nếu email không đổi thì không đăng ký lại, chỉ cập nhật họ tên | Hành khách | [3][4] |
| Đăng nhập | Nhập email và mật khẩu, vào trang vé | Hành khách | [2] |
| Đăng nhập hai bước | Nhập email và mật khẩu, rồi nhập mã OTP trong một hộp thoại; xong thì vào bảng điều khiển | Nhân viên | [5] |
| Gửi lại mã | Nút "Gửi lại mã" trong hộp thoại chỉ gửi email, không gửi lại mật khẩu | Nhân viên | [5] |
| Mở lại hộp thoại | Đóng hộp thoại rồi bấm "Đăng nhập" lại khi mã vẫn đang chờ: trang xin gửi lại mã rồi mở lại hộp thoại | Nhân viên | [5] |
| Tài khoản thử nghiệm | Hộp liệt kê 16 email nhân viên tạo sẵn; bấm một email chỉ điền email | Nhân viên | [2] |
| Quên mật khẩu | Trong một hộp thoại trên trang đăng nhập: email, rồi mã, rồi mật khẩu mới | Hành khách, nhân viên | [6] |
| Đổi mật khẩu | Trang riêng; tài khoản bị buộc đổi mật khẩu phải vào trang này trước khi dùng chức năng khác | Hành khách, nhân viên | [7] |
| Đăng xuất | Nút trên trang đổi mật khẩu, vì chưa có khung trang chung | Hành khách, nhân viên | [7] |
| Ngôn ngữ | Đổi vi và en; lỗi của máy chủ cũng hiện theo ngôn ngữ đang chọn | Hành khách, nhân viên | [1][8] |

Yêu cầu về hệ thống:
- Giao diện không giữ token đăng nhập trong trình duyệt; thông tin người dùng chỉ nằm trong bộ nhớ của trang [9].
- Mọi request gửi dữ liệu mang header chống giả mạo yêu cầu (CSRF) lấy từ cookie; chưa có cookie thì xin mã trước [1].
- Địa chỉ máy chủ và tiền tố API đọc từ tệp cấu hình môi trường của giao diện; thiếu thì dừng, không có giá trị mặc định [1].
- Chữ hiển thị có đủ hai bộ từ điển vi và en; màu chỉ lấy từ bộ màu của hệ thống thiết kế; dùng được trên màn hình từ 1024 pixel trở lên và trên điện thoại rộng 360 đến 440 pixel [8].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Giao diện nhắc và kiểm trước khi gửi quy tắc mật khẩu mới: từ 8 đến 64 ký tự, có chữ hoa, chữ thường, chữ số, ký tự đặc biệt, không quá 72 byte UTF-8. Danh sách gợi ý hiện 5 điều kiện; mật khẩu quá dài thì báo "Mật khẩu quá dài". Máy chủ vẫn là nơi quyết định [10][11].

Ví dụ số: mật khẩu 7 ký tự Pass@12 bị báo thiếu độ dài, mật khẩu 8 ký tự Pass@123 đạt; mật khẩu 64 ký tự đủ bốn loại đạt, mật khẩu 65 ký tự bị báo quá dài [10][12].

Màn nhập mã OTP ghi "Mã có hiệu lực 3 phút" và khóa nút gửi lại 60 giây, đếm từ lúc mã được gửi [5][13].

Nơi đến sau đăng nhập: tài khoản phải đổi mật khẩu thì đến trang đổi mật khẩu; nhân viên đến bảng điều khiển; hành khách đến trang vé [4][7].

Khi máy chủ trả 401 lúc người dùng đang đăng nhập, giao diện xóa thông tin người dùng và đưa về trang đăng nhập kèm câu "Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác. Vui lòng đăng nhập lại."; máy chủ không phân biệt hai trường hợp này [4].

Khi người dùng quên mật khẩu, giao diện hiện một câu trung tính, không nói email có tồn tại hay không [6][13].

Lỗi từ máy chủ được so với danh sách các câu lỗi đã biết của máy chủ để hiện theo ngôn ngữ đang chọn; câu không có trong danh sách hiện nguyên văn [1].

## 2.3. Luồng xử lý

Luồng đăng nhập của nhân viên, từng bước [1][2][5]:
1. Nếu trình duyệt chưa có cookie chống giả mạo yêu cầu, trang xin mã từ máy chủ trước [1].
2. Nhân viên nhập email và mật khẩu; trang gửi đến máy chủ kèm header chống giả mạo yêu cầu [1][2].
3. Nếu mật khẩu sai, máy chủ trả 401 với câu "Email hoặc mật khẩu không chính xác"; trang hiện câu này theo ngôn ngữ đang chọn [1][2].
4. Nếu mật khẩu đúng, máy chủ báo phải nhập OTP; trang mở hộp thoại nhập mã [2].
5. Nếu mã của lần trước còn chờ và máy chủ báo gửi lại quá sớm, trang xin gửi lại mã rồi mở lại hộp thoại, không báo lỗi [5].
6. Nhân viên nhập mã 6 số; nếu đúng, máy chủ tạo phiên và trả thông tin người dùng; trang chuyển đến bảng điều khiển [5].

Luồng đăng nhập của hành khách ngắn hơn: sau bước 2, nếu mật khẩu đúng thì máy chủ trả ngay thông tin người dùng và trang chuyển đến trang vé [2].

Mở hoặc tải lại trang: trang hỏi máy chủ một lần xem ai đang đăng nhập. Kết quả 200 nghĩa là đã đăng nhập; 401 nghĩa là chưa đăng nhập; 403 nghĩa là đã đăng nhập nhưng phải đổi mật khẩu [4]. Dựa vào kết quả này, người chưa đăng nhập vào trang cần đăng nhập thì về trang đăng nhập; người đã đăng nhập vào trang đăng nhập hay đăng ký thì về trang của mình [4].

Không có sơ đồ nào được vẽ cho giao diện này, nên các bước trên được viết thẳng từ đặc tả.

## 2.4. Dữ liệu liên quan

Giao diện không đọc cơ sở dữ liệu; mọi dữ liệu đi qua các lời gọi của máy chủ [1][14]. Phía trang chỉ giữ ba dữ kiện trong bộ nhớ:
- Người dùng hiện tại: các thông tin máy chủ trả về cho lời gọi xem người đang đăng nhập, không lưu bền [4].
- Trạng thái phiên: chưa rõ, chưa đăng nhập, đã đăng nhập, hoặc đã đăng nhập nhưng phải đổi mật khẩu [4].
- Thông báo hết phiên: một nhãn để trang đăng nhập hiện câu hết phiên một lần [4].

Hộp thoại quên mật khẩu giữ email và mã chỉ trong trạng thái của hộp thoại giữa bước hai và bước ba; không đưa vào kho trạng thái chung hay bộ nhớ trình duyệt [6].

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt trong phạm vi đã xây dựng. Hai trang đích sau đăng nhập (bảng điều khiển và trang vé) thuộc các nhiệm vụ khác và chưa có [4].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu của hành khách và nhân viên, quy tắc hiển thị kèm ví dụ về độ dài mật khẩu, các bước xử lý của đăng nhập và phiên, và ba dữ kiện giao diện giữ trong bộ nhớ.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, duyệt 27/10/2026, mục 1.1 (gọi API, CSRF, lỗi theo ngôn ngữ, cấu hình). (.vibe/UNI-14/SPECS.md)
[2] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.2 (màn hình đăng nhập, hộp tài khoản thử nghiệm).
[3] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.6 (đăng ký hành khách) và mục 6.1 (kết quả rà soát về quay lại bước 1).
[4] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.4 (trạng thái đăng nhập, nơi đến, hết phiên) và mục 1.5 đến 1.7.
[5] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.3 (OTP đăng nhập của nhân viên).
[6] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.5 (quên mật khẩu).
[7] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.7 (đổi mật khẩu và đăng xuất).
[8] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.9 (giao diện chung, ngôn ngữ, màu, kích thước màn hình).
[9] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, mục 3, yêu cầu UP-IAM-14 (phiên ở máy chủ, không giữ token ở trình duyệt). (docs/specs/kien/srs-01-dang-nhap.md)
[10] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-28 (chính sách mật khẩu).
[11] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.8 (quy tắc mật khẩu trên form).
[12] Bản ghi kết quả kiểm thử giao diện đăng nhập, các ca kiểm tra biên độ dài mật khẩu, 27/10/2026. (.vibe/UNI-14/TEST.md)
[13] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-13 và UP-IAM-22 (quên mật khẩu, OTP, gửi lại).
[14] Tài liệu API module Chia và Duyệt, nhóm lời gọi đăng nhập. (docs/api/chia-duyet.md)
