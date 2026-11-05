# Spec: UNI-101 — `/gate` quét QR bằng camera (fallback ô dán)

Status: `APPROVED` (`approve 1` 2026-11-04)
Database: không ghi bảng mới; đọc ngữ cảnh mạng / gọi quẹt như UNI-100 (`docs/database/02-organization-network.md`, `07-afc-events-rides.md`)
P0: **yes** (FE demo cổng; không migration; không `tblAfcRawEvent`)
SRS / demo: `docs/specs/bao/00-module-do.md` §6; `docs/specs/architecture/02-cong-nghe-va-demo.md` §4
Đã có: UNI-71 form ngữ cảnh; UNI-100 `GateTapPanel` ô dán + `POST /taps` + `GATE:TAP`
Overview đã đọc: `docs/overview/.../bao/uni-71-*`, `.../bao/uni-100-*` — **chưa** có trang UNI-101

## 1. Behavior (chỉ câu đã có nguồn — phần còn lại = Answer)

1.1 **Màn cổng** (module Đo §6): «Cổng soát vé: chọn tuyến, điểm, chiều; **quét QR**; ô dán chuỗi khi camera lỗi» — người demo, máy tính. Chi tiết theo `02-cong-nghe-va-demo.md` §4.

1.2 **Luồng demo kiến trúc** (`02-cong-nghe-va-demo.md` §4):

- Dòng 78: máy tính mở «Cổng soát vé», chọn tuyến/điểm/chiều; **Camera laptop nhìn vào điện thoại**.
- Dòng 93: camera cần đủ sáng, khoảng cách khoảng một gang tay; nếu camera lỗi thì có **ô dán đúng chuỗi đang hiện dưới QR**; ô này gọi **cùng API quẹt**; **chỉ dùng khi camera hỏng trong buổi bảo vệ**.

1.3 **Hiện trạng sau UNI-100** (`.vibe/UNI-100/SPECS.md` F.23): `/gate` staff đã login dùng **ô dán chuỗi QR** làm phương án chính thức (gọi API quẹt; hiện Cho đi / Từ chối); **chưa** code camera. Auth API quẹt: staff session + `GATE:TAP` (UNI-100 Q5 **a**), không device token public.

1.4 **Sinh QR phía khách** (đã có, không đổi trong task này trừ Answer bảo đổi): `/card` `MyCardPanel` — `QR_REFRESH_MS = 28_000`; chuỗi từ `GET /fare-media/{id}/qr`; định dạng `UP1.<…>` (`QrCodeFormat`); hạn ~30 giây (`QrFreshness`).

1.5 **Gửi quẹt hiện tại** (`GateTapPanel.tsx`): state `qrCode` + `deviceSeq`; `processTap({ ...context, deviceSeq, qrCode })` → `POST /taps`. Backend verify chữ ký + hạn, ghi tap/ride — **hợp đồng API không đổi** trừ Answer bảo đổi.

1.6 **Phạm vi UNI-101** (human hội thoại + ticket): đưa camera quét về đúng vai trò chính trên `/gate`; lấy chuỗi `qrCode` bằng decode khung hình thay vì (hoặc trước khi) dán tay; giữ ô dán làm fallback. Chi tiết thư viện / auto-submit / chống quẹt kép = Answer bên dưới.

1.7 **Không tính cước trên browser** (demo §2; frontend rule; UNI-100 F.22–23).

## 2. Out of scope (trừ khi Answer bắt buộc)

- Đổi `TapController` / `TapServiceImpl` / `TapRequest` / `TapResponse` / quyền `GATE:TAP`.
- Token thiết bị public thay staff login (đã chốt UNI-100 Q5 a; lệch chữ UP-IAM-07 nhưng giữ shell).
- `tblAfcRawEvent` staging (`07` §; ngoài P0 UNI-100).
- Lọc / tự gán `afc-devices` theo `stopId` (phụ lục B hội thoại — task riêng trừ Q về phạm vi).
- Đổi luồng `/card` sinh QR hoặc chu kỳ 30 giây.
- App native, NFC, đầu đọc quang học phần cứng thật.

