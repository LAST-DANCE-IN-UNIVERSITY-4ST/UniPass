---
name: unipass-review
description: Review one UniPass function against its spec, the locked business rules, the layered backend convention, and its test results. Use before the human confirms step 3 or step 4, and when reading or writing a function spec. Asks the human before judging any money rule, state change, approval, or other critical code, proposes missing business cases, and never reports a match without a recorded test result.
---

# Review against the spec

Run this before asking the human to confirm step 3 or step 4. For screens, run the step 3 review only after the human has approved them (`approve ui`, `docs/agent/orchestrator.md` §Step 3a); a UI change reopens the review for the touched files. A review does not approve the gate and does not edit production code. Step 1 only inserts the empty section 6 (`CHƯA CÓ MÃ`).

Goal: find real defects and real gaps, not style. A finding without evidence is noise. A silent assumption is a bug in the review.

## 1. Read, in this order

`SPECS.md` → `PLAN.md` → `TEST.md` → the three `docs/overview/` files for this function → the production files `PLAN.md` names → the test files and the recorded results. Also read the `docs/database/` files the spec cites, and `docs/specs/architecture/03-giao-dien-module.md` when the function crosses modules.

Quote every claim as `path:line`. Never review from memory. Never read `.env` or any secret.

## 2. Classify risk, then ask before judging

Mark each function and each branch as **CRITICAL** or normal.

CRITICAL = it moves or computes money (fare, hold, release, top-up, refund, allocation, settlement, DTi, deduction, rounding), changes who may do what (login, session, role, maker-checker approval, ownership of a wallet or ticket), decides eligibility (concession, age, Ring 1 free fare, period ticket validity), repeats safely (idempotency key, retry, double tap), or writes the ledger. A drop, rename or move of a table or column is CRITICAL too (schema change rule): ask the human why before any verdict.

For every CRITICAL item, before you write any verdict, ask the human. Ask when any of these is true:

- The spec has no sentence for a branch the code has (extra rule, default, fallback, rounding, limit).
- The code has no branch for a sentence in the spec.
- Two sources disagree (spec vs `docs/database/` vs locked figure vs code).
- A boundary is implied but not stated (age 60, exactly 0 VND, expiry second, a tie, an empty list, a second tap, a negative or null amount).
- The behavior depends on concurrency, time, or order (two taps, two approvers, retry after timeout, hold then release).
- The answer cell is empty or says `[Q#]` in `docs/database/README.md`.

Ask in Vietnamese, in one table, then stop. Do not choose an answer, do not soften a rule, do not decide a rounding step. Copy the human's words when they answer.

```markdown
| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Hoàn phần thừa khi xuống xe | docs/database/05-account-wallet.md §4.5 | WalletServiceImpl.java:88 | Làm tròn phần hoàn thế nào? | Số nguyên, không làm tròn (khớp README §3) |
```

Normal items do not need a question. Review them from the spec and the rule files and report findings.

If the human has not answered a CRITICAL question, the verdict cannot be `KHỚP SPEC`. Put the question in the report and stop at that step.

## 3. Check

Run every group. The detailed defect patterns, with what to look for in this repo, are in [references/checklist.md](references/checklist.md). Read it for the groups that apply to the function.

