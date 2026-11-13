let last = 0

/**
 * The next device sequence number of this browser (UNI-89 Q18). It starts from the clock, so a page reload never goes back
 * to 1: the server treats the same device, the same sequence and the same day as one tap and answers the old result.
 * It rises by at least one on every call, also when two calls fall in the same millisecond.
 */
export function nextDeviceSeq(now: number = Date.now()): number {
  last = Math.max(last + 1, Math.floor(now))
  return last
}
