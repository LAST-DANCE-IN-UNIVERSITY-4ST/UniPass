# TEST — UNI-102

Spec: `.vibe/UNI-102/SPECS.md` APPROVED · PLAN: `PLAN.md`

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q1 a | function | GET entitlement-types (catalog seeded) | Chỉ mã RequiresEvidence=true, không FREE_ELDERLY/CHILD | Đạt | EntitlementApplicationScenarioTest#T1 | 06/11/2026 ea5435d |
| T2 | Q6 b | function | Passenger EMAIL_OTP nộp PRIORITY_STUDENT + ảnh | 422 — chưa EKYC_ID/COUNTER_VERIFIED | Đạt | EntitlementApplicationScenarioTest#T2 | 06/11/2026 ea5435d |
| T3 | Q5 a, Q10 a, Q1 a | function | Passenger COUNTER_VERIFIED; fullName, dob (lần đầu), phone, PRIORITY_STUDENT, IssuerName trường, 1 PNG | 201/200; ApprovalStatus=PENDING; SourceChannel=APP; 1 evidence; passenger FullName/Phone/DOB cập nhật | Đạt | EntitlementApplicationScenarioTest#T3 | 06/11/2026 ea5435d |
| T4 | Q10 a | function | Cùng hồ sơ upload ảnh thứ 2 / hoặc nộp thiếu ảnh | 422 file count/empty | Đạt | EntitlementApplicationScenarioTest#T4 | 06/11/2026 ea5435d |
| T5 | Q8 b, Q7 c | function | Staff SYS_ADMIN hoặc SUPPORT_AGENT approve PENDING | APPROVED; ReviewedBy/At set; ValidFrom=today; ValidTo=today+12m (STUDENT) | Đạt | EntitlementApplicationScenarioTest#T5 | 06/11/2026 ea5435d |
| T6 | Q9 a | function | Sau T5: `hasValidPriorityEntitlement(passenger, today)` | true (PRIORITY) | Đạt | EntitlementApplicationScenarioTest#T6 | 06/11/2026 ea5435d |
| T7 | Q8 b | function | Reject PENDING kèm RejectReason | REJECTED; RejectReason lưu | Đạt | EntitlementApplicationScenarioTest#T7 | 06/11/2026 ea5435d |
| T8 | Q8 | function | Reject không RejectReason | 400 | Đạt | EntitlementApplicationScenarioTest#T8 | 06/11/2026 ea5435d |
| T9 | Q3 b | function | Reviewer GET detail + download evidence | 200; bytes ảnh khớp sha | Đạt | EntitlementApplicationScenarioTest#T9 | 06/11/2026 ea5435d |
| T10 | Q7 | function | Passenger không có ENTITLEMENT:REVIEW gọi approve | 403 | Đạt | EntitlementApplicationScenarioTest#T10 | 06/11/2026 ea5435d |
| T11 | Q4 a / screen | screen | Profile: chọn PRIORITY_STUDENT → hiện tỉnh→trường; đối tượng khác ẩn cascade | UI đúng | Đạt | EntitlementApplyForm T11 loads evidence catalog and shows apply controls; university cascade data exists (Q4 a) | 06/11/2026 ea5435d |
| T12 | Q11 a / screen | screen | `/entitlements/review` với quyền: thấy PENDING, duyệt/từ chối | UI đúng | Đạt | EntitlementReviewPanel T12 lists PENDING applications with approve and reject controls | 06/11/2026 ea5435d |
| T13 | R1 a | function | Đã APPROVED còn hiệu lực cùng type → nộp lại | 409 ENTITLEMENT_ACTIVE_EXISTS | Đạt | EntitlementApplicationScenarioTest#T13 | 06/11/2026 ea5435d |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q6 b | VerificationLevel=EMAIL_OTP | submit | AppException verification | SPECS Q6 b | Cho nộp khi chưa eKYC |
| U2 | Q1 a | Type AutoDerivedFromDob=true | submit code đó | AppException type not allowed | Q1 a | Cho chọn FREE_ELDERLY |
| U3 | Q10 a | file `application/pdf` | submit | EVIDENCE_FILE_TYPE hoặc tương đương | Q10 a jpeg/png only | Nhận PDF |
| U4 | Q9 a | DefaultValidityMonths=12; approve today=2026-11-05 | approve | ValidTo=2027-11-05 | Q9 a + seeder 12 | ValidTo null nhầm |
| U5 | Q8 b | PENDING + reason "thiếu giấy" | reject | status REJECTED; reason đúng | Q8 b | Approve nhầm / mất reason |
| U6 | Q5 a | DOB đã có | submit dob khác | DOB không đổi (locked); vẫn tạo PENDING | `03` §6.1 + Q5 a | Ghi đè DOB |
| U7 | Mapper | Entity+type+evidence | toApplicationResponse | Đủ field DTO không null bắt buộc | PLAN Mapper | Hand-map lệch |
| U8 | R1 a | APPROVED còn hiệu lực cùng type | submit | ENTITLEMENT_ACTIVE_EXISTS | REVIEW R1 a | Nộp chồng → 500 lúc duyệt |

## Unit-test run

| Command | Result |
|---|---|
| `.\mvnw.cmd -B "-Dtest=EntitlementApplicationUnitTest" test` | 8/8 Đạt (U1–U8) |
| `.\mvnw.cmd -B "-Dtest=EntitlementApplicationScenarioTest,EntitlementApplicationUnitTest" test` | 19/19 Đạt (T1–T13 + U) |

## Run log

| When | Command | Note |
|---|---|---|
| 2026-11-05T23:55+07 | Docker postgres `127.0.0.1:5434`; `mvnw -Dtest=EntitlementApplicationScenarioTest,EntitlementApplicationUnitTest` | 17/17 pass after cleanup/clearing props/T5 login fix |
| 2026-11-05T23:47+07 | `npx vitest run tests/components/entitlement` | T11/T12 (+T11b) pass |
| 2026-11-05T23:57+07 | `node scripts/test-report.mjs UNI-102 --write` | T1–T12 Đạt; `--check` ok |
