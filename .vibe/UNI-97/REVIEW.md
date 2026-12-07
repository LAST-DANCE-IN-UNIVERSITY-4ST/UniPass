# REVIEW UNI-97, mục 4.15 (vòng 1, auto-review, 07/12/2026)

Phạm vi: `SPECS.md` §4.15 (Q97 đến Q106, C11 đến C14), `PLAN.md` §15 (nhất là §15.7, §15.8, §15.9), `TEST.md` §4.15, `docs/database/03-passenger-identity-entitlement.md`, `06-ticket-sales.md`, và mã chưa commit của lát này. Không chạy test. Không dùng git, nên mã được đọc trực tiếp từ file, không đọc từ diff.

## 1. Kết luận

`KHÔNG KHỚP`

Lý do (không có Blocker, không có Major):

- `TEST.md:212` (T-FE2) có ô Kết quả "Không đạt" (lỗi có từ trước, đã được người vận hành loại khỏi phạm vi, nhưng quy tắc `unipass-review` vẫn không cho `KHỚP SPEC` khi còn một ca không đạt).
- Hai câu hỏi CRITICAL Q-R1 và Q-R2 bên dưới chưa có Answer (spec im lặng về ranh giới).

Các hạng mục còn lại khớp spec khi đọc. Báo cáo chạy: 4 lớp test mới đạt (9, 3, 5, 3 ca) theo `server/target/surefire-reports/*.txt` (EntitlementReviewSeniorTest, ActivateAppQrWithoutBalanceScenarioTest, TicketOrderIdentityScenarioTest, TicketShelfScenarioTest). Mọi ô Kết quả §4.15 trong `TEST.md:193-212` đều có nội dung và có test thật đỡ, trừ T-PP4 (thiết kế) và T-SH1b (đọc mã), cả hai đã ghi rõ là không có ca tự động.

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| Q-R1 | CRITICAL (đủ điều kiện vé dài hạn) | "Ảnh khuôn mặt đã có" của vé ngày, tuần, tháng được tính là ảnh mặt trước căn cước (`PhotoStorageKey`) của căn cước `APPROVED` | `SPECS.md:303` (Q100), `SPECS.md:304` (Q101: "ảnh của căn cước `APPROVED`"), `PLAN.md:413`. Q99 đòi "ảnh khuôn mặt". Không có câu nào nói ảnh CCCD mặt trước được coi là ảnh khuôn mặt | `TicketOrderServiceImpl.java:167-169` (chỉ cần `photoStorageKey` không rỗng); entity `PassengerIdentity.java:81-82` là ảnh mặt trước CCCD, không có cột ảnh khuôn mặt; test `TicketOrderIdentityScenarioTest#approvedIdentityWithPhotoIsAccepted` đặt `PhotoStorageKey = 'seed.png'` rồi cho qua (`WalletScenarioSupport.java:230-232`) | Ảnh CCCD mặt trước có thay được ảnh khuôn mặt (`FACE_PHOTO`) cho quy tắc TRAMOC không? Nếu không, người thường (không có hồ sơ ưu tiên) không bao giờ có `FACE_PHOTO` nên không mua được vé tháng. Nếu có, ghi lại bằng văn bản | Người vận hành quyết một trong hai: (a) chấp nhận ảnh CCCD là ảnh mặt; (b) cần bước chụp ảnh khuôn mặt riêng (ngoài lát này). Tôi không chọn |
| Q-R2 | CRITICAL (đủ điều kiện, ranh giới thời gian) | Ảnh mặt trên hồ sơ ưu tiên `APPROVED` đã hết hạn (`ValidTo` đã qua) hoặc bị thu hồi còn được tính là "ảnh mặt đã có" | `SPECS.md:304` chỉ nói "hồ sơ ưu tiên `APPROVED`" | `TicketOrderServiceImpl.java:171-176` lọc `approvalStatus == APPROVED`, không xét `ValidFrom`/`ValidTo` | Hồ sơ `APPROVED` quá hạn có tính không? | Người vận hành quyết. Tôi không chọn |

## 3. Phát hiện

