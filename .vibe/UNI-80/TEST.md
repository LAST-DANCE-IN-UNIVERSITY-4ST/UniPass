# TEST: UNI-80

Số kỳ vọng lấy từ `SPECS.md` (19 Answer), `PLAN.md` mục G1–G12 (giả định chờ xác nhận) và tài liệu nguồn đã dẫn. Tác vụ không đổi công thức giá. Số khoá chạy lại làm hồi quy, không tính lại: Metro 2A ga 1 → 2 = 8.595, ga 1 → 12 = 18.625; buýt tiền mặt 1 km = 4.000; 216.585 + 83.415 = 300.000. Mã nhóm sổ cái ở T1–T6 theo G2.

## Generated cases (T) — HTTP thật

| # | API | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T1 | `GET /wallets/{id}/ledger` | `from` sau `to` | 400 `INVALID_KEY`, không có dữ liệu | G1 | Đạt — `WalletStatementScenarioTest` t1 |
| T2 | `GET /wallets/{id}/ledger` | `category=BOGUS` | 400 | G2 | Đạt — t2 |
| T3 | `GET /wallets/{id}/ledger` | Ví có: 1 nạp 100.000, 1 chuyến buýt (hold + release), 1 mua vé, 1 điều chỉnh; `category=TOPUP` | Chỉ dòng nạp 100.000; `totalElements=1` | G2, Q7 | Đạt — t3 |
| T4 | `GET /wallets/{id}/ledger` | Cùng dữ liệu T3; `category=SPEND` | Thẻ chuyến (một thẻ, không tách hold và release) và dòng mua vé; không có nạp, không có điều chỉnh | G2, Q7 | Đạt — t4 |
| T5 | `GET /wallets/{id}/ledger` | Cùng dữ liệu T3; không `category` | Gồm cả dòng điều chỉnh; hold + release vẫn gộp một thẻ | G2, UNI-72 Q7 | Đạt — t5 |
| T6 | `GET /wallets/{id}/ledger` | `category=REFUND` khi ví chưa có hoàn | 200, `items=[]`, `totalElements=0`, `totalPages=0` (không `null`) | G2, quy tắc backend: danh sách rỗng | Đạt — t6 |
| T7 | `GET /wallets/{id}/ledger` | `page=-1`, `size=0`, `size=1000` | Trang 0; `size` 20 và 100 theo giới hạn hiện có; không lỗi | UNI-72 Q7 (giới hạn 100) | Đạt — t7 |
| T8 | `GET /wallets/{id}/ledger` | `page` vượt tổng trang | 200, `items=[]`, `totalElements` đúng | UNI-72 Q7 | Đạt — t8 |
| T9 | `GET /wallets/{id}/ledger` | Người khác gọi; ví không tồn tại | 403 `UNAUTHORIZED`; 404 `WALLET_NOT_FOUND` | UNI-26 D1 | Đạt — t9 |
| T10 | `GET /rides/mine` | `from` sau `to` | 400 `INVALID_KEY` | G1 | Đạt — `RideHistoryFilterScenarioTest` t10 |
| T11 | `GET /rides/mine` | `mode=METRO` với 2 chuyến metro và 3 chuyến buýt | 2 chuyến; `totalElements=2` | G3, G4, Q8 | Đạt — t11 |
| T12 | `GET /rides/mine` | `from`/`to` bao 1 ngày có 2 chuyến lên xe trong ngày đó, 3 chuyến ngoài | 2 chuyến; ranh giới ngày theo `Asia/Ho_Chi_Minh` (chuyến 23:59 vẫn thuộc ngày đó) | G3, Q8 | Đạt — t12 (ranh giới ngày theo +07:00, kể cả 23:59) |
| T13 | `GET /rides/mine` | `q` khớp mã tuyến, tên tuyến, tên điểm lên và điểm xuống (mỗi trường một ca); `q` viết hoa/thường khác nhau | Mỗi ca trả đúng chuyến khớp; không phân biệt hoa thường | G3, Q8 | Đạt — t13 (4 trường × hai kiểu chữ) |
| T14 | `GET /rides/mine` | `q=%`, `q=_`, `q=a` (1 ký tự), `q` 101 ký tự, `q` toàn khoảng trắng | `%` và `_` không khớp mọi dòng; `a`, 101 ký tự → 400; khoảng trắng coi như không có `q` | G3 | Đạt — t14 |
| T15 | `GET /rides/mine` | Chuyến chưa quẹt xuống (`alightedAt` rỗng), chuyến không có điểm lên | Vẫn trả, không lỗi `null`; có trong kết quả khi bộ lọc khớp | G3, UNI-75 | Đạt — t15 |
| T16 | `GET /rides/mine` | Tài khoản khác có chuyến khớp `q` | Không lộ chuyến của người khác | UNI-75 Q7 | Đạt — t16 |
| T17 | `POST /payments/zalopay/callback` | Đơn `FAILED` do hết hạn, callback MAC đúng, số tiền khớp | `return_code=1`; đơn `SUCCEEDED`; ví tăng đúng số tiền một lần; một dòng sổ cái `TOPUP`; có dòng log WARN | G5, Q16 = A | Đạt — `ZaloPayTopUpScenarioTest` `t23_callbackAfterExpiryCredits` (UNI-79, chạy lại 2026-11-11) |
| T18 | `POST /payments/zalopay/callback` | Lặp lại đúng callback của T17 | `return_code=2`; ví và sổ cái không đổi | G5, Q12 UNI-79 | Đạt — cùng ca: lần hai trả `return_code=2` |
| T19 | `POST /payments/zalopay/callback` | Đơn `CANCELLED`, callback hợp lệ | Như T17 (cộng một lần) | G5 | Không áp dụng — không có đường mã nào đặt đơn nạp qua cổng thành `CANCELLED`; `creditIfCollected` chỉ nhận `PENDING` và `FAILED` |
| T20 | `POST /payments/zalopay/callback` | `app_id` trong `data` khác `ZALOPAY_APP_ID`, MAC đúng | `return_code=-1`; đơn không đổi; ví không đổi | Q16 | Đạt — `t22_wrongAppIdIsRejected` (UNI-79, chạy lại) |
| T21 | `POST /payments/zalopay/callback` | MAC sai; số tiền lệch; không có đơn; thân rỗng | `return_code=-1` mỗi ca; ví không đổi | UNI-79 T6, T7 | Đạt — `t6`, `t7`, `t22` (chạy lại) |
| T22 | `POST /wallets/{id}/top-up-requests` | Tạo đơn với cổng giả trả từ chối | 502; không còn dòng `tblPayment` kẹt `PENDING` | UNI-79 | Chưa có ca — `FakeZaloPayGatewayClient` luôn chấp nhận đơn; cần thêm chế độ từ chối |
| T23 | `POST /wallets/{id}/top-up-requests` | Tạo đơn thành công | Thân gửi cổng có `expire_duration_seconds` = (`expireMinutes` × 60) + 60; lời gọi cổng diễn ra ngoài giao dịch DB (bản ghi `PENDING` đã commit trước khi gọi) | Q16 | Đạt một phần — `t23b_orderLifetimeIsWindowPlusOneMinute` (960 giây); phần "gọi cổng ngoài giao dịch DB" bỏ, xem PLAN mục 5 |
| T24 | `GET /payments/zalopay/return` | Đơn `SUCCEEDED` | Chỉ có `status`, `amountVnd`, `appTransId`, `sandbox`, `expiresAt`; không có `paymentId`, `transitAccountId`, `zpTransToken` | G6, Q16 | Đạt — `t24b_returnIsNarrow` |
| T25 | `GET /payments/zalopay/return` | Hai lần liên tiếp trong 2 giây cho đơn `PENDING` | Cổng giả chỉ được hỏi một lần | G7, Q16 | Đạt — `t25_returnIsRateLimitedPerOrder` |
| T26 | `GET /payments/zalopay/return` | `app_trans_id` không tồn tại | 404 `TOPUP_REQUEST_NOT_FOUND` | UNI-79 | Đạt — `t26_unknownOrderIsNotFound` |
| T27 | Khởi động với `createUrl` = `https://openapi.zalopay.vn/v2/create`, `allowProduction=false` | — | Từ chối khởi động; với `allowProduction=true` thì cho qua; với host sandbox thì cho qua | Q18 | Đạt — `ZaloPayEndpointsTest` (4 ca, chạy lại) |
| T28 | `POST /wallets/{id}/top-up-requests` và `/top-up` | 9.999; 10.500; 20.000.001; cùng `Idempotency-Key` khác số tiền; PIN sai | 400 `INVALID_MONEY_AMOUNT`; 409 khi khác số tiền; 400 `WALLET_PIN_INCORRECT`; không dòng `tblPayment` hay sổ cái mới | UNI-72 Q8, UNI-75 Q10 | Đạt — `t2`, `t3`, `t14` của `ZaloPayTopUpScenarioTest` và `WalletTopUpScenarioTest` (trừ ca t15, xem dưới) |
| T29 | `GET /passenger-tickets/mine` | Tài khoản có vé `ACTIVE`, `EXPIRED`, `CANCELLED` | Trả đủ, mới nhất trước; `validFrom`/`validTo` đúng dữ liệu; tài khoản khác không lộ | UNI-72 Q1, Q11 | Đạt — `TicketCancelScenarioTest` `t29_*` (2 ca) |
| T30 | Hồi quy giá | Chạy lại ca giá có sẵn | 8.595; 18.625; 4.000; 216.585 + 83.415 = 300.000 | `CLAUDE.md` số khoá | Đạt cho 8.595, 18.625, 4.000 và 216.585 + 83.415 (xem "Hồi quy" bên dưới); riêng `TapRideScenarioTest.T6` lỗi từ UNI-79 |
| T31 | `GET /wallets/{id}/balance` | Cấu hình có cờ nạp trực tiếp bật, không có cổng | `topUpChannel` = `DIRECT_DEMO`; luật chọn kênh: cổng thắng, sau đó nạp trực tiếp, nếu không thì `NONE` | Q18, PLAN mục 5 | Đạt — `WalletStatementScenarioTest` t31 và `TopUpChannelTest` (6 ca) |

