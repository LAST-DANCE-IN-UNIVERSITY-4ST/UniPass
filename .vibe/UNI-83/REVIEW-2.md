# REVIEW-2 (vòng 2, lần 2): UNI-83 — Luồng QR ZaloPay và app React Native

Người review: `auto-review-round2`. Chỉ đọc mã và tài liệu hiện tại, không chạy test, không chạy build, không sửa mã, không đọc `.env`. Không tin danh sách "đã sửa" của UniBot; mỗi mục dưới đây được đối chiếu với mã.

Đã đọc kỹ: `TopUpWebSocketHandler.java`, `TopUpSocketRegistry.java`, `TopUpPaymentServiceImpl.java` (các đoạn `createTopUp`, `reconcilePending`, `queryWindowOpen`, `refreshFromGateway`, `applyOutcome`), `mobile/src/features/wallet/PayScreen.tsx`, `lib/topUpSocket.ts`, `lib/topUpFlow.ts`, `features/map/MapView.tsx`, `buildMapHtml.ts`, `leafletBundle.ts` (kiểm bằng grep), `scripts/vendor-leaflet.mjs`, `lib/config.ts`, `lib/api/apiClient.ts`, `features/profile/pickPhoto.ts`, `PhotoPicker.tsx`, `TEST.md`, `SPECS.md` mục 6, chương 2 và 3 của `docs/overview`, `docs/deploy/mobile-app.md`. Chưa soát từng dòng các màn `trips/*` và `ProfileScreen`.

## 1. Điểm (chỉ để tham khảo): 1/3

| # | Tiêu chí | Kết quả | Một dòng bằng chứng |
|---|---|---|---|
| 1 | Khớp spec (mỗi câu hành vi có mã và dòng test đạt) | Chưa đạt | T10–T13, S8–S13 còn trống (`TEST.md:38-41`, `:54-57`, `:29-30`: giới hạn máy thật, F4); thêm vào đó N6, N8, N9, F11, F12 không có dòng test nào trong `TEST.md:95-119` |
| 2 | An toàn mã | Đạt | Không còn Blocker hay Major; đường cộng ví giữ nguyên khoá hàng (`TopUpPaymentServiceImpl.java:410-460`); các bản sửa N1–N9 có thật (mục 3); chỉ còn Minor và Nit (mục 2) |
| 3 | Tài liệu khớp mã | Chưa đạt | Chương 2 dòng 56 vẫn mô tả WebView "chỉ cho tải `https://unpkg.com/`..." trong khi mã chỉ cho `about:blank` (`MapView.tsx:26`); `docs/deploy/mobile-app.md:50` còn ghi "chưa có kiểm tra tự động chặn http" trong khi `config.ts:16` đã chặn |

Điểm không chặn `approve 4`. Chỉ Blocker, Major hoặc câu hỏi CRITICAL còn mở mới chặn. Không có mục nào trong ba loại đó.

## 2. Phát hiện

Không có Blocker. Không có Major.

