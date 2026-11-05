# REVIEW — UNI-101 (round 1)

Đã đọc: `.vibe/UNI-101/SPECS.md`, `PLAN.md`, `TEST.md`; `docs/overview/chuong-{1,2,3}-*/bao/uni-101-gate-camera-qr.md`; `frontend/src/features/gate/components/GateTapPanel.tsx`, `QrCameraScanner.tsx`; `frontend/package.json`; `frontend/tests/components/gate/GateTapPanel.test.tsx`.

## Verdict

`KHỚP SPEC`

## Câu hỏi cho người

Không có. Answers Q1–Q6 đã chốt (jsQR, auto `processTap`, cooldown 700ms, ô dán ẩn mặc định, không lọc device, Vitest only); task FE-only không mở nhánh CRITICAL tiền / auth / schema chưa trả lời.

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| — | — | Không có | — | — | — | — |

## Phát hiện

| # | Loại | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Mã | Minor | Xác nhận | `GateTapPanel.tsx:89-94` không truyền `onCameraError`; `QrCameraScanner.tsx:16-17,124-133` có callback nhưng parent bỏ qua | SPECS Q4 **b** (`.vibe/UNI-101/SPECS.md:53`); PLAN «hiện ô dán khi lỗi camera hoặc nút» (`.vibe/UNI-101/PLAN.md:15`) | `getUserMedia` từ chối → Alert trong scanner; ô dán **không** tự hiện — staff phải bấm «Dán mã». Fallback vẫn tới được; thiếu nhánh «khi camera lỗi» tự mở paste | Trong `GateTapPanel`, truyền `onCameraError` → `setInputMode("paste")` khi `message != null` |
| F2 | Tài liệu | Minor | Xác nhận | `TEST.md:14` Expected «2 lần … &lt;700ms»; `GateTapPanel.test.tsx:116-148` (T4) chỉ double-click khi `fetch` treo → chặn bằng `inFlightRef` (`GateTapPanel.tsx:42-43`); mock scanner (`GateTapPanel.test.tsx:8-24`) không mô phỏng cooldown | SPECS Q3 **a** N=700ms (`.vibe/UNI-101/SPECS.md:52`); U1 chỉ `expect(SCAN_COOLDOWN_MS).toBe(700)` (`GateTapPanel.test.tsx:63-66`); logic thật `QrCameraScanner.tsx:85-88` | Result T4 Đạt cho chống spam **in-flight**, không chứng minh hai decode cách &lt;700ms chỉ một lần `onScan` | Sửa Expected/bằng chứng T4 cho khớp in-flight **hoặc** thêm ca Vitest `QrCameraScanner` (fake timers) fire 2 decode &lt;700ms → một `onScan` |

Không có Blocker / Major / CRITICAL mở. T1–T4 Result Đạt (`.vibe/UNI-101/TEST.md:11-14`); unit run 5/5, U1 + U2 (gộp T2) có bằng chứng (`.vibe/UNI-101/TEST.md:27`).

### Trace nhanh (nhóm A)

| Spec / Answer | Mã | Ca |
|---|---|---|
| Q1 a jsQR | `package.json:22` `jsqr`; `QrCameraScanner.tsx:5,82` | (thư viện; mock ở test) |
| Q2 a auto `processTap` | `GateTapPanel.tsx:74-78,40-53` | T2 / U2 |
| Q3 a cooldown 700ms | `QrCameraScanner.tsx:8-9,86-88` | U1 (+ F2) |
| Q4 b camera mặc định, paste ẩn | `GateTapPanel.tsx:28,89-117` | T1, T3 (+ F1) |
| Q5 a không lọc device | Không đụng `GateContextForm` / catalog | — |
| Q6 a Vitest | `GateTapPanel.test.tsx` | Unit-test run Đạt |
| §1.5 `POST /taps` giữ | `processTap({… qrCode })` `GateTapPanel.tsx:49-53` | T2, T3 |
| Không tính cước FE §1.7 | Chỉ hiện `fareAmountVnd` từ API `GateTapPanel.tsx:144-147` | — |

## Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | QR hết hạn (~30s) trong lúc camera còn nhìn cùng khung | SPECS §1.4 nêu hạn QR; không mô tả UX sau `POST` từ chối hết hạn | Sau deny/error từ BE: giữ camera, hiện rõ «QR hết hạn — làm mới trên /card»; không đổi cooldown | S | Có |
| P2 | `facingMode: environment` trên laptop thường dùng webcam trước | SPECS/demo §4 «camera laptop» | Cho phép `user` ideal hoặc không ép facingMode trên desktop | S | Có |
| P3 | Không có ca Vitest cho `QrCameraScanner` thật (jsQR + rAF) | Q6 a cho phép mock scanner | Thêm file test scanner: mock `getUserMedia` + stub `jsQR` + fake timers cho cooldown | M | Có |
| P4 | Sau quẹt thành công, cùng QR còn trong khung sẽ gửi lại sau 700ms (deviceSeq++) | Q3 chỉ chốt cooldown, không chốt «một QR / một lượt người» | Tuỳ demo: thêm «cùng chuỗi → bỏ qua đến khi chuỗi đổi» hoặc nút tạm dừng quét | S | Có (UX) |
| P5 | Staff từ chối quyền camera lần đầu — không có CTA nổi bật cạnh Alert | Q4 b; demo §4 ô dán khi camera lỗi | Nút primary «Dùng ô dán» ngay trong Alert lỗi camera (cùng F1) | S | Có |

## Cập nhật docs

Người làm: `auto-review-docs`, 2026-11-04, sau UniBot vá F1 và chỉnh Expected T4 (F2). Đọc lại `GateTapPanel.tsx` (`onCameraError` → `setInputMode("paste")`), `TEST.md` T4, ba trang overview, `SPECS.md` §6 trống bước 1.

| # | Loại | File đã sửa / lý do không sửa |
|---|---|---|
| F1 | Mã (đã sửa) | `docs/overview/chuong-1-co-so/bao/uni-101-gate-camera-qr.md` §1.2; `chuong-2-.../uni-101-gate-camera-qr.md` §2.1–2.3; `chuong-3-.../uni-101-gate-camera-qr.md` §3.3, §3.5 — ghi rõ lỗi camera → tự chuyển paste qua `onCameraError` |
| F2 | Tài liệu (đã sửa trước) | `TEST.md` T4 Expected đã khớp in-flight + U1 — **không** sửa lại Expected; chỉ đồng bộ mô tả T4 ở `chuong-3` §3.4 |
| — | SPECS §6 | `.vibe/UNI-101/SPECS.md` §6 → `KHỚP SPEC`, bảng trace đầy đủ + 6.1/6.2/6.3; chép bảng đối chiếu sang `chuong-3` |
| — | `docs/api/` | Không sửa — không endpoint đổi (`PLAN.md` §4) |
| — | `00-muc-luc.md` | Không sửa — dòng UNI-101 đã `Sẵn sàng dán` |
| P1–P5 | Đề xuất | Không đổi docs — chưa thành task |
