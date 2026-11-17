Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-14
Nguồn tham chiếu: Đặc tả nhiệm vụ giao diện đăng nhập, bản 3 [.vibe/UNI-14/SPECS.md]; Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5 [docs/specs/kien/srs-01-dang-nhap.md]; Tài liệu API module Chia và Duyệt [docs/api/chia-duyet.md]; Quyết định 3680/QĐ-UBND, Điều 12 [docs/database/can-cu-qd-3680.md]

# Chương 1 — Giao diện đăng nhập trên website

Chương này nêu vì sao chức năng đăng nhập cần giao diện web, các quy tắc giao diện cần giữ theo phía máy chủ, mục tiêu cần đạt và phạm vi đã làm.

## 1.1. Bài toán

Phía máy chủ đã có 13 lời gọi cho đăng nhập, đăng ký, quên mật khẩu, đổi mật khẩu, đăng xuất và các lời gọi phụ trợ [1][2]. Nhân viên của năm tổ chức và hành khách không dùng được các lời gọi này nếu không có màn hình để nhập email, mật khẩu và mã dùng một lần (OTP, One-Time Password) [1].

Chức năng này làm các màn hình web gọi các lời gọi đó: đăng nhập chung cho nhân viên và hành khách, đăng ký hành khách hai bước, quên mật khẩu ba bước, đổi mật khẩu và đăng xuất [1]. Màn hình đăng nhập cũng là cửa vào của các màn hình nghiệp vụ sau này, như bảng điều khiển của nhân viên và vé của hành khách [1].

Mã giao diện tạm có sẵn được viết theo một bản API cũ của máy chủ. Nhiệm vụ lấy lại phần giao diện dùng được và viết lại phần gọi API theo máy chủ hiện tại [1].

## 1.2. Căn cứ pháp lý và quy định

Giao diện không thêm căn cứ pháp lý mới. Nó thực hiện ở phía người dùng các yêu cầu mà Quyết định 3680/QĐ-UBND ngày 16/07/2024 đã đặt cho máy chủ: nhân viên nhập mật khẩu và OTP ở mỗi lần đăng nhập, tài khoản đăng nhập sai nhiều lần thì bị khóa [3].

Bảng 1.1. Quy tắc giao diện đăng nhập cần giữ và nguồn của quy tắc

| Quy tắc | Nội dung | Căn cứ |
|---|---|---|
| OTP của nhân viên | Nhân viên nhập OTP 6 chữ số ở mỗi lần đăng nhập; màn nhập mã ghi "Mã có hiệu lực 3 phút" và khóa nút gửi lại 60 giây | Yêu cầu UP-IAM-13, UP-IAM-21, UP-IAM-22 [4]; đặc tả giao diện, mục 1.3 [1] |
| Phiên ở máy chủ | Trình duyệt chỉ giữ cookie phiên mà mã JavaScript không đọc được; trang web không giữ token đăng nhập | Yêu cầu UP-IAM-14 [5]; đặc tả giao diện, mục 1.1 [1] |
| Chống giả mạo yêu cầu | Mọi request gửi dữ liệu mang header chống giả mạo yêu cầu (CSRF) lấy từ cookie | Yêu cầu UP-IAM-14 [5]; đặc tả giao diện, mục 1.1 [1] |
| Quên mật khẩu | Giao diện hiện một câu trung tính, không cho biết email có tồn tại hay không | Yêu cầu UP-IAM-13 [4]; đặc tả giao diện, mục 1.5 [1] |
| Phiên hết hạn hoặc bị thay | Khi máy chủ trả 401 lúc đang đăng nhập, người dùng về trang đăng nhập kèm thông báo | Yêu cầu UP-IAM-23 [5]; đặc tả giao diện, mục 1.4 [1] |
| Mật khẩu mới | Từ 8 đến 64 ký tự, có chữ hoa, chữ thường, chữ số và ký tự đặc biệt, không quá 72 byte UTF-8; máy chủ là nơi quyết định | Yêu cầu UP-IAM-28 [6]; đặc tả giao diện, mục 1.8 [1] |

## 1.3. Mục tiêu của chức năng

1. Nhân viên và hành khách đăng nhập được bằng một màn hình chung; nhân viên nhập thêm OTP trong một hộp thoại. Kết quả ở mục 3.3 và 3.4.
2. Hành khách đăng ký được hai bước và quên mật khẩu được ba bước. Kết quả ở mục 3.3 và 3.4.
3. Giao diện giữ các điểm an toàn của máy chủ: gửi header chống giả mạo yêu cầu, không tiết lộ email có tồn tại, đưa người dùng về trang đăng nhập khi phiên hết hạn. Kết quả ở mục 3.3 và 3.4.
4. Chữ hiển thị đủ hai ngôn ngữ vi và en, kể cả thông báo lỗi của máy chủ. Kết quả ở mục 3.3 và 3.4.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Các màn hình đăng nhập, hộp thoại OTP của nhân viên, hộp thoại quên mật khẩu, đăng ký hành khách và đổi mật khẩu kèm đăng xuất [1].
- Hộp liệt kê 16 email nhân viên thử nghiệm, chỉ điền email, không điền mật khẩu [1].

Đã thiết kế nhưng chưa xây dựng:
- Trang bảng điều khiển của nhân viên và trang vé của hành khách, là nơi đến sau khi đăng nhập. Hai trang này chưa có và tạm hiện trang không tìm thấy [1].
- Khung trang chung của ứng dụng. Nút đăng xuất tạm đặt trên trang đổi mật khẩu vì chưa có khung này [1].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu việc đưa chức năng đăng nhập của máy chủ lên website, sáu quy tắc giao diện ở Bảng 1.1, bốn mục tiêu cần kiểm và phạm vi đã xây dựng hay chưa xây dựng.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, duyệt 27/10/2026, mục 1 (mục 1.1 đến 1.10). (.vibe/UNI-14/SPECS.md)
[2] Tài liệu API module Chia và Duyệt, nhóm lời gọi đăng nhập, do máy chủ sinh ra. (docs/api/chia-duyet.md)
[3] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, Quy định về hệ thống thu soát vé tự động liên thông, Điều 12 khoản 12.8.d và 12.8.đ. (docs/database/can-cu-qd-3680.md, mục 2)
[4] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 3, yêu cầu UP-IAM-13, UP-IAM-21 và UP-IAM-22 (OTP, quên mật khẩu, gửi lại). (docs/specs/kien/srs-01-dang-nhap.md)
[5] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-14 và UP-IAM-23 (phiên lưu ở máy chủ, cookie, CSRF, hết phiên).
[6] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-28 (chính sách mật khẩu).
