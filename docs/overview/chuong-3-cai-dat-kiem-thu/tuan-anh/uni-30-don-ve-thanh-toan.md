Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-30
Nguồn tham chiếu: Đặc tả Bán vé, kế hoạch triển khai, bảng câu hỏi nghiệp vụ và báo cáo kiểm thử của chức năng (`.vibe/UNI-30/`)

# Chương 3 — Cài đặt và thử nghiệm đơn vé, thanh toán, phát hành vé

Phần này mô tả cách cài đặt, hai lệnh gọi giữa ứng dụng và máy chủ, 19 ca kịch bản và 7 hàng đơn vị kèm kết quả, và các giới hạn còn lại.

## 3.1. Cách triển khai

Giao diện: chức năng chỉ có phần máy chủ, chưa có màn hình. Spec không nêu phần này.

Máy chủ: một bộ điều khiển nhận hai lệnh tạo đơn và thanh toán, một dịch vụ giữ luồng và giao dịch. Quy tắc thuần nằm ở các lớp tính toán không phụ thuộc cơ sở dữ liệu: tính tiền dòng và tổng đơn, dấu vân tay của lệnh, trạng thái phân bổ ban đầu của vé, và dựng mã đơn, mã vé [1]. Dịch vụ gọi dịch vụ giá vé để lấy giá, dịch vụ sổ cái để trừ ví, và dịch vụ khóa chống gửi trùng. Dịch vụ có bốn mã lỗi mới: đơn không có, đơn không thể thanh toán, phương thức thanh toán chưa hỗ trợ, sản phẩm không bán được [1].

Cơ sở dữ liệu: PostgreSQL 16. Bản di chuyển mới chỉ thêm hai sequence cho số thứ tự đơn và vé [1][2]. Mỗi lệnh chạy trong một giao dịch cùng khóa chống gửi trùng. Lệnh thanh toán khóa dòng đơn để hai khóa khác nhau không cùng thành công [1].

## 3.2. Giao diện và giao tiếp

Chưa có màn hình. Hai lệnh gọi máy chủ, cả hai cần quyền mua vé và header khóa chống gửi trùng (tối đa 70 ký tự, thiếu hoặc rỗng thì lỗi 400) [1].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Tạo đơn, trả 201 | POST /ticket-orders | Hành khách có quyền TICKET:PURCHASE |
| Thanh toán đơn bằng ví, trả 200 | POST /ticket-orders/{id}/payments | Hành khách có quyền TICKET:PURCHASE |

Đường dẫn đầy đủ có tiền tố cấu hình của máy chủ. Tài liệu API nằm trong nhóm Thu và đã được xuất lại [1][2].

## 3.3. Kiểm thử

Các ca sinh từ đặc tả và chạy qua HTTP hoặc qua dịch vụ trên PostgreSQL 16 thật trong Docker, Linux, JDK 21, ngày 30/10/2026. Phần xác minh đối tượng ưu tiên chưa nối nên kiểm thử dùng một hàm giả [2].

