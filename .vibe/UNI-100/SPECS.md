# Spec: UNI-100 — Module Đo full luồng (nối Thu)

Status: `APPROVED` (`approve 1` 2026-11-02)
Database: `docs/database/07-afc-events-rides.md`, `03-passenger-identity-entitlement.md`, `02-organization-network.md`, `10-ai.md`; P0 `docs/database/00-danh-gia-va-pham-vi.md`
Hợp đồng đã chốt: `.vibe/UNI-58/SPECS.md` (Q1–Q16)
SRS: `docs/specs/bao/srs-07-chuyen-di.md`, `srs-03-hanh-khach.md`, `srs-10b-canh-bao-gian-lan.md`, `00-module-do.md`
Demo: `docs/specs/architecture/02-cong-nghe-va-demo.md` §4
Overview đã đọc: `docs/overview/chuong-*-*/bao/uni-59-mang-luoi-seed.md`, `uni-71-cong-chon-ngu-canh.md`; Thu: `uni-27-giu-hoan-tru-cuoc.md`, `uni-31-vong-doi-ve.md`, `uni-28-the-va-qr.md`

## 1. Behavior

Task này **implement production code** phần còn thiếu của module **Đo (Bảo)** để nối liền module **Thu (Tuấn Anh)** thành một luồng nghiệp vụ theo SPECS. **Không thêm/sửa Flyway migration** (human: giữ schema hiện tại). Seeder `ApplicationRunner` (bật bằng env) được phép nếu chỉ ghi dữ liệu danh mục khi bảng trống (Q89/Q90 `03-giao-dien-module.md` §3).

### 1.1 Hiện trạng code (đối chiếu repo)

| Phần | Trạng thái | Nguồn |
|---|---|---|
| Mạng lưới seed + `NetworkQueryImpl` | Có | UNI-59; `NetworkDemoSeeder.java` |
| Ví hold/release/charge | Có (`RideWalletServiceImpl`) | UNI-27; gọi `NetworkQuery` |
| Thẻ QR 30s + tra QR (`FareMediumService`) | Có | UNI-28; `FareMediumController` |
| Vé tháng kích hoạt lần quẹt đầu (`TicketLifecycle`) | Có | UNI-31 |
| Phân bổ DTi đọc `RideQuery` | Có nhưng **stub** `NotConnectedRideQuery` | UNI-32; `PassAllocationServiceImpl` |
| `EntitlementService` | Chỉ `DenyAllEntitlementService` | UNI-25 Q4 a |
| `tblTapEvent` / `tblRide` | Migration **có**; **không** entity JPA / service quẹt | `V10__tap_ride.sql`; grep controller: không `/taps` |
| FE `/gate` | Form chọn tuyến/điểm/chiều/thiết bị; **chưa quẹt** | UNI-71 Q1 a, Q2 c |
| FE `/card` | Placeholder | `frontend/src/app/(dashboard)/card/page.tsx` |
| FE `/fraud-alerts` | Placeholder | `fraud-alerts/page.tsx` |

### 1.2 Phạm vi nghiệp vụ (chỉ câu có nguồn hoặc Answer UNI-58)

**A. API quẹt (HTTP) — ghép lần quẹt và chuyến**

1. Hệ thống lưu `tblTapEvent` và `tblRide`. Một chuyến có một lần lên và không hoặc một lần xuống (UP-RIDE-01; `07` §4.4 A).
2. Gửi lại cùng `DeviceId`, `DeviceSeq`, `BusinessDate` không tạo thêm lần quẹt và không trừ tiền lần nữa (UP-RIDE-02; `UX_tblTapEvent_Device`).
3. Demo **không** nhận tap muộn; không grace days (UNI-58 Q15 a; srs-07 Q9).
4. Demo **chỉ QR app**; không NFC UID (UNI-58 Q10).
5. Thanh toán demo: ví buýt/metro + vé thời gian; **không** tiền mặt / không vé lượt quầy (UNI-58 Q6 a).

**B. Chọn quyền chi trả và gọi Thu (thứ tự** `07` **§4.4 B, UNI-58 Q4–Q5)**

