# PLAN: UNI-97 — UniPass Guard (AI chống gian lận)

Spec: `.vibe/UNI-97/SPECS.md` (`APPROVED`, `approve 1` 2026-12-01; mọi Answer Q1–Q39). Chế độ: `auto`.
Framework: Spring Boot 3.4 (`server/`, một chỗ tính đặc trưng, registry, phân quyền) + FastAPI (`api/`, chỉ huấn luyện và chấm điểm, **không nối cơ sở dữ liệu, không đọc, ghi tiền**) + Next.js (`frontend/`, chỉ hiển thị).
Đã gộp `origin/develop` (UNI-91, UNI-98 của Kiên): migration kế tiếp là **V52**.

Cách đọc: cột "Spec" trỏ về Answer hoặc mục của `SPECS.md`. Điều chưa có trong spec ghi ở mục **Quyết định thiết kế cần người dùng kiểm tra** (cuối file), không phải sự thật của spec.

## 1. Kiến trúc và luồng

```
Quẹt thẻ (có sẵn)  →  tblTapEvent / tblTapAttempt / tblRide   (cổng KHÔNG đổi, UP-AI-04)
Nút "Chấm điểm ngay" (AI:MODEL_TRAIN hoặc AI:READ+quyền chấm, Q16, Q35)
  → GuardScoringService (Spring)
      1. FraudFeatureBuilder: SQL đọc tblTapEvent, tblTapAttempt, tblRide, tblStop, tblRouteVariantStop  (đặc trưng F2..F7, F12; Q34)
      2. POST api /fraud/score  (FastAPI chấm điểm phân vị; Q7)
      3. τ = 1 − k ÷ N  (Q9, Q27 b), MEDIUM từ τ, HIGH ≥ 0,999 (Q8)
      4. ghi tblFraudAlert + tblFraudAlertRide (+ tblAiFeatureSnapshot, tblSystemLog)
      5. chọn 5 thẻ ngẫu nhiên dưới ngưỡng ghi tblAiLabel (chờ gắn nhãn, Q35)
Nhân viên (AI:FRAUD_REVIEW, Q19, Q37): xem, UNDER_REVIEW, CONFIRMED, FALSE_POSITIVE, DISMISSED (đóng hàng loạt, Q20 a)
  → CONFIRMED / FALSE_POSITIVE ghi tblAiLabel (nhãn 1 / 0)
Người huấn luyện (AI_TRAINER, AI:MODEL_TRAIN): Train / Retrain  → version mới SHADOW trong tblAiModelRegistry
Người duyệt (AI_APPROVER, AI:MODEL_PROMOTE): Thăng cấp (QG1–QG6) / Rollback
```

Quy tắc kiến trúc: đặc trưng chỉ tính ở Spring (Q36 a). FastAPI nhận ma trận số, trả điểm. Điểm không bao giờ ghi số tiền hay đổi ví, sổ cái, chuyến, giá, vé (UP-AI-04, UP-AI-05).

## 2. API docs (bước 3 chú thích, bước 4 xuất)

| Endpoint | Quyền | Tag |
|---|---|---|
| GET `/fraud-alerts` (sửa: thêm bộ lọc trạng thái) | `FRAUD:VIEW` **hoặc** `AI:FRAUD_REVIEW` | Fraud |
| GET `/fraud-alerts/{id}` | như trên | Fraud |
| PUT `/fraud-alerts/{id}/review` | `AI:FRAUD_REVIEW` | Fraud |
| POST `/fraud-alerts/dismiss` (đóng hàng loạt) | `AI:FRAUD_REVIEW` | Fraud |
| POST `/ai-guard/scoring-runs` ("Chấm điểm ngay") | `AI:MODEL_TRAIN` | AiGuard |
| GET `/ai-guard/random-samples` và PUT `/ai-guard/random-samples/{labelId}` (gắn nhãn mẫu ngẫu nhiên) | `AI:FRAUD_REVIEW` | AiGuard |
| POST `/ai-guard/simulation` (tạo dữ liệu mô phỏng 7.000 thẻ (6.800 + 200, Q46 a)) | `AI:MODEL_TRAIN` | AiGuard |
| GET `/ai-guard/models`, GET `/ai-guard/models/{id}` | `AI:READ` | AiGuard |
| POST `/ai-guard/models/train`, POST `/ai-guard/models/{id}/retrain` | `AI:MODEL_TRAIN` | AiGuard |
| POST `/ai-guard/models/{id}/promote`, POST `/ai-guard/models/{id}/rollback` | `AI:MODEL_PROMOTE` | AiGuard |

Mã lỗi mới (thêm vào `ErrorCode`): `FRAUD_ALERT_NOT_FOUND` 404, `FRAUD_ALERT_STATUS_INVALID` 422, `AI_MODEL_NOT_FOUND` 404, `AI_MODEL_NOT_SHADOW` 422, `AI_MODEL_SAME_PERSON` 403 (QG6), `AI_MODEL_GATE_FAILED` 422 (kèm cổng nào rớt), `AI_MODEL_ARTIFACT_MISMATCH` 422 (sha256), `AI_GUARD_NO_ACTIVE_MODEL` 409, `AI_SCORER_UNAVAILABLE` 503. Xuất `docs/api/` bằng `scripts/unipass.sh docs`.

## 3. Migration `V52__ai_guard.sql` (Q33 a; chỉ **thêm**, không xóa, đổi tên, chuyển cột nào)

| Thay đổi | Chi tiết |
|---|---|
| `tblAiModelRegistry` thêm cột | `TrainType varchar(10)` (`TRAIN`, `RETRAIN`), `ParentModelId int` (khóa ngoại về chính bảng), `TrainedBy uuid` (khóa ngoại `tblUserAccount`), `ApprovedBy uuid`, `ApprovedAt timestamptz`, `ArtifactSha256 char(64)`, `ScoreType varchar(20)` (`PERCENTILE`, `PROBABILITY`), `Threshold numeric(7,6)`. Mọi cột NULL được (dòng cũ giữ nguyên) |
| Dãy số cho `ModelId` | `create sequence tblAiModelRegistry_ModelId_seq start 100` (cột `ModelId` hiện **không** tự tăng, 1 và 2 đã dùng) |
| Một model `ACTIVE` mỗi mã | chỉ mục duy nhất từng phần trên `ModelCode` khi `Status = 'ACTIVE'` |
| `tblFraudAlertRide` | `10-ai.md` §4.4: `FraudAlertId` (khóa ngoại, `ON DELETE CASCADE`), `RideId`, `RideBusinessDate`, `RoleInAlert` (`EVIDENCE`, `PRIMARY`, `CONTEXT`). Khóa chính ba cột. Khóa ngoại về `tblRide (RideId, BusinessDate)` (chiều Alert đến Ride, được phép; chiều ngược lại bị cấm) |
| `tblAiFeatureSnapshot` | `10-ai.md` §4.9, **không phân vùng** (`CLAUDE.md`): `FeatureSnapshotId` (identity), `BusinessDate`, `SubjectType`, `SubjectId`, `FeatureVector jsonb`, `ModelId` (khóa ngoại), `CreatedAt`. Khóa chính `(FeatureSnapshotId, BusinessDate)` |
| `tblAiLabel` (mới, Q33 a) | `LabelId` identity, `SubjectType` (`FARE_MEDIUM`), `SubjectId varchar(40)`, `Label smallint` (0 hoặc 1, **NULL chỉ khi** `LabelSource = 'RANDOM_SAMPLE'` đang chờ nhãn), `LabelSource` (`SIMULATED`, `ALERT_REVIEW`, `RANDOM_SAMPLE`), `FraudAlertId` NULL (khóa ngoại), `LabeledBy` NULL, `LabeledAt`, cột kiểm toán theo quy ước repo (`BaseEntity`). Thẻ mô phỏng = thẻ có nhãn `SIMULATED` (Q36 a) |
| Hạt giống quyền | `AI:FRAUD_REVIEW`, `AI:MODEL_TRAIN`, `AI:MODEL_PROMOTE` (Q37 b) vào `tblPermission` |
| Hạt giống vai trò | `AI_TRAINER` ("Người huấn luyện AI", `GLOBAL`, `ALL`) và `AI_APPROVER` ("Người duyệt model AI", `GLOBAL`, `ALL`) (Q39 a) |
| Gán quyền cho vai trò | `OPERATOR_STAFF`: `AI:FRAUD_REVIEW` (Q19). `AI_TRAINER`: `AI:READ`, `AI:MODEL_TRAIN`. `AI_APPROVER`: `AI:READ`, `AI:MODEL_PROMOTE`. `SYS_ADMIN`: **không** `AI:MODEL_PROMOTE` (Q39 a) |
| Dòng registry | dòng model Guard đầu tiên do **ứng dụng** ghi khi Train, không seed trong migration. Dòng `IMPOSSIBLE_TRAVEL_RULE` (ModelId 2) giữ nguyên (Q26) |

Tài liệu bắt buộc theo quy tắc đổi lược đồ: `docs/database/10-ai.md` (Nhật ký thay đổi thiết kế), `docs/database/01-iam-rbac.md` (mục 8, hai vai trò và ba quyền), `docs/database/00-danh-gia-va-pham-vi.md` dòng 48 (P0 thêm 3 bảng), `docs/specs/bao/srs-10b-canh-bao-gian-lan.md` (bỏ "ngoài phạm vi", Q2), `docs/report/00-phan-cong.md` và `CLAUDE.md` bảng Owners (Q3 a), `SPECS.md` §6, trang overview, `DELIVERY.md`.

## 4. Tài khoản hạt giống (Q33, theo mẫu `StaffSeeder`)

Thêm hai dòng vào `StaffSeeder` (mật khẩu và tên miền email vẫn từ `.env`, không ghi trong mã):

| StaffCode | Tổ chức | Chức danh (tiếng Việt) | Vai trò | Email (phần trước `@`) |
|---|---|---|---|---|
| `FMC-007` | `FMC` (Trung tâm QL&ĐH) | Người huấn luyện AI | `AI_TRAINER` | `fmc.ai-trainer` |
| `FMC-008` | `FMC` | Người duyệt model AI | `AI_APPROVER` | `fmc.ai-approver` |

Đặt tên theo đúng quy ước các tài khoản đã seed (`FMC-003 Người lập kỳ`, `FMC-004 Người duyệt bước 1`): mã `<tổ chức>-<số>`, email `<tổ chức>.<vai-trò-gạch-nối>`. Hai tài khoản này là hai người **khác nhau** để demo QG6. Người duyệt cảnh báo dùng tài khoản đã có (`transerco.operator-staff`, `metro.operator-staff`).

## 5. Backend

### 5.1 Hàm