| # | Mức | Loại | Vị trí | Tình huống | Cách sửa |
|---|---|---|---|---|---|
| G1 | Minor | Tài liệu | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-83-qr-zalopay-va-app-mobile.md:56` | Dòng bản đồ cũ: "WebView chỉ cho tải `https://unpkg.com/` và `https://{a,b,c}.tile.openstreetmap.fr/`". Mã hiện tại bó Leaflet trong app và chỉ cho `request.url === "about:blank"` (`MapView.tsx:26`), ô bản đồ là tài nguyên con, không phải điều hướng. Chương 3 dòng 27 đã nói đúng, hai chương mâu thuẫn nhau | Sửa chương 2 dòng 56: Leaflet 1.9.4 nằm sẵn trong app (`leafletBundle.ts`), WebView chỉ cho `about:blank`, máy chủ ô lấy từ `EXPO_PUBLIC_MAP_TILE_URL` hoặc OSM France |
| G2 | Minor | Tài liệu | `docs/deploy/mobile-app.md:50` | Ghi "chưa có kiểm tra tự động chặn `http` (REVIEW F10)" nhưng `mobile/src/lib/config.ts:16` chặn bản phát hành không phải `https://` và `M13` kiểm nó (`TEST.md:114`). Dòng `:49` và `:53` cũng lặp cùng một ý về cooldown trong bộ nhớ | Xoá dòng `:50`, gộp `:49` và `:53` |
| G3 | Minor | Tài liệu | `SPECS.md` mục 6 (bảng "Spec - Mã - Ca test", dòng Q19 và R2); chương 3 dòng 34 và 36; `TEST.md:105`, `:121`, `:123` | Số liệu cũ: Q19 ghi "kiểm tên miền bằng `URL`... chỉ nạp ô OSM và Leaflet" (mã nay chỉ cho `about:blank`); hàng "Unit test" ghi 50 ca backend, 31 ca mobile; chương 3 ghi `TopUpWebSocketHandlerTest` 10 ca và jest 31, trong khi `TEST.md:121` ghi 14 ca và jest 36; `TEST.md:123` vẫn ghi "51 ca (37 + 4 + 10)" trong khi `:121` ghi 55; `TEST.md:105` còn "trang bản đồ có SRI" (M8 đã sửa ở `:119`) | Đồng bộ số ca và câu mô tả; chạy lại để chốt một con số |
| G4 | Minor | Tài liệu | `SPECS.md` mục 6.1 dòng R2; chương 2 dòng 48; chương 3 dòng 14; `docs/deploy/mobile-app.md:9` | Câu trả lời R2 là "đóng sau 10 phút". Mã thêm trần tuổi 30 phút (`TopUpWebSocketHandler.java:52`, `:189`), chỉ được ghi ở `mobile-app.md:52`. Hành vi mới chưa có Answer và chưa nằm trong SPECS | Ghi trần 30 phút vào SPECS mục 6 và chương 2, 3 như một hệ quả của R2; người xác nhận ở câu hỏi Q-A dưới đây (không CRITICAL vì chỉ thắt chặt, app tự nối lại) |
| G5 | Minor | Mã | `TopUpWebSocketHandler.java:156-157` và `:70-72` | Hai luồng có thể làm mất một lượt đếm: luồng đóng giảm bộ đếm về 0 rồi `remove(user, count)`, trong lúc luồng mở đã lấy cùng bộ đếm và tăng lên 1. Kết nối đó nằm trên bộ đếm mồ côi nên không được tính, một người có thể giữ 4 kết nối trong khoảng ngắn. Không ảnh hưởng tiền. Dòng `:72` gọi `connectionsByUser.get(user)` có thể trả `null` theo cùng điều kiện (rất hiếm, vì lúc đó bộ đếm đã bằng 3 nên không thể bị xoá do về 0) | Dùng `connectionsByUser.compute` cho cả tăng và giảm để thao tác nguyên tử; mức độ thấp, có thể để lại và ghi giới hạn |
| G6 | Minor | Mã | `mobile/src/lib/api/apiClient.ts:33-53`, `:56-58` | `resetCsrfToken()` không huỷ `csrfInFlight`. Nếu đăng xuất hoặc đổi người dùng đúng lúc một lần xin token cũ còn đang bay, kết quả cũ ghi đè `csrfToken` của người dùng mới; lần `POST` kế gặp 403, rồi được xử lý bằng nhánh gửi lại một lần (`:113-118`, token mới khác token cũ nên chạy lại). Tự phục hồi, nên chỉ là một lượt gọi thừa | Gán `csrfInFlight = null` trong `resetCsrfToken` và chỉ ghi token nếu `csrfInFlight` vẫn là lời gọi đó |
| G7 | Minor | Mã (chưa thử máy thật) | `MapView.tsx:26`, `buildMapHtml.ts:42` | `onShouldStartLoadWithRequest` chỉ cho `about:blank`. Theo mã của `react-native-webview`, nạp `source.html` không có `baseUrl` báo URL `about:blank` ở iOS, và Android không gọi hàm này cho lần nạp HTML ban đầu; ô bản đồ và `leaflet.js` nội tuyến là tài nguyên con nên không bị chặn. Đây là suy luận từ mã thư viện, `TEST.md` S10 vẫn "Chưa test" và M8 chỉ kiểm chuỗi HTML, không kiểm WebView thật. Nếu một nền tảng báo URL khác (ví dụ `about:srcdoc`, `data:`), bản đồ sẽ trắng toàn bộ | Chấp nhận để S10 trên máy thật xác nhận; ghi rõ vào S10 "bản đồ phải hiện sau khi nội tuyến Leaflet, trên cả Android và iPhone" |
| G8 | Nit | Mã | `PayScreen.tsx:101-102`, `:63` | Khi `appTransId` không thuộc người dùng, màn vẫn gọi đường công khai `/return` rồi hiện kết quả "đã trả" hoặc "thất bại" kèm số tiền của đơn lạ. Không vẽ QR nên không còn rủi ro lừa nạp (đã đóng ở N2), `appTransId` chứa UUID không đoán được; chỉ là thông tin hiển thị sai chủ | Nếu muốn chặt hơn: chỉ hiện kết quả khi đơn nằm trong danh sách của chủ ví hoặc có đọc qua `getStatus` có kiểm chủ ví |
| G9 | Nit | Mã | `PayScreen.tsx:147-157` | Màn `failed` và `expired` đọc lại tối đa 15 vòng cách 20 giây (5 phút). Mỗi vòng đi qua `/return` công khai và dùng chung `queryWindowOpen` 10 giây, nên tải lên ZaloPay vẫn bị chặn theo mỗi đơn. Không phải lỗi; ghi để biết đường này cũng được tính vào ngân sách truy vấn | Không cần sửa |

