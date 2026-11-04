# Delivery: UNI-66

## What landed

Tính kỳ bù trừ tháng của module Chia & Duyệt, kèm bản tạm của hai giao diện module và dữ liệu demo (spec: `.vibe/UNI-66/SPECS.md`, `APPROVED`, Q1–Q15; review `KHỚP SPEC`, vòng 2 đạt 3/3).

- **Giao diện module** (`03-giao-dien-module.md` §2.1):
  - `PassAllocation` (bên cung cấp Tuấn Anh) có hai hàm. `windowsForRun` đọc các cửa sổ `CALCULATED` chưa thuộc kỳ nào (hoặc thuộc chính kỳ này) có `WindowEnd` trong kỳ. `markIncluded` đánh dấu `INCLUDED_IN_SETTLEMENT`; nếu phân bổ đã đổi thì trả 409.
  - `RideQuery.singleRideFares` (bên cung cấp Bảo): cước vé lượt gom theo (tổ chức, tuyến, ngày), kèm các `RideId`.
  - Bản tạm `TemporaryPassAllocation` đọc thẳng `tblPassAllocation`. Bản tạm `NotConnectedRideQuery` trả danh sách rỗng.
  - Bản giả trong test: `FakePassAllocation`, `FakeRideQuery`.
- **Tạo kỳ** `POST /settlement-runs`:
  - Chỉ kỳ `MONTHLY` `REGULAR`. Được tạo cho tháng hiện tại (theo giờ Việt Nam) hoặc tháng đã qua.
  - Kỳ mới ở `DRAFT`, version 1. Số kỳ dạng `CLR-<yyyyMMdd>-NNN`; kỳ tháng 10/2026 là `CLR-20261001-001`.
  - Tháng đã có kỳ thì trả 409.
- **Tính kỳ** `POST /settlement-runs/{id}/calculations`. Chỉ người tạo kỳ được tính, chỉ khi kỳ đang `DRAFT`, trong một giao dịch:
  - Mỗi dòng phân bổ thành một dòng `PASS_PRORATA`, giữ nguyên số tiền.
  - Mỗi (tổ chức, tuyến, ngày) thành một dòng `SINGLE_RIDE`.
  - Mỗi tổ chức `IsSettlementParty` có một sao kê `DRAFT`, kể cả khi bằng 0.
  - Ghi các tổng của kỳ, `InputDataHash` (SHA-256 theo Q4), rồi đánh dấu phân bổ.
  - Không chia, không làm tròn. Trợ giá, tiền mặt, khấu trừ bằng 0.
  - Trả 422 khi gặp cửa sổ `DIRECT_SCOPE_ROUTE`, hoặc dòng của tổ chức không tham gia bù trừ (kể cả dòng 0 đồng).
- **Xem kỳ:** `GET /settlement-runs/{id}` và `GET /settlement-runs` (danh sách). Cả bốn API cần quyền `SETTLEMENT:RUN`.
- **`ClearingDemoSeeder`:**
  - Bật bằng `SEED_CLEARING_DEMO=true`.
  - Tạo hai tuyến tạm, một hành khách demo không tài khoản đăng nhập, một ví, và hai vé tháng.
  - Tạo phân bổ tháng 10/2026 của hai bài 300.000đ (216.585 + 83.415) và 500.000đ (209.924 + 290.076), đúng số ở 08 §7.

## Files to add

Đã stage bằng `git add`:

Production (`server/src/main/`):

- `java/vn/unipass/controller/SettlementRunController.java`
- `java/vn/unipass/config/OpenApiConfig.java`
- `java/vn/unipass/constant/ResponseMessage.java`
- `java/vn/unipass/exception/ErrorCode.java`
- `java/vn/unipass/database/ClearingDemoSeeder.java`
- `java/vn/unipass/domain/clearing/PassAllocationRouteLine.java`, `PassAllocationWindow.java`, `SettlementCalculation.java`, `SettlementParty.java`, `SingleRideFare.java`
- `java/vn/unipass/dto/request/clearing/CreateSettlementRunRequest.java`
- `java/vn/unipass/dto/response/clearing/OperatorStatementResponse.java`, `SettlementLineResponse.java`, `SettlementRunDetailResponse.java`, `SettlementRunSummaryResponse.java`
- `java/vn/unipass/enums/AllocationBucket.java`
- `java/vn/unipass/mapper/SettlementRunMapper.java`
- `java/vn/unipass/repository/PassAllocationJdbcRepository.java`, `OperatorStatementRepository.java`, `OrganizationRepository.java`, `SettlementLineRepository.java`, `SettlementRunRepository.java`
- `java/vn/unipass/service/PassAllocation.java`, `RideQuery.java`, `SettlementRunService.java`
- `java/vn/unipass/service/calculator/SettlementCalculator.java`, `SettlementNumbers.java`
- `java/vn/unipass/service/impl/NotConnectedRideQuery.java`, `SettlementRunServiceImpl.java`, `TemporaryPassAllocation.java`
- `resources/application.properties`

Test (`server/src/test/java/vn/unipass/`):

