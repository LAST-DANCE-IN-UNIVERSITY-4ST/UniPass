import AsyncStorage from "@react-native-async-storage/async-storage"
import { useEffect, useState, type ReactNode } from "react"
import { I18nProvider, useTranslation, type Locale } from "./i18nContext"

const STORAGE_KEY = "unipass.locale"

function isLocale(value: string | null): value is Locale {
  return value === "vi" || value === "en"
}

/**
 * The web's I18nProvider with the chosen language kept on the phone. Vietnamese is the default. Nothing renders until the saved
 * choice is read, so the screen never flashes in the wrong language.
 */
export function PersistentI18nProvider({ children }: { children: ReactNode }) {
  const [initial, setInitial] = useState<Locale | null>(null)

  useEffect(() => {
    let cancelled = false
    AsyncStorage.getItem(STORAGE_KEY).then(
      (saved) => {
        if (!cancelled) setInitial(isLocale(saved) ? saved : "vi")
      },
      () => {
        if (!cancelled) setInitial("vi")
      },
    )
    return () => {
      cancelled = true
    }
  }, [])

  if (initial === null) return null
  return <I18nProvider initialLocale={initial}>{children}</I18nProvider>
}

/** Changes the language and remembers it. */
export function useLocaleSwitch(): { locale: Locale; change: (locale: Locale) => void } {
  const { locale, setLocale } = useTranslation()
  return {
    locale,
    change: (next) => {
      setLocale(next)
      void AsyncStorage.setItem(STORAGE_KEY, next).catch(() => undefined)
    },
  }
}
