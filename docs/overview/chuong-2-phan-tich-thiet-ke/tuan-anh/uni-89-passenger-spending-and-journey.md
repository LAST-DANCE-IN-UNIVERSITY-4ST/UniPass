Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh; Đo (Bảo) cho phần quét AFC
Người phụ trách: Tuấn Anh; Bảo — chủ trang cần xác nhận
Mã Jira: UNI-89
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng, mục 4.8 đến 4.13; kế hoạch triển khai; thiết kế cơ sở dữ liệu nhóm sự kiện quẹt thẻ và chuyến đi (xem danh sách cuối file)

# Chương 2 — Phân tích và thiết kế: thống kê chi tiêu, sao kê ví, hành trình và màn quẹt thẻ

Chương này nêu các tác nhân, quy tắc thống kê chi tiêu, sao kê ví, hành trình mô phỏng, màn quét AFC, bảng ghi lượt quẹt bị từ chối, bảng thống kê cho nhân viên, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Thống kê chi tiêu | Tổng chi theo kỳ, so với kỳ trước, theo ngày hoặc tháng, theo tuyến, tách xe buýt, metro và vé | Hành khách | [1] |
| Sao kê ví | Danh sách giao dịch gom theo ngày và trang bill từng giao dịch | Hành khách | [1] |
| Hành trình mô phỏng | Biểu tượng xe chạy qua các trạm của chuyến đang mở | Hành khách | [1] |
| Màn quét AFC mô phỏng | Máy vào và máy ra do nhân viên bật, màn trạng thái lớn | Nhân viên cổng | [1] |
| Ghi lượt quẹt bị từ chối | Lưu lại mỗi lượt quẹt bị hệ thống từ chối | Hệ thống | [1][3] |
| Bảng thống kê quẹt thẻ | Tám chỉ số, bốn tab, lọc theo kỳ, phương tiện, tuyến, ga | Nhân viên Transeco, Metro, Trung tâm quản trị vé | [1] |

Bảng 2.1. Yêu cầu và tác nhân

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

**Thống kê chi tiêu.** Một lệnh mới nhận khoảng ngày, loại phương tiện và tuyến tùy chọn. Máy chủ cộng tiền một lần và trả: tổng của kỳ, tổng của kỳ liền trước cùng độ dài, chuỗi theo ngày hoặc theo tháng, và chi tiêu theo tuyến [2]. Chuỗi theo ngày dùng khi kỳ không quá 31 ngày, kỳ dài hơn dùng chuỗi theo tháng [2].

Người phụ trách chọn cách tính như sau [1][2]:

- chuyến được tính là chuyến đã xong hoặc tự suy ra lối ra, trả bằng ví, theo ngày vận hành [2];
- không tính chuyến đang mở, chuyến dùng vé thời gian, chuyến miễn phí, chuyến chưa thanh toán, hủy, tranh chấp hoặc lỗi cước;
- tiền mua vé lấy từ dòng sổ cái mua vé, ngày tính theo giờ Việt Nam lúc ghi sổ;
- tiền hoàn khi hủy vé hiện riêng và không trừ vào tổng chi;
- khi lọc theo phương tiện hoặc tuyến, tiền mua vé bị loại khỏi tổng vì vé không gắn tuyến;
- các dòng đảo bút toán và điều chỉnh của quản trị không được cộng;
- không làm tròn và không tính trung bình tiền.

Kỳ tối đa 366 ngày là giả định kỹ thuật của kế hoạch, không phải quy tắc nghiệp vụ. Kỳ dài hơn bị từ chối với mã 400 [2].

Danh sách chuyến của màn thống kê dùng lệnh lịch sử chuyến đi, với một bộ lọc theo tuyến thêm vào để khớp tuyến đang lọc [2].

Ví dụ có số từ bộ dữ liệu kiểm thử [4]. Tháng 11/2026 có ba chuyến đã xong, gồm metro ga 1 đến ga 2 là 8.595đ, metro ga 1 đến ga 12 là 18.625đ, và xe buýt 6 km là 5.700đ, cộng một lần mua vé 300.000đ. Kết quả mong đợi: chi metro 27.220đ, chi xe buýt 5.700đ, chi vé 300.000đ, tổng 332.920đ, ba chuyến [4]. Giá 8.595đ, 18.625đ và 5.700đ (3.000 cộng 450 nhân 6 km) là các số khóa của dự án [5].

