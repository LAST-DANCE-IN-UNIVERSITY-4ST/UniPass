# 02 – Tổ chức, Mạng lưới & Thiết bị AFC

## 1. Phạm vi

Nguồn "sự thật" về **ai vận hành tuyến nào**, **tuyến đi qua điểm dừng nào cách nhau bao xa**, **thiết bị nào đặt ở đâu**. Đây là đầu vào của 2 phép tính tiền:

- Cự ly = cự ly tích lũy ga/điểm dừng xuống − lên (`tblRouteVariantStop.CumulativeDistanceM`) → giá vé lượt.
- Nhà vận hành của tuyến (`tblRoute.OrganizationId`) được **snapshot** vào `tblRide.OrganizationId` lúc quẹt → nhà vận hành nhận doanh thu.

Tương ứng AFC cấp 1–2 (thiết bị đọc ghi, máy tính tại ga).

**P0 đến 20/11:** chỉ code các bảng mục 4.1, 4.4, 4.6, 4.7, 4.8, 4.11 (đã tinh gọn). Các bảng còn lại trong sơ đồ mục 2 để trên giấy.

**Cột audit chuẩn** (mọi bảng P0 catalog): `CreatedAt`, `CreatedBy`, `UpdatedAt`, `UpdatedBy`, `RowVersion`. Không liệt kê lại ở từng bảng cột nghiệp vụ dưới đây. Mục tiêu: mỗi bảng P0 ≤ 8 cột nghiệp vụ.

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblOrganization ||--o{ tblRoute : "operates"
  tblRoute ||--o{ tblRouteVariant : "1-n"
  tblRouteVariant ||--o{ tblRouteVariantStop : "n-n decomposed"
  tblStop ||--o{ tblRouteVariantStop : "n-n decomposed"
  tblOrganization ||--o{ tblAfcDevice : "owns"
  tblStop ||--o{ tblAfcDevice : "hosts"

  tblRoute {
    int RouteId PK
    int OrganizationId FK
    smallint ModeId
  }
  tblRouteVariantStop {
    int RouteVariantId "PK, FK"
    smallint SeqNo PK
    int StopId FK
    int CumulativeDistanceM
  }
```

Giấy (không migration P0): `tblOrganizationBankAccount`, `tblTransportMode` (mode lưu `ModeId` trên tuyến), `tblRouteOperator`, `tblVehicle`, `tblVehicleAssignment`, `tblDeviceCredential`, cây `ParentStopId` / tọa độ GPS.

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblOrganization`, `tblRoute`, `tblRouteVariant`, `tblStop`, `tblAfcDevice` | R – `int` identity + Code | JOIN bởi fact (`RouteId`, `StopId`, `OrganizationId`) → `int` nhỏ |
| `tblRouteVariant` | R + `Version` | Đổi lộ trình → variant mới (`Version+1`), không sửa cự ly bản đã có chuyến |
| `tblRouteVariantStop` | J – `(RouteVariantId, SeqNo)` | Không dùng `(RouteVariantId, StopId)` vì tuyến vòng có thể qua một điểm hai lần |
| `tblAfcDevice` | R + `DeviceSerial` UNIQUE | Ingest map serial → `DeviceId` khi ghi `tblTapEvent` |

## 4. Chi tiết bảng

### 4.1 `tblOrganization` (AC-FULL, P0)

> **Mục đích:** Danh bạ tổ chức tham gia UniPass (nhà vận hành, Trung tâm QL&ĐH, Sở…). Căn cứ biết tiền vé chia cho đơn vị nào và phân quyền theo tổ chức (domain 01, 08).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| OrganizationId | int | NN | PK | |
| OrganizationCode | varchar(30) | NN | UX | |
| OrganizationName | varchar(200) | NN | | |
| OrganizationType | varchar(25) | NN | | `BUS_OPERATOR`, `METRO_OPERATOR`, `CLEARING_CENTER`, `REGULATOR`, `FINANCE_AUTHORITY`, `PAYMENT_PROVIDER` |
| IsSettlementParty | bool | NN | | `true` = tham gia bù trừ (nhà vận hành) |
| IsActive | bool | NN | | |

Giấy: `ParentOrganizationId`, `TaxCode`, tài khoản ngân hàng.

### 4.2 `tblOrganizationBankAccount` (giấy)

Payout / collection theo tổ chức. Ngoài phạm vi code đến 20/11.

### 4.3 `tblTransportMode` (giấy)

Danh mục `BUS` / `METRO`. P0 lưu `ModeId` (`1` = BUS, `2` = METRO) trên `tblRoute`, không bắt buộc bảng riêng.

### 4.4 `tblRoute` (AC-FULL, P0)

> **Mục đích:** Tuyến theo nghĩa hành khách (`BUS_01`, `METRO_2A`). Gắn **một** nhà vận hành demo qua `OrganizationId` (không dùng `tblRouteOperator` trong P0).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteId | int | NN | PK | |
| RouteCode | varchar(20) | NN | UX | `BUS_01`, `METRO_2A`, … |
| RouteName | varchar(200) | NN | | |
| ModeId | smallint | NN | | `1` BUS, `2` METRO — khớp `tblFareRule` |
| OrganizationId | int | NN | FK→tblOrganization | Nhà vận hành demo của tuyến |
| IsSubsidized | bool | NN | | Tuyến trợ giá (miễn Vành đai 1 chỉ áp buýt trợ giá) |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |

Giấy: `RouteKind`, `OpenedDate` / `ClosedDate`, lịch sử nhiều nhà vận hành / `ShareRatio`.

### 4.5 `tblRouteOperator` (giấy)

Phân rã n–n Route ↔ Organization theo thời gian. P0 thay bằng `tblRoute.OrganizationId`.

### 4.6 `tblRouteVariant` (AC-FULL, P0)

> **Mục đích:** Một phiên bản lộ trình (chiều + version) kèm cự ly tổng đến cuối tuyến (hold tiền mặt / quên xuống).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteVariantId | int | NN | PK | |
| RouteId | int | NN | FK, IX | |
| DirectionCode | varchar(4) | NN | | `OUT`, `IN`, `LOOP` |
| Version | smallint | NN | | |
| TotalDistanceM | int | NN | | Mét đến cuối tuyến |
| ValidFrom | date | NN | | |

`UX (RouteId, DirectionCode, Version)`. Đổi điểm dừng → tạo version mới; không `UPDATE` cự ly version đã có chuyến.

Giấy: `VariantName`, `ValidTo` (đóng bản cũ bằng cách chỉ seed / dùng version mới nhất).

### 4.7 `tblStop` (AC-FULL, P0)

> **Mục đích:** Điểm dừng / nhà ga. `ZoneCode` quyết định miễn cước Vành đai 1.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| StopId | int | NN | PK | |
| StopCode | varchar(30) | NN | UX | |
| StopName | varchar(200) | NN | | |
| ZoneCode | varchar(12) | NN | | `RING1` hoặc `OUTSIDE` |
| Status | varchar(10) | NN | | `ACTIVE`, `CLOSED` |

Giấy: `StopKind`, `ParentStopId`, Latitude / Longitude (GPS suy điểm xuống).

### 4.8 `tblRouteVariantStop` (AC-FULL, P0)

> **Mục đích:** Thứ tự điểm trên variant + cự ly tích lũy — nền tính giá theo km.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteVariantId | int | NN | PK, FK | |
| SeqNo | smallint | NN | PK | Thứ tự dừng |
| StopId | int | NN | FK, IX | |
| CumulativeDistanceM | int | NN | | Mét từ điểm đầu |

`CK (CumulativeDistanceM >= 0)`; trigger: cự ly **không giảm** theo `SeqNo`. Điểm cuối = `SeqNo` lớn nhất (hoặc `CumulativeDistanceM = TotalDistanceM` của variant).

Cự ly lên→xuống (cùng variant) = `ABS(Cum_xuống − Cum_lên)`.

Giấy: `IsTerminal`, ma trận metro riêng (`tblMetroFareMatrix`, domain 04).

### 4.9–4.10 `tblVehicle`, `tblVehicleAssignment` (giấy)

Xe và ca chạy. Demo: điểm dừng lấy từ thiết bị / request cổng, không gán xe.

### 4.11 `tblAfcDevice` (AC-FULL, P0)

> **Mục đích:** Thiết bị quẹt (cổng / validator). Map `DeviceSerial` → `DeviceId` cho idempotency tap.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DeviceId | int | NN | PK | |
| DeviceSerial | varchar(50) | NN | UX | |
| DeviceType | varchar(15) | NN | | `GATE`, `VALIDATOR`, `BUS_VALIDATOR` (demo) |
| OrganizationId | int | NN | FK | Chủ thiết bị |
| StopId | int | NULL | FK | Cổng / điểm gắn thiết bị |
| Status | varchar(12) | NN | | `ACTIVE`, `FAULTY`, `RETIRED` |

Giấy: `VehicleId`, firmware, lệch đồng hồ, heartbeat, chứng chỉ mTLS (`tblDeviceCredential`).

### 4.12 `tblDeviceCredential` (giấy)

Chứng chỉ thiết bị. Ngoài phạm vi code.

## 5. Bảng quan hệ (P0)

| Cha | Con | Loại | FK | ON DELETE |
|---|---|---|---|---|
| tblOrganization | tblRoute | 1 – n | OrganizationId | RESTRICT |
| tblRoute | tblRouteVariant | 1 – n | RouteId | RESTRICT |
| tblRouteVariant ↔ tblStop | tblRouteVariantStop | n – n | RouteVariantId, StopId | RESTRICT |
| tblOrganization | tblAfcDevice | 1 – n | OrganizationId | RESTRICT |
| tblStop | tblAfcDevice | 1 – n | StopId | RESTRICT |

## 6. Quy tắc nghiệp vụ

1. Nhà vận hành lúc đi = `tblRoute.OrganizationId`, **snapshot** vào `tblRide.OrganizationId`. Đổi danh mục sau không sửa chuyến cũ.
2. Đổi lộ trình/điểm dừng ⇒ tạo `tblRouteVariant` version mới; không `UPDATE` cự ly variant đã có chuyến.
3. Bus/metro: cự ly lấy từ tích lũy trên tuyến, không khoảng cách đường chim bay. Demo không suy điểm xuống bằng GPS.
4. Metro nhiều tuyến: mỗi tuyến một `tblRoute` + variant riêng; cự ly hai tuyến khác nhau không cộng một cước.
5. `tblRouteVariantStop` và `tblStop` nhỏ → được cache trong bộ nhớ ứng dụng.

## 7. Ngoài phạm vi / đã cắt khỏi P0 (tinh gọn 10/2026)

Cây tổ chức, MST, ngân hàng tổ chức, `tblRouteOperator` + `ShareRatio`, loại tuyến chi tiết, ngày mở/đóng tuyến, tên variant / `ValidTo`, loại điểm / sân ga con, GPS, cờ `IsTerminal`, xe, ca chạy, firmware / clock / heartbeat / credential thiết bị.
