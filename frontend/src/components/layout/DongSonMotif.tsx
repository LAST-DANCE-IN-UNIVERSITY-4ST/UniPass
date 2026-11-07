"use client"

/**
 * High-res Đông Sơn drum from `login-banner.jpg`. Vector-sharp because the source is 800px,
 * shown larger than the bar so the browser downscales instead of stretching a thin crop.
 */
export function DongSonMotif({ variant }: { variant: "header" | "footer" }) {
  if (variant === "header") {
    return (
      // eslint-disable-next-line @next/next/no-img-element
      <img
        src="/images/dong-son-motif.jpg"
        alt=""
        aria-hidden
        className="pointer-events-none absolute -right-10 top-1/2 h-[300%] w-auto max-w-none -translate-y-1/2 object-cover object-top opacity-45"
      />
    )
  }

  return (
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src="/images/dong-son-motif.jpg"
      alt=""
      aria-hidden
      className="pointer-events-none absolute -right-16 -top-10 h-80 w-80 object-cover object-top opacity-25 sm:h-[28rem] sm:w-[28rem]"
    />
  )
}