Không có Blocker. Không có Major.

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| D1 | Minor | Xác nhận | Mã | `EntitlementReviewServiceImpl.java:272-275`, `SystemLogServiceImpl` (`@Transactional(propagation = REQUIRES_NEW)`, dòng 28) | Q104; `PLAN.md:494` ("để trả lời hội đồng") | Dòng nhật ký "date of birth corrected" được ghi và commit ngay (giao dịch riêng) trước khi chạy tiếp `identityReviewService.approve` (dòng 278) và `saveAndFlush` hồ sơ (dòng 169, thực tế sau khi `confirmSeniorAgeAndIdentity` trả về). Nếu bước sau ném lỗi hoặc khóa lạc quan thất bại, ngày sinh được rollback nhưng nhật ký vẫn nói đã sửa. Chứng cứ trước hội đồng có thể sai | Ghi nhật ký sau khi hồ sơ đã lưu (cuối `approve`, cạnh dòng 178), hoặc ghi bằng `TransactionSynchronization.afterCommit` như `refundAfterCommit` |
| D2 | Minor | Xác nhận | Mã | `EntitlementReviewServiceImpl.java:256-257`, `263-276`; `IdentityReviewServiceImpl` (`approve` chỉ ghi `Passenger.DateOfBirth` khi đang rỗng) | Q104, `PLAN.md:493`, D28 | Ngày chuẩn lấy từ căn cước trước, hồ sơ khách sau (dòng 256). Khi nhân viên gửi đúng ngày đã lưu của căn cước (hoặc không gửi) mà `Passenger.DateOfBirth` khác, `Passenger.DateOfBirth` không được đồng bộ (khối dòng 263 không chạy). Hai nguồn ngày sinh vẫn lệch sau khi duyệt, nên thông báo `IDENTITY_REVIEWED` (tính tuổi từ `passenger.getDateOfBirth()`) có thể nói "bạn đã có thể nộp hồ sơ" trong khi hồ sơ miễn phí đã `APPROVED` | Khi `FREE_ELDERLY` được duyệt, ghi ngày sinh đã chốt vào `Passenger.DateOfBirth` nếu khác, kể cả khi không sửa. Hoặc ghi nhận rõ trong PLAN là chấp nhận lệch |
| D3 | Minor | Xác nhận | Mã | `EntitlementReviewServiceImpl.java:320-324`, `328-334`; `PassengerEntitlementMapper.java:24` | `unipass-spring-boot` (giá trị service tra cứu là tham số mapper, không gán tay sau mapper) | Mapper `ignore` trường `passengerDateOfBirth`, service sau đó gọi `response.setPassengerDateOfBirth(...)` bằng tay. Không phải tự dựng DTO từ entity nên chưa vi phạm điều cấm cứng, nhưng sai mẫu đã ghi: giá trị tra cứu phải đi vào mapper như tham số. Ngoài ra `storedDateOfBirth` chạy 1 đến 2 truy vấn cho mỗi dòng `FREE_ELDERLY` trong `listApplications` (dòng 83), nên danh sách nhiều hồ sơ có truy vấn trong vòng lặp (`unipass-backend` mục Database) | Thêm tham số `LocalDate passengerDateOfBirth` cho `toApplicationResponse` (gọi với `null` cho loại khác). Tra ngày sinh theo lô cho cả danh sách |
| D4 | Minor | Xác nhận | Mã | `TicketOrderServiceImpl.java:166` (`hasFaceOnFile`), `TicketPriceServiceImpl.java:125` (`priceKey`), `:129` (`requirePrice`), `EntitlementReviewServiceImpl.java:214-216` (`reject`, hàm bị sửa) | `unipass-backend` "One comment per function" | Hàm mới hoặc bị sửa thiếu một dòng chú thích (hành động nghiệp vụ và nguồn). `hasFaceOnFile` là nơi mang quy tắc Q101 nhưng không trích spec | Thêm một dòng chú thích mỗi hàm, trích `SPECS.md` §4.15 Q101 cho `hasFaceOnFile` |
| D5 | Minor | Xác nhận | Mã | `ErrorCode.java:203` dùng ở `EntitlementReviewServiceImpl.java:261` | `PLAN.md:492` | `ENTITLEMENT_SENIOR_ONLY` có chữ "căn cước đang chờ duyệt, mới nộp hồ sơ bằng ảnh khuôn mặt". Nhân viên bấm Duyệt cho người chưa đủ 60 tuổi nhận đúng câu này, sai ngữ cảnh (họ đang duyệt, không nộp). Không đổi mã lỗi hay trạng thái | Dùng thông điệp riêng cho nhánh nhân viên duyệt (ví dụ thêm mã mới, ghi vào `ErrorCode`), hoặc sửa câu chung. Cần người xác nhận chữ |
| D6 | Minor | Nghi ngờ | Mã | `EntitlementReviewServiceImpl.java:171-175`, `278`, `286`; `IdentityReviewServiceImpl.approve` và `reject` (gửi `IDENTITY_REVIEWED`) | Q102, D34, D35 | Duyệt hoặc từ chối `FREE_ELDERLY` làm hành khách nhận hai thông báo (căn cước và quyền ưu tiên), có thể mâu thuẫn chữ (xem D2). Chưa có test | Chạy thử và xem nội dung hai thông báo; nếu thừa, bỏ thông báo căn cước trong nhánh này |
| D7 | Minor | Xác nhận | Tài liệu | `TEST.md:208` (T-SH1b) và `TicketShelfScenarioTest.java:38` | `TEST.md` | `TEST.md` dùng T-SH1b cho dòng "đọc mã, không có test tự động", còn `@DisplayName` của test tự động `priorityRiderSeesPriorityMonthPrice` cũng đặt tên T-SH1b. Một Id hai nghĩa, khó truy vết | Đổi tên test thành T-SH1c (hoặc thêm dòng tương ứng ở `TEST.md`) |
| D8 | Minor | Xác nhận | Tài liệu | `TEST.md:202` (T-EL2) | Q105 (đã rút), D35 | Kết quả ghi "Hồ sơ `REJECTED`, căn cước bị từ chối cùng lý do" và mục đích "để hành khách nộp lại", nhưng test chỉ kiểm `identityReview.reject` được gọi (`EntitlementReviewSeniorTest.java:105-111`). Khả năng nộp lại chưa có ca nào chứng minh. Đọc mã thì đúng: `PassengerIdentityApplicationServiceImpl` chỉ chặn khi còn `PENDING` (dòng 145-147) và dùng lại hàng `REJECTED` cùng số CCCD (dòng 153-176), `openSeniorFaceReview` tạo hồ sơ mới khi không còn `PENDING` (dòng 126-153) | Ghi "đọc mã" vào Kết quả, hoặc thêm ca kịch bản (xem Đề xuất P1) |
| D9 | Minor | Xác nhận | Mã (test) | `EntitlementReviewSeniorTest.java:101`, `110`, `120`, `133` | `unipass-unit-test` ("Not internal call order", mock chỉ ở biên framework) | Các ca T-EL1 và T-EL2 khẳng định bằng `verify(identityReview).approve/reject` trên mock `IdentityReviewService`, nghĩa là kiểm tương tác nội bộ, không kiểm trạng thái căn cước thật. T-EL1 không chứng minh căn cước thành `APPROVED` | Chuyển các ca này sang kịch bản có DB, hoặc dùng kho giả để khẳng định `ReviewStatus` của căn cước |
| D10 | Nit | Xác nhận | Mã (giao diện) | `WalletPanel.tsx:128-132`, `WalletScreen.tsx:112-116` | `PLAN.md:510-517` | Câu mới chỉ nói "qua cổng metro", nhưng nhãn "Sẵn sàng đi xe" hiện ở số dư từ 8.000, trong khi xe buýt giữ tiền đến cuối tuyến và có thể cần nhiều hơn. Đã chọn phương án (a) chỉ đổi chữ nên không sai spec; chỉ ghi nhận | Không bắt buộc |
| D11 | Nit | Xác nhận | Mã | `EntitlementReviewServiceImpl.java:259` | Q104 | Ngày sinh nhân viên nhập chỉ bị chặn khi ở tương lai hoặc dưới 60; không có cận trên (ví dụ năm 1800 vẫn qua). Chỉ nhân viên có quyền `ENTITLEMENT:REVIEW` gọi được, và việc sửa có nhật ký, nên mức Nit | Giới hạn cận trên hợp lý nếu người vận hành muốn |
| D12 | Minor | Xác nhận | Mã | `EntitlementFacePhotoReuse.copyOnto` (gọi ở `EntitlementReviewServiceImpl.java:144`, `314`); `PLAN.md:459` (D32 đã rút) | Q101 | Còn nguyên rủi ro đã biết: ảnh chép từ hồ sơ `PENDING` sang hồ sơ mới có thể trở thành ảnh soát vé khi hồ sơ mới được duyệt. Đã ghi ở `PLAN.md` là không đổi trong lát này; tôi chỉ nhắc để không mất dấu. Việc `toResponse` ghi trong lúc đọc đã nằm ngoài phạm vi theo yêu cầu | Theo dõi ở lát sau |

