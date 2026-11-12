# Plan: UNI-84 — Quãng đường của dòng vé lượt trên sao kê và kỳ bù trừ

Status: `APPROVED` (chạy auto sau `approve 1`, 12/11/2026)
Framework: Spring Boot 3.4 (`server/`) cho phần đọc dữ liệu. Next.js (`frontend/`) chỉ hiển thị, không tính. Không có công thức tiền mới, không migration.
Spec: [SPECS.md](SPECS.md). Mỗi dòng dưới đây ghi mục spec nó thực hiện.

## 1. Cách làm (B6, Q1 A1, Q3 A)

```
GET /operator-statements/{id}  và  lines của kỳ
  └─ SettlementLineEnricher.enrich(lines, ...)
       ├─ nhánh vé tháng: như cũ (đọc tblPassAllocationLine)
       └─ nhánh vé lượt: gom các dòng SINGLE_RIDE của danh sách, gọi MỘT lần
            RideQuery.singleRideUsages(ngàyNhỏNhất, ngàyLớnNhất)
            └─ RideJdbcRepository: cùng bộ lọc với aggregateSingleRideFares (một hằng số dùng chung)
               trả (tổ chức, tuyến, ngày) → số chuyến, Σ DistanceM, mã và tên tuyến
       └─ khớp theo (organizationId, routeId, sourceRideBusinessDate) → gán aiBoardings, totalDistanceM, routeCode, routeName
```

- Không query trong vòng lặp từng dòng. Một lần gọi cho cả danh sách (quy tắc `Database` của backend).
- Chuyến `EXIT_INFERRED` có trong bộ lọc B2, nên `DistanceM` của nó (cự ly đến cuối tuyến) được cộng, khớp với cước hold đã thu (Q4 A).
- Tổng `DistanceM` lấy đúng giá trị trong DB, kể cả 0 (Q10 A). Không `coalesce`: `null` chỉ khi mọi chuyến của nhóm không có `DistanceM`. Quy tắc "0 thành `null`" chỉ còn ở dòng vé tháng (Q6 A). Giao diện hiện `0 km` khi API trả 0 và "—" khi `null`.
- Tiền không đổi. `SingleRideFare`, `aggregateSingleRideFares`, `InputDataHash` giữ nguyên hành vi (B8).

## 2. Functions

| Hàm | Input | Output | Lỗi | Spec |
|---|---|---|---|---|
| `RideQuery.singleRideUsages(from, to)` (default trả `List.of()`, như `singleRideFares`) | hai ngày vận hành, gồm cả hai đầu | `List<SingleRideUsage>` | không | B6, Q2 A |
| `RideJdbcRepository.aggregateSingleRideUsages(from, to)` | hai ngày | một dòng mỗi (tổ chức, tuyến, ngày): `ridesCount`, `distanceM` (`Long`, có thể `null`), `routeCode`, `routeName` | không | B2, B6, Q3 A, Q5 A, Q9 A |
| `RideJdbcRepository` hằng số `SINGLE_RIDE_FILTER` dùng chung cho `aggregateSingleRideFares` và hàm trên | | | | B2 (km và cước cùng một tập chuyến) |
| `SettlementLineEnricher.enrich(...)` nhánh `SINGLE_RIDE` | danh sách dòng | `SettlementLineResponse` có `aiBoardings`, `totalDistanceM`, `routeCode`, `routeName` thật; dòng không khớp thì để `null` | không | B6, Q5, Q6, Q9 |
| Frontend: `lineDistanceKm(line)` và `sumKnown(values)` (thuần) | `SettlementLine`; mảng `number \| null` | `number \| null` | không | B7, Q7 |

`SingleRideUsage` là record mới trong `vn.unipass.domain.clearing`: `organizationId`, `routeId`, `businessDate`, `ridesCount`, `distanceM` (`Long`), `routeCode`, `routeName`, `passengerNames` (tối đa 3 họ tên, mỗi người một lần, thứ tự theo chuyến đầu tiên), `passengerCount` (số người của nhóm, chuyến không gắn hành khách tính một khách vãng lai).

**Bổ sung sau yêu cầu tên hành khách (12/11/2026, Q11 đến Q14, B9 đến B11):** `aggregateSingleRideUsages` chạy thêm một truy vấn tên (nối `tblPassenger`, cùng `SINGLE_RIDE_FILTER`, hàm cửa sổ lấy 3 tên đầu và tổng số người) và đếm chuyến không gắn hành khách trong truy vấn chính. `SettlementLineResponse` thêm `passengerNames` và `passengerCount`. Frontend thêm `riderSummary(line)` (thuần) và hiện tên ở cột Hành khách của dòng con; hai khóa i18n `clearing.guestRider`, `clearing.andOtherRiders` (vi và en). Danh sách tên chỉ giới hạn ở 3 để một tuyến có hàng nghìn chuyến không làm phản hồi phình ra.

## 3. Files

Backend (`server/src/main/java/vn/unipass/`):

