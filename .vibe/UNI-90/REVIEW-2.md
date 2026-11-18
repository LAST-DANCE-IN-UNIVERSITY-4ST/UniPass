# REVIEW-2 UNI-90 phần B (auto-review-round2)

Phạm vi: **chỉ** phần B, hoàn chênh lệch giá khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng. Đọc lại độc lập SPECS 4b, 4c, các bảng Answer, PLAN "Phần B", TEST "Phần B", REVIEW.md (vòng 1 và "Xử lý sau rà soát"), overview ba chương, mã sau sửa. Không sửa mã, không chạy test; chỉ xem `server/target/surefire-reports/` đã có.

## 1. Điểm (tham khảo, không chặn `approve 4`)

**1/3**

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Khớp SPECS 4b và 4c | Chưa đạt | R5 nói "có thể chạy lại": không có cửa chạy lại nào (`ConcessionRefundServiceImpl.java:121-134` chỉ trả `Optional.empty()`, không endpoint gọi lại). 4c quy tắc 6 ghi `RefundEffectiveFrom` của vé `ISSUED` là "ngày kích hoạt", mã để `NULL` (`ConcessionRefundServiceImpl.java:211-212`). Công thức, bộ lọc, chống hoàn đôi, tách theo tháng thì khớp |
| 2 | Tiền và trạng thái an toàn | Đạt | Không đường nào hoàn quá giá đã trả: `CK_tblPassengerTicket_Refunded` (`V49__concession_refund.sql:10`), `doCancelTicket` trừ `RefundedVnd` (`TicketOrderServiceImpl.java:386`), `@Version` trên `BaseEntity.java:39-42` chặn ghi đè song song, hoàn chạy trong `REQUIRES_NEW` nên ledger, payment, vé, hóa đơn cùng sống hoặc cùng chết (`ConcessionRefundServiceImpl.java:116`). Còn M1 và M2 bên dưới là mất khoản hoàn một cách im lặng, không phải chi thừa |
| 3 | Test và docs đỡ được các khẳng định | Chưa đạt | Đường sửa trọng tâm của M1 vòng 1 (`EntitlementReviewServiceImpl.refundAfterCommit`, `:158-179`) không có test nào; test scenario gọi thẳng `refundOnApproval` (`ConcessionRefundScenarioTest.java:84-89`). Javadoc `TicketOrderService.java:38` còn viết "refunds its PricePaidVnd ... in full" |

## 2. Kiểm tra lại vòng 1

| Mục vòng 1 | Kết luận vòng 2 | Bằng chứng |
|---|---|---|
| B1 hủy sau hoàn | Đã sửa đúng, có test | `TicketOrderServiceImpl.java:386` (`PricePaidVnd - RefundedVnd`); `ConcessionRefundScenarioTest.java:158-176` (500.000đ). Còn lỗi lời thông báo ở m-A |
| M1 lỗi hoàn hủy việc duyệt | Sửa đúng về cơ chế, chưa có test, còn hai chỗ yếu (M1, M2 dưới) | `EntitlementReviewServiceImpl.java:158-179`; `ConcessionRefundServiceImpl.java:116` |
| M2 múi giờ phân bổ | Đã sửa cho hoàn và cửa sổ phân bổ (cùng ngày Việt Nam) | `PassAllocationServiceImpl.java:70-77`; `ConcessionRefundServiceImpl.java:137,195,223` |
| M3, M4 | Đã có nhật ký và Result | `TEST.md:172-187` |

Đã kiểm tra thêm và **không** có lỗi:

