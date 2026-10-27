import { fireEvent } from "@testing-library/react"
import { vi } from "vitest"
import type { CurrentUser } from "../../src/types/auth"

/** One answer of the fake server: an HTTP status with a JSON body, or a dropped connection. */
export type FakeReply = { status: number; body?: unknown } | { networkError: true }

export interface RecordedCall {
  method: string
  url: string
  headers: Record<string, string>
  body: unknown
}

/** `200 { code: 200, message, data }`, the success envelope of `ApiResponse.java`. */
export function ok(data?: unknown): FakeReply {
  return { status: 200, body: { code: 200, message: "Thành công", data } }
}

/** An error envelope `{ code, message }` as `GlobalExceptionHandler.java` writes it. */
export function fail(status: number, message: string): FakeReply {
  return { status, body: { code: status, message } }
}

export const networkError: FakeReply = { networkError: true }

/**
 * Replaces `fetch` with a fake server keyed by `"METHOD /path"`. A list answers in order and repeats its last
 * entry. Returns every request the page sent, so a test can read the URL, headers and JSON body.
 */
export function installFakeApi(routes: Record<string, FakeReply | FakeReply[]>): RecordedCall[] {
  const calls: RecordedCall[] = []
  const queues = new Map<string, FakeReply[]>(
    Object.entries(routes).map(([key, reply]) => [key, Array.isArray(reply) ? [...reply] : [reply]]),
  )
  const fakeFetch = async (input: RequestInfo | URL, init?: RequestInit): Promise<Response> => {
    const url = String(input)
    const method = init?.method ?? "GET"
    const headers = { ...((init?.headers ?? {}) as Record<string, string>) }
    const body: unknown = typeof init?.body === "string" ? JSON.parse(init.body) : undefined
    calls.push({ method, url, headers, body })
    const queue = queues.get(`${method} ${url}`) ?? []
    const reply = queue.length > 1 ? queue.shift() : queue[0]
    if (!reply) return new Response(JSON.stringify({ code: 500, message: `No fake reply for ${method} ${url}` }), { status: 500 })
    if ("networkError" in reply) throw new TypeError("Failed to fetch")
    return new Response(reply.body === undefined ? null : JSON.stringify(reply.body), {
      status: reply.status,
      headers: { "Content-Type": "application/json" },
    })
  }
  vi.stubGlobal("fetch", vi.fn(fakeFetch))
  return calls
}

/** Puts a CSRF token in the cookie, as the server does after `GET /auth/csrf` (UNI-13 Q73). */
export function setCsrfCookie(token = "test-csrf"): void {
  document.cookie = `XSRF-TOKEN=${token}; path=/`
}

/** A valid `CurrentUserResponse`; each test overrides what it is about. */
export function aUser(overrides: Partial<CurrentUser> = {}): CurrentUser {
  return {
    userAccountId: "0b6f6c9e-3f7a-4c52-9a43-5d2f8c1e7a10",
    userType: "PASSENGER",
    email: "passenger@unipass.local",
    fullName: "Nguyễn Văn A",
    roles: ["PASSENGER"],
    permissions: [],
    mustChangePassword: false,
    ...overrides,
  }
}

/** Types a code into the six boxes of Ant Design `Input.OTP` the way a paste does. */
export function typeOtp(container: HTMLElement, code: string): void {
  const first = container.querySelector<HTMLInputElement>(".ant-otp input")
  if (!first) throw new Error("No OTP input on the page")
  fireEvent.input(first, { target: { value: code } })
}