| Hàm | Vào → ra | Lỗi | Spec |
|---|---|---|---|
| `FraudFeatureBuilder.build(asOf, windowHours)` | thời điểm → đặc trưng của từng thẻ | — | Q34, Q36 a, Q10 a, Q31 a |
| `ImpliedSpeedCalculator.speedKmh(...)` (thuần) | hai lượt quẹt (điểm dừng, giờ, tuyến) → km/h hoặc rỗng | — | Q31 a, Q10 a |
| `SpeedCeilingCalculator.ceilingKmh(modeA, modeB)` (thuần) | hai loại phương tiện → trần km/h | — | Q5 a (metro 80), Q32 (buýt 70), cặp khác loại lấy trần lớn hơn |
| `AlertThresholdCalculator.tau(k, n)` (thuần) | k, N → τ | N ≤ 0 | Q9, Q27 b |
| `AlertSeverityCalculator.severity(score, tau)` (thuần) | điểm, τ → `MEDIUM` / `HIGH` / không cảnh báo | — | Q8, Q29 a |
| `GuardScoringService.run(asOf)` | → số thẻ chấm, số cảnh báo, số mẫu ngẫu nhiên | `AI_GUARD_NO_ACTIVE_MODEL`, `AI_SCORER_UNAVAILABLE` | Q16, Q35 |
| `FraudAlertReviewService.review / dismissBatch` | id, trạng thái mới, ghi chú → cảnh báo | `FRAUD_ALERT_STATUS_INVALID` | Q21 a, Q20 a |
| `AiLabelService` | ghi nhãn `ALERT_REVIEW`, `RANDOM_SAMPLE`, `SIMULATED` | — | Q33 a, Q35 |
| `GuardSimulationService.generate(seed, nNormal, nFraud)` | → thẻ, lượt quẹt, lượt từ chối, chuyến, nhãn trong DB | — | Q12, Q36 a |
| `GuardSimulationGenerator` (thuần, `java.util.Random(seed)`) | seed → sự kiện mô phỏng có ca khó | — | Q12 |
| `AiGuardModelService.train / retrain` | thuật toán / `parentModelId` → dòng registry `SHADOW` | `AI_SCORER_UNAVAILABLE` | Q13 c, Q14 a |
| `AiGuardModelService.promote` | `modelId` → dòng `ACTIVE`, dòng cũ `RETIRED` | `AI_MODEL_NOT_SHADOW`, `AI_MODEL_SAME_PERSON`, `AI_MODEL_GATE_FAILED` | QG1–QG6, Q39 a |
| `AiGuardModelService.rollback` | `modelId` (`RETIRED`) → `ACTIVE` | `AI_MODEL_NOT_FOUND` | `10-ai.md` §4.1 |
| `QualityGateCalculator.evaluate(...)` (thuần) | số liệu → từng cổng đạt hay rớt | — | QG1–QG5 (hướng dẫn mục 7.2, Q9) |
| `GuardScoringClient` (HTTP tới FastAPI) | hàng đặc trưng → điểm | `AI_SCORER_UNAVAILABLE` | mẫu `HttpRecommendationScoringClient` |

Dùng lại: `GpsStopMatcher.haversineMetres` (số nguyên mét, đã có từ UNI-90) cho khoảng cách khác tuyến. Không viết lại Haversine.

### 5.2 File (production)

**Migration:** `db/migration/V52__ai_guard.sql`.
**Config:** `config/AiGuardProperties.java` (`unipass.guard.*`: `k`, `highScore`, `randomSamplesPerRun`, `shadowMinDays`, `minLabelsToRetrain`, `rMin`, `pMin`, `rho`, `busCeilingKmh`, `metroCeilingKmh`; đọc từ `.env`, không giá trị mặc định cứng), `application.properties` (tên biến môi trường), `AppConfig.java` (đăng ký properties và `RestTemplate` cho Guard), `scripts/init-env.mjs` (bổ sung khóa), `docker-compose.yml` (truyền biến).
**Entity:** `AiModelRegistry.java` (**sửa**: thôi chỉ đọc, map `Metrics` và 8 cột mới), `FraudAlert.java` (thêm `reviewedBy`, `reviewedAt`, `resolutionAction`; các cột đã có trong V12), `FraudAlertRide.java`, `AiFeatureSnapshot.java`, `AiLabel.java`.
**Repository:** `AiModelRegistryRepository.java` (**sửa**), `FraudAlertRepository.java` (**sửa**), `FraudAlertRideRepository`, `AiFeatureSnapshotRepository`, `AiLabelRepository`.
**Calculator (thuần):** `service/calculator/ImpliedSpeedCalculator`, `SpeedCeilingCalculator`, `AlertThresholdCalculator`, `AlertSeverityCalculator`, `QualityGateCalculator`, `GuardSimulationGenerator`.
**Service:** `FraudFeatureBuilder` (interface) + `impl/FraudFeatureBuilderImpl`; `GuardScoringService` + `impl`; `FraudAlertReviewService` + `impl`; `AiLabelService` + `impl`; `GuardSimulationService` + `impl`; `AiGuardModelService` + `impl`; `GuardScoringClient` + `impl/HttpGuardScoringClient`; `FraudAlertQueryService` + `impl` (**sửa**: lọc, chi tiết).
**DTO:** `dto/request/guard/*` (Train, Retrain, Review, DismissBatch, Simulation, RandomSampleLabel), `dto/response/guard/*` (AiGuardModelResponse, ScoringRunResponse, RandomSampleResponse), `dto/response/fraud/FraudAlertResponse.java` (**sửa**), `FraudAlertDetailResponse`.
**Mapper (MapStruct, bắt buộc):** `mapper/FraudAlertMapper` (**sửa**, thêm `toDetailResponse`), `mapper/AiGuardModelMapper` (mới).
**Controller:** `FraudAlertController` (**sửa**), `AiGuardController` (mới).
**Seeder:** `database/StaffSeeder.java` (**sửa**, thêm `FMC-007`, `FMC-008`).
**Khác:** `exception/ErrorCode.java`, `constant/ResponseMessage.java` (thêm mã), `FraudTravelAlertServiceImpl` (**chưa sửa** ở bước này, chờ Q4 b: đổi loại cảnh báo của luật cũ thành `DUPLICATE_TAP` được lập kế hoạch ở mục 5.3).

### 5.3 Luật cũ (Q4 b)

Luật 60 giây hiện tại không xét quãng đường. Theo Q4 (b) và Q30 (a): **thôi bắn `IMPOSSIBLE_TRAVEL` bằng khoảng thời gian**, và `DUPLICATE_TAP` đọc từ `tblTapAttempt` (quẹt vào lần hai bị từ chối `TAP_ALREADY_IN`). Việc này sửa `FraudTravelAlertServiceImpl` (file của UNI-100, Bảo), nên **ghi rõ trong DELIVERY** và dùng test T8 của UNI-100 (`TapRideScenarioTest`) làm hàng rào: test này sẽ phải sửa theo hành vi mới. Chi tiết ngưỡng giây của `DUPLICATE_TAP` và "cổng" (`DeviceId` hay `StopId`) **chưa được trả lời đủ** (Q30 chỉ ghi "a"), xem mục 8 (D5).

## 6. FastAPI (`api/`)

**Thư mục:** `domain/` thuần (không import FastAPI, theo `unipass-fastapi`), `application/` use case, `app/` HTTP.

| File | Việc |
|---|---|
| `domain/guard_features.py` | tên và thứ tự đặc trưng (F2, F3, F4, F5, F6, F7, F12) |
| `domain/guard_split.py` | chia 70/15/15 phân tầng theo nhãn (train, validation, test; Q46), kiểm tra chéo 5 phần phân tầng trong tập train (Q12) |
| `domain/guard_isolation.py` | Isolation Forest, điểm thô = −`score_samples`, **phân vị** trong nhóm tham chiếu cố định lúc train (Q7), nhóm tham chiếu lưu cùng artifact |
| `domain/guard_forest.py` | Random Forest, `class_weight="balanced"`, điểm là xác suất **chưa hiệu chỉnh** (`ScoreType = PROBABILITY`) |
| `domain/guard_evaluation.py` | ma trận nhầm lẫn, Precision, Recall, F1, F2, PR-AUC, P@k, chi phí 5·FN + 1·FP (Q9) |
| `domain/guard_explain.py` | lý do: robust z cho đặc trưng liên tục (F3, F4), đặc trưng đếm so với phân vị 99 của thẻ bình thường (Q11 a); permutation importance toàn cục |
| `application/guard_train.py`, `guard_retrain.py`, `guard_score.py` | use case; Retrain kế thừa thuật toán và cấu hình của version gốc, báo thêm chỉ số so với version gốc **trên cùng tập test** |
| `application/guard_model_store.py` | `models/guard/versions/<id>/model.joblib` + `card.json` + sha256; kiểm sha256 trước khi nạp (từ chối nếu lệch); **không** có `active.json` cho Guard (trạng thái `ACTIVE` do registry ở Spring quyết) |
| `app/routers/guard.py`, `app/schemas/guard.py` | `POST /fraud/models/train`, `POST /fraud/models/retrain`, `POST /fraud/score`, `GET /fraud/models`, `GET /fraud/models/{versionId}` |
| `app/main.py` | gắn router `guard` (cạnh `journey`, `recommendation`) |
| `tests/domain/test_guard_*.py`, `tests/test_guard_api.py` | Pytest |

Thư viện: chỉ `scikit-learn==1.6.0`, `numpy==2.2.1`, `joblib==1.4.2` đã có trong `api/pyproject.toml` (Q17 a). Không `shap`.
Dữ liệu huấn luyện đi từ Spring sang FastAPI dạng JSON, FastAPI **không** lưu bảng nào trong PostgreSQL.

## 7. Frontend (`frontend/`, vi và en, mặc định vi; Q22 a, Q38 a)

| File | Việc |
|---|---|
| `features/fraud/components/FraudAlertList.tsx` (**sửa**) | bộ lọc trạng thái, chọn nhiều dòng, nút "Bỏ qua" hàng loạt |
| `features/fraud/components/FraudAlertDrawer.tsx` (mới) | chi tiết: lý do, các lượt quẹt liên quan theo thời gian, bản đồ hai điểm quẹt (tái dùng thành phần Leaflet đã có ở `features/gate/components/RouteMap.tsx` nếu dùng lại được), nút "Xác nhận gian lận", "Báo nhầm" (chỉ hiện khi có `AI:FRAUD_REVIEW`) |
| `features/aiModels/components/AiModelScreen.tsx` (**sửa, file của Kiên**) | thêm bộ chọn loại model: "Xếp hạng hành trình" (UNI-91, giữ nguyên) và "AI Guard" |
| `features/aiModels/guard/*` (mới) | tab Tổng quan (thẻ chỉ số so với luật, ma trận nhầm lẫn), Dữ liệu (tạo dữ liệu mô phỏng, số nhãn), Phiên bản (trạng thái `SHADOW`/`ACTIVE`/`RETIRED`, người train, người duyệt, nút Thăng cấp, Rollback), Huấn luyện (Train, Retrain), Chấm điểm ("Chấm điểm ngay", danh sách mẫu ngẫu nhiên để gắn nhãn) |
| `services/aiGuardService.ts`, `services/fraudAlertService.ts` (**sửa**), `types/aiGuard.ts`, `types/fraud.ts` (**sửa**) | gọi API, kiểu dữ liệu, không `any` |
| `components/layout/navConfig.ts` (**sửa, file của Kiên**) | mục `ai-models` chấp nhận thêm vai trò `AI_TRAINER`, `AI_APPROVER` (hiện chỉ `SYS_ADMIN`) |
| `lib/i18n/dictionaries/vi.json`, `en.json` | các khóa mới |
| `features/auth/lib/demoStaffEmails.ts` (**sửa, file của Kiên**) | thêm hai tài khoản demo `fmc.ai-trainer`, `fmc.ai-approver` (theo thứ tự `StaffSeeder`) |
| `tests/features/aiModels/guardView.test.ts` | Vitest cho hàm hiển thị thuần |

Màn hình **không** tính τ, điểm hay chi phí: chỉ hiển thị số API trả về (thanh trượt ngưỡng dùng các điểm do API tính sẵn).

## 8. Quyết định thiết kế cần người dùng kiểm tra (spec im lặng hoặc suy ra)

