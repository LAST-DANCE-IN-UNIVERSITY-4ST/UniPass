Use case quản lý kỳ quyết toán

Chức năng này do người lập kỳ thực hiện: tạo kỳ cho một tháng, tính kỳ và tính lại kỳ. Khi tính kỳ, hệ thống cần số liệu của hai phân hệ khác trong UniPass, nên hai phân hệ này là tác nhân hệ thống của biểu đồ. Phân hệ Thu (Collect) lo phần tiền vào: giá, ví, thẻ, vé và việc chia giá vé thời gian cho từng tuyến. Từ đó phân hệ Thu cung cấp các cửa sổ phân bổ vé thời gian. Phân hệ Đo (Measure) lo việc ghi lại ai đã đi đâu, bao xa: tuyến, điểm dừng, lần quẹt thẻ và chuyến đi. Từ đó phân hệ Đo cung cấp cước vé lượt theo tổ chức, tuyến và ngày vận hành. Phân hệ Đo không tính tiền và không ghi sổ cái. Use case Quản lý kỳ quyết toán có ba use case mở rộng là Tạo kỳ tháng, Tính lại kỳ và Tính kỳ, mỗi use case do người lập kỳ chọn khi cần. Use case Tính kỳ luôn gọi hai use case Đọc phân bổ vé thời gian và Đọc cước vé lượt, vì không có hai nguồn này thì kỳ không có số để tính. Các trường hợp tháng đã có kỳ, kỳ không ở trạng thái nháp hay phân bổ đổi giữa lúc tính được ghi trong luồng ngoại lệ của các bảng kịch bản.

Hình 2.4. Biểu đồ use case chi tiết chức năng quản lý kỳ quyết toán

Bảng 2.8. Kịch bản use case tạo kỳ tháng

| Tên use case | Tạo kỳ tháng |
|---|---|
| Mô tả | Cho phép người lập kỳ mở một kỳ quyết toán mới cho một tháng. |
| Tác nhân | Người lập kỳ. |
| Tiền điều kiện | Người lập kỳ đã đăng nhập và có quyền chạy kỳ. |
| Hậu điều kiện | Hệ thống có một kỳ ở trạng thái nháp, mang mã kỳ theo mẫu CLR, ngày đầu tháng và số thứ tự, ví dụ CLR-20261001-001 cho tháng 10/2026. |
| Luồng sự kiện chính | 1. Người lập kỳ chọn tháng cần tạo rồi bấm Mở kỳ.<br>2. Hệ thống kiểm tra tháng hợp lệ và tháng đó chưa có kỳ thường nào còn hiệu lực.<br>3. Hệ thống ghi một kỳ ở trạng thái nháp và hiển thị mã kỳ. |
| Luồng ngoại lệ | 2.1. Tháng đã có một kỳ thường chưa bị hủy.<br>2.2. Hệ thống từ chối và không tạo kỳ mới. Mỗi tháng chỉ có một kỳ thường còn hiệu lực. |

Bảng 2.9. Kịch bản use case tính kỳ

| Tên use case | Tính kỳ |
|---|---|
| Mô tả | Cho phép người lập kỳ tính doanh thu của kỳ: dòng kỳ theo tuyến, sao kê nháp cho từng tổ chức bên quyết toán và mã băm của dữ liệu đầu vào. |
| Tác nhân | Người lập kỳ, chỉ người đã tạo kỳ đó. Tác nhân hệ thống: Phân hệ Thu, Phân hệ Đo. |
| Tiền điều kiện | Kỳ đang ở trạng thái nháp. |
| Hậu điều kiện | Kỳ ở trạng thái đã tính. Mỗi tổ chức bên quyết toán có một sao kê nháp, kể cả khi mọi số bằng 0. Các phân bổ vé thời gian đã được đánh dấu là thuộc kỳ này. |
| Luồng sự kiện chính | 1. Người lập kỳ bấm Tính kỳ.<br>2. Hệ thống khóa kỳ, kiểm tra người gọi là người tạo kỳ và kỳ đang nháp.<br>3. Hệ thống đọc các cửa sổ phân bổ của kỳ từ phân hệ Thu (use case Đọc phân bổ vé thời gian) và cước vé lượt trong kỳ từ phân hệ Đo (use case Đọc cước vé lượt).<br>4. Hệ thống tạo các dòng kỳ, sao kê của từng tổ chức và tổng của kỳ.<br>5. Hệ thống ghi các sao kê nháp, rồi các dòng kỳ.<br>6. Hệ thống tính mã băm của dữ liệu đầu vào, ghi tổng kỳ, mã băm và chuyển kỳ sang trạng thái đã tính.<br>7. Hệ thống đánh dấu các phân bổ đã được kỳ nhận. |
| Luồng ngoại lệ | 2.1. Không tìm thấy kỳ, hoặc người gọi không phải người tạo kỳ, hoặc kỳ không ở trạng thái nháp.<br>2.2. Hệ thống từ chối: báo không tìm thấy, không đủ quyền hoặc xung đột trạng thái tùy trường hợp.<br>7.1. Số phân bổ đánh dấu được ít hơn số cần, vì phân bổ vừa đổi.<br>7.2. Hệ thống hủy cả giao dịch. Kỳ vẫn ở trạng thái nháp, không còn sao kê hay dòng kỳ nào, và người lập kỳ tính lại.<br>4.1. Một cửa sổ phân bổ có tổng trọng số bằng 0.<br>4.2. Hệ thống ghi cửa sổ đó vào khoản chưa phân bổ và không sinh dòng kỳ. |

