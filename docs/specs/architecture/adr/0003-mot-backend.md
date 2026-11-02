# ADR-0003: Một công thức chỉ nằm ở một backend

| Mục | Giá trị |
|---|---|
| Trạng thái | `ACCEPTED` |
| Ngày | 2026-10-08 |
| Người quyết | Nhóm UniPass. Chọn Spring Boot trong file kiến trúc demo. |

## Bối cảnh

Repo có màn hình Next.js và API Spring Boot. Công thức giá và DTi nếu viết thêm ở một backend khác sẽ lệch và không kịp 20/11.

Nguồn: [02-cong-nghe-va-demo.md](../02-cong-nghe-va-demo.md).

## Quyết định

Hướng B. Spring Boot giữ công thức giá, tạm giữ và DTi. Không dựng FastAPI.

Next.js chỉ hiện số API trả về.

Spring Boot 3.4, Java 21, gói `vn.unipass`, Maven Wrapper. Bố cục `server/`.

## Hệ quả

Task code công thức chỉ được sửa trong `server/`. Màn hình nằm ở `web/`.

## Sửa đổi 2026-11-02 (UNI-37)

Người dùng xác nhận mở một ngoại lệ duy nhất: dựng một service Python/FastAPI (`api/`) **chỉ để huấn luyện và phục vụ model gợi ý vé** (xác suất khách sẽ bấm nhận một gợi ý, domain AI, `tblAiModelRegistry`/`tblTicketRecommendation`). Ngoại lệ này không đổi quyết định gốc:

- Công thức giá, tạm giữ, DTi **vẫn chỉ nằm ở Spring Boot**. FastAPI không tính, không đọc lại và không ghi đè số tiền nào (UP-AI-04, UP-AI-05).
- FastAPI chỉ nhận đầu vào không phải tiền (số chuyến, cự ly gộp, số tiền tiết kiệm **đã tính xong** ở Spring Boot) và trả về một con số xác suất; không có đường nào từ FastAPI viết vào `tblLedgerEntry`, `tblAccountBalance`, `tblTicketPrice`, `tblPassAllocation*`, `tblSettlement*`.
- Spring Boot gọi FastAPI qua HTTP trong tiến trình job gợi ý (ngoại lệ so với "module gọi nhau bằng hàm trong process" — luật đó áp cho ba module Thu/Đo/Chia & Duyệt, không áp cho dịch vụ AI này).
- Thêm một container `api` trong Docker Compose. Chi tiết: `docs/specs/architecture/02-cong-nghe-va-demo.md §2`, `.vibe/UNI-37/PLAN.md`.

Nguồn: hội thoại UniBot UNI-37, 02/11/2026.
