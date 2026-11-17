Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-38
Nguồn tham chiếu: Đặc tả Ví và thẻ, thiết kế cơ sở dữ liệu nhóm Tài khoản và ví mục 4.1, tài liệu API nhóm Thu, bảng hành vi và câu hỏi nghiệp vụ, kế hoạch triển khai và báo cáo đánh giá của chức năng (`.vibe/UNI-38/`)

# Chương 2 — Phân tích và thiết kế ba màn hình hành khách

Phần này nêu tác nhân và yêu cầu, quy tắc hiển thị, luồng của từng màn hình, hai lệnh đọc mới của máy chủ, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Tác nhân là hành khách đã đăng nhập, dùng điện thoại [4].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Mua vé | Chọn một trong ba gói, xem giá máy chủ chốt, trả bằng ví, thấy mã vé đã phát | Hành khách | [4] |
| Thẻ và mã QR | Chưa có thẻ thì tạo thẻ ảo; có thẻ thì hiện mã QR, tự lấy lại mỗi 30 giây | Hành khách | [1][2] |
| Gợi ý | Xem gợi ý đổi gói rẻ hơn, chỉ đọc; màn hình mới có trong thanh điều hướng dưới | Hành khách | [4] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Không màn hình nào tính giá, mức tiết kiệm hay trạng thái thẻ; màn hình chỉ hiển thị đúng số hoặc chữ máy chủ trả [3][4].

Khi phân tích, nhóm phát hiện hai điều. Thứ nhất, không có lệnh nào trả mã tài khoản đi lại của người đăng nhập, trong khi mọi lệnh khác cần mã này. Thứ hai, không có đoạn mã nào tạo tài khoản đi lại cho hành khách mới đăng ký. Vì vậy máy chủ có thêm một lệnh đọc "tài khoản đi lại của người đăng nhập", làm theo cách "đọc, nếu chưa có thì tạo" cho tài khoản kiểu ví nạp tiền trước [4]. Mỗi hành khách chỉ có một tài khoản đang mở [5].

Thứ ba, không có lệnh đọc gợi ý nên máy chủ có thêm một lệnh chỉ đọc, trả gợi ý đang hiệu lực và chưa quá hạn của tài khoản người đăng nhập; không đổi hành vi ghi gợi ý [4].

Một lần mua chỉ một gói. Lệnh tạo đơn cho phép nhiều dòng, nhưng không có yêu cầu nào đòi mua nhiều gói cùng lúc ở màn hình này [4].

Thử lại sau lỗi mạng phải dùng lại cùng khóa chống gửi trùng của hành động đó. Khóa được sinh ở màn hình, giữ ổn định theo gói đang chọn khi tạo đơn và theo đơn khi trả tiền; đổi gói hoặc đổi đơn thì đổi khóa. Cách này kích hoạt cơ chế chống trùng ở máy chủ, vốn không được dùng tới nếu mỗi lần gọi sinh khóa mới. Đây là sửa theo vòng đánh giá thứ nhất, đã được người phụ trách chấp nhận ngày 03/11/2026 [4][6].

Ví dụ từ kiểm thử với phản hồi giả của máy chủ: giá vé tháng hiện đúng 500.000 đồng lấy từ phản hồi; màn hình gợi ý hiện đúng 439.000 đồng và tên gói vé tháng lấy từ phản hồi [7].

## 2.3. Luồng xử lý

Màn hình mua vé [4]:

1. Lần đầu, màn hình lấy mã tài khoản đi lại của người đăng nhập. [4]
2. Hành khách chọn một gói và bấm xem giá. Màn hình gửi lệnh tạo đơn một dòng, kèm khóa chống gửi trùng; máy chủ chốt giá và trả đơn.
3. Màn hình hiện giá lấy từ phản hồi.
4. Hành khách bấm thanh toán bằng ví. Màn hình gửi lệnh thanh toán kèm khóa của đơn.
5. Nếu thành công, màn hình hiện mã vé đã phát và số tiền đã trả từ phản hồi. Nếu số dư không đủ, màn hình hiện lỗi và liên kết sang trang ví. [4]

