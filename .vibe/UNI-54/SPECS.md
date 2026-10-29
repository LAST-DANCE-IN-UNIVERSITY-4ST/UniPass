# Spec: UNI-54 — Duyệt giao diện trước khi chạy eslint, test khi code frontend

Status: `APPROVED`
Database: không liên quan (task chỉ sửa skill, rule, tài liệu quy trình agent)
P0: không áp dụng (không có bảng, không có mã sản phẩm). Phạm vi xác nhận ở Q1

## 1. Behavior

### 1.1 Quy trình hiện tại (trích nguồn)

1. Bước 3 code đúng các file trong `PLAN.md`, không chạy test, rồi chạy `unipass-review` và dừng chờ `approve 3` (`docs/agent/orchestrator.md` §Step 3; `AGENTS.md` §Step 3).
2. Bước 4 thêm và chạy ca sinh từ `TEST.md`, rồi unit test, rồi viết `docs/overview/` (`docs/agent/orchestrator.md` §Step 4).
3. UniBot auto mode tự qua bước 2 và 3 sau `approve 1`, chỉ dừng lại ở cuối bước 4 (`approve 4`); phase 3 chỉ dừng khi có câu CRITICAL, Blocker, hoặc file ngoài plan (`.claude/skills/unibot/SKILL.md` §Flow; `.cursor/rules/unipass-orchestrator.mdc` dòng 16).
4. Skill design system yêu cầu sau khi code: "Run the available lint, type-check, tests, and build commands" (`.claude/skills/unipass-design-system/SKILL.md` §10) và chạy `check-design-tokens.mjs` "after every frontend change" (§Check).
5. Skill frontend có Quick checks: `check-i18n.mjs` sau khi sửa từ điển, `check-design-tokens.mjs` (`.claude/skills/unipass-frontend/SKILL.md` §Quick checks).
6. Hook chặn ghi code khi `awaitingApproval: true`, chặn lệnh test (`vitest`, `playwright`, `npm test`) trước `approvedThrough >= 3`; không chặn `eslint`, `tsc`, `next build` (`.cursor/hooks/gate-step.mjs` dòng 54–80).
7. Khi người dùng đổi hướng: "update the files of the current step, keep `awaitingApproval: true`, and ask again" (`docs/agent/orchestrator.md` §Approval gate). Không có quy định riêng cho chỉnh giao diện.

### 1.2 Vấn đề quan sát được

- Không có điểm dừng nào cho người dùng **xem màn hình** trước khi agent chạy kiểm tra và viết test. Ở auto mode, bước 3 tự chuyển sang bước 4, nên người dùng thường chỉ thấy giao diện khi test đã viết xong (mục 1.1.3).
- Mỗi lần chỉnh giao diện, agent chạy lại cả chuỗi tsc → eslint → i18n → token → toàn bộ test → có lúc `next build`:
  - `.vibe/UNI-44/SESSION.md`: 6 lượt "ui change" ở bước 4 (19:35 → 20:25), mỗi lượt chạy lại tsc, lint, token, 110/110 test; lượt 19:35 chạy cả `next build`.
  - `.vibe/UNI-14/SESSION.md`: 4 lượt "ui change"/"spec change" ở bước 4, mỗi lượt chạy lại test (60–93 ca), tsc, lint, i18n, token; hai lượt chạy `next build`.
- Ở bước 3 agent đã chạy tsc, lint, `next build` trước khi người dùng thấy màn (`.vibe/UNI-44/SESSION.md` dòng 26; `.vibe/UNI-14/SESSION.md` dòng 29, 32), dù orchestrator không yêu cầu; nguồn là design-system §10 (mục 1.1.4).
- Chỉnh giao diện trong lúc `awaitingApproval: true` thì hook chặn ghi code (mục 1.1.6), agent phải tự hạ cờ; quy trình không nói cách làm.

### 1.3 Hướng giải quyết người dùng đưa ra (lời người dùng)

"Chỉnh lại workflow sau khi code giao diện các màn trước → hỏi user confirm đúng yêu cầu chưa → nếu chưa đồng ý: yêu cầu user prompt chỉnh → nếu đồng ý → chạy eslint → viết test, etc.. sau"

Chi tiết cách gắn vào quy trình 5 bước chờ trả lời Q2–Q9.

## 2. Out of scope

