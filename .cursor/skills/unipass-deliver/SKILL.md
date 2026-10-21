---
name: unipass-deliver
description: Step 5 of a UniPass Jira task. After tests pass and the human accepts them, write DELIVERY.md including task summary, files to add, deploy steps, and commit message for user to commit and push. After task completion, clear agent-gate.json.
---

# Deliver

Follow step 5 in `docs/agent/orchestrator.md`.

1. Confirm both test runs in `TEST.md` passed and `approve 4` is recorded. The review verdict in section 6 must be `KHỚP SPEC`. Otherwise stop.
2. Write `DELIVERY.md` including:
   - Task summary (what landed in detail).
   - Exact list of files to stage (`git add`).
   - Proposed commit message: `<jira-key>: <what the code does>`.
   - Run and deployment steps.
   - Environment variables (names only, no secrets).
   - Test results from step 4.
3. Do not `git commit`, `git push`, or deploy. Leave staging, committing, and pushing to the human.
4. Stop until `approve 5` or `đồng ý bước 5`.
5. After `approve 5`, set the session status to `done` in `SESSION.md`, and clear `.cursor/agent-gate.json` (reset to empty).

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
| Rules | `AGENTS.md` |
