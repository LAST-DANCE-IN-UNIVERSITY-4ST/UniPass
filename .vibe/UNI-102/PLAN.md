# PLAN — UNI-102 Cập nhật miễn giảm (profile) + duyệt admin

Spec: `.vibe/UNI-102/SPECS.md` APPROVED (`approve 1` 2026-11-05)
Frameworks: **Spring Boot** (`unipass-backend`, `unipass-spring-boot`, `unipass-clean-code`) + **Next.js** (`unipass-frontend`, `unipass-design-system`, i18n)
Mode: UniBot `auto`
Answers: Q1 **a** · Q2 **a** · Q3 **b** (P0 mở `tblEntitlementEvidence`) · Q4 **a** · Q5 **a** · Q6 **b** · Q7 **c** · Q8 **b** · Q9 **a** · Q10 **a** · Q11 **a** · Q12 **a**

## 1. Quyết định

| Id | Chốt |
|---|---|
| Q1 a | Select: `PRIORITY_STUDENT`, `FREE_POOR`, `FREE_DISABLED`, `FREE_MERIT`, `PRIORITY_IZ_WORKER` (RequiresEvidence). Không DOB-auto |
| Q2 a | Không cận nghèo |
| Q3 b | Migration `tblEntitlementEvidence` theo `03` §4.6; ghi nhật ký P0 trong `00` + `03` |
| Q4 a | FE JSON tỉnh→trường; `IssuerName` = tên trường; `IssuerReference` = mã SV (optional) |
| Q5 a | Nộp hồ sơ cập nhật `tblPassenger` FullName; DOB nếu chưa khóa; Phone Enc+Hash lần đầu/null |
| Q6 b | Chỉ nộp khi `EKYC_ID` \| `COUNTER_VERIFIED`. Demo: nâng `NamedDemoPassengerSeeder` → `COUNTER_VERIFIED` |
| Q7 c | Seed `ENTITLEMENT:REVIEW` cho SYS_ADMIN + SUPPORT_AGENT |
| Q8 b | APPROVED và REJECTED (+ RejectReason) |
| Q9 a | Không đổi công thức giá/tap; chỉ ghi APPROVED |
| Q10 a | 1 ảnh jpeg/png; max 5 MB (reuse `EvidenceFileStore` / validator type hẹp) |
| Q11 a | Form `/profile`; duyệt `/entitlements/review` |
| Q12 a | Spring scenario+unit; Vitest FE; không Playwright |

## 2. Functions

| Name | In | Out / errors | Spec |
|---|---|---|---|
| `listEvidenceRequiredTypes` | — | Catalog RequiresEvidence=true, exclude AutoDerivedFromDob | Q1 a |
| `listMyEntitlements` | caller passenger | Lịch sử hồ sơ + evidence meta | Q3 b |
| `submitEntitlementApplication` | code, fullName, dob, phone, issuer*, file | PENDING + 1 evidence; 422 nếu chưa EKYC/COUNTER; 422 type; 409 pending trùng type | Q1, Q5, Q6, Q10 |
| `listEntitlementApplications` | status filter, `ENTITLEMENT:REVIEW` | Danh sách kèm passenger + evidence | Q3 b, Q7 |
| `getEntitlementApplication` | id | Chi tiết + ảnh meta | Q3, Q7 |
| `downloadEntitlementEvidence` | id, evidenceId | Stream file | Q3, Q7, Q10 |
| `approveEntitlement` | id | PENDING→APPROVED; ValidFrom/To; Reviewed* | Q8, Q9 |
| `rejectEntitlement` | id, rejectReason | PENDING→REJECTED | Q8 |
| Phone PII | phone E.164-ish | PhoneHash HMAC; PhoneNumberEnc AES-GCM | Q5 a; `03` §6.4 |
| FE `EntitlementApplyForm` | profile | Select + cascade SV + upload | Q4, Q11 |
| FE `EntitlementReviewPage` | review route | List/detail/duyệt/từ chối + xem ảnh | Q7, Q8, Q11 |

## 3. Files

### Backend

| Path | Action |
|---|---|
| `server/.../db/migration/V27__entitlement_evidence_and_review.sql` | `tblEntitlementEvidence`; seed SYS_ADMIN←`ENTITLEMENT:REVIEW` |
| `docs/database/00-danh-gia-va-pham-vi.md` | P0: thêm `tblEntitlementEvidence` (Q3 b) + nhật ký |
| `docs/database/03-passenger-identity-entitlement.md` | Nhật ký: P0 code evidence (Q3 b) |
| `entity/PassengerEntitlement.java` | Đủ cột §4.5 |
| `entity/EntitlementEvidence.java` | §4.6 |
| `repository/EntitlementEvidenceRepository.java` | — |
| `repository/PassengerEntitlementRepository.java` | Query list/pending/by status |
| `security/PhoneHasher.java`, `security/PhoneEncryptor.java` | Q5 a |
| `config/PassengerPiiProperties.java` + `application.properties` + `.env.example` | `PASSENGER_PHONE_PEPPER`, `PASSENGER_PHONE_AES_KEY` |
| `service/PassengerEntitlementApplicationService.java` + `impl/` | Nộp / list mine |
| `service/EntitlementReviewService.java` + `impl/` | Duyệt / từ chối / list admin |
| `dto/request|response/entitlement/*` | — |
| `mapper/PassengerEntitlementMapper.java` | MapStruct |
| `controller/PassengerEntitlementController.java` | `/passengers/me/entitlements`, types |
| `controller/EntitlementReviewController.java` | `/entitlements/...` + `@PreAuthorize('ENTITLEMENT:REVIEW')` |
| `exception/ErrorCode.java`, `constant/ResponseMessage.java` | Mã lỗi / message mới |
| `database/EntitlementCatalogSeeder.java` | Thêm DISABLED/MERIT/IZ_WORKER; DefaultValidityMonths=12 cho STUDENT |
| `database/NamedDemoPassengerSeeder.java` | `COUNTER_VERIFIED` (Q6 b demo) |
| `config/OpenApiConfig.java` | Group Đo paths |

