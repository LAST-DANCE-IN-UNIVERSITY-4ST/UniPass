---
name: unipass-backend
description: >
  Backend coding convention for the UniPass Spring Boot API: layered architecture,
  ApiResponse with HTTP status codes, ResponseMessage enum, service logging to
  tblSystemLog with Flyway, env-only config, one purpose comment per function, no
  secrets in source, integer money without an invented rounding step, no null
  money or required data, classified domain errors, and a stop to ask the reviewer
  before any clearing or settlement money formula. Use when writing or planning
  Java under server/, or when the task mentions a fare, wallet, hold, release,
  DTi, allocation, settlement, bù trừ, or an exception.
---

# Backend convention

Read `.cursor/rules/unipass-backend.mdc` and follow it. The rule is the contract.
Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

Use this during `.vibe/<jira-key>/` steps 1 to 5. It does not approve a gate and it does not skip one.

## Code shape

- Layered: Controller -> Service / ServiceImpl -> Repository -> Entity. DTOs in `dto.request` / `dto.response`, mapped by MapStruct in `mapper/` (mandatory; no hand-written `toResponse` or entity-copying `.builder()` in a service). See `unipass-spring-boot` for multi-source mapping.
- Controllers return `ApiResponse<T>` with a standard HTTP `code` and a `ResponseMessage` enum message. `GlobalExceptionHandler` turns `AppException(ErrorCode)` into the same envelope.
- Every service method logs with `@Slf4j` and records audit events to `tblSystemLog`.
- Configuration comes from `.env`. No hardcoded values or fallbacks. A new variable is added in the same change to `.env.example` and to the `KEYS` list in `scripts/init-env.mjs`. Do not edit `.env`.
- Docs are generated only after code and tests pass in Step 4 Verify.

## Ask before a clearing formula

At step 1, add a Question row for every formula that splits, nets, deducts, or distributes money. That includes DTi, free-ticket imputation, cash offset, a deduction, a settlement line, and an operator-statement net. Paste the formula from `docs/database/` into the question. Leave Answer empty.

Do not write that function, and do not pick a rounding step, while the Answer cell is empty. A formula that already has a locked total still needs the reviewer's confirmation when this task implements it.

Cite these totals. Do not recompute them: 8,595; 18,625; 4,000; 216,585 + 83,415 = 300,000.

After the reviewer confirms largest remainder, implement the four integer steps under `tblPassAllocationLine` in `docs/database/08-revenue-clearing.md`. Do not use a float.

## References

| Item | Source |
|---|---|
| Rule | `.cursor/rules/unipass-backend.mdc` |
| Boot Rule | `.cursor/rules/unipass-spring-boot.mdc` |
| Money | `docs/database/README.md` §3 |
| Clearing | `docs/database/08-revenue-clearing.md` |
| Problem Details | https://www.rfc-editor.org/rfc/rfc9457.html |
