const MAILPIT = process.env.MAILPIT_URL ?? "http://127.0.0.1:8025"

type MailpitMessage = {
  ID: string
  To?: Array<{ Address?: string }>
  Subject?: string
}

/** Wait for the latest Mailpit message to `email` and extract the 6-digit OTP. */
export async function waitForOtp(email: string, afterMs: number, timeoutMs = 30_000): Promise<string> {
  const deadline = Date.now() + timeoutMs
  const want = email.trim().toLowerCase()
  while (Date.now() < deadline) {
    const list = (await fetch(`${MAILPIT}/api/v1/messages`).then((r) => r.json())) as {
      messages?: MailpitMessage[]
    }
    const candidates = (list.messages ?? []).filter((m) =>
      (m.To ?? []).some((t) => (t.Address ?? "").toLowerCase() === want),
    )
    for (const m of candidates) {
      const raw = await fetch(`${MAILPIT}/api/v1/message/${m.ID}`).then((r) => r.json())
      const created = Date.parse(String(raw.Created ?? raw.Date ?? 0))
      if (created && created + 2000 < afterMs) continue
      const body = `${raw.Text ?? ""}\n${raw.HTML ?? ""}`
      const match = body.match(/\b(\d{6})\b/)
      if (match) return match[1]
    }
    await new Promise((r) => setTimeout(r, 500))
  }
  throw new Error(`No OTP in Mailpit for ${email} within ${timeoutMs}ms`)
}
