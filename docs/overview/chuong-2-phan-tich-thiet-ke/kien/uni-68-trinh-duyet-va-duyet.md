Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-68
Nguồn tham chiếu: Đặc tả yêu cầu "Chia doanh thu và duyệt" (UP-SRS-08), mục 3.3 [docs/specs/kien/srs-08-bu-tru.md]; Đặc tả yêu cầu "Đăng nhập và phân quyền" (UP-SRS-01) [docs/specs/kien/srs-01-dang-nhap.md]; Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.8, 4.11, 4.12 [docs/database/08-revenue-clearing.md]

# Chương 2 — Phân tích và thiết kế: trình duyệt và phê duyệt kỳ quyết toán

## 2.1. Tác nhân và yêu cầu

Chức năng có bốn nhóm người dùng: người lập kỳ, cán bộ duyệt cấp 1, cán bộ duyệt cấp 2 và cán bộ điều hành xem lịch sử. Bảng 2.1 liệt kê yêu cầu của từng nhóm.

Bảng 2.1. Tác nhân và yêu cầu của chức năng trình duyệt và phê duyệt

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Trình duyệt kỳ | Kỳ phải ở trạng thái đã tính, mọi sao kê của phiên bản hiện tại đã được xác nhận, mã băm đầu vào không đổi. Khi đủ điều kiện, kỳ chuyển sang chờ duyệt | Người lập kỳ | [1] UP-CLR-07, UP-CLR-26; [4] |
| Duyệt cấp 1 | Cán bộ Trung tâm Quản lý và Điều hành duyệt. Kỳ chuyển sang đã duyệt cấp 1 | Cán bộ duyệt cấp 1 | [1] UP-CLR-27; [2] UP-IAM-10 |
| Duyệt cấp 2 | Cán bộ Sở Giao thông Vận tải duyệt. Kỳ có trợ giá cần thêm cán bộ Sở Tài chính duyệt | Cán bộ duyệt cấp 2 | [1] UP-CLR-06, UP-CLR-28 |
| Từ chối | Người duyệt từ chối kèm lý do. Kỳ chuyển sang trạng thái từ chối. Người lập tính lại kỳ | Cán bộ duyệt cấp 1 hoặc cấp 2 | [1] UP-CLR-22 |
| Xem lịch sử duyệt | Trả về các lượt duyệt và từ chối của kỳ. Kế toán nhà vận hành chưa được xem | Người lập kỳ, cán bộ duyệt | [4] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Điều kiện trình duyệt. Chỉ người đã tạo kỳ mới trình được kỳ đó [4]. Kỳ phải đang ở trạng thái đã tính [4]. Mọi sao kê của phiên bản hiện tại phải ở trạng thái đã xác nhận. Còn một sao kê ở trạng thái nháp hoặc đang tranh chấp thì kỳ bị từ chối trình [4]. Hệ thống tính lại mã băm của dữ liệu đầu vào. Mã băm khác với lúc tính thì kỳ ở lại trạng thái đã tính và người lập phải tính lại phiên bản mới [1][4].

Điều kiện duyệt. Người lập kỳ bấm duyệt hoặc từ chối thì bị từ chối ngay, và kiểm tra này chạy trước kiểm tra vai trò [4]. Kỳ phải đang chờ duyệt (cấp 1) hoặc đã duyệt cấp 1 (cấp 2). Kỳ ở trạng thái khác bị từ chối [4]. Người duyệt chưa có quyết định nào trong phiên bản hiện tại của kỳ. Một người duyệt cấp 1 rồi không duyệt được cấp 2 [1][4]. Người duyệt phải khớp vai trò và loại tổ chức của một dòng cấu hình đang áp dụng cho cấp hiện tại. Cán bộ Sở Giao thông Vận tải duyệt cấp 1 hoặc cán bộ Trung tâm duyệt cấp 2 đều bị từ chối [2][4]. Mỗi dòng cấu hình có tối đa một lượt duyệt trên một phiên bản [1][4].

