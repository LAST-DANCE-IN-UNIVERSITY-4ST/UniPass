# Spec: UNI-104 — `/gate` lọc điểm theo tuyến, tự gán AFC, bỏ tab một lần quẹt

Status: `APPROVED` (`approve 1` 2026-11-06; Answers Q1–Q7: b,a,a,a,a,a,a)
Database: không migration; đọc catalog mạng như UNI-59/71 (`docs/database/02-organization-network.md` §4.7 `tblStop`, §4.8 `tblRouteVariantStop`, §4.11 `tblAfcDevice`)
P0: **yes** (FE UX cổng; không bảng mới)
SRS / demo: `docs/specs/bao/00-module-do.md` §6; `docs/specs/architecture/02-cong-nghe-va-demo.md` §4
Đã có: UNI-71 form ngữ cảnh; UNI-100 tap; UNI-101 camera; diagram dùng `GET /routes/{routeId}/stop-sequence`
Overview: `docs/overview/chuong-{1,2,3}-*/bao/uni-104-gate-context-ux.md` (sau bước 4; mục lục đã có hàng UNI-104). Trước task đã đọc `uni-101-gate-camera-qr.md`.
Yêu cầu human (UniBot 2026-11-06): chọn tuyến bus → chỉ điểm thuộc tuyến; chọn điểm → điền AFC device, không cho chọn; bỏ tab «Một lần quẹt», giữ quẹt lên→xuống.

## 1. Behavior (chỉ câu đã có nguồn — phần còn lại = Answer)

1.1 **Màn cổng** (`00-module-do.md` §6): «Cổng soát vé: chọn tuyến, điểm, chiều; quét QR; ô dán chuỗi khi camera lỗi». Chiều BOARD/ALIGHT và `POST /taps` giữ như UNI-100/101 trừ khi Answer bắt buộc đổi.

1.2 **Quan hệ điểm–tuyến** (`02-organization-network.md` §4.8 `tblRouteVariantStop`): điểm thuộc tuyến qua variant + `SeqNo`. API đã có: `GET /routes/{routeId}/stop-sequence` (variant đầu, thứ tự điểm) — đang dùng cho sơ đồ trạm, **chưa** dùng cho Select điểm trên form.

1.3 **Hiện trạng lọc điểm** (`frontend/.../routeStopFilter.ts`): `stopsForRoute` lọc theo `stopKind` (`BUS_STOP` nếu `modeId !== 2`, `METRO_STATION` nếu metro) trên `GET /stops` — **không** giới hạn điểm đúng thuộc tuyến đã chọn. Comment trong file: «Full route-variant list is not exposed on GET /stops».

1.4 **Thiết bị AFC** (`02` §4.11): `tblAfcDevice.StopId` gắn cổng tại ga; DTO FE `AfcDeviceDto.stopId: number | null` (`GET /afc-devices`). Seed demo (`NetworkDemoSeeder`) gắn một device / một số stop; **không** mọi stop đều có device (metro seed G01/G02/G06/G12).

1.5 **UNI-101 Q5 a** (`.vibe/UNI-101/SPECS.md`): lọc / tự gán device theo stop **ngoài** UNI-101 — task này là chỗ làm (Answer xác nhận phạm vi).

1.6 **Hai chế độ quẹt hiện tại** (`GateContextForm.tsx`): Segmented `trip` («Chuyến lên→xuống») và `single` («Một lần quẹt»). Human yêu cầu bỏ tab một lần quẹt — chi tiết = Answer.

1.7 **Không tính cước trên browser** (demo §2; frontend rule). Không đổi `TapController` / hợp đồng `POST /taps` trừ Answer bắt buộc.

## 2. Out of scope (trừ khi Answer bắt buộc)

- Migration / đổi schema `tblStop` / `tblAfcDevice` / `tblRouteVariantStop`.
- Đổi `POST /taps`, camera/`jsQR`, quyền `GATE:TAP`.
- App native / NFC / token thiết bị public.
- Seed thêm device cho mọi stop (trừ Answer yêu cầu).

## 3. Data

