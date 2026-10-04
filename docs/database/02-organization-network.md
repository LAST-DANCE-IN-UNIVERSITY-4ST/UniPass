# 02 – Tổ chức, Mạng lưới & Thiết bị AFC

## 1. Phạm vi

Nguồn "sự thật" về **ai vận hành tuyến nào**, **tuyến đi qua điểm dừng nào cách nhau bao xa**, **thiết bị nào đặt ở đâu**. Đây là đầu vào của 2 phép tính tiền:

- Cự ly = cự ly tích lũy ga/điểm dừng xuống − lên (`tblRouteVariantStop.CumulativeDistanceM`) → giá vé lượt.
- Tuyến/nhà vận hành tại thời điểm chuyến đi → nhà vận hành nhận doanh thu.

Tương ứng AFC cấp 1–2 (thiết bị đọc ghi, máy tính tại ga).

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblOrganization ||--o{ tblOrganization : "parent"
  tblOrganization ||--o{ tblOrganizationBankAccount : "1-n"
  tblTransportMode ||--o{ tblRoute : "1-n"
  tblRoute ||--o{ tblRouteVariant : "1-n"
  tblRoute ||--o{ tblRouteOperator : "n-n decomposed"
  tblOrganization ||--o{ tblRouteOperator : "n-n decomposed"
  tblRouteVariant ||--o{ tblRouteVariantStop : "n-n decomposed"
  tblStop ||--o{ tblRouteVariantStop : "n-n decomposed"
  tblStop ||--o{ tblStop : "parent"
  tblOrganization ||--o{ tblVehicle : "owns"
  tblVehicle ||--o{ tblVehicleAssignment : "1-n"
  tblRouteVariant ||--o{ tblVehicleAssignment : "1-n"
  tblOrganization ||--o{ tblAfcDevice : "owns"
  tblStop ||--o{ tblAfcDevice : "hosts"
  tblVehicle ||--o| tblAfcDevice : "1-0..1 per device slot"
  tblAfcDevice ||--o{ tblDeviceCredential : "1-n"

  tblRouteOperator {
    int RouteId PK_FK
    int OrganizationId PK_FK
    date ValidFrom PK
    numeric ShareRatio
  }
  tblRouteVariantStop {
    int RouteVariantId PK_FK
    smallint SeqNo PK
    int StopId FK
    int CumulativeDistanceM
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblOrganization`, `tblTransportMode`, `tblRoute`, `tblRouteVariant`, `tblStop`, `tblVehicle`, `tblAfcDevice` | R – `int` identity + Code | Vài nghìn dòng nhưng **được JOIN bởi mọi bảng fact** (`RouteId`, `StopId`, `OrganizationId` nằm trong từng chuyến đi, từng dòng bù trừ) → `int` (4 byte) giúp index fact nhỏ. Dữ liệu seed/đồng bộ từ nhà vận hành khớp theo `...Code` |
| `tblRouteVariant` | R + `Version` | Tuyến điều chỉnh lộ trình **không sửa variant cũ**: tạo variant mới (`Version+1`) và đóng variant cũ. Chuyến đi cũ vẫn trỏ đúng lộ trình khi nó xảy ra, cự ly không đổi hồi tố |
| `tblRouteOperator`, `tblRouteVariantStop` | J – khóa ghép | `tblRouteVariantStop` PK = `(RouteVariantId, SeqNo)`, **không** phải `(RouteVariantId, StopId)` vì tuyến vòng/ngã tư có thể qua 1 điểm dừng 2 lần |
| `tblVehicleAssignment` | bigint identity | Phát sinh liên tục (mỗi ca chạy) |
| `tblAfcDevice` | R + `DeviceSerial` UNIQUE | Thiết bị gửi sự kiện kèm `DeviceSerial`; ingest map sang `DeviceId` (int) khi ghi `tblTapEvent` để fact nhỏ gọn. Thay thiết bị hỏng ⇒ bản ghi mới, serial mới |
| `tblDeviceCredential` | R | |

## 4. Chi tiết bảng

### 4.1 `tblOrganization` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| OrganizationId | int | NN | PK | |
| OrganizationCode | varchar(30) | NN | UX | |
| OrganizationName | varchar(200) | NN | | |
| OrganizationType | varchar(25) | NN | | `BUS_OPERATOR`, `METRO_OPERATOR`, `CLEARING_CENTER` (Trung tâm QL&ĐH GT Hà Nội), `REGULATOR` (Sở Xây dựng), `FINANCE_AUTHORITY` (Sở Tài chính), `PAYMENT_PROVIDER` |
| ParentOrganizationId | int | NULL | FK self | Cây tổ chức (tổng công ty → xí nghiệp) |
| TaxCode | varchar(20) | NULL | | |
| IsSettlementParty | bool | NN | | `true` = tham gia bù trừ (chỉ các nhà vận hành) |
| IsActive | bool | NN | | |

### 4.2 `tblOrganizationBankAccount` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| BankAccountId | int | NN | PK | |
| OrganizationId | int | NN | FK, IX | |
| BankCode | varchar(15) | NN | | |
| AccountNo | varchar(30) | NN | | Nhạy cảm, mã hóa cột |
| AccountName | varchar(150) | NN | | |
| Purpose | varchar(10) | NN | | `PAYOUT`, `COLLECTION` |
| ValidFrom / ValidTo | date | NN / NULL | | |

`UX (OrganizationId, Purpose) WHERE ValidTo IS NULL` – mỗi mục đích chỉ một tài khoản hiệu lực.

### 4.3 `tblTransportMode` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ModeId | smallint | NN | PK | |
| ModeCode | varchar(10) | NN | UX | `BUS`, `METRO` (BRT là xe buýt theo QĐ → `RouteKind`) |
| ModeName | varchar(50) | NN | | |

`ModeCode` quyết định bộ tham số `tblFareRule` (3.000+450/km vs 8.000+850/km).

### 4.4 `tblRoute` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteId | int | NN | PK | |
| RouteCode | varchar(20) | NN | UX | `BUS_01`, `BRT_01`, `METRO_2A`, `METRO_3_1` |
| RouteName | varchar(200) | NN | | |
| ModeId | smallint | NN | FK | |
| RouteKind | varchar(15) | NN | | `BUS_CITY`, `BUS_BRT`, `METRO_LINE` |
| IsSubsidized | bool | NN | | QĐ chỉ áp dụng cho tuyến có trợ giá |
| OpenedDate / ClosedDate | date | NN / NULL | | |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |

### 4.5 `tblRouteOperator` — phân rã n–n Route ↔ Organization theo thời gian (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteId | int | NN | PK, FK | |
| OrganizationId | int | NN | PK, FK | Nhà vận hành |
| ValidFrom | date | NN | PK | |
| ValidTo | date | NULL | | |
| ShareRatio | numeric(5,4) | NN | | Mặc định 1.0000; liên doanh thì chia (tổng = 1) |
| OperatorRole | varchar(15) | NN | | `PRIMARY`, `CO_OPERATOR` |

Ràng buộc: `CK (ShareRatio > 0 AND ShareRatio <= 1)`; constraint trigger: với một tuyến tại mọi ngày, tổng `ShareRatio` = 1. Truy vấn "ai vận hành tuyến X ngày D" dùng `ValidFrom <= D AND (ValidTo IS NULL OR ValidTo >= D)`.

### 4.6 `tblRouteVariant` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteVariantId | int | NN | PK | |
| RouteId | int | NN | FK, IX | |
| DirectionCode | varchar(4) | NN | | `OUT`, `IN`, `LOOP` |
| VariantName | varchar(150) | NULL | | |
| Version | smallint | NN | | |
| TotalDistanceM | int | NN | | Cự ly đến cuối tuyến (dùng cho tiền mặt/quên quẹt ra) |
| ValidFrom / ValidTo | date | NN / NULL | | |

`UX (RouteId, DirectionCode, Version)`; `EX` không chồng hiệu lực cùng `(RouteId, DirectionCode)`.

### 4.7 `tblStop` — điểm dừng bus / nhà ga (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| StopId | int | NN | PK | |
| StopCode | varchar(30) | NN | UX | |
| StopName | varchar(200) | NN | | |
| StopKind | varchar(15) | NN | | `BUS_STOP`, `BRT_STATION`, `METRO_STATION`, `PLATFORM` |
| ParentStopId | int | NULL | FK self | Sân ga/cổng → nhà ga |
| Latitude / Longitude | numeric(9,6) | NN | | Dùng định vị điểm xuống cho bus; có thể thêm `geography(Point)` (PostGIS) + GiST |
| Status | varchar(10) | NN | | |

### 4.8 `tblRouteVariantStop` — phân rã n–n RouteVariant ↔ Stop (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteVariantId | int | NN | PK, FK | |
| SeqNo | smallint | NN | PK | Thứ tự dừng |
| StopId | int | NN | FK, IX | |
| CumulativeDistanceM | int | NN | | Cự ly từ điểm đầu |
| IsTerminal | bool | NN | | Điểm cuối (cước tiền mặt/quên quẹt ra) |

Ràng buộc: `CK (CumulativeDistanceM >= 0)`; cự ly **không giảm** theo `SeqNo` (trigger). `IX (StopId, RouteVariantId)` cho tra "điểm này thuộc tuyến nào".

**Cự ly lên→xuống** (cùng variant) = `ABS(Cum_xuống − Cum_lên)`. Với metro, hàng nghìn cặp ga được cache ở `tblMetroFareMatrix` (domain 04).

### 4.9 `tblVehicle` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| VehicleId | int | NN | PK | |
| PlateNo | varchar(15) | NN | UX | Biển số (bus) / số hiệu đoàn tàu (metro) |
| OrganizationId | int | NN | FK, IX | Chủ phương tiện |
| ModeId | smallint | NN | FK | |
| Status | varchar(10) | NN | | |

### 4.10 `tblVehicleAssignment` — phương tiện chạy tuyến nào, lúc nào (AC-MIN)

Thiết bị quẹt trên xe không tự biết đang chạy tuyến nào; bảng này (nguồn: lịch chạy + tài xế đăng nhập thiết bị) là cơ sở **gán chuyến đi cho tuyến và nhà vận hành**.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| VehicleAssignmentId | bigint | NN | PK | |
| VehicleId | int | NN | FK | |
| RouteVariantId | int | NN | FK | |
| DriverStaffId | uuid | NULL | FK→tblStaff | |
| StartAt / EndAt | timestamptz | NN / NULL | | |
| Source | varchar(15) | NN | | `SCHEDULE`, `DRIVER_LOGIN`, `MANUAL` |

`EX (VehicleId WITH =, tstzrange(StartAt, EndAt) WITH &&)` – một xe không chạy hai tuyến cùng lúc.

### 4.11 `tblAfcDevice` (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DeviceId | int | NN | PK | |
| DeviceSerial | varchar(50) | NN | UX | Khóa tự nhiên từ thiết bị |
| DeviceType | varchar(15) | NN | | `GATE`, `VALIDATOR`, `TVM`, `HANDHELD_POS`, `BUS_VALIDATOR` |
| OrganizationId | int | NN | FK | Chủ sở hữu/vận hành |
| StopId | int | NULL | FK | Cổng soát vé ở ga |
| VehicleId | int | NULL | FK | Máy quẹt trên xe |
| FirmwareVersion | varchar(20) | NULL | | |
| ClockOffsetSeconds | int | NN | | Độ lệch đồng hồ gần nhất → hiệu chỉnh `TappedAt` |
| LastHeartbeatAt | timestamptz | NULL | | |
| Status | varchar(12) | NN | | `ACTIVE`, `FAULTY`, `RETIRED` |

`CK (num_nonnulls(StopId, VehicleId) <= 1)` – thiết bị gắn ga *hoặc* xe (TVM/POS tại quầy có thể cả hai null).

### 4.12 `tblDeviceCredential` — xác thực thiết bị bằng chứng chỉ (AC-FULL)

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| DeviceCredentialId | int | NN | PK | |
| DeviceId | int | NN | FK, IX | |
| CertThumbprint | varchar(64) | NN | UX | Vân tay chứng chỉ mTLS |
| ValidFrom / ValidTo | timestamptz | NN | | Xoay vòng không gián đoạn: cho phép 2 chứng chỉ hiệu lực chồng nhau |
| Status | varchar(10) | NN | | `ACTIVE`, `REVOKED` |

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblOrganization | tblOrganization | 1 – n (self) | ParentOrganizationId | RESTRICT | |
| tblOrganization | tblOrganizationBankAccount | 1 – n | OrganizationId | RESTRICT | |
| tblTransportMode | tblRoute | 1 – n | ModeId | RESTRICT | |
| tblRoute | tblRouteVariant | 1 – n | RouteId | RESTRICT | |
| tblRoute ↔ tblOrganization | tblRouteOperator | n – n | RouteId, OrganizationId | RESTRICT | Phân rã, có thời hạn |
| tblRouteVariant ↔ tblStop | tblRouteVariantStop | n – n | RouteVariantId, StopId | RESTRICT | Phân rã, có thứ tự |
| tblStop | tblStop | 1 – n (self) | ParentStopId | RESTRICT | |
| tblOrganization | tblVehicle | 1 – n | OrganizationId | RESTRICT | |
| tblVehicle ↔ tblRouteVariant | tblVehicleAssignment | n – n | VehicleId, RouteVariantId | RESTRICT | Phân rã theo khoảng thời gian |
| tblOrganization | tblAfcDevice | 1 – n | OrganizationId | RESTRICT | |
| tblStop | tblAfcDevice | 1 – n | StopId | RESTRICT | Cổng ở ga |
| tblVehicle | tblAfcDevice | 1 – n | VehicleId | RESTRICT | |
| tblAfcDevice | tblDeviceCredential | 1 – n | DeviceId | CASCADE | |

## 6. Quy tắc nghiệp vụ

1. **Tuyến thuộc nhà vận hành nào = tại thời điểm chuyến đi**, lấy từ `tblRouteOperator`; kết quả được **snapshot** vào `tblRide.OrganizationId` (domain 07) để bù trừ không phụ thuộc thay đổi sau này.
2. Đổi lộ trình/điểm dừng ⇒ tạo `tblRouteVariant` mới; không `UPDATE` cự ly của variant đang có chuyến đi.
3. Bus: điểm xuống suy ra từ GPS gần `tblStop` nhất trong `tblRouteVariantStop` của variant đang chạy; cự ly lấy từ cự ly tích lũy (không dùng khoảng cách đường chim bay).
4. Metro có nhiều tuyến (2A, 3.1): mỗi tuyến là một `tblRoute` với `tblRouteVariant` riêng. Ga trung chuyển dùng chung `tblStop` (hoặc dùng `ParentStopId`), cự ly *giữa hai tuyến khác nhau* không cộng gộp – mỗi chặng tính cước theo từng tuyến.
5. Mật độ truy cập: `tblRouteVariantStop` và `tblStop` rất nhỏ → cache toàn bộ trong bộ nhớ ứng dụng (invalidate theo `Version`).
