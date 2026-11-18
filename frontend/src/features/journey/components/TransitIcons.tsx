import type { SVGProps } from "react"

type IconProps = SVGProps<SVGSVGElement>

const base: IconProps = {
  width: "1em",
  height: "1em",
  viewBox: "0 0 24 24",
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 2,
  strokeLinecap: "round",
  strokeLinejoin: "round",
  "aria-hidden": true,
}

/** A walking person, for the walk legs of a journey. */
export function WalkIcon(props: IconProps) {
  return (
    <svg {...base} {...props}>
      <circle cx="13" cy="4" r="1.6" />
      <path d="M9 21l2.2-6L9 12.5l1.5-4.5 3 1.5 2 3" />
      <path d="M11.2 15l3.3 2.5 1 3.5" />
      <path d="M7 12l2-3.5" />
    </svg>
  )
}

/** A bus, for bus and BRT rides. */
export function BusIcon(props: IconProps) {
  return (
    <svg {...base} {...props}>
      <rect x="4" y="3" width="16" height="14" rx="2.5" />
      <path d="M4 11h16" />
      <circle cx="8" cy="14" r="0.8" />
      <circle cx="16" cy="14" r="0.8" />
      <path d="M6 17v3M18 17v3" />
    </svg>
  )
}

/** A metro train, for metro rides. */
export function MetroIcon(props: IconProps) {
  return (
    <svg {...base} {...props}>
      <rect x="5" y="3" width="14" height="14" rx="3" />
      <path d="M5 10h14" />
      <circle cx="9" cy="14" r="0.8" />
      <circle cx="15" cy="14" r="0.8" />
      <path d="M8 17l-2 4M16 17l2 4" />
    </svg>
  )
}
