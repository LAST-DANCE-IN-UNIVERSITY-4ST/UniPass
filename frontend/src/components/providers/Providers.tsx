"use client"

import React, { type ReactNode } from "react"
import { StyleProvider } from "@ant-design/cssinjs"
import { ConfigProvider, App } from "antd"
import enUS from "antd/locale/en_US"
import viVN from "antd/locale/vi_VN"
import { antdTheme } from "../../lib/theme/antd-theme"
import { I18nProvider, useTranslation } from "../../lib/i18n/i18nContext"
import { SessionBootstrap } from "../../features/auth/components/SessionBootstrap"
import { LogHostRedirect } from "../../features/logs/components/LogHostRedirect"

/** Ant Design follows the active UI language (`.cursor/rules/unipass-frontend.mdc` §Ant Design). */
function AntdConfig({ children }: { children: ReactNode }) {
  const { locale } = useTranslation()
  return (
    <ConfigProvider theme={antdTheme} locale={locale === "en" ? enUS : viVN}>
      <App>{children}</App>
    </ConfigProvider>
  )
}

/** i18n → Ant Design CSS layer → theme and locale; the session is checked once on open (UNI-14 SPECS §1.4 mục 15, §1.9 mục 31). */
export function Providers({ children }: { children: ReactNode }) {
  return (
    <I18nProvider initialLocale="vi">
      <StyleProvider layer>
        <AntdConfig>
          <SessionBootstrap />
          <LogHostRedirect />
          {children}
        </AntdConfig>
      </StyleProvider>
    </I18nProvider>
  )
}
