---
name: unipass-spring-boot
description: >
  Spring Boot 3.4 conventions for the UniPass Java API: Layered architecture (Controller, Service/Impl, Repository, Entity, DTO, Mapper, Lombok, MapStruct),
  HTTP response codes, centralized ResponseMessage enum, service logging with Flyway, env-based configs, and inline execution.
---

# Spring Boot Conventions

Read `.cursor/rules/unipass-spring-boot.mdc` and follow it. The rule is the contract.
Execution Mode: **Inline execution only** (never divide or spawn sub-agents).

`server/` holds the Java API. Base package `vn.unipass`, Spring Boot 3.4, Java 21, Maven Wrapper.

## Architecture & Code Structure

Follow enterprise layered architecture:
```text
server/src/main/java/vn/unipass/
  config/                          # SecurityConfig, OpenApiConfig, ApplicationInitConfig
  constant/                        # FareConstants, PredefinedRole, ResponseMessage (enum)
  controller/                      # REST Controllers returning ApiResponse<T>
  database/                        # Database setup & Flyway migrations
  dto/                             # Request and Response DTOs
  entity/                          # JPA Entities with Lombok
  enums/                           # Domain enums
  exception/                       # AppException, ErrorCode (HTTP status codes), GlobalExceptionHandler
  mapper/                          # MapStruct mappers
  repository/                      # Spring Data JPA repositories
  security/                        # JwtService, CustomJwtDecoder, SecurityFilter
  service/                         # Service interfaces: one method = one business action
    impl/                          # Rules, transaction, ownership check, @Slf4j and tblSystemLog tracking
    calculator/                    # Pure integer rules (fare, hold/release, eligibility, DTi). No Spring state, no I/O
  util/                            # Utilities (MoneyUtils, SecurityContextService)
```

## Adopted Architectural Conventions

| Component | Standard |
|---|---|
| Architecture | Layered Controller -> Service / ServiceImpl (+ Calculator) -> Repository -> Entity. Down only. Modules are feature sub-packages. See the rule for the layer table |
| Response Envelope | `ApiResponse<T>` with HTTP status code (`code`: 200, 400, 401, 403, 404, 409, 422, 500) |
| Response Message | Centralized `ResponseMessage` enum (e.g. `LOGIN_SUCCESS`, `FARE_QUOTE_SUCCESS`) |
| Exceptions | `AppException(ErrorCode)` mapped by `GlobalExceptionHandler` to uniform `ApiResponse<Object>` |
| Service Logging | Every service method logs via `@Slf4j` and records audit events to `tblSystemLog` managed via Flyway |
| Configuration | Strictly from environment variables (`.env`). No hardcoded secrets or fallbacks. A new variable is added in the same change to `.env.example` and to the `KEYS` list in `scripts/init-env.mjs`. Do not edit `.env` |
| Object Mapping | MapStruct (`@Mapper(componentModel = "spring")`), mandatory for every entity-to-DTO conversion in `service`/`service.impl`. No hand-written `toResponse`/`toXxxResponse` or a `.builder()` copying entity fields. Several sources: add a parameter per source, `@Context` for a lookup map, or a `@Named` method for a code lookup; a value the service looked up or computed (price, `fareVnd`, `formulaDescription`) is a plain parameter, never read by the mapper itself |
| Boilerplate | Lombok (`@Getter`, `@Setter`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@FieldDefaults`) |
| Security | Spring Security 6, Nimbus JOSE JWT (`MACSigner`, `MACVerifier`, `NimbusJwtDecoder`) |
| Database | PostgreSQL, Spring Data JPA, Flyway migrations under `server/src/main/resources/db/migration/` |
| Execution | Inline execution within main session (no subagents) |
| Documentation | Generated strictly AFTER code and tests pass in Step 4 Verify |

## References

| Item | Source |
|---|---|
| Rule | `.cursor/rules/unipass-spring-boot.mdc` |
| Backend Rule | `.cursor/rules/unipass-backend.mdc` |
| Testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
