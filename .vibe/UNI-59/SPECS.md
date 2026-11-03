# Spec: UNI-59 — Bảo-01: Hoàn thiện mạng lưới và dữ liệu seed

Status: `APPROVED` (`approve 1` 2026-11-02)
Database: `docs/database/02-organization-network.md`, `00-danh-gia-va-pham-vi.md` §3–§4, `V03__network.sql`
SRS: `docs/specs/bao/srs-02-mang-luoi.md` UP-NET-01..07; module `00-module-do.md`
Hợp đồng: `03-giao-dien-module.md` NetworkQuery; `.vibe/UNI-58` (SeqNo, zoneCode, operatorOrganizationId, RING1 seed, RouteOperator P0)
P0: `tblOrganization`, `tblRoute`, `tblRouteOperator`, `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` (+ `tblTransportMode` đã có từ Thu)

## 0. Trả lời trước: có cần CRUD không?

**Theo docs hiện tại: không cần CRUD HTTP / màn hình quản trị mạng trong UNI-59.**

| Nguồn | Nói gì |
|---|---|
| srs-02 UP-NET-01 | «Phải lưu» — cách kiểm tra: **xem xét migration**, không nói API Create/Update/Delete |
| UP-NET-07 | Seed 1 buýt, 1 metro, 8–12 điểm — **xem xét seed** |
| UP-NET-05..06, UNI-58 | `NetworkQuery` **đọc** cự ly / vùng / nhà vận hành |
| `00-module-do` §6 Màn hình | Chỉ đăng ký HK, cổng soát vé, cảnh báo — **không** màn «quản trị tuyến/điểm» |
| `02-cong-nghe-va-demo` | Demo chọn tuyến/điểm đã có trên cổng; không admin danh mục |
| Actor «Quản trị mạng lưới khai báo» (srs-02 §1.3) | Mô tả vai trò thiết kế; **chưa** có màn/API P0 gắn với vai trò đó |

**Phạm vi đề xuất UNI-59 (nếu bạn chọn không CRUD):**

1. Migration `tblRouteOperator` (UNI-58 Q1 a; V03 chưa có).
2. Seed demo: 1 tuyến buýt + 1 metro, 8–12 điểm có `ZoneCode` (≥1 `RING1`, điểm/thiết bị buýt **mặc định** `OUTSIDE` — UNI-58 Q11), `tblRouteOperator`, thiết bị AFC gắn điểm ngoài RING1.
3. Cài `NetworkQuery` thật (Spring bean): `distanceMetres`, `distanceToTerminalMetres`, `zoneCode`, `operatorOrganizationId` (UNI-58 Q2 a); seq ngược → lỗi (Q12 a).
4. Entity/repository cần thiết cho seed + query. **Không** controller CRUD tuyến/điểm/thiết bị trừ khi Answer bắt buộc.

**UP-NET-04** («đổi điểm dừng → biến thể mới»): là quy tắc miền; có thể là hàm service + unit test trên dữ liệu seed/test, **không** đồng nghĩa REST CRUD cho admin. Có Question riêng bên dưới.

Đọc API cho cổng (list tuyến/điểm) thuộc task màn cổng sau — không nằm mô tả Bảo-01 trừ khi bạn chốt vào Answer.

## 1. Behavior

1.1 **Lưu danh mục P0** (UP-NET-01): bảng mạng đủ để seed và query; thêm `tblRouteOperator` nếu chưa có (`00` §3 UNI-58).

1.2 **ZoneCode** (UP-NET-02): mỗi điểm seed `RING1` hoặc `OUTSIDE`; đọc lại đúng qua `NetworkQuery.zoneCode`.

1.3 **Nhà vận hành theo ngày** (UP-NET-03): `operatorOrganizationId(routeId, onDate)` đọc `tblRouteOperator`; chuyến sau (task ride) snapshot — task này cung cấp hàm + seed.

1.4 **Cự ly tích lũy** (UP-NET-05, UNI-58): `distanceMetres` / `distanceToTerminalMetres` theo `routeVariantId` + `SeqNo`; không abs khi seq ngược.

1.5 **Metro từng tuyến** (UP-NET-06): seed/metro không gộp cự ly hai tuyến; test/query trên một variant.

1.6 **Seed** (UP-NET-07 + UNI-58 Q11): đúng số tuyến/điểm; hỗ trợ bài buýt 6 km (không miễn hết) và bài RING1.

1.7 **CRUD / UP-NET-04 / HTTP list**: theo Answer Q1–Q3 bên dưới — không đoán.

## 2. Out of scope

- Màn hình quản trị mạng (không có trong module §6) trừ Answer bắt buộc.
- Xe, ca chạy, chứng chỉ thiết bị, ngân hàng tổ chức (srs-02 §5.2).
- Tap/ride, `RideQuery`, fraud, Entitlement (task Bảo sau).
- Đổi chữ ký Thu `RideWalletService` (đã khóa SeqNo).

## 3. Data

| Bảng | Đọc/Ghi | Ghi chú |
|---|---|---|
| `tblRoute`, `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` | Seed (+ read qua NetworkQuery) | V03 đã có schema |
| `tblRouteOperator` | Migration + seed | P0 mới (UNI-58); chưa có trong V03 |
| `tblOrganization` | Đọc / seed map operator | Năm org đã seed Kiên |
| `tblTransportMode` | Đọc | UNI-23 |

