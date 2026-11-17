Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-72
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; bảng kết quả kiểm thử của chức năng; biên bản rà soát vòng 1 (xem danh sách cuối file)

# Chương 3 — Cài đặt và thử nghiệm: sửa lỗi nạp ví, sao kê ví, lịch sử mua vé và dữ liệu demo

Chương này mô tả cách triển khai ở giao diện, máy chủ và cơ sở dữ liệu, các màn hình, kết quả kiểm thử đã ghi nhận và bảng đối chiếu tên khái niệm với tên trong mã nguồn.

## 3.1. Cách triển khai

**Giao diện.** Giao diện web dùng Next.js, Ant Design và Tailwind CSS. Hai thành phần dùng chung mới là dải tiêu đề của trang và khung biểu mẫu, dùng cho năm màn hình hành khách: mua vé, thẻ giao thông, gợi ý vé, ví điện tử, hồ sơ cá nhân [1]. Màn nạp tiền giữ khóa chống gửi trùng trong bộ nhớ của trang và dùng lại đúng khóa đó khi hành khách bấm lại với cùng số tiền. Khóa mới chỉ được sinh khi số tiền đổi hoặc sau một lần nạp thành công. Cách này sửa phát hiện mức Major của vòng rà soát thứ nhất [2].

**Máy chủ.** Máy chủ viết bằng Spring Boot 3.4 và Java 21. Lệnh nạp tiền được bọc trong cơ chế khóa chống gửi trùng đã có và chạy trong một giao dịch duy nhất [1]. Hai chức năng đọc mới là sao kê ví và danh sách vé của chính hành khách. Chương trình nạp dữ liệu demo gọi các lệnh nghiệp vụ thật thay vì ghi tay số tiền [1].

**Cơ sở dữ liệu.** PostgreSQL 16. Chức năng không thêm tập lệnh tạo bảng mới và dùng lại các bảng đã có của sổ cái, thanh toán, đơn vé, vé đã phát hành và khóa chống gửi trùng [1]. Sao kê dùng chỉ mục sẵn có theo tài khoản và thời điểm ghi giảm dần. Điều kiện lọc ngày chỉ được thêm vào câu truy vấn khi người dùng chọn ngày, để tránh lỗi kiểu dữ liệu của tham số rỗng trong PostgreSQL [1].

## 3.2. Giao diện và giao tiếp

Các màn hình dưới đây nằm trong ứng dụng web hành khách. Ảnh chụp màn hình không có trong tài liệu nguồn của chức năng. Người đọc có thể xem trực tiếp khi chạy giao diện ở chế độ phát triển [1].

- **Ví điện tử.** Hành khách mở mục ví và thấy số dư, biểu mẫu nạp tiền và danh sách giao dịch có phân trang. Có thể lọc theo khoảng ngày. Bấm vào một dòng sẽ mở ngăn chi tiết gồm mã giao dịch, loại, chiều, số tiền, số dư sau, thời điểm và ngày nghiệp vụ [1].
- **Mua vé.** Màn có thêm tab xem lại vé đã mua. Phần tóm tắt đơn hiện tên sản phẩm bằng tiếng Việt, không hiện mã thô [1].
- **Thẻ giao thông.** Tài khoản giao thông được lấy qua lệnh gọi riêng. Trước đó, màn suy ra tài khoản từ danh sách thẻ, nên người chưa từng có thẻ không thấy nút kích hoạt thẻ ảo [1].
- **Hồ sơ cá nhân.** Nhóm vai trò và quyền hạn hiện bằng tiếng Việt dễ hiểu thay vì mã kỹ thuật [1].
- **Gợi ý vé.** Làm lại theo kiểu thiết kế chung [1].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Nạp tiền vào ví, khóa chống gửi trùng nằm trong tiêu đề, 1 đến 70 ký tự | POST /wallets/{id}/top-up | Chủ tài khoản |
| Xem sao kê ví, phân trang, lọc theo ngày | GET /wallets/{id}/ledger | Chủ tài khoản, người khác nhận 403 |
| Xem danh sách vé của mình | GET /passenger-tickets/mine | Hành khách đã đăng nhập |

Bảng 3.1. Các lệnh gọi giữa giao diện và máy chủ

Tài liệu đặc tả giao diện lập trình của máy chủ được xuất từ máy chủ đang chạy và đã được kiểm khớp [1].

## 3.3. Kiểm thử

