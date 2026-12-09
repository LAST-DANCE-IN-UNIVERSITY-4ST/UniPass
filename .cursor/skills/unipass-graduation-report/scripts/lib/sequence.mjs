import { COLOR_WHITE, DIAGRAM_BACKGROUND_WHITE, LABEL_H, captionXml, fillXml, connectorXml, escapeXml, fail, round, textWidth, uniqueIds, watermarkSpacer } from "./xml.mjs"

const TOP = 40
const HEAD_H = 40
const LIFELINE_MIN_W = 100
const ACTOR_W = 50
const MIN_GAP = 160
const MESSAGE_STEP = 40
const SELF_W = 40
const SELF_H = 20
const SELF_STEP = 55
const NOTE_MAX_W = 260
const NOTE_LINE_H = 16
const ACTIVATION_W = 10
const ACTIVATION_PAD = 8
const FRAGMENT_OPERATORS = new Set(["alt", "opt", "loop", "par", "break", "critical"])
/** Robustness kinds draw the boundary / control / entity icon on top of the lifeline. */
const ROBUSTNESS_KINDS = new Set(["boundary", "control", "entity"])
const PARTICIPANT_KINDS = new Set(["actor", "lifeline", ...ROBUSTNESS_KINDS])

export const SEQUENCE_STEREOTYPES = [...ROBUSTNESS_KINDS]
  .map((kind) => `\t\t<Model id="st_${kind}" modelType="Stereotype" name="${kind}"><ModelProperties><StringProperty name="name" value="${kind}"/><StringProperty name="baseType" value="InteractionLifeLine"/></ModelProperties></Model>\n`)
  .join("")

function kindOf(step, where) {
  if (step.fragment) return "fragment"
  if (step.note !== undefined) return "note"
  if (step.from && step.to) return "message"
  fail(`${where}: a step is a message {from,to,text}, a note {note,over} or a fragment {fragment,operands}`)
}

function validateSteps(steps, ids, where) {
  for (const step of steps) {
    const kind = kindOf(step, where)
    if (kind === "message") {
      if (!ids.has(step.from) || !ids.has(step.to)) fail(`${where}: message "${step.text}" uses an unknown participant`)
      if (!step.text) fail(`${where}: message ${step.from} -> ${step.to} needs text`)
      if (step.type !== undefined && step.type !== "call" && step.type !== "return") fail(`${where}: message "${step.text}" type must be call or return`)
    } else if (kind === "note") {
      for (const id of [step.over].flat()) if (!ids.has(id)) fail(`${where}: note over unknown participant "${id}"`)
    } else {
      if (!FRAGMENT_OPERATORS.has(step.fragment)) fail(`${where}: fragment must be one of ${[...FRAGMENT_OPERATORS].join(", ")}`)
      if (!Array.isArray(step.operands) || step.operands.length === 0) fail(`${where}: fragment ${step.fragment} needs operands`)
      for (const operand of step.operands) validateSteps(operand.steps ?? [], ids, where)
    }
  }
}

function messagesOf(steps) {
  return steps.flatMap((step) => {
    if (step.fragment) return step.operands.flatMap((o) => messagesOf(o.steps ?? []))
    return step.from ? [step] : []
  })
}

/** Visual Paradigm prefixes each message with its sequence number. */
function messageLabelWidth(step, number) {
  return textWidth(`${number}: ${step.text}`) + 10
}

function noteSize(text) {
  const w = round(Math.min(NOTE_MAX_W, textWidth(text) + 24))
  const lines = Math.ceil((textWidth(text) + 24) / w)
  return { w, h: lines * NOTE_LINE_H + 16 }
}

function guardMargin(operands) {
  return Math.max(40, ...operands.map((o) => (o.guard ? textWidth(`[${o.guard}]`) + 50 : 40)))
}

/** Lowest participant a fragment covers and how far its left edge reaches past that lifeline. */
function fragmentReach(step, index) {
  let lo = Infinity
  const childMargins = []
  for (const operand of step.operands) {
    for (const inner of operand.steps ?? []) {
      if (inner.fragment) {
        const reach = fragmentReach(inner, index)
        childMargins.push(reach)
        lo = Math.min(lo, reach.lo)
      } else if (inner.note !== undefined) {
        for (const id of [inner.over].flat()) lo = Math.min(lo, index.get(id))
      } else {
        lo = Math.min(lo, index.get(inner.from), index.get(inner.to))
      }
    }
  }
  const nested = Math.max(0, ...childMargins.filter((c) => c.lo === lo).map((c) => c.margin))
  return { lo, margin: guardMargin(step.operands) + nested }
}

