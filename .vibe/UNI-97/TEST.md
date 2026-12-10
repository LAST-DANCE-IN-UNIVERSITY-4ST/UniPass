# TEST: UNI-97

Command (Java): `bash scripts/unipass.sh test GuardScenarioTest,GuardCalculatorTest,FraudAlertReviewScenarioTest,AiGuardModelScenarioTest,IamSeedScenarioTest,SchemaMigrationTest,TapRideScenarioTest`
Command (Python): `cd api && pip install -e ".[dev]" && pytest tests/domain/test_guard_*.py tests/test_guard_api.py`
Command (Frontend): `cd frontend && npx tsc --noEmit` (bước 3a), rồi `npm run lint`, `npx vitest run tests/features/aiModels/guardView.test.ts`

Nguồn số liệu mong đợi: ô Answer trong `SPECS.md` (Q7, Q8, Q9, Q12, Q13, Q14, Q19, Q21, Q27, Q31, Q32, Q33, Q35, Q37, Q39), `docs/specs/tuan-anh/de-xuat-ai-unipass-guard.md` §3.5, §3.6, §3.7, §4.1 (ví dụ tính tay, đã đối chiếu bằng Python ở `uni-97-huong-dan-tong-hop.md`). **Không có số tiền, cước hay phân bổ trong task này**, nên không bắt buộc ca khóa 8.595, bus hold/release, 216.585 + 83.415. Bất biến tiền được kiểm ở T3.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q9, Q27 b | function | Chấm lô cho N = 3.090 thẻ, k = 20 | τ = 1 − 20 ÷ 3.090 = 0,9935 (làm tròn 4 chữ số) | Đạt (chỉ bản cỡ nhỏ) | GuardScoringScenarioTest#Threshold of a run, scenario scale of T1 (the 0.9935 case is U5): a PERCENTILE model run is 1 - k / N with k = 5 and N the number of scored cards (a PROBABILITY model uses its stored threshold) | 04/12/2026 74195e8 |
| T2 | Q8, Q29 a | function | Bộ chấm giả trả điểm 0,9934 / 0,9936 / 0,9990 / 0,9995 với τ = 0,9935 | 0,9934: không cảnh báo. 0,9936: `MEDIUM`. 0,9990 và 0,9995: `HIGH` | Chưa test | không có test mang mã T2 | 04/12/2026 74195e8 |
| T3 | UP-AI-04, UP-AI-05 | function | Chạy chấm lô khi có ví, sổ cái, chuyến | Không dòng sổ cái mới, số dư không đổi, `tblRide` không đổi; không khóa ngoại nào từ bảng tiền sang `tblAiLabel`, `tblFraudAlertRide`, `tblAiFeatureSnapshot` | Chưa test | không có test mang mã T3 | 04/12/2026 74195e8 |
| T4 | srs-10b §3.2 | function | FastAPI tắt, rồi quẹt thẻ ở cổng | Quẹt vẫn `ALLOW`. Chấm lô trả `AI_SCORER_UNAVAILABLE` (503), có log lỗi, không ghi cảnh báo | Chưa test | không có test mang mã T4 | 04/12/2026 74195e8 |
| T5 | Q9 (k = 20) | function | 30 thẻ có điểm ≥ τ | Chỉ 20 cảnh báo, là 20 điểm cao nhất | Đạt (chỉ bản cỡ nhỏ) | GuardScoringScenarioTest#Cap of alerts, scenario scale of T5 (k = 20 in the spec): with 30 cards above the threshold only k = 5 alerts are raised, and no money table gets a new row (UP-AI-04) | 04/12/2026 74195e8 |
| T6 | Q35 | function | Chấm lô thành công | Đúng 5 thẻ ngẫu nhiên **dưới τ** ghi vào `tblAiLabel` (`RANDOM_SAMPLE`, nhãn chưa có); không thẻ nào đã có cảnh báo trong lượt đó | Chưa test | không có test mang mã T6 | 04/12/2026 74195e8 |
| T7 | Q21 a, Q33 | function | `OPERATOR_STAFF` đổi cảnh báo `NEW` sang `CONFIRMED` | `Status = CONFIRMED`, `ReviewedBy`, `ReviewedAt` có giá trị, `ResolutionAction = NONE`; **thẻ không bị khóa**; một dòng `tblAiLabel` nhãn 1, `ALERT_REVIEW` | Đạt | GuardScoringScenarioTest#T7 NEW to CONFIRMED stamps the reviewer, keeps ResolutionAction NONE and makes a label 1; a final alert cannot move again (Q41 a) | 04/12/2026 74195e8 |
| T8 | Q33, de-xuat 7.5 | function | Đổi sang `FALSE_POSITIVE`, rồi một cảnh báo khác sang `DISMISSED` | `FALSE_POSITIVE`: nhãn 0. `DISMISSED`: **không** có dòng nhãn | Đạt | GuardScoringScenarioTest#T8 FALSE_POSITIVE makes a label 0; DISMISSED makes no label | 04/12/2026 74195e8 |
| T9 | Q20 a | function | Đóng hàng loạt 3 cảnh báo `NEW` | Cả 3 thành `DISMISSED`, không tạo nhãn | Đạt | GuardScoringScenarioTest#T9 batch dismiss turns all NEW alerts into DISMISSED and makes no label | 04/12/2026 74195e8 |
| T10 | Q19, Q37, D1 | function | Người có `FRAUD:VIEW` (`SUPPORT_AGENT`) và người có `AI:FRAUD_REVIEW` (`OPERATOR_STAFF`), khách `PASSENGER` | `SUPPORT_AGENT`: xem được, `PUT .../review` bị 403. `OPERATOR_STAFF`: xem và duyệt được. `PASSENGER`: 403 cả hai | Chưa test | không có test mang mã T10 | 04/12/2026 74195e8 |
| T11 | Q7, Q33 a, Q38 a | function | `AI_TRAINER` bấm Train Isolation Forest | Dòng `tblAiModelRegistry`: `Status = SHADOW`, `TrainType = TRAIN`, `TrainedBy` = người gọi, `ArtifactSha256` dài 64, `ScoreType = PERCENTILE`; **không** `ACTIVE` | Đạt | AiGuardModelScenarioTest#T11 Train: the new version is SHADOW, TRAIN, trained by the caller; one row per card goes to the AI service (no card twice) | 04/12/2026 74195e8 |
| T12 | Q13 c, Q14 a | function | `AI_TRAINER` bấm Retrain từ một version gốc | `TrainType = RETRAIN`, `ParentModelId` = version gốc, cùng thuật toán, `Status = SHADOW`; version gốc không đổi | Chưa test | không có test mang mã T12 | 04/12/2026 74195e8 |
| T13 | QG6, Q39 a | function | Người train gọi Thăng cấp model của chính mình | 403 `AI_MODEL_SAME_PERSON`, model vẫn `SHADOW` | Đạt | AiGuardModelScenarioTest#T13 the person who trained cannot promote their own version (QG6) | 04/12/2026 74195e8 |
| T14 | `10-ai.md` §4.1, QG1–QG6 | function | `AI_APPROVER` (người khác) thăng cấp model `SHADOW` đạt mọi cổng | Model thành `ACTIVE`, `ApprovedBy` và `ApprovedAt` có giá trị; model `ACTIVE` cũ thành `RETIRED` kèm `RetiredAt`; tại mọi thời điểm chỉ một `ACTIVE` cho `ModelCode` đó | Đạt | AiGuardModelScenarioTest#T14 a different approver promotes a version that passes the gates; the first version skips QG1 and the shadow days (D17) | 04/12/2026 74195e8 |
| T15 | Q9 (R_min = 0,80) | function | Thăng cấp model có Recall 0,79 | 422 `AI_MODEL_GATE_FAILED`, nêu QG2; model vẫn `SHADOW` | Đạt | AiGuardModelScenarioTest#T15 Recall 0.79 is below the 0.80 gate: 422 and the version stays SHADOW | 04/12/2026 74195e8 |
| T16 | Q39 a | function | `SYS_ADMIN` gọi Thăng cấp | 403 (không có `AI:MODEL_PROMOTE`) | Chưa test | không có test mang mã T16 | 04/12/2026 74195e8 |
| T17 | `10-ai.md` §7.1 (D7) | function | Rollback một version `RETIRED` | Version đó thành `ACTIVE`, version đang `ACTIVE` thành `RETIRED`, vẫn chỉ một `ACTIVE` | Đạt | AiGuardModelScenarioTest#T17 Rollback: the old ACTIVE becomes RETIRED, and a RETIRED version made ACTIVE again leaves one ACTIVE only | 04/12/2026 74195e8 |
| T18 | de-xuat T-B5 | function | sha256 của file model không khớp registry | FastAPI từ chối nạp, Spring trả `AI_MODEL_ARTIFACT_MISMATCH` | Chưa test | không có test mang mã T18 | 04/12/2026 74195e8 |
| T19 | Q33, Q39 a | function | Khởi động trên DB trống | `fmc.ai-trainer` (`AI_TRAINER`) và `fmc.ai-approver` (`AI_APPROVER`) tồn tại; tổng 19 tài khoản nhân viên (17 + 2); chạy seeder lần hai vẫn 19, không ghi đè | Chưa test | không có test mang mã T19 | 04/12/2026 74195e8 |
| T20 | Q34, Q31 a | function | Fixture: 3 lượt `QR_CODE_EXPIRED` trong 24 giờ; hai thiết bị trong 10 phút; hai lượt `ALLOW` ở hai điểm A, B (6.656 m) cách nhau 240 giây | F6 = 3, F2 = 2, F4 = 99,8 km/h (sai số 0,1) | Chưa test | không có test mang mã T20 | 04/12/2026 74195e8 |
| T21 | Q10 a | function | Một lượt quẹt có `StopId` NULL | Bị bỏ qua khi tính F4, không lỗi, không cảnh báo giả | Chưa test | không có test mang mã T21 | 04/12/2026 74195e8 |
| T22 | Q12, Q36 a | function | `POST /ai-guard/simulation`, seed 42, hai lần | Đúng 6.800 thẻ bình thường và 200 gian lận (D15, thay cho 3.000 + 90), cả 7.000 thẻ có nhãn `SIMULATED`; lần hai không nhân đôi dữ liệu; có ít nhất một thẻ bình thường có F4 vượt trần buýt và ít nhất một thẻ gian lận có F4 dưới trần (ca khó) | Đạt (chỉ bản cỡ nhỏ) | AiGuardModelScenarioTest#Simulation is idempotent, part of T22 (scaled down): 60 normal and 12 fraud cards, the second call creates nothing (config 60 and 12 replace the .env values for this test) | 04/12/2026 74195e8 |
| T23 | Q12 | function | Chia 7.000 thẻ (6.800 + 200) theo 70/15/15 phân tầng, seed 42 (đổi theo Q46) | Train 4.900 thẻ (140 gian lận), validation 1.050 (30), test 1.050 (30); không thẻ nào ở hai tập | Chưa test | không có test mang mã T23 | 04/12/2026 74195e8 |
| T24 | Q7 | function | Điểm thô của một thẻ so với nhóm tham chiếu 4 điểm 0,1 / 0,2 / 0,3 / 0,4, điểm thô 0,35 | Điểm rủi ro = 0,75 (3 trên 4 mẫu tham chiếu thấp hơn) | Chưa test | không có test mang mã T24 | 04/12/2026 74195e8 |
| T25 | Q5 a, Q32 | function | Cặp quẹt buýt với buýt, metro với metro, buýt với metro | Trần 70, 80 và 80 km/h | Chưa test | không có test mang mã T25 | 04/12/2026 74195e8 |
| T26 | Q11 a | function | Đặc trưng đếm F6 = 3 khi phân vị 99 của thẻ bình thường là 1; F4 = 99,8 khi trung vị 18,03 và MAD 4,85 | F6 có lý do "vượt phân vị 99 của thẻ bình thường" (không chia cho MAD = 0); F4 có z ≈ 11,4 | Chưa test | không có test mang mã T26 | 04/12/2026 74195e8 |
| T27 | Q4 b, Q30 a, D5 | function | Hai lượt quẹt vào liên tiếp cùng thiết bị, lượt hai bị `TAP_ALREADY_IN` | Một `tblFraudAlert` loại `DUPLICATE_TAP` đọc từ `tblTapAttempt` (**chờ D5 chốt ngưỡng giây**); luật 60 giây cũ thôi bắn `IMPOSSIBLE_TRAVEL` bằng thời gian | Chưa test | không có test mang mã T27 | 04/12/2026 74195e8 |
| T28 | UP-AI-01 | function | `GET /fraud-alerts?status=NEW` | Chỉ trả cảnh báo `NEW`, mới nhất trước, có phân trang | Chưa test | không có test mang mã T28 | 04/12/2026 74195e8 |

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