- **Chi hai lần cùng hồ sơ:** `existsByPassengerEntitlementId` (`:121`) cộng ràng buộc duy nhất hóa đơn và dòng; hai nhân viên bấm duyệt cùng lúc: bản ghi hồ sơ có `RowVersion` nên bên thua ném lỗi trước khi tới hoàn.
- **Đối tượng tách rời (detached) trong afterCommit:** `refundOnApproval` chỉ đọc `getPassengerEntitlementId`, `getPassengerId`, `getCreatedAt`, `getEntitlementClass`, `getEntitlementName` (`:118-141`, `:282`), toàn cột thường, không chạm quan hệ lazy. An toàn.
- **Ghi log trong afterCommit:** nhánh `catch` gọi `systemLogService.log` (`EntitlementReviewServiceImpl.java:164`), mà `SystemLogServiceImpl.java:28` là `REQUIRES_NEW`; nên không rơi vào cái bẫy "giao dịch đã commit nhưng còn gắn vào luồng, ghi không được commit". Dòng log sống.
- **Bảo toàn tiền giữa hoàn, hủy và phân bổ:** hủy chỉ cho `ISSUED` (`TicketOrderServiceImpl.java:374`); hoàn `ACTIVE` không hủy được; hoàn `ISSUED` rồi hủy: tổng ví nhận = `PricePaidVnd` (hoàn chênh lệch + phần còn lại). Phân bổ chỉ lấy vé `ACTIVE/EXPIRED/EXHAUSTED` (`PassengerTicketRepository` cùng `SalesQueryServiceImpl.java:28-30`), nên vé đã hủy không bị chia. Phần tháng = giá chia theo ngày − phần hoàn của tháng, chặn không âm (`ConcessionRefundCalculator.netWindowAmountVnd`).
- **Cùng cách đếm ngày giữa N và cửa sổ:** `daysFromApproval` (`ConcessionRefundCalculator.java:28-39`) và `monthlyWindows` (`DtiAllocationCalculator.java:41-58`) cùng quy ước ngày hiệu lực k = kích hoạt + (k−1). Với vé `ACTIVE`, `refundDays > 0` bảo đảm `effectiveFrom` luôn nằm trong ít nhất một cửa sổ, nên `splitByDays` không gặp tổng trọng số 0.
- **Nội dung thông báo:** các biến của mẫu V49 (`amount`, `balance`, `entitlementName`, `approvedAt`, `ticketCount`, `receiptNo`) đều được cung cấp ở `ConcessionRefundServiceImpl.java:280-285`; không có biến thiếu làm hủy cả sự kiện. Payload `refundReceiptId` khớp `notificationLink.ts:52-53` và `NotificationDispatchServiceImpl.refundReceiptIdOf`.
- **Quyền xem hóa đơn:** tra theo `(receiptId, passengerId)` của người đăng nhập, người khác và nhân viên đều nhận 404 (`ConcessionRefundServiceImpl.java:291-305`). `getReceiptForMail` không có cửa HTTP (controller chỉ gọi `getMyReceipt`, `ConcessionRefundReceiptController`).
- **docs/api:** `docs/api/thu.md:359` đã nói "PricePaidVnd minus RefundedVnd", `:15-54` có `GET /refund-receipts/{receiptId}`.

## 3. Phát hiện mới

Kiểu: `Mã` = sửa trong mã; `Tài liệu` = sửa trong docs.

