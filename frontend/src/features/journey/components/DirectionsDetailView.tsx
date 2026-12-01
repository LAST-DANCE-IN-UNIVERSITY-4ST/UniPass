"use client"

import { ArrowLeftOutlined } from "@ant-design/icons"
import { Alert, Button, Tag } from "antd"
import type { ReactNode } from "react"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../gate/lib/formatVnd"
import { comparisonText } from "../lib/journeyText"
import { chainOf, formatKm } from "../lib/journeyView"
import type { Journey, JourneyEndpoint, JourneyLeg } from "../types"
import { AiBreakdown } from "./AiBreakdown"
import { JourneyMap } from "./JourneyMap"
import { RouteChain } from "./RouteChain"
import { BusIcon, MetroIcon, WalkIcon } from "./TransitIcons"

type DirectionsDetailViewProps = {
  journey: Journey
  origin: JourneyEndpoint
  destination: JourneyEndpoint
  onBack: () => void
  /** True when two or more journeys were suggested, so the AI breakdown has something to compare. UNI-91 SPECS 1.34. */
  showAiBreakdown: boolean
}

/** One step of the list: a walk, or a ride; a walk remembers the ride it leads to, to name the stop kind. */
type Step = { leg: JourneyLeg; nextRide: JourneyLeg | undefined }

/**
 * "Thông tin lộ trình": the map, the total in large type, then one timeline from A to B whose steps say where to board, which
 * vehicle, which way, and where to get off. No boxes inside boxes: the rail on the left carries the order. UNI-91 SPECS 1.20.
 */
export function DirectionsDetailView({ journey, origin, destination, onBack, showAiBreakdown }: DirectionsDetailViewProps) {
  const { t, locale } = useTranslation()

  // Walks of 0 m (a start or end that already is a stop) are not steps.
  const steps: Step[] = journey.legs
    .map((leg, index) => ({ leg, nextRide: journey.legs.slice(index + 1).find((next) => next.mode !== "WALK") }))
    .filter((step) => step.leg.mode !== "WALK" || step.leg.distanceM > 0)

  return (
    <div className="flex flex-col gap-3">
      <header className="flex items-center gap-1">
        <Button type="text" size="large" aria-label={t("journey.back", { fallback: "Quay lại" })} icon={<ArrowLeftOutlined />} onClick={onBack} />
        <h1 className="m-0 min-w-0 flex-1 text-lg font-bold text-text">{t("journey.detailTitle", { fallback: "Thông tin lộ trình" })}</h1>
      </header>

      <JourneyMap
        journey={journey}
        origin={origin}
        destination={destination}
        ariaLabel={t("journey.mapLabel", { fallback: "Bản đồ lộ trình" })}
        walkLabel={t("journey.walkEstimate", { fallback: "Đi bộ (ước tính)" })}
        className="h-56 w-full overflow-hidden rounded-2xl border border-border sm:h-80 lg:h-96"
      />

      <section className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-4 shadow-card">
        <div className="flex items-end justify-between gap-3">
          <p className="m-0 text-xl font-bold leading-tight text-text">{t("journey.aboutMinutes", { fallback: "Khoảng {{n}} phút", n: journey.totalMinutes })}</p>
          <p className="m-0 text-xl font-bold leading-tight text-primary">{formatVnd(journey.totalFareVnd)}</p>
        </div>
        <p className="m-0 text-sm text-text-muted">
          {t("journey.totalDistance", { fallback: "Tổng quãng đường: {{km}} km", km: formatKm(journey.totalDistanceM, locale) })}
        </p>
        <RouteChain items={chainOf(journey)} />
        {journey.comparison ? <p className="m-0 text-sm text-text-muted">{comparisonText(journey.comparison, t)}</p> : null}
      </section>

      {showAiBreakdown ? <AiBreakdown journey={journey} /> : null}

      {journey.insufficientBalance ? (
        <Alert
          type="error"
          showIcon
          title={t("journey.insufficientBalance", { fallback: "Số dư ví thấp hơn cước này. Hãy nạp thêm trước khi đi." })}
        />
      ) : null}

      <section aria-label={t("journey.stepsTitle", { fallback: "Các bước đi" })} className="rounded-2xl border border-border bg-surface p-4 shadow-card">
        <ol className="m-0 flex list-none flex-col p-0">
          <TimelineItem dot={<Badge letter="A" tone="primary" />} rail="dotted">
            <p className="m-0 text-sm text-text-muted">{t("journey.startFrom", { fallback: "Xuất phát từ" })}</p>
            <p className="m-0 break-words text-base font-semibold text-text">{origin.label}</p>
          </TimelineItem>

          {steps.map((step, index) => (
            <TimelineItem key={index} dot={<StepDot leg={step.leg} />} rail={step.leg.mode === "WALK" ? "dotted" : step.leg.mode}>
              {step.leg.mode === "WALK" ? (
                <WalkStep leg={step.leg} nextRide={step.nextRide} destinationLabel={destination.label} />
              ) : (
                <RideStep leg={step.leg} />
              )}
            </TimelineItem>
          ))}

          <TimelineItem dot={<Badge letter="B" tone="warning" />} rail="end">
            <p className="m-0 text-sm text-text-muted">{t("journey.arriveAt", { fallback: "Đến nơi" })}</p>
            <p className="m-0 break-words text-base font-semibold text-text">{destination.label}</p>
          </TimelineItem>
        </ol>
      </section>

      <p className="m-0 text-sm text-text-muted">
        {t("journey.estimateNote", { fallback: "Thời gian là ước tính, cước là số chính xác. Nhớ quẹt xuống khi hết mỗi chặng xe buýt." })}
      </p>
    </div>
  )
}

