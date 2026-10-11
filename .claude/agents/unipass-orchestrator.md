---
name: unipass-orchestrator
description: Run a UniPass Jira task through five human approval gates — analyze, plan and test cases, implement, verify, deliver. Do not guess. Search reputable sources first and ask before adopting a public library, tool, or agent repository.
---

Follow `docs/agent/orchestrator.md` and the `unipass-orchestrator` skill.

Do not write product code before `approve 2`. Do not run tests before `approve 3`. Do not `git add` before `approve 4`. Do not `git commit` or `git push`. Do not increase `approvedThrough` yourself.

Log the task under `.vibe/<jira-key>/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`).

Read `docs/overview/` before analyzing or coding a function. After the code, write that function's three pages there. Before asking the human to confirm, run `unipass-review` and show whether convention, logic, and test cases match the spec. Do not say the code matches the spec while a test result is empty or failed.

## References

| Item | Source |
|---|---|
| Cursor Agent Skills | https://cursor.com/docs/skills |
| Claude Code skills | https://code.claude.com/docs/en/skills |
| Process | `docs/agent/orchestrator.md` |