| # | Mức | Kiểu | Vị trí | Tình huống cụ thể | Cách sửa |
|---|---|---|---|---|---|
| M1 | Major | Mã | `EntitlementReviewServiceImpl.java:158-179`, `ConcessionRefundServiceImpl.java:116-179` | Khoản hoàn bị mất im lặng và không có đường lấy lại. Ví dụ: hồ sơ `PRIORITY_STUDENT` duyệt lúc 10:00:00; khách có vé tháng `ISSUED` 200.000đ (giá `PRIORITY` 100.000đ) và đúng lúc đó quét vé lần đầu. Lần quét commit giữa `findRefundCandidates` (`:139`) và `saveAndFlush(ticket)` (`:257`) làm `RowVersion` đổi, hoàn ném `OptimisticLockingFailureException`, `REQUIRES_NEW` hủy cả hóa đơn lẫn các vé khác trong cùng lần hoàn, `catch` chỉ ghi một dòng log (`:162-166`). Hồ sơ đã `APPROVED` nên không duyệt lại được; không có lệnh chạy lại; nhân viên không thấy gì (phản hồi `approve` không mang kết quả hoàn). Khách mất 100.000đ phải nhận mà không ai biết. Cùng kết cục với mọi lỗi tạm (DB chớp, hết kết nối). Vòng 1 đã ghi Q3 "designed, not built", nhưng chỉ nêu hoàn bị bỏ qua có chủ đích, chưa nêu rằng lỗi tạm thời cũng rơi vào cùng hố | Tối thiểu: thử lại một lần ngay trong `refundAfterCommit` khi gặp lỗi khóa lạc quan. Tốt hơn: một cửa nội bộ gọi lại `refundOnApproval` cho hồ sơ `APPROVED` chưa có hóa đơn (khóa chống hoàn đôi đã đủ an toàn). Nếu chưa làm, ghi vào `DELIVERY.md` rõ "lỗi tạm làm mất khoản hoàn, chỉ cứu bằng chạy tay" |
| M2 | Major | Mã (test) | `ConcessionRefundScenarioTest.java:84-89`; `TEST.md:182` | Đường mới của R5 không được thử ở đâu: không test nào chạy `approve` thật rồi thấy hóa đơn xuất hiện sau commit; không test nào ép `refundOnApproval` ném lỗi rồi kiểm `approve` vẫn `APPROVED` và có dòng `ERROR` trong `tblSystemLog`. Nếu có người sửa `refundAfterCommit` (ví dụ đổi lại thành gọi trực tiếp), không test nào đỏ. TEST.md TR-11 đã ghi "đạt một phần", nhưng đó là một nửa của lời hứa R5 | Thêm hai ca trong `EntitlementApplicationScenarioTest` hoặc `ConcessionRefundScenarioTest`: (1) gọi `reviewService.approve` thật, kỳ vọng có hóa đơn và thông báo; (2) thay dịch vụ hoàn bằng bản ném lỗi, kỳ vọng hồ sơ `APPROVED` và dòng log lỗi |
| m-A | Minor | Mã | `TicketOrderServiceImpl.java:386-390,421-423` | Khách có hồ sơ `FREE_POOR` được hoàn 100% (đã trả 200.000đ, hoàn 200.000đ), vé còn `ISSUED`, rồi bấm hủy. `amount = 200.000 − 200.000 = 0` nên đi nhánh "Vé miễn phí nên không có khoản hoàn", lời này sai: vé không miễn phí, tiền đã hoàn trước đó. Tiền đúng, chỉ sai lời thông báo `TICKET_CANCELLED` | Phân biệt `amount == 0` do giá bằng 0 với do đã hoàn hết (`RefundedVnd > 0`) và nói "khoản hoàn đã trả theo hóa đơn" |
| m-B | Minor | Tài liệu | `server/src/main/java/vn/unipass/service/TicketOrderService.java:38`, `TicketOrderServiceImpl.java:355` | Javadoc và comment còn ghi hoàn `PricePaidVnd` "in full". Vòng 1 đã nêu việc này trong "Cập nhật docs"; `docs/api/thu.md:359` đã đúng (nay lấy từ annotation), nhưng Javadoc giao diện và comment hàm vẫn cũ, người đọc mã sẽ hiểu sai luật B1 | Sửa hai chỗ thành `PricePaidVnd − RefundedVnd` |
| m-C | Minor | Mã | `PassAllocationServiceImpl.java:73-80`, `ConcessionRefundCalculator.refundShareByWindow` | Mã tiềm ẩn: nếu một vé có `RefundedVnd > 0` mà `RefundEffectiveFrom` sau mọi cửa sổ (sửa dữ liệu tay, hoặc đổi luật sau này), `splitByDays` ném `IllegalArgumentException` (`DtiAllocationCalculator.java:89`), và vì `allocateDueWindows` là một `@Transactional` không bắt lỗi theo vé, cả kỳ phân bổ của mọi vé khác bị hủy. Hiện không với tới bằng mã (xem mục 2) nên chỉ Minor. Vòng 1 đã đề xuất chặn nhưng chưa làm, và chưa có test | Bắt lỗi theo vé, ghi log, tiếp tục các vé còn lại; hoặc trả chia đều theo cửa sổ cuối khi tổng trọng số 0 |
| m-D | Minor | Mã | `ConcessionRefundServiceImpl.java:116`, `EntitlementReviewServiceImpl.java:168-175` | `afterCommit` chạy khi giao dịch cha còn giữ kết nối, `REQUIRES_NEW` lấy kết nối thứ hai. Nếu nhiều nhân viên duyệt cùng lúc đủ số kết nối trong pool, mỗi lần duyệt đợi kết nối thứ hai tới hết hạn chờ rồi hoàn thất bại (rơi vào M1). Chưa kiểm cỡ pool và chưa có số đo nên chỉ ghi nhận rủi ro | Xác nhận cỡ pool; hoặc chạy hoàn trên luồng khác sau commit |
| m-E | Minor | Mã (chưa test) | `PassAllocationServiceImpl.java:101-121` | Vé `FREE` đã hoàn 100% (200.000đ, `ISSUED`) rồi được kích hoạt: mọi cửa sổ có phần tháng 0. Mã cho 0 đồng và `writeLines` chia 0, về lý thuyết đúng, nhưng `ConcessionRefundAllocationScenarioTest` chỉ có ví dụ A và C (hoàn một phần), không có ca phần tháng bằng 0 | Thêm một ca phân bổ với hoàn 100% |

