# Visual Paradigm XML recipes

Verified on Visual Paradigm CE 17.2 (13–14/11/2026) and Visual Paradigm 18.0 (15/11/2026) with `ImportXML` + `ExportDiagramImage -type png_with_background`. Property names and enum values come from `lib\openapi.jar` (`javap -constants -cp openapi.jar com.vp.plugin.model.IAssociationEnd`, ...).

## Pipeline

1. Build XML in the `http://www.visual-paradigm.com/product/vpuml/modelexporter` namespace.
2. Delete any existing `.vpp`, then `ImportXML -project out.vpp -file in.xml`.
3. `ExportDiagramImage -project out.vpp -out DIR -diagram @list.txt -type png_with_background`.

Use a diagram name list file: a bare `*` is expanded by the Windows Java launcher. Prefer `png_with_background` so actors and dashed lifelines stay visible on a white canvas (plain `png` is transparent and looks black in a dark IDE).

Every diagram sets `ColorProperty name="diagramBackground"` to white. Actors live **outside** the System rectangle; without that property Visual Paradigm paints the outer canvas with the app theme (often dark). Use-case diagrams also put a borderless white `NOTE` under the full bounds. After export the script flattens each PNG onto opaque white.

Shapes carry no `FillColor`: Visual Paradigm's defaults (light blue UML, orange DBTable) are the template look. Only the canvas and spacer notes are filled white.

## Connectors

| Need | Recipe |
|---|---|
| Arrow heads, triangles, diamonds drawn at the ends | `DiagramElementProperties`: `IntegerProperty connectorStyle=1` (oblique) + `BooleanProperty requestRebuild=true`. Without the rebuild, diamonds come out bent and generalization triangles vanish |
| Points | On shape borders, `useFromShapeCenter=false`. A detour is just more `Point`s; the rebuild keeps them |
| `connectorStyle` values | 0 rectilinear, 1 oblique, 2 curve, 3 use default, 4 round oblique, 5 round rectilinear |

## Use case

| Element | Needed |
|---|---|
| Actor / UseCase / System | `<Model id modelType name>` + `StringProperty name`. With a System, use cases are its `ChildModels` and their shapes its `ChildShapes`. Without one, both sit at the root |
| Association | Ends + `FromEnd` / `ToEnd` AssociationEnd |
| Actor generalization | `modelType="Generalization"`, `from` = parent, `to` = child (triangle drawn at `from`) |
| Include / Extend | `from` / `to` + Stereotype (`baseType` Include / Extend) |
| Extend direction | Store `from = base`, `to = extension` (VP draws the arrow head at `from`) |
| Extension point | `modelType="ExtensionPoint"` in the use case `ChildModels`; Extend gets `ModelRefProperty name="extensionPoint"`; use case shape gets `BooleanProperty showExtensionPoint=true`. VP lists only points that an Extend references |
| Extension point size | Ellipse height = 50 + 28 + 20 per point |
| Include / Extend label | Caption `side="None"`, width 90, `showConnectorName=0`, `requestResetCaption=true` |
| Note | `modelType="NOTE"` + `HTMLProperty documentation`, shape `NOTE` with a Center caption |

## Sequence (`InteractionDiagram`)

| Element | Needed |
|---|---|
| Frame | `modelType="Frame"`, `type=sd`, `baseY`. Lifelines and messages are its children |
| Diagram | `_rootFrame` → Frame, `showDiagramFrame=false` |
| Lifeline | `InteractionLifeLine` or `InteractionActor` |
| Boundary / control / entity icon | Stereotype model `name=boundary|control|entity`, `baseType=InteractionLifeLine`; lifeline `ModelRefsProperty stereotypes` → it |
| Activation | Lifeline `ModelsProperty name="activations"` holding `modelType="Activation"`; shape `Activation` (width 10) in the lifeline `ChildShapes`; message `fromActivation` / `toActivation` refs and connector `from` / `to` on the activation shapes. An actor gets its own full-height bar from VP |
| Message | `modelType="Message"`, shapeType `Message`, `from` / `to` lifeline models. VP prefixes the caption with `n:` |
| Return message | `ModelProperty name="actionType"` holding `<Model modelType="ActionTypeReturn"/>`: dashed line, open head |
| Combined fragment | `CombinedFragment` + `InteractionOperand` children, `interactionOperator`, `coveredLifeLines` |
| Note | `modelType="NOTE"`, shapeType `NOTE` |

## Class (`ClassDiagram`)

| Element | Needed |
|---|---|
| Class | Attributes / Operations as `ChildModels`. Do **not** set `requestFitSize=true` or the box may export empty. A class needs a `FreeMove` caption or its name is not drawn |
| Association | Same pattern as use-case associations |
| Aggregation / composition | `StringProperty aggregationKind` on the **whole** end: `Aggregation` (hollow) or `Composited` (filled). `Shared` is not a value |
| Multiplicity | `StringProperty multiplicity` on each end |
| Generalization | `from` = superclass, `to` = subclass |

## ERD (`ERDiagram`)

