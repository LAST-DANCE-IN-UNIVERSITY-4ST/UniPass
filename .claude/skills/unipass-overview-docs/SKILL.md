---
name: unipass-overview-docs
description: Read and write copy-ready Vietnamese thesis sections for one UniPass function under docs/overview (chapter 1 basis, chapter 2 analysis and design, chapter 3 implementation and tests). Written as a scientific report for a lecturer who does not know the system or the code - plain Vietnamese, every rule cited to a named source, code identifiers only in one reference table. Use before analyzing, planning, or coding a function, and again after that function's code is written. Read existing overview, database, and SRS files before changing the function.
---

# Overview docs

Human-facing paste text for the đồ án lives in `docs/overview/`. Write Vietnamese. One function per turn.

This folder is not `docs/report/` and not `docs/specs/`. Do not put an owner chapter here. Do not rewrite a database file.

## The reader

The reader is a lecturer on the thesis committee. They know software in general. They do not know Hanoi fare rules, the team's code, Jira, or the names inside the code. If a sentence needs the code to be understood, the sentence is wrong.

Write as a scientific report: situation, rule with its legal or design basis, worked example with a number, result of the check. Each paragraph says one thing and ends where the evidence ends.

## Reading order for facts

1. Legal and decision documents (`docs/database/can-cu-*.md`, `van-ban-can-cu.md`), then the SRS in `docs/specs/`, then `docs/database/`, then `docs/overview/` pages already written.
2. Code and `PLAN.md` only to confirm that something was built and how it behaves. Never take a sentence's wording from a class name, a constant or a variable.
3. A behavior no file states becomes `Spec không nêu phần này.` Do not fill it.

## Words from the code

- A code identifier never stands in running text. This covers constants such as `FARE_HOLD`, table names `tbl…`, class names `…ServiceImpl`, `…Calculator`, `…Controller`, method names, enum values, permission codes, file paths, Jira keys, `Q` numbers and the words SPECS, PLAN, TEST.
- Say the idea in plain Vietnamese. First use: the plain phrase, then the technical word once in brackets when the committee will meet it again, for example "tạm giữ cước khi lên xe (hold)". After that use the plain phrase.
- The domain terms a reader needs (tap-in, tap-out, DTi, kỳ bù trừ, sao kê) are spelled out at first use in the file and added to the glossary by `unipass-gen-docs` section 4d.
- Identifiers have one home: the table `Tham chiếu mã nguồn` at the end of chapter 3 (columns: Khái niệm, Tên trong mã, Vị trí). Chapters 1 and 2 hold none.
- Endpoints appear only in that table and in the API table of chapter 3, with the plain purpose first.

## Evidence

- Every sentence that states a rule, a figure, a date or a limit ends with a marker `[n]`. `[n]` points to the list `Tài liệu tham chiếu` at the bottom of the same file.
- A list entry names the document the way a reader would: full title or decision number, article or section, date. Example: `[1] Nghị quyết 68/2026/NQ-HĐND, Điều 8 khoản 1.` or `[2] Đặc tả yêu cầu phần Giá vé (srs-04-gia.md), mục 3.` The repo path may follow once, in brackets, so the team can find it. A Jira path is never the only name.
- Numbers are copied from the source with the marker. Do not multiply a fare into a new expected number. The locked figures of `CLAUDE.md` are quoted, never recomputed.
- Results come from a recorded run only (`TEST.md` and the test tool output). A result row says what was done, the expected value with its source, the value observed, and the date of the run.
- A diagram or table gets one caption, one explanation in the text, and a source note. A figure is explained from the diagram source: run `verify-diagrams.mjs <json> --describe` and write the text from that list so the text and the figure agree.

## Read before the function

Do this at the start of steps 1, 2, and 3, before writing `SPECS.md`, `PLAN.md`, or code.

