# REVIEW (vòng 1): UNI-83 — Luồng QR ZaloPay và app React Native

Người review: `auto-review`. Phạm vi: (A) backend nạp ví QR ZaloPay + WebSocket + web `features/wallet`; (B) `mobile/` (trừ các tệp do `scripts/sync-mobile-shared.mjs` chép). Chỉ đọc mã và tài liệu, không chạy test, không sửa mã.

## 1. Kết luận

`KHÔNG KHỚP`

Lý do ngắn:
- Result còn trống hoặc chưa chạy: T9 (`TEST.md:17`), T10–T13 (`TEST.md:38-41`), S8–S13 (`TEST.md:29-30`, `54-57`). Theo `unipass-review` mục 6, Result trống thì không được nói `KHỚP SPEC`.
- Còn Major mở (F1, F2, F3, F4) và câu hỏi CRITICAL chưa có Answer (R1, R2, R3).
- Chưa thấy lỗi Blocker đã xác nhận. Phần cộng ví (khoá hàng, một dòng sổ, kiểm số tiền) đúng với quy tắc tiền và idempotency.

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Đơn mà ZaloPay trả "chưa rõ" (return_code 3 hoặc cổng lỗi) khi đã quá hạn thì chốt `FAILED`, và sau đó nền không hỏi lại đơn `FAILED` nữa | `PLAN.md:79` ("đơn không ai trả được chốt FAILED đúng hạn"); chưa có câu nào nói về khoảng trễ giữa hạn của ta và hạn của ZaloPay | `TopUpPaymentServiceImpl.java:424` (UNKNOWN + hết hạn thì FAILED), `:178` (đơn ZaloPay sống thêm 1 phút so với hạn của ta), `PaymentRepository.java:30-33` (nền chỉ quét `PENDING`) | Cần cửa sổ "an toàn" bao lâu sau hạn trước khi chốt `FAILED`? Và có cho nền hỏi lại `FAILED` trong 48 giờ không, khi không có callback (máy local, hoặc callback hỏng)? | Chốt `FAILED` chỉ khi ZaloPay trả code 2, hoặc quá hạn ZaloPay (hạn + 1 phút + dự phòng); nền quét thêm đơn `FAILED` gần đây. Quyết định này thuộc người, không phải review |
| R2 | CRITICAL | Quyền mở WebSocket và theo dõi đơn: bảo vệ bằng phiên + kiểm chủ ví lúc `subscribe`. Chưa có câu nào trong SPECS về WebSocket (SPECS chỉ có polling, Q2 = a) | `SPECS.md:33` (Q2 = a, 60 giây), `PLAN.md:83` ("SSE hoặc WebSocket khi cần", ghi như hướng tiếp) | `WebSocketConfig.java:41-45`, `TopUpWebSocketHandler.java:83-95` | WebSocket là bề mặt mạng mới (xác thực, nguồn gốc, giới hạn kết nối). Cần ghi Answer chính thức: có làm không, ai được mở, giới hạn số kết nối trên mỗi người dùng, phiên hết hạn hoặc đăng xuất thì ngắt hay không | Ghi thành Q mới trong SPECS (nhật ký thay đổi theo yêu cầu 2026-11-12) rồi người trả lời |
| R3 | CRITICAL | Màn QR của app nhận số tiền, URL QR và hạn từ tham số route, không lấy lại từ máy chủ | `SPECS.md:32` (Q1 chỉ nạp ví), `SPECS.md:81` ("app chỉ hiển thị số nguyên đồng do máy chủ trả") | `mobile/src/features/wallet/PayScreen.tsx:30-34`, `:171`, `:134` | Có chấp nhận màn QR dựng từ tham số (kể cả khi mở bằng deep link `unipass://`) hay bắt buộc đọc đơn từ máy chủ theo `appTransId`? | Đọc lại đơn từ máy chủ theo `appTransId` thuộc chủ ví |
| R4 | CRITICAL | Hai Answer bị thay mà chưa ghi vào SPECS: Q2 = a (60 giây) bị thay bằng 3 giây / 5 giây + nền + WebSocket theo yêu cầu trò chuyện; Q7 "không cần" nhưng tài liệu ZaloPay không có chỗ nói giới hạn số lần truy vấn | `SPECS.md:33`, `SPECS.md:38`, `PLAN.md:71-83` | `TopUpPaymentServiceImpl.java:85` (cooldown 10 giây), `mobile/.../PayScreen.tsx:24` | Người xác nhận lại bằng một Answer trong SPECS rằng Q2 = a đã được thay, và nhịp 3 giây phía màn / 10 giây phía ZaloPay là chấp nhận được với giới hạn của ZaloPay | Cập nhật Answer Q2 trong SPECS, không sửa tay giá trị cũ |

