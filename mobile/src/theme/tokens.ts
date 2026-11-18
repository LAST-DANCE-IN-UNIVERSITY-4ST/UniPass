// The web design tokens (frontend/src/styles/tokens.css) as plain values, so the app looks like the web (UNI-83 Q12, Q14).
export const colors = {
  primary: "#07965f",
  primaryHover: "#067d50",
  primaryDark: "#006b45",
  primaryDeep: "#004a30",
  primarySoft: "#e8f7ef",
  primaryBorder: "#ccebd9",
  page: "#f6f9f8",
  surface: "#ffffff",
  surfaceMuted: "#f2f6f5",
  border: "#e4ebe8",
  text: "#233b3b",
  textMuted: "#718582",
  textInverse: "#ffffff",
  metro: "#07965f",
  bus: "#ffbf3f",
  info: "#1686d9",
  infoSoft: "#e8f4fc",
  success: "#159957",
  successSoft: "#e1f6eb",
  warning: "#e99a16",
  warningSoft: "#fff3d8",
  danger: "#d64545",
  dangerSoft: "#fdeaea",
} as const

export const radius = { sm: 8, md: 12, lg: 16, pill: 999 } as const
export const space = { 1: 4, 2: 8, 3: 12, 4: 16, 5: 20, 6: 24, 8: 32 } as const

/** Smallest touch target on a phone (Apple 44 pt, Material 48 dp). */
export const MIN_TOUCH = 44

export const shadow = {
  card: {
    shadowColor: "#1c4436",
    shadowOpacity: 0.06,
    shadowRadius: 8,
    shadowOffset: { width: 0, height: 2 },
    elevation: 2,
  },
} as const

export const fontSize = { xs: 12, sm: 14, md: 16, lg: 18, xl: 22, xxl: 28, hero: 34 } as const
