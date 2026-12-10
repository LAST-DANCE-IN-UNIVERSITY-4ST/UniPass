# Mermaid to Visual Paradigm: how the AI writes the diagram

The AI writes Mermaid (`.mmd`, one diagram per file). `scripts/mermaid-to-vpp.mjs` parses it with no library, checks it against the UniPass repo, and draws it in Visual Paradigm CE. The Mermaid file is the source: never edit the generated `.uc.json` or `.vpp`.

```bash
# the whole chain (repo root). --check-only on Linux: parse + repo check + text, no picture
node .cursor/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs docs/specs/<owner>/uc/mermaid --project <name> [--check-only]
# Mermaid ER written from the Flyway migrations (never type columns)
node .cursor/skills/unipass-graduation-report/scripts/mermaid-to-spec.mjs --scaffold-erd tblStop,tblRoute > docs/specs/<owner>/uc/mermaid/erd-01-x.mmd
```

Layout of one module: `docs/specs/<owner>/uc/mermaid/*.mmd` (source), `<name>.uc.json` (generated, committed so the checker can hash it), `<name>.vpp`, `img/*.png`, `img/manifest.json`, `<name>.describe.md`.

Header of every file: `%% id: seq-01-dang-nhap` (lowercase ascii, digits, dashes, unique) and `%% name: Seq dang nhap` (ascii, a valid file name). Both are required for a clean figure number. Only the owner of the module edits its files.

A line the parser cannot read is an error with file and line. It never skips or guesses. Every unsupported feature is listed below.

## Sequence (chapter 4, one per main function)

```mermaid
sequenceDiagram
  autonumber
  actor U as Hành khách
  participant UI@{ "type": "boundary" } as TapPage
  participant C@{ "type": "control" } as RideController
  participant S@{ "type": "control" } as RideService
  participant R@{ "type": "entity" } as Ride
  U->>UI: Quẹt thẻ lên xe
  UI->>C: POST /api/v1/rides/tap-in
  C->>S: tapIn(request)
  S->>R: save(ride)
  R-->>S: return ride
  alt ví đủ số dư tối thiểu
    S-->>C: return ride
  else
    S-->>C: return error
  end
  C-->>UI: return response
```

- **Numbered steps.** Every sequence diagram has the line `autonumber` right under `sequenceDiagram`; the converter fails without it. Visual Paradigm then prints `1: ... n: ...` on every message, returns included. The text under the figure is a numbered list `1. ... n.` with exactly one step per message, same order, same number. `mermaid-to-vpp.mjs` prints `N numbered messages (the text must have steps 1..N)` and `audit-sections.mjs` compares N with the steps of each figure block. After rendering, open the PNG and check that the last number on the picture equals the last step of the text.
- **Repository and entity, as Spring Boot does it.** The deepest layers of a sequence diagram follow the framework, not a free description:
  - Layer order: actor, boundary (screen), controller, service, repository, entity. A repository is a `control` lifeline named `...Repository`. An entity is an `entity` lifeline named by its Java class (`Payment`, `Ride`). The prefix `tbl` is for ER diagrams and the database only: never in a sequence lifeline or message.
  - The service never calls the database directly. It calls a repository method by its real name: `findById(id)`, `findBy...`, `save(entity)`, `saveAndFlush(entity)`, `existsById(id)`, a custom query name, or for the JDBC repositories their own method (`insertOpen(draft)`, `completeRide(...)`). Name every read (`find...`/`get...`), every create (`save`/`insert...`) and every update (`save` after a setter, or `update...`) with the method the code calls. A plain phrase such as "ghi dữ liệu" is not allowed on a repository call.
  - **JPA entity (class in `entity/`).** A repository never sends an arrow to a JPA entity; Hibernate fills it. A read is `service->>repository: findById(id)` and `repository-->>service: return Payment`. Any later arrow to the entity is a call the code really makes on it: a getter (`getStatus()`), a setter (`setStatus(status)`), never an invented verb. A new row starts with the **creation** of the entity by the layer that owns it: `service->>Payment: builder(...).build()`, then the entity creates itself with a self message on its own lifeline named by its constructor, `Payment->>Payment: Payment()` (Lombok writes it; `verify-diagrams.mjs` accepts it when the class has `@NoArgsConstructor`, `@AllArgsConstructor` or a written constructor), then `Payment-->>service: return Payment mới`, then `service->>repository: save(payment)` with its return. An update is: read the entity, call its setters, then `save(entity)`. So the entity lifeline appears when it is created or touched, not when it is merely loaded.
  - **One constructor self message per entity lifeline, in sequence.** The first arrow that reaches an entity lifeline in the diagram (`builder(...).build()`, a SQL statement, a getter or a setter) is followed at once by the entity's own self message `Entity->>Entity: Entity()`, and only then by the entity's return (or by the next step if the call returns nothing). The self message stands after the arrow that causes it and before the step that follows, never in front of it and never twice for the same entity. Later arrows to the same entity carry no constructor. A JDBC entity (a table with no Java class) follows the same rule; the check accepts it when `tbl<Name>` is a Flyway table.
  - **JDBC repository (no JPA entity, `...JdbcRepository`).** The repository runs SQL itself, so it sends one arrow to the entity per statement, named with the SQL verb and the entity: `INSERT Ride ...`, `SELECT Ride ...`, `UPDATE AccountBalance ...`, with the return of the row or the new value. The entity name is the Java class when one exists, else the table name without `tbl` (`Ride` for `tblRide`; the check accepts a lifeline when `tbl<Name>` is a Flyway table).
  - Every entity that the flow stores or reads for its result gets a lifeline; an entity that is only joined inside a query is listed in the entity table under the figure instead. After the steps, a table "Thực thể tham gia" lists every entity of the flow with what it does with it (`seq-steps.mjs --entities` writes it).
  - `verify-diagrams.mjs` checks: every repository method exists in its Java file (inherited Spring Data methods and Lombok `get/set/builder/build` count), every entity lifeline is a Java class or a Flyway table, every endpoint is in `openapi.json`.
  - A call that returns void (a setter) has no return arrow; any call that returns data has one.
