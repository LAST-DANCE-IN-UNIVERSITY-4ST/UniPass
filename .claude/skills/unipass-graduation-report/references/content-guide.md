# Content guide: what each heading must say

`SKILL.md` says how to write and how to send. This file says what goes under each heading, where the facts are, and what form the section takes. Read the entry for the target heading before step 2 of `SKILL.md` section 5. The Doc outline from `toc` wins over the headings below. Never rename or add a heading.

The entries are checklists, not templates to fill blindly. A point with no source file becomes a question to the human (SKILL.md section 3). Write in Vietnamese. This file stays in English.

## A. Patterns taken from the reference thesis

The human gave a finished PTIT thesis ("Hệ thống tuyển dụng thông minh", 2025, 6 chapters, 94 pages) as a model of what a committee at this school accepts. It is a model of structure and depth, not of content. Do not copy its sentences, figures or technology.

Patterns to follow:

1. **Chapter frame.** Each chapter opens with a short list of what it covers and closes with a conclusion that says what was done and what the next chapter uses.
2. **Problem before solution.** The topic section starts from a concrete failure of the current way of working, then states what the system changes. The reader meets the need before the product.
3. **Survey ends in a gap.** Each similar system gets strengths, weaknesses and one figure. A general assessment follows and names the gap. The gap is then answered by two or three differences of the project, each one checkable later in the thesis.
4. **Technology entry = what + role here + one mechanism.** Each technology is explained by what it is, what it does in this system, and one concrete mechanism (for example "key lives 10 minutes in Redis, a second request in that window is rejected"). A bare list of names is not accepted.
5. **Use case = diagram, then one table.** Fields: Tên use case, Mô tả, Tác nhân, Tiền điều kiện, Hậu điều kiện (one short sentence), Luồng sự kiện chính (one numbered step per line, `<br>` between steps), Luồng ngoại lệ (one numbered step per line, a condition line then a response line, numbered by the step that fails). No Luồng xử lý ngầm row: say background work in the text before the table.
6. **Scope per actor, then limits.** Scope is stated per actor and per module, followed by what is out of scope and who owns it.
7. **Entity relations as plain sentences.** "Một X có nhiều Y, mỗi Y thuộc một X" for every relation, then the diagram.
8. **Database section lists every table with one line of purpose**, then the diagram.
9. **Sequence diagram for each main flow**, lifelines in the layer order of the code.
10. **Screens: how to reach it, what appears, what the user can do, figure.** One block per screen, grouped by actor.
11. **Measured results state the method.** Every measured number gives the tool, the data size and the machine. Strengths and weaknesses of a result are explained by a cause.
12. **Limits and future work are paired.** Each limit is concrete and each future direction answers one limit.
13. **Appendix table of links** (repository, design, tests).

14. **Plain words first.** Every domain or code idea is said in plain Vietnamese before its technical name, and a rule is followed by its cited source (SKILL.md section 4, reader rules).
15. **A figure is explained from its source.** The paragraph under a diagram lists exactly what the diagram draws, taken from `verify-diagrams.mjs --describe` (SKILL.md section 4e).

Defects of the reference that must not be copied:

- A chapter conclusion that claims content the chapter does not contain (the Chapter 1 conclusion promises requirements analysis that is not there). A conclusion lists only what the chapter has.
- Version drift between sections (Next.js 14 here, another version elsewhere; "FastAPI worker" and "Spring Boot" described two ways). Take every version from section F once.
- One entity diagram and one ERD for the whole system at a size nobody can read. Split by group.
- Numbered lists that continue the numbering of the previous list (6, 7, 8 after 1 to 5).
- Praise words with no measurement ("khả quan", "vượt xa", "mượt mà").
- A measured time with no method (see pattern 11).
- Table and figure labels that disagree with the list pages.

## B. Front matter

