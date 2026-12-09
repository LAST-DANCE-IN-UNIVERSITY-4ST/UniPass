---
name: vpp-skill (reference of unipass-graduation-report)
description: Turn UniPass use-case, sequence, class, ER and layered component (architecture) diagrams (with a UML standards lint, fact-list and verify loop) into a Visual Paradigm project (.vpp) and Visual Paradigm-rendered PNG images, from one JSON source per module, drawn in the PTIT thesis template style (overview UC with system box and actor generalization, detail UC with extension points and a scenario table, boundary/control/entity sequence with returns and activations, entity class diagram with composition/aggregation, ERD with PK/FK/U/N). Use when the user asks to draw, convert, export, or capture UC / sequence / class / ERD / component in Visual Paradigm, after generating overview docs that contain diagrams, or to put diagram images into docs or the thesis.
---

# Diagrams to Visual Paradigm

One JSON file describes the diagrams of one module (use case, sequence, class, ERD). A script turns it into a `.vpp` project and one **white-background** PNG per diagram. Visual Paradigm itself draws the PNG.

Approved tool: Visual Paradigm Community Edition 17.2 at `C:\Program Files\Visual Paradigm CE 17.2` (user decision 13/11/2026). The script also finds `C:\Program Files\Visual Paradigm 18.0`, or `--vp-home` / `VP_HOME`.

## Thesis template

The diagrams follow the PTIT report layout the team uses as its model. **Read [thesis-diagram-template.md](thesis-diagram-template.md) before writing a JSON**: which figure goes in which chapter, captions, colors, the scenario table after each detail use case, and the lifeline order of a sequence diagram. Short form:

| Figure | JSON |
|---|---|
| Overview use case (chapter 3) | `usecase` **with** `system`, actor `generalization`, role use cases with `extensionPoints` |
| Detail use case per function (chapter 3) + scenario table | `usecase` **without** `system`, function use case with `extensionPoints`, each one an `extend` with `point` |
| Analysis entity classes (chapter 3) | `class`, attributes only, `composition` / `aggregation` / `association` with multiplicities |
| Database design (chapter 4) | `erd`, `type(length)`, `PK` `FK` `U` `NULL` |
| Sequence per main function (chapter 4) | `sequence`, `actor` → `boundary` → `control` → `entity`, a `return` for every call that returns data |
| Architecture overview (system or AI architecture chapter) | `component`: layers as frames stacked top to bottom, components inside, dependencies between them |

Colors are Visual Paradigm defaults (light blue UML shapes, orange ER tables), as in the template. Do not set fills.

## When to run

Run this skill **after** writing or updating function docs that include diagrams (`unipass-overview-docs`, module UC markdown, thesis figures):

1. Update `docs/specs/<owner>/uc/<name>.uc.json` (or create it). Only the owner of the module edits its JSON.
2. Run the script below.
3. Embed `img/<diagram-id>.png` in the markdown with its `Hình` caption. Replace Mermaid UC / sequence / class / ER blocks with the VP images when the JSON has them.

Do not invent a use case, class, table, message, or extension point that no SRS / database doc / Answer cell supports.

## Standards (read before writing a JSON)

A diagram that renders is not a diagram that is correct. Four rules, then the per-type checklists in [thesis-diagram-template.md](thesis-diagram-template.md).

1. **Pick the right diagram.** Time order between actors and components → sequence. Who does what with the system → use case. Entities of the domain → class. Tables → ERD. States of one entity (3 or more) and multi-role processes are not drawn here: see "Not drawn by this skill" in [thesis-diagram-template.md](thesis-diagram-template.md). One actor and one use case is overkill, say so and skip.
2. **Write the fact-list first, in the reply, before the JSON.** Actors, main-flow steps, each alternative or error flow (`A1`, `A1.1`), each entity, each FK. Source each line: `docs/specs/`, `docs/database/`, `docs/overview/` or an Answer cell. A vague source gets a question, not a guess. Never add a branch, relationship or column to look complete.
3. **A relationship needs a reason.** `include` only when the base can never finish without the included step. `extend` only for a conditional addition at a named extension point; the base must still make sense without it. An error branch is not automatically an `extend`. Association is the default. Direction: `include` base → included, `extend` extension → base. Cannot state the reason in one sentence: do not draw it.
4. **Verify the picture against the fact-list**, not only for cut-off labels. Report `Coverage: {n}/{n} actors, {s}/{s} main steps, {m}/{m} alternative flows`. A missing item goes back into the JSON (at most 2 rounds), then ask the human.

