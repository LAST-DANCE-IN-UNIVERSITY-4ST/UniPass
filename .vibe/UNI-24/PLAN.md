# Plan: UNI-24 — FareQuote và FareWeightRate đọc từ bảng giá

Status: `APPROVED` (A1 = (a), 27/10/2026)
Spec: `.vibe/UNI-24/SPECS.md` (APPROVED 27/10/2026)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Một công thức, một backend. Không migration, không thư viện mới.

## 1. Files

| # | File | Làm gì | Spec |
|---|---|---|---|
| F1 | `server/src/main/java/vn/unipass/entity/FareRule.java` (mới) | Entity chỉ đọc cho `tblFareRule`. Không ánh xạ cột `ValidDuring` (kiểu `daterange`, tránh thêm thư viện); lọc ngày làm trong SQL | 1.1, 1.2, §3 |
| F2 | `server/src/main/java/vn/unipass/repository/FareRuleRepository.java` (mới) | Truy vấn native: dòng ACTIVE theo mã phương thức, cách trả, ngày (`ValidDuring @> :onDate`); tra theo `FareRuleId` | 1.2, 1.8, 1.9 |
| F3 | `server/src/main/java/vn/unipass/enums/PaymentClass.java` (mới) | `ELECTRONIC`, `CASH` | 1.2, Q1 |
| F4 | `server/src/main/java/vn/unipass/enums/FareRoundingMode.java` (mới) | `NONE`, `HALF_UP`, `CEIL` (đúng CHECK của `V06`) | 1.4 |
| F5 | `server/src/main/java/vn/unipass/service/calculator/FareCalculator.java` (mới) | Hàm thuần, không Spring: `fare_milli = base×1000 + metres×perKm`; `toVnd(milli, mode, unit)`. Số `long`, `Math.multiplyExact`/`addExact`. NONE cắt phần lẻ (Q5 a). CEIL làm tròn lên bội của đơn vị. HALF_UP: xem A1 | 1.4, 1.5, 1.10, 1.11 |
| F6 | `server/src/main/java/vn/unipass/service/FareService.java` (sửa) | `calculateFare(FareQuoteRequest)`; thêm `quoteByFareRuleId(Integer fareRuleId, Integer distanceMetres)`; thêm `getFareWeightRate(TransportMode, LocalDate)` | 1.3, 1.7, 1.9 |
| F7 | `server/src/main/java/vn/unipass/service/impl/FareServiceImpl.java` (viết lại) | Tra dòng giá, gọi `FareCalculator`, dựng response; `BRT` tra như `BUS`; thiếu dòng thì `FARE_RULE_NOT_FOUND`. Ngày mặc định = hôm nay giờ Việt Nam (`Clock` bean có sẵn, `Asia/Ho_Chi_Minh`) | 1.2 đến 1.9, Q8 |
| F8 | `server/src/main/java/vn/unipass/dto/request/fare/FareQuoteRequest.java` (sửa) | Thêm `paymentClass` (bắt buộc), `onDate` (không bắt buộc) | Q1 |
| F9 | `server/src/main/java/vn/unipass/dto/response/fare/FareQuoteResponse.java` (sửa) | Thêm `fareRuleCode`, `fareRuleId`, `baseFareVnd`, `perKmVnd`, `paymentClass`, `onDate`. Giữ `formulaDescription` (sinh từ dòng giá) | Q2 |
| F10 | `server/src/main/java/vn/unipass/dto/response/fare/FareWeightRateResponse.java` (mới) | `transportMode`, `onDate`, `baseFareVnd`, `perKmVnd` | 1.7, Q6 |
| F11 | `server/src/main/java/vn/unipass/exception/ErrorCode.java` (sửa) | Thêm `FARE_RULE_NOT_FOUND` (404), `FARE_RULE_CONFLICT` (409), tùy A1 thêm `FARE_ROUNDING_UNSUPPORTED` (422) | 1.2, Q4, Q6 |
| F12 | `server/src/main/java/vn/unipass/controller/FareController.java` (sửa) | Chỉ chú thích OpenAPI: thêm 404 và 400, mô tả `paymentClass`, `onDate` (`unipass-api-docs`). Không thêm endpoint | Q1 |
| F13 | `server/src/main/java/vn/unipass/constant/FareConstants.java` (xóa) | Bỏ mọi hằng số tiền (Q9). Người dùng đã xác nhận xóa (27/10/2026) | 1.1, Q9 |
| F14 | `server/src/main/resources/application.properties` (sửa) | `spring.jackson.deserialization.accept-float-as-int=false`: cự ly kiểu `1000.5` bị từ chối thay vì bị cắt thành `1000` | 1.10 |
| F17 | `server/src/main/java/vn/unipass/exception/GlobalExceptionHandler.java` (sửa, thêm theo trả lời của người dùng) | Thêm handler `HttpMessageNotReadableException` trả 400 `INVALID_KEY`, để JSON hỏng hoặc số thực `1000.5` là 400 chứ không phải 500 | 1.10, D6 |
| F18 | `scripts/unipass.sh` (mới, theo yêu cầu của người dùng 27/10/2026) | Lệnh dev một dòng: chạy lại server từ đầu với `.env`, `stop`, `docs` (sinh và kiểm `docs/api` bằng server tạm), `test` | ngoài spec |
| F19 | `.claude/skills/unipass-api-docs/SKILL.md` và `.cursor/skills/unipass-api-docs/SKILL.md` (sửa Step 4) | UniBot chạy `scripts/unipass.sh docs`, đọc diff, sửa chú thích, chạy lại đến khi `--check` đạt | ngoài spec |
| F20 | `.claude/skills/unibot/SKILL.md` và `.cursor/skills/unibot/SKILL.md` (sửa) | Phase 4 và Definition of done nhắc lệnh trên | ngoài spec |
| F21 | `scripts/README.md` (mới, theo yêu cầu của người dùng 27/10/2026) | Hướng dẫn chạy 4 script: mục đích, tham số, đầu vào, xử lý, đầu ra, sự cố thường gặp | ngoài spec |
| F15 | `docs/api/thu.md` (xuất lại) | Xuất OpenAPI ở bước 4 bằng `scripts/export-openapi.mjs`, cần server chạy | `unipass-api-docs` |
| F16 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-24-tinh-cuoc.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |

