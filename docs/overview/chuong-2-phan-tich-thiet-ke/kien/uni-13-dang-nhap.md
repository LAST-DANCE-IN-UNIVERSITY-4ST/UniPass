Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-13
Nguồn tham chiếu: Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5 [docs/specs/kien/srs-01-dang-nhap.md]; Thiết kế cơ sở dữ liệu miền định danh và phân quyền [docs/database/01-iam-rbac.md]; Kế hoạch cài đặt đăng nhập phía máy chủ [.vibe/UNI-13/PLAN.md]

# Chương 2 — Phân tích và thiết kế chức năng đăng nhập

Chương này nêu các tác nhân và yêu cầu, quy tắc có ví dụ số, luồng xử lý của từng lời gọi chính, và dữ liệu mà chức năng lưu.

## 2.1. Tác nhân và yêu cầu

Chức năng có ba tác nhân: hành khách, nhân viên (kể cả quản trị viên toàn hệ thống và quản trị viên của từng tổ chức), và dịch vụ email gửi mã OTP [1].

Bảng 2.1. Yêu cầu chức năng của đăng nhập

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-IAM-18 | Đăng ký bằng họ tên, email, mật khẩu; nhận mã OTP qua email; nhập mã để kích hoạt tài khoản và vào hệ thống ngay | Hành khách | [2] |
| UP-IAM-22 | Xin gửi lại mã đăng ký | Hành khách | [3] |
| UP-IAM-26 | Đăng nhập bằng email và mật khẩu; hành khách không cần OTP | Hành khách, nhân viên | [4] |
| UP-IAM-21 | Nhân viên đăng nhập hai bước: email và mật khẩu, rồi mã OTP. Ở chế độ trình diễn, đúng mật khẩu là có phiên ngay; đăng ký và quên mật khẩu vẫn cần OTP | Nhân viên | [5] |
| UP-IAM-22 | Nhân viên bấm "Gửi lại" ở màn nhập OTP; lời gọi gửi lại chỉ cần email | Nhân viên | [3][12] |
| UP-IAM-27 | Lần đăng nhập đầu của tài khoản có cờ buộc đổi mật khẩu phải đổi mật khẩu trước khi dùng chức năng khác | Nhân viên | [6] |
| UP-IAM-13 | Quên mật khẩu: nhập email, nhập mã OTP, nhập mật khẩu mới | Hành khách, nhân viên | [7][12] |
| UP-IAM-25 | Đăng xuất và đổi mật khẩu khi đang đăng nhập | Hành khách, nhân viên | [8] |
| UP-IAM-04 | Xem người đang đăng nhập cùng vai trò và quyền | Hành khách, nhân viên | [9] |
| UP-IAM-14 | Lấy mã chống giả mạo yêu cầu (CSRF) trước request đổi dữ liệu đầu tiên | Hành khách, nhân viên | [10] |

Các chức năng quản trị (tạo nhân viên, khóa, gán vai trò, yêu cầu UP-IAM-19 và UP-IAM-20) chưa làm trong nhiệm vụ này [12].

Yêu cầu về hệ thống:
- Mọi thời hạn và ngưỡng đọc từ biến môi trường; thiếu biến thì máy chủ không khởi động [10].
- Mật khẩu và mã OTP chỉ được lưu dưới dạng bản băm BCrypt. Mật khẩu của tài khoản tạo sẵn đọc từ cấu hình lúc tạo, không nằm trong mã nguồn hay trong tệp cấu trúc dữ liệu [11].
- Lý do xóa một phiên (đăng xuất, đăng nhập nơi khác, tài khoản bị khóa, đổi mật khẩu) được ghi vào nhật ký hệ thống [8].
- Phản hồi không cho biết email có tồn tại hay không, và không cho biết loại tài khoản trước khi mật khẩu đúng [4][7].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Mật khẩu mới dài từ 8 đến 64 ký tự, có ít nhất một chữ hoa, một chữ thường, một chữ số và một ký tự đặc biệt, tức là một ký tự không phải chữ cái và không phải chữ số [13]. Máy chủ còn từ chối mật khẩu dài hơn 72 byte UTF-8, vì thuật toán BCrypt chỉ băm 72 byte đầu; giới hạn này được thêm theo thông báo bảo mật của Spring (CVE-2025-22228) và được duyệt trong đặc tả nhiệm vụ [12]. Ví dụ trong đặc tả: mật khẩu Abcdef1! (8 ký tự, đủ bốn loại) được nhận; Abcde1! (7 ký tự), abcdef1! (thiếu chữ hoa), Abcdefg! (thiếu chữ số) và Abcdefg1 (thiếu ký tự đặc biệt) bị từ chối [14].

Tài khoản bị khóa 15 phút sau 5 lần sai liên tiếp. Một lần sai là sai mật khẩu, hoặc, với nhân viên, sai mã OTP đăng nhập. Khi đang khóa, hệ thống từ chối cả mật khẩu lẫn mã OTP, kể cả khi đúng; hết giờ thì tự mở [15]. Ví dụ trong đặc tả: nhân viên đúng mật khẩu nhưng nhập sai mã OTP 5 lần thì mã bị hủy và tài khoản bị khóa 15 phút [14].

