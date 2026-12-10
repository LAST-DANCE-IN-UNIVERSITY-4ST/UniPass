# REVIEW UNI-90 (round 1, auto-review)

## Phần B - hoàn tiền miễn giảm

Tài liệu này **chỉ** rà soát phần B của UNI-90: hoàn chênh lệch giá khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng (`SPECS.md` mục 4b, 4c, 4d; `PLAN.md` "Phần B" và B3a; `TEST.md` "Phần B"). Không rà phần cũ (tap, ca xe, luồng mua, seed). Không sửa mã, không chạy test; kết quả test lấy từ `server/target/surefire-reports/` đã có sẵn.

Đã đọc: SPECS 4b/4c/4d (dòng 122 đến 229), PLAN dòng 235 đến 297, TEST dòng 166 đến 188, `docs/database/06-ticket-sales.md:300`, `08-revenue-clearing.md:573`, overview chương 1 và 2, toàn bộ file mã trong danh sách, V49, V50, web, test.

> **Phần B đã bị phần C thay thế (08/12/2026).** Toàn bộ luồng hoàn bị xóa; nội dung dưới đây giữ lại làm lịch sử. Kết luận hiện hành nằm ở mục "Phần C" cuối tệp.

## 1. Kết luận

`KHÔNG KHỚP`

Lý do: (1) có một Blocker tiền đã xác nhận (B1: hủy vé sau khi đã hoàn thì hoàn thêm cả giá vé một lần nữa); (2) có Major mà SPECS 4b R5 không được mã đáp ứng (M1); (3) toàn bộ 15 ô Result của `TEST.md` Phần B vẫn là "Chưa test" (`.vibe/UNI-90/TEST.md:172` đến `:186`) dù các lớp test đã chạy xanh trong `server/target/surefire-reports/` (SchemaMigrationTest 27/27, ConcessionRefundCalculatorTest 14/14, ConcessionRefundServiceImplTest 8/8, ConcessionRefundScenarioTest 3/3, ConcessionRefundAllocationScenarioTest 2/2, RefundReceiptMailTemplateTest 2/2); (4) còn câu hỏi CRITICAL chưa có câu trả lời (mục 2).

Phần mã khớp spec ở: công thức FLOOR số nguyên, chia số dư lớn nhất theo tháng, bộ lọc vé (vé tháng, `ISSUED`/`ACTIVE`, `STANDARD`, mua sau lúc nộp và trước lúc duyệt, chưa hoàn), khóa chống hoàn đôi, quyền xem hóa đơn, mail HTML, V49 (thứ tự cột), V50. Lệch ở: B1, M1, M2, M3 và các mục Minor bên dưới.

## 2. Câu hỏi cho người

Chưa chọn đáp án thay người. Mỗi dòng cần trả lời trước khi có thể kết luận `KHỚP SPEC`.

| #   | Mức      | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
| --- | -------- | --- | --- | --- | --- | --- |
| Q1  | CRITICAL | Khách hủy vé `ISSUED` sau khi vé đã được hoàn chênh lệch: hủy hoàn bao nhiêu? | SPECS 4b R1 (vé `ISSUED` hoàn 100% chênh lệch); `cancelTicket` hoàn đủ `PricePaidVnd` (SPECS 4b, mục "Sự thật đã đọc") | `TicketOrderServiceImpl.java:384` (`amount = ticket.getPricePaidVnd()`), không đọc `RefundedVnd` | Số hoàn khi hủy là `PricePaidVnd − RefundedVnd`, hay cấm hủy vé đã có khoản hoàn, hay cách khác? Spec không có câu nào về tương tác này (xem B1) | `PricePaidVnd − RefundedVnd` để tổng hoàn không vượt giá đã trả |
| Q2  | CRITICAL | Lỗi hoàn tiền bất ngờ có được phép hủy cả việc duyệt không? | SPECS 4b R5 "lỗi hoàn không chặn việc duyệt, ghi log và có thể chạy lại" (Answer: đồng ý) | `ConcessionRefundServiceImpl.java:116` (`@Transactional` tham gia giao dịch của `approve`); `EntitlementReviewServiceImpl.java:151` không bắt lỗi; overview chương 2 dòng 51 nói "Lỗi hệ thống ngoài dự kiến hủy cả việc duyệt vì cùng một transaction" | Overview đang ghi ngược với R5. Giữ R5 (cách ly lỗi hoàn, duyệt vẫn thành công) hay sửa R5 thành "lỗi bất ngờ hủy duyệt"? (xem M1) | Giữ R5: chạy hoàn trong giao dịch riêng hoặc bắt lỗi ở mức từng vé bắt lỗi từng vé rồi ghi log nhé |
| Q3  | CRITICAL | Hoàn bị bỏ qua (ví không `ACTIVE`, không có giá `PRIORITY`) thì "có thể chạy lại" bằng cách nào? | SPECS 4b R5 | `ConcessionRefundServiceImpl.java:130-134`, `:201-205` chỉ ghi log, không có cửa chạy lại; không có endpoint nào gọi lại `refundOnApproval` | Có cần một cửa chạy lại (nhân viên hoặc job) trong P0, hay chấp nhận "designed, not built"? | Ghi "designed, not built" vào `DELIVERY.md` nếu không làm |
| Q4  | CRITICAL | Khách có hai hồ sơ cùng chờ duyệt (ví dụ `PRIORITY_STUDENT` rồi `FREE_POOR`): duyệt hồ sơ thứ hai có hoàn tiếp phần còn lại không? | SPECS 4b R10 (khóa `(ticket, entitlement)`, không nói gì về hai hồ sơ khác nhau); PLAN B1 điều kiện `RefundedVnd = 0` | `PassengerTicketRepository.java:25` (`t.refundedVnd = 0`) | Vé đã hoàn một lần (theo hồ sơ A) thì hồ sơ B có hoàn bù phần chênh còn lại không? | Hiện tại: không hoàn thêm. Cần người xác nhận đây là chủ ý **Nên áp dụng nguyên tắc "Mỗi hành khách tại một thời điểm chỉ hưởng 1 mức ưu đãi cao nhất" và có hoàn tiếp phần chênh lệch nếu hồ sơ duyệt sau có mức ưu đãi cao hơn.**Dưới đây là phân tích chi tiết cả hai khía cạnh (luồng nộp hồ sơ và luồng tính tiền hoàn) để bạn chốt logic sạch sẽ, tránh bug cho hệ thống:**1. Quy tắc quản lý hồ sơ (Ngăn chặn trùng lặp ngay từ đầu)**- **Nguyên tắc một đối tượng ưu tiên:** Tại bất kỳ thời điểm nào, một tài khoản hành khách chỉ được gán **1 nhóm đối tượng (**`TargetGroup`**)** duy nhất để áp giá vé.- **Nên chặn nộp nhiều hồ sơ cùng lúc (**`PENDING`**):** Về mặt UX/UI, nếu khách đang có 1 hồ sơ chờ duyệt (`PENDING`), hệ thống nên khóa nút nộp hồ sơ mới hoặc yêu cầu khách **hủy hồ sơ cũ** trước khi nộp hồ sơ mới. Tuy nhiên, nếu hệ thống hiện tại đã lỡ cho phép nộp song song (hoặc khách nộp hồ sơ mới sau khi hồ sơ cũ đã được duyệt), ta xử lý ở bước duyệt bên dưới.**2. Logic xử lý khi duyệt hồ sơ thứ hai (Ví dụ: Đã duyệt** `PRIORITY_STUDENT`**, sau đó duyệt tiếp** `FREE_POOR`**)**Khi cán bộ duyệt hồ sơ thứ hai, hệ thống sẽ so sánh **mức giá của nhóm mới (**`NewGroupPrice`**)** với **mức giá của nhóm đang hưởng (**`CurrentGroupPrice`**)**:- **Trường hợp 1 — Hồ sơ mới ưu đãi CAO HƠN (Giá vé rẻ hơn, ví dụ** `PRIORITY_STUDENT` **100.000đ \(\rightarrow \)** `FREE_POOR` **0đ):** - **Cập nhật nhóm đối tượng:** Nâng hạng tài khoản khách sang `FREE_POOR`. - **Hoàn tiếp phần chênh lệch còn lại:** Có hoàn tiếp, nhưng **chỉ tính trên phần chênh lệch mới phát sinh** (`Giá nhóm cũ - Giá nhóm mới`) nhân với **số ngày còn lại tính từ ngày duyệt hồ sơ thứ hai**. - *Ví dụ minh họa:* Vé tháng giá gốc 200.000đ (hiệu lực 30 ngày). - Ngày 11/11 duyệt `PRIORITY_STUDENT` (giá 100.000đ): Còn 20 ngày \(\rightarrow \) Hoàn đợt 1 = `(200.000 - 100.000) × 20/30 = 66.667đ`. (Lúc này `RefundedVnd = 66.667đ`). - Ngày 21/11 duyệt tiếp `FREE_POOR` (giá 0đ): Còn 10 ngày \(\rightarrow \) Hoàn đợt 2 = `(100.000 - 0) × 10/30 = 33.333đ`. - Cộng dồn vào cột `RefundedVnd` của vé: `66.667 + 33.333 = 100.000đ`. Đảm bảo tổng tiền hoàn không bao giờ vượt quá `PricePaidVnd` (200.000đ).- **Trường hợp 2 — Hồ sơ mới ưu đãi THẤP HƠN hoặc BẰNG (Ví dụ: Đang là** `FREE_POOR` **0đ lại đi duyệt** `PRIORITY_STUDENT` **100.000đ):** - **Tự động từ chối hoặc cảnh báo cán bộ duyệt:** Hệ thống không ghi đè hạ bậc quyền lợi của khách và **không phát sinh hoàn tiền** (`Refund = 0` ).**3. Công thức tổng quát chuẩn xác cho mọi đợt hoàn (Code cực gọn)**Thay vì viết logic rẽ nhánh phức tạp cho lần 1 hay lần 2, Dev chỉ cần dùng một công thức tổng quát duy nhất dựa trên số tiền thực tế khách đang chịu cho phần thời gian còn lại:\(\text{Giá trị vé còn lại trước duyệt}=(\text{Giá nhóm hiện tại})\times \frac{\text{Số ngày còn lại}}{\text{Tổng số ngày}}\)\(\text{Giá trị vé còn lại sau duyệt}=(\text{Giá nhóm mới})\times \frac{\text{Số ngày còn lại}}{\text{Tổng số ngày}}\)\(\text{Tiền hoàn đợt này}=\text{ROUND}(\text{Giá trị trước duyệt}-\text{Giá trị sau duyệt})\)- **Ưu điểm của công thức này:** Dù khách duyệt 1 lần hay nâng hạng 2–3 lần trong cùng 1 tháng, công thức này luôn tính ra đúng số tiền chênh lệch của những ngày còn lại, tự động khớp với hàm `splitByDays` và cộng dồn chính xác vào `RefundedVnd`. |
| Q5  | CRITICAL | Với vé `ISSUED`, SPECS 4c quy tắc 6 ghi `RefundEffectiveFrom` là "ngày kích hoạt"; mã để `NULL` (nghĩa là "từ ngày kích hoạt") | SPECS 4c quy tắc 6 (`.vibe/UNI-90/SPECS.md:189`) | `ConcessionRefundServiceImpl.java:211-212` (`issued ? null : approvalDate`); `ConcessionRefundCalculator.java:78` (`null` = toàn bộ ngày); PLAN B3a dòng 296 | PLAN B3a đã ghi lựa chọn này nhưng SPECS chưa có câu trả lời của người. Đồng ý ý nghĩa `NULL` không? | Đồng ý và ghi vào SPECS 4c và `docs/database/06 đồng ý nhé, miễn giảm sẽ có hiệu lực ngay tại thời điểm staff approve hồ sơ miễn giảm và sẽ hoàn tiền cho khách` |
| Q6  | CRITICAL | "Ngày duyệt" tính theo giờ Việt Nam hay UTC? | SPECS 4c quy tắc 2 ("tính cả ngày duyệt"), R3 ("hiệu lực từ lúc duyệt") | `EntitlementReviewServiceImpl.java:131` dùng `LocalDate.now(clock)` với `Clock.systemUTC()` (`AppConfig.java:94`) cho `ValidFrom`; hoàn tiền dùng `LedgerBusinessDate.of(...)` (giờ VN, `ConcessionRefundServiceImpl.java:137`) | Duyệt lúc 02:00 ngày 10/11 giờ VN (= 19:00 ngày 09/11 UTC): `ValidFrom` = 09/11 nhưng hoàn tính từ 10/11. Chọn một ngày chuẩn | Dùng ngày giờ VN cho cả hai |
| Q7  | CRITICAL | R14 (Hướng 2) và R12 (số dư lớn nhất, hòa thì tháng sớm hơn) đã được xác nhận cuối cùng chưa? | SPECS dòng 171 ghi "Bạn xác nhận 17/11: Hướng 2", nhưng dòng 173 lại ghi "Cần bạn xác nhận" sau khi đọc NQ 07/2019; heading 4c (dòng 175) ghi "chờ bạn xác nhận R14"; ví dụ B (dòng 201) ghi "cần bạn xác nhận" quy tắc chia số dư. R12 không có hàng Answer | `PassAllocationServiceImpl.java:101-121`, `ConcessionRefundCalculator.java:60-66` | Ghi rõ câu trả lời cuối cho R14 và R12 | Chốt bằng một dòng Answer có ngày |

