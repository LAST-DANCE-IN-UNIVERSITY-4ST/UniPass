---
name: unipass-uc-vpp
description: Turn UniPass use-case, sequence, class, and ER diagrams into a Visual Paradigm project (.vpp) and Visual Paradigm-rendered PNG images, from one JSON source per module. Use when the user asks to draw, convert, export, or capture UC / sequence / class / ERD in Visual Paradigm, after generating overview docs that contain diagrams, or to put diagram images into docs or the thesis.
---

# Diagrams to Visual Paradigm

One JSON file describes the diagrams of one module (use case, sequence, class, ERD). A script turns it into a `.vpp` project and one **white-background** PNG per diagram. Visual Paradigm itself draws the PNG.

Approved tool: Visual Paradigm Community Edition 17.2 at `C:\Program Files\Visual Paradigm CE 17.2` (user decision 13/11/2026). Also finds `C:\Program Files\Visual Paradigm 18.0`, or `--vp-home` / `VP_HOME`.

## When to run

Run this skill **after** writing or updating function docs that include diagrams (`unipass-overview-docs`, module UC markdown, thesis figures):

1. Update `docs/specs/<owner>/uc/<name>.uc.json` (or create it).
2. Run the script below.
3. Embed `img/<diagram-id>.png` in the markdown. Replace Mermaid UC / sequence / class / ER blocks with the VP images when the JSON has them.

Do not invent a use case, class, table, or message that no SRS / database doc / Answer cell supports.

## 1. JSON source

Path: `docs/specs/<owner>/uc/<name>.uc.json`. One file per module. Put the overview use-case diagram first, then detail UC, then sequence / class / ERD for that module.

Every diagram needs `id`, `name` (ascii file-safe), and `type`:

| `type` | Required fields |
|---|---|
| `usecase` (default) | `system`, `actors`, `useCases`, `links` |
| `sequence` | `participants`, `steps` |
| `class` | `classes`, optional `relations` |
| `erd` | `tables`, optional `relations` |

### Use case

```json
{
  "id": "uc-01-mang-luoi",
  "name": "UC F1 - Mang luoi",
  "type": "usecase",
  "system": "F1. Mạng lưới",
  "actors": [
    { "id": "qtm", "name": "Quản trị mạng lưới" },
    { "id": "thu", "name": "Module Thu", "side": "right" }
  ],
  "useCases": [
    { "id": "net01", "name": "UC-NET-01 Quản lý tổ chức & tuyến" }
  ],
  "links": [
    { "type": "association", "from": "qtm", "to": "net01" },
    { "type": "include", "from": "net01", "to": "operator" },
    { "type": "extend", "from": "variant", "to": "net01" }
  ]
}
```

`links[].type`: `association` (actor → UC), `include` (base → included), `extend` (extension → base). Same actor `id` across diagrams shares one model.

### Sequence

```json
{
  "id": "seq-01-quet-len-xuong",
  "name": "Seq F3 - Quet len xuong",
  "type": "sequence",
  "participants": [
    { "id": "hk", "name": "Hành khách / Cổng", "kind": "actor" },
    { "id": "do", "name": "Module Đo" },
    { "id": "thu", "name": "Module Thu" }
  ],
  "steps": [
    { "from": "hk", "to": "do", "text": "Quẹt lên" },
    {
      "fragment": "alt",
      "operands": [
        { "guard": "vé thời gian", "steps": [{ "from": "do", "to": "thu", "text": "TicketLifecycle" }] },
        { "guard": "ví buýt", "steps": [{ "from": "do", "to": "thu", "text": "Wallet.hold" }] }
      ]
    },
    { "note": "Quên xuống: không release", "over": "do" }
  ]
}
```

`fragment`: `alt` | `opt` | `loop` | `par` | `break` | `critical`. Self-message: same `from` and `to`.

### Class

```json
{
  "id": "class-01-module-do",
  "name": "Class - Module Do",
  "type": "class",
  "classes": [
    {
      "id": "ride",
      "name": "Ride",
      "attributes": ["-rideId: UUID", "-distanceM: int"],
      "operations": ["+openFromTapIn(tapIn: TapEvent): Ride"]
    }
  ],
  "relations": [
    { "type": "association", "from": "ride", "to": "tap" },
    { "type": "generalization", "from": "child", "to": "parent" }
  ]
}
```

Attribute / operation strings use UML visibility (`-` private, `+` public).

### ERD

```json
{
  "id": "erd-01-module-do",
  "name": "ERD - Module Do P0",
  "type": "erd",
  "tables": [
    {
      "id": "ride",
      "name": "tblRide",
      "columns": ["RideId uuid PK", "TapInId uuid FK", "DistanceM integer NULL"]
    }
  ],
  "relations": [{ "child": "ride", "parent": "tap" }]
}
```

Column flags: `PK`, `FK`, `NULL`. Prefer Visual Paradigm-known types (`integer`, `bigint`, `varchar(n)`, `date`, `timestamp`, `uuid` is shown as `Name : uuid` because CE has no uuid native type).

## 2. Generate

```bash
node .cursor/skills/unipass-uc-vpp/scripts/uc-to-vpp.mjs docs/specs/<owner>/uc/<name>.uc.json
```

Output next to the JSON:

- `<name>.vpp` — rebuilt from scratch each run; edit the JSON, not the `.vpp`
- `img/<diagram-id>.png` — white canvas (`diagramBackground` + `png_with_background` + flatten); actors share the same white as the System box

`--xml-only` writes the intermediate XML. `--out DIR` changes the output folder.

## 3. Check the images

Open every new or changed PNG with the Read tool. Look for: cut-off labels, black/transparent background around actors, overlapping fragments, wrong FK, actor renamed with a digit. Fix the JSON and run again.

Community Edition stamps "Powered By Visual Paradigm Community Edition" on every image.

## 4. Embed in markdown

```markdown
![UC tổng quan](uc/img/uc-00-tong-quan.png)
![Sequence quẹt](uc/img/seq-01-quet-len-xuong.png)
![Class Module Đo](uc/img/class-01-module-do.png)
![ERD P0](uc/img/erd-01-module-do.png)
```

Link the `.vpp` and the JSON in the markdown header. Keep Mermaid only for diagram kinds this skill does not cover yet (activity, state).

## Limits

- Use case: association, include, extend. No generalization of actors yet.
- Sequence: messages, self-messages, notes, combined fragments. No create/destroy message, no duration constraint.
- Class: attributes, operations, association, generalization.
- ERD: tables, columns, FK lines. Physical data model.
- Layout is automatic. Fine placement in Visual Paradigm is lost on the next run.
- Recipe details: [reference.md](reference.md).

## References

| Item | Source |
|---|---|
| Visual Paradigm CLI | `C:\Program Files\Visual Paradigm CE 17.2\scripts\*.bat` |
| XML format | `ExportXML` of Visual Paradigm samples + ImportXML probes |
| UML 2.5.1 | https://www.omg.org/spec/UML/2.5.1 |
