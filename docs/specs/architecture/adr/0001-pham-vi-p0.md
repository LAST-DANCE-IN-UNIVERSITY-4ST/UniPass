# ADR-0001: Chỉ code nhóm bảng P0 đến 20/11/2026

| Mục | Giá trị |
|---|---|
| Trạng thái | `ACCEPTED` |
| Ngày | 2026-10-07 |
| Người quyết | Nhóm UniPass, ghi trong `docs/database/00-danh-gia-va-pham-vi.md` |

## Bối cảnh

Thiết kế có khoảng 91 bảng. Hạn nộp là 20/11/2026. Code hết rồi mới test bù trừ thì không kịp.

## Quyết định

Chỉ migration và code các bảng liệt kê là P0 trong [00-danh-gia-va-pham-vi.md](../../../database/00-danh-gia-va-pham-vi.md). Bảng còn lại giữ trong tài liệu để hội đồng thấy thiết kế.

## Hệ quả

Mỗi SRS ghi ưu tiên `P0` hoặc `Giấy`. Task code không thêm bảng `Giấy` trừ khi người duyệt nói khác ở bước 1.