| # | Quyết định của kế hoạch | Lý do | Khi nào hỏi |
|---|---|---|---|
| D1 | Quyền `AI:FRAUD_REVIEW` **bao gồm quyền xem**: `GET /fraud-alerts` chấp nhận `FRAUD:VIEW` hoặc `AI:FRAUD_REVIEW`. `OPERATOR_STAFF` hiện **không** có `FRAUD:VIEW` | không sửa việc cấp `FRAUD:VIEW` đã có (`V23`) | Báo ở DELIVERY |
| D2 | Cảnh báo **không** lọc theo tổ chức (bảng `tblFraudAlert` không có cột tổ chức). `OPERATOR_STAFF` (`OWN_ORGANIZATION`) sẽ thấy cảnh báo của mọi tổ chức | thiết kế bảng không cho lọc | **Hỏi ở bước 3 (rà soát), liên quan quyền truy cập** |
| D3 | Chuyển trạng thái cảnh báo: `NEW` sang `UNDER_REVIEW`, `CONFIRMED`, `FALSE_POSITIVE` hoặc `DISMISSED`; `UNDER_REVIEW` sang ba trạng thái cuối; **trạng thái cuối không đổi lại được** | Q21 (a) chỉ nói "đổi `Status`, ghi `ReviewedBy`, `ReviewedAt`, `ResolutionAction = NONE`", không nói ma trận chuyển | **Hỏi ở bước 3 (rà soát), liên quan trạng thái** |
| D4 | Model đầu tiên (chưa có `ACTIVE`): QG1 được **bỏ qua**, các cổng QG2 đến QG5 vẫn áp dụng; `AI_MODEL_SAME_PERSON` vẫn áp dụng | hướng dẫn mục 7.2 chỉ nêu QG1 khi đã có `ACTIVE` | Báo ở DELIVERY |
| D5 | **[HẾT HIỆU LỰC từ Q44 (a): không còn cảnh báo của luật; quẹt lặp chỉ là đặc trưng F12]** `DUPLICATE_TAP`: đọc `tblTapAttempt` (`TAP_ALREADY_IN`); "cổng" = `DeviceId`; ngưỡng giây lấy từ biến môi trường `UNIPASS_FRAUD_DUPLICATE_TAP_SECONDS` (giá trị demo 60, đang là `UNIPASS_FRAUD_MIN_TRAVEL_SECONDS`) | Q30 chỉ ghi "a" | **Hỏi nếu cần chốt số** |
| D6 | Mã model Guard trong registry: `ModelCode = FRAUD_GUARD`; thuật toán `ISOLATION_FOREST` hoặc `RANDOM_FOREST`; `ModelPurpose = FRAUD` | Q26 (a) nói "thêm dòng model mới (ví dụ `FRAUD_IFOREST`)" | Báo ở DELIVERY |
| D7 | Rollback đưa version `RETIRED` về `ACTIVE`, dòng đang `ACTIVE` thành `RETIRED`, người thực hiện phải có `AI:MODEL_PROMOTE` | `10-ai.md` mục 7.1 (`RETIRED` sang `ACTIVE` "rollback có duyệt") | Báo ở DELIVERY |
| D8 | **[ĐÃ ĐỔI bởi D15: 6.800 + 200, Q46 a]** Kích thước dữ liệu mô phỏng: 3.000 thẻ bình thường và 90 gian lận (seed 42); sinh bằng Java thuần, ghi bằng JDBC theo lô, **tắt mặc định** (chỉ chạy khi gọi `POST /ai-guard/simulation`) | Q12, Q36 a | Báo ở DELIVERY |

## 9. Lệnh kiểm thử và tài liệu

| Việc | Lệnh |
|---|---|
| Kiểm thử Java (cần Postgres) | `bash scripts/unipass.sh test GuardScenarioTest,GuardCalculatorTest,FraudAlertReviewScenarioTest,AiGuardModelScenarioTest,IamSeedScenarioTest,SchemaMigrationTest,TapRideScenarioTest` |
| Kiểm thử Python | `cd api && pip install -e ".[dev]" && pytest tests/domain/test_guard_*.py tests/test_guard_api.py` |
| Kiểm thử Frontend | `cd frontend && npx tsc --noEmit` (bước 3a), rồi `npm run lint`, `npx vitest run tests/features/aiModels/guardView.test.ts` |
| Xuất tài liệu API | `bash scripts/unipass.sh docs` (đến khi `check=ok`) |
| Bộ quy tắc | `node scripts/sync-claude-rules.mjs --check`, `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs` |

## 10. Tài liệu overview (chưa tạo, bước 4)

Theo Q24: `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-97-ai-guard.md` (chính), `docs/overview/chuong-1-co-so/tuan-anh/uni-97-ai-guard.md` (ngắn), `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-97-ai-guard.md` (sau khi test), cùng một đoạn trong `docs/report/03-tuan-anh.md`.

## 11. File của người khác bị chạm (để báo trước)

| File | Chủ | Thay đổi | Lý do |
|---|---|---|---|
| `AiModelScreen.tsx`, `navConfig.ts`, `demoStaffEmails.ts` | Kiên (UNI-91) | thêm bộ chọn loại model, vai trò mới, hai tài khoản demo | Q38 a, Q39 a, Q33 |
| `StaffSeeder.java`, `IamSeedScenarioTest.java`, `SchemaMigrationTest.java` | Kiên | thêm 2 tài khoản (17 thành 19), số vai trò, V52 | Q33 |
| `FraudTravelAlertServiceImpl.java`, `TapRideScenarioTest.java` (T8) | Bảo (UNI-100) | đổi luật 60 giây | Q4 b, Q3 a |
| `AiModelRegistry.java`, `FraudAlert*.java` | UNI-37, UNI-100 | thôi chỉ đọc, thêm cột | Q33 |
| `docs/database/10-ai.md`, `01-iam-rbac.md`, `srs-10b`, `00-phan-cong.md`, `CLAUDE.md` | nhiều người | ghi nhật ký, cập nhật phạm vi và chủ sở hữu | Q2, Q3, Q33 |

## 12. Thay đổi so với kế hoạch trong lúc viết mã (bước 3)

Các mục dưới đây **không có trong mục 5 đến 7** ở trên; ghi lại để người đọc rà soát biết. Mọi thay đổi chỉ nằm trong file mới hoặc file đã nêu ở mục 11.

| # | Thay đổi | Lý do |
|---|---|---|
| C1 | Thêm `service/calculator/GuardFeatureCalculator` (công thức F2, F3, F4, F5), `FraudAlertStatusCalculator` (ma trận trạng thái Q41), `AlertTypeCalculator` (loại cảnh báo theo lý do mạnh nhất, D10) | Công thức thuần để kiểm thử không cần Spring |
| C2 | Thêm `domain/guard/*` (GuardMode, GuardStopPoint, GuardTapPoint, GuardRideInterval, GuardFeatureNames, GuardModel, QualityGateInput, QualityGateResult, SimTap, SimAttempt, SimRide, SimCard) | Kiểu dữ liệu của các hàm thuần |
| C3 | `FraudAlertRide` dùng JPA với `@IdClass`; `AiFeatureSnapshot` dùng **JDBC** (`AiFeatureSnapshotJdbcRepository`) thay vì entity | Khóa chính ghép có cột identity, Hibernate không hỗ trợ |
| C4 | `HttpGuardScoringClient` dùng lại bean `aiTrainRestTemplate` và `AiRecommendationProperties.serviceUrl` (cùng một dịch vụ FastAPI, `ai` trong compose) | Không cần thêm bean hay URL |
| C5 | Thêm biến môi trường `GUARD_COST_FN`, `GUARD_COST_FP` (Q9: c_FN = 5, c_FP = 1) vào `application.properties`, `init-env.mjs`, `docker-compose.yml` | Q9 cần hai hệ số này gửi cho FastAPI |
| C6 | `GuardRowRequest` thêm `group` (CoverageType của chuyến gần nhất) và FastAPI tính `groupAlertRates`, `groupRatio` | Cổng QG4 (hệ số ρ) cần nhóm; nhóm chỉ có một thì QG4 được bỏ qua |
| C7 | Thêm `GET /ai-guard/retrain-suggestion` và `RetrainSuggestionResponse` | Tham số M = 30 của Q9 chỉ để gợi ý Retrain, cần một chỗ hiển thị |
| C8 | **[Đã làm rồi đổi (Q44 a): chỉ còn việc bỏ lời gọi `checkAfterTap`; không thêm lời gọi cảnh báo quẹt lặp]** `TapServiceImpl.java` (UNI-100, Bảo): bỏ lời gọi `checkAfterTap` và biến `priorAllow`; thêm gọi `checkDuplicateTapIn` trong `recordRefusal` khi `TAP_ALREADY_IN`, bọc `try/catch` để một lỗi cảnh báo không che lời từ chối | Q4 (b), Q30 (a), Q42 (a) |
| C9 | **[HẾT HIỆU LỰC (D16): `checkDuplicateTapIn` và cả hai file đã xóa]** `FraudTravelAlertService.checkAfterTap` được **thay** bằng `checkDuplicateTapIn(fareMediumId, transitAccountId, deviceId, attemptedAt)`, chạy `REQUIRES_NEW` | Lượt từ chối bị rollback, cảnh báo phải sống sót |
| C10 | `RideProperties.fraudMinTravelSeconds` và `unipass.ride.fraud-min-travel-seconds` **còn nguyên nhưng không dùng nữa** (ngưỡng mới là `UNIPASS_FRAUD_DUPLICATE_TAP_SECONDS`) | Không xóa file của Bảo khi chưa hỏi; ghi vào DELIVERY để dọn sau |
| C11 | **Chưa sửa `.env.example`** (quyền đọc tệp này bị từ chối). Các tên biến mới đã nằm trong `scripts/init-env.mjs` (`KEYS`) và `docker-compose.yml`; người vận hành thêm dòng vào `.env.example` | Quy tắc cấu hình yêu cầu cả ba nơi |

### Quyết định thiết kế mới (người dùng kiểm tra)

| # | Quyết định | Lý do |
|---|---|---|
| D9 | Hai ngưỡng khác nhau. **Ngưỡng đánh giá model** (τ*) là ngưỡng rẻ nhất theo chi phí 5 × FN + 1 × FP trên tập kiểm, dùng tính Precision, Recall, F1, F2 và cổng QG2. **Ngưỡng cảnh báo vận hành** τ = 1 − k ÷ N (Q27 b) chỉ dùng khi bật cảnh báo, và còn giới hạn k ca. Với model xác suất (Random Forest) ngưỡng cảnh báo là τ* đã lưu trong `tblAiModelRegistry.Threshold` | Nếu đo Recall tại τ = 1 − k ÷ N thì Recall tối đa chỉ là k ÷ số gian lận (20 ÷ 36 = 0,56 trên tập kiểm mô phỏng), không bao giờ đạt R_min = 0,80 (Q9). Q27 (b), Q28 (a) và Q9 mâu thuẫn nếu dùng một ngưỡng chung |
| D10 | Loại cảnh báo của model chọn theo lý do mạnh nhất: tốc độ là `IMPOSSIBLE_TRAVEL`; nhiều thiết bị, chuyến chồng hoặc QR hết hạn là `PASS_SHARING`; quẹt lặp bị từ chối là `DUPLICATE_TAP`; còn lại `VELOCITY`; không lý do là `PASS_SHARING` | Q29 (a) chỉ cho phép sáu loại có sẵn trong CHECK |
| D11 | **[HẾT HIỆU LỰC (D16): không còn cảnh báo do luật tạo]** Cảnh báo do luật `DUPLICATE_TAP` (không phải model) có `RiskScore = 1` và `Severity = MEDIUM` | Một lần luật bắn là sự thật, không phải điểm model. Con số 0,75 cũ không có nguồn (Q7). Giá trị 1 cũng là lựa chọn của kế hoạch, cần bạn xác nhận |
| D12 | Cảnh báo không lặp lại cho thẻ đã có cảnh báo `NEW` hoặc `UNDER_REVIEW` | Chấm lô lần hai không tạo cảnh báo trùng |
| D13 | Tham số của dữ liệu mô phỏng (tỷ lệ kịch bản, số lần QR hết hạn, khoảng thời gian) do bộ sinh quyết định; Q12 chỉ cố định số thẻ, seed và có ca khó | Ghi trong model card là giả định của mô phỏng |
| D14 | QG5 "không lỗi" đọc từ `tblSystemLog` (dòng `ERROR` của `GuardScoringService.scoreShadows` nhắc phiên bản) | Chưa có cột lưu lỗi shadow |
| D9b | **Đã làm, rồi thay bằng Q46 (a) ngày 01/12/2026: tập validation riêng 15%, τ* chọn trên validation.** Bản cũ (điểm ngoài-phần):  Chọn τ* bằng điểm ngoài-phần trên phần train, đo trên tập kiểm bằng ngưỡng đã cố định | scikit-learn 1.6: "You should never use the same data for training the classifier and tuning the decision threshold". Code hiện tại chọn và đo τ* trên cùng tập kiểm. Nguồn D9: hướng dẫn mục 12.5.1 |
| D15 | Dữ liệu mô phỏng đổi từ 3.000 + 90 (D8) lên **6.800 thẻ bình thường + 200 gian lận**, chia 70/15/15; `GUARD_SIM_NORMAL_CARDS` = 6800, `GUARD_SIM_FRAUD_CARDS` = 200 trong `init-env.mjs` | Q46 (a): mỗi tập validation và test có khoảng 30 ca gian lận |
| D16 | Đã xóa `FraudTravelAlertService` và `FraudTravelAlertServiceImpl`; `TapServiceImpl` không còn gọi cảnh báo quẹt lặp. D11 không còn áp dụng | Q44 (a), Q48. Quẹt lặp chỉ còn là đặc trưng F12 |
| D17 | **Chờ bạn xác nhận (Q49).** Phiên bản đầu tiên (chưa có model ACTIVE) được bỏ phần "số ngày shadow" của cổng QG5; lỗi shadow vẫn chặn. Các cổng QG2, QG3, QG4, QG6 vẫn áp dụng | Chấm điểm cần model ACTIVE, nên khi chưa có ACTIVE thì không thể chạy shadow: nếu bắt buộc 3 ngày shadow thì phiên bản đầu không bao giờ lên được ACTIVE (bế tắc phát hiện ngày 02/12/2026 khi chạy demo) |

