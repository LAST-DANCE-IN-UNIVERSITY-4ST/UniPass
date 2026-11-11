# TC: Luồng mua vé liên thông + kích hoạt thẻ ảo

**Evidence (screenshot):** mỗi lần `npm run test:e2e:headed -- e2e/ticket-buy-and-activate-card.spec.ts` ghi PNG vào thư mục cạnh file này: [`evidence/`](./evidence/) (`T1-<timestamp>/01-….png` … `06-….png`).

Phạm vi E2E (journey) ghép hai capability đã có:

| Phần | API / UI | Spec gốc |
|---|---|---|
| Mua vé liên thông | `POST /ticket-orders` → `POST /ticket-orders/{id}/payments` · UI `/tickets` (`BuyTicketFlow`) | UNI-30 (đơn + thanh toán ví), UNI-29 (idempotency), UNI-72 (UI) |
| Kích hoạt thẻ ảo | `POST /fare-media/app-qr` → `GET /fare-media/{id}/qr` · UI `/card` (`MyCardPanel`) | UNI-28 (APP_QR + QR 30s), UNI-38/72 (UI) |

**Không nằm trong journey này:** nạp ví chi tiết (UNI-26 — chỉ là tiền đề số dư), đổi thẻ NFC, hủy vé (UNI-75), phân bổ DTi sau kích hoạt vé thời gian.

---

## 1. Phân tích luồng

```text
[PASSENGER đã login + có TransitAccount ACTIVE]
        │
        ├─(A) Ví đủ tiền ──────────────────────────────┐
        │                                              ▼
        │                         /tickets: chọn sản phẩm
        │                         MULTI_DAY | MULTI_WEEK | MULTI_MONTH
        │                                              │
        │                         POST /ticket-orders (+ Idempotency-Key)
        │                         → Order AWAITING_PAYMENT, giá khóa
        │                                              │
        │                         POST …/payments (WALLET + Idempotency-Key)
        │                         → Payment SUCCEEDED, Ledger DR,
        │                           Order ISSUED, PassengerTicket ISSUED
        │                                              │
        └─(B) Chưa có APP_QR ACTIVE ───────────────────┤
                                                       ▼
                              /card: "Kích hoạt thẻ ảo"
                              POST /fare-media/app-qr
                              → FareMedium APP_QR ACTIVE
                                                       │
                                                       ▼
                              GET /fare-media/{id}/qr mỗi ≤30s
                              → QR UP1.… dùng được tại cổng
```

### Tiền đề (Given chung)

| # | Điều kiện |
|---|---|
| P1 | User `PASSENGER`, session cookie, quyền `TICKET:PURCHASE` |
| P2 | `tblTransitAccount` của user = `ACTIVE` (tạo qua nạp ví hoặc seed) |
| P3 | Số dư ví ≥ giá sản phẩm (STANDARD: ngày 50k / tuần 200k / tháng 500k; PRIORITY tháng 250k nếu entitlement duyệt) |
| P4 | Chưa có `APP_QR`/`NFC_CARD` `ACTIVE` khi test kích hoạt lần đầu |

### Quan sát được (oracle)

- HTTP envelope + status; DB: `tblTicketOrder`, `tblPayment`, `tblWalletLedger`, `tblPassengerTicket`, `tblFareMedium`
- UI: stepper mua vé, thông báo thành công, nút/QR trên `/card`, countdown ~30s

### Coverage đã có vs còn thiếu

| Lớp | Đã cover | Còn thiếu cho journey |
|---|---|---|
| BE function | UNI-30 T1–T18, UNI-28 T1/T16/T18 | **1 scenario ghép** mua vé rồi kích hoạt trên cùng passenger |
| FE component | Vitest buy/card riêng lẻ | Journey `/tickets` → `/card` (Playwright hoặc thủ công) |
| E2E browser | — | Bảng M\* bên dưới |

---

## 2. Generated cases (T) — function / HTTP

| Id | Spec / nhánh | Kind | Input | Expected | Automation gợi ý |
|---|---|---|---|---|---|
| **T1** | Happy path E2E | function | Passenger A, ví 600.000. (1) `POST /ticket-orders` 1 dòng `MULTI_MONTH` STANDARD. (2) `POST …/payments` WALLET. (3) `POST /fare-media/app-qr`. (4) `GET /fare-media/{id}/qr` | (1) 201, đơn `AWAITING_PAYMENT`, `TotalAmountVnd=500000`. (2) 200, đơn `ISSUED`, 1 vé `ISSUED` `PricePaidVnd=500000`, số dư 100.000. (3) 200, `MediumType=APP_QR` `ACTIVE`. (4) 200, `qrCode` dạng `UP1.…`, `expiresAt = issuedAt + 30s` | Scenario mới: `TicketThenActivateAppQrScenarioTest` |
| **T2** | Thứ tự ngược (thẻ trước vé) | function | A kích hoạt APP_QR trước, rồi mua `MULTI_DAY` 50.000 và thanh toán | Thẻ vẫn `ACTIVE`; đơn/vé phát bình thường; `GET …/qr` vẫn 200 | Cùng class |
| **T3** | Thiếu số dư → nạp → mua → kích hoạt | function | Ví 100.000, tạo đơn tháng 500.000, pay lần 1 → fail; top-up 500.000; pay lại cùng Idempotency-Key; rồi activate | Lần 1: 422 `INSUFFICIENT_BALANCE`, đơn còn `AWAITING_PAYMENT`. Lần 2: `ISSUED` + 1 vé. Activate 200 | Cùng class (tái dùng UNI-30 T11) |
| **T4** | Activate lần 2 sau khi đã có APP_QR | function | Sau T1, gọi lại `POST /fare-media/app-qr` | 409 `ACTIVE_CARD_ALREADY_EXISTS`; vẫn đúng 1 thẻ `ACTIVE` | UNI-28 T2 (giữ) |
| **T5** | Mua vé khi chưa có TransitAccount | function | Passenger mới chưa ví/tài khoản gọi tạo đơn | 404/422 theo API hiện tại (`WALLET_NOT_FOUND` / account missing); không đơn | UNI-30 T13 / account |
| **T6** | Quyền & sở hữu | function | B cố pay đơn của A; B cố activate bằng `transitAccountId` của A | 403 `UNAUTHORIZED`; không trừ ví A; không tạo thẻ cho A | UNI-30 T12 + UNI-28 T16 |
| **T7** | Idempotency mua vé trong journey | function | Tạo đơn 2 lần cùng Idempotency-Key; pay 2 lần cùng key | 1 đơn, 1 payment, 1 vé; lần 2 replay | UNI-30 T8, T9 |
| **T8** | PRIORITY giá tháng | function | Passenger có entitlement PRIORITY duyệt; mua `MULTI_MONTH` + pay + activate | `UnitPriceVnd=250000`, vé `RiderClassApplied=PRIORITY`; thẻ kích hoạt OK | UNI-30 T3 + activate |
| **T9** | QR hết hạn sau activate | function | Sau activate, `issueQr` lúc `t`; kiểm `findByQr` ở `t+29` và `t+30` | 29s OK; 30s `QR_CODE_EXPIRED` | UNI-28 T12 |
| **T10** | Static: UI không lấy account chỉ từ list thẻ | function (static) | Đọc `MyCardPanel.tsx` | Có `fetchMyTransitAccount()`; nút kích hoạt không phụ thuộc `cards[0]` | grep / review (UNI-72 F) |