### Những điều đã kiểm và đạt (không phải phát hiện)

- Quy tắc 60 tuổi: `Period.between(dob, today).getYears() < 60` bị từ chối, nên đúng sinh nhật 60 được duyệt, một ngày trước thì không (`EntitlementReviewServiceImpl.java:259`, test `sixtiethBirthdayTodayIsEligible` và `...TomorrowIsRefused`). Ngày duyệt là ngày Việt Nam (`LedgerBusinessDate.of`, dòng 258). Khớp CLAUDE.md "từ 60, không phải trên 60".
- Không có dòng chọn đường vòng: kiểm tuổi chạy trước mọi ghi (dòng 259 trước dòng 263), nên T-EL3 đúng: hồ sơ vẫn `PENDING`, ngày sinh cũ giữ nguyên.
- Phân quyền: `approve` và `reject` có `@PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")` (`EntitlementReviewController.java:108`, `124`) và `ensureStaff` ở service (dòng 138, 219). `GET /ticket-products/shelf` có `TICKET:PURCHASE` (`TicketProductController.java:34`) và controller chỉ gọi một hàm service, không còn repository (C11 xong).
- Quyền sở hữu thẻ ảo: `activateAppQr` vẫn gọi `requireOwner` (`PassengerFareMediumServiceImpl.java:67`) trước `activateCard`; `METRO_FLAG_FALL_VND`, `canOpenQr`, `ticketStillUsable` và `QR_PASS_NOT_FUNDED` đã bỏ (grep không còn trong `server/src`, `frontend/src`, `mobile/src`). C12 và C14 xong, đúng `PLAN.md:400`.
- Bảng giá: `findActiveForProducts` là một truy vấn, quyền ưu tiên kiểm một lần (`TicketPriceServiceImpl.java:97-101`), C13 xong; không có truy vấn theo từng sản phẩm.
- Mapper: không có `toResponse` tay dựng DTO từ entity trong các file lát này; `toResponse` ở `EntitlementReviewServiceImpl.java:308` đi qua `PassengerEntitlementMapper` (chỉ trường ngày sinh gán tay, xem D3).
- Căn cước bị từ chối vì từ chối hồ sơ `FREE_ELDERLY` chỉ khi căn cước đang `PENDING` (dòng 284-286), còn căn cước `APPROVED` giữ nguyên (test `rejectKeepsAnApprovedIdentity`). Lý do từ chối cùng giới hạn 300 ký tự ở hai nơi (`RejectEntitlementRequest` `@Size(max = 300)` và `IdentityReviewServiceImpl.reject`), nên không có lỗi sai mã do độ dài.
- Giao diện: ô ngày sinh chỉ hiện cho `FREE_ELDERLY` đang `PENDING`, chỉ gửi ngày khi khác ngày đã lưu (`EntitlementReviewPanel.tsx:187-208`, `221-224`), chữ vi/en có đủ (`vi.json:976-977`, `en.json:976-977`).

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ |
|---|---|---|---|---|
| P1 | Chưa có ca kịch bản: từ chối hồ sơ `FREE_ELDERLY` (căn cước `PENDING`) rồi hành khách nộp lại căn cước và mở hồ sơ mới thành công | Q105 đã rút, `PLAN.md:496` (D35) | Thêm một ca có DB chạy cả chuỗi, để T-EL2 nói đúng điều nó hứa | M |
| P2 | Chưa có ca cho `activateAppQr` của tài khoản không thuộc người gọi (403) và tài khoản không tồn tại (404); chỉ có ca `SUSPENDED` và mở hai lần | Q97 | Thêm hai ca vào `ActivateAppQrWithoutBalanceScenarioTest` | S |
| P3 | Chưa có test cho `POST /entitlements/{id}/approve` ở lớp HTTP: thiếu quyền `ENTITLEMENT:REVIEW` (403), body rỗng, ngày sai định dạng (400) | Q104 | Thêm ca `MockMvc` hoặc kịch bản | S |
| P4 | Hồ sơ `FREE_ELDERLY` được duyệt mà `Passenger.DateOfBirth` còn lệch căn cước (D2) | Q104, D28, D29 | Chốt một nguồn ngày sinh duy nhất và ghi vào `docs/database/03` §7 (Nhật ký thay đổi thiết kế) | S |
| P5 | Sau khi trả lời Q-R1, Q-R2, ghi nguồn văn bản TRAMOC (số hiệu, điều khoản; `SPECS.md:302` còn "chưa có") vào `docs/database/06-ticket-sales.md` §7 | Q99 | Người vận hành bổ sung số hiệu | S |

