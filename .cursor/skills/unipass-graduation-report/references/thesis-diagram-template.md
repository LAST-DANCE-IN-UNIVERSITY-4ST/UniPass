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

Build it in three steps, in this order:

1. **Propose actors.** Every user of the system is an actor. Several users with common functions: add an abstract actor (the unauthenticated or generic user) and make each of them inherit it with `generalization` (child → parent, hollow triangle at the parent). Also add the **indirect users**: whoever or whatever starts a function without using a screen (an external system, a scheduler or job, a mail or payment service). Human roles and external systems are all actors.
2. **Propose use cases.** Each function of an actor is one use case, named as a short verb phrase, all at the same user-goal level. Associate the actor with it.
3. **Refine.** Merge use cases that are similar (same goal, different wording or different actor) into one. If merging would hide which actors are involved, keep the specific use cases and add an abstract use case as their common parent with `generalization` (child use case → parent use case); the parent is what the actors associate with. A parent needs at least two children.

Drawing rules:

- One `system` box named after the product. Use cases inside, actors outside.
- Shared steps are `include` (base → included). Optional or conditional behavior is `extend` (extension → base) with its extension point. Do not wrap functions in a role use case ("Admin đăng nhập") that lists them as extension points: each function is its own use case.
- Check each actor against the fact-list and each use case against its source (SRS or an Answer cell).

## 2. Detail use case diagram (one per function)

Build it from the overview, in four steps:

