/** Return an effect cleanup that skips superseded loads and ignores late responses. */
export function dashboardRequest<T>(
  load: () => Promise<T>,
  onSuccess: (value: T) => void,
  onError: (error: unknown) => void,
) {
  let active = true
  // Let React finish cleanup first, including Strict Mode's immediate setup/cleanup replay.
  queueMicrotask(async () => {
    if (!active) return
    try {
      const result = await load()
      if (active) onSuccess(result)
    } catch (error) {
      if (active) onError(error)
    }
  })
  return () => {
    active = false
  }
}
