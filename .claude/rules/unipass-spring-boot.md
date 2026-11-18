---
paths:
  - "**/*.{java,kt}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Spring Boot & Backend Conventions

The Java API lives in `server/`. Base package `vn.unipass`, Spring Boot 3.4, Java 21, Maven Wrapper.
Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

## Layered Architecture & Package Layout

One Spring Boot process, one package tree. The top level is the layer. Dependencies point down only: `controller` → `service` → `repository` → `entity`. The three modules (Thu, Đo, Chia & Duyệt) are features inside the layers, not separate trees.

```text
server/src/main/java/vn/unipass/
  controller/                      # HTTP only. Returns ApiResponse<T>
  service/                         # Service interfaces: one method = one business action
    impl/                          # Rules, transaction, ownership check, audit log
    calculator/                    # Pure rules (fare, eligibility, split). No Spring state, no I/O
  repository/                      # Spring Data JPA. Queries only
  entity/                          # JPA entities. Rules that use only their own data
  dto/request/  dto/response/      # Request (Jakarta Validation) and response types, ApiResponse<T>, PageResponse<T>
  mapper/                          # MapStruct. No logic, no repository
  constant/  enums/  util/         # FareConstants, ResponseMessage, domain enums, MoneyUtils
  exception/                       # AppException, ErrorCode, GlobalExceptionHandler
  security/  config/               # Token or session, SecurityConfig, beans
  database/                        # Seeders and DB role callbacks
```

When a layer folder holds more than about five classes, add a sub-package per feature (`auth`, `fare`, `wallet`, `ride`, `route`, `passenger`, `clearing`), as `dto/request/auth` already does. The feature name tells the owner: fare, wallet, ticket, allocation → Thu; route, passenger, ride, fraud → Đo; auth, settlement, statement, approval → Chia & Duyệt. Do not move existing classes unless a plan lists the move.

| Layer | Does | Never does |
|---|---|---|
| `controller` | `@Valid` the body, call one service method, wrap in `ApiResponse` with a `ResponseMessage` | Call a repository. Hold a rule or formula. Return an entity. Carry `@Transactional`. Swallow an exception |
| `service` / `service.impl` | One public method per business action, named by the action. Owns the transaction. Checks the caller owns the resource. Throws `AppException(ErrorCode)`. Maps entity ↔ DTO only through a MapStruct mapper in `mapper/` (mandatory, no exception) | Import a servlet or `ResponseEntity` type. Return an entity. Read another feature's repository. Write `toResponse`, `toXxxResponse`, or a `.builder()` that copies entity fields by hand |
| `service.calculator` | Fare, hold and release, eligibility, DTi split as pure `long` maths. Unit-testable without Spring | Call a repository, log, read the clock directly, or use a float |
| `repository` | Query and save. Name the fetch (`JOIN FETCH`, `@EntityGraph`) | Hold a business rule |
| `entity` | Map one table. Invariants over its own columns | Import a DTO or service. Be serialized to JSON |
| `mapper` | MapStruct (`@Mapper(componentModel = "spring")`). One interface method per entity-to-DTO shape. Several sources go as extra parameters, a lookup map as `@Context`, a code lookup as `@Named`. A value the service computed or looked up (price, `fareVnd`, `formulaDescription`) is a plain parameter the mapper only carries, never computes | Hold logic, call a repository, round or compute money |
| `dto` | Convert and carry data | Hold logic or call a repository |

Cross-feature rules:

- Another feature is reached only through its service interface. The list of calls is `docs/specs/architecture/03-giao-dien-module.md`. No call to its repository or entity.
- No cycle between services. If A needs B and B needs A, split the shared step into a third service or a calculator.
- One formula, one calculator. `FareServiceImpl` and every other caller use it. Next.js never recomputes.
- A method that must keep state after a failure (failed-login counter, audit row) declares `@Transactional(noRollbackFor = AppException.class)` or writes through `REQUIRES_NEW`. `AppException` is a `RuntimeException` and rolls back by default.
- A money write (hold, release, top-up) writes the ledger row, the balance, and the idempotency key in one transaction. A concurrent update is caught through `@Version`: retry a bounded number of times or answer 409.
- A guard test for these rules (for example ArchUnit) is not approved. Ask before adding the library.

Naming: `XxxController`, `XxxService`, `XxxServiceImpl`, `XxxCalculator`, `XxxRepository`, `XxxRequest`, `XxxResponse`, `XxxMapper`.

## API docs (OpenAPI)

Every endpoint is documented in code and exported to `docs/api/`. Write it in English. Follow skill `unipass-api-docs`: `@Tag`, `@Operation`, `@ApiResponses` for business errors, empty `@SecurityRequirements` on public routes, `@Schema` on DTO fields, and a group entry in `OpenApiConfig`.

## Standard Enterprise Response & HTTP Codes

- All controller endpoints return `ApiResponse<T>`:
  - `code`: Must match the standard HTTP status code integer (`HttpStatus.OK.value() = 200`, `400`, `401`, `403`, `404`, `409`, `422`, `500`). No arbitrary numbers (e.g., 1000, 2001).
  - `message`: Managed centrally via the `ResponseMessage` enum (`ResponseMessage.LOGIN_SUCCESS`, `ResponseMessage.FARE_QUOTE_SUCCESS`, etc.).
  - `data`: Typed response DTO payload.