Mã OTP có 6 chữ số, hạn 3 phút, dùng được một lần, nhập sai 5 lần thì bị hủy [7]. Mỗi tài khoản chỉ có một mã đang chờ; sinh mã mới, với bất kỳ mục đích nào, thì mã cũ bị thay. Mã chỉ được nhận đúng mục đích và đúng tài khoản đã sinh ra nó [3]. Gửi lại mã phải cách lần trước ít nhất 60 giây và tối đa 5 lần trong 15 phút, áp dụng cho cả ba mục đích: đăng ký, đăng nhập và đặt lại mật khẩu [3].

Phiên của nhân viên hết hạn sau 30 phút không thao tác hoặc sau 8 giờ kể từ lúc tạo, và mỗi nhân viên chỉ có một phiên: đăng nhập ở nơi mới thì phiên cũ bị hủy [16]. Phiên của hành khách hết hạn sau 30 ngày kể từ lúc tạo và không giới hạn số phiên cùng lúc [17]. Đăng xuất xóa phiên ngay. Đặt lại mật khẩu bằng OTP xóa mọi phiên. Đổi mật khẩu khi đang đăng nhập xóa mọi phiên khác và giữ phiên đang dùng [8].

Email được bỏ khoảng trắng hai đầu và so sánh không phân biệt hoa thường, nên một email chỉ thuộc một tài khoản dù là nhân viên hay hành khách [4]. Đăng ký lại bằng một email chỉ được phép khi tài khoản hành khách đang chờ xác minh đã tạo quá 24 giờ [4].

## 2.3. Luồng xử lý

Sơ đồ đầu tiên mô tả đăng nhập. Hành khách và nhân viên cùng thực hiện use case Đăng nhập. Nhánh xác thực OTP của nhân viên mở rộng use case này và bao gồm việc gửi mã OTP, do dịch vụ email thực hiện. Ba nhánh còn lại cũng mở rộng use case Đăng nhập: sai email hoặc mật khẩu, khóa tài khoản tạm thời, và đổi mật khẩu bắt buộc [18].

![Sơ đồ](../../../specs/kien/uc/img/uc-01-dang-nhap.png)

Hình 2.1. Use case chi tiết đăng nhập. Nguồn: sơ đồ use case đăng nhập của module Chia [18].

Sơ đồ tiếp theo mô tả đăng ký của hành khách. Use case Đăng ký tài khoản bao gồm việc gửi mã OTP. Nó có bốn nhánh mở rộng: email đã được đăng ký, mật khẩu không hợp lệ, xác minh OTP đăng ký, và gửi lại mã OTP; nhánh gửi lại cũng bao gồm việc gửi mã [18].

![Sơ đồ](../../../specs/kien/uc/img/uc-02-dang-ky.png)

Hình 2.2. Use case chi tiết đăng ký tài khoản. Nguồn: sơ đồ use case đăng nhập của module Chia [18].

Sơ đồ cuối mô tả quên mật khẩu, dùng chung cho nhân viên và hành khách. Use case Quên mật khẩu bao gồm việc gửi mã OTP và có ba nhánh mở rộng: xác minh mã OTP, mã OTP sai hoặc hết hạn, và đặt mật khẩu mới [18].

![Sơ đồ](../../../specs/kien/uc/img/uc-03-quen-mat-khau.png)

Hình 2.3. Use case chi tiết quên mật khẩu. Nguồn: sơ đồ use case đăng nhập của module Chia [18].

Luồng đăng nhập chung, theo thứ tự xử lý của máy chủ [4][5]:
1. Trình duyệt gửi email và mật khẩu. Máy chủ tìm tài khoản theo email [4].
2. Nếu tài khoản đang bị khóa, máy chủ từ chối với mã báo tài khoản bị khóa [15].
3. Nếu mật khẩu sai, máy chủ tăng bộ đếm sai lên một và trả lỗi đăng nhập chung. Lỗi này giống nhau cho email lạ, tài khoản hệ thống và mật khẩu sai [4][15].
4. Nếu là hành khách và mật khẩu đúng, máy chủ tạo phiên sống 30 ngày và trả thông tin người dùng, không gửi OTP [4][17].
5. Nếu là nhân viên và mật khẩu đúng, máy chủ sinh mã OTP mục đích đăng nhập, gửi qua email, lưu bản băm của mã và trả phản hồi báo phải nhập OTP; chưa có phiên [5].
6. Nhân viên gửi email và mã. Nếu mã đúng và còn hạn, máy chủ xóa phiên cũ của người này, tạo phiên mới và đặt cookie phiên [5][16]. Nếu sai, bộ đếm của mã và bộ đếm sai của tài khoản cùng tăng [5].

