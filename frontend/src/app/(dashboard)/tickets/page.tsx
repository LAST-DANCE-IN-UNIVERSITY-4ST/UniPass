import { TicketsScreen } from "../../../features/tickets/components/TicketsScreen"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function TicketsPage() {
  return <TicketsScreen />
}