Bảng 2.10. Kịch bản use case tính lại kỳ

| Tên use case | Tính lại kỳ |
|---|---|
| Mô tả | Cho phép người lập kỳ tính lại một kỳ khi kỳ bị người duyệt từ chối hoặc khi có sao kê bị nhà vận hành từ chối. |
| Tác nhân | Người lập kỳ. |
| Tiền điều kiện | - Kỳ ở trạng thái bị từ chối, hoặc ở trạng thái đã tính và có ít nhất một sao kê bị từ chối.<br>- Người gọi là người tạo kỳ. |
| Hậu điều kiện | Kỳ ở trạng thái đã tính với phiên bản mới. Bộ sao kê và dòng kỳ của phiên bản cũ được giữ nguyên, chuyển sang trạng thái đã thay thế. Bộ sao kê mới ở trạng thái nháp, kế toán từng đơn vị phải xác nhận lại. |
| Luồng sự kiện chính | 1. Người lập kỳ bấm Tính lại.<br>2. Hệ thống tăng số phiên bản của kỳ.<br>3. Hệ thống chuyển bộ sao kê của phiên bản cũ sang trạng thái đã thay thế, không sửa số tiền, người xác nhận, thời điểm hay lý do.<br>4. Hệ thống tính lại các dòng kỳ và lập bộ sao kê nháp cho phiên bản mới.<br>5. Kỳ chuyển sang trạng thái đã tính. |
| Luồng ngoại lệ | 1.1. Kỳ đang chờ duyệt, đã duyệt cấp 1 hoặc đã duyệt.<br>1.2. Hệ thống từ chối với lỗi xung đột trạng thái vì kỳ chỉ được tính lại khi bị từ chối hoặc có sao kê bị từ chối.<br>1.3. Người gọi không phải người tạo kỳ.<br>1.4. Hệ thống từ chối vì không đủ quyền. |

Use case trình duyệt kỳ

Người lập kỳ trình một kỳ đã tính lên cho người duyệt. Use case Trình duyệt kỳ luôn gọi use case Kiểm tra mã băm dữ liệu đầu vào, vì hệ thống không trình một kỳ có dữ liệu đã khác lúc tính. Hai use case mở rộng là Sao kê chưa xác nhận và Dữ liệu đầu vào đã đổi. Mỗi use case chỉ chạy khi điều kiện của nó xảy ra, và Trình duyệt kỳ vẫn đủ nghĩa khi chúng không xảy ra.

Hình 2.5. Biểu đồ use case chi tiết chức năng trình duyệt kỳ

Bảng 2.11. Kịch bản use case trình duyệt kỳ

