# REVIEW-2 UNI-97 (vòng 2, bước 4): tách Guard theo BUS/METRO

Người rà soát: `auto-review-round2`, 04/12/2026. Không chạy test, chỉ đọc kết quả đã ghi. Không sửa mã.

## Điểm: 0/3

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của `REVIEW.md` đã sửa hoặc có câu trả lời của người | Chưa đạt | D1 (Major) vẫn mở: `SPECS.md:321`; không có `GuardByModeScenarioTest` hay `FraudAlertScopeScenarioTest` trong `server/src/test`, chỉ có `GuardScoringScenarioTest`. R1, R4 (CRITICAL) còn "Chờ": `SPECS.md:311-312`. D2 đã sửa (`GuardScoringServiceImpl.java:166-181`), D6 chỉ sửa một phần (xem N1) |
| 2 | Mỗi câu hành vi trong `SPECS.md` có mã và hàng `TEST.md` đạt | Chưa đạt | T29 đến T39, T41 đến T44 "Chưa test" (`TEST.md:122-137`), T40 chỉ đạt ý (a) (`TEST.md:133`); `SPECS.md:346-347` bảng trace 6.4 trống. Đạt: U20 đến U22, U15b (`TEST.md:164-166`) |
| 3 | `docs/overview/`, `SPECS.md` mục 6 và `docs/api/` khớp mã | Chưa đạt | Overview chương 2 đã ghi 403 chưa chốt (`uni-97-unipass-guard.md:85,89`) và khớp `FraudAlertScope.java:47,56`. Nhưng `PLAN.md:265` vẫn liệt kê `FraudAlertOrganizationResolver` là hàm mới trong khi §12a (`PLAN.md:349`) ghi đã bỏ. `docs/api` chưa có chú thích 403 `FRAUD_ALERT_OUT_OF_SCOPE` (theo `REVIEW.md:77`) |

Điểm chỉ để tham khảo. Việc chặn `approve 4`: D1 (Major mở), R1 đến R5 (CRITICAL chưa có Answer).

## Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Loại | Vị trí | Tình huống | Cách sửa |
|---|---|---|---|---|---|
| N1 | Minor | Tài liệu | `PLAN.md:265` so với `PLAN.md:349`; `REVIEW.md:73` ghi D6 "Đã sửa" | `REVIEW.md` báo D6 đã sửa §13.4, nhưng hàng `FraudAlertOrganizationResolver (mới)` còn nguyên. Số "Q85" trong `TEST.md` thì đã hết (grep không thấy) | Xóa hoặc gạch hàng `PLAN.md:265`, trỏ sang `FraudAlertWriter` |
| N2 | Minor | Tài liệu | `TEST.md:13,17,34` so với `TEST.md:35` | T1, T5, T22 vẫn ghi cỡ cũ 3.090, k = 20, 6.800 + 200 (T23 Q46 đúng) trong khi §13 đổi sang 9.800 + 200 mỗi phương tiện và k theo đội (`PLAN.md:252-254`). Bản "Đạt (chỉ bản cỡ nhỏ)" không nói rõ ứng với model nào | Ghi chú các hàng này là bản trước tách, hoặc cập nhật theo §13 |
| N3 | Minor | Tài liệu | `TEST.md:90` | Còn câu "chưa chạy lại trên nhánh gốc để xác nhận có sẵn từ trước" cho lỗi `Uni95Journey*`; lát mới lại ghi thêm `NetworkDemoSeederTest` (`TEST.md:168`). Chưa chứng minh không phải do UNI-97 | Chạy lại ở nhánh gốc hoặc ghi rõ chưa xác nhận |
| N4 | Minor | Mã | `GuardScoringServiceImpl.java:174-178` | Bộ lọc D2 dựng `ruleModelIds` bằng hai truy vấn registry mỗi lần gọi `openAlertCards` (hai lần mỗi phương tiện). Nếu dòng `CARD_VELOCITY_RULE` thiếu thì tập rỗng, cảnh báo luật lại bị tính là cảnh báo model. Chưa có ca test cho hai hướng của D2 | Thêm ca test D2 (hai hướng) vào `GuardScoringScenarioTest` |

Các mã `Mã` ở trên không đụng tiền, cước hay phân bổ. Không thấy lỗi mới về tiền hoặc khóa ngoại từ bảng tiền.

## Câu hỏi cho người

Chưa có Answer, UniBot cần hỏi người vận hành (không tự điền):

