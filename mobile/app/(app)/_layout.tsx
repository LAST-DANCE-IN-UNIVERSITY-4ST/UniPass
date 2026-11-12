import { Redirect, Stack, usePathname } from "expo-router"
import { StyleSheet, View } from "react-native"
import { Button, Text } from "../../src/components/ui"
import { useTranslation } from "../../src/lib/i18n/i18nContext"
import { logout } from "../../src/services/authService"
import { hasSession, useAuthStore } from "../../src/stores/authStore"
import { colors } from "../../src/theme/tokens"

/**
 * Everything behind the login. No session sends the rider to the login screen. A staff account is told this app is for riders
 * (staff work on the web). A rider who must change the password goes there first (srs-01 UP-IAM-23).
 */
export default function AppLayout() {
  const { t } = useTranslation()
  const status = useAuthStore((state) => state.status)
  const user = useAuthStore((state) => state.user)
  const pathname = usePathname()

  if (!hasSession(status)) return <Redirect href="/login" />
  if (user?.userType === "STAFF") {
    return (
      <View style={styles.staff}>
        <Text variant="title" align="center">
          {t("mobile.staffTitle", { fallback: "Ứng dụng dành cho hành khách" })}
        </Text>
        <Text variant="muted" align="center">
          {t("mobile.staffBody", { fallback: "Tài khoản nhân viên làm việc trên trang web UniPass. Vui lòng đăng xuất và đăng nhập bằng tài khoản hành khách." })}
        </Text>
        <Button
          kind="primary"
          title={t("auth.logout", { fallback: "Đăng xuất" })}
          onPress={() => {
            void logout().catch(() => undefined)
            useAuthStore.getState().anonymous()
          }}
        />
      </View>
    )
  }
  if (status === "passwordChangeRequired" && pathname !== "/change-password") return <Redirect href="/change-password" />
  return <Stack screenOptions={{ headerShown: false }} />
}

const styles = StyleSheet.create({
  staff: { flex: 1, justifyContent: "center", gap: 16, padding: 24, backgroundColor: colors.page },
})
