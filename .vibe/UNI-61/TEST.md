# Test: UNI-61

Không có mã chạy được. Các ca kiểm cấu trúc, mỗi ca có lệnh. Expected lấy từ SPECS, không có số tiền.

## Generated cases

| id | Spec | Kind | Input (lệnh) | Expected | Result |
|---|---|---|---|---|---|
| T1 | §1.1, Q4 | function | `ls .claude/agents .cursor/agents` | Mỗi thư mục có `auto-review.md`, `auto-review-docs.md`, `auto-review-round2.md` | Đạt |
| T2 | Q8 | function | `diff -r .claude/agents .cursor/agents` | Không có khác biệt | Đạt (`diff -r` rỗng) |
| T3 | Q7 | function | `grep -n '^tools:\|^model:\|^name:' .claude/agents/auto-review*.md` | `name` bằng tên file; `model: inherit`; không `tools` nào chứa `Agent`; `auto-review` và `auto-review-round2` không có `Edit` | Đạt (`name` đúng tên file, `model: inherit`, không `Agent`, hai file không có `Edit`) |
| T4 | §1.2, §1.3, Q7 | function | Đọc `auto-review.md` | Liệt kê các file cần đọc (`SPECS.md`, `PLAN.md`, `TEST.md`, `docs/overview/`, `docs/database/`); chỉ ghi `REVIEW.md`; cấm sửa mã, git, `.env`; câu CRITICAL vào mục "Câu hỏi cho người" | Đạt |
| T5 | §1.4, Q3 | function | Đọc `auto-review-docs.md` | Cập nhật `docs/overview/`, `SPECS.md` mục 6, `docs/api/`; cấm sửa mã sản xuất và giá trị Expected | Đạt |
| T6 | §1.5, Q4, Q9 | function | Đọc `auto-review-round2.md` | Ghi `REVIEW-2.md`; ba tiêu chí Đạt / Chưa đạt; tổng là số đạt trên 3; điểm không chặn `approve 4` | Đạt |
| T7 | §1.6, Q5, Q6 | function | `grep -n 'REVIEW' docs/agent/orchestrator.md` | Bước 4 nêu R1 đến R5 theo thứ tự: auto-review, UniBot sửa mã, auto-review-docs, auto-review-round2, `unipass-review` cuối; Task folder có `REVIEW.md` và `REVIEW-2.md` | Đạt (`orchestrator.md` dòng 137, 138, 307 đến 310) |
| T8 | §1.7, Q1 | function | `grep -rn 'Inline execution only\|runs inline\|without dividing' docs/agent CLAUDE.md AGENTS.md .claude .cursor` | Mọi chỗ, trừ `unipass-implement`, nêu ngoại lệ ba subagent review ở bước 4 | Chưa khớp: ngoài `unipass-implement`, còn 6 chỗ giữ "Inline execution only" ở `unipass-backend` và `unipass-spring-boot` (skill và rule, hai thư mục). Đó là quy tắc viết mã của bước 3, vẫn đúng; chờ bạn xác nhận giữ nguyên (xem SPECS Q10) |
| T9 | Q1, Q8 | function | `node scripts/sync-claude-rules.mjs --check` | Sạch | Đạt (`--check` không báo gì) |
| T10 | Q8 | function | `diff -r .claude/skills .cursor/skills` | Không có khác biệt | Đạt |
| T11 | §1.7 | function | `grep -n 'REVIEW' .claude/skills/unibot/SKILL.md AGENTS.md CLAUDE.md` | Cả ba nêu chuỗi review và hai file review | Đạt (`unibot/SKILL.md`, `AGENTS.md`, `CLAUDE.md` hàng 4 sau khi sửa lại) |

## Manual (cần người đồng ý)

| id | Spec | Việc | Expected | Result |
|---|---|---|---|---|
| M1 | Q7 | Chạy thử `auto-review` trên `.vibe/UNI-30/` với đường dẫn ghi là file trong thư mục tạm, không ghi vào `.vibe/UNI-30/` | Subagent đọc spec và mã, ghi đúng một file review, không sửa file nào khác (`git status` không đổi). Subagent mới tạo có thể cần khởi động lại phiên mới thấy | Đạt (30/10/2026, người đồng ý). Lần 1 ở nhánh `feat/UNI61_autoReview_subAgent` không có `.vibe/UNI-30/`, subagent dừng đúng, verdict `CHƯA CÓ MÃ`, 0 finding. Lần 2 trên bản checkout `feat/UNI-30` ở thư mục tạm: ghi đúng một file ở thư mục tạm, verdict `KHÔNG KHỚP`, 1 Major, 4 Minor, 3 câu hỏi, 5 đề xuất. `git status` sau lần 2 không có file lạ trong cây chính |

## Unit behaviors

Không có (không có mã).
