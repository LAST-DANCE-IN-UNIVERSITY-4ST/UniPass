# Delivery: UNI-37 — Gợi ý gói vé rẻ hơn + model xác suất chấp nhận (FastAPI)

## Tóm tắt

Hợp subtask T15 (gợi ý gói vé rẻ hơn, phụ thuộc RideQuery) theo đúng yêu cầu Jira, mở rộng thêm theo quyết định của người dùng trong lúc làm: thêm một **model học máy thật** (logistic regression, huấn luyện/retrain được) quyết định xác suất khách sẽ chấp nhận gợi ý, phục vụ qua một **service FastAPI riêng** — ngoại lệ hẹp đầu tiên của ADR-0003 ("một backend").

- **Rule tất định (Spring Boot, không đổi so với các task khác):** đọc lịch sử chuyến 30 ngày qua `RideQuery.ridesOfAccountInWindow` (chữ ký mới, Bảo chưa nối — `NotConnectedRideQuery`/`FakeRideQuery` theo đúng mẫu `NetworkQuery`). Tính lại chi phí nếu chỉ mua vé lượt (Baseline, tái dùng `DtiAllocationCalculator.weightMilli` — không lặp công thức), so với giá ba gói đang bán đã nhân hệ số để phủ đúng cửa sổ 30 ngày (`TicketRecommendationCalculator.scaledCandidateCostVnd`). Ghi đúng một dòng `tblTicketRecommendation` nếu có gói rẻ hơn thật.
- **Model AI (FastAPI mới, `api/`):** logistic regression huấn luyện trên dữ liệu demo tự sinh, neo vào chính sách giá/vé thật của UniPass (không phải hành vi khách thật — hệ thống chưa có). Đã thử và loại hai bộ dữ liệu công khai thật (UCI Bank Marketing, UCI In-Vehicle Coupon Recommendation) trước khi chọn hướng này — có số đo thật, xem `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md §2`. Xác suất chỉ ghi vào `Explanation` để tham khảo, không ảnh hưởng việc ghi gợi ý hay số tiền.
- **`tblAiModelRegistry` vào P0** (trước đó "để trên giấy"): migration `V21`, một dòng `ACTIVE`, FK thật từ `tblTicketRecommendation.ModelId`.
- **ADR-0003 có một ngoại lệ hẹp, đã ghi lại:** FastAPI chỉ train/serve xác suất, không tính và không có đường kết nối Postgres nào — cách ly vật lý, không chỉ bằng code.

**Sửa sau review (trước khi `KHỚP SPEC`):** `auto-review` vòng 1 tìm 1 Blocker (F1, công thức Baseline lặp lại `DtiAllocationCalculator.weightMilli` — đã xoá, gọi lại đúng một nơi), 1 Major (F2, test T7 không thực sự kiểm nhánh lỗi mạng thật — đã thêm `HttpRecommendationScoringClientTest` kiểm thật, không fake), 4 Minor (F3 HTTP trong transaction — đã bỏ `@Transactional` bọc cả hàm; F4/F5 tài liệu tự mâu thuẫn/sai tên bean — đã sửa; F6 `pyproject.toml` thiếu khai package tường minh — đã sửa), và một câu hỏi CRITICAL (R1: có cần kiểm consent `AI_PERSONALIZATION` không, vì `tblPassengerConsent` ngoài P0) — người dùng trả lời "demo coi mọi tài khoản đã có consent". `auto-review-round2` cho **3/3**, không có phát hiện mới.

## Kết quả review (bước 4)

- `REVIEW.md` (round 1): ban đầu `KHÔNG KHỚP` (1 Blocker, 1 Major, 4 Minor, 1 CRITICAL) — đã sửa hết.
- `REVIEW-2.md` (round 2): **3/3**.
- `SPECS.md` §6: kết luận cuối **`KHỚP SPEC`**.

## Kết quả test (bước 4)

