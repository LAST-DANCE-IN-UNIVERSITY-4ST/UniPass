# Luồng demo "khách đưa QR vào thiết bị AFC" — bản đề xuất (quét camera)

> File này trả lời 2 câu hỏi: (1) hiện tại cơ chế demo AFC hoạt động kiểu gì, (2) luồng đề xuất để thay thế đã được chốt là gì. Mọi khẳng định có trích dẫn file:dòng để tự kiểm tra lại trong repo.
>
> **Đã chốt trong hội thoại:** thay ô dán tay QR ở `/gate` bằng **quét QR qua camera laptop**, dùng thư viện **jsQR**. Chưa code — đang chờ Bảo (chủ module Đo) xác nhận và một Jira key để mở task theo quy trình 5 bước.

## 1. Luồng đề xuất — sequence diagram siêu gọn

```mermaid
sequenceDiagram
    actor KH as Khách
    participant DT as Điện thoại khách (/card)
    participant Cam as Camera laptop (/gate)
    participant BE as Backend

    KH->>DT: Mở "Thẻ của tôi"
    DT->>DT: Hiện QR, tự đổi mỗi 30 giây
    KH->>Cam: Đưa điện thoại ra trước camera
    Cam->>Cam: Tự quét khung hình, giải mã QR (jsQR)
    Cam->>BE: POST /taps { qrCode, routeId, stopId, direction, deviceId }
    BE->>BE: Kiểm tra chữ ký + hạn 30s, trừ/giữ tiền hoặc kiểm tra vé
    BE-->>Cam: Cho đi / Từ chối + lý do
    Cam-->>KH: Hiện kết quả ngay trên màn hình gate
```

**Khác biệt cốt lõi so với hiện tại:** khách không cần làm gì ngoài "đưa điện thoại ra trước camera" — không copy, không nhờ người khác dán hộ. Backend và API `POST /taps` **giữ nguyên 100%**, chỉ đổi cách FE lấy được chuỗi `qrCode` (camera đọc thay vì người gõ/dán).

## 2. Vì sao chọn hướng này

| Tiêu chí | Hiện tại (dán tay) | Đề xuất (camera + jsQR) |
|---|---|---|
| Thao tác của khách | Phải tự bấm "Sao chép", đưa chuỗi cho nhân viên | Chỉ cần đưa điện thoại ra trước camera |
| Giống nghiệp vụ thật đến đâu | Không — không đầu đọc AFC thật nào cần người gõ tay chuỗi mã hoá | Có — camera + giải mã ảnh chính là cách một đầu đọc quang học hoạt động |
| Đổi gì ở backend | — | Không đổi gì (vẫn `POST /taps` như cũ) |
| Rủi ro kỹ thuật | Không có | Cần xin quyền camera trình duyệt; cần đủ sáng, khoảng cách hợp lý |
| Có đúng ý tưởng gốc của tài liệu kiến trúc không | Không (tài liệu gọi đây là "phương án dự phòng khi camera hỏng") | Có — đúng ý tưởng gốc tại `docs/specs/architecture/02-cong-nghe-va-demo.md:78` |

Thư viện chọn: **jsQR** (thuần JS, ~30KB, không phụ thuộc gì thêm) — đã so với `html5-qrcode` (nặng hơn, tự vẽ UI, khó khớp `unipass-design-system`) và `BarcodeDetector` gốc trình duyệt (Safari/Firefox chưa hỗ trợ, rủi ro nếu buổi bảo vệ dùng trình duyệt khác Chrome).

## 3. Những gì sẽ thay đổi trong code (mô tả, chưa code)

Chỉ đổi ở **frontend**, trong `GateTapPanel.tsx` (`frontend/src/features/gate/components/GateTapPanel.tsx`):

1. Thêm nút "Bật camera quét QR" → `navigator.mediaDevices.getUserMedia({ video: true })`, vẽ stream vào `<video>` ẩn + `<canvas>` để lấy từng khung hình.
2. Mỗi khung hình gọi `jsQR(imageData.data, width, height)`. Khi giải mã được chuỗi khớp định dạng `UP1.*`, tự điền vào state `qrCode` hiện có (dòng 36–40 hiện tại) và gọi `processTap(...)` như cũ.
3. **Giữ nguyên ô dán tay làm phương án dự phòng** khi camera hỏng/không xin được quyền — đúng tinh thần gốc của tài liệu kiến trúc.
4. Thêm `jsQR` vào `frontend/package.json`.

