# Delivery: UNI-32 — Hồ sơ thẻ cứng, SalesQuery, chia DTi, chia theo tháng, job phân bổ

## Tóm tắt

Gộp 5 subtask Jira (T10-T14) theo yêu cầu của người dùng để tăng tốc trước demo. Toàn bộ thuộc module Thu (Tuấn Anh), trước task này chưa có một dòng mã nào cho cả 5 phần (kể cả phần mà tài liệu mô tả là của Kiên/Bảo — chưa ai viết).

- **A — Hồ sơ xin thẻ cứng** (UP-SALE-06, 07): `POST /physical-card-requests`, công khai không cần đăng nhập. Nhận CCCD (băm HMAC riêng, không lưu số gốc), ba ảnh (lưu đĩa cục bộ, khóa lưu trữ luôn là UUID ngẫu nhiên + đuôi suy từ loại ảnh server tự xác nhận bằng magic byte — không bao giờ đọc tên tệp client gửi), đối tượng, địa chỉ (bắt buộc khi giao tận nơi), và tùy chọn một đơn vé đã mua. Chỉ tạo hồ sơ ở `SUBMITTED`, không làm luồng duyệt/sản xuất/giao hàng.
- **B — `SalesQuery`**: giao diện nội bộ nhỏ, trả vé thời gian đã kích hoạt (`ACTIVE`/`EXHAUSTED`/`EXPIRED`, không trả `ISSUED`/`CANCELLED`/`REFUNDED`) cho job phân bổ. Không có phần tiền mặt (đã bỏ từ 30/10/2026, Q11).
- **C — `DtiAllocationCalculator.weightMilli`/`splitByWeight`**: chia một số tiền theo trọng số nguyên milli-VND, bù phần dư lớn nhất, tie-break theo `RouteId`. Hai số đã chốt được kiểm: 300.000→216.585+83.415; 500.000 buýt/metro→209.924+290.076.
- **D — cùng file, `monthlyWindows`/`splitByDays`**: chia một vé thành các cửa sổ theo tháng dương lịch, chia giá theo số ngày hiệu lực mỗi tháng, cùng luật phần dư, tie-break theo `WindowStart`. Số đã chốt: vé tháng 500.000 kích hoạt 15/10 → 283.333 (tháng 10) + 216.667 (tháng 11).
- **E — `PassAllocationService`**: job `allocateDueWindows` (gọi tay, không `@Scheduled`) tính DTi cho mỗi cửa sổ, ghi `tblPassAllocation`/`tblPassAllocationLine`; hai hàm cho Kiên (`findForPeriod` đọc theo kỳ, `markIncludedInSettlement` đánh dấu). `RideQuery` của Bảo chưa có mã ở cả hai phía — task này tự định nghĩa interface (giống mẫu `NetworkQuery` của UNI-27), mặc định production ném lỗi, test dùng bản giả.

**Sửa sau review (trước khi `KHỚP SPEC`):** `auto-review` vòng 1 tìm 1 Blocker (nghi path traversal khi lưu ảnh — đã sửa bằng cách không bao giờ đọc tên tệp client), 2 Major (chưa kiểm ảnh thật — đã thêm kiểm magic byte; `SalesQuery` thiếu lọc `Status` — đã sửa đúng spec), 2 Minor (múi giờ, N+1 — đã sửa), và 2 câu hỏi CRITICAL mà người dùng đã trả lời "theo đề xuất": (R1) `findForPeriod` loại trừ phân bổ `VOID`; (R2) `markIncludedInSettlement` không cướp phân bổ đã thuộc kỳ khác. `auto-review-round2` cho 2/3, hai ghi chú Minor (tài liệu API thiếu mã lỗi mới; thiếu 1 assertion test) đã sửa cả hai.

## Kết quả review (bước 4)

- `REVIEW.md` (round 1): ban đầu `KHÔNG KHỚP` (1 Blocker, 2 Major, 2 Minor, 2 CRITICAL) — đã sửa hết.
- `REVIEW-2.md` (round 2): **2/3**, 2 Minor không chặn — đã sửa cả hai.
- `SPECS.md` §6: kết luận cuối **`KHỚP SPEC`**.

## Kết quả test (bước 4)

- `DtiAllocationCalculatorTest`: 9/9 (U1-U9).
- `PhysicalCardRequestMapperTest`: 1/1, `PassAllocationMapperTest`: 2/2 (U10, U11).
- `PhysicalCardRequestScenarioTest`: 6/6 (T1-T5, T14).
- `SalesQueryScenarioTest`: 2/2 (T6, T15).
- `PassAllocationScenarioTest`: 6/6 (T9-T13, T16, T17).
- Cả bộ `scripts/unipass.sh test`: **574/574, 0 lỗi, 0 thất bại**.
- `scripts/unipass.sh docs`: `export=ok`, `check=ok` (thêm `POST /physical-card-requests` vào `docs/api/thu.md`, `openapi.json`).

## File đã stage

