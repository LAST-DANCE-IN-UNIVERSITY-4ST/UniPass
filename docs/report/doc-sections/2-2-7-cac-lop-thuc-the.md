Các lớp thực thể được trích từ mô tả nghiệp vụ của hệ thống theo năm bước. Bước một là mô tả chức năng của hệ thống trong một đoạn văn: hệ thống quản lý người dùng và phân quyền, hành khách và đối tượng ưu tiên, ví và thẻ, bán vé, mạng lưới tuyến, lượt quẹt và chuyến đi, phân bổ doanh thu vé thời gian cho các tuyến, bù trừ doanh thu giữa các nhà vận hành kèm duyệt hai cấp, gợi ý vé, cảnh báo gian lận và thông báo. Bước hai là lấy các danh từ trong đoạn văn đó, mỗi danh từ chỉ tính một lần. Bước ba là phân loại: danh từ cần lưu trữ và quản lý thì thành lớp thực thể, danh từ mô tả một lớp thì thành thuộc tính, danh từ quá chung, quá trừu tượng hoặc nằm ngoài phạm vi thì bị loại. Bước bốn là xét số lượng của từng quan hệ. Quan hệ một-một được gộp hai lớp làm một, quan hệ một-nhiều được giữ, quan hệ nhiều-nhiều sinh ra một lớp trung gian chứa thông tin riêng của quan hệ, ví dụ thời hạn hiệu lực của việc gán vai trò. Bước năm là xác định loại quan hệ giữa các lớp: kết hợp (association), kết tập (aggregation), hợp thành (composition) hoặc kế thừa (generalization).

Kết quả của bước ba gồm 38 lớp thực thể, nêu trong bảng dưới đây. Tên lớp là tên tiếng Anh dùng trong mã nguồn, nên các lớp đã xây dựng trùng tên với lớp Java trong thư mục entity của máy chủ.

Bảng 3.27. Các lớp thực thể của hệ thống UniPass

