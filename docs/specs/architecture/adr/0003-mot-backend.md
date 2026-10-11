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
