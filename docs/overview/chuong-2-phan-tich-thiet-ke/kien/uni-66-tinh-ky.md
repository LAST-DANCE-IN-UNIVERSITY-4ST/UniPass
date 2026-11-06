Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-66
Nguồn tham chiếu: `.vibe/UNI-66/SPECS.md`, `.vibe/UNI-66/PLAN.md`, `docs/database/08-revenue-clearing.md` §4.3–§4.10, §6, §7, `docs/specs/architecture/03-giao-dien-module.md` §2.1

# Chương 2 — Phân tích và thiết kế tạo và tính kỳ

## 2.1. Yêu cầu chức năng

| Ca sử dụng | Tác nhân | Yêu cầu |
|---|---|---|
| Tạo kỳ tháng | Người lập kỳ (`CLEARING_OPERATOR`) | UP-CLR-17, 23, 24 |
| Tính kỳ | Người lập kỳ, chỉ người đã tạo kỳ đó (Q6) | UP-CLR-02, 11, 12, 18, 21, 25 |
| Xem một kỳ, xem danh sách kỳ | Người lập kỳ | Q11 |
| Nạp dữ liệu demo | Người triển khai, bật `SEED_CLEARING_DEMO` | Q89–Q91, Q12, Q15 |

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ

| Quy tắc | Nguồn |
|---|---|
| Chỉ có kỳ `MONTHLY`, `REGULAR`. Được tạo kỳ cho tháng hiện tại theo giờ Việt Nam hoặc tháng đã qua; tháng chưa tới bị từ chối | UP-CLR-24, Q7 |
| Mỗi tháng một kỳ `REGULAR` chưa `VOID`; tạo kỳ thứ hai bị từ chối | UP-CLR-17 |
| `RunNo` = `CLR-<PeriodStart yyyyMMdd>-<số thứ tự 3 chữ số>`; `StatementNo` = `<RunNo>-<mã tổ chức>-V<version>` | UP-CLR-23, Q85 |
| Kỳ mới ở `DRAFT`, version 1, mã băm 64 chữ số `0` (chưa tính), các tổng bằng 0, người lập = người tạo | Q5 |
| Chỉ người tạo kỳ được tính kỳ; chỉ tính được kỳ đang `DRAFT` | Q6, Q10 |
| Kỳ nhận cửa sổ phân bổ `CALCULATED` chưa thuộc kỳ nào, có `WindowEnd` trong kỳ. Bỏ qua `CALCULATING`, `VOID`, và cửa sổ đã thuộc kỳ khác | UP-CLR-11, Q1 (a) |
| Cửa sổ `UNALLOCATED_POOL`: kỳ nhận (băm, đánh dấu) nhưng không ra dòng. Cửa sổ `DIRECT_SCOPE_ROUTE`: dừng tính kỳ | Q1 (b)(c) |
| Mỗi dòng phân bổ có tiền thành một dòng `PASS_PRORATA`, `PASSENGER_FARE`, `CR`, giữ nguyên số tiền | Q8 (a) |
| Mỗi dòng cước vé lượt (tổ chức, tuyến, ngày) có tiền thành một dòng `SINGLE_RIDE`, ghi `SourceRideBusinessDate` | UP-CLR-02, Q83, Q8 (b) |
| Dòng 0 đồng không ghi. `RideId` của dòng cước 0 đồng vẫn vào mã băm | V11 `CK AmountVnd > 0`, Q8 (a)(b) |
| Dòng phân bổ hay dòng cước vé lượt của tổ chức không tham gia bù trừ thì dừng tính kỳ (422), kể cả dòng 0 đồng: kiểm tổ chức trước, rồi mới bỏ dòng 0 đồng | Q9 (A) |
| Mỗi tổ chức `IsSettlementParty` một sao kê `DRAFT`, kể cả khi bằng 0. Gross = tổng dòng `CR`; trợ giá, tiền mặt, khấu trừ = 0; Net = Gross + trợ giá − tiền mặt − khấu trừ | UP-CLR-12, 18, 25, Q8 (c) |
| Tổng kỳ: Gross và Net là tổng của các sao kê; ba tổng còn lại bằng 0. Không làm tròn ở bước nào | Q8 (d) |
| `InputDataHash` = SHA-256 của các dòng `A:<PassAllocationId>` (sắp theo chữ) rồi `R:<RideId>` (sắp theo số), nối bằng xuống dòng, UTF-8, hex chữ thường | UP-CLR-21, Q82, Q4 |
| Đánh dấu các cửa sổ đã nhận là `INCLUDED_IN_SETTLEMENT` của kỳ. Có cửa sổ đã đổi thì cả lần tính hủy | Q81, Q1 (d) |

