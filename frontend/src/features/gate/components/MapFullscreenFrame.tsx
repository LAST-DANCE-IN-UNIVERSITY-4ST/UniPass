"use client"

import { useEffect, useRef, useState, type CSSProperties, type RefObject } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"

type Props = {
  /** Height, border and position of the map box. The map itself fills this frame. */
  className: string
  ariaLabel: string
  role?: "img" | "application"
  holderRef: RefObject<HTMLDivElement | null>
  /** Leaflet must remeasure after the frame grows or shrinks. */
  onLayout?: () => void
}

const COVER: CSSProperties = {
  position: "fixed",
  inset: 0,
  zIndex: 2000,
  width: "100vw",
  height: "100dvh",
  borderRadius: 0,
}

/**
 * Puts one control on a map: open that map across the screen, then return to the small frame.
 * The browser full-screen mode is used so the map covers the page, including a drawer.
 * When that mode is unavailable, the same frame is pinned over the page instead.
 */
export function MapFullscreenFrame({ className, ariaLabel, role = "img", holderRef, onLayout }: Props) {
  const { t } = useTranslation()
  const frameRef = useRef<HTMLDivElement | null>(null)
  const onLayoutRef = useRef(onLayout)
  const [nativeFull, setNativeFull] = useState(false)
  const [covered, setCovered] = useState(false)
  const open = nativeFull || covered

  useEffect(() => {
    onLayoutRef.current = onLayout
  })

  useEffect(() => {
    const onChange = () => {
      setNativeFull(document.fullscreenElement === frameRef.current)
      window.setTimeout(() => onLayoutRef.current?.(), 60)
      window.setTimeout(() => onLayoutRef.current?.(), 300)
    }
    document.addEventListener("fullscreenchange", onChange)
    return () => document.removeEventListener("fullscreenchange", onChange)
  }, [])

  useEffect(() => {
    const first = window.setTimeout(() => onLayoutRef.current?.(), 60)
    const second = window.setTimeout(() => onLayoutRef.current?.(), 300)
    if (!covered) {
      return () => {
        window.clearTimeout(first)
        window.clearTimeout(second)
      }
    }
    const previous = document.body.style.overflow
    document.body.style.overflow = "hidden"
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") setCovered(false)
    }
    document.addEventListener("keydown", onKey)
    return () => {
      window.clearTimeout(first)
      window.clearTimeout(second)
      document.body.style.overflow = previous
      document.removeEventListener("keydown", onKey)
    }
  }, [covered])

  const toggle = () => {
    const frame = frameRef.current
    if (!frame) return
    if (document.fullscreenElement === frame) {
      void document.exitFullscreen()
      return
    }
    if (covered) {
      setCovered(false)
      return
    }
    if (typeof frame.requestFullscreen !== "function") {
      setCovered(true)
      return
    }
    void frame.requestFullscreen().catch(() => setCovered(true))
  }

  const label = open
    ? t("common.mapExitFullscreen", { fallback: "Thu nhỏ" })
    : t("common.mapFullscreen", { fallback: "Toàn màn hình" })
  const positioned = /\b(absolute|fixed|relative|sticky)\b/.test(className)

  return (
    <div
      ref={frameRef}
      style={covered ? COVER : undefined}
      className={`${positioned ? "" : "relative"} bg-surface [&:fullscreen]:fixed [&:fullscreen]:inset-0 [&:fullscreen]:z-50 [&:fullscreen]:h-dvh [&:fullscreen]:w-screen [&:fullscreen]:rounded-none ${className}`}
    >
      <div ref={holderRef} role={role} aria-label={ariaLabel} className="absolute inset-0" />
      <button
        type="button"
        onClick={toggle}
        aria-pressed={open}
        className="absolute top-3 right-3 z-10 min-h-10 rounded-md border border-border bg-surface px-3 text-sm font-medium text-text shadow-card"
      >
        {label}
      </button>
    </div>
  )
}
