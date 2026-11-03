# Test data and environment

## Prerequisites

1. **`.env`** at repo root — create with `node scripts/init-env.mjs` (never commit secrets).
2. **PostgreSQL** (and Mailpit when mail T-rows run) via `docker-compose.yml`.
3. **`scripts/unipass.sh`** loads `.env` into the script process only; it does not print variable values.

## Spring scenario runs

- `scripts/unipass.sh test [ClassNames]` starts dependencies as needed, runs Maven with env, writes summary to `server/target/unipass-test.log`.
- Test databases are separate names created by scenario support classes — not the developer’s manual DB name unless configured that way in support code.
- Required env vars for feature areas (fare medium keys, JWT/session, DB host) must be present or tests fail fast at startup — same as production rule: no silent defaults for secrets in main code.

## Frontend Vitest

- No Docker required for faked API tests.
- Optional: set env vars for public URLs if a test reads `process.env.NEXT_PUBLIC_*`.

## Integrated e2e (browser + real API)

When SPECS allows Playwright and a T-row needs the real stack:

1. PostgreSQL up, Flyway applied, `.env` complete.
2. Server running (`scripts/unipass.sh` or plan command).
3. Frontend `npm run dev` (or `webServer` in `playwright.config.ts` when PLAN says so).
4. Mailpit on localhost for OTP/mail flows.
5. `cd frontend && npm run test:e2e:report` → `test-results/playwright.json` for `scripts/test-report.mjs`.

If the agent environment cannot run these, **stop**, set Result to **`Lỗi chạy`** (environment) or **`Chờ người chạy`** (SPECS forbids / no e2e yet), command in **Bằng chứng**. Never mark `Đạt` without runner evidence.

## Credentials

- Use seeded demo users from spec/database docs when cited in T-row.
- For new users, generate unique emails; passwords must meet policy in spec.
- Never paste real passwords or production URLs into skill docs, commits, or `TEST.md` notes.

## Traceability

When inserting rows that must be found later:

- Prefix email or external id with test id: `auto_T7_<uuid>@unipass.test`.
- In failure messages, log ids created in the test — not session tokens or QR strings.
