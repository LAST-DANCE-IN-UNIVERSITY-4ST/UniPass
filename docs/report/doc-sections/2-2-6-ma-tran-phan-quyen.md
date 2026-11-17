UniPass phân quyền theo vai trò (RBAC). Mỗi quyền cho phép làm một việc, như duyệt kỳ bù trừ hay nạp ví. Mỗi vai trò gồm một số quyền, và mỗi tài khoản nhận một hoặc nhiều vai trò. Ở mỗi yêu cầu, máy chủ đọc quyền của tài khoản đang đăng nhập và từ chối nếu thiếu quyền cần có. Hệ thống có 12 vai trò và 21 quyền, được nạp sẵn vào cơ sở dữ liệu bằng các tệp migration.

Mỗi vai trò còn có một phạm vi dữ liệu. Phạm vi toàn hệ thống xem được dữ liệu của mọi đơn vị. Phạm vi đơn vị chỉ xem dữ liệu của đơn vị mình công tác. Phạm vi cá nhân chỉ xem dữ liệu của chính tài khoản đó và chỉ dành cho hành khách. Quyền cho biết người dùng được làm việc gì, còn phạm vi cho biết người đó thấy những dòng dữ liệu nào.

Ba bảng dưới đây liệt kê quyền của từng vai trò. Mỗi dòng là một chức năng mà quyền cho phép. Hai bảng đầu là quyền nghiệp vụ, chia theo nhóm vai trò để mỗi bảng đủ rộng. Bảng thứ nhất dành cho hành khách, đơn vị vận hành, chăm sóc khách hàng và kiểm toán. Bảng thứ hai dành cho các vai trò lập và duyệt bù trừ. Bảng thứ ba là quyền quản trị tài khoản nhân viên. Dấu ✔ nghĩa là vai trò có quyền trên toàn bộ dữ liệu trong phạm vi của mình. Chữ "đơn vị" nghĩa là có quyền nhưng chỉ trên dữ liệu của đơn vị mình. Chữ "của mình" nghĩa là chỉ trên dữ liệu của chính hành khách. "Cấp 1" và "cấp 2" là cấp duyệt mà vai trò được tính. Bốn quyền nhạy cảm có ghi chú "nhạy cảm" ở cột chức năng.

Bảng 2.3. Ma trận phân quyền của hành khách, đơn vị vận hành, hỗ trợ và kiểm toán

| STT | Chức năng | Hành khách | NV quầy/ga | Kế toán NVH | CSKH | Kiểm toán |
|---|---|---|---|---|---|---|
| 1 | Mua vé | ✔ | ✔ | | | |
| 2 | Bán vé tại quầy | | ✔ | | | |
| 3 | Nạp ví | ✔ | ✔ | | | |
| 4 | Ghi lượt quẹt tại cổng | | ✔ | | | |
| 5 | Xem chuyến đi của mình | của mình | | | | |
| 6 | Xem chuyến đi | | | đơn vị | ✔ | ✔ |
| 7 | Xem xét minh chứng ưu tiên | | | | ✔ | |
| 8 | Xác minh danh tính | | | | ✔ | |
| 9 | Xử lý khiếu nại | | | | ✔ | |
| 10 | Xem kỳ và sao kê | | | đơn vị | | ✔ |
| 11 | Xác nhận hoặc từ chối sao kê | | | đơn vị | | |
| 12 | Xem cảnh báo gian lận (nhạy cảm) | | | | ✔ | ✔ |
| 13 | Đọc nhật ký kiểm toán | | | | | ✔ |

Bảng 2.4. Ma trận phân quyền của các vai trò lập và duyệt bù trừ

| STT | Chức năng | Lập kỳ (QL&ĐH) | Duyệt cấp 1 (QL&ĐH) | Sở GTVT | Sở TC (xem) | Sở TC (duyệt) |
|---|---|---|---|---|---|---|
| 1 | Xem chuyến đi | ✔ | ✔ | ✔ | | |
| 2 | Xem kỳ và sao kê | ✔ | ✔ | ✔ | ✔ | ✔ |
| 3 | Lập kỳ bù trừ | ✔ | | | | |
| 4 | Hủy kỳ bù trừ (nhạy cảm) | ✔ | | | | |
| 5 | Duyệt kỳ (nhạy cảm) | | cấp 1 | cấp 2 | | cấp 2 |
| 6 | Quản lý chính sách giá (nhạy cảm) | | | ✔ | | |
| 7 | Xem cảnh báo gian lận (nhạy cảm) | | ✔ | ✔ | | |

