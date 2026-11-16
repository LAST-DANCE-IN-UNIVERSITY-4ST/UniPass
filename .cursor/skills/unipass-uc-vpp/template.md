# Thesis diagram template (PTIT report style)

Read before writing a diagram JSON for the thesis. Source: the PTIT graduation report "Hệ thống tuyển dụng thông minh" (2025), which the team uses as the layout model. This file keeps the drawing conventions only, not that report's content. UniPass facts still come from `docs/database/`, the SRS, and Answer cells.

## Where each diagram goes

| Chapter section | Figure | JSON `type` | Caption pattern |
|---|---|---|---|
| Analysis, actors | One overview use case diagram for the whole system | `usecase` with `system` | Hình 3.1 Sơ đồ use-case tổng quan của hệ thống |
| Analysis, per function | One detail use case diagram, then its scenario table | `usecase` without `system` | Hình 3.n Biểu đồ use-case chi tiết chức năng <tên> |
| Analysis, entity classes | One class diagram of the analysis entities | `class` | Hình 3.n Biểu đồ thực thể hệ thống pha phân tích |
| Design, database | Table list (`<table>: Bảng lưu ...`) then one ERD | `erd` | Hình 4.1 Biểu đồ thiết kế cơ sở dữ liệu của hệ thống |
| Design, main functions | One sequence diagram per main function | `sequence` | Hình 4.n Lược đồ tuần tự chức năng <tên> |

Architecture diagrams, folder trees, screenshots, and charts are not Visual Paradigm diagrams. This skill does not draw them.

## Captions and numbering

- Figure caption **under** the image, centered, italic: `Hình <chương>.<số> <tên>`. The chapter number restarts the count.
- Table caption **above** the table: `Bảng <chương>.<số> Kịch bản use-case <tên>`.
- Every figure and table is listed in "Danh mục hình ảnh" / "Danh mục bảng biểu" with its page.
- In markdown: `![Hình 3.2 Biểu đồ use-case chi tiết đăng nhập](uc/img/uc-02-dang-nhap.png)` followed by the caption line in italics.

## Colors and look

Visual Paradigm defaults, as in the template. The script sets no fill on UML shapes:

- Use cases, actors' heads, classes, lifeline icons, activation bars, notes: light blue.
- The System box (overview only): light blue rectangle with the system name on top.
- ER tables: orange, PK key icon, red `U` for unique, `N` for nullable, FK lines dashed with crow's feet.
- Background white. Text Dialog 11 pt.

## 1. Overview use case diagram

- One `system` box named after the product. Use cases inside, actors outside.
- Every actor of the system: human roles and external systems (an AI service, a payment gateway, a mail server, an outside API) drawn as actors.
- Role hierarchy with actor generalization: `{ "type": "generalization", "from": "<child>", "to": "<parent>" }`. The hollow triangle points at the parent. A parent actor (e.g. the unauthenticated user) stands one column further out.
- A role's main use case (e.g. "Admin đăng nhập") lists its functions as **extension points**, and each function is an `extend` to it with `"point"`.
- Shared steps are `include` (base → included). Optional or conditional behavior is `extend` (extension → base).

## 2. Detail use case diagram (one per function)

- **No `system` box.** Omit `system` in the JSON.
- One actor (sometimes two). The actor associates with the entry use case ("Đăng nhập"). The function's page or screen use case includes the login. The function use case includes the page.
- The function use case has `extensionPoints`: one per alternative or exceptional path in the scenario table (e.g. "Thiếu thông tin", "Kiểm tra dữ liệu", "Hiển thị công việc"). Each one is a small use case with `extend` and `"point"`.
- A background step (queue, external call) may get a `notes` entry.
- Names are short Vietnamese verb phrases. No codes such as "UC-01" inside the ellipse unless the module already uses them.

### Scenario table after each detail diagram

Two columns, label on the left. Step numbers in the exception flow point to the main-flow step they replace (`4.1`, `4.2`).

```markdown
*Bảng 3.n Kịch bản use-case <tên>*

| Tên Usecase | <tên> |
|---|---|
| Mô tả | Cho phép <tác nhân> <mục đích> |
| Tác nhân | <tác nhân> |
| Tiền điều kiện | - <điều kiện 1><br>- <điều kiện 2> |
| Hậu điều kiện | - <kết quả> |
| Luồng sự kiện chính | 1. <bước><br>2. Hệ thống <bước><br>... |
| Luồng xử lý ngầm | i. <bước chạy nền> (only when the function has background work) |
| Luồng ngoại lệ | 4.1. <điều kiện lỗi><br>4.2. Hệ thống <phản hồi> |
```

Every row cites the SRS or `docs/database/`. Never invent a step.

## 3. Analysis class diagram (entity classes)

- Entity classes only, with attributes in UML form `-name : Type`. Attributes include references (`-role : Role`, `-blogs : Set<Blog>`). No operations at the analysis stage: leave `operations` empty.
- Relations:
  - `composition` (filled diamond at the whole): the part cannot live without the whole (User ◆— Blog, Blog ◆— Comment).
  - `aggregation` (hollow diamond at the whole): shared part (Role ◇— User).
  - `association` with multiplicities `fromMult` / `toMult` (`1`, `0..*`, `1..*`).
  - `generalization` for subclasses.
- Before the figure, list the classes ("Người dùng: User", ...) and the relations in one sentence each.

## 4. ERD (database design)

- Physical tables with their real names (UniPass: `tblXxx`, PascalCase columns, per `docs/database/`).
- Column `name type(length) [PK] [FK] [U] [NULL]`, e.g. `Email varchar(255) U`, `Price decimal(10,2)`.
- Many-to-many as a join table with two FK columns, both PK.
- Every FK as a relation `{ "child", "parent" }`.
- Before the figure, a list `- <table>: Bảng lưu ...`.

## 5. Sequence diagram (design)

Lifelines left to right in the layered order, with the robustness icon `kind`:

| Lifeline | `kind` | Example |
|---|---|---|
| User | `actor` | Hành khách, Quản trị viên |
| Screen or page | `boundary` | `LoginPage`, `MyJobsScreen` |
| Controller, service, repository, other server component | `control` | `AuthController`, `RideService`, `RideRepository` |
| Domain object / table row | `entity` | `Ride`, `Wallet` |
| External system | `actor` (rightmost) | AWS S3, Google OAuth, FastAPI |

Messages:

- Calls are solid arrows with the method or action as text (`validateAndLogin(email, password)`, `POST /api/v1/rides`). Visual Paradigm numbers them `1:`, `2:`, ...
- Every call that returns data gets a `"type": "return"` message back (dashed): `return`, `return object`, `return error`.
- Object creation or an internal step is a self-message (`Ride()`, `validate()`).
- Branches use `alt` with guards `[<condition>]` and `[else]`. Loops use `loop`, optional steps `opt`.
- Activation bars are drawn for every non-actor lifeline (`"activations": false` turns them off).
- The last message goes back to the actor: the screen shows the result.

## Checklist before embedding

- [ ] Overview has the `system` box and actor generalizations; detail diagrams have none.
- [ ] Every extension point has an `extend` with `"point"` (the script refuses otherwise).
- [ ] Every detail diagram is followed by its scenario table.
- [ ] Sequence lifelines follow actor → boundary → control → entity, and every call that returns data has a return.
- [ ] Class diagram uses composition / aggregation where the database has an owning FK.
- [ ] ERD columns show type with length, PK, FK, U, NULL as in `docs/database/`.
- [ ] Captions follow `Hình <c>.<n>` under images and `Bảng <c>.<n>` above tables.
