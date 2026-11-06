# REVIEW — UNI-102 (round 1 / auto-review)

Đã đọc: `.vibe/UNI-102/SPECS.md`, `PLAN.md`, `TEST.md` (T1–T12 Đạt; U1–U7 Đạt); `docs/overview/chuong-{1,2,3}-*/bao/uni-102-cap-nhat-mien-giam.md`; `docs/database/03-passenger-identity-entitlement.md` §4.4–4.6, §6–7; `docs/database/00-danh-gia-va-pham-vi.md` (P0 evidence); migration `V05`/`V27`; `PassengerEntitlementApplicationServiceImpl`, `EntitlementReviewServiceImpl`, controllers, entities, mapper, FE `EntitlementApplyForm` / `EntitlementReviewPanel` / review page.

## 1. Verdict

`KHÔNG KHỚP`

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Gia hạn / nộp lại khi đã có dòng `APPROVED` còn hiệu lực (cùng `EntitlementType`) | `03` §4.5 EXCLUDE overlap chỉ khi `APPROVED`; §6.2 nhắc gia hạn SV trước hạn; SPECS Q8/Q9 **im lặng** về nộp chồng | `PassengerEntitlementApplicationServiceImpl.java:110-112` chỉ chặn trùng `PENDING`; `EntitlementReviewServiceImpl.java:97-114` gán `APPROVED` + `ValidFrom=today` không revoke dòng cũ; `V05__passenger.sql:93-97` EXCLUDE; `GlobalExceptionHandler.java:27-30` → 500 | Khi còn `APPROVED` hiệu lực: **(a)** chặn nộp mới (409/422); **(b)** cho nộp, lúc duyệt **revoke/EXPIRED** dòng cũ rồi APPROVED mới; **(c)** `ValidFrom` = `ValidTo` cũ + 1 ngày (không overlap); **(d)** khác | Demo SV gia hạn gần hết hạn: (a) hoặc (b) rõ hơn (c) |

Không có CRITICAL tiền / công thức giá trong task này (Q9 **a** đã chốt không đổi fare).

## 3. Phát hiện

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Đã sửa | Mã | `PassengerEntitlementApplicationServiceImpl` + `existsActiveApproved` + `ENTITLEMENT_ACTIVE_EXISTS` | `03` §4.5; **R1 a** | Nộp khi còn APPROVED hiệu lực → 500 lúc duyệt | Human **R1 a**: chặn nộp 409; T13/U8 |
| F2 | Minor | Xác nhận | Mã | `EntitlementReviewServiceImpl.java:56-61` + `toResponse` `155-168`; tương tự `listMyApplications` `85-87` + `205-214` | PLAN list admin/mine | Mỗi dòng entitlement: 1 query type + 1 passenger + 1 evidence → N+1 khi hàng đợi dài | Batch/`JOIN FETCH` hoặc map type/passenger một lần |
| F3 | Minor | Xác nhận | Mã | `frontend/.../navConfig.ts:78-84` vs `entitlements/review/page.tsx:15-28` | SPECS Q11 a «chỉ hiện khi có quyền Q7» | Mọi staff thấy nav «Duyệt miễn giảm»; vào trang mới 403 nếu thiếu `ENTITLEMENT:REVIEW` | Lọc nav theo `ENTITLEMENT:REVIEW` (page guard giữ nguyên) |
| F4 | Minor | Xác nhận | Tài liệu | `SPECS.md` §6 kết luận `KHỚP SPEC` | Orchestrator: verdict bước 4 sau review + test | Ghi `KHỚP SPEC` trước REVIEW round-1; trong khi F1/R1 còn mở | Cập nhật §6 theo verdict REVIEW (sau fix / trả lời R1) |

