# PLAN: UNI-83 — Luồng QR ZaloPay và app React Native cho hành khách

Nguồn: `SPECS.md` (22 Answer, `approve 1` ngày 2026-11-12). Không có công thức giá hay phân bổ mới. Số khoá chạy lại làm hồi quy (8.595; 18.625; 4.000; 216.585 + 83.415).

## 0. Cách đọc các Answer và giả định (G) chờ xác nhận

| # | Đọc như sau |
|---|---|
| Q2 = a | Màn QR hỏi trạng thái mỗi **60 giây** (đúng hướng dẫn QR). Để khách không phải chờ một phút, nút "Tôi đã thanh toán" hỏi ngay một lần (máy chủ vẫn giới hạn 1 lần / 2 giây / đơn) |
| Q7 | **Không làm nút "Mở ZaloPay".** Hướng dẫn nói người dùng có thể chụp màn hình mã QR rồi quét ảnh trong app ZaloPay Sandbox |
| Q11 | "Duyệt hết": cả bộ thư viện liệt kê ở SPECS Q11. Điều kiện của người dùng: chạy đúng trên mọi điện thoại, không lỗi thư viện. Tôi chỉ có thể: ghim phiên bản mà Expo SDK đã kiểm tương thích (`npx expo install`), chạy `npx expo-doctor`, `tsc`, kiểm thử và xuất gói `npx expo export`. **Tôi không có thiết bị hay máy ảo** nên không thể đảm bảo "mọi điện thoại"; sẽ ghi rõ trong báo cáo |
| Q14 | Làm hết đợt này: đăng nhập, đăng ký + OTP, quên mật khẩu, Trang chủ + QR, Vé, Ví, Chuyến đi, Hồ sơ, đổi mật khẩu, hồ sơ danh tính, đơn miễn giảm có tải ảnh. **Yêu cầu thẻ vật lý** không có màn nào trên web (chỉ có khoá i18n), nên không đưa vào app |
| G1 | Mở màn hình chọn ảnh và chụp ảnh, nén ảnh trước khi tải lên cần `expo-image-picker` và `expo-image-manipulator`; biên lai PDF cần `expo-print` + `expo-sharing`; sao chép mã cần `expo-clipboard`; lưu ngôn ngữ cần `@react-native-async-storage/async-storage`. **Các thư viện này không có trong danh sách Q11, nên cần duyệt thêm trước khi cài** (xem mục 6). Phần web không cần |
| G2 | Danh sách "đơn nạp đang chờ" (Q5) cần giữ lại liên kết QR. Tôi lưu `{zpTransToken, appId}` vào cột **đã có sẵn** `tblPayment.ProviderPayload` (jsonb, V08). Không thêm bảng hay cột. Token chỉ trả về cho chủ ví đã đăng nhập, không bao giờ qua `/return` công khai |
| G3 | Đơn "đang chờ" = `PENDING` và chưa quá hạn. Hết hạn hoặc `FAILED` thì thẻ biến mất; thành công thì số dư tăng |
| G4 | Màn QR không tự chuyển sang trang khác nữa; nó tự hiện kết quả (Q3). `/wallet/topup-result` giữ cho trường hợp mở lại bằng đường dẫn |
| G5 | Trên app, mật khẩu và token không lưu; phiên chỉ nằm trong kho cookie của hệ điều hành (Q15). Nếu thử thật thấy không chạy thì dừng và hỏi, không tự đổi xác thực |

## 1. Phần A — Backend (`server/src/main/java/vn/unipass/`)

| File | Việc |
|---|---|
| `entity/Payment.java` | Ánh xạ cột `ProviderPayload` (jsonb) bằng `@JdbcTypeCode(SqlTypes.JSON)`; không đổi schema |
| `service/impl/TopUpPaymentServiceImpl.java` | Khi tạo đơn, lưu `zpTransToken` và `appId` vào `ProviderPayload`. Thêm `listPending(transitAccountId)`: chủ ví, `PENDING`, chưa quá hạn, mới nhất trước, kèm liên kết QR dựng bằng `ZaloPayOrderLink` |
| `service/TopUpPaymentService.java` | Khai báo `listPending` |
| `controller/TopUpPaymentController.java` | `GET /wallets/{id}/top-up-requests?status=PENDING` (chỉ giá trị `PENDING`; giá trị khác trả 400); annotation tiếng Anh |
| `repository/PaymentRepository.java` | Truy vấn danh sách đơn nạp của một ví theo trạng thái |
| `mapper/TopUpPaymentMapper.java` | Dùng lại `toResponse`; không viết tay |
| `dto/response/wallet/TopUpRequestResponse.java` | Không đổi trường (đã có `paymentUrl`, `appTransId`, `expiresAt`) |

Không đổi bảng, không thêm thư viện, không đổi công thức. `.env.example` không cần đổi.

## 2. Phần A — Web (`frontend/src/`)

