# Tests: UNI-101

Status: `APPROVED` (bước 4 — Result qua `test-report.mjs`)

Cases from `.vibe/UNI-101/SPECS.md` + Answers. Leave Result empty until step 4 (`scripts/test-report.mjs`).

## Generated cases

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q4 b; §1.6 | screen | Staff có `context`; mặc định | Hiện vùng camera (nút/preview quét); **không** hiện ô «Mã QR hành khách» | Đạt | GateTapPanel T1 defaults to camera scan; paste field hidden | 04/11/2026 62ab53b |
| T2 | Q2 a; §1.5 | screen | Mock scanner trả `UP1.…`; `POST /taps` OK | Một lần `POST /taps` với `qrCode` đó; hiện kết quả (vd. mã chuyến) | Đạt | GateTapPanel T2 U2 camera scan posts /taps and shows ride id | 04/11/2026 62ab53b |
| T3 | Q4 b | screen | Bấm «Dán mã» → dán chuỗi → «Gửi quẹt» | `POST /taps` với chuỗi dán; vẫn hoạt động như UNI-100 | Đạt | GateTapPanel T3 paste mode still submits manually | 04/11/2026 62ab53b |
| T4 | Q3 a (+ in-flight) | screen | Mock scanner fire 2 lần khi lần 1 còn in-flight | Chỉ **một** `POST /taps` (chống kép lúc đang gửi; cooldown 700ms kiểm bằng U1 hằng số) | Đạt | GateTapPanel T4 double scan while in flight posts only once | 04/11/2026 62ab53b |
| T5 | Q4 b | screen | Mock scanner báo lỗi camera | Tự chuyển sang ô dán («Mã QR hành khách» hiện) | Đạt | GateTapPanel T5 camera error switches to paste mode | 04/11/2026 62ab53b |

## Unit behaviors

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q3 a | `SCAN_COOLDOWN_MS` export/const | Đọc hằng | Giá trị đúng `700` | Answer Q3 `N=700ms` | Hard-code sai / đổi cooldown không theo spec |
| U2 | Q2 a | Panel có context; scanner gọi `onScan` | Decode một chuỗi | Gọi `processTap` / fake API một lần với chuỗi đó | Q2 a | Chỉ điền ô mà không gửi |

## Unit-test run

| File | Command | Result | Note |
|---|---|---|---|
| `frontend/tests/components/gate/GateTapPanel.test.tsx` | `cd frontend && npm run test -- tests/components/gate/GateTapPanel.test.tsx` (Node 24.13) | Đạt — 6/6 | U1 + T1–T5 (U2 gộp T2; T5 = Q4 b camera error → paste) |
