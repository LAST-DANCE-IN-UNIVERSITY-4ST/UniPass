# PLAN — UNI-89 Rà soát passenger: tap, hành trình mô phỏng, biên lai timeline, thống kê chi tiêu

Spec: `.vibe/UNI-89/SPECS.md` APPROVED (`approve 1` 2026-11-13)
Framework: **Spring Boot** (`unipass-backend`, `unipass-spring-boot`) cho API thống kê và trường tạm giữ; **Next.js** (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`, i18n vi/en) cho màn hình.
Mode: UniBot `auto`. Có màn hình, nên dừng chờ `approve ui` ở bước 3a.

## 1. Phạm vi đã chốt

| Mã | Việc | Loại | Spec |
|---|---|---|---|
| C1 | Khối "Đang trên chuyến": kiểm thử; thêm "Tạm giữ X ₫" lấy từ backend (vé thời gian, miễn phí không hiện tiền) | kiểm thử + sửa nhỏ | Q10 a, Q11 |
| C1b | Hành trình mô phỏng trên bản đồ: icon bus/tàu chạy dọc đường nối trạm, nhãn "vị trí ước tính", tham số giây/chặng | mới (frontend) | Q9, Q9a, Q9b (1) |
| C2 | Biên lai sau tap-out: kiểm thử | kiểm thử | Q11 |
| C3 | Biên lai chi tiết trong lịch sử có timeline dọc: **đã có** trong `RideDetail` (lên → thời gian trên xe → xuống → cước). Chỉ kiểm thử và thêm ghi chú cho chuyến `EXIT_INFERRED` | kiểm thử + sửa nhỏ (đính chính so với SPECS 4.6) | Q11, 4.4 |
| C4 | Thống kê chi tiêu theo tháng/ngày/chuyến, bộ lọc chi tiết | mới (backend + frontend) | Q8, Q12 b, Q13, Q14–Q16, 4.8 |
| Tap | Kiểm tra luồng tap theo `srs-07` và luật khóa; thêm test cho chỗ thiếu | kiểm thử | Q2 a, Q3 a+b, Q6 c, Q7 |
| C5 | Bỏ | — | Q11 |
| D1–D6 | Làm lại dashboard tap cho nhân viên Transeco, Metro, FMC: bộ lọc, 8 chỉ số, 4 tab (Tổng quan, Chuyến đi, Giao dịch quẹt, Cần kiểm tra), ngăn chi tiết chuyến, CSV; 5 API mới dưới `/dashboard` | mới (backend + frontend) | 4.11 |
| G1–G4 | Làm lại màn quét AFC mô phỏng `/gate`: số thứ tự thiết bị từ đồng hồ (Q18), công tắc Máy vào/Máy ra do nhân viên bật (Q19 a), màn trạng thái lớn tự về chờ kèm âm báo (Q20) | sửa + mới (frontend) | 4.10 |
| S1–S4 | Làm lại sao kê ví `/wallet` (danh sách gom ngày, chi tiết ngăn kéo, bộ lọc, biên lai PNG) | mới (frontend) | 4.9 |

Không thêm bảng, không đổi cột, không migration. Không thư viện mới (`recharts`, `leaflet`, `antd`, `dayjs` đã có trong `frontend/package.json`).

## 2. Quy tắc thống kê (backend, một chỗ cộng tiền)

| Mục | Quy tắc | Spec |
|---|---|---|
| Chi chuyến | Cộng `FareAmountVnd` các chuyến `COMPLETED` hoặc `EXIT_INFERRED`, `CoverageType = STORED_VALUE`, `BusinessDate` trong [từ, đến] | Q12 b |
| Không tính | Chuyến `OPEN`, `TIME_PASS`, `FREE_ENTITLEMENT`, `UNPAID`, `CANCELLED`, `DISPUTED`, `FARE_FAILED` | Q12 b |
| Tách BUS/METRO | Theo `ModeId` (2 = METRO, còn lại = BUS), cùng cách `RideHistoryFilter` đang dùng | 4.8 |
| Chi mua vé | Cộng `AmountVnd` dòng sổ cái `TICKET_PURCHASE`, ngày theo `PostedAt` giờ Việt Nam | Q12 b, Q16 |
| Lọc mode/tuyến | Chi mua vé và "Đã hoàn" bị loại khỏi tổng; response có cờ `ticketExcludedByFilter` | Q14 |
| Đã hoàn | Cộng dòng `REFUND` trong kỳ, trả riêng `refundVnd`, **không trừ** vào tổng chi | Q15 a |
| Số chuyến, km | Đếm và cộng `DistanceM` (mét, số nguyên) của chuyến được tính | 4.8 |
| Kỳ trước | Cùng số ngày, liền trước `from`; backend trả tổng kỳ trước, app chỉ hiện chênh lệch | 4.8 |
| Biểu đồ | `series` theo ngày nếu kỳ ≤ 31 ngày, ngược lại theo tháng | 4.8 |
| Theo tuyến | `byRoute`: mã tuyến, tên, mode, số chuyến, số tiền, giảm dần theo tiền | 4.8 |
| Làm tròn | Không có. Không trung bình tiền. Tiền là số nguyên VND | CLAUDE.md |

Giả định kỹ thuật (không phải luật nghiệp vụ, đổi được ở bước 3): kỳ tối đa 366 ngày, quá thì `INVALID_KEY`. Dòng `REVERSAL` và `ADJUSTMENT` của quản trị chưa trừ vào thống kê; sẽ nêu trong `unipass-review`.

## 3. Functions

| Tên | Vào | Ra / lỗi | Spec |
|---|---|---|---|
| `SpendingSummaryService.summarize` | `transitAccountId`, `from`, `to`, `mode?`, `routeId?` | `SpendingSummaryResponse`; 403 `UNAUTHORIZED`, 404 `WALLET_NOT_FOUND`, 400 `INVALID_KEY` (from sau to, kỳ > 366 ngày) | §2 |
| `SpendingPeriodCalculator.previousWindow` / `granularity` | `from`, `to` | khoảng liền trước; `DAY` hoặc `MONTH` | §2 |
| `SpendingSummaryJdbcRepository` | khoảng, bộ lọc | tổng, chuỗi, theo tuyến, hoàn tiền | §2 |
| `RideHistoryMapper.toResponse` | `RideRecord` | thêm `heldAmountVnd` | Q10 a |
| `simulatedPosition` (frontend, thuần) | danh sách trạm (tọa độ), `elapsedMs`, `secondsPerStage`, trạm xuống nếu đã tap-out | tọa độ icon, chặng, đã dừng | Q9 |
| `buildSpendingCsv` (frontend, thuần) | danh sách chuyến | chuỗi CSV (không thêm thư viện) | Q16 |
| `spendingRangePreset` (frontend, thuần) | tên preset, hôm nay | `{from, to}` | 4.8 |

## 4. Files

### Backend (`server/src/main/java/vn/unipass/`)

| Path | Action | Spec |
|---|---|---|
| `controller/SpendingSummaryController.java` | Mới: `GET /wallets/{transitAccountId}/spending-summary`, kiểm tra chủ ví như `WalletController`, annotation tiếng Anh | §2 |
| `service/SpendingSummaryService.java`, `service/impl/SpendingSummaryServiceImpl.java` | Mới | §2 |
| `service/calculator/SpendingPeriodCalculator.java` | Mới (kỳ trước, độ chia) | §2 |
| `repository/SpendingSummaryJdbcRepository.java` | Mới | §2 |
| `dto/response/wallet/SpendingSummaryResponse.java` (+ lớp lồng) | Mới | §2 |
| `dto/response/ride/RideHistoryResponse.java` | Thêm `heldAmountVnd` | Q10 a |
| `domain/ride/RideHistoryFilter.java`, `controller/RideController.java`, `service/impl/RideHistoryServiceImpl.java`, `repository/RideJdbcRepository.java` | Thêm bộ lọc `routeId` cho `GET /rides/mine`, để danh sách chuyến của màn thống kê đúng tuyến đang lọc (phát hiện ở rà soát tĩnh: lọc theo chữ khớp cả tên tuyến và điểm dừng) | 4.8 |
| `mapper/RideHistoryMapper.java` | Không đổi chữ ký; trường cùng tên tự map, không viết tay | Q10 a |
| `constant/ResponseMessage.java` | Thêm `GET_SPENDING_SUMMARY_SUCCESS` | §3 |
| `docs/api/` | Xuất lại ở bước 4 | unipass-api-docs |

### Dashboard tap (4.11)

| Path | Action | Spec |
|---|---|---|
| `controller/StaffAnalyticsController.java` | Mới: `GET /dashboard/overview`, `/journeys`, `/journeys/{rideId}`, `/tap-events`, `/exceptions` (quyền `RIDE:READ` hoặc `GATE:TAP`) | 4.11 |
| `service/StaffAnalyticsService.java`, `service/impl/StaffAnalyticsServiceImpl.java` | Mới: kỳ tối đa 90 ngày không vượt hôm nay, nhân viên đơn vị bị khóa theo phương tiện, che mã hành khách, trạng thái chuyến | 4.11 Q22, Q23 |
| `repository/StaffAnalyticsJdbcRepository.java`, `domain/ride/StaffAnalyticsFilter.java` | Mới: các truy vấn tổng hợp | 4.11 |
| `dto/response/dashboard/StaffAnalyticsResponse.java`, `StaffJourneyResponse.java`, `StaffTapEventResponse.java`, `StaffExceptionResponse.java` | Mới (record) | 4.11 |
| `exception/ErrorCode.java`, `constant/ResponseMessage.java` | Thêm `RIDE_NOT_FOUND` và 5 thông điệp | 4.11 |
| `frontend/src/features/dashboard/**`, `types/dashboard.ts`, `services/dashboardService.ts`, `app/(dashboard)/dashboard/page.tsx` | Mới và sửa: màn thống kê mới thay `StaffTapDashboardPanel` (xóa) | 4.11 Q25 |
| `resources/db/migration/V42__tap_attempt.sql`, `repository/TapAttemptJdbcRepository.java`, `service/impl/TapAttemptRecorder.java`, `service/impl/TapServiceImpl.java` | Bảng `tblTapAttempt` ghi lượt quẹt bị từ chối (người dùng chọn R5 b, bảng vào P0): `processTap` bọc `try/catch AppException`, ghi bằng giao dịch riêng rồi ném lại lỗi gốc; không đổi logic giữ tiền, hoàn tiền, cước | 4.13 |
| `GET /dashboard/tap-stats` | Giữ nguyên ở backend (không còn nơi gọi ở giao diện) | 4.11 |

### Frontend (`frontend/src/`)

| Path | Action | Spec |
|---|---|---|
| `types/spending.ts`, `services/spendingService.ts` | Mới | §2 |
| `types/ride.ts` | Thêm `heldAmountVnd` | Q10 a |
| `app/(dashboard)/spending/page.tsx` | Mới | 4.8 |
| `features/spending/components/SpendingScreen.tsx`, `SpendingFilters.tsx`, `SpendingKpis.tsx`, `SpendingChart.tsx` (recharts), `SpendingByRoute.tsx`, `SpendingRideTable.tsx`, `SpendingTicketTable.tsx` | Mới | 4.8 |
| `features/spending/lib/spendingRange.ts`, `csv.ts` | Mới | 4.8, Q16 |
| `features/wallet/components/WalletPanel.tsx` | Thêm liên kết "Thống kê chi tiêu" | 4.8 |
| `features/wallet/components/WalletLedgerList.tsx` | Viết lại: gom theo ngày, dòng mới, bộ lọc nhanh, Xem thêm | 4.9 S1, S2, S4 |
| `features/wallet/components/StatementBillScreen.tsx`, `app/(dashboard)/wallet/transactions/[id]/page.tsx` | Mới: trang bill chi tiết giao dịch | 4.9 S3 |
| `features/gate/components/GateKiosk.tsx`, `features/gate/lib/deviceSeq.ts`, `features/gate/lib/tapOutcome.ts`, `features/gate/lib/beep.ts` | Mới: màn máy quét, số thứ tự thiết bị, nội dung kết quả quẹt, âm báo (Web Audio, không thêm thư viện) | 4.10 G1–G4 |
| `features/gate/components/GateTapPanel.tsx`, `app/(dashboard)/gate/page.tsx` | Sửa: dùng `nextDeviceSeq()`, bỏ hiển thị số thứ tự; trang dùng `GateKiosk` | 4.10 Q18, Q20 |
| `features/gate/components/GateContextForm.tsx`, `features/gate/lib/gateTripSession.ts`, `tests/components/gate/GateContextForm.test.tsx` | Xóa: wizard lên → xuống nhớ trong trình duyệt bị thay bằng công tắc (UNI-104 Q5 a được thay thế bởi 4.10) | 4.10 Q19 a |
| `features/wallet/lib/ledgerBillCache.ts` | Mới: nhớ dòng vừa bấm trong sessionStorage | 4.9 S3 |
| `features/wallet/components/LedgerEntryIcon.tsx` | Mới: icon và tông màu theo loại | 4.9 S2 |
| `features/wallet/lib/ledgerPresentation.ts` | Mới: gom theo ngày, dấu và số hiển thị, nhãn trạng thái (không cộng tiền) | 4.9 |
| `components/layout/navConfig.ts` | Chỉ khi `unipass-frontend` yêu cầu mục menu; mặc định không đổi | 4.8 |
| `features/ride/lib/journeySimulation.ts` | Mới | Q9 |
| `features/gate/components/RouteMap.tsx` | Thêm prop icon xe mô phỏng (divIcon bus/tàu) | Q9 |
| `features/ride/components/RideHistoryList.tsx` | `RideRouteMap` lấy trạm đến cuối tuyến cho chuyến `OPEN`, chạy mô phỏng, nhãn ước tính; thêm ghi chú không có tap-out cho `EXIT_INFERRED` trong timeline sẵn có | Q9, C3 |
| `features/card/components/PassengerJourneyCards.tsx` | Hiện "Tạm giữ X ₫" khi `STORED_VALUE` có `heldAmountVnd` | Q10 a |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Khóa mới | i18n |
| Biến cấu hình giây/chặng | `NEXT_PUBLIC_JOURNEY_SECONDS_PER_STAGE`, mặc định 5 (giả định UniBot). Thư mục `frontend/.env.example` bị chặn quyền đọc với agent, nên người dùng tự thêm một dòng vào file đó | Q9b |

## 5. Mapper

| Mapper file | Method | Source → target | Hàm viết tay thay thế |
|---|---|---|---|
| `RideHistoryMapper` | `toResponse` | `RideRecord.heldAmountVnd` → `RideHistoryResponse.heldAmountVnd` | Không có |

## 6. API docs

| Endpoint | Tag | Auth | Lỗi |
|---|---|---|---|
| `GET /wallets/{transitAccountId}/spending-summary` | Wallet | đăng nhập, chủ ví | 400 `INVALID_KEY`, 403 `UNAUTHORIZED`, 404 `WALLET_NOT_FOUND` |
| `GET /rides/mine` | Ride | thêm `heldAmountVnd` trong phản hồi | không đổi |

Bước 3: annotation `@Operation`, `@ApiResponses`, tiếng Anh. Bước 4: `unipass docs` đến `check=ok`, stage `docs/api/`.

## 7. Test files và lệnh (bước 4)

| Loại | File | Lệnh |
|---|---|---|
| Backend scenario | `server/src/test/java/vn/unipass/wallet/SpendingSummaryScenarioTest.java` (mới); thêm ca vào `ride/TapRideScenarioTest.java` và `wallet/RideHistoryScenarioTest.java` | `unipass test SpendingSummaryScenarioTest,TapRideScenarioTest,RideHistoryScenarioTest,RideWalletScenarioTest,NotificationRideScenarioTest` |
| Backend unit | `server/src/test/java/vn/unipass/service/calculator/SpendingPeriodCalculatorTest.java` (mới) | cùng lệnh |
| Frontend unit | `frontend/tests/features/ride/journeySimulation.test.ts`, `tests/features/spending/spendingRange.test.ts`, `tests/features/spending/csv.test.ts` | `cd frontend && npm run test -- <đường dẫn>` |
| Frontend màn hình | `tests/components/spending/SpendingScreen.test.tsx`, `tests/components/ride/RideDetail.test.tsx` (nếu chưa có), `tests/components/card/ActiveJourneyCard.test.tsx` | cùng lệnh |

Cần Docker và PostgreSQL cho backend. Nếu môi trường không chạy được, dừng và báo.

## 8. Đường dẫn overview (viết ở bước 4, chưa tạo)

| Chương | Đường dẫn |
|---|---|
| 1 | `docs/overview/chuong-1-co-so/tuan-anh/uni-89-passenger-spending-and-journey.md` |
| 2 | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-89-passenger-spending-and-journey.md` |
| 3 | `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-89-passenger-spending-and-journey.md` |

Chủ trang hỏi lại ở bước 4: C1b, C3 và tap thuộc Đo (Bảo), C4 thuộc Thu (Tuấn Anh); tên thư mục có thể đổi.
