# Spec: UNI-15 — [Đo] Mạng lưới: seed tuyến/điểm ZoneCode + NetworkQuery

Status: `APPROVED` (2026-10-26, `approve 1`)
Database: `docs/database/02-organization-network.md`, `docs/database/00-danh-gia-va-pham-vi.md` §3–§4, `docs/database/01-iam-rbac.md` §3 (SYSTEM), `docs/database/04-fare-product-catalog.md` §1 (cự ly metro khóa cho bài giá)
P0: yes — sáu bảng mạng ở `00-danh-gia-va-pham-vi.md` §3 nhóm Mạng
SRS: `docs/specs/bao/srs-02-mang-luoi.md` (UP-NET-01..07)
Giao diện: `NetworkQuery` — `docs/specs/architecture/03-giao-dien-module.md`
Overview: chưa có trang chức năng (`docs/overview/00-muc-luc.md` trống) — sẽ viết ở bước 4

## 1. Behavior

Chỉ câu đã có nguồn. Chỗ docs im lặng → mục 4 Questions.

1. Hệ thống lưu tổ chức, tuyến, biến thể lộ trình, điểm dừng, thứ tự điểm trên biến thể, và thiết bị AFC (srs-02 UP-NET-01; 02 §4.1, §4.4, §4.6, §4.7, §4.8, §4.11; migration `V03__network.sql`).
2. `tblStop.ZoneCode` chỉ nhận `RING1` hoặc `OUTSIDE` (UP-NET-02; 02 §4.7).
3. Nhà vận hành của tuyến lấy từ `tblRoute.OrganizationId`. Lúc tạo chuyến (task quẹt sau) chụp vào `tblRide.OrganizationId`; đổi danh mục sau không sửa chuyến cũ (UP-NET-03; 02 §6.1). Task này cung cấp đọc `OrganizationId` theo tuyến qua `NetworkQuery`.
4. Cự ly giữa hai điểm trên cùng một biến thể = `|CumulativeDistanceM_xuống − CumulativeDistanceM_lên|` từ `tblRouteVariantStop`. Không dùng khoảng cách đường chim bay / GPS (UP-NET-05; 02 §6.3, §4.8).
5. Mỗi tuyến metro là một `tblRoute` + biến thể riêng; cự ly hai tuyến khác nhau không cộng một cước (UP-NET-06; 02 §6.4). Demo seed đúng một tuyến metro (`METRO_2A` theo ví dụ 02 §4.4).
6. Seed demo: 1 tuyến buýt `BUS_01` (Transerco), 1 tuyến metro `METRO_2A` (Metro); điểm theo Answer Q-SEED (Answer ghi nhận vượt «8–12» của UP-NET-07 / 00 §4). Ít nhất một điểm `RING1` (00 §1; srs-02 §1.5).
7. `ModeId` trên tuyến: `1` = BUS, `2` = METRO (02 §4.3–§4.4). Tuyến buýt demo: `IsSubsidized = true` (Answer Q-SEED; 02 §4.4).
8. Route code demo: `BUS_01`, `METRO_2A` (02 §4.4; Answer Q58).
9. Cự ly metro khóa cho bài giá: ga 1→2 = **700 m**, ga 1→12 = **12.500 m** (`04` §1). Cum trung gian và tên ga 3–11: Answer Q-SEED / Q-SEED2.
10. UNI-15 seed đúng 5 tổ chức theo bảng Answer Q58 (codes FMC, SOXD, STC, TRANSERCO, METRO_HN). Không tạo tổ chức tên SYSTEM (Answer Q58).
11. `CreatedBy` / `UpdatedBy` trỏ `SYSTEM` `00000000-0000-7000-8000-000000000001` (01 §3; UP-IAM-06). SYSTEM là `tblUserAccount`, không phải org. UNI-15 INSERT SYSTEM nếu thiếu, idempotent: `UserType = SERVICE`, `LoginIdentifier` kiểu system, `PasswordHash = NULL`, không đăng nhập (Answer Q-SYS). Không seed staff/role IAM đầy đủ.
12. Bắt buộc interface Java `NetworkQuery` (cự ly tích lũy, `ZoneCode`, `OrganizationId`) — 03-giao-dien-module. Thêm REST chỉ đọc danh mục (tuyến / điểm / variant / thiết bị); caller = session đã đăng nhập (STAFF; đề xuất SYS_ADMIN / ORG_ADMIN / OPERATOR_STAFF). Không public không auth. Cổng sau dùng token thiết bị (UP-IAM-07), không gắn REST catalog hành khách (Answer Q-API).
13. UP-NET-04 **không** làm trong UNI-15 — chỉ seed + đọc + NetworkQuery (Answer Q-NET04).
14. Variant seed: chỉ `OUT`, `Version = 1` mỗi tuyến (Answer Q-VAR). `TotalDistanceM` = Cum điểm cuối.
15. Seed thiết bị AFC tối thiểu theo Answer Q-DEV / Q-DEV2; Status `ACTIVE`. Token/hash thiết bị thuộc IAM — ngoài UNI-15 trừ khi Answer khác.

