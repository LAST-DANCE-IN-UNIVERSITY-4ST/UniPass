# Plan: UNI-62 — Bắt buộc dùng MapStruct trong mọi task code backend

Spec: `.vibe/UNI-62/SPECS.md` (`APPROVED`, Q1 đến Q5 có Answer).
Framework: Spring Boot 3.4, Java 21 (`unipass-spring-boot`, `unipass-backend`). MapStruct 1.5.5.Final đã có trong `pom.xml`. Không migration, không bảng, không thư viện mới, không endpoint mới và không đổi hình dạng JSON của endpoint nào.
Lệnh test: `scripts/unipass.sh test` (cả bộ), `scripts/unipass.sh test WalletMapperTest,FareMediumMapperTest,TicketOrderMapperTest,FareMapperTest` (unit test mapper).

## 1. Mapper (mã sản xuất, spec §1.1 đến §1.3, §1.8, §1.9, Q2 b, Q5)

Package `vn.unipass.mapper`, `@Mapper(componentModel = "spring")`, mỗi phương thức có một dòng chú thích nguồn spec. Mapper không chứa logic và không gọi repository; giá trị tra cứu hay giá trị tính (mã sản phẩm, `fareVnd`, `formulaDescription`) do service lấy rồi truyền vào.

| # | File | Phương thức | Nguồn → đích | Thay cho |
|---|---|---|---|---|
| M1 | `mapper/WalletMapper.java` | `toBalanceResponse(AccountBalance balance, Long ledgerEntryId)` | `AccountBalance` + `ledgerEntryId` → `WalletBalanceResponse` | `WalletServiceImpl.toResponse` (142) |
| M2 | `mapper/FareMediumMapper.java` | `toResponse(FareMedium medium)` | `FareMedium` → `FareMediumResponse` | `FareMediumServiceImpl.toResponse` (250) và `PassengerFareMediumServiceImpl.toResponse` (115): một mapper dùng chung, hai bản trùng nhau |
| M3 | `mapper/TicketOrderMapper.java` | `toOrderResponse(TicketOrder, List<TicketOrderLine>, @Context Map<Integer,String> codes)`, `toLineResponse(TicketOrderLine, @Context codes)`, `toTicketResponse(PassengerTicket, @Context codes)`, `toPaymentResponse(Payment)`, một phương thức `@Named` tra mã sản phẩm theo id | `TicketOrder`, dòng, vé, `Payment` → `TicketOrderResponse`, `TicketOrderLineResponse`, `PassengerTicketResponse`, `PaymentResponse` | `TicketOrderServiceImpl.toOrderResponse` (330), `toTicketResponse` (356) và `PaymentResponse.builder()` trong `payOrder` (285) |
| M4 | `mapper/FareMapper.java` | `toWeightRateResponse(FareRule rule, TransportMode transportMode, LocalDate onDate)`, `toQuoteResponse(FareRule rule, TransportMode transportMode, Integer distanceMetres, Long fareVnd, LocalDate onDate, String formulaDescription)` | `FareRule` + giá trị truyền vào → `FareWeightRateResponse`, `FareQuoteResponse` | `FareServiceImpl.getFareWeightRate` (102) và `quote` (128) |

Chi tiết cần giữ (từ mã hiện tại):
- `transportMode` và `onDate` của `FareMapper` lấy từ tham số, không từ `rule` (BRT tính như BUS, mã cũ truyền `transportMode` của yêu cầu).
- `formulaDescription` vẫn dựng bằng `String.format(Locale.ROOT, "%,d + %,dđ/km", ...)` trong `FareServiceImpl.quote`; `fareVnd` vẫn từ `FareCalculator.fareVnd`. Mapper không tính tiền.
- `TicketOrderLineResponse.lineNo` và `quantity` hiện là `Short → intValue()`; MapStruct đổi `Short` sang `Integer`. Thứ tự dòng giữ như danh sách đầu vào.
- `productCode` = giá trị của `codes` theo `ticketProductId`; thiếu khóa cho `null` như `Map.get` hiện nay.

## 2. Service sửa (mã sản xuất)

| # | File | Sửa |
|---|---|---|
| S1 | `service/impl/WalletServiceImpl.java` | Tiêm `WalletMapper`, thay hai chỗ gọi `toResponse(balance, ...)`, xóa hàm `toResponse` |
| S2 | `service/impl/FareMediumServiceImpl.java` | Tiêm `FareMediumMapper`, thay hai chỗ gọi, xóa hàm. `QrCodeResponse` giữ nguyên (không từ entity) |
| S3 | `service/impl/PassengerFareMediumServiceImpl.java` | Tiêm `FareMediumMapper`, thay `this::toResponse`, xóa hàm |
| S4 | `service/impl/TicketOrderServiceImpl.java` | Tiêm `TicketOrderMapper`, thay `toOrderResponse`, `toTicketResponse`, `PaymentResponse.builder()`, xóa hai hàm. `PayTicketOrderResponse.builder()` giữ (ghép DTO) |
| S5 | `service/impl/FareServiceImpl.java` | Tiêm `FareMapper`, thay hai `builder()`. `quote` truyền `fareVnd` và `formulaDescription` vào |

