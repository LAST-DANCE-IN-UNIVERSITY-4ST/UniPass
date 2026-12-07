# REVIEW-2 UNI-97, mục 4.15 (vòng 2, auto-review-round2, 07/12/2026)

Phạm vi: `SPECS.md` §4.15 và §6.6, `PLAN.md` §15, `TEST.md:187-214`, `REVIEW.md` (vòng 1 và "Sau khi sửa"), mã chưa commit của lát. Không chạy test, không sửa mã hay tài liệu. Không đọc lại báo cáo surefire; kết quả test lấy từ `TEST.md` và đọc nội dung các ca.

## Điểm: 2/3 (chỉ để tham khảo, không chặn `approve 4`)

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mã khớp câu trả lời Q97 đến Q108 | Chưa đạt | Server khớp (`PassengerFareMediumServiceImpl.java:61-68`, `TicketOrderServiceImpl.java:141-176`, `EntitlementReviewServiceImpl.java:249-285`). Web còn khóa mở QR theo số dư: `frontend/src/features/card/lib/qrPassGate.ts:15-18`, `MyCardPanel.tsx:349-361,491`, trái Q97 (`SPECS.md:300`), xem N1 |
| 2 | Test đỡ mọi hàng TEST.md bằng khẳng định hành vi thật, có nguồn kỳ vọng | Đạt | `ActivateAppQrWithoutBalanceScenarioTest.java:40-71` (DB thật, đếm thẻ `ACTIVE`), `TicketShelfScenarioTest.java:19-50`. Hai ca dùng mock (T-EL1, T-EL2) đã được người phụ trách chấp nhận (D8, D9). T-PP4, T-SH3 ghi rõ không có ca tự động |
| 3 | Tài liệu (SPECS §6, overview, docs/api) khớp mã | Chưa đạt trên giấy, xem ghi chú | Mã và `docs/api/do.md:741` đã khớp (`ENTITLEMENT_SENIOR_UNDER_AGE`; `do.md:1092` là nhánh hành khách, đúng `ENTITLEMENT_SENIOR_ONLY`). Nhưng `SPECS.md:454` và `REVIEW.md:96` vẫn ghi "còn lệch", và overview nói mở QR "kể cả số dư 0" (`uni-28-the-va-qr.md:77`) trong khi web khóa (N1) |

Ghi chú tiêu chí 3: tôi chấm 2/3 theo hướng tiêu chí 3 đạt về `docs/api/` nhưng lệch về overview do N1. Nếu người phụ trách coi N1 là việc ngoài phạm vi thì tiêu chí 1 vẫn Chưa đạt, tiêu chí 3 Đạt, tổng vẫn không đổi. Tổng tính: tiêu chí 1 Chưa đạt, tiêu chí 2 Đạt, tiêu chí 3 Đạt (chỉ còn hai ghi chú lỗi thời N2, N3 là Tài liệu), nên 2/3.

## Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| N1 | Major | Mã | `frontend/src/features/card/lib/qrPassGate.ts:15-18`; `frontend/src/features/card/components/MyCardPanel.tsx:349-366,479-511`; `PLAN.md` §15 không nhắc `qrPassGate` | Q97 (`SPECS.md:300`: "không kiểm số dư khi mở QR, mở được khi có ví đang hoạt động"); Q98 | Máy chủ đã bỏ kiểm số dư, nhưng web vẫn tính `kind = "locked"` khi không vé, không quyền miễn phí và số dư dưới 8.000, rồi không gọi `activateAppQr` (`unlocked` sai, dòng 361) và hiện màn khóa (dòng 491). Người có ví 0 đồng không mở được QR trên web, ngược Q97, T-QR1 và overview `uni-28:77`. Chưa kiểm mobile (không thấy dùng `qrPassGate` ở mobile) | Bỏ nhánh số dư khỏi `qrPassKind` (giữ `METRO_FLAG_FALL_VND` chỉ cho nhãn "Sẵn sàng đi xe" ở `WalletPanel.tsx:125-131`). Hoặc người vận hành xác nhận web cố ý giữ cổng; nếu vậy sửa Q97 và overview. Cần xác nhận trước vì là hành vi hiện ra màn |
| N2 | Minor | Tài liệu | `SPECS.md:454`, `REVIEW.md:96` | Q104 | Cả hai ghi `docs/api/do.md` và chú thích `@Operation` còn `ENTITLEMENT_SENIOR_ONLY` cho lệnh duyệt. Mã nay đã sửa: `EntitlementReviewController.java:101`, `do.md:741` ghi `ENTITLEMENT_SENIOR_UNDER_AGE`. Mô tả lỗi thời, gây hiểu nhầm là còn lệch | Xóa đoạn "Còn mở" ở `SPECS.md:454`, ghi đã khớp |
| N3 | Minor | Tài liệu | `docs/api/do.md` (lệnh duyệt) và `EntitlementReviewController.java:104-106` | Q104 | Danh sách `@ApiResponse` của `approve` không có 422 `ENTITLEMENT_SENIOR_UNDER_AGE` (chỉ 200, 404, 409), nên bảng lỗi trong `docs/api/` không liệt kê lỗi mới dù mô tả có nói | Thêm `@ApiResponse` 422 vào chú thích rồi xuất lại `docs/api/` |
| N4 | Nit | Tài liệu | `TEST.md:209` và `TicketShelfScenarioTest.java:37` | `TEST.md` | `@DisplayName` ca ưu tiên là T-SH1c, còn `TEST.md` chỉ có T-SH1 (nêu cả hai tên hàm); `REVIEW.md:77` vẫn nói T-SH1b. Id không truy vết khớp | Ghi "T-SH1c" vào `TEST.md` hoặc đổi tên ca |
| N5 | Nit | Mã (test) | `ActivateAppQrWithoutBalanceScenarioTest` | Q97 | Không có ca người gọi không phải chủ tài khoản (403) hay tài khoản không tồn tại, nhánh `requireOwner` giữ nguyên (đã nêu P2 vòng 1, chưa làm) | Thêm hai ca nhỏ nếu còn thời gian |

## Câu hỏi cho người

| # | Mức | Câu hỏi |
|---|---|---|
| H1 | CRITICAL (hành vi thấy trên màn, liên quan tiền tối thiểu) | N1: Web có phải mở QR cho ví số dư 0 như Q97, hay muốn giữ cổng 8.000 đồng ở giao diện? Hai nguồn đang lệch nhau (spec và overview nói mở, web khóa). Tôi không chọn. Câu này chưa có Answer nên theo quy tắc là chờ người vận hành |

## Đã kiểm lại vòng 1, đồng ý

- Server: `activateAppQr` không còn `canOpenQr`, `METRO_FLAG_FALL_VND`, `QR_PASS_NOT_FUNDED` (grep trong `server/src`, `docs/api` không còn).
- Q108: `hasFaceOnFile` lọc `ValidTo == null || !ValidTo.isBefore(today)`, ngày giờ Việt Nam (`TicketOrderServiceImpl.java:167-176`), đúng "hết hạn hôm nay vẫn tính".
- Q104, Q102: tuổi kiểm trước mọi ghi, đúng "từ 60" (`EntitlementReviewServiceImpl.java:258-263`).
- D1, D2, D6, D8, D9, D12 là rủi ro đã chấp nhận; D3 vẫn mở (Minor), tôi không nâng mức.
