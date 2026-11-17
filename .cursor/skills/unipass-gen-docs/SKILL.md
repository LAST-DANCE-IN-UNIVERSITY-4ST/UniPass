---
name: unipass-gen-docs
description: Write UniPass graduation-thesis sections into the team's Google Doc and the matching local markdown. CONTENT-GUIDE.md says what each heading must contain, where the facts are and what form it takes. Reads docs/overview first, then specs, database docs and code, writes Vietnamese academic prose that reads like a person wrote it, and inserts it under the exact heading with scripts/gdocs.mjs. Dry run first, write only after the human confirms. Use when asked to write or update a report section.
---

# Generate thesis sections (Google Doc and local markdown)

The reader is the thesis committee: lecturers who know software but not Hanoi fare rules. Write in Vietnamese. This skill file stays in English.

## 1. Tool: `scripts/gdocs.mjs`

One Node script, same on Ubuntu, macOS and Windows, no package to install. Setup is in `scripts/README.md`, section `gdocs.mjs`. Never write a machine path, a token or a Doc ID into this skill, a plan or a commit. The Doc ID is `GOOGLE_DOCS_REPORT_ID` in `.env`. Do not read or print `.env`.

```
node scripts/gdocs.mjs toc
node scripts/gdocs.mjs get-url --heading "<exact heading>"
node scripts/gdocs.mjs insert-after-heading --heading "<exact heading>" --file <section.md>          # dry run
node scripts/gdocs.mjs insert-after-heading --heading "<exact heading>" --file <section.md> --yes   # writes
node scripts/gdocs.mjs insert-after-heading --heading "DANH MỤC BẢNG BIỂU" --file <lines.txt> --list   # list page lines, section 4c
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

## 2. Outline of the Doc

Use `toc` to read the real headings. The Doc outline wins over any table here; headings may be worded differently from this list. Match by what the section is about, never rename a heading.

```text
LỜI MỞ ĐẦU, GIẢI THÍCH THUẬT NGỮ
CHƯƠNG I. Tổng quan hệ thống và công nghệ
  1.1 Giới thiệu đề tài: lý do, mục tiêu, phạm vi nghiên cứu, ý nghĩa thực tiễn
  1.2 Thành viên
  1.3 Công cụ và công nghệ, kèm lý do chọn so với lựa chọn khác
CHƯƠNG II. Phân tích và thiết kế
  2.1 Khảo sát   2.2 Phân tích (hiện trạng, actor, use case, phân quyền, hoạt động, yêu cầu phi chức năng)
  2.3 Thiết kế (kiến trúc, thuật toán, sơ đồ tuần tự cho luồng chính)
