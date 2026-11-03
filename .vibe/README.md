# Task lifecycle

One folder per Jira issue. The agent writes these files during the five-step gate in `docs/agent/orchestrator.md`.

```text
.vibe/<jira-key>/
  SESSION.md     session, task detail, lifecycle, source search
  SPECS.md       step 1, plus questions the human must answer
  PLAN.md        step 2
  TEST.md        cases from spec (step 2); Result filled at step 4 via scripts/test-report.mjs
  DELIVERY.md    step 5 deploy notes; the human commits and deploys
```

Step 4 (`unipass-verify`) runs skill `unipass-automation-test`: BE+FE from `PLAN.md`, then `node scripts/test-report.mjs <jira-key> --write` updates **Result / Bằng chứng / Lần chạy** (`Đạt` / `Không đạt` / `Lỗi chạy` / `Chưa test` / `Chờ người chạy`). Re-run or mid-coding: `unipass-automation-test <jira-key>` (`rerun` / `dev`).

Project specs under `docs/specs/` are generated only after the agent framework is complete.
