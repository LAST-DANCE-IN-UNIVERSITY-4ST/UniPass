---
name: unipass-api-docs
description: Document and export the HTTP API of a UniPass Spring Boot task. Use whenever a task adds or changes a controller, a request or response DTO, an error code, or an endpoint's security. At step 2 list the API doc work in PLAN.md, at step 3 add the OpenAPI annotations, at step 4 after tests pass run scripts/export-openapi.mjs to regenerate docs/api. Never guess an endpoint's auth or error codes.
---

# API docs (Swagger / OpenAPI)

All API documentation is written in **English**: annotations in code, descriptions in `OpenApiConfig`, and the generated `docs/api/`. Module names stay as proper nouns (Thu, Đo, Chia & Duyệt) with an English gloss. Runtime messages (`ResponseMessage`, `ErrorCode`) are not API docs and keep their language.

Every finished API ships with three things: annotations that make `/swagger-ui.html` correct, a group entry in `OpenApiConfig`, and the regenerated `docs/api/`. A task that touches an endpoint is not done until all three match the code.

Springdoc (`springdoc-openapi-starter-webmvc-ui`, already in `server/pom.xml`) reads the controllers at runtime. Nothing new is installed. `server/src/main/java/vn/unipass/config/OpenApiConfig.java` holds the bearer scheme, the shared `ErrorResponse` schema, the module groups, and a customizer that adds 400, 401, 403 and 500 to every operation.

## Step 2 — plan

If the task adds or changes an endpoint, `PLAN.md` lists under "API docs": each endpoint (method, path), its tag, whether it is public, the business error codes it can throw (from `ErrorCode`), the DTOs that need `@Schema`, the group in `OpenApiConfig` it belongs to, and the files `docs/api/<group>.md` and `docs/api/openapi.json`.

Ask in `SPECS.md` (CRITICAL, no guess) when the spec does not say: whether the endpoint is public or needs login, which role may call it, or which failure maps to 404, 409 or 422.

## Step 3 — annotate (production code, files named in the plan)

Controller:

- `@Tag(name = "...", description = "...")` on the class, description starts with the module: `Thu (Collect): ...`, `Đo (Measure): ...`, `Chia & Duyệt (Clearing): ...`. Use an existing tag from `OpenApiConfig` (`Auth`, `Fare`, `Wallet`) or add the new tag there in the same change.
- `@Operation(summary = "...", description = "...")` on every method. Summary is the business action in English. Description says what the call does and names the spec section or `docs/database/` file it comes from. Describe only what the code does today: if a field is accepted but not enforced, say so.
- `@ApiResponses` for each business error the service can throw: 404, 409, 422 and any 400 that is not plain validation. The description is an English sentence ending with the `ErrorCode` name, for example `The login identifier is already used (USER_ALREADY_EXISTS).` Do not repeat 400, 401, 403, 500: the customizer adds them.
- A public endpoint (in `SecurityConfig.PUBLIC_ENDPOINTS`) carries an empty `@SecurityRequirements`. Without it the page shows a lock and a 401 that the code never returns. A protected endpoint carries nothing: bearer is the default.
- `@Parameter(description = "...")` on path and query parameters.

DTO fields: `@Schema(description = "...", example = "...")`, plus `requiredMode = REQUIRED` where `@NotNull` is present. Money fields say "in VND, an integer". Distance fields say "in metres, an integer". Examples come from the spec or locked figures (8,595; 18,625; 4,000), never a real person, token, or password.

```java
@Tag(name = "Fare", description = "Thu (Collect): fare quotes from transport mode and distance")
...
@Operation(summary = "Quote a single-ride fare",
        description = "Fare = flag fall + price per kilometre x distance. Source: docs/database/04-fare-product-catalog.md")
@SecurityRequirements
@ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "..."))
@PostMapping("/quote")
```

The Swagger `ApiResponse` annotation clashes with `vn.unipass.dto.response.ApiResponse`. Use the full name for the annotation.

Also in `OpenApiConfig`: add the new path prefix to the module group (`1-thu`, `2-do`, `3-chia-duyet`). An API outside every group still appears in `0-all` only.

Controllers map only the resource path (`@RequestMapping("/fares")`). The prefix `/api/v1` is not written in any controller: it comes from `API_BASE_PATH` in `.env` (see `WebConfig`). Public paths in `SecurityConfig` and the groups in `OpenApiConfig` add the same prefix at runtime.

Annotations hold no logic and no secret. Do not copy the fare formula into a description beyond the sentence the spec already states.

## Step 4 — generate, check and fix (after tests pass, automatic)

UniBot runs this itself, without waiting for the human. One command starts a temporary server, regenerates `docs/api/`, checks it, and stops the server again:

1. `scripts/unipass.sh docs` (the human types `unipass docs` in a terminal; Ubuntu, WSL or Git Bash). The script loads `.env` into its own process, prints no value from it, builds the current code, uses a free port (from 8090), and leaves any server the human already runs alone. It writes `server/target/unipass-docs.result` with `export=ok|fail`, `check=ok|fail` and `git diff --stat -- docs/api`.
2. Read the result and the diff of `docs/api/`. Every endpoint of this task is present, each has its 200 response with the data fields, and the auth line, request fields and error codes match the code. A missing description means a missing annotation. Springdoc drops the default 200 response when `@ApiResponses` lists only errors, so list `responseCode = "200"` there too.
3. If anything is wrong or missing, fix the annotation or the DTO in the code (never the generated file), then run step 1 again. Repeat until `check=ok` and the diff is right, at most three rounds. After the third round, stop and report what is still wrong.
4. Record the command and result in `TEST.md` → run log, and list `docs/api/*` in `DELIVERY.md`.

If `scripts/unipass.sh docs` cannot run (no Docker, no `.env`, no free port), say so, leave `docs/api/` unchanged, and ask the human to type `unipass docs`. Do not hand-write the generated files, and do not read or print `.env`.

Manual check for the human: `unipass` starts the server in the foreground, then `http://localhost:<port>/swagger-ui.html` shows the groups, tags and locks.

## Step 5 — stage

`docs/api/openapi.json`, `docs/api/<group>.md` (English) and `docs/api/README.md` are business files of the task. `unipass-deliver` stages them when `PLAN.md` lists them.

## Review hooks

`unipass-review` checks: every endpoint has `@Operation`; public vs protected matches `SecurityConfig`; each documented error exists in the service; DTOs carry `@Schema`; `docs/api` matches a fresh export.

## Not decided

Whether Swagger UI stays public in a deployed profile. Today `/swagger-ui/**`, `/v3/api-docs/**` and `/actuator/**` are public in `SecurityConfig`. Ask the human before changing it.

## References

| Item | Source |
|---|---|
| springdoc-openapi | https://springdoc.org/ |
| Swagger annotations | https://github.com/swagger-api/swagger-core/wiki/Swagger-2.X---Annotations |
| OpenAPI 3.0 | https://spec.openapis.org/oas/v3.0.3 |
| Config | `server/src/main/java/vn/unipass/config/OpenApiConfig.java` |
| Process | `docs/agent/orchestrator.md` |