| File | Thay đổi | Spec |
|---|---|---|
| `domain/clearing/SingleRideUsage.java` | Mới, record | B6 |
| `service/RideQuery.java` | Thêm `default singleRideUsages` | Q2 A |
| `service/impl/RideQueryImpl.java` | Cài hàm mới, log và `tblSystemLog` như `singleRideFares` | Q2 A |
| `repository/RideJdbcRepository.java` | Thêm `aggregateSingleRideUsages`, tách bộ lọc dùng chung; `aggregateSingleRideFares` giữ kết quả cũ | B2, Q3 |
| `service/impl/SettlementLineEnricher.java` | Thêm `RideQuery`, gán thông tin nhánh vé lượt | B6, Q5, Q9 |
| `dto/response/clearing/SettlementLineResponse.java` | Sửa mô tả `@Schema` (tiếng Anh, `nullable`) của `routeCode`, `routeName`, `aiBoardings`, `totalDistanceM`; thêm `passengerNames` (`List<String>`) và `passengerCount` (`Integer`) | Mục 5, B9, B10 |
| `mapper/SettlementRunMapper.java` | `toLine(...)` nhiều nguồn thêm hai tham số `passengerNames`, `passengerCount`; `toLine(SettlementLine)` bỏ qua hai trường | B9 |

Frontend (`frontend/src/`):

| File | Thay đổi | Spec |
|---|---|---|
| `features/clearing/lib/lineMetrics.ts` | Mới: `lineDistanceKm`, `sumKnown`, `sumKnownKm`, `riderSummary` (không tính tiền) | B7, B9 |
| `features/clearing/components/SettlementBreakdownTreeTable.tsx` | Bỏ `22.0 / 13.0` và `24 / 16`; `biDistanceKm`, `aiBoardings` thành `number \| null`; cột hiện "—"; tổng chỉ cộng giá trị có | B5, B7, Q7 |
| `types/clearing.ts` | Thêm `passengerNames?`, `passengerCount?` vào `SettlementLine` | B9 |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Thêm `clearing.guestRider`, `clearing.andOtherRiders` | B9, B10 |

Không đụng: `RideRecord`, schema, `docs/database/`.

Cần báo Bảo (chủ `RideQuery`, `RideJdbcRepository`): hàm mới `singleRideUsages` thêm vào cạnh `singleRideFares` (Q2 A). Ghi trong `DELIVERY.md`.

## 4. Mapper

Không thêm mapper mới. `SettlementRunMapper.toLine(...)` đã mang `routeCode`, `routeName`, `aiBoardings`, `totalDistanceM` làm tham số; thêm `passengerNames`, `passengerCount` cùng cách (bảng ở mục 3). Enricher chỉ truyền giá trị, không viết `toResponse` tay.

## 5. API docs

Không thêm hay đổi endpoint. DTO `SettlementLineResponse` thêm hai trường `passengerNames`, `passengerCount` nên `docs/api/` phải xuất lại. Không cần `@Operation` mới. Ở step 4 chạy `node scripts/export-openapi.mjs` chỉ để kiểm tra `docs/api/` không đổi; nếu `@Schema` của `totalDistanceM`, `aiBoardings`, `routeCode`, `routeName` trong `SettlementLineResponse` chưa nói "null khi không có chuyến" thì sửa mô tả tiếng Anh rồi xuất lại.

## 6. Test

| Việc | File | Lệnh |
|---|---|---|
| Unit enricher (không Spring) | `server/src/test/java/vn/unipass/service/SettlementLineEnricherTest.java` (thêm ca) | từ `server/`: `.\mvnw.cmd test -Dtest=SettlementLineEnricherTest` |
| Scenario SQL của `RideQuery.singleRideUsages` trên PostgreSQL thật (đổi so với kế hoạch đầu: kiểm thẳng truy vấn, vì `OperatorStatementScenarioTest` dùng `FakeRideQuery` nên không chạm SQL) | `server/src/test/java/vn/unipass/wallet/SingleRideUsageScenarioTest.java` (mới); `server/src/test/java/vn/unipass/clearing/FakeRideQuery.java` thêm `returningUsage(...)` và `usageCalls()` | `.\scripts\unipass-test.ps1 -TestClasses "SingleRideUsageScenarioTest"` từ gốc repo |
| Unit hàm thuần frontend | `frontend/tests/unit/clearing/lineMetrics.test.ts` (mới; vitest chỉ nhận `tests/**`) | PowerShell, `D:` viết hoa, từ `frontend/`: `npm test -- tests/unit/clearing/lineMetrics.test.ts` |
| Màn hình | `frontend/tests/features/clearing/lineKilometres.test.tsx` (mới) | `npm test -- tests/features/clearing/lineKilometres.test.tsx` |

## 7. Overview docs (viết ở step 4, chưa tạo bây giờ)

- `docs/overview/chuong-1-co-so/kien/uni-84-km-ve-luot.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-84-km-ve-luot.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-84-km-ve-luot.md`

Không đổi schema nên không cần mục nhật ký thiết kế trong `docs/database/`. Có ghi chú nhỏ vào `docs/specs/architecture/03-giao-dien-module.md` §2.1 (dòng `RideQuery`): thêm hàm `singleRideUsages`.

## 8. Rủi ro đã biết

- Nếu chuyến bị sửa sau khi chốt kỳ, km lúc xem có thể lệch số lúc chốt (Q3 A chấp nhận, đọc lúc xem như Q18). Cước không đổi vì dòng kỳ đã lưu số tiền.
- `routeName` có thể làm `formatUnitPriceModeText` nhận diện metro theo tên tuyến (chuỗi chứa "metro") đối với dòng vé lượt. Tổ chức metro đã được nhận diện bằng `orgCode`, nên kết quả giữ nguyên với dữ liệu seed hiện có.
