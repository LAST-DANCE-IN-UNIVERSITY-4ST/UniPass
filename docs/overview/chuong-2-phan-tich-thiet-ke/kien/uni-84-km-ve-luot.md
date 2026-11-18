Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-84
Nguồn tham chiếu: Bản đặc tả của chức năng (.vibe/UNI-84/SPECS.md); Giao diện giữa các module, mục 2.1 (docs/specs/architecture/03-giao-dien-module.md); Thiết kế dữ liệu doanh thu và bù trừ, mục 4.9 (docs/database/08-revenue-clearing.md)

# Chương 2 — Phân tích và thiết kế: quãng đường và hành khách của dòng vé lượt

Chương này nêu yêu cầu, các quyết định của người phụ trách, quy tắc có ví dụ số, luồng đọc dữ liệu, dữ liệu liên quan và rủi ro đã biết.

## 2.1. Tác nhân và yêu cầu

Người dùng của chức năng là người lập kỳ, người duyệt và kế toán nhà vận hành khi xem sao kê hoặc chi tiết kỳ [1].

Bảng 2.1. Yêu cầu của chức năng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Quãng đường của dòng | Bằng tổng quãng đường ghi trên đúng các chuyến mà cước của dòng đã cộng, tính lúc đọc từ dữ liệu chuyến, không thêm cột | Người lập kỳ, người duyệt, kế toán | [1] |
| Giá trị 0 và rỗng | Tổng là giá trị thật trong cơ sở dữ liệu, kể cả 0. Chỉ rỗng khi không chuyến nào có quãng đường | Người lập kỳ, người duyệt, kế toán | [1] |
| Hiển thị | Khi máy chủ không có số liệu, giao diện hiện "—", không điền số mặc định, và tổng cột không cộng số không có | Người lập kỳ, người duyệt, kế toán | [1] |
| Số tiền | Số tiền, cách gom dòng và mã băm đầu vào không đổi | Hệ thống | [1] |
| Tên người đi | Dòng con vé lượt hiện tên hành khách đã đi, thêm theo yêu cầu ngày 12/11/2026 | Người lập kỳ, người duyệt, kế toán | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Người phụ trách đã quyết định như sau ngày 12/11/2026 [1].

Bảng 2.2. Quyết định của người phụ trách

| Vấn đề | Quyết định |
|---|---|
| Nơi tính quãng đường | Tính lúc đọc từ dữ liệu chuyến, không đổi cấu trúc cơ sở dữ liệu [1] |
| Hàm đọc dữ liệu chuyến | Người phụ trách module Chia và Duyệt thêm một hàm vào giao diện chuyến của module Đo và báo cho người phụ trách module Đo [1] |
| Tập chuyến cộng quãng đường | Các chuyến lấy theo cùng bộ lọc với tổng cước, đọc lúc xem [1] |
| Chuyến quên quẹt ra | Vẫn tính, đúng quãng đường đã ghi trên chuyến [1] |
| Số lượt | Là số chuyến thật của nhóm, thay cho giá trị gán cứng bằng 1 [1] |
| Vé tháng thiếu quãng đường | Trả rỗng và hiện "—" [1] |
| Số mặc định của giao diện | Bỏ cả 16 và 24 lượt [1] |
| Mã và tên tuyến của dòng vé lượt | Lấy từ dữ liệu tuyến [1] |
| Quãng đường 0 m | Hiện 0 km, không nhầm với không có số liệu [1] |

Bộ lọc chuyến của một dòng vé lượt gồm các chuyến thanh toán điện tử, đã hoàn tất hoặc đã suy ra lối ra, đã thu cước và có cước lớn hơn 0 [1]. Một dòng là nhóm các chuyến cùng tổ chức, tuyến và ngày vận hành [2].

Ví dụ về quãng đường: một nhóm có hai chuyến, một chuyến hoàn tất ghi 1.000 m và một chuyến quên quẹt ra ghi 2.500 m, thì quãng đường của dòng là 1.000 + 2.500 = 3.500 m, màn hình hiện 3,5 km, và số lượt là 2 [3]. Hai chuyến không thỏa bộ lọc, một chuyến tiền mặt và một chuyến chưa thu cước, không được cộng vào quãng đường và số lượt [3].

Ví dụ về số tiền: dòng có số tiền 8.595 đồng (giá trị đã khóa của metro 2A, ga 1 đến ga 2) vẫn giữ 8.595 đồng sau khi quãng đường được bổ sung, vì quãng đường chỉ để hiển thị [4][3].

