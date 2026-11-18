Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-75
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; bảng kết quả kiểm thử; biên bản rà soát vòng 1 và vòng 2 (xem danh sách cuối file)

# Chương 3 — Cài đặt và thử nghiệm: hủy vé, mã PIN ví, lịch sử chuyến đi

Chương này mô tả cách triển khai, các màn hình và lệnh gọi, 19 ca kịch bản, 2 ca đơn vị và 7 ca màn hình đã ghi nhận, kết quả đối chiếu và bảng tên trong mã nguồn.

## 3.1. Cách triển khai

**Giao diện.** Giao diện dùng Next.js, Ant Design và Tailwind CSS. Hai thành phần dùng chung mới là dải tiêu đề nền chuyển màu và thanh bước của luồng mua vé. Chúng phục vụ sáu màn hình hành khách: mua vé, thẻ và mã QR, ví, gợi ý vé, hồ sơ, lịch sử chuyến đi [1]. Trang quản lý kỳ bù trừ nhận thêm bảng lập lịch phân bổ, chỉ hiện với người có quyền chạy bù trừ [1]. Hai màu mới được thêm vào bộ màu, các màu cũ giữ nguyên [1].

**Máy chủ.** Máy chủ viết bằng Spring Boot 3.4 và Java 21. Phần hủy vé nằm trong dịch vụ đơn vé. Dịch vụ PIN mới đặt, đổi, kiểm tra PIN và trả trạng thái PIN. Dịch vụ nạp ví gọi bước kiểm tra PIN trước khi cộng tiền. Dịch vụ lịch sử chuyến đi đọc kho truy vấn chuyến đi có sẵn. Hai bộ chuyển đổi dữ liệu mới trả kết quả về cho giao diện [1].

**Cơ sở dữ liệu.** PostgreSQL 16. Một tập lệnh mới tạo bảng PIN ví, quan hệ một-một với tài khoản giao thông. Một tập lệnh khác mở rộng cột hướng của bảng thanh toán từ 2 ký tự cố định lên chuỗi tối đa 3 ký tự [1][2].

Hủy vé chạy trong một giao dịch của cơ chế khóa chống gửi trùng. Các bước kiểm tra sở hữu, trạng thái vé, trạng thái phân bổ, ghi sổ cái, ghi thanh toán và đổi trạng thái vé quay lui cùng nhau nếu một bước lỗi [1]. Số lần nhập sai PIN phải được ghi dù giao dịch ngoài quay lui. Bản đầu gọi hàm ghi trong cùng một lớp, nên lời gọi không đi qua lớp bọc của Spring và không mở giao dịch độc lập thật. Bản sửa gọi qua chính lớp bọc đó, và bộ đếm khóa được kiểm lại bằng ca sai 5 lần [1][3].

Phía giao diện, danh sách vé đã mua có nút "Hủy vé" chỉ hiện với vé đã phát hành, kèm hộp xác nhận ghi số tiền hoàn. Khóa chống gửi trùng được giữ riêng cho từng vé. Biểu mẫu nạp tiền làm hai bước: nhập số tiền, rồi nhập PIN 6 số trong hộp thoại, sau đó mới gọi máy chủ. Có màn đặt PIN và màn lịch sử chuyến đi. Nút sao chép mã QR dùng thông báo nội tuyến, vì ứng dụng không dựng thành phần App ở gốc nên hàm thông báo tĩnh của Ant Design không hoạt động, cùng nguyên nhân đã sửa ở màn nạp tiền trước đó [1].

## 3.2. Giao diện và giao tiếp

Ảnh chụp màn hình không đính kèm trong tài liệu nguồn của chức năng. Người đọc xem trực tiếp khi chạy giao diện ở chế độ phát triển [1].

