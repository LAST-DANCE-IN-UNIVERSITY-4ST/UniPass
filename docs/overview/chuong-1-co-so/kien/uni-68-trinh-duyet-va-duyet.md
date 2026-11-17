Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-68
Nguồn tham chiếu: Đặc tả yêu cầu "Chia doanh thu và duyệt" (UP-SRS-08) [docs/specs/kien/srs-08-bu-tru.md]; Đặc tả yêu cầu "Đăng nhập và phân quyền" (UP-SRS-01) [docs/specs/kien/srs-01-dang-nhap.md]; Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.11 và 4.12 [docs/database/08-revenue-clearing.md]

# Chương 1 — Trình duyệt và phê duyệt kỳ quyết toán doanh thu

Chương này nêu bài toán kiểm soát việc duyệt một kỳ quyết toán doanh thu, các quy định mà chức năng áp dụng, mục tiêu cần đạt và phạm vi đã làm.

## 1.1. Bài toán

Một kỳ quyết toán (kỳ bù trừ) tổng hợp tiền vé của một tháng và chia cho từng nhà vận hành. Kết quả của kỳ là cơ sở để chi tiền, nên một sai sót hoặc một lần chỉnh số liệu không ai biết đến đều gây thiệt hại trực tiếp. Thiết kế của hệ thống nêu hai nguy cơ chính. Thứ nhất, người tính toán có thể tự duyệt số liệu do mình lập. Thứ hai, số liệu đầu vào có thể bị sửa lặng lẽ sau khi đã tính [1][3].

Chức năng này đặt kỳ quyết toán qua hai cấp duyệt độc lập. Cấp 1 là Trung tâm Quản lý và Điều hành giao thông công cộng. Cấp 2 là Sở Giao thông Vận tải [3]. Người lập kỳ trình kỳ lên duyệt. Hệ thống kiểm tra người duyệt có đúng vai trò, đúng loại tổ chức và không phải người lập kỳ. Hệ thống cũng kiểm tra số liệu đầu vào còn nguyên vẹn bằng mã băm (hash) tính lại tại mỗi bước [1][2].

## 1.2. Căn cứ pháp lý và quy định

Các quy định dưới đây lấy từ đặc tả yêu cầu và thiết kế cơ sở dữ liệu của nhóm. Trong thiết kế, cơ quan quản lý cấp 2 là Sở Giao thông Vận tải từ ngày 04/11/2026 và trước đó là Sở Xây dựng [5]. Hội đồng không coi các chuẩn của nước ngoài là quy định áp dụng cho Hà Nội, nên chương này không dẫn chúng [6].

Bảng 1.1. Quy định áp dụng cho trình duyệt và phê duyệt kỳ quyết toán

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Hai cấp duyệt | Kỳ phải qua đúng hai cấp: cấp 1 do Trung tâm Quản lý và Điều hành, cấp 2 do Sở Giao thông Vận tải. Kỳ có trợ giá ngân sách thì cấp 2 cần thêm Sở Tài chính, hai Sở duyệt độc lập, thứ tự nào cũng được | [1] UP-CLR-06 |
| Người phải duyệt đọc từ cấu hình | Dòng cấu hình luôn áp dụng hoặc chỉ áp dụng khi kỳ có trợ giá lớn hơn 0. Người duyệt phải có đúng vai trò và thuộc đúng loại tổ chức của dòng đó. Mỗi dòng chỉ có tối đa một lượt duyệt trên một phiên bản kỳ | [1] UP-CLR-28; [3] mục 4.11 |
| Người lập không tự duyệt | Người tạo kỳ không được là người duyệt kỳ đó | [1] UP-CLR-07; [3] mục 4.12 |
| Người duyệt khác nhau | Mọi người duyệt trong cùng một phiên bản kỳ phải khác nhau và khác người lập kỳ | [1] UP-CLR-15 |
| Lượt duyệt gắn với phiên bản | Mỗi lượt duyệt ghi phiên bản của kỳ. Chỉ lượt cùng phiên bản hiện tại của kỳ mới được tính | [1] UP-CLR-16 |
| Chuyển trạng thái theo cấu hình | Kỳ lên "đã duyệt cấp 1" khi mọi dòng cấp 1 áp dụng đã duyệt. Kỳ lên "đã duyệt" khi mọi dòng cấp 2 áp dụng đã duyệt. Một Sở duyệt chưa đủ thì kỳ vẫn chờ | [1] UP-CLR-27 |
| Từ chối phải có lý do | Kỳ bị từ chối được lưu ở trạng thái từ chối. Người lập phải tính lại, phiên bản tăng, rồi duyệt lại từ cấp 1. Không trình lại trên cùng phiên bản | [1] UP-CLR-22 |
| Kiểm tra mã băm | Lúc trình và trước mỗi lượt duyệt, hệ thống tính lại mã băm của dữ liệu đầu vào. Mã băm khác thì không trình, không ghi lượt duyệt. Nếu kỳ đang chờ duyệt thì hệ thống tự chuyển kỳ sang từ chối với lý do "dữ liệu đầu vào đã đổi" | [1] UP-CLR-26 |
| Quyền duyệt chưa đủ | Có quyền duyệt bù trừ thì chưa đủ. Bước 1 chỉ nhận cán bộ Trung tâm Quản lý và Điều hành. Bước 2 chỉ nhận cán bộ Sở Giao thông Vận tải, cộng cán bộ Sở Tài chính khi kỳ có trợ giá | [2] UP-IAM-04 và UP-IAM-10 |