### Frontend

| Path | Action |
|---|---|
| `frontend/src/features/entitlement/data/vnUniversities.ts` | Tỉnh→trường demo (Q4 a) |
| `frontend/src/features/entitlement/components/EntitlementApplyForm.tsx` | Form profile |
| `frontend/src/features/entitlement/components/EntitlementReviewPanel.tsx` | Admin UI |
| `frontend/src/app/(dashboard)/entitlements/review/page.tsx` | Route Q11 a |
| `frontend/src/app/(dashboard)/profile/page.tsx` | Nhúng form |
| `frontend/src/services/entitlementService.ts` | API client |
| `frontend/src/components/layout/navConfig.ts` | Nav duyệt |
| `frontend/src/lib/i18n/dictionaries/{vi,en}.json` | Keys `entitlement.*`, `nav.entitlementReview` |
| `frontend/tests/components/entitlement/*.test.tsx` | Step 4 Vitest |

### Tests (step 4 only — không tạo ở step 3)

| Path | Role |
|---|---|
| `server/src/test/java/vn/unipass/passenger/EntitlementApplicationScenarioTest.java` | T-cases BE |
| `server/src/test/java/vn/unipass/passenger/EntitlementApplicationUnitTest.java` | U-cases BE |
| `frontend/tests/components/entitlement/EntitlementApplyForm.test.tsx` | T/U FE |

### Overview (step 4)

- `docs/overview/chuong-1-co-so/bao/uni-102-cap-nhat-mien-giam.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-102-cap-nhat-mien-giam.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-102-cap-nhat-mien-giam.md`

## 4. API docs

| Method | Path | Tag | Auth | Errors |
|---|---|---|---|---|
| GET | `/entitlement-types` | Entitlement | login passenger/staff | — |
| GET | `/passengers/me/entitlements` | Entitlement | passenger session | 404 |
| POST | `/passengers/me/entitlements` | Entitlement | passenger | 422 VERIFICATION / TYPE / FILE; 409 PENDING |
| GET | `/entitlements` | Entitlement | `ENTITLEMENT:REVIEW` | 403 |
| GET | `/entitlements/{id}` | Entitlement | `ENTITLEMENT:REVIEW` | 404 |
| GET | `/entitlements/{id}/evidence/{evidenceId}/download` | Entitlement | `ENTITLEMENT:REVIEW` | 404 |
| POST | `/entitlements/{id}/approve` | Entitlement | `ENTITLEMENT:REVIEW` | 404, 409 |
| POST | `/entitlements/{id}/reject` | Entitlement | `ENTITLEMENT:REVIEW` | 404, 400, 409 |

Group: `2-do`. Export `docs/api/` at step 4 (`unipass docs`).

## 5. Mapper

| Mapper | Method | Source → target |
|---|---|---|
| `PassengerEntitlementMapper` | `toApplicationResponse` | entity + type + evidence meta → DTO |
| `PassengerEntitlementMapper` | `toTypeResponse` | `EntitlementType` → DTO |

## 6. Test command (step 4)

```text
cd server && .\mvnw.cmd test -Dtest=EntitlementApplicationScenarioTest,EntitlementApplicationUnitTest
cd frontend && npm run test -- tests/components/entitlement
node scripts/test-report.mjs UNI-102 --write
```

## 7. Env (tên, không giá trị)

| Name | Dùng |
|---|---|
| `PASSENGER_PHONE_PEPPER` | HMAC PhoneHash (≥32 ký tự) |
| `PASSENGER_PHONE_AES_KEY` | AES-256 key Base64 32 bytes cho PhoneNumberEnc |
| (đã có) evidence storage / max size | Reuse clearing `EvidenceStorage` |

## 8. Hằng số

| Name | Value | Oracle |
|---|---|---|
| Max ảnh / hồ sơ | 1 | Q10 a |
| Content types | `image/jpeg`, `image/png` | Q10 a |
| Max size | 5 MB (cùng `EvidenceProperties` nếu đã 5MB) | Q10 a |
| Student ValidTo | `ValidFrom + 12 months` khi DefaultValidityMonths=12 | Q9 a + seeder |
| Verification nộp | `EKYC_ID`, `COUNTER_VERIFIED` | Q6 b |
