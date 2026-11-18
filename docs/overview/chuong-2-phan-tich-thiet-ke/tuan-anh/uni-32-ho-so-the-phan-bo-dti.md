Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-32
Nguồn tham chiếu: Quyết định 3316/QĐ-UBND, Đặc tả Bán vé, Đặc tả Bù trừ, thiết kế cơ sở dữ liệu nhóm Bán vé và nhóm Doanh thu, tài liệu giao diện giữa các module, bảng câu hỏi nghiệp vụ, kế hoạch triển khai và báo cáo đánh giá (`.vibe/UNI-32/`)

# Chương 2 — Phân tích và thiết kế hồ sơ thẻ cứng và phân bổ doanh thu

Phần này nêu tác nhân và yêu cầu, quy tắc chia kèm hai ví dụ số đã chốt, luồng nộp hồ sơ và luồng phân bổ, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Có ba tác nhân: hành khách nộp hồ sơ qua web không cần đăng nhập, vì đối tượng này không dùng ứng dụng [6]; bộ phận tính phân bổ trong phần Thu, tự gọi các hàm đọc vé và chia tiền; và bộ phận bù trừ của phần Chia và Duyệt, đọc kết quả phân bổ theo kỳ [3][9].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-SALE-06, 07 | Nhận hồ sơ thẻ cứng; giao tận nơi bắt buộc địa chỉ, nhận tại 1 Kim Mã không cần | Hành khách | [2][6] |
| UP-CLR-03 | Chia theo công thức tỷ phần doanh thu, trọng số số nguyên milli-VND | Bộ phận phân bổ | [3] |
| UP-CLR-04 | Vé 300.000 đồng, trọng số 651.200 và 250.800: 216.585 và 83.415 | Bộ phận phân bổ | [3] |
| UP-CLR-05 | Tổng các dòng của cửa sổ bằng phần giá của cửa sổ | Bộ phận phân bổ | [3] |
| UP-CLR-09, 10, 11 | Một cửa sổ mỗi tháng; chỉ chuyến trong cửa sổ; cửa sổ không có chuyến vào quỹ chưa chia | Bộ phận phân bổ, bộ phận bù trừ | [3] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Trọng số của tuyến i bằng số lần lên xe trên tuyến nhân giá mở cửa nhân 1.000, cộng tổng cự ly tính bằng mét trên tuyến nhân giá mỗi km. Công thức này là công thức chia doanh thu của quyết định phương án vé liên thông [1]. Giá mở cửa và giá mỗi km lấy theo phương thức của tuyến từ dịch vụ giá có sẵn, không tính lại công thức cước ở đây [5][6]. Phần của tuyến i bằng phần nguyên của (giá vé nhân trọng số tuyến i, chia tổng trọng số). Sau đó phần dư được bù theo từng đồng cho các dòng có phần thập phân lớn nhất; khi bằng nhau thì xét tuyến theo mã tăng dần. Tổng các dòng luôn bằng giá vé [5][6].

Ví dụ thứ nhất, số đã chốt: vé 300.000 đồng, trọng số metro 651.200 và buýt 250.800, chia ra 216.585 và 83.415, tổng 300.000 [3][8].

Ví dụ thứ hai: vé 500.000 đồng; buýt 20 lượt lên xe, 50.000 m, trọng số 82.500.000; metro 10 lượt, 40.000 m, trọng số 114.000.000. Kết quả buýt 209.924, metro 290.076, tổng 500.000 [3].

Với vé nhiều tháng, ngày hiệu lực thứ k bằng ngày kích hoạt cộng (k trừ 1) ngày, k chạy từ 1 đến số ngày hiệu lực. Phần giá của tháng m bằng giá đã trả nhân số ngày hiệu lực rơi vào tháng m, chia số ngày hiệu lực của sản phẩm; làm tròn xuống rồi bù phần dư lớn nhất theo cùng luật, khi bằng nhau thì xét cửa sổ theo ngày bắt đầu [5][6]. Ví dụ đã chốt: vé tháng 500.000 đồng kích hoạt 15/10, hiệu lực 30 ngày, có 17 ngày ở tháng 10 và 13 ngày ở tháng 11; kết quả 283.333 đồng và 216.667 đồng, tổng 500.000 [3].

Cửa sổ không có chuyến nào có tổng trọng số bằng 0, không chia được theo tuyến; toàn bộ phần giá vào quỹ chưa chia ở mức cửa sổ [3][6].

Giao tận nơi bắt buộc có địa chỉ; ràng buộc này đã có ở cơ sở dữ liệu và được kiểm lại khi nhận yêu cầu để trả lỗi 400 rõ nghĩa [6]. Hồ sơ không tự suy ra quyền lợi ưu tiên hay miễn phí từ đối tượng hành khách tự khai; cột quyền lợi được để trống [6].

## 2.3. Luồng xử lý

Nộp hồ sơ thẻ cứng [6]:

1. Hành khách gửi hồ sơ qua web. Hệ thống kiểm: giao tận nơi mà thiếu địa chỉ thì từ chối bằng mã 400.
2. Hệ thống lưu ba ảnh vào đĩa của máy chủ và giữ lại ba khóa lưu trữ; ảnh không lưu trong cơ sở dữ liệu.
3. Hệ thống băm số căn cước bằng HMAC-SHA256 (hàm băm có khóa bí mật), không lưu số gốc.
4. Hệ thống ghi hồ sơ ở trạng thái đã nộp; vì không có người đăng nhập, người ghi là tài khoản hệ thống.

