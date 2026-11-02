Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-32
Nguồn tham chiếu: `.vibe/UNI-32/SPECS.md`, `.vibe/UNI-32/PLAN.md`, `docs/database/06-ticket-sales.md` §4.6, `docs/database/08-revenue-clearing.md` §4.3, §4.4, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế hồ sơ thẻ cứng và phân bổ DTi

## 2.1. Yêu cầu chức năng

- Nhận hồ sơ xin thẻ cứng qua web, không cần đăng nhập; giao tận nơi bắt buộc địa chỉ, nhận tại 1 Kim Mã không cần.
- Đọc vé thời gian đã kích hoạt để phân bổ (nội bộ module Thu, không có bên ngoài gọi).
- Chia một số tiền theo trọng số nguyên, bù phần dư lớn nhất cho dòng lệch nhiều nhất.
- Chia giá vé theo số ngày mỗi tháng mà vé chạm tới, cùng luật phần dư.
- Tính và lưu phân bổ cho mỗi cửa sổ; mở hai hàm cho Kiên đọc và đánh dấu đã vào kỳ.

## 2.2. Giao diện

| Lệnh | Đường dẫn | Quyền | Thành công |
|---|---|---|---|
| Nộp hồ sơ thẻ cứng | `POST /physical-card-requests` | Công khai, không cần đăng nhập | 201 |

Không có endpoint cho `SalesQuery`, `PassAllocation` hay `RideQuery` — cả ba là interface Java nội bộ hoặc liên module, gọi trực tiếp giữa các bean, giống `RideWalletService`/`TicketLifecycle` của các task trước.

| Giao diện | Bên cung cấp | Bên dùng | Chữ ký |
|---|---|---|---|
| `SalesQuery` | Tuấn Anh | Tuấn Anh (nội bộ) | `timePassesActivatedBy(asOf)` → vé đã kích hoạt |
| `RideQuery` | Bảo (chưa có mã) | Tuấn Anh | `ridesOfTicketInWindow(ticketId, start, end)` → lượt và quãng đường theo tuyến |
| `PassAllocation` | Tuấn Anh | Kiên | `allocateDueWindows(asOf)` (job), `findForPeriod(start, end, runId)`, `markIncludedInSettlement(ids, runId)` |

## 2.3. Dữ liệu

Không migration mới. Dùng lại `tblPhysicalCardRequest`, `tblPassAllocation`, `tblPassAllocationLine` (đã có cột đủ từ V08/V11), `tblPassengerTicket`, `tblTicketProduct` (UNI-30/31), và đọc `tblOrganization`, `tblTransportMode`, `tblFareRule` đã seed từ trước. Thêm hai cấu hình đọc từ `.env`: `PHYSICAL_CARD_UPLOAD_DIR` (thư mục lưu ảnh) và `PHYSICAL_CARD_ID_NUMBER_PEPPER` (khóa băm CCCD, không dùng chung khóa thẻ ảo).

## 2.4. Thứ tự xử lý

### Nộp hồ sơ thẻ cứng

| Bước | Việc |
|---|---|
| 1 | Kiểm ràng buộc: giao tận nơi phải có địa chỉ (từ chối 400 nếu thiếu) |
| 2 | Lưu ba ảnh vào đĩa cục bộ, lấy lại ba khóa lưu trữ |
| 3 | Băm số CCCD bằng HMAC-SHA256, không lưu số gốc |
| 4 | Ghi `tblPhysicalCardRequest` ở `SUBMITTED`, không có người đăng nhập (`UpdatedBy` = tài khoản hệ thống) |

### Job phân bổ (`allocateDueWindows`)

| Bước | Việc |
|---|---|
| 1 | Đọc mọi vé thời gian đã kích hoạt qua `SalesQuery` |
| 2 | Với mỗi vé, tính các cửa sổ theo tháng và phần giá mỗi cửa sổ |
| 3 | Bỏ qua cửa sổ chưa đến hạn (`WindowEnd` sau `asOf`) hoặc đã có phân bổ |
| 4 | Gọi `RideQuery` lấy chuyến trong cửa sổ; không có chuyến thì ghi quỹ chưa chia, có thì chia theo trọng số và ghi từng dòng tuyến |

## 2.5. Quyết định thiết kế

