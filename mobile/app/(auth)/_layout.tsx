import { Redirect, Stack } from "expo-router"
import { hasSession, useAuthStore } from "../../src/stores/authStore"

/** The screens a logged-out rider sees. A rider who already has a session goes to the home page. */
export default function AuthLayout() {
  const status = useAuthStore((state) => state.status)
  if (hasSession(status)) return <Redirect href="/home" />
  return <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: "#ffffff" } }} />
}