function fragmentsOf(steps) {
  return steps.flatMap((step) => (step.fragment ? [step, ...step.operands.flatMap((o) => fragmentsOf(o.steps ?? []))] : []))
}

function horizontalLayout(participants, steps) {
  const index = new Map(participants.map((p, i) => [p.id, i]))
  const widths = participants.map((p) => (p.kind === "actor" ? ACTOR_W : round(Math.max(LIFELINE_MIN_W, textWidth(p.name) + 20))))
  const labelHalf = participants.map((p, i) => Math.max(widths[i], textWidth(p.name) + 10) / 2)
  const gaps = participants.slice(1).map((_, i) => Math.max(MIN_GAP, labelHalf[i] + labelHalf[i + 1] + 30))
  messagesOf(steps).forEach((step, i) => {
    const need = messageLabelWidth(step, i + 1)
    const a = index.get(step.from)
    const b = index.get(step.to)
    if (a === b) {
      if (a < gaps.length) gaps[a] = Math.max(gaps[a], need + SELF_W + 20)
      return
    }
    const lo = Math.min(a, b)
    const hi = Math.max(a, b)
    const span = gaps.slice(lo, hi).reduce((sum, g) => sum + g, 0)
    if (span < need + 40) gaps[hi - 1] += need + 40 - span
  })
  for (const fragment of fragmentsOf(steps)) {
    const reach = fragmentReach(fragment, index)
    if (reach.lo > 0 && Number.isFinite(reach.lo)) gaps[reach.lo - 1] = Math.max(gaps[reach.lo - 1], reach.margin + 25)
  }
  const centers = [0]
  gaps.forEach((g, i) => centers.push(centers[i] + g))
  return { index, widths, labelHalf, centers }
}

function verticalLayout(steps, geo, prefix) {
  const messages = []
  const notes = []
  const fragments = []
  let number = 0

  function place(list, start) {
    let cursor = start
    let left = Infinity
    let right = -Infinity
    for (const step of list) {
      if (step.fragment) {
        const top = cursor + 5
        let opTop = top
        let innerLeft = Infinity
        let innerRight = -Infinity
        const operands = []
        for (const operand of step.operands) {
          const inner = place(operand.steps ?? [], opTop + 15)
          const bottom = Math.max(inner.cursor + 15, opTop + 50)
          operands.push({ guard: operand.guard ?? "", top: opTop, h: bottom - opTop })
          innerLeft = Math.min(innerLeft, inner.left)
          innerRight = Math.max(innerRight, inner.right)
          opTop = bottom
        }
        const fragment = {
          id: `${prefix}frag${fragments.length}`,
          operator: step.fragment,
          left: innerLeft - guardMargin(operands),
          right: innerRight + 40,
          top,
          bottom: opTop,
          operands,
        }
        fragments.push(fragment)
        left = Math.min(left, fragment.left)
        right = Math.max(right, fragment.right)
        cursor = opTop + 15
      } else if (step.note !== undefined) {
        const over = [step.over].flat().map((id) => geo.centers[geo.index.get(id)])
        const cx = over.reduce((sum, x) => sum + x, 0) / over.length
        const size = noteSize(step.note)
        const note = { id: `${prefix}note${notes.length}`, text: step.note, x: cx - size.w / 2, y: cursor + 10, ...size }
        notes.push(note)
        left = Math.min(left, note.x)
        right = Math.max(right, note.x + note.w)
        cursor = note.y + note.h + 10
      } else {
        number += 1
        const from = geo.centers[geo.index.get(step.from)]
        const to = geo.centers[geo.index.get(step.to)]
        const labelW = messageLabelWidth(step, number)
        const self = step.from === step.to
        const message = { id: `${prefix}msg${messages.length}`, step, y: cursor + 25, from, to, labelW, self }
        messages.push(message)
        left = Math.min(left, from, to)
        right = Math.max(right, self ? from + SELF_W + labelW : Math.max(from, to))
        cursor += self ? SELF_STEP : MESSAGE_STEP
      }
    }
    return { cursor, left, right }
  }

  const result = place(steps, TOP + HEAD_H + 30)
  return { messages, notes, fragments, end: result.cursor + 30 }
}