Màn hình thẻ [4]:

1. Màn hình lấy mã tài khoản đi lại, rồi lấy danh sách thẻ của hành khách.
2. Nếu chưa có thẻ, màn hình hiện nút tạo thẻ ảo; bấm thì gửi lệnh tạo thẻ với mã tài khoản đúng.
3. Nếu có thẻ ảo đang hoạt động, màn hình vẽ mã QR từ chuỗi máy chủ trả và lấy lại sau mỗi 30 giây [1][2].

Màn hình gợi ý [4]: màn hình gọi lệnh đọc gợi ý. Có gợi ý thì hiện số tiền tiết kiệm và tên gói; không có thì hiện trạng thái trống.

Lệnh đọc tài khoản đi lại của người đăng nhập tìm tài khoản đang mở của hành khách; nếu chưa có thì tạo mới và ghi ngay. Nếu hai lời gọi đồng thời cùng tạo và vi phạm chỉ mục duy nhất, lời gọi thua bắt lỗi và đọc lại dòng của lời gọi thắng, không báo lỗi cho hành khách [4][6]. Lệnh đọc gợi ý gọi lệnh trên để lấy mã tài khoản, rồi đọc dòng gợi ý đang hiệu lực chưa quá hạn [4]. Vì nhánh tạo tài khoản có thể xảy ra bên trong lệnh đọc gợi ý, lệnh đọc gợi ý không được đặt ở chế độ chỉ đọc của giao dịch, nếu không PostgreSQL từ chối việc ghi; đây là sửa theo vòng đánh giá thứ nhất [6].

## 2.4. Dữ liệu liên quan

Chức năng không thêm bảng hay cột nào. Lệnh tài khoản đi lại dùng các cột đã có của tài khoản đi lại; lệnh đọc gợi ý chỉ đọc bảng gợi ý đã có [4]. Một hành khách có một tài khoản đi lại đang mở; một tài khoản có nhiều gợi ý, trong đó tối đa một gợi ý đang hiệu lực chưa quá hạn tại một thời điểm đọc [4][5].

## 2.5. Điểm chưa chốt

Nạp ví, nhận hoặc bỏ gợi ý, khóa thẻ nằm ngoài phạm vi và chờ các chức năng khác [4]. Ca "một gợi ý đang hiệu lực mỗi tài khoản" phụ thuộc vào việc tiến trình gợi ý không được gọi hai lần cho cùng một tài khoản; điểm này của chức năng gợi ý chưa được xử lý và chức năng này chỉ đọc [4].

**Kết đoạn.** Phần này nêu ba yêu cầu, quy tắc hiển thị kèm hai ví dụ số, luồng của ba màn hình và hai lệnh đọc mới, dữ liệu liên quan và các điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, yêu cầu UP-WAL-02 và phần mã QR thẻ ảo đổi mỗi 30 giây. (docs/specs/tuan-anh/srs-05-vi.md)
[2] Tài liệu API nhóm Thu, lệnh lấy mã QR của thẻ. (docs/api/thu.md)
[3] Tài liệu công nghệ và demo, mục 2: màn hình hiện đúng số máy chủ trả, không tự tính giá. (docs/specs/architecture/02-cong-nghe-va-demo.md)
[4] Bảng hành vi và câu hỏi nghiệp vụ của chức năng ba màn hình hành khách, các câu trả lời ngày 02/11/2026 và 03/11/2026. (.vibe/UNI-38/SPECS.md)
[5] Thiết kế cơ sở dữ liệu nhóm 05, Tài khoản giao thông và sổ cái, mục 4.1 (một tài khoản mở mỗi hành khách). (docs/database/05-account-wallet.md)
[6] Báo cáo đánh giá vòng một của chức năng, các phát hiện về cách ghi tài khoản và khóa chống gửi trùng. (.vibe/UNI-38/REVIEW.md)
[7] Báo cáo kiểm thử của chức năng, bảng ca kịch bản. (.vibe/UNI-38/TEST.md)