- Lifeline order is the layer order of the code: actor, boundary, control, entity. The robustness icon comes from `@{ "type": "boundary|control|entity" }` (Mermaid 11 syntax). Any other type is an error.
- `->>` is a call, `-->>` is a return (dashed). Every call that returns data has its return.
- A message to a Java participant `name(args)` must exist in that class; a message `METHOD /path` must be an endpoint in `docs/api/openapi.json`. Both are checked.
- Fragments: `alt/else`, `opt`, `loop`, `par/and`, `break`, `critical/option`, closed by `end`. Notes: `Note over X: text`.
- Not supported: `activate`, `create`, `destroy`, `rect`, `box`, nested activation. The tool draws one activation bar per lifeline.
- Give participants meaningful names (`as RideService`): the explanation text uses them.
- **Analysis level for the thesis.** Put `%% level: analysis` under `%% name:` to draw the main flow only (actor, screen, "Máy chủ UniPass", outside system, entities). Calls are short business operations (`placeOrder(productCode)`, `createTicketOrder(...)`, `debit(amount)`), returns are plain Vietnamese, repetition is a `loop`, a choice is `alt`. A call to an entity lifeline is then an analysis operation and is not looked up in the Java class; the entity itself must still exist. Keep it under about 15 messages. The thesis does not use this level any more: on 09/12/2026 the user chose the design level of Kiên's section 3.3.3 (screen, controller, service, repository, entity with its `Entity()` self call, one numbered step per message). Keep `level: analysis` for drafts only.

## Class (analysis entities, chapter 3, split by group)

```mermaid
classDiagram
  class Wallet {
    -walletId: Long
    -balanceVnd: Long
  }
  class WalletTransaction {
    -type: String
    -amountVnd: Long
  }
  Wallet "1" *-- "0..*" WalletTransaction
```

- Member form: UML visibility then `name: Type`, or `+name(p: T): R` for an operation. Analysis classes have attributes only.
- Bind a class to code with `%% entity: Wallet=Wallet` (name=Java class). Its members are then checked against the Java file. A class with no binding is a warning that the report must name as analysis-only.
- Relations: `A <|-- B` generalization (B child), `A *-- B` composition (A whole), `A o-- B` aggregation (A whole), `A --> B` or `A -- B` association. Multiplicities in quotes: `A "1" *-- "0..*" B`. Label after `:`.
- Money fields are `Long` (integer VND) and distance `Integer` (metres): `CLAUDE.md` forbids float money.

## ERD (chapter 4, one per table group, never the whole schema)

Generate it, do not type it: `--scaffold-erd`. Types stay as the migration spells them. A table whose columns are cut needs `%% partial: tblName`.

```mermaid
erDiagram
  tblStop {
    integer StopId PK
    varchar(30) StopCode UK
    integer ParentStopId FK "NULL"
  }
  tblRoute {
    integer RouteId PK
  }
  tblRoute ||--o{ tblStop : has
```

- `UK` is a unique column, `"NULL"` in the comment marks a nullable column. The checker compares type, length, PK, FK, NULL and every drawn relation with the Flyway files.
- In `A ||--o{ B`, A is the parent and B holds the foreign key. A many-to-many line is an error: draw the junction table.

## Use case (a scenario table in 2.2.3 is written from it; chapter 3 in the template; Mermaid has no use case type, so a flowchart convention)

```mermaid
flowchart LR
  pax((Hành khách))
  subgraph S["UniPass"]
    buy([Mua vé tháng])
    pay([Thanh toán bằng ví])
    nobal([Ví không đủ tiền])
  end
  pax --> buy
  buy -.->|include| pay
  nobal -.->|extend: Số dư không đủ| buy
```

