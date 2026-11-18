Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-67
Nguồn tham chiếu: Đặc tả yêu cầu phần Chia doanh thu và duyệt v0.4 (docs/specs/kien/srs-08-bu-tru.md); Đặc tả Đăng nhập và phân quyền (docs/specs/kien/srs-01-dang-nhap.md); Thiết kế cơ sở dữ liệu Chia doanh thu mục 4.10, 4.14 và 7 (docs/database/08-revenue-clearing.md)

# Chương 2 — Phân tích và thiết kế: xác nhận sao kê và tệp bằng chứng

Chương này nêu các yêu cầu, quy tắc có ví dụ số, luồng xử lý và dữ liệu của chức năng. Các thuật ngữ dùng trong chương: sao kê là bản tổng hợp tiền của một tổ chức trong một kỳ bù trừ, phiên bản là số lần kỳ được tính (mỗi lần tính lại tăng một), tranh chấp là trạng thái của sao kê bị nhà vận hành từ chối.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Xem danh sách sao kê của kỳ | Lọc theo phiên bản của kỳ. Kế toán chỉ thấy sao kê của đơn vị mình | Kế toán nhà vận hành, cán bộ điều hành bù trừ | UP-CLR-19, UP-CLR-20, UP-IAM-11 [1][2] |
| Xem chi tiết sao kê | Hiện số lượt lên, số km và số tiền theo từng tuyến | Kế toán nhà vận hành, cán bộ điều hành bù trừ | UP-CLR-19 [1] |
| Xác nhận sao kê | Sao kê chuyển sang đã xác nhận, ghi người xác nhận, thời điểm và ghi chú | Kế toán nhà vận hành | UP-CLR-13 [1] |
| Từ chối sao kê | Bắt buộc ghi lý do, sao kê chuyển sang tranh chấp, kỳ không trình duyệt được | Kế toán nhà vận hành | UP-CLR-13, UP-CLR-14 [1] |
| Tính lại kỳ | Tăng phiên bản, chuyển bộ sao kê cũ sang trạng thái đã thay thế, lập bộ mới ở dạng dự thảo | Người lập kỳ | UP-CLR-14, UP-CLR-20 [1] |
| Tải lên tệp bằng chứng | Kiểm tra loại, dung lượng, số tệp và tính mã băm SHA-256 | Kế toán nhà vận hành | UP-CLR-29 [1] |
| Tải xuống tệp bằng chứng | Chỉ người có quyền xem kỳ đúng phạm vi tổ chức | Kế toán nhà vận hành, cán bộ điều hành bù trừ | UP-CLR-29 [1] |
| Xóa tệp bằng chứng | Chỉ khi sao kê còn ở dạng dự thảo | Kế toán nhà vận hành | UP-CLR-29 [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Phạm vi xem. Quyền xác nhận sao kê thuộc kế toán nhà vận hành và chỉ áp dụng cho tổ chức của người đó [2]. Cán bộ điều hành bù trừ và cơ quan quản lý có phạm vi toàn hệ thống nên xem được sao kê của mọi tổ chức [3]. Kế toán tổ chức này xem hoặc xác nhận sao kê của tổ chức khác thì bị từ chối, mã lỗi 403 [2][3].

Xác nhận và từ chối. Thao tác chỉ thực hiện khi kỳ đang ở trạng thái đã tính và sao kê đang ở dạng dự thảo của phiên bản hiện tại [1][4]. Khi xác nhận, hệ thống ghi người xác nhận, thời điểm và ghi chú tùy chọn [4]. Khi từ chối, lý do là bắt buộc và dài tối đa 500 ký tự [1][4]. Lý do để trống bị từ chối với mã lỗi 400 [3].

Kỳ khi có tranh chấp. Có ít nhất một sao kê bị từ chối thì kỳ vẫn ở trạng thái đã tính và không trình duyệt được, cho đến khi người lập kỳ tính lại [1].

Tính lại. Chỉ người đã lập kỳ được tính lại, người khác bị từ chối với mã lỗi 403 [3]. Kỳ phải ở trạng thái đã tính hoặc bị từ chối ở cấp duyệt [5]. Khi tính lại, phiên bản tăng một, sao kê và dòng kỳ của phiên bản cũ giữ nguyên số, và hệ thống lập bộ sao kê mới ở dạng dự thảo [1][4]. Số sao kê có dạng số kỳ, mã tổ chức và chữ V kèm phiên bản, ví dụ số kỳ CLR-20261001-001 của tổ chức TRANSERCO ở phiên bản 2 cho CLR-20261001-001-TRANSERCO-V2 [1][3]. Sửa số tiền của sao kê phiên bản cũ bị từ chối [1].

Tệp bằng chứng. Tại thời điểm xây dựng và kiểm thử, tệp được chấp nhận là PDF, PNG hoặc JPG, mỗi tệp tối đa 5 MB (5.242.880 byte), tối đa 5 tệp cho một sao kê, và tệp rỗng bị từ chối [3]. Hệ thống tính mã băm SHA-256 và lưu cùng thông tin tệp [1]. Chỉ kế toán của tổ chức sở hữu sao kê được tải lên, và chỉ khi sao kê còn dự thảo [1][4]. Sau khi gửi quyết định từ chối thì không xóa, không thay tệp, và tệp đi theo phiên bản của sao kê [1].

Ví dụ có số, lấy từ bài 500.000 đồng đã chốt. Trong một cửa sổ chia, buýt có 20 lượt lên và 50.000 m, metro có 10 lượt lên và 40.000 m [1]. Số tiền đã chốt là 209.924 đồng cho buýt và 290.076 đồng cho metro, tổng 500.000 đồng [6]. Chức năng này không chia lại tiền, chỉ hiện các số đó: lượt lên là tổng số lượt lên của các dòng phân bổ mà tuyến nhận, cự ly lưu bằng mét và hiện bằng km, nên 50.000 m hiện là 50,0 km và 40.000 m hiện là 40,0 km [1][3].

## 2.3. Luồng xử lý

Xem sao kê:
1. Kế toán hoặc cán bộ điều hành bù trừ mở danh sách sao kê của một kỳ, có thể chọn phiên bản.
2. Hệ thống trả sao kê của đơn vị người gọi. Với người có phạm vi toàn hệ thống, hệ thống trả sao kê của mọi tổ chức [2][3].
3. Khi mở một sao kê, hệ thống tính từ các dòng phân bổ số lượt, số km và số tiền theo từng tuyến, rồi trả kèm danh sách tệp bằng chứng [1][3].
4. Nếu sao kê thuộc tổ chức khác với tổ chức của kế toán thì hệ thống từ chối với mã lỗi 403 [3].

Tải tệp bằng chứng:
1. Kế toán gửi tệp cho sao kê của đơn vị mình.
2. Hệ thống kiểm tra quyền, rồi kiểm tra loại tệp, dung lượng và số tệp đã có [3].
3. Hệ thống tính mã băm SHA-256, lưu tệp trên Supabase Storage rồi ghi một dòng thông tin tệp vào cơ sở dữ liệu [1].
4. Nếu sao kê không còn ở dạng dự thảo thì hệ thống từ chối với mã lỗi 409 [3].

Từ chối, tính lại và xác nhận:
1. Kế toán gửi quyết định từ chối kèm lý do. Sao kê chuyển sang tranh chấp, kỳ giữ nguyên trạng thái đã tính [1].
2. Người lập kỳ yêu cầu tính lại. Nếu người gọi không phải người lập thì hệ thống từ chối với mã lỗi 403 [3].
3. Hệ thống tăng phiên bản, chuyển bộ sao kê cũ sang đã thay thế và lập bộ mới ở dạng dự thảo [1][4].
4. Kế toán của từng tổ chức xác nhận sao kê phiên bản mới. Sao kê đã xác nhận không xác nhận hoặc từ chối lại được, hệ thống trả mã lỗi 409 [3].

Chức năng này chưa có sơ đồ nguồn, nên chương không chèn hình.

## 2.4. Dữ liệu liên quan

Mỗi sao kê gắn với một kỳ bù trừ và một tổ chức. Sao kê lưu phiên bản của kỳ đã sinh ra nó, số sao kê, tổng doanh thu, số tiền phải trả ròng, trạng thái, người và thời điểm xác nhận hoặc từ chối, và ghi chú hoặc lý do [4]. Một kỳ có nhiều sao kê, mỗi sao kê thuộc một kỳ.

Mỗi tệp bằng chứng gắn với một sao kê của một phiên bản cụ thể. Cơ sở dữ liệu không giữ nội dung tệp. Nó giữ tên tệp, loại tệp, dung lượng, khóa lưu trữ, mã băm SHA-256, người tải lên và thời điểm tải lên [4]. Một sao kê có nhiều tệp, mỗi tệp thuộc một sao kê.

Số lượt và số km theo tuyến không có chỗ lưu riêng. Hệ thống đọc từ các dòng phân bổ khi người dùng mở sao kê [4].

Cơ sở dữ liệu có cơ chế chặn sửa số và chặn xóa sao kê hoặc dòng kỳ của phiên bản cũ [4].

## 2.5. Điểm chưa chốt

Chương này không có điểm chưa chốt riêng của chức năng. Các điều chỉnh về loại tệp và số tệp, được ghi nhận sau ngày kiểm thử, được nêu ở mục 3.5 của chương 3.

**Kết đoạn.** Chương 2 nêu tám yêu cầu, các quy tắc về phạm vi xem, xác nhận, tính lại và tệp bằng chứng, ví dụ bài 500.000 đồng, ba luồng xử lý và dữ liệu liên quan.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Chia doanh thu và duyệt, phiên bản 0.4, mục 3 (yêu cầu UP-CLR-13, 14, 19, 20, 23, 29) và mục 4 (kiểm tra). (docs/specs/kien/srs-08-bu-tru.md)
[2] Đặc tả Đăng nhập và phân quyền, yêu cầu UP-IAM-11 và mục kiểm tra tương ứng. (docs/specs/kien/srs-01-dang-nhap.md)
[3] Bản phân tích yêu cầu của chức năng xác nhận sao kê, được duyệt ngày 01/11/2026, mục 1.1 đến 1.4. (.vibe/UNI-67/SPECS.md)
[4] Thiết kế cơ sở dữ liệu phần Chia doanh thu và duyệt, mục 4.10 (sao kê nhà vận hành) và mục 4.14 (tệp bằng chứng). (docs/database/08-revenue-clearing.md)
[5] Đặc tả yêu cầu phần Chia doanh thu và duyệt, mục 3.3 (máy trạng thái của kỳ). (docs/specs/kien/srs-08-bu-tru.md)
[6] Thiết kế cơ sở dữ liệu phần Chia doanh thu và duyệt, mục 7 (bài 500.000 đồng, 209.924 + 290.076 = 500.000). (docs/database/08-revenue-clearing.md)
