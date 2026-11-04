Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-37
Nguồn tham chiếu: `.vibe/UNI-37/SPECS.md` §6, `PLAN.md`, `TEST.md`

# Chương 3 — Cài đặt và thử nghiệm gợi ý gói vé rẻ hơn

## 3.1. Kiến trúc

### 3.1.1. Website

Spec không nêu phần này. Task này chỉ có backend (Spring Boot) và một service AI (FastAPI).

### 3.1.2. Backend

Spring Boot 3.4, Java 21. Không controller mới (không có API đọc ở T15). `TicketRecommendationServiceImpl` gọi trực tiếp giữa bean, như `TicketLifecycle`/`PassAllocationService`. Rule thuần ở `service.calculator.TicketRecommendationCalculator` (chọn gói, tính tiết kiệm); Baseline cộng dồn tái dùng `DtiAllocationCalculator.weightMilli` thay vì một bản sao công thức thứ hai (auto-review vòng 1 F1).

**Ngoại lệ ADR-0003:** một service FastAPI riêng (`api/`), container `ai` trong Docker Compose, chỉ huấn luyện/phục vụ xác suất chấp nhận. Chi tiết đầy đủ, sơ đồ luồng: `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md`.

### 3.1.3. PostgreSQL

PostgreSQL 16. Một migration mới (`V21__ai_model_registry.sql`): bảng `tblAiModelRegistry`, FK thật từ `tblTicketRecommendation.ModelId` (V12 tạo cột không FK, giờ có FK).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo

Hai entity mới (`TicketRecommendation`, `AiModelRegistry`), một enum (`TicketRecommendationStatus`), một calculator thuần, một interface+impl gọi FastAPI (`RecommendationScoringClient`/`HttpRecommendationScoringClient`, timeout cấu hình, lỗi mạng rơi về 0.5, không chặn ghi). `RideQuery` (Bảo) thêm một chữ ký (`ridesOfAccountInWindow`), `NotConnectedRideQuery` cập nhật theo.

### 3.2.2. Các API

Không có endpoint Spring Boot mới. FastAPI có một endpoint nội bộ `POST /score`, tự có Swagger riêng tại chính service đó — không xuất vào `docs/api/` (đó chỉ cho Spring Boot).

### 3.2.3. Cơ sở dữ liệu và kết nối

`generateRecommendation` không bọc `@Transactional` toàn hàm: các bước đọc và lời gọi HTTP tới FastAPI nằm ngoài giao dịch, chỉ bước ghi `TicketRecommendationRepository.save` cuối cùng giữ giao dịch riêng của Spring Data — tránh giữ connection DB trong lúc chờ mạng (auto-review vòng 1 F3). Không UPDATE bảng tiền nào. FastAPI không có kết nối Postgres (không có biến `POSTGRES_*` trong service `ai` của Docker Compose) — cách ly vật lý, không chỉ cách ly bằng code.

## 3.3. Cài đặt phía client

Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, Python 3.12, PostgreSQL 16 (Docker). Module Đo (`RideQuery`) chưa có mã thật — test dùng `FakeRideQuery`. Lệnh: `scripts/unipass.sh test` (Spring Boot), `cd api && .venv/bin/pytest` (FastAPI).

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Rule chọn gói | T1, T2 | Lịch sử đắt hơn `MULTI_MONTH` → đúng 1 gợi ý; đúng giá theo hạng (phổ thông/ưu tiên) | Đạt |
| Biên "rẻ hơn" | T3, T4 | Bằng giá gói → không ghi; rẻ hơn mọi gói → không ghi | Đạt |
| An toàn tiền | T5 | Không đổi số dư, không dòng sổ mới (UP-AI-04) | Đạt |
| Model có FK thật | T6 | `ModelId` trỏ đúng dòng `ACTIVE` của `tblAiModelRegistry` | Đạt |
| AI lỗi không chặn ghi | T7 | `FakeRecommendationScoringClient` trả 0,5 ở tầng scenario (không mô phỏng lỗi mạng thật) → vẫn ghi đúng 1 dòng; nhánh lỗi mạng thật (`RestClientException` → 0,5 → log `WARN`) kiểm riêng ở U10 (sửa theo `auto-review` F2) | Đạt |
| Giá đúng hạng tại `asOf` | T8 | `CandidateCosts` theo hạng ưu tiên còn hiệu lực | Đạt |

**Hàng kiểm thử đơn vị (10 ca, U1-U4 calculator Java + U5-U9 domain/HTTP Python + U10 `HttpRecommendationScoringClient` Java):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | Baseline (`DtiAllocationCalculator.weightMilli`, tái dùng cho T15) tái lập đúng số đã chốt 8.595đ | Đạt |
| U2 | Baseline nhiều tuyến, không mất tiền do làm tròn từng tuyến | Đạt |
| U3 | `scaledCandidateCostVnd` nhân đúng `ceil(30/ValidityDays)` | Đạt |
| U4 | `estimatedSaving` không âm | Đạt |
| U5, U6 | Model Python: xác suất trong `[0,1]`, đơn điệu theo tiết kiệm | Đạt |
| U7-U9 | `POST /score`: hình dạng đúng, từ chối số âm, từ chối số thực không ép kiểu | Đạt |
| U10 | `HttpRecommendationScoringClient` thật (không fake), nối tới cổng không ai lắng nghe → trả 0,5, có log `WARN` (thêm theo `auto-review` F2) | Đạt |

Chạy riêng: `TicketRecommendationCalculatorTest` 4/4, `TicketRecommendationScenarioTest` 8/8, `HttpRecommendationScoringClientTest` 1/1. Cả bộ Spring Boot: **587/587 Đạt** (574 trước UNI-37 + 13 ca mới: 4 calculator + 8 scenario + 1 `HttpRecommendationScoringClientTest`; một test có từ trước, `SchemaMigrationTest`, cập nhật số migration mong đợi 20→21, không phải lỗi logic). `api/`: **5/5 Đạt**.

### Train model (số liệu thật, không bịa)

Chạy `api/scripts/train_recommendation_model.py` (dữ liệu demo tự sinh, neo vào chính sách giá/vé UniPass — không phải hành vi khách thật, xem `uni-37-model-goi-y-mo-ta-ky-thuat.md` §3): `nSamples=2000, trainAccuracy=0,75, testAccuracy=0,775, testAucRoc=0,8467`. Đã thử và loại hai bộ dữ liệu công khai thật (UCI Bank Marketing, UCI In-Vehicle Coupon Recommendation) trước khi chọn dữ liệu mô phỏng — chi tiết số đo thật và lý do loại: `uni-37-model-goi-y-mo-ta-ky-thuat.md §2`.

**Đối chiếu spec** (chép từ `SPECS.md` §6). Kết luận: `KHỚP SPEC` (sau khi sửa F1 Blocker, F2 Major, F3/F4/F5/F6 Minor và ghi nhận câu trả lời cho câu hỏi CRITICAL R1 (consent), theo `auto-review` vòng 1; xem `.vibe/UNI-37/REVIEW.md`). Cả bộ Spring Boot 587/587, `api/` 5/5; số liệu train thật `testAccuracy=0,775`, `testAucRoc=0,8467`.
