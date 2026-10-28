# Mở đầu — mục 1.1. Giới thiệu đề tài

Bản lưu trong Git của mục 1.1 trên Google Docs báo cáo. Trang mở đầu do Bảo chấp bút ([00-phan-cong.md](00-phan-cong.md)). Ngày 28/10/2026 Kiên viết mục 1.1 theo yêu cầu của chính Kiên; Bảo đọc lại và sửa. Mỗi câu dẫn về một file nguồn ở cột cuối bảng "Nguồn của từng ý".

## 1.1. Giới thiệu đề tài

### 1.1.1. Lý do chọn đề tài

Vận tải hành khách công cộng có trợ giá ở Hà Nội gồm hai phương thức chính: xe buýt và đường sắt đô thị (metro). Ngày 27/06/2025, UBND thành phố ban hành Quyết định 3316/QĐ-UBND về phương án vé liên thông đa phương thức. Quyết định này được đính chính bởi Quyết định 3553/QĐ-UBND ngày 30/06/2025. Từ 01/09/2026, vé ngày, vé tuần và vé tháng đa phương thức dùng chung trên toàn bộ xe buýt có trợ giá và hai tuyến metro 2A (Cát Linh – Hà Đông), 3.1 (Nhổn – Cầu Giấy).

Khi một vé dùng chung cho nhiều tuyến của nhiều đơn vị vận hành, hệ thống bán vé và thu soát vé phải giải quyết bốn vấn đề:

- **Định danh hành khách.** Mỗi thẻ vé liên thông gắn với một tài khoản giao thông (QĐ 3680/QĐ-UBND, Điều 2.8). Theo quy trình Trung tâm Quản lý và Điều hành giao thông (Trung tâm QL&ĐH GT) đang áp dụng, một tài khoản tại một thời điểm chỉ có một thẻ đang dùng: thẻ ảo trên điện thoại hoặc thẻ vật lý. Mã QR của thẻ ảo đổi mỗi 30 giây.
- **Tính cước đúng công thức.** Giá vé lượt bằng giá mở cửa cộng cự ly nhân giá 1 km: xe buýt 3.000 đồng + 450 đồng/km, metro 8.000 đồng + 850 đồng/km (QĐ 3316, Phụ lục I, mục 3.2.1). Thanh toán điện tử tính theo cự ly thực tế, kể cả phần lẻ kilômét, không làm tròn. Thanh toán tiền mặt làm tròn lên hàng nghìn. Với xe buýt thanh toán điện tử, hệ thống tạm giữ cước đến cuối tuyến khi khách lên xe và hoàn phần thừa khi khách xuống xe.
- **Chính sách miễn, giảm.** Người có công, người khuyết tật, người cao tuổi (từ đủ 60 tuổi), trẻ em dưới 6 tuổi và nhân khẩu thuộc hộ nghèo được miễn vé. Học sinh, sinh viên và công nhân khu công nghiệp được giảm 50% giá vé tháng (Nghị quyết 07/2019/NQ-HĐND). Ngoài ra, khách đi xe buýt được miễn cước khi điểm lên nằm trong Vành đai 1, từ 01/07/2026 đến 30/06/2027, trừ xe buýt du lịch.
- **Bù trừ doanh thu.** Tiền một vé đa phương thức phải chia cho các tuyến mà hành khách đã đi, theo công thức DTi dựa trên số lần lên xe và cự ly đi trên từng tuyến (QĐ 3316, Phụ lục I, mục 3.4). QĐ 3680/QĐ-UBND ngày 16/07/2024 yêu cầu hệ thống thu soát vé tự động (AFC) phân tích bù trừ doanh thu để chia chính xác cho từng tuyến, từng đơn vị vận hành (Điều 15, khoản 4), và giao Trung tâm QL&ĐH GT vận hành trung tâm thanh toán bù trừ (Điều 19.1).

