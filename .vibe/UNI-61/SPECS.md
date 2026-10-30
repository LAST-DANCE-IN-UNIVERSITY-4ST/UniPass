# Spec: UNI-61 — Subagent `auto-review`, cập nhật docs theo review, review vòng 2 chấm điểm nhẹ

Status: `APPROVED`
Database: không đụng (cấu hình agent, không có bảng)
P0: không áp dụng (không đụng schema)

## 1. Behavior

Mỗi câu lấy từ lời giao việc của người dùng ngày 30/10/2026 (`SESSION.md`, mục Task). Chỗ tài liệu im lặng nằm ở mục Questions, không tự điền.

1. Có một subagent tên `auto-review`, đặt ở `.claude/agents/auto-review.md` và `.cursor/agents/auto-review.md`.
2. `auto-review` đọc specs và docs của task (`.vibe/<jira-key>/SPECS.md`, `PLAN.md`, `TEST.md`, `docs/overview/`, `docs/database/`) rồi review mã của task.
3. Kết quả review nằm trong một file review (tên và chỗ: Q6).
4. Khi `auto-review` review xong, một "agent docs" cập nhật tài liệu theo file review (agent docs là subagent `auto-review-docs`, cập nhật `docs/overview/`, `SPECS.md` mục 6, `docs/api/`: Q3).
5. Sau đó một subagent mới review vòng 2 và chấm điểm nhẹ (tên, thang điểm, tiêu chí: Q4).
6. Cả chuỗi chạy trước `approve 4` (chỗ chèn trong luồng bước 4: Q5).
7. Khi `REVIEW.md` có lỗi mã, UniBot sửa mã (theo `PLAN.md`), chạy lại test, rồi mới tới `auto-review-docs` (Q3).
8. Workflow được cập nhật để phản ánh chuỗi trên (file nào: Q2).

## 2. Questions

