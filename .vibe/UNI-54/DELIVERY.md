# Delivery: UNI-54

## What landed

Quy trình agent cho task có màn hình (`frontend/**`) có thêm bước con **3a – Duyệt giao diện** (`docs/agent/orchestrator.md` §Step 3a):

1. Code xong mọi màn trong `PLAN.md`, chỉ chạy `npx tsc --noEmit` (Q5, Q11).
2. Gate ghi `"ui": "pending"`, giữ `awaitingApproval: false`; hook không đổi (Q4). Agent gửi bảng mỗi màn một dòng (route, vai trò, khung nhìn, trạng thái cần xem) (Q8). Người dùng tự `npm run dev` để xem (Q5).
3. Chỉnh màn: sửa, chạy lại chỉ `tsc`, ghi dòng `ui change` vào `SESSION.md`, hỏi lại.
4. Sau `approve ui` / `đồng ý giao diện` (không tăng `approvedThrough`) (Q3): `npm run lint` → `check-i18n` → `check-design-tokens` → `unipass-review` → `approve 3` (Q6). UniBot auto luôn dừng ở 3a.
5. Bước 4: test, rồi `npm run build` một lần ở cuối (Q6).
6. Chỉnh UI sau khi đã duyệt: quay lại 3a, sau khi duyệt lại chỉ chạy `npx eslint` và `npx vitest related --run` trên file đổi; full test và build một lần trước `approve 4` (Q7).

Áp dụng cho task có file dưới `frontend/**`; phần backend của task trộn giữ nguyên (Q2). Task này không có mã sản phẩm, bỏ bước 2–3 theo Q1.

## Files to add

- `docs/agent/orchestrator.md`
- `AGENTS.md`
- `CLAUDE.md`
- `README.md`
- `.cursor/rules/unipass-orchestrator.mdc`
- `.cursor/rules/unipass-frontend.mdc`
- `.cursor/rules/unipass-frontend-i18n.mdc`
- `.cursor/rules/unipass-nextjs.mdc`
- `.claude/rules/unipass-frontend.md`, `unipass-frontend-i18n.md`, `unipass-nextjs.md` (sinh bởi `sync-claude-rules.mjs`)
- `.claude/skills/{unibot,unipass-implement,unipass-verify,unipass-frontend,unipass-design-system,unipass-review}/SKILL.md`
- `.cursor/skills/{unibot,unipass-implement,unipass-verify,unipass-frontend,unipass-design-system,unipass-review}/SKILL.md`
- `.claude/agents/unibot.md`
- `.vibe/UNI-54/` (`SESSION.md`, `SPECS.md`, `DELIVERY.md`)

Không stage: `.claude/settings.json` (quyền Edit người dùng cho phép trong phiên, không thuộc task); 6 file `.claude/rules` khác chỉ khác ký tự xuống dòng; `.cursor/agent-gate.json`.

## Commit message

`UNI-54: stop for a UI review after coding screens, before lint and tests`

## Human does this

1. Review the staged files (`git diff --cached`).
2. Commit with the message above.
3. Push `feat/UNI-54` và mở PR vào `develop`.

## Run

Không có lệnh chạy. Kiểm tra lại cấu hình agent:

```bash
node scripts/sync-claude-rules.mjs --check
```

## Config

Không có biến môi trường.

## Tests that passed

| Kiểm tra | Kết quả |
|---|---|
| `node scripts/sync-claude-rules.mjs --check` | exit 0 |
| `.claude/skills` so với `.cursor/skills` (hash từng file) | giống nhau |
| Đối chiếu Q2–Q11 với file đã sửa (`SPECS.md` §6) | `KHỚP SPEC` |

Không có `TEST.md` (Q1).

## Thay đổi thiết kế cần báo team

Không có thay đổi bảng hay cột. Cả team cần biết quy trình frontend mới: task có màn hình dừng chờ `approve ui` trước eslint và test (`docs/agent/orchestrator.md` §Step 3a).