## 5. Sau khi sửa (cập nhật bước 4, auto-review-docs, 07/12/2026)

Phần này thêm sau vòng 1; nội dung mục 1 đến 4 không đổi. Trạng thái lấy từ lời UniBot và người vận hành, đối chiếu `SPECS.md` §4.15 và `TEST.md`. Tôi không chạy test và không sửa mã.

| # | Trạng thái | Ghi chú |
|---|---|---|
| Q-R1 | Đã trả lời (Q107) | Ảnh mặt trước căn cước `APPROVED` tính là ảnh khuôn mặt; giữ code `hasFaceOnFile`. Ca T-PP3 |
| Q-R2 | Đã trả lời (Q108) | Hồ sơ ưu tiên `APPROVED` chỉ tính khi `ValidTo` rỗng hoặc không trước hôm nay (giờ Việt Nam). `hasFaceOnFile` đã lọc `ValidTo`. Ca T-PP6, T-PP7 đạt |
| D1 | Rủi ro đã chấp nhận | Dòng nhật ký ngày sinh ghi qua `REQUIRES_NEW` nên còn sau khi rollback; giữ có chủ ý (thừa nhật ký an toàn hơn thiếu). Không phải lỗi |
| D2 | Rủi ro đã chấp nhận | `Passenger.DateOfBirth` không đồng bộ khi nhân viên không đổi ngày. Không phải lỗi |
| D3 | Còn mở | Không có thay đổi hay quyết định nào được báo cho mục này (mapper gán tay `passengerDateOfBirth`, truy vấn trong vòng lặp danh sách). Minor |
| D4 | Đã sửa | Thêm chú thích một dòng cho `hasFaceOnFile`, `priceKey`, `requirePrice`, `reject` |
| D5 | Đã sửa | Mã mới `ENTITLEMENT_SENIOR_UNDER_AGE` (422) dùng ở `confirmSeniorAgeAndIdentity`; `ENTITLEMENT_SENIOR_ONLY` giữ cho nhánh hành khách tự nộp. T-EL3, T-EL4, T-EL6 đã đổi sang mã mới |
| D6 | Rủi ro đã chấp nhận | Hai thông báo cho hành khách khi duyệt hoặc từ chối hồ sơ người cao tuổi. Không phải lỗi |
| D7 | Đã sửa | `TEST.md` đổi dòng "đọc mã" thành T-SH3; tên `T-SH1b` còn ở `@DisplayName` của test `priorityRiderSeesPriorityMonthPrice` (ghi nhận, không có ý nghĩa thứ hai nữa trong `TEST.md`) |
| D8 | Rủi ro đã chấp nhận | T-EL2 khẳng định cuộc gọi mock; luồng nộp lại sau từ chối chưa có ca chạy, đúng theo đọc `PassengerIdentityApplicationServiceImpl.submit` |
| D9 | Rủi ro đã chấp nhận | T-EL1, T-EL2 kiểm tương tác mock, không kiểm trạng thái căn cước thật |
| D10 | Ghi nhận (Nit) | Không đổi |
| D11 | Ghi nhận (Nit) | Không đổi |
| D12 | Rủi ro đã chấp nhận | `EntitlementFacePhotoReuse.copyOnto` có thể chép ảnh chưa duyệt từ hồ sơ `PENDING` |

