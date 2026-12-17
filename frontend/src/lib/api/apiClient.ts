import { hasSession, useAuthStore } from "../../stores/authStore"
import type { ApiEnvelope } from "../../types/api"
import type { CsrfToken } from "../../types/auth"

const CSRF_COOKIE = "XSRF-TOKEN"
const CSRF_HEADER = "X-XSRF-TOKEN"

/** An error answer of the API, or status 0 when the server could not be reached or answered no JSON envelope. */
export class ApiError extends Error {
  readonly status: number
  /** Optional `data` from the API envelope (e.g. balance + required hold on INSUFFICIENT_BALANCE). */
  readonly data: unknown

  constructor(status: number, message: string, data?: unknown) {
    super(message)
    this.name = "ApiError"
    this.status = status
    this.data = data
  }
}

export interface ApiRequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE"
  body?: unknown
  /** Extra headers, e.g. `Idempotency-Key` for a `POST` the caller may safely retry (UNI-38 Q4). */
  headers?: Record<string, string>
}

/** API prefix on the web origin, e.g. `/api/v1`; `next.config.ts` forwards it to Spring Boot (SPECS §1.1 mục 3, Q13). */
export function apiBasePath(): string {
  const value = process.env.NEXT_PUBLIC_API_BASE_PATH
  if (!value) throw new Error("NEXT_PUBLIC_API_BASE_PATH is not set (frontend/.env.example)")
  return value.replace(/\/+$/, "")
}

/** Reads the raw CSRF token the server keeps in the XSRF-TOKEN cookie (UNI-13 Q73). */
function csrfTokenFromCookie(): string | undefined {
  const entry = document.cookie
    .split(";")
    .map((part) => part.trim())
    .find((part) => part.startsWith(`${CSRF_COOKIE}=`))
  return entry ? decodeURIComponent(entry.slice(CSRF_COOKIE.length + 1)) : undefined
}

/** The CSRF token for a POST: the cookie when present, otherwise a fresh one from `GET /auth/csrf` (SPECS §1.1 mục 4). */
export async function ensureCsrfToken(): Promise<string> {
  const fromCookie = csrfTokenFromCookie()
  if (fromCookie) return fromCookie
  const issued = await apiRequest<CsrfToken>("/auth/csrf")
  return issued.token
}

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

/**
 * Calls the API on the web origin and returns `data` of the envelope. A POST carries the CSRF header.
 * A 401 while a session is held ends it, so the login page can say why (SPECS §1.1, §1.4 mục 18; Q15 (4)).
 */
export async function apiRequest<T>(path: string, options: ApiRequestOptions = {}): Promise<T> {
  const { method = "GET", body, headers: extraHeaders } = options
  const headers: Record<string, string> = { Accept: "application/json", ...extraHeaders }
  const isFormData = typeof FormData !== "undefined" && body instanceof FormData
  if (body !== undefined && !isFormData) headers["Content-Type"] = "application/json"
  if (method !== "GET") headers[CSRF_HEADER] = await ensureCsrfToken()

  let response: Response
  try {
    response = await fetch(`${apiBasePath()}${path}`, {
      method,
      headers,
      credentials: "same-origin",
      body: body === undefined ? undefined : isFormData ? (body as BodyInit) : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, "")
  }

  const envelope = await readEnvelope(response)
  if (!response.ok) {
    if (response.status === 401 && hasSession(useAuthStore.getState().status)) {
      useAuthStore.getState().sessionEnded()
    }
    throw new ApiError(response.status, envelope?.message ?? "", envelope?.data)
  }
  if (!envelope) throw new ApiError(0, "")
  return envelope.data as T
}

/** How far one upload has gone: `percent` of the bytes sent, and `sent` once every byte is on the wire (the server is then saving the file). */
export type UploadProgress = { percent: number; sent: boolean }

/**
 * POST multipart FormData like {@link apiFormRequest}, but reports the bytes sent so the screen can show a progress bar.
 * `fetch` cannot report upload progress, so this uses XMLHttpRequest; the answer is read the same way (UNI-86, upload progress).
 */
export async function apiFormRequestWithProgress<T>(
  path: string,
  formData: FormData,
  onProgress?: (progress: UploadProgress) => void,
): Promise<T> {
  const csrfToken = await ensureCsrfToken()
  return new Promise<T>((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open("POST", `${apiBasePath()}${path}`)
    xhr.setRequestHeader("Accept", "application/json")
    xhr.setRequestHeader(CSRF_HEADER, csrfToken)
    xhr.withCredentials = true

    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && event.total > 0) {
        onProgress?.({ percent: Math.min(99, Math.round((event.loaded / event.total) * 100)), sent: false })
      }
    }
    xhr.upload.onload = () => onProgress?.({ percent: 100, sent: true })
    xhr.onerror = () => reject(new ApiError(0, ""))
    xhr.ontimeout = () => reject(new ApiError(0, ""))
    xhr.onload = () => {
      let envelope: ApiEnvelope<unknown> | undefined
      try {
        const parsed: unknown = JSON.parse(xhr.responseText)
        envelope = isEnvelope(parsed) ? parsed : undefined
      } catch {
        envelope = undefined
      }
      if (xhr.status < 200 || xhr.status >= 300) {
        if (xhr.status === 401 && hasSession(useAuthStore.getState().status)) {
          useAuthStore.getState().sessionEnded()
        }
        reject(new ApiError(xhr.status, envelope?.message ?? "", envelope?.data))
        return
      }
      if (!envelope) {
        reject(new ApiError(0, ""))
        return
      }
      resolve(envelope.data as T)
    }
    xhr.send(formData)
  })
}

/**
 * POST multipart FormData (no manual Content-Type — browser sets the boundary). CSRF like {@link apiRequest}.
 * Source: UNI-102 entitlement evidence upload.
 */
export async function apiFormRequest<T>(path: string, formData: FormData): Promise<T> {
  const headers: Record<string, string> = {
    Accept: "application/json",
    [CSRF_HEADER]: await ensureCsrfToken(),
  }
  let response: Response
  try {
    response = await fetch(`${apiBasePath()}${path}`, {
      method: "POST",
      headers,
      credentials: "same-origin",
      body: formData,
    })
  } catch {
    throw new ApiError(0, "")
  }
  const envelope = await readEnvelope(response)
  if (!response.ok) {
    if (response.status === 401 && hasSession(useAuthStore.getState().status)) {
      useAuthStore.getState().sessionEnded()
    }
    throw new ApiError(response.status, envelope?.message ?? "", envelope?.data)
  }
  if (!envelope) throw new ApiError(0, "")
  return envelope.data as T
}
