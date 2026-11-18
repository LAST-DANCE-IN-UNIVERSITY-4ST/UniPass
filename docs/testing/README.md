# Auto test UniPass — hướng dẫn dùng

Skill agent: `unipass-automation-test` (đủ pipeline feature + gate). File này dành cho **người chạy / duyệt**, không cần đọc hết skill.

---

## Hai cách dùng

| Cách | Khi nào | Bạn làm gì |
|---|---|---|
| **Feature** (auto test chức năng) | Muốn test một màn / journey (mua vé, cổng, ví…) | Chat với agent theo prompt bên dưới; duyệt QA + TC |
| **Gate** (task Jira) | UniBot bước 4 / `approve 3` xong | Agent encode T trong `.vibe/<KEY>/TEST.md` và chạy — không dùng flow này cho “auto test chức năng” thường ngày |

Phần còn lại của README = **feature** (hay dùng nhất).

---

## Chuẩn bị môi trường (trước khi bảo agent chạy)

1. BE + DB healthy (`unipass start` hoặc compose đã lên, server `:8080`).
2. FE: `cd frontend && npm run dev` — thường **`http://localhost:3001`** (không nhầm Docker `:3000`).
3. `.env`: `CORS_ALLOWED_ORIGINS` có `http://localhost:3001`.
4. Đăng ký OTP: Mailpit (`:8025`) nếu journey có register.
5. `PAYMENT_DIRECT_TOPUP_ENABLED=false` → agent/fixture SQL nạp ví (`fundViaDocker`), không cần bật ZaloPay.

---

## Các bước auto test (feature)

```text
Bạn  →  Agent đọc code/docs
     →  (nếu mơ hồ) bảng QA — bạn điền Answer
     →  Agent gen docs/testing/TC-<slug>.md
     →  Bạn: approve tc
     →  Agent gen frontend/e2e/<slug>.spec.ts + evidence khoanh đỏ
     →  Agent chạy Playwright headed (Chrome mở) → điền Result + link PNG
```

| Bước | Ai | Việc | Chặn đến khi |
|---|---|---|---|
| 0 | Agent | Đọc `docs/overview`, SRS, database, code; tóm tắt hành vi | — |
| 1 | Bạn + Agent | Bảng QA nếu còn mơ hồ (role, oracle, stub vs API thật…) | Mọi ô **Answer** đã điền |
| 2 | Agent | Tạo/ cập nhật `docs/testing/TC-<slug>.md` (cột Result trống) | Bạn gõ **`approve tc`** hoặc **`đồng ý TC`** |
| 3 | Agent | Gen `frontend/e2e/<slug>.spec.ts`; screenshot khoanh đỏ (`shotHighlighted`) | — |
| 4 | Agent | Chạy **headed** (mở Chromium, slowMo); điền Result / Bằng chứng / Lần chạy + PNG dưới `docs/testing/evidence/` | — |

### Prompt mẫu

```text
Hãy thực hiện auto test cho chức năng mua vé tháng + thẻ ảo + tap-in/out
```

hoặc:

```text
unipass-automation-test feature miễn giảm ưu tiên
```

### Cụm từ bạn cần nhớ

| Bạn gõ | Ý nghĩa |
|---|---|
| (trả lời bảng QA) | Mở bước gen TC |
| `approve tc` / `đồng ý TC` | Cho phép gen script + chạy |
| “sửa TC …” (chưa approve) | Agent sửa file TC, vẫn chờ `approve tc` |

`ok` / `tiếp tục` **không** thay `approve tc`.

---

## Khi Chrome mở (Phase 4)

- Agent chạy: `cd frontend && npm run test:e2e:headed:report -- e2e/<slug>.spec.ts`
- Cửa sổ Chromium **mở ra**, tự click; đừng đóng giữa chừng.
- Fail → sửa spec (≤3 vòng lỗi test) → chạy lại từ đầu (browser mới).
- Headless chỉ khi bạn xin, hoặc máy không có display.

Tự chạy lại (không qua agent):

```bash
cd frontend
PLAYWRIGHT_BASE_URL=http://localhost:3001 npm run test:e2e:headed:report -- e2e/<slug>.spec.ts
```

**Không** gõ `npx playwright` từ root repo (lệch version).

---

## Đọc kết quả

File TC: `docs/testing/TC-*.md`

| Result | Nghĩa |
|---|---|
| `Đạt` | Assertion đúng Expected; có bằng chứng |
| `Không đạt` | Chạy được nhưng sai Expected (thường là lỗi product) |
| `Lỗi chạy` | Timeout, env, compile… |
| `Chưa test` | Chưa có `test()` mang mã đó |
| `Chờ người chạy` | Thủ công / SPECS cấm Playwright |

Evidence: `docs/testing/evidence/<id>-<timestamp>/` (PNG khoanh đỏ).

Ví dụ đã chạy: [`TC-mua-ve-the-ao-tap-in-out.md`](TC-mua-ve-the-ao-tap-in-out.md).

---

## Skill đã đủ gì?

Có — skill `unipass-automation-test` cover:

- Feature: QA → TC → `approve tc` → Playwright + evidence đỏ → điền Result  
- Gate/dev/rerun: encode T + `test-report.mjs` ghi `.vibe/.../TEST.md`  
- Headed mặc định (feature), preflight trap (CORS 3001, nạp ví SQL, fraud rule, `/home`, stub camera, `deviceSeq`…)

Chi tiết kỹ thuật cho agent:  
`.cursor/skills/unipass-automation-test/` (`SKILL.md`, `references/feature-auto-mode.md`).  
E2E helpers: `frontend/e2e/README.md`.

Feature **không** đồng nghĩa UniBot `KHỚP SPEC` / bước 4 Jira — đó là gate riêng.
