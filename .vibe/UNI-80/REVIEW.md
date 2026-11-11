# REVIEW UNI-80 (vòng 1, auto-review)

## 1. Kết luận

`KHÔNG KHỚP`

Lý do: `TEST.md` còn ô Result chưa có kết quả (T22 "Chưa có ca", S15 "Chưa test", S10 và S12 chưa chụp lại), có 3 Major đang mở và 3 câu hỏi CRITICAL chưa có Answer. Không thấy Blocker. Số khoá (8.595 / 18.625 / 4.000 / 216.585 + 83.415) không bị đổi: UNI-80 không đụng calculator giá; hồi quy ghi ở `TEST.md:89-96`.

Đã đọc: `.vibe/UNI-80/PLAN.md`, `TEST.md`, `SPECS.md` mục 4 (19 Answer), `unipass-review/SKILL.md`, và mã backend (`LedgerCategory`, `LedgerCategoryRules`, `TopUpChannel`, `RideHistoryFilter`, `TopUpReturnResponse`, `WalletServiceImpl`, `RideHistoryServiceImpl`, `TopUpPaymentServiceImpl`, `RideJdbcRepository.historyWhere`, `RideController`, `ZaloPayCallbackController`, `application.properties`, `docker-compose.yml`, `scripts/init-env.mjs`) và mã frontend (`ticketGrouping`, `rideFilter`, `topUpReceiptPdf`, `TopUpResultPanel`, `TopUpReceipt`, `WalletTopUpForm`, `PassengerHome`). Không chạy test, không đọc `.env`.

Phạm vi bị giới hạn: `SPECS.md` quá lớn để đọc hết một lượt, tôi chỉ đọc mục 4 và 5. Chưa đọc kỹ `RideHistoryList`, `WalletLedgerList`, `MyTicketsList`, `TicketsScreen`, `MyCardPanel`, `PublishedTimetable`, `RouteExplorer`, `PageHero`, `navConfig` và ba trang `docs/overview/` của UNI-80. Các file này chưa được review, không phải đã sạch.

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Lời gọi `createOrder` ra cổng vẫn nằm trong giao dịch DB của `createTopUp` | `SPECS.md` Q16: "A, đồng ý từng mục đề xuất", trong đó có mục "tách lời gọi mạng ra ngoài giao dịch DB"; `PLAN.md:36` ghi "Còn làm: tách lời gọi `createOrder`" | `TopUpPaymentServiceImpl.java:98` (`@Transactional`), `:112`, `:167`; `PLAN.md:89` (mục 5) tự bỏ việc này | Giữ như hiện tại (ghi nhận là chưa làm một mục của Q16) hay làm đúng Q16? Người đã duyệt từng mục, nên không phải agent tự bỏ | Không chọn thay. Nêu rõ hai hướng: (a) làm đúng Q16, (b) bỏ mục này với lý do ghi vào Answer |
| R2 | CRITICAL | Biên lai (màn hình và PDF) in dòng "Phí giao dịch: Miễn phí" | Không có câu nào trong `SPECS.md` hay `docs/database/` nói phí nạp tiền bằng 0 | `topUpReceiptPdf.ts:131`, `TopUpReceipt.tsx:116` | Dòng này có được in không? Nếu in, nguồn là gì? | Bỏ dòng hoặc bổ sung Answer có nguồn. Đây là câu khẳng định về tiền trên chứng từ |
| R3 | CRITICAL | "Số dư sau giao dịch" và "Thời gian" trên biên lai nạp qua cổng lấy từ số dư hiện tại | Q13 chỉ nói "nút Tải biên lai cho giao dịch nạp thành công"; không nói số dư sau giao dịch lấy ở đâu | `TopUpResultPanel.tsx:42-46` (lấy `getWalletBalance` mới nhất), `TopUpReceipt.tsx:63` (`paidAt: posted.updatedAt`, `balanceAfterVnd: posted.balanceVnd`) | Biên lai là của dòng sổ cái TOPUP đó (số dư tại thời điểm đó) hay của số dư hiện tại? | Lấy `balanceAfterVnd` và thời điểm từ dòng sổ cái TOPUP của giao dịch; nếu không có thì bỏ hai dòng đó |
| R4 | CRITICAL | PLAN G1-G12 đều là "giả định cần xác nhận" (`PLAN.md:5-7`). Trong đó G2 (phân nhóm sổ cái), G5, G6, G7 (cộng ví, rò rỉ dữ liệu, giới hạn tốc độ) chạm tiền và quyền. `SPECS.md` chỉ có Answer Q1-Q19, tôi không thấy chỗ ghi người đã xác nhận từng G | `PLAN.md:9-22` | `LedgerCategoryRules.java:27-37`, `TopUpPaymentServiceImpl.java:199-225` | Người đã xác nhận G1-G12 ở bước 2 chưa? Nếu có, ghi vào `PLAN.md` hoặc `SESSION.md` để review có căn cứ | Ghi lại câu trả lời, nguyên văn |

