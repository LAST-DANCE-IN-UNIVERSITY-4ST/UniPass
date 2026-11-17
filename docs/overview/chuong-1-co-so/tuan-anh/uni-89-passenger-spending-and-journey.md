Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh; phần quẹt thẻ và chuyến đi thuộc Đo (Bảo), làm trong cùng task theo yêu cầu của người dùng
Người phụ trách: Tuấn Anh (thống kê chi tiêu, sao kê ví); Bảo (màn quét AFC, hành trình mô phỏng) — chủ trang cần xác nhận
Mã Jira: UNI-89
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; quy ước dự án; thiết kế cơ sở dữ liệu nhóm sự kiện quẹt thẻ và chuyến đi; đề xuất luồng quẹt vào quẹt ra (xem danh sách cuối file)

# Chương 1 — Cơ sở: thống kê chi tiêu, sao kê ví, hành trình và màn quẹt thẻ phía hành khách

Chương này nêu bài toán của hành khách sau khi quẹt thẻ, các quy định áp dụng, tám mục tiêu của chức năng và phạm vi đã xây dựng.

## 1.1. Bài toán

Hành khách UniPass dùng một tài khoản, một ví và một thẻ QR trên xe buýt và metro. Sau khi quẹt thẻ, hành khách cần ba điều: biết chuyến đi đang diễn ra thế nào, biết mình đã chi bao nhiêu, và xem lại từng giao dịch như một biên lai [1].

Hệ thống trước chức năng này có ba chỗ hở. Thứ nhất, chưa có API hay màn hình nào tổng hợp chi tiêu của hành khách theo ngày, tháng, tuyến hoặc loại phương tiện [1]. Thứ hai, số thứ tự thiết bị ở màn quét được đặt về 1 mỗi lần tải lại trang. Hệ thống coi cùng thiết bị, cùng số và cùng ngày là một lần quẹt lặp, nên một lần quẹt mới có thể bị nhận nhầm là quẹt lặp [1]. Thứ ba, một lượt quẹt bị từ chối làm giao dịch của nó bị hoàn lại, nên không còn dòng nào trong bảng sự kiện quẹt. Thẻ "Quẹt bị từ chối" của nhân viên vì thế luôn bằng 0 trên dữ liệu thật [1][3].

Chức năng rà soát toàn bộ phần hành khách, kiểm tra lại luồng quẹt thẻ theo tài liệu đã chốt và bổ sung những chỗ còn thiếu ở mức đủ dùng, không xây hệ thống phức tạp [1].

## 1.2. Căn cứ pháp lý và quy định

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Tiền | Tiền là số nguyên đồng. Cước xe buýt là 3.000 đồng cộng 450 đồng mỗi km. Cước metro là 8.000 đồng cộng 850 đồng mỗi km. Công thức nằm một nơi ở máy chủ, màn hình chỉ hiển thị số máy chủ trả | [2] |
| Xe buýt trả bằng ví | Tạm giữ tiền khi lên xe, tính đến cuối tuyến. Hoàn phần dư khi xuống xe | [2] |
| Thiếu quẹt xuống | Chuyến xe buýt trả bằng ví được đóng ở trạng thái "tự suy ra lối ra". Cự ly bằng cự ly đã tạm giữ, không hoàn tiền, khoản tạm giữ thành cước | [3] |
| Quẹt lên lần hai khi chuyến trước còn mở | Chuyến trước đóng ở trạng thái tự suy ra lối ra, cước bằng số đã tạm giữ, rồi chuyến mới được mở | [3][5] |
| Chi tiêu của hành khách | Gồm cước các chuyến đã xong trả bằng ví và tiền mua vé. Tiền hoàn hiện riêng, không trừ vào tổng | [1] |
| Lượt quẹt bị từ chối | Ghi vào một bảng riêng, không đổi bảng sự kiện quẹt và không tạo giao dịch tiền | [1][3] |
| Gợi ý từ tài liệu tham khảo | Tìm hành trình xe buýt kết hợp metro, tra soát giao dịch và cảnh báo số dư thấp là ý tưởng tham khảo, chưa phải quyết định | [4] |
| Đơn vị quản lý vé | FMC là Fare Management Center, trung tâm quản trị vé của hệ thống thu soát vé tự động liên thông | [6] |

