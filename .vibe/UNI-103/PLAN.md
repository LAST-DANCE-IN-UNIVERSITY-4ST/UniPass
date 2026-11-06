# PLAN — UNI-103 Xác thực danh tính (ảnh → duyệt → COUNTER_VERIFIED)

Spec: `.vibe/UNI-103/SPECS.md` APPROVED (`approve 1` 2026-11-06)
Frameworks: **Spring Boot** (`unipass-backend`, `unipass-spring-boot`, `unipass-clean-code`) + **Next.js** (`unipass-frontend`, `unipass-design-system`, i18n)
Mode: UniBot `auto`
Answers: Q1 **a** · Q2 **b** · Q3 **a** · Q4 **a** · Q5 **a** · Q6 **a** · Q7 **a** · Q8 **a** (+ Profile binding) · Q9 **a** · Q10 **a** · Q11 **a** · Q12 **b**

## 1. Quyết định

| Id | Chốt |
|---|---|
| Q1 a | Mở rộng `tblPassengerIdentity`: `PhotoStorageKey`, `PhotoSha256`, `ReviewStatus` (PENDING/APPROVED/REJECTED), `RejectReason`; nhật ký `03` |
| Q2 b | Ảnh qua `PhotoStorageService` / `PHYSICAL_CARD_UPLOAD_DIR` (**không** EvidenceStorage); thêm `loadAsResource` để staff xem ảnh |
| Q3 a | Duyệt identity tái dùng `ENTITLEMENT:REVIEW` (SUPPORT_AGENT + SYS_ADMIN) |
| Q4 a | Giữ EMAIL_OTP/PHONE_OTP đến khi duyệt; pending chỉ trên identity.ReviewStatus |
| Q5 a | Form: ảnh + IdentityType + số giấy tờ → hash/enc/last4 |
| Q6 a | Duyệt + từ chối (RejectReason bắt buộc); nộp lại sau REJECTED; tối đa 1 PENDING / passenger |
| Q7 a | 1 ảnh JPEG/PNG; max 5 MB |
| Q8 a | Profile: section xác thực; form miễn giảm disabled; staff route `/identity/review` |
| Q9 a | Duyệt → `COUNTER_VERIFIED` + `VerifiedMethod=COUNTER_MANUAL`; không EKYC_ID; không hạ nếu đã EKYC_ID |
| Q10 a | FE khóa entitlement đến khi EKYC_ID/COUNTER_VERIFIED; đã đủ ngưỡng → chỉ hiện trạng thái đã xác thực |
| Q11 a | Spring scenario+unit; Vitest FE; không Playwright |
| Q12 b | Demo chỉ `CCCD` (cố định IdentityType=CCCD) |

## 2. Functions

| Name | In | Out / errors | Spec |
|---|---|---|---|
| `getMyIdentityStatus` | caller passenger | verificationLevel + latest identity meta (last4, reviewStatus) | Q4, Q10 |
| `submitIdentityVerification` | idNumber, photo (CCCD) | PENDING identity; 409 pending/đã verified; 422 file | Q1, Q5, Q6, Q7, Q12 |
| `listIdentityReviews` | reviewStatus?, `ENTITLEMENT:REVIEW` | Hàng đợi | Q3, Q8 |
| `getIdentityReview` | id | Chi tiết + last4 (không raw id) | Q3 |
| `downloadIdentityPhoto` | id | Stream ảnh từ PhotoStorage | Q2, Q3 |
| `approveIdentity` | id | APPROVED + COUNTER_VERIFIED + COUNTER_MANUAL | Q9 |
| `rejectIdentity` | id, reason | REJECTED + RejectReason | Q6 |
| FE `IdentityVerifySection` | `/profile` | Upload + trạng thái | Q8, Q10, Q12 |
| FE `IdentityReviewPanel` | `/identity/review` | List/duyệt/từ chối + xem ảnh | Q3, Q6, Q8 |
| FE entitlement gate | Profile | Disable `EntitlementApplyForm` nếu chưa EKYC/COUNTER | Q10 |

## 3. Files

### Backend (production — step 3)

| Path | Action |
|---|---|
| `server/.../db/migration/V28__passenger_identity_review.sql` | ALTER `tblPassengerIdentity` + CK ReviewStatus |
| `docs/database/03-passenger-identity-entitlement.md` | §4.2 cột mới + nhật ký §7 (Q1 a) |
| `entity/PassengerIdentity.java` | Entity đầy đủ |
| `enums/IdentityType.java`, `IdentityReviewStatus.java`, `IdentityVerifiedMethod.java` | Enums |
| `repository/PassengerIdentityRepository.java` | Queries pending / by passenger |
| `security/IdNumberEncryptor.java` | AES-GCM IdNumberEnc; tái dùng `PASSENGER_PHONE_AES_KEY` |
| `service/PhotoStorageService.java` + `LocalPhotoStorageService` | Thêm `loadAsResource(key)` |
| `service/PassengerIdentityApplicationService.java` + `impl/` | Nộp / status của tôi |
| `service/IdentityReviewService.java` + `impl/` | List/duyệt/từ chối/download |
| `dto/response/identity/*`, `dto/request/identity/RejectIdentityRequest.java` | DTO |
| `mapper/PassengerIdentityMapper.java` | MapStruct |
| `controller/PassengerIdentityController.java` | `/passengers/me/identity` |
| `controller/IdentityReviewController.java` | `/identities/...` + `@PreAuthorize ENTITLEMENT:REVIEW` |
| `exception/ErrorCode.java`, `constant/ResponseMessage.java` | Mã mới |
| `config/OpenApiConfig.java` | Tag Identity + path `/identities/**` group 2-do |