## 3. Phát hiện

Kiểu: `Mã` = sửa trong mã nguồn; `Tài liệu` = sửa trong docs.

| # | Mức | Trạng thái | Kiểu | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| B1 | Blocker | Xác nhận | Mã | `server/src/main/java/vn/unipass/service/impl/TicketOrderServiceImpl.java:374` (chỉ cho `ISSUED`), `:384` (`amount = ticket.getPricePaidVnd()`), `:406` (post `REFUND`); không có chỗ nào đọc `refundedVnd` ngoài phần B (kết quả grep) | SPECS 4b R1, R2, R10; 4c quy tắc 2 (vé `ISSUED` hoàn 100% chênh lệch, vé vẫn là `ISSUED`) | Khách mua vé tháng `STANDARD` 200.000đ, chưa quét (`ISSUED`). Hồ sơ `PRIORITY` (giá 100.000đ) được duyệt: ví +100.000đ, vé vẫn `ISSUED`, `RefundedVnd = 100.000`. Khách bấm hủy vé: `doCancelTicket` chỉ chặn khi không phải `ISSUED` hoặc phân bổ bị khóa, nên chạy qua và hoàn thêm 200.000đ. Tổng nhận 300.000đ cho vé trả 200.000đ, thừa 100.000đ. Với hồ sơ `FREE`: trả 200.000đ nhận 400.000đ. Không test nào chạm đường này | Trừ phần đã hoàn khi hủy: hoàn `PricePaidVnd − RefundedVnd`, hoặc chặn hủy khi `RefundedVnd > 0` (tùy Q1). Thêm test hủy sau hoàn. Cân nhắc khóa dòng vé (`RowVersion` đã có) để hủy và hoàn song song không cùng đọc `ISSUED` |
| M1 | Major | Xác nhận | Mã | `ConcessionRefundServiceImpl.java:116` (`@Transactional` mặc định `REQUIRED`), `:234` (`IllegalStateException`), `:248`, `:257`, `:259-274`; `EntitlementReviewServiceImpl.java:151` | SPECS 4b R5; PLAN B1 dòng 244 ("Hoàn lỗi... bỏ qua vé đó, ghi log, **không** chặn việc duyệt"); TEST TR-11 ("Ví khóa hoặc lỗi hoàn: việc duyệt vẫn thành công") | Mã chỉ bỏ qua các lỗi đã biết trước (không có ví, ví không `ACTIVE`, không có giá `PRIORITY`). Mọi `RuntimeException` khác trong `payRefund` (dòng đơn hàng bị thiếu ở `:234`, lỗi sổ cái, vi phạm khóa `UX_tblConcessionRefundLine_Ticket`, `OptimisticLock` do khách quét lần đầu đúng lúc) lan ra `approve` và hủy toàn bộ giao dịch, kể cả đánh dấu `APPROVED`. Vé thứ hai lỗi thì vé thứ nhất đã hoàn cũng bị hủy. Nếu chỉ bọc `try/catch` ở nơi gọi thì vẫn không đủ: lỗi đi qua proxy `@Transactional` đã đánh dấu giao dịch chung là rollback-only, `approve` sẽ ném `UnexpectedRollbackException`. Test TR-11 chỉ kiểm tra ví `SUSPENDED` (`ConcessionRefundServiceImplTest.java:222-228`), không kiểm tra lỗi bất ngờ và không đi qua `approve` | Quyết định theo Q2. Nếu giữ R5: `@Transactional(propagation = REQUIRES_NEW)` cho từng vé (hoặc cho cả lần hoàn) và bắt lỗi ở `approve` kèm log; thêm test "một vé lỗi, việc duyệt vẫn `APPROVED`" đi qua `EntitlementReviewServiceImpl.approve`. Nếu không giữ: sửa SPECS R5 và `TEST.md` TR-11 cho khớp |
| M2 | Major | Nghi ngờ | Mã | `ConcessionRefundServiceImpl.java:195` (ngày kích hoạt theo giờ VN) so với `DtiAllocationCalculator.java:43` (`activatedAt.toLocalDate()` theo offset của JVM) và `ConcessionRefundCalculator.java:76-85`, `PassAllocationServiceImpl.java:101-121`; `AppConfig.java:94` dùng `Clock.systemUTC()` | SPECS 4c quy tắc 2 và 4 (N và các tháng phải cùng một cách đếm ngày) | Nếu JVM chạy UTC, vé quét 06:00 giờ VN ngày 20/10 (= 23:00 UTC ngày 19/10): hoàn tính hiệu lực từ 20/10, còn các cửa sổ phân bổ bắt đầu từ 19/10. Phần hoàn của tháng bị lệch một ngày. Nặng hơn: duyệt đúng ngày cuối giờ VN (N = 1) trong khi cửa sổ kết thúc sớm một ngày thì mọi cửa sổ có 0 ngày, `largestRemainderSplit` ném `IllegalArgumentException("Cannot split ... zero-weight window")` (`DtiAllocationCalculator.java:89`), làm hỏng cả lần chạy `allocateDueWindows`. Xác nhận bằng cách chạy `ConcessionRefundAllocationScenarioTest` với `-Duser.timezone=UTC` và `ActivatedAt` 06:00+07 | Đổi ngày kích hoạt về cùng một múi (giờ VN) ở cả hai nơi trước khi tính cửa sổ; hoặc truyền `activationDate` đã chuẩn hóa vào `monthlyWindows`. Chặn tổng trọng số bằng 0 trong `refundShareByWindow` (trả về chia đều theo cửa sổ cuối) |
| M3 | Major | Xác nhận | Tài liệu | `docs/database/06-ticket-sales.md:300` chỉ ghi hai cột; `grep ConcessionRefund docs/database/*.md` không có kết quả; không có `V50` hay `TICKET_CONCESSION_REFUND` trong `docs/database/*.md` | SPECS 4b R6 ("ghi vào `docs/database/06` + `09` mục Nhật ký thay đổi thiết kế"); CLAUDE.md "Schema change rule" | V49 thêm hai bảng `tblConcessionRefundReceipt`, `tblConcessionRefundLine`, dãy số `SEQ_ConcessionRefundReceiptNo`, hai mẫu thông báo; V50 đổi dữ liệu `EntitlementName` và viết lại `Title`/`Body` của `tblNotification` đã lưu. Không có hàng nhật ký nào cho các thay đổi này, người phụ trách bảng không theo dõi được | Thêm hàng nhật ký (ngày, UNI-90, bảng/cột, lý do, lựa chọn đã bỏ) vào `docs/database/06` và `09` (bảng thông báo) cho hai bảng mới, dãy số, mẫu thông báo và V50; ghi cả vào `DELIVERY.md` |
| M4 | Major | Xác nhận | Tài liệu | `.vibe/UNI-90/TEST.md:172` đến `:186` | `unipass-review` mục 6 (ô Result trống không phải pass) | 15 hàng TR-01 đến TR-15 đều ghi "Chưa test". Các test đã chạy xanh nhưng kết quả chưa được ghi lại, nên không thể nói `KHỚP SPEC`. Ngoài ra không có test cho: TR-06 với trạng thái `CANCELLED` và vé đã hoàn ở mức truy vấn thật (bộ lọc nằm trong `@Query`, test dịch vụ dùng mock `findRefundCandidates`, `ConcessionRefundServiceImplTest.java:140-143`); TR-07 với vé ngày và vé lượt (chỉ có vé tuần, `:202`); TR-11 qua `approve`; gửi mail HTML thật qua `NotificationDispatchServiceImpl.sendRefundMail` | Chạy `node scripts/test-report.mjs` để điền Result; bổ sung các test còn thiếu rồi chạy lại. Không sửa giá trị Expected |
| m1 | Minor | Xác nhận | Mã | `ConcessionRefundServiceImpl.java:139-142` kèm `PassengerTicketRepository.java:25` | SPECS 4b R1 ("còn hiệu lực") | Vé `ACTIVE` có `ValidTo = ActivatedAt + ValidityDays` ngày (`TicketLifecycleCalculator.computeValidTo`, dòng 38-39) nên còn dùng được đến giờ quét của ngày thứ `ValidityDays + 1`, nhưng hoàn tính 30 ngày lịch từ ngày kích hoạt (`ConcessionRefundCalculator.java:33`). Duyệt vào buổi sáng ngày thứ 31: vé còn dùng được nhưng `daysFromApproval = 0`, không hoàn. Khớp ví dụ A của SPECS nhưng lệch định nghĩa `ValidTo` của mã | Ghi rõ quy ước "30 ngày lịch" vào SPECS 4c; hoặc câu hỏi người để chốt |
| m2 | Minor | Xác nhận | Mã | `NotificationDispatchServiceImpl.java:133` (`corsAllowedOrigins().get(0)`) | SPECS 4b R8 (nút "Xem hóa đơn"); PLAN B3a dòng 296 | Giá trị đầu của `CORS_ALLOWED_ORIGINS` được dùng làm địa chỉ web. `SecurityConfig.java:124-129` cho phép mẫu có `*` (ví dụ `http://10.110.*:3000`): khi đó nút trỏ tới `http://10.110.*:3000/receipts/...`, hỏng. Cũng không kiểm tra scheme `http(s)` trước khi đặt vào `href`. Danh sách có nhiều giá trị thì giá trị đầu chưa chắc là web | Thêm biến cấu hình riêng cho địa chỉ web (đổi `AuthProperties`, cần người đồng ý), hoặc bỏ qua giá trị chứa `*` và chọn giá trị đầu có scheme `http`/`https`; có test cho cả hai |
| m3 | Minor | Xác nhận | Mã | `RefundReceiptMailTemplate.java:158-168` | SPECS 4b R8 (mail HTML chuyên nghiệp), khung an toàn HTML | Các `replace` nối tiếp: giá trị đã escape của `{{holder}}` được chạy qua các `replace` sau. Tên người nhận chứa `{{lines}}` hoặc `{{link}}` (ví dụ nhập tên là `{{lines}}`) bị thay bằng dữ liệu bảng hoặc đường dẫn. Không phải chèn mã vì mọi giá trị đều escape `& < > " '`, chỉ gây sai nội dung. Test `escapesAndHasATextTwin` chỉ thử `<b>` | Thay bằng một lượt duyệt template một lần (regex trên `{{name}}`), hoặc escape luôn dấu `{` trong giá trị. Thêm test |
| m4 | Minor | Xác nhận | Mã | `ConcessionRefundServiceImpl.java:139-140`; `PassengerEntitlementApplicationServiceImpl.java:162-176` | SPECS 4b R3 (mua sau ngày nộp hồ sơ) | Mốc "ngày nộp" là `entitlement.getCreatedAt()`. Hồ sơ nộp lại sau khi bị từ chối tạo hàng mới (`PassengerEntitlement.builder()`), nên vé mua giữa lần nộp đầu và lần nộp lại không được hoàn. Phù hợp R3 nếu hiểu "nộp" là lần nộp đang được duyệt; spec không nói rõ | Ghi rõ vào SPECS 4b R3 |
| m5 | Minor | Xác nhận | Mã | `RefundReceiptMailTemplate.java:181-190` (`cell`, `blank`, `escape`), `ConcessionRefundReceiptMapper.java:84-93` (`ticketNo`, `productCode`), `PassAllocationServiceImpl.java:101` (có comment nhưng dùng `java.util.ArrayList` viết đầy đủ), `PassengerTicketRepository.java:22-31` (annotation viết đầy đủ tên gói) | CLAUDE.md "one comment per function", `unipass-clean-code` | Ba hàm riêng của `RefundReceiptMailTemplate` và hai hàm `default` của mapper không có comment; vài chỗ dùng tên đầy đủ thay import | Thêm một dòng comment cho mỗi hàm; dùng `import` |
| m6 | Minor | Xác nhận | Mã | `frontend/src/features/tickets/components/OrderSummary.tsx:230`, `ConcessionRefundPolicyNote.tsx:19-22` | SPECS 4b R13 | Khung điều khoản hiện cho mọi đơn (vé ngày, vé lượt, và cả người đã có miễn giảm được duyệt) với tiêu đề "Mua vé khi hồ sơ miễn giảm chưa được duyệt". Người đã được duyệt hoặc đang mua vé ngày sẽ đọc một lời không liên quan | Chỉ hiện khi đơn có vé tháng và khách chưa có miễn giảm được duyệt |
| m7 | Minor | Xác nhận | Mã | `V50__entitlement_vietnamese_names.sql:20-27` | PLAN B3a dòng 297 | `update tblNotification` thay mã trong `Title`/`Body` của thông báo đã lưu, kể cả thông báo EMAIL đã gửi (`SENT`), nên nội dung lưu không còn khớp với thư thực tế đã gửi. Điều kiện `Title ~ '(FREE_\|PRIORITY_)'` cũng chạm mọi hàng chứa chuỗi đó, kể cả lý do từ chối do nhân viên gõ tay. Không mất cột hay hàng | Giới hạn theo mã thông báo `ENTITLEMENT_REVIEWED`/`ENTITLEMENT_SUBMITTED` và trạng thái chưa gửi; ghi rõ hạn chế vào nhật ký (M3) |