CHƯƠNG III. CSDL và giao diện demo (CSDL, bảng P0, giao diện, triển khai, test case)
CHƯƠNG IV. Kết luận và tài liệu tham khảo (thời gian, mức hoàn thành, khó khăn, bài học, hướng phát triển, tài liệu tham khảo ở cuối chương)
```

What each heading must contain, its sources and its form are in `CONTENT-GUIDE.md` (same folder). Read the entry for the target heading before writing. SKILL.md decides how to write and send; the guide decides what to write.

Sections that must exist and may be missing: phạm vi nghiên cứu and ý nghĩa thực tiễn (under 1.1), lý do chọn công nghệ (under 1.3.2), yêu cầu phi chức năng (under 2.2), sơ đồ tuần tự for tap-in/tap-out, hold/release and DTi (under 2.3). If `toc` shows no heading for one, ask the human where it goes. Do not create headings.

## 3. Where facts come from

| Section | Read in this order | Never |
|---|---|---|
| Chapter I | Only what the human already put in the Doc and `docs/` decisions. Missing fact: ask the human, who gives the website to read | Search the web for the project's facts, invent a reason or a member role |
| Chapters II to IV | 1. `docs/overview/` for the function (written in plain Vietnamese with a cited reference list, see `unipass-overview-docs`; take its sentences and its sources, not the code names). 2. `docs/specs/` (SRS). 3. `docs/database/`, P0 only (`00-danh-gia-va-pham-vi.md`). 4. Code: controller, `service/impl`, `service/calculator`, entity, `frontend/src/app/`. 5. `TEST.md` and tests | Describe a behavior that no file states |

When overview and specs disagree, or a file is silent, list it as an open question in your reply and stop on that point. The same applies to a number. Non-functional figures (response time, uptime, concurrent users) are not in `docs/`; ask, never set them.

Locked figures (8,595; 18,625; 4,000; 216,585 + 83,415 = 300,000) are quoted from `CLAUDE.md`, never recomputed. Owners and split: `docs/report/00-phan-cong.md`. Out of this delivery: say "đã thiết kế, chưa xây dựng".

## 4. Writing rules

School format (from the university's report guide, which is not in the repo, and from the lecturer's blog on citations and layout, confirmed by the human as a school source; section 4b): numbering by chapter (Bảng 2.1, Hình 2.1), table title above the table, figure title below the figure, abbreviations spelled out at first use in the main text, for example "mô hình phân quyền theo vai trò RBAC (Role-Based Access Control)", references sorted A to Z by language, web sources with access date. Common English terms (API, backend, frontend, deploy, database) stay in English.

Show the design, not the code. No pasted source. A special algorithm is a flowchart or pseudo-code, a flow between modules is a sequence diagram described in numbered steps.

Reader rules. The reader is a lecturer who has never seen the code. A code identifier (a constant like `FARE_HOLD`, a class, a method, an enum value, a permission code, a path, a Jira key, a `Q` number) never stands in running text: say the idea in plain Vietnamese and give the technical word once in brackets at first use, for example "tạm giữ cước khi lên xe (hold)". Table and column names appear only in the database sections (3.1, 3.2 of the Doc outline), where the section is about the schema, and in an endpoint or class table that has its purpose in plain words first. Each rule, figure, date or limit carries a citation `[n]` to a named source (decision number and article, SRS title and section, official documentation with access date); an internal file path may follow once in brackets but is never the only name. The test for every paragraph: could a reader who has not seen the code explain it to a third person? If not, rewrite from the rule and its source, not from the code.

Read like a person. The goal is a text that is accurate and sourced, not a text that passes a detector. Detectors are unreliable, and the signs below only point to a possible problem, so fix the cause, not only the wording. Before sending a draft, check it against the signs of AI writing (Wikipedia, "Signs of AI writing", sections 2, 3, 5, 6 and 11; the page is read in part, so re-check it when in doubt):
- Claims with no source file. Delete the claim or move it to the question table.
- Inflated words about importance: "đóng vai trò then chốt", "đóng vai trò quan trọng", "mang tính đột phá", "bước ngoặt", "là minh chứng cho", "đánh dấu", "góp phần nâng cao", with nothing measured.
- Stock vocabulary: "đa dạng", "toàn diện", "tận dụng", "nổi bật", "thúc đẩy", "đảm bảo", "hiệu quả vượt trội". Keep a word only when a source or a measurement supports it.
- A trailing clause that adds importance to a plain fact ("…, phản ánh sự phát triển của…", "…, góp phần…").
- Vague connection: "gắn liền với", "liên quan đến", "có mối liên hệ với", without saying how.
- Negative parallelism: "không chỉ… mà còn…", "không phải… mà là…", "chứ không phải…". Say the plain thing once.
- Three items by habit. Use the number of items the source gives.
- A lead that treats a list or a broad title as a proper name ("là danh sách theo thứ tự thời gian của…"). Say what the thing is and what it covers.
- Vague sources: "các chuyên gia cho rằng", "nhiều nghiên cứu cho thấy". Name the file or document.
- Hedging about sources: "cần lưu ý rằng", "chưa có nhiều tài liệu công bố", "không được ghi nhận rộng rãi", "nên được xem như… thay vì…", "chưa đủ để khẳng định". Either state the limit and the file that shows it, or move it to the question table.
- A fixed "Thách thức và hướng phát triển" paragraph that ends on a hopeful sentence. Write the real limit.
- "Là" replaced by "đóng vai trò là", "đảm nhiệm", "sở hữu".
- Heavy bold, lists with a bold label on every line, emoji, a chatbot opener ("Dưới đây là…") or closer ("Hy vọng nội dung này hữu ích").
- Markdown symbols left in the body: `**`, `#`, `---`, `[text](url)`, `contentReference[oaicite:…]`. The script converts only the supported markdown, so check the draft before the dry run.
- Leftover placeholders: "[…]", "XX/XX/XXXX", "INSERT_", "Mô tả ở đây", a date such as "2026-xx-xx" in an access-date field, and example.com links. Fill them or ask the human; never send them.
- Vary sentence and paragraph length where the content allows it. This is a house style, not a detection sign.