| Nhóm | Lớp thực thể | Ý nghĩa |
|---|---|---|
| Người dùng và phân quyền | Người dùng: User | Tài khoản đăng nhập, thuộc loại hành khách hoặc nhân viên |
| | Vai trò: Role | Nhóm quyền và phạm vi dữ liệu mà người giữ vai trò được xem |
| | Quyền: Permission | Một hành động trên một tài nguyên, ví dụ duyệt kỳ bù trừ |
| | Quyền của vai trò: RolePermission | Lớp trung gian giữa vai trò và quyền |
| | Vai trò của người dùng: UserRole | Lớp trung gian giữa người dùng và vai trò, có thời hạn hiệu lực và đơn vị áp dụng |
| | Nhân viên: Staff | Hồ sơ công tác của tài khoản nhân viên |
| | Tổ chức: Organization | Nhà vận hành, trung tâm quản lý hoặc cơ quan nhà nước |
| Hành khách và đối tượng ưu tiên | Hành khách: Passenger | Người đi xe: họ tên, ngày sinh, mức xác minh danh tính |
| | Loại đối tượng ưu tiên: EntitlementType | Danh mục đối tượng được miễn hoặc giảm giá |
| | Đối tượng ưu tiên của hành khách: PassengerEntitlement | Việc một hành khách được công nhận một loại đối tượng, có hiệu lực từ ngày nào đến ngày nào |
| Ví, thẻ và vé | Tài khoản đi lại: TransitAccount | Ví của hành khách, là nơi gắn thẻ và vé |
| | Số dư: AccountBalance | Số dư hiện tại của ví |
| | Thẻ: FareMedium | Mã QR hoặc thẻ NFC dùng để quẹt tại cổng |
| | Bút toán sổ cái: LedgerEntry | Một lần ghi tăng hoặc giảm số dư, không sửa được sau khi ghi |
| | Sản phẩm vé: TicketProduct | Loại vé: vé ngày, vé tuần, vé tháng |
| | Giá vé: TicketPrice | Giá của sản phẩm vé theo từng nhóm hành khách |
| | Đơn mua vé: TicketOrder | Một lần mua vé của hành khách hoặc tại quầy |
| | Dòng đơn mua vé: TicketOrderLine | Lớp trung gian giữa đơn mua vé và sản phẩm vé |
| | Vé của hành khách: PassengerTicket | Vé đã phát hành, có hiệu lực từ ngày nào đến ngày nào |
| | Thanh toán: Payment | Một khoản tiền thu hoặc hoàn cho đơn mua vé |
| Mạng lưới | Tuyến: Route | Tuyến xe buýt hoặc tuyến metro |
| | Nhà vận hành của tuyến: RouteOperator | Lớp trung gian giữa tuyến và tổ chức, có tỷ lệ chia theo từng thời kỳ |
| | Chiều chạy của tuyến: RouteVariant | Một chiều của tuyến, có tổng cự ly |
| | Điểm dừng: Stop | Điểm dừng xe buýt hoặc ga metro, có tọa độ và vùng |
| | Điểm dừng theo chiều: RouteVariantStop | Lớp trung gian giữa chiều chạy và điểm dừng, ghi thứ tự và cự ly cộng dồn |
| | Thiết bị soát vé: AfcDevice | Đầu đọc đặt tại ga hoặc trên xe |
| Lượt quẹt và chuyến đi | Lượt quẹt: TapEvent | Một lần quẹt lên hoặc quẹt xuống |
| | Chuyến đi: Ride | Chuyến đi ghép từ lượt quẹt lên và lượt quẹt xuống, có cự ly và cước |
| | Quy tắc tính cước: FareRule | Giá mở cửa, giá mỗi ki-lô-mét và quy tắc làm tròn |
| Phân bổ và bù trừ | Phân bổ vé thời gian: PassAllocation | Việc chia tiền một vé thời gian cho các tuyến trong một kỳ |
| | Dòng phân bổ: PassAllocationLine | Phần tiền chia cho một tuyến và nhà vận hành |
| | Kỳ bù trừ: SettlementRun | Một lần tính bù trừ cho một khoảng thời gian |
| | Dòng bù trừ: SettlementLine | Một khoản thu hoặc trừ trong kỳ |
| | Sao kê nhà vận hành: OperatorStatement | Bảng tổng hợp của kỳ cho từng nhà vận hành |
| | Phê duyệt kỳ: SettlementApproval | Quyết định duyệt hoặc từ chối của một cấp duyệt |
| Gợi ý, cảnh báo và thông báo | Gợi ý vé: TicketRecommendation | Vé mà hệ thống gợi ý cho một ví, kèm số tiền ước tính tiết kiệm |
| | Cảnh báo gian lận: FraudAlert | Cảnh báo về một thẻ có dấu hiệu bất thường |
| | Thông báo: Notification | Tin gửi đến hành khách |

Các danh từ bị loại ở bước ba có ba loại. Loại thứ nhất là danh từ quá chung, ví dụ "hệ thống" và "thông tin". Loại thứ hai là phần kỹ thuật hỗ trợ, không phải đối tượng nghiệp vụ: phiên đăng nhập, mã OTP, khóa chống gửi trùng, nhật ký hệ thống, mã PIN của ví và bản ghi lượt quẹt bị từ chối. Loại thứ ba là dữ liệu chỉ để hiển thị hoặc tra cứu, không tham gia tính tiền: giờ xuất bến, bản sao dữ liệu metro, căn cứ pháp lý của dòng giá, chính sách duyệt, mẫu thông báo, tệp minh chứng của sao kê và của hồ sơ ưu tiên, hồ sơ xin cấp thẻ vật lý, mô hình AI. Các bảng này vẫn có trong cơ sở dữ liệu và được mô tả ở Chương III. Hồ sơ giấy tờ tùy thân (CCCD) của hành khách quan hệ một-một với hành khách. Theo bước bốn, hai lớp này có thể gộp làm một, nên biểu đồ không vẽ hồ sơ đó thành lớp riêng; các cột của nó được mô tả ở Chương III. Số dư của ví cũng quan hệ một-một với ví, nhưng được giữ thành lớp riêng vì mã nguồn tách riêng hai lớp này, và số dư được đọc và ghi ở mọi lượt quẹt, nạp tiền và mua vé trong khi thông tin ví gần như không đổi (tài liệu thiết kế cơ sở dữ liệu, mục tài khoản và ví).