**Sao kê ví.** Danh sách gom theo ngày giờ Việt Nam. Mỗi dòng có biểu tượng theo loại giao dịch, số tiền có dấu và nhãn trạng thái. Nút "Xem thêm" thay cho phân trang. Bấm vào một dòng mở trang bill riêng gồm trạng thái, số tiền lớn, hành trình lên và xuống, số đã giữ, đã hoàn, thực trả, mã giao dịch, số dư sau, nút chia sẻ và tải biên lai. Người phụ trách chọn kiểu trang riêng giống màn bill chi tiết của MoMo, theo mô tả của chính người phụ trách [1]. Máy chủ chưa có lệnh lấy riêng một dòng sao kê. Trang bill nhận dòng từ bộ nhớ phiên của tab khi bấm từ danh sách. Mở thẳng bằng đường dẫn thì trang tìm trong tối đa 1.000 dòng gần nhất [1].

Ví dụ: một chuyến xe buýt đã tạm giữ 9.750đ, hoàn 4.050đ, thực trả 5.700đ. Dòng chuyến hiện số tiền chính là trừ 5.700đ, kèm dòng phụ ghi đã giữ 9.750đ và hoàn 4.050đ. Mọi số do máy chủ trả, ứng dụng không cộng hay tính lại [4].

**Khối đang trên chuyến và chi tiết chuyến.** Khối "đang trên chuyến" trên thẻ vé hiện số tiền tạm giữ lấy từ số máy chủ đã ghi. Với vé thời gian, khối ghi "Vé hợp lệ · Không trừ ví" và không hiện số tiền [1][4]. Chi tiết chuyến có dòng thời gian từ lên xe qua di chuyển đến xuống xe và cước. Với chuyến không quẹt xuống, dòng thời gian ghi không ghi nhận lượt quẹt xuống và số tiền là số đã tạm giữ [1][4]. Người phụ trách chỉ yêu cầu kiểm thử hai phần này và thêm số tiền tạm giữ vào dữ liệu trả về [1].

**Hành trình mô phỏng.** Hệ thống không có vị trí xe thật. Với chuyến đang mở, biểu tượng xe hoặc tàu chạy từ điểm lên qua từng trạm đến cuối tuyến, mỗi chặng một khoảng giây do cấu hình đặt. Khi quẹt xuống, biểu tượng dừng ở điểm xuống. Màn luôn ghi "Vị trí ước tính, không phải vị trí xe thật" [1]. Người phụ trách chọn một tham số chung cho xe buýt và metro, đặt trong cấu hình. Giá trị mặc định 5 giây do nhóm đề xuất cho bản demo và người phụ trách chưa chốt con số [1].

**Màn quét AFC mô phỏng.** Màn này thay thế máy quét thật ở bản demo [1].

- Số thứ tự thiết bị lấy từ đồng hồ và luôn tăng, để tải lại trang không phát lại số cũ [1][4].
- Sau một lần quẹt lỗi, số được giữ để gửi lại không bị tính hai lần. Số chỉ được dùng lại khi cùng mã QR, cùng chiều, cùng thiết bị, tuyến và điểm. Khác một trong các yếu tố đó thì cấp số mới [1][4].
- Chiều quẹt do nhân viên bật bằng công tắc "Máy vào" hoặc "Máy ra", như cổng thật. Màn không tự đổi chiều, nên hai khách liên tiếp không bị nhầm [1].
- Màn giữa lớn có bốn trạng thái: sẵn sàng, thành công, cảnh báo, từ chối. Màn kèm số tiền do máy chủ trả, tự về "Sẵn sàng" sau 4 giây và có âm báo [1].

Ví dụ: quẹt lên thành công với số tạm giữ 9.750đ và số dư còn 90.250đ do máy chủ trả. Màn lớn hiện "Mời lên xe" cùng hai số đó [4].

**Ghi lượt quẹt bị từ chối.** Một lượt quẹt bị từ chối làm giao dịch của nó bị hoàn lại, nên không còn dòng nào trong bảng sự kiện quẹt. Để nhân viên đếm và giải thích được, người phụ trách chọn thêm một bảng riêng chỉ ghi lượt bị từ chối, không đổi bảng sự kiện quẹt [1][3]. Bảng được đưa vào nhóm bảng thuộc phạm vi triển khai ngày 13/11/2026 [3]. Việc ghi dùng giao dịch riêng, nên lỗi ở bước ghi không che lỗi gốc và không ảnh hưởng đến logic giữ tiền, hoàn tiền, tính cước [1][3]. Lượt từ chối từ trước ngày có bảng không có trong thống kê [1].

