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