## 1.3. Mục tiêu của chức năng

1. Người lập kỳ trình được kỳ lên duyệt khi đủ điều kiện, và bị chặn khi không đủ (mục 2.2 và 3.3) [1].
2. Kỳ qua đúng hai cấp duyệt, và kỳ có trợ giá cần đủ hai Sở ở cấp 2 (mục 2.2 và 3.3) [1].
3. Người lập kỳ không tự duyệt được, một người không duyệt hai lần, người duyệt sai vai trò hoặc sai tổ chức bị từ chối (mục 2.2 và 3.3) [1][2].
4. Từ chối phải có lý do, và người lập tính lại được kỳ bị từ chối (mục 2.2 và 3.3) [1].
5. Dữ liệu đầu vào đổi giữa chừng thì kỳ tự chuyển sang từ chối và lý do được lưu bền vững (mục 2.2 và 3.3) [1].
6. Lịch sử các lượt duyệt tra cứu được bởi đúng người có quyền (mục 2.1 và 3.3) [3][4].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: trình duyệt kỳ, duyệt hai cấp theo cấu hình, từ chối kèm lý do, tự chuyển sang từ chối khi mã băm lệch, tra cứu lịch sử duyệt, ở phía máy chủ [1][4].

Đã thiết kế nhưng chưa xây dựng ở chức năng này: giao diện web, chi trả thực tế qua ngân hàng, kỳ điều chỉnh và trợ giá thực từ ngân sách. Lần chạy kiểm thử chỉ kiểm kỳ có trợ giá ở mức hàm tính người phải duyệt [4].

Điểm này đã được chốt: khi mã băm lệch lúc chờ duyệt, lý do ghi vào ghi chú của kỳ và vào nhật ký hệ thống, không ghi thành một lượt duyệt của tài khoản hệ thống [4].

**Kết đoạn.** Chương này nêu nguy cơ khi duyệt kỳ quyết toán, mười quy định áp dụng, sáu mục tiêu và phạm vi đã làm của chức năng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần mềm "Chia doanh thu và duyệt" (UP-SRS-08), mục 3, các yêu cầu UP-CLR-06, 07, 15, 16, 22, 26, 27, 28, phiên bản 0.4 ngày 04/11/2026. (docs/specs/kien/srs-08-bu-tru.md)

[2] Đặc tả yêu cầu phần mềm "Đăng nhập và phân quyền" (UP-SRS-01), các yêu cầu UP-IAM-04 và UP-IAM-10. (docs/specs/kien/srs-01-dang-nhap.md)

[3] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.11 (cấu hình bước duyệt) và mục 4.12 (nhật ký duyệt). (docs/database/08-revenue-clearing.md)

[4] Bảng câu hỏi và câu trả lời của người phụ trách khi phân tích chức năng trình duyệt và duyệt, phê duyệt ngày 01/11/2026, mục 1, mục 2 và câu hỏi đầu tiên. (.vibe/UNI-68/SPECS.md)

[5] Căn cứ hệ thống thu phí tự động, Quyết định 3680/QĐ-UBND ngày 16/07/2024, phần ghi chú về cơ quan quản lý (đổi tên Sở Xây dựng thành Sở Giao thông Vận tải ngày 04/11/2026). (docs/database/can-cu-qd-3680.md)

[6] Danh mục văn bản căn cứ, ghi chú về nguồn nước ngoài dùng làm tham chiếu thiết kế. (docs/database/van-ban-can-cu.md)