## Screen cases (S) — người dùng xem trên trình duyệt

| # | Màn | Thao tác | Expected | Spec | Result |
|---|---|---|---|---|---|
| S1 | Điều hướng ≥ 1024 px | Đăng nhập hành khách | Menu: Trang chủ, Vé, Ví, Chuyến đi, Hồ sơ; mỗi mục icon riêng; vào `/home` | Q2, Q14, G9 | Đã duyệt giao diện (approve ui); chụp Chromium 1280 px và 390 px |
| S2 | Điều hướng ≈ 390 px | Mở `/home` | Thanh dưới 5 mục, nhãn không bị cắt, vùng chạm ≥ 48 px, không tràn ngang | Q15 | Đã duyệt giao diện; chụp 390 px: thanh dưới 5 mục, không tràn ngang |
| S3 | `/card`, `/history`, `/recommendations` | Gõ địa chỉ cũ | Chuyển sang `/home`, `/trips?tab=history`, `/trips?tab=suggest` | G9 | Đã duyệt giao diện; Playwright `e2e/trips-filters.spec.ts` S3 (2 ca) đạt |
| S4 | Trang chủ, chưa có vé đang dùng | Mở | Thấy số dư (nút ẩn/hiện), QR thẻ, nút Nạp / Mua vé / Chuyến đi | Q2, Q5 | Đã duyệt giao diện; chụp 390 px (dữ liệu giả) |
| S5 | Trang chủ, có vé đang dùng | Mở | Thấy vé với đếm ngược; không còn thẻ số dư | Q5, Q11 | Đã duyệt giao diện; chụp 390 px: vé tháng với "Còn lại: 18 ngày 14 giờ", không còn thẻ số dư |
| S6 | Mọi trang hành khách | Nhìn đầu trang | Không còn banner cảnh quan lớn hay chip "Nhanh chóng / Tiện lợi / An toàn"; tiêu đề gọn; trang staff không đổi | Q4 | Đã duyệt giao diện; chụp 390 px các trang |
| S7 | Ví: nạp tiền | Bấm 100.000 đ rồi PIN | Một thông báo SANDBOX ngắn; ô nhập điền sẵn 100.000; sang cổng; số dư chưa đổi | Q6, Q18 | Đã duyệt giao diện; Playwright `e2e/wallet-topup-flow.spec.ts` đạt (chọn 100.000đ, PIN, sang trang kết quả); đã sửa 4 mệnh giá về một hàng ở 390 px |
| S8 | Ví: kết quả nạp | Quay về thành công / huỷ / chờ | Hiện số tiền, mã giao dịch, hạn thanh toán; "Kiểm tra lại" khi hết lượt chờ; nút tải biên lai PDF khi thành công | Q6, Q13 | Đã duyệt giao diện; Playwright đạt cho thành công và chờ (có "Kiểm tra lại", hạn thanh toán) |
| S9 | Ví: giao dịch | Chọn từng chip | Tất cả / Nạp / Chi tiêu / Hoàn đúng như T3–T6; chọn ngày hoạt động cùng chip | Q7 | Đã duyệt giao diện; chụp 390 px (chip + chọn ngày); `WalletLedgerList.test.tsx` đạt |
| S10 | Vé: mua | Chọn gói → xác nhận → thanh toán | Ba bước rõ; bước xác nhận hiện loại vé, hiệu lực, giá, tổng; số tiền khớp backend | Q10, G10 | Đã duyệt giao diện (approve ui); chưa chụp lại ở 390 px |
| S11 | Vé của tôi | Mở | Nhóm "Đang dùng" (đếm ngược) và "Đã hết hạn" | Q11 | Đã duyệt giao diện; chụp 390 px: hai nhóm, đếm ngược |
| S12 | Chuyến đi: tìm chuyến | Gõ vào một ô, chọn bus/metro, chuyển Danh sách / Bản đồ | Một ô tìm, một bộ lọc; bản đồ tuyến vẫn đúng (UNI-79) | Q9 | Đã duyệt giao diện; ảnh chụp trang tìm chuyến bị lỗi do dữ liệu giả thiếu (`/timetables` trả `null`), chưa chụp lại |
| S13 | Chuyến đi: lịch sử | Lọc ngày, loại xe, tìm tên tuyến | Kết quả và tổng khớp T11–T14; bản đồ điểm lên/xuống vẫn đúng | Q8 | Đã duyệt giao diện; Playwright đạt (q và mode gửi đúng, báo "Không có chuyến nào khớp bộ lọc") |
| S14 | Chuyến đi: gợi ý | Mở tab Gợi ý | Thẻ "Tính năng đang phát triển", không gọi API gợi ý vé | Q3 | Đã duyệt giao diện; chụp 390 px |
| S15 | Truy cập | Phóng chữ 200%, xoay màn hình, đọc bằng trình đọc màn hình | Chữ co giãn, xoay được, mỗi trang có một `h1` | Q15 | Chưa test |
## Unit behaviors (U)

