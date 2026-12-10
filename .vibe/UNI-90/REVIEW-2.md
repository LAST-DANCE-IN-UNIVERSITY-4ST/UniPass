# REVIEW-2 UNI-90 phần C (auto-review-round2, 08/12/2026)

Phạm vi: phần C, bỏ luồng hoàn chênh lệch và chặn mua vé tháng khi hồ sơ chờ duyệt (`SPECS.md` mục 4e, E1 đến E9). Phần B (hoàn chênh lệch) đã bị rút, nên bản REVIEW-2 cũ về phần B bị thay bằng bản này.

Đã đọc độc lập: `SPECS.md:248-329`, `PLAN.md:301-380`, `TEST.md:199-256`, `REVIEW.md:148-238` (phần C, kể cả "Cập nhật docs"), ba trang overview `uni-90-hoan-tien-mien-giam.md`, mã `TicketOrderServiceImpl`, `EntitlementServiceImpl`, `TicketPriceServiceImpl`, `V56__drop_concession_refund.sql`, `ProductPicker.tsx`, `PurchaseBenefitStep.tsx`, `EntitlementApplyForm.tsx`, `docs/api/`, và kết quả có sẵn trong `server/target/surefire-reports/`. Không chạy test, không sửa tệp nào ngoài tệp này.

## 1. Điểm (tham khảo, không chặn `approve 4`)

**Tổng: 1/3**

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của `REVIEW.md` đã sửa hoặc có câu trả lời của người | Chưa đạt | Không có Blocker. QC1 (CRITICAL) đã có câu trả lời E9 (`SPECS.md:297`) và mã đã chặn `payOrder` (`TicketOrderServiceImpl.java:244`); Cm2, Cm3 đã sửa (`EntitlementServiceImpl.java:63`, `ProductPicker.tsx:52-54`). Nhưng ba Major còn mở: CM1 (V56 chưa chạy trên dữ liệu V49, `TEST.md:231`), CM2 (11 lỗi chưa đối chiếu bản sạch, `SPECS.md:325`), CM3 (6 ca "Chờ người chạy", `TEST.md:217`, `:228`, `:231`, `:233`, `:235`, `:236`). Không có câu trả lời của người cho ba mục này |
| 2 | Mỗi câu hành vi của SPECS có mã và hàng TEST.md đạt | Chưa đạt | Hành vi 1 (duyệt không còn hoàn): có mã `EntitlementReviewServiceImpl`, TC-20 chờ chạy (`TEST.md:228`). Hành vi 3 (V56): TC-23 chưa chạy với dữ liệu thật (`TEST.md:231`). Hành vi 5 (xóa trang, menu, khung hoàn): TC-25, TC-27, TC-28 chỉ kiểm tĩnh (`TEST.md:233`, `:235`, `:236`). S3 (vé cũ giữ nguyên): TC-11 chưa có ca (`TEST.md:217`). Phần chặn mua E2, E6, E7, E9 thì đạt: TC-01 đến TC-07, TC-09, TC-10, TC-12 đến TC-16, TC-29 (`TEST.md:207-224`), và `TicketOrderPendingReviewScenarioTest` 11 ca, 0 lỗi, 1 bỏ qua GAP-01 (`server/target/surefire-reports/vn.unipass.wallet.TicketOrderPendingReviewScenarioTest.txt`) |
| 3 | `docs/overview/`, mục 6 của `SPECS.md`, `docs/api/` khớp mã | Đạt | Overview chương 3 chép đúng trạng thái 19 đạt, 1 chưa xây, 6 chờ (`docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-90-hoan-tien-mien-giam.md:73`), có TC-29 Đạt (`:69`); chương 2 nêu chặn cả lúc thanh toán (`docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-90-hoan-tien-mien-giam.md:31`, `:50`). Mục 6 SPECS ghi KHÔNG KHỚP đúng lý do (`SPECS.md:319-325`). `docs/api/thu.md:432`, `:492` có 409 `ENTITLEMENT_REVIEW_PENDING` ở đặt đơn và thanh toán, khớp `TicketOrderController.java:45`, `:75`; `openapi.json` có `blockedByPendingReview`, không còn `refund-receipts`. `server/src`, `frontend/src`, `mobile/src` không còn tham chiếu `ConcessionRefund`, `RefundedVnd`, `TICKET_CONCESSION_REFUND` (ngoài V49, V56, `SchemaMigrationTest.java:108`). Giới hạn: `docs/specs/db/` chưa khớp, xem N2 (ngoài ba tài liệu của tiêu chí này) |