---

## 3. Generated cases (S) — screen / journey

| Id | Kind | Input | Expected | Automation |
|---|---|---|---|---|
| **S1** | screen | Login pax có ví đủ tiền, chưa thẻ. `/tickets` → chọn Vé tháng → Xác nhận → Thanh toán ví | Stepper hoàn tất; thông báo mua thành công; thấy mã vé / số tiền từ API (không tự tính FE) | Playwright hoặc thủ công M1 |
| **S2** | screen | Sau S1, mở `/card` | Không hiện “Chưa có tài khoản liên thông”; hiện nút **Kích hoạt thẻ ảo** | Playwright / Vitest + fake API |
| **S3** | screen | Bấm kích hoạt | Thẻ ACTIVE; hiện QR + countdown ~30s; hết giờ tự refresh QR (chuỗi đổi) | Playwright / thủ công |
| **S4** | screen | `/card` khi đã có APP_QR ACTIVE | Không còn nút kích hoạt (hoặc disabled); chỉ QR | Vitest `MyCardPanel` |
| **S5** | screen | `/tickets` ví thiếu tiền | Pay fail, message thiếu số dư; CTA sang ví; đơn chưa ISSUED | Vitest `BuyTicketFlow` |
| **S6** | screen | Chưa login vào `/tickets` hoặc `/card` | Redirect `/login` | Playwright / middleware |

---

## 4. Ca thủ công (M) — backend thật

Chuẩn bị: `unipass start` (hoặc Docker đang chạy), `cd frontend && npm run dev`, seed `pax02` hoặc đăng ký passenger mới + nạp ví.

| Id | Bước | Kết quả mong đợi |
|---|---|---|
| **M1** | Đăng nhập passenger → Ví đủ tiền → `/tickets` mua **Vé tháng liên thông** → thanh toán ví | Mua thành công; ví giảm đúng giá; vé xuất hiện ở tab vé của tôi |
| **M2** | Từ M1 → `/card` → **Kích hoạt thẻ ảo** | QR hiện; countdown ~30s; F5 vẫn còn thẻ ACTIVE |
| **M3** | Chờ >30s không thao tác (hoặc đợi countdown về 0) | QR đổi / hết hạn rồi cấp mới; cổng chỉ nhận QR còn hạn |
| **M4** | Bấm kích hoạt lần nữa (nếu UI còn nút) hoặc gọi API | Báo đã có thẻ đang dùng / 409 |
| **M5** | Tài khoản mới: chưa nạp/mua → `/card` | Thông báo cần tài khoản liên thông **hoặc** vẫn hiện kích hoạt nếu account đã tạo qua flow khác — khớp copy hiện tại |
| **M6** | Mua vé ngày/tuần rồi kích hoạt | Giống M1–M2 với giá 50k / 200k |

---

## 5. Lệnh chạy recommend

```bash
# BE đã có (từng phần)
./scripts/unipass.sh test TicketOrderScenarioTest,TicketOrderHttpScenarioTest,FareMediumScenarioTest,FareMediumHttpScenarioTest

# FE component
cd frontend && npm test -- tests/components/tickets tests/components/card

# Journey mới (khi đã viết class)
./scripts/unipass.sh test TicketThenActivateAppQrScenarioTest
```

**Ưu tiên viết tiếp:** `TicketThenActivateAppQrScenarioTest` với **T1, T2, T3, T8** — đây là lỗ hổng thật sự của “luồng ghép”; phần còn lại đã nằm ở UNI-28/30.

---

## 6. Ma trận rủi ro (đáng regression)

| Rủi ro | TC bắt |
|---|---|
| FE ẩn nút kích hoạt vì lấy account từ `cards[]` rỗng | T10, S2, M2 |
| Pay thiếu tiền nhưng vẫn ISSUED | T3, S5 |
| Activate 2 lần → 2 thẻ ACTIVE | T4, M4 |
| QR sống >30s | T9, M3 |
| Trừ ví 2 lần khi double-click Pay | T7 |
| User B dùng thẻ/đơn của A | T6 |
