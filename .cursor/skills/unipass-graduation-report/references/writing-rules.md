# Writing rules, outline and school format

Taken from the former skill unipass-gen-docs (sections 2, 3, 4, 4b).

## 2. Outline of the Doc

Use `toc` to read the real headings. The Doc outline wins over any table here; headings may be worded differently from this list. Match by what the section is about, never rename a heading.

```text
LỜI MỞ ĐẦU, GIẢI THÍCH THUẬT NGỮ
CHƯƠNG I. Tổng quan hệ thống và công nghệ
  1.1 Giới thiệu đề tài: lý do, mục tiêu, phạm vi nghiên cứu, ý nghĩa thực tiễn
  1.2 Thành viên
  1.3 Công cụ và công nghệ, kèm lý do chọn so với lựa chọn khác
CHƯƠNG II. Phân tích và thiết kế
  2.1 Khảo sát   2.2 Phân tích (2.2.1 hiện trạng, 2.2.2 actor, 2.2.3 use case = danh sách + hình + kịch bản dưới hình, 2.2.4 mô hình hệ thống, 2.2.5 phân quyền, 2.2.6 hoạt động, yêu cầu phi chức năng)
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
| Chapters II to IV | 1. `docs/overview/` for the function (written in plain Vietnamese with a cited reference list, see `references/overview-pages.md`; take its sentences and its sources, not the code names). 2. `docs/specs/` (SRS). 3. `docs/database/`, P0 only (`00-danh-gia-va-pham-vi.md`). 4. Code: controller, `service/impl`, `service/calculator`, entity, `frontend/src/app/`. 5. `TEST.md` and tests | Describe a behavior that no file states |

When overview and specs disagree, or a file is silent, list it as an open question in your reply and stop on that point. The same applies to a number. Non-functional figures (response time, uptime, concurrent users) are not in `docs/`; ask, never set them.

Locked figures (8,595; 18,625; 4,000; 216,585 + 83,415 = 300,000) are quoted from `CLAUDE.md`, never recomputed. Owners and split: `docs/report/00-phan-cong.md`. Out of this delivery: say "đã thiết kế, chưa xây dựng".

## 4. Writing rules

School format (from the university's report guide, which is not in the repo, and from the lecturer's blog on citations and layout, confirmed by the human as a school source; section 4b): numbering by chapter (Bảng 2.1, Hình 2.1), table title above the table, figure title below the figure, abbreviations spelled out at first use in the main text, for example "mô hình phân quyền theo vai trò RBAC (Role-Based Access Control)", references sorted A to Z by language, web sources with access date. Common English terms (API, backend, frontend, deploy, database) stay in English.

Show the design, not the code. No pasted source. A special algorithm is a flowchart or pseudo-code, a flow between modules is a sequence diagram described in numbered steps.

Reader rules. The reader is a lecturer who has never seen the code. **Exception, the design sections 2.3.1 to 2.3.3:** there the class, function, endpoint and table names are the content. A sequence diagram at design level is written as "scenario version 3" (see `software-design-method.md`): each step names the function and its class ("Hàm processTap() của lớp TapController gọi hàm processTap() của lớp TapServiceImpl"), the return is a step too, and the same step says in plain Vietnamese what the function does. The diagram and the steps match one to one, and a table at the end lists each function with its class, its plain purpose and the figure. Everywhere else the rule below stays. A code identifier (a constant like `FARE_HOLD`, a class, a method, an enum value, a permission code, a path, a Jira key, a `Q` number) never stands in running text: say the idea in plain Vietnamese and give the technical word once in brackets at first use, for example "tạm giữ cước khi lên xe (hold)". Table and column names appear only in the database sections (3.1, 3.2 of the Doc outline), where the section is about the schema, and in an endpoint or class table that has its purpose in plain words first. Each rule, figure, date or limit that comes from outside the team carries a citation `[n]` to a named source: a state document (decision or resolution number, date, issuing body, article or appendix), or a public web page, article or paper that was really read (author, title, publisher, URL, access date). What the team itself wrote or built (the SRS, `docs/`, `.vibe/`, the code, the tests, the reference thesis PDF) is never a reference: say it as a plain sentence about the system, with no `[n]`. The ledger keeps its source. The test for every paragraph: could a reader who has not seen the code explain it to a third person? If not, rewrite from the rule and its source, not from the code.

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

Reference list (the human decided on 17/11/2026): only (a) state documents (nghị quyết, quyết định, nghị định, thông tư, TCVN) and (b) public web pages, articles and papers that were searched, read and used in the text. Never the team's own files, the PTIT sample thesis (`assets/[ĐỒ ÁN] - Hệ Thống Tuyển Dụng Thông Minh.pdf`, a model of structure only), `.vibe/` task files, code, or chatbot text. A web source that only shaped how the agent works (for example the use case method blogs in `software-design-method.md`) is listed only if the thesis text itself relies on it.

Citations. Every reference is checked before it enters the reference list:
- Open each web link. It must work without a login and must not be cut at the start or end (a sign of a copy error). Remove tracking parameters such as `utm_source=`, `referrer=`. No access date (the human decided on 20/11/2026, replacing the school blog's access-date rule). Every web reference shows its full URL as a clickable link, and a state document with no web address has none.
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
- Each reference needs: author, title, publisher (book), conference name (conference paper), journal name (journal article), place, date and page numbers. An incomplete entry is not accepted. Unreliable websites are not listed (no access date, see section 4).
- Reference list: at the end of the report, after the conclusion. Two groups, "Tài liệu tiếng Việt" then "Tài liệu tiếng Anh" (human decision 20/11/2026, replacing English, Vietnamese, web); a web page goes in the group of its language. Inside a group sort by the rule below. Numbers run continuously from 1 across the groups. A web entry ends with `Nguồn: <URL>` (Vietnamese) or `Available at: <URL>` (English). Changing the order renumbers every `[n]` in the section files and the Doc: use `gdocs.mjs rewrite-references --file <list.md> --map <map.json>`.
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

