# TEST — UNI-58

Spec: `.vibe/UNI-58/SPECS.md` APPROVED. Kind: kiểm tra tài liệu đã nhận Answer (không phải runtime fare).

## Generated cases

| Id | Spec | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | Q2 / PLAN §2 | function | Đọc `03-giao-dien-module.md` NetworkQuery | Có `distanceMetres`/`distanceToTerminalMetres` (SeqNo) và `zoneCode` / `operatorOrganizationId` | Đạt |
| T2 | Q1 | function | Đọc `00-danh-gia-va-pham-vi.md` §3 mạng | Có `tblRouteOperator` trong cột P0 | Đạt |
| T3 | Q5 | function | Đọc `07-afc-events-rides.md` mục B.1 | Không dùng `ZONE_WAIVER` làm CoverageType; RING1 = `FREE_ENTITLEMENT` + `WAIVED` | Đạt |
| T4 | Q4 | function | Đọc `README.md` Q8 và srs-07 Q8 | Vé tháng: demo không suy luận quên xuống (Q4-2c); ví EXIT_INFERRED = cự ly hold | Đạt |
| T5 | Q6 | function | Đọc `03` Q11 và `README` Q11 | Tiền mặt / vé lượt quầy: không trong demo | Đạt |
| T6 | Q7 | function | Đọc srs-10b §5.1 | Chưa gắn số; cấm hard-code | Đạt |
| T7 | Q8–Q9 | function | Đọc nghiep-vu T2/T3 hoặc srs-07 | Có lưu `FareRuleId` và `RouteVariantId` | Đạt |
| T8 | Q10–Q11 | function | Đọc nghiep-vu T4/T6 | Demo chỉ QR; thiết bị mặc định ngoài RING1 | Đạt |
| T9 | Q12–Q14 | function | Đọc nghiep-vu T7/T9 và 03 RideQuery | Seq ngược = lỗi; RideId do Đo; RideQuery liệt kê trường Q13 | Đạt |
| T10 | Q15–Q16 | function | Đọc README Q9/Q10 và module Đo §9 | Không grace days demo; cohort free-ticket not built | Đạt |

Lệnh: `node .vibe/UNI-58/check-locks.mjs`  
Chạy 2026-10-30: `ok 15/15`.

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches | Result |
|---|---|---|---|---|---|---|---|
| U1 | Q2 a | Hợp đồng đã cập nhật | Đọc mô tả NetworkQuery | Hai hàm SeqNo còn; thêm zone + operator | SPECS Q2 Answer a + PLAN §2 | Đổi StopId phá Thu | Đạt |
| U2 | Q5 b | Enum CoverageType | Đọc B.1 miễn RING1 | Cặp FREE_ENTITLEMENT + WAIVED | SPECS Q5 | Thêm ZONE_WAIVER lệch cột | Đạt |
| U3 | Q4 2c | Vé TIME_PASS quên xuống | Đọc Q8 đã trả lời | Không TERMINAL_DEFAULT trong demo vé tháng | SPECS Q4 | Suy luận b phình DTi | Đạt |
| U4 | Q1 a | Phạm vi P0 | Đọc 00 §3 | tblRouteOperator trong P0 mạng | SPECS Q1 | Snapshot org không nguồn | Đạt |
| U5 | Q14 | Gửi lại tap | Đọc T9/UP-RIDE-02 | RideId ổn định; Đo sinh OPEN | SPECS Q14 | Hold kép | Đạt |

## Unit-test run

| Command | Result |
|---|---|
| `node .vibe/UNI-58/check-locks.mjs` | `ok 15/15` (T1–T10 + U1–U5) |