| Element | Needed |
|---|---|
| Table | `modelType="DBTable"`, columns `DBColumn` |
| Column flags | `BooleanProperty primaryKey` (key icon), `nullable` (`N`), `unique` (red `U`) |
| Column type | `StringProperty type` + `IntegerProperty length` (+ `scale` for decimal). Drawn as written: integer, bigint, smallint, tinyint, varchar, char, numeric, decimal, float, double, date, time, timestamp, bit, binary. Drawn wrongly as integer: text, boolean, datetime, uuid → put `Name : type` in the column name and omit the type property |
| Shape | No `requestFitSize`, no fill (default orange) |
| FK | `DBForeignKey` connector, `from` = referenced table, `to` = referencing table; dashed crow's feet |

## Component (`ComponentDiagram`)

Verified on Visual Paradigm CE 18.1 (20/11/2026) with ImportXML probes and ExportXML.

| Element | Needed |
|---|---|
| Layer frame | `modelType="Package"`, items as its `ChildModels`, item shapes in its `ChildShapes` (absolute coordinates). `FillColor` white so the blue items stay readable. `DiagramElementProperties` `IntegerProperty modelElementNameAlignment=0` puts the name top left (2 top right; none centres it inside the body, where lines cross it) |
| Component / Artifact | `modelType="Component"` / `"Artifact"`, shape needs `Caption side="Center"` covering the box, or the name is not drawn (`FreeMove` draws nothing). VP adds the `<<component>>` / `<<artifact>>` line and the icon |
| Node | `modelType="Node"`, draws its name without a caption |
| Actor | `modelType="Actor"` is accepted inside a Package of a component diagram, `Caption side="South"` |
| Line break in a name | `&#10;` in the `name` attribute and property |
| Dependency | `modelType="Dependency"`, `from` client, `to` supplier: VP draws the open arrow at `to`. Name = label, `Caption` placed by hand. Connector `connectorStyle=1` **without** `requestRebuild`: a rebuild snaps the end to the actor figure and runs the line through its name |

## Quirks

- Duplicate root model names become `Name`, `Name2`, … Share actors / classes / tables across diagrams.
- Community Edition: corner watermark. An evaluation copy of 18.0: diagonal watermark over the whole image.
- `ExportXML` of an evaluation copy leaves the diagrams and messages out; judge a probe by its PNG.
- Windows 11 has no `wmic`: every command prints an IOException trace and still succeeds (`vp.mjs` filters it).
- Old `.vpp` needs `-upgrade-project` once.

## Notation rules and sources

