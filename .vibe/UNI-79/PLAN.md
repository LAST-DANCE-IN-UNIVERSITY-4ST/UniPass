# PLAN: UNI-79

Từ `SPECS.md` đã duyệt (`approve 1`, 10/11/2026) + `RESEARCH-payment.md` (D1–D7 chấp nhận theo Q23). Bốn phần, làm theo thứ tự A → C → D → B. Không có phần nào đổi công thức giá/phân bổ.

Stack: Spring Boot 3.4 (`unipass-spring-boot`) cho phần C và D-backend; Next.js + Ant Design (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`) cho A, C, D. Không có FastAPI.

**Chặn bởi câu hỏi mới (SPECS Q26–Q28):** các mục đánh dấu ⛔ chưa làm được tới khi có Answer. Mọi mục còn lại làm được ngay.

## A. Sửa hiển thị màn bù trừ (Q1–Q7)

| # | Việc | File (frontend, chỉ hiển thị) | Nguồn |
|---|---|---|---|
| A1 | Bỏ khoá trùng `runMonthTitle`, `withSubsidy` trong nhóm `clearing`; thống nhất `{{period}}` | `src/lib/i18n/dictionaries/vi.json`, `en.json` | Q1 |
| A2 | Kiểu `SettlementTaskItem` dùng `periodStart` (đúng backend `SettlementTaskResponse`), bỏ `periodMonth`; `SettlementTaskCardList` gọi `formatPeriodMonth(task.periodStart, task.runNo)` | `src/types/clearing.ts`, `features/clearing/components/SettlementTaskCardList.tsx` | Q1, Q2 |
| A3 | `formatDate`/`formatDateTime`: chuỗi chỉ-ngày cắt chuỗi, không qua `new Date`; ngày giờ ISO hiển thị ở múi giờ Asia/Ho_Chi_Minh, định dạng `dd/MM/yyyy HH:mm` | `features/clearing/lib/clearingFormat.ts` | Q3 |
| A4 | `OverviewTab` bỏ các mốc giờ tự cộng (+1 giây, +1 phút, +5 phút); mốc không có ở backend hiện "—" | `features/clearing/components/tab/OverviewTab.tsx` | Q4 |
| A5 | Một hàm tiền `formatMoneyVnd` cho mọi chỗ (thay `toLocaleString("vi-VN")` + `đ`) | `SettlementBreakdownTreeTable.tsx`, `StatementDetailScreen.tsx` và chỗ khác `grep` ra trong `clearing/`, `statements/`, `approvals/` | Q5 |
| A6 | Quãng đường: giữ nguyên của Kiên (km làm tròn như nay). Không sửa | — | Q6 |
| A7 | Ghi `docs/report/00-phan-cong.md`: anhnt9 làm hộ phần hiển thị cho Kiên | `docs/report/00-phan-cong.md` | Q7 |

Chỉ sửa chỗ hiển thị; không đổi logic duyệt/tính.

## C. Nạp ví qua VNPay Sandbox (Q10–Q14, Q22, Q23)

Không thêm thư viện (Q14): HMAC-SHA512 bằng JDK, gọi QueryDr bằng `RestClient` của Spring. Không đổi schema: dùng `tblPayment` (`Method=PAYMENT_GATEWAY`, `Purpose=WALLET_TOPUP`, `Status`, `ProviderCode='VNPAY'`, `ProviderTxnId`).

**Backend (`server/src/main/java/vn/unipass/`)**

| File | Việc |
|---|---|
| `config/VnPayProperties.java` | `@ConfigurationProperties("unipass.vnpay")`: `enabled`, `tmnCode`, `hashSecret`, `payUrl`, `apiUrl`, `returnUrl`, `expireMinutes=15`; giá trị từ biến môi trường `VNPAY_*`. Không có mặc định cho bí mật |
| `config/PaymentProperties.java` | cờ `unipass.payment.direct-top-up-enabled` (mặc định `false`, Q22 = B) |
| `service/calculator/VnPaySigner.java` | hàm thuần: sắp xếp tham số, dựng chuỗi ký, HMAC-SHA512, kiểm chữ ký; `vnp_Amount = VND × 100` bằng `long` |
| `service/TopUpPaymentService.java` + `service/impl/TopUpPaymentServiceImpl.java` | `createTopUp` (kiểm sở hữu, ví `ACTIVE`, PIN, 10.000–20.000.000 bội số 1.000; tạo `Payment PENDING`; dựng URL đã ký), `confirmFromIpn`, `confirmFromReturn` (gọi QueryDr), `getStatus`; `confirm` dùng chung, idempotent theo `Status`; quá 15 phút kể từ `CreatedAt` → `FAILED` |
| `service/VnPayGatewayClient.java` + `service/impl/VnPayGatewayClientImpl.java` | QueryDr: POST JSON tới `apiUrl`, ký, đọc `vnp_ResponseCode` + `vnp_TransactionStatus` |
| `controller/TopUpPaymentController.java` | `POST /wallets/{id}/top-up-requests`, `GET /wallets/{id}/top-up-requests/{paymentId}` (cần `WALLET:TOPUP`) |
| `controller/VnPayCallbackController.java` | `GET /payments/vnpay/return`, `GET /payments/vnpay/ipn` (công khai, bảo vệ bằng chữ ký) |
| `config/SecurityConfig.java` | thêm hai đường dẫn callback vào `PUBLIC_API_RESOURCES` |
| `dto/request/wallet/CreateTopUpRequest.java`, `dto/response/wallet/TopUpRequestResponse.java`, `dto/response/payment/VnPayIpnResponse.java` | DTO; `Schema` tiếng Anh |
| `mapper/TopUpPaymentMapper.java` | MapStruct `Payment → TopUpRequestResponse` |
| `repository/PaymentRepository.java` | thêm tra theo `PaymentId` + chủ ví, tra theo `ProviderTxnId` |
| `exception/ErrorCode.java`, `ResponseMessage` | `TOPUP_REQUEST_EXPIRED`, `TOPUP_AMOUNT_MISMATCH`, `PAYMENT_SIGNATURE_INVALID`, `PAYMENT_GATEWAY_DISABLED`, `DIRECT_TOPUP_DISABLED` và thông điệp thành công |
| `service/impl/WalletServiceImpl.java` | `topUp` trực tiếp chỉ chạy khi cờ bật, ngược lại `DIRECT_TOPUP_DISABLED` (Q22 = B) |
| `resources/application.properties`, `docker-compose.yml` | khoá cấu hình đọc từ biến môi trường `VNPAY_*`, `PAYMENT_DIRECT_TOPUP_ENABLED`. Chỉ thêm tên biến; không đọc/sửa `.env` |

**Frontend**: `src/services/walletService.ts` (`createTopUpRequest`, `getTopUpRequest`), `src/types/wallet.ts`, `features/wallet/components/WalletTopUpForm.tsx` (PIN → tạo đơn → chuyển sang `paymentUrl`; nhãn SANDBOX), màn kết quả `app/(dashboard)/wallet/topup-result/page.tsx` + `features/wallet/components/TopUpResultPanel.tsx` (hỏi trạng thái đơn), `TopUpReceipt.tsx` (nhãn SANDBOX), i18n `vi.json`/`en.json`.

Tên đường dẫn cuối cùng theo `API_BASE_PATH` và `unipass-api-docs`; không literal `/api/v1` trong controller.

## D. Bản đồ chuyến đi (Q15–Q21, Q24, Q25)

Leaflet `1.9.4` (Q16, ghim đúng phiên bản), ô nền OpenStreetMap, ghi "© OpenStreetMap contributors" trên bản đồ. Ghi một dòng Leaflet + nguồn ô nền vào bảng thư viện đã duyệt của `docs/agent/orchestrator.md` (10/11/2026, UNI-79 Q16). Không thêm `react-leaflet`: Leaflet thuần trong component client tải động (`next/dynamic`, `ssr: false`).

| # | Việc | File | Nguồn |
|---|---|---|---|
| D1 | Thêm `leaflet@1.9.4` (+ `@types/leaflet` khớp) vào `frontend/package.json`; ảnh biểu tượng đánh dấu chép vào `public/map/` (không tải CDN) | `frontend/package.json`, `package-lock.json`, `public/map/*` | Q15, Q16 |
| D2 | Component bản đồ: nền OSM, đường tuyến nối các ga theo thứ tự trong `RouteStopSequenceDto`, màu theo loại metro/bus, đánh dấu từng ga có nhãn và popup (mã, tên, cự ly tích luỹ), ga đầu/cuối nổi bật, tự fit khung hình, hợp màn hẹp | `features/gate/components/RouteMap.tsx` (mới), `features/gate/lib/mapGeometry.ts` (mới, hàm thuần: khung hình, kiểm tra toạ độ hợp lệ) | Q15 |
| D3 | `RouteStopDiagramView` dùng `RouteMap` thay SVG méo tỷ lệ; giữ dòng thời gian chấm | `features/gate/components/RouteStopDiagramView.tsx` | Q20 |
| D4 | Chi tiết chuyến đã đi (`/history`): bản đồ đánh dấu điểm lên / điểm xuống. Backend `RideHistoryResponse` thêm `originStopCode`, `originLatitude`, `originLongitude`, `destinationStopCode`, `destinationLatitude`, `destinationLongitude` (null khi không biết) | `dto/response/ride/RideHistoryResponse.java`, `mapper/RideHistoryMapper.java`, `RideHistoryService*`, `RideJdbcRepository`, `RideRecord`; frontend `RideHistoryList.tsx`, `types/ride.ts` | Q20 |
| D5 | Seed toạ độ metro **thật** từ `hanoi_metro.geojson` (OSM, ODbL): 12 ga 2A (Cát Linh … Yên Nghĩa) và các ga tuyến 3.1 (Nhổn … Hà Nội). Dữ liệu đã trích ở `server/src/main/resources/seed/hanoi-metro-stations.json` kèm `source`, `license`, `retrievedAt`. `NetworkDemoSeeder` tạo hoặc cập nhật idempotent tên/toạ độ điểm đã có, **không đổi `cumulativeM`, không đổi cước** | `database/NetworkDemoSeeder.java`, `resources/seed/hanoi-metro-stations.json` | Q18, Q24 |
| D6 ⛔ | Đổi mã điểm sang tên có ý nghĩa và xử lý ga 2A chưa có trong seed gốc (seed gốc chỉ 7 ga; số khoá 8.595 / 18.625) | `NetworkDemoSeeder.java`, các lớp kiểm thử tham chiếu mã | **Q26** |
| D7 ⛔ | Tuyến demo không có thật (`METRO_2B`, `METRO_3B`, `METRO_N01`, `BUS_03..05` nếu không khớp tuyến thật): giữ / thay / xoá | seeder, kiểm thử | **Q27** |
| D8 ⛔ | Toạ độ ga bus của Transerco và BRT: hai nguồn đã gửi không tải được dữ liệu thô | seeder, JSON seed | **Q28** |
| D9 | Nhật ký thay đổi dữ liệu (Schema change rule) ở `docs/database/02-organization-network.md` mục "Nhật ký thay đổi thiết kế", trang overview chương 2 mục "Thay đổi so với thiết kế gốc", `DELIVERY.md` mục "Thay đổi thiết kế cần báo team" (chủ bảng: Bảo), `docs/report/00-phan-cong.md` | docs | Q21, Q25 |

## B. Tài liệu hướng dẫn deploy (Q8, Q9)

Chỉ viết tài liệu, không deploy, không thêm `render.yaml`/CI (Q9).

| File | Nội dung |
|---|---|
| `docs/deploy/backend-deploy.md` (mới) | So sánh Render và Oracle VM (Cloud Run ở dạng ghi chú), nguồn và con số có ngày kiểm; các bước deploy Render (Docker + Postgres ngoài) và Oracle VM (docker compose); biến môi trường theo tên, không giá trị; CORS, cookie phiên khi khác domain, health `actuator/health/readiness`, URL IPN công khai cho VNPay; rủi ro (ngủ sau 15 phút, Postgres free 30 ngày, thu hồi VM nhàn rỗi); đề xuất cuối cho dự án |

## Tài liệu và kiểm thử

- Overview (bước 4, `unipass-overview-docs`): `docs/overview/chuong-1-co-so/tuan-anh/uni-79-nap-vi-zalopay.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-79-nap-vi-zalopay.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-79-nap-vi-zalopay.md`; phần bản đồ: cùng bộ ba trang `uni-79-ban-do-chuyen-di.md` dưới thư mục `bao/`.
- API docs (`unipass-api-docs`): endpoint mới ở C (tag "Thu"), trường mới ở D4 (tag "Đo"); `Schema` tiếng Anh; sau bước 4 chạy `bash scripts/unipass.sh docs` đến `check=ok`.
- Kịch bản (backend): `server/src/test/java/vn/unipass/wallet/ZaloPayTopUpScenarioTest.java`, `.../wallet/RideHistoryScenarioTest.java` (thêm ca), `.../network/NetworkDemoSeederTest.java` (thêm ca).
- Đơn vị: `server/src/test/java/vn/unipass/service/ZaloPaySignerTest.java`, `server/src/test/java/vn/unipass/service/ZaloPayEndpointsTest.java`, `.../mapper/TopUpPaymentMapperTest.java`; frontend `frontend/tests/features/clearing/clearingFormat.spec.ts`, `frontend/tests/features/gate/mapGeometry.spec.ts` (đúng quy ước đặt tên trong `frontend/tests/`, kiểm lại ở bước 3).
- Lệnh backend: `bash scripts/unipass.sh test ZaloPayTopUpScenarioTest,RideHistoryScenarioTest,NetworkDemoSeederTest,ZaloPaySignerTest,ZaloPayEndpointsTest,ZaloPayOrderLinkTest,TopUpPaymentMapperTest,WalletTopUpScenarioTest`. Frontend: `npx tsc --noEmit` (màn hình), sau `approve ui`: `npx eslint`, `node scripts/check-i18n.mjs`, `node scripts/check-design-tokens.mjs`, `npx vitest run`, `npm run build`.
- Số khoá: Metro 2A ga 1→2 = 8.595 và ga 1→12 = 18.625 (`TEST.md` T15): chạy lại các ca có sẵn của Tuấn Anh sau khi đổi dữ liệu, không tính lại.

## Mapper

| Mapper | Method | Nguồn → đích | Hàm viết tay bị thay |
|---|---|---|---|
| `TopUpPaymentMapper` | `toResponse(Payment)` | `Payment` → `TopUpRequestResponse` | không có (mới) |
| `RideHistoryMapper` | thêm trường mã/toạ độ điểm lên và xuống | `RideRecord` + dữ liệu điểm → `RideHistoryResponse` | giữ mapper hiện có |

## Thay đổi thiết kế cần ghi (Schema change rule)

Đổi mã điểm (`tblStop.StopCode`) và tên/toạ độ ga là sửa **dữ liệu**, không đổi cột; vẫn ghi theo D9 vì Bảo là chủ bảng. Không có bảng hoặc cột nào bị bỏ ở C.
