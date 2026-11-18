# 05 – Tài khoản giao thông, Phương tiện thanh toán & Sổ cái

## 1. Phạm vi

Mô hình **Account-Based Ticketing (ABT)**: mọi quyền lợi và tiền thuộc về **tài khoản**, còn QR/thẻ NFC/CCCD/thẻ ngân hàng chỉ là *phương tiện nhận diện* (credential) trỏ về tài khoản. Lợi ích so với bản cũ (số dư nằm trong `fare_media`):

- Mất/đổi thẻ hoặc điện thoại không làm mất vé tháng và số dư.
- Một người dùng nhiều phương tiện (QR + thẻ CCCD) chung một ví, chung vé tháng.
- Thẻ ngân hàng EMV (Visa) không có số dư lưu trữ → vẫn thuộc một tài khoản thanh toán sau.
- Mọi biến động tiền là **sổ cái bất biến**; số dư chỉ là bản cache được đối soát.

## 2. Sơ đồ quan hệ

```mermaid
erDiagram
  tblPassenger ||--o{ tblTransitAccount : "1-n (by type)"
  tblTransitAccount ||--|| tblAccountBalance : "1-1 shared PK"
  tblTransitAccount ||--o{ tblFareMedium : "1-n current"
  tblFareMedium ||--o{ tblMediumBindingHistory : "n-n over time"
  tblTransitAccount ||--o{ tblMediumBindingHistory : "n-n over time"
  tblTransitAccount ||--o{ tblLedgerEntry : "1-n"
  tblLedgerEntry ||--o| tblLedgerEntry : "reversal"

  tblTransitAccount {
    uuid TransitAccountId PK
    uuid PassengerId FK
    varchar AccountType
    varchar Status
  }
  tblAccountBalance {
    uuid TransitAccountId "PK, FK"
    bigint BalanceVnd
    bigint OverdraftLimitVnd
  }
  tblFareMedium {
    uuid FareMediumId PK
    uuid TransitAccountId FK
    varchar MediumType
    bytea TokenHash
  }
  tblLedgerEntry {
    bigint LedgerEntryId PK
    date BusinessDate PK
    uuid TransitAccountId FK
    varchar Direction
    bigint AmountVnd
  }
```

## 3. Xử lý ID trong domain này

| Bảng | Lớp ID | Quyết định |
|---|---|---|
| `tblTransitAccount` | E – UUIDv7 | Khóa nghiệp vụ trung tâm của hành khách; có trong token, vé, chuyến đi. UUIDv7 giúp chèn tuần tự và không đoán được |
| `tblAccountBalance` | S – chung PK với `tblTransitAccount` | **Tách 1–1 vì tần suất ghi khác nhau**: số dư đổi theo từng giao dịch (hot row, bị `UPDATE` liên tục → tạo dead tuple), còn `tblTransitAccount` hầu như không đổi. Tách ra giữ bảng chính "lạnh", HOT-update hiệu quả, khóa dòng nhỏ |
| `tblFareMedium` | E – UUIDv7 + `TokenHash` | ID nội bộ ổn định; **giá trị đọc được từ thiết bị** (UID NFC, mã QR, token thẻ) chỉ lưu dạng hash trong `TokenHash` (UNIQUE cùng `MediumType`) – tra cứu O(1) lúc quẹt, không lưu số thẻ thật (PCI/PII) |
| `tblMediumBindingHistory` | bigint identity | Lịch sử gán thẻ ↔ tài khoản |
| `tblLedgerEntry` | **F** – bigint + partition `BusinessDate`, PK `(LedgerEntryId, BusinessDate)` | Dòng sổ cái ghi rất nhiều, chỉ thêm; ID tăng dần cho index gọn và partition theo tháng |

Idempotency của ghi sổ cái: khóa `LEDGER:<loại>:<mã nguồn>` trong `tblIdempotencyKey` (domain 11), kiểm tra và ghi **cùng transaction** với dòng sổ cái → xử lý lại sự kiện (retry, gửi lại offline) không bao giờ trừ tiền hai lần.

## 4. Chi tiết bảng

### 4.1 `tblTransitAccount` (AC-FULL)