### 2.2.2. Yêu cầu hệ thống

- Tính kỳ là một giao dịch: lỗi ở bất kỳ bước nào thì kỳ vẫn ở `DRAFT` và không ghi gì (PLAN §2.1).
- Kỳ được khóa (`select … for update`) trong lúc tính, nên hai lần tính cùng lúc không cùng qua được bước kiểm `DRAFT`. Hai lần tạo kỳ cùng tháng cùng lúc bị unique của V20 chặn, trả 409.
- Mọi API cần quyền `SETTLEMENT:RUN`. Hai API đọc kỳ (`GET /settlement-runs`, `GET /settlement-runs/{id}`) đã chuyển sang `SETTLEMENT:READ` có lọc theo tổ chức ở UNI-73 (05/11/2026), thay cho Q11 (c).
- Ghi `tblSystemLog` khi tạo và khi tính kỳ.

## 2.3. Phân tích

### 2.3.1. Phân tích tĩnh

```mermaid
erDiagram
  tblPassAllocation ||--o{ tblPassAllocationLine : "dòng theo tuyến (Thu)"
  tblPassAllocation ||--o{ tblSettlementLine : "nguồn PASS_PRORATA"
  tblSettlementRun ||--o{ tblOperatorStatement : "1 sao kê / tổ chức / version"
  tblSettlementRun ||--o{ tblSettlementLine : "dòng kỳ"
  tblOperatorStatement ||--o{ tblSettlementLine : "gom"
  tblOrganization ||--o{ tblOperatorStatement : "IsSettlementParty"
```

### 2.3.2. Phân tích động

```mermaid
sequenceDiagram
  actor M as Người lập (FMC-003)
  participant C as SettlementRunController
  participant S as SettlementRunServiceImpl
  participant P as PassAllocation
  participant R as RideQuery
  participant K as SettlementCalculator
  participant DB as PostgreSQL
  M->>C: POST /settlement-runs/{id}/calculations
  C->>S: calculateRun(id)
  S->>DB: khóa kỳ, kiểm người tạo và DRAFT
  S->>P: windowsForRun(id, PeriodStart, PeriodEnd)
  S->>R: singleRideFares(PeriodStart, PeriodEnd)
  S->>K: calculate(cửa sổ, cước, tổ chức bù trừ)
  K-->>S: dòng, số sao kê, tổng, id nhận
  S->>DB: ghi sao kê DRAFT, rồi dòng kỳ (có sẵn id sao kê)
  S->>K: inputDataHash(id phân bổ, id chuyến)
  S->>DB: ghi tổng, hash, CALCULATED
  S->>P: markIncluded(id, id phân bổ)
  S-->>C: kỳ, sao kê, dòng
```

## 2.4. Thiết kế

### 2.4.1. Lớp thiết kế