## 13. Tách theo phương tiện và nhà vận hành (SPECS §4.13, Q53 đến Q72; lập 04/12/2026)

Bản nháp chờ `approve 2`. Mục này **thêm** vào kế hoạch ở trên, không thay các mục 1 đến 12 (đã làm). Những chỗ ghi **[chờ Qxx]** phụ thuộc câu hỏi chưa có Answer (Q68 đến Q72, SPECS §4.13): không code phần đó cho tới khi có Answer.

Framework: Spring Boot (đặc trưng, registry, luật, phân quyền) + FastAPI (chỉ chấm điểm, huấn luyện: **không đổi code**, chỉ nhận thêm ma trận của từng phương tiện) + Next.js (hiển thị). Số tiền không bị chạm, nên không có ca khóa 8.595, bus hold/release, 216.585 + 83.415 (xem TEST.md).

### 13.1 Ba lát (Q66: một Jira key tổng, ba sub-task)

| Lát | Nội dung | Phụ thuộc |
|---|---|---|
| L1 | Đặc trưng, model, mô phỏng và cột cảnh báo theo phương tiện; hai tab AI Ops | Q68, Q70, Q71 |
| L2 | Lọc xem cảnh báo theo tổ chức; `REGULATOR` xem và duyệt tất cả | Q72, Q74; **báo Kiên trước khi merge (Q65)** |
| L3 | Luật liên thông và luật cấp thẻ | Q69 |

### 13.2 Migration `V54__ai_guard_by_mode.sql` (`V53` đã có; chỉ **thêm**, Q65)

| Thay đổi | Chi tiết | Spec |
|---|---|---|
| `tblFraudAlert` thêm | `ModeId smallint` (NULL được), `OrganizationId integer` (NULL được, khóa ngoại `tblOrganization`, có chỉ mục) | Q53, Q63, Q65 |
| Backfill cảnh báo cũ | `ModeId` và `OrganizationId` từ dòng `PRIMARY` của `tblFraudAlertRide`, qua `tblRide` (`RouteId`, `OrganizationId` đã có trong `tblRide`) và `tblRoute.ModeId`. Không có chuyến bằng chứng thì giữ NULL | Q63 |
| `tblAiLabel` thêm `ModeId smallint` NULL được (Q68) | nhãn theo phương tiện | Q68 |
| Dòng registry `CARD_VELOCITY_RULE` (Q69) | chỉ thêm dữ liệu | Q69 |
| Gán quyền `AI:FRAUD_REVIEW` (và `FRAUD:VIEW` nếu thiếu) cho vai trò của `REGULATOR` (Q74: `REGULATOR_APPROVER`) | chỉ thêm dòng vào `tblRolePermission`; ghi vào `docs/database/01-iam-rbac.md` (mục 8) và báo Kiên | Q72 (a), Q74 |

Tài liệu bắt buộc theo quy tắc đổi lược đồ: `docs/database/10-ai.md` (Nhật ký thay đổi thiết kế), phần Guard của `docs/overview/…/uni-97-ai-guard.md`, `SPECS.md` §6, `DELIVERY.md`; báo Kiên (RBAC).

### 13.3 Biến môi trường mới (cùng thay đổi: `.env.example`, `scripts/init-env.mjs` `KEYS`, `docker-compose.yml`)

| Biến | Ý nghĩa | Nguồn giá trị |
|---|---|---|
| `GUARD_ALERTS_PER_RUN_BUS`, `GUARD_ALERTS_PER_RUN_METRO` (Q71) | k mỗi đội, thay `GUARD_ALERTS_PER_RUN` | Q57 (ví dụ 20, giá trị demo) |
| `GUARD_CARD_RULE_FAIL_SHORT`, `GUARD_CARD_RULE_SHORT_MINUTES`, `GUARD_CARD_RULE_FAIL_LONG`, `GUARD_CARD_RULE_LONG_MINUTES` | 5 lần trong 15 phút, 10 lần trong 60 phút | Q60 (giá trị demo do người vận hành chọn) |
| `GUARD_SIM_NORMAL_CARDS`, `GUARD_SIM_FRAUD_CARDS` | đổi nghĩa thành **mỗi phương tiện** (ví dụ 9.800 và 200) | Q57 (ví dụ, giả định minh họa) |

Trần tốc độ dùng lại `busCeilingKmh` 70 và `metroCeilingKmh` 80 (Q5, Q32). `.env.example` bị chặn quyền đọc ở lần trước (C11): vẫn để người vận hành thêm dòng.

### 13.4 Hàm backend

| Hàm | Vào → ra | Spec |
|---|---|---|
| `FraudFeatureBuilder.build(asOf, mode, onlyCards)` (**sửa chữ ký**) | thời điểm, phương tiện → đặc trưng của từng thẻ **chỉ từ lượt quẹt, chuyến, lượt từ chối của phương tiện đó**; lượt từ chối quy về phương tiện bằng `tblTapAttempt.RouteId` rồi `tblRoute.ModeId`; `RouteId IS NULL` bị loại | Q56, Q58, Q62, Q67 |
| `GuardFeatureCalculator` (thuần) | **không đổi công thức** F2 đến F5; chỉ nhận danh sách đã lọc theo phương tiện | Q56 |
| `GuardScoringService.run()` (**sửa**) | chạy lần lượt model `BUS` và `METRO`, mỗi model có k và τ riêng (τ = 1 − k ÷ N với N là số thẻ của phương tiện đó); trả kết quả **theo từng phương tiện** | Q57, Q58 |
| `FraudAlertOrganizationResolver` (đã bỏ, xem §12a C7; logic nằm trong `FraudAlertWriter`) | danh sách chuyến bằng chứng → `OrganizationId` của chuyến `PRIMARY` mới nhất (`tblRide.OrganizationId`); tuyến có `CO_OPERATOR` thì nhà `PRIMARY` (`NetworkQuery.operatorOrganizationId`) | Q53, Q59 |
| `AiGuardModelService.train / retrain / promote / rollback / list` (**sửa**) | thêm tham số `mode`; `ModelCode` theo phương tiện (Q70); QG1 đến QG6 **độc lập** cho từng mã; khi cả hai model mới `ACTIVE` thì `FRAUD_GUARD` cũ thành `RETIRED` | Q63, Q64, Q70 |
| `GuardSimulationService.generate` (**sửa**) | sinh dữ liệu **riêng cho từng phương tiện** (thẻ, lượt quẹt, lượt từ chối **có `RouteId` hợp lệ**, chuyến, nhãn), tỷ lệ gian lận thấp | Q57, Q62, (Q68) |
| `CrossModeTravelCalculator` (mới, thuần) | hai lượt quẹt liên tiếp (phương tiện, điểm dừng, giờ) → có bất khả thi không; chỉ khi `ModeId` khác nhau; thiếu `RouteId` hoặc `StopId` thì bỏ qua; trần = `SpeedCeilingCalculator.ceilingKmh` (cặp khác loại lấy trần lớn hơn, tức 80) | Q55, Q61, Q32 |
| `CrossModeTravelService.run(asOf)` (mới) | quét lượt `ALLOW` 24 giờ, ghi cảnh báo `IMPOSSIBLE_TRAVEL` với `OrganizationId` của **lần quẹt thứ hai** (Q69) | Q55 |
| `CardVelocityCalculator` (mới, thuần) | các lượt bị từ chối **có `RouteId IS NULL`** của một thẻ → vượt ngưỡng (≥ 5 trong 15 phút hoặc ≥ 10 trong 60 phút) hay không | Q60, Q67 |
| `CardVelocityService.run(asOf)` (mới) | ghi cảnh báo loại `VELOCITY`, đơn vị nhận `REGULATOR` (Q69) | Q60 |
| `AlertScopeCalculator.canSee(orgType, staffOrgId, alertOrgId)` (mới, thuần, `service/calculator`) | loại và mã tổ chức của người xem, `OrganizationId` của cảnh báo (có thể NULL) → thấy hay không: `REGULATOR` luôn thấy; cùng tổ chức thì thấy; khác tổ chức hoặc cảnh báo NULL thì không. `canReview` dùng **cùng quy tắc** (`REGULATOR` duyệt được mọi cảnh báo) | Q53, Q54, Q63, Q72 (a) |
| `FraudAlertQueryService.list / detail` (**sửa**) | lọc theo `CurrentUserService.currentOrganizationId()`: tổ chức loại `REGULATOR` thấy tất cả; loại khác chỉ thấy `OrganizationId` của mình; cảnh báo `OrganizationId IS NULL` chỉ `REGULATOR` thấy | Q53, Q54, Q63, Q72 (a) |
| `FraudAlertReviewService.review / dismissBatch` (**sửa**) | chỉ cảnh báo trong phạm vi tổ chức của người gọi (`REGULATOR`: mọi cảnh báo); ngoài phạm vi thì `403`. Hai bên cùng duyệt: người duyệt trước thắng (trạng thái cuối không đổi, Q41 a) | Q53, Q72 (a), Q74 |

Lỗi mới: `AI_GUARD_MODE_INVALID` 400 (phương tiện không phải `BUS` hay `METRO`), `FRAUD_ALERT_OUT_OF_SCOPE` 403. Dùng lại `NetworkQuery.operatorOrganizationId` và `SpeedCeilingCalculator` (đã có, chưa có nơi gọi).

### 13.5 File (production) cho mục 13

**Migration:** `db/migration/V54__ai_guard_by_mode.sql`. **Config:** `AiGuardProperties` (**sửa**), `application.properties`, `scripts/init-env.mjs`, `docker-compose.yml`, `.env.example` (người vận hành thêm).
**Domain:** `domain/guard/GuardMode` (**sửa** nếu cần), `GuardModel` (**sửa**: mã theo phương tiện (Q70)).
**Entity:** `FraudAlert` (thêm `modeId`, `organizationId`), `AiLabel` ((Q68)).
**Repository:** `FraudAlertRepository` (truy vấn có điều kiện tổ chức), `AiModelRegistryRepository` (**sửa**), `AiLabelRepository` (**sửa**).
**Calculator (thuần):** `CrossModeTravelCalculator`, `CardVelocityCalculator`.
**Service:** `FraudFeatureBuilderImpl`, `GuardScoringServiceImpl`, `AiGuardModelServiceImpl`, `GuardSimulationServiceImpl`, `GuardSimulationGenerator`, `FraudAlertQueryServiceImpl`, `FraudAlertReviewServiceImpl` (**sửa**); `FraudAlertWriter`, `FraudAlertScope`, `CrossModeTravelServiceImpl`, `CardVelocityServiceImpl` (mới).
**DTO, mapper:** `FraudAlertResponse`, `FraudAlertDetailResponse` (**sửa**: thêm `modeId`, `organizationId`); `FraudAlertMapper` (**sửa**, MapStruct, không viết tay); `AiGuardModelResponse` (**sửa**: thêm phương tiện).
**Controller:** `AiGuardController` (**sửa**: `mode` ở các endpoint theo model; thêm kết quả theo phương tiện); `FraudAlertController` (không đổi đường dẫn).
**Mã lỗi:** `ErrorCode`, `ResponseMessage`.

