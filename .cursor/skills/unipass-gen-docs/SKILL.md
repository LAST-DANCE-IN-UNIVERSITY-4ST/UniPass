---
name: unipass-gen-docs
description: Write one UniPass thesis-report chapter in plain Vietnamese. Use when the user asks to generate docs, specs, a report chapter, or the part owned by Tuấn Anh, Bảo, or Kiên. Read docs/report/00-phan-cong.md and docs/database first. Do not guess. Do not write all three parts in one turn.
---

# Generate thesis docs

Human-facing pages go in `docs/report/`. Write them in Vietnamese. The team reads this as one luận, split into three parts.

Per-function paste text goes to `docs/overview/` through `unipass-overview-docs`. Do not write that folder from this skill.

Read `docs/report/00-phan-cong.md` and the database files that part cites. Also read `docs/database/00-danh-gia-va-pham-vi.md`.

## When to write

Generate **one** part per turn: Tuấn Anh, Bảo, or Kiên, or one shared page (`01-mo-dau`, `06-ket-luan`) when the user names it.

Do not write the other two parts in the same turn. Do not invent a fourth owner. Domain SRS files already live in `docs/specs/`. A new requirement goes into the matching SRS, using `docs/specs/template/srs.md`, and keeps the existing requirement id.

If a sentence is not in `docs/database/` and the user has not answered it, put it in the open-questions table and stop that section. Leave the answer empty.

## File names

| Page | File |
|---|---|
| Assignment (already written) | `docs/report/00-phan-cong.md` |
| Opening, shared | `docs/report/01-mo-dau.md` |
| Tuấn Anh | `docs/report/02-tuan-anh.md` |
| Bảo | `docs/report/03-bao.md` |
| Kiên | `docs/report/04-kien.md` |
| Tests, each person adds their rows | `docs/report/05-kiem-thu.md` |
| Closing, shared | `docs/report/06-ket-luan.md` |

## How the page must read

- Short sentences. One idea in a paragraph.
- The heading says the point. The next lines explain it.
- First time a term appears, give the Vietnamese meaning in the same sentence (ví dụ: tạm giữ cước, tức là giữ một khoản đến cuối tuyến khi khách lên xe).
- Prefer a table over a long paragraph when listing work, data, or tests.
- Quote a number only when the database doc or the P0 scope states it.
- Point at the database file instead of copying every column.

## Page shape

```markdown
# <Phần> — <một câu nói phần này xong thì hệ thống làm được gì>

Người phụ trách: <tên>
Đọc cùng: file trong `docs/database/`

## 1. Phần này làm gì

Một đoạn ngắn: ai dùng, làm việc gì, kết quả đúng là gì.

## 2. Nằm trong phần này

| Việc | Xong khi |
|---|---|

## 3. Không làm trong phần này

Gạch đầu dòng. Gồm cả bảng chỉ để trên giấy.

## 4. Dữ liệu

| Bảng | Đọc hay ghi | Nguồn |
|---|---|---|

## 5. Luồng chính

Các bước đánh số, mỗi bước một câu.

## 6. Quy tắc đã chốt

Mỗi quy tắc một câu, kèm đường dẫn file database. Không thêm quy tắc mới.

## 7. Câu hỏi còn mở

| Câu hỏi | Chỗ tài liệu chưa nói | Trả lời |
|---|---|---|

## 8. Cách kiểm tra

| Mã | Người làm gì | Kết quả đúng |
|---|---|---|
```

Shared pages `01-mo-dau.md` and `06-ket-luan.md` use the same plain style. Opening covers the problem, the goal, the 20/11 scope, and the three parts. Closing covers what the demo shows and what stays on paper.

## References

| Item | Source |
|---|---|
| Assignment | `docs/report/00-phan-cong.md` |
| P0 scope | `docs/database/00-danh-gia-va-pham-vi.md` |
| Database index | `docs/database/README.md` |