| Tầng | Lớp |
|---|---|
| Controller | `SettlementRunController` (`/settlement-runs`) |
| Service | `SettlementRunService`, `SettlementRunServiceImpl` |
| Calculator (thuần) | `SettlementCalculator` (`calculate`, `inputDataHash`), `SettlementNumbers` (`runNo`, `statementNo`) |
| Giao diện module | `PassAllocation` (Tuấn Anh), `RideQuery` (Bảo); bản tạm `TemporaryPassAllocation`, `NotConnectedRideQuery` |
| Repository | `PassAllocationJdbcRepository` (SQL của bản tạm); thêm hàm cho `SettlementRunRepository`, `OperatorStatementRepository`, `SettlementLineRepository`, `OrganizationRepository` |
| Kiểu dữ liệu | `domain/clearing`: `PassAllocationWindow`, `PassAllocationRouteLine`, `SingleRideFare`, `SettlementParty`, `SettlementCalculation`; enum `AllocationBucket` |
| DTO, mapper | `CreateSettlementRunRequest`; `SettlementRunSummaryResponse`, `SettlementRunDetailResponse`, `OperatorStatementResponse`, `SettlementLineResponse`; `SettlementRunMapper` (MapStruct) |
| Seeder | `ClearingDemoSeeder` |

Bản tạm `PassAllocation` đọc `tblPassAllocation` bằng SQL và không tạo entity JPA, để bảng vẫn thuộc Tuấn Anh (Q2).

### 2.4.2. Lược đồ cơ sở dữ liệu

UNI-66 không đổi lược đồ. Cột được ghi:

| Bảng | Cột | Giá trị |
|---|---|---|
| `tblSettlementRun` | `RunNo`, `RunType`, `PeriodType`, `PeriodStart`, `PeriodEnd`, `RunVersion`, `Status`, `InputDataHash`, `FormulaVersion`, năm cột tổng, `CalculatedBy`, `CalculatedAt` | Theo §2.2.1. `FormulaVersion` = `DTI_QD3316_2025_v1` |
| `tblOperatorStatement` | `StatementNo`, `RunVersion`, `OrganizationId`, năm số tiền, `Status = DRAFT` | |
| `tblSettlementLine` | `RunVersion`, `OperatorStatementId`, `OrganizationId`, `RouteId`, `RevenueClass`, `FundingSource = PASSENGER_FARE`, `Direction = CR`, `AmountVnd`, `SourcePassAllocationId` hoặc `SourceRideBusinessDate` | |
| `tblPassAllocation` (Thu) | `Status = INCLUDED_IN_SETTLEMENT`, `SettlementRunId` | Qua `PassAllocation.markIncluded` |

Dữ liệu demo (`ClearingDemoSeeder`, `CreatedBy = SYSTEM`):

| Bảng | Dòng |
|---|---|
| `tblRoute` (Bảo) | `DEMO-BUS-01` (`BUS_CITY`), `DEMO-METRO-01` (`METRO_LINE`) |
| `tblPassenger` (Bảo) | Một hành khách demo không tài khoản đăng nhập, `VerificationLevel = NONE` (Q15) |
| `tblTransitAccount`, `tblPassengerTicket` (Tuấn Anh) | Một ví `STORED_VALUE`; hai vé tháng `DEMO-CLR-300K`, `DEMO-CLR-500K`, ghi cả ví và hành khách |
| `tblPassAllocation`, `tblPassAllocationLine` (Tuấn Anh) | Cửa sổ 01/10–30/10/2026. Bài 300.000đ: metro 44 lượt, 352.000 m, 216.585; buýt 44 lượt, 264.000 m, 83.415. Bài 500.000đ: buýt 20 lượt, 50.000 m, 209.924; metro 10 lượt, 40.000 m, 290.076 (08 §7) |

### 2.4.3. Thay đổi so với thiết kế gốc

Không bảng hay cột nào bị xóa, đổi tên hay chuyển chủ. Có hai điểm khác dự kiến ban đầu:

| Điểm | Lý do | Câu |
|---|---|---|
| Hai vé demo gắn một hành khách và một ví demo, thay vì không gắn ai | Trigger V08 bắt vé `MULTI_MONTH` phải có ví | Q15 |
| Bản tạm `RideQuery` trả rỗng | Seeder không ghi `tblRide`, và luật chuyến nào được tính thuộc Bảo | Q3, Q90 |

Kết đoạn: kỳ chỉ chép và cộng số của hai phân hệ cung cấp, nên phép chia và làm tròn chỉ nằm ở phân hệ Thu, còn kỳ giữ được tổng khớp đến từng đồng.
