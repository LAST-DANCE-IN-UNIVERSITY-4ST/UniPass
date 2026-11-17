Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-72
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; thiết kế cơ sở dữ liệu nhóm ví, nhóm bán vé, nhóm danh mục giá vé, nhóm hệ thống; tổng quan chức năng khóa chống gửi trùng (xem danh sách cuối file)

# Chương 2 — Phân tích và thiết kế: sửa lỗi nạp ví, sao kê ví, lịch sử mua vé và dữ liệu demo

Chương này nêu bốn việc của chức năng, quy tắc áp dụng cho từng việc, luồng xử lý, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Tác nhân chính là hành khách đã đăng nhập. Người vận hành hệ thống bật dữ liệu demo bằng một biến cấu hình khi khởi động máy chủ [1].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Sửa lỗi nạp ví | Gửi lại đúng một lệnh nạp tiền (cùng khóa chống gửi trùng) phải trả lại kết quả cũ, không cộng tiền lần nữa | Hành khách | [1] |
| Sao kê ví | Xem lịch sử giao dịch của ví, phân trang, lọc theo khoảng ngày | Hành khách | [1] |
| Lịch sử mua vé | Xem danh sách vé mình đã mua | Hành khách | [1] |
| Dữ liệu demo | Nạp thêm tiền và mua 20 vé cho tài khoản demo thứ hai, đi qua đúng luồng nghiệp vụ thật | Người vận hành | [1] |
| Giao diện | Làm lại năm màn hình hành khách (mua vé, thẻ giao thông, gợi ý vé, ví điện tử, hồ sơ cá nhân) theo một kiểu thiết kế chung | Hành khách | [1] |

Bảng 2.1. Yêu cầu của chức năng

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

**Nạp ví và khóa chống gửi trùng.** Trước chức năng này, lệnh nạp tiền chỉ lưu khóa do trình duyệt gửi vào dòng thanh toán, không kiểm tra trùng. Gửi lại đúng khóa cũ vẫn cộng tiền lần nữa. Lỗi này đã được ghi nhận trong chính phần mô tả của lệnh nạp tiền, và người phụ trách quyết định sửa ngay trong chức năng này [1].

Cách sửa dùng lại cơ chế khóa chống gửi trùng đã xây cho đơn vé và thanh toán vé, không tạo cơ chế thứ hai [5]. Lệnh nạp tiền được đăng ký thành một loại lệnh riêng trong cơ chế đó [1]. Dấu vân tay của lệnh gồm mã tài khoản và số tiền: cùng khóa nhưng khác số tiền bị từ chối với mã 409, không coi là lần gửi lại [1]. Khóa nằm trong tiêu đề yêu cầu (header), cùng cách với lệnh tạo đơn vé [1]. Độ dài khóa nằm trong khoảng 1 đến 70 ký tự [1].

Việc sửa ở máy chủ chưa đủ, vì khóa chỉ có tác dụng khi trình duyệt gửi lại đúng khóa cũ. Vòng rà soát thứ nhất sau khi viết mã phát hiện màn nạp tiền sinh khóa mới ở mỗi lần bấm, kể cả lần bấm lại sau khi phản hồi trước bị mất. Máy chủ khi đó coi đây là lệnh khác và cộng tiền thêm [6]. Cách sửa: màn nạp tiền giữ khóa trong bộ nhớ của trang, chỉ sinh khóa mới khi số tiền thay đổi hoặc sau một lần nạp thành công [6].

**Sao kê ví.** Sổ cái của ví là bảng ghi bất biến, đã có chỉ mục theo tài khoản và thời điểm ghi giảm dần dành cho việc liệt kê [2]. Sao kê trả về từng trang, giao dịch mới nhất trước, lọc tùy chọn theo khoảng ngày [1]. Chỉ chủ tài khoản được đọc, người khác nhận mã 403, cùng quy tắc với việc xem số dư [1]. Mỗi dòng gồm loại giao dịch, chiều, số tiền, số dư sau giao dịch và thời điểm. Các khóa nguồn kỹ thuật không được trả ra, vì hành khách chỉ cần biết đó là giao dịch gì [1].

**Lịch sử mua vé.** Danh sách vé của chính hành khách dùng lại cấu trúc dữ liệu vé đã phát hành ở chức năng đơn vé [3]. Mọi hành khách đã đăng nhập xem được vé của mình mà không cần quyền riêng. Bản đầu gắn quyền mua vé vào việc xem, nên một hành khách bị hạn chế quyền mua thêm sẽ không xem lại được vé đã mua. Quyền đó được bỏ khi rà soát [1].

**Dữ liệu demo.** Giá ba loại vé thời gian lấy từ bảng giá, hạng thường: vé nhiều ngày 50.000đ, vé nhiều tuần 200.000đ, vé nhiều tháng 500.000đ [4]. Tài khoản demo thứ hai có ví sẵn 100.000đ từ chức năng sổ cái ví, giá trị này không được sửa [1]. Người phụ trách đã đồng ý cấu hình sau [1]:

- nạp thêm 3.000.000đ qua đúng luồng nạp tiền;
- mua 20 đơn, mỗi đơn một vé: 14 vé nhiều ngày, 4 vé nhiều tuần, 2 vé nhiều tháng;
- chấp nhận thời điểm của 20 đơn là lúc chạy chương trình nạp dữ liệu, không rải ngày.

