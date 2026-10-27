# Delivery: UNI-23 — Seed giá và ba sản phẩm vé

## Tóm tắt

Một migration Flyway mới `V18__fare_catalog_seed.sql`:
- Tạo `tblLegalDocument` và `tblTransportMode`.
- Thêm 3 khóa ngoại (`ON DELETE RESTRICT`) và 3 chỉ mục: `tblFareRule.ModeId`, `tblFareRule.LegalDocumentId`, `tblTicketPrice.LegalDocumentId`.
- Seed 15 dòng: 2 văn bản (QĐ 3316, QĐ 3553, `OFFICIAL`), 2 phương thức (`BUS` = 1, `METRO` = 2), 4 `tblFareRule` (buýt 3.000 + 450/km, metro 8.000 + 850/km, điện tử và tiền mặt), 3 `tblTicketProduct` (`MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH`, `MULTIMODAL`, 1/7/30 ngày), 4 `tblTicketPrice` (50.000 / 200.000 / 500.000 phổ thông, 250.000 ưu tiên tháng).
- Danh sách P0 thêm hai bảng (42 → 44). Không có Java production, không endpoint.

## Files staged

| File |
|---|
| `server/src/main/resources/db/migration/V18__fare_catalog_seed.sql` (mới) |
| `server/src/test/java/vn/unipass/SchemaMigrationTest.java` |
| `docs/database/00-danh-gia-va-pham-vi.md` |
| `docs/database/README.md` |
| `docs/overview/00-muc-luc.md` |
| `docs/overview/chuong-1-co-so/tuan-anh/uni-23-seed-gia-ve.md` (mới) |
| `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-23-seed-gia-ve.md` (mới) |
| `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-23-seed-gia-ve.md` (mới) |
| `.vibe/UNI-23/DELIVERY.md` |

Không stage: `CLAUDE.md` (sửa từ trước, ngoài task), `.mcp.json`, `.vibe/UNI-23/` còn lại. `docs/api/` không đổi (không có endpoint).

## Commit message đề xuất

```
UNI-23: seed fare rules, three multimodal ticket products and prices (V18)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

## Chạy và triển khai

1. Flyway áp V18 khi máy chủ Spring Boot khởi động: `docker compose up -d server` (đặt `SERVER_NO_NEW_PRIVILEGES=false` trong `.env` nếu Docker báo `operation not permitted`).
2. Kiểm tra: log có `Migrating schema "public" to version "18 - fare catalog seed"`.
3. Không sửa V03, V06 đã chạy (checksum Flyway).

## Biến môi trường (chỉ tên)

`POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_APP_USER`, `POSTGRES_APP_PASSWORD`. Không thêm biến mới.

## Kết quả test (bước 4)

`cd server && sh ./mvnw -B -Dtest=SchemaMigrationTest test` (nạp `.env`, `POSTGRES_PORT=5435`): 24 test, 0 lỗi, `BUILD SUCCESS`, 27/10/2026. T1–T17 đạt. Review: `KHỚP SPEC`.

## Còn mở

- Ngày hiệu lực giá vé thời gian: dữ liệu theo QĐ 3316 (27/06/2025), thông báo Sở Xây dựng nói 01/09/2026.
- Giá buýt cũ (QĐ 5290) chưa seed.
- Tên mã `QD_DINH_CHINH_3316_2025` do kế hoạch đặt.
