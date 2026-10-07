# ADR-0002: Tiền là số nguyên VND, cự ly là mét

| Mục | Giá trị |
|---|---|
| Trạng thái | `ACCEPTED` |
| Ngày | 2026-10-07 |
| Người quyết | Nhóm UniPass |

## Bối cảnh

Giá vé và DTi phải cộng lại đúng từng đồng. Số thực làm lệch phép chia.

Nguồn: [README database, mục kiểu dữ liệu](../../../database/README.md). Trọng số DTi là `bigint` theo milli-VND.

## Quyết định

Mọi số tiền trong code là số nguyên VND. Mọi cự ly đưa vào công thức là mét. Không dùng float cho cước. Tạo số tiền từ float thì từ chối, không làm tròn hộ.

## Hệ quả

Test dùng các số đã chốt: 8.595, 18.625, 4.000, 216.585 và 83.415. Không sửa số đó cho test chuyển xanh.
