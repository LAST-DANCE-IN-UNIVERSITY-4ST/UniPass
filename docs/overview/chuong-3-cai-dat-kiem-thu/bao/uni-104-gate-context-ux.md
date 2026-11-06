Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-104
Nguồn tham chiếu: `.vibe/UNI-104/TEST.md`, `PLAN.md`

# Chương 3 — Cài đặt và thử nghiệm: UX ngữ cảnh cổng (UNI-104)

## 3.1 Kiến trúc

FE: `frontend/src/features/gate/components/GateContextForm.tsx`, `frontend/src/features/gate/lib/routeStopFilter.ts` (`pickDeviceForStop`), comment `gate/page.tsx`. Không Spring.

## 3.2 Server API

Không đổi endpoint (Q7 **a**; không xuất OpenAPI mới). Tái dùng `GET /routes/{id}/stop-sequence`.

## 3.3 Client UI

`/gate` — Steps lên/xuống (không Segmented single); Select tuyến rồi điểm từ sequence; Input AFC read-only + `deviceId` ẩn; Alert `gate.deviceMissing` khi 0 device ACTIVE; Alert `gate.sequenceLoadError` khi tải sequence lỗi. i18n: `deviceMissing`, `deviceAutoHint`, `sequenceLoadError`, subtitle trip-only.

## 3.4 Test cases

Lệnh: `cd frontend && npm run test -- tests/components/gate/GateContextForm.test.tsx tests/features/gate/pickDeviceForStop.test.ts` → **11/11** (2026-11-06).

| Id | Spec | Mô tả | Result |
|---|---|---|---|
| T1 | Q5 a | Không tab một lần quẹt; có Steps | Đạt |
| T2 | Q1 b, Q2 a | Điểm từ stop-sequence của tuyến | Đạt |
| T3 | Q3 a, Q4 a | Device read-only sau chọn điểm | Đạt |
| T4 | Q4 a | Alert khi điểm không có device | Đạt |
| T5 | Q6 a | Đổi tuyến clear điểm + device | Đạt |
| T6 | Q5 a / §1.7 | Đủ ngữ cảnh; form không POST /taps | Đạt |
| U1 | Q4 a | Một ACTIVE cùng stop → trả device đó | Đạt |
| U2 | Q4 a | Không device → `undefined` | Đạt |
| U3 | Q4 a | Hai ACTIVE → `deviceId` nhỏ nhất | Đạt |
| U4 | Q4 a | Không ACTIVE → `undefined` | Đạt |

`npm run build` (frontend): OK 2026-11-06.

### Đối chiếu spec

Kết luận: `KHỚP SPEC` (REVIEW round 1; 0 Blocker / 0 Major). Trace copy từ `.vibe/UNI-104/SPECS.md` §6.

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| Q1 b điểm theo tuyến | `GateContextForm` + `fetchRouteStopSequence` | T2 | Đạt |
| Q2 a stop-sequence | `networkCatalogService.fetchRouteStopSequence` | T2 | Đạt |
| Q3 a device read-only | `Input readOnly` + hidden `deviceId` | T3 | Đạt |
| Q4 a 0/nhiều device | Alert `deviceMissing`; min `deviceId` | T4 / U1–U4 | Đạt |
| Q5 a bỏ single | Không Segmented; Steps trip | T1 | Đạt |
| Q6 a clear device | `handleRouteChange` / `resetTrip` / alight clear | T5 | Đạt |
| Q7 a chỉ FE | Không đụng Spring | — | Đạt |
| §1.7 không tính cước FE | Hiện `fareAmountVnd` từ tap API | T6 | Đạt |

## 3.5 Giao diện kết quả

Staff chỉ thấy điểm của tuyến đã chọn; thiết bị hiện serial tự động; chỉ thao tác chuyến lên→xuống.

**Kết đoạn.** Ca T1–T6 và U1–U4 Đạt; UI đã `approve ui`; trạng thái dán `Sẵn sàng dán`.