### Đã kiểm tra, không có lỗi (để người đọc khỏi phải xem lại)

- **Tiền và làm tròn:** `ConcessionRefundCalculator.java:45-53` dùng `Math.floorDiv(Math.multiplyExact(...))`, số nguyên, `FLOOR`; không có `double`. `splitByDays` giữ tổng bằng `R` (`DtiAllocationCalculator.java:80-107`). `netWindowAmountVnd` (`:72-74`) chặn ở phần tháng nên không âm. Phần hoàn của tháng không thể vượt phần tháng trừ khi làm tròn đẩy thêm 1đ (đã chặn). Test `ConcessionRefundCalculatorTest` có 90.000 (13.333 + 76.667), 66.666, 30.000.
- **Ai được mở hóa đơn:** `ConcessionRefundServiceImpl.java:291-305` tìm theo `(receiptId, passengerId)` của người đăng nhập; không phải khách (nhân viên) và khách khác đều nhận 404. `getReceiptForMail` không có cửa HTTP. Test `onlyTheOwnerOpensTheBill` đã kiểm tra.
- **Hoàn đôi:** kiểm tra `existsByPassengerEntitlementId` (`:121`), ràng buộc `UX_tblConcessionRefundReceipt_Entitlement` và `UX_tblConcessionRefundLine_Ticket` (V49), cùng bộ lọc `refundedVnd = 0`. Hai lần duyệt song song một hồ sơ: lần sau thua ràng buộc và bị hủy cả giao dịch (an toàn về tiền).
- **V49:** `RefundedVnd`, `RefundEffectiveFrom` được thêm trước rồi `DeletedAt`, `CreatedBy`, `UpdatedBy` được chuyển về cuối bảng; ràng buộc và chỉ mục dính các cột này được lưu và tạo lại; trigger người dùng tắt chỉ trong lúc chép. Không có chỉ mục một phần nào của `tblPassengerTicket` dựa vào `DeletedAt` (V08:111-116). Ràng buộc `CK_tblPassengerTicket_Refunded` (`0 ≤ RefundedVnd ≤ PricePaidVnd`) đúng.
- **Phân tầng:** controller → service → repository; MapStruct mapper cho phản hồi hóa đơn; `ApiResponse` và `ErrorCode.REFUND_RECEIPT_NOT_FOUND`; `ResponseMessage.REFUND_RECEIPT_SUCCESS`; không có bí mật trong mã hay log (log chỉ có id và số tiền).
- **Thư HTML:** mọi giá trị người dùng đi qua `escape`; có bản text; kênh EMAIL đi qua hàng thông báo nên tôn trọng tùy chọn kênh (`NotificationPublisherImpl.publish`).

