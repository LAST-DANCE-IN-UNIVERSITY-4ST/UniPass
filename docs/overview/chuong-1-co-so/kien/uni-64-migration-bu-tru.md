Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-64
Nguồn tham chiếu: Đặc tả yêu cầu Chia doanh thu và duyệt [docs/specs/kien/srs-08-bu-tru.md]; Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ [docs/database/08-revenue-clearing.md]; Quyết định 3680/QĐ-UBND, Điều 15 và 19 [docs/database/can-cu-qd-3680.md]; Đặc tả nhiệm vụ lược đồ bù trừ, mục 1, 2 và 4 [.vibe/UNI-64/SPECS.md]

# Chương 1 — Lược đồ dữ liệu bù trừ và duyệt hai cấp

Chương này nêu vì sao phân hệ bù trừ cần thêm cột, bảng và các luật khóa vào cơ sở dữ liệu trước khi có màn hình tính kỳ và duyệt kỳ, các quy định đặt ra yêu cầu, mục tiêu cần kiểm và phạm vi đã làm.

## 1.1. Bài toán

Mỗi tháng, hệ thống tính một kỳ bù trừ: số tiền vé mà mỗi nhà vận hành được nhận, sau khi doanh thu vé liên thông được chia cho từng tuyến và từng đơn vị. Quyết định 3680/QĐ-UBND giao Trung tâm Quản lý và Điều hành giao thông thành phố tổ chức thanh toán bù trừ với các đơn vị vận hành [1] và yêu cầu phân chia doanh thu cho từng tuyến, từng đơn vị [2]. Kết quả là tiền thật giữa các tổ chức.

Một kỳ đi qua ba bên [3]. Người lập kỳ ở Trung tâm Quản lý và Điều hành giao thông tính kỳ và không được duyệt chính kỳ mình lập. Kế toán của nhà vận hành xác nhận hoặc từ chối bảng kê (sao kê) của tổ chức mình [3][4]. Người duyệt đi hai cấp: cấp 1 là Trung tâm, cấp 2 là Sở Giao thông Vận tải, và thêm Sở Tài chính khi kỳ có trợ giá [5].

Khi nhà vận hành hoặc người duyệt từ chối, người lập tính lại và kỳ lên phiên bản (version) mới; sao kê và dòng kỳ của version cũ phải còn nguyên số tiền, người, thời điểm và lý do [6]. Sau khi duyệt, số của kỳ không được sửa; muốn điều chỉnh thì lập một kỳ mới [7]. Nếu cơ sở dữ liệu không có cột version và các luật khóa, một lần tính lại có thể ghi đè sao kê đã được nhà vận hành xác nhận, hoặc một câu lệnh sai có thể đổi số đã duyệt.

Chức năng này đặt nền dữ liệu cho các bước trên: thêm cột và bảng còn thiếu, đặt các luật khóa số vào chính cơ sở dữ liệu, thêm người duyệt của Sở Tài chính, và viết các lớp Java ánh xạ sáu bảng của phân hệ. Nhiệm vụ không có lời gọi phía máy chủ và không có màn hình [8].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định đặt ra yêu cầu cho lược đồ bù trừ

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Thanh toán bù trừ | Trung tâm Quản lý và Điều hành giao thông thành phố tổ chức thanh toán bù trừ tập trung với các đơn vị vận hành | Quyết định 3680/QĐ-UBND, Điều 19 khoản 1 [1] |
| Chia doanh thu | Phân chia doanh thu chính xác cho từng tuyến và từng đơn vị | Quyết định 3680/QĐ-UBND, Điều 15 khoản 4 [2] |
| Hai cấp duyệt | Cấp 1 là Trung tâm; cấp 2 là Sở Giao thông Vận tải, thêm Sở Tài chính khi kỳ có trợ giá, hai Sở duyệt độc lập | Yêu cầu UP-CLR-06 [5] |
| Cấu hình người duyệt | Người phải duyệt đọc từ một bảng cấu hình; mỗi dòng cấu hình có tối đa một lượt duyệt đồng ý trên một version | Yêu cầu UP-CLR-28 [9] |
| Một kỳ mỗi tháng | Mỗi tháng chỉ có một kỳ thường chưa bị hủy | Yêu cầu UP-CLR-17 [10] |
| Số đã duyệt không sửa | Sau khi duyệt, số của kỳ không sửa; điều chỉnh là một kỳ mới | Yêu cầu UP-CLR-08 [7]; thiết kế cơ sở dữ liệu, mục 3, phần bất biến [11] |
| Tính lại | Tính lại làm version tăng; sao kê và dòng kỳ của version cũ giữ nguyên số, người, thời điểm và lý do, không sửa, không xóa | Yêu cầu UP-CLR-14 và UP-CLR-20 [6] |
| Từ chối | Lượt duyệt từ chối phải có lý do | Yêu cầu UP-CLR-22 [12] |
| Nhật ký duyệt | Dấu vết người duyệt, thời điểm và version nằm ở bảng lượt duyệt | Đặc tả Chia doanh thu và duyệt, mục 3.3 [13] |

## 1.3. Mục tiêu của chức năng

