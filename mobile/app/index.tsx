import { Redirect } from "expo-router"
import { hasSession } from "../src/stores/authStore"
import { useAuthStore } from "../src/stores/authStore"

/** Sends the rider to the home page when a session is held, otherwise to the login screen. */
export default function Index() {
  const status = useAuthStore((state) => state.status)
  return <Redirect href={hasSession(status) ? "/home" : "/login"} />
}