Các ca kịch bản chạy bằng Maven trên Linux, JDK 21, PostgreSQL 16 trong Docker và Node 24, ngày 05/11/2026 [3]. Bộ kiểm thử chương trình nạp vé demo dùng cơ sở dữ liệu riêng, vì đây là bộ duy nhất ghi tiền thật vào tài khoản demo cố định. Nếu dùng chung cơ sở dữ liệu, số dư 100.000đ mà bộ kiểm thử ví demo đang kiểm sẽ lệch [1].

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Nạp 10.000đ, gửi hai lần cùng khóa | Lần hai trả lại kết quả lần một, một dòng sổ cái, số dư tăng một lần | Yêu cầu sửa lỗi nạp ví [1] | Đúng như mong đợi | Đạt |
| Gửi lại cùng khóa với số tiền 20.000đ | Mã 409, không thêm dòng sổ cái, số dư giữ nguyên | Yêu cầu sửa lỗi nạp ví [1] | Đúng như mong đợi | Đạt |
| Khóa rỗng, thiếu hoặc 71 ký tự; khóa đúng 70 ký tự | 400 cho ba trường hợp đầu, thành công với 70 ký tự | Giới hạn độ dài khóa của cơ chế chống gửi trùng [3] | Đúng như mong đợi | Đạt |
| Sau khi nạp dữ liệu demo, xem vé của tài khoản demo thứ hai | Tổng 20 vé: 14 nhiều ngày, 4 nhiều tuần, 2 nhiều tháng | Cấu hình demo đã duyệt [1] | Đúng như mong đợi | Đạt |
| Ba lần nạp rồi xem sao kê trang đầu | Tổng 3 dòng, mới nhất trước | Yêu cầu sao kê [1] | Đúng như mong đợi | Đạt |
| Lọc sao kê quanh một trong ba lần nạp | Chỉ trả đúng dòng trong khoảng | Yêu cầu sao kê [1] | Đúng như mong đợi | Đạt |
| Chạy chương trình nạp dữ liệu demo hai lần liên tiếp | Lần hai không tạo thêm dòng, vẫn 20 vé, số dư 600.000đ | Cấu hình demo đã duyệt [1] | Đúng như mong đợi | Đạt |
| Số dư sau khi nạp dữ liệu | 100.000 + 3.000.000 − 2.500.000 = 600.000đ | Cấu hình demo đã duyệt [1] | Đúng như mong đợi | Đạt |
| Chạy lại chương trình nạp, đếm dòng của tuyến, điểm dừng, ưu đãi, kỳ bù trừ | Số dòng không đổi | Phạm vi chỉ gồm module Thu [1] | Đúng như mong đợi | Đạt |
| Người không phải chủ đọc sao kê của tài khoản khác | 403 | Quy tắc chỉ chủ tài khoản được đọc [1] | Đúng như mong đợi | Đạt |
| Ví chưa có giao dịch xem sao kê | Trang rỗng, không lỗi | Yêu cầu sao kê [1] | Đúng như mong đợi | Đạt |
| Kiểm đơn vị: bộ chuyển dòng sổ cái sang dữ liệu trả về | Đủ 7 trường thống kê, không lộ khóa nguồn kỹ thuật | Yêu cầu sao kê [1] | Đúng như mong đợi | Đạt |

Bảng 3.2. Kết quả kiểm thử kịch bản và kiểm thử đơn vị

Tổng cộng 12 ca: 12 đạt, 0 không đạt, 0 chưa chạy [3]. Dấu vân tay của lệnh nạp phân biệt theo số tiền, được kiểm trong ca gửi lại với số tiền khác, không tách ca đơn vị riêng [3].

Bốn ca màn hình do người phụ trách tự xem khi chạy giao diện và xác nhận ngày 05/11/2026: tên sản phẩm đã dịch ở phần tóm tắt đơn; ví hiện số dư, nạp tiền, sao kê có lọc ngày và chi tiết; tab vé đã mua; năm màn dùng đúng màu và khoảng cách đã khóa (công cụ kiểm màu báo đạt trên 102 tệp) [3].

Các kiểm tra chung đã chạy [3]:

- Kiểm tra mã nguồn giao diện sạch cho mọi tệp của chức năng.
- Kiểm thử giao diện: 226 ca đạt khi duyệt bước kiểm thử. Sau khi sửa phát hiện Major, thêm 3 ca cho màn nạp tiền và chạy lại, được 229 ca đạt trên 229.
- Dựng bản chạy thật thành công, đủ 21 trang tĩnh.
- Kiểm tra bản dịch: 467 khóa cho mỗi trong hai ngôn ngữ.