| Tên use case | Trình duyệt kỳ |
|---|---|
| Mô tả | Cho phép người lập kỳ chuyển một kỳ đã tính sang trạng thái chờ duyệt. |
| Tác nhân | Người lập kỳ. |
| Tiền điều kiện | - Kỳ ở trạng thái đã tính.<br>- Người gọi là người tạo kỳ. |
| Hậu điều kiện | Kỳ ở trạng thái chờ duyệt. Hệ thống ghi nhật ký của thao tác trình. |
| Luồng sự kiện chính | 1. Người lập kỳ bấm Trình duyệt.<br>2. Hệ thống kiểm tra người gửi là người đã tạo kỳ và kỳ đang ở trạng thái đã tính.<br>3. Hệ thống kiểm tra mọi sao kê của phiên bản hiện tại đã được xác nhận, kể cả sao kê hệ thống tự xác nhận.<br>4. Hệ thống tính lại mã băm của dữ liệu đầu vào và so với mã đã lưu (use case Kiểm tra mã băm dữ liệu đầu vào).<br>5. Hai mã khớp, hệ thống chuyển kỳ sang chờ duyệt và ghi nhật ký. |
| Luồng ngoại lệ | 3.1. Còn sao kê chưa được xác nhận hoặc bị từ chối (use case Sao kê chưa xác nhận).<br>3.2. Hệ thống từ chối với lỗi xung đột. Kỳ ở lại trạng thái đã tính cho đến khi mọi sao kê được xác nhận, hoặc người lập kỳ tính lại.<br>4.1. Mã băm khác mã đã lưu (use case Dữ liệu đầu vào đã đổi).<br>4.2. Hệ thống không trình và yêu cầu tính lại để tạo phiên bản mới. |

Use case xác nhận sao kê

Sao kê là bảng doanh thu của một tổ chức vận hành trong kỳ, chia theo tuyến và phương thức. Kế toán nhà vận hành xác nhận hoặc từ chối sao kê của đơn vị mình. Use case Xác nhận sao kê luôn gọi use case Xem sao kê theo tuyến, vì kế toán chỉ xác nhận sau khi xem số lượt lên, số km và số tiền của từng tuyến. Hai use case mở rộng là Từ chối sao kê và Tự xác nhận sao kê quá hạn. Use case Từ chối sao kê luôn gọi use case Đính kèm bằng chứng, vì một lần từ chối bắt buộc có ít nhất một tệp. Tiến trình tự xác nhận là tác nhân hệ thống, chỉ tham gia khi sao kê quá hạn.

Hình 2.6. Biểu đồ use case chi tiết chức năng xác nhận sao kê

Bảng 2.12. Kịch bản use case xác nhận sao kê

| Tên use case | Xác nhận sao kê |
|---|---|
| Mô tả | Cho phép kế toán nhà vận hành xác nhận sao kê doanh thu của đơn vị mình trong một kỳ. |
| Tác nhân | Kế toán nhà vận hành. |
| Tiền điều kiện | - Kế toán đã đăng nhập, thuộc đúng tổ chức của sao kê.<br>- Kỳ ở trạng thái đã tính, sao kê ở trạng thái nháp của phiên bản hiện tại. |
| Hậu điều kiện | Sao kê ở trạng thái đã xác nhận, ghi người xác nhận và thời điểm. Khi mọi sao kê của kỳ đã xác nhận, người lập kỳ trình duyệt được. |
| Luồng sự kiện chính | 1. Kế toán mở danh sách sao kê của kỳ và chọn sao kê của đơn vị mình.<br>2. Hệ thống hiển thị số lượt lên, tổng cự ly tính bằng km và số tiền theo từng tuyến, phương thức, kèm đồng hồ đếm ngược đến hạn tự xác nhận (use case Xem sao kê theo tuyến).<br>3. Kế toán bấm Xác nhận, có thể kèm tệp đính kèm.<br>4. Hệ thống chuyển sao kê sang đã xác nhận. |
| Luồng ngoại lệ | 1.1. Sao kê thuộc tổ chức khác với tổ chức của kế toán.<br>1.2. Hệ thống từ chối vì không đủ quyền.<br>3.1. Sao kê đã được xác nhận, đã bị từ chối hoặc đã được hệ thống tự xác nhận.<br>3.2. Hệ thống từ chối với lỗi xung đột. Sao kê đã xác nhận không xác nhận hay từ chối lại được.<br>3.3. Kế toán chọn từ chối (use case Từ chối sao kê, xem Bảng 2.13).<br>3.4. Sao kê quá 5 ngày không có trả lời (use case Tự xác nhận sao kê quá hạn, xem Bảng 2.14). |

Bảng 2.13. Kịch bản use case từ chối sao kê

