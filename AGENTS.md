# UniPass agent instructions

Cursor loads this file for the whole workspace. It is plain markdown. There is no frontmatter.

Reply to the user in the language they are using. The team writes Vietnamese. Procedure files, skills, and rules stay in English.

If this file and `docs/agent/orchestrator.md` disagree on a gate, follow the orchestrator, then fix this file in the same turn so they match again.

## What this product is

UniPass is an account-based fare system for Hanoi public transport: one identity, one active card, a wallet or a period ticket, tap-in and tap-out, then a two-level revenue split (DTi).

The design set is about 91 tables in `docs/database/`. The code set through **20 November 2026** is the P0 list in `docs/database/00-danh-gia-va-pham-vi.md` (about 38 tables). Everything else stays written down and is not migrated.

Demo path that must work: register, buy a period ticket or top up a wallet, tap in and tap out, hold and release a bus fare, split DTi, two people approve the split, suggest a ticket, raise one fraud alert.

Three people own the work. One report, one codebase. On 2026-10-11 the user reassigned the work along the revenue-clearing chain: Collect → Measure → Split and approve. Each person owns one link, one hard core, and one mandatory test.

| Person | Module | Owns | Database docs | SRS folder |
|---|---|---|---|---|
| Tuấn Anh | Collect (Thu) | Fare, wallet, ticket sale, physical-card request, `tblIdempotencyKey`, ticket suggestion (`tblTicketRecommendation`), DTi allocation (`tblPassAllocation`, `tblPassAllocationLine`: split of period tickets by route and by month), Docker Compose | `04`, `05`, `06`, idempotency in `11`, suggestion in `10`, allocation in `08` (`tblPassAllocation*`) | `docs/specs/tuan-anh/` |
| Bảo | Measure (Đo) | Routes and stops, passenger and concession, tap and ride, one fraud rule (`tblFraudAlert`). Also the pen for `docs/report/01-mo-dau.md` and `docs/report/06-ket-luan.md` | `02`, `03`, `07`, fraud in `10` | `docs/specs/bao/` |
| Kiên | Split and approve (Chia & Duyệt) | Login and RBAC, settlement run, single-ride and cash lines, operator statement, two-level approval. Joins the end-to-end demo scenario | `01`, `08` (period, statement, approval) | `docs/specs/kien/` |

Each folder has a `00-module-*.md` overview. Cross-module calls are listed in `docs/specs/architecture/03-giao-dien-module.md`. All three people work in parallel from 09/10; a consumer stubs a provider with the locked figures only.

Full assignment, in Vietnamese: `docs/report/00-phan-cong.md`.

Do not give one person's tables to another person unless the user says so. Tuấn Anh and Kiên still read the shared opening and closing pages and correct only the sentences that belong to them.

## Calendar

Assume the human answers questions the same day. Do not shrink a later week to "save" an unanswered question. If answers are late, say that the 14–20/11 buffer is what gets cut. Do not add tables.

| When | Work | Done when |
|---|---|---|
| 07–08/10 | Agent loop, framework conventions, clean-code rule. No empty app | A Jira task can finish the five gates without a guessed fact |
| 09–15/10 | P0 migration and fare seed. One bus route, one metro route, 8–12 stops with `ZoneCode` | 8,595 VND and cash bus 1 km = 4,000 VND |
| 16–22/10 | Wallet, order, physical card, period ticket activates on first tap | Priority period ticket is 50% of the price |
| 23–29/10 | Hold, release, missed alight, period ticket does not debit, Ring-1 free ride | Metro plus BRT case yields 216,585 and 83,415 |
| 30/10–06/11 | Allocation job, settlement, two approval APIs | Line totals equal the ticket price. The maker cannot approve their own run |
| 07–13/11 | Minimum web, ticket suggestion from ride history, impossible double-tap rule | The demo path runs |
| 14–20/11 | Re-run clearing tests, freeze demo numbers, slides. No new tables | Only demo-blocking defects |

Out of this delivery: EMV, PostGIS, partitioning, treasury payout, an LLM that writes reports, forecast, and a second copy of the same fare formula. Say in the slides: designed, not built.

## Where facts live

