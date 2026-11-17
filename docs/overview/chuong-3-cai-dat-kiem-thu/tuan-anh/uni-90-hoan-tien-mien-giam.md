Trạng thái dán: Chưa chạy test đầy đủ (còn 2 lỗi cũ không liên quan, xem 3.5; chờ rà soát và approve 4)
Phân hệ / Module: Thu (Collect) - Tuấn Anh; chạm điểm duyệt hồ sơ của module Đo - Bảo
Người phụ trách: Tuấn Anh
Mã Jira: UNI-90
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; kế hoạch triển khai phần B; bảng kết quả kiểm thử phần B; biên bản rà soát vòng 1; nhật ký làm việc (xem danh sách cuối file)

# Chương 3 — Cài đặt và thử nghiệm: hoàn tiền khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng

Chương này mô tả cách triển khai ở máy chủ, giao diện web và cơ sở dữ liệu, kết quả kiểm thử đã ghi ngày 17/11/2026, kết quả đối chiếu với mục tiêu, các giới hạn và bảng tên khái niệm trong mã nguồn.

## 3.1. Cách triển khai

**Máy chủ.** Công thức hoàn tiền nằm trong một hàm tính thuần túy, không phụ thuộc framework. Hàm tính chênh lệch giá, số ngày từ ngày duyệt, số tiền hoàn làm tròn xuống đến đồng, cách chia khoản hoàn theo tháng bằng quy tắc số dư lớn nhất và phần tháng còn lại sau khi trừ. Mọi phép tính dùng số nguyên [1].

Việc hoàn tiền chạy trong một giao dịch riêng, được gọi sau khi việc duyệt hồ sơ đã lưu. Dịch vụ tìm vé đủ điều kiện, hoàn từng vé vào ví bằng một dòng thanh toán hoàn tiền chiều chi ra, ghi hóa đơn và dòng hóa đơn, cập nhật tổng đã hoàn và ngày hiệu lực trên vé, rồi phát thông báo. Lỗi tạm thời được thử lại, lỗi khác chỉ ghi nhật ký [1][2].

Dịch vụ phân bổ doanh thu trừ phần hoàn của chính tháng đó khỏi phần tháng của mỗi cửa sổ phân bổ, và đọc từng dòng hoàn của vé, nên đúng cả khi vé được hoàn hai lần [1][3]. Lệnh hủy vé hoàn giá đã trả trừ tổng đã hoàn [2].

Hóa đơn xem qua một lệnh gọi riêng. Chỉ chủ hóa đơn xem được, người khác nhận lỗi không tìm thấy [1]. Thư điện tử hoàn tiền dựng từ một mẫu HTML kèm bản chữ thuần, gửi qua đường thông báo, và nút "Xem hóa đơn" dùng địa chỉ web là giá trị đầu của danh sách nguồn gốc cho phép trong cấu hình [1].

**Cơ sở dữ liệu.** Hai tập lệnh mới. Tập lệnh thứ nhất thêm hai cột vào vé, hai bảng hóa đơn, một dãy số hóa đơn và mẫu thông báo. Tập lệnh thứ hai đổi tên nhóm miễn giảm sang tiếng Việt và thay mã trong các thông báo đã lưu. Chương trình nạp danh mục ghi tên tiếng Việt cho cơ sở dữ liệu mới [1][4].

## 3.2. Giao diện và giao tiếp

Ảnh chụp màn hình không đính kèm trong tài liệu nguồn của chức năng.

- **Trang hóa đơn.** Khách bấm thông báo hoàn tiền để mở trang hóa đơn. Trang hiện số hóa đơn, vé, công thức, số hoàn và số dư sau hoàn [2][5].
- **Thông báo.** Thông báo hoàn tiền có biểu tượng và nằm trong nhóm "Ví" [1].
- **Khung điều khoản.** Khung nêu chính sách và công thức hoàn hiện ở bước chọn miễn giảm và bước xác nhận đơn [1][5].
- **Menu.** Mục menu ẩn dành riêng cho hành khách. Từ điển tiếng Việt và tiếng Anh có đủ chữ mới [1].
- **Ứng dụng di động.** Chưa làm hóa đơn, vì ứng dụng chưa có màn danh sách thông báo [1].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xem một hóa đơn hoàn tiền | GET /refund-receipts/{id} | Chủ hóa đơn; người khác nhận 404 |

Bảng 3.1. Lệnh gọi giữa giao diện và máy chủ

Đặc tả giao diện lập trình đã được xuất lại và kiểm khớp [6].

## 3.3. Kiểm thử

