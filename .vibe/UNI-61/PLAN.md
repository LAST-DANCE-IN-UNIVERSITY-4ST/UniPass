# Plan: UNI-61 — Subagent `auto-review`, `auto-review-docs`, `auto-review-round2`

Spec: `.vibe/UNI-61/SPECS.md` (`APPROVED`, Q1 đến Q9 có Answer).
Framework: không có (chỉ file Markdown cấu hình agent). Không có mã chạy được, nên không có file test JUnit hay Vitest. Test là các lệnh kiểm trong `TEST.md`.
Định dạng subagent: Claude Code `.claude/agents/*.md` (`name`, `description`, `tools`, `model`), Cursor `.cursor/agents/*.md` (`name`, `description`, `model`; Cursor bỏ qua `tools`, đọc cả `.claude/agents/`). Hai thư mục giữ file giống hệt nhau (Q8).

## 1. Luồng mới trong bước 4 (Q1, Q3, Q4, Q5, Q6, Q9)

Chèn sau khi cả hai lần chạy test đạt và docs đã sinh, trước `unipass-review` cuối:

| # | Ai | Việc | Ra |
|---|---|---|---|
| R1 | `auto-review` (subagent) | Đọc `SPECS.md`, `PLAN.md`, `TEST.md`, `docs/overview/`, `docs/database/` mà spec trích, mã và test trong `PLAN.md`, kết quả test. Review theo `unipass-review`. Không sửa gì ngoài file review | `.vibe/<key>/REVIEW.md` |
| R2 | UniBot | Nếu `REVIEW.md` có lỗi mã (Blocker hoặc Major): UniBot sửa mã trong file `PLAN.md`, chạy lại test, ghi lại kết quả. Tối đa ba vòng sửa như quy tắc hiện có. Câu hỏi CRITICAL trong `REVIEW.md` UniBot hỏi người, subagent không hỏi được | mã và `TEST.md` cập nhật |
| R3 | `auto-review-docs` (subagent) | Cập nhật `docs/overview/`, `SPECS.md` mục 6, `docs/api/` theo `REVIEW.md` bằng các skill docs. Không sửa mã sản xuất, không sửa giá trị Expected | tài liệu khớp mã |
| R4 | `auto-review-round2` (subagent mới, ngữ cảnh mới) | Review lại độc lập, đọc `REVIEW.md` và kết quả sau R2, R3. Chấm ba tiêu chí Đạt / Chưa đạt: (1) finding vòng 1 đã xử lý, (2) mã khớp spec, (3) docs khớp mã. Tổng là số tiêu chí đạt trên 3. Điểm chỉ để tham khảo, không chặn `approve 4` | `.vibe/<key>/REVIEW-2.md` |
| R5 | UniBot | `unipass-review` cuối như cũ, rồi báo cáo kèm điểm vòng 2 và chờ `approve 4` | báo cáo |

## 2. Files tạo mới

| # | File | Nguồn spec | Nội dung |
|---|---|---|---|
| F1 | `.claude/agents/auto-review.md` | §1.1 đến 1.3, Q7 | `name: auto-review`, `tools: Read, Grep, Glob, Bash, Write`, `model: inherit`. Lời dặn: chỉ ghi `REVIEW.md` theo đường dẫn được giao, không sửa mã, không dùng git, không đọc `.env`, Bash chỉ để đọc kết quả test, câu CRITICAL đưa vào mục "Câu hỏi cho người". Định dạng theo `unipass-review` mục 5 |
| F2 | `.claude/agents/auto-review-docs.md` | §1.4, Q3 | `name: auto-review-docs`, `tools: Read, Grep, Glob, Bash, Edit, Write`. Chỉ sửa tệp trong `docs/` và mục 6 của `SPECS.md`; không sửa `server/`, `frontend/`, `api/`; Bash chỉ để chạy `scripts/unipass.sh docs` |
| F3 | `.claude/agents/auto-review-round2.md` | §1.5, Q4, Q9 | `name: auto-review-round2`, quyền như F1, ghi `REVIEW-2.md`. Ba tiêu chí Đạt / Chưa đạt; điểm không chặn |
| F4 đến F6 | `.cursor/agents/` cùng ba file | Q8 | Bản sao giống hệt F1 đến F3 |
| F7 | `.cursor/agents/unibot.md` | Q8 | Bản sao của `.claude/agents/unibot.md` (sau D3) để `diff -r` sạch |

Không subagent nào có `Agent` trong `tools` (không lồng subagent).

## 3. Files sửa (workflow và quy tắc, Q1, Q2, Q6)

| # | File | Sửa |
|---|---|---|
| D1 | `docs/agent/orchestrator.md` | Dòng 16: UniBot vẫn inline, ngoại lệ duy nhất là ba subagent review ở bước 4. Bước 4: thêm R1 đến R5 sau mục 6. Task folder: thêm `REVIEW.md`, `REVIEW-2.md` |
| D2 | `.claude/skills/unibot/SKILL.md`, `.cursor/skills/unibot/SKILL.md` | Dòng 10, hàng 4 bảng Flow, định nghĩa xong việc |
| D3 | `.claude/agents/unibot.md` | Dòng 8 |
| D4 | `.claude/skills/unipass-verify/SKILL.md`, `.cursor/skills/unipass-verify/SKILL.md` | Dòng 9 và bước 7, 8 |
| D5 | `.cursor/rules/unipass-coding.mdc`, rồi `node scripts/sync-claude-rules.mjs` sinh `.claude/rules/unipass-coding.md` | Dòng 16 |
| D6 | `CLAUDE.md` | Câu "UniBot runs inline" và hàng 4 bảng năm cổng |
| D7 | `AGENTS.md` | Task folder và mục bước 4 (dòng 198 về bước 3 giữ nguyên) |

`unipass-implement` giữ nguyên: bước 3 vẫn inline.

## 4. Không làm

Không skill mới (Q2). Không mở rộng `sync-claude-rules.mjs` (Q8). Không đổi `server/`, `frontend/`, `api/`. Không có endpoint nên không có việc `unipass-api-docs`. Không có trang `docs/overview/` mới vì đây không phải chức năng nghiệp vụ.

## 5. Lệnh kiểm

`diff -r .claude/agents .cursor/agents`; `diff -r .claude/skills .cursor/skills`; `node scripts/sync-claude-rules.mjs --check`; các lệnh `grep` trong `TEST.md`.
