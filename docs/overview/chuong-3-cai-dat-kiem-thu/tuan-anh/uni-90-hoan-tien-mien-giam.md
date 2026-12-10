Trạng thái dán: Chưa khớp spec (6 hàng chờ người chạy, 1 hàng chưa xây, 22 lỗi cũ chưa đối chiếu với bản sạch; xem 3.4 và 3.5)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm điểm duyệt hồ sơ của module Đo - Bảo
Người phụ trách: Tuấn Anh
Mã Jira: UNI-90 (phần C, mở lại 08/12/2026; thay phần B hoàn tiền của 17/11/2026)
Nguồn tham chiếu: Kế hoạch triển khai phần C; bảng kết quả kiểm thử phần C; biên bản rà soát phần C ngày 08/12/2026; tài liệu phân tích yêu cầu, mục 4e (xem danh sách cuối file). Tên file giữ nguyên "hoàn tiền miễn giảm" vì đổi tên cần người vận hành quyết; nội dung đã đổi.

> **Cập nhật 10/12/2026 (UNI-97 mục 4.16, Q110):** quy tắc chặn mua vé tháng khi hồ sơ chờ duyệt trong trang này **đã bị bỏ**. Hồ sơ chờ duyệt vẫn mua được mọi vé giá phổ thông; vé đó dùng đến hết hạn, không hoàn, không đổi giá lùi. Xem `uni-97-dang-ky-mien-giam.md`. Phần còn lại của trang giữ như lúc viết (08/12/2026). Các tên `ENTITLEMENT_REVIEW_PENDING`, `blockedByPendingReview`, `refuseWhenReviewPending`, `refuseMonthlyPassWhenReviewPending` nhắc trong trang này **đã gỡ khỏi mã** (`.vibe/UNI-97/PLAN.md` mục 16.1; kiểm bằng `docs/api`, không còn trường `blockedByPendingReview`). Hồ sơ nộp có thêm duyệt từng phần, xem `uni-97-dang-ky-mien-giam.md`.

# Chương 3 — Cài đặt và thử nghiệm: không hoàn chênh lệch, chặn mua vé tháng khi hồ sơ miễn giảm đang chờ duyệt

Chương này mô tả cách triển khai ở máy chủ, giao diện và cơ sở dữ liệu, các lệnh gọi bị đổi, kết quả kiểm thử ghi ngày 08/12/2026 kể cả các hàng chưa chạy và các lỗi cũ chưa đối chiếu, kết quả đối chiếu với mục tiêu, các giới hạn và bảng tên khái niệm trong mã nguồn.

## 3.1. Cách triển khai

**Máy chủ.** Việc kiểm tra "có hồ sơ chờ duyệt thì không mua vé tháng" nằm ở một hàm dùng chung. Hàm được gọi ở hai chỗ: khi đặt đơn và khi thanh toán đơn đã đặt. Hàm đọc các sản phẩm trong đơn, và nếu có vé tháng cùng một hồ sơ đang chờ thì từ chối cả đơn bằng lỗi xung đột kèm một dòng nhật ký cảnh báo. Quyền miễn phí đang hiệu lực được kiểm tra trước, nên khách đó vẫn nhận thông báo riêng [1].

Câu hỏi "khách có hồ sơ chờ không" do module Đo trả lời, module Thu gọi, theo cách module Thu đã hỏi về quyền miễn phí. Kệ vé điền thêm cho mỗi vé một cờ khóa, tính bằng cùng điều kiện với việc đặt đơn, để màn hình và máy chủ không lệch nhau [1].

Việc duyệt hồ sơ không còn gọi dịch vụ hoàn tiền. Hủy vé hoàn giá đã trả. Phân bổ doanh thu và thống kê bán vé không còn đọc dòng hoàn [1].

**Cơ sở dữ liệu.** Một tập lệnh mới, số 56, bỏ theo thứ tự: các thông báo dùng mẫu hoàn tiền, hai mẫu, hai bảng hóa đơn, dãy số hóa đơn, ràng buộc và hai cột của vé. Tập lệnh cũ không sửa vì đã chạy. Thứ tự này theo khóa ngoại giữa thông báo và mẫu. Hibernate chỉ kiểm tra khớp nên các lớp dữ liệu tương ứng bị xóa cùng lúc [1][2].

