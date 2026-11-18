---
paths:
  - "server/**/*.{java,sql}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Backend convention

Apply this inside the files `PLAN.md` names. Do not refactor neighboring code in the same edit. Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

## Architecture

Layered, in package `vn.unipass`: `controller` -> `service` / `service.impl` -> `repository` -> `entity`. Data transfer uses `dto.request` and `dto.response`, mapped by MapStruct in `mapper/` — mandatory for every entity-to-DTO conversion, no hand-written `toResponse`/`toXxxResponse` or an entity-copying `.builder()` in a service. Package tree, the layer table, and multi-source mapping: `.cursor/rules/unipass-spring-boot.mdc`.

## One comment per function

Every function has one comment directly above it. It states the business action and cites the spec section or the `docs/database/` path. It does not restate the statements in the body.

```java
/** Holds the bus fare through the end of the route. Source: docs/database/05-account-wallet.md §4.5. */
public MoneyVnd holdFareUntilEndOfRoute(...) { ... }
```

A trigger function uses the same shape in a SQL comment above `create function`.

## Secrets and config

Do not write a password, token, API key, connection string, or expiration default into `server/`, a migration, a test, or a log line. Read every setting from the environment (`.env`). In `application.properties` and `@Value`, use `${VAR_NAME}` with no fallback. An empty secret fails startup. A migration must not contain a role password.

A new environment variable is added in the same change to `.env.example` (the name, a one-line comment, an empty value when it is a secret, otherwise the non-secret sample) and to the `KEYS` list in `scripts/init-env.mjs`. Do not put a real secret in `.env.example`. Do not edit `.env`. When the API container must see the variable, also pass the name through `docker-compose.yml`. A variable read by Next.js goes in `frontend/.env.example` the same way.

## Responses and errors

- Every controller returns `ApiResponse<T>`. `code` is a standard HTTP status integer. `message` comes from the `ResponseMessage` enum. `data` is the typed DTO.
- The domain throws `AppException(ErrorCode)`. It does not throw `Exception` or `RuntimeException`, and it does not return `null` or a bare status code. `GlobalExceptionHandler` maps it to `ApiResponse<Object>`. The body has no stack trace, SQL text, or secret.

| Failure | HTTP |
|---|---|
| Input shape or a float amount | 400 |
| Missing credentials | 401 |
| Authenticated but not allowed | 403 |
| Required row missing | 404 |
| Duplicate, idempotency clash, or unique violation | 409 |
| Fare, entitlement, hold, or maker-cannot-approve rule | 422 |
| Anything else | 500 |

## Service logging

Every service method logs entry, warning or error branches, and the result with `@Slf4j`. Audit events go to `tblSystemLog` (Flyway `V14__system_log.sql`) through `SystemLogService.log(serviceName, methodName, logLevel, message)`.

## Money

- Store and return VND as `long` or `MoneyVnd`. Distance is `int` metres. A float input fails. It is not rounded.
- Do not round an intermediate amount. The only rounding a task may implement is a step the reviewer has confirmed in an Answer cell, or a step already locked in `docs/database/`.
- Electronic fare does not round to the next 1,000 VND. Cash rounding exists only where `docs/database/README.md` §8 Q6 locks it.
- Single ride fare: Bus 3,000 + 450 VND/km; Metro 8,000 + 850 VND/km. One backend holds this formula.
- A split uses integer arithmetic. When the confirmed rule is largest remainder, follow the four steps under `tblPassAllocationLine` in `docs/database/08-revenue-clearing.md`: floor each share, then give one đồng to each of the largest fractional parts, tie-break by `RouteId`. The line totals equal the ticket price.
- Do not recompute a locked total into a new expected value. Cite 8,595; 18,625; 4,000; or 216,585 + 83,415 = 300,000.

## Null

- Do not return `null` for an amount, a required entity, or a failed calculation.
- A missing optional link is `Optional` or the domain error the spec names.
- A required JSON money field is a number. It is never JSON `null`.
- No row for a required lookup is not-found. An empty collection is an empty list, not `null`.

## Database

- JPA entities in `entity/` use Lombok and map to PostgreSQL tables. Flyway owns every migration under `server/src/main/resources/db/migration/`.
- Load a collection in the query that needs it (`JOIN FETCH` or `@EntityGraph`). Do not query inside a loop over the parent rows.
- A foreign key added in a migration has an index. PostgreSQL does not create that index.
- Money columns are `bigint`. A use case writes the ledger row and the idempotency key in one transaction.

## Clearing formulas

Before coding a formula that splits, nets, deducts, or distributes money, ask the reviewer. Leave the Answer cell in `SPECS.md` empty until they write it. Do not choose a rounding step yourself.

## Documentation timing

Generate `docs/overview/` and `docs/report/` only after the code is implemented and all tests pass (Step 4 Verify). Not at Step 3.

## References

| Item | Source |
|---|---|
| Skill | `.cursor/skills/unipass-backend/SKILL.md` |
| Money types | `docs/database/README.md` §3 |
| DTi remainder | `docs/database/08-revenue-clearing.md` |
| Problem Details | https://www.rfc-editor.org/rfc/rfc9457.html |
