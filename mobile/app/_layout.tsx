import { Stack } from "expo-router"
import * as SplashScreen from "expo-splash-screen"
import { StatusBar } from "expo-status-bar"
import { useEffect } from "react"
import { SafeAreaProvider } from "react-native-safe-area-context"
import { PersistentI18nProvider } from "../src/lib/i18n/PersistentI18n"
import { restoreSession } from "../src/features/auth/lib/restoreSession"
import { useAuthStore } from "../src/stores/authStore"

void SplashScreen.preventAutoHideAsync()

/**
 * The root of the app: language, safe areas, and one question to the server at start: who owns the session cookie
 * (the same `GET /auth/me` as the web). The splash stays until the answer is known (UNI-83 Q15).
 */
export default function RootLayout() {
  const status = useAuthStore((state) => state.status)

  useEffect(() => {
    void restoreSession()
  }, [])

  useEffect(() => {
    if (status !== "unknown") void SplashScreen.hideAsync()
  }, [status])

  return (
    <SafeAreaProvider>
      <PersistentI18nProvider>
        <StatusBar style="light" />
        {status === "unknown" ? null : <Stack screenOptions={{ headerShown: false }} />}
      </PersistentI18nProvider>
    </SafeAreaProvider>
  )
}