| Heading | Write | Sources | Form |
|---|---|---|---|
| LỜI CẢM ƠN | Thanks to the school, the supervisor, family and friends, one sentence accepting that errors remain, place, date, the member names. Only the human supplies names, the supervisor's title and the date | The human | Prose, about one page. Not a place for project facts |
| MỤC LỤC, DANH MỤC BẢNG BIỂU, DANH MỤC HÌNH ẢNH | One line per entry, label and page. Update the two lists when a table or figure is added (SKILL.md section 4b) | `toc`, the section files | List. Page numbers checked by hand at the end |
| LỜI MỞ ĐẦU | The problem in one paragraph, the aim, the method, a one-line summary of each chapter. No thanks, no excuse about time | Chapter I and the finished chapter conclusions | Prose, one to two pages. Write it last, so the chapter summaries match the final text |
| GIẢI THÍCH THUẬT NGỮ | The Doc's table has four columns: STT, Thuật ngữ, Đầy đủ (the full name), Giải thích (a short description of the term). It is filled section by section: each section adds the abbreviations and domain terms it introduces (`SKILL.md` section 4d). Include only terms used in the body. Technical (RBAC, OTP, API) and domain (DTi, AFC, tap-in, tap-out, kỳ bù trừ, sao kê) terms share the one table in order of first appearance. A term whose meaning no file gives is a question, not a row | `docs/overview/nghiep-vu-cot-loi.md`, `docs/specs/`, `docs/database/`, official documentation, the finished sections | Table rows through `append-rows`. Before the Chương IV conclusion, read the table and the body once to find terms that are still missing |

## C. Chapter I. Tổng quan hệ thống và giới thiệu về các công nghệ sử dụng

Chapter opening: three lines on what the chapter covers (topic, team, tools and technology). Chapter ending: 1.4, see below.

| Heading | Write | Sources | Form | Avoid |
|---|---|---|---|---|
| 1.1.1 Lý do chọn đề tài | The situation on Hanoi public transport that needs one fare account. The concrete failure: several operators, separate tickets, no single revenue split. The date the shared ticket starts. Why the split is the hard part (the parts must add up to the sold price to the đồng) | `docs/overview/nghiep-vu-cot-loi.md`, `docs/report/nghiep-vu-thu-va-do.md`, `docs/database/can-cu-qd-3316.md`, `can-cu-qd-3680.md` | Prose, 3 to 5 paragraphs | A statistic with no source. A claim about passengers' behavior the docs do not state |
| 1.1.2 Mục tiêu làm đề tài | A short list of objectives that can be answered yes or no at the end (for example: one account, one active card; fare by one formula; two-level approval). Each objective points to the chapter that shows it | `CLAUDE.md` locked rules, `docs/database/00-danh-gia-va-pham-vi.md` | Numbered list, one sentence each, then one paragraph on scope | Objectives that nothing in the code answers |
| Phạm vi nghiên cứu (under 1.1, if present) | Who is served (passengers, operator staff, clearing, regulators), which modes (bus with subsidy, metro 2A and 3.1), which functions are built (the P0 list), which are "đã thiết kế, chưa xây dựng" | `00-danh-gia-va-pham-vi.md`, `CLAUDE.md` section "Out of this delivery" | A short in-scope list and a short out-of-scope list | Hiding a limit. "Q#" lines are shown as open points |
| Ý nghĩa thực tiễn (under 1.1, if present) | What changes for each actor if the system is used. Only effects the design produces and the tests show | The finished Chapter II and III | One paragraph per actor group | Social or economic benefit that no file measures |
| 1.2 Thành viên tham gia dự án | Table: name, module, what the person owns (table groups, functions). The work is split by money flow: Thu, Đo, Chia và Duyệt | `CLAUDE.md` owners table, `docs/report/00-phan-cong.md` | Table with caption, one paragraph after | A role or a title the human has not given |
| 1.3.1 Các công cụ | The tools the team works with: Git and GitHub, Jira, Docker Compose, IDE, Swagger, Mailpit, the test tools. For each: what it does in this project | `CLAUDE.md`, `docs/specs/architecture/02-cong-nghe-va-demo.md`, `scripts/README.md` | Short list, 2 to 3 lines each | Tool names without a use in this project |
| 1.3.2 Các công nghệ | Group by layer: backend, frontend, mobile, database and cache, deploy (the ticket suggestion and its AI service were dropped on 17/11/2026: never write them; journey suggestion is plain code, and the AI feature is the chatbot agent, designed not built). For each: version, what it is, role in UniPass, one mechanism, why it was chosen against the alternative. Key choices: one backend owns the fare formula; money as integer VND and distance as integer metres; Flyway migrations with Hibernate `validate`; Redis only carries the notification signal | `CLAUDE.md` Architecture, `docs/specs/architecture/01`, `02`, `adr/` | Prose per layer, one table of "công nghệ, phiên bản, vai trò" with caption. Cite official documentation with `[n]` | A reason not found in an ADR or the docs (ask the human). Versions that differ from section F |
| 1.4 Kết chương | Three short paragraphs: what the problem is, who built what, which choices the next chapter builds on. List only what Chapter I contains. See the existing file `docs/report/doc-sections/1-4-ket-chuong.md` | Chapter I itself | Prose, half a page | Promising content that lives in another chapter |