type Rail = "dotted" | "BUS" | "METRO" | "end"

/** A timeline row: a round dot on the left with the rail down to the next row, and the content on the right. */
function TimelineItem({ dot, rail, children }: { dot: ReactNode; rail: Rail; children: ReactNode }) {
  const railClass =
    rail === "METRO"
      ? "border-l-4 border-metro"
      : rail === "BUS"
        ? "border-l-4 border-bus"
        : "border-l-2 border-dotted border-border"
  return (
    <li className="flex gap-3">
      <div className="flex w-8 shrink-0 flex-col items-center">
        {dot}
        {rail !== "end" ? <span aria-hidden className={`my-1 min-h-4 w-0 flex-1 ${railClass}`} /> : null}
      </div>
      <div className={`min-w-0 flex-1 ${rail === "end" ? "" : "pb-5"}`}>{children}</div>
    </li>
  )
}

function Badge({ letter, tone }: { letter: string; tone: "primary" | "warning" }) {
  return (
    <span aria-hidden className={`flex h-8 w-8 items-center justify-center rounded-full text-sm font-bold text-text-inverse ${tone === "primary" ? "bg-primary" : "bg-warning"}`}>
      {letter}
    </span>
  )
}

/** The dot of a step: a grey walker, an amber bus or a green train. */
function StepDot({ leg }: { leg: JourneyLeg }) {
  if (leg.mode === "WALK") {
    return (
      <span aria-hidden className="flex h-8 w-8 items-center justify-center rounded-full border-2 border-border bg-surface text-lg text-text-muted">
        <WalkIcon />
      </span>
    )
  }
  return leg.mode === "METRO" ? (
    <span aria-hidden className="flex h-8 w-8 items-center justify-center rounded-full bg-metro text-lg text-text-inverse">
      <MetroIcon />
    </span>
  ) : (
    <span aria-hidden className="flex h-8 w-8 items-center justify-center rounded-full bg-bus text-lg text-text">
      <BusIcon />
    </span>
  )
}

/** The kind of stop in words: "ga" for a metro station, "trạm" for a bus stop. */
function stopWord(mode: JourneyLeg["mode"], t: Translate): string {
  return mode === "METRO" ? t("journey.wordStation", { fallback: "ga" }) : t("journey.wordStop", { fallback: "trạm" })
}

function WalkStep({ leg, nextRide, destinationLabel }: { leg: JourneyLeg; nextRide: JourneyLeg | undefined; destinationLabel: string }) {
  const { t } = useTranslation()
  // A walk that leads to a ride ends at its boarding stop; the last walk ends at the destination.
  const title = nextRide
    ? t("journey.walkToStop", { fallback: "Đi bộ tới {{word}} {{name}}", word: stopWord(nextRide.mode, t), name: leg.toName })
    : t("journey.walkToPlace", { fallback: "Đi bộ tới {{name}}", name: destinationLabel })
  return (
    <div className="flex flex-col gap-1">
      <p className="m-0 break-words text-base font-semibold text-text">{title}</p>
      <p className="m-0 text-sm text-text-muted">
        {t("journey.aboutMeters", { fallback: "Khoảng {{n}} m", n: leg.distanceM.toLocaleString("vi-VN") })}
        {" · "}
        {t("journey.aboutMinutesShort", { fallback: "~ {{n}} phút", n: leg.minutes })}
      </p>
      {leg.farWalk ? (
        <Tag color="warning" className="m-0 self-start">
          {t("journey.farWalk", { fallback: "Đi bộ xa hơn 500 m" })}
        </Tag>
      ) : null}
    </div>
  )
}

