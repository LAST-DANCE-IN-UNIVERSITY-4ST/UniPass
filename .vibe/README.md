# Task lifecycle

One folder per Jira issue. The agent writes these files during the five-step gate in `docs/agent/orchestrator.md`.

```text
.vibe/<jira-key>/
  SESSION.md     session, task detail, lifecycle, source search
  SPECS.md       step 1, plus questions the human must answer
  PLAN.md        step 2
  TEST.md        cases generated from the spec (step 2) and results (step 4)
  DELIVERY.md    step 5 deploy notes; the human commits and deploys
```

Project specs under `docs/specs/` are generated only after the agent framework is complete.
