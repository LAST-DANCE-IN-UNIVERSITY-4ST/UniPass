# REVIEW-2 — UNI-100 (vòng 2, chốt 3/3 — 2026-11-03)

Skill: `unipass-review` + `auto-review-round2` + human fix list + Answer R2/R3.

Đã đọc lại: `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`; mã sau fix (`Ring1WaiverCalculator`, `TapServiceImpl`, `TapController` `GATE:TAP`, `FraudAlertController`, `PassengerProfileServiceImpl`, `EntitlementDerivationServiceImpl`, `EntitlementCatalogSeeder`, `NetworkCatalogMapper`, `V23`–`V25`); `docs/api/do.md` sau `export-openapi.mjs`; overview chương 3.

**Tổng điểm:** **3/3**

---

## Ba tiêu chí

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Blocker/Major `REVIEW.md` đã sửa hoặc có Answer người | **Đạt** | S1–S7 đã vá. **R2** → `GATE:TAP` + `@PreAuthorize` (`V25`, F6). **R3** → demo không bắt buộc job `EXIT_INFERRED` (F4 designed/not built; ghi `07` §7). F2/F3: oracle T4 calculator + T7 empty-window chấp nhận phạm vi demo (approve 4). |
| 2 | Behavior SPECS ↔ mã ↔ TEST Đạt | **Đạt** | T1–T2, T4–T8, U1–U2, S1 **Đạt**. **T3** Đạt (demo thủ công vé tháng — human đóng REVIEW-2 2026-11-03). Tourist Ring1: Q9 a + V24 + U1. |
| 3 | overview / SPECS §6 / `docs/api` khớp mã | **Đạt** | `docs/api/do.md` có `POST /taps`, `GET /fraud-alerts`, `PATCH /passengers/me/profile`. SPECS §6 + overview ch.3 cập nhật; `EXIT_INFERRED` ghi rõ out-of-build demo. |

---

## Nhật ký fix security (S1–S7) — giữ từ bản trước

| # | Lỗi | Mức | Trạng thái | Cách xử lý |
|---|---|---|---|---|
| S1 | Ring1 thiếu loại trừ buýt du lịch | Critical | **Đã fix (Q9 a)** | `RouteKind=BUS_TOURIST` (`V24`); `!touristRoute` |
| S2 | Race double-hold | Critical | **Đã fix** | `FOR UPDATE` + `UX_tblRide_OneOpenPerMedium` (`V23`) |
| S3 | Fraud API lộ | Critical | **Đã fix** | `FRAUD:VIEW` + paging |
| S4 | Tự khai DOB → FREE_ELDERLY | Critical | **Đã fix** | Lock DOB; AUTO_DOB cần EKYC/COUNTER |
| S5 | `RequiresEvidence` false | Major | **Đã fix** | Seeder + V23 update |
| S6 | NetworkCatalog `.builder()` tay | Major | **Đã fix** | `NetworkCatalogMapper` |
| S7 | ShareRatio tổng ≠ 1 | Major | **Đã fix** | Trigger deferred (`V23`) |

---

## Đóng CRITICAL còn mở (2026-11-03)

| # | Mức | Câu hỏi | Trả lời |
|---|---|---|---|
| R2 | CRITICAL | `POST /taps`: staff/gate hay mọi authenticated? | **Staff only** — khớp Q5 **a**. Authority `GATE:TAP` gán `OPERATOR_STAFF` (`V25`); `@PreAuthorize("hasAuthority('GATE:TAP')")`. Passenger → 403. |
| R3 | CRITICAL | Demo có bắt buộc job `EXIT_INFERRED` không? | **Không** trong UNI-100 demo. Giữ enum/status + quy tắc `07` §6; job **thiết kế, chưa code** (nhật ký `07` §7). Hold không release khi quên xuống vẫn đúng khi job sau này chạy. |
| Q9 | — | Buýt du lịch | **a** `BUS_TOURIST` (`V24`) |

---

## Tóm tắt

Security S1–S7 + R2 (`GATE:TAP`) đã vào mã. R3/`EXIT_INFERRED` đóng bằng Answer (out-of-build demo). API docs đã export. **REVIEW-2: 3/3.**