> **Mục đích:** Đây là "tài khoản giao thông" trung tâm của một hành khách — nơi thực sự nắm giữ tiền và quyền lợi đi lại (vé tháng, hạn mức), chứ không phải cái thẻ hay mã QR họ cầm trên tay. Theo mô hình Account-Based Ticketing, khi hành khách mất thẻ hoặc đổi điện thoại, chỉ cần gắn phương tiện mới vào đúng tài khoản này là lấy lại được toàn bộ tiền và vé, không mất gì cả. Bảng này được tạo khi hành khách đăng ký ví điện tử (`STORED_VALUE`) lần đầu, hoặc tự động phát sinh khi họ quẹt thẻ ngân hàng trả sau (`OPEN_LOOP_CARD`) lần đầu tiên; sau đó mọi nghiệp vụ khác (nạp tiền, mua vé, đi chuyến) đều quy chiếu về `TransitAccountId` của bảng này.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TransitAccountId | uuid | NN | PK | |
| PassengerId | uuid | NULL | FK→tblPassenger, IX | NULL với tài khoản thẻ ngân hàng ẩn danh |
| AccountType | varchar(15) | NN | | `STORED_VALUE` (ví), `OPEN_LOOP_CARD` (thẻ ngân hàng trả sau) |
| Status | varchar(10) | NN | | `ACTIVE`, `SUSPENDED`, `CLOSED` |
| OpenedAt / ClosedAt | timestamptz | NN / NULL | | |

`UX (PassengerId, AccountType) WHERE Status <> 'CLOSED' AND PassengerId IS NOT NULL` ⇒ mỗi hành khách tối đa 1 ví đang mở: quan hệ Passenger 1–n TransitAccount về cấu trúc nhưng **1–1 theo từng loại**.

Vé thời gian gắn vào tài khoản qua `tblPassengerTicket.TransitAccountId` (domain 06), không gắn vào thẻ.

### 4.2 `tblAccountBalance` — 1–1 (AC-NONE)

> **Mục đích:** Bảng này lưu con số số dư ví hiện tại (tính bằng VND) của một tài khoản giao thông — là câu trả lời nhanh cho câu hỏi "hành khách này còn bao nhiêu tiền để đi tiếp". Nó được tách riêng khỏi `tblTransitAccount` vì đây là dữ liệu bị đọc/ghi liên tục mỗi khi khách quẹt vào/ra, nạp tiền hay mua vé — hàng triệu lượt cập nhật mỗi ngày — trong khi thông tin tài khoản (loại, trạng thái) gần như không đổi; gộp chung sẽ làm chậm toàn bộ bảng. Hệ thống tap-in/tap-out, nạp tiền và thanh toán đều đọc và cập nhật số dư ở đây trong cùng một giao dịch với việc ghi sổ cái (`tblLedgerEntry`), và job đối soát ban đêm sẽ kiểm tra lại số dư này có đúng bằng tổng các bút toán sổ cái hay không để phát hiện sai lệch, gian lận.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| TransitAccountId | uuid | NN | PK, FK | Chung PK |
| BalanceVnd | bigint | NN | | |
| OverdraftLimitVnd | bigint | NN | | Hạn mức âm cho phép (vd quên quẹt ra bị tính đến cuối tuyến) |
| LastLedgerEntryId | bigint | NULL | | Dòng sổ cái gần nhất đã áp dụng |
| UpdatedAt | timestamptz | NN | | |
| RowVersion | int | NN | | Khóa lạc quan |

`CK (BalanceVnd >= -OverdraftLimitVnd)`.

Cập nhật nguyên tử trong **một transaction** với việc ghi sổ cái:

```sql
UPDATE tblAccountBalance
   SET BalanceVnd = BalanceVnd + :delta, LastLedgerEntryId = :entryId, UpdatedAt = now(), RowVersion = RowVersion + 1
 WHERE TransitAccountId = :id
RETURNING BalanceVnd;   -- giá trị này ghi vào tblLedgerEntry.BalanceAfterVnd
```

Job đêm đối soát `BalanceVnd = Σ(CR) − Σ(DR)` theo từng tài khoản; lệch → tạo `tblFraudAlert`/sự cố.

### 4.3 `tblFareMedium` (AC-FULL)