Ví dụ có số: tổng tiền vé là 14 × 50.000 + 4 × 200.000 + 2 × 500.000 = 700.000 + 800.000 + 1.000.000 = 2.500.000đ. Số dư sau khi seed là 100.000 + 3.000.000 − 2.500.000 = 600.000đ [1]. Dữ liệu demo chỉ chạy khi biến cấu hình bật, không nằm trong tập lệnh tạo bảng của hệ thống [1]. Dữ liệu demo của hai module còn lại không thuộc chức năng này [1].

## 2.3. Luồng xử lý

Luồng nạp tiền có gửi lại:

1. Hành khách nhập số tiền và xác nhận. Trình duyệt gửi lệnh nạp kèm khóa chống gửi trùng.
2. Máy chủ tìm khóa. Nếu chưa có, máy chủ ghi thanh toán, dòng sổ cái và số dư trong một giao dịch, rồi lưu kết quả cùng khóa [5].
3. Nếu hành khách bấm lại với cùng số tiền, trình duyệt gửi lại đúng khóa cũ. Máy chủ trả lại kết quả đã lưu và không ghi thêm dòng nào [1].
4. Nếu khóa cũ đi kèm số tiền khác, máy chủ trả mã 409 và không ghi gì [1].

Luồng chạy dữ liệu demo:

1. Khi máy chủ khởi động với biến cấu hình bật, chương trình nạp dữ liệu gọi chương trình tạo ví demo trước, nếu có [1].
2. Chương trình dựng phiên đăng nhập tạm cho tài khoản demo thứ hai, vì chương trình chạy ngoài một yêu cầu HTTP thật [1].
3. Chương trình gọi lần lượt lệnh nạp tiền, lệnh tạo đơn và lệnh thanh toán đơn, mỗi lệnh với một khóa cố định [1].
4. Chạy lại lần hai chỉ nhận lại kết quả cũ qua khóa chống gửi trùng, không cần bước kiểm tra "đã seed chưa" riêng [1].

Hai chương trình nạp dữ liệu không có thứ tự chạy được đảm bảo với nhau. Vì vậy chương trình vé tự gọi chương trình ví trước. Điểm này lộ ra khi tách bộ kiểm thử sang cơ sở dữ liệu riêng [1].

## 2.4. Dữ liệu liên quan

Chức năng không thêm bảng. Dữ liệu đọc và ghi gồm:

- sổ cái ví: mỗi lần nạp hay trả tiền là một dòng không sửa được; một tài khoản có nhiều dòng, mỗi dòng thuộc một tài khoản [2];
- khóa chống gửi trùng: mỗi lệnh nạp, tạo đơn hay thanh toán lưu một khóa, kèm kết quả đã trả [5];
- đơn vé và vé đã phát hành: một đơn có nhiều dòng, mỗi vé đã phát hành thuộc một đơn [3].

Số dư của ví được cập nhật cùng giao dịch với dòng sổ cái [1].

## 2.5. Điểm chưa chốt

- Dấu vân tay mã tài khoản cộng số tiền của lệnh nạp là thiết kế mới của chức năng này. Nó chưa qua vòng duyệt nghiệp vụ riêng như đơn vé, nên nhóm xem lại khi duyệt [1].
- Dữ liệu demo cho module Đo (tuyến, điểm dừng, ưu đãi) và module Chia & Duyệt (bù trừ, duyệt) thuộc việc riêng với người phụ trách từng module [1].

Năm màn hình hành khách được làm lại theo một kiểu thiết kế chung, giữ nguyên bảng màu và khoảng cách đã khóa của chuẩn giao diện. Hai thành phần dùng chung mới thay cho khung tự vẽ ở từng màn [7]. Mô tả từng màn nằm ở chương 3.

**Kết đoạn.** Chương này nêu bốn yêu cầu, quy tắc nạp ví có khóa chống gửi trùng, sao kê, lịch sử mua vé, cấu hình dữ liệu demo với ví dụ 600.000đ, hai luồng xử lý, dữ liệu liên quan và hai điểm chưa chốt.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, phần 1 (hành vi), phần 2 (ngoài phạm vi) và phần 4 (câu hỏi đã được người phụ trách trả lời), duyệt ngày 04/11/2026. (.vibe/UNI-72/SPECS.md)

[2] Thiết kế cơ sở dữ liệu nhóm ví và tài khoản, mục 4.5 (sổ cái bất biến). (docs/database/05-account-wallet.md)

[3] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 4.4 (vé đã phát hành). (docs/database/06-ticket-sales.md)

[4] Thiết kế cơ sở dữ liệu nhóm danh mục sản phẩm và giá vé, mục 4.5 (giá vé thời gian). (docs/database/04-fare-product-catalog.md)

[5] Tổng quan chức năng khóa chống gửi trùng, chương 2, mục 2.3 và 2.4. (docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-29-khoa-chong-gui-trung.md)

[6] Biên bản rà soát vòng 1 của chức năng, mục phát hiện mức Major về khóa chống gửi trùng ở trình duyệt. (.vibe/UNI-72/REVIEW.md)

[7] Chuẩn thiết kế giao diện UniPass, nguyên tắc dùng một bảng màu và một thang khoảng cách cho mọi màn hình. (.claude/skills/unipass-design-system/SKILL.md)
