# Delivery: UNI-61

## What landed

Chuỗi review tự động ở bước 4 bằng ba subagent. Không có mã `server/`, `frontend/`, `api/`, không có migration, không có endpoint.

- **`auto-review`** (vòng 1): đọc `SPECS.md`, `PLAN.md`, `TEST.md`, overview và database docs, review mã, ghi `.vibe/<key>/REVIEW.md`. Câu CRITICAL ghi vào mục "Câu hỏi cho người" để UniBot hỏi bạn. Quyền: Read, Grep, Glob, Bash (chỉ đọc kết quả), Write (chỉ file review).
- **`auto-review-docs`**: cập nhật `docs/overview/`, `SPECS.md` mục 6 và `docs/api/` theo review. Không sửa mã, không sửa giá trị Expected.
- **`auto-review-round2`** (vòng 2, ngữ cảnh mới): ghi `REVIEW-2.md`, chấm ba tiêu chí Đạt / Chưa đạt (finding vòng 1 đã xử lý; mã khớp spec; docs khớp mã), tổng `n/3`. Điểm chỉ để tham khảo, không chặn `approve 4`.
- **Thứ tự ở bước 4**, sau khi test đạt và docs sinh xong, trước `unipass-review` cuối: `auto-review` → UniBot sửa lỗi mã (nếu có, tối đa ba vòng) → `auto-review-docs` → `auto-review-round2`.
- **Quy tắc "chạy inline"** có một ngoại lệ duy nhất: ba subagent này ở bước 4. Subagent không hỏi được người nên UniBot hỏi thay. Bước 3 và các quy tắc viết mã `unipass-backend`, `unipass-spring-boot`, `unipass-implement` giữ nguyên.
- `.claude/agents/` và `.cursor/agents/` giữ file giống hệt (`diff -r` rỗng). Cursor đọc cả `.claude/agents/`; `tools` chỉ có hiệu lực ở Claude Code, ở Cursor giới hạn nằm trong lời dặn của prompt.

Kết quả kiểm (`TEST.md`): T1 đến T7 và T9 đến T11 đạt; M1 đạt (chạy thử trên UNI-30, ghi đúng một file ở thư mục tạm, không đụng cây chính). **T8 chưa khớp**: còn 6 chỗ "Inline execution only" ở `unipass-backend` và `unipass-spring-boot`, chưa có Answer cho Q10. Verdict `SPECS.md` mục 6 là `KHÔNG KHỚP` vì lý do đó.

## Files staged

- Mới: `.claude/agents/{auto-review,auto-review-docs,auto-review-round2}.md`, `.cursor/agents/{auto-review,auto-review-docs,auto-review-round2,unibot}.md`
- Sửa: `docs/agent/orchestrator.md`, `CLAUDE.md`, `AGENTS.md`, `.claude/agents/unibot.md`, `.claude/skills/unibot/SKILL.md`, `.cursor/skills/unibot/SKILL.md`, `.claude/skills/unipass-verify/SKILL.md`, `.cursor/skills/unipass-verify/SKILL.md`, `.cursor/rules/unipass-coding.mdc`, `.claude/rules/unipass-coding.md` (sinh bằng `node scripts/sync-claude-rules.mjs`)
- Nhật ký task: cả thư mục `.vibe/UNI-61/`

Không stage: `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task).

## Deploy steps

Không có. Subagent mới tạo có thể chỉ hiện ở phiên Claude Code mới. Biến môi trường mới: không. Thư viện mới: không.

## Việc còn mở

- Q10 chưa có Answer (giữ nguyên hay thêm ngoại lệ cho 6 chỗ ở `unipass-backend` và `unipass-spring-boot`). Đề xuất của tôi: giữ nguyên.
- Lỗi review tìm thấy ở UNI-30 chưa sửa: 1 Major (đơn trả được sau khi tài khoản `SUSPENDED`), 4 Minor, 3 câu hỏi R1 đến R3 chờ người quyết, và cần Jira key cho việc sửa. File review chạy thử: `/tmp/claude-1001/-home-anhnt9-UniPass/8d26505c-2b1e-4fe5-86dc-ddeced827214/scratchpad/REVIEW-UNI-30.md` (không nằm trong repo).
- Worktree tạm `scratchpad/uni30-tree` còn lại, chờ bạn xác nhận xóa.
- Task này nên có nhánh riêng; nhánh hiện tại là `feat/UNI61_autoReview_subAgent`.

## Commit message

```text
UNI-61: add auto-review sub-agents and a step 4 review chain with a light round 2 score
```