### Frontend (production — step 3 / 3a)

| Path | Action |
|---|---|
| `frontend/src/features/identity/components/IdentityVerifySection.tsx` | Form Profile |
| `frontend/src/features/identity/components/IdentityReviewPanel.tsx` | Staff UI |
| `frontend/src/app/(dashboard)/identity/review/page.tsx` | Route Q8 a |
| `frontend/src/app/(dashboard)/profile/page.tsx` | Nhúng IdentityVerifySection; entitlement gated |
| `frontend/src/features/entitlement/components/EntitlementApplyForm.tsx` | Nhận `disabled` / verificationLevel |
| `frontend/src/services/identityService.ts` | API client |
| `frontend/src/types/identity.ts` | DTO |
| `frontend/src/components/layout/navConfig.ts` | Nav `/identity/review` |
| `frontend/src/lib/i18n/dictionaries/{vi,en}.json` | `identity.*`, `nav.identityReview` |

### Tests (step 4 only)

| Path | Role |
|---|---|
| `server/src/test/java/vn/unipass/passenger/IdentityVerificationScenarioTest.java` | T-cases |
| `server/src/test/java/vn/unipass/passenger/IdentityVerificationUnitTest.java` | U-cases |
| `frontend/tests/components/identity/*.test.tsx` | Vitest |

### Overview (step 4)

- `docs/overview/chuong-1-co-so/bao/uni-103-xac-thuc-danh-tinh.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-103-xac-thuc-danh-tinh.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-103-xac-thuc-danh-tinh.md`

### Schema change log (Q1 a — bắt buộc)

- `docs/database/03` nhật ký + mô tả cột mới
- Overview ch.2 (step 4) + `DELIVERY.md` (step 5) ghi cùng Answer Q1 a

## 4. API docs

| Method | Path | Tag | Auth | Errors |
|---|---|---|---|---|
| GET | `/passengers/me/identity` | Identity | passenger | 404 |
| POST | `/passengers/me/identity` | Identity | passenger multipart | 409 PENDING/ALREADY; 422 FILE; 400 ID |
| GET | `/identities` | Identity | `ENTITLEMENT:REVIEW` | 403 |
| GET | `/identities/{id}` | Identity | `ENTITLEMENT:REVIEW` | 404 |
| GET | `/identities/{id}/photo/download` | Identity | `ENTITLEMENT:REVIEW` | 404 |
| POST | `/identities/{id}/approve` | Identity | `ENTITLEMENT:REVIEW` | 404, 409 |
| POST | `/identities/{id}/reject` | Identity | `ENTITLEMENT:REVIEW` | 400, 404, 409 |

Group: `2-do`. Export `docs/api/` at step 4.

## 5. Mapper

| Mapper | Method | Source → target |
|---|---|---|
| `PassengerIdentityMapper` | `toStatusResponse` | identity + passenger.verificationLevel → DTO |
| `PassengerIdentityMapper` | `toReviewResponse` | identity + passenger FullName → DTO |

## 6. Test command (step 4)

```text
cd server && ./mvnw test -Dtest=IdentityVerificationScenarioTest,IdentityVerificationUnitTest
cd frontend && npm run test -- tests/components/identity
node scripts/test-report.mjs UNI-103 --write
```

## 7. Env (tên, không giá trị)

| Name | Dùng |
|---|---|
| `PHYSICAL_CARD_UPLOAD_DIR` | Ảnh identity (Q2 b) |
| `PHYSICAL_CARD_ID_NUMBER_PEPPER` | HMAC IdNumberHash (reuse IdNumberHasher) |
| `PASSENGER_PHONE_AES_KEY` | AES-GCM IdNumberEnc (cùng khóa PII passenger) |

## 8. Hằng số

| Name | Value | Oracle |
|---|---|---|
| IdentityType demo | `CCCD` | Q12 b |
| Max ảnh | 1; jpeg/png; 5 MB | Q7 a |
| VerifiedMethod on approve | `COUNTER_MANUAL` | Q9 a |
| VerificationLevel on approve | `COUNTER_VERIFIED` (không ghi EKYC_ID) | Q9 a |
| Review permission | `ENTITLEMENT:REVIEW` | Q3 a |
