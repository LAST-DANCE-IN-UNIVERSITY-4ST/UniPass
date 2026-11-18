Hệ thống UniPass có hai loại tài khoản người dùng là hành khách và nhân viên. Mỗi tài khoản thuộc đúng một loại, và việc đăng ký, đăng nhập, phiên làm việc và quyền truy cập đều dựa trên loại đó. Nhân viên được phân theo tổ chức công tác và theo vai trò. Ngoài người dùng, hệ thống còn nhận yêu cầu từ thiết bị soát vé và từ đối tác thanh toán. Các chủ thể này xác thực bằng token thiết bị hoặc tài khoản dịch vụ, không đăng nhập như người dùng.

Các đối tượng và vai trò phân quyền tương ứng được nêu trong bảng dưới đây. Quyền chi tiết của từng vai trò nằm ở mục 2.2.6.

Bảng 2.1. Đối tượng sử dụng hệ thống UniPass

| Đối tượng | Vai trò | Phạm vi dữ liệu | Việc chính trong hệ thống |
|---|---|---|---|
| Hành khách | PASSENGER | Dữ liệu của chính mình | Đăng ký, nạp ví, quản lý thẻ và mã QR, xem chuyến đi |
| Nhân viên quầy và ga | OPERATOR_STAFF | Đơn vị vận hành | Nạp ví và bán vé tại quầy, ghi lượt quẹt tại cổng |
| Kế toán nhà vận hành | OPERATOR_ACCOUNTANT | Đơn vị mình | Xác nhận hoặc từ chối sao kê |
| Trung tâm Quản lý và Điều hành (QL&ĐH), người lập kỳ | CLEARING_OPERATOR | Toàn bộ | Lập kỳ bù trừ và trình duyệt |
| Trung tâm QL&ĐH, người duyệt cấp 1 | CLEARING_APPROVER | Toàn bộ | Duyệt hoặc từ chối kỳ ở cấp 1 |
| Sở Giao thông Vận tải | REGULATOR_APPROVER | Toàn bộ | Duyệt cấp 2, quản lý chính sách giá |
| Sở Tài chính | FINANCE_VIEWER, FINANCE_APPROVER | Toàn bộ (đọc) | Xem trợ giá; duyệt cấp 2 khi kỳ có trợ giá |
| Quản trị hệ thống | SYS_ADMIN | Toàn bộ | Tạo tài khoản nhân viên, cấp vai trò ORG_ADMIN |
| Quản trị tổ chức | ORG_ADMIN | Đơn vị mình | Tạo tài khoản và gán vai trò trong đơn vị mình |
| Hỗ trợ khách hàng | SUPPORT_AGENT | Toàn bộ, giới hạn trường cá nhân | Xem xét minh chứng ưu tiên, xác minh danh tính |
| Kiểm toán | AUDITOR | Toàn bộ (đọc) | Đọc nhật ký kiểm toán |

Hành khách là nhóm duy nhất tự đăng ký. Hành khách đăng ký bằng email, mật khẩu và họ tên, sau đó xác minh bằng mã OTP (One-Time Password) gửi qua email. Các lần đăng nhập sau chỉ cần email và mật khẩu. Qua ứng dụng, hành khách nạp tiền vào ví, xem số dư, kích hoạt, đổi loại hoặc khóa thẻ, lấy mã QR của thẻ ảo (mã đổi sau mỗi 30 giây) và xem lịch sử chuyến đi. Mua vé và thanh toán, cùng với xin cấp thẻ vật lý, đã được thiết kế nhưng chưa xây dựng.

Một số hành khách được miễn hoặc giảm giá vé theo đối tượng. Người cao tuổi từ đủ 60 tuổi, trẻ em dưới 6 tuổi, người khuyết tật, người có công và nhân khẩu thuộc hộ nghèo được đi miễn phí. Học sinh, sinh viên và công nhân khu công nghiệp được hỗ trợ giá vé tháng. Đối tượng ưu tiên không phải vai trò phân quyền. Hành khách nộp giấy tờ chứng minh, ví dụ thẻ sinh viên hoặc giấy xác nhận khuyết tật, và nhân viên hỗ trợ có quyền xem xét hồ sơ đó.

Nhân viên quầy và ga làm việc tại đơn vị vận hành. Họ nạp ví và bán vé tại quầy, đồng thời ghi lượt quẹt tại cổng soát vé. Việc bán vé lượt tại quầy chưa được chốt có làm trong đợt này hay không (câu hỏi Q11 trong tài liệu phạm vi).

Kế toán nhà vận hành xem sao kê và đối soát của đơn vị mình, rồi xác nhận hoặc từ chối sao kê đó. Khi từ chối, kế toán phải đính kèm ít nhất một tệp làm căn cứ. Kế toán không thấy sao kê của đơn vị khác.

Trung tâm QL&ĐH có hai vai trò trong bù trừ doanh thu. Người lập kỳ chạy tính bù trừ và trình duyệt. Người duyệt cấp 1 thẩm định kỳ rồi duyệt hoặc từ chối. Một người không được giữ cả hai vai trò, và người lập kỳ không tự duyệt kỳ do mình lập.

Sở Giao thông Vận tải duyệt cấp 2 theo chuyên ngành và giám sát hoạt động bù trừ. Chỉ vai trò này có quyền quản lý chính sách giá vé (FAREPOLICY:MANAGE), và đây là quyền nhạy cảm.

Sở Tài chính có hai vai trò. FINANCE_VIEWER xem kỳ và trợ giá. FINANCE_APPROVER cùng duyệt cấp 2, nhưng chỉ khi kỳ có trợ giá. Khi đó hai Sở duyệt độc lập, ai duyệt trước cũng được.

Quản trị tài khoản gồm hai vai trò. SYS_ADMIN tạo tài khoản nhân viên ở mọi tổ chức và cấp vai trò ORG_ADMIN. ORG_ADMIN chỉ tạo tài khoản và gán vai trò trong tổ chức của mình. Cả hai đều không có quyền duyệt tiền.

Hỗ trợ khách hàng xem xét minh chứng xin ưu tiên và xác minh danh tính của hành khách, và chỉ thấy các trường dữ liệu cá nhân được phép. Xử lý khiếu nại đã được thiết kế nhưng chưa xây dựng. Kiểm toán chỉ đọc nhật ký kiểm toán. Phần kiểm toán đầy đủ đã được thiết kế nhưng chưa xây dựng.

Phân quyền trong UniPass theo mô hình phân quyền theo vai trò RBAC (Role-Based Access Control): quyền gắn với vai trò, còn vai trò gắn với người dùng theo tổ chức và theo thời hạn. Một người có thể giữ nhiều vai trò, trừ cặp CLEARING_OPERATOR và CLEARING_APPROVER, vì hệ thống không cho một người vừa lập vừa duyệt cùng một kỳ.
