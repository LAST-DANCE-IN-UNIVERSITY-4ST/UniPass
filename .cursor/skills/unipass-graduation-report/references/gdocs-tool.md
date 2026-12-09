# Google Doc tool, list pages and glossary

Taken from the former skill unipass-gen-docs (sections 1, 4c, 4d). The orchestrating flow is in SKILL.md.

## 1. Tool: `scripts/gdocs.mjs`

One Node script, same on Ubuntu, macOS and Windows, no package to install. Setup is in `scripts/README.md`, section `gdocs.mjs`. Never write a machine path, a token or a Doc ID into this skill, a plan or a commit. The Doc ID is `GOOGLE_DOCS_REPORT_ID` in `.env`. Do not read or print `.env`.

```
node scripts/gdocs.mjs toc
node scripts/gdocs.mjs get-url --heading "<exact heading>"
node scripts/gdocs.mjs insert-after-heading --heading "<exact heading>" --file <section.md>          # dry run
node scripts/gdocs.mjs insert-after-heading --heading "<exact heading>" --file <section.md> --yes   # writes
node scripts/gdocs.mjs insert-after-heading --heading "DANH MỤC BẢNG BIỂU" --file <lines.txt> --list   # list page lines, section 4c
node scripts/gdocs.mjs captions                                                                              # every Hình/Bảng caption in the Doc with its section; duplicates marked; next free numbers
node scripts/gdocs.mjs rename-caption --from "Hình 2.3. Tên" --to "Hình 2.9. Tên" [--yes]                  # renumber one caption in place (must occur exactly once)
node scripts/gdocs.mjs mark-use-case --before "<first words of a paragraph>" --label "<name>" [--yes]       # add the bold line "● Use case: <name>" in front of that paragraph
node scripts/gdocs.mjs link-citations [--yes]                                                          # make every [n] in the body a link: to the URL of reference n, else to the reference list heading; skips linked markers
node scripts/gdocs.mjs read-section --heading "<exact heading>"                                      # read-only: text and table rows of a section
node scripts/gdocs.mjs append-rows --heading "GIẢI THÍCH THUẬT NGỮ" --file <rows.md> [--yes]         # glossary rows, section 4d
node scripts/gdocs.mjs fit-table --heading "<exact heading>" --widths 7,14,29,50 [--yes]               # column widths in % of the text width, section 4d
```

Rules:
- Never run `--yes` until the human has read the draft and confirmed that exact write. Approval of one section does not cover the next.
- Inserted text is formatted to the school format by the script (Times New Roman 13, line spacing 1.5, captions centered 12 pt with the whole caption line in bold and italics, label and title, table text 12 pt with the first row bold). So write captions exactly as `Bảng x.y. Tên` above a table and `Hình x.y. Tên` below a figure, each on its own paragraph; the script finds them by that pattern: label, number, a period and a space. A sentence that starts "Hình 2.1 cho thấy" is not a caption. Do not pass `--no-format` unless the human asks. `format-section --heading ... [--yes]` applies the same format to text already in a section; it is a dry run until `--yes`, and the same confirmation rule applies.
- Never use a command that replaces the whole document. The script only adds text and never deletes, except `set-cells`, which replaces the named cells of a table on the human's request (section 4d).
- "Not signed in" or a missing key: stop and tell the human the setup step. Do not work around it.
- Tables are supported: a title line "Bảng x.y. ..." above, then a markdown table. The write has two steps; if the second fails, tell the human which empty table to fill or delete.
- The script refuses code fences. A diagram is never drawn without asking: before any figure (sequence, activity, ERD, use case), ask the human which figure, where it goes and whether to draw it. Draw to UML notation. Use case diagrams are PlantUML (`.puml`): actors as stick figures outside a system rectangle, use cases as ellipses inside it, `<<include>>`/`<<extend>>` as dotted arrows with the label; Mermaid has no use case type and draws actors as boxes, so do not use it for them. Sequence and activity diagrams may be Mermaid (`sequenceDiagram`, `flowchart`) or PlantUML. Save the source in its own file under `docs/report/diagrams/` and give the same text in the reply in a code block. The human renders it (PlantUML web editor or VS Code extension; draw.io for Mermaid via Arrange > Insert > Advanced > Mermaid), exports the picture and inserts it by hand. Leave a line "Hình x.y. ..." as the caption below the place in the text and name the target heading. No converter script exists or is needed. Say if the diagram source has not been rendered by you.
- Write the section to `docs/overview/` or `docs/report/` first (the local copy is the source of truth in git), then send that file.


## 4c. List pages (DANH MỤC BẢNG BIỂU and DANH MỤC HÌNH ẢNH)

The script cannot read the text of the Doc, so it cannot tell which lines the lists already hold. A local register does that job.

