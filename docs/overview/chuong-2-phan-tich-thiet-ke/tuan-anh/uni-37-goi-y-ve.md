Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-37
Nguồn tham chiếu: `.vibe/UNI-37/SPECS.md`, `PLAN.md`

# Chương 2 — Phân tích và thiết kế gợi ý gói vé rẻ hơn

## 2.1. Yêu cầu chức năng

Một job gọi tay (không `@Scheduled`): `generateRecommendation(transitAccountId, passengerId, asOf)`. Đọc lịch sử chuyến 30 ngày qua `RideQuery` (giao diện của Bảo, chữ ký mới `ridesOfAccountInWindow` thêm ở task này), tính Baseline, so với ba gói đang bán, ghi một gợi ý nếu có gói rẻ hơn thật (UP-AI-02).

## 2.2. Yêu cầu nghiệp vụ

- Baseline tính lại bằng `FareQuote` (không lấy `tblRide.FareAmountVnd`, luôn 0 với vé thời gian).
- Giá mỗi gói lấy qua `TicketPriceService`, nhân với số lần cần mua để phủ hết 30 ngày (`ceil(30/ValidityDays)`) — so "táo với táo" giữa ba gói có hạn dùng khác nhau (1/7/30 ngày).
- `EstimatedSavingVnd = Baseline − giá gói rẻ nhất đã nhân hệ số`, không âm.
- Không ghi gì khi không có gói nào rẻ hơn thật (không phải "rẻ hơn hoặc bằng").
- Một model xác suất (logistic regression, FastAPI) chỉ ghi vào `Explanation` để tham khảo — không ảnh hưởng việc có ghi gợi ý hay số tiền (UP-AI-04).
- Không có khóa ngoại từ bảng tiền sang `tblTicketRecommendation` (UP-AI-05) — `ModelId` trỏ `tblAiModelRegistry`, không trỏ tiền.

## 2.3. Phân tích

### 2.3.1. Tĩnh

Ba lớp mới: `TicketRecommendation`, `AiModelRegistry` (entity); `TicketRecommendationService` dùng bốn giao diện đọc — `RideQuery` (Bảo), `FareService`, `TicketPriceService`, `TicketProductRepository` (Tuấn Anh) — và một giao diện ghi — `TicketRecommendationRepository`.

### 2.3.2. Động

```text
generateRecommendation(account, passenger, asOf)
  → RideQuery.ridesOfAccountInWindow        (Đo, hoặc FakeRideQuery khi test)
  → FareService.calculateFare × số tuyến    (giá mỗi tuyến)
  → DtiAllocationCalculator.weightMilli × số tuyến (cộng dồn Baseline milli-VND; cùng công thức với PassAllocationService, không có bản sao thứ hai — auto-review vòng 1 F1)
  → TicketPriceService.getTimePassPrice × 3 (Baseline so với 3 gói đã nhân hệ số)
  → TicketRecommendationCalculator          (rule tất định, chọn gói rẻ nhất, tính tiết kiệm)
  → RecommendationScoringClient.predictAcceptanceProbability  (HTTP, FastAPI, chỉ để tham khảo)
  → TicketRecommendationRepository.save     (chỉ khi tiết kiệm > 0)
```

Sơ đồ tuần tự đầy đủ từ lúc train model đến lúc ghi một gợi ý: `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md` §5.

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

`TicketRecommendationServiceImpl` (orchestration; không có `@Transactional` bọc toàn hàm — lời gọi HTTP tới FastAPI nằm giữa các bước đọc, bọc cả hàm sẽ giữ connection DB trong lúc chờ mạng, auto-review vòng 1 F3) → `DtiAllocationCalculator.weightMilli` (tái dùng, không lặp công thức — F1) cho phần cộng Baseline; `TicketRecommendationCalculator` (`service.calculator`, thuần, không Spring) cho phần chọn gói rẻ nhất và tính tiết kiệm; `HttpRecommendationScoringClient` (gọi HTTP, có timeout và fallback 0.5 khi lỗi) cho phần model. Chỉ bước ghi `TicketRecommendationRepository.save` ở cuối giữ giao dịch của riêng nó (mặc định Spring Data).

### 2.4.2. Lược đồ CSDL

`tblTicketRecommendation` (đã có từ V12, UP-AI-01) nay có FK thật `ModelId → tblAiModelRegistry` (bảng mới, migration `V21`, cột đúng `docs/database/10-ai.md §4.1`). Không sửa, không xóa cột nào đã có.
