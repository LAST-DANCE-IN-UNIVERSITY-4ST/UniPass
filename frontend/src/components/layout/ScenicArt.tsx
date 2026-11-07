"use client"

/** White Đông Sơn drum, cropped to the right edge so it never sits on the label. */
export type ScenicArtVariant = "header" | "hero" | "footer"

const CX = 200
const CY = 200

function ring(radius: number, count: number, inner: number, outer: number) {
  return Array.from({ length: count }, (_, index) => {
    const angle = (index / count) * Math.PI * 2
    const cos = Math.cos(angle)
    const sin = Math.sin(angle)
    return `M${CX + cos * inner} ${CY + sin * inner}L${CX + cos * outer} ${CY + sin * outer}`
  }).join("")
}

function star(points: number, outer: number, inner: number) {
  return Array.from({ length: points * 2 }, (_, index) => {
    const radius = index % 2 === 0 ? outer : inner
    const angle = (index / (points * 2)) * Math.PI * 2 - Math.PI / 2
    const command = index === 0 ? "M" : "L"
    return `${command}${CX + Math.cos(angle) * radius} ${CY + Math.sin(angle) * radius}`
  }).join("") + "Z"
}

const RIM_TICKS = ring(0, 48, 86, 98)
const RAYS = ring(0, 16, 28, 64)
const SUN = star(14, 58, 24)

const FRAME: Record<ScenicArtVariant, string> = {
  header: "absolute -right-8 top-1/2 h-[240%] w-auto -translate-y-1/2",
  hero: "absolute -right-6 top-1/2 h-[165%] w-auto -translate-y-1/2",
  footer: "absolute -right-10 top-1/2 h-[120%] w-auto -translate-y-1/2",
}

export function ScenicArt({ variant }: { variant: ScenicArtVariant }) {
  return (
    <svg
      data-scenic={variant}
      className={`pointer-events-none text-text-inverse opacity-50 ${FRAME[variant]}`}
      viewBox="0 0 400 400"
      fill="none"
      aria-hidden
    >
      <circle cx={CX} cy={CY} r="108" stroke="currentColor" strokeWidth="1.4" />
      <circle cx={CX} cy={CY} r="98" stroke="currentColor" strokeWidth="0.7" />
      <path d={RIM_TICKS} stroke="currentColor" strokeWidth="0.8" />
      <circle cx={CX} cy={CY} r="78" stroke="currentColor" strokeWidth="1" />
      <circle cx={CX} cy={CY} r="68" stroke="currentColor" strokeWidth="0.6" />
      <path d={RAYS} stroke="currentColor" strokeWidth="0.7" />
      <path d={SUN} stroke="currentColor" strokeWidth="1.1" />
      <circle cx={CX} cy={CY} r="16" stroke="currentColor" strokeWidth="1" />
      <circle cx={CX} cy={CY} r="5" fill="currentColor" />
    </svg>
  )
}