## 2. Out of scope

- CRUD admin đầy đủ cho mạng; xe, ca chạy, chứng chỉ thiết bị, GPS, clock/heartbeat (`srs-02` §1.4; 02 §7).
- `tblRouteOperator`, ngân hàng tổ chức, `tblTransportMode` bảng riêng (02 giấy).
- Tạo chuyến, hold/release, miễn RING1 runtime, cổng soát vé UI — task quẹt sau (UNI tiếp theo trên Jira).
- Hành khách / entitlement / fraud.
- Seed tài khoản nhân viên / vai trò IAM đầy đủ (srs-01). SYSTEM tối thiểu idempotent: Answer Q-SYS.
- UP-NET-04 đổi lộ trình / CRUD admin mạng (Answer Q-NET04).
- Chiều `IN` / `LOOP` (Answer Q-VAR).
- Token/secret thiết bị (UP-IAM-07) — Answer Q-DEV.
- Tính giá / ví — Tuấn Anh.

## 3. Data

| Bảng | Đọc / ghi | Ghi chú |
|---|---|---|
| `tblOrganization` | Ghi (seed) | 5 org — Answer Q58 |
| `tblRoute` | Ghi (seed) + đọc API | `BUS_01`→TRANSERCO; `METRO_2A`→METRO_HN |
| `tblRouteVariant` | Ghi (seed) + đọc | Chỉ `OUT` Version 1; `TotalDistanceM` = cum cuối |
| `tblStop` | Ghi (seed) + đọc | 18 điểm — Answer Q-SEED2 |
| `tblRouteVariantStop` | Ghi (seed) + đọc | Cum metro/bus — Answer Q-SEED2 |
| `tblAfcDevice` | Ghi (seed) + đọc | 4 serial — Answer Q-DEV + Q-DEV2 |
| `tblUserAccount` | Ghi SYSTEM nếu thiếu | UUID 01 §3; Answer Q-SYS |
| `tblRide` / tap | — | Không ghi trong task này |

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q58 | srs-01 §3.3, Q58; 02 §4.1; Flyway V03 không seed | (1) UNI-15 có seed 5 tổ chức + tài khoản `SYSTEM` (UUID 01 §3) không? (2) Cho `OrganizationCode` và `OrganizationName` từng dòng (docs mới có tên loại, chưa có code). | (1) Có seed 5 tổ chức trong UNI-15 (`tblOrganization` domain 02). SYSTEM không phải tổ chức — là `tblUserAccount` (UUID cố định, UP-IAM-06 / 01 §). UNI-15 chỉ cần `CreatedBy` trỏ SYSTEM nếu seed đã có từ IAM; không tạo org thứ 6 tên SYSTEM. (2) FMC / Trung tâm Quản lý và Điều hành giao thông / CLEARING_CENTER / false; SOXD / Sở Xây dựng / REGULATOR / false; STC / Sở Tài chính / FINANCE_AUTHORITY / false; TRANSERCO / Transerco / BUS_OPERATOR / true; METRO_HN / Đơn vị vận hành đường sắt đô thị (Metro) / METRO_OPERATOR / true. Tuyến: BUS_01 → Transerco; METRO_2A → Metro (02 §4.4). |
| Q-SEED | UP-NET-07; 00 §4; 04 §1 (700 m / 12.500 m); 02 §4.4 `BUS_01`/`METRO_2A` | Chốt bảng seed điểm: số điểm (8–12), StopCode/Name, ZoneCode, SeqNo + CumulativeDistanceM trên buýt và trên metro (metro phải có cum ga2−ga1 = 700 và cum ga12−ga1 = 12.500 nếu giữ 12 ga). Tổng `TotalDistanceM` = cum điểm cuối. Bạn gửi bảng, hoặc duyệt một bảng cụ thể bạn chỉ định. | Khóa metro 700 m / 12.500 m. Đề xuất: **12 ga metro + 6 điểm buýt** (tổng > 12); coi «8–12» của UP-NET-07 là mục lịch cũ. Metro OUT: M2A_01 Cát Linh RING1 cum 0; M2A_02 La Thành RING1 cum 700; M2A_03…11 (tên còn lại) Zone TBD cum nội suy hoặc chỉnh; M2A_12 Yên Nghĩa OUTSIDE cum 12500. Buýt OUT IsSubsidized true: BUS01_01 RING1 0; BUS01_02 RING1 1000; BUS01_03 OUTSIDE 3000; BUS01_04 OUTSIDE 6000; BUS01_05 OUTSIDE 9000; BUS01_06 OUTSIDE 12000. TotalDistanceM = cum cuối. (Chi tiết ga 3–11 / Zone / xác nhận vượt 8–12 → Q-SEED2.) |
| Q-VAR | 02 §4.6 DirectionCode; demo 02-cong-nghe-va-demo | Demo seed chiều nào: chỉ `OUT`, hay cả `OUT` và `IN` (cùng dãy điểm đảo SeqNo / cum)? | Chỉ OUT, Version = 1 mỗi tuyến. IN/LOOP không cần cho seed + NetworkQuery P0; thêm IN sau nếu demo chiều về. |
| Q-NET04 | srs-02 UP-NET-04; plan Đo «tối thiểu hoặc task sau» | UNI-15 có implement hành vi «đổi lộ trình → tạo variant Version+1, không sửa cum bản cũ» (API/service), hay chỉ seed + đọc và để UP-NET-04 task sau? | Không implement đổi lộ trình trong UNI-15. Chỉ seed + đọc + NetworkQuery. UP-NET-04 để task sau. |
| Q-API | 03-giao-dien-module NetworkQuery; srs-02 §3.2 cache | (1) Task này chỉ cần interface Java `NetworkQuery` (+ impl), hay thêm REST đọc danh mục (tuyến / điểm / variant / cum)? (2) REST (nếu có) ai được gọi: public, đã đăng nhập, hay role cụ thể? | Bắt buộc interface Java NetworkQuery. Nên thêm REST chỉ đọc danh mục (tuyến / điểm / variant / thiết bị). Caller: session đã đăng nhập (STAFF bất kỳ hoặc ít nhất SYS_ADMIN / ORG_ADMIN / OPERATOR_STAFF). Cổng sau dùng token thiết bị (UP-IAM-07), không gắn REST catalog hành khách. Không mở public không auth. |
| Q-DEV | 02 §4.11; 02-cong-nghe-va-demo «thiết bị cổng» | Seed bao nhiêu `tblAfcDevice`, `DeviceType` gì, gắn StopId nào, `DeviceSerial` cố định ra sao (để task cổng sau dùng)? | Tối thiểu: GATE-M2A-01 GATE Metro @ M2A_01; GATE-M2A-12 GATE Metro @ M2A_12; BUS-VAL-01 BUS_VALIDATOR Transerco @ BUS01_01 (hoặc StopId null); GATE-DEMO GATE FMC hoặc Metro @ điểm demo cổng UI. Status ACTIVE. Secret thiết bị thuộc IAM — UNI-15 chỉ seed hàng tblAfcDevice. (Chốt GATE-DEMO → Q-DEV2.) |
| Q-SYS | 01 §3; Q58 Answer; Flyway chưa INSERT SYSTEM | IAM chưa seed SYSTEM trên DB local. UNI-15 được INSERT tối thiểu `tblUserAccount` SYSTEM (UUID cố định) nếu thiếu để `CreatedBy` hợp lệ, hay bắt buộc chờ task IAM seed trước? | Chốt: UNI-15 được INSERT SYSTEM nếu thiếu (idempotent). Chỉ UUID cố định `00000000-0000-7000-8000-000000000001`, `UserType = SERVICE`, `LoginIdentifier` kiểu system, `PasswordHash = NULL`, không đăng nhập (01 § / UP-IAM-06). Không seed staff/role/org IAM đầy đủ. Task IAM sau upsert cùng UUID, không tạo bản thứ hai. Không chờ full IAM seed. |
| Q-SEED2 | Q-SEED; can-cu-qd-3316 § chú thích [4] ga 2A; 04 §1 | (1) Xác nhận vượt UP-NET-07: seed **18** điểm unique (12 metro + 6 buýt)? (2) Duyệt tên ga 3–11 từ can-cu-qd-3316 (Thái Hà, Láng, Thượng Đình, Vành Đai 3, Phùng Khoang, Văn Quán, Hà Đông, La Khê, Văn Khê)? (3) Cum ga3…ga11: duyệt nội suy đều từ 700→12500 theo chặng (mỗi chặng **1180** m: 1880, 3060, …, 11320) hay bạn gửi cum từng ga? (4) ZoneCode M2A_03…11? (5) StopName cho BUS01_01…06? | (1) Có — 18 điểm; ngoại lệ UP-NET-07 «8–12»: ưu tiên bài 8.595 / 18.625 + hold 6 km. (2) Có — tên từ can-cu-qd-3316 chú thích [4]: Cát Linh, La Thành, Thái Hà, Láng, Thượng Đình, Vành Đai 3, Phùng Khoang, Văn Quán, Hà Đông, La Khê, Văn Khê, Yên Nghĩa. (3) Nội suy đều 1.180 m/chặng; Cum: 0, 700, 1880, 3060, 4240, 5420, 6600, 7780, 8960, 10140, 11320, 12500. (4) M2A_01…03 = RING1, M2A_04…12 = OUTSIDE. (5) BUS01_01 Cửa Nam RING1 0; BUS01_02 Hàng Bông RING1 1000; BUS01_03 Kim Mã OUTSIDE 3000; BUS01_04 Ngọc Khánh OUTSIDE 6000; BUS01_05 Giảng Võ OUTSIDE 9000; BUS01_06 Láng Hạ OUTSIDE 12000. |
| Q-DEV2 | Q-DEV | GATE-DEMO: OrganizationCode nào (`FMC` hay `METRO_HN`), gắn StopCode nào? BUS-VAL-01: gắn `BUS01_01` hay `StopId` null? | GATE-DEMO: Org `METRO_HN`, Stop `M2A_01` (không gắn FMC). BUS-VAL-01: gắn `BUS01_01` (`StopId` có giá trị). |

