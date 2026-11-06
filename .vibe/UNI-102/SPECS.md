# Spec: UNI-102 — Cập nhật miễn giảm (profile) + duyệt admin

Status: `APPROVED` (`approve 1` 2026-11-05)
Database: `docs/database/03-passenger-identity-entitlement.md`; P0 `docs/database/00-danh-gia-va-pham-vi.md` §3; RBAC `docs/database/01-iam-rbac.md`; vận hành `docs/database/can-cu-qd-3316.md` §5.3
P0: **partial** — bảng entitlement P0 có; **bảng** `tblEntitlementEvidence` **ngoài** P0 (P0 ghi path là cột trên entitlement)
SRS: `docs/specs/bao/srs-03-hanh-khach.md`; giao diện `Entitlement` → Thu (`03-giao-dien-module.md`)
Owner: Bảo (Đo)
Overview đã đọc: `docs/overview/00-muc-luc.md` — **chưa** có trang UNI-102 / đăng ký đối tượng

## 1. Behavior (chỉ câu đã có nguồn — phần còn lại = Answer)

1.1 **Danh mục đối tượng** (`03` §4.4 seed): `FREE_ELDERLY`, `FREE_CHILD_UNDER6`, `FREE_DISABLED`, `FREE_MERIT`, `FREE_POOR`, `PRIORITY_STUDENT`, `PRIORITY_IZ_WORKER`. Class `FREE` = miễn vé; `PRIORITY` = hỗ trợ 50% vé tháng đa phương thức. Vé tập thể 30% **không** có mã seed.

1.2 **P0 code** (`00` §3 Hành khách): code `tblPassenger`, `tblPassengerIdentity`, `tblEntitlementType`, `tblPassengerEntitlement`. «Người giám hộ, consent, **evidence file** (upload path là **cột trên entitlement**)» — để trên giấy / không migration bảng evidence riêng trong đợt P0.

1.3 **SRS-03** (§1.4, §3.1): không code người giám hộ, consent, file minh chứng riêng; «Đường dẫn file minh chứng là một cột trên bản gán đối tượng, nếu cần.»

1.4 **Gán đối tượng** (`03` §4.5): `tblPassengerEntitlement` — `ApprovalStatus` ∈ `PENDING`  `APPROVED`  `REJECTED`  `REVOKED`  `EXPIRED`; `SourceChannel` gồm `APP`; `IssuerName` / `IssuerReference` (trường / mã SV…); `ReviewedBy` → `tblStaff`; ràng buộc overlap chỉ khi `APPROVED`.

1.5 **Điều kiện đăng ký ưu tiên/miễn phí** (`03` §4.1 bảng hành động): tối thiểu `VerificationLevel ∈ {EKYC_ID, COUNTER_VERIFIED}` + giấy tờ chứng minh. Đăng ký app hiện tại tạo `EMAIL_OTP` (srs-01 UP-IAM-18) — **lệch** với ngưỡng trên → Answer.

1.6 **Áp dụng khi đi / mua** (đã có code, không đổi công thức trong task trừ Answer):

- `FREE` còn hiệu lực → `TapServiceImpl` coverage `FREE_ENTITLEMENT` (`07` / domain ưu tiên `03` §4.5: FREE > vé thời gian > ví).
- `PRIORITY` còn hiệu lực → `EntitlementService.hasValidPriorityEntitlement` cho Thu chọn giá ưu tiên vé tháng (UNI-25).
- `PRIORITY` **không** biến vé lượt thành miễn phí theo seed §4.4.

1.7 **Job DOB** (`03` §6.1; UP-PAX-03): `FREE_ELDERLY` / `FREE_CHILD_UNDER6` tự sinh/đóng theo tuổi khi đã xác thực đủ — không phải luồng nộp minh chứng app trừ Answer đưa vào select.

1.8 **Vận hành thực tế** (`can-cu-qd-3316.md` §5.3): sau xác thực CCCD, nếu thuộc ưu tiên/miễn phí thì nộp giấy tờ đăng ký đối tượng; duyệt trong 3 ngày làm việc (không tính T7/CN/lễ). Bài liệt kê: học sinh, sinh viên, công nhân KCN, hộ nghèo, người khuyết tật — **không** nêu «cận nghèo» riêng.