Citations. Every reference is checked before it enters the reference list:
- Open each web link. It must work without a login and must not be cut at the start or end (a sign of a copy error). Remove tracking parameters such as `utm_source=`, `referrer=`. Give the access date.
- A DOI must resolve to the cited paper. An ISBN must have a valid checksum.
- A book needs page numbers, or a link to the text, to support a specific claim.
- If a source cannot be checked, put it in the question table. Never keep an unchecked reference, and never invent one. A reference comes only from sources the human gave or that were read in this session.
- No chatbot text, "↩" or broken citation syntax inside the reference list.

Author check. The person who will defend the thesis must be able to explain each claim and its source. A claim they cannot explain goes to the question table.

State what the system does and where it stops. A limit, an open assumption (`[Q#]`) or a "chưa xây dựng" is a normal sentence in the report, not something to hide.

## 4b. Citations and layout (school rules)

Source: the lecturer's blog on citations and layout, confirmed by the human as a school source. The text was read through a paraphrasing tool, so check the exact wording in the blog before quoting it in a reply. Where the blog and this skill disagree, or the blog contradicts itself, use section 6 and do not decide.

Citations:
- Cite every figure, table, formula, definition, statistic, expert judgment, and translated passage taken from another source. A translation is cited too.
- Marker: `[n]`, where n is the reference number. Put it at the end of the caption, sentence or paragraph, before the punctuation mark. For a formula, cite before the formula. Never put a marker in a heading.
- When one source is used several times in a section, the author's name may appear in the sentence, for example "Theo John et al. [6], …".
- Each reference needs: author, title, publisher (book), conference name (conference paper), journal name (journal article), place, date and page numbers. An incomplete entry is not accepted. Web sources need an access date, and unreliable websites are not listed.
- Reference list: at the end of the report, after the conclusion. Groups: English, Vietnamese, web. Numbers run continuously from 1 across the groups.
- Author names and sorting (human decision): keep Vietnamese names in the natural Họ + Tên đệm + Tên order. Sort Vietnamese references by the given name (Tên). Sort foreign references by surname. Sort institutional authors by the institution's name. Do not change this convention unless the project's official citation guideline says otherwise. Never infer it or change it silently.

