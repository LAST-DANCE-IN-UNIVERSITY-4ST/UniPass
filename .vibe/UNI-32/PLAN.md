# Plan: UNI-32 — Hồ sơ thẻ cứng, SalesQuery, chia DTi, chia theo tháng, job phân bổ (hợp T10–T14)

Spec: `.vibe/UNI-32/SPECS.md` (`APPROVED`, Q1 đến Q5 theo đề xuất).
Framework: Spring Boot 3.4, Java 21 (`unipass-spring-boot`, `unipass-backend`). Không migration (V08, V11 đã có đủ cột). Một endpoint HTTP mới (nhóm A). Nhóm B, C, D, E không có endpoint — nội bộ hoặc liên module qua interface, giống `RideWalletService`/`TicketLifecycle`.
Lệnh test (từ `server/`, qua `scripts/unipass.sh test`): `DtiAllocationCalculatorTest,PhysicalCardRequestMapperTest,PassAllocationMapperTest,PhysicalCardRequestScenarioTest,SalesQueryScenarioTest,PassAllocationScenarioTest`, rồi cả bộ ở bước 4.

Số đã chốt dùng trong test (không tính lại, trích `SPECS.md` §1.C3, §1.D3): 300.000/216.585+83.415; 500.000 buýt-metro/209.924+290.076; vé tháng 500.000 kích hoạt 15/10/283.333+216.667.

## A — Hồ sơ xin thẻ cứng (T10, spec §1.A, Q1, Q3(2), Q4)

| # | File | Nội dung |
|---|---|---|
| A1 | `enums/PhysicalCardRequestStatus.java` | `SUBMITTED, APPROVED, REJECTED, PRODUCING, SHIPPED, READY_PICKUP, ACTIVATED` (V08 `CK_tblPhysicalCardRequest_Status`). Task chỉ tạo ở `SUBMITTED` (Q3(2)) |
| A2 | `enums/PhysicalCardChannel.java` | `WEB, COUNTER` (V08 `CK_..._Channel`). Task chỉ dùng `WEB` |
| A3 | `enums/CardDeliveryMethod.java` | `COURIER, PICKUP_KIM_MA` (V08 `CK_..._Delivery`) |
| A4 | `enums/RequestedRiderClass.java` | `STANDARD, PRIORITY, FREE` (V08 `CK_..._Class`) — khác `RiderClass` (chỉ có 2 giá trị), không dùng lại |
| A5 | `entity/PhysicalCardRequest.java` | Ánh xạ `tblPhysicalCardRequest` (V08), đủ cột, `extends BaseEntity` |
| A6 | `config/PhysicalCardProperties.java` | `@ConfigurationProperties("unipass.physical-card")`: `uploadDir`, `idNumberPepper`, đọc từ `.env` (`PHYSICAL_CARD_UPLOAD_DIR`, `PHYSICAL_CARD_ID_NUMBER_PEPPER`), không fallback (Q1) |
| A7 | `security/IdNumberHasher.java` | HMAC-SHA256 của số CCCD, giống `security/TokenHasher.java` nhưng khóa riêng (`idNumberPepper`) — không dùng chung khóa thẻ ảo |
| A8 | `service/PhotoStorageService.java` (interface) + `service/impl/LocalPhotoStorageService.java` | `String store(MultipartFile file)`: lưu vào `uploadDir`, tên tệp UUID, trả về đường dẫn tương đối làm khóa (Q1). Không thư viện mới |
| A9 | `dto/request/card/SubmitPhysicalCardRequestRequest.java` | `phoneNumber`, `idNumber` (chuỗi thô, hàm băm ngay, không lưu), `requestedClass`, `deliveryMethod`, `deliveryAddress` (tùy chọn), `ticketOrderId` (tùy chọn, UUID). Validation Jakarta: bắt buộc các trường trừ `deliveryAddress`/`ticketOrderId` |
| A10 | `dto/response/card/PhysicalCardRequestResponse.java` | `physicalCardRequestId`, `requestNo`, `status`, `deliveryMethod`, `submittedAt` |
| A11 | `mapper/PhysicalCardRequestMapper.java` | MapStruct, `toResponse(PhysicalCardRequest)` |
| A12 | `repository/PhysicalCardRequestRepository.java` | `JpaRepository`, không cần truy vấn riêng |
| A13 | `service/calculator/RequestNumbers.java` hoặc dùng lại `TicketNumbers` nếu hợp | Số chứng từ `RequestNo` — kiểu định dạng theo Q (xem Câu hỏi mới nếu cần; mặc định theo mẫu `TicketNumbers`/sequence đã có ở UNI-30, không hỏi lại) |
| A14 | `service/PhysicalCardRequestService.java` (interface) + `service/impl/PhysicalCardRequestServiceImpl.java` | Một hàm `submit(SubmitPhysicalCardRequestRequest, MultipartFile photoFront, MultipartFile photoBack, MultipartFile portrait)`: băm CCCD (`IdNumberHasher`), lưu ba ảnh (`PhotoStorageService`), kiểm `DeliveryMethod = COURIER` thì `deliveryAddress` bắt buộc (400 rõ nghĩa, DB đã có `CK_tblPhysicalCardRequest_Address` làm lưới an toàn), ghi `Status = SUBMITTED`, `Channel = WEB`, `SubmittedAt = now`. Không cần người gọi đăng nhập (Q4) |
| A15 | `controller/PhysicalCardRequestController.java` | `POST /physical-card-requests`, `multipart/form-data` (`@RequestPart("data")` JSON + `@RequestPart` ba tệp ảnh). Không `@PreAuthorize`. Thêm `/physical-card-requests/**` vào `PUBLIC_API_RESOURCES` (`config/SecurityConfig.java`) |
| A16 | `exception/ErrorCode.java` | Thêm `DELIVERY_ADDRESS_REQUIRED` (400) |

