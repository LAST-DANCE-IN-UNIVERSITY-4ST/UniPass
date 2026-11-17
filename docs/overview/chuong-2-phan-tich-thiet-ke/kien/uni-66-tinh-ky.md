Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-66
Nguồn tham chiếu: Đặc tả yêu cầu Chia doanh thu và duyệt [docs/specs/kien/srs-08-bu-tru.md]; Đặc tả nhiệm vụ tính kỳ [.vibe/UNI-66/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-66/PLAN.md]; Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 4.3 đến 4.10, 6 và 7 [docs/database/08-revenue-clearing.md]; Giao diện giữa các module, mục 2.1 [docs/specs/architecture/03-giao-dien-module.md]

# Chương 2 — Phân tích và thiết kế tạo và tính kỳ

Chương này nêu các ca sử dụng, quy tắc tạo và tính kỳ kèm ví dụ có số, luồng xử lý, dữ liệu được ghi và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Tác nhân chính là người lập kỳ, tức người có quyền chạy kỳ bù trừ. Người triển khai là tác nhân phụ: họ bật việc nạp dữ liệu trình diễn bằng một biến môi trường [1][2].

Bảng 2.1. Ca sử dụng của việc tạo và tính kỳ

| Ca sử dụng | Tác nhân | Yêu cầu | Căn cứ |
|---|---|---|---|
| Tạo kỳ tháng | Người lập kỳ | UP-CLR-17, UP-CLR-23, UP-CLR-24 | [3] |
| Tính kỳ | Người lập kỳ, chỉ người đã tạo kỳ đó | UP-CLR-02, UP-CLR-11, UP-CLR-12, UP-CLR-18, UP-CLR-21, UP-CLR-25 | [3][2] |
| Xem một kỳ, xem danh sách kỳ | Người lập kỳ | Câu hỏi về nội dung xem kỳ trong đặc tả nhiệm vụ | [2] |
| Nạp dữ liệu trình diễn | Người triển khai | Câu hỏi về dữ liệu trình diễn trong đặc tả nhiệm vụ | [2] |

Từ ngày 05/11/2026, việc xem kỳ cần quyền đọc kỳ, có lọc theo tổ chức: người có phạm vi toàn bộ thấy kỳ đầy đủ, kế toán nhà vận hành chỉ thấy đầu kỳ cùng sao kê và dòng của đơn vị mình [4].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Trong phần này, "kỳ nháp" là kỳ mới tạo, chưa tính; "đã tính" là kỳ sau khi tính xong.

Quy tắc tạo kỳ:
- Phạm vi đợt này chỉ có kỳ tháng, loại thường. Người lập được tạo kỳ cho tháng hiện tại theo giờ Việt Nam hoặc tháng đã qua; tháng chưa tới bị từ chối [5][2].
- Mỗi tháng chỉ có một kỳ thường chưa bị hủy; tạo kỳ thứ hai bị từ chối [6].
- Số hiệu kỳ có dạng ngày đầu kỳ cộng số thứ tự ba chữ số; số hiệu sao kê gồm số hiệu kỳ, mã tổ chức và version [7].
- Kỳ mới ở trạng thái nháp, version 1, mã băm gồm 64 chữ số 0 (nghĩa là chưa tính), các tổng bằng 0 và người lập là người tạo [2].

Quy tắc tính kỳ:
- Chỉ người tạo kỳ được tính kỳ, và chỉ tính được kỳ đang nháp [2].
- Kỳ nhận cửa sổ phân bổ đã tính, chưa thuộc kỳ nào, có ngày cuối nằm trong kỳ. Cửa sổ đang tính, bị hủy hoặc đã thuộc kỳ khác bị bỏ qua [8][2].
- Cửa sổ có tổng trọng số bằng 0 (không phân bổ được) được kỳ nhận và đánh dấu nhưng không sinh dòng. Cửa sổ phân bổ thẳng theo phạm vi tuyến làm tính kỳ dừng [8][2].
- Mỗi dòng phân bổ có tiền thành một dòng kỳ loại phân bổ vé thời gian, nguồn tiền là hành khách, chiều ghi có, giữ nguyên số tiền [2].
- Mỗi dòng cước vé lượt theo (tổ chức, tuyến, ngày vận hành) có tiền thành một dòng kỳ loại vé lượt, ghi ngày vận hành nguồn [9][2].
- Dòng 0 đồng không được ghi, nhưng mã chuyến của dòng cước 0 đồng vẫn vào mã băm [2].
- Dòng của tổ chức không tham gia bù trừ làm tính kỳ dừng với lỗi 422, kể cả dòng 0 đồng: hệ thống kiểm tổ chức trước rồi mới bỏ dòng 0 đồng [2].
- Mỗi tổ chức tham gia bù trừ có một sao kê nháp, kể cả khi bằng 0. Doanh thu của sao kê bằng tổng các dòng ghi có của tổ chức; trợ giá, tiền mặt và khấu trừ bằng 0; số phải trả ròng bằng doanh thu cộng trợ giá, trừ tiền mặt, trừ khấu trừ [10][2].
- Tổng kỳ: doanh thu và số phải trả ròng là tổng của các sao kê; ba tổng còn lại bằng 0. Không làm tròn ở bước nào [2].
- Mã băm đầu vào là SHA-256 của danh sách mã phân bổ (sắp theo chữ) rồi danh sách mã chuyến vé lượt (sắp theo số), mỗi mã một dòng kèm ký hiệu loại, nối bằng xuống dòng, mã hóa UTF-8, viết hex chữ thường. Kỳ không có đầu vào thì băm chuỗi rỗng [11][2].
- Các cửa sổ kỳ đã nhận được đánh dấu là đã vào kỳ. Nếu một cửa sổ đã đổi giữa chừng, cả lần tính bị hủy [8][2].