| # | Hành vi | Oracle | Bug bắt được | Result |
|---|---|---|---|---|
| U1 | `LedgerCategoryRules` | Bảng G2: TOPUP → TOPUP; thẻ chuyến, hold chưa hoàn, trừ cước, mua vé, phụ thu → SPEND; release đứng riêng, REFUND → REFUND; ADJUSTMENT, REVERSAL → không thuộc nhóm nào | Dòng rơi sai nhóm | Đạt — `LedgerCategoryRulesTest` (11 ca) |
| U2 | `ZaloPayProperties` chốt chặn host | Chỉ `sb-openapi.zalopay.vn` hoặc có cờ production mới qua; host giả mạo (`sb-openapi.zalopay.vn.evil.test`) không qua | So khớp chuỗi con, qua mặt chốt chặn | Đạt — `ZaloPayEndpointsTest` (UNI-79): host giả mạo không qua |
| U3 | `TopUpPaymentMapper.toReturnResponse` | Mỗi trường đích bằng trường nguồn; không có `paymentId`, `transitAccountId`, `zpTransToken` | Lộ trường | Đạt — `TopUpReturnMapperTest` |
| U4 | `ticketGrouping.groupTickets(tickets, now)` | `ACTIVE` chưa qua `validTo` → Đang dùng; `EXPIRED`, `EXHAUSTED`, `CANCELLED`, hoặc `validTo` đã qua → Đã hết hạn; `validTo` rỗng + `ACTIVE` → Đang dùng | Vé hết hạn vẫn hiện "đang dùng" | Đạt — `ticketGrouping.test.ts` |
| U5 | `ticketGrouping.formatCountdown(validTo, now)` | 90 giờ → "3 ngày 18 giờ"; 5 giờ 7 phút → "5 giờ 7 phút"; 59 giây → "dưới 1 phút"; đã qua → "Đã hết hạn" | Sai đơn vị, số âm | Đạt — `ticketGrouping.test.ts` (6 ca) |
| U6 | `rideFilter.toQuery(filters)` | Ngày chọn → `from` = 00:00 và `to` = 23:59:59.999 theo `Asia/Ho_Chi_Minh` dạng ISO có offset `+07:00`; `q` cắt khoảng trắng; `q` ngắn hơn 2 ký tự hoặc rỗng bị bỏ | Lệch ngày do múi giờ | Đạt — `rideFilter.test.ts` |
| U7 | `QuickAmountChips` | Bấm 100.000 → ô nhập `100000`; mọi mệnh giá trong 10.000–20.000.000 và bội số 1.000 | Mệnh giá sai ràng buộc | Đạt — `WalletTopUpForm.test.tsx` (chip 100.000đ điền ô nhập; giá trị mệnh giá nằm trong 10.000–20.000.000, bội số 1.000 do hằng số) |
| U8 | `navConfig` hành khách | Đúng 5 mục theo thứ tự S1; mỗi `icon` khác nhau; không còn `/card`, `/history`, `/recommendations` | Trùng icon, mục cũ còn sót | Đạt — `navConfig.test.ts` U2, U8 |
| U9 | `topUpReceiptPdf.buildDocument(receipt)` | Có số tiền, mã giao dịch (`appTransId`), thời điểm, nhãn SANDBOX khi `sandbox`; số tiền dạng `100.000 đ` | Biên lai thiếu hay sai số | Đạt — `topUpReceiptPdf.test.ts` |
| U10 | `destination.ts` | Hành khách → `/home`; staff → `/dashboard` | Điều hướng sai vai | Đạt — `destination.test.ts` U6 |
| U11 | `formatVnd` | `100000` → `100.000đ` (giữ định dạng hiện có) | Đổi định dạng hàng loạt | Chưa viết ca riêng — hàm không đổi; đang được `WalletPanel.test.tsx` và `WalletLedgerList.test.tsx` dùng và đạt |