## Bổ sung 04/12/2026: miễn tiền vé, đồng ý chính sách, WEBP

Kết quả lấy từ lần chạy ngày 04/12/2026. Mọi số và chuỗi mong đợi lấy từ SPECS §4.11 (Q75 đến Q78) và §4.12 (Q81 đến Q84).

| Id | Hành vi | Tệp test | Kết quả |
|---|---|---|---|
| F1 | Người có quyền FREE đang hiệu lực: gate trả `free`, không bán vé | `frontend/tests/lib/purchaseEntitlementGate.test.ts` | Đạt |
| F2 | FREE hết hạn, PRIORITY, PENDING: không phải `activeFreeRow` | cùng tệp | Đạt |
| F3 | Mua nhanh chỉ nhận PRIORITY; FREE không bị coi là hết hạn | `frontend/tests/lib/purchaseExpressConcession.test.ts` | Đạt |
| F4 | FREE vào Trang chủ: thấy màn miễn tiền vé, có link `/trips` và `/tickets`, không đặt đơn | `frontend/tests/components/tickets/BuyTicketFlow.test.tsx` | Đạt |
| F5 | Hồ sơ FREE đang PENDING: vẫn có bộ chọn vé, kèm cảnh báo chờ duyệt | cùng tệp | Đạt |
| F6 | Ô đồng ý mặc định chưa tích; link mở cửa sổ chính sách có ba mục và phiên bản | `frontend/tests/components/consent/PrivacyConsent.test.tsx` | Đạt |
| F7 | Nút "Nộp hồ sơ" tắt tới khi tích đồng ý | `frontend/tests/components/entitlement/EntitlementApplyForm.test.tsx` | Đạt |
| F8 | Gói tin CCCD và hồ sơ miễn giảm mang `policyAccepted=true` và `policyVersion=2026.1` | `frontend/tests/unit/consent/submitConsent.test.ts` | Đạt |
| F9 | JPG, PNG, WEBP được nhận; HEIC, PDF bị từ chối; giới hạn đúng 5 MB | `frontend/tests/unit/consent/photoRules.test.ts` | Đạt |
| F10 | Bước ảnh khuôn mặt là tải ảnh lên, chỉ nhận JPG/PNG/WEBP, tối đa 3 ảnh, gửi tới `/face-photos` | `frontend/tests/components/tickets/PurchaseFaceStep.test.tsx` | Đạt |
| F11 | Thiếu tích hoặc sai phiên bản: 400 `POLICY_CONSENT_REQUIRED`; ghi `PRIVACY`, phiên bản, giờ | `server/.../passenger/PassengerConsentUnitTest.java` | Đạt |
| F12 | WEBP thật (RIFF + WEBP) lưu `.webp`; RIFF không phải WEBP và tệp quá ngắn bị từ chối | `server/.../service/impl/LocalPhotoStorageServiceTest.java` | Đạt |
| F13 | `createOrder` bị 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS` khi có quyền FREE và không lưu đơn nào, có dòng `tblSystemLog`; người thường vẫn đặt được (500.000 đ STANDARD); CCCD không tích đồng ý bị 400; hồ sơ miễn giảm với `policyAccepted=false` bị 400; không ghi `tblPassengerConsent` | `server/.../wallet/TicketOrderFreeEntitlementScenarioTest.java` (S1 đến S4) | Đạt (4 test, 04/12/2026, PostgreSQL thật) |
| F14 | Các scenario cũ liên quan vẫn đạt sau khi thêm V53, WEBP, `hasValidFreeEntitlement` | `TicketOrderHttpScenarioTest`, `TicketOrderScenarioTest`, `TicketCancelScenarioTest`, `TicketPriceScenarioTest`, `EntitlementApplicationScenarioTest`, `IdentityVerificationScenarioTest`, `NotificationProfileScenarioTest`, `PhysicalCardRequestScenarioTest` | Đạt (103 test gồm cả `LocalPhotoStorageServiceTest` và `PassengerConsentUnitTest`) |

## Bổ sung 04/12/2026: tách theo phương tiện và nhà vận hành (SPECS §4.13, PLAN §13)

Bản nháp chờ `approve 2`. Mọi giá trị mong đợi lấy từ ô Answer Q53 đến Q74 và từ các ca đã có (T20 và U1 cho cặp A, B 6.656 m, 240 s, 99,8 km/h; U3 cho 299,5 giây; U15 cho cách chia 70/15/15). Số 9.800 + 200 mỗi phương tiện, k = 20 và các ngưỡng 5 lần trong 15 phút, 10 lần trong 60 phút là **giá trị demo do người vận hành chọn** (Q57, Q60), ghi là giả định minh họa trong báo cáo. **Không có số tiền, cước hay phân bổ**: không bắt buộc ca khóa 8.595, bus hold/release, 216.585 + 83.415; bất biến tiền kiểm bằng T3 mở rộng (T41). Các ca có **[chờ Qxx]** chưa viết được kỳ vọng đầy đủ.

### Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T29 | Q56, Q58 | function | Một thẻ có hai lượt quẹt buýt (thiết bị 214 và 377, hai điểm cách 6.656 m, cách nhau 240 giây) và một lượt quẹt metro | Đặc trưng của model BUS: F2 = 2, F3 = 240, F4 = 99,8 km/h (sai số 0,1). Đặc trưng của model METRO: F2 = 1, F3 và F4 rỗng (không có cặp). Lượt metro không lọt vào đặc trưng BUS | Chưa test | | |
| T30 | Q56, Q67 | function | Thẻ có 3 lượt `QR_CODE_EXPIRED` mang `RouteId` buýt và 2 lượt cùng mã có `RouteId` NULL | BUS: F6 = 3. METRO: F6 = 0. Hai lượt `RouteId` NULL không vào F6, F7, F12 của model nào | Chưa test | | |
| T31 | Q57, Q78 | function | `POST /ai-guard/simulation` cấu hình ví dụ 9.800 bình thường + 200 gian lận mỗi phương tiện, seed 42, hai lần | Mỗi phương tiện đúng 10.000 thẻ có nhãn `SIMULATED` (cột `ModeId` của `tblAiLabel`, Q68); lần hai không nhân đôi; sau chia 70/15/15: train 7.000 (140 gian lận), validation 1.500 (30), test 1.500 (30) | Chưa test | | |
| T32 | Q57, Q58 | function | Model BUS có 30 thẻ điểm ≥ τ, model METRO có 5 thẻ điểm ≥ τ, k = 20 cho mỗi bên | 20 cảnh báo `ModeId` = BUS (20 điểm cao nhất) và 5 cảnh báo `ModeId` = METRO; τ mỗi bên tính bằng N của chính bên đó (τ = 1 − 20 ÷ N) | Chưa test | | |
| T33 | Q53, Q59, D21 | function | Tuyến có nhà vận hành `PRIMARY` A và `CO_OPERATOR` B; chuyến bằng chứng mới nhất ở tuyến đó | Cảnh báo có `OrganizationId` = A; bằng `NetworkQuery.operatorOrganizationId` | Chưa test | | |
| T34 | Q59 | function | Hai chuyến bằng chứng: chuyến cũ ở tuyến nhà A, chuyến mới nhất ở tuyến nhà B | `OrganizationId` = B (chuyến `PRIMARY` mới nhất); cảnh báo vẫn nối cả hai chuyến trong `tblFraudAlertRide` | Chưa test | | |
| T35 | Q55, Q61, Q32 | function | Lượt `ALLOW` metro rồi 240 giây sau lượt buýt cách 6.656 m (khác tuyến, Haversine). Biến thể: 300 giây | 240 giây: một cảnh báo `IMPOSSIBLE_TRAVEL` (99,8 km/h trên 80) với `OrganizationId` của tuyến lần quẹt **thứ hai**. 300 giây: không cảnh báo (thời gian tối thiểu ở 80 km/h là 299,5 giây theo U3; 300 giây lớn hơn nên đi kịp) | Chưa test | | |
| T36 | Q61 | function | Hai lượt buýt, khác tuyến, 240 giây, 6.656 m | Luật liên thông **không** bắn (cùng phương tiện, do model và F4 xử lý) | Chưa test | | |
| T37 | Q61, Q10 a | function | Cặp metro rồi buýt mà lượt thứ hai thiếu `RouteId` hoặc `StopId` | Bỏ qua, không lỗi, không cảnh báo | Chưa test | | |
| T38 | Q60, Q67 | function | Lượt bị từ chối `RouteId` NULL: (a) 5 lần trong 15 phút, (b) 4 lần trong 15 phút và 9 lần trong 60 phút, (c) 10 lần trong 60 phút, (d) 5 lần trong 15 phút nhưng `RouteId` có giá trị | (a) một cảnh báo `VELOCITY`, `REGULATOR` nhận; (b) không; (c) một cảnh báo; (d) không (thuộc F6, F7, F12 của model phương tiện) (`RiskScore` 1,00000 và `Severity` `MEDIUM` theo Q69, giá trị demo; thêm ca biên: đúng 15:00 giữa lần đầu và lần cuối của 5 lần vẫn bắn, theo Q73) | Chưa test | | |
| T39 | Q54, Q63 | function | Cảnh báo của nhà buýt A, của nhà buýt B, của nhà metro, và một cảnh báo cũ `OrganizationId` NULL; người xem là nhân viên nhà A, nhân viên metro, nhân viên `REGULATOR`, nhân viên `CLEARING_CENTER` | Nhà A: chỉ cảnh báo A. Metro: chỉ cảnh báo metro. `REGULATOR`: cả bốn. `CLEARING_CENTER`: không cảnh báo nào (Q54 chỉ `REGULATOR` thấy tất cả; Q72 a) | Chưa test | | |
| T40 | Q65 | function | (a) Nhân viên nhà A gọi duyệt (`review`) cảnh báo của nhà B. (b) Nhân viên `REGULATOR` duyệt cảnh báo của nhà A và một cảnh báo `OrganizationId` NULL. (c) Nhân viên `REGULATOR` và nhân viên nhà A cùng duyệt một cảnh báo, người sau | (a) 403 `FRAUD_ALERT_OUT_OF_SCOPE`, trạng thái không đổi. (b) Duyệt được, `Status` đổi, `ReviewedBy` là người `REGULATOR`, **thẻ không bị khóa** (`ResolutionAction = NONE`, Q21 a). (c) Người sau bị `422 FRAUD_ALERT_STATUS_INVALID` vì trạng thái cuối không đổi lại (Q41 a) (vai trò được gán quyền: `REGULATOR_APPROVER`, Q74; mã trả về của `detail` ngoài phạm vi chưa có trong spec, kế hoạch dùng cùng 403, xem D24) | Đạt một phần: ý (a) qua `GuardScoringScenarioTest#T40 (a)` 04/12/2026; ý (b), (c) chưa test | | |
| T41 | Q63 | function | Migration `V54` trên DB có cảnh báo cũ: một có chuyến bằng chứng, một không có | Cảnh báo có chuyến: `ModeId` và `OrganizationId` điền theo tuyến. Không chuyến: cả hai NULL, chỉ `REGULATOR` thấy (T39). Migration chỉ thêm cột, mọi tên cột cũ còn nguyên (`SchemaMigrationTest`) | Chưa test | | |
| T42 | Q63, Q64, Q70 | function | Train hai model (BUS, METRO) bởi `AI_TRAINER`, thăng cấp bởi `AI_APPROVER` | Chỉ khi cả hai `ACTIVE` thì `FRAUD_GUARD` cũ thành `RETIRED`; mỗi mã chỉ một `ACTIVE`; người train model BUS không thăng cấp được model BUS (403 `AI_MODEL_SAME_PERSON`) nhưng QG6 chỉ tính trên model đó (mã `FRAUD_GUARD_BUS`, `FRAUD_GUARD_METRO`, Q70) | Chưa test | | |
| T43 | UP-AI-04, UP-AI-05 | function | Chạy "Chấm điểm ngay" mới (hai model và hai luật) khi có ví, sổ cái, chuyến | Giống T3: không dòng sổ cái mới, số dư không đổi, `tblRide` không đổi | Chưa test | | |
| T44 | Q62 | function | Mô phỏng tạo lượt bị từ chối ở thiết bị gắn tuyến | Mọi lượt đó có `RouteId` thuộc đúng phương tiện của thẻ; lượt từ app có `RouteId` NULL chỉ có ở nhóm dành cho luật cấp thẻ | Chưa test | | |