## 4. Đề xuất bổ sung

Đây là đề xuất, không phải lỗi.

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Cửa chạy lại hoàn tiền cho hồ sơ đã duyệt mà hoàn bị bỏ qua (ví khóa, thiếu giá `PRIORITY`) | SPECS 4b R5 ("có thể chạy lại") | Một lệnh nội bộ hoặc endpoint nhân viên gọi lại `refundOnApproval` cho một hồ sơ `APPROVED` chưa có hóa đơn (dựa vào `existsByPassengerEntitlementId` đã đảm bảo không hoàn đôi) | S | Có thể; nếu không kịp thì ghi "designed, not built" trong `DELIVERY.md` |
| P2 | Vé `ISSUED` kích hoạt rất muộn, sau khi miễn giảm hết hạn (`DefaultValidityMonths`) | SPECS 4c quy tắc 2 (vé `ISSUED` hoàn 100%) | Hoàn tính theo số ngày hiệu lực của vé nằm trong thời hạn miễn giảm, hoặc ghi rõ giới hạn | M | Không; ghi hướng phát triển |
| P3 | Vé bổ sung (`SupplementOfTicketId`) và vé có khuyến mãi | SPECS 4c quy tắc 1 (so `PricePaidVnd` với giá `PRIORITY` của sản phẩm) | Vé bổ sung trả ít hơn giá sản phẩm nên chênh lệch bằng 0 và bị bỏ qua; xác nhận chủ ý | S | Có (chỉ cần một câu trong SPECS) |
| P4 | Thông báo cho nhân viên duyệt biết bao nhiêu tiền đã hoàn hoặc đã bỏ qua | SPECS 4b R5 | Đưa số hóa đơn và số vé bị bỏ qua vào phản hồi của `approve` hoặc log nhìn thấy được | S | Có |
| P5 | Test đi qua `EntitlementReviewServiceImpl.approve` thật (không gọi thẳng `refundOnApproval`) | `ConcessionRefundScenarioTest.java:85-89` gọi dịch vụ hoàn trực tiếp | Thêm một kịch bản duyệt thật kiểm tra hóa đơn, thông báo, và trường hợp M1 | S | Có |

## 5. Đối chiếu SPECS 4b và 4c

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| R1 vé tháng, `ISSUED`/`ACTIVE`, còn hiệu lực | `ConcessionRefundServiceImpl.java:184-200`, `PassengerTicketRepository.java:22-31` | TR-06, TR-07 (một phần: chỉ vé tuần và hết hạn; thiếu `CANCELLED`, vé ngày, vé lượt ở mức truy vấn) | Mã có; test thiếu; Result chưa ghi |
| R2 chênh lệch, FLOOR, giá ngày mua | `ConcessionRefundCalculator.java:18-53`, `ConcessionRefundServiceImpl.java:216-226` | TR-01, TR-05, TR-10 (calculator 14/14, service 8/8) | Khớp; Result chưa ghi |
| R3 mua sau nộp hồ sơ, hiệu lực từ lúc duyệt | `ConcessionRefundServiceImpl.java:139-140` | TR-08 (service và scenario) | Khớp; còn Q6 về múi giờ |
| R4 hoàn về ví bằng `REFUND` | `ConcessionRefundServiceImpl.java:235-252` | scenario TR-13/TR-09 | Khớp; thiếu hủy vé sau hoàn (B1) |
| R5 tự động, lỗi hoàn không chặn việc duyệt, chạy lại được | `EntitlementReviewServiceImpl.java:151`, `:116` | TR-11 (chỉ ví không `ACTIVE`) | **Lệch** (M1, Q2, Q3) |
| R6, R7 hóa đơn nội bộ | V49, `ConcessionRefundReceipt*.java`, mapper | scenario TR-12/TR-13 | Khớp; thiếu nhật ký thiết kế (M3) |
| R8 mail HTML qua đường thông báo | `NotificationDispatchServiceImpl.java:93-96`, `:116-136`, `refund-receipt.html` | `RefundReceiptMailTemplateTest` (2/2); đường gửi thật chưa có test | Khớp một phần (m2, m3) |
| R9 trang hóa đơn, bấm thông báo | `receipts/[receiptId]/page.tsx`, `notificationLink.ts` | web test (đã báo xanh; ngoài phạm vi chạy lại) | Khớp; PDF và mobile là "designed, not built" đã được chấp nhận |
| R10 mỗi vé một dòng, khóa `(ticket, entitlement)` | V49, `ConcessionRefundServiceImpl.java:121`, `:259-274` | TR-09 | Khớp; Q4 chưa trả lời |
| R12, 4c quy tắc 4-5 phần hoàn theo tháng | `PassAllocationServiceImpl.java:101-121`, `ConcessionRefundCalculator.java:60-85` | TR-02, TR-03, TR-04 (calculator và allocation scenario) | Khớp; M2 nghi ngờ lệch múi giờ |
| 4c quy tắc 6 `RefundEffectiveFrom` với vé `ISSUED` là ngày kích hoạt | `ConcessionRefundServiceImpl.java:211-212` để `NULL` | TR-04 | Lệch chữ so với spec, ý nghĩa tương đương; cần Q5 |
| R13 điều khoản trên màn mua vé | `ConcessionRefundPolicyNote.tsx`, `OrderSummary.tsx`, `PurchaseBenefitStep.tsx` | TR-15 (web test) | Khớp; m6 |
| Tương tác với `cancelTicket` | Không có | Không có | **Thiếu hẳn** (B1, Q1) |

