# Run modes

| Mode | Who | Preconditions | Notes |
|---|---|---|---|
| **feature** | One prompt naming a function/screen | Code + docs readable | Full pipeline: discover → QA → TC md → `approve tc` → Playwright + red-ring evidence → fill `docs/testing/TC-*.md`. See [feature-auto-mode.md](feature-auto-mode.md). |
| **gate** | `unipass-verify` after `approve 3` | `TEST.md`, `PLAN.md`; code from step 3 | Encode T + run + fill Result **before** overview/`KHỚP SPEC`. No `DELIVERY.md` required. |
| **dev** | Dev prompt while coding | `approve 3` recorded **or** human says run now; `TEST.md`+`PLAN.md` | Fast feedback. Same labels. Do not claim gate done. |
| **rerun** | After task closed | `TEST.md`+`PLAN.md` (legacy OK; `DELIVERY.md` optional) | Re-run commands + `test-report.mjs --write`. Detect regressions (was `Đạt`, now `Không đạt`). |

Never use empty Result to mean “not run”. Use `Chưa test` / `Lỗi chạy` / `Chờ người chạy`.

## Detecting mode from the prompt

| User says | Mode |
|---|---|
| `feature …`, `auto test cho …`, `thực hiện auto test …` (no Jira key required) | **feature** |
| `unipass-automation-test UNI-28` / called from `unipass-verify` | **gate** |
| `… --dev` / “chạy T để feedback” after approve 3 | **dev** |
| `… rerun` / “chạy lại T” | **rerun** |

If both a Jira key and “auto test chức năng” appear, prefer **feature** for the named screen and keep gate files untouched unless the human also asked to update `.vibe/<key>/TEST.md`.

## Feature human phrases

| Phrase | Meaning |
|---|---|
| (filled Answer cells / chat answers) | Unblocks Phase 2 TC generation |
| `approve tc` / `đồng ý TC` | Unblocks Phase 3 script generation |
| “sửa TC …” without approve | Update TC file; stay waiting for `approve tc` |

## Gate rule (CLAUDE.md)

Do **not** write `KHỚP SPEC` or “Sẵn sàng dán” while any Generated case is `Chưa test`, `Lỗi chạy`, or `Không đạt`. `Chờ người chạy` alone does not block docs, but chapter 3 must list those rows as awaiting human.

**feature** mode never writes `KHỚP SPEC` for a Jira task by itself.

## Prompt samples

```text
unipass-automation-test feature miễn giảm
Hãy thực hiện auto test cho chức năng mua vé liên thông
```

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