Mã sản xuất — nhóm A (hồ sơ thẻ cứng):
- `server/src/main/java/vn/unipass/entity/PhysicalCardRequest.java`
- `server/src/main/java/vn/unipass/enums/{PhysicalCardRequestStatus,PhysicalCardChannel,CardDeliveryMethod,RequestedRiderClass}.java`
- `server/src/main/java/vn/unipass/config/PhysicalCardProperties.java`
- `server/src/main/java/vn/unipass/security/IdNumberHasher.java`
- `server/src/main/java/vn/unipass/service/PhotoStorageService.java`, `service/impl/LocalPhotoStorageService.java`
- `server/src/main/java/vn/unipass/dto/request/card/SubmitPhysicalCardRequestRequest.java`, `dto/response/card/PhysicalCardRequestResponse.java`
- `server/src/main/java/vn/unipass/mapper/PhysicalCardRequestMapper.java`
- `server/src/main/java/vn/unipass/repository/PhysicalCardRequestRepository.java`
- `server/src/main/java/vn/unipass/service/calculator/RequestNumbers.java`
- `server/src/main/java/vn/unipass/service/PhysicalCardRequestService.java`, `service/impl/PhysicalCardRequestServiceImpl.java`
- `server/src/main/java/vn/unipass/controller/PhysicalCardRequestController.java`

Mã sản xuất — nhóm B, C, D, E (SalesQuery, DTi, cửa sổ tháng, job phân bổ):
- `server/src/main/java/vn/unipass/service/SalesQuery.java`, `service/impl/SalesQueryServiceImpl.java`
- `server/src/main/java/vn/unipass/dto/response/allocation/{TimePassForAllocation,RouteUsage,PassAllocationResponse,PassAllocationLineResponse}.java`
- `server/src/main/java/vn/unipass/service/calculator/DtiAllocationCalculator.java`
- `server/src/main/java/vn/unipass/enums/{PassAllocationStatus,AllocationBucket}.java`
- `server/src/main/java/vn/unipass/entity/{PassAllocation,PassAllocationLine}.java`
- `server/src/main/java/vn/unipass/repository/{PassAllocationRepository,PassAllocationLineRepository}.java`
- `server/src/main/java/vn/unipass/service/RideQuery.java`, `service/impl/NotConnectedRideQuery.java`
- `server/src/main/java/vn/unipass/mapper/PassAllocationMapper.java`
- `server/src/main/java/vn/unipass/service/PassAllocationService.java`, `service/impl/PassAllocationServiceImpl.java`

Sửa file đã có:
- `server/src/main/java/vn/unipass/config/{AppConfig,OpenApiConfig,SecurityConfig}.java`
- `server/src/main/java/vn/unipass/constant/ResponseMessage.java`, `exception/ErrorCode.java`
- `server/src/main/java/vn/unipass/repository/{FareRuleRepository,PassengerTicketRepository}.java`
- `server/src/main/resources/application.properties`
- `scripts/init-env.mjs`, `.env.example` (thêm hai key mới, không có giá trị)
- `.gitignore` (bỏ qua `server/uploads/`, nơi test/dev ghi ảnh cục bộ)

Tài liệu liên module:
- `docs/specs/architecture/03-giao-dien-module.md` (chữ ký `RideQuery`, `SalesQuery`, `PassAllocation`)

Test (bước 4, mới):
- `server/src/test/java/vn/unipass/service/calculator/DtiAllocationCalculatorTest.java`
- `server/src/test/java/vn/unipass/mapper/{PhysicalCardRequestMapperTest,PassAllocationMapperTest}.java`
- `server/src/test/java/vn/unipass/wallet/{FakeRideQuery,AllocationScenarioSupport,PhysicalCardRequestScenarioTest,SalesQueryScenarioTest,PassAllocationScenarioTest}.java`

Docs:
- `docs/overview/chuong-{1,2,3}/tuan-anh/uni-32-ho-so-the-phan-bo-dti.md`, `docs/overview/00-muc-luc.md`
- `docs/api/thu.md`, `docs/api/openapi.json`

Nhật ký task (toàn bộ thư mục):
- `.vibe/UNI-32/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task này), `.cursor/agent-gate.json` (file trạng thái), `server/uploads/` (ảnh test/dev cục bộ, đã thêm vào `.gitignore`).

## Commit message đề xuất

```
UNI-32: thêm hồ sơ thẻ cứng, SalesQuery, chia DTi, chia theo tháng và job phân bổ cho Kiên đọc
```

## Chạy và deploy

Không có migration (V08/V11 đã có đủ cột). Không thêm thư viện. Có hai biến môi trường mới — xem mục dưới; cần chạy `node scripts/init-env.mjs` một lần để điền `.env` cục bộ (giá trị không in ra). Chạy lại bình thường:

```
scripts/unipass.sh test
scripts/unipass.sh docs
```

Không cần bước deploy riêng ngoài build lại backend như thường lệ.

## Biến môi trường

- `PHYSICAL_CARD_UPLOAD_DIR` — thư mục cục bộ lưu ba ảnh hồ sơ thẻ cứng (demo-grade, chưa phải hạ tầng lưu trữ thật).
- `PHYSICAL_CARD_ID_NUMBER_PEPPER` — khóa bí mật cho HMAC-SHA256 băm số CCCD (riêng, không dùng chung khóa thẻ ảo `FARE_MEDIUM_TOKEN_PEPPER`).

## Thay đổi thiết kế cần báo team

Không có. Task không đổi, không xóa, không đổi tên và không di chuyển bảng hay cột nào — dùng lại đúng các cột đã có từ V08 (`tblPhysicalCardRequest`) và V11 (`tblPassAllocation`, `tblPassAllocationLine`). Chữ ký ba giao diện liên module (`RideQuery`, `SalesQuery`, `PassAllocation`) là **lần đầu chốt** — đã ghi vào `docs/specs/architecture/03-giao-dien-module.md`; Bảo cần đọc dòng `RideQuery` trước khi viết mã gọi thật, Kiên cần đọc dòng `PassAllocation` trước khi nối kỳ bù trừ thật.
