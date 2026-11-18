# SPECS: UNI-83 — Luồng thanh toán QR ZaloPay và app React Native cho hành khách

Chủ task: anhnt9. Hai phần: (A) làm luồng nạp ví bằng QR ZaloPay Sandbox đẹp và chuẩn hơn; (B) tạo app React Native cho hành khách, giống web hành khách hiện tại, đặt ở nơi dễ triển khai nhất. Nguồn đọc: `docs/agent/orchestrator.md`, `CLAUDE.md`, `.vibe/UNI-79`, `.vibe/UNI-80`, code `frontend/src/features/{wallet,home,trips,tickets,ride,auth}`, `frontend/src/lib/api/apiClient.ts`, `frontend/next.config.ts`, `ZaloPayOrderLink`, `ZaloPayEndpoints`, tài liệu ZaloPay và Expo (nguồn ở `SESSION.md`).

Chưa mở thiết bị hay chạy app. Mục 1 chỉ nói điều đọc được từ code và tài liệu.

## 1. Đã xác nhận (không phải câu hỏi)

**Phần A — luồng QR hiện có** (đã vào nhánh qua commit `6a269bf`, người dùng đã quét được)

- `WalletTopUpForm` tạo yêu cầu nạp rồi hiện `ZaloPayScanPanel`, không chuyển sang trang ngoài nữa. Mã QR mã hoá `https://qcgateway.zalopay.vn/openinapp?order=<base64 của {zptranstoken, appid}>` do `ZaloPayOrderLink` dựng; `order_url` VietQR và URL thu ngân khác bị bỏ vì app Sandbox không trả được.
- `ZaloPayScanPanel` theo mẫu POS của ZaloPay: cột bên trái (UniPass, số tiền, mục đích, nhãn SANDBOX), giữa là mã QR kèm đếm ngược và "Đang chờ thanh toán...", phải là ba bước hướng dẫn. Hết hạn thì ghi "Tạo một lần nạp mới". Màn này hỏi trạng thái mỗi 60 giây (đúng khuyến nghị 1 phút của hướng dẫn QR) và tự sang `/wallet/topup-result` khi đơn `SUCCEEDED` hoặc `FAILED`.
- Chưa có: nút tạo lại mã ngay trên màn QR; danh sách "đơn đang chờ" khi rời trang; chỉ dẫn xử lý khi app Sandbox báo lỗi; trạng thái thành công ngay trên màn QR (đang sang trang khác sau tối đa 60 giây); cách mở thẳng app ZaloPay trên điện thoại; hiển thị mã giao dịch và nút sao chép; bố cục điện thoại (cột trái xuống cuối, số tiền nằm dưới mã QR).
- Máy chủ đã làm: kiểm `app_id` callback, cộng ví khi callback đến sau hết hạn, `GET /payments/zalopay/return` gọn (có `paidAt`), giới hạn 1 lần hỏi cổng / 2 giây / đơn, `topUpChannel` trong số dư. Tài liệu ZaloPay: không callback được trên máy local (không có URL công khai), nên kết quả ở máy này chỉ đến từ truy vấn.

**Phần B — web hành khách và phần liên quan**

- Web: Next.js App Router, Ant Design, Tailwind, Zustand, i18n vi/en. Màn hành khách: đăng nhập, đăng ký + OTP, Trang chủ (QR thẻ ảo), Vé (mua, của tôi), Ví (giao dịch, nạp, PIN, kết quả), Chuyến đi (giờ chạy, tuyến + bản đồ, lịch sử), Hồ sơ, đổi mật khẩu, hồ sơ danh tính, đơn miễn giảm (có tải ảnh và OCR), yêu cầu thẻ vật lý.
- API: gốc `NEXT_PUBLIC_API_BASE_PATH` (ví dụ `/api/v1`); `next.config.ts` chuyển tiếp sang Spring (`API_URL`). Phiên bằng cookie; mọi `POST` mang header `X-XSRF-TOKEN` lấy từ cookie `XSRF-TOKEN` hoặc `GET /auth/csrf` (`apiClient.ts`). Một `401` có phiên thì kết thúc phiên.
- Tài nguyên dùng lại được trong mobile: kiểu dữ liệu `frontend/src/types`, dịch vụ gọi API `frontend/src/services`, từ điển `vi.json`/`en.json`, các hàm thuần (`ticketGrouping`, `rideFilter`, định dạng tiền và ngày). Không dùng lại được: Ant Design, Tailwind, Leaflet (DOM), `document.cookie`, `window.location`, `pdfmake`.
- Máy này: Node 20.20.2 (`frontend/package.json` ghi 24.13.0), JDK 21, chưa có `adb` trong PATH, chưa có Android SDK hay Xcode đã biết.
- Không có Expo, React Native, `react-native-*` trong `docs/agent/orchestrator.md`: chưa được duyệt. Không thêm thư viện hay công cụ khi chưa được duyệt (Q10).

