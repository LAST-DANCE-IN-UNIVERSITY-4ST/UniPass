---
name: unipass-overview-docs
description: Read and write copy-ready Vietnamese thesis sections for one UniPass function under docs/overview (chapter 1 basis, chapter 2 analysis and design, chapter 3 implementation and tests). Use before analyzing, planning, or coding a function, and again after that function's code is written. Read existing overview, database, and SRS files before changing the function.
---

# Overview docs

Human-facing paste text for the đồ án lives in `docs/overview/`. Write Vietnamese. One function per turn.

This folder is not `docs/report/` and not `docs/specs/`. Do not put an owner chapter here. Do not rewrite a database file.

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

Set trạng thái dán to `Sẵn sàng dán` only when `unipass-review` concluded `KHỚP SPEC`. Otherwise leave `Chưa khớp spec`.

## What a sentence may say

- A behavior sentence cites a spec section, a database path, or an Answer cell.
- An integer is copied from that source. Do not multiply a fare into a new expected number.
- A function name, file path, input, output, and error come from `PLAN.md` and the code just written.
- A missing section becomes the sentence `Spec không nêu phần này.` Do not fill it with a likely rule.
- Do not paste a whole class. A short excerpt is allowed only for the formula the spec already states, with the existing citation comment.

## Paste map

| Đồ án | File | Mục lục tương ứng theo template.md |
|---|---|---|
| Mở đầu | `docs/report/01-mo-dau.md` | Bối cảnh, mục tiêu ABT, phạm vi 3 module |
| Chương 1. Bài toán và công nghệ | `docs/overview/chuong-1-co-so/` | 1.1 Khảo sát, 1.2 Mô tả bài toán, 1.3 Tính cấp thiết, 1.4 Công nghệ Server/Web/DB |
| Chương 2. Phân tích và thiết kế | `docs/overview/chuong-2-phan-tich-thiet-ke/` | 2.1 Yêu cầu chức năng, 2.2 Nghiệp vụ/Hệ thống, 2.3 Phân tích tĩnh/động, 2.4 Lớp thiết kế & CSDL. When the function has UC / sequence / class / ERD, update `docs/specs/<owner>/uc/*.uc.json` and run skill `unipass-uc-vpp` so chapter 2 embeds Visual Paradigm PNGs, not Mermaid |
| Chương 3. Cài đặt và thử nghiệm | `docs/overview/chuong-3-cai-dat-kiem-thu/` | 3.1 Kiến trúc, 3.2 Cài đặt Server API, 3.3 Cài đặt Client UI, 3.4 Test cases, 3.5 Giao diện kết quả |
| Kết luận | `docs/report/06-ket-luan.md` | Kết quả, hạn chế, hướng phát triển |

The three-chapter split is the paste target for a system that was built. Each file opens with what the reader will see and closes with one `Kết đoạn` sentence.

## References

| Item | Source |
|---|---|
| Who owns the function | `docs/report/00-phan-cong.md` |
| Requirement shape already in this repo | ISO/IEC/IEEE 29148:2018, via `docs/specs/template/srs.md` |
| Process | `docs/agent/orchestrator.md` |
| Template | [template.md](template.md) |