Mã khớp phần lớn câu hành vi của SPECS 4b và 4c về công thức, bộ lọc, chống hoàn đôi, quyền xem, hóa đơn và phân bổ, và các lớp test liên quan đã chạy xanh. Mã lệch ở R5 (M1), thiếu hẳn xử lý khi hủy vé đã hoàn (B1), còn nghi ngờ múi giờ (M2), và các ô Result của `TEST.md` vẫn trống. Verdict giữ `KHÔNG KHỚP` cho đến khi B1 và M1 được sửa, các câu Q1 đến Q7 có trả lời, và Result được điền.

## Xử lý sau rà soát

Phần này do `auto-review-docs` ghi sau khi UniBot sửa mã. Mỗi dòng nêu: đã sửa (cách sửa), chấp nhận là hạn chế đã biết (lý do), hoặc câu hỏi còn mở cho người. Câu hỏi mở chưa được trả lời thay người. Trạng thái mã lấy từ việc đọc mã hiện tại, chưa chạy lại test; UniBot báo 119 test xanh sau sửa, bản chạy đầy đủ trước sửa là 1.334 test, 2 lỗi cũ không liên quan (`WalletTopUpScenarioTest.t15`, `PhysicalCardRequestScenarioTest.t4`).

| # | Kết quả | Cách xử lý hoặc lý do |
|---|---|---|
| B1 | Đã sửa | `TicketOrderServiceImpl.doCancelTicket` hoàn `PricePaidVnd − RefundedVnd` (dòng 386). Ca test mới `ConcessionRefundScenarioTest` (TR-16): ví 500.000đ, không phải 750.000đ. Docs: `docs/database/06` dòng nhật ký 17/11 về `cancelTicket`, overview chương 2 mục 2.4 bước 5, SPECS 4b "Sự thật đã đọc" và ghi chú sau rà soát. Hướng này trùng đề xuất của Q1, người chưa xác nhận (xem Q1) |
| M1 | Đã sửa | Hoàn chạy sau khi việc duyệt lưu (`EntitlementReviewServiceImpl.refundAfterCommit`, `afterCommit`), trong giao dịch riêng `REQUIRES_NEW` (`ConcessionRefundServiceImpl.refundOnApproval`, dòng 116); `RuntimeException` chỉ ghi log và `tblSystemLog`. Docs sửa: overview chương 2 (bảng 2.1, mục 2.4), chương 3 (3.1, 3.6), SPECS 4b (câu hỏi R5 và ghi chú, không đổi ô Answer). Còn thiếu: test đi qua `approve` cho nhánh lỗi bất ngờ, `TEST.md` TR-11 ghi "đạt một phần" (đúng hiện trạng) |
| M2 | Đã sửa (một phần mở, xem Q6) | `PassAllocationServiceImpl` dựng cửa sổ theo ngày Việt Nam (`LedgerBusinessDate.VIETNAM`, dòng 72, 83). Docs: chương 2 mục 2.4, chương 3 mục 3.6. Chưa đọc thấy chỗ chặn tổng trọng số bằng 0 như đề xuất của review; nay hai nơi cùng múi nên ca đó không còn do múi giờ, nhưng chưa có test riêng |
| M3 | Đã sửa | Có hàng nhật ký UNI-90 ở `docs/database/06` (hai cột; hai bảng, sequence; `cancelTicket`), `08` (cách tính cửa sổ phân bổ), `09` (mẫu thông báo `TICKET_CONCESSION_REFUND`), `03` (V50, tên nhóm và thông báo đã lưu). Docs chỉ rà, không sửa thêm. `DELIVERY.md` thuộc bước 5, chưa đụng |
| M4 | Đã sửa | `TEST.md` Phần B: TR-01 đến TR-16 có Result, TR-06, TR-07, TR-11 ghi rõ phần chưa có ca riêng. Giá trị Expected không bị sửa. Chương 3 mục 3.3 đã khớp |
| m1 | Chấp nhận, chờ người xác nhận | Mã dùng 30 ngày lịch, khớp ví dụ A của SPECS. Đã ghi quy ước vào SPECS (ghi chú sau rà soát) và overview chương 2 bảng 2.1. Không đổi mã |
| m2 | Chấp nhận là hạn chế đã biết | Mã vẫn lấy `corsAllowedOrigins().get(0)` (`NotificationDispatchServiceImpl.java:133`). Đổi cần biến cấu hình mới trong `AuthProperties`, review ghi cần người đồng ý. Đã ghi vào chương 3 mục 3.6 |
| m3 | Chấp nhận là hạn chế đã biết | `RefundReceiptMailTemplate` vẫn dùng chuỗi `replace` nối tiếp; chỉ sai nội dung khi tên nhận chứa `{{lines}}` hoặc `{{link}}`, không chèn mã vì mọi giá trị đã `escape`. Đây là sửa mã, ngoài phạm vi docs; UniBot quyết định có sửa hay không |
| m4 | Chấp nhận, chờ người xác nhận | Mốc "ngày nộp" là `CreatedAt` của hồ sơ đang duyệt. Đã ghi vào SPECS và overview chương 2 |
| m5 | Chấp nhận là hạn chế đã biết | Comment và `import` là việc sửa mã, ngoài phạm vi docs (`cell`, `escape`, `blank` vẫn chưa có comment) |
| m6 | Chấp nhận là hạn chế đã biết | `ConcessionRefundPolicyNote` vẫn hiện cho mọi đơn (`OrderSummary.tsx:230`). Sửa giao diện ngoài phạm vi docs. Chương 2 mục 2.5 mô tả khung điều khoản ở bước chọn miễn giảm và bước xác nhận, không nói hiện cho mọi đơn |
| m7 | Chấp nhận là hạn chế đã biết | `V50` vẫn cập nhật `tblNotification` bằng điều kiện `Title ~ '(FREE_\|PRIORITY_)'`. Đã có hàng nhật ký ở `docs/database/03`; hạn chế (thông báo EMAIL đã gửi bị đổi nội dung lưu) nên được nêu thêm khi giao việc |
| Q1 | Mở, chờ người | B1 đã sửa theo đề xuất (`PricePaidVnd − RefundedVnd`); người chưa xác nhận hướng này, SPECS ghi rõ như vậy |
| Q2 | Đã có câu trả lời trong SPECS | R5 trả lời "đồng ý, lỗi hoàn không chặn việc duyệt". Mã và overview nay khớp (M1). Không cần hỏi thêm |
| Q3 | Mở, chờ người | Chưa có cửa chạy lại. Docs ghi "designed, not built" (chương 2 mục 2.4 và 2.7, SPECS). Người cần chốt có làm trong P0 không, và ghi vào `DELIVERY.md` |
| Q4 | Mở, chờ người | Hai hồ sơ cùng chờ duyệt: mã không hoàn thêm vì `RefundedVnd = 0`. Chưa có câu trả lời, docs không viết nhánh này như đã chốt |
| Q5 | Mở, chờ người | `RefundEffectiveFrom` để trống với vé `ISSUED` (nghĩa là từ ngày kích hoạt). Chương 2 mục 2.3, SRS UP-CLR-11a, `docs/database/06` đã mô tả đúng như mã; SPECS 4c quy tắc 6 giữ chữ gốc, chờ người xác nhận |
| Q6 | Mở một phần, chờ người | Hoàn và cửa sổ phân bổ cùng ngày Việt Nam. `ValidFrom` của hồ sơ vẫn dùng `LocalDate.now(clock)` (UTC, `EntitlementReviewServiceImpl.java:131`). Ghi vào chương 3 mục 3.6; cần người chọn ngày chuẩn |
| Q7 | Mở, chờ người | SPECS vừa ghi "bạn xác nhận 17/11" vừa "cần bạn xác nhận" cho R14 và quy tắc chia số dư (R12). Docs mô tả Hướng 2 và số dư lớn nhất theo mã, không tự chốt |

### Cập nhật docs

