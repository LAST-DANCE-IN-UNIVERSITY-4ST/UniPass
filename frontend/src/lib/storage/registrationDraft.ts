import type { CarriedCccd } from "../../features/identity/lib/carriedCccd"
import type { SubmitEntitlementInput } from "../../services/entitlementService"

/** A draft older than this is dropped: it holds citizen-ID photos (UNI-97 SPECS 4.16 Q115). */
export const REGISTRATION_DRAFT_MAX_AGE_MS = 7 * 24 * 60 * 60 * 1000

const DB_NAME = "unipass-registration-draft"
const STORE = "drafts"

/** What the passenger already entered on the concession registration, held on this device only until it is filed. */
export type RegistrationDraft = {
  identity: CarriedCccd | null
  entitlement: SubmitEntitlementInput | null
  face: File[]
  skipProof: boolean
  includeFace: boolean | null
}

type StoredDraft = RegistrationDraft & { userAccountId: string; savedAt: number }

function openDb(): Promise<IDBDatabase | null> {
  if (typeof indexedDB === "undefined") return Promise.resolve(null)
  return new Promise((resolve) => {
    try {
      const request = indexedDB.open(DB_NAME, 1)
      request.onupgradeneeded = () => {
        request.result.createObjectStore(STORE, { keyPath: "userAccountId" })
      }
      request.onsuccess = () => resolve(request.result)
      request.onerror = () => resolve(null)
      request.onblocked = () => resolve(null)
    } catch {
      resolve(null)
    }
  })
}

function run<T>(mode: IDBTransactionMode, work: (store: IDBObjectStore) => IDBRequest<T> | null): Promise<T | null> {
  return openDb().then(
    (db) =>
      new Promise<T | null>((resolve) => {
        if (!db) {
          resolve(null)
          return
        }
        try {
          const tx = db.transaction(STORE, mode)
          const request = work(tx.objectStore(STORE))
          let result: T | null = null
          if (request) request.onsuccess = () => (result = request.result)
          tx.oncomplete = () => {
            db.close()
            resolve(result)
          }
          tx.onerror = () => {
            db.close()
            resolve(null)
          }
          tx.onabort = () => {
            db.close()
            resolve(null)
          }
        } catch {
          db.close()
          resolve(null)
        }
      }),
  )
}

/** Keeps the draft of this account on the device, replacing the older one (Q109, Q115). Silent when the browser has no IndexedDB. */
export async function saveRegistrationDraft(userAccountId: string, draft: RegistrationDraft, now: number = Date.now()): Promise<void> {
  const stored: StoredDraft = { ...draft, userAccountId, savedAt: now }
  await run("readwrite", (store) => store.put(stored))
}

/** The draft of this account, or null when there is none, it is older than seven days (then it is removed), or storage is unavailable. */
export async function loadRegistrationDraft(userAccountId: string, now: number = Date.now()): Promise<RegistrationDraft | null> {
  const found = await run<StoredDraft | undefined>("readonly", (store) => store.get(userAccountId))
  if (!found) return null
  if (now - found.savedAt > REGISTRATION_DRAFT_MAX_AGE_MS) {
    await clearRegistrationDraft(userAccountId)
    return null
  }
  const { identity, entitlement, face, skipProof, includeFace } = found
  return { identity, entitlement, face, skipProof, includeFace }
}

/** Removes the draft of this account: after the application is filed, or when the server already has one. */
export async function clearRegistrationDraft(userAccountId: string): Promise<void> {
  await run("readwrite", (store) => store.delete(userAccountId))
}

/** Removes every draft on this device: on logout, so the next person on a shared browser never sees these photos. */
export async function clearAllRegistrationDrafts(): Promise<void> {
  await run("readwrite", (store) => store.clear())
}