## 3. Data

| Nguồn | Đọc / ghi | Ghi chú |
|---|---|---|
| `POST /taps` | Gửi `qrCode` + ngữ cảnh cổng (như UNI-100) | Không đổi hợp đồng trừ Answer |
| GET catalog mạng | Như UNI-71/100 | Không đổi trừ Answer mở phụ lục B |
| Bảng P0 | Không migration | FE-only |

## 4. Questions

| Id  | Docs checked                                                                                      | Question                                                                                                                                                                                                                                                                                                                                                                                                          | Answer     |
| --- | ------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------- |
| Q1  | `orchestrator.md` approved libs; `package.json` (chỉ `qrcode.react`); demo §4; human đề xuất jsQR | **CRITICAL — Thư viện / API decode QR.** `jsQR` **chưa** nằm trong danh sách thư viện đã duyệt của orchestrator. Chọn một: **(a)** Duyệt thêm `jsQR` (pure JS, ~30KB) làm decoder; FE tự `getUserMedia` + `<video>`/`<canvas>`. **(b)** Duyệt `html5-qrcode`. **(c)** Chỉ `BarcodeDetector` gốc trình duyệt (không npm; chấp nhận Safari/Firefox có thể thiếu hỗ trợ lúc bảo vệ). **(d)** Khác — nêu tên + lý do. | a          |
| Q2  | demo §4; `GateTapPanel` hiện có nút «Gửi quẹt»                                                    | **Sau khi camera giải mã được chuỗi hợp lệ:** **(a)** Tự điền `qrCode` **và tự gọi** `processTap` (một lần / lần quét thành công). **(b)** Chỉ điền ô (hoặc state) — nhân viên vẫn bấm «Gửi quẹt». **(c)** Khác.                                                                                                                                                                                                  | a          |
| Q3  | `deviceSeq` / UX idempotency; QR đổi 30s                                                          | **Chống quẹt kép khi camera còn nhìn thấy cùng QR:** **(a)** Cooldown N giây sau decode/gửi thành công (nêu N, ví dụ 3). **(b)** Dừng camera sau một lần decode thành công đến khi nhân viên bấm «Quét lại». **(c)** Chỉ dựa idempotency BE `(deviceId, deviceSeq, businessDate)` — FE không chống thêm. **(d)** Khác.                                                                                            | a, N=700ms |
| Q4  | `QrCodeFormat` `UP1.`; demo §4 ô dán                                                              | **Ô dán tay:** **(a)** Giữ nguyên như hiện tại (phương án dự phòng khi camera lỗi / không xin được quyền). **(b)** Ẩn mặc định, chỉ hiện khi camera lỗi hoặc nút «Dùng ô dán». **(c)** Bỏ hẳn ô dán trong UNI-101.                                                                                                                                                                                                | b          |
| Q5  | Hội thoại phụ lục B; `GateContextForm` + `GET /afc-devices`                                       | **Lọc thiết bị theo điểm dừng** (phụ lục B): **(a)** **Ngoài** UNI-101 — chỉ camera/QR. **(b)** Gộp vào UNI-101 (nêu: thêm query `stopId` BE + tự gán device).                                                                                                                                                                                                                                                    | a          |
| Q6  | UNI-100 Q4 a; Playwright skill                                                                    | **Kiểm thử FE trong UNI-101:** **(a)** Vitest component (mock `getUserMedia` / decoder) + **không** thêm Playwright. **(b)** Có thêm Playwright e2e (mô tả cách giả camera). **(c)** Chỉ kiểm thủ công lúc `approve ui` + tsc; không Vitest mới.                                                                                                                                                                  | a          |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Tailwind | Approved stack | `orchestrator.md` | No | approved |
| `qrcode.react` | library (đã có — vẽ QR `/card`) | `frontend/package.json` | No | giữ; không dùng để decode |
| jsQR | library | https://github.com/cozmo/jsQR | Q1 | **approved** (Answer **a**) |
| html5-qrcode | library | https://github.com/mebjas/html5-qrcode | Q1 | rejected (không chọn b) |
| BarcodeDetector | browser API | MDN BarcodeDetector | Q1 | rejected (không chọn c) |
| `getUserMedia` | browser API | secure context (HTTPS/`localhost`) | No | demo local OK theo `02` §5 / human |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q1 a jsQR | `frontend/package.json:22` `jsqr`; `QrCameraScanner.tsx:5,82` | (thư viện; mock ở `GateTapPanel.test.tsx:8-24`) | Đạt (đọc mã) | Đạt |
| Q2 a auto `processTap` | `GateTapPanel.tsx:74-78,40-53` | T2 / U2 | Đạt (đọc mã) | Đạt |
| Q3 a cooldown 700ms | `QrCameraScanner.tsx:8-9,86-88` | U1 (+ T4 in-flight; F2) | Đạt (đọc mã) | Đạt |
| Q4 b camera mặc định; paste khi lỗi/nút | `GateTapPanel.tsx:28,81-83,93-122` (`onCameraError` → paste; F1) | T1, T3, T5 | Đạt (đọc mã; F1 mở lúc review) | Đạt (F1 + T5) |
| Q5 a không lọc device | Không đụng `GateContextForm` / catalog | — | Đạt | Đạt |
| Q6 a Vitest | `GateTapPanel.test.tsx` | Unit-test run | Đạt (có file) | Đạt — 5/5 |
| §1.5 `POST /taps` giữ | `processTap({… qrCode })` `GateTapPanel.tsx:49-53` | T2, T3 | Đạt | Đạt |
| §1.7 không tính cước FE | Chỉ hiện `fareAmountVnd` từ API `GateTapPanel.tsx:144-147` | — | Đạt | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt (FE-only; không layer Spring) | Đạt |
| Logic | Đạt trừ F1 (thiếu `onCameraError` → paste) | Đạt — F1 đã nối callback |
| Ca trong TEST.md | Chưa chạy | Đạt hết T1–T4 |
| Unit test | Chưa chạy | Đạt — 6/6 (U1 + T1–T5; U2 gộp T2) |

