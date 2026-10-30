# Session

- Jira: UNI-61
- Title: Skill review tự động: subagent `auto-review`, cập nhật docs theo review, review vòng 2 có chấm điểm nhẹ
- Session: 2026-10-30
- Status: done
- Updated: 2026-10-30

## Task

Người dùng giao ngày 30/10/2026 (UniBot), đang ở nhánh `feat/UNI-30` (chưa có nhánh riêng cho UNI-61).

Việc (rút gọn từ lời giao): tạo một subagent tên `auto-review` trong thư mục `agents` của `.claude` và `.cursor`. Subagent đọc specs và docs, review code, rồi ghi file review. Sau khi có file review, cập nhật workflow: khi subagent review xong thì agent docs cập nhật theo review, rồi một subagent mới review vòng 2 và chấm điểm nhẹ. Workflow này chạy trước `approve 4`.

Đây là việc cấu hình agent (`.claude/`, `.cursor/`, `docs/agent/`). Không đụng bảng nào, không thuộc P0.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-30 | 1 | opened | Gate `mode: auto`. File cổng của UNI-30 đã trống, ghi UNI-61 vào |
| 2026-10-30 | 1 | awaiting approval | `SPECS.md` có 8 câu hỏi (Q1 đến Q8). Q1 là xung đột với quy tắc "chỉ chạy inline, không tạo sub-agent". Chờ trả lời và `approve 1` |
| 2026-10-30 | 1 | answers | Q1 a, Q2 không skill mới, Q3 a (tên `auto-review-docs`; lỗi mã do UniBot sửa), Q4 đến Q8 theo đề xuất (Q7: cho đọc kết quả test, model kế thừa, hook như agent chính; Q8 chỉ `diff`) |
| 2026-10-30 | 1 | approved | `approve 1` |
| 2026-10-30 | 2 | auto-advance | covered by approve 1 |
| 2026-10-30 | 2 | new question | Q9: Q4 chưa có thang điểm (đề xuất chỉ nói điểm không chặn). Không tự đặt số. `awaitingApproval: true` |
| 2026-10-30 | 2 | answer | Q9 b (Đạt / Chưa đạt, ba tiêu chí) |
| 2026-10-30 | 2 | plan written | `PLAN.md` (F1 đến F7, D1 đến D7) và `TEST.md` (T1 đến T11, M1). Không có câu hỏi mới |
| 2026-10-30 | 3 | auto-advance | covered by approve 1 |
| 2026-10-30 | 3 | implemented | F1 đến F7 (ba subagent, hai thư mục, bản `unibot.md` cho Cursor) và D1 đến D7. Chưa có thư viện mới |
| 2026-10-30 | 4 | auto-advance | covered by approve 1 |
| 2026-10-30 | 4 | checks | T1 đến T7, T9 đến T11 đạt. T8 chưa khớp (Q10). M1 đạt sau (xem dòng sau). Lần đầu sửa `CLAUDE.md` hàng 4 không khớp chuỗi, phát hiện ở T11 và sửa lại |
| 2026-10-30 | 4 | M1 | Chạy thử `auto-review` trên UNI-30 (bản checkout `feat/UNI-30` ở thư mục tạm). Verdict `KHÔNG KHỚP`, 1 Major, 4 Minor, 3 câu hỏi. Lỗi của UNI-30 chưa sửa, chờ người quyết R1 đến R3 và Jira key |
| 2026-10-30 | 4 | awaiting approval | Chờ trả lời Q10 và `approve 4` |
| 2026-10-30 | 4 | approved | `approve 4`. Q10 chưa có Answer; T8 giữ "Chưa khớp", verdict `KHÔNG KHỚP` trong `SPECS.md` §6, người vận hành đã biết khi duyệt |
| 2026-10-30 | 5 | delivered | `DELIVERY.md` viết, file của task đã được stage. Chờ người vận hành commit và `approve 5` |
| 2026-10-30 | 5 | approved | `approve 5`. Task done. Q10 vẫn mở, lỗi UNI-30 chưa sửa (ghi ở `DELIVERY.md`) |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Quy tắc chạy | `docs/agent/orchestrator.md`, `.claude/agents/unibot.md`, `.claude/skills/unibot/SKILL.md`, `CLAUDE.md` | Cả bốn nơi ghi chạy inline, không tạo sub-agent. Việc này cần subagent nên xung đột (Q1) |
| Review hiện có | `.cursor/skills/unipass-review/SKILL.md` | Đã có skill review do UniBot chạy inline, hỏi người trước khi phán CRITICAL, không sửa mã sản xuất |
| Thư mục agent | `ls .claude/agents .cursor` | `.claude/agents/` có `unibot.md`. `.cursor/agents/` chưa có. `.cursor/agent/` (số ít) chỉ có `orchestrator.md`, `unit-test.md` (Q8) |
| Cổng | `.cursor/hooks/gate-step.mjs` | Chặn sửa mã trước approve 2, chặn staging trước approve 4. Đường dẫn trong `.claude`, `.cursor`, `docs`, `.vibe` coi là tài liệu. Hook còn chặn mọi lệnh Bash có chữ commit/push trong nội dung, kể cả trong heredoc |
| Định dạng subagent Claude Code | https://code.claude.com/docs/en/sub-agents | Chỉ `name`, `description` bắt buộc; `tools` là allowlist; `AskUserQuestion` luôn bị bỏ khỏi subagent; subagent có thể tạo subagent (bỏ `Agent` khỏi `tools` để chặn); `model: inherit` |
| Định dạng subagent Cursor | https://cursor.com/docs/context/subagents | `.cursor/agents/*.md`, frontmatter `name`, `description`, `model`, `readonly`, `is_background`; không có `tools`; Cursor cũng đọc `.claude/agents/`; `readonly: true` chặn ghi file nên không dùng được cho subagent phải ghi file review |
| Nơi ghi quy tắc inline | `grep` | `docs/agent/orchestrator.md:16`, `AGENTS.md:198`, `CLAUDE.md:53`, `.cursor/rules/unipass-coding.mdc:16` (sinh `.claude/rules/unipass-coding.md`), `.claude/agents/unibot.md:8`, `unibot/SKILL.md:10`, `unipass-verify/SKILL.md:9` (hai thư mục skills). Nhiều hơn bốn nơi Q1 nêu; `unipass-implement` giữ nguyên vì bước 3 vẫn inline |
