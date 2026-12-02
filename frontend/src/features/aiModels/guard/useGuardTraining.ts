"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { getTrainProgress } from "../../../services/aiGuardService"

/** The stages the AI service reports while it trains, in order (api/application/guard_progress.py). */
export const GUARD_STAGES = [
  { code: "SPLIT", label: "Chia dữ liệu theo thẻ" },
  { code: "FIT", label: "Huấn luyện model" },
  { code: "THRESHOLD", label: "Chọn ngưỡng trên tập validation" },
  { code: "EVALUATE", label: "Đo trên tập test, so với luật" },
  { code: "CROSS_VALIDATE", label: "Kiểm chéo 5 phần" },
  { code: "IMPORTANCE", label: "Tính độ quan trọng đặc trưng" },
  { code: "SAVE", label: "Lưu phiên bản" },
] as const

export type TrainProgress = {
  /** Index of the stage reached (0 to 6), -1 while the server still prepares the data, 7 when finished. */
  reached: number
  /** Percent drawn on the bar: eases toward the real percent and never passes it. */
  shown: number
  /** True once the AI service has answered and the bar has reached 100. */
  done: boolean
}

const POLL_MS = 250
const FRAME_MS = 40
const HOLD_DONE_MS = 1200

/**
 * Runs a Train or Retrain call and follows the real progress of the AI service. The service finishes in a few seconds, so the screen
 * asks every 250 ms, remembers the furthest stage seen, draws the bar easing toward the real percent, and holds 100% a moment at the end.
 * Nothing here invents a stage or a number: the bar never passes what the service reported. UNI-97 SPECS Q12.
 */
export function useGuardTraining() {
  const [progress, setProgress] = useState<TrainProgress | null>(null)
  const target = useRef(0)
  const reached = useRef(-1)
  const finished = useRef(false)
  const timers = useRef<number[]>([])

  const stopTimers = useCallback(() => {
    timers.current.forEach((id) => window.clearInterval(id))
    timers.current = []
  }, [])

  useEffect(() => stopTimers, [stopTimers])

  const run = useCallback(
    async <T,>(work: () => Promise<T>): Promise<T> => {
      target.current = 0
      reached.current = -1
      finished.current = false
      let shown = 0
      setProgress({ reached: -1, shown: 0, done: false })
      timers.current.push(
        window.setInterval(() => {
          getTrainProgress()
            .then((p) => {
              if (!p.running) return
              const index = GUARD_STAGES.findIndex((s) => s.code === p.stage)
              if (index > reached.current) reached.current = index
              if (p.percent > target.current) target.current = p.percent
            })
            .catch(() => undefined)
        }, POLL_MS),
        window.setInterval(() => {
          if (finished.current) target.current = 100
          shown = Math.min(target.current, shown + Math.max(0.4, (target.current - shown) * 0.12))
          const done = finished.current && shown >= 100
          setProgress({ reached: done ? GUARD_STAGES.length : reached.current, shown: Math.round(shown), done })
        }, FRAME_MS),
      )
      try {
        const result = await work()
        finished.current = true
        await new Promise((resolve) => window.setTimeout(resolve, HOLD_DONE_MS + (100 - shown) * 12))
        return result
      } finally {
        stopTimers()
        setProgress(null)
      }
    },
    [stopTimers],
  )

  return { progress, run }
}