## 4. Đối chiếu SPECS 4b và 4c (vòng 2)

| Câu spec | Mã | Test | Kết quả |
|---|---|---|---|
| R1 vé tháng, `ISSUED`/`ACTIVE` | `ConcessionRefundServiceImpl.java:182-200`, `PassengerTicketRepository.java:22-31` | TR-06, TR-07 (một phần, đã nêu trong TEST.md) | Khớp, test mỏng (đã biết) |
| R2 FLOOR, giá ngày mua | `ConcessionRefundCalculator.java:45-53`, `:216-226` | TR-01, TR-05, TR-10 | Khớp |
| R3 mua sau nộp, hiệu lực từ duyệt | `:139-140` | TR-08 | Khớp |
| R4 hoàn vào ví `REFUND` | `:229-257` | TR-13 | Khớp |
| R5 tự động, lỗi không chặn duyệt, chạy lại được | `EntitlementReviewServiceImpl.java:158-179` | TR-11 một phần | Một nửa: không chặn duyệt, **không** chạy lại được (M1) và **chưa có test** (M2) |
| R6, R7 bảng hóa đơn, biên lai nội bộ | V49, `ConcessionRefundServiceImpl.java:148-171` | TR-12, TR-13 | Khớp |
| R8 mail HTML qua thông báo | `NotificationDispatchServiceImpl.java:93-96,116-136` | `RefundReceiptMailTemplateTest`; gửi thật chưa test | Khớp, gửi thật chưa có test |
| R9 trang hóa đơn, nhấp thông báo | `notificationLink.ts:52-53`, controller | TR-12, TR-14 | Khớp |
| R10 một dòng mỗi vé, khóa `(ticket, entitlement)` | `:121`, V49 | TR-09 | Khớp |
| 4c quy tắc 4-5 hoàn theo tháng | `PassAllocationServiceImpl.java:101-121` | TR-02 đến TR-04 | Khớp, thiếu ca hoàn 100% (m-E) |
| 4c quy tắc 6 `RefundEffectiveFrom` của vé `ISSUED` | `:211-212` để `NULL` | TR-04 | Lệch chữ, cùng nghĩa; còn mở Q5 vòng 1 |
| Hủy sau hoàn (ghi ở 4b "Sự thật đã đọc") | `TicketOrderServiceImpl.java:386` | TR-16 | Khớp; Q1 vòng 1 chờ người xác nhận |

## 5. Câu hỏi cho người

Không có câu hỏi CRITICAL mới. Các câu CRITICAL còn mở từ vòng 1 vẫn chờ người trả lời: Q1 (hướng hủy sau hoàn), Q3 (cửa chạy lại, nay gắn với M1), Q4 (hai hồ sơ cùng chờ), Q5, Q6, Q7. Người cần quyết định thêm một điểm mới:

| # | Mức | Câu hỏi | Vì sao | Đề xuất |
|---|---|---|---|---|
| Q8 | CRITICAL | Chấp nhận để lỗi tạm thời (quét vé đúng lúc duyệt, DB chớp) làm mất khoản hoàn mà không có cảnh báo nhìn thấy được, hay phải có thử lại hoặc cửa chạy lại trong P0? | SPECS 4b R5 hứa "có thể chạy lại" nhưng chưa có; M1 cho thấy đây không phải ca hiếm kiểu cố tình bỏ qua mà là mất tiền khách do lỗi hệ thống | Thử lại một lần trong `refundAfterCommit` cho lỗi khóa lạc quan; còn lại ghi "designed, not built" trong `DELIVERY.md` |

Kết luận: không có Blocker mới. Hai Major (M1, M2) đều thuộc đường R5; M2 sửa nhanh bằng test, M1 cần người chọn (Q8).
