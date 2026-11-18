Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-67
Nguồn tham chiếu: Đặc tả yêu cầu phần Chia doanh thu và duyệt v0.4 (docs/specs/kien/srs-08-bu-tru.md); Đặc tả Đăng nhập và phân quyền (docs/specs/kien/srs-01-dang-nhap.md); Thiết kế cơ sở dữ liệu Chia doanh thu mục 4.10 và 4.14 (docs/database/08-revenue-clearing.md); Quyết định 3680/QĐ-UBND (docs/database/can-cu-qd-3680.md)

# Chương 1 — Xác nhận sao kê và tệp bằng chứng của nhà vận hành

Chương này nêu bài toán mà chức năng giải quyết, các quy định làm căn cứ, mục tiêu cần đạt và phạm vi đã làm. Chức năng cho kế toán của từng nhà vận hành xem sao kê của đơn vị mình, xác nhận hoặc từ chối sao kê, đính kèm tệp bằng chứng khi từ chối, và cho người lập kỳ tính lại kỳ bù trừ.

## 1.1. Bài toán

Sau mỗi kỳ bù trừ, hệ thống lập cho mỗi tổ chức tham gia bù trừ một sao kê. Sao kê gom các dòng chia doanh thu của tổ chức đó thành tổng doanh thu và số tiền phải trả ròng. Đây là con số mà nhà vận hành nhìn vào để biết mình được trả bao nhiêu [4].

Một con số tiền đứng riêng không đủ để nhà vận hành kiểm tra. Người phụ trách đã trả lời ngày 17/10/2026 rằng sao kê phải hiện số lượt lên và tổng cự ly theo từng tuyến, vì hai số này là căn cứ để nhà vận hành đối soát [2]. Người phụ trách cũng trả lời cùng ngày rằng nhà vận hành có xác nhận sao kê của mình trước khi kỳ được trình duyệt [2].

Chức năng này làm bốn việc. Thứ nhất, kế toán xem sao kê theo từng tuyến, chỉ trong phạm vi tổ chức của mình. Thứ hai, kế toán xác nhận sao kê hoặc từ chối kèm lý do. Thứ ba, khi từ chối, kế toán có thể gửi tệp làm bằng chứng, và hệ thống lưu mã băm của tệp để phát hiện việc sửa tệp về sau. Thứ tư, người lập kỳ tính lại kỳ sau khi có sao kê bị từ chối, còn bộ sao kê cũ được giữ nguyên để tra cứu [2][4].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định làm căn cứ cho chức năng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Thanh toán bù trừ tập trung | Trung tâm quản lý và điều hành giao thông thành phố vận hành trung tâm thanh toán bù trừ và thanh toán tập trung với các đơn vị vận hành | Quyết định 3680/QĐ-UBND, Điều 19.1 [1] |
| Phân bổ doanh thu theo tuyến | Doanh thu được phân bổ chính xác cho từng tuyến và từng đơn vị vận hành | Quyết định 3680/QĐ-UBND, Điều 15.4 [1] |
| Số liệu trên sao kê | Sao kê hiện theo từng tuyến và phương thức: số lượt lên, tổng cự ly và số tiền của tuyến đó. Cự ly lưu bằng mét, màn hình hiện bằng km | Yêu cầu UP-CLR-19 [2] |
| Phạm vi của kế toán nhà vận hành | Kế toán chỉ xác nhận hoặc từ chối sao kê của tổ chức mình. Kế toán tổ chức này xác nhận sao kê của tổ chức khác thì bị từ chối | Yêu cầu UP-IAM-11 [3] |
| Xác nhận và từ chối | Kế toán xác nhận hoặc từ chối sao kê của tổ chức mình. Từ chối phải ghi lý do | Yêu cầu UP-CLR-13 [2] |
| Kỳ khi có sao kê bị từ chối | Kỳ vẫn ở trạng thái đã tính và không trình duyệt được cho đến khi người lập tính lại | Yêu cầu UP-CLR-14 [2] |
| Giữ phiên bản cũ | Sao kê của phiên bản cũ giữ nguyên số tiền, sản lượng, người xác nhận hoặc từ chối, thời điểm và lý do. Không sửa, không xóa | Yêu cầu UP-CLR-20 [2] |
| Tệp bằng chứng | Lưu tệp trên Supabase Storage và lưu mã băm SHA-256 của tệp vào cơ sở dữ liệu. Sau khi gửi quyết định từ chối thì không xóa, không thay tệp | Yêu cầu UP-CLR-29 [2] |

