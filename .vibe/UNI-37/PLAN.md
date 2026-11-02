# PLAN: UNI-37 — Gợi ý gói vé rẻ hơn + model xác suất chấp nhận (FastAPI)

Nguồn: `SPECS.md` (đã `approve 1`, câu trả lời Q1-Q9). Khung Spring Boot: `.cursor/rules/unipass-spring-boot.mdc`. Khung FastAPI (lần đầu dùng trong repo): `.cursor/rules/unipass-fastapi.mdc`.

Hai phần tách rời, nối bằng một lệnh gọi HTTP một chiều (Spring Boot → FastAPI), không bao giờ ngược lại, không bao giờ qua tiền:

```text
RideQuery (Bảo, giả lập test) ─▶ TicketRecommendationServiceImpl ─▶ FareService (Baseline)
                                          │                      ─▶ TicketPriceService (giá gói)
                                          ├─ chọn gói rẻ nhất, tính EstimatedSavingVnd (rule, Spring Boot)
                                          ├─ gọi RecommendationScoringClient ──HTTP──▶ FastAPI /score
                                          │                                            (logistic regression đã train)
                                          └─ ghi tblTicketRecommendation (Status=ACTIVE, ModelId → tblAiModelRegistry)
```

## 1. Migration (Flyway, append-only)

`server/src/main/resources/db/migration/V21__ai_model_registry.sql`:
- `create table tblAiModelRegistry` đúng cột ở `docs/database/10-ai.md §4.1` (`ModelId` int PK, `ModelCode` varchar(40) UK, `ModelVersion` varchar(20), `ModelPurpose` varchar(30), `Algorithm` varchar(40), `ArtifactUri` varchar(300), `Metrics` jsonb, `Status` varchar(12) check `SHADOW|ACTIVE|RETIRED`, `ActivatedAt`/`RetiredAt` timestamptz).
- `alter table tblTicketRecommendation add constraint FK_tblTicketRecommendation_Model foreign key (ModelId) references tblAiModelRegistry (ModelId)` — V12 đã tạo cột không FK (comment "tblAiModelRegistry is not P0"); giờ bảng đã vào P0 nên thêm FK ở migration mới, không sửa V12 (Flyway chỉ thêm, không sửa file đã áp) .
- Seed đúng một dòng: `ModelId=1`, `ModelCode='TICKET_ACCEPT_LOGREG'`, `ModelVersion='1.0.0'`, `ModelPurpose='RECOMMENDATION'`, `Algorithm='LOGISTIC_REGRESSION'`, `ArtifactUri='api/models/ticket_accept_logreg.joblib'`, `Status='ACTIVE'`, `ActivatedAt=now()`. `Metrics` điền số thật **sau khi chạy script train ở bước 3** (ví dụ `{"trainAccuracy":..., "testAccuracy":..., "testAucRoc":..., "trainedAt":"2026-11-02", "nSamples":...}`) — không bịa số trước khi script chạy thật.

## 2. Spring Boot — file sản xuất