Chuyển trạng thái. Kỳ lên đã duyệt cấp 1 khi mọi dòng cấp 1 áp dụng đã duyệt. Kỳ lên đã duyệt khi mọi dòng cấp 2 áp dụng đã duyệt [1]. Kỳ không có trợ giá chỉ cần Sở Giao thông Vận tải duyệt ở cấp 2 [4]. Kỳ có trợ giá cần cả Sở Giao thông Vận tải và Sở Tài chính, thứ tự nào cũng được. Nếu chỉ Sở Giao thông Vận tải duyệt thì kỳ chưa được duyệt hẳn [1][4]. Khi kỳ được duyệt hẳn, mọi sao kê đã xác nhận của phiên bản hiện tại chuyển sang trạng thái chốt [4].

Từ chối và mã băm lệch. Từ chối phải có lý do, tối đa 500 ký tự [4]. Trước mỗi lượt duyệt hoặc từ chối, hệ thống tính lại mã băm. Nếu mã băm lệch khi kỳ đang chờ duyệt hoặc đã duyệt cấp 1, hệ thống không ghi lượt duyệt của người dùng. Hệ thống lưu kỳ ở trạng thái từ chối với ghi chú "dữ liệu đầu vào đã đổi", ghi nhật ký hệ thống và trả lỗi xung đột. Việc lưu được commit trong một giao dịch riêng để lỗi trả về không làm mất nó [1][4]. Kỳ bị từ chối được tính lại với phiên bản tăng lên [1].

Ví dụ có số. Ví dụ lấy từ hai ca kiểm thử của hàm xác định người phải duyệt. Cấu hình có ba dòng: cấp 1 Trung tâm, cấp 2 Sở Giao thông Vận tải, cấp 2 Sở Tài chính chỉ khi có trợ giá [3][4]. Kỳ có trợ giá bằng 0 đồng chỉ áp dụng hai dòng đầu, nên cần hai lượt duyệt. Kỳ có trợ giá bằng 100.000 đồng áp dụng cả ba dòng, nên cần ba lượt duyệt, trong đó cấp 2 cần hai [4][5].

## 2.3. Luồng xử lý

Bảng 2.2 cho thấy các bước chuyển trạng thái của kỳ.

Bảng 2.2. Chuyển trạng thái của kỳ quyết toán trong quá trình trình duyệt và phê duyệt

| Từ trạng thái | Sang trạng thái | Điều kiện | Người thực hiện |
|---|---|---|---|
| Đã tính | Chờ duyệt | Mọi sao kê đã xác nhận và mã băm không đổi | Người lập kỳ [1] |
| Đã tính | Đã tính | Mã băm lệch, kỳ ở lại và phải tính lại | Hệ thống [4] |
| Chờ duyệt | Đã duyệt cấp 1 | Mọi dòng cấp 1 áp dụng đã duyệt | Cán bộ Trung tâm [1] |
| Đã duyệt cấp 1 | Đã duyệt | Mọi dòng cấp 2 áp dụng đã duyệt | Cán bộ Sở Giao thông Vận tải, và Sở Tài chính nếu có trợ giá [1] |
| Chờ duyệt hoặc đã duyệt cấp 1 | Từ chối | Một lượt từ chối có lý do | Người duyệt lượt đó [1] |
| Chờ duyệt hoặc đã duyệt cấp 1 | Từ chối | Mã băm lệch, ghi chú "dữ liệu đầu vào đã đổi" | Hệ thống [1] |
| Từ chối | Nháp rồi đã tính | Tính lại, phiên bản tăng, bộ sao kê mới ở trạng thái nháp | Người lập kỳ [1] |

Luồng trình duyệt gồm bốn bước. Người lập kỳ gửi yêu cầu trình. Hệ thống kiểm tra người gửi là người đã tạo kỳ và kỳ đang ở trạng thái đã tính. Hệ thống kiểm tra mọi sao kê đã xác nhận, rồi tính lại mã băm. Nếu đủ điều kiện, kỳ chuyển sang chờ duyệt và hệ thống ghi nhật ký [4].

