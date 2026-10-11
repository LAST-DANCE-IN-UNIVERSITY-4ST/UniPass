---
name: unipass-deliver
description: Step 5 of a UniPass Jira task. After tests pass and the human accepts them, stage that task's business files, propose the commit message, and write DELIVERY.md. Use only after approve 4. Never commit, push, or deploy.
---

# Deliver

Follow step 5 in `docs/agent/orchestrator.md`.

1. Confirm both test runs in `TEST.md` passed and `approve 4` is recorded. Otherwise stop.
2. `git add` only the paths in `PLAN.md`, the test files added at step 4, the `docs/overview/` files named in `PLAN.md`, and `.vibe/<jira-key>/DELIVERY.md`. The review verdict in section 6 must be `KHỚP SPEC`. Otherwise stop.
3. Do not stage `.env`, credentials, `.cursor/agent-gate.json`, or files from another task.
4. Write `DELIVERY.md` with the run steps, config names, and the test results.
5. Give the human one commit message line: `<jira-key>: <what the code does>`.
6. Do not `git commit`, `git push`, or deploy.
7. Stop until `approve 5` or `đồng ý bước 5`. Then set the session status to `done`.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