Backend, `TapController`/`TapServiceImpl`, `TapRequest`/`TapResponse`: **không đổi gì**.

## 4. Việc cần làm trước khi code (theo quy trình 5 bước của dự án)

- Đây là thay đổi hành vi màn hình `/gate` đã code ở UNI-100 (module Đo, Bảo phụ trách) — cần Bảo xác nhận trước khi mở Jira task, theo bảng Owners trong `CLAUDE.md`.
- `getUserMedia` chỉ chạy trên HTTPS hoặc `localhost` ("secure context"). Vì demo chạy `npm run dev` trên máy local và `/gate` mở ngay trên laptop đóng vai gate, truy cập qua `http://localhost:3000/gate` là đủ điều kiện, không cần cấu hình HTTPS thêm.
- Cần đèn đủ sáng và khoảng cách điện thoại–camera hợp lý (giới hạn vật lý chung của mọi máy quét QR quang học, đã ghi trong `docs/specs/architecture/02-cong-nghe-va-demo.md:93`).
- **Máy demo (Windows):** không cần laptop đặc biệt — bất kỳ laptop Windows nào có webcam (kể cả webcam tích hợp sẵn) đều chạy được, vì `jsQR` chỉ cần `getUserMedia` + `<canvas>`, có sẵn trên Chrome/Edge/Firefox bản mới (không kén trình duyệt như phương án `BarcodeDetector`, vốn Firefox chưa hỗ trợ). Cần: (1) mở `/gate` qua `http://localhost:3000` ngay trên máy đó (không qua IP LAN, để đạt "secure context"); (2) bật quyền camera ở Windows Settings → Privacy & security → Camera cho đúng trình duyệt.
- Chưa có Jira key cho việc này. Khi sẵn sàng, gọi `UniBot <jira-key> thay ô dán QR tại /gate bằng quét camera jsQR` để chạy đúng quy trình 5 bước (phân tích → plan → code → review → bàn giao).

---

## Phụ lục A — Cơ chế hiện tại (trước khi đổi), có trích dẫn nguồn

### A.1. Sequence diagram hiện tại (dán tay)

```mermaid
sequenceDiagram
    participant KH as Khách (tab/điện thoại A)
    participant Card as FE /card (MyCardPanel)
    participant NV as Nhân viên gate (tab/máy B)
    participant Gate as FE /gate (GateTapPanel)
    participant API as Backend: POST /taps
    participant FM as FareMediumService
    participant Ride as TapService + Ví/Vé

    KH->>Card: Mở trang Thẻ của tôi
    Card->>API: GET /fare-media/{id}/qr (tự gọi lại mỗi 28s)
    API-->>Card: qrCode = "UP1.<id>.<thời điểm ký>.<chữ ký>"
    Card-->>KH: Hiển thị ảnh QR + nút "Sao chép mã cho cổng"
    KH->>NV: Bấm "Sao chép", đưa chuỗi cho nhân viên
    NV->>Gate: Dán chuỗi QR vào ô Input.TextArea
    NV->>Gate: Chọn tuyến/điểm dừng/chiều/thiết bị, bấm "Gửi quẹt"
    Gate->>API: POST /taps {deviceId, deviceSeq, qrCode, routeId, stopId, direction}
    API->>FM: findByQr(qrCode) — verify chữ ký Ed25519 + còn hạn 30s
    FM-->>API: fareMediumId, transitAccountId, loại thẻ
    API->>Ride: tapIn/tapOut — quyết định miễn phí/vé tháng/ví, HOLD/RELEASE tiền
    Ride-->>API: allowed, resultCode, rideId, fareAmountVnd, balanceVnd
    API-->>Gate: TapResponse
    Gate-->>NV: Hiển thị "Cho đi" / "Từ chối" + lý do
```

### A.2. Sinh QR (phía khách) — trang `/card`