Bảng 3.1. Kết quả các ca kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Khách ưu tiên tạo đơn một dòng vé tháng, số lượng 1 | 201; đơn chờ thanh toán; tạm tính, tổng 250.000, giảm giá 0, đã trả 0; mã đơn đúng dạng; chưa có thanh toán, vé hay dòng sổ | UP-SALE-03 [3]; giá demo [4] | Đạt (30/10/2026) | Đạt |
| Khách thường tạo đơn một dòng vé tháng | Hạng thường, đơn giá và tổng 500.000 | Giá demo [4] | Đạt (30/10/2026) | Đạt |
| Khách ưu tiên có ví 600.000 đồng tạo đơn vé tháng rồi thanh toán bằng ví | 200; một dòng thanh toán 250.000 thành công; một dòng ghi nợ 250.000 gắn mã đơn; số dư 350.000; đơn đã phát vé; một vé chưa có hạn, giá đã trả 250.000 | Ca kiểm tra UP-SALE-03 [3]; thiết kế bán vé [5] | Đạt (30/10/2026) | Đạt |
| Khách thường đặt đơn lúc giá 500.000; sau đó giá mới 600.000 có hiệu lực; thanh toán đơn cũ; khách thường khác tạo đơn mới | Đơn cũ vẫn 500.000, trừ 500.000, vé 500.000; đơn mới 600.000 | UP-SALE-02 [3] | Đạt (30/10/2026) | Đạt |
| Đơn hai dòng, vé ngày 50.000 và vé tuần 200.000, ví 600.000, thanh toán | Tạm tính 250.000; một dòng ghi nợ 250.000; hai vé đúng dòng, 50.000 và 200.000; số dư 350.000 | Thiết kế bán vé [5] | Đạt (30/10/2026) | Đạt |
| Dòng vé ngày số lượng 3 qua dịch vụ, ví 600.000, thanh toán | Thành tiền 150.000 (3 nhân 50.000); đúng 3 vé khác nhau, mỗi vé 50.000; số dư 450.000 | Thiết kế bán vé [5] | Đạt (30/10/2026) | Đạt |
| Tạo đơn với số lượng 2; bốn dòng; hai dòng cùng sản phẩm; không dòng; số lượng 0 | Cả năm: 400, không thêm đơn | Giới hạn đã chốt [6] | Đạt (30/10/2026) | Đạt |
| Tạo đơn hai lần cùng khóa; rồi cùng khóa đổi sản phẩm | Lần hai: 201 cùng mã đơn lần một, một đơn; khác nội dung: 409, không thêm đơn | UP-SALE-05 [3] | Đạt (30/10/2026) | Đạt |
| Khách ưu tiên (ví 600.000) thanh toán một đơn hai lần cùng khóa | Lần hai trả đúng kết quả lần một; một dòng thanh toán, một dòng ghi nợ, một vé; số dư 350.000 | Ca kiểm tra UP-SALE-05 [3] | Đạt (30/10/2026) | Đạt |
| Đơn đã phát vé, thanh toán lại với khóa khác | 409; không thêm dòng thanh toán, dòng sổ hay vé | Quy tắc trạng thái đơn [5] | Đạt (30/10/2026) | Đạt |
| Ví 100.000, đơn 500.000; thanh toán bị từ chối; nạp thêm 500.000; thanh toán lại cùng khóa | Lần một: 422 thiếu số dư, đơn vẫn chờ thanh toán, không còn dòng nào, số dư 100.000. Lần hai: 200, một dòng ghi nợ 500.000, một vé, số dư 100.000 | Câu trả lời về lỗi không để dấu vết [6] | Đạt (30/10/2026) | Đạt |
| Người khác tạo đơn trên tài khoản của hành khách A; người khác thanh toán đơn của A; thanh toán đơn không có; chưa đăng nhập; thiếu quyền | 403; 403; 404; 401; 403; không thêm đơn, thanh toán hay dòng sổ | Quy tắc quyền [6] | Đạt (30/10/2026) | Đạt |
| Tài khoản đi lại bị khóa tạo đơn | 422; không có đơn | Quy tắc kiểm tài khoản [6] | Đạt (30/10/2026) | Đạt |
| Thanh toán đơn bằng cổng thanh toán | 400; đơn vẫn chờ thanh toán; không có dòng nào | Phạm vi chỉ có ví [6] | Đạt (30/10/2026) | Đạt |
| Tạo đơn với mã sản phẩm không có | 404; không có đơn | Quy tắc sản phẩm [6] | Đạt (30/10/2026) | Đạt |
| Tạo đơn không gửi khóa, gửi khóa rỗng, gửi khóa 71 ký tự | Cả ba: 400; không có đơn | Độ dài khóa của chức năng khóa chống gửi trùng [6] | Đạt (30/10/2026) | Đạt |
| Bốn luồng cùng lúc tạo đơn bằng bốn khóa khác nhau, rồi thanh toán bốn đơn | Bốn mã đơn khác nhau, bốn mã vé khác nhau, không lỗi trùng | Quy tắc mã đơn, mã vé [6] | Đạt (30/10/2026) | Đạt |
| Khách ưu tiên (ví 600.000) có một đơn; bốn luồng thanh toán cùng lúc bằng bốn khóa khác nhau | Đúng một luồng thành công, ba luồng còn lại bị từ chối; một dòng ghi nợ, một vé, số dư 350.000 | UP-SALE-05 [3] | Đạt (30/10/2026) | Đạt |
| Kiểm tra tĩnh migration và mã nguồn | Migration mới chỉ tạo sequence; controller không chứa tiền tố đường dẫn và không gọi tầng dữ liệu; số tiền không dùng kiểu số thực | Quy ước cài đặt của dự án [6] | Đạt theo báo cáo | Đạt |

