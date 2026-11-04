# Đối chiếu — UNI-100 Module Đo full luồng (nối Thu)

**Kết luận:** `KHÔNG KHỚP`

Đã đọc: `.vibe/UNI-100/SPECS.md`, `PLAN.md`, `TEST.md`; `docs/database/07-afc-events-rides.md`, `03-passenger-identity-entitlement.md`, `10-ai.md`; overview tham chiếu trong SPECS (chưa có trang `uni-100-tap-ride` — PLAN step 4); mã `TapServiceImpl.java`, `TapController.java`, `RideQueryImpl.java`, `EntitlementServiceImpl.java`, `FraudTravelAlertServiceImpl.java`, FE `GateTapPanel.tsx`, `MyCardPanel.tsx`; test `TapRideScenarioTest.java`, `RideQueryScenarioTest.java`, `Ring1WaiverCalculatorTest.java`, `GateContextForm.test.tsx`.

---

## Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Metro ví — «tap-in trừ một lần» (Q7 **b**) hay hold/release (Answer **R1**) | `.vibe/UNI-100/SPECS.md` Q7 Answer **b** (dòng 114); R1 Answer «Hold IN, release OUT» (dòng 115); §1.2 B.9–10 | `TapServiceImpl.java:180–186` gọi `rideWalletService.holdFare`; `226–233` gọi `releaseFare`; không gọi `chargeFare`. T6 kỳ vọng `FARE_HOLD` + `FARE_RELEASE` (`TapRideScenarioTest.java:139–140`) | Q7 **b** có còn hiệu lực sau R1 không? Metro demo phải có dòng `FARE_CHARGE` tại tap-in, hay chỉ hold/release như buýt? | Nếu R1 thắng: sửa SPECS ghi rõ Q7 **b** được hiểu là «giữ tiền tap-in», không dùng `chargeFare`. |
| R2 | CRITICAL | Ai được gọi `POST /taps` | SPECS Q5 **a** — staff đã login (`SPECS.md` dòng 112) | `TapController.java:36–37` `@PreAuthorize("isAuthenticated()")`; `SecurityConfig.java:99–101` mọi route không public chỉ cần authenticated | Hành khách đăng nhập (vé/ví) có được phép quẹt qua API không, hay bắt buộc quyền staff (ví dụ `GATE:TAP`)? | Thêm `@PreAuthorize` theo grant staff như các API clearing/gate khác trong SRS IAM. |

---

## Phát hiện

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | Tài liệu | `.vibe/UNI-100/TEST.md:11` | §1.2 G.25; UP-RIDE-03 | Ca **T3** (vé tháng metro IN+OUT, số dư không đổi) có Result **«Chờ người chạy»**, không có runner Maven — bước 4 cấm coi là pass. | Bổ sung scenario test tự động (seed vé ACTIVE + hai quẹt metro) hoặc ghi Result sau demo thủ công; không `approve 4` khi ô còn «Chờ». |
| F2 | Major | Xác nhận | Tài liệu | `TEST.md:9` ↔ `TapRideScenarioTest.java:117–122` | T4: Bus IN RING1 → `FareAmountVnd = 0`, `WAIVED` | TEST ghi **Đạt** nhưng `T4()` chỉ assert `Ring1WaiverCalculator.qualifiesForRing1Waiver(...)`, không gọi `TapService` trên stop RING1. | Thêm quẹt buýt RING1 trong cửa sổ 01/07/2026–30/06/2027 và assert ride `WAIVED` / fare 0; hoặc đổi Expected T4 cho khớp oracle calculator. |
| F3 | Major | Xác nhận | Tài liệu | `TEST.md:15` ↔ `RideQueryScenarioTest.java:24–28` | §1.2 C.14; T7 input «Ticket with completed rides in window» | Test chỉ gọi `ridesOfAccountInWindow(randomUUID, …)` và expect **empty** — không seed chuyến `COMPLETED` + assert `boardings` / `totalDistanceM`. | Seed ít nhất một ride `COMPLETED` có `PassengerTicketId` và assert `RouteUsage` khớp UNI-32. |
| F4 | Major | Xác nhận | Mã | `TapServiceImpl.java` (toàn file); `RideStatus.java:7` | SPECS §1.2 B.13 — buýt ví quên xuống: `EXIT_INFERRED`, hold giữ, `DistanceM` = cự ly hold (UNI-58 Q4 (1)) | Không có nhánh job/timeout chuyển ride `OPEN` → `EXIT_INFERRED`; enum có giá trị nhưng không được gán trong tap flow. | Job hoặc luồng đóng chuyến theo `UNIPASS_RIDE_MAX_OPEN_HOURS` + gọi Thu phù hợp (giữ hold, không release). |
| F5 | Major | Xác nhận | Mã | `TapServiceImpl.java:334–344` | `unipass-spring-boot` / PLAN convention | `toResponse` build `TapResponse` tay từ `TapRecord`/`RideRecord` trong `service.impl`, không qua MapStruct `mapper/`. | MapStruct mapper cho replay tap → `TapResponse`; service chỉ gọi mapper. |
| F6 | Major | Xác nhận | Mã | `TapController.java:36–37`; `SecurityConfig.java:99–101` | Q5 **a** staff session | Bất kỳ user đã login (kể cả passenger) đều có thể `POST /taps` nếu biết URL — không tách staff/gate. | `@PreAuthorize` với authority staff/gate; từ chối passenger token (403). |
| F7 | Major | Nghi ngờ | Mã | `TapServiceImpl.java:104–106` | UP-RIDE-08; mạng seed nhiều variant | `routeVariantRepository.findByRouteId(...).stream().findFirst()` — tuyến có nhiều variant có thể chọn sai variant khi tính cự ly/hold. | Chọn variant theo `RouteVariantId` từ request hoặc thiết bị (form gate đã chọn chiều). |
| F8 | Minor | Xác nhận | Mã | `TapServiceImpl.java:83–84` | `unipass-backend` — audit mỗi service method | Field `systemLogService` inject nhưng `processTap` / `tapIn` / `tapOut` không gọi `SystemLogService.log` (chỉ `log.info`). | Ghi audit entry cho quẹt ALLOW/DENY theo convention Thu/Đo. |
| F9 | Minor | Xác nhận | Tài liệu | `.vibe/UNI-100/TEST.md:27–29` | §1.2 F.23; PLAN Vitest S1 | Hàng **S1** («Submit calls POST `/taps`») **Result trống** — chưa có test assert POST trong Vitest (form test T3/T4 còn cấm gọi `/taps`). | Test `GateTapPanel` hoặc mở rộng Vitest mock `processTap` / POST khi bấm «Gửi quẹt». |
| F10 | Minor | Xác nhận | Tài liệu | `TEST.md:15` cột Bằng chứng | T7 | Bằng chứng trích `e2e/gate-context.spec.ts#T7` — ngoài phạm vi Q4 **a** (không Playwright mới) và không chứng minh RideQuery. | Sửa Bằng chứng chỉ còn `RideQueryScenarioTest#T7` hoặc test mới đúng oracle. |