**Giao diện.** Màn mua vé khóa chọn vé có cờ và hiện khung báo chờ duyệt. Trang hóa đơn, khung điều khoản hứa hoàn, mục menu hóa đơn và nhánh liên kết thông báo hoàn tiền bị xóa [1].

## 3.2. Giao diện và giao tiếp

Ảnh chụp màn hình không đính kèm trong tài liệu nguồn của chức năng.

| Mục đích | Cách gọi | Thay đổi |
|---|---|---|
| Đặt đơn mua vé | POST /ticket-orders | Thêm phản hồi 409 khi đơn có vé tháng mà khách có hồ sơ chờ |
| Thanh toán một đơn đã đặt | POST /ticket-orders/{id}/payments | Thêm phản hồi 409 cùng điều kiện |
| Xem kệ vé và giá | GET /ticket-products/shelf | Thêm trường cho biết vé bị khóa vì hồ sơ chờ |
| Xem hóa đơn hoàn tiền | GET /refund-receipts/{id} | Đã bỏ |

Bảng 3.1. Lệnh gọi giữa giao diện và máy chủ

Đặc tả giao diện lập trình đã được xuất lại và kiểm khớp với mã. Đường dẫn xem hóa đơn không còn, phản hồi 409 mới có ở hai lệnh đặt đơn và thanh toán, và trường cờ mới có trong đặc tả [3].

## 3.3. Kiểm thử

Ngày ghi kết quả là 08/12/2026. Các số trong ca kiểm thử lấy từ quyết định của người vận hành hoặc từ số khóa của dự án, không tính lại thành giá trị mới. Kết quả trong bảng sau là bản sao của bảng kết quả đã ghi, không có hàng nào được ghi đạt mà bảng không ghi.

| Mã | Tình huống | Kết quả mong đợi | Kết quả đã ghi |
|---|---|---|---|
| TC-01 | Có hồ sơ chờ, đặt đơn vé tháng | Từ chối 409, không tạo đơn, không trừ ví, có nhật ký cảnh báo | Đạt |
| TC-02 | Có hồ sơ chờ, đặt đơn chỉ có vé ngày | Đặt thành công | Đạt |
| TC-03 | Có hồ sơ chờ, đặt đơn chỉ có vé tuần | Đặt thành công | Đạt |
| TC-04 | Có hồ sơ chờ, đơn gồm một vé tháng và một vé ngày | Từ chối cả đơn, không tạo dòng nào | Đạt |
| TC-05 | Không có hồ sơ, đặt vé tháng | Đặt thành công, giá phổ thông | Đạt |
| TC-06 | Hồ sơ được duyệt, đặt vé tháng ngay sau đó | Không bị chặn, giá theo nhóm đã duyệt | Đạt |
| TC-07 | Hồ sơ bị từ chối, đặt vé tháng | Không bị chặn, giá phổ thông | Đạt |
| TC-08 | Khách rút hồ sơ đang chờ | Mở khóa khi rút | Chưa xây dựng, ca viết sẵn và tạm tắt |
| TC-09 | Khách có quyền miễn phí và hồ sơ chờ khác, đặt vé | Nhận lỗi quyền miễn phí, không nhận lỗi chờ duyệt | Đạt |
| TC-10 | Hồ sơ chờ quá 03 ngày làm việc | Vẫn bị chặn, không tự mở khóa | Đạt |
| TC-11 | Khách có vé tháng còn hạn rồi nộp hồ sơ | Vé cũ giữ nguyên, quẹt bình thường | Chờ người chạy: chưa có ca riêng, mã chỉ chặn ở bước đặt đơn |
| TC-12 | Kệ vé của khách có hồ sơ chờ | Vé tháng khóa, vé ngày và vé tuần không khóa | Đạt |
| TC-13 | Kệ vé của khách không có hồ sơ chờ | Không vé nào khóa | Đạt |
| TC-14 | Màn mua vé khi có hồ sơ chờ | Vé tháng khóa chọn, hiện khung báo, vé ngày và vé tuần chọn được | Đạt |
| TC-15 | Máy chủ vẫn trả lỗi chờ duyệt | Màn hiện đúng câu lỗi, không treo, không mất giỏ | Đạt ở mức hàm chọn câu lỗi, chưa có ca cho đường hiển thị trọn vẹn |
| TC-16 | Màn mua vé khi không có hồ sơ chờ | Không khung chờ duyệt, không khung hoàn tiền | Đạt |
| TC-20 | Duyệt hồ sơ khi khách có vé tháng mua trước | Ngày hiệu lực theo giờ Việt Nam, thông báo đã duyệt gửi, không hoàn, ví không đổi | Chờ người chạy: mới kiểm bằng đọc mã, bài kiểm thử duyệt hồ sơ người cao tuổi đạt |
| TC-21 | Hủy vé đã phát hành | Hoàn giá đã trả về ví, như trước khi có phần hoàn | Đạt (8 ca) |
| TC-22 | Chia doanh thu vé 300.000đ, trọng số metro 651.200 và xe buýt 250.800 | 216.585 và 83.415, tổng 300.000 | Đạt |
| TC-23 | Chạy tập lệnh số 56 trên cơ sở có dữ liệu của luồng hoàn | Các bảng, cột, mẫu bị bỏ, thanh toán và sổ cái không đổi | Chờ người chạy: mới kiểm trên cơ sở mới, chưa dựng dữ liệu cũ để xóa |
| TC-24 | Cơ sở mới chạy mọi tập lệnh từ số 1 đến số 56 | Kiểm tra khớp qua, phiên bản 56 | Đạt |
| TC-25 | Gọi đường dẫn xem hóa đơn | Không còn đường dẫn, không có trong đặc tả | Chờ người chạy: mới kiểm bằng tìm trong mã, chưa gọi thử |
| TC-26 | Mã thông báo hoàn tiền | Không còn, liên kết các thông báo khác giữ nguyên | Đạt |
| TC-27 | Mở trang hóa đơn và menu | Không còn trang, không còn mục menu | Chờ người chạy: mới kiểm bằng tìm trong mã |
| TC-28 | Màn mua vé, tóm tắt đơn | Không còn khung hứa hoàn | Chờ người chạy: mới kiểm bằng tìm trong mã |
| TC-29 | Đơn có vé tháng đặt trước khi nộp hồ sơ, thanh toán khi hồ sơ chờ, rồi thanh toán lại sau khi xử lý | Lần đầu 409, sau khi xử lý thanh toán được | Đạt |