## 3. Phát hiện

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận (từ mã) | Mã | `TopUpPaymentServiceImpl.java:424`, `:178`, `PaymentRepository.java:30-33` | `PLAN.md:79`, tiền | Đơn tạo với `expire_duration_seconds` = hạn của ta + 1 phút. Quá hạn của ta mà ZaloPay trả "chưa/đang xử lý" thì đơn bị chốt `FAILED`. Nền chỉ quét `PENDING`, nên nếu khách trả ở phút cuối, ZaloPay thu tiền mà ví không được cộng (máy local không có callback). Chỉ `/return` hoặc callback mới cứu lại. Rủi ro mất tiền khách | Xem R1: kéo dài cửa sổ trước khi chốt `FAILED` hoặc cho nền hỏi lại đơn `FAILED` gần đây. Thêm ca test "trả sát giờ, nền cộng" |
| F2 | Major | Xác nhận (từ mã) | Mã | `mobile/src/features/wallet/PayScreen.tsx:30-35`, `:171`, `:130-135` | `SPECS.md:81`, R3 | `url`, `amountVnd`, `expiresAt`, `sandbox` đến từ `useLocalSearchParams`. App đăng ký scheme `unipass` (`mobile/app.json`), expo-router cho mở route bằng deep link, nên một liên kết ngoài có thể hiện mã QR và số tiền do bên thứ ba chọn dưới màn mang tên UniPass (lừa đảo trả tiền sai đơn). Biên lai PDF cũng dựng từ số tiền trong tham số | Chỉ nhận `appTransId`, rồi lấy số tiền, hạn, QR từ API của chủ ví (có endpoint `listPending`). Kiểm URL QR bắt đầu bằng `https://qcgateway.zalopay.vn/` |
| F3 | Major | Xác nhận (từ mã) | Mã | `WebSocketConfig.java:41-45`, `TopUpWebSocketHandler.java:83-95`, `TopUpSocketRegistry.java:18-32` | R2 | Không giới hạn số kết nối trên mỗi người dùng hoặc IP, không giới hạn tần suất `subscribe` (mỗi lần gọi DB `canWatch`), không có idle timeout. Kết nối vẫn mở sau khi đăng xuất hoặc phiên hết hạn; việc kiểm chủ chỉ làm một lần lúc `subscribe`. Với mục tiêu "một triệu người dùng" (`PLAN.md:73`) đây là mở cửa cho tấn công cạn tài nguyên. Dữ liệu đẩy chỉ có trạng thái nên không rò tiền | Đặt `maxSessionIdleTimeout`, trần kết nối/người dùng, giới hạn tần suất tin nhắn, ngắt kết nối khi phiên chết (hoặc kiểm lại phiên khi `subscribe`). Cần Answer ở R2 trước |
| F4 | Major | Xác nhận | Tài liệu | `.vibe/UNI-83/TEST.md:17`, `:29-30`, `:38-41`, `:54-57`; `TEST.md:88` | `unipass-review` mục 6 | T9 (hồi quy giá), T10–T13, S8–S13 chưa có Result. T26–T29 và `TopUpWebSocketHandlerTest` có chạy (`TEST.md:88`) nhưng không có dòng ca T26–T29 trong bảng. Người dùng đã nói "tất cả đã đạt" cho test tự động; Result trống vẫn chặn `KHỚP SPEC`. Ngoài ra `WalletTopUpScenarioTest t15` đang lỗi (`TEST.md:78`), ghi là có sẵn nhưng chưa dẫn nguồn | Chạy T9, ghi Result. Thêm bảng ca W/T26–T29 vào TEST.md. T10–T13, S8–S13 cần máy thật: ghi rõ "chờ người dùng", không điền Đạt |
| F5 | Minor | Xác nhận | Mã | `TopUpReconciliationScheduler.java:27`, `:31-32` | `unipass-backend.md` ("`${VAR}` không giá trị dự phòng") | `@Value("${unipass.zalopay.reconcile-batch-size:100}")` và `:10` là giá trị dự phòng trong mã, trái quy tắc cấu hình | Bỏ `:100` và `:10`, lấy từ `application.properties` (`${ZALOPAY_RECONCILE_...}`, đã có theo `PLAN.md:83`) |
| F6 | Minor | Xác nhận | Mã | `TopUpPaymentServiceImpl.java:109`, `:311-327` | `unipass-spring-boot.md` ("không chặn bằng bộ nhớ trong tiến trình") | Cooldown hỏi ZaloPay nằm trong `ConcurrentHashMap`; nhiều instance thì mỗi instance hỏi riêng. Đã ghi nhận ở `PLAN.md:83` và an toàn về tiền (khoá hàng). Cần xác nhận đây là giới hạn chấp nhận được | Giữ cho đợt này, ghi rõ trong tài liệu triển khai; sau này dùng bảng DB nếu chạy nhiều instance |
| F7 | Minor | Xác nhận | Mã | `mobile/src/features/map/MapView.tsx:24` | Q19 | `request.url.includes("tile.openstreetmap.fr")` khớp cả URL như `https://evil.example/?x=tile.openstreetmap.fr`. Với WebView chạy JS và `originWhitelist=["*"]`, điều hướng sang trang lạ không bị chặn | Kiểm `new URL(url).hostname` kết thúc bằng `.tile.openstreetmap.fr` hoặc bằng `unpkg.com`, và `https:` |
| F8 | Minor | Xác nhận | Mã | `mobile/src/features/map/buildMapHtml.ts:18-24`, `:44` | Q19 | Leaflet nạp từ `unpkg.com` lúc chạy (có SRI, tốt) nên bản đồ hỏng khi unpkg lỗi; `tile.openstreetmap.fr` là máy chủ tình nguyện, không dành cho tải lớn sản xuất. Chống chèn HTML tốt: `safeJson` + `esc()` (`buildMapHtml.ts:29-31`, `:58`, `:63`, `:64`, `:69`) | Bó Leaflet vào gói app hoặc chấp nhận rủi ro bằng Answer; đổi nguồn ô bản đồ trước khi phát hành thật |
| F9 | Minor | Nghi ngờ | Mã | `mobile/src/lib/api/apiClient.ts:33-46`, `:95-98`, `:111-114` | Q15 | `csrfToken` giữ trong biến mô-đun. Trong phần tôi đọc, không thấy `resetCsrfToken` được gọi khi đăng nhập hoặc đăng xuất (chỉ thấy ở `apiClient.ts`); nếu thật như vậy, người dùng thứ hai trên cùng máy dùng token cũ, trúng 403 rồi lặp lại một lần. Ngoài ra mọi 403 của `POST` (kể cả "không phải chủ ví") bị gửi lặp lần 2; an toàn với `Idempotency-Key`, nhưng `POST` không có khoá có thể chạy hai lần nếu máy chủ trả 403 sau khi đã làm. Cũng không có chống gọi trùng `ensureCsrfToken` khi hai `POST` cùng lúc | Gọi `resetCsrfToken()` ở đăng nhập, đăng xuất, `401`; chỉ lặp khi mã lỗi là CSRF (cần máy chủ phân biệt). Cần Result T10 trên máy thật để xác nhận kho cookie gốc gửi đúng `XSRF-TOKEN` |
| F10 | Minor | Nghi ngờ | Mã | `mobile/src/features/wallet/lib/topUpSocket.ts:35`, `mobile/src/lib/config.ts:22-24` | Q15, Q16 | Cookie phiên đi cùng handshake WebSocket trên RN chưa kiểm trên thiết bị. Dùng `ws://` khi API là `http://`; bản phát hành bắt buộc `https`/`wss`, nhưng không có kiểm tra nào chặn cấu hình `http` trong `eas.json` (`eas.json:5-13` chỉ đặt `API_BASE_PATH`, không đặt URL) | Thêm kiểm tra bản `production` chỉ nhận `https://`; xác nhận trên máy thật |
| F11 | Minor | Xác nhận | Mã | `mobile/src/features/profile/pickPhoto.ts:18-30`, `mobile/app.json` (`cameraPermission`) | Q14, `TEST.md:57` (S11: "chọn ảnh hoặc chụp ảnh") | Chỉ có chọn từ thư viện, không có chụp ảnh, dù `app.json` xin quyền máy ảnh (xin quyền không dùng có thể bị cửa hàng hỏi). Nén 1600 px JPEG giúp bỏ EXIF; kích thước và loại tệp do máy chủ kiểm, tôi chưa xem lại phía máy chủ | Thêm `launchCameraAsync` hoặc bỏ quyền máy ảnh; ghi rõ vào TEST S11 |
| F12 | Minor | Xác nhận | Mã | `TopUpPaymentServiceImpl.java:190`, `:254-255` | G2 | `Map.of("zpTransToken", order.zpTransToken(), ...)` ném NPE nếu token null (cổng chấp nhận nhưng không trả token). Đọc lại dùng `getOrDefault`, nên đã chịu được dữ liệu cũ | Kiểm token không rỗng trước khi lưu, hoặc coi là `PAYMENT_ORDER_REJECTED` |
| F13 | Nit | Xác nhận | Mã | `mobile/.../PayScreen.tsx:219-222` | Q3 | Trạng thái "Đã sao chép" không trở lại sau vài giây; `setCopied(true)` sau khi màn rời đi có thể cảnh báo unmounted | Hẹn giờ đặt lại, huỷ khi gỡ màn |
| F14 | Nit | Xác nhận | Mã | `TopUpSocketRegistry.java:25-30`, `:55-69` | R2 | Tranh chấp nhỏ giữa `watch` và `forgetSession` có thể để lại mục trong `ordersBySession`; trần 5 đơn/kết nối hạn chế tác hại | Dọn khi đóng kết nối sau cùng, hoặc kiểm `session.isOpen()` trước khi thêm |