## D. Chapter II. Phân tích và thiết kế hệ thống

Chapter opening: what is analyzed and designed. Chapter ending: what Chapter III builds from it.

| Heading | Write | Sources | Form | Avoid |
|---|---|---|---|---|
| 2.1.1 Bài toán nghiệp vụ | The business in the order money moves: fare, wallet or ticket, tap-in and tap-out, the split between operators, clearing and approval. State the locked rules as rules. Use the mandatory figures as worked examples, quoted from `CLAUDE.md` | `docs/overview/nghiep-vu-cot-loi.md`, `docs/report/nghiep-vu-thu-va-do.md`, `quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` | Prose with one flow figure for the whole money path | Recomputing a locked figure. Rules from industry habit |
| 2.1.2 Hệ thống tương tự | Pattern 3. For each system the human names: what it does, strengths, weaknesses, figure with caption. Then the gap and how UniPass answers it | The websites the human gives. Open the page, read it, note the access date | One block per system, then "Đánh giá chung" | Facts about a system from memory. A system the human did not name |
| 2.1.3 Đối tượng sử dụng hệ thống | Account types, the table of actors with role code, data scope and main work, one paragraph per group (what it does, what it cannot do, built or designed), the permission model in one paragraph. Model: `docs/report/doc-sections/2-1-3-doi-tuong-su-dung.md` | `docs/database/01-iam-rbac.md`, the role seed in code, `docs/specs/` | Table plus paragraphs | Role names that differ from the code |
| 2.2.1 Phân tích hiện trạng | How the work is done before UniPass and what the system replaces. Each current-state problem is matched to the requirement that answers it | `docs/overview/`, `docs/specs/*/00-*.md` | Prose, optional two-column table "hiện trạng, yêu cầu của hệ thống" | Describing a current process that no doc states |
| 2.2.2 Danh sách tác nhân (Actor) | Table: Tác nhân, Mô tả, Chức năng chính. Add the system actors: gate device, payment partner, the AI recommendation service | `2-1-3`, `docs/specs/architecture/03-giao-dien-module.md` | Table with caption | Different actor names than 2.1.3 |
| 2.2.3 Use case (list and scenarios in one section; the old "Danh sách các use case" and "Mô tả Use case" are merged here, there is no 2.2.5 use case section) | Order inside the section, one block per module: (1) a short lead; (2) the list table, columns STT, Nhóm chức năng, Use case, Tác nhân chính, Trạng thái. No requirement code column: the team's own SRS is not a reference of the thesis, so a code like UP-FARE-01 means nothing to the reader. Status comes from the code at the latest commit: đã xây dựng, đã xây dựng ở máy chủ nhưng chưa có màn hình, đã thiết kế chưa xây dựng. Close with a paragraph that counts each status (model: `docs/report/doc-sections/2-2-3-danh-sach-use-case-thu.md`). The script only appends, so a list written after the detail blocks lands below them: say so and let the human move it up; (3) for each central or built use case: first the bold marker line `**● Use case: <overview name>**`, then one paragraph on what it does and how the diagram reads, then the detail use case diagram (required, Mermaid through `mermaid-to-vpp.mjs`, caption "Hình 2.x. Biểu đồ use case chi tiết …"), and directly below the figure its scenario table, caption "Bảng 2.x. Kịch bản use case …". Pattern 5. Steps are numbered and name what the actor does and what the system answers. An exception line carries the number of the step it branches from. Expected results quote the locked figures or the spec. Cross-module steps follow `03-giao-dien-module.md`. Each include and extend of the diagram is a step or an exception of the table | `docs/specs/<owner>/`, the code at the latest commit (`code-trace.mjs`), `docs/overview/00-muc-luc.md` | A list table, then per use case figure + table. Never a scenario table without its figure above it | A use case with no SRS code; a scenario with steps that code or spec do not support; two use cases with the same wording; a second section for the same use cases |
| 2.2.4 Mô hình hệ thống (Use case model) | Written before the detail diagrams of 2.2.3. One overview use case diagram per module: system box, actors (human first), one use case per main function group named as the actor's verb, at most 12, then a paragraph that says which detail diagram of 2.2.3 expands each use case. The detail diagram extracts that use case. One use case diagram per module (Mermaid flowchart written to the convention, drawn by `mermaid-to-vpp.mjs`), then a paragraph that explains actors, groups and the `<<include>>` and `<<extend>>` links shown. Ask before drawing (SKILL.md section 1), then follow the pipeline of section 4e | Section 2.2.3, `docs/report/diagrams/` | Figure and explanation per module | A diagram with no text; a diagram that shows a use case the table marks as not built without saying so |
| 2.2.5 Ma trận phân quyền chức năng | Rows are functions, columns are roles, a cell says: all, own, own unit, read, none. Mark the sensitive permission and the maker-cannot-approve rule. One note per rule that is not obvious from the grid | `docs/database/01-iam-rbac.md`, permission constants and the seed in code | One table with caption, then a paragraph on the rules | A permission that is not in the code or the database doc |
| 2.2.6 Sơ đồ hoạt động | Notation: initial node, action, decision with a guard on every branch, merge, fork and join, swimlane, final node (`unipass-uc-vpp/reference.md`, "Activity"). One activity diagram for each flow that branches: tap-in and tap-out (bus electronic, bus cash, metro, period ticket), ticket purchase, two-level clearing approval. Swimlanes by actor or module. Then numbered steps in text that follow the diagram | `docs/overview/`, `CLAUDE.md` locked rules, services | Figure and description per flow | A branch that no rule states |
| 2.3.1 Thiết kế kiến trúc hệ thống | A layered figure and one paragraph per layer: clients (web, mobile), the one Spring Boot process with three modules as feature groups calling in-process, the code layers (controller, service, repository, entity, DTO and mapper), the PostgreSQL and Flyway, Redis for the notification signal, Docker Compose services. Say why one backend owns the formula | `CLAUDE.md` Architecture, `docs/specs/architecture/01`, `02`, `03`, `adr/` | Figure with caption and prose. Cross-module call table optional | Naming a component the repo does not have |
| 2.3.2 Thuật toán (công nghệ) | One block per algorithm: purpose, input, steps or formula with every symbol explained, boundary rules, a worked example, where it runs in the code, the spec file that fixes it. Cover: fare formula for bus and metro, cash round-up to 1,000 VND, hold and release, Ring 1 waiver and its dates, period ticket check, DTi allocation by weights, settlement, two-level approval, QR rotation every 30 seconds, journey suggestion (it never writes an amount). Sequence diagrams for tap-in and tap-out, hold and release, DTi sit here | `docs/specs/<owner>/`, `service/calculator`, `docs/database/04`, `05`, `07`, `08`, `10` | Numbered formulas, pseudo-code or flowchart, one sequence figure per flow | A new expected number. A formula written differently from the spec. A rounding step the spec does not name |
| 2.3.3 Biểu đồ tuần tự (design level) | One block per main function of a module group, grouped by module, each block opened by the bold line `**● Use case: <name>**`. Per block: scenario version 3 as numbered steps, one step per message of the diagram (the diagram has `autonumber`, so the message numbers 1..n on the picture equal the step numbers 1..n of the text), each step "Hàm X() của lớp Y được gọi / gọi hàm Z() của lớp W / trả kết quả cho hàm X()" plus one plain clause on what the function does; the return of every call is a step; entity packaging steps only where they matter (the blog packs every attribute class, UniPass keeps the important ones). Then the figure caption, and one table at the end: Hàm, Lớp, Việc làm, Hình. The diagram is Mermaid → `mermaid-to-vpp.mjs`, lifelines in layer order (user, screen, controller, service, repository), every method checked against the Java file, every endpoint against `openapi.json`. At most 15 messages per diagram is the lint limit; a longer function is split in phases, or the warning is named in the reply. Unimportant functions are described in the step text, not drawn. Source of the style: the two software design tutorials in `software-design-method.md` (scenario v.3, design sequence diagram) | the code at the latest commit (`code-trace.mjs`), `docs/api/openapi.json` | Steps + figure + function table per function | A step with a function that does not exist in the code; a diagram that differs from its steps |

