import { redirect } from "next/navigation"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

/** The page moved in UNI-80 (Q2, PLAN G9); an old link or bookmark lands on the new one. */
export default function MovedPage() {
  redirect("/trips?tab=suggest")
}
