# REVIEW — UNI-104 (round 1, auto-review)

Đã đọc: `.vibe/UNI-104/SPECS.md`, `PLAN.md`, `TEST.md`; `docs/overview/chuong-{1,2,3}-*/bao/uni-104-gate-context-ux.md`; `docs/database/02-organization-network.md` §4.8/§4.11; `docs/specs/bao/00-module-do.md` §6; mã `frontend/src/features/gate/lib/routeStopFilter.ts`, `GateContextForm.tsx`, `gate/page.tsx`; i18n `vi.json`/`en.json` (gate.*); test `GateContextForm.test.tsx`, `pickDeviceForStop.test.ts`. Result T1–T6 và U1–U4: **Đạt**; Vitest 11/11; `npm run build` OK (theo brief / TEST.md).

## 1. Verdict

`KHỚP SPEC`

## 2. Câu hỏi cho người

Không có. Answers Q1–Q7 đã đủ (b,a,a,a,a,a,a). Task FE-only không đụng tiền / hold-release / phê duyệt / eligibility / idempotency / schema; các CRITICAL trong SPECS (lọc điểm, tự gán AFC) đã có Answer và khớp mã.

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| — | — | Không có | — | — | — | — |

## 3. Phát hiện

Không có Blocker / Major / Minor đã xác nhận.

| # | Mức | Trạng thái | Ai sửa | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| — | — | — | — | — | — | Không có | — |

### Trace nhanh (nhóm A)

| Spec | Mã | Ca | Result |
|---|---|---|---|
| Q1 b mọi tuyến → điểm theo tuyến | `GateContextForm.tsx:98-121` `fetchRouteStopSequence`; options `276-279` | T2 | Đạt |
| Q2 a stop-sequence | `networkCatalogService.ts:21-22`; effect `GateContextForm.tsx:101` | T2 | Đạt |
| Q3 a device read-only | `Input readOnly` `306-313`; hidden `deviceId` `295-297` | T3 | Đạt |
| Q4 a 0 device / min deviceId / ACTIVE | `pickDeviceForStop` `routeStopFilter.ts:11-13`; Alert `319-326`; `complete` cần device `154-158` | T4, U1–U4 | Đạt |
| Q5 a bỏ single | Không Segmented/`workMode`; Steps `214` | T1 | Đạt |
| Q6 a clear device | `handleRouteChange` `84`; `onTapResult` clear `167`; `resetTrip` `75` | T5 | Đạt |
| Q7 a chỉ FE | PLAN §1/§3; không file Spring | — | Đạt |
| §1.7 không tính cước FE | Form chỉ GET catalog + truyền context; `GateTapPanel` hiện `fareAmountVnd` từ API | T6 | Đạt |

### Nhóm kiểm tra (tóm tắt)

| Nhóm | Kết quả |
|---|---|
| A Trace | Đủ câu SPECS ↔ mã ↔ T/U |
| B Locked rules | Không đụng công thức cước / hold / DTi / thẻ ACTIVE |
| C Tiền | Không tính tiền trên FE |
| D Layered | Pure `pickDeviceForStop` + form; không Spring |
| E–H | N/A migration/transaction/API mới |
| I Test | Mọi Result Đạt; oracle U từ Q4 a |
| J Gaps | Chỉ đề xuất bên dưới |

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | T2 chỉ chứng minh bus; Q1 **b** gồm metro | SPECS Q1 b | Thêm 1 ca Vitest: chọn METRO → options = stops của sequence metro (không lẫn stop bus) | S | Có |
| P2 | Q6 clear sau BOARD / `resetTrip` chưa có hàng TEST riêng | SPECS Q6 a; chỉ T5 đổi tuyến | Thêm ca: sau BOARD giả (hoặc bấm «Chuyến mới») thì device display rỗng | S | Có |
| P3 | Nhiều `RouteVariant` / chiều trên một `routeId` | `02` §4.8; API «variant đầu» sẵn có | Nếu demo cần chiều/variant khác: hỏi human; không đổi trong UNI-104 | M | Hỏi trước |
| P4 | Key i18n orphan `gate.workMode` / `modeTrip` / `modeSingle` / `devicePlaceholder` | Q5 a cho phép để lại | Dọn dictionary sau demo nếu muốn; không bắt buộc | S | Có |
| P5 | Lỗi tải stop-sequence | Không có Answer riêng | Giữ Alert hiện tại; ghi một câu vào overview nếu cần thesis | S | Có |

## Cập nhật docs

| # | Nguồn | File đã đổi / lý do không đổi |
|---|---|---|
| — | Verdict `KHỚP SPEC`; 0 phát hiện `Tài liệu` / `Mã` | Không sửa production; không chạy `unipass docs` (Q7 a, không endpoint) |
| §6 | REVIEW + TEST.md Result | `.vibe/UNI-104/SPECS.md` — đầy đủ bảng hạng mục, 6.1–6.3 (P1–P5), trace chi tiết hơn; header overview đã có trang |
| P5 | Đề xuất ghi Alert lỗi sequence | `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-104-gate-context-ux.md` — câu `gate.sequenceLoadError` |
| Trace ch.3 | Copy §6 + Result T/U | `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-104-gate-context-ux.md` — bảng T1–T6/U1–U4 + đối chiếu spec |
| Ch.1 | Khớp Answers Q1–Q7 | `docs/overview/chuong-1-co-so/bao/uni-104-gate-context-ux.md` — mô tả mọi tuyến / min deviceId / Alert 0 device / chỉ FE |
| Mục lục | Đã `Sẵn sàng dán` | `docs/overview/00-muc-luc.md` — không đổi |
| API | Q7 a FE-only | `docs/api/` — không đổi |