Size limits (split the figure, do not shrink it): use case more than 12 use cases; sequence more than 15 messages, 8 lifelines or fragments nested more than 2 deep; ERD one diagram per module.

## 1. JSON source

Path: `docs/specs/<owner>/uc/<name>.uc.json`. One file per module: `{ "project": "<name>", "diagrams": [ ... ] }`. Put the overview use-case diagram first, then detail UC, then sequence / class / ERD for that module.

Every diagram needs `id` (lowercase ascii, digits, dashes), `name` (ascii, file-safe), and `type`:

| `type` | Required fields | Optional |
|---|---|---|
| `usecase` (default) | `actors`, `useCases`, `links` | `system`, `notes` |
| `sequence` | `participants`, `steps` | `activations` |
| `class` | `classes` | `relations` |
| `erd` | `tables` | `relations` |
| `component` | `frames` | `links` |

### Use case

```json
{
  "id": "uc-02-tao-cong-viec",
  "name": "UC chi tiet tao cong viec",
  "type": "usecase",
  "actors": [{ "id": "emp", "name": "Nhà tuyển dụng" }],
  "useCases": [
    { "id": "login", "name": "Đăng nhập" },
    { "id": "page", "name": "Trang đăng tin" },
    { "id": "create", "name": "Tạo công việc", "extensionPoints": ["Thiếu thông tin", "Kiểm tra dữ liệu"] },
    { "id": "missing", "name": "Thiếu thông tin" },
    { "id": "check", "name": "Kiểm tra dữ liệu" }
  ],
  "notes": [{ "id": "n1", "text": "Tin hợp lệ được lưu ở trạng thái ACTIVE" }],
  "links": [
    { "type": "association", "from": "emp", "to": "login" },
    { "type": "include", "from": "page", "to": "login" },
    { "type": "include", "from": "create", "to": "page" },
    { "type": "extend", "from": "missing", "to": "create", "point": "Thiếu thông tin" },
    { "type": "extend", "from": "check", "to": "create", "point": "Kiểm tra dữ liệu" }
  ]
}
```

- `system`: the boundary name. Give it on the **overview** diagram only. Without it no box is drawn (detail diagram).
- `links[].type`: `association` (actor → UC), `generalization` (child actor → parent actor, or child use case → parent use case; triangle at the parent), `include` (base → included), `extend` (extension → base, optional `point`).
- `extensionPoints`: shown in the ellipse under "extension points". Visual Paradigm lists only points that an `extend` names, so the script refuses an unused one.
- `actors[].side`: `left` (default) or `right`. A parent actor of a generalization stands one column further out.
- `useCases[].col`: `0` or `1` to force a column. By default, use cases of a left actor go in column 0, included / extending ones in column 1.
- `layout`: `"around"` on a detail diagram puts the main use case (flag `"main": true`, else the first one with extension points) in the middle and the others around it, instead of two columns. `useCases[].pos` is `top`, `bottom` (a row above or below) or `right` (a stack on its right); without `pos` they alternate top and bottom. Use it when one function has many extensions and the columns leave a wide empty area.
- Same actor `id` across diagrams shares one model.

### Sequence

