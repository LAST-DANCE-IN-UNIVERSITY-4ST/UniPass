Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-102
Nguồn tham chiếu: `.vibe/UNI-102/SPECS.md` Answers Q1–Q12 + R1 **a**, `PLAN.md`, `docs/database/03-passenger-identity-entitlement.md`, `.vibe/UNI-102/REVIEW.md`

# Chương 2 — Phân tích thiết kế: Cập nhật miễn giảm / ưu tiên (UNI-102)

## 2.1 Yêu cầu chức năng

- Passenger: chọn mã `RequiresEvidence=true` (không `FREE_ELDERLY`/`FREE_CHILD_UNDER6` — Q1 **a**); với `PRIORITY_STUDENT` cascade tỉnh→trường static (Q4 **a**); nhập FullName/DOB/Phone + 1 ảnh (Q5 **a**, Q10 **a**); xem lịch sử hồ sơ.
- Staff `ENTITLEMENT:REVIEW`: danh sách PENDING, xem/tải evidence, approve hoặc reject kèm lý do (Q7 **c**, Q8 **b**).
- Sau APPROVED: `ValidFrom`/`ValidTo` theo `DefaultValidityMonths`; FREE/PRIORITY hiện có đọc entitlement (Q9 **a**).

## 2.2 Yêu cầu nghiệp vụ / hệ thống

- Chặn nộp nếu chưa `EKYC_ID`/`COUNTER_VERIFIED` (Q6 **b**).
- Chặn nộp nếu đã có `APPROVED` còn hiệu lực cùng type → 409 `ENTITLEMENT_ACTIVE_EXISTS` (REVIEW **R1 a**; `03` §4.5 EXCLUDE).
- Chặn nộp trùng `PENDING` cùng type → 409 `ENTITLEMENT_PENDING_EXISTS` (Q8 / PLAN).
- DOB đã có thì khóa, không ghi đè (`03` §6.1 + Q5 **a**).
- Phone mã hóa/hash (`unipass.passenger-pii.*`).
- Không đổi công thức cước / hold-release / DTi.

## 2.3 Phân tích tĩnh / động

- Thực thể: `tblEntitlementType`, `tblPassengerEntitlement`, `tblEntitlementEvidence`, cập nhật `tblPassenger`.
- Luồng: submit (chặn nếu PENDING trùng hoặc APPROVED còn hiệu lực — R1 **a**) → PENDING + evidence → review approve/reject → (PRIORITY) `hasValidPriorityEntitlement`.

## 2.4 Thiết kế lớp & CSDL

- Service: `PassengerEntitlementApplicationService`, `EntitlementReviewService`; mapper MapStruct; controllers passenger/review.
- Migration `V27__entitlement_evidence_and_review.sql`; seed SYS_ADMIN ← `ENTITLEMENT:REVIEW`.
- FE: `EntitlementApplyForm` trên profile; `EntitlementReviewPanel` tại `/entitlements/review`.

**Kết đoạn.** Thiết kế bám Answers Q1–Q12, R1 **a**, và `03` §4.4–4.6, tách nộp (passenger) khỏi duyệt (IAM).
