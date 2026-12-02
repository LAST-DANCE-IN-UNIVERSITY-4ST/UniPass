# TEST: UNI-97

Command (Java): `bash scripts/unipass.sh test GuardScenarioTest,GuardCalculatorTest,FraudAlertReviewScenarioTest,AiGuardModelScenarioTest,IamSeedScenarioTest,SchemaMigrationTest,TapRideScenarioTest`
Command (Python): `cd api && pip install -e ".[dev]" && pytest tests/domain/test_guard_*.py tests/test_guard_api.py`
Command (Frontend): `cd frontend && npx tsc --noEmit` (bước 3a), rồi `npm run lint`, `npx vitest run tests/features/aiModels/guardView.test.ts`

Nguồn số liệu mong đợi: ô Answer trong `SPECS.md` (Q7, Q8, Q9, Q12, Q13, Q14, Q19, Q21, Q27, Q31, Q32, Q33, Q35, Q37, Q39), `docs/specs/tuan-anh/de-xuat-ai-unipass-guard.md` §3.5, §3.6, §3.7, §4.1 (ví dụ tính tay, đã đối chiếu bằng Python ở `uni-97-huong-dan-tong-hop.md`). **Không có số tiền, cước hay phân bổ trong task này**, nên không bắt buộc ca khóa 8.595, bus hold/release, 216.585 + 83.415. Bất biến tiền được kiểm ở T3.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T1 | Q9, Q27 b | function | Chấm lô cho N = 3.090 thẻ, k = 20 | τ = 1 − 20 ÷ 3.090 = 0,9935 (làm tròn 4 chữ số) | Chưa test | Chỉ có bản cỡ nhỏ: k = 5, N = 72 (GuardScoringScenarioTest). Số 0,9935 do GuardCalculatorTest.u5Tau kiểm | |
| T2 | Q8, Q29 a | function | Bộ chấm giả trả điểm 0,9934 / 0,9936 / 0,9990 / 0,9995 với τ = 0,9935 | 0,9934: không cảnh báo. 0,9936: `MEDIUM`. 0,9990 và 0,9995: `HIGH` | Chưa test | | |
| T3 | UP-AI-04, UP-AI-05 | function | Chạy chấm lô khi có ví, sổ cái, chuyến | Không dòng sổ cái mới, số dư không đổi, `tblRide` không đổi; không khóa ngoại nào từ bảng tiền sang `tblAiLabel`, `tblFraudAlertRide`, `tblAiFeatureSnapshot` | Chưa test | | |
| T4 | srs-10b §3.2 | function | FastAPI tắt, rồi quẹt thẻ ở cổng | Quẹt vẫn `ALLOW`. Chấm lô trả `AI_SCORER_UNAVAILABLE` (503), có log lỗi, không ghi cảnh báo | Chưa test | | |
| T5 | Q9 (k = 20) | function | 30 thẻ có điểm ≥ τ | Chỉ 20 cảnh báo, là 20 điểm cao nhất | Chưa test | Chỉ có bản cỡ nhỏ: k = 5, 30 thẻ trên ngưỡng (GuardScoringScenarioTest). Chưa chạy k = 20 | |
| T6 | Q35 | function | Chấm lô thành công | Đúng 5 thẻ ngẫu nhiên **dưới τ** ghi vào `tblAiLabel` (`RANDOM_SAMPLE`, nhãn chưa có); không thẻ nào đã có cảnh báo trong lượt đó | Chưa test | | |
| T7 | Q21 a, Q33 | function | `OPERATOR_STAFF` đổi cảnh báo `NEW` sang `CONFIRMED` | `Status = CONFIRMED`, `ReviewedBy`, `ReviewedAt` có giá trị, `ResolutionAction = NONE`; **thẻ không bị khóa**; một dòng `tblAiLabel` nhãn 1, `ALERT_REVIEW` | Đạt | GuardScoringScenarioTest.t7ConfirmMakesLabelAndIsFinal | 02/12/2026 |
| T8 | Q33, de-xuat 7.5 | function | Đổi sang `FALSE_POSITIVE`, rồi một cảnh báo khác sang `DISMISSED` | `FALSE_POSITIVE`: nhãn 0. `DISMISSED`: **không** có dòng nhãn | Đạt | GuardScoringScenarioTest.t8FalsePositiveLabelsAndDismissDoesNot | 02/12/2026 |
| T9 | Q20 a | function | Đóng hàng loạt 3 cảnh báo `NEW` | Cả 3 thành `DISMISSED`, không tạo nhãn | Đạt | GuardScoringScenarioTest.t9BatchDismiss | 02/12/2026 |
| T10 | Q19, Q37, D1 | function | Người có `FRAUD:VIEW` (`SUPPORT_AGENT`) và người có `AI:FRAUD_REVIEW` (`OPERATOR_STAFF`), khách `PASSENGER` | `SUPPORT_AGENT`: xem được, `PUT .../review` bị 403. `OPERATOR_STAFF`: xem và duyệt được. `PASSENGER`: 403 cả hai | Chưa test | | |
| T11 | Q7, Q33 a, Q38 a | function | `AI_TRAINER` bấm Train Isolation Forest | Dòng `tblAiModelRegistry`: `Status = SHADOW`, `TrainType = TRAIN`, `TrainedBy` = người gọi, `ArtifactSha256` dài 64, `ScoreType = PERCENTILE`; **không** `ACTIVE` | Chưa test | Một phần: AiGuardModelScenarioTest.t11 kiểm SHADOW, TRAIN, người huấn luyện, mỗi thẻ một dòng gửi sang dịch vụ AI, nhưng dùng thẻ Random Forest giả; chưa kiểm ScoreType PERCENTILE, SHA-256 dài 64 với Isolation Forest thật. Phía dịch vụ AI: test_t11 đạt cả hai thuật toán | |
| T12 | Q13 c, Q14 a | function | `AI_TRAINER` bấm Retrain từ một version gốc | `TrainType = RETRAIN`, `ParentModelId` = version gốc, cùng thuật toán, `Status = SHADOW`; version gốc không đổi | Chưa test | Phía dịch vụ AI đạt (api/tests/test_guard_api.py::test_t12_retrain_keeps_the_algorithm_and_names_the_parent). Phía Spring (dòng registry RETRAIN) chưa có test | |
| T13 | QG6, Q39 a | function | Người train gọi Thăng cấp model của chính mình | 403 `AI_MODEL_SAME_PERSON`, model vẫn `SHADOW` | Đạt | AiGuardModelScenarioTest.t13SamePersonCannotPromote | 02/12/2026 |
| T14 | `10-ai.md` §4.1, QG1–QG6 | function | `AI_APPROVER` (người khác) thăng cấp model `SHADOW` đạt mọi cổng | Model thành `ACTIVE`, `ApprovedBy` và `ApprovedAt` có giá trị; model `ACTIVE` cũ thành `RETIRED` kèm `RetiredAt`; tại mọi thời điểm chỉ một `ACTIVE` cho `ModelCode` đó | Đạt | AiGuardModelScenarioTest.t14 (phiên bản đầu: ACTIVE, ApprovedBy, một ACTIVE); phần "ACTIVE cũ thành RETIRED" do t17 kiểm | 02/12/2026 |
| T15 | Q9 (R_min = 0,80) | function | Thăng cấp model có Recall 0,79 | 422 `AI_MODEL_GATE_FAILED`, nêu QG2; model vẫn `SHADOW` | Đạt | AiGuardModelScenarioTest.t15LowRecallFailsTheGate | 02/12/2026 |
| T16 | Q39 a | function | `SYS_ADMIN` gọi Thăng cấp | 403 (không có `AI:MODEL_PROMOTE`) | Chưa test | Mới kiểm ở mức dữ liệu (IamSeedScenarioTest.t7: SYS_ADMIN không có AI:MODEL_PROMOTE); chưa gọi HTTP 403 | |
| T17 | `10-ai.md` §7.1 (D7) | function | Rollback một version `RETIRED` | Version đó thành `ACTIVE`, version đang `ACTIVE` thành `RETIRED`, vẫn chỉ một `ACTIVE` | Đạt | AiGuardModelScenarioTest.t17RollbackKeepsOneActive | 02/12/2026 |
| T18 | de-xuat T-B5 | function | sha256 của file model không khớp registry | FastAPI từ chối nạp, Spring trả `AI_MODEL_ARTIFACT_MISMATCH` | Đạt | api/tests/test_guard_api.py::test_t18_a_wrong_sha256_is_refused | 02/12/2026 |
| T19 | Q33, Q39 a | function | Khởi động trên DB trống | `fmc.ai-trainer` (`AI_TRAINER`) và `fmc.ai-approver` (`AI_APPROVER`) tồn tại; tổng 19 tài khoản nhân viên (17 + 2); chạy seeder lần hai vẫn 19, không ghi đè | Đạt | IamSeedScenarioTest.t9_organizationsAndStaff | 02/12/2026 |
| T20 | Q34, Q31 a | function | Fixture: 3 lượt `QR_CODE_EXPIRED` trong 24 giờ; hai thiết bị trong 10 phút; hai lượt `ALLOW` ở hai điểm A, B (6.656 m) cách nhau 240 giây | F6 = 3, F2 = 2, F4 = 99,8 km/h (sai số 0,1) | Chưa test | | |
| T21 | Q10 a | function | Một lượt quẹt có `StopId` NULL | Bị bỏ qua khi tính F4, không lỗi, không cảnh báo giả | Chưa test | | |
| T22 | Q12, Q36 a | function | `POST /ai-guard/simulation`, seed 42, hai lần | Đúng 6.800 thẻ bình thường và 200 gian lận (D15, thay cho 3.000 + 90), cả 7.000 thẻ có nhãn `SIMULATED`; lần hai không nhân đôi dữ liệu; có ít nhất một thẻ bình thường có F4 vượt trần buýt và ít nhất một thẻ gian lận có F4 dưới trần (ca khó) | Chưa test | Mới kiểm bản cỡ nhỏ 60 + 12 và tính lặp lại (AiGuardModelScenarioTest); chưa kiểm 6.800 + 200 và ca khó F4 | |
| T23 | Q12 | function | Chia 7.000 thẻ (6.800 + 200) theo 70/15/15 phân tầng, seed 42 (đổi theo Q46) | Train 4.900 thẻ (140 gian lận), validation 1.050 (30), test 1.050 (30); không thẻ nào ở hai tập | Đạt | api/tests/domain/test_guard_split.py (3 test) | 02/12/2026 |
| T24 | Q7 | function | Điểm thô của một thẻ so với nhóm tham chiếu 4 điểm 0,1 / 0,2 / 0,3 / 0,4, điểm thô 0,35 | Điểm rủi ro = 0,75 (3 trên 4 mẫu tham chiếu thấp hơn) | Chưa test | | |
| T25 | Q5 a, Q32 | function | Cặp quẹt buýt với buýt, metro với metro, buýt với metro | Trần 70, 80 và 80 km/h | Chưa test | | |
| T26 | Q11 a | function | Đặc trưng đếm F6 = 3 khi phân vị 99 của thẻ bình thường là 1; F4 = 99,8 khi trung vị 18,03 và MAD 4,85 | F6 có lý do "vượt phân vị 99 của thẻ bình thường" (không chia cho MAD = 0); F4 có z ≈ 11,4 | Chưa test | | |
| T27 | Q4 b, Q30 a, D5 | function | Hai lượt quẹt vào liên tiếp cùng thiết bị, lượt hai bị `TAP_ALREADY_IN` | Một `tblFraudAlert` loại `DUPLICATE_TAP` đọc từ `tblTapAttempt` (**chờ D5 chốt ngưỡng giây**); luật 60 giây cũ thôi bắn `IMPOSSIBLE_TRAVEL` bằng thời gian | Chưa test | | |
| T28 | UP-AI-01 | function | `GET /fraud-alerts?status=NEW` | Chỉ trả cảnh báo `NEW`, mới nhất trước, có phân trang | Chưa test | | |

