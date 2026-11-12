# UNI-84 — Quãng đường, số lượt, tuyến và tên người đi của dòng vé lượt (Delivery)

## Tóm tắt

Dòng `SINGLE_RIDE` trên sao kê nhà vận hành và bảng tính toán của kỳ bù trừ trước đây trả `totalDistanceM = null`, `aiBoardings` gán cứng 1, `routeCode` và `routeName` rỗng, còn giao diện tự điền 22 km (buýt), 13 km (metro), 16 hoặc 24 lượt. Task sửa bằng cách đọc từ `tblRide` lúc xem, không đổi lược đồ và không đổi tiền:

- Dòng vé lượt có quãng đường thật (tổng `DistanceM` của đúng các chuyến mà cước của dòng đã cộng, kể cả 0 m), số chuyến thật, mã và tên tuyến.
- Yêu cầu thêm: cột Hành khách của dòng con vé lượt hiện tên người đi (tối đa 3 họ tên, mỗi người một lần, thứ tự theo chuyến đầu tiên, kèm "và N người khác"; chuyến không gắn hành khách tính là "Khách vãng lai").
- Giao diện bỏ mọi số mặc định, hiện "—" khi API không có số liệu, `0 km` khi API trả 0; tổng chỉ cộng giá trị có.
- Km, số lượt và danh sách người đi dùng chung một bộ lọc chuyến với tổng cước (`SINGLE_RIDE_FILTER`), nên luôn cùng một tập chuyến.
- Số tiền, cách gom dòng (Q83) và `InputDataHash` không đổi.

Quyết định của người phụ trách: Q1 đến Q14 trong `SPECS.md`. Q15 và Q16 hoãn (xem cuối).

## Files đã stage

Backend (`server/src/main/java/vn/unipass/`):
- `domain/clearing/SingleRideUsage.java` (mới)
- `service/RideQuery.java`, `service/impl/RideQueryImpl.java` (hàm mới `singleRideUsages`)
- `repository/RideJdbcRepository.java` (`aggregateSingleRideUsages`, truy vấn tên, bộ lọc dùng chung)
- `service/impl/SettlementLineEnricher.java`
- `dto/response/clearing/SettlementLineResponse.java` (thêm `passengerNames`, `passengerCount`, mô tả OpenAPI)
- `mapper/SettlementRunMapper.java` (hai tham số mới)

Frontend (`frontend/src/`):
- `features/clearing/lib/lineMetrics.ts` (mới)
- `features/clearing/components/SettlementBreakdownTreeTable.tsx`
- `types/clearing.ts`, `lib/i18n/dictionaries/vi.json`, `lib/i18n/dictionaries/en.json`

Test:
- `server/src/test/java/vn/unipass/service/SettlementLineEnricherTest.java`
- `server/src/test/java/vn/unipass/wallet/SingleRideUsageScenarioTest.java` (mới)
- `server/src/test/java/vn/unipass/clearing/FakeRideQuery.java`
- `frontend/tests/unit/clearing/lineMetrics.test.ts` (mới)
- `frontend/tests/features/clearing/lineKilometres.test.tsx` (mới)

Tài liệu:
- `docs/overview/chuong-1-co-so/kien/uni-84-km-ve-luot.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-84-km-ve-luot.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-84-km-ve-luot.md` (mới)
- `docs/specs/architecture/03-giao-dien-module.md` (dòng `RideQuery.singleRideUsages`)
- `docs/api/chia-duyet.md`, `docs/api/openapi.json`, `docs/api/do.md`
- Cả thư mục `.vibe/UNI-84/`

Không stage: `.claude/settings.json` (đang sửa dở, không thuộc task), `.cursor/agent-gate.json`, `.env`.

## Message commit đề xuất

