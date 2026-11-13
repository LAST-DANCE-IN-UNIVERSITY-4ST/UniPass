import { FraudAlertList } from "../../../features/fraud/components/FraudAlertList"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function FraudAlertsPage() {
  return <FraudAlertList />
}
