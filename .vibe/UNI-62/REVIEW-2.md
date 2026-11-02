# Review round 2: UNI-62 — Bắt buộc dùng MapStruct trong mọi task code backend

Đã đọc lại từ đầu, không dựa vào kết luận của `REVIEW.md`: `SPECS.md` (Q1-Q5 có Answer, §6/6.1/6.2/6.3), `PLAN.md` (M1-M4, S1-S5, R1-R8), `TEST.md` (T1-T11, U1-U8), `REVIEW.md` (round 1, kết luận `KHỚP SPEC`, F1 Minor, D1/D2 hoãn), `SESSION.md`. Không có trang `docs/overview/` cho task này (task đổi quy tắc, không đổi hành vi nghiệp vụ — xác nhận lại ở dưới). Mã đã đọc trực tiếp: bốn mapper (`mapper/WalletMapper.java`, `mapper/FareMediumMapper.java`, `mapper/TicketOrderMapper.java`, `mapper/FareMapper.java`), năm service đã sửa (`service/impl/WalletServiceImpl.java`, `FareMediumServiceImpl.java`, `PassengerFareMediumServiceImpl.java`, `TicketOrderServiceImpl.java`, `FareServiceImpl.java`), và các file skill/rule `unipass-plan`, `unipass-implement`, `unipass-review` (+`checklist.md`), `unipass-spring-boot`, `unipass-backend` (cả `.claude/` và `.cursor/`), `CLAUDE.md`, `AGENTS.md`.

## Tổng điểm: 3/3

| # | Tiêu chí | Kết quả | Căn cứ |
|---|---|---|---|
| 1 | Mọi Blocker/Major của `REVIEW.md` đã sửa trong mã hoặc docs, hoặc có câu trả lời người ghi lại | Đạt | `.vibe/UNI-62/REVIEW.md:23` ghi "Không có Blocker, không có Major" — chỉ một Minor (F1) không bắt buộc sửa ngay. Tiêu chí 1 không có mục nào cần sửa |
| 2 | Mọi câu hành vi của `SPECS.md` trace được tới mã và tới một dòng `TEST.md` đã Đạt | Đạt | Đối chiếu từng câu §1.1-§1.9 với mã và `TEST.md` dưới đây; tất cả khớp, không có câu lệch |
| 3 | `docs/overview/`, §6 `SPECS.md` và `docs/api/` khớp mã hiện tại | Đạt | `git status --porcelain docs/api docs/overview` trống (chạy lại độc lập, không qua kết luận T11 của `TEST.md`); §6 `SPECS.md` đã điền và khớp mã đọc trực tiếp (xem chi tiết dưới) |

### Chi tiết tiêu chí 2 (trace từng câu spec)

- §1.1 "mọi chuyển đổi entity sang DTO response đi qua một `XxxMapper`...": khớp bốn mapper (`mapper/WalletMapper.java:8-17`, `FareMediumMapper.java:7-11`, `TicketOrderMapper.java:18-68`, `FareMapper.java:11-34`), tất cả `@Mapper(componentModel = "spring")`. Test: T8 (`Response.builder()` chỉ còn 4 chỗ loại trừ) — Đạt.
- §1.2 "Không có ngoại lệ viết tay cho response ghép nhiều nguồn": `TicketOrderMapper.toOrderResponse` nhận `TicketOrder`, `List<TicketOrderLine>`, `@Context Map<Integer,String>` (`TicketOrderMapper.java:35`) — nhiều nguồn vẫn qua mapper, không viết tay. Test: T9 (có ghi chú lệnh grep, không phải lỗi mã) — Đạt.
- §1.3 "Mapper không chứa logic và không gọi repository": đọc `TicketOrderMapper.java:65-68`, hàm `@Named("productCodeOf")` chỉ `codes.get(ticketProductId)`, không có repository hay nhánh nghiệp vụ. `FareMapper.java` không có phép tính, chỉ `@Mapping(source = ...)`. Test: không có dòng T riêng, nhưng U1-U8 xác nhận gián tiếp qua hành vi chép đúng — Đạt.
- §1.4-§1.7 (sửa `unipass-plan`, `unipass-implement`, `unipass-review`, `unipass-spring-boot`, `unipass-backend`, nêu "bắt buộc"): grep độc lập xác nhận cả bốn file nêu "mandatory" (`.cursor/rules/unipass-backend.mdc:13`, `unipass-spring-boot.mdc:37,91`, `unipass-skills` tương ứng); `unipass-plan/SKILL.md:12,15` có bảng "Mapper" và dòng Unit behaviors; `unipass-implement/SKILL.md:15` cấm viết tay; `unipass-review/SKILL.md:54` đặt mức Major. Test: T1-T5 — Đạt.
- §1.8 "Chuyển cả 5 hàm viết tay... kết quả test giữ nguyên": `grep -rn 'private .* toResponse\|private .* toOrderResponse\|private .* toTicketResponse' server/src/main/java/vn/unipass/service` chạy độc lập trả về rỗng (rc=1, không khớp) — xác nhận không còn hàm viết tay nào, khớp đúng với ghi chú F1/T9. Test: T10 (436/436) — Đạt.
- §1.9 "Chuyển thêm ba chỗ ở Q5... mapper không tính tiền": đọc `FareServiceImpl.java:122-127`, `fareVnd` và `formulaDescription` vẫn tính trong service (`FareCalculator.fareVnd`, `String.format`) rồi truyền vào `fareMapper.toQuoteResponse(...)`; `FareMapper.java:25,31` chỉ `@Mapping(target = "fareVnd", source = "fareVnd")` — không tính lại. Test: U8 — Đạt.

### Chi tiết tiêu chí 3

- `docs/overview/`: `PLAN.md` §6 nói "Không áp dụng" vì task không đổi hành vi nghiệp vụ của UNI-24 đến UNI-30. Đọc lại năm service đã sửa: logic, nhánh, exception, log đều giữ nguyên — chỉ thay `xxx.toResponse(...)` viết tay bằng `xxxMapper.toResponse(...)`/`toBalanceResponse(...)`/`toOrderResponse(...)` v.v. Không có hành vi mới cần trang overview mới.
- §6 `SPECS.md`: bảng Trace (dòng 56-59), bảng Hạng mục (61-66), 6.1/6.2/6.3 đã điền đầy đủ, khớp nội dung `REVIEW.md`.
- `docs/api/`: không endpoint, không shape DTO nào đổi (chỉ đổi cách ánh xạ nội bộ); `git status --porcelain docs/api` trống khi tôi chạy lại.

## Phát hiện mới (round 2) — mục 6.2 kiểu `unipass-review`

| # | Mức | Mã/Tài liệu | Vị trí | Tình huống | Cách sửa |
|---|---|---|---|---|---|
| — | — | — | — | Không tìm thêm phát hiện mới ngoài F1 (Minor) đã có ở round 1. Đã tự kiểm lại bằng lệnh grep độc lập (không dựa vào kết luận T9/T10/T11 đã ghi sẵn) và đọc trực tiếp cả năm service, bốn mapper — không có hàm viết tay bị bỏ lọt, không có `docs/api`/`docs/overview` lệch, không có file skill nào thiếu cập nhật ở cặp `.claude`/`.cursor`. | — |

## Câu hỏi cho người

Không có mục CRITICAL nào còn mở. Năm câu hỏi của `SPECS.md` (Q1-Q5) đều đã có Answer từ bước 1-2; `REVIEW.md` không có Blocker/Major; F1 (Minor) và D1/D2 (đề xuất, hoãn) không chặn `approve 4` theo quy tắc hiện hành.
