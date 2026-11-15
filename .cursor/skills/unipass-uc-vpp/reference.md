# Visual Paradigm XML recipes

Verified on Visual Paradigm CE 17.2 (13–14/11/2026) with `ImportXML` + `ExportDiagramImage -type png_with_background`.

## Pipeline

1. Build XML in the `http://www.visual-paradigm.com/product/vpuml/modelexporter` namespace.
2. Delete any existing `.vpp`, then `ImportXML -project out.vpp -file in.xml`.
3. `ExportDiagramImage -project out.vpp -out DIR -diagram @list.txt -type png_with_background`.

Use a diagram name list file: a bare `*` is expanded by the Windows Java launcher. Prefer `png_with_background` so actors and dashed lifelines stay visible on a white canvas (plain `png` is transparent and looks black in a dark IDE).

Every diagram sets `ColorProperty name="diagramBackground"` to white. Actors live **outside** the System rectangle; without that property Visual Paradigm paints the outer canvas with the app theme (often dark), so black stickmen disappear while the white System box stays bright. Use-case diagrams also put a borderless white `NOTE` under the full bounds (actors + System) so that margin is the same paint as the UC area. After export the script flattens each PNG onto opaque white.

## Use case

| Element | Needed |
|---|---|
| Actor / UseCase / System | `<Model id modelType name>` + `StringProperty name`. Use cases are `ChildModels` of System |
| Association | Ends + `FromEnd` / `ToEnd` AssociationEnd |
| Include / Extend | `from` / `to` + Stereotype (`baseType` Include / Extend) |
| Extend direction | Store `from = base`, `to = extension` (VP draws the arrow head at `from`) |
| Connector | Bounding box `x y width height`, `Points` on shape borders, `useFromShapeCenter=false` |
| Include / Extend label | Caption `side="None"`, `showConnectorName=0`, `requestResetCaption=true` |

## Sequence (`InteractionDiagram`)

| Element | Needed |
|---|---|
| Frame | `modelType="Frame"`, `type=sd`, `baseY`. Lifelines and messages are its children |
| Diagram | `_rootFrame` → Frame, `showDiagramFrame=false` |
| Lifeline | `InteractionLifeLine` or `InteractionActor` |
| Message | `modelType="Message"`, shapeType `Message`, `from` / `to` lifeline models |
| Combined fragment | `CombinedFragment` + `InteractionOperand` children, `interactionOperator`, `coveredLifeLines` |
| Note | `modelType="NOTE"`, shapeType `NOTE` |

## Class (`ClassDiagram`)

| Element | Needed |
|---|---|
| Class | Attributes / Operations as `ChildModels`. Do **not** set `requestFitSize=true` or the box may export empty |
| Shape | Explicit `FillColor`, `Line`, `requestFitSize=false`, `presentationOption=0` |
| Association | Same pattern as use-case associations |

## ERD (`ERDiagram`)

| Element | Needed |
|---|---|
| Table | `modelType="DBTable"`, columns `DBColumn` |
| Column type | CE draws `integer`, `bigint`, `varchar(n)`, `date`, `timestamp`, … Unknown types (e.g. `uuid`) → put `Name : type` in the column name and omit the type property |
| Shape | Same as class: no `requestFitSize`, explicit fill and line |
| FK | `DBForeignKey` connector between tables |

## Quirks

- Duplicate root model names become `Name`, `Name2`, … Share actors / classes / tables across diagrams.
- Community Edition watermark on every image.
- Old `.vpp` needs `-upgrade-project` once.
