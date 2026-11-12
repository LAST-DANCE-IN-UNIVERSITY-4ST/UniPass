/** Envelope of every API answer: `code` is the HTTP status, `message` a Vietnamese text (`ApiResponse.java`; UNI-14 SPECS §1.1 mục 1). */
export interface ApiEnvelope<T> {
  code: number
  message?: string
  data?: T
}