- **A4 (nơi lưu ảnh, SPECS Q1):** đĩa cục bộ của máy chủ, thư mục đọc từ `.env`, tên tệp ngẫu nhiên — đủ cho demo, không phải hạ tầng lưu trữ thật.
- **Chữ ký `RideQuery` (SPECS Q2):** vì module Đo chưa có mã, Thu tự định nghĩa interface theo đúng mẫu `NetworkQuery` (UNI-27): mặc định production ném lỗi, test dùng bản giả. Đã ghi vào `docs/specs/architecture/03-giao-dien-module.md` để báo Bảo trước khi Bảo viết mã gọi thật.
- **Job chạy bằng lệnh gọi tay, không `@Scheduled` (SPECS Q3(1)):** chưa có yêu cầu rõ giờ chạy hay múi giờ; để Kiên hoặc một tác vụ sau tự gọi.
- **Không làm luồng duyệt hồ sơ thẻ (SPECS Q3(2)):** "Xong khi" của ticket chỉ nói về nhận hồ sơ và từ chối thiếu địa chỉ, không nói về duyệt.
- **API hồ sơ thẻ công khai, không đăng nhập (SPECS Q4):** đúng đối tượng người dùng (không dùng app).
- **Chứng minh "Kiên đọc được" bằng test gọi trực tiếp (SPECS Q5):** vì mã của Kiên (kỳ bù trừ) cũng chưa có, giống cách UNI-27/31 đã làm với `RideWalletService`/`TicketLifecycle`.
- **Tiền mặt thu hộ của `SalesQuery` bị bỏ:** theo quyết định có sẵn từ 30/10/2026 (Q11 của domain 08), không phải quyết định mới của task này.
- **Khóa lưu ảnh không bao giờ lấy từ tên tệp client (sửa theo `auto-review` vòng 1, F1/F2):** endpoint `/physical-card-requests` công khai, không đăng nhập (Q4), nên không được tin tên tệp client gửi lên. `LocalPhotoStorageService.store` đổi sang: khóa luôn là `UUID.randomUUID()` + đuôi cố định (`.jpg`/`.png`) suy ra từ loại ảnh server tự xác nhận bằng so khớp magic byte (JPEG `FF D8 FF`, PNG `89 50 4E 47`) với `Content-Type` khai báo — tên tệp gốc không còn được đọc ở đâu cả, nên không còn đường nào ghi ra ngoài `UPLOAD_DIR`; tệp không đúng JPEG/PNG bị từ chối `400 INVALID_PHOTO_FORMAT` trước khi ghi đĩa.
- **`findForPeriod` loại trừ tường minh phân bổ `VOID` (R1, người dùng chọn theo đề xuất 02/11/2026):** một phân bổ đã `VOID` (ví dụ vé bị hoàn sau khi đã tính DTi) không phải tiền phải trả cho ai — kỳ bù trừ của Kiên không được thấy dòng đó, dù `WindowEnd` của nó vẫn rơi trong kỳ. `PassAllocationRepository.findForPeriod` thêm điều kiện `status <> VOID` cạnh điều kiện `INCLUDED_IN_SETTLEMENT` đã có.
- **`markIncludedInSettlement` không cướp một phân bổ đã thuộc kỳ khác (R2, người dùng chọn theo đề xuất 02/11/2026):** nếu Kiên gọi hàm đánh dấu với id của một phân bổ đã `INCLUDED_IN_SETTLEMENT` dưới một kỳ khác (có thể đã duyệt xong), hàm bỏ qua id đó — không ghi đè `Status`/`SettlementRunId` — và ghi một dòng `tblSystemLog` mức `WARN`; các id còn lại trong cùng lô vẫn được đánh dấu bình thường, không ném lỗi làm hỏng cả lô.

## 2.6. Điểm cần xác nhận

- Chữ ký `RideQuery` chỉ là đề xuất của bên dùng (Thu); khi Bảo thực sự xây `RideQuery`, cần đối chiếu lại đúng ba tham số (`passengerTicketId`, `windowStart`, `windowEnd`) và cách lọc chuyến.
- Hồ sơ thẻ cứng chưa có luồng duyệt, sản xuất, giao hàng — "designed, not built" theo đúng phạm vi task.
- Việc kiểm ảnh thật ở `LocalPhotoStorageService` mới dừng ở so khớp magic byte JPEG/PNG và đuôi cố định — không giải mã/soi nội dung ảnh (ví dụ ảnh hỏng giữa file, ảnh chứa payload khác sau phần header hợp lệ); đủ để chặn path traversal và tệp không phải ảnh, nhưng không phải kiểm định an toàn nội dung đầy đủ.
