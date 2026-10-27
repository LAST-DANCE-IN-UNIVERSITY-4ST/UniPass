# Delivery: UNI-24 — FareQuote và FareWeightRate đọc từ bảng giá

## Tóm tắt

`FareServiceImpl` được viết lại để tính cước vé lượt từ dòng giá `tblFareRule` đang hiệu lực theo ngày, không còn số tiền cứng trong mã.

- **Chọn dòng giá** theo phương thức, cách trả (`ELECTRONIC` hoặc `CASH`), ngày và `Status = ACTIVE`. BRT tra như `BUS`. Không có dòng thì 404 `FARE_RULE_NOT_FOUND`.
- **Công thức số nguyên** trong `FareCalculator`: `fare_milli = giá mở cửa × 1000 + cự ly (m) × giá/km`. Điện tử cắt phần lẻ dưới một đồng (3.555,3 thành 3.555). Tiền mặt làm tròn lên bội 1.000. `HALF_UP` báo lỗi 422 vì tài liệu chưa nêu quy tắc.
- **Số bắt buộc:** metro 0,7 km = 8.595; 12,5 km = 18.625; buýt 1 km tiền mặt = 4.000.
- **`POST /api/v1/fares/quote`** thêm `paymentClass` (bắt buộc) và `onDate` (mặc định hôm nay giờ Việt Nam); phản hồi thêm `fareRuleCode`, `fareRuleId`, `baseFareVnd`, `perKmVnd`, `paymentClass`, `onDate`. Request thiếu `paymentClass` bị 400.
- **`FareService.quoteByFareRuleId`** tính lại đúng giá của một dòng đã lưu (kể cả dòng đã đóng) để chuyến cũ không bị tính lại. **`getFareWeightRate`** trả giá mở cửa và giá/km của một phương thức tại một ngày; điện tử và tiền mặt khác giá thì 409 `FARE_RULE_CONFLICT`. Hai thao tác này chỉ là giao diện Java, không có HTTP.
- **Số thực bị từ chối toàn ứng dụng:** `accept-float-as-int=false` và bộ xử lý `HttpMessageNotReadableException` trả 400 (`1000.5` không còn bị cắt thành `1000`). JSON hỏng cũng thành 400 thay vì 500.
- Xóa `FareConstants`. Không có migration mới.

## Files staged (commit 1: UNI-24)

| File |
|---|
| `server/src/main/java/vn/unipass/entity/FareRule.java` (mới) |
| `server/src/main/java/vn/unipass/repository/FareRuleRepository.java` (mới) |
| `server/src/main/java/vn/unipass/service/calculator/FareCalculator.java` (mới) |
| `server/src/main/java/vn/unipass/enums/PaymentClass.java` (mới) |
| `server/src/main/java/vn/unipass/enums/FareRoundingMode.java` (mới) |
| `server/src/main/java/vn/unipass/dto/response/fare/FareWeightRateResponse.java` (mới) |
| `server/src/main/java/vn/unipass/dto/request/fare/FareQuoteRequest.java` |
| `server/src/main/java/vn/unipass/dto/response/fare/FareQuoteResponse.java` |
| `server/src/main/java/vn/unipass/service/FareService.java` |
| `server/src/main/java/vn/unipass/service/impl/FareServiceImpl.java` |
| `server/src/main/java/vn/unipass/controller/FareController.java` |
| `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| `server/src/main/java/vn/unipass/exception/GlobalExceptionHandler.java` |
| `server/src/main/java/vn/unipass/constant/FareConstants.java` (xóa) |
| `server/src/main/resources/application.properties` |
| `server/src/test/java/vn/unipass/service/calculator/FareCalculatorTest.java` (mới) |
| `server/src/test/java/vn/unipass/fare/FareQuoteScenarioTest.java` (mới) |
| `server/src/test/java/vn/unipass/fare/FareScenarioSupport.java` (mới) |
| `docs/api/openapi.json`, `docs/api/thu.md` |
| `docs/overview/chuong-1-co-so/tuan-anh/uni-24-tinh-cuoc.md` (mới) |
| `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-24-tinh-cuoc.md` (mới) |
| `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-24-tinh-cuoc.md` (mới) |
| `docs/overview/00-muc-luc.md` |
| `.vibe/UNI-24/DELIVERY.md` |

## Không stage ở commit 1

| File | Lý do |
|---|---|
| `.env.example` | Có thay đổi từ trước, không phải của UNI-24 |
| `.mcp.json` | Có từ trước, không phải của UNI-24 |
| `.vibe/UNI-23/PLAN.md`, `SESSION.md`, `SPECS.md`, `TEST.md` | Log của task UNI-23, chưa commit |
| `.vibe/UNI-24/PLAN.md`, `SESSION.md`, `SPECS.md`, `TEST.md` | Log của task, giống cách làm ở UNI-23 |

## Việc thêm ngoài spec theo yêu cầu của người dùng (commit 2, tách riêng)

| File | Việc |
|---|---|
| `scripts/unipass.sh` (mới, có quyền chạy) | Lệnh `unipass`: chạy lại server từ đầu với `.env`, `stop`, `docs`, `test` |
| `scripts/README.md` (mới) | Hướng dẫn 4 script |
| `.claude/skills/unipass-api-docs/SKILL.md` và `.cursor/skills/unipass-api-docs/SKILL.md` | Bước 4: UniBot tự sinh, kiểm và sửa `docs/api` bằng `scripts/unipass.sh docs` |
| `.claude/skills/unibot/SKILL.md` và `.cursor/skills/unibot/SKILL.md` | Phase 4 và Definition of done nhắc lệnh trên |

Lệnh stage và commit cho nhóm này nằm ở mục "Commit message đề xuất".

## Commit message đề xuất

Commit 1 (sau khi kiểm `git diff --cached --stat`):

```
UNI-24: price single rides from tblFareRule by day with FareQuote and FareWeightRate

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