| Tên use case | Từ chối sao kê |
|---|---|
| Mô tả | Cho phép kế toán nhà vận hành từ chối sao kê khi số liệu không đúng, kèm lý do và tệp bằng chứng. |
| Tác nhân | Kế toán nhà vận hành. |
| Tiền điều kiện | Như use case Xác nhận sao kê. |
| Hậu điều kiện | Sao kê ở trạng thái bị từ chối, kỳ giữ nguyên trạng thái đã tính và chưa trình duyệt được. Người lập kỳ phải tính lại. |
| Luồng sự kiện chính | 1. Kế toán bấm Từ chối và nhập lý do.<br>2. Kế toán tải lên ít nhất một tệp bằng chứng (use case Đính kèm bằng chứng).<br>3. Hệ thống kiểm tra loại tệp, dung lượng và số tệp.<br>4. Hệ thống ghi quyết định từ chối cùng lý do, chuyển sao kê sang bị từ chối. |
| Luồng ngoại lệ | 1.1. Kế toán không nhập lý do, hoặc không có tệp nào.<br>1.2. Hệ thống từ chối yêu cầu.<br>3.1. Tệp không thuộc các loại PDF, DOCX, XLSX, CSV, PNG, JPG, hoặc lớn hơn 5 MB, hoặc đã đủ 5 tệp.<br>3.2. Hệ thống từ chối tệp đó.<br>4.1. Sao kê không còn ở trạng thái nháp.<br>4.2. Hệ thống từ chối với lỗi xung đột. |

Bảng 2.14. Kịch bản use case tự xác nhận sao kê quá hạn

| Tên use case | Tự xác nhận sao kê quá hạn |
|---|---|
| Mô tả | Hệ thống tự xác nhận sao kê mà đơn vị vận hành không trả lời sau 5 ngày, để kỳ không bị chặn mãi. |
| Tác nhân | Tiến trình tự xác nhận. |
| Tiền điều kiện | Sao kê ở trạng thái nháp của phiên bản hiện tại, thuộc kỳ đã tính, và đã quá 5 ngày theo lịch kể từ lúc tính kỳ. |
| Hậu điều kiện | Sao kê ở trạng thái tự xác nhận, người xác nhận là tài khoản hệ thống kèm lý do. Sao kê này tính như đã xác nhận khi trình duyệt. Đơn vị không xác nhận hay từ chối lại được. |
| Luồng sự kiện chính | 1. Tiến trình chạy theo chu kỳ cấu hình và tìm các sao kê chờ xác nhận đã quá hạn.<br>2. Với mỗi sao kê quá hạn, hệ thống chuyển sang tự xác nhận trong một giao dịch riêng, ghi tài khoản hệ thống là người xác nhận. |
| Luồng ngoại lệ | 2.1. Kế toán trả lời đúng lúc hệ thống tự xác nhận.<br>2.2. Bên ghi sau nhận lỗi xung đột và không mất dữ liệu.<br>2.3. Một sao kê gặp lỗi.<br>2.4. Các sao kê khác không bị ảnh hưởng, lượt quét sau thử lại. |

Use case duyệt kỳ

Kỳ phải qua hai cấp duyệt: cán bộ Trung tâm Quản lý và Điều hành duyệt cấp 1, cán bộ Sở Giao thông Vận tải duyệt cấp 2, và cán bộ Sở Tài chính cùng duyệt cấp 2 khi kỳ có trợ giá. Người duyệt là tác nhân cha của ba loại cán bộ này. Use case Duyệt kỳ luôn gọi ba use case: Xem chi tiết kỳ, vì màn duyệt hiện nội dung kỳ để người duyệt đọc trước khi quyết định; Kiểm tra mã băm dữ liệu đầu vào; và Kiểm tra quyền theo cấu hình người duyệt. Hai use case mở rộng là Từ chối kỳ và Kỳ tự bị từ chối vì dữ liệu đổi. Use case Từ chối kỳ luôn gọi use case Đính kèm bằng chứng.

Hình 2.7. Biểu đồ use case chi tiết chức năng duyệt kỳ

Bảng 2.15. Kịch bản use case duyệt kỳ

