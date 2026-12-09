---
name: unipass-implement
description: Step 3 of a UniPass Jira task. Implement only the approved production code from the plan. Inline execution only (no sub-agents). Do not run tests and do not generate docs yet. For screens, run only tsc and let the human check them (approve ui) before lint and checks. After the diff, perform static review and ask the human to read the code against the spec.
---

# Implement

Follow step 3 in `docs/agent/orchestrator.md`. Also follow `unipass-clean-code` and the framework skill named in `PLAN.md`.
Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

1. Read existing `docs/overview/` for this function (`unipass-graduation-report`) before editing if available. Then edit only the production functions and files `PLAN.md` lists, excluding test files reserved for step 4.
2. Follow enterprise layered architecture: `controller` -> `service` / `service.impl` -> `repository` -> `entity`. Use `ApiResponse<T>` with HTTP status codes and `ResponseMessage` enum.
3. Add `@Slf4j` logging to every service method and record audit events to `tblSystemLog` managed via Flyway. Read all configurations from `.env` without hardcoding. A new variable is added in the same change to `.env.example` and to the `KEYS` list in `scripts/init-env.mjs`. Do not edit `.env`.
4. For every endpoint in the plan, add the OpenAPI annotations and the `OpenApiConfig` group entry as `unipass-api-docs` says. Do not run the export yet.
5. Convert an entity to a response DTO only through the MapStruct mapper named in the plan's "Mapper" table (`unipass-spring-boot`, `unipass-backend`). A service must not write `toResponse`, `toXxxResponse`, or a `.builder()` call that copies entity fields by hand; that is a defect to fix before review, not a style choice.
6. Do not add a table outside P0. Do not change a locked number or formula.
7. Do not run pytest, Maven, Gradle, Vitest, Playwright, or `npm test`.
8. **Do not generate docs at Step 3**. Documentation will be generated only after code and tests pass at Step 4.
9. **Screens first (step 3a)**, when `PLAN.md` lists a file under `frontend/**`: code every screen, run only `npx tsc --noEmit` in `frontend/` until it is clean, set `"ui": "pending"` in `.cursor/agent-gate.json`, and send the human the screen table from `docs/agent/orchestrator.md` §Step 3a (route, role, viewport, states). The human runs `npm run dev` and checks; do not start the dev server. On a change request, fix, rerun only `tsc`, log a `ui change` row, and ask again. Do not run `npm run lint`, `check-i18n.mjs`, `check-design-tokens.mjs`, or `next build` before `approve ui` / `đồng ý giao diện` covers every screen. Then set `"ui": "approved"` and run those three checks once, fixing what they report.
10. Run `unipass-review`. Fill section 6 of `SPECS.md`. The verdict is `CHƯA CHẠY TEST` or `KHÔNG KHỚP`.
11. Summarize the diff. For each file, name the spec section the human should read it against. Show the review.
12. Ask whether the code matches the spec, and ask permission to run tests.
13. Stop until `approve 3` or `đồng ý bước 3`.

## References

| Item | Source |
|---|---|
| Layered Architecture & Boot 3.4 | `.cursor/rules/unipass-spring-boot.mdc` |
| Backend Conventions | `.cursor/rules/unipass-backend.mdc` |
| Process | `docs/agent/orchestrator.md` |
| UI review for screens | `docs/agent/orchestrator.md` §Step 3a |
