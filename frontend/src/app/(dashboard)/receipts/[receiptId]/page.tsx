import { RefundReceiptView } from "../../../../features/refund/components/RefundReceiptView"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

type Props = { params: Promise<{ receiptId: string }> }

export default async function RefundReceiptPage({ params }: Props) {
  const { receiptId } = await params
  return <RefundReceiptView receiptId={receiptId} />
}
