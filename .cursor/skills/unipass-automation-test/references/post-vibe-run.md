# Moved

Post-vibe-only flow is replaced. Use [run-modes.md](run-modes.md):

- **feature** — named function auto test (QA → TC → approve tc → Playwright + evidence) — [feature-auto-mode.md](feature-auto-mode.md)
- **gate** — `unipass-verify` calls this skill at step 4
- **dev** — after `approve 3`, no `DELIVERY.md`
- **rerun** — re-run after the task is done

Result filling (gate family): `node scripts/test-report.mjs <jira-key> --write` (see `SKILL.md`).
Result filling (feature): agent updates `docs/testing/TC-*.md` Result + evidence links.
