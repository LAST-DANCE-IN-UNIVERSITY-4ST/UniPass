import { Tabs } from "expo-router"
import { Icon, type IconName } from "../../../src/components/ui"
import { useTranslation } from "../../../src/lib/i18n/i18nContext"
import { colors } from "../../../src/theme/tokens"

const TABS: { name: string; labelKey: string; fallback: string; icon: IconName }[] = [
  { name: "home", labelKey: "nav.home", fallback: "Trang chủ", icon: "home" },
  { name: "tickets", labelKey: "nav.tickets", fallback: "Vé", icon: "schedule" },
  { name: "wallet", labelKey: "nav.wallet", fallback: "Nạp tiền vé", icon: "wallet" },
  { name: "trips", labelKey: "nav.trips", fallback: "Chuyến đi", icon: "compass" },
  { name: "profile", labelKey: "nav.profile", fallback: "Hồ sơ", icon: "user" },
]

/** The five bottom tabs, with the same names and icons as the web's passenger menu (UNI-80 Q2, Q14). */
export default function TabsLayout() {
  const { t } = useTranslation()
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: colors.primary,
        tabBarInactiveTintColor: colors.textMuted,
        tabBarStyle: { backgroundColor: colors.surface, borderTopColor: colors.border, minHeight: 58 },
        tabBarLabelStyle: { fontSize: 11, fontWeight: "600" },
      }}
    >
      {TABS.map((tab) => (
        <Tabs.Screen
          key={tab.name}
          name={tab.name}
          options={{
            title: t(tab.labelKey, { fallback: tab.fallback }),
            tabBarIcon: ({ color }) => <Icon name={tab.icon} size={22} color={String(color)} />,
          }}
        />
      ))}
    </Tabs>
  )
}