### 13.6 API docs (`unipass-api-docs`)

| Endpoint | Thay đổi | Quyền |
|---|---|---|
| GET `/fraud-alerts`, `/fraud-alerts/{id}` | kết quả có `modeId`, `organizationId`; **lọc ngầm theo tổ chức** của người gọi (không thêm tham số) | `FRAUD:VIEW` hoặc `AI:FRAUD_REVIEW` |
| PUT `/fraud-alerts/{id}/review`, POST `/fraud-alerts/dismiss` | 403 `FRAUD_ALERT_OUT_OF_SCOPE` khi ngoài phạm vi | `AI:FRAUD_REVIEW` |
| GET `/ai-guard/models` | tham số `mode` bắt buộc | `AI:READ` |
| POST `/ai-guard/models/train`, `/ai-guard/models/{id}/retrain`, `/promote`, `/rollback` | `mode` trong thân (train) hoặc suy ra từ model | `AI:MODEL_TRAIN` / `AI:MODEL_PROMOTE` |
| POST `/ai-guard/simulation` | sinh theo từng phương tiện | `AI:MODEL_TRAIN` |
| POST `/ai-guard/scoring-runs` | chạy cả hai model và hai luật; trả danh sách kết quả theo phương tiện và theo luật | `AI:MODEL_TRAIN` |

Xuất `docs/api/` bằng `bash scripts/unipass.sh docs`. Hai điểm trên (`scoring-runs` chạy tất cả, `mode` là tham số) là quyết định của kế hoạch, xem D18.

### 13.7 Frontend

| File | Việc |
|---|---|
| `features/aiModels/guard/*` (**sửa**) | hai tab "Bus" và "Metro" cho phiên bản, huấn luyện, dữ liệu mô phỏng; k mỗi đội chỉ hiển thị (Q71); QG6 áp dụng theo từng tab |
| `features/fraud/components/FraudAlertList.tsx`, `FraudAlertDrawer.tsx` (**sửa**) | hiển thị phương tiện và nhà vận hành; không tự lọc ở trình duyệt (lọc ở API) |
| `services/aiGuardService.ts`, `types/aiGuard.ts`, `types/fraud.ts` (**sửa**) | `mode`, `organizationId`; không `any` |
| `lib/i18n/dictionaries/vi.json`, `en.json` | khóa mới |

Giao diện **không** tính điểm, τ hay lọc quyền. Bước 3a: chỉ `npx tsc --noEmit`, rồi chờ `approve ui`.

### 13.8 Tệp test (bước 4 mới thêm, chưa tạo)

Java: `GuardByModeCalculatorTest` (thuần: U20 đến U24), `GuardByModeScenarioTest` (T29 đến T38, T41 đến T44, cần Postgres), `FraudAlertScopeScenarioTest` (T39, T40). Python: **không đổi code production**; thêm một ca (U15b) vào `api/tests/domain/test_guard_split.py` cho cỡ 10.000 thẻ. Frontend: `tests/features/aiModels/guardModeTabs.test.ts`.

Lệnh: `bash scripts/unipass.sh test GuardByModeCalculatorTest,GuardByModeScenarioTest,FraudAlertScopeScenarioTest,GuardCalculatorTest,AiGuardModelScenarioTest,GuardScoringScenarioTest,IamSeedScenarioTest,SchemaMigrationTest`; frontend `cd frontend && npx tsc --noEmit`, `npm run lint`, `npx vitest run tests/features/aiModels/guardModeTabs.test.ts`; docs `bash scripts/unipass.sh docs`; bộ quy tắc `node scripts/sync-claude-rules.mjs --check`.

### 13.9 Tài liệu overview (chưa tạo thêm, bước 4)

Cập nhật ba trang overview đã nêu ở mục 10 (Q24) và `docs/report/03-tuan-anh.md`; ghi nhật ký thiết kế vào `docs/database/10-ai.md`; cập nhật `docs/specs/bao/srs-10b-canh-bao-gian-lan.md` nếu phạm vi đổi.

### 13.10 File của người khác bị chạm thêm (báo trước)

| File | Chủ | Thay đổi | Lý do |
|---|---|---|---|
| `FraudAlertQueryServiceImpl`, `FraudAlertReviewServiceImpl`, `FraudAlertController` | UNI-100 (Bảo), phần RBAC của Kiên | lọc theo tổ chức | Q53, Q54, Q65 (**báo Kiên trước khi merge lát 2**) |
| `StaffSeeder.java` | Kiên | **không sửa**: `FMC-007` và `FMC-008` giữ ở `FMC` | Q64, Q72 (b) |
| `AiModelScreen.tsx` | Kiên (UNI-91) | tab Bus và Metro | Q64 |

### 13.11 Quyết định thiết kế cần người dùng kiểm tra

| # | Quyết định | Lý do |
|---|---|---|
| D18 | `POST /ai-guard/scoring-runs` chạy **tất cả** (model Bus, model Metro, luật liên thông, luật cấp thẻ) trong một lần bấm "Chấm điểm ngay"; `mode` là tham số của các endpoint theo model | Spec Q16 chỉ nói "chấm theo lô, có nút"; không nêu chạy riêng từng phần |
| D19 | Luật không tạo cảnh báo thứ hai cho thẻ đã có cảnh báo `NEW` hoặc `UNDER_REVIEW` cùng loại (như D12) | Q12 không nói; tránh trùng khi chạy lại |
| D20 | Cửa sổ của hai luật là 24 giờ (như đặc trưng, Q34); luật cấp thẻ dùng hai cửa sổ 15 và 60 phút bên trong đó (Q60) | Q60 nêu số lần và phút, không nêu mốc bắt đầu cửa sổ |
| D21 | `OrganizationId` của cảnh báo model lấy từ `tblRide.OrganizationId` của chuyến `PRIMARY`; chỉ dùng `NetworkQuery.operatorOrganizationId` khi chuyến không có giá trị này | `tblRide` đã có cột `OrganizationId` (`V10`); Q53 nói suy từ `tblRouteOperator` `PRIMARY`, hai nguồn cần cho cùng kết quả: kiểm bằng test T33 |
| D22 | "Model cũ `FRAUD_GUARD` thành `RETIRED` khi cả hai model mới `ACTIVE`" thực hiện trong `promote` của model thứ hai | Q63 không nêu nơi thực hiện |
| D23 | Lượt bị từ chối **không có** `RouteId` không được tính vào F6, F7, F12 của bất kỳ model nào (Q56, Q67); nếu phần lớn là NULL thì các đặc trưng này gần như 0 (Q62 đã chấp nhận) | Ghi lại để báo cáo nêu rõ giới hạn |
| D24 | `GET /fraud-alerts/{id}` của cảnh báo ngoài phạm vi tổ chức trả `403 FRAUD_ALERT_OUT_OF_SCOPE` (như `review`) | Spec chưa nói mã trả về của `detail`; chờ bạn xác nhận hoặc đổi |
| D25 | Dòng registry `CARD_VELOCITY_RULE` được seed trong `V54` với `ModelPurpose = FRAUD` và loại `RULE` | Q69 nói "dòng registry mới" nhưng không nêu các cột; theo mẫu dòng `IMPOSSIBLE_TRAVEL_RULE` (ModelId 2), kiểm lại cột `ModelPurpose` ở bước 3 |

### 12a. Thay đổi lát tách phương tiện (04/12/2026, bước 3)

| # | Thay đổi | Lý do |
|---|---|---|
| C7 | Bỏ `FraudAlertOrganizationResolver`; tổ chức của cảnh báo model lấy trong `FraudAlertWriter` (chuyến `PRIMARY` cùng phương tiện mới nhất, D21) | Một nơi ghi cảnh báo cho cả model và hai luật |
| C8 | Thêm `FraudAlertWriter`, `FraudAlertScope` (`service/impl`), `CrossModeHit`, `CardVelocityHit` (`domain/guard`) | Dùng chung cho `CrossModeTravelServiceImpl` và `CardVelocityServiceImpl` |
| C9 | Mô phỏng không tạo lượt bị từ chối thiếu `RouteId` | Luật thẻ (Q56, Q67) kiểm bằng test riêng, D23 |
| C10 | Hai quyết định chờ xác nhận: D24 (403 cho chi tiết ngoài phạm vi), D25 (cột registry của `CARD_VELOCITY_RULE`) | Spec im lặng |

## 14. Lát cắt 07/12/2026: khóa ngoại `tblRoute.ModeId` (SPECS §4.14, Q92 đến Q96)

Chỉ thêm ràng buộc; không bỏ, đổi tên hay chuyển cột. Không đổi entity (`Route.modeId` đã là `Short`, Hibernate chỉ `validate`). Không có endpoint, không có màn hình: không có việc API docs, không có `approve ui`.

### 14.1 File production (bước 3)

| File | Việc | Spec |
|---|---|---|
| `server/src/main/resources/db/migration/V55__route_mode_fk.sql` (mới) | `alter table tblRoute add constraint FK_tblRoute_Mode foreign key (ModeId) references tblTransportMode (ModeId) on delete restrict;` và `create index IX_tblRoute_Mode on tblRoute (ModeId);`. Comment đầu file ghi nguồn: `02-organization-network.md` §5 dòng 246, V18 `FK_tblFareRule_Mode` | Q93, Q94, Q95 |

Không sửa `V03__network.sql`, không sửa seeder, không sửa entity. G-FK1 đã truy xong ở bước 2: mọi chỗ chèn `tblRoute` trong test và seeder dùng ModeId 1 (BUS) hoặc 2 (METRO).

### 14.2 File test (bước 4)

| File | Việc |
|---|---|
| `server/src/test/java/vn/unipass/SchemaMigrationTest.java` | Đổi mong đợi phiên bản Flyway hiện tại từ `"54"` sang `"55"`; thêm ca T-FK1 đến T-FK5 (xem `TEST.md`) |

### 14.3 Tài liệu (bước 4, sau khi test qua)

| File | Việc |
|---|---|
| `docs/database/02-organization-network.md` §7 | Thêm một dòng "Nhật ký thay đổi thiết kế": ngày, UNI-97 Q92 đến Q96, "thêm FK, không đổi cột", lý do (thiết kế §5 dòng 246 đã có, V03 bỏ sót) |
| Trang overview mạng lưới trong `docs/overview/`, `.vibe/UNI-97/SPECS.md`, `DELIVERY.md` | Ghi theo quy tắc "Schema change rule" |

### 14.4 Rủi ro

| Rủi ro | Cách xử lý |
|---|---|
| `ADD CONSTRAINT` thất bại vì có dòng lệch | Q96: truy vấn trả 0 dòng trên DB local; test scenario tạo DB riêng và đều dùng 1 hoặc 2 |
| Test đếm phiên bản Flyway | Sửa "54" thành "55" (14.2) |

### 14.5 Quyết định chờ xác nhận

| # | Điều spec chưa có | Đề xuất |
|---|---|---|
| D26 | `docs/specs/db/` (ERD, class diagram) có cần cập nhật không | Bước 4 kiểm ERD đã vẽ quan hệ `tblTransportMode` đến `tblRoute` chưa; nếu chưa chỉ báo lại, không tự vẽ |

## 15. Lát 07/12/2026: thẻ ảo không kiểm số dư, vé dài hạn, người cao tuổi (SPECS §4.15, Q97 đến Q106)

Không đổi lược đồ (không migration, không bỏ cột). Không đổi công thức cước. Đã đọc code bước 2; hai phát hiện thay đổi kế hoạch.

### 15.0 Phát hiện khi đọc code

