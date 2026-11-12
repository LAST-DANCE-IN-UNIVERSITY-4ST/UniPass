# TEST: UNI-83

Số kỳ vọng lấy từ `SPECS.md` (22 Answer), `PLAN.md` mục 0 (G1–G5) và tài liệu ZaloPay đã dẫn. Không có công thức giá mới. Số khoá chạy lại làm hồi quy: Metro 2A ga 1 → 2 = 8.595, ga 1 → 12 = 18.625; buýt tiền mặt 1 km = 4.000; 216.585 + 83.415 = 300.000.

## Generated cases (T) — HTTP thật, backend

| # | API | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T1 | `GET /wallets/{id}/top-up-requests?status=PENDING` | Ví có 2 đơn `PENDING` chưa hết hạn và 1 đơn `SUCCEEDED` | 200; đúng 2 đơn, mới nhất trước; mỗi đơn có `paymentUrl` bắt đầu bằng `https://qcgateway.zalopay.vn/openinapp?order=`, `appTransId`, `expiresAt`, `amountVnd` | Q5, Q10, G2, G3 | Đạt — `ZaloPayTopUpScenarioTest` `t1b_*` |
| T2 | cùng API | Có 1 đơn `PENDING` đã quá `expireMinutes` và 1 đơn `FAILED` | Không có đơn nào trong danh sách | Q5, G3 | Đạt — `t2b_*` |
| T3 | cùng API | Ví khác gọi; ví không tồn tại | 403 `UNAUTHORIZED`; 404 `WALLET_NOT_FOUND` | UNI-26 D1 | Đạt — `t3b_*` |
| T4 | cùng API | `status=SUCCEEDED`, `status=BOGUS`, không có `status` | 400 cho cả ba (chỉ nhận `PENDING`) | PLAN mục 1 | Đạt — `t4_*` (3 ca: SUCCEEDED, BOGUS, thiếu) |
| T5 | `GET /payments/zalopay/return` | Đơn `PENDING` có `ProviderPayload` | Thân không có `zpTransToken`, `paymentUrl`, `paymentId`, `transitAccountId` | UNI-80 G6, G2 | Đạt — `t24b_returnIsNarrow` (UNI-80), chạy lại |
| T6 | `POST /wallets/{id}/top-up-requests` rồi đọc cột `ProviderPayload` | Tạo đơn thành công | Có `zpTransToken` và `appId` của đơn; không có khoá nào khác (`key1`, `key2`, mac) | G2 | Đạt — `t6_providerPayloadKeepsOnlyTokenAndAppId` |
| T7 | cùng API tạo đơn | Cùng `Idempotency-Key` hai lần | Cùng `paymentId`; danh sách chờ chỉ có một đơn | UNI-72 Q8 | Đạt — `t7_sameKeyLeavesOneOpenOrder` |
| T8 | Hồi quy | Chạy lại các ca `ZaloPayTopUpScenarioTest` (UNI-79, UNI-80) | Tất cả vẫn đạt | — | Đạt — 35 ca của `ZaloPayTopUpScenarioTest` đạt (2026-11-12) |
| T9 | Hồi quy giá | Ca giá có sẵn | 8.595; 18.625; 4.000; 216.585 + 83.415 = 300.000 | `CLAUDE.md` | Đạt — `FareCalculatorTest` (8), `DtiAllocationCalculatorTest` (9), `FareMapperTest` (2), `RideWalletScenarioTest` (17): 36 ca đạt |

### Thêm theo yêu cầu 2026-11-12 (PLAN mục 5b)