> **Mục đích:** Bảng này lưu các "phương tiện nhận diện" mà hành khách thực sự dùng để quẹt qua cổng soát vé — mã QR động trên app, thẻ NFC vật lý, CCCD gắn chip, thẻ ngân hàng EMV, vé giấy in tại quầy, hay tem QR dán trên vé tháng. Mỗi phương tiện chỉ là một "chìa khóa" trỏ về một tài khoản giao thông (`TransitAccountId`) chứ bản thân nó không giữ tiền hay vé; Tiền và vé nằm ở tài khoản. Theo TRAMOC, tại một thời điểm chỉ **một** thẻ ảo hoặc thẻ vật lý được kích hoạt; CCCD chỉ là phương tiện soát thêm cho nhóm miễn phí. Dữ liệu này được tạo ra khi hành khách đăng ký/kích hoạt một phương tiện mới (qua app, tại quầy ga, hoặc cấp thẻ cứng cho trẻ em chưa có CCCD), và được thiết bị đầu đọc tại cổng soát vé tra cứu liên tục mỗi lần quẹt (qua `TokenHash`) để xác định ngay tài khoản nào đang đi, không cần biết danh tính thật của khách.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| FareMediumId | uuid | NN | PK | |
| TransitAccountId | uuid | NULL | FK, IX | Tài khoản đang gắn (NULL: thẻ chưa kích hoạt, vé giấy ẩn danh) |
| MediumType | varchar(15) | NN | | `APP_QR` (QR động), `NFC_CARD`, `CCCD_CHIP`, `BANK_CARD_EMV`, `PAPER_QR_TICKET` (vé lượt in tại quầy), `STAMP_QR` (tem QR dán vé tháng) |
| TokenHash | bytea | NN | UX (với MediumType) | HMAC của UID/token |
| TokenLast4 | varchar(4) | NULL | | Hiển thị |
| KeyRef | varchar(80) | NULL | | Tham chiếu khóa ký QR động/khóa dẫn xuất NFC (KMS) |
| Status | varchar(10) | NN | | `ACTIVE`, `BLOCKED`, `LOST`, `EXPIRED` |
| IssuedAt / ExpiresAt | timestamptz | NN / NULL | | |
| IssuedByOrganizationId | int | NULL | FK→tblOrganization | Ga cấp thẻ cứng NFC cho trẻ chưa có CCCD |
| BlockedAt / BlockReason | timestamptz / varchar(200) | NULL | | |

`CCCD_CHIP` ≠ xác thực CCCD: việc *xác thực danh tính* nằm ở `tblPassengerIdentity` (domain 03); ở đây chỉ là một phương tiện để quẹt (người ≥ 60 và trẻ < 6 được dùng CCCD hoặc thẻ ảo).

**Một thẻ đang dùng (TRAMOC):** mỗi tài khoản định danh chỉ kích hoạt **một** trong hai loại thẻ tại một thời điểm — ảo (`APP_QR`) hoặc vật lý (`NFC_CARD`). Ràng buộc: `UX (TransitAccountId) WHERE Status = 'ACTIVE' AND MediumType IN ('APP_QR','NFC_CARD')`. Đổi loại = khóa medium cũ (`Status` không còn `ACTIVE`) rồi kích hoạt medium mới. CCCD dùng để soát vé miễn phí **không** tính vào ràng buộc này.

QR động: mã chứa `(FareMediumId, thời điểm, chữ ký)`, **làm mới mỗi 30 giây** (quy trình thẻ ảo TRAMOC); thiết bị xác minh chữ ký offline bằng khóa công khai.

### 4.4 `tblMediumBindingHistory` — phân rã n–n Medium ↔ Account theo thời gian (AC-MIN)

> **Mục đích:** Bảng này ghi lại "nhật ký" ai từng gắn phương tiện nào (thẻ, QR...) với tài khoản nào, và trong khoảng thời gian nào — ví dụ khi khách báo mất thẻ và được gắn thẻ mới, hoặc một thẻ cứng được chuyển từ tài khoản này sang tài khoản khác. Nó khác với `tblFareMedium.TransitAccountId` (chỉ cho biết "hiện tại" thẻ thuộc về ai, phục vụ việc quẹt thẻ cực nhanh): bảng lịch sử này phục vụ việc tra soát khiếu nại hoặc điều tra gian lận sau này, ví dụ trả lời câu hỏi "vào ngày X giờ Y, thẻ này đang thuộc về tài khoản nào". Dữ liệu được hệ thống (hoặc nhân viên quầy vé) tạo mới mỗi khi có thao tác gán/gỡ phương tiện, và chỉ được tra cứu khi cần đối soát — không nằm trên luồng xử lý quẹt thẻ hàng ngày.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| BindingId | bigint | NN | PK | |
| FareMediumId | uuid | NN | FK, IX | |
| TransitAccountId | uuid | NN | FK, IX | |
| BoundAt | timestamptz | NN | | |
| UnboundAt | timestamptz | NULL | | |
| BoundBy | uuid | NN | FK→tblUserAccount | |
| Reason | varchar(100) | NULL | | |