Đã kiểm và thấy đạt (để UniBot khỏi kiểm lại):
- Cộng ví đúng một lần dù màn, callback, nền cùng chạy: khoá hàng `findByIdForUpdate` (`PaymentRepository.java:36-38`), kiểm trạng thái và số tiền trong `creditIfCollected` (`TopUpPaymentServiceImpl.java:432-453`), một dòng sổ `TOPUP` (`:458`). Số tiền lệch thì không cộng (`:439-444`). Số tiền là `long`, bội của 1.000 (`:122`).
- Callback: kiểm HMAC key2 trước, kiểm `app_id`, bỏ CSRF chỉ cho đúng đường `/payments/zalopay/callback` (`SecurityConfig.java:96`, `TopUpPaymentServiceImpl.java:338-353`).
- `/return` công khai nhưng thân hẹp (T5) và giới hạn một lần hỏi ZaloPay mỗi đơn mỗi 10 giây (`:85`, `:311-327`); mã đơn chứa UUID nên không đoán được.
- `listPending` và `getStatus` kiểm chủ ví, ví lạ trả 403/404 (`:507-517`); `canWatch` kiểm chủ ví (`:216-223`).
- WebSocket: bắt tay đi qua bộ lọc phiên `anyRequest().authenticated()` (`SecurityConfig.java:107-109`); nguồn gốc giới hạn theo `CORS_ALLOWED_ORIGINS` (`WebSocketConfig.java:44`); trình duyệt luôn gửi `Origin` nên chống chiếm WebSocket chéo trang; app gốc không có `Origin` nên được qua nhờ phiên cookie. Thông điệp ≤ 512 ký tự (`TopUpWebSocketHandler.java:44`, `:61`); đẩy chỉ nói "đổi trạng thái", màn đọc lại qua API (`topUpSocket.ts:7`, `PayScreen.tsx:82`), nên đẩy không thể quyết định tiền.
- Bản đồ: không có đường chèn HTML từ tên điểm dừng (`safeJson`, `esc`).
- Bí mật: không thấy khoá, token trong `mobile/env.sample`, `eas.json`. Chỉ đọc tệp mẫu, không đọc `.env`.

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Ca test cho đơn trả sát hạn (ZaloPay trả "xử lý" lúc quá hạn của ta, rồi "đã thu") | `SPECS.md` không có mốc hạn của ZaloPay | Thêm ca T-late vào `TEST.md` sau khi R1 có Answer | S | Có |
| P2 | Ca test WebSocket bị chặn: không phiên, sai `Origin`, đơn của ví khác, quá 5 đơn/kết nối | `SPECS.md` không có mục WebSocket | Thêm mục W1–W5 vào SPECS/TEST (đã có test chạy `TEST.md:88`, thiếu dòng ca) | S | Có |
| P3 | Giám sát số đơn `PENDING` quá 48 giờ và số đơn `FAILED` sau đó có callback tới | Không có | Ghi `tblSystemLog` cảnh báo khi `/return` hay callback cộng một đơn `FAILED` (mã đã ghi mức WARN ở `:445-450`); thêm báo cáo đếm | S | Có |
| P4 | Kiểm tra cấu hình bản phát hành app (`https` bắt buộc, cấm cleartext) | Q16 chỉ nói bằng lời | Thêm kiểm tra khởi động và dòng trong `eas.json` / `docs/deploy/mobile-app.md` | S | Có |
| P5 | Deep link: danh sách tuyến cho phép mở từ ngoài | Không có | Chỉ cho `unipass://` mở các màn không nhạy cảm; màn thanh toán đòi phiên và đọc dữ liệu từ máy chủ (liên quan F2) | M | Có |
| P6 | Giới hạn "mọi điện thoại chạy đúng" (Q11) | `PLAN.md:11` đã ghi không thể bảo đảm | Thêm bảng máy thử tối thiểu (một Android, một iPhone) cho S8–S11 vào `TEST.md` | S | Có |

