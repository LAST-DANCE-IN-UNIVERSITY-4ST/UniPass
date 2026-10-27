"use client"

import { useEffect } from "react"
import { useRouter } from "next/navigation"
import { Spin } from "antd"
import { destinationFor } from "../features/auth/lib/destination"
import { useAuthStore } from "../stores/authStore"

/** The root sends a visitor to /login, or a logged-in user to their landing page (UNI-14 SPECS §1.4 mục 16). */
export default function Home() {
  const router = useRouter()
  const status = useAuthStore((s) => s.status)
  const user = useAuthStore((s) => s.user)

  useEffect(() => {
    if (status === "anonymous") router.replace("/login")
    if (status === "passwordChangeRequired") router.replace("/change-password")
    if (status === "authenticated" && user) router.replace(destinationFor(user))
  }, [status, user, router])

  return (
    <div className="flex flex-1 items-center justify-center min-h-dvh bg-page">
      <Spin size="large" />
    </div>
  )
}