| Need | Read |
|---|---|
| Tables, columns, formulas | `docs/database/` and its `README.md` |
| What may be coded | `docs/database/00-danh-gia-va-pham-vi.md` |
| Gate procedure | `docs/agent/orchestrator.md` |
| Thesis pages | `docs/report/` via skill `unipass-graduation-report` |
| Paste-ready function sections | `docs/overview/` via skill `unipass-graduation-report` |
| One Jira task | `.vibe/<jira-key>/` |
| Domain SRS and ADRs | `docs/specs/` |

`docs/database/README.md` marks some lines `[Q#]`. Those are open assumptions. Do not treat them as decided.

A behavior sentence in a spec must cite a database file or an Answer cell the human already filled. Silence is a question. Two documents that disagree are a question. A plausible industry practice is not a source. Never drop, rename or move a table or column on your own: follow the schema change rule in `docs/agent/orchestrator.md` (ask why, offer options that keep the original business function, record the answer in the domain doc, the overview page, `SPECS.md` and `DELIVERY.md`).

## Locked business rules

Money is an integer number of VND. Distance is metres. A float fare is a defect. Constructing `MoneyVnd` or `DistanceMetres` from a float fails. It does not round.

- Single-ride fare = flag fall + distance × price per km. Bus 3,000 + 450. Metro 8,000 + 850.
- Cash: charge the distance through the end of the route, round up to the next 1,000 VND. The clerk presses "single ride", prints a ticket, and there is no tap-out.
- Period ticket: tap-in checks the expiry only. Tap-out is for statistics and DTi. It does not debit the wallet.
- Electronic bus: `FARE_HOLD` on boarding, for the fare through the end of the route. `FARE_RELEASE` returns the surplus on alighting. If the rider never taps out, release is zero and the hold stays.
- Metro PAYG wallet (`STORED_VALUE` without an active pass): entry checks active wallet + minimum balance (8,000 VND flag fall) and opens an `OPEN` ride with no `FARE_HOLD`. Exit charges once via `FARE_CHARGE` for the exact station pair.
- One account has at most one `APP_QR` or `NFC_CARD` in `ACTIVE`.
- Bus fare is free when the boarding stop is inside Ring 1 (`tblStop.ZoneCode`), from 01/07/2026 through 30/06/2027. Tourist buses are excluded.
- Concession `FREE_POOR` exists. Age 60 and above qualifies. The threshold is from 60, not above 60. National ID or a virtual card is enough.
- The virtual-card QR changes every 30 seconds.
- Clearing has two approvers: the operations center, then the department of transport (Sở Giao thông Vận tải, renamed from Sở Xây dựng on 04/11/2026, UNI-73). The maker cannot approve their own run.
- AI may suggest a ticket and raise a fraud alert. AI must not write an amount.

Mandatory figures, do not recompute them into new "expected" values:

| Case | Expected |
|---|---|
| Metro line 2A, station 1 → station 2 | 8,595 VND |
| Metro line 2A, station 1 → station 12 | 18,625 VND |
| Cash bus, 1 km | 4,000 VND |
| Electronic bus, 6 km | hold = fare through the simulated end of the route; release = hold − (3,000 + 450×6); missed alight release = 0 |
| Ticket of 300,000 VND, weights metro 651,200 and bus 250,800 | 216,585 + 83,415 = 300,000 |

If a task touches price, fare, or allocation, the plan includes at least one of: 8,595; bus hold/release; 216,585 + 83,415 = 300,000.

Test owners: Tuấn Anh keeps 8,595 / 18,625 / 4,000 and the allocation cases 216,585 + 83,415, 209,924 + 290,076, and 283,333 / 216,667. Bảo keeps the bus hold/release case. Kiên keeps the settlement cases (maker cannot approve, no submit with an unconfirmed statement) and wires all of them into the end-to-end scenario.

Since 2026-10-26 the clearing work is split in two: Tuấn Anh owns allocation (`UP-CLR-03..05`, `UP-CLR-09..11`), Kiên owns period, statement, and approval (the other `UP-CLR`). They meet at the `PassAllocation` interface.

## Five gates

