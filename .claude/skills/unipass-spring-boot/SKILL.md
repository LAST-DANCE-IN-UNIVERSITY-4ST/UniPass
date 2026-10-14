---
name: unipass-spring-boot
description: >
  Spring Boot 3.4 layout and conventions for the UniPass Java API: hexagonal modules,
  web DTO and mapper, JPA entities, transactions, idempotency, ProblemDetail, and JUnit slices.
  Use when a plan names Spring Boot, or when editing controllers, DTOs, mappers, entities,
  configuration, or transactions under server/. Domain tests do not start Spring.
---

# Spring Boot

Read `.cursor/rules/unipass-spring-boot.mdc` and follow it. The rule is the contract. This skill only says what was taken from the Boot 3 skill pack, and what was left out.

`server/` holds the Java API. Base package `vn.unipass` and Boot 3.4 are already named in `docs/specs/architecture/02-cong-nghe-va-demo.md`. Cite that file. Do not open a Boot 4 tree.

The application already depends on the starters in `server/pom.xml`: web, data-jpa, validation, actuator, Flyway, and the PostgreSQL driver. Do not add another starter until `PLAN.md` lists it and step 2 is approved.

Money, null, secrets, and errors follow skill `unipass-backend`.

## Taken from `spring-boot-skills` (Boot 3 only)

| Skill | What UniPass keeps |
|---|---|
| hexagonal-architecture | Domain has no Spring or JPA. Use cases live in `application/usecase`. Outbound ports live in `application/port`. Module ports live in `api/`. Adapters are `adapter/web` and `adapter/persistence`. |
| rest-api-conventions | Controller, request record, response record, status codes, kebab-case paths. |
| problem-details-rfc9457 | One `ProblemDetail` mapping in `vn.unipass.config`. Domain errors carry no HTTP status. |
| spring-data-jpa | Entity, repository, and mapper stay in the persistence adapter. Enum `STRING`. Fetch a collection in the query that needs it. |
| transactional-patterns | `@Transactional` on the use case. `readOnly = true` for reads. |
| idempotency-patterns | Same-database claim and business write, uniqueness in PostgreSQL, replay the stored result. The table is `tblIdempotencyKey`. |
| configuration-properties | Typed records for a group of settings. No secret defaults. |
| testing-pyramid | Plain JUnit for domain, `@WebMvcTest` plus `@MockitoBean` for controllers, `@DataJpaTest` only with a repository in the plan. |

## Left out

Boot 4 skills. Layered Controller–Service–Repository as the primary cut. A success `ApiResponse` envelope. A use-case interface for every action. Lombok. MapStruct. UUID as the only identifier. `/api/v1` unless the spec says so. Liquibase, Testcontainers, JWT, OAuth, refresh tokens, WebFlux, Redis, Kafka, batch jobs, Modulith, multi-tenancy, OpenAPI code generation, HATEOAS, and Spring AI. Flyway is already chosen: the API applies `server/src/main/resources/db/migration` on startup. Login stays identifier plus password hash until `docs/specs/kien/srs-01-dang-nhap.md` says otherwise.

The source pack is not in this repo. Do not copy a template from it into `server/` over this rule.

## References

| Item | Source |
|---|---|
| Rule | `.cursor/rules/unipass-spring-boot.mdc` |
| Pack | https://github.com/rrezartprebreza/spring-boot-skills |
| Testing | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
| Dockerfile | https://docs.spring.io/spring-boot/3.4/reference/packaging/container-images/dockerfiles.html |
| Web slice | https://spring.io/guides/gs/testing-web |
