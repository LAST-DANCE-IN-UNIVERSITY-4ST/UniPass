# Review: UNI-62 — Bắt buộc dùng MapStruct trong mọi task code backend

Đã đọc: `.vibe/UNI-62/SPECS.md` (APPROVED, Q1-Q5 đã trả lời), `PLAN.md` (M1-M4, S1-S5, R1-R8), `TEST.md` (T1-T11, U1-U8, cả bộ 436/436), `SESSION.md` (lifecycle + ghi chú T9). Không có trang `docs/overview/` cho task này (`PLAN.md` §6: "Không áp dụng", task đổi quy tắc/ánh xạ, không đổi hành vi nghiệp vụ). Mã đã đọc: bốn mapper (`WalletMapper`, `FareMediumMapper`, `TicketOrderMapper`, `FareMapper`), năm service đã sửa (`WalletServiceImpl`, `FareMediumServiceImpl`, `PassengerFareMediumServiceImpl`, `TicketOrderServiceImpl`, `FareServiceImpl`), bốn test mapper mới, và các file quy tắc/skill mà `PLAN.md` R1-R8 nêu (bản `.claude` và `.cursor`, cả hai khớp nhau qua `diff`).

## Kết luận

`KHỚP SPEC`

## Câu hỏi cho người

Không có. Task không đổi công thức, số tiền, quyền hay trạng thái nghiệp vụ — chỉ đổi cách ánh xạ entity sang DTO (xác nhận bằng việc đọc toàn bộ năm service: logic giữ nguyên, chỉ thay lệnh gọi). Năm câu hỏi CRITICAL của spec (Q1-Q5) đã có Answer từ bước 1, không có nhánh mới, không có xung đột nguồn, không có biên thời gian/đồng thời mới sinh ra bởi việc đổi ánh xạ.

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất |
|---|---|---|---|---|---|---|
| — | — | Không có mục CRITICAL nào còn mở | — | — | — | — |

## Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | `.vibe/UNI-62/TEST.md:17` (dòng T9) | SPECS.md §1.8, Q2 | Lệnh `grep -rn 'private .* toResponse\|toOrderResponse\|toTicketResponse' server/src/main/java/vn/unipass/service` khớp cả lời gọi `ticketOrderMapper.toOrderResponse(...)` / `ticketOrderMapper.toTicketResponse(...)` (`TicketOrderServiceImpl.java:207,283,285`), không chỉ hàm viết tay. Tôi tự kiểm lại bằng cách đọc trực tiếp cả năm file service (`WalletServiceImpl.java`, `FareMediumServiceImpl.java`, `PassengerFareMediumServiceImpl.java`, `TicketOrderServiceImpl.java`, `FareServiceImpl.java`): không còn hàm `private ... toResponse`/`toOrderResponse`/`toTicketResponse` viết tay nào, chỉ còn các lệnh gọi mapper trùng tên. Đây là lệnh test không chọn lọc được, không phải lỗi mã — đã được ghi nhận đúng ở `SESSION.md:31` và `TEST.md:17`, không có hàm viết tay nào bị bỏ lọt | Tài liệu: sửa lệnh T9 ở `TEST.md` thành dạng loại trừ lời gọi mapper, ví dụ `grep -rn 'private .* toResponse\|private .* toOrderResponse\|private .* toTicketResponse'` (chỉ khớp khai báo hàm, không khớp lời gọi), để lệnh grep tự kết luận đúng ở các task sau mà không cần ghi chú tay trong `SESSION.md` |

Không có Blocker, không có Major.

Xác nhận qua mã (không chỉ qua lệnh grep của `TEST.md`):

