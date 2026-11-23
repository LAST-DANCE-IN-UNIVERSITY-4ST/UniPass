UniPass phân quyền theo vai trò (RBAC). Quyền gắn với vai trò, vai trò gắn với tài khoản nhân viên hoặc hành khách. Mỗi quyền là một mã dạng `TÀI_NGUYÊN:HÀNH_ĐỘNG`, ví dụ `SETTLEMENT:APPROVE`. Khi một API được gọi, backend đọc các quyền của tài khoản đang đăng nhập và từ chối nếu thiếu quyền cần có. Hệ thống có 12 vai trò và 21 quyền, được nạp vào cơ sở dữ liệu bằng các migration. Vai trò cuối cùng, `FINANCE_APPROVER`, được thêm sau cùng ngày 30/10/2026.

Mỗi vai trò còn có một phạm vi dữ liệu. Phạm vi `ALL` xem được dữ liệu toàn hệ thống. Phạm vi `OWN_ORGANIZATION` chỉ xem dữ liệu của đơn vị mình công tác. Phạm vi `OWN_RECORDS` chỉ xem dữ liệu của chính tài khoản đó, và chỉ dành cho hành khách. Quyền cho biết người dùng được làm việc gì, còn phạm vi cho biết người đó thấy những dòng dữ liệu nào.

Ba bảng dưới đây liệt kê quyền của từng vai trò. Mỗi dòng là một quyền, ghi theo chức năng mà quyền cho phép. Hai bảng đầu là quyền nghiệp vụ, chia theo nhóm vai trò để mỗi bảng đủ rộng: bảng thứ nhất cho hành khách, đơn vị vận hành, chăm sóc khách hàng và kiểm toán, bảng thứ hai cho các vai trò lập và duyệt bù trừ. Bảng thứ ba là quyền quản trị tài khoản nhân viên. Dấu ✔ nghĩa là vai trò có quyền trên toàn bộ dữ liệu trong phạm vi của mình. Chữ "đơn vị" nghĩa là có quyền nhưng chỉ trên dữ liệu của đơn vị mình. Chữ "của mình" nghĩa là chỉ trên dữ liệu của chính hành khách. "Cấp 1" và "cấp 2" là cấp duyệt mà vai trò được tính. Bốn quyền nhạy cảm (cờ `IsSensitive` trong bảng quyền) có ghi chú "nhạy cảm" ở cột chức năng.

Bảng 3.24. Ma trận phân quyền của hành khách, đơn vị vận hành, hỗ trợ và kiểm toán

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

Bảng 3.25. Ma trận phân quyền của các vai trò lập và duyệt bù trừ

| STT | Chức năng | Lập kỳ (QL&ĐH) | Duyệt cấp 1 (QL&ĐH) | Sở GTVT | Sở TC (xem) | Sở TC (duyệt) |
|---|---|---|---|---|---|---|
| 1 | Xem chuyến đi | ✔ | ✔ | ✔ | | |
| 2 | Xem kỳ và sao kê | ✔ | ✔ | ✔ | ✔ | ✔ |
| 3 | Lập kỳ bù trừ | ✔ | | | | |
| 4 | Hủy kỳ bù trừ (nhạy cảm) | ✔ | | | | |
| 5 | Duyệt kỳ (nhạy cảm) | | cấp 1 | cấp 2 | | cấp 2 |
| 6 | Quản lý chính sách giá (nhạy cảm) | | | ✔ | | |
| 7 | Xem cảnh báo gian lận (nhạy cảm) | | ✔ | ✔ | | |

Bảng 3.26. Ma trận phân quyền quản trị tài khoản nhân viên

| STT | Chức năng | Quản trị hệ thống | Quản trị tổ chức |
|---|---|---|---|
| 1 | Xem nhân viên | ✔ | đơn vị |
| 2 | Tạo nhân viên | ✔ | đơn vị |
| 3 | Sửa, khóa, mở, đặt mật khẩu tạm | ✔ | đơn vị |
| 4 | Gán và thu hồi vai trò | ✔ | đơn vị |

