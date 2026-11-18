/**
 * Where the API is, read from EXPO_PUBLIC_* names that Expo bakes into the app (mobile/env.sample). Nothing here is a
 * secret. A missing value is a setup mistake, so it fails loudly instead of guessing an address.
 */
function required(name: string, value: string | undefined): string {
  if (!value) throw new Error(`${name} is not set (mobile/env.sample)`)
  return value.replace(/\/+$/, "")
}

/**
 * `http://192.168.1.10:8080`, no trailing slash. A release build (not Expo Go or the dev server) accepts only `https://`: the
 * phone's system blocks plain HTTP there, so an `http` address is a setup mistake and fails loudly (UNI-83 review F10).
 */
export function apiBaseUrl(): string {
  const url = required("EXPO_PUBLIC_API_BASE_URL", process.env.EXPO_PUBLIC_API_BASE_URL)
  if (!__DEV__ && !url.startsWith("https://")) throw new Error("EXPO_PUBLIC_API_BASE_URL must start with https:// in a release build")
  return url
}

/** Map tile server template, from EXPO_PUBLIC_MAP_TILE_URL when set (https only), else the OpenStreetMap France default. */
export function mapTileUrl(): string {
  const value = process.env.EXPO_PUBLIC_MAP_TILE_URL
  return value && value.startsWith("https://") && value.includes("{z}") ? value : "https://{s}.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png"
}

/** `/api/v1`, starts with a slash and has none at the end. */
export function apiBasePath(): string {
  const value = required("EXPO_PUBLIC_API_BASE_PATH", process.env.EXPO_PUBLIC_API_BASE_PATH)
  return value.startsWith("/") ? value : `/${value}`
}

/** `ws://host:port/api/v1/ws/top-ups` derived from the API address (https becomes wss). */
export function topUpSocketUrl(): string {
  return `${apiBaseUrl().replace(/^http/, "ws")}${apiBasePath()}/ws/top-ups`
}