Commit 2 (tách riêng, do bạn chạy):

```
git add scripts/unipass.sh scripts/README.md .claude/skills/unipass-api-docs/SKILL.md .cursor/skills/unipass-api-docs/SKILL.md .claude/skills/unibot/SKILL.md .cursor/skills/unibot/SKILL.md
git commit -m "chore(dev): add unipass script and automatic API docs step in UniBot" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

## Chạy và triển khai

1. Không có migration mới. Cần V18 (UNI-23) đã áp, vì dữ liệu giá lấy từ 4 dòng `tblFareRule` đó.
2. Chạy server: `unipass` (lệnh mới) hoặc `docker compose up -d server`.
3. Kiểm nhanh: `POST /api/v1/fares/quote` với `{"transportMode":"METRO","paymentClass":"ELECTRONIC","distanceMetres":700}` phải trả `fareVnd = 8595`.
4. **Thay đổi phá vỡ nhẹ:** request cũ không có `paymentClass` giờ bị 400. Hiện không thấy frontend hay test nào gọi endpoint này.
5. **Thay đổi toàn ứng dụng:** mọi trường số nguyên trong JSON dạng `x.5` và JSON hỏng giờ trả 400. Báo Kiên và Bảo.

## Biến môi trường (chỉ tên)

Không thêm biến mới. Dùng sẵn: `POSTGRES_*`, `API_BASE_PATH`, `SERVER_PORT`. Script `unipass.sh` còn đọc tùy chọn `UNIPASS_PORT`, `UNIPASS_DOCS_PORT`.

## Kết quả test (bước 4)

Người dùng chạy cả bộ test ngày 27/10/2026 14:34: **168 test, 0 lỗi, `BUILD SUCCESS`**. `FareCalculatorTest` 8/8 (U1 đến U8), `FareQuoteScenarioTest` 24/24 (T1 đến T17), test cũ của UNI-13 đạt. T18 (không còn số tiền cứng) đạt bằng review tĩnh. `docs/api` xuất lại từ server chạy code mới, `export-openapi.mjs --check` báo "up to date". Review: `KHỚP SPEC`.

## Còn mở

- Ngày hiệu lực giá vé thời gian (UNI-23) lệch giữa QĐ 3316 và thông báo Sở Xây dựng.
- Giá buýt cũ (QĐ 5290) chưa nạp: ngày trước 27/06/2025 trả 404.
- Chưa có chức năng quản trị để thêm dòng giá mới và đóng dòng cũ trong một giao dịch (Q7 chọn không làm).
- Phần Wallet trong `docs/api/thu.md` mất phản hồi 200 vì cùng lỗi chú thích `@ApiResponses`. Có sẵn từ trước, ngoài task này.
