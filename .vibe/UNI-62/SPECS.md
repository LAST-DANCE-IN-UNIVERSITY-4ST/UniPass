# Spec: UNI-62 — Bắt buộc dùng MapStruct trong mọi task code backend

Status: `APPROVED`
Database: không đụng
P0: không áp dụng

## 1. Behavior

Căn cứ lời giao việc ngày 30/10/2026 (`SESSION.md`, mục Task) và các quy tắc hiện có ở `SESSION.md`, mục Source search.

1. Trong mã `server/**` Java, mọi chuyển đổi entity (hoặc kết quả truy vấn) sang DTO response đi qua một `XxxMapper` MapStruct (`@Mapper(componentModel = "spring")`, trong package `mapper`, tên `XxxMapper`). Nguồn: lời giao việc; `.cursor/rules/unipass-spring-boot.mdc:25, 37, 52, 90`.
2. Không có ngoại lệ viết tay cho response ghép nhiều nguồn. Nguồn: lời giao việc ("bắt buộc phải map struct", loại hướng B). Tiền lệ: `UserMapper` nhận năm tham số nguồn (`mapper/UserMapper.java:19-24`). Ranh giới của "chuyển đổi entity sang DTO": Q1.
3. Mapper không chứa logic và không gọi repository. Dữ liệu tra cứu thêm (ví dụ bảng mã sản phẩm) do service lấy rồi truyền vào làm tham số. Nguồn: `.cursor/rules/unipass-spring-boot.mdc:41`.
4. `unipass-plan` yêu cầu `PLAN.md` có bảng file mapper cho mỗi task có DTO response mới hoặc sửa (tên mapper, phương thức, nguồn, đích).
5. `unipass-implement` yêu cầu tạo mapper theo bảng đó và cấm viết `toResponse` tay trong service.
6. `unipass-review` có mục kiểm "dùng MapStruct", kèm mức độ khi vi phạm (Q3).
7. Rule và skill nêu rõ "bắt buộc". Những nơi sửa: Q4. `.claude/skills` và `.cursor/skills` giữ giống nhau, `.claude/rules` sinh bằng `node scripts/sync-claude-rules.mjs`.
8. Chuyển cả 5 hàm viết tay hiện có sang mapper trong task này, kết quả test giữ nguyên (Q2 b).
9. Chuyển thêm ba chỗ ở Q5: `PaymentResponse` trong `payOrder`, `FareServiceImpl.getFareWeightRate` và `quote`. Với `quote`, `fareVnd` và `formulaDescription` do service tính rồi truyền vào mapper; mapper không tính tiền (Q5).
10. Viết tay chuyển entity sang DTO trong service là Major trong `unipass-review` (Q3).

## 2. Questions