| File | Việc |
|---|---|
| `entity/AiModelRegistry.java` | Entity đọc (không ghi từ Java — ghi bằng migration), map đúng cột trên |
| `entity/TicketRecommendation.java` | Map đúng V12 + `@ManyToOne @JoinColumn(name="ModelId")` tới `AiModelRegistry` |
| `enums/TicketRecommendationStatus.java` | `ACTIVE, ACCEPTED, DISMISSED, EXPIRED` (đúng `CK_tblTicketRecommendation_Status`) |
| `repository/AiModelRegistryRepository.java` | `findByModelCodeAndStatus(String, String)` — lấy dòng `ACTIVE` hiện tại, không hardcode `ModelId=1` trong Java |
| `repository/TicketRecommendationRepository.java` | `save`, không cần query đọc ở T15 (không có endpoint đọc) |
| `repository/TicketProductRepository.java` | **Sửa** (phát hiện lúc viết code, không có ở bản PLAN đầu): thêm `findByIsActiveTrue()` — lấy đúng ba gói đang bán làm candidate, không hardcode mã sản phẩm trong service |
| `service/RideQuery.java` | **Sửa**: thêm `List<RouteUsage> ridesOfAccountInWindow(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd)` (Q1) |
| `service/impl/NotConnectedRideQuery.java` | **Sửa**: cài đặt mặc định ném lỗi cho hàm mới, cùng mẫu hàm cũ |
| `service/calculator/TicketRecommendationCalculator.java` | Thuần, không Spring, không I/O: `long baselineMilli(int boardingsCount, long totalDistanceM, long baseFareVnd, long perKmVnd)` (= `boardingsCount×baseFareVnd×1000 + totalDistanceM×perKmVnd`, cộng dồn nhiều tuyến rồi mới gọi `FareCalculator.toVnd(sum, NONE, 1)` một lần — không làm tròn từng tuyến, đúng "Electronic fare is never rounded up"); `long scaledCandidateCostVnd(long priceVnd, int validityDays, int observationDays)` (= `priceVnd × ceil(observationDays/validityDays)`, §2.5a); `Map.Entry<String,Long> cheapestCandidate(Map<String,Long> scaledCosts)` (tie-break theo mã sản phẩm tăng dần); `long estimatedSaving(long baselineVnd, long cheapestScaledPriceVnd)` (floor 0, §2.5) |
| `config/AiRecommendationProperties.java` | `@ConfigurationProperties(prefix="unipass.ai-recommendation") record(String serviceUrl, Duration timeout)` |
| `config/AppConfig.java` | **Sửa**: đăng ký `AiRecommendationProperties`, thêm bean `RestTemplate` riêng (tên `aiRecommendationRestTemplate`, timeout từ properties) cho service này — dùng lại `RestTemplate` đã có sẵn trong `AppConfig` (không phải `RestClient`), chỉ thêm timeout riêng |
| `service/RecommendationScoringClient.java` | `double predictAcceptanceProbability(long estimatedSavingVnd, int ridesCount)` |
| `service/impl/HttpRecommendationScoringClient.java` | Gọi `POST {serviceUrl}/score`. Lỗi kết nối/timeout → log `WARN`, trả `0.5` (trung lập, không chặn việc ghi gợi ý — xác suất chỉ để tham khảo, không phải điều kiện UP-AI-02) |
| `service/TicketRecommendationService.java` | `Optional<UUID> generateRecommendation(UUID transitAccountId, UUID passengerId, LocalDate asOf)` — `passengerId` có thể `null` (khi đó `TicketPriceService` tự dùng STANDARD). Gọi `ticketPriceService.getTimePassPrice(code, passengerId, null, asOf)` — `requestedClass=null` đã tự chọn PRIORITY khi còn hiệu lực qua `EntitlementService` bên trong `TicketPriceServiceImpl` (đã có, UNI-25); không tự gọi `EntitlementService` ở task này (Q6 coi như đã có sẵn, không cần dây mới) |
| `service/impl/TicketRecommendationServiceImpl.java` | Lắp các bước ở sơ đồ trên. `@Transactional`, `@Slf4j`, ghi `tblSystemLog` qua `SystemLogService` |
| `scripts/init-env.mjs` | **Sửa**: thêm `AI_RECOMMENDATION_SERVICE_URL` (mặc định `http://ai:8000` trong Compose, `http://localhost:8000` khi chạy tay), `AI_RECOMMENDATION_TIMEOUT_MS` (mặc định `2000`) |
| `server/src/main/resources/application.properties` | **Sửa**: `unipass.ai-recommendation.service-url=${AI_RECOMMENDATION_SERVICE_URL}`, `.timeout-ms=${AI_RECOMMENDATION_TIMEOUT_MS}` |
| `docker-compose.yml` | **Sửa**: thêm service `ai` (build `./api`, port nội bộ 8000, không cần Postgres — service này không đụng DB); `server` thêm `AI_RECOMMENDATION_SERVICE_URL=http://ai:8000`, `depends_on.ai` |
| `.env.example` | **Sửa**: hai biến trên, không giá trị thật |

