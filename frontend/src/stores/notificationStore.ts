import { create } from "zustand"
import {
  getUnreadCount,
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead,
} from "../services/notificationService"
import type { NotificationDto } from "../types/notification"

/** How many recent notifications the bell list shows (UNI-81 Q16 (a)). */
export const BELL_LIST_SIZE = 10

export interface NotificationState {
  unread: number
  latest: NotificationDto[]
  loading: boolean
  failed: boolean
  /**
   * Bumps on every SSE `notification` push (and after a successful refresh from that push).
   * Profile verify / other screens subscribe so FMC approve/reject updates UI without a full page reload.
   */
  liveTick: number
  /** Called from the notification SSE when a new signal arrives. */
  bumpLiveTick: () => void
  /** Reads the unread count and the newest notifications; a failure keeps the old values and sets `failed`. */
  refresh: () => Promise<void>
  /** Marks one notification read and refreshes. */
  markRead: (notificationId: number) => Promise<void>
  /** Marks every notification read and refreshes. */
  markAllRead: () => Promise<void>
  reset: () => void
}

/**
 * Bell state of the logged-in account: the unread count and the newest in-app notifications, kept in memory only.
 * The server stays the source of truth; every change asks it again (UNI-81 B7, Q16 (a)).
 */
export const useNotificationStore = create<NotificationState>()((set, get) => ({
  unread: 0,
  latest: [],
  loading: false,
  failed: false,
  liveTick: 0,
  bumpLiveTick: () => set((s) => ({ liveTick: s.liveTick + 1 })),
  refresh: async () => {
    set({ loading: true })
    try {
      const [count, page] = await Promise.all([getUnreadCount(), listNotifications({ page: 0, size: BELL_LIST_SIZE })])
      set({ unread: count.unread, latest: page.items, failed: false, loading: false })
    } catch {
      set({ failed: true, loading: false })
    }
  },
  markRead: async (notificationId) => {
    try {
      await markNotificationRead(notificationId)
    } catch {
      set({ failed: true })
      return
    }
    await get().refresh()
  },
  markAllRead: async () => {
    try {
      await markAllNotificationsRead()
    } catch {
      set({ failed: true })
      return
    }
    await get().refresh()
  },
  reset: () => set({ unread: 0, latest: [], loading: false, failed: false, liveTick: 0 }),
}))