| Finding | File đã đổi hoặc lý do không đổi |
|---|---|
| B1, M1, M2 | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-90-hoan-tien-mien-giam.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-90-hoan-tien-mien-giam.md`, `.vibe/UNI-90/SPECS.md` (4b) |
| M3 | Không đổi: `docs/database/06`, `08`, `09`, `03` đã có hàng nhật ký đúng |
| M4 | Không đổi: `TEST.md` đã điền (không được sửa Expected) |
| m1, m4 | Chương 2 bảng 2.1 và SPECS 4b ghi chú |
| m2, m6, m7 | Chương 3 mục 3.6 (m2); m6, m7 không đổi docs vì là việc sửa mã |
| m3, m5 | Không đổi: việc sửa mã |
| Chương 1 | Không đổi: chỉ nói bài toán, căn cứ, phạm vi |
| `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-11a | Không đổi: đã khớp mã |
| `docs/api/thu.md` | **Cũ**, không sửa tay. Mục `POST /passenger-tickets/{id}/cancel` còn viết "refunds its PricePaidVnd ... in full" vì Javadoc ở `server/src/main/java/vn/unipass/service/TicketOrderService.java:39` chưa đổi. Cần UniBot sửa Javadoc thành `PricePaidVnd − RefundedVnd`, rồi chạy `scripts/unipass.sh docs` đến `check=ok` |

## Câu trả lời của người vận hành (17/11/2026) và việc đã làm

| # | Chốt | Việc đã làm |
|---|---|---|
| Q1 | Hủy vé hoàn `PricePaidVnd − RefundedVnd` | Đã sửa và có test (`ConcessionRefundScenarioTest`) |
| Q2 | Giữ R5, hoàn trong giao dịch riêng | Đã làm (hoàn sau khi việc duyệt đã lưu, 3 lần thử) |
| Q3 | "designed, not built" cho cửa chạy lại | Ghi ở `DELIVERY.md` (bước 5) |
| Q4 | Nâng hạng hoàn tiếp phần chênh lệch mới; thấp hơn hoặc bằng không hoàn | Đã làm: vé đã hoàn vẫn được xét, giá đang chịu lấy từ dòng hoàn gần nhất, phân bổ đọc từng dòng hoàn; test TR-17, TR-18 |
| Q5 | Đồng ý ý nghĩa `NULL` của `RefundEffectiveFrom` | Ghi vào SPECS 4c, `docs/database/06` |
| Q6 | Ngày giờ Việt Nam cho cả hai | Đã sửa `ValidFrom` của hồ sơ khi duyệt |
| Q7 | R14 và R12 đã chốt | Ghi ở SPECS với ngày |
| Q8 (REVIEW-2) | Thử lại, còn lại "designed, not built" | Đã làm (3 lần thử) |

---

# Phần C - bỏ luồng hoàn và chặn mua vé tháng khi hồ sơ chờ duyệt (rà soát ngày 08/12/2026, auto-review vòng 1)

Phạm vi: `SPECS.md` mục 4e (E1 đến E8) và mục 5, `PLAN.md` C1 đến C9, `TEST.md` phần C. Phần C **thay** phần B; mọi phát hiện của phần B ở trên không còn áp dụng cho mã đã xóa.

Cách đọc: theo quy tắc của vai trò này tôi không dùng git và không chạy lệnh tìm kiếm, nên **không đọc `git diff`** mà đọc trực tiếp các tệp mã mới và sửa: `V56__drop_concession_refund.sql`, `TicketOrderServiceImpl.java`, `EntitlementServiceImpl.java`, `TicketPriceServiceImpl.java`, `EntitlementReviewServiceImpl.java`, `ErrorCode.java`, `TicketShelfPrice.java`, `ProductPicker.tsx`. **Chưa đọc:** `PassAllocationServiceImpl`, `SalesQueryServiceImpl`, `NotificationDispatchServiceImpl`, `DenyAllEntitlementService`, `BuyTicketFlow`, `PendingPassNotice`, các tệp test, `docs/`. Chưa kiểm được bằng tìm kiếm văn bản việc còn sót tham chiếu tới lớp hoặc cột đã xóa: phần backend dựa vào việc `TEST.md` ghi các test mới chạy được (nghĩa là biên dịch qua); phần frontend chưa có bằng chứng `npx tsc --noEmit`. Không có tệp nào bị sửa ngoài tệp này.

## C1. Kết luận

Sửa lại cho đúng token: **`KHÔNG KHỚP`**.

Lý do: (1) sáu ô Result của `TEST.md` phần C chưa là "Đạt": TC-11, TC-20, TC-23, TC-25, TC-27, TC-28 ghi "Chờ người chạy" (`.vibe/UNI-90/TEST.md:217`, `:228`, `:231`, `:233`, `:235`, `:236`), TC-08 là GAP-01 (`:214`); (2) 11 test lỗi trong `TicketDemoSeedScenarioTest` và `Uni95Journey*` chưa được đối chiếu với bản sạch, nên chưa thể nói chúng không do phần C (xem CM2); (3) còn một câu hỏi CRITICAL về thanh toán đơn đã đặt (QC1); (4) V56 chưa chạy trên dữ liệu thật của V49 (CM1).

Phần khớp: mọi câu hành vi chính của 4e có chỗ trong mã (bảng C5), không có Blocker.

## C2. Câu hỏi cho người

| # | Mức | Nghiệp vụ cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất |
|---|---|---|---|---|---|---|
| QC1 | CRITICAL | Khách đã **đặt** đơn có vé tháng (trạng thái `AWAITING_PAYMENT`) rồi mới nộp hồ sơ miễn giảm, sau đó bấm thanh toán: có cho thanh toán không? | SPECS 4e E2, E7: chặn ở "đặt đơn" (`createOrder`); không nói gì về `payOrder`. Mục tiêu E2: "không phát sinh ca phải hoàn" | Kiểm tra chỉ ở `TicketOrderServiceImpl.java:138` (`createOrder`); `payOrder` (`:213`) và `settleOrder` (`:332`) không gọi `hasPendingApplication`. Giá đã chốt lúc đặt (`priceLine`, `:327`) | Chấp nhận khoảng hở này (khách mua đúng giá phổ thông đã chốt trước khi nộp hồ sơ, vé giữ nguyên theo S3), hay chặn cả `payOrder` khi có hồ sơ chờ? | Không tự chọn. Nếu chặn: dùng cùng mã `ENTITLEMENT_REVIEW_PENDING` ở `payOrder` và thêm một ca test |
| QC2 | Thông tin | Hồ sơ `PENDING` thuộc **mọi** loại (cả `FREE_*` đang chờ, cả hồ sơ `FREE_ELDERLY` kèm CCCD) đều khóa vé tháng? | SPECS 4e E7 ("hồ sơ `PENDING` thuộc loại làm giá giảm hoặc miễn"); PLAN C2 "có hồ sơ `PENDING`" | `EntitlementServiceImpl.java:61` (`existsByPassengerIdAndApprovalStatus(..., "PENDING")`, không lọc theo loại) | Mã khóa theo mọi hồ sơ `PENDING`; E7 viết "loại làm giá giảm hoặc miễn", tức mọi loại hiện có. Xác nhận đây đúng là ý, không có loại nào ngoại lệ | Không cần đổi nếu đúng ý; ghi một câu vào SPECS |

## C3. Phát hiện

Kiểu: `Mã` = sửa trong mã; `Tài liệu` = sửa trong docs hoặc `TEST.md`.

