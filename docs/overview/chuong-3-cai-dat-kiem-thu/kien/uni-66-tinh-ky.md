Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-66
Nguồn tham chiếu: `.vibe/UNI-66/SPECS.md` §6, `.vibe/UNI-66/PLAN.md`, `.vibe/UNI-66/TEST.md`, `docs/api/`

# Chương 3 — Cài đặt và thử nghiệm tạo và tính kỳ

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. UNI-66 chưa có màn hình.

### 3.1.2. Backend
Spring Boot 3.4, Java 21, theo tầng: `SettlementRunController` → `SettlementRunServiceImpl` → `SettlementCalculator` (thuần) và các repository. Service gọi hai phân hệ khác qua interface `PassAllocation` và `RideQuery`. Hiện chạy bản tạm `TemporaryPassAllocation` (đọc thẳng `tblPassAllocation`) và `NotConnectedRideQuery` (trả rỗng).

### 3.1.3. PostgreSQL
PostgreSQL 16 trong Docker, Flyway V01–V20, không có migration mới. Trigger V20 của UNI-64 vẫn chạy khi ghi sao kê và dòng kỳ: chỉ chèn vào version hiện tại, và dòng kỳ chỉ gắn vào sao kê cùng kỳ, cùng version, cùng tổ chức.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Không thêm thư viện. Thêm một biến môi trường `SEED_CLEARING_DEMO` (mặc định `false`, như `SEED_WALLET_DEMO`), có trong `.env.example`.

### 3.2.2. Các API

Mở kỳ và tính kỳ cần `SETTLEMENT:RUN`; hai API đọc cần `SETTLEMENT:READ` từ UNI-73 (05/11/2026). Tiền là số nguyên VND. Tài liệu sinh từ code ở `docs/api/chia-duyet.md`.

| Phương thức, đường dẫn | Việc | Lỗi nghiệp vụ |
|---|---|---|
| `POST /settlement-runs` `{"periodMonth":"2026-10"}` | Tạo kỳ tháng, trả 201 | 400 `SETTLEMENT_PERIOD_INVALID`, 409 `SETTLEMENT_RUN_ALREADY_EXISTS`, 422 `SETTLEMENT_PERIOD_IN_FUTURE` |
| `POST /settlement-runs/{id}/calculations` | Tính kỳ | 403 `SETTLEMENT_RUN_NOT_MAKER`, 404 `SETTLEMENT_RUN_NOT_FOUND`, 409 `SETTLEMENT_RUN_NOT_DRAFT`, 409 `SETTLEMENT_ALLOCATION_CHANGED`, 422 `SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED`, 422 `SETTLEMENT_PARTY_MISSING` |
| `GET /settlement-runs/{id}` | Kỳ, sao kê và dòng của version hiện tại | 404 `SETTLEMENT_RUN_NOT_FOUND` |
| `GET /settlement-runs?page=&size=` | Danh sách kỳ, tháng mới nhất trước; `size` từ 1 đến 100 | 400 `INVALID_KEY` |

### 3.2.3. Cơ sở dữ liệu và kết nối

Tính kỳ chạy trong một giao dịch theo thứ tự: khóa kỳ; đọc cửa sổ phân bổ và cước vé lượt; `SettlementCalculator` ra dòng, số sao kê, tổng; ghi sao kê trước, rồi dòng kỳ có sẵn id sao kê (để qua trigger V20); ghi tổng, mã băm, `CALCULATED`; đánh dấu phân bổ. Phân bổ đổi giữa chừng thì lệnh đánh dấu đổi được ít dòng hơn số cần, service báo 409 và cả giao dịch hủy: kỳ vẫn `DRAFT`, không còn sao kê hay dòng nào (Q1 (d), ca T33).

Với mỗi dòng phân bổ và mỗi dòng cước vé lượt, `SettlementCalculator` kiểm tổ chức có tham gia bù trừ trước, rồi mới bỏ dòng 0 đồng. Vì vậy dòng của tổ chức ngoài bù trừ, kể cả dòng 0 đồng, làm tính kỳ dừng với 422 `SETTLEMENT_PARTY_MISSING` (Q9 (A)).