Biểu đồ dùng bốn loại đường. Đường nét liền không có hình thoi là kết hợp: hai lớp có liên quan với nhau và mỗi đối tượng tồn tại độc lập. Đường có hình thoi trắng ở phía lớp tổng thể là kết tập: lớp tổng thể gồm các phần, nhưng phần có thể tồn tại khi thiếu tổng thể hoặc chuyển sang tổng thể khác. Đường có hình thoi đen là hợp thành: phần sinh ra và mất đi cùng tổng thể, không thể thuộc hai tổng thể. Đường nét đứt nối một lớp vào giữa một đường nhiều-nhiều là lớp liên kết (association class): lớp đó là lớp trung gian của bước bốn, mỗi đối tượng của nó ứng với đúng một cặp đối tượng ở hai đầu đường. Biểu đồ có năm lớp liên kết: Vai trò của người dùng, Quyền của vai trò, Nhà vận hành của tuyến, Điểm dừng theo chiều và Dòng đơn mua vé. Khi chuyển sang thiết kế cơ sở dữ liệu, mỗi lớp liên kết trở thành một bảng có hai khóa ngoại, tức là quan hệ nhiều-nhiều được tách thành hai quan hệ một-nhiều. Số ghi ở hai đầu đường là bản số (multiplicity), cho biết một đối tượng ở đầu này liên kết với bao nhiêu đối tượng ở đầu kia [UML 2.5.1, Object Management Group]. Không có quan hệ nào cần kế thừa nên biểu đồ không dùng loại đường đó. Bốn lớp chưa có lớp Java tương ứng: Bút toán sổ cái, Lượt quẹt và Chuyến đi thuộc phần chưa xây dựng, còn Quyền của vai trò là bảng nối mà lớp Vai trò quản lý trực tiếp. Mỗi lớp ghi đủ các thuộc tính nghiệp vụ. Khóa chính, khóa ngoại và các cột kỹ thuật (số phiên bản bản ghi, thời điểm và người tạo, sửa, xóa, mã băm mật khẩu, khóa chống gửi trùng) không được ghi, vì khóa ngoại đã thể hiện bằng đường quan hệ. Thuộc tính có kiểu User, ví dụ người duyệt, là tham chiếu tới tài khoản người dùng thực hiện thao tác. Thuộc tính của 34 lớp đã có mã nguồn được đối chiếu với từng lớp Java tương ứng; bốn lớp còn lại lấy thuộc tính từ thiết kế cơ sở dữ liệu.

![Hình 3.11. Biểu đồ thực thể hệ thống pha phân tích](../../specs/kien/uc/img/class-00-thuc-the.png)

Hình 3.11. Biểu đồ thực thể hệ thống pha phân tích

Quan hệ giữa các lớp thực thể được xác định như sau.

Người dùng và phân quyền:
- Một người dùng giữ nhiều vai trò theo thời gian, một vai trò có nhiều người dùng. Đây là quan hệ nhiều-nhiều, có lớp liên kết Vai trò của người dùng. Mỗi đối tượng của lớp liên kết ghi thời hạn hiệu lực và, khi vai trò áp dụng cho một đơn vị, ghi đơn vị đó.
- Một vai trò có nhiều quyền, một quyền thuộc nhiều vai trò. Đây là quan hệ nhiều-nhiều, có lớp liên kết Quyền của vai trò.
- Một tài khoản người dùng có tối đa một hồ sơ nhân viên, và hồ sơ nhân viên dùng chính mã của tài khoản nên không tồn tại khi thiếu tài khoản (hợp thành).
- Một tài khoản người dùng có tối đa một hồ sơ hành khách. Hành khách có thể không có tài khoản, ví dụ hành khách được định danh tại quầy, nên đây là kết tập.
- Một tổ chức có nhiều nhân viên, một nhân viên thuộc đúng một tổ chức tại một thời điểm. Khi nhân viên chuyển công tác thì đơn vị của nhân viên được đổi, nên đây là kết tập.

Hành khách và đối tượng ưu tiên:
- Một hành khách có nhiều lần được công nhận đối tượng ưu tiên, và mỗi lần đó không tồn tại khi thiếu hành khách (hợp thành). Mỗi lần thuộc đúng một loại đối tượng. Một loại đối tượng áp dụng cho nhiều hành khách.