- Không đổi bước 1, 2, 5 và cách thiết kế `TEST.md` ở bước 2.
- Không đổi luồng task chỉ có backend (Spring Boot, FastAPI).
- Không thêm thư viện hay công cụ mới (chụp màn hình tự động, visual regression).
- Không sửa mã sản phẩm dưới `frontend/`, `server/`, `api/`.

## 3. Data

Không đọc hay ghi bảng nào. File dự kiến sửa: xem Q9.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | Memory UNI-11 (task chỉ sửa tài liệu); `docs/agent/orchestrator.md` §Step 2–4 | Task chỉ sửa skill/rule/tài liệu agent, không có mã sản phẩm, không có test chạy được ngoài `sync-claude-rules --check` và so sánh `.claude/skills` với `.cursor/skills`. Đề xuất: sau `approve 1` agent sửa file luôn (bỏ `PLAN.md`, `TEST.md` chính thức), chạy hai kiểm tra trên, cho xem diff, chờ `approve 4`, rồi stage và chờ bạn commit (`approve 5`). Đồng ý bỏ bước 2–3 như vậy không? | "Còn lại các Q/A khác duyệt" (29/10/2026): theo đề xuất |
| Q2 | `.claude/skills/unipass-frontend/SKILL.md`, `unipass-nextjs/SKILL.md`; `docs/agent/orchestrator.md` | Điểm duyệt giao diện áp dụng cho task nào? Đề xuất: mọi task mà `PLAN.md` có file dưới `frontend/**` (có màn hình). Task trộn backend + frontend: phần backend giữ nguyên, điểm duyệt chỉ áp dụng phần màn hình. | "Còn lại các Q/A khác duyệt" (29/10/2026): theo đề xuất |
| Q3 | `docs/agent/orchestrator.md` §Approval gate, §Step 3; `unibot/SKILL.md` §Flow | Điểm dừng nằm đâu và câu duyệt là gì? **(A, đề xuất)** Thêm bước con **3a – Duyệt giao diện** trong bước 3 với câu riêng `approve ui` / `đồng ý giao diện`; sau đó mới chạy kiểm tra tĩnh + `unipass-review`, rồi `approve 3` như cũ (UniBot auto: tự qua bước 4 như cũ, nhưng **luôn dừng** ở 3a). **(B)** Dùng lại `approve 3` với nghĩa "giao diện đúng + đã đọc code"; eslint và review chuyển sang đầu bước 4. **(C)** Phương án khác do bạn nêu. | "Còn lại các Q/A khác duyệt" (29/10/2026): A |
| Q4 | `.cursor/hooks/gate-step.mjs` dòng 54–80 | Hook có cần đổi không? **(A, đề xuất)** Không đổi hook: trong lúc chờ duyệt giao diện giữ `awaitingApproval: false` (bước 3 vốn cho sửa code), ghi thêm trường thông tin `"ui": "pending" \| "approved"` vào `agent-gate.json` và một dòng `SESSION.md` mỗi lượt chỉnh; skill cấm chạy eslint/tsc/build/test khi `ui` chưa `approved`. **(B)** Sửa hook để chặn thật `eslint`, `tsc`, `next build`, test khi `"ui": "pending"`. | "Còn lại các Q/A khác duyệt" (29/10/2026): A |
| Q5 | `frontend/package.json` (`dev: next dev`); `CLAUDE.md` §Safety | Trước khi hỏi duyệt, ai mở màn hình? **(A, đề xuất)** Agent kiểm tra cổng dev (mặc định 3000); nếu chưa chạy thì tự chạy `npm run dev` ở nền trên máy này; báo danh sách route cần xem, tài khoản/vai trò để vào màn, kích thước màn (desktop ≥1024px / mobile 360–440px theo `unipass-responsive-ui`). **(B)** Agent không chạy gì, chỉ liệt kê route; bạn tự chạy `npm run dev`. Trước khi hỏi, agent có được chạy gì không (ví dụ không chạy gì cả, hay chỉ xem lỗi biên dịch trên log dev server)? | "Đảm bảo code không lỗi + chạy được sau đó thông báo cho user, user tự "npm run dev" rồi check" (29/10/2026). Lệnh cụ thể để "không lỗi + chạy được": xem Q11 |
| Q6 | `unipass-design-system/SKILL.md` §Check, §10; `unipass-frontend/SKILL.md` §Quick checks | Sau khi bạn duyệt giao diện, thứ tự kiểm tra đề xuất: `tsc --noEmit` → `npm run lint` → `check-i18n` → `check-design-tokens` → `unipass-review` → (`approve 3` / auto) → bước 4: ca `TEST.md` → unit test → `next build` **chỉ một lần** cuối bước 4 → docs. Bỏ việc chạy `next build` ở bước 3 và sửa câu "after every frontend change" / "Run lint, type-check, tests, build" trong design-system cho khớp. Đồng ý không, hay muốn bỏ/thêm lệnh nào? | "Còn lại các Q/A khác duyệt" (29/10/2026): theo đề xuất. Lệnh chạy trước khi duyệt giao diện theo Q5: xem Q11 |
| Q7 | `.vibe/UNI-44/SESSION.md` dòng 29–34; https://vitest.dev/guide/cli (`vitest related`) | Nếu bạn yêu cầu chỉnh giao diện **sau** khi đã duyệt (ví dụ đang ở bước 4, test đã viết): **(A, đề xuất)** quay về 3a: dừng chạy test, sửa, chờ bạn duyệt lại; sau khi duyệt chỉ chạy eslint trên file đã đổi + `vitest related <file đã đổi>`; toàn bộ test + `next build` chạy một lần trước khi xin `approve 4`. **(B)** Chạy lại toàn bộ như hiện nay. `vitest related` là lệnh có sẵn của Vitest (đã duyệt), không phải gói mới, có dùng được không? | "Còn lại các Q/A khác duyệt" (29/10/2026): A, dùng `vitest related` |
| Q8 | Lời người dùng mục 1.3 ("code giao diện các màn trước") | Task nhiều màn: **(A, đề xuất)** code hết các màn trong `PLAN.md` rồi hỏi một lần bằng bảng mỗi màn một dòng (route, vai trò, trạng thái cần xem: rỗng/lỗi/đang tải); bạn duyệt hoặc chỉnh từng màn; chỉ chạy kiểm tra khi mọi màn đã duyệt. **(B)** Code và hỏi từng màn một. | "Còn lại các Q/A khác duyệt" (29/10/2026): A |
| Q9 | Kết quả Grep `approve 3\|approve 4\|auto-advance` và các skill frontend | File dự kiến sửa (bản `.claude` và `.cursor` giống nhau): `docs/agent/orchestrator.md`; `AGENTS.md`; `CLAUDE.md` (dòng UniBot "stops again for approve 4"); `README.md` dòng 245; `.cursor/rules/unipass-orchestrator.mdc`, `unipass-frontend.mdc`, `unipass-nextjs.mdc` → chạy `sync-claude-rules.mjs`; skills `unibot`, `unipass-implement`, `unipass-verify`, `unipass-frontend`, `unipass-design-system` (§Check, §10, §11), `unipass-review` (thời điểm review tĩnh cho frontend); `.claude/agents/unibot.md`. Thêm `.cursor/hooks/gate-step.mjs` chỉ nếu Q4 chọn B. Danh sách này đủ chưa, có file nào không được sửa (ví dụ `CLAUDE.md`, `AGENTS.md`)? | Hỏi lại (29/10/2026): A sửa tất cả, hay B không đụng `CLAUDE.md`, `AGENTS.md`, `README.md`. Trả lời: "Q9: duyệt đề xuất A" |
| Q10 | `.cursor/agent-gate.json` | Gate đang giữ `{"task":"UNI-46","step":1,"awaitingApproval":true,"mode":"auto"}`; thư mục `.vibe/UNI-46/` không có trên nhánh này. Đặt lại gate cho UNI-54 (chế độ manual) không? UNI-46 khôi phục được từ `SESSION.md` trên nhánh của nó. | "Còn lại các Q/A khác duyệt" (29/10/2026): đặt lại cho UNI-54, manual |
| Q11 | Answer Q5, Q6; `.cursor/hooks/gate-step.mjs` (không chặn `tsc`, `eslint`, `next build`) | Q5 yêu cầu "code không lỗi + chạy được" trước khi báo bạn, nhưng Q6 để `tsc`, eslint sau khi duyệt giao diện. Trước khi báo bạn xem màn, agent chạy gì? **(A, đề xuất)** Chỉ `npx tsc --noEmit` (bắt lỗi kiểu, import sai, vài giây đến vài chục giây); lỗi cú pháp/biên dịch còn lại `next dev` sẽ hiện khi bạn mở màn. eslint, i18n, token để sau khi duyệt. **(B)** `tsc --noEmit` + `check-i18n` (thiếu khóa dịch làm màn hiện sai chữ). **(C)** `next build` (chắc chắn chạy được nhất nhưng chậm nhất, đúng là việc đang muốn bớt). | "Q11: Duyệt đề xuất A" (29/10/2026) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Next.js App Router, Vitest, Playwright | tool | https://nextjs.org/docs/app/guides/testing/vitest | Đã duyệt 2026-10-07 | approved |
| Vitest CLI (`vitest related`) | tool | https://vitest.dev/guide/cli | Q7 | approved |

