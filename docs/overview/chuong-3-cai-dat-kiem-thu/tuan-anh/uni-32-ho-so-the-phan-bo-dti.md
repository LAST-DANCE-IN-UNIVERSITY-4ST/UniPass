Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-32
Nguồn tham chiếu: `.vibe/UNI-32/SPECS.md` §6, `.vibe/UNI-32/PLAN.md`, `.vibe/UNI-32/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm hồ sơ thẻ cứng và phân bổ DTi

## 3.1. Kiến trúc

### 3.1.1. Website

Spec không nêu phần này. Task này chỉ có backend.

### 3.1.2. Backend

Spring Boot 3.4, Java 21. `PhysicalCardRequestController` nhận hồ sơ (multipart). `SalesQueryServiceImpl`, `PassAllocationServiceImpl` không có controller — gọi trực tiếp giữa bean. Quy tắc thuần ở `service.calculator.DtiAllocationCalculator` (trọng số, chia phần dư lớn nhất, cửa sổ theo tháng, chia theo ngày).

### 3.1.3. PostgreSQL

PostgreSQL 16. Không migration mới; dùng lại `tblPhysicalCardRequest` (V08), `tblPassAllocation`, `tblPassAllocationLine` (V11).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo

Bốn enum mới (`PhysicalCardRequestStatus`, `PhysicalCardChannel`, `CardDeliveryMethod`, `RequestedRiderClass`, `PassAllocationStatus`, `AllocationBucket`), ba entity mới (`PhysicalCardRequest`, `PassAllocation`, `PassAllocationLine`), hai cấu hình `.env` mới (`PhysicalCardProperties`), một lớp băm riêng (`IdNumberHasher`), một dịch vụ lưu ảnh (`LocalPhotoStorageService`), hai mã lỗi mới (`DELIVERY_ADDRESS_REQUIRED`, `INVALID_PHOTO_FORMAT` — thêm sau `auto-review` vòng 1, xem dưới). Giao diện mới `RideQuery` (mặc định ném lỗi, `NotConnectedRideQuery`), `SalesQuery`, `PassAllocationService` (giao diện `PassAllocation` cho Kiên).

### 3.2.2. Các API

Một endpoint `POST /physical-card-requests`, nhóm `1-thu`, công khai. Tài liệu ở `docs/api/thu.md` và `docs/api/openapi.json`, `check=ok`.

### 3.2.3. Cơ sở dữ liệu và kết nối

Mỗi lần nộp hồ sơ hoặc tính một cửa sổ chạy trong một giao dịch. Job phân bổ bỏ qua cửa sổ đã có bằng một truy vấn `existsBy...` trước khi ghi, khớp đúng ràng buộc duy nhất đã có ở CSDL (`UX_tblPassAllocation_Window`).

## 3.3. Cài đặt phía client

Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker, database `unipass_wallet_test`. Module Đo (RideQuery) và module Chia & Duyệt (SettlementRun thật) đều chưa có mã, nên test gọi trực tiếp các bean và tự dựng tối thiểu dữ liệu tuyến/kỳ cần cho khóa ngoại. Lệnh chạy: `scripts/unipass.sh test`. Cả bộ: 574 test, 0 lỗi (sau khi sửa theo `auto-review` vòng 1, xem bên dưới).

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Hồ sơ thẻ | T1-T3 | Giao tận nơi có/thiếu địa chỉ, nhận tại 1 Kim Mã | Đạt |
| Lưu ảnh, băm CCCD | T4, T5 | Ảnh lưu đúng byte trên đĩa; CCCD không lưu dạng gốc | Đạt |
| `SalesQuery` | T6 | Chỉ trả vé đã kích hoạt | Đạt |
| Chia DTi (số đã chốt) | T7, T8 | 300.000→216.585+83.415; 500.000 buýt/metro→209.924+290.076 (qua U1-U5) | Đạt |
| Cửa sổ theo tháng, có chuyến | T9, T11 | Chuyến tháng 11 vào đúng cửa sổ 01/11-13/11; tổng dòng bằng phần giá | Đạt |
| Cửa sổ không có chuyến | T10 | Vào quỹ chưa chia, không sinh dòng tuyến | Đạt |
| Không trùng cửa sổ | T12 | Gọi job hai lần không ghi thêm | Đạt |
| Giao diện cho Kiên | T13 | Đọc theo kỳ, đánh dấu đã vào kỳ, đọc lại không còn | Đạt |
| Ảnh giả mạo, tên tệp path traversal | T14 | `photoFront` sai magic byte, tên tệp `../../../../tmp/evil.jpg` → `400 INVALID_PHOTO_FORMAT`, không có tệp ghi ra ngoài `UPLOAD_DIR` | Đạt |
| `SalesQuery` loại vé đã hủy | T15 | Vé đã kích hoạt rồi bị đặt `Status = CANCELLED` bằng tay → không được trả về | Đạt |
| `findForPeriod` loại `VOID` | T16 | Phân bổ bị đặt `Status = VOID` dù `WindowEnd` vẫn trong kỳ → không được trả về | Đạt |
| `markIncludedInSettlement` không cướp phân bổ của kỳ khác | T17 | Phân bổ 1 đã thuộc kỳ A; đánh dấu lô gồm phân bổ 1 và 2 sang kỳ B → phân bổ 1 vẫn thuộc kỳ A, phân bổ 2 thuộc kỳ B | Đạt |

**Hàng kiểm thử đơn vị (12 test cho U1 đến U11 — Calculator 9 + hai Mapper 3):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1, U2 | Trọng số milli-VND của buýt và metro | Đạt |
| U3, U4 | Chia theo trọng số, hai số đã chốt (300k, 500k) | Đạt |
| U5 | Hòa phần dư chọn theo `RouteId` | Đạt |
| U6, U7 | Cửa sổ theo tháng: vé ngày một cửa sổ; vé tháng hai cửa sổ 17+13 ngày | Đạt |
| U8 | Chia theo ngày, số đã chốt (283.333+216.667) | Đạt |
| U9 | Hòa phần dư chọn theo `WindowStart` | Đạt |
| U10, U11 | Hai mapper chép đúng trường, không tính lại | Đạt |

Chạy riêng từng lớp: `DtiAllocationCalculatorTest` 9/9, `PhysicalCardRequestMapperTest` 1/1, `PassAllocationMapperTest` 2/2, `PhysicalCardRequestScenarioTest` 6/6, `SalesQueryScenarioTest` 2/2, `PassAllocationScenarioTest` 6/6, cả bộ 574/574, 0 lỗi. `scripts/unipass.sh docs`: export=ok, check=ok (không có endpoint nào thay đổi ở vòng sửa review).

### Sửa theo `auto-review` vòng 1

`REVIEW.md` vòng 1 ban đầu kết luận `KHÔNG KHỚP`: một Blocker mức Nghi ngờ (nghi path traversal khi ghi ảnh hồ sơ thẻ cứng), hai Major xác nhận (chưa kiểm nội dung ảnh thật; `SalesQuery` thiếu lọc `Status`), hai Minor xác nhận (múi giờ UTC thay vì giờ Việt Nam; N+1 ở `findForPeriod`), và hai câu hỏi CRITICAL (R1: `findForPeriod` có nên trả phân bổ `VOID`; R2: `markIncludedInSettlement` có nên được phép âm thầm cướp một phân bổ đã thuộc kỳ khác). Người dùng trả lời cả R1 và R2 "làm theo đề xuất hết" (02/11/2026). Đã sửa cả năm phát hiện và theo đúng hai đề xuất, thêm T14-T17 chứng minh:

| # | Phát hiện | Sửa | Ca test thêm |
|---|---|---|---|
| F1 | Blocker — khóa ảnh dựng từ tên tệp client, có thể ghi ra ngoài `UPLOAD_DIR` | `LocalPhotoStorageService.store`: khóa luôn là `UUID.randomUUID()` + đuôi suy từ loại ảnh server xác nhận, không đọc tên tệp client | T14 |
| F2 | Major — không kiểm nội dung ảnh thật | Thêm so khớp magic byte JPEG/PNG trước khi ghi, từ chối `400 INVALID_PHOTO_FORMAT` (mã lỗi mới) | T14 |
| F3 | Major — `SalesQuery` không lọc `Status`, có thể trả vé `CANCELLED`/`REFUNDED` vào phân bổ | Thêm lọc `Status in (ACTIVE, EXHAUSTED, EXPIRED)` ở `PassengerTicketRepository`/`SalesQueryServiceImpl`, đúng câu B3 | T15 |
| F4 | Minor — `activationCutoff` dùng `ZoneOffset.UTC` | Đổi sang `LedgerBusinessDate.VIETNAM`, đúng quy ước toàn repo | — (đọc mã) |
| F5 | Minor — N+1 ở `findForPeriod` | Gộp một truy vấn `findByPassAllocationIdIn` thay cho gọi lặp theo từng phân bổ | — (đọc mã) |
| R1 | CRITICAL — phân bổ `VOID` có bị `findForPeriod` trả về không | `PassAllocationRepository.findForPeriod` loại trừ tường minh `Status = VOID` | T16 |
| R2 | CRITICAL — `markIncludedInSettlement` có cướp phân bổ của kỳ khác không | Bỏ qua (không ghi đè) phân bổ đã `INCLUDED_IN_SETTLEMENT` dưới một kỳ khác, ghi log `WARN`, phần còn lại của lô vẫn được đánh dấu | T17 |

Chạy lại sau khi sửa: `PhysicalCardRequestScenarioTest` 6/6, `SalesQueryScenarioTest` 2/2, `PassAllocationScenarioTest` 6/6, cả bộ 574/574, 0 lỗi.

### Sửa theo `auto-review-round2`

`REVIEW-2.md` cho điểm 2/3, không chặn `approve 4`, hai ghi chú Minor đã sửa: (G1) `PhysicalCardRequestController` chưa ghi `INVALID_PHOTO_FORMAT` vào mô tả lỗi 400 — đã sửa, chạy lại `scripts/unipass.sh docs` (export=ok, check=ok, `docs/api/thu.md`/`openapi.json` đã có); (G2) `PassengerEntitlementId = NULL` (A5) chưa có assertion test — đã thêm vào ca T1 có sẵn, không cần ca mới. Chạy lại: cả bộ 574/574, 0 lỗi.

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`.
