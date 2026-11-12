/** A short-lived URL on the file store, handed out by `GET .../download-url` (UNI-86 Q12). `expiresAt` is ISO-8601. */
export type EvidenceUrl = {
  url: string
  expiresAt: string
}