function guardXml(id, guard) {
  if (!guard) return ""
  return `<ModelProperty name="guard"><Model id="${id}_g" modelType="InteractionConstraint" name=""><ModelProperties><StringProperty name="constraint" value="${escapeXml(guard)}"/></ModelProperties></Model></ModelProperty>`
}

/**
 * One activation bar per lifeline, from the first to the last message that touches it.
 * Actors are left alone: Visual Paradigm already draws a full-height bar under an actor.
 */
function activationSpans(participants, messages) {
  const spans = new Map()
  for (const message of messages) {
    const ends = [message.step.from, message.step.to]
    for (const id of ends) {
      const bottom = message.self ? message.y + SELF_H : message.y
      const span = spans.get(id) ?? { top: message.y, bottom }
      span.top = Math.min(span.top, message.y)
      span.bottom = Math.max(span.bottom, bottom)
      spans.set(id, span)
    }
  }
  const result = new Map()
  for (const p of participants) {
    const span = spans.get(p.id)
    if (span && p.kind !== "actor") result.set(p.id, { top: span.top - ACTIVATION_PAD, bottom: span.bottom + ACTIVATION_PAD })
  }
  return result
}

export function buildSequenceDiagram(diagram, prefix) {
  const where = `sequence diagram "${diagram.id}"`
  const participants = diagram.participants ?? []
  if (participants.length === 0) fail(`${where}: participants are required`)
  const ids = uniqueIds(where, participants)
  for (const p of participants) {
    if (p.kind !== undefined && !PARTICIPANT_KINDS.has(p.kind)) fail(`${where}: participant "${p.id}" kind must be one of ${[...PARTICIPANT_KINDS].join(", ")}`)
  }
  validateSteps(diagram.steps ?? [], ids, where)

  const geo = horizontalLayout(participants, diagram.steps ?? [])
  const placed = verticalLayout(diagram.steps ?? [], geo, prefix)
  const extentsLeft = [
    ...participants.map((_, i) => geo.centers[i] - geo.labelHalf[i]),
    ...placed.fragments.map((f) => f.left),
    ...placed.notes.map((n) => n.x),
  ]
  // Actor captions sit under the stick figure and need more left room than the head width.
  const dx = 60 - Math.min(...extentsLeft)
  const X = (value) => round(value + dx)
  const lifelineH = placed.end - TOP
  const llId = (id) => `${prefix}ll_${id}`
  const actId = (id) => `${prefix}act_${id}`
  const activations = diagram.activations === false ? new Map() : activationSpans(participants, placed.messages)

  const covered = (fragment) =>
    participants.filter((_, i) => geo.centers[i] >= fragment.left && geo.centers[i] <= fragment.right).map((p) => p.id)

  let frameChildren = participants
    .map((p) => {
      const modelType = p.kind === "actor" ? "InteractionActor" : "InteractionLifeLine"
      const stereotype = ROBUSTNESS_KINDS.has(p.kind) ? `<ModelRefsProperty name="stereotypes"><ModelRef id="st_${p.kind}"/></ModelRefsProperty>` : ""
      const activation = activations.has(p.id)
        ? `<ModelsProperty name="activations"><Model id="${actId(p.id)}" modelType="Activation" name=""><ModelProperties/></Model></ModelsProperty>`
        : ""
      return `\t\t\t\t<Model id="${llId(p.id)}" modelType="${modelType}" name="${escapeXml(p.name)}"><ModelProperties><StringProperty name="name" value="${escapeXml(p.name)}"/>${stereotype}${activation}</ModelProperties></Model>\n`
    })
    .join("")
  for (const fragment of placed.fragments) {
    const refs = covered(fragment).map((id) => `<ModelRef id="${llId(id)}"/>`).join("")
    const operands = fragment.operands
      .map((o, i) => `\t\t\t\t\t\t<Model id="${fragment.id}_op${i}" modelType="InteractionOperand" name=""><ModelProperties>${guardXml(`${fragment.id}_op${i}`, o.guard)}</ModelProperties></Model>\n`)
      .join("")
    frameChildren += `\t\t\t\t<Model id="${fragment.id}" modelType="CombinedFragment" name=""><ModelProperties><StringProperty name="interactionOperator" value="${fragment.operator}"/><ModelRefsProperty name="coveredLifeLines">${refs}</ModelRefsProperty></ModelProperties>\n\t\t\t\t\t<ChildModels>\n${operands}\t\t\t\t\t</ChildModels>\n\t\t\t\t</Model>\n`
  }
  for (const message of placed.messages) {
    const { step } = message
    const activationRef = (name, id) => (activations.has(id) ? `<ModelRefProperty name="${name}"><ModelRef id="${actId(id)}"/></ModelRefProperty>` : "")
    // A return message is drawn dashed with an open arrow head.
    const actionType = step.type === "return" ? `<ModelProperty name="actionType"><Model id="${message.id}_at" modelType="ActionTypeReturn" name=""/></ModelProperty>` : ""
    frameChildren += `\t\t\t\t<Model id="${message.id}" modelType="Message" name="${escapeXml(step.text)}"><ModelProperties><StringProperty name="name" value="${escapeXml(step.text)}"/><ModelRefProperty name="from"><ModelRef id="${llId(step.from)}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="${llId(step.to)}"/></ModelRefProperty>${activationRef("fromActivation", step.from)}${activationRef("toActivation", step.to)}${actionType}</ModelProperties></Model>\n`
  }
  const frameId = `${prefix}frame`
  let models = `\t\t<Model id="${frameId}" modelType="Frame" name="${escapeXml(diagram.name)}">
\t\t\t<ModelProperties><StringProperty name="name" value="${escapeXml(diagram.name)}"/><StringProperty name="type" value="sd"/><IntegerProperty name="baseY" value="${TOP}"/></ModelProperties>
\t\t\t<ChildModels>\n${frameChildren}\t\t\t</ChildModels>
\t\t</Model>\n`
  for (const note of placed.notes) {
    models += `\t\t<Model id="${note.id}" modelType="NOTE" name="${escapeXml(note.text)}"><ModelProperties><StringProperty name="name" value="${escapeXml(note.text)}"/><HTMLProperty name="documentation" plainTextValue="${escapeXml(note.text)}" value="${escapeXml(note.text)}"/></ModelProperties></Model>\n`
  }

  let shapes = ""
  participants.forEach((p, i) => {
    const c = geo.centers[i]
    if (p.kind === "actor") {
      const labelW = textWidth(p.name) + 10
      shapes += `\t\t\t\t<Shape id="s_${llId(p.id)}" model="${llId(p.id)}" shapeType="InteractionActor" x="${X(c - ACTOR_W / 2)}" y="${TOP}" width="${ACTOR_W}" height="${lifelineH}">${captionXml(X(c - labelW / 2), TOP + 62, labelW, LABEL_H, "South")}</Shape>\n`
      return
    }
    const w = geo.widths[i]
    const span = activations.get(p.id)
    const activation = span
      ? `<ChildShapes><Shape id="s_${actId(p.id)}" model="${actId(p.id)}" shapeType="Activation" x="${X(c - ACTIVATION_W / 2)}" y="${round(span.top)}" width="${ACTIVATION_W}" height="${round(span.bottom - span.top)}"/></ChildShapes>`
      : ""
    shapes += `\t\t\t\t<Shape id="s_${llId(p.id)}" model="${llId(p.id)}" shapeType="InteractionLifeLine" x="${X(c - w / 2)}" y="${TOP}" width="${w}" height="${lifelineH}">${captionXml(X(c - w / 2), TOP, w, HEAD_H, "Center")}${activation}</Shape>\n`
  })
  for (const fragment of placed.fragments) {
    const w = fragment.right - fragment.left
    const operandShapes = fragment.operands
      .map((o, i) => `<Shape id="s_${fragment.id}_op${i}" model="${fragment.id}_op${i}" shapeType="InteractionOperand" x="${X(fragment.left)}" y="${round(o.top)}" width="${round(w)}" height="${round(o.h)}"/>`)
      .join("")
    shapes += `\t\t\t\t<Shape id="s_${fragment.id}" model="${fragment.id}" shapeType="CombinedFragment" x="${X(fragment.left)}" y="${round(fragment.top)}" width="${round(w)}" height="${round(fragment.bottom - fragment.top)}"><ChildShapes>${operandShapes}</ChildShapes></Shape>\n`
  }
  const right = Math.max(
    ...participants.map((_, i) => X(geo.centers[i] + geo.labelHalf[i])),
    ...placed.fragments.map((f) => X(f.right)),
    ...placed.notes.map((n) => X(n.x + n.w)),
    ...placed.messages.map((m) => X(m.self ? m.from + SELF_W + m.labelW : Math.max(m.from, m.to))),
  )
  const spacer = watermarkSpacer(prefix, right, TOP + lifelineH)
  models += spacer.model
  shapes += spacer.shape
  // The image is cut at the leftmost shape, not at an actor's caption, so a long actor name lost its first letters.
  // A thin white note above the actor, as wide as the caption, keeps that space in the exported picture without covering a line.
  participants.forEach((p, i) => {
    if (p.kind !== "actor") return
    const labelW = textWidth(p.name) + 10
    const id = `${prefix}actorpad${i}`
    models += `\t\t<Model id="${id}" modelType="NOTE" name=""><ModelProperties><StringProperty name="name" value=""/></ModelProperties></Model>\n`
    // Put first so it lies under the actor and its caption.
    shapes = `\t\t\t\t<Shape id="s_${id}" model="${id}" shapeType="NOTE" x="${X(geo.centers[i] - labelW / 2) - 6}" y="${TOP - 8}" width="${labelW + 12}" height="4"><Line cap="0" color="${COLOR_WHITE}" transparency="0" weight="1.0"><Stroke/></Line>${fillXml(COLOR_WHITE)}</Shape>\n` + shapes
  })
  for (const note of placed.notes) {
    shapes += `\t\t\t\t<Shape id="s_${note.id}" model="${note.id}" shapeType="NOTE" x="${X(note.x)}" y="${round(note.y)}" width="${note.w}" height="${note.h}">${captionXml(0, 0, note.w, note.h, "Center")}</Shape>\n`
  }

  // A message attached to an activation starts and ends on the bar's edge, not on the dashed line.
  const half = (id) => (activations.has(id) ? ACTIVATION_W / 2 : 0)
  const endShape = (id) => (activations.has(id) ? `s_${actId(id)}` : `s_${llId(id)}`)
  let connectors = ""
  for (const message of placed.messages) {
    const { step, y, labelW } = message
    const rightward = message.to >= message.from
    const from = X(message.from) + (message.self || rightward ? half(step.from) : -half(step.from))
    const to = X(message.to) + (message.self || !rightward ? half(step.to) : -half(step.to))
    const points = message.self
      ? [{ x: from, y }, { x: from + SELF_W, y }, { x: from + SELF_W, y: y + SELF_H }, { x: from, y: y + SELF_H }]
      : [{ x: from, y }, { x: to, y }]
    const labelX = message.self ? from + 10 : Math.min(from, to) + (Math.abs(to - from) - labelW) / 2
    connectors += connectorXml({
      id: `c_${message.id}`,
      modelId: message.id,
      shapeType: "Message",
      from: endShape(step.from),
      to: endShape(step.to),
      points,
      caption: captionXml(labelX, y - LABEL_H - 3, labelW, LABEL_H),
      // A horizontal message has a 1-pixel bounding box and Visual Paradigm clips the arrow head to it (only its lower half shows).
      pad: 10,
    })
  }

  const diagramXml = `\t\t<Diagram diagramType="InteractionDiagram" id="${prefix}diagram" name="${escapeXml(diagram.name)}">
\t\t\t<DiagramProperties>${DIAGRAM_BACKGROUND_WHITE}<ModelRefProperty name="_rootFrame"><ModelRef id="${frameId}"/></ModelRefProperty><BooleanProperty name="showDiagramFrame" value="false"/></DiagramProperties>
\t\t\t<Shapes>\n${shapes}\t\t\t</Shapes>
\t\t\t<Connectors>\n${connectors}\t\t\t</Connectors>
\t\t</Diagram>\n`
  return { models, diagramXml }
}