Ví dụ có số, theo thiết kế cơ sở dữ liệu [12]. Công thức phần của một tuyến là giá vé cần phân bổ nhân trọng số của tuyến, chia tổng trọng số của mọi tuyến, trong đó trọng số của một tuyến bằng số lần lên nhân giá mở cửa, cộng cự ly nhân giá mỗi km [13]. Với vé 300.000 đồng, metro có trọng số 651.200 và xe buýt có trọng số 250.800, tổng 902.000; phần của metro là 216.585 đồng và phần của xe buýt là 83.415 đồng, cộng đúng 300.000 đồng [12]. Với vé tháng 500.000 đồng trong một cửa sổ, xe buýt được 209.924 đồng và metro được 290.076 đồng, cộng đúng 500.000 đồng [12].

Kỳ không tự chia các số này. Nó chép từng dòng phân bổ thành một dòng kỳ, nên tổng dòng của mỗi nhà vận hành bằng đúng tổng tiền đã phân bổ cho nhà vận hành đó [8][14]. Với vé lượt, các số ví dụ là 8.595 đồng và 18.625 đồng cho hai chuyến metro tuyến 2A, mỗi chuyến thành một dòng [15][14].

Yêu cầu về hệ thống:
- Tính kỳ là một giao dịch: lỗi ở bất kỳ bước nào thì kỳ vẫn ở trạng thái nháp và không ghi gì [16].
- Kỳ bị khóa trong lúc tính, nên hai lần tính cùng lúc không cùng qua được bước kiểm trạng thái nháp. Hai lần tạo kỳ cùng tháng cùng lúc bị ràng buộc duy nhất của cơ sở dữ liệu chặn, trả lỗi 409 [16][6].
- Tạo kỳ và tính kỳ cần quyền chạy kỳ [3].
- Tạo kỳ và tính kỳ được ghi vào nhật ký hệ thống [2].

## 2.3. Luồng xử lý

Luồng tính kỳ theo thứ tự xử lý của máy chủ [16][2]:
1. Người lập gửi yêu cầu tính một kỳ.
2. Máy chủ khóa kỳ, kiểm người gọi là người tạo kỳ và kỳ đang nháp. Không thấy kỳ thì trả 404; người khác thì trả 403; kỳ không nháp thì trả 409.
3. Máy chủ đọc các cửa sổ phân bổ của kỳ từ phân hệ Thu và cước vé lượt trong kỳ từ phân hệ Đo.
4. Phần tính thuần (không phụ thuộc cơ sở dữ liệu) tạo các dòng kỳ, số của từng sao kê, tổng kỳ và danh sách mã được nhận.
5. Máy chủ ghi các sao kê nháp trước, rồi các dòng kỳ đã có sẵn mã sao kê, để qua được các luật khóa của cơ sở dữ liệu.
6. Máy chủ tính mã băm đầu vào, ghi tổng kỳ, mã băm và trạng thái đã tính.
7. Máy chủ đánh dấu các phân bổ đã nhận. Nếu số phân bổ đánh dấu được ít hơn số cần, vì phân bổ vừa đổi, máy chủ trả 409 và hủy cả giao dịch; kỳ vẫn nháp và không còn sao kê hay dòng nào.

Luồng tạo kỳ đơn giản hơn: người lập gửi tháng cần tạo, máy chủ kiểm tháng và kiểm tháng đó chưa có kỳ thường, rồi ghi một kỳ nháp [5][6].

Không có sơ đồ nào được vẽ cho nhiệm vụ này, nên các bước trên được viết thẳng từ đặc tả và kế hoạch.

## 2.4. Dữ liệu liên quan

