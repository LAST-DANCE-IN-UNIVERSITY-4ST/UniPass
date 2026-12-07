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
    int RouteId "PK, FK"
    int OrganizationId "PK, FK"
    date ValidFrom PK
    numeric ShareRatio
  }
  tblRouteVariantStop {
    int RouteVariantId "PK, FK"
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

> **Mục đích:** Đây là "danh bạ" mọi tổ chức tham gia hệ thống UniPass — không chỉ các nhà vận hành bus/BRT/metro, mà cả Trung tâm QL&ĐH GT Hà Nội (đơn vị bù trừ), Sở Xây dựng (cơ quan quản lý), Sở Tài chính và các đơn vị thanh toán. Bảng này trả lời câu hỏi "tổ chức này là ai, thuộc loại gì, có tham gia bù trừ doanh thu hay không" — là căn cứ để hệ thống biết tiền vé thu được cuối cùng phải chia cho đơn vị nào. Dữ liệu được quản trị viên hệ thống/Trung tâm QL&ĐH khởi tạo khi onboard một đơn vị mới, và được hầu hết các domain khác (tuyến, phương tiện, thiết bị, bù trừ) tham chiếu tới trong suốt vòng đời khai thác.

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

> **Mục đích:** Lưu các tài khoản ngân hàng gắn với một tổ chức, dùng để chi trả (payout) doanh thu bù trừ cho nhà vận hành hoặc thu tiền (collection) từ đối tác thanh toán. Khi module bù trừ doanh thu (domain 07) tính ra một nhà vận hành được nhận bao nhiêu tiền trong kỳ, hệ thống tra bảng này để biết chuyển vào tài khoản nào, tránh nhầm lẫn khi một tổ chức có nhiều tài khoản cho nhiều mục đích khác nhau. Dữ liệu do bộ phận tài chính/kế toán của Trung tâm QL&ĐH hoặc chính nhà vận hành khai báo và cập nhật khi thay đổi tài khoản nhận tiền.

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

> **Mục đích:** Phân loại tuyến theo phương thức vận tải cấp cao nhất — hiện tại là bus và metro (BRT được xem là một "loại tuyến" của bus, không phải mode riêng). Ý nghĩa nghiệp vụ quan trọng nhất là mỗi mode gắn với một bộ công thức tính giá vé khác nhau (ví dụ bus 3.000đ + 450đ/km, metro 8.000đ + 850đ/km), nên khi tính cước, hệ thống phải biết chuyến đi thuộc mode nào trước khi áp đúng công thức. Dữ liệu gần như tĩnh, do đội thiết kế nghiệp vụ/đơn vị quản lý khai báo một lần khi triển khai hệ thống và hiếm khi thay đổi.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| ModeId | smallint | NN | PK | |
| ModeCode | varchar(10) | NN | UX | `BUS`, `METRO` (BRT là xe buýt theo QĐ → `RouteKind`) |
| ModeName | varchar(50) | NN | | |

`ModeCode` quyết định bộ tham số `tblFareRule` (3.000+450/km vs 8.000+850/km).

### 4.4 `tblRoute` (AC-FULL)

> **Mục đích:** Đại diện cho một tuyến vận tải công cộng theo đúng nghĩa hành khách hiểu (ví dụ "tuyến buýt 01", "tuyến metro 2A") — là đơn vị nghiệp vụ gốc để gắn nhà vận hành, lộ trình, điểm dừng và chính sách trợ giá. Bảng này trả lời "tuyến này thuộc mode nào, có được trợ giá không, đang hoạt động hay đã ngừng" — những thông tin ảnh hưởng trực tiếp đến cách tính giá vé và việc tuyến có được tính bù trừ ngân sách trợ giá hay không. Dữ liệu do đơn vị quản lý mạng lưới (Sở Xây dựng/Trung tâm QL&ĐH) khai báo khi mở tuyến mới hoặc điều chỉnh trạng thái tuyến.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RouteId | int | NN | PK | |
| RouteCode | varchar(20) | NN | UX | `BUS_01`, `BRT_01`, `METRO_2A`, `METRO_3_1` |
| RouteName | varchar(200) | NN | | |
| ModeId | smallint | NN | FK | |
| RouteKind | varchar(15) | NN | | `BUS_CITY`, `BUS_BRT`, `BUS_TOURIST`, `METRO_LINE`. `BUS_TOURIST` = buýt du lịch (không miễn RING1, UP-RIDE-07; UNI-100 Q9 a) |
| IsSubsidized | bool | NN | | QĐ chỉ áp dụng cho tuyến có trợ giá |
| OpenedDate / ClosedDate | date | NN / NULL | | |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |

### 4.5 `tblRouteOperator` — phân rã n–n Route ↔ Organization theo thời gian (AC-FULL)

> **Mục đích:** Trả lời câu hỏi cốt lõi cho việc bù trừ doanh thu: "tuyến này, vào ngày hôm đó, do (những) nhà vận hành nào khai thác, và mỗi bên được hưởng bao nhiêu phần trăm doanh thu?". Một tuyến có thể đổi nhà thầu theo thời gian (hết hợp đồng, đấu thầu lại) hoặc do nhiều đơn vị liên doanh cùng khai thác và chia theo tỷ lệ (`ShareRatio`), nên bảng này lưu lịch sử gán kèm khoảng hiệu lực thay vì chỉ một nhà vận hành cố định. Hệ thống bù trừ (domain 07) dùng dữ liệu này tại đúng thời điểm chuyến đi diễn ra để xác định tiền vé thu được sẽ phân bổ cho ai; dữ liệu do bộ phận quản lý hợp đồng/vận tải cập nhật mỗi khi có thay đổi nhà thầu hoặc tỷ lệ liên doanh.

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

> **Mục đích:** Một tuyến thực tế thường có nhiều "phiên bản lộ trình" — chiều đi và chiều về đi qua các điểm dừng khác nhau (`DirectionCode`), và lộ trình có thể được điều chỉnh theo thời gian (mở rộng, bớt điểm dừng). Bảng này lưu từng biến thể cụ thể đó, kèm cự ly tổng và khoảng hiệu lực, để khi lộ trình thay đổi hệ thống tạo bản ghi mới thay vì sửa đè lên bản ghi cũ — nhờ vậy các chuyến đi đã xảy ra trong quá khứ vẫn tính đúng cự ly/giá vé theo lộ trình tại thời điểm đó. Dữ liệu do đơn vị quản lý mạng lưới cập nhật mỗi khi có quyết định điều chỉnh lộ trình tuyến.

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

> **Mục đích:** Danh mục vật lý mọi điểm dừng xe buýt/BRT và nhà ga, sân ga, cổng soát vé của metro (dùng `ParentStopId` để thể hiện quan hệ sân ga thuộc về nhà ga lớn). Đây là nơi lưu tọa độ để xác định hành khách lên/xuống ở đâu — với bus, hệ thống dùng GPS phương tiện so khớp với điểm dừng gần nhất để suy ra điểm xuống khi hành khách không quẹt thẻ ra; với metro, mỗi ga là một điểm chính xác gắn cổng soát vé. Dữ liệu do đơn vị quản lý hạ tầng/nhà vận hành khai báo khi mở điểm dừng/ga mới và được tham chiếu bởi lộ trình tuyến cũng như vị trí lắp đặt thiết bị AFC.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| StopId | int | NN | PK | |
| StopCode | varchar(30) | NN | UX | |
| StopName | varchar(200) | NN | | |
| StopKind | varchar(15) | NN | | `BUS_STOP`, `BRT_STATION`, `METRO_STATION`, `PLATFORM` |
| ParentStopId | int | NULL | FK self | Sân ga/cổng → nhà ga |
| Latitude / Longitude | numeric(9,6) | NN | | Dùng định vị điểm xuống cho bus; có thể thêm `geography(Point)` (PostGIS) + GiST |
| ZoneCode | varchar(12) | NN | | `RING1` hoặc `OUTSIDE`. Điểm lên `RING1` + xe buýt trợ giá trong 01/07/2026–30/06/2027 → miễn cước (NQ 68/2026/NQ-HĐND Điều 8 khoản 1; đã chốt 16/11/2026 UNI-90 R1 b: miễn khi cả điểm lên và điểm xuống `RING1`; Vành đai 1 = 9 phường theo NQ 57/2025/NQ-HĐND Điều 3 khoản 6, R2) |
| Status | varchar(10) | NN | | |

### 4.8 `tblRouteVariantStop` — phân rã n–n RouteVariant ↔ Stop (AC-FULL)

> **Mục đích:** Lưu thứ tự chính xác các điểm dừng/ga trên từng biến thể lộ trình, kèm cự ly tích lũy tính từ điểm đầu tuyến (`CumulativeDistanceM`) — đây chính là dữ liệu nền để tính giá vé theo km (lấy hiệu số cự ly điểm xuống trừ điểm lên). Nhờ đánh số thứ tự (`SeqNo`) thay vì chỉ liệt kê điểm dừng, bảng xử lý được cả trường hợp tuyến vòng đi qua cùng một điểm dừng nhiều lần. Dữ liệu được tạo/cập nhật cùng lúc với `tblRouteVariant` mỗi khi đơn vị quản lý mạng lưới khảo sát và công bố lộ trình chi tiết của tuyến.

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

> **Mục đích:** Danh mục phương tiện vật lý — xe buýt (theo biển số) hoặc đoàn tàu metro (theo số hiệu) — cùng tổ chức sở hữu/vận hành và mode tương ứng. Bảng này là mắt xích trung gian cần thiết vì thiết bị AFC (đầu đọc trên xe) và việc gán chuyến đi đều gắn với một phương tiện cụ thể, chứ không gắn trực tiếp với tuyến; từ phương tiện mới suy ngược ra được tuyến/nhà vận hành đang phục vụ tại một thời điểm. Dữ liệu do nhà vận hành đăng ký khi đưa phương tiện vào khai thác và cập nhật khi phương tiện ngừng hoạt động/bảo trì.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| VehicleId | int | NN | PK | |
| PlateNo | varchar(15) | NN | UX | Biển số (bus) / số hiệu đoàn tàu (metro) |
| OrganizationId | int | NN | FK, IX | Chủ phương tiện |
| ModeId | smallint | NN | FK | |
| Status | varchar(10) | NN | | |

### 4.10 `tblVehicleAssignment` — phương tiện chạy tuyến nào, lúc nào (AC-MIN)

Thiết bị quẹt trên xe không tự biết đang chạy tuyến nào; bảng này (nguồn: lịch chạy + tài xế đăng nhập thiết bị) là cơ sở **gán chuyến đi cho tuyến và nhà vận hành**.

> **Mục đích:** Nói cách khác, đây là "nhật ký ca chạy" — ghi lại trong khoảng thời gian `StartAt`–`EndAt`, một phương tiện cụ thể đang phục vụ biến thể lộ trình nào, do tài xế nào cầm lái và thông tin này đến từ đâu (lịch chạy định sẵn, tài xế tự đăng nhập thiết bị, hay nhập tay). Khi một lượt quẹt thẻ phát sinh trên xe, hệ thống tra bảng này theo `VehicleId` và thời điểm quẹt để suy ra chính xác tuyến/nhà vận hành cần ghi nhận doanh thu, vì bản thân đầu đọc trên xe chỉ biết nó thuộc phương tiện nào chứ không biết đang chạy tuyến gì. Dữ liệu được tạo tự động từ hệ thống điều độ/lịch chạy hoặc do tài xế xác nhận mỗi khi bắt đầu/kết thúc ca.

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

> **Mục đích:** Danh mục toàn bộ thiết bị thu phí tự động (AFC) trong hệ thống — cổng soát vé ở ga metro, đầu đọc trên xe buýt, máy bán vé tự động, POS cầm tay — cùng nơi lắp đặt (ga hoặc phương tiện) và tổ chức sở hữu/vận hành. Bảng này là gốc để đối chiếu mọi sự kiện quẹt thẻ gửi về: hệ thống dựa vào `DeviceSerial` để biết sự kiện đến từ thiết bị nào, từ đó suy ra vị trí (ga/xe) và nhà vận hành liên quan, đồng thời theo dõi tình trạng hoạt động (`Status`), độ lệch đồng hồ, lần gửi tín hiệu gần nhất để phát hiện thiết bị lỗi/mất kết nối. Dữ liệu do đội kỹ thuật/vận hành AFC đăng ký khi lắp đặt thiết bị mới và cập nhật liên tục qua các bản tin heartbeat từ chính thiết bị.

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

> **Mục đích:** Lưu các chứng chỉ số (mTLS) dùng để xác thực rằng một thiết bị AFC gửi dữ liệu về hệ thống trung tâm đúng là thiết bị hợp lệ đã đăng ký, chống giả mạo/chèn dữ liệu quẹt thẻ giả. Mỗi thiết bị có thể có nhiều chứng chỉ với khoảng hiệu lực chồng nhau để hỗ trợ xoay vòng chứng chỉ định kỳ mà không làm gián đoạn kết nối (cấp chứng chỉ mới trước khi chứng chỉ cũ hết hạn). Dữ liệu do hệ thống quản lý khóa/bảo mật (PKI) của đội kỹ thuật AFC tạo ra khi cấp phát hoặc thu hồi (`REVOKED`) chứng chỉ cho thiết bị.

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

## 7. Nhật ký thay đổi thiết kế

| Ngày | Task | Thay đổi | Lý do |
|---|---|---|---|
| 2026-10-30 | UNI-58 Q1 (a) | Đưa `tblRouteOperator` vào phạm vi **P0** (`00-danh-gia-va-pham-vi.md` §3). Migration + seed ở task mạng sau; giữ nguyên cột/ValidFrom–ValidTo | Snapshot `tblRide.OrganizationId` cần nguồn lịch sử nhà vận hành; không drop/đổi tên bảng |
| 2026-11-03 | UNI-100 follow-up | Migration `V23`: constraint trigger `TRG_tblRouteOperator_ShareSum` (deferred) — tổng `ShareRatio` = 1 theo từng `ValidFrom` mẫu của tuyến | §4.5 đã ghi trigger; V21 chỉ có CK từng dòng |
| 2026-11-03 | UNI-100 follow-up | **Chờ Answer Bảo — không tự thêm cột:** miễn RING1 loại trừ buýt du lịch (00 §1, UP-RIDE-07) nhưng `tblRoute` chưa biểu diễn “du lịch”. Calculator đã nhận cờ `touristRoute`; `TapService` tạm map `RouteKind = BUS_TOURIST` (CK hiện chưa cho phép). **Options:** (a) thêm `RouteKind = BUS_TOURIST` (sửa CK), (b) cột `IsTouristRoute boolean`, (c) quy ước khác có nguồn | Schema change rule: hỏi trước khi đổi cột/CHECK |
| 2026-11-03 | UNI-100 Q9 **a** | Answer Bảo: `RouteKind = BUS_TOURIST`. Migration `V24__route_kind_bus_tourist.sql` mở rộng `CK_tblRoute_Kind`. Không thêm cột mới. `TapService.isTouristRoute` / `Ring1WaiverCalculator(..., touristRoute)` dùng kind này | Giữ hàm nghiệp vụ miễn RING1 đúng luật khóa; không drop/rename cột |
| 2026-11-11 | hotfix hiển thị giờ xuất bến (anhnt9 yêu cầu, không mở task) | **Thêm** `tblTimetableNotice`, `tblRouteServiceWindow`, `tblTerminalDeparture`. Không khóa ngoại sang `tblRoute`. Không tham gia tính cước | Đọc thông báo Transerco 2048/TB-TCT, hiệu lực 01/09/2026. Ảnh chỉ có giờ xuất bến hai đầu của tuyến 01, 12, 15, 30, 31, 53A, 53B, dùng để hiển thị và gợi ý chuyến kế tiếp |
| 2026-11-11 | hotfix giờ tàu metro (anhnt9 yêu cầu, không mở task) | **Thêm** `tblMetroLineSnapshot`, `tblMetroStationSnapshot`, `tblMetroStationDeparture`. Không khóa ngoại sang `tblRoute` / `tblStop`. `PublishedDistanceM` chỉ để hiển thị, không thay cự ly `tblRouteVariantStop` | Chụp metrohanoi.vn ngày 2026-11-11: tuyến 2A (12 ga) và 3.1 (8 ga đang mở, đến Cầu Giấy). Giờ tại từng ga, ngày thường và cuối tuần, hai chiều. Không dùng để tính cước |
| 2026-11-11 | hotfix bản đồ hai đầu bến (anhnt9 yêu cầu, không mở task) | **Thêm** bốn cột nullable trên `tblRouteServiceWindow`: `TerminalALatitude`, `TerminalALongitude`, `TerminalBLatitude`, `TerminalBLongitude` `numeric(9,6)`. Migration `V37`. Seeder `seed/transerco-terminal-places.json` ghi đè mỗi lần API khởi động, kể cả khi thông báo Transerco đã có từ V33. Chỉ để vẽ bản đồ hai đầu bến. Không phải điểm dừng cước, không ghi vào `tblStop`, không đổi cự ly `tblRouteVariantStop` | Người clone phải thấy bản đồ mà không cần file tọa độ cứng ở frontend. Nguồn OpenStreetMap qua Photon, 2026-11-11 |
| 2026-11-11 | hotfix điểm dừng trên bản đồ chuyến (anhnt9 yêu cầu, không mở task) | **Thêm** `tblPublishedRouteStop`. Migration `V38`. Mỗi chiều A/B một danh sách điểm dừng theo thứ tự đi, gắn `tblRouteServiceWindow`, không khóa ngoại `tblStop`. Seeder `seed/transerco-route-stops.json` xóa và ghi lại mỗi lần API khởi động. Chỉ để hiển thị bản đồ. Không tham gia tính cước, không đổi cự ly `tblRouteVariantStop` | Mỗi chuyến phải hiện hết điểm dừng của chiều đó. Nguồn OpenStreetMap relation Hanoibus (Overpass, dữ liệu 2026-10-18): 01, 12, 15, 30, 31, 53A, 53B, mỗi tuyến hai chiều |
| 2026-11-10 | UNI-79 Q18, Q24 đến Q26 (anhnt9 quyết định, Bảo đã đồng ý đổi mã) | **Sửa dữ liệu, không đổi cột.** `NetworkDemoSeeder.applyRealNetwork` cập nhật idempotent `tblStop.StopCode/StopName/Latitude/Longitude` của Metro 2A (12 ga thật), Metro 3.1 (11 ga có trong tệp OSM) và BRT 01 (23 điểm đón, OSM relation 12031903) từ `server/src/main/resources/seed/hanoi-real-network.json` (nguồn OpenStreetMap, ODbL). Mã điểm đổi từ `METRO_G01…G12`, `METRO_3A_G01…G08`, `BRT_S01/S04` sang dạng `<TUYẾN>_<TÊN_GA_KHÔNG_DẤU>`, giữ nguyên `StopId` và liên kết; ga chưa có được tạo mới với `ZoneCode=OUTSIDE` (spec không nói ga nào thuộc RING1) | Toạ độ cũ là dữ liệu demo bịa, không đúng vị trí thật; bản đồ cần vị trí thật | **B** (Q26): đủ 12 ga 2A, giữ cự ly khoá ga 1→2 = 700 m và ga 1→12 = 12.500 m (8.595 / 18.625 VND), cự ly ga giữa chia theo tỷ lệ khoảng cách đường chim bay giữa các ga | Bỏ: giữ 7 ga cũ (A); tuyến `METRO_2B`, `METRO_3B`, `METRO_N01`, `BUS_03` không có nguồn thật nên **chưa xoá, chưa đổi** (cần người dùng xác nhận xoá, Q27). Bus Transerco 04/05: hai nguồn đã gửi lệch nhau (OSM: 04 Long Biên–BV Nội tiết TW cơ sở 2, 05 Mai Động–ĐH TN&MT; danh sách TIMBUS: 04 Long Biên–Bến xe Nước Ngầm, 05 KĐT Linh Đàm–Phú Diễn) nên chưa thay |
| 2026-11-23 | UNI-91 | Gợi ý hành trình đọc `tblRoute`, `tblRouteVariant`, `tblRouteVariantStop` (cự ly tích lũy) và `tblStop` (toạ độ, `ZoneCode`) qua các truy vấn chỉ đọc mới trong kho dữ liệu; `StopResponse` thêm `latitude`, `longitude`. Không thêm hay đổi bảng, cột | Chức năng tìm hành trình cho hành khách (UNI-91 SPECS 1.1 đến 1.21); báo Bảo (chủ tuyến và trạm) |
| 2026-12-07 | UNI-97 Q92 đến Q96 (anhnt9 yêu cầu) | **Thêm khóa ngoại, không đổi cột.** Migration `V55__route_mode_fk.sql`: `FK_tblRoute_Mode` (`tblRoute.ModeId` đến `tblTransportMode.ModeId`, `ON DELETE RESTRICT`) và chỉ mục `IX_tblRoute_Mode`. Chỉ `tblRoute`; `tblRide`, `tblVehicle`, `tblPassAllocationLine` cũng thiếu khóa ngoại `ModeId`, để mở (SPECS UNI-97 G-FK2) | §5 dòng "tblTransportMode – tblRoute, RESTRICT" đã có từ thiết kế, `V03` bỏ sót. Truy vấn kiểm trên DB local: 0 dòng lệch. Báo Tuấn Anh (chủ tuyến và trạm, CLAUDE.md) |