- `id((Name))` is an actor (stick figure). `id([Name])` is a use case (ellipse). Define a node the first time it appears.
- A `subgraph S["Name"]` draws the system box. Use it on the overview diagram only. Without it, no box (detail diagram).
- Standards (Kiên, `thesis-diagram-template.md`): every use case of one figure is a user goal, not a step; `include` only for a step the base cannot finish without and that other use cases also use; `extend` only for a conditional addition at a named point, never for every error branch (error branches go in the scenario table); roles are names a reader knows, not codes. `uc-to-vpp.mjs --lint-only` checks these.
- Plain arrow actor to use case: association. `-.->|include|` base to included. `-.->|extend: point|` extension to base; the point becomes an extension point of the base (it is derived from the extends, never typed twice). `-->|generalization|` child actor to parent actor.
- Tie a use case to its requirement: `%% srs: buy=UP-WAL-01` (use case id = code). The code must exist under `docs/specs/`. Optional `%% source: id=path`, `%% side: id=right`.
- Generalization: `child -->|generalization| parent`, between two actors (child actor to parent actor) or between two use cases (a function to its parent use case; the triangle is at the parent). A detail diagram uses it for every function of the main use case. Not supported: notes with anchor lines.

## Not covered by this tool

Activity, state machine, architecture and data flow are not drawn in Visual Paradigm by this tool. Write them as Mermaid `flowchart` or `stateDiagram-v2` for the human to render (draw.io: Arrange > Insert > Advanced > Mermaid; or the Mermaid live editor), label the figure "chưa kiểm bằng script", and keep nodes tied to files as in `diagram-catalog.md` groups A and B.

## Checklist before a figure goes on

1. `mermaid-to-vpp.mjs` ended with 0 errors; each WARN is fixed or named in the reply.
2. Rendered on Windows (the script says `NOT RENDERED` otherwise). A figure that was not rendered is not sent and not called done.
3. Every PNG opened with the Read tool and checked (`vpp-skill.md` section 3, `thesis-diagram-template.md`).
4. `--check-images --final` passed (the PNG belongs to this JSON, white background, Community Edition).
5. The paragraph under the figure is written from `<name>.describe.md` and says everything drawn and nothing else.
6. Caption `Hình x.y. Tên` is unique in its chapter and the register (`gdocs-tool.md`) is updated. The human inserts the picture.

## Scenario table from a use case diagram

For each detail use case, write the table from the diagram, in this order: base use case = table title; each `include` = a numbered step in the main flow, in the order the diagram reads; each `extend` = an exception numbered under the step it branches from, with its extension point as the condition. Name steps with the names in the diagram. A step the diagram lacks is either missing from the diagram (add it and render again) or not a use case step (move it to the description).

## Recipe for a detail use case diagram (the one the human accepted)

1. Take the overview use case of the group and keep its exact name as the **main (parent) use case**. It is drawn, and it is the only use case the actor links to (a plain association `actor --> parent`). Every actor of the diagram is an actor of the overview. No system box.
2. Each function the actor does is a child: `child -->|generalization| parent`. Name it as the actor's verb, at most 7 words. The actor never links to a child (lint ERROR).
2b. Drawing: the generalization lines of the children merge into one bundle with a single triangle at the parent. An `extend` arrow never joins that bundle: it leaves the base use case from its own point and runs as its own dashed line, and so does each `include`. The router (`lib/ucroute.mjs`) does this and checks before drawing that every arrow end lies on the right use case.
3. A step every child begins with (the wallet screen, the list of cards, the list of tickets) is `parent -.->|include| step`, once, not once per child. The parent holds the include lines and the extend lines that apply to all its children.
4. A conditional addition is `extension -.->|extend: <condition> | base`, with the condition the screen really shows ("Chưa có mã PIN", "Căn cước chưa được duyệt"). A use case of another group may appear here as an extension (identity check, concession application).
5. An error is never an extension. It goes in the exceptions of the scenario table.
6. A function that has no screen at the latest commit stays in the diagram but gets no scenario table, and the list table says "đã xây dựng ở máy chủ, chưa có màn hình".
6a. **Scenario steps come from the screens.** Run `node scripts/screen-facts.mjs <component files or folders>` for the use case and walk the path as the person does it. Pattern of the main flow: 1 the person opens the menu item (name from `nav` in `vi.json`); 2 the system shows the screen (title, what it lists, which buttons it offers); 3 the person fills a field (label, limit shown, example value) and presses a button by its label; 4 the system validates and shows the next screen, modal or message (its title and text); and so on until the end screen and the button that closes it. Name each modal, tab and step title as the screen shows it. Odd steps are the person, even steps the system. At least one step per screen or dialog the path crosses. The exceptions quote the exact message of the screen. Worked example (Nạp tiền vào ví): menu “Ví” → screen “Ví” with balance and tabs “Giao dịch”, “Nạp tiền” → button “Nạp tiền” → field amount with quick amounts and limits 10.000 to 20.000.000 đồng, multiple of 1.000 → button “Nạp tiền” → modal “Xác nhận bằng mã PIN” → button “Xác nhận nạp tiền” → ZaloPay QR screen with countdown, “Tôi đã thanh toán” → receipt “Giao dịch thành công” with “Tải biên lai PDF” and “Hoàn tất”.
7. Then `mermaid-to-vpp.mjs` with 0 lint warnings, the text from `<name>.describe.md`, the bold line `**● Use case: <overview name>**`, one scenario table per central use case, each step group followed by its screen figure once screens can be captured.
