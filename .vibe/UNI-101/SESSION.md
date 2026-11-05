# Session: UNI-101

| Field | Value |
|---|---|
| Jira key | UNI-101 |
| Title | `/gate`: thay ô dán QR bằng quét camera (jsQR), giữ ô dán làm fallback |
| Opened | 2026-11-04T14:44:43+07:00 |
| Status | awaiting-5 |
| Mode | auto |
| Requested by | Bảo (human) — `/unibot UNI-101` sau đề xuất camera + jsQR trong hội thoại |
| Done means | Staff `/gate` bật camera laptop, quét QR từ `/card`, gọi `POST /taps` như UNI-100; ô dán chuỗi vẫn dùng khi camera lỗi; không đổi backend |

## Task

Human đã chốt hướng trong hội thoại trước khi mở ticket: thay thao tác chính trên `/gate` từ dán tay chuỗi QR sang **quét camera + jsQR**; backend/`POST /taps` giữ nguyên; ô dán tay còn lại làm phương án dự phòng (khớp `02-cong-nghe-va-demo.md` §4 dòng 78, 93). Phụ lục B (lọc thiết bị AFC theo stop) **không** gộp vào task này trừ khi Answer bảo làm.

Jira MCP Atlassian không khả dụng trong session (env `ATLASSIAN_MCP_AUTHORIZATION` trống) — tiêu đề/acceptance lấy từ human + docs repo.

## Lifecycle

| When (ISO) | Step | Action |
|---|---|---|
| 2026-11-04T14:44:43+07:00 | 0 | Open UNI-101; agent-gate.json mode=auto step=1 awaitingApproval |
| 2026-11-04T14:44:43+07:00 | 1 | Wrote SPECS.md; awaiting Answers + `approve 1` |
| 2026-11-04T14:50:00+07:00 | 1 | Human filled Q1–Q6; `approve 1` |
| 2026-11-04T14:50:00+07:00 | 2 | auto-advance: covered by approve 1 — PLAN.md + TEST.md |
| 2026-11-04T14:50:00+07:00 | 3 | auto-advance: covered by approve 1 — implement FE camera |
| 2026-11-04T14:55:00+07:00 | 3a | Screens coded; `npx tsc --noEmit` OK; ui=pending — awaiting `approve ui` |
| 2026-11-04T14:54:00+07:00 | 3a | Human `approve ui`; lint scoped OK; i18n OK; tokens OK |
| 2026-11-04T15:00:00+07:00 | 3→4 | auto-advance: covered by approve 1 — Vitest T1–T5 Đạt; build OK; overview; REVIEW + REVIEW-2 3/3 |
| 2026-11-04T15:05:00+07:00 | 4 | awaiting `approve 4` |
| 2026-11-04T15:18:00+07:00 | 5 | Human `approve 4`; DELIVERY.md; git stage; awaiting commit + `approve 5` |

## Source search

| Topic | Where read | Outcome |
|---|---|---|
| Overview cổng / tap | `docs/overview/00-muc-luc.md`; `chuong-*-bao/uni-71-*`; `chuong-*-bao/uni-100-*` | UNI-71 form ngữ cảnh; UNI-100 ô dán + `POST /taps`; chưa có overview UNI-101 |
| Demo kiến trúc | `docs/specs/architecture/02-cong-nghe-va-demo.md` §4 | Camera laptop là chính; ô dán chỉ khi camera hỏng |
| Module Đo màn hình | `docs/specs/bao/00-module-do.md` §6 | Cổng: quét QR; ô dán khi camera lỗi |
| UNI-100 chốt | `.vibe/UNI-100/SPECS.md` F.23, Q5 a | Ô dán làm chính thức; auth staff `GATE:TAP`; chưa code camera |
| FE hiện tại | `GateTapPanel.tsx`, `GateContextForm.tsx`, `package.json` | TextArea dán QR → `processTap`; có `qrcode.react` (vẽ QR), **chưa** lib decode/camera |
| P0 | `docs/database/00-danh-gia-va-pham-vi.md` | Task FE-only; không đụng bảng mới; `tblAfcRawEvent` ngoài P0 |
| Approved libs | `docs/agent/orchestrator.md` | **jsQR chưa** trong danh sách approved → phải hỏi human |

## References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| jsQR | library | https://github.com/cozmo/jsQR | Yes (Q1) | approved Answer a → npm `jsqr@^1.4.0` |
| html5-qrcode | library (đối chiếu) | https://github.com/mebjas/html5-qrcode | Yes (Q1) | rejected |
| BarcodeDetector | browser API | https://developer.mozilla.org/en-US/docs/Web/API/BarcodeDetector | Yes (Q1) | rejected |