## Unit behaviors

Thiết kế từ spec (`docs/agent/unit-test.md` §3). Mã hóa và chạy ở bước 4.

| Id | Spec | Given | When | Then (quan sát được) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | Q31 a | Điểm A (21,0285; 105,8542), B (21,0362; 105,7906) | `GpsStopMatcher.haversineMetres` (có sẵn, dùng lại) | 6.656 m (sai số 1 m) | Phép tính tay và kiểm chéo bằng xấp xỉ phẳng ở de-xuat §4.1 | Nhầm độ và radian, nhầm R |
| U2 | Q31 a, Q10 a | 6.656 m, 240 s; một ca Δt = 0; một ca `StopId` NULL | `ImpliedSpeedCalculator.speedKmh` | 99,8 km/h; hai ca còn lại trả rỗng, không chia cho 0 | v = d ÷ Δt × 3,6 (de-xuat §4.1: 99,8 km/h) | Chia cho 0, tính cả ca thiếu điểm dừng |
| U3 | Q5 a | 6.656 m, trần 80 km/h | thời gian tối thiểu | 299,5 giây | Δt_min = d ÷ (80 ÷ 3,6) = 6.656 ÷ 22,22 | Quên đổi km/h sang m/s |
| U4 | Q5 a, Q32 | hai loại phương tiện | `SpeedCeilingCalculator.ceilingKmh` | buýt–buýt 70; metro–metro 80; buýt–metro 80 | Q32 (buýt 70), Q5 (metro 80), quy tắc cặp khác loại lấy trần lớn hơn | Dùng một trần chung 80 |
| U5 | Q9, Q27 b | (k, N) = (20, 3.090) và (20, 10.000) | `AlertThresholdCalculator.tau` | 0,9935 và 0,998; N ≤ 0 báo lỗi | τ = 1 − k ÷ N | Dùng τ cố định 0,99 |
| U6 | Q8, Q29 a | điểm sát τ, đúng τ, 0,999, 0,9995 | `AlertSeverityCalculator.severity` | dưới τ: không; đúng τ: `MEDIUM`; từ 0,999: `HIGH` | Q8 "MEDIUM từ τ, HIGH khi ≥ 0,999" | Ngưỡng `>` thay vì `>=`, thêm mức `LOW` hay `NORMAL` |
| U7 | QG1–QG6, Q9 | Recall 0,80 và 0,79; P@20 0,60 và 0,59; shadow 3 và 2 ngày; người duyệt trùng người train; chưa có model `ACTIVE` | `QualityGateCalculator.evaluate` | 0,80 đạt, 0,79 rớt QG2; 0,60 đạt, 0,59 rớt QG3; 3 ngày đạt, 2 rớt QG5; trùng người rớt QG6; QG1 bỏ qua khi chưa có `ACTIVE` | Q9 (R_min 0,80, P_min 0,60, shadow 3 ngày), `10-ai.md` §4.1; D4 | Ngưỡng lệch một đơn vị, bỏ QG6 |
| U8 | Q9 | 2.163 mẫu, 2 lớp, 63 gian lận, 2.100 bình thường | trọng số lớp | 17,17 và 0,515 | w_c = n ÷ (k × n_c) (de-xuat §3.4) | Quên cân bằng lớp |
| U9 | Q7 | tham chiếu 0,1 / 0,2 / 0,3 / 0,4, điểm thô 0,35 | `percentile_rank` (Python) | 0,75 | Định nghĩa phân vị: tỷ lệ mẫu tham chiếu thấp hơn | Dùng điểm thô như xác suất |
| U10 | Q11 a | median 1, MAD 0,5, x = 5; một đặc trưng đếm có MAD = 0 | `robust_z` và lý do cho đặc trưng đếm | z = 5,40 (sai số 0,01); đặc trưng đếm dùng phân vị 99, không chia cho 0 | de-xuat §3.7 (5,40), Q11 (a) | Chia cho MAD bằng 0 |
| U11 | Q9 | TP 40, FP 20, FN 10, TN 9.930 | `evaluate_binary` | Precision 0,667; Recall 0,800; F1 0,727; F2 0,769; Accuracy 99,70% | de-xuat §3.5 (ví dụ tính tay) | Nhầm công thức F2, dùng Accuracy làm chỉ số chính |
| U12 | Q9 | c_FN = 5, c_FP = 1; τ = 0,9: FN 25, FP 3; τ = 0,7: FN 10, FP 20; τ = 0,5: FN 4, FP 90 | `cost` | 128, 70, 110 | de-xuat §3.6 (ví dụ của đề xuất) | Đảo hệ số FN, FP |
| U13 | Q9 | nhãn theo điểm giảm dần 1, 1, 0, 1 | `average_precision` | 0,917 | de-xuat §3.5, tính tay ở hướng dẫn mục 6.1 | Quên phần Recall tăng |
| U14 | Q9 | cùng danh sách, k = 3 | `precision_at_k` | 0,667 | 2 ca thật trong 3 ca đầu | Chia cho số ca thật thay vì k |
| U15 | Q12 | 7.000 thẻ (200 gian lận) | `stratified_three_way_split(15, 15)` (đổi theo Q46) | 4.900 (140), 1.050 (30), 1.050 (30); không thẻ nào ở hai tập | Q12 | Chia ngẫu nhiên không phân tầng |
| U16 | Mapper, Q33 | entity `AiModelRegistry` có `TrainType`, `ParentModelId`, `TrainedBy`, `Status` | `AiGuardModelMapper.toResponse` | các trường chép đúng, không lộ `ArtifactUri` đầy đủ nếu spec không cho | `10-ai.md` §4.1 | Mapper viết tay, sót cột |
| U17 | Mapper | entity `FraudAlert` có `Explanation` jsonb | `FraudAlertMapper.toDetailResponse` | `reviewedBy`, `reviewedAt`, `resolutionAction` được chép | `10-ai.md` §4.3 | Sót cột duyệt |
| U18 | Q12 | seed 42, hai lần gọi | `GuardSimulationGenerator.generate` | hai kết quả bằng nhau; 3.000 + 90 thẻ | Q12 (seed 42) | Dùng giờ hệ thống làm seed |
| U19 | i18n | điểm 0,9935 | hàm hiển thị phần trăm | vi: `99,35%`; en: `99.35%` | quy ước `unipass-frontend` (vi mặc định) | Hiển thị số nguyên thô |

