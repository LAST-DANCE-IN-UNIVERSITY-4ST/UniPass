# UniPass

Database: `docs/database/`. Code scope: `docs/database/00-danh-gia-va-pham-vi.md`. Deadline: 20/11/2026.

Each Jira task is logged under `.vibe/<jira-key>/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`). Thesis pages go to `docs/report/` via `unipass-gen-docs`, one owner's part at a time. Copy-ready function sections go to `docs/overview/` via `unipass-overview-docs`. Read them before the function, and review the code against the spec with `unipass-review` before asking the human to confirm. Domain SRS files live in `docs/specs/`.

Every task uses `docs/agent/orchestrator.md`. Five steps: analyze against the docs and ask (no guesses), plan and generate test cases, implement, verify (generated cases, then unit tests), deliver. Stop after each step until the user replies `approve N` or `đồng ý bước N`.

The agent stages business files and writes the commit message `<jira-key>: <what the code does>`. The human commits, pushes, and deploys.

Before any work, search reputable primary sources. Ask the user before adopting a library, tool, or public agent repository that the orchestrator does not already list as approved. A fare formula lives in one backend. Next.js does not calculate it.

Skill: `.claude/skills/unipass-orchestrator/`. Gate: `.cursor/agent-gate.json`. Shared hook: `.cursor/hooks/gate-step.ps1`.
