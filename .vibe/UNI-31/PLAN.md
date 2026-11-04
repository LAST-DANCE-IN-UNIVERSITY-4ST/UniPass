# Plan: UNI-31 — Vòng đời vé (TicketLifecycle)

Spec: `.vibe/UNI-31/SPECS.md` (`APPROVED`, Q1 đến Q5 theo đề xuất).
Framework: Spring Boot 3.4, Java 21 (`unipass-spring-boot`, `unipass-backend`). Không migration, không bảng mới, không cột mới, không thư viện mới. Không có endpoint HTTP (giao diện liên module, gọi trong tiến trình, giống `RideWalletService`/`EntitlementService`: "checks no logged-in user and has no HTTP endpoint").
Lệnh test (từ `server/`): `./mvnw test -Dtest=TicketLifecycleCalculatorTest,TicketLifecycleMapperTest,TicketLifecycleScenarioTest` (riêng của task), rồi `./mvnw test` (cả bộ) ở bước 4.

Không có số tiền, cước, hay phân bổ nào trong phạm vi task này (Q2: `AllocationStatus` không đổi) — không áp dụng mục "ít nhất một số đã chốt" (8.595 / hold-release / 216.585+83.415).

## 1. Interface và DTO (mã sản xuất, spec 1.1 đến 1.3, Q1)

| # | File | Nội dung |
|---|---|---|
| M1 | `service/TicketLifecycle.java` | Interface mới, package `vn.unipass.service`. Hai hàm (Q1 a): `boolean isUsable(UUID transitAccountId, OffsetDateTime at)` và `TicketActivationResult activateOnFirstTap(UUID transitAccountId, OffsetDateTime at)`. Javadoc nêu: cung cấp Tuấn Anh, dùng Bảo; không có người đăng nhập, không có controller (theo mẫu `RideWalletService.java`) |
| M2 | `dto/response/ticket/TicketActivationResult.java` | Record mới: `(UUID passengerTicketId, PassengerTicketStatus status, OffsetDateTime validFrom, OffsetDateTime validTo)` |

## 2. Mapper (mã sản xuất, bắt buộc theo `unipass-spring-boot`/`unipass-backend`)

| # | File | Phương thức | Nguồn → đích | Ghi chú |
|---|---|---|---|---|
| MP1 | `mapper/TicketLifecycleMapper.java` | `toActivationResult(PassengerTicket ticket)` | `PassengerTicket` → `TicketActivationResult` | `@Mapper(componentModel = "spring")`. Chỉ chép `passengerTicketId`, `status`, `validFrom`, `validTo` — không tính, không gọi repository |

## 3. Quy tắc thuần (mã sản xuất, spec 1.2, 1.3, Q2, Q3, Q5)

| # | File | Nội dung |
|---|---|---|
| C1 | `service/calculator/TicketLifecycleCalculator.java` | Lớp `final`, hàm `static`, không Spring, không I/O (giống `RideFareCalculator`). Bốn hàm: `isUsable(PassengerTicketStatus status, OffsetDateTime validTo, OffsetDateTime at)` (Q3: `ISSUED` → `true`; `ACTIVE` → `true` khi `at` không sau `validTo`; còn lại → `false`); `isPastValidTo(OffsetDateTime validTo, OffsetDateTime at)` (Q2 b, dùng để phát hiện hết hạn lúc gọi); `computeValidTo(OffsetDateTime validFrom, short validityDays)` (Q 1.2: `validFrom.plusDays(validityDays)`, lịch ngày, không cộng ngày lễ); `pick(List<TicketCandidate> candidates)` trả `Optional<TicketCandidate>` (Q5: ưu tiên `ACTIVE` có `validTo` xa nhất trong các hàng còn hạn tại lúc so; nếu không có, `ISSUED` có `purchasedAt` gần nhất; rỗng nếu không có hàng nào). `TicketCandidate` là `record` lồng trong cùng file: `(UUID passengerTicketId, PassengerTicketStatus status, OffsetDateTime validTo, OffsetDateTime purchasedAt)` |

## 4. Service impl (mã sản xuất, spec 1.1 đến 1.6, Q1 đến Q5)