## 5. References

| Item | Kind | Source | Decision |
|---|---|---|---|
| Spring Boot layered + JUnit | tool | orchestrator approved | Giữ — không thêm thư viện |
| Overview mạng | docs | chưa có file chức năng | Viết ở bước 4 sau test pass |

## 6. Đối chiếu spec

Trạng thái: `KHỚP SPEC` (bước 4 — mọi Result PASS)

| Behavior / yêu cầu | Code | Test | Kết quả |
|---|---|---|---|
| UP-NET-01 lưu 6 bảng | entity/* + V03 + DataSeeder | T1–T12 | PASS |
| UP-NET-02 ZoneCode RING1/OUTSIDE | Stop + seed Q-SEED2 | T3, U5, T14 | PASS |
| UP-NET-03 OrganizationId trên Route | NetworkQueryImpl.organizationIdOfRoute | T7–T8, U6 | PASS |
| UP-NET-05 cự ly tích lũy abs | CumulativeDistanceCalculator + NetworkQueryImpl | T4–T6, U1–U4 | PASS |
| UP-NET-07 / ngoại lệ 18 điểm | DataSeeder | T1–T2 | PASS |
| Q-SYS SYSTEM | DataSeeder.ensureSystemUser | T10 | PASS |
| Q-API REST authenticated | NetworkController; không public | T13–T14 | PASS |
| Q-DEV2 devices | DataSeeder.seedDevices | T11 | PASS |

Review cuối: không Blocker/Major. `docs/api/` đã export (`node scripts/export-openapi.mjs`). Overview ba chương đã ghi.