Đã kiểm kỹ và không thấy lỗi: thoát chuỗi khi nhúng Leaflet (mục 3, F8); `safeJson` chặn `</script` và `U+2028/2029` cho mọi chuỗi động, gồm cả URL ô bản đồ (`buildMapHtml.ts:27-29`, `:50`).

## 3. Bảng từng phát hiện F1–F14 và N1–N9

| # | Kết luận | Bằng chứng đã đọc |
|---|---|---|
| F1 hỏi lại đơn `FAILED` | Đạt | `TopUpPaymentServiceImpl.java:309-328`; `FAILED` chỉ tiếp đi khi ZaloPay trả `SUCCESS` (`:423-425`); cộng ví qua khoá hàng (`:431-441`). T32 |
| F2 màn QR lấy số liệu từ máy chủ | Đạt | `PayScreen.tsx:38-40`, `:94-99`; chỉ `appTransId` đến từ liên kết (`:30-31`) |
| F3 giới hạn WebSocket | Đạt | 3 kết nối/người (`TopUpWebSocketHandler.java:46`, `:70-76`), 30 `subscribe` (`:48`, `:110-114`), đóng sau 10 phút (`:50`, `:189`) |
| F4 ca máy thật chưa điền | Giới hạn chấp nhận | `TEST.md:29-30`, `:38-41`, `:54-57` còn trống; đúng theo ràng buộc "không điền Đạt thay người dùng". Còn hiệu lực cho tới khi có điện thoại thật. Ghi chú: S10 nay là ca duy nhất xác nhận bản đồ sau khi nội tuyến Leaflet (G7) |
| F5 `@Value` không có giá trị dự phòng | Đạt (đã kiểm ở vòng trước, không đổi) | `TopUpReconciliationScheduler.java:27`, `:31-32`; UniBot cần tự xác nhận `application.properties`, `.env.example`, `init-env.mjs`, `docker-compose.yml` (vòng trước không đọc được) |
| F6 cooldown trong bộ nhớ từng instance | Giới hạn chấp nhận | `TopUpPaymentServiceImpl.java:112`, `:337-352`; tiền an toàn nhờ `findByIdForUpdate`; `docs/deploy/mobile-app.md:49`, `:53`. Không đổi lược đồ (đúng quy tắc). Đề nghị người xác nhận bằng văn bản vào SPECS (câu hỏi Q-B, không CRITICAL) |
| F7 lọc WebView theo tiền tố | Đạt (nay được thay bằng `about:blank` chặt hơn) | `MapView.tsx:26` |
| F8 Leaflet nội tuyến, URL ô cấu hình được | Đạt, kèm G7 | `leafletBundle.ts` (166.196 byte): không có `</script`, `<script`, `</style`, `<!--`; còn dòng `sourceMappingURL=leaflet.js.map` vô hại. Script nội tuyến dùng `${LEAFLET_JS}` là nối chuỗi (không có mẫu thay `$`). `vendor-leaflet.mjs` kiểm SHA-256 với giá trị Leaflet công bố, thoát `</script` và dùng `JSON.stringify` nên thoát đúng. 166 KB nằm trong gói JS, được `useMemo` giữ, không có giới hạn kích thước ở `loadDataWithBaseURL`. `mapTileUrl()` chỉ nhận `https` có `{z}` (`config.ts:21-24`) và đi qua `safeJson`. Có `M8`, `M14` |
| F9 CSRF đổi người dùng, dùng chung lời gọi, 403 chỉ lặp khi token khác | Đạt, kèm G6 | `apiClient.ts:37-58`, `:98-118`, `:129`; M15–M17 |
| F10 bản phát hành yêu cầu `https` | Đạt (mã); tài liệu chưa cập nhật (G2) | `config.ts:16`; M13 |
| F11 chụp ảnh và chọn ảnh | Đạt | `pickPhoto.ts:22-28`, `PhotoPicker.tsx:28-34`; không có dòng test riêng, S11 máy thật còn trống |
| F12 token rỗng không ném NPE | Đạt | `TopUpPaymentServiceImpl.java:194-195`; không có ca test riêng |
| F13 hẹn giờ "đã sao chép" | Đạt | `PayScreen.tsx:51`, `:146`, `:291-292` |
| F14 sổ đăng ký bỏ qua phiên đã đóng | Đạt | `TopUpSocketRegistry.java:25-27`, `:35-38`; T36 |
| N1 dọn bản đồ cooldown quá sớm | Đạt | `TopUpPaymentServiceImpl.java:342-343` giữ mục lâu hơn 5 phút + 60 giây; T33 |
| N2 QR từ danh sách đơn chờ của chủ ví | Đạt | `PayScreen.tsx:94-99` (`listPendingTopUps` có kiểm chủ ví), `:96`, `:187` vẽ QR từ `orderUrl`; còn lại là G8 (Nit) |
| N3 bộ đếm kết nối nguyên tử | Đạt kèm G5 (Minor) | `TopUpWebSocketHandler.java:61`, `:70-72`; T35 |
| N4 tuổi thọ tối đa 30 phút | Đạt (mã); chưa có Answer (G4) | `TopUpWebSocketHandler.java:52`, `:77`, `:185-197`; T34 |
| N5 tài liệu bộ lọc WebView | Chưa đạt | Câu cũ về `startsWith` đã sửa nhưng chương 2 dòng 56 nay lỗi thời vì mã đã đổi tiếp (G1) |
| N6 WebView chỉ cho `about:blank` | Đạt (mã), chưa kiểm máy thật | `MapView.tsx:26`; G7; không có dòng test riêng |
| N7 `FAILED` không dừng theo dõi; app tiếp tục đọc 5 phút | Đạt | `TopUpWebSocketHandler.java:143-146` (chỉ `SUCCEEDED` mới `forgetOrder`); `PayScreen.tsx:147-157`; T37 |
| N8 thông báo từ chối quyền kèm "Mở Cài đặt" | Đạt | `pickPhoto.ts:24`, `PhotoPicker.tsx:35-39`; không có dòng test riêng |
| N9 không nối lại khi đóng mã 1008 | Đạt | `topUpSocket.ts:67`; không có dòng test riêng |

