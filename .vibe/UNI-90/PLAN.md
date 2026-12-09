# PLAN — UNI-90 Sửa tap-in lặp, ca đi và thiết bị trên xe, seed dữ liệu thật, flow mua vé, bộ test cực khó

Spec: `.vibe/UNI-90/SPECS.md` APPROVED (`approve 1` 2026-11-16). Mọi ô Answer đã điền.
Framework: **Spring Boot** (`unipass-backend`, `unipass-spring-boot`) giữ một công thức cước. **Next.js** (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`, `unipass-responsive-ui`, vi/en) và **Expo** (`mobile/`) chỉ hiển thị. FastAPI không đụng.
Mode: UniBot `auto`. Có màn hình nên dừng chờ `approve ui` (bước 3a).
Chủ sở hữu (sau Q25, Q26): Tuấn Anh làm Thu và Đo (tap, chuyến, tuyến, điểm dừng, cảnh báo gian lận đã chuyển về Bảo theo Q26 nên **không đụng**), Bảo giữ xác minh, đối tượng miễn giảm, cảnh báo gian lận, staff thống kê tap, tìm chuyến, tìm tuyến cho khách, Kiên giữ clearing.

## 1. Phạm vi và thứ tự làm (hạn 20/11, còn 4 ngày)

Thứ tự theo rủi ro tiền. P1 làm trước, nếu hết giờ thì P5 và P6 chuyển "designed, not built" và tôi báo trước, không cắt ngầm.

| Ưu tiên | Mã | Việc | Spec |
|---|---|---|---|
| P1 | A | Seed dữ liệu thật thay `NetworkDemoSeeder`; docker `up -d --build` seed đủ | S1–S9, R2, R3 |
| P1 | B | Xe buýt: `tblVehicle`, `tblVehicleAssignment`, ca đăng nhập, thiết bị trên xe, GPS suy điểm dừng | U1–U4, Q1 |
| P1 | C | Tap-in lặp theo ca đi: một chuyến, một lần tính; quên tap-out thì chốt rồi mở chuyến mới | Q1–Q8, Q24, T3 |
| P1 | D | Miễn Vành đai 1 khi cả điểm lên và điểm xuống trong Ring 1 | R1 b, R2, R3 |
| P2 | F | Bộ test cực khó X1–X14, bộ test clearing, bảng khoảng trống | Q18–Q21 |
| P3 | E1 | Flow mua vé web: chọn vé, ưu đãi Có/Không, CCCD, ảnh mặt, xác nhận, thanh toán ví + PIN, phát hành | Q10–Q17 |
| P4 | E2 | Cùng flow trên app `mobile/` | Q10 |
| P5 | G | Màn `/gate` hiện rõ chuyến, giờ xuất bến, ca xe | Q1, U5 |
| P6 | H | Làm lại giao diện staff xác thực căn cước và đối tượng (Bảo) | Q11 |

Đã xong ở bước 1–2 (không làm lại): `docs/database/van-ban-can-cu.md`, sửa `CLAUDE.md` và `00-phan-cong.md` (Q25, Q26), sửa quy tắc Ring 1 trong `00-danh-gia`, `02-organization-network` (R1).

Kích hoạt vé ở lần quẹt đầu **đã có** (`TicketLifecycleServiceImpl.activateOnFirstTapOnce`), Q17 giữ nguyên, chỉ thêm test.

## 2. Quy tắc nghiệp vụ chốt (bảng quyết định)

### 2.1 Xác định chuyến (TripKey)

| Loại | Thiết bị | TripKey | Nguồn |
|---|---|---|---|
| Bus thường | Đầu đọc trên xe, hai cửa (cửa lên `BOARDING`, cửa xuống `ALIGHTING`), `tblAfcDevice.VehicleId` | `VehicleAssignmentId` của ca đang chạy trên xe | U1, U3 |
| Metro | Cổng ga, `tblAfcDevice.StopId` | `<tuyến>:<chiều>:<giờ tàu gần nhất không muộn hơn giờ quẹt tại ga đó>` từ `tblMetroStationDeparture`; `weekday` hoặc `weekend` theo thứ của giờ quẹt, ngày lễ coi như ngày thường | Q1, T3 |
| BRT 01 | Cổng nhà chờ, `StopId` | Không có bảng giờ: lưới N phút | T3, S6 |
| Ngoài khung giờ chạy | — | Lưới N phút (`TAP_SAME_TRIP_MINUTES`, đề xuất 30) | T3 |

### 2.2 Tap-in khi thẻ đang có chuyến `OPEN` (O)

| Điều kiện | Kết quả | Nguồn |
|---|---|---|
| Không có O | Mở chuyến mới như hiện tại | — |
| O cùng `RouteId`, cùng TripKey (metro: cùng ga) | **Replay**: trả `ALLOW` cùng `rideId`, **không hold, không FARE_CHARGE**; ghi `tblTapEvent` `IN` với `IsRepeat = true` | Q3, Q4 |
| O khác tuyến, khác ca đi, hoặc (metro) khác ga | **Quên tap-out**: chốt O rồi mở chuyến mới | Q5, Q7 |
| Chốt O là ví buýt | Giữ nguyên hold, release 0, `ExitInferred`, điểm xuống = cuối tuyến | Q5, README Q8 |
| Chốt O là ví metro | **Một** `FARE_CHARGE`, cự ly ga lên → ga cuối variant, **không làm tròn**, ma trận cặp ga của QĐ 3316 Phụ lục III (2A ga 1→12 = 18,625) | Q6, Q7 |
| Chốt O là vé thời gian, miễn phí | Đóng `ExitInferred`, **không trừ tiền, không vào DTi** | Q8, README Q8 |
| Ví không đủ số dư hold của chuyến mới | Chốt O vẫn giữ; chuyến mới từ chối `INSUFFICIENT_BALANCE`, rollback cả hai | UNI-27 Q2 |
| Quẹt cùng `(deviceId, deviceSeq)` | Phát lại kết quả đã lưu (đã có) | `07-afc` dòng 309 |

Lưới N phút áp cho metro/BRT ngoài giờ: O cùng `RouteId`, cùng chiều, cùng ga lên, `tappedAt − BoardedAt < N` thì coi là cùng chuyến.

### 2.3 Tap-out

| Điều kiện | Kết quả | Nguồn |
|---|---|---|
| Có O và đúng tuyến, đúng ca | Tính như hiện tại (release, hoặc FARE_CHARGE metro) | Q24 |
| Có O của chuyến 2 nhưng cổng/xe thuộc chuyến 1 đã `EXIT_INFERRED` | **Từ chối** `INVALID_TAP_OUT_LOCATION`, chuyến 1 và chuyến 2 giữ nguyên | Q24 |
| Không có O, thẻ đã có chuyến vừa đóng cùng ca | Trả chuyến đã đóng (idempotent, đã có) | Q24 |

### 2.4 Miễn Vành đai 1 (R1 b)

Miễn khi: xe buýt trợ giá (7 tuyến Transerco và BRT_01, R3), không phải buýt du lịch, ngày trong 01/07/2026–30/06/2027, và **cả `OriginStopId` lẫn `DestinationStopId`** có `ZoneCode = RING1`. Vành đai 1 = 9 phường (R2).

| Bước | Hành vi |
|---|---|
| Tap-in | Không biết điểm xuống, nên **hold như bình thường** |
| Tap-out, cả hai đầu RING1 | `FARE_RELEASE` bằng **toàn bộ** hold, cước 0, `FareStatus = WAIVED` |
| Tap-out, một đầu ngoài RING1 | Release phần dư như hiện tại |
| Quên tap-out | Giữ hold, như ví buýt thường (không có điểm xuống để chứng minh) |

Câu **O1** (mục 9) hỏi cách ghi `CoverageType` của chuyến được miễn.

### 2.5 Ca xe buýt

Một `VehicleId` có tối đa **một** ca `ACTIVE` (`EndAt is null`). Đăng nhập ca mới khi ca cũ chưa đăng xuất: ca cũ tự đóng `AUTO_ENDED`, rồi mở ca mới. Xe chưa có ca: tap bị từ chối `DEVICE_NO_ACTIVE_SHIFT`. Điểm dừng: nearest `Haversine` trong `GPS_STOP_RADIUS_METERS` (100) của biến thể ca đang chạy, ngoài bán kính thì `STOP_NOT_FOUND_BY_GPS`.

## 3. Functions

| Hàm | Lớp | Việc | Spec |
|---|---|---|---|
| `resolveTripKey` | `TripKeyCalculator` (calculator) | Giờ tàu gần nhất ≤ giờ quẹt, theo ngày thường/cuối tuần, trả TripKey hoặc rỗng | Q1, T3 |
| `isSameTripWindow` | `TripKeyCalculator` | Lưới N phút | T3 |
| `nearestStop` | `GpsStopMatcher` | Haversine, trả điểm gần nhất trong R hoặc rỗng | U2 |
| `isRing1Waived` | `Ring1WaiverCalculator` (sửa) | Cả hai đầu RING1, tuyến trợ giá, không du lịch, trong cửa sổ ngày | R1 b |
| `startShift`, `endShift`, `activeShiftOf` | `VehicleShiftService` | Đăng nhập, đăng xuất, tự đóng ca cũ | U1 |
| `decideTapIn` | `TapSessionResolver` (mới, `service.impl`, tách khỏi `TapServiceImpl`) | Trả `NEW`, `REPLAY`, `CLOSE_AND_OPEN` theo bảng 2.2 | Q3–Q8 |
| `closeForgottenRide` | `TapServiceImpl` (sửa `closeMissedAlight`) | Ví buýt giữ hold; ví metro một FARE_CHARGE; vé thời gian ExitInferred | Q5–Q8 |
| `releaseRing1Waiver` | `TapServiceImpl` | Release toàn bộ hold khi cả hai đầu RING1 | R1 b |
| `seed` | `RealNetworkSeeder` | Nạp mạng thật, xe, thiết bị | S1–S9 |

## 4. Files

### 4.1 Backend (`server/src/main/java/vn/unipass/`)

| Việc | File | Ghi chú |
|---|---|---|
| Mới | `service/calculator/TripKeyCalculator.java`, `service/calculator/GpsStopMatcher.java` | Số nguyên, không Spring, không đồng hồ (nhận thời gian vào) |
| Sửa | `service/calculator/Ring1WaiverCalculator.java` | Từ "điểm lên" thành "cả hai đầu" |
| Mới | `entity/Vehicle.java`, `entity/VehicleAssignment.java` | `tblVehicle`, `tblVehicleAssignment` |
| Mới | `repository/VehicleRepository.java`, `repository/VehicleAssignmentRepository.java` | |
| Mới | `service/VehicleShiftService.java`, `service/impl/VehicleShiftServiceImpl.java` | |
| Mới | `controller/VehicleShiftController.java` | `/vehicle-shifts` |
| Mới | `dto/request/shift/StartShiftRequest.java`, `dto/response/shift/VehicleShiftResponse.java`, `mapper/VehicleShiftMapper.java` | MapStruct |
| Mới | `service/impl/TapSessionResolver.java` | Tách logic quyết định ra khỏi `TapServiceImpl` (830 dòng) |
| Sửa | `service/impl/TapServiceImpl.java` | Dùng resolver, replay, close, Ring 1 (b), thiết bị xe |
| Sửa | `dto/request/tap/TapRequest.java` | Thêm `lat`, `lng` tùy chọn; `routeId`, `stopId` thành tùy chọn khi thiết bị là xe |
| Sửa | `dto/response/tap/TapResponse.java` | Thêm `tripKey`, `tripDepartTime`, `routeName`, `repeatTap`, `vehiclePlate` (màn AFC, Q1) |
| Sửa | `domain/ride/RideRecord.java`, `domain/ride/TapRecord.java`, `repository/RideJdbcRepository.java`, `repository/TapEventJdbcRepository.java` | Cột `TripKey`, `IsRepeat` |
| Sửa | `entity/AfcDevice.java` | `DoorRole` |
| Mới | `config/TapProperties.java` | `gpsStopRadiusMeters`, `sameTripMinutes` |
| Sửa | `exception/ErrorCode.java`, `dto/response/ResponseMessage` (enum) | `DEVICE_NO_ACTIVE_SHIFT`, `STOP_NOT_FOUND_BY_GPS`, `INVALID_TAP_OUT_LOCATION` nếu chưa có |
| Mới | `database/RealNetworkSeeder.java` | Thay `NetworkDemoSeeder` |
| **Xóa, chờ bạn xác nhận** | `database/NetworkDemoSeeder.java`, `test/.../network/NetworkDemoSeederTest.java` | S1 |
| Sửa nếu tham chiếu mã demo | `database/WalletDemoSeeder.java`, `TicketDemoSeeder.java`, `ClearingDemoSeeder.java`, `NamedDemoPassengerSeeder.java` | S2 |
| Sửa | `service/impl/StaffTapDashboardServiceImpl.java`, `service/impl/RideQueryImpl.java` | Chỉ nếu cần cột `TripKey` (đọc ở bước 3) |

### 4.2 Migration (`server/src/main/resources/db/migration/`), số tiếp theo **V44**

`V44__vehicle_shift_trip.sql`: **chỉ thêm**, không bỏ, không đổi tên.

| Thay đổi | Chi tiết |
|---|---|
| `create table tblVehicle` | Theo `02-organization-network.md` §4.9 (`PlateNo` là nhãn "Xe 01-01", không phải biển thật) |
| `create table tblVehicleAssignment` | Theo §4.10, thêm `DepartTime time` (U1) và `EndReason varchar(12)` |
| Chỉ mục duy nhất một ca ACTIVE | `on tblVehicleAssignment (VehicleId) where EndAt is null` |
| `tblAfcDevice` | Thêm `DoorRole varchar(10)` null (`BOARDING`, `ALIGHTING`); thêm khóa ngoại `VehicleId → tblVehicle` và chỉ mục (khóa ngoại tự cần chỉ mục) |
| `tblRide`, `tblTapEvent` | Thêm `TripKey varchar(60)` null; `tblTapEvent.IsRepeat boolean not null default false` |
| `tblRide` | Không thêm chỉ mục duy nhất theo `TripKey`: `UX_tblRide_OneOpenPerMedium` đã chặn hai chuyến OPEN, và một khách xuống rồi lên lại cùng chuyến là hợp lệ |
| Ghi nhật ký thiết kế | `docs/database/02-organization-network.md` ("Nhật ký thay đổi thiết kế"), `07-afc-events-rides.md`, `00-danh-gia-va-pham-vi.md` (thêm hai bảng vào P0), `SPECS.md`, `DELIVERY.md` |

Câu **O2** (mục 9): `tblVehicleAssignment.DriverStaffId` cần `tblStaff`. Nhân viên có sẵn vai trò nào để làm tài xế demo?

### 4.3 Biến môi trường

Thêm cùng một thay đổi vào `.env.example`, `KEYS` của `scripts/init-env.mjs`, `docker-compose.yml`, `application.properties` (không giá trị mặc định trong `@Value`):

| Biến | Mẫu | Việc |
|---|---|---|
| `GPS_STOP_RADIUS_METERS` | `100` | U2 |
| `TAP_SAME_TRIP_MINUTES` | `30` | T3 |

Bỏ `SEED_NETWORK_DEMO` khỏi bốn nơi trên. `scripts/init-env.mjs` **chỉ thêm biến mới, không ghi đè biến đã có** (S9): đọc lại script ở bước 3 và sửa nếu hiện đang ghi đè.

### 4.4 Dữ liệu seed

| File | Việc |
|---|---|
| `seed/metro-hanoi-timetable.json` | Chuẩn cho Metro 2A (12 ga) và 3.1 (8 ga) có dấu: tên ga, tọa độ, giờ tàu. Cự ly: 2A ga 1→2 = 700 m, ga 1→12 = 12.500 m (S5); các ga giữa và tuyến 3.1 chim bay cộng dồn, ghi "suy ra" (S4) |
| `seed/transerco-route-stops.json`, `transerco-terminal-timetable.json`, `transerco-terminal-places.json` | 7 tuyến bus: mỗi chiều A/B một `tblRouteVariant`, mỗi điểm dừng một `tblStop`, cự ly chim bay cộng dồn (S3, S4). Số xe mỗi tuyến = `vehicleCount` thật (U3) |
| `seed/hanoi-real-network.json` | Chỉ còn lấy `BRT_01` (S6). Bỏ `METRO_2A`, `METRO_3A` |
| `seed/hanoi-ring1-wards.json` (mới) | Ranh giới 9 phường từ OpenStreetMap (R2), tạo **một lần bằng tay** qua `scripts/build-ring1-wards.mjs`, commit kết quả. Đây là lần dùng Overpass thứ hai, đã được duyệt ở R2. Nếu Overpass không trả được thì `ZoneCode` để `OUTSIDE` và tôi báo |
| Tên | Tên tuyến, ga, điểm dừng giữ nguyên dấu tiếng Việt như file thật và không hiển thị lên màn các tên "suy ra" (S4) |

### 4.5 Frontend (`frontend/src/`) và mobile (`mobile/src/`)

| Việc | File |
|---|---|
| Gate: ca xe | mới `features/gate/components/BusShiftLoginPanel.tsx`, `BusDoorReader.tsx`; sửa `GateKiosk.tsx`, `GateTapPanel.tsx`, `TapResultBanner.tsx`, `AfcTapToast.tsx`; hiện Tuyến, Chiều, Giờ xuất bến, Biển xe, trạng thái ca, `NO_ACTIVE_SHIFT` |
| Gate: service | sửa `services/tapService.ts`, `services/networkCatalogService.ts`; mới `services/vehicleShiftService.ts` |
| Mua vé | sửa `features/tickets/components/BuyTicketFlow.tsx`, `OrderSummary.tsx`; mới `PurchaseEntitlementStep.tsx`, `PurchaseIdentityStep.tsx`, `PurchaseFaceStep.tsx`, `PurchaseConfirmStep.tsx`, `PurchasePayStep.tsx` |
| Mua vé trên app | sửa `mobile/src/features/tickets/BuyTicket.tsx`; thêm các bước tương ứng; `npm run sync-shared` cho phần dùng chung |
| Staff xác thực | sửa `features/identity/components/IdentityReviewPanel.tsx`, và màn duyệt đối tượng trong `features/entitlement/` (đọc tên file ở bước 3) |
| i18n | `vi`, `en` cho mọi chữ mới, không viết cứng tiếng Việt trong component |

Flow mua vé (Q10–Q17):

| Bước | Hành vi |
|---|---|
| 1 Chọn vé | Như hiện tại |
| 2 Ưu đãi | Hai lựa chọn **Có/Không**. Có: "tôi muốn nhận ưu đãi", chọn đối tượng, tải giấy tờ. Đã có hồ sơ `APPROVED` còn hiệu lực thì bỏ qua |
| 3 Căn cước | Dùng `IdentityVerifySection` hiện có. Hồ sơ `PENDING`: chặn vé ưu tiên và miễn phí, cho mua giá thường (Q12) |
| 4 Ảnh mặt | **Tải ảnh lên**, tối đa 3 tệp, mỗi tệp ≤ 5 MB, đúng logic hiện tại (Q11, Q13). Demo không so khớp khuôn mặt |
| 5 Xác nhận | Kích hoạt ở lần quẹt đầu tiên, giá vé, đối tượng, điều kiện sử dụng (Q14, Q17). Điều kiện sử dụng chỉ chứa câu có nguồn: QĐ 3316 Phụ lục I mục 3.1.1 (hiệu lực tính từ lần dùng đầu tiên, ngày lễ không cộng thêm), thông báo 28/08/2026 (dùng được trên buýt trợ giá và hai tuyến metro), trang pbgdpl 26/06/2026 |
| 6 Thanh toán | Trừ **Ví UniPass** và xác nhận **PIN ví**. Thiếu số dư: sang nạp ZaloPay rồi quay lại (Q15). Vé giá 0: bỏ bước này, vẫn gọi API phát hành (Q16) |
| 7 Phát hành | Hiện QR động như hiện tại |

## 5. Mapper

| Mapper | Method | Nguồn → đích | Hàm viết tay bị thay |
|---|---|---|---|
| `VehicleShiftMapper` (mới) | `toResponse` | `VehicleAssignment` + `Vehicle` + `RouteVariant` + `Route` → `VehicleShiftResponse` | Không có, hàm mới |
| `TapResponse` | Giữ builder hiện tại trong `TapServiceImpl` | `RideRecord`/`TapRecord` | **Không thay đổi kiểu**, đã tồn tại. Nếu bước 3 thấy builder copy trường thực thể thì chuyển sang mapper, cùng mapper `VehicleShiftMapper` hoặc `TapResponseMapper` |

## 6. API docs (`unipass-api-docs`)

| Endpoint | Tag | Công khai | Mã lỗi nghiệp vụ |
|---|---|---|---|
| `POST /vehicle-shifts` (đăng nhập ca) | Tap & Ride | Không, quyền nhân viên | 404 xe/biến thể, 409 xe đang có ca (nếu không tự đóng), 422 lượt xuất bến không tồn tại |
| `POST /vehicle-shifts/{id}/end` | Tap & Ride | Không | 404, 409 ca đã đóng |
| `GET /vehicle-shifts/active?deviceId=` | Tap & Ride | Không | 404 |
| `POST /taps` (đổi) | Tap & Ride | Theo cấu hình hiện tại | `DEVICE_NO_ACTIVE_SHIFT`, `STOP_NOT_FOUND_BY_GPS`, `INVALID_TAP_OUT_LOCATION` |

Nhóm trong `OpenApiConfig` giữ nhóm hiện có của tap. Bước 4: `scripts/unipass.sh docs`, stage `docs/api/`.

## 7. Test files và lệnh (bước 4)

Lệnh (chạy trên máy bạn, vì máy này không có Docker và Postgres): `bash scripts/unipass.sh test TripKeyCalculatorTest,GpsStopMatcherTest,Ring1WaiverCalculatorTest,VehicleShiftScenarioTest,TapTripScenarioTest,TapHardCaseScenarioTest,ClearingHardCaseScenarioTest,RealNetworkSeederTest,TapRideScenarioTest,NetworkCatalogScenarioTest,NotificationRideScenarioTest`. Frontend: `cd frontend && npx tsc --noEmit && npx vitest run` (một lần), mobile: `cd mobile && npm run typecheck && npm test`.

| File test | Loại |
|---|---|
| `service/calculator/TripKeyCalculatorTest`, `GpsStopMatcherTest`, `Ring1WaiverCalculatorTest` | Đơn vị, không Spring |
| `ride/VehicleShiftScenarioTest` | Ca xe, hai thiết bị, GPS |
| `ride/TapTripScenarioTest` | Replay, quên tap-out, chuyển bus ↔ metro, đua luồng |
| `ride/TapHardCaseScenarioTest` | X-case cực khó, ca chưa làm được: `@Disabled("GAP-nn")` (Q18) |
| `clearing/ClearingHardCaseScenarioTest` | Settlement, statement, duyệt hai cấp, bù trừ |
| `network/RealNetworkSeederTest` | Seed đủ: 7 tuyến bus, 2 tuyến metro, BRT, xe, thiết bị, khớp số trong file JSON |
| Sửa `network/NetworkScenarioSupport`, `TapRideScenarioTest`, `NetworkCatalogScenarioTest`, `NotificationRideScenarioTest` | Thay mã demo bằng mã thật |
| Frontend `features/tickets/*.test.tsx`, `features/gate/*.test.tsx` | Từng bước mua vé, panel ca xe |

## 8. Đường dẫn overview (viết ở bước 4, chưa tạo)

- `docs/overview/chuong-1-co-so/bao/uni-90-tap-ca-di-va-thiet-bi-tren-xe.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-90-tap-ca-di-va-thiet-bi-tren-xe.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-90-tap-ca-di-va-thiet-bi-tren-xe.md`

(Thư mục `bao/` là tên cũ của module Đo; nếu `unipass-overview-docs` yêu cầu thư mục theo người phụ trách mới thì đổi sang `tuan-anh/`. Quyết ở bước 4.)

## 9. Câu hỏi mở trước bước 3

| # | Câu | Mặc định tôi sẽ làm nếu bạn không phản đối |
|---|---|---|
| O1 | Chuyến buýt ví được miễn Ring 1 (R1 b) ghi `CoverageType` thế nào cho clearing? Trước đây miễn Ring 1 ghi `FREE_ENTITLEMENT`, `WAIVED`, cước 0, và không vào DTi. Nay chuyến bắt đầu bằng hold ví | Đổi `CoverageType = FREE_ENTITLEMENT`, `FareStatus = WAIVED` lúc tap-out, hold hoàn toàn bộ. Như vậy clearing thấy đúng dạng cũ |
| O2 | Tài xế demo là ai? `DriverStaffId` cần `tblStaff` | Nhân viên Transerco có sẵn trong `StaffSeeder`, hoặc để `DriverStaffId` rỗng cho ca demo |

Ngoài hai câu trên, mọi việc đã có câu trả lời trong SPECS.

## 10. Chỉ thiết kế, chưa làm ("designed, not built")

QĐ 5290 mục 2 vé lượt theo cự ly tuyến (R4), giảm giá chuyển tuyến bus ↔ metro bằng ví (Q22), `tblVehicleAssignment` nguồn `SCHEDULE` và `MANUAL` (chỉ `DRIVER_LOGIN` được làm), đối soát GPS thật (demo bấm bản đồ), EMV, PostGIS, partition, treasury payout.

---

# Phần B — Hoàn tiền miễn giảm sau khi mua vé tháng (UNI-90, 17/11/2026)

Nguồn: `SPECS.md` mục 4b, 4c (R1 đến R15, `approve 1` ngày 17/11). Chỉ tạm dùng cho vé tháng (`DurationUnit = MONTH`), mọi loại kể cả đa phương thức.

## B1. Quy tắc chốt (trích SPECS 4c, không thêm số mới)

- Điều kiện vé: `ISSUED` hoặc `ACTIVE`, còn hiệu lực đến ngày duyệt, `RiderClassApplied = STANDARD`, `RefundedVnd = 0`, mua sau lúc khách nộp hồ sơ (`tblPassengerEntitlement.CreatedAt`) và trước lúc duyệt (R1, R3).
- Giá nhóm miễn giảm: hồ sơ `PRIORITY` thì giá `PRIORITY` của sản phẩm tại **ngày mua** (`tblTicketPrice`); hồ sơ `FREE` thì 0 (R2). Chênh lệch = giá đã trả − giá nhóm miễn giảm (không âm).
- Hoàn `R`: `ISSUED` = chênh lệch; `ACTIVE` = `FLOOR(chênh lệch × N ÷ T)` (R2 FLOOR, SPECS 4c). `N` = số ngày hiệu lực từ ngày duyệt trở đi tính cả ngày duyệt (ngày giờ Việt Nam), `T` = `ValidityDays`.
- Hoàn vào ví (`REFUND` ledger + `tblPayment` OUT, như `cancelTicket`), tự động cùng giao dịch với việc duyệt (R4, R5). Hoàn lỗi (ví không hoạt động...) thì bỏ qua vé đó, ghi log, **không** chặn việc duyệt.
- Mỗi vé một dòng, các dòng của một lần duyệt nằm trong một hóa đơn (R10). Khóa chống hoàn đôi: duy nhất `(PassengerTicketId, PassengerEntitlementId)` trên dòng hóa đơn.
- Phân bổ: phần tháng = giá chia theo ngày − phần hoàn của tháng; phần hoàn của tháng = `R` chia theo số ngày từ ngày hiệu lực hoàn (`RefundEffectiveFrom`) trở đi, số dư lớn nhất, hòa thì tháng sớm hơn (SPECS 4c, R12). Không đổi công thức DTi. Tháng nào bị trừ vượt phần tháng thì chặn ở phần tháng (không âm) và ghi log.
- Phần ngân sách bù nằm ngoài vé (R14), "designed, not built". Ca dư (R15): "designed, not built".

## B2. Functions

| Function | Nơi | Việc |
|---|---|---|
| `ConcessionRefundCalculator.refundVnd`, `daysFromApproval`, `refundShareByWindow` | `service/calculator` | Công thức số nguyên ở B1, không Spring |
| `ConcessionRefundService.refundOnApproval` | `service/impl` | Tìm vé đủ điều kiện, hoàn ví, ghi hóa đơn, publish thông báo |
| `ConcessionRefundService.getMyReceipt` | `service/impl` | Khách xem hóa đơn của chính mình |
| `ConcessionRefundService.mailViewOf` | `service/impl` | Dữ liệu dựng mail HTML cho hóa đơn |
| `RefundReceiptMailTemplate.render` | `security` | Dựng mail HTML + bản text từ `mail/refund-receipt.html` |
| `PassAllocationServiceImpl.allocateDueWindows` (sửa) | `service/impl` | Trừ phần hoàn của từng tháng |

## B3. Files

Backend (`server/src/main/java/vn/unipass/`):
- Mới: `service/calculator/ConcessionRefundCalculator.java`, `service/ConcessionRefundService.java`, `service/impl/ConcessionRefundServiceImpl.java`, `entity/ConcessionRefundReceipt.java`, `entity/ConcessionRefundLine.java`, `repository/ConcessionRefundReceiptRepository.java`, `repository/ConcessionRefundLineRepository.java`, `dto/response/refund/ConcessionRefundReceiptResponse.java`, `mapper/ConcessionRefundReceiptMapper.java`, `controller/ConcessionRefundReceiptController.java`, `security/RefundReceiptMailTemplate.java`.
- Sửa: `entity/PassengerTicket.java` (+ `refundedVnd`, `refundEffectiveFrom`), `repository/PassengerTicketRepository.java`, `service/impl/EntitlementReviewServiceImpl.java` (gọi hoàn sau khi duyệt), `dto/response/allocation/TimePassForAllocation.java`, `service/impl/SalesQueryServiceImpl.java`, `service/impl/PassAllocationServiceImpl.java`, `enums/NotificationTemplateCode.java`, `service/impl/EmailNotificationSender.java` (gửi HTML), `service/impl/NotificationDispatchServiceImpl.java` (mail HTML cho mã hoàn), `exception/ErrorCode.java`, `constant/ResponseMessage.java`, `config/OpenApiConfig.java` (đưa đường dẫn mới vào nhóm Thu), `service/calculator/NotificationFormats.java` nếu cần.
- Resource: `server/src/main/resources/mail/refund-receipt.html`.
- Migration **V49** (số tiếp theo; V47 chưa dùng): thêm 2 cột vào `tblPassengerTicket` rồi chuyển `DeletedAt`, `CreatedBy`, `UpdatedBy` về cuối bảng (quy tắc V48); bảng `tblConcessionRefundReceipt`, `tblConcessionRefundLine`, sequence số hóa đơn; 2 mẫu thông báo `TICKET_CONCESSION_REFUND` (IN_APP, EMAIL).

Frontend (`frontend/src/`): `features/refund/` (`components/RefundReceiptView.tsx`, `hooks/useRefundReceipt.ts`, `lib/refundReceiptApi.ts`, `types/refund.ts`), `app/(dashboard)/receipts/[id]/page.tsx`, `features/notifications/lib/notificationLink.ts` và `notificationMeta.ts` (mã mới), `features/ticket` buy flow: ghi chú chính sách hoàn tiền (`ConcessionRefundPolicyNote.tsx` đặt ở bước chọn miễn giảm và xác nhận đơn), vi/en dictionaries.

Mobile: **không làm** trong UNI-90. Mobile chưa có màn danh sách thông báo (chỉ có từ điển) nên không có chỗ để "bấm thông báo". Ghi "designed, not built".

## B4. Mapper

`ConcessionRefundReceiptMapper` (MapStruct): entity hóa đơn + dòng + tên sản phẩm → `ConcessionRefundReceiptResponse`. Chuỗi tiền/ngày là việc của giao diện; response chỉ mang số nguyên VND và ngày.

## B5. API docs

`GET /refund-receipts/{id}`: `@Tag`, `@Operation`, `@ApiResponses` (404 không thấy hoặc không phải của khách, 401, 403). Cuối bước 4 chạy `scripts/unipass.sh docs`.

## B6. Test (bước 4)

`ConcessionRefundCalculatorTest`, `PassAllocationRefundTest` (phân bổ trừ đúng tháng), `ConcessionRefundServiceTest` (mock repo), `RefundReceiptMailTemplateTest`, `ConcessionRefundScenarioTest` (cần Postgres), cập nhật `SchemaMigrationTest` (phiên bản 49). Frontend: `refundReceiptView.test.tsx`, `notificationLink` có mã mới.

## B7. Overview (viết ở bước 4)

`docs/overview/chuong-1-co-so/tuan-anh/uni-90-hoan-tien-mien-giam.md`, `chuong-2-phan-tich-thiet-ke/tuan-anh/uni-90-hoan-tien-mien-giam.md`, `chuong-3-cai-dat-kiem-thu/tuan-anh/uni-90-hoan-tien-mien-giam.md`; công thức vào `docs/database/08-revenue-clearing.md` và `docs/specs/kien/`; nhật ký thiết kế `docs/database/06`, `docs/database/08`.

## B8. Chỉ thiết kế, chưa làm ("designed, not built")

Luật chỉ mở kỳ cho tháng đã kết thúc (R15); dòng điều chỉnh âm cho kỳ clearing; luồng trợ giá ngân sách (R14); màn hóa đơn và thông báo trên mobile; tải PDF hóa đơn.

### B3a. Files added to the plan while coding (17/11/2026)

Backend: `service/calculator/TicketNumbers.java` (+ `refundReceiptNo`), `repository/TicketNumberJdbcRepository.java` (+ `nextRefundReceiptSequence`), `entity/TicketProduct.java` (maps the existing `DurationUnit` column, read only), `test/.../notification/NotificationUnitTest.java` (constructor of the dispatch service gained two parameters).
Frontend: `types/refund.ts`, `services/refundReceiptService.ts`, `features/refund/components/RefundReceiptView.tsx`, `app/(dashboard)/receipts/[receiptId]/page.tsx`, `features/tickets/components/ConcessionRefundPolicyNote.tsx`, `components/layout/navConfig.ts` (hidden passenger item so staff cannot open the page), `PurchaseBenefitStep.tsx`, `OrderSummary.tsx`, vi and en dictionaries.
Design choices: the mail button uses the first value of `CORS_ALLOWED_ORIGINS` as the web origin (no new variable). For a pass not yet tapped, `RefundEffectiveFrom` is left empty and means "from the activation day", because that day is not known yet.
Added 17/11/2026: `db/migration/V50__entitlement_vietnamese_names.sql` and `database/EntitlementCatalogSeeder.java` (Vietnamese names for the seven groups instead of the code). The schema test then expects version 50.

---

# Phần C — Bỏ luồng hoàn chênh lệch và chặn mua vé tháng khi hồ sơ chờ duyệt (UNI-90, 08/12/2026)

Nguồn: `SPECS.md` mục 4e (E1 đến E7, `approve 1` ngày 08/12/2026) và mục 5. Phần C **thay** phần B. Framework: Spring Boot (một backend), Next.js cho màn mua vé. Không có số tiền mới: mọi số mong đợi trích từ `SPECS.md` hoặc `CLAUDE.md`.

## C1. Quy tắc chốt (trích SPECS 4e, không thêm gì)

- Duyệt hồ sơ không còn hoàn tiền: không biên lai, không cộng ví, không thông báo `TICKET_CONCESSION_REFUND`. Phần còn lại của `approve` (`ValidFrom` theo ngày Việt Nam, `ENTITLEMENT_REVIEWED`) giữ nguyên (hành vi 1, 2).
- Khách có hồ sơ miễn giảm `PENDING` thì **không đặt được đơn có vé tháng** (`DurationUnit = MONTH`, mọi hạng giá). Vé ngày, vé tuần, vé lượt không bị chặn. Lỗi: 409 `ENTITLEMENT_REVIEW_PENDING` (E6, E7).
- Mở khóa ngay khi hồ sơ được duyệt, bị từ chối hoặc rút; không đặt hạn chờ riêng (E7). Vé đã mua trước đó giữ nguyên.
- Thứ tự kiểm tra trong `createOrder`: khách `FREE` đang hiệu lực vẫn nhận `ACTIVE_FREE_ENTITLEMENT_EXISTS` trước (theo mẫu `refuseWhenFreeEntitled`).
- Database bỏ: bảng `tblConcessionRefundReceipt`, `tblConcessionRefundLine`, sequence `SEQ_ConcessionRefundReceiptNo`, cột `RefundedVnd` và `RefundEffectiveFrom` của `tblPassengerTicket` và `CK_tblPassengerTicket_Refunded`, hai dòng mẫu `TICKET_CONCESSION_REFUND` (và các thông báo đã gửi theo mẫu đó, vì `tblNotification` có khóa ngoại tới mẫu). Giữ hoàn tiền khi hủy vé, chia doanh thu 4c, 4d, Ring 1.
- Khoản hoàn đã cộng vào ví trước đây (nếu có trong cơ sở dữ liệu cục bộ) vẫn ở `tblPayment` và sổ cái: sổ cái không bị sửa. Chỉ biên lai và dòng hoàn mất.

## C2. Functions

| Function | Nơi | Việc |
|---|---|---|
| `EntitlementService.hasPendingApplication(passengerId)` (mới, mặc định `false`) | `service/EntitlementService`, `EntitlementServiceImpl`, `DenyAllEntitlementService` | True khi có hồ sơ `PENDING` (dùng `PassengerEntitlementRepository.existsByPassengerIdAndApprovalStatus`, đã có). Module Đo (Bảo) cung cấp, module Thu (Tuấn Anh) gọi, như `hasValidFreeEntitlement` |
| `TicketOrderServiceImpl.refuseMonthlyPassWhenReviewPending` (mới, private) | `service/impl` | Trong `createOrder`, sau `refuseWhenFreeEntitled`: nếu có dòng vé tháng và `hasPendingApplication` thì ném `ENTITLEMENT_REVIEW_PENDING`, ghi `SystemLogService` WARN |
| `TicketPriceServiceImpl` (kệ vé, sửa) | `service/impl` | Điền `blockedByPendingReview` cho từng vé trên kệ: true khi vé tháng và khách có hồ sơ chờ. Frontend chỉ đọc cờ, không tự quyết quy tắc |
| `EntitlementReviewServiceImpl.approve` (sửa) | `service/impl` | Bỏ `refundAfterCommit`, `REFUND_ATTEMPTS`, phụ thuộc `ConcessionRefundService` |
| `TicketOrderServiceImpl.cancelTicket` (sửa) | `service/impl` | Hoàn `PricePaidVnd`, bỏ `getRefundedVnd` và câu "đã được hoàn đủ trước đó" |
| `PassAllocationServiceImpl`, `SalesQueryServiceImpl` (sửa) | `service/impl` | Bỏ đọc dòng hoàn và `TimePassForAllocation.refunds`; phân bổ như trước phần B |

## C3. Files

### C3.1 Backend (`server/src/main/java/vn/unipass/`)

**Xóa** (người vận hành đã đồng ý xóa theo danh sách này; mỗi lần xóa vẫn dừng để xác nhận danh sách cụ thể):
`controller/ConcessionRefundReceiptController.java`, `dto/response/refund/ConcessionRefundReceiptResponse.java`, `entity/ConcessionRefundLine.java`, `entity/ConcessionRefundReceipt.java`, `mapper/ConcessionRefundReceiptMapper.java`, `repository/ConcessionRefundLineRepository.java`, `repository/ConcessionRefundReceiptRepository.java`, `security/RefundReceiptMailTemplate.java`, `service/ConcessionRefundService.java`, `service/calculator/ConcessionRefundCalculator.java`, `service/impl/ConcessionRefundServiceImpl.java`, và `src/main/resources/mail/refund-receipt.html`.

**Sửa:**
- `entity/PassengerTicket.java` (bỏ hai cột), `service/impl/TicketOrderServiceImpl.java`, `service/TicketOrderService.java` (Javadoc), `controller/PassengerTicketController.java` (mô tả OpenAPI của hủy vé), `service/impl/EntitlementReviewServiceImpl.java`, `service/impl/PassAllocationServiceImpl.java`, `service/impl/SalesQueryServiceImpl.java`, `service/impl/NotificationDispatchServiceImpl.java` (bỏ nhánh mail hóa đơn), `service/calculator/NotificationDeepLink.java`, `enums/NotificationTemplateCode.java` (bỏ `TICKET_CONCESSION_REFUND`), `service/calculator/TicketNumbers.java` (bỏ `refundReceiptNo`), `repository/TicketNumberJdbcRepository.java` (bỏ `nextRefundReceiptSequence`), `constant/ResponseMessage.java` (bỏ `REFUND_RECEIPT_SUCCESS`), `exception/ErrorCode.java` (bỏ `REFUND_RECEIPT_NOT_FOUND`, thêm `ENTITLEMENT_REVIEW_PENDING` 409), `config/OpenApiConfig.java` (bỏ `/refund-receipts/**`), `service/EntitlementService.java`, `service/impl/EntitlementServiceImpl.java`, `service/impl/DenyAllEntitlementService.java`, `service/impl/TicketPriceServiceImpl.java`, `dto/response/ticket/TicketShelfPrice.java` (thêm `blockedByPendingReview`), `controller/TicketProductController.java` (chú thích OpenAPI cho cờ mới, nếu cần).
- `TicketNumberJdbcRepository` còn dùng cho số vé khác thì chỉ bỏ phần hóa đơn; kiểm tra khi code.

### C3.2 Migration (`server/src/main/resources/db/migration/`), số tiếp theo **V56**

`V56__drop_concession_refund.sql`, thứ tự: (1) xóa `tblNotification` dùng mẫu `TICKET_CONCESSION_REFUND`, (2) xóa hai dòng mẫu, (3) `drop table tblConcessionRefundLine`, `drop table tblConcessionRefundReceipt`, `drop sequence SEQ_ConcessionRefundReceiptNo`, (4) `drop constraint CK_tblPassengerTicket_Refunded` rồi `drop column RefundedVnd`, `RefundEffectiveFrom`. Không sửa V49 (đã chạy). Ba cột `DeletedAt`, `CreatedBy`, `UpdatedBy` vẫn ở cuối bảng (quy tắc V48). Hibernate `validate`: entity xóa cùng lúc. Ứng dụng vẫn kết nối bằng `unipass_app`, không cần quyền mới.

### C3.3 Frontend (`frontend/src/`)

**Xóa:** `app/(dashboard)/receipts/[receiptId]/page.tsx`, `features/refund/components/RefundReceiptView.tsx`, `features/tickets/components/ConcessionRefundPolicyNote.tsx`, `services/refundReceiptService.ts`, `types/refund.ts`.
**Sửa:** `features/tickets/components/PurchaseBenefitStep.tsx` và `OrderSummary.tsx` (bỏ khung hoàn tiền), `features/tickets/components/ProductPicker.tsx` (vé có `blockedByPendingReview` bị khóa chọn, hiện khung báo), `features/tickets/components/BuyTicketFlow.tsx` và `PendingPassNotice.tsx` (khung "chờ duyệt, chưa mua được vé tháng" theo E1, và hiện lỗi 409), `features/notifications/lib/notificationLink.ts`, `notificationMeta.ts`, `components/layout/navConfig.ts` (bỏ mục `refund-receipts`), `lib/i18n/dictionaries/vi.json` và `en.json` (bỏ khóa hoàn tiền, thêm khóa khung chờ duyệt, vi/en), `types/ticket.ts` (thêm `blockedByPendingReview` vào kiểu kệ vé), và bảng ánh xạ mã lỗi nếu có (xác nhận ở bước 3).
Lời trên màn viết theo quy tắc: xưng "bạn", không gạch dài, giọng tự nhiên.

### C3.4 Kiểm thử

**Xóa** (người vận hành đồng ý theo danh sách): `ConcessionRefundServiceImplTest`, `ConcessionRefundCalculatorTest`, `EntitlementReviewRefundFailureTest`, `ConcessionRefundScenarioTest`, `ConcessionRefundAllocationScenarioTest`, `RefundReceiptMailTemplateTest`, `frontend/tests/components/refund/RefundReceiptView.test.tsx`, `frontend/tests/components/tickets/ConcessionRefundPolicyNote.test.tsx`.
**Sửa:** `SchemaMigrationTest` (phiên bản 56, bỏ phần V49), `NotificationDeepLinkTest`, `NotificationUnitTest`, `SharedMailLayoutTest`, `EntitlementReviewSeniorTest` (bỏ mock hoàn), phép thử `notificationLink` của frontend.
**Thêm:** theo `TEST.md` phần C (không tạo ở bước này).

## C4. Mapper

Không thêm mapper. `ConcessionRefundReceiptMapper` bị xóa cùng DTO. `TicketShelfPrice` là `record` dựng trong `TicketPriceServiceImpl`, như hiện nay.

## C5. API docs (`unipass-api-docs`)

- Bỏ `GET /refund-receipts/{id}` khỏi OpenAPI, `docs/api/thu.md`, `docs/api/openapi.json` (sinh lại, không sửa tay).
- `POST` đặt đơn vé: thêm phản hồi 409 `ENTITLEMENT_REVIEW_PENDING` (chú thích tiếng Anh) trong `@ApiResponses` của controller đặt đơn.
- `GET` kệ vé: mô tả trường mới `blockedByPendingReview`.
- Cuối bước 4: `scripts/unipass.sh docs` đến khi `check=ok`, stage `docs/api/`.

## C6. Lệnh kiểm thử (bước 4)

Backend: `scripts/unipass.sh` chạy Maven với danh sách lớp chốt ở bước 3 (gồm lớp của đơn vé, duyệt hồ sơ, migration, thông báo, phân bổ), rồi toàn bộ một lần. Frontend: `npx tsc --noEmit` ở bước 3a; sau `approve ui`: `npm run lint`, `npx vitest run` trên các tệp liên quan, kiểm tra i18n và token thiết kế. Các ca cần Postgres dùng cơ sở `unipass_*_test`.

## C7. Overview (viết ở bước 4)

Viết lại ba trang cho đúng trạng thái "đã bỏ, thay bằng chặn mua": `docs/overview/chuong-1-co-so/tuan-anh/uni-90-hoan-tien-mien-giam.md`, `chuong-2-phan-tich-thiet-ke/tuan-anh/uni-90-hoan-tien-mien-giam.md`, `chuong-3-cai-dat-kiem-thu/tuan-anh/uni-90-hoan-tien-mien-giam.md`. Cập nhật thêm: `docs/database/06-ticket-sales.md` và `08-revenue-clearing.md` ("Nhật ký thay đổi thiết kế"), ERD và sơ đồ lớp trong `docs/specs/db/` (bỏ hai bảng), mục 6 của `SPECS.md` (dòng KHỚP SPEC phần B thành "đã thay bằng phần C"), `DELIVERY.md`, các trang `docs/report/` nhắc hai bảng (ghi ở `SESSION.md`), và ghi chú báo Tuấn Anh (chủ bảng).

## C8. Chỉ thiết kế, chưa làm ("designed, not built")

Hạn chờ cho việc chặn mua vé tháng (E7: không đặt hạn). Bù khi UniPass duyệt chậm quá 03 ngày làm việc (mẫu London 2024). Trần giá ngày và tuần (Sydney, London). Tính tiền theo chi tiêu cuối tháng (Seoul 2026). Hồi tố theo đợt chính sách. Cách B của TRAMOC (web, thẻ vật lý) không có bước chờ: UniPass chặn ở mọi kênh vì cùng đi qua `createOrder`.

## C9. Rủi ro đã thấy khi lập kế hoạch

- `tblNotification` tham chiếu `tblNotificationTemplate` (V39): phải xóa thông báo cũ trước khi xóa mẫu, nếu không migration lỗi. Việc này mất các thông báo hoàn tiền đã gửi (đã nêu ở SPECS mục 5).
- `NotificationTemplateCode` mất `TICKET_CONCESSION_REFUND`: còn dòng cũ thì đọc enum sẽ lỗi; bước (1) của V56 xử lý.
- `PassengerTicket` và các chỗ dựng vé bằng `builder` có thể đang dùng hai cột: tìm bằng biên dịch (`mvnw -o test-compile`) ở bước 3.
- Mã lỗi mới `ENTITLEMENT_REVIEW_PENDING` và câu báo cho khách đã được người vận hành chốt ở E1, E7.