## 5. Ai sửa gì

- UniBot sửa mã (loại `Mã`): F1 (sau R1), F2 (sau R3), F3 (sau R2), F5, F7, F9, F10, F11, F12, F13, F14.
- Tài liệu (loại `Tài liệu`): F4, cùng đề xuất P1, P2, P4, P6; cập nhật Answer Q2 trong SPECS (R4).
- Người trả lời trước khi `approve 4`: R1, R2, R3, R4.

## Cập nhật docs (`auto-review-docs`, 12/11/2026)

| Phát hiện | Tệp đã đổi hoặc lý do không đổi |
|---|---|
| F1 (mã, đã sửa) | Chương 2 (dòng "Đối soát nền"), chương 3 mục 3.1 và 3.4, `SPECS.md` mục 6 |
| F2 (mã, đã sửa) | Chương 2 (dòng "Màn QR của app"), chương 3 mục 3.3, `SPECS.md` mục 6 |
| F3 (mã, đã sửa) | Chương 2 mục 2.3, chương 3 mục 3.1 và 3.4, `docs/deploy/mobile-app.md` |
| F4 (tài liệu) | `SPECS.md` mục 6 ghi `CHƯA CHẠY TEST`; không đổi Result trong `TEST.md` (T9, T10–T13, S8–S13 chờ máy thật) |
| F5 (mã, đã sửa) | Chương 3 mục 3.1 và `docs/deploy/mobile-app.md` |
| F7 (mã, đã sửa) | Chương 2 mục 2.4 (bản đồ) |
| Hồi quy `WebSocketConfig` | Chương 3 mục 3.1 |
| R1–R4 | Đã ghi ở cuối `SPECS.md`; chép vào `SPECS.md` mục 6.1 |
| `docs/api`, `mobile/README.md` | Không đổi: không có thay đổi REST; README không nêu các chi tiết trên |