## B — `SalesQuery` nội bộ (T11, spec §1.B)

| # | File | Nội dung |
|---|---|---|
| B1 | `dto/response/allocation/TimePassForAllocation.java` | `record(UUID passengerTicketId, long pricePaidVnd, OffsetDateTime activatedAt, OffsetDateTime validTo, short validityDays)` |
| B2 | `service/SalesQuery.java` (interface) + `service/impl/SalesQueryServiceImpl.java` | Một hàm `List<TimePassForAllocation> timePassesActivatedBy(OffsetDateTime asOf)`: đọc `tblPassengerTicket` qua `PassengerTicketRepository`, lọc `ActivatedAt` không null và `ActivatedAt <= asOf`, join `TicketProductRepository` lấy `ValidityDays`. Không đọc tiền mặt (Q11, đã bỏ) |

## C — Hàm chia DTi thuần số nguyên (T12, spec §1.C)

| # | File | Nội dung |
|---|---|---|
| C1 | `service/calculator/DtiAllocationCalculator.java` | Lớp `final`, hàm `static`, không Spring, không I/O. `long weightMilli(int boardingsCount, long distanceM, int baseFareVnd, int perKmVnd)`. `List<AllocatedShare> splitByWeight(long priceVnd, List<RouteWeight> weights)`: `floor` rồi bù phần dư lớn nhất, bằng nhau theo `RouteId` tăng dần (08 §4.4). `RouteWeight`, `AllocatedShare` là `record` lồng trong file |

## D — Chia giá vé theo tháng (T13, spec §1.D, dùng chung C1)

| # | File | Nội dung |
|---|---|---|
| D1 | `service/calculator/DtiAllocationCalculator.java` (cùng file C1) | Thêm `List<MonthWindow> monthlyWindows(OffsetDateTime activatedAt, short validityDays)`: ngày hiệu lực thứ `k = activatedAt.plusDays(k-1)`, `k=1..validityDays`, gộp theo tháng dương lịch thành `WindowStart`/`WindowEnd`. `List<AllocatedShare> splitByDays(long priceVnd, List<MonthWindow> windowsWithDayCount)`: cùng luật phần dư lớn nhất, bằng nhau theo `WindowStart` tăng dần (08 §4.3 mục 3). `MonthWindow` là `record` lồng trong file |

