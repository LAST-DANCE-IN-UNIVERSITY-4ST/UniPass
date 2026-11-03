Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-100
Nguồn tham chiếu: `.vibe/UNI-100/SPECS.md`, `docs/database/07-afc-events-rides.md`

# Chương 2 — Phân tích và thiết kế: Tap/ride (UNI-100)

## 2.1 Yêu cầu chức năng

- `POST /api/v1/taps` (staff session): idempotency theo `DeviceId` + `DeviceSeq`.
- Ví buýt/metro: tap-in `FARE_HOLD` đến cuối tuyến; tap-out `FARE_RELEASE` theo OD (Answer **R1**, 2026-11-02).
- `RideQuery.ridesOfAccountInWindow` chỉ ride `COMPLETED`.
- `GET /fraud-alerts`, job `@Scheduled` entitlement 60 tuổi, PATCH profile DOB.

## 2.2 Luồng nghiệp vụ

Quẹt IN → kiểm tra ride OPEN → coverage → Thu hold (ví) hoặc waived/pass → ghi tap + ride OPEN. Quẹt OUT → complete ride, release ví nếu cần, fraud check so với tap ALLOW trước.

## 2.3 Thiết kế lớp

`TapController` → `TapServiceImpl` → JDBC repositories + `RideWalletService` + `NetworkQuery` + calculators (`Ring1WaiverCalculator`, `FraudTravelTimeCalculator`).

## 2.4 Dữ liệu

Đọc/ghi P0: `tblTapEvent`, `tblRide`, `tblFraudAlert`, `tblPassengerEntitlement`, catalog entitlement (seeder). Follow-up 2026-11-03: `V23` (open-ride unique, ShareRatio trigger, `FRAUD:VIEW`); `V24` mở `CK_tblRoute_Kind` thêm `BUS_TOURIST` (Q9 **a**) — tuyến du lịch không miễn RING1 (`Ring1WaiverCalculator` + `isTouristRoute`).

**Kết đoạn.** Thiết kế bám `07` §4.4 và hợp đồng UNI-58; metro ví theo R1 hold/release, không `chargeFare` một lần ở tap-out.
