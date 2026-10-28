---
name: unipass-deliver
description: Step 5 of a UniPass Jira task. After tests pass and the human accepts them, stage that task's business files, write DELIVERY.md (summary, staged files, deploy steps, env names, commit message), and clear agent-gate.json after approve 5. Use only after approve 4. Never commit, push, or deploy.
---

# Deliver

Follow step 5 in `docs/agent/orchestrator.md`.

1. Confirm both test runs in `TEST.md` passed and `approve 4` is recorded. The review verdict in section 6 must be `KHỚP SPEC`. Otherwise stop.
2. After step 3 (so `DELIVERY.md` and the last `SESSION.md` rows are in), `git add` the paths in `PLAN.md`, the test files added at step 4, the `docs/overview/` and `docs/api/` files named in `PLAN.md`, and the **whole task folder `.vibe/<jira-key>/`** (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`), so the task log travels with the code. Do not stage `.env`, credentials, `.cursor/agent-gate.json`, or files from another task.
3. Write `DELIVERY.md` including:
   - Task summary (what landed in detail).
   - Exact list of files staged.
   - Proposed commit message: `<jira-key>: <what the code does>`.
   - Run and deployment steps.
   - Environment variables (names only, no secrets).
   - Test results from step 4.
   - "Thay đổi thiết kế cần báo team": every table or column dropped, renamed or moved, the owner to tell, and where the reason is recorded (schema change rule). "Không có" when none.
4. Do not `git commit`, `git push`, or deploy. The human commits, pushes, and deploys.
5. Stop until `approve 5` or `đồng ý bước 5`.
6. After `approve 5`, add the closing `done` row to `SESSION.md` and set the session status to `done`. While the gate still shows step 5, `git add .vibe/<jira-key>/SESSION.md` again and tell the human that this one-row change goes into the next commit (or `git commit --amend --no-edit`). Then clear `.cursor/agent-gate.json` (reset to empty). Once the gate is empty the hook refuses `git add`.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
| Rules | `AGENTS.md` |