## 6. Đối chiếu spec

Skill: `unipass-review`. Step 1 sets the verdict to `CHƯA CÓ MÃ` and leaves the trace empty. Do not write Đạt before tests have run.

Kết luận: `KHỚP SPEC` (theo Q1: task không có mã sản phẩm, không có `TEST.md`; hai kiểm tra thay thế đều đạt)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q2 chỉ task có `frontend/**` | `docs/agent/orchestrator.md` §Step 3a câu đầu; `unipass-implement` mục 8; `.cursor/rules/unipass-orchestrator.mdc` | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q3 bước con 3a, câu `approve ui` / `đồng ý giao diện`, không tăng `approvedThrough`; UniBot luôn dừng | `orchestrator.md` §Approval gate (câu duyệt), §UniBot auto mode, §Step 3a; `unibot/SKILL.md` Flow 3a, mục dừng 7; `.claude/agents/unibot.md`; `AGENTS.md`; `CLAUDE.md`; `README.md` | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q4 không đổi hook, `"ui": "pending" \| "approved"`, `awaitingApproval: false` | `orchestrator.md` bảng gate + đoạn dưới JSON, §Step 3a mục 3; `AGENTS.md` bảng gate; hook không sửa | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q5 + Q11 trước khi báo chỉ chạy `npx tsc --noEmit`; người dùng tự `npm run dev` | `orchestrator.md` §Step 3a mục 2, 4; `unipass-implement` mục 8; `unipass-frontend` §UI review first; `unipass-design-system` §10; `unipass-nextjs.mdc` | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q6 thứ tự sau duyệt: lint → i18n → token → review; `next build` một lần cuối bước 4 | `orchestrator.md` §Step 3a mục 6, §Step 4 mục 4; `unipass-verify` mục 5; `unipass-review` §mở đầu; `unipass-design-system` §Check, §10, §11; `unipass-frontend` Quick checks; `unipass-frontend.mdc`, `unipass-frontend-i18n.mdc` | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q7 chỉnh UI sau duyệt: về 3a, `npx eslint` + `npx vitest related --run` file đổi; full test + build một lần trước `approve 4` | `orchestrator.md` §Step 3a đoạn cuối; `unipass-verify` mục 5; `unibot/SKILL.md` mục 7; `unipass-nextjs.mdc`; `AGENTS.md` §Step 3a | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q8 code hết các màn rồi hỏi một lần, bảng mỗi màn một dòng | `orchestrator.md` §Step 3a mục 1, 4, 6 | Đọc diff | Bỏ qua (Q1) | Đạt |
| Q9 sửa đủ các file | 4 rule `.mdc` (+ `.claude/rules` sinh lại), 6 skill × 2 bản, `.claude/agents/unibot.md`, `orchestrator.md`, `AGENTS.md`, `CLAUDE.md`, `README.md` | `git status` | Bỏ qua (Q1) | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Bỏ qua (Q1) | Đạt: `node scripts/sync-claude-rules.mjs --check` exit 0; `.claude/skills` và `.cursor/skills` giống nhau (so hash từng file) |
| Logic | Bỏ qua (Q1) | Đạt: đối chiếu Q2–Q11 ở bảng trên |
| Ca trong TEST.md | Không có (Q1) | Không có (Q1) |
| Unit test | Không có (Q1) | Không có (Q1) |

Ghi chú: `.claude/settings.json` có thêm quyền `Edit(/.claude/skills/unipass-frontend/**)` do người dùng bấm cho phép trong phiên này, không thuộc task, không stage. `.cursor/agent/orchestrator.md` chỉ là trang trỏ tới `docs/agent/orchestrator.md`, không cần sửa.
