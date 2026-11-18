import { View } from "react-native"
import { Icon, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { colors } from "../../theme/tokens"
import { checkPasswordPolicy, PASSWORD_MIN_LENGTH, PASSWORD_RULES, type PasswordRule } from "./lib/passwordPolicy"

/** The password conditions as a checklist that ticks as the rider types (srs-01 UP-IAM-28). The server still decides. */
export function PasswordHints({ password }: { password: string }) {
  const { t } = useTranslation()
  const missed = new Set<PasswordRule>(checkPasswordPolicy(password))
  const shown = PASSWORD_RULES.filter((rule) => rule !== "maxLength" && rule !== "maxBytes")
  const label = (rule: PasswordRule): string =>
    rule === "minLength"
      ? t("auth.password.rules.minLength", { count: PASSWORD_MIN_LENGTH, fallback: "Ít nhất {{count}} ký tự" })
      : rule === "upper"
        ? t("auth.password.rules.upper", { fallback: "Có chữ hoa" })
        : rule === "lower"
          ? t("auth.password.rules.lower", { fallback: "Có chữ thường" })
          : rule === "digit"
            ? t("auth.password.rules.digit", { fallback: "Có chữ số" })
            : t("auth.password.rules.special", { fallback: "Có ký tự đặc biệt" })
  return (
    <View style={{ gap: 4 }}>
      {shown.map((rule) => {
        const ok = !missed.has(rule)
        return (
          <View key={rule} style={{ flexDirection: "row", alignItems: "center", gap: 8 }}>
            <Icon name={ok ? "check-circle" : "minus-circle"} size={14} color={ok ? colors.success : colors.textMuted} />
            <Text variant="caption" color={ok ? colors.success : colors.textMuted}>
              {label(rule)}
            </Text>
          </View>
        )
      })}
    </View>
  )
}