`ClearingDemoSeeder` chạy lúc khởi động khi `SEED_CLEARING_DEMO=true`. Seeder ghi bằng SQL với id cố định (nhóm `8101` vé, `8102` phân bổ, `8103` ví, `8104` hành khách). Tuyến tìm theo mã cố định, vì `RouteId` là cột identity. Seeder gặp vé `8101-…01` đã có thì bỏ qua toàn bộ.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Windows 11, Git Bash, PostgreSQL 16 trong Docker. Lớp test kịch bản tạo cơ sở dữ liệu mới, chạy Flyway V01–V20 và `StaffSeeder`. Đồng hồ test cố định 31/10/2026 10:00 (+07:00). `FakeRideQuery` thay phân hệ Đo. Seeder demo và `TemporaryPassAllocation` chạy thật.

**Ca kịch bản** (`SettlementRunScenarioTest`, 35 lượt chạy cho 33 ca T1–T33, vì T10 có ba hàng):

| STT | Ca | Kết quả kỳ vọng | Trạng thái |
|---|---|---|---|
| T1–T4 | Seeder: tắt mặc định; ghi đúng số của 08 §7; chạy hai lần không thêm; không ghi chuyến, không tạo kỳ | Đúng | Đạt |
| T5 | Tạo kỳ tháng 10/2026 | `CLR-20261001-001`, `DRAFT`, version 1 | Đạt |
| T6 | Tạo kỳ thứ hai cho tháng 10 | 409 | Đạt |
| T7–T10 | Tháng 11 khi đang ngày 31/10; tháng 9; giờ Việt Nam qua nửa đêm; tháng sai mẫu | 422; 201 `CLR-20260901-001`; 201; 400 | Đạt |
| T11 | Người duyệt, kế toán gọi API | 403 | Đạt |
| T12 | Tính kỳ với dữ liệu demo | 4 dòng `PASS_PRORATA` đúng 216.585, 83.415, 209.924, 290.076; tổng mỗi tổ chức bằng tổng `AllocatedAmountVnd` của tổ chức đó | Đạt |
| T13–T16 | Sao kê, tổng kỳ, mã băm, đánh dấu phân bổ | 2 sao kê `DRAFT` `…-METRO-V1`, `…-TRANSERCO-V1`; Gross bằng tổng dòng; mã băm đúng Q4; phân bổ `INCLUDED_IN_SETTLEMENT` | Đạt |
| T17–T19 | Tính lại kỳ đã tính; người khác tính; kỳ không có | 409; 403; 404 | Đạt |
| T20–T21 | Hai dòng vé lượt metro 8.595 và 18.625 | Hai dòng `SINGLE_RIDE` đúng ngày; mã băm có `R:101`, `R:102` | Đạt |
| T22–T23 | Chỉ có vé lượt metro; tháng trống | Sao kê Transerco bằng 0; mã băm tập rỗng `e3b0…b855` | Đạt |
| T24–T27 | Cửa sổ `UNALLOCATED_POOL`; `DIRECT_SCOPE_ROUTE`; doanh thu của tổ chức ngoài bù trừ; cửa sổ tháng 11, `VOID`, `CALCULATING`, của kỳ khác | Nhận mà không ra dòng; 422; 422; chỉ lấy hai cửa sổ hợp lệ | Đạt |
| T28–T29 | Đánh dấu cửa sổ đã đổi; đọc lại cửa sổ của chính kỳ | 409; trả lại hai cửa sổ | Đạt |
| T30–T32 | Xem kỳ, danh sách, nhật ký | Đúng nội dung; tháng 10 trước tháng 9; mỗi bước một dòng `tblSystemLog` | Đạt |
| T33 | Lệnh đánh dấu bỏ sót cửa sổ 500K (một trigger chỉ có trong test giả lập phân bổ vừa đổi) | 409 `SETTLEMENT_ALLOCATION_CHANGED`; kỳ vẫn `DRAFT`, mã băm vẫn 64 chữ số `0`; không dòng, không sao kê; không phân bổ nào `INCLUDED_IN_SETTLEMENT` | Đạt |

**Kiểm thử đơn vị** (`SettlementCalculatorTest` 16, `SettlementNumbersTest` 3; không Spring, không DB): số kỳ và số sao kê; hai bài phân bổ giữ đúng số; bài 300.000đ cho tổng kỳ 300.000; dòng 0 đồng; `UNALLOCATED_POOL`; `DIRECT_SCOPE_ROUTE`; tổ chức ngoài bù trừ; dòng 0 đồng của tổ chức ngoài bù trừ cũng bị từ chối, cả dòng vé lượt (U18) lẫn dòng phân bổ (U19); sao kê bằng 0; mã băm của tập rỗng, thứ tự theo chữ của phân bổ, thứ tự theo số của chuyến; bản tạm `RideQuery` trả rỗng. Đạt 19/19.

