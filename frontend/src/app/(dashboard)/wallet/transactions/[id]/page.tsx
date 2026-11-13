import { StatementBillScreen } from "../../../../../features/wallet/components/StatementBillScreen"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function WalletTransactionPage() {
  return <StatementBillScreen />
}
