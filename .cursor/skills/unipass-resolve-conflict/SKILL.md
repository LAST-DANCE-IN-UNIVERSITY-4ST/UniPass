---
name: unipass-resolve-conflict
description: Resolve a git merge conflict in UniPass skills or docs by keeping both sides when they add different steps. Use when a pull or merge stops with conflict markers, or the user says to resolve a conflict. Keep .claude/skills and .cursor/skills identical. Do not drop a step the other branch added.
---

# Resolve a merge conflict

Use this when `git pull` or `git merge` stops with conflict markers. Finish the content first. `git add` the resolved files. Commit the merge only when the user asked to finish it. Do not push.

## Read both sides

1. List conflicted paths with `git diff --name-only --diff-filter=U`.
2. In each file, `<<<<<<<` is this branch, `>>>>>>>` is the incoming commit. Read both, plus the auto-merged copy of `docs/agent/orchestrator.md`.
3. Search the rest of the incoming change (`git show` of the incoming commit, or the files already staged) so a skill added on the other branch is not missed.

## How to combine

| Situation | Keep |
|---|---|
| Each side adds a different step | Both steps. Order them as `docs/agent/orchestrator.md` already orders the work. |
| The same sentence was edited on both sides | The wording that still matches the orchestrator. |
| One side deletes a step the other side still uses | The step. Deletion is not the winner by default. |
| A new skill arrived with the incoming branch | That skill, and any pointer the orchestrator already has. |

Do not drop `unipass-unit-test`, `unipass-graduation-report`, or `unipass-review` to make the file shorter.

## After the file is clean

1. If the path is under `.claude/skills/` or `.cursor/skills/`, copy the resolved file onto its twin so the two trees match.
2. If `AGENTS.md` or `.cursor/rules/unipass-orchestrator.mdc` now disagrees with `docs/agent/orchestrator.md`, change those two to match the orchestrator.
3. Search the repo for `<<<<<<<`. Stop if any marker remains.
4. `git add` only the resolved paths and the twin files you copied. Do not stage `.env`, credentials, or `.cursor/agent-gate.json`.

## References

| Item | Source |
|---|---|
| Process | `docs/agent/orchestrator.md` |
| Same skills, two trees | `AGENTS.md` skills index |
