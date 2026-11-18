Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-27
Nguồn tham chiếu: đặc tả yêu cầu phần Ví và thẻ, bảng giao diện giữa các module, thiết kế cơ sở dữ liệu phần tài khoản và ví (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/specs/architecture/03-giao-dien-module.md`, `docs/database/05-account-wallet.md`)

# Chương 2 — Phân tích và thiết kế giữ cước, hoàn phần thừa, trừ một lần

Phần này nêu yêu cầu, giao diện giữa hai module, thứ tự xử lý trong một giao dịch, quy tắc hoàn phần thừa, quyền gọi, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng giữ, hoàn, trừ cước

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-WAL-05 | Giữ cước đến cuối tuyến khi lên buýt điện tử; từ chối khi số dư thiếu | Hệ thống quẹt thẻ của Bảo | [1] |
| UP-WAL-06 | Hoàn phần thừa khi xuống; không ghi gì khi phần thừa bằng 0 | Hệ thống quẹt thẻ của Bảo | [1][2] |
| UP-WAL-07 | Trừ một lần cho metro trả bằng ví | Hệ thống quẹt thẻ của Bảo | [1] |
| Quên xuống | Không có thao tác riêng; không gọi hoàn thì không có dòng hoàn | Hệ thống quẹt thẻ của Bảo | [1][2] |

Tác nhân gọi là hệ thống quẹt thẻ của module Đo, không phải hành khách bấm nút [2].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Ba thao tác là hàm trong chương trình máy chủ, không có lời gọi qua HTTP [2]. Mỗi thao tác nhận một bản ghi lệnh và trả một bản ghi kết quả có số dư lúc kết thúc và cờ cho biết đây là lần gọi lại [2].

Module Đo cung cấp một giao diện tra cự ly với hai hàm: cự ly giữa hai ga và cự ly từ điểm lên đến điểm cuối tuyến. Khi giao diện thật chưa được nối, chương trình dùng bản mặc định từ chối trả lời, để không giữ cước theo cự ly đoán [2][3].

Cước do một nơi tính. Số tiền giữ, hoàn và trừ lấy từ chức năng tính cước, với phương thức buýt hoặc metro, thanh toán điện tử, không làm tròn; ví không tự tính công thức [2][4].

Khoản giữ lấy từ chính dòng giữ cước của chuyến trong sổ, không tin số do bên gọi truyền. Cước thực được tính lại bằng đúng dòng giá mà lần giữ đã dùng, nên đổi giá giữa lúc lên và xuống không làm lệch [2][3]. Phần hoàn bằng khoản giữ trừ cước thực [1][2].

Bảng 2.2. Kết quả hoàn phần thừa

| Tình huống | Kết quả |
|---|---|
| Cước thực nhỏ hơn khoản giữ | Ghi một dòng cộng bằng phần chênh |
| Cước thực bằng khoản giữ | Không ghi dòng, trả hoàn 0 |
| Cước thực lớn hơn khoản giữ | Lỗi 422, không ghi |
| Chưa có khoản giữ, hoặc khoản giữ đã bị đảo | Lỗi 404, không ghi |

Căn cứ của bảng 2.2: phần thừa bằng 0 thì không ghi dòng nào [2]; các trường hợp lỗi do người phụ trách duyệt [3].

Ví dụ có số, quote từ tài liệu. Buýt xuống ở 6 km: phần hoàn bằng khoản giữ trừ (3.000 + 450 × 6), tức khoản giữ trừ 5.700 đ [1][4]. Với bản giả của kiểm thử, tuyến buýt có cuối tuyến cách điểm lên 15.000 m: khoản giữ là 3.000 + 450 × 15 = 9.750 đ, phần hoàn là 9.750 − 5.700 = 4.050 đ. Các số này do người phụ trách chốt cho bản giả [3]. Trong công thức, 3.000 là giá mở cửa buýt, 450 là giá một km, và số km là cự ly tương ứng.

Với metro, hai ga cùng một tuyến cho cước 8.595 đ (ga 1 đến ga 2, 700 m) và 18.625 đ (ga 1 đến ga 12, 12.500 m), quote từ ca kiểm tra đã chốt [3][4].

Quyền gọi. Người gọi là hệ thống quẹt thẻ, nên chức năng không kiểm chủ ví hay quyền nạp ví. Ranh giới là giao diện giữa hai module. Chức năng chỉ kiểm tài khoản tồn tại (lỗi 404) và đang hoạt động (lỗi 422); hoàn tiền vẫn chạy với ví vừa bị khóa [3].

## 2.3. Luồng xử lý

Mỗi thao tác chạy trong một giao dịch, theo các bước sau [2][3].

1. Hệ thống kiểm tài khoản tồn tại và đang hoạt động, đối với giữ và trừ. Hoàn không cần ví đang hoạt động [3].
2. Hệ thống lấy cự ly từ giao diện của module Đo và cước từ chức năng tính cước.
3. Hệ thống khóa dòng số dư của tài khoản.
4. Hệ thống tìm dòng cùng loại của chính chuyến đi. Nếu có và số tiền giống nhau, hệ thống trả lại dòng đó và đánh dấu là lần gọi lại. Nếu số tiền khác, hoặc ví khác, hệ thống trả lỗi 409.
5. Hệ thống kiểm số dư không nhỏ hơn số tiền cần giữ hoặc trừ. Hạn mức âm không được dùng để giữ cước. Thiếu thì trả lỗi 422.
6. Hệ thống ghi dòng sổ qua nơi ghi sổ duy nhất.

Khóa dòng số dư được lấy trước khi kiểm trùng, nên quẹt đúp hoặc thử lại đồng thời chỉ ghi một dòng [3].

## 2.4. Dữ liệu liên quan

Chức năng ghi vào sổ cái ba loại dòng: giữ cước, hoàn phần thừa và trừ cước, mỗi dòng mang nguồn là chuyến đi cùng ngày của chuyến [3]. Một chuyến có tối đa một dòng mỗi loại [3]. Số dư của tài khoản được cập nhật qua nơi ghi sổ duy nhất. Chức năng không ghi vào bản ghi chuyến đi, vì bản ghi này thuộc module Đo [3]. Chức năng không thêm bảng và không thêm chỉ mục [3].

## 2.5. Điểm chưa chốt

Module Đo cần xác nhận tên hàm và kiểu số của giao diện tra cự ly, và việc truyền mã dòng giá từ chuyến đi sang thao tác hoàn [3].

Sàn số dư tối thiểu lúc quẹt lên không được áp dụng trong ví; Bảo quyết có chặn thêm ở lúc quẹt lên không [3].

Công việc suy luận quên xuống và việc ghi số tiền giữ, số tiền hoàn lên chuyến đi thuộc Bảo [3].

Tra dòng theo mã chuyến quét bảng nên cần thêm chỉ mục khi sổ lớn [5].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu, giao diện giữa hai module, quy tắc hoàn phần thừa với ví dụ có số, sáu bước của một thao tác, dữ liệu ghi vào sổ và bốn điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-05, UP-WAL-06, UP-WAL-07 và mục 4 (`docs/specs/tuan-anh/srs-05-vi.md`).
[2] Bản đặc tả nhiệm vụ giữ, hoàn, trừ cước đã được duyệt ngày 28/10/2026, mục 1 (`.vibe/UNI-27/SPECS.md`).
[3] Bản đặc tả nhiệm vụ giữ, hoàn, trừ cước, các câu trả lời của người phụ trách ở mục 4 và quyết định thiết kế ở kế hoạch triển khai (`.vibe/UNI-27/SPECS.md`, `.vibe/UNI-27/PLAN.md`).
[4] Quy tắc nghiệp vụ đã chốt của dự án và các số cố định: buýt 6 km, metro ga 1 đến ga 2 và ga 1 đến ga 12 (`CLAUDE.md`, mục Locked business rules).
[5] Kế hoạch triển khai nhiệm vụ giữ, hoàn, trừ cước, mục 3, quyết định về chỉ mục (`.vibe/UNI-27/PLAN.md`).
