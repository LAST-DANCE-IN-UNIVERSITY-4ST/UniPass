# Evidence policy

## 1. Which source proves what

Read order is free. Authority depends on the kind of claim. A source never overrules another kind: when two kinds disagree, record a CONFLICT.

| Claim is about | Source that can prove it | What it proves | Never use alone |
|---|---|---|---|
| A law or resolution | The official text in force (decision number, article, date) | The rule was issued | A summary, `docs/overview/` |
| What the business requires | Approved SRS in `docs/specs/`, `docs/database/` decisions, an Answer cell the human filled, `CLAUDE.md` locked rules | Required | The code |
| How data is stored | Flyway migration, then `docs/database/` | Schema as built, schema as designed | Entity class alone |
| What the system does | Code at the latest commit of `develop`: controller, service, calculator, request validation, security config, `application.properties`. Read the body, not the name | Implemented | A method name, an old `.vibe/UNI-*` file |
| What was tested | A test in `server/src/test` that asserts the case at the latest commit, plus a run of it at that commit (test log or `scripts/test-report.mjs`). A test that exists but was not run is written "có kiểm thử tự động, chưa chạy lại" | Verified only with the run | A result in an old `.vibe/UNI-*/TEST.md` |
| How to explain it plainly | `docs/overview/` | Wording and structure only | A fact it does not cite |
| Chapter I and non-functional figures | What the human supplied | Background, approved targets | Anything searched on the web |

`docs/overview/` is a reading aid. Take its sentences and its citations, then check the cited source. If the overview says something no other source says, it is a claim with `MISSING` status.

## 2. Ledger file

One file per section: `docs/report/evidence/<section-slug>.md`. Created at step 4, committed with the section. A table:

| ID | Claim (as in the draft) | Type | Source path and location | Commit | Status |
|---|---|---|---|---|---|
| C-01 | Cash bus fare for 1 km is 4,000 VND | requirement | `CLAUDE.md` locked figures | abc1234 | Required |
| C-02 | The fare is computed in one backend | requirement | `CLAUDE.md` locked rules | abc1234 | Required |
| C-03 | `FareCalculator` returns 8,595 for metro 2A, station 1 to 2 | behavior | `server/.../FareCalculator.java`, `TEST.md` T-xx | abc1234 | Implemented, Verified |
| C-04 | Response time is under 2 seconds | metric | none | | MISSING |

- Type: `law`, `requirement`, `data`, `behavior`, `test`, `metric`, `proposed`.
- Status is one of: `Required`, `Implemented`, `Verified` (a claim may hold two or three, comma-separated), `Proposed`, `CONFLICT`, `MISSING`.
- Commit is `git rev-parse --short HEAD` at step 1. A file hash is optional: add it only for a source that changes often (code, openapi); `git hash-object <file>`. Before step 8 recheck: `git diff --stat <commit> -- <paths>`; a changed source sends its claims back to step 4.
- The ledger is private working material. It is not sent to the Doc.

## 3. Conflict record

Written in the ledger file under a heading `Conflicts`, and shown in the reply:

```text
CLAIM: <the sentence the draft wanted to say>
A (<kind>): <path, location, what it says>
B (<kind>): <path, location, what it says>
TEST: <result, or "none">
STATUS: CONFLICT
ASK: <one question for the person who decides: which one is right, or change the source>
```

The draft keeps the sentence out until the human answers. The answer is recorded where the project records decisions (`docs/database/<domain>.md`, SPECS Answer cell), not only in chat. A conflict between a spec and the code is also a finding for the code's owner.

Example of the kind to look for in UniPass: the bus takes a hold at boarding and releases the surplus on alighting, while the metro pay-as-you-go wallet takes no hold and charges once at exit (`CLAUDE.md`). A sentence that says "the system holds the fare at tap-in" is true for the bus and false for that metro case. Name the mode in the sentence.

## 4. Chapter I and approved figures

Facts only the human can give go in `docs/report/input/` (one file for chapter I facts, one for approved non-functional figures, one for decisions). A row is `topic | value | who gave it | date | approved yes/no`. An empty value means ask. The skill never fills an empty value.

| Kind of figure | May enter the report when |
|---|---|
| Approved requirement | Source and approver are in the row |
| Measured result | Tool, data size, machine and run date are stated, and a log exists |
| Proposed value | The sentence says "đề xuất" and the human approved it |
| No source | Ask |

## 5. Code is the single authority, and it moves

- Old task files (`.vibe/UNI-*/SPECS.md`, `PLAN.md`, `TEST.md`) were edited by later tasks. Use them to understand why, never as proof of the present. A claim whose only source is such a file is `MISSING` until the code at the latest commit shows it.
- Code, SRS, `.vibe/` files and tests are not entries of the thesis reference list. A sentence about what the system does has no `[n]`; its source is the ledger row (path, location, commit). Only state documents and public web pages, articles and papers are references. Where a rule is a legal rule (a fare formula, a free-ride period), cite the state document, not the SRS that copied it.
- Who did what: `code-trace.mjs` prints the author and last commit per file; `git log -p -- <file>` shows the change. Compare the author with `docs/report/00-phan-cong.md`; a mismatch goes to the human, nobody's table moves on its own.
- After the code changes: `code-trace.mjs <files> --since <ledger commit>`. Files that changed send their claims back to step 4. Only then rewrite the section, and recheck the Doc text it replaces.