```json
{
  "id": "seq-01-dang-nhap",
  "name": "Seq dang nhap",
  "type": "sequence",
  "participants": [
    { "id": "user", "name": "Người dùng", "kind": "actor" },
    { "id": "ui", "name": "LoginPage", "kind": "boundary" },
    { "id": "ctl", "name": "AuthController", "kind": "control" },
    { "id": "svc", "name": "AuthService", "kind": "control" },
    { "id": "acc", "name": "Account", "kind": "entity" }
  ],
  "steps": [
    { "from": "user", "to": "ui", "text": "Nhập email, mật khẩu" },
    { "from": "ui", "to": "ctl", "text": "POST /api/v1/auth/login" },
    { "from": "ctl", "to": "svc", "text": "login(email, password)" },
    { "from": "svc", "to": "acc", "text": "findByEmail(email)" },
    { "from": "acc", "to": "svc", "text": "return account", "type": "return" },
    {
      "fragment": "alt",
      "operands": [
        { "guard": "thông tin hợp lệ", "steps": [{ "from": "svc", "to": "ctl", "text": "return token", "type": "return" }] },
        { "guard": "else", "steps": [{ "from": "svc", "to": "ctl", "text": "return error", "type": "return" }] }
      ]
    },
    { "from": "ctl", "to": "ui", "text": "response", "type": "return" },
    { "from": "ui", "to": "user", "text": "Hiển thị kết quả", "type": "return" },
    { "note": "<ghi chú lấy từ SRS>", "over": "svc" }
  ]
}
```

- `kind`: `actor` | `boundary` | `control` | `entity` | `lifeline` (plain box, default). Boundary / control / entity draw the robustness icon of the template.
- Message `type`: `call` (default, solid arrow) or `return` (dashed). Self-message: same `from` and `to`.
- `fragment`: `alt` | `opt` | `loop` | `par` | `break` | `critical`; guard `else` for the last branch.
- Activation bars are added on every non-actor lifeline, from its first to its last message. `"activations": false` turns them off.

### Class

```json
{
  "id": "class-01-thuc-the",
  "name": "Class thuc the",
  "type": "class",
  "classes": [
    { "id": "user", "name": "User", "attributes": ["-id: Long", "-email: String", "-role: Role"] },
    { "id": "role", "name": "Role", "attributes": ["-id: Long", "-name: String"] },
    { "id": "blog", "name": "Blog", "attributes": ["-id: Long", "-title: String"] }
  ],
  "relations": [
    { "type": "aggregation", "from": "role", "to": "user", "fromMult": "1", "toMult": "0..*" },
    { "type": "composition", "from": "user", "to": "blog", "fromMult": "1", "toMult": "0..*" }
  ]
}
```

- Attribute / operation strings use UML visibility (`-` private, `+` public, `#` protected, `~` package). Operations look like `+name(param: Type): Return`. Analysis entity classes have no operations.
- Relation `type`: `association` (default), `aggregation` (hollow diamond at `from`, the whole), `composition` (filled diamond at `from`), `generalization` (`from` child → `to` parent). Optional `name`, `fromMult`, `toMult`.
- Association class: on a many-to-many `association`, `"via": "<class id>"` hangs that class on the middle of the line by a dashed line (UML 2.5.1 §11.5.4). Use it for the link class of a many-to-many relation (UserRole between User and Role) instead of two one-to-many lines. Put the via class next to the gap between the two ends.
- Placement: give every class `"row"` and `"col"` (0-based grid) to place it by hand; without them the classes fill rows of four in order. Lines run straight between boxes in the same row or column with an empty cell between, and between neighbouring cells; a long diagonal crosses other boxes, so check the picture.

### ERD

```json
{
  "id": "erd-01-module-do",
  "name": "ERD - Module Do P0",
  "type": "erd",
  "tables": [
    { "id": "ride", "name": "tblRide", "columns": ["RideId bigint PK", "TapInId bigint FK", "Code varchar(20) U", "DistanceM integer NULL", "FareVnd bigint"] }
  ],
  "relations": [{ "child": "ride", "parent": "tap" }]
}
```

- Column: `Name type [PK] [FK] [U] [NULL]` (no space inside the type), or `{ "name", "type", "pk", "nullable", "unique" }`.
- Types Visual Paradigm draws as written: `integer` (`int`), `bigint`, `smallint`, `tinyint`, `varchar(n)`, `char(n)`, `numeric`, `decimal(p,s)`, `float`, `double`, `date`, `time`, `timestamp`, `bit`, `binary`. Any other type (`uuid`, `text`, `boolean`, `datetime`, `jsonb`) switches the whole diagram to `Name : type` labels so no column shows a wrong type.
- `relations[]`: `child` holds the FK, `parent` is referenced. Optional `parentMult` (default `1`) and `childMult` (default `0..*`).