- **Mua vé và vé đã mua.** Vé đã phát hành hiện nút "Hủy vé". Bấm vào, hộp xác nhận ghi số tiền hoàn, xác nhận thì vé chuyển sang đã hủy. Vé đã quẹt hoặc đã hết hạn không có nút này [1].
- **Ví điện tử.** Nếu chưa đặt PIN, màn bắt đặt PIN trước khi nạp. Nếu đã có PIN, hành khách nhập số tiền rồi nhập PIN 6 số trong hộp thoại [1].
- **Lịch sử chuyến đi.** Danh sách thật, phân trang, chuyến mới nhất trước [1].
- **Quản lý kỳ bù trừ.** Người có quyền chạy bù trừ thấy bảng lập lịch phân bổ. Người không có quyền vẫn thấy khung cũ kèm dòng giải thích cần quyền [1].
- **Các nút chuyển tiền, rút tiền, quét mã.** Hiện thành "sắp ra mắt", không gọi lệnh nào [1].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Hủy vé đã phát hành, khóa chống gửi trùng trong tiêu đề | POST /passenger-tickets/{id}/cancel | Chủ vé |
| Xem trạng thái PIN | GET /wallets/{id}/pin | Chủ ví |
| Đặt hoặc đổi PIN | POST /wallets/{id}/pin | Chủ ví |
| Nạp tiền kèm PIN | POST /wallets/{id}/top-up | Chủ ví |
| Xem lịch sử chuyến đi của mình, phân trang, mới nhất trước | GET /rides/mine | Hành khách đã đăng nhập |

Bảng 3.1. Các lệnh gọi giữa giao diện và máy chủ

Đặc tả giao diện lập trình được xuất từ máy chủ đang chạy và kiểm khớp. Thêm bắt buộc có giá trị cho hai trường PIN không làm đổi danh sách trường bắt buộc trong đặc tả, vì hai trường này đã được khai là bắt buộc từ trước [1].

## 3.3. Kiểm thử

Môi trường: Linux, JDK 21, PostgreSQL 16 trong Docker, Node 24. Các ca kịch bản chạy bằng Maven trên PostgreSQL thật, các ca đơn vị chạy riêng, giao diện kiểm bằng kiểm tra kiểu, dựng bản chạy thật và Vitest [3]. Bảng kết quả ghi không kèm ngày cho từng ca. Lần chạy lại sau khi vá lỗi Major diễn ra ngày 06/11/2026 [4].

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Hủy vé đã phát hành, chưa phân bổ, đúng chủ | Hoàn đủ 100% số tiền đã trả | Quyết định hủy vé hoàn 100% [1] | Đúng như mong đợi | Đạt |
| Hủy vé đã quẹt | 409, vé không đổi | Chỉ vé đã phát hành được hủy [1] | Đúng như mong đợi | Đạt |
| Hủy vé đã vào vòng phân bổ chốt | 409 | Không hủy vé đã phân bổ [1] | Đúng như mong đợi | Đạt |
| Hủy vé của tài khoản khác | 404, không lộ vé người khác | Chỉ chủ tài khoản tự hủy [1] | Đúng như mong đợi | Đạt |
| Gọi lại lệnh hủy với đúng khóa cũ | Không thêm dòng hoàn tiền | Chống hủy đôi bằng khóa chống gửi trùng [1] | Đúng như mong đợi | Đạt |
| Gọi lại lệnh hủy với khóa khác khi vé đã hủy | 409 | Chống hủy đôi [1] | Đúng như mong đợi | Đạt |
| Đặt PIN lần đầu | Không cần PIN hiện tại | Quy tắc PIN [1] | Đúng như mong đợi | Đạt |
| Đổi PIN khi PIN hiện tại sai | 400 | Quy tắc PIN [1] | Đúng như mong đợi | Đạt |
| Nạp tiền khi chưa đặt PIN | 409 | PIN bắt buộc mỗi lần nạp [1] | Đúng như mong đợi | Đạt |
| Nạp tiền với PIN sai | 400, số lần sai tăng 1 | Quy tắc PIN [1] | Đúng như mong đợi | Đạt |
| Sai PIN 5 lần liên tiếp, lần 6 nhập đúng | Ví vẫn bị khóa | Khóa 15 phút sau 5 lần sai [1] | Đúng như mong đợi, kể cả sau khi sửa lỗi giao dịch độc lập | Đạt |
| Nạp 50.000đ với PIN đúng | Thành công, số lần sai về 0 | Quy tắc PIN [1] | Đúng như mong đợi | Đạt |
| Nạp 9.000đ (dưới mức tối thiểu) | 400 | Số tiền từ 10.000đ [1] | Đúng như mong đợi | Đạt |
| Nạp 10.500đ (không là bội số của 1.000đ) | 400 | Bội số 1.000đ [1] | Đúng như mong đợi | Đạt |
| Nạp 20.000.001đ (vượt mức tối đa) | 400 | Tối đa 20.000.000đ [1] | Đúng như mong đợi | Đạt |
| Nạp tiền thiếu trường PIN | 400, không phải 500 | Sửa lỗi Major vòng 1 [4] | Đúng như mong đợi | Đạt |
| Đặt PIN thiếu trường PIN mới | 400, không phải 500 | Sửa lỗi Major vòng 1 [4] | Đúng như mong đợi | Đạt |
| Xem lịch sử khi có chuyến đã hoàn tất | Danh sách chuyến của mình, mới nhất trước | Yêu cầu lịch sử chuyến đi [1] | Đúng như mong đợi | Đạt |
| Xem lịch sử khi chưa có chuyến | Danh sách rỗng | Yêu cầu lịch sử chuyến đi [1] | Đúng như mong đợi | Đạt |
| Kiểm đơn vị: bộ chuyển trạng thái PIN | Đúng trạng thái đã đặt, không lộ mã băm | Quy tắc PIN [1] | Đúng như mong đợi | Đạt |
| Kiểm đơn vị: bộ chuyển chuyến đi | Sao đủ trường, không tính lại cước, mã phương thức 2 là tàu điện | Yêu cầu lịch sử chuyến đi [1] | Đúng như mong đợi | Đạt |

