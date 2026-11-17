# Google Docs write policy

The commands are in `references/gdocs-tool.md`. This file adds a write plan, an approval that binds to the content, a repeat guard and a read-back. The script only adds text and never deletes (except `set-cells` on the human's request).

## 1. Write plan (step 8)

Before asking for confirmation, write `docs/report/gdocs/plan-<section-slug>.md`:

```text
Heading:   <exact heading from toc>
Commit:    <short sha>
Writes:
  1. insert-after-heading  file=docs/report/doc-sections/<n>.md        sha256=<hash>
  2. insert-after-heading  heading="DANH MỤC BẢNG BIỂU"  lines=<k>     sha256=<hash>
  3. insert-after-heading  heading="DANH MỤC HÌNH ẢNH"   lines=<k>     sha256=<hash>
  4. append-rows           heading="GIẢI THÍCH THUẬT NGỮ" rows=<k>      sha256=<hash>
Approved:  no
```

Hash with `sha256sum <file>`. The reply shows the dry run of each write and asks one question that names every write. Only after the human answers does the plan get `Approved: yes <date>`. A file whose hash changed after approval cancels the approval; show the new dry run and ask again. Approval of one section never covers another.

Keep the plan and a one-line-per-write log (`docs/report/gdocs/write-log.md`: date, heading, file, hash, result) in the repo. They name no Doc ID and no key.

## 2. Repeat guard

The script appends, so a second run duplicates. Before `--yes`:

1. `gdocs.mjs read-section --heading "<heading>"`.
2. If the first sentence of the draft is already there, stop: the write may have succeeded earlier. Go to the read-back, do not run `--yes` again.
3. After a failed or unclear run, always read the section before any retry. A table write has two steps: if the second failed, tell the human which empty table to fill or delete.

## 3. Read-back

After each `--yes`, run `read-section` on the heading and check:

- the heading text is unchanged and sits where `toc` said;
- every paragraph of the draft appears, in order, once;
- each caption is on its own line and matches the register;
- table rows are all present;
- the list and glossary lines were added once.

All match: write `WRITTEN_VERIFIED` in the log and set the register rows to `đã gửi`. Any mismatch: report it, set `WRITTEN`, do not mark the register, and propose the smallest manual fix (the script cannot delete). The model never says "đã gửi" on an API success alone.

## 4. Stop conditions

Not signed in or missing key: stop and give the setup step from `scripts/README.md`. Do not read or print `.env`. Missing approval, changed hash, a failed gate, an open `CONFLICT`: stop. Never use `--no-format` unless the human asks.