### Unit behaviors

| Id | Spec | Given | When | Then (quan sát được) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U20 | Q55, Q61, Q32 | (metro, buýt) 6.656 m 240 s; cùng cặp 300 s; (buýt, buýt) 240 s; cặp thiếu điểm dừng | `CrossModeTravelCalculator` | bất khả thi; không; không áp dụng (cùng phương tiện); bỏ qua | Q32 trần 80 cho cặp khác loại, U3 (299,5 giây), de-xuat §4.1 (99,8 km/h) | Dùng trần 70, quên điều kiện khác phương tiện |
| U21 | Q60, Q67 | thời điểm lượt `RouteId` NULL: 5 trong 15 phút; 4 trong 15 phút và 9 trong 60 phút; 10 trong 60 phút; 5 lượt trải trên 20 phút; 5 lượt có đúng 15:00 từ lần đầu đến lần cuối; 10 lượt có đúng 60:00 | `CardVelocityCalculator` | bắn; không; bắn; không; bắn; bắn (biên tính là trong cửa sổ, Q73) | Q60 (5 trong 15 phút hoặc 10 trong 60 phút) | Cửa sổ trượt sai, đếm cả lượt có `RouteId` |
| U22 | Q54, Q63 | loại tổ chức người xem, tổ chức của người xem, tổ chức của cảnh báo (kể cả NULL) | `AlertScopeCalculator.canSee` và `canReview` | `REGULATOR`: luôn thấy và duyệt được; cùng tổ chức: thấy và duyệt được; khác tổ chức hoặc cảnh báo NULL: không | Q54, Q63, Q72 (a) | Lộ cảnh báo sang nhà vận hành khác |
| U23 | Mapper, Q65 | entity `FraudAlert` có `ModeId`, `OrganizationId` | `FraudAlertMapper.toResponse` và `toDetailResponse` | hai trường được chép; không viết tay | `10-ai.md` §4.3 (nhật ký sau khi cập nhật) | Mapper sót cột mới |
| U24 | Q57, Q12 | seed 42, cấu hình ví dụ 9.800 + 200 | `GuardSimulationGenerator` hai lần cho mỗi phương tiện | hai kết quả bằng nhau; có ca khó ở cả hai phương tiện (Q12) | Q12, Q57 | Dùng giờ hệ thống làm seed |
| U15b | Q57, Q78 | 10.000 thẻ (200 gian lận) | `stratified_three_way_split(15, 15)` (Python, thêm ca vào `test_guard_split.py`) | train 7.000 (140), validation 1.500 (30), test 1.500 (30); không thẻ nào ở hai tập | Q78, Q57 | Chia không phân tầng |

