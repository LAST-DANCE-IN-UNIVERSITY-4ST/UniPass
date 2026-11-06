# Session: UNI-103

| Field | Value |
|---|---|
| Jira key | UNI-103 |
| Title | Xác thực danh tính hành khách (ảnh giấy tờ → staff/admin duyệt → COUNTER_VERIFIED) rồi mở form miễn giảm |
| Opened | 2026-11-06T13:51:20+07:00 |
| Status | done |
| Mode | auto |
| Requested by | Human — UniBot UNI-103; «chan đi» = bắt đầu ngay |
| Done means | Passenger upload ảnh giấy tờ trong Profile; staff/admin duyệt; gán `VerificationLevel = COUNTER_VERIFIED` (`VerifiedMethod = COUNTER_MANUAL`); form entitlement (UNI-102) chỉ mở sau khi đã COUNTER_VERIFIED (hoặc EKYC_ID nếu đã có từ luồng khác). Không tạo EKYC_ID trong task này. |

## Task

Human (binding): luồng đơn giản — passenger upload ảnh giấy tờ → staff/admin review → gán `COUNTER_VERIFIED` trên `tblPassenger`. Chỉ sau `COUNTER_VERIFIED` mới được upload minh chứng miễn giảm. Section xác thực nằm trong Profile. Form entitlement disabled đến khi identity được duyệt. Người duyệt: cả staff và admin. Full NFC eKYC ngoài scope; map `COUNTER_MANUAL`, không invent `EKYC_ID`.

Owner bảng: Bảo (`docs/database/03`, `docs/report/00-phan-cong.md`). Module Đo.

## Note — UNI-102

Khi mở UNI-103, `.cursor/agent-gate.json` vẫn trỏ UNI-102 (`step` 4, `awaitingApproval` true). `SESSION.md` UNI-102 ghi đã `approve 4` / stage / awaiting `approve 5`. Human **explicit** chuyển sang UNI-103; gate được ghi đè sang UNI-103 mode auto. Không commit/push.

## Lifecycle

| When (ISO) | Step | Action |
|---|---|---|
| 2026-11-06T13:51:20+07:00 | 0 | Open UNI-103; agent-gate mode=auto step=1; ghi chú UNI-102 unfinished-in-gate |
| 2026-11-06T13:51:20+07:00 | 1 | Wrote SPECS.md từ overview + `03` + P0 + IAM + UNI-102 Q6 b; awaiting Answers còn trống + `approve 1` |
| 2026-11-06T15:05:00+07:00 | 1 | Human filled Q1–Q12; `approve 1` |
| 2026-11-06T15:05:00+07:00 | 2 | auto-advance: covered by approve 1 — PLAN.md + TEST.md |
| 2026-11-06T15:05:00+07:00 | 3 | auto-advance: covered by approve 1 — implement production code |
| 2026-11-06T15:20:00+07:00 | 3a | Screens coded; `npx tsc --noEmit` OK; `bash ./mvnw compile` OK; ui=pending — awaiting `approve ui` |
| 2026-11-06T15:23:00+07:00 | 3a | Human `approve ui`; ui=approved; check-i18n OK; check-design-tokens OK; eslint scoped PLAN files OK; full `npm run lint` fail ngoài PLAN (gate/card) |
| 2026-11-06T15:23:00+07:00 | 3 | unipass-review → `CHƯA CHẠY TEST`; SPECS §6 filled; awaiting `approve 3` |
| 2026-11-06T15:27:00+07:00 | 3 | Human `approve 3` |
| 2026-11-06T15:27:00+07:00 | 4 | auto-advance: covered by approve 1 — verify tests + docs + review chain |
| 2026-11-06T15:35:00+07:00 | 4 | Scenario 13/13 + Unit 8/8; Vitest T14/T15; test-report 15 Đạt; npm build OK; unipass docs check=ok |
| 2026-11-06T15:36:00+07:00 | 4 | auto-review → Major F1; V29 unique PENDING + F4 fail-closed; tests re-pass |
| 2026-11-06T15:38:00+07:00 | 4 | auto-review-docs; REVIEW-2 3/3; SPECS §6 KHỚP SPEC; awaiting `approve 4` |
| 2026-11-06T15:47:00+07:00 | 4 | Human `approve 4` |
| 2026-11-06T15:47:00+07:00 | 5 | DELIVERY.md + `git add` task files; awaiting `approve 5` (human commits) |
| 2026-11-06T16:47:00+07:00 | 5 | Human `approve 5`; status=done; clear agent-gate |

## Source search

| When (ISO) | Query / path | Result |
|---|---|---|
| 2026-11-06T13:51:20+07:00 | `docs/overview/00-muc-luc.md`; `chuong-*-bao/uni-102-cap-nhat-mien-giam.md` | Overview UNI-102 có; **chưa** có trang UNI-103 / xác thực danh tính COUNTER |
| 2026-11-06T13:51:20+07:00 | `docs/database/03-passenger-identity-entitlement.md` §4.1–4.2, §6 | `VerificationLevel` gồm COUNTER_VERIFIED; `tblPassengerIdentity` + `VerifiedMethod` ∈ {EKYC_CHIP_NFC, COUNTER_MANUAL}; đăng ký ưu tiên cần EKYC_ID/COUNTER_VERIFIED |
| 2026-11-06T13:51:20+07:00 | `docs/database/00-danh-gia-va-pham-vi.md` §3 | P0: `tblPassenger`, `tblPassengerIdentity`, entitlement (+ evidence từ UNI-102) |
| 2026-11-06T13:51:20+07:00 | `docs/database/01-iam-rbac.md` ma trận | `ENTITLEMENT:REVIEW` → SUPPORT_AGENT; **không** có `IDENTITY:REVIEW` |
| 2026-11-06T13:51:20+07:00 | `.vibe/UNI-102/SPECS.md` Q6 b, Q7 c, Q10 a, Q11 a | Chặn nộp entitlement nếu chưa EKYC/COUNTER; duyệt entitlement: SUPPORT_AGENT + SYS_ADMIN; 1 ảnh JPEG/PNG ≤5MB; form `/profile`, review `/entitlements/review` |
| 2026-11-06T13:51:20+07:00 | Code: `PassengerEntitlementApplicationServiceImpl.assertVerifiedEnough`; entity | Gate EKYC/COUNTER đã có; **chưa** có entity/API `PassengerIdentity`; migration mới nhất `V27` |
| 2026-11-06T13:51:20+07:00 | `docs/specs/bao/srs-03-hanh-khach.md` | UP-PAX hồ sơ/giấy tờ; không mô tả luồng upload ảnh → duyệt COUNTER |
| 2026-11-06T13:51:20+07:00 | `can-cu-qd-3316.md` §5.3 | Sau xác thực CCCD mới nộp giấy tờ đối tượng |

## References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Tailwind + Zustand | Approved stack | `orchestrator.md` | No | approved |
| Spring Boot 3.4 layered | Approved stack | `orchestrator.md` | No | approved |
| `EvidenceStorage` / `EvidenceFileStore` | existing (UNI-102 / clearing) | `08` Q94b; UNI-102 Q3 | Q2 | chờ Answer |
| `PhotoStorageService` / physical card | existing UNI-32 | `LocalPhotoStorageService` | Q2 | chờ Answer — có thể tái dùng hoặc không |