| # | Phát hiện | Hệ quả |
|---|---|---|
| F1 | `activateCard` (`FareMediumServiceImpl:72`) đã gọi `requireActiveAccount`, và vé nằm trên đúng `transitAccountId` đó. Theo hướng A (Q97) điều kiện "quyền miễn phí, vé hoặc ví đang hoạt động" thu về "tài khoản đang `ACTIVE`" | Bỏ hẳn `canOpenQr`, `ticketStillUsable` và `METRO_FLAG_FALL_VND`. **Q103 và C12 không còn áp dụng** (không còn kiểm vé). `QR_PASS_NOT_FUNDED` thành mã lỗi không dùng |
| F2 | `EntitlementDerivationServiceImpl.grantIfMissing` bỏ qua khi đã có hồ sơ `PENDING` cùng loại (thêm ở `95515c7`). Dấu chờ `FREE_ELDERLY` do `openSeniorFaceReview` tạo vì thế **không** được tự chuyển `APPROVED` khi duyệt căn cước; hồ sơ nằm `PENDING` chờ nhân viên duyệt tay lần hai | Trái Q102 (duyệt một lần, hưởng tự động). Phải sửa |
| F3 | `IdentityReviewServiceImpl.reject` không động tới `FREE_ELDERLY` `PENDING` | Trái Q105. Phải thêm |
| F4 | `IdentityReviewServiceImpl.approve` nhận `(passengerIdentityId, reviewerId)`, không có tham số ngày sinh; chỉ ghi `Passenger.DateOfBirth` khi đang rỗng. `openSeniorFaceReview` tính tuổi từ `PassengerIdentity.IdDateOfBirth` trước, còn derivation tính từ `Passenger.DateOfBirth` | Q104 (cho nhân viên sửa ngày sinh khi duyệt) chưa có; hai nguồn ngày sinh có thể lệch. Xem D28, D29 |
| F5 | Ảnh `PENDING` **không** tới màn soát vé: `TapServiceImpl.withGatePortrait` chỉ đọc hồ sơ ưu tiên đang hiệu lực (`APPROVED`) và `downloadGatePortrait` từ chối hồ sơ khác `APPROVED` | Q101 phía soát vé đã an toàn, không sửa. Chỉ sửa `hasFaceOnFile` (mua vé) |
| F6 | `IDENTITY_REQUIRED_FOR_CARD` không còn ném ở đâu trong `server/src/main`, không có trong test, frontend, mobile, docs | Xem D31 |

### 15.1 File production (bước 3)

| File | Việc | Spec |
|---|---|---|
| `server/src/main/java/vn/unipass/service/impl/PassengerFareMediumServiceImpl.java` | Bỏ `canOpenQr`, `ticketStillUsable`, `METRO_FLAG_FALL_VND` và các repository chỉ còn dùng cho chúng (kiểm lại từng trường trước khi bỏ). `activateAppQr` gọi thẳng `fareMediumService.activateCard` sau `requireOwner` | Q97 |
| `server/src/main/java/vn/unipass/exception/ErrorCode.java` | Bỏ `QR_PASS_NOT_FUNDED` (không dùng nữa) | Q97, F1 |
| `server/src/main/java/vn/unipass/service/impl/TicketOrderServiceImpl.java` | `hasFaceOnFile`: chỉ tính ảnh của căn cước `APPROVED` hoặc `FACE_PHOTO` trên hồ sơ ưu tiên `APPROVED` (bỏ `PENDING`) | Q101, Q99 |
| `server/src/main/java/vn/unipass/controller/TicketProductController.java` | Chỉ gọi một hàm service, không giữ `PassengerRepository`, `CurrentUserService` chuyển vào service | C11 |
| `server/src/main/java/vn/unipass/service/TicketPriceService.java` và `service/impl/TicketPriceServiceImpl.java` | Thêm hàm `listShelfForCurrentUser` (tìm `passengerId` từ người dùng hiện tại); `listShelf` gom giá của mọi sản phẩm bằng một truy vấn thay vì gọi trong vòng lặp | C11, C13 |
| `server/src/main/java/vn/unipass/repository/TicketPriceRepository.java` | Thêm truy vấn lấy giá đang hiệu lực cho danh sách sản phẩm và hạng khách | C13 |
| `server/src/main/java/vn/unipass/service/impl/EntitlementDerivationServiceImpl.java` | Khi có `FREE_ELDERLY` `PENDING` và căn cước đã xác thực: nếu đủ 60 tuổi theo ngày tháng năm sinh thì chuyển `APPROVED`; nếu chưa đủ thì chuyển `REJECTED` kèm lý do (D30). `FREE_CHILD_UNDER6` giữ nguyên cách cũ (bỏ qua khi đang `PENDING`) | Q102, Q106 |
| `server/src/main/java/vn/unipass/service/impl/IdentityReviewServiceImpl.java` | `reject`: chuyển mọi `FREE_ELDERLY` `PENDING` của người đó sang `REJECTED` | Q105 |

Chưa liệt kê vào danh sách file cho tới khi bạn xác nhận (D27 đến D29): thêm trường ngày sinh vào `approve` (DTO request, controller, màn duyệt căn cước), và cách chọn nguồn ngày sinh.

### 15.2 File test (bước 4)

| File | Việc |
|---|---|
| `server/src/test/java/vn/unipass/wallet/TicketThenActivateAppQrScenarioTest.java` | Thêm ca: tài khoản không vé, số dư 0, không quyền miễn phí mở được QR (Q97) |
| `server/src/test/java/vn/unipass/wallet/TicketOrderScenarioTest.java` (hoặc `TicketOrderFreeEntitlementScenarioTest`) | Ca: vé tháng bị `PERIOD_PASS_IDENTITY_REQUIRED` khi thiếu căn cước đã xác thực; khi chỉ có ảnh trên hồ sơ `PENDING`; qua khi có căn cước `APPROVED` và ảnh (Q99 đến Q101) |
| `server/src/test/java/vn/unipass/passenger/IdentityVerificationUnitTest.java` | Ca: duyệt căn cước 60 tuổi + dấu chờ `FREE_ELDERLY` thành `APPROVED`; chưa đủ 60 thành `REJECTED`; từ chối căn cước đóng dấu chờ (Q102, Q105, Q106) |
| Lớp test của `TicketProductController` | Ca: bảng giá trả đúng và controller không cần repository (C11); kiểm số truy vấn giá không tăng theo số sản phẩm (C13). Tên lớp quyết ở bước 3 |

Các test hiện có dùng `createOrder` cho vé dài hạn (`TicketOrderScenarioTest`, `TicketLifecycleScenarioTest`, `TicketCancelScenarioTest`, `PassAllocationScenarioTest`, …) có thể đã hỏng từ `95515c7` vì quy tắc Q99. Chưa chạy; bước 4 chạy cả nhóm và báo lại.

### 15.3 Tài liệu (bước 4, sau khi test qua)

| File | Việc |
|---|---|
| `docs/database/03-passenger-identity-entitlement.md` §7, `docs/database/06-ticket-sales.md` §7 | Dòng "Nhật ký thay đổi thiết kế": không đổi lược đồ; cấp `FREE_ELDERLY` một lần sau duyệt căn cước; vé dài hạn cần căn cước và ảnh (nguồn TRAMOC, số văn bản chưa có) |
| `docs/api/` | Chạy `bash scripts/unipass.sh docs` vì có endpoint `GET /ticket-products/shelf` (thêm ở `95515c7`, chưa xuất) |
| `.vibe/UNI-97/SPECS.md` §6, `DELIVERY.md` | Ghi theo bước 4 và 5 |

### 15.4 Rủi ro

| Rủi ro | Cách xử lý |
|---|---|
| Quy tắc Q99 làm hỏng nhiều test mua vé dài hạn | Chạy nhóm test mua vé ở bước 4; sửa phần chuẩn bị dữ liệu của test (thêm căn cước `APPROVED` và ảnh), không sửa giá trị mong đợi |
| Chuyển dấu chờ thành `APPROVED` mà ngày sinh OCR sai | Q104: nhân viên sửa ngày sinh trước khi Duyệt (D27); nếu không làm, rủi ro còn |
| Bỏ `QR_PASS_NOT_FUNDED` làm vỡ chỗ dùng ở frontend hoặc mobile | Bước 3 tìm từng chỗ dùng chuỗi mã lỗi và bản dịch trước khi bỏ |
| `docs/api` đổi nhiều hơn dự kiến vì chưa xuất từ `95515c7` | Xem diff `docs/api/` ở bước 4 |

### 15.5 Quyết định chờ xác nhận

| # | Điều spec chưa có | Đề xuất |
|---|---|---|
| D27 | Q104: thêm trường ngày sinh sửa được vào API duyệt căn cước và màn duyệt của nhân viên | Làm phần backend (`approve` nhận `dateOfBirth` tùy chọn, ghi cả `PassengerIdentity.IdDateOfBirth` và `Passenger.DateOfBirth`). Phần màn hình nhân viên là file `frontend/**` mới: cần bạn đồng ý và `approve ui` |
| D28 | Hai nguồn ngày sinh (`PassengerIdentity.IdDateOfBirth` và `Passenger.DateOfBirth`) có thể lệch; `openSeniorFaceReview` và derivation đang dùng hai nguồn khác nhau | Sau khi duyệt căn cước, dùng ngày sinh đã duyệt (của bản căn cước `APPROVED`) cho cả hai, ghi vào `Passenger.DateOfBirth` khi nhân viên đã chốt |
| D29 | Khi `Passenger.DateOfBirth` đã có từ trước (khai trong hồ sơ), duyệt căn cước có ghi đè không (hiện chỉ ghi khi rỗng) | Ghi đè bằng ngày sinh trên căn cước vừa duyệt, vì đó là nguồn đã được nhân viên kiểm |
| D30 | Q106 (b): dấu chờ `FREE_ELDERLY` của người chưa đủ 60 tuổi khi duyệt căn cước | Chuyển `REJECTED`, `RejectReason` "Chưa đủ 60 tuổi theo ngày sinh đã duyệt" |
| D31 | `IDENTITY_REQUIRED_FOR_CARD` không còn dùng | Giữ nguyên (không bỏ) để không đổi phạm vi; bỏ khi bạn muốn |
| D32 | `EntitlementFacePhotoReuse.copyOnto` chép ảnh từ hồ sơ `PENDING` sang hồ sơ mới; hồ sơ mới được duyệt thì ảnh chưa được ai kiểm trở thành ảnh soát vé | Chỉ chép từ hồ sơ `APPROVED` hoặc ảnh của căn cước `APPROVED` (khớp Q101) | **Rút lại (07/12/2026)**: không đổi `EntitlementFacePhotoReuse` trong lát này; rủi ro thật là D33 |
| D33 | Màn duyệt căn cước của nhân viên không cho xem ảnh mặt (`FACE_PHOTO`, nằm trên hồ sơ ưu tiên), chỉ có ảnh CCCD mặt trước và sau (`hasPhotoFront`, `hasPhotoBack`). Luồng Q102 duyệt một lần nên ảnh mặt thành ảnh soát vé mà chưa ai đối chiếu | **Người vận hành chọn (b)** (07/12/2026): cho nhân viên thấy ảnh mặt khi duyệt căn cước để đối chiếu với ảnh CCCD. Cần backend (trả ảnh mặt) và màn nhân viên. **Chặn**: xem F7 |
| F7 | `frontend/.../identityService.ts` gọi `POST /identities/{id}/approve`, `OpenApiConfig` còn liệt kê `/identities/**`, nhưng không controller nào trong `server/src/main/java` có đường dẫn này; `IdentityReviewController` bị xóa ở commit `e4c52cd` (UNI-90) và `IdentityReviewService` chỉ còn được gọi từ một test | D27 và D33 cần sửa endpoint duyệt căn cước mà ở nhánh này không tồn tại. Chờ người vận hành xác nhận endpoint nằm ở đâu |

### 15.6 Xác nhận 07/12/2026 và thứ tự làm

Người vận hành đồng ý đề xuất cho D27 đến D31 và chọn (b) cho D33. Còn trống: F7 (endpoint duyệt căn cước ở đâu).