Kỳ ghi vào ba nhóm dữ kiện của module Chia, và đánh dấu một nhóm của module Thu [2][16]:
- Kỳ bù trừ: số hiệu, loại, tháng, version, trạng thái, mã băm đầu vào, mã công thức, năm tổng tiền, người tính và thời điểm tính [2]. Mã công thức của đợt này là bản công thức của Quyết định 3316/QĐ-UBND năm 2025 [2].
- Sao kê nhà vận hành: số hiệu sao kê, version, tổ chức, năm số tiền và trạng thái nháp. Một kỳ có nhiều sao kê, mỗi tổ chức bù trừ một sao kê cho mỗi version [2].
- Dòng kỳ: version, sao kê chứa dòng, tổ chức, tuyến, loại doanh thu, nguồn tiền, chiều ghi, số tiền, và nguồn là mã phân bổ hoặc ngày vận hành [2].
- Phân bổ của module Thu: trạng thái chuyển thành đã vào kỳ và gắn mã kỳ, qua giao diện của module Thu [2].

Dữ liệu trình diễn do bộ nạp dữ liệu tạo khi bật biến môi trường, gồm: hai tuyến tạm (một xe buýt, một metro); một hành khách trình diễn không có tài khoản đăng nhập; một ví trả trước; hai vé tháng trình diễn; và hai bài phân bổ. Bài 300.000 đồng có metro 44 lượt, 352.000 mét, 216.585 đồng và xe buýt 44 lượt, 264.000 mét, 83.415 đồng. Bài 500.000 đồng có xe buýt 20 lượt, 50.000 mét, 209.924 đồng và metro 10 lượt, 40.000 mét, 290.076 đồng [2][12].

Không bảng hay cột nào bị xóa, đổi tên hay chuyển chủ, và không có thay đổi cấu trúc dữ liệu nào [2]. Hai điểm khác dự kiến ban đầu: hai vé trình diễn gắn với một hành khách và một ví trình diễn, vì cơ sở dữ liệu bắt vé tháng phải có người giữ vé xác định; và bản cài đặt tạm của cước vé lượt trả danh sách rỗng, vì bộ nạp dữ liệu không ghi chuyến và luật chuyến nào được tính thuộc phân hệ Đo [2].

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt trong phạm vi đã xây dựng. Hai bản cài đặt tạm sẽ được thay khi phân hệ Thu và phân hệ Đo viết bản thật [2][17].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu các ca sử dụng, quy tắc tạo và tính kỳ cùng ví dụ phân bổ 300.000 đồng và 500.000 đồng, bảy bước tính kỳ, dữ liệu được ghi và dữ liệu trình diễn.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu Chia doanh thu và duyệt (UP-SRS-08), bản 0.4, 04/11/2026, mục 1.3 (người dùng, người lập kỳ). (docs/specs/kien/srs-08-bu-tru.md)
[2] Đặc tả nhiệm vụ tính kỳ, mục 1 (các dòng B1 đến B36) và mục 4 (câu hỏi, câu trả lời của người phụ trách ngày 31/10/2026). (.vibe/UNI-66/SPECS.md)
[3] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3 (các yêu cầu UP-CLR-02, 11, 12, 17, 18, 21, 23, 24, 25).
[4] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-35 (đọc kỳ cần quyền đọc, lọc theo tổ chức).
[5] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-24 (chỉ có kỳ tháng, tạo kỳ cho tháng hiện tại).
[6] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-17 (một kỳ mỗi tháng).
[7] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-23 (mẫu số hiệu kỳ và sao kê).
[8] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-11 và UP-CLR-12 (kỳ nhận phân bổ, tổng dòng bằng tổng phân bổ).
[9] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-02 (dòng vé lượt).
[10] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ (08-revenue-clearing), mục 4.10 (số phải trả ròng). (docs/database/08-revenue-clearing.md)
[11] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-21 (mã băm đầu vào).
[12] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ, mục 7 (ví dụ kiểm chứng vé 300.000 đồng và vé tháng 500.000 đồng). (docs/database/08-revenue-clearing.md)
[13] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND thành phố Hà Nội, mục 3.4, công thức DTi, được tóm tắt ở mục 2.7 của tài liệu căn cứ. (docs/database/can-cu-qd-3316.md, mục 2.7)
[14] Bản ghi kết quả kiểm thử tính kỳ, các ca kiểm tra dòng phân bổ và dòng vé lượt. (.vibe/UNI-66/TEST.md)
[15] Quyết định 3316/QĐ-UBND, giá lượt metro tuyến 2A thanh toán điện tử, ga 1 đến ga 2 và ga 1 đến ga 12. (docs/database/can-cu-qd-3316.md, mục 2.3 và 4.1)
[16] Kế hoạch cài đặt tính kỳ, mục 2.1 (luật trong một giao dịch tính kỳ). (.vibe/UNI-66/PLAN.md)
[17] Giao diện giữa các module, mục 2.1 (hai giao diện chốt ở nhiệm vụ này, bản cài đặt thật của bên cung cấp). (docs/specs/architecture/03-giao-dien-module.md)
