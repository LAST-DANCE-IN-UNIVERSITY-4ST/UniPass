# 07 – Sự kiện AFC, Chuyến đi & Tính cước

## 1. Phạm vi

Trái tim vận hành AFC (cấp 0–3): nhận quẹt → ghép chuyến → tính cước → gọi ví / quyền vé. Domain này cung cấp `aᵢ` (lượt lên) và `bᵢ` (mét) cho phân bổ DTi và cước vé lượt cho kỳ bù trừ.

Luồng P0 (tinh gọn):

```
Thiết bị / cổng demo → tblTapEvent → ghép → tblRide → FareQuote + Wallet (hold/release)
```

**P0 code:** `tblTapEvent`, `tblRide`. Partition theo ngày, raw event, adjustment, blacklist, khóa ngày — **thiết kế trên giấy, không migration**.

**Cột audit:** `tblTapEvent` / `tblRide` chỉ có `CreatedAt` (fact ghi thêm, không đủ bộ catalog 5 cột). Các cột nghiệp vụ liệt kê dưới đây; `tblRide` là ngoại lệ ~12 cột vì là fact bù trừ.

### Sai lệch so với bản cũ (đã chỉnh 10/2026)

| Bản cũ | Vấn đề | P0 tinh gọn |
|---|---|---|
| Nhiều cột snapshot giá / weight / ledger trên Ride | Khó đọc; DTi tính lại từ DistanceM | Bỏ `FareWeightMilli`, Base/PerKm, FareRuleId; Tuấn Anh dùng `FareWeightRate` |
| TapIn/Out composite + partition PK | Phình schema | PK đơn `TapEventId` / `RideId`; `BusinessDate` cột thường; idempotency `UX (DeviceId, DeviceSeq, BusinessDate)` |
| `ReleasedAmountVnd` | Trùng Held − Fare | Hoàn = Held − Fare; quên xuống `Status = MISSED_OUT`, `FareAmountVnd = Held` |
| Raw / blacklist / lock | Ngoài demo | Giấy |

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblAfcDevice ||--o{ tblTapEvent : "1-n"
  tblFareMedium ||--o{ tblTapEvent : "1-n"
  tblFareMedium ||--o{ tblRide : "1-n"
  tblRoute ||--o{ tblRide : "1-n"
  tblOrganization ||--o{ tblRide : "snapshot operator"
  tblPassengerTicket ||--o{ tblRide : "covers"
  tblStop ||--o{ tblRide : "origin"
  tblStop ||--o{ tblRide : "destination"

  tblTapEvent {
    bigint TapEventId PK
    date BusinessDate
    int DeviceId
    bigint DeviceSeq
    varchar TapType
    uuid FareMediumId FK
  }
  tblRide {
    bigint RideId PK
    date BusinessDate
    uuid FareMediumId FK
    int RouteId FK
    int OrganizationId FK
    int DistanceM
    bigint FareAmountVnd
    varchar Status
  }
```

## 3. Xử lý ID

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblTapEvent`, `tblRide` | F – bigint identity | P0 không partition; giấy: partition theo `BusinessDate` |
| Chống trùng tap | D – `UNIQUE (DeviceId, DeviceSeq, BusinessDate)` | Gửi lại không tạo dòng / không trừ tiền lần nữa |
| `BusinessDate` | Ngày vận hành `Asia/Ho_Chi_Minh` từ `TappedAt` | Chuyến qua nửa đêm thuộc ngày **lên xe** |

## 4. Chi tiết bảng

### 4.1 `tblAfcRawEvent` (giấy)

Staging sự kiện thô. Demo ghi thẳng `tblTapEvent`.

### 4.2 `tblTapEvent` (AC-MIN, P0)

> **Mục đích:** Một lần quẹt đã chuẩn hóa (IN/OUT). Nguyên liệu ghép `tblRide`.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TapEventId | bigint | NN | PK | |
| BusinessDate | date | NN | | Ngày vận hành |
| DeviceId | int | NN | | Logic→tblAfcDevice |
| DeviceSeq | bigint | NN | | Số thứ tự trên thiết bị |
| TappedAt | timestamptz | NN | | |
| TapType | varchar(10) | NN | | `IN`, `OUT` |
| FareMediumId | uuid | NN | IX, FK | |
| StopId | int | NULL | FK→tblStop | Điểm / ga lúc quẹt |
| ResultCode | varchar(20) | NN | | `ALLOW`, `DENY_INSUFFICIENT`, `DENY_EXPIRED`, … |

`UX (DeviceId, DeviceSeq, BusinessDate)`. Index: `(FareMediumId, TappedAt DESC)`.

Giấy / cắt: ReceivedAt, IsOffline, TransitAccountId, PresentedTicketId, RouteVariantId, VehicleId, DenyReason, Raw*, INSPECT.

### 4.3 `tblRide` (AC-MIN, P0) — ngoại lệ ~12 cột nghiệp vụ

> **Mục đích:** Chuyến đã ghép + cước cuối. Đầu vào `RideQuery` (DTi, vé lượt) và bài hold/release buýt.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RideId | bigint | NN | PK | |
| BusinessDate | date | NN | IX | = ngày tap-in |
| FareMediumId | uuid | NN | IX, FK | |
| PassengerTicketId | uuid | NULL | IX, FK | Vé thời gian chi trả (nếu có) |
| RouteId | int | NN | IX, FK | |
| OrganizationId | int | NN | FK | Snapshot từ `tblRoute.OrganizationId` |
| OriginStopId | int | NULL | FK→tblStop | |
| DestinationStopId | int | NULL | FK→tblStop | Null khi `OPEN` / có thể null khi `MISSED_OUT` |
| BoardedAt | timestamptz | NN | | |
| DistanceM | int | NULL | | Mét đã đi (`bᵢ`); null khi còn `OPEN` |
| HeldAmountVnd | bigint | NULL | | Bus ví: tạm giữ đến cuối tuyến lúc lên |
| FareAmountVnd | bigint | NULL | | Cước cuối (0 vé tháng / miễn phí / RING1; = Held nếu quên xuống) |
| Status | varchar(20) | NN | | `OPEN`, `COMPLETED`, `MISSED_OUT` |

Ràng buộc:

- `CK`: `FareAmountVnd IS NULL OR FareAmountVnd >= 0`.
- `CK`: `Status = 'OPEN'` ⇒ `DestinationStopId IS NULL` và `DistanceM IS NULL`.
- Index bù trừ: `(BusinessDate, RouteId, OrganizationId)`, `(PassengerTicketId, BusinessDate)` WHERE ticket NOT NULL.

**Hoàn phần thừa (không cột riêng):** khi `COMPLETED` và có hold, `release = HeldAmountVnd − FareAmountVnd`. Khi `MISSED_OUT`, không hoàn (`FareAmountVnd = HeldAmountVnd`).

Giấy / cắt: TapInId/TapOutId, ModeId, RouteVariantId, PassengerId, CoverageType, DistanceSource, ExitInferred, FareRule/Base/PerKm, PaymentClass, ReleasedAmountVnd, FareWeightMilli, FareStatus, Ledger*, Matched/Charged, MatchingVersion.

### 4.4 Thuật toán ghép & tính cước (ứng dụng)

**A. Ghép tap → ride**

1. `IN` + `ALLOW` → tạo Ride `OPEN`, Origin = StopId, Held theo quy tắc B, OrganizationId = Route.OrganizationId.
2. `OUT` → tìm Ride `OPEN` cùng `FareMediumId` trong cửa sổ giờ → gán Destination, DistanceM từ tích lũy, `COMPLETED`, FareAmount theo B.
3. Quên xuống (job hoặc không có OUT): `MISSED_OUT`, `FareAmountVnd = HeldAmountVnd` (không hoàn).

**B. Chi trả (thứ tự)**

1. Điểm lên `RING1`, buýt trợ giá, trong 01/07/2026–30/06/2027 → `FareAmountVnd = 0`, không hold (hoặc hold 0).
2. Entitlement `FREE` còn hiệu lực → cước 0; vẫn ghi chuyến.
3. Vé thời gian còn hạn → cước 0, không trừ ví; lưu `PassengerTicketId`; tap-out chỉ thống kê / DTi.
4. Ví buýt: tap-in hold = cước đến cuối tuyến (`TotalDistanceM`); thiếu số dư → `DENY_INSUFFICIENT`. Tap-out: fare thực = `FareQuote`(cự ly đã đi); release = hold − thực.
5. Metro ví: trừ một lần theo cặp ga (qua `FareQuote`); không hold/release kiểu buýt.

**C. Công thức vé lượt** — một backend Thu (`FareQuote`). Số bắt buộc: metro 1→2 = 8.595; bus tiền mặt 1 km = 4.000; buýt điện tử 6 km theo hold/release trong 00 §5.

Trọng số DTi **không lưu trên Ride**: Tuấn Anh tính từ `DistanceM` + mode tuyến qua `FareWeightRate`.

### 4.5–4.7 Giấy

`tblRideAdjustment`, `tblBlacklistEntry`, `tblBusinessDateLock` — thiết kế, không code đến 20/11.

## 5. Bảng quan hệ (P0)

| Cha | Con | Loại | FK | Ghi chú |
|---|---|---|---|---|
| tblFareMedium | tblTapEvent / tblRide | 1 – n | FareMediumId | |
| tblStop | tblTapEvent | 1 – n | StopId | |
| tblRoute / tblOrganization | tblRide | 1 – n | snapshot | |
| tblPassengerTicket | tblRide | 1 – n | PassengerTicketId | nullable |
| tblStop | tblRide | origin / dest | OriginStopId, DestinationStopId | |

## 6. Quy tắc vận hành P0

1. Idempotency quẹt: `UNIQUE (DeviceId, DeviceSeq, BusinessDate)`.
2. Snapshot trên ride: `OrganizationId`, `PassengerTicketId`, `HeldAmountVnd`, `FareAmountVnd`, `DistanceM`.
3. Demo không dữ liệu muộn / không GPS suy điểm xuống / không hiệu chỉnh lệch đồng hồ thiết bị.
4. Unit test bắt buộc của Bảo: buýt 6 km hold / release / quên xuống.

## 7. Ngoài phạm vi / đã cắt (tinh gọn 10/2026)

Raw event, blacklist, khóa ngày, adjustment, partition, cột tap phụ, CoverageType/FareStatus trùng, FareWeightMilli và snapshot giá trên ride, ReleasedAmountVnd, ledger FK trên ride, MatchingVersion.