## 4. Questions

| Id  | Docs checked                                              | Question                                                                                                                                                                                                                                                                                           | Answer                                           |
| --- | --------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------ |
| Q1  | srs-02 UP-NET-01/07; `00-module-do` §6; demo §4; SPECS §0 | **CRITICAL — CRUD.** UNI-59 có implement **CRUD HTTP** (và/hoặc màn) cho tuyến / điểm / biến thể / thiết bị không? **(a)** Không — chỉ migration `tblRouteOperator` + seed + `NetworkQuery` (đề xuất theo docs). **(b)** Có CRUD HTTP, không màn. **(c)** Có CRUD HTTP + màn quản trị. Chọn a/b/c. | a                                                |
| Q2  | UP-NET-04; srs-02 §4                                      | **UP-NET-04** trong UNI-59: **(a)** Chỉ unit/service: khi «đổi điểm» trên variant đã có chuyến thì tạo variant mới, không sửa cự ly cũ (không API admin). **(b)** Có API/admin để đổi lộ trình. **(c)** Hoãn sang task sau; UNI-59 chỉ seed + query. Đề xuất (a) hoặc (c).                         | c                                                |
| Q3  | `02-cong-nghe-va-demo` cổng chọn tuyến/điểm; module §6    | Cổng demo (task sau) cần **GET list** tuyến/điểm/thiết bị ngay trong UNI-59 không? **(a)** Không — seed cố định; cổng hard-code id seed hoặc đọc DB trực tiếp sau. **(b)** Có read-only API list (không CUD).                                                                                      | b                                                |
| Q4  | UNI-58 Q11; UP-NET-07; bài 6 km                           | Seed: số điểm chính xác trong 8–12? Bao nhiêu `RING1`? Tuyến buýt bao nhiêu điểm / cự ly tích lũy (mét) để bài 6 km và hold đến terminal khớp số Thu đã giả (UNI-27: terminal giả 15 km hoặc 6 km)? Nêu số điểm, mã điểm, `CumulativeDistanceM` then chốt — **không đoán**.                        | **Tổng 8 điểm** (UP-NET-07). **2 RING1** chỉ cho bài miễn phí — **không** dùng làm điểm lên mặc định bài 6 km (UNI-58 Q11). **Buýt OUT** (khớp UNI-27 bus A): `BUS_S01` seq1 **0 m** `OUTSIDE` (lên + gắn thiết bị demo); `BUS_S02` seq2 **6000 m** `OUTSIDE` (xuống 6 km → cước 5.700); `BUS_S03` seq3 **15000 m** `OUTSIDE` terminal (hold 9.750; release 4.050). Thêm trên cùng variant buýt: `STOP_VD1_01` seq4 **16000 m** `RING1`; `STOP_VD1_02` seq5 **17000 m** `RING1` (chỉ UP-RIDE-07). **Metro** (khớp UNI-24/27): `METRO_G01` seq1 **0 m**; `METRO_G02` seq2 **700 m** (8.595); `METRO_G12` seq3 **12500 m** (18.625); cả ba `OUTSIDE`. |
| Q5  | UNI-58 Q1; `02` §4.5; org seed srs-01                     | `tblRouteOperator`: mỗi tuyến demo một PRIMARY (Transerco–buýt, Metro–metro)? `ValidFrom`/`ValidTo` thế nào cho demo?                                                                                                                                                                              | Valid from ngày hiện tại, Valid to 6 tháng sau   |
| Q6  | V03; Flyway                                               | Migration mới (ví dụ `Vxx__route_operator.sql`) hay sửa V03 đã chạy? Đề xuất **migration mới** (không sửa migration đã chạy — quy tắc nhóm). Đồng ý?                                                                                                                                               | Đồng ý                                           |
| Q7  | `NetworkQuery.java` hiện 2 hàm; UNI-58 thêm 2             | Mở rộng interface `NetworkQuery` in-place (Thêm method; Thu không gãy vì chỉ gọi 2 hàm cũ). Đồng ý? Exception khi seq ngược / thiếu điểm: `AppException` mã mới hay `IllegalArgumentException`? Đề xuất `AppException` + ErrorCode domain.                                                         | Đồng ý, Exception dùng AppException và ErrorCode |

## 5. References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| (không thêm thư viện) | | | | |

## 6. Đối chiếu spec

Trạng thái: `KHỚP SPEC` (T1–T11 Đạt; U1–U5 Đạt; 02/11/2026)

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| 1.6 Q4 seed 8 điểm | `NetworkDemoSeeder` | T1–T3 | Đạt |
| 1.4 cự ly / seq | `NetworkQueryImpl` | T4–T6, U1–U3 | Đạt |
| 1.2 zoneCode | `NetworkQueryImpl.zoneCode` | T7, U4 | Đạt |
| 1.3 Q5 operator | `NetworkQueryImpl.operatorOrganizationId` | T8, U5 | Đạt |
| 1.5 metro | seed + query | T9 | Đạt |
| Q3 b GET list | `NetworkCatalogController` | T10 | Đạt |
| Q1 a không CUD | controller chỉ GET | T11 | Đạt |
| Q6 V19 | `V19__route_operator.sql` | Flyway trong scenario | Đạt |
