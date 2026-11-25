# Evidence ledger: 2.2.5 Mô tả Use case, UC-THU-01 Tính giá vé lượt

Code authority: HEAD 107dd9a on feat/UNI-96. `origin/develop` is 3 commits ahead but changes no server code (`git diff HEAD origin/develop -- server` is empty). Labels in the draft: Hình 2.3 and Bảng 2.7 (2.2 and 2.6 are the login use case, Kiên). Working file, not sent to the Doc.
Code trace (`code-trace.mjs`): `FareController` (AnhNT9 with kienpt, last 471dbdc, 27/10/2026), `FareServiceImpl` (last 7c8bb85, 02/11/2026, mapper change only), `FareCalculator` (AnhNT9, 471dbdc). Owner per `00-phan-cong.md`: Tuấn Anh (Thu); git author AnhNT9 is the account that committed it.

## References used in the draft

| n | Name as it will appear in the reference list |
|---|---|
| [1] | Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, yêu cầu UP-FARE-01 đến UP-FARE-04 (`docs/specs/tuan-anh/srs-04-gia.md`). Trạng thái: DRAFT, phiên bản 0.1 |
| [2] | Mã nguồn hệ thống UniPass, kho mã nguồn của nhóm, phần tính giá vé lượt, phiên bản 107dd9a |
| [3] | Mã kiểm thử tự động của hệ thống UniPass, bộ kiểm thử công thức giá vé, phiên bản 107dd9a (chưa chạy lại) |

## Claims (all Implemented claims read from the code body at 107dd9a)

| ID | Claim | Source | Status |
|---|---|---|---|
| C-01 | Hỏi gồm phương thức, cách trả, cự ly, ngày; trả số tiền, mã quy tắc, giá mở cửa, giá một km | `FareQuoteRequest`, `FareServiceImpl.calculateFare`, srs-04 UP-FARE-01 | Required (SRS DRAFT), Implemented |
| C-02 | Cự ly là số nguyên >= 0; thiếu trường bị từ chối | `FareQuoteRequest` (`@NotNull`, `@PositiveOrZero`) | Implemented; test scenario `FareQuoteScenarioTest` present, not re-run |
| C-03 | Cự ly thập phân (1000.5) bị từ chối, không cắt | `application.properties` `accept-float-as-int=false`; `FareQuoteScenarioTest` T12c | Implemented; test present, not re-run |
| C-04 | Không gửi ngày thì lấy hôm nay theo giờ Việt Nam | `FareServiceImpl.resolveDate` | Implemented |
| C-05 | Xe BRT tính như xe buýt | `FareServiceImpl.requireActiveRule` | Implemented |
| C-06 | Không có quy tắc đang áp dụng: báo không có, không trả 0 hay giá mặc định | `requireActiveRule` throws FARE_RULE_NOT_FOUND | Implemented; test present |
| C-07 | Giá mở cửa + cự ly × giá/km; điện tử không làm tròn, tiền mặt làm tròn lên nghìn | `FareCalculator`, srs-04 UP-FARE-03, `CLAUDE.md` | Required, Implemented; `FareCalculatorTest` u1 to u6 present, not re-run |
| C-08 | 8.595 / 18.625 / 4.000 | srs-04 UP-FARE-04, `CLAUDE.md`; `FareCalculatorTest` u1, u2, u3 assert them | Required; test present, not re-run |
| C-09 | Hệ thống chuyến đi và gợi ý hành trình gọi tính giá trong nội bộ | callers: `TapServiceImpl`, `RideWalletServiceImpl`, `JourneyRecommendationServiceImpl` | Implemented |
| C-10 | Chọn quy tắc theo ngày được dùng chung với tra giá một km (chia doanh thu); công thức được dùng chung khi tính lại theo quy tắc đã lưu | `getFareWeightRate`, `quoteByFareRuleId` in `FareServiceImpl` | Implemented |
| C-11 | Chức năng chỉ đọc bảng giá, không ghi ví | `@Transactional(readOnly = true)` | Implemented |
| C-12 | Cổng báo giá công khai, không cần đăng nhập | `SecurityConfig` danh sách công khai có `/fares/**` | Implemented; không có ca kiểm thử riêng. Không đưa vào văn bản |

## Open points for the human (not in the draft)

- Bản SRS giá vé còn DRAFT (v0.1). Báo cáo vẫn dùng nó cho phần Required.
- Màn hình hành khách (web) không gọi cổng báo giá trực tiếp (không thấy `/fares/quote` trong `frontend` và `mobile`), nên "hành khách" đã bị bỏ khỏi tác nhân. Bản cũ ghi hành khách xem giá là sai theo mã.
- Các ca kiểm thử đã tồn tại ở HEAD nhưng chưa chạy lại trong phiên này. Muốn viết "đã đạt" cần chạy bộ kiểm thử ở commit mới nhất (sau khi bạn duyệt bước kiểm thử).
- Dòng nhật ký vận hành: mã ghi một dòng cho mỗi lần tính giá. Không đưa vào bảng (quy tắc hậu điều kiện: một câu, kết quả tác nhân thấy).
