# REVIEW-2 (vòng 2, auto-review-round2): UNI-37 — Gợi ý gói vé rẻ hơn + model xác suất chấp nhận

Đã đọc lại từ đầu (không tin kết luận vòng 1, tự kiểm): `.vibe/UNI-37/SPECS.md`, `PLAN.md`, `TEST.md`, ba trang `docs/overview/chuong-{1,2,3}-.../tuan-anh/uni-37-goi-y-ve.md`, `REVIEW.md` (vòng 1, gồm mục "Cập nhật docs"), cùng mã nguồn và test `PLAN.md` nêu (`TicketRecommendationServiceImpl.java`, `TicketRecommendationCalculator.java`, `DtiAllocationCalculator.java`, `HttpRecommendationScoringClientTest.java`, `TicketRecommendationScenarioTest.java`, `api/pyproject.toml`), `docs/specs/architecture/02-cong-nghe-va-demo.md`, `docs/database/00-danh-gia-va-pham-vi.md`.

## Tổng điểm: 3/3

## 1. Mỗi Blocker/Major của REVIEW.md đã sửa trong mã/docs hoặc có câu trả lời ghi nhận — **Đạt**

- F1 (Blocker, trùng công thức): đã xoá `baselineMilli`, `TicketRecommendationServiceImpl.java:144-146` gọi `DtiAllocationCalculator.weightMilli(...)`; `TicketRecommendationCalculator.java:8-10` ghi rõ "The single-ride cost formula is NOT repeated here". Docs cập nhật khớp: `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-37-goi-y-ve.md:34,47`.
- F2 (Major, T7 không kiểm nhánh lỗi mạng thật): test mới `server/src/test/java/vn/unipass/service/impl/HttpRecommendationScoringClientTest.java:18-37` dựng `RestTemplate` thật trỏ `http://127.0.0.1:1`, không fake, xác nhận trả `0.5` và có log `WARN` — đúng nhánh `catch(RestClientException)` mà F2 nói chưa được kiểm.
- F3 (Minor, HTTP trong transaction): `TicketRecommendationServiceImpl.java:71-73` không còn `@Transactional` bọc toàn hàm `generateRecommendation`, có comment giải thích lý do (tránh giữ connection DB khi chờ FastAPI).
- F4 (Minor, mâu thuẫn docs): `docs/specs/architecture/02-cong-nghe-va-demo.md:103` đã có "(trừ ngoại lệ hẹp ở §2...)" khớp với §2.
- F5 (Minor, PLAN ghi sai loại bean): `PLAN.md:37` hiện ghi đúng "bean `RestTemplate`" (không còn `RestClient`).
- F6 (Minor, packaging rủi ro): `api/pyproject.toml:28` `include = ["app*", "application*", "domain*"]` — đã thêm tường minh.
- R1 (CRITICAL, consent): `SPECS.md:47` dòng "R1" có Trả lời ghi nhận ("Demo coi mọi tài khoản đã có consent `AI_PERSONALIZATION` (02/11/2026)").

## 2. Mỗi câu hành vi của SPECS.md truy được tới mã và một dòng TEST.md đạt — **Đạt**

- Kiểm từng câu §2: (1) `ridesOfAccountInWindow` gọi tại `TicketRecommendationServiceImpl.java:80`, không `@Scheduled`/trực tiếp `tblRide` nào — khớp T1-T8; (2) Baseline qua `fareService.calculateFare` (`:138-143`) không đọc `FareAmountVnd`; (3) `ticketPriceService.getTimePassPrice(...)` tại `:160`; (5)/(5a) `estimatedSaving <= 0` → `Optional.empty()` (`:87-91`, khớp T3/T4), `scaledCandidateCostVnd` (`TicketRecommendationCalculator.java:18-24`, khớp U3); (6) không có lệnh ghi nào vào `tblAccountBalance`/`tblLedgerEntry` trong toàn file — khớp T5; (8) `.status(TicketRecommendationStatus.ACTIVE)` (`:113`); (9) không `@Scheduled` (đã grep, không có kết quả); (10)-(13) `AiModelRegistry`/`AiModelRegistryRepository`/FastAPI `api/` tồn tại đúng vai trò.
- `TicketRecommendationScenarioTest.java` có đủ 8 hàm `t1_`...`t8_` khớp tên và số ca T1-T8 của `TEST.md`; không có khoảng trống hành vi nào thiếu dòng test.

## 3. docs/overview/, SPECS.md §6, docs/api/ khớp mã hiện tại — **Đạt**

- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-37-goi-y-ve.md:68` ghi "587/587 Đạt" khớp `SPECS.md:59`.
- `docs/database/00-danh-gia-va-pham-vi.md:48,51` đã thêm `tblAiModelRegistry`, đếm 47 bảng — khớp SPECS §4 cuối (Q4/Q7).
- `docs/api/` (`openapi.json`, `thu.md`, `chia-duyet.md`) không có mục "recommendation" nào, khớp vì T15 không thêm controller/endpoint (`PLAN.md:47`: "Không có endpoint Spring Boot mới") — đã xác nhận không có `controller/*Recommendation*` trong mã.

## 4. Phát hiện mới (round 1 bỏ sót)

Không có phát hiện mới ở mức `Mã` hoặc `Tài liệu` — mọi điểm kiểm lại (Blocker/Major/Minor của vòng 1, trace hành vi, khớp docs) đều đạt khi đọc trực tiếp mã và tài liệu hiện tại, không chỉ tin vào bảng "Cập nhật docs" của `REVIEW.md`.

## Câu hỏi cho người

Không có câu hỏi CRITICAL nào còn mở. R1 đã có Trả lời ghi trong `SPECS.md`.