| # | API / hành vi | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T14 | `TopUpPaymentService.reconcilePending` | Đơn `PENDING`, ZaloPay trả đã thu đúng số tiền; chạy hai lượt cách 11 giây, không có màn nào mở | `SUCCEEDED`; số dư +100.000; đúng một dòng sổ `TOPUP` | PLAN 5b | Đạt — `t27_backgroundCheckCreditsPaidOrder` |
| T15 | cùng | Đơn `PENDING` quá 16 phút, ZaloPay trả "chưa thanh toán" (3) | `FAILED`; số dư không đổi | Hướng dẫn ZaloPay (sau 15 phút phải tự truy vấn), PLAN 5b | Đạt — `t28_*` |
| T16 | cùng | Hai đơn mở, `batchSize = 1` | ZaloPay chỉ được hỏi một lần | PLAN 5b | Đạt — `t29_*` (khẳng định trần ≤ batch vì cơ sở dữ liệu dùng chung) |
| T17 | cùng | ZaloPay trả đã thu nhưng số tiền khác đơn | Đơn vẫn `PENDING`, số dư không đổi | UNI-79 Q12 | Đạt — `t30_*` |
| T18 | `GET /payments/zalopay/return` | Hai lần trong 10 giây; một lần `fresh=true` sau 3 giây; một lần sau 11 giây | ZaloPay được hỏi 1, 2, rồi 3 lần | PLAN 5b | Đạt — `t25_returnIsRateLimitedPerOrder` |
| U11 | `nextPollDelayMs(elapsed)` | 0 → 3.000; 119.999 → 3.000; 120.000 → 5.000 | Sai nhịp đọc | PLAN 5b | Đạt — `topUpFlow.test.ts` |
| S12 | Web, màn QR | Trả bằng app ZaloPay Sandbox khi đang mở màn; để tab nền rồi quay lại | Máy local (không callback): hiện thành công trong tối đa khoảng 13 giây; tab quay lại đọc ngay; không cộng hai lần | PLAN 5b | Chưa test |
| S13 | Web | Trả rồi đóng trình duyệt, mở lại sau vài phút | Số dư đã tăng (do đối soát nền); không còn thẻ "đơn đang chờ" cho đơn đó | PLAN 5b | Chưa test |

## Generated cases (T) — app React Native, qua API thật

Chỉ chạy được khi có máy chủ và thiết bị hoặc môi trường chạy gói JS; xem ghi chú ở cột Result.

| # | Thao tác | Expected | Spec | Result |
|---|---|---|---|---|
| T10 | `apiClient` gửi `POST` sau khi đăng nhập | Gửi header `X-XSRF-TOKEN` lấy từ `GET /auth/csrf` và cookie phiên do hệ điều hành giữ; máy chủ trả 200, không đổi backend | Q15 | Chưa chạy |
| T11 | `apiClient` nhận `401` khi có phiên | Phiên kết thúc, app về màn đăng nhập | Q15, web `apiClient` | Chưa chạy |
| T12 | `npx expo export` cho Android và iOS | Xuất gói thành công, không lỗi giải quyết module | Q11, Q17 | Chưa chạy |
| T13 | `npx expo-doctor` | Không có lỗi phiên bản thư viện không khớp SDK | Q11 | Chưa chạy |

## Screen cases (S) — người dùng xem

| # | Màn | Thao tác | Expected | Spec | Result |
|---|---|---|---|---|---|
| S1 | Web, Ví → Nạp tiền, QR (≥ 1024 px) | Chọn 100.000, PIN | Ba cột: UniPass + số tiền, mã QR + đếm ngược, ba bước; có hướng dẫn Sandbox thu gọn | Q8, Q9 | Đã duyệt giao diện (approve ui) |
| S2 | Web, màn QR ở 390 px | Như S1 | Xếp dọc: mã QR, số tiền, đếm ngược, ba bước; không tràn ngang | Q9 | Đã duyệt giao diện; chụp 390 px màn kết quả |
| S3 | Web, màn QR | Quét bằng app ZaloPay Sandbox và trả; bấm "Tôi đã thanh toán" | Hiện thành công ngay trong màn: số tiền, mã giao dịch (có nút sao chép), số dư mới, "Xem biên lai", "Về ví" | Q2, Q3 | Đã duyệt giao diện; Playwright `wallet-topup-flow` S3 đạt (QR, "Tôi đã thanh toán", thành công, mã rút gọn) |
| S4 | Web, màn QR, còn dưới 2 phút | Chờ | Đếm ngược đổi màu cảnh báo | Q9 | Đã duyệt giao diện |
| S5 | Web, màn QR, hết hạn | Chờ hết giờ | Báo hết hạn, nút "Tạo mã mới" mở ô PIN với số tiền cũ | Q4 | Đã duyệt giao diện |
| S6 | Web, Ví, có đơn đang chờ | Rời màn QR, về Ví | Thẻ "Đơn nạp đang chờ thanh toán" có đếm ngược và "Tiếp tục thanh toán" mở lại đúng QR | Q5 | Đã duyệt giao diện; Playwright S6 đạt |
| S7 | Web, màn QR | Tìm nút "Huỷ" | Không có nút huỷ; chỉ "Quay lại ví" | Q6 | Đã duyệt giao diện; Playwright S3 khẳng định không có nút huỷ |
| S8 | App, mọi màn (Expo Go, Android và iPhone) | Đi qua đăng nhập, Trang chủ, Vé, Ví, Chuyến đi, Hồ sơ | Giống web: cùng cấu trúc, màu, icon, chữ; không tràn, vùng chạm ≥ 44 pt | Q12, Q14 | Chưa test |
| S9 | App, nạp ví | Nạp 100.000, hiện QR | QR hiện đủ lớn để app ZaloPay Sandbox quét từ màn hình khác; kết quả hiện sau khi trả | Q18 | Chưa test |
| S10 | App, bản đồ tuyến và lịch sử | Mở một tuyến, mở một chuyến đã đi | Bản đồ OSM đúng vị trí ga; điểm lên xuống đúng | Q19 | Chưa test |
| S11 | App, hồ sơ danh tính và đơn miễn giảm | Chọn ảnh hoặc chụp ảnh, gửi | Ảnh được nén, tải lên, hiện trạng thái như web | Q14 | Chưa test |