1.9 **IAM** (`01` ma trận; `V17__iam_seed.sql`): quyền `ENTITLEMENT:REVIEW` gán **SUPPORT_AGENT**. `SYS_ADMIN` **không** có `ENTITLEMENT:REVIEW` (Q37: SYS_ADMIN không kiêm quyền duyệt tiền; entitlement review cũng không seed cho SYS_ADMIN). Human yêu cầu «admin tài khoản cao nhất» duyệt → Answer.

1.10 **Phone / minh chứng** (srs-01 Q29, Q43): SĐT dùng ở bước cập nhật minh chứng; bước minh chứng thuộc module khác (Đo / task này).

1.11 **Hiện trạng code**: profile FE có `PassengerDobForm` + `PATCH/POST passengers/me/profile` (DOB). Seeder catalog demo: `FREE_ELDERLY`, `FREE_CHILD_UNDER6`, `FREE_POOR`, `PRIORITY_STUDENT` (`EntitlementCatalogSeeder`). Entity `PassengerEntitlement` chưa map đủ cột Issuer*/Reviewed*. Chưa API nộp/duyệt hồ sơ app. `EvidenceStorage` đã có cho clearing — chưa gắn passenger entitlement. Repo **không** có bảng/catalog tỉnh–trường ĐH.

1.12 **Phạm vi ticket (human)**: form trong profile (passenger); selectbox đối tượng P0; sinh viên: tỉnh → trường ĐH; mọi đối tượng: tên, tuổi, SĐT liên hệ + upload ảnh minh chứng; admin xem + duyệt; sau duyệt áp miễn giảm theo đối tượng khi tính giá. Chi tiết = Answer.

## 2. Out of scope (trừ khi Answer bắt buộc)

- Đổi công thức giá / hold-release / DTi (Thu).
- Job DOB tự cấp `FREE_ELDERLY` / đóng `FREE_CHILD_UNDER6` (đã có hướng UP-PAX-03; không mở lại trừ Answer).
- `tblGuardianLink`, `tblPassengerConsent`, eKYC chip đầy đủ, EMV.
- Migration **bảng** `tblEntitlementEvidence` nếu giữ đúng P0 (1.2) — trừ Answer chọn đưa bảng vào phạm vi.
- Bảng nhà trường / tỉnh làm P0 mới — trừ Answer.
- Native app; chỉ web `frontend/`.

## 3. Data

| Nguồn | Đọc / ghi | P0 / ghi chú |
|---|---|---|
| `tblEntitlementType` | Đọc catalog cho select | P0 |
| `tblPassengerEntitlement` | Ghi PENDING (APP); duyệt → APPROVED/REJECTED + Reviewed* | P0; thiếu cột path minh chứng trong V05 — cần Answer Q3 |
| `tblPassenger` | Có thể cập nhật FullName / DateOfBirth / Phone* khi nộp | P0 |
| `tblPassengerIdentity` | Không đụng trừ Answer yêu cầu CCCD | P0 |
| `tblEntitlementEvidence` | Thiết kế đầy đủ | **Ngoài P0** (`00` §3) |
| `tblStaff` | `ReviewedBy` | P0 IAM |
| Object storage / disk | File ảnh | Qua `EvidenceStorage` đã có hoặc path cột — Answer Q3 |
| Catalog tỉnh / trường | Không có trong `docs/database/` | Answer Q4 |

## 4. Questions