- Register: `docs/report/doc-sections/danh-muc-bang-hinh.md`, created on first use. Two markdown tables, one for Bảng and one for Hình, with columns: Nhãn, Tên, File mục, Trong Doc (`chưa gửi` or `đã gửi`). It is the source of truth for what was sent and for the rule "a label never repeats within a chapter".
- Collect. After the draft exists (after the draft, step 5 of SKILL.md), list every caption line in it, "Bảng x.y. Tên" and "Hình x.y. Tên", including a figure whose picture the human inserts by hand. Add a row for each with `chưa gửi`. A label already in the register for a different table or figure (human rule): the section that comes later in the Doc takes the next free number in that chapter, and the one already in the register keeps its number. Example: 2.1 exists and a later section also says 2.1, so the later one becomes 2.2; if 2.2 is taken too, 2.3. Fix the caption in the section file and in every sentence of that file that names the old label, then tell the human which numbers changed and that a section already in the Doc keeps the old caption until it is edited by hand (the script only adds text). "Later" is the order of the headings in `toc`, not the order of writing.
- Line format: the caption text exactly as in the section, for example `Bảng 2.3. Danh sách use case của phân hệ Thu`. No page number, because the page is not known when the text is inserted. Never invent one. Say in the reply that page numbers are filled by hand at the end.
- Send files go in the scratchpad directory, not in the repo: one file with the new Bảng lines, one with the new Hình lines, one line per caption. Use the flag `--list`, which makes every line its own paragraph with no caption style and no indent:

```
node scripts/gdocs.mjs insert-after-heading --heading "DANH MỤC BẢNG BIỂU" --file <bang.txt> --list
node scripts/gdocs.mjs insert-after-heading --heading "DANH MỤC HÌNH ẢNH" --file <hinh.txt> --list
```

- Confirm once for the whole turn: show the dry runs of the section and of each list that has new lines, then ask for one confirmation that names every write ("section 2.2.3, 1 bảng vào DANH MỤC BẢNG BIỂU"). Run `--yes` for exactly those writes. After they succeed, set the rows to `đã gửi`.
- Order. The script appends at the end of the list. If a new label sorts before a line already sent (for example Bảng 2.2 after Bảng 2.5), say so in the reply; the human moves the line by hand. The script never moves or deletes.
- A section with no caption has no list step. A section sent before this rule: on the human's request, scan the files in `docs/report/doc-sections/` for captions, fill the register, and send only the missing lines.
- If the Doc has no heading with that name in `toc`, ask the human which heading holds the list. Do not create one.

## 4d. Glossary (GIẢI THÍCH THUẬT NGỮ)

The Doc holds one table under this heading with four columns: STT, Thuật ngữ, Đầy đủ, Giải thích. Giải thích is a short description of the term. Some empty rows may sit at the bottom. Every section adds the terms it introduces.

- Read first. `node scripts/gdocs.mjs read-section --heading "GIẢI THÍCH THUẬT NGỮ"` is read-only and prints the table rows. A term already there is never added again. The last filled STT gives the next number.
- Collect. After the draft exists, list each abbreviation in it: capital-letter abbreviations (API, RBAC, OTP, JPA, DTO), abbreviations written like DTi, and short domain terms the committee may not know. Leave out: product and brand names (GitHub, PostgreSQL, MapStruct), role codes, permission names, requirement and use case codes (UP-WAL-01, UC-THU-01), Jira keys, and terms the section already explains in full where they appear and the human did not ask to list.
- Đầy đủ and Giải thích. Đầy đủ is the full name only: the full English name of an English abbreviation, the full Vietnamese phrase of a Vietnamese one ("UC | Use case", "QL | Quản lý"). Giải thích is one or two short sentences saying what the term is and, when a file shows it, how UniPass uses it. Take the meaning from `docs/`, `CLAUDE.md` or the official documentation; a general definition of a standard technical term (CSS, JDBC) is allowed, a project behavior needs a file. If no source gives the full name or the meaning, do not write one: put the term in the open questions and leave it out of the rows. Example: `docs/database/can-cu-qd-3316.md` §2.7 defines DTi by its formula but gives no spelled-out name, so ask.
- Rows file in the scratchpad, rows only, no header, no separator line, one line per term, four cells, with the STT filled:

```
| 3 | API | Application Programming Interface | Giao diện để một phần mềm gọi chức năng của phần mềm khác. |
| 4 | RBAC | Role-Based Access Control | Phân quyền theo vai trò: quyền gắn với vai trò, vai trò gắn với người dùng. |
```

- Send with `append-rows`. It fills the empty rows at the bottom of the table first and adds new rows only for the rest. It never changes a filled row:

```
node scripts/gdocs.mjs append-rows --heading "GIẢI THÍCH THUẬT NGỮ" --file <rows.md>          # dry run, shows how many fill empty rows and how many are new
node scripts/gdocs.mjs append-rows --heading "GIẢI THÍCH THUẬT NGỮ" --file <rows.md> --yes
```

- Confirm together with the section and the list pages, in one request that names every write. Terms stay in order of first appearance. Re-sorting the table is done by hand and only if the human says the school wants it.
- Spelling out at first use in the body (section 4) is still required. The glossary does not replace it.
- A section with no new term has no glossary step. If the Doc has no table under that heading, create it with `insert-after-heading` and a markdown table that has the four columns, after the human confirms. If a table has fewer than four columns (an older layout), `add-column` adds one at the right end from a file with the column title first and one line per row, and `set-cells` replaces named cells (`| row | column | new text |`, counted from 1). Both are dry runs until `--yes`. A new column makes the table wider than the text area (the page width minus the margins), so `add-column` is always given `--widths` with one percentage per column including the new one, adding up to 100, or followed by `fit-table`. The dry run of `fit-table` prints the current total width and the text area; a table wider than the text area is a defect to fix before the section is shown. A glossary of four columns uses `--widths 7,14,29,50` as a starting point (STT narrow, Giải thích widest); the human may change it. `set-cells` is the only command that replaces text, so use it only on a request from the human and show the old and new text first.