- Cả năm service (`WalletServiceImpl.java:28,52,75,124`; `FareMediumServiceImpl.java:26,52,103,122`; `PassengerFareMediumServiceImpl.java:21,44,57,68,79,89`; `TicketOrderServiceImpl.java:49,93,207,282-285`; `FareServiceImpl.java:21,39,104,126`) chỉ còn chuyển entity sang DTO qua mapper đã tiêm; không còn `toResponse`, `toOrderResponse`, `toTicketResponse` viết tay, và `PaymentResponse.builder()` ở `payOrder` đã bị thay bằng `ticketOrderMapper.toPaymentResponse(payment)`.
- `grep -rn 'Response.builder()' server/src/main/java/vn/unipass/service` (tôi chạy lại độc lập) chỉ còn đúng bốn chỗ: `QrCodeResponse` (`FareMediumServiceImpl.java:156`), `PayTicketOrderResponse` (`TicketOrderServiceImpl.java:282`, ghép ba DTO đã được mapper ánh xạ sẵn — không chép trường entity), `LoginResponse` hai chỗ (`AuthServiceImpl.java:453,469`) — đúng như Q5 đã loại trừ, khớp `TEST.md:16` (T8).
- `FareMediumMapper.java:4` import đúng `vn.unipass.dto.response.wallet.FareMediumResponse` (gói đã sửa); `grep -rn 'dto.response.fare.FareMediumResponse\|dto\.response\.fare\b'` không còn chỗ nào trỏ sai gói, và không có bản sao thứ hai của `FareMediumResponse` (chỉ một file ở `dto/response/wallet/FareMediumResponse.java`) — không còn dư của lỗi import đã sửa.
- `TicketOrderMapper.java:35,44,54,65-68`: `@Context Map<Integer, String> codes` được truyền xuống `toLineResponse` và `toTicketResponse` đúng cơ chế MapStruct (context tự truyền cho các lời gọi lồng nhau cùng kiểu); phương thức `@Named("productCodeOf")` chỉ làm `codes.get(ticketProductId)` — một lần đọc map service đã truyền vào, không gọi repository, không có nhánh nghiệp vụ. Khớp quy tắc "mapper không chứa logic và không gọi repository" (`SPECS.md:13`, `.claude/rules/unipass-spring-boot.md` bảng layer dòng `mapper`).
- `FareMapper.java:14-33`: `transportMode` và `onDate` lấy từ tham số, không từ `rule`, đúng quyết định BRT tính như BUS (`PLAN.md:19`); `fareVnd` và `formulaDescription` chỉ được chép (`@Mapping(..., source = "fareVnd")` / `source = "formulaDescription"`), không có phép tính nào trong mapper — khớp Q5 ("mapper không tính tiền").
- Tám test mapper (`WalletMapperTest` 2, `FareMediumMapperTest` 1, `TicketOrderMapperTest` 3, `FareMapperTest` 2) dùng oracle là giá trị đầu vào, không tính lại; không `Thread.sleep`, không Spring context, không `if`/loop/try trong thân test — khớp `unipass-unit-test`.
- Quy tắc/skill (R1-R8): `.claude/skills/{unipass-plan,unipass-implement,unipass-review}/SKILL.md` và `references/checklist.md` nêu đúng bảng "Mapper", cấm viết tay, mức Major, và liệt kê ngoại lệ Q1; `diff` giữa `.claude/skills` và `.cursor/skills` cho bốn skill (`unipass-review`, `unipass-plan`, `unipass-implement`, `unipass-backend`, `unipass-spring-boot`) không có khác biệt; `CLAUDE.md:73` và `AGENTS.md:374` đã thêm dòng MapStruct bắt buộc ở đúng hàng `server/**`/"Backend convention".

## Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| D1 | `TEST.md` T9 vẫn dùng một lệnh grep không phân biệt được lời gọi mapper và hàm viết tay (xem F1) | `SPECS.md` không yêu cầu lệnh grep phải loại trừ lời gọi, chỉ yêu cầu "không còn hàm viết tay" | Sửa lệnh T9 thành `grep -rn 'private .* toResponse\|private .* toOrderResponse\|private .* toTicketResponse'` ở task kế tiếp chạm vào các file này, để không phải ghi chú tay trong `SESSION.md` mỗi lần | S | Có |
| D2 | Ngoài bốn chỗ `Response.builder()` còn lại (`QrCodeResponse`, `PayTicketOrderResponse`, `LoginResponse` × 2) đã được Q5 xác nhận loại trừ, chưa có lệnh kiểm tự động (ArchUnit hay tương đương) để giữ quy tắc này lâu dài; hiện chỉ dựa vào `unipass-review` đọc tay mỗi task | `SPECS.md` Q4 đã từ chối thêm công cụ vì chưa duyệt thư viện | Nếu sau này duyệt ArchUnit hoặc checkstyle, thêm một rule "không có `private .* toXxxResponse` hay `.builder()` chép entity trong `service.impl`" để bắt sớm hơn `unipass-review` | M | Có, nhưng cần duyệt thư viện trước (ngoài phạm vi task này) |