**Bảng thống kê quẹt thẻ cho nhân viên.** Một trang gồm bộ lọc dùng chung, tám chỉ số so với kỳ trước và bốn tab. Người phụ trách đồng ý thay hẳn trang cũ [1].

| Khu | Nội dung |
|---|---|
| Chỉ số | Lượt quẹt lên, lượt quẹt xuống, chuyến hoàn tất, đang đi, quá hạn chưa quẹt xuống (kèm số chuyến hệ thống tự đóng), quẹt bị từ chối, tỷ lệ hoàn tất, tổng cước ghi nhận |
| Tổng quan | Lưu lượng theo giờ hoặc ngày, bản đồ nhiệt thứ nhân giờ, 10 ga lên và xuống đông nhất, phân bổ xe buýt và metro (dành cho Trung tâm quản trị vé), tuyến đông nhất, cặp ga đi và đến |
| Chuyến đi | Bảng chuyến với mã hành khách đã che. Ngăn chi tiết có dòng thời gian, cước (đã giữ, đã hoàn, ghi nhận), các lần quẹt và thiết bị |
| Giao dịch quẹt | Từng lần quẹt gồm loại, tuyến, ga, thiết bị, kết quả. Gộp hai nguồn là lượt chấp nhận và lượt bị từ chối. Xuất tệp CSV có chống công thức bảng tính |
| Cần kiểm tra | Quẹt bị từ chối, chuyến quá hạn, chuyến hệ thống tự đóng, cảnh báo gian lận. Chỉ xem, tối đa 100 mục mới nhất |

Bảng 2.2. Các khu của bảng thống kê quẹt thẻ [1]

Quy tắc đã được người phụ trách đồng ý [1]:

- Một chuyến là một dòng chuyến đi. Chưa có khái niệm chuyển tuyến và chặng. Số chuyến đếm theo chuyến, không lấy lượt quẹt lên trừ lượt quẹt xuống, vì khách có thể quẹt lại, mất kết nối hoặc quẹt xuống muộn [1].
- Tỷ lệ hoàn tất bằng số chuyến hoàn tất chia cho tổng số chuyến hoàn tất, quá hạn và tự đóng. Chuyến đang đi chưa tính.
- Quá hạn dùng số giờ tối đa của một chuyến mở đã có trong cấu hình, không đặt số mới.
- Tổng cước gọi là "cước ghi nhận", không phải doanh thu ròng.
- Mã hành khách được che, chỉ hiện bốn ký tự cuối.
- Nhân viên Transeco và Metro bị khóa theo phương tiện của đơn vị. Nhân viên Trung tâm quản trị vé và nhà vận hành hệ thống vé liên thông thấy cả hai. Tổ chức khác hiện cũng thấy toàn mạng, đã ghi nhận là rủi ro.
- Cảnh báo gian lận chỉ hiện khi xem toàn mạng và không lọc.
- Kỳ tối đa 90 ngày, không vượt hôm nay. Chỉ xuất CSV.

Ví dụ từ bộ dữ liệu kiểm thử ngày 15/01/2025 [4]: lượt quẹt lên 4, xuống 3, bị từ chối 1; chuyến hoàn tất 3, đang đi 1, quá hạn 1, tự đóng 1. Tổng cước ghi nhận là 5.700 + 8.595 + 18.625 + 9.750 = 42.670đ, trong đó metro là 8.595 + 18.625 = 27.220đ. Tỷ lệ hoàn tất hiện 60% [4].

## 2.3. Luồng xử lý

Luồng ghi lượt quẹt bị từ chối:

1. Nhân viên quẹt mã QR của hành khách ở máy vào hoặc máy ra [1].
2. Máy chủ xử lý lượt quẹt. Nếu có lỗi nghiệp vụ, giao dịch của lượt quẹt quay lui [1][3].
3. Một thành phần ghi nhận lưu một dòng vào bảng lượt quẹt bị từ chối bằng giao dịch riêng, kể cả khi không đọc được thẻ [1][3].
4. Lỗi gốc được ném tiếp như trước, màn quét hiện từ chối kèm lý do [1].

Luồng xem thống kê chi tiêu:

1. Hành khách chọn kỳ nhanh hoặc khoảng ngày, và tùy chọn phương tiện, tuyến [1].
2. Giao diện gọi máy chủ. Máy chủ cộng tiền một lần và trả kết quả [2].
3. Giao diện hiển thị thẻ tổng, biểu đồ, bảng theo tuyến và danh sách chuyến. Giao diện không cộng và không làm tròn [1][2].