6. Buýt trợ giá, điểm lên `RING1`, trong 01/07/2026–30/06/2027 → `CoverageType = FREE_ENTITLEMENT`, `FareStatus = WAIVED`, `FareAmountVnd = 0` (UNI-58 Q5 b; UP-RIDE-07).
7. Entitlement FREE APPROVED còn hiệu lực → `FREE_ENTITLEMENT` + `COVERED_BY_FREE`, cước 0 ( `07` B.2).
8. Vé thời gian usable → `TIME_PASS` (`CoverageType`); tap-in kiểm tra hạn + `TicketLifecycle.activateOnFirstTap`; tap-out **không** trừ ví; chuyến lưu cho DTi (UP-RIDE-03; UNI-31).
9. Ví **buýt**: tap-in → `RideWalletService.holdFare` (cước lên→terminal, UNI-58 Q3); tap-out → `releaseFare`; quên xuống → không release, `FareAmountVnd = Held` (UP-RIDE-04..06; CLAUDE.md).
10. Ví **metro** (và buýt ví): tap-in → `holdFare` cước đến cuối tuyến; tap-out → `releaseFare` theo cự ly thực tế, phần thừa hoàn ví (R1 human 2026-11-02; srs-05 UP-WAL-05/06).
11. Chuyến snapshot `FareRuleId`, `RouteVariantId`, `OrganizationId` từ `NetworkQuery.operatorOrganizationId` (UP-RIDE-08; UNI-58 Q1 a, Q8 a, Q9 a).
12. `RideId` + `BusinessDate` ổn định khi replay; Đo sinh lúc tạo ride `OPEN` sau tap-in ALLOW (UNI-58 Q14).
13. Vé tháng quên tap-out: demo **không** suy luận — chuyến `OPEN`, không vào DTi (UNI-58 Q4 (2) c). Buýt ví quên xuống: `EXIT_INFERRED` / hold giữ, `DistanceM` = cự ly hold (UNI-58 Q4 (1)).

**C. Giao diện module (Spring** `service` **interface)**

14. `RideQuery`: bean thật thay `NotConnectedRideQuery` — `ridesOfTicketInWindow` và `ridesOfAccountInWindow` trả `RouteUsage` (boardings + `totalDistanceM`) chỉ từ chuyến **COMPLETED** (có tap-out) của vé tháng / tài khoản; bỏ qua chuyến `OPEN` (UNI-58 Q4; `03` RideQuery; UNI-32).
15. Trường tối thiểu trên chuyến phục vụ Thu/Kiên theo UNI-58 Q13 (RideId, TapIn/Out, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, RouteId, RouteVariantId, OrganizationId, ModeId, FareRuleId, BaseFareVnd, HeldAmountVnd, DistanceM, FareAmountVnd, PaymentClass=ELECTRONIC, FareStatus, Status, FareWeightMilli, BusinessDate).
16. `EntitlementService`: bean thật — `hasValidPriorityEntitlement` đọc `tblPassengerEntitlement` + `tblEntitlementType` (PRIORITY, APPROVED, ValidFrom/ValidTo) (UNI-25 Q3; `03` §4.5).
17. Tap logic **chỉ** gọi interface Thu: `FareMediumService.findByQr`, `TicketLifecycle`, `RideWalletService`, `FareService` (quote / weight); **không** gọi repository Thu ( `03` §3).

**D. Hành khách / đối tượng (P0 trong phạm vi demo)**

18. Seed danh mục `tblEntitlementType` (FREE_ELDERLY, FREE_CHILD_UNDER6, FREE_POOR, PRIORITY_*, …) qua seeder khi trống — **không** migration (UP-PAX-01, UP-PAX-04; `03` §4.4 seed table).
19. Job hằng ngày cấp/đóng entitlement theo `DateOfBirth` (UP-PAX-03; `03` §6.1) — **phụ thuộc Answer Q3** (có DateOfBirth trên hồ sơ).
20. Không code guardian/consent/evidence file (srs-03 §1.4).

**E. Gian lận**

21. Rule `IMPOSSIBLE_TRAVEL`: hai lần quẹt không đủ thời gian đi giữa hai điểm → một dòng `tblFraudAlert`; **không** ghi sổ, **không** đổi chuyến (UP-AI-03, UP-AI-04; srs-10b). **Ngưỡng số: Answer Q1** (UNI-58 Q7 d cấm hard-code trong source).

**F. Frontend (web demo §1, §4)**

22. `/card` **(hành khách)**: kích hoạt thẻ APP_QR (API Thu có sẵn), hiển thị QR đổi 30 giây (copy chuỗi cho cổng); không tính cước trên browser (`02-cong-nghe` §2).
23. `/gate` **(staff, App Shell đã login — UNI-71 Q3 a)**: giữ form UNI-71 + thêm quẹt: ô dán chuỗi QR (demo §4, ô camera fallback); gọi API quẹt; hiển thị Cho đi / Từ chối + lý do; không tính cước FE.
24. `/fraud-alerts`: **phụ thuộc Answer Q2** — danh sách cảnh báo nếu bật rule.

