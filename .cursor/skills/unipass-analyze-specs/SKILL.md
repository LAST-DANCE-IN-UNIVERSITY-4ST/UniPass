---
name: unipass-analyze-specs
description: Step 1 of a UniPass Jira task. Read docs/overview first, compare the task with docs/database and the P0 scope, write SPECS.md including an empty review section, and ask the human every gap. Use when a new task arrives or the spec is not approved. Never invent an answer.
---

# Analyze specs

Follow step 1 in `docs/agent/orchestrator.md`.

1. If the user did not give a Jira key, ask and stop.
2. Open `.vibe/<jira-key>/`. Update `SESSION.md`.
3. Read `docs/overview/` for this function (`unipass-graduation-report`), then the task text and the related files under `docs/database/`, including `00-danh-gia-va-pham-vi.md`.
4. Write `SPECS.md`. Every behavior sentence cites a file path or an Answer cell the human already filled. Section 6 starts as `CHƯA CÓ MÃ`. Leave the trace empty.
5. For each gap or conflict, add a row under Questions. Leave Answer empty.
6. If the task or a spec line would drop, rename or move a table or column, follow the schema change rule in `docs/agent/orchestrator.md`: add a Question row that asks why and offers options A to D, recommending the one closest to the original business function. Do not drop on your own.
7. Do not write `PLAN.md`, `TEST.md`, code, or a recommended design that depends on an empty answer.
8. Show the question list in the user's language. Stop until each answer is in the cell and the user sends `approve 1` or `đồng ý bước 1`.

If they approve while an Answer cell is empty, do not advance. Point at the empty rows.

Copy answers in the human's words. Searching the repo is not a guess. Filling a silent document with a plausible rule is a guess.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
| P0 scope | `docs/database/00-danh-gia-va-pham-vi.md` |