Bảng 3.2. Kết quả kiểm thử kịch bản và kiểm thử đơn vị

Tổng cộng 21 hàng kịch bản và đơn vị: 21 đạt, 0 không đạt, 0 chưa chạy [3]. Trước rà soát, 39 ca kịch bản và 4 ca đơn vị chạy chung một lượt đạt. Sau khi vá lỗi Major và thêm hai ca thiếu PIN, bốn lớp kiểm thử kịch bản chạy lại được 41 trên 41 đạt [3][4].

Bảy ca màn hình do người phụ trách tự xem khi chạy giao diện và xác nhận: màn ví buộc đặt PIN trước khi nạp; hộp thoại PIN hiện trước khi gửi lệnh nạp; vé đã phát hành có nút hủy kèm số tiền hoàn; vé đã quẹt hoặc hết hạn không có nút; lịch sử chuyến đi hiện danh sách thật; trang bù trừ hiện bảng lập lịch với người có quyền; người không có quyền thấy khung cũ kèm giải thích [3].

Kiểm giao diện: kiểm tra kiểu và dựng bản chạy thật (21 trang) sạch. Vitest được 234 trên 237 ca. Ba ca lỗi nằm ở phần chân trang, đã có từ trước chức năng này và không bị chức năng này chạm tới [3].

Lỗi có sẵn: chạy diện rộng các nhóm đăng nhập, mạng lưới và cước phát hiện hai lỗi môi trường, gồm khóa ngoại khi dọn bảng hành khách và số dòng dữ liệu mẫu kỳ vọng cố định. Hai lỗi giống hệt trên bản mã sạch khi tạm cất mọi thay đổi của chức năng, nên không do chức năng này [3].

## 3.4. Kết quả đối chiếu với đặc tả

Vòng rà soát thứ nhất ngày 06/11/2026 kết luận chưa khớp vì một lỗi Major, thiếu bắt buộc có giá trị ở trường PIN, làm hai lệnh tiền trả 500 thay vì 400. Một lỗi Minor ghi sai dữ liệu đầu vào trong bảng kiểm thử. Cả hai đã được sửa trong ngày [4]. Vòng rà soát thứ hai đạt 2 trên 3 tiêu chí. Tiêu chí chưa đạt là tài liệu: đặc tả Bán vé vẫn ghi quyết định cũ về hoàn tiền cần hai người duyệt [5]. Đặc tả Bán vé hiện đã mang ghi chú đổi quyết định ngày 05/11/2026 [6].

Đối chiếu từng yêu cầu của bảng 2.1:

1. Hủy vé, hoàn 100%, chỉ vé đã phát hành chưa phân bổ, chỉ chủ tự hủy: đạt theo sáu ca hủy vé [1][3].
2. Mã PIN ví, 6 số, khóa sau 5 lần sai, số tiền nạp từ 10.000đ đến 20.000.000đ và là bội số 1.000đ: đạt theo các ca PIN và các ca giới hạn số tiền [1][3].
3. Lịch sử chuyến đi thật: đạt theo hai ca kịch bản và một ca đơn vị [3].
4. Bảng lập lịch phân bổ không có bộ hẹn giờ thật: đạt theo hai ca màn hình [1][3].
5. Sáu màn hình theo mẫu thiết kế, thay minh họa chi tiết bằng hình học đơn giản cùng tông màu: đạt theo các ca màn hình [1][3].

