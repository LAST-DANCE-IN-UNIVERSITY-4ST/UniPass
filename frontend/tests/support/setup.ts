import { cleanup } from "@testing-library/react"
import { afterEach, vi } from "vitest"
import { useAuthStore } from "../../src/stores/authStore"

// jsdom has no matchMedia; Ant Design's responsive helpers call it.
Object.defineProperty(window, "matchMedia", {
  writable: true,
  value: (query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  }),
})

// jsdom has no ResizeObserver; Ant Design's Dropdown/Menu helpers call it.
class FakeResizeObserver {
  observe(): void {}
  unobserve(): void {}
  disconnect(): void {}
}
Object.defineProperty(window, "ResizeObserver", {
  writable: true,
  value: FakeResizeObserver,
})
global.ResizeObserver = FakeResizeObserver

// Each test starts with no session, no CSRF cookie, real timers and the env of vitest.config.ts.
afterEach(() => {
  cleanup()
  vi.useRealTimers()
  vi.unstubAllGlobals()
  vi.unstubAllEnvs()
  vi.clearAllMocks()
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/"
  useAuthStore.setState({ status: "unknown", user: null, notice: null })
})