Tính phân bổ, gọi bằng tay [6]:

1. Hệ thống đọc mọi vé thời gian đã kích hoạt qua bộ phận đọc vé của phần Thu; vé chỉ đã phát hành, đã hủy hoặc đã hoàn tiền không được trả về. [6]
2. Với mỗi vé, hệ thống tính các cửa sổ theo tháng và phần giá của mỗi cửa sổ.
3. Hệ thống bỏ qua cửa sổ chưa đến hạn (ngày kết thúc cửa sổ sau thời điểm tính) hoặc đã có phân bổ.
4. Hệ thống hỏi phần đo chuyến đi các chuyến của vé trong cửa sổ. Nếu không có chuyến thì ghi quỹ chưa chia; nếu có thì chia theo trọng số và ghi từng dòng tuyến.

Bộ phận bù trừ đọc theo kỳ: hệ thống trả các phân bổ có ngày kết thúc cửa sổ trong kỳ và chưa thuộc kỳ nào, rồi đánh dấu chúng đã vào kỳ. Phân bổ đã bị vô hiệu hóa, ví dụ vì vé bị hoàn sau khi đã tính, không được trả về. Phân bổ đã thuộc kỳ khác không bị ghi đè sang kỳ mới: hệ thống bỏ qua và ghi một dòng nhật ký cảnh báo, các phân bổ còn lại của lô vẫn được đánh dấu [3][7].

Phần đo chuyến đi chưa có mã, nên phần Thu tự định nghĩa giao diện lấy chuyến theo mẫu đã dùng cho giao diện mạng tuyến ở chức năng trước: bản sản phẩm từ chối, bản giả cho kiểm thử. Giao diện này đã ghi vào tài liệu giao diện giữa các module để người phụ trách phần đo biết trước khi viết mã gọi thật [6][9].

## 2.4. Dữ liệu liên quan

Một hồ sơ thẻ cứng lưu số điện thoại, đối tượng, cách nhận, địa chỉ, ba khóa lưu trữ ảnh, số căn cước đã băm và trạng thái [4]. Hồ sơ có thể gắn với một đơn mua vé hoặc không gắn [4][6].

Một vé thời gian có một hoặc nhiều phân bổ, mỗi phân bổ ứng với một cửa sổ tháng. Một phân bổ có nhiều dòng, mỗi dòng ứng với một tuyến có chuyến trong cửa sổ, mỗi dòng thuộc một phân bổ [5]. Phân bổ lưu phần giá của cửa sổ, tổng trọng số và nhóm (chia theo tuyến hoặc quỹ chưa chia); dòng lưu trọng số và số tiền của tuyến [5]. Cơ sở dữ liệu chặn ghi trùng cùng một vé và cùng một cửa sổ khi phân bổ chưa bị vô hiệu hóa [6]. Không có bảng hay cột nào được thêm [6].

## 2.5. Điểm chưa chốt

Giao diện lấy chuyến của vé trong cửa sổ là đề xuất của phía Thu; khi phần đo chuyến đi xây thật, cần đối chiếu lại ba tham số (mã vé, ngày bắt đầu và ngày kết thúc cửa sổ) và cách lọc chuyến [6]. Hồ sơ thẻ cứng chưa có luồng duyệt, sản xuất và giao hàng [6]. Việc kiểm ảnh dừng ở so khớp dấu nhận dạng đầu tệp của JPEG và PNG và đuôi cố định; hệ thống không giải mã ảnh, nên chưa kiểm được ảnh hỏng giữa tệp hay dữ liệu lạ nằm sau phần đầu hợp lệ [7].

**Kết đoạn.** Phần này nêu các tác nhân và yêu cầu, quy tắc chia kèm ba ví dụ số đã chốt, luồng nộp hồ sơ và tính phân bổ, dữ liệu liên quan và các điểm chưa chốt.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của Ủy ban nhân dân Thành phố Hà Nội, Phụ lục I mục 3.4. (docs/database/can-cu-qd-3316.md)
[2] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-06 và UP-SALE-07. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[3] Đặc tả yêu cầu phần Bù trừ, yêu cầu UP-CLR-03 đến UP-CLR-05, UP-CLR-09 đến UP-CLR-11 và bảng ca kiểm tra. (docs/specs/kien/srs-08-bu-tru.md)
[4] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, mục 4.6. (docs/database/06-ticket-sales.md)
[5] Thiết kế cơ sở dữ liệu nhóm 08, Phân bổ doanh thu, mục 1, 4.3 và 4.4. (docs/database/08-revenue-clearing.md)
[6] Bảng câu hỏi nghiệp vụ và đặc tả hành vi của chức năng, các câu trả lời ngày 02/11/2026. (.vibe/UNI-32/SPECS.md)
[7] Báo cáo đánh giá vòng một của chức năng, kèm hai câu hỏi người phụ trách trả lời ngày 02/11/2026. (.vibe/UNI-32/REVIEW.md)
[8] Quy tắc nghiệp vụ đã chốt của dự án, bảng số bắt buộc. (CLAUDE.md)
[9] Tài liệu giao diện giữa các module, các dòng về giao diện đọc vé, đọc chuyến và đọc phân bổ. (docs/specs/architecture/03-giao-dien-module.md)