Bảng 3.2. Kết quả kiểm thử phần C

Tổng hợp 26 hàng: 19 đạt (một hàng đạt ở mức hạn chế), 1 chưa xây dựng, 6 chờ người chạy, 0 không đạt. Mọi hàng "Chờ người chạy" chưa có kết quả chạy. Chỉ có kiểm tra tĩnh hoặc đọc mã, chưa đủ để ghi đạt.

Các lần chạy tổng hợp ghi trong bảng kết quả:

| Lệnh | Kết quả | Ngày |
|---|---|---|
| Năm lớp kiểm thử về hồ sơ chờ, duyệt hồ sơ, liên kết thông báo, thông báo, thư điện tử | 73 ca chạy, 0 lỗi | 08/12/2026 |
| Các lớp kiểm thử đơn vé, quyền miễn phí, kiểm tra cơ sở dữ liệu, hủy vé | 53 ca chạy, 0 lỗi, 1 bỏ qua (TC-08) | 08/12/2026 |
| Toàn bộ phía máy chủ | 1.546 ca chạy, 11 ca lỗi: 4 ở bài kiểm thử dữ liệu mẫu vé, 7 ở các bài kiểm thử hành trình của chức năng khác | 08/12/2026 |
| Một bài kiểm thử giao diện về khóa vé tháng | 4 ca chạy, 0 lỗi | 08/12/2026 |
| Các bài kiểm thử giao diện liên quan đến năm tệp đã sửa | 139 ca chạy, 11 lỗi ở các tệp không sửa | 08/12/2026 |

Bảng 3.3. Các lần chạy kiểm thử đã ghi

Về 11 lỗi của máy chủ: chức năng này không sửa tệp nào của dữ liệu mẫu hay của các hành trình đó theo trạng thái quản lý mã nguồn. Bảng kết quả quy 4 lỗi dữ liệu mẫu cho luật "vé ngày, tuần, tháng cần căn cước và ảnh mặt" của chức năng khác. Tuy vậy chưa chạy lại hai nhóm này trên bản sạch của phiên bản trước, và chức năng này có xóa cột của vé và mẫu thông báo mà dữ liệu mẫu có thể dùng, nên chưa chứng minh được các lỗi không do chức năng này. Về 11 lỗi của giao diện: ghi nhận ở các tệp không sửa (menu hành khách có 7 mục trong khi bài kiểm thử mong 5, hai thành phần thông báo cần bộ định tuyến của Next.js, hộp tài khoản mẫu ở màn đăng nhập), cũng chưa xác nhận trên bản sạch [4]. Số lỗi trùng nhau là 11 ở hai phía nhưng là hai tập lỗi khác nhau.

