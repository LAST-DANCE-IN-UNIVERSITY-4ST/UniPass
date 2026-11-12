"use client"

import React, { createContext, useContext, useState, useMemo, type ReactNode } from "react"
import enDict from "./dictionaries/en.json"
import viDict from "./dictionaries/vi.json"

export type Locale = "vi" | "en"

export type TranslateOptions = { fallback?: string; [param: string]: unknown }

/** `t('namespace.key', { fallback, ...params })`; placeholders are `{{name}}` (`unipass-frontend-i18n`). */
export type Translate = (key: string, options?: TranslateOptions) => string

type Dictionaries = {
  [key in Locale]: Record<string, unknown>
}

const dictionaries: Dictionaries = {
  vi: viDict as Record<string, unknown>,
  en: enDict as Record<string, unknown>,
}

interface I18nContextType {
  locale: Locale
  setLocale: (locale: Locale) => void
  t: Translate
}

const I18nContext = createContext<I18nContextType | null>(null)

function getNestedValue(obj: Record<string, unknown>, path: string): string | undefined {
  const parts = path.split(".")
  let current: unknown = obj

  for (const part of parts) {
    if (current && typeof current === "object" && part in current) {
      current = (current as Record<string, unknown>)[part]
    } else {
      return undefined
    }
  }

  return typeof current === "string" ? current : undefined
}

/** Replaces each `{{name}}` with its parameter; unknown placeholders stay as they are. */
function interpolate(template: string, options: TranslateOptions | undefined): string {
  if (!options) return template
  return template.replace(/\{\{\s*(\w+)\s*\}\}/g, (match, name: string) => {
    const value = options[name]
    return name !== "fallback" && value !== undefined && value !== null ? String(value) : match
  })
}

/** Looks a key up in one locale's dictionary, then the fallback, then the key itself. */
export function translate(locale: Locale, key: string, options?: TranslateOptions): string {
  const template = getNestedValue(dictionaries[locale] ?? dictionaries.vi, key) ?? options?.fallback
  return template ? interpolate(template, options) : key
}

export function I18nProvider({ children, initialLocale = "vi" }: { children: ReactNode; initialLocale?: Locale }) {
  const [locale, setLocale] = useState<Locale>(initialLocale)

  const value = useMemo<I18nContextType>(
    () => ({
      locale,
      setLocale,
      t: (key, options) => translate(locale, key, options),
    }),
    [locale],
  )

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>
}

export function useTranslation(): I18nContextType {
  const context = useContext(I18nContext)
  if (!context) {
    return {
      locale: "vi",
      setLocale: () => {},
      t: (key, options) => (options?.fallback ? interpolate(options.fallback, options) : key),
    }
  }
  return context
}
