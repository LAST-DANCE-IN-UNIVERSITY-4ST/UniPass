# ADR-0003: Một công thức chỉ nằm ở một backend

| Mục | Giá trị |
|---|---|
| Trạng thái | `PROPOSED` |
| Ngày | 2026-10-07 |
| Người quyết | Chưa chọn. Cần trả lời trước task code đầu tiên. |

## Bối cảnh

Repo sẽ có màn hình Next.js, API FastAPI, và API Spring Boot. Công thức giá, tạm giữ, và DTi nếu viết hai lần sẽ lệch và không kịp 20/11.

Nguồn: [00-danh-gia-va-pham-vi.md](../../../database/00-danh-gia-va-pham-vi.md), mục lịch.

## Quyết định

Chưa chốt. Hai hướng đang để ngỏ:

| Hướng | Ý |
|---|---|
| A | FastAPI giữ công thức. Spring Boot không tính lại. |
| B | Spring Boot giữ công thức. FastAPI không tính lại. |

Next.js chỉ hiện số API trả về.

## Hệ quả

Khi trạng thái còn `PROPOSED`, agent không code công thức ở backend nào. Sau khi chọn, ghi hướng vào ô này và đổi trạng thái thành `ACCEPTED`.
