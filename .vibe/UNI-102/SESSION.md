# Session: UNI-102

| Field | Value |
|---|---|
| Jira key | UNI-102 |
| Title | Cập nhật miễn giảm trong profile (passenger nộp hồ sơ + admin duyệt) |
| Opened | 2026-11-05T22:52:00+07:00 |
| Status | done |
| Mode | auto |
| Requested by | Human — `/unibot` chuyển từ UNI-101 → **UNI-102** (UNI-101 đã dùng cho camera QR `/gate`) |
| Done means | Passenger cập nhật/đăng ký đối tượng ưu tiên-miễn phí trong profile (selectbox P0, sinh viên: tỉnh→trường, nhập tên/tuổi/SĐT, upload ảnh minh chứng); tài khoản admin cao nhất duyệt; sau APPROVED thì áp miễn/ưu tiên đúng class khi tính cước / giá vé theo docs đã có |

## Task

Human: form trong profile — select đối tượng ưu tiên (sinh viên, cận nghèo, hộ nghèo, … liệt kê P0); sinh viên chọn tỉnh → trường ĐH; mọi đối tượng nhập tên, tuổi, SĐT liên hệ + upload ảnh minh chứng; admin cao nhất xem hồ sơ (kèm ảnh), ấn duyệt; passenger được áp miễn giảm theo đối tượng khi tính giá cước.

Owner bảng: Bảo (`docs/database/03`, `docs/report/00-phan-cong.md`). Module Đo.

Jira MCP: không kiểm trong session này — tiêu đề/acceptance lấy từ human + docs repo.

## Lifecycle

| When (ISO) | Step | Action |
|---|---|---|
| 2026-11-05T22:52:00+07:00 | 0 | Open UNI-102; agent-gate mode=auto step=1 awaitingApproval |
| 2026-11-05T22:52:00+07:00 | 1 | Wrote SPECS.md; awaiting Answers + `approve 1` |
| 2026-11-05T23:19:00+07:00 | 1 | Human filled Q1–Q12; `approve 1` |
| 2026-11-05T23:19:00+07:00 | 2 | auto-advance: covered by approve 1 — PLAN.md + TEST.md |
| 2026-11-05T23:19:00+07:00 | 3 | auto-advance: covered by approve 1 — implement production code |
| 2026-11-05T23:45:00+07:00 | 3a | Screens coded; `npx tsc --noEmit` OK; `mvnw compile` OK; ui=pending — awaiting `approve ui` |
| 2026-11-05T23:40:00+07:00 | 3a | Human `approve ui`; check-i18n OK; check-design-tokens OK; eslint scoped UNI-102 files |
| 2026-11-05T23:42:00+07:00 | 3 | Review CHƯA CHẠY TEST; F1 lint fixed |
| 2026-11-05T23:42:00+07:00 | 4 | auto-advance: covered by approve 1 + approve ui — verify tests |
| 2026-11-05T23:48:00+07:00 | 3a | Human `approve ui` (lần xác nhận); tiếp lint đã xong → verify |
| 2026-11-05T23:55:00+07:00 | 4 | Postgres Docker :5434; Scenario 10/10 + Unit 7/7; Vitest T11/T12; test-report T1–T12 Đạt; npm build OK |
| 2026-11-05T23:58:00+07:00 | 4 | Overview UNI-102 viết; auto-review → KHÔNG KHỚP Major F1; chờ Answer R1 overlap APPROVED |
| 2026-11-06T00:08:00+07:00 | 4 | Human R1 **a**; chặn nộp ENTITLEMENT_ACTIVE_EXISTS; T13/U8 |
| 2026-11-06T00:12:00+07:00 | 4 | Tests 19/19; test-report T1–T13 Đạt; auto-review-docs; REVIEW-2 2/3; awaiting `approve 4` |
| 2026-11-06T00:20:00+07:00 | 4 | Human `approve 4` |
| 2026-11-06T00:20:00+07:00 | 5 | Staged UNI-102 files + DELIVERY.md; awaiting `approve 5` (human commits) |
| 2026-11-06T00:22:00+07:00 | 5 | Human `approve 5`; status done; clear agent-gate |

## Source search

| Topic | Where read | Outcome |
|---|---|---|
| Overview miễn giảm / hồ sơ | `docs/overview/00-muc-luc.md` | Có UNI-25 (giá vé thời gian theo đối tượng, Thu); **chưa** có overview đăng ký/duyệt entitlement / UNI-102 |
| Domain hành khách | `docs/database/03-passenger-identity-entitlement.md` §4.4–4.6, §6 | Catalog seed FREE/PRIORITY; `tblPassengerEntitlement` PENDING→APPROVED; `tblEntitlementEvidence` AC-MIN (S3) |
| P0 | `docs/database/00-danh-gia-va-pham-vi.md` §3 | P0: `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement`. **Evidence table ngoài P0** — «upload path là cột trên entitlement» |
| SRS | `docs/specs/bao/srs-03-hanh-khach.md` | UP-PAX; giới hạn: không code file minh chứng riêng; cột path nếu cần. Job DOB FREE_ELDERLY / CHILD |
| Luồng đăng ký đối tượng (vận hành) | `docs/database/can-cu-qd-3316.md` §5.3 | Nộp giấy tờ đăng ký đối tượng; duyệt ~3 ngày làm việc; liệt kê HS/SV, công nhân KCN, hộ nghèo, khuyết tật |
| IAM duyệt | `docs/database/01-iam-rbac.md`; `V17__iam_seed.sql` | `ENTITLEMENT:REVIEW` gán **SUPPORT_AGENT** thôi; **SYS_ADMIN không** có quyền này |
| Giao diện module | `docs/specs/architecture/03-giao-dien-module.md` | `Entitlement.hasValidPriorityEntitlement` (Thu); FREE đã đọc trong `TapServiceImpl` |
| Code hiện có | Entity/repo entitlement; `EntitlementServiceImpl`; `EntitlementCatalogSeeder` (4 mã); profile FE chỉ DOB; `EvidenceStorage` (clearing) | Chưa API nộp/duyệt hồ sơ; entity thiếu Issuer*/Reviewed*; không cột evidence path trên entitlement |
| Phone / minh chứng IAM | srs-01 Q29, Q43 | SĐT dùng ở bước cập nhật minh chứng; minh chứng «module khác» |

## References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Spring Boot + Next.js (stack đã duyệt) | tool | `docs/agent/orchestrator.md` | No | approved (task full-stack) |
| Supabase / `EvidenceStorage` (clearing) | library đã có | `08` Q94b; `SupabaseEvidenceStorage` | Q3 | chờ Answer — tái dùng cho minh chứng passenger hay chỉ cột path local |
| Catalog tỉnh/trường ĐH | data | — | Q4 | chờ Answer — repo **không** có bảng/seed trường |
| Mã «cận nghèo» | domain | `03` seed; NQ 07 / QĐ 5290 | Q2 | **không** có trong seed — chờ Answer |