- Route: `frontend/src/app/(dashboard)/card/page.tsx` → render `MyCardPanel`.
- `frontend/src/features/card/components/MyCardPanel.tsx`:
  - Dòng 12: `QR_REFRESH_MS = 28_000` — tự gọi lại API lấy QR mới mỗi 28 giây.
  - Dòng 91–114: `useEffect` + `setInterval` gọi `fetchCurrentQr(activeMediumId)`.
  - Dòng 205–230: vẽ `<QRCode value={qr.qrCode} .../>` (Ant Design, chỉ vẽ ảnh từ chuỗi có sẵn) + nút "Sao chép mã cho cổng" (`navigator.clipboard.writeText`).
  - Dòng 173: phụ đề "Mã QR đổi mỗi 30 giây. Dùng tại cổng soát vé (nhân viên quẹt hộ)."
- Backend sinh chuỗi QR: `FareMediumServiceImpl.issueQr` (`server/.../service/impl/FareMediumServiceImpl.java:144-162`) ký Ed25519, build chuỗi `UP1.<FareMediumId>.<thời điểm>.<chữ ký>` (`QrCodeFormat.build`, `.../calculator/QrCodeFormat.java:28-30`). Hạn 30 giây: `QrFreshness.VALID_SECONDS` (`.../calculator/QrFreshness.java:9`).
- Endpoint public: `GET /fare-media/{fareMediumId}/qr` → `FareMediumController.currentQr` (`.../controller/FareMediumController.java:82-85`).
- Khoá ký private key nằm trên server (`FARE_MEDIUM_QR_SIGNING_KEY`), không lộ ra FE.

### A.3. "Thiết bị gate" giả lập — trang `/gate`

- Route: `frontend/src/app/(dashboard)/gate/page.tsx` (yêu cầu nhân viên đã đăng nhập).
- `GateContextForm.tsx`: chọn `routeId`, `stopId`, `direction`, `deviceId` (thiết bị AFC đã seed sẵn trong DB).
- `GateTapPanel.tsx`:
  - Dòng 70–76: `<Input.TextArea>` placeholder "Dán mã QR từ màn Thẻ của tôi".
  - Dòng 25–26: state `deviceSeq` tự tăng, giả lập số thứ tự quẹt chống trùng (khớp ràng buộc `UX (DeviceId, DeviceSeq, BusinessDate)` ở `tblTapEvent`, `docs/database/07-afc-events-rides.md:127`).
  - Dòng 36–40: gọi `processTap(...)` → `tapService.ts` → `POST /taps`.
  - Dòng 89–119: hiển thị "Quẹt thành công"/"Quẹt bị từ chối" kèm `rideId`, `fareAmountVnd`, `balanceVnd`.
- Quyền gọi API: chỉ nhân viên có quyền `GATE:TAP` (role `OPERATOR_STAFF`).

### A.4. Backend xử lý một lần quẹt

- `TapController.processTap` (`server/.../controller/TapController.java:30-44`): `@PreAuthorize("hasAuthority('GATE:TAP')")`.
- `TapServiceImpl.processTap` (`server/.../service/impl/TapServiceImpl.java:87-123`):
  1. Idempotency theo `(deviceId, deviceSeq, businessDate)` (dòng 96–100).
  2. Validate thiết bị/tuyến/điểm dừng.
  3. `FareMediumService.findByQr(qrCode)` (`FareMediumServiceImpl.java:166-188`): verify chữ ký + hạn 30s → tra `tblFareMedium` → trả tài khoản + loại thẻ.
  4. `TapType.IN`: xác định miễn phí Ring 1 / vé tháng / ví (`RideWalletService.holdFare` — FARE_HOLD), ghi `tblTapEvent` + `tblRide` (`OPEN`).
  5. `TapType.OUT`: tìm `ride` `OPEN` cùng thẻ, gọi `RideWalletService.releaseFare` (FARE_RELEASE) nếu là ví, đóng `ride` (`COMPLETED`).
  6. Kiểm tra gian lận "di chuyển bất khả thi" (`FraudTravelAlertService.checkAfterTap`).
- Trả `TapResponse`: `allowed`, `resultCode`, `denyReason`, `rideId`, `fareAmountVnd`, `balanceVnd`.

### A.5. Điểm lệch giữa tài liệu kiến trúc ban đầu và code thật

`docs/specs/architecture/02-cong-nghe-va-demo.md` mô tả kịch bản demo lúc đầu:

