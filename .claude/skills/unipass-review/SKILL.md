---
name: unipass-review
description: Review one UniPass function for convention, spec logic, and whether its generated test cases passed. Use when writing or reading a function spec, and when asking the human to confirm the code matches the spec. Do not report a match without a recorded test result.
---

# Review against the spec

Run this before asking the human to confirm step 3 or step 4. Step 1 only inserts the empty section below. A review does not approve the gate and does not edit production code.

Read, in this order: `SPECS.md`, `PLAN.md`, `TEST.md`, the three `docs/overview/` files for this function, and the production files `PLAN.md` names. Quote the file. Do not review from memory.

Checklist source: correctness, design, tests, and naming, as in the [Google code-review guide](https://google.github.io/eng-practices/review/reviewer/looking-for.html), applied to this repo's Dependency Rule and locked integers.

## What to check

| Hạng mục | Đạt khi |
|---|---|
| Quy ước | Dependencies point inward. The function name is the business action. Money stays an integer. The formula stays in the one backend `PLAN.md` names. Next.js does not recompute it. No table outside P0. Only files in `PLAN.md`. |
| Logic | Every behavior sentence in `SPECS.md` has a place in the code. Inputs, outputs, and errors match `PLAN.md`. Locked figures are unchanged. |
| Ca test | Every `TEST.md` row has a Result from the command in `PLAN.md`. |
| Unit test | The unit-test run table has a command and a result. Domain tests did not boot a server. |

## Verdict

Use one of these four tokens and no synonym:

| Token | When |
|---|---|
| `CHƯA CÓ MÃ` | Step 1. There is nothing to trace. |
| `CHƯA CHẠY TEST` | Step 3. The static reading is done. Tests are forbidden until `approve 3`. |
| `KHỚP SPEC` | Step 4. Every behavior sentence traces to code, and every generated case and the unit-test run passed. |
| `KHÔNG KHỚP` | A behavior sentence has no code, a locked number changed, a case failed, or a Result cell is empty at step 4. |

`KHỚP SPEC` is forbidden at step 3. An empty Result is not a pass. Do not change an expected value so the verdict becomes `KHỚP SPEC`.

## Where the verdict is written

1. `SPECS.md` section 6, using the template below.
2. The trace table in chapter 3, copied from section 6 in the same turn.
3. The chat message to the human, before the sentence that asks for `approve 3` or `approve 4`.

Step 1 writes the heading, the token `CHƯA CÓ MÃ`, and empty trace rows. It does not claim a convention pass.

## SPECS.md section 6

```markdown
## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `CHƯA CÓ MÃ` | `CHƯA CHẠY TEST` | `KHỚP SPEC` | `KHÔNG KHỚP`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | | |
| Logic | | |
| Ca trong TEST.md | Chưa chạy | |
| Unit test | Chưa chạy | |

Ghi chú: <một câu, hoặc «không»>
```

## Message to the human

Write this in Vietnamese. Keep the headings. Replace the placeholders. List each failed or untraced row; do not collapse them into "some issues".

```markdown
## Đối chiếu — <tên chức năng>

Đã đọc: <SPECS, PLAN, TEST, file mã, file overview>

Kết luận: `<TOKEN>`

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Đạt / Không đạt | |
| Logic khớp spec | Đạt / Không đạt / Chưa có mã | |
| Ca trong TEST.md | Chưa chạy / Đạt hết / Có ca lỗi | |
| Unit test | Chưa chạy / Đạt / Lỗi | |

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|

<Một câu: mã đang khớp những câu nào, lệch câu nào, test đã chạy chưa.>
```

After that paragraph, ask for the approval phrase of the current step only.

## References

| Item | Source |
|---|---|
| What a review looks for | https://google.github.io/eng-practices/review/reviewer/looking-for.html |
| Dependency Rule | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html |
| Process | `docs/agent/orchestrator.md` |
