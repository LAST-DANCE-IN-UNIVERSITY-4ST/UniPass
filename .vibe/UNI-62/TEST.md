# Test: UNI-62

Không có số tiền mới. Mọi giá trị mong đợi lấy từ SPECS hoặc từ chính giá trị đầu vào của ca (mapper chỉ chép).

## Generated cases

| id | Spec | Kind | Input (lệnh hoặc việc) | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.4 | function | `grep -n -i 'mapper' .cursor/skills/unipass-plan/SKILL.md` | Mục 3 và mục 6 nêu bảng "Mapper" trong `PLAN.md` và hàng Unit behaviors cho mỗi mapper | Đạt |
| T2 | §1.5 | function | `grep -n -i 'mapstruct\|mapper' .cursor/skills/unipass-implement/SKILL.md` | Nêu bắt buộc dùng mapper theo bảng "Mapper", cấm `toResponse` hay `builder()` chép trường trong service | Đạt |
| T3 | §1.6, Q3 | function | `grep -n -i 'mapstruct\|mapper' .cursor/skills/unipass-review/SKILL.md .cursor/skills/unipass-review/references/checklist.md` | Có mục kiểm "dùng MapStruct"; viết tay entity sang DTO là Major; liệt kê các trường hợp không tính (Q1) | Đạt |
| T4 | §1.1, §1.2, §1.3, §1.7 | function | `grep -n -i 'mandatory\|bắt buộc' .cursor/skills/unipass-spring-boot/SKILL.md .cursor/rules/unipass-spring-boot.mdc .cursor/skills/unipass-backend/SKILL.md .cursor/rules/unipass-backend.mdc` | Cả bốn file nêu MapStruct bắt buộc, cách xử lý nhiều nguồn, và mapper không chứa logic | Đạt |
| T5 | §1.7, Q4 | function | `grep -n -i 'mapstruct' CLAUDE.md AGENTS.md` | Hàng `server/**` của `CLAUDE.md` và hàng Backend convention của `AGENTS.md` nêu MapStruct bắt buộc | Đạt |
| T6 | §1.7 | function | `node scripts/sync-claude-rules.mjs --check` | Sạch | Đạt |
| T7 | §1.7 | function | `diff -r .claude/skills .cursor/skills` | Không có khác biệt | Đạt |
| T8 | §1.1, §1.8, Q5 | function | `grep -rn 'Response.builder()' server/src/main/java/vn/unipass/service` | Chỉ còn `QrCodeResponse`, `PayTicketOrderResponse`, `LoginResponse` (hai chỗ), không còn `WalletBalanceResponse`, `FareMediumResponse`, `TicketOrderResponse`, `TicketOrderLineResponse`, `PassengerTicketResponse`, `PaymentResponse`, `FareWeightRateResponse`, `FareQuoteResponse` | Đạt — đúng bốn chỗ: `QrCodeResponse` (FareMediumServiceImpl:156), `PayTicketOrderResponse` (TicketOrderServiceImpl:282), `LoginResponse` hai chỗ (AuthServiceImpl:453, 469) |
| T9 | §1.8 | function | `grep -rn 'private .* toResponse\|toOrderResponse\|toTicketResponse' server/src/main/java/vn/unipass/service` | Không còn kết quả | Lệch — lệnh grep vẫn khớp vì nó khớp bất kỳ chuỗi `toOrderResponse`/`toTicketResponse`, kể cả lời gọi `ticketOrderMapper.toOrderResponse(...)` và `ticketOrderMapper.toTicketResponse(...)` (TicketOrderServiceImpl:207, 283, 285). Không còn hàm `private ... toResponse` nào trong `service`/`service.impl` (đã xóa ở `WalletServiceImpl`, `FareMediumServiceImpl`, `PassengerFareMediumServiceImpl`, `TicketOrderServiceImpl`). `PLAN.md` M3 đặt tên phương thức mapper giống tên hàm cũ bị thay, nên lệnh grep T9 không phân biệt được. Không phải Blocker; xem SESSION.md và REVIEW.md |
| T10 | §1.8, §1.9 | function | `scripts/unipass.sh test` (cả bộ, kể cả bốn lớp test mapper mới) | 0 lỗi, 0 thất bại; các test của UNI-24 đến UNI-30 đạt như trước (UNI-30 ghi 417/417 trước khi đổi); giá trị Expected không đổi | Đạt — 436/436, 0 lỗi, 0 thất bại (8 ca mới của bốn lớp test mapper cộng các ca đã có từ UNI-24 đến UNI-30 và các task khác) |
| T11 | §1.8, Q5 | function | `scripts/unipass.sh docs` | `check=ok` và `git status` không thêm thay đổi ở `docs/api/` | Đạt — `export=ok`, `check=ok`, `docs/api` đã cập nhật (không có diff) |