1. Read `docs/overview/00-muc-luc.md` and every overview file for this function, this Jira key, and this owner.
2. Read the database files and the SRS the task touches, including `docs/database/00-danh-gia-va-pham-vi.md`.
3. Read `docs/report/00-phan-cong.md` only to see who owns the tables.
4. Append one row to `.vibe/<jira-key>/SESSION.md` under Source search listing the overview files read.
5. If an overview sentence and a database sentence disagree, add a question and stop. Do not pick one.
6. If there is no overview file yet, say so in the session row and continue. Do not invent the missing page.

## Write after the code

Do this at the end of step 3, after the production diff and before asking for `approve 3`. Do not run tests.

Fill [template.md](template.md). Create only the three files named in `PLAN.md`:

```text
docs/overview/chuong-1-co-so/<owner>/<jira>-<slug>.md
docs/overview/chuong-2-phan-tich-thiet-ke/<owner>/<jira>-<slug>.md
docs/overview/chuong-3-cai-dat-kiem-thu/<owner>/<jira>-<slug>.md
```

`<owner>` is `bao`, `tuan-anh`, or `kien`, from `docs/report/00-phan-cong.md`. If the tables belong to two people, ask which thesis section this is and stop. `<jira>` is the key in lowercase. `<slug>` is the function name in lowercase ASCII hyphens.

Add one row to `docs/overview/00-muc-luc.md`. If the row exists, update it.

At step 3 the test columns say `Chưa chạy`. Trạng thái dán is `Chưa chạy test`.

At step 4, after both runs are recorded in `TEST.md`, update only chapter 3 and the mục lục trạng thái. Copy each Result cell. Do not change the expected value.

Set trạng thái dán to `Sẵn sàng dán` only when `unipass-review` concluded `KHỚP SPEC` and the readability check below passes. Otherwise leave `Chưa khớp spec`.

## Readability check (mandatory before `Sẵn sàng dán`)

```bash
node .cursor/skills/unipass-overview-docs/scripts/check-readability.mjs docs/overview/chuong-*/<owner>/<jira>-*.md
```

It fails on: a code identifier in running text, a Jira key or `Q` number, a path, a missing `Tài liệu tham chiếu` list, a rule sentence with no `[n]`, a marker with no list entry, first person, stock words and placeholders of `unipass-gen-docs` section 4. Fix the text, never the check. Then read the page once as the lecturer would and ask for each paragraph: can someone who has not seen the code explain this to a third person?

## Paste map

| Đồ án | File | Mục lục tương ứng theo template.md |
|---|---|---|
| Mở đầu | `docs/report/01-mo-dau.md` | Bối cảnh, mục tiêu ABT, phạm vi 3 module |
| Chương 1. Bài toán và công nghệ | `docs/overview/chuong-1-co-so/` | Bài toán, căn cứ pháp lý và quy định, mục tiêu, phạm vi và giới hạn |
| Chương 2. Phân tích và thiết kế | `docs/overview/chuong-2-phan-tich-thiet-ke/` | Tác nhân và yêu cầu, quy tắc và ví dụ có số, luồng xử lý, dữ liệu, điểm chưa chốt. When the function has UC / sequence / class / ERD, update `docs/specs/<owner>/uc/*.uc.json`, run `verify-diagrams.mjs`, then skill `unipass-uc-vpp`, so chapter 2 embeds Visual Paradigm PNGs, not Mermaid |
| Chương 3. Cài đặt và thử nghiệm | `docs/overview/chuong-3-cai-dat-kiem-thu/` | Cách triển khai, giao diện, kiểm thử, kết quả đối chiếu, giới hạn, tham chiếu mã nguồn |
| Kết luận | `docs/report/06-ket-luan.md` | Kết quả, hạn chế, hướng phát triển |

Each file opens with what the reader will see and closes with one `Kết đoạn` sentence that lists only what the file holds.

## References

| Item | Source |
|---|---|
| Who owns the function | `docs/report/00-phan-cong.md` |
| Requirement shape already in this repo | ISO/IEC/IEEE 29148:2018, via `docs/specs/template/srs.md` |
| Process | `docs/agent/orchestrator.md` |
| Template | [template.md](template.md) |
| Readability check | `scripts/check-readability.mjs` |
| Diagram accuracy | skill `unipass-uc-vpp`, `scripts/verify-diagrams.mjs` |
