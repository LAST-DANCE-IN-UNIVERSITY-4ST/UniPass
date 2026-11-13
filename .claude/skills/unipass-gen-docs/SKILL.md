---
name: unipass-gen-docs
description: Write UniPass graduation-thesis sections into the team's Google Doc and the matching local markdown. Reads docs/overview first, then specs, database docs and code, writes Vietnamese academic prose that reads like a person wrote it, and inserts it under the exact heading with scripts/gdocs.mjs. Dry run first, write only after the human confirms. Use when asked to write or update a report section.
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
```

Rules:
- Never run `--yes` until the human has read the draft and confirmed that exact write. Approval of one section does not cover the next.
- Inserted text is formatted to the school format by the script (Times New Roman 13, line spacing 1.5, captions centered 12 pt with the label in italics, table text 12 pt). So write captions exactly as `Bảng x.y. Tên` above a table and `Hình x.y. Tên` below a figure, each on its own paragraph; the script finds them by that pattern. Do not pass `--no-format` unless the human asks. `format-section --heading ... [--yes]` applies the same format to text already in a section; it is a dry run until `--yes`, and the same confirmation rule applies.
- Never use a command that replaces the whole document. The script only adds text and never deletes.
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
CHƯƠNG IV. Kết luận (thời gian, mức hoàn thành, khó khăn, bài học, hướng phát triển, tài liệu tham khảo)
```

Sections that must exist and may be missing: phạm vi nghiên cứu and ý nghĩa thực tiễn (under 1.1), lý do chọn công nghệ (under 1.3.2), yêu cầu phi chức năng (under 2.2), sơ đồ tuần tự for tap-in/tap-out, hold/release and DTi (under 2.3). If `toc` shows no heading for one, ask the human where it goes. Do not create headings.

## 3. Where facts come from

| Section | Read in this order | Never |
|---|---|---|
| Chapter I | Only what the human already put in the Doc and `docs/` decisions. Missing fact: ask the human, who gives the website to read | Search the web for the project's facts, invent a reason or a member role |
| Chapters II to IV | 1. `docs/overview/` for the function. 2. `docs/specs/` (SRS). 3. `docs/database/`, P0 only (`00-danh-gia-va-pham-vi.md`). 4. Code: controller, `service/impl`, `service/calculator`, entity, `frontend/src/app/`. 5. `TEST.md` and tests | Describe a behavior that no file states |

When overview and specs disagree, or a file is silent, list it as an open question in your reply and stop on that point. The same applies to a number. Non-functional figures (response time, uptime, concurrent users) are not in `docs/`; ask, never set them.

Locked figures (8,595; 18,625; 4,000; 216,585 + 83,415 = 300,000) are quoted from `CLAUDE.md`, never recomputed. Owners and split: `docs/report/00-phan-cong.md`. Out of this delivery: say "đã thiết kế, chưa xây dựng".

## 4. Writing rules

School format (from the university's report guide): numbering by chapter (Bảng 2.1, Hình 2.1), table title above the table, figure title below the figure, abbreviations spelled out at first use in the main text, for example "mô hình phân quyền theo vai trò RBAC (Role-Based Access Control)", references sorted A to Z by language, web sources with access date. Common English terms (API, backend, frontend, deploy, database) stay in English.

Show the design, not the code. No pasted source. A special algorithm is a flowchart or pseudo-code, a flow between modules is a sequence diagram described in numbered steps. Name a class, table or endpoint only when it clarifies the point.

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

## 5. Steps for one section

1. `toc`. Find the target heading and the next one. Check the section is empty; if it has text, read it and add, never repeat.
2. Collect facts by section 3. Record what you read.
3. Write the draft to a local markdown file in `docs/overview/` or `docs/report/`, using only markdown the script supports (headings, paragraphs, lists, bold, inline code). Put open questions in the chat reply, never in this file, so they cannot reach the Doc.
4. Run the self-check in section 4. Show the draft and the open questions to the human.
5. After the human confirms: run the dry run and show its output, then run `--yes` only on the human's word.
6. `get-url` and return the heading link. One owner and one section per turn.
