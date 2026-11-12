import { apiBaseUrl, apiBasePath as configuredBasePath } from "../config"
import { hasSession, useAuthStore } from "../../stores/authStore"
import type { ApiEnvelope } from "../../types/api"
import type { CsrfToken } from "../../types/auth"

const CSRF_HEADER = "X-XSRF-TOKEN"

/** An error answer of the API, or status 0 when the server could not be reached or answered no JSON envelope. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = "ApiError"
    this.status = status
  }
}

export interface ApiRequestOptions {
  method?: "GET" | "POST" | "PATCH" | "DELETE"
  body?: unknown
  /** Extra headers, e.g. `Idempotency-Key` for a `POST` the caller may safely retry (UNI-38 Q4). */
  headers?: Record<string, string>
}

/** API prefix, e.g. `/api/v1`. Same name as the web client so the shared services work unchanged. */
export function apiBasePath(): string {
  return configuredBasePath()
}

// The session lives in the HttpOnly SESSION cookie that the phone's own cookie store keeps (UNI-83 Q15). A phone cannot
// read cookies, so the CSRF token comes from GET /auth/csrf; the server sets the matching XSRF-TOKEN cookie in the same answer.
let csrfToken: string | null = null
let csrfInFlight: Promise<string> | null = null
// Counts resets; a token that arrives after a reset belongs to the earlier user and is not kept (review-2 G6).
let csrfGeneration = 0

/** The CSRF token for a POST. Kept in memory; asked again after a login, a logout or a refused POST. Two calls at once share one request. */
export async function ensureCsrfToken(): Promise<string> {
  if (csrfToken) return csrfToken
  if (!csrfInFlight) {
    const generation = csrfGeneration
    const request: Promise<string> = apiRequest<CsrfToken>("/auth/csrf")
      .then((issued) => {
        if (generation === csrfGeneration) csrfToken = issued.token
        return issued.token
      })
      .finally(() => {
        if (csrfInFlight === request) csrfInFlight = null
      })
    csrfInFlight = request
  }
  return csrfInFlight
}

/** Forgets the token, so the next POST asks for a new one. */
export function resetCsrfToken(): void {
  csrfToken = null
  csrfInFlight = null
  csrfGeneration += 1
}

// A login, a logout or a session that ended changes who the token belongs to, so the next POST asks for a new one (review F9).
useAuthStore.subscribe((state, previous) => {
  if (state.user?.userAccountId !== previous.user?.userAccountId) resetCsrfToken()
})

function isEnvelope(value: unknown): value is ApiEnvelope<unknown> {
  return typeof value === "object" && value !== null && typeof (value as { code?: unknown }).code === "number"
}

async function readEnvelope(response: Response): Promise<ApiEnvelope<unknown> | undefined> {
  try {
    const parsed: unknown = await response.json()
    return isEnvelope(parsed) ? parsed : undefined
  } catch {
    return undefined
  }
}

async function send(path: string, init: RequestInit): Promise<Response> {
  try {
    return await fetch(`${apiBaseUrl()}${apiBasePath()}${path}`, { ...init, credentials: "include" })
  } catch {
    throw new ApiError(0, "")
  }
}

// Reads the answer once; a 401 while a session is held ends it, so the login screen can say why.
async function finish<T>(response: Response): Promise<T> {
  const envelope = await readEnvelope(response)
  if (!response.ok) {
    if (response.status === 401 && hasSession(useAuthStore.getState().status)) {
      useAuthStore.getState().sessionEnded()
    }
    throw new ApiError(response.status, envelope?.message ?? "")
  }
  if (!envelope) throw new ApiError(0, "")
  return envelope.data as T
}

/**
 * Calls the API and returns `data` of the envelope. A POST carries the CSRF header; if the server refuses it with 403 once, the
 * token is asked for again and the call is repeated one time (the token may have rotated at login).
 */
export async function apiRequest<T>(path: string, options: ApiRequestOptions = {}): Promise<T> {
  const { method = "GET", body, headers: extraHeaders } = options
  const run = async (): Promise<Response> => {
    const headers: Record<string, string> = { Accept: "application/json", ...extraHeaders }
    if (body !== undefined) headers["Content-Type"] = "application/json"
    if (method !== "GET") headers[CSRF_HEADER] = await ensureCsrfToken()
    return send(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  }
  let response = await run()
  if (response.status === 403 && method !== "GET") response = await repeatOnceIfTokenChanged(response, run)
  return finish<T>(response)
}

// A 403 is repeated only when a fresh token differs from the one that was refused: then the token was the cause. If the token
// is the same, the 403 is a business refusal (for example "not your wallet") and repeating it could only do harm.
async function repeatOnceIfTokenChanged(refused: Response, run: () => Promise<Response>): Promise<Response> {
  const old = csrfToken
  resetCsrfToken()
  const fresh = await ensureCsrfToken()
  return fresh === old ? refused : run()
}

/** POST multipart FormData; the system sets the boundary. A file part is `{ uri, name, type }`. CSRF like {@link apiRequest}. */
export async function apiFormRequest<T>(path: string, formData: FormData): Promise<T> {
  const run = async (): Promise<Response> =>
    send(path, {
      method: "POST",
      headers: { Accept: "application/json", [CSRF_HEADER]: await ensureCsrfToken() },
      body: formData,
    })
  let response = await run()
  if (response.status === 403) response = await repeatOnceIfTokenChanged(response, run)
  return finish<T>(response)
}