| # | Mức | Câu hỏi |
|---|---|---|
| R1 | CRITICAL | Chi tiết cảnh báo ngoài phạm vi trả 403 (hiện tại, lộ việc tồn tại) hay 404? (`SPECS.md:311`) |
| R4 | CRITICAL | `AUDITOR`, `SUPPORT_AGENT`, `CLEARING_APPROVER` có `FRAUD:VIEW` nhưng thuộc `CLEARING_CENTER` nên thấy danh sách rỗng. Đúng ý Q54 hay cần ngoại lệ? Đụng RBAC của Kiên (`SPECS.md:312`) |
| R2 | CRITICAL | Nhãn từ cảnh báo do luật có dùng huấn luyện không (`SPECS.md:313`) |
| R3 | CRITICAL | Cảnh báo model không có chuyến cùng phương tiện trong 24 giờ có `OrganizationId` NULL: chấp nhận? (`SPECS.md:314`) |
| R5 | CRITICAL | Hai đơn vị duyệt đồng thời: 409 hay 422? (`SPECS.md:315`) |

---

# REVIEW-2 UNI-97, lát §4.14: khóa ngoại `tblRoute.ModeId` (vòng 2, 07/12/2026)

Người rà soát: `auto-review-round2`. Đọc lại từ đầu: `SPECS.md:259-285` và `:376-393`, `PLAN.md:354-380`, `TEST.md:174-185`, `V55__route_mode_fk.sql:1-8`, diff `SchemaMigrationTest.java`, `docs/database/02-organization-network.md:246` và dòng nhật ký 07/12/2026, `uni-59-mang-luoi-seed.md:60`, `REVIEW.md:82-140`. Không chạy test; chỉ đọc `server/target/unipass-test.log`.

## Điểm lát §4.14: 3/3

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Blocker và Major của `REVIEW.md` đã sửa hoặc có câu trả lời | Đạt | `REVIEW.md:90`: lát này không có Blocker, Major hay CRITICAL mở. F1 (test đọc `pg_constraint`) đã sửa ở `SchemaMigrationTest.java` ca `uni97TFk3`; F2 và F3 đã sửa ở `uni-59-mang-luoi-seed.md:60` và dòng nhật ký 07/12 của `02-organization-network.md` |
| 2 | Mỗi câu hành vi trong SPECS có mã và dòng TEST đạt | Đạt | Q93 từ chối ModeId lạ, nhận 1 và 2, RESTRICT: `V55__route_mode_fk.sql:6-7` và `SchemaMigrationTest` `uni97TFk1` đến `uni97TFk3` (`TEST.md:180-182`). Q94 chỉ mục: `V55:9`, `uni97TFk4` (`TEST.md:183`). Q95 phiên bản 55: `SchemaMigrationTest.java:57`, `uni23T16` (`TEST.md:184`). Log ghi `SchemaMigrationTest` 31/31 (`unipass-test.log:95`) |
| 3 | `docs/overview/`, mục 6 SPECS, `docs/api/` khớp mã | Đạt | Dòng nhật ký 07/12 khớp tên ràng buộc, chỉ mục, `ON DELETE RESTRICT` của `V55`; overview ở `uni-59-mang-luoi-seed.md:60` khớp; `SPECS.md:376-393` (§6.5) khớp `TEST.md`; không thêm endpoint nên `docs/api/` không đổi |

## Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Loại | Vị trí | Mô tả | Đề xuất |
|---|---|---|---|---|---|
| S1 | Minor | Tài liệu | `TEST.md:185` (T-FK6) | Dòng ghi "15 lớp scenario, 265 ca, 0 lỗi". `server/target/unipass-test.log` hiện chỉ chứa lần chạy `SchemaMigrationTest` (31 ca), nên con số 265 không kiểm lại được từ log còn trên đĩa | Khi chạy `node scripts/test-report.mjs`, lưu log lần chạy đầy đủ, hoặc ghi rõ nguồn con số 265 |
| S2 | Nit | Mã | `V55__route_mode_fk.sql:1-5` và `SPECS.md:271` (Q96) | Kiểm dữ liệu lệch (Q96) chỉ chạy trên DB local của người vận hành. Môi trường khác có dòng `tblRoute.ModeId` ngoài {1, 2} sẽ làm Flyway V55 lỗi khi khởi động. Đã được ghi nhận ở REVIEW F4 | Chạy truy vấn Q96 trên mỗi môi trường trước khi triển khai |
| S3 | Nit | Tài liệu | `.vibe/UNI-97/DELIVERY.md` | Quy tắc "Schema change rule" cần ghi vào `DELIVERY.md`; tệp chưa có. Thuộc bước 5, chưa phải lỗi | UniBot ghi ở bước 5 |

Không có Blocker, Major, hay lỗi về tiền, cước, phân bổ.

## Câu hỏi cho người

Không có mục CRITICAL mở thuộc lát §4.14 (Q92 đến Q96 đều có Answer, `SPECS.md:267-271`). Các mục R1 đến R5 ở phần trên thuộc lát Guard theo BUS/METRO, không thuộc lát này.