## Screens (Vitest và kiểm tra bằng mắt, Q22 a, Q38 a)

| Id | Spec | Kind | Expected | Result |
|---|---|---|---|---|
| S1 | Q21 a, Q22 a | screen | Màn `/fraud-alerts`: lọc theo trạng thái, mở chi tiết thấy lý do, các lượt quẹt liên quan theo thời gian, bản đồ hai điểm quẹt; nút "Xác nhận gian lận" và "Báo nhầm" **chỉ hiện** khi người dùng có `AI:FRAUD_REVIEW` | Chờ người chạy (giao diện đã được người dùng xem và `approve ui` ngày 02/12/2026; chưa có test tự động; giao diện đã đổi so với mô tả) |
| S2 | Q20 a | screen | Chọn nhiều cảnh báo rồi "Bỏ qua" đóng hàng loạt, có hộp xác nhận | Chờ người chạy (giao diện đã được người dùng xem và `approve ui` ngày 02/12/2026; chưa có test tự động; giao diện đã đổi so với mô tả) |
| S3 | Q38 a | screen | `/ai-models` có bộ chọn loại model "Xếp hạng hành trình" và "AI Guard"; chọn loại cũ vẫn hoạt động như UNI-91 | Chờ người chạy (giao diện đã được người dùng xem và `approve ui` ngày 02/12/2026; chưa có test tự động; giao diện đã đổi so với mô tả) |
| S4 | QG6, Q39 a | screen | Tab Phiên bản của AI Guard: hiện trạng thái `SHADOW`/`ACTIVE`/`RETIRED`, người train, người duyệt. Nút "Thăng cấp" khóa khi người đang đăng nhập chính là người train; nút "Train", "Retrain" chỉ hiện khi có `AI:MODEL_TRAIN`, "Thăng cấp", "Rollback" khi có `AI:MODEL_PROMOTE` | Chờ người chạy (giao diện đã được người dùng xem và `approve ui` ngày 02/12/2026; chưa có test tự động; giao diện đã đổi so với mô tả) |
| S5 | Q16, Q35 | screen | Nút "Chấm điểm ngay" hiện kết quả (số thẻ chấm, số cảnh báo, 5 mẫu ngẫu nhiên cần gắn nhãn) | Chờ người chạy (giao diện đã được người dùng xem và `approve ui` ngày 02/12/2026; chưa có test tự động; giao diện đã đổi so với mô tả) |
| S6 | `unipass-frontend` | screen | Mọi chuỗi mới có khóa vi và en; không `any`; không tính τ, điểm hay chi phí ở trình duyệt | Chờ người chạy (giao diện đã được người dùng xem và `approve ui` ngày 02/12/2026; chưa có test tự động; giao diện đã đổi so với mô tả) |

