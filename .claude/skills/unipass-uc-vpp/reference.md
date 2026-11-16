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

## Quirks

- Duplicate root model names become `Name`, `Name2`, … Share actors / classes / tables across diagrams.
- Community Edition: corner watermark. An evaluation copy of 18.0: diagonal watermark over the whole image.
- `ExportXML` of an evaluation copy leaves the diagrams and messages out; judge a probe by its PNG.
- Windows 11 has no `wmic`: every command prints an IOException trace and still succeeds (`vp.mjs` filters it).
- Old `.vpp` needs `-upgrade-project` once.
