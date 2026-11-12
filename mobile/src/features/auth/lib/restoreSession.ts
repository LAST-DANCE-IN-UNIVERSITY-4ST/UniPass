import { ApiError } from "../../../lib/api/apiClient"
import { getCurrentUser } from "../../../services/authService"
import { useAuthStore } from "../../../stores/authStore"

/**
 * Asks the server who owns the SESSION cookie: 200 → logged in; 403 → logged in but must change the password
 * first; 401 or anything else → not logged in (UNI-14 SPECS §1.4 mục 15, 19; Q15 (2); `SessionCheckFilter.java`).
 */
export async function restoreSession(): Promise<void> {
  const store = useAuthStore.getState()
  try {
    store.signedIn(await getCurrentUser())
  } catch (error) {
    if (error instanceof ApiError && error.status === 403) {
      store.passwordChangeRequired()
    } else {
      store.anonymous()
    }
  }
}
