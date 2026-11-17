# UniBot — the UniPass orchestrator, five gates

Use this for every Jira task (migration, API, screen, clearing job). Do not write product code until the matching gate is approved. Do not guess a fact the documents do not state.

Sources of truth:

- Database: `docs/database/`
- P0 through 20/11: `docs/database/00-danh-gia-va-pham-vi.md`
- Task lifecycle: `.vibe/<jira-key>/`
- Thesis report: `docs/report/` (skill `unipass-graduation-report`, one owner's part at a time)
- Paste-ready function sections: `docs/overview/` (skill `unipass-graduation-report`)
- Domain SRS: `docs/specs/` (29148 outline, one file per area)

Skills for the gates: `unipass-analyze-specs`, `unipass-plan`, `unipass-implement`, `unipass-verify`, `unipass-deliver`. Before steps 1–3, read overview docs with `unipass-graduation-report` if they already exist. Documentation (`docs/overview/`, `docs/report/`) is strictly generated ONLY AFTER code implementation and all tests pass (at Step 4 Verify). Before asking the human to confirm step 3 or 4, run `unipass-review`.

Execution Mode: **Inline execution only**, with one exception. UniBot runs every step sequentially in the main session. At step 4, after the tests pass and the docs are generated, UniBot calls three review sub-agents one after another: `auto-review`, `auto-review-docs`, `auto-review-round2` (`.claude/agents/`, `.cursor/agents/`). They only read files and write their own review or docs files, never ask the human, never spawn agents; what they need from the human goes into the review file and UniBot asks. Never delegate or split any other work.

Code shape: `unipass-clean-code`, plus the one framework skill the plan names (`unipass-frontend` or `unipass-nextjs`, `unipass-fastapi`, `unipass-spring-boot`). Every web screen also follows `unipass-design-system` for layout and color.

Tests: at step 2, `unipass-plan` writes Generated cases (T-ids) and `unipass-unit-test` designs Unit behaviors (U-ids). At step 4, `unipass-verify` **must** call skill **`unipass-automation-test`** (encode/run T, fill `TEST.md` Result via `scripts/test-report.mjs`), then unit tests when `PLAN.md` requires them, then docs. Do not write `KHỚP SPEC` while any T Result is `Chưa test`, `Lỗi chạy`, or `Không đạt`. Re-run / mid-coding feedback: same skill in `rerun` or `dev` mode. Tests come from the spec's behavior, not from the code's output.

## References

Before every step:

1. Search reputable primary sources (official documentation, and docs already in this repo).
2. If the approach would adopt a library, tool, or public agent repository that this file does not already list as approved, stop and ask the user. Do not add it, copy it, or treat it as the design until they approve.
3. Record the search and the decision in `.vibe/<jira-key>/SESSION.md` and in `SPECS.md`.
4. Read `docs/overview/` for this function with `unipass-graduation-report` before analyzing, planning, or coding it. If an overview sentence and a database sentence disagree, ask. Do not start the step from memory.

Approved for this repo on 2026-10-07 (conventions only; do not scaffold an app until a task plan says so):

| Item | Kind | Source | Decision |
|---|---|---|---|
| Cursor project rules | tool | https://cursor.com/docs/rules | approved |
| Cursor Agent Skills | tool | https://cursor.com/docs/skills | approved |
| Claude Code skills | tool | https://code.claude.com/docs/en/skills | approved |
| Agent Skills specification | tool | https://agentskills.io/specification | approved |
| Next.js App Router, Vitest, Playwright | tool | https://nextjs.org/docs/app/guides/testing/vitest and https://nextjs.org/docs/app/guides/testing/playwright | approved as the UI stack |
| Ant Design + Next.js registry | tool | https://ant.design/docs/react/use-with-next | approved 2026-10-14 for `frontend/` (`antd`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`) |
| `@ant-design/icons` | library | https://ant.design/components/icon | approved 2026-10-27 (UNI-14 Q21) for icons in `frontend/` |
| Tailwind CSS (with Ant Design `@layer`) | tool | https://tailwindcss.com/docs and https://ant.design/docs/react/compatible-style | approved 2026-10-14 for `frontend/` |
| Zustand | tool | https://zustand.docs.pmnd.rs/guides/typescript | approved 2026-10-14 for client state in `frontend/` |
| FastAPI layout and pytest | tool | https://fastapi.tiangolo.com/tutorial/bigger-applications/ and https://fastapi.tiangolo.com/tutorial/testing/ | approved as a Python API stack |
| Spring Boot test slices, JUnit 5 | tool | https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html | approved as a Java API stack |
| `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` (Nimbus JOSE: `NimbusJwtEncoder`, `NimbusJwtDecoder`; `BCryptPasswordEncoder`) | library | https://docs.spring.io/spring-security/reference/servlet/oauth2/ | approved 2026-10-17 for login tokens and password hashing in `server/` (srs-01 UP-IAM-02, UP-IAM-14). Signing key comes from `.env`. BouncyCastle and Argon2 are not approved. Changed 2026-10-22 (UNI-11, srs-01 Q40): users log in with a server-side session, not a JWT. `spring-boot-starter-security` and BCrypt stay. Do not use the resource server for user login |
| `spring-session-jdbc` (Spring Session JDBC, version managed by Spring Boot 3.4) | library | https://docs.spring.io/spring-session/reference/configuration/jdbc.html and the Spring Session page of the Spring Boot 3.4 reference | approved 2026-10-23 (UNI-11, srs-01 Q60) for user sessions. Table name `tblUserSession` (attributes table `tblUserSession_ATTRIBUTES`), schema from the library's PostgreSQL script run by Flyway. Accepted: session ID stored as plain text; revoke reasons go to `tblSystemLog` |
| `pdfmake` 0.3.12 (MIT, exact version, with the `vfs_fonts` Roboto file of the package) | library | https://pdfmake.github.io/docs/0.3/ and https://www.npmjs.com/package/pdfmake | approved 2026-11-06 (UNI-78 Q17) for printing the statement and run reports as PDF in `frontend/`, loaded on click only. No `@types/pdfmake`; a minimal type file lives in `frontend/src/types/`. jsPDF and `@react-pdf/renderer` are not approved |
| `spring-boot-starter-mail` (`JavaMailSender`) | library | https://docs.spring.io/spring-boot/reference/io/email.html | approved 2026-10-17 for the OTP mail adapter in `server/` (srs-01 UP-IAM-16). SMTP settings come from `.env` |
| Mailpit (`axllent/mailpit` Docker image) | tool | https://mailpit.axllent.org/docs/ | approved 2026-10-22 (UNI-11, srs-01 Q26) as the dev SMTP server in `docker-compose.yml`. Pin an exact image version. Bind SMTP 1025 and web UI 8025 to `127.0.0.1` only. `JavaMailSender` sends to it through `spring.mail.*` from `.env` |
| `com.fasterxml.uuid:java-uuid-generator` (JUG) | library | https://github.com/cowtowncoder/java-uuid-generator | approved and withdrawn 2026-10-23 (UNI-13, Q71c): IDs use Hibernate `GenerationType.UUID` (version 4), as in roomie-finder-core. Do not add JUG |
| `leaflet` 1.9.4 (exact, with `@types/leaflet` 1.9.21 as a dev dependency); OpenStreetMap tiles `https://tile.openstreetmap.org/{z}/{x}/{y}.png` | library + external service | https://leafletjs.com/ and https://operations.osmfoundation.org/policies/tiles/ | approved 2026-11-10 (UNI-79 Q16; tile source assumed OpenStreetMap, see SPECS Q16) for the route and ride map in `frontend/`. Plain Leaflet only, no `react-leaflet`. Show "© OpenStreetMap contributors" on the map. Tiles need the browser to reach the internet; heavy use would need another tile source |
| Overpass API (OpenStreetMap) | external service | https://wiki.openstreetmap.org/wiki/Overpass_API | approved 2026-11-10 (UNI-79 Q28) for reading stop coordinates of the routes the user named; used once by hand to build `seed/hanoi-real-network.json`, not called by the app |
| Photon geocoder (`photon.komoot.io`, public demo instance, OpenStreetMap data) | external service | https://github.com/komoot/photon and https://photon.komoot.io | approved 2026-11-16 (UNI-91 Q26: the user chose to type any address or place name for a journey start and end). Called by the Next.js server through its own route `/api/geocode` (changed 2026-11-16: a direct browser call hid failures and sent the passenger's address and IP to Photon), only for a logged-in session, for the address text the passenger types, with a debounce, a result limit, a Hà Nội bounding box and shorter retries for Vietnamese addresses; no key. Fair use only ("reasonable limit", no availability guarantee). Show "© OpenStreetMap contributors". The URL comes from `NEXT_PUBLIC_GEOCODER_URL`; empty turns address search off and the stop list and map still work |
| `spring-boot-starter-data-redis` (Spring Data Redis, Lettuce, version managed by Spring Boot 3.4) | library | https://docs.spring.io/spring-boot/reference/data/nosql.html#data.nosql.redis | approved 2026-11-11 (UNI-81 Q13, B8). Redis is only a pub/sub signal carrying the recipient account id; PostgreSQL stays the source of truth and the outbox is `tblNotification`. Password from `.env`. Tests use a fake `NotificationSignal`, Testcontainers is not approved |
| Redis (`redis:8.8.3-alpine` Docker image) | tool | https://redis.io/docs/ | approved 2026-11-11 (UNI-81 Q13, B8) as a container in `docker-compose.yml`. Exact tag pinned (pushed 2026-10-26). Bind to `127.0.0.1` only, password from `.env` |
| Cloudinary (dịch vụ lưu tệp, gói Free) | external service | https://cloudinary.com/documentation/billing_and_plans | approved 2026-11-12 (UNI-86 Q16) as the file store chosen with `STORAGE_PROVIDER=cloudinary`, which is the default value in `.env.example`, `scripts/init-env.mjs` and `docker-compose.yml` (changed 2026-11-12 on the user's word "default là cloud"); `STORAGE_PROVIDER=supabase` selects Supabase. Every file is stored with delivery type `authenticated` (signed URL). The account owner turns on "Allow delivery of PDF and ZIP files" in Settings > Security. Credentials come from `.env` |
| `com.cloudinary:cloudinary-http5` 2.6.0 (MIT, exact version; with `httpclient5` 5.6.4 and `httpcore5` 5.4.3 set as properties in `server/pom.xml`) | library | https://cloudinary.com/documentation/java_integration and https://central.sonatype.com/artifact/com.cloudinary/cloudinary-http5 | approved 2026-11-12 (UNI-86 Q16) for `server/` (`CloudinaryEvidenceStorage`). Version 2.6.0 checked on Maven Central (released 2026-10-28). Putting Apache HttpClient 5 on the classpath makes `ClientHttpRequestFactories` in `AppConfig` use it for the AI, Gemini and ZaloPay `RestTemplate` beans |
| Dependency Rule | architecture | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html and the author's post at https://github.com/unclebob/unclebob.github.io/blob/master/uncle-bob/_posts/2012-08-13-the-clean-architecture.md | principles only |

Do not copy book text into the repo. Public GitHub summaries and note repos of *Clean Code* and *Clean Architecture* were read and rejected as sources to paste. The author's own architecture post is the citation. No third-party agent repository is adopted.

A fare, hold/release, or DTi formula is implemented in **one** backend. Next.js only displays and collects input. If a task would implement the same formula in both FastAPI and Spring Boot, stop and ask which process owns it.

## Approval gate

State file: `.cursor/agent-gate.json` (not committed).

```json
{
  "task": "JIRA-KEY",
  "vibe": ".vibe/JIRA-KEY",
  "step": 1,
  "approvedThrough": 0,
  "awaitingApproval": false
}
```

A task with screens also carries `"ui": "pending"` or `"ui": "approved"` from step 3a on. The hook does not read it; the skills do.

| When | step | approvedThrough | awaitingApproval | Allowed work |
|---|---|---|---|---|
| Analyzing the task against the docs | 1 | 0 | false | `.vibe/<jira-key>/SESSION.md` and `SPECS.md` |
| Waiting for answers | 1 | 0 | true | No plan, no code, no guessed answers |
| Writing the plan and generating test cases | 2 | 1 | false | `PLAN.md` and `TEST.md` only |
| Waiting for the plan | 2 | 1 | true | No code |
| Implementing | 3 | 2 | false | Production code listed in `PLAN.md`, and section 6 of `SPECS.md`. No test run. Do not generate docs yet |
| Waiting for the UI review (screens only, step 3a) | 3 | 2 | false, plus `"ui": "pending"` | Fix the screens the human names, files in `PLAN.md` only. Run `npx tsc --noEmit` only. No lint, checks, build, or tests |
| Waiting for a code reading | 3 | 2 | true | No edits, no tests |
| Running generated cases, then unit tests & generating docs | 4 | 3 | false | Add test files named in `PLAN.md`, fix defects. After all tests pass, generate function docs (`docs/overview/`), fill overview chapter 3 and section 6 of `SPECS.md` |
| Waiting for the test result | 4 | 3 | true | No stage, no further edits |
| Staging and writing the delivery note | 5 | 4 | false | `git add` of this task's business files, the `docs/overview/` files named in `PLAN.md`, and the whole `.vibe/<jira-key>/` folder with `DELIVERY.md` |
| Waiting for the human to commit and deploy | 5 | 4 | true | Stop. Do not commit |

Increase `approvedThrough` only after the user sends the **exact approval phrase** for that step. Do not self-approve. The one exception is UniBot auto mode below: `approve 1` also covers the moves to steps 2 and 3, and UniBot records each move. "continue", "ok", and "do it" are not enough.

### UniBot auto mode

UniBot is the orchestrator agent (`.claude/agents/unibot.md`, skill `unibot`). Call it with `UniBot <jira-key> <task or feature>`. It runs the five steps by itself in the main session and stops only at: step 1 (open questions, then `approve 1`), a critical business question or a confirmed Blocker, a test that still fails after three fix rounds, a library not yet approved, the UI review of a task with screens (step 3a, `approve ui`), and the end of step 4 (`approve 4`). After `approve 1` it advances `approvedThrough` itself and writes an `auto-advance` row in `SESSION.md`; the gate file then carries `"mode": "auto"`. In `"mode": "manual"` (or no mode) every step still waits for its own phrase. UniBot never commits, pushes, or deploys.

`approve 1` is valid only when every question in `SPECS.md` has the human's answer in the Answer cell. If any cell is empty, stay on step 1 and ask again.

Required phrase (either form):

- `approve 1` or `đồng ý bước 1`
- `approve 2` or `đồng ý bước 2`
- `approve 3` or `đồng ý bước 3`
- `approve 4` or `đồng ý bước 4`
- `approve 5` or `đồng ý bước 5`

A task with screens has one more phrase, `approve ui` or `đồng ý giao diện` (step 3a). It does not raise `approvedThrough`; it only sets `"ui": "approved"` in the gate file.

If the user changes the spec or the approach: update the files of the current step, keep `awaitingApproval: true`, and ask again. Do not skip a step.

Ask the user in the language they are using.

The agent may `git add` on step 5. The agent must not `git commit` or `git push`. The human commits with the message in `DELIVERY.md`.

## Schema change rule (dropping a table or column)

Applies at every step, to every person's tables. A **drop** is any of: removing a table or a column from `docs/database/`, a `V*.sql` migration, an entity or a spec; renaming a column or moving it to another table; leaving a column that the spec or an SRS behavior uses unused or unmapped. Tables that `00-danh-gia-va-pham-vi.md` already leaves out of P0 are decided and do not count.

The agent never drops on its own, and never fills in the reason. When a task, a plan, a diff or a review would drop something, stop, set `awaitingApproval: true`, and ask in the user's language in one table:

| # | Table / column | Owner (`CLAUDE.md`) | Business behavior it serves (doc section, SRS id) | Why drop? (the human answers) | Options | Recommended |
|---|---|---|---|---|---|---|

Options always include: **(A)** keep it as designed; **(B)** keep the column but leave it unused (nullable or default, no migration); **(C)** replace it with something that still gives the original behavior, saying how; **(D)** drop and accept the loss, naming every behavior that stops working. Recommend the option closest to the original business function: A, then B, then C; D only with a reason the human gave. Do not proceed on silence.

After the answer, record it in the same turn, where the team reads it:

1. `SPECS.md`, Questions row, with the human's words in Answer. At step 3 or later, add the row and ask for approval again.
2. The domain doc of the table, `docs/database/<domain>.md`, section "Nhật ký thay đổi thiết kế" (create it at the end if missing): date, Jira key, `table.column`, what changed, why (the human's words), option chosen, options rejected, who decided.
3. The function's overview page, chapter 2, section "Thay đổi so với thiết kế gốc".
4. `DELIVERY.md`, section "Thay đổi thiết kế cần báo team", naming the table's owner so the human can tell them. The agent does not message anyone.

A migration with `drop table`, `drop column` or `rename column` without these records is a Blocker in `unipass-review`.

## Task folder

One Jira issue, one folder. The folder name is the Jira key (`UP-12`). If the user did not give a key, ask before creating the folder. Do not invent a key.

```text
.vibe/<jira-key>/
  SESSION.md     session, task detail, lifecycle
  SPECS.md       step 1, from existing documents, plus questions
  PLAN.md        step 2, functions and files
  TEST.md        step 2 cases from the spec; step 4 fills Result via scripts/test-report.mjs
  DELIVERY.md    step 5 deploy notes for the human
  REVIEW.md      step 4, round 1 review by auto-review
  REVIEW-2.md    step 4, round 2 review and light score by auto-review-round2
```

Append a row to the lifecycle table in `SESSION.md` at the start and end of every step. Do not delete earlier rows.

### SESSION.md

```markdown
# Session

- Jira:
- Title:
- Session: <ISO-8601 time the folder was opened>
- Status: analyze | awaiting-1 | plan | awaiting-2 | implement | awaiting-3 | verify | awaiting-4 | deliver | awaiting-5 | done
- Updated:

## Task

Who asked, what "done" means, and any Jira link or acceptance text the user provided.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
|  | 1 | opened |  |

## Source search

| Query or topic | Source used | Result |
|---|---|---|

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
```

## Step 1 — Analyze

Read the task, then the database docs and the P0 list. Write `SPECS.md` by citing those docs. Where a doc already states the fact, quote the path. Where it is silent or two docs disagree, add a question and leave the answer empty.

Do not propose a design that fills a gap. Do not create `PLAN.md`, `TEST.md`, or `DELIVERY.md`.

### SPECS.md

```markdown
# Spec: <jira key> — <title>

Status: `DRAFT` | `APPROVED`
Database: related domain docs under `docs/database/`
P0: yes / no (if no, stop and ask before any code)

## 1. Behavior

Only sentences that cite a document or a human answer already recorded below.

## 2. Out of scope

Work this task deliberately does not do.

## 3. Data

Tables and columns read or written. Do not invent tables outside `docs/database/`.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 |  |  |  |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|

## 6. Đối chiếu spec

Skill: `unipass-review`. Step 1 sets the verdict to `CHƯA CÓ MÃ` and leaves the trace empty. Do not write Đạt before tests have run.

Kết luận: `CHƯA CÓ MÃ`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | | |
| Logic | | |
| Ca trong TEST.md | Chưa chạy | |
| Unit test | Chưa chạy | |

Ghi chú:
```

Copy a human answer into the Answer cell in their words. Do not strengthen it.

If the task touches a locked formula (hold/release, DTi, one active card, or the three mandatory figures in the P0 doc), cite that section. If the task text conflicts with it, ask which source wins.

A formula that splits, nets, deducts, or distributes money is a Question row even when `docs/database/` already writes it. Paste that formula into the question and leave Answer empty. Do not code it, and do not choose a rounding step, until the reviewer fills the cell. Skill: `unipass-backend`.

Close by listing every unanswered question, then ask for `approve 1` only after they are answered. Stop.

## Step 2 — Plan and test cases

Create `PLAN.md` and `TEST.md` from the approved spec only. Every function, file, and test case names the spec section it comes from. If a case needs a number the spec does not contain, go back to step 1 with a new question. Do not invent the number.

`PLAN.md` contains:

- Framework for this task (Next.js, FastAPI, or Spring Boot). One backend for a formula.
- Functions (name, input, output, errors)
- Files to change, inside the layout in the framework rule
- The scenario-test file and the unit-test file that step 4 will add (not created yet)
- The three `docs/overview/` files for this function (not created until step 4)
- The test command
- If the task touches price, fare, or allocation, include at least one of: 8.595; bus hold/release; 216.585 + 83.415 = 300.000

`TEST.md` also lists the unit behaviors the unit-test file will encode, designed with `unipass-unit-test` from the spec only. Each row cites its oracle and names the bug it catches.

### TEST.md

```markdown
# Tests: <jira key>

Status: `DRAFT` | `APPROVED`

Cases below are generated from the spec. Leave Result empty until step 4; then fill only via `scripts/test-report.mjs` (labels: `Đạt` / `Không đạt` / `Lỗi chạy` / `Chưa test` / `Chờ người chạy`).

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T1 |  |  |  |  |  |  |  |

## Unit behaviors

Designed at step 2 from the spec (`docs/agent/unit-test.md` §3). Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 |  |  |  |  |  |  |

## Unit-test run

Filled at step 4 after the generated cases pass.

| File | Command | Result | Note |
|---|---|---|---|
```

Ask the user to confirm the plan and the cases. Stop until `approve 2`.

## Step 3 — Implement

Follow `unipass-clean-code` and the framework skill named in `PLAN.md`.

Change only production functions and files listed in `PLAN.md`. Do not add tables outside P0. Do not change a formula locked in `SPECS.md`. Do not add the test files yet. Do not run tests. **Do not generate docs at Step 3**.

If `PLAN.md` lists a file under `frontend/**`, do step 3a before any lint, check, or review.

When finished coding (and, for screens, after `approve ui`), run `unipass-review` for static syntax and logic verification against the spec, store the verdict in section 6 of `SPECS.md`, and show that review to the human. The step-3 verdict is `CHƯA CHẠY TEST` unless the code already fails the static reading (`KHÔNG KHỚP`). Ask them to confirm the code matches the spec, and ask permission to run tests. Stop until `approve 3`.

## Step 3a — UI review (screens only)

Applies when `PLAN.md` lists a file under `frontend/**`. The backend part of a mixed task follows step 3 as written. The human sees the screens before the agent spends time and tokens on lint, checks, review, and tests, so a wrong screen is fixed once instead of after every run.

1. Code every screen `PLAN.md` lists. Do not stop screen by screen.
2. Run only `npx tsc --noEmit` in `frontend/`. Fix until it reports no error. Do not run `npm run lint`, `check-i18n.mjs`, `check-design-tokens.mjs`, `next build`, Vitest, or Playwright yet.
3. Set `"ui": "pending"` in `.cursor/agent-gate.json`. Keep `awaitingApproval: false` so screen fixes stay allowed. Add a `ui-review` row to `SESSION.md`.
4. Tell the human, in Vietnamese, that the screens are ready, one row per screen. The human runs `npm run dev` in `frontend/` and checks. The agent does not start the dev server. Ask for `approve ui` / `đồng ý giao diện`, or for the change each screen needs. Stop.

   ```markdown
   | # | Màn | Route | Vai trò / tài khoản | Khung nhìn | Trạng thái cần xem | Duyệt |
   |---|---|---|---|---|---|---|
   | 1 | Đăng nhập | /login | Chưa đăng nhập | Mobile 360–440 px, desktop ≥ 1024 px | Lỗi sai mật khẩu, đang tải | Chờ |
   ```

   Khung nhìn comes from `unipass-responsive-ui`. States are the ones the spec names (data, empty, error, loading).
5. On a change request: edit only `PLAN.md` files, rerun `npx tsc --noEmit`, add a `ui change` row to `SESSION.md` with the human's words, update the table, and ask again. If the request changes a behavior in `SPECS.md` (not only layout or copy), add a Question row and wait for the answer before coding it. A file outside `PLAN.md` needs the human's consent and a `PLAN.md` line first.
6. `approve ui` counts only when every screen row is approved. Then set `"ui": "approved"`, add a `SESSION.md` row, and finish step 3: `npm run lint`, `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs`, `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs`, fix what they report, then `unipass-review`. `tsc` already passed in item 2; rerun it only if the code changed since.

UniBot auto mode always stops at item 4, even after `approve 1`.

A UI change asked after `approve ui`, at step 3 or 4: set `"ui": "pending"`, stop running tests, and repeat items 4 to 6 for the touched screens. After the human approves again, run `npx eslint <changed files>`, and at step 4 `npx vitest related --run <changed files>` (Vitest CLI, https://vitest.dev/guide/cli), not the whole chain. The full `npm test` and `npm run build` run once, before asking for `approve 4`.

## Step 4 — Verify

`approve 3` means the human has read the code and allows verify: **T automation**, then **unit** when the plan has U rows/commands, then docs and review.

1. Add the scenario tests that encode `TEST.md` in the framework's style. Run them. Record each case in the Result column.
2. On failure, fix code inside the plan and run again. Do not change the spec or the expected number to force a pass.
3. When those cases pass, add the unit tests named in `PLAN.md`, one per Unit behaviors row, following `unipass-unit-test`. Run that command. Record the second run in `TEST.md`.
4. Report pass/fail for both runs. For a task with screens, run `npm run build` in `frontend/` once, after both runs pass. A UI change asked at this step goes back to step 3a.
5. **Generate documentation**: ONLY when all generated test cases and unit tests pass, generate this function's documentation pages under `docs/overview/` (following `template.md` layout via `unipass-graduation-report`) and update thesis reports under `docs/report/` if applicable.
6. **Review chain** (sub-agents, in this order, before the final review):
   - `auto-review` reads the task's `SPECS.md`, `PLAN.md`, `TEST.md`, overview and database docs, reviews the code, and writes `.vibe/<jira-key>/REVIEW.md`.
   - If `REVIEW.md` lists a code defect (Blocker or Major marked `Mã`), UniBot, not a sub-agent, fixes the code inside the `PLAN.md` files, runs the tests again and records the results (at most three fix rounds). UniBot asks the human every question under `Câu hỏi cho người`.
   - `auto-review-docs` updates `docs/overview/`, section 6 of `SPECS.md` and `docs/api/` to match the code and `REVIEW.md`. It never edits production code or expected values.
   - `auto-review-round2`, a new sub-agent with a clean context, reviews again and writes `.vibe/<jira-key>/REVIEW-2.md` with a light score: three criteria (round 1 findings handled; code matches spec; docs match code), each `Đạt` or `Chưa đạt`, total `n/3`. The score is for reference and does not block `approve 4`; an open Blocker, Major or CRITICAL question does.
7. Fill chapter 3 and section 6 from those results. Run `unipass-review`. Use `KHỚP SPEC` only when every generated case and the unit-test run passed. Otherwise use `KHÔNG KHỚP`. Show that review, then ask the user to accept the result.

Stop until `approve 4`.

Re-run after delivery or mid-coding feedback: prompt `unipass-automation-test <key>` (`rerun` / `dev`) — same script and labels. Named-function UI auto test (outside a Jira gate): `unipass-automation-test feature <chức năng>` or “Hãy thực hiện auto test cho …” — skill mode **feature**: read code → QA → `docs/testing/TC-*.md` → human `approve tc` → Playwright with `evidenceShot` red rings → fill Result; does not replace step 4 / `KHỚP SPEC`.

## Step 5 — Deliver

Stage only the business files of this task (paths in `PLAN.md`, the tests added at step 4, the `docs/overview/` files named in `PLAN.md`) and the whole task folder `.vibe/<jira-key>/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`), written after `DELIVERY.md`. Do not stage secrets, `.env`, or `.cursor/agent-gate.json`.

Do not commit. Do not push. Do not deploy.

Commit message, one line, given to the human:

```text
<jira-key>: <what the code does>
```

Example: `UP-12: hold the bus fare until the end of the route`

### DELIVERY.md

```markdown
# Delivery: <jira key>

## What landed

## Files to add

## Commit message

`<jira-key>: <what the code does>`

## Human does this

1. Review the staged files.
2. Commit with the message above.
3. Deploy using the steps below.

## Run

Commands from `PLAN.md` for the framework this task used.

## Config

Environment variable names only. No secret values.

## Tests that passed

Paste the step 4 results.

## Thay đổi thiết kế cần báo team

Every dropped, renamed or moved table or column of this task, the owner to tell, and the doc where the reason is recorded (schema change rule). Write "Không có" when there is none.
```

Ask the user to commit and deploy. Stop until `approve 5`. After that phrase, set status to `done`, and clear `.cursor/agent-gate.json` (reset to empty).