Use case table skeleton (2.2.3). Diagram first. Steps use the names of the diagram's use cases; exceptions use its extension points. Plain Vietnamese only, no status numbers, paths or code names. Two columns, label on the left. Inside a cell, `<br>` is a line break (the Doc script turns it into one):

```text
Bảng 2.x. Kịch bản use case <tên>
| Tên use case | |
| Mô tả | one sentence: who does what for which result |
| Tác nhân | main actor, then system actors |
| Tiền điều kiện | states that must hold, one per line |
| Hậu điều kiện | one short sentence, the result the actor sees, e.g. "Nhân viên hoặc hành khách đăng nhập thành công vào hệ thống" |
| Luồng sự kiện chính | one step per line (`<br>`), one action per step, never a paragraph. Step 1 is the actor. Where the actor acts again, steps alternate actor and system. A request-and-reply function (the actor acts once, the system does the rest) lists the system steps one after another, each named after a use case of the diagram |
| Luồng ngoại lệ | one step per line: "3.1. condition", "3.2. Hệ thống response", numbered by the step that fails |
```

## E. Chapters III and IV

| Heading | Write | Sources | Form | Avoid |
|---|---|---|---|---|
| 3.1 Cơ sở dữ liệu | How the schema is organized: the table groups (IAM, organization and network, passenger, fare, wallet, ticket, tap and ride, clearing, AI, audit), how many tables are in the P0 scope out of 91, the design rules (integer money, append-only ledger, the app role cannot rewrite it, Flyway with Hibernate `validate`). One diagram per group, not one for all | `docs/database/README.md`, `00-danh-gia-va-pham-vi.md`, `01` to `11`, `server/src/main/resources/db/migration/` | Prose, a table of groups with table counts, ERD figures with captions, relations as plain sentences | Dropping or renaming a table (schema change rule in `CLAUDE.md`). Tables outside P0 shown as built |
| 3.2 Chi tiết các bảng | One block per P0 table: purpose in one line, then a table of column, type, constraint, meaning. Mark primary and foreign keys. Say which module owns it | The group file in `docs/database/`, the migration, the entity | Heading level 4 uses a, b, c. Caption per table | A column from memory. A meaning the database doc does not give |
| 3.3 Demo giao diện Website | One block per screen, grouped by actor: how to reach it, what appears, what the user can do, screenshot. Vietnamese is the default language. Say which screens exist, and which of them the human has run | `frontend/src/app/`, `docs/overview/chuong-3-*/`, `docs/testing/evidence/` | Figure and 3 to 5 lines per screen | A screenshot the agent did not get from the human. A screen that is not built |
| 3.4.1 Yêu cầu phần cứng - phần mềm | Runtime and tool versions the system needs and the minimum machine. Versions from section F; the machine figures come from the human | `CLAUDE.md`, `docs/deploy/` | Table | A hardware figure nobody measured |
| 3.4.2 Test case | Table: Mã, Chức năng, Đầu vào, Kết quả mong đợi, Kết quả thực, Trạng thái. Expected values come from the spec and the locked figures. A result comes from a recorded run only. Report failures as failures. Performance numbers only if the human measured them: state tool, data size, machine | `.vibe/*/TEST.md`, `docs/testing/`, `node scripts/test-report.mjs` output, unit tests | Table with caption, a summary paragraph with counts | "KHỚP SPEC" or any pass with no recorded result. An expected value written to match the code |
| 3.4.3 Hướng dẫn cài đặt | Prerequisites, then numbered steps with the commands from `CLAUDE.md` (`scripts/unipass.sh start` and the Windows equivalent), ports, how to reach Swagger, Mailpit and the web, how to stop. Name the environment variables, never their values | `CLAUDE.md` Commands, `scripts/README.md`, `docs/deploy/` | Numbered steps, commands in plain text lines | Secrets, `.env` content, a Doc ID |
| 4.1 Thời gian triển khai dự án | A table of phases with dates and who did what, ending at the deadline 20/11/2026. Dates come from the human or Jira; git history may support them | The human, Jira export, `git log` | Table | Invented weeks or percentages |
| 4.2 Mức độ hoàn thành dự án | Table per module and function: đã xây dựng, đã thiết kế chưa xây dựng, chưa chốt, with the reason. Then one paragraph per module saying what works end to end. The out-of-delivery list (EMV, PostGIS, partitioning, treasury payout, LLM-written reports, forecast, dispute, notification and report, the rest of audit) is named here as designed, not built | `docs/overview/00-muc-luc.md`, `CLAUDE.md`, section 2.2.3 tables | Table and prose | A percentage with no count behind it |
| 4.3 Những khó khăn gặp phải và cách giải quyết | Real obstacles and what was done: for example conflicting documents turned into a question, a schema change decided by the human, a reviewer's finding fixed. Two columns: khó khăn, cách giải quyết | `.vibe/*/SESSION.md`, "Nhật ký thay đổi thiết kế" in `docs/database/`, review files in `docs/report/`, the human | Table or short paragraphs | A generic difficulty (time pressure, teamwork) with no event |
| 4.4 Những bài học rút ra sau khi làm dự án | Each lesson ties to a difficulty in 4.3 or to a rule the team adopted (facts need a source, one formula in one backend). Write "nhóm", never "chúng em" or "tôi" | 4.3, `CLAUDE.md` | Short list or paragraphs | Lessons that no event in the project supports |
| 4.5 Kế hoạch phát triển trong tương lai | Pattern 12: each item answers a limit stated in 4.2. Start from the designed-not-built list, then any limit found in tests | 4.2, `00-danh-gia-va-pham-vi.md` | Numbered list, one to two sentences each | A feature that is neither in the docs nor in the limits |
| 4.6 Tài liệu tham khảo | Reference list per SKILL.md section 4b. Only state documents (the decisions and resolutions that `docs/database/can-cu-*.md` and `van-ban-can-cu.md` list at level A) and the public web pages, articles and papers actually used, including the official documentation cited in 1.3.2. No internal file, no `.vibe` file, no sample thesis | The `[n]` markers in the whole thesis | List in three groups, numbered from 1 | An unchecked link. A reference not cited in the text |

