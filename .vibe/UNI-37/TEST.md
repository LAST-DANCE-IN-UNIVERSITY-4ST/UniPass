# TEST: UNI-37 — Gợi ý gói vé rẻ hơn + model xác suất chấp nhận

Số đã chốt dùng ở đây: metro 8.000 + 850/km (bus 3.000 + 450/km), ba giá gói MULTI_DAY 50.000 / MULTI_WEEK 200.000 / MULTI_MONTH 500.000 phổ thông, 250.000 ưu tiên (`V18__fare_catalog_seed.sql`). U1 tái lập đúng số đã chốt bắt buộc 8.595đ (`CLAUDE.md`: "touches price, fare... plans at least one of: 8.595").

## Ca kiểm (scenario, Spring Boot)

Cửa sổ quan sát = 30 ngày (Q2). Mọi ca dùng cùng `asOf`, `observationStart = asOf.minusDays(30)`.

| Mã | Dữ liệu | Hành động | Kết quả đúng | Kết quả |
|---|---|---|---|---|
| T1 | Khách đi metro, 60 lượt lên (`a=60`), tổng cự ly 540.000m (`b`) trong cửa sổ. Không có `PRIORITY`. `RideQuery` giả (`FakeRideQuery`) trả một `RouteUsage(metro, boardingsCount=60, totalDistanceM=540000)` | `generateRecommendation(account, passenger, asOf)` | `Baseline = 60×8.000×1.000 + 540.000×850 = 480.000.000 + 459.000.000 = 939.000.000` milli `= 939.000đ`. Gói rẻ nhất sau khi nhân hệ số (§2.5a): `MULTI_MONTH` (`requiredCount=1`) = 500.000đ (tất cả còn lại cao hơn: `MULTI_WEEK` 5×200.000=1.000.000đ, `MULTI_DAY` 30×50.000=1.500.000đ). `500.000 < 939.000` → ghi đúng 1 dòng, `RecommendedProductId=MULTI_MONTH`, `RecommendedRiderClass=STANDARD`, `EstimatedSavingVnd = 939.000 − 500.000 = 439.000` | Đạt |
| T2 | Như T1, nhưng khách có `tblPassengerEntitlement` hạng ưu tiên còn hiệu lực tại `asOf` (Q6) | như trên | `RecommendedRiderClass=PRIORITY`, giá `MULTI_MONTH` = 250.000đ, `EstimatedSavingVnd = 939.000 − 250.000 = 689.000` | Đạt |
| T3 | Khách đi metro, 62 lượt, tổng cự ly 4.706m: `baselineMilli = 62×8.000×1.000 + 4.706×850 = 496.000.000 + 4.000.100 = 500.000.100` → `toVnd` (chia nguyên cho 1.000, không làm tròn lên) `= 500.000đ`, bằng đúng giá `MULTI_MONTH` phổ thông | như trên | `Baseline = 500.000đ`, **không** `< 500.000` nên **không** ghi dòng nào (chữ "rẻ hơn" là nhỏ hơn thật, không phải nhỏ hơn hoặc bằng) | Đạt |
| T4 | Khách đi bus, 6 lượt, tổng cự ly 12.000m | như trên | `Baseline = 6×3.000.000 + 12.000×450 = 18.000.000+5.400.000=23.400.000` milli `=23.400đ`. Nhỏ hơn cả gói rẻ nhất đã nhân hệ số (`MULTI_MONTH` 500.000) → không ghi dòng nào (đúng "Xong khi" gốc T15: không có gói rẻ hơn thì không gợi ý) | Đạt |
| T5 | Dữ liệu như T1 | Sau khi gọi, đọc `tblAccountBalance`, `tblLedgerEntry` của tài khoản đó | Không có dòng nào mới, số dư không đổi (UP-AI-04) | Đạt |
| T6 | Dữ liệu như T1 | Đọc dòng `tblTicketRecommendation` vừa ghi | `ModelId` bằng đúng `ModelId` của dòng `Status='ACTIVE'`, `ModelCode='TICKET_ACCEPT_LOGREG'` trong `tblAiModelRegistry` (không phải một số rời không FK) | Đạt |
| T7 | Dữ liệu như T1, `FakeRecommendationScoringClient` trả `0.5` (giá trị trung lập, không gọi mạng thật ở tầng scenario) | như trên | Dù `RecommendationScoringClient` trả giá trị nào, việc ghi gợi ý tiền không phụ thuộc — vẫn ghi đúng 1 dòng, `Explanation.acceptanceProbability = 0.5` đúng giá trị fake trả. Nhánh lỗi mạng **thật** (kết nối bị từ chối → `catch(RestClientException)` → `0.5` → log `WARN`) được kiểm riêng ở U10, không phải ở đây (sửa theo `auto-review` F2) | Đạt |
| T8 | = T2 | Đọc `CandidateCosts` đã ghi | `CandidateCosts.MULTI_MONTH = 250000` (đã tính theo hạng `PRIORITY` hiệu lực đúng lúc `asOf`, không phải 500000) | Đạt |

## Unit test (calculator Java + domain Python)