`EX (FareMediumId =, tstzrange(BoundAt, UnboundAt) &&)`. **Vì sao vừa có `tblFareMedium.TransitAccountId` vừa có bảng lịch sử:** đường quẹt (hot path, hàng triệu lần/ngày) chỉ cần 1 lần đọc `tblFareMedium`; lịch sử phục vụ tra soát ("thẻ này thuộc ai ngày X"). `tblRide` còn **snapshot `TransitAccountId`** nên bù trừ không cần đọc lịch sử.

### 4.5 `tblLedgerEntry` — sổ cái bất biến (AC-MIN, partition theo tháng)

> **Mục đích:** Đây là cuốn "sổ cái" ghi lại từng đồng tiền ra/vào ví của hành khách — nạp tiền, trừ cước đi xe, mua vé tháng, hoàn tiền, điều chỉnh khiếu nại, hay bút toán đảo khi sửa sai — và một khi đã ghi thì **không được sửa hay xóa**, chỉ có thể thêm một dòng đảo ngược để correcting. Đây chính là "nguồn sự thật" cho mọi con số tiền trong hệ thống: số dư ở `tblAccountBalance` chỉ là bản tổng hợp (cache) được tính lại từ sổ cái này, và toàn bộ việc bù trừ doanh thu giữa các nhà vận hành bus/BRT/metro đều dựa vào các dòng ghi ở đây để đảm bảo minh bạch, có thể kiểm toán. Mỗi dòng được hệ thống tự động tạo ra ngay tại thời điểm phát sinh giao dịch thực tế (tap-out hoàn tất chuyến đi, thanh toán nạp ví thành công, đơn mua vé được xác nhận...), luôn trong cùng transaction với việc cập nhật số dư, để đảm bảo không bao giờ lệch nhau.

| Cột | Kiểu | Null | Khóa | Mô tả |
|---|---|---|---|---|
| LedgerEntryId | bigint | NN | PK | |
| BusinessDate | date | NN | PK, khóa partition | |
| PostedAt | timestamptz | NN | | |
| TransitAccountId | uuid | NN | IX | |
| EntryType | varchar(24) | NN | | `TOPUP`, `TICKET_PURCHASE`, `FARE_HOLD`, `FARE_RELEASE`, `FARE_CHARGE`, `SUPPLEMENT_CHARGE`, `REFUND`, `ADJUSTMENT`, `REVERSAL` |
| Direction | char(2) | NN | | `CR` (cộng vào ví), `DR` (trừ khỏi ví) |
| AmountVnd | bigint | NN | | `> 0`; dấu do `Direction` |
| BalanceAfterVnd | bigint | NN | | Số dư sau ghi |
| RideId | bigint | NULL | | Nguồn: chuyến đi (FK logic) |
| RideBusinessDate | date | NULL | | Kèm `RideId` để truy partition |
| TicketOrderId | uuid | NULL | | Nguồn: đơn hàng (FK vật lý) |
| PaymentId | uuid | NULL | | Nguồn: thanh toán/nạp tiền (FK vật lý) |
| RideAdjustmentId | uuid | NULL | | Nguồn: điều chỉnh/khiếu nại (FK vật lý) |
| ReversalOfLedgerEntryId | bigint | NULL | | Bút toán đảo (FK logic) |
| ReversalOfBusinessDate | date | NULL | | |

Ràng buộc: `CK (AmountVnd > 0)`, `CK (num_nonnulls(RideId, TicketOrderId, PaymentId, RideAdjustmentId) = 1)` (quan hệ loại trừ – xem README mục 6). Index: `(TransitAccountId, PostedAt DESC)` cho sao kê, BRIN `(PostedAt)`.

Quyền DB: ứng dụng chỉ có `INSERT, SELECT`; thu hồi `UPDATE, DELETE` (hoặc trigger chặn). Sửa sai = **bút toán đảo** (`REVERSAL`) + dòng đúng.

## 5. Bảng quan hệ

