"use client"

import React from "react"
import type { FormRule } from "antd"
import { CheckCircleFilled, CloseCircleOutlined } from "@ant-design/icons"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { PASSWORD_MIN_LENGTH, checkPasswordPolicy, type PasswordRule } from "../lib/passwordPolicy"

/**
 * Conditions listed under the field. The 64-character and 72-byte limits stay in the check but are not listed
 * (user request 27/10/2026); breaking them shows «Mật khẩu quá dài» instead.
 */
const LISTED_RULES: readonly PasswordRule[] = ["minLength", "upper", "lower", "digit", "special"]

/** The sentence for one listed condition of the password rule (srs-01 UP-IAM-28). */
function ruleText(rule: PasswordRule, t: Translate): string {
  switch (rule) {
    case "minLength":
      return t("auth.password.rules.minLength", { count: PASSWORD_MIN_LENGTH, fallback: "Ít nhất {{count}} ký tự" })
    case "upper":
      return t("auth.password.rules.upper", { fallback: "Có chữ hoa" })
    case "lower":
      return t("auth.password.rules.lower", { fallback: "Có chữ thường" })
    case "digit":
      return t("auth.password.rules.digit", { fallback: "Có chữ số" })
    default:
      return t("auth.password.rules.special", { fallback: "Có ký tự đặc biệt" })
  }
}

/**
 * Form rule for a new password: blocks the submit while a condition is missed; too long (64 characters or
 * 72 UTF-8 bytes) has its own text, as `ErrorCode.PASSWORD_TOO_LONG`. The server still decides (SPECS §1.8 mục 30).
 */
export function newPasswordRule(t: Translate): FormRule {
  return {
    validator: (_, value: string | undefined) => {
      const missed = value ? checkPasswordPolicy(value) : []
      if (missed.length === 0) return Promise.resolve()
      const tooLong = missed.includes("maxLength") || missed.includes("maxBytes")
      return Promise.reject(
        new Error(
          tooLong
            ? t("auth.password.tooLong", { fallback: "Mật khẩu quá dài" })
            : t("auth.password.weak", { fallback: "Mật khẩu chưa đạt các điều kiện bên dưới" }),
        ),
      )
    },
  }
}

export interface PasswordPolicyHintProps {
  password: string
}

/** Lists the password conditions and marks the ones the typed password already meets (SPECS §1.8 mục 30). */
export function PasswordPolicyHint({ password }: PasswordPolicyHintProps) {
  const { t } = useTranslation()
  const missed = new Set(checkPasswordPolicy(password))
  return (
    <ul className="list-none mt-2 mb-0 mx-0 p-0 grid grid-cols-1 sm:grid-cols-2 gap-x-4 gap-y-1 text-xs">
      {LISTED_RULES.map((rule) => {
        const met = password.length > 0 && !missed.has(rule)
        return (
          <li key={rule} className={met ? "flex items-center gap-1.5 text-primary" : "flex items-center gap-1.5 text-text-muted"}>
            {met ? <CheckCircleFilled aria-hidden /> : <CloseCircleOutlined aria-hidden />}
            <span>{ruleText(rule, t)}</span>
          </li>
        )
      })}
    </ul>
  )
}
