# Run modes

| Mode | Who | Preconditions | Notes |
|---|---|---|---|
| **gate** | `unipass-verify` after `approve 3` | `TEST.md`, `PLAN.md`; code from step 3 | Encode T + run + fill Result **before** overview/`KHỚP SPEC`. No `DELIVERY.md` required. |
| **dev** | Dev prompt while coding | `approve 3` recorded **or** human says run now; `TEST.md`+`PLAN.md` | Fast feedback. Same labels. Do not claim gate done. |
| **rerun** | After task closed | `TEST.md`+`PLAN.md` (legacy OK; `DELIVERY.md` optional) | Re-run commands + `test-report.mjs --write`. Detect regressions (was `Đạt`, now `Không đạt`). |

Never use empty Result to mean “not run”. Use `Chưa test` / `Lỗi chạy` / `Chờ người chạy`.

## Gate rule (CLAUDE.md)

Do **not** write `KHỚP SPEC` or “Sẵn sàng dán” while any Generated case is `Chưa test`, `Lỗi chạy`, or `Không đạt`. `Chờ người chạy` alone does not block docs, but chapter 3 must list those rows as awaiting human.

## Prompt samples

```text
unipass-automation-test UNI-28
```

```text
unipass-automation-test UNI-28 --dev
Run T cases for feedback; update TEST.md via test-report.mjs
```

```text
unipass-automation-test UNI-28 rerun
```