| Nguồn | Đọc / ghi | Ghi chú |
|---|---|---|
| `GET /routes` | Đọc | Như UNI-71 |
| `GET /stops` và/hoặc `GET /routes/{id}/stop-sequence` | Đọc | Cách lấy điểm theo tuyến = Answer |
| `GET /afc-devices` | Đọc | Map `stopId` → device = Answer |
| `POST /taps` | Gửi ngữ cảnh đã chọn | Không đổi hợp đồng |
| Bảng P0 | Không migration | FE (có thể chỉ FE) |

## 4. Questions

| Id  | Docs checked                                                               | Question                                                                                                                                                                                                                                                                                                                                                                                                                                                   | Answer |
| --- | -------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| Q1  | Human UniBot; `routeStopFilter.ts`; `02` §4.8; `GET .../stop-sequence`     | **CRITICAL — Lọc điểm theo tuyến.** Human: «nếu chọn tuyến bus ⇒ chỉ hiển thị các điểm dừng thuộc tuyến đó». Chọn phạm vi: **(a)** Chỉ tuyến bus (`modeId !== 2` / `BUS_`*); metro giữ lọc theo `METRO_STATION` như hiện tại. **(b)** **Mọi** tuyến (bus + metro + BRT/tour nếu có): Select điểm chỉ lấy điểm thuộc `stop-sequence` (hoặc tương đương) của `routeId` đã chọn. **(c)** Khác — mô tả. Đề xuất **b** (cùng rule, tránh bus đúng / metro sai). | b      |
| Q2  | `networkCatalogService.fetchRouteStopSequence`; diagram modal; `listStops` | **Nguồn danh sách điểm sau khi chọn tuyến.** **(a)** Gọi `GET /routes/{routeId}/stop-sequence`, dùng `stops[]` cho Select (có thứ tự `seqNo`). **(b)** Giữ `GET /stops` + logic FE mới (không đủ membership route nếu không có API). **(c)** Thêm BE `GET /routes/{id}/stops` riêng. Đề xuất **a** (API đã có, đúng thuộc tuyến).                                                                                                                          | a      |
| Q3  | Human; `AfcDeviceDto.stopId`; UNI-101 Q5 a; seeder                         | **CRITICAL — Tự gán thiết bị AFC.** Human: chọn điểm → điền AFC của điểm đó, **không cho chọn nữa**. Chốt UI: **(a)** Ẩn Select; ô **read-only** (Input/`Typography`) hiện `deviceSerial` (+ type); `deviceId` vẫn nằm trong form state để gửi tap. **(b)** Giữ `Select` nhưng `disabled` sau khi gán. **(c)** Khác. Đề xuất **a**.                                                                                                                        | a      |
| Q4  | `NetworkDemoSeeder` (metro thiếu device một số ga); `02` CK StopId         | **Điểm không có / có nhiều device** `stopId` **khớp.** **(a)** 0 device: không gán; summary/tap chưa complete; Alert «Điểm này chưa có thiết bị AFC» (i18n). Nhiều device ACTIVE cùng stop: lấy **một** theo `deviceId` nhỏ nhất (ổn định demo). **(b)** 0 device: chặn chọn điểm đó (không đưa vào options nếu không có device). Nhiều: lấy nhỏ nhất. **(c)** Nhiều device: vẫn cho chọn trong nhóm của stop. **(d)** Khác. Đề xuất **a**.                | a      |
| Q5  | Human «bỏ tab Quét 1 lần»; `GateContextForm` Segmented                     | **Bỏ chế độ** `single`**.** **(a)** Xóa Segmented; luôn `workMode = "trip"` (Steps lên→xuống); bỏ state/nhánh `single`. **(b)** Giữ Segmented chỉ một option (vô nghĩa). **(c)** Khác. Đề xuất **a**. Key i18n `modeSingle` có thể để lại hoặc xóa khi đụng dictionary — không bắt buộc dọn orphan trong task này trừ khi đụng.                                                                                                                            | a      |
| Q6  | Trip step alight clear `stopId`; device auto                               | **Khi đổi tuyến / đổi điểm / reset chuyến / sang bước xuống (clear** `stopId`**).** **(a)** Đổi tuyến: clear `stopId` + `deviceId`. Đổi/chọn điểm: set lại `deviceId` theo Q3–Q4. Clear `stopId` (alight / reset): clear `deviceId`. **(b)** Khác — mô tả. Đề xuất **a**.                                                                                                                                                                                  | a      |
| Q7  | Frontend-only vs BE; P0                                                    | **Phạm vi code.** **(a)** Chỉ `frontend/`** (form + filter/helper + i18n + tests kế hoạch). Không đổi Spring. **(b)** Có sửa BE catalog. Đề xuất **a** nếu Q2 = **a**.                                                                                                                                                                                                                                                                                     | a      |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Tailwind | stack | `docs/agent/orchestrator.md` | No | already approved |
| `GET /routes/{id}/stop-sequence` | existing API | `NetworkCatalogController` | Q2 | **a** reuse (no new endpoint) |
| Thư viện npm mới | — | — | — | **không** đề xuất thư viện mới |

