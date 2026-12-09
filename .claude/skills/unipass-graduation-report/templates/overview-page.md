# Template of the three overview files of one function

Written for a lecturer who does not know the system or the code (SKILL.md, "The reader"). Plain Vietnamese, one citation marker `[n]` per rule, identifiers only in the last table of chapter 3. Delete the guidance in `<…>` when the section is filled.

## Header (same five lines at the top of each file)

```markdown
Trạng thái dán: <Chưa chạy test | Sẵn sàng dán | Chưa khớp spec>
Phân hệ / Module: <Thu (Collect) - Tuấn Anh | Đo (Measure) - Bảo | Chia & Duyệt (Clearing) - Kiên>
Người phụ trách: <Tuấn Anh | Bảo | Kiên>
Mã Jira: <JIRA-KEY>
Nguồn tham chiếu: <tên văn bản đọc được, kèm đường dẫn trong ngoặc>
```

The header is for the team. The body below it never uses a Jira key, a `Q` number or a path.

---

# Chương 1 — <tên chức năng bằng lời thường>

<Two or three lines: what this file explains.>

## 1.1. Bài toán
<One to three paragraphs. Start from a concrete failure of the current way (who, what goes wrong, with a number if a source gives one). Then say what this function changes. No product name before the need.> `[n]`

## 1.2. Căn cứ pháp lý và quy định
<Table with a caption `Bảng 1.x. …`. Columns: Quy định | Nội dung | Căn cứ. Each row one rule, copied from the source. The Căn cứ cell carries `[n]`.>

## 1.3. Mục tiêu của chức năng
<Numbered list. Each objective can be answered yes or no at the end of chapter 3. Say which section of chapter 2 or 3 shows it.>

## 1.4. Phạm vi và giới hạn
<Two short lists: đã xây dựng, và đã thiết kế nhưng chưa xây dựng. Open assumptions are written as plain sentences "Điểm này chưa được chốt: …" with the question in words.>

**Kết đoạn.** <One sentence: the problem, the rules, the objectives and the scope above.>

## Tài liệu tham chiếu
<`[n] Tên văn bản, điều hoặc mục, ngày. (đường dẫn trong repo)`. Only entries cited above. Number from 1.>

---

# Chương 2 — Phân tích và thiết kế: <tên chức năng>

## 2.1. Tác nhân và yêu cầu
<Table: Yêu cầu | Mô tả | Tác nhân | Căn cứ. Actors by role in words (hành khách, nhân viên cổng, cán bộ đối soát). A requirement code from the SRS may appear in the Yêu cầu column, because it is a document code, not a code identifier.>

## 2.2. Quy tắc nghiệp vụ và ví dụ có số
<Rules as plain sentences, each with `[n]`. Then one worked example using a locked figure of `CLAUDE.md`, quoted not recomputed, with the formula written in words and every symbol explained.>

## 2.3. Luồng xử lý
<Numbered steps in the order the money or the data moves. Name the actor and what the system answers at each step. Branches: "Nếu … thì …". If a diagram exists, put `Hình 2.x. …` under it and write the steps from `verify-diagrams.mjs --describe`.>

## 2.4. Dữ liệu liên quan
<Each stored fact in words: what is kept and why. Relations as "Một X có nhiều Y, mỗi Y thuộc một X". Table names do not appear here.>

## 2.5. Điểm chưa chốt
<Open points in plain words and who must decide. Write `Không có điểm chưa chốt.` when none.>

**Kết đoạn.** <One sentence listing what 2.1 to 2.5 hold.>

## Tài liệu tham chiếu

---

# Chương 3 — Cài đặt và thử nghiệm: <tên chức năng>

## 3.1. Cách triển khai
<One paragraph per layer that this function touches (giao diện, máy chủ, cơ sở dữ liệu), in words: what it does for this function and which rule from chapter 2 it applies. No class lists.>

## 3.2. Giao diện và giao tiếp
<What the user sees and can do, screen by screen: how to reach it, what appears, what can be done. Then the table of calls between screen and server: Mục đích | Cách gọi | Ai được gọi. Screenshots only when the human provided them.>

## 3.3. Kiểm thử
<Method in two sentences: which cases, which tool, which environment, which date. Then the table with caption `Bảng 3.x. …`:>

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|

<One row per case in a full sentence of situation. At step 3 the observed and conclusion cells say `Chưa chạy`. At step 4 copy the recorded result. A summary line gives the counts: đạt, không đạt, chưa chạy.>

## 3.4. Kết quả đối chiếu với đặc tả
<Each objective of 1.3: đạt or chưa đạt, with the evidence of 3.3. A limit found in tests is written as a limit.>

## 3.5. Giới hạn
<What the function does not do yet, and which later work answers each limit.>

## 3.6. Tham chiếu mã nguồn
<The one place for identifiers. Table: Khái niệm | Tên trong mã | Vị trí. Concept in plain words first.>

**Kết đoạn.** <One sentence listing what 3.1 to 3.6 hold.>

## Tài liệu tham chiếu
