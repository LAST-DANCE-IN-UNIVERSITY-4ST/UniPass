# Plan: UNI-23 — Seed giá và ba sản phẩm vé

Status: `APPROVED` (auto-advance từ approve 1, 27/10/2026)
Spec: `.vibe/UNI-23/SPECS.md` (APPROVED 27/10/2026)
Framework: Spring Boot 3.4 + Flyway (`unipass-spring-boot`). Task này **không có Java production, không endpoint, không công thức**. Chỉ một migration SQL, hai tài liệu thiết kế và test.

## 1. Files

| # | File | Làm gì | Spec |
|---|---|---|---|
| F1 | `server/src/main/resources/db/migration/V18__fare_catalog_seed.sql` (mới) | Tạo `tblLegalDocument`, `tblTransportMode`; thêm 3 khóa ngoại và 3 index; seed 2 văn bản, 2 mode, 4 `tblFareRule`, 3 `tblTicketProduct`, 4 `tblTicketPrice` | §1.1–1.10 |
| F2 | `server/src/test/java/vn/unipass/SchemaMigrationTest.java` (sửa) | Đổi phiên bản mong đợi `17` → `18`; thêm các ca T2–T17 của `TEST.md` | §1.11, TEST.md |
| F3 | `docs/database/00-danh-gia-va-pham-vi.md` (sửa §3) | Ghi `tblLegalDocument` (nhóm Giá) và `tblTransportMode` (nhóm Mạng) vào P0; **42 → 44 bảng** | §3 (Data), Q1, Q3 |
| F4 | `docs/database/README.md` (sửa dòng 26) | "42 bảng" → "44 bảng" | §3 (Data) |

Không sửa `V06__fare.sql`, `V03__network.sql` (đã chạy; đổi nội dung làm lệch checksum Flyway). Dòng chú thích "tblTransportMode and tblLegalDocument are not P0" ở hai file đó sẽ lỗi thời; V18 ghi chú lại ở đầu file.

Không đụng `V03`, `V10`, `V11` (Q8). Không thêm thư viện.

## 2. Thiết kế `V18__fare_catalog_seed.sql`

Thứ tự (bảng cha trước, dòng cha trước dòng con):

1. `create table tblLegalDocument` — cột 04 §4.1: `LegalDocumentId` integer identity PK, `DocumentCode` varchar(40) UX, `DocumentNo` varchar(60) null, `Title` varchar(300), `IssuingBody` varchar(150), `SignedDate`, `EffectiveDate` date null, `DocumentStatus` varchar(12) `CK in ('DRAFT','OFFICIAL','SUPERSEDED')`, `FileKey` varchar(300) null; cột audit AC-FULL y hệt V06 (`CreatedAt/By`, `UpdatedAt/By`, `RowVersion`, FK về `tblUserAccount`).
2. `create table tblTransportMode` — 02 §4.3: `ModeId` smallint PK (gán tay, không identity, để `BUS = 1`, `METRO = 2` cố định), `ModeCode` varchar(10) UX, `ModeName` varchar(50); cột audit AC-FULL.
3. `alter table tblFareRule add constraint FK_tblFareRule_Mode (ModeId) → tblTransportMode on delete restrict`; `FK_tblFareRule_LegalDocument (LegalDocumentId) → tblLegalDocument on delete restrict`. `alter table tblTicketPrice add constraint FK_tblTicketPrice_LegalDocument … on delete restrict` (04 §5). Cộng ba index `IX_tblFareRule_Mode`, `IX_tblFareRule_LegalDocument`, `IX_tblTicketPrice_LegalDocument` (khóa ngoại phải có index, `unipass-backend`).
4. Seed — mọi dòng `CreatedBy = UpdatedBy = '00000000-0000-7000-8000-000000000001'` (SPECS §1.10). Dòng con tra dòng cha theo mã bằng sub-select, không gõ số id.

