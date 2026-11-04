# Delivery: UNI-62 — Bắt buộc dùng MapStruct trong mọi task code backend

## Tóm tắt

Bắt buộc dùng MapStruct cho mọi chuyển đổi entity sang DTO response trong backend Java (trước đây rule/skill chỉ khuyến nghị, không bắt buộc, và năm chỗ vẫn viết tay). Task này:

- Thêm bốn mapper mới (`mapper/WalletMapper.java`, `FareMediumMapper.java`, `TicketOrderMapper.java`, `FareMapper.java`), tiêm vào năm service và xóa toàn bộ hàm `toResponse`/`toOrderResponse`/`toTicketResponse` viết tay cũng như `PaymentResponse.builder()` chép trường entity (Q2 phương án b: chuyển cả 5 hàm, và Q5: chuyển thêm 3 chỗ `PaymentResponse`, `getFareWeightRate`, `quote`).
- Không đổi công thức tiền, không đổi hình dạng JSON của bất kỳ endpoint nào, không đổi giá trị Expected của test cũ.
- Cập nhật rule/skill (`unipass-plan`, `unipass-implement`, `unipass-review` + checklist, `unipass-spring-boot`, `unipass-backend`, cả `.claude/` và `.cursor/`) và `CLAUDE.md`/`AGENTS.md` để ghi rõ MapStruct là bắt buộc, không còn ngoại lệ viết tay.
- Giữ nguyên bốn chỗ `Response.builder()` không phải chép từ entity hoặc là ghép DTO đã ánh xạ sẵn: `QrCodeResponse`, `PayTicketOrderResponse`, `LoginResponse` (hai chỗ) — theo Q1/Q5.

## Kết quả review (bước 4)

- `REVIEW.md` (round 1): **KHỚP SPEC**. Không Blocker, không Major. Một Minor (F1): lệnh grep T9 trong `TEST.md` khớp luôn lời gọi `ticketOrderMapper.toOrderResponse(...)`/`toTicketResponse(...)`, không chỉ hàm viết tay cũ — không phải lỗi mã (đã xác nhận bằng cách đọc trực tiếp cả 5 service), hoãn sửa lệnh grep sang task kế tiếp có chạm các file này (D1).
- `REVIEW-2.md` (round 2): **3/3**, tự kiểm độc lập, không có phát hiện mới.
- `SPECS.md` §6: đã điền Trace spec → mã → test, kết luận `KHỚP SPEC`.

## Kết quả test (bước 4)

- `scripts/unipass.sh test` (cả bộ): **436/436, 0 lỗi, 0 thất bại** (gồm 8 test mapper mới: `WalletMapperTest` 2, `FareMediumMapperTest` 1, `TicketOrderMapperTest` 3, `FareMapperTest` 2; các test UNI-24 đến UNI-30 giữ nguyên kết quả).
- `scripts/unipass.sh docs`: `export=ok`, `check=ok`, không có diff ở `docs/api/`.

## File đã stage

Mã sản xuất:
- `server/src/main/java/vn/unipass/mapper/WalletMapper.java` (mới)
- `server/src/main/java/vn/unipass/mapper/FareMediumMapper.java` (mới)
- `server/src/main/java/vn/unipass/mapper/TicketOrderMapper.java` (mới)
- `server/src/main/java/vn/unipass/mapper/FareMapper.java` (mới)
- `server/src/main/java/vn/unipass/service/impl/WalletServiceImpl.java`
- `server/src/main/java/vn/unipass/service/impl/FareMediumServiceImpl.java`
- `server/src/main/java/vn/unipass/service/impl/PassengerFareMediumServiceImpl.java`
- `server/src/main/java/vn/unipass/service/impl/TicketOrderServiceImpl.java`
- `server/src/main/java/vn/unipass/service/impl/FareServiceImpl.java`

Test (bước 4, mới):
- `server/src/test/java/vn/unipass/mapper/WalletMapperTest.java`
- `server/src/test/java/vn/unipass/mapper/FareMediumMapperTest.java`
- `server/src/test/java/vn/unipass/mapper/TicketOrderMapperTest.java`
- `server/src/test/java/vn/unipass/mapper/FareMapperTest.java`

Rule/skill (bắt buộc MapStruct):
- `.claude/rules/unipass-backend.md`, `.claude/rules/unipass-spring-boot.md`
- `.claude/skills/unipass-backend/SKILL.md`, `unipass-implement/SKILL.md`, `unipass-plan/SKILL.md`, `unipass-review/SKILL.md`, `unipass-review/references/checklist.md`, `unipass-spring-boot/SKILL.md`
- `.cursor/rules/unipass-backend.mdc`, `.cursor/rules/unipass-spring-boot.mdc`
- `.cursor/skills/unipass-backend/SKILL.md`, `unipass-implement/SKILL.md`, `unipass-plan/SKILL.md`, `unipass-review/SKILL.md`, `unipass-review/references/checklist.md`, `unipass-spring-boot/SKILL.md`
- `CLAUDE.md`, `AGENTS.md`

Nhật ký task (toàn bộ thư mục):
- `.vibe/UNI-62/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task này), `.cursor/agent-gate.json` (file trạng thái, không commit).

## Commit message đề xuất

```
UNI-62: bắt buộc dùng MapStruct mapper cho mọi chuyển đổi entity sang DTO trong backend
```

## Chạy và deploy

Không có migration, không bảng mới, không thư viện mới (MapStruct 1.5.5.Final đã có trong `pom.xml`), không endpoint mới, không đổi biến môi trường. Chạy lại bình thường:

```
scripts/unipass.sh test
scripts/unipass.sh docs
```

Không cần bước deploy riêng ngoài build lại backend như thường lệ.

## Biến môi trường

Không có biến môi trường mới hoặc thay đổi.

## Thay đổi thiết kế cần báo team

Không có. Task không đổi, không xóa, không đổi tên và không di chuyển bảng hay cột nào — chỉ đổi cách tầng service chuyển entity sang DTO (qua mapper thay cho viết tay). Không có bảng nào bị ảnh hưởng, không cần cập nhật `docs/database/`.