1. Cơ sở dữ liệu có đủ cột version, cột xác nhận, bảng cấu hình người duyệt và bảng tệp bằng chứng cho sao kê [9][14]. Kết quả ở mục 3.3 và 3.4.
2. Số đã ghi vào sao kê và dòng kỳ không đổi được, và số của kỳ khóa từ lúc trình duyệt [15]. Kết quả ở mục 3.3 và 3.4.
3. Sao kê và dòng kỳ của version cũ giữ nguyên số [6][15]. Kết quả ở mục 3.3 và 3.4.
4. Nhật ký lượt duyệt chỉ thêm, không sửa, không xóa [15]. Kết quả ở mục 3.3 và 3.4.
5. Ba dòng cấu hình người duyệt, vai trò thứ 12 của người duyệt trợ giá và tài khoản nhân viên thứ 17 được tạo sẵn [9][14]. Kết quả ở mục 3.3 và 3.4.
6. Các lớp Java ánh xạ khớp lược đồ khi khởi động [14]. Kết quả ở mục 3.3 và 3.4.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Một thay đổi cơ sở dữ liệu gồm cột version và xác nhận, hai bảng mới, bốn trigger (chương trình nhỏ trong cơ sở dữ liệu tự chạy khi có ghi), dữ liệu cấu hình người duyệt và vai trò thứ 12 [14].
- Tài khoản nhân viên thứ 17, người duyệt của Sở Tài chính [14].
- Sáu lớp Java ánh xạ bảng, sáu lớp truy vấn và chín kiểu liệt kê [14].

Đã thiết kế nhưng chưa xây dựng:
- Các lời gọi phía máy chủ và màn hình tính kỳ, duyệt kỳ. Chúng thuộc nhiệm vụ khác [8].
- Luật duyệt ở mức ứng dụng: đúng vai trò và loại tổ chức, người duyệt khác người lập, cấp 2 sau cấp 1, kiểm dữ liệu đầu vào không đổi [8].
- Luật tệp bằng chứng ở mức ứng dụng (số tệp, dung lượng, không xóa sau khi từ chối), ngoài hai ràng buộc về dung lượng và loại tệp [8].
- Kỳ điều chỉnh, đã thiết kế và chưa làm [7].

Giới hạn của các luật khóa: trigger chạy theo từng dòng cho lệnh thêm, sửa, xóa, nên áp dụng cả khi ứng dụng ghi lẫn khi người dùng gõ SQL trực tiếp, nhưng không xét lệnh xóa toàn bộ bảng và không xét việc chủ bảng tắt trigger [15][17].

Các thay đổi lược đồ về sau, như thêm trạng thái tự xác nhận và cho phép tệp Word, Excel, CSV, thuộc một nhiệm vụ khác và được ghi ở đặc tả Chia doanh thu và duyệt [16].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu nhu cầu khóa số đã ghi và đã duyệt ở cấp cơ sở dữ liệu, chín quy định ở Bảng 1.1, sáu mục tiêu cần kiểm, phạm vi đã xây dựng hay chưa xây dựng và giới hạn của trigger.

## Tài liệu tham chiếu

[1] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, Quy định về hệ thống thu soát vé tự động liên thông, Điều 19 khoản 1. (docs/database/can-cu-qd-3680.md, mục 2)
[2] Quyết định 3680/QĐ-UBND ngày 16/07/2024, Điều 15 khoản 4. (docs/database/can-cu-qd-3680.md, mục 2)
[3] Đặc tả yêu cầu Chia doanh thu và duyệt (UP-SRS-08), bản 0.4, 04/11/2026, mục 1.3 (người dùng). (docs/specs/kien/srs-08-bu-tru.md)
[4] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-13 (xác nhận hoặc từ chối sao kê).
[5] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-06 (hai cấp duyệt).
[6] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-14 và UP-CLR-20 (tính lại, version cũ).
[7] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-08 (số đã duyệt không sửa) và mục 1.4 (giới hạn).
[8] Đặc tả nhiệm vụ lược đồ bù trừ, mục 2 (ngoài phạm vi). (.vibe/UNI-64/SPECS.md)
[9] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-28 (cấu hình người duyệt) và mục 3.1 (thay đổi so với bản trước của cơ sở dữ liệu).
[10] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-17 (một kỳ mỗi tháng).
[11] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ (08-revenue-clearing), mục 3, phần bất biến. (docs/database/08-revenue-clearing.md)
[12] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-22 (từ chối phải có lý do).
[13] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3.3 (máy trạng thái, dấu vết duyệt).
[14] Đặc tả nhiệm vụ lược đồ bù trừ, mục 1.1 đến 1.3 (các thay đổi cơ sở dữ liệu, dữ liệu tạo sẵn, mã Java). (.vibe/UNI-64/SPECS.md)
[15] Đặc tả nhiệm vụ lược đồ bù trừ, mục 4, các câu hỏi về khóa số, khóa version cũ và nhật ký duyệt, kèm câu trả lời của người phụ trách ngày 31/10/2026. (.vibe/UNI-64/SPECS.md)
[16] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3.1, các dòng ghi thay đổi cơ sở dữ liệu sau nhiệm vụ này.
[17] Biên bản rà soát vòng 1 của nhiệm vụ lược đồ bù trừ, mục F6 và ghi chú cuối (phạm vi của trigger theo từng dòng). (.vibe/UNI-64/REVIEW.md)