| Bảng | Dòng seed |
|---|---|
| `tblLegalDocument` | `QD_VE_LIEN_THONG_2025` — `3316/QĐ-UBND`, ký và hiệu lực 2025-06-27, `OFFICIAL`, `UBND Thành phố Hà Nội`; `QD_DINH_CHINH_3316_2025` — `3553/QĐ-UBND`, ký và hiệu lực 2025-06-30, `OFFICIAL`, cùng cơ quan. Mã thứ nhất theo ví dụ 04 §4.1; mã thứ hai do kế hoạch đặt (tên nhận dạng, không phải số liệu) |
| `tblTransportMode` | `BUS` = 1 "Xe buýt"; `METRO` = 2 "Đường sắt đô thị" |
| `tblFareRule` | `BUS_ELECTRONIC_2025`, `BUS_CASH_2025`, `METRO_ELECTRONIC_2025`, `METRO_CASH_2025`; giá, cự ly và làm tròn theo SPECS §1.5–1.6; `Status = 'ACTIVE'`; `ValidDuring = daterange(date '2025-06-27', null)`; gắn QĐ 3316 |
| `tblTicketProduct` | bảng SPECS §1.7 |
| `tblTicketPrice` | bảng SPECS §1.8; `ValidDuring = daterange(date '2025-06-27', null)`; gắn QĐ 3316 |

Mỗi khối `insert` có một dòng chú thích SQL nêu nguồn (`docs/database/…`). Không có mật khẩu hay bí mật. Không có hàm hay trigger.

Ràng buộc loại trừ `EX_tblFareRule_Active (ModeId, PaymentClass, ValidDuring &&) where Status = 'ACTIVE'`: bốn dòng khác nhau ở `(ModeId, PaymentClass)` nên không chồng lấn. `btree_gist` đã bật ở V01.

## 3. Thứ tự làm

Bước 3: F1, F3, F4, rồi review tĩnh `unipass-review` (không chạy test). Bước 4: viết F2, chạy test, rồi viết overview. Gate chỉ cho thêm file test ở bước 4 (`orchestrator.md`).

## 4. Test

| Việc | Giá trị |
|---|---|
| File scenario | `SchemaMigrationTest.java` (F2), ca T1–T17 trong `TEST.md` |
| File unit | Không có. Task không thêm lớp Java nào, nên không có hành vi cấp đơn vị. Quy tắc dữ liệu kiểm bằng scenario trên Flyway thật (`TEST.md` "Unit behaviors") |
| Điều kiện chạy | PostgreSQL local (`docker compose up -d postgres`) và biến `POSTGRES_PASSWORD` trong môi trường. Không có database: UniBot dừng và báo lệnh người dùng phải chạy, không ghi "đạt" |
| Lệnh (từ `server/`) | Maven wrapper, lọc theo lớp `SchemaMigrationTest`. Lệnh đầy đủ ghi vào `TEST.md` ở bước 4 |

Số khóa `8.595` nằm ở T17 như ca "seed khớp số khóa". Ca engine 8.595 / 18.625 / 4.000 và chia 216.585 + 83.415 thuộc task engine và task chia (Tuấn Anh); task này không viết engine.

## 5. API docs (`unipass-api-docs`)

Không thêm hay đổi endpoint. Không có annotation. Ở bước 4 chạy kiểm xuất OpenAPI để chắc `docs/api/` không đổi.

## 6. Overview (viết sau khi test đạt, bước 4)

Chức năng thuộc module Thu (Tuấn Anh). `tblTransportMode` là bảng của Đo nhưng do task này thêm theo Q3 và Q8, nên trang đặt dưới `tuan-anh`.

| File | Nội dung |
|---|---|
| `docs/overview/chuong-1-co-so/tuan-anh/uni-23-seed-gia-ve.md` | Cơ sở: công thức giá, ba vé đa phương thức, căn cứ QĐ 3316/3553 |
| `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-23-seed-gia-ve.md` | Thiết kế: 5 bảng, khóa ngoại, dòng seed |
| `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-23-seed-gia-ve.md` | Cài đặt: V18, ca kiểm thử và kết quả |
| `docs/overview/00-muc-luc.md` | Thêm dòng mục lục |

`docs/report/` không cập nhật; chờ người dùng chọn chạy `unipass-gen-docs`.

## 7. Câu hỏi CRITICAL cho review

Không còn: mọi con số có Answer hoặc nguồn.

## 8. Rủi ro đã thấy

| Rủi ro | Cách xử lý |
|---|---|
| `SchemaMigrationTest` đã chứa ca của UNI-13; thêm T2–T17 làm file dài | Giữ một file (cùng DB, cùng Flyway), `@DisplayName("UNI-23 T… ")` để tách |
| `tblTransportMode` thuộc module của Bảo; Bảo có thể tạo trùng ở task tuyến | Người dùng đã báo Bảo (Q8). V18 dùng `create table` thường: nếu Bảo thêm trước, Flyway báo lỗi rõ, không im lặng |
| Mã `QD_DINH_CHINH_3316_2025` do kế hoạch đặt | Ghi rõ ở trên; người duyệt đổi nếu muốn mã khác |
