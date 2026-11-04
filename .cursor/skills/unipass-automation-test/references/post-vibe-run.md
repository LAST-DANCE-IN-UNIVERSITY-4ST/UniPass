# Moved

Post-vibe-only flow is replaced. Use [run-modes.md](run-modes.md):

- **gate** — `unipass-verify` calls this skill at step 4
- **dev** — after `approve 3`, no `DELIVERY.md`
- **rerun** — re-run after the task is done

Result filling: `node scripts/test-report.mjs <jira-key> --write` (see `SKILL.md`).
