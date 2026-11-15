# Review checklist

Read the groups that apply. For each hit, write a finding with `path:line`, the input, and the wrong output. A pattern here is a place to look, not a verdict.

## A. Trace spec

- Build the table: each behavior sentence in `SPECS.md` → code (`path:line`) → `TEST.md` row.
- Code branch with no sentence: extra rule, default value, fallback, silent catch. Ask the human (CRITICAL) or report as Major.
- Sentence with no code: Major. Sentence with no test row: Minor, Major if CRITICAL.
- A number in the code that is not in the spec or `docs/database/`: a magic number. Money constants live in `FareConstants` only.
- The code does more than `PLAN.md` lists (extra file, extra endpoint): Major.

## B. Locked business rules

Check each one that the function touches.

- Fare = flag fall + distance × price per km. Bus 3,000 + 450. Metro 8,000 + 850. Integer maths, multiply before divide only where the locked figure says so. 8,595 and 18,625 must reproduce.
- Cash: distance through the end of the route, rounded up to the next 1,000, no tap-out. Electronic fare is never rounded up. A shared helper that rounds both is a defect.
- Hold on boarding for the fare to the end of the route. Release = hold − actual fare. No tap-out: release 0, hold stays. Release larger than the hold: Blocker.
- Period ticket: tap-in checks expiry only, tap-out never debits the wallet.
- At most one `APP_QR` or `NFC_CARD` in `ACTIVE` per account. Check the create path and the activate path, and the database constraint.
- Ring 1 free ride: boarding stop `ZoneCode`, window 01/07/2026–30/06/2027 inclusive, tourist buses excluded. Check both date ends and the time zone.
- `FREE_POOR`: age ≥ 60 (from 60). Check the birthday boundary and the date source.
- Virtual-card QR rotates every 30 seconds. Time comes from an injected clock, not `now()` inline.
- Clearing: operations center then department of transport (Sở Giao thông Vận tải). The maker cannot approve their own run. Check both approval APIs and the order.
- AI may suggest and alert. Any code path where AI output becomes an amount: Blocker.
- DTi: line totals equal the ticket price. 216,585 + 83,415 = 300,000 for weights 651,200 and 250,800. A remainder rule is applied only after the human confirmed it.

## C. Money

- `float`, `double`, `BigDecimal` with scale, `Math.round`, `/` on a `long` followed by a cast: look for each. Integer division truncates: confirm that is the intended rounding.
- `int` used for VND or for `metres * pricePerKm`: overflow. 450 × metres fits `int` only for short routes. Prefer `long`.
- Negative, zero, or null amount accepted. `MoneyUtils.requireValidVnd` rejects negative but allows 0: check what the spec says for 0.
- Request DTO uses `Long` for amount without `@NotNull` and `@Positive` or `@Min`.
- A response returns a money field as `null`, or as a string.
- Balance after hold below `-OverdraftLimitVnd`. Balance changes without a ledger row.

## D. Layered architecture

Dependencies point down: controller → service → repository → entity. Same layer calls stay inside one feature.

| Layer | Must | Must not |
|---|---|---|
| `controller` | Validate with `@Valid`, call one service method, return `ApiResponse<T>` with a `ResponseMessage`. | Call a repository, hold a rule or a formula, return an entity, carry `@Transactional`, catch and swallow exceptions. |
| `service` (interface) / `service.impl` | Own one business action per public method, named by the action. Own the transaction. Throw `AppException(ErrorCode)`. Map entity ↔ DTO only through a MapStruct mapper in `mapper/`. | Import `HttpServletRequest`, `ResponseEntity`, or a controller type. Return an entity to the controller. Call another module's repository. Write `toResponse`, `toXxxResponse`, or a `.builder()` that copies entity fields by hand. |
| `repository` | Query and persist. Name fetches (`JOIN FETCH`, `@EntityGraph`). | Hold a business rule. Be called from a controller. |
| `entity` | Map one table. Hold rules that use only its own data. | Import a DTO, a service, or a request type. Be serialized to JSON. |
| `dto`, `mapper` | Carry data, convert types. MapStruct (`@Mapper(componentModel = "spring")`) is mandatory for entity-to-DTO conversion. | Hold logic or call a repository. |
| `constant`, `enums`, `util` | Hold shared constants and pure helpers. | Hold state or call a service. |

Also check:

- The fare formula appears once. A second copy in another service, a SQL function, a mapper, or the frontend: Blocker.
- Dùng MapStruct: mọi chuyển đổi entity sang DTO response đi qua một mapper `@Mapper(componentModel = "spring")` trong `mapper/`. Một `toResponse`, `toXxxResponse` viết tay, hay một `.builder()` chép từng trường entity trong `service`/`service.impl`, là **Major**. Không tính: đổi kiểu thuần (`Short` → `intValue()` đơn lẻ không đọc entity), tuần tự hóa JSON (`toJson`, `toState`), một `.builder()` chỉ ghép các DTO đã được mapper ánh xạ sẵn (ví dụ `PayTicketOrderResponse`), hay một trường không lấy từ entity (ví dụ `QrCodeResponse`).
- Cross-module calls (Thu → Đo → Chia) go through the service interface listed in `docs/specs/architecture/03-giao-dien-module.md`, never through the other module's repository or entity.
- No dependency cycle between services. A service that needs a cycle is doing two jobs.
- A pure rule (formula, eligibility, split) sits in a small class that needs no Spring context, so it is tested without a server.
- The method name is the business action (`holdFareUntilEndOfRoute`), not `process` or `handle`. Each function has the one-line comment citing the spec.

## E. Transactions and concurrency