- `ErrorCode`: Each error enum entry defines `HttpStatus httpStatus` and Vietnamese `message`. The error code is `httpStatus.value()`.
- `GlobalExceptionHandler` handles `AppException`, `MethodArgumentNotValidException`, and uncategorized errors, returning uniform `ApiResponse<Object>` with corresponding HTTP status.

## Service Method Logging & Flyway Management

- Every service method MUST have structured logging with `@Slf4j`:
  - Entry log: inputs and action description at `INFO`.
  - Error/Warning log: branch conditions and domain errors at `WARN`/`ERROR`.
  - Exit/Success log: operation result summary.
- Service method operations and critical business actions are persisted into `tblSystemLog` managed through Spring Boot Flyway (`V14__system_log.sql`).
- Use `SystemLogService.log(serviceName, methodName, logLevel, message)` to record system audit logs.

## Environment Configuration (No Hardcoding)

- **NEVER hardcode secrets, durations, or configurations in source code or property fallbacks**.
- Read every setting from the environment. In `application.properties` and `@Value`, use `${ENV_VAR}` with no fallback.
- A new environment variable is added in the same change to `.env.example` (the name, a one-line comment, an empty value when it is a secret, otherwise the non-secret sample) and to the `KEYS` list in `scripts/init-env.mjs`. Do not put a real secret in `.env.example`. Do not edit `.env`. When the API container must see the variable, also pass the name through `docker-compose.yml`.
- `API_BASE_PATH` starts with `/` and has no trailing `/` (for example `/api/v1`).

## Stack & Libraries

- **Lombok**: `@Getter`, `@Setter`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@FieldDefaults(level = AccessLevel.PRIVATE)`
- **MapStruct**: `@Mapper(componentModel = "spring")`, mandatory for every entity-to-DTO conversion. No hand-written `toResponse`/`toXxxResponse` or a `.builder()` copying entity fields in `service`/`service.impl`
- **Security & JWT**: Spring Security 6, Nimbus JOSE (`MACSigner`, `MACVerifier`, `NimbusJwtDecoder`)
- **Database & Migration**: Spring Data JPA, Hibernate, PostgreSQL driver, Flyway migrations under `server/src/main/resources/db/migration/`
- **API Docs**: Springdoc OpenAPI Swagger (`/swagger-ui.html`)

## Code rules

- Constructor injection through Lombok `@RequiredArgsConstructor`. No field `@Autowired`.
- `@Transactional` sits on the `service.impl` method. Reads use `readOnly = true`. A call from the same class does not open a new transaction.
- Money is `long` VND. Distance is `int` metres. A float body is rejected.
- The controller validates the request, calls the service, and returns `ApiResponse<T>`. It does not calculate a fare.
- Paths use plural kebab-case. A controller maps only its resource (`@RequestMapping("/fares")`). The `/api/v1` prefix comes from `API_BASE_PATH` in `.env`, added by `WebConfig`. Never write the prefix in a controller, in `SecurityConfig`, or in `OpenApiConfig`.

## Persistence

- Enums use `@Enumerated(EnumType.STRING)`.
- The identifier type comes from `docs/database/`.
- A repository method that loads a collection names the fetch (`JOIN FETCH` or `@EntityGraph`).
- A replayed payment uses `tblIdempotencyKey` in the same transaction as the wallet write. Uniqueness is a database constraint. Replay returns the stored result. Do not guard with an in-memory map.

## Config

- Do not log a bound secret. Durations carry units (`2s`).
- Money, null, secrets, and errors follow `.cursor/rules/unipass-backend.mdc`.

## Testing & Verification

- Tests live in `server/src/test/java/vn/unipass/`.
- Unit tests test business logic without booting Spring context.
- Slice and integration tests test repositories and controllers.
- JUnit 5. Domain tests are plain JUnit and do not start Spring.
- `@WebMvcTest(ThatController.class)` with `MockMvc` and `@MockitoBean` for the service. `@DataJpaTest` only when `PLAN.md` includes a repository. `@SpringBootTest` only when the spec says the context must boot.
- Command from `server/`: `./mvnw test` on Linux and macOS, `.\mvnw.cmd test` on Windows. Filter to this task's test class.

## Do not add

Testcontainers, OAuth beyond the approved resource server, WebFlux, Redis, Kafka, Spring Batch, Spring Modulith, Liquibase, or a second copy of the fare formula, unless that task's plan lists it and step 2 is approved. Flyway is the only migrator: SQL stays in `server/src/main/resources/db/migration`. Do not also mount those files into Postgres init. Logging is Logback from `spring-boot-starter`, written to stdout.

## References

| Item | Source |
|---|---|
| Boot 3.4 code layout | https://docs.spring.io/spring-boot/3.4/reference/using/structuring-your-code.html |
| Testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
| Transactions | https://docs.spring.io/spring-framework/reference/data-access/transaction.html |