Biên đúng 15:00 và 60:00 của luật cấp thẻ (tính hay không) chưa có trong Q60: **chưa có ca kiểm** cho biên (xem Q73, SPECS §4.13).

### Screens (kiểm bằng mắt sau `approve ui`)

| Id | Spec | Kind | Expected | Result |
|---|---|---|---|---|
| S7 | Q64 | screen | Màn AI Ops có hai tab Bus và Metro cho phiên bản, huấn luyện, dữ liệu; `AI_TRAINER` và `AI_APPROVER` thấy cả hai; nút "Thăng cấp" khóa khi người đăng nhập là người train **của model đó** | Chưa test |
| S8 | Q71, Q57 | screen | k mỗi đội chỉ hiển thị (không có ô sửa, Q71) | Chưa test |
| S9 | Q54 | screen | Màn `/fraud-alerts` hiển thị phương tiện và nhà vận hành của cảnh báo; danh sách chỉ chứa cảnh báo trong phạm vi tổ chức của người xem (lọc ở API, không ở trình duyệt) | Chưa test |

### Kết quả chạy lát cắt tách phương tiện (04/12/2026, bước 4)

| Bộ chạy | Lệnh | Kết quả |
|---|---|---|
| Java, đơn vị mới | `bash scripts/unipass.sh test CrossModeTravelCalculatorTest,CardVelocityCalculatorTest,AlertScopeCalculatorTest` | 4 + 5 + 3 đạt: **U20, U21, U22** |
| Java, kịch bản Guard | `bash scripts/unipass.sh test GuardScoringScenarioTest,AiGuardModelScenarioTest,SchemaMigrationTest,IamSeedScenarioTest` | 7 + 6 + 27 + 10 đạt; thêm 1 ca kiểm `ModeId` và đơn vị của cảnh báo (một nhà vận hành, không phải ca T33, T34) và T40 (a) |
| Python | `cd api && .venv/bin/python -m pytest -q` | 81 đạt, thêm **U15b** |
| Frontend | `npx vitest run tests/unit/guard` | 5 đạt |
| Java, toàn bộ | `bash scripts/unipass.sh test` (6 biến `GUARD_*` mới export trong lệnh vì `.env` chưa có) | 1.543 ca, 7 lỗi: `NetworkDemoSeederTest` T1, T3, T9 và 4 ca `Uni95Journey*`. Cùng nhóm lỗi có sẵn đã ghi ở mục "Kết quả chạy (02/12/2026)", không phải của lát này |