Không có endpoint Spring Boot mới, không có DTO/Mapper mới ở phía Thu — T15 không có API đọc (SPECS §3). Không file nào ngoài bảng trên bị sửa, trừ một file test đã có từ trước phải cập nhật (phát hiện lúc chạy cả bộ test, bước 4): `server/src/test/java/vn/unipass/SchemaMigrationTest.java` — số migration mong đợi tăng từ 20 lên 21 vì thêm `V21`.

## 3. FastAPI — `api/` (dịch vụ mới, lần đầu trong repo)

Theo đúng bố cục `unipass-fastapi`/`.cursor/rules/unipass-fastapi.mdc`.

| File | Việc |
|---|---|
| `api/pyproject.toml` | Khai packages: `fastapi`, `uvicorn[standard]`, `pydantic`, `scikit-learn`, `numpy`, `joblib`; dev: `pytest`, `httpx` |
| `api/app/main.py` | Tạo `FastAPI()`, `include_router(recommendation.router, prefix="/", tags=["recommendation"])` |
| `api/app/schemas/recommendation.py` | `ScoreRequest(estimated_saving_vnd: int, rides_count: int)`, `ScoreResponse(acceptance_probability: float, model_code: str, model_version: str)` — tiền vào là `int`, không nhận số thực (đúng quy ước tiền nguyên) |
| `api/app/routers/recommendation.py` | `POST /score`: gọi `domain.scoring.predict_acceptance_probability`, map lỗi domain (model chưa nạp được) sang `HTTPException(503)` |
| `api/app/dependencies.py` | Nạp model đã train một lần lúc khởi động (từ `ArtifactUri`), cache trong tiến trình |
| `api/domain/scoring.py` | `predict_acceptance_probability(estimated_saving_vnd: int, rides_count: int, model) -> float` — không import FastAPI/Pydantic, chỉ gọi `model.predict_proba` |
| `api/application/score_recommendation.py` | **Thêm** (đúng bố cục `application/` của `unipass-fastapi`, không có ở bản PLAN đầu): `score_recommendation(...)` — gọi đúng một use case, router không gọi `domain` trực tiếp |
| `api/scripts/train_recommendation_model.py` | Sinh dữ liệu demo tự tạo (không phải dữ liệu thật — ghi rõ trong code và trong `TEST.md`): nhãn ACCEPTED/DISMISSED theo một hàm logistic đã biết của `(estimated_saving_vnd, rides_count)` cộng nhiễu ngẫu nhiên (seed cố định để tái lập), chia train/test, train `sklearn.linear_model.LogisticRegression`, in và lưu `accuracy`/`roc_auc` ra `api/models/ticket_accept_logreg.metrics.json`, lưu model ra `api/models/ticket_accept_logreg.joblib` bằng `joblib.dump`. Chạy script này ở bước 3, chép số liệu thật vào migration V21 và vào `TEST.md` |
| `api/Dockerfile` | `python:3.12-slim`, copy `api/`, cài qua `pyproject.toml`, `CMD uvicorn app.main:app --host 0.0.0.0 --port 8000` |
| `api/tests/test_recommendation_score.py` | `TestClient`, `POST /score` với số hợp lệ → `200`, `0 <= acceptance_probability <= 1`; số tiền âm hoặc không phải số nguyên → `422` |
| `api/tests/domain/test_scoring.py` | Không `TestClient`. Thuộc tính: tiết kiệm nhiều hơn (cùng số chuyến) → xác suất không giảm (đơn điệu, đúng cách sinh dữ liệu train) |
| `api/.dockerignore` | **Thêm** (không có ở bản PLAN đầu): loại `.venv/`, `__pycache__/`, `tests/` khỏi ảnh Docker |

Không dựng SQLAlchemy, không kết nối Postgres từ `api/` — dịch vụ này không cần và không được đọc/ghi bảng tiền (UP-AI-05, cách ly mạnh hơn yêu cầu: không có đường kết nối DB nào cả). API docs: FastAPI tự sinh Swagger tại `/docs` của chính service đó; không chạm `scripts/export-openapi.mjs` hay `docs/api/` (những cái đó chỉ cho Spring Boot).

## 4. Tài liệu kiến trúc (đã sửa ở bước 1, liệt kê lại để stage đúng ở bước 5)