Không đụng: migration (V01 đến V18 giữ nguyên), `tblRide` và module Đo, ví và hold/release, DTi allocation, giá vé thời gian.

## 2. Thiết kế

`FareServiceImpl.calculateFare(request)`:
1. `onDate = request.onDate` nếu có, nếu không thì `LocalDate.now(clock.withZone(Asia/Ho_Chi_Minh))`.
2. `modeCode = BUS` nếu phương thức là `BUS` hoặc `BRT`; `METRO` nếu `METRO`.
3. Tra `FareRuleRepository` theo (`modeCode`, `paymentClass`, `onDate`). Không có thì ném `AppException(FARE_RULE_NOT_FOUND)`.
4. `milli = FareCalculator.fareMilli(base, perKm, metres)`; `vnd = FareCalculator.toVnd(milli, roundingMode, roundingUnit)`.
5. Ghi một dòng `tblSystemLog` (như mã hiện có) và trả response.

`quoteByFareRuleId`: tra theo `FareRuleId` (dòng ACTIVE hoặc RETIRED, không DRAFT), bỏ qua ngày, tính cùng công thức. Không có dòng thì `FARE_RULE_NOT_FOUND`.

`getFareWeightRate(mode, onDate)`: tra dòng `ELECTRONIC` và `CASH`; thiếu một trong hai thì `FARE_RULE_NOT_FOUND`; hai dòng khác giá mở cửa hoặc giá/km thì `FARE_RULE_CONFLICT`; bằng nhau thì trả giá chung (Q6 c).

Truy vấn native (tên cột theo `V06`, chưa đổi snake_case):
```
select r.* from tblFareRule r join tblTransportMode m on m.ModeId = r.ModeId
where m.ModeCode = :modeCode and r.PaymentClass = :paymentClass
  and r.Status = 'ACTIVE' and r.ValidDuring @> cast(:onDate as date)
```
`EX_tblFareRule_Active` bảo đảm không quá một dòng.

## 3. Quyết định thiết kế đã chọn (không phải số tiền; bạn có thể bác ở `approve 4`)

| # | Quyết định | Lý do |
|---|---|---|
| D1 | `quoteByFareRuleId` và `getFareWeightRate` chỉ là giao diện Java (03 dòng 28, 29: Bảo và phân bổ DTi gọi trực tiếp), không có HTTP | Spec không nêu endpoint |
| D2 | `quoteByFareRuleId` chấp nhận dòng `ACTIVE` và `RETIRED`, từ chối `DRAFT` | Cần tính lại chuyến cũ (Q7 ii); `DRAFT` chưa có hiệu lực |
| D3 | Thiếu một trong hai dòng ELECTRONIC/CASH khi lấy `FareWeightRate` thì `FARE_RULE_NOT_FOUND` | Q6 (c) im lặng; chọn bên an toàn, không đoán giá |
| D4 | `FARE_RULE_CONFLICT` trả HTTP 409; thông báo tiếng Việt như các mã lỗi khác | Dữ liệu giá mâu thuẫn |
| D5 | `onDate` thiếu thì dùng ngày hôm nay theo giờ Việt Nam, qua `Clock` có sẵn | Q1 (a); kiểm bằng test cố định đồng hồ lúc 00:30 giờ Việt Nam |
| D6 | F14 áp cho toàn ứng dụng: mọi số nguyên trong JSON dạng `x.5` bị 400 | CLAUDE.md: "building from a float fails, it does not round". Task của Kiên và Bảo cũng bị ảnh hưởng, nên bước 4 chạy cả bộ test cũ |