## 2. Câu hỏi

Mỗi câu có đề xuất. Câu liên quan xác thực, tiền hoặc dữ liệu cá nhân đánh dấu ⚠.

**Phần A — luồng thanh toán QR**

| #   | Câu hỏi                                                                                                                                                                                                                                                                                                                                                                                       | Answer                                                         |
| --- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------- |
| Q1  | Phạm vi: chỉ **nạp ví** qua QR ZaloPay, mua vé vẫn trả từ ví (như nay)? Trả thẳng vé bằng QR ZaloPay là quy tắc mới, chưa có nguồn. Đề xuất: chỉ nạp ví                                                                                                                                                                                                                                       | chỉ nạp ví                                                     |
| Q2  | Tần suất hỏi trạng thái trên màn QR: (a) 60 giây như hướng dẫn, (b) 5 giây khi màn đang mở (kết quả hiện ngay sau khi quét; máy chủ vẫn giới hạn 2 giây, nhưng tôi chưa biết ZaloPay có giới hạn số lần truy vấn không). Đề xuất: (b), chuyển (a) nếu ZaloPay báo giới hạn                                                                                                                    | a                                                              |
| Q3  | Màn thành công: hiện ngay trên màn QR (dấu tích, số tiền, mã giao dịch, số dư mới, nút "Xem biên lai" và "Về ví") thay vì sang trang kết quả sau 60 giây? Giữ `/wallet/topup-result` cho trường hợp quay lại từ trình duyệt khác. Đề xuất: đồng ý                                                                                                                                             | Đồng ý                                                         |
| Q4  | Hết hạn: nút "Tạo mã mới" ngay trên màn QR (nhập lại PIN, tạo đơn mới với khoá idempotency mới). Đơn cũ vẫn có thể được cộng nếu khách trả sát giờ (callback hoặc truy vấn). Đồng ý?                                                                                                                                                                                                          | Đồng ý                                                         |
| Q5  | Rời trang khi đơn còn mở: Ví hiện thẻ "Đơn nạp đang chờ thanh toán" (số tiền, đếm ngược, nút "Tiếp tục thanh toán" mở lại màn QR). Cần endpoint mới `GET /wallets/{id}/top-up-requests?status=PENDING` (thêm, không đổi bảng) và để `qrLink` đi kèm. Làm không? Đề xuất: làm                                                                                                                  | Làm                                                            |
| Q6  | Không có nút "Huỷ" đơn đang chờ (ZaloPay không có API huỷ đơn trong tài liệu đã đọc; đơn tự hết hạn sau 15 phút). Chỉ có "Quay lại ví". Đồng ý?                                                                                                                                                                                                                                               | Đồng ý                                                         |
| Q7  | Trên điện thoại (web và app): mã QR không quét được chính màn hình mình đang cầm, nên cần nút **"Mở ZaloPay"** dùng chính liên kết `https://qcgateway.zalopay.vn/openinapp?order=...`. Trang ZaloPay mô tả `openinapp` nhưng không có tài liệu deep link; app Sandbox có mở được liên kết này hay không chưa kiểm. Làm nút đó và để người dùng thử trên máy thật; nếu không hoạt động thì bỏ? | có thể chụp màn hình mở app quét nhé không cần làm như này đâu |
| Q8  | Hướng dẫn thử Sandbox ngay trong màn (thu gọn): cài app **ZaloPay Sandbox**, đăng nhập số điện thoại, OTP `111111` (theo trang ví thử của ZaloPay), nạp tiền thử, **không dùng camera điện thoại**. Chỉ hiện khi `sandbox = true`. Đồng ý?                                                                                                                                                    | Đồng ý                                                         |
| Q9  | Bố cục: giữ ba cột trên màn lớn; trên điện thoại xếp dọc: mã QR trước, số tiền và đếm ngược ngay dưới, rồi ba bước. Đếm ngược đổi màu khi còn dưới 2 phút. Làm theo đề xuất này?                                                                                                                                                                                                              | Làm theo đề xuất này                                           |
| Q10 | Backend thêm trường hoặc endpoint: (a) `GET .../top-up-requests?status=PENDING` kèm liên kết QR (Q5); (b) `TopUpRequestResponse` đã có `paymentUrl`, giữ nguyên. Không đổi bảng. Duyệt?                                                                                                                                                                                                       | Duyệt                                                          |