Bảng 3.2. Kết quả các hàng kiểm thử đơn vị (21 test cho 7 hàng)

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Thành tiền dòng: số lượng 3 giá 50.000; 1 giá 250.000; giá lớn nhất của kiểu số nhân 2 | 150.000; 250.000; báo lỗi số tiền không hợp lệ khi tràn | Công thức thành tiền dòng [5] | Đạt | Đạt |
| Tổng đơn: hai dòng 50.000 và 200.000, giảm giá 0; giảm giá 50.000 | Tạm tính 250.000, tổng 250.000; tạm tính 250.000, tổng 200.000 | Công thức tổng đơn [5] | Đạt | Đạt |
| Dựng mã đơn, tháng 2026-10, số thứ tự 1; 123; 1.234.567 | TO-202610-000001; TO-202610-000123; TO-202610-1234567 | Dạng mã đơn [5] | Đạt | Đạt |
| Dựng mã vé, tháng 2026-10, số thứ tự 1; 12.345.678 | TK-202610-0000001; TK-202610-12345678 | Dạng mã vé [6] | Đạt | Đạt |
| Trạng thái phân bổ ban đầu theo ba cách phân bổ | Chờ, chờ, không cần | Câu trả lời về giá trị ban đầu của vé [6] | Đạt | Đạt |
| Kiểm yêu cầu: một dòng số lượng 1; số lượng 2; bốn dòng; hai dòng cùng sản phẩm; không dòng; số lượng 0; mã rỗng | Chỉ yêu cầu đầu hợp lệ | Giới hạn đã chốt [6] | Đạt | Đạt |
| Dấu vân tay của hai lệnh cùng nghĩa khác thứ tự dòng; một lệnh khác số lượng | Hai lệnh đầu cùng chuỗi; lệnh thứ ba khác | Cách băm của chức năng khóa chống gửi trùng [6] | Đạt | Đạt |

Tổng hợp: 19 ca kịch bản đạt, 0 không đạt, 0 chưa chạy; 7 hàng đơn vị đạt. Cả bộ dự án có 417 test, 0 lỗi, 0 bỏ qua (371 test cũ và 46 test mới) [2]. Test kiểm tra phiên bản migration được đổi từ 18 sang 19 vì có migration mới [2].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (tạo đơn nhiều dòng với giá chốt): đạt, ca đơn một dòng và đơn hai dòng. Mục tiêu 2 (thanh toán đúng tổng đơn và phát vé): đạt, ca khách ưu tiên trừ 250.000, số dư 350.000. Mục tiêu 3 (đổi bảng giá không đổi đơn cũ): đạt, ca giá 500.000 đổi sang 600.000. Mục tiêu 4 (gửi lại cùng khóa không trừ hai lần): đạt, ca thanh toán hai lần cùng khóa. Mục tiêu 5 (lỗi không để dấu vết): đạt, ca thiếu số dư [2]. Kết luận đối chiếu: khớp đặc tả; một số quyết định thiết kế chờ người phụ trách xác nhận [7].

## 3.5. Giới hạn