## 3.4. Kết quả đối chiếu với đặc tả

Biên bản rà soát ngày 08/12/2026 kết luận chưa khớp. Biên bản không có lỗi mức Blocker, và mọi câu hành vi chính của chức năng đã có chỗ trong mã. Lý do chưa khớp là sáu hàng chưa có kết quả chạy, 11 lỗi máy chủ chưa đối chiếu với bản sạch, một câu hỏi về thanh toán đơn đã đặt và tập lệnh số 56 chưa chạy trên dữ liệu thật [4]. Sau biên bản, người vận hành đã trả lời câu hỏi thanh toán đơn đã đặt: chặn cả lúc thanh toán, hồ sơ thuộc mọi loại đều khóa, và hàng TC-29 đạt. Biên bản chưa được viết lại sau câu trả lời này, nên kết luận chưa khớp vẫn giữ.

Đối chiếu năm mục tiêu:

1. Chặn vé tháng khi có hồ sơ chờ, lúc đặt và lúc thanh toán: đạt theo TC-01, TC-04, TC-29 và các ca liên quan. Phần mở khóa khi rút hồ sơ chưa xây dựng (TC-08).
2. Vé ngày, tuần mua được, quyền miễn phí kiểm trước: đạt theo TC-02, TC-03, TC-09. Vé đã mua giữ nguyên chưa có kết quả chạy (TC-11).
3. Duyệt không hoàn, hủy vé hoàn giá đã trả: hủy vé đạt (TC-21). Duyệt không hoàn chưa có kết quả chạy (TC-20); việc xóa luồng hoàn mới được kiểm bằng đọc mã và tìm trong mã (TC-20, TC-25, TC-27, TC-28). Tập lệnh số 56 qua trên cơ sở mới (TC-24), chưa qua trên dữ liệu cũ (TC-23) [4].
4. Màn báo rõ lý do: đạt theo TC-14 và TC-16. Đường hiển thị lỗi trọn vẹn chỉ kiểm ở mức hàm chọn câu lỗi (TC-15).
5. Chia doanh thu không đổi: đạt theo TC-22.

Chức năng chưa được đánh dấu khớp đặc tả vì các hàng chờ chạy ở mục tiêu 2 và 3 và các lỗi cũ chưa đối chiếu. Phần B (hoàn tiền) của ngày 17/11/2026 đã bị rút và thay bằng phần C. Kết luận đạt cũ của phần B không còn hiệu lực, và mười tám hàng kiểm thử của phần B không còn chạy [4].

## 3.5. Giới hạn