- `@Transactional` on the `service.impl` method, not on the controller or the repository. `readOnly = true` for reads. A call to a `@Transactional` method of the same class does not open a new transaction.
- `AppException` extends `RuntimeException`, so it rolls the transaction back. State that must survive a failure (failed-login counter, an audit row) needs `noRollbackFor` or a separate `REQUIRES_NEW` call. A `save()` before a throw inside one transaction is lost.
- Read-modify-write on a balance: `@Version` exists on `AccountBalance`. Check that an `OptimisticLockingFailureException` is handled with a bounded retry or mapped to 409. A lost update on top-up, hold, or release is a Blocker.
- Ledger row, balance change, and idempotency key in one transaction. A replay returns the stored result. Uniqueness is a database constraint, not an in-memory check.
- Check-then-act without a lock or a unique constraint (`existsBy…` then `save`): race. Needs a constraint as the final guard.
- Two taps within a short time: the second must not hold twice. Check the rule and the test.
- Time-based logic reads an injected clock, uses `OffsetDateTime` with an explicit zone for day boundaries.
- A long call (BCrypt, HTTP, mail) inside an open database transaction holds a connection. Flag it as Minor, Major under load.

## F. Security

- Every non-public route is authenticated. Public routes are only those in `SecurityConfig`. Check that a new route is not covered by an over-wide pattern.
- Ownership: the caller's id comes from the token (`SecurityContextService`), and the path id is checked against it. A wallet or ticket id taken only from the URL is an IDOR: Blocker for money endpoints.
- Role checks: `@PreAuthorize` or equivalent on staff and approval actions. A passenger token must not reach a staff action.
- Passwords are hashed (BCrypt), never logged, never returned. Tokens, keys, connection strings, and OTP codes never appear in code, logs, `tblSystemLog`, or responses.
- Login and OTP: attempt counter persists after a failure, the lock applies, the message does not reveal which part was wrong.
- Logs and `tblSystemLog` contain no password, token, full card number, or national ID. A login identifier in a log line is personal data: Minor.
- CORS is not `*` with credentials in a deployed profile.
- Input: `@Valid` on the body, path ids typed (`UUID`), sizes bounded.

## G. Data

- Table is in the P0 list (`docs/database/00-danh-gia-va-pham-vi.md`). A new table outside P0: Blocker.
- Migration: new Flyway version, never edit an applied one. Foreign key has an index. Money column is `bigint`. A role password is not in the file. Grants for the app role exist.
- Entity matches the table (`ddl-auto=validate`): column names, nullability, enum as `STRING`, `@Version` mapped.
- N+1: a loop that calls a repository, or a lazy collection read in a mapper. Needs a fetch join.
- Pagination on any list that can grow (`PageResponse`).
- Soft facts such as status are enums, not free strings.
- Schema change rule (`docs/agent/orchestrator.md`): any `drop table`, `drop column`, `rename column`, a column moved to another table, or a spec column left unused needs a Question row with the human's reason, the option chosen, an entry in the table's `docs/database/<domain>.md` log, the overview page section and `DELIVERY.md`. Missing any of them: Blocker. Check the owner of the table is named so the team can be told.

## H. Errors and logging

- Failure → HTTP: input 400, unauthenticated 401, forbidden 403, missing 404, duplicate or idempotency clash 409, fare or entitlement or hold or maker-checker rule 422, other 500. Check `ErrorCode` for each branch.
- The body has no stack trace, SQL text, or secret. `GlobalExceptionHandler` covers validation, `AppException`, and the unexpected.
- API docs: every endpoint has `@Operation` and `@Tag`; a public endpoint has an empty `@SecurityRequirements` and matches `SecurityConfig`; each documented 404/409/422 is thrown by the service; DTO fields carry `@Schema`; the new path is in an `OpenApiConfig` group; `docs/api/` matches a fresh export.
- Messages come from `ResponseMessage` and `ErrorCode`, not inline strings.
- Service logs entry, warning or error branch, and result with `@Slf4j`. Audit rows go through `SystemLogService`. A failed audit write must not fail the business action.
- An audit row on every read adds a write per request. Note it as a performance question for the human; do not change the convention in a review.

## I. Tests

- The expected value comes from `SPECS.md` or `TEST.md`, not from running the code. A test whose expected value equals the formula copied into the test proves nothing.
- Each CRITICAL rule has: a normal case, a boundary case (0, 1, exact limit, age 59/60, expiry second), and a failure case (insufficient balance, duplicate, wrong role).
- Retry and double-submit have a test when the function is idempotent.
- Domain tests boot no server. Controller tests use the web slice. A repository test exists only if the plan names a repository.
- No `Thread.sleep`, no real clock, no network, no shared mutable state between tests.
- Every `TEST.md` row has a Result from the plan's command, and the unit-test run table has a command and a result. An empty Result is not a pass.
- A test edited in the same change as the code it checks, with a changed expected number: Blocker until the human explains it.

## J. Business gaps to probe

Look for the case that is plausible in the demo and handled by neither spec nor code.

- Insufficient balance, overdraft limit, hold larger than the balance.
- Missed tap-out, tap-out without tap-in, tap-in twice, tap-out at the wrong stop.
- Card or ticket expired, locked, replaced while a ride is open.
- Concession ends mid-period, age crosses 60 mid-month, virtual card used after its QR expired.
- Ring 1 window edge dates, a route crossing zones, a bus that is not eligible.
- Refund or release after the clearing run was approved.
- Same approver on both levels, approval of an already approved run, rejection and re-run.
- Top-up retried after a timeout, payment confirmed twice.
- Operator, route, or fare changed after the ride started: which fare applies.
- Rounding remainder in the DTi split when the weights do not divide evenly.
