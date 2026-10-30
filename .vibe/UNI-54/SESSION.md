# Session

- Jira: UNI-54
- Title: Cập nhật skills: duyệt giao diện trước khi chạy eslint, test khi code frontend
- Session: 2026-10-29T18:09:39+07:00
- Status: done
- Updated: 2026-10-29T18:09:39+07:00

## Task

Người yêu cầu: Kiên (kienpt), nhánh `feat/UNI-54`.

"Update lại skills khi code frontend. Vấn đề: khi implement frontend workflow đang chạy lần lượt là: code màn → chạy eslint → chạy unitest, etc.. Quá trình này diễn ra rất là lâu. Khi đó 1 màn không đúng / chưa đạt lại sửa lại → quá trình lặp lại → tốn thời gian + token lãng phí. Solution: Chỉnh lại workflow sau khi code giao diện các màn trước → hỏi user confirm đúng yêu cầu chưa → nếu chưa đồng ý: yêu cầu user prompt chỉnh → nếu đồng ý → chạy eslint → viết test, etc.. sau"

Done nghĩa là: skill, rule và tài liệu quy trình của agent cho task frontend có một điểm dừng duyệt giao diện ngay sau khi code màn, trước eslint, kiểm tra và test; `.claude/skills` giống `.cursor/skills`; `node scripts/sync-claude-rules.mjs --check` đạt.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-29T18:09:39+07:00 | 1 | opened | Chế độ thủ công (không gọi UniBot). Đã ở nhánh `feat/UNI-54`. `.cursor/agent-gate.json` đang giữ trạng thái UNI-46 (step 1, awaiting, auto); chưa ghi đè, hỏi ở Q10 |
| 2026-10-29T18:09:39+07:00 | 1 | awaiting-1 | SPECS.md viết xong, 10 câu hỏi Q1–Q10 chờ trả lời |
| 2026-10-29 | 1 | answered | Q1–Q4, Q6–Q8, Q10: "Còn lại các Q/A khác duyệt". Q5: "Đảm bảo code không lỗi + chạy được sau đó thông báo cho user, user tự "npm run dev" rồi check". Q9: "Tôi chưa hiểu ý nghĩa câu hỏi này", giải thích lại. Thêm Q11 (lệnh kiểm tra trước khi báo xem màn, do Q5 và Q6 giao nhau). Gate đặt lại cho UNI-54, manual (Q10) |
| 2026-10-29 | 1 | awaiting-1 | Còn Q9, Q11 |
| 2026-10-29 | 1 | answered | Q9: "duyệt đề xuất A"; Q11: "Duyệt đề xuất A". Mọi ô Answer đã điền. Chờ `approve 1` |
| 2026-10-29 | 1 | approved | `approve 1`. SPECS `APPROVED` |
| 2026-10-29 | 3 | opened | Bỏ bước 2 (không `PLAN.md`, `TEST.md`) theo Q1. Sửa skill, rule, tài liệu theo Q2–Q11 |
| 2026-10-29 | 3 | done | Sửa `docs/agent/orchestrator.md` (thêm §Step 3a), `AGENTS.md`, `CLAUDE.md`, `README.md`, 4 rule `.mdc`, 6 skill (`unibot`, `unipass-implement`, `unipass-verify`, `unipass-frontend`, `unipass-design-system`, `unipass-review`), `.claude/agents/unibot.md`. Chép skill sang `.cursor/skills`, chạy `sync-claude-rules.mjs` |
| 2026-10-29 | 4 | checks | `node scripts/sync-claude-rules.mjs --check` exit 0; `.claude/skills` = `.cursor/skills` (hash). SPECS §6 `KHỚP SPEC` |
| 2026-10-29 | 4 | awaiting-4 | Gate `approvedThrough: 3` theo Q1 (bỏ bước 2–3 có đồng ý). Chờ `approve 4` |
| 2026-10-29 | 4 | approved | `approve 4` |
| 2026-10-29 | 5 | deliver | Viết `DELIVERY.md`, stage file của task và `.vibe/UNI-54/`. Không stage `.claude/settings.json`, 6 rule chỉ khác xuống dòng, gate. Chờ người dùng commit rồi `approve 5` |
| 2026-10-29 | 5 | done | Người dùng commit `1bd0a4e`, gửi `approve 5`. Gate xóa |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Quy trình 5 bước, bước 3 và 4 | `docs/agent/orchestrator.md`, `AGENTS.md` §Step 3–4, `.cursor/rules/unipass-orchestrator.mdc` | Bước 3 code + review tĩnh rồi dừng `approve 3`; bước 4 chạy test. UniBot auto tự qua bước 2, 3 sau `approve 1`, chỉ dừng lại ở `approve 4` |
| UniBot | `.claude/skills/unibot/SKILL.md`, `.claude/agents/unibot.md` | Bảng Flow: phase 3 chỉ dừng khi có câu CRITICAL / Blocker / file ngoài plan; không có điểm dừng xem giao diện |
| Skill frontend | `.claude/skills/unipass-frontend/SKILL.md`, `unipass-nextjs/SKILL.md`, `unipass-design-system/SKILL.md` §Check, §10 | design-system §10 "After implementation: Run the available lint, type-check, tests, and build commands"; §Check "Run this ... after every frontend change"; frontend Quick checks gồm `check-i18n`, `check-design-tokens` |
| Rule frontend | `.cursor/rules/unipass-frontend.mdc`, `unipass-nextjs.mdc` | nextjs.mdc dòng 60: không chạy Playwright ở bước 3 |
| Hook gate | `.cursor/hooks/gate-step.mjs` | Chặn ghi code khi `awaitingApproval: true`; chặn lệnh test (vitest, playwright, npm test) trước `approvedThrough >= 3`; không chặn `eslint`, `tsc`, `next build` |
| Bằng chứng vòng lặp tốn thời gian | `.vibe/UNI-44/SESSION.md`, `.vibe/UNI-14/SESSION.md` | UNI-44: 6 lượt "ui change" ở bước 4, mỗi lượt chạy lại tsc, lint, token, 110 test, có lượt chạy cả `next build`. UNI-14: 4 lượt "ui change"/"spec change" ở bước 4, mỗi lượt chạy lại test, tsc, lint, i18n, token, có lượt `next build` |
| Script frontend | `frontend/package.json` | `dev: next dev`, `build: next build`, `lint: eslint`, `test: vitest run` |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Next.js App Router, Vitest, Playwright | tool | https://nextjs.org/docs/app/guides/testing/vitest | Đã duyệt 2026-10-07 (orchestrator) | approved |
| Vitest CLI `vitest related` | tool (một lệnh của Vitest đã duyệt) | https://vitest.dev/guide/cli | Q7, 29/10/2026 | approved |