### Component (layered architecture)

A UML component diagram drawn as a layer view: each frame is a Package (name top left, white), frames stack by `row` from top to bottom, frames of one row stand side by side in array order, the items of a frame sit in one row.

```json
{
  "id": "comp-ai-kien-truc-tong-the",
  "name": "Kien truc tong the goi y hanh trinh",
  "type": "component",
  "frames": [
    { "id": "nguoidung", "name": "Người dùng", "row": 0, "items": [{ "id": "hk", "name": "Hành khách", "kind": "actor" }] },
    { "id": "maychu", "name": "Lớp nghiệp vụ: máy chủ Spring Boot", "row": 1, "items": [{ "id": "near", "name": "1. Tìm trạm gần\n(haversine)" }, { "id": "client", "name": "2. Bộ gọi xếp hạng" }] },
    { "id": "ai", "name": "Lớp xử lý AI", "row": 2, "items": [{ "id": "fastapi", "name": "Dịch vụ AI FastAPI" }, { "id": "model", "name": "Tệp mô hình JSON", "kind": "artifact" }] }
  ],
  "links": [
    { "from": "hk", "to": "maychu", "label": "HTTP" },
    { "from": "client", "to": "fastapi", "label": "POST /journeys/rank" },
    { "from": "fastapi", "to": "model", "label": "nạp" }
  ]
}
```

- Item `kind`: `component` (default, `<<component>>` and icon), `node` (3D box), `artifact` (`<<artifact>>`, a file), `actor`, `note` (no line). `\n` breaks a name.
- A link is a UML dependency: dashed line, open arrow at `to`. Point it from the user of a service to the service (`from` uses `to`). A frame id may be an end (the whole layer uses or is used).
- Processing order inside one layer is not a dependency: number the items (`1.`, `2.`) instead of chaining them with links.
- Put two frames that share a link in neighbouring rows: a link that skips a row may cross a frame (lint warning). Keep a row to about five items, otherwise the text is too small once the image fits the page width.
- No source check exists for this type: every frame, item and label needs a line in the fact-list with its source (code path, compose service, spec).

## 1b. Make the diagram match the repo

The JSON may say only what the repo says. `scripts/verify-diagrams.mjs` checks it with no Visual Paradigm, on Linux and Windows:

```bash
node .cursor/skills/unipass-graduation-report/scripts/verify-diagrams.mjs docs/specs/<owner>/uc/<name>.uc.json
```

| Kind | Checked against | Fails when |
|---|---|---|
| `erd` | Flyway migrations `V*.sql` | a table or column is not in a migration; type, length, PK, FK or NULL differs; a column is left out and the table is not `"partial": true`; a drawn relation has no foreign key |
| `sequence` | `docs/api/openapi.json`, server Java | a message `METHOD /path` is not an endpoint; a message `name(...)` to a Java participant has no such method; a participant named `…Controller`, `…Service` has no class |
| `class` | server Java | a class with `"entity": "JavaName"` has an attribute or operation the file lacks |
| `usecase` | `docs/specs/` | a use case with `"srs": "UP-XXX-NN"` (or a code in its name) names a code found in no spec; a `"source"` path does not exist |

Every diagram is also linted against the notation rules of the Visual Paradigm guides (`scripts/lib/notation.mjs`, rules and sources in [vpp-recipe.md](vpp-recipe.md), "Notation rules and sources"): an actor with no use case, include or extend between non-use-cases, an attribute with no visibility symbol, a fragment `alt` with one operand, an empty guard, a table with no primary key and a class generalization cycle are ERRORs; a missing multiplicity, a call with no return, participants out of first-use order, more than 20 use cases and a reserved word as column name are WARNs.

