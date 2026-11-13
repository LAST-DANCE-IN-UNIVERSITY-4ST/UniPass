# 07 – Sự kiện AFC, Chuyến đi & Tính cước

## 1. Phạm vi

Đây là **trái tim vận hành AFC** (cấp 0–3): nhận sự kiện quẹt từ thiết bị → ghép thành chuyến đi → tính cước → ghi sổ cái / trừ quyền vé. Domain này cung cấp dữ liệu thực tế đi lại cho bù trừ (domain 08).

Luồng chuẩn:

```
Thiết bị → tblAfcRawEvent (staging) → validate → tblTapEvent → match → tblRide → tính cước → tblLedgerEntry / cập nhật vé
                                                                    ↓ (sau khóa kỳ)
                                                              tblRideAdjustment
```

### Sai lệch so với bản Notion cũ cần sửa

| Bản cũ | Vấn đề | Thiết kế mới |
|---|---|---|
| `TAPS \|\|--o{ RIDES` | Sai hướng: một chuyến = 1 tap-in + 0..1 tap-out | `tblRide.TapInId` + `TapOutId` (cả hai nullable có điều kiện) |
| Không có staging / chống trùng thiết bị offline | Gửi lại sự kiện → trừ tiền 2 lần | `tblAfcRawEvent` + `UNIQUE (DeviceId, DeviceSeq, BusinessDate)` trên `tblTapEvent` |
| Không snapshot quy tắc giá / nhà vận hành | Đổi danh mục → tính lại sai | `FareRuleId`, `OrganizationId`, tham số giá trên `tblRide` |
| Không có cờ quên quẹt ra | Không khớp QĐ: tự tính đến cuối tuyến | `ExitInferred`, `DistanceSource` |
| Danh sách đen không có bảng | Khóa thẻ/vé không đẩy xuống thiết bị kịp | `tblBlacklistEntry` |

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblAfcDevice ||--o{ tblAfcRawEvent : "1-n"
  tblAfcRawEvent ||--o| tblTapEvent : "0..1 promoted"
  tblAfcDevice ||--o{ tblTapEvent : "1-n"
  tblFareMedium ||--o{ tblTapEvent : "1-n"
  tblPassengerTicket ||--o{ tblTapEvent : "presented"
  tblTapEvent ||--o| tblRide : "as tap-in"
  tblTapEvent ||--o| tblRide : "as tap-out"
  tblTransitAccount ||--o{ tblRide : "1-n"
  tblRoute ||--o{ tblRide : "1-n"
  tblOrganization ||--o{ tblRide : "snapshot operator"
  tblFareRule ||--o{ tblRide : "snapshot rule"
  tblPassengerTicket ||--o{ tblRide : "covers"
  tblRide ||--o{ tblRideAdjustment : "1-n after lock"
  tblFareMedium ||--o{ tblBlacklistEntry : "1-n"
  tblPassengerTicket ||--o{ tblBlacklistEntry : "1-n"
  tblTransitAccount ||--o{ tblBlacklistEntry : "1-n"

  tblTapEvent {
    bigint TapEventId PK
    date BusinessDate PK
    int DeviceId FK
    bigint DeviceSeq
    varchar TapType
    uuid FareMediumId FK
  }
  tblRide {
    bigint RideId PK
    date BusinessDate PK
    bigint TapInId FK
    bigint TapOutId FK
    varchar Status
    int DistanceM
    bigint FareAmountVnd
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblAfcRawEvent` | F – bigint + partition ngày nhận | Staging; có thể xóa/archive sau khi promote thành công N ngày |
| `tblTapEvent`, `tblRide` | **F** – bigint identity + partition `BusinessDate`, PK `(Id, BusinessDate)` | Hàng trăm triệu–tỷ dòng/năm. Index nhỏ, drop partition cũ dễ dàng |
| Khóa chống trùng tap | **D** – `UNIQUE (DeviceId, DeviceSeq, BusinessDate)` | Thiết bị tự đánh số `DeviceSeq` tăng dần; gửi lại offline không tạo dòng mới |
| `tblRideAdjustment` | E – UUIDv7 | Chứng từ điều chỉnh sau khóa, tham chiếu khiếu nại / bù trừ điều chỉnh |
| `tblBlacklistEntry` | bigint identity | Đồng bộ xuống thiết bị theo `Version` tăng dần |

**FK logic giữa fact:** `tblRide.TapInId` + `TapInBusinessDate` → `tblTapEvent` **không** tạo CONSTRAINT FK vật lý (chi phí ghi + khóa ghép). Job đêm đối soát tồn tại + không dùng chung 1 tap cho 2 ride.

**BusinessDate:** ngày vận hành theo múi giờ `Asia/Ho_Chi_Minh` của `TappedAt` (đã hiệu chỉnh `ClockOffsetSeconds` của thiết bị). Chuyến qua nửa đêm thuộc ngày **lên xe**.

## 4. Chi tiết bảng

### 4.1 `tblAfcRawEvent` — staging sự kiện thô (AC-MIN, partition)

> **Mục đích:** Bảng này là "vùng đệm" lưu nguyên văn mọi tín hiệu quẹt thẻ/mã QR mà thiết bị AFC (cổng soát vé, đầu đọc trên xe bus/BRT, cổng vào ga metro) gửi về server, trước khi hệ thống kịp kiểm tra tính hợp lệ. Nó tồn tại để xử lý thực tế vận hành: thiết bị có thể mất kết nối, gửi lại dữ liệu cũ khi có mạng trở lại, hoặc gửi payload sai định dạng do lỗi firmware — nếu ghi thẳng vào bảng sự kiện chính thức thì rủi ro trừ tiền hai lần hoặc làm bẩn dữ liệu báo cáo. Dữ liệu do chính thiết bị AFC tạo ra (qua kênh truyền nhận có ký số mTLS); hệ thống backend đọc vào ngay khi nhận (để phản hồi nhanh cho thiết bị), sau đó một tiến trình xác thực sẽ "promote" các bản ghi hợp lệ sang `tblTapEvent`, còn bản ghi lỗi/trùng thì giữ lại đây để tra soát sau.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RawEventId | bigint | NN | PK | |
| ReceivedDate | date | NN | PK, partition | Ngày **nhận** tại server |
| DeviceId | int | NULL | IX | Map từ `DeviceSerial` khi biết |
| DeviceSerial | varchar(50) | NN | | |
| Payload | jsonb | NN | | Bản ghi gốc từ thiết bị |
| PayloadSha256 | char(64) | NN | | |
| ReceivedAt | timestamptz | NN | | |
| ProcessingStatus | varchar(12) | NN | | `RECEIVED`, `PROMOTED`, `REJECTED`, `DUPLICATE` |
| RejectReason | varchar(200) | NULL | | |
| TapEventId / TapBusinessDate | bigint / date | NULL | | Sau khi promote |

Index: `(DeviceSerial, ReceivedAt DESC)`; BRIN `(ReceivedAt)`.

**Vì sao cần staging:** thiết bị offline / lệch schema firmware / chữ ký sai không được làm hỏng bảng fact sạch. Pipeline: nhận (ack nhanh) → validate chữ ký mTLS + schema → promote → `tblTapEvent`.

### 4.2 `tblTapEvent` — sự kiện quẹt đã chuẩn hóa (AC-MIN, partition)

> **Mục đích:** Đây là bảng "sự thật" ghi lại từng lượt quẹt thẻ/mã vé hợp lệ (quẹt vào `IN`, quẹt ra `OUT`, hoặc soát vé trên xe `INSPECT`) sau khi đã được xác thực và làm sạch từ `tblAfcRawEvent`. Mỗi dòng trả lời câu hỏi: ai quẹt, quẹt ở đâu, lúc nào, bằng phương tiện gì, và kết quả cho qua hay từ chối (`ResultCode`) kèm lý do. Đây là nguyên liệu đầu vào trực tiếp để bước tiếp theo ghép thành "chuyến đi" (`tblRide`) — hệ thống AFC tại cổng/thiết bị tạo ra dữ liệu này theo thời gian thực mỗi khi hành khách quẹt thẻ, còn các module ghép chuyến, tính cước và tra cứu lịch sử đi lại của hành khách (cho nhân viên soát vé, bộ phận CSKH, hoặc chính hành khách xem lịch sử) sẽ đọc lại dữ liệu này.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TapEventId | bigint | NN | PK | |
| BusinessDate | date | NN | PK | |
| DeviceId | int | NN | FK logic→tblAfcDevice | |
| DeviceSeq | bigint | NN | | Số thứ tự trên thiết bị |
| TappedAt | timestamptz | NN | | Thời điểm quẹt (đã hiệu chỉnh lệch đồng hồ) |
| ReceivedAt | timestamptz | NN | | Thời điểm server nhận |
| IsOffline | bool | NN | | `ReceivedAt − TappedAt` vượt ngưỡng |
| TapType | varchar(10) | NN | | `IN`, `OUT`, `INSPECT` (soát vé trên xe) |
| FareMediumId | uuid | NN | IX | Tra từ `TokenHash` |
| TransitAccountId | uuid | NULL | IX | Snapshot từ medium lúc quẹt |
| PresentedTicketId | uuid | NULL | | Vé HK đưa ra (vé lượt QR / vé thời gian) |
| StopId | int | NULL | | Ga/điểm dừng (cổng cố định hoặc GPS map) |
| RouteVariantId | int | NULL | | Từ `tblVehicleAssignment` tại `TappedAt` |
| VehicleId | int | NULL | | |
| ResultCode | varchar(20) | NN | | `ALLOW`, `DENY_NO_MEDIA`, `DENY_BLACKLIST`, `DENY_INSUFFICIENT`, `DENY_WRONG_STATION`, `DENY_EXPIRED`, `DENY_ALREADY_USED`… |
| DenyReason | varchar(200) | NULL | | |
| RawEventId | bigint | NULL | | Truy vết |
| RawReceivedDate | date | NULL | | |

Ràng buộc: `UX (DeviceId, DeviceSeq, BusinessDate)`. Index nóng: `(FareMediumId, TappedAt DESC)`, `(TransitAccountId, TappedAt DESC)`, `(BusinessDate, RouteVariantId)`.

### 4.2b `tblTapAttempt` — lượt quẹt bị từ chối (AC-MIN)

> **Mục đích:** ghi lại mỗi lượt quẹt hệ thống **từ chối** (QR sai hoặc hết hạn, thiếu số dư, không có chuyến đang mở, tuyến hoặc điểm không hợp lệ…). Một lượt quẹt bị từ chối làm giao dịch của nó bị hoàn lại nên không có dòng nào trong `tblTapEvent`; bảng này giữ phần còn lại để nhân viên đếm và giải thích lý do từ chối trên màn thống kê. Bảng **chỉ ghi sự kiện**: không tạo chuyến, không giữ tiền, không hoàn tiền, không có dòng sổ cái. Thêm ngày 13/11/2026 theo UNI-89 (R5 b), người dùng chọn tách bảng riêng để không đụng luồng `tblTapEvent` hiện tại.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TapAttemptId | bigint identity | NN | PK | |
| BusinessDate | date | NN | IX | Ngày vận hành (giờ Việt Nam) |
| AttemptedAt | timestamptz | NN | IX | Thời điểm quẹt |
| DeviceId | int | NN | | Thiết bị AFC (không FK, như `tblTapEvent`) |
| DeviceSeq | bigint | NN | | Số thứ tự trên thiết bị; không unique vì gửi lại cùng số là chuyện thường |
| TapType | varchar(10) | NN | | `IN` hoặc `OUT` |
| RouteId | int | NULL | IX | Tuyến gửi lên (không FK: có thể là tuyến không tồn tại) |
| StopId | int | NULL | | Điểm gửi lên (không FK) |
| FareMediumId | uuid | NULL | | Thẻ, khi đọc được QR |
| TransitAccountId | uuid | NULL | | Tài khoản của thẻ |
| ResultCode | varchar(40) | NN | | Tên mã lỗi (`ErrorCode`), ví dụ `QR_CODE_INVALID`, `QR_CODE_EXPIRED`, `INSUFFICIENT_BALANCE`, `TAP_OUT_WITHOUT_IN` |
| DenyReason | varchar(200) | NULL | | Thông điệp của lỗi |
| CreatedAt | timestamptz | NN | | |

Ràng buộc: `CK TapType in ('IN','OUT')`. Không khóa ngoại để việc ghi không bao giờ thất bại. Index: `(BusinessDate, RouteId)`, `(AttemptedAt DESC)`. Được ghi bằng một giao dịch riêng (`REQUIRES_NEW`) từ `TapService.processTap` khi nó ném `AppException`; một lỗi khi ghi không che lỗi gốc.

### 4.3 `tblRide` — chuyến đi đã ghép (AC-MIN, partition)

> **Mục đích:** Bảng này đại diện cho một "chuyến đi" hoàn chỉnh của hành khách — được ghép từ một lượt quẹt vào và (nếu có) lượt quẹt ra tương ứng trong `tblTapEvent` — kèm theo kết quả tính cước cuối cùng (quãng đường, số tiền, hình thức chi trả: ví điện tử, vé lượt, vé thời gian, hay diện miễn phí). Đây chính là "sản phẩm" trung tâm của cả domain: nó trả lời câu hỏi nghiệp vụ "hành khách này đã đi tuyến nào, hết bao nhiêu tiền, ai trả" và là nguồn dữ liệu đầu vào cho bước ghi sổ cái/trừ tiền và cho toàn bộ bài toán bù trừ doanh thu giữa các nhà vận hành (domain 08). Ride được tạo và cập nhật tự động bởi tiến trình ghép chuyến (job chạy theo thời gian thực hoặc định kỳ) ngay sau khi có tap-in/tap-out mới; nhân viên vận hành, hệ thống báo cáo, và module bù trừ sẽ đọc dữ liệu này để đối soát và tính toán.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RideId | bigint | NN | PK | |
| BusinessDate | date | NN | PK | = BusinessDate của tap-in |
| TapInId / TapInBusinessDate | bigint / date | NULL | UX | 1 tap-in → tối đa 1 ride |
| TapOutId / TapOutBusinessDate | bigint / date | NULL | UX | 1 tap-out → tối đa 1 ride |
| FareMediumId | uuid | NN | IX | |
| TransitAccountId | uuid | NULL | IX | Snapshot |
| PassengerId | uuid | NULL | | Snapshot |
| PassengerTicketId | uuid | NULL | IX | Vé chi trả chuyến này |
| CoverageType | varchar(15) | NN | | `STORED_VALUE`, `TIME_PASS`, `SINGLE_TICKET`, `FREE_ENTITLEMENT`, `UNPAID` |
| RouteId | int | NN | IX | |
| RouteVariantId | int | NULL | | |
| OrganizationId | int | NN | | Snapshot nhà vận hành (`tblRouteOperator` tại ngày đi) |
| ModeId | smallint | NN | | |
| OriginStopId / DestinationStopId | int | NULL | | |
| BoardedAt / AlightedAt | timestamptz | NN / NULL | | |
| DistanceM | int | NULL | | |
| DistanceSource | varchar(20) | NULL | | `TAP_PAIR`, `TERMINAL_DEFAULT`, `GPS_ESTIMATE`, `MATRIX`, `MANUAL` |
| ExitInferred | bool | NN | | `true` = quên quẹt ra / hết giờ → tính đến cuối tuyến |
| FareRuleId | int | NULL | | Snapshot |
| BaseFareVnd / PerKmVnd | int | NULL | | Snapshot tham số |
| PaymentClass | varchar(10) | NULL | | `ELECTRONIC`, `CASH` |
| HeldAmountVnd | bigint | NULL | | Bus điện tử: cước tạm giữ lúc lên (= đến cuối tuyến) |
| ReleasedAmountVnd | bigint | NULL | | Phần hoàn lúc xuống = Held − cước thực; 0 nếu quên xuống |
| FareAmountVnd | bigint | NULL | | Cước cuối (0 nếu TIME_PASS/FREE/miễn Vành đai 1) |
| FareWeightMilli | bigint | NULL | | `a·Base·1000 + DistanceM·PerKm` — tử số DTi (domain 08) |
| Status | varchar(20) | NN | | `OPEN`, `COMPLETED`, `EXIT_INFERRED`, `CANCELLED`, `DISPUTED`, `FARE_FAILED` |
| FareStatus | varchar(15) | NN | | `PENDING`, `CHARGED`, `COVERED_BY_PASS`, `COVERED_BY_FREE`, `WAIVED`, `FAILED` |
| LedgerEntryId / LedgerBusinessDate | bigint / date | NULL | | |
| MatchedAt / ChargedAt | timestamptz | NULL | | |
| MatchingVersion | smallint | NN | | Phiên bản thuật toán ghép (để tái xử lý có kiểm soát) |

Ràng buộc chính:

- `CK`: `Status IN ('OPEN')` ⇒ `TapOutId IS NULL AND ExitInferred = false`.
- `CK`: `ExitInferred = true` ⇒ `DestinationStopId` = điểm cuối variant, `DistanceSource = TERMINAL_DEFAULT`.
- `CK`: `FareAmountVnd IS NULL OR FareAmountVnd >= 0`.
- Index bù trừ: `(BusinessDate, RouteId, OrganizationId)`, `(PassengerTicketId, BusinessDate)` WHERE ticket NOT NULL.

### 4.4 Thuật toán ghép & tính cước (logic ứng dụng, không phải bảng)

**A. Ghép tap → ride**

1. `TapType = IN` + `ResultCode = ALLOW` → tạo `tblRide` `OPEN`, gắn `TapInId`.
2. `TapType = OUT` → tìm ride `OPEN` cùng `FareMediumId` (hoặc cùng `TransitAccountId`) trong cửa sổ tối đa `MAX_RIDE_HOURS` (tham số), cùng `ModeId`/tuyến hợp lệ → gắn `TapOutId`, `COMPLETED`.
3. Job định kỳ: ride `OPEN` quá hạn → `EXIT_INFERRED`, gán đích = terminal của `RouteVariant`, tính cước theo `BOARD_TO_TERMINAL` (khớp QĐ + tài liệu BRT).

**B. Chọn quyền chi trả (thứ tự) — khớp thiết bị trên xe buýt TRAMOC**

1. Chính sách miễn cước theo vùng còn hiệu lực (xe buýt, điểm lên thuộc Vành đai 1, 01/07/2026–30/06/2027) → `CoverageType = FREE_ENTITLEMENT`, `FareStatus = WAIVED`, `FareAmountVnd = 0`, vẫn ghi `FareWeightMilli` (doanh thu trợ giá). **Không** thêm giá trị `ZONE_WAIVER` vào enum `CoverageType` (UNI-58 Q5 b).
2. `FREE` entitlement APPROVED còn hiệu lực → `CoverageType = FREE_ENTITLEMENT`, `FareStatus = COVERED_BY_FREE`, cước 0. Thông báo thiết bị: thẻ hợp lệ. Vẫn bắt tap-out để thống kê khi có quẹt xuống; **demo** không suy luận quên xuống cho nhánh này (UNI-58 Q4: giống vé tháng — chuyến có thể để `OPEN`, không vào DTi).
3. Vé thời gian ACTIVE, đúng phạm vi tuyến → `TIME_PASS`. Tap-in chỉ xác thực hạn dùng. Từ chối với mã: chưa gia hạn, không đúng tuyến, đã khóa, đã vô hiệu. Tap-out **không trừ tiền**, chỉ ghi lịch sử để phân bổ DTi.
4. Vé lượt metro đúng cặp ga → `SINGLE_TICKET`, đã thu lúc mua.
5. Ví điện tử, xe buýt:
   - Tap-in: `fare_hold` = cước điểm lên → cuối tuyến. Số dư < hold → `DENY_INSUFFICIENT`. Đủ → `DR FARE_HOLD`, `HeldAmountVnd = fare_hold`, ride `OPEN`.
   - Tap-out: `fare_actual` = cước điểm lên → điểm xuống. `ReleasedAmountVnd = Held − actual`. Ghi `CR FARE_RELEASE` nếu release > 0. `FareAmountVnd = actual`.
   - Quên tap-out: `FareAmountVnd = HeldAmountVnd`, `ReleasedAmountVnd = 0`, `EXIT_INFERRED` (đúng câu “bằng đúng số tiền đã tạm giữ”).
5b. Ví điện tử, Metro (`STORED_VALUE` không mua vé trước):
   - Tap-in: kiểm tra ví `ACTIVE` và số dư ≥ cước mở cửa Metro (`8.000 VND`); không đủ → từ chối `INSUFFICIENT_BALANCE`. Đủ → mở cổng, tạo ride `OPEN` với `HeldAmountVnd = NULL`, `FareStatus = PENDING`, **không** ghi `FARE_HOLD`.
   - Tap-out: bắt buộc quẹt đúng phương tiện thẻ đã quẹt vào trên cùng tuyến Metro; tính `fare_actual` = cước ga vào → ga ra (`8.000 + 850/km`), ghi một dòng `DR FARE_CHARGE` bằng `fare_actual`, cập nhật `FareAmountVnd = fare_actual`, `FareStatus = CHARGED`, `Status = COMPLETED`, mở cổng ra và trả biên lai.
   - Đang có ride Metro `OPEN` mà quẹt vào lại: từ chối `TAP_ALREADY_IN` (cổng vật lý Metro không áp dụng tự đóng quên xuống như xe buýt).
6. Tiền mặt trên xe: nhân viên bấm “Vé lượt”, in vé, thu tiền = cước đến cuối tuyến. Không có hold/release, không bắt tap-out. `PaymentClass = CASH`.

**C. Công thức vé lượt (số nguyên)**

```
fare_milli = BaseFareVnd * 1000 + DistanceM * PerKmVnd
FareAmountVnd = round_by(RoundingMode, fare_milli / 1000, RoundingUnitVnd)
FareWeightMilli = fare_milli   -- dùng lại cho DTi
```

Metro bán trước theo cặp ga: vẫn tính bằng engine + cự ly; `tblMetroFareMatrix` chỉ để hiển thị/bán. Cổng xác thực `PresentedTicket.Origin/Dest` khớp stop thiết bị.

### 4.5 `tblRideAdjustment` — điều chỉnh sau khóa dữ liệu (AC-FULL)

> **Mục đích:** Bảng này lưu các "chứng từ điều chỉnh" cho một chuyến đi đã tính cước xong, áp dụng khi dữ liệu của ngày đó đã bị khóa (không được sửa trực tiếp nữa) nhưng vẫn phát sinh thay đổi hợp lệ — ví dụ thiết bị offline gửi muộn sự kiện quẹt ra, hành khách khiếu nại và được chấp nhận hoàn/truy thu tiền, hoặc phát hiện tính sai quãng đường. Thay vì sửa đè lên số liệu gốc (gây sai lệch lịch sử đã dùng để bù trừ), hệ thống tạo thêm một bản ghi điều chỉnh ghi rõ số tiền cũ/mới và phần chênh lệch, để kỳ bù trừ tiếp theo cộng dồn phần chênh lệch này. Bộ phận nghiệp vụ/CSKH (xử lý khiếu nại) hoặc job xử lý dữ liệu muộn tạo ra bản ghi này; module bù trừ doanh thu và báo cáo tài chính là bên tiêu thụ chính.

Khi `tblBusinessDateLock` đã khóa ngày D mà sự kiện offline đến muộn hoặc khiếu nại được chấp nhận:

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| RideAdjustmentId | uuid | NN | PK | |
| RideId / RideBusinessDate | bigint / date | NN | IX | |
| AdjustmentType | varchar(20) | NN | | `LATE_TAP_OUT`, `FARE_CORRECT`, `REVERSAL`, `DISPUTE_ACCEPT`, `DISTANCE_CORRECT` |
| ReasonCode | varchar(30) | NN | | |
| ReasonDetail | varchar(300) | NULL | | |
| OldFareAmountVnd / NewFareAmountVnd | bigint | NN | | |
| DeltaFareVnd | bigint | NN | | `New − Old` (có thể âm) |
| OldDistanceM / NewDistanceM | int | NULL | | |
| LedgerEntryId / LedgerBusinessDate | bigint / date | NULL | | Bút toán điều chỉnh ví (nếu có) |
| SettlementRunId | uuid | NULL | FK→tblSettlementRun | Kỳ điều chỉnh sẽ nhận delta |
| DisputeId | uuid | NULL | FK→tblDispute | |
| Status | varchar(12) | NN | | `PENDING`, `APPLIED`, `REJECTED` |
| ApprovedBy | uuid | NULL | FK→tblUserAccount | |

**Không UPDATE** `tblRide.FareAmountVnd` sau khi đã `CHARGED` và ngày đã khóa — chỉ tạo adjustment. Báo cáo/bù trừ cộng delta theo kỳ.

### 4.6 `tblBlacklistEntry` — danh sách chặn đẩy xuống thiết bị (AC-FULL)

> **Mục đích:** Bảng này lưu danh sách các thẻ vé, vé điện tử hoặc tài khoản giao thông cần bị **chặn không cho sử dụng** tại cổng soát vé — ví dụ thẻ báo mất, vé bị nghi gian lận, tài khoản chưa thanh toán hoặc đã đóng. Mục đích nghiệp vụ là ngăn hành khách dùng phương tiện thanh toán không hợp lệ để đi tàu/xe, kể cả khi thiết bị đang hoạt động offline (không gọi được server trung tâm) — vì vậy mỗi thiết bị AFC định kỳ tải danh sách này về bộ nhớ cục bộ. Nhân viên vận hành/CSKH hoặc hệ thống phát hiện gian lận tạo ra bản ghi khi ghi nhận sự cố; bản thân thiết bị AFC là bên tiêu thụ, dùng `Version` tăng dần để chỉ đồng bộ phần thay đổi (delta) thay vì tải lại toàn bộ danh sách mỗi lần.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| BlacklistEntryId | bigint | NN | PK | |
| SubjectType | varchar(15) | NN | | `FARE_MEDIUM`, `PASSENGER_TICKET`, `TRANSIT_ACCOUNT` |
| FareMediumId | uuid | NULL | | |
| PassengerTicketId | uuid | NULL | | |
| TransitAccountId | uuid | NULL | | |
| ReasonCode | varchar(30) | NN | | `LOST`, `FRAUD`, `UNPAID`, `ACCOUNT_CLOSED`… |
| Version | bigint | NN | UX | Số version toàn cục tăng dần để thiết bị sync delta |
| EffectiveFrom / EffectiveTo | timestamptz | NN / NULL | | |
| Status | varchar(10) | NN | | `ACTIVE`, `RELEASED` |

`CK (num_nonnulls(FareMediumId, PassengerTicketId, TransitAccountId) = 1)`. Thiết bị kéo `WHERE Version > :lastSyncVersion`.

### 4.7 `tblBusinessDateLock` — chốt ngày vận hành (AC-FULL)

> **Mục đích:** Bảng này theo dõi trạng thái "khóa sổ" của từng ngày vận hành (`OPEN` → `SOFT_LOCK` → `HARD_LOCK`), tương tự việc kế toán chốt sổ cuối kỳ. Nó phục vụ bài toán: sau một khoảng thời gian (grace period), dữ liệu của ngày đó được xem là ổn định để chạy bù trừ doanh thu và không nên bị thay đổi tùy tiện nữa — nếu còn `OPEN` thì dữ liệu đến muộn được cập nhật thẳng vào chuyến đi; khi đã `SOFT_LOCK`/`HARD_LOCK` thì mọi thay đổi phải đi qua `tblRideAdjustment` để giữ nguyên vẹn số liệu gốc đã dùng cho báo cáo/bù trừ. Hệ thống (job tự động theo lịch) hoặc người quản trị bù trừ đặt trạng thái khóa; các module ghép chuyến, tính cước và bù trừ đều kiểm tra bảng này trước khi quyết định ghi đè trực tiếp hay tạo điều chỉnh.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| BusinessDate | date | NN | PK | |
| LockStatus | varchar(12) | NN | | `OPEN`, `SOFT_LOCK`, `HARD_LOCK` |
| SoftLockedAt | timestamptz | NULL | | Sau `LATE_DATA_GRACE_DAYS` **[Q9]** |
| HardLockedAt | timestamptz | NULL | | Sau khi kỳ bù trừ ngày được duyệt |
| SoftLockedBy / HardLockedBy | uuid | NULL | | |

- `OPEN`: sự kiện muộn cập nhật ride trực tiếp.
- `SOFT_LOCK`: sự kiện muộn → `tblRideAdjustment`.
- `HARD_LOCK`: không đổi số liệu gốc; mọi thay đổi qua adjustment gắn kỳ điều chỉnh.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblAfcDevice | tblAfcRawEvent | 1 – n | DeviceId | RESTRICT | |
| tblAfcRawEvent | tblTapEvent | **1 – 0..1** | RawEventId | — | Logic |
| tblAfcDevice | tblTapEvent | 1 – n | DeviceId | — | Logic/ref |
| tblFareMedium | tblTapEvent | 1 – n | FareMediumId | — | |
| tblTapEvent | tblRide | **1 – 0..1** (vai trò IN) | TapInId | — | Logic; UX đảm bảo |
| tblTapEvent | tblRide | **1 – 0..1** (vai trò OUT) | TapOutId | — | Logic |
| tblTransitAccount | tblRide | 1 – n | TransitAccountId | — | |
| tblPassengerTicket | tblRide | 1 – n | PassengerTicketId | — | |
| tblRoute / tblOrganization / tblFareRule | tblRide | 1 – n | snapshot | — | |
| tblRide | tblRideAdjustment | **1 – n** | RideId+Date | RESTRICT | Sau khóa |
| tblFareMedium / Ticket / Account | tblBlacklistEntry | 1 – n | exclusive arc | RESTRICT | |

**Không còn quan hệ n–n thuần** trong domain này. Ghép tap–ride là 1–0..1 theo từng vai trò, không cần bảng nối.

## 6. Quy tắc nghiệp vụ & tối ưu vận hành

1. **Partition + BRIN:** mọi truy vấn nóng phải có `BusinessDate` (hoặc range hẹp). API lịch sử HK dùng `(TransitAccountId, TappedAt DESC)` trên partition gần đây; dữ liệu > 13 tháng chuyển tablespace lạnh / archive.
2. **Hot path quẹt < vài chục ms:** cache `tblFareMedium` theo `TokenHash`, blacklist version, `tblRouteVariantStop` trong RAM; chỉ ghi `tblAfcRawEvent`/`tblTapEvent` đồng bộ, ghép ride + tính cước có thể gần-đồng bộ (cùng TX nếu online).
3. **Idempotency:** UNIQUE `(DeviceId, DeviceSeq, BusinessDate)` + `tblIdempotencyKey` cho lệnh tính cước `FARE:<RideId>`.
4. **Snapshot bắt buộc** trên ride: `OrganizationId`, `FareRuleId`, `BaseFareVnd`, `PerKmVnd`, `PassengerTicketId`, `FareWeightMilli` — bù trừ **không JOIN lại** danh mục lịch sử.
5. **Metro vs Bus không phải hai engine:** khác nhau ở `ModeId` → `FareRule`, cách biết `DestinationStopId` (cổng cố định vs GPS/quẹt ra), và kênh bán vé lượt trước. Cột `CoverageType` thống nhất.
6. **RBAC:** thiết bị không dùng user password (domain 02 credential). Nhân viên soát vé: `RIDE:READ` phạm vi org. Hành khách: `RIDE:READ_OWN`. Sửa cước tay: `RIDE:ADJUST` (sensitive).
7. Unit test bắt buộc lấy số từ QĐ: 8.595; 18.625; bus tiền mặt 1 km = 4.000.
8. **Thiếu tap-out (UNI-58 Q4):** buýt ví — `EXIT_INFERRED`, `DistanceM` = cự ly đã hold (lên→terminal), không `FARE_RELEASE`. Vé tháng / miễn phí / RING1 trong **demo** — không suy luận quên xuống (giữ `OPEN`, không đưa vào DTi).
9. **`RideId` ổn định (UNI-58 Q14):** một lần lên thành công → một `RideId`+`BusinessDate`; Đo sinh lúc tạo `OPEN`; gửi lại cùng (device, seq, ngày) không đổi mã.

## 7. Nhật ký thay đổi thiết kế

| Ngày | Task | Thay đổi | Lý do |
|---|---|---|---|
| 2026-11-13 | UAT hotfix (admin chốt) | Bổ sung §4.4 B.5b cho Metro PAYG bằng ví (`STORED_VALUE`): tap-in kiểm tra sàn 8.000 VND, mở cổng và tạo ride `OPEN` không `FARE_HOLD`; tap-out ghi một dòng `DR FARE_CHARGE` đúng ga vào → ga ra; quẹt vào lặp khi ride Metro còn `OPEN` trả `TAP_ALREADY_IN` | Sửa đúng nghiệp vụ cổng soát vé Metro khi khách dùng thẻ ảo không mua vé kỳ hạn trước; tách bạch với cơ chế hold/release của xe buýt |
| 2026-11-13 | UNI-89 (R5 b) | Thêm bảng `tblTapAttempt` (§4.2b, migration V42) vào P0: ghi lượt quẹt bị từ chối; không đổi `tblTapEvent` và logic giữ tiền, hoàn tiền, tính cước | Người dùng chọn phương án b của câu R5: dashboard thống kê quẹt cần đếm và giải thích quẹt bị từ chối, mà các lượt này không có dòng trong `tblTapEvent` (giao dịch bị hoàn). Chọn bảng riêng để không ảnh hưởng luồng tap hiện tại |
| 2026-11-03 | UNI-100 REVIEW-2 R3 | Job `OPEN` → `EXIT_INFERRED` (buýt ví quên xuống) **thiết kế, chưa code** trong deadline demo; giữ hold, không release — vẫn đúng §6 điểm 8 khi job sau này chạy | Answer human đóng REVIEW-2: demo UNI-100 không bắt buộc job; enum/status giữ chỗ |
| 2026-11-03 | UNI-100 follow-up | Unique partial index `UX_tblRide_OneOpenPerMedium` trên `FareMediumId` where `Status = 'OPEN'`; tap-in khóa `tblFareMedium FOR UPDATE` trước khi check OPEN | Chống race double `FARE_HOLD` khi hai đầu đọc quẹt cùng thẻ |
| 2026-10-30 | UNI-58 | B.1: bỏ chữ `ZONE_WAIVER`; miễn RING1 dùng `CoverageType = FREE_ENTITLEMENT` + `FareStatus = WAIVED` | Enum cột không có `ZONE_WAIVER`; Answer Q5 b |
| 2026-10-30 | UNI-58 | Q8 README / srs-07: chốt cự ly thiếu tap-out theo ba nhánh | Answer Q4 |
| 2026-10-30 | UNI-58 | Xác nhận snapshot `FareRuleId`, `RouteVariantId`, `OrganizationId` (qua `tblRouteOperator` P0) | Answer Q1, Q8, Q9 |