| Nhóm | Câu hỏi chính |
|---|---|
| A. Trace spec | Does every behavior sentence in `SPECS.md` map to code and to a `TEST.md` row, and does every branch in the code map to a sentence? |
| B. Nghiệp vụ đã chốt | Do fare, cash rounding, hold/release, period ticket, one active card, Ring 1, concession, two-level approval, and the AI rule still hold? Are the locked figures untouched? |
| C. Tiền | Is money `long` VND everywhere, with no float, no hidden rounding, no overflow, no negative or null? |
| D. Kiến trúc layered | Does each class sit in the right layer and call only downward? Is the formula in one place? Does every entity-to-DTO conversion go through a MapStruct mapper in `mapper/` (`unipass-spring-boot`)? A hand-written `toResponse`, `toXxxResponse`, or a `.builder()` copying entity fields in `service`/`service.impl` is **Major**, not Minor — the exceptions are a pure type change, JSON serialization, a `.builder()` assembling already-mapped DTOs, or a field that never came from an entity. |
| E. Giao dịch và đồng thời | Is each business action one transaction, safe under retry and two writers? Does an exception roll back state that must stay? |
| F. Bảo mật | Is the caller authenticated, is the resource theirs, are secrets and personal data out of logs and responses? |
| G. Dữ liệu | Are migrations in P0, are keys and indexes right, are queries free of N+1? |
| H. Lỗi và log | Is the HTTP code from the rule table, is the message from `ResponseMessage`, is the audit row written without leaking data? |
| I. Test | Do the tests encode spec behavior (not the code's output), include boundary and failure cases, and carry a recorded result? |
| J. Thiếu sót nghiệp vụ | What realistic case does neither the spec nor the code handle? (See section 4.) |

## 4. Propose what is missing

After the checks, list gaps that would make the product wrong or fragile in the demo path (register, buy or top up, tap in and out, hold and release, DTi split, two approvals, suggest a ticket, one fraud alert). Examples to look for: double tap and retry, missed tap-out, expired or inactive card, insufficient balance and overdraft limit, concurrent top-up and hold, refund after a split, approval by the same person, concession expiry mid-month, time zone and day boundary for Ring 1 dates, replay of an old request.

For each gap give: what fails, which spec or database file is silent, a concrete proposal, cost (S/M/L), and whether it fits P0 and 20/11. Mark it `Đề xuất`, never as a defect. Do not add tables outside P0. Do not add the proposal to the code. Offer to turn it into a Question row in `SPECS.md` at step 1 of a follow-up task. Keep to the five most valuable.

## 5. Findings

Each finding has: id, severity, status, location, spec source, scenario, fix.

| Severity | Meaning |
|---|---|
| Blocker | Wrong money, wrong approval, data loss, security hole, or a locked figure changed. |
| Major | Wrong behavior in a realistic case, or a missing branch the spec requires. |
| Minor | Correct but fragile, unclear, or against the convention. |
| Nit | Style. Report only when asked. |

| Status | Meaning |
|---|---|
| Xác nhận | You read the code and can state the input and the wrong output. |
| Nghi ngờ | The pattern looks wrong but you could not confirm it. Say what would confirm it. |

A scenario names real inputs and the wrong result. If you cannot, the status is `Nghi ngờ`. Do not pad the list: one confirmed Blocker beats ten nits. Group repeats of one defect into one finding.

## 6. Verdict

Use one token and no synonym.

| Token | When |
|---|---|
| `CHƯA CÓ MÃ` | Step 1. There is nothing to trace. |
| `CHƯA CHẠY TEST` | Step 3. The static reading is done, no Blocker found, tests are forbidden until `approve 3`. |
| `KHỚP SPEC` | Step 4. Every behavior sentence traces to code, every generated case and the unit-test run passed, no open Blocker or Major, and every CRITICAL question has an answer. |
| `KHÔNG KHỚP` | A behavior sentence has no code, a locked number changed, a case failed, a Result cell is empty at step 4, or a Blocker is confirmed. |

`KHỚP SPEC` is forbidden at step 3. An empty Result is not a pass. Do not edit an expected value so the verdict turns green. A `Nghi ngờ` Blocker keeps the verdict at `CHƯA CHẠY TEST` (step 3) or `KHÔNG KHỚP` (step 4) until it is confirmed or cleared.

## 7. Where the result goes

1. `SPECS.md` section 6, using the template below.
2. The trace table in chapter 3 of the overview, copied from section 6 in the same turn.
3. The chat message to the human, before the sentence that asks for `approve 3` or `approve 4`.

## SPECS.md section 6

Keep the existing table shapes. The blocks after `Ghi chú` are new and may stay empty at step 1.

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

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Căn cứ spec | Căn cứ mã | Câu hỏi | Trả lời |
|---|---|---|---|---|---|---|

### 6.2 Phát hiện

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|

### 6.3 Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
```

## Message to the human

Write in Vietnamese. Keep the headings. List each failed, untraced, or unanswered row. Do not collapse them into "some issues". Put open questions first: the human must answer them before approving.

```markdown
## Đối chiếu — <tên chức năng>

Đã đọc: <SPECS, PLAN, TEST, file mã, file overview, file test>

Kết luận: `<TOKEN>`

### Cần anh/chị xác nhận trước
<Bảng câu hỏi 6.1 chưa có trả lời, hoặc «Không có».>

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Đạt / Không đạt | |
| Logic khớp spec | Đạt / Không đạt / Chưa có mã | |
| Ca trong TEST.md | Chưa chạy / Đạt hết / Có ca lỗi | |
| Unit test | Chưa chạy / Đạt / Lỗi | |

### Phát hiện
<Bảng 6.2, Blocker trước, hoặc «Không có».>

### Đề xuất bổ sung
<Tối đa năm dòng từ 6.3, hoặc «Không có».>

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|

<Một câu: mã khớp những câu nào, lệch câu nào, test đã chạy chưa.>
```

After that, ask for the approval phrase of the current step only. If a CRITICAL question or a Blocker is open, say the approval cannot be given yet and stop.

## References

| Item | Source |
|---|---|
| Checklist of defect patterns | [references/checklist.md](references/checklist.md) |
| What a review looks for | https://google.github.io/eng-practices/review/reviewer/looking-for.html |
| Dependency direction | https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html |
| Spring transactions | https://docs.spring.io/spring-framework/reference/data-access/transaction.html |
| Process | `docs/agent/orchestrator.md` |