Ghi chú: Round 1 `KHỚP SPEC` sau UniBot vá F1; F2 chỉ chỉnh Expected T4 (in-flight + U1 cooldown). Không Blocker/Major mở; Q1–Q6 đã Answer.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| — | — | Không có | — | — | — | Answers Q1–Q6 đã chốt; FE-only không mở CRITICAL tiền/auth/schema |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Minor (Mã) | Đã sửa | `GateTapPanel` thiếu `onCameraError` | Q4 **b** | Camera lỗi không tự mở paste | Truyền `onCameraError` → `setInputMode("paste")` khi `message != null` |
| F2 | Minor (Tài liệu) | Đã sửa | `TEST.md` T4 Expected | Q3 **a** | T4 chứng minh in-flight, không cooldown khung hình | Expected T4: in-flight + U1 hằng 700ms |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | QR hết hạn (~30s) khi camera còn nhìn cùng khung | §1.4; UX sau POST deny hết hạn | Giữ camera; hiện «QR hết hạn — làm mới trên /card» | S | Có |
| P2 | `facingMode: environment` trên laptop webcam trước | demo §4 «camera laptop» | Cho phép `user` / không ép facingMode desktop | S | Có |
| P3 | Không Vitest `QrCameraScanner` thật | Q6 a cho phép mock | Mock `getUserMedia` + stub jsQR + fake timers cooldown | M | Có |
| P4 | Cùng QR còn trong khung gửi lại sau 700ms | Q3 chỉ cooldown | Bỏ qua cùng chuỗi đến khi đổi / nút tạm dừng | S | Có (UX) |
| P5 | Staff từ chối quyền camera — CTA dán kém nổi | Q4 b; demo §4 | Nút primary «Dùng ô dán» trong Alert lỗi | S | Có |