## Kết quả chạy (2026-11-11)

| Lớp | Lệnh | Kết quả |
|---|---|---|
| Backend, ca UNI-80 và ví | `bash scripts/unipass.sh test ZaloPayTopUpScenarioTest,WalletStatementScenarioTest,RideHistoryFilterScenarioTest,RideHistoryScenarioTest,LedgerCategoryRulesTest,TopUpChannelTest,TopUpReturnMapperTest,TopUpPaymentMapperTest,ZaloPayEndpointsTest,WalletLedgerScenarioTest` | 83 ca; sau khi sửa 3 ca viết sai dữ liệu mẫu (T12, T14 dùng `.param`; T31 cần nạp tiền trước), `WalletStatementScenarioTest` 21 và `RideHistoryFilterScenarioTest` 10 đạt |
| Backend, vé, giá, phân bổ | `... test FareQuoteScenarioTest,TapRideScenarioTest,RideQueryScenarioTest,TicketPriceDefaultEntitlementScenarioTest,RideWalletScenarioTest,PassAllocationScenarioTest,TicketOrderScenarioTest,TicketOrderHttpScenarioTest,TicketCancelScenarioTest,TicketLifecycleScenarioTest,TicketThenActivateAppQrScenarioTest,SalesQueryScenarioTest` | 107 ca, 1 lỗi (`TapRideScenarioTest.T6`, xem dưới) |
| Backend, ví khác | `... test WalletTopUpScenarioTest,TicketDemoSeedScenarioTest,PhysicalCardRequestScenarioTest,WalletPinScenarioTest,WalletDemoSeedScenarioTest,IdempotencyScenarioTest,LedgerScenarioTest,LedgerAppendOnlyScenarioTest` | 73 ca, 6 lỗi + 2 lỗi chạy, không thuộc UNI-80 (xem dưới) |
| Backend, toàn bộ một lượt | `bash scripts/unipass.sh test` | 999 ca, 358 lỗi chạy: 265 dòng "FATAL: sorry, too many clients already" (Postgres hết kết nối khi nhiều ngữ cảnh Spring cùng mở). Không dùng kết quả này; chạy lại theo nhóm như trên |
| Frontend Vitest | `npx vitest run` | 337 đạt, 7 lỗi — cả 7 không do UNI-80 |
| Playwright | `npx playwright test` với Chromium 1208 có sẵn | 5 ca đạt (`wallet-topup-flow`, `trips-filters`) |
| `npx tsc --noEmit`, `npx eslint` các file đổi, `check-i18n` (1470 khoá), `check-design-tokens` (không có vi phạm ở file UNI-80) | — | Sạch |
| `docs/api` | `bash scripts/unipass.sh docs` | `export=ok`, `check=ok` |