| Tên use case | Duyệt kỳ |
|---|---|
| Mô tả | Cho phép người duyệt phê duyệt một kỳ ở cấp 1 hoặc cấp 2. Kỳ đạt trạng thái đã duyệt khi đủ mọi dòng cấu hình của cả hai cấp, và từ đó số của kỳ không sửa được. |
| Tác nhân | Người duyệt (cán bộ Trung tâm QL&ĐH, cán bộ Sở GTVT, cán bộ Sở Tài chính). |
| Tiền điều kiện | - Kỳ đang chờ duyệt (cấp 1), hoặc đã duyệt cấp 1 (cấp 2).<br>- Người duyệt có đúng vai trò và thuộc đúng loại tổ chức mà dòng cấu hình yêu cầu.<br>- Người duyệt không phải người lập kỳ. |
| Hậu điều kiện | Hệ thống ghi một lượt duyệt kèm phiên bản. Khi mọi dòng cấp 1 đã duyệt, kỳ chuyển sang đã duyệt cấp 1. Khi mọi dòng cấp 2 đã duyệt, kỳ chuyển sang đã duyệt. |
| Luồng sự kiện chính | 1. Người duyệt mở kỳ từ việc chờ và đọc chi tiết kỳ: các dòng kỳ, sao kê, lịch sử duyệt (use case Xem chi tiết kỳ).<br>2. Người duyệt bấm Duyệt, có thể nhập ghi chú.<br>3. Hệ thống kiểm tra người duyệt không phải người lập kỳ.<br>4. Hệ thống kiểm tra kỳ đang chờ duyệt.<br>5. Hệ thống tính lại mã băm dữ liệu đầu vào (use case Kiểm tra mã băm dữ liệu đầu vào).<br>6. Hệ thống kiểm tra người duyệt chưa quyết định lần nào ở phiên bản này, rồi khớp vai trò và tổ chức của người đó với các dòng cấu hình (use case Kiểm tra quyền theo cấu hình người duyệt).<br>7. Hệ thống ghi lượt duyệt.<br>8. Hệ thống kiểm tra cấp hiện tại đã đủ chưa và chuyển trạng thái của kỳ tương ứng. |
| Luồng ngoại lệ | 3.1. Người duyệt chính là người lập kỳ, hoặc đã có một lượt duyệt của chính người đó ở phiên bản này.<br>3.2. Hệ thống từ chối. Mọi người duyệt trong cùng một phiên bản phải là những người khác nhau.<br>6.1. Vai trò hoặc loại tổ chức của người duyệt không khớp dòng cấu hình nào.<br>6.2. Hệ thống từ chối, dù người đó có quyền duyệt nói chung.<br>8.1. Kỳ có trợ giá và mới một Sở duyệt, hoặc cấp 2 chưa đủ các dòng áp dụng.<br>8.2. Kỳ giữ trạng thái đã duyệt cấp 1 và chờ người còn lại.<br>5.1. Mã băm khác mã đã lưu (use case Kỳ tự bị từ chối vì dữ liệu đổi).<br>5.2. Hệ thống chuyển kỳ sang bị từ chối với lý do dữ liệu đầu vào đã đổi, trả lỗi xung đột và không ghi lượt duyệt. |

Bảng 2.16. Kịch bản use case từ chối kỳ

| Tên use case | Từ chối kỳ |
|---|---|
| Mô tả | Cho phép người duyệt từ chối một kỳ khi số liệu chưa đạt, kèm lý do và tệp bằng chứng. |
| Tác nhân | Người duyệt. |
| Tiền điều kiện | Như use case Duyệt kỳ. |
| Hậu điều kiện | Kỳ ở trạng thái bị từ chối. Người lập kỳ phải tính lại, kế toán xác nhận lại sao kê mới rồi kỳ được duyệt lại từ cấp 1. Không trình lại cùng phiên bản. |
| Luồng sự kiện chính | 1. Người duyệt tải lên ít nhất một tệp bằng chứng (use case Đính kèm bằng chứng). Hệ thống lưu tệp ở trạng thái chờ quyết định.<br>2. Người duyệt bấm Từ chối kèm lý do.<br>3. Hệ thống ghi lượt từ chối, gắn các tệp chờ vào lượt đó và chuyển kỳ sang bị từ chối. |
| Luồng ngoại lệ | 2.1. Chưa có tệp bằng chứng nào.<br>2.2. Hệ thống từ chối yêu cầu, kỳ vẫn chờ duyệt.<br>2.3. Người duyệt không nhập lý do.<br>2.4. Hệ thống từ chối yêu cầu.<br>1.1. Tệp sai loại, quá 5 MB hoặc quá 5 tệp.<br>1.2. Hệ thống từ chối tệp đó. |

