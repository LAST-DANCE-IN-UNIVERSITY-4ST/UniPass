Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-73
Nguồn tham chiếu: Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md); Đặc tả phần Bù trừ doanh thu, UP-CLR-30 đến UP-CLR-34 (docs/specs/kien/srs-08-bu-tru.md)

# Chương 1 — Đồng bộ quy trình lập kỳ, xác nhận sao kê và duyệt hai cấp

Chương này nêu vì sao thiết kế ban đầu của phần bù trừ doanh thu cần sửa, các quyết định đã chốt để sửa, và phạm vi của lần sửa.

## 1.1. Bài toán

Bù trừ doanh thu liên thông gồm ba việc: chia tiền cho từng nhà vận hành và lập sao kê, nhà vận hành xác nhận số liệu, cơ quan quản lý chấp thuận. Tài liệu quy trình của nhóm mô tả ba việc này thành bảy bước, từ mở kỳ đến phê duyệt cấp hai [1]. Tài liệu dựa trên Quyết định 3316/QĐ-UBND về công thức chia doanh thu theo tỷ trọng chuyến đi và Quyết định 3680/QĐ-UBND về trung tâm thanh toán bù trừ [2].

Thiết kế có trước tài liệu quy trình khác tài liệu ở năm điểm. Một nhà vận hành im lặng thì kỳ chờ vô hạn, vì kỳ chỉ được trình duyệt khi mọi sao kê đã được xác nhận [3]. Chỉ nhà vận hành mới đính kèm được tệp, tệp tùy chọn, và chỉ nhận PDF, PNG, JPG [3]. Người duyệt chưa có chỗ lưu tệp [3]. Chưa có màn hình so sánh hai phiên bản của một kỳ, và chưa có danh sách việc chờ theo vai trò [3]. Cơ quan duyệt cấp hai vẫn mang tên Sở Xây dựng [3].

Chức năng này đưa các quyết định của người phụ trách vào đặc tả, dữ liệu, mã và kiểm thử, để hệ thống làm đúng quy trình đã viết.

## 1.2. Căn cứ pháp lý và quy định

Quy trình nêu căn cứ pháp lý cho từng bước. Tài liệu ghi rõ rằng văn bản gốc của Quyết định 3680 mà dự án đã đọc không quy định mốc chốt sổ hay thứ tự các cấp duyệt, nên hai cấp duyệt là quy trình nghiệp vụ của dự án [2].

Bảng 1.1. Căn cứ của quy trình lập kỳ, xác nhận và duyệt

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Công thức chia doanh thu vé thời gian | Chia theo số lượt lên và cự ly trên từng tuyến | Quyết định 3316/QĐ-UBND, Phụ lục I mục 3.4 [2] |
| Bên lập kỳ và duyệt cấp 1 | Trung tâm Quản lý và Điều hành vận hành trung tâm thanh toán bù trừ | Quyết định 3680/QĐ-UBND, Điều 19.1 [2] |
| Nội dung sao kê | Doanh thu phân chia theo từng tuyến, từng đơn vị vận hành | Quyết định 3680/QĐ-UBND, Điều 15.4 [2] |
| Cơ quan duyệt cấp 2 | Sở Giao thông Vận tải, cơ quan được giao quản lý nhà nước hệ thống thu soát vé tự động liên thông | Quyết định 3680/QĐ-UBND [2] |
| Giá trị pháp lý của lượt duyệt và lưu vết chứng từ | Căn cứ định hướng cho việc lưu vết | Luật Giao dịch điện tử, Luật Kế toán, Luật Ngân sách Nhà nước [2] |

Người phụ trách đã chốt tám quyết định để đưa thiết kế về đúng quy trình [3].

Bảng 1.2. Tám quyết định đã chốt ngày 04/11/2026

| Điểm | Quyết định | Căn cứ |
|---|---|---|
| Đơn vị không trả lời | Quá 5 ngày thì sao kê tự xác nhận, có đồng hồ đếm ngược | Quy trình, mục 13.1 [3] |
| Tách khoản tranh chấp | Giữ nguyên: một sao kê bị từ chối thì cả kỳ chờ đến khi tính lại | Quy trình, mục 13.1 [3] |
| Xác nhận nhanh khi tính lại | Giữ nguyên: mọi đơn vị xác nhận lại bộ sao kê mới | Quy trình, mục 13.1 [3] |
| Tệp đính kèm | PDF, DOCX, XLSX, CSV, PNG, JPG; tối đa 5 MB mỗi tệp; tối đa 5 tệp mỗi lần. Từ chối bắt buộc kèm ít nhất 1 tệp, xác nhận và duyệt tùy chọn | Quy trình, mục 13.1 [3] |
| So sánh phiên bản | Có màn hình so sánh cho người lập kỳ, người duyệt và nhà vận hành (chỉ đơn vị mình) | Quy trình, mục 13.1 [3] |
| Thông báo khi kỳ đổi trạng thái | Danh sách việc chờ theo vai trò, không gửi thư hay tin nhắn | Quy trình, mục 13.1 [3] |
| Tên cơ quan cấp 2 | Sở Giao thông Vận tải | Quy trình, mục 13.1 [3] |
| Chữ ký số của người duyệt | Tạm thời chưa làm | Quy trình, mục 13.1 [3] |