Quyết định 3680/QĐ-UBND không quy định quy trình hai cấp duyệt. Hai cấp duyệt là quyết định thiết kế của nhóm [5].

## 1.3. Mục tiêu của chức năng

1. Kế toán nhà vận hành chỉ xem được sao kê của tổ chức mình, còn cán bộ điều hành bù trừ xem được sao kê của mọi tổ chức. Mục 2.2 nêu quy tắc, mục 3.3 nêu kết quả kiểm thử.
2. Sao kê hiện số lượt và số km theo tuyến, và bài 500.000 đồng cho đúng số đã chốt. Xem mục 2.2 và mục 3.3.
3. Kế toán xác nhận hoặc từ chối được sao kê, và việc từ chối giữ kỳ lại. Xem mục 2.2 và mục 3.3.
4. Người lập kỳ tính lại được kỳ, và phiên bản cũ vẫn xem được. Xem mục 2.2 và mục 3.3.
5. Tệp bằng chứng được kiểm tra loại, dung lượng, số lượng, được lưu cùng mã băm và bị khóa sau khi gửi quyết định. Xem mục 2.2 và mục 3.3.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Xem danh sách và chi tiết sao kê, có lọc theo phiên bản của kỳ [6].
- Xác nhận, từ chối sao kê, và tính lại kỳ [6].
- Tải lên, tải xuống, xóa tệp bằng chứng, lưu trên Supabase Storage [6].

Đã thiết kế nhưng chưa xây dựng trong chức năng này:
- Màn hình giao diện: chức năng chỉ làm phần máy chủ [6].
- Trình duyệt và phê duyệt hai cấp của trung tâm điều hành và các Sở: thuộc chức năng kế tiếp [6].
- Lưu trữ trên Amazon S3 hoặc Google Cloud Storage: giai đoạn đầu dùng Supabase Storage [6].

**Kết đoạn.** Chương 1 nêu bài toán đối soát sao kê của nhà vận hành, tám quy định làm căn cứ, năm mục tiêu và phạm vi đã xây dựng.

## Tài liệu tham chiếu

[1] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của Ủy ban nhân dân thành phố Hà Nội, Điều 15.4 và Điều 19.1. (docs/database/can-cu-qd-3680.md)
[2] Đặc tả yêu cầu phần Chia doanh thu và duyệt, phiên bản 0.4, mục 3 (yêu cầu UP-CLR-13, 14, 19, 20, 29) và mục 5.1 (câu trả lời ngày 17/10/2026). (docs/specs/kien/srs-08-bu-tru.md)
[3] Đặc tả Đăng nhập và phân quyền, yêu cầu UP-IAM-11. (docs/specs/kien/srs-01-dang-nhap.md)
[4] Thiết kế cơ sở dữ liệu phần Chia doanh thu và duyệt, mục 4.10 (sao kê nhà vận hành) và mục 4.14 (tệp bằng chứng). (docs/database/08-revenue-clearing.md)
[5] Tổng hợp văn bản căn cứ, dòng về Quyết định 3680/QĐ-UBND: văn bản không quy định hai cấp duyệt bù trừ. (docs/database/van-ban-can-cu.md)
[6] Bản phân tích yêu cầu của chức năng xác nhận sao kê, được duyệt ngày 01/11/2026, mục 1 và mục 2. (.vibe/UNI-67/SPECS.md)