Luồng duyệt gồm bảy bước. Người duyệt gửi yêu cầu duyệt kèm ghi chú tùy chọn. Hệ thống kiểm tra người duyệt không phải người lập kỳ. Hệ thống kiểm tra kỳ đang chờ duyệt. Hệ thống tính lại mã băm. Nếu mã băm lệch thì kỳ sang trạng thái từ chối và hệ thống trả lỗi xung đột. Nếu mã băm khớp, hệ thống kiểm tra người duyệt chưa quyết định lần nào, rồi khớp vai trò và tổ chức với dòng cấu hình. Cuối cùng hệ thống ghi lượt duyệt, kiểm tra cấp đã đủ chưa và chuyển trạng thái tương ứng [4].

## 2.4. Dữ liệu liên quan

Cấu hình bước duyệt lưu từng dòng gồm cấp duyệt, vai trò bắt buộc, loại tổ chức bắt buộc, tính chất bắt buộc và điều kiện áp dụng (luôn áp dụng hoặc chỉ khi có trợ giá). Cấu hình có ba dòng và chỉ sửa bằng cập nhật cơ sở dữ liệu, không có màn hình quản trị [3].

Nhật ký duyệt lưu mỗi quyết định gồm kỳ, dòng cấu hình, cấp, phiên bản của kỳ, quyết định duyệt hoặc từ chối, người quyết định, thời điểm và ghi chú. Ghi chú bắt buộc khi từ chối. Mỗi dòng cấu hình có tối đa một lượt duyệt trên một phiên bản. Nhật ký chỉ thêm, không sửa, không xóa [3].

Kỳ quyết toán lưu trạng thái, phiên bản, mã băm đầu vào, tổng trợ giá, người tạo kỳ và ghi chú lý do từ chối gần nhất. Sao kê nhà vận hành có trạng thái riêng và chuyển sang trạng thái chốt khi kỳ được duyệt hẳn [3][4].

Quan hệ: một kỳ có nhiều lượt duyệt, mỗi lượt thuộc một kỳ. Một dòng cấu hình có nhiều lượt duyệt, mỗi lượt thuộc một dòng. Một kỳ có nhiều sao kê, mỗi sao kê thuộc một kỳ. Một tài khoản có nhiều lượt quyết định, mỗi lượt do một tài khoản thực hiện [3].

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt trong phạm vi chức năng này [4]. Từ ngày 04/11/2026, đặc tả yêu cầu bổ sung ít nhất một tệp đính kèm khi từ chối và cho phép tự xác nhận sao kê quá hạn. Hai thay đổi đó thuộc chức năng khác nên chương này không mô tả chúng [1].

**Kết đoạn.** Chương này nêu bốn nhóm tác nhân và yêu cầu, các quy tắc kèm một ví dụ có số, bảng chuyển trạng thái cùng hai luồng xử lý, dữ liệu liên quan và các thay đổi đặc tả nằm ngoài phạm vi.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần mềm "Chia doanh thu và duyệt" (UP-SRS-08), mục 3 (yêu cầu UP-CLR-06, 07, 15, 16, 22, 26, 27, 28) và mục 3.3 (máy trạng thái), phiên bản 0.4 ngày 04/11/2026. (docs/specs/kien/srs-08-bu-tru.md)

[2] Đặc tả yêu cầu phần mềm "Đăng nhập và phân quyền" (UP-SRS-01), các yêu cầu UP-IAM-04 và UP-IAM-10. (docs/specs/kien/srs-01-dang-nhap.md)

[3] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.8 (kỳ quyết toán), 4.11 (cấu hình bước duyệt), 4.12 (nhật ký duyệt). (docs/database/08-revenue-clearing.md)

[4] Bảng hành vi và câu trả lời của người phụ trách cho chức năng trình duyệt và duyệt, phê duyệt ngày 01/11/2026, mục 1 và mục 4. (.vibe/UNI-68/SPECS.md)

[5] Hồ sơ kiểm thử của chức năng, ca kiểm thử đơn vị về lọc dòng cấu hình theo trợ giá, chạy ngày 01/11/2026. (.vibe/UNI-68/TEST.md)