| # | Mức | Trạng thái | Kiểu | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| CM1 | Major | Nghi ngờ | Mã | `server/src/main/resources/db/migration/V56__drop_concession_refund.sql:7-8`; `TEST.md:231` (TC-23) | SPECS 4e mục 5; PLAN C3.2, C9 | Thứ tự xóa đúng (thông báo, rồi mẫu, rồi hai bảng, sequence, ràng buộc, cột) và không đụng V49. Nhưng đường `delete from tblNotification` **chưa từng chạy với dòng thật**: `SchemaMigrationTest` chỉ chạy V56 trên cơ sở mới, không dựng dữ liệu V49 (TC-23 ghi rõ). Tôi chưa đọc V39 nên không xác nhận được: bảng con nào trỏ tới `tblNotification` (ví dụ lượt gửi theo kênh), hoặc trigger chống xóa trên `tblNotification`, có làm câu `delete` lỗi không. Một lỗi ở đây làm khởi động server thất bại trên cơ sở đã có thông báo hoàn | Chạy TC-23 thật: dựng một biên lai, một dòng hoàn, hai thông báo hoàn rồi chạy V56. Đọc V39 và các khóa ngoại tới `tblNotification` trước khi chấp nhận |
| CM2 | Major | Xác nhận | Tài liệu | `TEST.md` phần C (kết quả backend: 11 lỗi chưa đối chiếu) | `unipass-review`: không nói `KHỚP SPEC` khi Result thất bại hoặc trống | `TicketDemoSeedScenarioTest` và `Uni95Journey*` lỗi; chưa chạy bản sạch nên chưa biết lỗi có sẵn hay do phần C (phần C xóa cột `tblPassengerTicket` và các mẫu thông báo mà seed demo có thể dùng). Hiện không có bằng chứng nào cho một trong hai | Chạy hai lớp đó trên một bản sạch (hoặc `git stash` do người thực hiện) và ghi kết quả vào `TEST.md` mục C-IV; nếu do phần C thì sửa mã seed |
| CM3 | Major | Xác nhận | Tài liệu | `TEST.md:217`, `:228`, `:231`, `:233`, `:235`, `:236` | `unipass-review` mục 6 | Sáu ca "Chờ người chạy" (TC-11 không có ca riêng, TC-20, TC-23, TC-25, TC-27, TC-28). TC-20 (duyệt hồ sơ không còn hoàn, ví không đổi) là câu hành vi chính của 4e hành vi 1 mà chưa có test chạy | Viết ca TC-11, TC-20, TC-23, TC-25 (có thể là một kiểm tra OpenAPI hoặc `MockMvc` 404), TC-27, TC-28 rồi điền Result bằng `node scripts/test-report.mjs`. Không sửa giá trị Expected |
| Cm1 | Minor | Xác nhận | Mã | `TicketOrderServiceImpl.java:197-199` | PLAN C2 | `refuseMonthlyPassWhenReviewPending` gọi `findByProductCode` một lần cho mỗi dòng của đơn, rồi `priceLine` (`:317`) tra lại từng sản phẩm: truy vấn trong vòng lặp. Đơn tối đa vài dòng nên ảnh hưởng nhỏ. Mã sản phẩm không tồn tại hoặc không hoạt động không bị chặn ở đây mà rơi sang `priceLine` (404), hợp lý | Gom một lần `findAllByProductCodeIn` nếu repository có; không bắt buộc |
| Cm2 | Minor | Xác nhận | Mã | `EntitlementServiceImpl.java:56-64` | `unipass-spring-boot` (Service Method Logging) | `hasPendingApplication` chỉ ghi `log.info`, không gọi `systemLogService.log(...)`, trong khi hai hàm cùng lớp (`hasValidPriorityEntitlement`, `hasValidFreeEntitlement`) có ghi. Nhánh bị chặn thì đã được ghi WARN ở `TicketOrderServiceImpl.java:206` nên không mất dấu vết nghiệp vụ | Thêm một dòng `systemLogService.log` cho thống nhất, hoặc ghi lý do không cần |
| Cm3 | Minor | Xác nhận | Mã | `ProductPicker.tsx:52` | SPECS 4e E1, E6; TC-14 | Thẻ chọn ban đầu tính một lần khi dựng (`useState` khởi tạo). Nếu `shelf` đến sau (ban đầu `null`, rồi có dữ liệu), thẻ chọn vẫn là `MULTI_MONTH` dù bị khóa; nút tiếp tục bị tắt (`:145`) nên không mua nhầm, nhưng khách thấy thẻ đang được chọn mà không bấm được cho tới khi tự đổi thẻ. Cuối cùng server vẫn chặn bằng 409 | Đồng bộ lại thẻ chọn khi `shelf` đổi (nếu chọn thẻ đang bị khóa thì chuyển sang thẻ chưa khóa) |
| Cm4 | Minor | Xác nhận | Tài liệu | `TEST.md:221` (TC-15) | SPECS 4e E7 ("màn hiện đúng câu lỗi, không treo, không mất giỏ") | TC-15 ghi Đạt "ở mức hàm chọn câu lỗi"; chưa có test cho đường hiển thị lỗi 409 trong `BuyTicketFlow` (không treo, giỏ còn). Tôi chưa đọc `BuyTicketFlow` | Ghi rõ giới hạn vào kết quả TC-15 hoặc thêm ca màn hình |
| Cm5 | Nit | Xác nhận | Mã | `TicketOrderServiceImpl.java:447` | `unipass-backend` (một comment mỗi hàm) | `doCancelTicket` không có comment riêng (comment ở `:437` thuộc `cancelTicket`). Có thể có từ trước phần C | Thêm một dòng comment nếu hàm nằm trong diff |

### Đã kiểm tra, không có lỗi

- **Thứ tự kiểm tra** `createOrder`: tài khoản, rồi `FREE` (`:137`), rồi chờ duyệt (`:138`), rồi định danh và khuôn mặt (`:139`). Khớp PLAN C1 và TC-09.
- **Đơn hỗn hợp và vé ngày, tuần:** `refuseMonthlyPassWhenReviewPending` dùng `anyMatch` trên mọi dòng với `DurationUnit == "MONTH"` (`:197-199`): đơn có một vé tháng bị từ chối cả đơn, trước khi tạo dòng nào (TC-04). Đơn chỉ ngày hoặc tuần đi tiếp (TC-02, TC-03).
- **Cờ `blockedByPendingReview`:** tính trong `TicketPriceServiceImpl.java:102-111` bằng cùng điều kiện (`hasPendingApplication` và `"MONTH".equals(durationUnit)`) như `createOrder`, nên màn và server nhất quán (U-C4). Kiểu `boolean` thêm vào cuối `record` với `@Schema` bằng tiếng Anh (`TicketShelfPrice.java:18-19`).
- **`ErrorCode`:** `ENTITLEMENT_REVIEW_PENDING` là `HttpStatus.CONFLICT` (409) như spec E7 và như `ACTIVE_FREE_ENTITLEMENT_EXISTS` cùng nhóm (`ErrorCode.java:63-64`), lời báo khớp câu E1 của người vận hành. `ENTITLEMENT_PENDING_EXISTS` có đúng câu E8 (`:206`), chỉ đổi chuỗi. Bảng quy tắc chung ghi quy tắc quyền lợi là 422 nhưng spec của task này chốt 409; ghi nhận, không phải lỗi.
- **`cancelTicket`:** `amount = ticket.getPricePaidVnd()` (`TicketOrderServiceImpl.java:465`), không còn `RefundedVnd`; lời thông báo hủy chỉ còn "Đã hoàn ... vào ví" hoặc "Vé miễn phí nên không có khoản hoàn" (`:501-503`); khớp TC-21 và SPECS hành vi 3. Hoàn tiền ghi sổ cái `REFUND` và `tblPayment` loại `REFUND`, giữ nguyên.
- **`EntitlementReviewServiceImpl.approve`:** không còn phụ thuộc hoàn tiền; `ValidFrom` theo ngày Việt Nam qua `LedgerBusinessDate.of(clock.instant())` (`:154-156`), thông báo `ENTITLEMENT_REVIEWED` giữ nguyên (`:168-172`). Khớp hành vi 1 và 2 (TC-20 ở mức đọc mã; chưa có test chạy, xem CM3).
- **V56 (đọc từng dòng):** `delete from tblNotification` đi trước `delete from tblNotificationTemplate` (có khóa ngoại V39, PLAN C9); xóa `tblConcessionRefundLine` trước `tblConcessionRefundReceipt` (dòng trỏ tới biên lai); `drop sequence`; `drop constraint if exists CK_tblPassengerTicket_Refunded` trước `drop column` hai cột; dùng `if exists` nên chạy lại được. Không có mật khẩu, không đổi V49. Tệp có comment tiêu đề nêu lý do và phần giữ lại. Ba cột `DeletedAt`, `CreatedBy`, `UpdatedBy` vẫn là cột cuối vì chỉ bỏ hai cột nằm trước chúng (quy tắc V48).
- **Tiền:** không có `double` hay `float` trong các hàm mới; `long` VND ở mọi nơi tôi đọc. **Số khóa 216.585 + 83.415 = 300.000:** các tệp tôi đọc không chạm số này; `PassAllocationServiceImpl` chưa đọc, ghi nhận qua TC-22 (Đạt trong `DtiAllocationCalculatorTest`, `ClearingSchemaScenarioTest`).
- **Phân tầng, logging:** các hàm mới có đúng một comment nêu hành động và nguồn; `refuseMonthlyPassWhenReviewPending` ghi `log.warn` và `systemLogService.log` WARN (TC-01), `listShelf` ghi nhật ký; không có bí mật.

## C4. Đề xuất bổ sung