## Unit behaviors

Mỗi hàng là một test trong `server/src/test/java/vn/unipass/mapper/`. Oracle là giá trị đầu vào được chép đúng; không dùng kết quả của chính mapper làm oracle.

| id | Hành vi | Oracle (từ spec) | Lỗi nó bắt | Result |
|---|---|---|---|---|
| U1 | `WalletMapper` chép số dư, hạn mức thấu chi, thời điểm cập nhật và `ledgerEntryId` | Các trường bằng giá trị trên `AccountBalance` và tham số truyền vào (`WalletBalanceResponse`) | Trường bị bỏ sót hoặc `ledgerEntryId` mất khi truyền `null` | Đạt |
| U2 | `WalletMapper` với `ledgerEntryId = null` | Trường `ledgerEntryId` là `null` | Gán nhầm từ trường khác | Đạt |
| U3 | `FareMediumMapper` chép bảy trường của thẻ, kể cả `tokenLast4` và `blockedAt` rỗng | Bằng giá trị trên `FareMedium`; `blockedAt` rỗng thì rỗng | Mất trường hay lộ trường không có trong response | Đạt |
| U4 | `TicketOrderMapper.toOrderResponse` giữ thứ tự dòng, đổi `lineNo` và `quantity` sang số nguyên, và lấy `productCode` từ bảng mã | Dòng 1 và 2 giữ thứ tự đầu vào; `productCode` bằng giá trị trong bảng mã theo `ticketProductId` | Đảo thứ tự dòng; `productCode` sai sản phẩm | Đạt |
| U5 | `TicketOrderMapper.toTicketResponse` chép vé và `productCode` | Bằng giá trị trên `PassengerTicket` và bảng mã | Mất `pricePaidVnd` hay mã vé | Đạt |
| U6 | `TicketOrderMapper.toPaymentResponse` chép năm trường của `Payment` | Bằng giá trị trên `Payment` | Mất `paidAt` hay `amountVnd` | Đạt |
| U7 | `FareMapper.toWeightRateResponse` lấy `transportMode` và `onDate` từ tham số, giá cơ bản và giá mỗi km từ quy tắc | `transportMode` của tham số (BRT) khác của quy tắc (BUS); giá từ quy tắc | Lấy `transportMode` của quy tắc thay cho yêu cầu (BRT tính như BUS) | Đạt |
| U8 | `FareMapper.toQuoteResponse` chép `fareVnd` và `formulaDescription` đúng như truyền vào, không tự tính | `fareVnd` và `formulaDescription` bằng giá trị truyền vào; `fareRuleCode`, `fareRuleId`, giá cơ bản, giá mỗi km từ quy tắc | Mapper tự tính tiền hay làm tròn | Đạt |

## Unit-test run

`scripts/unipass.sh test WalletMapperTest,FareMediumMapperTest,TicketOrderMapperTest,FareMapperTest` → 8/8, 0 lỗi, 0 thất bại (WalletMapperTest 2, FareMediumMapperTest 1, TicketOrderMapperTest 3, FareMapperTest 2). Cả bộ `scripts/unipass.sh test` → 436/436, 0 lỗi, 0 thất bại.
