import { redirect } from "next/navigation"

/** The page moved in UNI-80 (Q2, PLAN G9); an old link or bookmark lands on the new one. */
export default function MovedPage() {
  redirect("/trips?tab=history")
}