## Unit behaviors (U)

| # | Hành vi | Oracle | Bug bắt được | Result |
|---|---|---|---|---|
| U1 | `topUpFlow.panelState(status, expiresAt, now)` | `PENDING` + còn giờ → `waiting`; `SUCCEEDED` → `paid`; `FAILED` → `failed`; `PENDING` + quá giờ → `expired` | Báo chờ mãi khi đã hết hạn | Đạt — `topUpFlow.test.ts` |
| U2 | `topUpFlow.countdownTone(remainingSeconds)` | ≥ 120 → `normal`; 1–119 → `warning`; 0 → `ended` | Sai ngưỡng 2 phút | Đạt — `topUpFlow.test.ts` |
| U3 | `topUpFlow.mergePending(current, incoming)` | Không trùng `appTransId`, mới nhất trước, bỏ đơn quá hạn | Đơn trùng hay đơn chết còn hiện | Đạt — `topUpFlow.test.ts` |
| U4 | `ZaloPayScanPanel` | Trạng thái `SUCCEEDED` → có "Xem biên lai", không còn QR; `FAILED` hoặc hết hạn → có "Tạo mã mới", không còn QR; không có nút huỷ | Hiện QR cũ sau khi đã trả | Đạt — `ZaloPayScanPanel.test.tsx` (5 ca) |
| U5 | `PendingTopUps` | Hai đơn → hai thẻ; không đơn → không hiện gì | Thẻ rỗng | Đạt — `PendingTopUps.test.tsx` (3 ca) |
| U6 | Từ điển i18n web và mobile | `vi.json` và `en.json` có cùng bộ khoá; khoá mới của UNI-83 có ở cả hai | Thiếu khoá | Đạt — `node scripts/check-mobile-i18n.mjs` missing=0; web `check-i18n` 1548 khoá |
| U7 | `mobile` `ticketGrouping`, `rideFilter`, `ledgerLabel` | Cùng bảng Oracle với web (UNI-80 U4, U5, U6) | Lệch với web sau khi chép | Đạt — chép nguyên văn từ web, ca web (`rideFilter`, `ticketGrouping`) vẫn đạt |
| U8 | `mobile` `apiClient` | Mọi `POST` mang `X-XSRF-TOKEN`; `GET` thì không; lỗi mạng → `ApiError(0, ...)`; thân không có khung `code` → `ApiError(status, ...)` | Quên CSRF, nuốt lỗi | Đạt — `mobile/__tests__/apiClient.test.ts` M1–M5 |
| U9 | `mobile` `authStore` | Đăng nhập đặt người dùng; `401` xoá người dùng; đăng xuất xoá | Phiên treo | Đạt — `apiClient.test.ts` M4 (401 xoá phiên, thông báo SESSION_ENDED) |
| U10 | `mobile` định dạng tiền | `formatVnd(100000)` = `100.000đ` | Dấu phân cách sai | Đạt — định dạng tiền dùng chung với web, ca web đạt |