**Phần B — app React Native**

| #     | Câu hỏi                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          | Answer                                                                                        |
| ----- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------- |
| Q11 ⚠ | **Công cụ và thư viện** (chưa duyệt, theo `orchestrator.md` phải hỏi). Đề xuất bộ tối thiểu: Expo SDK (managed) + Expo Router; `react-native-svg` và `react-native-qrcode-svg` (QR); `@expo/vector-icons` (có bộ AntDesign, cùng tên icon với `@ant-design/icons` đang dùng ở web nên "y hệt"); `expo-linking` (mở ZaloPay); `react-native-webview` (chạy Leaflet cho bản đồ tuyến, dùng lại ô OSM đã duyệt); `zustand` (đã duyệt); `jest-expo` + React Native Testing Library (kiểm thử). Không dùng bộ UI thứ hai (không React Native Paper, không NativeWind): dùng `StyleSheet` với bảng màu chép từ `tokens.css`. Duyệt từng mục hay cả bộ? | Duyệt hết, miễn bạn đảm bảo điện thoại nào chạy cũng đúng và không có lỗi thư viện gì là được |
| Q12   | **Vị trí mã nguồn:** thư mục `mobile/` ở gốc repo, cạnh `frontend/`, `server/`, `api/`. Một `package.json` riêng, không đổi `frontend/`. Dễ triển khai nhất vì Expo chạy được từ chính thư mục đó (`npx expo start`, `eas build`). Đồng ý? (Phương án khác: gộp monorepo npm workspaces với `apps/web`, `apps/native`, `packages/shared`; phải dời `frontend/`, rủi ro lớn khi hạn 20/11.)                                                                                                                                                                                                                                                       | Đồng ý                                                                                        |
| Q13   | **Dùng lại mã web:** (A) chép các tệp thuần (kiểu dữ liệu, dịch vụ API, từ điển, hàm thuần) sang `mobile/` bằng `scripts/sync-mobile-shared.mjs` chạy tay (nguy cơ lệch khi web đổi); (B) thư mục `shared/` import chung cho cả hai (cần cấu hình Next và Metro, tôi chưa xác nhận chạy được trong 8 ngày). Đề xuất (A).                                                                                                                                                                                                                                                                                                                         | A                                                                                             |
| Q14   | **Phạm vi màn hình** ("y hệt web khách"): đợt này làm (1) đăng nhập, đăng ký + OTP; (2) Trang chủ + mã QR thẻ ảo; (3) Vé; (4) Ví: giao dịch, nạp qua QR ZaloPay, PIN, kết quả; (5) Chuyến đi: giờ chạy, tuyến + bản đồ, lịch sử có lọc; (6) Hồ sơ và đổi mật khẩu. Để đợt sau: hồ sơ danh tính, đơn miễn giảm có tải ảnh và OCR, yêu cầu thẻ vật lý (cần máy ảnh, tải tệp, dữ liệu cá nhân). Đồng ý?                                                                                                                                                                                                                                             | Làm hết đi đợt này làm 1 thể chính xác hết luôn nhé                                           |
| Q15 ⚠ | **Xác thực trên app:** web dùng cookie phiên và token CSRF. React Native có kho cookie gốc (iOS và Android) nên có thể giữ cookie phiên mà không đổi máy chủ; token CSRF lấy bằng `GET /auth/csrf` rồi gửi header, và cookie `XSRF-TOKEN` do kho cookie giữ. Chưa kiểm trên thiết bị. Đề xuất: **không đổi backend**, thử thật ở bước 4; nếu không chạy được thì dừng và hỏi (không tự đổi auth). Đồng ý? Có chấp nhận lưu phiên chỉ trong kho cookie gốc, không lưu mật khẩu hay token trong app?                                                                                                                                               | Đồng ý                                                                                        |
| Q16   | **Địa chỉ API:** `EXPO_PUBLIC_API_BASE_URL` (tên biến đọc được từ ứng dụng, không bí mật) trong `mobile/.env.example`, giá trị mẫu là địa chỉ LAN máy phát triển. Android chặn HTTP thường theo mặc định; cho phép cleartext chỉ cho bản phát triển. Bản trỏ máy chủ thật (Render hay Oracle theo `docs/deploy/backend-deploy.md`) cần HTTPS. Đồng ý?                                                                                                                                                                                                                                                                                            | Đồng ý                                                                                        |
| Q17   | **Triển khai:** (a) Expo Go để chạy thử ngay, không cần tài khoản; (b) APK bằng EAS Build: cần tài khoản Expo (dịch vụ ngoài), `eas.json` có hồ sơ `preview` (`distribution: internal`, `android.buildType: apk`); tôi chỉ ghi tệp cấu hình và hướng dẫn, **không đăng nhập hay chạy** `eas build`, anh/chị tự chạy; (c) build cục bộ cần Android SDK (máy chưa có). Đề xuất: (a) + `eas.json` cho (b). Đồng ý?                                                                                                                                                                                                                                  | a                                                                                             |
| Q18   | **Thanh toán trong app:** màn QR của app dùng chung API với web; nút "Mở ZaloPay" dùng `expo-linking` (Q7). Bỏ chuyển hướng quay về (`redirecturl` trỏ `localhost:3000`): app chỉ hỏi trạng thái bằng polling như Q2. Đồng ý?                                                                                                                                                                                                                                                                                                                                                                                                                    | Đồng ý                                                                                        |
| Q19   | **Bản đồ:** web dùng Leaflet (DOM). Trên app dùng `react-native-webview` nạp một trang HTML nhỏ có Leaflet + ô OSM (đã duyệt UNI-79, ghi nguồn OpenStreetMap). Có thể chậm hơn bản đồ gốc. Hay bỏ bản đồ ở đợt này, chỉ hiện danh sách điểm dừng? Đề xuất: WebView                                                                                                                                                                                                                                                                                                                                                                               | WebView                                                                                       |
| Q20   | **Kiểm thử:** Jest (`jest-expo`) cho hàm thuần và dịch vụ (nhóm vé, lọc chuyến, định dạng tiền, mệnh giá nạp, ánh xạ `topUpChannel`) và vài màn bằng RNTL; giao diện kiểm bằng mắt trên Expo Go (`approve ui`). Không Detox hay Maestro. Đồng ý?                                                                                                                                                                                                                                                                                                                                                                                                 | Đồng ý                                                                                        |
| Q21   | **Node:** `frontend` ghi `24.13.0`, máy chạy Node 20.20.2. Expo SDK mới có thể đòi Node mới hơn; tôi sẽ chọn phiên bản SDK chạy được trên Node 20 nếu có, nếu không dừng và hỏi. Đồng ý?                                                                                                                                                                                                                                                                                                                                                                                                                                                         | Đồng ý                                                                                        |
| Q22   | **Quan hệ với web:** phần A (màn QR) sửa `ZaloPayScanPanel`, `WalletTopUpForm`, `WalletPanel`, `TopUpResultPanel` của web (do UNI-79/80 viết, được phép sửa). Làm web trước, rồi app chép luồng đã chốt? Đề xuất: web trước                                                                                                                                                                                                                                                                                                                                                                                                                      | web trước nhé                                                                                 |

