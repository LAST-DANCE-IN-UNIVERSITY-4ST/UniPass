# REVIEW-2 — UNI-103 (round 2 / light score)

Skill: `unipass-review` + `references/checklist.md`.  
Đã đọc lại (không tin verdict round 1): `.vibe/UNI-103/{SPECS,PLAN,TEST,REVIEW}.md`; `docs/overview/chuong-{1,2,3}-*/bao/uni-103-xac-thuc-danh-tinh.md`; `docs/database/03` §4.2 §7; `docs/api/do.md` Identity; mã sau F1/F4 (`V29__passenger_identity_pending_unique.sql`, `PassengerIdentityApplicationServiceImpl`, `IdentityReviewServiceImpl`, `EntitlementApplyForm.tsx`).

Điểm nhẹ (tham khảo, **không** chặn `approve 4`): **3/3**

---

## Tiêu chí

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker/Major của `REVIEW.md` đã sửa trong mã hoặc docs, hoặc có Answer người | **Đạt** | Round 1: không Blocker; chỉ Major F1 (unique partial PENDING). Đã có `V29__passenger_identity_pending_unique.sql:3-6` + nhật ký `03` §7 (`docs/database/03-passenger-identity-entitlement.md:245`); SPECS §6.2 F1 «Đã sửa» (`SPECS.md:119`). F4 là Minor (fail-closed) cũng đã sửa (`EntitlementApplyForm.tsx:32`) — ngoài phạm vi tiêu chí nhưng khớp ghi chú docs. |
| 2 | Mọi câu behavior `SPECS.md` truy được mã + hàng `TEST.md` Đạt | **Đạt** | Bảng truy vết `SPECS.md:84-95` (Q1–Q10 + mapper) → mã + T/U; `TEST.md:9-23` T1–T15 Đạt, `TEST.md:40-45` U1–U8 Đạt (21/21 + Vitest 2/2). Luồng chính: submit giữ level (`PassengerIdentityApplicationServiceImpl.java:66-75`, T1/U1); approve `COUNTER_VERIFIED` + `COUNTER_MANUAL`, không hạ `EKYC_ID` (`IdentityReviewServiceImpl.java:105-119`, T4/T13/U2/U3); `@PreAuthorize ENTITLEMENT:REVIEW` (`IdentityReviewController.java:40+`, T10). |
| 3 | `docs/overview/`, SPECS §6 và `docs/api/` khớp mã hiện tại | **Đạt** | Overview ch.1 V29 (`chuong-1-.../uni-103-xac-thuc-danh-tinh.md:23`); ch.2 unique PENDING + F4 fail-closed (`chuong-2-...:19-22`); ch.3 V28+V29 + T/U Đạt + `KHỚP SPEC` (`chuong-3-...:15-19`, `48`). SPECS §6 kết luận `KHỚP SPEC` (`SPECS.md:82`). API Identity trong `docs/api/do.md:432-444` khớp PLAN §4 (`/passengers/me/identity`, `/identities/**`). |

**Tổng: 3/3**

---

## Phát hiện mới (round 1 bỏ sót hoặc còn mở) — bảng kiểu §6.2

Không có Blocker/Major mới. Minor đã ghi round 1 (F2, F3, F5, F6) vẫn mở — không làm hỏng tiêu chí 1.

| # | Mức | Loại | Vị trí | Spec | Tình huống | Ghi chú |
|---|---|---|---|---|---|---|
| N1 | Minor | Tài liệu | `TEST.md:36` U7 Then «IDENTITY_TYPE_NOT_ALLOWED» vs `IdentityVerificationUnitTest.java:236-262` (assert persist CCCD + enum tồn tại) | Q12 b | Hàng U7 Result Đạt nhưng Then vẫn mô tả throw mã lỗi; mã demo cố định CCCD, không nhận type client (đã F6) | Cập nhật Then/U7 cho khớp «submit luôn CCCD» nếu muốn tài liệu sạch; không chặn điểm |

Không phát hiện lệch CRITICAL mới so với Answers Q1–Q12 / R1–R4.

---

## Câu hỏi cho người

Không có mục CRITICAL chưa trả lời bắt buộc trước `approve 4`.

(Ghi chú không chặn từ round 1 vẫn đúng nếu muốn chỉnh sau: approve gọi `clearPrimaryForPassenger` + `setPrimary(true)` — `IdentityReviewServiceImpl.java:111-112` — trong khi Q9 **a** chỉ nêu VerificationLevel / VerifiedMethod / VerifiedBy; cột `IsPrimary` có trong `03` §4.2.)

---

## Tóm tắt

Sau F1 (V29) và F4 (fail-closed), không còn Blocker/Major mở; T1–T15 và U1–U8 Đạt; overview + SPECS §6 + `docs/api/do.md` khớp mã. Điểm nhẹ **3/3**. Không tiêu chí **Chưa đạt**.