- Spring Boot: `TicketRecommendationCalculatorTest` 4/4 (U1-U4), `HttpRecommendationScoringClientTest` 1/1 (U10), `TicketRecommendationScenarioTest` 8/8 (T1-T8). Cả bộ `scripts/unipass.sh test`: **587/587, 0 lỗi** (`SchemaMigrationTest` cập nhật số migration 20→21, không phải lỗi logic).
- FastAPI: `cd api && .venv/bin/pytest` → **5/5** (U5-U9).
- Train model thật: `nSamples=2000, trainAccuracy=0,75, testAccuracy=0,775, testAucRoc=0,8467` (ghi trong `V21` và `TEST.md`, không bịa).

## File đã stage

Mã sản xuất — Spring Boot:
- `server/src/main/java/vn/unipass/entity/{AiModelRegistry,TicketRecommendation}.java`
- `server/src/main/java/vn/unipass/enums/TicketRecommendationStatus.java`
- `server/src/main/java/vn/unipass/repository/{AiModelRegistryRepository,TicketRecommendationRepository}.java`
- `server/src/main/java/vn/unipass/service/calculator/TicketRecommendationCalculator.java`
- `server/src/main/java/vn/unipass/service/{RecommendationScoringClient,TicketRecommendationService}.java`
- `server/src/main/java/vn/unipass/service/impl/{HttpRecommendationScoringClient,TicketRecommendationServiceImpl}.java`
- `server/src/main/java/vn/unipass/config/AiRecommendationProperties.java`
- `server/src/main/java/vn/unipass/dto/request/recommendation/ScoreRequest.java`, `dto/response/recommendation/ScoreResponse.java`
- `server/src/main/resources/db/migration/V21__ai_model_registry.sql`

Sửa file đã có (Spring Boot):
- `server/src/main/java/vn/unipass/service/RideQuery.java`, `service/impl/NotConnectedRideQuery.java` (thêm `ridesOfAccountInWindow`)
- `server/src/main/java/vn/unipass/config/AppConfig.java` (đăng ký properties, bean `RestTemplate` riêng có timeout)
- `server/src/main/java/vn/unipass/exception/ErrorCode.java` (thêm `RECOMMENDATION_MODEL_NOT_FOUND`)
- `server/src/main/java/vn/unipass/repository/TicketProductRepository.java` (thêm `findByIsActiveTrue`)
- `server/src/main/resources/application.properties`

Mã sản xuất mới — FastAPI (`api/`, lần đầu trong repo):
- `api/app/` (`main.py`, `dependencies.py`, `routers/recommendation.py`, `schemas/recommendation.py`)
- `api/application/score_recommendation.py`, `api/domain/scoring.py`
- `api/scripts/train_recommendation_model.py`
- `api/models/ticket_accept_logreg.joblib`, `ticket_accept_logreg.metrics.json` (artifact đã train thật)
- `api/pyproject.toml`, `api/Dockerfile`, `api/.dockerignore`

Test (bước 4, mới hoặc sửa):
- `server/src/test/java/vn/unipass/service/calculator/TicketRecommendationCalculatorTest.java`
- `server/src/test/java/vn/unipass/service/impl/HttpRecommendationScoringClientTest.java`
- `server/src/test/java/vn/unipass/wallet/{FakeRecommendationScoringClient,TicketRecommendationScenarioTest}.java`
- `server/src/test/java/vn/unipass/wallet/{AllocationScenarioSupport,FakeRideQuery}.java` (sửa, thêm stub cho `RideQuery` mới và fake scoring client)
- `server/src/test/java/vn/unipass/SchemaMigrationTest.java` (sửa, số migration 20→21)
- `api/tests/test_recommendation_score.py`, `api/tests/domain/test_scoring.py`

Hạ tầng:
- `docker-compose.yml` (service `ai` mới, không có Postgres)
- `scripts/init-env.mjs`, `.env.example` (hai biến mới, không giá trị thật)
- `.gitignore` (loại `api/.venv/`, `__pycache__/`, `.pytest_cache/`, `*.egg-info/`)

