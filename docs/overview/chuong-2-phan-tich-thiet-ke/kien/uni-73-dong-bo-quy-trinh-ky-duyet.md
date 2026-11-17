Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-73
Nguồn tham chiếu: Đặc tả phần Bù trừ doanh thu, UP-CLR-30 đến UP-CLR-35 (docs/specs/kien/srs-08-bu-tru.md); Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md); Thiết kế dữ liệu doanh thu và bù trừ, mục 4.10, 4.14, 9 (docs/database/08-revenue-clearing.md)

# Chương 2 — Phân tích và thiết kế: đồng bộ quy trình lập kỳ, xác nhận sao kê và duyệt hai cấp

Chương này nêu yêu cầu, quy tắc có ví dụ số, luồng xử lý, dữ liệu thay đổi và điểm chưa chốt của chức năng.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-CLR-30 | Sao kê chờ xác nhận quá 5 ngày kể từ lúc kỳ được tính thì tự chuyển sang trạng thái tự xác nhận, do tài khoản hệ thống thực hiện, và được tính như đã xác nhận để trình duyệt | Hệ thống | [1] |
| UP-CLR-33 | Từ chối bắt buộc kèm ít nhất 1 tệp, xác nhận và duyệt kèm tệp tùy chọn | Kế toán nhà vận hành, người duyệt | [1] |
| UP-CLR-31 | So sánh số tiền theo tổ chức, tuyến và loại doanh thu giữa hai phiên bản, kèm chênh lệch | Người lập kỳ, người duyệt, kế toán nhà vận hành | [1] |
| UP-CLR-32 | Danh sách việc chờ theo quyền, chỉ đọc | Mọi vai trò | [1] |
| UP-CLR-34 | Xử lý trả lời cùng lúc bằng khóa lạc quan | Hệ thống, kế toán nhà vận hành | [1] |
| Đổi tên cơ quan | Sở Giao thông Vận tải thay Sở Xây dựng ở cấp duyệt thứ hai | Quản trị | [2] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Sao kê chờ xác nhận quá 5 ngày kể từ lúc kỳ được tính thì tự xác nhận [1]. Năm ngày đếm liên tục theo lịch, chưa loại ngày nghỉ và ngày lễ [3]. Mốc là lúc kỳ được tính, cũng là lúc bộ sao kê được sinh [1]. Số ngày và chu kỳ quét đọc từ cấu hình môi trường, không có giá trị mặc định trong mã [1].

Sao kê đã tự xác nhận không còn xác nhận hay từ chối lại được. Muốn sửa phải do người duyệt từ chối kỳ rồi tính lại [3]. Khi tính lại, bộ sao kê mới có hạn 5 ngày mới [1]. Sao kê tự xác nhận được tính như đã xác nhận khi trình duyệt, và thành trạng thái chốt khi kỳ được duyệt xong [1].

Bảng 2.2. Các trạng thái của sao kê và chuyển trạng thái

| Từ | Sang | Khi nào | Căn cứ |
|---|---|---|---|
| Chờ xác nhận | Đã xác nhận | Kế toán xác nhận | [4] |
| Chờ xác nhận | Tự xác nhận | Quá 5 ngày không trả lời | [1] |
| Chờ xác nhận | Bị từ chối | Từ chối kèm lý do và ít nhất 1 tệp | [1] |
| Đã xác nhận hoặc tự xác nhận | Chốt | Kỳ được duyệt xong | [1] |
| Chờ xác nhận, đã xác nhận, tự xác nhận hoặc bị từ chối | Mất hiệu lực | Kỳ được tính lại | [4] |

Về tệp đính kèm, hệ thống nhận PDF, DOCX, XLSX, CSV, PNG và JPG, loại tệp phải khớp đuôi tệp, tối đa 5 MB mỗi tệp và 5 tệp mỗi lần [1]. Tệp của người duyệt được tải trước khi quyết định, gắn vào lượt duyệt khi quyết định, sau đó không xóa và không thay [1]. Lượt tự từ chối của hệ thống vì dữ liệu đầu vào đổi không có tệp [1]. Kế toán nhà vận hành không xem được tệp của người duyệt [5]. Duyệt kỳ gắn mọi tệp chờ của người duyệt đó vào lượt duyệt [5].

Ví dụ về hạn xác nhận: kỳ được tính lúc 00:00 ngày 01/11, hạn là 00:00 ngày 06/11. Lúc 23:59 ngày 05/11 sao kê chưa quá hạn, lúc 00:00 ngày 06/11 đã quá hạn, vì đúng 5 ngày × 24 giờ là quá hạn [5][6].

Ví dụ về so sánh phiên bản: một tuyến có doanh thu chia theo tỷ trọng 100.000 đồng ở phiên bản trước và 120.000 đồng ở phiên bản sau thì chênh lệch là 120.000 trừ 100.000, bằng +20.000 đồng. Phép so sánh chỉ trừ số nguyên, không chia và không làm tròn [6].

## 2.3. Luồng xử lý

