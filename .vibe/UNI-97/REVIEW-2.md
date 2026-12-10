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

## Vòng 2: lát §16 đến §18 (10/12/2026)

Người rà: `auto-review-round2`, 10/12/2026. Phần này thêm vào cuối, các mục trên giữ nguyên. Tôi đọc lại mã, không dựa vào kết luận vòng 1. Không chạy test; kết quả lấy từ `TEST.md:265-279` và `server/target/surefire-reports/` (5 lớp của lát đều 0 lỗi, ví dụ `vn.unipass.service.impl.PassengerFacePhotoIdDownloadTest.txt`: 3 ca, 0 lỗi). Lát không chạm tiền nên không có số khóa.

### Điểm nhẹ: 1/3

| # | Tiêu chí | Kết quả | Một câu bằng chứng |
|---|---|---|---|
| A | Hành vi khớp Answer của chủ sở hữu (Q109 đến Q137) | Đạt | Từ chối từng phần, căn cước `PENDING` giữ nguyên, 300 ký tự, 422 khi phần không có file: `EntitlementReviewServiceImpl.java:220-260`, `:263-276`; duyệt kéo theo căn cước `PENDING`: `:157-167`; `PENDING` không chặn mua vé, `FREE_*` vẫn chặn: `TicketOrderServiceImpl.java:137`, `:183-191`; eKYC mọi luồng, người từ 60 tuổi chờ staff: `PassengerIdentityApplicationServiceImpl.java:216-220`; ảnh căn cước chỉ khi `PENDING` và có nhật ký: `PassengerFacePhotoServiceImpl.java:114-119` |
| B | Mã theo quy tắc repo, không có lỗi đúng sai hay bảo mật chỉ ra được bằng đầu vào cụ thể | Chưa đạt | Lỗi nhỏ N1: `side` do người gọi gửi được ghi nguyên vào `tblSystemLog` (`PassengerFacePhotoServiceImpl.java:118-119`, đường dẫn `PassengerFacePhotoController.java:59-61`) |
| C | Test và tài liệu trung thực | Chưa đạt | `TEST.md:233` ghi T-PN4 "Đạt" nhưng không có ca nào kiểm giá ưu tiên của hồ sơ `PRIORITY_*` `APPROVED` (N2); bảng ở `TEST.md:287-290` bị ngắt (N3) |

### Đã kiểm lại vòng 1 và đồng ý

- Các phát hiện R2, R4, R5, R7, R11 đã sửa thật: nhánh vào lại chỉ xin ảnh mặt (`EntitlementRegistrationFlow.tsx:176-183`, `:456-462`); mặt kiểm `newProof` luôn gọi `validateContact` (`PassengerEntitlementApplicationServiceImpl.java:214`, ca `newProofNeedsTheContactFields`); `onRegisterAnother` đặt `submitted` về `false` (`EntitlementRegistrationFlow.tsx:668`); nhánh `free` xóa nháp (`:161`); màn staff chỉ xin ảnh căn cước khi `passengerIdentityReviewStatus` có giá trị, mà server chỉ điền cho hồ sơ `PENDING` (`EntitlementReviewServiceImpl.java:407-412`, `EntitlementDecision.tsx:188`); `approve` lọc file đã xóa mềm (`:161-162`).
- `reject(parts)` kiểm hết trước khi ghi, trong một giao dịch (`:219-250`). Hồ sơ đã được lưu `REJECTED` trước khi gọi `identityReviewService.reject` (`:252-254`), nên `rejectApplicationsWaitingOnIdentity` không tự từ chối lại chính nó.
- Ghi `tblSystemLog` trong giao dịch chỉ đọc không hỏng: `SystemLogServiceImpl.log` dùng `REQUIRES_NEW` (`SystemLogServiceImpl.java:28`).
- `reuseFromEntitlementId`: kiểm cùng hành khách (403) và `REJECTED` (422) trước mọi ghi (`PassengerEntitlementApplicationServiceImpl.java:204`, `:431-441`). `EntitlementFacePhotoReuse` chỉ chép ảnh mặt `ACCEPTED` của hồ sơ bị từ chối (`:47-51`).
- Tên cột, bảng không bị bỏ hay đổi tên: `V58__entitlement_evidence_review.sql` chỉ thêm hai cột và một ràng buộc. `ENTITLEMENT_REVIEW_PENDING` và `blockedByPendingReview` còn đúng một chỗ trong mã: ca `TicketOrderPendingReviewScenarioTest.java:93` khẳng định trường này không còn.
- Không thấy `any`, `@ts-`, màu cố định trong các file frontend của lát.

### Phát hiện mới