## 3. Phát hiện

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | Mã | `scripts/init-env.mjs:60-61`; `application.properties:146-154`; `docker-compose.yml:72-81` | `PLAN.md:39` ("Để trống `ZALOPAY_KEY1`, `ZALOPAY_KEY2`... bỏ giá trị mặc định sau dấu `:`"); `unipass-backend.md` mục Secrets and config | `init-env.mjs` vẫn ghi sẵn giá trị key1 và key2 vào `.env` sinh ra. `application.properties` và `docker-compose.yml` vẫn có fallback sau dấu `:` (`:false`, URL, `:15`). Việc đã cam kết trong PLAN không làm và không nằm ở `PLAN.md` mục 5 | Để trống `ZALOPAY_KEY1/2` trong `init-env.mjs`, ghi cách lấy từ FAQ ZaloPay; bỏ fallback ở `application.properties` và `docker-compose.yml`; `.env.example` dán tay theo khối đã hứa. Nếu giữ giá trị sandbox công khai thì cần Answer của người |
| F2 | Major | Xác nhận | Mã | `TopUpResultPanel.tsx:42-46, 202`; `TopUpReceipt.tsx:63` | Q13, G6 | Khách nạp 100.000 đ, sau đó trước khi bấm "Xem biên lai" có một lượt `FARE_HOLD` hoặc nạp thêm. `loadBalance` lấy số dư mới nhất nên biên lai in "Số dư sau giao dịch" sai và thời gian là `updatedAt` của số dư, không phải lúc nạp. Biên lai là chứng từ tiền | Xem R3. Lấy từ dòng sổ cái TOPUP của đơn |
| F3 | Major | Xác nhận | Mã | `TopUpPaymentServiceImpl.java:98, 167` | Q16 | Một lời gọi HTTP ra ZaloPay giữ một kết nối DB và giao dịch mở suốt thời gian chờ. Cổng chậm hoặc treo thì cạn pool (đã thấy "too many clients" ở `TEST.md:83` cho lý do khác). Nếu cổng nhận đơn rồi commit DB lỗi thì có đơn mồ côi ở cổng | Xem R1 |
| F4 | Minor | Xác nhận | Mã | `TopUpPaymentServiceImpl.java:213-225` | G7 | `queryWindowOpen` đã ghi thời điểm trước khi gọi cổng. Nếu `refreshFromGateway` ném lỗi thì cửa 2 giây vẫn bị tính, lần bấm "Kiểm tra lại" kế trong 2 giây nhận trạng thái cũ mà không hỏi cổng. Dọn map chạy `removeIf` toàn bộ mỗi lượt gọi công khai (O(n)) | Ghi thời điểm sau khi gọi thành công; dọn map định kỳ hoặc theo kích thước |
| F5 | Minor | Nghi ngờ | Mã | `TopUpReturnResponse.java:121`, `TopUpPaymentServiceImpl.java:140-141` | G6 ("không trả `paymentId`") | `appTransId` có dạng `yyMMdd_<paymentId không dấu gạch>`, nên phản hồi công khai chứa `paymentId` trong thực tế. Người gọi đã phải biết `appTransId` mới gọi được, nên chưa có rò rỉ mới; nhưng G6 nói "không trả paymentId" chỉ đúng theo tên trường. Xác nhận nếu: `appTransId` đến từ nguồn khác ngoài chính chủ (log, URL chia sẻ) | Ghi rõ trong tài liệu API, hoặc tạo `appTransId` không chứa `paymentId` (đụng định dạng đã gửi cổng, cần hỏi) |
| F6 | Minor | Xác nhận | Mã | `ticketGrouping.ts:15-18` | G8 ("`ACTIVE` hoặc `ISSUED` mà `validTo` rỗng hoặc chưa qua") | Chỉ vé `ACTIVE` mới bị xét `validTo`. Vé `ISSUED` có `validTo` đã qua vẫn xếp "Đang dùng" kèm đếm ngược "Đã hết hạn" | Áp kiểm `validTo` cho cả `ISSUED`; thêm ca vào `ticketGrouping.test.ts` |
| F7 | Minor | Xác nhận | Mã | `RideJdbcRepository.java:188-192` | G3 | `ModeId = 2` là số cứng cho Metro; `BUS` là `ModeId <> 2` nên gồm cả mọi phương thức khác. Đổi mã mode hay thêm mode thứ ba (xe du lịch) sẽ lọc sai mà không báo | Truyền `ModeId` từ enum hoặc hằng số có tên; xin Answer nếu cần giữ nghĩa "BUS = mọi thứ không phải metro" |
| F8 | Minor | Nghi ngờ | Mã | `RideJdbcRepository.java:21` | `unipass-backend.md`: repository không được import dto | `repository` import `dto.response.allocation.RouteUsage`. Tôi không chạy git nên không biết dòng này có thuộc UNI-80 hay có từ trước. `RideHistoryFilter` đã được đặt đúng chỗ ở `domain/ride` (`PLAN.md:92`) | Xác nhận bằng `git blame`; nếu có từ trước, ghi nhận ngoài phạm vi |
| F9 | Minor | Xác nhận | Mã | `WalletServiceImpl.java:195-198`, `RideHistoryServiceImpl.java:103-105, 111-115` | `unipass-backend.md` (mỗi nhánh cảnh báo vào `tblSystemLog`) | Nhánh 400 (`from` > `to`, độ dài `q`) chỉ ghi `log.warn`, không ghi `tblSystemLog`. Nhánh không tìm thấy ví thì có ghi | Gọi `systemLogService.log(..."WARN"...)` ở các nhánh này |
| F10 | Minor | Xác nhận | Mã | `TopUpResultPanel.tsx:42-46, 67` | Q6, Q13 | Nếu `loadBalance` ném lỗi sau khi trạng thái là `SUCCEEDED`, lỗi bị đặt vào `error` nhưng khối `error && !result` (dòng 109) không hiện vì `result` đã có. Khách thấy "thành công" nhưng không có nút biên lai, không biết vì sao. Ngoài ra nếu người đăng nhập khác chủ đơn, biên lai ghép số tiền của đơn này với số dư của người đó | Hiện cảnh báo khi không đọc được số dư; so chủ đơn trước khi dựng biên lai |
| F11 | Minor | Xác nhận | Mã | `WalletServiceImpl.java:202-210` | `PLAN.md:41` | Sổ cái vẫn tải toàn bộ dòng rồi lọc và cắt trang trong bộ nhớ. PLAN đã ghi nhận rủi ro; Q7 dặn "dùng như production trong năm tới". Tài khoản có nhiều chuyến sẽ chậm | Ghi vào `docs/` như PLAN nói; đề xuất lọc ở SQL (xem mục 4) |
| F12 | Minor | Xác nhận | Tài liệu | `TEST.md:30, 59`; `TEST.md:54, 56` | Mục 6 skill review | T22 "Chưa có ca"; S15 "Chưa test"; S10 "chưa chụp lại ở 390 px"; S12 ảnh chụp lỗi vì dữ liệu giả. Ô Result chưa thành "Đạt" nên không thể `KHỚP SPEC` | Thêm ca T22 (cổng giả từ chối), chụp lại S10, S12, chạy S15 hoặc ghi rõ lý do bỏ |