| Cha | Con | Loại | FK | ON DELETE | Ghi chú |
|---|---|---|---|---|---|
| tblPassenger | tblTransitAccount | 1 – n | PassengerId | RESTRICT | UNIQUE một ví đang mở |
| tblTransitAccount | tblAccountBalance | **1 – 1** | TransitAccountId | RESTRICT | Shared PK; tách vì khác tần suất ghi |
| tblTransitAccount | tblFareMedium | 1 – n | TransitAccountId | SET NULL không áp dụng → RESTRICT | Gỡ gán qua lịch sử |
| tblFareMedium ↔ tblTransitAccount | tblMediumBindingHistory | n – n theo thời gian | FareMediumId, TransitAccountId | RESTRICT | Phân rã |
| tblTransitAccount | tblLedgerEntry | 1 – n | TransitAccountId | RESTRICT | |
| tblLedgerEntry | tblLedgerEntry | 1 – 0..1 (đảo) | ReversalOf… | — | FK logic |
| tblTicketOrder / tblPayment / tblRideAdjustment | tblLedgerEntry | 1 – n | TicketOrderId / PaymentId / RideAdjustmentId | RESTRICT | Loại trừ lẫn nhau |
| tblRide | tblLedgerEntry | 1 – n | RideId (+Date) | — | FK logic (fact↔fact) |

## 6. Quy tắc nghiệp vụ

1. **Vé lượt xe buýt điện tử (đúng quy trình TRAMOC, không phải trừ tiền một lần lúc xuống):** lúc tap-in hệ thống tính cước **từ điểm lên đến cuối tuyến** và ghi `DR` loại `FARE_HOLD` (tạm giữ). Lúc tap-out tính lại cước thực (`lên → xuống`) và ghi `CR` loại `FARE_RELEASE` bằng phần thừa. Quên tap-out thì số đã tạm giữ trở thành cước cuối, không có dòng release. Với xe buýt điện tử, số dư phải ≥ cước đến cuối tuyến.
1b. **Đi Metro bằng thẻ ảo qua ví (`STORED_VALUE`, không mua vé kỳ hạn trước):** cổng vào ga kiểm tra ví đang hoạt động và số dư ≥ cước mở cửa Metro (8.000 VND, `MIN_ENTRY_BALANCE_VND`), tạo chuyến `OPEN` và mở cổng **mà không ghi `FARE_HOLD`** (`HeldAmountVnd = NULL`). Khi quẹt ra ga tại cổng ra, hệ thống tính cự ly ga vào → ga ra và ghi **một lần** `DR` loại `FARE_CHARGE` bằng đúng cước chặng, rồi mở cổng ra. Do cổng ra Metro là cổng vật lý bắt buộc quẹt đúng thẻ đã quẹt vào, chuyến `OPEN` của Metro không tự đóng `EXIT_INFERRED` khi quẹt vào lần hai mà từ chối `TAP_ALREADY_IN`. Vé lượt trả trước theo cặp ga (`SINGLE_TICKET`, ngoài phạm vi bán demo) cũng dùng `FARE_CHARGE` một lần.
2. Mua vé tháng bằng ví: `DR` loại `TICKET_PURCHASE` gắn `TicketOrderId`. Tiền này là **doanh thu chờ phân bổ** (liability) cho tới khi chạy `tblPassAllocation` (domain 08), không phải doanh thu của bất kỳ nhà vận hành nào lúc mua.
3. Thẻ ngân hàng EMV: không có `tblAccountBalance` thực; tài khoản `OPEN_LOOP_CARD` chỉ gom cước để đẩy sang cổng thanh toán, ghi `tblLedgerEntry` loại `FARE_CHARGE` với `PaymentId` là lần quyết toán.
4. Không cho `UPDATE` `AccountType`; đổi loại = tài khoản mới.
5. Khóa tài khoản (`Status ≠ ACTIVE`) hoặc phương tiện (`BLOCKED`) phải được đẩy xuống thiết bị qua `tblBlacklistEntry` (domain 07) trong thời gian quy định.

## 7. Nhật ký thay đổi thiết kế

| Ngày | Task | Thay đổi | Lý do |
|---|---|---|---|
| 2026-11-13 | UAT hotfix (admin chốt) | Tách rõ §6 mục 1b cho Metro PAYG bằng ví (`STORED_VALUE`): tap-in kiểm tra số dư tối thiểu 8.000 VND (giá mở cửa Metro) và mở cổng không ghi `FARE_HOLD`; tap-out ghi một dòng `DR FARE_CHARGE` đúng cự ly ga vào → ga ra | Khớp cơ chế cổng soát vé Metro thực tế (vào mở cổng chưa trừ tiền, ra ga bắt buộc quẹt cùng thẻ để tính đúng cước chặng); xe buýt giữ nguyên `FARE_HOLD` / `FARE_RELEASE` |
