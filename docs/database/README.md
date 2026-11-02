# UniPass – Thiết kế CSDL (PostgreSQL)

Hệ thống AFC liên thông + bù trừ doanh thu GTCC Hà Nội. Tài liệu này là **mục lục + quy ước chung**; chi tiết từng domain nằm ở các file đánh số bên dưới.

> **Căn cứ nghiệp vụ:** [QĐ 3316/QĐ-UBND ngày 27/06/2025](can-cu-qd-3316.md), đính chính bởi QĐ 3553/QĐ-UBND ngày 30/06/2025, và thông báo triển khai vé điện tử liên thông từ 01/09/2026 trên trang Sở Xây dựng. Quy trình thẻ vé TRAMOC trên [vedientuonline.com.vn](https://vedientuonline.com.vn/) và thông cáo Trung tâm QL&ĐH GT (một tài khoản, thẻ ảo hoặc vật lý, tạm giữ cước bus đến cuối tuyến). Đánh giá độ khớp và phạm vi làm kịp 20/11: [00-danh-gia-va-pham-vi.md](00-danh-gia-va-pham-vi.md). Spec từng task code: [../specs/README.md](../specs/README.md). Agent 5 bước: [../agent/orchestrator.md](../agent/orchestrator.md).

> Mọi mục đánh dấu **[Q#]** là giả định chờ xác nhận ở mục 8.

## 1. Danh sách file theo domain

| File | Domain | Số bảng |
|---|---|---|
| [00-danh-gia-va-pham-vi.md](00-danh-gia-va-pham-vi.md) | Đối chiếu văn bản/TRAMOC và phạm vi code đến 20/11 | — |
| [01-iam-rbac.md](01-iam-rbac.md) | Định danh đăng nhập, phân quyền RBAC, OTP, phiên | 12 |
| [02-organization-network.md](02-organization-network.md) | Tổ chức, tuyến, điểm dừng/ga, thiết bị AFC, phương tiện | 12 |
| [03-passenger-identity-entitlement.md](03-passenger-identity-entitlement.md) | Hành khách, giấy tờ, đối tượng ưu tiên/miễn phí | 7 |
| [04-fare-product-catalog.md](04-fare-product-catalog.md) | Quy tắc giá, sản phẩm vé, bảng giá, điều chỉnh giá ΔG | 7 |
| [05-account-wallet.md](05-account-wallet.md) | Tài khoản giao thông, phương tiện thanh toán, số dư, sổ cái | 5 |
| [06-ticket-sales.md](06-ticket-sales.md) | Ca bán vé, đơn hàng, thanh toán, vé đã phát hành, đăng ký thẻ vật lý | 6 |
| [07-afc-events-rides.md](07-afc-events-rides.md) | Sự kiện thô, quẹt, chuyến đi, điều chỉnh sau khóa, blacklist, chốt ngày | 6 |
| [08-revenue-clearing.md](08-revenue-clearing.md) | Phân bổ DTi, vé miễn phí, bù trừ, duyệt 2 cấp, chi trả | 13 |
| [09-dispute-notification-report.md](09-dispute-notification-report.md) | Khiếu nại, thông báo, báo cáo | 9 |
| [10-ai.md](10-ai.md) | Registry model, gợi ý vé, gian lận, insight bù trừ, dự báo, what-if | 9 |
| [11-system-audit.md](11-system-audit.md) | Audit, outbox, idempotency, tham số, sequence, job, dead-letter | 8 |

Tổng: **~93 bảng** trong thiết kế đầy đủ (trên giấy). Phạm vi code P0 đến 20/11 chỉ 44 bảng, xem [00-danh-gia-va-pham-vi.md](00-danh-gia-va-pham-vi.md) §3. (Bản Notion cũ 27 bảng; tăng do tách thực thể bị gộp sai, sổ cái bất biến, staging AFC, dual-control bù trừ – chi tiết trong từng file.)

Mỗi file domain gồm đủ: phạm vi nghiệp vụ → ER Mermaid → chiến lược ID → cột từng `tbl…` → bảng quan hệ 1–1 / 1–n / n–n (đã phân rã) → quy tắc vận hành / RBAC liên quan.

## 2. Quy ước đặt tên

| Đối tượng | Quy ước | Ví dụ |
|---|---|---|
| Bảng | `tbl` + PascalCase, **số ít** | `tblPassenger`, `tblRideAdjustment` |
| Bảng nối n–n | `tbl` + tên nghiệp vụ nếu có thuộc tính riêng, ngược lại `tbl` + `A` + `B` | `tblRolePermission`, `tblRouteVariantStop` |
| Cột | PascalCase | `FareMediumId`, `AmountVnd` |
| Khóa chính | `<Entity>Id` (không dùng `Id` trần để JOIN dễ đọc) | `PassengerId` |
| Khóa ngoại | **trùng tên** cột khóa chính được tham chiếu; nếu có nhiều FK cùng bảng thì thêm vai trò phía trước | `OriginStopId`, `DestinationStopId` → `tblStop.StopId` |
| Cờ boolean | tiền tố `Is`/`Has` | `IsActive` |
| Mã nghiệp vụ | hậu tố `Code`, `No` (số chứng từ) | `RouteCode`, `OrderNo` |
| Ràng buộc/Index | `PK_`, `FK_<con>_<cha>_<cột>`, `UX_` (unique), `IX_`, `CK_`, `EX_` (exclusion) | `UX_tblPassengerIdentity_Type_Hash` |

PostgreSQL tự hạ chữ thường với định danh không đặt trong dấu nháy (`tblPassenger` → `tblpassenger`). **Không dùng `"..."`** trong DDL/ORM để tránh phân biệt hoa/thường; ORM (JPA/SQLAlchemy) cấu hình naming strategy tương ứng.

## 3. Kiểu dữ liệu chuẩn

| Loại | Kiểu | Lý do |
|---|---|---|
| Tiền (VND) | `bigint`, hậu tố `Vnd` | VND không có đơn vị lẻ; tránh `numeric`/`float` sai số. Phép chia (phân bổ) dùng số nguyên + **phương pháp phần dư lớn nhất** |
| Cự ly | `int` **mét**, hậu tố `M` | Tránh sai số km thập phân; công thức dùng `meters * PerKmVnd / 1000` |
| Trọng số phân bổ | `bigint` đơn vị **milli-VND** (`a·Base·1000 + b_m·PerKm`) | Toàn bộ DTi tính bằng số nguyên, tái lập chính xác |
| Thời điểm | `timestamptz` (UTC) | Hiển thị đổi sang `Asia/Ho_Chi_Minh` ở tầng ứng dụng |
| Ngày vận hành | `date` hậu tố `BusinessDate` | Chuyến qua nửa đêm tính vào ngày lên xe; là khóa partition và mốc chốt bù trừ |
| Khoảng hiệu lực | `daterange`/`tstzrange` + `EXCLUDE USING gist` | Chặn chồng lấn giá/quy tắc ngay tại DB (cần `btree_gist`) |
| Enum nghiệp vụ | `varchar(n)` + `CHECK (... IN (...))` | Dễ đọc, đổi bằng migration; bảng fact rất lớn dùng `smallint` + từ điển mã trong tài liệu |
| Dữ liệu linh hoạt | `jsonb` | Chỉ cho payload thô, giải thích AI, tham số; **không** để dữ liệu cần JOIN/ràng buộc vào jsonb |

## 4. Chiến lược ID (quan trọng nhất cho vận hành tối ưu)

Mỗi bảng thuộc đúng **một lớp ID** dựa trên: số dòng, tốc độ ghi, có lộ ra ngoài không, có sinh ở thiết bị offline không.

| Lớp | Kiểu PK | Dùng cho | Lý do chọn |
|---|---|---|---|
| **R – Danh mục (Reference)** | `smallint`/`int` `GENERATED ALWAYS AS IDENTITY` + `...Code` UNIQUE | Role, Permission, Organization, Route, Stop, Device, FareRule, TicketProduct… (< vài chục nghìn dòng) | FK nhỏ 2–4 byte → mọi bảng fact (hàng trăm triệu dòng) tiết kiệm bộ nhớ index; JOIN nhanh. Tham chiếu giữa môi trường (seed, test) dùng **`Code`**, không dùng số `Id` |
| **E – Thực thể nghiệp vụ** | `uuid` **v7** (sinh ở ứng dụng; PG 18 có `uuidv7()`) | Passenger, TransitAccount, FareMedium, TicketOrder, PassengerTicket, Payment, SettlementRun, Dispute, UserAccount | Khó đoán (chống IDOR, không lộ quy mô), sinh phân tán không cần chờ DB, **sắp theo thời gian** nên B-tree ít phân mảnh (khác UUIDv4). Không dùng số điện thoại/CCCD làm khóa |
| **F – Fact khối lượng lớn** | `bigint` identity + **partition theo `BusinessDate`** (khóa chính **ghép** `(XxxId, BusinessDate)`) | TapEvent, Ride, LedgerEntry, RawEvent, AuditLog, Notification | Ghi tuần tự, index gọn (8 byte), dễ drop/archive partition. PG yêu cầu khóa duy nhất của bảng partition phải chứa cột partition |
| **D – Khóa tự nhiên từ thiết bị** | `(DeviceId, DeviceSeq, BusinessDate)` UNIQUE | TapEvent | Thiết bị offline gửi lại cùng sự kiện → chống trùng (idempotent) mà không cần ID từ server |
| **J – Bảng nối** | Khóa ghép từ 2 FK (+ cột phân biệt nếu có thể lặp) | RolePermission, RouteVariantStop… | Không tạo ID dư; PK ghép chính là ràng buộc duy nhất |
| **S – Subtype dùng chung PK** | PK = FK tới bảng cha | `tblStaff.StaffId = tblUserAccount.UserAccountId` | Quan hệ 1–1 thật sự, không có ID thứ hai |
| **H – Số chứng từ (human)** | cột riêng `...No`, **không phải PK** | `OrderNo`, `RunNo`, `DisputeNo`, `TicketNo` | Đọc/đối soát được, sinh từ `tblNumberSequence` theo tiền tố-năm-tháng; có thể đổi định dạng mà không đụng khóa |

**Code P0 (23/10/2026, UNI-13 Q71c):** lớp E sinh bằng UUID **v4** của Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`), không phải v7. Cột vẫn kiểu `uuid`, vẫn khó đoán, nhưng không sắp theo thời gian. Người dùng chọn cách này để không thêm thư viện hay lớp sinh ID riêng. Các chỗ ghi "UUIDv7" trong từng domain là thiết kế đầy đủ; bản code P0 theo câu này.

**Quyết định kèm theo**

1. **Phân quyền chứ không giấu ID.** Bảng lớp F dùng ID tuần tự (đoán được) nên **mọi truy vấn API phải ràng buộc theo chủ sở hữu** (`TransitAccountId` của token). Không dùng ID để bảo mật.
2. **FK vật lý vs FK logic.** FK tới bảng partition cần khóa ghép + tốn chi phí ghi. Quy ước: *FK vật lý* cho bảng danh mục/thực thể; *FK logic* (không tạo constraint, có job đối soát hằng đêm) giữa các bảng fact lớp F với nhau (Ride→TapEvent, LedgerEntry→Ride). Trong tài liệu từng domain mỗi quan hệ ghi rõ "vật lý" hoặc "logic".
3. **Snapshot thay vì JOIN lịch sử.** Fact lưu sẵn giá trị tại thời điểm xảy ra (`FareRuleId`, `OrganizationId`, `PassengerId`, `PriceVnd`) để tính lại/kiểm toán đúng dù danh mục sau đó đổi.
4. **Idempotency** cho mọi lệnh ghi tiền: khóa idempotency nằm ở `tblIdempotencyKey` (không partition) thay vì UNIQUE trên bảng partition (UNIQUE bị giới hạn trong từng partition).
5. **Không tái sử dụng/không xóa vật lý** bản ghi tài chính. Xóa mềm (`IsDeleted`/`Status`) chỉ cho danh mục.

## 5. Cột audit chuẩn

| Ký hiệu | Cột | Áp dụng |
|---|---|---|
| **AC-FULL** | `CreatedAt timestamptz NN default now()`, `CreatedBy uuid NN` (→`tblUserAccount`, job dùng tài khoản `SYSTEM`), `UpdatedAt`, `UpdatedBy`, `RowVersion int NN default 1` (khóa lạc quan) | Bảng danh mục, thực thể có thể sửa |
| **AC-MIN** | `CreatedAt` (+`CreatedBy` nếu có tác nhân) | Bảng fact bất biến (append-only) |
| **AC-NONE** | Không | Bảng nối thuần; bảng cache dẫn xuất |

Thay đổi quan trọng ghi thêm vào `tblAuditLog` (domain 11), không chỉ dựa vào `UpdatedBy`.

## 6. Quy tắc quan hệ & phân rã n–n

| Quan hệ | Cách hiện thực |
|---|---|
| **1–1 bắt buộc** | Subtype dùng **chung PK** (lớp S). Tách bảng 1–1 chỉ khi *tần suất ghi khác nhau* (vd `tblTransitAccount` ↔ `tblAccountBalance`) hoặc *dữ liệu nhạy cảm cần cô lập* (`tblPassengerIdentity`) |
| **1–1 tùy chọn** | FK nullable + `UNIQUE` (vd `tblPassengerTicket.SupplementOfTicketId`) |
| **1–n** | FK ở bảng "n"; luôn có index trên cột FK (PG không tự tạo). `ON DELETE RESTRICT` mặc định; `CASCADE` chỉ cho chi tiết thuần (vd dòng đơn hàng khi hủy đơn nháp) |
| **n–n** | **Luôn phân rã** thành bảng trung gian. Nếu quan hệ có **thuộc tính** (thời hạn hiệu lực, thứ tự, tỷ lệ) → bảng trung gian là *thực thể liên kết*, PK ghép hoặc PK riêng nếu bị tham chiếu tiếp; nếu quan hệ *thay đổi theo thời gian* → thêm `ValidFrom/ValidTo` + ràng buộc `EXCLUDE` chống chồng lấn |
| **Tự tham chiếu** | `ParentXxxId` (cây, 1–n) hoặc bảng nối hai FK cùng trỏ một bảng (n–n, vd `tblGuardianLink`) |
| **Quan hệ loại trừ (exclusive arc)** | Một cột tham chiếu "một trong nhiều bảng" → dùng nhiều cột FK nullable + `CHECK (num_nonnulls(...) = 1)`; không dùng cặp `RefType/RefId` mơ hồ |

### Các n–n chính của hệ thống và cách phân rã

| n–n | Bảng trung gian | Thuộc tính của quan hệ |
|---|---|---|
| Role ↔ Permission | `tblRolePermission` | `GrantedAt` |
| UserAccount ↔ Role | `tblUserRole` | phạm vi tổ chức, hiệu lực |
| Role ↔ Role (xung đột) | `tblRoleConflict` | tách nhiệm vụ (maker≠checker) |
| Route ↔ Organization | `tblRouteOperator` | hiệu lực, tỷ lệ chia khi liên doanh |
| RouteVariant ↔ Stop | `tblRouteVariantStop` | thứ tự, cự ly tích lũy (PK gồm `SeqNo` vì tuyến vòng có thể qua 1 điểm 2 lần) |
| Vehicle ↔ RouteVariant | `tblVehicleAssignment` | khoảng thời gian chạy tuyến, tài xế |
| Passenger ↔ EntitlementType | `tblPassengerEntitlement` | trạng thái duyệt, hiệu lực, giấy tờ |
| Passenger ↔ Passenger (người giám hộ) | `tblGuardianLink` | quan hệ, hiệu lực |
| FareMedium ↔ TransitAccount (theo thời gian) | `tblFareMedium.TransitAccountId` (hiện tại) + `tblMediumBindingHistory` (lịch sử) | `ValidDuring` |
| TicketOrder ↔ TicketProduct | `tblTicketOrderLine` | số lượng, giá chốt |
| Dispute ↔ Ride/LedgerEntry/SettlementRun | `tblDisputeItem` | số tiền khiếu nại/chấp nhận |
| FraudAlert ↔ Ride | `tblFraudAlertRide` | vai trò của chuyến trong cảnh báo |
| Report ↔ người nhận | `tblReportRecipient` | trạng thái gửi |
| SettlementRun ↔ vai trò duyệt | `tblApprovalPolicy` + `tblSettlementApproval` | thứ tự bước |

## 7. Sơ đồ phụ thuộc giữa các domain

```mermaid
flowchart LR
  IAM[01 IAM-RBAC] --> ORG[02 Organization & Network]
  IAM --> PAX[03 Passenger & Entitlement]
  ORG --> FARE[04 Fare & Product]
  PAX --> ACC[05 Account & Ledger]
  FARE --> SALE[06 Ticket Sales]
  ACC --> SALE
  ORG --> AFC[07 AFC Events & Rides]
  ACC --> AFC
  SALE --> AFC
  PAX --> AFC
  FARE --> AFC
  AFC --> CLR[08 Revenue Clearing]
  SALE --> CLR
  FARE --> CLR
  AFC --> DSP[09 Dispute / Notification / Report]
  CLR --> DSP
  AFC --> AI[10 AI]
  CLR --> AI
  SYS[11 System / Audit] -.-> IAM
  SYS -.-> CLR
```

Nguyên tắc: mũi tên là phụ thuộc FK. **Domain 10 (AI) chỉ đọc**, không có FK từ bảng tiền (06, 07, 08) trỏ về AI → AI không thể làm sai số tiền, chỉ đề xuất.

## 8. Giả định cần xác nhận (liên kết với sheet QA)

| # | Nội dung | Ảnh hưởng thiết kế |
|---|---|---|
| Q1 | Đã có số: 3316/QĐ-UBND ngày 27/06/2025, đính chính bởi 3553/QĐ-UBND ngày 30/06/2025. Giá metro theo thời gian lấy bản 3553. Xem [can-cu-qd-3316.md](can-cu-qd-3316.md) | `tblLegalDocument` trạng thái `OFFICIAL` |
| Q2 | Vé dài hạn 2–12 tháng: phân bổ khi hết hạn hay theo từng tháng. Theo [srs-08](../specs/kien/srs-08-bu-tru.md) §5.1: vé dài hạn ngoài phạm vi sản phẩm; nếu sau này bán, đề xuất dùng luật Q14 | `tblPassAllocation.WindowStart/End`, `IsProvisional` |
| Q3 | Doanh thu vé miễn phí chia về tuyến theo cách nào (QĐ chỉ nêu tổng) | `tblFreeTicketAllocationLine` – đang đề xuất pool theo DTi của nhóm dùng thẻ miễn phí |
| Q4 | Tuấn Anh hiểm và phí trung gian thanh toán có khấu trừ trước khi chia | `tblDeductionRule` |
| Q5 | Vé thời gian không đi lần nào: tiền thuộc về ai | `AllocationBucket = 'UNALLOCATED_POOL'` |
| Q6 | Điện tử không làm tròn nghìn. Tiền mặt buýt: lên → cuối tuyến, làm tròn lên nghìn. Tiền mặt metro: cặp ga, làm tròn lên nghìn (Phụ lục III QĐ 3316) | `RoundingUnitVnd = 1` cho điện tử; `DistanceBasis` metro tiền mặt là cặp ga |
| Q7 | Công thức vé bổ sung khi đi quá chặng | `tblRide.SupplementTicketId`; hiện giả định chênh lệch cước |
<<<<<<< Updated upstream
| Q8 | Vé thời gian quên quẹt ra: tính `b` thế nào | `tblRide.DistanceSource` |
| Q9 | Mốc khóa dữ liệu trễ (thiết bị offline) | `tblSystemParameter: LATE_DATA_GRACE_DAYS`, `tblBusinessDateLock` |
| Q10 | "Người dùng vé tháng" trong công thức vé miễn phí gồm nhóm nào | `tblFreeTicketMonthlyCalc.CohortDefinition` |
| Q11 | Đã trả lời một phần 28/10/2026 (UNI-27 Q10): **có** trả theo lượt bằng ví cho buýt điện tử (hold, release) và metro (charge); vé lượt tại quầy và tiền mặt chưa chốt. **30/10/2026 (UNI-55):** "Bỏ không làm dòng tiền mặt". Bù trừ không sinh `CASH_OFFSET`, `CashCollectedVnd` bằng 0, Kiên không gọi `SalesQuery` lấy tiền mặt. Luật cước tiền mặt không đổi. Vé lượt tại quầy vẫn chưa chốt. Câu hỏi gốc: demo có vé lượt tại quầy và trả theo lượt bằng ví khi đi buýt không. [00 §3](00-danh-gia-va-pham-vi.md) ghi không bán vé lượt, nhưng bài kiểm tra buýt 6 km và UP-SALE-04 cần | `tblLedgerEntry` `FARE_HOLD`/`FARE_RELEASE` qua API, `tblSettlementLine` `SINGLE_RIDE`, `CASH_OFFSET` |
=======
| Q8 | Đã trả lời 30/10/2026 (UNI-58 Q4): ví buýt quên xuống — `DistanceM`/`FareWeightMilli` = cự ly hold (lên→terminal), không release. Vé tháng và miễn phí/RING1 — demo **không** suy luận quên xuống (chuyến `OPEN`, không vào DTi) | `tblRide.DistanceSource`, `ExitInferred` |
| Q9 | Đã trả lời 30/10/2026 (UNI-58 Q15 a): demo không nhận tap muộn; không code `LATE_DATA_GRACE_DAYS` / khóa ngày. Bảng khóa ngày vẫn trên giấy | `tblSystemParameter: LATE_DATA_GRACE_DAYS`, `tblBusinessDateLock` |
| Q10 | Đã trả lời 30/10/2026 (UNI-58 Q16 a): cohort «người dùng vé tháng» — designed, not built; không chốt đợt này | `tblFreeTicketMonthlyCalc.CohortDefinition` |
| Q11 | Đã trả lời đủ 30/10/2026: **có** trả theo lượt bằng ví (UNI-27 Q10); **UNI-58 Q6 (a)** demo **không** tiền mặt và **không** vé lượt tại quầy (chỉ ví + vé thời gian). [00 §3](00-danh-gia-va-pham-vi.md) không bán vé lượt | `tblLedgerEntry` `FARE_HOLD`/`FARE_RELEASE`; không `CASH_OFFSET` trong demo |
>>>>>>> Stashed changes
| Q12 | Đã trả lời 17/10/2026: năm tổ chức seed: Trung tâm QL&ĐH (`CLEARING_CENTER`), Sở Xây dựng (`REGULATOR`), Sở Tài chính (`FINANCE_AUTHORITY`), Transerco (`BUS_OPERATOR`), Metro (`METRO_OPERATOR`). Tài khoản nhân viên chỉ có qua seed (Q27). Danh sách ở [srs-01](../specs/kien/srs-01-dang-nhap.md) §3.3 | `tblOrganization`, `tblOperatorStatement` (một dòng mỗi tổ chức), duyệt hai cấp |
| Q13 | `tblApprovalPolicy` không có trong P0. Hai bước duyệt viết cứng trong service hay thêm bảng. **Đã trả lời 30/10/2026 (UNI-55):** viết cứng. **Đổi cùng ngày bằng Q100:** đưa `tblApprovalPolicy` vào P0, thêm cột `AppliesWhen`, service đọc bảng | `tblApprovalPolicy`, `tblSettlementApproval.ApprovalPolicyId`, danh sách P0 thành 46 bảng |
| Q14 | Đã trả lời 17/10/2026: vé thời gian nằm trong hai tháng thì chia giá theo số ngày hiệu lực trong mỗi tháng, rồi DTi trên chuyến của tháng đó | `tblPassAllocation.WindowStart/End`, `PricePaidVnd` |
| Q15 | Đã trả lời 17/10/2026: P0 giữ hai cấp duyệt, không thêm bước Sở Tài chính | `tblSettlementApproval.StepNo` |
| Q16 | Đã trả lời 17/10/2026: nhà vận hành xác nhận sao kê, chặn trình duyệt, từ chối kèm lý do thì run về `DRAFT`. Mỗi `RunVersion` một bộ sao kê và dòng kỳ, version cũ giữ nguyên số và lý do | `tblOperatorStatement.RunVersion`, `Confirmed*`, `tblSettlementLine.RunVersion`, `STATEMENT:CONFIRM` |
| Q18 | Đã trả lời 17/10/2026: sao kê hiện số lượt (aᵢ) và km (bᵢ) theo tuyến | Đọc từ `tblPassAllocationLine` |
| Q20–Q22 | Đã trả lời 17/10/2026: khóa 5 lần / 15 phút, mở bằng OTP. Không refresh token, thời hạn ở `.env`. Seed đủ 10 vai trò. Sửa 22/10/2026 (UNI-11): sai OTP đăng nhập nhân viên cũng tính vào lần khóa (Q39), thêm vai trò thứ 11 `ORG_ADMIN` (Q37) | `tblUserAccount`, seed `tblRole` |
| Q23 | Đã trả lời 17/10/2026: OTP quên mật khẩu 6 số, hạn 3 phút, sai 5 lần thì hủy, gửi bằng cổng `OtpSender`. Sửa 22/10/2026 (UNI-11, Q54): mã vẫn trên `tblMfaFactor`, thêm mục đích và bộ đếm gửi lại, mail dev qua Mailpit | `tblMfaFactor.Destination`, `OtpPurpose`, `OtpHash`, `OtpSendCount` |
| Q25 | Đã trả lời 17/10/2026: đăng xuất không thu hồi token. **Thay 22/10/2026 (UNI-11, Q40):** phiên máy chủ, đăng xuất thu hồi ngay | `tblUserSession` |
| Q37–Q60 | 22–23/10/2026 (UNI-11): admin tổ chức `ORG_ADMIN`, OTP mỗi lần đăng nhập nhân viên, phiên máy chủ bằng Spring Session JDBC (`tblUserSession`, `tblUserSession_ATTRIBUTES` thay `tblRefreshToken`), hành khách đăng ký bằng email, chính sách mật khẩu. Chi tiết và các câu còn chờ ở [srs-01](../specs/kien/srs-01-dang-nhap.md) §5.1 | `tblRole`, `tblMfaFactor`, `tblUserSession`, `UX (LoginIdentifier)` toàn bảng (Q80: một endpoint đăng nhập chung, một email một tài khoản) |
| Q81–Q91 | Đã trả lời 30/10/2026 (UNI-55): `PassAllocation` có hàm đánh dấu phân bổ đã vào kỳ (Tuấn Anh viết bản thật); `InputDataHash` là SHA-256 các id đầu vào; `SINGLE_RIDE` theo (tổ chức, tuyến, ngày); kỳ bị duyệt từ chối lưu `REJECTED`, bắt buộc tính lại, lý do bắt buộc; `RunNo` theo `PeriodStart`, `StatementNo` = `<RunNo>-<mã tổ chức>-V<version>`; chỉ kỳ `MONTHLY`; mọi tổ chức bù trừ có sao kê; kỳ `ADJUSTMENT` chưa làm; dữ liệu demo của task khác seed tạm. Chi tiết ở [srs-08](../specs/kien/srs-08-bu-tru.md) §5.1, nhật ký ở [08](08-revenue-clearing.md) §9 | `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval.Comment`, `tblPassAllocation.Status`, `SettlementRunId` |
| Q93–Q100 | Đã trả lời 30/10/2026 (UNI-55): Sở Tài chính (`FINANCE_APPROVER`, vai trò mới) cùng Sở Xây dựng duyệt cấp 2 khi kỳ có trợ giá, độc lập, thứ tự nào cũng được; nhà vận hành đính kèm tệp bằng chứng khi từ chối sao kê (bảng mới `tblStatementEvidence`, lưu trên đĩa); kiểm `InputDataHash` lúc trình và trước mỗi lượt duyệt; thêm trạng thái `LEVEL_1_APPROVED`, không thêm `FINALIZED`; có sao kê tranh chấp thì kỳ giữ `CALCULATED`; giữ các cột trạng thái đang có; người phải duyệt đọc từ `tblApprovalPolicy`. Q101: hash lệch khi đang chờ duyệt thì hệ thống tự chuyển kỳ sang `REJECTED`. Chi tiết ở [srs-08](../specs/kien/srs-08-bu-tru.md) §5.1, nhật ký ở [08](08-revenue-clearing.md) §9 | `tblApprovalPolicy`, `tblStatementEvidence`, `tblSettlementRun.Status`, `tblSettlementApproval.ApprovalPolicyId`, `tblRole` |
| Q19 | Đã trả lời 17/10/2026: đọc bản gốc QĐ 3680/QĐ-UBND ngày 16/07/2024, xem [can-cu-qd-3680.md](can-cu-qd-3680.md) | Vai trò `CLEARING_CENTER`, phân chia theo tuyến |
| Q24 | Đã trả lời 17/10/2026: access token 15 phút, ghi trong `.env`. **Thay 22/10/2026 (UNI-11, Q40):** phiên nhân viên 30 phút không thao tác, tối đa 8 giờ; hành khách 30 ngày; vẫn đọc từ `.env`. Phiên dùng Spring Session JDBC (Q60, 23/10/2026) | `tblUserSession.MAX_INACTIVE_INTERVAL`, `CREATION_TIME` |