- `clearing/FakePassAllocation.java`, `clearing/FakeRideQuery.java`, `clearing/SettlementRunScenarioTest.java`
- `service/calculator/SettlementCalculatorTest.java`, `service/calculator/SettlementNumbersTest.java`

Tài liệu và cấu hình mẫu:

- `.env.example` (thêm `SEED_CLEARING_DEMO=false`)
- `docs/api/chia-duyet.md`, `docs/api/openapi.json`
- `docs/overview/00-muc-luc.md`
- `docs/overview/chuong-1-co-so/kien/uni-66-tinh-ky.md`, `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-66-tinh-ky.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-66-tinh-ky.md`
- `docs/specs/architecture/03-giao-dien-module.md`, `docs/specs/kien/00-module-chia.md`
- `.vibe/UNI-66/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `docs/api/README.md` (export chỉ đổi ký tự xuống dòng, không đổi nội dung), `.env`, `.cursor/agent-gate.json`.

## Commit message

`UNI-66: create and calculate the monthly settlement run with temporary PassAllocation, RideQuery and a clearing demo seeder`

## Human does this

1. Review the staged files (`git diff --cached --stat`).
2. Commit with the message above on branch `feat/UNI-66`.
3. Push and open the PR to `develop` when ready.
4. Tell Tuấn Anh and Bảo about the temporary data and code below.

## Run

Từ gốc repo, `.env` lưu dạng UTF-8 không BOM:

```text
scripts/unipass.sh test 'SettlementCalculatorTest,SettlementNumbersTest'
scripts/unipass.sh test SettlementRunScenarioTest
scripts/unipass.sh test
scripts/unipass.sh docs
```

Trên Git Bash thêm `MSYS2_ENV_CONV_EXCL=API_BASE_PATH` (hoặc chạy trong WSL). Khi chạy test, đặt `SEED_WALLET_DEMO=false` (xem TEST.md, ghi chú môi trường).

Demo: đặt `SEED_CLEARING_DEMO=true`, khởi động server, đăng nhập `fmc.clearing-operator@<SEED_STAFF_EMAIL_DOMAIN>` (`FMC-003`), gọi `POST /api/v1/settlement-runs` với `{"periodMonth":"2026-10"}`, rồi `POST /api/v1/settlement-runs/{id}/calculations`.

## Config

- `SEED_CLEARING_DEMO` (mới, mặc định `false`): bật seeder demo bù trừ. Chỉ dùng ở dev.
- Dùng lại: `API_BASE_PATH`, `SEED_STAFF_EMAIL_DOMAIN`, `SEED_STAFF_PASSWORD`, `POSTGRES_*`.

Không có migration mới. Không thêm thư viện.

## Tests that passed

| Lượt | Kết quả |
|---|---|
| `SettlementRunScenarioTest` (T1–T33) | 35/35 |
| `SettlementCalculatorTest` + `SettlementNumbersTest` (U1–U19) | 19/19 |
| `ClearingSchemaScenarioTest` (UNI-64, hồi quy) | 74/74 |
| Toàn bộ `server/` | 564/564, 0 lỗi, 0 bỏ qua (01/11/2026, trước khi thêm U19). Sau đó R2 chỉ thêm chú thích, và unit 19/19 chạy lại đạt |
| `docs/api` export + `--check` | ok |
| Review | `REVIEW.md` `KHỚP SPEC` (F1–F4 Minor, đã sửa); `REVIEW-2.md` 3/3 (R1, R2 đã sửa; R3 là khoảng trống test đã biết) |

## Thay đổi thiết kế cần báo team

Không bảng hay cột nào bị xóa, đổi tên hay chuyển chủ. Không có migration.

Dữ liệu và mã tạm cần báo (Q91, không cần hỏi trước):

| Người | Gì | Ở đâu |
|---|---|---|
| Tuấn Anh | Interface `PassAllocation` và bản tạm `TemporaryPassAllocation` + `PassAllocationJdbcRepository`. Khi viết bản thật, xóa hai lớp tạm (nếu không, sẽ có hai bean). Seeder ghi `tblTransitAccount` (ví `00000000-0000-7000-8103-000000000001`), `tblPassengerTicket` (`DEMO-CLR-300K`, `DEMO-CLR-500K`), `tblPassAllocation`, `tblPassAllocationLine` khi `SEED_CLEARING_DEMO=true` | `03-giao-dien-module.md` §2.1; `ClearingDemoSeeder` Javadoc; SPECS Q2, Q12, Q15 |
| Bảo | Interface `RideQuery.singleRideFares` và bản tạm `NotConnectedRideQuery` (trả rỗng). Khi viết bản thật, xóa lớp tạm. Luật chuyến nào được tính là của Bảo. Seeder ghi `tblRoute` (`DEMO-BUS-01`, `DEMO-METRO-01`) và `tblPassenger` (hành khách demo `00000000-0000-7000-8104-000000000001`, `NONE`, không đăng nhập) | `03-giao-dien-module.md` §2.1; SPECS Q3, Q12, Q15 |
