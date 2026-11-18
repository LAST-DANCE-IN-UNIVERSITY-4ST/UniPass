Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-84
Nguồn tham chiếu: Thiết kế dữ liệu doanh thu và bù trừ, mục 4.9 và 6 (docs/database/08-revenue-clearing.md); Đặc tả phần Bù trừ doanh thu, UP-CLR-02 và UP-CLR-19 (docs/specs/kien/srs-08-bu-tru.md); Bản đặc tả của chức năng (.vibe/UNI-84/SPECS.md)

# Chương 1 — Quãng đường và hành khách của dòng vé lượt trên sao kê

Chương này nêu một sai lệch quan sát được trên sao kê của kỳ thử, nguyên nhân, các quy định liên quan và phạm vi sửa.

## 1.1. Bài toán

Sao kê của nhà vận hành liệt kê từng dòng doanh thu của kỳ bù trừ. Mỗi dòng cho biết số lượt lên xe, tổng quãng đường và số tiền, để người đọc đối chiếu ba số này với nhau [1]. Với vé tháng, số lượt và quãng đường lấy từ các dòng phân bổ theo tuyến, đọc lúc xem sao kê và không lưu thêm cột [1]. Với vé lượt, mỗi dòng gom các chuyến của một tổ chức, một tuyến và một ngày vận hành, và số tiền là tổng cước đã thu của các chuyến đó [2].

Khi xem sao kê của kỳ thử, một dòng vé lượt ghi 3.000 đồng nhưng cột quãng đường hiện 22 km [3]. Công thức cước buýt đã khóa là 3.000 đồng mở cửa cộng 450 đồng mỗi km [4], nên một chuyến 22 km không thể có cước 3.000 đồng. Hai con số trên cùng một dòng không thể cùng đúng.

Chức năng này làm cho quãng đường, số lượt, tên tuyến và tên người đi của dòng vé lượt lấy từ dữ liệu chuyến thật, và giao diện không hiện số không có trong dữ liệu.

## 1.2. Căn cứ và nguyên nhân

Thiết kế dữ liệu chỉ quy định quãng đường trên sao kê cho vé tháng: tổng quãng đường của các dòng phân bổ, đọc lúc xem, không thêm cột [1]. Các tài liệu không nêu quãng đường của dòng vé lượt, nên đó là một câu hỏi mở. Người phụ trách đã trả lời câu hỏi này ngày 12/11/2026 [5].

Bảng 1.1. Quy định liên quan đến dòng vé lượt

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Cách gom dòng vé lượt | Mỗi tổ chức, mỗi tuyến, mỗi ngày vận hành có một dòng vé lượt | Thiết kế dữ liệu, mục 4.9; yêu cầu UP-CLR-02 [1][2] |
| Quãng đường trên sao kê | Lưu bằng mét, màn hình hiện bằng km, tính cho vé tháng | Yêu cầu UP-CLR-19 [2] |
| Công thức cước buýt | 3.000 đồng mở cửa cộng 450 đồng mỗi km | Quy tắc nghiệp vụ đã khóa của dự án [4] |

Kiểm tra mã nguồn và dữ liệu thử ngày 12/11/2026 tìm ra ba nguyên nhân [3].

Bảng 1.2. Nguyên nhân của số liệu sai trên dòng vé lượt

| Chỗ | Điều xảy ra | Căn cứ |
|---|---|---|
| Phía máy chủ | Dòng vé lượt không lưu quãng đường. Khi bổ sung dữ liệu để trả về, máy chủ chỉ điền quãng đường cho dòng vé tháng, nên quãng đường của dòng vé lượt luôn rỗng. Số lượt bị gán cứng bằng 1, mã và tên tuyến cũng rỗng | Hiện trạng ghi trong bản đặc tả [3] |
| Phía giao diện | Khi máy chủ không trả quãng đường, màn hình tự điền 22 km cho buýt và 13 km cho metro, và 16 hoặc 24 lượt khi thiếu số lượt. Các số này không đến từ dữ liệu | Hiện trạng ghi trong bản đặc tả [3] |
| Dữ liệu thử | Chuyến của dòng đó lên và xuống cùng một điểm dừng nên quãng đường ghi nhận là 0 m. Cước 3.000 đồng khớp công thức với 0 km | Kiểm tra dữ liệu thử ngày 12/11/2026 [3] |

## 1.3. Mục tiêu của chức năng

1. Quãng đường của dòng vé lượt bằng tổng quãng đường ghi trên đúng các chuyến mà cước của dòng đã cộng, tính lúc đọc, không thêm cột (xem 2.2 và 3.3) [5].
2. Giao diện hiện "—" khi máy chủ không có số liệu và hiện 0 km khi quãng đường thật là 0, không điền số mặc định (xem 2.2 và 3.3) [5].
3. Số tiền, cách gom dòng và mã băm dữ liệu đầu vào của kỳ không đổi (xem 2.2 và 3.3) [3].
4. Dòng con của vé lượt hiện tên người đi, theo yêu cầu thêm ngày 12/11/2026 (xem 2.6 và 3.3) [5].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: cách đọc quãng đường, số lượt, tên tuyến và tên người đi của dòng vé lượt; cách hiển thị của các số này trên màn hình [5]. Không có thay đổi cấu trúc cơ sở dữ liệu [3].

Đã thiết kế nhưng chưa xây dựng: báo cáo PDF còn in "0 lượt, 0 km" cho dòng không có số liệu, và nhãn Metro của dòng con còn nhận diện theo mã tuyến viết cứng. Người phụ trách hoãn hai việc này vì ngoài yêu cầu [5].

Điểm chưa chốt: kết quả kiểm tra dữ liệu thử mà người phụ trách được đề nghị gửi, để biết quãng đường thật của chuyến có gần 22.000 m hay không, chưa được gửi. Người phụ trách chọn bỏ qua, và nếu sau này quãng đường thật gần 22.000 m mà cước 3.000 đồng thì mở công việc riêng cho module Thu và Đo [5].

Công thức tính cước thuộc module Thu và không thay đổi [3].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu sai lệch trên dòng vé lượt, ba nguyên nhân, các quy định liên quan, bốn mục tiêu và phạm vi cùng một điểm chưa chốt.

## Tài liệu tham chiếu

[1] Thiết kế dữ liệu doanh thu và bù trừ, mục 4.9 (dòng kỳ, sản lượng trên sao kê) và mục 6 bước 2. (docs/database/08-revenue-clearing.md)

[2] Đặc tả yêu cầu phần Bù trừ doanh thu, yêu cầu UP-CLR-02 và UP-CLR-19, quyết định gom dòng vé lượt ngày 30/10/2026. (docs/specs/kien/srs-08-bu-tru.md)

[3] Bản đặc tả của chức năng, mục 1 (hành vi và hiện trạng) và mục 2 (phạm vi), kiểm tra ngày 12/11/2026. (.vibe/UNI-84/SPECS.md)

[4] Quy tắc nghiệp vụ đã khóa của dự án, mục cước buýt. (CLAUDE.md)

[5] Bản đặc tả của chức năng, mục 3 (các câu hỏi và trả lời của người phụ trách ngày 12/11/2026). (.vibe/UNI-84/SPECS.md)