| # | File | Nội dung |
|---|---|---|
| S1 | `service/impl/TicketLifecycleServiceImpl.java` | `@Service`, `@RequiredArgsConstructor`, tiêm `PassengerTicketRepository`, `TicketProductRepository`, `TicketLifecycleMapper`, `SystemLogService`, `Clock` không cần (lấy `at` từ tham số, không tự đọc giờ — giống chữ ký `RideWalletService`). `isUsable` và `activateOnFirstTap` đều `@Transactional` (không `readOnly`, vì cả hai có thể tự ghi `EXPIRED` lúc phát hiện quá hạn — Q2 b). Luồng chung: đọc `passengerTicketRepository.findByTransitAccountIdAndStatusIn(transitAccountId, List.of(ISSUED, ACTIVE))`, map sang `TicketCandidate`, gọi `TicketLifecycleCalculator.pick`. `isUsable`: không có candidate → `false`; có → nếu `ACTIVE` và quá hạn thì tự ghi `EXPIRED` (`UpdatedBy = UserAccount.SYSTEM_ACCOUNT_ID`, Q4) rồi trả `false`; ngược lại trả `TicketLifecycleCalculator.isUsable(...)`. `activateOnFirstTap`: không có candidate hoặc candidate không `ISSUED`/`ACTIVE` còn hạn → `AppException(PASSENGER_TICKET_NOT_USABLE)`; đã `ACTIVE` (và chưa hết hạn) → không ghi gì, trả `mapper.toActivationResult(ticket)` (Q1, idempotent); đang `ISSUED` → đọc `TicketProduct.validityDays`, tính `ValidTo` bằng `TicketLifecycleCalculator.computeValidTo`, đặt `ActivatedAt = at`, `ValidFrom = at`, `Status = ACTIVE`, `UpdatedBy = UserAccount.SYSTEM_ACCOUNT_ID`, lưu, ghi `tblSystemLog`, trả `mapper.toActivationResult(ticket)`. Mỗi hàm có `@Slf4j` log vào/ra và nhánh từ chối, theo `unipass-backend` |

## 5. Dữ liệu đã có, chỉnh nhỏ (spec §3)

| # | File | Sửa |
|---|---|---|
| R1 | `repository/PassengerTicketRepository.java` | Thêm một phương thức dẫn xuất: `List<PassengerTicket> findByTransitAccountIdAndStatusIn(UUID transitAccountId, Collection<PassengerTicketStatus> statuses)`. Không viết JPQL tay (repository chỉ truy vấn, không chứa quy tắc) |
| R2 | `exception/ErrorCode.java` | Thêm `PASSENGER_TICKET_NOT_USABLE(HttpStatus.UNPROCESSABLE_ENTITY, "Không có vé thời gian dùng được để kích hoạt")`, đặt cạnh các mã `TICKET_*` đã có |

## 6. Tài liệu liên module (bắt buộc theo quy tắc liên module, cùng PR với mã)

| # | File | Sửa |
|---|---|---|
| D1 | `docs/specs/architecture/03-giao-dien-module.md` dòng 34 | Ghi chữ ký hai hàm đã chốt (Q1) vào cột mô tả của dòng `TicketLifecycle`, để Bảo đọc đúng khi viết mã gọi. Không đổi cột "Cung cấp"/"Dùng" (vẫn Tuấn Anh/Bảo) |

## 7. Test (file mới ở bước 4)

| # | File | Nội dung |
|---|---|---|
| T-files | `server/src/test/java/vn/unipass/service/calculator/TicketLifecycleCalculatorTest.java` | Unit behaviors U1 đến U10, không Spring |
| T-files | `server/src/test/java/vn/unipass/mapper/TicketLifecycleMapperTest.java` | Unit behaviors U11, không Spring, giống `WalletMapperTest` |
| T-files | `server/src/test/java/vn/unipass/wallet/TicketLifecycleScenarioTest.java` | Generated cases T1 đến T11, kế thừa `TicketSalesScenarioSupport` (Postgres thật), gọi bean `TicketLifecycle` trực tiếp — không HTTP, không đăng nhập, giống `RideWalletScenarioTest` |
| Regression | Cả bộ test hiện có | `./mvnw test`: test của UNI-24 đến UNI-30, UNI-62 phải đạt như trước |

## 8. API docs

Không áp dụng — không endpoint, không DTO request/response công khai (`TicketActivationResult` chỉ dùng nội bộ giữa hai service). `scripts/unipass.sh docs` ở bước 4 chỉ để xác nhận `docs/api/` không đổi.

## 9. Overview docs (tạo ở bước 4)

- `docs/overview/chuong-1-co-so/tuan-anh/uni-31-vong-doi-ve.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-31-vong-doi-ve.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-31-vong-doi-ve.md`

## 10. Không làm

Không viết `@Scheduled` job (Q2 a/c bị loại). Không đổi `AllocationStatus`/`AllocationWindowStart`/`AllocationWindowEnd`. Không viết mã phía Bảo (RideService/tap-in thật) — chỉ bên cung cấp và test gọi trực tiếp. Không thêm cột, không thêm bảng, không đổi `ValidityDays` hay bất kỳ giá đã seed.
