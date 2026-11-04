# TEST — UNI-71

Expected từ SPECS Q1 a / UNI-59 list APIs. Không số tiền.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q1 a | screen | Mở GateContextForm; fake GET 3 list | Có 4 Select: tuyến, điểm, chiều, thiết bị | Đạt | GateContextForm T1 shows four selects for route stop direction device | 02/11/2026 56afc5f |
| T2 | Q1 a | screen | Fake routes BUS_01 + METRO_2A | Options hiện mã/tên từ API | Đạt | GateContextForm T2 route options show BUS_01 and METRO_2A from API | 02/11/2026 56afc5f |
| T3 | Q1 a | screen | Chọn đủ 4 trường | Hiện tóm tắt chọn (route/stop/direction/device); không gọi POST quẹt | Đạt | GateContextForm T3 selecting all four fields shows a summary and U3 does not POST taps or rides | 02/11/2026 56afc5f |
| T4 | Q2 c | screen | Form sau khi chọn | Không có nút «Quẹt» / «Cho đi» ghi tap | Đạt | GateContextForm T4 has no tap or admit action button | 02/11/2026 56afc5f |
| T5 | Q1 a | screen | GET `/routes` lỗi mạng | Hiện thông báo lỗi kết nối (i18n) | Đạt | GateContextForm T5 network failure shows load error | 02/11/2026 56afc5f |
| T6 | Q5 b | screen | Viewport hẹp (Vitest/CSS) | Form vẫn render (không crash); các Select dùng được | Đạt | GateContextForm T6 narrow layout still renders the four selects | 02/11/2026 56afc5f |
| T7 | Q6 a | screen | Playwright: staff vào `/gate` (khi env cho phép) | Thấy tiêu đề cổng + form chọn ngữ cảnh | Đạt | e2e/gate-context.spec.ts#T7 /gate shows title and four context selects for staff | 02/11/2026 56afc5f |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q1 a | Options route API | mapSelectLabel | Hiện `routeCode` + tên | UNI-59 DTO | Chỉ id thô |
| U2 | direction | BOARD/ALIGHT | label i18n | Lên / Xuống (vi) | demo §4 chiều | Sai nghĩa |
| U3 | Q2 c | Component mounted | inspect actions | Không fetch path chứa `/taps` hay `/rides` | Q2 c | Gọi sớm API chưa có |

## Unit-test run

| Command | Result |
|---|---|
| `cd frontend && npm run test -- tests/components/gate --pool=threads` | Đạt — U1–U2 (`direction.test.ts`); U3 gắn T3 (không POST `/taps`\|`/rides`) |
| `cd frontend && npx playwright test e2e/gate-context.spec.ts` | Đạt — T7 (baseURL `localhost:3000`) |
