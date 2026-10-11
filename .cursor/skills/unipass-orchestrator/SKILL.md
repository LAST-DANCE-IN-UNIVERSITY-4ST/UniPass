---
name: unipass-orchestrator
description: Run one UniPass Jira task through five approval gates — analyze against existing docs, plan and generate test cases, implement, verify, deliver. Use when the user assigns a task, function, migration, API, screen, or says to start coding. Do not guess. Search reputable sources first. Ask before adopting any public library, tool, or agent repository that is not already approved.
---

# UniPass orchestrator

Read and follow `docs/agent/orchestrator.md`. Load the skill for the current step:

| Step | Skill |
|---|---|
| 1 Analyze | `unipass-analyze-specs` |
| 2 Plan and test cases | `unipass-plan`, `unipass-unit-test` |
| 3 Implement | `unipass-implement` |
| 4 Verify | `unipass-verify`, `unipass-unit-test` |
| 5 Deliver | `unipass-deliver` |

1. Create or read `.cursor/agent-gate.json` and `.vibe/<jira-key>/SESSION.md`.
2. Do the **one** current step.
3. Write that step's output under `.vibe/<jira-key>/`.
4. Set `awaitingApproval: true`.
5. Stop. Do not start the next step in the same turn.
6. On a later turn, advance only if the user sends `approve N` or `đồng ý bước N` for the step that is waiting.

Before any step, search reputable primary sources. If the work would adopt a library, tool, or public agent repository that the orchestrator does not already list as approved, ask the user and wait.

Before steps 1–3, read `docs/overview/` with `unipass-overview-docs`. After the code, write that function's three pages. Before asking the human to confirm step 3 or 4, run `unipass-review`.

Thesis pages go to `docs/report/` through `unipass-gen-docs`, one owner's part at a time. Domain SRS files live in `docs/specs/`.

## References

| Item | Source |
|---|---|
| Cursor project rules | https://cursor.com/docs/rules |
| Cursor Agent Skills | https://cursor.com/docs/skills |
| Claude Code skills | https://code.claude.com/docs/en/skills |
| Agent Skills specification | https://agentskills.io/specification |
