/** True when the main pointer is a finger (a phone or tablet), where a keyboard that opens by itself covers the screen. */
export function isTouchDevice(): boolean {
  return typeof window !== "undefined" && typeof window.matchMedia === "function" && window.matchMedia("(pointer: coarse)").matches
}
