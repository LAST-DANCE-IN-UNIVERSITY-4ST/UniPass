# TEST — UNI-104

Spec: `.vibe/UNI-104/SPECS.md` APPROVED
Plan: `.vibe/UNI-104/PLAN.md`

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q5 a | screen | Mở `/gate` form (mock catalog) | Không có segmented / nhãn «Một lần quẹt»; có Steps «Quẹt lên» | Đạt | GateContextForm.test.tsx T1 | 2026-11-06 Vitest |
| T2 | Q1 b, Q2 a | screen | Chọn tuyến BUS_01; mock `GET .../stop-sequence` trả S01+S02 | Select điểm chỉ các stop trong sequence; không gọi lọc theo kind toàn bộ `/stops` cho options | Đạt | GateContextForm.test.tsx T2 | 2026-11-06 Vitest |
| T3 | Q3 a, Q4 a | screen | Chọn điểm S01 có device DEMO-01 | Ô device read-only hiện serial; summary có device; không còn Select chọn device | Đạt | GateContextForm.test.tsx T3 | 2026-11-06 Vitest |
| T4 | Q4 a | screen | Chọn điểm không có device ACTIVE | Alert thiếu thiết bị; chưa hiện nút hoàn tất ngữ cảnh tap (context null / cần đủ) | Đạt | GateContextForm.test.tsx T4 | 2026-11-06 Vitest |
| T5 | Q6 a | screen | Chọn route+stop+device rồi đổi tuyến | `stopId` và hiển thị device bị clear | Đạt | GateContextForm.test.tsx T5 | 2026-11-06 Vitest |
| T6 | Q5 a, UNI-100 | screen | Trip: đủ ngữ cảnh bước lên | GateTapPanel nhận context (có thể hiện camera/paste); không POST khi chỉ chọn form | Đạt | GateContextForm.test.tsx T6 | 2026-11-06 Vitest |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches | Result |
|---|---|---|---|---|---|---|---|
| U1 | Q4 a | devices: một ACTIVE `stopId=1` | `pickDeviceForStop(devices, 1)` | Trả device đó | SPECS Q4 a | Gán nhầm stop khác | Đạt |
| U2 | Q4 a | không device `stopId=9` | `pickDeviceForStop(devices, 9)` | `undefined` | SPECS Q4 a | Vẫn gán device lạc | Đạt |
| U3 | Q4 a | hai ACTIVE cùng stop, `deviceId` 5 và 3 | `pickDeviceForStop(..., stop)` | Trả `deviceId === 3` | SPECS Q4 a min id | Lấy id lớn / random | Đạt |
| U4 | Q4 a | device `stopId` khớp nhưng `status !== ACTIVE` | `pickDeviceForStop` | `undefined` | SPECS Q4 a ACTIVE | Nhận FAULTY/RETIRED | Đạt |

## Unit-test run

| Command | Result |
|---|---|
| `cd frontend && npm run test -- tests/components/gate/GateContextForm.test.tsx tests/features/gate/pickDeviceForStop.test.ts` | **11/11 passed** (2026-11-06) |