## Đã xử lý

| # | Trạng thái | Lý do |
|---|---|---|
| F1 | Đã sửa | Đối soát nền hỏi lại đơn `FAILED` trong 24 giờ, cách nhau 5 phút; test T32 |
| F2 | Đã sửa | Màn QR đọc số tiền, hạn, sandbox từ máy chủ; QR hiện sau khi máy chủ xác nhận; chưa thử trên thiết bị |
| F3 | Đã sửa | 3 kết nối mỗi người, 30 `subscribe`, đóng sau 10 phút; test T30–T31 |
| F4 | Hoãn một phần | Còn trống T9, T10–T13, S8–S13: cần máy thật hoặc người chạy; không điền Đạt |
| F5 | Đã sửa | Bỏ giá trị dự phòng `@Value` |
| F6 | Hoãn | Cooldown trong bộ nhớ; an toàn về tiền nhờ khoá hàng; đã ghi trong tài liệu triển khai |
| F7 | Đã sửa | Kiểm tên miền WebView bằng URL |
| F8 | Hoãn | Leaflet từ unpkg và ô OSM tình nguyện: chấp nhận cho bản thử, đổi trước khi phát hành thật |
| F9 | Hoãn | Nghi ngờ, cần Result T10 trên thiết bị thật |
| F10 | Hoãn | Chưa có kiểm tra chặn `http` bản production; đã ghi vào giới hạn đã biết |
| F11 | Hoãn | Chọn ảnh có, chụp ảnh chưa; giới hạn nhỏ |
| F12 | Hoãn | NPE khi cổng không trả token là trường hợp hiếm; giới hạn nhỏ |
| F13 | Hoãn | Nit giao diện |
| F14 | Hoãn | Nit, trần 5 đơn mỗi kết nối hạn chế tác hại |