**Số đã chốt (không phát hiện lệch trong ca đã chạy):** T1 fare **5.700** (`TapRideScenarioTest.java:94`); T6 net **8.595** (`TapRideScenarioTest.java:138`); T5 idempotency một dòng tap (`TapRideScenarioTest.java:157–160`); T8 fraud env 60s (`FraudTravelAlertServiceImpl.java:46–48`, `application.properties:87`); RideQuery SQL chỉ `COMPLETED` (`RideJdbcRepository.java:108`, `122`).

---

## Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Quẹt OUT khi không có ride `OPEN` / quá `maxOpenHours` | `07` §4.4; Q6 | Test 422 `TAP_OUT_WITHOUT_IN` và ride OPEN > 2h (env default) | S | Có |
| P2 | Số dư không đủ khi hold tap-in | `05` wallet | Scenario INSUFFICIENT_BALANCE → 422, không tạo ride COMPLETED | S | Có |
| P3 | Hai lần tap-in liên tiếp cùng thẻ | UP-RIDE-01 | Assert `ErrorCode.TAP_ALREADY_IN` (`TapServiceImpl.java:126–127`) | S | Có |
| P4 | `EntitlementDerivationService` biên 59/60 tuổi | `03` §6.1; FREE_POOR ≥60 | Unit test `deriveFor` ngày sinh nhật 60 vs 59 | S | Có |
| P5 | Replay tap-out cùng deviceSeq | UP-RIDE-02 mở rộng | Đảm bảo replay OUT không `releaseFare` lần hai | M | Có (nếu demo offline) |

---

## Tóm tắt bước 4

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Không đạt | F5 MapStruct; F8 thiếu audit tap |
| Logic khớp spec | Một phần | Hold/release + locked số T1/T6 đạt; thiếu EXIT_INFERRED (F4); Q7 vs R1 chưa thống nhất (R1) |
| Ca trong TEST.md | Có ca chưa pass / oracle lệch | T3 «Chờ người chạy» (F1); T4/T7 (F2, F3); S1 trống (F9) |
| Unit test | Chưa ghi Result trong TEST.md | U1/U2 có class `Ring1WaiverCalculatorTest.java` — nên điền Result sau lệnh PLAN |

Mã trace được phần lõi quẹt ví (T1, T2, T5, T6, T8) và interface `RideQuery` bean thật. Chưa đủ điều kiện `KHỚP SPEC` vì Result T3 chưa pass, câu hỏi CRITICAL R1–R2 chưa có quyết định mới, và còn Major F2–F6 (một số là test/trace, F4–F6 là nghiệp vụ/bảo mật).