**Hồi quy:** `ClearingSchemaScenarioTest` của UNI-64 đạt 74/74, cả khi chạy toàn bộ `server/` (564/564, 01/11/2026, gồm T33 và U18) và khi chạy chung với ba lớp test của UNI-66 sau vòng review (127/127 = 35 + 18 + 74, 01/11/2026).

Ghi chú môi trường: test cần chạy với `SEED_WALLET_DEMO=false`. Khi biến này bật, seeder ví tạo ví trong cơ sở dữ liệu test và mọi lớp dựa trên `AuthScenarioSupport` không dọn được hành khách. Trên Git Bash cần đặt `MSYS2_ENV_CONV_EXCL=API_BASE_PATH`, vì Git Bash đổi `/api/v1` thành đường dẫn Windows.

### Đối chiếu spec

Chép từ `.vibe/UNI-66/SPECS.md` §6 (kết luận `KHỚP SPEC`, 01/11/2026), cột "Kết quả bước 4".

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| B1, B7, Q1 | `service/PassAllocation.java`; `domain/clearing/PassAllocationWindow.java`, `PassAllocationRouteLine.java` | T27, T29 | Đạt |
| B2, Q1 (a)(d), Q2 | `service/impl/TemporaryPassAllocation.java`; `repository/PassAllocationJdbcRepository.java` (`TAKEABLE`, `markIncluded`) | T16, T27, T28, T29, T33 | Đạt |
| B3, B4, Q3 (A) | `service/RideQuery.java`; `service/impl/NotConnectedRideQuery.java`; `domain/clearing/SingleRideFare.java` | U17 | Đạt |
| B5 | `FakePassAllocation`, `FakeRideQuery` (test) | U4–U13, U18, T20–T22, T26 | Đạt: chỉ trả số đã chốt (`REVIEW.md` dòng 16) |
| B8–B14, Q12, Q14, Q15 | `database/ClearingDemoSeeder.java`; `application.properties`; `.env.example` | T1–T4 | Đạt (T1–T4). B14 ghi ở `DELIVERY.md` tại bước 5 |
| B15–B19, Q5, Q7 | `SettlementRunServiceImpl.createMonthlyRun`; `SettlementNumbers.runNo` | T5–T10, U1, U2 | Đạt |
| B20, Q11 (c) | `SettlementRunController` (`@PreAuthorize SETTLEMENT:RUN` ×4) | T11 | Đạt |
| B21, B32, Q6, Q10 | `SettlementRunServiceImpl.calculateRun` | T12–T19, T33 | Đạt |
| B22–B27, B30, Q1 (b)(c), Q8, Q9 | `SettlementCalculator.calculate` (kiểm tổ chức bù trừ trước khi bỏ dòng 0 đồng, REVIEW F1) | T12–T14, T20, T22–T26, U4–U13, U18 | Đạt |
| B28 | `SettlementNumbers.statementNo` | T13, U3 | Đạt |
| B31, Q4 | `SettlementCalculator.inputDataHash` | T15, T21, T23, T24, U14–U16 | Đạt |
| B33 | `SettlementRunServiceImpl.writeStatements`, `writeLines` (sao kê trước, dòng có sẵn id sao kê) | T13 | Đạt |
| B34, B35, Q11 (a)(b) | `SettlementRunController`; `dto/*/clearing/*`; `SettlementRunMapper`; `OpenApiConfig` | T30, T31; `docs/api/chia-duyet.md` (`export=ok`, `check=ok`) | Đạt |
| B36 | `systemLogService.log` trong `createMonthlyRun`, `calculateRun` | T32 | Đạt |
| B6 | `docs/specs/architecture/03-giao-dien-module.md` §2.1 | Đọc tài liệu | Đạt khi đọc: chữ ký khớp `PassAllocation.java`, `RideQuery.java` |

Kết đoạn: kỳ tháng 10/2026 tạo ra `CLR-20261001-001`; tháng đó không có kỳ thứ hai. Tổng dòng `PASS_PRORATA` của mỗi nhà vận hành bằng tổng `AllocatedAmountVnd` của họ, và hai bài đã chốt đi vào kỳ đúng từng đồng.