Đã kiểm và không thấy lỗi:

| Hạng mục | Căn cứ |
|---|---|
| Quyền sở hữu sổ cái: `requireOwnedAccount` gọi trước truy vấn; ví người khác ra 403, ví không có ra 404 | `WalletServiceImpl.java:199-200, 224-238`; T9 đạt |
| Quyền sở hữu lịch sử chuyến: `transitAccountId` lấy từ phiên (`passengerAccountService.findMine()`), không từ tham số; mọi truy vấn có `TransitAccountId = ?` | `RideHistoryServiceImpl.java:56`, `RideJdbcRepository.java:178-179`; T16 đạt |
| Thoát `%`, `_`, `\` đúng thứ tự (`\` trước), dùng `escape '\'`, dùng tham số `?` không nối chuỗi | `RideJdbcRepository.java:194-197` |
| `/payments/zalopay/return` chỉ trả `status`, `amountVnd`, `appTransId`, `sandbox`, `expiresAt`; qua MapStruct | `TopUpReturnResponse.java:115-127`, `ZaloPayCallbackController.java:43` |
| Idempotency: khoá giữ nguyên, `fingerprint` gồm ví và số tiền; ghi nợ ví dưới khoá hàng `findByIdForUpdate`; callback lặp ra `return_code=2` | `TopUpPaymentServiceImpl.java:110-113, 276-289, 331-342` |
| Giao diện: tiền hiển thị bằng `formatVnd` từ số nguyên backend; chỉ toán học thời gian, không có công thức giá | tìm `Math.*`, `* 450`, `* 850` trong các thư mục UNI-80, chỉ thấy tính thời gian |
| Không có mã màu cứng trong các file đã đọc | tìm `#rrggbb`, `rgb(` không có kết quả |
| `LedgerCategoryRules` là hàm thuần, khớp bảng G2; `TopUpChannel.choose` khớp luật "cổng thắng, sau đó trực tiếp, nếu không thì NONE" | `LedgerCategoryRules.java:27-37`, `TopUpChannel.java:64-69` |
| `zalopay.js`: `ZaloPay.isDebug = false` | `frontend/public/zalopay.js:16` |

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Lọc sổ cái ở SQL thay vì tải toàn bộ | Q7 chỉ nói "như production" | Đẩy `entryType`/phân nhóm xuống truy vấn, chỉ gộp thẻ chuyến cho trang cần | M | Có thể để sau 20/11, ghi rủi ro |
| P2 | Ca kiểm thử còn thiếu: `\` trong `q`; `ISSUED` có `validTo` đã qua; callback và `/return` cùng lúc trên một đơn `PENDING`; `createOrder` ném lỗi mạng; ca `mode=BUS` với mode thứ ba | `TEST.md` T14, U4 | Thêm ca vào `RideHistoryFilterScenarioTest`, `ticketGrouping.test.ts`, `ZaloPayTopUpScenarioTest` | S | Có |
| P3 | Cảnh báo định danh khi người xem kết quả nạp khác chủ ví | Q16 | Trang kết quả hỏi chủ đơn qua phiên; nếu khác, không hiện biên lai | S | Có |
| P4 | Giới hạn tốc độ trong bộ nhớ chỉ đúng với một máy chủ | G7 đã ghi nhận | Ghi vào `docs/deploy` và `SESSION.md` như một giới hạn; khi chạy nhiều bản thì dùng bảng `tblIdempotencyKey` hoặc khoá hàng | M | Ghi tài liệu là đủ |
| P5 | Trạng thái `CANCELLED` của đơn nạp qua cổng không có đường mã nào đặt (T19 "Không áp dụng") nhưng giao diện và API vẫn có nhánh | `TEST.md:27` | Bỏ nhánh thừa hoặc ghi chú rõ là dự phòng | S | Có |

## 5. Phân công sửa

- Mã (UniBot sửa): F1, F2 (sau R3), F3 (sau R1), F4, F6, F7, F9, F10; F5 và F8 sau khi xác nhận.
- Tài liệu (`auto-review-docs`): F11, F12; ghi G1-G12 và giới hạn một máy chủ (P4).
- Chờ người trả lời trước khi sửa: R1, R2, R3, R4.

## Cập nhật docs

| Phát hiện | Việc đã làm | File |
|---|---|---|
| F2, R2, R3 (Mã, UniBot đã sửa) | Mô tả `paidAt`, nhãn "Số dư hiện tại", bỏ dòng phí | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-80-giao-dien-hanh-khach.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-80-giao-dien-hanh-khach.md` (mục 3.2) |
| F1, F3, R1 (Mã, chờ người) | Ghi trung thực là còn mở, không mô tả như đã làm | chương 3 Tuấn Anh mục 3.5; chương 2 mục 2.4; `SPECS.md` mục 6 |
| F11 (Tài liệu) | Giữ và đưa vào bảng việc còn mở | chương 3 Tuấn Anh mục 3.5 |
| F12 (Tài liệu) | Liệt kê T22, S10, S12, S15 chưa đạt; không đổi `TEST.md` | chương 3 Tuấn Anh mục 3.5; `SPECS.md` mục 6 |
| P4 (Tài liệu) | Ghi giới hạn một máy chủ của giới hạn tốc độ | chương 3 Tuấn Anh mục 3.5 |
| F7, F8, F9 (Mã, mở) | Ghi ở trang Bảo | `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-80-loc-lich-su-chuyen-di.md` (mục 3.4) |
| F4, F5, F6, F10, R4 | Không đổi docs (chưa sửa mã, chờ xác nhận); ghi tên ở `SPECS.md` mục 6 | `.vibe/UNI-80/SPECS.md` |
| `docs/api/` | Không đổi thêm; UniBot đã sinh lại, `check=ok` | — |