**G. Kiểm thử (bước 4)**

25. Chạy **Maven** scenario + unit theo `TEST.md` (bus 6 km hold/release; vé tháng không trừ ví; 8.595 / 18.625 metro ví khi có chuyến ghép; RideQuery → phân bổ). **Không** thêm/chạy Playwright nếu Answer Q4 xác nhận (human đã yêu cầu).

### 1.3 Luồng demo end-to-end (mục tiêu sau task)

Theo `02-cong-nghe-va-demo.md` §4: đăng ký → mua vé tháng → `/card` QR → staff `/gate` quẹt metro lên/xuống (vé ACTIVE, không trừ ví) → quẹt buýt (cùng vé) → (Tuấn Anh/Kiên) chốt kỳ / phân bổ đọc `RideQuery` thật. Luồng ví-only (nạp tiền, buýt 6 km) phải khả thi khi không có vé tháng (UNI-58 Q6 a + bài bus 6 km `00` §5).

## 2. Out of scope

- Flyway migration mới hoặc đổi cột/bảng (human).
- `tblAfcRawEvent` staging, blacklist, business date lock, ride adjustment (P0 ngoài; `07` §4.1, §4.5–4.7).
- Tiền mặt trên xe, vé lượt quầy (UNI-58 Q6 a).
- NFC / EMV / PostGIS.
- Sửa công thức giá hoặc DTi ở Thu (chỉ **gọi** interface).
- Playwright e2e nếu Answer Q4 = không.
- Phần Kiên (settlement UI) — chỉ đảm bảo dữ liệu chuyến đủ cho Thu/Kiên đọc sau.

## 3. Data

| Bảng | Task này | Ghi chú |
|---|---|---|
| `tblTapEvent`, `tblRide` | **Ghi** qua JPA/JDBC | PK `(Id, BusinessDate)` — `V10` |
| `tblPassengerEntitlement`, `tblEntitlementType` | **Ghi** (job + seeder) | `V05` |
| `tblFraudAlert` | **Ghi** nếu Q2 bật rule | `V12` |
| Mạng, ví, vé, sổ | **Đọc** / gọi service Thu | Đã seed UNI-59 / wallet demo |

Không drop/rename/move cột (orchestrator schema rule).

## 4. Questions

Trả lời vào cột **Answer**. `approve 1` chỉ khi mọi ô đã điền.

