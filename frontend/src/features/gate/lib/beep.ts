export type BeepKind = "success" | "warning" | "denied"

// One short tone: [frequency in Hz, start in seconds, length in seconds].
const TONES: Record<BeepKind, Array<[number, number, number]>> = {
  success: [
    [880, 0, 0.12],
    [1175, 0.16, 0.16],
  ],
  warning: [[660, 0, 0.3]],
  denied: [
    [220, 0, 0.35],
    [196, 0.4, 0.35],
  ],
}

/** A gate-like beep for the result of a tap: two rising tones for success, one for a warning, two low tones for a refusal (UNI-89 Q20). */
export function playBeep(kind: BeepKind): void {
  try {
    const Audio = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext
    if (!Audio) return
    const context = new Audio()
    const start = context.currentTime
    for (const [frequency, offset, length] of TONES[kind]) {
      const oscillator = context.createOscillator()
      const gain = context.createGain()
      oscillator.frequency.value = frequency
      gain.gain.value = 0.15
      oscillator.connect(gain)
      gain.connect(context.destination)
      oscillator.start(start + offset)
      oscillator.stop(start + offset + length)
    }
    window.setTimeout(() => void context.close(), 1500)
  } catch {
    // No sound is not a failure of the tap.
  }
}
