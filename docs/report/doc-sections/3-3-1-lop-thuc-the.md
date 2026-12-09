Biểu đồ lớp thực thể thiết kế được suy ra từ cơ sở dữ liệu ở mục 3.3.2: mỗi bảng là một lớp, mỗi cột là một thuộc tính và mỗi khóa ngoại là một quan hệ liên kết. Tên lớp là tên bảng bỏ tiền tố tbl. Kiểu dữ liệu của cột được đổi sang kiểu của ngôn ngữ lập trình theo Bảng 2.64. Số tiền là số nguyên đồng kiểu Long và cự ly là số nguyên mét kiểu Integer, vì hệ thống không dùng số thực cho tiền và cự ly.

Mọi lớp còn có năm thuộc tính kiểm soát: thời điểm tạo, người tạo, thời điểm sửa, người sửa và số phiên bản. Chúng được kế thừa từ một lớp cha chung nên không vẽ lại ở từng lớp. Người tạo và người sửa là khóa ngoại tới tài khoản đăng nhập, cũng không vẽ thành quan hệ để các biểu đồ không bị rối. Hai bảng lưu phiên đăng nhập do thư viện Spring Session tạo ra là hạ tầng, không thuộc thiết kế nghiệp vụ nên không đưa vào.

Bảng 2.64. Kiểu dữ liệu của cột và kiểu thuộc tính của lớp

| Kiểu của cột | Kiểu thuộc tính | Dùng cho |
|---|---|---|
| uuid | UUID | Mã định danh của hành khách, ví, thẻ, vé, đơn hàng |
| integer, smallint | Integer, Short | Mã danh mục, cự ly bằng mét, số thứ tự |
| bigint | Long | Số tiền bằng đồng, mã dòng sổ cái, chuyến đi, lượt quẹt |
| varchar, text | String | Mã, tên, trạng thái, nội dung |
| boolean | Boolean | Cờ đúng sai |
| date | LocalDate | Ngày vận hành, ngày hiệu lực |
| timestamptz | OffsetDateTime | Thời điểm có múi giờ |
| numeric | BigDecimal | Tọa độ, điểm số |
| jsonb | Map | Dữ liệu mở rộng dạng khóa giá trị |

**● Nhóm lớp: Người dùng và phân quyền**

Nhóm này giữ tài khoản đăng nhập, vai trò, quyền và hồ sơ nhân viên. Một tài khoản có nhiều vai trò và một vai trò có nhiều quyền, nên hai quan hệ nhiều nhiều được tách qua bảng nối. Bảng tổ chức có thể lồng nhau để biểu diễn đơn vị cấp trên và đơn vị trực thuộc.

Hình 2.52. Biểu đồ lớp thực thể nhóm người dùng và phân quyền

**● Nhóm lớp: Mạng lưới tuyến, điểm dừng và thiết bị**

Nhóm này giữ mạng lưới: tuyến, nhà vận hành của tuyến, biến thể lộ trình, điểm dừng, thứ tự điểm dừng kèm cự ly cộng dồn, thiết bị soát vé, xe và ca xe. Cự ly luôn là số nguyên mét và lấy từ cự ly cộng dồn trên biến thể, không tính theo đường chim bay.

Hình 2.53. Biểu đồ lớp thực thể nhóm mạng lưới tuyến, điểm dừng và thiết bị

**● Nhóm lớp: Lịch chạy đã công bố**

Nhóm này lưu lịch chạy đã công bố: biểu đồ giờ xuất bến của xe buýt theo thông báo của Tổng công ty Vận tải Hà Nội và giờ tàu của metro chép từ trang của Hà Nội Metro. Lịch chỉ để tra cứu và gợi ý hành trình, không dùng để tính cước.

Hình 2.54. Biểu đồ lớp thực thể nhóm lịch chạy đã công bố

**● Nhóm lớp: Hành khách, căn cước và ưu đãi**

Nhóm này giữ hành khách, hồ sơ căn cước, danh mục đối tượng miễn giảm, hồ sơ miễn giảm và ảnh minh chứng. Một hành khách gắn với tối đa một tài khoản đăng nhập, và có thể có nhiều hồ sơ qua các thời kỳ.

Hình 2.55. Biểu đồ lớp thực thể nhóm hành khách, căn cước và ưu đãi

**● Nhóm lớp: Ví, thẻ và thanh toán**

Nhóm này giữ ví và tiền: tài khoản đi lại, số dư, mã PIN đã băm, thẻ, khoản thanh toán và sổ cái. Sổ cái chỉ thêm, không sửa, và số dư luôn bằng tổng các dòng sổ cái. Mọi số tiền là số nguyên đồng.

Hình 2.56. Biểu đồ lớp thực thể nhóm ví, thẻ và thanh toán

**● Nhóm lớp: Giá vé và bán vé thời gian**

Nhóm này giữ giá và việc bán vé: quy tắc giá, văn bản căn cứ, loại vé, giá vé, đơn mua, dòng đơn, vé của hành khách và hóa đơn hoàn tiền chênh lệch khi hồ sơ miễn giảm được duyệt sau lúc mua.

Hình 2.57. Biểu đồ lớp thực thể nhóm giá vé và bán vé thời gian

**● Nhóm lớp: Quẹt thẻ và chuyến đi**

Nhóm này giữ lượt quẹt thẻ và chuyến đi. Mỗi lượt quẹt được ghi lại dù được chấp nhận hay bị từ chối, và chuyến đi được ghép từ lượt quẹt lên với lượt quẹt xuống. Chuyến chụp lại nhà vận hành của tuyến lúc đi.

Hình 2.58. Biểu đồ lớp thực thể nhóm quẹt thẻ và chuyến đi

**● Nhóm lớp: Phân bổ doanh thu và bù trừ**

Nhóm này giữ việc chia doanh thu vé thời gian cho các tuyến và kỳ bù trừ giữa các nhà vận hành: phân bổ, dòng phân bổ, kỳ bù trừ, sao kê, quyết định duyệt hai cấp, chính sách duyệt và tệp minh chứng.

Hình 2.59. Biểu đồ lớp thực thể nhóm phân bổ doanh thu và bù trừ

**● Nhóm lớp: Thông báo và nhật ký hệ thống**

Nhóm này giữ mẫu thông báo, thông báo đã gửi, lựa chọn nhận thông báo của hành khách và nhật ký nghiệp vụ của hệ thống.

Hình 2.60. Biểu đồ lớp thực thể nhóm thông báo và nhật ký hệ thống