## 6. Đối chiếu spec

Skill: `unipass-review`. Nguồn: `.vibe/UNI-104/REVIEW.md` (round 1, `KHỚP SPEC`, 0 Blocker / 0 Major). Vitest 11/11; `npm run build` OK (2026-11-06).

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q1 b điểm theo tuyến | `GateContextForm.tsx` `fetchRouteStopSequence`; options từ `routeStops` | T2 | Đạt (đọc mã) | Đạt |
| Q2 a stop-sequence | `networkCatalogService.fetchRouteStopSequence`; effect load sequence | T2 | Đạt (đọc mã) | Đạt |
| Q3 a device read-only | `Input readOnly`; hidden `deviceId`; `pickDeviceForStop` | T3 | Đạt (đọc mã) | Đạt |
| Q4 a 0/nhiều device | Alert `gate.deviceMissing`; min `deviceId` ACTIVE; `complete` cần device | T4 / U1–U4 | Đạt (đọc mã) | Đạt |
| Q5 a bỏ single | Không Segmented/`workMode`; Steps trip | T1 | Đạt (đọc mã) | Đạt |
| Q6 a clear device | `handleRouteChange` / `onTapResult` / `resetTrip` | T5 | Đạt (đọc mã) | Đạt |
| Q7 a chỉ FE | PLAN §1/§3; không file Spring | — | Đạt | Đạt |
| §1.7 không tính cước FE | Form chỉ GET catalog + context; `GateTapPanel` hiện `fareAmountVnd` từ API | T6 | Đạt | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt (FE i18n; pure `pickDeviceForStop`; không tính cước) | Đạt |
| Logic | Đạt (Q1–Q7 Answers đã có; CRITICAL lọc điểm / tự gán AFC khớp mã) | Đạt |
| Ca trong TEST.md | Chưa chạy | Đạt (T1–T6) |
| Unit test | Chưa chạy | Đạt (U1–U4; 11/11 Vitest) |

Ghi chú: `approve ui` trước lint/check. Không đổi endpoint → không chạy `unipass docs`. REVIEW không có phát hiện `Tài liệu` / `Mã` cần sửa; đề xuất P1–P5 không chặn.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| — | — | Không có (Answers Q1–Q7 đủ) | — | — | — | — |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| — | — | — | — | — | Không có Blocker / Major / Minor đã xác nhận | — |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | T2 chỉ chứng minh bus; Q1 **b** gồm metro | SPECS Q1 b | Thêm Vitest: chọn METRO → options = stops sequence metro | S | Có |
| P2 | Q6 clear sau BOARD / `resetTrip` chưa có hàng TEST riêng | SPECS Q6 a; chỉ T5 đổi tuyến | Ca: sau BOARD / «Chuyến mới» thì device display rỗng | S | Có |
| P3 | Nhiều `RouteVariant` / chiều trên một `routeId` | `02` §4.8; API «variant đầu» | Demo cần chiều/variant khác: hỏi human; không đổi UNI-104 | M | Hỏi trước |
| P4 | Key i18n orphan `gate.workMode` / `modeTrip` / `modeSingle` / `devicePlaceholder` | Q5 a cho phép để lại | Dọn dictionary sau demo nếu muốn | S | Có |
| P5 | Lỗi tải stop-sequence | Không có Answer riêng | Giữ Alert `gate.sequenceLoadError`; ghi overview | S | Có (đã ghi ch.2/ch.3) |