| File | Việc |
|---|---|
| `features/wallet/components/ZaloPayScanPanel.tsx` | Bố cục điện thoại xếp dọc: mã QR, số tiền, đếm ngược (đổi màu khi còn dưới 2 phút), rồi ba bước. Hiện kết quả ngay trong màn: **thành công** (dấu tích, số tiền, mã giao dịch có nút sao chép, số dư mới, nút "Xem biên lai" và "Về ví"), **thất bại hoặc hết hạn** (nút "Tạo mã mới"). Hướng dẫn Sandbox thu gọn (cài app ZaloPay Sandbox, đăng nhập, OTP, nạp thử, không dùng camera điện thoại; chụp màn hình rồi quét ảnh trong app). Nút "Tôi đã thanh toán" hỏi ngay một lần, không điều hướng |
| `features/wallet/components/WalletTopUpForm.tsx` | Nhận `resume` (đơn đang chờ) để mở lại màn QR; "Tạo mã mới" mở lại ô PIN với số tiền cũ và khoá idempotency mới |
| `features/wallet/components/PendingTopUps.tsx` (mới) | Thẻ "Đơn nạp đang chờ thanh toán" trên Ví: số tiền, đếm ngược, nút "Tiếp tục thanh toán" |
| `features/wallet/components/WalletPanel.tsx` | Gắn `PendingTopUps` ở tab Nạp tiền |
| `features/wallet/components/TopUpResultPanel.tsx` | Giữ; dùng chung các khối hiển thị kết quả với màn QR |
| `features/wallet/lib/topUpFlow.ts` (mới) | Hàm thuần: trạng thái màn QR từ (trạng thái đơn, giờ hết hạn, giờ hiện tại); màu đếm ngược; hợp nhất danh sách đơn chờ |
| `services/walletService.ts`, `types/wallet.ts` | `listPendingTopUps`, kiểu tương ứng |
| `lib/i18n/dictionaries/{vi,en}.json` | Khoá mới |

## 3. Phần B — App React Native (`mobile/`, thư mục mới ở gốc repo)

Công cụ: Expo SDK (managed) + Expo Router, TypeScript strict. Không bộ UI thứ hai: `StyleSheet` với bảng màu chép từ `frontend/src/styles/tokens.css` (một tệp `src/theme/tokens.ts`). Icon: `@expo/vector-icons` (AntDesign), cùng tên với `@ant-design/icons`.

| Nhóm | Nội dung |
|---|---|
| Cấu hình | `package.json`, `app.json`, `eas.json` (hồ sơ `preview` APK nội bộ và `production`), `tsconfig.json`, `babel.config.js`, `metro.config.js`, `.gitignore`, `.env.example` (`EXPO_PUBLIC_API_BASE_URL`), `README.md` (chạy thử bằng Expo Go, dựng APK bằng EAS, trỏ máy chủ thật) |
| Lõi | `src/lib/api/apiClient.ts` (gọi API bằng `fetch` với kho cookie hệ điều hành; token CSRF lấy bằng `GET /auth/csrf`; `401` có phiên thì kết thúc phiên; cùng `ApiError` như web), `src/lib/i18n/` (từ điển vi/en chép từ web, vi mặc định), `src/stores/authStore.ts` (Zustand), `src/theme/tokens.ts`, `src/components/ui/*` (Button, Card, Chip, Segmented, Tag, Sheet, TextField, OtpField, EmptyState, Skeleton, Tabs, Alert) |
| Chép từ web (`scripts/sync-mobile-shared.mjs`) | `types/*`, `services/*` đã gỡ phụ thuộc DOM, từ điển i18n, hàm thuần (`ticketGrouping`, `rideFilter`, `ledgerLabel`, `clearingFormat` phần ngày tiền, `topUpFlow`, `mapGeometry`) |
| Màn hình (`app/`) | `(auth)/login`, `register` (+ OTP), quên mật khẩu; `(tabs)/home`, `tickets`, `wallet`, `trips`, `profile`; `wallet/pay` (màn QR), `wallet/topup-result`; `profile/change-password`, `profile/identity`, `profile/entitlement` |
| Tính năng (`src/features/`) | `auth`, `home` (QR thẻ ảo xoay mỗi 30 giây, kích hoạt thẻ), `tickets` (mua vé ba bước, vé của tôi, chi tiết), `wallet` (số dư, giao dịch + chip + ngày, nạp tiền + PIN + màn QR + đơn chờ, biên lai, kết quả), `trips` (giờ chạy buýt và metro, tuyến + bản đồ WebView, lịch sử + lọc + bản đồ điểm lên xuống), `profile`, `identity`, `entitlement` |
| Bản đồ | `src/features/map/MapView.tsx` dùng `react-native-webview` nạp HTML có Leaflet 1.9.4 và ô OSM (đã duyệt UNI-79); toạ độ truyền bằng `postMessage` |
| QR | `react-native-qrcode-svg` cho QR thẻ ảo và QR ZaloPay |
| Kiểm thử | `jest.config.js` (`jest-expo`), `__tests__/` |

## 4. Kiểm thử và tài liệu

