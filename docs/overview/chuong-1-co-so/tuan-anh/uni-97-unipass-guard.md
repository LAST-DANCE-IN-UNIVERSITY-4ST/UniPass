Trạng thái dán: Chưa chạy test
Phân hệ / Module: Đo (Measure) - Tuấn Anh, phần cảnh báo gian lận và AI chống gian lận
Người phụ trách: Tuấn Anh (đổi chủ từ Bảo ngày 02/12/2026, câu Q3 của UNI-97)
Mã Jira: UNI-97
Nguồn tham chiếu: .vibe/UNI-97/SPECS.md; docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md; docs/database/10-ai.md; docs/specs/bao/srs-10b-canh-bao-gian-lan.md

# Chương 1 — Cơ sở: UniPass Guard, chấm điểm rủi ro gian lận sau khi quẹt thẻ

Chương này nêu bài toán, các quy định và căn cứ, mục tiêu và phạm vi của chức năng chống gian lận bằng AI. Toàn bộ số liệu kiểm thử trong đồ án là dữ liệu mô phỏng.

## 1.1. Bài toán

Mỗi lượt quẹt thẻ ở cổng hoặc trên xe phải được trả lời ngay: cho đi hoặc từ chối. Việc đó do các luật cố định đảm nhiệm (thẻ còn hiệu lực, ví đủ tiền, vé chưa hết hạn) và đã chạy từ trước [1]. Luật cố định chỉ thấy từng lượt quẹt một. Chúng không thấy hành vi lặp lại của một thẻ trong cả ngày, ví dụ một thẻ xuất hiện ở hai nơi cách nhau quá xa trong thời gian ngắn, hay một thẻ bị từ chối nhiều lần liên tiếp [1][2].

UniPass Guard thêm một lớp chấm điểm chạy sau khi các lượt quẹt đã được trả lời. Lớp này cho mỗi thẻ một điểm rủi ro, đưa tối đa k thẻ điểm cao nhất lên màn hình để nhân viên xem. Nhân viên là người quyết định. AI không khóa thẻ, không ghi số tiền và không làm chậm lượt quẹt nào [1][3].

## 1.2. Căn cứ và quy định áp dụng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| AI không ghi tiền | AI có thể gợi ý và cảnh báo, không bao giờ viết một số tiền và không khóa thẻ | [4] |
| Tốc độ tối đa của xe buýt | Trần tốc độ để phát hiện di chuyển bất khả thi: xe buýt 70 km/h (người dùng chốt ở Q32), metro 80 km/h. Căn cứ pháp lý tham khảo: Thông tư 38/2024/TT-BGTVT, Điều 6 (xe buýt 60 hoặc 50 km/h trong khu đông dân cư, 70 hoặc 60 km/h ngoài khu đông dân cư), theo ảnh do người dùng cung cấp | [2][5] |
| Quẹt QR hết hạn | Là giả thuyết, chưa có nguồn công bố nào xác nhận bảy đặc trưng của UniPass. Việc đưa máy cho người đi sau quẹt hộ nằm ngoài phạm vi hệ thống (camera hoặc quét mặt), để ở hướng phát triển | [2] |
| Người huấn luyện khác người duyệt | Người huấn luyện model không được tự thăng cấp model của mình | [2][6] |
| Cảnh báo đã xử lý xong | Trạng thái cuối (đã xác nhận, báo nhầm, đã bỏ qua) không đổi lại được | [2] |

Bảng 1.1. Quy định áp dụng cho chức năng

## 1.3. Mục tiêu của chức năng

Mỗi mục tiêu trả lời được bằng đạt hoặc chưa đạt ở chương 3 [2]:

1. Chấm điểm theo lô sau khi quẹt, không chặn lượt quẹt nào.
2. Tối đa k cảnh báo mỗi lần chấm, kèm lý do bằng lời cho từng cảnh báo.
3. Nhân viên xem, xác nhận, đánh dấu báo nhầm hoặc bỏ qua cảnh báo; quyết định thành nhãn để học lại.
4. Danh sách phiên bản model với giai đoạn chạy song song, đang chạy, đã thay thế.
5. Huấn luyện và huấn luyện lại, có chia dữ liệu theo thẻ thành ba tập train, validation, test và thanh tiến độ thật.
6. Thăng cấp model qua sáu cổng chất lượng, bởi người khác người huấn luyện; quay lại phiên bản cũ.
7. Dữ liệu mô phỏng có hạt giống cố định để chạy lại cho cùng kết quả.

## 1.4. Phạm vi và giới hạn

Đã xây dựng [2]: chấm điểm theo lô, hai thuật toán Isolation Forest và Random Forest, cảnh báo kèm lý do, màn duyệt cảnh báo, danh sách phiên bản model và trang chi tiết từng phiên bản, huấn luyện, huấn luyện lại, thăng cấp, quay lại, dữ liệu mô phỏng, ba bảng mới và hai vai trò mới.

Đã thiết kế nhưng chưa xây dựng: tự khóa thẻ, giải thích bằng SHAP (thư viện chưa được duyệt, câu Q17), dự báo, báo cáo do mô hình ngôn ngữ viết, học từ dữ liệu quẹt thật.

Giới hạn cần nói thẳng khi trình bày: số đo trên dữ liệu mô phỏng không phản ánh hiệu quả thực tế. Với 200 thẻ gian lận mô phỏng, mỗi tập validation và test chỉ có khoảng 30 thẻ gian lận, nên Recall tối đa đạt được khi chỉ báo k = 20 thẻ là 20 ÷ 30 = 0,67, thấp hơn ngưỡng cổng 0,80. Vì vậy hệ thống dùng hai ngưỡng khác nhau, một để đo và một để vận hành (xem chương 2) [2][7].

**Kết đoạn.** Chương này nêu bài toán luật cố định chưa thấy được, năm quy định, bảy mục tiêu và ranh giới giữa phần đã xây dựng với phần chỉ thiết kế.

## Tài liệu tham chiếu

[1] Hướng dẫn tổng hợp UniPass Guard, mục 1 (UniPass đã chống gian lận được gì, lỗ hổng, Guard là lớp 2). (docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md)

[2] Bảng câu hỏi và câu trả lời của người phụ trách, Q3, Q5, Q9, Q17, Q32, Q39, Q41, Q44 đến Q47. (.vibe/UNI-97/SPECS.md)

[3] Yêu cầu cảnh báo gian lận, mục 1.4 và 3 (đã cập nhật ngày 02/12/2026). (docs/specs/bao/srs-10b-canh-bao-gian-lan.md)

[4] Quy ước dự án, mục "Locked business rules": AI không bao giờ ghi số tiền. (CLAUDE.md)

[5] Thông tư 38/2024/TT-BGTVT, Điều 6, theo ảnh do người dùng cung cấp (chưa có tiêu đề văn bản trong ảnh). (.vibe/UNI-97/image.png)

[6] Thiết kế cơ sở dữ liệu nhóm AI, mục 4.1 và Nhật ký thay đổi thiết kế. (docs/database/10-ai.md)

[7] Hướng dẫn tổng hợp UniPass Guard, mục 12.5 và 12.5.1 (hai ngưỡng, nguồn của cách chọn ngưỡng trên tập validation). (docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md)