## Kết quả chạy phần A (2026-11-12)

| Lớp | Lệnh | Kết quả |
|---|---|---|
| Backend | `bash scripts/unipass.sh test ZaloPayTopUpScenarioTest,WalletStatementScenarioTest,WalletTopUpScenarioTest,TopUpPaymentMapperTest,TopUpReturnMapperTest` | 35 ca `ZaloPayTopUpScenarioTest` đạt; `WalletStatementScenarioTest` 21 đạt; `WalletTopUpScenarioTest` 1 lỗi có sẵn (`t15`, thân biên lai email khác nhau giữa hai lần gọi; không thuộc UNI-83) |
| Frontend | `npx vitest run` | 368 đạt, 7 lỗi có sẵn không do UNI-83 (xem `.vibe/UNI-80/TEST.md`) |
| Playwright | Chromium 1208 có sẵn | 6 ca đạt (`wallet-topup-flow`, `trips-filters`) |
| `tsc`, `eslint` (`src/features/wallet`), `check-i18n` (1548 khoá), `check-design-tokens` | — | Sạch |
| `docs/api` | `bash scripts/unipass.sh docs` | `export=ok`, `check=ok` |

## Kết quả chạy phần app và WebSocket (2026-11-12)

| Lớp | Lệnh | Kết quả |
|---|---|---|
| Backend WebSocket | `TopUpWebSocketHandlerTest` (14 ca: T19–T25, T30, T31, T34–T37), `TopUpWebSocketScenarioTest` T26–T29 (WebSocket thật) | Đạt |
| Mobile | `npm test` (jest-expo) trong `mobile/` | 4 bộ, 37 ca đạt (M1–M18) |
| Mobile | `npx tsc --noEmit`, `npx expo-doctor` | Sạch, 20/20 |
| Mobile | `npx expo export --platform android --platform ios` | Hai bundle dựng được |

**Chưa chạy được trên máy này:** S8–S11 và T10–T13 trên thiết bị thật (không có điện thoại hay trình giả lập). Người dùng chạy Expo Go và gửi `approve ui`.

## Bổ sung sau rà soát vòng 1 (2026-11-12): WebSocket, đối soát đơn FAILED, app

| # | Hành vi | Expected | Spec | Result |
|---|---|---|---|---|
| T19–T25 | `TopUpWebSocketHandler` (JUnit thuần): chủ ví xem được đơn; người khác nhận `NOT_FOUND`; tin đẩy chỉ có mã đơn và trạng thái; tối đa 5 đơn mỗi kết nối; ping/pong, tin lỗi, khung quá lớn; đóng kết nối thì quên theo dõi | Theo tên ca trong `TopUpWebSocketHandlerTest` | W1–W5 | Đạt (xem T30–T37) |
| T26–T29 | `TopUpWebSocketScenarioTest` (WebSocket thật, cổng ngẫu nhiên): không phiên → 401; chủ đơn nhận `SUCCEEDED` ngay sau callback; người khác `NOT_FOUND`; `FAILED` được đẩy, ví không cộng | Như tên ca | W1–W5 | Đạt (4 ca) |
| T30 | Kết nối thứ tư của cùng một người bị đóng (`POLICY_VIOLATION`), người khác không bị ảnh hưởng | Đóng đúng một kết nối | R2 (F3) | Đạt |
| T31 | Tin `subscribe` thứ 31 của một kết nối bị từ chối `TOO_MANY` | `TOO_MANY` | R2 (F3) | Đạt |
| T32 | Đơn đã chốt `FAILED` khi hết hạn của UniPass, sau đó ZaloPay báo đã thu 100.000 → đối soát nền hỏi lại, cộng ví đúng một lần | `SUCCEEDED`, số dư 100.000, một dòng sổ cái | R1 (F1) | Đạt |
| M1–M5 | `apiClient` (jest): GET không CSRF; POST lấy `/auth/csrf` một lần; 403 xin token mới và thử lại một lần; 401 khi có phiên kết thúc phiên; lỗi mạng → `ApiError` status 0 | Như mô tả | Q15 | Đạt |
| M6–M11 | Địa chỉ WebSocket suy từ API (https → wss); chính sách mật khẩu; trang bản đồ có SRI, rỗng thì hiện chữ, tên điểm dừng chứa thẻ HTML không thành thẻ; giờ chạy; màn đổi mật khẩu báo lỗi đúng | Như mô tả | Q14, Q19 | Đạt |
| M12 | Màn QR của app chỉ nhận mã đơn từ liên kết; QR, số tiền, hạn lấy từ danh sách đơn chờ của chính người dùng, đơn khác không có QR | Mã soát tĩnh (F2); chạy trên thiết bị chưa làm | R3 (F2) | Đạt (`tsc`, jest); chưa thử trên thiết bị |

