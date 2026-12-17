import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import {
  REGISTRATION_DRAFT_MAX_AGE_MS,
  clearAllRegistrationDrafts,
  clearRegistrationDraft,
  loadRegistrationDraft,
  saveRegistrationDraft,
  type RegistrationDraft,
} from "../../../src/lib/storage/registrationDraft"

/**
 * A small in-memory stand-in for the part of IndexedDB the draft store uses (open, one object store, put, get, delete, clear).
 * jsdom has no IndexedDB. Values are kept by reference, which is enough to check what the store returns.
 */
function installFakeIndexedDb(): Map<string, unknown> {
  const rows = new Map<string, unknown>()
  const fake = {
    open() {
      const request: { result: unknown; onsuccess?: () => void; onupgradeneeded?: () => void; onerror?: () => void; onblocked?: () => void } = {
        result: null,
      }
      queueMicrotask(() => {
        const db = {
          createObjectStore() {},
          close() {},
          transaction() {
            const tx: { oncomplete?: () => void; onerror?: () => void; onabort?: () => void; objectStore: () => unknown } = {
              objectStore: () => store,
            }
            const reply = (read: () => unknown) => {
              const req: { result?: unknown; onsuccess?: () => void } = {}
              queueMicrotask(() => {
                req.result = read()
                req.onsuccess?.()
                queueMicrotask(() => tx.oncomplete?.())
              })
              return req
            }
            const store = {
              put: (value: { userAccountId: string }) => reply(() => rows.set(value.userAccountId, value)),
              get: (key: string) => reply(() => rows.get(key)),
              delete: (key: string) => reply(() => rows.delete(key)),
              clear: () => reply(() => rows.clear()),
            }
            return tx
          },
        }
        request.result = db
        request.onupgradeneeded?.()
        request.onsuccess?.()
      })
      return request
    },
  }
  vi.stubGlobal("indexedDB", fake)
  return rows
}

function draft(): RegistrationDraft {
  return {
    identity: {
      idNumber: "001203012345",
      fullName: "TRAN VAN MINH",
      photoFront: new File(["f"], "front.png", { type: "image/png" }),
      photoBack: new File(["b"], "back.png", { type: "image/png" }),
    },
    entitlement: {
      entitlementCode: "PRIORITY_STUDENT",
      fullName: "TRAN VAN MINH",
      dateOfBirth: "2003-04-04",
      phoneNumber: "0911222333",
      photoEvidence: new File(["e"], "card.png", { type: "image/png" }),
      policyVersion: "2026.1",
    },
    face: [new File(["x"], "face.png", { type: "image/png" })],
    skipProof: false,
    includeFace: true,
  }
}

describe("registrationDraft (UNI-97 SPECS 4.16 Q109, Q115)", () => {
  beforeEach(() => {
    installFakeIndexedDb()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it("T-DR1 a saved draft of the account is read back with the citizen ID, the proof and the face photos", async () => {
    const saved = draft()

    await saveRegistrationDraft("user-1", saved)
    const loaded = await loadRegistrationDraft("user-1")

    expect(loaded?.identity?.idNumber).toBe("001203012345")
    expect(loaded?.entitlement?.entitlementCode).toBe("PRIORITY_STUDENT")
    expect(loaded?.face).toHaveLength(1)
    expect(loaded?.skipProof).toBe(false)
    expect(loaded?.includeFace).toBe(true)
  })

  it("T-DR2 the draft of another account is not readable", async () => {
    await saveRegistrationDraft("user-1", draft())

    expect(await loadRegistrationDraft("user-2")).toBeNull()
  })

  it("T-DR2 a draft older than seven days is dropped and removed", async () => {
    const savedAt = 1_000_000
    await saveRegistrationDraft("user-1", draft(), savedAt)

    expect(await loadRegistrationDraft("user-1", savedAt + REGISTRATION_DRAFT_MAX_AGE_MS + 1)).toBeNull()
    // Removed for good: it does not come back even when asked with the saving time.
    expect(await loadRegistrationDraft("user-1", savedAt)).toBeNull()
  })

  it("T-DR2 a draft exactly seven days old is still read", async () => {
    const savedAt = 1_000_000
    await saveRegistrationDraft("user-1", draft(), savedAt)

    expect(await loadRegistrationDraft("user-1", savedAt + REGISTRATION_DRAFT_MAX_AGE_MS)).not.toBeNull()
  })

  it("T-DR3 clearing one account leaves the others, clearing all removes every draft (logout)", async () => {
    await saveRegistrationDraft("user-1", draft())
    await saveRegistrationDraft("user-2", draft())

    await clearRegistrationDraft("user-1")
    expect(await loadRegistrationDraft("user-1")).toBeNull()
    expect(await loadRegistrationDraft("user-2")).not.toBeNull()

    await clearAllRegistrationDrafts()
    expect(await loadRegistrationDraft("user-2")).toBeNull()
  })

  it("T-DR4 a browser without IndexedDB saves and loads without an error", async () => {
    vi.stubGlobal("indexedDB", undefined)

    await expect(saveRegistrationDraft("user-1", draft())).resolves.toBeUndefined()
    await expect(loadRegistrationDraft("user-1")).resolves.toBeNull()
    await expect(clearAllRegistrationDrafts()).resolves.toBeUndefined()
  })
})