Extra optional fields the checker reads (the drawing script ignores them): `srs` and `source` on a use case, `entity` on a class, `partial` on an ERD table. Warnings (an analysis class with no `entity`, a use case with no code, a foreign key whose line is not drawn) do not fail but are reported and named in the reply.

An ERD is written from the migrations, never typed:

```bash
node .cursor/skills/unipass-graduation-report/scripts/verify-diagrams.mjs --scaffold-erd tblStop,tblRouteVariant,tblRouteVariantStop
```

Use the real type names (`integer`, `bigint`, `uuid`, `timestamptz`). A type Visual Paradigm cannot draw switches the diagram to `Name : type` labels, which is correct, so do not rewrite a type to make it look native.

`--describe` prints a reading guide of every diagram from the JSON; write the paragraph under the figure from it.

## 2. Generate

From the repo root:

```bash
node .cursor/skills/unipass-graduation-report/scripts/uc-to-vpp.mjs docs/specs/<owner>/uc/<name>.uc.json
```

Output next to the JSON:

- `<name>.vpp`: rebuilt from scratch each run. Edit the JSON, not the `.vpp`.
- `img/<diagram-id>.png`: white canvas (`diagramBackground` + `png_with_background` + flatten).
- `img/manifest.json`: for every diagram the SHA-256 of its JSON and of its PNG, the render time and the edition (`ce` for Community Edition). It proves that a PNG was drawn from the current JSON.

The script runs the source check of section 1b first and draws nothing when it finds an error (`--skip-source-check` exists for a draft that is not going into the thesis). A missing exported image, a blank image or a non-white corner fails the run. Visual Paradigm exists only on the Windows machines of the team; on Linux only `--xml-only` and `verify-diagrams.mjs` run.

After rendering and before embedding, prove the picture is current:

```bash
node .cursor/skills/unipass-graduation-report/scripts/verify-diagrams.mjs docs/specs/<owner>/uc/<name>.uc.json --check-images --final
node .cursor/skills/unipass-graduation-report/scripts/verify-diagrams.mjs docs/specs/<owner>/uc/<name>.uc.json --md docs/report/doc-sections/<section>.md
```

`--final` also rejects a manifest that was not made by Community Edition. Images drawn before the manifest existed have no entry: render them again.

