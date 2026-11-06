# TEST — UNI-103

Spec: `.vibe/UNI-103/SPECS.md` · Plan: `PLAN.md`

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q5 a, Q7 a, Q12 b | function | Passenger EMAIL_OTP nộp CCCD + số + 1 PNG ≤5MB | 200; ReviewStatus=PENDING; PhotoStorageKey set; VerificationLevel vẫn EMAIL_OTP | Đạt | IdentityVerificationScenarioTest#T1 | 06/11/2026 924fafd |
| T2 | Q6 a | function | Cùng passenger nộp lần 2 khi còn PENDING | 409 IDENTITY_PENDING_EXISTS | Đạt | IdentityVerificationScenarioTest#T2 | 06/11/2026 924fafd |
| T3 | Q10 / UNI-102 Q6 b | function | EMAIL_OTP gọi POST entitlements | 422 ENTITLEMENT_VERIFICATION_REQUIRED | Đạt | IdentityVerificationScenarioTest#T3 | 06/11/2026 924fafd |
| T4 | Q9 a | function | Staff ENTITLEMENT:REVIEW approve PENDING | ReviewStatus=APPROVED; VerifiedMethod=COUNTER_MANUAL; passenger COUNTER_VERIFIED | Đạt | IdentityVerificationScenarioTest#T4 | 06/11/2026 924fafd |
| T5 | Q9 a + T3 | function | Sau approve, passenger nộp entitlement (type RequiresEvidence) | Không còn 422 VERIFICATION (pass assertVerifiedEnough) | Đạt | IdentityVerificationScenarioTest#T5 | 06/11/2026 924fafd |
| T6 | Q6 a | function | Reject PENDING với RejectReason | REJECTED + reason; VerificationLevel không đổi | Đạt | IdentityVerificationScenarioTest#T6 | 06/11/2026 924fafd |
| T7 | Q6 a | function | Sau REJECTED, passenger nộp lại CCCD+ảnh | 200 PENDING mới | Đạt | IdentityVerificationScenarioTest#T7 | 06/11/2026 924fafd |
| T8 | Q6 a | function | Reject thiếu reason | 400 IDENTITY_REJECT_REASON_REQUIRED | Đạt | IdentityVerificationScenarioTest#T8 | 06/11/2026 924fafd |
| T9 | Q9 a | function | Approve khi không PENDING | 409 IDENTITY_NOT_PENDING | Đạt | IdentityVerificationScenarioTest#T9 | 06/11/2026 924fafd |
| T10 | Q3 a | function | Passenger không quyền gọi GET /identities | 403 | Đạt | IdentityVerificationScenarioTest#T10 | 06/11/2026 924fafd |
| T11 | Q7 a | function | Upload PDF / >5MB | 422 IDENTITY_PHOTO_INVALID | Đạt | IdentityVerificationScenarioTest#T11 | 06/11/2026 924fafd |
| T12 | Q2 b, Q3 | function | Staff download photo của PENDING | 200 image bytes từ PhotoStorage | Đạt | IdentityVerificationScenarioTest#T12 | 06/11/2026 924fafd |
| T13 | Q9 a | function | Passenger đã EKYC_ID được approve identity khác | VerificationLevel vẫn EKYC_ID (không hạ) | Đạt | IdentityVerificationScenarioTest#T13 | 06/11/2026 924fafd |
| T14 | Q8 a, Q10 a | screen | Profile passenger chưa verified | Section identity hiện; form entitlement disabled | Đạt | IdentityVerifySection + entitlement lock (T14) T14 shows identity section and locks entitlement when not verified | 06/11/2026 924fafd |
| T15 | Q8 a | screen | `/identity/review` staff | List PENDING + duyệt/từ chối | Đạt | IdentityReviewPanel (T15) T15 lists PENDING identity and shows approve/reject actions | 06/11/2026 924fafd |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q4 a, Q1 a | Passenger EMAIL_OTP; submit OK | submitIdentity | ReviewStatus PENDING; level vẫn EMAIL_OTP | Q4 a | Set COUNTER sớm khi mới nộp |
| U2 | Q9 a | Identity PENDING | approve | COUNTER_VERIFIED + COUNTER_MANUAL + VerifiedAt set | Q9 a | Ghi EKYC_ID hoặc bỏ VerifiedMethod |
| U3 | Q9 a | Passenger EKYC_ID + identity PENDING | approve | Level vẫn EKYC_ID | Q9 a | Hạ level xuống COUNTER |
| U4 | Q6 a | Identity PENDING | reject với reason | REJECTED; level không đổi | Q6 a | Approve nhầm / đổi level |
| U5 | Q6 a | Đã có PENDING | submit lần 2 | IDENTITY_PENDING_EXISTS | Q6 a | Cho nhiều PENDING |
| U6 | Q7 a | File không jpeg/png hoặc >5MB | submit | IDENTITY_PHOTO_INVALID | Q7 a | Nhận PDF |
| U7 | Q12 b | IdentityType ≠ CCCD | submit | IDENTITY_TYPE_NOT_ALLOWED | Q12 b | Cho PASSPORT trong demo |
| U8 | Mapper toStatusResponse | Entity + level | map | DTO last4 + reviewStatus + verificationLevel | PLAN §5 | Hand-written toResponse |

## Unit-test run

| Command | Result |
|---|---|
| `bash scripts/unipass.sh test IdentityVerificationUnitTest` | 8/8 Đạt (U1–U8) |
| `bash scripts/unipass.sh test IdentityVerificationScenarioTest,IdentityVerificationUnitTest` | 21/21 Đạt |
| `nvm use 22 && cd frontend && npm run test:report -- tests/components/identity` | 2/2 Đạt (T14, T15) |
| `cd frontend && npm run build` | OK |