## 3. Tài liệu tham khảo (References)

| Tên | Loại | URL | Đã hỏi người dùng | Quyết định |
|---|---|---|---|---|
| ZaloPay v2 overview, QR guide | tài liệu chính thức | https://developer.zalopay.vn/v2/general/overview.html, https://developer.zalopay.vn/v2/docs/qrcode/guide.html | Không cần | dùng làm nguồn |
| Expo SDK, Expo Router | thư viện / công cụ | https://docs.expo.dev/ | Có (Q11) | chờ |
| EAS Build (dịch vụ Expo) | dịch vụ ngoài | https://docs.expo.dev/build/introduction/ | Có (Q17) | chờ |
| `react-native-svg`, `react-native-qrcode-svg` | thư viện | https://github.com/software-mansion/react-native-svg | Có (Q11) | chờ |
| `@expo/vector-icons` | thư viện | https://docs.expo.dev/guides/icons/ | Có (Q11) | chờ |
| `expo-linking` | thư viện | https://docs.expo.dev/versions/latest/sdk/linking/ | Có (Q11) | chờ |
| `react-native-webview` | thư viện | https://github.com/react-native-webview/react-native-webview | Có (Q11, Q19) | chờ |
| `jest-expo`, React Native Testing Library | công cụ kiểm thử | https://docs.expo.dev/develop/unit-testing/ | Có (Q11, Q20) | chờ |
| Zustand | thư viện | https://zustand.docs.pmnd.rs/ | Đã duyệt 2026-10-14 | dùng |
| OpenStreetMap, Leaflet 1.9.4 | dịch vụ ngoài, thư viện | https://leafletjs.com/ | Đã duyệt UNI-79 (Q15, Q16) | dùng trong WebView nếu Q19 = WebView |

