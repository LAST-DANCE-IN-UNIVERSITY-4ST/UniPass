/**
 * The ZaloPay app bridge in `public/zalopay.js`. It only pays inside the ZaloPay Sandbox app
 * (`ZaloPayClient` in the user agent). A normal browser keeps the gateway page.
 * Source: the file the team added, `ZaloPay.payOrder({ appid, zptranstoken })`.
 */

type PayResult = { error?: number; errorMessage?: string }

/** The ZaloPay app did not report a completed payment. The wallet stays unchanged. */
export class ZaloPayPayCancelled extends Error {
  constructor() {
    super("ZaloPay payOrder was not confirmed")
  }
}

type ZaloPayBridge = {
  isZaloPay: boolean
  ready: (fn: () => void) => void
  payOrder: (order: { appid: number; zptranstoken: string }, callback: (result: PayResult) => void) => void
}

declare global {
  interface Window {
    ZaloPay?: ZaloPayBridge
  }
}

/** True when this page is open inside the ZaloPay app and the order has a token for payOrder. */
export function shouldPayInsideZaloPay(userAgent: string, zpTransToken: string | null | undefined): boolean {
  return userAgent.includes("ZaloPayClient") && Boolean(zpTransToken)
}

function loadScript(): Promise<void> {
  const existing = document.querySelector<HTMLScriptElement>("script[data-zalopay-bridge]")
  if (existing?.dataset.ready === "true" && window.ZaloPay?.payOrder) {
    return Promise.resolve()
  }
  return new Promise((resolve, reject) => {
    const script = existing ?? document.createElement("script")
    const finish = () => {
      script.dataset.ready = "true"
      if (window.ZaloPay?.payOrder) resolve()
      else reject(new Error("ZaloPay bridge missing"))
    }
    script.addEventListener("load", finish, { once: true })
    script.addEventListener("error", () => reject(new Error("ZaloPay bridge failed to load")), { once: true })
    if (!existing) {
      script.src = "/zalopay.js"
      script.dataset.zalopayBridge = "true"
      document.body.appendChild(script)
    }
  })
}

/**
 * Opens the ZaloPay app payment sheet. Resolves when the script reports success (`error === 1`,
 * the same check as `zalopay.js`). The wallet is still credited only after the server queries ZaloPay.
 */
export function payOrderInZaloPay(appId: number, zpTransToken: string): Promise<void> {
  return loadScript().then(
    () =>
      new Promise((resolve, reject) => {
        const bridge = window.ZaloPay
        if (!bridge?.isZaloPay) {
          reject(new Error("Not inside the ZaloPay app"))
          return
        }
        bridge.ready(() => {
          bridge.payOrder({ appid: appId, zptranstoken: zpTransToken }, (result) => {
            if (result?.error === 1) resolve()
            else reject(new ZaloPayPayCancelled())
          })
        })
      }),
  )
}