Tài liệu kiến trúc (lật một phần ADR-0003):
- `docs/specs/architecture/adr/0003-mot-backend.md` ("Sửa đổi 2026-11-02")
- `docs/specs/architecture/02-cong-nghe-va-demo.md`
- `docs/specs/architecture/03-giao-dien-module.md` (chữ ký mới `RideQuery.ridesOfAccountInWindow`)
- `docs/database/00-danh-gia-va-pham-vi.md` (`tblAiModelRegistry` vào P0, 46→47 bảng)

Tài liệu kiến thức & kỹ thuật (theo yêu cầu người dùng, để đọc hiểu logic và sơ đồ luồng):
- `docs/specs/tuan-anh/uni-37-kien-thuc-goi-y-ve.md`
- `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md`

Docs:
- `docs/overview/chuong-{1,2,3}/tuan-anh/uni-37-goi-y-ve.md`, `docs/overview/00-muc-luc.md`

Nhật ký task (toàn bộ thư mục):
- `.vibe/UNI-37/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task này), `.cursor/agent-gate.json` (file trạng thái), `api/.venv/`, `api/**/__pycache__/`, `api/.pytest_cache/`, `api/*.egg-info/` (cục bộ, đã vào `.gitignore`).

## Commit message đề xuất

```
UNI-37: thêm gợi ý gói vé rẻ hơn và model xác suất chấp nhận (FastAPI, ngoại lệ ADR-0003)
```

## Chạy và deploy

Migration mới (`V21`, thêm bảng + FK, không sửa bảng cũ). Thêm một service mới trong Docker Compose (`ai`, build từ `api/`). Cần chạy `node scripts/init-env.mjs` một lần để điền `.env` cục bộ (hai biến mới, không giá trị thật). Lần đầu dựng `api/`:

```
cd api && python3 -m venv .venv && .venv/bin/pip install -e ".[dev]"
.venv/bin/python scripts/train_recommendation_model.py   # tạo api/models/*.joblib (đã có trong repo, chạy lại = retrain)
.venv/bin/pytest
```

Chạy lại bình thường:

```
scripts/unipass.sh test
docker compose up -d --build ai
```

## Biến môi trường

- `AI_RECOMMENDATION_SERVICE_URL` — base URL của service FastAPI (ví dụ `http://ai:8000` trong Docker Compose, `http://localhost:8000` khi chạy tay).
- `AI_RECOMMENDATION_TIMEOUT_MS` — timeout gọi AI trước khi rơi về xác suất trung lập 0,5.

## Thay đổi thiết kế cần báo team

**Có — đây là thay đổi kiến trúc, không phải chỉ đổi bảng/cột:**

1. **`tblAiModelRegistry` đưa vào P0** (trước đó "để trên giấy", `00-danh-gia-va-pham-vi.md`). Không drop/rename/move bảng nào có sẵn — chỉ thêm một bảng mới và một FK trên cột đã có (`tblTicketRecommendation.ModelId`, trước không FK, nay có FK). Ghi ở `00-danh-gia-va-pham-vi.md`, `adr/0003-mot-backend.md`.
2. **ADR-0003 ("một backend") có một ngoại lệ hẹp**: thêm service FastAPI thứ hai trong hệ thống, chỉ cho model gợi ý, không tính tiền. Mọi người trong nhóm cần biết Docker Compose giờ có 4 service (`postgres`, `server`, `mailpit`, `ai`) thay vì 3. Ghi ở `adr/0003-mot-backend.md`, `02-cong-nghe-va-demo.md`.
3. Không có bảng/cột nào của Bảo hay Kiên bị đụng tới. `RideQuery` (Bảo cung cấp) có thêm một chữ ký mới — Bảo cần đọc `docs/specs/architecture/03-giao-dien-module.md` trước khi nối thật.