Về tên người đi: dòng con hiện tối đa ba họ tên, mỗi người một lần theo thứ tự chuyến đầu tiên, kèm "và N người khác" khi còn nữa [1]. Chuyến không gắn hành khách tính là một khách vãng lai: nhóm chỉ có khách vãng lai hiện "Khách vãng lai", nhóm lẫn thì khách vãng lai nằm trong số người khác [1]. Họ tên hiện đầy đủ, giống dòng vé tháng trên cùng màn hình [1].

## 2.3. Luồng xử lý

1. Người dùng mở sao kê hoặc chi tiết kỳ [1].
2. Máy chủ gom ngày nhỏ nhất và ngày lớn nhất của các dòng vé lượt trong danh sách, rồi hỏi module Đo đúng một lần cho cả danh sách, không hỏi lặp theo từng dòng [1].
3. Module Đo nhóm các chuyến theo tổ chức, tuyến và ngày, cùng bộ lọc với tổng cước, và trả số chuyến, tổng mét, mã tuyến, tên tuyến và danh sách tên người đi [1][5].
4. Máy chủ khớp mỗi dòng với nhóm cùng tổ chức, tuyến, ngày và gán các giá trị vào dòng [1].
5. Nếu dòng không khớp nhóm nào thì quãng đường và số lượt để rỗng, máy chủ không báo lỗi [3].
6. Giao diện hiện "—" cho giá trị rỗng, 0 km cho quãng đường 0, và không cộng giá trị rỗng vào tổng [1].

Dòng vé tháng giữ nguyên cách đọc cũ từ các dòng phân bổ [1]. Chức năng không có sơ đồ UC hay tuần tự riêng.

## 2.4. Dữ liệu liên quan

Quãng đường, số chuyến và tên người đi không được lưu thêm. Chúng được tính lúc đọc từ dữ liệu của các chuyến: mỗi chuyến có quãng đường đã ghi, trạng thái, hình thức thanh toán, cước và hành khách đi chuyến đó (có thể không có) [1]. Mã và tên tuyến lấy từ dữ liệu tuyến, mỗi chuyến thuộc một tuyến [1]. Dòng kỳ không lưu danh sách chuyến của nó [1].

Giao diện giữa các module nằm ở đặc tả kiến trúc: module Đo cung cấp hàm đọc cước của các chuyến vé lượt cho module Chia và Duyệt, và chức năng này thêm một hàm đọc cùng loại cho quãng đường và hành khách, mặc định trả danh sách rỗng để các bản giả trong kiểm thử vẫn chạy [6][1].

## 2.5. Điểm chưa chốt

Nếu chuyến được sửa sau khi kỳ đã chốt, quãng đường lúc xem có thể lệch số lúc chốt, vì dòng kỳ không lưu quãng đường. Số tiền không đổi vì số tiền đã lưu trên dòng. Hướng lưu quãng đường thành một cột của dòng kỳ cần đổi cấu trúc cơ sở dữ liệu, và người phụ trách đã không chọn hướng này [1].

Phần tên người đi chưa qua vòng rà soát tự động, theo yêu cầu bỏ bước này của người phụ trách vì công việc gấp [1].

**Kết đoạn.** Mục 2.1 đến 2.5 gồm yêu cầu, chín quyết định và quy tắc tên người đi cùng hai ví dụ có số, luồng đọc một lần cho cả danh sách, dữ liệu tính lúc đọc và hai điểm chưa chốt.

## Tài liệu tham chiếu

[1] Bản đặc tả của chức năng, mục 1 (hành vi) và mục 3 (các câu hỏi và trả lời của người phụ trách ngày 12/11/2026), mục 5 (rà soát). (.vibe/UNI-84/SPECS.md)

[2] Thiết kế dữ liệu doanh thu và bù trừ, mục 4.9; Đặc tả yêu cầu phần Bù trừ doanh thu, yêu cầu UP-CLR-02 và quyết định gom dòng vé lượt ngày 30/10/2026. (docs/database/08-revenue-clearing.md; docs/specs/kien/srs-08-bu-tru.md)

[3] Kế hoạch và kết quả kiểm thử của chức năng, ca về quãng đường, số lượt, chuyến bị loại và số tiền. (.vibe/UNI-84/TEST.md)

[4] Quy tắc nghiệp vụ đã khóa của dự án, bảng số liệu bắt buộc: metro 2A, ga 1 đến ga 2 là 8.595 đồng. (CLAUDE.md)

[5] Bản đặc tả của chức năng, mục 3, các câu hỏi về mã tuyến, tên tuyến và tên người đi. (.vibe/UNI-84/SPECS.md)

[6] Giao diện giữa các module, mục 2 và 2.1. (docs/specs/architecture/03-giao-dien-module.md)
