---
name: unipass-backend
description: >
  Backend coding convention for the UniPass Spring Boot API: Layered architecture,
  HTTP response codes, centralized ResponseMessage enum, service logging with Flyway,
  env-based configs, and inline execution.
---

# Backend Convention

Read `.cursor/rules/unipass-backend.mdc` and follow it. The rule is the contract.
Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

Use this during `.vibe/<jira-key>/` steps 1 to 5.

## Architecture & Code Shape
- Layered architecture: Controller -> Service / ServiceImpl -> Repository -> Entity.
- Data exchange through DTOs (`request` / `response`) and MapStruct.
- Uniform API response: `ApiResponse<T>` with standard HTTP status code and `ResponseMessage` enum.
- Exception handling: `GlobalExceptionHandler` converts `AppException(ErrorCode)` into uniform response.
- Service Logging: Add `@Slf4j` to every service method and record audit events to `tblSystemLog` managed via Flyway.
- Configuration: Read from `.env`. No hardcoding.
- Documentation timing: Docs generated strictly AFTER code and tests pass in Step 4 Verify.

## Locked Totals
Cite these totals. Do not recompute them: 8,595; 18,625; 4,000; 216,585 + 83,415 = 300,000.

## References

| Item | Source |
|---|---|
| Rule | `.cursor/rules/unipass-backend.mdc` |
| Boot Rule | `.cursor/rules/unipass-spring-boot.mdc` |
| Money | `docs/database/README.md` §3 |
| Clearing | `docs/database/08-revenue-clearing.md` |