Ghi chú về nhóm "không có dòng test riêng" (N6, N8, N9, F11, F12): đây là lý do tiêu chí 1 chưa đạt, cùng với F4. Đề nghị thêm ba ca jest nhỏ cho `topUpSocket` (đóng mã 1008 không nối lại), `pickDocumentPhoto` (quyền bị từ chối trả `denied`) và một ca backend cho token rỗng.

## 4. Câu hỏi cho người

Không có câu hỏi CRITICAL còn mở. Hai câu sau không chặn `approve 4`.

| # | Mức | Câu hỏi | Căn cứ |
|---|---|---|---|
| Q-A | Thường | Trần tuổi 30 phút của kết nối WebSocket (N4) là hành vi mới, chưa có Answer. Xác nhận chấp nhận (app tự nối lại, bắt tay kiểm lại phiên)? | `TopUpWebSocketHandler.java:52`; `SPECS.md` R2 chỉ ghi "đóng sau 10 phút" |
| Q-B | Thường | F6: xác nhận bằng văn bản rằng cooldown hỏi ZaloPay nằm trong bộ nhớ từng instance là chấp nhận được cho đợt này (tiền an toàn nhờ khoá hàng; chạy nhiều instance chỉ tốn thêm lượt hỏi) | `TopUpPaymentServiceImpl.java:112`; `docs/deploy/mobile-app.md:49` |

## 5. Ai sửa gì

- Tài liệu (`auto-review-docs`): G1, G2, G3, G4 (dòng chương 2 dòng 56, `mobile-app.md:50`, số ca, trần 30 phút).
- UniBot (mã, tuỳ chọn, mức thấp): G5, G6; thêm ba ca test cho N8, N9, F12.
- Người: Q-A, Q-B, và S8–S13, T10–T13 trên điện thoại thật (S10 xác nhận bản đồ sau khi nội tuyến Leaflet).

## Đã xử lý sau lần soát lại (UniBot, 12/11/2026)

| # | Xử lý |
|---|---|
| G1, G2, G3 | Sửa tài liệu: chương 2 (WebView chỉ `about:blank`), `docs/deploy/mobile-app.md` (đã chặn `http` bản phát hành), số ca test thống nhất (backend 55: 37 + 4 + 14; mobile 37). |
| G4 | Người dùng chấp nhận 30 phút; ghi R5 vào `SPECS.md`. |
| G5 | Sửa: đếm kết nối theo người dùng bằng `Map.compute` (giữ chỗ và nhả chỗ nguyên tử). |
| G6 | Sửa: bộ đếm thế hệ token CSRF; token tới sau khi reset không được giữ; `reset` bỏ cả lời gọi đang bay. |
| G7 | Cần máy thật: ca S10. Ghi rõ trong TEST, không điền Đạt. |
| G8, G9 | Nit, giữ: màn kết quả không có QR cho đơn không phải của chủ ví; thao tác đọc lại bị cooldown 10 giây chặn tải. |
| Q-A, Q-B | Người dùng chấp nhận: R5 (30 phút), R6 (F6 là giới hạn đợt này). |
| Test mới | M18 (không nối lại khi 1008). Tổng: backend 55, mobile 37, `tsc` sạch. |