Một số quy tắc trong ba bảng không thấy ngay từ các ô, và được giải thích dưới đây.

Người lập kỳ không tự duyệt kỳ của mình. Người lập kỳ (maker) là tài khoản gọi lập kỳ bù trừ, có quyền `SETTLEMENT:RUN`. Khi tài khoản đó gọi duyệt hoặc từ chối cùng kỳ, API trả mã lỗi `MAKER_CANNOT_APPROVE` (HTTP 422), kể cả khi tài khoản có quyền duyệt. Vì vậy `CLEARING_OPERATOR` và `CLEARING_APPROVER` được thiết kế xung đột: một người không giữ cả hai vai trò. Quy tắc xung đột vai trò được viết cứng trong service, không lưu thành bảng `tblRoleConflict` (bảng này chỉ giữ trên giấy trong giai đoạn P0).

Duyệt kỳ có hai cấp, và cấp nào cần vai trò nào do bảng chính sách duyệt quyết định, không do quyền. Cấp 1 do Trung tâm Quản lý và Điều hành duyệt (`CLEARING_APPROVER`). Cấp 2 do Sở Giao thông Vận tải duyệt (`REGULATOR_APPROVER`), và thêm Sở Tài chính (`FINANCE_APPROVER`) khi kỳ có trợ giá. Cả ba vai trò cùng giữ quyền `SETTLEMENT:APPROVE`. Riêng `FINANCE_APPROVER` chỉ được tính khi kỳ có trợ giá. Quyền này cho phép gọi API duyệt, còn việc người đó được tính ở cấp nào do kỳ đang ở trạng thái nào và do chính sách duyệt.

Bốn quyền được đánh dấu nhạy cảm: duyệt kỳ, hủy kỳ, quản lý chính sách giá và xem cảnh báo gian lận. Quyền hủy kỳ (`SETTLEMENT:VOID`) chỉ nằm ở người lập kỳ.

Quản trị hệ thống và quản trị tổ chức không có quyền nào về tiền. Hai vai trò này chỉ có bốn quyền quản trị tài khoản, nên người tạo và gán vai trò cho nhân viên không thể tự duyệt một kỳ bù trừ. Quản trị tổ chức chỉ tạo và gán vai trò cho nhân viên cùng đơn vị. Quyền xem xét minh chứng ưu tiên từng được cấp cho `SYS_ADMIN` rồi bị thu hồi ở migration V32, nên hiện chỉ `SUPPORT_AGENT` giữ quyền này. Quyền xác minh danh tính (`IDENTITY:REVIEW`) cũng chuyển từ nhân viên quầy sang `SUPPORT_AGENT` ở migration V41.

Kế toán nhà vận hành chỉ thấy phần của đơn vị mình. Khi đọc một kỳ bù trừ, kế toán nhận phần đầu kỳ, không có tổng tiền, mã băm đầu vào, người lập hay ghi chú, và chỉ thấy sao kê và dòng thuộc đơn vị mình. Kỳ không có sao kê của đơn vị đó trả về 404. Chỉ vai trò này mới có quyền xác nhận hoặc từ chối sao kê.

Sở Tài chính có hai vai trò. `FINANCE_VIEWER` chỉ có quyền xem kỳ và sao kê, để theo dõi trợ giá. `FINANCE_APPROVER` có thêm quyền duyệt, và chỉ được tính ở cấp 2 khi kỳ có trợ giá.

Hành khách không có quyền nào của nhân viên. Hành khách không có `FRAUD:VIEW`, `RIDE:READ` hay quyền nào về bù trừ, chỉ xem được chuyến của chính mình qua `RIDE:READ_OWN`.

Hai nhóm chủ thể không đi qua ma trận này. Thiết bị soát vé xác thực bằng token riêng của từng thiết bị, và đối tác thanh toán dùng tài khoản dịch vụ. Cả hai không có vai trò người dùng.

Quyền xử lý khiếu nại (`DISPUTE:RESOLVE`) đã được nạp vào cơ sở dữ liệu, nhưng phân hệ khiếu nại đã thiết kế, chưa xây dựng.
