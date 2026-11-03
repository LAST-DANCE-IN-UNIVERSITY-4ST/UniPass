# Fix loop (max 3 rounds)

After `test-report.mjs` shows blockers, classify each failing T-id:

| Cause | Action | Result label |
|---|---|---|
| Test bug (compile, wrong setup, bad locator, flaky wait, wrong T-id in name) | Agent fixes **test** code; re-run **only** failed classes/files | Recompute via script |
| Production bug (behavior ≠ Expected, Expected matches spec) | Mark `Không đạt`; report to human; **do not** change production unless asked | `Không đạt` |
| Expected / spec doubt | **Ask human**; never edit Expected to pass | leave / ask |
| Environment (no Docker, missing `.env`) | Mark `Lỗi chạy`; give human the command | `Lỗi chạy` |

Rules:

1. Cap **3** fix rounds for test bugs (same as `CLAUDE.md` / UniBot). After 3, stop and list failures.
2. Each round: fix → re-run failed slice → `node scripts/test-report.mjs <KEY> --write`.
3. Flag **regression**: previous Result was `Đạt`, new is `Không đạt`.
4. Do not flip `Không đạt` → `Đạt` by weakening Expected or assertions.
