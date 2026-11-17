Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-66
Nguồn tham chiếu: Đặc tả yêu cầu Chia doanh thu và duyệt [docs/specs/kien/srs-08-bu-tru.md]; Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.3 đến 4.10, 6 và 7 [docs/database/08-revenue-clearing.md]; Quyết định 3680/QĐ-UBND [docs/database/can-cu-qd-3680.md]; Quyết định 3316/QĐ-UBND [docs/database/can-cu-qd-3316.md]; Giao diện giữa các module [docs/specs/architecture/03-giao-dien-module.md]; Đặc tả nhiệm vụ tính kỳ [.vibe/UNI-66/SPECS.md]

# Chương 1 — Tạo và tính kỳ bù trừ tháng

Chương này nêu tiền của kỳ bù trừ tháng đến từ đâu, được gom thành sao kê thế nào, vì sao kỳ chỉ cộng số mà không chia lại, và phạm vi đã làm.

## 1.1. Bài toán

Mỗi tháng, Trung tâm Quản lý và Điều hành giao thông thành phố phải thanh toán bù trừ với các đơn vị vận hành [1], và doanh thu phải chia cho từng tuyến, từng đơn vị [2]. Kết quả của một tháng là một kỳ bù trừ: số tiền của từng nhà vận hành kèm căn cứ theo tuyến.

Tiền của một tháng vào kỳ theo hai đường. Vé lượt được ghi thẳng cho tuyến đã đi, không chia lại; mỗi bộ ba gồm tổ chức, tuyến và ngày vận hành là một dòng [3][4]. Vé thời gian (vé ngày, tuần, tháng) dùng chung nhiều tuyến nên phải chia về các tuyến theo công thức DTi của Quyết định 3316/QĐ-UBND [5]. Việc chia này do phân hệ Thu làm và cho ra các dòng phân bổ theo tuyến và theo cửa sổ, là phần thời hạn vé nằm trong một tháng dương lịch [6][7]. Kỳ tháng nhận mọi cửa sổ có ngày cuối nằm trong tháng và chưa thuộc kỳ nào [8].

Kỳ gom các dòng thành một sao kê cho mỗi nhà vận hành tham gia bù trừ, kể cả khi mọi số bằng 0 [9]. Số phải trả ròng của sao kê bằng doanh thu, cộng trợ giá, trừ tiền mặt đã thu, trừ khoản khấu trừ [10]. Ở phạm vi của đợt này, trợ giá, tiền mặt và khấu trừ đều bằng 0, và doanh thu vé miễn phí không được tính [11]. Kỳ cũng lưu một mã băm của tập dữ liệu đầu vào để các bước duyệt sau biết dữ liệu có bị đổi hay không [12][13].

Chức năng này cho người lập kỳ tạo kỳ tháng rồi tính kỳ. Mỗi tháng chỉ có một kỳ thường chưa bị hủy [14]. Số hiệu kỳ có dạng ngày đầu kỳ cộng số thứ tự; kỳ tháng 10/2026 đầu tiên là CLR-20261001-001 [15]. Khi nhiệm vụ này làm, hai phân hệ cung cấp dữ liệu (Thu cho phân bổ, Đo cho cước vé lượt) chưa xong, nên nhiệm vụ viết giao diện gọi hai phân hệ đó, kèm một bản cài đặt tạm và một bộ dữ liệu trình diễn [16].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định đặt ra yêu cầu cho việc tính kỳ

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Thanh toán bù trừ | Trung tâm Quản lý và Điều hành giao thông thành phố tổ chức thanh toán bù trừ tập trung với các đơn vị vận hành | Quyết định 3680/QĐ-UBND, Điều 19 khoản 1 [1] |
| Chia doanh thu | Phân chia doanh thu chính xác cho từng tuyến và từng đơn vị | Quyết định 3680/QĐ-UBND, Điều 15 khoản 4 [2] |
| Chia giá vé thời gian | Vé ngày, tuần, tháng liên tuyến và vé đa phương thức chia theo DTi của từng tuyến, cộng DTi của từng người mua cho tuyến đó | Quyết định 3316/QĐ-UBND, mục 3.4 [5] |
| Vé lượt | Giao thẳng cho tuyến của chuyến, gồm giá mở cửa và giá theo cự ly | Quyết định 3316/QĐ-UBND, mục 3.4 [5]; yêu cầu UP-CLR-02 [3] |
| Kỳ chỉ cộng số | Tổng dòng phân bổ của mỗi tổ chức trong kỳ bằng tổng tiền đã phân bổ cho tổ chức đó | Yêu cầu UP-CLR-12 [17] |
| Mỗi tháng một kỳ | Mỗi tháng chỉ có một kỳ thường chưa bị hủy; phạm vi đợt này chỉ có kỳ tháng, được tạo cho tháng hiện tại | Yêu cầu UP-CLR-17 và UP-CLR-24 [14][18] |
| Sao kê cho mọi tổ chức bù trừ | Mỗi tổ chức tham gia bù trừ có một sao kê trong mỗi version của kỳ, kể cả khi mọi số bằng 0 | Yêu cầu UP-CLR-25 [9] |
| Mã băm đầu vào | Mã SHA-256 của các mã phân bổ và mã chuyến vé lượt mà kỳ nhận, sắp tăng dần | Yêu cầu UP-CLR-21 [12] |
| Số hiệu | Số hiệu kỳ và số hiệu sao kê theo mẫu cố định | Yêu cầu UP-CLR-23 [15] |