| Id  | Docs checked                                                    | Question                                                                                                                                                                                                                                                                                                                                                                                                                                                                     | Answer                                        |
| --- | --------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------- |
| Q1  | srs-10b §5.1; UNI-58 Q7 d; `10-ai.md`                           | **CRITICAL — ngưỡng cảnh báo «không thể đi kịp».** UNI-58 cấm hard-code trong source. Chọn: **(a)** Bật rule; ngưỡng chỉ từ **env** (ví dụ `UNIPASS_FRAUD_MAX_SPEED_KMH` hoặc `UNIPASS_FRAUD_MIN_TRAVEL_SECONDS`) — bạn ghi **tên biến** và **giá trị demo** sẽ đặt trong `.env` (không commit secret). **(b)** UNI-100 **không** implement fraud (giữ placeholder `/fraud-alerts`). **(c)** Chốt số cố định trong spec/test (nêu X km/h hoặc cặp N giây + D mét trên seed). | a. `UNIPASS_FRAUD_MIN_TRAVEL_SECONDS = 60(s)` |
| Q2  | `00-module-do.md` §6; nav `fraud-alerts`; srs-10b               | Nếu Q1 ≠ b: có cần màn **/fraud-alerts** list API trong UNI-100 không? **(a)** Có — staff đọc danh sách. **(b)** Không — chỉ BE ghi alert. (Chỉ hỏi khi Q1 = a hoặc c.)                                                                                                                                                                                                                                                                                                      | a                                             |
| Q3  | UP-PAX-03; `AuthServiceImpl` (register không có DOB); `03` §4.1 | **DateOfBirth cho job 60/6 tuổi.** Hiện đăng ký không lưu DOB. Chọn: **(a)** UNI-100 thêm API + màn hồ sơ (passenger) cập nhật DOB; job `@Scheduled` chạy hằng ngày. **(b)** Chỉ seeder tạo 1–2 hành khách demo có DOB + test; không UI (demo chính dùng vé tháng/ví). **(c)** Bỏ job khỏi UNI-100; chỉ `EntitlementService` đọc bản ghi staff seed thủ công.                                                                                                                | a                                             |
| Q4  | Human message; UNI-71 Q6; orchestrator step 4                   | **Playwright:** Human yêu cầu không auto test Playwright. Xác nhận UNI-100: **(a)** Không thêm/sửa `frontend/e2e/`**; step 4 chỉ `mvnw test` + Vitest liên quan. **(b)** Vẫn giữ e2e gate cũ (UNI-71) nhưng không thêm mới.                                                                                                                                                                                                                                                  | a                                             |
| Q5  | UNI-71 Q3 a; UP-IAM-07; demo §4                                 | **Auth API quẹt:** **(a)** Chỉ staff đã login (session + CSRF như API khác) — khớp shell hiện tại. **(b)** Public endpoint + header device (lệch UP-IAM-07). **(c)** Khác — mô tả.                                                                                                                                                                                                                                                                                           | a                                             |
| Q6  | `07` §4.4 A.2; chưa có hằng số                                  | **Cửa sổ ghép tap-out:** `MAX_RIDE_HOURS` (hoặc tương đương) cho ride `OPEN`. **(a)** Env `UNIPASS_RIDE_MAX_OPEN_HOURS` (nêu default demo, ví dụ 4). **(b)** Giá trị cố định trong spec (nêu số giờ).                                                                                                                                                                                                                                                                        | Q6: a, UNIPASS_RIDE_MAX_OPEN_HOURS, default 2 |
| Q7  | Demo §4; UNI-58 Q3                                              | **Metro ví — thời điểm charge:** **(a)** Chỉ **tap-out**. **(b)** **Tap-in** trừ một lần.                                                                                                                                                 | b                                             |
| R1  | Human 2026-11-02 (sau approve ui)                               | **Hold tap-in, quyết toán tap-out:** Tap-in **hold** cước cả chuyến (đến cuối tuyến); tap-out tính cước từ điểm lên → điểm xuống, dùng hold trước đó; thừa **hoàn** passenger (bus + metro ví).                                                                                                                                 | Hold IN, release OUT, hoàn thừa |
| Q8  | Human: full luồng                                               | Xác nhận phạm vi UNI-100 gồm **cả** `/card` QR + `/gate` quẹt + BE tap/ride/RideQuery/Entitlement, **không** migration — **(a)** Đúng, làm hết như §1. **(b)** Thu hẹp (mô tả phần bỏ).                                                                                                                                                                                                                                                                                      | a                                             |
| Q9  | 00 §1; UP-RIDE-07; `02` §4.4 RouteKind; schema change rule     | **Buýt du lịch vs miễn RING1.** `tblRoute` chưa biểu diễn «du lịch». Chọn: **(a)** `RouteKind = BUS_TOURIST` (sửa CK). **(b)** Cột `IsTouristRoute boolean NN default false`. **(c)** Khác (mô tả + nguồn). Không tự thêm cột trước Answer.                                                                 | a (`BUS_TOURIST`, migration V24) |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Spring Boot 3.4 / JPA | Approved stack | `AGENTS.md` | No | |
| Next.js + Ant Design | Approved stack | `unipass-frontend` | No | |
| (Không thêm thư viện QR/camera ngoài `@rc-component/qrcode` nếu đã có) | | `frontend/package.json` | Chờ Q | |

## 6. Đối chiếu spec

Trạng thái: `KHỚP PHẠM VI DEMO` (REVIEW-2 **3/3**, 2026-11-03). Security S1–S7 + R2 `GATE:TAP` đã vá. R3: job `EXIT_INFERRED` thiết kế/chưa code trong demo. Answer **R1** (hold/release) thay cách hiểu Q7 **b** cho metro ví. Q9 **a** `BUS_TOURIST`.

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| Bus ví hold/release 6 km | UP-RIDE-04..05 | T1 | Đạt — 5.700 VND |
| Metro ví hold/release G1→G2 | R1; 8.595 | T6 | Đạt — 8.595 VND |
| Idempotency deviceSeq | UP-RIDE-02 | T5 | Đạt |
| Fraud min travel | Q1 a | T8 | Đạt |
| RideQuery COMPLETED | §1.2 C.14 | T7 | Đạt |
| Ring1 waiver + tourist | UP-RIDE-07; Q9 a | T4, U1 | Đạt |
| Vé tháng tap-out không trừ ví | UP-RIDE-03 | T3 | Đạt (demo thủ công) |
| Gate POST /taps staff | Q5 a; R2 `GATE:TAP` | S1 | Đạt (approve ui) |
| EXIT_INFERRED job | §1.2 B.13; R3 | — | Out-of-build demo |