## 4. Hành vi sẽ có sau khi duyệt (nháp, chốt sau Answer)

- Màn QR hiện kết quả trong vài giây sau khi khách trả; không còn phải chờ một phút. Đơn thành công chỉ được cộng ví sau khi máy chủ xác nhận.
- Hết hạn có nút tạo mã mới. Rời trang không làm mất đơn đang mở.
- Trên điện thoại có nút "Mở ZaloPay" và hướng dẫn Sandbox thu gọn.
- `mobile/` chạy được bằng `npx expo start` trên Expo Go, gọi cùng API với web, có `eas.json` và hướng dẫn dựng APK.
- Số khoá không đổi; app chỉ hiển thị số nguyên đồng do máy chủ trả.

## Ghi nhận sau rà soát vòng 1 (2026-11-12), người dùng đã trả lời

| # | Câu hỏi | Answer |
|---|---|---|
| R1 | Đơn bị chốt `FAILED` khi hết hạn của UniPass (ngắn hơn hạn ZaloPay 1 phút) có được hỏi lại không? | Hỏi lại: đối soát nền hỏi ZaloPay cho đơn `FAILED` trong 24 giờ, mỗi đơn cách nhau 5 phút; đã thu và khớp số tiền thì cộng ví một lần. Không đổi bảng. |
| R2 | WebSocket (W1–W5) nằm trong phạm vi và cần giới hạn không? | Có. Ghi W1–W5 vào SPECS; tối đa 3 kết nối mỗi người, 30 tin `subscribe` mỗi kết nối, đóng sau 10 phút không có tin. |
| R3 | Màn QR của app có được nhận mã QR qua tham số điều hướng nội bộ không? | Chấp nhận, với điều kiện số tiền, hạn và cờ sandbox lấy từ máy chủ và QR chỉ hiện sau khi máy chủ xác nhận đơn là của người dùng. |
| R4 | Q2 (60 giây) | Đã thay theo yêu cầu "mượt nhất" của người dùng ngày 12/11/2026: đọc 3 giây rồi 5 giây, hoặc 15 giây khi WebSocket nối được, cộng đối soát nền (PLAN 5b). |


## 6. Đối chiếu spec

Skill: `unipass-review`. Cập nhật bởi `auto-review-docs` sau khi UniBot sửa F1, F2, F3, F5, F7 (12/11/2026).

