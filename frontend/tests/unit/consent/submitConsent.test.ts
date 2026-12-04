import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { submitIdentityVerification } from "../../../src/services/identityService"
import { submitEntitlementApplication } from "../../../src/services/entitlementService"
import { PRIVACY_POLICY_VERSION } from "../../../src/lib/policy/privacyPolicy"
import { setCsrfCookie } from "../../support/fakeApi"

function stubFetch(): { forms: FormData[] } {
  const forms: FormData[] = []
  vi.stubGlobal(
    "fetch",
    vi.fn(async (_url: string, init?: RequestInit) => {
      if (init?.body instanceof FormData) forms.push(init.body)
      return new Response(JSON.stringify({ code: 200, message: "ok", data: {} }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      })
    }),
  )
  return { forms }
}

const webp = () => new File([new Uint8Array(10)], "a.webp", { type: "image/webp" })

describe("policy consent in the upload payload (UNI-97 Q81)", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
  })
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("the policy version is 2026.1", () => {
    expect(PRIVACY_POLICY_VERSION).toBe("2026.1")
  })

  it("the CCCD upload carries policyAccepted=true and the policy version", async () => {
    const { forms } = stubFetch()
    await submitIdentityVerification({
      idNumber: "012345678901",
      photoFront: webp(),
      photoBack: webp(),
      policyVersion: PRIVACY_POLICY_VERSION,
    })
    expect(forms[0].get("policyAccepted")).toBe("true")
    expect(forms[0].get("policyVersion")).toBe("2026.1")
  })

  it("the entitlement upload carries policyAccepted=true and the policy version", async () => {
    const { forms } = stubFetch()
    await submitEntitlementApplication({
      entitlementCode: "PRIORITY_STUDENT",
      fullName: "Nguyễn Văn A",
      dateOfBirth: "2000-01-01",
      phoneNumber: "0900000000",
      photoEvidence: webp(),
      policyVersion: PRIVACY_POLICY_VERSION,
    })
    expect(forms[0].get("policyAccepted")).toBe("true")
    expect(forms[0].get("policyVersion")).toBe("2026.1")
  })
})
