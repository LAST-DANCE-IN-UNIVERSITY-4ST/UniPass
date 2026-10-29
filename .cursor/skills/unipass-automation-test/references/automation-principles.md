# Automation principles (UniPass)

Applies to Spring scenario tests, Vitest screen tests, and Playwright e2e in this repo.

## Architecture

### Backend (Spring)

- **Scenario support class** (`*ScenarioSupport`): boots application, test PostgreSQL, Flyway, shared helpers (`newWallet`, `loginAs`, `send` for MockMvc). One support base per bounded context (`auth`, `fare`, `wallet`, …).
- **Scenario test class** (`*ScenarioTest`): calls **services** or repositories through the public service API; asserts DB state via service return values or controlled JDBC on **this test’s** ids.
- **HTTP scenario class** (`*HttpScenarioTest`): same support base; uses `MockMvc` + session cookie for passenger/staff flows.
- **Assertions live in test methods**, not in support classes (support may expose queries, not `assertThat` business rules).

### Frontend (Vitest)

- **Test file** encodes one or more T-rows for a screen or flow fragment.
- **Support** (`frontend/tests/support/`): `fakeApi.ts` stubs `fetch`; `setup.ts` resets stores and DOM globals after each test.
- Assertions use Testing Library + `expect`; no assertions inside presentational components for test-only hooks.

### Frontend (Playwright)

- **Page Object Model (POM)** when specs grow beyond a single screen:
  - `frontend/e2e/pages/<Name>Page.ts` — locators + actions (no assertions).
  - `frontend/e2e/<feature>.spec.ts` — Arrange/Act/Assert.
- Small suites may inline locators in the spec; refactor to POM when the same selectors appear twice.

## Test data

- Fields that must be unique (email, username, external ids) are generated per test: `UUID`, timestamp suffix, or helper like `passenger+<uuid>@unipass.test`.
- Prefer traceable prefixes: `auto_<T-id>_<shortRandom>@…` so DB rows map to a test name.
- Parallel runs: never reuse the same email or wallet id across tests in the same class unless the row explicitly shares fixture data.
- Scenario tests on PostgreSQL **create** data; they do not truncate production-like shared tables mid-suite. Use isolated ids and read only those rows.

## Naming

### Java (JUnit 5)

| Piece | Rule | Example |
|---|---|---|
| Support | `<Domain>ScenarioSupport` | `AuthScenarioSupport` |
| Service scenarios | `<Feature>ScenarioTest` | `PassengerLoginScenarioTest` |
| HTTP scenarios | `<Feature>HttpScenarioTest` | `FareQuoteHttpScenarioTest` |
| Method | behavior phrase or `t<n>_…` matching T-id | `t3_secondActivationRejected()` |
| DisplayName | `<JIRA> T<n> … (spec refs)` | optional but preferred in gate tasks |

### TypeScript (Vitest)

| Piece | Rule | Example |
|---|---|---|
| File | mirror feature path or `ComponentName.test.tsx` | `LoginForm.test.tsx` |
| `it` / `test` | starts with T-id when encoding TEST.md | `it("T7 passenger login lands on /tickets", …)` |
| describe | component or module name | `describe("LoginForm", …)` |

### TypeScript (Playwright)

| Piece | Rule | Example |
|---|---|---|
| Spec | kebab-case `.spec.ts` under `e2e/` | `passenger-login.spec.ts` |
| Page class | PascalCase + `Page` | `LoginPage.ts` |
| test title | Behavior sentence + T-id (match UI locale in assertions) | `test('T12 wrong password shows error', …)` |

## Assertions

- Every automated test has **at least one** assertion on observable outcome.
- Prefer framework messages that state the business rule:
  - Java: AssertJ `as("…")` or JUnit display name.
  - Vitest: `expect(…, "…")` where supported; clear `it` title otherwise.
  - Playwright: `await expect(locator).…` with web-first waits.
- Assert **status + envelope field** for HTTP (`code`, `message`, `data.status`), not raw HTML error pages in API tests.

## Test independence

- `@BeforeEach` / `beforeEach`: reset fakes, cookies, Zustand store, `vi.clearAllMocks()`.
- No test depends on order of execution or on data left by another test.
- Shared expensive setup (one `@SpringBootTest` context) is fine; **mutable data** is not shared between tests.

## Code quality before deliver

- Remove debug logging added while fixing tests.
- Remove commented-out steps and unused locators.
- Do not delete existing source files without user confirmation.
- Check existing folders before adding duplicate page objects or support classes.

## Reporting (Playwright)

- Test title describes behavior (assertions still use real UI strings from i18n).
- Prefer HTML report from Playwright CLI for local runs; attach screenshot on failure via Playwright defaults.
- Do not attach raw stdout as the only artifact; failures should show assertion message and screenshot.