| Nhóm | Việc | Làm ngay ở bước 3 |
|---|---|---|
| Không phụ thuộc F7 | `PassengerFareMediumServiceImpl`, `ErrorCode` (bỏ `QR_PASS_NOT_FUNDED`), `TicketOrderServiceImpl.hasFaceOnFile`, `TicketProductController`, `TicketPriceService(Impl)`, `TicketPriceRepository`, `EntitlementDerivationServiceImpl` (PENDING thành `APPROVED` hoặc `REJECTED`, D30), `IdentityReviewServiceImpl.reject` (Q105) | Có |
| Tầng service của D27, D28, D29, D33 | `IdentityReviewService(Impl).approve` nhận ngày sinh chốt (tùy chọn) và ghi đè `Passenger.DateOfBirth` bằng ngày sinh của căn cước vừa duyệt; phản hồi duyệt trả danh sách ảnh mặt để nhân viên đối chiếu | Có (không cần controller) |
| Phụ thuộc F7 | Controller và đường dẫn HTTP của duyệt căn cước (nhận `dateOfBirth`, tải ảnh mặt), màn nhân viên `IdentityReviewPanel.tsx`, `identityService.ts`, `types/identity.ts` | Chưa; chờ F7 và `approve ui` |

### 15.7 Đính chính 07/12/2026 (ghi sau khi viết code bước 3)

Khi viết test, tôi đọc thêm `NotificationProfileScenarioTest` T24 ("the ID is read and approved by the server, so no staff are asked to review an identity", UNI-81 Q27), `PassengerIdentityApplicationServiceImpl.submit` và `EntitlementReviewServiceImpl.approve`. Kết luận: **F2, F3, F4, F7 và D27 đến D33 dựa trên một giả định sai** (có bước nhân viên duyệt căn cước).

| Thực tế trong code | Hệ quả |
|---|---|
| Căn cước được máy chủ duyệt bằng eKYC OCR; nhân viên không duyệt căn cước. `IdentityReviewController` bị xóa có chủ ý (UNI-90) và `IdentityReviewServiceImpl` chỉ còn test gọi | Không có "duyệt căn cước của nhân viên". Q104, Q105 và phần D27, D28, D29, D33 không có chỗ để làm |
| Người từ 60 tuổi theo OCR: căn cước giữ `PENDING`, và `openSeniorFaceReview` tạo hồ sơ `FREE_ELDERLY` `PENDING`. **Chính hồ sơ này là việc nhân viên duyệt** qua `EntitlementReviewController.approve` ("compare the portrait and the card"). `approve` yêu cầu có `FACE_PHOTO` | Dấu chờ **không phải** dấu chờ tự động như Q102 mô tả: nó là bước đối chiếu ảnh mặt của nhân viên. `grantIfMissing` bỏ qua khi có `PENDING` là có chủ ý, để giữ bước đó |
| Nhân viên xem ảnh mặt và ảnh CCCD khi duyệt hồ sơ ưu tiên (`evidenceUrl`, `downloadIdPhoto`) | D33 (b), "nhân viên thấy ảnh mặt khi duyệt", đã có ở màn duyệt hồ sơ ưu tiên (chưa kiểm giao diện) |

Đã **hoàn tác** các thay đổi dựa trên giả định sai: `EntitlementDerivationServiceImpl`, `IdentityReviewService`, `IdentityReviewServiceImpl` (khôi phục về `95515c7`). Giữ lại: bỏ cổng số dư QR (Q97), `hasFaceOnFile` chỉ hồ sơ `APPROVED` (Q101), gom truy vấn bảng giá và bỏ repository khỏi controller (C11, C13). Q102, Q104, Q105, Q106, D27 đến D33 chờ người vận hành quyết lại.

### 15.8 Đề xuất cho Q104: nhân viên sửa ngày sinh khi duyệt hồ sơ `FREE_ELDERLY` (chờ xác nhận)

Người vận hành (07/12/2026): Q102 giữ logic hiện tại, có ảnh mặt; Q104 bắt buộc có (hội đồng hỏi nhiều). Màn duy nhất có sẵn là duyệt hồ sơ ưu tiên (`EntitlementReviewController.approve`).

| Mục | Đề xuất |
|---|---|
| API | `POST /entitlements/{id}/approve` nhận thêm body tùy chọn `confirmedDateOfBirth` (ngày). Không gửi: dùng ngày sinh đang lưu |
| Quy tắc | Chỉ áp cho loại `FREE_ELDERLY`. Sau khi sửa (nếu có), tính tuổi theo ngày tháng năm sinh tại ngày duyệt: từ 60 trở lên mới cho duyệt; dưới 60 thì từ chối duyệt bằng 422 `ENTITLEMENT_SENIOR_ONLY` và nhân viên phải bấm Từ chối kèm lý do |
| Lưu | Ghi ngày sinh đã sửa vào bản căn cước mới nhất (`PassengerIdentity.IdDateOfBirth`) và `Passenger.DateOfBirth`, trong cùng giao dịch với việc duyệt |
| Truy vết | `tblSystemLog` ghi người sửa, ngày sinh cũ, ngày sinh mới (để trả lời hội đồng) |
| Màn hình | `EntitlementReviewPanel.tsx`: với hồ sơ `FREE_ELDERLY` có ô ngày sinh điền sẵn từ OCR, nhân viên sửa được; ảnh CCCD và ảnh mặt đã có ở panel. Đây là file `frontend/**`: cần `approve ui` |
| Xác nhận 07/12/2026 | Người vận hành đồng ý thiết kế Q104 và D34 (có duyệt luôn căn cước); Q106 bỏ (`openSeniorFaceReview` đã từ chối dưới 60, thiết kế Q104 từ chối duyệt dưới 60 sau khi sửa). **D35 chờ xác nhận:** từ chối hồ sơ `FREE_ELDERLY` của người có căn cước `PENDING` thì đưa căn cước sang `REJECTED` cùng lý do, vì `submit` chặn nộp lại khi còn căn cước `PENDING` (`IDENTITY_PENDING_EXISTS`, đọc code, chưa chạy) |
| Câu hỏi mở (D34) | Sau khi nhân viên duyệt hồ sơ, căn cước vẫn `PENDING` (tôi chưa chạy để xác nhận; `EntitlementReviewServiceImpl.approve` không nhắc tới căn cước). Người đó không đủ điều kiện "căn cước đã xác thực" của vé dài hạn (Q99, Q100). Có cần duyệt luôn căn cước khi nhân viên đã đối chiếu thẻ và mặt không? |

File của §15.8 (đã làm ở bước 3, 07/12/2026), bổ sung vào danh sách §15.1:

| File | Việc |
|---|---|
| `server/.../dto/request/entitlement/ApproveEntitlementRequest.java` (mới) | Body tùy chọn `confirmedDateOfBirth` |
| `server/.../controller/EntitlementReviewController.java`, `service/EntitlementReviewService.java`, `service/impl/EntitlementReviewServiceImpl.java` | `approve` nhận ngày sinh chốt; `FREE_ELDERLY`: kiểm đủ 60 tuổi, ghi ngày sinh đã sửa, duyệt căn cước `PENDING`, ghi `tblSystemLog`; `reject`: từ chối căn cước `PENDING` cùng lý do |
| `server/.../dto/response/entitlement/EntitlementApplicationResponse.java`, `mapper/PassengerEntitlementMapper.java` | Thêm `passengerDateOfBirth` (chỉ điền cho `FREE_ELDERLY` ở màn duyệt); mapper bỏ qua trường này |
| `frontend/src/features/entitlement/components/EntitlementReviewPanel.tsx`, `services/entitlementService.ts`, `types/entitlement.ts`, `lib/i18n/dictionaries/vi.json`, `en.json` | Ô ngày sinh cho hồ sơ `FREE_ELDERLY` đang `PENDING`, gửi ngày đã sửa khi duyệt |

### 15.9 Chữ cảnh báo số dư ở màn ví (người vận hành chọn phương án a, 07/12/2026)

Sau Q97 (hướng A) mã QR mở được khi số dư thấp, nên câu "Cần tối thiểu 8.000đ để mở mã QR" sai. 8.000đ vẫn là điều kiện qua cổng metro (giá mở cửa, ví trả theo lượt). Chỉ đổi chữ, không đổi logic.

| File | Việc |
|---|---|
| `frontend/src/features/wallet/components/WalletPanel.tsx`, `mobile/src/features/wallet/WalletScreen.tsx` | Chữ dự phòng của `wallet.lowBalance` |
| `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json`, `mobile/src/lib/i18n/dictionaries/vi.json`, `en.json` | Giá trị `wallet.lowBalance` |

Chữ mới (xưng "bạn", không gạch dài): vi "Số dư dưới {{amount}}. Bạn cần nạp thêm để qua cổng metro." en "Balance is under {{amount}}. Top up to pass the metro gate."

### 15.10 Cổng QR ở web (REVIEW-2 N1, H1; người vận hành chọn phương án a, 07/12/2026)

Server đã mở QR không kiểm số dư (Q97) nhưng web còn khóa QR theo số dư 8.000đ. Sửa để QR luôn mở, đúng Q97.

| File | Việc |
|---|---|
| `frontend/src/features/card/lib/qrPassGate.ts` | `qrPassKind` không còn trả `locked`, `priorityLocked`; các nhánh khóa trong `MyCardPanel.tsx` thành mã không dùng, giữ nguyên để diff nhỏ |
| `frontend/tests/features/card/qrPassGate.test.ts` (mới) | Test T-QR4 |
| `server/.../controller/EntitlementReviewController.java` | Thêm 422 vào `@ApiResponses` của `approve` (REVIEW-2 N3) |


## 16. Đăng ký miễn giảm: nháp trên trình duyệt, hồ sơ chờ duyệt vẫn mua được vé (SPECS §4.16, Q109 đến Q116), 10/12/2026

Không đổi schema, không có endpoint mới. Giá phía server không đổi (người chưa `APPROVED` đã trả giá `STANDARD` qua `RiderClassSelector`). Không chạm công thức tiền, giữ hoặc hoàn tiền, phân bổ.

### 16.1 Backend: bỏ chặn khi `PENDING` (Q110, đảo UNI-90 E2, E6, E9)

| File | Việc |
|---|---|
| `server/.../service/impl/TicketOrderServiceImpl.java` | Xóa `refuseMonthlyPassWhenReviewPending`, `refuseMonthlyOrderWhenReviewPending`, `refuseWhenReviewPending` và hai chỗ gọi; bỏ import hoặc trường không còn dùng. Giữ `refuseWhenFreeEntitled` (Q111) |
| `server/.../exception/ErrorCode.java` | Xóa `ENTITLEMENT_REVIEW_PENDING` |
| `server/.../service/impl/TicketPriceServiceImpl.java`, `dto/response/ticket/TicketShelfPrice.java` | Bỏ cờ `blockedByPendingReview` và phép gọi `hasPendingApplication` ở `listShelf` |
| `server/.../service/EntitlementService.java`, `EntitlementServiceImpl.java` | Giữ `hasPendingApplication` (còn là truy vấn hợp lệ). Không xóa để khỏi sửa sơ đồ luận văn ngoài phạm vi; ghi vào SPECS §6.7 là chưa có chỗ gọi |
| `server/.../controller/TicketOrderController.java` | Sửa chữ 409 ở `@ApiResponses` của createOrder, payOrder (bỏ ý "vé tháng khi hồ sơ chờ") |
| `server/src/test/.../wallet/TicketOrderPendingReviewScenarioTest.java` | Viết lại: hồ sơ `PENDING` mua được vé tháng, ngày, tuần giá `STANDARD`; `payOrder` cũng qua; `FREE_*` `APPROVED` vẫn 409 `ACTIVE_FREE_ENTITLEMENT_EXISTS` |

### 16.2 Frontend: nháp trên trình duyệt (Q109, Q112, Q115)

