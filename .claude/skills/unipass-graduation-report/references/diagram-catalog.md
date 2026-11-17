# Diagram catalog

Source: the reference thesis `assets/[ĐỒ ÁN] - Hệ Thống Tuyển Dụng Thông Minh.pdf` (PTIT, 2025, 106 pages; list of figures read from its table of contents). It is a model of which figures a committee at this school expects, not of content. The reference mixes UML, architecture drawings, screenshots and charts. Only the first group is "UML" and is checked by script; the rest have their own checks below.

Never draw a figure without asking the human: which figure, where, draw or not (SKILL.md step 6). Never say a picture was inserted into the Doc: the human inserts it.

## 1. Figures in the reference and what UniPass uses

| Reference figure (chapter) | Kind | UniPass counterpart | Source of truth | Tool | Check |
|---|---|---|---|---|---|
| 2.1 Overall AI architecture, 5.4 System architecture | Architecture / component | System architecture; the AI chatbot agent architecture (proposed) | `docker-compose.yml` services, `CLAUDE.md` Architecture, `docs/specs/architecture/` | Mermaid `flowchart` (components) | Group A below |
| 2.2 Data processing flow | Process flow | Chatbot tool-call flow and RAG flow (proposed); DTi allocation flow | Spec of the feature, `CLAUDE.md` rules | Mermaid `flowchart` (activity) | Group B |
| 3.1 Overview use case | UML use case | Overview per module (Thu, Đo, Chia và Duyệt) | SRS codes under `docs/specs/<owner>/` | Mermaid flowchart with subgraph (`mermaid-conventions.md`) | Group C |
| 3.2 to 3.18 Detail use case + scenario table | UML use case + table | One per main function, followed by the table (name, description, actor, pre/post condition, main flow, exceptions) | SRS | Mermaid flowchart, no subgraph | Group C |
| 3.19 Analysis entity diagram | UML class | Entity classes per group (wallet, ticket, ride, clearing), not one diagram for all | `docs/database/`, entity files | Mermaid `classDiagram` | Group C |
| 4.1 Database design | ERD | ERD per group of the P0 tables | Flyway migrations | Mermaid `erDiagram` from `--scaffold-erd` | Group C |
| 4.2 to 4.12 Sequence per main function | UML sequence | Tap-in/tap-out, hold/release, ticket purchase, DTi allocation, approval; chatbot tool call (proposed) | `docs/api/openapi.json`, Java classes | Mermaid `sequenceDiagram`, lifelines actor, boundary, control, entity | Group C |
| (outline of the Doc, 2.2 "hoạt động") | UML activity | Money flows with branches (cash vs electronic, approval) | SRS steps | Mermaid `flowchart` | Group B |
| (not in reference; add only with a source) | UML state | Life of a ride, a card, a settlement run | `docs/database/` status columns and their allowed values | Mermaid `stateDiagram-v2` | Group B |
| 5.1 to 5.3 Folder structure | Tree | `server/`, `frontend/`, `api/`, `mobile/` | `ls` output at the pinned commit | Text block in the thesis, not a drawing | Group D |
| 5.5 to 5.28 Screens | Screenshot | Screens of passenger, operator, clearing | The running app | Human takes the picture | Group D |
| 5.29 to 5.31 Accuracy charts | Chart | Chatbot evaluation result (only after a real run) | Test log | `dataviz` skill | Group D |
| 1.1 to 1.3 Other systems | Screenshot | Survey of similar systems | The websites the human names | Human | Group D |

## 2. Check groups

**Group C: checked by `verify-diagrams.mjs` (exists).** Steps are in SKILL.md step 6 and `mermaid-conventions.md`: the AI writes Mermaid (an ERD from `--scaffold-erd`), `mermaid-to-vpp.mjs` converts it to the spec JSON, `verify-diagrams.mjs <json>` with 0 errors, render with `uc-to-vpp.mjs` (Visual Paradigm CE, Windows only), look at every PNG, `--check-images --final`, `--describe` for the explanation text, `--md` for the caption, register. On Linux the render stops: say "chưa render" and do not send. The check proves the figure matches the source it cites, not that the business rule is right.

**Group A: architecture.** Names of boxes come from a file, not memory: compose service names from `docker-compose.yml`, packages from `server/src/main/java/vn/unipass`, API paths from `openapi.json`. Each arrow is a call that exists (in-process call, HTTP, Redis signal, SQL). `CLAUDE.md` forbids internal HTTP between the three modules, so no arrow between them is HTTP. A planned component (the chatbot) is drawn with a dashed border and a note "đề xuất, chưa xây dựng". No script checks this yet: the human reads it against the files, and the reply says so. Proposed script: `scripts/verify-arch.mjs` that lists node names not found in compose or the source tree.

**Group B: activity, flow, state.** Write numbered steps from the SRS or the spec first, then the diagram from those steps. Every decision node has all its branches named. Every state in a state diagram is a value that exists in a status column or enum (`grep`). Not covered by a script: say so in the reply.

**Group D: not UML.** A screenshot is made by the human from the running app. A tree is the real `ls` or `tree` output, cut to the folders the text names. A chart comes only from a log, with the method stated; no log, no chart.

## 3. Render tools

| Tool | Status | Use |
|---|---|---|
| `mermaid-to-vpp.mjs` then Visual Paradigm CE 17.2 | Approved (user, 13/11/2026); the render runs on Windows only | Use case, sequence, class, ERD (group C) |
| Mermaid for the human to render (draw.io Arrange > Insert > Advanced > Mermaid, or the Mermaid live editor) | Source file only, nothing installed in the repo | Architecture, activity, state, flow (groups A and B). Source in `docs/report/diagrams/<name>.mmd` |
| PlantUML | Dropped. Mermaid covers every figure above and the repo already checks Mermaid-derived specs | |

## 4. Explaining a figure

The paragraph under a figure lists what the figure draws and nothing else. For group C take it from `--describe`. For group A and B take it from the source file's own node and arrow list. Each paragraph names the diagram kind in plain words first ("sơ đồ tuần tự, thể hiện thứ tự các thông điệp giữa các thành phần"), and the caption is `Hình x.y. Tên` below the figure. The reference drew one entity diagram and one ERD at an unreadable size: split by group.