Read on 17/11/2026 from the Visual Paradigm guides. What a page does not say is listed under it and is not filled in from memory: for those points use the OMG specification, UML 2.5.1 (https://www.omg.org/spec/UML/2.5.1). `https://www.uml-diagrams.org/class-reference.html` could not be read (the site's certificate was refused); nothing in this file comes from it, so re-check it when the site works.

`scripts/lib/notation.mjs` enforces the rules marked **[check]**; `verify-diagrams.mjs` runs it on every diagram.

### Use case ([guide](https://www.visual-paradigm.com/guide/uml-unified-modeling-language/what-is-use-case-diagram/))

- Actor: outside the system boundary, named by a noun. **[check]** Each actor connects to at least one use case.
- Use case: an oval, named "verb + noun" or a noun phrase. System boundary: a box around the use cases; a large system may give each module its own box.
- Communication link: a solid line from actor to use case. **[check]** Joins an actor and a use case only.
- Include: dotted arrow with `<<include>>`, arrowhead at the included use case, base at the tail. Extend: dotted arrow with `<<extend>>`, arrowhead at the base, extending use case at the tail, added at an extension point. **[check]** Both join two use cases.
- Generalization: solid line with a triangle at the parent. **[check]** Both ends are the same kind.
- Steps: actors first (who uses, installs, maintains, shuts down the system, which other systems touch it), then use cases (what each actor needs, what is created, read, updated, deleted, which outside events arrive), start at the top level and refine, organize from the actor's view, show what the system does and not how. **[check]** More than about 20 use cases in one diagram: warning.
- Not on the page: actor generalization, primary and secondary actors, how to write the use case description.

### Class ([guide](https://www.visual-paradigm.com/guide/uml-unified-modeling-language/uml-class-diagram-tutorial/))

- Up to three compartments: name (the only mandatory one), attributes, operations. Attribute type after a colon; operation return type after a colon at the end of the signature, parameter type after a colon after the parameter name. An abstract class name is in italics.
- Visibility: `+` public, `-` private, `#` protected. **[check]** Every attribute and operation starts with a symbol; attributes read `-name: Type`, operations `+name(param: Type): Return`.
- Parameter direction `in`, `out`, `inout` may precede the parameter name.
- Generalization: solid line, hollow arrowhead from child to parent. **[check]** No cycle.
- Association: solid line, named by a verb phrase. Aggregation: unfilled diamond at the whole, parts live separately. Composition: filled diamond at the whole, parts live and die with it. Dependency: dashed line with an open arrow. Realization: interface to implementing class.
- **[check]** Association, aggregation and composition carry both multiplicities (warning).
- Not on the page: role names, interface stereotype, multiplicity range symbols, drawing steps, arrow direction of a dependency, line shape of a realization.

### Sequence ([guide](https://www.visual-paradigm.com/guide/uml-unified-modeling-language/what-is-sequence-diagram/))

- Lifeline: a vertical line for one participant. Actor: an external role (a person, hardware, another subject); one person may play several actors.
- Activation: a thin rectangle on the lifeline; top and bottom mark the start and the end of the operation.
- Messages: call, return (information back to the caller of an earlier message), self, recursive (a self-message whose activation stacks on the sender's), create, destroy, duration, note.
- Fragments: a box with the operator at the top left. `alt` (several branches, one runs), `opt` (runs if the condition is true), `par`, `loop` (guard gives the basis), `region` (critical region), `neg` (invalid interaction), `ref` (interaction defined elsewhere), `sd` (whole diagram). Fragments nest.
- Order: time runs top to bottom; vertical distance has no timing meaning; participants are conventionally placed left to right in the order they first take part.
- **[check]** `alt` has at least two operands, `opt`, `loop`, `break`, `critical` exactly one; every operand has a guard; a call that crosses lifelines has a return (warning); participants are in first-use order (warning); more than 25 messages: split (warning).
- Not on the page: arrow styles for synchronous and asynchronous messages, guard syntax, the `break` fragment, drawing steps. The tool draws only the fragments in `SKILL.md` "Limits".

### Activity ([guide](https://www.visual-paradigm.com/guide/uml-unified-modeling-language/what-is-activity-diagram/)) (not drawn, not checked by the tool)

- Initial node, activity final node (stops all control and object flows), action, control flow, object flow, object node, decision (one path only), merge (brings alternative paths back), fork (parallel flows), join, swimlane or partition (activities of the same actor).
- Not on the page: guard syntax `[condition]`, symbol shapes, flow final node, multiple final nodes, drawing steps. Write the guards as `[điều kiện]` after OMG UML 2.5.1 and check every branch against a rule in the SRS.

### State machine ([guide](https://www.visual-paradigm.com/guide/uml-unified-modeling-language/what-is-state-machine-diagram/)) (not drawn, not checked by the tool)

- Initial pseudo-state (solid circle), final state (concentric circles; an open-loop machine may end, a closed-loop machine has none), state, transition labelled by its event (no event and no action: automatic transition), `Entry / action` and `Exit / action` inside a state, activities (ongoing, ended by an event) against actions (atomic), composite states with at most one initial and one final state, history state, concurrent regions.
- Not on the page: choice pseudo-states, the label syntax event [guard] / action, `Do` notation, history symbols.

### Data flow ([guide](https://www.visual-paradigm.com/guide/data-flow-diagram/what-is-data-flow-diagram/)) (not drawn, not checked by the tool)

- Process: rounded rectangle with an id, at least one input and one output flow. Data flow: arrow. Data store: needs an input and an output flow and connects to a process. External entity: rectangle, connects to a process.
- Names: process = verb + singular noun; unique per symbol type across levels; numbers 1, 1.1, 1.1.1.
- Context diagram (level 0): one process named after the system, numbered 0, all external entities and main flows, no data store, one page. Leveling is top-down; balancing: inputs and outputs of level n and n+1 are the same; at most nine processes per lower diagram.
- Mistakes: flow between two entities, between entity and store, between two stores; black hole (input, no output); miracle (output, no input); grey hole (output exceeds input).
- Not on the page: Yourdon-DeMarco and Gane-Sarson shapes. Other guides: https://www.visual-paradigm.com/guide/data-flow-diagram/logical-vs-physical-data-flow-diagrams/

### ERD ([guide](https://www.visual-paradigm.com/guide/data-modeling/what-is-entity-relationship-diagram/), [class to ERD mapping](https://www.visual-paradigm.com/guide/mapping-class-diagrams-to-entity-relationship-diagrams-erd-a-beginners-step-by-step-guide/))

- Entity: rounded rectangle, name on top, attributes in the body. Attribute: a column with a name and a type the target database supports. PK: unique per record. FK: points to a PK elsewhere, need not be unique. Relationship: a connector; cardinality: crow's foot, one-to-one, one-to-many, many-to-many; in a physical ERD a many-to-many is split into two one-to-many through a junction table.
- Levels: conceptual (entities and relationships only, only level with generalization), logical (columns, types optional), physical (columns with type, length, nullability, PK, FK; the actual blueprint). UniPass draws the physical level for the thesis chapter on the database.
- Reserved words are not used as entity or column names. **[check]** Warning.
- **[check]** Every table has a primary key; every relation names two tables of the diagram; a table with no relation line is a warning.
- Mapping: class to table; attribute to column; one-to-many: foreign key on the many side; many-to-many: junction table whose two keys form the composite key; one-to-one: foreign key marked unique; inheritance: single table (discriminator, nullable subtype columns), class table (child key is PK and FK), concrete table; composition: FK to the container, mandatory on the container side; association with attributes: its own entity.
- Not on the page: zero-or-one, one-or-many, zero-or-many symbols; composite, derived, multivalued attributes; aggregation mapping.