Use this for every Jira task: migration, API, screen, clearing job, or a request to start coding. In manual mode do one step per turn, then stop. In UniBot auto mode (below) steps 2 to 4 run in one go.

## UniBot (auto mode)

UniBot is the orchestrator agent (`.claude/agents/unibot.md`, skill `unibot`). Call it with `UniBot <jira-key> <task or feature>`. It runs the five steps by itself in the main session and stops only at: step 1 (open questions, then `approve 1`), a critical business question or a confirmed Blocker, a test that still fails after three fix rounds, a library not yet approved, the UI review of a task with screens (step 3a, `approve ui`), and the end of step 4 (`approve 4`). After `approve 1` it advances `approvedThrough` itself and writes an `auto-advance` row in `SESSION.md`; the gate file then carries `"mode": "auto"`. In `"mode": "manual"` (or no mode) every step still waits for its own phrase. UniBot never commits, pushes, or deploys.

Skills: `unipass-analyze-specs`, `unipass-plan`, `unipass-implement`, `unipass-verify`, `unipass-deliver`. They live in `.cursor/skills/` and `.claude/skills/`.

State file `.cursor/agent-gate.json` is not committed:

```json
{
  "task": "JIRA-KEY",
  "vibe": ".vibe/JIRA-KEY",
  "step": 1,
  "approvedThrough": 0,
  "awaitingApproval": false,
  "mode": "auto"
}
```

| When | step | approvedThrough | awaitingApproval | Allowed work |
|---|---|---|---|---|
| Analyzing against the docs | 1 | 0 | false | `SESSION.md` and `SPECS.md` |
| Waiting for answers | 1 | 0 | true | No plan, no code, no guessed answers |
| Writing the plan and test cases | 2 | 1 | false | `PLAN.md` and `TEST.md` only |
| Waiting for the plan | 2 | 1 | true | No code |
| Implementing | 3 | 2 | false | Files in `PLAN.md`, except the test files. No test run |
| Waiting for the UI review (screens only, step 3a) | 3 | 2 | false, plus `"ui": "pending"` | Fix the screens the human names. `npx tsc --noEmit` only. No lint, checks, build, or tests |
| Waiting for a code reading | 3 | 2 | true | No edits, no tests |
| Running generated cases, then unit tests | 4 | 3 | false | Add the test files named in the plan. Fix defects of this task |
| Waiting for the test result | 4 | 3 | true | No stage, no further edits |
| Staging and writing delivery notes | 5 | 4 | false | `git add` of this task, plus the whole `.vibe/<jira-key>/` folder with `DELIVERY.md` |
| Waiting for the human to commit and deploy | 5 | 4 | true | Stop. Do not commit |

Increase `approvedThrough` only after the exact phrase for that step. These do not count: "ok", "continue", "do it", "tiếp tục", "làm đi".

`approve 1` counts only when every Question row in `SPECS.md` has the human's answer in the Answer cell. If they approve while a cell is empty, stay on step 1 and point at the empty rows.

Accepted phrases:

- `approve 1` or `đồng ý bước 1`
- `approve 2` or `đồng ý bước 2`
- `approve 3` or `đồng ý bước 3`
- `approve 4` or `đồng ý bước 4`
- `approve 5` or `đồng ý bước 5`

A task with screens adds `approve ui` or `đồng ý giao diện` at step 3a. It does not raise `approvedThrough`; it sets `"ui": "approved"`.

If the user changes the spec or the approach, update the current step's files, keep `awaitingApproval: true`, and ask again. Do not skip a step.

A hook in `.cursor/hooks/gate-step.mjs` denies code writes before step 2 is approved, test commands before step 3 is approved, `git add` before step 4 is approved, and any `git commit` or `git push`. A missing gate file means no task is open, and the hook allows the call. Do not delete the hook to get past it.

### Open a task

If the user did not give a Jira key, ask and stop. Do not invent a key. The folder name is the key, for example `.vibe/UP-12/`.

```text
.vibe/<jira-key>/
  SESSION.md
  SPECS.md
  PLAN.md
  TEST.md
  DELIVERY.md
  REVIEW.md      (step 4, auto-review)
  REVIEW-2.md    (step 4, auto-review-round2, light score)
```