Sau vòng kiểm tra đầu, người phụ trách chốt thêm năm điểm [4].

Bảng 1.3. Các điểm chốt sau kiểm tra vòng đầu

| Điểm | Quyết định | Căn cứ |
|---|---|---|
| Mốc tính hạn xác nhận | Tính từ lúc kỳ được tính, cộng 5 ngày theo lịch; đúng 5 ngày × 24 giờ là đã quá hạn | Đặc tả bù trừ, mục 5.1 [4] |
| Xem tệp của người duyệt | Kế toán nhà vận hành không xem được lý do và tệp của người duyệt | Đặc tả bù trừ, mục 5.1 [4] |
| Gắn tệp vào lượt duyệt | Duyệt kỳ gắn mọi tệp chờ của người duyệt đó, kể cả tệp tải để định từ chối | Đặc tả bù trừ, mục 5.1 [4] |
| Trả lời cùng lúc | Bên ghi trước thắng, bên ghi sau nhận lỗi xung đột (mã 409), không mất dữ liệu | Đặc tả bù trừ, yêu cầu UP-CLR-34 [4] |
| Tệp chờ không có quyết định | Giữ nguyên, thiết kế chưa làm | Đặc tả bù trừ, mục 5.1 [4] |

## 1.3. Mục tiêu của chức năng

1. Sao kê quá 5 ngày không được trả lời tự chuyển sang trạng thái tự xác nhận và được tính như đã xác nhận khi trình duyệt (xem 2.2 và 3.3) [4].
2. Mọi lượt từ chối, của nhà vận hành hay của người duyệt, bắt buộc có ít nhất một tệp, và hệ thống nhận sáu loại tệp đã chốt (xem 2.2 và 3.3) [4].
3. Người lập kỳ, người duyệt và nhà vận hành xem được so sánh số tiền giữa hai phiên bản của kỳ (xem 2.2 và 3.3) [4].
4. Mỗi vai trò xem được danh sách việc đang chờ mình (xem 2.2 và 3.3) [4].
5. Cơ quan duyệt cấp hai mang tên Sở Giao thông Vận tải trong tài liệu và dữ liệu mẫu (xem 2.3 và 3.3) [3].

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Tự xác nhận sao kê quá hạn, đồng hồ hạn xác nhận trên sao kê [4].
- Tệp đính kèm cho cả nhà vận hành và người duyệt, bắt buộc khi từ chối [4].
- So sánh hai phiên bản và danh sách việc chờ [4].
- Đổi tên cơ quan cấp hai trong dữ liệu mẫu [3].

Đã thiết kế nhưng chưa xây dựng: lịch làm việc có ngày nghỉ và ngày lễ (hạn 5 ngày đếm liên tục theo lịch) [3]; tách khoản tranh chấp, xác nhận nhanh khi tính lại, chữ ký số [3]; thư hoặc tin nhắn thông báo [3]; việc dọn tệp đã tải nhưng không có quyết định [4]; màn hình web của sao kê và duyệt, giao cho công việc khác.

Phần phân bổ doanh thu vé thời gian và dữ liệu mạng lưới thuộc hai thành viên khác và không thay đổi trong chức năng này.

**Kết đoạn.** Mục 1.1 đến 1.4 nêu năm điểm lệch giữa thiết kế cũ và quy trình, tám quyết định và năm điểm chốt bổ sung cùng căn cứ, năm mục tiêu và phạm vi của chức năng.

## Tài liệu tham chiếu

[1] Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 7 (bảy bước). (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md)

[2] Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 2.1 (căn cứ pháp lý: Quyết định 3316/QĐ-UBND, Quyết định 3680/QĐ-UBND, Luật Giao dịch điện tử, Luật Kế toán, Luật Ngân sách Nhà nước). (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md; docs/database/can-cu-qd-3680.md)

[3] Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 13.1 và 13.2, quyết định ngày 04/11/2026. (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md)

[4] Đặc tả yêu cầu phần Bù trừ doanh thu, yêu cầu UP-CLR-30 đến UP-CLR-34 và mục 5.1 (quyết định ngày 04/11/2026). (docs/specs/kien/srs-08-bu-tru.md)