Chapter conclusions (1.4 and the closing paragraph of II and III) list only what the chapter contains. Read the finished chapter before writing the conclusion.

## F. Facts that must be identical in every section

Take these from `CLAUDE.md` and do not restate them differently. When one changes, search the whole thesis.

- Backend: Java 21, Spring Boot 3.4, one process, package `vn.unipass`. Database: PostgreSQL 16 with Flyway.
- Web: Next.js 16 App Router, Ant Design 6, Tailwind 4, Zustand, vi and en with vi as the default. Mobile: Expo SDK 58. Run: Docker Compose with postgres, server, mailpit, redis, logview, log-collector.
- Money is integer VND, distance is integer metres, a float fare is a defect.
- The module names Thu (Collect), Đo (Measure), Chia và Duyệt (Clearing) and the owners in `docs/report/00-phan-cong.md`.
- Role codes and permission names exactly as in the code and in the table of 2.1.3.
- Locked figures (SKILL.md section 3). Out-of-delivery items are always "đã thiết kế, chưa xây dựng".
- Date of status: a status table says "tình hình đến ngày …", and the date is the same in every table of the same revision.

## G. A section is ready to show when

1. Every item in its entry above is covered, or listed as an open question in the reply.
2. Each factual sentence maps to a file read in this session.
3. Built and designed-only are separated in the text and in every table.
4. Terms, role codes, versions and figures match section F and the finished sections.
5. Every table and figure has one caption, one explanation in the text, no repeated number in the chapter, a row in the register and a prepared line for the list pages (`SKILL.md` section 4c).
6. The chapter frame holds: opening lists what comes, closing lists what was done.
7. The self-check of `SKILL.md` section 4 is done.
8. Every figure passed `verify-diagrams.mjs` (source check, then `--check-images --final`) and the text under it comes from `--describe` (`SKILL.md` section 4e).
9. No code identifier stands in running text; each external rule, figure and date has a `[n]` that resolves to a state document or a public source. Statements about the team's own system carry no `[n]`.