Create `SESSION.md` at open. Append a lifecycle row at the start and end of every step. Do not delete earlier rows.

`SESSION.md` records: Jira key, title, ISO-8601 open time, status (`analyze`, `awaiting-1`, `plan`, `awaiting-2`, `implement`, `awaiting-3`, `verify`, `awaiting-4`, `deliver`, `awaiting-5`, `done`), who asked, what done means, the lifecycle table, the source-search table, and the references table (name, kind, URL, whether the user was asked, decision).

### Step 1 — Analyze

Read `docs/overview/` for this function first (`unipass-graduation-report`), then the task, the related database files, and the P0 list. Write `SPECS.md`.

- Status `DRAFT` until `approve 1`.
- Behavior: only sentences that cite a path or an Answer cell.
- Out of scope: work this task will not do.
- Data: tables and columns that are read or written. No table outside `docs/database/`.
- Questions: id, docs checked, question, answer. Leave the answer empty until the human writes it. Copy their words. Do not strengthen them.
- References: library, tool, or agent repo, with URL and decision.
- Section 6 Đối chiếu spec starts as `CHƯA CÓ MÃ`. Leave the trace empty.

Do not write `PLAN.md`, `TEST.md`, `DELIVERY.md`, or a design that depends on an empty answer. If the task conflicts with a locked rule, ask which source wins.

List every unanswered question. Stop.

### Step 2 — Plan and test cases

Read the approved spec. If any answer is empty, return to step 1.

`PLAN.md` names, for every function and file, the spec section it comes from. It also names:

- The one framework for this task.
- Each function: name, input, output, errors.
- Files to change, inside that framework's layout.
- The scenario-test file and the unit-test file. Do not create them yet.
- The three `docs/overview/` files for this function. Do not create them yet.
- The exact test command.

`TEST.md` cases are generated from the spec. Columns: id, spec section, kind (`function` or `screen`), input, expected, result. Leave Result empty. If a case needs a number the spec does not contain, add a question and stop. Do not pick the number. Also list Unit behaviors with `unipass-unit-test`: one row per business behavior, each with its oracle and the bug it catches.

Show the plan and the cases. Stop until `approve 2`.

### Step 3 — Implement

Follow `unipass-clean-code` and the one framework skill named in the plan. All work is executed inline in the main session without dividing into sub-agents (the one exception is the step 4 review chain).

Edit only the production files the plan lists. Do not add the test files. Do not run pytest, Maven, Gradle, Vitest, Playwright, or `npm test`. Do not add a P0-excluded table. Do not change a locked formula. **Do not generate docs at Step 3**.

When the diff is done, run `unipass-review`, fill section 6, and show that review. The verdict is `CHƯA CHẠY TEST` or `KHÔNG KHỚP`. Ask whether the code matches the spec, and ask permission to run tests. Stop until `approve 3`.

### Step 3a — UI review (screens only)

When `PLAN.md` lists a file under `frontend/**`: code every screen, run only `npx tsc --noEmit`, set `"ui": "pending"`, and send the human one row per screen (route, role, viewport, states to check). The human runs `npm run dev` and checks. Fix what they ask, rerun only `tsc`, and ask again. After `approve ui` / `đồng ý giao diện` for every screen, run `npm run lint`, `check-i18n.mjs`, `check-design-tokens.mjs`, then `unipass-review`. UniBot auto mode always stops here. A UI change after that comes back to this step, then reruns only `npx eslint` and `npx vitest related --run` on the changed files; the full test run and `npm run build` happen once before `approve 4`. Full procedure: `docs/agent/orchestrator.md` §Step 3a.

### Step 4 — Verify

`approve 3` means the human has read the code and allows the run.