| # | Câu hỏi | Căn cứ | Lựa chọn / đề xuất | Answer |
|---|---|---|---|---|
| Q1 | **Ranh giới "bắt buộc".** Bắt buộc áp dụng cho chuyển entity sang DTO. Các hàm khác trong service như `toJson` (`IdempotencyServiceImpl.java:99`), `toState`, `toInstant`, `toOffset` (`OtpServiceImpl.java:93, 114, 118`, `CurrentUserServiceImpl.java:101`) là đổi kiểu hoặc tuần tự hóa, không phải entity sang DTO. Có thuộc phạm vi bắt buộc không? | `grep` trong Source search | **Đề xuất**: không. Bắt buộc chỉ cho entity (hoặc kết quả truy vấn) sang `dto.response`. Hàm đổi kiểu thuần (thời gian, JSON) được giữ ở nơi dùng | theo đề xuất |
| Q2 | **Chuyển mã cũ.** Có đổi 5 hàm viết tay hiện có sang MapStruct trong task này không? Đó là `WalletServiceImpl.toResponse` (142), `FareMediumServiceImpl.toResponse` (250), `PassengerFareMediumServiceImpl.toResponse` (115), `TicketOrderServiceImpl.toOrderResponse` (330) và `toTicketResponse` (356). Chúng thuộc mã của UNI-26 đến UNI-30, trong đó ví và đơn vé đụng tiền (không đổi logic, chỉ chuyển cách ánh xạ) | `Source search`, mục "Mã hiện có" | (a) Chỉ sửa quy tắc, chuyển mã cũ ở task riêng. (b) Sửa quy tắc và chuyển cả 5 hàm trong task này: tạo `WalletMapper`, `FareMediumMapper`, `TicketOrderMapper`, chạy lại 417 test, kết quả phải giữ nguyên. (c) Chuyển một phần, bạn chọn hàm nào. Không tự chọn: bạn quyết | b |
| Q3 | **Mức độ khi vi phạm** trong `unipass-review`: viết tay `toResponse` trong service là Blocker, Major hay Minor? | `.cursor/skills/unipass-review/SKILL.md` mục 5 (Blocker: sai tiền, sai duyệt, mất dữ liệu, lỗ hổng, đổi số khóa; Major: sai hành vi hoặc thiếu nhánh spec yêu cầu; Minor: đúng nhưng mong manh hoặc trái quy ước) | **Đề xuất Major**, vì "trái quy ước" theo bảng hiện tại chỉ là Minor nhưng bạn nói "bắt buộc"; Major khiến `KHỚP SPEC` bị chặn (`unipass-review` mục 6). Nếu chọn Minor thì không chặn | Major |
| Q4 | **File cần sửa.** Đề xuất: `unipass-plan`, `unipass-implement`, `unipass-review` (SKILL.md và `references/checklist.md` dòng 45 đến 48), `unipass-spring-boot` và `unipass-backend` (skill, hai thư mục), `.cursor/rules/unipass-spring-boot.mdc` và `unipass-backend.mdc` (rồi sinh `.claude/rules`), `CLAUDE.md` bảng "Rules for the stack" hàng `server/**`, `AGENTS.md` cùng chỗ. Có thêm hoặc bớt file nào? Có tạo bảng mapper trong template `PLAN.md` của `unipass-plan` không? | `Source search` | Đề xuất danh sách trên. Không thêm công cụ kiểm tự động (ArchUnit hay checkstyle cần duyệt thư viện, chưa nằm trong danh sách đã duyệt của `docs/agent/orchestrator.md`); kiểm bằng `unipass-review` và `grep` | theo đề xuất |
| Q5 | **Còn ba chỗ nữa chuyển entity sang DTO viết tay, ngoài 5 hàm ở Q2.** Tôi tìm thêm khi lập kế hoạch: (1) `PaymentResponse.builder()` ngay trong `TicketOrderServiceImpl.payOrder` (dòng 285, từ `Payment`); (2) `FareServiceImpl.getFareWeightRate` (dòng 102, từ `FareRule`); (3) `FareServiceImpl.quote` (dòng 128, từ `FareRule`, kèm `fareVnd` do `FareCalculator` tính và `formulaDescription` do `String.format` dựng). Không tính: `QrCodeResponse` (dữ liệu tính, không từ entity), `PayTicketOrderResponse` (ghép các DTO đã ánh xạ), `LoginResponse`, `CsrfTokenResponse`. Có chuyển ba chỗ này trong task này không? | `grep "Response.builder()"` trong `service/impl`; Q1 (bắt buộc cho entity sang `dto.response`); Q2 b | **Đề xuất: chuyển cả ba.** Đúng Q1 ("bắt buộc") và tránh để lại ngoại lệ. Với (3), `fareVnd` và `formulaDescription` vẫn do service tính rồi truyền vào mapper như tham số, mapper chỉ chép, không tính tiền. Đụng module fare (tiền) nhưng chỉ đổi cách ánh xạ, test hiện có (`FareQuoteScenarioTest`) giữ nguyên. Hoặc chỉ (1) và (2), để (3) lại vì có phần tính | theo đề xuất (chuyển cả ba) |

## 3. Out of scope

- Frontend và FastAPI (chỉ backend Java `server/**`).
- Thêm thư viện hoặc công cụ kiểm tự động.
- Đổi logic nghiệp vụ, số tiền, công thức, giá trị Expected.
- Bảng, migration, endpoint mới.
- Commit, push (người vận hành làm).

## 4. Rủi ro đã thấy

- Q2 (b) đụng mã tiền của ví và đơn vé: mapper phải cho ra đúng từng trường như hàm tay hiện tại; kiểm bằng bộ test đã có, không sửa giá trị Expected.
- `TicketOrderServiceImpl.toOrderResponse` nhận thêm `Map<Integer, String>` (mã sản phẩm) và danh sách dòng; MapStruct làm được bằng tham số nguồn và `@Mapping`, nhưng cần kiểm khi viết.
- Hook cổng chặn lệnh Bash có chữ commit hoặc push, `git add` trước approve 4 (kể cả trong heredoc hay chuỗi): ghi tài liệu bằng công cụ Write.

## 5. Test