Backend: `wallet/ZaloPayTopUpScenarioTest` (thêm ca danh sách đơn chờ), `mapper/TopUpPaymentMapperTest`. Web (`frontend/tests/`): `unit/wallet/topUpFlow.test.ts`, `components/wallet/ZaloPayScanPanel.test.tsx`, `PendingTopUps.test.tsx`, cập nhật `WalletTopUpForm.test.tsx`, `e2e/wallet-topup-flow.spec.ts` (Playwright). Mobile: `mobile/__tests__/**`.

Tài liệu bước 4: `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-83-qr-zalopay-va-app-mobile.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-83-qr-zalopay-va-app-mobile.md`, `docs/deploy/mobile-app.md` (chạy Expo Go, dựng APK, trỏ máy chủ), `docs/report/00-phan-cong.md`; `docs/api/` bằng `bash scripts/unipass.sh docs`.

## 5. Thứ tự làm

1. Backend `listPending` + lưu `ProviderPayload`. 2. Web: màn QR, đơn chờ, kết quả. 3. Cổng 3a cho phần web (`npx tsc --noEmit`, `approve ui`). 4. Sau khi duyệt thư viện (mục 6): dựng khung `mobile/`, lõi, từng nhóm màn hình, kiểm thử, xuất gói. 5. Cổng 3a cho app (người dùng chạy Expo Go).

## 5b. Thay đổi theo yêu cầu của người dùng ngày 2026-11-12 (thay Q2 = a)

Người dùng báo: sau khi trả tiền ở app ZaloPay Sandbox, màn nạp không tự hiện thông báo thành công; hệ thống sắp phát hành cho khoảng một triệu người dùng nên cần mượt và chính xác. Nguyên nhân: màn QR chỉ hỏi mỗi 60 giây (Q2 = a) và máy local không có URL công khai nên ZaloPay không gọi callback được. Q2 = a bị thay bằng thiết kế dưới đây theo yêu cầu mới.

| Việc | Cách làm | Vì sao chịu được tải lớn |
|---|---|---|
| Màn QR đọc trạng thái | Mỗi 3 giây trong 2 phút đầu, rồi 5 giây; dừng khi tab ẩn, đọc ngay khi tab hiện lại; nút "Tôi đã thanh toán" đọc ngay với `fresh=true` | Mỗi lần đọc là tra khoá chính trong cơ sở dữ liệu của mình, không gọi ZaloPay |
| Máy chủ hỏi ZaloPay | Tối đa một lần mỗi 10 giây cho mỗi đơn (2 giây khi `fresh=true`); trước đây 2 giây | Số lần hỏi ZaloPay = số đơn đang mở ÷ 10 giây, không phụ thuộc số người đang xem |
| Đối soát nền (`TopUpReconciliationScheduler`) | Định kỳ (`ZALOPAY_RECONCILE_DELAY_SECONDS`, mặc định 10 giây) hỏi ZaloPay về các đơn đang mở trong 48 giờ, tối đa `ZALOPAY_RECONCILE_BATCH_SIZE` (mặc định 100) mỗi lượt, cũ nhất trước | Người trả tiền rồi đóng trang vẫn được cộng ví; đơn không ai trả được chốt `FAILED` đúng hạn; callback không còn là điều kiện duy nhất |
| Cộng ví | Giữ nguyên: khoá hàng, một dòng sổ `TOPUP`, kiểm số tiền, lặp không cộng hai lần | Đúng một lần dù màn, callback và đối soát cùng chạy |
| Callback | Khi có URL công khai (`ZALOPAY_CALLBACK_URL`), callback cộng ví ngay, màn thấy trong tối đa 3 giây | Đường nhanh nhất ở sản xuất |

Biến môi trường mới: `ZALOPAY_RECONCILE_DELAY_SECONDS`, `ZALOPAY_RECONCILE_BATCH_SIZE` (đã thêm `scripts/init-env.mjs`, `docker-compose.yml`, `application.properties`; `.env.example` tôi không sửa được do quyền, khối dán tay ở báo cáo). Bộ nhớ chống hỏi dồn vẫn nằm trong một tiến trình; nhiều máy chủ chỉ hỏi ZaloPay thừa một lần, không cộng thừa (an toàn). Giới hạn đã biết và hướng tiếp: đẩy kết quả bằng SSE hoặc WebSocket khi cần giảm thêm số lần đọc.

## 6. Thư viện cần duyệt thêm trước khi cài (ngoài Q11)

| Thư viện | Để làm gì |
|---|---|
| `expo-image-picker` | Chọn ảnh hoặc chụp ảnh cho hồ sơ danh tính và đơn miễn giảm |
| `expo-image-manipulator` | Nén ảnh trước khi tải lên (như `compressImageForUpload` của web) |
| `expo-print`, `expo-sharing` | Tạo và chia sẻ biên lai PDF (web dùng `pdfmake`, không chạy được trên app) |
| `expo-clipboard` | Sao chép mã giao dịch |
| `@react-native-async-storage/async-storage` | Lưu ngôn ngữ đã chọn |
| `expo-constants`, `expo-status-bar`, `expo-font` (nếu cần) | Có sẵn trong mẫu Expo, chỉ ghi để rõ |