Layout:
- Body paragraphs start with a first-line indent of one tab (about 1.27 cm, the Google Docs default). Headings, captions, table text and list items do not get this indent. The script `gdocs.mjs` applies it to new inserts (`FORMAT.firstLine`). Text inserted before that change, or with `--no-format`, needs `format-section` or a manual check.
- Each chapter starts on a new page. Front matter (table of contents, acknowledgements if any) uses lower-case Roman numerals. Body numbering starts at the opening section.
- Table of contents: headings to level 3 only. Keep separate lists of figures, tables and abbreviations.
- Figure and table captions stay on the same page as the figure or table. Number them by chapter.
- Each table or figure has exactly one caption line: "Bảng x.y. Tên" above the table, "Hình x.y. Tên" below the figure. Do not add a second line that repeats the label, such as a sentence starting with "Bảng 2.1 liệt kê…". Mention a table inside a sentence that does not start with its label, for example "các đối tượng và vai trò phân quyền được nêu trong bảng dưới đây".
- Before writing a table or figure, check the chapter for the same number. A label never repeats within a chapter.
- Every new table is added to the DANH MỤC BẢNG BIỂU list, and every new figure to DANH MỤC HÌNH ẢNH. This is a step of every section that has a caption (section 5, step 6), not an optional note. Details in section 4c.
- Formulas are numbered by chapter, in parentheses, right-aligned. The formula itself is centered.
- Headings are not questions and fit on one line. Headings of the same level share font, size, italic and bold. Level 4 and below use a, b, c, not 2.1.1.3.
- No first person: "tôi", "em", "paper", "article". Use "luận văn".
- Each chapter opens with a short introduction of its content and closes with a conclusion that says what the chapter did and leads to the next. Use simple sentences with an explicit subject and predicate. Avoid "Trong chương 1, sẽ trình bày…".
- The opening section introduces the chapters. It does not thank anyone or explain a shortage of time.
- Analysis diagrams use standard UML notation, redrawn in Vietnamese where possible, not pasted screenshots. Each diagram has an explanation in the text.
- No chapter is longer than the other two combined.
- Check confusable spellings: s/x, ch/tr, r/d, n/l.

## 4c. List pages (DANH MỤC BẢNG BIỂU and DANH MỤC HÌNH ẢNH)

The script cannot read the text of the Doc, so it cannot tell which lines the lists already hold. A local register does that job.

- Register: `docs/report/doc-sections/danh-muc-bang-hinh.md`, created on first use. Two markdown tables, one for Bảng and one for Hình, with columns: Nhãn, Tên, File mục, Trong Doc (`chưa gửi` or `đã gửi`). It is the source of truth for what was sent and for the rule "a label never repeats within a chapter".
- Collect. After the draft exists (step 3 of section 5), list every caption line in it, "Bảng x.y. Tên" and "Hình x.y. Tên", including a figure whose picture the human inserts by hand. Add a row for each with `chưa gửi`. A label already in the register for a different table or figure (human rule): the section that comes later in the Doc takes the next free number in that chapter, and the one already in the register keeps its number. Example: 2.1 exists and a later section also says 2.1, so the later one becomes 2.2; if 2.2 is taken too, 2.3. Fix the caption in the section file and in every sentence of that file that names the old label, then tell the human which numbers changed and that a section already in the Doc keeps the old caption until it is edited by hand (the script only adds text). "Later" is the order of the headings in `toc`, not the order of writing.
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

## 4e. Diagram accuracy pipeline (every figure)

A figure is generated from a source file that is checked against the repo, the text beside it is generated from the same source, and the picture is tied to the source by a hash. Nothing is drawn from memory and nothing is accepted by eye alone. Tools: skill `unipass-uc-vpp`, `scripts/verify-diagrams.mjs` (runs on Linux and Windows, needs no Visual Paradigm) and `scripts/uc-to-vpp.mjs` (needs Visual Paradigm Community Edition, Windows).

1. Ask the human: which figure, where, draw or not (section 1). No figure without a yes.
2. Pick the source of truth for the kind of figure:
   - ERD: write the table JSON with `verify-diagrams.mjs --scaffold-erd tblA,tblB`, which reads the Flyway migrations. Never type columns by hand.
   - Use case: every use case carries `srs` (a requirement code that must exist under `docs/specs/`) or a code in its name.
   - Sequence: messages that are HTTP calls use the exact `METHOD /path` of `docs/api/openapi.json`; a message `method(...)` to a Java participant must exist in that class.
   - Class: a class bound to code carries `entity`; its attributes and operations must exist in the Java file. A purely analysis class without `entity` stays a WARN and is named as such in the reply.
   - Activity and state diagrams: not covered by the tool. Write numbered steps from the SRS, draw by hand or Mermaid, and say in the reply that nothing checked it.
