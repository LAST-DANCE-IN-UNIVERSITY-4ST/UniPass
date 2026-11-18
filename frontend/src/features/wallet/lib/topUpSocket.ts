import { apiBasePath } from "../../../lib/api/apiClient"

export interface TopUpWatch {
  /** The server says this order changed (or the socket just (re)connected, in case a push was missed). Read the status now. */
  onNudge: () => void
  /** True while the socket is open and the order is watched; false otherwise. */
  onState: (connected: boolean) => void
}

const RECONNECT_DELAYS_MS = [1_000, 2_000, 4_000, 8_000, 15_000]
const PING_EVERY_MS = 25_000

/** The WebSocket address, or null when `NEXT_PUBLIC_WS_URL` is not set (then only the slow status read is used). */
export function topUpSocketUrl(): string | null {
  const base = process.env.NEXT_PUBLIC_WS_URL
  if (!base) return null
  return `${base.replace(/\/+$/, "")}${apiBasePath()}/ws/top-ups`
}

/**
 * Watches one top-up order over the WebSocket and tells the screen the moment its result is stored (UNI-83 W1–W5).
 * The message only says "something changed"; the screen then reads the real answer from the status call, so a push can
 * never decide that money arrived. A dropped socket reconnects with a growing pause. Returns a function that stops it.
 */
export function watchTopUp(appTransId: string, watch: TopUpWatch): () => void {
  const url = topUpSocketUrl()
  if (!url || typeof WebSocket === "undefined") {
    watch.onState(false)
    return () => {}
  }
  let socket: WebSocket | null = null
  let stopped = false
  let attempt = 0
  let reconnectTimer = 0
  let pingTimer = 0

  const open = () => {
    if (stopped) return
    const ws = new WebSocket(url)
    socket = ws
    ws.onopen = () => {
      attempt = 0
      ws.send(JSON.stringify({ type: "subscribe", appTransId }))
      window.clearInterval(pingTimer)
      pingTimer = window.setInterval(() => {
        if (ws.readyState === WebSocket.OPEN) ws.send(JSON.stringify({ type: "ping" }))
      }, PING_EVERY_MS)
    }
    ws.onmessage = (event) => {
      let message: { type?: string; appTransId?: string }
      try {
        message = JSON.parse(String(event.data)) as { type?: string; appTransId?: string }
      } catch {
        return
      }
      if (message.type === "subscribed") {
        watch.onState(true)
        watch.onNudge()
      } else if (message.type === "top-up" && message.appTransId === appTransId) {
        watch.onNudge()
      } else if (message.type === "error") {
        watch.onState(false)
      }
    }
    ws.onclose = () => {
      window.clearInterval(pingTimer)
      watch.onState(false)
      if (stopped) return
      const delay = RECONNECT_DELAYS_MS[Math.min(attempt, RECONNECT_DELAYS_MS.length - 1)]
      attempt += 1
      reconnectTimer = window.setTimeout(open, delay)
    }
    ws.onerror = () => ws.close()
  }

  open()
  return () => {
    stopped = true
    window.clearTimeout(reconnectTimer)
    window.clearInterval(pingTimer)
    socket?.close()
  }
}