| Id  | Docs checked                                                   | Question                                                                                                                                                                                                                                                                                                                                                                                                                                                           | Answer                                                                                                                                                                                                                       |
| --- | -------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Q1  | `03` §4.4; `EntitlementCatalogSeeder`; human «P0»              | **Selectbox đối tượng (passenger tự chọn).** Chọn một: **(a)** Chỉ các mã **cần minh chứng** đã seed demo: `PRIORITY_STUDENT`, `FREE_POOR` (+ bổ sung seed `FREE_DISABLED`, `FREE_MERIT`, `PRIORITY_IZ_WORKER` cho đủ `03` §4.4 / bài §5.3). **Không** cho chọn `FREE_ELDERLY` / `FREE_CHILD_UNDER6` (job DOB). **(b)** Mọi mã `03` §4.4 kể cả DOB-auto. **(c)** Khác — liệt kê đúng `EntitlementCode`.                                                            | a                                                                                                                                                                                                                            |
| Q2  | `03` seed; NQ 07 / QĐ 5290; human «cận nghèo»                  | **«Cận nghèo».** Docs/seed chỉ có `FREE_POOR` (hộ nghèo), không có mã cận nghèo. Chọn: **(a)** Không có cận nghèo trong UNI-102 — chỉ `FREE_POOR`. **(b)** Thêm mã mới (nêu `EntitlementCode` + class FREE/PRIORITY + căn cứ) — **cần duyệt mở rộng catalog**. **(c)** Gộp cận nghèo vào cùng `FREE_POOR` (label UI khác nhau, cùng code).                                                                                                                         | a                                                                                                                                                                                                                            |
| Q3  | `00` §3; srs-03 §1.4; `03` §4.6; `EvidenceStorage` clearing    | **CRITICAL — Lưu ảnh minh chứng (P0).** Chọn: **(a)** Đúng P0: **thêm cột** nullable trên `tblPassengerEntitlement` (vd. `EvidenceStorageKey` + `EvidenceSha256` hoặc tương đương) + tái dùng interface `EvidenceStorage` (Supabase/disk đã có). **Không** migration `tblEntitlementEvidence`. **(b)** Đưa `tblEntitlementEvidence` vào phạm vi code lần này (mở rộng P0 — nêu lý do). **(c)** Chỉ lưu path/base64 tạm trên FE demo (không khuyến nghị).           | b, để bên admin có thể view được lịch sử các lần duyệt minh chứng và xem lại các tài liệu và thông tin mà người dùng nhập, cũng như người dùng xem lại được lịch sử up minh chứng lên và các bên đã duyệt cái minh chứng đấy |
| Q4  | `03` IssuerName; không có bảng trường                          | **CRITICAL — Tỉnh → trường ĐH (sinh viên).** Repo không có catalog. Chọn: **(a)** FE static JSON (danh sách tỉnh + trường demo tối thiểu, ghi `IssuerName` = tên trường; tùy chọn `IssuerReference` = mã SV nếu có field). **(b)** Chỉ nhập tay `IssuerName` (bỏ cascade tỉnh→trường). **(c)** Thêm bảng/seed catalog (nêu tên bảng) — **ngoài thiết kế hiện có**, cần duyệt. **(d)** Khác.                                                                        | a                                                                                                                                                                                                                            |
| Q5  | `03` §4.1 FullName/DOB/Phone; srs-01 Q29; human «tên tuổi SĐT» | **Trường liên hệ trên form.** Chọn: **(a)** Ghi vào `tblPassenger` lúc nộp: cập nhật `FullName`, `DateOfBirth` (tuổi suy từ DOB; DOB đã khóa sau lần ghi đầu — `03` §6.1), `PhoneNumberEnc`/`PhoneHash` (lần đầu hoặc khi chưa có). **(b)** Chỉ snapshot trên hồ sơ entitlement (cột mới / JSON) — không đổi `tblPassenger`. **(c)** FullName+Phone bắt buộc nhập lại trên form nhưng chỉ validate khớp passenger hiện có; DOB bắt buộc nếu chưa có. **(d)** Khác. | a                                                                                                                                                                                                                            |
| Q6  | `03` §4.1 VerificationLevel; đăng ký `EMAIL_OTP`               | **CRITICAL — Ngưỡng xác thực trước khi nộp hồ sơ app.** Chọn: **(a)** Nới cho demo UNI-102: cho nộp khi `VerificationLevel ∈ {EMAIL_OTP, PHONE_OTP, EKYC_ID, COUNTER_VERIFIED}` (ghi nhận lệch `03` §4.1). **(b)** Giữ đúng docs: chặn nếu chưa `EKYC_ID`/`COUNTER_VERIFIED` (UNI-102 chỉ form; eKYC task khác). **(c)** Khác.                                                                                                                                     | b                                                                                                                                                                                                                            |
| Q7  | `01` ma trận; V17; human «admin cao nhất»                      | **CRITICAL — Ai được duyệt minh chứng.** Chọn: **(a)** Đúng seed: role có `ENTITLEMENT:REVIEW` = **SUPPORT_AGENT** (màn admin/support). **(b)** Gán thêm `ENTITLEMENT:REVIEW` cho **SYS_ADMIN** (và chỉ SYS_ADMIN dùng màn duyệt trong demo). **(c)** Cả SUPPORT_AGENT và SYS_ADMIN. **(d)** Khác (nêu RoleCode).                                                                                                                                                  | c                                                                                                                                                                                                                            |
| Q8  | `03` ApprovalStatus                                            | **Từ chối hồ sơ.** **(a)** Chỉ **duyệt** (APPROVED) trong UNI-102; REJECTED ngoài scope. **(b)** Có **duyệt và từ chối** (bắt buộc `RejectReason` khi từ chối).                                                                                                                                                                                                                                                                                                    | b                                                                                                                                                                                                                            |
| Q9  | `03` §4.5; human                                               | **Sau APPROVED.** Xác nhận: **(a)** Không đổi công thức — chỉ tạo/cập nhật dòng `APPROVED` đúng `ValidFrom`/`ValidTo` (theo `DefaultValidityMonths` nếu có; null = vô hạn) để code FREE/PRIORITY hiện có tự áp. **(b)** Cần thêm nhánh tính cước mới (nêu).                                                                                                                                                                                                        | a                                                                                                                                                                                                                            |
| Q10 | Upload UX; clearing evidence patterns                          | **Số ảnh / loại file.** **(a)** Đúng 1 ảnh/hồ sơ; `image/jpeg`|`image/png`; max 5 MB (bám kiểu `EvidenceFileStore` nếu tái dùng). **(b)** Tối đa N ảnh (nêu N) — nếu Q3=a thì cần nhiều cột hoặc chuyển Q3=b. **(c)** Khác.                                                                                                                                                                                                                                        | a                                                                                                                                                                                                                            |
| Q11 | Profile route; nav                                             | **Màn hình.** **(a)** Form passenger nhúng `/profile`; màn duyệt admin route mới (vd. `/admin/entitlements` hoặc `/entitlements/review`) chỉ hiện khi có quyền Q7. **(b)** Cả hai trong `/profile` theo role. **(c)** Khác — nêu path.                                                                                                                                                                                                                             | a                                                                                                                                                                                                                            |
| Q12 | Test skill; full-stack                                         | **Kiểm thử.** **(a)** Spring: scenario + unit theo `TEST.md`; FE: Vitest component form/review (mock API); không Playwright. **(b)** Thêm Playwright e2e. **(c)** Chỉ thủ công `approve ui` + tsc/BE tests — ít Vitest FE.                                                                                                                                                                                                                                         | a                                                                                                                                                                                                                            |
| R1  | `03` §4.5 EXCLUDE; REVIEW F1                                   | **Gia hạn khi còn APPROVED hiệu lực cùng type.** **(a)** Chặn nộp mới (409). **(b)** Nộp rồi lúc duyệt revoke cũ. **(c)** ValidFrom = ValidTo cũ + 1. **(d)** Khác.                                                                                                                                                                                                                                                                                                 | a                                                                                                                                                                                                                            |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Tailwind + Zustand | Approved stack | `orchestrator.md` | No | approved |
| Spring Boot 3.4 layered | Approved stack | `orchestrator.md` | No | approved |
| `EvidenceStorage` / Supabase (clearing) | existing | `08` Q94b | Q3 | **approved Q3 b** — tái dùng storage; bảng `tblEntitlementEvidence` vào P0 |
| Catalog tỉnh–trường | data | FE static | Q4 | **approved Q4 a** |
| Mã cận nghèo | domain | — | Q2 | **rejected** — không thêm (Q2 a) |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC` (F1 Đã sửa theo R1 **a**; T1–T13 / U1–U8 Đạt; REVIEW-2 `2/3` — `docs/api` chưa export, không chặn)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q1 a catalog RequiresEvidence | `PassengerEntitlementApplicationServiceImpl.listEvidenceRequiredTypes` | T1 | Đạt (đọc mã) | Đạt |
| Q6 b EKYC/COUNTER | `assertVerifiedEnough` | T2 / U1 | Đạt (đọc mã) | Đạt |
| Q5 a + Q10 a nộp + 1 ảnh | `submitApplication` | T3, T4 | Đạt (đọc mã) | Đạt |
| Q3 b evidence table | `V27__entitlement_evidence_and_review.sql`; entity | T9 | Đạt (đọc mã) | Đạt |
| Q7 c + Q8 b duyệt/từ chối | `EntitlementReviewServiceImpl` | T5–T8, T10 | Đạt (đọc mã) | Đạt |
| Q9 a không đổi công thức | Không đụng Fare/Tap calculator | T6 | Đạt (đọc mã) | Đạt |
| Q4 a / Q11 a FE | `EntitlementApplyForm`; `/entitlements/review` | T11, T12 | Đạt (UI `approve ui`) | Đạt |
| R1 a chặn nộp khi APPROVED hiệu lực | `existsActiveApproved` + `ENTITLEMENT_ACTIVE_EXISTS` | T13 / U8 | — | Đạt |
| Q12 a | Scenario + Vitest | T1–T13, U1–U8 | — | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt (layered + MapStruct; FE i18n) | Đạt |
| Logic | Đạt (CRITICAL Q3/Q6/Q7/Q8/Q9 + R1 **a**) | Đạt (F1 Đã sửa) |
| Ca trong TEST.md | Chưa chạy | T1–T13 Đạt |
| Unit test | Chưa chạy | U1–U8 Đạt |

Ghi chú: Human R1 **a** — block submit while active APPROVED same type → 409; REVIEW F1 Đã sửa; Minor F2/F3 còn mở (không chặn round2).

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| R1 (SPECS Q6) | CRITICAL | Ngưỡng xác thực nộp hồ sơ | Q6 b | `assertVerifiedEnough` | Giữ EKYC/COUNTER? | **b** (đã Answer) |
| R2 | CRITICAL | Ai duyệt | Q7 c | `@PreAuthorize ENTITLEMENT:REVIEW` + V27 SYS_ADMIN | SYS_ADMIN + SUPPORT? | **c** (đã Answer) |
| R3 | CRITICAL | P0 evidence table | Q3 b | `tblEntitlementEvidence` | Đưa bảng vào P0? | **b** (đã Answer) |
| R1 (REVIEW) | CRITICAL | Gia hạn khi còn APPROVED hiệu lực cùng type | `03` §4.5; SPECS Q8/Q9 im lặng | `existsActiveApproved` + `ENTITLEMENT_ACTIVE_EXISTS` | (a) chặn 409 / (b) revoke lúc duyệt / (c) ValidFrom nối đuôi / (d) khác | **a** |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Major | Đã sửa | `PassengerEntitlementApplicationServiceImpl` + `existsActiveApproved` | `03` §4.5; R1 **a** | Nộp khi còn APPROVED → 500 lúc duyệt | Chặn nộp 409 `ENTITLEMENT_ACTIVE_EXISTS`; T13/U8 |
| F2 | Minor | Xác nhận | `EntitlementReviewServiceImpl` list/detail N+1 | PLAN list | Hàng đợi dài: N query type/passenger/evidence | Batch / JOIN FETCH (chưa sửa) |
| F3 | Minor | Xác nhận | `navConfig` vs page guard | Q11 a | Mọi staff thấy nav duyệt; vào trang mới 403 | Lọc nav theo `ENTITLEMENT:REVIEW` (chưa sửa) |
| F4 | Minor | Đã sửa (docs) | `SPECS.md` §6 | Orchestrator bước 4 | Ghi KHỚP trước REVIEW khi F1/R1 mở | Cập nhật §6 theo F1 Đã sửa + R1 a; chờ round2 |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Unique partial chống đua hai PENDING cùng type | Q8 chỉ 409 qua `existsBy` | Index UNIQUE partial PENDING | S | Có |
| P2 | Passenger tải lại ảnh đã nộp | Q3 b lịch sử | GET own evidence download | S | Có |
| P3 | SLA duyệt 3 ngày làm việc | `can-cu-qd-3316` §5.3 | Flag quá hạn trên list (không chặn) | S | Buffer |
| P4 | Đổi SĐT khi đã có PhoneHash | Q5 a chỉ lần đầu/null | UX khóa ô phone hoặc API đổi SĐT | S | Có |
| P5 | Seed demo EMAIL_OTP → đủ ngưỡng Q6 b | SPECS 6.3 cũ | One-shot nâng VerificationLevel demo | S | Có |
