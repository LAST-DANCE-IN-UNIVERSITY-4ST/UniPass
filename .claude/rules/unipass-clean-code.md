---
paths:
  - "**/*.{py,java,kt,ts,tsx}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Clean code

Apply this only inside files listed in `.vibe/<jira-key>/PLAN.md`. Do not refactor neighboring code in the same edit.

## Dependency Rule

Dependencies point down the layers: controller → service → repository → entity (`.cursor/rules/unipass-spring-boot.mdc`). The fare, hold/release, entitlement, and DTi rules live in `service.calculator` as pure `long` maths. They do not import Next.js, FastAPI, an ORM, a repository, or an HTTP type.

| Layer | May contain | Must not name |
|---|---|---|
| `service.calculator` | Money as integer VND, distance as metres, the formula | A repository, a request object, the system clock, a float |
| `service.impl` | One business action from the spec, the transaction, the ownership check | A servlet type, a UI widget, or a SQL string |
| `controller`, `repository` | HTTP binding, queries | A rule or a second copy of the formula |

Next.js displays numbers the API returns. It does not recompute a fare.

If the plan would place the same formula in both FastAPI and Spring Boot, stop and ask which process owns it.

## Objects

- `MoneyVnd` and `DistanceMetres` are value types. Constructing from a float is a failure, not a round.
- A class changes for one actor in the spec (passenger, device, clearing officer).
- A function does one action at one level of abstraction. The name is the business action (`holdFareUntilEndOfRoute`), not `process` or `handle`.
- Put a rule on the entity when it uses that entity's own data. Use one domain service when the rule spans entities, as DTi does.
- Prefer a small type per ticket product the spec names. Do not add a product the spec does not name.
- Throw `AppException(ErrorCode)`; `GlobalExceptionHandler` maps it to HTTP. Do not return a bare status integer from a service.
- Every function has one comment: the business action and the spec or database path. It does not restate the body.

## Deadline shape

- One service method per business action. No plugin framework, no generic rule engine, no interface per table.
- Put a rule in `service.calculator` when it must be tested without Spring or the database. A calculator takes values in and returns a value; it calls nothing else.
- Boy-scout edits stay inside the plan's file list.

## Tests

- Domain tests construct objects and call the function. They do not boot a server.
- Expected integers come from `SPECS.md` or `TEST.md`. Do not edit them so a run turns green.

## References

Principles, not a paste of the books:

| Item | Source |
|---|---|
| Dependency Rule | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html |
| Author's post (same text he published) | https://github.com/unclebob/unclebob.github.io/blob/master/uncle-bob/_posts/2012-08-13-the-clean-architecture.md |
| Defer the framework decision | https://blog.cleancoder.com/uncle-bob/2016/01/04/ALittleArchitecture.html |
| One reason to change | https://blog.cleancoder.com/uncle-bob/2020/10/18/Solid-Relevance.html |

GitHub book-note repos were not copied.
