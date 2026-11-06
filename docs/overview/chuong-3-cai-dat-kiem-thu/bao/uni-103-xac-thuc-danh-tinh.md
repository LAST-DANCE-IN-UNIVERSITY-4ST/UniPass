Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-103
Nguồn tham chiếu: `.vibe/UNI-103/TEST.md`, `PLAN.md`, SPECS §6, `REVIEW.md` (F1 đã sửa)

# Chương 3 — Cài đặt và kiểm thử: Xác thực danh tính COUNTER (UNI-103)

## 3.1 Kiến trúc

API Đo dưới `API_BASE_PATH`: `/passengers/me/identity`, `/identities/**`. FE: `IdentityVerifySection` trên `/profile`, `IdentityReviewPanel` trên `/identity/review`.

## 3.2 Cài đặt Server API

`V28__passenger_identity_review.sql` (cột Review/Photo); `V29__passenger_identity_pending_unique.sql` (unique partial một `PENDING` / passenger); entity/repo/service/controller Identity; `IdNumberHasher` + `IdNumberEncryptor`; `PhotoStorageService.loadAsResource`. OpenAPI/docs: `docs/api/do.md` nhóm Identity.

## 3.3 Cài đặt Client UI

Profile: section xác thực + entitlement gated (`EntitlementApplyForm` default `verificationUnlocked=false`); nav staff `nav.identityReview`; i18n `identity.*`.

## 3.4 Test cases

| Id | Mô tả | Kết quả |
|---|---|---|
| T1 | EMAIL_OTP nộp CCCD+PNG → PENDING | Đạt |
| T2 | Nộp lần 2 khi PENDING → 409 | Đạt |
| T3 | EMAIL_OTP nộp entitlement → 422 | Đạt |
| T4 | Approve → COUNTER_VERIFIED + COUNTER_MANUAL | Đạt |
| T5 | Sau approve nộp entitlement OK | Đạt |
| T6 | Reject + reason; level không đổi | Đạt |
| T7 | Resubmit sau REJECTED | Đạt |
| T8 | Reject thiếu reason → 400 | Đạt |
| T9 | Approve không PENDING → 409 | Đạt |
| T10 | Passenger GET /identities → 403 | Đạt |
| T11 | PDF → 422 | Đạt |
| T12 | Download ảnh PhotoStorage | Đạt |
| T13 | EKYC_ID không bị hạ khi approve | Đạt |
| T14 | Profile khóa entitlement | Đạt |
| T15 | Màn `/identity/review` | Đạt |
| U1–U8 | Unit behaviors | Đạt |

Lệnh: `bash scripts/unipass.sh test IdentityVerificationScenarioTest,IdentityVerificationUnitTest` (21/21); Vitest identity (2/2); `npm run build` OK.

## 3.5 Giao diện kết quả

Passenger thấy form CCCD và cảnh báo khóa miễn giảm; sau duyệt thấy trạng thái đã xác thực. Staff duyệt trên `/identity/review`.

**Kết đoạn.** Toàn bộ T1–T15 và U1–U8 Đạt; Major F1 (unique PENDING) đã sửa bằng V29 — `KHỚP SPEC` theo SPECS §6.
