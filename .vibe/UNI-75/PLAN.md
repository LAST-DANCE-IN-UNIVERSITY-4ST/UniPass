# PLAN: UNI-75 — Thiết kế lại module Thu theo assets + hủy vé + job phân bổ + PIN ví + lịch sử chuyến đi

Framework: Spring Boot 3.4 (`server/`) + Next.js App Router (`frontend/`). Spec: `.vibe/UNI-75/SPECS.md` (12 câu hỏi, tất cả đã "theo đề xuất"/"làm theo đề xuất").

Không đổi công thức giá/DTi. Không đụng `service.calculator` nào (trừ việc *đọc* `RideJdbcRepository` đã có sẵn).

## 0. Ghi chú phạm vi liên module (theo Answer Q6, Q7)

- Mục "job phân bổ" (điểm 3) dùng **nguyên API đã có** của Kiên (`SettlementRunController`), chỉ thêm **màn hình** (không thêm cron thật — Answer Q5 = (b)). File UI nằm ở route Kiên đã dựng sẵn (`frontend/src/app/(dashboard)/settlement/page.tsx`, hiện là `PagePlaceholder`) — không tạo route song song, không đổi chủ sở hữu bảng `tblSettlementRun`/`tblClearingCalendar`/`tblSettlementTask`.
- Mục "lịch sử chuyến đi" (điểm 5) đọc `tblRide` qua `RideJdbcRepository` **đã có sẵn** trong `vn.unipass.repository` (viết từ UNI-100, dùng chung, không phải file riêng của Bảo) — chỉ thêm 1 method đọc phân trang theo tài khoản + 1 API `GET /rides/mine`. Không đụng logic ghép chuyến/tính cước (`service.calculator`, `RideFareCalculator`).
- Cả hai mục trên sẽ được ghi vào `docs/report/00-phan-cong.md` là "Tuấn Anh bổ sung hộ theo yêu cầu người dùng, không đổi chủ sở hữu bảng" (Answer Q6, Q7).
- Hoàn tiền khi hủy vé là **thay đổi quyết định đã chốt trước đó** trong `docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2 ("hoàn tiền cần duyệt 2 người" từng bị xếp ngoài phạm vi). Bước 4 phải ghi "Nhật ký thay đổi thiết kế" vào đúng file đó (Answer Q1).

## 1. Migration (Flyway)

**`V27__wallet_pin.sql`** (mới) — bảng `tblWalletPin`, 1–1 với `tblTransitAccount` (Answer Q8):

```sql
create table tblWalletPin (
  TransitAccountId uuid primary key references tblTransitAccount(TransitAccountId),
  PinHash varchar(100) not null,
  PinSetAt timestamptz not null,
  FailedAttempts smallint not null default 0,
  LockedUntil timestamptz null,
  UpdatedAt timestamptz not null default now()
);
```

Không cần migration nào cho hủy vé/hoàn tiền (trạng thái `CANCELLED`/`REFUNDED` đã có sẵn trong `tblPassengerTicket.Status`, `tblPayment.Purpose=REFUND`, `tblLedgerEntry.EntryType=REFUND` — theo `SPECS.md` mục 1).

## 2. Backend — Hủy vé & hoàn tiền (Answer Q1–Q4)

| File | Việc |
|---|---|
| `enums/IdempotencyScope.java` | Thêm `REFUND` (chống hủy/hoàn đôi khi bấm lại, đúng mẫu `WALLET_TOPUP`). Đặt tên `REFUND` (6 ký tự) chứ không phải `TICKET_CANCEL` (13 ký tự) — tên dài hơn `TICKET_ORDER`/`WALLET_TOPUP` (12 ký tự) sẽ làm giảm `IdempotencyKeys.CLIENT_KEY_MAX` cho **mọi** scope và làm vỡ 4 test biên có sẵn (`WalletTopUpScenarioTest`, `TicketOrderHttpScenarioTest`, `IdempotencyScenarioTest`, `IdempotencyKeysTest`) — tự phát hiện lúc viết plan, không phải lúc chạy test như lỗi F4 ở UNI-72 |
| `exception/ErrorCode.java` | Thêm `TICKET_NOT_CANCELLABLE` (409, "Vé không ở trạng thái được phép hủy"), `TICKET_ALLOCATION_LOCKED` (409, "Vé đã vào vòng phân bổ doanh thu, không thể hủy"), `PASSENGER_TICKET_NOT_FOUND` (404, "Không tìm thấy vé" — dùng khi vé không tồn tại hoặc không thuộc tài khoản đang gọi, đúng quy ước "mine" không lộ sự tồn tại của vé người khác) |
| `constant/ResponseMessage.java` | Thêm `TICKET_CANCELLED_SUCCESS` |
| `service/TicketOrderService.java`, `service/impl/TicketOrderServiceImpl.java` | Thêm `cancelTicket(UUID passengerTicketId, String idempotencyKey)` → `IdempotentResult<PassengerTicketResponse>`. Bọc qua `idempotencyService.execute(new IdempotencyRequest(REFUND, userId, idempotencyKey, fingerprint, 200), ...)`. Bên trong (`doCancelTicket`): tìm vé qua `PassengerTicketRepository`, kiểm tra sở hữu (`TransitAccountId` thuộc tài khoản đang đăng nhập, dùng `PassengerAccountService.findMine()` như `listMyTickets`), kiểm tra `Status == ISSUED` (ném `TICKET_NOT_CANCELLABLE` nếu khác — Answer Q2: chỉ vé chưa kích hoạt), kiểm tra `AllocationStatus IN (NOT_REQUIRED, PENDING)` (ném `TICKET_ALLOCATION_LOCKED` nếu khác — Answer Q3), gọi `ledgerService.post(transitAccountId, LedgerEntryType.REFUND, LedgerDirection.CR, ticket.getPricePaidVnd(), source)`, tạo `Payment` (`purpose=REFUND`, `direction=OUT`, `method=WALLET`, `status=SUCCEEDED`, `amountVnd=PricePaidVnd`, `ticketOrderId=null` vì không có cột tham chiếu ngược 1 dòng — gắn `transitAccountId`), set `ticket.status=CANCELLED`, save. Không đổi `tblTicketOrder.Status` (đơn giản hóa đã ghi trong SESSION.md: mỗi đơn demo hiện chỉ có 1 dòng/1 vé, không cần xử lý `PARTIAL_REFUND`) |
| `controller/PassengerTicketController.java` | Thêm `POST /passenger-tickets/{passengerTicketId}/cancel` nhận `@RequestHeader("Idempotency-Key")`, không gắn `@PreAuthorize` (đúng quy ước "mine" như các API khác trong file, Answer Q4: chỉ chủ tài khoản) |

Không cần mapper mới (tái dùng `TicketOrderMapper.toTicketResponse`).

## 3. Backend — PIN ví (Answer Q8–Q10)

| File | Việc |
|---|---|
| `entity/WalletPin.java` | Entity map `tblWalletPin` |
| `repository/WalletPinRepository.java` | JPA `findById(transitAccountId)` |
| `mapper/WalletPinMapper.java` | MapStruct: `WalletPin` → `WalletPinStatusResponse` (`isSet`, `lockedUntil`) |
| `dto/request/wallet/SetWalletPinRequest.java` | `currentPin` (tùy chọn — bắt buộc nếu đã có PIN, validate ở service không phải annotation), `newPin` (`@Pattern(regexp="\\d{6}")`, bắt buộc) |
| `dto/request/wallet/TopUpRequest.java` | Thêm field `pin` (`@Pattern(regexp="\\d{6}")`, bắt buộc) |
| `dto/response/wallet/WalletPinStatusResponse.java` | `isSet: boolean`, `lockedUntil: OffsetDateTime?` |
| `exception/ErrorCode.java` | `WALLET_PIN_NOT_SET` (409), `WALLET_PIN_INCORRECT` (400), `WALLET_PIN_LOCKED` (409), `CURRENT_PIN_INCORRECT` (400) |
| `constant/ResponseMessage.java` | `WALLET_PIN_SET_SUCCESS`, `GET_WALLET_PIN_STATUS_SUCCESS` |
| `service/WalletPinService.java`, `service/impl/WalletPinServiceImpl.java` | `setPin(transitAccountId, request)`: nếu đã có hàng `tblWalletPin` thì bắt `currentPin` đúng (`passwordEncoder.matches`) mới cho đổi (ném `CURRENT_PIN_INCORRECT`), nếu chưa có thì tạo mới không cần `currentPin`. `verifyPin(transitAccountId, pin)`: nếu chưa có hàng → `WALLET_PIN_NOT_SET`; nếu `LockedUntil` còn hiệu lực → `WALLET_PIN_LOCKED`; sai → tăng `FailedAttempts`, khóa 15 phút khi đạt 5 lần (Answer Q8), ném `WALLET_PIN_INCORRECT`; đúng → reset `FailedAttempts=0`. Dùng `PasswordEncoder` (bean `BCryptPasswordEncoder` có sẵn ở `AppConfig`, giống mật khẩu đăng nhập) để hash PIN, không lưu PIN gốc. `getStatus(transitAccountId)`: trả `WalletPinStatusResponse` |
| `controller/WalletPinController.java` | `POST /wallets/{transitAccountId}/pin` (set/đổi PIN), `GET /wallets/{transitAccountId}/pin` (trạng thái đã đặt PIN chưa) — ownership qua helper có sẵn trong `WalletController`/`WalletServiceImpl` |
| `service/impl/WalletServiceImpl.java` | `doTopUp(...)` gọi `walletPinService.verifyPin(transitAccountId, request.getPin())` làm bước đầu tiên bên trong hàm (chạy trong cùng giao dịch của `IdempotencyService.execute` — PIN sai làm rollback, lần gọi lại với cùng khóa sẽ chạy lại đúng theo cơ chế đã xác nhận ở `IdempotencyServiceImpl` dòng 56: "FAILED is never written here... if one is found the command runs again") |
| `controller/WalletController.java` | Không đổi chữ ký `topUp` (PIN đã nằm trong `TopUpRequest` body) |
| Giới hạn số tiền (Answer Q10) | `TopUpRequest.amountVnd`: thêm `@Min(10000)`, `@Max(20000000)`; service kiểm tra `amountVnd % 1000 == 0` (ném `INVALID_MONEY_AMOUNT` đã có sẵn trong `ErrorCode`, không thêm mã mới) |

## 4. Backend — Lịch sử chuyến đi (Answer Q7)

| File | Việc |
|---|---|
| `repository/RideJdbcRepository.java` | Thêm `countByAccount(UUID transitAccountId)`, `findByAccount(UUID transitAccountId, int limit, int offset)` (JDBC thuần, `order by BoardedAt desc`, đúng mẫu các method `aggregateByAccount` đã có trong cùng file) |
| `dto/response/ride/RideHistoryResponse.java` (mới) | `rideId`, `businessDate`, `routeCode`, `routeName`, `originStopName`, `destinationStopName`, `mode` (`BUS`/`METRO`), `boardedAt`, `alightedAt`, `distanceM`, `fareAmountVnd`, `paymentClass`, `coverageType`, `status` |
| `mapper/RideHistoryMapper.java` (mới) | MapStruct: `toResponse(RideRecord, routeNames: Map<Integer,String>, stopNames: Map<Integer,String>)` — mapper chỉ copy, không tự tra cứu tên (đúng quy ước mapper) |
| `service/RideHistoryService.java`, `service/impl/RideHistoryServiceImpl.java` (mới) | `listMine(int page, int size)`: lấy `transitAccountId` qua `PassengerAccountService.findMine()` (đúng mẫu `listMyTickets`), gọi `RideJdbcRepository`, gom `RouteId`/`OriginStopId`/`DestinationStopId` rồi `RouteRepository.findAllById`/`StopRepository.findAllById` một lần (tránh N+1, đúng lỗi F3 đã sửa ở UNI-72), trả `PageResponse<RideHistoryResponse>` |
| `controller/RideController.java` (mới) | `GET /rides/mine` — không gắn quyền riêng (đúng quy ước "mine") |
| `constant/ResponseMessage.java` | `LIST_RIDE_HISTORY_SUCCESS` |
| `config/OpenApiConfig.java` | Thêm tag `Ride`, thêm `/rides/**` vào `collectGroup` |

## 5. Frontend — Job lập lịch/chọn chạy phân bổ (Answer Q5, Q6)

Không gọi API mới, chỉ dùng API đã có của Kiên (`GET /settlement-runs`, `POST /settlement-runs`, `POST /{id}/calculations`, `POST /{id}/recalculations`, `GET /settlement-tasks`). Gắn nhãn rõ "không phải cron tự động — chạy ngay khi bấm" để không gây hiểu nhầm.

| File | Việc |
|---|---|
| `services/settlementService.ts` (mới) | `listRuns`, `createRun`, `calculateRun`, `recalculateRun`, `listTasks` |
| `types/settlement.ts` (mới) | DTO khớp `SettlementRunSummaryResponse`/`SettlementRunDetailResponse`/`SettlementTaskResponse` |
| `features/settlement/components/SettlementJobsPanel.tsx` (mới) | Bảng danh sách kỳ quyết toán (`FormPanel`), nút "Mở kỳ mới" (chọn tháng), mỗi dòng có nút "Tính toán"/"Tính lại" theo đúng trạng thái (`DRAFT` → Tính toán; `CALCULATED`/`REJECTED` → Tính lại), khối "Việc đang chờ bạn" từ `GET /settlement-tasks`. Theo mẫu `assets` (banner tiêu đề + card danh sách) |
| `app/(dashboard)/settlement/page.tsx` (sửa) | Thay `PagePlaceholder` bằng: nếu `currentUser.permissions` (từ `/auth/me`, đã có sẵn ở `authStore`) chứa `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` hoặc `STATEMENT:CONFIRM` → hiện `SettlementJobsPanel`; ngược lại giữ `PagePlaceholder` với dòng "Cần quyền vận hành bù trừ để xem mục này". Việc lọc quyền ở client chỉ là UX — API đã tự chặn 403 |

## 6. Frontend — Hủy vé

| File | Việc |
|---|---|
| `services/ticketOrderService.ts` | Thêm `cancelTicket(passengerTicketId, idempotencyKey)` |
| `features/tickets/components/MyTicketsList.tsx` | Thêm nút "Hủy vé" trên mỗi dòng có `status === "ISSUED"` (các trạng thái khác ẩn nút, đúng Answer Q2). Bấm → `Popconfirm` xác nhận (có ghi rõ số tiền sẽ hoàn) → gọi `cancelTicket` với khóa ổn định theo mẫu `useRef` của `WalletTopUpForm` (một lần bấm = một khóa, giữ nguyên khi bấm lại do lỗi mạng) → thành công thì cập nhật dòng sang "Đã hủy", gọi lại `onTopUp`-tương đương để số dư ví làm mới |

## 7. Frontend — PIN ví + validate số tiền chặt

| File | Việc |
|---|---|
| `services/walletService.ts` | Thêm `getWalletPinStatus`, `setWalletPin`; `topUpWallet` thêm tham số `pin` |
| `features/wallet/components/WalletPinSetupForm.tsx` (mới) | Form đặt/đổi PIN 6 số (2 ô nhập PIN mới + xác nhận trùng khớp ở phía client, cộng `currentPin` nếu `isSet=true`). Theo `FormPanel` |
| `features/wallet/components/WalletTopUpForm.tsx` (sửa) | Trước khi gọi `topUpWallet`: nếu `GET pin status` trả `isSet=false` → mở `WalletPinSetupForm` trước (giống MoMo bắt đặt PIN lần đầu); nếu đã có PIN → thêm bước nhập PIN (modal 6 ô số kiểu MoMo, dùng `Input.OTP` của antd v6) sau khi bấm "Nạp tiền", trước khi gọi API. Giữ nguyên cơ chế `attemptRef` idempotency key đã có (không đổi khi chỉ nhập lại PIN cho cùng số tiền) |
| Validate số tiền (Answer Q10) | `InputNumber`: `min={10000}` `max={20000000}` `step={1000}` `precision={0}`; `parser` chỉ giữ ký tự số (đã có từ UNI-72, giữ nguyên); thêm `rules`: bắt buộc, là số nguyên, bội số 1.000, trong khoảng 10.000–20.000.000 — hiện lỗi rõ ràng bằng tiếng Việt cho từng điều kiện (không chỉ 1 thông báo chung) |

## 8. Frontend — Lịch sử chuyến đi

| File | Việc |
|---|---|
| `services/rideService.ts` (mới) | `listMyRides(page, size)` |
| `types/ride.ts` (mới) | DTO khớp `RideHistoryResponse` |
| `features/ride/components/RideHistoryList.tsx` (mới) | Danh sách chuyến đi dạng card/bảng (tuyến, ga đi/đến hoặc không có với bus, giờ lên/xuống, cước, trạng thái) — thay `PagePlaceholder` ở `app/(dashboard)/history/page.tsx` (route đã có từ trước theo UNI-72 PLAN.md, trước đó cố tình không đụng) |

## 9. Thiết kế lại theo mẫu `assets/` (Answer Q11, Q12 — áp dụng 6 màn: vé, thẻ/QR, ví, gợi ý vé, hồ sơ, lịch sử chuyến đi)

Giữ đúng bố cục/màu/gradient của mẫu; thay minh họa chi tiết (tháp rùa, xe buýt vẽ tay) bằng icon/pattern hình học đơn giản cùng tông màu (Answer Q11a) — không có file ảnh nguồn nào để chèn trực tiếp.

| File | Việc |
|---|---|
| `styles/tokens.css` | Thêm token mới: `--gradient-hero` (từ `--color-primary-dark` tới `--color-primary`), `--color-primary-deep` (xanh đậm hơn, đúng tông mẫu), giữ nguyên các token cũ (không xóa) |
| `lib/theme/antd-theme.ts` | Cập nhật cùng lúc theo token mới (bắt buộc đổi cả 2 file cùng diff theo `unipass-frontend`) |
| `components/layout/HeroBanner.tsx` (mới) | Banner gradient bo góc lớn, icon tròn bên trái, nội dung bên phải, có thể nhận `illustration?: ReactNode` (SVG hình học đơn giản, ví dụ dải sóng + hình khối tượng trưng mái cong, không vẽ chi tiết địa danh thật) — dùng cho Ví điện tử, trang Mua vé |
| `components/layout/StepperNav.tsx` (mới) | Thanh bước ngang (chấm tròn số thứ tự + nhãn + đường nối), dùng cho luồng mua vé (2 bước: Chọn loại vé → Xác nhận & thanh toán — đơn giản hơn 4 bước trong mẫu vì vé thời gian của hệ thống không cần "thông tin hành trình") |
| `features/wallet/components/WalletPanel.tsx` | Thay khối số dư hiện tại bằng `HeroBanner` (số dư nổi bật, nhãn "Tài khoản đã xác thực") |
| `features/tickets/components/TicketsScreen.tsx`, `ProductPicker.tsx`, `OrderSummary.tsx` | Thêm `StepperNav` ở đầu, đổi `HeroBanner` cho phần giới thiệu "Mua vé phương tiện công cộng" |
| `features/card/components/MyCardPanel.tsx` | Khung QR theo đúng card trong mẫu (viền chấm bo góc, đồng hồ đếm ngược nổi bật hơn, khối "Lưu ý khi sử dụng") |
| `features/recommendations/components/RecommendationCard.tsx`, `app/(dashboard)/profile/page.tsx` | Áp token/màu mới cho nhất quán (không đổi cấu trúc nội dung, chỉ áp style) |

## 10. API docs

`unipass-api-docs`: annotate 3 endpoint mới (`POST /passenger-tickets/{id}/cancel`, `POST`/`GET /wallets/{id}/pin`, `GET /rides/mine`) bằng tiếng Anh ở bước 3; chạy `node scripts/export-openapi.mjs`/`scripts/unipass.sh docs` ở bước 4.

## 11. `docs/overview/` (tạo ở bước 4)

- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-75-huy-ve-pin-vi-lich-su-chuyen-di.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-75-huy-ve-pin-vi-lich-su-chuyen-di.md`
- Cập nhật `docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2: ghi "Nhật ký thay đổi thiết kế" — bỏ "hoàn tiền" khỏi mục ngoài phạm vi, ghi rõ quyết định mới (hoàn 100% tự động, không duyệt, chỉ áp dụng vé `ISSUED` chưa kích hoạt) và ngày/lý do (theo yêu cầu UNI-75).
- Cập nhật `docs/report/00-phan-cong.md`: ghi chú Tuấn Anh làm hộ 2 phần (lịch sử chuyến đi của Bảo, UI job của Kiên) theo yêu cầu người dùng.

## Lệnh test (chạy ở bước 4)

- Backend: `cd server && ./mvnw test -Dtest=TicketCancelScenarioTest,WalletPinScenarioTest,WalletTopUpScenarioTest,RideHistoryScenarioTest`
- Frontend: `cd frontend && npm test` + `npm run build` một lần trước `approve 4`
