# SESSION — UNI-104

| Field | Value |
|---|---|
| Jira key | UNI-104 |
| Title | `/gate`: lọc điểm theo tuyến, tự gán AFC device, bỏ tab một lần quẹt |
| Opened | 2026-11-06T22:36:00+07:00 |
| Status | done |
| Asked by | human (UniBot) |
| Done when | Staff chọn tuyến → chỉ thấy điểm thuộc tuyến; chọn điểm → device AFC điền sẵn, không chọn tay; chỉ còn luồng quẹt lên→xuống; tests + overview + stage xong |
| Mode | auto |

## Lifecycle

| When (ISO-8601) | Step | Event |
|---|---|---|
| 2026-11-06T22:36:00+07:00 | 1 | Open task; mode=auto; start analyze |
| 2026-11-06T22:40:00+07:00 | 1 | SPECS.md DRAFT; awaiting answers + `approve 1` |
| 2026-11-06T22:53:00+07:00 | 1 | `approve 1`; Answers Q1–Q7 filled (b,a,a,a,a,a,a); SPECS APPROVED |
| 2026-11-06T22:53:00+07:00 | 2 | auto-advance: covered by approve 1; PLAN.md + TEST.md |
| 2026-11-06T22:53:00+07:00 | 3 | auto-advance: covered by approve 1; start implement; ui=pending |
| 2026-11-06T22:55:00+07:00 | 3a | GateContextForm + pickDeviceForStop + i18n; `npx tsc --noEmit` ok; chờ `approve ui` |
| 2026-11-06T22:56:00+07:00 | 3a | `approve ui`; lint gate (0 error); check-i18n OK; design-tokens repo-wide pre-existing |
| 2026-11-06T22:56:00+07:00 | 3→4 | auto-advance: covered by approve 1; encode tests + verify |
| 2026-11-06T23:05:00+07:00 | 4 | Vitest 11/11; build OK; overview; REVIEW KHỚP SPEC; REVIEW-2 3/3; chờ `approve 4` |
| 2026-11-06T23:10:00+07:00 | 5 | `approve 4`; DELIVERY.md; git add task files; chờ human commit + `approve 5` |
| 2026-11-06T23:11:00+07:00 | 5 | `approve 5`; status=done; clear gate |

## Source search

| When | What read | Result |
|---|---|---|
| 2026-11-06 | `docs/overview/.../bao/uni-101-gate-camera-qr.md` (ch1–3) | Camera/QR; Q5 a **không** lọc device theo stop trong UNI-101 |
| 2026-11-06 | `docs/database/02-organization-network.md` §4.7/4.11; `00-danh-gia-va-pham-vi.md` | `tblRouteVariantStop` gắn stop–tuyến; `tblAfcDevice.StopId` cổng tại ga |
| 2026-11-06 | `docs/specs/bao/00-module-do.md` §6; demo §4 | Cổng: chọn tuyến, điểm, chiều; quét QR |
| 2026-11-06 | `GateContextForm.tsx`, `routeStopFilter.ts`, `networkCatalogService.ts` | Lọc stop theo `stopKind`; Select device tự do; Segmented trip/single |
| 2026-11-06 | `GET /routes/{id}/stop-sequence` (đã có UNI diagram) | Trả đúng thứ tự điểm trên variant đầu của tuyến |
| 2026-11-06 | `NetworkDemoSeeder` | Device gắn `stopId`; metro chỉ seed 4 cổng (G01/G02/G06/G12) — một số ga **không** có device |
| 2026-11-06 | `.vibe/UNI-101/SPECS.md` Q5 a | Lọc device theo stop **ngoài** UNI-101 → task này làm phần đó |

## References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Tailwind + Zustand | stack | `docs/agent/orchestrator.md` | No | already approved |
| Network catalog APIs | existing | `NetworkCatalogController` | No | reuse; no new lib |