Không có Blocker. Không đổi số khóa / công thức fare trong phạm vi PLAN.

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Unique partial chống đua hai `PENDING` cùng type | Q8 chỉ 409 qua `existsBy` | Index `UNIQUE (PassengerId, EntitlementTypeId) WHERE ApprovalStatus='PENDING'` | S | Có |
| P2 | Passenger tải lại ảnh đã nộp | Q3 b (lịch sử minh chứng phía HK) | `GET /passengers/me/entitlements/{id}/evidence/{eid}/download` + ownership | S | Có |
| P3 | SLA duyệt 3 ngày làm việc | `can-cu-qd-3316` §5.3 | Cột/flag quá hạn trên list review (không chặn duyệt) | S | Buffer |
| P4 | Đổi SĐT khi đã có `PhoneHash` | Q5 a chỉ «lần đầu/null» | UX: disable/ô phone + ghi chú đã khóa; hoặc API đổi SĐT task khác | S | Có |
| P5 | Seed demo `EMAIL_OTP` → đủ ngưỡng Q6 b | SPECS 6.3 P1 | One-shot nâng VerificationLevel passenger demo cũ | S | Có |

## Trace nhanh (behavior → mã → test)

| Spec | Mã | Ca | Result |
|---|---|---|---|
| Q1 a catalog RequiresEvidence | `listEvidenceRequiredTypes` `70-76` | T1 | Đạt |
| Q6 b EKYC/COUNTER | `assertVerifiedEnough` `153-157` | T2 / U1 | Đạt |
| Q5 a + Q10 a nộp 1 ảnh | `submitApplication` `91-150` | T3 / T4 / U3 / U6 | Đạt |
| Q3 b evidence table | `V27` + `EntitlementEvidence` | T9 | Đạt |
| Q7 c + Q8 b duyệt/từ chối | `EntitlementReviewServiceImpl` + `@PreAuthorize` | T5–T8 / T10 / U4 / U5 | Đạt |
| Q9 a không đổi công thức | không đụng fare calculator; T6 `hasValidPriorityEntitlement` | T6 | Đạt |
| Q4 a / Q11 a FE | `EntitlementApplyForm`; `/entitlements/review` | T11 / T12 | Đạt |

**Tóm tắt:** Happy path nộp/duyệt/PRIORITY khớp Answers và T/U đều Đạt; **không KHỚP SPEC** vì **F1 Major (Mã)** — duyệt chồng lên `APPROVED` còn hiệu lực → 500 — và **R1 CRITICAL** chưa trả lời. UniBot cần sửa mã theo R1 (không chỉ tài liệu).

---

## Cập nhật docs

Sau khi human trả lời R1 **a** và UniBot sửa F1 (`existsActiveApproved` → 409 `ENTITLEMENT_ACTIVE_EXISTS`; T13/U8 Đạt).

| # | Loại | Việc làm | File / lý do |
|---|---|---|---|
| F1 / R1 a | Mã đã sửa → docs | Ghi chặn nộp khi APPROVED hiệu lực; T13/U8; verdict chờ round2 | `docs/overview/chuong-1-co-so/bao/uni-102-cap-nhat-mien-giam.md`; `chuong-2-.../uni-102-cap-nhat-mien-giam.md`; `chuong-3-.../uni-102-cap-nhat-mien-giam.md`; `.vibe/UNI-102/SPECS.md` §6 (R1 a, F1 Đã sửa, T1–T13/U1–U8); trạng thái dán giữ **Chưa khớp spec** đến REVIEW-2 |
| F4 | Tài liệu | Đồng bộ §6 với REVIEW sau fix | `.vibe/UNI-102/SPECS.md` §6 — kết luận vẫn `KHÔNG KHỚP` (chờ round2), không còn ghi KHỚP sớm |
| F2, F3 | Minor Mã | Không đổi docs (chưa sửa mã; không mô tả sai hành vi) | Không đổi |
| API | Endpoint 409 ACTIVE | Annotation controller đã có `ENTITLEMENT_ACTIVE_EXISTS`; `docs/api/` chưa có endpoints entitlement UNI-102 | **Không đổi** `docs/api/*` — `unipass docs` thất bại (`JAVA_HOME is not defined correctly`). Cần human/UniBot chạy lại `unipass docs` đến `check=ok` trước `approve 4` |