Đây là đề xuất, không phải lỗi.

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| PC1 | Khách bị khóa vé tháng khi chờ duyệt không thấy hồ sơ đã chờ bao lâu | E7: không đặt hạn chờ | Hiện số ngày đã chờ trên khung báo, để nhân viên và khách cùng thấy hồ sơ quá 03 ngày | S | Có thể; hoặc ghi "designed, not built" (đã nêu ở PLAN C8) |
| PC2 | Chức năng khách rút hồ sơ chờ (GAP-01) | E7, E8 | Đã ghi "designed, not built"; bảo đảm `DELIVERY.md` và overview nêu rõ khách bị khóa đến khi nhân viên xử lý | S | Có (chỉ ghi chú) |
| PC3 | Test chạy V56 trên dữ liệu V49 (TC-23) | PLAN C9 | Dựng dữ liệu bằng SQL trong test migration rồi kiểm tra các đối tượng đã mất, sổ cái và `tblPayment` còn nguyên | S | Có |

## C5. Đối chiếu SPECS 4e

| Câu hành vi (SPECS 4e) | Mã | Ca test | Kết quả |
|---|---|---|---|
| Hành vi 1: duyệt không còn hoàn, không biên lai, không `TICKET_CONCESSION_REFUND` | `EntitlementReviewServiceImpl.java:131-176` | TC-20, TC-26 | Mã khớp; TC-20 chưa chạy (CM3) |
| Hành vi 2: `ValidFrom` theo ngày Việt Nam, `ENTITLEMENT_REVIEWED` giữ nguyên | `EntitlementReviewServiceImpl.java:154-172` | `EntitlementReviewSeniorTest` | Khớp |
| Hành vi 3: V56 bỏ hai bảng, sequence, hai cột, ràng buộc, hai mẫu; giữ hoàn khi hủy và chia doanh thu | `V56__drop_concession_refund.sql`, `TicketOrderServiceImpl.java:465` | TC-21, TC-22, TC-23, TC-24 | Mã khớp; TC-23 chưa chạy với dữ liệu thật (CM1) |
| Hành vi 4, 5: xóa test và trang web, menu, khóa i18n | (chưa đọc các tệp frontend khác) | TC-25, TC-27, TC-28 | Chưa kiểm được bằng tìm kiếm; ba ca "Chờ người chạy" |
| Hành vi 6, E2, E6: chặn mọi vé tháng, đơn hỗn hợp bị từ chối cả đơn | `TicketOrderServiceImpl.java:138`, `:196-209` | TC-01 đến TC-07, TC-09, TC-10 | Khớp; QC1 về `payOrder` |
| E7: mở khóa khi duyệt hoặc từ chối; rút là "designed, not built" | trạng thái `PENDING` kiểm tra thẳng (`EntitlementServiceImpl.java:61`) | TC-06, TC-07; TC-08 là GAP-01 | Khớp |
| E1: khung báo chờ duyệt, bỏ khung hoàn tiền | `ProductPicker.tsx:128-135` (khung); `ConcessionRefundPolicyNote` bị xóa | TC-14, TC-16, TC-28 | Khớp; Cm3 (thẻ chọn) |
| E7/E6: cờ trên kệ, khóa chọn, khóa nút | `TicketPriceServiceImpl.java:102-111`, `ProductPicker.tsx:64-77`, `:145` | TC-12, TC-13, TC-14 | Khớp |
| E8: đổi câu `ENTITLEMENT_PENDING_EXISTS` | `ErrorCode.java:206` | (chỉ đổi chuỗi) | Khớp |
| Số khóa 216.585 + 83.415 = 300.000 không đổi | không có thay đổi trong các tệp đã đọc | TC-22 | Khớp theo `TEST.md`; chưa đọc `PassAllocationServiceImpl` |

Tóm lại: mã tôi đã đọc khớp phần lớn spec 4e và không có Blocker. Chưa thể kết luận `KHỚP SPEC` vì sáu ca chưa có kết quả, 11 test lỗi chưa đối chiếu, V56 chưa chạy trên dữ liệu thật, và QC1 chưa được trả lời. Việc xử lý theo kiểu: `Mã` (CM1 nếu test lộ lỗi, Cm1 đến Cm3, Cm5) giao UniBot sửa mã; `Tài liệu` (CM2, CM3, Cm4) giao UniBot hoặc `auto-review-docs` điền `TEST.md`.

## Cập nhật docs (phần C, auto-review-docs, 08/12/2026)

| Phát hiện | Việc làm | Tệp |
|---|---|---|
| CM2 (Tài liệu: 11 lỗi chưa đối chiếu) | Chương 3 nêu thẳng 11 lỗi máy chủ và 11 lỗi giao diện, chưa chạy trên bản sạch. Không ghi là "không liên quan". Việc chạy bản sạch còn mở cho UniBot hoặc người chạy | `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-90-hoan-tien-mien-giam.md` |
| CM3 (Tài liệu: sáu ca chờ chạy) | Chương 3 chép nguyên trạng thái: TC-11, 20, 23, 25, 27, 28 là "Chờ người chạy", TC-08 là GAP-01. Không ghi Đạt, không đổi giá trị mong đợi | cùng tệp chương 3, bảng 3.2 và mục 3.4 |
| Cm4 (Tài liệu: TC-15 ở mức hàm chọn câu lỗi) | Ghi giới hạn vào hàng TC-15 và mục 3.4 mục tiêu 4 | cùng tệp chương 3 |
| QC1, QC2 (đã trả lời ở E9) | Chương 2 mục 2.2 ghi chặn cả lúc đặt và lúc thanh toán, hồ sơ mọi loại. Chương 3 ghi TC-29 Đạt. Biên bản C1 chưa viết lại: kết luận KHÔNG KHỚP giữ nguyên | chương 2, chương 3 |
| Hành vi 1 đến 5 (bỏ luồng hoàn) | Viết lại ba trang theo hành vi mới, nêu cái bị bỏ và lý do, nguồn S1 đến S5 và tham chiếu quốc tế (Singapore, Sydney, London, Seoul) ghi rõ là tham khảo, không phải quy định Hà Nội. Giữ phần chia doanh thu 216.585 + 83.415 và Vành đai 1 | ba trang `uni-90-hoan-tien-mien-giam.md` (chương 1, 2, 3) |
| Mục 6 của SPECS | Dòng kết luận phần B đổi thành "đã rút, thay bằng phần C". Thêm kết luận phần C: KHÔNG KHỚP, kèm lý do | `.vibe/UNI-90/SPECS.md` |
| Mục lục overview | Thêm một hàng UNI-90, trạng thái "Chưa khớp spec" | `docs/overview/00-muc-luc.md` |
| `docs/api/` | Không sửa. Đã đối chiếu: `GET /refund-receipts/{id}` không còn trong `openapi.json` và `thu.md`; phản hồi 409 `ENTITLEMENT_REVIEW_PENDING` có ở đặt đơn và thanh toán; trường `blockedByPendingReview` có trong `openapi.json`. Không chạy lại `scripts/unipass.sh docs` (cần dựng máy chủ), dựa vào `check=ok` đã ghi | không có |
| Cm1, Cm2, Cm5 (Mã) | Không đụng docs. Cm2 đã thấy sửa trong `EntitlementServiceImpl.hasPendingApplication` (có `systemLogService.log`) | không có |
| Cm3 (Mã: thẻ chọn ban đầu của `ProductPicker`) | Còn nguyên trong mã (`useState` khởi tạo một lần). Chương 3 mục 3.5 ghi là giới hạn "đang chờ xử lý trong mã" | chương 3 |
| **Phát hiện mới (Mã, giao UniBot)** | `frontend/src/lib/i18n/dictionaries/vi.json` khóa `ticket.purchase.benefitPendingReviewHint` (dùng ở `PurchaseBenefitStep.tsx:110`) vẫn nói "Bạn có thể tiếp tục mua với giá phổ thông". Với vé tháng điều này sai sau quy tắc chặn (E6). Chỉ đúng với vé ngày, vé tuần. Cần chọn câu mới theo quy tắc chữ trên màn (xưng "bạn", không gạch dài). Docs đã ghi giới hạn này (chương 2 mục 2.5, chương 3 mục 3.5); không sửa docs thành mô tả hành vi sai | chương 2, chương 3 |
| Việc tiếp theo, không làm ở đây | ERD và sơ đồ lớp trong `docs/specs/db/` (sinh tự động), `DELIVERY.md`, các trang `docs/report/` nhắc hai bảng đã bỏ, báo Tuấn Anh (chủ bảng); đổi tên ba tệp overview "hoan-tien-mien-giam" cần người vận hành quyết | không có |