## E — Job phân bổ và giao diện `PassAllocation` (T14, spec §1.E, Q2, Q3(1), Q5)

| # | File | Nội dung |
|---|---|---|
| E1 | `enums/PassAllocationStatus.java` | `CALCULATING, CALCULATED, INCLUDED_IN_SETTLEMENT, VOID` (V11) |
| E2 | `enums/AllocationBucket.java` | `ROUTE_PRORATA, DIRECT_SCOPE_ROUTE, UNALLOCATED_POOL` (V11) |
| E3 | `entity/PassAllocation.java` | Ánh xạ `tblPassAllocation` (V11), `extends BaseEntity` |
| E4 | `entity/PassAllocationLine.java` | Ánh xạ `tblPassAllocationLine` (V11). Không `extends BaseEntity` (bảng không có 5 cột AC-FULL, chỉ `CreatedAt`, theo đúng V11) |
| E5 | `repository/PassAllocationRepository.java` | `JpaRepository`; `existsByPassengerTicketIdAndWindowStartAndWindowEndAndStatusNot` (bỏ qua cửa sổ đã có, spec §1.E3); truy vấn theo `WindowEnd` trong khoảng và `Status` cho hàm đọc của Kiên (E5 bên dưới) |
| E6 | `repository/PassAllocationLineRepository.java` | `JpaRepository`, `findByPassAllocationId` |
| E7 | `dto/response/allocation/RouteUsage.java` | `record(int routeId, int organizationId, TransportMode transportMode, int boardingsCount, long totalDistanceM)` — trả về từ `RideQuery` (Q2) |
| E8 | `service/RideQuery.java` (interface) | `List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd)` — giao diện của Bảo, Thu tự định nghĩa (Q2, mẫu `NetworkQuery`) |
| E9 | `service/impl/NotConnectedRideQuery.java` | Mặc định production: ném `IllegalStateException`, giống `NotConnectedNetworkQuery` |
| E10 | `repository/FareRuleRepository.java` (sửa, thêm một phương thức) | `findModeId(String modeCode)` — tra ngược `ModeId` từ `TransportMode`, đối xứng với `findModeCode` đã có, để ghi `PassAllocationLine.ModeId` |
| E11 | `dto/response/allocation/PassAllocationResponse.java`, `PassAllocationLineResponse.java` | Cho hàm đọc của Kiên (E5 giao diện) |
| E12 | `mapper/PassAllocationMapper.java` | MapStruct: `toResponse(PassAllocation)`, `toLineResponse(PassAllocationLine)` |
| E13 | `service/PassAllocationService.java` (interface) — **đây là giao diện `PassAllocation` cho Kiên** | Ba hàm: (1) `allocateDueWindows(LocalDate asOf)` — job, gọi tay (Q3(1)); (2) `findForPeriod(LocalDate periodStart, LocalDate periodEnd)` — đọc, trả phân bổ có `WindowEnd` trong kỳ và `Status <> INCLUDED_IN_SETTLEMENT` (Q81, spec E5); (3) `markIncludedInSettlement(List<UUID> passAllocationIds, UUID settlementRunId)` — ghi |
| E14 | `service/impl/PassAllocationServiceImpl.java` | Cài ba hàm trên. `allocateDueWindows`: đọc `SalesQuery.timePassesActivatedBy`, với mỗi vé tính `DtiAllocationCalculator.monthlyWindows`, bỏ qua cửa sổ `WindowEnd > asOf` hoặc đã có (E5), chia giá cửa sổ (`splitByDays`), gọi `RideQuery.ridesOfTicketInWindow`, với mỗi tuyến gọi `FareService.getFareWeightRate(transportMode, windowEnd)` lấy `BaseFareVnd`/`PerKmVnd`, tính `weightMilli` (C1), tổng weight = 0 thì `AllocationBucket = UNALLOCATED_POOL` không sinh dòng (spec E4); khác 0 thì `ROUTE_PRORATA`, chia tiền (`splitByWeight`), ghi `tblPassAllocation` + các dòng `tblPassAllocationLine`, `UpdatedBy = UserAccount.SYSTEM_ACCOUNT_ID` (không người đăng nhập, giống UNI-31 Q4) |