## Kết quả chạy (02/12/2026, bước 4)

| Bộ chạy | Lệnh | Kết quả |
|---|---|---|
| Python | `cd api && .venv/bin/python -m pytest -q` | 80 đạt (61 cũ + 19 mới: `test_guard_metrics.py` U8 đến U14, `test_guard_split.py` U15 theo Q46, `test_guard_api.py` T11, T12, T18) |
| Java, lớp mới | `bash scripts/unipass.sh test GuardCalculatorTest,AiGuardModelScenarioTest,GuardScoringScenarioTest` | 8 + 6 + 5 đạt (U2 đến U7, T7 đến T9, T11, T13 đến T15, T17) |
| Java, lớp cũ phải sửa theo UNI-97 | `IamSeedScenarioTest`, `SchemaMigrationTest`, `TapRideScenarioTest` (T8 của Bảo, theo Q44 a), `ClearingSchemaScenarioTest` (T4, T5 của Kiên) | Đạt sau khi đổi số đếm (14 vai trò, 19 nhân viên, V52) và T8 |
| Java, toàn bộ | `bash scripts/unipass.sh test` | 1.514 ca, 9 lỗi lần đầu: 2 lỗi của `ClearingSchemaScenarioTest` đã sửa; **7 lỗi còn lại ở `Uni95JourneyDocsExercisesTest`, `Uni95JourneyOracleTest`, `Uni95JourneyRankingDocsTest` (UNI-95, hàm tính hành trình), không liên quan UNI-97, chưa chạy lại trên nhánh gốc để xác nhận có sẵn từ trước** |
| Frontend | `npx vitest run tests/unit/guard tests/unit/layout/navConfig.test.ts tests/components/layout/SidebarNavigation.test.tsx` | `tests/unit/guard` 5 đạt; `navConfig` U9, U20 đến U22 và `SidebarNavigation` T3 đạt. Còn lỗi có sẵn ở HEAD (kiểm bằng worktree): navConfig U1, U2, SidebarNavigation T4, BottomNav T12, demoStaffEmails U7, LoginForm T21b (số mục menu và số tài khoản demo đã lỗi thời trước UNI-97) |

`scripts/test-report.mjs` **không dùng để ghi** vào tệp này: nó ghép mã T với mọi lớp test trong kho (ví dụ `NetworkDemoSeederTest#T1`) nên cho kết quả sai cho T1 đến T4.

Chưa chạy: Playwright, `next build`, kiểm tra trình duyệt thực, bản T1 và T5 đúng cỡ (k = 20, N = 3.090), T2, T3, T4, T6, T10, T16 qua HTTP, T20, T21, T24 đến T28.
