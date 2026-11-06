# DELIVERY — UNI-102

## 1. Task summary

Passenger nộp hồ sơ miễn giảm/ưu tiên trên `/profile` (catalog RequiresEvidence, cascade tỉnh→trường SV, tên/DOB/SĐT + 1 ảnh JPEG/PNG); staff có `ENTITLEMENT:REVIEW` (SUPPORT_AGENT + SYS_ADMIN) duyệt/từ chối trên `/entitlements/review`. Flyway `V27` thêm `tblEntitlementEvidence` (P0 mở rộng Q3 **b**). Phone PII HMAC/AES. R1 **a**: chặn nộp khi còn `APPROVED` hiệu lực cùng loại → 409 `ENTITLEMENT_ACTIVE_EXISTS`. Sau APPROVED, FREE/PRIORITY hiện có tự áp (không đổi công thức cước).

## 2. Files staged

```text
.env.example
.vibe/UNI-102/DELIVERY.md
.vibe/UNI-102/PLAN.md
.vibe/UNI-102/REVIEW-2.md
.vibe/UNI-102/REVIEW.md
.vibe/UNI-102/SESSION.md
.vibe/UNI-102/SPECS.md
.vibe/UNI-102/TEST.md
docker-compose.yml
docs/database/00-danh-gia-va-pham-vi.md
docs/database/03-passenger-identity-entitlement.md
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/bao/uni-102-cap-nhat-mien-giam.md
docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-102-cap-nhat-mien-giam.md
docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-102-cap-nhat-mien-giam.md
frontend/src/app/(dashboard)/entitlements/review/page.tsx
frontend/src/app/(dashboard)/profile/page.tsx
frontend/src/components/layout/navConfig.ts
frontend/src/features/entitlement/components/EntitlementApplyForm.tsx
frontend/src/features/entitlement/components/EntitlementReviewPanel.tsx
frontend/src/features/entitlement/data/vnUniversities.ts
frontend/src/lib/api/apiClient.ts
frontend/src/lib/i18n/dictionaries/en.json
frontend/src/lib/i18n/dictionaries/vi.json
frontend/src/services/entitlementService.ts
frontend/src/types/entitlement.ts
frontend/tests/components/entitlement/EntitlementApplyForm.test.tsx
frontend/tests/components/entitlement/EntitlementReviewPanel.test.tsx
server/src/main/java/vn/unipass/config/AppConfig.java
server/src/main/java/vn/unipass/config/OpenApiConfig.java
server/src/main/java/vn/unipass/config/PassengerPiiProperties.java
server/src/main/java/vn/unipass/constant/ResponseMessage.java
server/src/main/java/vn/unipass/controller/EntitlementReviewController.java
server/src/main/java/vn/unipass/controller/PassengerEntitlementController.java
server/src/main/java/vn/unipass/database/EntitlementCatalogSeeder.java
server/src/main/java/vn/unipass/database/NamedDemoPassengerSeeder.java
server/src/main/java/vn/unipass/dto/request/entitlement/RejectEntitlementRequest.java
server/src/main/java/vn/unipass/dto/response/entitlement/EntitlementApplicationResponse.java
server/src/main/java/vn/unipass/dto/response/entitlement/EntitlementEvidenceResponse.java
server/src/main/java/vn/unipass/dto/response/entitlement/EntitlementTypeResponse.java
server/src/main/java/vn/unipass/entity/EntitlementEvidence.java
server/src/main/java/vn/unipass/entity/PassengerEntitlement.java
server/src/main/java/vn/unipass/exception/ErrorCode.java
server/src/main/java/vn/unipass/mapper/PassengerEntitlementMapper.java
server/src/main/java/vn/unipass/repository/EntitlementEvidenceRepository.java
server/src/main/java/vn/unipass/repository/PassengerEntitlementRepository.java
server/src/main/java/vn/unipass/security/PhoneEncryptor.java
server/src/main/java/vn/unipass/security/PhoneHasher.java
server/src/main/java/vn/unipass/service/EntitlementReviewService.java
server/src/main/java/vn/unipass/service/PassengerEntitlementApplicationService.java
server/src/main/java/vn/unipass/service/impl/EntitlementReviewServiceImpl.java
server/src/main/java/vn/unipass/service/impl/PassengerEntitlementApplicationServiceImpl.java
server/src/main/resources/application.properties
server/src/main/resources/db/migration/V27__entitlement_evidence_and_review.sql
server/src/test/java/vn/unipass/passenger/EntitlementApplicationScenarioTest.java
server/src/test/java/vn/unipass/passenger/EntitlementApplicationUnitTest.java
server/src/test/java/vn/unipass/passenger/EntitlementScenarioSupport.java
```

Không stage: `.env`, `.cursor/agent-gate.json`, `docs/api/` (export chưa chạy), `MyCardPanel.tsx` (ngoài PLAN — còn unstaged).

## 3. Commit message

```text
UNI-102: nộp và duyệt hồ sơ miễn giảm/ưu tiên (evidence + R1 chặn APPROVED)
```

## 4. Chạy / deploy

1. Điền `.env`: `PASSENGER_PHONE_PEPPER`, `PASSENGER_PHONE_AES_KEY` (xem `.env.example`).
2. `docker compose up -d postgres` (host port theo `POSTGRES_PORT`).
3. Server Flyway chạy `V27`; bật `SEED_ENTITLEMENT_CATALOG=true` nếu cần catalog.
4. FE: `cd frontend && npm run dev` — `/profile`, `/entitlements/review`.
5. (Tuỳ chọn) `unipass docs` để regenerate `docs/api/` khi JAVA_HOME sẵn sàng.

## 5. Env (tên, không giá trị)

| Name | Dùng |
|---|---|
| `PASSENGER_PHONE_PEPPER` | HMAC PhoneHash |
| `PASSENGER_PHONE_AES_KEY` | AES-256 key Base64 (32 bytes) |
| `SEED_ENTITLEMENT_CATALOG` | Seed catalog đối tượng |
| `SEED_DEMO_PASSENGER*` | Demo passenger COUNTER_VERIFIED (tuỳ chọn) |
| `EVIDENCE_MAX_*` / `SUPABASE_*` | Evidence storage (reuse clearing) |
| `POSTGRES_*` | DB |

## 6. Test results (step 4)

| Run | Result |
|---|---|
| `EntitlementApplicationScenarioTest` T1–T13 | 11/11 Đạt |
| `EntitlementApplicationUnitTest` U1–U8 | 8/8 Đạt |
| Vitest entitlement T11/T12 | Đạt |
| `npm run build` | OK |
| `test-report.mjs UNI-102` | T1–T13 Đạt, no blockers |
| REVIEW / REVIEW-2 | F1 Đã sửa (R1 a); REVIEW-2 **2/3** (`docs/api` stale) |
| SPECS §6 | `KHỚP SPEC` |

## 7. Thay đổi thiết kế cần báo team

- **Thêm** bảng `tblEntitlementEvidence` vào phạm vi P0 code (Q3 **b**) — ghi trong `docs/database/00-danh-gia-va-pham-vi.md`, `03-passenger-identity-entitlement.md` nhật ký, SPECS/DELIVERY.
- **Không** drop/rename/move cột/bảng cũ.
- Owner bảng hành khách: **Bảo**.