## 4. Test

| Việc | Giá trị |
|---|---|
| Scenario | `server/src/test/java/vn/unipass/fare/FareQuoteScenarioTest.java` và `FareScenarioSupport.java` (mới): toàn ứng dụng trên PostgreSQL thật, database `unipass_fare_test`, `MockMvc`, `Clock` cố định. Ca T1 đến T18 trong `TEST.md` |
| Unit | `server/src/test/java/vn/unipass/service/calculator/FareCalculatorTest.java` (mới), hàng U1 đến U7 |
| Điều kiện chạy | `POSTGRES_*` trong môi trường (nạp từ `.env` do bạn chạy); Postgres UniPass ở cổng 5435 trên máy bạn |
| Lệnh (từ `server/`) | Maven wrapper lọc theo hai lớp `FareCalculatorTest` và `FareQuoteScenarioTest`; sau đó chạy cả bộ test để chắc không làm hỏng test cũ. Lệnh đầy đủ ghi vào `TEST.md` ở bước 4 |

Số tiền bắt buộc 8.595, 18.625, 4.000 nằm ở U1 đến U3 và T1 đến T3. Ca phân bổ 216.585 + 83.415 và hold/release thuộc task khác.

## 5. API docs (`unipass-api-docs`)

Đổi `POST /api/v1/fares/quote`: request thêm `paymentClass`, `onDate`; response thêm 6 trường; thêm 404. Bước 3 chú thích tiếng Anh; bước 4 xuất lại `docs/api/thu.md`, rồi kiểm bằng `--check`. Cần server chạy ở `localhost:8080` với `POSTGRES_*`; nếu thiếu, UniBot báo lệnh để bạn chạy.

## 6. Overview (sau khi test đạt)

| File | Nội dung |
|---|---|
| chương 1 | Căn cứ: công thức giá, QĐ 3316, vì sao đọc giá từ bảng |
| chương 2 | Thiết kế: chọn dòng giá theo ngày, công thức số nguyên, BRT như buýt, lỗi |
| chương 3 | Cài đặt: các lớp, endpoint, ca test và kết quả |
| `00-muc-luc.md` | Thêm một dòng |

`docs/report/` không cập nhật; chờ bạn chạy `unipass-gen-docs`.

## 7. Review (`unipass-review`)

Hạng mục CRITICAL phải có Answer: làm tròn (Q5 a), không dòng giá (Q4), đổi giá không tính lại chuyến cũ (Q7), cắt số thực (D6). Kiểm tĩnh: không còn số `3000`, `450`, `8000`, `850` trong `server/src/main`; không dùng `double`, `float`, `BigDecimal` cho tiền.

## 8. Câu hỏi còn mở

| Id | Mức | Câu hỏi | Mặc định đề xuất |
|---|---|---|---|
| A1 | CRITICAL (làm tròn tiền) | `V06` cho phép `RoundingMode = HALF_UP` nhưng không dòng seed nào dùng, và 04 §4.2, 07 §C chỉ ghi `round_by(...)` không nói quy tắc. **(a)** `FareCalculator` chỉ hỗ trợ `NONE` và `CEIL` (hai chế độ có nguồn: UP-FARE-03, Q5); gặp `HALF_UP` thì ném `FARE_ROUNDING_UNSUPPORTED` (HTTP 422), không đoán. **(b)** Hỗ trợ `HALF_UP` theo nghĩa thông thường: làm tròn gần nhất đến bội của đơn vị, đúng nửa thì lên. Chọn (a) hay (b)? | (a) |

## 9. Rủi ro

| Rủi ro | Cách xử lý |
|---|---|
| Hibernate `ddl-auto=validate` kiểm cột của entity `FareRule` (bỏ `ValidDuring`) | Chỉ cột có trong entity được kiểm; native query chọn `r.*` nên cột thừa bị bỏ qua. Ca T1 đến T3 chạy toàn ứng dụng nên bắt lỗi này |
| Request cũ không có `paymentClass` bị 400 (Q1 a) | Đã chốt Q1; chú thích OpenAPI và `docs/api/thu.md` ghi rõ. Nếu frontend cũ gọi endpoint này, cần báo |
| F14 đổi hành vi cho mọi endpoint | Chạy cả bộ test cũ ở bước 4 |
