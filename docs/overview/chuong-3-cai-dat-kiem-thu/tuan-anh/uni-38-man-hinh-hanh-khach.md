Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-38
Nguồn tham chiếu: Bảng hành vi và câu hỏi nghiệp vụ, kế hoạch triển khai, báo cáo kiểm thử và hai báo cáo đánh giá của chức năng (`.vibe/UNI-38/`), tài liệu API nhóm Thu

# Chương 3 — Cài đặt và thử nghiệm ba màn hình hành khách

Phần này mô tả cách cài đặt ba màn hình và hai lệnh đọc mới, các lệnh gọi giữa màn hình và máy chủ, kết quả 17 ca kiểm thử và các giới hạn còn lại.

## 3.1. Cách triển khai

Giao diện: Next.js App Router, nhóm trang dành cho hành khách đã đăng nhập. Cả ba màn hình là thành phần phía khách vì đều có tương tác: chọn gói, bấm tạo thẻ, tự lấy lại mã QR mỗi 30 giây. Giao diện dùng Ant Design và Tailwind CSS, mặc định tiếng Việt [1]. Thêm một thư viện vẽ mã QR từ chuỗi máy chủ đã ký, do người phụ trách chọn ngày 02/11/2026 [2].

Máy chủ: một dịch vụ mới đọc, nếu chưa có thì tạo tài khoản đi lại của hành khách, và một hàm đọc gợi ý mới thêm vào dịch vụ gợi ý có sẵn. Mỗi hàm có bộ điều khiển và bộ chuyển đổi kết quả riêng [1].

Cơ sở dữ liệu: PostgreSQL 16, không có bản di chuyển mới; dùng lại bảng tài khoản đi lại và bảng gợi ý [1]. Nhánh tạo tài khoản chạy trong một giao dịch, ghi ngay để bắt đúng lúc lỗi trùng khi hai lời gọi đồng thời, rồi đọc lại dòng đã thắng [3].

Kết nối: lớp gọi API của giao diện có thêm tùy chọn gửi header, vì trước đó chưa có chỗ gửi khóa chống gửi trùng. Dịch vụ gọi API của giao diện nhận khóa từ màn hình, không tự sinh; màn hình sinh khóa ổn định theo gói đang chọn khi tạo đơn và theo đơn khi trả tiền [1][3].

## 3.2. Giao diện và giao tiếp

Có ba màn hình. Màn hình gợi ý là một đường dẫn mới, được thêm vào thanh điều hướng dưới của hành khách và làm thanh này có 6 mục thay vì 5 [3][4].

Màn hình mua vé: hành khách chọn một trong ba gói, bấm xem giá, thấy giá do máy chủ trả, bấm thanh toán bằng ví, rồi thấy mã vé và số tiền đã trả. Khi số dư không đủ, màn hình hiện lỗi và liên kết sang trang ví [2][3].

Màn hình thẻ: nếu chưa có thẻ, hành khách thấy nút tạo thẻ ảo; nếu có thẻ ảo đang hoạt động, hành khách thấy mã QR tự đổi mỗi 30 giây [2][3].

Màn hình gợi ý: hành khách thấy số tiền tiết kiệm và tên gói của gợi ý đang hiệu lực, hoặc dòng "Chưa có gợi ý" khi không có. Màn hình không có nút nhận hoặc bỏ [2].

Màn hình chưa có ảnh chụp vì người phụ trách chưa cung cấp.

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy hoặc tạo tài khoản đi lại của người đăng nhập | GET /api/v1/transit-accounts/mine | Hành khách đã đăng nhập |
| Lấy gợi ý đang hiệu lực của người đăng nhập | GET /api/v1/ticket-recommendations/mine | Hành khách đã đăng nhập |
| Tạo đơn vé một dòng, chốt giá | POST /ticket-orders | Hành khách có quyền mua vé |
| Thanh toán đơn bằng ví | POST /ticket-orders/{id}/payments | Hành khách có quyền mua vé |
| Tạo thẻ ảo | POST /fare-media/app-qr | Hành khách đã đăng nhập |
| Lấy danh sách thẻ của hành khách | GET /fare-media/mine | Hành khách đã đăng nhập |
| Lấy mã QR hiện tại của thẻ | GET /fare-media/{id}/qr | Hành khách đã đăng nhập |

Hai dòng đầu là lệnh mới của chức năng; năm dòng sau đã có từ các chức năng trước. Tài liệu API nằm trong nhóm Thu và đã được xuất lại [3][4].

## 3.3. Kiểm thử

Phần máy chủ chạy bằng Maven trên PostgreSQL 16 trong Docker; phần giao diện chạy bằng Vitest và React Testing Library; môi trường Linux, JDK 21, Node 24. Kiểm thử giao diện dùng phản hồi giả của máy chủ. Báo cáo kiểm thử không ghi ngày chạy [4].

