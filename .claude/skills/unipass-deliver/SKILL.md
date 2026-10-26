---
name: unipass-deliver
description: Step 5 of a UniPass Jira task. After tests pass and the human accepts them, stage that task's business files, write DELIVERY.md (summary, staged files, deploy steps, env names, commit message), and clear agent-gate.json after approve 5. Use only after approve 4. Never commit, push, or deploy.
---

# Deliver

Follow step 5 in `docs/agent/orchestrator.md`.

1. Confirm both test runs in `TEST.md` passed and `approve 4` is recorded. The review verdict in section 6 must be `KHỚP SPEC`. Otherwise stop.
2. `git add` only the paths in `PLAN.md`, the test files added at step 4, the `docs/overview/` and `docs/api/` files named in `PLAN.md`, and `.vibe/<jira-key>/DELIVERY.md`. Do not stage `.env`, credentials, `.cursor/agent-gate.json`, or files from another task.
3. Write `DELIVERY.md` including:
   - Task summary (what landed in detail).
   - Exact list of files staged.
   - Proposed commit message: `<jira-key>: <what the code does>`.
   - Run and deployment steps.
   - Environment variables (names only, no secrets).
   - Test results from step 4.
4. Do not `git commit`, `git push`, or deploy. The human commits, pushes, and deploys.
5. Stop until `approve 5` or `đồng ý bước 5`.
6. After `approve 5`, set the session status to `done` in `SESSION.md`, and clear `.cursor/agent-gate.json` (reset to empty).

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
| Rules | `AGENTS.md` |