Bảng 1.1. Quy định áp dụng cho chức năng

## 1.3. Mục tiêu của chức năng

Mỗi mục tiêu dưới đây trả lời được bằng đạt hoặc chưa đạt ở chương 3 [1]:

1. Thẻ vé hiện khối "đang trên chuyến" kèm số tiền tạm giữ, và biên lai sau khi quẹt xuống được kiểm thử (mục 2.2 và 3.3) [1].
2. Hành trình mô phỏng trên bản đồ có nhãn "vị trí ước tính" (mục 2.2).
3. Chi tiết chuyến có dòng thời gian, kể cả chuyến không quẹt xuống (mục 2.2).
4. Thống kê chi tiêu theo ngày, tháng, tuyến và loại phương tiện (mục 2.2).
5. Sao kê ví gom theo ngày và trang bill chi tiết từng giao dịch (mục 2.2).
6. Màn quét AFC mô phỏng cho nhân viên (mục 2.2).
7. Bảng thống kê quẹt thẻ và chuyến đi cho nhân viên Transeco, Metro và Trung tâm quản trị vé (mục 2.2).
8. Ghi nhận lượt quẹt bị từ chối (mục 2.2).

## 1.4. Phạm vi và giới hạn

Đã xây dựng [1]:

- khối "đang trên chuyến" và biên lai sau quẹt xuống (kiểm thử và thêm số tiền tạm giữ);
- hành trình mô phỏng trên bản đồ;
- dòng thời gian của chi tiết chuyến;
- thống kê chi tiêu;
- sao kê ví và trang bill;
- bảng thống kê quẹt thẻ cho nhân viên;
- màn quét AFC mô phỏng;
- bảng ghi lượt quẹt bị từ chối.

Đã thiết kế nhưng chưa xây dựng [1][4]: tìm hành trình xe buýt kết hợp metro, tra soát giao dịch, cảnh báo số dư thấp, và thông báo lỗi quẹt thân thiện (người phụ trách chọn bỏ mục này).

Nhân viên Transeco chỉ thấy xe buýt, nhân viên Metro chỉ thấy metro. Nhân viên Trung tâm quản trị vé (FMC) và nhà vận hành hệ thống vé liên thông thấy cả hai. Điểm này do người phụ trách chấp nhận và có một rủi ro đã nêu: tổ chức khác ngoài ba loại này hiện cũng thấy toàn mạng [1].

Ghi chú về chủ sở hữu: phần quẹt thẻ và chuyến đi thuộc người phụ trách module Đo. Người phụ trách chức năng làm phần này vì người phụ trách module Đo không làm được. Chủ của trang cần xác nhận [1].

**Kết đoạn.** Chương này nêu bài toán với ba chỗ hở, tám quy định, tám mục tiêu và phạm vi đã xây dựng hoặc mới thiết kế.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, mục 1 đến 4 (hiện trạng, câu hỏi và câu trả lời của người phụ trách ngày 13/11/2026, thiết kế các mục 4.8 đến 4.13). (.vibe/UNI-89/SPECS.md)

[2] Quy ước dự án, mục "Locked business rules" (tiền, công thức cước, tạm giữ và hoàn cước xe buýt điện tử). (CLAUDE.md)

[3] Thiết kế cơ sở dữ liệu nhóm sự kiện quẹt thẻ và chuyến đi, mục 4.2b (bảng lượt quẹt bị từ chối), mục 6 điểm 8 (thiếu quẹt xuống) và mục 7 (nhật ký thay đổi thiết kế, 13/11/2026). (docs/database/07-afc-events-rides.md)

[4] Đề xuất luồng quẹt vào, quẹt ra. Tài liệu tự ghi là ý tưởng tham khảo, chưa phải quyết định. (docs/de-xuat-flow-tap-in-tap-out.md)

[5] Bảng ca kiểm thử của chức năng, ca về quẹt lên lần hai khi chuyến trước còn mở. (.vibe/UNI-89/TEST.md)

[6] Căn cứ hệ thống AFC, Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, bảng thuật ngữ mục 3.7. (docs/database/can-cu-qd-3680.md)