Chưa có màn hình, chưa có lệnh đọc lại, liệt kê hoặc hủy đơn, chưa có hoàn tiền, chưa có cổng thanh toán [1]. Hành khách ưu tiên được xác định qua hàm giả trong kiểm thử, nên kết quả chạy thật phụ thuộc phần xác minh đối tượng khi nối vào [1]. Việc chuyển vé từ đã phát sang đang dùng ở lần quẹt đầu thuộc chức năng vòng đời vé, không thuộc chức năng này [7].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Bộ điều khiển hai lệnh | TicketOrderController | server/src/main/java/vn/unipass/controller |
| Dịch vụ đơn vé | TicketOrderServiceImpl | server/src/main/java/vn/unipass/service/impl |
| Tính tiền dòng, tổng đơn, dấu vân tay, trạng thái phân bổ | TicketOrderCalculator | server/src/main/java/vn/unipass/service/calculator |
| Mã đơn, mã vé | TicketNumbers | server/src/main/java/vn/unipass/service/calculator |
| Đơn, dòng đơn, vé | TicketOrder, TicketOrderLine, PassengerTicket | server/src/main/java/vn/unipass/entity |
| Mã lỗi mới | TICKET_ORDER_NOT_FOUND, TICKET_ORDER_NOT_PAYABLE, PAYMENT_METHOD_NOT_SUPPORTED, TICKET_PRODUCT_NOT_SELLABLE | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Hai sequence số thứ tự | seqTicketOrderNo, seqTicketNo | server/src/main/resources/db/migration (bản 19) |
| Bảng đơn, dòng đơn, vé, thanh toán | tblTicketOrder, tblTicketOrderLine, tblPassengerTicket, tblPayment | server/src/main/resources/db/migration (bản 08) |
| Lệnh khóa chống gửi trùng | Idempotency-Key | Header HTTP |
| Quyền mua vé | TICKET:PURCHASE | Bảng quyền của máy chủ |
| Tài liệu API | thu.md, openapi.json | docs/api |

## 3.7. Bổ sung ngày 07/12/2026: điều kiện vé dài hạn, mở mã QR, duyệt người cao tuổi, bảng giá

Các ca dưới đây thuộc mục 4.15 của nhiệm vụ UNI-97; giá trị mong đợi lấy từ câu trả lời của người phụ trách [8]. Không có số tiền mới ngoài giá đã nạp (vé ngày 50.000, vé tuần 200.000, vé tháng 500.000, vé tháng ưu tiên 250.000 đồng) [9].

| Tình huống | Kết quả mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|
| Mở mã QR, tài khoản hoạt động, số dư 0 | Thành công, một thẻ đang dùng | Đúng như mong đợi | Đạt |
| Mở mã QR, tài khoản bị khóa; mở lần hai | 422 tài khoản không hoạt động; 409 đã có thẻ, còn một thẻ | Đúng như mong đợi | Đạt |
| Vé tháng, không căn cước hoặc căn cước còn chờ | 422, không có đơn | Đúng như mong đợi | Đạt |
| Vé tháng, căn cước đã duyệt không ảnh, ảnh mặt chỉ trên hồ sơ ưu tiên còn chờ | 422 | Đúng như mong đợi | Đạt |
| Vé tháng, căn cước đã duyệt có ảnh | Tạo đơn | Đúng như mong đợi | Đạt |
| Vé tháng, ảnh mặt trên hồ sơ ưu tiên đã duyệt: còn hiệu lực; hết hạn hôm qua; hết hạn đúng hôm nay | Tạo đơn; 422; tạo đơn | Đúng như mong đợi | Đạt |
| Nhân viên duyệt hồ sơ người cao tuổi, căn cước còn chờ | Hồ sơ được duyệt và căn cước được duyệt cùng lúc | Đúng như mong đợi (kiểm tra bằng đối tượng giả cho dịch vụ căn cước) | Đạt |
| Từ chối hồ sơ người cao tuổi: căn cước còn chờ; căn cước đã duyệt | Căn cước bị từ chối cùng lý do; căn cước giữ nguyên | Đúng như mong đợi | Đạt |
| Nhân viên sửa ngày sinh thành người dưới 60 | Bị từ chối, hồ sơ vẫn chờ, ngày sinh cũ giữ nguyên | Đúng như mong đợi | Đạt |
| Sinh nhật 60 đúng ngày duyệt; ngày hôm sau | Được duyệt; bị từ chối chưa đủ tuổi | Đúng như mong đợi | Đạt |
| Sửa ngày sinh thành 20/05/1959; gửi đúng ngày đang lưu; không có ngày | Lưu và ghi một dòng nhật ký; không ghi nhật ký; bị từ chối | Đúng như mong đợi | Đạt |
| Bảng giá: khách thường; khách ưu tiên; không có quyền mua vé | Ba dòng, tháng 500.000; tháng 250.000; 403 | Đúng như mong đợi | Đạt |
| Chạy lại chín lớp kiểm thử liên quan vé, thẻ, phân bổ | Qua, không sửa giá trị mong đợi | 75 ca đạt | Đạt |