- Dòng 73: "Trang cổng xác thực bằng token thiết bị, không đăng nhập bằng tài khoản."
- Dòng 78: "Máy tính mở trang «Cổng soát vé»... Camera laptop nhìn vào điện thoại."
- Dòng 93: "...Nếu phòng làm camera lỗi, trang cổng có một ô dán đúng chuỗi đang hiện dưới QR... **Chỉ dùng khi camera hỏng trong buổi bảo vệ.**"

Khi vào task thật (UNI-100), nhóm chốt lại khác đi, ghi trong `.vibe/UNI-100/SPECS.md`:

- Dòng 112, câu hỏi Q5 "Auth API quẹt" → **Answer = (a) Chỉ staff đã login**, không dùng token thiết bị riêng.
- Dòng 70, mục F.23: dùng luôn "ô dán chuỗi QR (demo §4, ô camera fallback)" làm phương án chính thức, không code phần camera thật.

`REVIEW.md` (`.vibe/UNI-100/REVIEW.md:14`) từng phát hiện lỗ hổng: `TapController` ban đầu chỉ yêu cầu `isAuthenticated()` (cho cả tài khoản khách gọi được `/taps`), sau vá lại thành yêu cầu `GATE:TAP` (`V25__gate_tap_permission.sql`).

### A.6. Cách demo bằng tay hiện tại (trước khi đổi sang camera)

1. Đăng nhập tài khoản khách ở tab/thiết bị A, vào `/card`, kích hoạt thẻ `APP_QR`.
2. Bấm "Sao chép mã cho cổng" trong vòng 30 giây.
3. Đăng nhập tài khoản nhân viên (quyền `GATE:TAP`) ở tab/thiết bị B, vào `/gate`.
4. Chọn tuyến, điểm dừng, chiều, thiết bị AFC.
5. Dán chuỗi QR, bấm "Gửi quẹt".
6. Xem kết quả "Cho đi"/"Từ chối" trên `/gate`.

## Phụ lục B — Vì sao phải chọn riêng "thiết bị AFC" dù dữ liệu đã có (vấn đề liên quan, chưa sửa)

- Schema `tblAfcDevice` (`docs/database/02-organization-network.md:213-226`) có cột `StopId` HOẶC `VehicleId`, ràng buộc `CK (num_nonnulls(StopId, VehicleId) <= 1)` — mỗi thiết bị chỉ gắn 1 nơi.
- Seed demo (`server/src/main/java/vn/unipass/database/NetworkDemoSeeder.java:161-173`) gắn mỗi thiết bị đúng 1 Stop cố định (1-1).
- Nhưng `GateContextForm.tsx:50` tải `routes`, `stops`, `devices` độc lập và song song (`Promise.all(...)`), bắt chọn cả 3 dù chọn Stop là đủ suy ra Device.
- API `GET /afc-devices` (`NetworkCatalogController.java:70-78`) không nhận `stopId` để lọc.

**Đề xuất (chưa code, cần Bảo xác nhận riêng, độc lập với việc đổi sang camera):**
1. Thêm `GET /afc-devices?stopId=...`.
2. Chọn Route → Stop xong: nếu chỉ khớp đúng 1 thiết bị thì tự gán, chỉ hiện dropdown khi ga có nhiều thiết bị.
3. Thiết bị trên xe buýt (`VehicleId`) vẫn chọn thủ công nhưng lọc theo tuyến hiện tại của xe.

## Phụ lục C — Phần chưa tìm thấy nguồn / ngoài phạm vi

- Không tìm thấy bảng hay tài liệu riêng mô tả "thiết bị AFC ảo" như một khái niệm domain — thiết bị chỉ là bản ghi trong bảng thiết bị AFC (seed data).
- `tblAfcRawEvent` (staging tín hiệu thô từ thiết bị AFC thật, `docs/database/07-afc-events-rides.md:81-100`) nằm ngoài phạm vi P0/UNI-100 — demo hiện tại đi thẳng vào `tblTapEvent` đã chuẩn hoá.
- Chưa có file `docs/overview/` riêng cho UNI-100 mô tả lại luồng này dưới dạng thesis — nội dung đầy đủ nhất hiện nằm ở `.vibe/UNI-100/SPECS.md`, `PLAN.md`, `REVIEW.md`.