| #   | Câu hỏi                                                                                                                                                                                             | Căn cứ                                                                                                                                                                    | Lựa chọn / đề xuất                                                                                                                                                                                                                                                                                                                                                                                              | Answer                                                                               |
| --- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------ |
| Q1  | **Xung đột quy tắc.** Bốn nơi ghi "chạy inline, không tạo sub-agent, vì người phải trả lời được giữa chừng". Việc này tạo subagent. Chọn cách nào?                                                  | `docs/agent/orchestrator.md` (Execution Mode), `.claude/agents/unibot.md`, `.claude/skills/unibot/SKILL.md` (đoạn "Run inline"), `CLAUDE.md` mục "Every task: five gates" | (a) Giữ quy tắc cho UniBot, chỉ cho phép đúng các subagent review/docs của UNI-61, sửa câu quy tắc ở bốn nơi cho khớp. Subagent không hỏi người: câu hỏi CRITICAL ghi vào file review, UniBot hỏi lại. (b) Không dùng subagent thật: `auto-review` chỉ là file mô tả vai trò, UniBot đọc và chạy inline từng bước. **Đề xuất (a)** vì bạn yêu cầu subagent và quy tắc cũ chỉ lo chuyện người không trả lời được | a                                                                                    |
| Q2  | **Phạm vi file.** Tiêu đề nói "tạo skill review", nội dung nói tạo subagent và "update workflow". Tạo và sửa file nào?                                                                              | Lời giao việc; `CLAUDE.md` mục "Rules for the stack" (skills `.claude` và `.cursor` giữ giống nhau)                                                                       | Tạo: `auto-review.md` (hai chỗ) và subagent vòng 2 (Q4). Sửa workflow: `docs/agent/orchestrator.md`, `.claude/skills/unibot/SKILL.md` (và bản `.cursor/skills`), `.claude/agents/unibot.md`, bảng bước 4 trong `CLAUDE.md`. Có tạo skill mới (ví dụ `unipass-auto-review`) hay chỉ sửa `unipass-review`? **Đề xuất**: không skill mới                                                                           | Không skill mới nhé                                                                  |
| Q3  | **"Agent docs" là gì, "cập nhật theo review" là cập nhật gì?** Skill docs hiện có: `unipass-overview-docs`, `unipass-api-docs`, `unipass-gen-docs`. Review thường tìm lỗi mã.                       | `docs/agent/orchestrator.md` (bước 4 sinh `docs/overview/`)                                                                                                               | (a) Agent docs là subagent thứ hai (tên?) chạy các skill docs để sửa `docs/overview/`, `SPECS.md` mục 6, `docs/api/` cho khớp mã sau review. (b) Agent docs chính là UniBot dùng các skill docs. (c) Agent docs sửa cả mã theo finding. **Đề xuất (a), không sửa mã sản xuất** (khớp `unipass-review`). Nếu finding đòi sửa mã thì quay lại bước 3 hay UniBot sửa?                                              | a. Tên subagent docs: `auto-review-docs` (theo đề xuất). Khi review tìm ra lỗi mã, UniBot (agent sinh mã) là người sửa; subagent docs không sửa mã |
| Q4  | **Review vòng 2 và "chấm điểm nhẹ".** Tên subagent vòng 2? Thang điểm, tiêu chí? Điểm có chặn `approve 4` không?                                                                                    | Lời giao việc. Repo chưa có thang điểm nào trong `docs/agent` hay `.cursor/skills`                                                                                        | Tôi không tự đặt số. Xin bạn chọn thang (ví dụ 0 đến 10, hoặc đạt/chưa đạt), tiêu chí (ví dụ: finding vòng 1 đã xử lý, spec khớp mã, docs khớp mã), ngưỡng nếu có. **Đề xuất**: subagent mới `auto-review-round2` (ngữ cảnh mới), điểm chỉ để tham khảo, không chặn; việc chặn vẫn do Blocker/Major                                                                                                             | làm theo đề xuất                                                                     |
| Q5  | **Vị trí trong luồng.** "Trước approve 4" là: sau khi test đạt và docs sinh xong, trước báo cáo cuối bước 4? Quan hệ với `unipass-review` cuối bước 4 (UniBot chạy inline, hỏi người câu CRITICAL)? | `.claude/skills/unibot/SKILL.md`, bảng Flow hàng 4 "final review"                                                                                                         | Đề xuất thứ tự trong bước 4: test đạt, docs sinh, `auto-review` (vòng 1, ghi file), agent docs cập nhật, vòng 2 chấm điểm, rồi `unipass-review` cuối của UniBot, rồi báo cáo và chờ `approve 4`. Hay `auto-review` thay hẳn `unipass-review` cuối? **Đề xuất**: không thay, vì subagent không hỏi được người                                                                                                    | làm theo đề xuất                                                                     |
| Q6  | **File review.** Tên, chỗ, có vào commit không?                                                                                                                                                     | `docs/agent/orchestrator.md`, mục Task folder (chỉ liệt kê 5 file)                                                                                                        | Đề xuất: `.vibe/<jira-key>/REVIEW.md` (vòng 1) và `.vibe/<jira-key>/REVIEW-2.md` (vòng 2 và điểm). Cả thư mục `.vibe/<key>/` được stage ở bước 5 nên hai file đi theo. Cần thêm hai file vào mục Task folder                                                                                                                                                                                                    | đồng ý với đề xuất                                                                   |
| Q7  | **Quyền của subagent.** Được làm gì?                                                                                                                                                                | `.cursor/skills/unipass-review/SKILL.md` ("không sửa mã sản xuất, không duyệt cổng"); `CLAUDE.md` mục Safety                                                              | Đề xuất: `auto-review` và vòng 2 chỉ đọc (Read, Grep, Glob) cộng ghi đúng file review của mình; không sửa mã, không dùng git, không đọc `.env`. Có cho Bash (đọc kết quả test) không? Model: kế thừa hay cố định? Hook cổng áp dụng cho subagent như agent chính                                                                                                                                                | theo đề xuất, có cho đọc kết quả test. model kế thừa. đúng hook dùng như agent chính |
| Q8  | **Đường dẫn Cursor và đồng bộ.** Bạn viết `.cursor/agents`. Repo có `.cursor/agent/` (số ít, chỉ tài liệu) và chưa có `.cursor/agents/`. Giữ hai bản giống nhau như skills?                         | `CLAUDE.md`: skills `.claude` và `.cursor` giữ giống nhau; `scripts/sync-claude-rules.mjs --check` chỉ lo rules                                                           | Đề xuất: tạo `.cursor/agents/` (số nhiều, đúng như bạn viết; tôi sẽ đối chiếu tài liệu Cursor ở bước 2) và giữ hai bản giống nhau, kiểm bằng `diff -r`. Có mở rộng `sync-claude-rules.mjs` để kiểm agents không? **Đề xuất**: không, chỉ `diff`                                                                                                                                                                 | theo đề xuất nhé chỉ diff                                                            |
| Q9  | **Thang điểm vòng 2.** Q4 bạn chọn "làm theo đề xuất", nhưng đề xuất chỉ nói điểm không chặn, chưa có thang. Tôi không tự đặt số. | Q4; repo chưa có thang điểm | (a) Mỗi tiêu chí 0 đến 10, ba tiêu chí (finding vòng 1 đã xử lý; mã khớp spec; docs khớp mã), điểm tổng là trung bình, ghi vào `REVIEW-2.md`. (b) Mỗi tiêu chí chỉ Đạt / Chưa đạt, tổng là số tiêu chí đạt trên 3. (c) Bạn đưa thang và tiêu chí khác. **Đề xuất (b)**, vì "chấm nhẹ" và điểm không chặn | b. Mỗi tiêu chí Đạt / Chưa đạt, tổng là số tiêu chí đạt trên 3 |