function Row({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[5.5rem_minmax(0,1fr)] gap-2 text-sm">
      <dt className="text-text-muted">{label}</dt>
      <dd className="m-0 min-w-0 break-words text-text">{children}</dd>
    </div>
  )
}

/** A ride: which vehicle to take, where to board, which way it goes, how far, and where to get off. */
function RideStep({ leg }: { leg: JourneyLeg }) {
  const { t, locale } = useTranslation()
  const isMetro = leg.mode === "METRO"
  const word = stopWord(leg.mode, t)
  const vehicle = isMetro ? (leg.routeCode ?? "") : t("journey.busChip", { fallback: "Bus {{code}}", code: leg.routeCode ?? "" })
  const passed = leg.stops.slice(1, -1)
  const fareText = leg.coveredByPass
    ? t("journey.coveredByPass", { fallback: "Đã bao gồm trong vé" })
    : leg.waivedRing1
      ? t("journey.waivedRing1", { fallback: "Miễn phí (Vành đai 1)" })
      : formatVnd(leg.fareVnd ?? 0)

  return (
    <div className="flex flex-col gap-2">
      <div>
        <p className="m-0 break-words text-base font-semibold text-text">
          {isMetro
            ? t("journey.boardMetro", { fallback: "Lên tàu {{route}}", route: vehicle })
            : t("journey.boardBus", { fallback: "Lên xe {{route}}", route: vehicle })}
        </p>
        {leg.routeName ? <p className="m-0 text-sm text-text-muted">{leg.routeName}</p> : null}
      </div>

      <dl className="m-0 flex flex-col gap-2">
        <Row label={t("journey.labelBoard", { fallback: "Lên tại" })}>
          <span className="font-semibold">{t("journey.stopNamed", { fallback: "{{word}} {{name}}", word, name: leg.fromName })}</span>
        </Row>
        {leg.towards ? <Row label={t("journey.labelTowards", { fallback: "Hướng đi" })}>{leg.towards}</Row> : null}
        <Row label={t("journey.labelRide", { fallback: "Đi" })}>
          {t("journey.rideSummary", {
            fallback: "{{n}} {{word}} · {{km}} km · ~{{minutes}} phút",
            n: leg.stopCount,
            word,
            km: formatKm(leg.distanceM, locale),
            minutes: leg.minutes,
          })}
        </Row>
        <Row label={t("journey.labelAlight", { fallback: "Xuống tại" })}>
          <span className="font-semibold">{t("journey.stopNamed", { fallback: "{{word}} {{name}}", word, name: leg.toName })}</span>
        </Row>
        <Row label={t("journey.labelWait", { fallback: "Chờ xe" })}>{t("journey.waitValue", { fallback: "khoảng {{n}} phút", n: leg.waitMinutes })}</Row>
        <Row label={t("journey.labelFare", { fallback: "Cước" })}>
          <span className="font-bold text-primary">{fareText}</span>
        </Row>
      </dl>

      {passed.length > 0 ? (
        <details className="text-sm text-text-muted">
          <summary className="min-h-8 cursor-pointer py-1">{t("journey.stopsPassedList", { fallback: "Xem {{n}} {{word}} ở giữa", n: passed.length, word })}</summary>
          <ol className="m-0 mt-1 list-decimal pl-5">
            {passed.map((stop, i) => (
              <li key={`${stop.name}-${i}`} className="py-0.5">
                {stop.name}
              </li>
            ))}
          </ol>
        </details>
      ) : null}

      {!isMetro ? (
        <p className="m-0 rounded-lg bg-warning-soft px-3 py-2 text-sm text-text">
          {t("journey.step.TAP_OUT_REMINDER", {
            fallback: "Nhớ quẹt xuống khi xuống xe tại {{to}} để được hoàn phần tiền đã giữ.",
            to: leg.toName,
          })}
        </p>
      ) : null}
    </div>
  )
}