| File | Việc |
|---|---|
| `frontend/src/lib/storage/registrationDraft.ts` (mới) | IndexedDB thuần, không thêm thư viện: `saveRegistrationDraft`, `loadRegistrationDraft`, `clearRegistrationDraft`, `clearAllRegistrationDrafts`. Khóa theo `userAccountId`, hạn 7 ngày, lưu `File` (structured clone). Không có IndexedDB hoặc lỗi thì trả `null`, im lặng |
| `frontend/src/features/home/components/EntitlementRegistrationFlow.tsx` | Khi tới Confirm (`awaitingFile` và chưa `submitted`) thì lưu nháp (căn cước, minh chứng, ảnh mặt, `skipProof`, `includeFace`). Lúc khởi động, nếu server chưa có hồ sơ `PENDING`/`APPROVED` và có nháp còn hạn thì khôi phục và mở thẳng Confirm. Xóa nháp khi nộp xong. Server có hồ sơ `PENDING`/`APPROVED` thì xóa nháp cũ |
| `frontend/src/services/authService.ts` | `logout` gọi `clearAllRegistrationDrafts()` |
| `frontend/src/features/home/components/EntitlementRegistrationDone.tsx` | Màn Confirm gọn: thẻ ảnh có nút "sửa" từng mục, bỏ `Descriptions`, nút Quay lại và Nộp ở đáy. Màn "đã nộp": biểu tượng, một dòng, nút "Về trang chủ", không có nút Nộp (Q112) |

### 16.3 Frontend: mua vé khi `PENDING` (Q110, Q111, Q113, Q116)

| File | Việc |
|---|---|
| `frontend/src/features/tickets/components/PendingPurchaseNotice.tsx` (mới) | Thẻ thông báo ngắn ở đầu màn chọn vé: một dòng giá chuẩn, không hứa hoàn |
| `frontend/src/features/tickets/components/BuyTicketFlow.tsx` | Bỏ pha `pendingReview`, `freePending`, nhánh `PendingReviewNotice`; hồ sơ `PENDING` thì vào màn chọn vé như thường kèm thẻ thông báo. `FREE_*` `APPROVED` vẫn ra màn miễn phí |
| `frontend/src/features/tickets/components/ProductPicker.tsx` | Bỏ `blockedByPendingReview`, nhãn "Đang chờ duyệt hồ sơ", câu chặn vé tháng |
| `frontend/src/types/ticket.ts`, `lib/ticketErrorMessage.ts` | Bỏ `blockedByPendingReview`, mã `ENTITLEMENT_REVIEW_PENDING` |
| `frontend/src/features/tickets/components/PendingReviewNotice.tsx` | Chỉ còn dùng cho màn "đã nộp" của đăng ký (một dòng, nút về trang chủ) |
| `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json` | Khóa mới, bỏ khóa không còn dùng, câu ngắn, xưng "bạn", không gạch dài |

### 16.4 Tài liệu (bước 4)

`docs/database/06-ticket-sales.md` (dòng 24 và nhật ký thay đổi thiết kế), `docs/specs/tuan-anh/flow-dang-ky-ve-va-duyet-mien-giam.md` (dòng 10), `docs/specs/tuan-anh/dti-ve-mien-phi-nghiep-vu.md` (dòng 19), trang `docs/overview/` của UNI-90 và UNI-97, `.vibe/UNI-90/SPECS.md` (ghi E2/E6/E9 bị thay bởi UNI-97 Q110), `docs/api/` xuất lại, `DELIVERY.md`.

### 16.5 API docs

`@ApiResponses` của hai endpoint ở §16.1; xuất lại bằng `scripts/unipass.sh docs` (cần Postgres; nếu môi trường không có thì báo người vận hành chạy).

- Bổ sung 10/12/2026 theo lời người vận hành: `frontend/src/features/identity/components/VerifiedIdentityPhotos.tsx` (mới), `IdentityVerifySection.tsx` (thêm ảnh căn cước vào thẻ đã xác thực), `EntitlementRegistrationFlow.tsx` (mở ở bước căn cước kèm lý do khi hồ sơ mới nhất bị từ chối).

## 17. Staff chọn lỗi khi từ chối hồ sơ miễn giảm (SPECS §4.17, Q117 đến Q120), 10/12/2026

Không đổi schema. Không chạm tiền.

### 17.1 Backend

| File | Việc |
|---|---|
| `server/.../dto/request/entitlement/EntitlementRejectScope.java` (mới) | Enum `IDENTITY`, `PROOF`, `BOTH` |
| `server/.../dto/request/entitlement/RejectEntitlementRequest.java` | Thêm `rejectScope` tùy chọn |
| `server/.../service/EntitlementReviewService.java`, `service/impl/EntitlementReviewServiceImpl.java` | `reject` nhận `scope`. A, C: căn cước `PENDING` mới nhất bị từ chối cùng lý do, nếu không có căn cước `PENDING` thì 409; B: không đụng căn cước. Không có `scope` thì cách cũ. Nội dung thông báo cho khách theo lựa chọn. Hồ sơ trả về có `passengerIdentityReviewStatus` |
| `server/.../exception/ErrorCode.java` | `ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING` (409) |
| `server/.../dto/response/entitlement/EntitlementApplicationResponse.java`, `mapper/PassengerEntitlementMapper.java` | Trường `passengerIdentityReviewStatus` (chỉ điền cho hồ sơ `PENDING`) để màn staff biết có cho chọn A, C |
| `server/.../controller/EntitlementReviewController.java` | Truyền `rejectScope`; ghi 409 mới ở `@ApiResponses` |

### 17.2 Frontend

| File | Việc |
|---|---|
| `frontend/src/services/entitlementService.ts`, `types/entitlement.ts` | `rejectEntitlement(id, reason, scope)`, trường `passengerIdentityReviewStatus` |
| `frontend/src/features/entitlement/components/EntitlementReviewPanel.tsx` | Ô chọn lỗi (căn cước, minh chứng, cả hai) trước ô ghi chú; hai lựa chọn có căn cước bị khóa khi căn cước không `PENDING` |
| `frontend/src/features/home/components/EntitlementRegistrationFlow.tsx` | Hồ sơ mới nhất bị từ chối: căn cước `REJECTED` thì chỉ hiện form (không hiện thẻ vàng trùng lý do); căn cước đã duyệt thì hiện thẻ vàng lý do minh chứng. Không hiện ở luồng `seniorFromBuy` |
| `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json` | Nhãn ba lựa chọn |

### 17.3 Tài liệu và kiểm (bước 4)

Ca kiểm T-RJ1 đến T-RJ6 ở `TEST.md`; `docs/api/` xuất lại; trang `docs/overview/` UNI-97.

- Bổ sung 10/12/2026 (rà §17): `frontend/src/features/identity/components/IdentityVerifySection.tsx` (prop `hideRejectNotice`), `frontend/src/features/tickets/components/PurchaseIdentityStep.tsx` (bật cho mua vé), `frontend/src/components/review/ReviewWorkbench.tsx` (ô chọn lỗi dùng chung, tùy chọn).

- Bổ sung 10/12/2026 (Q122, Q123): `server/.../service/impl/IdentityReviewServiceImpl.java` (từ chối căn cước thì từ chối luôn hồ sơ miễn giảm `PENDING`; thêm `PassengerEntitlementRepository`, `EntitlementTypeRepository`, cùng tính năng hành khách), `EntitlementReviewServiceImpl.resubmitLine` (câu cho `FREE_ELDERLY`), `EntitlementReviewPanel.tsx` (nhãn `FREE_ELDERLY`), `server/src/test/.../passenger/IdentityVerificationUnitTest.java` (constructor). Ca kiểm thêm: T-RJ7 từ chối căn cước ở màn riêng thì hồ sơ `PENDING` thành `REJECTED`; T-RJ8 nhãn và câu thông báo `FREE_ELDERLY`.

## 18. Duyệt từng phần, nộp lại phần bị từ chối (SPECS §4.18, Q125 đến Q131), 10/12/2026

Thay §17 (bỏ `EntitlementRejectScope`, `ReviewWorkbench.rejectScopes`). Giữ phần Q123 ở `IdentityReviewServiceImpl`.

### 18.1 Schema

`server/src/main/resources/db/migration/V58__entitlement_evidence_review.sql`: thêm `ReviewStatus varchar(10) NULL CHECK (ReviewStatus IN ('ACCEPTED','REJECTED'))`, `RejectReason varchar(300) NULL` vào `tblEntitlementEvidence`. Không xóa hay đổi tên cột nào. Ghi nhật ký thay đổi thiết kế ở `docs/database/03-passenger-identity-entitlement.md` (bước 4).

### 18.2 Backend

| File | Việc |
|---|---|
| `entity/EntitlementEvidence.java`, `dto/response/entitlement/EntitlementEvidenceResponse.java` | Hai trường mới |
| `dto/request/entitlement/RejectEntitlementRequest.java`, `RejectPart.java` (mới), `EntitlementRejectPart.java` (enum mới `IDENTITY`, `PROOF`, `FACE`); xóa `EntitlementRejectScope.java` | `parts` thay `rejectScope`; `rejectReason` thành tùy chọn khi có `parts` |
| `service/EntitlementReviewService.java`, `service/impl/EntitlementReviewServiceImpl.java` | `reject(id, reviewer, parts)`: căn cước Không đạt thì căn cước `PENDING` bị từ chối (không `PENDING` thì 409); file minh chứng, ảnh mặt đánh `REJECTED` hoặc `ACCEPTED` kèm ghi chú; lý do gộp trên hồ sơ. `approve`: mọi file `ACCEPTED`, căn cước `PENDING` được duyệt cùng (mọi loại) |
| `exception/ErrorCode.java` | `ENTITLEMENT_REJECT_PART_INVALID` (422, phần không có trong hồ sơ hoặc thiếu ghi chú); bỏ mã của §17 thay bằng `ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING` giữ nguyên |
| `controller/PassengerIdentityController.java`, `service/PassengerIdentityApplicationService.java` và impl | Tham số `holdForReview`: căn cước vào `PENDING`, không eKYC tự duyệt (Q126) |
| `controller/PassengerEntitlementController.java`, `service/impl/PassengerEntitlementApplicationServiceImpl.java` | Nộp được khi căn cước `PENDING`; tham số `reuseFromEntitlementId`: chép file Đạt (minh chứng, ảnh mặt) từ hồ sơ `REJECTED` của chính khách; không gửi minh chứng thì bắt buộc minh chứng cũ Đạt và cùng loại đối tượng; họ tên, ngày sinh, điện thoại lấy từ hồ sơ khách khi không gửi |
| `service/impl/EntitlementFacePhotoReuse.java` | Không chép ảnh mặt đã `REJECTED` |

### 18.3 Frontend

| File | Việc |
|---|---|
| `features/entitlement/components/FiledApplication.tsx` (mới) | Xem hồ sơ đã nộp, nút con mắt |
| `features/tickets/components/PendingReviewNotice.tsx`, `PendingPurchaseNotice.tsx`, `BuyTicketFlow.tsx` | Nút con mắt (Q131) |
| `features/entitlement/components/EntitlementReviewPanel.tsx`, `EntitlementDecision.tsx` (mới), `components/review/ReviewWorkbench.tsx` | Ba khung Đạt / Không đạt, ghi chú riêng; workbench nhận `renderFooter` thay `rejectScopes` |
| `services/entitlementService.ts`, `services/identityService.ts`, `types/entitlement.ts` | `rejectEntitlement(id, parts)`, `holdForReview`, `reuseFromEntitlementId`, trường mới của file |
| `features/home/components/EntitlementRegistrationFlow.tsx`, `EntitlementRegistrationDone.tsx` | Sau từ chối từng phần: chỉ mở bước bị từ chối, lý do riêng ở đầu bước, Confirm ghi phần được giữ; nộp căn cước với `holdForReview` |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Nhãn mới |

### 18.4 Kiểm (bước 4)

T-PR1 đến T-PR8 ở `TEST.md`. `docs/api/` xuất lại.

- Bổ sung 10/12/2026 (Q134): gỡ `holdForReview` (controller, service, `identityService.ts`, `EntitlementRegistrationFlow.tsx`, `IdentityVerifySection.tsx`) và `verifyHeldByEkyc` / `POST /passengers/me/identity/ekyc` (`BuyTicketFlow.identityForPurchase`, `IDENTITY_EKYC_NOT_ALLOWED`). Giữ `assertIdentityOnFile` (căn cước `PENDING` của người từ 60 tuổi vẫn nộp được, staff duyệt cùng hồ sơ) và `reviewableIdentity` (Q133). Ca kiểm T-PR7 đổi thành: nộp hồ sơ được khi căn cước `PENDING` của người từ 60 tuổi.
