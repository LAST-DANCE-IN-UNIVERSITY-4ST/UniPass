---
paths:
  - "**/*.{sql,java,kt,ts,tsx,py}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Code

- Money is an integer number of VND. Distance is metres. Do not use float for fares.
- Electronic bus: `FARE_HOLD` on boarding (through the end of the route), `FARE_RELEASE` of the surplus on alighting. No release if the rider does not tap out.
- One account has at most one `APP_QR` or `NFC_CARD` in `ACTIVE`.
- Do not change a number locked in the spec so a test passes. Change the code, or ask again at step 2.
- Do not add a function or file that is not in `.vibe/<jira-key>/PLAN.md`.
- Do not add a library, tool, or public agent repository unless that item is listed under References in `SPECS.md` and the user has approved it.
- Follow `unipass-clean-code` and the one framework rule the plan names: `unipass-frontend` (or `unipass-nextjs`), `unipass-fastapi`, or `unipass-spring-boot`.
- Execution: **Inline execution only** when running a module or task. The one exception is the step 4 review chain (`auto-review`, `auto-review-docs`, `auto-review-round2`). Never divide or spawn any other sub-agent.
- Responses: Standard HTTP status codes in `ApiResponse<T>` (`code`), centralized messages in `ResponseMessage` enum.
- Service Logging: Add `@Slf4j` logging to every service method and record audit events to `tblSystemLog` managed via Flyway.
- Configurations: Strictly read from environment variables (`.env`). No hardcoded secrets or property defaults. A new variable is added in the same change to `.env.example` (empty when it is a secret) and to the `KEYS` list in `scripts/init-env.mjs`. Do not edit `.env`. A variable the API container must see is also passed through `docker-compose.yml`. A variable read by Next.js goes in `frontend/.env.example`.
- Documentation: Generate `docs/overview/` and thesis reports ONLY AFTER code implementation and all tests pass (Step 4 Verify). Do not generate docs at Step 3.

Frontend
Components: PascalCase.tsx (e.g. TransactionForm.tsx).
Hooks: useCamelCase.ts (e.g. useTransactions.ts).
Utilities/services: camelCase.ts.
Types/interfaces: PascalCase.
Group domain code by feature: transactions/, accounts/, categories/, dashboard/.

## References

Domain rules come from `docs/database/00-danh-gia-va-pham-vi.md`. No extra library is adopted by this rule.