Kết luận: `CHƯA CHẠY TEST`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q1, Q10: chỉ nạp ví, cộng đúng một lần | `TopUpPaymentServiceImpl.creditIfCollected` | T-callback, T-return, T32 | Đã soát | Đạt (`ZaloPayTopUpScenarioTest` 37 ca) |
| R1: hỏi lại đơn `FAILED` trong 24 giờ, cách nhau 5 phút | `TopUpPaymentServiceImpl.reconcilePending`, `PaymentRepository.findOpenGatewayTopUpsNewestFirst` | T32 | Đã soát | Đạt |
| R2, W1–W5: WebSocket, tối đa 3 kết nối mỗi người, 30 `subscribe` mỗi kết nối, đóng sau 10 phút không có tin | `TopUpWebSocketHandler`, `TopUpSocketRegistry`, `WebSocketConfig` | T19–T31 | Đã soát | Đạt (`TopUpWebSocketHandlerTest` 10, `TopUpWebSocketScenarioTest` 4) |
| R3: màn QR của app lấy số tiền, hạn, sandbox từ máy chủ; QR chỉ hiện sau khi máy chủ xác nhận | `mobile/src/features/wallet/PayScreen.tsx` | M12 | Đã soát tĩnh | Đạt (`tsc`, jest); chưa thử trên thiết bị |
| R4: nhịp đọc 3 giây rồi 5 giây, hoặc 15 giây khi WebSocket nối được, cộng đối soát nền | `topUpFlow`, `topUpSocket`, `TopUpReconciliationScheduler` | T26–T29, U1–U3 | Đã soát | Đạt |
| Q19: bản đồ WebView chỉ nạp ô OpenStreetMap và Leaflet | `mobile/src/features/map/MapView.tsx` (kiểm tên miền bằng `URL`) | M6–M11 | Đã soát | Đạt (jest) |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đã soát (F5: bỏ giá trị dự phòng `@Value`) | Đạt |
| Logic | Đã soát | Đạt |
| Ca trong TEST.md | Chưa chạy | T9, T10–T13, S8–S13 còn trống: chờ thiết bị thật |
| Unit test | Chưa chạy | 50 ca backend, 31 ca mobile, web Vitest, Playwright đạt |

Ghi chú: chưa được ghi `KHỚP SPEC` vì T10–T13 và S8–S13 cần điện thoại thật; không điền Đạt thay người dùng.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Hỏi lại đơn `FAILED` | PLAN 5b | `TopUpPaymentServiceImpl` | Có hỏi lại không? | Hỏi lại trong 24 giờ, cách nhau 5 phút |
| R2 | CRITICAL | WebSocket | PLAN 5b | `TopUpWebSocketHandler` | Trong phạm vi, giới hạn? | 3 kết nối mỗi người, 30 `subscribe`, đóng sau 10 phút |
| R3 | CRITICAL | Màn QR app | Q1 | `PayScreen.tsx` | Nhận QR qua tham số? | Chấp nhận nếu số tiền, hạn, sandbox lấy từ máy chủ |
| R4 | CRITICAL | Thay Q2 | Q2 | `PayScreen.tsx`, service | Thay 60 giây? | Đã thay (12/11/2026) |

### 6.2 Phát hiện

Xem `.vibe/UNI-83/REVIEW.md` mục 3 và bảng "Đã xử lý" cuối tệp.

### 6.3 Đề xuất bổ sung

Xem `.vibe/UNI-83/REVIEW.md` mục 4.

| R5 | Tuổi thọ tối đa của kết nối WebSocket | Chấp nhận 30 phút (người dùng, 12/11/2026). App tự nối lại, bắt tay kiểm lại phiên đăng nhập; tin đẩy chỉ chứa mã đơn và trạng thái. |
| R6 | Cooldown hỏi ZaloPay trong bộ nhớ từng instance (F6) | Chấp nhận là giới hạn của đợt này (một instance); không thêm cột. Tiền đúng nhờ khoá hàng và kiểm số tiền. Nếu chạy nhiều instance, đề xuất cột `LastGatewayCheckAt` qua quy trình đổi thiết kế (chủ bảng ghi nhật ký). |