1. Add scenario tests that encode every `TEST.md` row, in that framework's style. Run the plan's command. Fill Result.
2. On failure, fix production code inside the plan and run again. Do not edit the expected value or the spec to force a pass.
3. When those cases pass, add the unit-test file, one test per `TEST.md` Unit behaviors row, following `unipass-unit-test`. Domain unit tests boot no server. Run it and fill the unit-test table.
4. Report both runs. For a task with screens, run `npm run build` in `frontend/` once, after both runs pass.
5. **Generate documentation**: ONLY when all generated test cases and unit tests pass, generate function docs under `docs/overview/` and update thesis reports under `docs/report/`.
6. **Review chain**: `auto-review` writes `REVIEW.md`; if it lists a code defect, UniBot fixes the code and runs the tests again; `auto-review-docs` updates `docs/overview/`, section 6 and `docs/api/`; `auto-review-round2` writes `REVIEW-2.md` with a light score (three criteria, `Đạt` or `Chưa đạt`, `n/3`, does not block `approve 4`).
7. Fill overview chapter 3 and section 6 from those results. Run `unipass-review`. Use `KHỚP SPEC` only when every generated case and the unit-test run passed.

Stop until `approve 4`. Do not `git add`.

### Step 5 — Deliver

Both runs must be pass, and `approve 4` must be recorded.

Stage only this task's business files with `git add` (paths in `PLAN.md`, the tests added at step 4, the `docs/overview/` files named in `PLAN.md`, and the whole task folder `.vibe/<jira-key>/` with `DELIVERY.md`). Never stage `.env`, credentials, `.cursor/agent-gate.json`, or another task's files. Do not `git commit`, `git push`, or deploy. The human commits, pushes, and deploys.

Give the human one line:

```text
<jira-key>: <what the code does>
```

Example: `UP-12: hold the bus fare until the end of the route`

`DELIVERY.md` contains:
1. Task summary (what landed in detail).
2. Exact list of files staged.
3. Commit message (`<jira-key>: <what the code does>`).
4. Deployment and run instructions.
5. Environment variable names with no secret values.
6. The step 4 test results.

Stop until `approve 5`. After `approve 5`, set the session status to `done`, and clear `.cursor/agent-gate.json` (reset to empty).

## Sources and new tools

Before a step, search primary sources: this repo's docs, then the official docs of the tool already approved below.

If the work needs a library, tool, or public agent repository that is not in the approved list, stop and ask. Do not add it, copy it, or treat it as the design. Record the search and the decision in `SESSION.md` and in `SPECS.md`.

Approved on 2026-10-07 as conventions. Do not scaffold an empty app until a task plan says so.

| Item | Source |
|---|---|
| Cursor rules, including this file | https://cursor.com/docs/rules |
| Cursor skills | https://cursor.com/docs/skills |
| Claude Code skills | https://code.claude.com/docs/en/skills |
| Agent Skills spec | https://agentskills.io/specification |
| Next.js Vitest | https://nextjs.org/docs/app/guides/testing/vitest |
| Next.js Playwright | https://nextjs.org/docs/app/guides/testing/playwright |
| Next.js Vitest example | https://github.com/vercel/next.js/tree/canary/examples/with-vitest |
| FastAPI layout | https://fastapi.tiangolo.com/tutorial/bigger-applications/ |
| FastAPI tests | https://fastapi.tiangolo.com/tutorial/testing/ |
| FastAPI async tests | https://fastapi.tiangolo.com/advanced/async-tests/ |
| FastAPI dependency overrides | https://fastapi.tiangolo.com/advanced/testing-dependencies/ |
| Spring Boot tests | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html |
| Spring web slice | https://spring.io/guides/gs/testing-web |
| Dependency Rule | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html |
| Author's GitHub post of that article | https://github.com/unclebob/unclebob.github.io/blob/master/uncle-bob/_posts/2012-08-13-the-clean-architecture.md |
| Ant Design + Next.js App Router | https://ant.design/docs/react/use-with-next |
| Ant Design CSS layers (Tailwind coexistence) | https://ant.design/docs/react/compatible-style |
| Zustand TypeScript | https://zustand.docs.pmnd.rs/guides/typescript |
| Tailwind CSS | https://tailwindcss.com/docs |