3. Edit `docs/specs/<owner>/uc/<name>.uc.json`. Only the owner of the module edits it; if the check finds a defect in another person's file, report it and stop.
4. `node .cursor/skills/unipass-uc-vpp/scripts/verify-diagrams.mjs <json>`: 0 errors. Every WARN is explained or fixed in the reply.
5. Render with `uc-to-vpp.mjs` on Windows (it repeats step 4, draws nothing on an error, fails when an image is missing, writes `img/manifest.json`). On a machine without Visual Paradigm (Linux) say so and stop: an unrendered figure is not sent.
6. Look at every PNG with the Read tool and the checklist of `unipass-uc-vpp` section 3.
7. `verify-diagrams.mjs <json> --check-images --final`: 0 errors. This proves the PNG is the one drawn from the current JSON, has a white background, is not blank and came from Community Edition.
8. Text: `verify-diagrams.mjs <json> --describe` prints what the figure draws. Write the explanation paragraph from that list; mention everything drawn and nothing else. Relations of an ERD are read as "Một X có nhiều Y, mỗi Y thuộc một X".
9. Markdown: embed the image with its caption, then `verify-diagrams.mjs <json> --md <section.md>` checks that the file exists, is fresh and has one caption `Hình x.y. Tên` whose number is unique.
10. Register and list pages (section 4c). The human inserts the picture into the Doc; never say it was inserted.

Any later change to the JSON, a migration, `openapi.json` or an entity invalidates steps 4 and 7: run them again. Before the final export of the thesis, run step 7 for every spec file.

## 5b. Flow from code to the report

```text
code task (UniBot step 4)
  -> docs/overview/chuong-1,2,3/<owner>/<function>.md   plain Vietnamese, cited, readability check passed
  -> docs/specs/<owner>/uc/*.uc.json                    diagram sources, verify-diagrams.mjs passed, PNG + manifest
owner asks for a report heading
  -> toc (real heading) -> CONTENT-GUIDE entry -> facts (section 3) -> local draft in docs/report/doc-sections/
  -> figures by section 4e, caption register and glossary (4c, 4d)
  -> self-check of section 4 and CONTENT-GUIDE section G
  -> dry run of every write -> the human reads and names each write -> --yes -> register rows "đã gửi"
```

Two gates stand between code and the Doc: the readability check on the overview page and the diagram checks of section 4e. A page that fails either is not a source for the Doc.

## 5. Steps for one section

1. `toc`. Find the target heading and the next one. Check the section is empty; if it has text, read it and add, never repeat.
2. Read the entry for this heading in `CONTENT-GUIDE.md`. Collect facts by section 3, one source per point of the entry. Record what you read. A point of the entry with no source goes to the open questions.
3. Write the draft to a local markdown file in `docs/overview/` or `docs/report/`, using only markdown the script supports (headings, paragraphs, lists, bold, inline code). Put open questions in the chat reply, never in this file, so they cannot reach the Doc.
4. Run the self-check in section 4 and the readiness list in `CONTENT-GUIDE.md` section G. Show the draft and the open questions to the human.
5. Figures, lists and glossary. A figure goes through section 4e before the draft is shown. If the draft has a caption, do section 4c now: update the register, build the Bảng and Hình lines, and prepare their dry runs with `--list`. If the draft has an abbreviation or a domain term, do section 4d now: read the glossary, build the rows, prepare the `append-rows` dry run. The draft is not ready to confirm until both are done.
6. After the human confirms: run the dry run of the section, of each list and of the glossary and show the output, then run `--yes` only on the human's word and only for the writes that were named.
7. Mark the register rows `đã gửi`. `get-url` and return the heading link, and say which list lines and glossary rows were added, that page numbers are still empty, and which terms wait for an answer. One owner and one section per turn.

## 6. Open school questions

None open. Caption format, author names and sorting, and the chapter and page counts are settled as described in section 4b and section 2. The reference list sits at the end of Chương IV, as the Doc's heading "CHƯƠNG IV. KẾT LUẬN VÀ TÀI LIỆU THAM KHẢO" shows. The conclusion follows the outline in section 2.