Một lỗi có sẵn từ trước, không do chức năng này: một số bộ kiểm thử kịch bản của module khác báo trùng hai thành phần cùng loại khi khởi động. Nhóm dựng một bản sao mã nguồn ở lần ghi trước khi nhánh này thay đổi và chạy lại các bộ đó, lỗi giống hệt. Vì vậy lỗi này nằm ở phần có sẵn của module khác [3].

## 3.4. Kết quả đối chiếu với đặc tả

Chức năng có năm yêu cầu ở bảng 2.1. Kết quả:

1. Nạp tiền không bị cộng đôi khi gửi lại cùng khóa: đạt ở cả máy chủ và trình duyệt, theo các ca nạp tiền trong bảng 3.2 và ca màn nạp tiền sửa sau vòng rà soát thứ nhất [2][3].
2. Sao kê có phân trang, lọc ngày và chỉ chủ tài khoản đọc được: đạt theo bốn ca sao kê [3].
3. Hành khách xem lại vé đã mua: đạt, đủ 20 vé của tài khoản demo [3].
4. Dữ liệu demo đi qua luồng nghiệp vụ thật và chạy lại không tạo thêm dòng: đạt [3].
5. Năm màn hình dùng chung một kiểu thiết kế: đạt theo bốn ca màn hình do người phụ trách xác nhận [3].

Kết luận đối chiếu của bản rà soát: khớp đặc tả, không còn lỗi mức Major hay Blocker mở sau khi sửa hai phát hiện của vòng 1 [2][3].

## 3.5. Giới hạn

- Ảnh chụp màn hình chưa đính kèm [1].
- Dữ liệu demo của module Đo và module Chia & Duyệt chưa có, thuộc việc riêng với người phụ trách từng module [1].
- Nạp tiền vẫn mô phỏng thành công ngay, không có cổng thanh toán thật [1].
- Dấu vân tay của lệnh nạp chưa qua vòng duyệt nghiệp vụ riêng [1].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Loại lệnh nạp ví của cơ chế chống gửi trùng | WALLET_TOPUP (trong IdempotencyScope) | server, gói enums |
| Dịch vụ ví: nạp tiền, sao kê | WalletServiceImpl, hàm topUp và getLedger | server, gói service/impl |
| Dịch vụ đơn vé: danh sách vé của mình | TicketOrderServiceImpl, hàm listMyTickets | server, gói service/impl |
| Bộ chuyển dòng sổ cái sang dữ liệu trả về | LedgerEntryMapper (MapStruct), LedgerEntryResponse | server, gói mapper và dto |
| Truy vấn sao kê bằng JDBC | LedgerEntryJdbcRepository | server, gói repository |
| Chương trình nạp dữ liệu demo vé và ví | TicketDemoSeeder, WalletDemoSeeder | server, gói database |
| Cờ bật dữ liệu demo vé | SEED_TICKET_DEMO | biến môi trường |
| Dải tiêu đề và khung biểu mẫu dùng chung | PageHero, FormPanel | frontend/src/components/layout |
| Biểu mẫu nạp tiền | WalletTopUpForm | frontend/src/features/wallet/components |
| Danh sách sao kê, danh sách vé đã mua | WalletLedgerList, MyTicketsList | frontend/src/features |
| Nhãn vai trò và quyền bằng tiếng Việt | accessLabel | frontend/src/features/profile/lib |
| Bộ kiểm thử kịch bản nạp, sao kê, nạp vé demo | WalletTopUpScenarioTest, WalletLedgerScenarioTest, TicketDemoSeedScenarioTest | server/src/test |

Bảng 3.3. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai ba lớp, năm màn hình và ba lệnh gọi, 12 ca kiểm thử đạt cùng các kiểm tra chung, kết quả đối chiếu năm yêu cầu, bốn giới hạn và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, phần 1, 2, 3 và 4, kèm kế hoạch triển khai tương ứng, duyệt ngày 04/11/2026. (.vibe/UNI-72/SPECS.md, .vibe/UNI-72/PLAN.md)

[2] Biên bản rà soát vòng 1 của chức năng, mục "Đã sửa" (phát hiện về khóa chống gửi trùng ở trình duyệt). (.vibe/UNI-72/REVIEW.md)

[3] Bảng ca kiểm thử và kết quả đã ghi của chức năng, lần chạy ngày 05/11/2026. (.vibe/UNI-72/TEST.md)