Các ca máy chủ gồm kiểm thử đơn vị cho hàm tính và dịch vụ hoàn tiền, và kiểm thử kịch bản trên cơ sở dữ liệu thật. Các ca giao diện chạy bằng Vitest. Ngày ghi kết quả là 17/11/2026 [2]. Các số trong ví dụ là số giả định của đặc tả, được lấy nguyên, không tính lại thành giá trị mới [2][7].

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Vé đang dùng 30 ngày, chênh lệch 100.000đ, duyệt 10/11, hiệu lực 20/10 đến 18/11, còn 9 ngày | Hoàn 30.000đ | Ví dụ A [7] | Đúng như mong đợi | Đạt |
| Cùng vé, tháng 10 (12 ngày) và tháng 11 (18 ngày) | Phần tháng 10 là 80.000đ, tháng 11 là 90.000đ, tổng 170.000đ | Ví dụ A [7] | Đúng như mong đợi | Đạt |
| Hiệu lực 25/10 đến 23/11, duyệt 28/10, còn 27 ngày | Hoàn 90.000đ, chia 13.333đ cho tháng 10 và 76.667đ cho tháng 11 | Ví dụ B [7] | Đúng như mong đợi | Đạt |
| Vé chưa quẹt, quẹt lần đầu 12/11, hoàn 100.000đ | Chia vào hai tháng theo số ngày hiệu lực, 19 và 11 ngày | Ví dụ C [7] | Đúng như mong đợi | Đạt |
| Làm tròn xuống: chênh lệch 100.000đ, 20 ngày trên 30 ngày | 66.666đ | Quyết định của người phụ trách [7] | Đúng như mong đợi | Đạt |
| Vé hết hạn, vé đã hủy, vé đã hoàn | Không hoàn, không có dòng hóa đơn | Điều kiện vé được xét [7] | Vé hết hạn đạt. Vé đã hủy nằm ngoài câu truy vấn, chưa có ca riêng | Đạt một phần |
| Vé ngày, vé tuần, vé lượt | Không hoàn | Điều kiện vé được xét [7] | Vé tuần đạt. Vé ngày và vé lượt chưa có ca riêng | Đạt một phần |
| Vé mua trước lúc nộp hồ sơ | Không hoàn | Điều kiện vé được xét [7] | Đúng như mong đợi, trên cơ sở dữ liệu thật | Đạt |
| Duyệt hai lần (chạy lại) | Hóa đơn thứ hai không tạo, ví không cộng lần hai | Chống hoàn hai lần [7] | Đúng như mong đợi | Đạt |
| Hồ sơ miễn phí, vé đã trả 200.000đ chưa quẹt | Hoàn 200.000đ | Giá của nhóm miễn phí là 0 [7] | Đúng như mong đợi | Đạt |
| Ví bị khóa hoặc lỗi khi hoàn | Việc duyệt vẫn thành công, vé đó không hoàn, có nhật ký | Lỗi hoàn không hủy việc duyệt [7] | Ca ví không hoạt động đạt. Nhánh lỗi bất ngờ chưa có ca tự động | Đạt một phần |
| Khách khác mở hóa đơn | 404, không lộ dữ liệu | Chỉ chủ hóa đơn xem được [7] | Đúng như mong đợi | Đạt |
| Thông báo sau khi hoàn | Một thông báo trong ứng dụng có mã hóa đơn, một thông báo thư điện tử dạng HTML có nút xem hóa đơn và bản chữ thuần | Yêu cầu thông báo và thư điện tử [7] | Đúng như mong đợi | Đạt |
| Màn hóa đơn; bấm thông báo | Hiện số hóa đơn, vé, công thức, số hoàn, số dư sau; bấm thông báo mở trang hóa đơn | Yêu cầu hóa đơn [7] | Đúng như mong đợi | Đạt |
| Khung điều khoản ở bước chọn miễn giảm và xác nhận đơn | Có chính sách và công thức | Điều khoản cho khách [7] | Đúng như mong đợi | Đạt |
| Hủy vé sau khi đã hoàn chênh lệch | Chỉ hoàn phần còn lại, ví 500.000đ, không phải 750.000đ | Biên bản rà soát vòng 1, phát hiện B1 [6][7] | Đúng như mong đợi | Đạt |
| Duyệt hồ sơ thứ hai có mức cao hơn: vé đã hoàn theo giá nhóm 100.000đ, duyệt tiếp nhóm miễn phí, còn 9 trên 30 ngày | Hoàn thêm 30.000đ; phân bổ trừ từng dòng hoàn | Câu trả lời của người phụ trách về hai hồ sơ [7] | Đúng như mong đợi | Đạt |
| Duyệt hồ sơ thứ hai có mức thấp hơn hoặc bằng | Không hoàn, không có dòng hóa đơn | Câu trả lời của người phụ trách về hai hồ sơ [7] | Đúng như mong đợi | Đạt |
| Các tập lệnh cơ sở dữ liệu mới | Có hai cột và hai bảng mới; cột kiểm toán vẫn nằm cuối mọi bảng | Quy tắc cột kiểm toán đứng cuối, kết quả ghi trong nhật ký làm việc [8] | Đúng như mong đợi | Đạt |

