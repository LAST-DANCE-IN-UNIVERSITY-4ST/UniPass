Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-13
Nguồn tham chiếu: Quyết định 3680/QĐ-UBND (Điều 12, Điều 19) [docs/database/can-cu-qd-3680.md]; Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5 [docs/specs/kien/srs-01-dang-nhap.md]; Đặc tả nhiệm vụ đăng nhập phía máy chủ [.vibe/UNI-13/SPECS.md]

# Chương 1 — Đăng nhập và phân quyền cho nhân viên và hành khách

Chương này nêu vì sao hệ thống cần một chức năng đăng nhập chung cho nhân viên và hành khách, quy định nào đặt ra các yêu cầu, mục tiêu cần đạt và phần việc đã làm.

## 1.1. Bài toán

UniPass có hai nhóm người dùng. Nhóm thứ nhất là nhân viên của năm tổ chức: Trung tâm Quản lý và Điều hành giao thông, Sở Giao thông Vận tải, Sở Tài chính, Transerco và Hanoi Metro [3]. Nhóm thứ hai là hành khách, tự đăng ký tài khoản bằng email [3].

Tiền bù trừ giữa các nhà vận hành chỉ có giá trị khi đúng người, đúng vai trò, đúng tổ chức lập và duyệt. Ba quy tắc cụ thể của module Chia phụ thuộc vào việc biết người gọi là ai: duyệt bù trừ hai cấp, quyền duyệt kỳ bù trừ, và việc kế toán của nhà vận hành chỉ thấy sao kê của tổ chức mình [3]. Nếu hệ thống không có tài khoản, vai trò và phiên đăng nhập, các quy tắc này không có chỗ để kiểm tra, và quy tắc người lập không được tự duyệt cũng không thực hiện được [3].

Chức năng này đưa vào một cách đăng nhập duy nhất: người dùng nhập email và mật khẩu, hệ thống tự nhận ra đó là nhân viên hay hành khách rồi đi theo luồng phù hợp [9]. Nhân viên phải nhập thêm mã dùng một lần (OTP, One-Time Password) gửi qua email; hành khách thì không [8][9].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định đặt ra yêu cầu cho chức năng đăng nhập

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Phân quyền theo vai trò | Các lớp người dùng có quyền khác nhau trên tài nguyên của hệ thống | Quyết định 3680/QĐ-UBND, Điều 12.4 [1] |
| Tài khoản đặc quyền | Phải có phương án quản lý. Hệ thống có một quản trị viên toàn hệ thống và một quản trị viên cho mỗi tổ chức, cả hai không giữ vai trò duyệt tiền | Điều 12.8.a [1]; đặc tả đăng nhập, yêu cầu UP-IAM-15 [7] |
| Xác thực đa nhân tố | Nhân viên nhập mật khẩu và OTP qua email ở mỗi lần đăng nhập | Điều 12.8.d [1]; yêu cầu UP-IAM-21 [8] |
| Khóa tài khoản | Đăng nhập sai nhiều lần thì vô hiệu hóa tài khoản. Văn bản không ghi số lần; đặc tả chọn 5 lần liên tiếp và khóa 15 phút | Điều 12.8.đ [1]; yêu cầu UP-IAM-12 [4] |
| Kết nối đồng thời | Giới hạn số kết nối đồng thời. Mỗi nhân viên chỉ có một phiên còn hiệu lực | Điều 12.8.e [1]; yêu cầu UP-IAM-23 [6] |
| Mã OTP | 6 chữ số, hạn 3 phút, nhập sai 5 lần thì hủy, mỗi tài khoản chỉ có một mã đang chờ | Yêu cầu UP-IAM-13 và UP-IAM-22 [5] |
| Mật khẩu mới | Từ 8 đến 64 ký tự, có chữ hoa, chữ thường, chữ số và ký tự đặc biệt | Yêu cầu UP-IAM-28 [10] |
| Email | Một email chỉ thuộc một tài khoản trên toàn hệ thống | Yêu cầu UP-IAM-26 [9] |
| Phiên đăng nhập | Nhân viên: 30 phút không thao tác, tối đa 8 giờ. Hành khách: 30 ngày | Yêu cầu UP-IAM-23 và UP-IAM-24 [6] |