## 2. Tài liệu liên module (cùng PR với mã, quy tắc liên module)

| # | File | Sửa |
|---|---|---|
| F1 | `docs/specs/architecture/03-giao-dien-module.md` | Dòng `RideQuery`: ghi chữ ký đã chốt (Q2). Dòng `SalesQuery`: xác nhận chỉ còn phần vé thời gian (bỏ tiền mặt, Q11). Dòng `PassAllocation`: ghi rõ ba hàm đã cài thật (không còn "bản tạm" nào tồn tại, Q5) |

## 3. Test (file mới ở bước 4)

| # | File | Nội dung |
|---|---|---|
| T-files | `server/src/test/java/vn/unipass/service/calculator/DtiAllocationCalculatorTest.java` | Unit behaviors nhóm C, D |
| T-files | `server/src/test/java/vn/unipass/mapper/PhysicalCardRequestMapperTest.java`, `PassAllocationMapperTest.java` | Unit behaviors mapper |
| T-files | `server/src/test/java/vn/unipass/wallet/FakeRideQuery.java` | Test double, mẫu `FakeNetworkQuery.java`, trả `RouteUsage` cố định theo kịch bản test |
| T-files | `server/src/test/java/vn/unipass/wallet/AllocationScenarioSupport.java` | `extends TicketSalesScenarioSupport`; thêm fixture tạo `tblRoute`/`tblRouteVariant` tối thiểu (không bảng nào có sẵn dòng), wire `FakeRideQuery` |
| T-files | `server/src/test/java/vn/unipass/wallet/PhysicalCardRequestScenarioTest.java` | Generated cases nhóm A |
| T-files | `server/src/test/java/vn/unipass/wallet/SalesQueryScenarioTest.java` | Generated cases nhóm B |
| T-files | `server/src/test/java/vn/unipass/wallet/PassAllocationScenarioTest.java` | Generated cases nhóm E, `extends AllocationScenarioSupport` |
| Regression | Cả bộ test hiện có | `scripts/unipass.sh test`: test UNI-24 đến UNI-31 phải đạt như trước |

## 4. API docs

Một endpoint mới: `POST /physical-card-requests`, công khai (không `@SecurityRequirements` rỗng — không yêu cầu xác thực, Q4), nhóm `1-thu` (giống `TicketOrderController`). `@Tag`, `@Operation`, `@ApiResponses` cho 400 (thiếu trường, thiếu địa chỉ khi `COURIER`). `multipart/form-data` cần `@Schema` đúng cho Swagger. Chạy `scripts/unipass.sh docs` ở bước 4, cập nhật `docs/api/thu.md`, `docs/api/openapi.json`.

## 5. Overview docs (tạo ở bước 4)

Năm task gộp vào một slug chung `uni-32-ho-so-the-phan-bo-dti`:

- `docs/overview/chuong-1-co-so/tuan-anh/uni-32-ho-so-the-phan-bo-dti.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-32-ho-so-the-phan-bo-dti.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-32-ho-so-the-phan-bo-dti.md`

## 6. Không làm

Không duyệt hồ sơ thẻ (chỉ `SUBMITTED`, Q3(2)). Không tiền mặt thu hộ (Q11). Không `@Scheduled` (Q3(1)). Không `tblUnallocatedRevenuePool`, không `tblFreeTicketMonthlyCalc`/`tblFreeTicketAllocationLine`, không `tblSettlementRun`/`Line`/`OperatorStatement`. Không nối `RideQuery` thật của Bảo. Không đổi số đã chốt.