```
UNI-84: show real km, ride count, route and rider names on single-ride settlement lines

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

## Chạy và triển khai

1. Không có migration, không có biến môi trường mới.
2. Dựng lại API và giao diện: `docker compose up -d --build server` (và frontend như thường lệ). Nếu Docker Hub báo `TLS handshake timeout` thì là lỗi mạng, thử lại hoặc chạy server từ mã nguồn.
3. Kiểm tra: mở sao kê của một kỳ có vé lượt; dòng con vé lượt phải hiện km, lượt, tên tuyến và tên người đi; dòng không có số liệu hiện "—".

## Biến môi trường

Không thêm.

## Kết quả kiểm thử (chi tiết trong `TEST.md`)

- 33 ca T01 đến T33 `Đạt` (điền bằng `scripts/test-report.mjs`, `--check` ok).
- Backend: `SettlementLineEnricherTest` 17, `SingleRideUsageScenarioTest` 8 (PostgreSQL thật). Hồi quy: `OperatorStatementScenarioTest` 46, `SettlementRunScenarioTest` 38, `SettlementCalculatorTest` 16, `SettlementApprovalScenarioTest` 32, `RideQueryScenarioTest` 1, `RideHistoryFilterScenarioTest` 10, đều đạt.
- Frontend: 22 test đạt (UNI-84, màn hình kỳ cũ, từ điển i18n). `tsc`, eslint (0 lỗi), check i18n, `next build` sạch. Design token 500 vi phạm, bằng mức trước task.
- Review: `REVIEW.md` (`KHỚP SPEC`) và `REVIEW-2.md` (3/3) chỉ phủ phần quãng đường, số lượt, tên tuyến. **Phần tên người đi chưa qua auto-review**, bỏ theo yêu cầu của người phụ trách vì task gấp.
- Lỗi có sẵn, không thuộc task, chưa chạy lại trên bản gốc: `TapRideScenarioTest.T6` (không tìm thấy ga `METRO_G01` trong seed mạng lưới thật) và 11 test frontend ở nhóm đăng nhập, quyền thẻ, thông báo, gợi ý, ví, điều hướng.

## Thay đổi thiết kế cần báo team

Không có bảng hay cột nào bị xóa, đổi tên hay chuyển. Không đổi lược đồ.

Cần báo chủ module:
- **Bảo (module Đo):** `RideQuery` và `RideJdbcRepository` có hàm mới `singleRideUsages` / `aggregateSingleRideUsages` (km, số chuyến, tên tuyến, danh sách người đi theo (tổ chức, tuyến, ngày)), dùng cùng bộ lọc chuyến với `singleRideFares`. Truy vấn đọc `tblRide` nối `tblRoute` và `tblPassenger`. Hãy xem lại nếu đổi luật chọn chuyến của vé lượt: sửa `SINGLE_RIDE_FILTER` ở một chỗ là đủ cho cả tiền, km và tên.
- **Dữ liệu cá nhân:** họ tên đầy đủ của hành khách nay xuất hiện trong `GET /operator-statements/{id}` và các `lines` của kỳ (giống dòng vé tháng đã hiện). Chưa kiểm phạm vi phân quyền theo đơn vị cho trường mới này.

## Ghi chú khi commit

- `docs/api/do.md` và một phần `docs/api/openapi.json` mang thay đổi của task khác (ga dừng đã công bố, `closedMissedRouteId`), vì tài liệu cũ đã lệch so với code từ trước. Nếu muốn commit sạch, bỏ `do.md` và tách hunk của `openapi.json`.

## Việc hoãn (người dùng chưa yêu cầu)

- Q15: báo cáo PDF `frontend/src/features/clearing/lib/reportDocs.ts` (dòng 349 đến 356) in "0 lượt / 0 km" cho dòng vé lượt có số liệu `null`.
- Q16: `SettlementBreakdownTreeTable.tsx` coi mọi dòng có `routeId === 2` hoặc `20` là metro (viết cứng), nên `BUS_02` hiện nhãn Metro và dòng phụ "Mở cửa 8.000đ • 850đ/km".
- Một tuyến đã bị xóa khỏi `tblRoute` không xảy ra vì có khóa ngoại.