Luồng quên mật khẩu [7][12]:
1. Người dùng nhập email. Máy chủ luôn trả cùng một phản hồi, dù email có tồn tại hay không [7].
2. Nếu tài khoản tồn tại, máy chủ gửi mã mục đích đặt lại mật khẩu và thay mọi mã đang chờ của tài khoản [7].
3. Người dùng nhập mã. Máy chủ kiểm mã nhưng chưa dùng mã [12].
4. Người dùng nhập mật khẩu mới. Máy chủ kiểm lại mã, đặt mật khẩu, mở khóa tài khoản, xóa mọi phiên và hủy mã [7][8][12].

Mỗi request mang cookie phiên đều đi qua một bước kiểm trước khi vào chức năng nghiệp vụ. Bước này kiểm tuổi tối đa của phiên, kiểm tài khoản còn hoạt động, nạp quyền từ các vai trò còn hiệu lực, và chặn mọi chức năng trừ đổi mật khẩu và đăng xuất khi tài khoản bị buộc đổi mật khẩu [16][9][6].

## 2.4. Dữ liệu liên quan

Hệ thống lưu các dữ kiện sau [19]:
- Tài khoản đăng nhập: loại tài khoản (nhân viên, hành khách hoặc dịch vụ), email chuẩn hóa dùng để đăng nhập, bản băm mật khẩu, bộ đếm lần sai và thời điểm hết khóa [19][4].
- Hồ sơ nhân viên: gắn mỗi nhân viên với đúng một tổ chức [19].
- Hồ sơ hành khách: chỉ được tạo sau khi hành khách xác minh email bằng OTP, với mức xác minh là OTP qua email [2].
- Phương thức nhận mã: mỗi tài khoản có một dòng, giữ bản băm của mã đang chờ, mục đích của mã, hạn, bộ đếm nhập sai và bộ đếm gửi lại [3].
- Vai trò, quyền và việc gán vai trò cho nhân viên, có thời hạn hiệu lực [9][19].
- Phiên đăng nhập, lưu ở máy chủ và gắn với mã định danh của tài khoản chứ không gắn với email, vì email đổi được còn mã định danh thì không [10].
- Tổ chức: năm tổ chức ban đầu, mỗi nhân viên thuộc một tổ chức [20].
- Nhật ký hệ thống: ghi lý do xóa phiên và các sự kiện đăng nhập [8].

Quan hệ: một tài khoản nhân viên có đúng một hồ sơ nhân viên; một tổ chức có nhiều nhân viên, mỗi nhân viên thuộc một tổ chức; một nhân viên có thể giữ nhiều vai trò, mỗi vai trò có nhiều quyền [19][20].

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt trong phạm vi đã xây dựng. Phần quản trị tài khoản nhân viên chưa xây dựng, như nêu ở mục 2.1 [12].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu và tác nhân, các quy tắc về mật khẩu, khóa, OTP, phiên và email kèm ví dụ, ba sơ đồ use case cùng hai luồng xử lý bằng lời, và các dữ liệu liên quan.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 1.3 (người dùng) và mục 1.2 (phạm vi). (docs/specs/kien/srs-01-dang-nhap.md)
[2] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-18 (đăng ký hành khách).
[3] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-22 (mã OTP đang chờ, gửi lại).
[4] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-26 (email duy nhất, một lời gọi đăng nhập chung).
[5] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-21 (nhân viên đăng nhập hai bước, chế độ trình diễn).
[6] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-27 (đổi mật khẩu bắt buộc).
[7] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-13 (quên mật khẩu).
[8] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-25 (đăng xuất, thu hồi phiên, ghi lý do).
[9] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-04 và UP-IAM-09 (kiểm quyền, vai trò còn hiệu lực).
[10] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-14 (phiên lưu ở máy chủ, cookie, CSRF, cấu hình từ biến môi trường).
[11] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-02 và UP-IAM-17 (băm mật khẩu, mật khẩu tài khoản tạo sẵn).
[12] Đặc tả nhiệm vụ đăng nhập phía máy chủ, phiên bản đã duyệt 23/10/2026, mục 1 và bảng câu hỏi (lời gọi gửi lại OTP, quên mật khẩu hai bước, giới hạn 72 byte, phần quản trị chưa làm). (.vibe/UNI-13/SPECS.md)
[13] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-28 (chính sách mật khẩu).
[14] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 4 (bảng kiểm tra, các dòng của UP-IAM-12 và UP-IAM-28).
[15] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-12 (khóa tài khoản).
[16] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-23 (phiên nhân viên).
[17] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-24 (phiên hành khách).
[18] Sơ đồ use case đăng nhập của module Chia, năm hình uc-00 đến uc-04, vẽ từ tệp nguồn. (docs/specs/kien/uc/uc-dang-nhap.uc.json)
[19] Thiết kế cơ sở dữ liệu miền định danh và phân quyền (01-iam-rbac), mục 4, và đặc tả đăng nhập mục 3.1 (dữ liệu). (docs/database/01-iam-rbac.md)
[20] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3.3 (dữ liệu tạo sẵn: năm tổ chức, nhân viên, vai trò).