Luồng của nhân viên: nhân viên mở trang, chọn bộ lọc và bấm áp dụng. Máy chủ khóa phạm vi theo đơn vị của nhân viên rồi trả các chỉ số. Nhân viên mở một chuyến để xem ngăn chi tiết [1].

## 2.4. Dữ liệu liên quan

Chức năng thêm một bảng. Các dữ liệu còn lại đã có.

- Lượt quẹt bị từ chối: mỗi lượt lưu ngày vận hành, thời điểm quẹt, thiết bị, số thứ tự thiết bị, loại quẹt vào hoặc ra, tuyến và điểm gửi lên, thẻ và tài khoản khi đọc được, mã lỗi và lý do từ chối. Bảng không có ràng buộc khóa ngoại, để việc ghi không vướng ràng buộc dữ liệu. Một lỗi khi ghi chỉ được ghi vào nhật ký, không che lỗi gốc [1][3].
- Chuyến đi: mỗi chuyến lưu số tiền đã tạm giữ. Chức năng chỉ thêm trường này vào dữ liệu trả về [1].
- Sổ cái ví: một tài khoản có nhiều dòng. Thống kê chi tiêu và sao kê chỉ đọc [1].
- Sự kiện quẹt: chức năng chỉ đọc, không đổi [3].

Chủ của bảng lượt quẹt bị từ chối là người phụ trách module Đo. Người phụ trách chức năng thêm bảng theo yêu cầu của chính mình, và lý do, phương án đã được ghi trong nhật ký thay đổi thiết kế [3].

## 2.5. Điểm chưa chốt

- Giá trị 5 giây mỗi chặng của hành trình mô phỏng là đề xuất của nhóm, người phụ trách chưa chốt số [1].
- Tổ chức ngoài nhà vận hành xe buýt, nhà vận hành metro, Trung tâm quản trị vé và nhà vận hành hệ thống vé liên thông hiện cũng thấy toàn mạng. Người phụ trách chấp nhận như một rủi ro [1].
- Xuất CSV bị cắt ở 2.000 dòng và màn chưa báo khi bị cắt [1].
- Gợi ý của bản đồ nhiệt viết là "Dùng để bố trí nhân sự và thiết bị", trong khi số hiện là tổng theo thứ trong kỳ, chưa phải trung bình. Chữ trên màn chưa đổi [1].
- Phạm vi ban đầu của bộ lọc phương tiện được đoán từ email trước khi máy chủ trả, nên bộ lọc có thể nhấp nháy. Kết quả cuối vẫn do máy chủ quyết định [1].
- Lượt gửi lại cùng một lần quẹt bị đếm nhiều lần trong bảng lượt bị từ chối. Khi lọc theo phương tiện, lượt từ chối có tuyến không tồn tại không thuộc phương tiện nào, nên nhân viên Transeco hoặc Metro không thấy chúng [3].
- Chưa làm, ghi là đã thiết kế: lưu bộ lọc, thời gian thực, báo cáo định kỳ, dự báo, xuất PDF và Excel, chuyển tuyến và chặng, gán người xử lý bất thường, chính sách quẹt theo tuyến [1].

**Kết đoạn.** Chương này nêu sáu yêu cầu, quy tắc thống kê chi tiêu với ví dụ 332.920đ, sao kê, hành trình mô phỏng, màn quét, bảng lượt quẹt bị từ chối, bảng thống kê nhân viên với ví dụ 42.670đ, ba luồng xử lý, dữ liệu liên quan và các điểm chưa chốt.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, mục 4.3 đến 4.13 (thiết kế, câu hỏi và câu trả lời của người phụ trách ngày 13/11/2026) và mục 3 (trạng thái các phát hiện rà soát). (.vibe/UNI-89/SPECS.md)

[2] Kế hoạch triển khai của chức năng, mục 2 (quy tắc thống kê, một chỗ cộng tiền) và mục 3 (hàm và lệnh). (.vibe/UNI-89/PLAN.md)

[3] Thiết kế cơ sở dữ liệu nhóm sự kiện quẹt thẻ và chuyến đi, mục 4.2b (bảng lượt quẹt bị từ chối) và mục 7 (nhật ký thay đổi thiết kế, 13/11/2026). (docs/database/07-afc-events-rides.md)

[4] Bảng ca kiểm thử của chức năng, ngày chạy 13/11/2026 (bộ dữ liệu và kết quả mong đợi). (.vibe/UNI-89/TEST.md)

[5] Quy ước dự án, mục "Locked business rules" và bảng số khóa (8.595đ, 18.625đ, bus 6 km). (CLAUDE.md)