Hiệu ứng: constructor các service thay đổi do `@RequiredArgsConstructor`. Chưa thấy test dựng `new XxxServiceImpl(...)` (`grep` bước 2: không có), nên không phải sửa test hiện có.

## 3. Quy tắc và skill (spec §1.4 đến §1.7, Q3, Q4)

Mỗi file skill sửa ở cả `.claude/skills` và `.cursor/skills` (giống hệt nhau); rule sửa ở `.cursor/rules/*.mdc` rồi `node scripts/sync-claude-rules.mjs`.

| # | File | Sửa |
|---|---|---|
| R1 | `unipass-plan/SKILL.md` | Mục 3: `PLAN.md` có bảng "Mapper" (tên, phương thức, nguồn, đích, hàm viết tay bị thay) khi task có DTO response. Mục 6: một hàng Unit behaviors cho mỗi mapper |
| R2 | `unipass-implement/SKILL.md` | Thêm mục: chuyển entity sang DTO chỉ bằng MapStruct mapper trong bảng "Mapper"; cấm `toResponse` hay `builder()` chép trường trong service |
| R3 | `unipass-review/SKILL.md` (nhóm D) và `references/checklist.md` (bảng lớp, dòng `service`, `mapper`) | Mục kiểm "dùng MapStruct"; viết tay entity sang DTO là **Major** (Q3). Ngoại lệ không tính: đổi kiểu thuần, tuần tự hóa JSON, ghép DTO đã ánh xạ, dữ liệu không từ entity (Q1) |
| R4 | `unipass-spring-boot/SKILL.md` và `.cursor/rules/unipass-spring-boot.mdc` | "MapStruct (mandatory)", hàng `service` và `mapper` trong bảng lớp, mục Stack. Nêu cách xử lý nhiều nguồn: tham số nguồn, `@Context`, `@Named`; giá trị tra cứu hoặc tính do service truyền vào |
| R5 | `unipass-backend/SKILL.md` và `.cursor/rules/unipass-backend.mdc` | "mapped by MapStruct" thành bắt buộc, trỏ tới R4 |
| R6 | `CLAUDE.md` | Hàng `server/**` trong bảng "Rules for the stack": thêm MapStruct mapper bắt buộc cho entity sang DTO |
| R7 | `AGENTS.md` | Hàng "Backend convention" (dòng 374) cùng ý |
| R8 | `.claude/rules/unipass-spring-boot.md`, `unipass-backend.md` | Sinh bằng `node scripts/sync-claude-rules.mjs` |

## 4. Test (file mới ở bước 4)

| # | File | Nội dung |
|---|---|---|
| U-files | `server/src/test/java/vn/unipass/mapper/{WalletMapperTest,FareMediumMapperTest,TicketOrderMapperTest,FareMapperTest}.java` | Một test cho mỗi hàng Unit behaviors trong `TEST.md`. Dùng `Mappers.getMapper(...)`, không khởi động Spring. Giá trị mong đợi là giá trị đầu vào, không tính lại |
| Regression | Cả bộ test hiện có | `scripts/unipass.sh test`: các test của UNI-24 đến UNI-30 (ví, thẻ, đơn vé, giá) phải đạt như trước; không sửa giá trị Expected |

## 5. API docs

Không endpoint mới và không đổi schema. Bước 4 chạy `scripts/unipass.sh docs` để xác nhận `check=ok` và `docs/api/` không đổi. Nếu `docs/api/` đổi, dừng và hỏi.

## 6. Overview docs

Không có trang chức năng mới (task đổi quy tắc và cách ánh xạ, không đổi hành vi nghiệp vụ). Ba đường dẫn overview: không áp dụng. Nếu bạn muốn ghi vào chương 3 của UNI-24 đến UNI-30, báo tôi.

## 7. Không làm

Không đổi hình dạng JSON, không đổi công thức, không đổi giá trị Expected, không thêm công cụ kiểm tự động, không đổi frontend và FastAPI. `QrCodeResponse`, `PayTicketOrderResponse`, `LoginResponse`, `CsrfTokenResponse` và các hàm đổi kiểu (`toJson`, `toState`, `toInstant`, `toOffset`) giữ nguyên (Q1).