Trung tâm Quản lý và Điều hành giao thông thành phố tổ chức thanh toán bù trừ với các đơn vị vận hành, vì vậy nhân viên của năm tổ chức cùng dùng một hệ thống [2]. Hướng dẫn NIST SP 800-63B-4 về mật khẩu được đọc để tham khảo; chính sách mật khẩu của UniPass được chọn khác có chủ ý, với độ dài tối thiểu 8 ký tự và đủ bốn loại ký tự [11].

## 1.3. Mục tiêu của chức năng

1. Nhân viên đăng nhập hai bước (mật khẩu rồi OTP), hành khách đăng nhập một bước [8][9]. Kết quả ở mục 2.3 và mục 3.4.
2. Tài khoản bị khóa 15 phút sau 5 lần sai liên tiếp và tự mở khi hết giờ. Kết quả ở mục 2.2 và mục 3.4.
3. Phiên đăng nhập nằm ở máy chủ, đăng xuất có hiệu lực ngay, mỗi nhân viên chỉ giữ một phiên. Kết quả ở mục 2.2 và mục 3.4.
4. Một email chỉ thuộc một tài khoản, và phản hồi không tiết lộ email có tồn tại hay không. Kết quả ở mục 2.2 và mục 3.4.
5. Mỗi request biết người gọi giữ vai trò nào còn hiệu lực. Kết quả ở mục 2.2 và mục 3.4.
6. Mật khẩu mới đạt chính sách 8 đến 64 ký tự, bốn loại ký tự. Kết quả ở mục 2.2 và mục 3.4.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Mười ba lời gọi phía máy chủ cho đăng nhập, đăng ký, quên mật khẩu, đổi mật khẩu, xem người đang đăng nhập, đăng xuất và lấy mã chống giả mạo yêu cầu [12].
- Cấu trúc dữ liệu, tài khoản hệ thống, vai trò, quyền và năm tổ chức ban đầu, cùng 16 tài khoản nhân viên được tạo sẵn khi nhiệm vụ hoàn thành. Đặc tả sau đó thêm vai trò thứ 12 và tài khoản nhân viên thứ 17 (người duyệt trợ giá, 30/10/2026) bằng một nhiệm vụ khác [7].

Đã thiết kế nhưng chưa xây dựng:
- Các chức năng quản trị: tạo tài khoản nhân viên, gán vai trò, khóa hoặc mở tài khoản. Đặc tả có mô tả (yêu cầu UP-IAM-19 và UP-IAM-20) nhưng nhiệm vụ này dừng trước phần quản trị [12].
- Giao diện web của đăng nhập. Nhiệm vụ này chỉ làm phía máy chủ; giao diện thuộc một nhiệm vụ riêng [12].

Chế độ trình diễn cho phép tắt bước OTP của nhân viên để buổi trình diễn không phải chờ thư. Chế độ này lệch khỏi quy định về xác thực đa nhân tố ở Điều 12.8.d, nên chỉ dùng khi trình diễn [1][8].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán đăng nhập chung cho nhân viên và hành khách, các quy định ở Bảng 1.1, sáu mục tiêu cần kiểm và phạm vi đã xây dựng hay chưa xây dựng.

## Tài liệu tham chiếu

[1] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, Quy định về hệ thống thu soát vé tự động liên thông, Điều 12 (khoản 12.4, 12.8.a, 12.8.d, 12.8.đ, 12.8.e). (docs/database/can-cu-qd-3680.md, mục 2)
[2] Quyết định 3680/QĐ-UBND ngày 16/07/2024, Điều 19 khoản 1. (docs/database/can-cu-qd-3680.md, mục 2)
[3] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 1.1 và 1.2. (docs/specs/kien/srs-01-dang-nhap.md)
[4] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-12 (khóa tài khoản).
[5] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-13 và UP-IAM-22 (mã OTP).
[6] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-23 và UP-IAM-24 (phiên nhân viên, phiên hành khách).
[7] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-15 và mục 3.3 (vai trò, quyền, dữ liệu tạo sẵn).
[8] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-21 (nhân viên đăng nhập hai bước, chế độ trình diễn).
[9] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-26 (email duy nhất, một lời gọi đăng nhập chung).
[10] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-28 (chính sách mật khẩu).
[11] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 2 và mục 5.1 (viện dẫn NIST SP 800-63B-4 và lý do chọn chính sách khác).
[12] Đặc tả nhiệm vụ đăng nhập phía máy chủ, phiên bản đã duyệt 23/10/2026, mục 1 (danh sách lời gọi, phần chưa làm). (.vibe/UNI-13/SPECS.md)