- Sáu hàng kiểm thử chờ người chạy (mục 3.3).
- Khách chưa rút được hồ sơ chờ. Trong lúc chờ, khách bị khóa vé tháng và khóa nộp thêm hồ sơ [4].
- Hồ sơ chờ không có hạn. Khách thấy khung báo "tối đa 03 ngày làm việc" nhưng hệ thống không tự mở khóa khi quá hạn [4].
- Thẻ chọn vé trên màn mua vé được tính một lần khi dựng. Nếu dữ liệu kệ vé đến muộn, thẻ vé tháng có thể vẫn hiện đang chọn dù bị khóa, nút tiếp tục đã tắt nên không mua nhầm. Đang chờ xử lý trong mã [4].
- Câu ở bước chọn miễn giảm khi hồ sơ chờ duyệt vẫn nói "tiếp tục mua với giá phổ thông", chưa khớp quy tắc chặn vé tháng. Đang chờ xử lý trong mã.
- Tập lệnh số 56 xóa thông báo đã gửi theo mẫu hoàn tiền. Chưa chạy được ca có dữ liệu thật để chắc rằng không có bảng con hay ràng buộc nào cản câu xóa [4].
- Các hóa đơn và dòng hoàn đã tạo trong cơ sở dữ liệu cục bộ hoặc demo mất theo. Khoản đã cộng vào ví trước đây vẫn ở sổ cái.
- Sơ đồ thực thể và sơ đồ lớp trong tài liệu cơ sở dữ liệu còn hai bảng đã bỏ, ghi là việc tiếp theo.
- Các câu chữ trong báo cáo và tài liệu khác có nhắc hai bảng đã bỏ còn chờ rà soát.
- Các lỗi chưa đối chiếu với bản sạch: 11 lỗi máy chủ và 11 lỗi giao diện (mục 3.3).

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Hàm dùng chung từ chối đơn vé tháng khi hồ sơ chờ | TicketOrderServiceImpl, hàm refuseWhenReviewPending | server, gói service/impl |
| Chặn lúc đặt đơn | TicketOrderServiceImpl, hàm refuseMonthlyPassWhenReviewPending (trong createOrder) | server, gói service/impl |
| Chặn lúc thanh toán | TicketOrderServiceImpl, hàm payOrder | server, gói service/impl |
| Câu hỏi "có hồ sơ chờ không" | EntitlementService, hàm hasPendingApplication; EntitlementServiceImpl; DenyAllEntitlementService | server, gói service và service/impl |
| Mã lỗi chặn vé tháng (409) | ENTITLEMENT_REVIEW_PENDING (**đã xóa 10/12/2026, UNI-97**) | server, gói exception (ErrorCode) |
| Mã lỗi một hồ sơ chờ (409, đổi câu chữ) | ENTITLEMENT_PENDING_EXISTS | server, gói exception (ErrorCode) |
| Cờ khóa trên kệ vé | blockedByPendingReview (**đã xóa 10/12/2026, UNI-97**) | server, gói dto/response/ticket và service/impl |
| Hủy vé hoàn giá đã trả | TicketOrderServiceImpl, hàm doCancelTicket | server, gói service/impl |
| Duyệt hồ sơ không hoàn | EntitlementReviewServiceImpl, hàm approve | server, gói service/impl |
| Tập lệnh bỏ luồng hoàn | V56__drop_concession_refund.sql | server/src/main/resources/db/migration |
| Khóa chọn vé và khung báo | ProductPicker.tsx, PendingPassNotice.tsx, BuyTicketFlow.tsx | frontend/src/features/tickets/components |
| Lệnh đặt đơn, thanh toán, kệ vé | TicketOrderController, TicketProductController | server, gói controller |
| Bộ kiểm thử | TicketOrderPendingReviewScenarioTest, EntitlementPendingApplicationTest, EntitlementReviewSeniorTest, TicketCancelScenarioTest, SchemaMigrationTest, NotificationDeepLinkTest, ProductPickerPendingReview.test.tsx | server/src/test và frontend/tests/components/tickets |
| Đã xóa: hóa đơn và dòng hóa đơn | tblConcessionRefundReceipt, tblConcessionRefundLine, SEQ_ConcessionRefundReceiptNo | cơ sở dữ liệu (V49 tạo, V56 bỏ) |
| Đã xóa: cột vé | RefundedVnd, RefundEffectiveFrom, CK_tblPassengerTicket_Refunded (bảng tblPassengerTicket) | cơ sở dữ liệu (V49 thêm, V56 bỏ) |
| Đã xóa: mẫu thông báo | TICKET_CONCESSION_REFUND | cơ sở dữ liệu |
| Đã xóa: công thức và dịch vụ hoàn | ConcessionRefundCalculator, ConcessionRefundServiceImpl, ConcessionRefundReceiptController (GET /refund-receipts/{id}) | server |
| Đã xóa: trang và khung hoàn tiền | RefundReceiptView, ConcessionRefundPolicyNote, refundReceiptService.ts | frontend/src |

Bảng 3.4. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai, bốn lệnh gọi bị đổi hoặc bỏ, 26 hàng kiểm thử với 19 đạt, 1 chưa xây dựng và 6 chờ người chạy, các lần chạy tổng hợp kèm 22 lỗi cũ chưa đối chiếu, kết luận chưa khớp đặc tả, các giới hạn và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng, phần C (quy tắc, hàm, tệp, tập lệnh). (.vibe/UNI-90/PLAN.md)

[2] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 7 (nhật ký thay đổi thiết kế, dòng ngày 08/12/2026). (docs/database/06-ticket-sales.md)

[3] Đặc tả giao diện lập trình sinh từ máy chủ (kiểm khớp). (docs/api/openapi.json, docs/api/thu.md)

[4] Biên bản rà soát phần C ngày 08/12/2026 và bảng kết quả kiểm thử phần C, các lần chạy ngày 08/12/2026. (.vibe/UNI-90/REVIEW.md, .vibe/UNI-90/TEST.md)