Bảng 3.1. Kết quả các ca kiểm thử

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Hành khách chưa có tài khoản đi lại gọi lệnh lấy tài khoản | Tạo đúng một tài khoản mới kiểu ví nạp tiền, đang hoạt động; trả đúng mã | Quy tắc tạo nếu chưa có [3] | Đạt | Đạt |
| Gọi lại lệnh trên | Trả cùng mã; vẫn đúng một dòng | Quy tắc một tài khoản mở mỗi hành khách [5] | Đạt | Đạt |
| Hành khách đã có tài khoản | Trả đúng tài khoản có sẵn, không tạo mới | Quy tắc tạo nếu chưa có [3] | Đạt | Đạt |
| Tài khoản có gợi ý còn hạn | Trả gói vé tháng, tiết kiệm 439.000 đồng, đúng hạn và thời điểm sinh của dòng đã ghi | Quy tắc hiển thị gợi ý [3] | Đạt | Đạt |
| Tài khoản không có gợi ý | Không trả gợi ý | Quy tắc hiển thị gợi ý [3] | Đạt | Đạt |
| Tài khoản có gợi ý đã quá hạn | Không trả gợi ý | Quy tắc hiển thị gợi ý [3] | Đạt | Đạt |
| Hành khách mới gọi lệnh gợi ý trước khi có tài khoản | Tự mở tài khoản không bị từ chối vì giao dịch chỉ đọc; không trả gợi ý | Phát hiện của vòng đánh giá một [6] | Đạt | Đạt |
| Chọn vé tháng liên thông, bấm xem giá | Gọi lệnh tạo đơn với một dòng mã sản phẩm vé tháng, số lượng 1 và mã tài khoản đúng | Quy tắc một gói mỗi lần [3] | Đạt | Đạt |
| Sau bước xem giá | Hiện 500.000 đồng lấy từ phản hồi, không tự tính | Quy tắc không tính giá ở giao diện [7] | Đạt | Đạt |
| Bấm thanh toán bằng ví, phản hồi thành công | Hiện mã vé và số tiền đã trả từ phản hồi | Quy tắc hiển thị số máy chủ trả [7] | Đạt | Đạt |
| Bấm thanh toán bằng ví, số dư không đủ | Hiện thông báo lỗi và liên kết sang trang ví | Phạm vi nạp ví nằm ngoài chức năng [3] | Đạt | Đạt |
| Bấm xem giá, lỗi mạng, bấm lại | Hai lần gọi tạo đơn có cùng khóa chống gửi trùng | Quyết định của người phụ trách ngày 03/11/2026 [3] | Đạt | Đạt |
| Chưa có thẻ, mở màn hình thẻ | Hiện nút tạo thẻ ảo; bấm thì gọi lệnh tạo thẻ với mã tài khoản đúng | Quy tắc tạo thẻ khi chưa có [3] | Đạt | Đạt |
| Có thẻ ảo đang hoạt động | Vẽ mã QR từ đúng chuỗi máy chủ trả | Quy tắc mã QR [8] | Đạt | Đạt |
| Chờ 30 giây | Gọi lại lệnh lấy mã QR lần thứ hai | Quy tắc mã QR đổi mỗi 30 giây [8] | Đạt | Đạt |
| Có gợi ý, mở màn hình gợi ý | Hiện 439.000 đồng và tên gói vé tháng liên thông từ phản hồi | Quy tắc không tính giá ở giao diện [7] | Đạt | Đạt |
| Không có gợi ý | Hiện trạng thái trống, không lỗi | Quy tắc hiển thị gợi ý [3] | Đạt | Đạt |

Tổng hợp: 17 ca đạt, 0 không đạt, 0 chưa chạy (7 ca phía máy chủ, 10 ca phía giao diện). Chạy riêng: dịch vụ tài khoản đi lại 3 trên 3, dịch vụ gợi ý 12 trên 12. Cả bộ máy chủ 594 trên 594, 0 lỗi (587 trước chức năng này và 7 ca mới). Cả bộ giao diện 218 trên 218 (208 trước và 10 ca mới). Một test có từ trước về số mục điều hướng được cập nhật từ 5 lên 6 vì có mục mới. Bản dựng của giao diện thành công và có đúng đường dẫn màn hình gợi ý [4].

Sửa đổi sau vòng đánh giá thứ nhất. Báo cáo đánh giá ban đầu kết luận chưa khớp: hai lỗi lớn (tạo tài khoản dùng lệnh lưu thông thường nên lỗi trùng khi gọi đồng thời có thể không bị bắt đúng lúc; hàm đọc gợi ý đặt chế độ chỉ đọc nhưng có thể lồng nhánh ghi, và PostgreSQL từ chối ghi trong giao dịch chỉ đọc), một lỗi nhỏ (chép sai chuỗi lỗi trong tài liệu) và một câu hỏi nghiệp vụ về việc giữ cùng khóa chống gửi trùng khi thử lại. Người phụ trách chọn theo đề xuất ngày 03/11/2026. Cả bốn đã sửa, và ca kiểm thử hành khách mới gọi lệnh gợi ý được thêm vào [6]. Vòng đánh giá thứ hai cho 3 trên 3 tiêu chí; hai ghi chú nhỏ đã sửa: thêm ca kiểm thử xác nhận hai lần thử dùng cùng khóa, và sửa một chữ trong tài liệu [9].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (chọn gói, xem giá, trả bằng ví, thấy mã vé): đạt, các ca xem giá, thanh toán thành công và thiếu số dư. Mục tiêu 2 (tạo thẻ, mã QR tự đổi mỗi 30 giây): đạt, ba ca màn hình thẻ. Mục tiêu 3 (xem gợi ý hoặc trạng thái trống): đạt, hai ca màn hình gợi ý. Mục tiêu 4 (không tự tính giá): đạt, ca giá 500.000 đồng và ca gợi ý 439.000 đồng hiện đúng số từ phản hồi. Mục tiêu 5 (thử lại không tạo đơn hoặc lần trả tiền thứ hai): đạt về phía giao diện, ca hai lần gọi cùng khóa [4]. Kết luận đối chiếu: khớp đặc tả sau khi sửa theo hai vòng đánh giá [3][6][9].