Luồng tự xác nhận:
1. Một tiến trình chạy định kỳ tìm các sao kê chờ xác nhận của kỳ đang ở trạng thái đã tính và đã quá hạn [1].
2. Với mỗi sao kê quá hạn, hệ thống chuyển sang tự xác nhận trong một giao dịch riêng, ghi tài khoản hệ thống là người xác nhận [1].
3. Nếu một sao kê lỗi thì các sao kê khác không bị ảnh hưởng, lượt quét sau thử lại [1].
4. Nếu kế toán trả lời đúng lúc đó, bên ghi sau nhận lỗi xung đột (mã 409) và không mất dữ liệu [1].

Luồng người duyệt từ chối kỳ:
1. Người duyệt tải tệp lên, hệ thống lưu tệp ở trạng thái chờ quyết định [1].
2. Người duyệt gửi quyết định từ chối kèm lý do [1].
3. Nếu chưa có tệp chờ thì hệ thống từ chối yêu cầu bằng lỗi 400 và kỳ vẫn chờ duyệt [6].
4. Nếu có tệp thì hệ thống ghi lượt từ chối và gắn các tệp chờ vào lượt đó [5].

Chức năng không có sơ đồ UC hay tuần tự riêng.

## 2.4. Dữ liệu liên quan

Sao kê thêm một trạng thái là tự xác nhận. Điều kiện về người xác nhận và thời điểm xác nhận áp dụng cho cả trạng thái này, và cơ chế khóa trạng thái cho phép chuyển từ tự xác nhận sang chốt [4].

Nơi lưu tệp đính kèm dùng chung cho sao kê và lượt duyệt. Một tệp thuộc đúng một chủ, là sao kê hoặc kỳ, và có thể gắn với một lượt duyệt. Loại tệp có độ dài tối đa 100 ký tự để chứa tên loại của DOCX và XLSX, và danh sách loại được phép thêm DOCX, XLSX, CSV. Tệp đã gắn vào lượt duyệt bị khóa, không sửa được [4].

Dữ liệu mẫu của tổ chức, vai trò và nhân viên đổi từ Sở Xây dựng sang Sở Giao thông Vận tải: mã tổ chức, tên, mã nhân viên và địa chỉ thư [2].

Không có bảng nào bị xóa, đổi tên hay chuyển [4]. Các thay đổi so với thiết kế gốc được ghi trong nhật ký thay đổi thiết kế của miền doanh thu và bù trừ [4].

Bảng 2.3. Thay đổi so với thiết kế gốc (04/11/2026)

| Đối tượng | Thay đổi | Lý do (lời người quyết định) | Phương án |
|---|---|---|---|
| Trạng thái sao kê | Thêm giá trị tự xác nhận; sửa điều kiện kiểm tra và cơ chế khóa | "Đồng ý" | Thêm giá trị [2] |
| Nơi lưu tệp đính kèm | Cho phép tệp không thuộc sao kê; thêm liên kết tới kỳ và lượt duyệt; nới độ dài loại tệp; thêm DOCX, XLSX, CSV; khóa tệp đã gắn | "Dùng chung chỗ lưu tệp ... tối ưu cho cả 2" và "Đồng ý" | Dùng chung một nơi lưu [4] |
| Dữ liệu mẫu tổ chức, vai trò, nhân viên | Đổi mã, tên, mã nhân viên, thư từ Sở Xây dựng sang Sở Giao thông Vận tải | "Đổi ở tất cả các tài liệu liên quan + tài khoản được seed trong server" | Đổi cả mã và tài khoản [4] |

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt. Hai giới hạn đã được người phụ trách quyết định giữ nguyên: hạn 5 ngày chưa loại ngày nghỉ và ngày lễ cho đến khi có lịch làm việc [3], và tệp đã tải nhưng không có quyết định được giữ lại, chưa có việc dọn [5].

**Kết đoạn.** Mục 2.1 đến 2.5 gồm bảng yêu cầu, quy tắc tự xác nhận, tệp đính kèm và trạng thái sao kê với hai ví dụ có số, luồng tự xác nhận và luồng từ chối của người duyệt, các thay đổi dữ liệu và hai giới hạn đã được quyết định.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Bù trừ doanh thu, yêu cầu UP-CLR-30 đến UP-CLR-34. (docs/specs/kien/srs-08-bu-tru.md)

[2] Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 13.1, quyết định ngày 04/11/2026. (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md)

[3] Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 13.2, quyết định ngày 04/11/2026. (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md)

[4] Đặc tả yêu cầu phần Bù trừ doanh thu, mục 3 (trạng thái sao kê), mục 4 (thay đổi dữ liệu) và mục 5.1 (quyết định ngày 04/11/2026); Thiết kế dữ liệu doanh thu và bù trừ, mục 9 (nhật ký thay đổi thiết kế). (docs/specs/kien/srs-08-bu-tru.md; docs/database/08-revenue-clearing.md)

[5] Đặc tả yêu cầu phần Bù trừ doanh thu, mục 5.1, các quyết định sau vòng kiểm tra đầu ngày 04/11/2026. (docs/specs/kien/srs-08-bu-tru.md)

[6] Kế hoạch và kết quả kiểm thử của chức năng, nhóm ca đơn vị về hạn xác nhận, so sánh phiên bản và ca từ chối thiếu tệp. (.vibe/UNI-73/TEST.md)