Use case xem kỳ quyết toán

Người lập kỳ, kế toán nhà vận hành và người duyệt cùng xem kỳ, nhưng mỗi người thấy một phạm vi khác nhau. Use case Xem kỳ quyết toán luôn gọi use case Lọc theo phạm vi người xem. Hai use case mở rộng là So sánh phiên bản và Xem lịch sử duyệt.

Hình 2.8. Biểu đồ use case chi tiết chức năng xem kỳ quyết toán

Bảng 2.17. Kịch bản use case xem kỳ quyết toán

| Tên use case | Xem kỳ quyết toán |
|---|---|
| Mô tả | Cho phép người dùng nội bộ xem danh sách kỳ và chi tiết một kỳ, trong phạm vi quyền của mình. |
| Tác nhân | Người lập kỳ, kế toán nhà vận hành, người duyệt. |
| Tiền điều kiện | Người dùng đã đăng nhập và có quyền đọc kỳ. |
| Hậu điều kiện | Người dùng thấy đúng dữ liệu trong phạm vi của mình. Thao tác chỉ đọc, không đổi dữ liệu. |
| Luồng sự kiện chính | 1. Người dùng mở danh sách kỳ, mới nhất trước, rồi chọn một kỳ.<br>2. Hệ thống lọc dữ liệu theo phạm vi của người xem (use case Lọc theo phạm vi người xem). Người có phạm vi toàn bộ thấy kỳ đầy đủ.<br>3. Hệ thống hiển thị đầu kỳ, các sao kê của phiên bản hiện tại và các dòng của kỳ. |
| Luồng ngoại lệ | 2.1. Người xem là kế toán nhà vận hành.<br>2.2. Hệ thống chỉ hiển thị đầu kỳ, không có tổng tiền, mã băm đầu vào, người lập và ghi chú, cùng sao kê và dòng của đơn vị mình. Danh sách chỉ gồm kỳ có sao kê của đơn vị mình, kỳ khác báo không tìm thấy.<br>3.1. Kỳ đã có từ phiên bản thứ hai và người dùng bấm So sánh phiên bản.<br>3.2. Hệ thống so phiên bản hiện tại với phiên bản liền trước, nêu số tiền của từng tổ chức, tuyến, loại doanh thu ở mỗi phiên bản và chênh lệch. Kế toán chỉ thấy đơn vị mình.<br>3.3. Người dùng bấm Xem lịch sử duyệt.<br>3.4. Hệ thống hiển thị các lượt duyệt kèm quyết định, thời điểm, ghi chú và tệp đính kèm có thể tải về. |

Bảng 2.18. Kịch bản use case xem việc chờ

| Tên use case | Xem việc chờ |
|---|---|
| Mô tả | Cho phép mỗi người dùng nội bộ thấy các việc đang chờ mình xử lý, theo quyền của mình. Use case này không có biểu đồ chi tiết riêng, chỉ có trong biểu đồ tổng quan. |
| Tác nhân | Người lập kỳ, kế toán nhà vận hành, người duyệt. |
| Tiền điều kiện | Người dùng đã đăng nhập và có ít nhất một trong các quyền chạy kỳ, xác nhận sao kê hoặc duyệt kỳ. |
| Hậu điều kiện | Người dùng thấy danh sách việc chờ. Thao tác chỉ đọc, hệ thống không gửi thư hay tin nhắn. |
| Luồng sự kiện chính | 1. Người dùng mở trang đầu của vai trò mình.<br>2. Hệ thống trả danh sách việc theo quyền, mới nhất trước: kế toán thấy sao kê của đơn vị mình cần trả lời kèm hạn, người lập kỳ thấy kỳ cần tính, tính lại hoặc trình duyệt, người duyệt thấy kỳ chờ đúng cấp của mình và các sao kê do hệ thống tự xác nhận.<br>3. Người dùng bấm một việc để vào màn hình xử lý tương ứng. |
| Luồng ngoại lệ | 2.1. Không có việc nào đang chờ.<br>2.2. Hệ thống hiển thị thông báo không có việc nào đang chờ.<br>2.3. Hệ thống không tải được danh sách.<br>2.4. Màn hình hiển thị lỗi và nút thử lại. |
