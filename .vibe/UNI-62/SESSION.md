# Session

- Jira: UNI-62
- Title: Bắt buộc dùng MapStruct trong mọi task code backend
- Session: 2026-10-30
- Status: done
- Updated: 2026-11-02

## Task

Người dùng giao ngày 30/10/2026 (UniBot), sau câu hỏi "sao mapper không được dùng trong các task code". Người dùng chọn hướng A (giữ quy tắc, bắt buộc MapStruct) và loại hướng B (cho ngoại lệ viết tay).

Việc: bắt buộc dùng MapStruct cho mọi chuyển đổi entity sang DTO trong backend Java. Thêm mục kiểm vào `unipass-plan` (bảng file mapper trong `PLAN.md`), `unipass-implement` và `unipass-review`; làm rõ trong rule và skill rằng đây là bắt buộc; hỏi người có chuyển các `toResponse` viết tay hiện có sang mapper trong task này không.

Task này sửa quy tắc, và có thể sửa mã `server/` (Q2). Không đụng bảng nào, không thuộc P0.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-30 | 1 | opened | Gate `mode: auto`. File cổng đã trống sau UNI-61, ghi UNI-62 vào |
| 2026-10-30 | 1 | awaiting approval | `SPECS.md` có 4 câu hỏi (Q1 đến Q4). Chờ trả lời và `approve 1` |
| 2026-10-30 | 1 | answers | Q1 theo đề xuất, Q2 b (chuyển cả 5 hàm), Q3 Major, Q4 theo đề xuất |
| 2026-10-30 | 1 | approved | `approve 1` |
| 2026-10-30 | 2 | auto-advance | covered by approve 1 |
| 2026-10-30 | 2 | new question | Q5: còn 3 chỗ entity sang DTO viết tay ngoài 5 hàm của Q2 (`PaymentResponse` trong `payOrder`, `getFareWeightRate`, `quote`). `awaitingApproval: true` |
| 2026-10-30 | 2 | answer | Q5 theo đề xuất (chuyển cả ba chỗ) |
| 2026-10-30 | 2 | plan written | `PLAN.md` (M1 đến M4, S1 đến S5, R1 đến R8) và `TEST.md` (T1 đến T11, U1 đến U8). Không có câu hỏi mới |
| 2026-10-30 | 3 | auto-advance | covered by approve 1 |
| 2026-10-30 | 3 | implemented | M1 (`WalletMapper`), M2 (`FareMediumMapper`) đã có từ trước (sửa import `FareMediumResponse` sai gói `dto.response.fare` → `dto.response.wallet`, một lỗi biên dịch). Thêm M3 (`TicketOrderMapper`, bốn phương thức và một `@Named` tra mã), M4 (`FareMapper`, hai phương thức). S1 đến S5: tiêm mapper vào năm service, xóa các hàm `toResponse`/`toOrderResponse`/`toTicketResponse` viết tay và các `builder()` chép trường. R1 đến R8: cập nhật `unipass-plan`, `unipass-implement`, `unipass-review` + `checklist.md`, `unipass-spring-boot`, `unipass-backend` (cả `.claude/skills` và `.cursor/skills`, cả `.mdc` rồi `node scripts/sync-claude-rules.mjs`), `CLAUDE.md`, `AGENTS.md` |
| 2026-10-30 | 3 | note | T9 (`grep 'private .* toResponse\|toOrderResponse\|toTicketResponse'`) còn khớp vì lệnh gọi `ticketOrderMapper.toOrderResponse(...)` và `ticketOrderMapper.toTicketResponse(...)` chứa đúng chuỗi đó, dù không còn hàm viết tay nào. `PLAN.md` M3 đặt tên phương thức mapper giống tên hàm cũ bị thay. Lệnh grep T9 ở bước 2 không loại được cách gọi qua mapper. Không phải Blocker (không còn `private ... toResponse` nào), ghi vào REVIEW.md ở bước 4 |
| 2026-10-30 | 4 | auto-advance | approvedThrough 3 (approve 1 đã bao bước 2 và 3, agent-gate.json cập nhật step 4) |
| 2026-10-30 | 4 | tests + docs | `scripts/unipass.sh test` 436/436, 0 lỗi, 0 thất bại; `scripts/unipass.sh docs` export=ok, check=ok. `docs/overview/` không áp dụng (task đổi quy tắc, không đổi hành vi nghiệp vụ) |
| 2026-10-30 | 4 | review round 1 | `auto-review` → `REVIEW.md`: `KHỚP SPEC`. Không Blocker/Major. F1 (Minor): lệnh grep T9 ở `TEST.md` khớp luôn lời gọi `ticketOrderMapper.toOrderResponse/toTicketResponse`, không chỉ hàm viết tay — không phải lỗi mã, hoãn sửa (D1) sang task kế tiếp chạm các file này |
| 2026-10-30 | 4 | review docs | `auto-review-docs` điền `SPECS.md` §6/6.1/6.2/6.3 theo `REVIEW.md`; không sửa mã, không sửa `docs/overview/` hay `docs/api/` (không có thay đổi cần phản ánh) |
| 2026-11-02 | 4 | review round 2 | `auto-review-round2` → `REVIEW-2.md`: 3/3, không có phát hiện mới ngoài F1. Không câu hỏi CRITICAL còn mở |
| 2026-11-02 | 4 | awaiting approval | Bước 4 xong. `agent-gate.json` → `awaitingApproval: true`. Chờ người đọc `REVIEW.md`/`REVIEW-2.md` và gõ `approve 4` |
| 2026-11-02 | 4 | approved | `approve 4` |
| 2026-11-02 | 5 | auto-advance | `agent-gate.json` → `step: 5`, `approvedThrough: 4` |
| 2026-11-02 | 5 | staged | `git add` các file mã sản xuất, test mapper, rule/skill, `CLAUDE.md`/`AGENTS.md` và cả `.vibe/UNI-62/`. `DELIVERY.md` viết xong. Không stage `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (việc khác) |
| 2026-11-02 | 5 | approved | `approve 5` |
| 2026-11-02 | 5 | done | Task đóng. `agent-gate.json` đã dọn về rỗng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Quy tắc hiện có | `.cursor/skills/unipass-spring-boot/SKILL.md` (dòng 28, 47), `.cursor/rules/unipass-spring-boot.mdc` (dòng 25, 37, 41, 52, 90), `.cursor/rules/unipass-backend.mdc` (dòng 13), `.cursor/skills/unipass-backend/SKILL.md` (dòng 23) | MapStruct `@Mapper(componentModel = "spring")` trong `mapper/`, tên `XxxMapper`, mapper không chứa logic và không gọi repository, service ánh xạ entity ↔ DTO bằng mapper. Chưa có chỗ nào ghi "bắt buộc" hay mức độ lỗi khi vi phạm |
| Skill chưa nhắc mapper | `unipass-plan`, `unipass-implement`, `unipass-review` (SKILL.md và `references/checklist.md` dòng 45 đến 48), `unipass-clean-code` | Không có mục kiểm hay bảng file mapper; `checklist.md` chỉ nói mapper "carry data, convert types" |
| Mã hiện có | `grep` trong `server/src/main/java` | Chỉ `mapper/UserMapper.java` (UNI-13, nhiều tham số nguồn, dòng 12 đến 24). Viết tay: `WalletServiceImpl.toResponse` (142), `FareMediumServiceImpl.toResponse` (250), `PassengerFareMediumServiceImpl.toResponse` (115), `TicketOrderServiceImpl.toOrderResponse` (330) và `toTicketResponse` (356). Hàm không phải entity sang DTO: `IdempotencyServiceImpl.toJson`, `OtpServiceImpl.toState/toInstant/toOffset`, `CurrentUserServiceImpl.toInstant` |
| Thư viện | `server/pom.xml` dòng 21, 76 đến 86, 130 đến 135 | MapStruct 1.5.5.Final, `mapstruct-processor` và `lombok-mapstruct-binding` đã khai báo. Không cần thư viện mới |
| Kế hoạch các task trước | `.vibe/UNI-26` đến `UNI-30` `PLAN.md` | Không task nào nhắc MapStruct, không ghi quyết định bỏ |
