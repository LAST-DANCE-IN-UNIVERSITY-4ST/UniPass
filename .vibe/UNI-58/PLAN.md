# PLAN — UNI-58 Bảo-00: Chốt câu hỏi và hợp đồng liên module

Spec: `.vibe/UNI-58/SPECS.md` (APPROVED, `approve 1` 2026-10-30)
Framework: **documentation only** — không Spring / Next / FastAPI production code trong task này.
Mode: UniBot `auto` (sau approve 1 chạy bước 2→4; dừng ở approve 4).

## 1. Mục tiêu

Ghi mọi Answer đã chốt vào tài liệu nguồn và hợp đồng liên module. Không migration, không Java/FE. Migration `tblRouteOperator` (Q1 a) **chỉ ghi phạm vi P0 + nhật ký**; code/migration để task mạng sau.

## 2. Quyết định đã khóa (từ Answer)

| Id | Quyết định |
|---|---|
| Q1 | **(a)** Thêm `tblRouteOperator` vào P0 (migration + seed ở task mạng sau) |
| Q2 | **(a)** Giữ `distanceMetres` / `distanceToTerminalMetres` theo `routeVariantId`+`SeqNo`; thêm trên cùng `NetworkQuery`: `zoneCode(int stopId)`, `operatorOrganizationId(int routeId, LocalDate onDate)` |
| Q3 | Hold = tạm giữ cước full từ điểm lên đến cuối tuyến (terminal biến thể); không tap-out thì không release |
| Q4 | (1) `DistanceM`/`FareWeightMilli` khi `EXIT_INFERRED` ví = cự ly hold (lên→terminal). (2) **(c)** Demo không suy luận quên xuống cho vé tháng. (3) Miễn phí / RING1 **giống (2)** |
| Q5 | **(b)** Không thêm `ZONE_WAIVER`; miễn RING1 = `CoverageType = FREE_ENTITLEMENT` + `FareStatus = WAIVED` |
| Q6 | **(a)** Demo không tiền mặt / không vé lượt quầy (chỉ ví + vé thời gian) |
| Q7 | **(d)** Ngưỡng gian lận chưa gắn số; cấm hard-code; task fraud hỏi lại |
| Q8 | **(a)** Chuyến bắt buộc lưu `FareRuleId` |
| Q9 | **(a)** Chuyến (và tap nếu cần) lưu `RouteVariantId` |
| Q10 | Demo chỉ nhận diện bằng QR app; bỏ quẹt NFC |
| Q11 | Đồng ý: thiết bị/điểm lên demo mặc định ngoài `RING1`; ≥1 điểm `RING1` cho bài miễn |
| Q12 | **(a)** `toSeqNo` trước `fromSeqNo` → lỗi nghiệp vụ |
| Q13 | `RideQuery` tối thiểu: RideId, TapInId, TapOutId, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, RouteId, RouteVariantId, FareRuleId, BaseFareVnd, HeldAmountVnd, PaymentClass (chỉ điện tử), FareStatus, Status, FareWeightMilli, BusinessDate, OrganizationId, DistanceM, ModeId, FareAmountVnd |
| Q14 | Đồng ý: `RideId`+`BusinessDate` ổn định khi gửi lại; Đo sinh lúc tạo `OPEN` |
| Q15 | **(a)** Demo không nhận tap muộn / không grace days |
| Q16 | **(a)** Cohort «vé tháng» free-ticket: designed, not built |

## 3. Files to change (bước 3)

| File | Spec | Việc |
|---|---|---|
| `docs/report/nghiep-vu-thu-va-do.md` §8 | 1.2, Q1–Q14 | Điền Trả lời T1–T9 |
| `docs/report/00-phan-cong.md` mục Điểm cần chốt | 1.2 | Điền Trả lời T1–T8 (+ T9 nếu có) |
| `docs/specs/architecture/03-giao-dien-module.md` | Q2, Q6, Q10, Q13 | Mô tả `NetworkQuery` / `RideQuery` / `FareMedium`; cập nhật Q11 Answer |
| `docs/specs/bao/00-module-do.md` §9 | Q4, Q7, Q15, Q16, Q6 | Điền Q8–Q12 và ngưỡng cảnh báo |
| `docs/specs/bao/srs-07-chuyen-di.md` §5.1 | Q4, Q6, Q8, Q9, Q14 | Điền Q8; ghi snapshot / RideId |
| `docs/specs/bao/srs-02-mang-luoi.md` | Q1, Q2, Q11, Q12 | Ghi P0 RouteOperator; chữ ký NetworkQuery; seed RING1 |
| `docs/specs/bao/srs-10b-canh-bao-gian-lan.md` §5.1 | Q7 | Answer: chưa gắn số, cấm hard-code |
| `docs/database/README.md` §8 | Q4, Q6, Q15, Q16 | Q8, Q9, Q10, Q11 |
| `docs/database/00-danh-gia-va-pham-vi.md` §3 | Q1 | Thêm `tblRouteOperator` vào P0 mạng; cập nhật số bảng |
| `docs/database/02-organization-network.md` | Q1 | Mục nhật ký: đưa `tblRouteOperator` vào P0 (UNI-58) |
| `docs/database/07-afc-events-rides.md` | Q3–Q5, Q8, Q9, Q14 | Sửa B.1 ZONE_WAIVER → cặp Q5; nhật ký; Q8 cự ly; ghi ExitInferred demo TIME_PASS |
| `.vibe/UNI-58/SPECS.md` | — | Status APPROVED; chuẩn hóa Answer; §6 sau verify |
| `.vibe/UNI-58/check-locks.mjs` | TEST | Script kiểm tra chuỗi đã chốt có trong docs (bước 4 mới chạy) |

**Không đụng:** `server/**`, `frontend/**`, migration SQL (trừ ghi phạm vi trong `00`).

## 4. Overview (bước 4, sau khi T/U đạt)

| Chương | Path |
|---|---|
| 1 | `docs/overview/chuong-1-co-so/bao/uni-58-chot-hop-dong.md` |
| 2 | `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-58-chot-hop-dong.md` |
| 3 | `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-58-chot-hop-dong.md` |

Cập nhật `docs/overview/00-muc-luc.md`.

## 5. API docs

Không có endpoint mới — bỏ qua `unipass-api-docs`.

## 6. Tests

| Loại | File | Lệnh |
|---|---|---|
| Generated (T) | `.vibe/UNI-58/check-locks.mjs` (tạo bước 4) | `node .vibe/UNI-58/check-locks.mjs` |
| Unit (U) | Cùng script, assert từng khóa Answer | Cùng lệnh |

Không Maven / Vitest.

## 7. Schema change log (Q1, Q5)

- `02`: `tblRouteOperator` từ giấy → P0 (giữ bảng, không drop).
- `07`: không thêm `ZONE_WAIVER`; B.1 dùng `FREE_ENTITLEMENT` + `WAIVED` (Q5). Ghi nhật ký trong `07`.