Bảng 2.5. Ma trận phân quyền quản trị tài khoản nhân viên

| STT | Chức năng | Quản trị hệ thống | Quản trị tổ chức |
|---|---|---|---|
| 1 | Xem nhân viên | ✔ | đơn vị |
| 2 | Tạo nhân viên | ✔ | đơn vị |
| 3 | Sửa, khóa, mở, đặt mật khẩu tạm | ✔ | đơn vị |
| 4 | Gán và thu hồi vai trò | ✔ | đơn vị |

Một số quy tắc trong ba bảng không thấy ngay từ các ô, và được giải thích dưới đây.

Người lập kỳ không tự duyệt kỳ của mình. Người lập kỳ là tài khoản đã lập một kỳ bù trừ. Khi chính tài khoản đó duyệt hoặc từ chối kỳ vừa lập, hệ thống từ chối, kể cả khi tài khoản có quyền duyệt. Vì vậy hai vai trò lập kỳ và duyệt cấp 1 được thiết kế xung đột, và một người không giữ cả hai. Quy tắc này nằm trực tiếp trong mã chứ chưa lưu thành bảng dữ liệu riêng trong giai đoạn này.

Duyệt kỳ có hai cấp. Cấp nào cần vai trò nào do chính sách duyệt quyết định, không do quyền. Cấp 1 do Trung tâm Quản lý và Điều hành duyệt. Cấp 2 do Sở Giao thông Vận tải duyệt, và thêm Sở Tài chính khi kỳ có trợ giá. Ba vai trò này cùng có quyền duyệt kỳ. Quyền chỉ cho phép gọi chức năng duyệt, còn việc người đó được tính ở cấp nào do kỳ đang ở trạng thái nào và do chính sách duyệt.

Bốn quyền được đánh dấu nhạy cảm: duyệt kỳ, hủy kỳ, quản lý chính sách giá và xem cảnh báo gian lận. Quyền hủy kỳ chỉ nằm ở người lập kỳ.

Quản trị hệ thống và quản trị tổ chức không có quyền nào về tiền. Hai vai trò này chỉ có bốn quyền quản trị tài khoản, nên người tạo và gán vai trò cho nhân viên không thể tự duyệt một kỳ bù trừ. Quản trị tổ chức chỉ tạo và gán vai trò cho nhân viên cùng đơn vị. Quyền xem xét hồ sơ ưu tiên và quyền xác minh danh tính chỉ thuộc vai trò hỗ trợ khách hàng.

Kế toán nhà vận hành chỉ thấy phần của đơn vị mình. Khi đọc một kỳ bù trừ, kế toán nhận phần đầu kỳ, không có tổng tiền, mã băm đầu vào, người lập hay ghi chú, và chỉ thấy sao kê và dòng thuộc đơn vị mình. Kỳ không có sao kê của đơn vị đó thì hệ thống trả về không tìm thấy. Chỉ vai trò này mới xác nhận hoặc từ chối được sao kê.

Sở Tài chính có hai vai trò. Vai trò xem chỉ có quyền xem kỳ và sao kê, để theo dõi trợ giá. Vai trò duyệt có thêm quyền duyệt, và chỉ được tính ở cấp 2 khi kỳ có trợ giá.

Hành khách không có quyền nào của nhân viên. Hành khách không xem được cảnh báo gian lận hay chuyến đi của người khác, và không có quyền nào về bù trừ. Hành khách chỉ xem được chuyến của chính mình.

Hai nhóm chủ thể không đi qua ma trận này. Thiết bị soát vé xác thực bằng khóa riêng của từng thiết bị, và đối tác thanh toán dùng tài khoản dịch vụ. Cả hai không có vai trò người dùng.

Quyền xử lý khiếu nại đã được nạp vào cơ sở dữ liệu, nhưng phân hệ khiếu nại đã thiết kế, chưa xây dựng.