Ví, thẻ và vé:
- Một hành khách có tối đa một ví đang mở cho mỗi loại ví. Ví có thể không thuộc hành khách nào, nên đây là kết tập.
- Một ví có đúng một số dư, và số dư không tồn tại khi thiếu ví (hợp thành).
- Một ví có nhiều bút toán sổ cái, và bút toán không tồn tại khi thiếu ví (hợp thành). Một ví có nhiều thẻ, và thẻ có thể chưa gắn với ví nào (kết tập), nhưng tại một thời điểm chỉ một thẻ ảo hoặc thẻ vật lý ở trạng thái đang dùng (quy định của Trung tâm Quản lý và Điều hành, tài liệu thiết kế cơ sở dữ liệu, mục ví và thẻ).
- Một sản phẩm vé có nhiều mức giá, và mức giá không tồn tại khi thiếu sản phẩm (hợp thành).
- Một ví có nhiều đơn mua vé.
- Một đơn mua vé có ít nhất một sản phẩm vé, một sản phẩm vé có trong nhiều đơn. Đây là quan hệ nhiều-nhiều, có lớp liên kết Dòng đơn mua vé ghi số lượng, đơn giá và thành tiền.
- Mỗi dòng đơn đã thanh toán sinh ra các vé của hành khách. Một vé thuộc tối đa một dòng đơn.
- Một đơn mua vé có nhiều lần thanh toán. Một thanh toán có thể dẫn đến nhiều bút toán sổ cái.

Mạng lưới:
- Một tuyến có ít nhất một chiều chạy (hợp thành).
- Một chiều chạy đi qua ít nhất hai điểm dừng, một điểm dừng thuộc nhiều chiều chạy. Đây là quan hệ nhiều-nhiều, có lớp liên kết Điểm dừng theo chiều ghi thứ tự và cự ly cộng dồn của điểm dừng trong chiều đó.
- Một tuyến có ít nhất một nhà vận hành, một tổ chức vận hành nhiều tuyến. Đây là quan hệ nhiều-nhiều, có lớp liên kết Nhà vận hành của tuyến ghi tỷ lệ chia theo từng thời kỳ.

Lượt quẹt và chuyến đi:
- Một thiết bị ghi nhiều lượt quẹt. Một thẻ tạo ra nhiều lượt quẹt. Một lượt quẹt có thể xảy ra tại một điểm dừng đã biết.
- Một chuyến đi được ghép từ một lượt quẹt lên và, nếu hành khách quẹt xuống, thêm một lượt quẹt xuống, nên một chuyến đi có một đến hai lượt quẹt. Lượt quẹt được ghi trước khi ghép chuyến và còn tồn tại khi không ghép được chuyến nào, nên đây là kết tập.
- Một chuyến đi áp dụng tối đa một quy tắc tính cước, và một quy tắc áp dụng cho nhiều chuyến.
- Một chuyến đi có thể dùng một vé thời gian. Một vé thời gian được dùng cho nhiều chuyến.

Phân bổ và bù trừ:
- Một vé thời gian có nhiều lần phân bổ theo từng kỳ. Một lần phân bổ gồm ít nhất một dòng, mỗi dòng ứng với một tuyến và một nhà vận hành (hợp thành).
- Một kỳ bù trừ gồm nhiều dòng bù trừ và nhiều sao kê, và các dòng này không tồn tại khi thiếu kỳ (hợp thành). Một dòng bù trừ có thể bắt nguồn từ một lần phân bổ vé thời gian.
- Một kỳ bù trừ có nhiều quyết định phê duyệt, và quyết định không tồn tại khi thiếu kỳ (hợp thành). Mỗi quyết định thuộc một cấp duyệt.

Gợi ý, cảnh báo và thông báo:
- Một ví nhận nhiều gợi ý vé, một sản phẩm vé xuất hiện trong nhiều gợi ý.
- Một thẻ có thể bị nhiều cảnh báo gian lận.
- Một tài khoản người dùng nhận nhiều thông báo.

Biểu đồ không vẽ hết mọi khóa ngoại trong cơ sở dữ liệu. Nó chỉ vẽ quan hệ giúp hiểu nghiệp vụ, để hình đọc được trên một trang. Khóa ngoại còn lại có trong Chương III, ví dụ chuyến đi trỏ tới tuyến và nhà vận hành, cảnh báo gian lận trỏ tới ví, thiết bị soát vé trỏ tới tổ chức quản lý, và sao kê trỏ tới nhà vận hành mà nó tổng hợp.