`docs/specs/architecture/adr/0003-mot-backend.md`, `docs/specs/architecture/02-cong-nghe-va-demo.md`, `docs/database/00-danh-gia-va-pham-vi.md`.

**Thêm lúc viết code (không có ở bản PLAN đầu, theo yêu cầu người dùng ở bước 3):** `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md` — mô tả kỹ thuật đầy đủ: vì sao không dùng UCI Bank Marketing / UCI In-Vehicle Coupon (đã thử thật, có số đo, bị nhiễu), cách sinh dữ liệu mô phỏng neo chính sách UniPass, thuật toán, sơ đồ luồng tích hợp hệ thống (mermaid).

## 5. Tài liệu overview (ba đường dẫn, theo `unipass-overview-docs`)

- `docs/overview/chuong-1-co-so/tuan-anh/uni-37-goi-y-ve.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-37-goi-y-ve.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-37-goi-y-ve.md`

## 6. Test

Scenario test (Spring Boot): `server/src/test/java/vn/unipass/wallet/TicketRecommendationScenarioTest.java`, cộng:
- `server/src/test/java/vn/unipass/wallet/FakeRideQuery.java` — **sửa**, thêm stub cho `ridesOfAccountInWindow`
- `server/src/test/java/vn/unipass/wallet/FakeRecommendationScoringClient.java` — mới, trả một xác suất cố định, giống mẫu `FakeRideQuery`/`FakeNetworkQuery`

Unit test (Spring Boot): `server/src/test/java/vn/unipass/service/calculator/TicketRecommendationCalculatorTest.java`, `server/src/test/java/vn/unipass/service/impl/HttpRecommendationScoringClientTest.java` (**thêm sau `auto-review` F2**: test thật nhánh lỗi mạng, không Spring context, không fake).

Test Python: `api/tests/test_recommendation_score.py`, `api/tests/domain/test_scoring.py`.

Lệnh chạy:
- `cd server && ./mvnw test -Dtest=TicketRecommendationCalculatorTest,TicketRecommendationScenarioTest` (và cả bộ `./mvnw test` một lần trước khi xin `approve 4`, chạy riêng từng lớp theo đúng ghi chú môi trường ở các task trước)
- `cd api && python -m venv .venv && .venv/bin/pip install -e .[dev] && .venv/bin/pytest` (lần đầu dựng `api/`, cần tạo venv; script train chạy trước test: `.venv/bin/python scripts/train_recommendation_model.py`)

## 7. TEST.md — ca kiểm (tóm tắt, chi tiết ở TEST.md)

| Nhóm | Mã | Xong khi |
|---|---|---|
| Rule chọn gói | T1-T3 | Lịch sử đắt hơn `MULTI_MONTH` → đúng một gợi ý, `RecommendedProductId=MULTI_MONTH`, `EstimatedSavingVnd` đúng công thức |
| Không có gói rẻ hơn | T4 | Lịch sử rẻ hơn mọi gói → không ghi dòng nào |
| Không đụng tiền | T5 | Sau khi sinh gợi ý, `tblAccountBalance`/`tblLedgerEntry` không đổi dòng nào (UP-AI-04) |
| `ModelId` trỏ đúng registry | T6 | Dòng ghi có `ModelId` = dòng `ACTIVE` của `tblAiModelRegistry`, không phải hằng số rời |
| FastAPI lỗi vẫn ghi được | T7 | `RecommendationScoringClient` giả lập lỗi kết nối → vẫn ghi gợi ý, `Explanation.acceptanceProbability = 0.5` |
| Hạng giá đúng lúc tính | T8 | Khách có `PRIORITY` hiệu lực tại `asOf` → giá `MULTI_MONTH` lấy đúng 250.000, không phải 500.000 |
| Unit — calculator | U1-U4 | `baselineContribution`, `cheapestCandidate` (so bằng, tie-break theo mã sản phẩm), `estimatedSaving` floor 0 |
| Unit — Python domain | U5-U6 | `predict_acceptance_probability` trong [0,1]; đơn điệu theo tiết kiệm |

Chi tiết đầy đủ, số liệu, dữ liệu fixture ở `TEST.md`.