## 3. Out of scope

- Mã `server/`, `frontend/`, `api/`, migration, bất kỳ bảng nào.
- Đổi nghiệp vụ hoặc số tiền khóa.
- Vòng review nhiều hơn hai vòng.
- Commit, push (người vận hành làm).

## 4. Rủi ro đã thấy

- Subagent không hỏi được người giữa chừng; câu hỏi CRITICAL của `unipass-review` phải đi qua file review và UniBot (Q1, Q5).
- Hai bản `.claude/agents` và `.cursor/agents` lệch nhau nếu chỉ sửa một bên (Q8).
- Đang ở nhánh `feat/UNI-30`; UNI-61 nên có nhánh riêng trước khi người vận hành commit. Tôi không tạo nhánh khi chưa được bảo.
- Hook cổng chặn mọi lệnh Bash có chữ commit hoặc push trong nội dung, kể cả khi chỉ là chữ trong file. Khi viết tài liệu nhắc quy tắc này, ghi bằng công cụ Write.

## 5. Test

Không có mã chạy được. Kiểm bằng: `diff -r .claude/agents .cursor/agents` sạch, `node scripts/sync-claude-rules.mjs --check` sạch, `diff -r .claude/skills .cursor/skills` sạch nếu sửa skill, và một lần chạy thử `auto-review` trên `.vibe/UNI-30/` có ghi file review (chỉ chạy khi người duyệt, ở bước 4).

## 6. Trace (spec → mã → test)

Skill: `unipass-review`.

Kết luận: `KHÔNG KHỚP` (T8 chưa khớp, M1 chưa chạy)

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| §1.1 | `.claude/agents/auto-review.md`, `.cursor/agents/auto-review.md` | T1, T2, T3 | Đạt |
| §1.2, §1.3 | `auto-review.md` (mục Read, Write) | T4 | Đạt |
| §1.4 | `auto-review-docs.md` | T5 | Đạt |
| §1.5 | `auto-review-round2.md` | T6 | Đạt |
| §1.6, §1.7 | `docs/agent/orchestrator.md`, skills `unibot` và `unipass-verify`, `unibot.md`, `CLAUDE.md`, `AGENTS.md`, `unipass-coding.mdc` | T7, T8, T9, T10, T11 | T8 chưa khớp |
| §1.8 (lỗi mã do UniBot sửa) | `orchestrator.md` bước 4 mục 6, `unipass-verify` bước 7 | T7 | Đạt |

Ghi chú: chưa chạy thử `auto-review` trên một task thật (M1).

### 6.1 Câu hỏi cần xác nhận

| # | Mức | Nghiệp vụ / mã | Câu hỏi | Trả lời |
|---|---|---|---|---|
| Q10 | normal | Còn 6 chỗ "Inline execution only" ở `unipass-backend` và `unipass-spring-boot` | Giữ nguyên (đó là quy tắc viết mã bước 3) hay sửa thêm câu ngoại lệ? Đề xuất giữ nguyên | |