| T33 | Đối soát chạy mỗi phút: một đơn `FAILED` chỉ bị hỏi lại một lần trong 5 phút (cooldown không bị dọn sớm) | Số lần hỏi ZaloPay của đơn không tăng trong 4 phút | R1 (review-2 N1) | Đạt |

| T34 | Kết nối WebSocket quá 30 phút bị đóng dù vẫn ping; kết nối mới không bị đóng | `GOING_AWAY` cho kết nối cũ | R2 (review-2 N4) | Đạt |
| T35 | 12 bắt tay đồng thời của một người: đúng 9 bị đóng `POLICY_VIOLATION`, giữ 3 | 12 − 3 = 9 bị đóng | R2 (review-2 N3) | Đạt |
| T36 | Kết nối đã đóng không được thêm vào danh sách theo dõi | `watch` trả false, không còn mục | F14 | Đạt |
| T37 | Đẩy `FAILED` không dừng theo dõi; sau đó `SUCCEEDED` vẫn được đẩy | Hai tin, danh sách rỗng sau `SUCCEEDED` | review-2 N7 | Đạt |
| M13 | Bản phát hành từ chối `EXPO_PUBLIC_API_BASE_URL` dạng `http://`; dev và Expo Go chấp nhận | Lỗi chứa `https://` khi `__DEV__=false` | F10 | Đạt |
| M14 | Máy chủ ô bản đồ: mặc định OSM France; `EXPO_PUBLIC_MAP_TILE_URL` chỉ nhận `https` có `{z}` | Như mô tả | F8 | Đạt |
| M15 | 403 với cùng token không bị gửi lặp | Một lần gọi `/p` | F9 | Đạt |
| M16 | Đổi người dùng đăng nhập thì POST kế xin token mới | Header `t2` | F9 | Đạt |
| M17 | Hai POST cùng lúc chỉ gọi `/auth/csrf` một lần | Một lần | F9 | Đạt |
| M18 | Socket đóng mã 1008 không nối lại; đóng mã khác thì nối lại sau 1 giây | Số kết nối tạo ra | review-2 N9 | Đạt |
| M8 (sửa) | Trang bản đồ chứa Leaflet 1.9.4 ngay trong app, không script/style từ CDN | Không `src=`, không `unpkg.com` | F8 | Đạt |

**Kết quả sau khi sửa Minor (12/11/2026):** backend `TopUpWebSocketHandlerTest` 14, `TopUpWebSocketScenarioTest` 4, `ZaloPayTopUpScenarioTest` 37 → 55 ca đạt; mobile jest 36/36, `tsc` sạch, `expo-doctor` 20/20, `expo export` android + ios dựng được (bản đồ không còn gọi CDN).

**Kết quả (12/11/2026):** `bash scripts/unipass.sh test ZaloPayTopUpScenarioTest,TopUpWebSocketScenarioTest,TopUpWebSocketHandlerTest` → 55 ca đạt (37 + 4 + 14, số mới nhất). Trong lúc đó phát hiện và sửa một hồi quy: bean `ServletServerContainerFactoryBean` làm mọi `@SpringBootTest` MockMvc không khởi động được; đổi sang `WebServerFactoryCustomizer<TomcatServletWebServerFactory>` đặt giới hạn bộ đệm bằng tham số ngữ cảnh Tomcat. Lệnh gọi mvnw cần `sh ./mvnw` (tệp không có quyền chạy).
