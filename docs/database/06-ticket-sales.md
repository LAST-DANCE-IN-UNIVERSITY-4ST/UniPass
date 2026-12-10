# 06 – Bán vé, Đơn hàng & Thanh toán

## 1. Phạm vi

Luồng **mua → thanh toán → phát hành vé** trên mọi kênh: app, quầy, TVM. Domain này trả lời:

- Ai bán (ca nhân viên / TVM / tự phục vụ)?
- Mua sản phẩm nào, giá chốt bao nhiêu, áp dụng hạng ưu tiên nào?
- Tiền đã thu bằng kênh nào (ví, cổng thanh toán, tiền mặt)?
- Vé đã phát hành gắn tài khoản nào, hiệu lực từ–đến, có phải vé bổ sung không?

Vé phát hành (`tblPassengerTicket`) là đầu vào của:

- Domain 07: xác thực khi quẹt (vé thời gian / vé lượt QR).
- Domain 08: phân bổ doanh thu vé thời gian / vé miễn phí.

### 1.1 Lưu ý thực tế — hệ thống vé điện tử Hà Nội (TRAMOC)

Ghi nhận **07/12/2026** từ hướng dẫn vận hành Thẻ vé giao thông Hà Nội (app/website, tổng hợp nội bộ). Mục này **đối chiếu** thị trường và trải nghiệm khách, không thay thế quyết định thiết kế UniPass đã chốt ở §7.

