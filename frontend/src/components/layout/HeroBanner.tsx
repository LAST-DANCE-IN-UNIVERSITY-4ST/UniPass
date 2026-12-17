"use client"

import { ScenicHero, type ScenicHeroProps } from "./ScenicHero"

export type HeroBannerProps = ScenicHeroProps

/** Alias of ScenicHero so wallet and clearing keep their existing import. */
export function HeroBanner(props: HeroBannerProps) {
  return <ScenicHero {...props} />
}