Bảng 3.2. Kết quả kiểm thử hoàn tiền

Tổng hợp 19 hàng: 16 đạt, 3 đạt một phần, 0 không đạt, 0 chưa chạy [2]. Một số hàng gộp nhiều ca của cùng một lớp kiểm thử.

Kết quả chạy tổng hợp ghi trong nhật ký làm việc ngày 17/11/2026: lần chạy toàn bộ phía máy chủ gồm 1.334 test, 2 lỗi đều đã biết và nằm ngoài chức năng. Bộ giao diện có 37 ca lỗi ở 18 tệp, được kiểm tra bằng cách tạm cất thay đổi và cho cùng kết quả lỗi [8]. Các kiểm tra tĩnh gồm biên dịch, kiểm tra kiểu của giao diện, kiểm tra bản dịch (2.278 khóa cho hai ngôn ngữ), kiểm tra màu và khoảng cách, và xuất đặc tả giao diện lập trình [1][8].

## 3.4. Kết quả đối chiếu với đặc tả

Vòng rà soát thứ nhất kết luận chưa khớp vì một lỗi mức Blocker và bốn lỗi mức Major [6]. Lỗi Blocker là hủy vé sau khi đã hoàn chênh lệch hoàn thêm cả giá vé một lần nữa. Các lỗi Major gồm việc hoàn chưa chạy trong giao dịch riêng sau khi duyệt, nghi vấn múi giờ, thiếu ghi nhật ký thay đổi thiết kế và các ô kết quả kiểm thử còn trống. Các lỗi này đã được sửa, và các câu hỏi mở của vòng rà soát đã được người phụ trách trả lời ngày 17/11/2026 [1][6]. Chưa có vòng rà soát thứ hai.

Đối chiếu các mục tiêu:

1. Hoàn đúng chênh lệch về ví cho vé đủ điều kiện: đạt theo các ca ví dụ A, B, C, hồ sơ miễn phí và hai hồ sơ [2].
2. Số nguyên, làm tròn xuống, không hoàn hai lần: đạt theo ca làm tròn và ca duyệt hai lần [2].
3. Hóa đơn, thông báo và thư điện tử: đạt theo các ca thông báo và màn hóa đơn [2].
4. Chia doanh thu theo số tiền khách thực trả, tháng đã chia không đổi: đạt theo các ca kiểm thử kịch bản phân bổ [2].
5. Điều khoản cho khách: đạt theo ca khung điều khoản [2].

Chức năng chưa được đánh dấu khớp đặc tả vì còn chờ rà soát và duyệt bước kiểm thử cuối [6].

## 3.5. Giới hạn