`--xml-only` writes the intermediate XML. `--out DIR` changes the output folder (use a scratch folder to try a change without touching a teammate's images).

**Lint.** Every run first checks the JSON against the standards (UML 2.5.1 and [thesis-diagram-template.md](thesis-diagram-template.md)) and prints `Lint: N error(s), M warning(s)`. An error stops the run (dangling reference, include/extend pointing at each other, an actor in an include, PK that is NULL). A warning does not stop it but is a defect to fix before the image goes into the thesis: extend without extension point, lifeline without `boundary/control/entity`, call without return, last message not back to the user, alt without `else`, FK column without a line, class association without multiplicity, actor named like a code. `--lint-only` checks without calling Visual Paradigm, `--strict` turns warnings into errors. Fix the JSON, not the warning: do not rename things only to silence it. If a warning is a true exception, say why in the reply.

Recommended loop: `--lint-only` until clean → generate → Read every PNG → coverage line.

On Windows 11 Visual Paradigm prints a `wmic` IOException on every command. That is noise: the script ignores it and checks the real result.

## 3. Check the images

Open every new or changed PNG with the Read tool. Rendering: cut-off labels, a line through a shape, overlapping `<<include>>` / `<<extend>>` labels, a missing extension point, black or transparent background around actors, overlapping fragments, an actor renamed with a digit. Content, against the fact-list:

- [ ] Every actor, main-flow step and alternative flow is on the picture. A box that appears but whose step is missing still counts as missing.
- [ ] Arrow directions: `include` ends at the included case, `extend` ends at the base, generalization triangle at the parent, composition diamond at the whole.
- [ ] Sequence data layer: every repository call is the real method name (find/save/insert/update), a new JPA entity is created with `builder(...).build()` followed by its own self message `Entity()` (constructor) before `save`, an update is getter/setter then `save`, JDBC repositories show `INSERT/SELECT/UPDATE <Entity>`, no `tbl` in a lifeline or message, every entity of the flow is drawn or listed in the entity table.
- [ ] Sequence: messages are numbered 1..n (`autonumber`), the last number on the PNG equals the last numbered step of the text; each call that returns data has its dashed return; the last message reaches the user; guards read as business conditions; no secret or token in a message text.
- [ ] ERD: every FK column has its line, cardinality reads parent `1` to child `0..*`, types and lengths match `docs/database/`.
- [ ] Class: multiplicities on every association, owning FK in the database shows as composition or aggregation.

Fix the JSON and run again, at most 2 rounds. Compile OK or a pretty picture is not "correct": say which items of the fact-list are covered.

Watermarks: Community Edition stamps "Powered By Visual Paradigm Community Edition" in the bottom-right corner (a blank band is left for it). An **evaluation** copy of Visual Paradigm 18.0 stamps "Visual Paradigm Enterprise [evaluation copy]" diagonally across the whole image: do not put those images in the thesis. Use Community Edition or a licensed copy for the final images.

## 4. Embed in markdown

```markdown
![Hình 3.1 Sơ đồ use-case tổng quan của hệ thống](uc/img/uc-00-tong-quan.png)

*Hình 3.1 Sơ đồ use-case tổng quan của hệ thống*
```

After each detail use case image, add its scenario table (template in [thesis-diagram-template.md](thesis-diagram-template.md)). Link the `.vpp` and the JSON in the markdown header. Keep Mermaid only for diagram kinds this skill does not cover (activity, state), with the rules in "Not drawn by this skill" of [thesis-diagram-template.md](thesis-diagram-template.md).

## Limits

- Use case: association, actor and use-case generalization, include, extend with extension points, notes. No note anchor line. Keep a child use case off the exact row of its parent (the builder does this): Visual Paradigm draws a generalization between two level ellipses in the wrong place.
- Sequence: calls, returns, self-messages, notes, combined fragments, one activation bar per lifeline. No create/destroy message, no nested activation, no duration constraint.
- Class: attributes, operations, association, aggregation, composition, generalization, multiplicity.
- ERD: tables, columns, PK / FK / unique / nullable, FK lines. Physical data model.
- Component: Package frames in rows, component / node / artifact / actor / note items in one row per frame, dependencies with labels. No interface (lollipop), port, assembly connector or nested frame.
- Layout is automatic. Lines between two boxes of one row with a box in between detour under the row. Fine placement in Visual Paradigm is lost on the next run.
- Activity, state machine and data flow diagrams are not drawn by this tool and are not checked; their notation rules and sources are in [vpp-recipe.md](vpp-recipe.md).
- The checks cover facts (names, types, keys, endpoints, methods, codes). Layout and legibility are still read by eye (section 3).
- Recipe details: [vpp-recipe.md](vpp-recipe.md).

## References

| Item | Source |
|---|---|
| Thesis layout | [thesis-diagram-template.md](thesis-diagram-template.md), from the PTIT report "Hệ thống tuyển dụng thông minh" (2025) |
| Standards rules | Fact-list, relationship reasons, size limits and the verify loop adapted from the team's `diagram-skills-package` (its Mermaid / PlantUML renderers are not used here) |
| Visual Paradigm CLI | `C:\Program Files\Visual Paradigm CE 17.2\scripts\*.bat` (or `Visual Paradigm 18.0`) |
| Property names and values | `lib\openapi.jar` of the install, read with `javap -constants` (`IAssociationEnd`, `IConnectorUIModel`, `IUseCaseUIModel`, `IMessage`, `IDBColumn`) |
| XML format | `ExportXML` of Visual Paradigm samples + ImportXML probes |
| UML 2.5.1 | https://www.omg.org/spec/UML/2.5.1 |
| Visual Paradigm guides (use case, class, sequence, activity, state machine, DFD, ERD) | https://www.visual-paradigm.com/guide/ , read 17/11/2026, details in [vpp-recipe.md](vpp-recipe.md) |