Kết luận không đổi: `KHÔNG KHỚP` vì T-FE2 còn "Không đạt" (lỗi có từ trước, loại khỏi phạm vi). Không còn câu hỏi CRITICAL nào chưa trả lời.

### Cập nhật docs

| Phát hiện | Việc đã làm hoặc lý do không đổi |
|---|---|
| Q107, Q108 | Đã có trong `SPECS.md` §4.15; thêm dòng trace ở §6.6. Overview: `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-30-don-ve-thanh-toan.md` mục 2.6 |
| Q97, Q98 (hành vi đã sửa ở mã) | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-28-the-va-qr.md` mục 2.7 |
| D5, Q104 đến Q106, D1, D2, D6, D8, D9, D12 | `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-102-cap-nhat-mien-giam.md` mục 2.6 (rủi ro đã chấp nhận ghi riêng, không gọi là lỗi) |
| Trace và kết quả test | `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-30-don-ve-thanh-toan.md` mục 3.7 (bảng ca và bảng tham chiếu mã) |
| D4, D7 | Chú thích mã và tên ca test: không có trang overview nào cần đổi |
| D3, D10, D11 | Không đổi docs (chưa sửa mã hoặc không ảnh hưởng mô tả) |
| `docs/api/` | Không sửa tay (đã xuất lại, `check=ok`). Đã hết lệch (07/12/2026, sau REVIEW-2 N2, N3): chú thích `@Operation`, `@ApiResponses` của lệnh duyệt đã ghi 422 `ENTITLEMENT_SENIOR_UNDER_AGE` và `docs/api/` xuất lại `check=ok`; dòng 1092 là nhánh hành khách tự nộp nên đúng `ENTITLEMENT_SENIOR_ONLY` |