Không có Blocker, Major hay câu hỏi CRITICAL mới chưa trả lời (mục 3), nên điểm này không chặn `approve 4`. Ba Major của vòng 1 vẫn là việc phải làm trước khi ghi `KHỚP SPEC` (mục 4).

## 2. Kiểm tra lại kết luận vòng 1

- **Mã khớp spec 4e: xác nhận.** `createOrder` kiểm tra `FREE` trước, chờ duyệt sau, rồi định danh (`TicketOrderServiceImpl.java:137-139`). Chặn theo `anyMatch` `DurationUnit == "MONTH"` nên đơn hỗn hợp bị từ chối cả đơn (`:196-201`), vé ngày, tuần không bị chặn. `payOrder` gọi cùng hàm chung trước bước PIN (`:244`, `:204-224`), khớp E9. Cờ `blockedByPendingReview` dùng cùng điều kiện (`TicketPriceServiceImpl.java:102-111`). `ErrorCode` 409 đúng câu E1, E8 (`ErrorCode.java:64`, `:206`). Màn nộp hồ sơ có ghi chú "không tự hủy được" đúng E8 (`EntitlementApplyForm.tsx:977`).
- **QC1, QC2 (vòng 1): đã đóng** bằng E9 (`SPECS.md:297`): chặn cả `payOrder`, hồ sơ mọi loại. `hasPendingApplication` không lọc loại (`EntitlementServiceImpl.java:61`), đúng câu trả lời. `REVIEW.md` chưa ghi lại việc đóng này (`REVIEW.md:162-167` vẫn để QC1 là CRITICAL): lệch văn bản, xem N3.
- **Cm3 (thẻ chọn bị khóa): đã sửa.** `effective` đổi sang thẻ chưa khóa khi thẻ đang chọn bị khóa (`ProductPicker.tsx:52-54`). Câu cảnh báo cũ `benefitPendingReviewHint` đã nói vé tháng tạm khóa (`PurchaseBenefitStep.tsx:111-115`, `vi.json:1442`).
- **CM2 (11 lỗi): chưa chứng minh, nhưng bằng chứng tĩnh nghiêng về "không do task".** `TicketDemoSeedScenarioTest` lỗi nạp context vì `AppException "Vé ngày, vé tuần và vé tháng cần căn cước đã xác thực và ảnh khuôn mặt"` (`server/target/surefire-reports/vn.unipass.wallet.TicketDemoSeedScenarioTest.txt`, dòng "Caused by"). Hàm `requireVerifiedIdentityAndFace` đã có trong `HEAD` (commit d7bfa46 của UNI-97) và không có tệp seed nào bị task sửa. `Uni95Journey*` là test bộ lập tuyến, báo lệch số phút giữa planner và enumeration (`Uni95JourneyOracleTest.txt`), không chạm hoàn tiền, tệp test sửa lần cuối 17/11/2026. Đây là suy luận từ mã, **chưa phải** kết quả chạy trên HEAD sạch. 11 lỗi frontend chưa kiểm được trong lượt này.