| Mã | Input | Oracle | Lỗi bắt được | Kết quả |
|---|---|---|---|---|
| U1 | `baselineMilli(boardingsCount=1, totalDistanceM=700, baseFareVnd=8000, perKmVnd=850)` | `8.000×1.000 + 700×850 = 8.000.000+595.000=8.595.000` milli → `FareCalculator.toVnd(...) = 8.595đ` — **đúng số đã chốt bắt buộc** | Nhầm thứ tự nhân/cộng, quên nhân 1000 cho `baseFareVnd` | Đạt |
| U2 | `baselineMilli(60, 540000, 8000, 850)` | `939.000.000` milli `= 939.000đ` (khớp T1) | Cộng dồn nhiều tuyến làm tròn từng tuyến thay vì cộng milli trước | Đạt |
| U3 | `scaledCandidateCostVnd(50000, validityDays=1, observationDays=30)`; `(200000,7,30)`; `(500000,30,30)` | `30×50.000=1.500.000`; `5×200.000=1.000.000` (`ceil(30/7)=5`); `1×500.000=500.000` | Dùng `floor` thay `ceil`, quên nhân hệ số | Đạt |
| U4 | `estimatedSaving(400000, 500000)` | `0` (không âm) | Trả số âm | Đạt |
| U5 (Python) | `predict_acceptance_probability(estimated_saving_vnd=0, rides_count=10)` | Nằm trong `[0, 1]` | Model trả xác suất ngoài khoảng (lỗi `predict_proba`) | Đạt |
| U6 (Python) | So `predict_acceptance_probability(saving=1_000_000, rides=30)` với `predict_acceptance_probability(saving=100_000, rides=30)` | Xác suất ở mức tiết kiệm cao hơn **không nhỏ hơn** mức thấp hơn (đơn điệu theo đúng cách sinh dữ liệu train ở `train_recommendation_model.py`) | Model học ngược dấu do lỗi sinh dữ liệu hoặc lỗi tham số | Đạt |
| U7 (Python, `TestClient`, model giả) | `POST /score {estimated_saving_vnd:439000, rides_count:60}` | `200`, `0 <= acceptance_probability <= 1`, `model_code="TICKET_ACCEPT_LOGREG"` | Router trả sai hình dạng hoặc không gọi đúng use case | Đạt |
| U8 (Python) | `POST /score {estimated_saving_vnd:-1, rides_count:10}` | `422` | Thiếu validate `ge=0`, chấp nhận số âm | Đạt |
| U9 (Python) | `POST /score {estimated_saving_vnd:1000.5, rides_count:10}` | `422` (không ép về `1000`) | Thiếu `strict=True`, Pydantic tự ép số thực về nguyên | Đạt |
| U10 (Java, sửa theo `auto-review` F2) | `new HttpRecommendationScoringClient(new RestTemplate(), properties trỏ `http://127.0.0.1:1`, systemLogService chụp log)`, gọi `predictAcceptanceProbability` thật (không fake) | Trả `0.5`, có ít nhất một log `WARN` | Nhánh `catch(RestClientException)` không chạy, không trả `0.5`, hoặc không ghi log cảnh báo khi mất kết nối thật | Đạt |

## Train model (Python, chạy ở bước 3, không phải test nhưng bắt buộc để có số thật cho V21)

Chạy `api/scripts/train_recommendation_model.py`:
1. Sinh N mẫu dữ liệu demo (ví dụ N=2000, seed cố định để tái lập), mỗi mẫu có `(estimated_saving_vnd, rides_count)` ngẫu nhiên trong khoảng hợp lý (0–2.000.000đ, 0–120 lượt/30 ngày) và một nhãn `accepted` sinh từ một hàm logistic đã biết của hai biến đó cộng nhiễu — **ghi rõ trong code và trong mục này đây là dữ liệu demo tự tạo, không phải hành vi người dùng thật**, vì hệ thống chưa có một hàng `ACCEPTED`/`DISMISSED` thật nào.
2. Chia train/test (ví dụ 80/20).
3. Train `LogisticRegression`, đo `accuracy`, `roc_auc` trên tập test.
4. Lưu model (`joblib.dump`) và một tệp số liệu (`ticket_accept_logreg.metrics.json`).
5. Chép đúng các số liệu đó (không bịa) vào `Metrics` của dòng seed trong migration `V21__ai_model_registry.sql`, và vào mục này của `TEST.md` sau khi chạy xong.

**Kết quả chạy thật (điền sau khi chạy ở bước 3):**

| Chỉ số | Giá trị |
|---|---|
| `nSamples` | 2000 |
| `trainAccuracy` | 0.75 |
| `testAccuracy` | 0.775 |
| `testAucRoc` | 0.8467 |
| `trainedAt` | 2026-11-02 |

## Lệnh chạy và kết quả (điền ở bước 4)

| Lệnh | Kết quả |
|---|---|
| `scripts/unipass.sh test TicketRecommendationCalculatorTest` | 4/4 Đạt |
| `scripts/unipass.sh test TicketRecommendationScenarioTest` | 8/8 Đạt |
| `scripts/unipass.sh test` (cả bộ) | 586/586 Đạt (574 trước UNI-37 + 12 ca mới). Một test có từ trước, `SchemaMigrationTest`, cần sửa số migration mong đợi 20→21 (phát hiện lúc chạy cả bộ, không phải lỗi logic — đã sửa, chạy lại Đạt) |
| `cd api && .venv/bin/pytest` | 5/5 Đạt (U5-U9) |