## 3.5. Giới hạn

- Ảnh chụp màn hình chưa đính kèm [1].
- Bộ hẹn giờ tự động chạy phân bổ chưa xây dựng, mới có giao diện gọi tay [1][7].
- Nút chuyển tiền, rút tiền, quét mã mới là "sắp ra mắt" [1].
- Việc hủy vé không kiểm tra trạng thái tài khoản giao thông trước khi hoàn tiền. Vòng rà soát thứ hai nhắc điểm này nhưng không bắt buộc sửa trước khi duyệt bước 4 [5].
- Giới hạn số tiền nạp 10.000đ đến 20.000.000đ chưa có nguồn khóa [1].
- Ba ca Vitest lỗi ở chân trang chưa được sửa [3].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Hủy vé và hoàn tiền | TicketOrderServiceImpl, hàm cancelTicket và doCancelTicket | server, gói service/impl |
| Lệnh hủy vé | PassengerTicketController | server, gói controller |
| Loại lệnh hoàn tiền của cơ chế chống gửi trùng | REFUND (trong IdempotencyScope) | server, gói enums |
| Dịch vụ PIN ví | WalletPinServiceImpl | server, gói service/impl |
| Kiểm tra PIN khi nạp tiền | WalletServiceImpl, hàm doTopUp | server, gói service/impl |
| Dữ liệu yêu cầu nạp tiền và đặt PIN | TopUpRequest, SetWalletPinRequest | server, gói dto/request |
| Bộ chuyển trạng thái PIN | WalletPinMapper (MapStruct) | server, gói mapper |
| Lịch sử chuyến đi | RideController, RideHistoryServiceImpl, RideHistoryMapper | server |
| Bảng PIN ví | tblWalletPin, V27__wallet_pin.sql | server/src/main/resources/db/migration |
| Mở rộng cột hướng thanh toán | V28__payment_direction_width.sql | server/src/main/resources/db/migration |
| Mã lỗi hủy vé | TICKET_NOT_CANCELLABLE (409), TICKET_ALLOCATION_LOCKED (409), PASSENGER_TICKET_NOT_FOUND (404) | server, ErrorCode |
| Mã lỗi PIN | WALLET_PIN_NOT_SET (409), WALLET_PIN_INCORRECT (400), WALLET_PIN_LOCKED (409), CURRENT_PIN_INCORRECT (400), PIN_FORMAT_INVALID (400) | server, ErrorCode |
| Bảng lập lịch phân bổ | SettlementJobsPanel | frontend/src/features |
| Danh sách vé có nút hủy | MyTicketsList | frontend/src/features/tickets |
| Biểu mẫu đặt PIN, biểu mẫu nạp | WalletPinSetupForm, WalletTopUpForm | frontend/src/features/wallet |
| Danh sách chuyến đi | RideHistoryList | frontend/src/features |
| Dải tiêu đề, thanh bước | HeroBanner, StepperNav | frontend/src/components/layout |
| Bộ kiểm thử kịch bản | TicketCancelScenarioTest, WalletPinScenarioTest, RideHistoryScenarioTest, WalletTopUpScenarioTest | server/src/test |

Bảng 3.3. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai ba lớp, các màn hình và năm lệnh gọi, 21 hàng kiểm thử đạt, 7 ca màn hình, kết quả hai vòng rà soát, sáu giới hạn và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, phần 1 đến 4 và kế hoạch triển khai tương ứng, cập nhật tháng 11/2026. (.vibe/UNI-75/SPECS.md, .vibe/UNI-75/PLAN.md)

[2] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 7 (nhật ký thay đổi thiết kế, dòng mở rộng cột hướng thanh toán, 05/11/2026). (docs/database/06-ticket-sales.md)

[3] Bảng ca kiểm thử và kết quả đã ghi của chức năng. (.vibe/UNI-75/TEST.md)

[4] Biên bản rà soát vòng 1 của chức năng, ngày 06/11/2026. (.vibe/UNI-75/REVIEW.md)

[5] Biên bản rà soát vòng 2 của chức năng, điểm 2 trên 3. (.vibe/UNI-75/REVIEW-2.md)

[6] Đặc tả yêu cầu phần Bán vé, mục 5.2, ghi chú đổi quyết định ngày 05/11/2026. (docs/specs/tuan-anh/srs-06-ban-ve.md)

[7] Quy ước dự án, mục "Out of this delivery". (CLAUDE.md)