Approved on 2026-10-14 for the `frontend/` app stack: Next.js App Router, Ant Design (`antd`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`), Tailwind CSS, Zustand. TypeScript strict with no `any`. See `.cursor/rules/unipass-frontend.mdc`.

Approved on 2026-11-13 for documentation diagrams only: Visual Paradigm Community Edition 17.2, installed locally, driven by its command line (`ImportXML`, `ExportDiagramImage`) through skill `unipass-graduation-report`. Not part of the build.

Do not paste *Clean Code* or *Clean Architecture*, and do not paste GitHub book-note repos. Cite the Dependency Rule. No third-party agent repository is adopted.

## Code shape

Source dependencies point inward.

| Layer | May contain | Must not name |
|---|---|---|
| `service.calculator` | Integer VND, metres, the formula | Next.js, FastAPI, a repository, an HTTP type, a float |
| `service.impl` | One business action from the spec, the transaction, the ownership check | A widget, a servlet type, a SQL string |
| `controller`, `repository` | HTTP binding, queries | A rule or a second copy of the formula |

Next.js shows numbers the API returns. It does not recompute a fare.

One formula has one backend. On 2026-10-08 the team chose Spring Boot for fare, wallet, clearing, and DTi. Do not implement that formula in FastAPI. Next.js is the UI when the spec has a screen. The demo shape is `docs/specs/architecture/02-cong-nghe-va-demo.md`.

Other deadline cuts:

- One service method per business action. No plugin framework. No interface per table.
- A rule that must be tested without Spring or the database goes in a `service.calculator` class: values in, value out, no I/O.
- A class changes for one actor in the spec (passenger, device, clearing officer).
- A function name is the business action (`holdFareUntilEndOfRoute`), not `process` or `handle`.
- A rule that uses one entity's data lives on that entity. DTi, which spans entities, is one calculator called by one service.
- Do not add a ticket product the spec does not name.
- A service throws `AppException(ErrorCode)`. `GlobalExceptionHandler` maps it to HTTP.
- A comment cites the document section for a formula. It does not restate the code.
- Refactors stay inside the plan's file list.

Layouts, used only when the plan creates them:

```text
frontend/     Next.js App Router under src/app. Ant Design + Tailwind + Zustand. No pages/ router.
api/          FastAPI. app/routers, app/schemas, app/dependencies.py, domain/, application/, tests/
server/       Spring Boot 3.4, layered. src/main/java/vn/unipass/{controller,service{,/impl,/calculator},repository,entity,dto,mapper,constant,enums,util,exception,security,config}
```

The Java API is one layered tree: `controller` → `service` / `service.impl` / `service.calculator` → `repository` → `entity`, with `dto`, `mapper`, `constant`, `enums`, `util`, `exception`, `security`, `config` beside them. The three modules are features inside those layers (sub-packages such as `fare`, `wallet`, `ride`, `clearing`), not separate trees. The rule `.cursor/rules/unipass-spring-boot.mdc` is the contract. Base package `vn.unipass` and Boot 3.4 are named in `docs/specs/architecture/02-cong-nghe-va-demo.md`. Use the Maven wrapper the plan names.

Next.js tests: Vitest and Testing Library for synchronous components, colocated `Component.test.tsx`, queries by role. `async` Server Components and screen journeys use Playwright under `frontend/e2e/`. Package script `test` is `vitest run`. `"use client"` only for a browser event. FE coding conventions: skill `unipass-frontend`.

FastAPI tests: pytest from `api/`. HTTP cases use `TestClient`. Domain tests import `domain` only. Async `httpx.AsyncClient` plus `ASGITransport` only when the production function is async. Set `app.dependency_overrides` and reset it to `{}` at the end of the test. Money fields are `int`. A float body is 422, not a coercion.

Spring tests: JUnit 5. Domain tests do not start Spring. Controllers use `@WebMvcTest` and `MockMvc`. Use `@MockitoBean` on Boot 3.4 / Framework 6.2, and `@MockBean` only if the spec locks an older line. `@DataJpaTest` only when the plan has a repository. `@SpringBootTest` only when the spec says the context must boot. Money is `long`.

## Thesis pages

Skill `unipass-graduation-report`. Write Vietnamese. One owner part per turn. Do not write the other two parts in the same turn.

Per-function paste text goes to `docs/overview/` through `unipass-graduation-report`, after that function is coded. Read those pages before starting the function. Before asking the human to confirm the code, run `unipass-review`.

| File | Who |
|---|---|
| `docs/report/00-phan-cong.md` | Already written |
| `docs/report/01-mo-dau.md` | Bảo |
| `docs/report/02-bao.md` | Bảo |
| `docs/report/03-tuan-anh.md` | Tuấn Anh |
| `docs/report/04-kien.md` | Kiên |
| `docs/report/05-kiem-thu.md` | Each person adds their rows |
| `docs/report/06-ket-luan.md` | Bảo |

The page explains what the part does. It links to the database file. It does not copy every column. One sentence, one idea. The first use of a specialist term includes the Vietnamese meaning in that sentence. Numbers come from the docs. Missing numbers go in the question table.

Each owner page has these sections: what this part does, in scope, out of scope, data, main flow, locked rules, open questions, how to test.

Dispute, notification, and report (`09`) and the rest of audit (`11`) are one paragraph in the closing page: designed, not built.

## MCP

Project file: `.cursor/mcp.json`. Cursor also reads a global `~/.cursor/mcp.json`. Keep a server name in only one of those files.

| Server | URL | Header |
|---|---|---|
| `github` | `https://api.githubcopilot.com/mcp/` | `Bearer ${env:GITHUB_PERSONAL_ACCESS_TOKEN}` |
| `atlassian` | `https://mcp.atlassian.com/v2/mcp` | `${env:ATLASSIAN_MCP_AUTHORIZATION}` |

The Atlassian value is the full header. A personal API token is `Basic` plus base64 of `email:api_token`. A service-account key is `Bearer` plus the key. Official docs: https://github.com/github/github-mcp-server and https://github.com/atlassian/atlassian-mcp-server.

Do not write a token into `mcp.json` or into a commit. Do not echo a token back in chat.

## Secrets and git

Never commit `.env`, credentials, or `.cursor/agent-gate.json`. `docs/agent-runs/` is ignored and is not the task log. The task log is `.vibe/`.

The human commits. The agent proposes the message and stages the task files after `approve 4`.

## Skills and rules index

| Kind | Path | Use |
|---|---|---|
| Gate | `.cursor/rules/unipass-orchestrator.mdc` | Always |
| Domain code | `.cursor/rules/unipass-coding.mdc` | `sql`, `java`, `kt`, `ts`, `tsx`, `py` |
| Clean code | `.cursor/rules/unipass-clean-code.mdc` | Those languages except SQL |
| Next.js tests | `.cursor/rules/unipass-nextjs.mdc` | `ts`, `tsx` |
| Frontend stack | `.cursor/rules/unipass-frontend.mdc` + skill `unipass-frontend` | `frontend/**` |
| Frontend i18n | `.cursor/rules/unipass-frontend-i18n.mdc` (`vi` / `en`, default `vi`) | Always |
| Frontend layout and color | skill `unipass-design-system` + `check-design-tokens.mjs` | Every screen under `frontend/**` |
| FastAPI | `.cursor/rules/unipass-fastapi.mdc` | `py` |
| Spring Boot | `.cursor/rules/unipass-spring-boot.mdc` | `java`, `kt` |
| Backend convention | `.cursor/rules/unipass-backend.mdc` and skill `unipass-backend` (entity to DTO only through a MapStruct mapper in `mapper/`, mandatory) | `server/**` Java and SQL |
| Function thesis pages | `.cursor/skills/unipass-graduation-report/` | Read before a function. Write after its code |
| Spec review | `.cursor/skills/unipass-review/` | Before the human confirms step 3 or step 4 |
| Unit tests from behavior | `.cursor/skills/unipass-unit-test/` | Step 2 design, step 4 encode |
| Merge conflicts | `.cursor/skills/unipass-resolve-conflict/` | When a pull or merge leaves conflict markers |
| Use-case diagrams | `.cursor/skills/unipass-graduation-report/` | JSON source → Visual Paradigm `.vpp` + PNG for a module's use cases |
| Same skills | `.claude/skills/` and `.cursor/skills/` | Step skills plus `unipass-graduation-report`, `unipass-review`, `unipass-unit-test`, `unipass-resolve-conflict` |
| Claude entry | `CLAUDE.md` | Short pointer |
| UniBot | `.claude/agents/unibot.md` + skill `unibot` | Same five gates, auto mode |