Bù trừ doanh thu là bài toán lõi. Tổng các phần chia phải bằng đúng giá vé đã bán, tính đến từng đồng, và kết quả chia phải được duyệt trước khi chốt.

Đề tài có văn bản pháp lý và bảng giá công bố để đối chiếu từng con số, nên phù hợp để nhóm áp dụng kiến thức phân tích thiết kế hệ thống, cơ sở dữ liệu và lập trình web vào một bài toán thực tế. Vì vậy nhóm chọn đề tài xây dựng UniPass, hệ thống vé theo tài khoản (Account-Based Ticketing, ABT) liên thông và bù trừ doanh thu cho giao thông công cộng Hà Nội. Trong mô hình ABT, tài khoản giữ số dư và vé; thẻ chỉ là cách chạm vào tài khoản đó.

### 1.1.2. Mục tiêu làm đề tài

**Mục tiêu tổng quát.** Xây dựng hệ thống UniPass ở mức demo, trong đó một người dân Hà Nội có một hồ sơ, một thẻ đang dùng và đi được cả xe buýt lẫn metro. Cuối kỳ, tiền vé được chia đúng cho từng đơn vị vận hành và qua hai cấp duyệt.

**Mục tiêu cụ thể.** Các mục tiêu đi theo dòng tiền của hệ thống: thu tiền, đo chuyến đi, phân bổ doanh thu, rồi chốt kỳ và duyệt.

1. **Thu tiền.** Tính giá vé lượt theo công thức của QĐ 3316 tại một nơi duy nhất trong hệ thống. Quản lý ví bằng sổ cái chỉ ghi thêm, không sửa dòng cũ. Bán ba vé đa phương thức: vé ngày 50.000 đồng, vé tuần 200.000 đồng, vé tháng 500.000 đồng (phổ thông) hoặc 250.000 đồng (ưu tiên). Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần.
2. **Đo chuyến đi.** Quản lý tuyến, điểm dừng, hành khách và đối tượng ưu đãi. Nhận lần quẹt thẻ lên và xuống. Với xe buýt, tạm giữ cước khi lên và hoàn phần thừa khi xuống. Với vé thời gian, lần quẹt chỉ kiểm tra hạn và không trừ ví. Ghi lại số lần lên xe và cự ly của từng chuyến.
3. **Phân bổ doanh thu.** Chia giá vé thời gian theo công thức DTi thành các dòng theo tuyến và theo tháng. Tổng các dòng bằng đúng giá vé.
4. **Chốt kỳ và duyệt.** Nhân viên đăng nhập bằng mật khẩu và mã OTP, chỉ dùng được chức năng của vai trò mình. Mỗi tháng có một kỳ bù trừ. Sao kê lập theo từng tổ chức để đơn vị vận hành xác nhận. Kỳ bù trừ qua hai cấp duyệt: Trung tâm QL&ĐH GT, sau đó Sở Xây dựng. Người lập kỳ không được tự duyệt kỳ của mình.
5. **Hỗ trợ bằng AI.** Gợi ý loại vé phù hợp dựa trên lịch sử chuyến đi. Cảnh báo khi hai lần quẹt cách nhau quá ngắn để có thể đi kịp. AI chỉ đề xuất, không ghi số tiền.

**Tiêu chí kiểm chứng.** Hệ thống đạt mục tiêu khi các tình huống sau cho đúng kết quả:

| Tình huống | Kết quả đúng | Căn cứ |
|---|---|---|
| Metro tuyến 2A, ga 1 → ga 2 | 8.595 đồng | QĐ 3316, Phụ lục III |
| Metro tuyến 2A, ga 1 → ga 12 | 18.625 đồng | QĐ 3316, Phụ lục III |
| Xe buýt trả tiền mặt, 1 km | 4.000 đồng | QĐ 3316, Phụ lục II |
| Xe buýt thanh toán điện tử, đi 6 km | Lên xe: tạm giữ cước đến cuối tuyến. Xuống xe: hoàn = tiền đã giữ − (3.000 + 450 × 6). Quên quẹt xuống: không hoàn | QĐ 3316; quy trình Trung tâm QL&ĐH GT |
| Vé 300.000 đồng, trọng số metro 651.200 và xe buýt 250.800 | 216.585 + 83.415 = 300.000 đồng | Công thức DTi, QĐ 3316, Phụ lục I, mục 3.4 |

