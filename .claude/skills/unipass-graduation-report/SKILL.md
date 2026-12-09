---
name: unipass-graduation-report
description: The one skill for the UniPass graduation thesis. Reads the repo, writes a thesis section and its UML diagrams, and puts both into the team's Google Doc. The AI writes Mermaid, scripts/mermaid-to-vpp.mjs checks it against Flyway, openapi and Java and draws it in Visual Paradigm CE. Keeps an evidence ledger (Required, Implemented, Verified), stops on CONFLICT, asks the human before every write, and reads the Doc back. Also writes docs/overview pages. Use for any report section, figure, caption list, glossary or overview page (UNI-96).
---

# UniPass graduation report

Replaces `unipass-gen-docs`, `unipass-overview-docs` and `unipass-uc-vpp`. One flow: repo → evidence → Vietnamese section → Mermaid → Visual Paradigm → Google Doc. Reply in Vietnamese. This file and its references stay in English. One owner, one section per turn.

## Rules

1. The local Markdown in `docs/report/doc-sections/` is the source of truth; the Doc only shows it. `docs/overview/` is a reading aid for the lecturer, never a place for a section draft.
2. A fact needs a source (`CLAUDE.md`). Silence is a question. Two sources that disagree are a question: record a CONFLICT and stop on that claim, do not pick one.
3. **The source code at the latest commit is the one authority for what the system does.** `.vibe/UNI-*` files (SPECS, PLAN, TEST) are history: they give the intent and the business reason, never the current behavior, and a result in an old TEST.md proves nothing about today's code. Work from the latest commit of `develop` (fetch first; if HEAD is behind, read the code from `origin/develop`). Who wrote which code, and when, comes from `git log` and `git diff` (step 3), not from a document. The specs in `docs/specs/` and the database docs say what is Required; code and spec that differ are a CONFLICT.
4. **Required, Implemented, Verified are three claims.** Required: an approved SRS, decision, law or Answer cell says it. Implemented: the code at the checked commit does it. Verified: a recorded test result shows it. A sentence uses only the strongest word its evidence earns.
5. Not built means "đã thiết kế, chưa xây dựng", written as Required or Proposed, never Implemented. The AI chatbot agent (tools: fare, route and stop search, journey suggestion) is in this state; see step 9.
6. A number no file gives is never set (response time, users, uptime, accuracy). Ask. A measured number carries tool, data size, machine and date.
7. No write to the Doc until the human has read the dry run and named that exact write. Approval of one section never covers another.
8. **A scenario never stands alone.** Every use case scenario table (section 2.2.3, the one section for use case lists and scenarios) comes with its detail use case diagram, drawn from Mermaid through step 6; the table sits directly below the figure. Each use case, include and extend in the diagram appears in the table as a step or an exception, and each step or exception that names a sub-function appears in the diagram. No diagram, no scenario: ask the human to approve drawing it.
9. **Report language, not code language.** Running text, tables and captions use plain Vietnamese a lecturer can follow: no HTTP status numbers (400, 404, 409), endpoint paths, class, method, table or column names, enum values, permission codes, Jira keys or `Q` numbers. Say the meaning ("từ chối yêu cầu vì dữ liệu không hợp lệ", "báo chưa có quy tắc giá"). Write the way a scientific report states a method: actor, goal, ordered steps, result, exceptions. Check before showing the draft: `grep -nE '[0-9]{3} |/api|`|tbl[A-Z]|Q[0-9]+|UNI-[0-9]+' <draft>` returns nothing outside the reference list.
10. **Every function starts with a human.** The primary actor of every use case is a person who starts it, directly (opens a screen) or indirectly (taps a card or QR at a gate). The scenario's step 1 is that person; actor steps and system answers then alternate (odd steps actor, even steps system). System actors (trip system, payment partner, recommendation service) are secondary. Details and the reason: `software-design-method.md`.
11. **No names of who built what.** Report text, tables and captions never say which team member owns or wrote a module, a function or a diagram. The split of work is written once, at the end, in the sections made for it (`1.2 Thành viên`, `4.x`). While generating, keep the owner only in the ledger.
12. **Overview first, then detail.** For each module, the overview use case diagram comes first (section 2.2.4: system box, actors, one use case per main function group, at most 12; generalization is allowed only here). Every detail diagram then extracts one use case of that overview and breaks it into sub use cases, as in the course-registration tutorial (`software-design-method.md`): the actor links only to the main use case; a sub use case that is always done (a screen the function cannot finish without) is `include` from the main use case; a function the user chooses, or a step that runs only under a condition, is `extend` into its base with a named extension point. **No generalization and no system box in a detail diagram** (user decision 09/12/2026). Draw it with `%% layout: tree`: main use case next to the actor, each child one column to the right, one straight line and one arrow head per relationship. No detail diagram for a module without its overview.
12a. **A scenario follows one real path through the screens, start to end.** The main flow of every scenario table is written from the running app, not from the use case name. Run `scripts/screen-facts.mjs` on the components of the use case and write each step from its output: the menu item the person opens, the screen title, each field with its visible label and the limits it shows, the button by its visible label in quotation marks (“Nạp tiền”), each modal or step title that opens, the message or result screen the system shows, and the button that ends the path. Human steps (odd) are what the person sees and does (open, type, press, scan); system steps (even) say what appears on screen and what the system does in plain words. A path of four steps is a summary, not a scenario: write as many steps as the path has screens and dialogs, usually 8 to 14. Every label quoted must appear in the output of `screen-facts.mjs`; a label the code does not show is a question to the human. Exceptions quote the exact message the screen shows. A use case with no screen says so and keeps its short form (rule 6 of `mermaid-conventions.md`).
13. **Every part of a scenario has its screen.** Each step group of a scenario table that happens on a screen is followed by a figure "Hình x.y. Màn hình <tên màn hình>" taken from the running app, never drawn or invented. The images come from `frontend/e2e/ui-screens.spec.ts` (installed Chrome, local stack, seeded demo data) numbered by `scripts/finalize-screens.mjs` into `docs/report/screens/final/`. A browser run counts as a test run: the gate hook refuses it until the task's browser run is approved, and it never touches a customer or production system. The image is inserted into the Doc by the human: `gdocs.mjs` has no image command and the Docs API takes only a public URL, so the agent uploads and publishes nothing.
14a. **A written section is finished only when** `audit-sections.mjs` passes for it, `gdocs.mjs captions` shows no duplicate label for it, each detail use case has its bold marker line, every `[n]` is linked (`link-citations`), the Doc was read back, and the register and ledger are updated. Do all of it in one run; do not leave a step for "later".
14. **Update what was already generated.** A new rule, a new code commit or a new source never applies only to new sections. After any of them, run the update pass: `node .cursor/skills/unipass-graduation-report/scripts/audit-sections.mjs --since-ledger`. It lists every earlier draft that breaks a rule (code in text, names, unknown citation, missing use case marker, clashing label) or whose ledger commit is behind the code. Regenerate each listed section from the ledger and the current code, show the human the dry run, and send the replacement. `gdocs.mjs` only appends, so the human deletes the old copy; labels are renumbered in place with `rename-caption`, and a missing use case line is added in place with `mark-use-case`.
15. **Every detail use case starts with a bold marker line.** The first line of each detail use case block is the bold line "● Use case: <name>" (in the draft: `**● Use case: <name>**`), where the name is the overview use case the figure expands. The reader then knows at once which use case the figure and the table belong to.
16. The gate hook of the repository refuses shell commands whose text names test tools (before a task's tests are approved). That is the gate working, not a bug. Create or edit files that mention them with the Write and Edit tools, never with shell heredocs, and do not reword a command only to get past the hook.
17. Never delete a file or commit. The human does, after confirming that exact action.

## Pipeline

| # | Step | Does | Reference |
|---|---|---|---|
| 1 | Preflight | `git fetch`, `git rev-parse --short HEAD`, `git status`; one heading; `node scripts/gdocs.mjs captions` for the numbers really free in the Doc (other members write into it too, so never number from the local register alone). Owner is read only for the ledger, never written in the text | |
| 2 | TOC | `node scripts/gdocs.mjs toc` and `read-section` on the target. Empty? add. Has text? add, never repeat. Heading missing: ask, never create | `gdocs-tool.md` |
| 3 | Code trace and sources | `node .cursor/skills/unipass-graduation-report/scripts/code-trace.mjs <files of the section>`: HEAD, files, author and last commit of each, tests that mention it. Read the code itself at that commit, then `git log -p` or `git diff <commit> HEAD` for what changed. Owner from git history checked against `docs/report/00-phan-cong.md`. Then read the spec and database docs and compare with the code | `evidence-policy.md` |
| 4 | Ledger and conflicts | Record the commit in the ledger. One row per claim in `docs/report/evidence/<section>.md`; each row has source, location, commit, status | `evidence-policy.md` |
| 5 | Draft | `docs/report/doc-sections/<n>.md`, plain Vietnamese, every external rule cited `[n]` (state documents and public sources only, never internal files), what the section must say from the guide | `content-guide.md`, `writing-rules.md` |
| 6 | Diagrams | A scenario table needs its use case diagram (rule 8). Ask first (which figure, where, draw or not). AI writes Mermaid, `mermaid-to-vpp.mjs` checks and renders, look at every PNG, every sequence diagram draws repository and entity as Spring Boot does (`mermaid-conventions.md`: real method names, `builder(...).build()` then the entity's self message `Entity()` then `save`, and every entity lifeline has exactly one `Entity()` self message, placed right after the first arrow into it and before its return, `INSERT/SELECT/UPDATE <Entity>` for JDBC, no `tbl`), steps come from `seq-steps.mjs`, every sequence diagram has `autonumber` and its message numbers equal the numbered steps of the text, write the text from `<name>.describe.md` | `mermaid-conventions.md`, `diagram-catalog.md`, `vpp-recipe.md` |
| 7 | Gates | Four gates below. Show the draft, the ledger summary, open questions | |
| 8 | Write and read back | Write plan with hashes, one confirmation naming every write, `--yes`, `read-section`, then register | `gdocs-policy.md`, `gdocs-tool.md` |
| 8a | Link the citations | After the read-back, run `gdocs.mjs link-citations` (dry run, then `--yes` on the human's word) so each `[n]` is clickable in the online Doc: to the reference's URL, else to the reference list. The API cannot create bookmarks, so a link to one list entry is not possible | `gdocs-tool.md` |
| 8b | Update pass | `audit-sections.mjs --since-ledger` over all drafts; regenerate what it lists (rule 14) | `gdocs-tool.md` |
| 9 | Overview pages | At the end of a code task: `docs/overview/chuong-*/<owner>/` and the readability check | `overview-pages.md`, `templates/overview-page.md` |

### Step 6 in short

Before any Mermaid: write the fact-list in the reply (actors, main-flow steps, each alternative or error flow, each entity, each key), each line with its source. After the render: report `Coverage: n/n actors, s/s main steps, m/m alternative flows` from the PNG. A relationship needs a reason (`vpp-skill.md` "Standards"). The chain also runs Kiên's UML lint (`uc-to-vpp.mjs --lint-only`).


```bash
# write docs/specs/<owner>/uc/mermaid/<id>.mmd, then:
node .cursor/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs docs/specs/<owner>/uc/mermaid --project <name>
```

The chain: Mermaid → spec JSON → check against Flyway migrations, `docs/api/openapi.json`, server Java, requirement codes in `docs/specs/` → describe text → Visual Paradigm CE render (Windows) → `--check-images --final`. It stops at the first error and names the file and line. On Linux add `--check-only`: the source and text are checked, the reply says "chưa render", and the figure is not sent. An ERD is generated from the migrations with `mermaid-to-spec.mjs --scaffold-erd`, never typed. Activity, state, architecture and flow are Mermaid for the human to render and are labelled "chưa kiểm bằng script".

## Arrow format (Visual Paradigm)

Every arrow is drawn whole, the way a person draws UML by hand. `lib/sequence.mjs` is the reference; the use case and class code follow it.

| Element | Line | Head | Text |
|---|---|---|---|
| Sequence call | solid | filled triangle, whole | `n: method(args)` above the line |
| Sequence return | dashed | open arrow, whole | `n: return <what comes back>` |
| Self call | solid loop on the same lifeline | filled triangle | `n: method()` |
| Entity creation | the first arrow into an entity (`builder(...).build()`, a getter, a SQL statement) is followed at once by the entity's self call `Entity()` (for example `Wallet()`), once per entity lifeline | filled triangle | `n: Entity()` |
| Repetition | `loop` frame with a guard (`[mỗi vé trong đơn]`); a choice is `alt` with `else` last; a single optional step is `opt` | | |
| Use case association | solid, no head | | |
| Include | dashed, open head at the included use case | | `<<include>>` |
| Extend | dashed, open head at the base use case | | `<<extend>>`, extension point listed in the base |
| Generalization | solid, hollow triangle at the parent | | overview diagrams and actors only |

- **Never clip a head.** Visual Paradigm cuts the arrow head to the connector's bounding box. A horizontal connector has a box 1 pixel high, so only half the head shows. Every message, include and extend connector is written with `pad: 10` (`connectorXml`); a new connector type must do the same.
- **One head per relationship.** Two relationships never share a line segment into the same use case (the orthogonal router merges them). Detail use case diagrams use `%% layout: tree` (straight lines).
- **Actor names whole.** The exported image starts at the leftmost shape; `lib/sequence.mjs` puts a thin white note above each actor as wide as its caption so a long name is not cut.
- After every render, crop and enlarge two or three arrow heads (call, return, include or extend) and look at them before the figure goes to the Doc.
- The steps under a sequence diagram follow Kiên's section 3.3.3 (tạo kỳ và tính kỳ): one numbered step per message, in order, from `seq-steps.mjs`, placed before the figure.

## Four gates (all pass before step 8)

| Gate | Pass means |
|---|---|
| Source | Every source exists at the pinned commit; `check-readability.mjs` passes on each overview page used; none missing |
| Evidence | Every claim has a source and status; no CONFLICT or MISSING; no sentence stronger than its status; each `[n]` maps to a ledger row and to a state document or public source; no `[n]` points at `docs/`, `.vibe/`, code or the sample thesis |
| Content | Content-guide section G list passes; no code name in running text; no placeholder; none of the AI-writing signs in `writing-rules.md`; every figure passed step 6 |
| Publication | Right heading, dry run shown, hashes match the approval, list and glossary writes named |

A script proves a name exists, a hash matches, a caption is unique. It cannot prove a sentence is right, that a method implements a rule, or that a test covers a case. A named person reads those; the model never marks a claim correct because it found a method with a similar name.

## Status words

`DRAFTED` → `CHECKED` (gates 1 to 3) → `APPROVED` (human named the write, hashes recorded) → `WRITTEN` (API ok) → `WRITTEN_VERIFIED` (read back and equal). Side states `CONFLICT`, `BLOCKED`. Only `WRITTEN_VERIFIED` sets a register row to `đã gửi`.

## Dropped features

Ticket recommendation (gợi ý vé) and its FastAPI service were dropped by the human on 17/11/2026, and fraud alerts (cảnh báo gian lận: the impossible-travel rule, the alert list, the FraudAlert entity) on 18/11/2026. Never write them in the report, and delete them wherever an earlier section mentions them (`gdocs.mjs delete-block`, `delete-table-row`, `replace-text`). Only journey suggestion (gợi ý chuyến đi) stays. This covers every section, Chapter IV (4.1 to 4.5) included: no completion row, no difficulty, no lesson, no future plan about it, and its tables, endpoints and tests are left out of any count in the text. The code may still contain the dropped parts until the team removes them: the report follows the human's decision, and the ledger notes the difference.

## Step 9 detail: the chatbot agent, designed not built

Write it as a design in the AI sections: purpose, the tool list and which backend call each tool makes, the guardrail "the model never writes an amount, every number comes from the backend" (`CLAUDE.md`), the evaluation plan. Behaviors are Required or Proposed. No accuracy figure, screen or "đã kiểm thử" until code and a test log exist. The idea lives in `docs/report/input/ai-chatbot-agent.md`; which LLM and whether data may leave the machine are open questions for the human. Its figures (architecture, tool-call sequence) are drawn as Proposed. When the code exists, rerun steps 3 to 8.

## Done means

Local Markdown exists; every claim is CHECKED or higher with no open conflict; gates passed; the human's confirmation is recorded; the Doc was read back and matches; register, list pages and glossary updated; every figure rendered and looked at (or reported as not rendered); the heading link (`get-url`) is in the reply. If any item is missing, say which. Never say "done" otherwise.

## Files

| Path | What |
|---|---|
| `references/evidence-policy.md` | Which source proves what, ledger, conflict record, Chapter I facts |
| `references/content-guide.md` | What each heading must say |
| `references/writing-rules.md` | Doc outline, where facts come from, writing and citation rules, school layout |
| `references/gdocs-tool.md` | `gdocs.mjs` commands, caption register, list pages, glossary |
| `references/gdocs-policy.md` | Write plan, approval hash, repeat guard, read-back |
| `references/software-design-method.md` | What the agent takes from the two software design tutorials: use case, scenario (human first, actor and system alternate), analysis and test method, and the gaps for UniPass |
| `references/mermaid-conventions.md` | How to write each Mermaid diagram so it converts |
| `references/diagram-catalog.md` | Figures of the reference thesis and their UniPass source and check |
| `references/vpp-skill.md`, `vpp-recipe.md`, `thesis-diagram-template.md` | Former uc-vpp skill (JSON schema, repo checks, standards, image checklist), Visual Paradigm XML recipe, thesis layout and relationship cheat sheet |
| `references/overview-pages.md`, `templates/overview-page.md` | `docs/overview` pages |
| `scripts/mermaid-to-vpp.mjs`, `mermaid-to-spec.mjs` | Mermaid to checked Visual Paradigm |
| `scripts/uc-to-vpp.mjs`, `verify-diagrams.mjs`, `lib/*` (with `lint.mjs`) | Render, UML lint and repo check (from the former skill `unipass-uc-vpp`, with Kiên's 17/11/2026 changes) |
| `scripts/seed-report-data.mjs`, `frontend/e2e/ui-screens.spec.ts`, `scripts/finalize-screens.mjs` | Chapter 4.5 screenshots: seed demo data through the real API, photograph each screen in `docs/report/screens/screens.json` (long screens in parts, never one tall image), then number the figures and write the Doc text so each image file name equals the name in its note (`hinh-4-<k>-<id>[-phan-<p>].png`). The logins come from the e2e helpers, never from the conversation. The human copies the images into the Doc |
| `scripts/screen-facts.mjs` | Lists the buttons, fields, tabs, modals and messages of a screen component with their Vietnamese text, in source order; the scenario steps are written from it |
| `scripts/seq-steps.mjs` | Prints the numbered steps 1..N of a sequence `.mmd`, one per message, and the entity table; the step text then cannot drift from the figure |
| `scripts/audit-sections.mjs` | Update pass: lists every earlier draft that no longer meets the rules or whose ledger is behind the code |
| `scripts/code-trace.mjs` | Who wrote the code of a section, last commit, tests, and `--since <sha>` what changed after the commit a section was written against |
| `scripts/check-readability.mjs` | Readability and evidence check of overview pages |