1. **Extract** the function from the overview: the same actor(s), the same use case name. The detail breaks that use case down; it does not invent a new one.
2. **Propose sub use cases.** Each screen or interface the actor interacts with in this function can be a sub use case (the entry or login, the function's page, a confirmation).
3. **Choose the relationship** of each sub use case to the main use case: `generalization` when it is one specific function or variant of the main use case (each function the actor does: pay by wallet, pay by pass, open shift, close shift); `include` when the main use case cannot finish without it; `extend` when it is a conditional addition at a named extension point. The actor links only to the main use case.
4. **Regroup** sub use cases that are similar into one more general use case when that makes the figure shorter without losing a case.

Drawing rules:

- **No `system` box.** Omit `system` in the JSON.
- One actor (sometimes two). The actor associates with the entry use case ("Đăng nhập"). The function's page or screen use case includes the login. The function use case includes the page.
- The function use case has `extensionPoints`: one per alternative or exceptional path in the scenario table (e.g. "Thiếu thông tin", "Kiểm tra dữ liệu", "Hiển thị công việc"). Each one is a small use case with `extend` and `"point"`.
- A background step (queue, external call) may get a `notes` entry.
- Names are short Vietnamese verb phrases. No codes such as "UC-01" inside the ellipse unless the module already uses them.

### Scenario table after each detail diagram

Two columns, label on the left. Rules:

- **Hậu điều kiện**: one short sentence, the result the actor sees, no storage detail, no counters, no URLs. Example: `Nhân viên hoặc hành khách đăng nhập thành công vào hệ thống`. Several results only when they are different outcomes, one line each.
- **Luồng sự kiện chính**: one step per line (`<br>` between steps), each step one action by one subject, numbered `1.`, `2.`, ... Never a paragraph, never two actions chained with "rồi" / "sau đó" in one step. Shorten a long step; do not split it into two steps by the same subject (see alternation below).
  - **Steps alternate between the actor and the system.** Step 1 is always an action of the actor (the user, never the system), step 2 the system's response, step 3 the actor again, and so on. Odd steps are the actor, even steps the system. Never two actor steps or two system steps in a row: if the system does two things, merge them into one system step that names the result, and if it needs input in between, add the actor's step. Write the subject at the start of each step (`Người dùng ...`, `Hệ thống ...`).
  - Where the flow branches by actor type or by a condition, keep the alternation inside each branch and put the branch in the exception flow instead of inside the main flow.
- **Luồng ngoại lệ**: one step per line, numbered by the main step it replaces (`3.1.`, `3.2.`). A branch with a condition and a response is two lines: `3.1. <điều kiện lỗi>` then `3.2. Hệ thống <phản hồi>`. Never a paragraph.
- **No Luồng xử lý ngầm row.** Background work (session expiry, jobs, other modules) is not in the table; if it matters, state it in the text before the table.

```markdown
*Bảng 3.n Kịch bản use-case <tên>*

| Tên Usecase | <tên> |
|---|---|
| Mô tả | Cho phép <tác nhân> <mục đích> |
| Tác nhân | <tác nhân> |
| Tiền điều kiện | - <điều kiện 1><br>- <điều kiện 2> |
| Hậu điều kiện | <một câu kết quả ngắn> |
| Luồng sự kiện chính | 1. <Tác nhân> <hành động><br>2. Hệ thống <hành động><br>3. <Tác nhân> <hành động><br>4. Hệ thống <hành động> |
| Luồng ngoại lệ | 3.1. <điều kiện lỗi><br>3.2. Hệ thống <phản hồi> |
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

## Relationship cheat sheet (UML 2.5.1)

| Relation | JSON | Arrow | Use when | Do not use when |
|---|---|---|---|---|
| Association | `association` actor → use case | plain line | the actor takes part in the use case | never draw it with an arrow head |
| Include | `include` base → included | dashed, open head at the **included** | the base cannot finish without the step (login, send OTP) | a step is split out only to look tidy |
| Extend | `extend` extension → base, with `point` | dashed, open head at the **base** | a conditional addition at a named extension point; the base is complete without it | every error or optional branch, or a separate use case that merely starts from the same screen |
| Actor generalization | `generalization` child → parent | hollow triangle at the **parent** | the child can do everything the parent does (Admin is a user) | the roles only share some functions |
| Use case generalization | `generalization` child use case → parent use case | hollow triangle at the **parent** | each function or variant of the main use case of a detail diagram (decision of the human, UNI-96); the actor links to the parent only | the child is an optional addition (that is `extend`), or a step the parent cannot finish without (that is `include`) |
| Composition | `composition` whole → part | filled diamond at the **whole** | the part cannot exist without the whole | the part is shared |
| Aggregation | `aggregation` whole → part | hollow diamond at the **whole** | a shared part (Role ◇— User) | |

Goal level: every use case of one figure is at the same level (a user goal, "Đăng nhập"), not a step ("Nhập mật khẩu") and not a whole subsystem. Actors are roles and external systems, never a screen or a person's name.

## Sequence rules that readers check first

- Lifelines: user (`actor`) → screen (`boundary`) → controller, service, repository (`control`) → domain object (`entity`) → external system (`actor`, rightmost). A plain `lifeline` is a defect on a design diagram; it is acceptable only for a module-level overview.
- One lifeline per participant, named by the class or screen (`AuthService`), not "Hệ thống".
- Every call that returns data has a dashed return; the first call is the user's action and the last message goes back to the user.
- `alt` for two or more exclusive outcomes, ending with `else`; `opt` for one optional step; `loop` for repetition; `par` only for work that really runs in parallel. Guards are business conditions (`[mật khẩu đúng]`), not code.
- A note carries a business rule, a limit or an SRS reference. No secret, key or token value in a message or a note.
- Main flow plus the alternatives of one function in one diagram while it stays within 15 messages; beyond that split by phase (validate, execute, notify) and link the figures in the text.

## Common mistakes

| Mistake | Fix |
|---|---|
| Overview use case with no system box, or detail use case with one | Overview: `system`. Detail: none |
| `extend` for every error branch | Keep only conditional additions at an extension point; the rest goes in the scenario table |
| Include drawn the wrong way (included → base) | Base → included |
| Role names as codes (`SYS_ADMIN`) | Role name the reader knows, code in the text |
| Sequence with plain lifelines and no returns | Robustness kinds, returns, last message to the user |
| `alt` with no `else`, so a case is silently missing | Add the case or the `else` |
| Class diagram with operations at analysis stage | Attributes only; operations belong to design |
| Association with no multiplicity | `fromMult` / `toMult` on every association |
| ERD FK column without its line | One `{ child, parent }` per FK, parent `1`, child `0..*` |
| Invented step, column or branch to make a figure look complete | Remove it, or ask |

## Not drawn by this skill

State and activity diagrams have no builder here. When a function needs one (an entity with 3 or more states such as a ride or a ticket; a multi-role process such as two-level approval), write it in Mermaid inside the function's markdown, with these rules, and cite the source of every state and transition:

- State: `stateDiagram-v2`, `[*] --> first`, each transition `from --> to : trigger / condition`, terminal `--> [*]`. Add a table "Invalid transitions" (from, to, why not). Fewer than 3 states: a table is enough.
- Activity: `flowchart TB`, one subgraph per role, every decision diamond has at least 2 labelled exits, every path reaches an end node, a loop has an exit condition. Many roles with many crossings: say it needs a swimlane tool and ask before choosing one.
- Mermaid label safety: no double quote inside `[...]`, `{...}` or `(...)`; line breaks with `<br/>`; no `&`, `<`, `>`; `(` `)` inside a label written as `#40;` `#41;`.

## Checklist before embedding

- [ ] Overview has the `system` box and actor generalizations; detail diagrams have none.
- [ ] Overview lists indirect users (external systems, jobs) and has merged similar use cases.
- [ ] Every detail diagram has the actors and the function name of an overview use case.
- [ ] Every extension point has an `extend` with `"point"` (the script refuses otherwise).
- [ ] Every detail diagram is followed by its scenario table.
- [ ] Sequence lifelines follow actor → boundary → control → entity, and every call that returns data has a return.
- [ ] Class diagram uses composition / aggregation where the database has an owning FK.
- [ ] ERD columns show type with length, PK, FK, U, NULL as in `docs/database/`.
- [ ] Captions follow `Hình <c>.<n>` under images and `Bảng <c>.<n>` above tables.
- [ ] `--lint-only` prints no warning, or each remaining warning is explained.
- [ ] The reply states the coverage line against the fact-list, with the source of each item.