**Giới hạn phạm vi.** Hạn hoàn thành là 20/11/2026. Đồ án thiết kế cơ sở dữ liệu đầy đủ cho toàn hệ thống, nhưng chỉ hiện thực nhóm bảng ưu tiên (P0) phục vụ luồng demo: đăng ký, mua vé, quẹt lên và quẹt xuống, chia doanh thu DTi, duyệt hai cấp, gợi ý vé và một quy tắc cảnh báo gian lận. Sản phẩm vé bán ra gồm ba vé đa phương thức; không bán vé một phương thức, vé dài hạn hay vé tập thể. Các phần đã thiết kế nhưng chưa hiện thực trong đợt này: thanh toán thẻ ngân hàng EMV, dữ liệu bản đồ PostGIS, phân vùng dữ liệu, chi trả qua Kho bạc, khiếu nại, thông báo, báo cáo, dự báo và báo cáo do mô hình ngôn ngữ viết.

## Nguồn của từng ý

| Ý | Nguồn |
|---|---|
| Hai phương thức có trợ giá; QĐ 3316, QĐ 3553; áp dụng từ 01/09/2026 trên buýt trợ giá, 2A và 3.1 | [can-cu-qd-3316.md](../database/can-cu-qd-3316.md) §1, §2.1, §5.1 |
| Mỗi thẻ một tài khoản (Điều 2.8); bù trừ theo tuyến, đơn vị (Điều 15.4); Trung tâm QL&ĐH GT vận hành bù trừ (Điều 19.1) | [can-cu-qd-3680.md](../database/can-cu-qd-3680.md) §2 |
| Một thẻ đang dùng; QR 30 giây; tạm giữ đến cuối tuyến; Vành đai 1; từ đủ 60 tuổi | [00-danh-gia-va-pham-vi.md](../database/00-danh-gia-va-pham-vi.md) §1 |
| Công thức vé lượt, làm tròn tiền mặt, cự ly lẻ | [can-cu-qd-3316.md](../database/can-cu-qd-3316.md) §2.3 |
| Đối tượng miễn, giảm (Nghị quyết 07/2019) | [can-cu-qd-3316.md](../database/can-cu-qd-3316.md) §2.5 |
| Công thức DTi | [can-cu-qd-3316.md](../database/can-cu-qd-3316.md) §2.7 |
| Bù trừ là bài toán lõi; tổng dòng bằng giá vé | [00-phan-cong.md](00-phan-cong.md) |
| Định nghĩa ABT; mục tiêu tổng quát | [01-tong-quan.md](../specs/architecture/01-tong-quan.md) §1, §12 |
| Ba vé và giá | [can-cu-qd-3316.md](../database/can-cu-qd-3316.md) mục "Phạm vi bài toán" |
| Năm mục tiêu cụ thể theo dòng tiền | [00-phan-cong.md](00-phan-cong.md), [01-tong-quan.md](../specs/architecture/01-tong-quan.md) §5, §6 |
| Hai cấp duyệt (quyết định thiết kế Q15, không phải yêu cầu của QĐ 3680) | [README database](../database/README.md) §8 Q15, [can-cu-qd-3680.md](../database/can-cu-qd-3680.md) §3 |
| Bảng tiêu chí kiểm chứng | [00-danh-gia-va-pham-vi.md](../database/00-danh-gia-va-pham-vi.md) §5 |
| Luồng demo, sản phẩm vé, phần chưa hiện thực | [00-danh-gia-va-pham-vi.md](../database/00-danh-gia-va-pham-vi.md) §3, §4; [01-tong-quan.md](../specs/architecture/01-tong-quan.md) §3 |