Chưa có ca tự động: vé lượt không chịu điều kiện vé dài hạn (theo thiết kế), và việc chỉ có một truy vấn giá cho cả danh sách (kiểm bằng đọc mã) [9]. Một ca giao diện của màn duyệt hồ sơ không đạt; lỗi này có từ trước, cũng xảy ra với bản gốc, và được loại khỏi phạm vi [9]. Hai ca còn thiếu so với mong muốn: chuỗi từ chối rồi nộp lại, và các ca từ chối quyền ở lớp HTTP của lệnh duyệt [10].

Tham chiếu mã nguồn của phần bổ sung:

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Điều kiện ảnh khuôn mặt và lỗi vé dài hạn | hasFaceOnFile, PERIOD_PASS_IDENTITY_REQUIRED | server/src/main/java/vn/unipass/service/impl/TicketOrderServiceImpl.java; exception/ErrorCode.java |
| Mở mã QR không kiểm số dư | activateAppQr | server/src/main/java/vn/unipass/service/impl/PassengerFareMediumServiceImpl.java |
| Duyệt hồ sơ người cao tuổi, sửa ngày sinh | confirmSeniorAgeAndIdentity | server/src/main/java/vn/unipass/service/impl/EntitlementReviewServiceImpl.java |
| Lỗi chưa đủ 60 tuổi khi nhân viên duyệt; lỗi khi hành khách tự nộp | ENTITLEMENT_SENIOR_UNDER_AGE; ENTITLEMENT_SENIOR_ONLY | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Bảng giá vé thời hạn | GET /ticket-products/shelf, listShelf, findActiveForProducts | TicketProductController; service/impl/TicketPriceServiceImpl.java; repository/TicketPriceRepository.java |

**Kết đoạn.** Phần này nêu cách cài đặt, hai lệnh gọi, 19 ca kịch bản và 7 hàng đơn vị đều đạt, đối chiếu năm mục tiêu, các giới hạn và bảng tham chiếu mã nguồn của chức năng đơn vé.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng đơn vé, các bước và quyết định thiết kế. (.vibe/UNI-30/PLAN.md)
[2] Báo cáo chạy kiểm thử của chức năng đơn vé, ngày 30/10/2026. (.vibe/UNI-30/TEST.md)
[3] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-02, 03, 05 và bảng ca kiểm tra mục 4. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[4] Tài liệu công nghệ và demo, mục 3 (bảng giá demo). (docs/specs/architecture/02-cong-nghe-va-demo.md)
[5] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, Đơn hàng và Thanh toán, mục 4.2 đến 4.5. (docs/database/06-ticket-sales.md)
[6] Bảng câu hỏi nghiệp vụ của chức năng đơn vé, các câu trả lời ngày 30/10/2026. (.vibe/UNI-30/SPECS.md)
[7] Mục 6 của bảng câu hỏi nghiệp vụ, bảng đối chiếu với đặc tả. (.vibe/UNI-30/SPECS.md)
[8] Bản đặc tả mục 4.15 của nhiệm vụ UNI-97, các câu trả lời ngày 07/12/2026 (`.vibe/UNI-97/SPECS.md`).
[9] Bản ghi kiểm thử mục 4.15 của nhiệm vụ UNI-97, ngày 07/12/2026 (`.vibe/UNI-97/TEST.md`).
[10] Bản đánh giá vòng một mục 4.15 của nhiệm vụ UNI-97 và phần "Sau khi sửa" (`.vibe/UNI-97/REVIEW.md`).