Nếu Q2 là (a): kiểm bằng lệnh (`grep` mục kiểm có trong các skill, `diff -r .claude/skills .cursor/skills`, `node scripts/sync-claude-rules.mjs --check`). Nếu Q2 là (b) hoặc (c): thêm bộ test hiện có chạy lại (`scripts/unipass.sh test`) với kết quả không đổi so với trước khi chuyển.

## 6. Trace (spec → mã → test)

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| §1.1-§1.3, §1.8, §1.9, Q2, Q5 | `mapper/{WalletMapper,FareMediumMapper,TicketOrderMapper,FareMapper}.java`, năm `service/impl` đã sửa (`WalletServiceImpl`, `FareMediumServiceImpl`, `PassengerFareMediumServiceImpl`, `TicketOrderServiceImpl`, `FareServiceImpl`) | T8, T9, T10, T11, U1-U8 | Đạt |
| §1.4-§1.7, Q3, Q4 | `unipass-plan`, `unipass-implement`, `unipass-review` (SKILL.md + `references/checklist.md`), `unipass-spring-boot`, `unipass-backend` (`.claude` và `.cursor`), `.cursor/rules/*.mdc`, `CLAUDE.md`, `AGENTS.md` | T1-T7 | Đạt |

| Hạng mục | Bước 4 |
|---|---|
| Quy ước | Đạt — năm service dùng mapper đã tiêm, không còn `toResponse`/`.builder()` chép entity ngoài bốn chỗ được Q5 loại trừ (`QrCodeResponse`, `PayTicketOrderResponse`, `LoginResponse` × 2) |
| Logic | Đạt — không đổi công thức, không đổi hình dạng JSON; mapper chỉ chép giá trị service đã tính/tra sẵn (Q5) |
| Ca trong TEST.md | Đạt hết — T1-T11 đều "Đạt"; T9 có ghi chú lệnh grep không chọn lọc được lời gọi mapper (không phải lỗi mã, xem Ghi chú) |
| Unit test | Đạt — U1-U8 8/8; cả bộ `scripts/unipass.sh test` 436/436, 0 lỗi, 0 thất bại |

Ghi chú: Finding F1 của `REVIEW.md` (Minor) — lệnh T9 (`grep -rn 'private .* toResponse\|toOrderResponse\|toTicketResponse' ...`) khớp cả lời gọi `ticketOrderMapper.toOrderResponse(...)`/`toTicketResponse(...)`, không chỉ hàm viết tay; đã tự xác nhận bằng cách đọc trực tiếp năm file service, không còn hàm `private ... toResponse` nào sót lại. Đây là lệch ở lệnh kiểm `TEST.md`, không phải lệch ở mã sản xuất — đã ghi chú ở `TEST.md:17` và `SESSION.md`, không sửa mã hay sửa giá trị Expected.

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|
| — | — | Không có mục CRITICAL nào còn mở | — | — | — | — |

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | `.vibe/UNI-62/TEST.md:17` (dòng T9) | SPECS.md §1.8, Q2 | Lệnh grep T9 khớp cả lời gọi `ticketOrderMapper.toOrderResponse(...)`/`toTicketResponse(...)` (`TicketOrderServiceImpl.java:207,283,285`), không chỉ hàm viết tay; không có hàm viết tay bị bỏ lọt (đã đọc lại cả năm service) | Tài liệu: sửa lệnh T9 ở `TEST.md` thành `grep -rn 'private .* toResponse\|private .* toOrderResponse\|private .* toTicketResponse'` (chỉ khớp khai báo hàm) ở task kế tiếp chạm các file này |

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| D1 | `TEST.md` T9 vẫn dùng lệnh grep không phân biệt được lời gọi mapper và hàm viết tay (xem F1) | `SPECS.md` không yêu cầu lệnh grep phải loại trừ lời gọi, chỉ yêu cầu "không còn hàm viết tay" | Sửa lệnh T9 thành `grep -rn 'private .* toResponse\|private .* toOrderResponse\|private .* toTicketResponse'` ở task kế tiếp chạm vào các file này | S | Có |
| D2 | Chưa có lệnh kiểm tự động (ArchUnit hay tương đương) giữ quy tắc "không `private .* toXxxResponse`/`.builder()` chép entity trong `service.impl`" lâu dài; hiện chỉ dựa `unipass-review` đọc tay mỗi task | `SPECS.md` Q4 đã từ chối thêm công cụ vì chưa duyệt thư viện | Nếu sau này duyệt ArchUnit hoặc checkstyle, thêm rule này | M | Có, nhưng cần duyệt thư viện trước (ngoài phạm vi task này) |