| Chủ đề | Thông lệ TRAMOC trực tuyến (lưu ý cho khách) | UniPass (demo / thiết kế đã ghi) |
|---|---|---|
| Vé định kỳ (ngày, tuần, tháng) mua hoặc gia hạn trực tuyến | **Không** hỗ trợ hoàn trả, rút tiền hay chuyển đổi sang loại vé khác dưới mọi hình thức; cần ghi rõ trước khi mua/gia hạn | UNI-75: hủy vé thời hạn trạng thái `ISSUED` (chưa quẹt kích hoạt) hoàn `PricePaidVnd` về ví — **khác** TRAMOC nếu vé đã kích hoạt hoặc đã qua cửa sổ hủy; UI cần phân biệt “hủy trước khi dùng” với “đã dùng / không hoàn” |
| Đã mua vé rồi mới được duyệt miễn giảm | Hệ thống trực tuyến **thường không** tự hoàn chênh lệch; trường hợp cụ thể liên hệ **Trung tâm Quản lý và Điều hành Giao thông TP Hà Nội** — Số **1 Kim Mã**, phường Giảng Võ; SĐT **0798.39.1998** | UniPass (08/12/2026, V56): **không** hoàn chênh khi duyệt muộn. Từ 10/12/2026 (UNI-97 §4.16 Q110, Q113) **không còn chặn** vé tháng khi có hồ sơ miễn giảm `PENDING`: khách mua mọi vé giá phổ thông, vé đã mua dùng đến hết hạn, không hoàn, không đổi giá lùi (thay quyết định 409 `ENTITLEMENT_REVIEW_PENDING` của UNI-90 E2, E6) |
| Tiền nạp vé lượt (ví, quẹt lên–xuống) | Tính theo cự ly thực tế; hoàn phần tạm giữ **thừa** cho từng chuyến | `FARE_HOLD` / `FARE_RELEASE` buýt điện tử; metro PAYG ví: `FARE_CHARGE` tại ga ra (`docs/database/05-account-wallet.md` §6) |
| Duyệt đối tượng ưu tiên / miễn phí | Khoảng **2–5 ngày làm việc** sau xác thực CCCD gắn chip trên app Thẻ vé giao thông HN hoặc website; khuyến nghị **đăng ký và chờ duyệt trước** khi mua vé ưu tiên hoặc vé liên thông | Thông báo đăng trên trang Sở **28/08/2026** (xem `van-ban-can-cu.md` #6) nêu duyệt hồ sơ ưu tiên/miễn phí trong **3 ngày làm việc** (§4.6 bên dưới). UI UniPass nên hiển thị khoảng **2–5 ngày** khi chưa có văn bản chốt một con số |

Khi hỗ trợ khách, cần hỏi thêm **loại vé đã mua** (vé tháng liên thông, vé lượt, gói khác) và **loại thẻ** (thẻ vật lý gắn chip hay thẻ ảo trên app) để chọn hướng xử lý đúng kênh (tự phục vụ, quầy Kim Mã, hotline).

### Sai lệch so với bản Notion cũ cần sửa

| Bản cũ | Vấn đề | Thiết kế mới |
|---|---|---|
| `passenger_tickets` gộp luôn thanh toán + giá | Không tái hiện được đơn hàng nhiều vé, hoàn tiền từng dòng, đối soát cổng thanh toán | Tách `tblTicketOrder` → `tblTicketOrderLine` → `tblPassengerTicket` + `tblPayment` |
| `base_price` một giá trên product | Không ghi nhận giá *đã thu* khi mua (ưu tiên / không, hiệu lực giá lúc mua) | Snapshot `UnitPriceVnd`, `RiderClassApplied`, `TicketPriceId` trên dòng đơn |
| Không có ca bán / tiền mặt thu hộ | Không đối soát quầy; bù trừ không biết đơn vị nào đã giữ tiền mặt | `tblSalesShift` + `tblPayment.CollectedByOrganizationId` |

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblStaff ||--o{ tblSalesShift : "works"
  tblOrganization ||--o{ tblSalesShift : "hosts"
  tblAfcDevice ||--o{ tblSalesShift : "TVM/POS"
  tblSalesShift ||--o{ tblTicketOrder : "1-n"
  tblTransitAccount ||--o{ tblTicketOrder : "buyer"
  tblPassenger ||--o{ tblTicketOrder : "holder optional"
  tblTicketOrder ||--o{ tblTicketOrderLine : "1-n"
  tblTicketProduct ||--o{ tblTicketOrderLine : "n-n decomposed"
  tblTicketOrderLine ||--o{ tblPassengerTicket : "1-n issued"
  tblTicketOrder ||--o{ tblPayment : "1-n"
  tblPassengerTicket ||--o| tblPassengerTicket : "supplement of"
  tblRoute ||--o{ tblPassengerTicket : "scope route"
  tblStop ||--o{ tblPassengerTicket : "origin/dest"

  tblTicketOrder {
    uuid TicketOrderId PK
    varchar OrderNo UK
    varchar Channel
    varchar Status
    bigint TotalAmountVnd
  }
  tblTicketOrderLine {
    bigint TicketOrderLineId PK
    uuid TicketOrderId FK
    int TicketProductId FK
    varchar RiderClassApplied
    bigint UnitPriceVnd
  }
  tblPassengerTicket {
    uuid PassengerTicketId PK
    uuid TransitAccountId FK
    int TicketProductId FK
    varchar Status
    timestamptz ValidFrom
    timestamptz ValidTo
  }
  tblPayment {
    uuid PaymentId PK
    uuid TicketOrderId FK
    varchar Method
    bigint AmountVnd
    varchar Status
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblSalesShift` | E – UUIDv7 | Chứng từ ca làm việc; tham chiếu từ đơn hàng và thu tiền mặt |
| `tblTicketOrder` | E – UUIDv7 + `OrderNo` (H) | UUID cho API/idempotency; `OrderNo` dạng `TO-YYYYMM-######` để đối soát quầy/kế toán |
| `tblTicketOrderLine` | bigint identity | Chi tiết đơn, không lộ API công khai; số dòng/đơn nhỏ |
| `tblPassengerTicket` | E – UUIDv7 + `TicketNo` (H) | ID nằm trong QR/token vé; phải khó đoán. `TicketNo` chỉ để hỗ trợ quầy tra cứu |
| `tblPayment` | E – UUIDv7 | Khớp với cổng thanh toán / sổ cái; idempotency theo `ProviderTxnId` hoặc khóa `PAYMENT:<order>:<attempt>` |

**Quy tắc phát hành:** `PassengerTicketId` sinh ở app **trước** khi ghi DB (cùng transaction với cập nhật trạng thái đơn `PAID` → `ISSUED`) để QR in được ngay, không chờ round-trip thứ hai.

## 4. Chi tiết bảng

### 4.1 `tblSalesShift` — ca bán vé / thu tiền (AC-FULL)

> **Mục đích:** Bảng này ghi lại một "ca làm việc" bán vé — có thể là ca trực của nhân viên tại quầy bán vé, hoặc một phiên hoạt động của máy bán vé tự động (TVM). Nó phục vụ việc đối soát tiền mặt cuối ca: hệ thống tự tính số tiền *lẽ ra phải thu được* (`ExpectedCashVnd`) dựa trên các giao dịch đã ghi nhận trong ca, rồi so sánh với số tiền *thực tế đếm được* khi đóng ca (`ClosingCashVnd`) để ra phần chênh lệch (`CashVarianceVnd`). Dữ liệu được tạo ra khi nhân viên/TVM mở ca và cập nhật khi đóng ca, phục vụ cho bộ phận vận hành và kế toán khi kiểm kê quỹ, cũng như làm căn cứ đầu vào cho việc bù trừ doanh thu giữa các đơn vị (domain 08).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| SalesShiftId | uuid | NN | PK | |
| OrganizationId | int | NN | FK→tblOrganization, IX | Đơn vị vận hành quầy/ga |
| StaffId | uuid | NULL | FK→tblStaff | NULL với TVM tự phục vụ |
| DeviceId | int | NULL | FK→tblAfcDevice | TVM / handheld POS |
| StopId | int | NULL | FK→tblStop | Vị trí quầy |
| OpenedAt / ClosedAt | timestamptz | NN / NULL | | |
| OpeningCashVnd / ClosingCashVnd | bigint | NULL | | Đối quỹ tiền mặt cuối ca |
| ExpectedCashVnd | bigint | NULL | | Tính từ Σ `tblPayment` tiền mặt trong ca |
| CashVarianceVnd | bigint | NULL | | `Closing − Expected` |
| Status | varchar(12) | NN | | `OPEN`, `CLOSED`, `RECONCILED` |
| ClosedBy | uuid | NULL | FK→tblUserAccount | |

`CK (ClosedAt IS NULL OR ClosedAt >= OpenedAt)`. Một nhân viên chỉ có **một** ca `OPEN` tại một thời điểm: `UX (StaffId) WHERE Status='OPEN' AND StaffId IS NOT NULL`.

### 4.2 `tblTicketOrder` — đơn hàng (AC-FULL)

> **Mục đích:** Bảng này đại diện cho một "đơn hàng" mua vé — tương tự như giỏ hàng/hóa đơn trong thương mại điện tử, nhưng dành cho vé giao thông công cộng. Một đơn hàng có thể chứa nhiều vé khác nhau (ví dụ mua cùng lúc vé tháng cho bản thân và vé lượt cho người đi cùng) và trải qua nhiều trạng thái: vừa tạo (`DRAFT`), chờ thanh toán, đã thanh toán, đang phát hành vé, đã phát hành xong, hoặc bị hủy/hoàn tiền. Đơn hàng được tạo ra khi hành khách bắt đầu mua vé qua app, khi nhân viên bán tại quầy, hoặc khi hành khách thao tác trên máy TVM; dữ liệu này là trung tâm để theo dõi toàn bộ vòng đời một lượt mua vé, phục vụ cả bộ phận chăm sóc khách hàng (tra cứu đơn), kế toán (đối soát doanh thu) và vận hành (theo dõi kênh bán nào đang hoạt động).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TicketOrderId | uuid | NN | PK | |
| OrderNo | varchar(30) | NN | UX | Số chứng từ con người đọc được |
| Channel | varchar(15) | NN | | `APP`, `COUNTER`, `TVM`, `WEB` |
| BuyerTransitAccountId | uuid | NULL | FK→tblTransitAccount, IX | Tài khoản trả tiền (NULL = tiền mặt ẩn danh) |
| HolderPassengerId | uuid | NULL | FK→tblPassenger | Người sẽ dùng vé (có thể ≠ buyer khi mua hộ) |
| SalesShiftId | uuid | NULL | FK→tblSalesShift | Bắt buộc với `COUNTER`/`TVM` |
| SoldByStaffId | uuid | NULL | FK→tblStaff | |
| Status | varchar(15) | NN | | `DRAFT`, `AWAITING_PAYMENT`, `PAID`, `ISSUING`, `ISSUED`, `CANCELLED`, `REFUNDED`, `PARTIAL_REFUND` |
| CurrencyCode | char(3) | NN | | `VND` |
| SubtotalVnd | bigint | NN | | |
| DiscountVnd | bigint | NN | | Mặc định 0 (chưa có CTKM; để mở rộng) |
| TotalAmountVnd | bigint | NN | | `Subtotal − Discount` |
| PaidAmountVnd | bigint | NN | | Σ payment SUCCEEDED |
| PlacedAt | timestamptz | NN | | |
| PaidAt / IssuedAt / CancelledAt | timestamptz | NULL | | |
| IdempotencyKey | varchar(80) | NN | UX | Client gửi; chống double-submit |
| Note | varchar(300) | NULL | | |

Ràng buộc: `CK (TotalAmountVnd = SubtotalVnd - DiscountVnd)`; `CK (PaidAmountVnd <= TotalAmountVnd)`.

**Máy trạng thái (tóm tắt):**

```
DRAFT → AWAITING_PAYMENT → PAID → ISSUING → ISSUED
                ↓              ↓
            CANCELLED      REFUNDED / PARTIAL_REFUND
```

Chỉ `DRAFT`/`AWAITING_PAYMENT` được hủy không hoàn tiền. Sau `PAID` phải qua luồng hoàn (`tblPayment` loại `REFUND` + đảo sổ cái).

### 4.3 `tblTicketOrderLine` — phân rã n–n Order ↔ TicketProduct (AC-FULL)

> **Mục đích:** Nếu `tblTicketOrder` là "cái hóa đơn" thì bảng này là từng "dòng" chi tiết bên trong hóa đơn đó — mỗi dòng mô tả một loại vé được mua, số lượng, giá đã chốt tại thời điểm mua, và (nếu áp dụng) ga đi/ga đến hay hạng ưu tiên. Mục đích chính là lưu lại giá **tại thời điểm hành khách mua**, để sau này nếu bảng giá thay đổi, các đơn hàng cũ vẫn giữ nguyên số tiền đã thu đúng như lúc bán — phục vụ việc tra soát, khiếu nại và báo cáo doanh thu chính xác theo từng thời kỳ giá. Dữ liệu này do hệ thống bán vé (app/quầy/TVM) sinh ra ngay khi hành khách xác nhận chọn mua từng loại vé trong đơn.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TicketOrderLineId | bigint | NN | PK | |
| TicketOrderId | uuid | NN | FK, IX | |
| LineNo | smallint | NN | | Thứ tự dòng trong đơn |
| TicketProductId | int | NN | FK→tblTicketProduct | |
| TicketPriceId | int | NULL | FK→tblTicketPrice | Snapshot nguồn giá (NULL với vé lượt tính động) |
| RiderClassApplied | varchar(10) | NN | | `STANDARD`, `PRIORITY`, `FREE` |
| Quantity | smallint | NN | | ≥ 1 |
| UnitPriceVnd | bigint | NN | | Giá **đã chốt** tại thời điểm đặt |
| LineAmountVnd | bigint | NN | | `Quantity × UnitPriceVnd` |
| ScopeRouteId | int | NULL | FK→tblRoute | Bắt buộc nếu product `RequiresScopeRoute` |
| OriginStopId | int | NULL | FK→tblStop | Vé lượt metro / bổ sung |
| DestinationStopId | int | NULL | FK→tblStop | |
| PassengerEntitlementId | uuid | NULL | FK→tblPassengerEntitlement | Căn cứ áp PRIORITY/FREE |
| SupplementOfTicketId | uuid | NULL | FK→tblPassengerTicket | Vé bổ sung gắn vé gốc |

`UX (TicketOrderId, LineNo)`. `CK (Quantity > 0)`, `CK (LineAmountVnd = Quantity * UnitPriceVnd)`.

> Đây là bảng trung gian n–n có thuộc tính (giá, số lượng, ga, hạng đối tượng). **Không** dùng PK ghép `(OrderId, ProductId)` vì một đơn có thể mua 2 vé cùng sản phẩm với ga đi–đến khác nhau.

### 4.4 `tblPassengerTicket` — vé đã phát hành (AC-FULL)

> **Mục đích:** Đây là bảng lưu các "tấm vé thật" đã được phát hành cho hành khách — mỗi dòng tương ứng với một vé cụ thể (vé tháng, vé lượt QR, vé bổ sung...) mà hành khách sẽ dùng để quẹt qua cổng soát vé (AFC) khi đi xe buýt, BRT hay metro. Vé được sinh ra ngay sau khi đơn hàng được thanh toán thành công (trạng thái đơn chuyển `PAID` → `ISSUED`), và vòng đời của nó (từ `ISSUED` đến `ACTIVE`, `EXPIRED`...) phản ánh đúng việc hành khách đã kích hoạt/sử dụng vé lần đầu hay chưa. Dữ liệu này là đầu vào trực tiếp cho domain 07 (xác thực vé tại cổng khi quẹt) và domain 08 (phân bổ doanh thu vé thời gian giữa các đơn vị vận hành dựa trên số ngày sử dụng thực tế).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PassengerTicketId | uuid | NN | PK | |
| TicketNo | varchar(30) | NN | UX | |
| TicketOrderLineId | bigint | NULL | FK→tblTicketOrderLine, IX | NULL với vé miễn phí phát hành ngoài đơn hàng tiền |
| TicketProductId | int | NN | FK, IX | Snapshot loại |
| TransitAccountId | uuid | NULL | FK→tblTransitAccount, IX | NULL = vé lượt giấy/QR ẩn danh |
| PassengerId | uuid | NULL | FK→tblPassenger | Denormalize để lọc nhanh |
| FareMediumId | uuid | NULL | FK→tblFareMedium | Phương tiện mang vé (QR giấy, tem tháng) |
| RiderClassApplied | varchar(10) | NN | | |
| PricePaidVnd | bigint | NN | | 0 với vé FREE |
| ScopeRouteId | int | NULL | FK→tblRoute | |
| OriginStopId / DestinationStopId | int | NULL | FK→tblStop | Vé lượt metro trả trước theo cặp ga |
| SupplementOfTicketId | uuid | NULL | FK self, UX | 1–0..1: vé bổ sung của đúng 1 vé gốc |
| Status | varchar(15) | NN | | `ISSUED`, `ACTIVE`, `EXHAUSTED`, `EXPIRED`, `CANCELLED`, `REFUNDED` |
| PurchasedAt | timestamptz | NN | | |
| ActivatedAt | timestamptz | NULL | | Lần dùng đầu (`ON_FIRST_USE`) |
| ValidFrom / ValidTo | timestamptz | NULL | | Điền khi kích hoạt (hoặc ngay khi mua với `ON_PURCHASE`) |
| AllocationStatus | varchar(20) | NN | | `NOT_REQUIRED`, `PENDING`, `PROVISIONAL`, `FINALIZED`, `UNALLOCATED` |
| AllocationWindowStart / AllocationWindowEnd | date | NULL | | Khoảng ngày dùng để chạy DTi **[Q2]** |
| LegalDocumentId | int | NULL | FK→tblLegalDocument | Căn cứ giá lúc mua |

Ràng buộc:

- `CK`: product `RequiresIdentifiedHolder` ⇒ `TransitAccountId IS NOT NULL`.
- `CK`: product `RequiresScopeRoute` ⇒ `ScopeRouteId IS NOT NULL`.
- Vé lượt metro: `OriginStopId` và `DestinationStopId` cùng NOT NULL; cổng chỉ cho qua đúng cặp ga (domain 07).
- `UX (SupplementOfTicketId) WHERE SupplementOfTicketId IS NOT NULL` — mỗi vé gốc tối đa một vé bổ sung đang hiệu lực (nếu cho nhiều lần bổ sung thì bỏ UX, dùng 1–n).

**Kích hoạt vé thời gian (QĐ: hiệu lực kể từ lần sử dụng đầu tiên; ngày lễ không cộng thêm):**

1. Quẹt hợp lệ đầu tiên → set `ActivatedAt = now()`, `ValidFrom = ActivatedAt`, `ValidTo = ValidFrom + ValidityDays` (tính theo lịch ngày, **không** cộng ngày lễ — tham số `tblSystemParameter` hoặc bảng lịch nghỉ nếu sau này cần).
2. `Status`: `ISSUED` → `ACTIVE`; hết `ValidTo` → job đổi `EXPIRED` và đẩy phân bổ nếu `AllocationMethod = PRORATA_DTI`.

### 4.5 `tblPayment` — thanh toán / hoàn tiền (AC-FULL)

> **Mục đích:** Bảng này ghi lại từng giao dịch tiền thực tế liên quan đến một đơn hàng — có thể là thu tiền khi mua vé, nạp tiền vào ví, thu thêm cho vé bổ sung, hoặc hoàn tiền khi hành khách hủy/khiếu nại. Một đơn hàng có thể có nhiều bản ghi thanh toán (ví dụ: thử thanh toán thất bại rồi thử lại, hoặc thanh toán một phần rồi hoàn một phần), và mỗi bản ghi nêu rõ thu qua kênh nào (ví điện tử, cổng thanh toán VNPAY/MOMO, tiền mặt tại quầy, hay thẻ ngân hàng). Dữ liệu này được hệ thống thanh toán/cổng thanh toán hoặc nhân viên quầy tạo ra ngay khi có giao dịch tiền phát sinh, và là căn cứ quan trọng để đối soát với cổng thanh toán, đối soát quỹ tiền mặt theo ca (`tblSalesShift`), và tính toán số tiền cần bù trừ giữa các đơn vị vận hành (domain 08).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PaymentId | uuid | NN | PK | |
| TicketOrderId | uuid | NULL | FK, IX | NULL khi nạp ví không gắn đơn vé |
| TransitAccountId | uuid | NULL | FK, IX | Tài khoản được ghi sổ cái |
| Purpose | varchar(20) | NN | | `TICKET_PURCHASE`, `WALLET_TOPUP`, `SUPPLEMENT`, `REFUND` |
| Method | varchar(20) | NN | | `WALLET`, `PAYMENT_GATEWAY`, `CASH`, `BANK_CARD_EMV`, `BANK_TRANSFER` |
| Direction | char(2) | NN | | `IN` (thu của HK), `OUT` (hoàn cho HK) |
| AmountVnd | bigint | NN | | `> 0` |
| Status | varchar(15) | NN | | `PENDING`, `AUTHORIZED`, `SUCCEEDED`, `FAILED`, `CANCELLED`, `REFUNDED` |
| ProviderCode | varchar(30) | NULL | | `VNPAY`, `MOMO`, … |
| ProviderTxnId | varchar(80) | NULL | UX (với ProviderCode) | Mã phía cổng |
| ProviderPayload | jsonb | NULL | | Callback thô (không chứa bí mật thẻ) |
| CollectedByOrganizationId | int | NULL | FK→tblOrganization | Đơn vị **đang giữ tiền mặt** (quầy) — đầu vào bù trừ |
| SalesShiftId | uuid | NULL | FK→tblSalesShift | |
| PaidAt | timestamptz | NULL | | |
| FailureCode / FailureMessage | varchar | NULL | | |
| LedgerEntryId / LedgerBusinessDate | bigint / date | NULL | | Liên kết logic tới sổ cái sau khi ghi |

`CK (AmountVnd > 0)`. Với `Method = CASH` bắt buộc `CollectedByOrganizationId` + `SalesShiftId`.

**Ghi sổ cái (domain 05) khi `SUCCEEDED`:**

| Purpose + Method | Ledger EntryType | Direction |
|---|---|---|
| TICKET_PURCHASE + WALLET | `TICKET_PURCHASE` | DR |
| WALLET_TOPUP + GATEWAY/CASH | `TOPUP` | CR |
| REFUND + WALLET | `REFUND` | CR |
| TICKET_PURCHASE + CASH/GATEWAY | Không trừ ví; doanh thu chờ phân bổ ghi nhận qua đơn `PAID` | — |

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblStaff | tblSalesShift | 1 – n | StaffId | RESTRICT | |
| tblOrganization | tblSalesShift | 1 – n | OrganizationId | RESTRICT | |
| tblSalesShift | tblTicketOrder | 1 – n | SalesShiftId | RESTRICT | |
| tblTransitAccount | tblTicketOrder | 1 – n | BuyerTransitAccountId | RESTRICT | |
| tblTicketOrder | tblTicketOrderLine | **1 – n** | TicketOrderId | CASCADE nếu DRAFT, else RESTRICT | Chi tiết đơn |
| tblTicketOrder ↔ tblTicketProduct | tblTicketOrderLine | **n – n** | Order + Product | — | Phân rã có thuộc tính |
| tblTicketOrderLine | tblPassengerTicket | **1 – n** | TicketOrderLineId | RESTRICT | 1 dòng Quantity=N → N vé |
| tblPassengerTicket | tblPassengerTicket | **1 – 0..1** | SupplementOfTicketId | RESTRICT | Vé bổ sung |
| tblTicketOrder | tblPayment | **1 – n** | TicketOrderId | RESTRICT | Nhiều lần thử / hoàn một phần |
| tblRoute / tblStop | tblPassengerTicket | 1 – n | Scope / Origin / Dest | RESTRICT | |

## 6. Quy tắc nghiệp vụ

1. **Giá chốt lúc đặt, không lúc phát hành.** Tra `tblTicketPrice` theo `(Product, RiderClass, now() <@ ValidDuring)`. Nếu hành khách có `PRIORITY` APPROVED còn hiệu lực và product `AllowsPriorityPrice` → dùng `PRIORITY`; ngược lại `STANDARD`. Snapshot vào line — đổi giá sau không ảnh hưởng đơn đã đặt.
2. **Vé lượt ẩn danh tại quầy/TVM:** không bắt buộc `BuyerTransitAccountId` / `PassengerId`; phát hành `FareMedium` loại `PAPER_QR_TICKET` gắn `PassengerTicket`. Khớp QĐ: vé lượt là vé không định danh.
3. **Mua hộ:** `BuyerTransitAccountId` của người trả tiền, `HolderPassengerId` / `TransitAccountId` trên vé là người dùng. Chỉ cho phép khi buyer đã xác thực và (nếu holder là trẻ) có `tblGuardianLink`.
4. **Vé bổ sung (đi quá chặng metro):** tạo order line `ProductGroup = SUPPLEMENT`, `SupplementOfTicketId` = vé gốc; phát hành QR mới; cổng xác thực theo cặp ga mới (domain 07). Công thức số tiền **[Q7]** — mặc định = chênh lệch cước theo `tblFareRule` giữa chặng mới và chặng cũ.
5. **Idempotency:** mọi API tạo đơn/thanh toán bắt buộc header idempotency → `tblIdempotencyKey` (domain 11) + cột `tblTicketOrder.IdempotencyKey`.
6. **Quyền RBAC liên quan:** `TICKET:PURCHASE` (app), `TICKET:SELL_COUNTER` (quầy), `WALLET:TOPUP`, `TICKET:REFUND` (sensitive — cần MFA + maker≠checker nếu số tiền vượt ngưỡng).
7. **Tiền mặt thu hộ** trên `tblPayment.CollectedByOrganizationId` sẽ bị **trừ** khỏi số phải trả ròng cho tổ chức đó khi lập sao kê bù trừ (domain 08).

### 4.6 `tblPhysicalCardRequest` — đăng ký thẻ vật lý (cổng vedientuonline / quầy Kim Mã) (AC-FULL)

Đúng luồng TRAMOC: người không dùng app vẫn đăng ký thẻ chip bằng CCCD + SĐT + ảnh, chọn đối tượng, địa chỉ nhận, mua vé và thanh toán. Thẻ giao sau 3–5 ngày làm việc (web) hoặc cấp ngay tại quầy 1 Kim Mã. Thông báo Sở Xây dựng ngày 28/08/2026 nói cùng mốc 3–5 ngày làm việc, không tính thứ bảy, chủ nhật và ngày lễ, và duyệt hồ sơ ưu tiên/miễn phí trong 3 ngày làm việc. Chi tiết đăng ký nằm ở [can-cu-qd-3316.md](can-cu-qd-3316.md).

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| PhysicalCardRequestId | uuid | NN | PK | |
| RequestNo | varchar(30) | NN | UX | |
| Channel | varchar(10) | NN | | `WEB`, `COUNTER` |
| PassengerId | uuid | NULL | FK | Điền sau khi đối soát CCCD |
| PhoneNumber | varchar(20) | NN | | |
| IdNumberHash | bytea | NN | IX | HMAC CCCD |
| PhotoFrontKey / PhotoBackKey / PortraitKey | varchar(300) | NN | | Ảnh 2 mặt CCCD + chân dung trên object storage |
| RequestedClass | varchar(10) | NN | | `STANDARD`, `PRIORITY`, `FREE` |
| PassengerEntitlementId | uuid | NULL | FK | Nếu ưu tiên/miễn phí đã duyệt |
| DeliveryMethod | varchar(12) | NN | | `COURIER`, `PICKUP_KIM_MA` |
| DeliveryAddress | varchar(300) | NULL | | Bắt buộc nếu COURIER |
| TicketOrderId | uuid | NULL | FK | Đơn mua vé kèm đăng ký (bước 6 trên web) |
| Status | varchar(15) | NN | | `SUBMITTED`, `APPROVED`, `REJECTED`, `PRODUCING`, `SHIPPED`, `READY_PICKUP`, `ACTIVATED` |
| FareMediumId | uuid | NULL | FK | Thẻ chip sau khi kích hoạt |
| SubmittedAt / ActivatedAt | timestamptz | NN / NULL | | |

Quan hệ: `tblPassenger 1–n tblPhysicalCardRequest`, `tblTicketOrder 1–0..1` (đơn kèm đăng ký), `tblPhysicalCardRequest 1–0..1 tblFareMedium`. `ON DELETE RESTRICT`.

Đổi vé giấy tại quầy: cùng bảng, `Channel = COUNTER`, nhân viên đối chiếu giấy cũ rồi `ACTIVATED` ngay — không cần trạng thái giao hàng.

## 7. Nhật ký thay đổi thiết kế

Không bảng hay cột nào bị xóa hoặc đổi tên. Người quyết định: Tuấn Anh (chủ module Thu).

| Ngày | Jira | Bảng.cột | Thay đổi | Lý do (lời người quyết định) | Lựa chọn | Lựa chọn bị bỏ |
|---|---|---|---|---|---|---|
| 05/11/2026 | UNI-75 | `tblPassengerTicket.Status`, `tblPayment.Purpose=REFUND` (không đổi cột, đổi quyết định nghiệp vụ) | Hủy vé `ISSUED` của chính mình được hoàn 100% `PricePaidVnd` ngay lập tức, không qua duyệt 2 cấp, không cần MFA | `docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2 từng chốt "ngưỡng hoàn tiền cần hai người duyệt, vì MFA chưa code" là ngoài phạm vi. Yêu cầu "hủy vé đã mua" (UNI-75) đụng thẳng quyết định đó vì vé đã mua nghĩa là đã trả tiền. Hỏi lại, người dùng chọn hướng đơn giản hơn để kịp 20/11/2026 vì hệ thống MFA/duyệt ngưỡng chưa code | Hoàn 100% ngay lập tức, không ngưỡng, không duyệt — chỉ dùng giá trị `REFUND` đã có sẵn trong `tblPayment.Purpose` và `tblLedgerEntry.EntryType` từ trước, không thêm cột/bảng mới cho chính luồng hoàn tiền (bảng mới `tblWalletPin` ở dòng dưới là cho PIN, không phải cho hoàn tiền) | Giữ nguyên "ngoài phạm vi" của SRS cũ (không làm tính năng hủy vé có hoàn tiền ở task này) — bỏ vì người dùng yêu cầu rõ phải có nút hủy hoạt động thật; Hoàn theo ngưỡng + duyệt 2 cấp như SRS cũ dự định — bỏ vì hệ thống MFA chưa code, không kịp 20/11 |
| 05/11/2026 | UNI-75 | `tblPayment.Direction` | Kiểu `char(2)` → `varchar(3)` | V08 khai `Direction char(2)` nhưng `CK_tblPayment_Direction` lại cho phép `'OUT'` (3 ký tự) — không bao giờ ghi được từ trước tới nay vì chưa tính năng nào dùng `Direction = 'OUT'` (chỉ `'IN'`). Tính năng hủy vé/hoàn tiền (Q1) là tính năng đầu tiên cần ghi `OUT`, lộ ra lỗi cột quá hẹp so với chính ràng buộc đã khai. Người dùng chọn "Mở rộng cột" khi được hỏi; chạy test lộ thêm lý do chọn `varchar` thay vì `char`: cột `char(n)` tự đệm khoảng trắng cho đủ độ dài (`'IN'` thành `'IN '`), làm `PaymentDirection.valueOf()` ném lỗi khi đọc lại qua JPA — `varchar(3)` không đệm, giữ đúng giá trị | (A) nới cột lên `varchar(3)`, khớp đúng giá trị `CK` đã có từ V08, không đổi dữ liệu cũ (toàn bộ dòng cũ chỉ có `'IN'`, vẫn hợp lệ, không bị đệm vì là `varchar`) | (A') `char(3)` — thử trước, bỏ vì đệm khoảng trắng làm vỡ việc đọc lại bằng JPA; (B) đổi `CK` để bỏ `'OUT'`, dùng mã 2 ký tự khác (ví dụ `'DR'`/`'CR'` như sổ cái) — bỏ vì đổi ý nghĩa giá trị đã công bố trong tài liệu từ V08; (C) không ghi `Direction = OUT`, dùng `Direction = IN` cho hoàn tiền — bỏ vì sai ngữ nghĩa, ảnh hưởng đối soát |
| 17/11/2026 | UNI-90 | `tblPassengerTicket` thêm cột `RefundedVnd`, `RefundEffectiveFrom` | Hoàn phần chênh lệch giá khi hồ sơ miễn giảm được duyệt sau khi đã mua vé tháng | Miễn giảm có hiệu lực từ lúc duyệt (NQ 07/2019 không nói về hoàn hay hiệu lực lùi). Phân bổ doanh thu chia lại giá vé theo ngày cho mọi tháng (`PassAllocationServiceImpl`), nên khoản hoàn phải gắn vào các tháng từ ngày duyệt, không trừ chung vào giá. Người vận hành duyệt thêm hai cột 17/11/2026 | Thêm hai cột, không đổi cột cũ; phân bổ đọc `PricePaidVnd` trừ phần hoàn của từng tháng | Trừ chung vào `PricePaidVnd` (vượt chi cho nhà xe, ví dụ 12.000đ trong SPECS 4c); tạo bảng riêng chỉ để lưu khoản hoàn (không cần vì mỗi vé có một khoản hoàn) |
| 17/11/2026 | UNI-90 | Bảng mới `tblConcessionRefundReceipt`, `tblConcessionRefundLine`; sequence `SEQ_ConcessionRefundReceiptNo` (V49) | Hóa đơn hoàn chênh lệch khi hồ sơ miễn giảm được duyệt sau khi mua vé tháng: một hóa đơn cho mỗi lần duyệt, mỗi vé một dòng, duy nhất theo (vé, hồ sơ) | Khách cần thấy bill hoàn tiền khi bấm thông báo; chống hoàn đôi (SPECS UNI-90 4b R6, R7, R10). Người vận hành đồng ý thêm bảng 17/11/2026 | Hai bảng mới có cột kiểm toán cuối bảng; không sửa bảng cũ ngoài hai cột đã ghi ở dòng trên | Dùng lại `tblPayment` và sổ cái rồi dựng hóa đơn lúc xem (không lưu được công thức và số ngày, bỏ) |
| 17/11/2026 | UNI-90 | `TicketOrderServiceImpl.cancelTicket` (không đổi cột) | Hủy vé `ISSUED` hoàn `PricePaidVnd − RefundedVnd` thay vì `PricePaidVnd` | Vé đã được hoàn chênh lệch mà hủy tiếp hoàn đủ giá gốc sẽ chi vượt số đã thu (rà soát UNI-90 B1) | Phần còn lại sau khi hoàn chênh lệch | Chặn hủy vé đã hoàn (khách mất quyền hủy, bỏ) |
| 17/11/2026 | UNI-90 | `tblPassengerTicket.RefundedVnd` (nghĩa cộng dồn), `tblConcessionRefundLine` (nghĩa cột giá) | Vé có thể được hoàn nhiều lần khi khách có hai hồ sơ nâng hạng: `RefundedVnd` là tổng đã hoàn, dòng hoàn ghi giá khách đang chịu trước lần duyệt đó (`StandardPriceVnd`), giá nhóm mới và phần chênh lệch; hồ sơ có mức thấp hơn hoặc bằng không hoàn. `RefundEffectiveFrom` là ngày lần hoàn gần nhất, để trống với vé chưa quẹt (từ ngày kích hoạt) | Người vận hành chốt 17/11/2026 (REVIEW.md Q4, Q5) | Không đổi cột; phân bổ doanh thu đọc từng dòng hoàn | Một cột ngày duy nhất trên vé (không biểu diễn được hai ngày hiệu lực khác nhau, bỏ) |
| 07/12/2026 | UNI-97 §4.15 (Q97, Q99) | `PassengerFareMediumServiceImpl.activateAppQr`, `TicketOrderServiceImpl.createOrder` (không đổi cột) | Mở mã QR (`APP_QR`) không còn kiểm số dư hay vé; 8.000đ vẫn được kiểm ở cổng metro. Vé ngày, tuần, tháng cần căn cước đã xác thực và ảnh mặt (quy định TRAMOC, số văn bản chưa có): lỗi 422 `PERIOD_PASS_IDENTITY_REQUIRED` | Người vận hành chọn hướng A cho Q97 và chốt Q99 ngày 07/12/2026; vé lượt không qua đơn nên không bị chặn. Người phụ trách: Tuấn Anh |
| 07/12/2026 | — (tham chiếu vận hành, không đổi cột) | §1.1 bảng lưu ý TRAMOC | Ghi thông lệ vé định kỳ không hoàn/chuyển đổi trực tuyến, không tự hoàn chênh khi duyệt miễn giảm muộn, hotline Kim Mã; đối chiếu với hủy vé `ISSUED` (UNI-75) và chặn mua khi hồ sơ chờ (UNI-90 V56) | Người vận hành yêu cầu ghi vào docs ngày 07/12/2026 để copy lên UI và đào tạo CSKH | Chỉ tài liệu | Bỏ qua khác biệt TRAMOC vs UniPass |
| 08/12/2026 | UNI-90 (mở lại) | **Bỏ** bảng `tblConcessionRefundReceipt`, `tblConcessionRefundLine`, sequence `SEQ_ConcessionRefundReceiptNo`, hai cột `tblPassengerTicket.RefundedVnd`, `RefundEffectiveFrom` và ràng buộc `CK_tblPassengerTicket_Refunded` (V56, không sửa V49); xóa hai mẫu `TICKET_CONCESSION_REFUND` trong `tblNotificationTemplate` cùng các thông báo đã dùng mẫu | Luồng hoàn chênh lệch khi hồ sơ miễn giảm được duyệt sau khi mua vé tháng không có căn cứ chính thức (NQ 07/2019 và QĐ 3316 không có điều khoản hoàn hay hiệu lực lùi; thông báo TRAMOC 28/08/2026 chỉ nêu mua vé sau khi hồ sơ được duyệt). Người vận hành chốt 08/12/2026: bỏ hẳn luồng hoàn; khách có hồ sơ chờ duyệt không mua được vé tháng (409 `ENTITLEMENT_REVIEW_PENDING`), nên không còn ca hoàn. Chủ bảng (Tuấn Anh) cần biết: `cancelTicket` quay về hoàn `PricePaidVnd`, phân bổ DTi không còn đọc dòng hoàn | Xóa các bảng và cột trên. **Mất:** biên lai hoàn và dòng hoàn đã ghi, tức là chi tiết từng lần hoàn chênh lệch. Giữ nguyên: `tblPayment` (`Purpose=REFUND`) và sổ cái đã ghi, vì là lịch sử tiền | Giữ nguyên (khách còn thấy bill hoàn, nhưng không có căn cứ); giữ nhưng không dùng (bảng rỗng, không ai đọc); thay bằng luồng khác (chặn mua vé tháng khi chờ duyệt, đã chọn) |
| 10/12/2026 | UNI-97 §4.16 (Q110, Q111, Q113) | `TicketOrderServiceImpl.createOrder`, `payOrder`, `TicketPriceServiceImpl.listShelf` (**không đổi cột**) | **Bỏ chặn vé tháng khi hồ sơ miễn giảm `PENDING`**: bỏ mã lỗi `ENTITLEMENT_REVIEW_PENDING` và cờ `blockedByPendingReview` của kệ giá. Người chưa `APPROVED` đã trả giá `STANDARD` (`RiderClassSelector`), nên không đổi cách tính giá. `FREE_*` đã `APPROVED` vẫn bị 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS` | Người vận hành (Tuấn Anh) quyết định ngày 10/12/2026: hồ sơ chờ duyệt vẫn mua vé như thường, kèm thông báo ngắn. Không hứa hoàn tiền |