## 3.5. Giới hạn

Màn hình mua vé không nạp ví; số dư không đủ dẫn sang trang ví [3]. Màn hình gợi ý chỉ đọc, chưa có nhận hoặc bỏ gợi ý [3]. Chưa có khóa thẻ, vé vật lý NFC, đăng ký lần đầu và đổi loại thẻ [3]. Kiểm thử giao diện dùng phản hồi giả của máy chủ; chức năng chưa có kiểm thử đầu cuối trên trình duyệt [4]. Một hành khách chỉ mua một gói mỗi lần [3].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Dịch vụ lấy hoặc tạo tài khoản đi lại | PassengerAccountService, PassengerAccountServiceImpl.findMine | server/src/main/java/vn/unipass/service, server/src/main/java/vn/unipass/service/impl |
| Hàm đọc gợi ý của người đăng nhập | TicketRecommendationService.findActiveForMyAccount | server/src/main/java/vn/unipass/service |
| Bộ điều khiển hai lệnh mới | TransitAccountController, TicketRecommendationController | server/src/main/java/vn/unipass/controller |
| Kết quả trả về và bộ chuyển đổi | TransitAccountResponse, TicketRecommendationResponse, TransitAccountMapper, TicketRecommendationMapper | server/src/main/java/vn/unipass/dto, server/src/main/java/vn/unipass/mapper |
| Chỉ mục duy nhất của tài khoản đang mở | UX_tblTransitAccount_Open | server/src/main/resources/db/migration |
| Bảng tài khoản đi lại, bảng gợi ý | tblTransitAccount, tblTicketRecommendation | server/src/main/resources/db/migration |
| Dịch vụ gọi API của giao diện | transitAccountService, fareMediumService, ticketOrderService, ticketRecommendationService | frontend/src/services |
| Màn hình mua vé | BuyTicketFlow, ProductPicker, OrderSummary | frontend/src/features/tickets/components |
| Màn hình thẻ và mã QR | MyCardView, QrDisplay, ActivateCardButton | frontend/src/features |
| Màn hình gợi ý | RecommendationCard | frontend/src/features |
| Thư viện vẽ mã QR | qrcode.react (phiên bản 4.2.0) | frontend/package.json |
| Khóa chống gửi trùng gửi qua header | Idempotency-Key | Lớp gọi API của giao diện |
| Kiểm thử | TransitAccountScenarioTest, TicketRecommendationScenarioTest, BuyTicketFlow.test.tsx | server/src/test, frontend/src |

**Kết đoạn.** Phần này nêu cách cài đặt, các lệnh gọi, 17 ca kiểm thử đều đạt, đối chiếu năm mục tiêu, các giới hạn và bảng tham chiếu mã nguồn của ba màn hình hành khách.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng ba màn hình hành khách. (.vibe/UNI-38/PLAN.md)
[2] Tài liệu API nhóm Thu, các lệnh về thẻ, đơn vé, thanh toán và mã QR (sinh từ máy chủ đang chạy). (docs/api/thu.md)
[3] Bảng hành vi và câu hỏi nghiệp vụ của chức năng, các câu trả lời ngày 02/11/2026 và 03/11/2026. (.vibe/UNI-38/SPECS.md)
[4] Báo cáo chạy kiểm thử của chức năng, bảng ca kiểm thử và kết quả chạy cả bộ. (.vibe/UNI-38/TEST.md)
[5] Thiết kế cơ sở dữ liệu nhóm 05, Tài khoản giao thông và sổ cái, mục 4.1. (docs/database/05-account-wallet.md)
[6] Báo cáo đánh giá vòng một của chức năng. (.vibe/UNI-38/REVIEW.md)
[7] Tài liệu công nghệ và demo, mục 2: màn hình hiện đúng số máy chủ trả. (docs/specs/architecture/02-cong-nghe-va-demo.md)
[8] Đặc tả yêu cầu phần Ví và thẻ, yêu cầu UP-WAL-02 và phần mã QR đổi mỗi 30 giây. (docs/specs/tuan-anh/srs-05-vi.md)
[9] Báo cáo đánh giá vòng hai của chức năng. (.vibe/UNI-38/REVIEW-2.md)