## 1.3. Mục tiêu của chức năng

1. Người lập kỳ tạo được kỳ tháng, mỗi tháng một kỳ, tháng chưa tới bị từ chối [14][18][19]. Kết quả ở mục 3.3 và 3.4.
2. Tính kỳ ghi đúng các dòng từ phân bổ và vé lượt, không chia lại, tổng dòng của mỗi tổ chức bằng tổng tiền đã phân bổ [17][5]. Kết quả ở mục 3.3 và 3.4.
3. Mỗi tổ chức tham gia bù trừ có một sao kê, kể cả khi bằng 0 [9]. Kết quả ở mục 3.3 và 3.4.
4. Kỳ lưu mã băm đầu vào và đánh dấu các phân bổ đã nhận để một cửa sổ không vào hai kỳ [12][8]. Kết quả ở mục 3.3 và 3.4.
5. Dữ liệu trình diễn tạo ra đúng các số đã chốt của hai bài phân bổ [16]. Kết quả ở mục 3.3 và 3.4.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Tạo kỳ tháng, tính kỳ lần đầu, xem một kỳ và xem danh sách kỳ [16].
- Giao diện gọi phân hệ Thu (phân bổ) và phân hệ Đo (cước vé lượt) cùng bản cài đặt tạm, và bộ dữ liệu trình diễn bật bằng một biến môi trường [16][19].

Đã thiết kế nhưng chưa xây dựng:
- Tính lại kỳ (version tăng, sao kê cũ bị thay thế), xác nhận sao kê, trình duyệt, duyệt và bằng chứng. Các việc này thuộc nhiệm vụ sau [20].
- Hiển thị sản lượng theo tuyến trên sao kê [20].
- Bản thật của phân bổ (Tuấn Anh) và của cước vé lượt (Bảo), công thức DTi và chia theo tháng. Bản cài đặt tạm của cước vé lượt trả danh sách rỗng, nên kỳ trình diễn chưa có dòng vé lượt [20][16].
- Dòng tiền mặt, khấu trừ, trợ giá, kỳ theo ngày và kỳ điều chỉnh [20].
- Màn hình chốt kỳ [20].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu hai đường tiền vào kỳ bù trừ tháng, chín quy định ở Bảng 1.1, năm mục tiêu cần kiểm và phạm vi đã xây dựng hay chưa xây dựng.

## Tài liệu tham chiếu

[1] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, Quy định về hệ thống thu soát vé tự động liên thông, Điều 19 khoản 1. (docs/database/can-cu-qd-3680.md, mục 2)
[2] Quyết định 3680/QĐ-UBND ngày 16/07/2024, Điều 15 khoản 4. (docs/database/can-cu-qd-3680.md, mục 2)
[3] Đặc tả yêu cầu Chia doanh thu và duyệt (UP-SRS-08), bản 0.4, 04/11/2026, mục 3, yêu cầu UP-CLR-02 (vé lượt ghi trực tiếp cho tuyến). (docs/specs/kien/srs-08-bu-tru.md)
[4] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ (08-revenue-clearing), mục 4.9 và 6, bước 2 (dòng vé lượt). (docs/database/08-revenue-clearing.md)
[5] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND thành phố Hà Nội về phương án vé liên thông, mục 3.4 của quy định, được tóm tắt ở mục 2.7 của tài liệu căn cứ. (docs/database/can-cu-qd-3316.md, mục 2.7)
[6] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 1.5 (định nghĩa DTi và cửa sổ phân bổ).
[7] Giao diện giữa các module, mục 2, dòng PassAllocation (phân hệ Thu cung cấp, phân hệ Chia dùng). (docs/specs/architecture/03-giao-dien-module.md)
[8] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-11 (kỳ nhận phân bổ).
[9] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-25 (sao kê cho mọi tổ chức bù trừ).
[10] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.10 (công thức số phải trả ròng của sao kê). (docs/database/08-revenue-clearing.md)
[11] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-18 (đợt này không tính vé miễn phí, trợ giá bằng 0).
[12] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-21 (mã băm đầu vào).
[13] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-26 (kiểm lại mã băm khi duyệt).
[14] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-17 (một kỳ mỗi tháng).
[15] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-23 (mẫu số hiệu kỳ và sao kê).
[16] Đặc tả nhiệm vụ tính kỳ, mục 1 (giao diện với module khác, dữ liệu trình diễn, tạo kỳ, tính kỳ), phiên bản đã duyệt 31/10/2026. (.vibe/UNI-66/SPECS.md)
[17] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-12 (kỳ chỉ cộng số).
[18] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-24 (chỉ có kỳ tháng).
[19] Đặc tả nhiệm vụ tính kỳ, mục 4, các câu hỏi và câu trả lời của người phụ trách ngày 31/10/2026 (tháng được tạo kỳ, biến môi trường của dữ liệu trình diễn). (.vibe/UNI-66/SPECS.md)
[20] Đặc tả nhiệm vụ tính kỳ, mục 2 (ngoài phạm vi). (.vibe/UNI-66/SPECS.md)