- Nhánh lỗi bất ngờ khi hoàn mới được kiểm ở trường hợp ví không hoạt động. Nhánh còn lại chưa có test tự động riêng [2].
- Vé đã hủy, vé ngày và vé lượt chưa có ca kiểm thử riêng [2].
- Chưa có nút chạy lại việc hoàn khi lỗi, chỉ có khóa chống lặp [1].
- Địa chỉ web trong nút "Xem hóa đơn" là giá trị đầu của danh sách nguồn gốc cho phép. Nếu giá trị có ký tự đại diện thì đường dẫn bị hỏng [6].
- Mẫu thư điện tử thay từng đoạn nối tiếp. Nếu tên người nhận chứa đúng dấu hiệu của mẫu, nội dung thư bị thay sai, nhưng không chèn được mã [6].
- Khung điều khoản hiện cho mọi đơn, kể cả vé ngày, vé lượt và người đã được duyệt miễn giảm [6].
- Tập lệnh đổi tên nhóm cập nhật cả các thông báo đã lưu, kể cả thư điện tử đã gửi, nên nội dung lưu không còn khớp với thư thực tế [6].
- Ca "tháng chứa ngày duyệt đã được phân bổ" được xử lý bằng việc vẫn hoàn tiền cho khách. Điều chỉnh âm cho kỳ bù trừ để hướng phát triển [1].
- Các lỗi đã biết, không do chức năng này: ca phát lại nạp tiền có thêm trường biên lai trong phản hồi, ca đọc ảnh thẻ vật lý từ đĩa trong khi cấu hình lưu ảnh trên dịch vụ ngoài, và 37 ca lỗi của bộ kiểm thử giao diện (chủ yếu thiếu mô phỏng bộ định tuyến của Next.js và các ca menu còn đếm số mục cũ) [8].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Hàm công thức hoàn tiền | ConcessionRefundCalculator | server, gói service/calculator |
| Dịch vụ hoàn tiền sau khi duyệt | ConcessionRefundServiceImpl, hàm refundOnApproval (REQUIRES_NEW) | server, gói service/impl |
| Nơi gọi hoàn sau khi duyệt đã lưu | EntitlementReviewServiceImpl, hàm approve và refundAfterCommit | server, gói service/impl |
| Phân bổ doanh thu trừ phần hoàn | PassAllocationServiceImpl, hàm allocateDueWindows | server, gói service/impl |
| Hủy vé trừ phần đã hoàn | TicketOrderServiceImpl, hàm doCancelTicket | server, gói service/impl |
| Lệnh xem hóa đơn | ConcessionRefundReceiptController (GET /refund-receipts/{id}) | server, gói controller |
| Thư điện tử hoàn tiền | RefundReceiptMailTemplate, mail/refund-receipt.html, NotificationDispatchServiceImpl | server |
| Mẫu thông báo hoàn tiền | TICKET_CONCESSION_REFUND | cơ sở dữ liệu |
| Cột tổng đã hoàn, ngày hiệu lực | RefundedVnd, RefundEffectiveFrom (bảng tblPassengerTicket) | cơ sở dữ liệu |
| Bảng hóa đơn và dòng hóa đơn | tblConcessionRefundReceipt, tblConcessionRefundLine, SEQ_ConcessionRefundReceiptNo | cơ sở dữ liệu |
| Tập lệnh tạo bảng và đổi tên nhóm | V49, V50, EntitlementCatalogSeeder | server/src/main/resources/db/migration |
| Danh sách nguồn gốc cho phép | CORS_ALLOWED_ORIGINS | cấu hình máy chủ |
| Ngày theo giờ Việt Nam | LedgerBusinessDate.VIETNAM | server |
| Trang hóa đơn | RefundReceiptView, refundReceiptService.ts, types/refund.ts | frontend/src |
| Liên kết và biểu tượng thông báo | notificationLink.ts, notificationMeta.ts | frontend/src/features/notifications/lib |
| Khung điều khoản hoàn tiền | ConcessionRefundPolicyNote | frontend/src/features/tickets/components |
| Bộ kiểm thử | ConcessionRefundCalculatorTest, ConcessionRefundServiceImplTest, ConcessionRefundScenarioTest, ConcessionRefundAllocationScenarioTest, RefundReceiptMailTemplateTest | server/src/test |

Bảng 3.3. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai ở máy chủ, giao diện và cơ sở dữ liệu, một lệnh gọi, 19 hàng kiểm thử với 16 đạt và 3 đạt một phần, kết quả đối chiếu năm mục tiêu, các giới hạn đã biết và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng, phần B (máy chủ, giao diện, tập lệnh cơ sở dữ liệu, thư điện tử). (.vibe/UNI-90/PLAN.md)

[2] Bảng ca kiểm thử và kết quả đã ghi của chức năng, phần B, ngày 17/11/2026. (.vibe/UNI-90/TEST.md)

[3] Thiết kế cơ sở dữ liệu nhóm doanh thu bù trừ, nhật ký thay đổi thiết kế, dòng ngày 17/11/2026 về cách tính một cửa sổ phân bổ. (docs/database/08-revenue-clearing.md)

[4] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 7 (nhật ký thay đổi thiết kế, các dòng ngày 17/11/2026). (docs/database/06-ticket-sales.md)

[5] Tổng quan chương 2 của chức năng, mục 2.4 và 2.5 (hóa đơn và điều khoản cho khách). (docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-90-hoan-tien-mien-giam.md)

[6] Biên bản rà soát vòng 1 của chức năng, phần B, mục "Xử lý sau rà soát". (.vibe/UNI-90/REVIEW.md)

[7] Tài liệu phân tích yêu cầu của chức năng, mục 4b và 4c (quy tắc, ví dụ giả định và câu trả lời ngày 17/11/2026). (.vibe/UNI-90/SPECS.md)

[8] Nhật ký làm việc của chức năng, dòng ngày 17/11/2026 về kết quả bước kiểm thử. (.vibe/UNI-90/SESSION.md)
