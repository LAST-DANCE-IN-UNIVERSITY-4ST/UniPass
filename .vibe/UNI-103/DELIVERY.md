# DELIVERY — UNI-103

## 1. Task summary

Passenger xác thực danh tính bằng ảnh CCCD trên Profile → staff/admin (`ENTITLEMENT:REVIEW`) duyệt trên `/identity/review` → gán `VerificationLevel = COUNTER_VERIFIED` và `VerifiedMethod = COUNTER_MANUAL`. Form miễn giảm (UNI-102) khóa đến khi đã `EKYC_ID`/`COUNTER_VERIFIED`. Ảnh lưu qua `PhotoStorageService` / `PHYSICAL_CARD_UPLOAD_DIR`. Schema: cột review/photo trên `tblPassengerIdentity` (V28) + unique partial 1 PENDING/passenger (V29). Không invent `EKYC_ID` / NFC eKYC.

## 2. Files staged

### Backend
- `server/src/main/resources/db/migration/V28__passenger_identity_review.sql`
- `server/src/main/resources/db/migration/V29__passenger_identity_pending_unique.sql`
- `server/src/main/java/vn/unipass/entity/PassengerIdentity.java`
- `server/src/main/java/vn/unipass/enums/IdentityType.java`
- `server/src/main/java/vn/unipass/enums/IdentityReviewStatus.java`
- `server/src/main/java/vn/unipass/enums/IdentityVerifiedMethod.java`
- `server/src/main/java/vn/unipass/repository/PassengerIdentityRepository.java`
- `server/src/main/java/vn/unipass/security/IdNumberEncryptor.java`
- `server/src/main/java/vn/unipass/service/PhotoStorageService.java`
- `server/src/main/java/vn/unipass/service/impl/LocalPhotoStorageService.java`
- `server/src/main/java/vn/unipass/service/PassengerIdentityApplicationService.java`
- `server/src/main/java/vn/unipass/service/impl/PassengerIdentityApplicationServiceImpl.java`
- `server/src/main/java/vn/unipass/service/IdentityReviewService.java`
- `server/src/main/java/vn/unipass/service/impl/IdentityReviewServiceImpl.java`
- `server/src/main/java/vn/unipass/dto/request/identity/RejectIdentityRequest.java`
- `server/src/main/java/vn/unipass/dto/response/identity/PassengerIdentityStatusResponse.java`
- `server/src/main/java/vn/unipass/dto/response/identity/IdentityReviewResponse.java`
- `server/src/main/java/vn/unipass/mapper/PassengerIdentityMapper.java`
- `server/src/main/java/vn/unipass/controller/PassengerIdentityController.java`
- `server/src/main/java/vn/unipass/controller/IdentityReviewController.java`
- `server/src/main/java/vn/unipass/exception/ErrorCode.java`
- `server/src/main/java/vn/unipass/constant/ResponseMessage.java`
- `server/src/main/java/vn/unipass/config/OpenApiConfig.java`

### Frontend
- `frontend/src/features/identity/components/IdentityVerifySection.tsx`
- `frontend/src/features/identity/components/IdentityReviewPanel.tsx`
- `frontend/src/app/(dashboard)/identity/review/page.tsx`
- `frontend/src/app/(dashboard)/profile/page.tsx`
- `frontend/src/features/entitlement/components/EntitlementApplyForm.tsx`
- `frontend/src/services/identityService.ts`
- `frontend/src/types/identity.ts`
- `frontend/src/components/layout/navConfig.ts`
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`

### Tests
- `server/src/test/java/vn/unipass/passenger/IdentityVerificationScenarioTest.java`
- `server/src/test/java/vn/unipass/passenger/IdentityVerificationUnitTest.java`
- `server/src/test/java/vn/unipass/passenger/EntitlementScenarioSupport.java` (cleanup `tblPassengerIdentity`)
- `frontend/tests/components/identity/IdentityVerifySection.test.tsx`
- `frontend/tests/components/identity/IdentityReviewPanel.test.tsx`

### Docs
- `docs/database/03-passenger-identity-entitlement.md`
- `docs/overview/00-muc-luc.md`
- `docs/overview/chuong-1-co-so/bao/uni-103-xac-thuc-danh-tinh.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-103-xac-thuc-danh-tinh.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-103-xac-thuc-danh-tinh.md`
- `docs/api/do.md`
- `docs/api/openapi.json`

### Task log
- `.vibe/UNI-103/` (toàn bộ: SESSION, SPECS, PLAN, TEST, DELIVERY, REVIEW, REVIEW-2)

**Không stage:** `.env`, `.cursor/agent-gate.json`, `frontend/package.json` / `package-lock.json` (nhiễu môi trường Vitest/rolldown, không thuộc PLAN).

## 3. Commit message

```text
UNI-103: xác thực danh tính COUNTER qua ảnh CCCD và duyệt staff
```

## 4. Deploy / chạy

1. Đảm bảo `.env` có các biến mục 5 (đã dùng physical-card + passenger PII từ trước).
2. `bash scripts/unipass.sh` (hoặc start Postgres + Spring) để Flyway chạy `V28`, `V29`.
3. Frontend: `cd frontend && npm run dev` (Node ≥ 20.19 hoặc 22 khuyến nghị cho Vitest/build).
4. Passenger: `/profile` → section xác thực → staff `/identity/review` (cần `ENTITLEMENT:REVIEW`).

## 5. Env (tên, không giá trị)

| Name | Dùng |
|---|---|
| `PHYSICAL_CARD_UPLOAD_DIR` | Thư mục ảnh identity (Q2 b) |
| `PHYSICAL_CARD_ID_NUMBER_PEPPER` | HMAC IdNumberHash |
| `PASSENGER_PHONE_AES_KEY` | AES-GCM IdNumberEnc (tái dùng khóa PII) |
| `PASSENGER_PHONE_PEPPER` | (đã có UNI-102; không đổi trong task) |
| `API_BASE_PATH` | Prefix API |
| `SEED_STAFF_EMAIL_DOMAIN` / `SEED_STAFF_PASSWORD` | Test/staff login demo |

## 6. Step 4 test results

| Suite | Result |
|---|---|
| `IdentityVerificationScenarioTest` | 13/13 Đạt (T1–T13) |
| `IdentityVerificationUnitTest` | 8/8 Đạt (U1–U8) |
| Vitest identity | T14, T15 Đạt |
| `test-report.mjs UNI-103` | 15/15 Đạt |
| `npm run build` | OK |
| `unipass.sh docs` | export=ok, check=ok |
| REVIEW-2 | 3/3 |
| SPECS §6 | `KHỚP SPEC` |

## 7. Thay đổi thiết kế cần báo team

- **Không drop/rename/move** bảng/cột cũ.
- **Thêm cột** trên `tblPassengerIdentity` (Q1 **a**): `PhotoStorageKey`, `PhotoSha256`, `ReviewStatus`, `RejectReason` — ghi `docs/database/03` §4.2 + §7, overview ch.2, SPECS.
- **Thêm index** unique partial PENDING (Q6 **a** / REVIEW F1): `UX_tblPassengerIdentity_Passenger_Pending` — nhật ký `03` §7.
- Owner bảng: **Bảo (Đo)**.
