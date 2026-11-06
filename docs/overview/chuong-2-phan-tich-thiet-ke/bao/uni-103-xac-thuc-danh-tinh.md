Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-103
Nguồn tham chiếu: `.vibe/UNI-103/SPECS.md` Answers Q1–Q12, `PLAN.md`, `docs/database/03` §4.2 §7 (nhật ký Q1 **a**, Q6 **a** / V29)

# Chương 2 — Phân tích thiết kế: Xác thực danh tính COUNTER (UNI-103)

## 2.1 Yêu cầu chức năng

- Passenger: xem trạng thái; nộp số CCCD + 1 ảnh JPEG/PNG ≤5 MB; nộp lại sau `REJECTED`.
- Staff/admin (`ENTITLEMENT:REVIEW`): liệt kê, xem ảnh, duyệt / từ chối (bắt buộc `RejectReason`).
- Sau duyệt: `VerificationLevel = COUNTER_VERIFIED` (không hạ nếu đã `EKYC_ID`); form entitlement trên Profile được mở.

## 2.2 Nghiệp vụ / hệ thống

- Pending chỉ trên `ReviewStatus` của `tblPassengerIdentity`; giữ `EMAIL_OTP`/`PHONE_OTP` đến khi duyệt (Q4 **a**).
- Schema mở rộng Q1 **a**: `PhotoStorageKey`, `PhotoSha256`, `ReviewStatus`, `RejectReason` (migration `V28`).
- Tối đa một hàng `PENDING` / passenger: check service + unique partial `UX_tblPassengerIdentity_Passenger_Pending` (`V29`, Q6 **a**).
- Ảnh qua `PhotoStorageService`, không `EvidenceStorage` (Q2 **b**).
- Demo chỉ `IdentityType = CCCD` (Q12 **b**).
- FE: `EntitlementApplyForm` mặc định `verificationUnlocked = false` (fail-closed, Q10 **a**); Profile truyền `true` khi đủ ngưỡng.

## 2.3 Phân tích tĩnh / động

Luồng: `POST /passengers/me/identity` → `PENDING` → `POST /identities/{id}/approve|reject` → (approve) cập nhật passenger + `VerifiedMethod=COUNTER_MANUAL`. FE Profile khóa `EntitlementApplyForm` khi `verifiedEnoughForEntitlement = false`.

## 2.4 Lớp thiết kế & CSDL

Controller → Service → Repository → `PassengerIdentity` / `Passenger`; MapStruct `PassengerIdentityMapper`; lỗi `ErrorCode.IDENTITY_*`. Nhật ký thiết kế ghi trong `03` §7 (UNI-103 Q1 **a**; Q6 **a** / REVIEW F1 → V29).

**Kết đoạn.** Thiết kế bám Answers Q1–Q12 và tái dùng IAM entitlement review.
