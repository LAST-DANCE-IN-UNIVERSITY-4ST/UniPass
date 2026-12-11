# Delivery: UNI-99

## Tóm tắt

Kỳ bù trừ tháng nay có khoản trợ giá nhà nước chi trả cho hai nhóm đi miễn vé trên buýt:

- Người miễn theo đối tượng (`FREE_*`): công thức QĐ 3316 mục 3.3, giá vé tháng ưu tiên 250.000, tổng chia về tuyến theo trọng số DTi (Q15: 125.000 mỗi vé, 375.000 tổng, chia 270.732 + 104.268).
- Chuyến buýt Vành đai 1 được miễn (NQ 68/2026 Điều 8 khoản 1): cước 3.000 + 450/km, không làm tròn lên (5.700 + 3.555 = 9.255).

Hai khoản thành dòng `FREE_IMPUTED` và `RING1_SUBSIDY` (nguồn `STATE_SUBSIDY`), vào `SubsidyRevenueVnd` của sao kê và `TotalSubsidyVnd` của kỳ, không vào doanh thu gộp. Kỳ có trợ giá lớn hơn 0 cần thêm Sở Tài chính duyệt (quy tắc đã có). Không thêm endpoint hay màn hình. Module Thu (`FreeTicketSubsidy`) tính, module Chia & Duyệt chỉ đọc danh sách dòng.

## File đã stage

Chạy `git diff --cached --name-status` để xem danh sách đầy đủ. Nhóm chính:

- Migration `V57__free_ticket_subsidy.sql`.
- Code `server/src/main/java/vn/unipass/`: 4 entity, 2 enum/mã lỗi, 5 domain record, 5 repository, 2 calculator, `FreeTicketSubsidy` và `FreeTicketSubsidyImpl`, sửa `SettlementCalculator`, `SettlementCalculation`, `SettlementRunServiceImpl`, `SettlementLineEnricher`, `SettlementLine`, `RevenueClass`, `ErrorCode`.
- Test: `FreeTicketRevenueCalculatorTest`, `Ring1SubsidyCalculatorTest`, `FreeTicketSubsidyScenarioTest`, `SettlementRunSubsidyScenarioTest`; sửa `SettlementCalculatorTest`, `DtiAllocationCalculatorTest`, `ClearingEnumsTest`, `SchemaMigrationTest`.
- Tài liệu: 3 trang `docs/overview/*/tuan-anh/uni-99-doanh-thu-tro-gia.md`, `docs/database/08-revenue-clearing.md`, `00-danh-gia-va-pham-vi.md`, `README.md`, `docs/specs/kien/srs-08-bu-tru.md`, `docs/api/` (sinh lại), cả thư mục `.vibe/UNI-99/`.

Lưu ý: `docs/api/` sinh lại cũng mang các endpoint `dashboard` của `develop` mà `docs/api/` chưa có (diff `do.md`, `openapi.json` lớn hơn phần UNI-99). Phần của UNI-99 chỉ là giá trị `RING1_SUBSIDY` trong `chia-duyet.md`.

## Message commit đề xuất

```
UNI-99: tính doanh thu trợ giá nhà nước cho người đi miễn vé và chuyến buýt Vành đai 1 vào kỳ bù trừ tháng (V57)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

## Chạy và triển khai

Flyway chạy V57 khi khởi động (`POSTGRES_USER`). Không cần bước tay. Kỳ tháng tự tính trợ giá khi bấm tính hoặc tính lại. Tháng có người miễn mà không có người vé tháng sẽ báo `FREE_SUBSIDY_COHORT_EMPTY`.

## Biến môi trường

Không thêm biến mới. Khi chạy test cục bộ cần có `JOURNEY_REAL_RETENTION_MONTHS` và `JOURNEY_RESULT_SIGNING_KEY` (đã có trong `scripts/init-env.mjs`, `.env` cũ có thể thiếu).

## Kết quả test (bước 4)

- Đơn vị: `FreeTicketRevenueCalculatorTest` 5, `Ring1SubsidyCalculatorTest` 3, `DtiAllocationCalculatorTest` 10, `SettlementCalculatorTest` 19, `ClearingEnumsTest` 9: đạt.
- Kịch bản: `FreeTicketSubsidyScenarioTest` 12, `SettlementRunSubsidyScenarioTest` 3, `ClearingSchemaScenarioTest` 74, `SchemaMigrationTest` 30: đạt.
- Hồi quy rộng: 601 test, 7 lỗi ở `Uni95Journey*Test`, chưa kiểm trên `develop` sạch.
- T12 chưa có ca HTTP cho kỳ DAILY (designed, not built).
- Review: `REVIEW.md`, `REVIEW-2.md`. R1–R4 đã trả lời "theo đề xuất" ngày 09/12/2026. Số 270.732 + 104.268 và 124.998 là số học từ quy tắc đã chốt, người vận hành kiểm lại.

## Thay đổi thiết kế cần báo team

Không xóa, đổi tên hay chuyển bảng hoặc cột nào. Chỉ thêm (ghi ở `docs/database/08-revenue-clearing.md` §9, `SPECS.md`, `DELIVERY.md`):

- Bốn bảng mới vào P0 (V57): `tblFreeTicketMonthlyCalc` (thêm 3 cột), `tblFreeTicketAllocationLine`, `tblRing1SubsidyCalc`, `tblRing1SubsidyLine`. Báo Tuấn Anh (chủ bảng).
- `tblSettlementLine`: thêm `RING1_SUBSIDY`, `SourceRing1CalcId`, FK cho `SourceFreeCalcId`, hai CHECK. Báo Kiên (chủ module Chia & Duyệt, đã đồng ý sửa code kỳ bù trừ).
- Báo Bảo: chuyến `WAIVED` của Vành đai 1 do module Đo ghi là nguồn tính trợ giá; không đổi bảng của Đo.
- UP-CLR-18 trong `srs-08-bu-tru.md` đã viết lại.
