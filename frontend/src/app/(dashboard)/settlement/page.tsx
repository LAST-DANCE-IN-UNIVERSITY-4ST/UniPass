import { SettlementScreen } from "../../../features/clearing/components/SettlementScreen"

/**
 * The shared layout waits for the session before it renders a page, so this page cannot show instantly; it opts out of
 * instant-navigation validation (Next 16 `instant` route segment config, a Server Component export only).
 */
export const instant = false

export default function SettlementPage() {
  return <SettlementScreen />
}