| # | Mức | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| N1 | Minor | Mã | `PassengerFacePhotoServiceImpl.java:118-119` (ghi nhật ký), `:122`, `:128` (chuỗi `side` chỉ được so với `back`) | Q135 (mỗi lần tải ghi nhật ký: nhân viên, hồ sơ, mặt nào) | Nhân viên gọi `GET /entitlements/{id}/id-photo/%0Afake%20line` thì `tblSystemLog` nhận nguyên chuỗi đó (xuống dòng, độ dài tùy ý), làm nhiễu dòng nhật ký mà Q135 dùng làm bằng chứng. Mặt ảnh thật vẫn là mặt trước. Ghi nhật ký còn nằm trước bước tìm căn cước, nên lần gọi 404 cũng thành một dòng (có thể chấp nhận, nên ghi rõ) | Chuẩn hóa `side` thành `front` hoặc `back` trước khi ghi, hoặc từ chối giá trị khác bằng 404 |
| N2 | Minor | Tài liệu | `TEST.md:233` (T-PN4), `TEST.md:230` (T-PN1 "mọi nhóm"); `frontend/tests/components/tickets/BuyTicketFlow.test.tsx:105-117` | Q110, Q111 | T-PN4 nói "`PRIORITY_*` `APPROVED`: vẫn vào mua vé giá ưu tiên" và ghi Đạt theo "ca BuyTicketFlow hiện có". Ca ở dòng 105 chỉ kiểm màn "Hồ sơ ưu tiên" có nút "Chọn vé" và không gọi API đặt đơn; không có ca nào kiểm giá ưu tiên. T-PN1 ở mức màn chỉ có hồ sơ `FREE_*` `PENDING` (`BuyTicketFlow.test.tsx:190`); nhóm `PRIORITY_*` `PENDING` chỉ được phủ ở server (`T-SV1`) | Ghi T-PN4 là "chỉ kiểm vào được màn chọn vé; giá do server tính, kiểm ở `TicketShelfScenarioTest`" hoặc thêm ca |
| N3 | Nit | Tài liệu | `TEST.md:286-290` | Quy tắc "dòng Đạt phải có ca thật" | Một dòng trống ở `TEST.md:286` cắt bảng, nên T-ID1 đến T-ID3 và T-FL1 hiển thị thành chữ thường, không có tiêu đề cột. Nội dung đúng (T-ID đã có `PassengerFacePhotoIdDownloadTest` 3 ca, T-FL1 ghi "Chưa có ca tự động"), chỉ là bảng bị vỡ | Bỏ dòng trống ở 286 và 281 để thành một bảng |
| N4 | Minor | Mã | `TicketOrderServiceImpl.java:137`, `:147-160` | Q110 ("áp cho cả ba nhóm") và Q99 đến Q102 | Người từ 60 tuổi có căn cước `PENDING` và hồ sơ `FREE_ELDERLY` `PENDING` gọi tạo đơn: `requireVerifiedIdentityAndFace` ném `PERIOD_PASS_IDENTITY_REQUIRED` vì căn cước chưa `APPROVED`. Màn mua vé cũng giữ họ ở bước chờ (`PurchaseIdentityStep`). Câu Q110 "vẫn mua như thường, ba nhóm" không nhắc ngoại lệ này. Hành vi này đến từ Q99 đến Q102 và Q134 nên có thể đúng ý, nhưng spec không nói rõ | Hỏi người vận hành (không chặn): nhóm người từ 60 tuổi chờ duyệt căn cước có thuộc Q110 không. Nếu không, ghi ngoại lệ vào §4.16 |
| N5 | Nit | Tài liệu | `TEST.md:227`, `:229`, `:283`, `:290`; `SPECS.md:525`, `:537`, `:539` | Quy tắc `unipass-review` | T-DR5, T-DR7, T-RJ8, T-FL1 chưa có ca tự động. Các dòng này ghi trung thực, nên không trừ điểm C; chỉ nêu để người duyệt biết vẫn còn 4 dòng chưa là "Đạt". Nhánh phục hồi sau nộp dở (R2, một lỗi Major vòng 1) là nhánh quan trọng nhất trong số này | Thêm ca Vitest cho `EntitlementRegistrationFlow` (mở lại Confirm từ nháp, xóa nháp sau khi nộp, chỉ gửi lại ảnh khi nộp dở) nếu còn thời gian |

### Câu hỏi cho người

Không có câu CRITICAL chưa trả lời. N4 là câu hỏi mức thường, không chặn `approve 4`.

### Kết luận

Không có Blocker, không có Major. Điểm 1/3 phản ánh hai Minor và hai Nit nhỏ ở nhật ký truy cập và ghi chú test; hành vi theo Answer (A) đạt. Không chặn `approve 4`.