## Bảng tổng hợp

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Đạt | Năm service dùng mapper đã tiêm, không còn `toResponse`/`.builder()` chép entity ngoài bốn chỗ được Q5 loại trừ |
| Logic khớp spec | Đạt | Không đổi công thức, không đổi JSON shape; mapper chỉ chép giá trị service tính/tra sẵn (Q5) |
| Ca trong TEST.md | Đạt hết | T1-T11 đều "Đạt", T9 có ghi chú lệch nhưng đã xác nhận không phải lỗi mã (F1) |
| Unit test | Đạt | U1-U8 đạt 8/8; cả bộ 436/436, 0 lỗi, 0 thất bại (`TEST.md:18,38`) |

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| §1.1-§1.3, §1.8, §1.9, Q2, Q5 | `mapper/{WalletMapper,FareMediumMapper,TicketOrderMapper,FareMapper}.java`, năm `service/impl` đã sửa | T8, T10, T11, U1-U8 | Khớp |
| §1.4-§1.7, Q3, Q4 | `unipass-plan`, `unipass-implement`, `unipass-review` (+checklist), `unipass-spring-boot`, `unipass-backend` (hai thư mục), `.cursor/rules/*.mdc`, `CLAUDE.md`, `AGENTS.md` | T1-T7 | Khớp |

Mã khớp toàn bộ các câu spec đã trace; không có câu lệch. Test đã chạy đủ (cả bộ và unit test mapper), kết quả đạt 100%. Một phát hiện Minor duy nhất (F1) là lệch ở lệnh kiểm `TEST.md`, không phải lệch ở mã sản xuất, đã được tự xác nhận lại bằng cách đọc trực tiếp mã.

## Cập nhật docs

| # | Finding / nguồn | File đã sửa | Ghi chú |
|---|---|---|---|
| D-1 | §6 `SPECS.md` (bắt buộc điền sau review) | `.vibe/UNI-62/SPECS.md` §6, §6.1, §6.2, §6.3 | Điền bảng Trace (spec → mã → test), bảng Hạng mục, và chép lại 6.1/6.2/6.3 từ `REVIEW.md` (không có CRITICAL mở, F1, D1, D2); kết luận `KHỚP SPEC` |
| D-2 | F1 (Minor, lệnh grep T9 không chọn lọc) | Không sửa file nào | Đây là lệch ở lệnh kiểm `TEST.md`, không phải hành vi mã; `TEST.md:17` và `SESSION.md` đã ghi chú đúng ở bước 4. Sửa lệnh T9 là việc của task kế tiếp có chạm các service này (xem D1 ở `SPECS.md` §6.3), không sửa ở bước tài liệu này để tránh đổi `TEST.md` ngoài phạm vi review |
| D-3 | `docs/overview/` cho ba đường dẫn | Không sửa file nào | `PLAN.md` §6: "Không áp dụng" — task đổi quy tắc/cách ánh xạ, không đổi hành vi nghiệp vụ, không có trang chức năng mới và không đổi hành vi của UNI-24 đến UNI-30 (năm service đã đọc lại trong review: logic giữ nguyên, chỉ thay lệnh gọi). Không có trang `docs/overview/` nào cần cập nhật và không có trace table chương 3 nào để chép sang |
| D-4 | `docs/api/` | Không sửa file nào | Không endpoint, không request/response shape nào đổi (Q của `PLAN.md` §5, xác nhận lại ở T11: `export=ok`, `check=ok`, không có diff ở bước 4); `git status --porcelain docs/api` rỗng ở bước này, không cần chạy lại `scripts/unipass.sh docs` |