**Chưa có test tự động:** T29 đến T33, T34 đến T39, T40 (b), (c), T41 đến T44, U23, U24 (chưa viết). Các hàng này giữ "Chưa test".

Ghi chú về công cụ: `scripts/test-report.mjs` chỉ điền được T1 đến T28 và ghép mã T với mọi lớp test; lần này đã giới hạn thư mục báo cáo vào các lớp Guard. Kết quả T1, T5, T22 chỉ là bản cỡ nhỏ (k = 5, N = 72), số 0,9935 do `GuardCalculatorTest.u5Tau` kiểm.

## Bổ sung 07/12/2026: khóa ngoại `tblRoute.ModeId` (SPECS §4.14, PLAN §14)

Không có hàm mới nên không có ca đơn vị; không có màn hình. Giá trị mong đợi lấy từ SPECS Q92 đến Q95 và `02-organization-network.md` §5 dòng 246. Sqlstate `23503` (`foreign_key_violation`) là giá trị mà `uni23T12` đã dùng.

| Id | Spec | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T-FK1 | Q93 | function | `INSERT INTO tblRoute` với `ModeId = 99` trên DB đã migrate đến V55 | Bị từ chối, sqlstate `23503` | Đạt: `SchemaMigrationTest.uni97TFk1` (07/12/2026) |
| T-FK2 | Q93 | function | `INSERT INTO tblRoute` với `ModeId = 1` rồi `ModeId = 2` | Cả hai thành công | Đạt: `uni97TFk2` (07/12/2026) |
| T-FK3 | Q93 | function | Có tuyến `ModeId = 1`; xóa dòng BUS của `tblTransportMode` | Bị từ chối `23503` (`ON DELETE RESTRICT`) | Đạt: `uni97TFk3` (kiểm thêm `confdeltype = r`) (07/12/2026) |
| T-FK4 | Q94 | function | Tra `pg_indexes` | Có `ix_tblroute_mode` | Đạt: `uni97TFk4` (07/12/2026) |
| T-FK5 | Q95 | function | Migrate DB rỗng đến hết | Phiên bản hiện tại là `55`; migrate lần hai không áp dụng gì | Đạt: `SchemaMigrationTest` kiểm phiên bản "55" và `uni23T16` (07/12/2026) |
| T-FK6 | G-FK1 | regression | Chạy các test scenario chèn `tblRoute` | Giữ nguyên kết quả như trước V55 | Đạt: 15 lớp scenario, 265 ca, 0 lỗi (07/12/2026) |

## Bổ sung 07/12/2026: thẻ ảo không kiểm số dư, vé dài hạn, người cao tuổi (SPECS §4.15, PLAN §15)