## Hồi quy số khoá (T30)

| Số khoá | Nơi chạy | Kết quả |
|---|---|---|
| 8.595 | `FareCalculatorTest` (8 ca), `FareQuoteScenarioTest` (24 ca), `RideWalletScenarioTest` (17 ca) | Đạt |
| 216.585 + 83.415 = 300.000 | `DtiAllocationCalculatorTest`, `PassAllocationScenarioTest` (6 ca) | Đạt |
| Buýt tiền mặt 1 km = 4.000 | `FareQuoteScenarioTest`, `FareCalculatorTest` | Đạt |
| 18.625 (Metro 2A ga 1 → 12) | `FareCalculatorTest`, `RideWalletScenarioTest` | Đạt. Riêng `TapRideScenarioTest.T6` (metro ga 1 → 2 = 8.595 qua cổng) **lỗi** vì tìm mã ga cũ `METRO_G01`, `METRO_G02` (UNI-79 đã đổi mã thành `METRO_2A_CAT_LINH`, `METRO_2A_LA_THANH`). Đây là lỗi từ commit UNI-79, không phải UNI-80 |

## Lỗi không do UNI-80 (để người có trách nhiệm xử lý)

| Ca | Lỗi | Nguyên nhân thấy được |
|---|---|---|
| `TapRideScenarioTest.T6` | `NoSuchElementException` | Mã ga cũ; UNI-79 TEST T19 ("mọi lớp kiểm thử tham chiếu mã mới") chưa làm |
| `NetworkDemoSeederTest` (3 ca) | thất bại | Cùng nguồn: UNI-79 |
| `WalletTopUpScenarioTest.t15_sameKeyReplays...` | Thân trả về lần đầu có `payerName`, `receiptEmail`, `receiptEmailed`; lần phát lại thì không | Mã biên lai email đã có trong HEAD; không đụng tới |
| `PhysicalCardRequestScenarioTest` (2 lỗi 503, 2 lỗi UUID), `TicketDemoSeedScenarioTest` (3), `SchemaMigrationTest` (đếm 26, có 36 tệp), `SupabaseEvidenceStorageTest` (2) | thất bại | Không nằm trong file UNI-80; migration `V35`, `V36` do người khác thêm |
| Vitest: `navConfig` U1 và U9 (menu staff), `demoStaffEmails` U7, `LoginForm` T21b, `EntitlementApplyForm` T11, `RecommendationCard`, `WalletTopUpForm` "a different amount after a failed attempt" | thất bại | Không liên quan file UNI-80; ca cuối cùng đã xác nhận cũng lỗi với bản `WalletTopUpForm` ở HEAD |