## 3. Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Kiểu | Vị trí | Tình huống | Cách sửa |
|---|---|---|---|---|---|
| N1 | Minor | Mã | `TicketOrderServiceImpl.java:244` (`payOrder`), so với `:256` (`idempotencyService.execute`) | Kiểm tra chờ duyệt chạy **trước** `idempotencyService.execute` và trước kiểm tra trạng thái đơn ở `settleOrder` (`:352`). Khách đã trả thành công một đơn có vé tháng, mất phản hồi, trong lúc đó nộp hồ sơ miễn giảm, rồi gửi lại cùng khóa: nhận 409 `ENTITLEMENT_REVIEW_PENDING` thay vì phản hồi 200 đã lưu; thanh toán lại đơn đã `PAID` cũng nhận 409 này thay vì `TICKET_ORDER_NOT_PAYABLE`. Tiền không sai (không trừ thêm), chỉ lệch mã lỗi và việc phát lại. Cùng dạng ở `createOrder` (`:138` đứng trước idempotency) | Chỉ chặn khi đơn còn `AWAITING_PAYMENT`, hoặc kiểm tra sau khi idempotency không phát lại. Thêm một ca test gửi lại cùng khóa sau khi nộp hồ sơ. Spec E9 không nói thứ tự này, cần người xác nhận |
| N2 | Minor | Tài liệu | `docs/specs/db/db.describe.md`, `db.uc.json`, `docs/specs/db/modules/*m1-tuan-anh*`, `*m1a-tuan-anh-thu*` (ví dụ `docs/specs/db/modules/mermaid/erd-m1-tuan-anh/erd-m1-tuan-anh.mmd`, 16 chỗ nhắc `ConcessionRefund`) | ERD và sơ đồ lớp vẫn vẽ hai bảng và hai cột đã bị V56 bỏ. `PLAN.md:367` (C7) đã nêu việc này, `REVIEW.md:236` ghi là "việc tiếp theo". Người đọc ERD thấy bảng không còn trong database | Sinh lại ERD và sơ đồ lớp (tệp sinh tự động) rồi stage; nếu chưa làm được thì ghi vào `DELIVERY.md` là việc còn nợ |
| N3 | Minor | Tài liệu | `SPECS.md:311` và `REVIEW.md:162-167` | Tiêu đề mục 6 vẫn ghi "để trống đến bước 4" dù mục đã có kết luận. QC1, QC2 ở `REVIEW.md` vẫn ghi chưa trả lời dù E9 đã trả lời; đọc `REVIEW.md` một mình sẽ tưởng còn câu hỏi mở | Thêm dòng "đã trả lời ở SPECS E9, 08/12/2026" vào QC1, QC2. Không đổi nội dung spec |
| N4 | Nit | Mã | `EntitlementServiceImpl.java:63`, `TicketPriceServiceImpl.java:102-103` | `listShelf` gọi `hasPendingApplication` mỗi lần mở kệ vé, hàm này ghi một dòng `tblSystemLog` INFO mỗi lần: nhật ký nghiệp vụ tăng theo số lần xem kệ, không theo hành động của người. Không sai nghiệp vụ | Cân nhắc DEBUG hoặc bỏ dòng ghi cho hàm chỉ đọc này |

Không có Blocker hay Major mới.

## 4. Việc còn lại trước khi ghi `KHỚP SPEC` (từ vòng 1, chưa xong)

1. **CM3, CM1:** viết hoặc chạy TC-11, TC-20, TC-23 (dựng dữ liệu V49 bằng SQL rồi chạy V56, nhất là `delete from tblNotification` ở `V56__drop_concession_refund.sql:7-8`), TC-25, TC-27, TC-28; điền Result bằng `node scripts/test-report.mjs`. Không sửa giá trị Expected.
2. **CM2:** chạy `TicketDemoSeedScenarioTest`, `Uni95Journey*` và 11 test frontend trên HEAD sạch (người chạy; vai trò này không được chạy), rồi ghi vào `TEST.md` C-IV.
3. N2, N3 (tài liệu).

Số khóa 216.585 + 83.415 = 300.000 giữ nguyên (TC-22 Đạt, `TEST.md:229`); `cancelTicket` hoàn `PricePaidVnd`, TC-21 Đạt (`TicketCancelScenarioTest`, 8 ca, 0 lỗi).

## Câu hỏi cho người

Không có câu hỏi CRITICAL chưa trả lời. Một câu thông tin, không chặn (N1): khi đơn vé tháng đã `PAID` mà khách gửi lại thanh toán sau khi nộp hồ sơ, muốn trả lại phản hồi đã lưu (phát lại) hay 409 `ENTITLEMENT_REVIEW_PENDING`? Đề xuất: phát lại phản hồi đã lưu.