Mọi giá trị mong đợi lấy từ SPECS Q97 đến Q106 và PLAN §15.8; không có số tiền mới. Mã lỗi: 422 là `UNPROCESSABLE_ENTITY` theo `ErrorCode.PERIOD_PASS_IDENTITY_REQUIRED`. Q103, C12, Q105 và Q106 không còn áp dụng (PLAN §15.0 F1, §15.7). Các ca T-EL viết lại theo thiết kế §15.8: nhân viên duyệt hồ sơ `FREE_ELDERLY` (có thể sửa ngày sinh), không có luồng duyệt căn cước riêng.

| Id | Spec | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T-QR1 | Q97 | scenario | Tài khoản giao thông `ACTIVE`, không vé, số dư 0, không quyền `FREE`; `POST /fare-media/app-qr` | 200, thẻ `APP_QR` `ACTIVE`, một thẻ | Đạt (`ActivateAppQrWithoutBalanceScenarioTest#emptyWalletOpensTheQr`, 07/12/2026) |
| T-QR2 | Q97 | scenario | Tài khoản `SUSPENDED`; mở QR | 422 `WALLET_NOT_ACTIVE`, không ghi thẻ | Đạt (`#suspendedWalletIsRefused`, 07/12/2026) |
| T-QR3 | Q97 | scenario | Đã có thẻ `APP_QR` `ACTIVE`; mở lần hai | 409 `ACTIVE_CARD_ALREADY_EXISTS`, còn một thẻ | Đạt (`#secondOpenIsRefused`, 07/12/2026) |
| T-PP1 | Q99, Q100 | scenario | Vé tháng; không có căn cước (xóa dòng), hoặc căn cước còn `PENDING` | 422 `PERIOD_PASS_IDENTITY_REQUIRED`, không có đơn | Đạt (`TicketOrderIdentityScenarioTest#noIdentityIsRefused`, `#pendingIdentityIsRefused`, 07/12/2026) |
| T-PP2 | Q99, Q101 | scenario | Vé tháng; căn cước `APPROVED` không có ảnh, ảnh mặt chỉ nằm trên hồ sơ ưu tiên `PENDING` | 422 `PERIOD_PASS_IDENTITY_REQUIRED` | Đạt (`#faceOnPendingApplicationIsRefused`, 07/12/2026) |
| T-PP3 | Q99, Q100, Q101 | scenario | Vé tháng; căn cước `APPROVED`, ảnh của căn cước đó | Tạo đơn thành công | Đạt (`#approvedIdentityWithPhotoIsAccepted`, 07/12/2026) |
| T-PP4 | Q99 | design | Vé lượt | Không phải đơn, không đi qua `createOrder`, nên Q99 không chạm tới | Không có ca code (theo thiết kế, ghi rõ ở đầu `TicketOrderIdentityScenarioTest`) |
| T-PP5 | Q101 | scenario | Vé tháng; căn cước `APPROVED` không ảnh, ảnh mặt trên hồ sơ ưu tiên `APPROVED` | Tạo đơn thành công | Đạt (`#faceOnApprovedApplicationIsAccepted`, 07/12/2026) |
| T-QR4 | Q97 | frontend | `qrPassKind`: ví 0đ hoặc số dư không biết, không vé, không quyền; có quyền ưu tiên `APPROVED` không vé; FREE thắng; vé ưu tiên | QR luôn mở (`standard` hoặc `priority`), không còn `locked` | Đạt (`frontend/tests/features/card/qrPassGate.test.ts`, 5 ca, 07/12/2026) |
| T-PP6 | Q108 | scenario | Vé tháng; căn cước `APPROVED` không ảnh, ảnh mặt trên hồ sơ ưu tiên `APPROVED` đã hết hạn hôm qua | 422 `PERIOD_PASS_IDENTITY_REQUIRED` | Đạt (`TicketOrderIdentityScenarioTest#faceOnExpiredApplicationIsRefused`, 07/12/2026) |
| T-PP7 | Q108 | scenario | Như T-PP6 nhưng hết hạn đúng hôm nay | Tạo đơn thành công | Đạt (`#faceOnApplicationEndingTodayIsAccepted`, 07/12/2026) |
| T-EL1 | Q102, D34 | unit | `FREE_ELDERLY` `PENDING`, căn cước `PENDING`, người sinh 1960; nhân viên duyệt | Hồ sơ `APPROVED` và căn cước được duyệt cùng lúc | Đạt (`EntitlementReviewSeniorTest#approveAlsoApprovesPendingIdentity`, 07/12/2026) |
| T-EL2 | D35 | unit | Như T-EL1; nhân viên từ chối kèm lý do | Hồ sơ `REJECTED`, căn cước `PENDING` bị từ chối cùng lý do; căn cước không còn `PENDING` thì giữ nguyên | Đạt (`#rejectAlsoRejectsPendingIdentity`, `#rejectKeepsAnApprovedIdentity`, 07/12/2026) |
| T-EL3 | Q104 | unit | Nhân viên sửa ngày sinh thành người dưới 60 (sinh 01/01/1970, ngày duyệt 07/12/2026) | `ENTITLEMENT_SENIOR_UNDER_AGE`, hồ sơ vẫn `PENDING`, ngày sinh cũ giữ nguyên, căn cước không được duyệt | Đạt (`#correctedDateOfBirthUnder60IsRefused`, 07/12/2026) |
| T-EL4 | Q102 | unit | Sinh nhật thứ 60 đúng ngày duyệt (07/12/1966): đủ; ngày hôm sau (08/12/1966): chưa đủ | `>= 60` được duyệt; chưa đủ bị `ENTITLEMENT_SENIOR_UNDER_AGE` (CLAUDE.md, "từ 60 không phải trên 60") | Đạt (`#sixtiethBirthdayTodayIsEligible`, `#sixtiethBirthdayTomorrowIsRefused`, 07/12/2026) |
| T-EL5 | Q104 | unit | Nhân viên sửa ngày sinh thành 20/05/1959 | Ghi vào căn cước và hồ sơ khách; một dòng `tblSystemLog` nêu ngày cũ và mới; gửi đúng ngày đang lưu thì không ghi log | Đạt (`#correctedDateOfBirthIsSavedAndLogged`, `#sameDateOfBirthIsNotLogged`, 07/12/2026) |
| T-EL6 | Q104 | unit | Không có ngày sinh lưu và không gửi ngày | `ENTITLEMENT_SENIOR_UNDER_AGE` | Đạt (`#missingDateOfBirthIsRefused`, 07/12/2026) |
| T-SH1 | C11, C13 | scenario | `GET /ticket-products/shelf`, có `TICKET:PURCHASE`; khách thường và khách ưu tiên | 200, 3 dòng; tháng: tiêu chuẩn 500,000, ưu tiên 250,000; ngày 50,000, tuần 200,000 (giá seed V18, hằng số của `TicketSalesScenarioSupport`) | Đạt (`TicketShelfScenarioTest#standardRiderSeesOneRowPerProduct`, `#priorityRiderSeesPriorityMonthPrice`, 07/12/2026) |
| T-SH3 | C13 | review | Không có truy vấn giá nào tăng theo số sản phẩm | Một truy vấn gom giá (`findActiveForProducts`), quyền ưu tiên kiểm một lần | Chưa có test tự động; kiểm bằng đọc code (`TicketPriceServiceImpl.listShelf`) |
| T-SH2 | C11 | scenario | Phiên không có quyền `TICKET:PURCHASE` (thiếu vai trò `PASSENGER`) | 403 | Đạt (`#callerWithoutPurchasePermissionIsRefused`, 07/12/2026) |
| T-RG1 | Q99 | regression | `FareMedium*`, `TicketThenActivateAppQr*`, `TicketOrder*`, `TicketLifecycle*`, `PassAllocation*`, `ConcessionRefundAllocation*`, `SalesQuery*` | Qua; không sửa giá trị mong đợi | Đạt (9 lớp, 75 ca, 07/12/2026) |
| T-FE1 | Q104, C14 | frontend | `npx tsc --noEmit` (web), `check-i18n`, `eslint` các file đổi | Không lỗi | Đạt (tsc, check-i18n 3090 khóa, eslint 0 lỗi); `npm run typecheck` của mobile có 2 lỗi cũ ở `TopUpForm.tsx` |
| T-FE2 | | frontend | `EntitlementReviewPanel.test.tsx` T12 | Qua | **Không đạt, lỗi có từ trước**: cũng hỏng với bản panel gốc (`git show HEAD`), quá thời gian chờ 10 giây ở dòng 50 |

## Bổ sung 10/12/2026: nháp đăng ký miễn giảm, `PENDING` vẫn mua vé (SPECS §4.16, PLAN §16)

Không có con số khóa mới. Giá lấy từ dữ liệu seed của API, ca kiểm không tự tính.

| Mã | Hành vi | Nguồn | Cách kiểm | Kết quả |
|---|---|---|---|---|
| T-DR1 | Lưu nháp rồi đọc lại cùng tài khoản trả đúng căn cước, minh chứng, ảnh mặt | Q109 | Vitest `registrationDraft` (IndexedDB giả trong jsdom) | Đạt |
| T-DR2 | Nháp tài khoản khác không đọc được; nháp quá 7 ngày trả `null` và bị xóa | Q115 | Vitest | Đạt |
| T-DR3 | `clearAllRegistrationDrafts` xóa hết (đăng xuất) | Q115 | Vitest | Đạt |
| T-DR4 | Không có IndexedDB: lưu và đọc không ném lỗi, trả `null` | Q115 | Vitest | Đạt |
| T-DR5 | Vào lại đăng ký khi có nháp và server chưa có hồ sơ: mở thẳng Confirm, có nút Quay lại | Q109 | Vitest component `EntitlementRegistrationFlow` | Chưa có ca tự động (kiểm bằng tay ở bước duyệt giao diện) |
| T-DR6 | Server có hồ sơ `PENDING`: mở màn "đã nộp", không có nút Nộp, có nút "Về trang chủ", nháp cũ bị xóa | Q112 | Vitest component | Đạt |
| T-DR7 | Nộp xong thì xóa nháp | Q109 | Vitest component | Chưa có ca tự động (kiểm bằng tay) |
| T-PN1 | Hồ sơ `PENDING` (mọi nhóm): màn chọn vé hiện thẻ thông báo và cho bấm tiếp, vé tháng không bị khóa | Q110 | Vitest `ProductPicker`, `BuyTicketFlow` | Đạt |
| T-PN2 | Thẻ thông báo không có chữ "hoàn" | Q113, Q116 | Vitest | Đạt |
| T-PN3 | `FREE_*` `APPROVED`: màn miễn phí, không có bộ chọn vé | Q111 | Vitest `BuyTicketFlow` (đã có) | Đạt (ca BuyTicketFlow hiện có) |
| T-PN4 | `PRIORITY_*` `APPROVED`: vẫn vào mua vé giá ưu tiên | Q111 | Vitest `BuyTicketFlow` (đã có) | Đạt ở server (T-SV1); mức màn chưa có ca cho hồ sơ `PRIORITY_*` `APPROVED` |
| T-SV1 | Server: hồ sơ `PENDING`, đơn có vé tháng: tạo đơn 201, giá `STANDARD` | Q110 | `TicketOrderPendingReviewScenarioTest` (cần Postgres) | Đạt |
| T-SV2 | Server: thanh toán đơn vé tháng khi `PENDING` thành công | Q110 | cùng lớp | Đạt |
| T-SV3 | Server: `FREE_*` `APPROVED` tạo đơn: 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS` | Q111 | cùng lớp | Đạt |
| T-SV4 | Kệ giá không còn trường `blockedByPendingReview` | Q110 | `docs/api` xuất lại | Đạt |

Screens (kiểm bằng mắt sau `approve ui`): Confirm (thẻ ảnh, nút sửa), "đã nộp", thẻ thông báo ở màn chọn vé (điện thoại 360px và máy tính).

## Bổ sung 10/12/2026: staff chọn lỗi khi từ chối (SPECS §4.17, PLAN §17)

| Mã | Hành vi | Nguồn | Cách kiểm | Kết quả |
|---|---|---|---|---|
| T-RJ1 | Từ chối với `PROOF`: hồ sơ `REJECTED`, căn cước `PENDING` giữ nguyên | Q118 | JUnit `EntitlementReviewServiceImpl` | Thay bởi T-PR (SPECS 4.18) |
| T-RJ2 | Từ chối với `IDENTITY` hoặc `BOTH`: hồ sơ và căn cước `PENDING` mới nhất đều `REJECTED`, cùng lý do | Q118 | JUnit | Thay bởi T-PR |
| T-RJ3 | `IDENTITY` hoặc `BOTH` khi căn cước đã `APPROVED`: 409 `ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING`, hồ sơ vẫn `PENDING` | Q119 | JUnit | Thay bởi T-PR |
| T-RJ4 | Không gửi `rejectScope`: `FREE_ELDERLY` từ chối cả căn cước `PENDING`, loại khác chỉ hồ sơ | Q117 | JUnit (ca hiện có) | Thay bởi T-PR |
| T-RJ5 | Màn staff: hai lựa chọn có căn cước bị khóa khi căn cước không `PENDING`; chọn lỗi rồi gửi đúng `rejectScope` | Q117, Q119 | Vitest `EntitlementReviewPanel` | Thay bởi T-PR8 |
| T-RJ6 | Khách vào lại sau từ chối: căn cước `REJECTED` hiện form, căn cước đã duyệt hiện thẻ lý do và ảnh; màn mua vé không hiện thông báo từ chối | Q120 | Vitest `EntitlementRegistrationFlow`, `BuyTicketFlow` | Thay bởi T-PR8 |

## Bổ sung 10/12/2026: duyệt từng phần (SPECS §4.18, PLAN §18). Thay T-RJ1 đến T-RJ6

| Mã | Hành vi | Nguồn | Cách kiểm | Kết quả |
|---|---|---|---|---|
| T-PR1 | Từ chối với phần `PROOF`: file minh chứng `REJECTED` kèm ghi chú, ảnh mặt `ACCEPTED`, căn cước `PENDING` giữ nguyên, hồ sơ `REJECTED` | Q125, Q128, Q129 | JUnit `EntitlementReviewServiceImpl` | Đạt |
| T-PR2 | Từ chối với phần `IDENTITY`: căn cước `PENDING` bị từ chối với ghi chú của khung căn cước | Q125 | JUnit | Đạt |
| T-PR3 | Phần `IDENTITY` khi căn cước đã duyệt: 409, không đổi gì | Q127 | JUnit | Đạt |
| T-PR4 | Phần `PROOF` cho `FREE_ELDERLY` hoặc phần thiếu ghi chú: 422 `ENTITLEMENT_REJECT_PART_INVALID` | Q125 | JUnit | Đạt |
| T-PR5 | Duyệt khi căn cước `PENDING` (loại không phải `FREE_ELDERLY`): căn cước được duyệt, mọi file `ACCEPTED` | Q130 | JUnit | Đạt |
| T-PR6 | Nộp lại với `reuseFromEntitlementId`, không gửi minh chứng: hồ sơ mới có minh chứng và ảnh mặt Đạt chép từ hồ sơ cũ; minh chứng cũ bị từ chối thì 422 | Q129 | Scenario (Postgres) | Đạt |
| T-PR7 | Hồ sơ miễn giảm nộp được khi căn cước của người từ 60 tuổi còn `PENDING`, và duyệt hồ sơ thì duyệt luôn căn cước; chưa có căn cước thì 422 `ENTITLEMENT_VERIFICATION_REQUIRED` (`holdForReview` đã gỡ theo Q134) | Q130, Q134 | `EntitlementPartReviewScenarioTest` (2 ca) | Đạt |
| T-PR8 | Màn staff: ba khung, Duyệt chỉ bật khi mọi khung Đạt, Không đạt đòi ghi chú, căn cước đã duyệt hiện "Đã xác thực"; màn khách mở đúng bước bị từ chối; nút con mắt mở hộp xem | Q125, Q127, Q129, Q131 | Vitest | Đạt |

### Kết quả chạy lát 10/12/2026 (bước 4)

| Lệnh | Kết quả |
|---|---|
| `bash scripts/unipass.sh test TicketOrderPendingReviewScenarioTest` | 8 ca, đạt |
| `bash scripts/unipass.sh test EntitlementReviewPartsTest,EntitlementReviewSeniorTest,IdentityVerificationUnitTest` | 22 ca, đạt |
| `bash scripts/unipass.sh test IdentityRejectCascadeTest` | 2 ca, đạt |
| `bash scripts/unipass.sh test EntitlementPartReviewScenarioTest` | 5 ca, đạt |
| `bash scripts/unipass.sh test SchemaMigrationTest` | 31 ca, đạt (V58 trên CSDL rỗng) |
| `bash scripts/unipass.sh test` (toàn bộ) | 1532 ca; 8 hỏng và 4 không dựng được ngữ cảnh, đều ngoài lát này: `Uni95Journey*`, `TicketDemoSeedScenarioTest` (luật vé dài hạn cần căn cước đã xác thực). `SchemaMigrationTest` đã sửa kỳ vọng 56 thành 58 và đạt |
| `npx vitest run` (toàn bộ) | 730 ca; 710 đạt, 20 hỏng ở 10 file, đều hỏng từ trước (cổng soát vé, menu, thông báo, đăng nhập, `IdentityReviewPanel`) |
| `npx tsc --noEmit` | sạch |
| `npm run build` | biên dịch, kiểm kiểu và sinh trang qua; dừng ở cảnh báo bảo mật phiên bản Next.js (ngoài lát này) |
| `bash scripts/unipass.sh docs` | `export=ok`, `check=ok` |

| Mã | Hành vi | Nguồn | Cách kiểm | Kết quả |
|---|---|---|---|---|
| T-RJ7 | Từ chối căn cước ở màn riêng thì hồ sơ miễn giảm `PENDING` bị từ chối theo cùng lý do (`IdentityRejectCascadeTest`, 2 ca). Hiện chỉ chạy qua service vì server chưa có controller `/identities` (REVIEW R1, câu hỏi Q-S2) | Q123 | JUnit | Đạt (mức service) |
| T-RJ8 | Nhãn "Ảnh khuôn mặt / Chân dung" ở màn staff và câu thông báo "chụp lại ảnh khuôn mặt" cho `FREE_ELDERLY` | Q122 | | Chưa có ca tự động |
| T-PR4b | Ghi chú dài hơn 300 ký tự bị từ chối | Q125 | `EntitlementReviewPartsTest` | Đạt |
| T-PR6b | Nộp lại kèm minh chứng mới mà thiếu thông tin liên hệ bị từ chối | Q129 (REVIEW R4) | `EntitlementPartReviewScenarioTest` | Đạt |
| T-ID1 | Hồ sơ `PENDING`: trả ảnh căn cước đang chờ duyệt đúng loại ảnh, mỗi lần tải ghi nhật ký có mã nhân viên | Q135 | `PassengerFacePhotoIdDownloadTest` | Đạt |
| T-ID2 | Hồ sơ đã quyết định: 404, không đọc ảnh, không ghi nhật ký | Q135 | `PassengerFacePhotoIdDownloadTest` | Đạt |
| T-ID3 | Căn cước `REJECTED` không bao giờ được trả | Q133 | `PassengerFacePhotoIdDownloadTest` | Đạt |
| T-FL1 | Nộp dở: hồ sơ đã có trên server mà ảnh mặt chưa tới thì khách chỉ gửi lại ảnh, không bị kẹt (REVIEW R2) | Q112 | | Chưa có ca tự động |
